package bellwake;

import net.minecraft.sounds.SoundEvent;

/** Announce a new kind of contact once, with a gap between simultaneous returns. */
final class RadarAudio {
    static final int MINERAL=1, ANIMAL=2, DANGER=4, START=8;
    private int previous,channels,pending,delay;

    void reset(){previous=channels=pending=delay=0;}

    int tick(int mode,int contacts,boolean quiet){
        if(mode==0){reset();return 0;}
        pending=(pending | (contacts & ~previous)) & contacts;
        previous=contacts;
        boolean changed=channels!=mode;
        channels=mode;
        if(quiet){pending=delay=0;return 0;}
        if(changed){delay=18;return START;}
        if(delay>0 && --delay>0)return 0;
        if(pending==0)return 0;
        int next=(pending&DANGER)!=0?DANGER:(pending&MINERAL)!=0?MINERAL:ANIMAL;
        pending&=~next;
        delay=24;
        return next;
    }

    static SoundEvent event(int cue){
        return switch(cue){
            case MINERAL -> DiveAudio.ORE.get();
            case ANIMAL -> DiveAudio.LIFE.get();
            case DANGER -> DiveAudio.THREAT.get();
            case START -> DiveAudio.SWEEP.get();
            default -> throw new IllegalArgumentException("Unknown radar cue");
        };
    }
}
