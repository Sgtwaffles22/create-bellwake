package bellwake;

import bellwake.internal.terracore.LoadedChunks;
import java.util.*;
import com.simibubi.create.content.redstone.diodes.ToggleLatchBlock;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.network.PacketDistributor;
import bellwake.Diving.Suit;
import bellwake.Signals.Contact;

public final class Tools {
    static final TagKey<Block> HATCHES=TagKey.create(Registries.BLOCK,Bellwake.id("hydraulic_hatches"));
    static final TagKey<Structure> WRECKS=TagKey.create(Registries.STRUCTURE,Bellwake.id("wrecks"));
    static final int RANGE=48;
    private static final Map<ServerPlayer,Long> lastAttempt=new WeakHashMap<>();
    private static boolean fail(ServerPlayer p,String key) {
        p.displayClientMessage(Component.translatable("bellwake."+key),true);
        return false;
    }
    static InteractionHand hand(Player p) {
        return p.getMainHandItem().getItem() instanceof DiveTool ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }
    public static boolean activate(ServerPlayer p) {
        return activate(p,hand(p));
    }
    public static boolean activate(ServerPlayer p,InteractionHand hand) {
        return useOn(p,hand,null);
    }
    static boolean useOn(ServerPlayer p,InteractionHand hand,BlockPos clicked) {
        if (!p.isAlive() || p.isSpectator()) return false;
        if (!(p.getItemInHand(hand).getItem() instanceof DiveTool item)) return fail(p,"hold_tool");
        Suit worn=Diving.suit(p);
        if (worn==null) return fail(p,"incomplete");
        if (p.getCooldowns().isOnCooldown(item))return false;
        long now=p.tickCount;
        if (now-lastAttempt.getOrDefault(p,-100L)<4) return false;
        lastAttempt.put(p,now);
        Suit suit=item.model;
        if (!p.isCreative() && Diving.air(Diving.suppliedTanks(p))<item.cost) return fail(p,"low");
        ServerLevel level=p.serverLevel();
        if(suit==Suit.SOUNDER) {
            if(!Diving.spend(p,item.cost)) return false;
            List<Contact> hits=scan(level,p.blockPosition());
            PacketDistributor.sendToPlayer(p,new Signals.Echo(hits));
            for(int i=0;i<32;i++) {
                double a=i*Math.PI/16;
                level.sendParticles(ParticleTypes.END_ROD,p.getX()+1.5*Math.cos(a),p.getEyeY()-.4,
                    p.getZ()+1.5*Math.sin(a),1,0,0,0,.015);
            }
        } else {
            // The request carries no coordinates. Resolve distance, line of sight and claims on the server.
            Vec3 eye=p.getEyePosition();
            var trace=level.clip(new ClipContext(eye,eye.add(p.getLookAngle().scale(Math.min(6,p.blockInteractionRange()))),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p) {
                @Override public net.minecraft.world.phys.shapes.VoxelShape getBlockShape(
                        BlockState state,net.minecraft.world.level.BlockGetter world,BlockPos at) {
                    // Seagrass can grow over a submerged relay after the wreck generates.
                    if (state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS))
                        return net.minecraft.world.phys.shapes.Shapes.empty();
                    return super.getBlockShape(state,world,at);
                }
            });
            if (trace.getType()!=HitResult.Type.BLOCK) return fail(p,suit==Suit.BREAKER?"aim_claw":"aim_fork");
            BlockPos pos=trace.getBlockPos();
            if (!p.mayBuild() || LoadedChunks.at(level, pos)==null || !p.canInteractWithBlock(pos,0)
                    || !level.mayInteract(p,pos) || !level.getWorldBorder().isWithinBounds(pos))return fail(p,"denied");
            BlockState state=level.getBlockState(pos);
            if (!valid(suit,state)) return fail(p,suit==Suit.BREAKER?"aim_claw":"aim_fork");
            // Vanilla has already dispatched RightClickBlock for onItemUseFirst.
            // The key binding and air-use path must run those protection checks here.
            if (clicked==null) {
                var event=CommonHooks.onRightClickBlock(p,hand,pos,trace);
                if (event.isCanceled() || event.getUseBlock()==TriState.FALSE || event.getUseItem()==TriState.FALSE)
                    return fail(p,"denied");
            } else if (!clicked.equals(pos)) return fail(p,"denied");
            if (level.getBlockState(pos)!=state || Diving.suit(p)!=worn || !p.getItemInHand(hand).is(item))
                return fail(p,"denied");
            if (!Diving.spend(p,item.cost))return fail(p,"low");
            operate(level,p,pos,state,suit);
        }
        p.getCooldowns().addCooldown(item,item.cooldown);
        p.swing(hand,true);
        DiveAudio.tool(p,suit);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Signals.Stroke(p.getId(),suit,hand));
        return true;
    }

    static boolean valid(Suit suit,BlockState s) {
        if(suit==Suit.BREAKER)return s.is(HATCHES)&&s.hasProperty(BlockStateProperties.OPEN)
            && !s.getValue(BlockStateProperties.OPEN);
        Block b=s.getBlock();
        return b instanceof Relay || b instanceof CopperBulbBlock || b instanceof LeverBlock
                || b instanceof ToggleLatchBlock || (b instanceof ButtonBlock && !s.getValue(ButtonBlock.POWERED));
    }
    private static void operate(ServerLevel level,ServerPlayer p,BlockPos pos,BlockState s,Suit suit) {
        Block block=s.getBlock();
        if (suit==Suit.BREAKER) {
            if (block instanceof DoorBlock d) d.setOpen(p,level,s,pos,true);
            else level.setBlock(pos,s.setValue(BlockStateProperties.OPEN,true),Block.UPDATE_ALL);
        } else if (block instanceof LeverBlock lever) lever.pull(s,level,pos,p);
        else if (block instanceof ButtonBlock button) button.press(s,level,pos,p);
        else if (block instanceof ToggleLatchBlock) {
            level.setBlock(pos,s.cycle(ToggleLatchBlock.POWERING),Block.UPDATE_ALL);
            level.updateNeighborsAt(pos.relative(s.getValue(DiodeBlock.FACING).getOpposite()),block);
        } else level.setBlock(pos,s.cycle(BlockStateProperties.LIT),Block.UPDATE_ALL);
        level.gameEvent(p,GameEvent.BLOCK_CHANGE,pos);
        level.sendParticles(suit==Suit.BREAKER?ParticleTypes.CRIT:ParticleTypes.ELECTRIC_SPARK,
            pos.getX()+.5,pos.getY()+.6,pos.getZ()+.5,18,.43,.43,.43,.12);
    }

    static void collectStarts(ServerLevel level,net.minecraft.world.level.chunk.LevelChunk chunk,
                              Set<StructureStart> starts) {
        starts.addAll(chunk.getAllStarts().values());
        // The bow may be in range even when the start chunk is not.
        // Follow only references to loaded pieces and deduplicate by start.
        for(var ref:chunk.getAllReferences().entrySet()) {
            if(!(ref.getKey() instanceof MetalWreck))continue;
            for(long id:ref.getValue()){
                var owner=level.getChunkSource().getChunkNow(ChunkPos.getX(id),ChunkPos.getZ(id));
                if(owner==null)continue;
                var start=owner.getStartForStructure(ref.getKey());
                if(start!=null)starts.add(start);
            }
        }
    }

    public static List<Contact> scan(ServerLevel level,BlockPos center) {
        return scan(level,center,null);
    }
    static List<Contact> scan(ServerLevel level,BlockPos center,BlockPos caseUnderBell) {
        DeepSounds.ping(level,center);
        var nearest=new TreeSet<Contact>(Comparator.comparingDouble((Contact c)->center.distSqr(c.position()))
            .thenComparing(Contact::position));
        var starts=new HashSet<StructureStart>();
        var registry=level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for(int x=(center.getX()-RANGE)>>4;x<=((center.getX()+RANGE)>>4);x++)
            for(int z=(center.getZ()-RANGE)>>4;z<=((center.getZ()+RANGE)>>4);z++) {
                var chunk=level.getChunkSource().getChunkNow(x,z);
                if (chunk==null) continue;
                for (var entry:chunk.getBlockEntities().entrySet()) {
                    var pos=entry.getKey();
                    if(center.distSqr(pos)<=RANGE*RANGE && entry.getValue() instanceof Container) {
                        nearest.add(new Contact(pos.immutable(),false));
                        if(nearest.size()>4)nearest.pollLast();
                    }
                }
                collectStarts(level,chunk,starts);
            }
        Contact wreck=null;
        double best=Double.POSITIVE_INFINITY;
        for(var start:starts) {
            if(!start.isValid() || !registry.wrapAsHolder(start.getStructure()).is(WRECKS))continue;
            var box=start.getBoundingBox();
            BlockPos pos=box.getCenter();
            double distance=start.getStructure() instanceof MetalWreck ?
                AABB.of(box).distanceToSqr(Vec3.atCenterOf(center)) : center.distSqr(pos);
            if(distance<=RANGE*RANGE && distance<best){
                best=distance;
                wreck=new Contact(pos,true);
            }
        }
        var hits=new ArrayList<Contact>();
        if(caseUnderBell!=null)hits.add(new Contact(caseUnderBell,false));
        if(wreck!=null)hits.add(wreck);
        for(var c:nearest) if(hits.size()<4)hits.add(c);
        return List.copyOf(hits);
    }
}
