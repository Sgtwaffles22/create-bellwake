package bellwake;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.*;
import net.minecraft.client.sounds.JOrbisAudioStream;
import bellwake.Diving.Suit;
import bellwake.Regulator.Warning;
class AudioTest {
    static void test(boolean b,String reason){if(!b)throw new AssertionError(reason);}
    static JsonObject load(String name)throws Exception{
        try(var stream=asset(name)){return JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();}
    }
    static InputStream asset(String path){
        return Objects.requireNonNull(AudioTest.class.getResourceAsStream("/assets/bellwake/"+path),path);
    }
    static double stepInterval(Suit suit,double speed,int minimum){
        var feet=new DiveAudio.Stride();
        int first=-1,last=-1,count=0;
        for(int tick=0;tick<=500;tick++){
            if(!feet.step(suit,tick*speed,0))continue;
            if(first<0)first=tick;
            else test(tick-last>=minimum,"early footfall "+suit);
            last=tick;
            count++;
        }
        test(count>=20,"missing footfalls "+suit);
        return (double)(last-first)/(count-1);
    }
    public static void main(String[] args)throws Exception{
        JsonObject events=load("sounds.json"), lang=load("lang/en_us.json");
        Set<Integer> seen=new HashSet<>();
        test(events.size()==14,"sound count");
        for(var entry:events.entrySet()){
            String key=entry.getKey();
            var event=entry.getValue().getAsJsonObject();
            test(lang.has(event.get("subtitle").getAsString()),"caption "+key);
            var sounds=event.getAsJsonArray("sounds");
            test(sounds.size()==(key.endsWith("step")?3:key.endsWith("breath")?2:1),"variants");
            for(var sound:sounds){
                String name=sound.getAsString().replace("bellwake:","sounds/")+".ogg";
                try(var stream=new JOrbisAudioStream(asset(name))){
                    var fmt=stream.getFormat();
                    test(fmt.getChannels()==1 && fmt.getSampleRate()==44100,"format "+name);
                    var samples=stream.readAll().order(ByteOrder.nativeOrder()).asShortBuffer();
                    int n=samples.remaining(),peak=0;
                    double sum=0;
                    test(seen.add(samples.hashCode()),"duplicate "+name);
                    while(samples.hasRemaining()){
                        int v=Math.abs((int)samples.get());
                        peak=Math.max(peak,v);sum+=(double)v*v;
                    }
                    double seconds=n/44100.;
                    test(peak<32767 && Math.sqrt(sum/n)>950 && seconds>.35,"audio levels "+name+" "+peak);
                    if(key.endsWith(".tool")){
                        Suit suit=Suit.of(key.split("[.]")[0]);
                        test(Math.abs(seconds-Mechanism.duration(suit)/20.)<.04,"tool sync "+name);
                    }
                }
            }
        }
        test(seen.size()==23,"file count");
        System.out.println("PASS Minecraft JOrbis decoded 23 distinct mono effects, checked levels, tool lengths and 14 captions");
        var r=new Regulator();
        var normal=new Oxygen(201,2000,true,false);
        test(r.tick(Suit.SOUNDER,normal).warning()==Warning.NONE,"normal");
        for(int[] stage:new int[][]{{200,120},{100,50},{0,30}}){
            var warning=stage[0]==0?Warning.EMPTY:stage[0]==100?Warning.CRITICAL:Warning.LOW;
            for(int i=0;i<=stage[1]*2;i++){
                var c=r.tick(Suit.SOUNDER,new Oxygen(stage[0],2000,true,false));
                test(c.warning()==warning && c.ring()==(i%stage[1]==0),"cadence "+warning+" "+i);
                if(stage[0]==0)test(!c.inhale() && (i!=0 || c.stopBreath()),"empty tank");
            }
        }
        var restored=r.tick(Suit.SOUNDER,normal);
        test(restored.stopAlarm() && !restored.ring() && restored.inhale(),"refill");
        test(r.tick(Suit.SOUNDER,new Oxygen(0,0,true,false)).ring(),"no backtank");
        test(!r.tick(Suit.SOUNDER,new Oxygen(0,0,true,true)).ring(),"creative");
        System.out.println("PASS 10% and 5% transitions, empty and disconnected tanks, alarm intervals, refill and Creative");
        for(Suit s:Suit.values()){
            var landing=new DiveAudio.Landing();
            test(landing.update(s,1,10,0,true)==0,"equip");
            for(int t=0;t<20;t++)test(landing.update(s,1,10-t*.04,0,false)==0,"sinking");
            float gentle=landing.update(s,1,9.2,0,true);
            test(gentle>.65f,"contact");
            for(int t=0;t<20;t++)test(landing.update(s,1,9.2,0,true)==0,"resting");
            landing.update(s,1,9.1,0,false);
            test(landing.update(s,1,9.08,0,true)==0,"bobbing");
            landing.update(s,1,8.8,0,false);
            landing.update(s,1,8.5,0,false);
            test(landing.update(s,1,8.25,0,true)>gentle,"descent volume");
            landing.update(s,1,8,0,false);
            test(landing.update(s,1,-1100,0,true)==0,"landing teleport");
            System.out.println("PASS "+s+" underwater landing once per descent, volume scales with speed, no impacts on equip, bobbing or teleport");
            var cadence=new Regulator();
            int duration=new int[]{82,100,90}[s.ordinal()];
            for(int i=0;i<=duration*2;i++)test(cadence.tick(s,normal).inhale()==(i%duration==0),"breath "+s);
            var feet=new DiveAudio.Stride();
            for(int i=0;i<60;i++)test(!feet.step(s,0,0),"stationary");
            test(!feet.step(s,20,20),"teleport");
            test(feet.step(s,21.1,20),"walking");
            test(!feet.step(s,22,20),"rapid repeat");
            double stride=switch(s){case SOUNDER->1.02;case BREAKER->.89;case LINEMAN->.96;};
            int minimum=s==Suit.BREAKER?10:8;
            double walking=stepInterval(s,.06,minimum);
            test(Math.abs(walking-stride/.06)<.04,"walking cadence "+s);
            test(stepInterval(s,.25,minimum)==minimum,"fast cadence "+s);
            System.out.printf(Locale.ROOT,"PASS %s footsteps average %.2f ticks at 0.06 blocks/tick, minimum %d ticks%n",
                s,walking,minimum);
        }
        System.out.println("PASS breathing intervals, no stationary steps or teleport impacts and capped step rate");
    }
}
