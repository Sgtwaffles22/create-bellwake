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
    // Discover emitters from loaded chunks only. Cache positions, never levels or tiles.
    private static final java.util.List<net.minecraft.core.BlockPos> fixtures=new java.util.ArrayList<>();
    private static int refresh;
    static void stationLights(net.minecraft.world.level.Level level,net.minecraft.world.phys.Vec3 eye,Long2IntOpenHashMap lamps){
        if(refresh--<=0){
            fixtures.clear();
            refresh=9;
            int cx=net.minecraft.util.Mth.floor(eye.x)>>4,cz=net.minecraft.util.Mth.floor(eye.z)>>4;
            for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++){
                var chunk=level.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var tile:chunk.getBlockEntities().values())
                    if(tile instanceof IndustrialFloodlight.Fixture && tile.getBlockPos().closerToCenterThan(eye,32))
                        fixtures.add(tile.getBlockPos());
            }
            fixtures.sort(Comparator.comparingDouble(p->p.distToCenterSqr(eye)));
        }
        int budget=12;
        for(var pos:fixtures){
            if(!level.hasChunkAt(pos))continue;
            var s=level.getBlockState(pos);
            if(!s.is(Bellwake.FLOOD.get()) || !s.getValue(IndustrialFloodlight.LIT))continue;
            var face=s.getValue(IndustrialFloodlight.HORIZONTAL_FACING);
            int mode=s.getValue(IndustrialFloodlight.AIM);
            if(mode==3)continue;
            var f=net.minecraft.world.phys.Vec3.atLowerCornerOf(face.getNormal());
            var aim=f.add(0,mode==1?-.65:mode==2?.65:0,0).normalize();
            (mode==0?Beam.SEARCH:Beam.FLOOD).cast(level,pos.getCenter().add(f.scale(.51)),aim,lamps);
            if(--budget==0)break;
        }
    }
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
        // Search only nearby loaded sections. Headlamp and cabin beams share one light pass.
        for(var bell:level.getEntitiesOfClass(DivingBell.class,net.minecraft.world.phys.AABB.ofSize(eye,72,72,72))){
            var gear=bell.equipment();
            if(gear==null && !bell.released())continue;
            if(gear==null?(bell.rescue.mask()&(1<<BellEquipment.BLACKOUT))!=0:gear.red()){
                long pos=bell.blockPosition().above().asLong();
                lamps.put(pos,Math.max(6,lamps.get(pos)));
            }
            if(gear==null || !gear.lit())continue;
            for(int sign:new int[]{-1,1}){
                var origin=bell.position().add(.96*sign,1.69,.96);
                var aim=new net.minecraft.world.phys.Vec3(.40*sign,-.74,.86).normalize();
                Beam.SEARCH.cast(level,origin,aim,lamps);
            }
        }
        stationLights(level,eye,lamps);
        access.bellwake$lamps().move(engine,lamps);
    }
}
