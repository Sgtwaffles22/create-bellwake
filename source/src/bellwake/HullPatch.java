package bellwake;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** A consumable cofferdam. The scheduled ticks save with the chunk and follow the patch, not its installer. */
public final class HullPatch extends Block {
    public static final IntegerProperty AGE=IntegerProperty.create("age",0,5);
    static final int INTERVAL=400;
    HullPatch(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).strength(1.5f,3).pushReaction(PushReaction.BLOCK).noLootTable());
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING,Direction.NORTH).setValue(AGE,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING,AGE);}
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(HORIZONTAL_FACING,m.mirror(s.getValue(HORIZONTAL_FACING)));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        var l=c.getLevel();
        var pos=c.getClickedPos();
        var s=l.getBlockState(pos);
        if(s.is(Bellwake.WINDOW.get()) && s.getValue(ObservationWindow.DAMAGE)>0)
            return defaultBlockState().setValue(HORIZONTAL_FACING,s.getValue(HORIZONTAL_FACING));
        if(!s.isAir() && !s.is(Blocks.WATER))return null;
        // Only patch a real hole on the surveyed shell. The normal placement checks still
        // handle claims, collision, item consumption and the hand used to place the patch.
        if(l instanceof ServerLevel server && PressureConsole.nearby(server,pos,BilgePump.Drive.RANGE)
                .stream().noneMatch(d->d.onShell(pos)))return null;
        var face=c.getHorizontalDirection().getOpposite();
        for(var dir:Direction.Plane.HORIZONTAL){
            var q=pos.relative(dir);
            if(!l.hasChunkAt(q))continue;
            var other=l.getBlockState(q);
            if(other.is(Bellwake.WINDOW.get()) && other.getValue(HORIZONTAL_FACING).getAxis()!=dir.getAxis()){
                face=other.getValue(HORIZONTAL_FACING);
                break;
            }
        }
        return defaultBlockState().setValue(HORIZONTAL_FACING,face);
    }
    @Override protected boolean canBeReplaced(BlockState s,BlockPlaceContext c){
        var stack=c.getItemInHand();
        return stack.is(Bellwake.WINDOW_ITEM.get()) || Bellwake.PLATING.stream().anyMatch(i->stack.is(i.get()));
    }
    @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moved){
        if(l instanceof ServerLevel server && !old.is(this))ObservationWindow.restart(server,p,this,INTERVAL);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
        int age=s.getValue(AGE);
        if(age==5){
            boolean submerged=false;
            for(var d:Direction.values())if(l.hasChunkAt(p.relative(d)) && l.getFluidState(p.relative(d)).is(FluidTags.WATER)){
                submerged=true;break;
            }
            l.setBlockAndUpdate(p,(submerged?Blocks.WATER:Blocks.AIR).defaultBlockState());
            l.playSound(null,p,DiveAudio.PRESSURE_POP.get(),SoundSource.BLOCKS,.85f,1.1f);
            return;
        }
        l.setBlockAndUpdate(p,s.setValue(AGE,age+1));
        if(age==4)l.playSound(null,p,DiveAudio.STEEL_STRAIN.get(),SoundSource.BLOCKS,.86f,1.16f);
        l.scheduleTick(p,this,INTERVAL);
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(!player.getMainHandItem().isEmpty())return InteractionResult.PASS;
        if(!l.isClientSide)player.displayClientMessage(Component.translatable("bellwake.patch.time",(6-s.getValue(AGE))*20),true);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    static final class Kit extends BlockItem {
        Kit(Block block){super(block,new Item.Properties().stacksTo(16));}
        @Override public String getDescriptionId(){return "item.bellwake.emergency_repair_kit";}
        @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
            lines.add(Component.translatable("bellwake.patch.tip"));
            lines.add(Component.translatable("bellwake.patch.finish"));
        }
        @Override public InteractionResult place(BlockPlaceContext c){
            var player=c.getPlayer();
            var level=c.getLevel();
            if(player==null || player.isSpectator() || !player.mayBuild() || !level.mayInteract(player,c.getClickedPos()))
                return InteractionResult.FAIL;
            var result=super.place(c);
            if(!level.isClientSide)player.displayClientMessage(Component.translatable(result.consumesAction()?
                "bellwake.patch.fitted":"bellwake.patch.miss"),true);
            return result;
        }
    }
}
