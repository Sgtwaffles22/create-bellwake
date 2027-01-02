package bellwake;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Freestanding Hadal stations. The start chunk's center is always the bell axis. */
final class DeepStation extends Structure {
    static final MapCodec<DeepStation> BATHYAL=simpleCodec(s->new DeepStation(s,false));
    static final MapCodec<DeepStation> TRENCH=simpleCodec(s->new DeepStation(s,true));
    private final boolean trench;
    private DeepStation(StructureSettings settings,boolean trench){
        super(settings);
        this.trench=trench;
    }
    // Both templates start eleven blocks under the deck and put the collar six above it.
    static BlockPos collar(net.minecraft.world.level.ChunkPos start,StructurePiece first){
        return start.getMiddleBlockPosition(first.getBoundingBox().minY()+11+6);
    }
    @Override public StructureType<?> type(){
        return trench?MetalWreck.TRENCH.get():MetalWreck.BATHYAL.get();
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){
        if(ctx.heightAccessor().getMinBuildHeight()>-950)return Optional.empty();
        int sea=ctx.chunkGenerator().getSeaLevel();
        var center=ctx.chunkPos().getMiddleBlockPosition(sea-1);
        int x=center.getX(),z=center.getZ();
        if(!ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(sea-1),
            QuartPos.fromBlock(z),ctx.randomState().sampler())))return Optional.empty();
        try {
            var bed=Seabed.sampler(ctx);
            if(bed==null)return Optional.empty();
            int bottom=bed.height(x,z);
            // Heights are the first water block. Allow a little relief at the trench toe.
            if(trench){
                int reference=Seabed.trenchBed(ctx)+1;
                if(bottom<reference || bottom>reference+12)return Optional.empty();
            }else if(Math.abs(bottom+7+1000)>64)return Optional.empty();
            int deck=bottom+7;
            if(deck-11<ctx.heightAccessor().getMinBuildHeight() ||
                sea+7-(deck+6)-4>Pressure.limit(Diving.Suit.BREAKER,ctx.heightAccessor().getMinBuildHeight()))
                return Optional.empty();
            if(!ctx.chunkGenerator().getBaseColumn(x,z,ctx.heightAccessor(),ctx.randomState())
                .getBlock(sea-1).getFluidState().is(FluidTags.WATER))return Optional.empty();
            var sets=ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
            for(String name:new String[]{"shelf_outposts","metal_wrecks"}){
                var set=sets.get(Bellwake.id(name));
                if(set!=null && set.placement() instanceof RandomSpreadStructurePlacement grid &&
                    MetalWreck.nearGrid(ctx,grid,name.equals("metal_wrecks")?5:2, name.equals("metal_wrecks")?5:2))
                    return Optional.empty();
            }
            // Sample every shoe and reject sloping cross-sections through the moon pool.
            // Only read predicted heights here, never request chunks from worldgen.
            int span=trench?8:10;
            for(int dx:new int[]{-span,0,span})for(int dz:new int[]{-4,4})
                if(Math.abs(bed.height(x+dx,z+dz)-bottom)>3)return Optional.empty();
            for(int dx:new int[]{-span,-4,0,4,span})for(int dz:new int[]{-7,0,7})
                if(bed.height(x+dx,z+dz)>deck-3)return Optional.empty();
            int well=trench?-6:9;
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
                if(bed.height(x+well+dx,z+dz)>deck-4)return Optional.empty();
            var id=Bellwake.id(trench?"trench_station":"bathyal_station");
            int rx=trench?10:13,rz=trench?10:8;
            var template=ctx.structureTemplateManager().get(id);
            if(template.isEmpty() || !new Vec3i(2*rx+1,23,2*rz+1).equals(template.get().getSize()))
                return Optional.empty();
            // Keep the vault's multi-block door facing west. Its sections cannot rotate separately.
            var origin=center.atY(deck).offset(-rx,-11,-rz);
            var platform=Bellwake.id("bathyal_platform");
            if(!trench){
                var raft=ctx.structureTemplateManager().get(platform);
                if(raft.isEmpty() || !raft.get().getSize().equals(new Vec3i(15,10,16)))return Optional.empty();
                for(int dx:new int[]{-6,6})for(int dz:new int[]{-6,6})
                    if(!ctx.chunkGenerator().getBaseColumn(x+dx,z+dz,ctx.heightAccessor(),ctx.randomState())
                        .getBlock(sea-1).getFluidState().is(FluidTags.WATER))return Optional.empty();
            }
            return Optional.of(new GenerationStub(center,builder->{
                builder.addPiece(new MetalWreck.Hull(ctx.structureTemplateManager(),id,origin,Rotation.NONE));
                if(!trench)builder.addPiece(new MetalWreck.Hull(ctx.structureTemplateManager(),platform,
                    center.offset(-7,0,-8),Rotation.NONE));
            }));
        }catch(ReflectiveOperationException e){Seabed.unsupported(e);return Optional.empty();}
    }
}
