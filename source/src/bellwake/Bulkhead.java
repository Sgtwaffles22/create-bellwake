package bellwake;

import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class Bulkhead extends HorizontalKineticBlock implements IBE<Bulkhead.Drive> {
    enum Kind {
        HATCH("deck_hatch",1,2,600,20), GATE("pressure_gate",3,3,1200,32),
        VAULT("hadal_vault",5,5,1800,80), CARGO("cargo_gate",5,5,1800,72);
        final String id;
        final int width,height,depth,ticks;
        Kind(String id,int w,int h,int d,int time){this.id=id;width=w;height=h;depth=d;ticks=time;}
        int radius(){return width/2;}
    }
    static final BooleanProperty OPEN=BlockStateProperties.OPEN;
    static final IntegerProperty COLUMN=IntegerProperty.create("column",0,4), ROW=IntegerProperty.create("row",0,4);
    static final List<DeferredBlock<Bulkhead>> DOORS=Arrays.stream(Kind.values())
        .map(k->Bellwake.BLOCKS.register(k.id,()->new Bulkhead(k))).toList();
    static final DeferredBlock<Panel> PANEL=Bellwake.BLOCKS.register("bulkhead_section",Panel::new);
    static final DeferredBlock<LockDrain> DRAIN=Bellwake.BLOCKS.register("airlock_drain",LockDrain::new);
    static final List<DeferredItem<BlockItem>> ITEMS=new ArrayList<>();
    static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"bellwake");
    static final Supplier<BlockEntityType<Drive>> DRIVE=TILES.register("bulkhead",()->
        BlockEntityType.Builder.of(Drive::new,DOORS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    static final Supplier<BlockEntityType<LockDrain.Pit>> PIT=TILES.register("airlock_drain",()->
        BlockEntityType.Builder.of(LockDrain.Pit::new,DRAIN.get()).build(null));
    static void register(IEventBus bus){
        for(var block:DOORS)ITEMS.add(Bellwake.ITEMS.registerSimpleBlockItem(block));
        ITEMS.add(Bellwake.ITEMS.registerSimpleBlockItem(DRAIN));
        TILES.register(bus);
        bus.addListener(LockDrain::capabilities);
    }
    static void stress(){
        for(var b:DOORS)if(b.get().kind!=Kind.HATCH)
            BlockStressValues.IMPACTS.register(b.get(),()->b.get().kind==Kind.GATE?4d:8d);
    }
    final Kind kind;
    static Properties props(){return Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f,9f).noOcclusion()
        .dynamicShape().forceSolidOn().pushReaction(PushReaction.BLOCK);}
    Bulkhead(Kind kind){
        super(props());this.kind=kind;
        registerDefaultState(defaultBlockState().setValue(OPEN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(OPEN);
    }
    @Override public Class<Drive> getBlockEntityClass(){return Drive.class;}
    @Override public BlockEntityType<Drive> getBlockEntityType(){return DRIVE.get();}
    @Override public Direction.Axis getRotationAxis(BlockState s){return Direction.Axis.Y;}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){
        return kind!=Kind.HATCH && d==Direction.DOWN;
    }
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){return s;}
    @Override public BlockState rotate(BlockState s,Rotation r){return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState s,Mirror m){return s;}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.gate.size",kind.width,kind.height,kind.depth));
        lines.add(Component.translatable(kind==Kind.HATCH?"bellwake.gate.manual":"bellwake.gate.shaft"));
    }
    static Direction right(BlockState s){return s.getValue(HORIZONTAL_FACING).getCounterClockWise();}
    static BlockPos part(BlockPos p,BlockState s,int x,int y){return p.relative(right(s),x).above(y);}
    static BlockPos anchor(BlockPos p,BlockState s){
        return s.getBlock() instanceof Panel?part(p,s,2-s.getValue(COLUMN),-s.getValue(ROW)):p;
    }
    boolean contains(BlockState s,BlockPos p,BlockPos q){
        int y=q.getY()-p.getY();
        if(y<0||y>=kind.height)return false;
        for(int x=-kind.radius();x<=kind.radius();x++)if(part(p,s,x,y).equals(q))return true;
        return false;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        var p=ctx.getClickedPos();
        var level=ctx.getLevel();
        var state=defaultBlockState().setValue(HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
        for(int x=-kind.radius();x<=kind.radius();x++)for(int y=0;y<kind.height;y++){
            var q=part(p,state,x,y);
            if(!level.hasChunkAt(q)||level.isOutsideBuildHeight(q)||!level.getWorldBorder().isWithinBounds(q)
                ||!empty(level.getBlockState(q))||!level.isUnobstructed(null,Shapes.block().move(q.getX(),q.getY(),q.getZ())))return null;
            if(ctx.getPlayer()!=null&&!level.mayInteract(ctx.getPlayer(),q))return null;
        }
        return state;
    }
    static boolean empty(BlockState s){return s.isAir()||s.is(Blocks.WATER);}
    BlockState section(BlockState s,int x,int y){
        return PANEL.get().defaultBlockState().setValue(HORIZONTAL_FACING,s.getValue(HORIZONTAL_FACING))
            .setValue(COLUMN,x+2).setValue(ROW,y).setValue(OPEN,s.getValue(OPEN));
    }
    @Override public void setPlacedBy(Level level,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
        super.setPlacedBy(level,p,s,who,stack);
        if(level.isClientSide)return;
        for(int x=-kind.radius();x<=kind.radius();x++)for(int y=0;y<kind.height;y++){
            if(x==0&&y==0)continue;
            BlockPos q=part(p,s,x,y);
            if(!empty(level.getBlockState(q))||!level.setBlock(q,section(s,x,y),3)){
                level.destroyBlock(p,true);return;
            }
        }
    }
    @Override public void onRemove(BlockState s,Level level,BlockPos p,BlockState next,boolean moving){
        if(level instanceof ServerLevel && !next.is(this)){
            for(int x=-kind.radius();x<=kind.radius();x++)for(int y=0;y<kind.height;y++){
                BlockPos q=part(p,s,x,y);
                var cell=level.getBlockState(q);
                if(cell.is(PANEL.get())&&anchor(q,cell).equals(p))level.removeBlock(q,false);
            }
        }
        super.onRemove(s,level,p,next,moving);
    }
    static InteractionResult click(Level level,BlockPos p,Player player){
        if(level instanceof ServerLevel server && level.getBlockEntity(p) instanceof Drive d
            && !player.isSpectator() && level.mayInteract(player,p))d.request(server,player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player a,BlockHitResult h){return click(l,p,a);}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return shape(kind,s,0,0);}
    private static VoxelShape hatchBox(boolean alongZ,boolean forward,int x,int X,int z,int Z){
        if(alongZ)return forward?box(x,0,z,X,16,Z):box(16-X,0,16-Z,16-x,16,16-z);
        return forward?box(z,0,16-X,Z,16,16-x):box(16-Z,0,x,16-z,16,X);
    }
    static VoxelShape shape(Kind k,BlockState s,int x,int y){
        boolean alongZ=s.getValue(HORIZONTAL_FACING).getAxis()==Direction.Axis.Z;
        if(k==Kind.HATCH){
            // Two permanent stiles and an outward-opening leaf on the left pin.
            Direction facing=s.getValue(HORIZONTAL_FACING);
            boolean forward=facing.getAxisDirection()==Direction.AxisDirection.POSITIVE;
            var left=hatchBox(alongZ,forward,0,2,3,10);
            var right=hatchBox(alongZ,forward,14,16,3,10);
            var leaf=s.getValue(OPEN)?hatchBox(alongZ,forward,0,3,10,16)
                :hatchBox(alongZ,forward,2,14,10,13);
            return Shapes.or(left,right,leaf);
        }
        if(k==Kind.CARGO){
            // Fixed cheeks and gearbox stay targetable with both leaves parked.
            VoxelShape frame=y==4?box(0,7,0,16,16,16):Shapes.empty();
            if(Math.abs(x)==2){
                double edge=(x>0)==(right(s).getAxisDirection()==Direction.AxisDirection.POSITIVE)?10.5:0;
                frame=Shapes.or(frame,alongZ?box(edge,0,0,edge+5.5,16,16):box(0,0,edge,16,16,edge+5.5));
            }
            if(s.getValue(OPEN))return frame;
            double inset=x==0&&y==2?.25:2.5;
            return Shapes.or(frame,alongZ?box(0,0,inset,16,16,16-inset):box(inset,0,0,16-inset,16,16));
        }
        if(!s.getValue(OPEN)||k==Kind.VAULT&&(Math.abs(x)==2||y==0||y==4))
            return alongZ?box(0,0,4,16,16,12):box(4,0,0,12,16,16);
        if(k==Kind.VAULT)return Shapes.empty();
        int low=y==k.height-1&&k!=Kind.HATCH?(x==0?7:11):16;
        VoxelShape top=low==16?Shapes.empty():alongZ?box(0,low,4,16,16,12):box(4,low,0,12,16,16);
        if(Math.abs(x)!=k.radius())return top;
        boolean pos=(x>0)==(right(s).getAxisDirection()==Direction.AxisDirection.POSITIVE);
        int a=pos?14:0;
        return Shapes.or(top,alongZ?box(a,0,4,a+2,16,12):box(4,0,a,12,16,a+2));
    }
    public static final class Panel extends Block {
        @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
        Panel(){super(props().noLootTable());}
        // Every door section is shallower than a full cube. Lighting runs on worker
        // threads and must never load the controller chunk through getShape().
        @Override protected boolean propagatesSkylightDown(BlockState s,BlockGetter l,BlockPos p){
            return true;
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(HORIZONTAL_FACING,COLUMN,ROW,OPEN);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
            var block=l.getBlockState(anchor(p,s)).getBlock();
            return block instanceof Bulkhead d?shape(d.kind,s,s.getValue(COLUMN)-2,s.getValue(ROW)):Shapes.block();
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player a,BlockHitResult h){
            return click(l,anchor(p,s),a);
        }
        @Override public ItemStack getCloneItemStack(LevelReader l,BlockPos p,BlockState s){
            var b=l.getBlockState(anchor(p,s)).getBlock();
            return b instanceof Bulkhead?new ItemStack(b):ItemStack.EMPTY;
        }
        @Override public BlockState playerWillDestroy(Level l,BlockPos p,BlockState s,Player player){
            BlockPos root=anchor(p,s);
            if(l instanceof ServerLevel server&&!player.isCreative()&&l.mayInteract(player,root)){
                var core=l.getBlockState(root);
                if(core.getBlock() instanceof Bulkhead d&&d.contains(core,root,p)&&core.canHarvestBlock(l,root,player))
                    dropResources(core,server,root,l.getBlockEntity(root),player,player.getMainHandItem());
            }
            return super.playerWillDestroy(l,p,s,player);
        }
        @Override protected void onRemove(BlockState s,Level level,BlockPos p,BlockState next,boolean moving){
            if(level instanceof ServerLevel&&!next.is(this)){
                BlockPos root=anchor(p,s);
                var core=level.getBlockState(root);
                if(core.getBlock() instanceof Bulkhead d&&d.contains(core,root,p))level.destroyBlock(root,false);
            }
            super.onRemove(s,level,p,next,moving);
        }
    }

    public static final class Drive extends KineticBlockEntity {
        static final float UNLATCH=.34f;
        float position,previous;
        private float incoming=Float.NaN;
        boolean target,pulse;
        Drive(BlockPos p,BlockState s){super(DRIVE.get(),p,s);}
        Kind kind(){return ((Bulkhead)getBlockState().getBlock()).kind;}
        boolean sealed(){return !target&&position==0&&!getBlockState().getValue(OPEN);}
        boolean powered(){return kind()==Kind.HATCH||getSpeed()!=0||assist||emergency;}
        boolean intact(){
            var s=getBlockState();var d=(Bulkhead)s.getBlock();
            for(int x=-d.kind.radius();x<=d.kind.radius();x++)for(int y=0;y<d.kind.height;y++){
                if(x==0&&y==0)continue;
                var q=part(worldPosition,s,x,y);
                if(!level.hasChunkAt(q)||level.getBlockState(q)!=d.section(s,x,y))return false;
            }
            return true;
        }
        private boolean occupied(){
            var s=getBlockState();int r=kind().radius();
            var box=new AABB(part(worldPosition,s,-r,0)).minmax(new AABB(part(worldPosition,s,r,kind().height-1)));
            return !level.getEntitiesOfClass(LivingEntity.class,box,e->e.isAlive()&&!e.isSpectator()).isEmpty();
        }
        // A matched pair of outward-facing bilges flanks the gate, one on each side of the jamb.
        // The spring closes without power. Rewinding it requires either live pump or the bottom shaft.
        private boolean emergency,assist,rewinding;
        private void monitor(ServerLevel server){
            assist=rewinding=false;
            if(kind()!=Kind.GATE)return;
            var normal=getBlockState().getValue(HORIZONTAL_FACING);
            for(var side:List.of(normal.getClockWise(),normal.getCounterClockWise())){
                var jamb=worldPosition.relative(side,2);
                var a=jamb.relative(normal);var b=jamb.relative(normal.getOpposite());
                if(!level.hasChunkAt(a)||!level.hasChunkAt(b))continue;
                if(!(level.getBlockEntity(a) instanceof BilgePump.Drive one)
                    || !(level.getBlockEntity(b) instanceof BilgePump.Drive two)
                    || one.getBlockState().getValue(HORIZONTAL_FACING)!=normal
                    || two.getBlockState().getValue(HORIZONTAL_FACING)!=normal.getOpposite())continue;
                assist=one.getSpeed()!=0||two.getSpeed()!=0;
                if(one.alarm()||two.alarm()){
                    if(!emergency||target){
                        emergency=true;target=false;notifyUpdate();
                        server.playSound(null,worldPosition,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.9f,.65f);
                    }
                }else if(emergency && one.safe() && two.safe() && (assist||getSpeed()!=0)){
                    emergency=false;
                    if(allowed()){target=true;notifyUpdate();}
                    else emergency=true;
                }
                // Once a powered stroke has started, the two safe bilges release
                // the spring through the end stop. The leaves disappear into the
                // jambs before OPEN clears all nine hitboxes. Derive this from
                // travel so saves stalled partway through a stroke recover too.
                rewinding=target && position>0 && position<1 && one.safe() && two.safe();
                return;
            }
        }
        boolean allowed(){
            if(emergency)return false;
            var dir=getBlockState().getValue(HORIZONTAL_FACING);
            var a=worldPosition.relative(dir);var b=worldPosition.relative(dir.getOpposite());
            if(!level.hasChunkAt(a)||!level.hasChunkAt(b))return false;
            boolean wet=!level.getFluidState(a).isEmpty();
            if(wet!=!level.getFluidState(b).isEmpty())return false;
            if(wet&&(!level.getFluidState(a).is(net.minecraft.tags.FluidTags.WATER)
                ||!level.getFluidState(b).is(net.minecraft.tags.FluidTags.WATER)))return false;
            if(wet && level.getSeaLevel()-worldPosition.getY()>kind().depth)return false;
            if(kind()==Kind.GATE||kind()==Kind.CARGO)for(var side:List.of(dir,dir.getOpposite())){
                var pit=worldPosition.relative(side,kind().radius()+1).below();
                if(!level.hasChunkAt(pit))return false;
                if(level.getBlockEntity(pit) instanceof LockDrain.Pit drain && !drain.permits(this))return false;
            }
            return true;
        }
        void request(ServerLevel server,Player user){
            String issue=null;
            if(!intact())issue="frame";
            else if(!powered())issue="power";
            else if(!target&&!allowed())issue="pressure";
            else if(target&&occupied())issue="blocked";
            if(issue!=null){
                if(user!=null)user.displayClientMessage(Component.translatable("bellwake.gate."+issue),true);
                return;
            }
            target=!target;notifyUpdate();
            server.playSound(null,worldPosition,SoundEvents.IRON_TRAPDOOR_OPEN,SoundSource.BLOCKS,.8f,.65f);
        }
        private void passage(boolean open){
            var s=getBlockState().setValue(OPEN,open);
            if(s==getBlockState())return;
            var d=(Bulkhead)s.getBlock();
            for(int x=-d.kind.radius();x<=d.kind.radius();x++)for(int y=0;y<d.kind.height;y++){
                if(x==0&&y==0)continue;
                level.setBlock(part(worldPosition,s,x,y),d.section(s,x,y),UPDATE_CLIENTS);
            }
            level.setBlock(worldPosition,s,UPDATE_ALL);
        }
        @Override public void tick(){
            super.tick();
            previous=position;
            if(!(level instanceof ServerLevel server)){
                if(!Float.isNaN(incoming)){position=incoming;incoming=Float.NaN;}
                return;
            }
            monitor(server);
            boolean signal=level.hasNeighborSignal(worldPosition);
            if(signal!=pulse){pulse=signal;setChanged();if(signal)request(server,null);}
            boolean spring=target && rewinding && getSpeed()==0;
            if(position==(target?1f:0f)||(!powered()&&!spring)||!intact())return;
            if(target&&!allowed()){target=false;notifyUpdate();return;}
            if(!target && position==1f && occupied())return;
            float step=(emergency?2f:kind()==Kind.HATCH||assist||spring?1f:Math.clamp(Math.abs(getSpeed())/32f,.125f,3f))/kind().ticks;
            if(!target)passage(false);
            position=Math.clamp(position+(target?step:-step),0f,1f);
            if(kind()==Kind.CARGO&&(previous<UNLATCH)!=(position<UNLATCH))
                server.playSound(null,worldPosition.above(2),target?SoundEvents.PISTON_CONTRACT:SoundEvents.PISTON_EXTEND,
                    SoundSource.BLOCKS,.72f,.68f);
            if(position==1)passage(true);
            if(position==0||position==1)server.playSound(null,worldPosition,
                target?SoundEvents.IRON_DOOR_OPEN:SoundEvents.IRON_DOOR_CLOSE,SoundSource.BLOCKS,1f,.7f);
            notifyUpdate();
        }
        @Override protected void write(CompoundTag n,HolderLookup.Provider p,boolean packet){
            n.putBoolean("Emergency",emergency);
            super.write(n,p,packet);n.putFloat("Travel",position);n.putBoolean("OpenTarget",target);n.putBoolean("Pulse",pulse);
        }
        @Override protected void read(CompoundTag n,HolderLookup.Provider p,boolean packet){
            super.read(n,p,packet);
            emergency=n.getBoolean("Emergency");
            float travel=n.contains("Travel")?Math.clamp(n.getFloat("Travel"),0f,1f):getBlockState().getValue(OPEN)?1f:0f;
            if(packet)incoming=travel;
            else{previous=position=travel;incoming=Float.NaN;}
            target=n.getBoolean("OpenTarget");pulse=n.getBoolean("Pulse");
        }
    }
}
