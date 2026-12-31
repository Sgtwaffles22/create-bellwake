package bellwake;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Mirror;
import net.neoforged.neoforge.registries.DeferredItem;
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
    private record Part(String name, String metal, double[][] boxes, double[][] planes, double[][] edges, double[][][] solids) {}
    static final List<DeferredItem<BlockItem>> ANGLES = new ArrayList<>();
    private final Supplier<? extends Block> plate;
    private final boolean buildable;
    private final Supplier<? extends Block> oppositeTaper;
    private final VoxelShape[] shapes;

    static void register(Map<String, Supplier<? extends Block>> plates) {
        // Read packaged collision data on both sides. Resource packs only change the artwork.
        try (var in = new InputStreamReader(Objects.requireNonNull(
                WreckSection.class.getResourceAsStream("/bellwake/wreck_sections.json")), StandardCharsets.UTF_8)) {
            var sections = new java.util.HashMap<String, Supplier<? extends Block>>();
            // Preserve the manifest's registration order for existing worlds.
            // Only Creative presentation groups the profiles by plating finish.
            var byMetal = new java.util.HashMap<String, List<DeferredItem<BlockItem>>>();
            var profiles = new java.util.HashMap<String, VoxelShape[]>();
            for (Part part : new Gson().fromJson(in, Part[].class)) {
                var plate = Objects.requireNonNull(plates.get(part.metal()), part.metal());
                boolean buildable = part.name().startsWith("wreck_angle_");
                String other = part.name().contains("_left_taper_")
                    ? part.name().replace("_left_taper_", "_right_taper_")
                    : part.name().replace("_right_taper_", "_left_taper_");
                Supplier<Block> mirror = other.equals(part.name()) ? null : () -> sections.get(other).get();
                // Metal finishes and wet/dry states share the same geometry.
                var shapes = part.solids()!=null ? HullShape.fittings(part.solids(),part.edges(),part.boxes()) :
                    part.planes()==null ? boxShapes(part.boxes()) :
                    profiles.computeIfAbsent(part.name().replace("_"+part.metal()+"_", "_"),
                        key -> HullShape.rotations(part.planes(),part.edges()));
                var block=Bellwake.BLOCKS.register(part.name(), () -> new WreckSection(plate,shapes,buildable,mirror));
                sections.put(part.name(), block);
                if (buildable) {
                    byMetal.computeIfAbsent(part.metal(), key -> new ArrayList<>())
                        .add(Bellwake.ITEMS.registerSimpleBlockItem(block));
                }
            }
            for (String metal : plates.keySet()) ANGLES.addAll(byMetal.getOrDefault(metal, List.of()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot read wreck collision data", e);
        }
    }

    private static Properties properties(Supplier<? extends Block> plate, boolean buildable) {
        var properties=Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f, 6f).noOcclusion();
        return buildable ? properties : properties.lootFrom(plate);
    }

    private WreckSection(Supplier<? extends Block> plate, VoxelShape[] shapes, boolean buildable, Supplier<? extends Block> oppositeTaper) {
        super(properties(plate,buildable));
        this.buildable=buildable;
        this.plate = plate;
        this.oppositeTaper = oppositeTaper;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(WATERLOGGED, false));
        this.shapes=shapes;
    }

    private static VoxelShape[] boxShapes(double[][] boxes) {
        var shapes = new VoxelShape[4];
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
        return shapes;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, WATERLOGGED);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var water=context.getLevel().getFluidState(context.getClickedPos()).is(net.minecraft.tags.FluidTags.WATER);
        return defaultBlockState().setValue(HORIZONTAL_FACING,context.getHorizontalDirection().getOpposite())
            .setValue(WATERLOGGED,water);
    }
    @Override protected BlockState mirror(BlockState state,Mirror mirror) {
        if (mirror==Mirror.NONE) return state;
        var face=state.getValue(HORIZONTAL_FACING);
        var reflected=mirror.mirror(face);
        // Unequal runs are handed. Rotation alone would change the taper angle.
        if (oppositeTaper != null)
            return oppositeTaper.get().defaultBlockState().setValue(HORIZONTAL_FACING, reflected)
                .setValue(WATERLOGGED, state.getValue(WATERLOGGED));
        // A north-facing corner removes the NW edge. Mirroring swaps handedness.
        if (buildable && getDescriptionId().endsWith("_corner")) reflected=reflected.getClockWise();
        return state.setValue(HORIZONTAL_FACING,reflected);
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
        return buildable ? super.getDescriptionId() : plate.get().getDescriptionId();
    }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(buildable ? this : plate.get());
    }
}
