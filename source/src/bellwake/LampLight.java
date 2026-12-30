package bellwake;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.lighting.LightEventListener;

/** Transient emitters owned by one block-light engine. Only the viewed level receives lamps. */
public final class LampLight {
    public interface Access {
        LampLight bellwake$lamps();
    }

    public static final int LEVEL=14;
    private Set<BlockPos> sources=Set.of();
    private boolean refreshing;

    public boolean emits(long packed){
        if(refreshing || sources.isEmpty())return false;
        for(BlockPos source:sources)if(source.asLong()==packed)return true;
        return false;
    }

    public void move(LightEventListener engine,Set<BlockPos> next){
        if(sources.equals(next))return;
        var old=sources;
        sources=Set.copyOf(next);
        for(var p:old)if(!sources.contains(p))engine.checkBlock(p);
        for(var p:sources)if(!old.contains(p))engine.checkBlock(p);
    }

    // Incoming server light sections contain no helmet light. Let vanilla retract
    // the old contribution across section boundaries before swapping those arrays.
    public void replacing(LightEventListener engine,long section){
        if(refreshing || sources.isEmpty())return;
        for(var p:sources){
            if(Math.abs((p.getX()>>4)-SectionPos.x(section))>1 ||
               Math.abs((p.getY()>>4)-SectionPos.y(section))>1 ||
               Math.abs((p.getZ()>>4)-SectionPos.z(section))>1)continue;
            refreshing=true;
            sources.forEach(engine::checkBlock);
            return;
        }
    }
    public void restored(LightEventListener engine){
        if(!refreshing)return;
        refreshing=false;
        // Finish this block-light pass before rendering so a section update cannot
        // cause a dark frame. The cleared flag bounds this to one extra pass.
        if(sources.isEmpty())return;
        sources.forEach(engine::checkBlock);
        engine.runLightUpdates();
    }
}
