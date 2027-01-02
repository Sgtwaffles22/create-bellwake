package bellwake;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A hull plate or a set of convex fitting parts. Targeting and highlighting use the unsplit model facets.
 * Entity motion retains Minecraft's discrete collision and step-up handling. */
class HullShape extends ArrayVoxelShape {
    private static final double EPS = 1e-8;
    private static final int STEPS = 32;
    private record Plane(Vec3 inward, double offset) {}
    private final List<List<Plane>> solids;
    private final Vec3[] edges;

    static VoxelShape[] rotations(double[][] bounds, double[][] lines) {
        return fittings(new double[][][]{bounds},lines,null);
    }

    static HullShape[] fittings(double[][][] pieces, double[][] lines, double[][] boxes) {
        var result = new HullShape[4];
        Direction side = Direction.NORTH;
        for (int turn=0; turn<4; turn++,side=side.getClockWise()) {
            var solids=new ArrayList<List<Plane>>();
            for (var bounds : pieces) {
                var planes = new ArrayList<Plane>();
                for (var p : bounds) {
                    // Rotation about the centre maps (x,z) to (1-z,x).
                    double x=p[0], z=p[2], offset=p[3];
                    for (int i=0; i<turn; i++) {
                        offset-=z;
                        double oldX=x;
                        x=-z;
                        z=oldX;
                    }
                    planes.add(new Plane(new Vec3(x,p[1],z),offset));
                }
                solids.add(planes);
            }
            var edges = new Vec3[lines.length*2];
            for (int i=0; i<edges.length; i++) {
                var line=lines[i/2];
                int j=(i%2)*3;
                double x=line[j], z=line[j+2];
                for (int k=0; k<turn; k++) {
                    double oldX=x;
                    x=1-z;
                    z=oldX;
                }
                edges[i]=new Vec3(x,line[j+1],z);
            }
            var mesh=boxes==null ? uniform(grid(solids.getFirst())) : fittingGrid(boxes,turn);
            result[side.get2DDataValue()]=new HullShape(mesh,solids,edges);
        }
        return result;
    }

    private record Grid(BitSetDiscreteVoxelShape cells, double[] x, double[] y, double[] z) {}

    private HullShape(Grid grid, List<List<Plane>> solids, Vec3[] edges) {
        super(grid.cells,grid.x,grid.y,grid.z);
        this.solids=solids;
        this.edges=edges;
    }

    // A sloping walk surface may refine movement while retaining the same targeting mesh.
    HullShape(HullShape source) {
        super(source.shape,source.getCoords(Direction.Axis.X).toDoubleArray(),
            source.getCoords(Direction.Axis.Y).toDoubleArray(),source.getCoords(Direction.Axis.Z).toDoubleArray());
        solids=source.solids;
        edges=source.edges;
    }

    private static Grid uniform(BitSetDiscreteVoxelShape cells) {
        return new Grid(cells,coords(cells.getXSize()),coords(cells.getYSize()),coords(cells.getZSize()));
    }

    private static double[] divisions(double[][] boxes,int axis) {
        var values=new double[2*boxes.length];
        for (int i=0;i<boxes.length;i++) {
            values[i*2]=boxes[i][axis];
            values[i*2+1]=boxes[i][axis+3];
        }
        return Arrays.stream(values).sorted().distinct().toArray();
    }

    // Build the union once, without successively re-voxelizing thin parts.
    // Flat surfaces use the original measurements, including sub-pixel details.
    private static Grid fittingGrid(double[][] boxes,int turn) {
        var rotated=new double[boxes.length][];
        for (int i=0;i<boxes.length;i++) {
            var b=boxes[i];
            for (int j=0;j<turn;j++) b=new double[]{1-b[5],b[1],b[0],1-b[2],b[4],b[3]};
            rotated[i]=b;
        }
        double[] xs=divisions(rotated,0),ys=divisions(rotated,1),zs=divisions(rotated,2);
        var cells=new BitSetDiscreteVoxelShape(xs.length-1,ys.length-1,zs.length-1);
        for (var b:rotated) {
            int x0=Arrays.binarySearch(xs,b[0]),x1=Arrays.binarySearch(xs,b[3]);
            int y0=Arrays.binarySearch(ys,b[1]),y1=Arrays.binarySearch(ys,b[4]);
            int z0=Arrays.binarySearch(zs,b[2]),z1=Arrays.binarySearch(zs,b[5]);
            for (int x=x0;x<x1;x++) for (int y=y0;y<y1;y++)
                for (int z=z0;z<z1;z++) cells.fill(x,y,z);
        }
        return new Grid(cells,xs,ys,zs);
    }

    private static double[] coords(int count) {
        double[] values=new double[count+1];
        for (int i=0; i<=count; i++) values[i]=(double)i/count;
        return values;
    }

    private static BitSetDiscreteVoxelShape grid(List<Plane> planes) {
        // Keep cells intersecting the curved profile, including narrow tips.
        // Full extrusion axes need one cell. A partial-height roof lip
        // still needs its flat upper cut, even when the sides are straight.
        int sx=1, sy=1, sz=1;
        var cuts=new ArrayList<Plane>();
        for (var plane : planes) {
            var n=plane.inward;
            double nearest=Math.min(0,n.x)+Math.min(0,n.y)+Math.min(0,n.z);
            if (nearest>=plane.offset-EPS) continue;
            cuts.add(plane);
            if (n.x!=0) sx=STEPS;
            if (n.y!=0) sy=STEPS;
            if (n.z!=0) sz=STEPS;
        }
        var grid=new BitSetDiscreteVoxelShape(sx,sy,sz);
        for (int x=0; x<sx; x++) for (int y=0; y<sy; y++) {
            cells: for (int z=0; z<sz; z++) {
                for (int i=0; i<cuts.size(); i++) {
                    var p=cuts.get(i);
                    var n=p.inward;
                    double far=n.x*x+n.y*y+n.z*z+Math.max(0,n.x)+Math.max(0,n.y)+Math.max(0,n.z);
                    if (far<=p.offset*STEPS+EPS) continue cells;
                }
                grid.fill(x,y,z);
            }
        }
        return grid;
    }

    @Override public void forAllEdges(Shapes.DoubleLineConsumer draw) {
        for (int i=0; i<edges.length; i+=2) {
            Vec3 a=edges[i], b=edges[i+1];
            draw.consume(a.x,a.y,a.z,b.x,b.y,b.z);
        }
    }

    @Override public BlockHitResult clip(Vec3 start, Vec3 end, BlockPos pos) {
        Vec3 delta=end.subtract(start);
        if (delta.lengthSqr()<1e-7) return null;
        Vec3 local=start.subtract(pos.getX(),pos.getY(),pos.getZ());
        BlockHitResult best=null;
        for (var planes : solids) {
            var hit=clipPiece(planes,start,local,delta,pos);
            if (hit==null) continue;
            if (hit.isInside()) return hit;
            if (best==null || start.distanceToSqr(hit.getLocation())<start.distanceToSqr(best.getLocation())) best=hit;
        }
        return best;
    }

    private static BlockHitResult clipPiece(List<Plane> planes,Vec3 start,Vec3 local,Vec3 delta,BlockPos pos) {
        // Intersect the finite ray with each inward half-space. Empty space
        // beside the slope must let the ray reach the next block.
        double enter=0, exit=1;
        Vec3 normal=null;
        for (var plane : planes) {
            double distance=plane.offset-plane.inward.dot(local);
            double speed=plane.inward.dot(delta);
            if (Math.abs(speed)<EPS) {
                if (distance>EPS) return null;
            } else {
                double t=distance/speed;
                if (speed<0) exit=Math.min(exit,t);
                else if (t>=enter) {
                    enter=t;
                    normal=plane.inward;
                }
                if (enter>=exit) return null;
            }
        }
        if (normal==null) {
            return new BlockHitResult(start.add(delta.scale(Math.min(.001,exit*.5))),
                Direction.getNearest(delta).getOpposite(),pos,true);
        }
        // Minecraft still needs a cardinal face for placing adjacent blocks.
        return new BlockHitResult(start.add(delta.scale(enter)),Direction.getNearest(normal.scale(-1)),pos,false);
    }
}
