package bellwake;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.PacketDistributor;

/** An independent, single-launch air reservoir. Only the server can spend it. */
public final class Ascent {
    private static final Map<ServerPlayer,State> DIVERS=new WeakHashMap<>();
    private static final double SPEED=3.4;
    private static final class State {
        // Track which real tank ran dry. Removing the last filled tank next to
        // an empty spare must never spend a rescue charge.
        ItemStack lastSupply=ItemStack.EMPTY;
        boolean autoBlocked;
        int nextTry,nextWarning,end,lastRise;
        double target,lastY;
        net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
    }
    private static boolean eligible(Player p){
        return p.isAlive() && !p.isSpectator() && !p.isPassenger() && !p.isFallFlying()
            && !p.getAbilities().flying && p.getEyeInFluidType()==NeoForgeMod.WATER_TYPE.value()
            && Diving.suit(p)!=null;
    }
    static boolean rising(Player p){
        if(p instanceof ServerPlayer server){
            State s=DIVERS.get(server);
            return s!=null && s.end>server.tickCount;
        }
        return Signals.lifting(p);
    }
    private static ItemStack charged(Player p){
        for(var item:p.getInventory().items)
            if(item.is(Bellwake.ASCENT.get()) && RescueTank.full(item))return item;
        var other=p.getOffhandItem();
        return other.is(Bellwake.ASCENT.get()) && RescueTank.full(other)?other:ItemStack.EMPTY;
    }

    // Follow this exact water column. Test the diver's full width and standing height
    // so ice, glass, a hatch lip or a covered passage cannot spend a charge.
    static double surface(ServerPlayer p){
        var pos=BlockPos.containing(p.getX(),p.getEyeY(),p.getZ()).mutable();
        var level=p.serverLevel();
        while(pos.getY()<level.getMaxBuildHeight()-1 && level.getFluidState(pos).is(FluidTags.WATER))
            pos.move(0,1,0);
        double y=pos.getY()+.12;
        if(!level.getBlockState(pos).isAir())return Double.NaN;
        var box=p.getBoundingBox();
        double height=y-p.getEyeY()+Math.max(0,1.8-p.getBbHeight());
        if(!level.noBlockCollision(p,box.expandTowards(0,height,0)))return Double.NaN;
        return y;
    }
    static void request(ServerPlayer p){
        if(!eligible(p)){
            p.displayClientMessage(Component.translatable("bellwake.rescue.seal"),true);
            return;
        }
        State s=DIVERS.computeIfAbsent(p,k->new State());
        if(s.end!=0 || p.tickCount<s.nextTry)return;
        launch(p,s,false);
    }
    private static void launch(ServerPlayer p,State s,boolean automatic){
        s.nextTry=p.tickCount+10;
        ItemStack module=charged(p);
        if(module.isEmpty()){
            if(!automatic)p.displayClientMessage(Component.translatable("bellwake.rescue.empty"),true);
            return;
        }
        double surface=surface(p);
        if(!Double.isFinite(surface)){
            // Only an actual obstruction can latch the warning. Automatic retries
            // keep checking the water column without replaying the alarm.
            if(!automatic || !s.autoBlocked){
                p.displayClientMessage(Component.translatable("bellwake.rescue.blocked"),true);
                if(!p.isSilent() && p.tickCount>=s.nextWarning){
                    p.playNotifySound(DiveAudio.BLOCKED.get(),SoundSource.PLAYERS,.65f,1);
                    s.nextWarning=p.tickCount+20;
                }
            }
            if(automatic)s.autoBlocked=true;
            return;
        }
        if(surface-p.getEyeY()<.25){
            s.autoBlocked=false;
            if(!automatic)p.displayClientMessage(Component.translatable("bellwake.rescue.shallow"),true);
            return;
        }
        module.set(AllDataComponents.BACKTANK_AIR,0);
        p.getInventory().setChanged();
        s.autoBlocked=false;
        s.lastSupply=ItemStack.EMPTY;
        s.target=surface;
        s.dimension=p.level().dimension();
        s.lastRise=p.tickCount;
        s.lastY=p.getY();
        s.end=p.tickCount+Math.min(1600,80+(int)Math.ceil((surface-p.getEyeY())/2.8));
        p.displayClientMessage(Component.translatable("bellwake.rescue.launch"),true);
        // Bind the release to the diver, who can leave a stationary sound in five ticks.
        if(!p.isSilent())p.level().playSound(null,p,DiveAudio.DEPLOY.get(),SoundSource.PLAYERS,.88f,1);
        signal(p,true);
        thrust(p,s);
    }
    private static void signal(ServerPlayer p,boolean on){
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Signals.Lift(p.getId(),on));
    }
    private static void stop(ServerPlayer p,State s){
        // Losing water eligibility is normal as the eyes cross the surface. Other
        // stops (a collision, unsealing, death or a dimension change) stay quiet.
        if(p.isAlive() && !p.isSilent() && !p.isSpectator() && Diving.suit(p)!=null
            && s.dimension==p.level().dimension() && Math.abs(p.getEyeY()-s.target)<.25
            && p.level().getBlockState(BlockPos.containing(p.getX(),s.target,p.getZ())).isAir()){
            p.level().playSound(null,p.getX(),s.target,p.getZ(),DiveAudio.SURFACE.get(),SoundSource.PLAYERS,.72f,1);
        }
        DIVERS.remove(p);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked=true;
        p.fallDistance=0;
        signal(p,false);
    }
    private static void thrust(ServerPlayer p,State s){
        double remaining=s.target-p.getEyeY();
        double speed=Math.min(SPEED,remaining);
        if(remaining<.05 || !p.level().noBlockCollision(p,p.getBoundingBox().expandTowards(0,speed,0))){
            stop(p,s);
            return;
        }
        p.setDeltaMovement(0,speed,0);
        p.hurtMarked=true;
        p.fallDistance=0;
        if((p.tickCount&1)==0)p.serverLevel().sendParticles(ParticleTypes.BUBBLE,
                p.getX(),p.getY()+.3,p.getZ(),14,.32,.24,.32,.09);
    }
    static void tick(ServerPlayer p){
        var s=DIVERS.get(p);
        if(s!=null && s.end!=0){
            if(!eligible(p) || s.dimension!=p.level().dimension() || p.tickCount>=s.end ||
                    p.tickCount-s.lastRise>40){stop(p,s);return;}
            if(p.getY()>s.lastY+.1){s.lastRise=p.tickCount;s.lastY=p.getY();}
            if(p.tickCount%10==0)signal(p,true);
            thrust(p,s);
            return;
        }
        if(!eligible(p)){
            DIVERS.remove(p);
            return;
        }
        if(p.isCreative()){
            // Creative has manual launch only. Retain its warning cooldown.
            if(s!=null){
                s.lastSupply=ItemStack.EMPTY;
                s.autoBlocked=false;
            }
            return;
        }
        if(charged(p).isEmpty()){DIVERS.remove(p);return;}
        if(s==null){s=new State();DIVERS.put(p,s);}
        var tanks=Diving.suppliedTanks(p);
        ItemStack supply=ItemStack.EMPTY;
        boolean connected=false;
        for(var tank:tanks){
            if(tank==s.lastSupply)connected=true;
            if(BacktankUtil.getAir(tank)>0)
                supply=tank;
        }
        if(!supply.isEmpty() || !connected){
            s.lastSupply=supply;
            s.autoBlocked=false;
            return;
        }
        if(p.tickCount>=s.nextTry)launch(p,s,true);
    }
}
