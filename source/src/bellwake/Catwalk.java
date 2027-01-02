package bellwake;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** Flush with the top of a boarding pad. Only the outside edges carry toe strips. */
final class Catwalk extends Block implements SimpleWaterloggedBlock,IWrenchable {
    private static final VoxelShape DECK=box(0,13,0,16,16,16);
    static Properties metal(){return Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3,6).noOcclusion();}
    Catwalk(){
        super(metal());
        var s=defaultBlockState().setValue(WATERLOGGED,false);
        for(var d:Direction.Plane.HORIZONTAL)s=s.setValue(edge(d),false);
        registerDefaultState(s);
    }
    private static BooleanProperty edge(Direction d){return PipeBlock.PROPERTY_BY_DIRECTION.get(d);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(WATERLOGGED);
        for(var d:Direction.Plane.HORIZONTAL)b.add(edge(d));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var world=c.getLevel();
        var p=c.getClickedPos();
        var s=defaultBlockState().setValue(WATERLOGGED,world.getFluidState(p).getType()==Fluids.WATER);
        for(var d:Direction.Plane.HORIZONTAL)s=s.setValue(edge(d),world.getBlockState(p.relative(d)).is(this));
        return s;
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor l,BlockPos p,BlockPos q){
        if(s.getValue(WATERLOGGED))l.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));
        return d.getAxis().isHorizontal()?s.setValue(edge(d),other.is(this)):s;
    }
    @Override protected FluidState getFluidState(BlockState s){
        return s.getValue(WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(s);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){
        var t=s;
        for(var d:Direction.Plane.HORIZONTAL)t=t.setValue(edge(r.rotate(d)),s.getValue(edge(d)));
        return t;
    }
    @Override protected BlockState mirror(BlockState s,Mirror m){
        var t=s;
        for(var d:Direction.Plane.HORIZONTAL)t=t.setValue(edge(m.mirror(d)),s.getValue(edge(d)));
        return t;
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return DECK;}
    static final class Rail extends FenceBlock implements IWrenchable {
        Rail(){super(metal());}
        @Override public boolean connectsTo(BlockState s,boolean solid,Direction d){
            return s.is(this) || s.getBlock() instanceof CraneGirder || super.connectsTo(s,solid,d);
        }
    }
    static final class Stairs extends StairBlock implements IWrenchable {
        Stairs(){super(Blocks.IRON_BLOCK.defaultBlockState(),metal());}
    }
    static final class Ladder extends LadderBlock implements IWrenchable {
        Ladder(){super(metal());}
    }
}
