package bellwake;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;

/** Socket the aft frame into a submerged shelf, with the moon pool over deeper water. */
final class ShelfOutpost extends Structure {
    static final MapCodec<ShelfOutpost> CODEC=simpleCodec(ShelfOutpost::new);
    private static final Vec3i SIZE=new Vec3i(19,18,13);
    // Depth below the local sea surface, not absolute Y. Preserve ordinary ocean shelves.
    private static final int TARGET=500,TOLERANCE=25;
    ShelfOutpost(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return MetalWreck.SHELF.get();}

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){
        int sea=ctx.chunkGenerator().getSeaLevel();
        var rock=ctx.chunkPos().getMiddleBlockPosition(sea-1);
        if(!ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(rock.getX()),
            QuartPos.fromBlock(rock.getY()),QuartPos.fromBlock(rock.getZ()),ctx.randomState().sampler())))return Optional.empty();
        try{
            var site=new StationSite(ctx);
            int top=site.height(rock);
            if(top>sea-6)return Optional.empty();
            // Most of a Hadal basin is a kilometre deep. Reject the plains before
            // sampling a column or tracing the contour in four directions.
            if(site.hadal() && Math.abs(sea-top-TARGET)>220)return Optional.empty();
            var column=ctx.chunkGenerator().getBaseColumn(rock.getX(),rock.getZ(),ctx.heightAccessor(),ctx.randomState());
            if(!column.getBlock(sea-1).getFluidState().is(FluidTags.WATER))return Optional.empty();
            Rotation first=Rotation.getRandom(ctx.random());
            for(var turn:Rotation.values()){
                var heading=first.getRotated(turn);
                // Slide the aft shoes onto the lip without moving the start outside its chunk.
                for(int shift:new int[]{0,-2,2,-4,4,-6,6}){
                    var root=rock.relative(heading.rotate(Direction.EAST),shift);
                    int floor;
                    if(site.hadal()){
                        floor=cliffDeck(site,root,heading,sea);
                        if(floor==Integer.MIN_VALUE)continue;
                    }else{
                        if(!site.atEdge(root,heading,1))continue;
                        floor=Math.min(sea-14,site.height(root)-2);
                        for(int z:new int[]{-4,4})
                            floor=Math.min(floor,site.height(root,heading,1,z)-1);
                        if(floor<site.height(root)-10)continue;
                    }
                    if(floor<ctx.heightAccessor().getMinBuildHeight()+9)continue;
                    if(!fits(site,root,heading,floor))continue;
                    if(site.hadal() && !openSea(ctx,root,heading,sea))continue;
                    var id=Bellwake.id("shelf_outpost");
                    var model=ctx.structureTemplateManager().get(id);
                    if(model.isEmpty() || !SIZE.equals(model.get().getSize()))return Optional.empty();
                    var origin=root.atY(floor-6).offset(new BlockPos(0,0,-6).rotate(heading));
                    // Like Bathyal, validate the ocean at the surface. The biome at
                    // deck depth may be a cave biome even in a carved water column.
                    return Optional.of(new GenerationStub(site.hadal()?rock:root.atY(floor),pieces->
                        pieces.addPiece(new MetalWreck.Hull(ctx.structureTemplateManager(),id,origin,heading))));
                }
            }
        }catch(ReflectiveOperationException ex){Seabed.unsupported(ex);}
        return Optional.empty();
    }
    // A continental slope is often much steeper than the shallow shelf. Fit
    // the deck between the three rear anchors and all three forward soundings.
    // The shoes must still be in rock and the viewing room must still hang free.
    private static int cliffDeck(StationSite site,BlockPos root,Rotation r,int sea)
        throws ReflectiveOperationException {
        int target=sea-TARGET,low=target-TOLERANCE,high=target+TOLERANCE;
        for(int z:new int[]{0,-4,4}){
            int back=site.height(root,r,1,z);
            high=Math.min(high,back-1);
            if(high<low)return Integer.MIN_VALUE;
            int front=site.height(root,r,7,z);
            low=Math.max(low,front+2);
            if(high<low || back-front<(z==0?5:4))return Integer.MIN_VALUE;
        }
        // Both workshop windows need water immediately outside the pane.
        // Keep the rear foundations in the cliff rather than excavating the view.
        for(int z:new int[]{-6,6})for(int x=6;x<=8;x++){
            low=Math.max(low,site.height(root,r,x,z));
            if(high<low)return Integer.MIN_VALUE;
        }
        return Math.clamp(target,low,high);
    }
    private static boolean openSea(GenerationContext ctx,BlockPos root,Rotation r,int sea){
        // Icebergs arrive after the noise column. Leave room for a player to
        // swing a boom into the drop over the collar without cutting through ice.
        var collar=root.relative(r.rotate(Direction.EAST),8);
        for(int dx:new int[]{-8,0,8})for(int dz:new int[]{-8,0,8}){
            int x=collar.getX()+dx,z=collar.getZ()+dz;
            var biome=ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(sea-1),
                QuartPos.fromBlock(z),ctx.randomState().sampler());
            if(!ctx.validBiome().test(biome) || biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN))
                return false;
        }
        return true;
    }
    private static boolean fits(StationSite site,BlockPos rock,Rotation r,int floor)
        throws ReflectiveOperationException {
        if(site.height(rock,r,18,0)>floor-6)return false;
        for(int z:new int[]{-4,0,4}){
            if(site.height(rock,r,7,z)>floor-2 || site.height(rock,r,10,z)>floor-2 ||
               site.height(rock,r,16,z)>floor-4)return false;
        }
        for(int x=7;x<=9;x++)for(int z=-1;z<=1;z++)
            if(site.height(rock,r,x,z)>floor+5)return false;
        for(int x=13;x<=15;x++)for(int z=-1;z<=1;z++)
            if(site.height(rock,r,x,z)>floor-3)return false;
        return true;
    }
}
