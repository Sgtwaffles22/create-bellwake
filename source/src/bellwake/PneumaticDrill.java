package bellwake;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Use the normal break pipeline for permissions, hardness, enchantments and loot. */
final class PneumaticDrill extends PickaxeItem {
    PneumaticDrill(){
        super(Tiers.DIAMOND,new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.DIAMOND,2,-2.9f)));
    }
    static boolean submerged(Player p){return p.getEyeInFluidType()==NeoForgeMod.WATER_TYPE.value();}
    static boolean ready(Player p,BlockState state){
        return p.isCreative() || (state.is(BlockTags.MINEABLE_WITH_PICKAXE) && submerged(p)
                && Diving.suit(p)!=null && Diving.air(Diving.suppliedTanks(p))>0);
    }
    @Override public boolean canAttackBlock(BlockState state,Level level,BlockPos pos,Player p){
        return ready(p,state);
    }
    static void speed(PlayerEvent.BreakSpeed e){
        var p=e.getEntity();
        if(!(p.getMainHandItem().getItem() instanceof PneumaticDrill) || p.isCreative())return;
        if(!ready(p,e.getState())){e.setNewSpeed(0);return;}
        // Offset the vanilla airborne penalty while swimming, retaining fatigue and enchantments.
        e.setNewSpeed(e.getNewSpeed()*1.65f*(p.onGround()?1:5));
    }
    @Override public boolean mineBlock(ItemStack stack,Level level,BlockState state,BlockPos pos,LivingEntity user){
        if(level instanceof ServerLevel server && user instanceof Player p && !p.isCreative()
            && state.getDestroySpeed(level,pos)>0 && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
            && Diving.spend(p,1)){
            var center=pos.getCenter();
            server.sendParticles(ParticleTypes.BUBBLE,center.x,center.y,center.z,8,.28,.22,.28,.045);
            if(!p.isSilent())server.playSound(null,pos,
                (state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES)?DiveAudio.DRILL_ORE:DiveAudio.DRILL_CHIP).get(),
                SoundSource.PLAYERS,.6f,.94f+p.getRandom().nextFloat()*.12f);
        }
        return super.mineBlock(stack,level,state,pos,user);
    }
    @Override public void appendHoverText(ItemStack stack,TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.drill.hint").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("bellwake.drill.air").withStyle(ChatFormatting.AQUA));
    }
}
