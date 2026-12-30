package suitcheckmod;

import java.util.*;
import java.nio.file.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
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
  ok(gear.stream().map(s->BuiltInRegistries.ITEM.getKey(s.getItem()).toString()).toList().equals(expected)
   && gear.stream().allMatch(s->s.getCount()==1),"Creative tab contains 20 single items in suit, relay, tank and plating order");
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
 static void tests(ServerLevel l) throws Exception {
  creativeTabTests(l);
  lampTests(l);
  var heard=new ArrayList<String>();
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition event)->{
    var id=event.getSound().value().getLocation();
    if(id.getNamespace().equals("bellwake"))heard.add(id.getPath());
  });
  ok(BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id->id.getNamespace().equals("bellwake")).count()==11,"11 registered sound events");
  var pos=new BlockPos(32,91,35);
  l.getChunkAt(pos);
  var count=l.getRecipeManager().getRecipes().stream().filter(r->r.id().getNamespace().equals("bellwake")).count();
  ok(count==13,"12 armor recipes and relay ("+count+")");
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
  }
  particles(l);
  heard.clear();
  var split=ready(l,"sounder");
  var first=tank(split,8,"copper",1);var second=tank(split,9,"netherite",3);
  ok(Tools.activate(split)&&BacktankUtil.getAir(first)==0&&BacktankUtil.getAir(second)==2,"tool payment across tanks");
  ok(Oxygen.read(split).display().equals("0:02"),"gauge follows tool cost across two tanks");
  split.tickCount+=5;
  ok(!Tools.activate(split)&&BacktankUtil.getAir(second)==2,"sonar cooldown enforced");
  ok(heard.equals(List.of("sounder.tool")),"sonar plays once on success and stays silent on cooldown");
  var a=ready(l,"sounder");
  ok(Tools.activate(a)&&BacktankUtil.getAir(a.getInventory().getItem(8))==53,"sonar pulse costs 2");
  l.setBlockAndUpdate(pos,Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP));
  var b=ready(l,"breaker");b.setXRot(-4);
  ok(Tools.activate(b)&&l.getBlockState(pos).getValue(TrapDoorBlock.OPEN),"claw pries iron hatch");
  ok(heard.getLast().equals("breaker.tool"),"claw plays its own sound");
  ok(BacktankUtil.getAir(b.getInventory().getItem(8))==51,"claw costs 4");
  l.setBlockAndUpdate(pos.below(),Blocks.STONE.defaultBlockState());
  var door=Blocks.IRON_DOOR.defaultBlockState();
  l.setBlock(pos,door,2);l.setBlock(pos.above(),door.setValue(DoorBlock.HALF,net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER),3);
  var d=ready(l,"breaker");
  ok(Tools.activate(d)&&l.getBlockState(pos.above()).getValue(DoorBlock.OPEN),"both door halves open");
  var relay=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:pressure_relay"));
  l.setBlockAndUpdate(pos,relay.defaultBlockState());
  l.setBlockAndUpdate(pos.east(),Blocks.REDSTONE_LAMP.defaultBlockState());
  ok(Tools.activate(ready(l,"lineman"))&&l.hasNeighborSignal(pos.east())&&l.getBlockState(pos.east()).getValue(RedstoneLampBlock.LIT),"relay powers neighboring lamp");
  ok(l.getBlockState(pos).getLightEmission(l,pos)==13,"ordinary relay indicator still lights when powered");
  ok(Tools.activate(ready(l,"lineman"))&&!l.hasNeighborSignal(pos.east()),"relay switches off");
  ok(l.getBlockState(pos).getLightEmission(l,pos)==0,"ordinary relay indicator dark when unpowered");
  l.setBlockAndUpdate(pos,Blocks.COPPER_BULB.defaultBlockState());
  var tech=ready(l,"lineman");
  ok(Tools.activate(tech)&&l.getBlockState(pos).getValue(CopperBulbBlock.LIT)&&BacktankUtil.getAir(tech.getInventory().getItem(8))==52,"repair fork lights bulb for 3");
  var busy=ready(l,"lineman");busy.setItemSlot(EquipmentSlot.OFFHAND,item("minecraft:stone"));
  ok(!Tools.activate(busy)&&BacktankUtil.getAir(busy.getInventory().getItem(8))==55,"occupied tool hand rejected without charge");
  var low=ready(l,"lineman");tank(low,8,"copper",2);
  ok(!Tools.activate(low)&&BacktankUtil.getAir(low.getInventory().getItem(8))==2,"insufficient air rejected");
  var blocked=ready(l,"lineman");blocked.getAbilities().mayBuild=false;
  ok(!Tools.activate(blocked)&&BacktankUtil.getAir(blocked.getInventory().getItem(8))==55,"build restriction respected");
  var latch=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:powered_toggle_latch"));
  l.setBlockAndUpdate(pos,latch.defaultBlockState());
  var lineman=ready(l,"lineman");lineman.setXRot(9);
  ok(Tools.activate(lineman)&&l.getBlockState(pos).getValue(com.simibubi.create.content.redstone.diodes.ToggleLatchBlock.POWERING),"Create powered toggle latch");
  ok(heard.getLast().equals("lineman.tool") && Collections.frequency(heard,"lineman.tool")==4,"fork plays once per valid action");
  heard.clear();
  var noTarget=ready(l,"breaker");
  ok(!Tools.activate(noTarget)&&BacktankUtil.getAir(noTarget.getInventory().getItem(8))==55,"invalid target free");
  var alt=ready(l,"lineman");alt.setMainArm(HumanoidArm.LEFT);
  alt.setItemSlot(EquipmentSlot.MAINHAND,item("minecraft:stone"));
  ok(!Tools.activate(alt),"left-handed player uses main hand for fork");
  var xp=ready(l,"lineman");
  l.setBlockAndUpdate(pos,Blocks.COPPER_BULB.defaultBlockState());
  NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e)->{if(e.getEntity()==xp)e.setCanceled(true);});
  ok(!Tools.activate(xp)&&BacktankUtil.getAir(xp.getInventory().getItem(8))==55,"cancelled block interaction costs no air");
  ok(heard.isEmpty(),"invalid, occupied and cancelled tools silent");
 }
}
