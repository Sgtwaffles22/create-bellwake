package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget.TrainStationFrogportTarget;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.redstone.deskBell.DeskBellBlock;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import java.util.List;
import static bellwake.RailDispatch.LINE;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Customs only changes the label at the receiving postbox. Create handles
 * both directions of transfer, including trains with unloaded destinations. */
public final class FreightDesk extends Block {
    private static final IntegerProperty ROLE=IntegerProperty.create("role",0,3);
    private static final List<String> ADDRESS=List.of("Bell","Glasshouse","Flats","Pump");
    private static final int RISE=11;

    FreightDesk(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).lightLevel(s->s.getValue(LIT)?14:0));
        registerDefaultState(stateDefinition.any().setValue(ROLE,0).setValue(LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(ROLE,LIT);}

    private static ItemStack order(int n){
        return switch(n){
            case 1 -> new ItemStack(Items.BEETROOT_SEEDS,3);
            case 2 -> new ItemStack(Items.PAPER,4);
            case 3 -> new ItemStack(Items.COPPER_INGOT,2);
            default -> throw new IllegalArgumentException("No outbound order for Bell");
        };
    }

    private static PostboxBlockEntity box(ServerLevel l,BlockPos o,int i){
        var p=o.offset(LINE.get(i).local(-3,16,4));
        return l.getBlockEntity(p) instanceof PostboxBlockEntity b?b:null;
    }

    // Run before entering assembly mode. Never reconfigure a player's port
    // or mix starter shipments with an existing inventory.
    static boolean ready(ServerLevel l,BlockPos o){
        for(int i=0;i<LINE.size();i++){
            var b=box(l,o,i);
            if(b==null||b.target!=null||!b.addressFilter.isEmpty()||b.inventory.getSlots()<3)return false;
            for(int j=0;j<b.inventory.getSlots();j++)if(!b.inventory.getStackInSlot(j).isEmpty())return false;
        }
        return true;
    }

    static void commission(ServerLevel l,BlockPos o){
        for(int i=0;i<LINE.size();i++){
            var b=box(l,o,i);
            b.acceptsPackages=true;
            b.addressFilter=ADDRESS.get(i);
            b.target=new TrainStationFrogportTarget(LINE.get(i).desk(o).subtract(b.getBlockPos()));
            b.target.register(b,l,b.getBlockPos());
            b.notifyUpdate();
        }
        var origin=box(l,o,0);
        for(int i=1;i<LINE.size();i++){
            var parcel=PackageItem.containing(List.of(order(i)));
            PackageItem.addAddress(parcel,ADDRESS.get(i));
            origin.inventory.setStackInSlot(i-1,parcel);
        }
        origin.notifyUpdate();
    }

    private static int findOrder(PostboxBlockEntity b,int district){
        var expected=order(district);
        for(int slot=0;slot<b.inventory.getSlots();slot++){
            var parcel=b.inventory.getStackInSlot(slot);
            if(!PackageItem.isPackage(parcel)||!b.addressFilter.equals(PackageItem.getAddress(parcel)))continue;
            var contents=PackageItem.getContents(parcel);
            if(!ItemStack.matches(contents.getStackInSlot(0),expected))continue;
            boolean extras=false;
            for(int k=1;k<contents.getSlots();k++)if(!contents.getStackInSlot(k).isEmpty())extras=true;
            if(!extras)return slot;
        }
        return -1;
    }

    @Override protected void neighborChanged(BlockState state,Level world,BlockPos p,Block source,BlockPos from,boolean moving){
        if(!(world instanceof ServerLevel l)||!from.equals(p.above()))return;
        var bell=l.getBlockState(from);
        if(!AllBlocks.DESK_BELL.has(bell)||!bell.getValue(DeskBellBlock.POWERED))return;
        int n=state.getValue(ROLE);
        if(n==0&&state.getValue(LIT)){say(l,p,"complete");return;}
        var stop=LINE.get(n);
        var o=p.subtract(stop.local(3,16,4));
        if(!l.hasChunksAt(p.offset(-17,-RISE,-17),p.offset(17,4,17)))return;
        var b=box(l,o,n);
        if(b==null||!ADDRESS.get(n).equals(b.getFilterString())||
                !(l.getBlockEntity(stop.desk(o)) instanceof StationBlockEntity be)||be.getStation()==null||
                !be.edgePoint.getGlobalPosition().equals(stop.track(o))||
                !be.getStation().connectedPorts.containsKey(b.getBlockPos())){
            say(l,p,"port",ADDRESS.get(n));return;
        }
        var train=be.getStation().getPresentTrain();
        if(train==null||Math.abs(train.speed)>.02){say(l,p,"wait");return;}
        var stamp=l.getBlockState(o.offset(stop.local(-3,16,3)).below(RISE));
        if(!stamp.is(Bellwake.MAIL.get())||!stamp.getValue(LIT)){say(l,p,"stamp");return;}
        if(n!=0){
            int slot=findOrder(b,n);
            if(slot<0){say(l,p,state.getValue(LIT)?"sent":"missing",ADDRESS.get(n));return;}
            var cargo=order(n);
            if(ClaimDesk.lever(l,o.offset(stop.local(5,18,4)))!=cargo.getCount()){
                say(l,p,"count",cargo.getCount(),cargo.getHoverName());return;
            }
            // Replace the stack in the same slot to notify the port inventory.
            var parcel=b.inventory.getStackInSlot(slot).copy();
            PackageItem.addAddress(parcel,ADDRESS.getFirst());
            b.inventory.setStackInSlot(slot,parcel);
            b.notifyUpdate();
            l.setBlockAndUpdate(p,state.setValue(LIT,true));
            say(l,p,"sent");
            return;
        }
        for(int i=1;i<LINE.size();i++){
            var peer=o.offset(LINE.get(i).local(3,16,4));
            if(!l.hasChunkAt(peer)){say(l,p,"load");return;}
            var receipt=l.getBlockState(peer);
            if(!receipt.is(this)||receipt.getValue(ROLE)!=i||!receipt.getValue(LIT)||findOrder(b,i)<0){
                say(l,p,"missing",ADDRESS.get(i));return;
            }
        }
        if(!ClaimDesk.release(l,p.west(13).above(),p.west(14).above())){say(l,p,"jam");return;}
        l.setBlockAndUpdate(p,state.setValue(LIT,true));
        l.scheduleTick(p,this,30);
    }

    @Override protected void tick(BlockState state,ServerLevel l,BlockPos p,RandomSource random){
        if(state.getValue(ROLE)!=0||!state.getValue(LIT))return;
        var lid=p.west(14).above();
        if(!l.hasChunkAt(lid)){l.scheduleTick(p,this,40);return;}
        if(AllBlocks.LINEAR_CHASSIS.has(l.getBlockState(lid))){
            l.setBlockAndUpdate(p,state.setValue(LIT,false));
            say(l,p,"jam");return;
        }
        say(l,p,"complete");
    }

    private static void say(ServerLevel l,BlockPos p,String key,Object...args){
        for(var player:l.players())if(player.distanceToSqr(p.getCenter())<256)
            player.displayClientMessage(Component.translatable("bellwake.freight."+key,args),true);
    }
}
