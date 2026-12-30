package bellwake;

import java.io.IOException;
import java.util.*;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

/** Project onto the actual visible world after terrain and before items and GUI. */
@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class LampRenderer {
    private static ShaderInstance shader;
    private static TextureTarget scratch;
    private static final HullShadows shadows=new HullShadows();
    private static final LampMaterials materials=new LampMaterials();
    private static int idle;
    @SubscribeEvent public static void load(RegisterShadersEvent event)throws IOException{
        materials.release();
        event.registerShader(new ShaderInstance(event.getResourceProvider(),Bellwake.id("headlamp"),
            DefaultVertexFormat.POSITION),compiled->shader=compiled);
    }
    private static void release(){
        if(scratch!=null)scratch.destroyBuffers();
        scratch=null;materials.release();shadows.release();idle=0;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        if(RenderSystem.isOnRenderThread())release();
        else RenderSystem.recordRenderCall(LampRenderer::release);
    }
    @SubscribeEvent public static void draw(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || shader==null)return;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null)return;
        var camera=event.getCamera();
        Vec3 eye=camera.getPosition();
        List<Player> lights=null;
        for(var p:mc.level.players()){
            if(p.distanceToSqr(eye)>32*32 || !Headlamps.lit(p) || (p!=mc.player && p.isInvisibleTo(mc.player)))continue;
            if(lights==null)lights=new ArrayList<>(4);
            lights.add(p);
        }
        if(lights==null){
            if(scratch!=null && ++idle>120){
                int previous=GlStateManager.getBoundFramebuffer();
                release();
                GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER,previous);
            }
            return;
        }
        idle=0;
        if(lights.size()>1)lights.sort(Comparator.comparingDouble(p->p==camera.getEntity()?-1:p.distanceToSqr(eye)));
        var main=mc.getMainRenderTarget();
        if(main.width<=0 || main.height<=0 || main.getDepthTextureId()<0 ||
                GlStateManager.getBoundFramebuffer()!=main.frameBufferId)return;
        int count=Math.min(HullShadows.SLOTS,lights.size());
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),blend=GL11.glIsEnabled(GL11.GL_BLEND);
        int active=GlStateManager._getActiveTexture();
        try{
            RenderSystem.activeTexture(GL30.GL_TEXTURE0);
            if(scratch==null)scratch=new TextureTarget(main.width,main.height,false,Minecraft.ON_OSX);
            else if(scratch.width!=main.width || scratch.height!=main.height)
                scratch.resize(main.width,main.height,Minecraft.ON_OSX);
            for(int i=0;i<count;i++){
                var p=lights.get(i);
                boolean pov=p==camera.getEntity() && !camera.isDetached();
                Vec3 origin=pov?eye:p.getEyePosition(partial);
                Vec3 forward=pov?new Vec3(camera.getLookVector()):
                    Vec3.directionFromRotation(p.getViewXRot(partial),Mth.rotLerp(partial,p.yHeadRotO,p.yHeadRot));
                Vector4f grid=pov?new Vector4f(0,0,0,-1):shadows.prepare(i,mc.level,origin);
                var beam=Beam.of(Headlamps.helmet(p));
                shader.safeGetUniform("Beam"+i).set(beam.uniforms(origin.subtract(eye),forward,grid));
            }
            shader.safeGetUniform("Count").set(count);
            shader.safeGetUniform("Underwater").set(camera.getFluidInCamera()==FogType.WATER ? 1 : 0);
            shader.safeGetUniform("InvViewProj").set(new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert());
            // Restore the nearby first-person material only when diving into deep water.
            float fade=camera.getFluidInCamera()==FogType.WATER && !camera.isDetached() &&
                    lights.get(0)==camera.getEntity()
                ? Mth.clamp((float)(mc.level.getSeaLevel()-eye.y-32)/80f,0f,1f) : 0f;
            int fallback=main.getColorTextureId();
            Vector4f grid=fade>0?materials.prepare(mc.level,eye,fade):new Vector4f(0,0,0,0);
            int blocks=fade>0?mc.getModelManager().getAtlas(
                net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).getId():fallback;
            project(main,scratch,shader,shadows.texture(fallback),grid,fade>0?materials.texture():fallback,blocks,
                fade>0?mc.getModelManager().getAtlas(net.minecraft.client.renderer.Sheets.CHEST_SHEET).getId():fallback);
        }finally{
            main.bindWrite(true);
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();
            RenderSystem.activeTexture(active);
        }
    }

    static void project(RenderTarget main,RenderTarget scratch,ShaderInstance shader,int cells,
                        Vector4f grid,int map,int blocks,int chests){
        shader.setSampler("ChestAtlas",chests);
        shader.safeGetUniform("MaterialGrid").set(grid);
        shader.setSampler("MaterialMap",map);
        shader.setSampler("BlockAtlas",blocks);
        shader.setSampler("Scene",main.getColorTextureId());
        shader.setSampler("Depth",main.getDepthTextureId());
        shader.setSampler("Hull",cells);
        scratch.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        var quad=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
        quad.addVertex(-1,-1,0);quad.addVertex(1,-1,0);quad.addVertex(1,1,0);quad.addVertex(-1,1,0);
        shader.apply();
        try{BufferUploader.draw(quad.buildOrThrow());}finally{shader.clear();}
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,scratch.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,main.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0,0,main.width,main.height,0,0,main.width,main.height,
            GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
    }
}
