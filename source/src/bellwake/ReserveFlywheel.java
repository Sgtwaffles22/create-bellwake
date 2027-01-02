package bellwake;

import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** An inline Create shaft with a spring clutch. The emergency output runs on the real kinetic network. */
public final class ReserveFlywheel extends HorizontalKineticBlock implements IBE<ReserveFlywheel.Rotor> {
    static final int RPM=16, CAPACITY=19200;
    ReserveFlywheel(){
        super(Properties.ofFullCopy(Blocks.IRON_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK)
            .lightLevel(s->s.getValue(LIT)?6:0));
        registerDefaultState(defaultBlockState().setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        var face=ctx.getClickedFace();
        if(!face.getAxis().isHorizontal())face=ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(HORIZONTAL_FACING,face);
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){return getRotationAxis(s)==d.getAxis();}
    @Override public Class<Rotor> getBlockEntityClass(){return Rotor.class;}
    @Override public BlockEntityType<Rotor> getBlockEntityType(){return BellWinch.INERTIA.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){
        return l.getBlockEntity(p) instanceof Rotor r?r.marker():0;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player a,BlockHitResult hit){
        if(l instanceof ServerLevel server && l.getBlockEntity(p) instanceof Rotor r){
            if(a.isShiftKeyDown() && a.getMainHandItem().isEmpty() && !a.isSpectator() && a.mayBuild()
                    && l.mayInteract(a,p))r.wind(server,a);
            a.displayClientMessage(r.status(),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.inertia.tip"));
        lines.add(Component.translatable("bellwake.inertia.bilge"));
    }
    public static final class Rotor extends GeneratingKineticBlockEntity {
        private float charge;
        private int sign=1,settle,tail;
        private boolean active;
        private long nextStroke;
        // One deliberate hand stroke stores one second of output. The wheel
        // still needs real work and can never recharge from its own rotation.
        private void wind(ServerLevel server,Player user){
            if(active || hasSource() || charge>=CAPACITY || server.getGameTime()<nextStroke)return;
            nextStroke=server.getGameTime()+20;
            charge=Math.min(CAPACITY,charge+40*RPM);
            user.causeFoodExhaustion(.1f);
            notifyUpdate();
            server.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            server.playSound(null,worldPosition,DiveAudio.SWITCH.get(),SoundSource.BLOCKS,.42f,.85f+percent()*.003f);
        }
        Rotor(BlockPos pos,BlockState state){super(BellWinch.INERTIA.get(),pos,state);}
        @Override public float getGeneratedSpeed(){return active?sign*RPM:0;}
        int marker(){return charge<2*RPM?0:(int)Math.ceil(15d*charge/CAPACITY);}
        int percent(){return charge<2*RPM?0:Math.max(1,(int)(100*charge/CAPACITY));}
        boolean braked(){return level.hasNeighborSignal(worldPosition);}
        private Component status(){
            String mode=braked()?"braked":isOverStressed()?"overload":
                active?"running":charge>=CAPACITY?"full":getSpeed()!=0?"charging":charge>=2*RPM?"ready":"empty";
            return Component.translatable("bellwake.inertia."+mode,percent(),(int)Math.ceil((int)(charge/(2*RPM))/20d));
        }
        @Override public boolean addToGoggleTooltip(List<Component> lines,boolean sneaking){
            super.addToGoggleTooltip(lines,sneaking);
            lines.add(Component.literal("    ").append(status()));
            return true;
        }
        @Override protected void write(CompoundTag n,HolderLookup.Provider lookup,boolean packet){
            super.write(n,lookup,packet);
            n.putFloat("Inertia",charge);
            n.putBoolean("Reverse",sign<0);
            n.putBoolean("Discharging",active);
        }
        @Override protected void read(CompoundTag n,HolderLookup.Provider lookup,boolean packet){
            super.read(n,lookup,packet);
            float stored=n.getFloat("Inertia");
            charge=Float.isFinite(stored)?Math.clamp(stored,0,CAPACITY):0;
            sign=n.getBoolean("Reverse")?-1:1;
            active=n.getBoolean("Discharging");
        }
        // Do not let one wheel slowly wind another on the same network, even through a gear train.
        private boolean driven(){
            if(!hasSource() || getSpeed()==0 || !hasNetwork())return false;
            boolean powered=false;
            for(var k:getOrCreateNetwork().sources.keySet()){
                if(k==this || !k.isSource())continue;
                if(k instanceof Rotor)return false;
                powered=true;
            }
            return powered;
        }
        private boolean callsForPower(){
            var f=getBlockState().getValue(HORIZONTAL_FACING);
            boolean bilge=false;
            for(var d:List.of(f,f.getOpposite())){
                var q=worldPosition.relative(d);
                if(!level.hasChunkAt(q))return false;
                if(level.getBlockEntity(q) instanceof BilgePump.Drive pump &&
                    pump.getBlockState().getValue(HORIZONTAL_FACING)==d.getOpposite()){
                    bilge=true;
                    if(pump.reserveDemand()){
                        tail=8; // leave enough shaft travel to release the spring on the paired gate
                        return true;
                    }
                }
            }
            if(!bilge)return true;
            if(tail==0)return false;
            tail--;return true;
        }
        private void engage(boolean enabled){
            if(active==enabled)return;
            active=enabled;
            reActivateSource=false;
            updateGeneratedRotation();
            level.playSound(null,worldPosition,enabled?DiveAudio.ENGAGE.get():DiveAudio.BRAKE.get(),
                SoundSource.BLOCKS,.48f,enabled?.87f:1.18f);
            setChanged();
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel) || isRemoved())return;
            int old=marker();
            float previous=charge;
            // Let Create finish removing a stopped source before engaging the secondary drive.
            if(hasSource()){
                engage(false);
                settle=3;
                if((charge<CAPACITY || sign*getSpeed()<0) && driven()){
                    sign=getSpeed()<0?-1:1;
                    charge=Math.min(CAPACITY,charge+Math.abs(getSpeed()));
                }
            }else if(settle>0){settle--;}
            else{
                boolean run=charge>=2*RPM && !braked() && callsForPower();
                engage(run);
                // Four SU per rpm to charge. Twelve gross, eight net per rpm while unwinding.
                if(active)charge-=2*RPM;
            }
            if(previous!=charge)setChanged();
            boolean lit=charge>=2*RPM || active;
            if(getBlockState().getValue(LIT)!=lit)level.setBlockAndUpdate(worldPosition,getBlockState().setValue(LIT,lit));
            if(old!=marker() || (previous!=charge && (int)previous/320!=(int)charge/320)){
                sendData();
                if(old!=marker())level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            }
        }
    }
}
