package bellwake.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.KelpFeature;
import net.minecraft.world.level.levelgen.feature.SeagrassFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Filter the actual root position, including the random horizontal offset for seagrass.
 * Only the feature's initial water check sees the exclusion. No terrain is replaced. */
@Mixin({KelpFeature.class,SeagrassFeature.class})
abstract class DeepPlantsMixin {
    @Redirect(method="place",at=@At(value="INVOKE",ordinal=0,
        target="Lnet/minecraft/world/level/WorldGenLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),require=1)
    private BlockState bellwake$root(WorldGenLevel world,BlockPos pos){
        if(world instanceof WorldGenRegion && world.getSeaLevel()-pos.getY()>100)
            return Blocks.AIR.defaultBlockState();
        return world.getBlockState(pos);
    }
}
