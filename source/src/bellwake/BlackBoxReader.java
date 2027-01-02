package bellwake;

import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Copies signals, never ItemStacks. The local spring winds once per queued recording. */
public final class BlackBoxReader extends HorizontalKineticBlock implements IBE<BlackBoxReader.Deck> {
    static final List<String> TRACKS=List.of("tug","liner","survey","cable","paddle");
    static final int DURATION=288, WIND=256, STOP=-1;
    static Component text(String id,Object... args){return Component.translatable("bellwake.log."+id,args);}
    static Component caption(int slot,String id){return text(TRACKS.get(slot)+"."+id);}
    static class Record extends Item {
        final int slot;
        Record(int slot){super(new Properties().rarity(Rarity.RARE).stacksTo(1));this.slot=slot;}
        @Override public void appendHoverText(ItemStack stack,TooltipContext c,List<Component> lines,TooltipFlag flag){
            lines.add(caption(slot,"role"));
            lines.add(text("media"));
        }
    }
    BlackBoxReader(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).pushReaction(PushReaction.BLOCK)
            .noOcclusion().lightLevel(s->s.getValue(LIT)?7:0));
        registerDefaultState(defaultBlockState().setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){
        return d==s.getValue(HORIZONTAL_FACING).getOpposite();
    }
    @Override public Class<Deck> getBlockEntityClass(){return Deck.class;}
    @Override public BlockEntityType<Deck> getBlockEntityType(){return BellWinch.READER.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos pos){
        return l.getBlockEntity(pos) instanceof Deck d?d.playing>0?15:Integer.bitCount(d.copies):0;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(text("tip"));
        lines.add(text("keep"));
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack item,BlockState s,Level l,BlockPos p,Player user,InteractionHand h,BlockHitResult hit){
        if(!(item.getItem() instanceof Record reel))return super.useItemOn(item,s,l,p,user,h,hit);
        if(user.isSpectator() || !user.mayBuild() || !l.mayInteract(user,p))return ItemInteractionResult.FAIL;
        if(l instanceof ServerLevel && l.getBlockEntity(p) instanceof Deck deck){
            if(deck.playing>0 || deck.armed)user.displayClientMessage(text("busy"),true);
            else{
                deck.cue(reel.slot);
                user.displayClientMessage(text("queued",caption(reel.slot,"ship")),true);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player user,BlockHitResult hit){
        if(l.isClientSide && !user.isSpectator() && l.getBlockEntity(p) instanceof Deck deck)RecorderScreen.open(deck);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    static void control(ServerPlayer p,BlockPos pos,int slot){
        var l=p.serverLevel();
        if(slot<STOP || slot>=TRACKS.size() || !p.isAlive() || p.isSpectator() || !p.mayBuild()
            || !p.canInteractWithBlock(pos,0) || !l.hasChunkAt(pos) || !l.mayInteract(p,pos)
            || !(l.getBlockEntity(pos) instanceof Deck deck))return;
        if(slot==STOP){
            if(deck.armed || deck.playing>0)deck.stop();
        }else if(deck.has(slot) && deck.playing==0 && !deck.armed)deck.cue(slot);
    }
    @Override protected boolean triggerEvent(BlockState s,Level l,BlockPos p,int id,int param){
        if(id!=61)return super.triggerEvent(s,l,p,id,param);
        if(param<0 || param>=TRACKS.size() || !(l.getBlockEntity(p) instanceof Deck d))return false;
        if(l.isClientSide)RecorderSound.start(d,param);
        return true;
    }
    public static final class Deck extends KineticBlockEntity {
        int copies,slot,playing;
        float wound;
        boolean armed;
        Deck(BlockPos pos,BlockState state){super(BellWinch.READER.get(),pos,state);}
        boolean has(int index){return (copies&(1<<index))!=0;}
        void cue(int track){
            slot=track;armed=true;wound=0;
            notifyUpdate();
            level.playSound(null,worldPosition,DiveAudio.SWITCH.get(),SoundSource.BLOCKS,.45f,1.15f);
        }
        private void indicator(boolean value){
            if(getBlockState().getValue(LIT)!=value)level.setBlockAndUpdate(worldPosition,getBlockState().setValue(LIT,value));
            level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            notifyUpdate();
        }
        void stop(){playing=0;armed=false;wound=0;indicator(false);}
        @Override protected void write(CompoundTag tag,HolderLookup.Provider lookup,boolean packet){
            super.write(tag,lookup,packet);
            tag.putInt("Collection",copies);tag.putInt("Reel",slot);
            tag.putBoolean("Queued",armed);tag.putFloat("Wind",wound);
            if(packet)tag.putInt("Remaining",playing);
        }
        @Override protected void read(CompoundTag tag,HolderLookup.Provider lookup,boolean packet){
            super.read(tag,lookup,packet);
            copies=tag.getInt("Collection")&((1<<TRACKS.size())-1);
            slot=Math.clamp(tag.getInt("Reel"),0,TRACKS.size()-1);
            armed=tag.getBoolean("Queued");
            float work=tag.getFloat("Wind");
            wound=Float.isFinite(work)?Math.clamp(work,0,WIND):0;
            playing=packet?Math.clamp(tag.getInt("Remaining"),0,DURATION):0;
        }
        float windRate(){return Math.max(16f,Math.abs(getSpeed()));}
        @Override public void tick(){
            super.tick();
            if(level.isClientSide){if(playing>0)playing--;return;}
            if(playing>0){
                if(--playing==0)stop();
                return;
            }
            if(getBlockState().getValue(LIT))indicator(false);
            if(!armed)return;
            int before=(int)wound/32;
            wound+=windRate();
            setChanged();
            if(wound<WIND){if((int)wound/32!=before)sendData();return;}
            copies|=1<<slot;
            armed=false;playing=DURATION;wound=0;
            indicator(true);
            level.blockEvent(worldPosition,getBlockState().getBlock(),61,slot);
        }
    }
}
