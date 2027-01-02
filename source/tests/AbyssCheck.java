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

/** Live Create shafts, mounted player, full claw path and automatic unload on the main winch. */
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
        ok(dial.getSpeed()!=0 && dial.calculateStressApplied()==0 && field(dial,"band").toString().equals("STATIONS")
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
        l.removeBlock(back,false);
        var target=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("bellwake:dredgeback")).create(l);
        target.moveTo(pos.east(4).getCenter());l.addFreshEntity(target);
        l.getBlockState(pos).useWithoutItem(l,p,hit(pos));
        dial.tick();dial.tick();
        ok(dial.getSpeed()==0 && output(l,pos)>=14 && l.getBlockState(pos).getValue(LIT),"manual sweep with no shaft");
        for(int i=0;i<170;i++)dial.tick();
        ok(output(l,pos)==0 && !l.getBlockState(pos).getValue(LIT),"manual sweep times out");
        target.discard();l.removeBlock(pos,false);
    }
    static void run(ServerLevel l)throws Exception{
        shipment(l,false);
        shipment(l,true);
        System.out.println("ABYSS MECHANICS PASSED");
    }
    static void shipment(ServerLevel l,boolean crane)throws Exception{
        var pos=new BlockPos(71,272,71);
        long original=l.getGameTime();
        for(var q:BlockPos.betweenClosed(pos.offset(-6,-16,-7),pos.offset(6,6,4)))
            l.setBlock(q,(q.getY()<=pos.getY()-4?Blocks.WATER:Blocks.AIR).defaultBlockState(),18);
        if(!crane)listener(l,pos.above(4));
        var p=new ServerPlayer(l.getServer(),l,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Hauler"),ClientInformation.createDefault());
        p.connection=new Check.Observer(l,p);
        p.getInventory().clearContent();
        p.moveTo(pos.south(2).getCenter());
        var hand=InteractionHand.MAIN_HAND;
        var levelTime=l.getServer().getWorldData().overworldData();
        var motor=block("create:creative_motor").defaultBlockState().setValue(FACING,Direction.WEST);
        l.setBlockAndUpdate(pos,block(crane?"bellwake:swing_crane":"bellwake:bell_winch").defaultBlockState().setValue(HORIZONTAL_FACING,crane?Direction.WEST:Direction.EAST));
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
            ((KineticBlockEntity)l.getBlockEntity(pos.east())).tick();drive.tick();bell.tickCount++;bell.tick();
        };
        var load=(crane?pos.north(4):pos).below(12);
        var freight=block("bellwake:sunken_freight").defaultBlockState().setValue(WATERLOGGED,true);
        l.setBlockAndUpdate(load,freight);
        ok(Block.getDrops(freight,l,load,null,p,new ItemStack(Items.NETHERITE_PICKAXE)).isEmpty(),
            "no heavy loot from a pickaxe");
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<60;i++)step.run();
        ok(l.getBlockState(load)==freight,"no remote claw from dockside");
        p.moveTo(bell.position());
        ok(bell.interact(p,hand).consumesAction() && bell.getFirstPassenger()==p,"server player boarded for salvage");
        if(crane){
            shift.invoke(bell,p);
            for(int i=0;i<160;i++)step.run();
            ok((float)field(drive,"travel")==1 && bell.getBlockZ()==load.getZ(),"swing crane reaches case column");
        }
        var rig=field(bell,"rig");
        var ping=rig.getClass().getDeclaredMethod("findCase",int.class);
        ping.setAccessible(true);
        ok(load.equals(ping.invoke(rig,48)) && ping.invoke(rig,6)==null,"sonar sees submerged case before claw can reach it");
        l.setBlockAndUpdate(load.above(2),Blocks.STONE.defaultBlockState());
        ok(ping.invoke(rig,48)==null,"a solid deck blocks the case echo");
        l.setBlockAndUpdate(load.above(2),Blocks.WATER.defaultBlockState());
        shift.invoke(bell,p);
        for(int i=0;i<200 && bell.getY()>load.getY()+4;i++)step.run();
        shift.invoke(bell,p);
        ok(bell.getY()<=load.getY()+4 && bell.getY()>load.getY()+2,"bell stopped over freight "+bell.getY());
        p.setItemInHand(hand,new ItemStack(Items.NETHERITE_PICKAXE));
        var floor=block("bellwake:iron_plating").defaultBlockState();
        l.setBlockAndUpdate(load.below(),floor);
        use.invoke(null,p,pos,ops[7],5);
        step.run();
        l.setBlockAndUpdate(load,Blocks.WATER.defaultBlockState());
        for(int i=0;i<200;i++)step.run();
        ok(l.getBlockState(load.below())==floor && !(boolean)field(gear,"freight") && locker.isEmpty(),
            "losing the case mid-stroke leaves the deck and locker untouched");
        p.setItemInHand(hand,ItemStack.EMPTY);
        l.setBlockAndUpdate(load,freight);
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<200;i++)step.run();
        ok(l.getFluidState(load).is(FluidTags.WATER) && !l.getBlockState(load).is(freight.getBlock()) &&
            (boolean)field(gear,"freight") && locker.isEmpty(),"claw took one case, restored water and left loot sealed");
        l.setBlockAndUpdate(load,freight);
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<200;i++)step.run();
        ok(l.getBlockState(load)==freight,"second case remains on seabed");
        ok((int)field(gear,"separation")==0,"no unloading while submerged");
        shift.invoke(bell,p);
        for(int i=0;i<220 && bell.getY()<pos.getY()-3;i++)step.run();
        ok(bell.getY()==pos.getY()-3,"hoisted case returns to upper stop");
        if(crane){
            for(int i=0;i<180;i++)step.run();
            ok((int)field(gear,"separation")==0 && (boolean)field(gear,"freight") && locker.isEmpty(),
                "no unloading at the crane's outer stop");
            shift.invoke(bell,p);
            for(int i=0;i<180 && (float)field(drive,"travel")>0;i++)step.run();
            ok((float)field(drive,"travel")==0 && (int)field(gear,"separation")==0,"case stays sealed until crane is parked");
            for(int i=0;i<180;i++)step.run();
            int bars=locker.countItem(item("bellwake:hadal_alloy").getItem());
            ok(!(boolean)field(gear,"freight") && bars>=2 && bars<=4,"parked crane unloads sealed case exactly once");
            p.stopRiding();locker.clearContent();
            l.removeBlock(pos,false);l.removeBlock(pos.east(),false);
            levelTime.setGameTime(original);
            return;
        }
        for(int i=0;i<locker.getContainerSize();i++)locker.setItem(i,new ItemStack(Items.GRAVEL,64));
        step.run();
        int amount=Math.round(Math.abs(drive.getSpeed()));
        ok(amount>0 && (int)field(gear,"separation")==amount,
            "home drive applies one stroke per tick at "+amount+" RPM");
        var record=drive.saveWithoutMetadata(l.registryAccess());
        drive.loadWithComponents(record,l.registryAccess());
        ok((boolean)field(gear,"freight") && (int)field(gear,"separation")==amount &&
            locker.countItem(Items.GRAVEL)==64*27,"case, inventory and pull progress survive reload");
        // A manual tile read clears Create's transient network in this harness.
        // Reconnect the real shaft exactly as the chunk's network update would.
        l.removeBlock(pos.east(),false);l.setBlockAndUpdate(pos.east(),motor);
        for(int i=0;i<200;i++)step.run();
        ok((int)field(gear,"recovery")==2 && (boolean)field(gear,"freight") && locker.countItem(Items.GRAVEL)==64*27,
            "full locker stalls before first roll, rpm="+drive.getSpeed()+" stage="+field(gear,"recovery")+" loaded="+field(gear,"freight")+" work="+field(gear,"separation")+" free="+field(gear,"freeSlots")+" gravel="+locker.countItem(Items.GRAVEL));
        for(int i=0;i<2;i++)locker.removeItem(i,64);
        for(int i=0;i<30;i++)step.run();
        ok((boolean)field(gear,"freight"),"two free spaces still protect three rolls");
        locker.removeItem(2,64);
        for(int i=0;i<18;i++)step.run();
        var alloy=item("bellwake:hadal_alloy").getItem();
        int bars=locker.countItem(alloy);
        ok(bars>=2 && bars<=4 && !(boolean)field(gear,"freight"),
            "single reward with guaranteed alloy");
        for(int i=0;i<120;i++)step.run();
        ok(locker.countItem(alloy)==bars,
            "no duplicate rewards");
        locker.clearContent();
        // Bring home a second real load. Test power loss mid-unload.
        shift.invoke(bell,p);
        for(int i=0;i<200 && bell.getY()>load.getY()+4;i++)step.run();
        double stoppedY=bell.getY();
        use.invoke(null,p,pos,ops[7],5);
        for(int i=0;i<200;i++)step.run();
        ok(bell.getY()==stoppedY && (boolean)field(gear,"freight") && locker.isEmpty(),"one key brakes and grabs while descending");
        shift.invoke(bell,p);
        for(int i=0;i<220 && bell.getY()<pos.getY()-3;i++)step.run();
        step.run();
        int base=Math.round(Math.abs(drive.getSpeed()));
        ok(base>0 && (int)field(gear,"separation")==base,"unassisted main winch starts automatically");
        l.removeBlock(pos.east(),false);
        for(int i=0;i<12;i++){levelTime.setGameTime(l.getGameTime()+1);drive.tick();bell.tickCount++;bell.tick();}
        ok(drive.getSpeed()==0 && (int)field(gear,"separation")==base && locker.isEmpty(),"rotation lost, unload paused");
        l.setBlockAndUpdate(pos.east(),motor);
        var restart=(KineticBlockEntity)l.getBlockEntity(pos.east());
        for(int i=0;i<20;i++){restart.tick();drive.tick();}
        for(int i=0;i<190;i++){
            levelTime.setGameTime(l.getGameTime()+1);restart.tick();drive.tick();bell.tickCount++;bell.tick();
        }
        ok(!(boolean)field(gear,"freight") && locker.countItem(alloy)>=2 && locker.countItem(alloy)<=4,
            "main winch delivers once with no auxiliary equipment");
        p.stopRiding();locker.clearContent();
        l.removeBlock(pos,false);l.removeBlock(pos.east(),false);
        levelTime.setGameTime(original);
    }
}
