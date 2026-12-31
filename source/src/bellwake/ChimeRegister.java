package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlockEntity;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlock;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.util.RandomSource;

/** Memory beneath the three Create desk bells. No world-wide flags or chunk tickets. */
public final class ChimeRegister extends Block {
    private static final IntegerProperty NOTE=IntegerProperty.create("note",1,3);
    private static final BooleanProperty LIT=BlockStateProperties.LIT;
    private static final BooleanProperty DOWN=BlockStateProperties.POWERED;
    // From the middle desk. Read the stamped numbers in the order shown at the flats.
    private static final int[] DESKS={4,-4,0};

    ChimeRegister() {
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?14:0));
        registerDefaultState(stateDefinition.any().setValue(NOTE,1).setValue(LIT,false).setValue(DOWN,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(NOTE,LIT,DOWN);
    }
    @Override protected void neighborChanged(BlockState s,Level world,BlockPos p,Block source,BlockPos from,boolean moving){
        if (!(world instanceof ServerLevel level) || !from.equals(p.above())) return;
        var bell=level.getBlockState(from);
        boolean pressed=AllBlocks.DESK_BELL.has(bell) && bell.getValue(DeskBellBlock.POWERED);
        if(pressed==s.getValue(DOWN))return;
        level.setBlock(p,s.setValue(DOWN,pressed),Block.UPDATE_CLIENTS);
        if(!pressed)return;
        int index=s.getValue(NOTE)-1;
        BlockPos center=p.offset(-DESKS[index],0,0);
        if(!level.hasChunksAt(center.offset(-5,0,-15),center.offset(4,5,0)))return;
        int next=0;
        for(int i=0;i<DESKS.length;i++){
            var state=level.getBlockState(center.offset(DESKS[i],0,0));
            if(!state.is(this)||state.getValue(NOTE)!=i+1)return;
            if(state.getValue(LIT))next++;
        }
        if(next==3)return;
        BlockPos clock=center.offset(-5,3,-7);
        if(!AllBlocks.CUCKOO_CLOCK.has(level.getBlockState(clock))
            || !(level.getBlockEntity(clock) instanceof KineticBlockEntity drive)||drive.getSpeed()==0){
            feedback(level,center,"stopped");
            return;
        }
        if(index!=next){
            reset(level,center);
            feedback(level,center,"reset");
            return;
        }
        if(index==2){
            BlockPos valve=center.offset(-1,4,-4);
            if(!(level.getBlockEntity(valve.below()) instanceof MechanicalBearingBlockEntity)
                || !(level.getBlockEntity(valve) instanceof ValveHandleBlockEntity handle)
                || !AllBlocks.LINEAR_CHASSIS.has(level.getBlockState(valve.below(2)))){
                feedback(level,center,"jam");
                return;
            }
            handle.angleInput.setValue(90);
            if(!handle.activate(true)){feedback(level,center,"jam");return;}
            level.scheduleTick(center,this,24);
        }
        level.setBlock(p,level.getBlockState(p).setValue(LIT,true),Block.UPDATE_CLIENTS);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.getX()+.5,p.getY()+1,p.getZ()+.5,12,.32,.24,.32,.04);
    }
    private void reset(ServerLevel level,BlockPos center){
        for(int dx:DESKS){
            var pos=center.offset(dx,0,0);
            var state=level.getBlockState(pos);
            if(state.is(this))level.setBlock(pos,state.setValue(LIT,false),Block.UPDATE_CLIENTS);
        }
    }
    private static void feedback(ServerLevel level,BlockPos center,String key){
        level.playSound(null,center,SoundEvents.COPPER_BREAK,SoundSource.BLOCKS,.55f,.6f);
        for(var player:level.players())if(player.distanceToSqr(center.getCenter())<144)
            player.displayClientMessage(Component.translatable("bellwake.vault."+key),true);
    }
    @Override protected void tick(BlockState s,ServerLevel level,BlockPos pos,RandomSource random){
        if(s.getValue(NOTE)!=3||!s.getValue(LIT))return;
        if(!level.hasChunksAt(pos.offset(-4,0,-13),pos.offset(4,4,0))){
            level.scheduleTick(pos,this,40);
            return;
        }
        // The valve might have turned against a damaged or obstructed bearing.
        // Do not leave a closed door permanently marked as solved.
        if(AllBlocks.LINEAR_CHASSIS.has(level.getBlockState(pos.offset(0,1,-4)))){
            reset(level,pos);
            feedback(level,pos,"jam");
            return;
        }
        var fourth=pos.offset(0,4,-13);
        if(level.getBlockEntity(fourth) instanceof DeskBellBlockEntity bell){
            ((DeskBellBlock)bell.getBlockState().getBlock()).playSound(null,level,fourth);
            bell.ding();
            level.playSound(null,pos,SoundEvents.BELL_RESONATE,SoundSource.BLOCKS,1f,.85f);
        }
    }
}
