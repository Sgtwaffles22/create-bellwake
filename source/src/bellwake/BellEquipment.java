package bellwake;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** The winch owns the equipment and cargo even when a cabin has to be recreated. */
final class BellEquipment {
    static final int LIGHT=0,SONAR=1,LOCKER=2,BALLAST=3,HOSE=4,CLAW=5,LEGS=6,BLACKOUT=7,DIALS=8,COUNT=9;
    static final int FULL=6400;
    enum Action { FIT, REMOVE, TOGGLE, PING, OPEN, BLOW, CONNECT, GRAB, LAND, TEST, SHIFT, REFILL,
        FIT_COUPLING, REMOVE_COUPLING, RELEASE, REATTACH }
    private final BellWinch.Drive drive;
    private final SimpleContainer modules=new SimpleContainer(COUNT);
    final SimpleContainer cargo=new SimpleContainer(27){
        @Override public boolean stillValid(Player p){
            return has(LOCKER) && access(p);
        }
        @Override public void setChanged(){
            super.setChanged();
            drive.setChanged();
            int space=spareSlots();
            if(loaded==isEmpty() || space!=freeSlots){
                freeSlots=space;
                loaded=!isEmpty();
                if(!drive.isRemoved() && drive.getLevel() instanceof ServerLevel)drive.sendData();
            }
        }
    };
    private int mask,charge;
    private boolean lamps,loaded,landing;
    private long testUntil;
    float speed(){return drive.getSpeed();}
    boolean autoLand(){return has(LEGS) && landing;}
    boolean red(){return has(BLACKOUT) && (!powered() || drive.getLevel().getGameTime()<testUntil);}
    boolean freight,quiet,coupling;
    boolean charged(){return coupling && has(BALLAST) && charge==FULL;}
    static final int UNLOAD_WORK=2048;
    static final int IDLE=0,UNLOADING=1,WAITING=2,NO_LOOT=3;
    int separation;
    long pullTick=Long.MIN_VALUE,retryAfter,deliveredUntil;
    // Only the space needed for the three case rolls goes over the wire, never locker contents.
    private int freeSlots=3;
    private int spareSlots(){
        int free=0;
        for(var stack:cargo.getItems())if(stack.isEmpty() && ++free==3)break;
        return free;
    }
    boolean room(int slots){return freeSlots>=slots;}
    int recovery;
    int unloaded(){return separation*100/UNLOAD_WORK;}
    boolean delivered(){return loaded && !freight && drive.getLevel().getGameTime()<deliveredUntil;}
    boolean hasCargo(){return loaded||freight;}
    private long nextPing;

    BellEquipment(BellWinch.Drive drive){this.drive=drive;}
    boolean has(int slot){return (mask & (1<<slot))!=0;}
    int mask(){return mask;}
    boolean powered(){return drive.getSpeed()!=0;}
    boolean lit(){return has(LIGHT) && lamps && powered();}
    int percent(){return charge*100/FULL;}
    int cooldown(){return (int)Math.max(0,Math.min(120,nextPing-drive.getLevel().getGameTime()));}
    void update(){
        drive.setChanged();
        drive.sendData();
    }
    void tick(DivingBell bell){
        if(!(bell.level() instanceof ServerLevel world))return;
        if(bell.tickCount%20==0)DeepSounds.cabin(world,bell,this);
        if(freight)unload(world,bell);
        if(!has(BALLAST) || charge>=FULL || !powered() || !bell.docked()
            || !drive.getLevel().getBlockState(drive.getBlockPos().above()).isAir())return;
        int before=percent();
        charge=Math.min(FULL,charge+Math.max(1,Math.round(Math.abs(drive.getSpeed()))));
        if(charge==FULL || before/5!=percent()/5)update();
        else drive.setChanged();
    }
    // The home drive already owns the sealed case and locker. Never advance at the
    // lower collar, while a crane is swung out, or with the shaft stopped.
    private void unload(ServerLevel world,DivingBell bell){
        long now=world.getGameTime();
        if(pullTick==now)return;
        pullTick=now;
        int previous=recovery,progress=unloaded()/5;
        recovery=IDLE;
        if(bell.docked() && has(LOCKER) && powered()){
            var home=drive.getBlockPos();
            recovery=UNLOADING;
            if(separation==0)world.playSound(null,home,DiveAudio.HAUL.get(),net.minecraft.sounds.SoundSource.BLOCKS,.68f,.84f);
            if(separation<UNLOAD_WORK){
                separation=Math.min(UNLOAD_WORK,separation+Math.max(1,Math.round(Math.abs(speed()))));
                drive.setChanged();
            }
            if(separation>=UNLOAD_WORK){
                // Keep the case intact until the three guaranteed stacks have room.
                if(!room(3))recovery=WAITING;
                else if(now<retryAfter)recovery=NO_LOOT;
                else{
                    var loot=Salvage.contents(world,home,"sunken_freight");
                    if(loot.isEmpty()){
                        retryAfter=now+40;
                        recovery=NO_LOOT;
                    }else{
                        freight=false;separation=0;recovery=IDLE;
                        deliveredUntil=now+120;
                        for(var reward:loot){
                            var spare=cargo.addItem(reward);
                            if(!spare.isEmpty())net.minecraft.world.level.block.Block.popResource(world,home,spare);
                        }
                        update();
                        world.playSound(null,home,DiveAudio.BRAKE.get(),net.minecraft.sounds.SoundSource.BLOCKS,.7f,1.24f);
                        for(var rider:bell.getPassengers())if(rider instanceof Player p)Salvage.tell(p,"done");
                        return;
                    }
                }
            }
        }
        if(recovery!=previous || unloaded()/5!=progress)update();
    }
    void save(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
        tag.putBoolean("HeavyCase",freight);
        tag.putBoolean("Breakaway",coupling);
        tag.putBoolean("HushCoil",quiet);
        if(freight)tag.putInt("Unlashing",separation);
        tag.putInt("Charge",charge);
        tag.putBoolean("Lamps",lamps);
        tag.putBoolean("Landing",landing);
        if(packet){
            tag.putInt("Gear",mask);
            tag.putLong("Test",testUntil);
            tag.putBoolean("Loaded",loaded);
            tag.putByte("Space",(byte)freeSlots);
            tag.putByte("Recovery",(byte)recovery);
            tag.putLong("Delivered",deliveredUntil);
            tag.putLong("Ping",nextPing);
        }else{
            tag.put("Modules",ContainerHelper.saveAllItems(new CompoundTag(),modules.getItems(),provider));
            tag.put("Locker",ContainerHelper.saveAllItems(new CompoundTag(),cargo.getItems(),provider));
        }
    }
    void load(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
        freight=tag.getBoolean("HeavyCase");
        coupling=tag.getBoolean("Breakaway");
        quiet=tag.getBoolean("HushCoil");
        separation=freight?Math.clamp(tag.getInt("Unlashing"),0,UNLOAD_WORK):0;
        lamps=tag.getBoolean("Lamps");
        landing=tag.getBoolean("Landing");
        charge=Math.clamp(tag.getInt("Charge"),0,FULL);
        if(packet){
            mask=tag.getInt("Gear") & ((1<<COUNT)-1);
            testUntil=tag.getLong("Test");
            loaded=tag.getBoolean("Loaded");
            freeSlots=tag.contains("Space")?Math.clamp(tag.getByte("Space"),0,3):3;
            recovery=tag.getByte("Recovery");
            deliveredUntil=tag.getLong("Delivered");
            nextPing=tag.getLong("Ping");
        }else{
            ContainerHelper.loadAllItems(tag.getCompound("Modules"),modules.getItems(),provider);
            ContainerHelper.loadAllItems(tag.getCompound("Locker"),cargo.getItems(),provider);
            loaded=!cargo.isEmpty();
            freeSlots=spareSlots();
            recovery=0;retryAfter=deliveredUntil=0;
            mask=0;
            for(int i=0;i<COUNT;i++)if(!modules.getItem(i).isEmpty())mask|=1<<i;
        }
    }
    void drop(ServerLevel level,BlockPos pos){
        if(coupling)net.minecraft.world.level.block.Block.popResource(level,pos,Bellwake.COUPLING.toStack());
        coupling=false;
        if(quiet)net.minecraft.world.level.block.Block.popResource(level,pos,Bellwake.BAFFLE.toStack());
        if(freight)net.minecraft.world.level.block.Block.popResource(level,pos,Bellwake.CASE.toStack());
        quiet=freight=false;separation=0;
        Containers.dropContents(level,pos,cargo);
        Containers.dropContents(level,pos,modules);
        mask=0;
    }
    private boolean access(Player p){
        if(!p.isAlive() || p.isSpectator() || drive.isRemoved() || p.level()!=drive.getLevel()
            || !(p.level() instanceof ServerLevel level))return false;
        BlockPos pos=drive.getBlockPos();
        if(!level.hasChunkAt(pos) || level.getBlockEntity(pos)!=drive || !level.mayInteract(p,pos))return false;
        var bell=drive.cabin(level);
        return bell!=null && !bell.released() && (p.getVehicle()==bell || (bell.docked() && p.canInteractWithBlock(pos,0)));
    }
    static void request(Player p,BlockPos pos,Action action,int slot){
        if(slot<0 || slot>=COUNT || !(p.level() instanceof ServerLevel level))return;
        boolean aboard=p.getVehicle() instanceof DivingBell bell && bell.anchor().equals(pos);
        if(aboard && p.getVehicle() instanceof DivingBell escaped && escaped.released()){
            if(action==Action.REFILL && slot<InteractionHand.values().length)escaped.refill(p,InteractionHand.values()[slot]);
            if(action==Action.REATTACH && slot==BALLAST && p==escaped.getFirstPassenger()
                && p.isAlive() && !p.isSpectator() && escaped.rescue.canCatch())escaped.shift(p);
            return;
        }
        if(!aboard && !p.canInteractWithBlock(pos,0))return;
        if(!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof BellWinch.Drive drive))return;
        var gear=drive.gear;
        if(!gear.access(p)){
            if(!aboard && action==Action.OPEN && slot==LOCKER && p.isAlive() && !p.isSpectator())
                p.displayClientMessage(Component.translatable("bellwake.gear.dock_first"),true);
            return;
        }
        var bell=drive.cabin(level);
        // For REFILL the byte selects a hand. Never accept an air amount from the client.
        if(action==Action.REFILL){
            if(aboard && slot<InteractionHand.values().length)bell.refill(p,InteractionHand.values()[slot]);
            return;
        }
        if(action==Action.FIT || action==Action.REMOVE){
            if(!aboard && p.mayBuild() && bell.docked()){
                if(action==Action.FIT && !bell.canFit(gear.mask | (1<<slot))){
                    p.displayClientMessage(Component.translatable("bellwake.bell.clear"),true);
                    return;
                }
                gear.service(p,slot,action==Action.FIT);
            }
            return;
        }
        if(action==Action.FIT_COUPLING || action==Action.REMOVE_COUPLING){
            if(!aboard && p.mayBuild() && bell.docked() && slot==BALLAST)
                gear.serviceCoupling(p,action==Action.FIT_COUPLING);
            return;
        }
        if(!gear.has(slot))return;
        if(action==Action.OPEN && slot==LOCKER){
            p.openMenu(new SimpleMenuProvider((id,inventory,player)->ChestMenu.threeRows(id,inventory,gear.cargo),
                Component.translatable("item.bellwake.bell_locker")));
            return;
        }
        if(!aboard)return;
        if(action==Action.CONNECT && slot==HOSE){bell.rig.hose(p);return;}
        if(p==bell.getFirstPassenger()){
            if(action==Action.GRAB && slot==CLAW){bell.rig.launch(p,gear);return;}
            if(action==Action.SHIFT && slot==DIALS){bell.shift(p);return;}
            if(action==Action.LAND && slot==LEGS){
                gear.landing=!gear.landing;
                gear.update();
                bell.playSound(DiveAudio.SWITCH.get(),.6f,1.1f);
                return;
            }
            if(action==Action.TEST && slot==BLACKOUT && gear.powered()){
                gear.testUntil=level.getGameTime()+60;
                gear.update();
                bell.playSound(DiveAudio.WARNING.get(),.4f,.85f);
                return;
            }
        }
        if(action==Action.PING && slot==SONAR && gear.powered() && gear.cooldown()==0){
            gear.nextPing=level.getGameTime()+120;
            var echo=new Signals.Echo(Tools.scan(level,bell.blockPosition(),bell.rig.findCase(Tools.RANGE)));
            for(var rider:bell.getPassengers())if(rider instanceof ServerPlayer listener)
                PacketDistributor.sendToPlayer(listener,echo);
            bell.playSound(DiveAudio.SWEEP.get(),.65f,.72f);
        }else if(p==bell.getFirstPassenger() && action==Action.TOGGLE && slot==LIGHT){
            gear.lamps=!gear.lamps;
            bell.playSound(DiveAudio.SWITCH.get(),.7f,1);
        }else if(action==Action.RELEASE && slot==BALLAST && p==bell.getFirstPassenger() && gear.charged()
                && bell.rescue.launch(drive,false)){
            gear.charge=0;
        }else if(p==bell.getFirstPassenger() && action==Action.BLOW && slot==BALLAST
                 && gear.charge==FULL && bell.blow()){
            gear.charge=0;
        }else return;
        gear.update();
    }
    private void serviceCoupling(Player p,boolean fit){
        if(coupling==fit)return;
        var item=Bellwake.COUPLING.toStack();
        if(fit){
            int index=p.getInventory().findSlotMatchingItem(item);
            if(index<0)return;
            p.getInventory().getItem(index).consume(1,p);
        }else if(!p.isCreative() || !p.getInventory().contains(item))p.getInventory().placeItemBackInInventory(item);
        coupling=fit;
        p.getInventory().setChanged();
        p.level().playSound(null,drive.getBlockPos(),DiveAudio.ENGAGE.get(),net.minecraft.sounds.SoundSource.BLOCKS,.6f,fit?1f:.8f);
        update();
    }
    private void service(Player p,int slot,boolean fit){
        if(has(slot)==fit)return;
        var item=Bellwake.BELL_MODULES.get(slot).get();
        if(fit){
            ItemStack source=ItemStack.EMPTY;
            for(int i=0;i<p.getInventory().getContainerSize();i++){
                var stack=p.getInventory().getItem(i);
                if(stack.is(item)){source=stack;break;}
            }
            if(source.isEmpty())return;
            modules.setItem(slot,source.copyWithCount(1));
            source.consume(1,p);
            mask|=1<<slot;
        }else{
            if(slot==LOCKER && (!cargo.isEmpty() || freight)){
                p.displayClientMessage(Component.translatable("bellwake.gear.empty"),true);
                return;
            }
            var stack=modules.removeItemNoUpdate(slot);
            if(!p.isCreative() || !p.getInventory().contains(stack))p.getInventory().placeItemBackInInventory(stack);
            mask&=~(1<<slot);
        }
        if(slot==BALLAST)charge=0;
        if(slot==LIGHT)lamps=fit;
        if(slot==LEGS)landing=fit;
        if(slot==BLACKOUT)testUntil=0;
        p.getInventory().setChanged();
        p.level().playSound(null,drive.getBlockPos(),DiveAudio.ENGAGE.get(),net.minecraft.sounds.SoundSource.BLOCKS,.55f,fit?1f:.8f);
        update();
    }
}
