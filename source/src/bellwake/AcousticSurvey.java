package bellwake;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Sample the same grids and seeded pieces as world generation. Never call /locate
 * from a block tick or load a chunk at a distant contact. Jobs share a level budget. */
final class AcousticSurvey {
    enum Band {
        STATIONS(3072,"cliff_outposts","shelf_outposts","bathyal_stations","trench_stations"),
        WRECKS(3072,"metal_wrecks"), DISTRESS(6144,"abandoned_stations"),
        FREIGHT(2048,"sunken_cargos"), LIFE(112);
        final int radius;
        final String[] sets;
        Band(int radius,String... sets){this.radius=radius;this.sets=sets;}
        String key(){return name().toLowerCase(Locale.ROOT);}
        static Band at(int index){return values()[Math.floorMod(index,values().length)];}
    }
    record Contact(BlockPos pos,String kind){}
    record Key(BlockPos origin,Band band){}
    private static final Map<ServerLevel,Queue> WORK=new WeakHashMap<>();
    private record Trial(Structure type,Structure.GenerationContext context,String id){}
    private record Hit(ChunkPos chunk,Structure type,StructurePiece piece,String id){
        // Vanilla checkStructurePresence can wait for disk and repeat the
        // generation test on the server thread. Ask its native chunk scanner
        // for the starts alone. An old explored region with no Bellwake
        // structure must never advertise a newly predicted site.
        CompletableFuture<Hit> verify(ChunkScanAccess scanner){
            var fields=new CollectFields(new FieldSelector(StringTag.TYPE,"Status"),
                    new FieldSelector("structures",CompoundTag.TYPE,"starts"));
            return scanner.scanChunk(chunk,fields).thenApply(ignored->{
                if(!(fields.getResult() instanceof CompoundTag tag) || tag.getString("Status").endsWith("empty"))return this;
                if(!tag.contains("structures") && !tag.contains("Status"))return this;
                var starts=tag.getCompound("structures").getCompound("starts");
                return id.equals(starts.getCompound(id).getString("id"))?this:null;
            });
        }
    }
    // Terrain prediction can sample many noise columns on a steep shelf.
    // Give the worldgen worker isolated contexts, including height bounds in
    // place of a live world. Only the level thread inspects starts, cache,
    // removed cases and block states. One small outstanding batch per level.
    private record Probe(ChunkPos chunk,List<Trial> trials){
        Hit predict(){
            for(var trial:trials){
                var stub=trial.type.findValidGenerationPoint(trial.context);
                if(stub.isEmpty())continue;
                var pieces=stub.get().getPiecesBuilder().build().pieces();
                if(!pieces.isEmpty())return new Hit(chunk,trial.type,pieces.getFirst(),trial.id);
            }
            return null;
        }
    }
    private static final class Queue {
        final LinkedHashMap<Key,Survey> jobs=new LinkedHashMap<>();
        CompletableFuture<List<Hit>> pending;
        Survey owner;
        void submit(Survey job,List<Probe> batch,ChunkScanAccess scanner){
            owner=job;
            pending=CompletableFuture.supplyAsync(()->batch.stream().map(Probe::predict)
                .filter(Objects::nonNull).toList(),Util.backgroundExecutor()).thenCompose(results->{
                    var checks=results.stream().map(result->result.verify(scanner)).toList();
                    return CompletableFuture.allOf(checks.toArray(CompletableFuture[]::new))
                        .thenApply(done->checks.stream().map(CompletableFuture::join).filter(Objects::nonNull).toList());
                });
        }
        boolean collect(ServerLevel l){
            if(pending==null)return true;
            if(!pending.isDone())return false;
            try{
                for(var result:pending.join()){
                    var c=result.chunk;
                    var loaded=l.getChunkSource().getChunkNow(c.x,c.z);
                    if(loaded!=null){
                        var start=loaded.getStartForStructure(result.type);
                        if(start!=null && start.isValid())owner.consider(l,result.type,c,start.getPieces().getFirst());
                    }else owner.consider(l,result.type,c,result.piece);
                }
            }catch(java.util.concurrent.CompletionException error){
                com.mojang.logging.LogUtils.getLogger().warn("Bellwake could not sample a Hydrophone sweep",error.getCause());
                owner.finish(l);
            }
            pending=null;owner=null;
            return true;
        }
    }

    /** One grid cursor per structure set. Use actual starts at loaded candidates. */
    private static final class Grid {
        final String name;
        final int spacing,limit;
        int x,z,dx=1,dz,leg=1,left=1;
        Grid(String id,int spacing,int range){
            name=id;this.spacing=spacing;limit=1+(int)Math.ceil(range/(16d*spacing));
        }
        boolean over(){return Math.max(Math.abs(x),Math.abs(z))>limit;}
        void advance(){
            x+=dx;z+=dz;
            if(--left==0){
                int last=dx;dx=-dz;dz=last;
                if(dz==0)leg++;
                left=leg;
            }
        }
    }
    static final class Survey {
        final Key key;
        final ArrayDeque<Grid> cursors=new ArrayDeque<>();
        long requested,completed;
        Contact match;
        boolean done;
        int best;
        Survey(ServerLevel l,Key k){
            key=k;requested=l.getGameTime();
            best=k.band.radius*k.band.radius;
            if(k.band==Band.STATIONS)for(var site:StationRegister.get(l).stations()){
                double d=Math.hypot((double)site.getX()-k.origin.getX(),(double)site.getZ()-k.origin.getZ());
                if(d>24 && d*d<=best){
                    best=(int)Math.round(d*d);
                    match=new Contact(site.above(6),"restored_station");
                }
            }
            if(l.getServer().getWorldData().worldGenOptions().generateStructures()){
                var sets=l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
                for(String name:k.band.sets){
                    var set=sets.get(Bellwake.id(name));
                    if(set==null || !(set.placement() instanceof RandomSpreadStructurePlacement grid))continue;
                    var state=l.getChunkSource().getGeneratorState();
                    if(set.structures().stream().anyMatch(e->state.getPlacementsForStructure(e.structure()).contains(grid)))
                        cursors.add(new Grid(name,grid.spacing(),k.band.radius));
                }
            }
            if(cursors.isEmpty())finish(l);
        }
        private void finish(ServerLevel l){done=true;completed=l.getGameTime();}
        private void consider(ServerLevel level,Structure s,ChunkPos c,StructurePiece piece){
            var id=level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(s);
            if(id==null)return;
            var at=s instanceof DeepStation?DeepStation.collar(c,piece):piece.getBoundingBox().getCenter();
            if(key.band==Band.DISTRESS && StationRegister.get(level).restored(at))return;
            if(s.type()==MetalWreck.SALVAGE.get())at=c.getMiddleBlockPosition(piece.getBoundingBox().minY()+AbyssalSite.CASE_Y);
            var dx=key.origin.getX()-at.getX();var dz=key.origin.getZ()-at.getZ();
            int d=dx*dx+dz*dz;
            if(d<=best && (key.band!=Band.STATIONS || d>24*24)){
                // A previously lifted case stops returning a signal.
                if(s.type()==MetalWreck.SALVAGE.get() && Salvage.gone(level,at))return;
                match=new Contact(at.immutable(),id.getPath());best=d;
            }
        }
        void step(ServerLevel l,List<Probe> batch){
            var grid=cursors.remove();
            int ring=Math.max(Math.abs(grid.x),Math.abs(grid.z));
            double lower=Math.max(0,(ring-1)*grid.spacing*16-80);
            if(grid.over() || lower*lower>best)return;
            var set=l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(Bellwake.id(grid.name));
            if(set==null || !(set.placement() instanceof RandomSpreadStructurePlacement placement))return;
            ChunkPos c=placement.getPotentialStructureChunk(l.getSeed(),(key.origin.getX()>>4)+grid.x*grid.spacing,
                (key.origin.getZ()>>4)+grid.z*grid.spacing);
            grid.advance();cursors.addLast(grid);
            var src=l.getChunkSource();
            // Wrecks are centred (allow for rounding on rotated even widths).
            // Only the cliff structures can move away from the start column.
            int margin=grid.name.equals("metal_wrecks")?2:grid.name.endsWith("outposts")?32:0;
            double dx=c.getMiddleBlockX()-key.origin.getX(),dz=c.getMiddleBlockZ()-key.origin.getZ();
            double range=Math.sqrt(best)+margin;
            if(dx*dx+dz*dz>range*range)return;
            if(!l.getWorldBorder().isWithinBounds(c) || !placement.isStructureChunk(src.getGeneratorState(),c.x,c.z))return;
            var loaded=src.getChunkNow(c.x,c.z);
            if(loaded!=null){
                for(var e:set.structures()){
                    var start=loaded.getStartForStructure(e.structure().value());
                    if(start!=null && start.isValid()){
                        consider(l,start.getStructure(),c,start.getPieces().getFirst());break;
                    }
                }
                return;
            }
            // Weighted selection without replacement, as for the five different wrecks.
            var candidates=new ArrayList<>(set.structures());
            var random=new WorldgenRandom(new LegacyRandomSource(0));
            random.setLargeFeatureSeed(l.getSeed(),c.x,c.z);
            var gen=src.getGenerator();
            var trials=new ArrayList<Trial>();
            var bounds=LevelHeightAccessor.create(l.getMinBuildHeight(),l.getHeight());
            while(!candidates.isEmpty()){
                int index=0;
                if(candidates.size()>1){
                    int roll=random.nextInt(candidates.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum());
                    while((roll-=candidates.get(index).weight())>=0)index++;
                }
                var entry=candidates.remove(index);
                var s=entry.structure().value();
                if(!(s instanceof MetalWreck || s instanceof DeepStation || s instanceof ShelfOutpost
                    || s instanceof CliffOutpost || s instanceof AbyssalSite))continue;
                var ctx=new Structure.GenerationContext(l.registryAccess(),gen,gen.getBiomeSource(),src.randomState(),
                    l.getStructureManager(),l.getSeed(),c,bounds,s.biomes()::contains);
                trials.add(new Trial(s,ctx,entry.structure().getRegisteredName()));
            }
            if(!trials.isEmpty())batch.add(new Probe(c,trials));
        }
    }
    static void reclassify(ServerLevel l){
        var queue=WORK.get(l);
        if(queue!=null)queue.jobs.keySet().removeIf(k->k.band==Band.STATIONS || k.band==Band.DISTRESS);
    }
    static Survey listen(ServerLevel level,BlockPos origin,Band band){
        var cache=WORK.computeIfAbsent(level,k->new Queue()).jobs;
        var key=new Key(origin.immutable(),band);
        var job=cache.get(key);
        long now=level.getGameTime();
        if(job!=null && job.match!=null && band==Band.FREIGHT && Salvage.gone(level,job.match.pos))job=null;
        if(job==null || job.done && now-job.completed>3600){
            if(cache.size()>=128 && !cache.containsKey(key))cache.pollFirstEntry();
            job=new Survey(level,key);cache.put(key,job);
        }
        job.requested=now;
        return job;
    }
    static void tick(LevelTickEvent.Post e){if(e.getLevel() instanceof ServerLevel l)advance(l);}
    static void advance(ServerLevel l){
        var queue=WORK.get(l);
        if(queue==null || !queue.collect(l))return;
        long now=l.getGameTime(),until=System.nanoTime()+1_500_000;
        int visits=0;
        for(var job:queue.jobs.values()){
            if(job.done || now-job.requested>40)continue;
            if(job.cursors.isEmpty()){job.finish(l);continue;}
            var batch=new ArrayList<Probe>();
            do{
                job.step(l,batch);
                visits++;
            }while(!job.cursors.isEmpty() && batch.size()<8 && visits<56 && System.nanoTime()<until);
            if(!batch.isEmpty())queue.submit(job,batch,l.getChunkSource().chunkMap.chunkScanner());
            else if(job.cursors.isEmpty())job.finish(l);
            if(queue.pending!=null || visits>=56 || System.nanoTime()>=until){
                queue.jobs.putLast(job.key,job);
                return;
            }
        }
    }
}
