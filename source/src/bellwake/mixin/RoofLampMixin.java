package bellwake.mixin;

import bellwake.WreckWater;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The collar's flush corner lights are vanilla blocks. Seal only lamps set into plating. */
@Mixin(ClientLevel.class)
abstract class RoofLampMixin {
    @Inject(method="trySpawnDripParticles", at=@At("HEAD"), cancellable=true, require=1)
    private void bellwake$sealLamp(BlockPos pos, BlockState state, ParticleOptions particle,
                                    boolean sturdy, CallbackInfo ci) {
        if (particle == ParticleTypes.DRIPPING_WATER && state.is(Blocks.SEA_LANTERN)
                && WreckWater.framedLamp((ClientLevel)(Object)this, pos)) ci.cancel();
    }
}
