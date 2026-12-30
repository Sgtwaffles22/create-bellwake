package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class DredgeRenderer extends MobRenderer<Dredgeback,DredgeRenderer.Rig> {
    static final ResourceLocation TEXTURE=Bellwake.id("textures/entity/dredgeback.png");
    private static final java.util.List<java.util.List<SuitRenderer.Face>> PARTS=SuitRenderer.read("dredgeback");

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(Dredgeback.TYPE.get(),DredgeRenderer::new);
    }
    private DredgeRenderer(EntityRendererProvider.Context context){super(context,new Rig(),1.18f*Dredgeback.MODEL_SCALE);}
    @Override public ResourceLocation getTextureLocation(Dredgeback mob){return TEXTURE;}

    private static void part(int i,PoseStack pose,VertexConsumer out,int light,int overlay,int tint){
        for(var face:PARTS.get(i))face.draw(pose.last(),out,light,overlay,tint);
    }
    static void drill(PoseStack pose,VertexConsumer out,int light,int overlay,int tint,float angle,boolean grip){
        pose.pushPose();
        if(grip)pose.scale(.66f,.66f,.66f);
        part(8,pose,out,light,overlay,tint);
        if(grip)part(10,pose,out,light,overlay,tint);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation(angle));
        part(9,pose,out,light,overlay,tint);
        pose.popPose();
        pose.popPose();
    }

    static final class Rig extends EntityModel<Dredgeback>{
        private float phase,stride,spin,brace,look,windup,thrust,heat;

        private static float ease(float t){
            t=Mth.clamp(t,0,1);
            return t*t*(3-2*t);
        }
        @Override public void setupAnim(Dredgeback mob,float walk,float amount,float age,float yaw,float pitch){
            phase=walk*Dredgeback.GAIT;
            stride=Mth.clamp(amount*3,0,1);
            brace=mob.isAggressive()?1:0;
            // Use the server's clock so newly tracking players see the remaining warning.
            float t=mob.drillTime(age-mob.tickCount);
            float hit=Dredgeback.WINDUP, end=hit+Dredgeback.RECOVERY;
            float load=ease(t/(hit-4));
            float drive=ease((t-hit+4)/4);
            float retract=ease((t-hit-2)/(end-hit-2));
            windup=load*(1-drive);
            thrust=drive*(1-retract);
            heat=ease(t/7)*(1-retract);
            stride*=1-heat;
            // Four additional turns over the attack. End at the ordinary shaft angle.
            spin=age*(brace>0?.38f:.065f)+8*Mth.PI*ease(t/end);
            look=Mth.clamp(yaw,-25,25)*.34f*(1-heat);
        }
        private static void pivot(PoseStack p,float x,float y,float angle){
            p.translate(x/16,-y/16,0);
            p.mulPose(Axis.XP.rotationDegrees(angle));
            p.translate(-x/16,y/16,0);
        }
        @Override public void renderToBuffer(PoseStack pose,VertexConsumer out,int light,int overlay,int tint){
            pose.pushPose();
            pose.translate(0,1.501,0);
            float scale=Dredgeback.MODEL_SCALE;
            pose.scale(scale,scale,scale);
            float swing=Mth.cos(phase)*stride;
            // Alternate planted soles. The knee advances over the boot during recovery.
            for(int i=0;i<2;i++){
                int side=2*i-1;
                float lift=Math.max(0,-side*Mth.sin(phase))*stride;
                pose.pushPose();
                pivot(pose,7*side,30,-side*swing*19-lift*5);
                part(i+1,pose,out,light,overlay,tint);
                pose.popPose();
                pose.pushPose();
                pose.translate(0,-.19f*lift,-.34f*side*swing-.12f*lift);
                part(i+3,pose,out,light,overlay,tint);
                pose.popPose();
            }
            pose.translate(0,.048f*swing*swing+.045f*windup,0);
            pose.mulPose(Axis.YP.rotationDegrees(look+swing*4+windup*9-thrust*15));
            int visor=FastColor.ARGB32.multiply(tint,FastColor.ARGB32.lerp(heat,-1,0xffff2419));
            for(var face:PARTS.get(0))
                face.draw(pose.last(),out,light,overlay,face.glow()?visor:tint);
            pose.pushPose();
            pivot(pose,16,52,13*swing-19*windup+12*thrust);
            part(6,pose,out,light,overlay,tint);
            pivot(pose,20,39,-5*brace-12*windup);
            part(7,pose,out,light,overlay,tint);
            pose.popPose();

            // The gearbox is fixed to the right elbow. Only the teeth and auger turn.
            pivot(pose,-16,52,-9*swing*(1-thrust)-6*brace+22*windup-16*thrust);
            part(5,pose,out,light,overlay,tint);
            pose.translate(-20/16f,-39/16f,0);
            pose.mulPose(Axis.ZP.rotationDegrees(7+6*windup-31*thrust));
            pose.mulPose(Axis.XP.rotationDegrees(79-8*brace-46*windup-11*thrust));
            drill(pose,out,light,overlay,tint,spin,false);
            pose.popPose();
        }
    }
    @SubscribeEvent public static void hand(RenderHandEvent event){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(p==null || mc.getCameraEntity()!=p || !mc.options.getCameraType().isFirstPerson()
            || p.isSpectator() || !p.isAlive() || p.isScoping() || !(event.getItemStack().getItem() instanceof PneumaticDrill))return;
        var arm=event.getHand()==InteractionHand.MAIN_HAND?p.getMainArm():p.getMainArm().getOpposite();
        var out=event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float age=p.tickCount+event.getPartialTick();
        boolean spinning=event.getHand()==InteractionHand.MAIN_HAND && mc.gameMode!=null
            && mc.gameMode.isDestroying() && PneumaticDrill.submerged(p);
        firstPerson(event.getPoseStack(),out,event.getPackedLight(),arm,age,event.getSwingProgress(),
            event.getEquipProgress(),spinning);
        event.setCanceled(true);
    }
    static void firstPerson(PoseStack pose,VertexConsumer out,int light,HumanoidArm arm,float age,
                            float swing,float equip,boolean spinning){
        pose.pushPose();
        float push=Mth.sin(Mth.PI*swing);
        if(arm==HumanoidArm.LEFT)pose.scale(-1,1,1);
        pose.translate(.46f-.055f*push,-.34f-.55f*equip+.04f*push+.005f*Mth.sin(age*.12f),-.73f-.08f*push);
        pose.mulPose(Axis.YP.rotationDegrees(17));
        pose.mulPose(Axis.XP.rotationDegrees(10+5*push));
        pose.scale(.77f,.77f,.77f);
        drill(pose,out,light,OverlayTexture.NO_OVERLAY,-1,spinning?age*1.36f:0,true);
        pose.popPose();
    }
}
