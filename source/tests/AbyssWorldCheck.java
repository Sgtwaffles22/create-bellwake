package suitcheckmod;

import bellwake.*;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static suitcheckmod.OceanCheck.check;

/** Exercise the real survey cursor before any of these chunks exist. */
final class AbyssWorldCheck {
    static Object field(Object target,String name)throws Exception{
        var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);
    }
    static long now(ServerLevel l,long t){
        ((net.minecraft.world.level.storage.ServerLevelData)l.getLevelData()).setGameTime(t);
        return t;
    }
    // The headless harness advances synthetic ticks without sleeping. Wait
    // between them for the actual worldgen worker, never inside advance().
    static void waitForTerrain(ServerLevel l)throws Exception{
        var work=Class.forName("bellwake.AcousticSurvey").getDeclaredField("WORK");
        work.setAccessible(true);
        var queue=((Map<?,?>)work.get(null)).get(l);
        if(queue!=null && field(queue,"pending") instanceof java.util.concurrent.CompletableFuture<?> job)
            job.get(30,java.util.concurrent.TimeUnit.SECONDS);
    }
    static BlockPos handSurvey(ServerLevel l,BlockPos source)throws Exception{
        var from=source.atY(l.getSeaLevel()+26);
        var crank=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:hand_crank"));
        var base=l.getBlockState(from);var back=l.getBlockState(from.north());
        l.setBlockAndUpdate(from,block("hydrophone").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH));
        l.setBlockAndUpdate(from.north(),crank.defaultBlockState().setValue(FACING,Direction.NORTH));
        var handle=(HandCrankBlockEntity)l.getBlockEntity(from.north());
        var listener=(Hydrophone.Listener)l.getBlockEntity(from);
        var advance=Class.forName("bellwake.AcousticSurvey").getDeclaredMethod("advance",ServerLevel.class);
        advance.setAccessible(true);
        long t=l.getGameTime(),peak=0,total=0;
        try{
            for(int i=0;i<20;i++){handle.tick();listener.tick();}
            int count=l.getChunkSource().getLoadedChunksCount();
            handle.turn(false);
            int ticks=0;
            do{
                now(l,t+ ++ticks);
                handle.tick();listener.tick();
                if((boolean)field(listener,"searching") && field(listener,"target")!=null)
                    throw new AssertionError("provisional contact during sweep");
                long a=System.nanoTime();
                advance.invoke(null,l);
                long ms=System.nanoTime()-a;
                peak=Math.max(peak,ms);total+=ms;
                waitForTerrain(l);
            }while(((boolean)field(listener,"searching") || listener.getSpeed()!=0) && ticks<2400);
            System.out.printf(Locale.ROOT,"HAND SURVEY %d ticks, %.1f ms total, %.1f ms peak%n",ticks,total/1e6,peak/1e6);
            var target=field(listener,"target");
            check(ticks<2400 && listener.getSpeed()==0 && (int)field(listener,"hold")>0 &&
                l.getBlockState(from).getAnalogOutputSignal(l,from)==0 && !l.getBlockState(from).getValue(LIT),
                "single hand turn retains reading after sweep with no phantom power");
            check(l.getChunkSource().getLoadedChunksCount()==count,"manual survey does not load distant chunks");
            for(int i=0;i<170;i++){now(l,l.getGameTime()+1);handle.tick();listener.tick();}
            check(field(listener,"target")==null && (int)field(listener,"hold")==0,"reading expires after eight seconds");
            if(target==null)return null;
            var pos=target.getClass().getDeclaredMethod("pos");pos.setAccessible(true);
            var point=(BlockPos)pos.invoke(target);
            System.out.println("OBSERVED STATIONS "+target);
            return point;
        }finally{
            now(l,t);
            l.setBlockAndUpdate(from.north(),back);l.setBlockAndUpdate(from,base);
        }
    }
    static BlockPos survey(ServerLevel l,BlockPos from,String name)throws Exception{
        var api=Class.forName("bellwake.AcousticSurvey");
        var band=Class.forName("bellwake.AcousticSurvey$Band");
        var listen=api.getDeclaredMethod("listen",ServerLevel.class,BlockPos.class,band);
        var advance=api.getDeclaredMethod("advance",ServerLevel.class);
        listen.setAccessible(true);advance.setAccessible(true);
        var value=Arrays.stream(band.getEnumConstants()).filter(e->e.toString().equals(name)).findFirst().orElseThrow();
        int loaded=l.getChunkSource().getLoadedChunksCount();
        var job=listen.invoke(null,l,from,value);
        var done=job.getClass().getDeclaredField("done");done.setAccessible(true);
        var match=job.getClass().getDeclaredField("match");match.setAccessible(true);
        int ticks=0;
        while(!done.getBoolean(job) && ticks++<2048){advance.invoke(null,l);waitForTerrain(l);}
        check(done.getBoolean(job) && l.getChunkSource().getLoadedChunksCount()==loaded,name+" search finished in "+ticks+" steps without loading chunks");
        var result=match.get(job);
        if(result==null)return null;
        var pos=result.getClass().getDeclaredMethod("pos");pos.setAccessible(true);
        var kind=result.getClass().getDeclaredMethod("kind");kind.setAccessible(true);
        var point=(BlockPos)pos.invoke(result);
        String path=kind.invoke(result).toString();
        System.out.println("OBSERVED "+name+" "+path+" "+point);
        return point;
    }
    static Block block(String name){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:"+name));}
    static void savedStart(ServerLevel l,net.minecraft.world.level.chunk.ChunkAccess origin,
                           StructureStart start,String id)throws Exception{
        var hit=Class.forName("bellwake.AcousticSurvey$Hit");
        var create=hit.getDeclaredConstructor(ChunkPos.class,Structure.class,StructurePiece.class,String.class);
        create.setAccessible(true);
        var prediction=create.newInstance(origin.getPos(),start.getStructure(),start.getPieces().getFirst(),id);
        var verify=DeepCheck.method(hit,"verify",ChunkScanAccess.class);
        // Feed the real chunk format to the same streaming visitor used for
        // unloaded regions. Mutate only the serialized test copy.
        var tag=ChunkSerializer.write(l,origin);
        ChunkScanAccess scan=(pos,visitor)->{
            if(!pos.equals(origin.getPos()))throw new AssertionError("wrong chunk");
            tag.acceptAsRoot(visitor);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        };
        check(((java.util.concurrent.CompletableFuture<?>)verify.invoke(prediction,scan)).join()==prediction,
            "stored start confirmed from real NBT "+id);
        tag.getCompound("structures").getCompound("starts").remove(id);
        check(((java.util.concurrent.CompletableFuture<?>)verify.invoke(prediction,scan)).join()==null,
            "no ghost signal from explored chunk without "+id);
    }
    static void visit(ServerLevel l,String id,BlockPos predicted)throws Exception{
        var reg=l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder=reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,ResourceLocation.parse("bellwake:"+id)));
        var startPoint=predicted==null?new BlockPos(-336,63,-864):predicted;
        var found=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(holder),startPoint,35,false);
        check(found!=null,id+" located");
        var origin=l.getChunkAt(found.getFirst());
        var start=origin.getStartForStructure(holder.value());
        check(start!=null && start.isValid(),id+" valid natural start at "+origin.getPos());
        savedStart(l,origin,start,"bellwake:"+id);
        var box=start.getBoundingBox();
        box.intersectingChunks().forEach(p->l.getChunk(p.x,p.z));
        if(id.equals("sunken_cargo")){
            BlockPos load=origin.getPos().getMiddleBlockPosition(box.minY()+4);
            check(predicted==null || load.equals(predicted),"freight bearing resolves to lifting eye "+load);
            check(l.getBlockState(load).is(block("sunken_freight")) && l.getFluidState(load).is(FluidTags.WATER),"natural heavy load waterlogged");
            for(int dy=1;dy<=3;dy++)check(l.getFluidState(load.above(dy)).is(FluidTags.WATER),"clear hoist above freight "+dy);
            l.destroyBlock(load,false);
            var log=Class.forName("bellwake.Salvage$Recovered");
            var get=log.getDeclaredMethod("get",ServerLevel.class);get.setAccessible(true);
            var history=(net.minecraft.world.level.saveddata.SavedData)get.invoke(null,l);
            var tag=history.save(new net.minecraft.nbt.CompoundTag(),l.registryAccess());
            check(history.isDirty() && Arrays.equals(tag.getLongArray("Loads"),new long[]{load.asLong()}),
                "removed natural cargo recorded for unloaded chunk");
            var factory=log.getDeclaredField("FACTORY");factory.setAccessible(true);
            var copy=((net.minecraft.world.level.saveddata.SavedData.Factory<?>)factory.get(null))
                .deserializer().apply(tag,l.registryAccess());
            check(copy.save(new net.minecraft.nbt.CompoundTag(),l.registryAccess()).equals(tag),"recovered case round trip");
            if(predicted!=null)check(!predicted.equals(survey(l,new BlockPos(-336,63,-864),"FREIGHT")),
                "removed load dropped from cached bearing");
            return;
        }
        var deck=origin.getPos().getMiddleBlockPosition(box.minY()+11);
        check(predicted==null || predicted.equals(deck),"distress bearing resolves to laboratory deck "+deck);
        testLab(l,deck);
    }
    // Three JVMs share only a disposable on-disk lab. Start on the old JAR
    // before loading the exact chunks on the new one. The signpost prevents
    // a fresh terrain prediction from masquerading as a successful upgrade.
    static void restart(ServerLevel l,String mode)throws Exception{
        var deck=new BlockPos(1208,43,-344);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)
            l.getChunkAt(deck.offset(x*16,0,z*16));
        while(l.getChunkSource().pollTask()){}
        var marker=deck.above(15);
        var archive=deck.offset(4,2,3);
        var fly=deck.offset(7,1,2);
        var reader=deck.offset(10,2,2);
        var pane=deck.offset(-9,2,5);
        check(l.getBlockState(archive).is(block("research_archive")),"natural test lab archive present");
        if(mode.equals("baseline")){
            check(l.getBlockState(fly).is(RestorationCheck.block("create:hand_crank")) && l.isEmptyBlock(reader)
                && !l.getBlockState(archive).toString().contains("restored="),"13.14 lab layout before upgrade");
            l.setBlockAndUpdate(marker,Blocks.YELLOW_GLAZED_TERRACOTTA.defaultBlockState());
            return;
        }
        check(l.getBlockState(marker).is(Blocks.YELLOW_GLAZED_TERRACOTTA),"loaded saved chunks from the original process");
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        if(mode.equals("commission")){
            var oldHandle=l.getBlockState(fly);
            check(oldHandle.is(RestorationCheck.block("create:hand_crank")) && l.isEmptyBlock(reader)
                && l.getBlockState(archive).toString().contains("restored=false")
                && l.getBlockState(pane.below()).toString().contains("braced=false"),"old crank kept, new archive and hull states default safely");
            // An ordinary retrofit. Leave the original bilge and its volume data in place.
            l.setBlockAndUpdate(fly,block("reserve_flywheel").defaultBlockState().setValue(facing,Direction.EAST));
            l.setBlockAndUpdate(fly.east(),oldHandle);
            l.setBlockAndUpdate(reader.below(),Blocks.DARK_OAK_PLANKS.defaultBlockState());
            l.setBlockAndUpdate(reader,block("black_box_reader").defaultBlockState().setValue(facing,Direction.WEST));
            l.setBlockAndUpdate(reader.east(),oldHandle);
            testLab(l,deck);
            l.setBlockAndUpdate(pane,l.getBlockState(pane).setValue(bellwake.HullBand.BRACED,true));
            return;
        }
        check(l.getBlockState(archive).toString().contains("restored=true") &&
            RestorationCheck.output(l,archive)>=6,"restored archive and stored air survived disk reload");
        var type=Class.forName("bellwake.StationRegister");
        var get=type.getDeclaredMethod("get",ServerLevel.class);get.setAccessible(true);
        var saved=(net.minecraft.world.level.saveddata.SavedData)get.invoke(null,l);
        var site=saved.save(new net.minecraft.nbt.CompoundTag(),l.registryAccess()).getList("Stations",10).getCompound(0);
        check(site.getLong("Deck")==deck.asLong() && site.getUUID("Owner").equals(FakePlayerFactory.getMinecraft(l).getUUID())
            && site.getFloat("AirWork")>=8000 && site.getFloat("AirWork")<=19200,"same keeper and air credit after process restart");
        check(l.getBlockState(pane).getValue(bellwake.HullBand.BRACED) && RestorationCheck.output(l,fly)>0,
            "hull band and reserve survived disk reload");
        check(RestorationCheck.output(l,reader)==1 && l.getBlockEntity(reader).saveWithoutMetadata(l.registryAccess()).getInt("Collection")==4,
            "crew recording retained and silent after disk reload");
        check(deck.above(6).equals(survey(l,deck.west(40),"STATIONS")),"restored hydrophone contact survives restart");
    }
    static void testLab(ServerLevel l,BlockPos deck)throws Exception{
        var log=(LecternBlockEntity)l.getBlockEntity(deck.offset(8,1,-3));
        var last=(BarrelBlockEntity)l.getBlockEntity(deck.offset(4,1,3));
        check(log!=null && log.hasBook() && log.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size()==3
            && last.getItem(0).get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size()==3,"two signed lab journals");
        for(var pos:List.of(deck.offset(9,1,-3),deck.offset(-10,2,3))){
            var barrel=(BarrelBlockEntity)l.getBlockEntity(pos);
            barrel.unpackLootTable(null);
            check(barrel.countItem(block("observation_window").asItem())>=2,"enough replacement panes in "+pos);
            check(barrel.countItem(RestorationCheck.item("bellwake:hull_band").getItem())==2,"two hull bands beside replacement panes");
        }
        var pump=deck.offset(4,1,2);
        var gate=deck.offset(5,1,0);
        var archive=pump.south().above();
        var wet=(BilgePump.Drive)l.getBlockEntity(pump);
        var dry=(BilgePump.Drive)l.getBlockEntity(pump.east(2));
        var drive=(HandCrankBlockEntity)l.getBlockEntity(pump.west());
        var door=(Bulkhead.Drive)l.getBlockEntity(gate);
        var player=FakePlayerFactory.getMinecraft(l);
        var aisle=archive.west(2).below();
        player.moveTo(aisle.getBottomCenter());
        var hit=l.clip(new ClipContext(player.getEyePosition(),archive.getCenter(),
            ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
        check(hit.getBlockPos().equals(archive) && hit.getDirection()==Direction.WEST &&
            l.noCollision(player,player.getBoundingBox()),"archive reachable from the open crank aisle");
        Runnable open=()->l.getBlockState(archive).useWithoutItem(l,player,hit);
        Runnable frame=()->{drive.tick();wet.tick();dry.tick();door.tick();};
        for(int i=0;i<25;i++)frame.run();
        check(wet.breached() && wet.alarm() && !dry.alarm() && !l.getBlockState(gate).getValue(OPEN),"flood contained by interlock");
        check(l.getFluidState(deck.west(9)).is(FluidTags.WATER) && l.getFluidState(deck.east(9)).is(FluidTags.WATER),"both swim wells open");
        open.run();check(!l.getBlockState(archive).getValue(OPEN),"archive sealed while flooded");
        var north=deck.offset(-9,2,-5);
        var crack=l.getBlockState(north).is(Blocks.WATER)?north:deck.offset(-9,2,5);
        for(var pos:List.of(crack,crack.above())){
            check(l.getBlockState(pos).is(Blocks.WATER),"real window breach "+pos);
            l.setBlockAndUpdate(pos,block("observation_window").defaultBlockState().setValue(HORIZONTAL_FACING,crack==north?Direction.NORTH:Direction.SOUTH));
            for(int i=0;i<24;i++){drive.turn(false);frame.run();}
            if(pos==crack)check(wet.breached(),"one pane cannot seal two holes");
        }
        for(int i=0;i<360;i++){
            drive.turn(false);frame.run();
            if(i%30==0)for(var q:BlockPos.betweenClosed(deck.offset(-12,0,-7),deck.offset(5,5,7))){
                var fluid=l.getFluidState(q);
                if(!fluid.isEmpty())fluid.tick(l,q);
            }
        }
        check(wet.getSpeed()!=0 && !wet.alarm() && wet.pressure()==10 && !dry.alarm()
            && l.isEmptyBlock(deck.west(9).above()) && l.getBlockState(gate).getValue(OPEN),"both windows replaced, powered drainage and gate release");
        for(int i=0;i<50;i++)frame.run();
        open.run();check(!l.getBlockState(archive).getValue(OPEN),"no archive access without power");
        for(int i=0;i<20;i++){drive.turn(false);frame.run();}
        var lens=BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:echo_lens"));
        int before=player.getInventory().countItem(lens);
        open.run();open.run();
        check(l.getBlockState(archive).getValue(OPEN) && player.getInventory().countItem(lens)==before+1,"experimental lens granted exactly once");
        var main=InteractionHand.MAIN_HAND;
        player.getInventory().selected=8;
        check(player.getMainHandItem().isEmpty(),"empty test hand leaves recovered loot in inventory");
        var charter=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:station_charter")),2);
        player.getAbilities().instabuild=false;
        player.setItemInHand(main,charter);
        Runnable use=()->l.getBlockState(archive).useItemOn(player.getMainHandItem(),l,player,main,hit);
        for(int i=0;i<25;i++)frame.run();
        use.run();
        check(charter.getCount()==2,"archive cannot commission without shaft power");
        for(int i=0;i<20;i++){drive.turn(false);frame.run();}
        var pane=l.getBlockState(crack);
        l.setBlockAndUpdate(crack,Blocks.WATER.defaultBlockState());
        use.run();
        check(charter.getCount()==2,"even a same-tick breach prevents commissioning");
        l.setBlockAndUpdate(crack,pane.setValue(ObservationWindow.DAMAGE,1));
        use.run();
        check(charter.getCount()==2,"cracked pane cannot serve as a permanent seal");
        l.setBlockAndUpdate(crack,pane);
        for(int i=0;i<20;i++){drive.turn(false);frame.run();}
        use.run();use.run();
        var machine=l.getBlockState(archive);
        check(charter.getCount()==1 && machine.getLightEmission(l,archive)==11 &&
            machine.getAnalogOutputSignal(l,archive)==1,"archive charter consumed once and turned into an air station");
        for(int i=0;i<690;i++){drive.turn(false);frame.run();}
        check(l.getBlockState(archive).getAnalogOutputSignal(l,archive)==15,"air reserve filled by real Create rotation");
        var logType=Class.forName("bellwake.StationRegister");
        var get=logType.getDeclaredMethod("get",ServerLevel.class);get.setAccessible(true);
        var saved=(net.minecraft.world.level.saveddata.SavedData)get.invoke(null,l);
        var n=saved.save(new net.minecraft.nbt.CompoundTag(),l.registryAccess());
        var station=n.getList("Stations",10).getCompound(0);
        check(station.getUUID("Owner").equals(player.getUUID()) && station.getLong("Deck")==deck.asLong()
            && station.getFloat("AirWork")==19200,"registered keeper, precise laboratory position and capped reserve");
        var factory=logType.getDeclaredField("FACTORY");factory.setAccessible(true);
        var copy=((net.minecraft.world.level.saveddata.SavedData.Factory<?>)factory.get(null))
            .deserializer().apply(n,l.registryAccess());
        check(copy.save(new net.minecraft.nbt.CompoundTag(),l.registryAccess()).equals(n),"keeper and air survive saved data round trip");
        int remainder=600;
        for(var material:List.of("copper","netherite")){
            var tank=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create:"+material+"_backtank")));
            int capacity=BacktankUtil.maxAir(tank);
            tank.set(AllDataComponents.BACKTANK_AIR,capacity-175);
            player.setItemInHand(main,tank);
            l.setBlockAndUpdate(crack,Blocks.WATER.defaultBlockState());
            use.run();
            check(BacktankUtil.getAir(tank)==capacity-175,"broken hull cuts off "+material+" air transfer immediately");
            l.setBlockAndUpdate(crack,pane);
            use.run();use.run();
            remainder-=175;
            check(BacktankUtil.getAir(tank)==capacity && l.getBlockState(archive).getAnalogOutputSignal(l,archive)==1+14*remainder/600,
                "held Create "+material+" tank topped off exactly once");
        }
        player.setItemInHand(main,ItemStack.EMPTY);
        open.run();
        check(player.getInventory().countItem(lens)==before+1,"restoring does not duplicate rare loot");
        check(deck.above(6).equals(survey(l,deck.west(40),"STATIONS")),"hydrophone reports restored docking collar");
        check(!deck.equals(survey(l,new BlockPos(-336,63,-864),"DISTRESS")),"restored laboratory removed from cached distress signal");
        RestorationCheck.station(l,deck,net.minecraft.world.level.block.Rotation.NONE,5);
        DeepCheck.water(l,deck);
        if(OceanCheck.RESTART.isEmpty()){
            var port=(DockingCollar.Port)l.getBlockEntity(deck.above(6));
            OceanCheck.collar(l,deck.south(3).above(2),port,Direction.WEST,OceanCheck.Dock.RESEARCH);
            check(RestorationCheck.output(l,archive)>0,"rescue preserves the commissioned air station");
        }
    }
    // Unpack the real chests with their own world origin so the common bridge
    // table is also exercised on ships which must not drop a tug recording.
    static void logs(ServerLevel l){
        var types=List.of("salvage_tug","ocean_liner","survey_submarine","cable_layer","paddle_steamer");
        var names=List.of("tug","liner","survey","cable","paddle");
        var tables=List.of("bridge","purser","listening_post","cable_office","ticket_booth");
        var reg=l.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var from=new BlockPos(-336,63,-864);
        for(int i=0;i<types.size();i++){
            var id=types.get(i);
            var holder=reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,ResourceLocation.parse("bellwake:"+id)));
            var hit=l.getChunkSource().getGenerator().findNearestMapStructure(l,HolderSet.direct(holder),from,55,false);
            check(hit!=null,"located "+id);
            var start=l.getChunkAt(hit.getFirst()).getStartForStructure(holder.value());
            check(start!=null && start.isValid(),id+" natural start at "+hit.getFirst());
            var box=start.getBoundingBox();
            var chests=box.intersectingChunks().map(c->l.getChunk(c.x,c.z)).toList().stream()
                .flatMap(c->c.getBlockEntities().values().stream()).filter(b->box.isInside(b.getBlockPos()))
                .filter(RandomizableContainerBlockEntity.class::isInstance).map(RandomizableContainerBlockEntity.class::cast).toList();
            int total=0;
            var checked=new ArrayList<String>();
            for(var chest:chests){
                var table=chest.getLootTable();
                if(table==null || !table.location().getNamespace().equals("bellwake"))continue;
                var key=table.location().getPath();
                checked.add(key);
                chest.unpackLootTable(null);
                for(int j=0;j<names.size();j++){
                    var record=RestorationCheck.item("bellwake:black_box_"+names.get(j)).getItem();
                    int count=chest.countItem(record);
                    if(count==0)continue;
                    check(i==j && key.equals("chests/"+tables.get(i)) && count==1,
                        id+" recording "+names.get(j)+" in "+key+" at "+chest.getBlockPos());
                    total+=count;
                }
            }
            check(total==1,id+" one crew log in "+checked);
        }
        System.out.println("WRECK LOGS PASSED");
    }
    static void run(ServerLevel l)throws Exception{
        var from=new BlockPos(-336,63,-864);
        var crate=survey(l,from,"FREIGHT");
        var lab=survey(l,from,"DISTRESS");
        var wreck=survey(l,from,"WRECKS");
        var station=handSurvey(l,from);
        if(l.getSeed()==0)check(crate!=null && lab!=null && wreck!=null && station!=null,
            "all four terrain bands return contacts for reference seed");
        visit(l,"sunken_cargo",crate);
        visit(l,"abandoned_station",lab);
        System.out.println("ABYSS WORLD PASSED");
    }
}
