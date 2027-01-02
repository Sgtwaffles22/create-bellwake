package bellwake;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

/** A lintel drives an armoured blind in the recess of the glazing. No moving block replaces a player's wall. */
public final class EmergencyShutter extends HorizontalKineticBlock implements IBE<EmergencyShutter.Drive> {
    static final int SIDE=2,ROWS=3;
    EmergencyShutter(){super(Properties.ofFullCopy(Blocks.IRON_BLOCK).pushReaction(PushReaction.BLOCK));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){
        return d==s.getValue(HORIZONTAL_FACING);
    }
    @Override public BlockState getRotatedBlockState(BlockState s,Direction face){return s;}
    @Override public Class<Drive> getBlockEntityClass(){return Drive.class;}
    @Override public BlockEntityType<Drive> getBlockEntityType(){return BellWinch.CURTAIN.get();}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.shutter.tip"));
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit){
        if(l instanceof ServerLevel server && player.mayBuild() && !player.isSpectator() && l.mayInteract(player,p)
                && l.getBlockEntity(p) instanceof Drive d){
            d.manual=!d.manual;
            d.rescan(server);
            d.notifyUpdate();
            player.displayClientMessage(Component.translatable("bellwake.shutter."+(d.mask==0?"missing":
                d.manual?"hold":"auto")),true);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){
        return l.getBlockEntity(p) instanceof Drive d?d.signal():0;
    }
    static int bit(int dx,int row){return 1<<((row-1)*5+dx+SIDE);}
    private static boolean pane(Level l,BlockPos p,Direction.Axis axis){
        if(!l.hasChunkAt(p))return false;
        var s=l.getBlockState(p);
        return (s.is(Bellwake.WINDOW.get()) || s.is(Bellwake.PATCH.get())) && s.getValue(HORIZONTAL_FACING).getAxis()==axis;
    }
    // Prefer the nearest aligned roll for each column, breaking ties in world coordinates.
    // A pier, corner or open hole interrupts a run. The same rule drives protection and rendering.
    private static BlockPos owner(Level l,BlockPos p,Direction.Axis axis){
        var along=axis==Direction.Axis.X?Direction.SOUTH:Direction.EAST;
        for(int row=1;row<=ROWS;row++){
            var top=p.above(row-1);
            if(!pane(l,top,axis))break;
            boolean left=true,right=true;
            for(int n=0;n<=SIDE;n++){
                for(int sign=-1;sign<=1;sign+=2){
                    if(n==0 && sign==1)continue;
                    if(sign<0?!left:!right)continue;
                    var q=top.relative(along,n*sign);
                    if(!pane(l,q,axis)){
                        if(sign<0)left=false;else right=false;
                        continue;
                    }
                    var s=l.getBlockState(q.above());
                    if(s.is(Bellwake.CURTAIN.get()) && s.getValue(HORIZONTAL_FACING).getAxis()==axis)return q.above();
                }
            }
        }
        return null;
    }
    static boolean guards(Level l,BlockPos p,BlockState window){
        var at=owner(l,p,window.getValue(HORIZONTAL_FACING).getAxis());
        return at!=null && l.getBlockEntity(at) instanceof Drive d && d.travel>=at.getY()-p.getY();
    }

    public static final class Drive extends KineticBlockEntity {
        private int delay,request;
        int mask;
        float previous,travel;
        private float incoming=Float.NaN;
        boolean manual,target;
        Drive(BlockPos p,BlockState s){super(BellWinch.CURTAIN.get(),p,s);}
        int height(){return mask==0?0:1+(31-Integer.numberOfLeadingZeros(mask))/5;}
        int signal(){return mask==0?0:Math.clamp((int)(15*travel/height()),0,15);}
        boolean moving(){return travel!=(target?height():0);}
        public boolean shut(){return mask!=0 && travel>=height();}
        public float travel(){return travel;}
        void demand(){request=12;}
        private void rescan(ServerLevel l){
            var face=getBlockState().getValue(HORIZONTAL_FACING);
            var across=face.getCounterClockWise();
            boolean warned=false;
            int found=0;
            for(int dx=-SIDE;dx<=SIDE;dx++){
                var col=worldPosition.relative(across,dx);
                if(!l.hasChunkAt(col))return;
                for(int row=1;row<=ROWS;row++){
                    var at=col.below(row);
                    if(!pane(l,at,face.getAxis()))break;
                    if(!worldPosition.equals(owner(l,at,face.getAxis())))continue;
                    found|=bit(dx,row);
                    var state=l.getBlockState(at);
                    if(state.is(Bellwake.PATCH.get()) || state.getValue(ObservationWindow.DAMAGE)>0)warned=true;
                }
            }
            boolean close=manual || warned || request>0 || l.hasNeighborSignal(worldPosition);
            if(mask!=found || close!=target){
                mask=found;
                target=close;
                notifyUpdate();
                l.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            }
        }
        @Override public void tick(){
            super.tick();
            previous=travel;
            if(!(level instanceof ServerLevel server)){
                if(!Float.isNaN(incoming)){travel=incoming;incoming=Float.NaN;}
                return;
            }
            if(--delay<=0){delay=5;rescan(server);}
            if(request>0)request--;
            float rpm=Math.abs(getSpeed());
            if(!moving())return;
            int old=signal();
            float goal=target?height():0;
            // Fail-safe spring, 32 ticks per row. The shaft assists either stroke,
            // and losing Create rotation never leaves a pane half exposed.
            float step=Math.min(.2f,1f/32+rpm/512);
            travel+=Math.clamp(goal-travel,-step,step);
            if(old!=signal())server.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            if(travel==goal && mask!=0)
                server.playSound(null,worldPosition,DiveAudio.ENGAGE.get(),SoundSource.BLOCKS,.63f,target?.75f:1.05f);
            notifyUpdate();
        }
        @Override protected void write(CompoundTag n,HolderLookup.Provider provider,boolean packet){
            super.write(n,provider,packet);
            n.putFloat("Drop",travel);
            n.putInt("Bay",mask);
            n.putBoolean("Hold",manual);
            n.putBoolean("Closing",target);
        }
        @Override protected void read(CompoundTag n,HolderLookup.Provider provider,boolean packet){
            super.read(n,provider,packet);
            mask=n.getInt("Bay")&0x7fff;
            float v=Math.clamp(n.getFloat("Drop"),0f,(float)ROWS);
            if(packet)incoming=v;
            else{previous=travel=v;incoming=Float.NaN;}
            manual=n.getBoolean("Hold");
            target=n.getBoolean("Closing");
        }
    }
}
