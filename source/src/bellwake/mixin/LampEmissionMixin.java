package bellwake.mixin;

import bellwake.LampLight;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockLightEngine.class)
abstract class LampEmissionMixin implements LampLight.Access {
    @Unique private final LampLight bellwake$lights=new LampLight();

    @Override public LampLight bellwake$lamps(){return bellwake$lights;}

    @Inject(method="getEmission",at=@At("RETURN"),cancellable=true)
    private void bellwake$emit(long pos,BlockState state,CallbackInfoReturnable<Integer> result){
        if(bellwake$lights.emits(pos) && result.getReturnValueI()<LampLight.LEVEL)
            result.setReturnValue(LampLight.LEVEL);
    }
}
