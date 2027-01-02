package suitcheckmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.SimpleContainer;
import static suitcheckmod.OceanCheck.check;

/** Write with the previous build, read with this one, in the seed-zero disposable upgrade world. */
final class BellUpgradeCheck {
    static Object field(Object o,String name)throws Exception{
        var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    static ItemStack item(String name){
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:"+name)));
    }
    static void run(ServerLevel level,String mode)throws Exception{
        if(mode.equals("baseline"))return;
        var pos=new BlockPos(1208,122,-344);
        var block=pos.north();
        var chest=pos.south();
        var legacy=ResourceLocation.parse("bellwake:recovery_winch");
        var registry=level.registryAccess();
        if(mode.equals("commission")){
            var old=BuiltInRegistries.BLOCK.get(legacy);
            level.setBlockAndUpdate(block,old.defaultBlockState());
            check(level.getBlockEntity(block)!=null,"old external drum present before migration");
            level.setBlockAndUpdate(chest,Blocks.BARREL.defaultBlockState());
            ((BarrelBlockEntity)level.getBlockEntity(chest)).setItem(4,item("recovery_winch"));
            level.setBlockAndUpdate(pos,AbyssWorldCheck.block("bell_winch").defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
            var drive=level.getBlockEntity(pos);
            var gear=field(drive,"gear");
            ((SimpleContainer)field(gear,"modules")).setItem(2,item("bell_locker"));
            ((SimpleContainer)field(gear,"cargo")).setItem(7,item("hush_coil"));
            var tag=drive.saveWithoutMetadata(registry);
            tag.putBoolean("HeavyCase",true);tag.putInt("Unlashing",1472);
            drive.loadWithComponents(tag,registry);
            drive.setChanged();
            return;
        }
        var plate=AbyssWorldCheck.block("iron_plating");
        check(level.getBlockState(block).is(plate) && level.getBlockEntity(block)==null,
            "retired drum migrated to a solid iron plate, no obsolete block entity");
        var contents=(BarrelBlockEntity)level.getBlockEntity(chest);
        check(contents.getItem(4).is(plate.asItem()),"retired drum item migrates to plating");
        var machine=level.getBlockEntity(pos);
        var data=machine.saveWithoutMetadata(registry);
        var gear=field(machine,"gear");
        var locker=(SimpleContainer)field(gear,"cargo");
        var metal=item("hadal_alloy").getItem();
        if(mode.equals("delivered")){
            int count=locker.countItem(metal);
            check(count>=2 && count<=4 && !data.getBoolean("HeavyCase") && !data.contains("Unlashing")
                && locker.getItem(7).is(item("hush_coil").getItem()),"only one reward and the original cargo persist after a second restart");
            return;
        }
        check(data.getBoolean("HeavyCase") && data.getInt("Unlashing")==1472 &&
            ((SimpleContainer)field(gear,"cargo")).getItem(7).is(item("hush_coil").getItem())
            && ((SimpleContainer)field(gear,"modules")).getItem(2).is(item("bell_locker").getItem()),
            "main winch kept its case, unloading progress, fitted locker and cargo across versions");
        var motor=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor"));
        level.setBlockAndUpdate(pos.east(),motor.defaultBlockState().setValue(BlockStateProperties.FACING,Direction.WEST));
        var drive=(KineticBlockEntity)machine;
        var power=(KineticBlockEntity)level.getBlockEntity(pos.east());
        for(int i=0;i<45;i++){power.tick();drive.tick();}
        var bell=level.getEntitiesOfClass(bellwake.DivingBell.class,new AABB(pos).inflate(4)).getFirst();
        var clock=level.getServer().getWorldData().overworldData();
        int amount=Math.round(Math.abs(drive.getSpeed()));
        check(amount>0,"migrated drive receives Create power");
        int ticks=(2048-1472+amount-1)/amount;
        for(int i=1;i<=ticks;i++){
            clock.setGameTime(level.getGameTime()+1);
            power.tick();drive.tick();bell.tickCount++;bell.tick();
            if(i<ticks)check(locker.countItem(metal)==0,"sealed at step "+i);
        }
        check(locker.countItem(metal)>=2 && locker.countItem(metal)<=4 &&
            !(boolean)field(gear,"freight") && locker.getItem(7).is(item("hush_coil").getItem()),
            "migrated case finished from 1472 work in "+ticks+" powered ticks with no extra drum");
    }
}
