package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

final class EmergencyRenderer implements BlockEntityRenderer<EmergencyShutter.Drive> {
    private static final ResourceLocation BLIND=Bellwake.id("textures/entity/shutter_slat.png");
    private static final ResourceLocation LENS=Bellwake.id("textures/entity/rotor_lens.png");
    private static final ResourceLocation GLOW=Bellwake.id("textures/entity/rotor_glow.png");
    @Override public AABB getRenderBoundingBox(EmergencyShutter.Drive d){
        return new AABB(d.getBlockPos()).inflate(EmergencyShutter.SIDE,0,EmergencyShutter.SIDE)
            .expandTowards(0,-EmergencyShutter.ROWS,0);
    }
    private static void vertex(VertexConsumer v,PoseStack.Pose m,float x,float y,float z,float u,float t,
                               int color,int light,int overlay){
        v.addVertex(m,x,y,z).setColor(color).setUv(u,t).setOverlay(overlay).setLight(light).setNormal(m,0,0,1);
    }
    private static void face(PoseStack pose,VertexConsumer v,float left,float right,float bottom,float top,float z,
                             float from,float to,int tint,int light,int overlay){
        var m=pose.last();
        vertex(v,m,left, bottom,z,0,to,  tint,light,overlay);
        vertex(v,m,right,bottom,z,1,to,  tint,light,overlay);
        vertex(v,m,right,top,   z,1,from,tint,light,overlay);
        vertex(v,m,left, top,   z,0,from,tint,light,overlay);
    }
    @Override public void render(EmergencyShutter.Drive d,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        pose.pushPose();
        pose.translate(.5,0,.5);
        var dir=d.getBlockState().getValue(HORIZONTAL_FACING);
        pose.mulPose(Axis.YP.rotationDegrees(-dir.toYRot()));
        int lit=light;
        if(d.getLevel()!=null){
            var q=d.getBlockPos().relative(dir);
            if(d.getLevel().hasChunkAt(q))lit=LevelRenderer.getLightColor(d.getLevel(),q);
        }
        pose.pushPose();
        pose.translate(0,.5,0);
        DriveMotion.shutter(d,pose,buffers,lit,overlay);
        pose.popPose();
        float drop=Mth.lerp(partial,d.previous,d.travel);
        if(drop>0 && d.mask!=0){
            var v=buffers.getBuffer(RenderType.entityCutout(BLIND));
            for(int side=0;side<2;side++){
                if(side==1)pose.mulPose(Axis.YP.rotation(Mth.PI));
                for(int dx=-EmergencyShutter.SIDE;dx<=EmergencyShutter.SIDE;dx++){
                    float center=side==0?dx:-dx;
                    for(int row=1;row<=EmergencyShutter.ROWS && row-1<drop;row++){
                        if((d.mask&EmergencyShutter.bit(dx,row))==0)continue;
                        // Scroll the steel past the aperture. Clip the leading course
                        // instead of scaling the texture to the remaining drop.
                        for(int course=0;course<d.height();course++){
                            float base=course-drop;
                            float top=Math.min(1-row,base+1),low=Math.max(-row,base);
                            if(top-low<.00001f)continue;
                            float start=course==0?.5f:0;
                            face(pose,v,center-.5f,center+.5f,low,top,.36f,
                                start+(base+1-top)*.5f,start+(base+1-low)*.5f,-1,lit,overlay);
                        }
                    }
                }
            }
        }
        pose.popPose();
    }

    // Two opposed lenses pass the fixed cage once per second, matching the
    // independent flash relay. Never tint the player's camera or other rooms.
    static void lamp(EmergencyLight.Rotor r,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var state=r.getBlockState();
        if(!state.getValue(EmergencyLight.ALARM))return;
        boolean flash=state.getValue(EmergencyLight.PULSE);
        int time=AnimationTickHolder.getTicks(r.getLevel());
        pose.pushPose();
        pose.translate(.5,.4375,.5);
        pose.mulPose(Axis.YP.rotation((time%40+partial)*Mth.TWO_PI/40));
        var lens=buffers.getBuffer(RenderType.entityCutout(LENS));
        for(int i=0;i<2;i++){
            face(pose,lens,-.139f,.139f,-.205f,.205f,.235f,0,1,
                flash?-1:0xffd58080,LightTexture.FULL_BRIGHT,overlay);
            pose.mulPose(Axis.YP.rotation(Mth.PI));
        }
        var glow=buffers.getBuffer(RenderType.entityTranslucent(GLOW));
        for(int i=0;i<2;i++){
            face(pose,glow,-.44f,.44f,-.41f,.41f,.365f,0,1,
                flash?0xe5ffffff:0x61ffffff,LightTexture.FULL_BRIGHT,overlay);
            pose.mulPose(Axis.YP.rotation(Mth.PI));
        }
        pose.popPose();
    }
}
