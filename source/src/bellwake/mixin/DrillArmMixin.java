package bellwake.mixin;

import bellwake.DrillDrive;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class DrillArmMixin {
    @Inject(method="setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",at=@At("TAIL"))
    private void bellwake$brace(LivingEntity wearer,float walk,float amount,float age,float yaw,float pitch,CallbackInfo ci){
        if(wearer instanceof Player player)
            DrillDrive.brace((PlayerModel<?>)(Object)this,player,walk,amount,age,pitch);
    }
}
