package bellwake;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Keep model planes for picking, long structural edges for outlines and short steps only for motion. */
final class GirderShape {
    private final List<double[][]> parts=new ArrayList<>();
    private final List<double[]> boxes=new ArrayList<>(), edges=new ArrayList<>();

    static VoxelShape[] load(String name){
        var shape=new GirderShape();
        try(var in=new InputStreamReader(GirderShape.class.getResourceAsStream(
                "/assets/bellwake/models/block/"+name+".json"),StandardCharsets.UTF_8)){
            for(var part:JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("elements")){
                var element=part.getAsJsonObject();
                JsonArray lo=element.getAsJsonArray("from"),hi=element.getAsJsonArray("to");
                var rotation=element.getAsJsonObject("rotation");
                if(rotation!=null && (!rotation.get("axis").getAsString().equals("z") || rotation.get("angle").getAsDouble()!=45))
                    throw new IllegalArgumentException("Unsupported girder angle");
                shape.add(lo.get(0).getAsDouble(),lo.get(1).getAsDouble(),lo.get(2).getAsDouble(),
                    hi.get(0).getAsDouble(),hi.get(1).getAsDouble(),hi.get(2).getAsDouble(),rotation!=null);
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        shape.add(6,6,0,10,10,16,false); // Create renders the axle separately.
        shape.outline(name);
        var turns=HullShape.fittings(shape.parts.toArray(double[][][]::new),
            shape.edges.toArray(double[][]::new),shape.boxes.toArray(double[][]::new));
        // Hull fittings are authored north-first. Girder models start facing east.
        var result=new VoxelShape[4];
        for(var d:Direction.Plane.HORIZONTAL){
            var facing=d.getClockWise();
            var mesh=turns[d.get2DDataValue()];
            result[facing.get2DDataValue()]=name.equals("crane_girder")?new Ramp(mesh,facing):mesh;
        }
        return result;
    }

    private static final class Ramp extends HullShape {
        private final Direction uphill;
        Ramp(HullShape mesh,Direction uphill){super(mesh);this.uphill=uphill;}

        @Override public VoxelShape move(double x,double y,double z){
            var moved=super.move(x,y,z);
            return new VoxelShape(shape){
                @Override public DoubleList getCoords(Direction.Axis axis){return moved.getCoords(axis);}
                @Override public double collide(Direction.Axis axis,AABB box,double delta){
                    double limit=moved.collide(axis,box,delta);
                    if(axis!=uphill.getAxis() || delta*uphill.getAxisDirection().getStep()<=0 ||
                        limit==0 || limit==delta || Math.abs(delta)>.6)return limit;
                    // Vanilla accepts the first step that improves horizontal travel.
                    // Reject partial advances on the top flange so it tries the next
                    // height until the whole stride fits. Never extend a collision limit.
                    double base=axis==Direction.Axis.X?x:z;
                    double edge=delta>0?box.max(axis)+limit-base:1+base-box.min(axis)-limit;
                    double surface=y+edge+Math.sqrt(.125);
                    return Math.abs(box.minY-surface)<.025?0:limit;
                }
            };
        }
    }

    private void add(double x,double y,double z,double X,double Y,double Z,boolean tilted){
        double c=tilted?Math.sqrt(.5):1, s=tilted?c:0;
        // Inverse rotation about (8,8) maps a world ray into the element's two local axes.
        double u=8*(c+s-1),v=8*(c-s-1);
        parts.add(new double[][]{{c,s,0,(x+u)/16},{-c,-s,0,-(X+u)/16},
            {-s,c,0,(y+v)/16},{s,-c,0,-(Y+v)/16},{0,0,1,z/16},{0,0,-1,-Z/16}});
        if(!tilted){
            boxes.add(new double[]{x/16,y/16,z/16,X/16,Y/16,Z/16});
            return;
        }
        // Each vertical slice intersects both rotated intervals. Quantize only
        // the inclined axes. Adjacent segments share the same 1/64-block grid.
        for(int i=-12;i<76;i++){
            double dx=(i+.5)/4-8;
            double low=Math.max((x-8)/c-dx,(y-8)/c+dx);
            double high=Math.min((X-8)/c-dx,(Y-8)/c+dx);
            double a=Math.round((8+low)*4)/64., b=Math.round((8+high)*4)/64.;
            if(a<b)boxes.add(new double[]{i/64.,a,z/16,(i+1)/64.,b,Z/16});
        }
    }

    private void outline(String name){
        // Draw one continuous I-section, skipping the seam between model halves
        // and the decorative rivets. The four long rails follow the actual slope.
        boolean diagonal=name.equals("crane_girder");
        double c=diagonal?Math.sqrt(.5):name.endsWith("_vertical")?0:1;
        double s=diagonal?c:1-c;
        double half=diagonal?8*Math.sqrt(2):8;
        double[][] section={{-4,-4},{-3,-4},{-3,-1.5},{3,-1.5},{3,-4},{4,-4},
                            {4,4},{3,4},{3,1.5},{-3,1.5},{-3,4},{-4,4}};
        for(int i=0;i<section.length;i++){
            var a=section[i];
            var b=section[(i+1)%section.length];
            for(int sign:new int[]{-1,1}){
                double x=8+sign*half*c,y=8+sign*half*s;
                line(x-s*a[0],y+c*a[0],8+a[1],x-s*b[0],y+c*b[0],8+b[1]);
            }
            if(Math.abs(a[0])==4)
                line(8-half*c-s*a[0],8-half*s+c*a[0],8+a[1],8+half*c-s*a[0],8+half*s+c*a[0],8+a[1]);
        }
        for(int side:new int[]{-1,1}){
            square(diagonal?3.875:4,8+side*5,8+side*4,diagonal);
            square(3.5,8+side*6,8+side*5,diagonal);
            square(2,8+side*8,8+side*6,false);
        }
    }

    private void square(double radius,double front,double back,boolean tilted){
        double a=tilted?radius*Math.sqrt(2):radius,b=tilted?0:radius;
        for(int i=0;i<4;i++){
            line(8+a,8+b,front,8-b,8+a,front);
            line(8+a,8+b,front,8+a,8+b,back);
            double old=a;
            a=-b;
            b=old;
        }
    }
    private void line(double x,double y,double z,double X,double Y,double Z){
        edges.add(new double[]{x/16,y/16,z/16,X/16,Y/16,Z/16});
    }
}
