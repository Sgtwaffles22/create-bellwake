package bellwake;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One vessel, one persisted start. Each chunk places only its own slice of the hull. */
public final class MetalWreck extends Structure {
    private static final MapCodec<MetalWreck> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(settingsCodec(instance), ResourceLocation.CODEC.fieldOf("template")
            .forGetter(w -> w.templateId)).apply(instance, MetalWreck::new));
    private static final DeferredRegister<StructureType<?>> TYPES =
        DeferredRegister.create(Registries.STRUCTURE_TYPE, "bellwake");
    private static final DeferredRegister<StructurePieceType> PIECES =
        DeferredRegister.create(Registries.STRUCTURE_PIECE, "bellwake");
    private static final Supplier<StructureType<MetalWreck>> TYPE =
        TYPES.register("metal_wreck", () -> () -> CODEC);
    private static final Supplier<StructurePieceType> HULL =
        PIECES.register("hull", () -> (StructurePieceType.StructureTemplateType) Hull::new);

    static final Supplier<StructureType<CliffOutpost>> OUTPOST =
        TYPES.register("cliff_outpost", () -> () -> CliffOutpost.CODEC);
    static final Supplier<StructureType<ShelfOutpost>> SHELF =
        TYPES.register("shelf_outpost", () -> () -> ShelfOutpost.CODEC);
    static final Supplier<StructureType<DeepStation>> BATHYAL =
        TYPES.register("bathyal_station", () -> () -> DeepStation.BATHYAL);
    static final Supplier<StructureType<DeepStation>> TRENCH =
        TYPES.register("trench_station", () -> () -> DeepStation.TRENCH);
    static final Supplier<StructureType<AbyssalSite>> LAB =
        TYPES.register("abandoned_station", () -> () -> AbyssalSite.LAB);
    static final Supplier<StructureType<AbyssalSite>> SALVAGE =
        TYPES.register("sunken_cargo", () -> () -> AbyssalSite.CARGO);
    static final Supplier<StructureType<SunkenCity>> CITY =
        TYPES.register("city", () -> () -> SunkenCity.CODEC);
    static final Supplier<StructurePieceType> BASIN =
        PIECES.register("city_basin", () -> SunkenCity.Basin::new);

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private final ResourceLocation templateId;
    private MetalWreck(StructureSettings settings, ResourceLocation templateId) {
        super(settings);
        this.templateId = templateId;
    }

    @Override public StructureType<?> type() { return TYPE.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var generator = ctx.chunkGenerator();
        int sea = generator.getSeaLevel();
        BlockPos center = ctx.chunkPos().getMiddleBlockPosition(sea - 5);
        // Reject inland candidates before paying for terrain sampling or template loading.
        var biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX()),
            QuartPos.fromBlock(center.getY()), QuartPos.fromBlock(center.getZ()), ctx.randomState().sampler());
        if (!ctx.validBiome().test(biome)) return Optional.empty();
        var template = ctx.structureTemplateManager().get(templateId);
        if (template.isEmpty()) return Optional.empty();
        Vec3i size = template.get().getSize();
        if (size.getX() < 5 || size.getZ() < 7 || size.getX() > 121 || size.getZ() > 121) return Optional.empty();
        var column = generator.getBaseColumn(center.getX(), center.getZ(), ctx.heightAccessor(), ctx.randomState());
        if (!column.getBlock(center.getY()).getFluidState().is(FluidTags.WATER)) return Optional.empty();

        try {
            return locate(ctx, center, template.get(), Seabed.sampler(ctx));
        } catch (ReflectiveOperationException e) {
            Seabed.unsupported(e);
            return Optional.empty();
        }
    }

    private Optional<GenerationStub> locate(GenerationContext ctx, BlockPos center, StructureTemplate template,
                                             Seabed.Sampler sampler) throws ReflectiveOperationException {
        var size = template.getSize();
        // Try the other axis if the first heading straddles a shelf or a trench.
        Rotation heading = Rotation.getRandom(ctx.random());
        for (int attempt = 0; attempt < 2; attempt++) {
            Rotation turn = attempt == 0 ? heading : heading.getRotated(Rotation.CLOCKWISE_90);
            if (nearSeaStructure(ctx, template.getSize(turn))) continue;
            int keel = fit(ctx, center, size, turn, sampler);
            if (keel == Integer.MIN_VALUE) continue;
            var midpoint = new BlockPos(center.getX(), keel, center.getZ());
            var origin = midpoint.subtract(new BlockPos(size.getX()/2, 0, size.getZ()/2).rotate(turn));
            return Optional.of(new GenerationStub(center, pieces ->
                pieces.addPiece(new Hull(ctx.structureTemplateManager(), templateId, origin, turn))));
        }
        return Optional.empty();
    }

    // Query the seeded placement grids, not chunks. Reading neighboring chunks here
    // could recursively trigger generation. Account for each rotated hull's footprint.
    static boolean nearSeaStructure(GenerationContext ctx, Vec3i span) {
        var sets = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (var key : List.of(BuiltinStructureSets.SHIPWRECKS, BuiltinStructureSets.OCEAN_RUINS,
                BuiltinStructureSets.OCEAN_MONUMENTS, BuiltinStructureSets.RUINED_PORTALS)) {
            var set = sets.get(key);
            if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement grid)) continue;
            // A ruin can have satellite buildings. Other sites fit inside a two-chunk margin.
            int pad = key.equals(BuiltinStructureSets.OCEAN_RUINS) ? 3 : 2;
            int dx = pad + (span.getX()/2 + 8) / 16, dz = pad + (span.getZ()/2 + 8) / 16;
            if (nearGrid(ctx, grid, dx, dz)) return true;
        }
        return false;
    }

    static boolean nearGrid(GenerationContext ctx, RandomSpreadStructurePlacement grid, int dx, int dz) {
        int cx = ctx.chunkPos().x, cz = ctx.chunkPos().z, step = grid.spacing();
        for (int x = Math.floorDiv(cx-dx, step) * step; x <= cx+dx; x += step) {
            for (int z = Math.floorDiv(cz-dz, step) * step; z <= cz+dz; z += step) {
                var candidate = grid.getPotentialStructureChunk(ctx.seed(), x, z);
                if (Math.abs(candidate.x - cx) <= dx && Math.abs(candidate.z - cz) <= dz) return true;
            }
        }
        return false;
    }

    private static int fit(GenerationContext ctx, BlockPos center, Vec3i size, Rotation rotation,
                           Seabed.Sampler sampler) throws ReflectiveOperationException {
        int length = size.getZ()/2 - 3, beam = size.getX()/2 - 2;
        // Sample along the keel about every 7–8 blocks, plus both sides at
        // alternating stations. Use an even half count to keep the tips narrow.
        int half = 2 * Math.max(2, (length + 14) / 15);
        int[] depths = new int[4 * half + 1];
        int count = 0;
        for (int step = -half; step <= half; step++) {
            int span = (step & 1) == 0 ? 0 : beam;
            for (int x = -span; x <= span; x += Math.max(1, span)) {
                BlockPos sample = center.offset(new BlockPos(x, 0, length*step/half).rotate(rotation));
                depths[count++] = Seabed.height(ctx, sampler, sample.getX(), sample.getZ());
            }
        }
        int amidships = depths[count/2];
        Arrays.sort(depths);
        // Bed the keel in sediment. Reject exposed funnels, deep overhangs and buried entrances.
        int keel = Math.min(amidships - 1, Math.min(depths[count/2] - 2, depths[count/5] - 1));
        // Settle up to one block farther into the bed to keep the funnel submerged.
        keel = Math.max(keel - 1, Math.min(keel, ctx.chunkGenerator().getSeaLevel() - 2 - size.getY()));
        // Bed a low end of the hull one block deeper, or reject a steeper shelf.
        keel = Math.min(keel, Math.max(keel - 1, depths[0] - 1));
        if (keel < ctx.heightAccessor().getMinBuildHeight() + 4 ||
            keel + size.getY() > ctx.chunkGenerator().getSeaLevel() - 2 ||
            depths[0] < keel || depths[count-1] > keel + 7 || depths[count-1-count/5] > keel + 5)
            return Integer.MIN_VALUE;
        return keel;
    }

    static final class Hull extends TemplateStructurePiece {
        private static StructurePlaceSettings placement(Rotation rotation) {
            // Both source water and waterloggable states are explicit in the template.
            return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        }

        Hull(StructureTemplateManager manager, ResourceLocation template, BlockPos origin, Rotation rotation) {
            super(HULL.get(), 0, manager, template, template.toString(), placement(rotation), origin);
        }

        Hull(StructureTemplateManager manager, CompoundTag tag) {
            super(HULL.get(), tag, manager, id -> placement(Rotation.valueOf(tag.getString("Heading"))));
        }

        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            super.addAdditionalSaveData(ctx, tag);
            tag.putString("Heading", getRotation().name());
        }

        @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
                                          RandomSource random, BoundingBox chunkBounds, ChunkPos chunk, BlockPos pivot) {
            // A shared piece can be visited by multiple generation workers. Never mutate its clip box.
            var local = placeSettings.copy().setBoundingBox(chunkBounds);
            // Only the four staffed outposts carry equipment stands. Vanilla clips each entity
            // to the chunk containing its transformed foot position.
            if (templateName.equals("bellwake:cliff_outpost") || templateName.equals("bellwake:shelf_outpost")
                    || templateName.equals("bellwake:bathyal_station")
                    || templateName.equals("bellwake:trench_station")) local.setIgnoreEntities(false);
            template.placeInWorld(world, templatePosition, pivot, local, random, Block.UPDATE_CLIENTS);
        }

        @Override protected void handleDataMarker(String label, BlockPos pos, ServerLevelAccessor level,
                                                   RandomSource random, BoundingBox box) {
            // Loot tables are encoded directly on the waterlogged chests.
        }
    }
}
