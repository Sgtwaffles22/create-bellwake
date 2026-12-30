package bellwake;

import java.util.Comparator;
import java.util.HashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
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
        var lamps=new HashSet<BlockPos>();
        level.players().stream()
            .filter(p->Headlamps.lit(p) && (p==mc.player || (p.distanceToSqr(eye)<=32*32 && !p.isInvisibleTo(mc.player))))
            .sorted(Comparator.comparingDouble(p->p==mc.getCameraEntity()?-1:p.distanceToSqr(eye)))
            .limit(4).forEach(p->{
                BlockPos pos=target(level,p.getEyePosition(),p.getViewVector(1));
                if(pos!=null)lamps.add(pos);
            });
        access.bellwake$lamps().move(engine,lamps);
    }

    static BlockPos target(Level level,Vec3 origin,Vec3 direction){
        // Stop on the near side of walls, slabs, glass and containers. Pass through
        // water and non-solid plants. Do not fetch missing terrain for another diver.
        class Trace {
            BlockPos last;
            Boolean visit(BlockPos p){
                if(level.isOutsideBuildHeight(p) || !level.hasChunkAt(p))return true;
                var state=level.getBlockState(p);
                if(!state.getCollisionShape(level,p).isEmpty() || state.getLightBlock(level,p)>1)return true;
                last=p.immutable();
                return null;
            }
        }
        var trace=new Trace();
        BlockGetter.traverseBlocks(origin,origin.add(direction.scale(4)),trace,Trace::visit,t->false);
        return trace.last;
    }
}
