package bellwake;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.material.FogType;

/** Local environmental audio. No packets, new blocks, or requests to generate terrain. */
final class OceanAudio {
    private final Random random=new Random();
    private final AmbientClock clock=new AmbientClock(random);
    private LocalPlayer viewer;
    private SoundInstance active;
    private BlockPos plate;
    private int scan;
    private boolean ocean;

    void reset(SoundManager manager){
        if(active!=null)manager.stop(active);
        active=null;
        viewer=null;
        plate=null;
        ocean=false;
        scan=0;
        clock.reset();
    }

    void tick(Minecraft mc, boolean alarm){
        var p=mc.player;
        var level=mc.level;
        var camera=mc.gameRenderer.getMainCamera();
        var manager=mc.getSoundManager();
        if(viewer!=null && viewer!=p)reset(manager);
        if(p==null || level==null || !p.isAlive() || p.isSpectator() || alarm ||
                camera.getEntity()!=p || camera.getFluidInCamera()!=FogType.WATER ||
                !p.isUnderWater() || camera.getPosition().y>level.getSeaLevel()-4){
            if(viewer!=null)reset(manager);
            return;
        }
        viewer=p;
        BlockPos pos=camera.getBlockPosition();
        if(scan--<=0){
            scan=19;
            int sea=level.getSeaLevel();
            var chunk=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
            ocean=chunk!=null && chunk.getNoiseBiome(pos.getX()>>2,(sea-1)>>2,pos.getZ()>>2)
                    .is(BiomeTags.IS_OCEAN);
            plate=ocean?WreckWater.nearHull(chunk,pos.getX(),pos.getY(),pos.getZ()):null;
        }
        if(!ocean || (plate==null && level.getSeaLevel()-pos.getY()<24)){
            clock.reset();
            return;
        }
        var cue=clock.tick(plate!=null);
        if(cue==null)return;
        var event=switch(cue){
            case HULL -> DiveAudio.HULL;
            case CHAIN -> DiveAudio.CHAIN;
            case VENT -> DiveAudio.VENT;
            case CURRENT -> DiveAudio.CURRENT;
        };
        float volume=switch(cue){
            case HULL -> .35f;
            case CHAIN -> .27f;
            case VENT -> .31f;
            case CURRENT -> .22f;
        };
        boolean local=plate==null;
        var point=local?BlockPos.ZERO:plate;
        active=new SimpleSoundInstance(event.get().getLocation(),SoundSource.AMBIENT,volume,
            .91f+random.nextFloat()*.16f,SoundInstance.createUnseededRandom(),false,0,
            local?SoundInstance.Attenuation.NONE:SoundInstance.Attenuation.LINEAR,
            local?0:point.getX()+.5,local?0:point.getY()+.5,local?0:point.getZ()+.5,local);
        manager.play(active);
    }
}
