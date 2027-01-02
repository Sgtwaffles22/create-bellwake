package bellwake;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;

final class Signals {
    record Replay(BlockPos pos,int track) implements CustomPacketPayload {
        static final Type<Replay> ID=new Type<>(Bellwake.id("replay"));
        static final StreamCodec<FriendlyByteBuf,Replay> CODEC=StreamCodec.of((b,v)->{
            b.writeBlockPos(v.pos);b.writeByte(v.track);
        },b->new Replay(b.readBlockPos(),b.readByte()));
        public Type<Replay> type(){return ID;}
    }
    record Equipment(BlockPos pos,BellEquipment.Action action,int slot) implements CustomPacketPayload {
        static final Type<Equipment> ID=new Type<>(Bellwake.id("bell_equipment"));
        static final StreamCodec<FriendlyByteBuf,Equipment> CODEC=StreamCodec.of((buf,v)->{
            buf.writeBlockPos(v.pos);buf.writeEnum(v.action);buf.writeByte(v.slot);
        },buf->new Equipment(buf.readBlockPos(),buf.readEnum(BellEquipment.Action.class),buf.readUnsignedByte()));
        public Type<Equipment> type(){return ID;}
    }
    record Panel(BlockPos pos,DockingPanel.Action action) implements CustomPacketPayload {
        static final Type<Panel> ID=new Type<>(Bellwake.id("panel"));
        static final StreamCodec<FriendlyByteBuf,Panel> CODEC=StreamCodec.of((b,v)->{
            b.writeBlockPos(v.pos);b.writeEnum(v.action);
        },b->new Panel(b.readBlockPos(),b.readEnum(DockingPanel.Action.class)));
        public Type<Panel> type(){return ID;}
    }
    record Station(BlockPos pos,int state,int flags,int depth,int line,int total,int rpm,int air,int cabin,int chamber,int room) implements CustomPacketPayload {
        static final Type<Station> ID=new Type<>(Bellwake.id("station"));
        static final StreamCodec<FriendlyByteBuf,Station> CODEC=StreamCodec.of((b,v)->{
            b.writeBlockPos(v.pos);b.writeByte(v.state);b.writeByte(v.flags);b.writeVarInt(v.depth);
            b.writeVarInt(v.line);b.writeVarInt(v.total);b.writeVarInt(v.rpm);b.writeVarInt(v.air);
            b.writeVarInt(v.cabin);b.writeVarInt(v.chamber);b.writeVarInt(v.room);
        },b->new Station(b.readBlockPos(),b.readByte(),b.readByte(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()));
        public Type<Station> type(){return ID;}
    }
    record Winch(BlockPos pos,int choice) implements CustomPacketPayload {
        static final int CONTROL=-1;
        static final Type<Winch> ID=new Type<>(Bellwake.id("winch"));
        static final StreamCodec<FriendlyByteBuf,Winch> CODEC=StreamCodec.of((buf,v)->{
            buf.writeBlockPos(v.pos);buf.writeByte(v.choice);
        },buf->new Winch(buf.readBlockPos(),buf.readByte()));
        public Type<Winch> type(){return ID;}
    }
    record RadarMode(int mask) implements CustomPacketPayload {
        static final Type<RadarMode> ID=new Type<>(Bellwake.id("radar_mode"));
        static final StreamCodec<FriendlyByteBuf,RadarMode> CODEC=StreamCodec.of(
            (buf,v)->buf.writeByte(v.mask),buf->new RadarMode(buf.readUnsignedByte()));
        public Type<RadarMode> type(){return ID;}
    }
    record Rescue() implements CustomPacketPayload {
        static final Type<Rescue> ID=new Type<>(Bellwake.id("rescue"));
        static final Rescue PRESS=new Rescue();
        public Type<Rescue> type(){return ID;}
    }
    record Lift(int wearer,boolean active) implements CustomPacketPayload {
        static final Type<Lift> ID=new Type<>(Bellwake.id("lift"));
        static final StreamCodec<FriendlyByteBuf,Lift> CODEC=StreamCodec.of((buf,v)->{
            buf.writeVarInt(v.wearer);buf.writeBoolean(v.active);
        },buf->new Lift(buf.readVarInt(),buf.readBoolean()));
        public Type<Lift> type(){return ID;}
    }
    static final Map<Player,Integer> LIFTS=new WeakHashMap<>();
    static boolean lifting(Player p){
        Integer until=LIFTS.get(p);
        return until!=null && p.isAlive() && until>=p.tickCount;
    }
    record SwitchLamp() implements CustomPacketPayload {
        static final Type<SwitchLamp> ID=new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bellwake","lamp"));
        static final SwitchLamp PRESS=new SwitchLamp();
        public Type<SwitchLamp> type(){return ID;}
    }
    record Activate() implements CustomPacketPayload {
        static final Type<Activate> ID=new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bellwake","activate"));
        static final Activate PRESS=new Activate();
        public Type<Activate> type(){return ID;}
    }
    record Stroke(int wearer, Diving.Suit suit, InteractionHand hand) implements CustomPacketPayload {
        static final Type<Stroke> ID=new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bellwake","stroke"));
        static final StreamCodec<FriendlyByteBuf,Stroke> CODEC=StreamCodec.of((buf,stroke)->{
            buf.writeVarInt(stroke.wearer);buf.writeEnum(stroke.suit);buf.writeEnum(stroke.hand);
        },buf->new Stroke(buf.readVarInt(),buf.readEnum(Diving.Suit.class),buf.readEnum(InteractionHand.class)));
        public Type<Stroke> type(){return ID;}
    }
    record Vent(int wearer,Diving.Suit suit,boolean begin) implements CustomPacketPayload {
        static final Type<Vent> ID=new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bellwake","vent"));
        static final StreamCodec<FriendlyByteBuf,Vent> CODEC=StreamCodec.of((buf,v)->{
            buf.writeVarInt(v.wearer);buf.writeEnum(v.suit);buf.writeBoolean(v.begin);
        },buf->new Vent(buf.readVarInt(),buf.readEnum(Diving.Suit.class),buf.readBoolean()));
        public Type<Vent> type(){return ID;}
    }
    static final Map<Player,Start> VENTS=new WeakHashMap<>();
    record Start(Diving.Suit suit,int tick){}
    private static final Map<Player,EnumMap<InteractionHand,Start>> CYCLES=new WeakHashMap<>();
    static float elapsed(Player p,Diving.Suit suit,InteractionHand hand,float partial) {
        var hands=CYCLES.get(p);
        Start start=hands==null?null:hands.get(hand);
        if(start==null || start.suit!=suit)return -1;
        return p.tickCount-start.tick+partial;
    }
    record Contact(BlockPos position,boolean wreck) {}
    record Echo(List<Contact> marks) implements CustomPacketPayload {
        static final Type<Echo> ID=new Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("bellwake","echo"));
        static final StreamCodec<FriendlyByteBuf,Echo> CODEC=StreamCodec.of((buf,pulse)->{
            buf.writeByte(pulse.marks.size());
            for (var c:pulse.marks) {buf.writeBlockPos(c.position);buf.writeBoolean(c.wreck);}
        },buf->{
            int n=buf.readUnsignedByte();
            if (n>4) throw new IllegalArgumentException("Invalid echo count");
            var contacts=new ArrayList<Contact>();
            for (int j=0;j<n;j++) contacts.add(new Contact(buf.readBlockPos(),buf.readBoolean()));
            return new Echo(List.copyOf(contacts));
        });
        public Type<Echo> type(){return ID;}
    }
    // Client-only state on the local player. No renderer class is loaded by dedicated servers.
    static final Map<Player,Reading> READINGS=new WeakHashMap<>();
    record Reading(long until,Echo echo,BlockPos freight){}
    static void register(RegisterPayloadHandlersEvent event) {
        var channel=event.registrar("13").executesOn(HandlerThread.MAIN);
        channel.playToServer(Replay.ID,Replay.CODEC,(v,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)BlackBoxReader.control(p,v.pos,v.track);
        });
        channel.playToServer(PressureConsole.Request.ID,PressureConsole.Request.CODEC,(v,ctx)->{
            if(ctx.player() instanceof ServerPlayer p){
                var reading=PressureConsole.operate(p,v);
                if(reading!=null)net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,reading);
            }
        });
        channel.playToClient(PressureConsole.Snapshot.ID,PressureConsole.Snapshot.CODEC,(v,ctx)->PressureScreen.receive(v));
        channel.playToServer(Panel.ID,Panel.CODEC,(v,ctx)->{
            if(ctx.player() instanceof ServerPlayer p){
                var reading=DockingPanel.operate(p,v.pos,v.action);
                if(reading!=null)net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,reading);
            }
        });
        channel.playToClient(Station.ID,Station.CODEC,(v,ctx)->DockingScreen.receive(v));
        channel.playToServer(Equipment.ID,Equipment.CODEC,(v,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)BellEquipment.request(p,v.pos,v.action,v.slot);
        });
        channel.playToServer(Winch.ID,Winch.CODEC,(request,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)BellWinch.configure(p,request.pos,request.choice);
        });
        channel.playToServer(RadarMode.ID,RadarMode.CODEC,(request,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)RadarModule.select(p,request.mask);
        });
        channel.playToClient(OreRadar.Pulse.ID,OreRadar.Pulse.CODEC,
            (pulse,ctx)->OreRadar.receive(ctx.player(),pulse));
        channel.playToServer(Rescue.ID,StreamCodec.unit(Rescue.PRESS),(request,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)Ascent.request(p);
        });
        channel.playToClient(Lift.ID,Lift.CODEC,(v,ctx)->{
            if(ctx.player().level().getEntity(v.wearer) instanceof Player p){
                if(v.active)LIFTS.put(p,p.tickCount+25);
                else LIFTS.remove(p);
            }
        });
        channel.playToServer(SwitchLamp.ID,StreamCodec.unit(SwitchLamp.PRESS),(request,ctx)->{
            if(ctx.player() instanceof ServerPlayer p)Headlamps.toggle(p);
        });
        channel.playToServer(Activate.ID,StreamCodec.unit(Activate.PRESS),(request,ctx)->{
            if(ctx.player() instanceof ServerPlayer p){
                if(p.getVehicle() instanceof DivingBell bell)bell.shift(p);
                else Tools.activate(p);
            }
        });
        channel.playToClient(Stroke.ID,Stroke.CODEC,(stroke,ctx)->{
            if(ctx.player().level().getEntity(stroke.wearer) instanceof Player diver)
                CYCLES.computeIfAbsent(diver,k->new EnumMap<>(InteractionHand.class))
                        .put(stroke.hand,new Start(stroke.suit,diver.tickCount));
        });
        channel.playToClient(Vent.ID,Vent.CODEC,(v,ctx)->{
            if(ctx.player().level().getEntity(v.wearer) instanceof Player diver && diver!=ctx.player()){
                if(v.begin)VENTS.put(diver,new Start(v.suit,diver.tickCount));
                else VENTS.remove(diver);
            }
        });
        channel.playToClient(Echo.ID,Echo.CODEC,(echo,ctx)->{
            var p=ctx.player();
            // A bell ping puts a visible case first. Remember what it was so its echo
            // disappears on pickup instead of turning into a phantom cache.
            BlockPos freight=null;
            if(!echo.marks().isEmpty()){
                var first=echo.marks().getFirst();
                var pos=first.position();
                if(!first.wreck() && p.level().hasChunkAt(pos) && p.level().getBlockState(pos).is(Bellwake.FREIGHT.get()))freight=pos;
            }
            READINGS.put(p,new Reading(p.level().getGameTime()+180,echo,freight));
        });
    }
}
