package bellwake;

import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class BreakDebris implements IClientBlockExtensions {
    private static final int MAX_FRAGMENTS = 12;

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        var debris = new BreakDebris();
        for (var entry : Bellwake.BLOCKS.getEntries()) {
            if (!event.isBlockRegistered(entry.get())) event.registerBlock(debris, entry.get());
        }
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine engine) {
        if (!state.shouldSpawnTerrainParticles()) return true;

        // Vanilla emits at least eight particles per box. Budget once for the whole
        // shape so increasing the resolution of a curve never multiplies the burst.
        var boxes = state.getShape(level, pos).toAabbs();
        double total = 0;
        for (var box : boxes) total += volume(box);
        if (total <= 0) return true;

        int count = Mth.clamp(Mth.ceil(total * MAX_FRAGMENTS), 3, MAX_FRAGMENTS);
        var particle = new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos);
        var random = level.getRandom();
        int index = 0;
        var box = boxes.getFirst();
        double end = volume(box);
        // Sample equal portions of occupied volume, skipping gaps between parts.
        for (int i = 0; i < count; i++) {
            double target = (i + random.nextDouble()) * total / count;
            while (target >= end && index + 1 < boxes.size()) {
                box = boxes.get(++index);
                end += volume(box);
            }
            double x = Mth.lerp(random.nextDouble(), box.minX, box.maxX);
            double y = Mth.lerp(random.nextDouble(), box.minY, box.maxY);
            double z = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
            level.addParticle(particle, pos.getX() + x, pos.getY() + y, pos.getZ() + z,
                x - 0.5, y - 0.5, z - 0.5);
        }
        return true;
    }

    private static double volume(AABB box) {
        return box.getXsize() * box.getYsize() * box.getZsize();
    }
}
