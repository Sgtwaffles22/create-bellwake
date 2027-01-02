package bellwake;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;

/** Captive roof leaves. The open aperture is water, including for collision and sonar. */
final class LockShutter extends Block {
    LockShutter(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(BlockStateProperties.OPEN);
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return state.getValue(BlockStateProperties.OPEN)?Shapes.empty():Shapes.block();
    }
    @Override protected RenderShape getRenderShape(BlockState state){
        return state.getValue(BlockStateProperties.OPEN)?RenderShape.INVISIBLE:RenderShape.MODEL;
    }
    @Override protected FluidState getFluidState(BlockState state){
        return state.getValue(BlockStateProperties.OPEN)?Fluids.WATER.getSource(false):Fluids.EMPTY.defaultFluidState();
    }
}
