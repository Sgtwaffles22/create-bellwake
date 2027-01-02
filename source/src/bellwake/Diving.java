package bellwake;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.equipment.armor.BacktankItem;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.*;
import net.minecraft.core.Holder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Diving {
    private static final EquipmentSlot[] REST = {EquipmentSlot.HEAD,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final ResourceLocation BONUS=Bellwake.id("dive");
    public enum Suit {
        SOUNDER(.90,.35), BREAKER(.08,.80), LINEMAN(.75,.55);
        final double swim,mining;
        Suit(double swim,double mining) {
            this.swim=swim;this.mining=mining;
        }
        static Suit of(String id) {
            return switch (id) {case "sounder" -> SOUNDER; case "breaker" -> BREAKER; default -> LINEMAN;};
        }
    }
    public static Suit suit(Player p) {
        if (!(p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Bellwake.Piece chest)
                || chest.getEquipmentSlot()!=EquipmentSlot.CHEST) return null;
        for (var slot : REST)
            if (!(p.getItemBySlot(slot).getItem() instanceof Bellwake.Piece part)
                    || part.getEquipmentSlot()!=slot || !part.suit.equals(chest.suit)) return null;
        return Suit.of(chest.suit);
    }
    // Expose the actual stacks to Create, not copies. Removing the suit disconnects the supply.
    static List<ItemStack> suppliedTanks(LivingEntity entity) {
        if (!(entity instanceof Player p) || suit(p)==null || p.isSpectator()) return List.of();
        var tanks=new ArrayList<ItemStack>();
        for (var item:p.getInventory().items) if (item.getItem() instanceof BacktankItem) tanks.add(item);
        // An add-on chestpiece can be deliberately connected in the offhand.
        // Spare armor in inventory and the independent rescue reserve stay isolated.
        var off=p.getOffhandItem();
        if (!off.is(Bellwake.ASCENT.get()) && (off.getItem() instanceof BacktankItem ||
                (off.has(AllDataComponents.BACKTANK_AIR) &&
                 AllTags.AllItemTags.PRESSURIZED_AIR_SOURCES.matches(off)))) tanks.add(off);
        return tanks;
    }
    static int air(List<ItemStack> tanks) {
        int n=0;
        for (var stack:tanks) n+=Math.max(0,BacktankUtil.getAir(stack));
        return n;
    }
    static boolean spend(Player p,int amount) {
        if (p.isCreative()) return true;
        var tanks=suppliedTanks(p);
        if (air(tanks)<amount) return false;
        tanks.sort(Comparator.comparingInt(BacktankUtil::getAir));
        for (var stack:tanks) {
            int cost=Math.min(amount,BacktankUtil.getAir(stack));
            if (cost>0) {
                BacktankUtil.consumeAir(p,stack,cost);
                amount-=cost;
                if (amount==0) break;
            }
        }
        p.getInventory().setChanged();
        return true;
    }
    public static void breathe(LivingBreatheEvent event) {
        if (event.canBreathe() || !(event.getEntity() instanceof Player p) || p.isSpectator()
                || p.getEyeInFluidType()!=NeoForgeMod.WATER_TYPE.value()) return;
        if(p.getVehicle() instanceof DivingBell bell && bell.isAlive() && bell.air()>0){
            event.setCanBreathe(true);
            event.setRefillAirAmount(p.getMaxAirSupply());
            return;
        }
        if(suit(p)==null)return;
        if(BellRig.breathing(p)){
            event.setCanBreathe(true);
            event.setRefillAirAmount(p.getMaxAirSupply());
            return;
        }
        if (!p.isCreative() && !Ascent.rising(p)) {
            if (air(suppliedTanks(p))<1) return;
            if (!p.level().isClientSide) {
                // Keep fractional ticks through short dips and changes of helmet.
                // The old counter holds whole ticks, so existing dives keep their progress.
                var state=p.getPersistentData();
                int scale=HelmetWorkshop.STAGES;
                int stage=HelmetWorkshop.cracks(p.getItemBySlot(EquipmentSlot.HEAD));
                int units=state.getInt("bellwake.breath")*scale+state.getInt("bellwake.fraction")
                    +scale+stage;
                if (units>=20*scale) {
                    if (!spend(p,1)) return;
                    units-=20*scale;
                }
                state.putInt("bellwake.breath",units/scale);
                if(units%scale==0)state.remove("bellwake.fraction");
                else state.putInt("bellwake.fraction",units%scale);
            }
        }
        event.setCanBreathe(true);
        event.setRefillAirAmount(p.getMaxAirSupply());
    }
    private static void apply(Player p,Holder<Attribute> key,double value) {
        var attr=p.getAttribute(key);
        if (attr==null) return;
        var old=attr.getModifier(BONUS);
        if (value==0) { if(old!=null) attr.removeModifier(BONUS); }
        else if(old==null || old.amount()!=value)
            attr.addOrUpdateTransientModifier(new AttributeModifier(BONUS,value,AttributeModifier.Operation.ADD_VALUE));
    }
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Ascent.tick(p);
        Pressure.tick(p);
        Suit current=p.isInWater() && !p.isSpectator() && !p.isPassenger()?suit(p):null;
        apply(p,NeoForgeMod.SWIM_SPEED,current==null?0:current.swim);
        apply(p,Attributes.SUBMERGED_MINING_SPEED,current==null?0:current.mining);
        apply(p,Attributes.KNOCKBACK_RESISTANCE,current==Suit.BREAKER?.8:0);
    }
}
