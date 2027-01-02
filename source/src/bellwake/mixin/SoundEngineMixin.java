package bellwake.mixin;

import bellwake.SoundMix;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One-shots such as breaths keep their starting gain unless the engine refreshes it. */
@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Shadow @Final private Map<SoundInstance,ChannelAccess.ChannelHandle> instanceToChannel;
    @Shadow @Final private Options options;
    @Shadow private float calculateVolume(SoundInstance sound){throw new AssertionError();}

    // Vanilla revisits every source when any category moves and stops those at zero.
    // Preserve a Bellwake-only mute through that pass. Real category mutes still stop playback.
    @ModifyArg(method="updateCategoryVolume",at=@At(value="INVOKE",
        target="Ljava/util/Map;forEach(Ljava/util/function/BiConsumer;)V"),index=0,require=0)
    private BiConsumer<SoundInstance,ChannelAccess.ChannelHandle> bellwake$keepPosition(
            BiConsumer<SoundInstance,ChannelAccess.ChannelHandle> update){
        return (sound,handle)->{
            if(SoundMix.gain(sound.getLocation())==0 && options.getSoundSourceVolume(sound.getSource())>0)
                handle.execute(channel->channel.setVolume(0));
            else update.accept(sound,handle);
        };
    }

    @Inject(method="tick(Z)V",at=@At("HEAD"),require=1)
    private void bellwake$refreshMix(boolean paused,CallbackInfo ci){
        int changes=SoundMix.takeChanges();
        if(changes==0)return;
        instanceToChannel.forEach((sound,handle)->{
            if(handle.isStopped() || !SoundMix.affected(sound.getLocation(),changes))return;
            // Includes BellSoundMixin and the vanilla category. Keep playback position at zero gain.
            float volume=calculateVolume(sound);
            handle.execute(channel->channel.setVolume(volume));
        });
    }
}
