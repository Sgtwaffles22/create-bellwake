package suitcheckmod;

import java.net.Proxy;
import java.nio.file.Path;
import java.util.*;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.yggdrasil.ServicesKeySet;
import net.minecraft.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.*;
import net.minecraft.server.level.*;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.server.packs.repository.*;
import net.minecraft.server.players.PlayerList;
import net.minecraft.tags.*;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.debugchart.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.*;

import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.server.loading.ServerModLoader;
import bellwake.Relay;
import bellwake.Tools;

/** A local server with normal world generation, no network sockets and no players. */
public class OceanCheck {
    static final String PRESET = System.getProperty("belltest.preset", "minecraft:normal");
    static final String RESTART = System.getProperty("belltest.restart","");

    public static void run() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Bootstrap.validate();
        ServerModLoader.load();
        NeoForge.EVENT_BUS.addListener(OceanCheck::start);
        Path world;
        if(RESTART.isEmpty())world=java.nio.file.Files.createTempDirectory(Path.of("."),"outpost");
        else {
            if(!Set.of("baseline","commission","read","delivered").contains(RESTART) || !PRESET.equals("minecraft:normal")
                || Long.getLong("belltest.seed",0L)!=0L)throw new IllegalArgumentException("Use the seed 0 restart fixture");
            world=Path.of("bellwake-station-upgrade-test");
            if(RESTART.equals("baseline")){
                java.nio.file.Files.createDirectory(world);
                java.nio.file.Files.createFile(world.resolve(".bellwake-qa"));
            }else if(!java.nio.file.Files.isRegularFile(world.resolve(".bellwake-qa")))throw new IllegalStateException("missing baseline");
        }
        var save = LevelStorageSource.createDefault(world).createAccess("test");
        var packs = ServerPacksSource.createPackRepository(save);
        var config = new WorldLoader.InitConfig(new WorldLoader.PackConfig(packs, WorldDataConfiguration.DEFAULT, false, true),
                                                 Commands.CommandSelection.DEDICATED, 4);
        WorldStem stem = Util.blockUntilDone(executor -> WorldLoader.load(config, context -> {
            var rules = new GameRules();
            rules.getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS).set(0, null);
            var settings = new LevelSettings("Ocean test", GameType.SURVIVAL, false, Difficulty.NORMAL, true,
                                             rules, context.dataConfiguration());
            var options = new WorldOptions(Long.getLong("belltest.seed", 0L), true, false);
            var dimensions = context.datapackWorldgen().registryOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(ResourceKey.create(Registries.WORLD_PRESET, ResourceLocation.parse(PRESET))).createWorldDimensions()
                .bake(context.datapackDimensions().registryOrThrow(Registries.LEVEL_STEM));
            var data = new PrimaryLevelData(settings, options, dimensions.specialWorldProperty(), dimensions.lifecycle());
            return new WorldLoader.DataLoadOutput<>(data, dimensions.dimensionsRegistryAccess());
        }, WorldStem::new, Util.backgroundExecutor(), executor)).get();
        MinecraftServer.spin(t -> new ProbeServer(t, save, packs, stem));
    }

    private static final class ProbeServer extends MinecraftServer {
        private final SampleLogger times = new LocalSampleLogger(4);
        ProbeServer(Thread thread, LevelStorageSource.LevelStorageAccess save, PackRepository packs, WorldStem stem) {
            super(thread, save, packs, stem, Proxy.NO_PROXY, DataFixers.getDataFixer(),
                  new Services(null, ServicesKeySet.EMPTY, null, null), LoggerChunkProgressListener::createFromGameruleRadius);
        }
        @Override public boolean initServer() {
            setPlayerList(new PlayerList(this, registries(), playerDataStorage, 1){});
            ServerLifecycleHooks.handleServerAboutToStart(this);
            loadLevel();
            ServerLifecycleHooks.handleServerStarting(this);
            return true;
        }
        @Override public boolean isDedicatedServer() { return false; }
        @Override public int getOperatorUserPermissionLevel() { return 4; }
        @Override public int getFunctionCompilationLevel() { return 4; }
        @Override public boolean shouldRconBroadcast() { return false; }
        @Override protected SampleLogger getTickTimeLogger() { return times; }
        @Override public boolean isTickTimeLoggingEnabled() { return false; }
        @Override public SystemReport fillServerSystemReport(SystemReport report) { return report; }
        @Override public int getRateLimitPacketsPerSecond() { return 0; }
        @Override public boolean isEpollEnabled() { return false; }
        @Override public boolean isCommandBlockEnabled() { return false; }
        @Override public boolean isPublished() { return false; }
        @Override public boolean shouldInformAdmins() { return false; }
        @Override public boolean isSingleplayerOwner(GameProfile player) { return false; }
        @Override public void onServerCrash(CrashReport report) { System.exit(1); }
    }

    static void check(boolean passed, String text) {
        if (!passed) throw new AssertionError(text);
        System.out.println("PASS " + text);
    }

    static void start(ServerStartedEvent event) {
        try {
            var level = event.getServer().overworld();
            check(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator &&
                  event.getServer().getWorldData().worldGenOptions().generateStructures(),
                  PRESET + " natural overworld, structures enabled, seed " + level.getSeed());
            if(!RESTART.isEmpty()){
                AbyssWorldCheck.restart(level,RESTART);
                BellUpgradeCheck.run(level,RESTART);
                if(!RESTART.equals("delivered"))event.getServer().saveEverything(false,true,true);
                System.out.println("RESTART PASSED "+RESTART);
                System.exit(0);
            }
            if(!Boolean.getBoolean("belltest.shallow")){
                RestorationCheck.sea(level);
                AbyssWorldCheck.run(level);
            }
            if(PRESET.startsWith("terra:")){
                if(!Boolean.getBoolean("belltest.shallow")){
                    station(level,"bellwake:bathyal_station");
                    station(level,"bellwake:trench_station");
                }
            }else{
                var gen=level.getChunkSource().getGenerator();
                for(String key:List.of("bathyal_station","trench_station")){
                    var target=level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                        .getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE,ResourceLocation.parse("bellwake:"+key)));
                    check(gen.findNearestMapStructure(level,HolderSet.direct(target),new BlockPos(0,63,0),3,false)==null,
                         key+" absent from ordinary oceans");
                }
            }
            station(level,"bellwake:shelf_outpost");
            station(level,"bellwake:cliff_outpost");
            if(!Boolean.getBoolean("belltest.shallow") && Long.getLong("belltest.seed",0L)==0L)
                AbyssWorldCheck.logs(level);
            System.out.println("OUTPOST PASSED");
            System.exit(0);
        } catch(Throwable t){t.printStackTrace(); System.exit(1);}
    }

    static void fixtures(ServerLevel level,List<bellwake.IndustrialFloodlight.Fixture> lights,List<BlockPos> windows) throws Exception {
        check(lights.size()==2 && windows.size()>=30,"two lamps and "+windows.size()+" reinforced windows");
        var props=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        var lit=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        for(var lamp:lights){
            var at=lamp.getBlockPos();
            var face=lamp.getBlockState().getValue(props);
            var back=at.relative(face.getOpposite());
            check(level.isEmptyBlock(back) && level.isEmptyBlock(back.relative(face.getOpposite())) &&
                  level.isEmptyBlock(back.relative(face.getOpposite()).below()),"clear lamp access without crank, depot or casing");
            check(lamp.getBlockState().getValue(lit) && level.getBlockState(at).getLightEmission(level,at)==15 &&
                  !(lamp.getBlockState().getBlock() instanceof com.simibubi.create.content.kinetics.base.IRotate),
                  "self-lit lamp emits level 15 without rotation");
            var aim=(net.minecraft.world.level.block.state.properties.IntegerProperty)lamp.getBlockState().getBlock().getStateDefinition().getProperty("aim");
            int initial=lamp.getBlockState().getValue(aim);
            var player=new net.minecraft.world.entity.player.Player(level,back,0,new GameProfile(UUID.randomUUID(),"LightTest")){
                public boolean isSpectator(){return false;}
                public boolean isCreative(){return true;}
            };
            var hit=new net.minecraft.world.phys.BlockHitResult(at.getCenter(),face.getOpposite(),at,false);
            for(int i=1;i<=4;i++){
                level.getBlockState(at).useWithoutItem(level,player,hit);
                int selected=(initial+i)%4;
                var state=level.getBlockState(at);
                check(state.getValue(aim)==selected && state.getValue(lit)==(selected!=3),"manual lamp setting "+selected);
            }
            var signal=at.above();
            var old=level.getBlockState(signal);
            level.setBlockAndUpdate(signal,Blocks.REDSTONE_BLOCK.defaultBlockState());
            check(!level.getBlockState(at).getValue(lit),"redstone closes lamp");
            level.setBlockAndUpdate(signal,old);
            var restored=level.getBlockState(at);
            check(restored.getValue(lit) && restored.getValue(aim)==initial,"lamp restores selected beam");
            level.setBlockAndUpdate(at,restored.setValue(lit,false));
            lamp.onLoad();
            check(level.getBlockTicks().hasScheduledTick(at,restored.getBlock()),"reload schedules lamp refresh");
            level.getBlockState(at).tick(level,at,level.random);
            check(level.getBlockState(at).getValue(lit),"old empty lamp relights without a shaft");
        }
        int connected=0;
        for(var at:windows){
            var s=level.getBlockState(at);
            if(!s.isCollisionShapeFullBlock(level,at) || !s.getFluidState().isEmpty())throw new AssertionError("window leak "+at);
            var updated=Block.updateFromNeighbourShapes(s,level,at);
            if(s!=updated)throw new AssertionError("window rotation "+s+" expected "+updated);
            if(s.toString().contains("left=true") && s.toString().contains("right=true"))connected++;
        }
        check(connected>=6,"joined viewing bays and full pressure seals");
        var first=windows.getFirst();
        var above=first.above();
        var original=level.getBlockState(above);
        check(original.getBlock() instanceof bellwake.ObservationWindow,"two-high bay");
        level.setBlockAndUpdate(above,Blocks.STONE.defaultBlockState());
        check(level.getBlockState(first).toString().contains("top=false"),"frame closes on pane removal");
        level.setBlockAndUpdate(above,original);
        check(level.getBlockState(first).toString().contains("top=true"),"frame joins replacement");
    }

    static Object panel(net.minecraft.world.entity.player.Player operator,BlockPos pos,String action)throws Exception{
        var type=Class.forName("bellwake.DockingPanel$Action");
        var m=bellwake.DockingPanel.class.getDeclaredMethod("operate",net.minecraft.world.entity.player.Player.class,BlockPos.class,type);
        m.setAccessible(true);
        return m.invoke(null,operator,pos,Arrays.stream(type.getEnumConstants()).filter(k->k.toString().equals(action)).findFirst().orElseThrow());
    }

    static void sonar(ServerLevel l,BlockPos base,net.minecraft.world.level.block.state.BlockState motor,boolean platform){
        var p=base.east(4);
        var facing=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        var scope=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:trench_sonar")).defaultBlockState().setValue(facing,Direction.WEST);
        var saved=l.getBlockState(p);
        var rear=l.getBlockState(p.east());
        l.setBlockAndUpdate(p,scope);
        var r=(bellwake.TrenchSonar.Receiver)l.getBlockEntity(p);
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
        player.moveTo(p.west().getCenter());
        var hit=new net.minecraft.world.phys.BlockHitResult(p.getCenter(),Direction.WEST,p,false);
        java.util.function.IntSupplier signal=()->l.getBlockState(p).getAnalogOutputSignal(l,p);
        check(signal.getAsInt()==0,"idle sonar silent");
        player.setShiftKeyDown(false);
        l.getBlockState(p).useWithoutItem(l,player,hit);
        r.tick();r.tick();
        check(r.getSpeed()==0 && signal.getAsInt()==(platform?0:15),"local sweep without shaft");
        player.setShiftKeyDown(true);l.getBlockState(p).useWithoutItem(l,player,hit);player.setShiftKeyDown(false);
        check(signal.getAsInt()==0,"sneak clears local sweep");
        l.setBlockAndUpdate(p.east(),motor);
        var power=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)l.getBlockEntity(p.east());
        for(int i=0;i<40;i++){power.tick();r.tick();}
        check(r.getSpeed()!=0 && r.calculateStressApplied()==0,"rear shaft maintains local search");
        check(signal.getAsInt()==(platform?0:15),"local trench echo only at trench "+signal.getAsInt());
        l.getBlockState(p).useItemOn(chart,l,player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        var tag=r.saveWithoutMetadata(l.registryAccess());
        check(tag.contains("Course") && tag.getLong("Course")==plotted.asLong() && chart.getCount()==1,"non-consuming sonar course saved");
        if(platform)check(signal.getAsInt()==1,"chart bearing outside local scan");
        else{
            check(signal.getAsInt()==15,"sonar confirms six-block boom alignment");
            var rig=(bellwake.BellWinch.Drive)l.getBlockEntity(base);
            var ctx=new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(base.getCenter(),Direction.WEST,base,false));
            var boom=(com.simibubi.create.content.equipment.wrench.IWrenchable)l.getBlockState(base).getBlock();
            for(int i=0;i<4;i++)boom.onWrenched(l.getBlockState(base),ctx);
            for(int i=0;i<22;i++)r.tick();
            check(signal.getAsInt()==13,"one block short refuses lock");
            boom.onWrenched(l.getBlockState(base),ctx);
            l.setBlockAndUpdate(base.above(),Blocks.STONE.defaultBlockState());
            for(int i=0;i<22;i++)r.tick();
            check(signal.getAsInt()==14,"obstructed winch intake refuses lock");
            l.removeBlock(base.above(),false);
            for(int i=0;i<22;i++)r.tick();
            check(signal.getAsInt()==15,"sonar reacquires collar "+signal.getAsInt()+" rpm="+rig.getSpeed()+" intake="+l.getBlockState(base.above()));
        }
        l.removeBlock(p.east(),false);
        for(int i=0;i<22;i++)r.tick();
        check(signal.getAsInt()==(platform?1:15) && r.getSpeed()==0,"saved chart tracks without a shaft");
        player.setShiftKeyDown(true);l.getBlockState(p).useWithoutItem(l,player,hit);player.setShiftKeyDown(false);
        check(signal.getAsInt()==0 && !l.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),"course clears and turns off");
        l.setBlockAndUpdate(p,saved);
        l.setBlockAndUpdate(p.east(),rear);
    }
    enum Dock { CLIFF, BATHYAL, TRENCH, RESEARCH }
    static void collar(ServerLevel level,BlockPos panel,bellwake.DockingCollar.Port port, Direction oldCrankSide, Dock site) throws Exception {
        check(port!=null,"roof collar");
        var pad=port.getBlockPos();
        var roof=pad.above(5);
        java.util.function.IntSupplier open=()->(int)BlockPos.betweenClosedStream(roof.offset(-1,0,-1),roof.offset(1,0,1))
            .filter(p->level.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN)).count();
        java.util.function.IntSupplier water=()->(int)BlockPos.betweenClosedStream(pad.offset(-2,1,-2),pad.offset(2,4,2))
            .filter(p->level.getFluidState(p).is(FluidTags.WATER)).count();
        check(open.getAsInt()==9 && water.getAsInt()==100 && port.saveWithoutMetadata(level.registryAccess()).getBoolean("BellHouse"),
            "receiving house has a flooded bay and nine open leaves");
        for(var side:Direction.Plane.HORIZONTAL){
            var tile=pad.relative(side);
            check(level.getBlockState(tile).is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:ochre_plating")))
                && (side!=oldCrankSide || level.isEmptyBlock(tile.below()))
                && !(level.getBlockEntity(tile.below()) instanceof com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity),"flush solid collar ring without hanging crank "+side);
        }
        boolean swing=PRESET.startsWith("terra:");
        boolean platform=swing && site==Dock.BATHYAL;
        var pos=pad.atY(level.getSeaLevel()+(platform?5:7)).south(swing?6:0);
        for(var c:BlockPos.betweenClosed(pos.offset(-6,-3,-9),pos.offset(2,2,2)))level.getChunkAt(c);
        var props=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        var facing=Direction.WEST;
        var winch=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(swing?"bellwake:telescopic_crane_boom":"bellwake:bell_winch"));
        if(platform)check(level.getBlockState(pos).is(winch),"generated Bathyal boom");
        else level.setBlockAndUpdate(pos,winch.defaultBlockState().setValue(props,facing));
        var motor=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor")).defaultBlockState()
            .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.WEST);
        var sonarMotor=motor;
        if(platform)motor=level.getBlockState(pos.east());
        else level.setBlockAndUpdate(pos.east(),motor);
        var drive=(bellwake.BellWinch.Drive)level.getBlockEntity(pos);
        var engine=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)level.getBlockEntity(pos.east());
        if(platform){
            var machines=new ArrayList<com.simibubi.create.content.kinetics.base.KineticBlockEntity>();
            for(var p:BlockPos.betweenClosed(pos.offset(0,-4,-5),pos.offset(5,1,0)))
                if(level.getBlockEntity(p) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k)machines.add(k);
            for(int i=0;i<100;i++){
                if(i%5==0)for(var p:BlockPos.betweenClosed(pos.offset(2,-5,-4),pos.offset(5,0,-1))){
                    var f=level.getFluidState(p);
                    if(!f.isEmpty())f.tick(level,p);
                }
                for(var k:machines)k.tick();
            }
            for(var k:machines)System.out.println("RAFT "+k.getBlockPos()+" "+k.getBlockState()+" "+k.getSpeed());
            check(Math.abs(drive.getSpeed())==32,"Bathyal water wheels power boom at 32 rpm");
        }
        for(int i=0;i<40;i++){engine.tick();drive.tick();port.tick();}
        if(swing && (platform || site==Dock.TRENCH))sonar(level,pos,sonarMotor,platform);
        check(drive.getSpeed()!=0 && port.calculateStressApplied()>0,"powered Create winch and kinetic collar at "+pad);
        var bells=level.getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(pos).inflate(6));
        if(bells.isEmpty())System.out.println("BLOCKED PAD "+pos+" "+BlockPos.betweenClosedStream(pos.offset(-7,-4,-8),pos.offset(2,-1,2))
                .filter(q->!level.getBlockState(q).getCollisionShape(level,q).isEmpty())
                .map(q->q.toShortString()+"="+level.getBlockState(q)).limit(12).toList());
        var bell=bells.getFirst();
        var pilot=new net.minecraft.world.entity.player.Player(level,pos,0,new GameProfile(UUID.randomUUID(),"Pilot")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        pilot.moveTo(net.minecraft.world.phys.Vec3.atCenterOf(pos.west()));
        var equipment=Class.forName("bellwake.BellEquipment");
        var action=Class.forName("bellwake.BellEquipment$Action");
        var request=equipment.getDeclaredMethod("request",net.minecraft.world.entity.player.Player.class,BlockPos.class,action,int.class);
        request.setAccessible(true);
        pilot.getInventory().setItem(0,BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:bell_legs")).getDefaultInstance());
        request.invoke(null,pilot,pos,action.getEnumConstants()[0],6);
        check(drive.saveWithoutMetadata(level.registryAccess()).getBoolean("Landing"),"automatic legs enabled");
        boolean rescue=!Boolean.getBoolean("belltest.shallow");
        var gear=RestorationCheck.field(drive,"gear");
        if(rescue){
            pilot.getInventory().setItem(1,RestorationCheck.item("bellwake:bell_ballast"));
            pilot.getInventory().setItem(2,RestorationCheck.item("bellwake:breakaway_coupling"));
            RestorationCheck.use(gear,pilot,pos,"FIT",3);
            RestorationCheck.use(gear,pilot,pos,"FIT_COUPLING",3);
            for(int i=0;i<500;i++){engine.tick();drive.tick();bell.tickCount++;bell.tick();}
            check((int)RestorationCheck.field(gear,"charge")==6400 && (boolean)RestorationCheck.field(gear,"coupling"),
                "ballast charged on station surface crane");
        }
        var operator=new net.minecraft.world.entity.player.Player(level,panel,0,new GameProfile(UUID.randomUUID(),"Operator")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        operator.moveTo(bell.position());
        check(panel(operator,panel,"CALL")==null,"panel rejects distant commands");
        operator.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pad.below(5)));
        var here=bell.position();
        var scan=panel(operator,panel,"READ");
        check(scan!=null && scan.toString().contains("flags=1"),"panel identifies aligned drive "+scan);
        var wire=scan.getClass().getDeclaredField("CODEC");
        wire.setAccessible(true);
        var codec=(net.minecraft.network.codec.StreamCodec<net.minecraft.network.FriendlyByteBuf,Object>)wire.get(null);
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{
            codec.encode(buf,scan);
            check(codec.decode(buf).equals(scan) && buf.readableBytes()==0,"station telemetry round trip");
        }finally{buf.release();}
        panel(operator,panel,"CALL");
        Runnable moveEmpty=()->{bell.tickCount++;bell.tick();port.tick();};
        for(int i=0;i<10;i++)moveEmpty.run();
        level.removeBlock(pos.east(),false);
        var powerCut=bell.position();
        for(int i=0;i<10;i++){drive.tick();moveEmpty.run();}
        check(drive.getSpeed()==0 && powerCut.equals(bell.position()),"shaft loss holds a remote call");
        panel(operator,panel,"STOP");
        level.setBlockAndUpdate(pos.east(),motor);
        engine=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)level.getBlockEntity(pos.east());
        for(int i=0;i<10;i++){engine.tick();drive.tick();moveEmpty.run();}
        check(drive.getSpeed()!=0 && powerCut.equals(bell.position()),"stop during outage prevents automatic restart");
        var stopped=bell.position();
        for(int i=0;i<10;i++)moveEmpty.run();
        check(!here.equals(stopped) && stopped.equals(bell.position()),"panel stops moving empty bell");
        panel(operator,panel,"CALL");
        for(int i=0;i<120000 && bell.getY()>pad.getY()+1;i++)moveEmpty.run();
        var obstacle=pad.offset(2,3,2);
        level.setBlockAndUpdate(obstacle,Blocks.STONE.defaultBlockState());
        for(int i=0;i<40;i++)moveEmpty.run();
        var detected=panel(operator,panel,"READ");
        if(!detected.toString().contains("state=13")){
            var q=bell.blockPosition();
            System.out.println("BLOCKED SHAFT "+q+" "+detected+" "+BlockPos.betweenClosedStream(q.offset(-2,-1,-2),q.offset(2,2,2))
                .filter(a->!level.getBlockState(a).getCollisionShape(level,a).isEmpty())
                .map(a->a.toShortString()+"="+level.getBlockState(a)).limit(10).toList());
        }
        check(open.getAsInt()==9 && level.getBlockState(obstacle).is(Blocks.STONE)
            && detected.toString().contains("state=13"),"obstruction stops shutters without deleting player blocks");
        level.setBlockAndUpdate(obstacle,Blocks.WATER.defaultBlockState());
        for(int i=0;i<100 && open.getAsInt()>0;i++)moveEmpty.run();
        check(open.getAsInt()==0 && water.getAsInt()==100,"hatch seals before draining, leaves "+open.getAsInt()
            +" wet "+water.getAsInt()+" "+bell.position()+" "+panel(operator,panel,"READ")
            +" nearby "+level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(pad.above()).inflate(2,0,2).expandTowards(0,4,0)));
        for(int i=0;i<100 && water.getAsInt()==100;i++)moveEmpty.run();
        check(water.getAsInt()==75,"top layer drains first");
        level.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        for(int i=0;i<25;i++)moveEmpty.run();
        check(water.getAsInt()==75 && open.getAsInt()==0,"loss of air pauses pump with roof sealed");
        level.removeBlock(pos.above(),false);
        for(int i=0;i<100 && water.getAsInt()>0;i++)moveEmpty.run();
        check(water.getAsInt()==0 && port.saveWithoutMetadata(level.registryAccess()).getInt("LockAtm")>10
            && !level.getBlockState(pad).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT),
            "dry chamber still locked under pressure");
        for(int i=0;i<350;i++)moveEmpty.run();
        var linked=panel(operator,panel,"READ");
        check(bell.getY()==pad.getY()+1 && linked.toString().contains("state=11") && linked.toString().contains("flags=4"),
            "panel auto-docks and reports seal "+linked);
        check(linked.toString().contains("cabin=10, chamber=10, room=10"),"three equalized pressure readings");
        panel(operator,panel,"RETURN");
        for(int i=0;i<100 && water.getAsInt()<100;i++)moveEmpty.run();
        check(water.getAsInt()==100 && open.getAsInt()==0 && bell.getY()==pad.getY()+1,"reverse cycle floods before opening");
        for(int i=0;i<120000 && bell.position().distanceTo(here)>.001;i++)moveEmpty.run();
        check(bell.position().distanceTo(here)<.001 && panel(operator,panel,"READ").toString().contains("state=-3"),"panel returns empty bell to boarding pad");
        check(open.getAsInt()==9 && water.getAsInt()==100 && port.saveWithoutMetadata(level.registryAccess()).getInt("LockAtm")==10+level.getSeaLevel()-pad.getY()-1,
            "open roof restores outside pressure");
        pilot.moveTo(bell.position());
        var shift=bell.getClass().getDeclaredMethod("shift",net.minecraft.world.entity.player.Player.class);
        shift.setAccessible(true);
        check(bell.interact(pilot,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),"board above station");
        check(panel(operator,panel,"CALL").toString().contains("flags=0"),"occupied cabin rejects station control");
        shift.invoke(bell,pilot);
        Runnable step=()->{bell.tickCount++;bell.tick();bell.positionRider(pilot);port.tick();};
        java.util.function.IntSupplier signal=()->level.getBlockState(pad).getAnalogOutputSignal(level,pad);
        if(swing){
            for(int i=0;i<300;i++)step.run();
            check(bell.blockPosition().equals(pad.atY(pos.getY()-3)),"telescopic boom extended six blocks over station");
            shift.invoke(bell,pilot);
        }
        for(int i=0;i<120000 && bell.getY()>pad.getY()+1;i++)step.run();
        check(bell.getY()==pad.getY()+1 && signal.getAsInt()==0,"automatic landing before pressure cycle "+bell.position());
        // Exhaust a seated cabin independently of the chamber. Restore the
        // intake before docking so the airlock can reset the cabin regulator.
        level.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        var reserve=bell.getClass().getDeclaredField("reserve");
        reserve.setAccessible(true);
        reserve.setInt(bell,0);
        for(int i=0;i<10;i++)step.run();
        check(bell.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getInt("CabinAtm")>10 && signal.getAsInt()==0,
            "depleted bell admits pressure independently of station");
        level.removeBlock(pos.above(),false);
        pilot.setShiftKeyDown(true);
        pilot.stopRiding();
        check(pilot.isPassenger(),"early sneak cannot release diver into cycling lock");
        pilot.setShiftKeyDown(false);
        for(int i=0;i<350;i++)step.run();
        check(signal.getAsInt()==15,"winch pump seals the dock and comparator reads 15");
        check(bell.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getInt("CabinAtm")==10,"winch restores cabin regulator");
        var leaf=level.getBlockState(roof);
        level.setBlockAndUpdate(roof,Blocks.WATER.defaultBlockState());
        step.run();
        check(signal.getAsInt()==0 && !level.isEmptyBlock(roof),"missing roof shutter locks inner transfer");
        level.setBlockAndUpdate(roof,leaf);
        for(int i=0;i<100;i++)step.run();
        check(signal.getAsInt()==15,"repaired roof reseals");
        level.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
        step.run();
        check(signal.getAsInt()==0 && bell.getDismountLocationForPassenger(pilot).y()>pad.getY(),"cut air supply inhibits transfer");
        level.removeBlock(pos.above(),false);
        level.setBlockAndUpdate(pad.below(),Blocks.WATER.defaultBlockState());
        step.run();
        check(signal.getAsInt()==0 && bell.getDismountLocationForPassenger(pilot).y()>pad.getY(),"wet landing inhibits transfer");
        check(port.saveWithoutMetadata(level.registryAccess()).getInt("RoomAtm")>10,"flooding raises station pressure");
        level.setBlockAndUpdate(pad.below(),Blocks.AIR.defaultBlockState());
        for(int i=0;i<100;i++)step.run();
        var corner=pad.north().east();
        var old=level.getBlockState(corner);
        level.setBlockAndUpdate(corner,Blocks.WATER.defaultBlockState());
        step.run();
        check(signal.getAsInt()==0,"broken roof ring inhibits transfer");
        level.setBlockAndUpdate(corner,old);
        for(int i=0;i<100;i++)step.run();
        var passenger=new net.minecraft.world.entity.player.Player(level,pos,0,new GameProfile(UUID.randomUUID(),"Diver")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        passenger.moveTo(bell.position());
        check(bell.interact(passenger,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),"second rider aboard");
        bell.positionRider(passenger);
        pilot.stopRiding();
        check(pilot.blockPosition().equals(pad.below(5)) && !pilot.isPassenger(),"dry dismount into station "+pilot.position());
        // The headless test players are not indexed as world entities. Occupy the
        // first exit like a standing player to exercise the second safe tile.
        var guard=net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
        guard.moveTo(pilot.position());
        level.addFreshEntity(guard);
        passenger.stopRiding();
        check(passenger.blockPosition().distSqr(pilot.blockPosition())==1 && passenger.getY()==pilot.getY(),"second diver gets adjacent dry tile");
        guard.discard();
        for(int i=0;i<70;i++){pilot.tick();passenger.tick();}
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atBottomCenterOf(pad),Direction.DOWN,pad,false);
        level.getBlockState(pad).useWithoutItem(level,pilot,hit);
        check(pilot.getVehicle()==bell,"reboard from underside");
        if(rescue){
            level.getBlockState(pad).useWithoutItem(level,passenger,hit);
            check(passenger.getVehicle()==bell && bell.getPassengers().size()==2,"second diver reboards before power loss");
            level.removeBlock(pos.east(),false);
            for(int i=0;i<10;i++){drive.tick();step.run();}
            check(drive.getSpeed()==0,"occupied station lost power before release");
            level.setBlockAndUpdate(roof,Blocks.WATER.defaultBlockState());
            RestorationCheck.use(gear,pilot,pos,"RELEASE",3);
            check(!RestorationCheck.free(bell) && (int)RestorationCheck.field(gear,"charge")==6400,
                "broken hatch prevents a release without spending ballast");
            level.setBlockAndUpdate(roof,leaf);
            var bystander=net.minecraft.world.entity.EntityType.ARMOR_STAND.create(level);
            bystander.moveTo(pad.above().east(2).getBottomCenter());
            level.addFreshEntity(bystander);
            RestorationCheck.use(gear,pilot,pos,"RELEASE",3);
            check(!RestorationCheck.free(bell),"rescue interlock detects a bystander in the dry house");
            bystander.discard();
            RestorationCheck.use(gear,pilot,pos,"RELEASE",3);
            step.run();
            check(RestorationCheck.free(bell) && RestorationCheck.status(bell)==17 && signal.getAsInt()==0 &&
                open.getAsInt()==0 && bell.getY()==pad.getY()+1,"dry dock starts emergency equalization and locks the floor");
            for(int i=0;i<2300 && RestorationCheck.status(bell)!=15;i++){drive.tick();step.run();bell.positionRider(passenger);}
            var escape=bell.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            check(open.getAsInt()==9 && water.getAsInt()==100 && bell.getY()==level.getSeaLevel()-.25 &&
                escape.getInt("Reserve")>0 && pilot.getVehicle()==bell && passenger.getVehicle()==bell && escape.getInt("CabinAtm")==10,
                "isolated release clears nine leaves with air from "+pad+" y="+bell.getY()+" air="+escape.getInt("Reserve"));
            check(level.getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(pos).inflate(10)).size()==1,
                "one rescue cabin under station crane");
            shift.invoke(bell,pilot);
            check(!RestorationCheck.free(bell),"surface recapture under aligned hoist");
            level.setBlockAndUpdate(pos.east(),motor);
            engine=(com.simibubi.create.content.kinetics.base.KineticBlockEntity)level.getBlockEntity(pos.east());
            for(int i=0;i<20;i++){engine.tick();drive.tick();step.run();}
            check(drive.getSpeed()!=0,"station drive restored after rescue");
        }
        shift.invoke(bell,pilot);
        for(int i=0;i<120000 && bell.getY()<pos.getY()-3;i++)step.run();
        check(signal.getAsInt()==0 && bell.getY()==pos.getY()-3,"collar releases and bell returns to surface");
    }

    static void deep(ServerLevel l,BlockPos deck,boolean vault)throws Exception{
        var pad=deck.above(6);
        check(l.getBlockState(pad).is(BlockTags.IMPERMEABLE) && l.getBlockState(pad.east()).is(BlockTags.IMPERMEABLE)
            && l.getBlockState(pad.east(2)).is(BlockTags.IMPERMEABLE)
            && !Blocks.SEA_LANTERN.defaultBlockState().is(BlockTags.IMPERMEABLE)
            && bellwake.WreckWater.framedLamp(l,pad.east().north()),"sealed collar roof and local lantern protection");
        var panel=deck.south(3).above(2);
        var port=(bellwake.DockingCollar.Port)l.getBlockEntity(pad);
        int sea=l.getSeaLevel();
        var swimmer=deck.offset(1,-3,1);
        check(bellwake.WreckWater.covered(l.getChunkAt(swimmer),swimmer,sea),"deep water under dry deck");
        check(!bellwake.WreckWater.covered(l.getChunkAt(deck),deck.above(),sea),"dry station stays dry");
        int samples=0,misses=0;
        int width=vault?9:12;
        for(int x=-width;x<=width;x++)for(int z=-7;z<=7;z++)for(int dy=-4;dy<=-1;dy++){
            var wet=deck.offset(x,dy,z);
            if(!l.getBlockState(deck.offset(x,0,z)).isSolid() || !l.getFluidState(wet).is(FluidTags.WATER))continue;
            samples++;
            if(!bellwake.WreckWater.covered(l.getChunkAt(wet),wet,sea)){
                if(++misses<120)System.out.println("MISSED "+x+" "+dy+" "+z);
            }
        }
        check(samples>900 && misses==0,"Under-deck coverage "+(samples-misses)+"/"+samples);
        if(!vault){
            var underRaft=deck.offset(5,40,1);
            check(bellwake.WreckWater.covered(l.getChunkAt(underRaft),underRaft,sea),"deep water under pontoons");
        }
        var desk=deck.offset(1,1,-4);
        var lectern=l.getBlockState(desk);
        check(lectern.is(Blocks.LECTERN) && lectern.getValue(LecternBlock.FACING)==Direction.SOUTH
            && l.getBlockEntity(desk) instanceof LecternBlockEntity
            && l.getBlockState(desk.below()).is(vault?Blocks.POLISHED_DEEPSLATE:Blocks.DARK_OAK_PLANKS)
            && l.isEmptyBlock(desk.above()) && l.isEmptyBlock(desk.south()) && l.isEmptyBlock(desk.south().above())
            && l.getBlockState(desk.west()).is(Blocks.CARTOGRAPHY_TABLE)
            && l.getBlockState(desk.east(2)).is(Blocks.CRAFTING_TABLE) && l.isEmptyBlock(desk.east(2).south()),
            (vault?"Trench":"Bathyal")+" floor lectern and accessible crafting table");
        var well=deck.east(vault?-6:9);
        for(var p:BlockPos.betweenClosed(well.offset(-1,-4,-1),well.offset(1,0,1)))
            if(!l.getFluidState(p).is(FluidTags.WATER))throw new AssertionError("blocked well "+p+" "+l.getBlockState(p));
        check(l.isEmptyBlock(well.above()),"open swim entrance at "+well);
        var swimmerTest=new net.minecraft.world.entity.player.Player(l,well,0,new GameProfile(UUID.randomUUID(),"Swimmer")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        swimmerTest.moveTo(net.minecraft.world.phys.Vec3.atCenterOf(well));
        swimmerTest.baseTick();swimmerTest.baseTick();
        var read=bellwake.Pressure.class.getDeclaredMethod("read",net.minecraft.world.entity.player.Player.class,bellwake.Diving.Suit.class);
        read.setAccessible(true);
        int depth=((bellwake.Pressure)read.invoke(null,swimmerTest,null)).depth();
        check(!swimmerTest.isUnderWater() && depth>=1000,"dry head in moon pool registers "+depth+" m");
        var dry=new ArrayList<BlockPos>();
        var loot=new TreeMap<String,Set<String>>();
        for(var p:BlockPos.betweenClosed(deck.offset(-13,1,-10),deck.offset(13,5,10))){
            if(l.isEmptyBlock(p))dry.add(p.immutable());
            if(l.getBlockEntity(p) instanceof BarrelBlockEntity barrel && barrel.getLootTable()!=null){
                String key=barrel.getLootTable().location().getPath();
                var items=new TreeSet<String>();
                for(int i=0;i<barrel.getContainerSize();i++){
                    var item=barrel.getItem(i);
                    if(item.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:trench_chart")))){
                        chart=item.copy();
                        var tag=chart.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
                        check(tag.contains("Collar"),"plotted chart in locker "+tag);
                        plotted=BlockPos.of(tag.getLong("Collar"));
                        var early=chart.copy();
                        tag.remove("Collar");
                        early.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));
                        var diver=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
                        for(int t=0;t<20;t++){diver.tickCount++;early.inventoryTick(l,diver,0,false);}
                        check(net.minecraft.world.item.ItemStack.matches(chart,early),"early chart completes in player inventory");
                    }
                    if(!item.isEmpty())items.add(BuiltInRegistries.ITEM.getKey(item.getItem()).toString());
                }
                check(!items.isEmpty(),key+" contents "+items);
                loot.put(key,items);
            }
        }
        check(loot.size()==4 && loot.get("chests/bathyal_machine").contains("create:precision_mechanism")
            && loot.get("chests/bathyal_diver").contains("bellwake:abyssal_plate"),"three deep lockers and emergency stores");
        check(loot.get("chests/damage_control").containsAll(List.of("bellwake:emergency_repair_kit",
            "bellwake:observation_window","bellwake:pressure_glass")),"emergency stores have temporary and permanent repairs");
        if(vault){
            var prize=loot.get("chests/trench_vault");
            check(prize.contains("minecraft:netherite_scrap") && prize.contains("minecraft:diamond") &&
                prize.stream().anyMatch(k->k.startsWith("bellwake:bell_")),"superior vault rewards");
            door(l,deck);
        }else{
            var press=(com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity)l.getBlockEntity(deck.offset(-9,3,-2));
            var work=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)l.getBlockEntity(deck.offset(-8,3,-2));
            for(int i=0;i<12;i++){work.tick();work.turn(false);press.tick();}
            check(press.getSpeed()!=0,"bathyal fabrication press turns");
            check(loot.get("chests/bathyal_survey").containsAll(List.of("bellwake:trench_chart","bellwake:trench_sonar")),"survey chart and sonar");
            check(loot.get("chests/bathyal_survey").stream().anyMatch(k->k.startsWith("bellwake:bell_")),"survey module");
        }
        for(int n=0;n<5;n++)for(var p:BlockPos.betweenClosed(deck.offset(-14,-1,-11),deck.offset(14,7,11))){
            var f=l.getFluidState(p);
            if(!f.isEmpty())f.tick(l,p);
        }
        check(dry.size()>400 && dry.stream().allMatch(l::isEmptyBlock),"sealed deep station after fluid updates "+dry.size());
        collar(l,panel,port,Direction.WEST,vault?Dock.TRENCH:Dock.BATHYAL);
    }
    static void breach(ServerLevel l,BlockPos deck,Rotation turn,int wall)throws Exception{
        RestorationCheck.station(l,deck,turn,wall);
        var across=turn.rotate(Direction.EAST);
        var side=turn.rotate(wall==10?Direction.NORTH:Direction.SOUTH);
        var gate=deck.relative(across,wall).above();
        var jamb=gate.relative(side,2);
        var inward=wall==-4?across:across.getOpposite();
        var pump=jamb.relative(inward);
        var other=jamb.relative(inward.getOpposite());
        var dial=pump.above();
        var beacon=dial.above();
        var port=deck.relative(across,wall==10?8:0).above(6);
        var hatch=(bellwake.Bulkhead.Drive)l.getBlockEntity(gate);
        var motor=(bellwake.BilgePump.Drive)l.getBlockEntity(pump);
        var spare=(bellwake.BilgePump.Drive)l.getBlockEntity(other);
        var crank=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)l.getBlockEntity(pump.relative(inward));
        var open=net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
        var lit=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
        check(crank==null && motor.calculateStressApplied()==0,"station bilge has no crank or stress");
        Runnable step=()->{motor.tick();spare.tick();hatch.tick();};
        for(int i=0;i<10;i++)step.run();
        check(hatch!=null && l.getBlockState(gate).getValue(open) && !motor.alarm() && !spare.alarm()
            && motor.saveWithoutMetadata(l.registryAccess()).getIntArray("Cells").length>150,"bilge commissioned "+wall+" "+turn);
        var window=deck.offset(new BlockPos(wall==10?7:1,2,wall==10?-5:wall==5?-7:-9).rotate(turn));
        var glass=l.getBlockState(window);
        check(glass.getBlock() instanceof bellwake.ObservationWindow,"bilge hull window "+window);
        var sea=window.relative(turn.rotate(Direction.NORTH));
        check(l.getFluidState(sea).is(FluidTags.WATER),"bilge window faces sea "+l.getBlockState(sea));
        DeepCheck.glass(l,window,turn.rotate(Direction.SOUTH),motor,wall);
        var roll=window.above(2);
        var drive=(bellwake.EmergencyShutter.Drive)l.getBlockEntity(roll);
        var farRoll=deck.offset(new BlockPos(wall==10?7:1,4,wall==10?5:wall==5?7:9).rotate(turn));
        var far=(bellwake.EmergencyShutter.Drive)l.getBlockEntity(farRoll);
        var handle=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)
            l.getBlockEntity(roll.relative(turn.rotate(Direction.SOUTH)));
        var light=deck.offset(new BlockPos(wall==10?9:2,4,-2).rotate(turn));
        var console=deck.offset(new BlockPos(wall==10?9:1,2,wall==10?4:3).rotate(turn));
        check(handle==null && drive!=null && drive.calculateStressApplied()==0
            && l.getBlockState(console).getBlock() instanceof bellwake.PressureConsole
            && l.getBlockState(console.below()).is(Blocks.BARREL)
            && !l.getBlockState(light).getValue(bellwake.EmergencyLight.ALARM),"safety gear in dry room "+wall);
        l.setBlockAndUpdate(window,glass.setValue(bellwake.ObservationWindow.DAMAGE,1));
        Runnable safety=()->{step.run();drive.tick();far.tick();};
        for(int i=0;i<20;i++)safety.run();
        check(motor.alarm() && !motor.breached() && motor.pressure()==10 && drive.travel()>0 && drive.getSpeed()==0 &&
            l.getBlockState(light).getValue(bellwake.EmergencyLight.ALARM) && !l.getBlockState(gate).getValue(open),
            "glass warning trips lights, gate and spring shutter with no rotation "+wall);
        for(int i=0;i<90;i++)safety.run();
        var cracked=l.getBlockState(window);
        cracked.tick(l,window,l.random);
        check(drive.shut() && l.getBlockState(roll).getAnalogOutputSignal(l,roll)==15 &&
            l.getBlockState(window)==cracked && !motor.alarm(),"automatic shutter covers real bay and arrests crack "+wall);
        for(int i=0;i<100;i++)safety.run();
        check(far.shut() && far.getSpeed()==0,"other windows in room stay armoured until permanent repair "+wall);
        l.setBlockAndUpdate(window,glass);
        for(int i=0;i<110;i++)safety.run();
        check(drive.travel()==0 && far.travel()==0 && !motor.alarm() && l.getBlockState(gate).getValue(open)
            && motor.getSpeed()==0,"shutter and pressure gate reopen after glass repair "+wall);
        l.removeBlock(window,false);
        l.getFluidState(sea).tick(l,sea);
        Runnable flow=()->{
            for(var q:BlockPos.betweenClosed(deck.offset(-13,1,-12),deck.offset(18,5,12))){
                if(!l.hasChunkAt(q))continue;
                var f=l.getFluidState(q);
                if(f.is(FluidTags.WATER))f.tick(l,q);
            }
        };
        boolean flash=false,dark=false;
        for(int i=0;i<50;i++){
            step.run();
            if(i%5==4)flow.run();
            if(l.getBlockState(beacon).getValue(lit))flash=true;else if(flash)dark=true;
        }
        check(flash&&dark && motor.breached() && !spare.alarm() && motor.pressure()>10
            && l.getFluidState(port.below(5)).is(FluidTags.WATER)
            && l.isEmptyBlock(gate.relative(inward.getOpposite())),"bilge flooded cabin only and pulsed beacon "+wall);
        int signal=l.getBlockState(dial).getAnalogOutputSignal(l,dial);
        check(signal==15 && !l.getBlockState(gate).getValue(open) && !l.getBlockState(gate.above(2)).getValue(open),
            "bilge pressure trip and comparator "+signal);
        var record=motor.saveWithoutMetadata(l.registryAccess());
        motor.loadWithComponents(record,l.registryAccess());
        for(int i=0;i<90;i++)step.run();
        check(motor.getSpeed()==0 && motor.breached() && motor.pressure()==record.getInt("Atm"),"bilge refuses live breach after reload");
        for(int i=0;i<60;i++)step.run();
        l.setBlockAndUpdate(window,glass);
        for(int i=0;i<60;i++)step.run();
        check(!motor.breached() && motor.alarm() && motor.getSpeed()==0 && !l.getBlockState(gate).getValue(open),"automatic recovery in progress");
        var dock=(bellwake.DockingCollar.Port)l.getBlockEntity(port);
        for(int i=0;i<8;i++)dock.tick();
        var swimmer=new net.minecraft.world.entity.player.Player(l,port,0,new GameProfile(UUID.randomUUID(),"Diver")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        swimmer.moveTo(net.minecraft.world.phys.Vec3.atCenterOf(port.below(5)));
        swimmer.baseTick();swimmer.baseTick();
        var read=bellwake.Pressure.class.getDeclaredMethod("read",net.minecraft.world.entity.player.Player.class,bellwake.Diving.Suit.class);
        read.setAccessible(true);
        int depth=((bellwake.Pressure)read.invoke(null,swimmer,null)).depth();
        check(depth+10==motor.pressure() && dock.saveWithoutMetadata(l.registryAccess()).getInt("RoomAtm")==motor.pressure(),
            "bilge trapped pressure at suit and docking lock "+depth);
        boolean partial=false,released=false,reloaded=false;
        for(int i=0;i<460;i++){
            // Reload mid-stroke while the gate is still moving under its spring.
            step.run();
            if(!released && !motor.alarm() && hatch.saveWithoutMetadata(l.registryAccess()).getFloat("Travel")>=.82f)
                released=true;
            if(released && !reloaded && motor.getSpeed()==0){
                var saved=hatch.saveWithoutMetadata(l.registryAccess());
                check(saved.getFloat("Travel")>.8 && saved.getFloat("Travel")<1 && saved.getBoolean("OpenTarget"),
                    "reload in the last part of the stroke "+wall);
                hatch.loadWithComponents(saved,l.registryAccess());
                reloaded=true;
            }
            if(i%5==4)flow.run();
            int out=l.getBlockState(dial).getAnalogOutputSignal(l,dial);
            if(out>0&&out<15)partial=true;
        }
        if(motor.alarm()||!partial||!l.getBlockState(gate).getValue(open)){
            System.out.println("pump recovery partial="+partial+" atm="+motor.pressure()+" alarm="+motor.alarm()+
                " breach="+motor.breached()+" port="+l.getBlockState(port.below(5))+" door="+l.getBlockState(gate)+
                " released="+released+" travel="+hatch.saveWithoutMetadata(l.registryAccess()).getFloat("Travel"));
            for(String section:List.of("Cells","Skin")){
                int shown=0;
                for(int n:record.getIntArray(section)){
                    var q=pump.relative(inward,(n&63)-32).relative(inward.getClockWise(),((n>>6)&63)-32).above((n>>12)-32);
                    if(l.getFluidState(q).is(FluidTags.WATER) && shown++<16)
                        System.out.println(section+" wet "+q.subtract(deck)+" "+l.getBlockState(q));
                }
            }
        }
        check(partial && !motor.alarm() && motor.pressure()==10 && l.isEmptyBlock(port.below(5))
            && !l.getBlockState(beacon).getValue(lit) && l.getBlockState(dial).getAnalogOutputSignal(l,dial)==0
            && l.getBlockState(gate).getValue(open),"shaftless bilge recovery and automatic reopening "+wall);
        check(released && reloaded && motor.getSpeed()==0,"gate finishes after a mid-stroke reload "+wall);
        for(var q:BlockPos.betweenClosed(gate.relative(side,-1),gate.relative(side,1).above(2)))
            check(l.getBlockState(q).getValue(open),"bilge gate section reopens "+q);
        for(var q:List.of(gate,gate.above()))
            check(l.getBlockState(q).getShape(l,q).isEmpty() && l.getBlockState(q).getCollisionShape(l,q).isEmpty(),
                "repaired passage clears both selection and collision "+q);
        swimmer.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(gate.relative(inward)));
        var end=net.minecraft.world.phys.Vec3.atBottomCenterOf(gate.relative(inward.getOpposite()));
        swimmer.move(net.minecraft.world.entity.MoverType.SELF,end.subtract(swimmer.position()));
        check(swimmer.position().distanceTo(end)<.001,"player walks through repaired gate at zero RPM "+wall);
        // Trip the gate again as the shutters retract. Rotation must never
        // override a second breach during the recovery stroke.
        l.setBlockAndUpdate(window,glass.setValue(bellwake.ObservationWindow.DAMAGE,1));
        for(int i=0;i<90;i++)safety.run();
        check(drive.shut() && !l.getBlockState(gate).getValue(open),"emergency latched "+wall);
        l.setBlockAndUpdate(window,glass);
        for(int i=0;i<22;i++){safety.run();}
        var start=hatch.saveWithoutMetadata(l.registryAccess()).getFloat("Travel");
        float drop=drive.travel();
        check(start>0 && start<1 && drop>0 && !drive.shut(),"opening both systems "+wall);
        l.setBlockAndUpdate(window,Blocks.WATER.defaultBlockState());
        for(int i=0;i<80;i++){
            safety.run();
            if(l.getBlockState(gate).getValue(open))throw new AssertionError("no passage during new leak "+wall);
        }
        check(motor.breached() && drive.shut() && hatch.saveWithoutMetadata(l.registryAccess()).getFloat("Travel")==0,
            "second breach overrides rotation, reverses blind and gate "+wall);
        l.setBlockAndUpdate(window,glass);
        for(int i=0;i<460;i++)safety.run();
        check(!motor.alarm() && drive.travel()==0 && l.getBlockState(gate).getValue(open) &&
            l.getBlockState(gate).getCollisionShape(l,gate).isEmpty(),"gate and automatic shutters recover twice "+wall);
    }

    static void door(ServerLevel l,BlockPos deck){
        var p=deck.offset(4,1,0);
        var drive=(bellwake.Bulkhead.Drive)l.getBlockEntity(p);
        var handle=(com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity)l.getBlockEntity(deck.offset(3,2,3));
        var gears=List.of(deck.offset(3,1,3),deck.offset(4,1,3),deck.offset(4,0,3),deck.offset(4,0,2),deck.offset(4,0,1),deck.offset(4,0,0));
        Runnable turn=()->{
            handle.tick();handle.turn(false);
            for(var g:gears)((com.simibubi.create.content.kinetics.base.KineticBlockEntity)l.getBlockEntity(g)).tick();
            drive.tick();
        };
        for(int i=0;i<20;i++)turn.run();
        check(l.getBlockState(p).is(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:cargo_gate")))
            && l.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)==Direction.WEST
            && drive.calculateStressApplied()==8 && drive.getSpeed()!=0,"trench hand drive powers 5x5 cargo gate "+drive.getSpeed());
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
        player.moveTo(net.minecraft.world.phys.Vec3.atCenterOf(p.west(2)));
        var hit=new net.minecraft.world.phys.BlockHitResult(p.getCenter(),Direction.WEST,p,false);
        var open=net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
        for(boolean state:new boolean[]{true,false}){
            l.getBlockState(p).useWithoutItem(l,player,hit);
            for(int i=0;i<115;i++)turn.run();
            for(int z=-2;z<=2;z++)for(int y=0;y<5;y++){
                var q=p.offset(0,y,z);
                var panel=l.getBlockState(q);
                check(panel.getValue(open)==state && panel.getCollisionShape(l,q).isEmpty()==(state && y<4 && Math.abs(z)<2),
                    "sliding gate 5x5 collision "+q+" open="+state);
            }
        }
    }

    static BlockPos plotted;
    static net.minecraft.world.item.ItemStack chart;
    static void stand(ServerLevel level,String name,BoundingBox box,BlockPos feet,Direction facing,String tier){
        // FULL chunks publish worldgen entities via a queued main-thread transition.
        while(level.getChunkSource().pollTask()){}
        var stands=level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class,
            new net.minecraft.world.phys.AABB(box.minX(),box.minY(),box.minZ(),box.maxX()+1,box.maxY()+1,box.maxZ()+1));
        check(stands.size()==1,name+" single stand, found "+stands.size()+" at "+feet+" in "+level.getChunkAt(feet).getFullStatus());
        var stand=stands.getFirst();
        var approach=feet.relative(facing);
        check(stand.blockPosition().equals(feet) && stand.getDirection()==facing && stand.isShowArms()
                && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())
                && level.isEmptyBlock(approach) && level.isEmptyBlock(approach.above())
                && level.getBlockState(feet.below()).isFaceSturdy(level,feet.below(),Direction.UP),
                name+" stand on dry floor facing clear aisle "+stand.position()+" "+stand.getDirection()+" expected "+feet+" "+facing);
        var player=new net.minecraft.world.entity.player.Player(level,approach,0,new GameProfile(UUID.randomUUID(),"Salvager")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        player.moveTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(approach));
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var parts=List.of("boots","leggings","chestplate","helmet");
        var sample=new double[]{.2,.65,1.2,1.8};
        for(int i=0;i<4;i++){
            var result=stand.interactAt(player,new net.minecraft.world.phys.Vec3(0,sample[i],0),hand);
            var stack=player.getMainHandItem();
            check(result.consumesAction() && stack.getCount()==1 && BuiltInRegistries.ITEM.getKey(stack.getItem())
                .equals(ResourceLocation.parse("bellwake:"+tier+"_"+parts.get(i))),name+" removable "+tier+" "+parts.get(i));
            player.setItemSlot(player.getEquipmentSlotForItem(stack),stack);
            player.setItemInHand(hand,net.minecraft.world.item.ItemStack.EMPTY);
        }
        check(bellwake.Diving.suit(player)==bellwake.Diving.Suit.valueOf(tier.toUpperCase(Locale.ROOT)),name+" complete suit seals");
        for(var slot:net.minecraft.world.entity.EquipmentSlot.values())if(slot.getType()==net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR){
            stand.setItemSlot(slot,player.getItemBySlot(slot));
            player.setItemSlot(slot,net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    static void station(ServerLevel level,String name) throws Exception {
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var target = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(name)));
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(target),
            name.endsWith("trench_station") ? Objects.requireNonNull(plotted) : new BlockPos(0,63,0), 100, false);
        check(found != null && found.getSecond().equals(target), name + " located by world generator");
        var origin = level.getChunkAt(found.getFirst());
        var start = origin.getStartForStructure(target.value());
        check(start != null && start.isValid(), name + " generated a valid start in chunk " + origin.getPos());
        var box = start.getBoundingBox();
        var chunks = box.intersectingChunks().map(p -> level.getChunk(p.x, p.z)).toList();
        var desks=chunks.stream().flatMap(c->c.getBlockEntities().values().stream())
            .filter(t->t instanceof LecternBlockEntity && box.isInside(t.getBlockPos()))
            .map(t->(LecternBlockEntity)t).toList();
        check(desks.size()==1 && desks.getFirst().hasBook() && desks.getFirst().getBlockState().getValue(LecternBlock.HAS_BOOK),
            name+" signed log on one lectern");
        var log=desks.getFirst().getBook().get(DataComponents.WRITTEN_BOOK_CONTENT);
        var place=switch(name){
            case "bellwake:cliff_outpost"->"BREAKWATER";
            case "bellwake:shelf_outpost"->"SOUNDING";
            case "bellwake:bathyal_station"->"BATHYAL";
            default->"TRENCH";
        };
        check(log!=null && log.author().equals("E. Venn") && log.pages().size()==3 && desks.getFirst().getPage()==0
            && log.getPages(false).stream().allMatch(page->page.getString().startsWith(place)
                && page.getString().contains("\n") && !page.getString().contains("\\n")),name+" three readable crew log pages");
        var story=log.getPages(false).stream().map(p->p.getString()).collect(java.util.stream.Collectors.joining(" "));
        var clues=switch(place){
            case "BREAKWATER"->List.of("Sounder","Sounding","Lineman","500 m","1,200 m","backtank");
            case "SOUNDING"->List.of("BATHYAL","Breaker","1,800 m","floating platform");
            case "BATHYAL"->List.of("Breaker","1,800 m","spare","trench","chart","sonar");
            default->List.of("spare","1,800 m","vault","knocks");
        };
        check(clues.stream().allMatch(story::contains),name+" signed log has the right suit and route clues");
        var source=ResourceLocation.parse("bellwake:station_logs/"+place.toLowerCase(Locale.ROOT));
        var table=level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,source));
        var params=new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,desks.getFirst().getBlockPos().getCenter())
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        var recovered=table.getRandomItems(params);
        check(recovered.size()==1 && net.minecraft.world.item.ItemStack.matches(recovered.getFirst(),desks.getFirst().getBook()),
            source+" replacement matches the signed original");
        var context = StructurePieceSerializationContext.fromLevel(level);
        var tag = ChunkSerializer.write(level, origin).getCompound("structures").getCompound("starts").getCompound(name);
        var restored = StructureStart.loadStaticStart(context, tag.copy(), level.getSeed());
        check(restored != null && restored.isValid() && restored.getBoundingBox().equals(box) &&
              restored.createTag(context, restored.getChunkPos()).equals(tag), name + " start and pieces survive NBT round trip");
        check(chunks.size() > 1 && chunks.stream().allMatch(chunk -> {
            var references = ChunkSerializer.write(level, chunk).getCompound("structures").getCompound("References");
            return Arrays.stream(references.getLongArray(name)).anyMatch(id -> id == start.getChunkPos().toLong());
        }), name + " saved references in all " + chunks.size() + " intersecting chunks");

        // Resample natural terrain at the actual rotated template position, before any foundations.
        var piece=(net.minecraft.world.level.levelgen.structure.TemplateStructurePiece)start.getPieces().getFirst();
        var gen=level.getChunkSource().getGenerator();
        var ctx=new net.minecraft.world.level.levelgen.structure.Structure.GenerationContext(level.registryAccess(),
            gen,gen.getBiomeSource(),level.getChunkSource().randomState(),level.getStructureManager(),
            level.getSeed(),start.getChunkPos(),level,b->true);
        var bed=Class.forName("bellwake.Seabed");
        var sampler=bed.getDeclaredMethod("sampler",ctx.getClass());
        sampler.setAccessible(true);
        var floor=sampler.invoke(null,ctx);
        var height=bed.getDeclaredMethod("height",ctx.getClass(),sampler.getReturnType(),int.class,int.class);
        height.setAccessible(true);
        if(name.endsWith("_station")){
            boolean vault=name.endsWith("trench_station");
            var center=piece.templatePosition().offset(vault?10:13,11,vault?10:8);
            System.out.println("SITE "+name+" deck "+center+" locate "+found.getFirst());
            int predicted=(int)height.invoke(null,ctx,floor,center.getX(),center.getZ());
            check(center.getY()==predicted+7 && (vault?predicted<=-1715:Math.abs(center.getY()+1000)<=64),
                name+" correct deck and predicted bed "+predicted);
            check(center.atY(0).equals(found.getFirst().atY(0)),"locate centered on bell axis");
            if(vault)check(center.above(6).equals(plotted),"chart matches real trench collar "+plotted);
            else{
                var step=Class.forName("bellwake.TrenchChart").getDeclaredMethod("advance",ServerLevel.class);
                step.setAccessible(true);
                long then=System.nanoTime();
                for(int i=0;i<8000;i++)step.invoke(null,level);
                System.out.println("SURVEY ms "+(System.nanoTime()-then)/1000000);
            }
            stand(level,name,box,center.offset(-3,1,-3),Direction.SOUTH,"breaker");
            deep(level,center,vault);
            breach(level,center,Rotation.NONE,vault?-4:5);
            return;
        }
        boolean shelf=name.endsWith("shelf_outpost");
        var feet=shelf?new BlockPos(14,7,3):new BlockPos(4,7,5);
        stand(level,name,box,piece.templatePosition().offset(feet.rotate(piece.getRotation())),
            piece.getRotation().rotate(Direction.SOUTH),shelf?"lineman":"sounder");
        for(int z:new int[]{-4,0,4}){
            var anchor=piece.templatePosition().offset(new BlockPos(shelf?1:6,6,(shelf?6:7)+z).rotate(piece.getRotation()));
            var over=anchor.relative(piece.getRotation().rotate(Direction.EAST),6);
            int rear=(int)height.invoke(null,ctx,floor,anchor.getX(),anchor.getZ())-1;
            int front=(int)height.invoke(null,ctx,floor,over.getX(),over.getZ())-1;
            check(rear-front>=(z==0?5:4) && rear>=anchor.getY()-(shelf?0:5) && front<=over.getY()-(shelf?3:4),
                name+" cliff drop "+(rear-front)+" at offset "+z+" (floor "+anchor.getY()+", rock "+rear+" to "+front+")");
        }
        System.out.println("SITE "+box);
        if(name.endsWith("shelf_outpost")){
            check(box.maxY()<level.getSeaLevel()-1,"entire shelf station underwater");
            int depth=level.getSeaLevel()-(box.minY()+6);
            check(floor==null?depth>=14:Math.abs(depth-500)<=25,"Sounding deck depth "+depth+" m");
            var wet=new ArrayList<BlockPos>();
            var dry=new ArrayList<BlockPos>();
            int barrels=0;
            var lights=new ArrayList<bellwake.IndustrialFloodlight.Fixture>();
            var windows=new ArrayList<BlockPos>();
            BlockPos panel=null;
            com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity press=null;
            com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity crank=null;
            boolean desk=false;
            bellwake.DockingCollar.Port port=null;
            for(var p:BlockPos.betweenClosed(box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ())){
                var block=level.getBlockState(p);
                if(block.is(Blocks.LECTERN)){
                    var face=block.getValue(LecternBlock.FACING);
                    desk=p.getY()==box.minY()+7 && level.getBlockState(p.below()).is(Blocks.DARK_OAK_PLANKS)
                        && level.isEmptyBlock(p.above()) && level.isEmptyBlock(p.relative(face))
                        && face==piece.getRotation().rotate(Direction.NORTH);
                }
                if(block.getBlock() instanceof bellwake.DockingPanel)panel=p.immutable();
                if(block.getBlock() instanceof bellwake.ObservationWindow)windows.add(p.immutable());
                if(level.getBlockEntity(p) instanceof bellwake.IndustrialFloodlight.Fixture d)lights.add(d);
                if(p.getY()==box.minY()+6 && block.is(Blocks.WATER) && level.getBlockState(p.above()).isAir())wet.add(p.immutable());
                if(p.getY()==box.minY()+8 && block.isAir())dry.add(p.immutable());
                if(level.getBlockEntity(p) instanceof BarrelBlockEntity b && b.getLootTable()!=null)barrels++;
                if(level.getBlockEntity(p) instanceof com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity m)press=m;
                if(level.getBlockEntity(p) instanceof com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity m){
                    if(p.getY()==box.minY()+9)crank=m;
                }
                if(level.getBlockEntity(p) instanceof bellwake.DockingCollar.Port m)port=m;
            }
            check(wet.size()==9 && wet.stream().allMatch(p->level.getFluidState(p.below(3)).is(FluidTags.WATER)),
                "open 3x3 swim entrance "+wet);
            check(barrels==3 && dry.size()>80,"two supply lockers, emergency stores and dry workspace "+dry.size());
            for(int i=0;i<5;i++)for(var p:BlockPos.betweenClosed(box.minX()-1,box.minY()+4,box.minZ()-1,box.maxX()+1,box.maxY(),box.maxZ()+1)){
                var f=level.getFluidState(p);
                if(!f.isEmpty())f.tick(level,p);
            }
            check(dry.stream().allMatch(p->level.getBlockState(p).isAir()),"dry workspace after fluid updates");
            check(desk,"Sounding lectern on structural floor with clear approach");
            check(press!=null && crank!=null,"Create press with crank");
            crank.tick();press.tick();
            crank.turn(false);
            for(int i=0;i<5;i++){crank.tick();press.tick();}
            check(press.getSpeed()!=0,"press turns at "+press.getSpeed()+" rpm");
            fixtures(level,lights,windows);
            check(panel!=null,"station control panel");
            collar(level,panel,port,piece.getRotation().rotate(Direction.WEST),Dock.CLIFF);
            breach(level,piece.templatePosition().offset(new BlockPos(0,6,6).rotate(piece.getRotation())),piece.getRotation(),10);
            return;
        }
        var machines=new ArrayList<com.simibubi.create.content.kinetics.base.KineticBlockEntity>();
        bellwake.BellWinch.Drive winch=null;
        com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity wheel=null;
        for(var p:BlockPos.betweenClosed(box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ())){
            if(level.getBlockEntity(p) instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k){
                machines.add(k);
                if(k instanceof bellwake.BellWinch.Drive w)winch=w;
                if(k instanceof com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity m)wheel=m;
            }
        }
        check(winch!=null && wheel!=null,"drum and wheel");
        var pos=winch.getBlockPos();
        for(int i=0;i<100;i++){
            if(i%5==0) for(var p:BlockPos.betweenClosed(pos.offset(-7,-5,-7),pos.offset(7,0,7))){
                var f=level.getFluidState(p);
                if(!f.isEmpty())f.tick(level,p);
            }
            for(var k:machines)k.tick();
        }
        for(var k:machines)System.out.println("DRIVE "+k.getBlockPos()+" "+k.getBlockState()+" "+k.getSpeed());
        var cabins=level.getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(pos).inflate(6));
        check(cabins.size()==1,"single cabin at "+pos);
        check(Math.abs(winch.getSpeed())==32 && winch.getSpeed()==4*wheel.getSpeed(),"wheel to drum "+winch.getSpeed()+" rpm");
        var bell=cabins.getFirst();
        var pilot=new net.minecraft.world.entity.player.Player(level,pos,0,new GameProfile(UUID.randomUUID(),"Pilot")){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
        var shift=bell.getClass().getDeclaredMethod("shift",net.minecraft.world.entity.player.Player.class);
        shift.setAccessible(true);
        var startPos=bell.position();
        var facing=winch.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        var over=net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.relative(facing.getClockWise(),4).below(3));
        check(startPos.distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos.relative(facing,4).below(3)))<.01,"boarding pad");
        pilot.moveTo(startPos);
        check(bell.interact(pilot,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction() && pilot.getVehicle()==bell,"pilot aboard");
        var obstruction=pos.relative(facing,4).relative(facing.getClockWise(),2).below(2);
        level.setBlockAndUpdate(obstruction,Blocks.STONE.defaultBlockState());
        shift.invoke(bell,pilot);
        for(int i=0;i<8;i++){bell.tickCount++;bell.tick();}
        check(bell.position().equals(startPos),"blocked arc holds cabin on pad");
        level.removeBlock(obstruction,false);
        shift.invoke(bell,pilot);
        for(int i=0;i<65;i++){bell.tickCount++;bell.tick();}
        check(bell.position().distanceTo(over)<.01 && pilot.getVehicle()==bell,"loaded 90 degree swing over open water "+bell.position());
        shift.invoke(bell,pilot);
        for(int i=0;i<600 && bell.getY()>level.getSeaLevel()-2;i++){bell.tickCount++;bell.tick();}
        check(bell.getY()<=level.getSeaLevel()-2,"lower overboard to "+bell.getY());
        shift.invoke(bell,pilot);
        for(int i=0;i<10;i++){bell.tickCount++;bell.tick();}
        shift.invoke(bell,pilot);
        for(int i=0;i<600 && bell.getY()<pos.getY()-3;i++){bell.tickCount++;bell.tick();}
        check(bell.getY()==pos.getY()-3,"hoist back to deck");
        shift.invoke(bell,pilot);
        for(int i=0;i<20;i++){bell.tickCount++;bell.tick();}
        var paused=bell.position();
        check(paused.distanceTo(over)>1 && paused.distanceTo(startPos)>1,"partway home");
        var driveTag=winch.saveWithoutMetadata(level.registryAccess());
        var cabTag=bell.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        check(driveTag.getFloat("Slew")>0 && driveTag.getFloat("Slew")<1 && driveTag.getUUID("Cabin").equals(bell.getUUID())
            && cabTag.getInt("Swing")==-1,"saved angle, returning direction and cabin identity");
        var copy=winch.getType().create(pos,winch.getBlockState());
        copy.loadWithComponents(driveTag,level.registryAccess());
        check(copy.saveWithoutMetadata(level.registryAccess()).getFloat("Slew")==driveTag.getFloat("Slew"),"crane angle survives NBT round trip");
        var wheelPos=wheel.getBlockPos();
        var link=machines.stream().filter(k->k instanceof bellwake.CraneGirder.Axle &&
            k.getBlockPos().getY()==pos.getY()-1 && k.getBlockPos().distSqr(wheelPos)==36).findFirst().orElseThrow();
        var old=link.getBlockState();
        var cut=link.getBlockPos();
        level.removeBlock(cut,false);
        for(int i=0;i<20;i++)for(var k:machines)if(!k.isRemoved())k.tick();
        check(winch.getSpeed()==0,"broken boom stops the drive");
        for(int i=0;i<20;i++){bell.tickCount++;bell.tick();}
        check(bell.position().equals(paused),"power loss holds swing");
        level.setBlockAndUpdate(cut,old);
        machines.add((bellwake.CraneGirder.Axle)level.getBlockEntity(cut));
        for(int i=0;i<20;i++)for(var k:machines)if(!k.isRemoved())k.tick();
        check(Math.abs(winch.getSpeed())==32,"replacing the diagonal link restarts the drive");
        for(int i=0;i<45;i++){bell.tickCount++;bell.tick();}
        check(bell.position().distanceTo(startPos)<.01 && pilot.getVehicle()==bell,"same cabin returns to boarding pad after power restored");
        shift.invoke(bell,pilot);
        for(int i=0;i<16;i++){bell.tickCount++;bell.tick();}
        shift.invoke(bell,pilot);
        var stopped=bell.position();
        for(int i=0;i<8;i++){bell.tickCount++;bell.tick();}
        check(stopped.distanceTo(startPos)>1 && stopped.equals(bell.position()),"manual swing brake");
        shift.invoke(bell,pilot);
        for(int i=0;i<20;i++){bell.tickCount++;bell.tick();}
        check(bell.position().distanceTo(startPos)<.01,"manual reversal to pad");
    }
}
