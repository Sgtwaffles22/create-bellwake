package suitcheckmod;

import bellwake.*;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import static suitcheckmod.Check.*;

/** Live Create shafts, mounted player, full claw path and two competing recovery drums. */
final class AbyssCheck {
    static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
    static Object field(Object owner,String name)throws Exception{
        var f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);
    }
    static BlockHitResult hit(BlockPos pos){
        return new BlockHitResult(pos.getCenter(),Direction.SOUTH,pos,false);
    }
    static int output(ServerLevel l,BlockPos pos){return l.getBlockState(pos).getAnalogOutputSignal(l,pos);}
    static void listener(ServerLevel l,BlockPos pos)throws Exception{
        var p=FakePlayerFactory.getMinecraft(l);
        var back=pos.north();
        var monitor=block("bellwake:hydrophone");
        l.setBlockAndUpdate(pos,monitor.defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH));
        l.setBlockAndUpdate(back,block("create:hand_crank").defaultBlockState().setValue(FACING,Direction.NORTH));
        var dial=(Hydrophone.Listener)l.getBlockEntity(pos);
        var crank=(HandCrankBlockEntity)l.getBlockEntity(back);
        Runnable tick=()->{crank.tick();dial.tick();};
        for(int i=0;i<15;i++)tick.run();
        ok(output(l,pos)==0 && !l.getBlockState(pos).getValue(LIT),"hydrophone idle");
        for(int i=0;i<10;i++){crank.turn(false);tick.run();}
        ok(dial.getSpeed()!=0 && dial.calculateStressApplied()>0 && field(dial,"band").toString().equals("STATIONS")
            && l.getBlockState(pos).getValue(LIT),"first hand crank stroke powers receiver");
        for(int i=0;i<14;i++)tick.run();
        crank.turn(false);tick.run();
        var index=field(dial,"band").toString();
        ok(!index.equals("STATIONS"),"restart indexes mechanical dial to "+index);
        for(int i=0;i<14;i++)tick.run();
        crank.turn(true);tick.run();
        ok(field(dial,"band").toString().equals("STATIONS"),"reverse crank returns to previous band");
        var hand=InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,item("create:hand_crank"));
        p.setShiftKeyDown(true);
        l.getBlockState(pos).useItemOn(p.getMainHandItem(),l,p,hand,hit(pos));
        p.setShiftKeyDown(false);
        p.setItemInHand(hand,ItemStack.EMPTY);
        ok(field(dial,"band").toString().equals("LIFE"),"front crank reverse wraps to living contacts");
        var mob=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("bellwake:dredgeback")).create(l);
        mob.moveTo(pos.east(4).getCenter());
        l.addFreshEntity(mob);
        for(int i=0;i<12;i++){crank.turn(true);tick.run();}
        ok(output(l,pos)>=14 && Math.abs((float)field(dial,"bearing")-90)<.01f,
            "east contact turns dish to 090 degrees and raises redstone");
        var saved=dial.saveWithoutMetadata(l.registryAccess());
        mob.discard();
        for(int i=0;i<12;i++){crank.turn(true);tick.run();}
        ok(output(l,pos)==0,"living contact clears on departure");
        for(int i=0;i<14;i++)tick.run();
        dial.loadWithComponents(saved,l.registryAccess());
        ok(field(dial,"band").toString().equals("LIFE") && output(l,pos)==0,"saved frequency has no phantom signal");
        l.removeBlock(back,false);l.removeBlock(pos,false);
    }
    static void run(ServerLevel l)throws Exception{
        var pos=new BlockPos(71,272,71);
        long original=l.getGameTime();
        for(var q:BlockPos.betweenClosed(pos.offset(-5,-16,-4),pos.offset(6,6,4)))
            l.setBlock(q,(q.getY()<=pos.getY()-4?Blocks.WATER:Blocks.AIR).defaultBlockState(),18);
        listener(l,pos.above(4));
        var p=new ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Hauler"),ClientInformation.createDefault());
        p.connection=new Check.Observer(l,p);
        p.getInventory().clearContent();
        p.moveTo(pos.south(2).getCenter());
        var hand=InteractionHand.MAIN_HAND;
        var levelTime=l.getServer().getWorldData().overworldData();
        var motor=block("create:creative_motor").defaultBlockState().setValue(FACING,Direction.WEST);
        l.setBlockAndUpdate(pos,block("bellwake:bell_winch").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.EAST));
        l.setBlockAndUpdate(pos.east(),motor);
        var drive=(BellWinch.Drive)l.getBlockEntity(pos);
        var power=(KineticBlockEntity)l.getBlockEntity(pos.east());
        for(int i=0;i<45;i++){power.tick();drive.tick();}
        var bells=l.getEntitiesOfClass(DivingBell.class,new AABB(pos).inflate(4));
        ok(bells.size()==1 && drive.getSpeed()!=0,"salvage one powered bell");
        var bell=bells.getFirst();
        var gear=field(drive,"gear");
        var locker=(SimpleContainer)field(gear,"cargo");
        var action=Class.forName("bellwake.BellEquipment$Action");
        var use=gear.getClass().getDeclaredMethod("request",net.minecraft.world.entity.player.Player.class,BlockPos.class,action,int.class);
        use.setAccessible(true);
        var ops=action.getEnumConstants();
        for(int i:new int[]{2,5}){
            p.getInventory().setItem(i,item(i==2?"bellwake:bell_locker":"bellwake:bell_claw"));
            use.invoke(null,p,pos,ops[0],i);
        }
        ok((int)field(gear,"mask")==36,"locker and claw fitted through equipment request");
        p.setItemInHand(hand,item("bellwake:hush_coil"));
        p.getMainHandItem().useOn(new UseOnContext(p,hand,hit(pos)));
        ok(p.getMainHandItem().isEmpty() && (boolean)field(gear,"quiet"),"Hush Coil fits docked winch");
        p.setShiftKeyDown(true);
        l.getBlockState(pos).useWithoutItem(l,p,hit(pos));
        p.setShiftKeyDown(false);
        ok(!(boolean)field(gear,"quiet") && p.getInventory().countItem(item("bellwake:hush_coil").getItem())==1,
            "Hush Coil returned once");
        p.getInventory().clearContent();
        var shift=bell.getClass().getDeclaredMethod("shift",net.minecraft.world.entity.player.Player.class);
        shift.setAccessible(true);
        Runnable step=()->{
            levelTime.setGameTime(l.getGameTime()+1);
            power.tick();drive.tick();bell.tickCount++;bell.tick();
        };
        var load=pos.below(12);
        var freight=block("bellwake:sunken_freight").defaultBlockState().setValue(WATERLOGGED,true);
        l.setBlockAndUpdate(load,freight);
        ok(Block.getDrops(freight,l,load,null,p,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),
            "no heavy loot from a pickaxe");
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<60;i++)step.run();
        ok(l.getBlockState(load)==freight,"no remote claw from dockside");
        ok(bell.interact(p,hand).consumesAction() && bell.getFirstPassenger()==p,"server player boarded for salvage");
        shift.invoke(bell,p);
        for(int i=0;i<200 && bell.getY()>load.getY()+4;i++)step.run();
        shift.invoke(bell,p);
        ok(bell.getY()<=load.getY()+4 && bell.getY()>load.getY()+2,"bell stopped over freight "+bell.getY());
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<200;i++)step.run();
        ok(l.getFluidState(load).is(FluidTags.WATER) && !l.getBlockState(load).is(freight.getBlock()) &&
            (boolean)field(gear,"freight") && locker.isEmpty(),"claw took one case, restored water and left loot sealed");
        l.setBlockAndUpdate(load,freight);
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<200;i++)step.run();
        ok(l.getBlockState(load)==freight,"second case remains on seabed");
        var drums=List.of(pos.north(),pos.south());
        for(var q:drums){
            l.setBlockAndUpdate(q,block("bellwake:recovery_winch").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.WEST));
            l.setBlockAndUpdate(q.east(),motor);
        }
        Runnable pull=()->{
            step.run();
            for(var q:drums){
                ((KineticBlockEntity)l.getBlockEntity(q.east())).tick();
                ((KineticBlockEntity)l.getBlockEntity(q)).tick();
            }
        };
        for(int i=0;i<25;i++)pull.run();
        ok(output(l,pos.north())==1 && (int)field(gear,"separation")==0,"no unloading while submerged");
        shift.invoke(bell,p);
        for(int i=0;i<220 && bell.getY()<pos.getY()-3;i++)step.run();
        ok(bell.getY()==pos.getY()-3,"hoisted case returns to upper stop");
        for(int i=0;i<locker.getContainerSize();i++)locker.setItem(i,new ItemStack(Items.GRAVEL,64));
        var drum=(RecoveryWinch.Drum)l.getBlockEntity(pos.north());
        pull.run();
        int amount=Math.round(Math.abs(drum.getSpeed()));
        ok(amount>0 && drum.calculateStressApplied()>0 && (int)field(gear,"separation")==amount,
            "two recovery drives apply one stroke per tick at "+amount+" RPM");
        var record=drive.saveWithoutMetadata(l.registryAccess());
        drive.loadWithComponents(record,l.registryAccess());
        ok((boolean)field(gear,"freight") && (int)field(gear,"separation")==amount &&
            locker.countItem(Items.GRAVEL)==64*27,"case, inventory and pull progress survive reload");
        for(int i=0;i<200;i++)pull.run();
        ok(output(l,pos.north())==14 && (boolean)field(gear,"freight") && locker.countItem(Items.GRAVEL)==64*27,
            "full locker stalls before first roll");
        for(int i=0;i<2;i++)locker.removeItem(i,64);
        for(int i=0;i<30;i++)pull.run();
        ok((boolean)field(gear,"freight"),"two free spaces still protect three rolls");
        locker.removeItem(2,64);
        for(int i=0;i<18;i++)pull.run();
        var alloy=item("bellwake:hadal_alloy").getItem();
        int bars=locker.countItem(alloy);
        ok(bars>=2 && bars<=4 && !(boolean)field(gear,"freight") && drums.stream().anyMatch(q->output(l,q)==15),
            "single reward with guaranteed alloy and completion pulse");
        for(int i=0;i<120;i++)pull.run();
        ok(locker.countItem(alloy)==bars && drums.stream().allMatch(q->output(l,q)==0),
            "no duplicate rewards or stuck comparator");
        p.stopRiding();
        for(var q:drums){l.removeBlock(q.east(),false);l.removeBlock(q,false);}
        locker.clearContent();
        l.removeBlock(pos,false);l.removeBlock(pos.east(),false);
        levelTime.setGameTime(original);
        System.out.println("ABYSS MECHANICS PASSED");
    }
}
