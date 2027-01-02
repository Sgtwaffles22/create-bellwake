package bellwake;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.*;

final class SwingRenderer extends DriveMotion.Shaft<BellWinch.Drive> {
    private static final java.util.List<BulkheadRenderer.Surface> ARM=BulkheadRenderer.load("swing_arm",false);
    private static final java.util.List<BulkheadRenderer.Surface> SLIDES=BulkheadRenderer.load("telescopic_arm",false);
    SwingRenderer(BlockEntityRendererProvider.Context ctx){super(ctx);}
    @Override public AABB getRenderBoundingBox(BellWinch.Drive drive){
        return new AABB(drive.getBlockPos()).inflate(drive.crane()?drive.reach()+2:0);
    }
    @Override protected void renderSafe(BellWinch.Drive drive,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        super.renderSafe(drive,partial,pose,buffers,light,overlay);
        DriveMotion.drum(drive,pose,buffers,light,overlay);
        // Ponder renders the complete moving assembly once, from its sole cabin.
        // A section may retain a different block-entity instance across a replay.
        if(!drive.crane() || drive.getLevel() instanceof PonderLevel)return;
        Vec3 dir=drive.offset(drive.travel);
        var bell=drive.renderedCabin;
        if(bell!=null && !bell.isRemoved() && !bell.released())dir=bell.getPosition(partial).subtract(Vec3.atCenterOf(drive.getBlockPos()));
        drawArm(dir,pose,buffers,light,overlay,drive.telescopic());
    }
    static Vec3 tutorialOffset(DivingBell bell,float partial){
        // PonderLevel.renderEntity interpolates xOld/yOld/zOld. getPosition uses xo/yo/zo,
        // which can remain at the boarding pad in a scripted world.
        return new Vec3(bell.xOld,bell.yOld,bell.zOld).lerp(bell.position(),partial)
            .subtract(Vec3.atBottomCenterOf(bell.anchor()));
    }
    static void tutorialArm(DivingBell bell,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        if(!(bell.level() instanceof PonderLevel) ||
            !(bell.level().getBlockEntity(bell.anchor()) instanceof BellWinch.Drive drive) || !drive.crane())return;
        Vec3 dir=tutorialOffset(bell,partial);
        pose.pushPose();
        pose.translate(-dir.x-.5,-dir.y,-dir.z-.5);
        drawArm(dir,pose,buffers,light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,drive.telescopic());
        pose.popPose();
    }
    static void drawArm(Vec3 dir,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        drawArm(dir,pose,buffers,light,overlay,false);
    }
    static void drawArm(Vec3 dir,PoseStack pose,MultiBufferSource buffers,int light,int overlay,boolean telescopic){
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(-dir.z,dir.x)));
        double extension=Math.clamp(dir.horizontalDistance()-4,0,4);
        int joint=0;
        for(var f:telescopic?SLIDES:ARM){
            if(joint!=f.joint()){
                pose.translate((f.joint()-joint)*extension*.5,0,0);
                joint=f.joint();
            }
            f.face().draw(pose.last(),buffers.getBuffer(RenderType.entityCutoutNoCull(
            BulkheadRenderer.TEXTURES.get(f.material()))),light,overlay,f.material()==7?0xffffba42:-1);
        }
        pose.popPose();
    }
}
