package bellwake;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Both camera views and the motor share a continuous shaft angle and clutch. */
public final class DrillDrive {
    private static final Map<Player,DrillDrive> ACTIVE=new IdentityHashMap<>();
    private int pressure,grace;
    private float oldPower,power,phase,rate;
    private Motor motor;
    private boolean starved;
    private int retryDelay;

    // One private pressure cough per failed trigger pull, even when attack is held.
    boolean stall(boolean emptyTrigger){
        if(retryDelay>0)retryDelay--;
        boolean fire=emptyTrigger && !starved && retryDelay==0;
        starved=emptyTrigger;
        if(fire)retryDelay=30;
        return fire;
    }
    private static boolean emptyTrigger(Minecraft mc,Player p){
        return !p.isCreative() && mc.screen==null && mc.options.keyAttack.isDown()
            && mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK
            && PneumaticDrill.submerged(p) && Diving.suit(p)!=null
            && p.level().getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
            && Diving.air(Diving.suppliedTanks(p))==0;
    }

    private static boolean held(Player p){
        return !p.isRemoved() && p.isAlive() && !p.isSpectator()
            && p.getMainHandItem().getItem() instanceof PneumaticDrill;
    }
    private static boolean working(Minecraft mc,Player p){
        if(!PneumaticDrill.submerged(p))return false;
        // Other divers' inventories and block-breaking targets are private.
        if(p!=mc.player)return p.swinging && p.swingingArm==InteractionHand.MAIN_HAND;
        if(mc.gameMode==null || mc.screen!=null || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType()!=HitResult.Type.BLOCK)return false;
        if(!mc.gameMode.isDestroying() && !(p.isCreative() && mc.options.keyAttack.isDown()))return false;
        return PneumaticDrill.ready(p,p.level().getBlockState(hit.getBlockPos()));
    }

    void advance(boolean working){
        if(working)grace=2;
        else if(grace>0)grace--;
        pressure=Mth.clamp(pressure+(working || grace>0?1:-1),0,8);
        oldPower=power;
        power=Mechanism.smooth(pressure,0,8);
        phase=(phase+rate)%Mechanism.TAU;
        rate=.065f+power*1.30f;
    }
    static float load(Player p,float partial){
        var drive=ACTIVE.get(p);
        return drive==null?0:Mth.lerp(partial,drive.oldPower,drive.power);
    }
    static float rotation(Player p,float partial){
        var drive=ACTIVE.get(p);
        return drive==null?0:drive.phase+drive.rate*partial;
    }
    private static void cue(Player p,SoundEvent sound,float volume){
        if(!p.isSilent())p.level().playLocalSound(p.getX(),p.getEyeY()-.4,p.getZ(),sound,
            SoundSource.PLAYERS,volume,1,false);
    }
    private void stopMotor(){
        if(motor!=null)motor.halt();
        motor=null;
    }
    static void update(Minecraft mc){
        ACTIVE.entrySet().removeIf(entry->{
            var p=entry.getKey();
            if(mc.level!=null && mc.player!=null && p.level()==mc.level && held(p)
                    && p.distanceToSqr(mc.player)<=32*32)return false;
            entry.getValue().stopMotor();
            return true;
        });
        if(mc.level==null || mc.player==null)return;
        for(var p:mc.level.players()){
            if(!held(p) || p.distanceToSqr(mc.player)>32*32)continue;
            var drive=ACTIVE.computeIfAbsent(p,k->{
                if(k==mc.player)cue(k,DiveAudio.DRILL_LOCK.get(),.46f);
                return new DrillDrive();
            });
            if(p==mc.player && drive.stall(emptyTrigger(mc,p)) && !p.isSilent())
                HelmetAudio.play(mc.getSoundManager(),DiveAudio.DRILL_STALL.get(),.28f,1);
            int before=drive.pressure;
            drive.advance(working(mc,p));
            if(before==0 && drive.pressure>0)cue(p,DiveAudio.DRILL_START.get(),.48f);
            if(before>0 && drive.pressure==before-1 && before>=3)
                cue(p,DiveAudio.DRILL_BRAKE.get(),.44f);
            if(drive.pressure<8 || p.isSilent())drive.stopMotor();
            else if(drive.motor==null || drive.motor.isStopped()){
                drive.motor=new Motor(p);
                mc.getSoundManager().play(drive.motor);
            }
        }
    }

    private static final class Motor extends ContinuousSound {
        private final Player diver;
        Motor(Player p){
            super(DiveAudio.DRILL_RUN.get(),SoundSource.PLAYERS);
            diver=p;
            looping=true;
            volume=.36f;
            tick();
        }
        void halt(){stop();}
        @Override public void tick(){
            if(!held(diver) || diver.isSilent() || !PneumaticDrill.submerged(diver)){stop();return;}
            x=diver.getX();y=diver.getEyeY()-.4;z=diver.getZ();
        }
    }

    /** Keep the arm planted during mining instead of swinging the auger overhead. */
    public static void brace(PlayerModel<?> model,Player p,float walk,float amount,float age,float pitch){
        if(p.isSpectator())return;
        for(var hand:InteractionHand.values()){
            if(!(p.getItemInHand(hand).getItem() instanceof PneumaticDrill))continue;
            var arm=hand==InteractionHand.MAIN_HAND?p.getMainArm():p.getMainArm().getOpposite();
            boolean left=arm==HumanoidArm.LEFT;
            var joint=left?model.leftArm:model.rightArm;
            float power=hand==InteractionHand.MAIN_HAND?load(p,Mth.clamp(age-p.tickCount,0,1)):0;
            float step=Mth.cos(walk*Dredgeback.GAIT)*Mth.clamp(amount*3,0,1)*(left?1:-1);
            float aim=Mth.clamp(pitch,-75,75)*Mth.DEG_TO_RAD;
            // The spindle follows the forearm. Match the Dredgeback's 79 degree
            // carry angle, then raise the whole assembly at the shoulder to aim.
            float carry=(-11+9*step)*Mth.DEG_TO_RAD;
            float lift=Mth.lerp(power,carry,aim-Mth.HALF_PI);
            // Sneaking lowers both the shoulder and the player render origin.
            joint.xRot=model.crouching?Math.min(lift,-42*Mth.DEG_TO_RAD):lift;
            joint.zRot=(left?-1:1)*7*Mth.DEG_TO_RAD*(1-power);
            joint.yRot=(left?1:-1)*.09f*power;
            (left?model.leftSleeve:model.rightSleeve).copyFrom(joint);
        }
    }
}
