package bellwake.mixin;

import bellwake.WreckWater;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional hook into Terra's camera-column test. No client classes required. */
@Pseudo
@Mixin(targets = {"terra.client.DiveColumn", "descent.client.DiveColumn"}, remap = false)
abstract class DiveColumnMixin {
    @Inject(method = "open(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/core/BlockPos;I)Z",
            at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void bellwake$floodedHull(ChunkAccess chunk, BlockPos eye, int sea,
                                              CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() && WreckWater.covered(chunk, eye, sea))
            result.setReturnValue(true);
    }
}
