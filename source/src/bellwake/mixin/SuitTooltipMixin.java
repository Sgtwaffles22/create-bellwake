package bellwake.mixin;

import bellwake.Visor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Some HUD combinations clip Jade's stand tooltip down to its bottom edge. */
@Pseudo
@Mixin(targets="snownee.jade.overlay.OverlayRenderer",remap=false)
abstract class SuitTooltipMixin {
    @Inject(method="renderOverlay478757",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void bellwake$viewSuit(CallbackInfo ci){
        if(Visor.viewingSuit())ci.cancel();
    }
}
