package bellwake;

import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/** Local +X points out over the drop. Height is the first free block above solid terrain. */
final class StationSite {
    private final GenerationContext ctx;
    private final Seabed.Sampler sampler;
    private final HashMap<BlockPos,Integer> heights=new HashMap<>();

    StationSite(GenerationContext ctx) throws ReflectiveOperationException {
        this.ctx=ctx;
        sampler=Seabed.sampler(ctx);
    }
    boolean hadal(){return sampler!=null;}

    int height(BlockPos p) throws ReflectiveOperationException {
        Integer h=heights.get(p);
        if(h==null){
            h=Seabed.height(ctx,sampler,p.getX(),p.getZ());
            heights.put(p,h);
        }
        return h;
    }

    int height(BlockPos root,Rotation r,int x,int z) throws ReflectiveOperationException {
        return height(root.offset(new BlockPos(x,0,z).rotate(r)));
    }

    // A deep sounding out at the bow alone also accepts long, shallow beaches.
    // Cross the break directly between the rock shoes and the overhanging floor.
    boolean atEdge(BlockPos root,Rotation r,int shoe) throws ReflectiveOperationException {
        for(int z:new int[]{0,-4,4}){
            int back=height(root,r,shoe,z);
            int front=height(root,r,shoe+6,z);
            if(back-front<(z==0?5:4))return false;
        }
        return true;
    }
}
