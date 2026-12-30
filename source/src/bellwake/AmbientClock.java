package bellwake;

import java.util.random.RandomGenerator;

/** Short, separated events. Never draw from the level's or player's random stream. */
final class AmbientClock {
    enum Cue { CURRENT, HULL, CHAIN, VENT }
    private final RandomGenerator random;
    private int waiting, quiet;
    private boolean wreck;
    private Cue last;

    AmbientClock(RandomGenerator random){this.random=random;}

    void reset(){
        waiting=quiet=0;
        wreck=false;
        last=null;
    }

    Cue tick(boolean nearHull){
        if(quiet>0)quiet--;
        if(waiting==0 || nearHull!=wreck){
            wreck=nearHull;
            waiting=nearHull?random.nextInt(80,161):random.nextInt(200,401);
        }
        if(--waiting>0)return null;
        if(quiet>0){waiting=quiet;return null;}
        quiet=240;
        if(!wreck){
            waiting=random.nextInt(680,1301);
            return Cue.CURRENT;
        }
        waiting=random.nextInt(340,681);
        Cue next;
        do{
            next=switch(random.nextInt(3)){
                case 0 -> Cue.HULL;
                case 1 -> Cue.CHAIN;
                default -> Cue.VENT;
            };
        }while(next==last);
        last=next;
        return next;
    }
}
