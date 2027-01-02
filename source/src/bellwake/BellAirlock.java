package bellwake;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

/** One pressure vessel per generated collar. Values are tenths of an atmosphere.
 * Never save a permission to transfer. Recheck the actual shell, water and riders. */
final class BellAirlock {
    static final int DRY=10;
    private static final int VOLUME=4*5*5;
    private final BlockPos pad;
    boolean installed;
    int chamber=-1, station=DRY;
    private float work;
    private boolean reversing,regulated;
    private record Survey(int wet,int opened){}
    BellAirlock(BlockPos pad){this.pad=pad;}

    void read(CompoundTag tag){
        installed=tag.getBoolean("BellHouse");
        chamber=tag.contains("LockAtm")?Math.max(-1,tag.getInt("LockAtm")):-1;
        station=Math.max(DRY,tag.getInt("RoomAtm"));
    }
    void write(CompoundTag tag){
        if(!installed)return;
        tag.putBoolean("BellHouse",true);
        tag.putInt("LockAtm",chamber);
        tag.putInt("RoomAtm",station);
    }
    int sea(ServerLevel level){return DRY+Math.max(0,level.getSeaLevel()-pad.getY()-1);}
    void sampleRoom(ServerLevel level){
        int cabin=BilgePump.Drive.roomPressure(level,pad.below(5));
        if(cabin>DRY){station=cabin;regulated=true;return;}
        if(regulated){station=DRY;regulated=false;}
        // The landing shaft is the station-side pressure tap. A wet tap admits
        // outside pressure, then the regulator bleeds it off once repaired.
        boolean wet=false;
        for(int i=1;i<=5;i++)if(!level.getFluidState(pad.below(i)).isEmpty()){wet=true;break;}
        station=wet?Math.min(sea(level),station+24):Math.max(DRY,station-4);
    }
    private Survey inspect(ServerLevel level){
        var start=pad.offset(-3,0,-3);
        var end=pad.offset(3,5,3);
        if(!level.hasChunksAt(start,end))return null;
        int wet=0,opened=0;
        for(var at:BlockPos.betweenClosed(start,end)){
            int h=at.getY()-pad.getY();
            int r=Math.max(Math.abs(at.getX()-pad.getX()),Math.abs(at.getZ()-pad.getZ()));
            var s=level.getBlockState(at);
            if(h==5 && r<=1){
                if(!s.is(Bellwake.SHUTTER.get()))return null;
                if(s.getValue(OPEN))opened++;
            }else if(h==0 || h==5 || r==3){
                if(!s.getFluidState().isEmpty() || !s.isCollisionShapeFullBlock(level,at))return null;
            }else if(s.is(Blocks.WATER))wet++;
            else if(!s.isAir())return null;
        }
        return new Survey(wet,opened);
    }
    boolean clearForRescue(ServerLevel level,DivingBell bell){
        return !installed || inspect(level)!=null && level.getEntitiesOfClass(LivingEntity.class,
            new AABB(pad.above()).inflate(2,0,2).expandTowards(0,4,0),
            e->e.isAlive() && !e.isSpectator() && e.getVehicle()!=bell).isEmpty();
    }
    boolean safe(ServerLevel level,DivingBell bell){
        if(!installed)return true;
        var v=inspect(level);
        return v!=null && v.opened==0 && v.wet==0 && chamber==station && station==DRY && bell.cabinAtm()==station;
    }
    private void shutter(ServerLevel level,boolean opening){
        // Both outside rows move first on closing. Leave a central cable slot until last.
        for(int i=0;i<2;i++){
            boolean center=opening ? i==0 : i==1;
            boolean changed=false;
            for(var p:BlockPos.betweenClosed(pad.offset(-1,5,-1),pad.offset(1,5,1))){
                if((p.getX()==pad.getX())!=center)continue;
                var s=level.getBlockState(p);
                if(s.getValue(OPEN)==opening)continue;
                level.setBlock(p,s.setValue(OPEN,opening),Block.UPDATE_ALL);
                changed=true;
            }
            if(changed)break;
        }
    }
    private void pump(ServerLevel level,boolean fill){
        // Fill from the floor, drain from the top. Only air and plain water can change.
        for(int i=0;i<4;i++){
            int h=fill?1+i:4-i;
            boolean changed=false;
            for(var at:BlockPos.betweenClosed(pad.offset(-2,h,-2),pad.offset(2,h,2))){
                var s=level.getBlockState(at);
                if(fill?!s.isAir():!s.is(Blocks.WATER))continue;
                level.setBlock(at,(fill?Blocks.WATER:Blocks.AIR).defaultBlockState(),Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
                changed=true;
            }
            if(changed)break;
        }
    }
    // Pump work scales with actual Create speed. The water and pressure checks are
    // independent, so a stalled or damaged hatch cannot time out into a safe state.
    int cycle(ServerLevel level,DivingBell bell,float speed,boolean depart){
        if(!installed)return DockingCollar.OPEN;
        var v=inspect(level);
        if(v==null)return DockingCollar.OBSTRUCTED;
        int outside=sea(level);
        if(chamber<0 || v.opened>0)chamber=outside;
        if(depart && v.opened==9 && v.wet==VOLUME){
            work=0;
            return DockingCollar.OPEN;
        }
        if(!depart && v.opened==0 && v.wet==0 && chamber==station && station==DRY && bell.cabinAtm()==DRY)
            return DockingCollar.OPEN;
        if(speed<=0)return DockingCollar.UNPOWERED;
        if(!level.getEntitiesOfClass(LivingEntity.class,new AABB(pad.above()).inflate(2,0,2).expandTowards(0,4,0),
                e->e.isAlive() && !e.isSpectator() && e.getVehicle()!=bell).isEmpty())return DockingCollar.OBSTRUCTED;
        if(depart!=reversing){work=0;reversing=depart;}
        work+=speed;
        if(work<128)return DockingCollar.CYCLING;
        work-=128;
        int target=depart?outside:DRY;
        if(v.opened>0 && (!depart || v.wet<VOLUME)){
            shutter(level,false);
            bell.playSound(DiveAudio.ENGAGE.get(),.65f,.8f);
        }else if(depart?v.wet<VOLUME:v.wet>0){
            pump(level,depart);
            bell.playSound(DiveAudio.BUBBLES.get(),.45f,1);
        }else if(chamber!=target){
            chamber+=Mth.clamp(target-chamber,-100,100);
        }else if(depart){
            shutter(level,true);
            bell.playSound(DiveAudio.ENGAGE.get(),.65f,1);
        }
        return DockingCollar.CYCLING;
    }
}
