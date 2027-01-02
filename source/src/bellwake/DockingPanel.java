package bellwake;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Resolve the nearest roof lock and its actual drop column on the server.
 * Only the panel position and an action come from the operator. */
public final class DockingPanel extends Block implements IWrenchable {
    enum Action { READ, CALL, STOP, RETURN }
    static final int NO_LOCK=-1, NO_LINE=-2, PARKED=-3, HELD=-4, BUSY=-5, LOW=-6;
    static final int CALL=1, STOP=2, RETURN=4;
    private static final int RANGE=8;
    DockingPanel(){super(Properties.ofFullCopy(Blocks.COPPER_BLOCK));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){
        return s.setValue(BlockStateProperties.HORIZONTAL_FACING,r.rotate(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override protected BlockState mirror(BlockState s,Mirror m){
        return rotate(s,m.getRotation(s.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.panel.tip"));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player p,BlockHitResult hit){
        if(level.isClientSide && !p.isSpectator())DockingScreen.open(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static BlockPos nearest(ServerLevel l,BlockPos pos){
        BlockPos result=null;
        double best=RANGE*RANGE;
        for(int x=(pos.getX()-RANGE)>>4;x<=(pos.getX()+RANGE)>>4;x++)
            for(int z=(pos.getZ()-RANGE)>>4;z<=(pos.getZ()+RANGE)>>4;z++){
                var chunk=l.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var tile:chunk.getBlockEntities().values()){
                    if(!(tile instanceof DockingCollar.Port) || tile.isRemoved())continue;
                    var candidate=tile.getBlockPos();
                    double d=pos.distSqr(candidate);
                    if(d<best || d==best && (result==null || candidate.compareTo(result)<0)){
                        best=d;
                        result=candidate;
                    }
                }
            }
        return result;
    }
    static BellWinch.Drive line(ServerLevel l,BlockPos pad){
        BellWinch.Drive found=null;
        for(int x=(pad.getX()-BellWinch.Drive.MAX_REACH)>>4;x<=(pad.getX()+BellWinch.Drive.MAX_REACH)>>4;x++)
            for(int z=(pad.getZ()-BellWinch.Drive.MAX_REACH)>>4;z<=(pad.getZ()+BellWinch.Drive.MAX_REACH)>>4;z++){
                var chunk=l.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var tile:chunk.getBlockEntities().values()){
                    if(!(tile instanceof BellWinch.Drive drive) || drive.isRemoved())continue;
                    var base=drive.getBlockPos();
                    var tip=drive.dropColumn();
                    if(!tip.atY(pad.getY()).equals(pad) || base.getY()<=pad.getY()+4)continue;
                    if(found==null || base.getY()<found.getBlockPos().getY())found=drive;
                }
            }
        return found;
    }
    static Signals.Station operate(Player p,BlockPos pos,Action action){
        if(!(p.level() instanceof ServerLevel level) || !p.isAlive() || p.isSpectator() || p.isPassenger()
            || !level.hasChunkAt(pos) || !p.canInteractWithBlock(pos,0) || !level.mayInteract(p,pos)
            || !level.getBlockState(pos).is(Bellwake.PANEL.get()))return null;
        var pad=nearest(level,pos);
        var drive=pad==null?null:line(level,pad);
        var bell=drive==null?null:drive.cabin(level);
        if(bell==null)return new Signals.Station(pos,pad==null?NO_LOCK:NO_LINE,0,0,0,0,0,0,-1,-1,-1);
        int rpm=Math.round(Math.abs(drive.getSpeed()));
        int flags=0;
        boolean allowed=p.mayBuild() && level.mayInteract(p,pad) && level.mayInteract(p,drive.getBlockPos());
        int length=drive.getBlockPos().getY()-pad.getY()-4;
        boolean deep=length>Pressure.limit(Diving.Suit.BREAKER,level.getMinBuildHeight());
        if(allowed && !bell.isVehicle() && !bell.released() && bell.rig.stroke()==0 && bell.state()!=DivingBell.EMERGENCY){
            if(!bell.stationary())flags=STOP;
            else if(drive.getSpeed()!=0){
                if(!deep && bell.getY()>pad.getY()+1)flags|=CALL;
                if(!bell.docked())flags|=RETURN;
            }
        }
        if(action!=Action.READ && (flags & (1<<(action.ordinal()-1)))!=0){
            bell.dispatch(drive,pad,action);
            flags=0;
        }
        int state=bell.state();
        if(bell.released())rpm=0;
        else if(bell.isVehicle())state=BUSY;
        else if(state!=DivingBell.BLOCKED && state!=DivingBell.EMERGENCY){
            if(rpm==0 && state<DockingCollar.CYCLING)state=DivingBell.NO_POWER;
            else if(deep)state=LOW;
            else if(bell.stationary() && state<DockingCollar.CYCLING)state=bell.docked()?PARKED:HELD;
        }
        var lock=level.getBlockEntity(pad) instanceof DockingCollar.Port port && port.lock.installed?port.lock:null;
        return new Signals.Station(pos,state,flags,Math.max(0,level.getSeaLevel()-bell.getBlockY()),
            (int)Math.round(bell.cable()),length,rpm,bell.air(),bell.cabinAtm(),
            lock==null?-1:lock.chamber<0?lock.sea(level):lock.chamber,lock==null?-1:lock.station);
    }
}
