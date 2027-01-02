package bellwake;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.saveddata.SavedData;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

/** Permanent commissioning records live in the station's dimension, independently of chunk loading. */
final class StationRegister extends SavedData {
    static final BooleanProperty RESTORED=BooleanProperty.create("restored");
    static final int AIR=600;
    private static final int PER_SECOND=32;
    private static final class Entry {
        final UUID owner;
        final String name;
        float work;
        Entry(UUID owner,String name){this.owner=owner;this.name=name;}
        int air(){return (int)(work/PER_SECOND);}
        int signal(){return 1+14*air()/AIR;}
    }
    private final Map<BlockPos,Entry> sites=new HashMap<>();
    private static final Factory<StationRegister> FACTORY=new Factory<>(StationRegister::new,(n,lookup)->{
        var result=new StationRegister();
        for(var t:n.getList("Stations",Tag.TAG_COMPOUND)){
            var data=(CompoundTag)t;
            if(!data.hasUUID("Owner") || !data.contains("Deck",Tag.TAG_LONG))continue;
            var e=new Entry(data.getUUID("Owner"),data.getString("Keeper"));
            float work=data.getFloat("AirWork");
            if(Float.isFinite(work))e.work=Math.clamp(work,0,AIR*PER_SECOND);
            result.sites.put(BlockPos.of(data.getLong("Deck")),e);
        }
        return result;
    });
    static StationRegister get(ServerLevel l){return l.getDataStorage().computeIfAbsent(FACTORY,"bellwake_stations");}
    @Override public CompoundTag save(CompoundTag n,HolderLookup.Provider lookup){
        var list=new ListTag();
        sites.forEach((p,e)->{
            var t=new CompoundTag();
            t.putLong("Deck",p.asLong());t.putUUID("Owner",e.owner);t.putString("Keeper",e.name);
            t.putFloat("AirWork",e.work);list.add(t);
        });
        n.put("Stations",list);
        return n;
    }
    private static BlockPos deck(BlockPos archive){return archive.offset(-4,-2,-3);}
    boolean restored(BlockPos deck){return sites.containsKey(deck);}
    Set<BlockPos> stations(){return Collections.unmodifiableSet(sites.keySet());}
    static int comparator(ServerLevel l,BlockPos pos){
        var e=get(l).sites.get(deck(pos));
        return e==null?0:e.signal();
    }
    static final class Charter extends Item {
        Charter(){super(new Properties().stacksTo(16));}
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> text,TooltipFlag flag){
            text.add(Component.translatable("bellwake.charter.tip"));
        }
    }
    static boolean tank(ItemStack stack){
        return stack.getCount()==1 && (stack.is(AllItems.COPPER_BACKTANK.get()) || stack.is(AllItems.NETHERITE_BACKTANK.get()));
    }
    private static void tell(Player p,String key,Object... args){
        p.displayClientMessage(Component.translatable("bellwake.charter."+key,args),true);
    }
    // Both laboratory layouts share the same partition. Never infer a claim from a player's
    // general-purpose pump, a temporary patch or an emergency shutter holding a broken pane.
    private static BilgePump.Drive inspect(ServerLevel l,BlockPos pos,boolean transaction){
        var q=pos.below().north();
        if(!l.hasChunksAt(q.north(2),q.east(2)) || !(l.getBlockEntity(q) instanceof BilgePump.Drive wet)
            || !wet.laboratory() || !wet.serviceable() || !(l.getBlockEntity(q.east(2)) instanceof BilgePump.Drive dry)
            || !dry.surveyRoom() || !dry.serviceable()
            || !(l.getBlockEntity(q.east().north(2)) instanceof Bulkhead.Drive gate)
            || gate.kind()!=Bulkhead.Kind.GATE || !gate.intact())return null;
        if(transaction && (!wet.confirmDry(l) || !dry.confirmDry(l)))return null;
        return wet;
    }
    static void operate(ServerLevel l,BlockPos pos,BlockState s,Player user,ItemStack held){
        var book=get(l);
        var site=deck(pos);
        var e=book.sites.get(site);
        if(e==null){
            if(!held.is(Bellwake.CHARTER.get())){tell(user,"needed");return;}
            if(!s.getValue(OPEN)){tell(user,"locked");return;}
            var pump=inspect(l,pos,true);
            if(pump==null){tell(user,"seal");return;}
            if(pump.getSpeed()==0){tell(user,"power");return;}
            if(!l.setBlockAndUpdate(pos,s.setValue(RESTORED,true)))return;
            e=new Entry(user.getUUID(),user.getGameProfile().getName());
            book.sites.put(site,e);
            book.setDirty();
            held.consume(1,user);
            AcousticSurvey.reclassify(l);
            l.updateNeighbourForOutputSignal(pos,s.getBlock());
            l.playSound(null,pos,DiveAudio.DOCK.get(),SoundSource.BLOCKS,.8f,1.1f);
            tell(user,"done",e.name);
            return;
        }
        if(!tank(held)){
            tell(user,"keeper",e.name,e.air(),AIR);
            return;
        }
        if(inspect(l,pos,true)==null){tell(user,"seal");return;}
        int stored=Math.max(0,BacktankUtil.getAir(held));
        int space=BacktankUtil.maxAir(held)-stored;
        if(space<=0){tell(user,"full");return;}
        int added=Math.min(space,e.air());
        if(added==0){tell(user,"pump");return;}
        held.set(AllDataComponents.BACKTANK_AIR,stored+added);
        user.getInventory().setChanged();
        e.work-=added*PER_SECOND;
        book.setDirty();
        l.updateNeighbourForOutputSignal(pos,s.getBlock());
        l.playSound(null,pos,DiveAudio.PURGE.get(),SoundSource.BLOCKS,.7f,1.05f);
        tell(user,"transfer",added,e.air());
    }
    static void compress(ServerLevel l,BilgePump.Drive pump){
        var pos=pump.getBlockPos().south().above();
        if(!l.hasChunkAt(pos))return;
        var state=l.getBlockState(pos);
        if(!state.is(Bellwake.ARCHIVE.get()) || !state.getValue(RESTORED))return;
        var book=get(l);
        var e=book.sites.get(deck(pos));
        if(e==null || e.work>=AIR*PER_SECOND || inspect(l,pos,false)!=pump)return;
        int last=e.signal();
        e.work=Math.min(AIR*PER_SECOND,e.work+Math.abs(pump.getSpeed()));
        book.setDirty();
        if(e.signal()!=last)l.updateNeighbourForOutputSignal(pos,state.getBlock());
    }
}
