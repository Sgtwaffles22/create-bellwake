package bellwake;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class ExhaleParticle extends TextureSheetParticle {
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event){
        event.registerSprite(Bellwake.EXHALE.get(),ExhaleParticle::new);
    }
    private final double phase,rise;
    private ExhaleParticle(SimpleParticleType type,ClientLevel level,double x,double y,double z,double vx,double vy,double vz){
        super(level,x,y,z);
        setSize(.026f,.026f);
        setParticleSpeed(vx,vy,vz);
        phase=random.nextDouble()*Math.PI*2;
        lifetime=32+random.nextInt(24);
        quadSize=(.022f+random.nextFloat()*.027f)*(vy>.04?1.25f:1f);
        rise=.024+.62*quadSize;
        setAlpha(.58f);
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @Override public float getQuadSize(float partial){
        // Keep a nearby bubble from filling the screen when swimming through the plume.
        double dist=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(x,y,z);
        return quadSize*(float)Math.min(1,dist/.146)*(1+.25f*(age+partial)/lifetime);
    }
    @Override public void tick(){
        xo=x;yo=y;zo=z;
        if(++age>=lifetime){remove();return;}
        BlockPos at=BlockPos.containing(x,y,z);
        var fluid=level.getFluidState(at);
        if(!fluid.is(FluidTags.WATER) || y>=at.getY()+fluid.getHeight(level,at)){remove();return;}
        var flow=fluid.getFlow(level,at);
        double wobble=phase+age*.32;
        xd=.84*xd+.0021*Math.sin(wobble)+.004*flow.x;
        zd=.84*zd+.0017*Math.cos(wobble)+.004*flow.z;
        yd+=.12*(rise-yd)+.0015*flow.y;
        move(xd,yd,zd);
        if(y-yo<.001){remove();return;}
        setAlpha(.87f*Math.min(1,(lifetime-age)/8f));
    }
}
