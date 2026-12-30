package suitcheckmod;

import java.util.*;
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
  Diver(ServerLevel l){super(l,new GameProfile(UUID.randomUUID(),"BellTest"));moveTo(32.5,90,32.5,0,0);}
  void submerge(boolean enable){
   wet=enable;
   for(int j=0;j<3;j++)level().setBlockAndUpdate(blockPosition().above(j),(enable?Blocks.WATER:Blocks.AIR).defaultBlockState());
   baseTick();
  }
 }
 static void ok(boolean valid,String what){if(!valid)throw new AssertionError(what);System.out.println("PASS "+what);}
 static ItemStack item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();}
 static void wear(Diver p,String suit){
  for(String piece:List.of("helmet","chestplate","leggings","boots")){
   var stack=item("bellwake:"+suit+"_"+piece);
   var armor=(ArmorItem)stack.getItem();
   p.setItemSlot(armor.getEquipmentSlot(),stack);
  }
 }
 static ItemStack tank(Diver p,int slot,String metal,int n){
  var stack=item("create:"+metal+"_backtank");
  stack.set(AllDataComponents.BACKTANK_AIR,n);
  p.getInventory().setItem(slot,stack);
  return stack;
 }
 static void ticks(Diver p,int n){for(int j=0;j<n;j++)CommonHooks.onLivingBreathe(p,1,4);}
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
   // A fractional eye depth distinguishes floor from rounding or measuring at the boots.
   moveTo(46.5,level().getSeaLevel()-blocks-.75-getEyeHeight(),46.5,0,0);
   submerge(underwater);submerge(underwater);
   if((getEyeInFluidType()==NeoForgeMod.WATER_TYPE.value())!=underwater ||
      (int)Math.floor(level().getSeaLevel()-getEyeY())!=blocks)
    throw new AssertionError("Failed to set up pressure test at "+blocks+" blocks, eye Y "+getEyeY());
  }
  void expose(int ticks){
   for(int i=0;i<ticks;i++){tickCount++;Pressure.tick(this);}
  }
 }
 static void pressureTests(ServerLevel l){
  record Rating(Diving.Suit suit,int normal,int extended){}
  for(var rating:List.of(new Rating(Diving.Suit.SOUNDER,48,600),new Rating(Diving.Suit.LINEMAN,80,1200),
                        new Rating(Diving.Suit.BREAKER,120,1800))){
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
  reset.depth(49,true);reset.expose(19);
  reset.depth(48,true);reset.expose(1);
  reset.depth(49,true);reset.expose(19);
  ok(reset.hits.isEmpty(),"Returning to safe depth resets pressure exposure");
  reset.depth(49,false);reset.expose(40);
  l.setBlockAndUpdate(reset.blockPosition(),Blocks.WATER.defaultBlockState());
  reset.baseTick();reset.baseTick();reset.expose(20);
  ok(reset.hits.isEmpty() && reset.isInWater() && reset.getEyeInFluidType()!=NeoForgeMod.WATER_TYPE.value(),
     "No pressure damage in a dry compartment or with only boots submerged");
  reset.depth(49,true);reset.expose(19);
  ok(reset.hits.isEmpty(),"Dry eyes clear previous pressure exposure");
  reset.expose(1);
  ok(reset.hits.equals(List.of(2f)) && Oxygen.read(reset).air()==0,"Pressure damage applies without a tank");

  var gear=new PressureDiver(l,"sounder");
  gear.depth(60,true);gear.expose(19);
  wear(gear,"breaker");gear.expose(40);
  wear(gear,"sounder");gear.expose(19);
  ok(gear.hits.isEmpty(),"Changing to a higher-rated diving suit clears unsafe pressure exposure");
  gear.setItemSlot(EquipmentSlot.FEET,item("bellwake:breaker_boots"));gear.expose(40);
  gear.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);gear.expose(40);
  ok(gear.hits.isEmpty(),"Mismatched and incomplete suits do not trigger pressure damage");

  var immune=new PressureDiver(l,"sounder");
  immune.depth(60,true);immune.creative=true;immune.expose(40);
  immune.creative=false;immune.spectator=true;immune.expose(40);
  ok(immune.hits.isEmpty(),"Creative and spectator players receive no pressure damage");

  var deep=new PressureDiver(l,"lineman");
  for(int depth:List.of(87,88,99,100)){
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
     && ResourceLocation.parse("bellwake:silt").equals(BuiltInRegistries.PARTICLE_TYPE.getKey(opt.getType()))){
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
   for(String suit:List.of("sounder","breaker","lineman")){
    var w=ready(level,suit);w.submerge(true);w.submerge(true);w.setOnGround(true);w.yBodyRot=0;
    clouds.clear();walk(w,32,36,.06);
    int expected=suit.equals("sounder")?6:suit.equals("breaker")?12:8;
    ok(clouds.size()==2 && clouds.get(0).getCount()==expected && clouds.get(1).getCount()==expected
     && !clouds.get(0).isOverrideLimiter(),suit+" sends two sand plumes of "+expected+" via the vanilla packet codec");
    var color=(ColorParticleOption)clouds.getFirst().getParticle();
    ok(color.getRed()>color.getBlue() && color.getAlpha()==1 && Math.abs(clouds.getFirst().getY()-90.15)<.01,
     suit+" sand tint and height");
    double phase1=(clouds.get(0).getX()-32)/.06;
    double phase2=(clouds.get(1).getX()-32)/.06;
    double interval=(clouds.get(1).getX()-clouds.get(0).getX());
    double stride=suit.equals("sounder")?1.02:suit.equals("breaker")?.89:.96;
    // The two boots are offset by 0.145 blocks in opposite directions.
    ok(Math.abs(interval+.29-stride)<.06001 && Math.abs(phase1-Math.round(phase1))>.3 && Math.abs(phase2-Math.round(phase2))>.3,
     suit+" alternating boot offsets");
    clouds.clear();walk(w,34.1,50,0);
    w.setOnGround(false);walk(w,34.1,30,-.06);
    w.setOnGround(true);w.setSwimming(true);walk(w,32.3,30,.06);
    ok(clouds.isEmpty(),suit+" no sediment while stopped, off ground or swimming");
    w.setSwimming(false);w.setShiftKeyDown(true);walk(w,32.3,19,.06);
    ok(clouds.size()==1 && clouds.getFirst().getCount()==expected/2,suit+" sneaking halves sediment");
    clouds.clear();w.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);walk(w,33.4,18,.06);
    ok(clouds.isEmpty(),suit+" no sediment when unsealed");
   }
   var w=ready(level,"breaker");w.submerge(true);w.submerge(true);w.setOnGround(true);
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.STONE.defaultBlockState());
   walk(w,32,16,.06);
   ok(clouds.size()==1 && clouds.getFirst().getCount()==5,"rock releases a lighter cloud than sand");
   clouds.clear();
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.RED_SAND.defaultBlockState());
   walk(w,32.96,15,.06);
   var red=(ColorParticleOption)clouds.getFirst().getParticle();
   ok(red.getRed()>2*red.getBlue(),"red sand sends a different color");
   clouds.clear();
   for(int i=-1;i<=4;i++)level.setBlockAndUpdate(floor.east(i),Blocks.WATER.defaultBlockState());
   walk(w,33.86,25,.06);
   ok(clouds.isEmpty(),"no sediment over a drop even with the ground flag set");
   w.submerge(false);w.submerge(false);walk(w,35.3,25,-.06);
   ok(clouds.isEmpty(),"no sediment on land");
  } finally {level.players().remove(viewer);}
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
  expected.addAll(List.of("bellwake:pressure_relay","create:copper_backtank","create:netherite_backtank"));
  for(String finish:List.of("iron","rusted","ivory","ochre","verdigris"))
   expected.add("bellwake:"+finish+"_plating");
  expected.addAll(TOOLS);
  ok(gear.stream().map(s->BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).toList().equals(expected)
   && gear.stream().allMatch(s->s.getCount()==1),"Creative tab contains 23 single items in suit, relay, tank, plating and tool order");
  for(var stack:gear.subList(15,20)){
   var state=((BlockItem)stack.getItem()).getBlock().defaultBlockState();
   var pick=new ItemStack(Items.IRON_PICKAXE);
   var drops=Block.getDrops(state,l,BlockPos.ZERO.above(70),null,null,pick);
   ok(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && pick.isCorrectToolForDrops(state) &&
    drops.size()==1 && ItemStack.matches(stack,drops.getFirst()),
    BuiltInRegistries.ITEM.getKey(stack.getItem())+" can be salvaged intact with an iron pickaxe");
  }
  for(var stack:gear.subList(13,15))
   ok(BacktankUtil.getAir(stack)>0 && BacktankUtil.getAir(stack)==BacktankUtil.maxAir(stack),
    BuiltInRegistries.ITEM.getKey(stack.getItem())+" fully charged from Creative tab");
  for(int i=0;i<3;i++){
   var diver=new Diver(l);
   for(var stack:gear.subList(i*4,i*4+4))
    diver.setItemSlot(((ArmorItem)stack.getItem()).getEquipmentSlot(),stack.copy());
   var supply=gear.get(13+i%2);
   diver.getInventory().setItem(8,supply.copy());
   var initial=Oxygen.read(diver);
   diver.submerge(true);ticks(diver,20);
   ok(initial.sealed() && initial.level()==100 && Oxygen.read(diver).air()==initial.air()-1
    && BacktankUtil.getAir(supply)==initial.air(),expected.get(i*4)+" Creative equipment seals and draws air from a copied tank");
  }
  var combat=tabs.get(ResourceLocation.parse("minecraft:combat"));
  var redstone=tabs.get(ResourceLocation.parse("minecraft:redstone_blocks"));
  combat.buildContents(params);redstone.buildContents(params);
  ok(gear.subList(0,12).stream().allMatch(s->combat.getDisplayItems().stream().anyMatch(v->ItemStack.matches(s,v)))
   && redstone.getDisplayItems().stream().anyMatch(v->ItemStack.matches(gear.get(12),v)),
   "Creative Combat and Redstone Blocks retain all previous Bellwake entries");
 }
 static void toolRecipes(ServerLevel level){
  var manager=level.getRecipeManager();
  for(String tool:TOOLS){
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
 static void tests(ServerLevel l) throws Exception {
  creativeTabTests(l);
  lampTests(l);
  pressureTests(l);
  var heard=new ArrayList<String>();
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event)->{
    var id=event.getSound().value().getLocation();
    if(id.getNamespace().equals("bellwake"))heard.add(id.getPath());
  });
  ok(BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id->id.getNamespace().equals("bellwake")).count()==14,"14 registered sound events");
  var pos=new BlockPos(32,91,35);
  l.getChunkAt(pos);
  var count=l.getRecipeManager().getRecipes().stream().filter(r->r.id().getNamespace().equals("bellwake")).count();
  ok(count==16,"12 armor recipes, relay and three handheld tools ("+count+")");
  toolRecipes(l);
  ok(l.getServer().getAdvancements().get(ResourceLocation.parse("bellwake:recipes/breaker_helmet"))!=null,"recipe discovery");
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
   ok(speed>1 && p.getAttributeValue(Attributes.SUBMERGED_MINING_SPEED)>.2,s+" swim "+speed+" and mining");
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
    for(int i=0;i<17;i++){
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
 }
}
