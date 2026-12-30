package bellwake;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/** One home hull per guard. The perimeter follows the ship's rotated footprint. */
final class WreckPatrol extends Goal {
    private static final int SPAWN_RADIUS=16, CHASE_RADIUS=24, CLEARANCE=5;
    private static final String HOME="BellwakeHull";
    private final Dredgeback mob;
    private final List<BlockPos> route=new ArrayList<>();
    private BoundingBox hull;
    private int index,step,retryAt;

    WreckPatrol(Dredgeback mob){
        this.mob=mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private static int gap(int n,int low,int high){
        return Math.max(0,Math.max(low-n,n-high));
    }
    private static double distanceSq(BoundingBox b,BlockPos p){
        double dx=gap(p.getX(),b.minX(),b.maxX()),dz=gap(p.getZ(),b.minZ(),b.maxZ());
        return dx*dx+dz*dz;
    }

    static BoundingBox nearby(ServerLevel level,BlockPos p){
        // Nine loaded chunks at most, plus their loaded hull owners. A liner's bow
        // can be more than fifty blocks from the chunk where the ship started.
        var starts=new HashSet<StructureStart>();
        for(int x=(p.getX()-SPAWN_RADIUS)>>4;x<=((p.getX()+SPAWN_RADIUS)>>4);x++)
            for(int z=(p.getZ()-SPAWN_RADIUS)>>4;z<=((p.getZ()+SPAWN_RADIUS)>>4);z++){
                var chunk=level.getChunkSource().getChunkNow(x,z);
                if(chunk!=null)Tools.collectStarts(level,chunk,starts);
            }
        BoundingBox best=null;
        double nearest=SPAWN_RADIUS*SPAWN_RADIUS;
        var registry=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for(var start:starts){
            if(!start.isValid() || !(start.getStructure() instanceof MetalWreck)
                    || !registry.wrapAsHolder(start.getStructure()).is(Tools.WRECKS))continue;
            var box=start.getBoundingBox();
            double d=distanceSq(box,p);
            // Stay beside the keel, excluding decks, hold interiors and caves far below.
            if(d>0 && d<=nearest && Math.abs(p.getY()-box.minY())<=8){
                best=box;
                nearest=d;
            }
        }
        return best;
    }

    boolean assigned(){return hull!=null;}
    boolean inRange(BlockPos p){
        if(hull==null)return true;
        double dy=p.getY()-hull.minY();
        return distanceSq(hull,p)+dy*dy<=CHASE_RADIUS*CHASE_RADIUS;
    }
    void assign(BoundingBox box){
        hull=box;
        route.clear();
        if(box==null)return;
        int x=box.minX()-CLEARANCE,z=box.minZ()-CLEARANCE;
        int X=box.maxX()+CLEARANCE,Z=box.maxZ()+CLEARANCE;
        side(x,z,X,z);
        side(X,z,X,Z);
        side(X,Z,x,Z);
        side(x,Z,x,z);
        step=mob.getRandom().nextBoolean()?1:-1;
    }
    private void side(int x,int z,int endX,int endZ){
        int count=(Math.abs(endX-x)+Math.abs(endZ-z)+6)/7;
        for(int i=0;i<count;i++)
            route.add(new BlockPos(x+(endX-x)*i/count,hull.minY(),z+(endZ-z)*i/count));
    }

    void save(CompoundTag tag){
        if(hull==null)return;
        tag.putString(HOME+"Dimension",mob.level().dimension().location().toString());
        tag.putIntArray(HOME,new int[]{hull.minX(),hull.minY(),hull.minZ(),hull.maxX(),hull.maxY(),hull.maxZ()});
        tag.putBoolean(HOME+"Reverse",step<0);
    }
    void load(CompoundTag tag){
        int[] v=tag.getIntArray(HOME);
        if(v.length!=6 || !mob.level().dimension().location().toString().equals(tag.getString(HOME+"Dimension")))return;
        if(v[3]<v[0] || v[5]<v[2] || (long)v[3]-v[0]>120 || (long)v[5]-v[2]>120)return;
        assign(new BoundingBox(v[0],v[1],v[2],v[3],v[4],v[5]));
        step=tag.getBoolean(HOME+"Reverse")?-1:1;
    }

    @Override public boolean canUse(){return hull!=null && mob.getTarget()==null;}
    @Override public void start(){
        rejoin();
        retryAt=0;
    }
    private void rejoin(){
        // Rejoin at the closest segment after combat or a reload.
        index=0;
        BlockPos here=mob.blockPosition();
        for(int i=1;i<route.size();i++)
            if(route.get(i).distSqr(here)<route.get(index).distSqr(here))index=i;
    }
    @Override public void stop(){mob.getNavigation().stop();}

    private boolean reached(BlockPos p){
        return Math.hypot(mob.getX()-p.getX()-.5,mob.getZ()-p.getZ()-.5)<2.1;
    }
    private boolean walkTo(BlockPos p){
        var level=mob.level();
        if(!level.hasChunkAt(p))return false;
        int y=level.getHeight(Heightmap.Types.OCEAN_FLOOR,p.getX(),p.getZ());
        if(Math.abs(y-hull.minY())>8)return false;
        var bed=new BlockPos(p.getX(),y,p.getZ());
        if(!Dredgeback.floor(level,bed) || !Dredgeback.submerged(level,bed))return false;
        Vec3 point=Vec3.atBottomCenterOf(bed);
        if(!level.noBlockCollision(mob,mob.getBoundingBox().move(point.subtract(mob.position()))))return false;
        var nav=mob.getNavigation();
        var path=nav.createPath(bed,1);
        return path!=null && path.canReach() && nav.moveTo(path,.72);
    }
    @Override public void tick(){
        var nav=mob.getNavigation();
        if(mob.tickCount<retryAt || !nav.isDone())return;
        if(reached(route.get(index)))index=Math.floorMod(index+step,route.size());
        // Skip one obstructed station. Reverse at cliffs or unloaded terrain.
        for(int attempt=0;attempt<2;attempt++){
            if(walkTo(route.get(index))){
                retryAt=mob.tickCount+10;
                return;
            }
            index=Math.floorMod(index+step,route.size());
        }
        step=-step;
        rejoin();
        retryAt=mob.tickCount+40;
    }
}
