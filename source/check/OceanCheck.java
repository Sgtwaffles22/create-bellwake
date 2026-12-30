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

    public static void run() throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Bootstrap.validate();
        ServerModLoader.load();
        NeoForge.EVENT_BUS.addListener(OceanCheck::start);
        var save = LevelStorageSource.createDefault(Path.of(".")).createAccess("test");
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
            inspect(level, "bellwake:salvage_tug", 63, Set.of("cargo", "engine_room", "bridge"));
            inspect(level, "bellwake:ocean_liner", 109, Set.of("cargo", "engine_room", "bridge", "provisions", "purser"));
            System.out.println("OCEAN TESTS PASSED");
            System.exit(0);
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    static void inspect(ServerLevel level, String name, int length, Set<String> expected) {
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var target = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(name)));
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(target),
            new BlockPos(0, 63, 0), 100, false);
        check(found != null && found.getSecond().equals(target), name + " located by world generator");
        var origin = level.getChunkAt(found.getFirst());
        var start = origin.getStartForStructure(target.value());
        check(start != null && start.isValid(), name + " generated a valid start in chunk " + origin.getPos());
        var box = start.getBoundingBox();
        var chunks = box.intersectingChunks().map(p -> level.getChunk(p.x, p.z)).toList();
        var context = StructurePieceSerializationContext.fromLevel(level);
        var tag = ChunkSerializer.write(level, origin).getCompound("structures").getCompound("starts").getCompound(name);
        var restored = StructureStart.loadStaticStart(context, tag.copy(), level.getSeed());
        check(restored != null && restored.isValid() && restored.getBoundingBox().equals(box) &&
              restored.createTag(context, restored.getChunkPos()).equals(tag), name + " start and pieces survive NBT round trip");
        check(chunks.size() > 1 && chunks.stream().allMatch(chunk -> {
            var references = ChunkSerializer.write(level, chunk).getCompound("structures").getCompound("References");
            return Arrays.stream(references.getLongArray(name)).anyMatch(id -> id == start.getChunkPos().toLong());
        }), name + " saved references in all " + chunks.size() + " intersecting chunks");
        var center = box.getCenter();
        var generator = level.getChunkSource().getGenerator();
        int floor = generator.getBaseHeight(center.getX(), center.getZ(), Heightmap.Types.OCEAN_FLOOR_WG,
                                            level, level.getChunkSource().randomState());
        // A deep-ocean carver may lower the bed after the noise column is sampled.
        // Measure contact separately, using the final generated blocks.
        check(level.getBiome(center).is(BiomeTags.IS_OCEAN) && box.maxY() < level.getSeaLevel() &&
              (PRESET.startsWith("descent:") || Math.abs(floor - box.minY()) <= 5),
              name + " below sea level in ocean at " + center.toShortString()
              + " (original terrain " + floor + ", wreck Y " + box.minY() + " to " + box.maxY() + ")");
        List<?> echoes = Tools.scan(level, center);
        check(echoes.size() > 1 && echoes.getFirst().toString().contains("position=" + center + ", wreck=true"),
              name + " detected by sonar with nearby loot");
        BlockPos end = box.getXSpan() > box.getZSpan() ? new BlockPos(box.minX(), center.getY(), center.getZ())
                                                       : new BlockPos(center.getX(), center.getY(), box.minZ());
        List<?> endEchoes = Tools.scan(level, end);
        var scout = Check.equipped(level, "breaker", "sonar");
        scout.moveTo(end.getX()+0.5, end.getY(), end.getZ()+0.5, 0, 0);
        check(Tools.activate(scout) && bellwake.Oxygen.read(scout).air() == 53 &&
              !endEchoes.isEmpty() && echoes.getFirst().equals(endEchoes.getFirst()),
              name + " handheld sonar in Breaker finds the same center from the hull end " + end.distManhattan(center) + " blocks away");

        var hull = (TemplateStructurePiece) restored.getPieces().getFirst();
        // Check the generated box in its actual orientation and the other three possible headings.
        var size = hull.template().getSize();
        for (var turn : Rotation.values()) {
            var bounds = turn == hull.getRotation() ? box :
                hull.template().getBoundingBox(BlockPos.ZERO, turn, BlockPos.ZERO, Mirror.NONE);
            boolean alongX = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
            if (bounds.getXSpan() != (alongX ? length : size.getX()) ||
                bounds.getZSpan() != (alongX ? size.getX() : length) || bounds.getYSpan() != size.getY())
                throw new AssertionError(name + " wrong dimensions for " + turn + " at " + bounds);
        }
        check(size.getZ() == length && size.getX() < length, name + " spans " + length + " blocks in all four headings"
              + " (generated " + hull.getRotation() + ", width " + size.getX() + ", height " + size.getY() + ")");
        if (name.equals("bellwake:ocean_liner")) checkWaterline(level, hull);
        Map<String,BlockPos> chests = new TreeMap<>();
        Set<Long> seeds = new HashSet<>();
        Set<BlockPos> relays = new HashSet<>();
        Map<Block,Integer> plating = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = level.getBlockState(p);
            if (state.getBlock() instanceof bellwake.Relay) relays.add(p.immutable());
            var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (id.getNamespace().equals("bellwake") && id.getPath().endsWith("_plating"))
                plating.merge(state.getBlock(), 1, Integer::sum);
        }
        int steel = 0;
        List<BlockPos> keel = new ArrayList<>();
        for (String finish : List.of("iron", "rusted", "ivory", "ochre", "verdigris")) {
            var id = ResourceLocation.parse("bellwake:" + finish + "_plating");
            var plate = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
            var plan = hull.template().filterBlocks(hull.templatePosition(), hull.placeSettings(), plate);
            for (var entry : plan) {
                var actual = level.getBlockState(entry.pos());
                if (!box.isInside(entry.pos()) || !actual.is(plate))
                    throw new AssertionError(name + " expected " + id + " at " + entry.pos() + ", found " + actual);
                if (entry.pos().getY() == box.minY()) keel.add(entry.pos());
            }
            int count = plating.getOrDefault(plate, 0);
            check(count == plan.size(), name + " " + finish + " plates match rotated template at "
                  + count + "/" + plan.size() + " positions");
            steel += count;
        }
        checkSeabed(level, name, box, keel);
        if (PRESET.startsWith("descent:")) checkDive(level, hull, name);
        if (PRESET.startsWith("descent:") && box.minY() < -900 && name.equals("bellwake:ocean_liner")) {
            // Submerge simulated players in the actual water above the ship.
            for (String suit : List.of("sounder","breaker","lineman")) {
                var p = new Check.PressureDiver(level, suit);
                p.moveTo(center.getX()+.5,box.maxY()+3,center.getZ()+.5,0,0);
                p.baseTick();p.baseTick();
                int meters=(int)Math.floor(level.getSeaLevel()-p.getEyeY());
                int limit=bellwake.Pressure.limit(bellwake.Diving.suit(p), level.getMinBuildHeight());
                p.expose(20);
                check(p.isUnderWater() && p.hits.size()==(meters>limit?1:0),
                    suit + " tested over abyssal liner at " + meters + " m, limit " + limit + " m, pressure hits " + p.hits.size());
            }
        }
        for (var expectedChest : hull.template().filterBlocks(hull.templatePosition(), hull.placeSettings(), Blocks.CHEST)) {
            var p = expectedChest.pos();
            var state = level.getBlockState(p);
            if (!(level.getBlockEntity(p) instanceof ChestBlockEntity chest) || chest.getLootTable() == null ||
                    !chest.getLootTable().location().toString().equals(expectedChest.nbt().getString("LootTable")))
                throw new AssertionError("Expected " + expectedChest + " at " + p + ", found " + state);
            var loot = chest.getLootTable().location();
            String key = loot.getPath().substring("chests/".length());
            if (chests.put(key,p.immutable()) != null) throw new AssertionError("Duplicate " + loot);
            seeds.add(chest.getLootTableSeed());
            check(state == expectedChest.state() && state.getFluidState().is(FluidTags.WATER) && !ChestBlock.isChestBlockedAt(level, p),
                  name + " " + key + " submerged chest with clear lid");
        }
        check(steel > 400 && chests.keySet().equals(expected) && seeds.size() == expected.size(),
              name + " generated " + steel + " hull plates and independently seeded chests " + chests.keySet());
        check(relays.size() == (expected.contains("purser") ? 2 : 1) && relays.stream().allMatch(p ->
                !level.getBlockState(p).getValue(Relay.INDICATOR) && !level.getBlockState(p).getValue(Relay.LIT)),
                name + " generated unpowered relays without indicator lights");
        checkDark(level, hull, name + " as generated");
        var reachable = waterRoutes(level, box);
        if (expected.contains("purser")) {
            var safe = chests.get("purser");
            check(!adjacent(safe, reachable), "Purser's vault sealed before opening the hatch");
            var relay = relays.stream().min(Comparator.comparingDouble(safe::distSqr)).orElseThrow();
            relays.remove(relay);
            var hatch = hatchAt(level, relay);
            var closed = level.getBlockState(hatch);
            check(reachable.contains(relay.above()) && reachable.contains(hatch.above()) &&
                  !closed.getValue(TrapDoorBlock.OPEN), "Vault controls reachable from ocean");
            check(operate(level, "repair_fork", relay) && poweredHatch(level, hatch),
                  "Handheld repair fork powers generated relay and opens submerged vault");
            checkDark(level, hull, name + " with vault relay powered");
            check(operate(level, "repair_fork", relay) && level.getBlockState(hatch) == closed &&
                  operate(level, "hydraulic_claw", hatch) && level.getBlockState(hatch).getValue(TrapDoorBlock.OPEN),
                  "Handheld hydraulic claw pries open the unpowered vault hatch");
            reachable = waterRoutes(level, box);
            check(level.setBlockAndUpdate(hatch, closed) && !level.getBlockState(relay).getValue(Relay.LIT),
                  "Vault hatch and relay restored");
        }
        var engine = relays.iterator().next();
        var hatch = hatchAt(level, engine);
        var closed = level.getBlockState(hatch);
        var off = level.getBlockState(engine);
        check(!closed.getValue(TrapDoorBlock.OPEN) && level.setBlock(engine, off.cycle(Relay.LIT), Block.UPDATE_ALL)
              && poweredHatch(level, hatch), name + " engine relay powers and opens the submerged hatch");
        checkDark(level, hull, name + " with engine relay powered");
        check(level.setBlock(engine, off, Block.UPDATE_ALL) && level.getBlockState(hatch) == closed,
              name + " engine hatch closes when power is removed");
        checkDark(level, hull, name + " after restoring controls");
        for (var entry : chests.entrySet()) {
            var chest = (ChestBlockEntity) level.getBlockEntity(entry.getValue());
            chest.unpackLootTable(null);
            check(adjacent(entry.getValue(), reachable) && chest.getLootTable() == null && !chest.isEmpty(),
                  name + " " + entry.getKey() + " has a flooded path and rolls actual loot");
            if (entry.getKey().equals("bridge") || entry.getKey().equals("purser")) {
                String title = entry.getKey().equals("bridge") ? "Last Watch" : "Unclaimed Baggage";
                boolean log = false;
                for (int i = 0; i < chest.getContainerSize(); i++) {
                    var book = chest.getItem(i).get(DataComponents.WRITTEN_BOOK_CONTENT);
                    if (book != null && book.title().raw().equals(title) && !book.pages().isEmpty()
                            && !book.pages().getFirst().raw().getString().isBlank()) log = true;
                }
                check(log, name + " recovered a readable copy of " + title);
            }
        }
    }

    static void checkSeabed(ServerLevel level, String name, BoundingBox box, List<BlockPos> keel) {
        // Use the rotated bottom plates only. Empty corners of the bounding box and
        // the overhanging bow should not count either for or against seabed contact.
        boolean alongX = box.getXSpan() > box.getZSpan();
        int length = alongX ? box.getXSpan() : box.getZSpan();
        int[] width = new int[length], grounded = new int[length];
        int first = length, last = -1, contacts = 0;
        for (var p : keel) {
            int i = alongX ? p.getX() - box.minX() : p.getZ() - box.minZ();
            first = Math.min(first, i);
            last = Math.max(last, i);
            width[i]++;
            var below = p.below();
            var bed = level.getBlockState(below);
            if (bed.getFluidState().isEmpty() && bed.isCollisionShapeFullBlock(level, below)) {
                grounded[i]++;
                contacts++;
            }
        }
        int span = last - first + 1;
        if (span < length / 2) throw new AssertionError(name + " has no continuous keel footprint");
        int mid = 0, midContacts = 0, supported = 0, gap = 0, longest = 0;
        for (int i = first; i <= last; i++) {
            if (i >= first + span / 3 && i <= last - span / 3) {
                mid += width[i];
                midContacts += grounded[i];
            }
            // A single rock under one edge cannot support an entire cross-section.
            if (width[i] > 0 && 2 * grounded[i] >= width[i]) {
                supported++;
                gap = 0;
            } else {
                longest = Math.max(longest, ++gap);
            }
        }
        check(4 * contacts >= 3 * keel.size() && mid > 0 && 5 * midContacts >= 4 * mid &&
              5 * supported >= 4 * span && longest <= (span + 7) / 8,
              name + " actual seabed contact " + contacts + "/" + keel.size() + " plates, "
              + midContacts + "/" + mid + " amidships, " + supported + "/" + span
              + " cross-sections supported, longest gap " + longest + " blocks");
    }

    static void checkWaterline(ServerLevel level, TemplateStructurePiece hull) {
        // The source design centers X on the keel. The saved template starts at its outer port edge.
        int halfWidth = hull.template().getSize().getX() / 2;
        int wet = 0, sealed = 0;
        for (int y = 4; y <= 11; y++) for (int z = 28; z <= 44; z++) {
            boolean opening = y >= 5 && y <= 6 && z >= 35 && z <= 37;
            // The upper shell flares from ten to eleven blocks out at different stations on each deck.
            int flare = switch (y) {
                case 7 -> 32;
                case 8, 9 -> 31;
                case 10 -> 30;
                case 11 -> 29;
                default -> Integer.MAX_VALUE;
            };
            int wall = z >= flare ? -11 : -10;
            for (int x = opening ? -12 : wall; x <= (opening ? 0 : wall); x++) {
                var local = new BlockPos(x + halfWidth, y, z);
                var p = hull.templatePosition().offset(StructureTemplate.calculateRelativePosition(hull.placeSettings(), local));
                var state = level.getBlockState(p);
                if (opening) {
                    if (!state.is(Blocks.WATER) || !state.getFluidState().isSource())
                        throw new AssertionError("Blocked waterline swim path at " + p + " by " + state);
                    wet++;
                } else {
                    if (!state.isCollisionShapeFullBlock(level, p))
                        throw new AssertionError("Unsealed port waterline at " + p + " with " + state);
                    sealed++;
                }
            }
        }
        check(wet == 78 && sealed == 130,
              "Liner port waterline has one clear 3 by 2 swim passage to the centerline and 130 sealed hull blocks");
    }

    static BlockPos hatchAt(ServerLevel level, BlockPos relay) {
        return Arrays.stream(Direction.values()).map(relay::relative)
            .filter(p -> level.getBlockState(p).is(Blocks.IRON_TRAPDOOR)).findFirst().orElseThrow();
    }

    static boolean poweredHatch(ServerLevel level, BlockPos hatch) {
        var state = level.getBlockState(hatch);
        return state.getValue(TrapDoorBlock.POWERED) && state.getValue(TrapDoorBlock.OPEN)
            && state.getFluidState().is(FluidTags.WATER);
    }

    // Invoke the actual optional mod after NeoForge has applied Bellwake's mixin.
    // A full block over a wet camera used to make The Long Descent reset depth to zero.
    static void checkDive(ServerLevel level, TemplateStructurePiece hull, String name) {
        try {
            var open = Class.forName("descent.client.DiveColumn").getMethod("open",
                net.minecraft.world.level.chunk.ChunkAccess.class, BlockPos.class, int.class);
            var box = hull.getBoundingBox();
            int sea = level.getSeaLevel();
            int covered = 0, matches = 0, at1081 = 0;
            List<String> failures = new ArrayList<>();
            BlockPos sample = null;
            // Sample all source-water cells placed in this wreck under a non-water roof.
            for (var water : hull.template().filterBlocks(hull.templatePosition(), hull.placeSettings(), Blocks.WATER)) {
                BlockPos eye = water.pos();
                if (!level.getFluidState(eye).is(FluidTags.WATER)) continue;
                BlockPos roof = eye.above();
                while (roof.getY() <= box.maxY() && level.getFluidState(roof).is(FluidTags.WATER)) roof = roof.above();
                if (roof.getY() > box.maxY()) continue;
                var chunk = level.getChunkAt(eye);
                if (!chunk.getNoiseBiome(eye.getX()>>2,(sea-1)>>2,eye.getZ()>>2).is(BiomeTags.IS_OCEAN)) continue;
                covered++;
                if ((boolean)open.invoke(null, chunk, eye, sea)) {
                    matches++;
                    if (sea - eye.getY() - 1 == 1081) { at1081++; sample = eye; }
                } else if (failures.size() < 4) failures.add(eye.toShortString()+" under "+level.getBlockState(roof).getBlock());
            }
            check(covered > 100 && matches == covered, name+" dive fade retained under decks at "+matches+"/"+covered+
                " covered camera positions"+(failures.isEmpty()?"":" misses "+failures));
            if (name.endsWith("ocean_liner") && box.minY() < -900) {
                check(at1081>0, "Deep liner retains dive fade at "+at1081+" positions at 1081 m with lamp off");
                // Verify a sustained stay under cover using the same depth gate and fade timer as OceanDive.
                var dive = Class.forName("descent.client.DiveState");
                var ctor = dive.getDeclaredConstructor(java.util.random.RandomGenerator.class);
                var fade = dive.getDeclaredMethod("fade",double.class,boolean.class,boolean.class);
                ctor.setAccessible(true);
                fade.setAccessible(true);
                Object diver = ctor.newInstance(new Random(7));
                float dark = 0;
                for (int t = 0; t < 30; t++) dark = (float)fade.invoke(diver,1081.5,false,true);
                float outside = dark;
                for (int t = 0; t < 100; t++) {
                    boolean ocean = (boolean)open.invoke(null,level.getChunkAt(sample),sample,sea);
                    dark = (float)fade.invoke(diver,ocean ? 1081.5 : 0.0,false,true);
                    if (dark != outside) throw new AssertionError("Brightening inside hull at tick "+t);
                }
                check(outside == 1f && dark == outside, "1081 m ambient darkness stays at full strength for 100 ticks under cover");
                BlockPos wet = box.getCenter().atY(box.maxY()+4);
                var chunk = level.getChunkAt(wet);
                check((boolean)open.invoke(null,chunk,wet,sea), "Normal deep ocean stays open above the liner");
                var before = level.getBlockState(wet.above());
                level.setBlock(wet.above(),Blocks.STONE.defaultBlockState(),Block.UPDATE_CLIENTS);
                check(!(boolean)open.invoke(null,chunk,wet,sea), "Stone overhang still blocks the ocean test");
                level.setBlock(wet.above(),before,Block.UPDATE_CLIENTS);
                check(!(boolean)open.invoke(null,chunk,wet.atY(sea+2),sea) &&
                      !(boolean)open.invoke(null,null,wet,sea), "Dry and unloaded camera columns remain excluded");
            }
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    static void checkDark(ServerLevel level, TemplateStructurePiece hull, String stage) {
        var box = hull.getBoundingBox();
        List<String> sources = new ArrayList<>();
        for (var pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = level.getBlockState(pos);
            int emission = state.getLightEmission(level, pos);
            if (emission == 0) continue;
            // The bounding box also contains unrelated seabed and underwater vegetation.
            for (var block : hull.template().filterBlocks(hull.templatePosition(), hull.placeSettings(), state.getBlock()))
                if (block.pos().equals(pos))
                    sources.add(state + " at " + pos.toShortString() + " emits " + emission);
        }
        check(sources.isEmpty(), stage + " emits no block light" + (sources.isEmpty() ? "" : " — " + sources));
    }

    static boolean operate(ServerLevel level, String tool, BlockPos target) {
        var diver = Check.equipped(level, "breaker", tool);
        diver.moveTo(target.getX()+0.5, target.getY()+1.0, target.getZ()+0.5, 0, 90);
        boolean ok = Tools.activate(diver);
        if (!ok) {
            var eye = diver.getEyePosition();
            var hit = level.clip(new ClipContext(eye, eye.add(diver.getLookAngle().scale(4)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, diver));
            throw new AssertionError(tool+" could not operate "+level.getBlockState(target)+" at "+target+
                ", ray hit "+level.getBlockState(hit.getBlockPos())+" at "+hit.getBlockPos());
        }
        return true;
    }

    // Flood fill from the top of the wreck through cells a swimming player can occupy.
    static Set<BlockPos> waterRoutes(ServerLevel level, BoundingBox box) {
        Set<BlockPos> seen = new HashSet<>();
        Queue<BlockPos> todo = new ArrayDeque<>();
        for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++)
            todo.add(new BlockPos(x, box.maxY(), z));
        while (!todo.isEmpty()) {
            var p = todo.remove();
            if (!box.isInside(p) || seen.contains(p)) continue;
            var state = level.getBlockState(p);
            if (!state.getFluidState().is(FluidTags.WATER)) continue;
            if (!state.getCollisionShape(level, p).isEmpty() &&
                !(state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN))) continue;
            seen.add(p);
            for (var d : Direction.values()) todo.add(p.relative(d));
        }
        return seen;
    }

    static boolean adjacent(BlockPos p, Set<BlockPos> route) {
        return Arrays.stream(Direction.values()).map(p::relative).anyMatch(route::contains);
    }
}
