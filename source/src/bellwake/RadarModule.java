package bellwake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Inventory switches live on the modules. Ordinary inventory sync also covers offhand and relogs. */
public final class RadarModule extends Item {
    static final int ORE=1, MOB=2, BOTH=ORE|MOB;
    static final int ORE_RANGE=12, MOB_RANGE=24, LIMIT=12;
    private static final String DISABLED="bellwake:radar_off";
    private final int band;

    RadarModule(int band){
        super(new Properties().stacksTo(1));
        this.band=band;
    }

    private static boolean enabled(ItemStack stack){
        return !stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).contains(DISABLED);
    }

    static int bands(Player p,boolean includeDisabled){
        int mask=0;
        var inventory=p.getInventory();
        for(int slot=0;slot<inventory.getContainerSize();slot++){
            var stack=inventory.getItem(slot);
            if(stack.getItem() instanceof RadarModule module && (includeDisabled || enabled(stack)))
                mask|=module.band;
        }
        return mask;
    }

    static boolean diving(Player p){
        return p.isAlive() && !p.isSpectator() && p.isUnderWater() && Diving.suit(p)!=null;
    }

    static void select(ServerPlayer p,int mask){
        if(!p.isAlive() || p.isSpectator() || (mask & ~BOTH)!=0 || (mask & bands(p,true))!=mask)return;
        var inventory=p.getInventory();
        for(int slot=0;slot<inventory.getContainerSize();slot++){
            var stack=inventory.getItem(slot);
            if(!(stack.getItem() instanceof RadarModule module))continue;
            boolean on=(mask & module.band)!=0;
            if(on==enabled(stack))continue;
            CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
                if(on)tag.remove(DISABLED);else tag.putBoolean(DISABLED,true);
            });
            inventory.setChanged();
        }
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        if(level.isClientSide)RadarScreen.open();
        return InteractionResultHolder.sidedSuccess(p.getItemInHand(hand),level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.radar."+(enabled(stack)?"on":"off")).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("bellwake.radar.hint",band==ORE?ORE_RANGE:MOB_RANGE).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("bellwake.radar.use",Component.keybind("key.bellwake.radar")).withStyle(ChatFormatting.GRAY));
    }
}
