package bellwake.mixin;

import bellwake.InspectionModule;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
abstract class InspectionLightMixin {
    @Shadow @Final private NativeImage lightPixels;

    // Only change the camera lightmap after normal lighting has been computed.
    // Minecraft rebuilds every texel on the next tick, including on unequip.
    @Inject(method="updateLightTexture(F)V", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void bellwake$inspect(float partial, CallbackInfo ci){
        var mc=Minecraft.getInstance();
        if(mc.getCameraEntity()==mc.player && InspectionModule.enabled(mc.player))
            lightPixels.fillRect(0,0,lightPixels.getWidth(),lightPixels.getHeight(),0xffffffff);
    }
}
