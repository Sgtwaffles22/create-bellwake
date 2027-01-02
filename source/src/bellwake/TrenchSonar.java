package bellwake;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

/** A chart gives a bearing at any range. A lock requires a live return in a loaded chunk. */
public final class TrenchSonar extends HorizontalKineticBlock implements IBE<TrenchSonar.Receiver> {
    static final BooleanProperty RUNNING=BlockStateProperties.LIT,LOCK=BlockStateProperties.POWERED;
    TrenchSonar(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(RUNNING)?6:0));
        registerDefaultState(defaultBlockState().setValue(RUNNING,false).setValue(LOCK,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(RUNNING,LOCK);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){
        return d==s.getValue(HORIZONTAL_FACING).getOpposite();
    }
    @Override public Class<Receiver> getBlockEntityClass(){return Receiver.class;}
    @Override public BlockEntityType<Receiver> getBlockEntityType(){return BellWinch.SONAR.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){
        return l.getBlockEntity(p) instanceof Receiver r && r.active()?r.signal:0;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,List<Component> lines,TooltipFlag f){
        super.appendHoverText(stack,c,lines,f);
        lines.add(Component.translatable("bellwake.sonar.tip"));
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!stack.is(Bellwake.CHART.get()))return super.useItemOn(stack,s,l,pos,player,hand,hit);
        if(l instanceof ServerLevel level && !player.isSpectator() && level.mayInteract(player,pos)
            && level.getBlockEntity(pos) instanceof Receiver r){
            var tag=TrenchChart.data(stack);
            if(!tag.contains("Collar") || !level.dimension().location().toString().equals(tag.getString("Sea")))
                player.displayClientMessage(Component.translatable("bellwake.sonar.invalid"),true);
            else{
                r.course=BlockPos.of(tag.getLong("Collar"));
                r.sweep=0;
                r.setChanged();
                player.displayClientMessage(r.reading(level),false);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit){
        if(l instanceof ServerLevel level && !player.isSpectator() && level.mayInteract(player,pos)
            && level.getBlockEntity(pos) instanceof Receiver r){
            if(player.isShiftKeyDown()){
                r.course=null;r.sweep=0;r.setChanged();
            }else if(r.course==null)r.sweep=20*30;
            player.displayClientMessage(r.reading(level),false);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    public static final class Receiver extends KineticBlockEntity {
        private BlockPos course;
        private int signal,delay,sweep;
        // Track a saved course continuously. Uncharted pings idle after 30 s
        // unless an external drive is asking for a continuous local search.
        boolean active(){return course!=null || sweep>0 || getSpeed()!=0;}
        Receiver(BlockPos pos,BlockState state){super(BellWinch.SONAR.get(),pos,state);}
        @Override protected void write(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.write(tag,provider,packet);
            if(course!=null)tag.putLong("Course",course.asLong());
        }
        @Override protected void read(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.read(tag,provider,packet);
            course=tag.contains("Course")?BlockPos.of(tag.getLong("Course")):null;
        }
        private BellWinch.Drive nearest(ServerLevel level){
            BellWinch.Drive found=null;
            for(int x=(worldPosition.getX()-12)>>4;x<=(worldPosition.getX()+12)>>4;x++)
                for(int z=(worldPosition.getZ()-12)>>4;z<=(worldPosition.getZ()+12)>>4;z++){
                    var chunk=level.getChunkSource().getChunkNow(x,z);
                    if(chunk==null)continue;
                    for(var tile:chunk.getBlockEntities().values()){
                        if(!(tile instanceof BellWinch.Drive rig) || rig.isRemoved())continue;
                        double dist=worldPosition.distSqr(rig.getBlockPos());
                        if(dist<=144 && (found==null || dist<worldPosition.distSqr(found.getBlockPos())))found=rig;
                    }
                }
            return found;
        }
        private BlockPos echo(ServerLevel level){
            var station=level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(Bellwake.id("trench_station"));
            if(station==null)return null;
            var center=new ChunkPos(worldPosition);
            BlockPos best=null;
            double range=64*64;
            for(int x=center.x-4;x<=center.x+4;x++)for(int z=center.z-4;z<=center.z+4;z++){
                var chunk=level.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                var start=chunk.getStartForStructure(station);
                if(start==null || !start.isValid())continue;
                var p=DeepStation.collar(chunk.getPos(),start.getPieces().getFirst());
                double d=p.atY(worldPosition.getY()).distSqr(worldPosition);
                if(d<=range && level.getBlockEntity(p) instanceof DockingCollar.Port){best=p;range=d;}
            }
            return best;
        }
        private Component reading(ServerLevel level){
            if(!active())return display(level,0,"off");
            var target=course==null?echo(level):course;
            if(target==null)return display(level,0,"search");
            var rig=nearest(level);
            var tip=rig==null?worldPosition:rig.dropColumn();
            int dx=target.getX()-tip.getX(),dz=target.getZ()-tip.getZ();
            int strength=Math.max(1,14-(int)Math.ceil(Math.hypot(dx,dz)/4));
            if(rig==null)return display(level,strength,"build",target.getX(),target.getZ(),dx,dz);
            if(dx!=0 || dz!=0)return display(level,strength,"move",dx,dz,tip.getX(),tip.getZ());
            int drop=tip.getY()-target.getY()-4;
            if(drop<=0 || drop>Pressure.limit(Diving.Suit.BREAKER,level.getMinBuildHeight()))
                return display(level,14,"length",drop);
            if(!level.hasChunkAt(target) || !(level.getBlockEntity(target) instanceof DockingCollar.Port))return display(level,14,"missing");
            if(rig.getSpeed()==0 || !level.getBlockState(rig.getBlockPos().above()).isAir())return display(level,14,"drive");
            return display(level,15,"lock",target.getX(),target.getZ(),drop);
        }
        private Component display(ServerLevel l,int next,String key,Object... args){
            int previous=signal;
            signal=next;
            var state=getBlockState();
            var now=state.setValue(RUNNING,active()).setValue(LOCK,next==15);
            if(now.getValue(RUNNING) && !state.getValue(RUNNING))DeepSounds.ping(l,worldPosition);
            if(next==15 && previous!=15 && course!=null && l.hasChunkAt(course))DeepSounds.ping(l,course);
            if(now!=state)l.setBlockAndUpdate(worldPosition,now);
            if(next!=previous){
                l.updateNeighbourForOutputSignal(worldPosition,now.getBlock());
                if(next>0)l.playSound(null,worldPosition,SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.BLOCKS,.35f,.6f+next*.065f);
            }
            return Component.translatable("bellwake.sonar."+key,args);
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel l))return;
            if(sweep>0)sweep--;
            if(--delay<=0 || getBlockState().getValue(RUNNING)!=active()){
                delay=20;
                if(active() || signal!=0 || getBlockState().getValue(RUNNING))reading(l);
            }
        }
    }
}
