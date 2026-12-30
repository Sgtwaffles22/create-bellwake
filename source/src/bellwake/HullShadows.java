package bellwake;

import java.util.Arrays;
import java.lang.ref.WeakReference;
import org.joml.Vector4f;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Cache opaque cells only for lights viewed away from the lamp. Never request missing chunks. */
final class HullShadows {
    static final int SIZE=40, SLOTS=4;
    private final BlockPos[] corner=new BlockPos[SLOTS];
    private final long[] stamp=new long[SLOTS];
    private DynamicTexture atlas;
    private boolean dirty;
    private WeakReference<ClientLevel> owner=new WeakReference<>(null);
    Vector4f prepare(int slot,ClientLevel level,Vec3 eye){
        if(level!=owner.get()){owner=new WeakReference<>(level);Arrays.fill(corner,null);}
        if(atlas==null)atlas=new DynamicTexture(SIZE*SIZE,SIZE*SLOTS,true);
        long tick=level.getGameTime();
        BlockPos origin=BlockPos.containing(eye).offset(-SIZE/2,-SIZE/2,-SIZE/2);
        if(!origin.equals(corner[slot]) || tick-stamp[slot]>=4 || tick<stamp[slot]){
            fill(slot,level,origin);
            stamp[slot]=tick;
            corner[slot]=origin;
            dirty=true;
        }
        return new Vector4f((float)(eye.x-origin.getX()),(float)(eye.y-origin.getY()),
            (float)(eye.z-origin.getZ()),slot*SIZE);
    }
    private void fill(int slot,ClientLevel level,BlockPos start){
        var pixel=atlas.getPixels();
        var cursor=new BlockPos.MutableBlockPos();
        int sx=start.getX(),sy=start.getY(),sz=start.getZ();
        for(int cz=sz>>4;cz<=(sz+SIZE-1)>>4;cz++)for(int cx=sx>>4;cx<=(sx+SIZE-1)>>4;cx++){
            var chunk=level.getChunkSource().getChunk(cx,cz,ChunkStatus.FULL,false);
            int z0=Math.max(cz*16,sz),z1=Math.min(cz*16+16,sz+SIZE);
            int x0=Math.max(cx*16,sx),x1=Math.min(cx*16+16,sx+SIZE);
            for(int y=sy;y<sy+SIZE;y++){
                var section=chunk==null || level.isOutsideBuildHeight(y)?null:chunk.getSection(level.getSectionIndex(y));
                for(int z=z0;z<z1;z++)for(int x=x0;x<x1;x++){
                    boolean solid=section!=null && section.getBlockState(x&15,y&15,z&15).isSolidRender(level,cursor.set(x,y,z));
                    pixel.setPixelRGBA(x-sx+SIZE*(z-sz),slot*SIZE+y-sy,solid?0xffffffff:0xff000000);
                }
            }
        }
    }
    int texture(int fallback){
        if(atlas==null)return fallback;
        if(dirty){atlas.upload();dirty=false;}
        return atlas.getId();
    }
    void release(){
        if(atlas!=null)atlas.close();
        atlas=null;owner.clear();dirty=false;
    }
}
