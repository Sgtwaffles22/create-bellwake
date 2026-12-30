package bellwake;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/** Predict the first water block above the finished seabed, without loading adjacent chunks. */
final class Seabed {
    private static final AtomicBoolean warned = new AtomicBoolean();

    // Long Descent excavates its ocean in the carver pass, after structure starts
    // are saved. Its public sampler takes the active world settings via Strata.
    // Resolve only for that source so normal worlds need no extra mod or config.
    static Method sampler(GenerationContext ctx) throws ReflectiveOperationException {
        var source = ctx.biomeSource();
        Class<?> type = source.getClass();
        if (!type.getName().equals("descent.Strata") || !type.getField("hadal").getBoolean(source)) return null;
        var loader = type.getClassLoader();
        int minY = loader.loadClass("descent.Depth").getField("BEYOND").getInt(null);
        if (ctx.heightAccessor().getMinBuildHeight() != minY) return null;
        return loader.loadClass("descent.HadalOcean").getMethod("seabed",
            Climate.Sampler.class, int.class, int.class, type);
    }

    static int height(GenerationContext ctx, Method sampler, int x, int z) throws ReflectiveOperationException {
        var generator = ctx.chunkGenerator();
        int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                                             ctx.heightAccessor(), ctx.randomState());
        if (sampler == null || height >= generator.getSeaLevel()) return height;
        var climate = ctx.randomState().sampler();
        var source = ctx.biomeSource();
        if (!source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(generator.getSeaLevel()-1),
                QuartPos.fromBlock(z), climate).is(BiomeTags.IS_OCEAN)) return height;
        int carved = (int) sampler.invoke(null, climate, x, z, source);
        // The sampler returns the last solid block. A shallow column can keep
        // its original, lower terrain when no carving is required.
        return Math.min(height, carved + 1);
    }

    static void unsupported(ReflectiveOperationException e) {
        if (warned.compareAndSet(false, true))
            LogUtils.getLogger().warn("Create: Bellwake cannot read the active deep-ocean floor. Skipping unsafe wreck placements.", e);
    }
}
