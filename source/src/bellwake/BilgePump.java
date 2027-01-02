package bellwake;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

/** A pump remembers the dry volume it was commissioned in. Never follow a leak into the ocean. */
public final class BilgePump extends HorizontalKineticBlock implements IBE<BilgePump.Drive> {
    BilgePump(){super(Properties.ofFullCopy(Blocks.IRON_BLOCK).pushReaction(PushReaction.BLOCK));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){return s.getValue(HORIZONTAL_FACING)==d;}
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){return s;}
    @Override public Class<Drive> getBlockEntityClass(){return Drive.class;}
    @Override public BlockEntityType<Drive> getBlockEntityType(){return BellWinch.BILGE.get();}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player a,BlockHitResult hit){
        if(l instanceof ServerLevel server && l.getBlockEntity(p) instanceof Drive d){
            if(!a.isSpectator() && l.mayInteract(a,p) && !d.configured())d.survey(server);
            d.report(a);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    public static final class Drive extends KineticBlockEntity {
        static final int LIMIT=1600, RANGE=20;
        // Only flooded compartments participate in pressure lookups. Index on the owning
        // tick thread so an integrated client and server never share block entity state.
        private static final ThreadLocal<Set<Drive>> ACTIVE=ThreadLocal.withInitial(
            ()->Collections.newSetFromMap(new WeakHashMap<>()));
        private int[] cells={},skin={};
        private boolean indexed;
        private void index(){
            if(indexed==alarm())return;
            indexed=alarm();
            if(indexed)ACTIVE.get().add(this);else ACTIVE.get().remove(this);
        }
        static int roomPressure(Level l,BlockPos p){
            int atm=BellAirlock.DRY;
            for(var d:ACTIVE.get()){
                if(d.level!=l || d.isRemoved() || !d.alarm() || !p.closerThan(d.worldPosition,32))continue;
                if(Arrays.binarySearch(d.cells,d.encode(p))>=0)atm=Math.max(atm,d.pressure);
            }
            return atm;
        }
        private List<BlockPos> volume, shell;
        private Set<ChunkPos> chunks;
        private static final BooleanProperty LOGGED=BlockStateProperties.WATERLOGGED;
        private static boolean water(BlockState s){
            return s.is(Blocks.WATER) || s.hasProperty(LOGGED) && s.getValue(LOGGED);
        }
        private int delay,wet,pressure=10,flashTicks,klaxonCooldown,capacity;
        private int room,drill,drillCooldown,trickle,metalCooldown,pipeCooldown;
        private int listenIn,surge;
        private boolean breached,ready,unstable,hold,pumping;
        private final Damage damage=new Damage();
        private float work;
        Drive(BlockPos pos,BlockState state){super(BellWinch.BILGE.get(),pos,state);}
        boolean configured(){return cells.length>0 && skin.length>0;}
        boolean laboratory(){return room==6 && configured();}
        boolean surveyRoom(){return room==2 && configured();}
        // A real submerged pane with a listener on the dry side. A small transient
        // at the trench moves the instruments without faking a hull failure.
        boolean answer(ServerLevel l,BlockPos listener){
            if(!safe() || shell==null || !listener.closerThan(worldPosition,32)
                    || Arrays.binarySearch(cells,encode(listener))<0)return false;
            BlockPos glass=null;
            double best=14*14;
            for(var p:shell){
                double d=listener.distSqr(p);
                if(d>=best)continue;
                var state=l.getBlockState(p);
                if(state.is(Bellwake.WINDOW.get()) && ObservationWindow.waterFace(l,p,state)!=null
                      && !EmergencyShutter.guards(l,p,state)){glass=p;best=d;}
            }
            if(glass==null || !DeepSounds.knock(l,glass))return false;
            if(room==4 || room==5)surge=100;
            return true;
        }
        private void watch(ServerLevel l){
            if(alarm() || drill>0){surge=0;return;}
            surge=Math.max(0,surge-5);
            if(room==0 || worldPosition.getY()>l.getSeaLevel()-200)return;
            if(listenIn==0){listenIn=480+l.random.nextInt(720);return;}
            if((listenIn-=5)>0)return;
            listenIn=200;
            for(var p:l.players())if(!p.isSpectator() && p.isAlive() && answer(l,p.blockPosition())){
                listenIn=1200+l.random.nextInt(1800);
                break;
            }
        }
        public boolean alarm(){return wet>0||breached||unstable;}
        public int pressure(){return pressure;}
        public boolean breached(){return breached;}
        boolean safe(){return ready && !alarm();}
        // Work per tick for the internal pump. Never inject rotation into Create.
        // A single sealed layer takes 64 ticks, or 16 ticks at 32 RPM.
        float rate(){return Math.max(8f,Math.abs(getSpeed()));}
        float rotorSpeed(){return getSpeed()!=0?getSpeed():wet>0 && !breached && !unstable?rate():0;}
        boolean reserveDemand(){return ready && wet>0 && !breached && !unstable;}
        boolean serviceable(){return safe() && pressure==BellAirlock.DRY && damage.fault==PressureConsole.Fault.SOUND;}
        // A charter or tank exchange may arrive between the five-tick pump
        // surveys. Verify the real seals without running an extra drain stroke.
        boolean confirmDry(ServerLevel l){
            if(!serviceable() || volume==null)return false;
            for(var c:chunks)if(!l.hasChunk(c.x,c.z))return false;
            for(var p:volume)if(water(l.getBlockState(p)))return false;
            var check=new Damage();
            for(var p:shell){
                check.scan(l,p);
                // A newly broken wall can still contain air until the next fluid tick.
                if(l.isEmptyBlock(p))check.gaps.add(p);
            }
            checkGaps(l,check);
            return check.fault==PressureConsole.Fault.SOUND && check.trapped.isEmpty();
        }
        boolean onShell(BlockPos p){
            return configured() && p.closerThan(worldPosition,32) && Arrays.binarySearch(skin,encode(p))>=0;
        }
        void control(PressureConsole.Action a){
            if(!ready)return;
            switch(a){
                case HOLD, AUTO -> {hold=a==PressureConsole.Action.HOLD;setChanged();}
                case DRILL -> {
                    if(!alarm() && drillCooldown==0){drill=120;drillCooldown=220;flashTicks=0;}
                }
                default -> {}
            }
        }
        PressureConsole.Room snapshot(boolean allowed){
            int flags=(ready?PressureConsole.READY:0)|(hold?PressureConsole.HOLD:0)
                |(drill>0?PressureConsole.DRILL:0)|(drillCooldown==0?PressureConsole.TEST:0)
                |(allowed?PressureConsole.CONTROL:0)|(configured()?PressureConsole.SURVEYED:0);
            int reserve=-1;
            var socket=worldPosition.relative(facing());
            if(level.hasChunkAt(socket) && level.getBlockEntity(socket) instanceof ReserveFlywheel.Rotor wheel
                && wheel.getBlockState().getValue(HORIZONTAL_FACING).getAxis()==facing().getAxis()){
                reserve=wheel.percent();
                if(wheel.braked())flags|=PressureConsole.BRAKED;
                else if(wheel.isSource() && wheel.getSpeed()!=0)flags|=PressureConsole.BACKUP;
            }
            return new PressureConsole.Room(worldPosition,room,pressure,wet,capacity,Math.round(Math.abs(getSpeed())),
                flags,damage.fault,damage.at==null?worldPosition:damage.at,damage.seconds,damage.integrity,
                damage.shutters.size(),damage.shut,damage.moving,reserve);
        }
        private Direction facing(){return getBlockState().getValue(HORIZONTAL_FACING);}
        // Local coordinates along the drive axis, clockwise and up. Rotation survives template placement.
        private BlockPos decode(int n){
            return worldPosition.relative(facing(),(n&63)-32).relative(facing().getClockWise(),((n>>6)&63)-32).above((n>>12)-32);
        }
        private int encode(BlockPos p){
            var delta=p.subtract(worldPosition);
            int x=delta.getX()*facing().getStepX()+delta.getZ()*facing().getStepZ();
            int z=delta.getZ()*facing().getStepX()-delta.getX()*facing().getStepZ();
            return x+32|((z+32)<<6)|((delta.getY()+32)<<12);
        }
        private void survey(ServerLevel l){
            // Player builds use a sealed, dry room. The intake is beside the shaft, at floor level.
            var queue=new ArrayDeque<BlockPos>();
            var air=new LinkedHashSet<BlockPos>();
            var boundary=new HashSet<BlockPos>();
            for(var d:Direction.Plane.HORIZONTAL)queue.add(worldPosition.relative(d));
            while(!queue.isEmpty()){
                var p=queue.removeFirst();
                if(air.contains(p)||boundary.contains(p))continue;
                if(!l.hasChunkAt(p)||l.isOutsideBuildHeight(p)||!p.closerThan(worldPosition,RANGE))return;
                var s=l.getBlockState(p);
                if(p.getY()<worldPosition.getY() && s.is(Blocks.WATER) && s.getFluidState().isSource())continue;
                if(!s.getFluidState().isEmpty())return;
                if(!s.isAir()){boundary.add(p);continue;}
                if(p.getY()<worldPosition.getY()||air.size()>=LIMIT)return;
                air.add(p);
                for(var d:Direction.values())queue.add(p.relative(d));
            }
            if(air.isEmpty())return;
            for(var p:boundary)if(l.getBlockState(p).hasProperty(LOGGED))air.add(p);
            if(air.size()>LIMIT)return;
            cells=air.stream().mapToInt(this::encode).sorted().toArray();
            skin=boundary.stream().mapToInt(this::encode).sorted().toArray();
            setChanged();
        }
        void report(Player p){
            String status=!configured()?"survey":!ready?"waiting":breached?"breach":unstable?"crack":wet==0?"dry":"draining";
            var message=Component.translatable("bellwake.bilge."+status,Pressure.atm(pressure),wet);
            if(ready && breached && damage.at!=null)
                message.append("  •  ").append(Component.translatable("bellwake.control.fault_at",damage.at.toShortString()));
            p.displayClientMessage(message,true);
        }
        @Override protected void write(CompoundTag t,HolderLookup.Provider lookup,boolean packet){
            super.write(t,lookup,packet);
            if(!packet || alarm())t.putIntArray("Cells",cells);
            if(!packet)t.putIntArray("Skin",skin);
            if(!packet){t.putInt("Compartment",room);t.putBoolean("ShutterHold",hold);}
            t.putBoolean("GlassWarning",unstable);
            t.putBoolean("Breach",breached);t.putInt("Wet",wet);t.putInt("Atm",pressure);
        }
        private static int[] positions(CompoundTag t,String key,int max){
            int[] values=t.getIntArray(key);
            if(values.length==0){
                var list=t.getList(key,Tag.TAG_INT);
                if(list.size()>max)return new int[0];
                values=new int[list.size()];
                for(int i=0;i<values.length;i++)values[i]=list.getInt(i);
            }
            if(values.length>max)return new int[0];
            for(int n:values)if(n<0 || n>=1<<18)return new int[0];
            return values;
        }
        @Override protected void read(CompoundTag t,HolderLookup.Provider lookup,boolean packet){
            super.read(t,lookup,packet);
            cells=positions(t,"Cells",LIMIT);
            Arrays.sort(cells);
            if(!packet){
                skin=positions(t,"Skin",6*LIMIT);
                Arrays.sort(skin);
                room=Math.clamp(t.getInt("Compartment"),0,6);
                hold=t.getBoolean("ShutterHold");
            }
            unstable=t.getBoolean("GlassWarning");
            breached=t.getBoolean("Breach");wet=t.getInt("Wet");pressure=Math.max(10,t.getInt("Atm"));
            ready=false;volume=shell=null;work=0;
        }
        // One survey of the shell per scan. Retain the worst defect so a temporary
        // patch on another wall cannot hide an open hole or an advancing fracture.
        private static final class Damage {
            final ArrayList<EmergencyLight.Rotor> lights=new ArrayList<>();
            final ArrayList<EmergencyShutter.Drive> shutters=new ArrayList<>();
            final ArrayList<BlockPos> gaps=new ArrayList<>(),trapped=new ArrayList<>();
            PressureConsole.Fault fault=PressureConsole.Fault.SOUND;
            BlockPos at;
            int seconds,shut,moving,integrity=100;
            void reset(){
                lights.clear();shutters.clear();gaps.clear();trapped.clear();fault=PressureConsole.Fault.SOUND;
                at=null;seconds=shut=moving=0;integrity=100;
            }
            void record(BlockPos p,PressureConsole.Fault kind,int time){
                // A shutter buys time, not structural strength. Point to the
                // most urgent repair, but always show the weakest seal.
                integrity=Math.min(integrity,kind.integrity);
                if(kind.ordinal()>fault.ordinal() || kind==fault && time<seconds){
                    at=p;fault=kind;seconds=time;
                }
            }
            void equipment(ServerLevel l,BlockPos p,BlockState state){
                if(state.is(Bellwake.SAFELIGHT.get()) && l.getBlockEntity(p) instanceof EmergencyLight.Rotor r){
                    if(!lights.contains(r))lights.add(r);
                }else if(state.is(Bellwake.CURTAIN.get()) && l.getBlockEntity(p) instanceof EmergencyShutter.Drive d){
                    shutters.add(d);
                    if(d.shut())shut++;
                    if(d.moving())moving++;
                }
            }
            void scan(ServerLevel l,BlockPos p){
                var state=l.getBlockState(p);
                if(state.is(Blocks.WATER))gaps.add(p);
                else if(state.is(Bellwake.PATCH.get()))record(p,PressureConsole.Fault.PATCH,(6-state.getValue(HullPatch.AGE))*20);
                else if(state.is(Bellwake.WINDOW.get())){
                    int stage=state.getValue(ObservationWindow.DAMAGE);
                    if(stage>0){
                        boolean live=ObservationWindow.waterFace(l,p,state)!=null && !EmergencyShutter.guards(l,p,state);
                        record(p,stage==1
                            ?(live?PressureConsole.Fault.CRACK:PressureConsole.Fault.HELD)
                            :(live?PressureConsole.Fault.LEAK:PressureConsole.Fault.HELD_LEAK),0);
                    }
                }else equipment(l,p,state);
            }
        }
        private boolean inside(BlockPos p){
            return p.closerThan(worldPosition,32) && Arrays.binarySearch(cells,encode(p))>=0;
        }
        // The original boundary includes interior ribs and blocks against solid rock.
        // Water there is only a breach if the wet space is still open. Prove a small
        // pocket is entirely enclosed before adding any of it to this pump stroke.
        // Never expand the saved survey or load a chunk to follow a water source.
        private void checkGaps(ServerLevel l,Damage damage){
            if(damage.gaps.isEmpty())return;
            var checked=new HashSet<BlockPos>();
            var queue=new ArrayDeque<BlockPos>();
            for(var gap:damage.gaps){
                if(checked.contains(gap))continue;
                boolean exposed=inside(gap);
                for(var dir:Direction.values()){
                    var q=gap.relative(dir);
                    if(inside(q) && !l.getBlockState(q).isCollisionShapeFullBlock(l,q)){exposed=true;break;}
                }
                if(!exposed)continue; // a new, solid inner skin separates it from the room
                queue.add(gap);
                checked.add(gap);
                while(!queue.isEmpty()){
                    var p=queue.removeFirst();
                    if(!inside(p) && l.getBlockState(p).is(Blocks.WATER))damage.trapped.add(p);
                    for(var dir:Direction.values()){
                        var q=p.relative(dir);
                        if(inside(q) || checked.contains(q))continue;
                        if(l.hasChunkAt(q) && !l.isOutsideBuildHeight(q)){
                            var state=l.getBlockState(q);
                            if(state.getFluidState().isEmpty() && state.isCollisionShapeFullBlock(l,q))continue;
                            if((state.isAir() || state.is(Blocks.WATER)) && checked.size()<64 && q.distManhattan(gap)<=4
                                && volume.size()+checked.size()<LIMIT){
                                checked.add(q);queue.add(q);continue;
                            }
                        }
                        damage.trapped.clear();
                        damage.record(gap,PressureConsole.Fault.OPEN,0);
                        return;
                    }
                }
            }
        }
        private void instruments(ServerLevel l,int capacity){
            var dial=worldPosition.above();
            var gauge=l.getBlockState(dial);
            int signal=alarm()?Math.clamp((int)Math.ceil(15d*wet/Math.max(1,capacity)),1,15):Math.clamp(pressure-10,0,5);
            if(gauge.is(Bellwake.GAUGE.get()) && gauge.getValue(Instrument.VALUE)!=signal){
                l.setBlockAndUpdate(dial,gauge.setValue(Instrument.VALUE,signal));
                l.updateNeighbourForOutputSignal(dial,gauge.getBlock());
            }
            var light=dial.above();
            var lamp=l.getBlockState(light);
            // One shared interval per beacon, even if the room changes state mid-blast.
            klaxonCooldown=Math.max(0,klaxonCooldown-5);
            if(alarm())drill=0;
            boolean alert=alarm() || drill>0;
            boolean lit=alert && flashTicks<10;
            if(alert)for(var fixture:damage.lights)fixture.warn(l,lit);
            // A covered fracture is no longer a pressure alarm, but it is
            // still a damaged wall. Keep the whole bay down until repaired.
            if(alarm() || hold || damage.fault!=PressureConsole.Fault.SOUND)
                for(var shutter:damage.shutters)shutter.demand();
            if(lamp.is(Bellwake.BEACON.get())){
                if(lamp.getValue(BlockStateProperties.LIT)!=lit)l.setBlockAndUpdate(light,lamp.setValue(BlockStateProperties.LIT,lit));
                if(alert && klaxonCooldown==0){
                    var cue=breached?DiveAudio.BREACH_KLAXON:DiveAudio.PRESSURE_KLAXON;
                    l.playSound(null,light,cue.get(),SoundSource.BLOCKS,.85f,1f);
                    klaxonCooldown=60;
                }
            }
            flashTicks=alert?(flashTicks+5)%20:0;
            drill=Math.max(0,drill-5);
            drillCooldown=Math.max(0,drillCooldown-5);
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel l)){index();return;}
            if(!configured())return;
            if(laboratory() && serviceable())StationRegister.compress(l,this);
            if(reserveDemand())work=Math.min(1024,work+rate());
            if(--delay>0)return;
            delay=5;
            if(volume==null){
                volume=Arrays.stream(cells).mapToObj(this::decode).toList();
                shell=Arrays.stream(skin).mapToObj(this::decode).toList();
                chunks=new HashSet<>();
                for(var p:volume)chunks.add(new ChunkPos(p));
                for(var p:shell)chunks.add(new ChunkPos(p));
            }
            for(var c:chunks)if(!l.hasChunk(c.x,c.z)){ready=false;return;}
            ready=true;
            damage.reset();
            for(var p:shell)damage.scan(l,p);
            checkGaps(l,damage);
            boolean leak=damage.fault==PressureConsole.Fault.OPEN;
            boolean weeping=damage.fault==PressureConsole.Fault.LEAK;
            boolean danger=weeping || damage.fault==PressureConsole.Fault.CRACK;
            // A pinhole admits one source every two seconds. A rupture fills whole
            // layers. The scheduler never follows a crack out into open water.
            trickle=weeping?trickle+5:0;
            int count=damage.trapped.size(),empty=0,top=Integer.MIN_VALUE,low=Integer.MAX_VALUE;
            for(var p:volume){
                var s=l.getBlockState(p);
                damage.equipment(l,p,s);
                if(water(s)){count++;top=Math.max(top,p.getY());}
                else if(s.isAir()){empty++;low=Math.min(low,p.getY());}
            }
            // Whole layers avoid two neighboring sources refilling a drained pocket.
            boolean drain=!leak && !danger && count>0 && work>=512;
            boolean seep=trickle>=40 && !drain;
            boolean flood=leak || seep;
            if(drain && !damage.trapped.isEmpty()){
                // Clear an enclosed recess with the current layer. Spending
                // a whole stroke on the recess alone would let the flooded
                // room refill its mouth before the next stroke, forever.
                for(var p:damage.trapped)
                    if(l.getBlockState(p).is(Blocks.WATER) && l.setBlock(p,Blocks.AIR.defaultBlockState(),UPDATE_CLIENTS|UPDATE_KNOWN_SHAPE))count--;
            }
            if(flood || drain){
                BlockPos drip=null;
                if(seep)for(var q:volume){
                    if(q.getY()!=low || !l.getBlockState(q).isAir())continue;
                    if(drip==null || q.distSqr(damage.at)<drip.distSqr(damage.at))drip=q;
                }
                for(var p:volume){
                    if(seep && !p.equals(drip))continue;
                    if(p.getY()!=(flood?low:top))continue;
                    var s=l.getBlockState(p);
                    if(flood?!s.isAir():!water(s))continue;
                    BlockState next=flood?Blocks.WATER.defaultBlockState():s.hasProperty(LOGGED)?
                        s.setValue(LOGGED,false):Blocks.AIR.defaultBlockState();
                    if(l.setBlock(p,next,UPDATE_CLIENTS|UPDATE_KNOWN_SHAPE)){
                        count+=flood?1:-1;
                        if(flood)empty--;else if(next.isAir())empty++;
                        if(seep)break;
                    }
                }
                if(seep)trickle=0;
                if(drain)work-=512;
                if(leak)work=0;
            }
            if(count==0 || danger)work=0;
            capacity=count+empty;
            metalCooldown=Math.max(0,metalCooldown-5);
            pipeCooldown=Math.max(0,pipeCooldown-5);
            if(leak && !breached && metalCooldown==0){
                l.playSound(null,damage.at,DiveAudio.STEEL_STRAIN.get(),SoundSource.BLOCKS,.87f,.94f);
                metalCooldown=120;
            }
            boolean running=!leak && !danger && (count>0 || drain);
            if(!pumping && running && pipeCooldown==0){
                l.playSound(null,worldPosition,DiveAudio.PIPE_SHAKE.get(),SoundSource.BLOCKS,.66f,1f);
                pipeCooldown=100;
            }
            pumping=running;
            watch(l);
            int atm=10+(int)Math.ceil(Math.max(1,l.getSeaLevel()-worldPosition.getY())*(double)count/Math.max(1,count+empty));
            if(count==0 && !leak && !danger && surge>0)atm+=Math.min(5,Math.min((110-surge)/5,(surge+11)/12));
            if(count!=wet||breached!=leak||atm!=pressure||unstable!=danger){
                wet=count;breached=leak;pressure=atm;unstable=danger;
                notifyUpdate();
            }
            index();
            instruments(l,count+empty);
        }
    }
}
