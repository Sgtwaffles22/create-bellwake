package bellwake;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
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
    private final IdentityHashMap<BlockState,Integer> tiles=new IdentityHashMap<>();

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

    private final RandomSource random=RandomSource.create(0);
    private static final Direction[] FACES=Direction.values();

    // Keep six UV mappings per state rather than an atlas rectangle per voxel.
    // The low 16 bits of each cell are its palette index. Zero has no material.
    private int register(BlockState state){
        int slot=tiles.size()+1;
        if(slot>=SIZE*SIZE)return 0;
        if(state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)){
            if(state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE)return 0;
            var sprite=(state.is(Blocks.CHEST)?Sheets.CHEST_LOCATION:Sheets.CHEST_TRAP_LOCATION).sprite();
            put(slot,0,sprite,128+state.getValue(ChestBlock.FACING).get2DDataValue());
            return slot;
        }
        var model=Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getBlockModel(state);
        var fallback=model.getParticleIcon();
        for(Direction face:FACES){
            random.setSeed(42);
            var quads=model.getQuads(state,face,random);
            var quad=quads.size()==1?quads.getFirst():null;
            var sprite=quad==null?fallback:quad.getSprite();
            int flags=quad==null?(face.getAxis()==Direction.Axis.Y?0:4):orientation(quad,face);
            put(slot,face.ordinal(),sprite,flags);
        }
        return slot;
    }

    // Derive swaps and flips from the face's own baked vertices, including rotated blocks.
    static int orientation(BakedQuad quad, Direction face){
        int[] data=quad.getVertices();
        int stride=data.length/4;
        int axisS=face.getAxis()==Direction.Axis.X?2:0;
        int axisT=face.getAxis()==Direction.Axis.Y?2:1;
        float us=0,ut=0,vs=0,vt=0;
        for(int i=0;i<4;i++){
            int a=i*stride,b=((i+1)%4)*stride;
            float ds=diff(data,a,b,axisS),dt=diff(data,a,b,axisT);
            float du=diff(data,a,b,4),dv=diff(data,a,b,5);
            us+=du*ds;ut+=du*dt;vs+=dv*ds;vt+=dv*dt;
        }
        boolean swap=Math.abs(ut)>Math.abs(us);
        return (swap?1:0) | ((swap?ut:us)<0?2:0) | ((swap?vs:vt)<0?4:0);
    }
    private static float diff(int[] data,int a,int b,int i){
        return Float.intBitsToFloat(data[b+i])-Float.intBitsToFloat(data[a+i]);
    }
    private void put(int slot,int face,TextureAtlasSprite sprite,int flags){
        var image=map.getPixels();
        int row=SIZE+3*face;
        boolean known=flags>=128 || TextureAtlas.LOCATION_BLOCKS.equals(sprite.atlasLocation());
        image.setPixelRGBA(slot,row,sprite.getX() | sprite.getY()<<16);
        image.setPixelRGBA(slot,row+1,known?sprite.contents().width() | sprite.contents().height()<<16:0);
        image.setPixelRGBA(slot,row+2,flags);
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
                    int id=0;
                    if(section!=null){
                        var s=section.getBlockState(x&15,y&15,z&15);
                        if(s.isSolidRender(level,cursor.set(x,y,z)) || s.is(Blocks.CHEST) || s.is(Blocks.TRAPPED_CHEST)){
                            Integer slot=tiles.get(s);
                            if(slot==null){ slot=register(s); tiles.put(s,slot); }
                            id=slot;
                        }
                    }
                    int column=x-sx+SIZE*(z-sz);
                    pixels.setPixelRGBA(column,y-sy,id);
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
