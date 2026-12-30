package bellwake;

import bellwake.Diving.Suit;
import java.util.random.RandomGenerator;

/** Local armor strain, measured against the active suit rating rather than absolute Y. */
final class SuitStrain {
    record Cue(float volume,float pitch) {}
    private final RandomGenerator random;
    private int elapsed,quiet;
    private float jitter;
    private boolean active;

    SuitStrain(RandomGenerator random){this.random=random;}

    static boolean audible(Pressure pressure){
        return pressure.depth()*4>=pressure.limit()*3;
    }

    Cue tick(Suit suit,Pressure pressure,boolean alarmStarts){
        if(!audible(pressure)){
            active=false;
            elapsed=quiet=0;
            return null;
        }
        double ratio=(double)pressure.depth()/pressure.limit();
        boolean over=pressure.over();
        double load=over?Math.min(1,(ratio-1)*4):(ratio-.75)*4;
        // Re-evaluate the interval every tick so a rapid descent never inherits
        // the full wait from shallow water. Cap the rate beyond 125% depth.
        double interval=over?56-18*load:230-140*load;
        if(!active){
            active=true;
            jitter=.9f+random.nextFloat()*.2f;
            elapsed=(int)(interval*jitter*.75);
        }
        elapsed++;
        if(alarmStarts)quiet=12;
        if(quiet>0){quiet--;return null;}
        if(elapsed<interval*jitter)return null;
        elapsed=0;
        jitter=.9f+random.nextFloat()*.2f;
        float volume=(float)(over?.44+.13*load:.14+.19*load);
        float pitch=switch(suit){
            case SOUNDER -> 1.14f;
            case LINEMAN -> 1.0f;
            case BREAKER -> .86f;
        };
        return new Cue(volume,pitch+random.nextFloat()*.08f-.04f);
    }
}
