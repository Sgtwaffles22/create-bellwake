package bellwake;

import java.util.Comparator;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.LightLayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Feed the normal Minecraft block-light engine. Never place a block or change a fluid. */
@EventBusSubscriber(modid="bellwake",value=Dist.CLIENT)
public final class LampRenderer {
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(level==null || mc.player==null || mc.isPaused())return;
        var engine=level.getLightEngine().getLayerListener(LightLayer.BLOCK);
        if(!(engine instanceof LampLight.Access access))return;
        var eye=mc.gameRenderer.getMainCamera().getPosition();
        var lamps=new Long2IntOpenHashMap();
        level.players().stream()
            .filter(p->Headlamps.lit(p) && (p==mc.player || (p.distanceToSqr(eye)<=32*32 && !p.isInvisibleTo(mc.player))))
            .sorted(Comparator.comparingDouble(p->p==mc.getCameraEntity()?-1:p.distanceToSqr(eye)))
            .limit(4).forEach(p->Beam.of(Headlamps.helmet(p))
                .cast(level,p.getEyePosition(),p.getViewVector(1),lamps));
        access.bellwake$lamps().move(engine,lamps);
    }
}
