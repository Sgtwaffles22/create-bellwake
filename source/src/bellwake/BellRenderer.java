package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import static bellwake.BellEquipment.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class BellRenderer extends EntityRenderer<DivingBell> {
    private static final java.util.List<java.util.List<SuitRenderer.Face>> PARTS=SuitRenderer.read("diving_bell");
    private static final ResourceLocation CABLE=Bellwake.id("textures/entity/bell_cable.png");
    private static final double SOCKET=2.92;
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(BellWinch.CABIN.get(),BellRenderer::new);
        event.registerBlockEntityRenderer(BellWinch.DRIVE.get(),SwingRenderer::new);
        event.registerBlockEntityRenderer(BellWinch.AXLE.get(),DriveMotion.Girder::new);
        event.registerBlockEntityRenderer(BellWinch.HUB.get(),ctx->DriveMotion::corner);
        event.registerBlockEntityRenderer(BellWinch.PORT.get(),ctx->DriveMotion::collar);
        event.registerBlockEntityRenderer(BellWinch.BILGE.get(),ctx->DriveMotion::bilge);
        event.registerBlockEntityRenderer(BellWinch.CURTAIN.get(),ctx->new EmergencyRenderer());
        event.registerBlockEntityRenderer(BellWinch.ROTOR.get(),ctx->EmergencyRenderer::lamp);
        event.registerBlockEntityRenderer(BellWinch.SONAR.get(),ctx->DriveMotion::sonar);
        event.registerBlockEntityRenderer(BellWinch.LISTENER.get(),ctx->DriveMotion::listen);
        event.registerBlockEntityRenderer(BellWinch.HAULER.get(),ctx->DriveMotion::recovery);
        event.registerBlockEntityRenderer(BellWinch.INERTIA.get(),ctx->DriveMotion::inertia);
        event.registerBlockEntityRenderer(BellWinch.READER.get(),ctx->DriveMotion::recorder);
    }
    private BellRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(DivingBell bell){
        if(bell.released())return bell.rescue.finish().texture;
        var state=bell.level().getBlockState(bell.anchor());
        return state.getOptionalValue(BellWinch.FINISH).orElse(BellFinish.BLACK).texture;
    }
    @Override public void render(DivingBell bell,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        SwingRenderer.tutorialArm(bell,partial,pose,buffers,light);
        double y=Mth.lerp(partial,bell.yOld,bell.getY());
        var gear=bell.equipment();
        int mask=bell.released()?bell.rescue.mask():gear==null?0:gear.mask();
        draw(pose,buffers,getTextureLocation(bell),light,bell.released()?0:(float)(bell.anchor().getY()-y-SOCKET),
            mask,gear!=null && gear.lit(),bell,partial,gear==null?(mask&(1<<BLACKOUT))!=0:gear.red());
        if(gear!=null && gear.freight){
            float stroke=bell.rig.length(partial);
            float stowed=1-Mth.clamp(stroke/1.3f,0,1);
            pose.pushPose();
            // The jaws retract into the lower rack, clear of the windows and docking seal.
            pose.translate(-.41,.005-stroke-.69*(1-stowed),.96*stowed-.41);
            pose.scale(.82f,.69f,.82f);
            net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                Bellwake.FREIGHT.get().defaultBlockState(),pose,buffers,light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(bell,yaw,partial,pose,buffers,light);
    }
    static void draw(PoseStack pose,MultiBufferSource buffers,ResourceLocation texture,int light,float length,int mask,boolean lit){
        draw(pose,buffers,texture,light,length,mask,lit,null,0,false);
    }
    static void draw(PoseStack pose,MultiBufferSource buffers,ResourceLocation texture,int light,float length,int mask,boolean lit,
                      DivingBell bell,float partial,boolean red){
        var out=buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        for(var face:PARTS.get(0))face.draw(pose.last(),out,light,OverlayTexture.NO_OVERLAY,red && face.glow()?0xff962220:-1);
        for(int i=0;i<BellEquipment.COUNT;i++){
            if((mask & (1<<i))==0)continue;
            for(var face:PARTS.get(3+i)){
                int tint=-1;
                if(face.glow() && i==BLACKOUT)tint=red?0xffff2424:0xff47201a;
                if(face.glow() && i==DIALS && red)tint=0xffff3232;
                face.draw(pose.last(),out,light,OverlayTexture.NO_OVERLAY,tint,lit);
            }
        }
        if(bell!=null)hardware(pose,out,light,mask,bell,partial);
        if(length>0){
            pose.pushPose();
            var cable=buffers.getBuffer(RenderType.entityCutoutNoCull(CABLE));
            pose.translate(0,SOCKET,0);
            pose.scale(1,length,1);
            for(var face:PARTS.get(2))face.draw(pose.last(),cable,light,OverlayTexture.NO_OVERLAY,-1,true,length);
            pose.popPose();
            if(bell!=null)lines(pose,cable,light,mask,bell,partial);
        }
        var glass=buffers.getBuffer(MarineGlass.of(texture));
        for(var face:PARTS.get(1))face.draw(pose.last(),glass,light,OverlayTexture.NO_OVERLAY,-1);
    }
    private static void part(PoseStack pose,VertexConsumer out,int light,int index){
        for(var face:PARTS.get(index))face.draw(pose.last(),out,light,OverlayTexture.NO_OVERLAY,-1);
    }
    private static void hardware(PoseStack pose,VertexConsumer out,int light,int mask,DivingBell b,float t){
        var rig=b.rig;
        if((mask & 1<<LEGS)!=0)for(int i=0;i<4;i++){
            pose.pushPose();
            pose.translate((i%2==0?-1:1)*BellRig.FOOT_X,.001-rig.foot(i,t),(i<2?-1:1)*BellRig.FOOT_Z);
            part(pose,out,light,12);
            pose.popPose();
        }
        float reach=rig.length(t);
        if((mask & 1<<CLAW)!=0 && reach>.03){
            pose.pushPose();
            pose.translate(0,.56-reach,0);
            part(pose,out,light,13);
            for(int i=0;i<4;i++){
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(90*i));
                pose.translate(.175,-.04,0);
                pose.mulPose(Axis.ZP.rotationDegrees(rig.stroke()>0?21:-1));
                part(pose,out,light,14);
                pose.popPose();
            }
            pose.popPose();
        }
        if((mask & 1<<DIALS)!=0){
            int limit=Pressure.limit(Diving.Suit.BREAKER,b.level().getMinBuildHeight());
            int depth=b.getFirstPassenger() instanceof Player p?Pressure.read(p,null).depth():
                Math.max(0,b.level().getSeaLevel()-b.getBlockY());
            var gear=b.equipment();
            float[] dial={depth/(float)limit,b.air()/(float)DivingBell.CAPACITY,gear==null?0:Math.abs(gear.speed())/256f};
            for(int i=0;i<3;i++){
                pose.pushPose();
                pose.translate((1-i)*.314,1.09,.681);
                pose.mulPose(Axis.ZP.rotationDegrees(270*Mth.clamp(dial[i],0,1)-135));
                part(pose,out,light,15);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(0,.944,.75);
            pose.mulPose(Axis.XP.rotationDegrees(b.running()?36:-26));
            part(pose,out,light,16);
            pose.popPose();
        }
    }

    private static void lines(PoseStack pose,VertexConsumer out,int light,int mask,DivingBell b,float t){
        var rig=b.rig;
        if((mask & 1<<LEGS)!=0)for(int i=0;i<4;i++){
            double d=rig.foot(i,t);
            if(d<=.09)continue;
            var root=new Vec3((i%2==0?-1:1)*BellRig.FOOT_X,.04,(i<2?-1:1)*BellRig.FOOT_Z);
            tube(pose.last(),out,light,root,root.add(0,-d+.06,0),.067,0xffffe9b8);
        }
        double reach=rig.length(t);
        if(reach>.6)tube(pose.last(),out,light,new Vec3(0,.01,0),new Vec3(0,.58-reach,0),.054,-1);
        if((mask & 1<<HOSE)==0)return;
        for(int i=0;i<2;i++){
            if(rig.diver(i)<0 || !(b.level().getEntity(rig.diver(i)) instanceof Player p) || p.isPassenger())continue;
            var from=new Vec3(i==0?-.269:.269,1.26,-1.45);
            var to=p.getPosition(t).subtract(b.getPosition(t)).add(0,p.getBbHeight()*.55,0);
            double distance=from.distanceTo(to);
            if(distance>36)continue;
            int steps=Mth.clamp((int)Math.ceil(distance*3),12,80);
            Vec3 last=from;
            for(int j=1;j<=steps;j++){
                double f=j/(double)steps,curve=4*f*(1-f);
                var next=from.lerp(to,f).add(Math.sin(b.tickCount*.045+f*5)*.08*curve,
                    -Math.min(1.6,.1*distance)*curve,-curve*.45);
                boolean collar=j==1 || j==steps || j%8==0;
                tube(pose.last(),out,light,last,next,collar?.044:.033,collar?0xffffda80:0xff848881);
                last=next;
            }
        }
    }
    /** Circumference follows the segment tangent. Repeat the braided texture along the line. */
    private static void tube(PoseStack.Pose pose,VertexConsumer out,int light,Vec3 a,Vec3 b,double radius,int tint){
        Vec3 delta=b.subtract(a);
        if(delta.lengthSqr()<1e-8)return;
        var axis=delta.normalize();
        var x=axis.cross(Math.abs(axis.y)>.98?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        var y=axis.cross(x);
        Vec3 n=x;
        for(int j=1;j<=6;j++){
            double angle=j*Math.PI/3;
            var next=x.scale(Math.cos(angle)).add(y.scale(Math.sin(angle)));
            var normal=next.add(n).normalize();
            for(int k=0;k<4;k++){
                var point=(k<2?a:b).add((k==0 || k==3?n:next).scale(radius));
                out.addVertex(pose,(float)point.x,(float)point.y,(float)point.z).setColor(tint)
                    .setUv(k==0 || k==3?.02f:.48f,k<2?0:(float)delta.length())
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose,(float)normal.x,(float)normal.y,(float)normal.z);
            }
            n=next;
        }
    }
}
