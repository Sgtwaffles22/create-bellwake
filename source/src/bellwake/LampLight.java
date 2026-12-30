package bellwake;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.lighting.LightEventListener;

/** Transient emitters owned by one block-light engine. Only the viewed level receives lamps. */
public final class LampLight {
    public interface Access {
        LampLight bellwake$lamps();
    }

    public static final int LEVEL=14;
    private Long2IntMap sources=Long2IntMaps.EMPTY_MAP;
    private boolean refreshing;

    public int emission(long packed){
        return refreshing?0:sources.get(packed);
    }

    public void move(LightEventListener engine,Long2IntMap next){
        if(sources.equals(next))return;
        var old=sources;
        sources=next.isEmpty()?Long2IntMaps.EMPTY_MAP:new Long2IntOpenHashMap(next);
        for(long p:old.keySet())if(!sources.containsKey(p))engine.checkBlock(BlockPos.of(p));
        for(long p:sources.keySet())if(old.get(p)!=sources.get(p))engine.checkBlock(BlockPos.of(p));
    }

    private void recheck(LightEventListener engine){
        for(long p:sources.keySet())engine.checkBlock(BlockPos.of(p));
    }

    // Incoming server light sections contain no helmet light. Let vanilla retract
    // the old contribution across section boundaries before swapping those arrays.
    public void replacing(LightEventListener engine,long section){
        if(refreshing || sources.isEmpty())return;
        for(long p:sources.keySet()){
            if(Math.abs((BlockPos.getX(p)>>4)-SectionPos.x(section))>1 ||
               Math.abs((BlockPos.getY(p)>>4)-SectionPos.y(section))>1 ||
               Math.abs((BlockPos.getZ(p)>>4)-SectionPos.z(section))>1)continue;
            refreshing=true;
            recheck(engine);
            return;
        }
    }
    public void restored(LightEventListener engine){
        if(!refreshing)return;
        refreshing=false;
        // Finish this block-light pass before rendering so a section update cannot
        // cause a dark frame. The cleared flag bounds this to one extra pass.
        if(sources.isEmpty())return;
        recheck(engine);
        engine.runLightUpdates();
    }
}
