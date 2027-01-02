package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Keep machinery, ambience and recordings in sync when their Bellwake fader starts at zero. */
abstract class ContinuousSound extends AbstractTickableSoundInstance {
    ContinuousSound(SoundEvent event,SoundSource source){
        super(event,source,SoundInstance.createUnseededRandom());
    }

    @Override public final boolean canStartSilent(){
        // The running device may never send another start event. Respect Minecraft category mutes.
        return !isStopped() && SoundMix.gain(getLocation())==0
            && Minecraft.getInstance().options.getSoundSourceVolume(getSource())>0;
    }
}
