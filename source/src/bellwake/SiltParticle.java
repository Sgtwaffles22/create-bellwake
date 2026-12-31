package bellwake;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.tags.FluidTags;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class SiltParticle extends TextureSheetParticle {
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent event){
        event.registerSprite(Bellwake.SILT.get(),SiltParticle::new);
        event.registerSprite(Bellwake.LANDING_SILT.get(),SiltParticle::new);
    }
    private final float opacity,spin;
    private SiltParticle(ColorParticleOption color,ClientLevel level,double x,double y,double z,double vx,double vy,double vz){
        super(level,x,y,z);
        // Coarse grains drop quickly while the fine fraction hangs in the water.
        boolean coarse=random.nextFloat()<.30f;
        lifetime=coarse ? 14+random.nextInt(10) : 27+random.nextInt(15);
        friction=coarse?.875f:.897f;
        gravity=coarse?.089f:.035f;
        setSize(.032f,.032f);
        boolean landing=color.getType()==Bellwake.LANDING_SILT.get();
        if(landing){
            // Use the packet's random horizontal heading, spreading a low skirt of grit
            // around the boot while the slower fine dust rises above it.
            double radius=Math.hypot(vx,vz);
            double scale=Math.min(1,.19/Math.max(.001,radius));
            double lift=(coarse?.032:.062)+Math.min(.045,Math.abs(vy)*.4);
            setParticleSpeed(vx*scale,lift,vz*scale);
        }else{
            setParticleSpeed(Math.clamp(vx,-.095,.095),.024+Math.min(.05,Math.abs(vy)),Math.clamp(vz,-.095,.095));
        }
        quadSize=coarse?.028f+random.nextFloat()*.032f:.098f+random.nextFloat()*.106f;
        if(landing)quadSize*=1.35f;
        float tint=.79f+random.nextFloat()*.26f;
        setColor(color.getRed()*tint,color.getGreen()*tint,color.getBlue()*tint);
        opacity=color.getAlpha()*(coarse?.93f:.61f);
        spin=(random.nextFloat()-.5f)*.10f;
        oRoll=roll=random.nextFloat()*6.283185f;
        setAlpha(opacity*.65f);
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    @Override public float getQuadSize(float partial){
        return quadSize*(.51f+.76f*Math.min(1,(age+partial)/(lifetime*.64f)));
    }
    @Override public void tick(){
        super.tick();
        if(!isAlive())return;
        if(!level.getFluidState(BlockPos.containing(x,y,z)).is(FluidTags.WATER)){remove();return;}
        oRoll=roll;
        roll+=spin;
        float life=age/(float)lifetime;
        setAlpha(opacity*Math.min(1f,.65f+age*.17f)*(1-life*life));
    }
}
