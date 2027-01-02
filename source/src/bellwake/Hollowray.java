package bellwake;

import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A pelagic hunter. The broad fins flex around the smaller rigid body which handles collisions.
 * Its charge is a committed line, never a homing attack. */
public final class Hollowray extends WaterAnimal {
    static final int DEPTH=1000;
    static final int GLIDE=0, LISTEN=1, FLARE=2, DIVE=3, RETREAT=4;
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"bellwake");
    static final Supplier<EntityType<Hollowray>> TYPE=TYPES.register("hollowray",()->
        EntityType.Builder.of(Hollowray::new,MobCategory.WATER_CREATURE).sized(4.4f,1.75f)
            .eyeHeight(.94f).clientTrackingRange(10).updateInterval(2).build("bellwake:hollowray"));
    private static final EntityDataAccessor<Integer> PHASE=SynchedEntityData.defineId(Hollowray.class,EntityDataSerializers.INT);
    private Vec3 heading=Vec3.ZERO,goal=Vec3.ZERO;
    private int rethink,phaseTicks,rest=90,callAfter=120;
    float fold,lastFold,warning,lastWarning;
    private Hollowray(EntityType<? extends Hollowray> type,Level level){
        super(type,level);
        xpReward=18;
        setNoGravity(true);
    }
    static void register(IEventBus bus){
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),createMobAttributes()
            .add(Attributes.MAX_HEALTH,96).add(Attributes.ARMOR,5).add(Attributes.ATTACK_DAMAGE,8)
            .add(Attributes.MOVEMENT_SPEED,.2).add(Attributes.FOLLOW_RANGE,96)
            .add(Attributes.KNOCKBACK_RESISTANCE,.86).build()));
        bus.addListener((RegisterSpawnPlacementsEvent e)->e.register(TYPE.get(),SpawnPlacementTypes.IN_WATER,
            Heightmap.Types.OCEAN_FLOOR_WG,Hollowray::canSpawn,RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){
        super.defineSynchedData(data);data.define(PHASE,GLIDE);
    }
    int phase(){return entityData.get(PHASE);}
    void phase(int value,int ticks){entityData.set(PHASE,value);phaseTicks=ticks;}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(5,2,5);}
    @Override protected boolean shouldDespawnInPeaceful(){return true;}
    @Override public int getMaxSpawnClusterSize(){return 1;}
    static boolean submerged(LevelReader l,BlockPos p){
        return l.getSeaLevel()-p.getY()>DEPTH+2 && !l.isOutsideBuildHeight(p) && l.hasChunkAt(p)
            && l.getFluidState(p).is(FluidTags.WATER) && l.getFluidState(p.above()).is(FluidTags.WATER);
    }
    static boolean canSpawn(EntityType<Hollowray> type,ServerLevelAccessor l,MobSpawnType reason,
                             BlockPos p,RandomSource random){
        if(l.getDifficulty()==Difficulty.PEACEFUL || !submerged(l,p))return false;
        if(reason!=MobSpawnType.NATURAL && reason!=MobSpawnType.CHUNK_GENERATION)return true;
        // The surface check excludes isolated pools in the deep stone and Nether.
        if(!l.getFluidState(p.atY(l.getSeaLevel()-1)).is(FluidTags.WATER))return false;
        for(int x=-4;x<=4;x+=4)for(int z=-4;z<=4;z+=4){
            var q=p.offset(x,0,z);
            if(!submerged(l,q) || !l.getFluidState(q.below(2)).is(FluidTags.WATER)
               || !l.getFluidState(q.above(4)).is(FluidTags.WATER))return false;
        }
        return true;
    }
    @Override public boolean checkSpawnRules(LevelAccessor l,MobSpawnType reason){return submerged(l,blockPosition());}
    /** Ordinary surface-water spawn attempts seldom reach this band. Try near active divers
     * in entity-ticking, already loaded water, following the NeoForge spawn hooks. */
    static boolean approach(ServerLevel l,ServerPlayer player){
        var random=l.random;
        for(int attempt=0;attempt<12;attempt++){
            double angle=random.nextDouble()*Math.PI*2,r=38+random.nextInt(20);
            var p=BlockPos.containing(player.getX()+r*Math.cos(angle),
                Math.min(l.getSeaLevel()-DEPTH-7,player.getY()+6+random.nextInt(11)),player.getZ()+r*Math.sin(angle));
            if(!l.isPositionEntityTicking(p) || !l.getWorldBorder().isWithinBounds(p)
                || l.players().stream().anyMatch(other->p.closerToCenterThan(other.position(),28))
                || !SpawnPlacements.checkSpawnRules(TYPE.get(),l,MobSpawnType.NATURAL,p,random))continue;
            var ray=TYPE.get().create(l);
            if(ray==null)return false;
            ray.moveTo(p,(float)Math.toDegrees(angle)+90,0);
            if(!l.noCollision(ray) || !EventHooks.checkSpawnPosition(ray,l,MobSpawnType.NATURAL))continue;
            EventHooks.finalizeMobSpawn(ray,l,l.getCurrentDifficultyAt(p),MobSpawnType.NATURAL,null);
            if(ray.isSpawnCancelled() || !l.addFreshEntity(ray))return false;
            ray.call(l,.83f);
            ray.goal=player.position().add(0,5,0);
            ray.rethink=80;
            var sign=player.getEyePosition().lerp(p.getCenter(),.3);
            if(l.hasChunkAt(BlockPos.containing(sign)) && l.getFluidState(BlockPos.containing(sign)).is(FluidTags.WATER))
                l.sendParticles(ParticleTypes.BUBBLE,sign.x,sign.y,sign.z,21,1.5,.48,1.5,.016);
            return true;
        }
        return false;
    }
    private void call(ServerLevel l,float tone){
        l.playSound(null,blockPosition(),DiveAudio.RAY.get(),SoundSource.HOSTILE,.99f,tone);
        callAfter=240+random.nextInt(260);
    }
    private boolean open(ServerLevel l,Vec3 step){
        var to=position().add(step);
        var q=BlockPos.containing(to);
        return submerged(l,q) && l.getWorldBorder().isWithinBounds(q)
            && l.hasChunksAt(q.offset(-3,0,-3),q.offset(3,2,3))
            && l.noCollision(this,getBoundingBox().move(step));
    }
    private void drift(ServerLevel l){
        for(int i=0;i<8;i++){
            double a=random.nextDouble()*Math.PI*2;
            Vec3 v=new Vec3(Math.sin(a),random.nextDouble()*.66-.30,Math.cos(a)).normalize();
            if(!open(l,v.scale(4)))continue;
            goal=position().add(v.scale(19));
            rethink=50+random.nextInt(90);
            return;
        }
        goal=position().add(0,3,0);rethink=15;
    }
    private void peel(ServerLevel l){
        rest=220;
        phase(RETREAT,72);
        drift(l);
        rethink=72;
    }
    private void seek(ServerLevel l){
        var noise=DeepSounds.strongest(l,position());
        if(noise==null){
            phase(GLIDE,0);
            drift(l);
            return;
        }
        phase(LISTEN,0);
        var focus=noise.at().getCenter();
        var delta=focus.subtract(position());
        double distance=delta.length();
        rethink=14;
        if(distance>19){
            goal=focus;
            if(callAfter<=0)call(l,.76f);
            return;
        }
        boolean liveTarget=noise.kind()==DeepSounds.Kind.SONAR;
        if(!liveTarget)for(var p:l.players()){
            if(!p.isAlive() || p.isSpectator() || p.isCreative() || p.distanceToSqr(focus)>16)continue;
            if(p.getVehicle() instanceof DivingBell || p.isInWater() && Headlamps.lit(p)){liveTarget=true;break;}
        }
        if(liveTarget && rest<=0 && distance>=5 && distance<=16){
            // Commit the bearing now. A diver can dodge during the entire warning.
            heading=delta.normalize();goal=focus;phase(FLARE,33);
            call(l,1.24f);return;
        }
        // Cross a pool of light, then orbit it, leaving the steel shell intact.
        Vec3 radial=new Vec3(-delta.x,0,-delta.z).normalize();
        var tangent=new Vec3(radial.z,0,-radial.x);
        goal=focus.add(radial.scale(6.5)).add(tangent.scale(10)).add(0,1.5+Math.sin(tickCount*.05),0);
    }
    private void strike(ServerLevel l){
        if(phase()!=DIVE)return;
        var nose=getEyePosition().add(heading.scale(1.95));
        var area=AABB.ofSize(nose,3.4,2.65,3.4);
        for(var p:l.getEntitiesOfClass(Player.class,area)){
            if(p.isCreative() || p.isSpectator() || !p.isAlive() || p.isPassenger() || !p.isInWater()
                || !hasLineOfSight(p))continue;
            if(p.hurt(damageSources().mobAttack(this),(float)getAttributeValue(Attributes.ATTACK_DAMAGE)))
                p.knockback(.7,-heading.x,-heading.z);
            peel(l);
            return;
        }
        for(var bell:l.getEntitiesOfClass(DivingBell.class,area)){
            if(!hasLineOfSight(bell))continue;
            bell.playSound(DiveAudio.STEEL_STRAIN.get(),.85f,.65f);
            peel(l);
            return;
        }
    }
    @Override protected void customServerAiStep(){
        if(!(level() instanceof ServerLevel l))return;
        rest--;callAfter--;
        if(phaseTicks>0 && --phaseTicks==0){
            if(phase()==FLARE)phase(DIVE,27);
            else if(phase()==DIVE)peel(l);
            else {phase(GLIDE,0);rethink=0;}
        }
        if(phase()!=FLARE && phase()!=DIVE && phase()!=RETREAT && --rethink<=0)seek(l);
        double speed=switch(phase()){
            case LISTEN -> .205;
            case FLARE -> .025;
            case DIVE -> .86;
            case RETREAT -> .29;
            default -> .135;
        };
        if(phase()!=FLARE && phase()!=DIVE){
            Vec3 desired=goal.subtract(position()).normalize();
            heading=heading.lengthSqr()<.001?desired:heading.lerp(desired,.14).normalize();
        }
        var direction=heading.scale(speed);
        if(!open(l,direction) || (phase()!=DIVE && phase()!=FLARE && tickCount%5==0 && !open(l,heading.scale(3)))){
            if(phase()==DIVE || phase()==FLARE)peel(l);
            else {drift(l);rethink=24;}
            heading=goal.subtract(position()).normalize();
            direction=Vec3.ZERO;
        }
        setDeltaMovement(direction);
        float target=(float)Math.toDegrees(Math.atan2(-heading.x,heading.z));
        setYRot(Mth.approachDegrees(getYRot(),target,phase()==FLARE?12:7));
        setXRot(Mth.approachDegrees(getXRot(),(float)Math.toDegrees(-Math.asin(Mth.clamp(heading.y,-1,1))),4));
        yBodyRot=yHeadRot=getYRot();
        if(phase()==FLARE || phase()==DIVE || tickCount%11==0){
            var trail=position().subtract(heading.scale(2)).add(0,.8,0);
            l.sendParticles(ParticleTypes.BUBBLE,trail.x,trail.y,trail.z,phase()==DIVE?6:2,.53,.15,.53,.018);
        }
        strike(l);
    }
    @Override public void travel(Vec3 input){
        if(isEffectiveAi() && isInWater()){
            move(MoverType.SELF,getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(.94));
        }else super.travel(input);
    }
    @Override public void tick(){
        super.tick();
        if(level().isClientSide){
            lastFold=fold;lastWarning=warning;
            fold=Mth.approach(fold,phase()==DIVE?1:phase()==FLARE?.45f:0,.064f);
            warning=Mth.approach(warning,phase()==FLARE || phase()==DIVE?1:0,.10f);
        }
        if(!level().isClientSide && isAlive() && (level().getSeaLevel()-getY()<=DEPTH+1.75
           || tickCount>6 && !isInWater()))discard();
    }
}
