package bellwake;

/** The two visor warnings share a sound channel, separate from the breathing regulator. */
final class DepthAlarm {
    enum Cue { NONE, LIMIT, ASCEND, STOP }
    private static final int REPEAT_TICKS=60;
    private boolean near, over;
    private int repeat, chimeCooldown;

    Cue tick(Pressure gauge){
        boolean wasNear=near, wasOver=over;
        near=gauge.near();
        over=gauge.over();
        if(chimeCooldown>0)chimeCooldown--;

        // A fast descent can cross both thresholds in one tick.
        if(over){
            if(!wasOver || --repeat==0){
                repeat=REPEAT_TICKS;
                return Cue.ASCEND;
            }
            return Cue.NONE;
        }
        // Returning through amber on the way up must not sound a new warning.
        if(wasOver || (wasNear && !near))return Cue.STOP;
        if(near && !wasNear && chimeCooldown==0){
            chimeCooldown=40; // Avoid repeated chimes while bobbing across the boundary.
            return Cue.LIMIT;
        }
        return Cue.NONE;
    }
}
