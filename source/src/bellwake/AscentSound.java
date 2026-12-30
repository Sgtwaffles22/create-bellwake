package bellwake;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Follow the flotation gear. Repeated Lift packets refresh the same loop. */
final class AscentSound extends AbstractTickableSoundInstance {
    private static final Map<Player,AscentSound> active=new IdentityHashMap<>();
    private final Player diver;

    private AscentSound(Player diver){
        super(DiveAudio.RISE.get(),SoundSource.PLAYERS,SoundInstance.createUnseededRandom());
        this.diver=diver;
        looping=true;
        volume=.025f;
        follow();
    }

    private void follow(){
        x=diver.getX();
        y=diver.getEyeY()-.35;
        z=diver.getZ();
    }

    @Override public void tick(){
        if(diver.isRemoved() || diver.isSilent() || !Signals.lifting(diver)){
            stop();
            return;
        }
        follow();
        volume=Math.min(.46f,volume+.04f);
    }

    static void update(SoundManager manager,Player viewer){
        // Keep this independent of the listener's helmet and oxygen alarm.
        active.entrySet().removeIf(entry -> {
            var p=entry.getKey();
            var loop=entry.getValue();
            if(viewer!=null && p.level()==viewer.level() && !p.isRemoved() && !p.isSilent()
                    && Signals.lifting(p) && !loop.isStopped() && p.distanceToSqr(viewer)<=20*20)return false;
            manager.stop(loop);
            return true;
        });
        if(viewer==null){
            Signals.LIFTS.clear();
            return;
        }
        for(var p:Signals.LIFTS.keySet()){
            if(p.level()!=viewer.level() || p.isRemoved() || p.isSilent() || !Signals.lifting(p)
                    || p.distanceToSqr(viewer)>16*16 || active.containsKey(p))continue;
            var loop=new AscentSound(p);
            active.put(p,loop);
            manager.play(loop);
        }
    }
}
