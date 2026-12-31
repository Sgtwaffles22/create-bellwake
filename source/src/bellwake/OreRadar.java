package bellwake;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static bellwake.RadarModule.*;

final class OreRadar {
    static final int PERIOD=40;
    record Deposit(BlockPos pos,Block block){}
    record Pulse(ResourceLocation dimension,List<Deposit> hits) implements CustomPacketPayload {
        static final Type<Pulse> ID=new Type<>(Bellwake.id("ore_pulse"));
        private static final StreamCodec<RegistryFriendlyByteBuf,Block> BLOCK=ByteBufCodecs.registry(Registries.BLOCK);
        static final StreamCodec<RegistryFriendlyByteBuf,Pulse> CODEC=StreamCodec.of((buf,pulse)->{
            buf.writeResourceLocation(pulse.dimension);
            buf.writeByte(pulse.hits.size());
            for(var hit:pulse.hits){
                buf.writeBlockPos(hit.pos);
                BLOCK.encode(buf,hit.block);
            }
        },buf->{
            var dimension=buf.readResourceLocation();
            int n=buf.readUnsignedByte();
            if(n>LIMIT)throw new IllegalArgumentException("Too many ore contacts");
            var hits=new ArrayList<Deposit>(n);
            for(int i=0;i<n;i++)hits.add(new Deposit(buf.readBlockPos(),BLOCK.decode(buf)));
            return new Pulse(dimension,List.copyOf(hits));
        });
        public Type<Pulse> type(){return ID;}
    }

    record Reading(int tick,Pulse pulse){}
    static final Map<Player,Reading> READINGS=new WeakHashMap<>();
    static void receive(Player player,Pulse pulse){
        READINGS.put(player,new Reading(player.tickCount,pulse));
    }

    // Server chooses the origin and cadence. No packet from the diver can trigger a survey.
    static void tick(PlayerTickEvent.Post event){
        if(!(event.getEntity() instanceof ServerPlayer p) || (p.tickCount+p.getId())%PERIOD!=0
            || !diving(p) || (bands(p,false)&ORE)==0)return;
        PacketDistributor.sendToPlayer(p,new Pulse(p.level().dimension().location(),
            scan(p.serverLevel(),p.blockPosition())));
    }

    static List<Deposit> scan(ServerLevel level,BlockPos center){
        var found=new ArrayList<Deposit>();
        int r=ORE_RANGE,x=center.getX(),y=center.getY(),z=center.getZ();
        int bottom=Math.max(y-r,level.getMinBuildHeight()),top=Math.min(y+r,level.getMaxBuildHeight()-1);
        for(int cx=(x-r)>>4;cx<=(x+r)>>4;cx++)for(int cz=(z-r)>>4;cz<=(z+r)>>4;cz++){
            var chunk=level.getChunkSource().getChunkNow(cx,cz);
            if(chunk==null)continue;
            for(int sy=bottom>>4;sy<=top>>4;sy++){
                var section=chunk.getSection(level.getSectionIndexFromSectionY(sy));
                if(section.hasOnlyAir() || !section.maybeHas(state->state.is(Tags.Blocks.ORES)))continue;
                for(int i=Math.max(x-r,cx*16);i<=Math.min(x+r,cx*16+15);i++)
                    for(int k=Math.max(z-r,cz*16);k<=Math.min(z+r,cz*16+15);k++){
                        int horizontal=(i-x)*(i-x)+(k-z)*(k-z);
                        if(horizontal>r*r)continue;
                        for(int j=Math.max(bottom,sy*16);j<=Math.min(top,sy*16+15);j++){
                            if(horizontal+(j-y)*(j-y)>r*r)continue;
                            var state=section.getBlockState(i&15,j&15,k&15);
                            if(state.is(Tags.Blocks.ORES))found.add(new Deposit(new BlockPos(i,j,k),state.getBlock()));
                        }
                    }
            }
        }
        // Keep the nearest block in a local cluster so a vein doesn't fill the display.
        found.sort(Comparator.comparingDouble(hit->hit.pos.distSqr(center)));
        var contacts=new ArrayList<Deposit>();
        next:for(var hit:found){
            for(var other:contacts)
                if(hit.block==other.block && hit.pos.distSqr(other.pos)<=16)continue next;
            contacts.add(hit);
            if(contacts.size()==LIMIT)break;
        }
        return List.copyOf(contacts);
    }
}
