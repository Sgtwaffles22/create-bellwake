package bellwake;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

/** Recognize flooded decks from loaded blocks, including wrecks saved before this patch. */
public final class WreckWater {
    private static final TagKey<Block> PLATE = TagKey.create(Registries.BLOCK, Bellwake.id("hull_plating"));
    private static final int HEIGHT = 26; // tallest liner, from keel to stack
    private static final int RADIUS = 5; // center of the liner saloon to the nearest plated bulkhead
    private WreckWater() {}

    public static boolean covered(ChunkAccess chunk, BlockPos eye, int sea) {
        if (!(chunk instanceof LevelChunk loaded)) return false;
        int x = eye.getX(), y = eye.getY(), z = eye.getZ();
        if (y < chunk.getMinBuildHeight() || y >= sea || sea > chunk.getMaxBuildHeight()
                || !chunk.getFluidState(eye).is(FluidTags.WATER)
                || !chunk.getNoiseBiome(x >> 2, (sea-1) >> 2, z >> 2).is(BiomeTags.IS_OCEAN)) return false;

        // Only bridge a ship-height interruption in the ocean. Require real water
        // above the hull, preserving the normal ice exception and excluding caves.
        boolean hull = false;
        int airGaps = 0;
        for (int i = y + 1; i < sea; i++) {
            var section = chunk.getSection(chunk.getSectionIndex(i));
            if (section.hasOnlyAir()) return false;
            if ((i & 15) == 0 && !section.getStates().maybeHas(s -> !s.getFluidState().is(FluidTags.WATER))) {
                i += 15;
                continue;
            }
            if (section.getFluidState(x & 15, i & 15, z & 15).is(FluidTags.WATER)) continue;
            var cover = section.getBlockState(x & 15, i & 15, z & 15);
            if (i >= 0 && cover.is(BlockTags.ICE)) continue;
            if (i - y > HEIGHT || i == sea-1 || cover.is(BlockTags.BASE_STONE_OVERWORLD))
                return false;
            // A breach can have a small air gap above a submerged camera before
            // water settles. A dry camera was already rejected at the entrance.
            if (cover.isAir() && ++airGaps > 2) return false;
            if (!hull) {
                if (nearHull(loaded, x, i, z)==null) return false;
                hull = true;
            }
        }
        return hull;
    }

    // Fixtures and glass may be overhead. Look for a cluster of plates around
    // that obstruction, including across a chunk seam. Never request chunk loads.
    static BlockPos nearHull(LevelChunk current, int x, int roof, int z) {
        int plates = 0;
        int bottom = Math.max(roof - RADIUS, current.getMinBuildHeight());
        int top = Math.min(roof + RADIUS, current.getMaxBuildHeight() - 1);
        for (int cx = (x-RADIUS)>>4; cx <= (x+RADIUS)>>4; cx++) {
            for (int cz = (z-RADIUS)>>4; cz <= (z+RADIUS)>>4; cz++) {
                var neighbor = current.getLevel().getChunkSource().getChunkNow(cx, cz);
                if (neighbor == null) continue;
                int left = Math.max(0, x-RADIUS-(cx<<4)), right = Math.min(15, x+RADIUS-(cx<<4));
                int near = Math.max(0, z-RADIUS-(cz<<4)), far = Math.min(15, z+RADIUS-(cz<<4));
                for (int base = bottom; base <= top; base = (base | 15) + 1) {
                    var section = neighbor.getSection(neighbor.getSectionIndex(base));
                    if (!section.getStates().maybeHas(s -> s.is(PLATE))) continue;
                    int end = Math.min(top, base | 15);
                    for (int h = base; h <= end; h++)
                        for (int a = left; a <= right; a++)
                            for (int b = near; b <= far; b++)
                                if (section.getBlockState(a, h & 15, b).is(PLATE) && ++plates == 3)
                                    return new BlockPos((cx<<4)+a,h,(cz<<4)+b);
                }
            }
        }
        return null;
    }
}
