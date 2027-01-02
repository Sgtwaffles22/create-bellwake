package suitcheckmod;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.transmission.SplitShaftBlockEntity;

import java.util.*;
import com.simibubi.create.content.processing.sequenced.*;
import com.simibubi.create.content.processing.basin.*;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.kinetics.crafter.*;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler.GroupedItems;
import net.createmod.catnip.math.Pointing;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import java.nio.file.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckPieces;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.*;
import net.minecraft.server.level.*;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.tags.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.armor.*;
import bellwake.*;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.core.particles.ColorParticleOption;

@net.neoforged.fml.common.Mod("belltest")
public class Check {
 public static void run() throws Exception {
  net.minecraft.SharedConstants.tryDetectVersion();
  Bootstrap.bootStrap();
  Bootstrap.validate();
  net.neoforged.neoforge.server.loading.ServerModLoader.load();
  NeoForge.EVENT_BUS.addListener(Check::start);
  var save=LevelStorageSource.createDefault(Files.createTempDirectory(Path.of("."),"world")).createAccess("test");
  var packs=ServerPacksSource.createPackRepository(save);
  var tests=List.of(new TestFunction("probe","probe","probe",20,0,true,h->h.succeed()));
  MinecraftServer.spin(t->GameTestServer.create(t,save,packs,tests,BlockPos.ZERO));
 }
 static void start(ServerStartedEvent e){
  try{tests(e.getServer().overworld());System.out.println("SUIT TESTS PASSED");System.exit(0);}
  catch(Throwable t){t.printStackTrace();System.exit(1);}
 }
 static class Diver extends FakePlayer {
  boolean wet=true;
  int warnings;
  final List<Integer> glassEvents=new ArrayList<>();
  final List<Float> glassLevels=new ArrayList<>();
  @Override public void playNotifySound(net.minecraft.sounds.SoundEvent event,net.minecraft.sounds.SoundSource src,float vol,float pitch){
    if(event.getLocation().toString().startsWith("bellwake:pressure.glass_")){
      if(src!=net.minecraft.sounds.SoundSource.PLAYERS || vol<=0 || vol>1 || pitch!=1 || !BuiltInRegistries.SOUND_EVENT.containsKey(event.getLocation()))throw new AssertionError("glass signal");
      glassEvents.add(Integer.parseInt(event.getLocation().getPath().split("_")[1]));
      glassLevels.add(vol);
    }
    if(event.getLocation().toString().equals("bellwake:rescue.blocked")){
      if(src!=net.minecraft.sounds.SoundSource.PLAYERS || vol<=0 || pitch<=0)throw new AssertionError("notification parameters");
      warnings++;
    }
  }
  Diver(ServerLevel l){super(l,new GameProfile(UUID.randomUUID(),"BellTest"));moveTo(32.5,90,32.5,0,0);}
  void submerge(boolean enable){
   wet=enable;
   for(int j=0;j<3;j++)level().setBlockAndUpdate(blockPosition().above(j),(enable?Blocks.WATER:Blocks.AIR).defaultBlockState());
   baseTick();
  }
 }
 static void ok(boolean valid,String what){if(!valid)throw new AssertionError(what);System.out.println("PASS "+what);}
 static ItemStack item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();}
 static void wear(net.minecraft.world.entity.player.Player p,String suit){
  for(String piece:List.of("helmet","chestplate","leggings","boots")){
   var stack=item("bellwake:"+suit+"_"+piece);
   var armor=(ArmorItem)stack.getItem();
   p.setItemSlot(armor.getEquipmentSlot(),stack);
  }
 }
 static ItemStack tank(net.minecraft.world.entity.player.Player p,int slot,String metal,int n){
  var stack=item("create:"+metal+"_backtank");
  stack.set(AllDataComponents.BACKTANK_AIR,n);
  p.getInventory().setItem(slot,stack);
  return stack;
 }
 static void ticks(net.minecraft.world.entity.player.Player p,int n){for(int j=0;j<n;j++)CommonHooks.onLivingBreathe(p,1,4);}
 static Diver ready(ServerLevel l,String suit){
  var p=new Diver(l);wear(p,suit);tank(p,8,"copper",55);return p;
 }
 static final List<String> TOOLS=List.of("bellwake:sonar","bellwake:hydraulic_claw","bellwake:repair_fork");
 static Diver equipped(ServerLevel l,String suit,String tool){
  var p=ready(l,suit);
  p.setItemInHand(InteractionHand.MAIN_HAND,item("bellwake:"+tool));
  return p;
 }
 // FakePlayer is permanently invulnerable. Capture the server's actual hurt calls
 // before that check, preserving the damage source and amounts for assertions.
 static final class PressureDiver extends Diver {
  final List<Float> hits=new ArrayList<>();
  boolean creative,spectator;
  PressureDiver(ServerLevel l,String suit){super(l);wear(this,suit);}
  void testDepth(int target){depth(target,true);}
  @Override public boolean isCreative(){return creative;}
  @Override public boolean isSpectator(){return spectator;}
  @Override public boolean hurt(DamageSource source,float amount){
   if(!source.is(ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.parse("bellwake:pressure"))) ||
      !source.is(DamageTypeTags.BYPASSES_ARMOR))
    throw new AssertionError("Expected armor-bypassing Bellwake pressure damage, got "+source);
   hits.add(amount);
   return true;
  }
  void depth(int blocks,boolean underwater){
   // A real water column, varied independently of sea level. The diver stays at one elevation.
   moveTo(46.5,37.25-getEyeHeight(),46.5,0,0);
   submerge(underwater);submerge(underwater);
   if(underwater){
    for(int i=0;i<=blocks;i++)level().setBlock(new BlockPos(46,37+i,46),Blocks.WATER.defaultBlockState(),2);
    level().setBlock(new BlockPos(46,38+blocks,46),Blocks.AIR.defaultBlockState(),2);
   }
   if((getEyeInFluidType()==NeoForgeMod.WATER_TYPE.value())!=underwater)
    throw new AssertionError("Failed to set up pressure test at "+blocks+" blocks, eye Y "+getEyeY());
  }
  void expose(int ticks){
   for(int i=0;i<ticks;i++){tickCount++;Pressure.tick(this);}
  }
 }
 static void shipColumns(ServerLevel l)throws Exception{
  var depth=Class.forName("bellwake.WaterColumn").getDeclaredMethod("depth",net.minecraft.world.entity.player.Player.class);
  depth.setAccessible(true);
  var diver=new PressureDiver(l,"breaker");
  var base=new BlockPos(-19,86,-52);
  var settings=new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
  for(String ship:List.of("salvage_tug","ocean_liner_waterline","survey_submarine","paddle_steamer","cable_layer")){
   var template=l.getStructureManager().get(ResourceLocation.parse("bellwake:large/"+ship)).orElseThrow();
   var size=template.getSize();
   int w=size.getX(),len=size.getZ(),high=31;
   for(var a:BlockPos.betweenClosed(base.offset(-1,-1,-1),base.offset(w,high+1,len)))
    l.setBlock(a,(a.getY()==base.getY()-1?Blocks.STONE:a.getY()==base.getY()+high+1?Blocks.AIR:Blocks.WATER).defaultBlockState(),18);
   if(!template.placeInWorld(l,base,base,settings,l.random,18))throw new AssertionError(ship);
   var visited=new HashSet<BlockPos>();var todo=new ArrayDeque<BlockPos>();
   todo.add(base.above(high));var samples=new ArrayList<BlockPos>();
   while(!todo.isEmpty()){
    var a=todo.removeFirst();
    if(!visited.add(a)||!l.getFluidState(a).is(net.minecraft.tags.FluidTags.WATER))continue;
    if(l.getBlockState(a).is(Blocks.WATER)&&!l.getFluidState(a.above()).is(net.minecraft.tags.FluidTags.WATER)&&a.getY()<base.getY()+high-1)samples.add(a);
    for(var dir:Direction.values()){
     var b=a.relative(dir);
     if(b.getX()>=base.getX()-1&&b.getX()<=base.getX()+w&&b.getY()>=base.getY()&&b.getY()<=base.getY()+high&&b.getZ()>=base.getZ()-1&&b.getZ()<=base.getZ()+len&&!visited.contains(b))todo.addLast(b);
    }
   }
   Collections.shuffle(samples,new Random(197));
   int n=samples.size();long time=System.nanoTime();
   for(var a:samples.subList(0,n)){
    diver.moveTo(a.getX()+.5,a.getY()+.25-diver.getEyeHeight(),a.getZ()+.5,0,0);
    int actual=(int)depth.invoke(null,diver);
    if(actual!=base.getY()+high-a.getY())throw new AssertionError(ship+" "+a+" depth "+actual+" expected "+(base.getY()+high-a.getY()));
   }
   ok(n>20,ship+" connected water under "+n+" roof samples, us per query "+(System.nanoTime()-time)/1000/n);
  }
 }
 static void columns(ServerLevel l)throws Exception{
  var read=Pressure.class.getDeclaredMethod("read",net.minecraft.world.entity.player.Player.class,Diving.Suit.class);
  read.setAccessible(true);
  var d=new PressureDiver(l,"sounder");
  java.util.function.IntSupplier depth=()->{
   try{return ((Pressure)read.invoke(null,d,Diving.suit(d))).depth();}
   catch(Exception e){throw new RuntimeException(e);}
  };
  var water=Blocks.WATER.defaultBlockState();
  var roof=Blocks.IRON_BLOCK.defaultBlockState();
  // Lower compartment under a higher, independent pool on the other side of a chunk seam.
  var low=new BlockPos(31,-45,14);
  for(var a:BlockPos.betweenClosed(low.offset(-2,-4,-2),low.offset(5,9,2)))l.setBlock(a,roof,2);
  for(var a:BlockPos.betweenClosed(low.offset(-1,-2,-1),low.offset(0,4,1)))l.setBlock(a,water,2);
  for(int y=6;y<=147;y++)l.setBlock(low.above(y),water,2);
  l.setBlock(low.above(148),Blocks.AIR.defaultBlockState(),2);
  d.moveTo(31.5,-44.75-d.getEyeHeight(),14.5,0,0);d.submerge(true);d.submerge(true);
  ok(depth.getAsInt()==4,"low sealed pool reads 4 m under independent water rather than world depth "+depth.getAsInt());
  d.expose(40);ok(d.hits.isEmpty()&&d.glassEvents.isEmpty(),"sealed low pool safe");
  for(int y=-1;y<=147;y++)l.setBlock(low.offset(4,y,0),water,2);
  for(int i=1;i<=3;i++)l.setBlock(low.offset(i,-1,0),water,2);
  ok(depth.getAsInt()==147,"connected flooded deck across chunk seam through submerged opening "+depth.getAsInt());
  d.expose(20);ok(d.hits.equals(List.of(6f))&&d.glassEvents.equals(List.of(6)),"connected wreck damage and visor cracks");
  for(var a:BlockPos.betweenClosed(low.offset(-1,4,-1),low.offset(0,4,1)))l.setBlock(a,Blocks.CAVE_AIR.defaultBlockState(),2);
  ok(depth.getAsInt()==147,"air trapped under deck leaves connected diver under pressure");
  l.setBlock(low.offset(2,-1,0),roof,2);
  ok(depth.getAsInt()==3,"closing breach separates column "+depth.getAsInt());
  l.setBlock(low.offset(2,-1,0),Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true),2);
  ok(depth.getAsInt()==147,"waterlogged grate maintains connection");
  d.submerge(false);d.submerge(false);
  ok(depth.getAsInt()==0,"dry eyes at same height");
  l.setBlock(d.blockPosition(),water,2);
  l.setBlock(d.blockPosition().above(),water,2);
  d.baseTick();d.baseTick();
  ok(d.getEyeInFluidType()!=NeoForgeMod.WATER_TYPE.value() && depth.getAsInt()>=147,"moon pool pressure begins with dry eyes");
  d.expose(20);
  ok(d.hits.equals(List.of(6f,6f)),"waist-deep diver takes crush damage");
  var above=new BlockPos(41,117,41);
  d.moveTo(41.5,117.55-d.getEyeHeight(),41.5,0,0);d.submerge(true);d.submerge(true);
  for(int i=0;i<=16;i++)l.setBlock(above.above(i),water,2);
  ok(depth.getAsInt()==16,"above sea level 16 m "+depth.getAsInt());
  l.setBlock(above.above(16),water.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,6),2);
  ok(depth.getAsInt()==15,"partial flowing surface rounds down "+depth.getAsInt());
  l.setBlock(above.above(16),water,2);
  l.setBlock(above.above(8),Blocks.BUBBLE_COLUMN.defaultBlockState(),2);
  ok(depth.getAsInt()==16,"bubble column");
  l.setBlock(above.above(6),Blocks.AIR.defaultBlockState(),2);
  ok(depth.getAsInt()==5,"air gap splits stacked water pools "+depth.getAsInt());
  l.setBlock(above.above(6),water,2);
  for(int i=17;i<l.getMaxBuildHeight()-117;i++)l.setBlock(above.above(i),water,2);
  ok(depth.getAsInt()==l.getMaxBuildHeight()-118,"world height clipped water");
 }
 static void pressureTests(ServerLevel l){
  record Rating(Diving.Suit suit,int normal,int extended){}
  for(var rating:List.of(new Rating(Diving.Suit.SOUNDER,105,600),new Rating(Diving.Suit.LINEMAN,115,1200),
                        new Rating(Diving.Suit.BREAKER,125,1800))){
   var suit=rating.suit();
   String name=suit.name().toLowerCase(Locale.ROOT);
   int limit=rating.normal();
   ok(Pressure.limit(suit,l.getMinBuildHeight())==limit && Pressure.limit(suit,-511)==limit &&
      Pressure.limit(suit,-512)==rating.extended() && Pressure.limit(suit,-2048)==rating.extended(),
      name+" pressure limits "+limit+" normal and "+rating.extended()+" extended starting at minimum Y -512");
   var p=new PressureDiver(l,name);
   var supply=tank(p,8,"copper",55);
   p.depth(limit,true);p.expose(40);
   ok(p.hits.isEmpty(),name+" pressure safe at rated eye depth");
   p.depth(limit+1,true);p.expose(19);
   ok(p.hits.isEmpty(),name+" pressure grace lasts through tick 19");
   p.expose(1);
   ok(p.hits.equals(List.of(2f)),name+" first armor-bypassing pressure hit costs 2 HP on tick 20");
   p.expose(19);
   ok(p.hits.size()==1,name+" pressure damage does not repeat before tick 40");
   p.expose(1);
   ok(p.hits.equals(List.of(2f,2f)) && BacktankUtil.getAir(supply)==55,
      name+" pressure repeats on tick 40 without consuming tank air");
  }
  var reset=new PressureDiver(l,"sounder");
  reset.depth(106,true);reset.expose(19);
  reset.depth(105,true);reset.expose(1);
  reset.depth(106,true);reset.expose(19);
  ok(reset.hits.isEmpty(),"Returning to safe depth resets pressure exposure");
  reset.depth(106,false);reset.expose(40);
  l.setBlockAndUpdate(reset.blockPosition(),Blocks.WATER.defaultBlockState());
  reset.baseTick();reset.baseTick();reset.expose(20);
  ok(reset.hits.isEmpty() && reset.isInWater() && reset.getEyeInFluidType()!=NeoForgeMod.WATER_TYPE.value(),
     "A shallow isolated puddle stays safe");
  reset.depth(106,true);reset.expose(19);
  ok(reset.hits.isEmpty(),"Dry compartment clears previous pressure exposure");
  reset.expose(1);
  ok(reset.hits.equals(List.of(2f)) && Oxygen.read(reset).air()==0,"Pressure damage applies without a tank");

  var gear=new PressureDiver(l,"sounder");
  gear.depth(106,true);gear.expose(19);
  wear(gear,"breaker");gear.expose(40);
  wear(gear,"sounder");gear.expose(19);
  ok(gear.hits.isEmpty(),"Changing to a higher-rated diving suit clears unsafe pressure exposure");
  gear.setItemSlot(EquipmentSlot.FEET,item("bellwake:breaker_boots"));gear.expose(40);
  gear.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);gear.expose(40);
  ok(gear.hits.size()==4,"Mismatched and incomplete suits take pressure damage");

  var immune=new PressureDiver(l,"sounder");
  immune.depth(106,true);immune.creative=true;immune.expose(40);
  immune.creative=false;immune.spectator=true;immune.expose(40);
  ok(immune.hits.isEmpty(),"Creative and spectator players receive no pressure damage");

  var deep=new PressureDiver(l,"lineman");
  for(var slot:EquipmentSlot.values())if(slot.isArmor())deep.setItemSlot(slot,ItemStack.EMPTY);
  deep.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING,1000));
  deep.depth(100,true);deep.expose(80);
  ok(deep.hits.isEmpty()&&Diving.suit(deep)==null&&Pressure.limit(null,-2032)==100,"Unprotected limit is 100 m with or without extended worlds");
  for(int depth:List.of(101,110,124,125)){
   deep.depth(depth,true);
   for(int i=0;i<20;i++){deep.tickCount++;NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(deep));}
  }
  ok(deep.hits.equals(List.of(2f,4f,4f,6f)),"Server tick applies pressure tiers at 10% and 25% over the suit limit");
 }
 static final class Observer extends ServerGamePacketListenerImpl {
  final List<ClientboundLevelParticlesPacket> clouds=new ArrayList<>();
  Observer(ServerLevel level,ServerPlayer who){
   super(level.getServer(),new Connection(PacketFlow.SERVERBOUND),who,CommonListenerCookie.createInitial(who.getGameProfile(),false));
  }
  @Override public void send(Packet<?> packet){
   if(packet instanceof ClientboundLevelParticlesPacket cloud && cloud.getParticle() instanceof ColorParticleOption opt
     && Set.of("bellwake:silt","bellwake:landing_silt").contains(BuiltInRegistries.PARTICLE_TYPE.getKey(opt.getType()).toString())){
    var buffer=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),player.registryAccess());
    try {
     ClientboundLevelParticlesPacket.STREAM_CODEC.encode(buffer,cloud);
     clouds.add(ClientboundLevelParticlesPacket.STREAM_CODEC.decode(buffer));
    } finally {buffer.release();}
   }
  }
 }
 static void walk(Diver p,double start,int ticks,double step){
  for(int i=0;i<ticks;i++){
   p.setPos(start+i*step,90,32.5);
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
  }
 }
 static void particles(ServerLevel level){
  for(String id:List.of("exhale","silt"))
   ok(BuiltInRegistries.PARTICLE_TYPE.containsKey(ResourceLocation.parse("bellwake:"+id)),id+" particle registered");
  var viewer=new Diver(level);
  var receiver=new Observer(level,viewer);
  viewer.connection=receiver;
  var clouds=receiver.clouds;
  var origin=new BlockPos(32,90,32);
  var floor=origin.below();
  for(int i=-1;i<=4;i++){
   level.setBlockAndUpdate(floor.east(i),Blocks.SAND.defaultBlockState());
   for(int y=0;y<3;y++)level.setBlockAndUpdate(origin.east(i).above(y),Blocks.WATER.defaultBlockState());
  }
  level.players().add(viewer);
  try{

   for(String suit:List.of("sounder","lineman","breaker")){
    int maximum=suit.equals("sounder")?32:suit.equals("lineman")?40:52;
    for(int n:List.of(2,10)){
     var diver=ready(level,suit);diver.submerge(true);diver.submerge(true);
     diver.yBodyRot=0;diver.setShiftKeyDown(true);diver.setSwimming(n==2);
     clouds.clear();
     for(int i=n;i>=0;i--){
      diver.setPos(32.5,90+.8*i/n,32.5);diver.setOnGround(i==0);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(diver));
      if(i>0&&!clouds.isEmpty())throw new AssertionError("plume during descent");
     }
     walk(diver,32.5,35,0);
     ok(clouds.size()==2&&clouds.stream().allMatch(c->
       BuiltInRegistries.PARTICLE_TYPE.getKey(c.getParticle().getType()).getPath().equals("landing_silt")
       && !c.isOverrideLimiter()&&Math.abs(c.getY()-90.12)<.001&&
        (n==2?c.getCount()==maximum:c.getCount()<maximum&&c.getCount()>maximum*.7))
       && Math.abs(Math.abs(clouds.getFirst().getX()-clouds.getLast().getX())-.29)<.001,
       suit+" landing plume both boots once, "+n+" tick descent: "+clouds.stream().mapToInt(c->c.getCount()).sum());
    }
   }
   for(int mode=0;mode<5;mode++){
    var diver=ready(level,"breaker");diver.submerge(true);diver.submerge(true);diver.yBodyRot=0;
    if(mode==0)diver.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
    if(mode==1)diver.getAbilities().flying=true;
    if(mode==2)diver.setSilent(true);
    level.setBlockAndUpdate(floor.east(),(mode==3?Blocks.WATER:Blocks.STONE).defaultBlockState());
    clouds.clear();
    for(double h:new double[]{mode==4?.1:.6,0}){
      diver.setPos(33,90+h,32.5);diver.setOnGround(h==0);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(diver));
    }
    if(mode==2)ok(clouds.size()==2&&clouds.getFirst().getCount()!=clouds.getLast().getCount()
        && ((ColorParticleOption)clouds.getFirst().getParticle()).getRed()!=((ColorParticleOption)clouds.getLast().getParticle()).getRed(),
        "landing plume per foot density & color on mixed floor even when silent");
    else ok(clouds.size()==(mode==3?1:0),"landing plume "+List.of("unsealed","flying","silent","ledge","tiny bob").get(mode));
   }
   level.setBlockAndUpdate(floor.east(),Blocks.SAND.defaultBlockState());clouds.clear();
   for(String suit:List.of("sounder","breaker","lineman")){
    var w=ready(level,suit);w.submerge(true);w.submerge(true);w.setOnGround(true);w.yBodyRot=0;
    clouds.clear();walk(w,32,40,.06);
    int expected=suit.equals("sounder")?6:suit.equals("breaker")?12:8;
    ok(clouds.size()==2 && clouds.get(0).getCount()==expected && clouds.get(1).getCount()==expected
     && !clouds.get(0).isOverrideLimiter(),suit+" sends two sand plumes of "+expected+" via the vanilla packet codec");
    var color=(ColorParticleOption)clouds.getFirst().getParticle();
    ok(color.getRed()>color.getBlue() && color.getAlpha()==1 && Math.abs(clouds.getFirst().getY()-90.15)<.01,
     suit+" sand tint and height");
    double phase1=(clouds.get(0).getX()-32)/.06;
    double phase2=(clouds.get(1).getX()-32)/.06;
    double interval=(clouds.get(1).getX()-clouds.get(0).getX());
    double stride=suit.equals("sounder")?1.11:suit.equals("breaker")?.97:1.04;
    // The two boots are offset by 0.145 blocks in opposite directions.
    ok(Math.abs(interval+.29-stride)<.06001 && Math.abs(phase1-Math.round(phase1))>.3 && Math.abs(phase2-Math.round(phase2))>.3,
     suit+" alternating boot offsets");
    clouds.clear();walk(w,34.34,50,0);
    w.setOnGround(false);walk(w,34.34,30,-.06);
    w.setOnGround(true);w.setSwimming(true);walk(w,32.54,30,.06);
    ok(clouds.isEmpty(),suit+" no sediment while stopped, off ground or swimming");
    w.setSwimming(false);w.setShiftKeyDown(true);walk(w,32.54,21,.06);
    ok(clouds.size()==1 && clouds.getFirst().getCount()==expected/2,suit+" sneaking halves sediment");
    clouds.clear();w.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);walk(w,33.4,18,.06);
    ok(clouds.isEmpty(),suit+" no sediment when unsealed");
   }
   var w=ready(level,"breaker");w.submerge(true);w.submerge(true);w.setOnGround(true);
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.STONE.defaultBlockState());
   walk(w,32,18,.06);
   ok(clouds.size()==1 && clouds.getFirst().getCount()==5,"rock releases a lighter cloud than sand");
   clouds.clear();
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.RED_SAND.defaultBlockState());
   walk(w,33.08,17,.06);
   var red=(ColorParticleOption)clouds.getFirst().getParticle();
   ok(red.getRed()>2*red.getBlue(),"red sand sends a different color");
   clouds.clear();
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.WATER.defaultBlockState());
   walk(w,34.1,25,.06);
   ok(clouds.isEmpty(),"no sediment over a drop even with the ground flag set");
   w.submerge(false);w.submerge(false);walk(w,35.3,25,-.06);
   ok(clouds.isEmpty(),"no sediment on land");
  } finally {level.players().remove(viewer);}
 }
 static void mechanical(ServerLevel level,String target,int width,String...grid)throws Exception{
  var recipe=(MechanicalCraftingRecipe)level.getRecipeManager().byKey(ResourceLocation.parse("bellwake:"+target)).orElseThrow().value();
  var stacks=Arrays.stream(grid).map(id->id.isEmpty()?ItemStack.EMPTY:item(id)).toList();
  var parts=stacks.stream().map(x->new GroupedItems(x.copy())).toList();
  GroupedItems last;
  if(width==3){
   parts.get(1).mergeOnto(parts.get(4),Pointing.DOWN);
   parts.get(3).mergeOnto(parts.get(4),Pointing.RIGHT);
   parts.get(5).mergeOnto(parts.get(4),Pointing.LEFT);
   last=parts.get(7);
   parts.get(4).mergeOnto(last,Pointing.DOWN);
  }else{
   for(int y=0;y<6;y+=2)parts.get(y).mergeOnto(parts.get(y+1),Pointing.RIGHT);
   parts.get(1).mergeOnto(parts.get(3),Pointing.DOWN);
   last=parts.get(5);
   parts.get(3).mergeOnto(last,Pointing.DOWN);
  }
  last.calcStats();
  var input=MechanicalCraftingInput.of(last);
  var built=RecipeGridHandler.tryToApplyRecipe(level,last);
  ok(ItemStack.matches(built,item("bellwake:"+target)),target+" routed Crafter grid makes "+built);
  ok(recipe.matches(input,level)&&ItemStack.matches(recipe.assemble(input,level.registryAccess()),item("bellwake:"+target)),target+" Mechanical Crafters give expected output");
  var regular=CraftingInput.of(width,grid.length/width,stacks);
  ok(!recipe.matches(regular,level)&&level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,regular,level).isEmpty(),target+" manual crafting rejected");
 }
 static void manufacture(ServerLevel l)throws Exception{
  var manager=l.getRecipeManager();
  mechanical(l,"dredgeback_call",3,"","create:steam_whistle","","create:brass_sheet","bellwake:reinforced_seal","create:brass_sheet","","create:fluid_pipe","");
  mechanical(l,"bell_floodlights",3,"","bellwake:pressure_glass","","bellwake:helmet_lamp","create:brass_sheet","bellwake:helmet_lamp","","create:electron_tube","");
  mechanical(l,"bell_sonar",3,"","create:electron_tube","","create:brass_sheet","bellwake:sonar","create:brass_sheet","","create:precision_mechanism","");
  mechanical(l,"bell_locker",3,"","bellwake:reinforced_seal","","create:sturdy_sheet","minecraft:barrel","create:sturdy_sheet","","bellwake:reinforced_plate","");
  mechanical(l,"bell_umbilical",3,"","create:fluid_pipe","","bellwake:reinforced_seal","create:hose_pulley","bellwake:reinforced_seal","","create:mechanical_pump","");
  mechanical(l,"bell_claw",3,"","create:rope_pulley","","create:iron_sheet","create:deployer","create:iron_sheet","","create:brass_hand","");
  mechanical(l,"bell_legs",3,"","create:mechanical_pump","","create:mechanical_piston","create:fluid_pipe","create:mechanical_piston","","bellwake:reinforced_plate","");
  mechanical(l,"bell_blackout",3,"","create:electron_tube","","minecraft:redstone_torch","bellwake:helmet_lamp","minecraft:redstone_torch","","create:brass_sheet","");
  mechanical(l,"bell_instruments",3,"","create:speedometer","","create:electron_tube","create:precision_mechanism","create:electron_tube","","create:brass_casing","");
  mechanical(l,"bell_ballast",3,"","create:mechanical_pump","","create:fluid_tank","create:precision_mechanism","create:fluid_tank","","bellwake:reinforced_plate","");
  mechanical(l,"bell_winch",3,"","create:rope_pulley","","bellwake:pressure_glass","create:copper_backtank","bellwake:pressure_glass","","bellwake:reinforced_plate","");
  mechanical(l,"helmet_lamp",3,"","create:brass_sheet","","create:andesite_alloy","bellwake:pressure_glass","create:andesite_alloy","","create:electron_tube","");
  mechanical(l,"twin_tank_frame",2,"create:brass_sheet","create:brass_sheet","create:fluid_tank","create:fluid_tank","create:sturdy_sheet","create:sturdy_sheet");
  var pos=new BlockPos(44,100,45);
  l.setBlockAndUpdate(pos,com.simibubi.create.AllBlocks.BASIN.get().defaultBlockState());
  var basin=(BasinBlockEntity)l.getBlockEntity(pos);
  basin.initialize();
  var mixing=manager.byKey(ResourceLocation.parse("bellwake:reinforced_seal")).orElseThrow().value();
  var inv=basin.getInputInventory();
  inv.setStackInSlot(0,item("minecraft:dried_kelp"));
  inv.setStackInSlot(1,item("minecraft:slime_ball"));
  ok(!BasinRecipe.match(basin,mixing),"seal batch requires metal");
  inv.setStackInSlot(2,item("create:iron_sheet"));
  ok(mixing instanceof com.simibubi.create.content.kinetics.mixer.MixingRecipe && BasinRecipe.match(basin,mixing)&&BasinRecipe.apply(basin,mixing),"cold mixer basin matches and consumes recipe");
  var seals=basin.getOutputInventory().getStackInSlot(0);
  ok(seals.is(item("bellwake:reinforced_seal").getItem())&&seals.getCount()==4,"one batch yields four seals");
  l.removeBlock(pos,false);
  var glass=item("create:framed_glass");
  var pressing=manager.byKey(ResourceLocation.parse("bellwake:pressure_glass")).orElseThrow().value();
  ok(pressing instanceof PressingRecipe pr && pr.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(glass),l) &&
     ItemStack.matches(RecipeApplier.applyRecipeOn(l,glass,pr,true).getFirst(),item("bellwake:pressure_glass")),"Press produces pressure glass");
  var state=com.simibubi.create.AllBlocks.DEPLOYER.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.DOWN);
  l.setBlockAndUpdate(pos,state);
  var deployer=(com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity)l.getBlockEntity(pos);
  deployer.initialize();
  var arm=deployer.getPlayer();
  l.setBlockAndUpdate(pos.below(2),com.simibubi.create.AllBlocks.DEPOT.get().defaultBlockState());
  var depot=(com.simibubi.create.content.logistics.depot.DepotBlockEntity)l.getBlockEntity(pos.below(2));
  depot.initialize();
  var handler=depot.getBehaviour(com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TYPE);
  var surface=depot.getBehaviour(com.simibubi.create.content.logistics.depot.DepotBehaviour.TYPE);
  for(String name:List.of("breaker_helmet","emergency_ascent")){
   boolean helmet=name.startsWith("breaker");
   var seq=(SequencedAssemblyRecipe)manager.byKey(ResourceLocation.parse("bellwake:"+name)).orElseThrow().value();
   var work=item(helmet?"minecraft:iron_helmet":"bellwake:twin_tank_frame");
   var steps=helmet?List.of("bellwake:abyssal_plate","minecraft:piston","bellwake:reinforced_seal","bellwake:helmet_lamp"):List.of("create:mechanical_pump","create:propeller","create:precision_mechanism");
   ok(seq.getLoops()==1 && seq.getSequence().size()==steps.size()+1 && seq.getOutputChance()==1f,name+" single guaranteed pass");
   float progress=0;
   for(var component:steps){
    arm.setItemInHand(InteractionHand.MAIN_HAND,item("minecraft:paper"));
    ok(deployer.getRecipe(work)==null,name+" rejects wrong part before "+component);
    arm.setItemInHand(InteractionHand.MAIN_HAND,item(component));
    var found=deployer.getRecipe(work);
    ok(found!=null,name+" deploys "+component);
    var transported=new com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack(work.copy());
    surface.setCenteredHeldItem(transported);
    com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks.activate(transported,handler,deployer,found.value());
    ok(arm.getMainHandItem().isEmpty(),name+" consumed "+component);
    var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
    try{ItemStack.STREAM_CODEC.encode(buf,depot.getHeldItem());work=ItemStack.STREAM_CODEC.decode(buf);}finally{buf.release();}
    ok(work.is(item("bellwake:incomplete_"+name).getItem()),"intermediate item survives sync");
    float now=((SequencedAssemblyItem)work.getItem()).getProgress(work);
    ok(now>progress && now<1,name+" progress after "+component+" is "+now);
    progress=now;
   }
   var press=SequencedAssemblyRecipe.getRecipe(l,work,com.simibubi.create.AllRecipeTypes.PRESSING.getType(),PressingRecipe.class).orElseThrow();
   var result=RecipeApplier.applyRecipeOn(l,work,press.value(),true);
   ok(result.size()==1&&ItemStack.matches(result.getFirst(),item("bellwake:"+name)),name+" final press yields one clean, complete item");
   ok(helmet || BacktankUtil.getAir(result.getFirst())==0,"no free rescue charge");
  }
  l.removeBlock(pos,false);l.removeBlock(pos.below(2),false);
  for(var previous:List.of(List.of("minecraft:iron_helmet","bellwake:abyssal_plate","create:andesite_alloy","minecraft:piston","minecraft:glass","","","",""),List.of("create:brass_sheet","create:precision_mechanism","create:brass_sheet","create:fluid_tank","create:mechanical_pump","create:fluid_tank","create:sturdy_sheet","create:propeller","create:sturdy_sheet"))){
   var grid=previous.stream().map(x->x.isEmpty()?ItemStack.EMPTY:item(x)).toList();
   ok(manager.getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,grid),l).isEmpty(),"no retired table shortcut "+previous.get(0));
  }
 }
 static void damageGlass(Diver d,int stage){
   net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,d.getItemBySlot(EquipmentSlot.HEAD),t->t.putInt("bellwake:visor_cracks",stage));
 }
 static void leaks(ServerLevel l){
   for(String name:List.of("sounder","breaker","lineman")){
     var d=new PressureDiver(l,name);
     d.depth(15,true);
     var first=tank(d,8,"copper",1);
     var second=tank(d,40,"netherite",419);
     for(int i=0;i<=6;i++){
       damageGlass(d,i);
       first.set(AllDataComponents.BACKTANK_AIR,1);second.set(AllDataComponents.BACKTANK_AIR,419);
       var o=Oxygen.read(d);
       int seconds=(420*6+5+i)/(6+i);
       ok(o.air()==420&&o.cracks()==i&&o.display().equals(String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60)),name+" estimated air stage "+i);
       int countdown=(120+5+i)/(6+i);
       ticks(d,countdown-1);ok(BacktankUtil.getAir(first)==1,name+" stable until due stage "+i);
       ticks(d,1);ok(BacktankUtil.getAir(first)==0&&BacktankUtil.getAir(second)==419,name+" one unit at threshold "+i);
       ticks(d,120-countdown);
       ok(Oxygen.read(d).air()==420-6-i,name+" correct mixed tank consumption stage "+i);
     }
     int before=Oxygen.read(d).air();
     d.creative=true;ticks(d,40);d.creative=false;
     d.spectator=true;ticks(d,40);d.spectator=false;
     d.depth(15,false);ticks(d,40);
     ok(Oxygen.read(d).air()==before,name+" no drain Creative, spectator or dry");
     d.depth(15,true);
     var feet=d.getItemBySlot(EquipmentSlot.FEET); d.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);ticks(d,40);d.setItemSlot(EquipmentSlot.FEET,feet);
     ok(Oxygen.read(d).air()==before,name+" unsealed no drain");
     d.getPersistentData().remove("bellwake.breath");d.getPersistentData().remove("bellwake.fraction");
     ticks(d,5);damageGlass(d,0);ticks(d,9);ok(Oxygen.read(d).air()==before,name+" repair immediately restores base rate");
     ticks(d,1);ok(Oxygen.read(d).air()==before-1,name+" partial progress preserved");
   }
 }
 static int cracks(ItemStack h){
  return h.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("bellwake:visor_cracks");
 }
 static void goggles(ServerLevel l){
  var pos=new BlockPos(44,100,45);
  var state=com.simibubi.create.AllBlocks.DEPLOYER.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,Direction.DOWN);
  l.setBlockAndUpdate(pos,state);
  var deployer=(com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity)l.getBlockEntity(pos);
  deployer.initialize();
  var arm=deployer.getPlayer();
  l.setBlockAndUpdate(pos.below(2),com.simibubi.create.AllBlocks.DEPOT.get().defaultBlockState());
  var depot=(com.simibubi.create.content.logistics.depot.DepotBlockEntity)l.getBlockEntity(pos.below(2));
  depot.initialize();
  var handler=depot.getBehaviour(com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TYPE);
  var surface=depot.getBehaviour(com.simibubi.create.content.logistics.depot.DepotBehaviour.TYPE);
  var goggles=item("create:goggles");
  var diver=new Diver(l);
  diver.setItemSlot(EquipmentSlot.HEAD,goggles);
  ok(com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(diver),"Vanilla Create goggles work");
  for(String suit:List.of("breaker","sounder","lineman")){
   wear(diver,suit);diver.tickCount+=10;
   ok(!com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(diver),suit+" unmodified helmet");
   var helmet=diver.getItemBySlot(EquipmentSlot.HEAD);
   helmet.setDamageValue(14);
   helmet.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Salvage captain"));
   helmet.enchant(l.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING),2);
   ok(Headlamps.toggle(diver),suit+" lamp on");
   var before=helmet.copy();
   arm.setItemInHand(InteractionHand.MAIN_HAND,item("minecraft:paper"));
   ok(deployer.getRecipe(helmet)==null,suit+" requires goggles");
   arm.setItemInHand(InteractionHand.MAIN_HAND,goggles.copy());
   ok(deployer.getRecipe(diver.getItemBySlot(EquipmentSlot.CHEST))==null,suit+" chest excluded");
   var holder=deployer.getRecipe(helmet);
   ok(holder!=null && holder.value() instanceof com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe recipe && !recipe.shouldKeepHeldItem(),suit+" Deployer matches and uses goggles");
   var output=com.simibubi.create.foundation.recipe.RecipeApplier.applyRecipeOn(l,helmet.copy(),holder.value(),true);
   ok(output.size()==1 && ItemStack.matches(helmet,before),suit+" recipe lookup does not mutate original");
   var fitted=output.getFirst();
   var transported=new com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack(helmet.copy());
   surface.setCenteredHeldItem(transported);
   com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks.activate(transported,handler,deployer,holder.value());
   ok(arm.getMainHandItem().isEmpty(),suit+" activation consumes goggles");
   ok(ItemStack.matches(depot.getHeldItem(),fitted),suit+" actual Create depot returns matching upgraded helmet");
   arm.setItemInHand(InteractionHand.MAIN_HAND,goggles.copy());
   ok(deployer.getRecipe(fitted)==null,suit+" second installation rejected");
   var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
   try{ItemStack.STREAM_CODEC.encode(buf,fitted);fitted=ItemStack.STREAM_CODEC.decode(buf);}finally{buf.release();}
   diver.setItemSlot(EquipmentSlot.HEAD,fitted);
   ok(com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(diver) && Headlamps.lit(diver) && Diving.suit(diver)!=null,suit+" goggles, lamp, seal active after sync");
   net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,before,t->t.putBoolean("bellwake:engineers_goggles",true));
   ok(ItemStack.matches(before,fitted),suit+" preserves damage name enchantments and lamp");
   var d=new PressureDiver(l,suit);
   var h=fitted.copy();
   d.setItemSlot(EquipmentSlot.HEAD,h);
   int rating=Pressure.limit(Diving.suit(d),l.getMinBuildHeight());
   d.depth(rating,true);d.expose(3);
   ok(cracks(h)==0,suit+" rating is safe");
   d.depth(rating+1,true);d.spectator=true;d.expose(1);
   ok(cracks(h)==0,suit+" no stress in spectator");
   d.spectator=false;
   var feet=d.getItemBySlot(EquipmentSlot.FEET);
   d.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);d.expose(1);
   ok(cracks(h)==0,suit+" no fresh cracks without seal");
   d.setItemSlot(EquipmentSlot.FEET,feet);
   d.depth(rating+1,false);d.expose(1);
   ok(cracks(h)==0,suit+" dry depth safe");
   ok(d.glassEvents.isEmpty(),suit+" no fracture sound at rating, in spectator, unsealed or dry");
   d.depth(rating+1,true);d.expose(1);
   ok(d.glassEvents.equals(List.of(1)),suit+" first crack reported to wearer");
   ok(cracks(h)==1,suit+" first crack at one meter over");
   d.creative=true;
   for(int stage=2;stage<=6;stage++){
     int depth=rating+((stage-1)*rating+19)/20;
     d.testDepth(depth-1);d.expose(1);ok(cracks(h)==stage-1,suit+" below stage "+stage);
     d.testDepth(depth);d.expose(1);ok(cracks(h)==stage,suit+" reached stage "+stage);
   }
   ok(d.glassEvents.equals(List.of(1,2,3,4,5,6)),suit+" all six distinct glass notifications in order");
   for(int n=1;n<6;n++)ok(d.glassLevels.get(n)>d.glassLevels.get(n-1),suit+" glass volume increases "+n);
   d.testDepth(rating*2);d.expose(25);
   ok(cracks(h)==6&&d.hits.isEmpty(),suit+" capped cracks in creative without health damage");
   d.depth(5,true);d.expose(4);d.depth(0,false);d.expose(1);
   ok(cracks(h)==6,suit+" persists after surfacing");
   d.setItemSlot(EquipmentSlot.HEAD,helmet.copy());d.expose(1);
   ok(cracks(d.getItemBySlot(EquipmentSlot.HEAD))==0,suit+" swapping to intact glass");
   var damaged=ItemStack.parse(l.registryAccess(),h.save(l.registryAccess())).orElseThrow();
   ok(cracks(damaged)==6&&ItemStack.matches(h,damaged),suit+" persist on disk");
   var net=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
   try{ItemStack.STREAM_CODEC.encode(net,damaged);damaged=ItemStack.STREAM_CODEC.decode(net);}finally{net.release();}
   ok(cracks(damaged)==6&&ItemStack.matches(h,damaged),suit+" persists after network sync");
   d.setItemSlot(EquipmentSlot.HEAD,damaged.copy());
   d.testDepth(rating+2);d.expose(50);
   ok(d.glassEvents.size()==6,suit+" no replay on resurfacing, swapping, syncing or revisiting depth");
   arm.setItemInHand(InteractionHand.MAIN_HAND,item("minecraft:glass"));
   ok(deployer.getRecipe(damaged)==null,suit+" reject ordinary glass");
   arm.setItemInHand(InteractionHand.MAIN_HAND,item("bellwake:pressure_glass").copyWithCount(2));
   ok(deployer.getRecipe(helmet)==null&&deployer.getRecipe(fitted)==null,suit+" no wasted glass");
   var repair=deployer.getRecipe(damaged);
   ok(repair!=null&&cracks(damaged)==6,suit+" repair lookup preserves original");
   var visor=new com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack(damaged);
   surface.setCenteredHeldItem(visor);
   com.simibubi.create.content.kinetics.deployer.BeltDeployerCallbacks.activate(visor,handler,deployer,repair.value());
   ok(arm.getMainHandItem().getCount()==1,suit+" consumes one pressure glass");
   var fixed=depot.getHeldItem();
   ok(cracks(fixed)==0&&ItemStack.matches(fixed,before),suit+" repair clears only cracks, retaining goggles, name, lamp, wear, enchantments");
   ok(deployer.getRecipe(fixed)==null,suit+" no wasted repeated repairs");
   d.setItemSlot(EquipmentSlot.HEAD,fixed.copy());d.depth(rating+1,true);d.expose(1);
   ok(cracks(d.getItemBySlot(EquipmentSlot.HEAD))==1,suit+" new lens starts fresh");
   ok(d.glassEvents.equals(List.of(1,2,3,4,5,6,1)),suit+" freshly fitted lens audible again");
   d.testDepth(rating*2);d.expose(80);
   ok(d.glassEvents.equals(List.of(1,2,3,4,5,6,1,6)),suit+" one final crack for rapid descent and no looping");
   d.setSilent(true);d.setItemSlot(EquipmentSlot.HEAD,fixed.copy());d.expose(2);
   ok(d.glassEvents.size()==8&&cracks(d.getItemBySlot(EquipmentSlot.HEAD))==6,suit+" silent diver only gets visible cracks");
   diver.tickCount+=10;
   ok(Headlamps.toggle(diver) && !Headlamps.lit(diver) && com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(diver),suit+" lamp controls independent");
   diver.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
   ok(!com.simibubi.create.content.equipment.goggles.GogglesItem.isWearingGoggles(diver),suit+" removed helmet stops goggles");
  }
  l.removeBlock(pos,false);l.removeBlock(pos.below(2),false);
 }
 static void lampTests(ServerLevel l){
  var diver=new Diver(l);
  ok(!Headlamps.toggle(diver),"no switch without a diving helmet");
  diver.setItemSlot(EquipmentSlot.HEAD,item("minecraft:iron_helmet"));
  ok(!Headlamps.toggle(diver),"vanilla helmet unaffected");
  var tank=tank(diver,12,"copper",64);
  for(String name:List.of("sounder","breaker","lineman")){
   wear(diver,name);
   diver.tickCount+=5;
   diver.submerge(true);
   var helm=diver.getItemBySlot(EquipmentSlot.HEAD);
   var marker=net.minecraft.core.component.DataComponents.CUSTOM_DATA;
   net.minecraft.world.item.component.CustomData.update(marker,helm,t->t.putString("owner","test"));
   var original=helm.copy();
   ok(!Headlamps.lit(diver) && Headlamps.toggle(diver) && Headlamps.lit(diver),name+" lamp defaults off and switches on underwater");
   ok(!Headlamps.toggle(diver) && Headlamps.lit(diver),name+" duplicate packet suppressed");
   var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
   ItemStack synced;
   try{
    ItemStack.STREAM_CODEC.encode(buf,helm);
    synced=ItemStack.STREAM_CODEC.decode(buf);
   }finally{buf.release();}
   diver.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
   ok(!Headlamps.lit(diver),name+" removed lamp ceases to illuminate");
   diver.setItemSlot(EquipmentSlot.HEAD,synced);
   ok(Headlamps.lit(diver),name+" lamp survives item network round trip");
   diver.tickCount+=6;diver.submerge(false);
   ok(Headlamps.lit(diver) && Headlamps.toggle(diver) && !Headlamps.lit(diver),name+" dry compartment and switch off");
   ok(ItemStack.matches(original,synced),name+" other item data and durability preserved");
  }
  ok(BacktankUtil.getAir(tank)==64,"switching uses no Create air");
  diver.getInventory().clearContent();
  diver.setItemSlot(EquipmentSlot.HEAD,item("bellwake:lineman_helmet"));
  diver.tickCount+=5;
  ok(Headlamps.toggle(diver) && Headlamps.lit(diver),"helmet works independently without a tank");
 }
 static void creativeTabTests(ServerLevel l){
  var tabs=BuiltInRegistries.CREATIVE_MODE_TAB;
  var tab=tabs.get(ResourceLocation.parse("bellwake:equipment"));
  var params=new CreativeModeTab.ItemDisplayParameters(l.enabledFeatures(),false,l.registryAccess());
  ok(tab!=null && tab.getDisplayName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents title
   && title.getKey().equals("itemGroup.bellwake.equipment"),"Bellwake Creative tab registered with translatable title");
  tab.buildContents(params);
  ok(tab.shouldDisplay() && ItemStack.matches(tab.getIconItem(),item("bellwake:sounder_helmet")),"Creative tab visible with Sounder helmet icon");
  var gear=List.copyOf(tab.getDisplayItems());
  var expected=new ArrayList<String>();
  for(String suit:List.of("sounder","breaker","lineman"))
   for(String piece:List.of("helmet","chestplate","leggings","boots"))expected.add("bellwake:"+suit+"_"+piece);
  expected.addAll(TOOLS);
  expected.addAll(List.of("bellwake:pneumatic_drill","bellwake:ore_radar","bellwake:mob_radar"));
  expected.addAll(List.of("bellwake:reinforced_plate","bellwake:abyssal_plate","bellwake:pressure_glass","bellwake:reinforced_seal","bellwake:helmet_lamp","bellwake:twin_tank_frame"));
  expected.addAll(List.of("bellwake:dredgeback_spawn_egg","bellwake:inspection_module","bellwake:dredgeback_call","bellwake:emergency_ascent"));
  expected.add("bellwake:pressure_relay");
  expected.add("bellwake:bell_winch");
  expected.add("bellwake:crane_girder");
  expected.add("bellwake:swing_crane");
  expected.add("bellwake:docking_collar");
  expected.addAll(List.of("bellwake:docking_control_panel","bellwake:bilge_pump","bellwake:pressure_gauge","bellwake:emergency_beacon","bellwake:emergency_light","bellwake:emergency_shutter","bellwake:pressure_console","bellwake:emergency_repair_kit",
      "bellwake:reserve_flywheel","bellwake:black_box_reader",
      "bellwake:trench_sonar","bellwake:industrial_floodlight","bellwake:observation_window"));
  expected.addAll(List.of("bellwake:industrial_catwalk","bellwake:catwalk_railing","bellwake:catwalk_stairs","bellwake:catwalk_ladder","bellwake:girder_corner","bellwake:telescopic_crane_boom"));
  expected.addAll(List.of("bellwake:bell_floodlights","bellwake:bell_sonar","bellwake:bell_locker","bellwake:bell_ballast","bellwake:bell_umbilical","bellwake:bell_claw","bellwake:bell_legs","bellwake:bell_blackout","bellwake:bell_instruments"));
  expected.addAll(List.of("bellwake:hull_band","bellwake:station_charter","bellwake:breakaway_coupling","bellwake:black_box_tug","bellwake:black_box_liner","bellwake:black_box_survey","bellwake:black_box_cable","bellwake:black_box_paddle"));
  expected.add("bellwake:trench_chart");
  expected.addAll(List.of("bellwake:hydrophone","bellwake:sunken_freight","bellwake:hadal_alloy",
   "bellwake:hush_coil","bellwake:echo_lens","bellwake:hollowray_spawn_egg"));
  var metals=List.of("iron","rusted","ivory","ochre","verdigris");
  for(String finish:metals) expected.add("bellwake:"+finish+"_plating");
  for(String finish:metals)
   for(String profile:List.of("corner","overhang","slope","inverted_tri_corner","tri_corner","inner_tri_corner","inverted_inner_tri_corner","inverted_shallow_heel","inverted_shallow_toe","inverted_steep_heel","inverted_steep_toe","left_taper_heel","left_taper_toe","right_taper_heel","right_taper_toe","rounded_corner","shallow_heel","shallow_toe","steep_heel","steep_toe"))
    expected.add("bellwake:wreck_angle_"+finish+"_"+profile);
  expected.addAll(List.of("bellwake:deck_hatch","bellwake:pressure_gate","bellwake:hadal_vault","bellwake:cargo_gate","bellwake:airlock_drain"));
  ok(gear.stream().map(s->BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).toList().equals(expected)
   && gear.stream().allMatch(s->s.getCount()==1),"Creative tab has 186 entries in the expected order and grouped finishes");
  ok(gear.subList(0,27).stream().noneMatch(s->s.getItem() instanceof BlockItem)
    && gear.subList(27,52).stream().allMatch(s->s.getItem() instanceof BlockItem) && gear.subList(76,181).stream().allMatch(s->s.getItem() instanceof BlockItem)
    && gear.get(28).is(item("bellwake:pressure_relay").getItem()),"Block items contiguous with ascent first in row four");
  ok(tabs.keySet().stream().filter(k->k.getNamespace().equals("bellwake")).count()==1,"Exactly one Bellwake Creative tab");
  for(var stack:gear.subList(76,81)){
   var state=((BlockItem)stack.getItem()).getBlock().defaultBlockState();
   var pick=new ItemStack(Items.IRON_PICKAXE);
   var drops=Block.getDrops(state,l,BlockPos.ZERO.above(70),null,null,pick);
   ok(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && pick.isCorrectToolForDrops(state) &&
    drops.size()==1 && ItemStack.matches(stack,drops.getFirst()),
    BuiltInRegistries.ITEM.getKey(stack.getItem())+" can be salvaged intact with an iron pickaxe");
  }
  ok(gear.stream().allMatch(s->BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("bellwake")),
    "All Creative tab items belong to Bellwake");
  var reserve=gear.get(expected.indexOf("bellwake:emergency_ascent"));
  ok(BacktankUtil.getAir(reserve)>0 && BacktankUtil.getAir(reserve)==BacktankUtil.maxAir(reserve),
    "Emergency Ascent Module fully charged from Creative tab");
  for(int i=0;i<3;i++){
   var diver=new Diver(l);
   for(var stack:gear.subList(i*4,i*4+4))
    diver.setItemSlot(((ArmorItem)stack.getItem()).getEquipmentSlot(),stack.copy());
   var supply=item(i%2==0?"create:copper_backtank":"create:netherite_backtank");
   supply.set(AllDataComponents.BACKTANK_AIR,BacktankUtil.maxAir(supply));
   diver.getInventory().setItem(8,supply.copy());
   var initial=Oxygen.read(diver);
   diver.submerge(true);ticks(diver,20);
   ok(initial.sealed() && initial.level()==100 && Oxygen.read(diver).air()==initial.air()-1
    && BacktankUtil.getAir(supply)==initial.air(),expected.get(i*4)+" Creative equipment seals and draws air from a copied tank");
  }
  for(String suit:List.of("sounder","breaker","lineman")){
    var d=new PressureDiver(l,suit);
    d.depth(20,true);d.creative=true;
    ok(!InspectionModule.enabled(d),suit+" requires module");
    d.getInventory().setItem(20,gear.get(expected.indexOf("bellwake:inspection_module")).copy());
    ok(InspectionModule.enabled(d),suit+" inspection while carried");
    d.creative=false;
    ok(!InspectionModule.enabled(d),suit+" disabled in Survival");
    d.creative=true;d.spectator=true;
    ok(!InspectionModule.enabled(d),suit+" disabled for spectators");
    d.spectator=false;d.getInventory().setItem(20,ItemStack.EMPTY);
    ok(!InspectionModule.enabled(d),suit+" unequip restores lighting");
    d.getInventory().setItem(0,gear.get(expected.indexOf("bellwake:inspection_module")).copy());
    ok(InspectionModule.enabled(d),suit+" hotbar accepted");
    d.depth(20,false);
    ok(!InspectionModule.enabled(d),suit+" dry room disabled");
    d.depth(20,true);d.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);
    ok(!InspectionModule.enabled(d),suit+" requires seal");
  }
  var combat=tabs.get(ResourceLocation.parse("minecraft:combat"));
  var redstone=tabs.get(ResourceLocation.parse("minecraft:redstone_blocks"));
  combat.buildContents(params);redstone.buildContents(params);
  ok(gear.subList(0,12).stream().allMatch(s->combat.getDisplayItems().stream().anyMatch(v->ItemStack.matches(s,v)))
   && redstone.getDisplayItems().stream().anyMatch(v->ItemStack.matches(gear.get(28),v)),
   "Creative Combat and Redstone Blocks retain all previous Bellwake entries");
 }
 static void rescue(ServerLevel l)throws Exception{
  var stack=item("bellwake:emergency_ascent");
  var pos=new BlockPos(41,95,44);
  var block=((BlockItem)stack.getItem()).getBlock();
  var state=block.defaultBlockState();
  l.setBlockAndUpdate(pos,state);
  var who=ready(l,"breaker");
  block.setPlacedBy(l,pos,state,who,stack);
  var tile=(com.simibubi.create.content.equipment.armor.BacktankBlockEntity)l.getBlockEntity(pos);
  ok(tile!=null && tile.getAirLevel()==0 && tile.getType().isValid(state),"Placed module uses Create tank entity");
  var impact=com.simibubi.create.api.stress.BlockStressValues.getImpact(com.simibubi.create.AllBlocks.COPPER_BACKTANK.get());
  ok(impact>0 && tile.calculateStressApplied()==0,"Emergency module is passive, ordinary copper tank still uses "+impact+" SU per RPM");
  ok(state.getAnalogOutputSignal(l,pos)==0,"Empty comparator output");
  var ticker=state.getTicker(l,com.simibubi.create.AllBlockEntityTypes.BACKTANK.get());
  var clock=l.getServer().getWorldData().overworldData();
  long now=l.getGameTime();
  for(int i=0;i<40;i++){clock.setGameTime(now+i);ticker.tick(l,pos,state,tile);}
  ok(tile.getSpeed()==0 && tile.getAirLevel()==10,"Dry unpowered emergency module fills and has no rotation");
  var wet=state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,true);
  l.setBlockAndUpdate(pos,wet);
  for(int i=40;i<80;i++){clock.setGameTime(now+i);ticker.tick(l,pos,wet,tile);}
  ok(tile.getAirLevel()==10,"No passive underwater refill");
  clock.setGameTime(now);l.setBlockAndUpdate(pos,state);tile.setAirLevel(0);
  tile.tick(); for(int i=0;i<80;i++){tile.setSpeed(128);tile.tick();} System.out.println("speed "+tile.getSpeed()+" "+tile.getAirLevel());
  ok(tile.getAirLevel()>0,"Real Create shaft charging "+tile.getAirLevel());
  var partial=Block.getDrops(state,l,pos,tile,who,new ItemStack(Items.IRON_PICKAXE));
  ok(partial.size()==1 && partial.getFirst().is(stack.getItem()) && BacktankUtil.getAir(partial.getFirst())==tile.getAirLevel(),"Breaking retains partial charge");
  int partialReading=state.getAnalogOutputSignal(l,pos);
  ok(partialReading>0 && partialReading<15,"Charging comparator "+partialReading);
  tile.setAirLevel(BacktankUtil.maxAir(stack));
  var full=block.getCloneItemStack(l,pos,state);
  ok(full.is(stack.getItem()) && BacktankUtil.getAir(full)==BacktankUtil.maxAir(stack),"Pickup preserves full charge");
  ok(state.getAnalogOutputSignal(l,pos)==15,"Ready comparator output 15");
  who.setItemInHand(InteractionHand.MAIN_HAND,item("create:wrench"));who.setShiftKeyDown(true);
  var click=new UseOnContext(who,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false));
  var pick=((com.simibubi.create.content.equipment.wrench.IWrenchable)block).onSneakWrenched(state,click);
  ok(pick.consumesAction() && l.getBlockState(pos).isAir() &&
     who.getInventory().items.stream().filter(it->it.is(stack.getItem()) && BacktankUtil.getAir(it)==BacktankUtil.maxAir(it)).count()==1,
     "Create sneak wrench returns one fully charged reserve");
  var optional=item("create_sa:netherite_jetpack_chestplate");
  if(!optional.isEmpty()){
   var wearer=ready(l,"lineman");
   optional.set(AllDataComponents.BACKTANK_AIR,11);
   wearer.getInventory().setItem(11,optional);
   ok(Oxygen.read(wearer).air()==55,"Addon equipment in storage stays isolated");
   wearer.getInventory().setItem(11,ItemStack.EMPTY);
   wearer.setItemInHand(InteractionHand.OFF_HAND,optional);
   ok(Oxygen.read(wearer).air()==66 && BacktankUtil.getAllWithAir(wearer).size()==2,"Create SA tagged offhand source recognized once");
   wearer.submerge(true);ticks(wearer,20);
   ok(BacktankUtil.getAir(optional)==10,"Create SA oxygen actually consumed");
  }
  var audio=new ArrayList<String>();
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity event)->{
    String path=event.getSound().value().getLocation().toString();
    if(path.startsWith("bellwake:rescue."))audio.add("entity "+path);
  });
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event)->{
    String path=event.getSound().value().getLocation().toString();
    if(path.startsWith("bellwake:rescue."))audio.add("position "+path);
  });
  var request=Ascent.class.getDeclaredMethod("request",ServerPlayer.class);
  request.setAccessible(true);
  int x=52;
  for(String suit:List.of("breaker","sounder","lineman")){
   x+=2;
   audio.clear();
   var p=ready(l,suit);var tank=p.getInventory().getItem(8);
   p.getInventory().setItem(12,full.copy());
   var module=p.getInventory().getItem(12);
   for(int y=90;y<110;y++)l.setBlockAndUpdate(new BlockPos(x,y,50),Blocks.WATER.defaultBlockState());
   p.moveTo(x+.5,90,50.5,0,0);p.submerge(true);p.submerge(true);
   ok(Oxygen.read(p).air()==55,suit+" reserve not used to breathe");
   var roof=new BlockPos(x,100,50);
   l.setBlockAndUpdate(roof,Blocks.IRON_BLOCK.defaultBlockState());
   request.invoke(null,p);
   ok(BacktankUtil.getAir(module)>0,suit+" roof above does not consume reserve");
   ok(p.warnings==1 && audio.isEmpty(),suit+" one private warning for closed roof");
   p.tickCount+=10;request.invoke(null,p);
   ok(p.warnings==1,suit+" fast manual retry is quiet");
   p.tickCount+=10;request.invoke(null,p);
   ok(p.warnings==2,suit+" later manual attempt can warn again");
   p.tickCount+=11;
   l.setBlockAndUpdate(roof,Blocks.WATER.defaultBlockState());
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   tank(p,10,"netherite",0);
   p.getInventory().setItem(8,ItemStack.EMPTY);
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   ok(BacktankUtil.getAir(module)>0,suit+" disconnect with empty spare does not launch");
   p.getInventory().setItem(8,tank);
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   ok(audio.isEmpty(),suit+" blocked launches and removed tanks do not broadcast");
   boolean manual=suit.equals("breaker");
   damageGlass(p,6);
   if(manual)request.invoke(null,p);else{
    tank.set(AllDataComponents.BACKTANK_AIR,1);
    ticks(p,10);
    ok(BacktankUtil.getAir(tank)==0&&BacktankUtil.getAir(module)>0,suit+" leak drains normal tank before autolaunch");
    p.tickCount++;
    NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   }
   ok(audio.equals(List.of("entity bellwake:rescue.deploy")),suit+" successful launch sounds once "+audio);
   ok(module.getCount()==1 && BacktankUtil.getAir(module)==0 && p.getDeltaMovement().y>3 &&
      p.getDeltaMovement().horizontalDistance()==0,suit+" "+(manual?"manual":"automatic")+" vertical launch, reusable item retained");
   ticks(p,1);
   ok(p.getAirSupply()==p.getMaxAirSupply(),suit+" ascent reserve keeps diver breathing");
   for(int i=0;i<12;i++){
    p.setPos(p.position().add(p.getDeltaMovement()));
    p.baseTick();
    p.tickCount++;
    NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   }
   ok(p.getY()>112 && p.getDeltaMovement().y>1.0 && p.getDeltaMovement().y<2 && p.getDeltaMovement().horizontalDistance()==0,suit+" clears water with controlled boost "+p.getY());
   p.setDeltaMovement(0,.123,0);p.tickCount++;NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   ok(p.getDeltaMovement().y==.123,suit+" returns control to gravity");
   ok(BacktankUtil.getAir(tank)==(manual?55:0),suit+" isolated from normal air");
   ok(audio.equals(List.of("entity bellwake:rescue.deploy","position bellwake:rescue.surface")),suit+" one splash on surfacing "+audio);
   var pocket=ready(l,suit);
   var ledge=new BlockPos(x,112,50);
   l.setBlockAndUpdate(ledge,Blocks.GLASS.defaultBlockState());
   pocket.moveTo(x+.5,90,50.5,0,0);pocket.submerge(true);pocket.submerge(true);
   pocket.getInventory().setItem(12,full.copy());request.invoke(null,pocket);
   for(int j=0;j<10;j++){
     pocket.setPos(pocket.position().add(pocket.getDeltaMovement()));pocket.baseTick();pocket.tickCount++;
     NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(pocket));
   }
   ok(pocket.getEyeY()>=110 && pocket.getEyeY()<110.5 && pocket.getDeltaMovement().y==0,suit+" no boost into air pocket ceiling");
   l.removeBlock(ledge,false);
   var cancel=ready(l,suit);
   cancel.moveTo(x+.5,90,50.5,0,0);
   cancel.submerge(true);cancel.submerge(true);
   audio.clear();
   request.invoke(null,cancel);
   ok(audio.isEmpty() && cancel.warnings==0,suit+" no pack no launch sound");
   cancel.tickCount+=15;
   cancel.getInventory().setItem(12,full.copy());
   request.invoke(null,cancel);
   cancel.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(cancel));
   ok(audio.equals(List.of("entity bellwake:rescue.deploy")),suit+" interrupted ascent no surface sound "+audio);
   var test=ready(l,suit);
   test.moveTo(x+.5,90,50.5,0,0);
   test.submerge(true);test.submerge(true);
   var pack=full.copy();test.getInventory().setItem(12,pack);
   l.setBlockAndUpdate(roof,Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true));
   audio.clear();
   NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(test));
   test.getInventory().getItem(8).set(AllDataComponents.BACKTANK_AIR,0);
   for(int j=0;j<62;j++){test.tickCount++;NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(test));}
   ok(test.warnings==1 && BacktankUtil.getAir(pack)>0 && audio.isEmpty(),suit+" one warning over seven blocked automatic attempts at a flooded hatch");
   l.setBlockAndUpdate(roof,Blocks.WATER.defaultBlockState());
   for(int j=0;j<10;j++){test.tickCount++;NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(test));}
   ok(test.warnings==1 && BacktankUtil.getAir(pack)==0 && audio.equals(List.of("entity bellwake:rescue.deploy")),suit+" automatic launch when clear");
   var other=ready(l,suit);
   other.moveTo(x+.5,90,50.5,0,0);
   other.submerge(true);other.submerge(true);
   var spare=full.copy();other.getInventory().setItem(12,spare);
   l.setBlockAndUpdate(roof,Blocks.GLASS.defaultBlockState());
   spare.set(AllDataComponents.BACKTANK_AIR,0);
   request.invoke(null,other);
   other.tickCount+=20;
   other.getInventory().setItem(12,full.copy());
   other.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
   request.invoke(null,other);
   ok(other.warnings==0,suit+" no blocked warning for empty pack or broken seal");
   var creative=new PressureDiver(l,suit);creative.creative=true;
   creative.moveTo(x+.5,90,50.5,0,0);
   creative.submerge(true);creative.submerge(true);
   creative.getInventory().setItem(12,full.copy());
   request.invoke(null,creative);
   for(int j=0;j<10;j++){creative.tickCount++;NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(creative));}
   request.invoke(null,creative);
   ok(creative.warnings==1,suit+" Creative warning rate limit");
   l.setBlockAndUpdate(roof,Blocks.WATER.defaultBlockState());
   var shallow=ready(l,suit);shallow.moveTo(x+.5,109.88-shallow.getEyeHeight(),50.5,0,0);
   shallow.baseTick();shallow.baseTick();
   var nearPack=full.copy();shallow.getInventory().setItem(12,nearPack);
   request.invoke(null,shallow);
   ok(shallow.getEyeInFluidType()==NeoForgeMod.WATER_TYPE.value() && shallow.warnings==0 && BacktankUtil.getAir(nearPack)>0,suit+" near open waterline does not trigger obstruction alarm "+shallow.getEyeY());
  }
 }

 static void workshop(ServerLevel level)throws Exception{
  var config=com.simibubi.create.infrastructure.config.AllConfigs.server().recipes.allowRegularCraftingInCrafter;
  boolean saved=config.get();
  int routed=0,cut=0,pressed=0;
  var made=new HashSet<String>();
  var pos=new BlockPos(44,100,45);
  try{
   config.set(false);
   for(var entry:level.getRecipeManager().getRecipes()){
    if(!entry.id().getNamespace().equals("bellwake"))continue;
    var recipe=entry.value();
    if(!BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()).getNamespace().equals("create"))continue;
    var result=recipe.getResultItem(level.registryAccess());
    var id=BuiltInRegistries.ITEM.getKey(result.getItem()).getPath();
    if(!made.add(id))throw new AssertionError("duplicate "+id);
    if(recipe instanceof MechanicalCraftingRecipe wall && wall.getWidth()==3){
      var grid=wall.getIngredients().stream().map(k->new GroupedItems(k.isEmpty()?ItemStack.EMPTY:k.getItems()[0].copy())).toList();
      GroupedItems center=null;
      for(int i=0;i<grid.size();i+=3){
       var join=grid.get(i+1);
       if(!wall.getIngredients().get(i).isEmpty())grid.get(i).mergeOnto(join,Pointing.RIGHT);
       if(!wall.getIngredients().get(i+2).isEmpty())grid.get(i+2).mergeOnto(join,Pointing.LEFT);
       if(center!=null)center.mergeOnto(join,Pointing.DOWN);
       center=join;
      }
      center.calcStats();
      ok(ItemStack.matches(RecipeGridHandler.tryToApplyRecipe(level,center),result),"workshop routed "+id);
      routed++;
    }
    if(recipe instanceof com.simibubi.create.content.kinetics.saw.CuttingRecipe saw){
      var inv=new net.neoforged.neoforge.items.ItemStackHandler(1);
      inv.setStackInSlot(0,item("bellwake:"+id.split("_")[2]+"_plating"));
      var input=new net.neoforged.neoforge.items.wrapper.RecipeWrapper(inv);
      ok(saw.matches(input,level)&&ItemStack.matches(saw.assemble(input,level.registryAccess()),item("bellwake:"+id)),"workshop saw "+id);
      cut++;
    }
    if(id.endsWith("_plating")){
      level.setBlockAndUpdate(pos,com.simibubi.create.AllBlocks.BASIN.get().defaultBlockState());
      var basin=(BasinBlockEntity)level.getBlockEntity(pos);
      basin.initialize();
      int i=0;
      for(var ing:recipe.getIngredients())basin.getInputInventory().setStackInSlot(i++,ing.getItems()[0].copy());
      ok(BasinRecipe.match(basin,recipe)&&BasinRecipe.apply(basin,recipe)&&ItemStack.matches(basin.getOutputInventory().getStackInSlot(0),result),"workshop pressed "+id);
      level.removeBlock(pos,false);pressed++;
    }
   }
   var required=new HashSet<String>();
   for(var id:BuiltInRegistries.ITEM.keySet())if(id.getNamespace().equals("bellwake")&&!id.getPath().startsWith("incomplete_")&&!Set.of("inspection_module","dredgeback_spawn_egg","trench_chart","sunken_freight","hadal_alloy","echo_lens","hollowray_spawn_egg","black_box_tug","black_box_liner","black_box_survey","black_box_cable","black_box_paddle").contains(id.getPath()))required.add(id.getPath());
   ok(!made.contains("trench_chart") && made.contains("trench_sonar"),"survey chart reserved for Bathyal loot and sonar craftable");
   if(!required.equals(made)){required.removeAll(made);throw new AssertionError("missing "+required);}
   ok(made.size()==174&&routed==62&&cut==100&&pressed==5,"workshop 174 Create outputs including 62 three-wide walls, 100 cuts and 5 press recipes");
  }finally{config.set(saved);}
 }
 static void crafterTools(ServerLevel level)throws Exception{
  var config=com.simibubi.create.infrastructure.config.AllConfigs.server().recipes.allowRegularCraftingInCrafter;
  boolean saved=config.get();
  try{
   config.set(false);
   ok(!config.get(),"Regular table crafting disabled in Mechanical Crafters");
   String[][] parts={
     {"pneumatic_drill","create:brass_sheet","create:mechanical_drill","create:brass_sheet","","bellwake:reinforced_plate","create:shaft"},
     {"hydraulic_claw","minecraft:iron_ingot","minecraft:piston","minecraft:iron_ingot","create:andesite_alloy","create:shaft","create:andesite_alloy"},
     {"sonar","create:brass_ingot","minecraft:compass","create:brass_ingot","","minecraft:prismarine_crystals","create:shaft"},
     {"repair_fork","create:copper_sheet","create:electron_tube","create:copper_sheet","","create:shaft",""}
   };
   for(var row:parts){
    var key=row[0];
    var recipe=(MechanicalCraftingRecipe)level.getRecipeManager().byKey(ResourceLocation.parse("bellwake:mechanical_"+key)).orElseThrow().value();
    var stacks=Arrays.stream(row).skip(1).map(id->id.isEmpty()?ItemStack.EMPTY:item(id)).toList();
    var grid=stacks.stream().map(x->new GroupedItems(x.copy())).toList();
    for(int base:new int[]{0,3}){
      if(!stacks.get(base).isEmpty())grid.get(base).mergeOnto(grid.get(base+1),Pointing.RIGHT);
      if(!stacks.get(base+2).isEmpty())grid.get(base+2).mergeOnto(grid.get(base+1),Pointing.LEFT);
    }
    var output=grid.get(4);
    grid.get(1).mergeOnto(output,Pointing.DOWN);
    var built=RecipeGridHandler.tryToApplyRecipe(level,output);
    ok(ItemStack.matches(built,item("bellwake:"+key)) && recipe.matches(MechanicalCraftingInput.of(output),level),"Mechanical Crafter routing, dedicated "+key);
    ok(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,2,stacks),level).isEmpty(),"No table collision "+key);
   }
  }finally{config.set(saved);}
 }

 static void toolRecipes(ServerLevel level){
  var manager=level.getRecipeManager();
  for(String tool:List.of("bellwake:pneumatic_drill","bellwake:ore_radar","bellwake:mob_radar","bellwake:sonar","bellwake:hydraulic_claw","bellwake:repair_fork")){
   var id=ResourceLocation.parse(tool);
   if(!(manager.byKey(id).orElseThrow().value() instanceof ShapedRecipe recipe))
    throw new AssertionError("Missing shaped recipe for "+id);
   var grid=recipe.getIngredients().stream().map(ingredient ->
    ingredient.isEmpty()?ItemStack.EMPTY:ingredient.getItems()[0].copy()).toList();
   var input=CraftingInput.of(recipe.getWidth(),recipe.getHeight(),grid);
   var selected=manager.getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
   ok(input.width()<=3 && input.height()<=3 && selected.id().equals(id) &&
      ItemStack.matches(selected.value().assemble(input,level.registryAccess()),item(tool)),
      tool+" shaped crafting grid produces the correct tool");
  }
 }
 static void toolCooldown(Diver p,String tool,int duration){
  var key=item("bellwake:"+tool).getItem();
  var cooldowns=p.getCooldowns();
  for(int i=1;i<duration;i++)cooldowns.tick();
  ok(cooldowns.isOnCooldown(key) && !cooldowns.isOnCooldown(p.getItemBySlot(EquipmentSlot.CHEST).getItem()),
     tool+" cooldown belongs to the tool and remains active through tick "+(duration-1));
  cooldowns.tick();
  ok(!cooldowns.isOnCooldown(key),tool+" ready at tick "+duration);
 }
 static void handheldTests(ServerLevel level,BlockPos target,List<String> heard){
  for(String suit:List.of("sounder","breaker","lineman")){
   var empty=ready(level,suit);
   empty.getInventory().setItem(2,item("bellwake:sonar"));
   ok(!Tools.activate(empty) && Oxygen.read(empty).air()==55,suit+" has no built-in tool and ignores a stowed sonar");
  }
  var mixed=equipped(level,"breaker","sonar");
  mixed.setItemSlot(EquipmentSlot.HEAD,item("bellwake:sounder_helmet"));
  ok(!Tools.activate(mixed) && BacktankUtil.getAir(mixed.getInventory().getItem(8))==55,
     "Handheld sonar rejects a mismatched suit");
  mixed.tickCount+=5;
  mixed.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
  ok(!Tools.activate(mixed) && heard.isEmpty(),"Incomplete suits cannot use tools and failed attempts stay silent");

  level.setBlockAndUpdate(target,Blocks.COPPER_BULB.defaultBlockState());
  var swap=equipped(level,"breaker","sonar");
  swap.setItemInHand(InteractionHand.OFF_HAND,item("bellwake:repair_fork"));
  ok(Tools.activate(swap) && !level.getBlockState(target).getValue(CopperBulbBlock.LIT) &&
     Oxygen.read(swap).air()==53 && heard.equals(List.of("sounder.tool")),
     "Breaker uses a main-hand sonar before a valid offhand fork");
  swap.tickCount+=5;
  ok(Tools.activate(swap,InteractionHand.OFF_HAND) && level.getBlockState(target).getValue(CopperBulbBlock.LIT) &&
     Oxygen.read(swap).air()==50 && heard.getLast().equals("lineman.tool"),
     "Explicit offhand selection uses the repair fork while sonar is cooling down");
  swap.tickCount+=5;
  wear(swap,"sounder");
  swap.setItemInHand(InteractionHand.MAIN_HAND,item("bellwake:hydraulic_claw"));
  swap.setXRot(-4);
  level.setBlockAndUpdate(target,Blocks.IRON_TRAPDOOR.defaultBlockState()
   .setValue(TrapDoorBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP));
  ok(Tools.activate(swap,InteractionHand.MAIN_HAND) && level.getBlockState(target).getValue(TrapDoorBlock.OPEN) &&
     Oxygen.read(swap).air()==46 && heard.getLast().equals("breaker.tool"),
     "Sounder can switch to the claw without waiting for the other two tools");
  ok(TOOLS.stream().allMatch(id->swap.getCooldowns().isOnCooldown(item(id).getItem())) &&
     !swap.getCooldowns().isOnCooldown(item("bellwake:breaker_chestplate").getItem()) &&
     !swap.getCooldowns().isOnCooldown(item("bellwake:sounder_chestplate").getItem()),
     "All three tool cooldowns persist independently across a suit change");
  var left=ready(level,"lineman");
  left.setMainArm(HumanoidArm.LEFT);
  left.setItemInHand(InteractionHand.MAIN_HAND,item("minecraft:stone"));
  left.setItemInHand(InteractionHand.OFF_HAND,item("bellwake:sonar"));
  ok(!Tools.activate(left,InteractionHand.MAIN_HAND) && Oxygen.read(left).air()==55,
     "Explicit use never substitutes the other hand");
  left.tickCount+=5;
  ok(Tools.activate(left) && Oxygen.read(left).air()==53 && heard.getLast().equals("sounder.tool"),
     "Left-handed player can use an offhand sonar with stone in the main hand");

  // Exercise item-use callbacks as well as the key binding.
  var pulse=equipped(level,"lineman","sonar");
  var use=pulse.getMainHandItem().use(level,pulse,InteractionHand.MAIN_HAND);
  ok(use.getResult().consumesAction() && Oxygen.read(pulse).air()==53,
     "Using the sonar without targeting a block triggers a pulse");
  var probe=equipped(level,"sounder","repair_fork");
  var hit=new BlockHitResult(Vec3.atCenterOf(target),Direction.NORTH,target,false);
  level.setBlockAndUpdate(target,Blocks.CHEST.defaultBlockState());
  ok(pulse.getMainHandItem().onItemUseFirst(new UseOnContext(pulse,InteractionHand.MAIN_HAND,hit))==InteractionResult.PASS
     && Oxygen.read(pulse).air()==53,"Sonar lets chests open normally without another pulse");
  ok(probe.getMainHandItem().onItemUseFirst(new UseOnContext(probe,InteractionHand.MAIN_HAND,hit))==InteractionResult.PASS
     && Oxygen.read(probe).air()==55,"Repair fork lets chests open normally without using air");
  level.setBlockAndUpdate(target,Blocks.COPPER_BULB.defaultBlockState());
  ok(probe.getMainHandItem().onItemUseFirst(new UseOnContext(probe,InteractionHand.MAIN_HAND,hit)).consumesAction()
     && level.getBlockState(target).getValue(CopperBulbBlock.LIT) && Oxygen.read(probe).air()==52,
     "Right-clicking a copper bulb with a repair fork in Sounder lights it once");
 }
 static void leakAudio() throws Exception {
  var type=Class.forName("bellwake.LeakAudio");
  var ctor=type.getDeclaredConstructor(java.util.random.RandomGenerator.class);ctor.setAccessible(true);
  var tick=type.getDeclaredMethod("tick",int.class,boolean.class);tick.setAccessible(true);
  var cue=Class.forName("bellwake.LeakAudio$Cue");
  var volume=cue.getDeclaredMethod("volume");volume.setAccessible(true);
  var pitch=cue.getDeclaredMethod("pitch");pitch.setAccessible(true);
  var bank=cue.getDeclaredMethod("bank");bank.setAccessible(true);
  for(int warning:new int[]{0,60,30}){
   var clock=ctor.newInstance(new Random(170));
   for(int i=0;i<400;i++)if(tick.invoke(clock,0,false)!=null)throw new AssertionError("intact visor");
   int count=0;
   float level=0;
   for(int stage=1;stage<=6;stage++){
    int total=0,last=-200;float gain=0;
    for(int i=0;i<12000;i++){
     var sound=tick.invoke(clock,stage,warning!=0&&i%warning==0);
     if(sound==null)continue;
     if(i<15||i-last<19||(warning!=0&&i%warning<9))throw new AssertionError("leak cue overlap");
     if((int)bank.invoke(sound)!=(stage-1)/2)throw new AssertionError("wrong leak bank");
     float hz=(float)pitch.invoke(sound);
     gain=(float)volume.invoke(sound);
     if(hz<.939f||hz>1.061f||gain>.49f)throw new AssertionError("leak mix");
     total++;last=i;
    }
    ok(total>count&&gain>level,"leak intensity "+stage+" alarm "+warning+" events "+total+" gain "+gain);
    level=gain;count=total;
   }
   for(int i=0;i<400;i++)if(tick.invoke(clock,0,false)!=null)throw new AssertionError("repaired visor");
   ok(true,"leaks silent for intact and repaired glass with alarm period "+warning);
  }
 }
 static void patrols(ServerLevel l,EntityType<?> type,BlockPos base)throws Exception{
  var structures=l.registryAccess().registryOrThrow(Registries.STRUCTURE);
  var ctor=Class.forName("bellwake.MetalWreck$Hull").getDeclaredConstructor(StructureTemplateManager.class,ResourceLocation.class,BlockPos.class,Rotation.class);
  ctor.setAccessible(true);
  ok(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base,l.random),"no natural spawn on bare ocean bed");
  ok(SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.SPAWN_EGG,base,l.random),"manual egg permitted on bare bed");
  var pieces=new StructurePiecesBuilder();
  var vanilla=structures.getOrThrow(BuiltinStructures.SHIPWRECK);
  ShipwreckPieces.addRandomPiece(l.getStructureManager(),base.east(2),Rotation.NONE,pieces,l.random,false);
  l.getChunkAt(base).setStartForStructure(vanilla,new StructureStart(vanilla,new ChunkPos(base),0,pieces.build()));
  ok(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base,l.random),"no guard at wooden wreck");
  l.getChunkAt(base).setStartForStructure(vanilla,StructureStart.INVALID_START);
  for(String id:List.of("ocean_liner","survey_submarine","cable_layer","paddle_steamer","salvage_tug")){
    var wreck=structures.get(ResourceLocation.parse("bellwake:"+id));
    var name=ResourceLocation.parse("bellwake:large/"+(id.equals("ocean_liner")?"ocean_liner_waterline":id));
    var rot=id.equals("ocean_liner")?Rotation.CLOCKWISE_90:Rotation.NONE;
    var size=l.getStructureManager().get(name).orElseThrow().getSize(rot);
    var keel=base.offset(5,-1,0);
    var origin=rot==Rotation.NONE?keel:keel.east(size.getX()-1);
    var part=(StructurePiece)ctor.newInstance(l.getStructureManager(),name,origin,rot);
    var box=part.getBoundingBox();var owner=new ChunkPos(box.getCenter());
    var start=new StructureStart(wreck,owner,0,new PiecesContainer(List.of(part)));
    l.getChunk(owner.x,owner.z).setStartForStructure(wreck,start);
    l.getChunkAt(keel).addReferenceForStructure(wreck,owner.toLong());
    ok(SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base,l.random),"wreck spawn near bow of "+id);
    ok(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base.east(6),l.random),"no inside "+id);
    for(int n=16;n<=17;n++){
      var point=keel.west(n).above();
      for(int j=-1;j<3;j++)l.setBlock(point.above(j),(j<0?Blocks.STONE:Blocks.WATER).defaultBlockState(),18);
      ok(SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,point,l.random)==(n==16),"hull radius "+n+" "+id);
    }
    if(!id.equals("salvage_tug")){
      l.getChunk(owner.x,owner.z).setStartForStructure(wreck,StructureStart.INVALID_START);
      continue;
    }
    for(var a:BlockPos.betweenClosed(keel.offset(-12,0,-12),keel.offset(size.getX()+12,26,size.getZ()+12)))
     l.setBlock(a,(a.getY()==keel.getY()?Blocks.STONE:Blocks.WATER).defaultBlockState(),18);
    var settings=new StructurePlaceSettings().setIgnoreEntities(true).setKnownShape(true).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
    if(!l.getStructureManager().get(name).orElseThrow().placeInWorld(l,origin,origin,settings,l.random,18))throw new AssertionError(id);
    var guard=(Dredgeback)type.create(l);guard.moveTo(32.5,40,32.5,0,0);
    guard.finalizeSpawn(l,l.getCurrentDifficultyAt(base),MobSpawnType.NATURAL,null);
    var saved=guard.saveWithoutId(new net.minecraft.nbt.CompoundTag());
    ok(saved.getIntArray("BellwakeHull").length==6,"wreck anchor saved");
    var g=(Dredgeback)type.create(l);g.load(saved);
    g.setPersistenceRequired();g.getRandom().setSeed(1L);
    int sides=0;
    for(int i=0;i<4600;i++){
      g.tickCount++;g.tick();
      var pos=g.blockPosition();
      if(i%500==0)System.out.println("PATROL "+i+" "+g.position()+" -> "+g.getNavigation().getTargetPos()+" "+sides);
      if(Math.abs(g.getY()-40)>1)throw new AssertionError("left seabed "+g.position());
      if(pos.getX()<box.minX()-2)sides|=1;
      if(pos.getX()>box.maxX()+2)sides|=2;
      if(pos.getZ()<box.minZ()-2)sides|=4;
      if(pos.getZ()>box.maxZ()+2)sides|=8;
      if(sides==15)break;
    }
    ok(sides==15,"resumed patrol visits both sides, bow and stern of actual tug after reloading");
    var attacker=ready(l,"sounder");g.moveTo(32.5,40,32.5,0,0);g.getNavigation().stop();
    attacker.moveTo(29.5,40,32.5,0,0);attacker.submerge(true);attacker.submerge(true);
    g.hurt(l.damageSources().playerAttack(attacker),1);
    ok(g.getTarget()==attacker,"guard retaliates");
    var hear=Dredgeback.class.getDeclaredMethod("investigate",BlockPos.class);hear.setAccessible(true);
    ok(!(boolean)hear.invoke(g,base) && g.getTarget()==attacker,"call cannot interrupt combat");
    attacker.moveTo(11.5,40,32.5,0,0);attacker.submerge(true);attacker.submerge(true);
    g.moveTo(26.5,40,32.5,0,0);
    for(int t=0;t<10;t++){g.tickCount++;g.tick();}
    ok(g.getTarget()==null,"disengages beyond hull leash");
    ok(!(boolean)hear.invoke(g,attacker.blockPosition()),"call cannot pull guards beyond their ship");
    ok((boolean)hear.invoke(g,base),"calm guard hears a nearby signal");
    for(int t=0;t<500;t++){g.tickCount++;g.tick();}
    ok(g.getX()>30||g.getZ()>41,"returns to ship after combat");
  }
 }

 static void dredge(ServerLevel l)throws Exception{
  var type=BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("bellwake:dredgeback"));
  var mob=(bellwake.Dredgeback)type.create(l);
  ok(mob!=null && mob.getMaxHealth()==64 && mob.getArmorValue()==10 && mob.getAttributeValue(Attributes.ATTACK_DAMAGE)==8,"Dredgeback attributes");
  ok(Math.abs(mob.getBbHeight()-1.5*EntityType.PLAYER.getHeight())<.001 && Math.abs(mob.getBbWidth()-1.53)<.001 && Math.abs(mob.getEyeHeight()-2.16)<.001,"Dredgeback dimensions");
  var empty=ItemStack.EMPTY;
  var shaft=item("create:shaft");var brass=item("create:brass_sheet");
  var inputs=CraftingInput.of(3,3,List.of(empty,item("create:mechanical_drill"),empty,brass,item("bellwake:reinforced_plate"),brass,empty,shaft,empty));
  var recipe=l.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,inputs,l).orElseThrow();
  ok(recipe.value().assemble(inputs,l.registryAccess()).is(item("bellwake:pneumatic_drill").getItem()),"craft pneumatic drill");
  var spawn=item("bellwake:dredgeback_spawn_egg");
  ok(((SpawnEggItem)spawn.getItem()).getType(spawn)==type,"spawn egg");
  var biomes=l.registryAccess().registryOrThrow(Registries.BIOME);
  var ocean=biomes.get(net.minecraft.world.level.biome.Biomes.DEEP_OCEAN);
  ok(ocean.getMobSettings().getMobs(MobCategory.WATER_CREATURE).unwrap().stream().anyMatch(x->x.type==type),"deep ocean spawn table");
  int checkedBiomes=0;
  for(var entry:biomes.getTagOrEmpty(net.minecraft.tags.BiomeTags.IS_OCEAN)){
    var pool=entry.value().getMobSettings().getMobs(MobCategory.WATER_CREATURE);
    var list=pool.unwrap();
    var dredgers=list.stream().filter(x->x.type==type).toList();
    int total=list.stream().mapToInt(x->x.getWeight().asInt()).sum();
    var name=entry.unwrapKey().orElseThrow().location();
    ok(dredgers.size()==1&&dredgers.getFirst().getWeight().asInt()==4&&dredgers.getFirst().minCount==1&&dredgers.getFirst().maxCount==1,"spawn weight 4, single mob in "+name+" water pool total "+total);
    checkedBiomes++;
  }
  ok(checkedBiomes>=9,"checked all ocean biomes "+checkedBiomes);
  var flat=biomes.get(net.minecraft.world.level.biome.Biomes.PLAINS);
  ok(flat.getMobSettings().getMobs(MobCategory.WATER_CREATURE).unwrap().stream().noneMatch(x->x.type==type),"excluded plains");
  var base=new BlockPos(32,40,32);
  for(var q:BlockPos.betweenClosed(base.offset(-10,-1,-10),base.offset(10,5,10)))l.setBlock(q,q.getY()==39?Blocks.STONE.defaultBlockState():Blocks.WATER.defaultBlockState(),2);
  {
   var caller=new Diver(l);
   var horn=item("bellwake:dredgeback_call");caller.setItemInHand(InteractionHand.MAIN_HAND,horn);
   ok(!horn.use(l,caller,InteractionHand.MAIN_HAND).getResult().consumesAction()&&!caller.getCooldowns().isOnCooldown(horn.getItem()),"dry call rejected");
   caller.moveTo(38.5,41,32.5,0,0);caller.submerge(true);caller.submerge(true);
   var d=(Dredgeback)type.create(l);d.moveTo(26.5,40,32.5,0,0);d.setPersistenceRequired();l.addFreshEntity(d);d.baseTick();
   var other=(Dredgeback)type.create(l);other.moveTo(12.5,40,32.5,0,0);other.setPersistenceRequired();l.addFreshEntity(other);
   for(int i=0;i<3;i++)l.setBlock(other.blockPosition().above(i),Blocks.WATER.defaultBlockState(),2);
   other.baseTick();
   ok(horn.use(l,caller,InteractionHand.MAIN_HAND).getResult().consumesAction() && caller.getCooldowns().isOnCooldown(horn.getItem()) && horn.getCount()==1,"reusable call underwater");
   ok(!horn.use(l,caller,InteractionHand.MAIN_HAND).getResult().consumesAction(),"call rejects repeat");
   caller.moveTo(26.5,40,27.5,0,0);
   var listen=Dredgeback.class.getDeclaredField("listen");listen.setAccessible(true);
   var goal=(net.minecraft.world.entity.ai.goal.Goal)listen.get(d);
   ok(goal.canUse() && !((net.minecraft.world.entity.ai.goal.Goal)listen.get(other)).canUse(),"call respects 24 block radius");
   for(int i=0;i<240;i++){d.tickCount++;d.tick();}
   ok(d.distanceToSqr(38.5,40,32.5)<9 && d.getTarget()==null && !d.isAggressive(),"neutral Dredgeback followed horn to original spot "+d.position());
   for(int i=0;i<65;i++){d.tickCount++;d.tick();}
   ok(!goal.canUse(),"signal expires after 15s");
   d.discard();other.discard();
  }
  patrols(l,type,base);
  l.setBlock(base.above(3),Blocks.STONE.defaultBlockState(),2);
  ok(SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base,l.random),"three blocks water fit scaled diver");
  l.setBlock(base.above(3),Blocks.WATER.defaultBlockState(),2);
  l.setBlock(base.above(2),Blocks.STONE.defaultBlockState(),2);
  ok(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base,l.random),"reject submerged low ceiling");
  l.setBlock(base.above(2),Blocks.WATER.defaultBlockState(),2);
  ok(!SpawnPlacements.checkSpawnRules(type,l,MobSpawnType.NATURAL,base.above(),l.random),"no midwater placement");
  mob.moveTo(32.5,40,32.5,0,0);mob.setPersistenceRequired();l.addFreshEntity(mob);
  var p=ready(l,"sounder");p.moveTo(35.5,40,32.5,0,0);p.submerge(true);p.submerge(true);
  var tool=item("bellwake:pneumatic_drill");p.setItemInHand(InteractionHand.MAIN_HAND,tool);
  var block=base.offset(3,-1,1);
  var stone=Blocks.STONE.defaultBlockState();
  ok(tool.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()) && tool.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()),"diamond-tier drill");
  ok(tool.getItem().canAttackBlock(stone,l,block,p)&&!tool.getItem().canAttackBlock(Blocks.OAK_LOG.defaultBlockState(),l,block,p),"powered mining underwater only on stone tags");
  var helmet=p.getItemBySlot(EquipmentSlot.HEAD);p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
  ok(!tool.getItem().canAttackBlock(stone,l,block,p),"requires matching suit");
  p.setItemSlot(EquipmentSlot.HEAD,helmet);
  var air=p.getInventory().getItem(8);
  air.set(AllDataComponents.BACKTANK_AIR,0);
  ok(!tool.getItem().canAttackBlock(stone,l,block,p),"empty tanks stop mining");
  air.set(AllDataComponents.BACKTANK_AIR,10);
  var digging=new net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed(p,stone,1,block);
  p.setOnGround(false);
  NeoForge.EVENT_BUS.post(digging);
  ok(digging.getNewSpeed()>8,"powered swimming speed");
  mob.setDeltaMovement(Vec3.ZERO);
  mob.setNoActionTime(150);mob.getRandom().setSeed(171L);
  var calls=new ArrayList<String>();
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent event)->{
   var sound=event.getSound().value();
   var id=sound.getLocation().toString();
   if(id.equals("bellwake:auger.ore")){calls.add("ore");return;}
   if(id.equals("bellwake:auger.chip")){calls.add("chip");return;}
   if(!id.startsWith("bellwake:dredgeback."))return;
   var key=id.substring(id.indexOf('.')+1);
   if(event.getSource()!=net.minecraft.sounds.SoundSource.NEUTRAL || event.getOriginalVolume()<=0)throw new AssertionError("source "+id);
   if(key.equals("drill")&&event.getOriginalPitch()!=1)throw new AssertionError("wrong pitch");
   calls.add(key);
  });
  for(String key:List.of("groan","step","breath","drill")){
    var event=BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.parse("bellwake:dredgeback."+key));
    var r=event.getRange(.55f);
    ok(r==(key.equals("groan")?56:key.equals("breath")?16:24),"dredgeback "+key+" range "+r);
  }
  long cycleStart=((l.getGameTime()+37L*mob.getId())/588L+1)*588L-37L*mob.getId();
  mob.baseTick();mob.baseTick();
  for(int n=0;n<588;n++){
   l.getServer().getWorldData().overworldData().setGameTime(cycleStart+n);
   mob.aiStep();
  }
  ok(calls.equals(List.of("groan","breath","breath","breath","breath","breath","breath")),"Dredgeback idle audio "+calls);
  calls.clear();
  mob.setSilent(true);
  for(int n:List.of(588,672)){
   l.getServer().getWorldData().overworldData().setGameTime(cycleStart+n);
   mob.aiStep();
  }
  ok(calls.isEmpty(),"silent Dredgeback");
  mob.setSilent(false);
  l.getServer().getWorldData().overworldData().setGameTime(cycleStart+673);
  mob.moveTo(32.5,40,32.5,0,0);mob.setDeltaMovement(Vec3.ZERO);mob.getNavigation().stop();
  mob.getRandom().setSeed(171L);
  var start=mob.position();double dist=0;
  for(int i=0;i<500;i++){
   mob.tick();
   dist=Math.max(dist,mob.distanceToSqr(start));
   if(mob.getY()>40.2||mob.getY()<39.9)throw new AssertionError("off seabed "+mob.position());
  }
  ok(mob.getTarget()==null && mob.isAlive() && dist>2,"neutral submerged walk "+Math.sqrt(dist)+" blocks at Y "+mob.getY());
  mob.moveTo(32.5,40,32.5,0,0);mob.tick();
  System.out.println("MINER "+p.isUnderWater()+" "+p.isCreative()+" difficulty "+l.getDifficulty()+" maytarget "+mob.canAttack(p));
  boolean broken=p.gameMode.destroyBlock(block);
  ok(Collections.frequency(calls,"chip")==1,"player drill breaks stone with exactly one custom impact");
  ok(broken&&BacktankUtil.getAir(air)==9&&tool.getDamageValue()==1,"mined block consumes one air and durability");
  ok(mob.getTarget()==p,"nearby mining retaliation");
  l.setBlock(block,Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),2);
  ok(p.gameMode.destroyBlock(block) && Collections.frequency(calls,"ore")==1 && Collections.frequency(calls,"chip")==1 && BacktankUtil.getAir(air)==8,"ore hit replaces regular chip and spends one air");
  p.setPos(65,40,65);mob.tick();
  ok(mob.getTarget()==null,"escaping clears target");
  p.moveTo(35.5,40,32.5,0,0);
  mob.hurt(l.damageSources().playerAttack(p),5);
  ok(mob.getTarget()==p,"direct hit provokes");
  var phase=bellwake.Dredgeback.class.getDeclaredMethod("drillTime",float.class);phase.setAccessible(true);
  Runnable advance=()->{
    l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+1);
    mob.tickCount++;mob.tick();
  };
  var pig=EntityType.PIG.create(l);
  var barrier=base.east();
  mob.moveTo(32.5,40,32.5,0,0);
  p.moveTo(34.5,40,32.5,0,0);
  ok(!mob.isWithinMeleeAttackRange(p),"no old two block reach");
  p.moveTo(34.1,40,32.5,0,0);
  ok(mob.isWithinMeleeAttackRange(p),"new drill reach");
  p.moveTo(35.5,40,32.5,0,0);
  for(String mode:List.of("sidestep","low wall","back away","direct hit","lose target")){
   mob.moveTo(32.5,40,32.5,0,0);
   mob.setDeltaMovement(Vec3.ZERO);
   pig.moveTo(34.1,40.25,32.5,0,0);pig.baseTick();pig.baseTick();
   mob.setTarget(pig);mob.getNavigation().stop();
   calls.clear();
   float hp=pig.getHealth();
   for(int i=0;i<65&&(float)phase.invoke(mob,0f)<0;i++)advance.run();
   ok((float)phase.invoke(mob,0f)==0 && hp==pig.getHealth(),mode+" windup starts without instant hit");
   for(int i=0;i<15;i++){
    if(i==9)switch(mode){
     case "sidestep" -> pig.moveTo(33.7,40,33.95,0,0);
     case "low wall" -> l.setBlock(barrier,Blocks.STONE.defaultBlockState(),2);
     case "back away" -> pig.moveTo(37.5,40,32.5,0,0);
     case "lose target" -> mob.setTarget(null);
    }
    advance.run();
    if(hp!=pig.getHealth())throw new AssertionError("early drill hit at "+i);
   }
   if(mode.equals("low wall"))ok(mob.hasLineOfSight(pig),"helmet sees over cover");
   if(mode.equals("sidestep"))ok(mob.isWithinMeleeAttackRange(pig),"dodge still inside ordinary melee reach");
   advance.run();
   if(mode.equals("direct hit"))ok(hp-pig.getHealth()==8,"drill melee inflicts damage "+(hp-pig.getHealth())+" on tick 16");
   else ok(hp==pig.getHealth(),"drill misses after "+mode);
   l.setBlock(barrier,Blocks.WATER.defaultBlockState(),2);
   pig.moveTo(34.3,40,32.5,0,0);pig.invulnerableTime=0;
   ok(Collections.frequency(calls,"drill")==1,mode+" exactly one drill spinup "+calls);
   float after=pig.getHealth();
   for(int i=0;i<13;i++){advance.run();pig.invulnerableTime=0;}
   ok(after==pig.getHealth() && (float)phase.invoke(mob,0f)<0,mode+" recovery, no repeat hit");
  }
  p.submerge(false);p.submerge(false);
  ok(!tool.getItem().canAttackBlock(stone,l,block,p),"unpowered on land");
  var area=mob.getBoundingBox().inflate(2);
  mob.hurt(l.damageSources().genericKill(),2000);
  var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area);
  ok(drops.stream().anyMatch(e->e.getItem().is(item("create:mechanical_drill").getItem()))&&drops.stream().anyMatch(e->e.getItem().is(item("bellwake:reinforced_plate").getItem())),"salvage components");
  mob.discard();
 }
 static void suitStrain() throws Exception {
  var type=Class.forName("bellwake.SuitStrain");
  var ctor=type.getDeclaredConstructor(java.util.random.RandomGenerator.class);ctor.setAccessible(true);
  var tick=type.getDeclaredMethod("tick",Diving.Suit.class,Pressure.class,boolean.class);tick.setAccessible(true);
  var cue=Class.forName("bellwake.SuitStrain$Cue");
  var volume=cue.getDeclaredMethod("volume");volume.setAccessible(true);
  var pitch=cue.getDeclaredMethod("pitch");pitch.setAccessible(true);
  for(var suit:Diving.Suit.values())for(int bottom:new int[]{-64,-512}){
   int limit=Pressure.limit(suit,bottom),start=(limit*3+3)/4;
   var name=suit+" @"+limit+"m ";
   var clock=ctor.newInstance(new Random(8));
   var quiet=new Pressure(start-1,limit);
   for(int i=0;i<500;i++)if(tick.invoke(clock,suit,quiet,false)!=null)throw new AssertionError("shallow creak");
   ok(true,name+"no strain before "+start+" m");
   float prior=0;int count=0;
   for(int depth:new int[]{start,(9*limit+9)/10,limit,limit+1,(5*limit+3)/4}){
    var gauge=new Pressure(depth,limit);
    float vol=0;int events=0;int prev=-100;
    for(int i=0;i<3600;i++){
     boolean alarm=depth>limit?i%60==0:depth*10>=limit*9 && i==0;
     var sound=tick.invoke(clock,suit,gauge,alarm);
     if(sound==null)continue;
     if(depth>limit && i%60<12)throw new AssertionError("siren onset collision");
     if(i-prev<31)throw new AssertionError("stacked creaks");
     prev=i;
     vol=(float)volume.invoke(sound);
     float hz=(float)pitch.invoke(sound);
     float expected=switch(suit){case SOUNDER->1.14f;case LINEMAN->1f;case BREAKER->.86f;};
     if(Math.abs(hz-expected)>.041 || vol>.58)throw new AssertionError("mix");
     events++;
    }
    ok(events>count && vol>prior,name+"strain "+depth+" m "+events+" per 180 s, volume "+vol);
    count=events;prior=vol;
   }
   for(int i=0;i<400;i++)if(tick.invoke(clock,suit,quiet,false)!=null)throw new AssertionError("kept straining");
   ok(true,name+"silent upon rising");
   var quick=new Pressure(limit+1,limit);
   tick.invoke(clock,suit,new Pressure(start,limit),false);
   int time=0;
   while(time<80 && tick.invoke(clock,suit,quick,time++==0)==null){}
   ok(time>12 && time<=63,name+"rapid descent adjusts interval and leaves alarm onset clear");
   var extreme=new Pressure(limit*5,limit);
   int last=-1;
   for(int i=0;i<400;i++){
    var sound=tick.invoke(clock,suit,extreme,i%30==0);
    if(sound==null)continue;
    if(i%30<12 || (float)volume.invoke(sound)>.58 || (last!=-1 && i-last<34))throw new AssertionError("overload");
    last=i;
   }
   ok(last>300,name+"capped at extreme depth with oxygen alarm");
  }
 }
 static void depthSounds() throws Exception {
  suitStrain();
  leakAudio();
  var type=Class.forName("bellwake.DepthAlarm");
  var ctor=type.getDeclaredConstructor();ctor.setAccessible(true);
  var tick=type.getDeclaredMethod("tick",Pressure.class);tick.setAccessible(true);
  for(var suit:Diving.Suit.values())for(int bottom:new int[]{-64,-512}){
   int limit=Pressure.limit(suit,bottom), near=(limit*9+9)/10;
   var name=suit+" @"+limit+"m ";
   var clock=ctor.newInstance();
   var low=new Pressure(near-1,limit);
   var amber=new Pressure(near,limit);
   var max=new Pressure(limit,limit);
   var danger=new Pressure(limit+1,limit);
   ok(tick.invoke(clock,low).toString().equals("NONE"),name+"quiet on approach");
   ok(tick.invoke(clock,amber).toString().equals("LIMIT"),name+"first chime at "+near);
   for(int i=0;i<240;i++)if(!tick.invoke(clock,max).toString().equals("NONE"))throw new AssertionError(name+"chime repeats");
   ok(true,name+"no repeat at exact maximum");
   for(int i=0;i<181;i++) if(!tick.invoke(clock,danger).toString().equals(i%60==0?"ASCEND":"NONE"))throw new AssertionError(name+"timing "+i);
   ok(true,name+"urgent immediately and every 60 ticks");
   ok(tick.invoke(clock,max).toString().equals("STOP") && tick.invoke(clock,amber).toString().equals("NONE"),name+"ascending stops urgent without new chime");
   ok(tick.invoke(clock,danger).toString().equals("ASCEND") && tick.invoke(clock,new Pressure(0,limit)).toString().equals("STOP"),name+"red re-entry and surfacing");
   ok(tick.invoke(ctor.newInstance(),danger).toString().equals("ASCEND"),name+"direct entry skips amber");
   clock=ctor.newInstance();
   ok(tick.invoke(clock,amber).toString().equals("LIMIT") && tick.invoke(clock,danger).toString().equals("ASCEND"),name+"urgent replaces chime");
   clock=ctor.newInstance();
   tick.invoke(clock,amber);
   ok(tick.invoke(clock,low).toString().equals("STOP") && tick.invoke(clock,amber).toString().equals("NONE"),name+"threshold bobbing suppressed");
   for(int i=0;i<40;i++)tick.invoke(clock,low);
   ok(tick.invoke(clock,amber).toString().equals("LIMIT"),name+"rearmed after safe return");
  }
 }
 static void radar(ServerLevel l)throws Exception{
   var player=net.minecraft.world.entity.player.Player.class;
   var bands=RadarModule.class.getDeclaredMethod("bands",player,boolean.class);bands.setAccessible(true);
   var select=RadarModule.class.getDeclaredMethod("select",ServerPlayer.class,int.class);select.setAccessible(true);
   var diving=RadarModule.class.getDeclaredMethod("diving",player);diving.setAccessible(true);
   var scan=Class.forName("bellwake.OreRadar").getDeclaredMethod("scan",ServerLevel.class,BlockPos.class);scan.setAccessible(true);
   var center=new BlockPos(-16,180,-16);
   for(String suit:List.of("breaker","lineman","sounder")){
     Diver p=ready(l,suit);
     p.moveTo(-15.5,180,-15.5,0,0);
     p.submerge(true);p.submerge(true);
     ok((boolean)diving.invoke(null,p),suit+" submerged radar");
     p.getInventory().setItem(21,item("bellwake:ore_radar"));
     select.invoke(null,p,2);
     ok((int)bands.invoke(null,p,false)==1,"ore alone, missing mode rejected");
     p.setItemInHand(InteractionHand.OFF_HAND,item("bellwake:mob_radar"));
     ok((int)bands.invoke(null,p,false)==3,"ore inventory and mob offhand");
     for(int mode:new int[]{0,1,2,3,2,0}){
       select.invoke(null,p,mode);
       ok((int)bands.invoke(null,p,false)==mode && (int)bands.invoke(null,p,true)==3,"mode "+mode+" "+suit);
     }
     select.invoke(null,p,7);
     ok((int)bands.invoke(null,p,false)==0,"out of range selection rejected");
     p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);
     ok(!(boolean)diving.invoke(null,p),"broken seal disables radar");
     wear(p,suit);p.submerge(false);p.submerge(false);
     ok(!(boolean)diving.invoke(null,p),"dry disables radar");
   }
   l.setBlock(center.offset(-12,0,0),Blocks.DIAMOND_ORE.defaultBlockState(),2);
   l.setBlock(center.offset(0,-5,0),Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),2);
   l.setBlock(center.offset(0,-6,0),Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(),2);
   l.setBlock(center.offset(0,0,13),Blocks.GOLD_ORE.defaultBlockState(),2);
   l.setBlock(center.offset(10,0,10),Blocks.EMERALD_ORE.defaultBlockState(),2);
   l.setBlock(center.offset(0,2,0),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:zinc_ore")).defaultBlockState(),2);
   var hits=(List<?>)scan.invoke(null,l,center);
   System.out.println("RADAR "+hits);
   ok(hits.size()==3 && hits.getFirst().toString().contains("zinc_ore") && hits.getLast().toString().contains("diamond_ore"),"ore radius, grouping, depth, negative chunk border and Create zinc");
   var pulse=Class.forName("bellwake.OreRadar$Pulse");
   var ctor=pulse.getDeclaredConstructors()[0];ctor.setAccessible(true);
   var data=ctor.newInstance(l.dimension().location(),hits);
   var field=pulse.getDeclaredField("CODEC");field.setAccessible(true);
   var codec=(net.minecraft.network.codec.StreamCodec)field.get(null);
   var buf=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
   codec.encode(buf,data);
   ok(codec.decode(buf).equals(data) && buf.readableBytes()==0,"registry pulse network roundtrip");
   buf.release();
   for(int dx=-8;dx<=8;dx+=4)for(int dz=-8;dz<=8;dz+=4)
      l.setBlock(center.offset(dx,0,dz),((dx+dz)%8==0?Blocks.REDSTONE_ORE:Blocks.GOLD_ORE).defaultBlockState(),2);
   ok(((List<?>)scan.invoke(null,l,center)).size()==12,"ore packet cap");
 }

 static void city(ServerLevel l) throws Exception {
  var base=new BlockPos(128,154,128);
  var origin=base.offset(24,-1,20);
  for(int x=7;x<=15;x++)for(int z=7;z<=14;z++)l.getChunk(x,z);
  var player=origin.offset(0,8,68);
  var cmd=l.getServer().createCommandSourceStack().withLevel(l).withPosition(Vec3.atCenterOf(player));
  l.getServer().getCommands().performPrefixedCommand(cmd,"place template bellwake:city/south_gate ~-24 ~-7 ~-88");
  var relay=origin.offset(65,5,-5);
  var hatch=relay.west();
  if(!(l.getBlockState(relay).getBlock() instanceof Relay))throw new AssertionError("city command "+l.getBlockState(relay));
  if(l.getBlockState(hatch).getValue(TrapDoorBlock.OPEN)||!l.getFluidState(hatch).isSource())throw new AssertionError("city latch");
  var tech=equipped(l,"breaker","repair_fork");
  tech.moveTo(relay.getX()+.5,relay.getY()+3-tech.getEyeHeight(),relay.getZ()+.5,0,90);
  if(!Tools.activate(tech)||!l.getBlockState(hatch).getValue(TrapDoorBlock.OPEN)||!l.getBlockState(relay.east()).getValue(RedstoneLampBlock.LIT))throw new AssertionError("city fork "+l.getBlockState(hatch));
  var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(origin.offset(64,2,-9));
  if(chest==null||java.util.stream.IntStream.range(0,27).noneMatch(i->chest.getItem(i).is(Items.WRITTEN_BOOK)))throw new AssertionError("no shift book");
  for(int x=3;x<=15;x++)for(int z=3;z<=14;z++)l.getChunk(x,z);
  var mid=cmd.withPosition(Vec3.atCenterOf(origin.offset(0,8,0)));
  for(int x=-34;x<=-12;x++)for(int y=24;y<=29;y++)for(int z=-55;z<=-47;z++)
    l.setBlock(origin.offset(x,y,z),Blocks.WATER.defaultBlockState(),18);
  l.getServer().getCommands().performPrefixedCommand(mid,"place template bellwake:city/north_line ~-86 ~-7 ~-74");
  if(!l.getBlockState(hatch).getValue(TrapDoorBlock.OPEN)||l.getBlockEntity(chest.getBlockPos())!=chest)throw new AssertionError("pump reset");
  for(var pos:java.util.List.of(origin.offset(-69,7,-15),origin.offset(-15,26,-49))){
   var box=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(pos);
   if(box==null||java.util.stream.IntStream.range(0,27).noneMatch(i->box.getItem(i).is(Items.WRITTEN_BOOK)))throw new AssertionError("book "+pos);
  }
  var seed=origin.offset(-70,12,-13);
  var gardener=equipped(l,"breaker","repair_fork");
  gardener.moveTo(seed.getX()+.5,seed.getY()+3-gardener.getEyeHeight(),seed.getZ()+.5,0,90);
  if(!Tools.activate(gardener)||!l.getBlockState(seed.east()).getValue(TrapDoorBlock.OPEN)||!l.getBlockState(seed.west()).getValue(RedstoneLampBlock.LIT))throw new AssertionError("bank "+l.getBlockState(seed));
  var tap=origin.offset(-31,26,-52);
  var keeper=equipped(l,"breaker","repair_fork");
  keeper.moveTo(tap.getX()+.5,tap.getY()+.5-keeper.getEyeHeight(),tap.getZ()+3.5,180,0);
  if(!Tools.activate(keeper))throw new AssertionError("windows "+l.getBlockState(tap));
  for(int i=1;i<=14;i++){
   var pos=tap.east(i);
   if(i%6==2){
    if(!l.getBlockState(pos.above()).getValue(RedstoneLampBlock.LIT)||!l.getBlockState(pos.south()).getValue(TrapDoorBlock.OPEN))throw new AssertionError("window "+i+" "+l.getBlockState(pos.south()));
   }else{
    var r=l.getBlockState(pos);
    if(!r.is(Blocks.REPEATER)||!l.hasNeighborSignal(pos))throw new AssertionError("channel "+i+" "+r);
    r.tick(l,pos,l.random);
   }
  }
  var orchardBox=l.getBlockEntity(origin.offset(-69,7,-15));
  var keeperBox=l.getBlockEntity(origin.offset(-15,26,-49));
  l.getServer().getCommands().performPrefixedCommand(mid,"place template bellwake:city/clockworks ~-72 ~-6 ~-16");
  if(!l.getBlockState(hatch).getValue(TrapDoorBlock.OPEN)||!l.getBlockState(seed.east()).getValue(TrapDoorBlock.OPEN)
     ||l.getBlockEntity(chest.getBlockPos())!=chest||l.getBlockEntity(orchardBox.getBlockPos())!=orchardBox
     ||l.getBlockEntity(keeperBox.getBlockPos())!=keeperBox)throw new AssertionError("clockworks reset a district");
  var book=(net.minecraft.world.level.block.entity.ChestBlockEntity)l.getBlockEntity(origin.offset(0,32,4));
  var loot=java.util.stream.IntStream.range(0,27).mapToObj(book::getItem).filter(it->!it.isEmpty()).toList();
  if(loot.size()!=2||loot.stream().noneMatch(it->it.is(Items.WRITTEN_BOOK))||loot.stream().noneMatch(it->it.is(item("create:cuckoo_clock").getItem())))throw new AssertionError("clock rewards "+loot);
  System.out.println("CITY UPGRADE VERIFIED both hatches, three inventories, clock and book");
  for(int x=-74;x<=-67;x++)for(int y=8;y<=14;y++)for(int z=-17;z<=-11;z++)l.setBlock(origin.offset(x,y,z),Blocks.WATER.defaultBlockState(),18);
  for(int x=-4;x<=4;x++)for(int y=29;y<=36;y++)for(int z=9;z<=17;z++)l.setBlock(origin.offset(x,y,z),Blocks.WATER.defaultBlockState(),18);
  l.getServer().getCommands().performPrefixedCommand(mid,"place template bellwake:city/bellwake ~-86 ~-7 ~-74");
  for(var pos:java.util.List.of(tap,seed,relay))if(!(l.getBlockState(pos).getBlock() instanceof Relay)||l.getBlockState(pos).getValue(RedstoneLampBlock.LIT))throw new AssertionError("full city "+pos);

  System.out.println("CITY NORTH VERIFIED extension, both books, active pump preserved, seed hatch, underwater repeater line and three shutters, full placement");
  System.out.println("CITY VERIFIED command, waterlogged hatch, Repair Fork, redstone lamp, shift book");
 }
 static class Rider extends net.minecraft.world.entity.player.Player {
  Rider(ServerLevel l){super(l,new BlockPos(71,150,71),0,new GameProfile(UUID.randomUUID(),"Rider"));}
  public boolean isSpectator(){return false;}
  public boolean isCreative(){return false;}
 }
 static void bellTest(ServerLevel l)throws Exception{
  var pos=new BlockPos(71,153,71);
  l.getChunk(4,4);
  var manager=ServerLevel.class.getDeclaredField("entityManager");manager.setAccessible(true);
  ((net.minecraft.world.level.entity.PersistentEntitySectionManager<?>)manager.get(l)).updateChunkStatus(new net.minecraft.world.level.ChunkPos(pos),net.minecraft.server.level.FullChunkStatus.ENTITY_TICKING);
  var winch=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:bell_winch"));
  for(var b:BlockPos.betweenClosed(pos.offset(-3,-15,-3),pos.offset(5,2,3)))
   l.setBlock(b,b.getY()<=138?Blocks.STONE.defaultBlockState():b.getY()<=150?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState(),18);
  l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
  l.setBlockAndUpdate(pos,winch.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
  var drive=(bellwake.BellWinch.Drive)l.getBlockEntity(pos);
  for(int i=1;i<=3;i++){
    var part=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:"+(i==1?"shaft":i==2?"gearshift":"creative_motor"))).defaultBlockState();
    l.setBlockAndUpdate(pos.east(i),i==3?part.setValue(BlockStateProperties.FACING,Direction.WEST):part.setValue(BlockStateProperties.AXIS,Direction.Axis.X));
  }
  Runnable turn=()->{for(int i=3;i>=0;i--)((KineticBlockEntity)l.getBlockEntity(pos.east(i))).tick();};
  var area=new net.minecraft.world.phys.AABB(pos).inflate(16);
  for(int t=0;t<30;t++)turn.run();
  ok(l.getEntitiesOfClass(bellwake.DivingBell.class,area).isEmpty(),"bell blocked placement");
  ok(drive.calculateStressApplied()>0 && drive.getSpeed()!=0,"bell shaft turns "+drive.getSpeed()+" stress "+drive.calculateStressApplied());
  l.setBlockAndUpdate(pos.below(),Blocks.AIR.defaultBlockState());
  for(int t=0;t<23;t++)turn.run();
  var bells=l.getEntitiesOfClass(bellwake.DivingBell.class,area);
  ok(bells.size()==1,"one bell docked");
  var bell=bells.getFirst();
  var center=bell.position();
  var box=bell.getBoundingBox().inflate(bell.getPickRadius());
  var wall=box.clip(center.add(0,1.35,2),center.add(0,1.35,0));
  ok(wall.isPresent() && wall.get().z-center.z>1.14 && wall.get().z-center.z<1.20,"bell glass hit follows pane "+wall);
  ok(box.clip(center.add(1.45,2.80,-2),center.add(1.45,2.80,2)).isEmpty(),"bell aim clears roof corners");
  var probe=new net.minecraft.world.phys.AABB(1.28,2.76,1.28,1.48,2.9,1.48).move(center);
  var obstacles=l.getEntityCollisions(null,probe);
  ok(!obstacles.isEmpty() && obstacles.stream().noneMatch(v->net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(v,net.minecraft.world.phys.shapes.Shapes.create(probe),net.minecraft.world.phys.shapes.BooleanOp.AND)),"bell movement clears empty corners");
  var hitProbe=new net.minecraft.world.phys.AABB(-.1,1,.95,.1,1.4,1.2).move(center);
  ok(l.getEntityCollisions(null,hitProbe).stream().anyMatch(v->net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(v,net.minecraft.world.phys.shapes.Shapes.create(hitProbe),net.minecraft.world.phys.shapes.BooleanOp.AND)),"bell cabin blocks swimmers");
  ok(!box.contains(center.add(-1.48,.93,0)) && !box.contains(center.add(1.46,.95,.19)) && !box.contains(center.add(0,2.48,1.41)) && !box.contains(center.add(.98,1.60,1.04)),"bell missing upgrades leave space");
  for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
   var drum=winch.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir).getShape(l,pos);
   var across=dir.getAxis()==net.minecraft.core.Direction.Axis.X;
   var bearing=net.minecraft.world.phys.shapes.Shapes.box(across?0:.44,.44,across?.44:0,.56,.56,.56);
   ok(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(drum,bearing,net.minecraft.world.phys.shapes.BooleanOp.AND) && drum.min(net.minecraft.core.Direction.Axis.Y)==-.0625 && !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(drum,net.minecraft.world.phys.shapes.Shapes.box(0,.2,0,.02,.8,.02),net.minecraft.world.phys.shapes.BooleanOp.AND),"bell drum margins and shaft "+dir);
   for(String key:List.of("bell_winch","swing_crane","telescopic_crane_boom")){
    var base=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:"+key)).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
    var profile=base.getShape(l,pos);
    var origin=net.minecraft.world.phys.Vec3.atCenterOf(pos);
    var radial=net.minecraft.world.phys.Vec3.atLowerCornerOf(dir.getClockWise().getNormal());
    var axial=net.minecraft.world.phys.Vec3.atLowerCornerOf(dir.getNormal());
    for(int offset:new int[]{-17,0,17}){
     double radius=offset==0?5:6;
     var centerLine=origin.add(axial.scale(offset/64.));
     for(double h:new double[]{-3,0,3}){
      var end=centerLine.add(0,h/16.,0);
      var hit=profile.clip(end.add(radial.scale(.7)),end,pos);
      double expected=Math.sqrt(radius*radius-h*h)/16;
      if(hit==null||Math.abs(hit.getLocation().distanceTo(end)-expected)>.006)throw new AssertionError("winch ray "+key+" "+dir+" "+hit);
      var collision=base.getCollisionShape(l,pos);
      for(int sign:new int[]{-1,1}){
       var pt=end.add(radial.scale(expected+sign*.03)).subtract(pos.getX(),pos.getY(),pos.getZ());
       if(collision.toAabbs().stream().anyMatch(bb->bb.contains(pt))!=(sign<0))throw new AssertionError("winch clearance "+key+" "+dir);
      }
     }
    }
    ok(true,"winch round drum, rim and side clearance "+key+" "+dir);
   }
  }
  Runnable step=()->{turn.run();bell.tickCount++;bell.tick();};
  for(int t=0;t<180;t++)step.run();
  var a=new Rider(l);wear(a,"sounder");tank(a,8,"copper",55);var b=new Rider(l);
  a.moveTo(71,150,71,0,0);b.moveTo(71,150,72,0,0);
  var hand=InteractionHand.MAIN_HAND;
  ok(bell.interact(a,hand).consumesAction() && bell.interact(b,hand).consumesAction() && !bell.interact(new Rider(l),hand).consumesAction(),"bell two seats");
  var shift=bell.getClass().getDeclaredMethod("shift",net.minecraft.world.entity.player.Player.class);shift.setAccessible(true);
  var air=bell.getClass().getDeclaredMethod("air");air.setAccessible(true);
  var state=bell.getClass().getDeclaredMethod("state");state.setAccessible(true);
  var edit=bellwake.BellWinch.class.getDeclaredMethod("configure",net.minecraft.world.entity.player.Player.class,BlockPos.class,int.class);edit.setAccessible(true);
  var operator=new Rider(l);
  operator.moveTo(71,153,73,0,0);
  var gearClass=Class.forName("bellwake.BellEquipment");
  var action=Class.forName("bellwake.BellEquipment$Action");
  var use=gearClass.getDeclaredMethod("request",net.minecraft.world.entity.player.Player.class,BlockPos.class,action,int.class);use.setAccessible(true);
  var ops=action.getEnumConstants();
  var access=drive.getClass().getDeclaredField("gear");access.setAccessible(true);
  var gear=access.get(drive);
  var storage=gearClass.getDeclaredField("cargo");storage.setAccessible(true);
  var locker=(net.minecraft.world.SimpleContainer)storage.get(gear);
  var lit=gearClass.getDeclaredMethod("lit");lit.setAccessible(true);
  var cd=gearClass.getDeclaredMethod("cooldown");cd.setAccessible(true);
  var charge=gearClass.getDeclaredMethod("percent");charge.setAccessible(true);
  var flags=gearClass.getDeclaredMethod("mask");flags.setAccessible(true);
  // Manual air transfer uses the same request handler as the cabin screen.
  var refill=ops[11];
  var reserveField=bell.getClass().getDeclaredField("reserve");reserveField.setAccessible(true);
  var refresh=bell.getClass().getDeclaredMethod("syncAir");refresh.setAccessible(true);
  int priorAir=reserveField.getInt(bell);
  reserveField.setInt(bell,913);refresh.invoke(bell);
  var spare=tank(operator,0,"copper",110);
  use.invoke(null,operator,pos,refill,0);
  ok(BacktankUtil.getAir(spare)==110 && reserveField.getInt(bell)==913,"bell refill denied to dockside operator");
  operator.setItemInHand(hand,ItemStack.EMPTY);
  var donor=tank(b,0,"copper",24);
  var other=item("create:netherite_backtank");other.set(AllDataComponents.BACKTANK_AIR,80);
  b.setItemInHand(InteractionHand.OFF_HAND,other);
  use.invoke(null,b,pos,refill,2);
  use.invoke(null,b,pos.east(),refill,0);
  ok(reserveField.getInt(bell)==913 && BacktankUtil.getAir(donor)==24,"bell refill rejects invalid hand and wrong anchor");
  use.invoke(null,a,pos,refill,0);
  ok(BacktankUtil.getAir(a.getInventory().getItem(8))==55 && reserveField.getInt(bell)==913,"bell refill ignores inventory tanks");
  var rescueCan=item("bellwake:emergency_ascent");rescueCan.set(AllDataComponents.BACKTANK_AIR,40);
  a.setItemInHand(hand,rescueCan);
  use.invoke(null,a,pos,refill,0);
  ok(reserveField.getInt(bell)==913 && BacktankUtil.getAir(rescueCan)==40,"bell refill keeps ascent reserve isolated");
  a.setItemInHand(hand,ItemStack.EMPTY);
  use.invoke(null,b,pos,refill,0);
  ok((int)flags.invoke(gear)==0 && reserveField.getInt(bell)==1393 && (int)air.invoke(bell)==70 && BacktankUtil.getAir(donor)==0 && BacktankUtil.getAir(other)==80 && b.getMainHandItem()==donor,"bell refill unsuited passenger copper tank, no upgrades and no offhand drain");
  use.invoke(null,b,pos,refill,0);
  ok(reserveField.getInt(bell)==1393 && BacktankUtil.getAir(other)==80,"bell refill repeated empty-hand request never switches tanks");
  use.invoke(null,b,pos,refill,1);
  ok(BacktankUtil.getAir(other)==30 && reserveField.getInt(bell)==2393 && (int)air.invoke(bell)==120,"bell refill netherite offhand preserves fractional reserve and unused air");
  use.invoke(null,b,pos,refill,1);
  ok(BacktankUtil.getAir(other)==30 && reserveField.getInt(bell)==2393,"bell refill full indicator blocks excess spend");
  b.setItemInHand(hand,ItemStack.EMPTY);b.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
  reserveField.setInt(bell,priorAir);refresh.invoke(bell);
  var kits=List.of("bellwake:bell_floodlights","bellwake:bell_sonar","bellwake:bell_locker","bellwake:bell_ballast","bellwake:bell_umbilical","bellwake:bell_claw","bellwake:bell_legs","bellwake:bell_blackout","bellwake:bell_instruments");
  for(int i=0;i<kits.size();i++){
   operator.getInventory().setItem(i,item(kits.get(i)));
   use.invoke(null,operator,pos,ops[0],i);
   ok(operator.getInventory().getItem(i).isEmpty(),"bell fitted "+kits.get(i));
  }
  ok((int)flags.invoke(gear)==511 && (boolean)lit.invoke(gear),"bell lamps on with shaft power");
  ok(box.contains(center.add(-1.48,.93,0)),"bell locker latch target");
  ok(box.contains(center.add(1.46,.95,.19)),"bell ballast target");
  ok(box.contains(center.add(0,2.48,1.41)),"bell sonar target");
  ok(box.contains(center.add(.98,1.60,1.04)),"bell light target");
  var eye=center.add(-3,.93,0);
  var hit=net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(operator,eye,center.add(0,.93,0),area,e->e==bell,25);
  ok(hit!=null && hit.getLocation().x-center.x< -1.46,"bell actual pick hits locker");
  ok(bell.getPickRadius()==0,"bell picking retains precise shape");
  use.invoke(null,b,pos,ops[2],0);
  ok((boolean)lit.invoke(gear),"bell passenger cannot toggle lamp");
  use.invoke(null,a,pos,ops[2],0);
  ok(!(boolean)lit.invoke(gear),"bell pilot toggles lamp");
  use.invoke(null,a,pos,ops[2],0);
  use.invoke(null,b,pos,ops[3],1);
  ok((int)cd.invoke(gear)==120,"bell shared sonar cooldown");
  locker.setItem(12,new ItemStack(Items.DIAMOND,7));
  use.invoke(null,operator,pos,ops[1],2);
  ok((int)flags.invoke(gear)==511 && locker.stillValid(a),"bell locker removal interlock");
  for(int i=0;i<420;i++)step.run();
  ok((int)charge.invoke(gear)==100,"bell ballast charges from shaft");
  var wire=drive.getUpdateTag(l.registryAccess());
  ok(wire.getBoolean("Loaded") && wire.getInt("Gear")==511 && !wire.contains("Locker") && !wire.contains("Modules"),"bell sync sends equipment status without cargo contents");
  var savedDrive=drive.saveWithoutMetadata(l.registryAccess());
  var copy=((net.minecraft.world.level.block.EntityBlock)winch).newBlockEntity(pos,l.getBlockState(pos));
  copy.loadWithComponents(savedDrive,l.registryAccess());
  var copyGear=access.get(copy);
  ok((int)flags.invoke(copyGear)==511 && (int)charge.invoke(copyGear)==100 && ((net.minecraft.world.SimpleContainer)storage.get(copyGear)).getItem(12).getCount()==7,"bell modules, locker slots and charge persist");
  var rigField=bell.getClass().getDeclaredField("rig");rigField.setAccessible(true);
  var rig=rigField.get(bell);
  var feet=rig.getClass().getDeclaredMethod("feet");feet.setAccessible(true);
  var stroke=rig.getClass().getDeclaredMethod("stroke");stroke.setAccessible(true);
  var red=gearClass.getDeclaredMethod("red");red.setAccessible(true);
  var autoLand=gearClass.getDeclaredMethod("autoLand");autoLand.setAccessible(true);
  ok((boolean)autoLand.invoke(copyGear) && !(boolean)red.invoke(gear),"bell saved auto landing and standby lamps");
  use.invoke(null,b,pos,ops[9],7);
  ok(!(boolean)red.invoke(gear),"bell passenger cannot test blackout lamps");
  use.invoke(null,a,pos,ops[9],7);
  ok((boolean)red.invoke(gear),"bell blackout test mode");
  l.getServer().getWorldData().overworldData().setGameTime(l.getGameTime()+62);
  ok(!(boolean)red.invoke(gear),"bell blackout test expires");
  use.invoke(null,b,pos,ops[8],6);
  ok((boolean)autoLand.invoke(gear),"bell passenger cannot disarm legs");
  use.invoke(null,a,pos,ops[8],6);
  ok(!(boolean)autoLand.invoke(gear),"bell landing disabled");
  var looks=List.of("black","white","yellow","blue","red","orange","cyan","purple","brown");
  var orig=l.getBlockState(pos);
  ok(orig.toString().contains("finish=black"),"bell default finish");
  int full=(int)air.invoke(bell);
  for(int i=0;i<looks.size();i++){
   edit.invoke(null,operator,pos,i);
   var painted=l.getBlockState(pos);
   ok(painted.toString().contains("finish="+looks.get(i))&&painted.getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.EAST,"bell finish "+looks.get(i));
   var drop=Block.getDrops(painted,l,pos,drive,operator,new ItemStack(Items.IRON_PICKAXE)).getFirst();
   var data=drop.getOrDefault(net.minecraft.core.component.DataComponents.BLOCK_STATE,net.minecraft.world.item.component.BlockItemStateProperties.EMPTY);
   ok(data.apply(orig)==painted,"bell recovered finish "+looks.get(i));
   step.run();
   ok(l.getBlockEntity(pos)==drive && drive.getSpeed()!=0 && bell.getPassengers().size()==2 && !bell.isRemoved() && (int)air.invoke(bell)==full && bell.getY()==150,"bell network and riders retained "+looks.get(i));
  }
  var last=l.getBlockState(pos);
  for(int invalid:new int[]{-2,9,127})edit.invoke(null,operator,pos,invalid);
  operator.moveTo(77,153,77,0,0);
  edit.invoke(null,operator,pos,2);
  ok(l.getBlockState(pos)==last,"bell reject invalid and distant finish changes");
  operator.moveTo(71,153,73,0,0);
  edit.invoke(null,operator,pos,-1);
  shift.invoke(bell,b);for(int t=0;t<10;t++)step.run();
  ok(bell.getY()==150,"bell second rider cannot drive");
  use.invoke(null,a,pos,ops[10],8);
  int n=0;
  while(bell.getY()>146 && n++<600)step.run();
  ok(locker.stillValid(b) && !locker.stillValid(operator),"bell locker at depth is rider-only");
  use.invoke(null,b,pos,ops[5],3);
  ok((int)charge.invoke(gear)==100,"bell passenger cannot release ballast");
  ok(bell.getY()<=146&&bell.getY()>=145.5,"bell moves under motor "+bell.getY());
  shift.invoke(bell,a);
  double held=bell.getY();
  edit.invoke(null,operator,pos,3);
  for(int t=0;t<20;t++)step.run();
  ok(held==bell.getY() && bell.getPassengers().size()==2 && l.getBlockState(pos).toString().contains("finish=blue"),"bell finish change underwater holds position");
  bell.positionRider(a);bell.positionRider(b);
  a.baseTick();a.baseTick();b.baseTick();b.baseTick();
  ok(a.getVehicle()==bell && b.getVehicle()==bell&&a.isUnderWater()&&b.isUnderWater()&&Math.abs(a.getX()-b.getX())>.9,"bell underwater seating "+a.position()+" "+b.position());
  b.setAirSupply(14);ticks(a,40);ticks(b,40);
  ok(BacktankUtil.getAir(a.getInventory().getItem(8))==55 && b.getAirSupply()==300,"bell air protects unsuited passenger and preserves tank");
  use.invoke(null,a,pos,ops[6],4);
  var breathing=rig.getClass().getDeclaredMethod("breathing",net.minecraft.world.entity.player.Player.class);breathing.setAccessible(true);
  a.stopRiding();
  a.moveTo(72,146,71,0,0);
  ok((boolean)breathing.invoke(null,a),"bell hose supplies suited diver outside");
  ticks(a,45);
  ok(BacktankUtil.getAir(a.getInventory().getItem(8))==55,"bell hose preserves tank");
  a.moveTo(104,146,71,0,0);
  ok(!(boolean)breathing.invoke(null,a),"bell hose beyond 32 m");
  a.moveTo(72,146,71,0,0);
  l.setBlockAndUpdate(pos.above(),Blocks.STONE.defaultBlockState());
  ok(!(boolean)breathing.invoke(null,a),"bell blocked intake stops hose");
  b.stopRiding();
  bell.interact(a,hand);bell.interact(b,hand);bell.positionRider(a);bell.positionRider(b);
  int stored=(int)air.invoke(bell);
  for(int t=0;t<40;t++)step.run();
  ok(stored-(int)air.invoke(bell)==4,"bell shared air reserve, two riders");
  var pilotTank=tank(a,0,"copper",51);
  float speedBefore=drive.getSpeed();
  drive.setSpeed(0);
  use.invoke(null,a,pos,refill,0);
  ok((int)air.invoke(bell)==120 && reserveField.getInt(bell)==2400 && BacktankUtil.getAir(pilotTank)==47 && (int)charge.invoke(gear)==100,"bell refill at depth without power or intake, ballast unaffected");
  use.invoke(null,a,pos,refill,0);
  ok(BacktankUtil.getAir(pilotTank)==47,"bell full reserve charges nothing");
  a.setItemInHand(hand,ItemStack.EMPTY);
  drive.setSpeed(speedBefore);
  l.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
  shift.invoke(bell,a);for(int t=0;t<8;t++)step.run();
  ok(bell.getY()>held,"bell instrument clutch and raise");
  l.setBlockAndUpdate(pos.east(2).above(),Blocks.REDSTONE_BLOCK.defaultBlockState());
  l.getBlockState(pos.east(2)).tick(l,pos.east(2),l.random);
  double before=bell.getY();
  for(int t=0;t<14;t++)step.run();
  ok(bell.getY()<before,"bell reverses via real Create Gearshift");
  for(int t=0;t<800;t++)step.run();
  ok(bell.getY()>=139 && bell.getY()<139.51 && (int)state.invoke(bell)==5,"bell stops over seabed "+bell.getY());
  var tag=bell.saveWithoutId(new net.minecraft.nbt.CompoundTag());
  var restored=(bellwake.DivingBell)bell.getType().create(l);restored.load(tag);
  ok(restored.getY()==bell.getY() && air.invoke(restored).equals(air.invoke(bell)),"bell saved height and reserve");
  shift.invoke(bell,a);
  for(int t=0;t<800;t++)step.run();
  ok(bell.getY()==150&&l.getEntitiesOfClass(bellwake.DivingBell.class,area).size()==1,"bell returns to dock");
  use.invoke(null,a,pos,ops[8],6);
  use.invoke(null,a,pos,ops[10],8);
  for(int i=0;i<500;i++)step.run();
  ok((int)feet.invoke(rig)!=0 && bell.getY()>140.3 && bell.getY()<=140.51,"bell auto landing at "+bell.getY());
  var loose=new net.minecraft.world.entity.item.ItemEntity(l,71.5,139.18,71.5,new ItemStack(Items.EMERALD,3));l.addFreshEntity(loose);
  var reserved=new net.minecraft.world.entity.item.ItemEntity(l,71.4,139.18,71.5,new ItemStack(Items.GOLD_INGOT,2));reserved.setTarget(UUID.randomUUID());l.addFreshEntity(reserved);
  use.invoke(null,b,pos,ops[7],5);
  ok((int)stroke.invoke(rig)==0,"bell passenger cannot launch claw");
  use.invoke(null,a,pos,ops[7],5);
  ok((int)stroke.invoke(rig)>0,"bell claw extends");
  double hold=bell.getY();shift.invoke(bell,a);
  for(int i=0;i<80;i++)step.run();
  ok(loose.isRemoved() && !reserved.isRemoved() && locker.countItem(Items.EMERALD)==3 && (int)stroke.invoke(rig)==0 && bell.getY()==hold,"bell claw retrieves only eligible drops, locks motion, retracts");
  use.invoke(null,a,pos,ops[10],8);
  for(int i=0;i<500;i++)step.run();
  ok(bell.getY()==150 && (int)feet.invoke(rig)==0,"bell landing legs retract before ascent");
  for(int i=0;i<27;i++)if(locker.getItem(i).isEmpty())locker.setItem(i,new ItemStack(Items.STONE,64));
  use.invoke(null,a,pos,ops[7],5);
  ok((int)stroke.invoke(rig)==0,"bell full locker prevents launch");
  locker.removeItemType(Items.STONE,64*27);
  a.stopRiding();b.stopRiding();
  var salvager=new Diver(l);
  salvager.moveTo(71.5,150,71.5,0,0);
  var platePos=new BlockPos(71,146,71);
  var plate=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:iron_plating"));
  l.setBlockAndUpdate(platePos,plate.defaultBlockState());
  salvager.setItemInHand(hand,new ItemStack(Items.DIAMOND_PICKAXE));
  var tip=net.minecraft.world.phys.Vec3.atBottomCenterOf(platePos.above());
  var strike=new net.minecraft.world.phys.BlockHitResult(tip,net.minecraft.core.Direction.UP,platePos,false);
  var grab=rig.getClass().getDeclaredMethod("grab",net.minecraft.world.entity.player.Player.class,gearClass,net.minecraft.world.phys.Vec3.class,net.minecraft.world.phys.BlockHitResult.class);grab.setAccessible(true);
  grab.invoke(rig,salvager,gear,tip,strike);
  ok(!l.getBlockState(platePos).is(plate) && locker.countItem(plate.asItem())>0,"bell claw extracts hull via player tool into locker "+l.getBlockState(platePos)+" drops="+locker.countItem(plate.asItem()));
  edit.invoke(null,operator,pos,-1);
  for(int i=0;i<10;i++)step.run();
  ok(bell.getY()<150 && !bell.isVehicle(),"bell empty winch controls");
  var passenger=new Rider(l);passenger.moveTo(71,150,71,0,0);
  ok(bell.interact(passenger,hand).consumesAction(),"bell reboard");
  var helper=new Rider(l);helper.moveTo(71,150,71,0,0);
  ok(bell.interact(helper,hand).consumesAction(),"bell second emergency rider");
  for(int i=0;i<180;i++)step.run();
  l.removeBlock(pos.east(),false);
  drive.setSpeed(0);
  ok(!(boolean)lit.invoke(gear) && (boolean)red.invoke(gear),"bell blackout lights on and floodlights off after power loss");
  use.invoke(null,passenger,pos,ops[5],3);
  ok((int)charge.invoke(gear)==0 && (int)state.invoke(bell)==6,"bell ballast release without shaft");
  for(int i=0;i<50;i++){bell.tickCount++;bell.tick();}
  ok(bell.getY()==150 && bell.getPassengers().size()==2 && (int)charge.invoke(gear)==0,"bell unpowered emergency return with both riders");
  use.invoke(null,operator,pos,ops[1],0);
  ok((int)flags.invoke(gear)==510 && operator.getInventory().contains(item(kits.getFirst())),"bell recovered light module");
  bell.setPos(bell.getX(),126,bell.getZ());
  for(int y=126;y<=138;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setBlock(new BlockPos(71+x,y,71+z),Blocks.WATER.defaultBlockState(),18);
  l.setBlock(new BlockPos(71,132,71),Blocks.STONE.defaultBlockState(),18);
  var blow=bell.getClass().getDeclaredMethod("blow");blow.setAccessible(true);
  blow.invoke(bell);
  for(int i=0;i<6;i++){bell.tickCount++;bell.tick();}
  ok(bell.getY()>127 && bell.getBoundingBox().maxY<=132 && (int)state.invoke(bell)==5,"bell fast emergency ascent stops below obstruction");
  l.removeBlock(pos,false);
  ok(locker.isEmpty() && !locker.stillValid(passenger) && l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==7,"bell cargo drops once");
  ok(!passenger.isPassenger()&&bell.isRemoved()&&!a.isPassenger()&&!b.isPassenger(),"bell winch removal releases riders");
 }
 static void tests(ServerLevel l) throws Exception {
  bellTest(l);AbyssCheck.run(l);PressureRigCheck.run(l);EmergencyCheck.run(l);RestorationCheck.run(l);
  city(l);
  radar(l);
  ok(net.neoforged.fml.ModList.get().getModContainerById("bellwake").orElseThrow().getModInfo().getVersion().toString().equals("13.16.Beta.1"),"Bellwake version 13.16.Beta.1");
  CraneCheck.run(l);
  hybridTests(l);
  shipColumns(l);
  columns(l);
  dredge(l);
  depthSounds();
  ok(net.neoforged.fml.ModList.get().getModContainerById("bellwake").orElseThrow().getModInfo().getDisplayName().equals("Create: Bellwake"),"Create: Bellwake display name and preserved registry namespace");
  creativeTabTests(l);
  try{rescue(l);}catch(Exception ex){throw new RuntimeException(ex);}
  lampTests(l);
  goggles(l);
  leaks(l);
  pressureTests(l);
  var heard=new ArrayList<String>();
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event)->{
    var id=event.getSound().value().getLocation();
    if(id.getNamespace().equals("bellwake"))heard.add(id.getPath());
  });
  ok(BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id->id.getNamespace().equals("bellwake")).map(id->id.getPath()).collect(java.util.stream.Collectors.toSet()).equals(Set.of("sounder.breath","sounder.step","sounder.tool","breaker.breath","breaker.step","breaker.tool","lineman.breath","lineman.step","lineman.tool","oxygen.low","oxygen.empty","sounder.land","breaker.land","lineman.land","ambient.current","ambient.hull","ambient.chain","ambient.vent","rescue.deploy","rescue.rise","rescue.surface","rescue.blocked","pressure.limit","pressure.ascend","pressure.creak","pressure.glass_1","pressure.glass_2","pressure.glass_3","pressure.glass_4","pressure.glass_5","pressure.glass_6","pressure.drip","pressure.trickle","pressure.spray","dredgeback.call","dredgeback.groan","dredgeback.step","dredgeback.breath","dredgeback.drill","auger.lock","auger.start","auger.run","auger.brake","auger.chip","auger.ore","auger.stall","radar.switch","radar.sweep","radar.ore","radar.life","radar.threat","bell.switch","bell.board","bell.engage","bell.drive","bell.brake","bell.impact","bell.dock","bell.vent","bell.bubbles","bell.warning","bell.knock","station.pressure","station.breach","station.glass","station.hull","station.pop","station.pipes","deep.water","deep.call","deep.clicks","deep.plume","deep.rumble","deep.knock","radar.return","deep.hollowray","bell.haul","black_box.tug","black_box.liner","black_box.survey","black_box.cable","black_box.paddle")),"82 registered sound events match assets");
  var pos=new BlockPos(32,91,35);
  l.getChunkAt(pos);
  var count=l.getRecipeManager().getRecipes().stream().filter(r->r.id().getNamespace().equals("bellwake")).count();
  ok(count==292,"292 Bellwake recipes loaded ("+count+")");
  var manager=l.getRecipeManager();
  var tiers=List.of("create:copper_sheet","bellwake:reinforced_plate","bellwake:abyssal_plate");
  for(int i=0;i<3;i++){
   String suit=List.of("sounder","lineman","breaker").get(i);
   if(i>0){
    var plate=manager.byKey(ResourceLocation.parse(tiers.get(i))).orElseThrow().value();
    var materials=i==1?List.of("create:iron_sheet","create:iron_sheet","create:brass_sheet"):List.of(tiers.get(1),"create:sturdy_sheet");
    ok(BuiltInRegistries.RECIPE_TYPE.getKey(plate.getType()).toString().equals(i==1?"create:compacting":"create:deploying") &&
       ItemStack.matches(plate.getResultItem(l.registryAccess()),item(tiers.get(i))) &&
       plate.getIngredients().size()==materials.size(),suit+" machine and plate");
    for(int j=0;j<materials.size();j++) ok(plate.getIngredients().get(j).test(item(materials.get(j))),suit+" material "+j);
   }
   for(var piece:List.of("helmet","chestplate","leggings","boots")){
    var id=ResourceLocation.parse("bellwake:"+suit+"_"+piece);
    if(i==2 && piece.equals("helmet"))continue;
    var grid=new ArrayList<>(manager.byKey(id).orElseThrow().value().getIngredients().stream().map(x->x.getItems()[0].copy()).toList());
    ok(grid.stream().noneMatch(x->BuiltInRegistries.ITEM.getKey(x.getItem()).getNamespace().equals("bellwake") && x.getItem() instanceof ArmorItem),"retains earlier suits");
    if(i>0){
     var withoutSeal=new ArrayList<>(grid);
     ok(withoutSeal.removeIf(x->x.is(item("bellwake:reinforced_seal").getItem())),id+" needs seal");
     while(withoutSeal.size()<9)withoutSeal.add(ItemStack.EMPTY);
     ok(manager.getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,withoutSeal),l).isEmpty(),id+" rejects missing seal");
    }
    int size=grid.size();
    while(grid.size()<9)grid.add(ItemStack.EMPTY);
    for(String tier:tiers){
     grid.set(1,item(tier));
     var input=CraftingInput.of(3,3,grid);
     var result=manager.getRecipeFor(RecipeType.CRAFTING,input,l);
     if(!tier.equals(tiers.get(i)))ok(result.isEmpty(),id+" rejects "+tier);
     else ok(result.orElseThrow().id().equals(id)&&ItemStack.matches(result.get().value().assemble(input,l.registryAccess()),item(id.toString())),id+" assembles with "+tier);
    }
    ok(l.getServer().getAdvancements().get(ResourceLocation.parse("bellwake:recipes/"+id.getPath()))!=null,id+" unlock");
   }
  }
  toolRecipes(l);crafterTools(l);workshop(l);
  manufacture(l);
  var p=new Diver(l);
  p.submerge(true);
  var c=tank(p,8,"copper",1);var n=tank(p,10,"netherite",2);
  wear(p,"sounder");
  ok(Diving.suit(p)==Diving.Suit.SOUNDER && BacktankUtil.getAllWithAir(p).size()==2,"Create supplier sees both backtanks");
  var meter=new Diver(l);wear(meter,"lineman");
  ok(Oxygen.read(meter).display().equals("NO TANK"),"gauge recognizes absent tank");
  var off=tank(meter,40,"netherite",120);
  off.enchant(l.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(com.simibubi.create.AllEnchantments.CAPACITY),2);
  var primary=tank(meter,11,"copper",65);
  int expected=BacktankUtil.maxAir(0)+BacktankUtil.maxAir(2);
  for(String design:List.of("sounder","breaker","lineman")){
   wear(meter,design);
   var value=Oxygen.read(meter);
   ok(value.air()==185 && value.display().equals("3:05") && value.capacity()==expected,design+" gauge counts inventory and Capacity II offhand tank");
  }
  meter.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
  ok(Oxygen.read(meter).air()==65 && Oxygen.read(meter).capacity()==BacktankUtil.maxAir(0),"unplugging tank updates current and maximum");
  p.setAirSupply(33);ticks(p,19);
  ok(p.getAirSupply()==p.getMaxAirSupply() && BacktankUtil.getAir(c)==1,"19 submerged ticks supply oxygen");
  ticks(p,1);ok(BacktankUtil.getAir(c)==0&&BacktankUtil.getAir(n)==2,"first tank drained at 20 ticks");
  ok(Oxygen.read(p).air()==2,"gauge follows breathing");
  ticks(p,40);ok(BacktankUtil.getAir(n)==0,"automatic switch to netherite tank");
  ok(Oxygen.read(p).display().equals("EMPTY"),"gauge recognizes empty tanks");
  ticks(p,2);ok(p.getAirSupply()==p.getMaxAirSupply()-2,"normal breath loss after tanks run out");
  c.set(AllDataComponents.BACKTANK_AIR,33);p.submerge(false);ticks(p,40);
  ok(BacktankUtil.getAir(c)==33,"dry air preserved");
  p.submerge(true);p.setItemSlot(EquipmentSlot.FEET,item("bellwake:breaker_boots"));
  ticks(p,22);ok(Diving.suit(p)==null&&BacktankUtil.getAir(c)==33&&BacktankUtil.getAllWithAir(p).isEmpty(),"mixed gear disconnects tanks");
  ok(Oxygen.read(p).display().equals("UNSEALED"),"mixed suit reports broken seal");
  for(var s:List.of("sounder","breaker","lineman")){
   wear(p,s);NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
   double speed=p.getAttributeValue(NeoForgeMod.SWIM_SPEED);
   ok(Math.abs(speed-(s.equals("sounder")?1.90:s.equals("lineman")?1.75:1.08))<.0001 && p.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED)>.2,s+" swim "+speed+" and mining");
   if(s.equals("breaker"))ok(p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)>=.79,"ballast");
  }
  p.submerge(false);NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
  ok(p.getAttributeValue(NeoForgeMod.SWIM_SPEED)==1 && p.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)==0,"land reset");
  var rack=pos.east(4);var tankBlock=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:copper_backtank"));
  l.setBlockAndUpdate(rack,tankBlock.defaultBlockState());
  var be=(BacktankBlockEntity)l.getBlockEntity(rack);
  be.setAirLevel(0);be.tick(); for(int i=0;i<40;i++){be.setSpeed(64);be.tick();}System.out.println("speed="+be.getSpeed()+" air="+be.getAirLevel());
  ok(be.getAirLevel()>0,"Create kinetic tank recharge");
  var drops=Block.getDrops(l.getBlockState(rack),l,rack,be);
  var filled=drops.stream().filter(x->x.getItem() instanceof BacktankItem).findFirst().orElseThrow();
  int before=BacktankUtil.getAir(filled);
  ok(before==be.getAirLevel(),"charged backtank retains air on pickup");
  p.getInventory().setItem(8,filled);p.submerge(true);
  p.getPersistentData().remove("bellwake.breath");
  ticks(p,20);
  ok(BacktankUtil.getAir(filled)==before-1,"suit draws from mechanically recharged tank");
  var chest=pos.west(4);l.setBlockAndUpdate(chest,Blocks.CHEST.defaultBlockState());
  var w=l.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.SHIPWRECK);
  var pieces=new StructurePiecesBuilder();
  ShipwreckPieces.addRandomPiece(l.getStructureManager(),pos,Rotation.NONE,pieces,l.random,false);
  l.getChunkAt(pos).setStartForStructure(w,new StructureStart(w,new ChunkPos(pos),0,pieces.build()));
  var contacts=Tools.scan(l,p.blockPosition());
  System.out.println(contacts);
  ok(contacts.size()>=2,"wreck and chest detected");
  for(String suit:List.of("sounder","breaker","lineman")){
    var walker=ready(l,suit); walker.submerge(true);walker.submerge(true);
    walker.setOnGround(true);
    int beforeSteps=heard.size();
    for(int i=0;i<19;i++){
      walker.setPos(32.05+i*.065,90,32.5);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(walker));
    }
    ok(heard.size()==beforeSteps+1 && heard.get(beforeSteps).equals(suit+".step"),suit+" one underwater step");
    walker.setOnGround(false);
    for(int i=0;i<20;i++){walker.setPos(32.95-i*.06,90,32.5);NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(walker));}
    ok(heard.size()==beforeSteps+1,suit+" no steps off ground");
    for(int i=0;i<=5;i++){
      walker.setPos(32.5,90-i*.12,32.5);
      walker.setOnGround(i==5);
      NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(walker));
    }
    for(int i=0;i<24;i++)NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(walker));
    ok(heard.size()==beforeSteps+2 && heard.getLast().equals(suit+".land"),suit+" one heavy underwater landing event");
  }
  particles(l);
  heard.clear();
  handheldTests(l,pos,heard);
  heard.clear();
  var split=equipped(l,"sounder","sonar");
  var first=tank(split,8,"copper",1);var second=tank(split,9,"netherite",3);
  ok(Tools.activate(split)&&BacktankUtil.getAir(first)==0&&BacktankUtil.getAir(second)==2,"tool payment across tanks");
  ok(Oxygen.read(split).display().equals("0:02"),"gauge follows tool cost across two tanks");
  split.tickCount+=5;
  split.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
  split.setItemInHand(InteractionHand.OFF_HAND,item("bellwake:sonar"));
  ok(!Tools.activate(split)&&BacktankUtil.getAir(second)==2,"sonar cooldown enforced on another copy in the opposite hand");
  toolCooldown(split,"sonar",120);
  ok(heard.equals(List.of("sounder.tool")),"sonar plays once on success and stays silent on cooldown");
  var a=equipped(l,"sounder","sonar");
  ok(Tools.activate(a)&&BacktankUtil.getAir(a.getInventory().getItem(8))==53,"sonar pulse costs 2");
  l.setBlockAndUpdate(pos,Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP));
  var b=equipped(l,"breaker","hydraulic_claw");b.setXRot(-4);
  ok(Tools.activate(b)&&l.getBlockState(pos).getValue(TrapDoorBlock.OPEN),"claw pries iron hatch");
  ok(heard.getLast().equals("breaker.tool"),"claw plays its own sound");
  ok(BacktankUtil.getAir(b.getInventory().getItem(8))==51,"claw costs 4");
  toolCooldown(b,"hydraulic_claw",30);
  l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
  var door=Blocks.IRON_DOOR.defaultBlockState();
  l.setBlock(pos,door,2);l.setBlock(pos.above(),door.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),3);
  var d=equipped(l,"breaker","hydraulic_claw");
  ok(Tools.activate(d)&&l.getBlockState(pos.above()).getValue(DoorBlock.OPEN),"both door halves open");
  var relay=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:pressure_relay"));
  l.setBlockAndUpdate(pos,relay.defaultBlockState());
  l.setBlockAndUpdate(pos.east(),Blocks.REDSTONE_LAMP.defaultBlockState());
  ok(Tools.activate(equipped(l,"lineman","repair_fork"))&&l.hasNeighborSignal(pos.east())&&l.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT),"relay powers neighboring lamp");
  ok(l.getBlockState(pos).getLightEmission(l,pos)==13,"ordinary relay indicator still lights when powered");
  ok(Tools.activate(equipped(l,"lineman","repair_fork"))&&!l.hasNeighborSignal(pos.east()),"relay switches off");
  ok(l.getBlockState(pos).getLightEmission(l,pos)==0,"ordinary relay indicator dark when unpowered");
  l.setBlockAndUpdate(pos,Blocks.COPPER_BULB.defaultBlockState());
  var tech=equipped(l,"lineman","repair_fork");
  ok(Tools.activate(tech)&&l.getBlockState(pos).getValue(CopperBulbBlock.LIT)&&BacktankUtil.getAir(tech.getInventory().getItem(8))==52,"repair fork lights bulb for 3");
  toolCooldown(tech,"repair_fork",25);
  var busy=ready(l,"lineman");busy.setItemSlot(EquipmentSlot.OFFHAND,item("minecraft:stone"));
  ok(!Tools.activate(busy)&&BacktankUtil.getAir(busy.getInventory().getItem(8))==55,"ordinary item is not a diving tool");
  var low=equipped(l,"lineman","repair_fork");tank(low,8,"copper",2);
  ok(!Tools.activate(low)&&BacktankUtil.getAir(low.getInventory().getItem(8))==2,"insufficient air rejected");
  var blocked=equipped(l,"lineman","repair_fork");blocked.getAbilities().mayBuild=false;
  ok(!Tools.activate(blocked)&&BacktankUtil.getAir(blocked.getInventory().getItem(8))==55,"build restriction respected");
  var latch=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:powered_toggle_latch"));
  l.setBlockAndUpdate(pos,latch.defaultBlockState());
  var lineman=equipped(l,"lineman","repair_fork");lineman.setXRot(9);
  ok(Tools.activate(lineman)&&l.getBlockState(pos).getValue(com.simibubi.create.content.redstone.diodes.ToggleLatchBlock.POWERING),"Create powered toggle latch");
  ok(heard.getLast().equals("lineman.tool") && Collections.frequency(heard,"lineman.tool")==4,"fork plays once per valid action");
  heard.clear();
  var noTarget=equipped(l,"breaker","hydraulic_claw");
  ok(!Tools.activate(noTarget)&&BacktankUtil.getAir(noTarget.getInventory().getItem(8))==55,"invalid target free");
  var xp=equipped(l,"lineman","repair_fork");
  l.setBlockAndUpdate(pos,Blocks.COPPER_BULB.defaultBlockState());
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e)->{if(e.getEntity()==xp)e.setCanceled(true);});
  ok(!Tools.activate(xp)&&BacktankUtil.getAir(xp.getInventory().getItem(8))==55,"cancelled block interaction costs no air");
  ok(heard.isEmpty(),"invalid and cancelled tool interactions stay silent");
  var control=pos.above();
  l.getChunkAt(control.west(2));
  l.setBlockAndUpdate(pos,relay.defaultBlockState());
  l.setBlockAndUpdate(pos.west(),Blocks.IRON_TRAPDOOR.defaultBlockState()
    .setValue(BlockStateProperties.WATERLOGGED,true));
  l.setBlockAndUpdate(pos.north(),Blocks.WATER.defaultBlockState());
  for(String type:List.of("clutch","gearshift")){
    for(int i=-2;i<=2;i++){
      String id=i==0?type:i==-2?"cogwheel":i==2?"creative_motor":"shaft";
      var state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:"+id)).defaultBlockState();
      state=i==2?state.setValue(BlockStateProperties.FACING,Direction.WEST)
        :state.setValue(BlockStateProperties.AXIS,Direction.Axis.X);
      if(state.hasProperty(BlockStateProperties.WATERLOGGED))state=state.setValue(BlockStateProperties.WATERLOGGED,true);
      l.setBlockAndUpdate(control.east(i),state);
    }
    int step=0;
    for(boolean power:List.of(false,true,false)){
      if(step++>0)ok(Tools.activate(equipped(l,"lineman","repair_fork")),type+" switched by fork");
      for(int tick=0;tick<10;tick++){
        if(tick==1)l.getBlockState(control).tick(l,control,l.random);
        if(tick==4 && !power && l.getBlockState(pos.east()).is(Blocks.REDSTONE_LAMP))
          l.getBlockState(pos.east()).tick(l,pos.east(),l.random);
        for(int i=2;i>=-2;i--)((KineticBlockEntity)l.getBlockEntity(control.east(i))).tick();
      }
      var out=(KineticBlockEntity)l.getBlockEntity(control.west(2));
      var in=(KineticBlockEntity)l.getBlockEntity(control.east());
      var driveSplit=(SplitShaftBlockEntity)l.getBlockEntity(control);
      System.out.println("CIRCUIT "+type+" "+power+" "+in.getSpeed()+" "+out.getSpeed()+" "+driveSplit.source+" "+l.getBlockState(control));
      ok(l.getBestNeighborSignal(control)==(power?15:0) && l.getBlockState(control).getValue(BlockStateProperties.POWERED)==power,type+" relay signal "+power);
      ok(l.getBlockState(pos.west()).getValue(TrapDoorBlock.OPEN)==power && l.getBlockState(pos.west()).getValue(BlockStateProperties.WATERLOGGED) && l.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT)==power,type+" waterlogged hatch and lamp "+power);
      ok(in.getSpeed()!=0 && out.getSpeed()==in.getSpeed()*(power?(type.equals("clutch")?0:-1):1),type+" rotation on output "+power);
    }
    for(int i=2;i>=-2;i--)l.setBlockAndUpdate(control.east(i),Blocks.AIR.defaultBlockState());
  }
 }
 static int rayCount=0, shapeCount=0, edgeCount=0;
 static void verifyHull(ServerLevel l,Block b,String id)throws Exception {
   String model="assets/bellwake/models/block/wreck/"+id.split(":")[1]+".json";
   var triangles=new ArrayList<Vec3[]>();
   try(var z=new java.util.zip.ZipFile("mods/mod.jar"); var in=z.getInputStream(z.getEntry(model))) {
     var list=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject().getAsJsonArray("faces");
     for(var f:list){
       double[][] v=new com.google.gson.Gson().fromJson(f.getAsJsonObject().get("vertices"),double[][].class);
       for(int i=1;i<=2;i++)triangles.add(Arrays.stream(new double[][]{v[0],v[i],v[i+1]}).map(p->new Vec3(p[0],p[1],p[2])).toArray(Vec3[]::new));
     }
   }
   var rng=new Random(211);
   BlockPos pos=new BlockPos(-640,-1022,425);
   Vec3 base=Vec3.atLowerCornerOf(pos);
   for(var rot:Rotation.values()) {
     var st=b.defaultBlockState().rotate(rot);
     var test=st.getShape(l,pos);
     var coll=st.getCollisionShape(l,pos);
     var wet=st.setValue(BlockStateProperties.WATERLOGGED,true);
     if(!wet.getFluidState().isSource()||test!=wet.getShape(l,pos)||test!=coll)throw new AssertionError(id+" inconsistent shapes "+rot);
     var lines=new ArrayList<Vec3[]>();
     test.forAllEdges((a,c,d,e,f,g)->lines.add(new Vec3[]{new Vec3(a,c,d),new Vec3(e,f,g)}));
     if(lines.size()<6)throw new AssertionError("missing edges "+id);
     for(var line:lines)for(var v:line)if(triangles.stream().flatMap(t->Arrays.stream(t)).noneMatch(p->p.distanceTo(v)<.000002))throw new AssertionError(id+" model edge "+v);
     edgeCount+=lines.size();
     var boxes=coll.toAabbs();
     if(boxes.isEmpty()||boxes.size()==1&&id.contains("wreck_angle_"))throw new AssertionError("missing slope "+id);
     for(var tri:triangles) {
       Vec3 p=tri[0].add(tri[1]).add(tri[2]).scale(1./3);
       if(boxes.stream().noneMatch(bb->bb.inflate(.000002).contains(p)))throw new AssertionError(id+" missing solid "+p);
     }
     shapeCount++;
     for(int i=0;i<(id.contains("wreck_cabin_")?600:72);i++){
       Vec3 start=new Vec3(rng.nextDouble()*3-1,rng.nextDouble()*3-1,rng.nextDouble()*3-1);
       if(start.x>=0&&start.x<=1&&start.y>=0&&start.y<=1&&start.z>=0&&start.z<=1)continue;
       Vec3 end=new Vec3(rng.nextDouble(),rng.nextDouble(),rng.nextDouble());
       var dir=end.subtract(start);
       double best=1;
       for(var tri:triangles) {
         Vec3 e=tri[1].subtract(tri[0]),f=tri[2].subtract(tri[0]),h=dir.cross(f),s=start.subtract(tri[0]);
         double det=e.dot(h); if(Math.abs(det)<1e-10)continue;
         double u=s.dot(h)/det; if(u<0||u>1)continue;
         Vec3 q=s.cross(e);double v=dir.dot(q)/det;
         if(v<0||u+v>1)continue;
         double t=f.dot(q)/det;if(t>=0&&t<best)best=t;
       }
       var hit=test.clip(start.add(base),end.add(base),pos);
       if((hit==null)!=(best==1)||(hit!=null&&hit.getLocation().subtract(base).distanceTo(start.add(dir.scale(best)))>.00001))throw new AssertionError(id+" ray "+rot+" "+start+" "+end+" "+best+" "+hit);
       rayCount++;
     }
     for(var tri:triangles)for(int i=0;i<3;i++)tri[i]=new Vec3(1-tri[i].z,tri[i].y,tri[i].x);
   }
 }
 static void hybridTests(ServerLevel l) throws Exception {
  int count=0;
  var tag=net.minecraft.tags.TagKey.create(Registries.BLOCK,ResourceLocation.parse("bellwake:hull_plating"));
  for(var b:BuiltInRegistries.BLOCK) {
   var key=BuiltInRegistries.BLOCK.getKey(b).toString();
   if(!key.startsWith("bellwake:wreck_")) continue;
   verifyHull(l,b,key);
   count++;
   var s=b.defaultBlockState();
   if(!s.is(tag)||!s.is(BlockTags.MINEABLE_WITH_PICKAXE))throw new AssertionError(key+" tag");
   var pick=new ItemStack(Items.IRON_PICKAXE);
   var drops=Block.getDrops(s,l,BlockPos.ZERO.above(70),null,null,pick);
   if(drops.size()!=1 || !(key.startsWith("bellwake:wreck_angle_") ? drops.getFirst().is(b.asItem()):BuiltInRegistries.ITEM.getKey(drops.getFirst().getItem()).getPath().endsWith("_plating"))) throw new AssertionError(key+" drops "+drops);
   if(key.startsWith("bellwake:wreck_angle_")){
    var recipe=l.getRecipeManager().byKey(ResourceLocation.parse(key)).orElseThrow().value();
    if(!recipe.getResultItem(l.registryAccess()).is(b.asItem()))throw new AssertionError("stonecutter "+key);
    var at=new BlockPos(45,91,45);
    var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(l);
    for(boolean wet:new boolean[]{false,true}){
      l.setBlockAndUpdate(at,wet?Blocks.WATER.defaultBlockState():Blocks.AIR.defaultBlockState());
      for(float yaw:new float[]{0,90,180,270}){
        player.setYRot(yaw);
        var hit=new net.minecraft.world.phys.BlockHitResult(at.getCenter(),Direction.UP,at,false);
        var context=new net.minecraft.world.item.context.BlockPlaceContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(b),hit);
        var state=b.getStateForPlacement(context);
        if(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)!=player.getDirection().getOpposite()||state.getFluidState().isSource()!=wet)throw new AssertionError(key+" placement "+state);
        for(var mirror:Mirror.values()) if(state.mirror(mirror).mirror(mirror)!=state)throw new AssertionError(key+" mirror");
      }
    }
    l.setBlockAndUpdate(at,Blocks.AIR.defaultBlockState());
    System.out.println("ANGLE recipe drop and placement "+key);
   }
   for(var r:Rotation.values()){
    var state=s.rotate(r);
    var facing=state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
    var shape=state.getCollisionShape(l,BlockPos.ZERO);
    if(facing!=r.rotate(Direction.NORTH)||shape.isEmpty()||!shape.bounds().equals(state.getShape(l,BlockPos.ZERO).bounds()))throw new AssertionError(key+" rotation "+r);
    var wet=state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,true);
    if(!wet.getFluidState().isSource())throw new AssertionError(key+" water");
   }
  }
  System.out.println("HITBOX VERIFIED "+shapeCount+" rotations, "+edgeCount+" edges, "+rayCount+" mesh rays");
  if(shapeCount<=1124)throw new AssertionError(shapeCount);
  if(count<50)throw new AssertionError(count);
  System.out.println("HYBRID registered "+count+" sections, all rotations, shapes, tags, water, salvage");
 }
}
