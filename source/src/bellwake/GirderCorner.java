package bellwake;

import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Closed transfer case. Only girder ends engage it, never a passing side axle. */
final class GirderCorner extends KineticBlock implements IBE<GirderCorner.Hub> {
    GirderCorner(){super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(4,8).noOcclusion());}
    @Override public Direction.Axis getRotationAxis(BlockState s){return Direction.Axis.Y;}
    @Override public Class<Hub> getBlockEntityClass(){return Hub.class;}
    @Override public BlockEntityType<Hub> getBlockEntityType(){return BellWinch.HUB.get();}
    static boolean connects(BlockPos hub,BlockPos beam,BlockState state){
        return state.getBlock() instanceof CraneGirder &&
            (CraneGirder.end(beam,state,1).equals(hub) || CraneGirder.end(beam,state,-1).equals(hub));
    }
    static final class Hub extends KineticBlockEntity {
        Hub(BlockPos p,BlockState s){super(BellWinch.HUB.get(),p,s);}
        @Override public List<BlockPos> addPropagationLocations(IRotate block,BlockState s,List<BlockPos> positions){
            for(var d:Direction.Plane.HORIZONTAL)for(int dy:new int[]{-1,1}){
                var next=worldPosition.relative(d).above(dy);
                if(level.hasChunkAt(next))positions.add(next);
            }
            return positions;
        }
        @Override public boolean isCustomConnection(KineticBlockEntity other,BlockState here,BlockState there){
            return other instanceof CraneGirder.Axle && connects(worldPosition,other.getBlockPos(),there);
        }
        @Override public float propagateRotationTo(KineticBlockEntity other,BlockState here,BlockState there,
                                                   BlockPos delta,boolean shaft,boolean gears){
            return isCustomConnection(other,here,there)?1:0;
        }
    }
}
