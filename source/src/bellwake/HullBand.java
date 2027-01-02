package bellwake;

import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A replaceable impact band. The original block, seals and joined window edges stay in place. */
public final class HullBand extends Item {
    public static final BooleanProperty BRACED=BooleanProperty.create("braced");
    HullBand(){super(new Properties());}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.band.tip"));
    }
    @Override public InteractionResult useOn(UseOnContext c){
        var l=c.getLevel();
        var p=c.getClickedPos();
        var s=l.getBlockState(p);
        var user=c.getPlayer();
        if(!(s.getBlock() instanceof Plating || s.getBlock() instanceof ObservationWindow))return InteractionResult.PASS;
        if(user==null || !user.mayBuild() || user.isSpectator() || !l.mayInteract(user,p))return InteractionResult.FAIL;
        boolean damaged=s.hasProperty(ObservationWindow.DAMAGE) && s.getValue(ObservationWindow.DAMAGE)>0;
        if(damaged || s.getValue(BRACED)){
            if(!l.isClientSide)user.displayClientMessage(Component.translatable("bellwake.band."+(damaged?"repair":"already")),true);
            return InteractionResult.FAIL;
        }
        if(l instanceof ServerLevel server){
            if(!server.setBlockAndUpdate(p,s.setValue(BRACED,true)))return InteractionResult.FAIL;
            c.getItemInHand().consume(1,user);
            server.playSound(null,p,DiveAudio.ENGAGE.get(),SoundSource.BLOCKS,.7f,.86f);
            user.displayClientMessage(Component.translatable("bellwake.band.fitted"),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    static boolean absorb(ServerLevel level,BlockPos p,BlockState s){
        if(!s.getValue(BRACED))return false;
        level.setBlockAndUpdate(p,s.setValue(BRACED,false));
        level.playSound(null,p,DiveAudio.STEEL_STRAIN.get(),SoundSource.BLOCKS,.9f,1.18f);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
            p.getX()+.5,p.getY()+.5,p.getZ()+.5,8,.41,.41,.41,.05);
        return true;
    }
    static boolean destructive(Explosion e){
        return e.getBlockInteraction()==Explosion.BlockInteraction.DESTROY ||
            e.getBlockInteraction()==Explosion.BlockInteraction.DESTROY_WITH_DECAY;
    }

    /** No automatic hull decay. Only an actual destructive blast can spend a plate's band. */
    static final class Plating extends Block {
        Plating(){
            super(Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f,6f));
            registerDefaultState(defaultBlockState().setValue(BRACED,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BRACED);}
        @Override public float getExplosionResistance(BlockState s,BlockGetter l,BlockPos p,Explosion e){
            return s.getValue(BRACED)?18f:super.getExplosionResistance(s,l,p,e);
        }
        @Override protected void onExplosionHit(BlockState s,Level l,BlockPos p,Explosion e,BiConsumer<ItemStack,BlockPos> drops){
            if(!destructive(e))return;
            if(l instanceof ServerLevel server && absorb(server,p,s))return;
            super.onExplosionHit(s,l,p,e,drops);
        }
    }
}
