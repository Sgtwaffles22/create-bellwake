package bellwake;

import bellwake.internal.terracore.WaterColumns;
import bellwake.internal.terracore.LoadedChunks;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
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
    private Water water;
    private int last=-1;
    private int retry;

    /** Relative to the listener. Depth changes the bed gradually, never the event timer. */
    private static final class Water extends ContinuousSound {
        float target;
        Water(){
            super(DiveAudio.WATER.get(),SoundSource.AMBIENT);
            looping=true;
            relative=true;
            attenuation=SoundInstance.Attenuation.NONE;
            volume=.003f;
        }
        void setDepth(int depth){
            target=.18f*Mth.clamp((depth-32)/64f,0,1);
            pitch=1-.2f*Mth.clamp(depth/500f,0,1);
        }
        @Override public void tick(){
            volume=Mth.approach(volume,target,.004f);
            if(volume<=0)stop();
        }
    }
    private void bed(SoundManager manager,int depth){
        if(water!=null && (water.isStopped() || !manager.isActive(water)))water=null;
        if(retry>0)retry--;
        if(depth>32 && water==null && retry==0){
            water=new Water();
            manager.play(water);
            retry=40;
        }
        if(water!=null)water.setDepth(depth);
    }
    private java.util.function.Supplier<net.minecraft.sounds.SoundEvent> offshore(int depth){
        if(depth<40)return DiveAudio.CURRENT;
        int next;
        do{next=random.nextInt(depth<80?4:5);}while(next==last);
        last=next;
        return switch(next){
            case 1 -> DiveAudio.DISTANT;
            case 2 -> DiveAudio.CLICKS;
            case 3 -> DiveAudio.PLUME;
            case 4 -> DiveAudio.RUMBLE;
            default -> DiveAudio.CURRENT;
        };
    }

    void reset(SoundManager manager){
        if(active!=null)manager.stop(active);
        active=null;
        if(water!=null)manager.stop(water);
        water=null;
        retry=0;
        last=-1;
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
            var chunk=LoadedChunks.at(level, pos);
            ocean=WaterColumns.oceanAtSurface(chunk, pos.getX(), pos.getZ(), sea);
            plate=ocean?WreckWater.nearHull(chunk,pos.getX(),pos.getY(),pos.getZ()):null;
        }
        int depth=level.getSeaLevel()-pos.getY();
        bed(manager,ocean?depth:0);
        if(!ocean || (plate==null && depth<24)){
            if(active!=null){manager.stop(active);active=null;}
            clock.reset();
            return;
        }
        var cue=clock.tick(plate!=null);
        if(cue==null)return;
        var event=switch(cue){
            case HULL -> DiveAudio.HULL;
            case CHAIN -> DiveAudio.CHAIN;
            case VENT -> DiveAudio.VENT;
            case CURRENT -> offshore(depth);
        };
        float volume=switch(cue){
            case HULL -> .35f;
            case CHAIN -> .27f;
            case VENT -> .31f;
            case CURRENT -> event==DiveAudio.DISTANT?.32f:event==DiveAudio.CLICKS?.15f:.22f;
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
