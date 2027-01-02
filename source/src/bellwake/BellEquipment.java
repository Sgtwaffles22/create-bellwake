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
            if(loaded==isEmpty()){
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
    int separation;
    long pullTick=Long.MIN_VALUE;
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
        if(bell.level() instanceof ServerLevel world && bell.tickCount%20==0)
            DeepSounds.cabin(world,bell,this);
        if(!has(BALLAST) || charge>=FULL || !powered() || !bell.docked()
            || !drive.getLevel().getBlockState(drive.getBlockPos().above()).isAir())return;
        int before=percent();
        charge=Math.min(FULL,charge+Math.max(1,Math.round(Math.abs(drive.getSpeed()))));
        if(charge==FULL || before/5!=percent()/5)update();
        else drive.setChanged();
    }
    void save(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
        tag.putBoolean("HeavyCase",freight);
        tag.putBoolean("Breakaway",coupling);
        tag.putBoolean("HushCoil",quiet);
        if(!packet && freight)tag.putInt("Unlashing",separation);
        tag.putInt("Charge",charge);
        tag.putBoolean("Lamps",lamps);
        tag.putBoolean("Landing",landing);
        if(packet){
            tag.putInt("Gear",mask);
            tag.putLong("Test",testUntil);
            tag.putBoolean("Loaded",loaded);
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
        separation=freight?Math.clamp(tag.getInt("Unlashing"),0,RecoveryWinch.COST):0;
        lamps=tag.getBoolean("Lamps");
        landing=tag.getBoolean("Landing");
        charge=Math.clamp(tag.getInt("Charge"),0,FULL);
        if(packet){
            mask=tag.getInt("Gear") & ((1<<COUNT)-1);
            testUntil=tag.getLong("Test");
            loaded=tag.getBoolean("Loaded");
            nextPing=tag.getLong("Ping");
        }else{
            ContainerHelper.loadAllItems(tag.getCompound("Modules"),modules.getItems(),provider);
            ContainerHelper.loadAllItems(tag.getCompound("Locker"),cargo.getItems(),provider);
            loaded=!cargo.isEmpty();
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
        if(!gear.access(p))return;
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
            var echo=new Signals.Echo(Tools.scan(level,bell.blockPosition()));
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
