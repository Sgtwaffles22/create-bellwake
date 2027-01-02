package bellwake;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import bellwake.Diving.Suit;

/** Common registration and positional sounds. No client classes on a dedicated server. */
final class DiveAudio {
    static final DeferredRegister<SoundEvent> EVENTS=DeferredRegister.create(Registries.SOUND_EVENT,"bellwake");
    record Set(Supplier<SoundEvent> breath,Supplier<SoundEvent> step,Supplier<SoundEvent> tool,Supplier<SoundEvent> land){}
    private static Supplier<SoundEvent> sound(String id){
        return EVENTS.register(id,SoundEvent::createVariableRangeEvent);
    }
    // Match the client attenuation distances in sounds.json so far-off calls reach listeners.
    private static Supplier<SoundEvent> dredgeback(String cue,float distance){
        return EVENTS.register("dredgeback."+cue,id->SoundEvent.createFixedRangeEvent(id,distance));
    }
    static final Supplier<SoundEvent> DIVER_BREATH=dredgeback("breath",16),
        DIVER_STEP=dredgeback("step",24), DIVER_GROAN=dredgeback("groan",56),
        DIVER_DRILL=dredgeback("drill",24), CALL=dredgeback("call",DredgebackCall.RANGE);
    static final Supplier<SoundEvent> DRILL_LOCK=sound("auger.lock"), DRILL_START=sound("auger.start"),
        DRILL_RUN=sound("auger.run"), DRILL_CHIP=sound("auger.chip"), DRILL_BRAKE=sound("auger.brake");
    static final Supplier<SoundEvent> DRILL_ORE=sound("auger.ore"), DRILL_STALL=sound("auger.stall");
    static final Supplier<SoundEvent> SELECT=sound("radar.switch"), SWEEP=sound("radar.sweep"),
        ORE=sound("radar.ore"), LIFE=sound("radar.life"), THREAT=sound("radar.threat");
    static final Supplier<SoundEvent> LOW=sound("oxygen.low"),EMPTY=sound("oxygen.empty");
    static final Supplier<SoundEvent> LIMIT=sound("pressure.limit"), ASCEND=sound("pressure.ascend");
    static final Supplier<SoundEvent> STEEL_STRAIN=sound("station.hull"), PANES=sound("station.glass"),
        PIPE_SHAKE=sound("station.pipes"), PRESSURE_POP=sound("station.pop");
    static final Supplier<SoundEvent> PRESSURE_KLAXON=sound("station.pressure"),
        BREACH_KLAXON=sound("station.breach");
    static final Supplier<SoundEvent> CREAK=sound("pressure.creak");
    static final Supplier<SoundEvent> TAP=sound("deep.knock"),RETURN=sound("radar.return"),
        HAUL=sound("bell.haul"),RAY=EVENTS.register("deep.hollowray",id->SoundEvent.createFixedRangeEvent(id,80));
    private static final List<Supplier<SoundEvent>> GLASS=java.util.stream.IntStream
        .rangeClosed(1,HelmetWorkshop.STAGES).mapToObj(i -> sound("pressure.glass_"+i)).toList();
    static final List<Supplier<SoundEvent>> LEAK=List.of(
        sound("pressure.drip"),sound("pressure.trickle"),sound("pressure.spray"));
    static final Supplier<SoundEvent> SWITCH=sound("bell.switch"), BOARD=sound("bell.board"),
        ENGAGE=sound("bell.engage"), DRIVE=sound("bell.drive"), BRAKE=sound("bell.brake"),
        IMPACT=sound("bell.impact"), DOCK=sound("bell.dock"), PURGE=sound("bell.vent"),
        BUBBLES=sound("bell.bubbles"), WARNING=sound("bell.warning"), KNOCK=sound("bell.knock");
    static final Supplier<SoundEvent> WATER=sound("deep.water"), DISTANT=sound("deep.call"),
        CLICKS=sound("deep.clicks"), PLUME=sound("deep.plume"), RUMBLE=sound("deep.rumble");
    static final List<Supplier<SoundEvent>> RECORDS=BlackBoxReader.TRACKS.stream().map(k->sound("black_box."+k)).toList();
    static final Supplier<SoundEvent> CURRENT=sound("ambient.current"),HULL=sound("ambient.hull"),
        CHAIN=sound("ambient.chain"),VENT=sound("ambient.vent");
    static final Supplier<SoundEvent> DEPLOY=sound("rescue.deploy"), RISE=sound("rescue.rise"),
        SURFACE=sound("rescue.surface"), BLOCKED=sound("rescue.blocked");
    static final Map<Suit,Set> SETS=new EnumMap<>(Suit.class);
    static {
        for(Suit suit:Suit.values()){
            String key=suit.name().toLowerCase(Locale.ROOT)+".";
            SETS.put(suit,new Set(sound(key+"breath"),sound(key+"step"),sound(key+"tool"),sound(key+"land")));
        }
    }
    // Only the wearer hears new damage. Skipped stages never queue a burst of sounds.
    static void crack(ServerPlayer p,int stage){
        if(!p.isSilent())
            p.playNotifySound(GLASS.get(stage-1).get(),SoundSource.PLAYERS,.43f+.045f*stage,1);
    }
    static void tool(ServerPlayer p,Suit suit){
        if(!p.isSilent())p.serverLevel().playSound(null,p.getX(),p.getEyeY()-.45,p.getZ(),
                SETS.get(suit).tool.get(),SoundSource.PLAYERS,.83f,1);
    }
    private static final Map<ServerPlayer,Landing> LANDINGS=new WeakHashMap<>();
    // Measure changes in feet height: vertical velocity has often been zeroed
    // by collision resolution when the server receives the grounded update.
    static final class Landing {
        private Suit worn;
        private double x,y,z,drop,speed;
        private int cooldown,still;
        private boolean grounded;
        float update(Suit suit,double x,double y,double z,boolean onFloor){
            double down=this.y-y;
            boolean reset=worn!=suit || Math.abs(down)>1.5 || Math.hypot(x-this.x,z-this.z)>2.0;
            boolean wasGrounded=grounded;
            worn=suit;this.x=x;this.y=y;this.z=z;grounded=onFloor;
            if(cooldown>0)cooldown--;
            if(reset || wasGrounded || down<-.02 || (Math.abs(down)<.001 && ++still>5)){
                drop=speed=0;
                return 0;
            }
            if(down>.001){
                still=0;
                drop+=down;
                speed=Math.max(speed,down);
            }
            if(!onFloor)return 0;
            boolean impact=drop>=.28 && cooldown==0;
            float volume=(float)Math.min(1.0,.67+speed*1.2);
            drop=speed=0;
            if(!impact)return 0;
            cooldown=14;
            return volume;
        }
    }
    private static final Map<ServerPlayer,Stride> WALK=new WeakHashMap<>();
    static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        Suit suit=p.isAlive() && !p.isSpectator() && p.isUnderWater()?Diving.suit(p):null;
        Respiration.tick(p,suit);
        if(suit==null || p.isPassenger() || p.getAbilities().flying || p.isFallFlying()){
            LANDINGS.remove(p);WALK.remove(p);return;
        }
        float impact=LANDINGS.computeIfAbsent(p,k->new Landing()).update(suit,p.getX(),p.getY(),p.getZ(),p.onGround());
        if(impact>0){
            Sediment.land(p,suit,impact);
            if(!p.isSilent())p.serverLevel().playSound(null,p.getX(),p.getY()+.14,p.getZ(),SETS.get(suit).land.get(),
                SoundSource.PLAYERS,impact,.97f+p.getRandom().nextFloat()*.06f);
        }
        if(!p.onGround() || p.isSwimming()){
            WALK.remove(p);return;
        }
        var walk=WALK.computeIfAbsent(p,k->new Stride());
        if(walk.step(suit,p.getX(),p.getZ())){
            Sediment.kick(p,suit,walk.left);
            if(p.isSilent())return;
            float volume=suit==Suit.BREAKER?.62f:.49f;
            p.serverLevel().playSound(null,p.getX(),p.getY()+.16,p.getZ(),SETS.get(suit).step.get(),
                SoundSource.PLAYERS,p.isShiftKeyDown()?volume*.45f:volume,.955f+p.getRandom().nextFloat()*.09f);
        }
    }
    static final class Stride {
        private Suit worn;
        private double x,z,distance;
        private int cooldown;
        private boolean left;
        boolean step(Suit suit,double px,double pz){
            double delta=Math.hypot(px-x,pz-z);
            x=px;z=pz;
            if(suit!=worn || delta>1.5){
                distance=0;worn=suit;cooldown=0;return false;
            }
            if(cooldown>0)cooldown--;
            if(delta<.002)return false;
            // Space the shared sound and silt impact farther apart as the boots swing.
            double stride=switch(suit){case SOUNDER->1.11;case BREAKER->.97;case LINEMAN->1.04;};
            distance=Math.min(distance+delta,1.25*stride);
            if(distance<stride || cooldown>0)return false;
            distance-=stride;
            left=!left;
            cooldown=suit==Suit.BREAKER?11:9;
            return true;
        }
    }
}
