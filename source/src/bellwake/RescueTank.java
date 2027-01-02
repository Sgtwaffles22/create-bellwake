package bellwake;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.armor.BacktankBlock;
import com.simibubi.create.content.equipment.armor.BacktankBlockEntity;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/** The placed rescue module fills in dry air. It shares Create's tank data,
 * but has its own ticker so normal breathing tanks keep their original rules. */
final class RescueTank extends BacktankBlock {
    RescueTank(Properties props){super(props);}

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        var original=super.getTicker(level,state,type);
        if(original==null || level.isClientSide)return original;
        return (world,pos,s,entity)->{
            original.tick(world,pos,s,entity);
            if(!(entity instanceof BacktankBlockEntity tank) || tank.isRemoved() || tank.getSpeed()!=0
                || s.getValue(WATERLOGGED) || (world.getGameTime()+pos.asLong())%20!=0)return;
            int old=tank.getAirLevel();
            int capacity=BacktankUtil.maxAir(getCloneItemStack(world,pos,s));
            if(old>=capacity)return;
            int before=tank.getComparatorOutput();
            tank.setAirLevel(Math.min(capacity,old+5));
            tank.setChanged();
            if(tank.getComparatorOutput()!=before)world.updateNeighbourForOutputSignal(pos,this);
        };
    }

    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder context){
        var drops=super.getDrops(state,context);
        if(context.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BacktankBlockEntity be){
            for(var stack:drops)if(stack.is(asItem())){
                stack.applyComponents(be.getComponentPatch());
                stack.set(AllDataComponents.BACKTANK_AIR,be.getAirLevel());
            }
        }
        return drops;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit){
        if(!held.isEmpty() || player.isShiftKeyDown() || !player.mayBuild())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(!level.isClientSide){
            ItemStack tank=getCloneItemStack(level,pos,state);
            if(level.destroyBlock(pos,false)){
                player.setItemInHand(hand,tank);
                level.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.PLAYERS,.6f,1);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    static final class Module extends BlockItem {
        Module(Block block){super(block,new Item.Properties().stacksTo(1));}
        @Override public boolean isBarVisible(ItemStack stack){return true;}
        @Override public int getBarWidth(ItemStack stack){
            return Math.round(13f*BacktankUtil.getAir(stack)/Math.max(1,BacktankUtil.maxAir(stack)));
        }
        @Override public int getBarColor(ItemStack stack){return full(stack)?0x55efce:0xff923a;}
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
            lines.add(Component.translatable("bellwake.rescue.fill",BacktankUtil.getAir(stack),BacktankUtil.maxAir(stack))
                    .withStyle(full(stack)?ChatFormatting.AQUA:ChatFormatting.GOLD));
            lines.add(Component.translatable("bellwake.rescue.hint").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("bellwake.rescue.refill").withStyle(ChatFormatting.GRAY));
        }
    }
    static boolean full(ItemStack s){return BacktankUtil.getAir(s)>=BacktankUtil.maxAir(s);}
}
