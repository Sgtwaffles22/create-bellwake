package bellwake.mixin;

import bellwake.InspectionModule;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Let Terra reset only its visual fade. Leave its deep calls intact. */
@Pseudo
@Mixin(targets={"terra.client.DiveState","descent.client.DiveState"},remap=false)
abstract class InspectionFadeMixin {
    @ModifyVariable(method="fade(DZZ)F",at=@At("HEAD"),argsOnly=true,ordinal=1,require=0,remap=false)
    private boolean bellwake$clearWater(boolean fade){
        var mc=Minecraft.getInstance();
        return fade && !(mc.getCameraEntity()==mc.player && InspectionModule.enabled(mc.player));
    }
}
