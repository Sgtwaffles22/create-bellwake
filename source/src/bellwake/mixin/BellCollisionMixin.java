package bellwake.mixin;

import bellwake.BellShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sable replaces EntityGetter.isUnobstructed. Leave entity queries to the pack
 * and specialize only the conversion of a Bellwake cabin's own bounding box. */
@Mixin(Shapes.class)
abstract class BellCollisionMixin {
    @Inject(method="create(Lnet/minecraft/world/phys/AABB;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
            at=@At("HEAD"),cancellable=true)
    private static void bellwake$body(AABB box,CallbackInfoReturnable<VoxelShape> result){
        if(box instanceof BellShape.Bounds bell)result.setReturnValue(bell.worldShape());
    }
}
