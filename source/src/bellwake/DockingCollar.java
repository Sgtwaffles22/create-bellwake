package bellwake;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;

/** A double seal. The roof stays solid even during a transfer or a chunk unload. */
public final class DockingCollar extends HorizontalKineticBlock implements IBE<DockingCollar.Port> {
    static final BooleanProperty READY=BlockStateProperties.LIT;
    static final int CYCLING=10, OPEN=11, UNPOWERED=12, OBSTRUCTED=13;

    DockingCollar(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).pushReaction(PushReaction.BLOCK)
            .lightLevel(s->s.getValue(READY)?13:3));
        registerDefaultState(defaultBlockState().setValue(READY,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        super.createBlockStateDefinition(builder);
        builder.add(READY);
    }
    @Override public Direction.Axis getRotationAxis(BlockState state){return state.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader level,BlockPos pos,BlockState state,Direction face){
        return face.getAxis()==getRotationAxis(state);
    }
    @Override public Class<Port> getBlockEntityClass(){return Port.class;}
    @Override public BlockEntityType<Port> getBlockEntityType(){return BellWinch.PORT.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState state){return true;}
    @Override protected int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos){
        return state.getValue(READY)?15:0;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        super.appendHoverText(stack,ctx,lines,flag);
        lines.add(Component.translatable("bellwake.collar.place"));
        lines.add(Component.translatable("bellwake.collar.drive"));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(p.isSecondaryUseActive())return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(p.isSpectator() || !p.isAlive() || p.isPassenger() || !p.canInteractWithBlock(pos,0)
            || !level.mayInteract(p,pos) || !(level.getBlockEntity(pos) instanceof Port port))return InteractionResult.FAIL;
        if(hit.getDirection()!=Direction.DOWN){
            p.displayClientMessage(Component.translatable("bellwake.collar.align",Integer.toString(pos.getX()),Integer.toString(pos.getZ())),false);
            return InteractionResult.CONSUME;
        }
        var bell=port.cabin();
        String problem="empty";
        if(bell!=null){
            int status=port.status(bell);
            if(status==OPEN && port.inside(p)){
                if(bell.interact(p,InteractionHand.MAIN_HAND).consumesAction())return InteractionResult.CONSUME;
                problem="busy";
            }else problem=status==UNPOWERED?"power":status==CYCLING?"cycle":"room";
        }
        p.displayClientMessage(Component.translatable("bellwake.collar."+problem),true);
        return InteractionResult.CONSUME;
    }

    // Only voluntary exits use the lock. Never cancel death, removal or a rescue teleport.
    static void interlock(EntityMountEvent event){
        if(!event.isDismounting() || !(event.getEntityBeingMounted() instanceof DivingBell bell)
            || !(event.getEntityMounting() instanceof Player p) || !p.isShiftKeyDown()
            || !p.isAlive() || p.isSpectator() || !bell.isAlive() || !(bell.level() instanceof ServerLevel level))return;
        if(level.getBlockEntity(bell.blockPosition().below()) instanceof Port port && port.aligned(bell)
                && port.lock.installed && (port.exit(bell,p)==null || !bell.stationary())){
            event.setCanceled(true);
            p.displayClientMessage(Component.translatable("bellwake.lock.wait"),true);
        }
    }

    static Port beneath(DivingBell bell){
        if(bell.level() instanceof ServerLevel level && bell.stationary() && bell.cable()>.001
            && level.getBlockEntity(bell.blockPosition().below()) instanceof Port port && port.aligned(bell))return port;
        return null;
    }
    public static final class Port extends KineticBlockEntity {
        private int idleTicks;
        private int vacantTicks;
        // Never restore transfer permission from NBT. Even the same cabin has to seal again after reload.
        private UUID occupant;
        private float seal;
        final BellAirlock lock;
        private int cycle=CYCLING;
        @Override protected void write(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.write(tag,provider,packet);
            lock.write(tag);
        }
        @Override protected void read(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.read(tag,provider,packet);
            lock.read(tag);
        }
        boolean release(DivingBell bell,boolean emergency){
            if(!aligned(bell) || !lock.installed)return true;
            seal=0;
            ready(false);
            int before=lock.chamber;
            cycle=lock.cycle((ServerLevel)level,bell,emergency?64:supply(bell),true);
            if(lock.chamber!=before)setChanged();
            bell.report(lock);
            return cycle==OPEN;
        }
        private void ready(boolean value){
            if(value==getBlockState().getValue(READY))return;
            level.setBlockAndUpdate(worldPosition,getBlockState().setValue(READY,value));
            level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
        }
        private static final int FULL=640;
        Port(BlockPos pos,BlockState state){super(BellWinch.PORT.get(),pos,state);lock=new BellAirlock(pos);}
        private boolean aligned(DivingBell bell){
            return bell.position().distanceToSqr(Vec3.atBottomCenterOf(worldPosition.above()))<1e-8;
        }
        private DivingBell cabin(){
            var bells=level.getEntitiesOfClass(DivingBell.class,new AABB(worldPosition.above()),
                b->b.isAlive() && b.stationary() && b.cable()>.001 && aligned(b));
            return bells.size()==1?bells.getFirst():null;
        }
        // The tether carries compressed air, never rotation. A station shaft is an
        // independent supply and cannot back-drive the surface motor.
        private float supply(DivingBell bell){
            if(bell.released())return 0;
            if(!level.hasChunkAt(bell.anchor()) || !(level.getBlockEntity(bell.anchor()) instanceof BellWinch.Drive drive)
                || drive.cabin((ServerLevel)level)!=bell)return 0;
            float pump=level.getBlockState(bell.anchor().above()).isAir()?Math.abs(drive.getSpeed()):0;
            return Math.min(64,Math.max(pump,Math.abs(getSpeed())));
        }
        private BlockPos landing(){
            if(!level.hasChunksAt(worldPosition.offset(-1,0,-1),worldPosition.offset(1,0,1)))return null;
            for(var p:BlockPos.betweenClosed(worldPosition.offset(-1,0,-1),worldPosition.offset(1,0,1))){
                var s=level.getBlockState(p);
                if(!s.getFluidState().isEmpty() || !s.isCollisionShapeFullBlock(level,p))return null;
            }
            for(int i=1;i<=6;i++){
                var p=worldPosition.below(i);
                var s=level.getBlockState(p);
                if(!s.isAir())return i>=3 && s.isCollisionShapeFullBlock(level,p) && s.getFluidState().isEmpty()?p.above():null;
            }
            return null;
        }
        private boolean inside(Player p){
            var floor=landing();
            return floor!=null && p.getY()>=floor.getY() && p.getEyeY()<worldPosition.getY()
                && level.getFluidState(p.blockPosition()).isEmpty()
                && level.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(),Vec3.atBottomCenterOf(worldPosition),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,p))
                    .getType()==HitResult.Type.MISS;
        }
        int status(DivingBell bell){
            if(landing()==null)return OBSTRUCTED;
            if(supply(bell)==0)return UNPOWERED;
            if(cycle==OBSTRUCTED)return OBSTRUCTED;
            return bell.stationary() && bell.getUUID().equals(occupant) && seal>=FULL
                && lock.safe((ServerLevel)level,bell)?OPEN:CYCLING;
        }
        int display(DivingBell bell){
            int state=status(bell);
            if(state==OPEN && bell.getFirstPassenger() instanceof Player p && destination(p)==null)return OBSTRUCTED;
            return state;
        }
        Vec3 exit(DivingBell bell,LivingEntity rider){
            if(!(rider instanceof Player p) || !p.isAlive() || status(bell)!=OPEN)return null;
            return destination(p);
        }
        private Vec3 destination(Player p){
            if(!level.mayInteract(p,worldPosition))return null;
            var feet=landing();
            if(feet==null)return null;
            // An adjacent free tile lets the second passenger follow immediately.
            for(var at:List.of(feet,feet.north(),feet.south(),feet.east(),feet.west())){
                var dest=Vec3.atBottomCenterOf(at);
                var box=p.getDimensions(Pose.STANDING).makeBoundingBox(dest);
                if(!level.getBlockState(at.below()).isFaceSturdy(level,at.below(),Direction.UP)
                    || !level.getBlockState(at).isAir() || !level.getBlockState(at.above()).isAir()
                    || !level.getWorldBorder().isWithinBounds(box) || !level.noCollision(p,box)
                    || !level.getEntitiesOfClass(LivingEntity.class,box,e->e!=p && e.isAlive() && !e.isSpectator()).isEmpty())continue;
                return dest;
            }
            return null;
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel))return;
            boolean lit=getBlockState().getValue(READY);
            if(occupant==null && !lit && idleTicks-->0)return;
            // A newly fitted collar beneath the original shutter must still use the lock.
            if(!lock.installed && level.getBlockState(worldPosition.above(5)).is(Bellwake.SHUTTER.get())){
                lock.installed=true;
                setChanged();
            }
            if(lock.installed){
                int previous=lock.station;
                lock.sampleRoom((ServerLevel)level);
                if(previous!=lock.station)setChanged();
            }
            idleTicks=4;
            var bell=cabin();
            UUID id=bell==null?null:bell.getUUID();
            if(id==null || !id.equals(occupant))seal=0;
            occupant=id;
            float speed=bell==null || landing()==null?0:supply(bell);
            int before=lock.chamber;
            cycle=bell==null?CYCLING:lock.cycle((ServerLevel)level,bell,speed,false);
            // A broken winch can leave an empty sealed house. A replacement
            // drive on the same axis can prime it before the new bell arrives.
            if(lock.installed && bell==null && lock.chamber>=0 &&
                    level.getEntitiesOfClass(DivingBell.class,new AABB(worldPosition.above())).isEmpty()){
                if(++vacantTicks>=8 && !level.getFluidState(worldPosition.above(5).east()).isSource()){
                    var drive=DockingPanel.line((ServerLevel)level,worldPosition);
                    var replacement=drive==null?null:drive.cabin((ServerLevel)level);
                    if(replacement!=null)lock.cycle((ServerLevel)level,replacement,supply(replacement),true);
                }
            }else vacantTicks=0;
            if(before!=lock.chamber)setChanged();
            if(bell!=null && lock.installed)bell.report(lock);
            seal=speed==0 || cycle!=OPEN?0:Math.min(FULL,seal+speed);
            if(!lit && seal>=FULL)bell.playSound(DiveAudio.PURGE.get(),.7f,1.24f);
            ready(seal>=FULL);
        }
    }
}
