package bellwake;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import bellwake.Diving.Suit;

/** The switch is part of the helmet. Vanilla equipment sync covers late joiners and swaps. */
public final class Headlamps {
    private static final String FLAG="bellwake:lamp_on";
    static Suit helmet(Player p){
        var head=p.getItemBySlot(EquipmentSlot.HEAD);
        return head.getItem() instanceof Bellwake.Piece part && part.getEquipmentSlot()==EquipmentSlot.HEAD
            ?Suit.of(part.suit):null;
    }
    static boolean enabled(ItemStack helmet){
        return helmet.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).contains(FLAG);
    }
    public static boolean lit(Player p){
        return p.isAlive() && !p.isSpectator() && helmet(p)!=null && enabled(p.getItemBySlot(EquipmentSlot.HEAD));
    }
    private static final java.util.Map<ServerPlayer,Integer> LAST=new java.util.WeakHashMap<>();
    public static boolean toggle(ServerPlayer p){
        if(!p.isAlive() || p.isSpectator() || helmet(p)==null)return false;
        if(p.tickCount-LAST.getOrDefault(p,-20)<3)return false;
        LAST.put(p,p.tickCount);
        var head=p.getItemBySlot(EquipmentSlot.HEAD);
        boolean on=!enabled(head);
        CustomData.update(DataComponents.CUSTOM_DATA,head,tag->{
            if(on)tag.putBoolean(FLAG,true);else tag.remove(FLAG);
        });
        p.getInventory().setChanged();
        p.displayClientMessage(Component.translatable(on?"bellwake.lamp.on":"bellwake.lamp.off"),true);
        if(!p.isSilent())p.serverLevel().playSound(null,p.getX(),p.getEyeY(),p.getZ(),
            on?SoundEvents.COPPER_BULB_TURN_ON:SoundEvents.COPPER_BULB_TURN_OFF,SoundSource.PLAYERS,.44f,1.25f);
        return true;
    }
}
