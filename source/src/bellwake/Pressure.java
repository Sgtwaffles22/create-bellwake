package bellwake;

import java.util.Map;
import java.util.WeakHashMap;
import bellwake.Diving.Suit;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/** The visor and the server use the same connected water surface and whole metres. */
public record Pressure(int depth, int limit) {
    private static final ResourceKey<DamageType> CRUSH = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath("bellwake","pressure"));
    private static final Map<ServerPlayer,Integer> EXPOSURE = new WeakHashMap<>();

    public static int limit(Suit suit, int minBuildHeight) {
        // Extended-height dimensions include Terra's 1090 m abyssal plains.
        if (suit == null) return 100;
        boolean deep = minBuildHeight <= -512;
        return switch (suit) {
            case SOUNDER -> deep ? 600 : 105;
            case LINEMAN -> deep ? 1200 : 115;
            case BREAKER -> deep ? 1800 : 125;
        };
    }

    static Pressure read(Player p, Suit suit) {
        int depth = p.getEyeInFluidType() == NeoForgeMod.WATER_TYPE.value() ? WaterColumn.depth(p) :
            p.isInWater() ? WaterColumn.contactDepth(p) : 0;
        return new Pressure(depth, limit(p.getVehicle() instanceof DivingBell ? Suit.BREAKER : suit, p.level().getMinBuildHeight()));
    }

    static String atm(int value){return value<0?"—":value/10+"."+value%10;}
    boolean over() { return depth > limit; }
    boolean near() { return depth * 10 >= limit * 9; }
    int mark() { return over() ? 21 : depth * 20 / limit; }
    String atmosphere() { return (1 + depth / 10) + "." + (depth % 10) + " atm"; }
    String meters() { return depth + " / " + limit + " m"; }
    int damage() {
        int excess = depth - limit;
        return excess <= 0 ? 0 : excess * 4 >= limit ? 6 : excess * 10 >= limit ? 4 : 2;
    }

    public static void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() ||
                (!p.isInWater() && p.getEyeInFluidType() != NeoForgeMod.WATER_TYPE.value())) {
            EXPOSURE.remove(p);
            return;
        }
        var suit = Diving.suit(p);
        var gauge = read(p,suit);
        // Keep the hull rating independent of the air the passengers are breathing.
        if(p.getVehicle() instanceof DivingBell bell && bell.cabinAtm()>BellAirlock.DRY){
            var inside=new Pressure(bell.cabinAtm()-BellAirlock.DRY,limit(suit,p.level().getMinBuildHeight()));
            if(inside.damage()>gauge.damage())gauge=inside;
        }
        // The glass can crack in Creative for testing. Only sealed suits build strain.
        if (suit != null && !(p.getVehicle() instanceof DivingBell)) {
            int stage = HelmetWorkshop.strain(p.getItemBySlot(EquipmentSlot.HEAD), gauge);
            if (stage > 0) {
                p.getInventory().setChanged();
                DiveAudio.crack(p, stage);
            }
        }
        if (!gauge.over() || p.isCreative()) {
            EXPOSURE.remove(p);
            return;
        }
        int ticks = EXPOSURE.getOrDefault(p,0) + 1;
        if (ticks < 20) {
            EXPOSURE.put(p,ticks);
            return;
        }
        EXPOSURE.remove(p);
        var type = p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(CRUSH);
        p.hurt(new DamageSource(type),gauge.damage());
    }
}
