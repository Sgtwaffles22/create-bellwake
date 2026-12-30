package bellwake;

import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A sealed, latched source for flooded circuits. No redstone dust needed underwater. */
public final class Relay extends Block {
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    Relay() {
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?13:0));
        registerDefaultState(stateDefinition.any().setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {b.add(LIT);}
    @Override protected boolean isSignalSource(BlockState state){return true;}
    @Override protected int getSignal(BlockState state,BlockGetter level,BlockPos pos,Direction dir){
        return state.getValue(LIT)?15:0;
    }
}
