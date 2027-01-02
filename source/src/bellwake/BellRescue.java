package bellwake;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Only the cabin's shape, paint and air travel with a released bell. Inventories remain on the hoist. */
final class BellRescue {
    static final int RISING=14, FLOATING=15, SNAGGED=16, EQUALIZING=17;
    private static final int MASK=(1<<BellEquipment.COUNT)-1, FREE=1<<9, ADRIFT=1<<10, PAINT=11;
    private final DivingBell bell;
    private int abandoned;
    BellRescue(DivingBell bell){this.bell=bell;}
    static final class Coupling extends Item {
        Coupling(){super(new Properties().stacksTo(1));}
        @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> text,TooltipFlag flag){
            text.add(Component.translatable("bellwake.gear.pin_tip"));
        }
    }
    private int flags(){return bell.getEntityData().get(DivingBell.ESCAPE);}
    private void flags(int value){bell.getEntityData().set(DivingBell.ESCAPE,value);}
    boolean orphan(){return (flags()&ADRIFT)!=0;}
    boolean free(){return (flags()&FREE)!=0;}
    boolean canCatch(){
        return free() && !orphan() && (bell.state()==FLOATING || bell.state()==SNAGGED);
    }
    String statusKey(){
        return orphan() && bell.state()==FLOATING?"bellwake.gear.adrift":"bellwake.bell.state."+bell.state();
    }
    int mask(){return flags()&MASK;}
    static int detached(int mask,BellFinish paint,boolean orphan){
        return FREE|(orphan?ADRIFT:0)|(mask&MASK)|(paint.ordinal()<<PAINT);
    }
    BellFinish finish(){return BellFinish.values()[Math.clamp(flags()>>>PAINT,0,BellFinish.values().length-1)];}
    void save(CompoundTag n){if(free())n.putInt("Escape",flags());}
    void load(CompoundTag n){
        int data=n.getInt("Escape");
        flags((data&FREE)==0?0:data);
        if(free())bell.offLine(RISING);
    }
    private void warn(String key){
        for(var rider:bell.getPassengers())if(rider instanceof Player p)
            p.displayClientMessage(Component.translatable("bellwake.gear."+key),true);
    }
    boolean lostWinch(BellWinch.Drive drive){
        if(free()){flags(flags()|ADRIFT);return true;}
        return bell.isVehicle() && launch(drive,true);
    }
    boolean launch(BellWinch.Drive drive,boolean broken){
        if(free() || !drive.gear.charged() || !bell.isVehicle() || !bell.isAlive()
            || bell.cable()<.001 || !(bell.level() instanceof ServerLevel level))return false;
        if(!broken){
            if(bell.getY()>=level.getSeaLevel()-.25){warn("above");return false;}
            if(level.getBlockEntity(bell.blockPosition().below()) instanceof DockingCollar.Port port
                && !port.lock.clearForRescue(level,bell)){warn("roof");return false;}
        }
        flags(detached(drive.gear.mask(),drive.getBlockState().getValue(BellWinch.FINISH),broken));
        bell.offLine(RISING);
        bell.rig.release();
        bell.playSound(DiveAudio.DEPLOY.get(),.86f,.8f);
        warn(broken?"broken":"detached");
        return true;
    }
    void catchLine(Player p){
        if(bell.state()!=FLOATING && bell.state()!=SNAGGED)return;
        if(orphan() || !(bell.level() instanceof ServerLevel l) || !l.hasChunkAt(bell.anchor())
            || !(l.getBlockEntity(bell.anchor()) instanceof BellWinch.Drive d) || d.cabin(l)!=bell){
            warn("gone");return;
        }
        var tip=bell.anchor().getCenter().add(d.offset(d.travel));
        if(Math.abs(tip.x-bell.getX())>.01 || Math.abs(tip.z-bell.getZ())>.01 ||
            bell.getY()>bell.anchor().getY()-3+.001 || !bell.canFit(d.gear.mask())){
            warn("misaligned");return;
        }
        flags(0);
        bell.offLine(bell.cable()<.001 && !d.crane()?DivingBell.LOWER:DivingBell.RAISE);
        bell.playSound(DiveAudio.ENGAGE.get(),.76f,.84f);
        p.displayClientMessage(Component.translatable("bellwake.gear.caught"),true);
    }
    private void snag(){
        if(bell.state()!=SNAGGED)bell.playSound(DiveAudio.IMPACT.get(),.62f,.86f);
        bell.offLine(SNAGGED);
    }
    void tick(ServerLevel l){
        // This path has no dependency on the winch's chunk or shaft speed.
        bell.breathe(l,0);
        var anchor=bell.anchor();
        if(!orphan() && l.hasChunkAt(anchor) && (!(l.getBlockEntity(anchor) instanceof BellWinch.Drive drive)
            || drive.cabin(l)!=bell))flags(flags()|ADRIFT);
        if(orphan() && !bell.isVehicle()){
            if(++abandoned>=200){bell.discard();return;}
        }else abandoned=0;
        if(l.getBlockEntity(bell.blockPosition().below()) instanceof DockingCollar.Port port){
            if(!port.lock.clearForRescue(l,bell)){snag();return;}
            if(!port.release(bell,true)){bell.offLine(EQUALIZING);return;}
        }
        // A shallow hoist may have less than a full cabin's height above water.
        double top=l.getSeaLevel()-.25;
        if(!orphan())top=Math.min(top,anchor.getY()-3);
        double gap=top-bell.getY();
        if(gap<=.001){
            if(bell.state()!=FLOATING){
                bell.offLine(FLOATING);
                bell.playSound(DiveAudio.SURFACE.get(),.82f,1.0f);
                warn(orphan()?"gone":"afloat");
            }
            return;
        }
        double dy=Math.min(gap,gap>12?1.75:.5);
        if(!bell.canTravel(dy,mask())){snag();return;}
        bell.offLine(RISING);
        bell.setPos(bell.getX(),bell.getY()+dy,bell.getZ());
        if(bell.tickCount%3==0 && l.getFluidState(bell.blockPosition()).is(FluidTags.WATER))
            l.sendParticles(ParticleTypes.BUBBLE,bell.getX(),bell.getY()+.2,bell.getZ(),12,.75,.08,.75,.055);
    }
}
