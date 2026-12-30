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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/** Create's backtank fills the reserve on a dry, powered shaft. This BlockItem
 * is deliberately separate from breathing tanks and cannot be worn as armor. */
final class RescueTank extends BacktankBlock {
    RescueTank(Properties props){super(props);}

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
