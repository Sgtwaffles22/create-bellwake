package bellwake;

import java.io.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;

/** Panel-derived solid, in local coordinates about the middle of the skids. */
public final class BellShape extends ArrayVoxelShape {
    private static final int SIDE=96, HEIGHT=94;
    private static final byte[][] RUNS=readRuns();
    private static final BellShape[] BY_MASK=new BellShape[128];
    private static byte[][] readRuns(){
        var layers=new byte[8][];
        try(var in=data("bell_collision")){
            for(int i=0;i<layers.length;i++){
                layers[i]=new byte[4*in.readInt()];
                in.readFully(layers[i]);
            }
            return layers;
        }catch(IOException e){throw new UncheckedIOException(e);}
    }
    static DataInputStream data(String file){
        return new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
            BellShape.class.getResourceAsStream("/assets/bellwake/models/"+file+".bin"),file)));
    }
    private static double[] axis(int size,double offset){
        double[] coords=new double[size+1];
        for(int i=0;i<=size;i++)coords[i]=i/32.0-offset;
        return coords;
    }
    private BellShape(BitSetDiscreteVoxelShape cells){
        super(cells,axis(SIDE,1.5),axis(HEIGHT,0),axis(SIDE,1.5));
    }
    static synchronized BellShape of(int mask){
        // Interior lamps and dials do not change the sealed hull.
        mask &= BY_MASK.length-1;
        if(BY_MASK[mask]!=null)return BY_MASK[mask];
        var cells=new BitSetDiscreteVoxelShape(SIDE,HEIGHT,SIDE);
        for(int layer=0;layer<RUNS.length;layer++){
            if(layer>0 && (mask & (1<<(layer-1)))==0)continue;
            byte[] runs=RUNS[layer];
            for(int i=0;i<runs.length;i+=4)
                for(int y=runs[i+2];y<runs[i+3];y++)cells.fill(runs[i],y,runs[i+1]);
        }
        return BY_MASK[mask]=new BellShape(cells);
    }

    // Cache the local boxes once. Vanilla VoxelShape.clip would rebuild them every frame.
    private volatile List<AABB> parts;
    private List<AABB> parts(){
        if(parts==null)parts=List.copyOf(toAabbs());
        return parts;
    }
    boolean blocked(AABB obstacle){
        return Shapes.joinIsNotEmpty(this,Shapes.create(obstacle),BooleanOp.AND);
    }

    /** Keep vanilla's broad-phase search but reject hits in open space around the bell. */
    public static final class Bounds extends AABB {
        private final DivingBell bell;
        private final Vec3 origin;
        Bounds(DivingBell bell,Vec3 pos){
            super(pos.x-1.5,pos.y,pos.z-1.5,pos.x+1.5,pos.y+HEIGHT/32.,pos.z+1.5);
            this.bell=bell;
            origin=pos;
        }
        private BellShape local(){return bell.solid();}
        public VoxelShape worldShape(){return local().move(origin.x,origin.y,origin.z);}
        @Override public AABB inflate(double amount){return amount==0?this:super.inflate(amount);}
        @Override public boolean contains(double x,double y,double z){
            if(!super.contains(x,y,z))return false;
            return local().shape.isFull((int)((x-minX)*32),(int)((y-minY)*32),(int)((z-minZ)*32));
        }
        @Override public Optional<Vec3> clip(Vec3 from,Vec3 to){
            if(!super.contains(from.x,from.y,from.z) && super.clip(from,to).isEmpty())return Optional.empty();
            var hit=AABB.clip(local().parts(),from.subtract(origin),to.subtract(origin),BlockPos.ZERO);
            return hit==null?Optional.empty():Optional.of(hit.getLocation().add(origin));
        }
    }
}
