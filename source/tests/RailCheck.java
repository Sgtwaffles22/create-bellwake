package suitcheckmod;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.DimensionPalette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.List;
import java.util.UUID;

/** One instance per isolated test world. Call once per server tick after loading the city. */
public final class RailCheck {
    private final List<String> route=List.of("Bell Station","Glasshouse","High Tide Flats","Pump Works","Bell Station");
    private ServerPlayer rider;
    private Drowned mob;
    private int step, tick, arrived;
    private String last;
    private boolean departed;

    public boolean run(ServerLevel level,BlockPos origin){
        tick++;
        city=origin;
        if(tick==3)for(int n=0;n<4;n++)click(level,at(n,-3,17,3));
        if(tick==5)checkMail(level,0);
        var bell=origin.offset(0,17,32);
        var manager=Create.RAILWAYS;
        if(tick==6||tick==110){
            var operator=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Dispatcher"));
            operator.moveTo(bell.getCenter());
            level.getBlockState(bell).useWithoutItem(level,operator,
                new BlockHitResult(bell.getCenter(),Direction.UP,bell,false));
        }
        if(tick>1900)throw new AssertionError("Timeout after "+last);
        if(manager.trains.isEmpty()&&tick<90)return false;
        if(manager.trains.size()>2)throw new AssertionError("Train count "+manager.trains.size());
        var train=manager.trains.values().stream().filter(t->!t.name.getString().equals("Bellwake Freight")).findFirst().orElseThrow();
        if(train.derailed||train.runtime.paused||train.carriages.size()!=1)throw new AssertionError("Service interrupted");
        var car=train.carriages.getFirst().anyAvailableEntity();
        if(tick==86){
            if(car==null||car.getContraption().getSeats().size()!=8)throw new AssertionError("Seat count");
            var profile=new GameProfile(UUID.randomUUID(),"Passenger");
            // FakePlayer refuses to mount. Use its offline connection only.
            rider=new ServerPlayer(level.getServer(),level,profile,ClientInformation.createDefault());
            rider.connection=new FakePlayer(level,profile).connection;
            mob=EntityType.DROWNED.create(level);
            mob.moveTo(car.position());
            mob.setNoAi(true);
            mob.setInvulnerable(true);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
            car.addSittingPassenger(mob,0);
            rider.moveTo(origin.offset(0,16,30).getCenter());
            if(!car.handlePlayerInteraction(rider,car.getContraption().getSeats().get(1),Direction.UP,InteractionHand.MAIN_HAND))
                throw new AssertionError("Could not board");
        }
        if(rider!=null){
            if(car==null||rider.getVehicle()!=car)throw new AssertionError("Lost passenger at "+tick);
            car.positionRider(rider);
            if(mob.getVehicle()!=car || mob.isInWall() || rider.isInWall())
                throw new AssertionError("Obstruction "+tick+" "+mob+" "+rider+" "+level.getBlockState(mob.blockPosition()));
            if(rider.distanceTo(car)>10)throw new AssertionError("Position "+rider);
        }
        if(tick==262){
            var dims=new DimensionPalette();
            var data=train.write(dims,level.registryAccess());
            var copy=Train.read(data.copy(),level.registryAccess(),manager.trackNetworks,dims);
            if(!copy.runtime.schedule.cyclic||copy.runtime.schedule.entries.size()!=4
                ||!copy.id.equals(train.id)||copy.runtime.currentEntry!=train.runtime.currentEntry)
                throw new AssertionError("Schedule serialization");
            System.out.println("PASS native Create train and schedule NBT round trip");
        }
        var stop=train.getCurrentStation();
        if(stop==null){
            if(!departed && tick-arrived<140)throw new AssertionError("Short dwell "+last);
            departed=true;
        }else if(!stop.name.equals(last)){
            last=stop.name;
            if(!last.equals(route.get(step)+" "+origin.getX()+" "+origin.getZ())||Math.abs(train.speed)>.02)
                throw new AssertionError("Unexpected arrival "+last+" speed "+train.speed);
            arrived=tick;
            departed=false;
            System.out.println("PASS stop "+(++step)+" at "+last+" tick "+tick+" rider "+(rider==null?"boarding":rider.blockPosition().subtract(origin)));
        }
        if(stop!=null)mail(level,tick-arrived);
        if(step==5 && tick-arrived==22){
            var punch=origin.offset(-3,17,31);
            var aim=level.clip(new net.minecraft.world.level.ClipContext(rider.getEyePosition(),punch.getCenter(),
                net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,rider));
            if(!aim.getBlockPos().equals(punch)||!rider.canInteractWithBlock(punch,0))
                throw new AssertionError("Mail punch out of reach "+rider.getEyePosition()+" "+aim);
            level.getBlockState(punch).useWithoutItem(level,rider,aim);
            System.out.println("PASS seated player reached the return punch");
        }
        if(step!=5||tick-arrived<60)return false;
        rider.stopRiding();
        if(rider.isPassenger())throw new AssertionError("Dismount");
        System.out.println("PASS eight-seat Tide Line passenger round trip and dismount");
        return true;
    }

    private BlockPos city;

    private BlockPos at(int n,int i,int h,int j){
        return switch(n){
            case 0 -> city.offset(i,h,28+j);
            case 1 -> city.offset(-38-j,h,i);
            case 2 -> city.offset(-i,h,-39-j);
            default -> city.offset(38+j,h,-i);
        };
    }

    static void click(ServerLevel level,BlockPos p){
        var clerk=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Clerk"));
        clerk.moveTo(p.getCenter());
        level.getBlockState(p).useWithoutItem(level,clerk,new BlockHitResult(p.getCenter(),Direction.UP,p,false));
    }

    private static net.minecraft.world.item.ItemStack item(String id){
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
            net.minecraft.resources.ResourceLocation.parse(id)).getDefaultInstance();
    }

    private static void relay(ServerLevel level,BlockPos p){
        var tech=new FakePlayer(level,new GameProfile(UUID.randomUUID(),"Mechanic"));
        for(String part:List.of("helmet","chestplate","leggings","boots")){
            var armor=item("bellwake:breaker_"+part);
            tech.setItemSlot(((net.minecraft.world.item.ArmorItem)armor.getItem()).getEquipmentSlot(),armor);
        }
        var tank=item("create:copper_backtank");
        tank.set(com.simibubi.create.AllDataComponents.BACKTANK_AIR,55);
        tech.getInventory().setItem(8,tank);
        tech.setItemInHand(InteractionHand.MAIN_HAND,item("bellwake:repair_fork"));
        tech.moveTo(p.getX()+.5,p.getY()+1.8-tech.getEyeHeight(),p.getZ()+.5,0,90);
        if(!bellwake.Tools.activate(tech))throw new AssertionError("Motor relay "+p);
    }

    private void checkMail(ServerLevel level,int count){
        for(int n=0;n<4;n++){
            boolean won=n==0?count==4:n<=count;
            var c=at(n,-11,16,4);
            boolean locked=net.minecraft.world.level.block.ChestBlock.isChestBlockedAt(level,c);
            boolean lit=level.getBlockState(at(n,-3,16,3)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
            if(won!=lit||won==locked)throw new AssertionError("Mail "+tick+" stop "+n+" lit "+lit+" locked "+locked);
            if(count==4){
                var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(c);
                if(chest.getLootTable()==null||chest.isEmpty())throw new AssertionError("Mail loot "+n);
            }
        }
        System.out.println("PASS mailbox checks at tick "+tick+" with "+count+" stamps");
    }

    private void mail(ServerLevel level,int elapsed){
        int n=(step-1)%4;
        if(elapsed==25||elapsed==115){
            for(int k=0;k<4;k++)
                if(level.getBlockState(at(k,-8,16,4)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)!=(k==n))
                    throw new AssertionError("Arrival indicator "+k+" tick "+tick);
        }
        switch(step){
            case 1 -> {
                if(elapsed==44)click(level,at(0,-3,17,3)); // missing stamps
                if(elapsed==84)for(int i:new int[]{13,10})relay(level,at(3,i,17,5));
                if(elapsed==100)click(level,at(3,-3,17,3)); // correct gears, wrong station
                if(elapsed==125)checkMail(level,0);
            }
            case 2 -> {
                if(elapsed==17||elapsed==77)click(level,at(1,-3,17,3));
                if(elapsed==39)checkMail(level,0);
                if(elapsed==42)for(int i:new int[]{-14,-12})
                    for(int j=0;j<(i==-14?3:2);j++)click(level,at(1,i,18,4));
                if(elapsed==122)checkMail(level,1);
            }
            case 3 -> {
                if(elapsed>=25&&elapsed<=105&&(elapsed-25)%20==0)
                    click(level,at(2,new int[]{-4,-3,-4,-4,-3}[(elapsed-25)/20],17,3));
                if(elapsed==40)checkMail(level,1);
                if(elapsed==139)checkMail(level,2);
            }
            case 4 -> {
                if(elapsed==49)click(level,at(3,-3,17,3));
                if(elapsed==95)checkMail(level,3);
            }
            case 5 -> {if(elapsed==60)checkMail(level,4);}
        }
    }
}
