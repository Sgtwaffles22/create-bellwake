package bellwake;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;

/** Anchor at the drum, so the water wheel, transmission and cabin start in a single chunk. */
final class CliffOutpost extends Structure {
    static final MapCodec<CliffOutpost> CODEC=simpleCodec(CliffOutpost::new);
    private static final Vec3i SIZE=new Vec3i(25,20,15);
    CliffOutpost(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return MetalWreck.OUTPOST.get();}

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){
        int sea=ctx.chunkGenerator().getSeaLevel();
        BlockPos drum=ctx.chunkPos().getMiddleBlockPosition(sea-1);
        if(!ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(drum.getX()),
            QuartPos.fromBlock(drum.getY()),QuartPos.fromBlock(drum.getZ()),ctx.randomState().sampler())))return Optional.empty();
        var column=ctx.chunkGenerator().getBaseColumn(drum.getX(),drum.getZ(),ctx.heightAccessor(),ctx.randomState());
        if(!column.getBlock(sea-1).getFluidState().is(FluidTags.WATER))return Optional.empty();
        Rotation first=Rotation.getRandom(ctx.random());
        try{
            var site=new StationSite(ctx);
            if(site.height(drum)>sea-4)return Optional.empty();
            for(var turn:Rotation.values()){
                var heading=first.getRotated(turn);
                // Keep the wheel (x=17) and the drum (x=22) in the start chunk.
                for(int shift:new int[]{0,-2,2}){
                    var pivot=drum.relative(heading.rotate(Direction.EAST),shift);
                    var shore=pivot.relative(heading.rotate(Direction.WEST),22);
                    int land=site.height(shore)-1;
                    if(land<sea+3 || land>sea+24 || land+14>=ctx.heightAccessor().getMaxBuildHeight())continue;
                    if(!site.atEdge(shore,heading,6) || !fits(site,shore,land,heading,sea))continue;
                    var id=Bellwake.id("cliff_outpost");
                    var model=ctx.structureTemplateManager().get(id);
                    if(model.isEmpty() || !SIZE.equals(model.get().getSize()))return Optional.empty();
                    var origin=shore.atY(land-6).offset(new BlockPos(0,0,-7).rotate(heading));
                    return Optional.of(new GenerationStub(pivot,pieces->
                        pieces.addPiece(new MetalWreck.Hull(ctx.structureTemplateManager(),id,origin,heading))));
                }
            }
        }catch(ReflectiveOperationException ex){Seabed.unsupported(ex);}
        return Optional.empty();
    }
    private static boolean fits(StationSite site,BlockPos shore,int deck,
                                Rotation heading,int sea) throws ReflectiveOperationException {
        // The rear four footings must bite into rock. The crane is cantilevered over the drop.
        for(int x:new int[]{1,6,12,16,22}){
            for(int z:new int[]{-4,0,4}){
                var p=shore.offset(new BlockPos(x,0,z).rotate(heading));
                int top=site.height(p)-1;
                if(x<=6 && (top>deck+2 || top<deck-5))return false;
                if(x>=12 && top>deck-4 || x==22 && top>sea-3)return false;
            }
        }
        // The right-hand detent places the cable four blocks beyond the bearing.
        for(int x=25;x<=27;x++){
            for(int z=-1;z<=1;z++){
                var p=shore.offset(new BlockPos(x,0,z).rotate(heading));
                if(site.height(p)>sea-4)return false;
            }
        }
        return true;
    }
}
