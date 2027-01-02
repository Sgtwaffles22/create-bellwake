package bellwake;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** Normally a warm ceiling light. A bilge or redstone signal trips the independent red rotor. */
public final class EmergencyLight extends Block implements EntityBlock,SimpleWaterloggedBlock {
    public static final BooleanProperty ALARM=BooleanProperty.create("alarm");
    public static final BooleanProperty PULSE=BooleanProperty.create("pulse");
    private static final VoxelShape SHAPE=Shapes.or(box(0,12,0,16,16,16),box(2,2,2,14,12,14),box(4,1,4,12,2,12));
    EmergencyLight(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().lightLevel(
            s->!s.getValue(ALARM)?15:s.getValue(PULSE)?11:6));
        registerDefaultState(defaultBlockState().setValue(ALARM,false).setValue(PULSE,false).setValue(WATERLOGGED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ALARM,PULSE,WATERLOGGED);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(WATERLOGGED,c.getLevel().getFluidState(c.getClickedPos()).getType()==Fluids.WATER);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return SHAPE;}
    @Override protected FluidState getFluidState(BlockState s){
        return s.getValue(WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(s);
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState other,LevelAccessor l,BlockPos p,BlockPos q){
        if(s.getValue(WATERLOGGED))l.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));
        return super.updateShape(s,d,other,l,p,q);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.light.tip"));
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Rotor(p,s);}
    @Override protected void neighborChanged(BlockState s,Level l,BlockPos p,Block other,BlockPos q,boolean moving){
        if(l instanceof ServerLevel server && l.getBlockEntity(p) instanceof Rotor r)r.refresh(server);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
        if(l.getBlockEntity(p) instanceof Rotor r)r.refresh(l);
    }
    public static final class Rotor extends BlockEntity {
        private long expires=Long.MIN_VALUE;
        private boolean pulse;
        Rotor(BlockPos p,BlockState state){super(BellWinch.ROTOR.get(),p,state);}
        @Override public void onLoad(){
            super.onLoad();
            if(level instanceof ServerLevel server)server.scheduleTick(worldPosition,getBlockState().getBlock(),2);
        }
        // Short leases allow adjacent rooms to share a fixture. Loss of a pump cannot leave it latched.
        void warn(ServerLevel server,boolean flash){
            expires=server.getGameTime()+7;
            pulse=flash;
            refresh(server);
        }
        private void refresh(ServerLevel server){
            boolean local=server.getGameTime()<=expires;
            boolean red=local || server.hasNeighborSignal(worldPosition);
            var current=getBlockState();
            var next=current.setValue(ALARM,red).setValue(PULSE,red && (local?pulse:server.getGameTime()%20<10));
            if(next!=current)server.setBlock(worldPosition,next,Block.UPDATE_CLIENTS);
            if(red)server.scheduleTick(worldPosition,current.getBlock(),5);
        }
    }
}
