package bellwake;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** A naturally generated, independently salvageable part. All coordinates are block-local. */
final class WreckSection extends Block implements SimpleWaterloggedBlock {
    private record Part(String name, String metal, double[][] boxes) {}
    private final Supplier<? extends Block> plate;
    private final VoxelShape[] shapes = new VoxelShape[4];

    static void register(Map<String, Supplier<? extends Block>> plates) {
        // Read packaged collision data on both sides. Resource packs only change the artwork.
        try (var in = new InputStreamReader(Objects.requireNonNull(
                WreckSection.class.getResourceAsStream("/bellwake/wreck_sections.json")), StandardCharsets.UTF_8)) {
            for (Part part : new Gson().fromJson(in, Part[].class)) {
                var plate = Objects.requireNonNull(plates.get(part.metal()), part.metal());
                Bellwake.BLOCKS.register(part.name(), () -> new WreckSection(plate, part.boxes()));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read wreck collision data", e);
        }
    }

    private WreckSection(Supplier<? extends Block> plate, double[][] boxes) {
        super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f, 6f).noOcclusion().lootFrom(plate));
        this.plate = plate;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(WATERLOGGED, false));
        Direction side = Direction.NORTH;
        for (int i = 0; i < 4; i++, side = side.getClockWise()) {
            VoxelShape shape = Shapes.empty();
            for (var box : boxes) {
                double x = box[0], z = box[2], x1 = box[3], z1 = box[5];
                for (int j = 0; j < i; j++) {
                    double oldX = x, oldX1 = x1;
                    x = 1 - z1;
                    x1 = 1 - z;
                    z = oldX;
                    z1 = oldX1;
                }
                shape = Shapes.or(shape, Shapes.box(x, box[1], z, x1, box[4], z1));
            }
            shapes[side.get2DDataValue()] = shape.optimize();
        }
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, WATERLOGGED);
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes[state.getValue(HORIZONTAL_FACING).get2DDataValue()];
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState adjacent,
            LevelAccessor level, BlockPos pos, BlockPos other) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, adjacent, level, pos, other);
    }
    @Override public String getDescriptionId() {
        return plate.get().getDescriptionId();
    }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(plate.get());
    }
}
