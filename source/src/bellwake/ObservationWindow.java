package bellwake;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** A solid pressure seal. Frame edges are local to the wall, even after structure rotation. */
public final class ObservationWindow extends TransparentBlock implements IWrenchable {
    static final BooleanProperty LEFT=BooleanProperty.create("left"),RIGHT=BooleanProperty.create("right"),
        TOP=BooleanProperty.create("top"),BOTTOM=BooleanProperty.create("bottom");
    public static final IntegerProperty DAMAGE=IntegerProperty.create("damage",0,2);
    ObservationWindow(){
        super(Properties.ofFullCopy(Blocks.GLASS).strength(4,12).requiresCorrectToolForDrops().noOcclusion());
        registerDefaultState(defaultBlockState().setValue(LEFT,false).setValue(RIGHT,false).setValue(TOP,false)
            .setValue(BOTTOM,false).setValue(DAMAGE,0).setValue(HullBand.BRACED,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(HORIZONTAL_FACING,LEFT,RIGHT,TOP,BOTTOM,DAMAGE,HullBand.BRACED);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var old=c.getLevel().getBlockState(c.getClickedPos());
        var face=old.is(Bellwake.PATCH.get())?old.getValue(HORIZONTAL_FACING):c.getHorizontalDirection().getOpposite();
        return Block.updateFromNeighbourShapes(defaultBlockState().setValue(HORIZONTAL_FACING,face),c.getLevel(),c.getClickedPos());
    }
    @Override protected BlockState updateShape(BlockState state,Direction d,BlockState other,LevelAccessor level,BlockPos pos,BlockPos neighbor){
        var face=state.getValue(HORIZONTAL_FACING);
        if(d.getAxis()==face.getAxis())return state;
        var edge=d==Direction.UP?TOP:d==Direction.DOWN?BOTTOM:d==face.getClockWise()?LEFT:RIGHT;
        return state.setValue(edge,other.is(this) && other.getValue(HORIZONTAL_FACING).getAxis()==face.getAxis());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){
        return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState s,Mirror m){
        if(m==Mirror.NONE)return s;
        return s.setValue(HORIZONTAL_FACING,m.mirror(s.getValue(HORIZONTAL_FACING)))
            .setValue(LEFT,s.getValue(RIGHT)).setValue(RIGHT,s.getValue(LEFT));
    }
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){
        return s.getValue(DAMAGE)>0?s:rotate(s,Rotation.CLOCKWISE_90);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.pane.tip"));
    }
    // Damage only starts with an impact. Merely loading a deep base never breaks a window.
    static Direction waterFace(Level l,BlockPos p,BlockState s){
        var d=s.getValue(HORIZONTAL_FACING);
        if(l.hasChunkAt(p.relative(d)) && l.getFluidState(p.relative(d)).is(FluidTags.WATER))return d;
        return l.hasChunkAt(p.relative(d.getOpposite())) && l.getFluidState(p.relative(d.getOpposite())).is(FluidTags.WATER)?d.getOpposite():null;
    }
    private static int interval(Level l,BlockPos p){
        return 20*Math.clamp(30-(l.getSeaLevel()-p.getY())/100,12,30);
    }
    // Vanilla de-duplicates ticks by block and position. A second hit after a
    // repair must not inherit the old pane's (possibly imminent) deadline.
    static void restart(ServerLevel l,BlockPos p,Block block,int ticks){
        if(l.getBlockTicks().hasScheduledTick(p,block) &&
                l.getChunkAt(p).getBlockTicks() instanceof net.minecraft.world.ticks.LevelChunkTicks<Block> pending)
            pending.removeIf(t->t.type()==block && t.pos().equals(p));
        l.scheduleTick(p,block,ticks);
    }
    private static void advance(ServerLevel l,BlockPos p,BlockState s){
        if(HullBand.absorb(l,p,s))return;
        int damage=s.getValue(DAMAGE);
        if(damage==2){
            l.setBlockAndUpdate(p,Blocks.WATER.defaultBlockState());
            l.playSound(null,p,DiveAudio.PRESSURE_POP.get(),SoundSource.BLOCKS,1.15f,.88f);
            l.sendParticles(ParticleTypes.BUBBLE,p.getX()+.5,p.getY()+.5,p.getZ()+.5,15,.32,.36,.32,.08);
        }else{
            l.setBlockAndUpdate(p,s.setValue(DAMAGE,damage+1));
            l.playSound(null,p,DiveAudio.PANES.get(),SoundSource.BLOCKS,.85f,damage==0?1f:.76f);
            restart(l,p,s.getBlock(),interval(l,p));
        }
    }
    private static void impact(ServerLevel l,BlockPos p,BlockState s){
        if(s.getValue(DAMAGE)==0 && waterFace(l,p,s)!=null && !EmergencyShutter.guards(l,p,s))
            advance(l,p,s);
    }
    @Override protected void onProjectileHit(Level l,BlockState s,BlockHitResult hit,Projectile shot){
        var p=hit.getBlockPos();
        if(l instanceof ServerLevel server && shot instanceof AbstractArrow && shot.getDeltaMovement().lengthSqr()>=1
                && shot.mayInteract(l,p) && (!(shot.getOwner() instanceof Player user)
                    || user.mayBuild() && !user.isSpectator() && l.mayInteract(user,p)))
            impact(server,p,s);
    }
    @Override protected void onExplosionHit(BlockState s,Level l,BlockPos p,Explosion boom,BiConsumer<ItemStack,BlockPos> drops){
        if(!HullBand.destructive(boom))return;
        if(l instanceof ServerLevel server){
            if(waterFace(l,p,s)!=null){
                if(!EmergencyShutter.guards(l,p,s))advance(server,p,s);
                return;
            }
            if(HullBand.absorb(server,p,s))return;
        }
        super.onExplosionHit(s,l,p,boom,drops);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
        if(s.getValue(DAMAGE)==0)return;
        if(waterFace(l,p,s)==null || EmergencyShutter.guards(l,p,s)){
            l.scheduleTick(p,this,interval(l,p));
            return;
        }
        advance(l,p,s);
    }
    @Override public void animateTick(BlockState s,Level l,BlockPos p,RandomSource random){
        if(s.getValue(DAMAGE)!=2)return;
        var wet=waterFace(l,p,s);
        if(wet==null || EmergencyShutter.guards(l,p,s))return;
        var dry=p.relative(wet.getOpposite());
        if(!l.hasChunkAt(dry) || !l.getBlockState(dry).isAir())return;
        // A single jet on the dry face marks the failed pane even in a joined bay.
        var outlet=p.getCenter().relative(wet.getOpposite(),.515);
        l.addParticle(ParticleTypes.SPLASH,outlet.x,outlet.y,outlet.z,
            -wet.getStepX()*.12,.015,-wet.getStepZ()*.12);
    }
    @Override protected boolean canBeReplaced(BlockState s,BlockPlaceContext c){
        return s.getValue(DAMAGE)>0 && c.getItemInHand().is(Bellwake.KIT.get());
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack item,BlockState s,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(s.getValue(DAMAGE)>0 && item.is(Bellwake.KIT.get()))return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if(s.getValue(DAMAGE)==0 || !item.is(Bellwake.GLASS.get()))return super.useItemOn(item,s,level,pos,player,hand,hit);
        if(!player.mayBuild() || player.isSpectator() || !level.mayInteract(player,pos))return ItemInteractionResult.FAIL;
        if(level instanceof ServerLevel server && server.setBlockAndUpdate(pos,s.setValue(DAMAGE,0))){
            item.consume(1,player);
            server.playSound(null,pos,DiveAudio.ENGAGE.get(),SoundSource.BLOCKS,.65f,1.2f);
            player.displayClientMessage(Component.translatable("bellwake.pane.repaired"),true);
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(s.getValue(DAMAGE)==0)return InteractionResult.PASS;
        if(!l.isClientSide)player.displayClientMessage(Component.translatable("bellwake.pane."+
            (EmergencyShutter.guards(l,p,s)?"held":s.getValue(DAMAGE)==1?"crack":"leak")),true);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
