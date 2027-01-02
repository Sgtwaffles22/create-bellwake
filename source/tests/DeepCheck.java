package suitcheckmod;

import bellwake.*;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static suitcheckmod.OceanCheck.check;
import static suitcheckmod.AbyssWorldCheck.*;

/** Wet panes, delayed sounds, receiver signals and a live deep-water animal. */
final class DeepCheck {
    static Method method(Class<?> type,String name,Class<?>... args)throws Exception{
        var f=type.getDeclaredMethod(name,args);f.setAccessible(true);return f;
    }
    static void put(Object at,String key,Object value)throws Exception{
        var f=at.getClass().getDeclaredField(key);f.setAccessible(true);f.set(at,value);
    }
    static final class Sounds {
        final ArrayList<Long> taps=new ArrayList<>(),returns=new ArrayList<>(),calls=new ArrayList<>();
        Sounds(ServerLevel l,BlockPos at){
            NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition e)->{
                var id=e.getSound().value().getLocation();
                if(!id.getNamespace().equals("bellwake") || !at.closerToCenterThan(e.getPosition(),28))return;
                switch(id.getPath()){
                    case "deep.knock" -> taps.add(l.getGameTime());
                    case "radar.return" -> returns.add(l.getGameTime());
                    case "deep.hollowray" -> calls.add(l.getGameTime());
                }
            });
        }
    }
    static void glass(ServerLevel l,BlockPos glass,Direction inward,BilgePump.Drive pump,int wall)throws Exception{
        if(wall==10)return;
        var sounds=new Sounds(l,glass);
        var answer=method(BilgePump.Drive.class,"answer",ServerLevel.class,BlockPos.class);
        var here=glass.relative(inward);
        var audio=Class.forName("bellwake.DeepSounds");
        var tick=method(audio,"tick",LevelTickEvent.Post.class);
        var ping=method(audio,"ping",ServerLevel.class,BlockPos.class);
        long t=l.getGameTime();
        try{
            check(!(boolean)answer.invoke(pump,l,glass.relative(inward.getOpposite())),
                "no knocker outside surveyed room");
            check((boolean)answer.invoke(pump,l,here) && !(boolean)answer.invoke(pump,l,here),
                "one knock pair pending on real wet pane");
            ping.invoke(null,l,here);ping.invoke(null,l,here);
            int high=0;
            for(int i=0;i<120;i++){
                now(l,t+i);pump.tick();tick.invoke(null,new LevelTickEvent.Post(()->true,l));
                high=Math.max(high,pump.pressure());
                if(pump.alarm())throw new AssertionError("false surge alarm");
            }
            check(sounds.taps.equals(List.of(t,t+11)),"two knocks exactly eleven ticks apart "+wall);
            check(sounds.returns.size()>=1 && sounds.returns.size()<=2 && sounds.returns.getFirst()-t>=30 &&
                sounds.returns.getFirst()-t<=57 && (sounds.returns.size()==1 ||
                sounds.returns.getLast()-sounds.returns.getFirst()==17),"sonar answered once with optional lower echo "+wall);
            check(high==(wall==-4?15:10) && pump.pressure()==10,
                "transient dry pressure only at trench "+wall+" peak "+high);
        }finally{now(l,t);}
    }
    static void water(ServerLevel l,BlockPos deck)throws Exception{
        if(l.getMinBuildHeight()>-1000)return;
        var audio=Class.forName("bellwake.DeepSounds");
        var ping=method(audio,"ping",ServerLevel.class,BlockPos.class);
        var strongest=method(audio,"strongest",ServerLevel.class,Vec3.class);
        var tick=method(audio,"tick",LevelTickEvent.Post.class);
        var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("bellwake:hollowray"));
        var phase=method(Hollowray.class,"phase");
        // Isolate the light test from the still-turning hand crank in the archive.
        var site=deck.above(44);
        // Explicitly load the fixture, then check no new chunks during pursuit.
        for(int dx:new int[]{-32,-16,0,16,32})for(int dz:new int[]{-32,-16,0,16,32})l.getChunkAt(site.offset(dx,0,dz));
        var at=site.north(10);
        check(SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,at,l.random),"open ocean below 1000 metres allows a ray");
        check(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,at.atY(l.getSeaLevel()-1000),l.random) &&
            !SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,deck.east(7).above(2),l.random),
            "no shallow or dry spawn");
        long t=l.getGameTime();
        var sounds=new Sounds(l,site);
        var player=FakePlayerFactory.getMinecraft(l);
        player.moveTo(site.getCenter());
        try{
            var memory=method(audio,"sea",ServerLevel.class).invoke(null,l);
            var listen=method(audio,"listen",ServerLevel.class,ServerPlayer.class);
            var lamp=site.west(9);
            var before=l.getBlockState(lamp);
            l.setBlockAndUpdate(lamp,block("industrial_floodlight").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.EAST));
            listen.invoke(memory,l,player);
            var focus=strongest.invoke(null,l,site.getCenter());
            if(focus==null || !field(focus,"at").equals(site))
                System.out.println("READING "+focus+" listener "+player.position()+" lamp "+lamp+" state "+
                    l.getBlockState(lamp)+" entity "+l.getBlockEntity(lamp)+" loaded "+
                    l.getChunkSource().getChunkNow(lamp.getX()>>4,lamp.getZ()>>4)+" target "+l.getFluidState(site)+
                    " sounds "+field(memory,"noises"));
            check(focus!=null && field(focus,"kind").toString().equals("LAMP") && field(focus,"at").equals(site),
                "beam in water produces a light contact");
            l.setBlockAndUpdate(lamp,before);
            now(l,t+50);
            check(strongest.invoke(null,l,site.getCenter())==null,"extinguished beam expires");
            var shaft=site.east(4);var original=l.getBlockState(shaft);
            var motor=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor"));
            l.setBlockAndUpdate(shaft,motor.defaultBlockState().setValue(FACING,Direction.EAST));
            var drive=(KineticBlockEntity)l.getBlockEntity(shaft);
            for(int i=0;i<30;i++)drive.tick();
            listen.invoke(memory,l,player);
            focus=strongest.invoke(null,l,site.getCenter());
            check(focus!=null && field(focus,"kind").toString().equals("MACHINE"),"turning Create motor is audible");
            l.setBlockAndUpdate(shaft,original);
            ping.invoke(null,l,site);
            check(field(strongest.invoke(null,l,site.getCenter()),"kind").toString().equals("SONAR"),
                "active ping takes priority over nearby machinery");
            var ray=(Hollowray)type.create(l);
            ray.moveTo(at.getCenter());ray.setPersistenceRequired();
            check(l.addFreshEntity(ray),"ray enters loaded water");
            int chunks=l.getChunkSource().getLoadedChunksCount();
            put(ray,"rest",0);
            int flare=0,dive=0,peel=0;
            for(int i=0;i<72;i++){
                now(l,t+51+i);
                tick.invoke(null,new LevelTickEvent.Post(()->true,l));
                l.tickNonPassenger(ray);
                int state=(int)phase.invoke(ray);
                if(state==2)flare++;if(state==3)dive++;if(state==4)peel++;
                if(!ray.isAlive() || !ray.isInWater())throw new AssertionError("ray left ocean");
            }
            check(flare==33 && dive==27 && peel>0 && !sounds.calls.isEmpty(),
                "warned charge and retreat "+flare+"/"+dive+"/"+peel);
            check(ray.getZ()>site.getZ()+6 && Math.abs(ray.getX()-site.getX())<6 &&
                l.getChunkSource().getLoadedChunksCount()==chunks,"crosses the ping on its original heading without chunk loads");
            ray.moveTo(at.getCenter());
            put(ray,"heading",new Vec3(0,0,1));
            method(Hollowray.class,"phase",int.class,int.class).invoke(ray,3,25);
            var barrier=at.south(4);
            var plate=l.getBlockState(barrier);l.setBlockAndUpdate(barrier,Blocks.IRON_BLOCK.defaultBlockState());
            for(int i=0;i<7;i++)l.tickNonPassenger(ray);
            check((int)phase.invoke(ray)==4 && ray.getZ()<barrier.getZ() && l.getBlockState(barrier).is(Blocks.IRON_BLOCK),
                "charge breaks off at solid hull");
            l.setBlockAndUpdate(barrier,plate);
            ray.moveTo(at.atY(l.getSeaLevel()-995).getCenter());
            l.tickNonPassenger(ray);
            check(ray.isRemoved(),"no persistence above the abyssal band");
        }finally{now(l,t);}
    }
}
