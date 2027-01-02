package bellwake;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;

/** Self-lit through-hull fixture. A redstone signal overrides the selected beam. */
public final class IndustrialFloodlight extends Block implements EntityBlock, IWrenchable {
    static final DirectionProperty HORIZONTAL_FACING=BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty LIT=BlockStateProperties.LIT;
    static final IntegerProperty AIM=IntegerProperty.create("aim",0,3);
    IndustrialFloodlight(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?15:0));
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH).setValue(AIM,0).setValue(LIT,true));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return shutter(defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite()),
            c.getLevel(),c.getClickedPos());
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(HORIZONTAL_FACING,LIT,AIM);
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){
        return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState s,Mirror m){
        return s.setValue(HORIZONTAL_FACING,m.mirror(s.getValue(HORIZONTAL_FACING)));
    }
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){return rotate(s,Rotation.CLOCKWISE_90);}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Fixture(p,s);}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.flood.tip"));
    }
    private static BlockState shutter(BlockState state,Level world,BlockPos pos){
        return state.setValue(LIT,state.getValue(AIM)!=3 && !world.hasNeighborSignal(pos));
    }
    private void refresh(BlockState state,Level world,BlockPos pos){
        var next=shutter(state,world,pos);
        if(next!=state)world.setBlockAndUpdate(pos,next);
    }
    @Override protected void neighborChanged(BlockState s,Level world,BlockPos pos,Block source,BlockPos from,boolean moving){
        if(!world.isClientSide)refresh(s,world,pos);
    }
    @Override protected void tick(BlockState state,ServerLevel world,BlockPos pos,RandomSource random){
        refresh(state,world,pos);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(!p.mayBuild() || !level.mayInteract(p,pos))return InteractionResult.FAIL;
        if(!level.isClientSide){
            int aim=(s.getValue(AIM)+1)%4;
            level.setBlockAndUpdate(pos,shutter(s.setValue(AIM,aim),level,pos));
            level.playSound(null,pos,DiveAudio.SWITCH.get(),net.minecraft.sounds.SoundSource.BLOCKS,.55f,1);
            p.displayClientMessage(Component.translatable("bellwake.flood."+aim),true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    // Same saved ID for old lamps and the client's nearby-beam lookup. No continuous ticker.
    public static final class Fixture extends BlockEntity {
        Fixture(BlockPos p,BlockState s){super(BellWinch.FIXTURE.get(),p,s);}
        @Override public void onLoad(){
            super.onLoad();
            if(level instanceof ServerLevel server)
                server.scheduleTick(worldPosition,getBlockState().getBlock(),1);
        }
    }
}
