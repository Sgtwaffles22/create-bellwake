package bellwake;

import bellwake.Diving.Suit;

/** One clock per wearer. A quieter reserve reminder gives way to an urgent alarm. */
final class Regulator {
    enum Warning { NONE, LOW, CRITICAL, EMPTY }
    record Cue(boolean inhale,Warning warning,boolean ring,boolean stopBreath,boolean stopAlarm,int ventAge){}
    private final Respiration breath=new Respiration();
    private int alarmTicks;
    private boolean breathing;
    private Warning previous=Warning.NONE;

    Cue tick(Suit suit,Oxygen reading){
        int percent=reading.level();
        boolean supplied=percent>0;
        Warning now=percent==0?Warning.EMPTY:percent<=5?Warning.CRITICAL:percent<=10?Warning.LOW:Warning.NONE;
        boolean changed=previous!=now,stopBreath=breathing&&!supplied;
        boolean stopAlarm=changed && previous!=Warning.NONE;
        if(changed)alarmTicks=0;
        boolean ring=now!=Warning.NONE && alarmTicks--<=0;
        if(ring)alarmTicks=switch(now){case LOW->120;case CRITICAL->50;case EMPTY->30;default->0;} - 1;
        int phase=breath.advance(suit,supplied);
        previous=now;breathing=supplied;
        return new Cue(phase==0,now,ring,stopBreath,stopAlarm,Respiration.ventAge(suit,phase));
    }
}
