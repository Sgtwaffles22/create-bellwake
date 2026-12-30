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
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/** The visor and the server use the same sea-level datum and integer meters. */
public record Pressure(int depth, int limit) {
    private static final ResourceKey<DamageType> CRUSH = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath("bellwake","pressure"));
    private static final Map<ServerPlayer,Integer> EXPOSURE = new WeakHashMap<>();

    public static int limit(Suit suit, int minBuildHeight) {
        // Extended-height dimensions include the Long Descent's 1090 m abyssal plains.
        boolean deep = minBuildHeight <= -512;
        return switch (suit) {
            case SOUNDER -> deep ? 600 : 48;
            case LINEMAN -> deep ? 1200 : 80;
            case BREAKER -> deep ? 1800 : 120;
        };
    }

    static Pressure measure(Suit suit, int bottom, int seaLevel, double eyeY, boolean submerged) {
        int depth = submerged ? Math.max(0, (int)Math.floor(seaLevel - eyeY)) : 0;
        return new Pressure(depth, limit(suit, bottom));
    }

    static Pressure read(Player p, Suit suit) {
        return measure(suit, p.level().getMinBuildHeight(), p.level().getSeaLevel(), p.getEyeY(),
                       p.getEyeInFluidType() == NeoForgeMod.WATER_TYPE.value());
    }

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
        Suit suit = Diving.suit(p);
        if (suit == null || !p.isAlive() || p.isCreative() || p.isSpectator()) {
            EXPOSURE.remove(p);
            return;
        }
        var gauge = read(p,suit);
        if (!gauge.over()) {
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
