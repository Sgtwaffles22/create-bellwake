package bellwake;

import java.util.random.RandomGenerator;

/** Local, intermittent leaks follow the lens, even after pressure returns to safe levels. */
final class LeakAudio {
    record Cue(int bank,float volume,float pitch) {}
    private static final int[] INTERVAL={0,86,64,49,37,28,21};
    private final RandomGenerator random;
    private int stage,wait;

    LeakAudio(RandomGenerator random){this.random=random;}

    Cue tick(int damage,boolean alarmStarts){
        if(damage!=stage){
            stage=damage;
            wait=16; // Leave room for the initial glass snap.
        }
        if(stage==0)return null;
        if(alarmStarts)wait=Math.max(wait,10);
        if(--wait>0)return null;
        wait=Math.round(INTERVAL[stage]*(.92f+.16f*random.nextFloat()));
        return new Cue((stage-1)/2,.12f+.06f*stage,.94f+.12f*random.nextFloat());
    }
}
