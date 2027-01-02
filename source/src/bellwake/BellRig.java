package bellwake;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static bellwake.BellEquipment.*;

/** Moving attachments live on the cabin. The winch owns their items and saved settings. */
final class BellRig {
    static final int REACH=6, HOSE_RANGE=32;
    static final double FOOT_X=.94,FOOT_Z=.68,STROKE=1.5;
    private final DivingBell bell;
    private final SynchedEntityData data;
    private UUID operator;
    private BlockPos intendedCase,guideCase;
    private int guideTick=-1;
    private int lastStroke,lastFeet,currentStroke,currentFeet;
    private final UUID[] divers=new UUID[2];
    BellRig(DivingBell bell){this.bell=bell;data=bell.getEntityData();}
    private EntityDataAccessor<Integer> port(int i){return i==0?DivingBell.PORT:DivingBell.STARBOARD;}
    int diver(int i){return data.get(port(i));}
    boolean linked(Player p){return diver(0)==p.getId() || diver(1)==p.getId();}
    static DivingBell source(Player p){
        if(p.isPassenger() || Diving.suit(p)==null)return null;
        for(var b:p.level().getEntitiesOfClass(DivingBell.class,p.getBoundingBox().inflate(HOSE_RANGE),
                e->e.isAlive() && e.rig.linked(p) && e.distanceToSqr(p)<=HOSE_RANGE*HOSE_RANGE))return b;
        return null;
    }
    static boolean breathing(Player p){
        var b=source(p);
        return b!=null && b.rig.feeding();
    }
    boolean feeding(){
        var gear=bell.equipment();
        return gear!=null && gear.has(HOSE) && gear.powered() && bell.level().getBlockState(bell.anchor().above()).isAir();
    }
    private void disconnect(int i){
        data.set(port(i),-1);
        divers[i]=null;
    }
    void hose(Player p){
        var gear=bell.equipment();
        if(gear==null || !gear.has(HOSE))return;
        for(int i=0;i<2;i++)if(diver(i)==p.getId()){
            disconnect(i);
            bell.playSound(DiveAudio.PURGE.get(),.5f,1.2f);
            tell(p,"detached");return;
        }
        if(Diving.suit(p)==null){tell(p,"suit");return;}
        if(!feeding()){tell(p,"intake");return;}
        for(int i=0;i<2;i++)if(diver(i)<0){
            var previous=source(p);
            if(previous!=null && previous!=bell)previous.rig.hose(p);
            divers[i]=p.getUUID();
            data.set(port(i),p.getId());
            bell.playSound(DiveAudio.ENGAGE.get(),.6f,1.2f);
            tell(p,"connected");return;
        }
        tell(p,"full");
    }
    private void checkLines(BellEquipment gear){
        for(int i=0;i<2;i++)if(diver(i)>=0){
            if(!(bell.level().getEntity(diver(i)) instanceof Player p) || !p.getUUID().equals(divers[i])){
                disconnect(i);continue;
            }
            if(!gear.has(HOSE) || !p.isAlive() || p.isSpectator() || Diving.suit(p)==null ||
                (p.isPassenger() && p.getVehicle()!=bell) || bell.distanceToSqr(p)>HOSE_RANGE*HOSE_RANGE){
                disconnect(i);
                tell(p,"detached");
                bell.playSound(DiveAudio.PURGE.get(),.6f,1);
            }
        }
    }
    static void tell(Player p,String key){p.displayClientMessage(Component.translatable("bellwake.gear."+key),true);}

    // Positive extension pays out, negative winds in. Distances are in 1/32 block increments.
    int stroke(){return data.get(DivingBell.STROKE);}
    int feet(){return data.get(DivingBell.FEET);}
    float length(float partial){return Mth.lerp(partial,Math.abs(lastStroke),Math.abs(currentStroke))/32f;}
    float foot(int leg,float partial){return Mth.lerp(partial,(lastFeet>>>(8*leg))&255,(currentFeet>>>(8*leg))&255)/32f;}
    void animate(){
        lastStroke=currentStroke;
        lastFeet=currentFeet;
        currentStroke=stroke();
        currentFeet=feet();
    }
    void release(){
        disconnect(0);disconnect(1);
        stow();
    }
    void stow(){
        data.set(DivingBell.STROKE,0);
        data.set(DivingBell.FEET,0);
        operator=null;intendedCase=null;
    }
    private BlockHitResult trace(double length){
        var start=bell.position();
        return bell.level().clip(new ClipContext(start,start.add(0,-length,0),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,bell));
    }
    // Used by the guide and rechecked by the server. A wall or a deck hides the case.
    BlockPos caseBelow(){
        if(bell.cable()<1)return null;
        if(!bell.level().isClientSide)return findCase(REACH);
        if(guideTick!=bell.tickCount){
            guideCase=findCase(REACH);
            guideTick=bell.tickCount;
        }
        return guideCase;
    }
    BlockPos findCase(int range){
        var hit=trace(range+.0001);
        if(hit.getType()!=HitResult.Type.BLOCK)return null;
        var pos=hit.getBlockPos();
        return bell.level().getBlockState(pos).is(Bellwake.FREIGHT.get())
            && bell.level().getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER)?pos:null;
    }
    void launch(Player p,BellEquipment gear){
        if(gear.freight){Salvage.tell(p,"occupied");return;}
        if(!gear.has(LOCKER)){tell(p,"need_locker");return;}
        if(!gear.powered() || stroke()!=0){tell(p,"brake");return;}
        if(!gear.room(1)){tell(p,"packed");return;}
        var target=caseBelow();
        if(target!=null && (!p.mayBuild() || !bell.level().mayInteract(p,target))){Salvage.tell(p,"refused");return;}
        if(!bell.stationary() && (target==null || !bell.holdForCase())){tell(p,"brake");return;}
        intendedCase=target;
        operator=p.getUUID();
        data.set(DivingBell.STROKE,1);
        bell.playSound(DiveAudio.ENGAGE.get(),.8f,.7f);
    }
    private void grab(Player p,BellEquipment gear,Vec3 tip,BlockHitResult hit){
        var level=bell.level();
        boolean removed=false;
        // If someone took the case or blocked the jaws, never mine the block behind it.
        if(intendedCase!=null && (hit.getType()!=HitResult.Type.BLOCK || !intendedCase.equals(hit.getBlockPos())
            || !level.getBlockState(intendedCase).is(Bellwake.FREIGHT.get()))){
            Salvage.tell(p,"align");return;
        }
        // Use the player's normal break path for protection events, tool requirements and drops.
        if(hit.getType()==HitResult.Type.BLOCK && p instanceof ServerPlayer sp && p.mayBuild() && gear.room(1)){
            var pos=hit.getBlockPos();
            var state=level.getBlockState(pos);
            if(state.is(Bellwake.FREIGHT.get())){
                Salvage.hook(sp,bell,gear,pos);
                return;
            }
            if(state.is(BlockTags.create(Bellwake.id("hull_plating"))) && !state.hasBlockEntity()
                && level.mayInteract(p,pos) && state.getDestroySpeed(level,pos)>=0
                && (p.isCreative() || p.hasCorrectToolForDrops(state)))
                removed=sp.gameMode.destroyBlock(pos);
        }
        int moved=0;
        for(var item:level.getEntitiesOfClass(ItemEntity.class,AABB.ofSize(tip,1.6,1.6,1.6))){
            if(!item.isAlive() || item.getTarget()!=null && !item.getTarget().equals(p.getUUID()))continue;
            // The pickup volume can straddle a thin wall or the deck under the jaws.
            var sight=new ClipContext(tip.add(0,.01,0),item.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,bell);
            if(level.clip(sight).getType()==HitResult.Type.BLOCK)continue;
            var stack=item.getItem();
            int before=stack.getCount();
            var left=gear.cargo.addItem(stack.copy());
            if(left.getCount()==before)continue;
            moved+=before-left.getCount();
            if(left.isEmpty())item.discard();else item.setItem(left);
        }
        if(moved>0)p.displayClientMessage(Component.translatable("bellwake.gear.recovered",moved),true);
        else tell(p,removed?"lifted":"miss");
        bell.playSound(DiveAudio.IMPACT.get(),.65f,1.2f);
    }
    private void claw(BellEquipment gear,int speed){
        int old=stroke();
        if(old==0)return;
        if(!gear.has(CLAW) || !gear.has(LOCKER)){stow();return;}
        var rider=bell.getFirstPassenger();
        if(old<0 || !gear.powered() || !(rider instanceof Player pilot) || !pilot.getUUID().equals(operator)
            || pilot.isSpectator() || !pilot.isAlive()){
            int next=Math.min(0,-Math.abs(old)+speed);
            data.set(DivingBell.STROKE,next);
            if(next==0){operator=null;intendedCase=null;bell.playSound(DiveAudio.BRAKE.get(),.5f,1.3f);}
            return;
        }
        Vec3 start=bell.position();
        int next=Math.min(REACH*32,old+speed);
        var hit=trace(next/32.+(next==REACH*32?.0001:0));
        if(next==REACH*32 || hit.getType()==HitResult.Type.BLOCK){
            var tip=hit.getLocation();
            data.set(DivingBell.STROKE,-Math.max(1,(int)Math.round(tip.distanceTo(start)*32)));
            grab(pilot,gear,tip,hit);
        }else data.set(DivingBell.STROKE,next);
    }
    private int floor(){
        int result=0;
        for(int i=0;i<4;i++){
            double x=bell.getX()+((i&1)==0?-FOOT_X:FOOT_X),z=bell.getZ()+((i&2)==0?-FOOT_Z:FOOT_Z);
            double y=bell.getY(),gap=Double.POSITIVE_INFINITY;
            var column=new AABB(x-.13,y-STROKE-.001,z-.13,x+.13,y,z+.13);
            for(var shape:bell.level().getBlockCollisions(bell,column))for(var part:shape.toAabbs())
                if(part.intersects(column))gap=Math.min(gap,y-part.maxY);
            if(gap<0 || gap>STROKE)return 0;
            result|=(int)Math.floor(gap*32)<<8*i;
        }
        return result;
    }
    void tick(BellEquipment gear){
        checkLines(gear);
        int speed=Mth.clamp(Math.round(Math.abs(gear.speed())/8),2,12);
        claw(gear,speed);
        int old=feet(),target=0;
        if(gear.autoLand() && gear.powered() && bell.cable()>.001 && bell.state()!=DivingBell.EMERGENCY
            && (bell.stationary() || bell.descending(gear.speed()))){
            // The collar needs the skids flush with the seal. Keep the feet tucked in on approach.
            var center=bell.blockPosition();
            if(!bell.level().getBlockState(center.below()).is(Bellwake.COLLAR.get())
                && !bell.level().getBlockState(center.below(2)).is(Bellwake.COLLAR.get()))target=floor();
            if(target!=0 && bell.descending(gear.speed()))bell.land();
        }
        int next=0;
        for(int i=0;i<32;i+=8){
            int value=(old>>>i)&255, dest=(target>>>i)&255;
            next|=(value+Mth.clamp(dest-value,-speed,speed))<<i;
        }
        if(next!=old){
            data.set(DivingBell.FEET,next);
            if(next==target)bell.playSound(DiveAudio.BRAKE.get(),.55f,.8f);
        }
    }
}
