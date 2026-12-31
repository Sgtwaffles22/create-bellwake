package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlockEntity;
import com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;

/** Local comparator under a Create desk bell. All offsets are relative to the
 * claim desk in ships/districts.py. No polling, player flags or chunk tickets. */
public final class ClaimDesk extends Block {
    private static final int FARES=0, GOVERNOR=1, NURSERY=2, RECITAL=3, FIRST_KEY=4;
    private static final int[] SCORE={0,2,1,2,0};
    private static final IntegerProperty ROLE=IntegerProperty.create("role",0,6);
    private static final IntegerProperty STEP=IntegerProperty.create("step",0,SCORE.length-1);
    private static final BooleanProperty LIT=BlockStateProperties.LIT, DOWN=BlockStateProperties.POWERED;

    ClaimDesk(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s -> s.getValue(LIT)?14:0));
        registerDefaultState(stateDefinition.any().setValue(ROLE,FARES).setValue(STEP,0)
            .setValue(LIT,false).setValue(DOWN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(ROLE,STEP,LIT,DOWN);
    }

    @Override protected void neighborChanged(BlockState state,Level world,BlockPos p,Block source,BlockPos from,boolean moving){
        if (!(world instanceof ServerLevel l) || !from.equals(p.above())) return;
        var bell=l.getBlockState(from);
        boolean down=AllBlocks.DESK_BELL.has(bell) && bell.getValue(DeskBellBlock.POWERED);
        if(down==state.getValue(DOWN)) return;
        l.setBlock(p,state.setValue(DOWN,down),UPDATE_CLIENTS);
        if(!down) return;
        int role=state.getValue(ROLE);
        boolean key=role>=FIRST_KEY;
        BlockPos desk=key?p.offset(4-2*(role-FIRST_KEY),0,-2):p;
        if(!l.hasChunksAt(desk.offset(-10,0,-1),desk.offset(4,4,5))) return;
        var home=l.getBlockState(desk);
        if(!home.is(this) || (key && home.getValue(ROLE)!=RECITAL)) return;
        if(home.getValue(LIT)){say(l,desk,"open");return;}
        switch(role){
            case FARES -> {
                int a=lever(l,desk.offset(-2,3,5)), b=lever(l,desk.offset(0,3,5)), c=lever(l,desk.offset(2,3,5));
                if(a!=2 || b!=4 || c!=1){say(l,desk,"fares",a,b,c);return;}
            }
            case GOVERNOR -> {
                int a=speed(l,desk.offset(-7,1,0)), b=speed(l,desk.offset(-4,1,0)), c=speed(l,desk.offset(-1,1,0));
                if(a>=0 || b>=0 || c<=0){say(l,desk,"shafts",a,b,c);return;}
            }
            case NURSERY -> {
                int a=water(l,desk.offset(-5,1,0)), b=water(l,desk.offset(-2,1,0));
                if(a!=0 || b<1000){say(l,desk,"water",a,b);return;}
            }
            case RECITAL -> {say(l,desk,"score",home.getValue(STEP));return;}
            default -> {
                int step=home.getValue(STEP);
                boolean match=SCORE[step]==role-FIRST_KEY;
                int next=match?step+1:0;
                l.setBlock(desk,home.setValue(STEP,next%SCORE.length),UPDATE_CLIENTS);
                if(next<SCORE.length){say(l,desk,match?"beat":"reset",next);return;}
            }
        }
        // The two attached chassis form a bolt resting across the chest lid.
        var pin=desk.offset(3,1,0);
        if(!release(l,pin,pin.west())){say(l,desk,"jam");return;}
        l.setBlock(desk,l.getBlockState(desk).setValue(LIT,true),UPDATE_CLIENTS);
        l.scheduleTick(desk,this,30);
    }

    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
        if(!s.getValue(LIT))return;
        BlockPos lid=p.offset(2,1,0);
        if(!l.hasChunksAt(p,lid.east())){l.scheduleTick(p,this,40);return;}
        if(AllBlocks.LINEAR_CHASSIS.has(l.getBlockState(lid))){
            l.setBlock(p,s.setValue(LIT,false),UPDATE_CLIENTS);
            say(l,p,"jam");
            return;
        }
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK,lid.getX()+.5,lid.getY()+.4,lid.getZ()+.5,18,.28,.24,.28,.02);
        say(l,p,"open");
    }

    static boolean release(ServerLevel l,BlockPos pin,BlockPos lid){
        if(!AllBlocks.LINEAR_CHASSIS.has(l.getBlockState(pin)) ||
           !AllBlocks.LINEAR_CHASSIS.has(l.getBlockState(lid)) ||
           !(l.getBlockEntity(pin.above()) instanceof MechanicalBearingBlockEntity) ||
           !(l.getBlockEntity(pin.above(2)) instanceof ValveHandleBlockEntity valve))return false;
        valve.angleInput.setValue(90);
        return valve.activate(true);
    }

    static int lever(ServerLevel l,BlockPos p){
        return l.getBlockEntity(p) instanceof AnalogLeverBlockEntity v?v.getState():-1;
    }
    static int speed(ServerLevel l,BlockPos p){
        return AllBlocks.COGWHEEL.has(l.getBlockState(p)) && l.getBlockEntity(p) instanceof KineticBlockEntity k
            ? Math.round(k.getSpeed()):0;
    }
    private static int water(ServerLevel l,BlockPos p){
        if(!(l.getBlockEntity(p) instanceof FluidTankBlockEntity tank))return -1;
        var fluid=tank.getTankInventory().getFluid();
        return fluid.isEmpty() || fluid.getFluid()==Fluids.WATER ? fluid.getAmount() : -1;
    }
    private static void say(ServerLevel l,BlockPos p,String key,Object... args){
        for(var player:l.players())if(player.distanceToSqr(p.getCenter())<144)
            player.displayClientMessage(Component.translatable("bellwake.claim."+key,args),true);
    }
}
