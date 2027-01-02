package bellwake;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.*;
import com.simibubi.create.foundation.block.IBE;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
import static bellwake.AcousticSurvey.*;

/** Use the dial for one bounded sweep, or an optional rear drive for continuous tracking. */
public final class Hydrophone extends HorizontalKineticBlock implements IBE<Hydrophone.Listener> {
    private static final VoxelShape SHAPE=Shapes.or(box(0,0,0,16,10,16),
        box(5,10,5,11,12,11),box(2,12,2,14,16,14));
    Hydrophone(){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().lightLevel(s->s.getValue(LIT)?6:0));
        registerDefaultState(defaultBlockState().setValue(LIT,false));
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos pos,CollisionContext ctx){return SHAPE;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        super.createBlockStateDefinition(b);b.add(LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override public Direction.Axis getRotationAxis(BlockState s){return s.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader l,BlockPos p,BlockState s,Direction d){
        return d==s.getValue(HORIZONTAL_FACING).getOpposite();
    }
    @Override public Class<Listener> getBlockEntityClass(){return Listener.class;}
    @Override public BlockEntityType<Listener> getBlockEntityType(){return BellWinch.LISTENER.get();}
    @Override protected boolean hasAnalogOutputSignal(BlockState s){return true;}
    @Override protected int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){
        return l.getBlockEntity(p) instanceof Listener r && r.active()?r.strength:0;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext c,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.listen.tip"));
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        if(!stack.is(AllBlocks.HAND_CRANK.asItem()) || hit.getDirection()!=s.getValue(HORIZONTAL_FACING))
            return super.useItemOn(stack,s,l,pos,p,hand,hit);
        if(l instanceof ServerLevel sl && sl.getBlockEntity(pos) instanceof Listener r && !p.isSpectator() && p.mayBuild() && l.mayInteract(p,pos)){
            r.tune(sl,p.isShiftKeyDown()?-1:1);r.use(sl,p);
        }
        return ItemInteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player p,BlockHitResult hit){
        if(l instanceof ServerLevel sl && l.getBlockEntity(pos) instanceof Listener r && !p.isSpectator()){
            if(p.isShiftKeyDown() && p.mayBuild() && l.mayInteract(p,pos))r.tune(sl,1);
            r.use(sl,p);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    public static final class Listener extends KineticBlockEntity {
        Band band=Band.STATIONS;
        int strength;
        float bearing,heading,lastHeading;
        Contact target;
        private static final int READING_TICKS=160, MAX_SWEEP_TICKS=2400;
        private boolean searching,powered,manual;
        private int cooldown,delay,hold,local;
        private UUID awaiting;
        boolean active(){return getSpeed()!=0 || local>0;}
        // A first click starts a sweep. Further clicks read it without restarting
        // the terrain job. Only the nearby operator gets the delayed result.
        void use(ServerLevel l,Player user){
            if(!active() && hold==0 && l.mayInteract(user,worldPosition)){
                local=MAX_SWEEP_TICKS;
                delay=0;manual=false;searching=true;
                awaiting=user.getUUID();
            }
            report(user);
        }
        Listener(BlockPos p,BlockState s){super(BellWinch.LISTENER.get(),p,s);}
        @Override protected void write(CompoundTag t,HolderLookup.Provider lookup,boolean packet){
            super.write(t,lookup,packet);
            t.putString("Band",band.name());
            if(packet){t.putFloat("Bearing",bearing);t.putInt("Contact",strength);}
        }
        @Override protected void read(CompoundTag t,HolderLookup.Provider lookup,boolean packet){
            super.read(t,lookup,packet);
            try{band=Band.valueOf(t.getString("Band"));}catch(IllegalArgumentException ex){band=Band.STATIONS;}
            if(packet){bearing=t.getFloat("Bearing");strength=t.getInt("Contact");}
            else{strength=delay=hold=local=0;target=null;awaiting=null;powered=manual=searching=false;}
        }
        void tune(ServerLevel l,int step){
            band=Band.at(band.ordinal()+step);
            // An explicit selection replaces the crank's pending index.
            target=null;awaiting=null;searching=true;manual=false;local=hold=delay=cooldown=0;
            signal(l,0,0);
            notifyUpdate();
            l.playSound(null,worldPosition,DiveAudio.SWITCH.get(),SoundSource.BLOCKS,.56f,.75f+.13f*band.ordinal());
        }
        private void signal(ServerLevel l,int value,float direction){
            boolean changed=strength!=value;
            if(!changed && Math.abs(Mth.wrapDegrees(direction-bearing))<.3)return;
            strength=value;bearing=direction;
            if(changed)l.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
            sendData();
        }
        static float angle(BlockPos pos,BlockPos to){
            return (float)((Math.toDegrees(Math.atan2(to.getX()-pos.getX(),pos.getZ()-to.getZ()))+360)%360);
        }
        void report(Player p){
            var bandName=Component.translatable("bellwake.listen."+band.key());
            if(band==Band.DISTRESS && target!=null && level instanceof ServerLevel l &&
                StationRegister.get(l).restored(target.pos())){
                target=null;delay=0;searching=true;signal(l,0,0);
            }
            if(!active() && hold==0 || target==null){
                String message=!active() && hold==0?"off":searching?"scanning":"clear";
                p.displayClientMessage(Component.translatable("bellwake.listen."+message,bandName),true);
                return;
            }
            var pos=target.pos();
            var kind=Component.translatable("bellwake.echo."+target.kind());
            boolean exact=p.getOffhandItem().is(Bellwake.LENS.get());
            float dir=angle(worldPosition,pos);
            int distance=(int)Math.round(Math.hypot(pos.getX()-worldPosition.getX(),pos.getZ()-worldPosition.getZ()));
            var card=Component.translatable("bellwake.bearing."+Math.round(dir/45)%8);
            var range=Component.translatable("bellwake.listen.contact",bandName,kind,card,Math.round(dir)%360,distance,
                Math.max(0,level.getSeaLevel()-pos.getY()));
            if(exact || distance<=24)range.append(Component.translatable("bellwake.listen.coords",pos.getX(),pos.getY(),pos.getZ()));
            p.displayClientMessage(range,false);
        }
        private Contact live(ServerLevel l){
            var origin=worldPosition.getCenter();
            var list=l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new AABB(worldPosition).inflate(band.radius),
                e->e.isAlive() && (e instanceof Hollowray || e instanceof Dredgeback) && e.distanceToSqr(origin)<=band.radius*band.radius);
            var creature=list.stream().min(Comparator.comparingDouble(e->e.distanceToSqr(origin))).orElse(null);
            return creature==null?null:new Contact(creature.blockPosition(),creature instanceof Hollowray?"unknown":"diver");
        }
        private void listen(ServerLevel l){
            if(band==Band.LIFE){
                target=live(l);searching=false;
            }else{
                Survey job=AcousticSurvey.listen(l,worldPosition,band);
                // The first candidate is not necessarily the closest. Don't
                // pulse the comparator or announce a provisional bearing.
                searching=!job.done;target=searching?null:job.match;
            }
            if(target==null){signal(l,0,0);return;}
            var at=target.pos();
            double distance=band==Band.LIFE?Math.sqrt(at.distSqr(worldPosition)):
                    Math.hypot(at.getX()-worldPosition.getX(),at.getZ()-worldPosition.getZ());
            int value=Math.clamp(15-(int)(15*distance/band.radius),1,15);
            if(strength==0 && cooldown<=0){
                cooldown=120;
                l.playSound(null,worldPosition,DiveAudio.RETURN.get(),SoundSource.BLOCKS,.48f,.68f+.05f*value);
            }
            signal(l,value,angle(worldPosition,at));
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel l)){
                lastHeading=heading;
                if(getBlockState().getValue(LIT)){
                    float speed=getSpeed()!=0?getSpeed():16f;
                    float rate=Math.clamp(Math.abs(speed)*.22f,1.2f,15f);
                    heading+=strength>0?Mth.clamp(Mth.wrapDegrees(bearing-heading),-rate,rate):Math.signum(speed)*rate;
                    if(Math.abs(heading)>720){float trim=Math.copySign(720,heading);heading-=trim;lastHeading-=trim;}
                }
                return;
            }
            if(cooldown>0)cooldown--;
            if(hold>0 && --hold==0){manual=false;target=null;searching=false;}
            if(local>0 && --local==0){target=null;searching=false;awaiting=null;}
            boolean on=active();
            if(on!=powered || on!=getBlockState().getValue(LIT)){
                powered=on;delay=0;
                var back=worldPosition.relative(getBlockState().getValue(HORIZONTAL_FACING).getOpposite());
                // The mounted crank is still there when its shaft reaches zero. Keep the
                // last hand sweep readable and index it on the next powered stroke.
                boolean hand=l.hasChunkAt(back) && AllBlocks.HAND_CRANK.has(l.getBlockState(back));
                if(on && hand && getSpeed()!=0){
                    if(manual)tune(l,getSpeed()>0?1:-1);
                    manual=true;
                }else if(!hand)manual=false;
                if(on)DeepSounds.ping(l,worldPosition);
                else{
                    signal(l,0,bearing);
                    // A hand crank coasts to a stop long before a deep terrain
                    // survey finishes. Let that one bounded sweep complete, then
                    // give the player eight seconds to read it. No residual SU
                    // or redstone output once the shaft stops.
                    hold=!manual?0:searching?MAX_SWEEP_TICKS:READING_TICKS;
                }
                l.setBlockAndUpdate(worldPosition,getBlockState().setValue(LIT,on));
            }
            if((on || hold>0) && --delay<=0){
                delay=on && band==Band.LIFE?8:16;
                if(on){
                    listen(l);
                    if(local>0 && !searching){
                        local=Math.min(local,READING_TICKS);
                        if(awaiting!=null){
                            var user=l.getPlayerByUUID(awaiting);
                            awaiting=null;
                            if(user!=null && worldPosition.closerToCenterThan(user.position(),8))report(user);
                        }
                    }
                }else if(band!=Band.LIFE){
                    var survey=AcousticSurvey.listen(l,worldPosition,band);
                    searching=!survey.done;target=searching?null:survey.match;
                    if(!searching && hold>READING_TICKS){
                        hold=READING_TICKS;
                        if(target!=null)l.playSound(null,worldPosition,DiveAudio.RETURN.get(),SoundSource.BLOCKS,.46f,.95f);
                    }
                }
            }
        }
    }
}
