package suitcheckmod;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;
import bellwake.Bulkhead;

public class PressureRigCheck {
 static void check(boolean cond,String text){
  if(!cond)throw new AssertionError("door "+text);
  System.out.println("PASS door "+text);
 }
 static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
 static void build(ServerLevel l,BlockPos p,String id)throws Exception{
  var b=block("bellwake:"+id);
  boolean manual=id.equals("deck_hatch");
  if(!manual){
   l.setBlockAndUpdate(p.below(2),block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
   l.setBlockAndUpdate(p.below(),block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y));
  }else l.setBlockAndUpdate(p.below(),Blocks.IRON_BLOCK.defaultBlockState());
  var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
  player.setYRot(180);
  var stack=new ItemStack(b);
  player.setItemInHand(InteractionHand.MAIN_HAND,stack);var c=new BlockPlaceContext(player,InteractionHand.MAIN_HAND,stack,new BlockHitResult(Vec3.atBottomCenterOf(p),Direction.UP,p.below(),false));
  check(((BlockItem)b.asItem()).place(c).consumesAction(),id+" placement");
  turn(l,p,22);
  var drive=(Bulkhead.Drive)l.getBlockEntity(p);
  check(drive!=null&&(manual||drive.calculateStressApplied()>0&&drive.getSpeed()!=0),id+" motor stress and rotation");
 }
 static void turn(ServerLevel l,BlockPos p,int ticks){
  for(int t=0;t<ticks;t++)for(int i=2;i>=0;i--)
   if(l.getBlockEntity(p.below(i)) instanceof KineticBlockEntity k)k.tick();
 }
 static void click(ServerLevel l,BlockPos p){
  var pl=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
  l.getBlockState(p).useWithoutItem(l,pl,new BlockHitResult(Vec3.atCenterOf(p),Direction.SOUTH,p,false));
 }
 static boolean open(ServerLevel l,BlockPos p){return l.getBlockState(p).getValue(BlockStateProperties.OPEN);}
 static void room(ServerLevel l){
  var p=new BlockPos(71,239,71);
  var hole=p.east(2).above();
  for(var q:BlockPos.betweenClosed(p.offset(-2,-1,-2),p.offset(2,3,2))){
   var delta=q.subtract(p);
   boolean shell=Math.abs(delta.getX())==2 || Math.abs(delta.getZ())==2 || delta.getY()==-1 || delta.getY()==3;
   l.setBlock(q,(shell?Blocks.GLASS:Blocks.AIR).defaultBlockState(),18);
  }
  l.setBlockAndUpdate(p,block("bellwake:bilge_pump").defaultBlockState());
  var drive=(bellwake.BilgePump.Drive)l.getBlockEntity(p);
  l.setBlockAndUpdate(p.above(),block("bellwake:pressure_gauge").defaultBlockState());
  l.setBlockAndUpdate(p.above(2),block("bellwake:emergency_beacon").defaultBlockState());
  l.setBlockAndUpdate(p.north(),Blocks.IRON_BLOCK.defaultBlockState()); // Reserve the motor socket during the unpowered test.
  var cues=new java.util.ArrayList<String>();
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event)->{
   var id=event.getSound().value().getLocation();
   if(!id.getNamespace().equals("bellwake") || !BlockPos.containing(event.getPosition()).equals(p.above(2)))return;
   if(event.getSource()!=net.minecraft.sounds.SoundSource.BLOCKS || event.getNewPitch()!=1f || event.getNewVolume()!=.85f)
    throw new AssertionError("beacon playback");
   cues.add(id.getPath());
  });
  l.setBlockAndUpdate(hole,Blocks.WATER.defaultBlockState());
  click(l,p);
  check(drive.saveWithoutMetadata(l.registryAccess()).getIntArray("Cells").length==0,"bilge rejects wet survey");
  l.setBlockAndUpdate(hole,Blocks.GLASS.defaultBlockState());
  click(l,p);
  check(drive.saveWithoutMetadata(l.registryAccess()).getIntArray("Cells").length==23,"bilge custom survey");
  l.setBlockAndUpdate(p.west(),Blocks.DIAMOND_BLOCK.defaultBlockState());
  l.setBlockAndUpdate(hole,Blocks.WATER.defaultBlockState());
  turn(l,p,35);
  check(drive.breached() && l.getBlockState(p.south()).is(Blocks.WATER) && l.getBlockState(p.west()).is(Blocks.DIAMOND_BLOCK),"bilge preserves new blocks");
  l.setBlockAndUpdate(hole,Blocks.GLASS.defaultBlockState());
  l.setBlockAndUpdate(hole.east(),Blocks.WATER.defaultBlockState());
  turn(l,p,25);
  check(cues.equals(java.util.List.of("station.breach")),"bilge breach siren once in first 60 ticks");
  turn(l,p,5);
  check(cues.equals(java.util.List.of("station.breach","station.pressure")),"bilge sealed pressure klaxon on next cycle");
  l.setBlockAndUpdate(hole,Blocks.WATER.defaultBlockState());
  turn(l,p,55);
  check(cues.size()==2,"bilge no overlapping cue on escalation");
  turn(l,p,5);
  check(cues.size()==3 && cues.getLast().equals("station.breach"),"bilge re-opened breach escalates");
  l.setBlockAndUpdate(hole,Blocks.GLASS.defaultBlockState());
  l.setBlockAndUpdate(p.north(),block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING,Direction.SOUTH));
  for(int i=0;i<170;i++){
   ((KineticBlockEntity)l.getBlockEntity(p.north())).tick();
   drive.tick();
  }
  int dryCount=cues.size();
  turn(l,p,65);
  check(cues.size()==dryCount,"bilge dry room stops klaxons");
  check(!drive.alarm() && l.isEmptyBlock(p.south()) && l.getBlockState(hole.east()).is(Blocks.WATER),"bilge motor drains inside only");
 }
 public static void run(ServerLevel l)throws Exception{
  room(l);
  var p=new BlockPos(71,191,71);
  for(var q:BlockPos.betweenClosed(p.offset(-6,-5,-6),p.offset(6,7,6)))l.setBlock(q,Blocks.AIR.defaultBlockState(),18);
  for(String id:new String[]{"deck_hatch","pressure_gate","cargo_gate","hadal_vault"}){
   build(l,p,id);
   var top=p.above(id.equals("deck_hatch")?1:id.equals("pressure_gate")?2:4);
   check(l.getBlockState(top).is(block("bellwake:bulkhead_section")),id+" top panel");
   l.setBlockAndUpdate(p.south(),Blocks.WATER.defaultBlockState());
   click(l,top);turn(l,p,220);
   check(!open(l,p),id+" refuses wet to dry");
   l.setBlockAndUpdate(p.south(),Blocks.AIR.defaultBlockState());
   click(l,top);
   if(!id.equals("deck_hatch")){
    turn(l,p,3);
    l.removeBlock(p.below(2),false);
    turn(l,p,240);
    check(!open(l,p),id+" holds on power loss");
    l.setBlockAndUpdate(p.below(2),block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
   }
   turn(l,p,260);
   check(open(l,p)&&open(l,top),id+" opens from panel");
   var stay=p.above();
   if(id.equals("deck_hatch")){
    for(Direction facing:Direction.Plane.HORIZONTAL){
     var state=l.getBlockState(p).setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
     var center=Vec3.atCenterOf(p);
     var a=center.relative(facing,-1);
     var b=center.relative(facing,1);
     var path=state.getCollisionShape(l,p);
     check(path.clip(a,b,p)==null && state.setValue(BlockStateProperties.OPEN,false).getShape(l,p).clip(a,b,p)!=null,"deck hatch clears center "+facing);
     for(int sign:new int[]{-1,1}){
      var side=facing.getClockWise();
      check(path.clip(a.relative(side,.44*sign),b.relative(side,.44*sign),p)!=null,"deck hatch jamb "+facing+" "+sign);
     }
    }
   }
   if(!id.equals("deck_hatch"))check(l.getBlockState(stay).getCollisionShape(l,stay).isEmpty(),id+" clear passage");
   if(id.equals("cargo_gate")){
    var west=p.west(2).above(2);var east=p.east(2).above(2);
    var left=l.getBlockState(west).getCollisionShape(l,west).bounds();
    var right=l.getBlockState(east).getCollisionShape(l,east).bounds();
    check(left.minX==0&&right.maxX==1&&left.maxX==1-right.minX&&left.maxX<.5,"cargo jambs align with outer edges and leave four blocks clear");
    var header=l.getBlockState(top).getCollisionShape(l,top).bounds();
    check(header.minY==7.0/16&&header.maxY==1,"cargo gearbox remains selectable with full headroom");
   }
   var occupant=new net.minecraft.world.entity.decoration.ArmorStand(l,p.getX()+.5,p.getY()+1,p.getZ()+.5);
   l.addFreshEntity(occupant);
   click(l,top);turn(l,p,260);
   check(open(l,p),id+" refuses closure on occupant");
   occupant.discard();
   l.setBlockAndUpdate(p.north(),Blocks.REDSTONE_BLOCK.defaultBlockState());
   turn(l,p,260);
   check(!open(l,p)&&!open(l,top),id+" closes on redstone pulse");
   l.removeBlock(p.north(),false);
   l.destroyBlock(top,false);
   check(l.isEmptyBlock(p)&&l.isEmptyBlock(p.above()),id+" removes all parts");
   l.removeBlock(p.below(),false);l.removeBlock(p.below(2),false);
  }
  for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
   l.setBlockAndUpdate(p.offset(x,-1,z),Blocks.IRON_BLOCK.defaultBlockState());
   l.setBlockAndUpdate(p.offset(x,3,z),Blocks.GLASS.defaultBlockState());
  }
  for(int x:new int[]{-2,2})for(int z=-1;z<=1;z++)for(int y=0;y<3;y++)
   l.setBlockAndUpdate(p.offset(x,y,z),Blocks.GLASS.defaultBlockState());
  var a=p.south(2);var b=p.north(2);
  build(l,a,"pressure_gate");build(l,b,"pressure_gate");
  l.setBlockAndUpdate(p.below(),block("bellwake:airlock_drain").defaultBlockState());
  var port=l.getCapability(Capabilities.FluidHandler.BLOCK,p.below(),Direction.DOWN);
  check(port!=null&&l.getCapability(Capabilities.FluidHandler.BLOCK,p.below(),Direction.UP)==null,"drain port underneath only");
  check(port.fill(new FluidStack(Fluids.LAVA,1000),EXECUTE)==0,"water only");
  var water=new FluidStack(Fluids.WATER,32000);
  check(port.fill(water,SIMULATE)==27000&&port.getFluidInTank(0).isEmpty(),"27 buckets with no simulation mutation");
  var tender=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
  var hand=InteractionHand.MAIN_HAND;
  var sump=p.below();
  var touch=new BlockHitResult(sump.getCenter(),Direction.UP,sump,false);
  Runnable bucket=()->l.getBlockState(sump).useItemOn(tender.getMainHandItem(),l,tender,hand,touch);
  for(int i=0;i<9;i++){
   tender.setItemInHand(hand,new ItemStack(Items.WATER_BUCKET));bucket.run();
   check(tender.getMainHandItem().is(Items.BUCKET),"filled chamber from bucket "+i);
  }
  check(port.getFluidInTank(0).getAmount()==9000 && l.getBlockState(p).is(Blocks.WATER),"bucket layer matches pipe volume");
  for(int i=0;i<9;i++){
   tender.setItemInHand(hand,new ItemStack(Items.BUCKET));bucket.run();
   check(tender.getMainHandItem().is(Items.WATER_BUCKET),"drain to bucket "+i);
  }
  check(port.getFluidInTank(0).isEmpty() && l.isEmptyBlock(p),"bucket drain preserves all water");
  l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+42);
  click(l,a);click(l,b);turn(l,a,240);turn(l,b,240);
  check(open(l,a)&&!open(l,b)&&port.fill(water,EXECUTE)==0,"interlock prevents two simultaneous gates and pumping");
  bucket.run();
  check(tender.getMainHandItem().is(Items.WATER_BUCKET) && l.isEmptyBlock(p),"open gate refuses bucket without loss");
  tender.setItemInHand(hand,ItemStack.EMPTY);
  click(l,a);turn(l,a,220);
  check(port.fill(new FluidStack(Fluids.WATER,9107),EXECUTE)==9107&&l.getBlockState(p).is(Blocks.WATER)&&l.isEmptyBlock(p.above()),"one layer and partial buffer");
  check(port.fill(water,EXECUTE)==17893&&l.getBlockState(p.above(2)).is(Blocks.WATER),"full wet lock");
  l.setBlockAndUpdate(a.south(),Blocks.WATER.defaultBlockState());
  click(l,a);turn(l,a,220);check(!open(l,a),"equalization delay");
  l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+42);
  click(l,a);turn(l,a,220);check(open(l,a),"sea gate releases flooded");
  click(l,a);turn(l,a,220);
  check(port.drain(50000,SIMULATE).getAmount()==27000&&port.drain(50000,EXECUTE).getAmount()==27000&&l.isEmptyBlock(p),"drain conserves volume");
  l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+42);
  click(l,b);turn(l,b,220);check(open(l,b),"dry station release");
  click(l,b);turn(l,b,220);
  port.fill(water,EXECUTE);
  var pump=p.below(2);
  var tank=pump.below();
  l.setBlockAndUpdate(tank,block("create:fluid_tank").defaultBlockState());
  l.setBlockAndUpdate(pump,block("create:mechanical_pump").defaultBlockState().setValue(BlockStateProperties.FACING,Direction.DOWN));
  l.setBlockAndUpdate(pump.east(),block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Y));
  l.setBlockAndUpdate(tank.east(),block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP));
  var machine=(com.simibubi.create.content.fluids.pump.PumpBlockEntity)l.getBlockEntity(pump);
  var output=l.getCapability(Capabilities.FluidHandler.BLOCK,tank,Direction.UP);
  for(int i=0;i<100;i++){
   l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+1);
   turn(l,pump.east(),1);
   ((com.simibubi.create.foundation.blockEntity.SmartBlockEntity)l.getBlockEntity(tank)).tick();
   machine.tick();
   if(i==4)machine.updatePressureChange();
  }
  int stored=output.getFluidInTank(0).getAmount();
  System.out.println("PUMP rpm="+machine.getSpeed()+" direction="+l.getBlockState(pump)+" mb="+stored);
  check(stored>0&&stored+port.getFluidInTank(0).getAmount()==27000,"Create mechanical pump to tank conserves water");
  l.setBlockAndUpdate(pump,l.getBlockState(pump).setValue(BlockStateProperties.FACING,Direction.UP));
  machine=(com.simibubi.create.content.fluids.pump.PumpBlockEntity)l.getBlockEntity(pump);
  for(int i=0;i<200;i++){
   l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+1);
   turn(l,pump.east(),1);
   ((com.simibubi.create.foundation.blockEntity.SmartBlockEntity)l.getBlockEntity(tank)).tick();
   machine.tick();
   if(i==4)machine.updatePressureChange();
  }
  check(output.getFluidInTank(0).isEmpty()&&port.getFluidInTank(0).getAmount()==27000,"reversed Create pump refills the airlock");
  l.removeBlock(p.east(2),false);
  check(port.fill(water,SIMULATE)==0,"leak stops port");
  var q=p.above(15);
  for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
   l.setBlockAndUpdate(q.offset(x,-1,z),Blocks.IRON_BLOCK.defaultBlockState());
   l.setBlockAndUpdate(q.offset(x,5,z),Blocks.GLASS.defaultBlockState());
  }
  for(int x:new int[]{-3,3})for(int z=-2;z<=2;z++)for(int y=0;y<5;y++)
   l.setBlockAndUpdate(q.offset(x,y,z),Blocks.IRON_BLOCK.defaultBlockState());
  var ocean=q.south(3);var hangar=q.north(3);
  build(l,ocean,"cargo_gate");build(l,hangar,"cargo_gate");
  l.setBlockAndUpdate(q.below(),block("bellwake:airlock_drain").defaultBlockState());
  var cargo=l.getCapability(Capabilities.FluidHandler.BLOCK,q.below(),Direction.DOWN);
  check(cargo.getTankCapacity(0)==125000,"cargo lock capacity");
  click(l,ocean);click(l,hangar);turn(l,ocean,240);turn(l,hangar,240);
  check(open(l,ocean)&&!open(l,hangar)&&cargo.fill(water,EXECUTE)==0,"cargo lock mutual exclusion");
  click(l,ocean);turn(l,ocean,240);
  check(cargo.fill(new FluidStack(Fluids.WATER,24999),EXECUTE)==24999&&l.isEmptyBlock(q),"cargo partial buffer");
  check(cargo.fill(new FluidStack(Fluids.WATER,120000),EXECUTE)==100001&&l.getBlockState(q.offset(2,4,2)).is(Blocks.WATER),"cargo flood five complete layers");
  l.setBlockAndUpdate(ocean.south(),Blocks.WATER.defaultBlockState());
  l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+42);
  click(l,ocean);turn(l,ocean,240);check(open(l,ocean),"cargo releases flooded");
  click(l,ocean);turn(l,ocean,240);
  check(cargo.drain(150000,EXECUTE).getAmount()==125000&&l.isEmptyBlock(q.offset(-2,0,-2)),"cargo lock drains 125 buckets");
 }
}
