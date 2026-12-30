package bellwake.mixin;

import bellwake.LampLight;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.LightEventListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightEngine.class)
abstract class LampSectionMixin implements LightEventListener {
    @Inject(method="queueSectionData",at=@At("HEAD"))
    private void bellwake$replace(long section,DataLayer layer,CallbackInfo ci){
        if(this instanceof LampLight.Access access)access.bellwake$lamps().replacing(this,section);
    }
    @Inject(method="runLightUpdates",at=@At("RETURN"))
    private void bellwake$restore(CallbackInfoReturnable<Integer> ci){
        if(this instanceof LampLight.Access access)access.bellwake$lamps().restored(this);
    }
}
