package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class RayRenderer extends MobRenderer<Hollowray,RayRenderer.Rig> {
    static final ResourceLocation SKIN=Bellwake.id("textures/entity/hollowray.png");
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(Hollowray.TYPE.get(),RayRenderer::new);
    }
    private RayRenderer(EntityRendererProvider.Context context){
        super(context,new Rig(),1.6f);
    }
    @Override public ResourceLocation getTextureLocation(Hollowray ray){return SKIN;}

    static final class Rig extends EntityModel<Hollowray>{
        private static final java.util.List<SuitRenderer.Face> MANTLE=SuitRenderer.read("hollowray").getFirst();
        private final float[] q=new float[19];
        private final SuitRenderer.Face dark=new SuitRenderer.Face(false,0,q),lit=new SuitRenderer.Face(true,0,q);
        private float phase,fold,alert,bank,pitch;
        @Override public void setupAnim(Hollowray ray,float walk,float amount,float age,float yaw,float pitch){
            float partial=Mth.clamp(age-ray.tickCount,0,1);
            phase=age*.109f;
            fold=Mth.lerp(partial,ray.lastFold,ray.fold);
            alert=Mth.lerp(partial,ray.lastWarning,ray.warning);
            this.pitch=Mth.clamp(pitch,-43,43);
            bank=Mth.clamp(Mth.wrapDegrees(ray.yBodyRot-ray.yBodyRotO)*2.5f,-18,18);
        }
        @Override public void renderToBuffer(PoseStack pose,VertexConsumer out,int light,int overlay,int tint){
            pose.pushPose();
            pose.translate(0,.61+.056*Mth.sin(phase*2),0);
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            pose.mulPose(Axis.ZP.rotationDegrees(bank));
            // Warm flash runs from the eyes to the tips as the wings fold.
            // Keep the eye sockets rigid while the outer fins travel.
            int flare=FastColor.ARGB32.lerp(.5f+.5f*Mth.sin(phase*3),0xffff6022,0xffffb141);
            for(var part:MANTLE){
                var bind=part.data();
                // A travelling wave runs from each shoulder to its trailing edge.
                // Coincident vertices share the same displacement, even on the gill covers.
                for(int j=3;j<15;j+=3){
                    float x=bind[j],y=bind[j+1],z=bind[j+2];
                    float span=Math.max(0,Math.abs(x)-2.15f);
                    if(span>0){
                        float bend=.44f*Mth.sin(phase-span*.34f-z*.38f)*(1-fold)+.48f*fold;
                        x=Math.copySign(2.15f+span*Mth.cos(bend)*(1-.27f*fold),x);
                        y+=span*Mth.sin(bend);
                        z+=span*fold*.58f;
                    }
                    if(z>2.75f){
                        float tail=z-2.75f;
                        x+=tail*.147f*Mth.sin(phase*1.36f-tail*.71f);
                        y+=tail*.097f*Mth.sin(phase-tail*.47f);
                    }
                    q[j]=x;q[j+1]=y;q[j+2]=z;
                }
                float ax=q[6]-q[3],ay=q[7]-q[4],az=q[8]-q[5];
                float bx=q[12]-q[3],by=q[13]-q[4],bz=q[14]-q[5];
                float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;
                float length=Math.max(1e-6f,Mth.sqrt(nx*nx+ny*ny+nz*nz));
                q[0]=nx/length;q[1]=ny/length;q[2]=nz/length;
                System.arraycopy(bind,15,q,15,4);
                if(part.glow()){
                    float delay=Mth.clamp((Math.abs(bind[3])-2)*.09f,0,.45f);
                    int glint=FastColor.ARGB32.lerp(Mth.clamp((alert-delay)/(1-delay),0,1),0xff62ffef,flare);
                    lit.draw(pose.last(),out,light,overlay,FastColor.ARGB32.multiply(glint,tint));
                }else dark.draw(pose.last(),out,light,overlay,tint);
            }
            pose.popPose();
        }
    }
}
