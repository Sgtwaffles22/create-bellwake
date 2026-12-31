package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlock;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import static bellwake.RailDispatch.LINE;

/** One rising edge per desk bell strike. Only the three destination punches
 * hold stamps. Bell Station checks them while the return car is berthed. */
public final class MailPunch extends Block {
    private static final int BELL=0, GLASS=1, FLATS=2, PUMP=3, TEAL=4;
    private static final int[] WIRE={FLATS,TEAL,TEAL,FLATS};
    private static final IntegerProperty ROLE=IntegerProperty.create("role",0,4);
    private static final IntegerProperty STEP=IntegerProperty.create("step",0,3);
    private static final BooleanProperty LIT=BlockStateProperties.LIT, DOWN=BlockStateProperties.POWERED;

    MailPunch(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?14:0));
        registerDefaultState(stateDefinition.any().setValue(ROLE,BELL).setValue(STEP,0)
                .setValue(LIT,false).setValue(DOWN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(ROLE,STEP,LIT,DOWN);
    }

    @Override protected void neighborChanged(BlockState state,Level world,BlockPos p,Block source,BlockPos from,boolean moving){
        if(!(world instanceof ServerLevel l)||!from.equals(p.above()))return;
        var bell=l.getBlockState(from);
        boolean down=AllBlocks.DESK_BELL.has(bell)&&bell.getValue(DeskBellBlock.POWERED);
        if(down==state.getValue(DOWN))return;
        l.setBlock(p,state.setValue(DOWN,down),UPDATE_CLIENTS);
        if(!down)return;
        int key=state.getValue(ROLE),index=key==TEAL?FLATS:key;
        var stop=LINE.get(index);
        var o=p.subtract(stop.local(key==TEAL?-4:-3,16,3));
        var desk=o.offset(stop.local(-3,16,3));
        if(!l.hasChunksAt(desk.offset(-18,0,-18),desk.offset(18,4,18)))return;
        var home=l.getBlockState(desk);
        if(!home.is(this)||home.getValue(ROLE)!=index)return;
        if(home.getValue(LIT)){say(l,p,"open");return;}

        if(!(l.getBlockEntity(stop.desk(o)) instanceof StationBlockEntity be)
                || be.getStation()==null || !be.edgePoint.getGlobalPosition().equals(stop.track(o))){
            say(l,p,"dispatch");return;
        }
        var station=be.getStation();
        var train=station.getPresentTrain();
        var lamp=l.getBlockState(o.offset(stop.local(-8,16,4)));
        if(train==null||train.getCurrentStation()!=station||Math.abs(train.speed)>.02
                ||!lamp.is(Blocks.REDSTONE_LAMP)||!lamp.getValue(LIT)){
            say(l,p,"wait");return;
        }

        switch(index){
            case GLASS -> {
                int gold=ClaimDesk.lever(l,o.offset(stop.local(-14,18,4)));
                int teal=ClaimDesk.lever(l,o.offset(stop.local(-12,18,4)));
                if(gold!=3||teal!=2){say(l,p,"counts",gold,teal);return;}
            }
            case FLATS -> {
                int step=home.getValue(STEP);
                boolean match=key==WIRE[step];
                int next=match?step+1:0;
                l.setBlock(desk,home.setValue(STEP,next%WIRE.length),UPDATE_CLIENTS);
                if(next<WIRE.length){say(l,p,match?"note":"reset",next);return;}
            }
            case PUMP -> {
                var drive=o.offset(stop.local(14,16,5));
                int a=ClaimDesk.speed(l,o.offset(stop.local(12,16,5)));
                int b=ClaimDesk.speed(l,o.offset(stop.local(9,16,5)));
                int rpm=AllBlocks.WATER_WHEEL.has(l.getBlockState(drive))
                        && l.getBlockEntity(drive) instanceof KineticBlockEntity wheel?Math.round(wheel.getSpeed()):0;
                if(rpm==0||a!=-rpm||b!=rpm){say(l,p,"motor",rpm,a,b);return;}
            }
            case BELL -> {
                for(int i=1;i<=PUMP;i++){
                    var other=LINE.get(i);
                    var target=o.offset(other.local(-3,16,3));
                    if(!l.hasChunkAt(target)){say(l,p,"load");return;}
                    var stamp=l.getBlockState(target);
                    if(!stamp.is(this)||stamp.getValue(ROLE)!=i||!stamp.getValue(LIT)){
                        say(l,p,"missing",other.name());return;
                    }
                }
                boolean aboard=train.carriages.stream().map(c->c.anyAvailableEntity())
                    .anyMatch(c->c!=null&&c.getPassengers().stream().anyMatch(ServerPlayer.class::isInstance));
                if(!aboard){say(l,p,"board");return;}
            }
        }
        var pin=o.offset(stop.local(-10,17,4));
        if(!ClaimDesk.release(l,pin,o.offset(stop.local(-11,17,4)))){say(l,p,"jam");return;}
        l.setBlock(desk,l.getBlockState(desk).setValue(LIT,true),UPDATE_CLIENTS);
        l.scheduleTick(desk,this,30);
    }

    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
        if(!s.getValue(LIT))return;
        var stop=LINE.get(s.getValue(ROLE));
        var lid=p.subtract(stop.local(-3,16,3)).offset(stop.local(-11,17,4));
        if(!l.hasChunkAt(lid)){l.scheduleTick(p,this,40);return;}
        if(AllBlocks.LINEAR_CHASSIS.has(l.getBlockState(lid))){
            l.setBlock(p,s.setValue(LIT,false),UPDATE_CLIENTS);
            say(l,p,"jam");return;
        }
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK,lid.getX()+.5,lid.getY()+.5,lid.getZ()+.5,20,.35,.2,.35,.03);
        say(l,p,"open");
    }
    private static void say(ServerLevel l,BlockPos p,String key,Object... args){
        for(var player:l.players())if(player.distanceToSqr(p.getCenter())<256)
            player.displayClientMessage(Component.translatable("bellwake.mail."+key,args),true);
    }
}
