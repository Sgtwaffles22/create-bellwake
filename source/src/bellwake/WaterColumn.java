package bellwake;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** Find the surface of the water at the diver's eyes, including paths through flooded decks. */
final class WaterColumn {
    private WaterColumn() {}
    // The tallest wreck is 25 blocks high. Search down from the roof to include lower breaches.
    private static final int DROP=32, MAX_RUNS=2048, MAX_STEPS=65536;
    private record Sample(long eye,int tick,double surface) {}
    // Only used on the client thread. Audio and the HUD can request the same surface many times per tick.
    private static final Map<Player,Sample> CLIENT=new WeakHashMap<>();

    static int depth(Player p){
        var level=p.level();
        double eyeY=p.getEyeY();
        int x=Mth.floor(p.getX()),y=Mth.floor(eyeY),z=Mth.floor(p.getZ());
        if(level.isOutsideBuildHeight(y))return 0;
        long eye=BlockPos.asLong(x,y,z);
        Sample sample=level.isClientSide?CLIENT.get(p):null;
        if(sample==null || sample.eye!=eye || sample.tick!=p.tickCount){
            var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);
            if(chunk==null || !water(chunk,x,y,z))return 0;
            int top=rise(chunk,x,y,z);
            double surface=height(chunk,x,top,z);
            if(!exposed(chunk,x,top,z))
                surface=connected(chunk,x,z,top,surface);
            sample=new Sample(eye,p.tickCount,surface);
            if(level.isClientSide)CLIENT.put(p,sample);
        }
        return Math.max(0,Mth.floor(sample.surface-eyeY));
    }

    private static boolean water(LevelChunk chunk,int x,int y,int z){
        return chunk.getSection(chunk.getSectionIndex(y)).getFluidState(x&15,y&15,z&15).is(FluidTags.WATER);
    }

    private static double height(LevelChunk chunk,int x,int top,int z){
        var fluid=chunk.getSection(chunk.getSectionIndex(top)).getFluidState(x&15,top&15,z&15);
        return (double)top+fluid.getOwnHeight();
    }

    private static boolean exposed(LevelChunk chunk,int x,int top,int z){
        // A heightmap can confirm open sky but cannot tell us which water the diver is in.
        return top>=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15);
    }

    private static int rise(LevelChunk chunk,int x,int y,int z){
        // Skip entire water-filled sections on deep dives. No height cap on the actual column.
        for(int i=y+1;i<chunk.getMaxBuildHeight();i++){
            var section=chunk.getSection(chunk.getSectionIndex(i));
            if(section.hasOnlyAir())return i-1;
            if((i&15)==0 && !section.maybeHas(s->!s.getFluidState().is(FluidTags.WATER))){
                i+=15;
                continue;
            }
            if(!section.getFluidState(x&15,i&15,z&15).is(FluidTags.WATER))return i-1;
        }
        return chunk.getMaxBuildHeight()-1;
    }

    // A run is an unbroken vertical interval. Multiple decks can occupy the same x,z.
    private record Run(int x,int z,int low,int high,Run previous) {}
    private static int bottom(LevelChunk chunk,int x,int y,int z,int floor){
        while(y>floor && water(chunk,x,y-1,z))y--;
        return y;
    }

    private static double connected(LevelChunk start,int x,int z,int top,double highest){
        var queue=new ArrayDeque<Run>();
        var seen=new Long2ObjectOpenHashMap<Run>();
        var level=start.getLevel();
        int floor=Math.max(level.getMinBuildHeight(),top-DROP);
        var first=new Run(x,z,bottom(start,x,top,z,floor),top,null);
        queue.add(first);
        seen.put(ChunkPos.asLong(x,z),first);
        int runs=1,steps=0;
        // Traverse only overlapping, face-adjacent water. A sealed roof never joins two pools.
        // Bound the sideways work in vast roofed aquifers, and never load a neighboring chunk.
        while(!queue.isEmpty()){
            Run from=queue.removeFirst();
            for(var side:Direction.Plane.HORIZONTAL){
                int nx=from.x+side.getStepX(),nz=from.z+side.getStepZ();
                var chunk=level.getChunkSource().getChunkNow(nx>>4,nz>>4);
                if(chunk==null)continue;
                long key=ChunkPos.asLong(nx,nz);
                Run prior=seen.get(key);
                for(int h=from.high;h>=from.low;h--){
                    if(++steps>MAX_STEPS)return highest;
                    Run known=prior;
                    while(known!=null && (h<known.low || h>known.high))known=known.previous;
                    if(known!=null){h=known.low;continue;}
                    if(!water(chunk,nx,h,nz))continue;
                    int upper=rise(chunk,nx,h,nz);
                    highest=Math.max(highest,height(chunk,nx,upper,nz));
                    if(exposed(chunk,nx,upper,nz) || ++runs>=MAX_RUNS)return highest;
                    int low=bottom(chunk,nx,h,nz,floor);
                    prior=new Run(nx,nz,low,upper,prior);
                    seen.put(key,prior);
                    queue.addLast(prior);
                    h=low;
                }
            }
        }
        return highest;
    }
}
