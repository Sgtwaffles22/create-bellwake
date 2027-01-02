package suitcheckmod;

import bellwake.*;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

/** Live registry, block, kinetic, placement and packet checks in an isolated server world. */
public final class EmergencyCheck {
    private final ServerLevel l;
    private final Player diver;
    private final BlockPos pump=new BlockPos(107,210,107),glass=pump.north(3).above(),
        lintel=glass.above(2),rotor=pump.south(2).above(3),panel=pump.east(3).above();
    private final BlockState water=Blocks.WATER.defaultBlockState();
    private final List<String> sounds=new ArrayList<>();
    private final ServerLevelData clock;
    private BilgePump.Drive bilge;
    private EmergencyShutter.Drive shutter;

    private EmergencyCheck(ServerLevel l){
        this.l=l;
        clock=(ServerLevelData)l.getLevelData();
        diver=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"ClockTest"));
        diver.getAbilities().mayBuild=true;
        diver.getAbilities().instabuild=false;
        diver.moveTo(pump.east().getCenter());
    }
    public static void run(ServerLevel l)throws Exception{
        var test=new EmergencyCheck(l);
        long before=l.getGameTime();
        try{test.test();}finally{test.clock.setGameTime(before);}
    }
    private static void check(boolean ok,String label){
        if(!ok)throw new AssertionError("emergency "+label);
        System.out.println("PASS emergency "+label);
    }
    private static BlockState state(String id){
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("bellwake:"+id)).defaultBlockState();
    }
    private static BlockState motor(Direction dir){
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:creative_motor")).defaultBlockState().setValue(FACING,dir);
    }
    private static ItemStack stack(String id){
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bellwake:"+id)),2);
    }
    private void advance(int n){
        for(int i=0;i<n;i++){
            clock.setGameTime(l.getGameTime()+1);
            for(var q:List.of(pump.west(),lintel.south(),pump,lintel))
                if(l.getBlockEntity(q) instanceof KineticBlockEntity k)k.tick();
            if(l.getGameTime()%5==0)tick(rotor);
        }
    }
    private void tick(BlockPos p){l.getBlockState(p).tick(l,p,l.random);}
    private BlockHitResult hit(BlockPos p,Direction dir){
        return new BlockHitResult(p.getCenter().relative(dir,.5),dir,p,false);
    }
    private void arrow(BlockPos p,double velocity){
        var arrow=new Arrow(l,diver,new ItemStack(Items.ARROW),new ItemStack(Items.BOW));
        arrow.setDeltaMovement(0,0,-velocity);
        arrow.setPos(p.getCenter().add(0,0,.9));
        arrow.tick();
        arrow.discard();
    }
    private ItemStack fit(String item,BlockPos p,Direction side,boolean success){
        var stack=stack(item);
        diver.setItemInHand(InteractionHand.MAIN_HAND,stack);
        var ctx=new BlockPlaceContext(diver,InteractionHand.MAIN_HAND,stack,hit(p,side));
        var result=((BlockItem)stack.getItem()).place(ctx);
        check(result.consumesAction()==success && stack.getCount()==(success?1:2),
            item+" placement "+ctx.getClickedPos()+" consumed only on success "+success);
        return stack;
    }
    private int damage(){return l.getBlockState(glass).getValue(ObservationWindow.DAMAGE);}
    private static Object roundTrip(Object packet)throws Exception{
        var f=packet.getClass().getDeclaredField("CODEC");f.setAccessible(true);
        var codec=(StreamCodec<FriendlyByteBuf,Object>)f.get(null);
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try{
            codec.encode(buf,packet);
            var copy=codec.decode(buf);
            if(!packet.equals(copy) || buf.readableBytes()!=0)throw new AssertionError("console packet "+packet);
            return copy;
        }finally{buf.release();}
    }
    private Object operate(BlockPos target,String op)throws Exception{
        var request=Class.forName("bellwake.PressureConsole$Request");
        var action=Class.forName("bellwake.PressureConsole$Action");
        var value=Arrays.stream(action.getEnumConstants()).filter(a->a.toString().equals(op)).findFirst().orElseThrow();
        var init=request.getDeclaredConstructor(BlockPos.class,BlockPos.class,action);init.setAccessible(true);
        var call=PressureConsole.class.getDeclaredMethod("operate",Player.class,request);call.setAccessible(true);
        var response=call.invoke(null,diver,roundTrip(init.newInstance(panel,target,value)));
        return response==null?null:roundTrip(response);
    }
    private String read()throws Exception{
        advance(5);return String.valueOf(operate(pump,"READ"));
    }
    private void setup(){
        for(var q:BlockPos.betweenClosed(pump.offset(-4,-1,-4),pump.offset(4,4,4))){
            var d=q.subtract(pump);
            boolean wall=Math.abs(d.getX())==3 || Math.abs(d.getZ())==3 || d.getY()==-1 || d.getY()==4;
            l.setBlock(q,(wall?Blocks.IRON_BLOCK:Blocks.AIR).defaultBlockState(),18);
        }
        l.setBlockAndUpdate(pump,state("bilge_pump").setValue(HORIZONTAL_FACING,Direction.WEST));
        l.setBlockAndUpdate(pump.above(),state("pressure_gauge"));
        l.setBlockAndUpdate(pump.above(2),state("emergency_beacon"));
        l.setBlockAndUpdate(rotor,state("emergency_light"));
        l.setBlockAndUpdate(panel,state("pressure_console").setValue(HORIZONTAL_FACING,Direction.WEST));
        l.setBlockAndUpdate(lintel,state("emergency_shutter").setValue(HORIZONTAL_FACING,Direction.SOUTH));
        for(int x=-2;x<=2;x++)for(int y=-1;y<=1;y++){
            var q=glass.offset(x,y,0);
            l.setBlockAndUpdate(q,state("observation_window").setValue(HORIZONTAL_FACING,Direction.NORTH));
            l.setBlockAndUpdate(q.north(),water);
        }
        bilge=(BilgePump.Drive)l.getBlockEntity(pump);
        shutter=(EmergencyShutter.Drive)l.getBlockEntity(lintel);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition e)->{
            var id=e.getSound().value().getLocation();
            if(id.getNamespace().equals("bellwake") && id.getPath().startsWith("station.") &&
               BlockPos.containing(e.getPosition()).closerThan(pump,9))sounds.add(id.getPath());
        });
        l.getBlockState(pump).useWithoutItem(l,diver,hit(pump,Direction.EAST));
        advance(10);
    }
    private void test()throws Exception{
        setup();
        String dry=read();
        check(dry.contains("integrity=100") && dry.contains("shutters=1") && dry.contains("pressure=10") &&
            !bilge.alarm() && l.getBlockState(rotor).getLightEmission(l,rotor)==15,"calm custom room and console codecs "+dry);
        check(operate(pump,"READ")==null,"read rate limit");
        diver.moveTo(pump.east(18).getCenter());
        check(operate(pump,"DRILL")==null,"console rejects distant use");
        diver.moveTo(pump.east().getCenter());
        diver.getAbilities().mayBuild=false;
        operate(pump,"DRILL");advance(6);
        check(!l.getBlockState(rotor).getValue(EmergencyLight.ALARM),"visitor cannot operate panel");
        diver.getAbilities().mayBuild=true;
        operate(pump.south(),"DRILL");advance(6);
        check(!l.getBlockState(rotor).getValue(EmergencyLight.ALARM),"invalid pump ignored");
        operate(pump,"DRILL");advance(6);
        check(l.getBlockState(rotor).getValue(EmergencyLight.ALARM) && !bilge.alarm() &&
            sounds.equals(List.of("station.pressure")),"test warning without damage or flooding");
        advance(134);
        check(!l.getBlockState(rotor).getValue(EmergencyLight.ALARM) && sounds.size()==2,"test ends after two klaxon cycles");
        operate(pump,"DRILL");advance(10);
        check(!l.getBlockState(rotor).getValue(EmergencyLight.ALARM),"drill cooldown");
        l.setBlockAndUpdate(rotor.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        check(l.getBlockState(rotor).getValue(EmergencyLight.ALARM),"local redstone override");
        l.removeBlock(rotor.east(),false);advance(8);
        check(!l.getBlockState(rotor).getValue(EmergencyLight.ALARM),"local light restored");
        arrow(glass,.6);advance(5);
        check(damage()==0,"soft impact ignored");
        l.setBlockAndUpdate(glass.north(),Blocks.AIR.defaultBlockState());
        arrow(glass,2);advance(5);
        check(damage()==0,"dry impact ignored");
        l.setBlockAndUpdate(glass.north(),water);
        var band=stack("hull_band");
        diver.setItemInHand(InteractionHand.MAIN_HAND,band);
        var fit=new net.minecraft.world.item.context.UseOnContext(diver,InteractionHand.MAIN_HAND,hit(glass,Direction.SOUTH));
        var original=l.getBlockState(glass);
        check(band.useOn(fit).consumesAction() && band.getCount()==1 && l.getBlockState(glass)==original.setValue(HullBand.BRACED,true),
            "fitting a hull band keeps joined edges and facing");
        check(!band.useOn(fit).consumesAction() && band.getCount()==1,"a pane cannot stack hull bands");
        arrow(glass,2);advance(5);
        check(l.getBlockState(glass)==original && !bilge.alarm(),"first wet impact spends the band instead of cracking the window");
        arrow(glass,2);advance(5);
        check(!band.useOn(fit).consumesAction() && band.getCount()==1,"a band cannot bypass a repair");
        diver.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        check(damage()==1 && bilge.alarm() && !bilge.breached() && read().contains("fault=CRACK") &&
            sounds.contains("station.glass"),"arrow cracks a wet pane");
        tick(glass);advance(43);
        check(damage()==2 && read().contains("wet=1,") && read().contains("fault=LEAK"),"pinhole admits one source in two seconds");
        float start=shutter.travel();
        check(start>0 && shutter.getSpeed()==0,"automatic protection begins with no shutter shaft");
        l.setBlockAndUpdate(lintel.south(),motor(Direction.NORTH));advance(9);
        check(shutter.travel()>start+9/32f && !shutter.shut(),"rotating shaft assists shutter");
        l.removeBlock(lintel.south(),false);advance(6);
        float hold=shutter.travel();
        var tag=shutter.saveWithoutMetadata(l.registryAccess());
        shutter.loadWithComponents(tag,l.registryAccess());
        check(shutter.travel()==hold && hold>0 && hold<3,"partial travel survives save");
        advance(100);
        check(shutter.travel()>hold && shutter.getSpeed()==0 && shutter.shut(),"spring finishes on loss of rotation");
        tick(glass);
        arrow(glass.east(2).below(),2);
        check(shutter.shut() && damage()==2 && read().contains("fault=HELD_LEAK") && read().contains("integrity=30") &&
            l.getBlockState(glass.east(2).below()).getValue(ObservationWindow.DAMAGE)==0,
            "five by three protected bay stops rupture and deflects impacts");
        l.setBlockAndUpdate(pump.west(),motor(Direction.EAST));advance(95);
        check(!bilge.alarm() && !read().contains("wet=1,") && sounds.contains("station.pipes"),"drive drains isolated leak");
        var replacement=stack("pressure_glass");diver.setItemInHand(InteractionHand.MAIN_HAND,replacement);
        l.getBlockState(glass).useItemOn(replacement,l,diver,InteractionHand.MAIN_HAND,hit(glass,Direction.SOUTH));
        check(replacement.getCount()==1 && damage()==0,"pressure glass repairs in place");
        advance(125);
        check(shutter.travel()==0 && shutter.getSpeed()==0 && read().contains("integrity=100"),"repaired blind retracts without rotation");
        l.setBlockAndUpdate(lintel.south(),Blocks.REDSTONE_BLOCK.defaultBlockState());advance(115);
        check(shutter.shut(),"redstone holds passive shutter down");
        l.removeBlock(lintel.south(),false);advance(115);
        check(shutter.travel()==0,"redstone release restores automatic mode");
        for(boolean closed:new boolean[]{true,false}){
            l.getBlockState(lintel).useWithoutItem(l,diver,hit(lintel,Direction.SOUTH));
            advance(115);
            check(closed?shutter.shut():shutter.travel()==0,"manual hold without a shaft "+closed);
        }
        operate(pump,"HOLD");advance(125);
        check(shutter.shut() && bilge.saveWithoutMetadata(l.registryAccess()).getBoolean("ShutterHold"),"remote hold and save");
        operate(pump,"AUTO");advance(125);
        check(shutter.travel()==0,"automatic return");
        l.removeBlock(lintel.south(),false);advance(6);
        arrow(glass,2);advance(7);
        fit("emergency_repair_kit",glass,Direction.SOUTH,true);
        check(l.getBlockState(glass).getBlock() instanceof HullPatch && read().contains("fault=PATCH"),"kit replaces cracked pane");
        fit("observation_window",glass,Direction.SOUTH,true);
        check(l.getBlockState(glass).getValue(HORIZONTAL_FACING)==Direction.NORTH && damage()==0,"window keeps frame facing");
        arrow(glass,2);tick(glass);tick(glass);advance(75);
        check(bilge.breached() && l.getBlockState(glass).is(Blocks.WATER) && read().contains("integrity=0") &&
            sounds.containsAll(List.of("station.pop","station.hull","station.breach")),"rupture floods room even against running pump "+l.getBlockState(glass)+" "+sounds);
        fit("emergency_repair_kit",glass.below(),Direction.UP,true);advance(180);
        check(!bilge.alarm() && read().contains("integrity=50") && l.getBlockState(glass.north()).is(Blocks.WATER),
            "inside patch allows pump recovery without draining sea");
        for(int i=0;i<5;i++)tick(glass);
        check(l.getBlockState(glass).getValue(HullPatch.AGE)==5 && read().contains("seconds=20"),"last twenty seconds warning");
        tick(glass);advance(8);
        check(bilge.breached(),"expired patch restores water");
        diver.moveTo(glass.north(2).getCenter());
        fit("emergency_repair_kit",glass.above(),Direction.DOWN,true);
        check(l.getBlockState(glass).getValue(HullPatch.AGE)==0,"outside patch seals breach");
        fit("iron_plating",glass,Direction.NORTH,true);
        advance(180);
        check(!bilge.alarm() && l.getBlockState(glass).is(state("iron_plating").getBlock()),"permanent plating fitted from outside");
        fit("emergency_repair_kit",pump.south(3),Direction.SOUTH,false);
        cavern();
    }
    private void cavern()throws Exception{
        diver.moveTo(pump.east().getCenter());
        var hole=pump.south(3).above();
        var plug=hole.south();
        var stone=Blocks.DEEPSLATE.defaultBlockState();
        for(var p:BlockPos.betweenClosed(plug.west().below(),plug.east().above().south(3)))
            l.setBlockAndUpdate(p,stone);
        l.setBlockAndUpdate(hole,water);
        l.setBlockAndUpdate(plug,water);
        l.setBlockAndUpdate(plug.south(),water);
        l.setBlockAndUpdate(plug.south(2),water);
        l.setBlockAndUpdate(plug.south(3),water);
        advance(140);
        check(bilge.breached() && shutter.shut() && l.getBlockState(hole).is(Blocks.WATER),
            "open cavern defeats powered pump and closes intact windows");
        l.setBlockAndUpdate(plug,stone);
        advance(10);
        check(!bilge.breached() && read().contains("fault=SOUND") && bilge.alarm(),"solid rock behind missing block stops breach");
        l.removeBlock(pump.west(),false);
        advance(10);
        var record=bilge.saveWithoutMetadata(l.registryAccess());
        bilge.loadWithComponents(record,l.registryAccess());
        advance(30);
        check(bilge.alarm() && !bilge.breached() && bilge.getSpeed()==0,"recess still needs rotation after reload");
        l.setBlockAndUpdate(pump.west(),motor(Direction.EAST));
        // Water can flow back through the mouth of the recess while the
        // level is high. Exercise those ticks between pump strokes.
        for(int i=0;i<62;i++){
            advance(5);
            for(var q:BlockPos.betweenClosed(hole.north().below(),hole.above(2))){
                var f=l.getFluidState(q);
                if(!f.isEmpty())f.tick(l,q);
            }
        }
        check(!bilge.alarm() && l.isEmptyBlock(hole) && l.getBlockState(plug)==stone &&
            l.getBlockState(plug.south()).is(Blocks.WATER) && shutter.travel()==0,
            "sealed wall recess and room drain after reload without draining the cavern "+read()+" plug="+l.getBlockState(plug)+" hole="+l.getBlockState(hole)+" shutter="+shutter.travel()+" outer="+l.getBlockState(plug.south()));
        l.setBlockAndUpdate(hole,water);l.setBlockAndUpdate(plug,water);
        l.setBlockAndUpdate(plug.south(),stone);
        l.setBlockAndUpdate(hole.below(),water);
        l.setBlockAndUpdate(hole.below().south(),stone);
        var leak=hole.west(2);
        l.setBlockAndUpdate(leak,water);l.setBlockAndUpdate(leak.south(),water);
        advance(100);
        check(bilge.breached() && l.getBlockState(hole).is(Blocks.WATER),
            "second opening prevents recovery despite backed recess");
        l.setBlockAndUpdate(leak,stone);
        advance(300);
        check(!bilge.alarm() && l.isEmptyBlock(hole) && l.isEmptyBlock(plug) && l.isEmptyBlock(hole.below()) &&
            l.getBlockState(leak.south()).is(Blocks.WATER),"irregular enclosed recess drains as a unit");
        // A second wall on the room side of the commissioned shell is a
        // valid seal. Do not pump its exterior or try to restore the old wall.
        var backing=leak.north();
        l.setBlockAndUpdate(backing,stone);
        l.setBlockAndUpdate(leak,water);
        advance(60);
        check(!bilge.alarm() && l.getBlockState(leak).is(Blocks.WATER) && l.getBlockState(backing)==stone,
            "replacement inner wall isolates open water from the survey");
        l.setBlockAndUpdate(backing,water);
        advance(110);
        check(bilge.breached() && shutter.shut(),"removing replacement inner seal trips protection");
        l.setBlockAndUpdate(backing,stone);
        advance(340);
        check(!bilge.alarm() && l.getBlockState(leak).is(Blocks.WATER) && shutter.travel()==0,
            "automatic blinds resume when inner wall is restored");
    }
}
