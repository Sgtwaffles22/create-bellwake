package bellwake;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import java.io.*;
import java.util.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Vector3f;
import static bellwake.Bulkhead.*;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class BulkheadRenderer implements BlockEntityRenderer<Drive> {
    static final List<ResourceLocation> TEXTURES=List.of("iron_plating","ivory_plating","winch_black",
        "winch_brass","rusted_plating","winch_iron","ochre_plating","bulkhead_trim").stream()
        .map(name->Bellwake.id("textures/block/"+name+".png")).toList();
    private static final Map<Kind,ResourceLocation> ATLAS=new EnumMap<>(Kind.class);
    private static final int GLASS=9,REFLECTION=10;
    private static final int PANE_TINT=0x4165b2d2, GLINT_TINT=0x85ceefff;
    private static final int[][] SIDES={{4,5,7,6},{1,0,2,3},{0,4,6,2},{5,1,3,7},{6,7,3,2},{0,1,5,4}};
    record Surface(int joint,int material,SuitRenderer.Face face){}
    private static final Map<Kind,List<Surface>> MESH=new EnumMap<>(Kind.class);
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(DRIVE.get(),ctx->new BulkheadRenderer());
    }
    private static DataInputStream resource(String path){
        return new DataInputStream(new BufferedInputStream(Objects.requireNonNull(
            BulkheadRenderer.class.getResourceAsStream(path),path)));
    }
    private static List<Surface> load(Kind kind){return load(kind.id,true);}
    static List<Surface> load(String id,boolean atlas){
        var faces=new ArrayList<Surface>();
        String file="/assets/bellwake/models/"+id+".bin";
        try(var in=resource(file);
            var uv=atlas?resource("/assets/bellwake/models/"+id+".uv"):null){
            int count=in.readInt(),size=uv==null?0:uv.readUnsignedShort();
            if(uv!=null&&(size==0||uv.readUnsignedShort()!=count))throw new IOException(id+" mesh and atlas disagree");
            for(int n=count;n>0;n--){
                int joint=in.readUnsignedByte(),mat=in.readUnsignedByte();
                float x=in.readFloat(),y=in.readFloat(),z=in.readFloat(),w=in.readFloat(),h=in.readFloat(),d=in.readFloat(),a=in.readFloat();
                var corner=new Vector3f[8];
                for(int i=0;i<8;i++)corner[i]=new Vector3f((i&1)==0?-w:w,(i&2)==0?-h:h,(i&4)==0?-d:d)
                    .mul(.5f).rotateZ(a).add(x,y,z);
                boolean pane=mat==GLASS || mat==REFLECTION;
                // A pane has only one visible quad but owns the same three UV records as a solid.
                float centerU=.5f,centerV=.5f,us=0,vs=0;
                for(int j=0;j<(pane?1:SIDES.length);j++){
                    // One translucent sheet is visible from either side. Never layer two panes.
                    int[] side=SIDES[j];
                    var p=corner[side[0]];var u=new Vector3f(corner[side[1]]).sub(p);var v=new Vector3f(corner[side[3]]).sub(p);
                    if(uv==null){
                        us=Math.min(.498f,u.length()*.5f);vs=Math.min(.498f,v.length()*.5f);
                    }else if((j&1)==0){
                        // Opposite faces share the same padded atlas tile.
                        int left=uv.readUnsignedShort(),top=uv.readUnsignedShort();
                        int width=uv.readUnsignedShort(),height=uv.readUnsignedShort();
                        centerU=(left+.5f*width)/size;centerV=(top+.5f*height)/size;
                        us=(width*.5f-.01f)/size;vs=(height*.5f-.01f)/size;
                    }
                    if(pane && uv!=null)uv.skipNBytes(16);
                    // Repeat the plating at block scale instead of stretching a single tile
                    // over the entire rail. Door faces already have density-matched atlas UVs.
                    int cols=uv==null && mat<7?(int)Math.ceil(u.length()-.00001f):1;
                    int rows=uv==null && mat<7?(int)Math.ceil(v.length()-.00001f):1;
                    var norm=new Vector3f(u).cross(v).normalize();
                    for(int col=0;col<cols;col++)for(int row=0;row<rows;row++){
                        float[] f=new float[23];f[0]=norm.x;f[1]=norm.y;f[2]=norm.z;
                        for(int i=0;i<4;i++){
                            boolean right=i==1||i==2,top=i>=2;
                            var pt=new Vector3f(p).fma((col+(right?1:0))/(float)cols,u)
                                .fma((row+(top?1:0))/(float)rows,v);
                            f[3+3*i]=pt.x;f[4+3*i]=pt.y;f[5+3*i]=pt.z;
                            f[15+2*i]=centerU+(right?us:-us);f[16+2*i]=centerV+(top?vs:-vs);
                        }
                        faces.add(new Surface(joint,mat,new SuitRenderer.Face(mat==7,0,f)));
                    }
                }
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        faces.sort(Comparator.comparingInt((Surface s)->s.material==GLASS || s.material==REFLECTION?s.material+16:s.material).thenComparingInt(Surface::joint));
        return faces;
    }
    @Override public AABB getRenderBoundingBox(Drive d){return new AABB(d.getBlockPos()).inflate(5);}
    @Override public void render(Drive d,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(-d.getBlockState().getValue(Bulkhead.HORIZONTAL_FACING).toYRot()));
        DriveMotion.door(d,pose,buffers,light,overlay);
        draw(d.kind(),Mth.lerp(partial,d.previous,d.position),pose,buffers,light,overlay);
        pose.popPose();
    }
    private static float ease(float x){
        // Integrated smoothstep velocity at each end, with steady travel in between.
        float t=Mth.clamp(x,0,1);
        float ramp=.25f;
        float u=Math.min(t,1-t);
        float f=u/ramp;
        float distance=(u<ramp?ramp*f*f*f*(1-.5f*f):u-.5f*ramp)/(1-ramp);
        return t<=.5f?distance:1-distance;
    }
    private static void pivot(PoseStack p,float x,float y,float angle){
        p.translate(x,y,0);p.mulPose(Axis.ZP.rotation(angle));p.translate(-x,-y,0);
    }
    private static void hinge(PoseStack p,float x,float z,float angle){
        p.translate(x,0,z);p.mulPose(Axis.YP.rotation(-angle));p.translate(-x,0,-z);
    }
    private static float slideOffset(int group,float t,float travel){
        if(group==15||group==16)return travel-.63f*ease((t-.18f)/.16f);
        if(group==3||group==4||group==13||group==14)return travel;
        return 0;
    }
    private static void transform(PoseStack pose,Kind kind,int group,float t,float travel){
        if(kind==Kind.CARGO){
            int sign=(group&1)==1?-1:1;
            if(group==5||group==6)pivot(pose,sign*.272f,4.714f,sign*travel*8.45f/2.22f);
            else if(group==13||group==14)pivot(pose,0,2.25f,(ease(t/.24f)-1)*Mth.HALF_PI);
            return;
        }
        if(group==1||group==2){
            hinge(pose,-.415f,.214f,ease((t-.24f)/.76f)*Mth.HALF_PI);
            if(group==2)pivot(pose,.165f,.635f,ease(t/.24f)*1.55f);
        }else if(group==5||group==6){
            int sign=group==5?-1:1;
            pivot(pose,sign*.252f,kind.height-.276f,sign*ease(t)*kind.width*1.61f);
        }else if(group>=7){
            hinge(pose,-2.225f,.338f,ease((t-.375f)/.625f)*1.62f);
            float retract=ease(t/.375f);
            if(group==8)pivot(pose,0,2.5f,retract*1.89f);
            if(group>=9){
                float angle=(group-9)*Mth.HALF_PI;
                pose.translate(Mth.sin(angle)*.427f*retract,-Mth.cos(angle)*.427f*retract,0);
            }
        }
    }
    // Clip sliding leaves at their own jambs. Do not project a panel into an adjacent room.
    private static SuitRenderer.Face clip(SuitRenderer.Face face,float sign,float limit){
        float[] f=face.data();
        float min=10,max=-10;
        for(int j=3;j<15;j+=3){
            min=Math.min(min,sign*f[j]);
            max=Math.max(max,sign*f[j]);
        }
        if(min>=limit)return null;
        if(max<=limit)return face;
        float[] out=f.clone();
        for(int i=0;i<4;i++){
            int j=i*3+3;float local=sign*f[j];
            out[j]=sign*Math.min(limit,local);
            if(local>limit){
                int k=(i+1)%4;
                if(sign*f[k*3+3]>limit)k=(i+3)%4;
                float span=local-sign*f[k*3+3];
                if(span>1e-5f){
                    float fraction=Mth.clamp((local-limit)/span,0,1);
                    for(int u=15;u<=16;u++)out[u+i*2]=Mth.lerp(fraction,f[u+i*2],f[u+k*2]);
                }
            }
        }
        return new SuitRenderer.Face(false,0,out);
    }
    static void draw(Kind k,float t,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        int group=-1,tex=-1;
        boolean cargo=k==Kind.CARGO;
        float travel=cargo?2.22f*ease((t-Drive.UNLATCH)/(1-Drive.UNLATCH)):ease(t)*k.width*.5f;
        float edge=cargo?2.186f:k.width*.5f-.102f;
        int lamp=t==0?0xffda4024:t==1?0xffffe697:0xffffba42;
        var texture=ATLAS.computeIfAbsent(k,kind->Bellwake.id("textures/entity/"+kind.id+".png"));
        float offset=0;
        VertexConsumer vertex=null;
        pose.pushPose();
        for(var surface:MESH.computeIfAbsent(k,BulkheadRenderer::load)){
            int m=surface.material();
            boolean glass=!cargo && (m==GLASS || m==REFLECTION);
            int pass=glass?1:0;
            if(tex!=pass){
                tex=pass;
                vertex=buffers.getBuffer(glass?MarineGlass.of(texture):RenderType.entityCutout(texture));
            }
            if(group!=surface.joint()){
                group=surface.joint();pose.popPose();pose.pushPose();
                transform(pose,k,group,t,travel);
                offset=slideOffset(group,t,travel);
                if(offset!=0)pose.translate((group&1)==1?-offset:offset,0,0);
            }
            var face=surface.face();
            if(offset!=0)face=clip(face,(group&1)==1?-1:1,edge-offset);
            if(face!=null)face.draw(pose.last(),vertex,light,overlay,m==7?lamp:m==GLASS?PANE_TINT:m==REFLECTION?GLINT_TINT:-1);
        }
        pose.popPose();
    }
}
