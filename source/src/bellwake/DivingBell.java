package bellwake;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;

/** The anchor is always the drive, even when the suspension point moves. */
public final class DivingBell extends Entity {
    static final int CAPACITY=120;
    static final int LOWER=0,RAISE=1,DESCENDING=2,ASCENDING=3,NO_POWER=4,BLOCKED=5,EMERGENCY=6,OUT=7,IN=8,TURNING=9;
    private static final EntityDataAccessor<BlockPos> ANCHOR=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> AIR=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RPM=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> PORT=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> STARBOARD=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> STROKE=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> FEET=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CABIN_ATM=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> ESCAPE=SynchedEntityData.defineId(DivingBell.class,EntityDataSerializers.INT);
    final BellRescue rescue=new BellRescue(this);
    final BellRig rig=new BellRig(this);
    boolean released(){return rescue.free();}
    boolean stationary(){return !released() && swing==0 && clutch==0 && !running() && state()!=EMERGENCY;}
    void offLine(int status){
        remotePad=null;calling=home=emergency=false;
        down=status==LOWER;clutch=swing=0;
        entityData.set(RPM,0);entityData.set(STATE,status);
    }
    boolean descending(float speed){return clutch*speed>0;}
    void land(){down=true;brake(false);playSound(DiveAudio.BRAKE.get(),.7f,.9f);}
    int cabinAtm(){return entityData.get(CABIN_ATM);}
    void report(BellAirlock lock){
        if(tickCount%10!=0)return;
        for(var passenger:getPassengers())if(passenger instanceof Player p)
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("bellwake.lock.read",
                Pressure.atm(cabinAtm()),Pressure.atm(lock.chamber),Pressure.atm(lock.station)),true);
    }
    private int reserve,clutch,shiftAt,knockAt,warningAt;
    private boolean down=true,emergency;
    private int swing;
    private BlockPos remotePad;
    private boolean calling;
    private boolean home;
    private double targetX,targetY,targetZ;
    private int travelSteps;

    // Entity.lerpTo snaps before ClientLevel records the previous position. Move during
    // the client tick instead, so seats, cable and cabin use the same pair of heights.
    @Override public void lerpTo(double x,double y,double z,float yaw,float pitch,int steps){
        if(!level().isClientSide || steps<=0 || distanceToSqr(x,y,z)>64){
            travelSteps=0;
            super.lerpTo(x,y,z,yaw,pitch,steps);
            return;
        }
        setRot(yaw,pitch);
        targetX=x;targetY=y;targetZ=z;
        travelSteps=Math.min(steps,state()==EMERGENCY || released()?2:3);
    }
    @Override public double lerpTargetX(){return travelSteps>0?targetX:getX();}
    @Override public double lerpTargetZ(){return travelSteps>0?targetZ:getZ();}
    @Override public double lerpTargetY(){return travelSteps>0?targetY:getY();}
    private void advanceTravel(){
        if(travelSteps<=0)return;
        double y=travelSteps==1?targetY:getY()+(targetY-getY())/travelSteps;
        setPos(getX()+(targetX-getX())/travelSteps,y,getZ()+(targetZ-getZ())/travelSteps);
        travelSteps--;
    }
    boolean docked(){return cable()<.001 && stationary() && rig.stroke()==0
        && level().getBlockEntity(anchor()) instanceof BellWinch.Drive drive && drive.travel==0;}
    BellEquipment equipment(){
        if(released())return null;
        return level().hasChunkAt(anchor()) && level().getBlockEntity(anchor()) instanceof BellWinch.Drive drive?drive.gear:null;
    }
    boolean blow(){
        if(emergency || cable()<.001)return false;
        clutch=0;
        rig.stow();
        emergency=true;
        down=false;
        entityData.set(STATE,EMERGENCY);
        playSound(DiveAudio.PURGE.get(),.88f,1.13f);
        return true;
    }

    DivingBell(EntityType<? extends DivingBell> type,Level level){
        super(type,level);
        setNoGravity(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){
        data.define(ANCHOR,BlockPos.ZERO).define(AIR,0).define(STATE,LOWER).define(RPM,0).define(ESCAPE,0)
            .define(PORT,-1).define(STARBOARD,-1).define(STROKE,0).define(FEET,0).define(CABIN_ATM,BellAirlock.DRY);
    }
    BlockPos anchor(){return entityData.get(ANCHOR);}
    int state(){return entityData.get(STATE);}
    @Override public SoundSource getSoundSource(){return SoundSource.BLOCKS;}
    boolean running(){return state()==TURNING || state()==DESCENDING || state()==ASCENDING;}
    int rpm(){return entityData.get(RPM);}
    int air(){return entityData.get(AIR);}
    static int tankAir(Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(stack.getCount()!=1 || !(stack.is(AllItems.COPPER_BACKTANK.get()) || stack.is(AllItems.NETHERITE_BACKTANK.get())))return 0;
        return Math.max(0,BacktankUtil.getAir(stack));
    }
    // Create counts whole seconds. Leave any fractional free space for the shaft pump.
    int refillAmount(Player p,InteractionHand hand){
        return Math.min(CAPACITY-air(),tankAir(p,hand));
    }
    void refill(Player p,InteractionHand hand){
        if(level().isClientSide || !isAlive() || p.getVehicle()!=this || p.isSpectator() || !p.isAlive())return;
        int seconds=refillAmount(p,hand);
        if(seconds<=0)return;
        BacktankUtil.consumeAir(p,p.getItemInHand(hand),seconds);
        p.getInventory().setChanged();
        reserve+=seconds*20;
        syncAir();
        playSound(DiveAudio.PURGE.get(),.55f,1.4f);
    }
    private void syncAir(){entityData.set(AIR,(reserve+19)/20);}
    double cable(){return released()?0:Math.max(0,anchor().getY()-3-getY());}
    boolean dock(BlockPos pos,int mask){
        entityData.set(ANCHOR,pos.immutable());
        Vec3 arm=Vec3.ZERO;
        if(level().getBlockEntity(pos) instanceof BellWinch.Drive drive && drive.crane()){
            arm=drive.offset(drive.travel);
            entityData.set(STATE,idle(drive));
        }
        moveTo(pos.getX()+.5+arm.x,pos.getY()-3,pos.getZ()+.5+arm.z,0,0);
        return canTravel(0,mask);
    }
    @Override protected AABB makeBoundingBox(){return new BellShape.Bounds(this,position());}
    @Override public boolean canBeCollidedWith(){return isAlive();}
    BellShape solid(){
        if(released())return BellShape.of(rescue.mask());
        var gear=equipment();
        return BellShape.of(gear==null?0:gear.mask());
    }
    // Sweeping the obstacle backwards is equivalent to sweeping every panel forward.
    boolean canFit(int mask){return canTravel(0,mask);}
    boolean canTravel(double dy,int mask){
        AABB area=getBoundingBox().expandTowards(0,dy,0);
        if(!loadedAndUnoccupied(area))return false;
        for(var block:level().getBlockCollisions(this,area)){
            for(var piece:block.toAabbs()){
                if(BellShape.of(mask).blocked(piece.move(-getX(),-getY(),-getZ()).expandTowards(0,-dy,0)))return false;
            }
        }
        return true;
    }
    private boolean loadedAndUnoccupied(AABB box){
        return box.minY>=level().getMinBuildHeight()
            && level().hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            && level().getEntitiesOfClass(DivingBell.class,box,other->other!=this && other.isAlive()).isEmpty();
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag){
        tag.putLong("Winch",anchor().asLong());
        tag.putInt("Reserve",reserve);
        tag.putInt("Clutch",clutch);
        tag.putInt("CabinAtm",cabinAtm());
        tag.putInt("Swing",swing);
        if(remotePad!=null){
            tag.putLong("RemotePad",remotePad.asLong());
            tag.putBoolean("Calling",calling);
        }
        tag.putBoolean("Home",home);
        tag.putBoolean("Lower",down);
        tag.putBoolean("Blown",emergency);
        rescue.save(tag);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag){
        entityData.set(ANCHOR,BlockPos.of(tag.getLong("Winch")));
        reserve=Mth.clamp(tag.getInt("Reserve"),0,CAPACITY*20);
        syncAir();
        entityData.set(CABIN_ATM,Mth.clamp(tag.getInt("CabinAtm"),BellAirlock.DRY,4096));
        clutch=Mth.clamp(tag.getInt("Clutch"),-1,1);
        swing=Mth.clamp(tag.getInt("Swing"),-1,1);
        home=tag.getBoolean("Home");
        remotePad=tag.contains("RemotePad")?BlockPos.of(tag.getLong("RemotePad")):null;
        calling=tag.getBoolean("Calling");
        down=tag.getBoolean("Lower");
        emergency=tag.getBoolean("Blown");
        entityData.set(STATE,emergency?EMERGENCY:down?LOWER:RAISE);
        rescue.load(tag);
    }
    @Override public AABB getBoundingBoxForCulling(){
        var box=getBoundingBox().expandTowards(0,cable()+.1,0).expandTowards(0,-BellRig.REACH,0);
        return rig.diver(0)>=0 || rig.diver(1)>=0?box.inflate(BellRig.HOSE_RANGE):box;
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){
        double length=cable()+192;
        return distance<length*length;
    }
    @Override public boolean isPickable(){return isAlive();}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean canChangeDimensions(Level from,Level to){return false;}
    @Override public boolean canBeRiddenUnderFluidType(FluidType type,Entity rider){return true;}
    @Override public boolean dismountsUnderwater(){return false;}
    @Override protected boolean canAddPassenger(Entity rider){
        return rider instanceof Player && getPassengers().size()<2;
    }
    @Override public InteractionResult interact(Player p,InteractionHand hand){
        if(!p.isSpectator() && !p.isPassenger() && p.isSecondaryUseActive() && hand==InteractionHand.MAIN_HAND
            && equipment()!=null && equipment().has(BellEquipment.HOSE)){
            if(!level().isClientSide)rig.hose(p);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(p.isSpectator() || p.isPassenger() || p.isSecondaryUseActive() || !canAddPassenger(p))
            return InteractionResult.PASS;
        if(level().isClientSide)return InteractionResult.SUCCESS;
        if(!p.startRiding(this))return InteractionResult.PASS;
        playSound(DiveAudio.BOARD.get(),.74f,1);
        return InteractionResult.CONSUME;
    }
    @Override protected void removePassenger(Entity passenger){
        super.removePassenger(passenger);
        if(!level().isClientSide && isAlive() && isInWater())playSound(DiveAudio.BUBBLES.get(),.48f,1);
    }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity rider,EntityDimensions size,float scale){
        return new Vec3(rider==getFirstPassenger()?-.49:.49,.49,0);
    }
    @Override public Vec3 getDismountLocationForPassenger(LivingEntity rider){
        var port=DockingCollar.beneath(this);
        if(port!=null){
            var exit=port.exit(this,rider);
            if(exit!=null)return exit;
        }
        for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
            Vec3 dest=position().add(dir.getStepX()*1.85,.15,dir.getStepZ()*1.85);
            AABB space=rider.getDimensions(Pose.STANDING).makeBoundingBox(dest);
            if(loadedAndUnoccupied(space) && level().noBlockCollision(rider,space)
                && !solid().blocked(space.move(-getX(),-getY(),-getZ())))return dest;
        }
        return position().add(0,.15,0);
    }

    // Engage the selected direction relative to the live shaft. Reversing a Create
    // gearshift then reverses the running bell without needing another pilot input.
    void shift(Player operator){
        if(emergency || rig.stroke()!=0 || tickCount<shiftAt || !isAlive() || operator.isSpectator()
            || (isVehicle() && operator!=getFirstPassenger()))return;
        if(released()){shiftAt=tickCount+5;rescue.catchLine(operator);return;}
        if(!(level().getBlockEntity(anchor()) instanceof BellWinch.Drive drive))return;
        remotePad=null;
        shiftAt=tickCount+5;
        if(swing!=0){
            stopSwing(drive,false);
            return;
        }
        if(clutch!=0){
            brake(false);

            playSound(DiveAudio.BRAKE.get(),.52f,1);
            return;
        }
        else if(drive.getSpeed()==0)entityData.set(STATE,NO_POWER);
        else if(drive.crane() && cable()<.001 && (drive.travel<1 || home)){
            swing=drive.travel>0 && home?-1:1;
            entityData.set(STATE,TURNING);
        }
        else {
            if(cable()<.001)down=true;
            clutch=down==(drive.getSpeed()>0)?1:-1;
        }
        playSound(clutch==0 && swing==0?DiveAudio.SWITCH.get():DiveAudio.ENGAGE.get(),.68f,1);
    }
    // Use the normal clutch, collision sweeps and landing interlocks. A crane
    // must reach its outer stop before paying out cable and reel in before slewing.
    void dispatch(BellWinch.Drive drive,BlockPos pad,DockingPanel.Action action){
        if(released())return;
        if(action==DockingPanel.Action.STOP){
            remotePad=null;
            if(swing!=0)stopSwing(drive,false);
            else if(clutch!=0)brake(false);
            return;
        }
        remotePad=pad.immutable();
        calling=action==DockingPanel.Action.CALL;
        if(drive.crane() && cable()<.001 && (calling?drive.travel<1:drive.travel>0)){
            swing=calling?1:-1;
            entityData.set(STATE,TURNING);
        }else{
            down=calling;
            clutch=down==(drive.getSpeed()>0)?1:-1;
            entityData.set(STATE,down?DESCENDING:ASCENDING);
        }
        playSound(DiveAudio.ENGAGE.get(),.65f,1);
    }
    private int idle(BellWinch.Drive drive){
        if(drive.crane() && cable()<.001){
            if(drive.travel==0)return OUT;
            if(home)return IN;
            if(drive.travel<1)return OUT;
        }
        return down?LOWER:RAISE;
    }
    private void stopSwing(BellWinch.Drive drive,boolean blocked){
        // A second press at an intermediate position backs out of the arc.
        home=drive.travel>0 && drive.travel<1 && swing>0;
        remotePad=null;
        swing=0;
        down=true;
        entityData.set(STATE,blocked?BLOCKED:idle(drive));
        playSound(blocked?DiveAudio.IMPACT.get():DiveAudio.BRAKE.get(),.56f,.95f);
    }
    private boolean clear(AABB box){
        return loadedAndUnoccupied(box) && level().getWorldBorder().isWithinBounds(box)
            && level().noBlockCollision(this,box.deflate(1e-6));
    }
    private boolean clearArc(Vec3 tip){
        Vec3 delta=tip.subtract(position());
        var sweep=new AABB(getX()-1.5,getY(),getZ()-1.5,getX()+1.5,getY()+2.9375,getZ()+1.5).expandTowards(delta);
        if(!clear(sweep) || !level().getEntitiesOfClass(LivingEntity.class,sweep,
            e->e.isAlive() && !e.isSpectator() && e.getVehicle()!=this).isEmpty())return false;
        // Overlapping sections from the edge of the bearing to the sheave.
        Vec3 pivot=Vec3.atBottomCenterOf(anchor());
        int sections=(int)Math.ceil(Math.max(tip.subtract(pivot).horizontalDistance(),position().subtract(pivot).horizontalDistance())*4-1e-6);
        for(int i=6;i<=sections;i++){
            double f=(double)i/sections;
            var p=pivot.lerp(position().add(0,3,0),f);
            if(!clear(new AABB(p.x-.43,p.y,p.z-.43,p.x+.43,p.y+1.75,p.z+.43)
                .expandTowards(delta.scale(f))))return false;
        }
        return true;
    }
    private void turn(BellWinch.Drive drive,float speed){
        if(speed==0){entityData.set(STATE,NO_POWER);return;}
        float next=drive.travel+swing*Math.min(Math.abs(speed),64)/(1920*drive.duration());
        next=next<.00001f?0:next>.99999f?1:next;
        Vec3 tip=Vec3.atBottomCenterOf(anchor()).add(drive.offset(next)).add(0,-3,0);
        if(cable()>.001 || rig.stroke()!=0 || !clearArc(tip)){
            stopSwing(drive,true);
            return;
        }
        drive.slew(next);
        setPos(tip);
        entityData.set(STATE,TURNING);
        if(next==0 || next==1){
            var pad=remotePad;
            stopSwing(drive,false);
            if(pad!=null && calling && next==1)dispatch(drive,pad,DockingPanel.Action.CALL);
        }
    }
    boolean holdForCase(){
        if(released() || emergency || swing!=0 || clutch==0 || (state()!=DESCENDING && state()!=ASCENDING))return false;
        brake(false);
        return true;
    }
    void caseSecured(){
        // Make the next clutch press a return even if we grabbed on the way up.
        down=false;
        entityData.set(STATE,RAISE);
    }
    private void brake(boolean blocked){
        remotePad=null;
        clutch=0;
        down=!down;
        if(cable()<.001 && level().getBlockEntity(anchor()) instanceof BellWinch.Drive drive && drive.crane()){
            home=true;
            down=true;
            entityData.set(STATE,blocked?BLOCKED:IN);
            return;
        }
        entityData.set(STATE,blocked?BLOCKED:down?LOWER:RAISE);
    }
    private void pump(float speed){
        int before=reserve;
        var inlet=anchor().above();
        if(speed!=0 && level().getBlockState(inlet).isAir()){
            reserve=Math.min(CAPACITY*20,reserve+Mth.clamp((int)Math.abs(speed),3,40));
        }else if(reserve>0 && isVehicle() && level().getFluidState(blockPosition().above()).is(FluidTags.WATER)){
            reserve=Math.max(0,reserve-getPassengers().size());
        }
        if(isVehicle() && before>0 && reserve==0)playSound(DiveAudio.PURGE.get(),.66f,1);
        if(isVehicle() && reserve>0 && reserve<before && reserve<=400 && tickCount>=warningAt){
            playSound(DiveAudio.WARNING.get(),.7f,1);
            warningAt=tickCount+140;
        }
        syncAir();
    }
    void breathe(ServerLevel server,float speed){
        pump(speed);
        boolean flooded=reserve==0 && level().getFluidState(blockPosition().above()).is(FluidTags.WATER);
        int target=BellAirlock.DRY+(flooded?Math.max(0,server.getSeaLevel()-getBlockY()):0);
        entityData.set(CABIN_ATM,cabinAtm()+Mth.clamp(target-cabinAtm(),-12,3));
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel server)){
            advanceTravel();
            if(!released() && level().getBlockEntity(anchor()) instanceof BellWinch.Drive d && d.crane())d.renderedCabin=this;
            rig.animate();
            BellMotor.update(this);
            return;
        }
        if(released()){rescue.tick(server);return;}
        var pos=anchor();
        if(!server.hasChunkAt(pos))return;
        if(!(server.getBlockEntity(pos) instanceof BellWinch.Drive drive) || drive.cabin(server)!=this){
            discard();
            return;
        }
        var offset=drive.offset(drive.travel);
        if(Math.abs(getX()-pos.getX()-.5-offset.x)>.01 || Math.abs(getZ()-pos.getZ()-.5-offset.z)>.01){
            discard();
            return;
        }
        float speed=drive.getSpeed();
        if(remotePad!=null && (isVehicle() || !server.hasChunkAt(remotePad)
            || !server.getBlockState(remotePad).is(Bellwake.COLLAR.get())
            || (clutch!=0 && speed!=0 && descending(speed)!=calling))){
            dispatch(drive,remotePad,DockingPanel.Action.STOP);
        }
        breathe(server,speed);
        drive.gear.tick(this);
        rig.tick(drive.gear);
        if(rig.feet()!=0 && (clutch!=0 || swing!=0))return;
        if(swing!=0 && drive.crane()){
            entityData.set(RPM,Math.round(Math.abs(speed)));
            turn(drive,speed);
            return;
        }
        if((emergency || clutch*speed<0) && server.getBlockEntity(blockPosition().below()) instanceof DockingCollar.Port port
            && !port.release(this,emergency)){
            if(!emergency)entityData.set(STATE,DockingCollar.CYCLING);
            return;
        }
        if(emergency){
            // Vent ballast independently of shaft direction. Sweep the entire path each tick.
            // A full 1,800 m return fits within two riders' shared reserve. Slow near the drum.
            double y=Math.min(pos.getY()-3,getY()+(cable()>16?1.75:.5));
            if(!canTravel(y-getY(),drive.gear.mask())){
                emergency=false;
                brake(true);
                playSound(DiveAudio.IMPACT.get(),.58f,.91f);
                return;
            }
            setPos(getX(),y,getZ());
            if(tickCount%3==0 && isInWater())server.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE,
                getX(),y+.15,getZ(),8,.75,.08,.75,.04);
            if(y==pos.getY()-3){
                emergency=false;
                brake(false);
                playSound(DiveAudio.DOCK.get(),.65f,1);
            }
            return;
        }
        entityData.set(RPM,clutch==0?0:Math.round(Math.abs(speed)));
        if(isVehicle() && cable()>30 && tickCount>=knockAt && reserve>400){
            playSound(DiveAudio.KNOCK.get(),.24f,.78f+random.nextFloat()*.22f);
            knockAt=tickCount+440+random.nextInt(620);
        }
        if(clutch==0){
            var port=DockingCollar.beneath(this);
            if(port!=null){
                down=false;
                entityData.set(STATE,port.display(this));
            }else if(state()>=DockingCollar.CYCLING || (speed!=0 && state()==NO_POWER) || (drive.crane() && state()<=RAISE))
                entityData.set(STATE,idle(drive));
            return;
        }
        if(speed==0){
            if(running())playSound(DiveAudio.BRAKE.get(),.48f,.88f);
            entityData.set(STATE,NO_POWER);
            return;
        }
        down=clutch*speed>0;
        double top=pos.getY()-3;
        double bottom=Math.max(level().getMinBuildHeight(),top-Pressure.limit(Diving.Suit.BREAKER,level().getMinBuildHeight()));
        double y=Mth.clamp(getY()-clutch*speed/512.0,bottom,top);
        var pad=BlockPos.containing(getX(),y-1e-6,getZ());
        boolean landing=down && server.getBlockState(pad).is(Bellwake.COLLAR.get())
            && getY()>=pad.getY()+1 && Vec3.atBottomCenterOf(pad.above()).distanceToSqr(getX(),pad.getY()+1,getZ())<1e-8;
        if(landing)y=pad.getY()+1;
        if(!canTravel(y-getY(),drive.gear.mask())){
            brake(true);
            playSound(DiveAudio.IMPACT.get(),.58f,.91f);
            return;
        }
        setPos(getX(),y,getZ());
        entityData.set(STATE,down?DESCENDING:ASCENDING);
        if(landing){
            brake(false);
            entityData.set(STATE,DockingCollar.CYCLING);
            playSound(DiveAudio.DOCK.get(),.72f,.85f);
        }else if(y==bottom || y==top){
            var padToLeave=remotePad;
            brake(false);
            if(padToLeave!=null && !calling && y==top && drive.crane())
                dispatch(drive,padToLeave,DockingPanel.Action.RETURN);
            playSound(y==top?DiveAudio.DOCK.get():DiveAudio.BRAKE.get(),.59f,1);
        }
    }
}
