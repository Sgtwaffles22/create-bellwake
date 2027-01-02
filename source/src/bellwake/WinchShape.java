package bellwake;

import java.io.*;
import java.util.*;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Static frame plus the running profile of the spool, independent of speed and render phase. */
final class WinchShape {
    private final List<double[][]> parts=new ArrayList<>();
    private final List<double[]> edges=new ArrayList<>(), boxes=new ArrayList<>();

    static VoxelShape[] load(){
        var drum=new WinchShape();
        try(var in=BellShape.data("bell_winch")){
            for(int i=in.readInt();i>0;i--){
                double x=in.readFloat()/16,y=in.readFloat()/16,z=in.readFloat()/16;
                double X=in.readFloat()/16,Y=in.readFloat()/16,Z=in.readFloat()/16;
                drum.boxes.add(new double[]{x,y,z,X,Y,Z});
                drum.parts.add(new double[][]{{1,0,0,x},{-1,0,0,-X},{0,1,0,y},{0,-1,0,-Y},{0,0,1,z},{0,0,-1,-Z}});
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        // The two brass rims turn at +/-4.25 pixels. Bridge the shallow grooves in the cable.
        drum.spool(6,3.5,4);
        drum.spool(5,4,12);
        drum.spool(6,12,12.5);
        for(double z:new double[]{1,3,13,15})drum.square(1,1,15,15,z);
        for(double z:new double[]{0,16})drum.square(6,6,10,10,z);
        for(double x:new double[]{1,15})for(double y:new double[]{0,1,15,16})
            drum.line(x,y,1,x,y,15);
        for(double z:new double[]{1,15}){
            drum.line(1,0,z,15,0,z);
            drum.line(1,16,z,15,16,z);
        }
        drum.square(4.5,4.5,11.5,11.5,-.375);
        drum.square(6,6,10,10,-1);
        return HullShape.fittings(drum.parts.toArray(double[][][]::new),
            drum.edges.toArray(double[][]::new),drum.boxes.toArray(double[][]::new));
    }
    private void square(double x,double y,double X,double Y,double z){
        line(x,y,z,X,y,z);line(X,y,z,X,Y,z);line(X,Y,z,x,Y,z);line(x,Y,z,x,y,z);
    }
    private void line(double x,double y,double z,double X,double Y,double Z){
        edges.add(new double[]{x/16,y/16,z/16,X/16,Y/16,Z/16});
    }
    private void spool(double r,double z,double Z){
        int sides=24;
        double step=2*Math.PI/sides;
        double[][] planes=new double[sides+2][];
        planes[sides]=new double[]{0,0,1,z/16};
        planes[sides+1]=new double[]{0,0,-1,-Z/16};
        for(int i=0;i<sides;i++){
            double a=i*step, nx=Math.cos(a), ny=Math.sin(a);
            planes[i]=new double[]{nx,ny,0,(nx+ny)*.5-r/16};
            double R=r/Math.cos(step/2);
            double x=8+R*Math.cos(a-step/2),y=8+R*Math.sin(a-step/2);
            double X=8+R*Math.cos(a+step/2),Y=8+R*Math.sin(a+step/2);
            line(x,y,z,X,Y,z);line(x,y,Z,X,Y,Z);
            if(i%6==0)line(x,y,z,x,y,Z);
        }
        parts.add(planes);
        // Thin chord strips for entity motion. Ray casts and outlines use the continuous facets.
        for(double y=-r;y<r;y+=.25){
            double span=Math.sqrt(r*r-(y+.125)*(y+.125));
            boxes.add(new double[]{(8-span)/16,(8+y)/16,z/16,(8+span)/16,(8+y+.25)/16,Z/16});
        }
    }
}
