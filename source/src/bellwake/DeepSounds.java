package bellwake;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** A short, per-level acoustic memory. No chunk tickets, world references or global audio. */
final class DeepSounds {
    private static final Map<ServerLevel,DeepSounds> SEAS=new WeakHashMap<>();
    private static DeepSounds sea(ServerLevel l){return SEAS.computeIfAbsent(l,k->new DeepSounds());}
    enum Kind {
        LAMP(42),MACHINE(60),BELL(68),SONAR(112);
        final int radius;
        Kind(int radius){this.radius=radius;}
    }
    record Noise(BlockPos at,Kind kind,long expiry){}
    private final LinkedHashMap<BlockPos,Noise> noises=new LinkedHashMap<>();
    private record Return(long when,BlockPos pos,int note){}
    private final PriorityQueue<Return> events=new PriorityQueue<>(Comparator.comparingLong(Return::when));
    private final Map<UUID,Long> nextSpawn=new HashMap<>();

    private void mark(ServerLevel l,BlockPos p,Kind kind,int duration){
        if(l.getSeaLevel()-p.getY()<940)return;
        var old=noises.get(p);
        if(old!=null && old.kind.ordinal()>kind.ordinal() && old.expiry>l.getGameTime())return;
        if(noises.size()>=256)noises.pollFirstEntry();
        p=p.immutable();
        noises.putLast(p,new Noise(p,kind,l.getGameTime()+duration));
    }
    static Noise strongest(ServerLevel l,Vec3 here){
        double high=0;
        Noise best=null;
        for(var source:sea(l).noises.values()){
            if(source.expiry<=l.getGameTime() || !l.hasChunkAt(source.at))continue;
            double distance=source.at.distToCenterSqr(here);
            if(distance>source.kind.radius*source.kind.radius)continue;
            double weight=(source.kind.ordinal()+1)/(1+Math.sqrt(distance)/36);
            if(weight>high){best=source;high=weight;}
        }
        return best;
    }
    static void cabin(ServerLevel l,DivingBell bell,BellEquipment gear){
        if(!gear.powered() || (!gear.lit() && gear.quiet))return;
        // The hush coil damps the transmission. It cannot hide a searchlight.
        sea(l).mark(l,bell.blockPosition(),gear.quiet?Kind.LAMP:Kind.BELL,25);
    }
    static void ping(ServerLevel l,BlockPos origin){
        int depth=l.getSeaLevel()-origin.getY();
        if(depth<250)return;
        var water=sea(l);
        var last=water.noises.get(origin);
        if(last!=null && last.kind==Kind.SONAR && last.expiry>l.getGameTime()+100)return;
        water.mark(l,origin,Kind.SONAR,220);
        if(water.events.size()>120 || depth<940 && l.random.nextInt(4)!=0)return;
        long echo=l.getGameTime()+30+l.random.nextInt(28);
        var at=origin.relative(Direction.from2DDataValue(l.random.nextInt(4)),4).immutable();
        if(water.events.stream().anyMatch(e->(e.note==0 || e.note==3) && e.pos.closerThan(at,28)))return;
        water.events.add(new Return(echo,at,0));
        if(depth>=940 && l.random.nextBoolean())water.events.add(new Return(echo+17,at,3));
    }
    static boolean knock(ServerLevel l,BlockPos glass){
        var water=sea(l);
        if(water.events.size()>120 || water.events.stream().anyMatch(e->e.note==2 && e.pos.closerThan(glass,24)))
            return false;
        water.events.add(new Return(l.getGameTime(),glass.immutable(),1));
        water.events.add(new Return(l.getGameTime()+11,glass.immutable(),2));
        return true;
    }
    private void play(ServerLevel l,Return r){
        if(!l.hasChunkAt(r.pos))return;
        if(r.note==0 || r.note==3){
            l.playSound(null,r.pos,DiveAudio.RETURN.get(),SoundSource.AMBIENT,r.note==0?.62f:.41f,r.note==0?.79f:.55f);
        }else{
            var state=l.getBlockState(r.pos);
            if(!state.is(Bellwake.WINDOW.get()))return;
            var wet=ObservationWindow.waterFace(l,r.pos,state);
            if(wet==null)return;
            l.playSound(null,r.pos,DiveAudio.TAP.get(),SoundSource.AMBIENT,.95f,r.note==1?.94f:.8f);
            var p=r.pos.relative(wet).getCenter();
            l.sendParticles(ParticleTypes.BUBBLE,p.x,p.y,p.z,5,.16,.15,.16,.025);
        }
    }
    private void listen(ServerLevel l,ServerPlayer p){
        if(Headlamps.lit(p) && p.isInWater())mark(l,p.blockPosition(),Kind.LAMP,44);
        int cx=p.getBlockX()>>4,cz=p.getBlockZ()>>4;
        for(int x=cx-2;x<=cx+2;x++)for(int z=cz-2;z<=cz+2;z++){
            var c=l.getChunkSource().getChunkNow(x,z);
            if(c==null)continue;
            for(var be:c.getBlockEntities().values()){
                var q=be.getBlockPos();
                if(be.isRemoved() || !q.closerToCenterThan(p.position(),36))continue;
                if(be instanceof IndustrialFloodlight.Fixture && be.getBlockState().getValue(IndustrialFloodlight.LIT)){
                    var beam=q.relative(be.getBlockState().getValue(IndustrialFloodlight.HORIZONTAL_FACING),9);
                    if(l.hasChunkAt(beam) && l.getFluidState(beam).is(FluidTags.WATER))mark(l,beam,Kind.LAMP,44);
                }else if(be instanceof KineticBlockEntity motor && motor.getSpeed()!=0){
                    mark(l,q,Kind.MACHINE,44);
                }
            }
        }
    }
    private void encounter(ServerLevel l,ServerPlayer p){
        if(p.isCreative() || l.getDifficulty()==Difficulty.PEACEFUL || !l.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
             || nextSpawn.getOrDefault(p.getUUID(),0L)>l.getGameTime())return;
        var noise=strongest(l,p.position());
        nextSpawn.put(p.getUUID(),l.getGameTime()+400);
        if(l.random.nextInt(noise==null?8:noise.kind==Kind.SONAR?1:3)!=0
             || !l.getEntitiesOfClass(Hollowray.class,p.getBoundingBox().inflate(128)).isEmpty())return;
        if(Hollowray.approach(l,p)){
            for(var listener:l.players())if(listener.distanceToSqr(p)<128*128)
                nextSpawn.put(listener.getUUID(),l.getGameTime()+2400+l.random.nextInt(1200));
        }
    }
    static void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel l))return;
        var water=sea(l);
        long now=l.getGameTime();
        while(!water.events.isEmpty() && water.events.peek().when<=now)water.play(l,water.events.remove());
        if(now%20==0){
            water.noises.values().removeIf(n->n.expiry<=now);
            water.nextSpawn.values().removeIf(t->t<=now);
        }
        if(l.getMinBuildHeight()>l.getSeaLevel()-1002)return;
        for(var p:l.players()){
            if(!p.isAlive() || p.isSpectator() || l.getSeaLevel()-p.getY()<965 || (p.getId()+now)%40!=0)continue;
            water.listen(l,p);
            water.encounter(l,p);
        }
    }
}
