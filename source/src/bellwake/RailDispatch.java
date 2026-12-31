package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlock;
import com.simibubi.create.content.trains.schedule.*;
import com.simibubi.create.content.trains.schedule.condition.ScheduledDelay;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.*;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Commission a single native Create train. No train entities or track graph
 * edits during generation, and no Bellwake tick handler once in service. */
public final class RailDispatch extends Block {
    private static final BooleanProperty LIT=BlockStateProperties.LIT;
    record Stop(String name,int x,int z,int dx,int dz,boolean positive) {
        // Local coordinates shared with ships/stations.py. j points out
        // from the train, opposite the station's four-block target offset.
        BlockPos local(int i,int h,int j){
            int u=-dx/4,v=-dz/4;
            return new BlockPos(x+dx+(i+5)*v+j*u,h,z+dz-(i+5)*u+j*v);
        }
        BlockPos desk(BlockPos o){return o.offset(x,16,z);}
        BlockPos track(BlockPos o){return o.offset(x+dx,13,z+dz);}
        String label(BlockPos o){return name+" "+o.getX()+" "+o.getZ();}
    }
    static final List<Stop> LINE=List.of(
        new Stop("Bell Station",-5,32,0,-4,true),
        new Stop("Glasshouse",-42,-5,4,0,true),
        new Stop("High Tide Flats",5,-43,0,4,false),
        new Stop("Pump Works",42,5,-4,0,false));

    private final boolean freight;

    RailDispatch(boolean freight){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?14:0));
        this.freight=freight;
        registerDefaultState(stateDefinition.any().setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(LIT);}

    private void report(ServerLevel l,BlockPos p,String message){
        for(var player:l.players())if(player.blockPosition().closerThan(p,16))
            player.displayClientMessage(Component.translatable((freight?"bellwake.goods.":"bellwake.rail.")+message),true);
    }

    @Override protected void neighborChanged(BlockState s,Level world,BlockPos p,Block source,BlockPos from,boolean moving){
        if(!(world instanceof ServerLevel l) || !from.equals(p.above()))return;
        var bell=l.getBlockState(from);
        if(!AllBlocks.DESK_BELL.has(bell)||!bell.getValue(DeskBellBlock.POWERED))return;
        if(s.getValue(LIT)){report(l,p,"running");return;}
        if(l.getBlockTicks().hasScheduledTick(p,this))return;
        var o=p.offset(0,-16,-32);
        if(!ready(l,o)){report(l,p,"check");return;}
        for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})connect(l,o,x,z);
        for(var stop:LINE){
            var station=(StationBlockEntity)l.getBlockEntity(stop.desk(o));
            if(station.edgePoint.hasValidTrack())continue;
            var tag=new CompoundTag();
            tag.put("TargetTrack",NbtUtils.writeBlockPos(stop.track(o).subtract(stop.desk(o))));
            tag.putBoolean("TargetDirection",stop.positive);
            tag.putBoolean("Ortho",true);
            station.edgePoint.read(tag,l.registryAccess(),false);
            station.notifyUpdate();
        }
        // Create attaches edge points as the station entities tick.
        report(l,p,"starting");
        l.scheduleTick(p,this,30);
    }

    private boolean ready(ServerLevel l,BlockPos o){
        if(!l.hasChunksAt(o.offset(-43,0,-44),o.offset(43,20,33)))return false;
        for(var stop:LINE){
            if(!(l.getBlockEntity(stop.desk(o)) instanceof StationBlockEntity station)
                    ||station.isAssembling() || (station.edgePoint.hasValidTrack() &&
                    !station.edgePoint.getGlobalPosition().equals(stop.track(o))))return false;
        }
        if(freight&&!FreightDesk.ready(l,o))return false;
        for(int z:new int[]{-39,28})for(int x=-28;x<=28;x++)
            if(!straight(l.getBlockState(o.offset(x,13,z)),TrackShape.XO))return false;
        for(int x:new int[]{-38,38})for(int z=-29;z<=18;z++)
            if(!straight(l.getBlockState(o.offset(x,13,z)),TrackShape.ZO))return false;
        // Don't glue somebody's storage, machines or replacement blocks to
        // the car. Keep the boarding aisle and the seat headroom clear.
        for(int x=-5;x<=3;x++)for(int z=27;z<=29;z++){
            var floor=o.offset(x,15,z);
            boolean cargo=freight&&x>=-1&&x<=2&&z!=28;
            if(cargo&&!(l.getBlockEntity(floor.above()) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity bin
                    &&bin.getLootTable()==null&&bin.isEmpty()))return false;
            for(int dy=-1;dy<=3;dy++){
                if(cargo&&dy==1)continue;
                var state=l.getBlockState(floor.above(dy));
                if(state.hasBlockEntity() && !AllBlocks.SMALL_BOGEY.has(state)
                    && !AllBlocks.TRAIN_CONTROLS.has(state) && !AllBlocks.BLAZE_BURNER.has(state)
                    && !AllBlocks.SEATS.get(DyeColor.RED).has(state))return false;
            }
            if(freight)continue;
            if(x==0 || (z==28 && x>=-3 && x<=2)){
                for(int dy=1;dy<=2;dy++){
                    var space=l.getBlockState(floor.above(dy));
                    if(!space.isAir()&&!space.is(Blocks.WATER))return false;
                }
            }
            if(z!=28 && (x==-2||x==-1||x==1||x==2)
                    && !AllBlocks.SEATS.get(DyeColor.RED).has(l.getBlockState(floor.above())))return false;
        }
        var burner=l.getBlockState(o.offset(-4,16,28));
        var controls=l.getBlockState(o.offset(-5,16,28));
        return AllBlocks.SMALL_BOGEY.has(l.getBlockState(o.offset(-4,14,28)))
            && AllBlocks.SMALL_BOGEY.has(l.getBlockState(o.offset(2,14,28)))
            && AllBlocks.TRAIN_CONTROLS.has(controls) && controls.getValue(ControlsBlock.FACING)==Direction.EAST
            && AllBlocks.BLAZE_BURNER.has(burner) && burner.getValue(BlazeBurnerBlock.HEAT_LEVEL)!=BlazeBurnerBlock.HeatLevel.NONE;
    }

    private String label(Stop stop,BlockPos o){return (freight?"Freight ":"")+stop.label(o);}

    private boolean straight(BlockState s,TrackShape shape){
        return AllBlocks.TRACK.has(s)&&s.getValue(TrackBlock.SHAPE)==shape;
    }

    private void connect(ServerLevel l,BlockPos o,int sx,int sz){
        BlockPos a=o.offset(28*sx,13,sz>0?28:-39),b=o.offset(38*sx,13,sz>0?18:-29);
        var sa=l.getBlockState(a).setValue(TrackBlock.HAS_BE,true);
        var sb=l.getBlockState(b).setValue(TrackBlock.HAS_BE,true);
        l.setBlock(a,sa,UPDATE_CLIENTS);
        l.setBlock(b,sb,UPDATE_CLIENTS);
        var start=(TrackBlockEntity)l.getBlockEntity(a);
        var end=(TrackBlockEntity)l.getBlockEntity(b);
        if(start.getConnections().containsKey(b)&&end.getConnections().containsKey(a))return;
        var track=(ITrackBlock)sa.getBlock();
        Vec3 av=new Vec3(sx,0,0),bv=new Vec3(0,0,sz),up=new Vec3(0,1,0);
        var curve=new BezierConnection(Couple.create(a,b),
            Couple.create(track.getCurveStart(l,a,sa,av),track.getCurveStart(l,b,sb,bv)),
            Couple.create(av,bv),Couple.create(up,up),true,false,track.getMaterial());
        start.addConnection(curve);
        end.addConnection(curve.secondary());
        TrackPropagator.onRailAdded(l,a,sa);
        TrackPropagator.onRailAdded(l,b,sb);
    }

    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
        if(s.getValue(LIT))return;
        var o=p.offset(0,-16,-32);
        if(!ready(l,o)){report(l,p,"check");return;}
        for(var stop:LINE){
            var station=(StationBlockEntity)l.getBlockEntity(stop.desk(o));
            if(station.getStation()==null || station.getStation().getNearestTrain()!=null){
                report(l,p,"check");return;
            }
            station.updateName(label(stop,o));
        }
        var station=(StationBlockEntity)l.getBlockEntity(LINE.getFirst().desk(o));
        var player=l.getNearestPlayer(p.getX()+.5,p.getY()+.5,p.getZ()+.5,16,false);
        if(!station.enterAssemblyMode(player instanceof ServerPlayer owner?owner:null)){report(l,p,"check");return;}
        var glue=new SuperGlueEntity(l,new AABB(o.getX()-5,o.getY()+14,o.getZ()+27,
                o.getX()+4,o.getY()+19,o.getZ()+30));
        try {
            if(!l.addFreshEntity(glue)){report(l,p,"check");return;}
            station.lastDisassembledTrainName=Component.literal(freight?"Bellwake Freight":"Tide Line");
            station.assemble(player==null?null:player.getUUID());
        } finally {
            if(glue.isAlive())glue.discard();
            station.exitAssemblyMode();
        }
        var train=station.getStation().getPresentTrain();
        if(train==null){report(l,p,"check");return;}
        if(freight)FreightDesk.commission(l,o);
        var schedule=new Schedule();
        schedule.cyclic=true;
        for(var stop:LINE){
            var dest=new DestinationInstruction();
            dest.getData().putString("Text",label(stop,o));
            var delay=new ScheduledDelay();
            delay.getData().putInt("Value",7);
            delay.getData().putInt("TimeUnit",1);
            schedule.entries.add(new ScheduleEntry(dest,List.of(List.of(delay))));
        }
        train.runtime.setSchedule(schedule,true);
        Create.RAILWAYS.markTracksDirty();
        l.setBlockAndUpdate(p,s.setValue(LIT,true));
        report(l,p,"running");
    }
}
