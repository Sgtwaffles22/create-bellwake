package bellwake.mixin;

import bellwake.SoundMix;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.At;

/** Preserve the identity and lifecycle of tickable motor and ambience loops. */
@Mixin(AbstractSoundInstance.class)
abstract class BellSoundMixin {
    @Shadow @Final protected ResourceLocation location;
    @Inject(method="getVolume()F",at=@At("RETURN"),cancellable=true)
    private void bellwake$mix(CallbackInfoReturnable<Float> result){
        if(location.getNamespace().equals("bellwake"))result.setReturnValue(result.getReturnValueF()*SoundMix.gain(location));
    }
}
