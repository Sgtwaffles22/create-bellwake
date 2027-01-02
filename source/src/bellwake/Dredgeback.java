package bellwake;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A heavy, neutral seabed diver. Only the server makes combat decisions. */
public final class Dredgeback extends PathfinderMob {
    // The authored rig is 72 pixels high. Scale it around the soles, independently of the held tool.
    static final float HEIGHT=2.7f, MODEL_SCALE=HEIGHT/4.5f;
    private static final int WATER_BLOCKS=(int)Math.ceil(HEIGHT);
    private static final double DRILL_HEIGHT=1.35*MODEL_SCALE, DRILL_REACH=2.0*MODEL_SCALE;
    private static final double DRILL_RADIUS=.43*MODEL_SCALE;
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"bellwake");
    static final Supplier<EntityType<Dredgeback>> TYPE=TYPES.register("dredgeback",() ->
        EntityType.Builder.of(Dredgeback::new,MobCategory.WATER_CREATURE).sized(2.55f*MODEL_SCALE,HEIGHT)
            .eyeHeight(3.6f*MODEL_SCALE).clientTrackingRange(10).build("bellwake:dredgeback"));
    static final int WINDUP=16, RECOVERY=12;
    private static final EntityDataAccessor<Long> DRILL_START=
        SynchedEntityData.defineId(Dredgeback.class,EntityDataSerializers.LONG);
    private int calmAt;
    private WreckPatrol patrol;
    private ListenGoal listen;

    @Override protected void defineSynchedData(SynchedEntityData.Builder data){
        super.defineSynchedData(data);
        data.define(DRILL_START,-1L);
    }
    float drillTime(float partial){
        long start=entityData.get(DRILL_START);
        return start<0?-1:level().getGameTime()-start+partial;
    }

    static void register(IEventBus bus){
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),createMobAttributes()
            .add(Attributes.MAX_HEALTH,64).add(Attributes.ARMOR,10)
            .add(Attributes.ATTACK_DAMAGE,8).add(Attributes.MOVEMENT_SPEED,.22)
            .add(Attributes.FOLLOW_RANGE,24).add(Attributes.KNOCKBACK_RESISTANCE,.85)
            .add(Attributes.STEP_HEIGHT,1.1).build()));
        // IN_WATER requires water below the feet, which excludes the seabed.
        bus.addListener((RegisterSpawnPlacementsEvent e)->e.register(TYPE.get(),
            SpawnPlacementTypes.NO_RESTRICTIONS,Heightmap.Types.OCEAN_FLOOR_WG,
            Dredgeback::canSpawn,RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,Dredgeback::mined);
    }
    private Dredgeback(EntityType<? extends Dredgeback> type,Level level){
        super(type,level);
        setPathfindingMalus(PathType.WATER,0);
        setPathfindingMalus(PathType.WATER_BORDER,0);
        xpReward=12;
    }
    static boolean floor(LevelReader l,BlockPos pos){
        var below=pos.below();
        return l.getFluidState(pos).is(FluidTags.WATER) &&
            l.getBlockState(below).isFaceSturdy(l,below,Direction.UP);
    }
    public static boolean canSpawn(EntityType<Dredgeback> type,ServerLevelAccessor l,MobSpawnType reason,
                                   BlockPos pos,RandomSource random){
        if(pos.getY()>l.getSeaLevel()-6 || !floor(l,pos) || !submerged(l,pos))return false;
        if(reason!=MobSpawnType.NATURAL && reason!=MobSpawnType.CHUNK_GENERATION)return true;
        return l instanceof ServerLevel level && WreckPatrol.nearby(level,pos)!=null;
    }
    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,
                                                   MobSpawnType reason,SpawnGroupData group){
        var data=super.finalizeSpawn(level,difficulty,reason,group);
        if(level instanceof ServerLevel server)patrol.assign(WreckPatrol.nearby(server,blockPosition()));
        return data;
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(patrol!=null)patrol.save(tag);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(patrol!=null)patrol.load(tag);
    }
    static boolean submerged(LevelReader level,BlockPos pos){
        for(int i=1;i<WATER_BLOCKS;i++)if(!level.getFluidState(pos.above(i)).is(FluidTags.WATER))return false;
        return true;
    }
    @Override public boolean checkSpawnObstruction(LevelReader l){
        return l.isUnobstructed(this) && l.noBlockCollision(this,getBoundingBox());
    }
    @Override public int getMaxSpawnClusterSize(){return 1;}
    @Override protected boolean isAffectedByFluids(){return false;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType type){return false;}
    @Override protected SoundEvent getHurtSound(DamageSource damage){return SoundEvents.IRON_GOLEM_HURT;}
    @Override protected SoundEvent getDeathSound(){return SoundEvents.IRON_GOLEM_DEATH;}
    @Override public SoundSource getSoundSource(){return SoundSource.NEUTRAL;}
    @Override protected void playStepSound(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
        // Submerged steps are played on the animated footfall below.
        if(!isInWater())playSound(DiveAudio.DIVER_STEP.get(),.85f,.98f);
    }

    // Stagger divers using the shared world clock. One out of seven idle breaths becomes
    // a long call. Keep the attack warning clear and never start two calls together.
    private static final int BREATH_TICKS=84, EXHALE=30;
    private void vocalize(long clock){
        if(isSilent() || !isUnderWater() || entityData.get(DRILL_START)>=0)return;
        boolean call=!isAggressive() && clock/BREATH_TICKS%7==0;
        var sound=call?DiveAudio.DIVER_GROAN:DiveAudio.DIVER_BREATH;
        level().playSound(null,this,sound.get(),getSoundSource(),call?.88f:.55f,
            (call?.9f:.96f)+random.nextFloat()*.08f);
    }

    private int lastStep,nextClank;
    static final float GAIT=.82f;
    @Override public void aiStep(){
        super.aiStep();
        if(!isAlive() || !isInWater())return;
        long clock=level().getGameTime()+37L*getId();
        int breath=(int)(clock%BREATH_TICKS);
        if(!level().isClientSide){
            if(breath==0)vocalize(clock);
            return;
        }
        double yaw=Math.toRadians(yBodyRot);
        double c=Math.cos(yaw),s=Math.sin(yaw);
        if(breath>=EXHALE && breath<EXHALE+6 && isUnderWater()){
            double valve=(clock/BREATH_TICKS%2==0?.385:-.385)*MODEL_SCALE;
            double back=.775*MODEL_SCALE;
            level().addParticle(ParticleTypes.BUBBLE,getX()+c*valve+back*s,getY()+4.48*MODEL_SCALE,
                getZ()+s*valve-back*c,0,.04,0);
        }
        int step=(int)Math.floor(walkAnimation.position()*GAIT/Math.PI);
        if(step==lastStep)return;
        lastStep=step;
        if(!onGround())return;
        double side=(step%2==0?.56:-.56)*MODEL_SCALE;
        double toe=.35*MODEL_SCALE;
        double x=getX()+c*side-s*toe,z=getZ()+s*side+c*toe;
        var bed=level().getBlockState(BlockPos.containing(x,getY()-.08,z));
        if(bed.isAir() || bed.liquid())return;
        if(!isSilent() && tickCount>=nextClank && entityData.get(DRILL_START)<0){
            level().playLocalSound(x,getY()+.1,z,DiveAudio.DIVER_STEP.get(),getSoundSource(),
                .86f,.92f+random.nextFloat()*.1f,false);
            nextClank=tickCount+8;
        }
        var silt=ColorParticleOption.create(Bellwake.SILT.get(),Sediment.tint(bed));
        for(int i=0;i<12;i++)
            level().addParticle(silt,x,getY()+.09,z,random.triangle(0,.09),.025+random.nextDouble()*.05,
                random.triangle(0,.09));
    }

    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new DrillGoal());
        patrol=new WreckPatrol(this);
        listen=new ListenGoal();
        goalSelector.addGoal(2,listen);
        goalSelector.addGoal(3,patrol);
        // Existing free-roaming divers and manual spawns away from ships.
        goalSelector.addGoal(4,new RandomStrollGoal(this,.72,38,false){
            @Override protected Vec3 getPosition(){
                if(patrol.assigned())return null;
                var level=mob.level();
                var pos=mob.blockPosition();
                for(int i=0;i<12;i++){
                    var p=pos.offset(random.nextInt(17)-8,3,random.nextInt(17)-8);
                    if(!level.hasChunkAt(p))continue;
                    for(int j=0;j<8;j++,p=p.below()){
                        if(!floor(level,p))continue;
                        var point=Vec3.atBottomCenterOf(p);
                        if(submerged(level,p)
                            && level.noBlockCollision(mob,mob.getBoundingBox().move(point.subtract(mob.position()))))
                            return point;
                        break;
                    }
                }
                return null;
            }
        });
        goalSelector.addGoal(5,new RandomLookAroundGoal(this));
    }

    boolean investigate(BlockPos bed){
        if(!isAlive() || isNoAi() || !isInWater() || getTarget()!=null || !patrol.inRange(bed))return false;
        listen.bed=bed.immutable();
        listen.until=tickCount+DredgebackCall.SECONDS*20;
        listen.retryAt=0;
        return true;
    }

    /** Combat takes priority. Once the signal fades the usual patrol rejoins its nearest segment. */
    private final class ListenGoal extends Goal {
        private BlockPos bed;
        private int until,retryAt;
        ListenGoal(){setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){
            return bed!=null && tickCount<until && getTarget()==null && isInWater()
                && level().hasChunkAt(bed) && patrol.inRange(bed);
        }
        @Override public void stop(){
            getNavigation().stop();
            bed=null;
        }
        @Override public void tick(){
            var point=Vec3.atBottomCenterOf(bed);
            getLookControl().setLookAt(point.x,point.y+1.5,point.z);
            var nav=getNavigation();
            if(distanceToSqr(point)<=6.25){
                nav.stop();
            }else if(tickCount>=retryAt && (retryAt==0 || nav.isDone())){
                retryAt=tickCount+30;
                nav.moveTo(nav.createPath(bed,1),1.05);
            }
        }
    }

    private static void mined(BlockDropsEvent event){
        if(!(event.getBreaker() instanceof Player player) || player.isCreative() || player.isSpectator()
            || !player.isUnderWater() || !event.getState().is(BlockTags.MINEABLE_WITH_PICKAXE))return;
        var center=event.getPos().getCenter();
        for(var mob:event.getLevel().getEntitiesOfClass(Dredgeback.class,new AABB(event.getPos()).inflate(12)))
            if(mob.isInWater() && mob.distanceToSqr(center)<=144 && mob.distanceToSqr(player)<=144)
                mob.provoke(player);
    }
    private void provoke(LivingEntity attacker){
        if(level().getDifficulty()==Difficulty.PEACEFUL || !canAttack(attacker) || !patrol.inRange(attacker.blockPosition())
            || attacker instanceof Dredgeback)return;
        if(getTarget()!=attacker)playSound(SoundEvents.COPPER_BULB_TURN_ON,1,.55f);
        setTarget(attacker);
        calmAt=tickCount+400;
    }
    @Override public boolean hurt(DamageSource source,float amount){
        boolean hit=super.hurt(source,amount);
        if(hit && !level().isClientSide && source.getEntity() instanceof LivingEntity attacker)provoke(attacker);
        return hit;
    }
    private boolean pursuing(LivingEntity target){
        return target!=null && tickCount<calmAt && target.isAlive() && canAttack(target)
            && patrol.inRange(blockPosition()) && patrol.inRange(target.blockPosition())
            && distanceToSqr(target)<=24*24 && target.isInWater() && level().getDifficulty()!=Difficulty.PEACEFUL;
    }
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(getTarget()!=null && !pursuing(getTarget())){
            setTarget(null);
            getNavigation().stop();
        }
        setAggressive(getTarget()!=null);
    }
    @Override protected AABB getAttackBoundingBox(){
        double extra=DRILL_REACH+DRILL_RADIUS-getBbWidth()/2;
        return getBoundingBox().inflate(extra,0,extra);
    }

    /** Approach normally, then plant the boots and commit to a single drilling line. */
    private final class DrillGoal extends MeleeAttackGoal {
        private LivingEntity marked;
        private Vec3 forward;
        private float heading;
        private long nextAttack;

        DrillGoal(){super(Dredgeback.this,1.12,true);}

        @Override protected void checkAndPerformAttack(LivingEntity target){
            long now=level().getGameTime();
            if(now<nextAttack || !isInWater() || !pursuing(target) || !canPerformAttack(target))return;
            Vec3 delta=target.position().subtract(position()).multiply(1,0,1);
            if(delta.lengthSqr()<.001)return;
            forward=delta.normalize();
            if(!inLine(target))return;
            heading=(float)Math.toDegrees(Math.atan2(-forward.x,forward.z));
            marked=target;
            nextAttack=now+WINDUP+RECOVERY+12;
            entityData.set(DRILL_START,now);
            plant();
            // One 16-tick acceleration, played at its authored pitch through impact.
            playSound(DiveAudio.DIVER_DRILL.get(),1,1);
        }

        private void plant(){
            getNavigation().stop();
            setSpeed(0);
            setYRot(heading);
            setYBodyRot(heading);
            setYHeadRot(heading);
            getLookControl().setLookAt(getX()+forward.x*3,getEyeY(),getZ()+forward.z*3);
        }

        private boolean inLine(LivingEntity target){
            // A low wall can block the bit even if the helmet can see over it.
            Vec3 from=position().add(0,DRILL_HEIGHT,0);
            Vec3 tip=from.add(forward.scale(DRILL_REACH));
            var box=target.getBoundingBox().inflate(DRILL_RADIUS);
            if(box.contains(from))return false;
            var contact=box.clip(from,tip);
            return contact.isPresent() && level().clip(new ClipContext(from,contact.get(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob)).getType()==HitResult.Type.MISS;
        }

        @Override public void tick(){
            if(marked==null){super.tick();return;}
            long age=level().getGameTime()-entityData.get(DRILL_START);
            if(marked!=getTarget() || !pursuing(marked) || !isInWater() || age>=WINDUP+RECOVERY){
                release();
                return;
            }
            plant();
            if(age==WINDUP){
                playSound(SoundEvents.PISTON_EXTEND,.95f,.65f);
                var tip=position().add(forward.scale(DRILL_REACH)).add(0,DRILL_HEIGHT,0);
                if(level() instanceof ServerLevel server)
                    server.sendParticles(ParticleTypes.BUBBLE,tip.x,tip.y,tip.z,16,.19,.2,.19,.065);
                if(isWithinMeleeAttackRange(marked) && inLine(marked) && hasLineOfSight(marked)
                        && doHurtTarget(marked))playSound(SoundEvents.IRON_GOLEM_ATTACK,.9f,.72f);
            }
        }
        private void release(){
            marked=null;
            entityData.set(DRILL_START,-1L);
        }
        @Override public void stop(){
            release();
            super.stop();
        }
    }
}
