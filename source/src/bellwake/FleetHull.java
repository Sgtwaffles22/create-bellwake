package bellwake;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Each cell owns the exact subset of shell triangles intersecting it. No ticking entities. */
final class FleetHull extends Block {
    static final int BANK = 64;
    static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, BANK-1);
    final String ship;
    final int offset;
    private final Supplier<? extends Block> plate;
    private final VoxelShape[][] bounds;
    private final int count;

    static void register(Map<String,Supplier<? extends Block>> metals) {
        var shapes = new HashMap<Integer,VoxelShape>();
        Map.of("tug","rusted","liner","iron","survey","ochre","cable","verdigris","paddle","ivory")
            .forEach((name,metal) -> {
                try (var stream = Objects.requireNonNull(FleetHull.class.getResourceAsStream("/bellwake/"+name+".bounds"))) {
                    byte[] data = stream.readAllBytes();
                    if (data.length%6 != 0) throw new IOException("Incomplete hull bounds");
                    for (int i=0; i<data.length/6; i+=BANK) {
                        int offset=i;
                        Bellwake.BLOCKS.register("shell_"+name+"_"+(i/BANK),
                            () -> new FleetHull(name,offset,metals.get(metal),data,shapes));
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Unable to load "+name,e);
                }
            });
    }

    private FleetHull(String name,int start,Supplier<? extends Block> drop,byte[] data,Map<Integer,VoxelShape> pool) {
        super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f,6).dynamicShape().noOcclusion().lootFrom(drop));
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH));
        ship=name;
        offset=start;
        plate=drop;
        count=Math.min(BANK,data.length/6-start);
        bounds=new VoxelShape[count][4];
        for (int i=0; i<count; i++) {
            int j=6*(start+i);
            int x=data[j], y=data[j+1], z=data[j+2], a=data[j+3], b=data[j+4], c=data[j+5];
            for (int r=0; r<4; r++) {
                int key=x|(y<<4)|(z<<8)|(a<<12)|(b<<16)|(c<<20);
                VoxelShape shape=pool.get(key);
                if (shape==null) {
                    shape=Shapes.box(x/8.,y/8.,z/8.,a/8.,b/8.,c/8.);
                    pool.put(key,shape);
                }
                bounds[i][r]=shape;
                int prev=x, end=a;
                x=8-c; a=8-z; z=prev; c=end;
            }
        }
    }

    int index(BlockState state) { return Math.min(count-1,state.getValue(PIECE)); }
    static int turn(BlockState state) { return (state.getValue(HORIZONTAL_FACING).get2DDataValue()+2)&3; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(HORIZONTAL_FACING,PIECE);
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING,rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) {
        return bounds[index(state)][turn(state)];
    }
    @Override protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }
    @Override public String getDescriptionId() { return plate.get().getDescriptionId(); }
    @Override public ItemStack getCloneItemStack(LevelReader level,BlockPos pos,BlockState state) {
        return new ItemStack(plate.get());
    }
}
