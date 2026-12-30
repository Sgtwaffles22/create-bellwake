package bellwake;

import java.util.List;
import java.util.Locale;
import bellwake.Diving.Suit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** The item owns the action, air price and cooldown. Any sealed suit supplies the air. */
final class DiveTool extends Item {
    final Suit model;
    final ResourceLocation texture;
    final int cost, cooldown;
    final String action;

    DiveTool(Suit model, String action, int cost, int cooldown) {
        super(new Item.Properties().stacksTo(1));
        this.model=model;
        this.action=action;
        this.cost=cost;
        this.cooldown=cooldown;
        texture=Bellwake.id("textures/armor/"+model.name().toLowerCase(Locale.ROOT)+".png");
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer server) Tools.activate(server,hand);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var player=context.getPlayer();
        if (player==null) return InteractionResult.PASS;
        // Let chests, workstations and unrelated blocks keep their own right-click behavior.
        if (model==Suit.SOUNDER || !Tools.valid(model,context.getLevel().getBlockState(context.getClickedPos())))
            return InteractionResult.PASS;
        if (player instanceof ServerPlayer server)
            Tools.useOn(server,context.getHand(),context.getClickedPos());
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId()+".hint").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("bellwake.tool.air",cost).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("bellwake.tool.hand").withStyle(ChatFormatting.GRAY));
    }
}
