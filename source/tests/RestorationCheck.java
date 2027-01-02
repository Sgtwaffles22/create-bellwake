package suitcheckmod;

import bellwake.*;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Create failure/recovery and physical transaction tests in a disposable dedicated world. */
final class RestorationCheck {
    static ItemStack item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();}
    static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));}
    static Object field(Object obj,String key)throws Exception{
        var f=obj.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(obj);
    }
    static BlockHitResult hit(BlockPos p){return new BlockHitResult(p.getCenter(),Direction.SOUTH,p,false);}
    static int output(ServerLevel l,BlockPos p){return l.getBlockState(p).getAnalogOutputSignal(l,p);}
    static void ok(boolean test,String label){
        if(!test)throw new AssertionError(label);
        System.out.println("PASS "+label);
    }
    private final ServerLevel l;
    private final ServerLevelData clock;
    private final Player diver;
    private static final InteractionHand MAIN=InteractionHand.MAIN_HAND;
    private static final List<String> REELS=List.of("tug","liner","survey","cable","paddle");
    private RestorationCheck(ServerLevel world){
        l=world;
        clock=(ServerLevelData)l.getLevelData();
        diver=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"Dockkeeper"));
        diver.getAbilities().mayBuild=true;
        diver.getAbilities().instabuild=false;
    }
    static void run(ServerLevel level)throws Exception{
        var suite=new RestorationCheck(level);
        long time=level.getGameTime();
        var high=new BlockPos(134,246,134);
        try{
            suite.plates(high);
            suite.recorder(high.east(4));
            suite.inertia(high.south(5));
            System.out.println("RESTORATION PASSED");
        }finally{suite.clock.setGameTime(time);}
    }
    static void sea(ServerLevel level)throws Exception{
        // Flat GameTest fixtures keep the sea level one block above the void.
        // Exercise the full underwater travel in the natural-world profiles.
        var suite=new RestorationCheck(level);
        long time=level.getGameTime();
        try{
            suite.rescue(new BlockPos(71,level.getSeaLevel()+8,71));
            System.out.println("RESCUE PASSED");
        }finally{suite.clock.setGameTime(time);}
    }
    void step(BlockPos... nodes){
        clock.setGameTime(l.getGameTime()+1);
        for(var q:nodes)if(l.getBlockEntity(q) instanceof KineticBlockEntity k)k.tick();
    }
    static Object call(Object obj,String name,Class<?>[] types,Object...args)throws Exception{
        var m=obj.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(obj,args);
    }
    void plates(BlockPos at)throws Exception{
        diver.moveTo(at.south().getCenter());
        for(var finish:List.of("iron","rusted","ochre","ivory","verdigris")){
            var plate=block("bellwake:"+finish+"_plating").defaultBlockState();
            l.setBlockAndUpdate(at,plate);
            var stack=item("bellwake:hull_band").copyWithCount(2);
            diver.setItemInHand(MAIN,stack);
            var c=new UseOnContext(diver,MAIN,hit(at));
            diver.getAbilities().mayBuild=false;
            ok(!stack.useOn(c).consumesAction() && stack.getCount()==2,"visitor cannot reinforce "+finish);
            diver.getAbilities().mayBuild=true;
            ok(stack.useOn(c).consumesAction() && !stack.useOn(c).consumesAction() && stack.getCount()==1,"one band fits "+finish);
            var blast=new Explosion(l,null,at.getX(),at.getY(),at.getZ(),6,false,Explosion.BlockInteraction.DESTROY);
            var safe=new Explosion(l,null,at.getX(),at.getY(),at.getZ(),6,false,Explosion.BlockInteraction.KEEP);
            var armor=l.getBlockState(at);
            armor.onExplosionHit(l,at,safe,(a,b)->{throw new AssertionError();});
            ok(armor.getValue(HullBand.BRACED) && l.getBlockState(at)==armor &&
                armor.getExplosionResistance(l,at,blast)>plate.getExplosionResistance(l,at,blast),
                finish+" braced resistance and no band lost to harmless blast");
            armor.onExplosionHit(l,at,blast,(a,b)->{throw new AssertionError();});
            ok(l.getBlockState(at)==plate,finish+" plate intact after destructive hit");
            plate.onExplosionHit(l,at,blast,(a,b)->{});
            ok(l.isEmptyBlock(at),finish+" unprotected plate obeys normal destruction");
        }
        diver.setItemInHand(MAIN,ItemStack.EMPTY);
    }
    HandCrankBlockEntity crank(BlockPos at,Direction face){
        l.setBlockAndUpdate(at,block("create:hand_crank").defaultBlockState().setValue(FACING,face));
        return (HandCrankBlockEntity)l.getBlockEntity(at);
    }
    void recorder(BlockPos at)throws Exception{
        var back=at.north();
        diver.moveTo(at.south(2).getBottomCenter());
        l.setBlockAndUpdate(at,block("bellwake:black_box_reader").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH));
        var reader=(BlackBoxReader.Deck)l.getBlockEntity(at);
        var crank=crank(back,Direction.NORTH);
        var key=BlackBoxReader.class.getDeclaredMethod("control",ServerPlayer.class,BlockPos.class,int.class);
        key.setAccessible(true);
        for(int i=0;i<10;i++)step(back,at);
        key.invoke(null,diver,at,2);
        ok(!(boolean)field(reader,"armed"),"locked replay rejected by server");
        for(int n=0;n<REELS.size();n++){
            var reel=item("bellwake:black_box_"+REELS.get(n));
            diver.setItemInHand(MAIN,reel);
            l.getBlockState(at).useItemOn(reel,l,diver,MAIN,hit(at));
            for(int i=0;i<15;i++)step(back,at);
            ok(output(l,at)==n && (boolean)field(reader,"armed") && (int)field(reader,"playing")==0,
                "reel "+n+" winding");
            ok(reader.calculateStressApplied()==0 && (float)field(reader,"wound")==240,"passive deck at tick 15");
            for(int i=0;i<12;i++){if(n%2!=0)crank.turn(true);step(back,at);}
            ok((int)field(reader,"playing")>0 && output(l,at)==15 && l.getBlockState(at).getValue(LIT) &&
                diver.getMainHandItem()==reel && reel.getCount()==1,"reel "+n+" copies without consuming");
            var tag=reader.saveWithoutMetadata(l.registryAccess());
            ok(tag.getInt("Collection")==((1<<(n+1))-1) && !tag.contains("Remaining"),"saved track mask without phantom playback");
            for(int i=0;i<301;i++)step(back,at);
            ok(reader.getSpeed()==0 && output(l,at)==n+1 && !l.getBlockState(at).getValue(LIT),"spring plays through without a motor");
        }
        var data=reader.saveWithoutMetadata(l.registryAccess());
        l.removeBlock(back,false);
        l.removeBlock(at,false);
        l.setBlockAndUpdate(at,block("bellwake:black_box_reader").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.SOUTH));
        reader=(BlackBoxReader.Deck)l.getBlockEntity(at);
        reader.loadWithComponents(data,l.registryAccess());
        crank=crank(back,Direction.NORTH);
        for(int i=0;i<12;i++)step(back,at);
        ok(output(l,at)==5,"reader keeps all five copies on reload");
        diver.moveTo(at.south(30).getBottomCenter());
        key.invoke(null,diver,at,3);
        ok(!(boolean)field(reader,"armed"),"out-of-reach replay rejected");
        diver.moveTo(at.south(2).getBottomCenter());
        key.invoke(null,diver,at,3);
        ok((boolean)field(reader,"armed"),"in-reach replay armed");
        for(int i=0;i<12;i++){crank.turn(false);step(back,at);}
        ok(output(l,at)==15 && (int)field(reader,"slot")==3,"replayed a stored copy through the packet handler, speed "+reader.getSpeed());
        key.invoke(null,diver,at,-1);
        ok(output(l,at)==5 && (int)field(reader,"playing")==0,"stop cuts the recording and releases the signal");
        l.removeBlock(back,false);l.removeBlock(at,false);diver.setItemInHand(MAIN,ItemStack.EMPTY);
    }

    @SuppressWarnings("unchecked")
    static BlockHitResult aim(ServerLevel l,BlockPos deck,Player viewer,BlockPos block){
        var feet=block.atY(deck.getY()+1);
        for(int range=1;range<=3;range++)for(var tile:BlockPos.betweenClosed(feet.offset(-range,0,-range),feet.offset(range,0,range))){
            if(!l.getBlockState(tile.below()).isFaceSturdy(l,tile.below(),Direction.UP))continue;
            viewer.moveTo(tile.getBottomCenter());
            if(!l.noCollision(viewer) || !viewer.canInteractWithBlock(block,0))continue;
            var h=l.clip(new ClipContext(viewer.getEyePosition(),block.getCenter(),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,viewer));
            if(h.getType()==HitResult.Type.BLOCK && h.getBlockPos().equals(block))return h;
        }
        throw new AssertionError("no standing reach to "+l.getBlockState(block)+" at "+block);
    }
    static void station(ServerLevel l,BlockPos deck,Rotation turn,int wall)throws Exception{
        var east=turn.rotate(Direction.EAST);
        var out=wall==-4?east.getOpposite():east;
        var gate=deck.relative(east,wall).above();
        var jamb=gate.relative(turn.rotate(wall==10?Direction.NORTH:Direction.SOUTH),2);
        var inner=(BilgePump.Drive)l.getBlockEntity(jamb.relative(out.getOpposite()));
        var spare=(BilgePump.Drive)l.getBlockEntity(jamb.relative(out));
        var wheel=(ReserveFlywheel.Rotor)l.getBlockEntity(jamb.relative(out,2));
        var crank=(HandCrankBlockEntity)l.getBlockEntity(jamb.relative(out,3));
        var door=(Bulkhead.Drive)l.getBlockEntity(gate);
        var at=deck.offset(new BlockPos(wall==10?14:wall==5?10:-7,2,wall==-4?-3:wall==5?2:3).rotate(turn));
        var reader=(BlackBoxReader.Deck)l.getBlockEntity(at);
        var wind=l.getBlockEntity(at.relative(east));
        ok(reader!=null && wind==null && wheel!=null && crank!=null && spare!=null && inner!=null && door!=null,
            "generated reserve, shaftless reader and reserve crank "+deck+" "+turn);
        var witness=aboard(l,at,"Archivist");
        var reel=item("bellwake:black_box_survey");
        for(var q:List.of(wheel.getBlockPos(),crank.getBlockPos()))aim(l,deck,witness,q);
        var sight=aim(l,deck,witness,at);
        ok(witness.canInteractWithBlock(at,0),"standing reach to reader, flywheel and reserve crank "+deck);
        witness.setItemInHand(MAIN,reel);
        l.getBlockState(at).useItemOn(reel,l,witness,MAIN,sight);
        for(int i=0;i<25;i++)reader.tick();
        ok(reader.getSpeed()==0 && output(l,at)==15 && reel.getCount()==1,"station deck automatically plays the survey log");
        for(int i=0;i<300;i++)reader.tick();
        ok(output(l,at)==1,"station keeps a local copy");
        Runnable tick=()->{crank.tick();wheel.tick();spare.tick();inner.tick();door.tick();};
        for(int i=0;i<300;i++){crank.turn(false);tick.run();}
        ok(wheel.getSpeed()!=0 && spare.getSpeed()==wheel.getSpeed() && output(l,wheel.getBlockPos())>2 &&
            !spare.alarm() && !inner.alarm(),"bilge crank winds reserve through the shaft "+wheel.getSpeed());
        for(int i=0;i<40;i++)tick.run();
        var charge=(float)field(wheel,"charge");
        for(int i=0;i<40;i++)tick.run();
        ok(spare.getSpeed()==0 && charge==(float)field(wheel,"charge"),"dry room conserves stored rotation");
        var shell=(List<BlockPos>)field(spare,"shell");
        var hole=shell.stream().filter(p->l.getBlockState(p).getBlock() instanceof ObservationWindow)
            .filter(p->Direction.Plane.HORIZONTAL.stream().anyMatch(d->l.getBlockState(p.relative(d)).is(Blocks.WATER)))
            .findFirst().orElseThrow();
        var glass=l.getBlockState(hole);
        l.setBlockAndUpdate(hole,Blocks.WATER.defaultBlockState());
        for(int i=0;i<55;i++)tick.run();
        ok(spare.breached() && !l.getBlockState(gate).getValue(OPEN) && (float)field(wheel,"charge")==charge,
            "reserve waits for seal, gate closes on second compartment");
        l.setBlockAndUpdate(hole,glass);
        boolean driven=false;
        for(int i=0;i<400;i++){tick.run();driven|=Math.abs(spare.getSpeed())==16;}
        ok(driven && !spare.alarm() && spare.pressure()==10 && l.getBlockState(gate).getValue(OPEN)
            && spare.getSpeed()==0 && (float)field(wheel,"charge")<charge && output(l,wheel.getBlockPos())>0,
            "hands-free reserve drains sealed room, gate reopens, wheel sleeps at "+deck+" rpm="+spare.getSpeed()+" air="+spare.pressure());
    }

    void inertia(BlockPos at)throws Exception{
        var source=at.west();
        var out=at.east();
        var body=block("bellwake:reserve_flywheel").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.WEST);
        l.setBlockAndUpdate(at,body);
        var wheel=(ReserveFlywheel.Rotor)l.getBlockEntity(at);
        var mount=block("bellwake:black_box_reader").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.EAST);
        l.setBlockAndUpdate(out,mount);
        var load=(BlackBoxReader.Deck)l.getBlockEntity(out);
        var crank=crank(source,Direction.WEST);
        for(int i=0;i<12;i++)step(source,at,out);
        ok(output(l,at)==0 && wheel.getSpeed()==0 && load.getSpeed()==0,"empty flywheel cannot start a network");
        diver.moveTo(at.south().getBottomCenter());diver.setShiftKeyDown(true);diver.setItemInHand(MAIN,ItemStack.EMPTY);
        for(int i=0;i<2;i++)body.useWithoutItem(l,diver,hit(at));
        diver.setShiftKeyDown(false);
        ok((float)field(wheel,"charge")==640,"hand winding, repeated click limited to one stroke");
        for(int i=0;i<28;i++)step(source,at,out);
        ok((float)field(wheel,"charge")==0,"manual reserve runs down");
        for(int i=0;i<120;i++){crank.turn(true);step(source,at,out);}
        var saved=wheel.saveWithoutMetadata(l.registryAccess());
        float speed=wheel.getSpeed(),charge=saved.getFloat("Inertia");
        ok(Math.abs(speed)==32 && load.getSpeed()==speed && charge>=3600 && charge<=3840 &&
            wheel.calculateStressApplied()==4 && output(l,at)>0,"inline flywheel charged by reverse Hand Crank to "+charge+" with reader spinning at "+speed);
        l.removeBlock(source,false);
        for(int i=0;i<13;i++)step(at,out);
        ok(wheel.getSpeed()==Math.copySign(16,speed) && load.getSpeed()==wheel.getSpeed() &&
            wheel.calculateAddedStressCapacity()==12 && (float)field(wheel,"charge")<charge,
            "Create network restarted through reserve in original direction "+wheel.getSpeed()+" / "+load.getSpeed());
        var brake=at.above();
        l.setBlockAndUpdate(brake,Blocks.REDSTONE_BLOCK.defaultBlockState());
        for(int i=0;i<8;i++)step(at,out);
        float hold=(float)field(wheel,"charge");
        for(int i=0;i<45;i++)step(at,out);
        ok(hold>0 && hold==(float)field(wheel,"charge") && load.getSpeed()==0 && wheel.getSpeed()==0,"redstone brake conserves reserve");
        saved=wheel.saveWithoutMetadata(l.registryAccess());
        l.removeBlock(at,false);
        l.setBlockAndUpdate(at,body);
        wheel=(ReserveFlywheel.Rotor)l.getBlockEntity(at);
        wheel.loadWithComponents(saved,l.registryAccess());
        for(int i=0;i<12;i++)step(at,out);
        ok(hold==(float)field(wheel,"charge") && wheel.getSpeed()==0 && output(l,at)>0,"reserve and brake survive reload");
        l.removeBlock(brake,false);
        for(int i=0;i<12;i++)step(at,out);
        ok(load.getSpeed()==Math.copySign(16,speed),"brake released into restored network");
        crank=crank(source,Direction.WEST);
        for(int i=0;i<25;i++){crank.turn(true);step(source,at,out);}
        ok(wheel.getSpeed()==speed && load.getSpeed()==speed && !wheel.isSource() && !wheel.isRemoved(),"returned power takes over from emergency drive");
        for(int i=0;i<25;i++)step(source,at,out);
        ok(wheel.getSpeed()==Math.copySign(16,speed) && load.getSpeed()==wheel.getSpeed(),"crank expiry engages clutch without physically removing input");
        for(int i=0;i<220;i++)step(source,at,out);
        ok(output(l,at)==0 && wheel.getSpeed()==0 && load.getSpeed()==0 && !l.getBlockState(at).getValue(LIT),"exhausted wheel stops drive");
        l.removeBlock(source,false);l.removeBlock(out,false);l.removeBlock(at,false);
        l.setBlockAndUpdate(at,body);
        wheel=(ReserveFlywheel.Rotor)l.getBlockEntity(at);
        crank=crank(source,Direction.WEST);
        for(int i=0;i<75;i++){crank.turn(false);step(source,at);}
        l.removeBlock(source,false);
        for(int i=0;i<8;i++)step(at);
        l.setBlockAndUpdate(out,body);
        var second=(ReserveFlywheel.Rotor)l.getBlockEntity(out);
        for(int i=0;i<32;i++)step(at,out);
        ok(Math.abs(wheel.getSpeed())==16 && wheel.getSpeed()==second.getSpeed() && (float)field(second,"charge")==0,
            "a second reserve transmits the spinning shaft without harvesting emergency power");
        for(int i=0;i<100;i++)step(at,out);
        ok(output(l,at)==0 && wheel.getSpeed()==0 && second.getSpeed()==0 && output(l,out)==0,
            "tandem reserves stop after spending only the original charge");
        l.removeBlock(out,false);l.removeBlock(at,false);
    }
    static void use(Object gear,Player p,BlockPos pos,String key,int slot)throws Exception{
        var type=Class.forName("bellwake.BellEquipment$Action");
        var op=Arrays.stream(type.getEnumConstants()).filter(x->x.toString().equals(key)).findFirst().orElseThrow();
        var m=gear.getClass().getDeclaredMethod("request",Player.class,BlockPos.class,type,int.class);
        m.setAccessible(true);m.invoke(null,p,pos,op,slot);
    }
    static void shift(DivingBell bell,Player p)throws Exception{call(bell,"shift",new Class[]{Player.class},p);}
    static int status(DivingBell bell)throws Exception{return (int)call(bell,"state",new Class[]{});}
    static boolean free(DivingBell bell)throws Exception{return (boolean)call(bell,"released",new Class[]{});}
    static Player aboard(ServerLevel level,BlockPos pos,String name){
        return new Player(level,pos,0,new GameProfile(UUID.randomUUID(),name)){
            public boolean isSpectator(){return false;}
            public boolean isCreative(){return false;}
        };
    }
    void rescue(BlockPos pos)throws Exception{
        int sea=l.getSeaLevel();
        var chunk=new ChunkPos(pos);
        l.setChunkForced(chunk.x,chunk.z,true);
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)l.getChunk(chunk.x+x,chunk.z+z);
        while(l.getChunkSource().pollTask()){}
        ok(l.hasChunksAt(pos.offset(-5,-43,-5),pos.offset(5,4,5)),
            "rescue fixture loaded at "+pos+" sea="+sea);
        for(var q:BlockPos.betweenClosed(pos.offset(-4,-42,-4),pos.offset(4,4,4)))
            l.setBlock(q,(q.getY()<sea?Blocks.WATER:Blocks.AIR).defaultBlockState(),18);
        var pilot=aboard(l,pos,"Lifeboat");
        var passenger=aboard(l,pos,"Mate");
        pilot.getAbilities().mayBuild=true;
        pilot.getAbilities().instabuild=false;
        pilot.getInventory().clearContent();
        pilot.moveTo(pos.south(2).getCenter());
        var motor=block("create:creative_motor").defaultBlockState().setValue(FACING,Direction.WEST);
        l.setBlockAndUpdate(pos,block("bellwake:bell_winch").defaultBlockState().setValue(HORIZONTAL_FACING,Direction.EAST));
        l.setBlockAndUpdate(pos.east(),motor);
        for(int i=0;i<32;i++)step(pos.east(),pos);
        var drive=(BellWinch.Drive)l.getBlockEntity(pos);
        var gear=field(drive,"gear");
        var launched=l.getEntitiesOfClass(DivingBell.class,new AABB(pos).inflate(4));
        var uuid=drive.saveWithoutMetadata(l.registryAccess()).getUUID("Cabin");
        ok(launched.size()==1 && launched.getFirst()==l.getEntity(uuid),
            "one visible bell matches the winch ID, count "+launched.size()+" indexed "+l.getEntity(uuid));
        var cabin=launched.getFirst();
        Runnable tick=()->{step(pos.east(),pos);cabin.tickCount++;cabin.tick();};
        var inventory=pilot.getInventory();
        inventory.setItem(3,item("bellwake:bell_ballast"));
        inventory.setItem(4,item("bellwake:breakaway_coupling"));
        use(gear,pilot,pos,"FIT_COUPLING",3);
        ok((boolean)field(gear,"coupling") && inventory.getItem(4).isEmpty(),"installed independent coupling at home stop");
        use(gear,pilot,pos,"REMOVE_COUPLING",3);
        use(gear,pilot,pos,"REMOVE_COUPLING",3);
        ok(!(boolean)field(gear,"coupling") && inventory.countItem(item("bellwake:breakaway_coupling").getItem())==1,"coupling returned only once");
        use(gear,pilot,pos,"FIT_COUPLING",3);
        use(gear,pilot,pos,"FIT",3);
        for(int i=0;i<500;i++)tick.run();
        var n=drive.saveWithoutMetadata(l.registryAccess());
        ok((int)field(gear,"charge")==6400 && n.getBoolean("Breakaway") && n.getInt("Charge")==6400,"dry powered winch fully charged ballast and saved coupling");
        pilot.moveTo(cabin.position());
        passenger.moveTo(cabin.position());
        ok(cabin.interact(pilot,MAIN).consumesAction() && cabin.interact(passenger,MAIN).consumesAction(),"pilot and passenger boarded");
        use(gear,pilot,pos,"RELEASE",3);
        ok(!free(cabin) && (int)field(gear,"charge")==6400,"cannot release at the upper stop");
        shift(cabin,pilot);
        for(int i=0;i<1250 && cabin.getY()>sea-23;i++)tick.run();
        ok(cabin.getY()<=sea-23,"winch lowered bell through waterline");
        l.removeBlock(pos.east(),false);
        for(int i=0;i<10;i++)tick.run();
        ok(drive.getSpeed()==0,"rescue starts without power");
        use(gear,passenger,pos,"RELEASE",3);
        ok(!free(cabin),"passenger cannot release cable");
        use(gear,pilot,pos,"RELEASE",3);
        ok(free(cabin) && (int)field(gear,"charge")==0 && (double)call(cabin,"cable",new Class[]{})==0,"pilot releases once and spends the ballast");
        var barrier=pos.below(18);
        l.setBlockAndUpdate(barrier,Blocks.STONE.defaultBlockState());
        for(int i=0;i<24;i++)tick.run();
        double y=cabin.getY();
        for(int i=0;i<24;i++)tick.run();
        ok(status(cabin)==16 && y==cabin.getY() && y<barrier.getY()-2 && cabin.getPassengers().size()==2,"snag stops both riders below solid obstruction "+y);
        var held=new CompoundTag();
        cabin.saveWithoutId(held);
        ok(held.getInt("Escape")>0 && held.getInt("Reserve")<2350 && held.getInt("Reserve")>2000,
            "free cabin saves rescue state and uses real passenger air");
        cabin.load(held);
        for(int i=0;i<6;i++)tick.run();
        ok(free(cabin) && status(cabin)==16 && cabin.getPassengers().size()==2 && cabin.getY()==y
            && l.getEntitiesOfClass(DivingBell.class,new AABB(pos).inflate(45)).size()==1,
            "rescue state round-trips at the obstruction without replacing the occupied cabin");
        l.setBlockAndUpdate(barrier,Blocks.WATER.defaultBlockState());
        for(int i=0;i<100;i++)tick.run();
        ok(status(cabin)==15 && cabin.getY()==sea-.25 && free(cabin),"clearing the path resumes ascent and floats at sea level");
        use(gear,passenger,pos,"REATTACH",3);
        ok(free(cabin),"passenger cannot reattach the pilot's line");
        use(gear,pilot,pos,"REATTACH",3);
        ok(!free(cabin) && cabin.getY()==sea-.25,"pilot recaptures cable with no teleport");
        l.setBlockAndUpdate(pos.east(),motor);
        for(int i=0;i<16;i++)tick.run();
        shift(cabin,pilot);
        for(int i=0;i<700;i++)tick.run();
        ok(cabin.getY()==pos.getY()-3 && (int)field(gear,"charge")==6400,"Create winch hauls back and recharges");
        shift(cabin,pilot);
        for(int i=0;i<1050 && cabin.getY()>sea-18;i++)tick.run();
        ok(cabin.getY()<=sea-18,"second run below water");
        l.removeBlock(pos,false);
        ok(!cabin.isRemoved() && free(cabin),"broken winch automatically releases occupied bell");
        for(int i=0;i<80;i++)tick.run();
        var pin=item("bellwake:breakaway_coupling").getItem();
        ok(l.getEntitiesOfClass(ItemEntity.class,new AABB(pos).inflate(4)).stream().filter(e->e.getItem().is(pin)).mapToInt(e->e.getItem().getCount()).sum()==1,
            "one physical coupling dropped at original hoist");
        ok(cabin.getY()==sea-.25 && cabin.getPassengers().size()==2,"rescue survives loss of anchor");
        pilot.stopRiding();passenger.stopRiding();
        for(int i=0;i<201;i++)tick.run();
        ok(cabin.isRemoved(),"unoccupied orphan retired without duplicating gear");
        l.setChunkForced(chunk.x,chunk.z,false);
    }
}
