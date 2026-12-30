package bellwake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/** No recipe, equipment slot, air consumption, or world-side light changes. */
public final class InspectionModule extends Item {
    InspectionModule(){
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    public static boolean enabled(Player player){
        if(player==null || !player.isCreative() || player.isSpectator() || !player.isAlive()
                || !player.isUnderWater() || Diving.suit(player)==null)return false;
        return player.getInventory().contains(stack->stack.is(Bellwake.INSPECTION.get()));
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag){
        lines.add(Component.translatable("bellwake.inspection.mode").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("bellwake.inspection.hint").withStyle(ChatFormatting.AQUA));
    }
}
