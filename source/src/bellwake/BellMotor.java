package bellwake;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** A single positional loop per moving line. Listen at the nearer end of the cable. */
final class BellMotor extends ContinuousSound {
    private static final WeakHashMap<DivingBell,WeakReference<BellMotor>> playing=new WeakHashMap<>();
    private final DivingBell bell;

    private BellMotor(DivingBell bell){
        super(DiveAudio.DRIVE.get(),SoundSource.BLOCKS);
        this.bell=bell;
        looping=true;
        volume=.01f;
        follow();
    }
    private boolean follow(){
        var viewer=Minecraft.getInstance().getCameraEntity();
        if(viewer==null || viewer.level()!=bell.level() || bell.isRemoved() || bell.isSilent())return false;
        x=bell.getX();z=bell.getZ();
        double low=bell.getY()+1.7,high=bell.anchor().getY()+.5;
        y=viewer.getEyeY()>(low+high)/2?high:low;
        return viewer.distanceToSqr(x,y,z)<16*16;
    }
    @Override public void tick(){
        if(!follow()){stop();return;}
        if(!bell.running()){
            volume-=.055f;
            if(volume<=0)stop();
            return;
        }
        float rate=Mth.clamp(bell.rpm()/128f,0,1);
        pitch=.74f+.47f*rate+(bell.state()==DivingBell.ASCENDING?.07f:0);
        volume=Math.min(.26f+.12f*rate,volume+.035f);
    }
    static void update(DivingBell bell){
        if(!bell.running() || bell.isSilent())return;
        var manager=Minecraft.getInstance().getSoundManager();
        var ref=playing.get(bell);
        var active=ref==null?null:ref.get();
        if(active!=null && !active.isStopped() && manager.isActive(active))return;
        if(ref!=null && bell.tickCount%10!=0)return;
        var loop=new BellMotor(bell);
        if(!loop.follow())return;
        playing.put(bell,new WeakReference<>(loop));
        manager.play(loop);
    }
}
