package bellwake;

import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Passive instruments stacked above a bilge pump. Their displayed state is also the redstone output. */
public final class Instrument extends Block {
    static final IntegerProperty VALUE=BlockStateProperties.POWER;
    private final boolean gauge;
    Instrument(boolean gauge){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?15:0));
        this.gauge=gauge;
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH).setValue(LIT,false).setValue(VALUE,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING,VALUE,LIT);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return gauge;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){return s.getValue(VALUE);}
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos q){
        if(d==Direction.DOWN && !(gauge?n.is(Bellwake.PUMP.get()):n.is(Bellwake.GAUGE.get())))
            return s.setValue(VALUE,0).setValue(LIT,false);
        return s;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player a,BlockHitResult h){
        if(!l.isClientSide && l.getBlockEntity(p.below(gauge?1:2)) instanceof BilgePump.Drive drive)drive.report(a);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
