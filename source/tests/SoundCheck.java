package suitcheckmod;

import bellwake.SoundMix;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import org.lwjgl.openal.AL10;

/** Disposable client only. Check actual OpenAL gains, not just SoundInstance.getVolume(). */
public final class SoundCheck {
    private record Probe(SoundMix group, SoundInstance sound) {}
    private final List<Probe> probes=new ArrayList<>();
    private final EnumMap<SoundMix,Integer> levels=new EnumMap<>(SoundMix.class);
    private final List<CompletableFuture<Void>> readings=new ArrayList<>();
    private int phase, ticks, checked, skipped;
    private static final float BASE=.12f;

    private void play(Minecraft mc,SoundMix group,String name,SoundSource source){
        var id=ResourceLocation.parse(name.contains(":")?name:"bellwake:"+name);
        // Keep short, non-ticking samples alive for the duration of the test.
        var sound=new SimpleSoundInstance(id,source,BASE,1,RandomSource.create(19),
            true,0,SoundInstance.Attenuation.NONE,0,0,0,true);
        mc.getSoundManager().play(sound);
        probes.add(new Probe(group,sound));
    }
    private void add(Minecraft mc,SoundMix group,SoundSource source,String names){
        for(var name:names.split(" "))play(mc,group,name,source);
    }
    private void start(Minecraft mc){
        mc.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(.5);
        for(var group:SoundMix.values())levels.put(group,100);
        // This list is independent of the production matcher. Unexpected registrations fail the test.
        for(String suit:List.of("sounder","breaker","lineman")){
            add(mc,SoundMix.BREATH,SoundSource.PLAYERS,suit+".breath");
            add(mc,SoundMix.STEPS,SoundSource.PLAYERS,suit+".step "+suit+".land");
            add(mc,SoundMix.TOOLS,SoundSource.PLAYERS,suit+".tool");
        }
        add(mc,SoundMix.DRILL,SoundSource.PLAYERS,"auger.lock auger.start auger.run auger.chip auger.brake auger.ore auger.stall");
        add(mc,SoundMix.RADAR,SoundSource.PLAYERS,"radar.switch radar.sweep radar.ore radar.life radar.threat");
        add(mc,SoundMix.RADAR,SoundSource.BLOCKS,"radar.return");
        add(mc,SoundMix.BELL,SoundSource.BLOCKS,"bell.switch bell.board bell.engage bell.drive bell.brake bell.impact bell.dock bell.vent bell.bubbles bell.knock bell.haul");
        add(mc,SoundMix.OCEAN,SoundSource.AMBIENT,"ambient.current ambient.hull ambient.chain ambient.vent deep.water deep.call deep.clicks deep.plume deep.rumble deep.knock");
        add(mc,SoundMix.OCEAN,SoundSource.HOSTILE,"deep.hollowray");
        add(mc,SoundMix.DREDGEBACK,SoundSource.HOSTILE,"dredgeback.breath dredgeback.step dredgeback.groan dredgeback.drill");
        add(mc,SoundMix.DREDGEBACK,SoundSource.PLAYERS,"dredgeback.call");
        add(mc,SoundMix.LEAKS,SoundSource.BLOCKS,"station.hull station.glass station.pipes station.pop");
        add(mc,SoundMix.LEAKS,SoundSource.PLAYERS,"pressure.creak pressure.drip pressure.trickle pressure.spray");
        for(int i=1;i<=6;i++)add(mc,SoundMix.LEAKS,SoundSource.PLAYERS,"pressure.glass_"+i);
        add(mc,SoundMix.RESCUE,SoundSource.PLAYERS,"rescue.deploy rescue.rise rescue.surface");
        add(mc,SoundMix.WARNINGS,SoundSource.PLAYERS,"oxygen.low oxygen.empty pressure.limit pressure.ascend rescue.blocked");
        add(mc,SoundMix.WARNINGS,SoundSource.BLOCKS,"station.pressure station.breach bell.warning");
        add(mc,SoundMix.RECORDINGS,SoundSource.RECORDS,"black_box.tug black_box.liner black_box.survey black_box.cable black_box.paddle");
        Set<ResourceLocation> remaining=new HashSet<>();
        for(var id:net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.keySet())
            if(id.getNamespace().equals("bellwake"))remaining.add(id);
        for(var probe:probes)if(!remaining.remove(probe.sound.getLocation()))
            throw new AssertionError("unregistered or duplicate "+probe.sound.getLocation());
        if(!remaining.isEmpty())throw new AssertionError("untested "+remaining);
        // The Dredgeback Call and a normal Create whistle share an asset, but only one is ours.
        play(mc,null,"create:whistle_low",SoundSource.BLOCKS);
        play(mc,null,"minecraft:ambient.underwater.loop",SoundSource.AMBIENT);
    }
    private static Button button(Minecraft mc,String... labels){
        for(var w:mc.screen.children())
            if(w instanceof Button b && Arrays.asList(labels).contains(b.getMessage().getString()))return b;
        throw new AssertionError(Arrays.toString(labels));
    }
    private void change(Minecraft mc,SoundMix group,int value){
        var f=mc.screen.children().stream().filter(w->w instanceof AbstractSliderButton)
            .map(w->(AbstractSliderButton)w).toList().get(group.ordinal());
        double x=f.getX()+4+(f.getWidth()-8)*value/100.,y=f.getY()+12;
        if(!mc.screen.mouseClicked(x,y,0))throw new AssertionError("click "+group);
        mc.screen.mouseReleased(x,y,0);
        if(!f.getMessage().getString().endsWith(" "+value+"%"))throw new AssertionError(f.getMessage());
        levels.put(group,value);
        if(value==0){
            var engine=field(mc.getSoundManager(),"soundEngine");
            var channels=(Map<?,?>)field(engine,"instanceToChannel");
            for(var p:probes){
                if(p.group==null || (group!=SoundMix.MASTER && p.group!=group))continue;
                var oneShot=new SimpleSoundInstance(p.sound.getLocation(),p.sound.getSource(),BASE,1,
                    RandomSource.create(30),false,0,SoundInstance.Attenuation.NONE,0,0,0,true);
                mc.getSoundManager().play(oneShot);
                if(channels.containsKey(oneShot))throw new AssertionError("muted trigger "+oneShot.getLocation());
                skipped++;
            }
            if(group==SoundMix.OCEAN || group==SoundMix.MASTER)startMutedLoop(mc,channels);
            // Changing an unrelated Minecraft category must not stop the muted loops.
            mc.options.getSoundSourceOptionInstance(SoundSource.WEATHER).set((double)group.ordinal()/20+.2);
        }
    }
    // A long-running device can be unmuted during the same operation. Its start must survive.
    private void startMutedLoop(Minecraft mc,Map<?,?> channels){
        try{
            var constructor=Class.forName("bellwake.OceanAudio$Water").getDeclaredConstructor();
            constructor.setAccessible(true);
            var loop=(SoundInstance)constructor.newInstance();
            mc.getSoundManager().play(loop);
            if(!channels.containsKey(loop) || loop.getVolume()!=0)throw new AssertionError("silent ocean start");
            mc.getSoundManager().stop(loop);
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
    }
    private static Object field(Object obj,String key){
        try{
            var f=obj.getClass().getDeclaredField(key);
            f.setAccessible(true);
            return f.get(obj);
        }catch(ReflectiveOperationException ex){throw new AssertionError(ex);}
    }
    private void check(Minecraft mc){
        var engine=field(mc.getSoundManager(),"soundEngine");
        var channels=(Map<?,?>)field(engine,"instanceToChannel");
        for(var probe:probes){
            var sound=probe.sound;
            var handle=(ChannelAccess.ChannelHandle)channels.get(sound);
            if(handle==null || handle.isStopped())throw new AssertionError("dropped "+sound.getLocation());
            float category=sound.getSource()==SoundSource.PLAYERS?.5f:1f;
            // Minecraft 1.21.1 sets its underwater stream to .65 in sounds.json.
            float scale=probe.group==null?(sound.getLocation().getNamespace().equals("minecraft")?.65f:1f)
                :levels.get(probe.group)*levels.get(SoundMix.MASTER)/10000f;
            float expected=BASE*category*scale;
            var read=new CompletableFuture<Void>();
            readings.add(read);
            handle.execute(channel->{
                try{
                    int id=(int)field(channel,"source");
                    float gain=AL10.alGetSourcef(id,AL10.AL_GAIN);
                    int state=AL10.alGetSourcei(id,AL10.AL_SOURCE_STATE);
                    if(state!=AL10.AL_PLAYING && state!=AL10.AL_PAUSED)
                        throw new AssertionError(sound.getLocation()+" inactive source "+state);
                    if(!Float.isFinite(gain) || Math.abs(expected-gain)>.00001f)
                        throw new AssertionError(sound.getLocation()+" expected "+expected+" got "+gain);
                    read.complete(null);
                }catch(Throwable ex){read.completeExceptionally(ex);}
            });
            checked++;
        }
    }

    /** Call once per ClientTickEvent.Post in a fresh English client world with default volumes. */
    public boolean tick(Minecraft mc){
        if(++ticks>600)throw new AssertionError("audio test timeout at "+phase);
        if(phase==0){start(mc);phase++;return false;}
        if(ticks<30 || ticks%4!=0 || readings.stream().anyMatch(f->!f.isDone()))return false;
        readings.forEach(CompletableFuture::join);
        readings.clear();
        if(phase==1){
            mc.pauseGame(false);
            button(mc,"Bellwake Sounds","BW").onPress();
        }
        var groups=SoundMix.values();
        int last=groups.length*3;
        if(phase==last+4){
            button(mc,"Done").onPress();
            if(!(mc.screen instanceof PauseScreen))throw new AssertionError("return");
            for(var p:probes)mc.getSoundManager().stop(p.sound);
            mc.options.getSoundSourceOptionInstance(SoundSource.PLAYERS).set(1.);
            mc.options.getSoundSourceOptionInstance(SoundSource.WEATHER).set(1.);
            mc.setScreen(null);
            System.out.println("AUDIO PASS "+checked+" OpenAL gains and playback states for "+
                (probes.size()-2)+" events plus Minecraft and Create controls, "+skipped+" muted starts");
            return true;
        }
        // Check the previous action after the sound engine has ticked, including during pause.
        check(mc);
        if(phase<=last){
            int i=(phase-1)/3;
            var group=groups[(i+1)%groups.length]; // Master last, after each individual change.
            int value=switch((phase-1)%3){case 0->25;case 1->0;default->35+3*i;};
            change(mc,group,value);
        }else if(phase==last+1){
            change(mc,SoundMix.BREATH,0);
            change(mc,SoundMix.DRILL,0);
            change(mc,SoundMix.RECORDINGS,0);
        }else if(phase==last+2){
            button(mc,"Reset levels").onPress();
            levels.replaceAll((k,v)->100);
        }
        phase++;
        return false;
    }
}
