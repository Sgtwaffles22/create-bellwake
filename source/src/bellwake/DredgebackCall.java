package bellwake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A one-shot signal. The divers investigate where they heard it, even if the caller leaves. */
public final class DredgebackCall extends Item {
    static final int RANGE=24, SECONDS=15;

    DredgebackCall(){super(new Properties().stacksTo(1));}

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(!p.isAlive() || p.isSpectator() || p.getCooldowns().isOnCooldown(this))
            return InteractionResultHolder.fail(stack);
        if(!p.isUnderWater()){
            if(!level.isClientSide)p.displayClientMessage(Component.translatable("bellwake.call.dry"),true);
            return InteractionResultHolder.fail(stack);
        }
        if(level instanceof ServerLevel server){
            p.getCooldowns().addCooldown(this,SECONDS*20);
            server.playSound(null,p,DiveAudio.CALL.get(),SoundSource.PLAYERS,1f,1f);
            // Look down through the water column only. Don't send a diver through a ship's deck.
            var bed=BlockPos.containing(p.getEyePosition());
            for(int i=0;i<RANGE && server.getFluidState(bed.below()).is(FluidTags.WATER)
                    && !Dredgeback.floor(server,bed);i++)bed=bed.below();
            int answers=0;
            if(Dredgeback.floor(server,bed) && Dredgeback.submerged(server,bed)){
                for(var diver:server.getEntitiesOfClass(Dredgeback.class,p.getBoundingBox().inflate(RANGE)))
                    if(diver.distanceToSqr(p)<=RANGE*RANGE && diver.investigate(bed))answers++;
            }
            p.displayClientMessage(Component.translatable(answers==0?"bellwake.call.none":"bellwake.call.heard",answers),true);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.call.hint",RANGE).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("bellwake.call.cooldown",SECONDS).withStyle(ChatFormatting.GRAY));
    }
}
