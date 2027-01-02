package bellwake;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Personal levels multiply, and never replace, the vanilla category settings. */
public enum SoundMix {
    MASTER, BREATH, STEPS, TOOLS, DRILL, RADAR, BELL, OCEAN, DREDGEBACK, LEAKS, RESCUE, WARNINGS, RECORDINGS;

    static final ModConfigSpec SPEC;
    // Coalesce slider drags and config file notifications until the next sound tick.
    private static final AtomicInteger changes=new AtomicInteger();
    private ModConfigSpec.IntValue percent;
    static {
        var builder=new ModConfigSpec.Builder().push("volume");
        for(var group:values())group.percent=builder.defineInRange(group.key(),100,0,100);
        SPEC=builder.pop().build();
    }
    String key(){return name().toLowerCase(Locale.ROOT);}
    int level(){return SPEC.isLoaded()?percent.getAsInt():100;}
    void set(int level){
        int next=Math.clamp(level,0,100);
        if(next==level())return;
        percent.set(next);
        changes.getAndUpdate(bits->bits|bit());
    }
    private int bit(){return 1<<ordinal();}
    static void reloaded(ModConfigEvent.Reloading event){
        if(event.getConfig().getSpec()==SPEC)changes.set(MASTER.bit());
    }
    public static int takeChanges(){
        return changes.get()==0?0:changes.getAndSet(0);
    }
    public static boolean affected(ResourceLocation id,int bits){
        if(!id.getNamespace().equals("bellwake"))return false;
        if((bits&MASTER.bit())!=0)return true;
        var channel=group(id.getPath());
        return channel!=null && (bits&channel.bit())!=0;
    }

    static SoundMix group(String id){
        return switch(id){
            case "sounder.breath","breaker.breath","lineman.breath" -> BREATH;
            case "sounder.tool","breaker.tool","lineman.tool" -> TOOLS;
            case "sounder.land","breaker.land","lineman.land","sounder.step","breaker.step","lineman.step" -> STEPS;
            case "oxygen.low","oxygen.empty","pressure.limit","pressure.ascend","bell.warning","rescue.blocked",
                "station.pressure","station.breach" -> WARNINGS;
            default -> {
                if(id.startsWith("auger."))yield DRILL;
                if(id.startsWith("radar."))yield RADAR;
                if(id.startsWith("bell."))yield BELL;
                if(id.startsWith("deep.") || id.startsWith("ambient."))yield OCEAN;
                if(id.startsWith("dredgeback."))yield DREDGEBACK;
                if(id.startsWith("pressure.") || id.startsWith("station."))yield LEAKS;
                if(id.startsWith("rescue."))yield RESCUE;
                if(id.startsWith("black_box."))yield RECORDINGS;
                yield null;
            }
        };
    }
    public static float gain(ResourceLocation id){
        if(!id.getNamespace().equals("bellwake"))return 1;
        var channel=group(id.getPath());
        return MASTER.level()*(channel==null?100:channel.level())/10000f;
    }
}
