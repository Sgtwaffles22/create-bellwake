package bellwake;

import com.mojang.serialization.MapCodec;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Survey in the background while the player descends. Never run a large /locate in a loot roll. */
public final class TrenchChart extends Item {
    TrenchChart(){super(new Properties().stacksTo(1));}
    static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS=DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE,"bellwake");
    static final Supplier<LootItemFunctionType<Plot>> PLOT=FUNCTIONS.register("plot_trench",
        ()->new LootItemFunctionType<>(MapCodec.unit(Plot.INSTANCE)));
    enum Plot implements LootItemFunction {
        INSTANCE;
        public LootItemFunctionType<?> getType(){return PLOT.get();}
        public ItemStack apply(ItemStack stack,LootContext context){
            var level=context.getLevel();
            var source=context.getParamOrNull(LootContextParams.ORIGIN);
            if(source!=null && level.getServer().isSameThread()){
                var tag=new CompoundTag();
                tag.putString("Sea",level.dimension().location().toString());
                tag.putLong("Origin",new ChunkPos(BlockPos.containing(source)).toLong());
                update(stack,level,tag);
            }
            return stack;
        }
    }

    private static final Map<ServerLevel,LinkedHashMap<Long,Survey>> surveys=new WeakHashMap<>();
    private static Survey request(ServerLevel level,long key){
        var jobs=surveys.computeIfAbsent(level,l->new LinkedHashMap<>(16,.75f,true));
        if(jobs.size()>=128 && !jobs.containsKey(key))jobs.pollFirstEntry();
        return jobs.computeIfAbsent(key,k->new Survey(new ChunkPos(k)));
    }
    static void load(ChunkEvent.Load event){
        if(!(event.getChunk() instanceof LevelChunk chunk) || !(chunk.getLevel() instanceof ServerLevel level))return;
        for(var start:chunk.getAllStarts().values())
            if(start.isValid() && start.getStructure().type()==MetalWreck.BATHYAL.get()){
                long key=chunk.getPos().toLong();
                level.getServer().execute(()->request(level,key));
                break;
            }
    }
    static void tick(LevelTickEvent.Post event){
        if(event.getLevel() instanceof ServerLevel level)advance(level);
    }
    static void advance(ServerLevel level){
        var jobs=surveys.get(level);
        if(jobs==null)return;
        for(var job:jobs.reversed().values())if(!job.done){
            long until=System.nanoTime()+2_000_000;
            for(int i=0;i<96 && !job.done;i++){
                job.step(level);
                if(System.nanoTime()>=until)break;
            }
            break;
        }
    }
    private static final class Survey {
        final ChunkPos origin;
        int x,z,dx=1,dz,leg=1,left=1;
        BlockPos target;
        boolean done;
        Survey(ChunkPos origin){this.origin=origin;}
        void step(ServerLevel level){
            var access=level.registryAccess();
            var src=level.getChunkSource();
            var station=access.registryOrThrow(Registries.STRUCTURE).get(Bellwake.id("trench_station"));
            var set=access.registryOrThrow(Registries.STRUCTURE_SET).get(Bellwake.id("trench_stations"));
            if(!(station instanceof DeepStation trench) || set==null || level.getMinBuildHeight()>-950 ||
                !(set.placement() instanceof RandomSpreadStructurePlacement grid) ||
                !level.getServer().getWorldData().worldGenOptions().generateStructures() ||
                Math.max(Math.abs(x),Math.abs(z))>192){done=true;return;}
            if(x==0 && z==0 && !src.getGeneratorState().getPlacementsForStructure(
                access.registryOrThrow(Registries.STRUCTURE).wrapAsHolder(trench)).contains(grid)){
                done=true;
                return;
            }
            int scale=grid.spacing();
            var c=grid.getPotentialStructureChunk(level.getSeed(),origin.x+x*scale,origin.z+z*scale);
            // Spiral over placement cells, including negative world coordinates.
            x+=dx;z+=dz;
            if(--left==0){
                int prev=dx;dx=-dz;dz=prev;
                if(dz==0)leg++;
                left=leg;
            }
            if(!level.getWorldBorder().isWithinBounds(c) || !grid.isStructureChunk(src.getGeneratorState(),c.x,c.z))return;
            var gen=src.getGenerator();
            var ctx=new Structure.GenerationContext(access,gen,gen.getBiomeSource(),src.randomState(),
                level.getStructureManager(),level.getSeed(),c,level,trench.biomes()::contains);
            var stub=trench.findGenerationPoint(ctx);
            if(stub.isEmpty() || level.structureManager().checkStructurePresence(c,trench,grid,false)==StructureCheckResult.START_NOT_PRESENT)return;
            var piece=stub.get().getPiecesBuilder().build().pieces().getFirst();
            target=DeepStation.collar(c,piece);
            done=true;
        }
    }
    private static void update(ItemStack stack,ServerLevel level,CompoundTag tag){
        var job=request(level,tag.getLong("Origin"));
        if(job.target!=null)tag.putLong("Collar",job.target.asLong());
        else if(job.done)tag.putBoolean("NoFix",true);
        else if(stack.has(DataComponents.CUSTOM_DATA))return;
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
    }
    @Override public void inventoryTick(ItemStack stack,Level l,Entity entity,int slot,boolean selected){
        if(l instanceof ServerLevel level && entity.tickCount%20==0){
            var tag=data(stack);
            if(tag.contains("Origin") && !tag.contains("Collar") && !tag.getBoolean("NoFix") &&
                level.dimension().location().toString().equals(tag.getString("Sea")))update(stack,level,tag);
        }
    }
    static CompoundTag data(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        var tag=data(stack);
        if(tag.contains("Collar")){
            var p=BlockPos.of(tag.getLong("Collar"));
            lines.add(Component.translatable("bellwake.chart.fix",p.getX(),p.getY(),p.getZ()));
            lines.add(Component.translatable("bellwake.chart.use"));
        }else lines.add(Component.translatable(tag.getBoolean("NoFix")?"bellwake.chart.none":
            tag.contains("Origin")?"bellwake.chart.wait":"bellwake.chart.blank"));
    }
}
