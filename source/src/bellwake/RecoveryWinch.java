package bellwake;

import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Set the winch on either flank of the bell drive. One load can receive only one pull per tick. */
public final class RecoveryWinch extends HorizontalKineticBlock implements IBE<RecoveryWinch.Drum> {
    static final int COST=2048;
    RecoveryWinch(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().lightLevel(s->s.getValue(LIT)?7:0));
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
    @Override public Class<Drum> getBlockEntityClass(){return Drum.class;}
    @Override public BlockEntityType<Drum> getBlockEntityType(){return BellWinch.HAULER.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){return l.getBlockEntity(p) instanceof Drum d?d.signal:0;}
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit){
        if(l instanceof ServerLevel server && server.getBlockEntity(pos) instanceof Drum d)
            Salvage.tell(player,d.status,d.percent);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.haul.winch"));
    }
    public static final class Drum extends KineticBlockEntity {
        int signal;
        private int percent,cooldown;
        private String status="attach";
        Drum(BlockPos p,BlockState s){super(BellWinch.HAULER.get(),p,s);}
        @Override protected void write(net.minecraft.nbt.CompoundTag tag,HolderLookup.Provider lookup,boolean packet){
            super.write(tag,lookup,packet);
            if(packet)tag.putInt("Marker",signal);
        }
        @Override protected void read(net.minecraft.nbt.CompoundTag tag,HolderLookup.Provider lookup,boolean packet){
            super.read(tag,lookup,packet);
            if(packet)signal=Math.clamp(tag.getInt("Marker"),0,15);
        }
        private BellWinch.Drive nearby(ServerLevel l){
            BellWinch.Drive empty=null;
            for(var f:Direction.Plane.HORIZONTAL){
                var p=worldPosition.relative(f);
                if(l.hasChunkAt(p) && l.getBlockEntity(p) instanceof BellWinch.Drive d){
                    if(d.gear.freight)return d;
                    empty=d;
                }
            }
            return empty;
        }
        private void show(String key,int next){
            status=key;
            boolean lit=next>=2;
            var state=getBlockState();
            if(lit!=state.getValue(LIT))level.setBlockAndUpdate(worldPosition,state.setValue(LIT,lit));
            if(signal==next)return;
            signal=next;
            sendData();
            level.updateNeighbourForOutputSignal(worldPosition,state.getBlock());
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel l))return;
            if(cooldown>0){if(--cooldown!=0)return;}
            var d=nearby(l);
            if(d==null || !d.gear.freight){
                show(d==null?"attach":"idle",0);cooldown=10;return;
            }
            var gear=d.gear;
            var bell=d.cabin(l);
            if(bell==null || !bell.docked()){show("return",1);return;}
            if(!gear.has(BellEquipment.LOCKER)){show("locker",1);return;}
            if(getSpeed()==0){show("power",1);return;}
            if(gear.pullTick==l.getGameTime()){show("shared",1);return;}
            gear.pullTick=l.getGameTime();
            if(gear.separation<COST){
                if(gear.separation==0)l.playSound(null,worldPosition,DiveAudio.HAUL.get(),SoundSource.BLOCKS,.68f,.84f);
                gear.separation=Math.min(COST,gear.separation+Math.max(1,Math.round(Math.abs(getSpeed()))));
                d.setChanged();
                percent=gear.separation*100/COST;
                show("wind",2+gear.separation*12/COST);
                if(gear.separation<COST)return;
            }
            // Never partially consume a case or discard a roll when inventory space runs out.
            // Reserve enough whole slots for all three guaranteed rolls before drawing any loot.
            if(gear.cargo.getItems().stream().filter(ItemStack::isEmpty).count()<3){
                show("space",14);cooldown=10;return;
            }
            var loot=Salvage.contents(l,worldPosition,"sunken_freight");
            if(loot.isEmpty()){show("space",14);cooldown=20;return;}
            gear.freight=false;gear.separation=0;
            for(var reward:loot){
                var spare=gear.cargo.addItem(reward);
                if(!spare.isEmpty())Block.popResource(l,worldPosition,spare);
            }
            gear.update();show("done",15);cooldown=60;
            l.playSound(null,worldPosition,DiveAudio.BRAKE.get(),SoundSource.BLOCKS,.7f,1.24f);
        }
    }
}
