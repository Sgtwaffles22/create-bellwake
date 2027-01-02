package bellwake;

import bellwake.internal.terracore.OceanFloor;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/** Predict the first water block above the finished seabed, without loading adjacent chunks. */
final class LegacySeabed {
    // Only Terra Profunda releases predating Terra Core v1 need reflective access.
    static Seabed.Sampler sampler(GenerationContext ctx) throws ReflectiveOperationException {
        var source = ctx.biomeSource();
        Class<?> type = source.getClass();
        if (!(type.getName().equals("descent.Strata") || type.getName().equals("terra.Strata"))
                || !type.getField("hadal").getBoolean(source)) return null;
        var loader = type.getClassLoader();
        String prefix = type.getPackageName() + ".";
        int minY = loader.loadClass(prefix + "Depth").getField("BEYOND").getInt(null);
        if (ctx.heightAccessor().getMinBuildHeight() != minY) return null;
        var method = loader.loadClass(prefix + "HadalOcean").getMethod("seabed",
            Climate.Sampler.class, int.class, int.class, type);
        return (x, z) -> {
            int height = OceanFloor.baseY(ctx, x, z);
            if (!OceanFloor.canCarve(ctx, x, z, height)) return height;
            int bed = (int) method.invoke(null, ctx.randomState().sampler(), x, z, source);
            return OceanFloor.afterCut(height, bed);
        };
    }
}
