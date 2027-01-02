package bellwake;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Dry cameras miss vanilla water fog. Trace the near side of the water rather than
 * treating the player as submerged (which would also change sound and breathing). */
@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class OceanView {
    private record View(float start,float end,float depth){}
    // Fog colour, sky and terrain run separately for the same camera.
    private static Camera sampled;
    private static View last;
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre e){sampled=null;}
    private static View view(Camera camera){
        if(camera!=sampled){
            sampled=camera;
            last=sample(camera);
        }
        return last;
    }
    static boolean restricted(){return view(Minecraft.getInstance().gameRenderer.getMainCamera())!=null;}
    private static View sample(Camera camera){
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || camera.getEntity()!=mc.player ||
            camera.getFluidInCamera()!=FogType.NONE || camera.isDetached())return null;
        boolean bell=mc.player.getVehicle() instanceof DivingBell;
        Vec3 eye=camera.getPosition();
        // A dry cabin looking across the surface should keep air and sky fog.
        // The actual sea surface is rendered through colour-only entity glass.
        if(eye.y>mc.level.getSeaLevel()+(bell?-.1:1))return null;
        var center=trace(mc,eye,new Vec3(camera.getLookVector()),bell);
        if(center!=null)return center;
        // Looking at a brass mullion or the horizon must not expose the seabed
        // through the adjacent glass or the lower part of the bell window.
        var plane=camera.getNearPlane();
        for(float side:new float[]{0,-.65f,.65f}){
            var hit=trace(mc,eye,plane.getPointOnPlane(side,bell?-.85f:0).normalize(),bell);
            if(hit!=null)return hit;
        }
        return null;
    }
    private static View trace(Minecraft mc,Vec3 eye,Vec3 look,boolean bell){
        boolean window=false;
        var pos=new BlockPos.MutableBlockPos();
        long previous=Long.MIN_VALUE;
        for(float d=0;d<=24;d+=.25f){
            pos.set(eye.x+d*look.x,eye.y+d*look.y,eye.z+d*look.z);
            if(previous==pos.asLong())continue;
            previous=pos.asLong();
            if(!mc.level.hasChunkAt(pos))break;
            var state=mc.level.getBlockState(pos);
            if(state.is(Bellwake.WINDOW.get()))window=true;
            else if(state.getFluidState().is(FluidTags.WATER)){
                if(!window && !bell)return null;
                float depth=Mth.clamp((mc.level.getSeaLevel()-pos.getY())/250f,0,1);
                return new View(d+1,d+Mth.lerp(depth,15,9),depth);
            }else if(state.canOcclude())break;
        }
        return null;
    }
    @SubscribeEvent public static void distance(ViewportEvent.RenderFog event){
        var v=view(event.getCamera());
        if(v==null || event.getFarPlaneDistance()<=v.end)return;
        event.setNearPlaneDistance(v.start);
        event.setFarPlaneDistance(v.end);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }
    @SubscribeEvent public static void tint(ViewportEvent.ComputeFogColor event){
        var v=view(event.getCamera());
        if(v==null)return;
        event.setRed(Mth.lerp(v.depth,.024f,.005f));
        event.setGreen(Mth.lerp(v.depth,.145f,.035f));
        event.setBlue(Mth.lerp(v.depth,.205f,.055f));
    }
}
