package bellwake;

import java.util.List;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** The claw captures a sealed load. Its owner is always the hoist, never a second inventory on the cabin. */
final class Salvage {
    // Seeded surveys cannot see changed blocks in an unloaded chunk. Remember
    // removed natural lifting eyes only. Player-built cases create no entries.
    private static final class Recovered extends SavedData {
        private final LongOpenHashSet positions=new LongOpenHashSet();
        private static final Factory<Recovered> FACTORY=new Factory<>(Recovered::new,(tag,lookup)->{
            var log=new Recovered();
            for(long pos:tag.getLongArray("Loads"))log.positions.add(pos);
            return log;
        });
        static Recovered get(ServerLevel l){
            return l.getDataStorage().computeIfAbsent(FACTORY,"bellwake_recovered");
        }
        @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){
            tag.putLongArray("Loads",positions.toLongArray());
            return tag;
        }
    }
    static boolean gone(ServerLevel l,BlockPos pos){
        return l.hasChunkAt(pos)?!l.getBlockState(pos).is(Bellwake.FREIGHT.get()):
            Recovered.get(l).positions.contains(pos.asLong());
    }
    static void tell(Player p,String key,Object... args){
        p.displayClientMessage(Component.translatable("bellwake.haul."+key,args),true);
    }
    static List<ItemStack> contents(ServerLevel l,BlockPos p,String id){
        var table=l.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
            Bellwake.id("chests/"+id)));
        return table.getRandomItems(new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN,p.getCenter())
            .create(LootContextParamSets.CHEST));
    }
    static void hook(ServerPlayer p,DivingBell bell,BellEquipment gear,BlockPos target){
        var l=p.serverLevel();
        if(gear.freight){tell(p,"occupied");return;}
        if(bell.getFirstPassenger()!=p || bell.equipment()!=gear || !gear.has(BellEquipment.CLAW)
            || !gear.has(BellEquipment.LOCKER) || !gear.powered() || bell.cable()<1 || !p.mayBuild()
            || !l.mayInteract(p,target) || !l.getBlockState(target).is(Bellwake.FREIGHT.get())
            || !l.getFluidState(target.above()).is(FluidTags.WATER)
            || target.getX()!=bell.getBlockX() || target.getZ()!=bell.getBlockZ()
            || bell.getY()<target.getY()+1 || bell.getY()-target.getY()>BellRig.REACH+1.01){
            tell(p,"align");return;
        }
        // Respect cancelled block breaks. The case has no loose loot and cannot be moved by a piston.
        if(!p.gameMode.destroyBlock(target) || l.getBlockState(target).is(Bellwake.FREIGHT.get())){
            tell(p,"refused");return;
        }
        bell.caseSecured();
        gear.freight=true;gear.separation=gear.recovery=0;gear.retryAfter=gear.deliveredUntil=0;gear.update();
        l.playSound(null,target,DiveAudio.HAUL.get(),SoundSource.BLOCKS,.8f,.93f);
        tell(p,"hooked");
    }
    static void baffle(ServerLevel l,BellWinch.Drive d,Player p,ItemStack part){
        var bell=d.cabin(l);
        if(bell==null || !bell.docked()){tell(p,"dock");return;}
        if(part==null){
            if(!d.gear.quiet)return;
            d.gear.quiet=false;
            if(!p.isCreative())p.getInventory().placeItemBackInInventory(Bellwake.BAFFLE.toStack());
        }else{
            if(d.gear.quiet){tell(p,"fitted");return;}
            d.gear.quiet=true;part.consume(1,p);
        }
        d.gear.update();
        l.playSound(null,d.getBlockPos(),DiveAudio.ENGAGE.get(),SoundSource.BLOCKS,.5f,1.3f);
        tell(p,d.gear.quiet?"fitted":"removed");
    }
    static final class Baffle extends Item {
        Baffle(){super(new Properties().stacksTo(1));}
        @Override public InteractionResult useOn(UseOnContext ctx){
            var l=ctx.getLevel();var p=ctx.getPlayer();var pos=ctx.getClickedPos();
            if(!(l.getBlockEntity(pos) instanceof BellWinch.Drive d))return InteractionResult.PASS;
            if(p==null || p.isSpectator() || !p.mayBuild() || !l.mayInteract(p,pos))return InteractionResult.FAIL;
            if(l instanceof ServerLevel s)baffle(s,d,p,ctx.getItemInHand());
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> text,TooltipFlag flag){
            text.add(Component.translatable("bellwake.haul.coil"));
        }
    }
    static final class Lens extends Item {
        Lens(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> text,TooltipFlag flag){
            text.add(Component.translatable("bellwake.haul.lens"));
        }
    }
    static final class Case extends Block implements SimpleWaterloggedBlock {
        Case(){
            super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(6,25).pushReaction(PushReaction.BLOCK).noLootTable());
            registerDefaultState(defaultBlockState().setValue(WATERLOGGED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(WATERLOGGED);}
        @Override protected void onRemove(BlockState state,Level l,BlockPos p,BlockState next,boolean moved){
            super.onRemove(state,l,p,next,moved);
            if(next.is(this) || !(l instanceof ServerLevel server) || (p.getX()&15)!=8 || (p.getZ()&15)!=8)return;
            var chunk=server.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
            if(chunk==null)return;
            var site=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(Bellwake.id("sunken_cargo"));
            if(site==null)return;
            var start=chunk.getStartForStructure(site);
            if(start==null || !start.isValid() || start.getBoundingBox().minY()+AbyssalSite.CASE_Y!=p.getY())return;
            var log=Recovered.get(server);
            if(log.positions.add(p.asLong()))log.setDirty();
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){
            return defaultBlockState().setValue(WATERLOGGED,c.getLevel().getFluidState(c.getClickedPos()).is(FluidTags.WATER));
        }
        @Override public FluidState getFluidState(BlockState s){
            return s.getValue(WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(s);
        }
        @Override public BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos q){
            if(s.getValue(WATERLOGGED))l.scheduleTick(p,Fluids.WATER,Fluids.WATER.getTickDelay(l));
            return super.updateShape(s,d,n,l,p,q);
        }
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,List<Component> text,TooltipFlag flag){
            text.add(Component.translatable("bellwake.haul.case"));
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(!l.isClientSide)tell(p,"case");
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }

    /** Only the original commissioned pump in the laboratory knows these hull cells. */
    static final class Archive extends Block {
        Archive(){
            super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(8,40).pushReaction(PushReaction.BLOCK).noLootTable()
                .lightLevel(s->s.getValue(StationRegister.RESTORED)?11:0));
            registerDefaultState(defaultBlockState().setValue(OPEN,false).setValue(StationRegister.RESTORED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(OPEN,StationRegister.RESTORED);}
        @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
        @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){
            if(s.getValue(StationRegister.RESTORED) && l instanceof ServerLevel server)return StationRegister.comparator(server,p);
            return s.getValue(OPEN)?15:0;
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack held,BlockState s,Level l,BlockPos pos,Player p,
                InteractionHand hand,BlockHitResult hit){
            if(!held.is(Bellwake.CHARTER.get()) && !StationRegister.tank(held))return super.useItemOn(held,s,l,pos,p,hand,hit);
            if(p.isSpectator() || !p.mayBuild() || !l.mayInteract(p,pos))return ItemInteractionResult.FAIL;
            if(l instanceof ServerLevel server)StationRegister.operate(server,pos,s,p,held);
            return ItemInteractionResult.SUCCESS;
        }
        @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player p,BlockHitResult hit){
            if(l instanceof ServerLevel server && p.mayBuild() && !p.isSpectator() && l.mayInteract(p,pos)){
                if(state.getValue(OPEN)){
                    StationRegister.operate(server,pos,state,p,ItemStack.EMPTY);
                    return InteractionResult.CONSUME;
                }
                var q=pos.north().below();
                if(!l.hasChunkAt(q) || !(l.getBlockEntity(q) instanceof BilgePump.Drive pump) || !pump.laboratory()
                     || !pump.confirmDry(server))tell(p,"reseal");
                else{
                    var items=contents(server,pos,"research_archive");
                    if(!items.isEmpty() && l.setBlockAndUpdate(pos,state.setValue(OPEN,true))){
                        for(var stack:items)p.getInventory().placeItemBackInInventory(stack);
                        l.playSound(null,pos,DiveAudio.HAUL.get(),SoundSource.BLOCKS,.73f,1.08f);
                        tell(p,"archive");
                    }
                }
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
    }
}
