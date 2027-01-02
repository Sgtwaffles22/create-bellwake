package bellwake;

import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** An inline water port for a standard or cargo lock. Exchange whole horizontal
 * layers so neighbouring sources cannot regenerate a removed bucket. */
public final class LockDrain extends Block implements IBE<LockDrain.Pit> {
    LockDrain(){super(Properties.ofFullCopy(Blocks.IRON_BLOCK).pushReaction(PushReaction.BLOCK));}
    @Override public Class<Pit> getBlockEntityClass(){return Pit.class;}
    @Override public BlockEntityType<Pit> getBlockEntityType(){return Bulkhead.PIT.get();}
    static void capabilities(RegisterCapabilitiesEvent e){
        e.registerBlockEntity(Capabilities.FluidHandler.BLOCK,Bulkhead.PIT.get(),
            (pit,side)->side==null||side==Direction.DOWN?pit:null);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState state){return true;}
    @Override protected int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos){
        return level.getBlockEntity(pos) instanceof Pit p?Math.max(0,p.volume()*15/p.capacity()):0;
    }
    // Vanilla buckets use the same sealed chamber, volume and equalization
    // checks as the pipe port. Never spend a bucket on a partial transfer.
    @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState state,Level level,BlockPos pos,
            Player player,InteractionHand hand,BlockHitResult hit){
        boolean fill=held.is(Items.WATER_BUCKET);
        if(!fill && !held.is(Items.BUCKET))return super.useItemOn(held,state,level,pos,player,hand,hit);
        if(player.isSpectator() || !player.mayBuild() || !level.mayInteract(player,pos))return ItemInteractionResult.FAIL;
        if(level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Pit pit){
            int n=pit.volume();
            if(n<0 || (fill?n+1000>pit.capacity():n<1000)){
                pit.report(player,n);
                return ItemInteractionResult.FAIL;
            }
            pit.move(n,n+(fill?1000:-1000));
            var result=new ItemStack(fill?Items.BUCKET:Items.WATER_BUCKET);
            player.setItemInHand(hand,ItemUtils.createFilledResult(held,player,result));
            server.playSound(null,pos,fill?SoundEvents.BUCKET_EMPTY:SoundEvents.BUCKET_FILL,SoundSource.BLOCKS,1f,1f);
            pit.report(player,n+(fill?1000:-1000));
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos p,Player player,BlockHitResult h){
        if(!level.isClientSide&&level.getBlockEntity(p) instanceof Pit pit){
            pit.report(player,pit.volume());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    public static final class Pit extends BlockEntity implements IFluidHandler {
        // Both sizes use the same drain. A partial transfer is independent
        // of the frame, so changing the chamber can never create water.
        private int span(){
            if(level!=null)for(var dir:Direction.Plane.HORIZONTAL){
                var p=worldPosition.above().relative(dir,3);
                if(level.hasChunkAt(p)&&level.getBlockState(p).getBlock() instanceof Bulkhead b
                    &&b.kind==Bulkhead.Kind.CARGO)return 5;
            }
            return 3;
        }
        int capacity(){int width=span();return width*width*width*1000;}
        private int buffer;
        private long ready;
        private boolean writing;
        Pit(BlockPos p,BlockState s){super(Bulkhead.PIT.get(),p,s);}
        private Bulkhead.Drive gate(Direction dir,int width){
            var p=worldPosition.above().relative(dir,width/2+1);
            if(level.getBlockEntity(p) instanceof Bulkhead.Drive d && d.kind()==(width==3?Bulkhead.Kind.GATE:Bulkhead.Kind.CARGO)
                && d.getBlockState().getValue(Bulkhead.HORIZONTAL_FACING).getAxis()==dir.getAxis()
                && d.intact())return d;
            return null;
        }
        private boolean solid(BlockPos pos){
            var state=level.getBlockState(pos);
            return state.isCollisionShapeFullBlock(level,pos)&&state.getFluidState().isEmpty()
                && !(state.getBlock() instanceof Bulkhead.Panel);
        }
        private int inspect(Bulkhead.Drive requester){
            if(writing||isRemoved()||!(level instanceof ServerLevel))return -1;
            int width=span(),r=width/2,side=r+1;
            if(!level.hasChunksAt(worldPosition.offset(-side,0,-side),worldPosition.offset(side,width+1,side)))return -1;
            boolean matched=requester==null;
            int pair=0;
            for(var dir:Direction.Plane.HORIZONTAL){
                var door=gate(dir,width);
                if(door!=null){
                    if(door==requester)matched=true;
                    else if(!door.sealed())return -1;
                    pair|=1<<dir.get2DDataValue();
                }else for(int j=-r;j<=r;j++)for(int y=1;y<=width;y++)
                    if(!solid(worldPosition.relative(dir,side).relative(dir.getClockWise(),j).above(y)))return -1;
            }
            if(!matched||(pair!=5&&pair!=10))return -1;
            int layers=0;
            for(int y=1;y<=width;y++){
                int wet=0;
                for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
                    if(y==1&&(!solid(worldPosition.offset(x,width+1,z))||((x!=0||z!=0)&&!solid(worldPosition.offset(x,0,z)))))return -1;
                    var s=level.getBlockState(worldPosition.offset(x,y,z));
                    if(s.is(Blocks.WATER)&&s.getFluidState().isSource())wet++;
                    else if(!s.isAir())return -1;
                }
                if(wet==width*width&&layers==y-1)layers++;
                else if(wet!=0)return -1;
            }
            int layer=width*width*1000;
            int total=layers*layer+buffer;
            return buffer<layer&&total<=width*layer?total:-1;
        }
        boolean permits(Bulkhead.Drive door){
            int n=inspect(door);
            return (n==0||n==capacity())&&level.getGameTime()>=ready;
        }
        int volume(){return inspect(null);}
        private void report(Player player,int n){
            player.displayClientMessage(n<0?Component.translatable("bellwake.lock.invalid"):
                Component.translatable("bellwake.lock.status",n,capacity(),Math.max(0,ready-level.getGameTime())),true);
        }
        private void move(int was,int now){
            writing=true;
            try{
                int width=span(),r=width/2,layer=width*width*1000;
                int before=was/layer,after=now/layer;
                for(int y=Math.min(before,after)+1;y<=Math.max(before,after);y++){
                    var state=(after>before?Blocks.WATER:Blocks.AIR).defaultBlockState();
                    for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++)
                        level.setBlock(worldPosition.offset(x,y,z),state,Block.UPDATE_CLIENTS);
                }
                buffer=now%layer;
                ready=level.getGameTime()+40;
                setChanged();
            }finally{writing=false;}
        }
        public int getTanks(){return 1;}
        public int getTankCapacity(int i){return i==0?capacity():0;}
        public FluidStack getFluidInTank(int i){
            int amount=i==0?volume():0;
            return amount>0?new FluidStack(Fluids.WATER,amount):FluidStack.EMPTY;
        }
        public boolean isFluidValid(int i,FluidStack s){return i==0&&s.is(Fluids.WATER)&&s.getComponentsPatch().isEmpty();}
        public int fill(FluidStack s,FluidAction action){
            if(s.isEmpty()||!isFluidValid(0,s))return 0;
            int old=volume();if(old<0)return 0;
            int add=Math.min(s.getAmount(),capacity()-old);
            if(action.execute()&&add>0)move(old,old+add);
            return add;
        }
        public FluidStack drain(FluidStack s,FluidAction a){
            return isFluidValid(0,s)?drain(s.getAmount(),a):FluidStack.EMPTY;
        }
        public FluidStack drain(int limit,FluidAction a){
            int old=volume(),amount=Math.min(old,limit);
            if(amount<=0)return FluidStack.EMPTY;
            if(a.execute())move(old,old-amount);
            return new FluidStack(Fluids.WATER,amount);
        }
        @Override protected void saveAdditional(CompoundTag n,HolderLookup.Provider p){
            super.saveAdditional(n,p);n.putInt("Partial",buffer);n.putLong("Ready",ready);
        }
        @Override protected void loadAdditional(CompoundTag n,HolderLookup.Provider p){
            super.loadAdditional(n,p);buffer=Math.clamp(n.getInt("Partial"),0,24999);ready=n.getLong("Ready");
        }
    }
}
