package bellwake;

import java.lang.ref.WeakReference;
import java.util.IdentityHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/** Nearby atlas coordinates for surfaces that have lost their color in the lightmap.
 *  Read only existing client sections. No light sources or terrain updates. */
final class LampMaterials {
    private static final int SIZE=32;
    private DynamicTexture map;
    private BlockPos start;
    private long stamp;
    private WeakReference<ClientLevel> owner=new WeakReference<>(null);
    private final IdentityHashMap<BlockState,Long> tiles=new IdentityHashMap<>();

    Vector4f prepare(ClientLevel level, Vec3 eye, float strength){
        if(map==null)map=new DynamicTexture(SIZE*SIZE,SIZE*2,true);
        long now=level.getGameTime();
        BlockPos center=BlockPos.containing(eye);
        if(start==null || owner.get()!=level || now-stamp>=4 || now<stamp ||
                center.distManhattan(start.offset(16,16,16))>2){
            start=center.offset(-16,-16,-16);
            stamp=now;
            owner=new WeakReference<>(level);
            fill(level);
            map.upload();
        }
        return new Vector4f((float)(eye.x-start.getX()),(float)(eye.y-start.getY()),
            (float)(eye.z-start.getZ()),strength);
    }

    private static long tile(BlockState state){
        // Width zero distinguishes a chest (rendered by a block entity) from atlas tiles.
        if(state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST))return 1L;
        var sprite=Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
        if(!TextureAtlas.LOCATION_BLOCKS.equals(sprite.atlasLocation()))return 0L;
        return sprite.getX() | ((long)sprite.getY()<<16) |
            ((long)sprite.contents().width()<<32) | ((long)sprite.contents().height()<<48);
    }

    private void fill(ClientLevel level){
        var pixels=map.getPixels();
        var cursor=new BlockPos.MutableBlockPos();
        tiles.clear();
        int sx=start.getX(),sy=start.getY(),sz=start.getZ();
        for(int cz=sz>>4;cz<=(sz+SIZE-1)>>4;cz++)for(int cx=sx>>4;cx<=(sx+SIZE-1)>>4;cx++){
            var chunk=level.getChunkSource().getChunk(cx,cz,ChunkStatus.FULL,false);
            int z0=Math.max(cz*16,sz),z1=Math.min(cz*16+16,sz+SIZE);
            int x0=Math.max(cx*16,sx),x1=Math.min(cx*16+16,sx+SIZE);
            for(int y=sy;y<sy+SIZE;y++){
                var section=chunk==null || level.isOutsideBuildHeight(y)?null:chunk.getSection(level.getSectionIndex(y));
                for(int z=z0;z<z1;z++)for(int x=x0;x<x1;x++){
                    long id=0;
                    if(section!=null){
                        var s=section.getBlockState(x&15,y&15,z&15);
                        if(s.isSolidRender(level,cursor.set(x,y,z)) || s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST))
                            id=tiles.computeIfAbsent(s,LampMaterials::tile);
                    }
                    int column=x-sx+SIZE*(z-sz);
                    pixels.setPixelRGBA(column,y-sy,(int)id);
                    pixels.setPixelRGBA(column,y-sy+SIZE,(int)(id>>>32));
                }
            }
        }
    }

    int texture(){return map.getId();}
    void release(){
        if(map!=null)map.close();
        map=null;start=null;owner.clear();tiles.clear();
    }
}
