package bellwake;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.track.TrackBlock;
import net.minecraft.world.level.chunk.ProtoChunk;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

/** One start for the whole district network. Keep north fixed for the clock and route clues. */
final class SunkenCity extends Structure {
    static final MapCodec<SunkenCity> CODEC = simpleCodec(SunkenCity::new);
    private static final Vec3i SIZE = new Vec3i(171, 57, 144);
    private SunkenCity(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return MetalWreck.CITY.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int sea = ctx.chunkGenerator().getSeaLevel();
        var center = ctx.chunkPos().getMiddleBlockPosition(sea - 5);
        var climate = ctx.randomState().sampler();
        var source = ctx.biomeSource();
        int qy = QuartPos.fromBlock(center.getY());
        if (!ctx.validBiome().test(source.getNoiseBiome(QuartPos.fromBlock(center.getX()), qy,
                QuartPos.fromBlock(center.getZ()), climate))) return Optional.empty();
        if (MetalWreck.nearSeaStructure(ctx, SIZE)) return Optional.empty();
        var wrecks = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(Bellwake.id("metal_wrecks"));
        if (wrecks != null && wrecks.placement() instanceof RandomSpreadStructurePlacement grid
                && MetalWreck.nearGrid(ctx, grid, 9, 8)) return Optional.empty();

        // Sample the outlying districts as well as the station. The surface biome
        // remains authoritative even when the actual site is a kilometre deeper.
        try {
            Method sampler = Seabed.sampler(ctx);
            int[] beds = new int[25];
            int n = 0;
            for (int dx : new int[]{0,-64,64,-92,92}) for (int dz : new int[]{0,-60,52,-80,76}) {
                int x = center.getX()+dx, z = center.getZ()+dz;
                var biome = source.getNoiseBiome(QuartPos.fromBlock(x), qy, QuartPos.fromBlock(z), climate);
                // Icebergs can mask the floor and cut through a shallow clock tower.
                if (!biome.is(BiomeTags.IS_OCEAN) || (sampler == null &&
                        (biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN))))
                    return Optional.empty();
                int bed = Seabed.height(ctx, sampler, x, z);
                if (bed > sea-10 || (sampler != null && bed > sea-100)) return Optional.empty();
                beds[n++] = bed;
            }
            Arrays.sort(beds);
            if (sampler != null && beds[n-1]-beds[0] > 16) return Optional.empty();
            int floor = Math.min(sea-SIZE.getY()-5, beds[n/2]-1);
            if (floor < ctx.heightAccessor().getMinBuildHeight()+5) return Optional.empty();
            var column = ctx.chunkGenerator().getBaseColumn(center.getX(), center.getZ(),
                ctx.heightAccessor(), ctx.randomState());
            if (!column.getBlock(center.getY()).getFluidState().is(FluidTags.WATER)) return Optional.empty();
            return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new Basin(center, floor, ctx.structureTemplateManager()))));
        } catch (ReflectiveOperationException e) {
            Seabed.unsupported(e);
            return Optional.empty();
        }
    }

    static final class Basin extends StructurePiece {
        private final StructureTemplateManager templates;

        Basin(BlockPos center, int y, StructureTemplateManager templates) {
            super(MetalWreck.BASIN.get(), 0, new BoundingBox(center.getX()-116, y-3, center.getZ()-106,
                center.getX()+116, y+SIZE.getY(), center.getZ()+106));
            this.templates = templates;
        }
        Basin(StructurePieceSerializationContext ctx, CompoundTag tag) {
            super(MetalWreck.BASIN.get(), tag);
            templates = ctx.structureTemplateManager();
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            // Station coordinates are fully determined by the saved bounds.
        }

        @Override public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            var center = boundingBox.getCenter();
            int floor = boundingBox.minY()+3;
            int cx = center.getX(), cz = center.getZ();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
                for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                    sculpt(world, pos, x, z, x-cx, z-cz, floor);
                }
            }
            // Only touch this chunk. No shared mutable clip or read of neighboring terrain.
            int dx = chunk.x-(cx >> 4), dz = chunk.z-(cz >> 4);
            if (Math.abs(dx) > 5 || dz < -5 || dz > 4) return;
            var tile = templates.get(Bellwake.id("city/tiles/"+dx+"_"+dz));
            if (tile.isEmpty()) return;
            var settings = new StructurePlaceSettings().setKnownShape(true).setBoundingBox(clip)
                .setIgnoreEntities(true).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
            var origin = new BlockPos(chunk.getMinBlockX(), floor+1, chunk.getMinBlockZ());
            tile.get().placeInWorld(world, origin, pivot, settings, random, Block.UPDATE_CLIENTS);
            // WorldGenRegion queues a dummy entity for every EntityBlock. Create
            // only supplies a track entity for a turn, never for a straight.
            if (world.getChunk(chunk.x, chunk.z) instanceof ProtoChunk proto) {
                for (var rail : tile.get().filterBlocks(origin, settings, AllBlocks.TRACK.get())) {
                    var pending = proto.getBlockEntityNbt(rail.pos());
                    if (pending != null && "DUMMY".equals(pending.getString("id"))
                            && !rail.state().getValue(TrackBlock.HAS_BE))
                        proto.removeBlockEntity(rail.pos());
                }
            }
        }

        private static final int MAX_FILL = 16;

        private static boolean protectedBlock(BlockState state) {
            return state.hasBlockEntity() || state.is(Blocks.BEDROCK) || state.is(BlockTags.ICE)
                || state.is(Blocks.FROSTED_ICE) || state.getFluidState().is(FluidTags.LAVA);
        }

        private static boolean ground(BlockState state) {
            return !protectedBlock(state) && state.getFluidState().isEmpty() && state.isSolid();
        }

        private static void sculpt(WorldGenLevel world, BlockPos.MutableBlockPos pos,
                int x, int z, int dx, int dz, int floor) {
            // Rounded, gently irregular rim. At depth, blend only the local relief.
            double distance = Math.hypot(Math.max(0, Math.abs(dx)-66), Math.max(0, Math.abs(dz)-55));
            double t = Math.max(0, distance-23)/(23 + 2*Math.sin(x*.11) + 2*Math.cos(z*.09));
            if (t >= 1) return;
            // An ocean heightmap can report the top of an iceberg a kilometre above
            // the city. Follow only the terrain connected to the local basin floor.
            int top = Math.min(world.getSeaLevel()-1, floor+SIZE.getY());
            int lowest = Math.max(world.getMinBuildHeight()+1, floor-MAX_FILL);
            int bed = floor;
            while (bed >= lowest && !ground(world.getBlockState(pos.set(x,bed,z)))) bed--;
            if (bed < lowest) return;
            while (bed < top && ground(world.getBlockState(pos.set(x,bed+1,z)))) bed++;
            if (bed == top) return;
            int target = floor + (int)Math.round(t*t*(3-2*t)*(bed-floor));
            if (t > 0 && target == bed) return;

            // Validate the complete column before clearing anything. Fill down to
            // existing terrain or leave this column alone at cliffs and cave mouths.
            int bottom = Math.min(target-2, bed+1);
            if (bottom <= world.getMinBuildHeight() || target-bottom+1 > MAX_FILL) return;
            var anchor = world.getBlockState(pos.set(x,bottom-1,z));
            if (!ground(anchor) || !anchor.isFaceSturdy(world, pos, net.minecraft.core.Direction.UP)) return;
            int clearTo = t > 0 ? bed : top;
            for (int y = bottom; y <= Math.max(target,clearTo); y++) {
                var state = world.getBlockState(pos.set(x,y,z));
                if (protectedBlock(state)) return;
            }
            for (int y = target+1; y <= clearTo; y++) {
                pos.set(x,y,z);
                var state = world.getBlockState(pos);
                if (!(state.is(Blocks.WATER) && state.getFluidState().isSource()))
                    world.setBlock(pos, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            // Lenses of pale sediment on the level bed, exposed rock on the bank.
            double silt = Math.sin(x*.16 + Math.cos(z*.2)) + Math.cos(z*.22 + x*.08);
            Block surface = target <= floor+1 ? (silt > .4 ? Blocks.SAND : Blocks.GRAVEL)
                : (silt < -.5 ? Blocks.TUFF : Blocks.STONE);
            for (int y = target; y >= bottom; y--) {
                pos.set(x,y,z);
                var material = y == target ? surface : Blocks.STONE;
                world.setBlock(pos, material.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
