package bellwake;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Server-authoritative instrument. Reads never generate chunks or resurvey a room. */
public final class PressureConsole extends Block implements IWrenchable {
    static final int RANGE=24,LIMIT=8;
    static final int READY=1,HOLD=2,DRILL=4,TEST=8,CONTROL=16,SURVEYED=32;
    static final int BACKUP=64,BRAKED=128;
    enum Action {READ,HOLD,AUTO,DRILL}
    enum Fault {
        SOUND(100), HELD(70), HELD_LEAK(30), PATCH(50), CRACK(70), LEAK(30), OPEN(0);
        final int integrity;
        Fault(int integrity){this.integrity=integrity;}
    }
    PressureConsole(){super(Properties.ofFullCopy(Blocks.COPPER_BLOCK));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(HORIZONTAL_FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s,Rotation r){return s.setValue(HORIZONTAL_FACING,r.rotate(s.getValue(HORIZONTAL_FACING)));}
    @Override protected BlockState mirror(BlockState s,Mirror m){return s.setValue(HORIZONTAL_FACING,m.mirror(s.getValue(HORIZONTAL_FACING)));}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level l,BlockPos pos,Player p,BlockHitResult hit){
        if(l.isClientSide && !p.isSpectator())PressureScreen.open(pos);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("bellwake.control.tip",RANGE));
    }

    record Request(BlockPos pos,BlockPos pump,Action action) implements CustomPacketPayload {
        static final Type<Request> ID=new Type<>(Bellwake.id("pressure_command"));
        static final StreamCodec<FriendlyByteBuf,Request> CODEC=StreamCodec.of((b,v)->{
            b.writeBlockPos(v.pos);b.writeBlockPos(v.pump);b.writeEnum(v.action);
        },b->new Request(b.readBlockPos(),b.readBlockPos(),b.readEnum(Action.class)));
        public Type<Request> type(){return ID;}
    }
    record Room(BlockPos pump,int name,int pressure,int wet,int capacity,int rpm,int flags,Fault fault,
                BlockPos locus,int seconds,int integrity,int shutters,int shut,int moving,int reserve){
        boolean has(int mask){return (flags&mask)==mask;}
        boolean alarm(){return wet>0 || fault.ordinal()>=Fault.CRACK.ordinal();}
        int priority(){return !has(READY)?0:alarm()?10+fault.ordinal():fault.ordinal()+1;}
        void write(FriendlyByteBuf b){
            b.writeBlockPos(pump);b.writeByte(name);
            b.writeVarInt(pressure);b.writeVarInt(wet);b.writeVarInt(capacity);b.writeVarInt(rpm);
            b.writeByte(flags);b.writeEnum(fault);b.writeBlockPos(locus);b.writeByte(seconds);b.writeByte(integrity);
            b.writeVarInt(shutters);b.writeVarInt(shut);b.writeVarInt(moving);b.writeByte(reserve);
        }
        static Room read(FriendlyByteBuf b){
            return new Room(b.readBlockPos(),b.readUnsignedByte(),b.readVarInt(),b.readVarInt(),b.readVarInt(),
                b.readVarInt(),b.readUnsignedByte(),b.readEnum(Fault.class),b.readBlockPos(),b.readUnsignedByte(),
                b.readUnsignedByte(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readByte());
        }
    }
    record Snapshot(BlockPos pos,List<Room> rooms) implements CustomPacketPayload {
        static final Type<Snapshot> ID=new Type<>(Bellwake.id("pressure_readout"));
        static final StreamCodec<FriendlyByteBuf,Snapshot> CODEC=StreamCodec.of((b,v)->{
            b.writeBlockPos(v.pos);b.writeByte(v.rooms.size());
            for(var room:v.rooms)room.write(b);
        },b->{
            var p=b.readBlockPos();
            int n=b.readUnsignedByte();
            if(n>LIMIT)throw new IllegalArgumentException("Too many compartments");
            var rooms=new ArrayList<Room>(n);
            for(int i=0;i<n;i++)rooms.add(Room.read(b));
            return new Snapshot(p,List.copyOf(rooms));
        });
        public Type<Snapshot> type(){return ID;}
    }
    static List<BilgePump.Drive> nearby(ServerLevel l,BlockPos pos,int range){
        var pumps=new ArrayList<BilgePump.Drive>();
        for(int x=(pos.getX()-range)>>4;x<=(pos.getX()+range)>>4;x++)
            for(int z=(pos.getZ()-range)>>4;z<=(pos.getZ()+range)>>4;z++){
                var chunk=l.getChunkSource().getChunkNow(x,z);
                if(chunk==null)continue;
                for(var tile:chunk.getBlockEntities().values())
                    if(tile instanceof BilgePump.Drive d && !d.isRemoved() && pos.distSqr(d.getBlockPos())<=range*range)
                        pumps.add(d);
            }
        pumps.sort(Comparator.<BilgePump.Drive>comparingDouble(d->pos.distSqr(d.getBlockPos())).thenComparing(d->d.getBlockPos()));
        return pumps;
    }
    private static final Map<Player,Long> lastRead=new WeakHashMap<>(),lastAction=new WeakHashMap<>();
    static Snapshot operate(Player p,Request input){
        var pos=input.pos;
        if(!(p.level() instanceof ServerLevel l) || !p.isAlive() || p.isSpectator() || p.isPassenger()
            || !l.hasChunkAt(pos) || !p.canInteractWithBlock(pos,0) || !l.mayInteract(p,pos)
            || !l.getBlockState(pos).is(Bellwake.CONSOLE.get()))return null;
        var last=input.action==Action.READ?lastRead:lastAction;
        long now=l.getGameTime();
        if(now<last.getOrDefault(p,-2L)+2)return null;
        last.put(p,now);
        var result=new ArrayList<Room>();
        for(var drive:nearby(l,pos,RANGE)){
            var at=drive.getBlockPos();
            boolean allowed=p.mayBuild() && l.mayInteract(p,at);
            if(allowed && input.action!=Action.READ && at.equals(input.pump))drive.control(input.action);
            result.add(drive.snapshot(allowed));
            if(result.size()==LIMIT)break;
        }
        return new Snapshot(pos,List.copyOf(result));
    }
}
