package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import bellwake.Diving.Suit;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class HelmetAudio {
    private static final OceanAudio ocean=new OceanAudio();
    private static LocalPlayer owner;
    private static Suit worn;
    private static Regulator clock;
    private static DepthAlarm depthAlarm;
    private static SuitStrain strain;
    private static LeakAudio leak;
    private static SoundInstance breath,alarm,depthTone,creak,water;
    private static final RadarAudio radar=new RadarAudio();
    private static SoundInstance ping;
    static SoundInstance play(SoundManager manager,SoundEvent event,float volume,float pitch){
        var sound=new SimpleSoundInstance(event.getLocation(),SoundSource.PLAYERS,volume,pitch,
            SoundInstance.createUnseededRandom(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true);
        manager.play(sound);
        return sound;
    }
    private static void reset(SoundManager manager){
        radar.reset();
        if(ping!=null)manager.stop(ping);
        ping=null;
        if(breath!=null)manager.stop(breath);
        if(alarm!=null)manager.stop(alarm);
        if(depthTone!=null)manager.stop(depthTone);
        if(creak!=null)manager.stop(creak);
        if(water!=null)manager.stop(water);
        water=null;leak=null;
        creak=null;strain=null;
        depthTone=null;depthAlarm=null;
        breath=null;alarm=null;clock=null;owner=null;worn=null;
    }
    private static void otherDivers(LocalPlayer viewer){
        if(Signals.VENTS.isEmpty())return;
        Signals.VENTS.entrySet().removeIf(entry->{
            var p=entry.getKey();
            var start=entry.getValue();
            int age=p.tickCount-start.tick();
            if(p.level()!=viewer.level() || p.isRemoved() || !p.isAlive() || p.isSpectator()
                    || age<0 || age>=Respiration.length(start.suit()) || !p.isUnderWater()
                    || Diving.suit(p)!=start.suit())return true;
            if(p.distanceToSqr(viewer)<32*32 && !p.isInvisibleTo(viewer))
                Exhaust.emit(p,start.suit(),age,false);
            return false;
        });
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        var player=mc.player;
        var manager=mc.getSoundManager();
        if(player!=owner && owner!=null)reset(manager);
        if(player==null || !mc.isPaused())AscentSound.update(manager,player);
        if(player==null || !mc.isPaused())DrillDrive.update(mc);
        if(player==null){ocean.reset(manager);Signals.VENTS.clear();return;}
        if(mc.isPaused())return;
        otherDivers(player);
        if(player.getVehicle() instanceof DivingBell bell && bell.air()>0){
            // A supplied passenger isn't drawing from the suit. Keep cabin warnings audible.
            if(worn!=null)reset(manager);
            ocean.tick(mc,bell.air()<=20 || Pressure.read(player,null).near());
            return;
        }
        Suit suit=player.isAlive() && !player.isSpectator() && player.isUnderWater()?Diving.suit(player):null;
        if(suit!=worn)reset(manager);
        if(suit==null){ocean.tick(mc,false);return;}
        if(clock==null){
            owner=player;worn=suit;
            clock=new Regulator();
            depthAlarm=new DepthAlarm();
            strain=new SuitStrain(new java.util.Random());
            leak=new LeakAudio(new java.util.Random());
        }
        var oxygen=Oxygen.read(player);
        var cue=clock.tick(suit,oxygen);
        var pressure=Pressure.read(player,suit);
        var depthCue=depthAlarm.tick(pressure);
        if(depthCue!=DepthAlarm.Cue.NONE){
            if(depthTone!=null)manager.stop(depthTone);
            depthTone=switch(depthCue){
                case LIMIT -> play(manager,DiveAudio.LIMIT.get(),.54f,1);
                case ASCEND -> play(manager,DiveAudio.ASCEND.get(),.64f,1);
                case STOP, NONE -> null;
            };
        }
        boolean alarmStarts=cue.ring() || depthCue==DepthAlarm.Cue.LIMIT || depthCue==DepthAlarm.Cue.ASCEND;
        boolean quiet=alarmStarts || cue.warning()!=Regulator.Warning.NONE || pressure.near()
            || pressure.over() || player.isSilent() || !mc.options.getCameraType().isFirstPerson()
            || mc.screen instanceof net.createmod.ponder.foundation.ui.PonderUI;
        int channels=RadarDisplay.channels();
        int signal=radar.tick(channels,RadarDisplay.contacts(player),quiet);
        if(ping!=null && (channels==0 || quiet || signal!=0)){
            manager.stop(ping);
            ping=null;
        }
        if(signal!=0)ping=play(manager,RadarAudio.event(signal),signal==RadarAudio.DANGER?.35f:.24f,1);
        var drip=leak.tick(oxygen.cracks(),alarmStarts);
        if(water!=null && (oxygen.cracks()==0 || alarmStarts || drip!=null)){
            manager.stop(water);
            water=null;
        }
        if(drip!=null)water=play(manager,DiveAudio.LEAK.get(drip.bank()).get(),drip.volume(),drip.pitch());
        var flex=strain.tick(suit,pressure,alarmStarts);
        if(creak!=null && (!SuitStrain.audible(pressure) || alarmStarts || flex!=null)){
            manager.stop(creak);
            creak=null;
        }
        if(flex!=null)creak=play(manager,DiveAudio.CREAK.get(),flex.volume(),flex.pitch());
        ocean.tick(mc,cue.warning()!=Regulator.Warning.NONE || pressure.over()
                || (depthTone!=null && manager.isActive(depthTone)));
        if(cue.ventAge()>=0)Exhaust.emit(player,suit,cue.ventAge(),
                mc.getCameraEntity()==player && mc.options.getCameraType().isFirstPerson());
        if(cue.stopBreath() && breath!=null){manager.stop(breath);breath=null;}
        if(cue.stopAlarm() && alarm!=null){manager.stop(alarm);alarm=null;}
        if(cue.inhale()){
            if(breath!=null)manager.stop(breath);
            breath=play(manager,DiveAudio.SETS.get(suit).breath().get(),.38f,.975f+player.getRandom().nextFloat()*.05f);
        }
        if(cue.ring()){
            if(alarm!=null)manager.stop(alarm);
            boolean empty=cue.warning()==Regulator.Warning.EMPTY;
            float pitch=cue.warning()==Regulator.Warning.CRITICAL?1.13f:1;
            alarm=play(manager,(empty?DiveAudio.EMPTY:DiveAudio.LOW).get(),.61f,pitch);
        }
    }
}
