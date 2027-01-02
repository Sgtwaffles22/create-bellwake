package visual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
/** Isolated client regression runner. See BUILD.md. Never include this in Bellwake. */
@Mod("terravisual")
public class Preview {
 volatile int state=0;
 int frames;
 public Preview(IEventBus bus){
   if(!Boolean.getBoolean("belltest.pilot"))return;
   NeoForge.EVENT_BUS.addListener(this::tick);
   NeoForge.EVENT_BUS.addListener(this::draw);
 }
 static void put(Level level,int x,int y,int z,String name,Direction dir) {
   var b=BuiltInRegistries.BLOCK.get(ResourceLocation.parse((name.contains(":")?"":"bellwake:")+name)).defaultBlockState();
   if(b.isAir())throw new IllegalStateException(name);
   if(dir!=null)b=b.setValue(b.hasProperty(BlockStateProperties.FACING)?BlockStateProperties.FACING:BlockStateProperties.HORIZONTAL_FACING,dir);
   level.setBlockAndUpdate(new BlockPos(x,y,z),b);
 }
 void tick(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance(); if(mc.getOverlay()!=null)return;
  if(state==0 && mc.screen instanceof TitleScreen) {
   var saves = new java.io.File(mc.gameDirectory, "saves");
   var entries = saves.list();
   if(saves.exists() && (entries==null || entries.length>0)){
     throw new IllegalStateException("Run the pilot test in a disposable client with no worlds");
   }
   System.out.println("VISUAL title "+mc.getResourceManager().getResource(ResourceLocation.parse("bellwake:textures/block/iron_plating_s.png")).isPresent());
   System.out.println("VISUAL doors "+mc.getResourceManager().getResource(ResourceLocation.parse("bellwake:textures/entity/hadal_vault_s.png")).isPresent());
   state=1;
   mc.createWorldOpenFlows().createFreshLevel("Bench",new LevelSettings("Bench",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(321L,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),new TitleScreen());
  } else if(state==1 && mc.player!=null && mc.player.tickCount>10){
    state=2;mc.options.hideGui=false;mc.options.fov().set(74);
    var srv=mc.getSingleplayerServer();var uuid=mc.player.getUUID();
    srv.execute(()->{
      var l=srv.overworld();var p=srv.getPlayerList().getPlayer(uuid);
      l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,srv);l.setDayTime(5300);
      BlockPos.MutableBlockPos q=new BlockPos.MutableBlockPos();
      for(int x=-6;x<=22;x++)for(int z=-8;z<=22;z++){
        for(int y=52;y<63;y++){
          q.set(x,y,z);
          var b=y==52?(Math.abs(x-8)<3&&Math.abs(z-8)<3?Blocks.PRISMARINE_BRICKS:Blocks.SAND)
            :x==-6||x==22||z==-8||z==22?Blocks.PRISMARINE:Blocks.WATER;
          l.setBlock(q,b.defaultBlockState(),18);
        }
      }
      for(int x=-5;x<=21;x++)for(int y=53;y<=68;y++)if(y<64 || x%5==0 || y==66){
        put(l,x,y,0,y%4==0?"ochre_plating":y>62?"ivory_plating":"iron_plating",null);
        if(x%5==2 && y%4==1)put(l,x,y,1,"minecraft:sea_lantern",null);
      }
      for(int x:new int[]{4,12})for(int y=53;y<67;y++)put(l,x,y,8,y==62||y==57?"minecraft:sea_lantern":y%3==0?"ochre_plating":"iron_plating",null);
      for(int x=4;x<8;x++)put(l,x,66,8,"iron_plating",null);
      for(int x=10;x<13;x++)put(l,x,66,8,"iron_plating",null);
      for(int x=2;x<=14;x++)for(int z=11;z<=16;z++)put(l,x,63,z,"minecraft:dark_oak_planks",null);
      put(l,8,66,8,"bell_winch",Direction.EAST);
      put(l,9,66,8,"create:creative_motor",Direction.WEST);
      var box=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:sunken_freight"));
      l.setBlockAndUpdate(new BlockPos(8,53,8),box.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true));
      String[] parts={"bell_claw","bell_locker","bell_instruments","bell_sonar","bell_floodlights","bell_umbilical","bell_legs","bell_blackout","bell_ballast","breakaway_coupling"};
      for(int i=0;i<parts.length;i++)p.getInventory().setItem(10+i,new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:"+parts[i]))));
      p.inventoryMenu.broadcastChanges();
      p.connection.teleport(8.5,64,12.1,-180,-14.5f);
      state=3;
    });
  } else if(state>=3 && mc.player!=null){
    if(pending!=null)return;
    if(++age>550){System.out.println("VISUAL TIMEOUT "+state+" "+mc.screen+" "+mc.player.getY()+" "+mc.hitResult);mc.stop();state=-1;return;}
    mc.getToasts().clear();
    try{operate(mc);}catch(Throwable ex){ex.printStackTrace();System.out.println("VISUAL FAIL "+state);mc.stop();state=-1;}
  }
 }
 int age;
 String pending,prev;
 BlockPos home=new BlockPos(8,66,8);
 int stop,active;
 static Object data(Object o,String name)throws Exception{
    var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
 }
 static Object call(Object o,String name)throws Exception{
    var m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);return m.invoke(o);
 }
 static net.minecraft.client.KeyMapping binding(String name){
    for(var k:Minecraft.getInstance().options.keyMappings)if(k.getName().equals("key.bellwake."+name))return k;
    throw new IllegalStateException(name);
 }
 static void tap(String name){
    var mc=Minecraft.getInstance();
    var k=binding(name).getKey();
    if(k.getType()!=com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM)throw new AssertionError(k);
    long window=mc.getWindow().getWindow();
    int key=k.getValue(),code=org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key);
    System.out.println("VISUAL KEY "+name+" "+k.getName());
    mc.keyboardHandler.keyPress(window,key,code,1,0);
    mc.keyboardHandler.keyPress(window,key,code,0,0);
 }
 void next(int n){System.out.println("VISUAL "+state+" --> "+n+" tick="+age);state=n;age=0;}
 void snap(String name,int n){Minecraft.getInstance().getToasts().clear();pending=name;frames=0;next(n);}
 void click(Minecraft mc,int x,int y){
    int xx=(mc.getWindow().getGuiScaledWidth()-304)/2+x,yy=(mc.getWindow().getGuiScaledHeight()-220)/2+y;
    mc.screen.mouseClicked(xx,yy,0);mc.screen.mouseReleased(xx,yy,0);
 }
 void operate(Minecraft mc)throws Exception{
   var p=mc.player;var srv=mc.getSingleplayerServer();var uuid=p.getUUID();
   var drive=mc.level.getBlockEntity(home);
   var gear=drive==null?null:data(drive,"gear");
   var bell=p.getVehicle();
   boolean panel=mc.screen!=null && mc.screen.getClass().getSimpleName().equals("EquipmentScreen");
   switch(state){
    case 3 -> {if(age>80 && drive!=null && p.getY()>63){
        System.out.println("VISUAL hit="+mc.hitResult+" size="+mc.getWindow().getGuiScaledWidth()+"x"+mc.getWindow().getGuiScaledHeight());
        snap("01-winch",4);
    }}
    case 4 -> {tap("equipment");next(5);}
    case 5 -> {if(age>12 && panel)snap("02-install",37);}
    case 37 -> {click(mc,215,196);next(38);}
    case 38 -> {if(age>10 && mc.screen!=null && mc.screen.getClass().getSimpleName().equals("BellScreen"))snap("02b-finishes",39);}
    case 39 -> {
        if(!mc.screen.keyPressed(binding("equipment").getKey().getValue(),0,0))throw new AssertionError("finish keyboard");
        next(40);
    }
    case 40 -> {if(age>6 && panel){mc.screen.onClose();next(41);}}
    case 41 -> {if(age>8 && mc.screen==null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit){
        mc.gameMode.useItemOn(p,InteractionHand.MAIN_HAND,hit);next(42);
    }}
    case 42 -> {if(age>8 && panel){System.out.println("VISUAL winch mouse and keyboard OK");next(6);}}
    case 6 -> {
       if(age<30 && age%3==1){int i=age/3;click(mc,60+i%2*143,66+i/2*26);}
       if(age>45 && (int)call(gear,"mask")==511 && (boolean)data(gear,"coupling"))snap("03-equipped",7);
       if(age==60)System.out.println("VISUAL mask="+call(gear,"mask"));
    }
    case 7 -> {
       mc.screen.onClose();
       srv.execute(()->{
          var user=srv.getPlayerList().getPlayer(uuid);
          var seat=srv.overworld().getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(home).inflate(5)).getFirst();
          if(!seat.interact(user,InteractionHand.MAIN_HAND).consumesAction())throw new IllegalStateException("board");
       });
       next(8);
    }
    case 8 -> {if(age>68 && bell!=null)snap("04-pilot",9);}
    case 9 -> {tap("equipment");next(10);}
    case 10 -> {if(age>12 && panel)snap("05-panel",11);}
    case 11 -> {click(mc,55,172);next(12);}
    case 12 -> {if(age>10 && panel)snap("06-safety",13);}
    case 13 -> {click(mc,164,197);next(14);}
    case 14 -> {if(age>8){click(mc,164,197);next(15);}}
    case 15 -> {if(age>8)snap("07-dials",16);}
    case 16 -> {mc.screen.onClose();next(17);}
    case 17 -> {if(age>5){tap("lamp");next(18);}}
    case 18 -> {if(age>5 && !(boolean)call(gear,"lit")){tap("lamp");next(19);}}
    case 19 -> {if(age>5 && (boolean)call(gear,"lit")){tap("radar");next(20);}}
    case 20 -> {if((int)call(gear,"cooldown")>0){tap("tool");next(21);}}
    case 21 -> {if(bell.getY()<59.5 && call(data(bell,"rig"),"caseBelow")!=null)snap("08-grab",22);}
    case 22 -> {tap("salvage");next(23);}
    case 23 -> {if((int)call(data(bell,"rig"),"stroke")>0)snap("09-hauling",24);}
    case 24 -> {if((boolean)data(gear,"freight") && (int)call(data(bell,"rig"),"stroke")==0)snap("10-return",25);}
    case 25 -> {tap("tool");next(26);}
    case 26 -> {if((int)call(gear,"unloaded")>=40)snap("11-unloading",27);}
    case 27 -> {if((boolean)call(gear,"delivered"))snap("12-delivered",28);}
    case 28 -> {tap("locker");next(29);}
    case 29 -> {if(age>10 && mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen){
       var alloy=BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:hadal_alloy"));
       int total=0;
       for(int i=0;i<27;i++){var s=p.containerMenu.getSlot(i).getItem();if(s.is(alloy))total+=s.getCount();}
       if(total<2 || total>4)throw new AssertionError("delivery "+total);
       System.out.println("VISUAL confirmed "+total+" Hadal Alloy");
       snap("13-locker",30);
    }}
    case 30 -> {
       mc.screen.onClose();
       var grab=binding("salvage");grab.setKey(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(3));
       net.minecraft.client.KeyMapping.resetMapping();next(31);
    }
    case 31 -> {if(age>10){tap("equipment");next(32);}}
    case 32 -> {if(age>8 && panel)snap("14-remapped",33);}
    case 33 -> {
       mc.screen.onClose();
       binding("salvage").setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
       net.minecraft.client.KeyMapping.resetMapping();next(34);
    }
    case 34 -> {if(age>8){tap("equipment");next(35);}}
    case 35 -> {if(age>8 && panel)snap("15-unbound",36);}
    case 36 -> {
        binding("lamp").setKey(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(4));
        net.minecraft.client.KeyMapping.resetMapping();
        if(!mc.screen.mouseClicked(0,0,4))throw new AssertionError("remapped extra mouse button");
        next(43);
    }
    case 43 -> {if(age>5 && panel && !(boolean)call(gear,"lit")){
        System.out.println("VISUAL remapped mouse OK");
        mc.screen.keyPressed(binding("equipment").getKey().getValue(),0,0);
        next(44);
    }}
    case 44 -> {if(age>8 && mc.screen==null){
        srv.execute(()->{
            var user=srv.getPlayerList().getPlayer(uuid);
            user.stopRiding();
            user.connection.teleport(8.5,64,12.1,-180,-14.5f);
        });
        next(45);
    }}
    case 45 -> {if(age>25 && bell==null && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && hit.getBlockPos().equals(home)){
        snap("16-shore",46);
    }}
    case 46 -> {tap("tool");next(47);}
    case 47 -> {
        var seats=mc.level.getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(home).inflate(8));
        if(age>16 && seats.size()==1 && seats.getFirst().getY()<62.65){
            tap("tool");next(48);
        }
    }
    case 48 -> {if(age>18){tap("tool");next(49);}}
    case 49 -> {
        var seats=mc.level.getEntitiesOfClass(bellwake.DivingBell.class,new net.minecraft.world.phys.AABB(home).inflate(8));
        if(age>26 && seats.size()==1 && (boolean)call(seats.getFirst(),"docked")){
            System.out.println("VISUAL on-foot clutch down, brake, up OK");
            tap("locker");next(50);
        }
    }
    case 50 -> {if(age>10 && mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen){
        System.out.println("VISUAL on-foot locker OK");
        System.out.println("VISUAL PASS");state=-1;mc.stop();
    }}
   }
 }
 void draw(RenderFrameEvent.Post e){
    var mc=Minecraft.getInstance();if(pending==null || mc.getOverlay()!=null || ++frames<3)return;
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){
        image.writeToFile(java.nio.file.Path.of(pending+".png"));
        System.out.println("VISUAL shot "+pending);pending=null;
    }catch(Exception ex){throw new RuntimeException(ex);}
 }
}
