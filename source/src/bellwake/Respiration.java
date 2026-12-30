package bellwake;

import java.util.*;
import bellwake.Diving.Suit;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Shared phase clock for the wearer's audio and both views of the exhaust. */
final class Respiration {
    // Start at the dump valve release in the two recordings, not at intake.
    static int period(Suit s){return switch(s){case SOUNDER->82;case BREAKER->100;case LINEMAN->90;};}
    static int release(Suit s){return switch(s){case SOUNDER->31;case BREAKER->40;case LINEMAN->34;};}
    static int length(Suit s){return switch(s){case SOUNDER->30;case BREAKER->38;case LINEMAN->32;};}
    private int phase=-1;
    private Suit worn;
    int advance(Suit suit,boolean supplied){
        if(suit!=worn || !supplied)phase=-1;
        worn=suit;
        if(supplied)phase=(phase+1)%period(suit);
        return phase;
    }
    static int ventAge(Suit suit,int phase){
        int age=phase-release(suit);
        return age>=0 && age<length(suit)?age:-1;
    }

    private static final Map<ServerPlayer,Respiration> OTHERS=new WeakHashMap<>();
    static void tick(ServerPlayer player,Suit suit){
        Respiration clock=OTHERS.get(player);
        if(clock==null && suit==null)return;
        if(clock==null){clock=new Respiration();OTHERS.put(player,clock);}
        boolean supplied=suit!=null && (player.isCreative() || Diving.air(Diving.suppliedTanks(player))>0);
        var message=clock.update(player.getId(),suit,supplied);
        if(message!=null)PacketDistributor.sendToPlayersTrackingEntity(player,message);
        if(suit==null)OTHERS.remove(player);
    }
    // Only send a start and, for a cut-short breath, a cancellation.
    // Remote clients have no access to the contents of the wearer's inventory.
    Signals.Vent update(int id,Suit suit,boolean supplied){
        Suit last=worn;
        boolean active=last!=null && ventAge(last,phase)>=0;
        int next=advance(suit,supplied && suit!=null);
        if(active && (!supplied || suit!=last))return new Signals.Vent(id,last,false);
        if(suit!=null && next==release(suit))return new Signals.Vent(id,suit,true);
        return null;
    }
}
