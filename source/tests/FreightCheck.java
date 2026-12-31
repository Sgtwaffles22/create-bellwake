package suitcheckmod;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.trains.graph.DimensionPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import java.util.List;
import java.util.UUID;

/** Tick alongside RailCheck in an otherwise train-free, loaded test city. */
public final class FreightCheck {
    private static final List<String> STOPS=List.of("Bell Station","Glasshouse","High Tide Flats","Pump Works");
    private static final List<String> ADDRESS=List.of("Bell","Glasshouse","Flats","Pump");
    private final ItemStack[] orders={ItemStack.EMPTY,new ItemStack(Items.BEETROOT_SEEDS,3),
        new ItemStack(Items.PAPER,4),new ItemStack(Items.COPPER_INGOT,2)};
    private int tick,visits,arrival;
    private String last="";
    private BlockPos origin;
    private UUID id;
    private ItemStack own,held;

    private BlockPos at(int n,int i,int h,int j){
        return switch(n){
            case 0 -> origin.offset(i,h+11,28+j);
            case 1 -> origin.offset(-38-j,h+11,i);
            case 2 -> origin.offset(-i,h+11,-39-j);
            default -> origin.offset(38+j,h+11,-i);
        };
    }
    private PostboxBlockEntity box(ServerLevel l,int n){
        return (PostboxBlockEntity)l.getBlockEntity(at(n,-3,16,4));
    }
    private void check(boolean condition,String what){
        if(!condition)throw new AssertionError(what+" at tick "+tick+" visit "+visits);
    }
    private int count(IItemHandler inv,ItemStack cargo,String address){
        int found=0;
        for(int k=0;k<inv.getSlots();k++){
            var parcel=inv.getStackInSlot(k);
            if(PackageItem.isPackage(parcel)&&address.equals(PackageItem.getAddress(parcel))&&
                ItemStack.matches(PackageItem.getContents(parcel).getStackInSlot(0),cargo))found++;
        }
        return found;
    }
    private boolean contains(IItemHandler inv,ItemStack parcel){
        for(int i=0;i<inv.getSlots();i++)if(ItemStack.matches(inv.getStackInSlot(i),parcel))return true;
        return false;
    }

    // 1-4 delivery, 5 empty return, 6-8 collections, 9 dividend, 10 private parcel.
    private void inspect(ServerLevel l,IItemHandler cargo,int e){
        check(cargo.getSlots()==216,"eight mounted barrels");
        for(int i=1;i<=3;i++){
            boolean returned=visits>5+i||visits==5+i&&e>=125;
            String address=ADDRESS.get(returned?0:i);
            int dest=visits>=9?0:visits<=i||returned?-1:i;
            check(count(cargo,orders[i],address)==(dest==-1?1:0),"onboard order "+i);
            for(int n=0;n<4;n++)
                check(count(box(l,n).inventory,orders[i],address)==(dest==n?1:0),"postbox "+n+" order "+i);
        }
        if(own!=null){
            check(contains(cargo,own)==(visits<10),"private package retained in transit");
            check(contains(box(l,1).inventory,own)==(visits==10),"private package destination");
        }
    }

    public boolean run(ServerLevel l,BlockPos city){
        origin=city;
        tick++;
        if(tick==6||tick==110)RailCheck.click(l,at(0,0,17,4));
        check(tick<=3300,"freight timeout");
        var train=Create.RAILWAYS.trains.values().stream().filter(t->t.name.getString().equals("Bellwake Freight")).findFirst().orElse(null);
        if(train==null&&tick<90)return false;
        check(train!=null&&Create.RAILWAYS.trains.size()==2&&!train.derailed&&!train.runtime.paused,"two running services");
        if(id==null)id=train.id;
        check(id.equals(train.id)&&train.runtime.schedule.cyclic&&train.runtime.schedule.entries.size()==4,"persistent service");
        var cargo=train.carriages.getFirst().storage.getAllItems();
        var stop=train.getCurrentStation();
        if(stop==null){
            if(tick==262){
                inspect(l,cargo,125);
                var tag=train.write(new DimensionPalette(),l.registryAccess());
                check(tag.toString().contains("beetroot_seeds"),"cargo in saved train");
                System.out.println("PASS freight inventory saved in motion");
            }
            return false;
        }
        if(!last.equals(stop.name)){
            last=stop.name;
            int index=visits%4;
            check(last.equals("Freight "+STOPS.get(index)+" "+city.getX()+" "+city.getZ()),"destination "+last);
            visits++;
            arrival=tick;
        }
        int n=(visits-1)%4,e=tick-arrival;
        var desk=at(n,3,16,4);
        var locker=at(0,-11,16,4);
        if(e==30||e==125){
            inspect(l,cargo,e);
            for(int i=0;i<4;i++){
                check(ADDRESS.get(i).equals(box(l,i).getFilterString()),"port filter");
                check(l.getBlockState(at(i,-8,16,4)).getValue(BlockStateProperties.LIT)==(i==n),"goods arrival indicator");
            }
            if(e==125)System.out.println("PASS freight visit "+visits+" "+last+" with verified inventories");
        }
        if(visits==9&&e==32){
            held=box(l,0).inventory.extractItem(0,1,false);
            check(!held.isEmpty(),"temporarily removed return");
        }
        if(e==35&&visits<10)RailCheck.click(l,desk.above());
        if(e==60&&visits<10){
            check(!l.getBlockState(desk).getValue(BlockStateProperties.LIT),"early or incorrect submission");
            check(ChestBlock.isChestBlockedAt(l,locker),"dividend locked");
            if(visits==9)box(l,0).inventory.setStackInSlot(0,held);
            if(visits>=6&&n!=0)for(int i=0;i<orders[n].getCount();i++)RailCheck.click(l,at(n,5,18,4));
        }
        if(visits==7&&e==70){
            own=PackageItem.containing(List.of(new ItemStack(Items.AMETHYST_SHARD,7)));
            PackageItem.addAddress(own,"Glasshouse");
            check(box(l,n).inventory.insertItem(10,own.copy(),false).isEmpty(),"send player parcel");
        }
        if(e==80&&visits>=6&&visits<=9)RailCheck.click(l,desk.above());
        if(e==125&&visits>=6)check(l.getBlockState(desk).getValue(BlockStateProperties.LIT),"customs stamp");
        if(visits==9&&e==126){
            check(!ChestBlock.isChestBlockedAt(l,locker)&&!((ChestBlockEntity)l.getBlockEntity(locker)).isEmpty(),"freight reward");
            System.out.println("PASS freight returns and dividend");
        }
        if(visits==10&&e==125){
            System.out.println("PASS private package from Flats via Pump and Bell to Glasshouse");
            return true;
        }
        return false;
    }
}
