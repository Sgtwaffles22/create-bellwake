package bellwake;

import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Facing selects the uphill direction and the orientation of the cross shaft. */
public final class CraneGirder extends HorizontalKineticBlock implements IBE<CraneGirder.Axle>, SimpleWaterloggedBlock {
    public enum Run implements StringRepresentable {
        DIAGONAL, STRAIGHT, VERTICAL;
        @Override public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
    public static final EnumProperty<Run> RUN=EnumProperty.create("run",Run.class);
    private static final VoxelShape[][] SHAPES={
        GirderShape.load("crane_girder"),GirderShape.load("crane_girder_straight"),GirderShape.load("crane_girder_vertical")
    };

    static BlockPos end(BlockPos pos,BlockState state,int sign){
        return switch(state.getValue(RUN)){
            case DIAGONAL -> pos.relative(state.getValue(HORIZONTAL_FACING),sign).above(sign);
            case STRAIGHT -> pos.relative(state.getValue(HORIZONTAL_FACING),sign);
            case VERTICAL -> pos.above(sign);
        };
    }

    CraneGirder(){
        super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f,6).noOcclusion());
        registerDefaultState(defaultBlockState().setValue(RUN,Run.DIAGONAL).setValue(BlockStateProperties.WATERLOGGED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        super.createBlockStateDefinition(builder);
        builder.add(RUN,BlockStateProperties.WATERLOGGED);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var face=c.getClickedFace();
        var run=c.isSecondaryUseActive()?Run.DIAGONAL:face.getAxis().isVertical()?Run.VERTICAL:Run.STRAIGHT;
        var facing=run==Run.STRAIGHT?face:c.getHorizontalDirection();
        var state=c instanceof Extension e?e.source:defaultBlockState().setValue(RUN,run).setValue(HORIZONTAL_FACING,facing);
        return state.setValue(BlockStateProperties.WATERLOGGED,
            c.getLevel().getFluidState(c.getClickedPos()).getType()==Fluids.WATER);
    }
    @Override public FluidState getFluidState(BlockState s){
        return s.getValue(BlockStateProperties.WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(s);
    }
    @Override public BlockState updateShape(BlockState s,Direction dir,BlockState other,LevelAccessor level,BlockPos p,BlockPos q){
        if(s.getValue(BlockStateProperties.WATERLOGGED))level.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(level));
        return super.updateShape(s,dir,other,level,p,q);
    }
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){
        return face.getAxis()==getRotationAxis(s)?s.cycle(RUN):rotate(s,Rotation.CLOCKWISE_90);
    }
    @Override protected boolean areStatesKineticallyEquivalent(BlockState a, BlockState b){
        return a.is(this) && b.is(this) && a.getValue(HORIZONTAL_FACING)==b.getValue(HORIZONTAL_FACING) && a.getValue(RUN)==b.getValue(RUN);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){
        return SHAPES[s.getValue(RUN).ordinal()][s.getValue(HORIZONTAL_FACING).get2DDataValue()];
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getClockWise().getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){return d.getAxis()==getRotationAxis(s);}
    @Override public Class<Axle> getBlockEntityClass(){return Axle.class;}
    @Override public BlockEntityType<Axle> getBlockEntityType(){return BellWinch.AXLE.get();}

    public static final class Axle extends KineticBlockEntity {
        Axle(BlockPos p,BlockState s){super(BellWinch.AXLE.get(),p,s);}
        @Override public List<BlockPos> addPropagationLocations(IRotate block,BlockState state,List<BlockPos> positions){
            // Create already checks all six immediate neighbors.
            if(state.getValue(RUN)!=Run.DIAGONAL)return positions;
            for(int sign:new int[]{-1,1}){
                var next=end(worldPosition,state,sign);
                if(level.hasChunkAt(next))positions.add(next);
            }
            return positions;
        }
        @Override public boolean isCustomConnection(KineticBlockEntity other,BlockState here,BlockState there){
            if(other instanceof GirderCorner.Hub)return GirderCorner.connects(other.getBlockPos(),worldPosition,here);
            if(!(other instanceof Axle) || !here.is(Bellwake.GIRDER.get()) || !there.is(Bellwake.GIRDER.get()))return false;
            if(here.getValue(RUN)!=there.getValue(RUN))return false;
            Direction a=here.getValue(HORIZONTAL_FACING), b=there.getValue(HORIZONTAL_FACING);
            if(a.getAxis()!=b.getAxis() || here.getValue(RUN)==Run.DIAGONAL && a!=b)return false;
            var pos=other.getBlockPos();
            return end(worldPosition,here,1).equals(pos) || end(worldPosition,here,-1).equals(pos);
        }
        @Override public float propagateRotationTo(KineticBlockEntity other,BlockState here,BlockState there,
                                                    BlockPos delta,boolean shaft,boolean gears){
            return isCustomConnection(other,here,there)?1:0;
        }
    }

    private static final class Extension extends BlockPlaceContext {
        final BlockState source;
        Extension(BlockPlaceContext c,BlockPos target,BlockState source){
            super(c.getLevel(),c.getPlayer(),c.getHand(),c.getItemInHand(),
                new BlockHitResult(Vec3.atBottomCenterOf(target),Direction.UP,target,false));
            this.source=source;
        }
    }
    static final class Segment extends BlockItem {
        Segment(Block block){super(block,new Item.Properties());}
        @Override public InteractionResult place(BlockPlaceContext c){
            if(!c.replacingClickedOnBlock()){
                var pos=c.getClickedPos().relative(c.getClickedFace().getOpposite());
                var clicked=c.getLevel().getBlockState(pos);
                if(c.isSecondaryUseActive() && clicked.is(Bellwake.CORNER.get()) && getBlock() instanceof CraneGirder){
                    var slope=getBlock().defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection());
                    return extend(c,end(pos,slope,c.getClickedFace()==Direction.DOWN?-1:1),slope);
                }
                if(!c.isSecondaryUseActive() && clicked.is(Bellwake.GIRDER.get())){
                    var offset=c.getClickLocation().subtract(Vec3.atCenterOf(pos));
                    var axis=clicked.getValue(HORIZONTAL_FACING);
                    double along=clicked.getValue(RUN)==Run.STRAIGHT?
                        offset.x*axis.getStepX()+offset.z*axis.getStepZ():offset.y;
                    var target=end(pos,clicked,along>=0?1:-1);
                    return extend(c,target,clicked);
                }
            }
            return super.place(c);
        }
        private InteractionResult extend(BlockPlaceContext c,BlockPos target,BlockState source){
            var player=c.getPlayer();
            if(!c.getLevel().isInWorldBounds(target) || !c.getLevel().getWorldBorder().isWithinBounds(target)
                || player!=null && (!player.canInteractWithBlock(target,0) || !c.getLevel().mayInteract(player,target)
                || !player.mayUseItemAt(target,Direction.UP,c.getItemInHand())))return InteractionResult.FAIL;
            var next=new Extension(c,target,source);
            return next.replacingClickedOnBlock()?super.place(next):InteractionResult.FAIL;
        }
        @Override public void appendHoverText(ItemStack item,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
            super.appendHoverText(item,ctx,lines,flag);
            if(getBlock() instanceof GirderCorner){
                lines.add(Component.translatable("bellwake.corner.tip").withStyle(net.minecraft.ChatFormatting.GOLD));
                return;
            }
            lines.add(Component.translatable("bellwake.girder.extend").withStyle(net.minecraft.ChatFormatting.GOLD));
            lines.add(Component.translatable("bellwake.girder.drive").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
