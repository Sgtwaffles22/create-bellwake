package bellwake;

import bellwake.internal.terracore.OceanFloor;
import bellwake.internal.terracore.OptionalTypes;
import com.mojang.logging.LogUtils;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import terra.api.v1.TerrainApi;

/** Select a floor predictor once per structure attempt. Null means ordinary ocean rules. */
final class Seabed {
    private static final AtomicBoolean warned = new AtomicBoolean();
    static final boolean V1 = hasApi();

    private static boolean hasApi() {
      return OptionalTypes.present("terra.api.v1.TerrainApi", Seabed.class);
    }

    @FunctionalInterface
    interface Sampler {
        int height(int x, int z) throws ReflectiveOperationException;
    }

    static Sampler sampler(GenerationContext ctx) throws ReflectiveOperationException {
        if (!V1) return LegacySeabed.sampler(ctx);
        if (!TerrainApi.hasHadalCarving(ctx)) return null;
        return (x, z) -> TerrainApi.oceanFloorY(ctx, x, z);
    }

    static int height(GenerationContext ctx, Sampler sampler, int x, int z) throws ReflectiveOperationException {
      return sampler == null ? OceanFloor.baseY(ctx, x, z) : sampler.height(x, z);
    }

    // Terra leaves 49 blocks of rock above its integrated Nether. Separate and
    // legacy Hadal worlds use the original Y -1728 trench bed.
    static int trenchBed(GenerationContext ctx) {
        if (!V1) return -1728;
        return TerrainApi.integratedNetherTop(ctx.biomeSource()).orElse(-1777) + 49;
    }

    static void unsupported(ReflectiveOperationException e) {
        if (warned.compareAndSet(false, true))
            LogUtils.getLogger().warn("Create: Bellwake cannot read the active deep-ocean floor. Skipping unsafe wreck placements.", e);
    }
}
