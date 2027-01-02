package bellwake;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/** Survey the actual sea bed. The acoustic contact and the case share the start chunk's axis. */
final class AbyssalSite extends Structure {
    static final MapCodec<AbyssalSite> LAB=simpleCodec(s->new AbyssalSite(s,false));
    static final MapCodec<AbyssalSite> CARGO=simpleCodec(s->new AbyssalSite(s,true));
    static final int CASE_Y=4;
    private final boolean cargo;
    private AbyssalSite(StructureSettings settings,boolean freight){super(settings);cargo=freight;}
    @Override public StructureType<?> type(){return cargo?MetalWreck.SALVAGE.get():MetalWreck.LAB.get();}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        int sea=c.chunkGenerator().getSeaLevel();
        var center=c.chunkPos().getMiddleBlockPosition(sea-1);
        int x=center.getX(),z=center.getZ();
        if(!c.validBiome().test(c.biomeSource().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(sea-1),
                QuartPos.fromBlock(z),c.randomState().sampler())))return Optional.empty();
        final int rx=cargo?4:13,rz=cargo?4:8;
        var size=new Vec3i(2*rx+1,cargo?7:23,2*rz+1);
        var sets=c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for(String name:new String[]{"metal_wrecks","cliff_outposts","shelf_outposts","bathyal_stations",
                                     "trench_stations","abandoned_stations"}){
            if(!cargo && name.equals("abandoned_stations"))continue;
            int margin=name.equals("metal_wrecks")?5:2;
            var set=sets.get(Bellwake.id(name));
            if(set!=null && set.placement() instanceof RandomSpreadStructurePlacement grid
                    && MetalWreck.nearGrid(c,grid,margin,margin))return Optional.empty();
        }
        if(MetalWreck.nearSeaStructure(c,size))return Optional.empty();
        try{
            var bed=Seabed.sampler(c);
            int bottom=Seabed.height(c,bed,x,z);
            int base=bottom-(cargo?2:4);
            if(base<c.heightAccessor().getMinBuildHeight() || base+size.getY()+2>sea
                  || sea-bottom>Pressure.limit(Diving.Suit.BREAKER,c.heightAccessor().getMinBuildHeight())+5)
                return Optional.empty();
            if(!c.chunkGenerator().getBaseColumn(x,z,c.heightAccessor(),c.randomState())
                    .getBlock(sea-1).getFluidState().is(FluidTags.WATER))return Optional.empty();
            // All six lab shoes or all four sled feet must rest on solid ground.
            int span=cargo?3:10;
            for(int dx:new int[]{-span,0,span})for(int dz:new int[]{-spanZ(),spanZ()}){
                int relief=Seabed.height(c,bed,x+dx,z+dz)-bottom;
                if(relief<-(cargo?2:4) || relief>(cargo?1:3))return Optional.empty();
            }
            if(!cargo){
                for(int dx:new int[]{-11,-5,0,5,11})for(int dz:new int[]{-6,0,6})
                    if(Seabed.height(c,bed,x+dx,z+dz)>bottom+3)return Optional.empty();
                for(int well:new int[]{-9,9})for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
                    if(Seabed.height(c,bed,x+well+dx,z+dz)>bottom+3)return Optional.empty();
            }
            var id=Bellwake.id(cargo?"sunken_cargo":c.random().nextBoolean()?"abandoned_station":"abandoned_annex");
            var template=c.structureTemplateManager().get(id);
            if(template.isEmpty() || !template.get().getSize().equals(size))return Optional.empty();
            var origin=center.atY(base).offset(-rx,0,-rz);
            return Optional.of(new GenerationStub(center,b->b.addPiece(
                new MetalWreck.Hull(c.structureTemplateManager(),id,origin,Rotation.NONE))));
        }catch(ReflectiveOperationException e){Seabed.unsupported(e);return Optional.empty();}
    }
    private int spanZ(){return cargo?3:4;}
}
