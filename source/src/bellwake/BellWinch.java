package bellwake;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Each drive owns one cabin. The swing variant takes its shaft at the rear. */
public final class BellWinch extends HorizontalKineticBlock implements IBE<BellWinch.Drive> {
    static final EnumProperty<BellFinish> FINISH=EnumProperty.create("finish",BellFinish.class);
    private static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"bellwake");
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,"bellwake");
    static final Supplier<BlockEntityType<GirderCorner.Hub>> HUB=TILES.register("girder_corner",()->
        BlockEntityType.Builder.of(GirderCorner.Hub::new,Bellwake.CORNER.get()).build(null));
    static final Supplier<BlockEntityType<CraneGirder.Axle>> AXLE=TILES.register("crane_girder",()->
        BlockEntityType.Builder.of(CraneGirder.Axle::new,Bellwake.GIRDER.get()).build(null));
    static final Supplier<BlockEntityType<IndustrialFloodlight.Fixture>> FIXTURE=TILES.register("industrial_floodlight",()->
        BlockEntityType.Builder.of(IndustrialFloodlight.Fixture::new,Bellwake.FLOOD.get()).build(null));
    static final Supplier<BlockEntityType<EmergencyShutter.Drive>> CURTAIN=TILES.register("emergency_shutter",()->
        BlockEntityType.Builder.of(EmergencyShutter.Drive::new,Bellwake.CURTAIN.get()).build(null));
    static final Supplier<BlockEntityType<EmergencyLight.Rotor>> ROTOR=TILES.register("emergency_light",()->
        BlockEntityType.Builder.of(EmergencyLight.Rotor::new,Bellwake.SAFELIGHT.get()).build(null));
    static final Supplier<BlockEntityType<BilgePump.Drive>> BILGE=TILES.register("bilge_pump",()->
        BlockEntityType.Builder.of(BilgePump.Drive::new,Bellwake.PUMP.get()).build(null));
    static final Supplier<BlockEntityType<ReserveFlywheel.Rotor>> INERTIA=TILES.register("reserve_flywheel",()->
        BlockEntityType.Builder.of(ReserveFlywheel.Rotor::new,Bellwake.FLYWHEEL.get()).build(null));
    static final Supplier<BlockEntityType<BlackBoxReader.Deck>> READER=TILES.register("black_box_reader",()->
        BlockEntityType.Builder.of(BlackBoxReader.Deck::new,Bellwake.READER.get()).build(null));
    static final Supplier<BlockEntityType<TrenchSonar.Receiver>> SONAR=TILES.register("trench_sonar",()->
        BlockEntityType.Builder.of(TrenchSonar.Receiver::new,Bellwake.SONAR.get()).build(null));
    static final Supplier<BlockEntityType<Hydrophone.Listener>> LISTENER=TILES.register("hydrophone",()->
        BlockEntityType.Builder.of(Hydrophone.Listener::new,Bellwake.HYDROPHONE.get()).build(null));
    static final Supplier<BlockEntityType<RecoveryWinch.Drum>> HAULER=TILES.register("recovery_winch",()->
        BlockEntityType.Builder.of(RecoveryWinch.Drum::new,Bellwake.RECOVERY.get()).build(null));
    static final Supplier<BlockEntityType<DockingCollar.Port>> PORT=TILES.register("docking_collar",()->
        BlockEntityType.Builder.of(DockingCollar.Port::new,Bellwake.COLLAR.get()).build(null));
    static final Supplier<BlockEntityType<Drive>> DRIVE=TILES.register("bell_winch",()->
        BlockEntityType.Builder.of(Drive::new,Bellwake.WINCH.get(),Bellwake.CRANE.get(),Bellwake.BOOM.get()).build(null));
    static final Supplier<EntityType<DivingBell>> CABIN=ENTITIES.register("diving_bell",()->
        EntityType.Builder.of(DivingBell::new,MobCategory.MISC).sized(3f,2.9375f)
            .clientTrackingRange(10).updateInterval(1).build("bellwake:diving_bell"));

    static void register(IEventBus bus){TILES.register(bus);ENTITIES.register(bus);}
    private static final VoxelShape[] DRUM=WinchShape.load();
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        return DRUM[state.getValue(HORIZONTAL_FACING).get2DDataValue()];
    }
    private final boolean swinging;
    BellWinch(){this(false);}
    BellWinch(boolean swinging){
        super(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK));
        this.swinging=swinging;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        return swinging?defaultBlockState().setValue(HORIZONTAL_FACING,ctx.getHorizontalDirection()):super.getStateForPlacement(ctx);
    }
    @Override public BlockState getRotatedBlockState(BlockState state,Direction face){
        return swinging?state:super.getRotatedBlockState(state,face);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        super.createBlockStateDefinition(builder);
        builder.add(FINISH);
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,java.util.List<Component> lines,TooltipFlag flag){
        super.appendHoverText(stack,context,lines,flag);
        var props=stack.get(DataComponents.BLOCK_STATE);
        var finish=props==null?null:props.get(FINISH);
        lines.add((finish==null?BellFinish.BLACK:finish).label().copy().withStyle(net.minecraft.ChatFormatting.GOLD));
        if(this==Bellwake.BOOM.get())lines.add(Component.translatable("bellwake.boom.tip"));
        if(swinging){
            lines.add(Component.translatable("bellwake.crane.dock"));
            lines.add(Component.translatable("bellwake.crane.turn",Component.keybind("key.bellwake.tool")));
            return;
        }
        lines.add(Component.translatable("bellwake.bell.clear"));
        lines.add(Component.translatable("bellwake.bell.shaft"));
        lines.add(Component.translatable("bellwake.bell.paint"));
        lines.add(Component.translatable("bellwake.bell.ride",Component.keybind("key.bellwake.tool")));
    }
    @Override public Direction.Axis getRotationAxis(BlockState state){return state.getValue(HORIZONTAL_FACING).getAxis();}
    @Override public boolean hasShaftTowards(LevelReader level,BlockPos pos,BlockState state,Direction face){
        return swinging?face==state.getValue(HORIZONTAL_FACING).getOpposite():face.getAxis()==getRotationAxis(state);
    }
    @Override public Class<Drive> getBlockEntityClass(){return Drive.class;}
    @Override public BlockEntityType<Drive> getBlockEntityType(){return DRIVE.get();}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof Drive d && d.gear.quiet){
            if(level instanceof ServerLevel l && !player.isSpectator() && player.mayBuild() && l.mayInteract(player,pos))
                Salvage.baffle(l,d,player,null);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if(level.isClientSide)BellScreen.open(pos,state.getValue(FINISH));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public InteractionResult onWrenched(BlockState s,net.minecraft.world.item.context.UseOnContext ctx){
        if(!s.is(Bellwake.BOOM.get()))return super.onWrenched(s,ctx);
        var p=ctx.getPlayer();
        var at=ctx.getClickedPos();
        if(p==null || !p.mayBuild() || !ctx.getLevel().mayInteract(p,at))return InteractionResult.FAIL;
        if(ctx.getLevel() instanceof ServerLevel level && level.getBlockEntity(at) instanceof Drive drive){
            var bell=drive.cabin(level);
            if(drive.travel!=0 || bell!=null && (!bell.docked() || bell.isVehicle())){
                p.displayClientMessage(Component.translatable("bellwake.boom.locked"),true);
            }else{
                drive.reach=drive.reach==Drive.MAX_REACH?4:drive.reach+1;
                drive.setChanged();
                drive.sendData();
                level.playSound(null,at,DiveAudio.SWITCH.get(),net.minecraft.sounds.SoundSource.BLOCKS,.6f,1);
                p.displayClientMessage(Component.translatable("bellwake.boom.reach",drive.reach),true);
            }
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    static void configure(Player player,BlockPos pos,int choice){
        if(!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()
            || !player.canInteractWithBlock(pos,0) || !level.hasChunkAt(pos) || !level.mayInteract(player,pos)
            || !(level.getBlockEntity(pos) instanceof Drive drive))return;
        if(choice==Signals.Winch.CONTROL){
            var cabin=drive.cabin(level);
            if(cabin==null)player.displayClientMessage(Component.translatable(drive.crane()?"bellwake.crane.dock":"bellwake.bell.clear"),true);
            else if(cabin.isVehicle())player.displayClientMessage(Component.translatable("bellwake.bell.occupied"),true);
            else cabin.shift(player);
            return;
        }
        var choices=BellFinish.values();
        if(!player.mayBuild() || choice<0 || choice>=choices.length)return;
        var state=drive.getBlockState();
        if(state.getValue(FINISH)==choices[choice])return;
        // A finish changes only the model. Keep the live Create network and cabin intact.
        if(level.setBlockAndUpdate(pos,state.setValue(FINISH,choices[choice])))
            level.playSound(null,pos,DiveAudio.SWITCH.get(),net.minecraft.sounds.SoundSource.BLOCKS,.65f,.8f);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!next.is(this) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Drive drive){
            var cabin=drive.cabin(server);
            boolean free=cabin!=null && cabin.rescue.lostWinch(drive);
            drive.gear.drop(server,pos);
            if(cabin!=null && !free)cabin.discard();
        }
        super.onRemove(state,level,pos,next,moving);
    }

    public static final class Drive extends KineticBlockEntity {
        final BellEquipment gear=new BellEquipment(this);
        private UUID cabinId;
        DivingBell renderedCabin;
        float travel;
        static final int MAX_REACH=8;
        private int reach=6;
        boolean telescopic(){return getBlockState().is(Bellwake.BOOM.get());}
        boolean crane(){return getBlockState().is(Bellwake.CRANE.get()) || telescopic();}
        int reach(){return telescopic()?reach:4;}
        BlockPos dropColumn(){
            return crane()?worldPosition.relative(getBlockState().getValue(HORIZONTAL_FACING).getClockWise(),reach()):worldPosition;
        }
        // One quarter turn is roughly six blocks of tip travel. Normalize both phases
        // together so the cabin's existing stop, reverse and remote states still apply.
        float duration(){return 1+(reach()-4)/6f;}
        Vec3 offset(float t){
            if(!crane())return Vec3.ZERO;
            Direction d=getBlockState().getValue(HORIZONTAL_FACING),right=d.getClockWise();
            double path=t*(1+(reach()-4)/6.0);
            double a=Math.min(1,path)*Math.PI/2,x=4*Math.cos(a),z=4*Math.sin(a)+6*Math.max(0,path-1);
            return new Vec3(x*d.getStepX()+z*right.getStepX(),0,x*d.getStepZ()+z*right.getStepZ());
        }
        void slew(float t){
            travel=t;
            setChanged();
            sendData();
        }
        private int retry;
        Drive(BlockPos pos,BlockState state){super(DRIVE.get(),pos,state);}
        DivingBell cabin(ServerLevel server){
            if(cabinId!=null && server.getEntity(cabinId) instanceof DivingBell bell &&
                bell.anchor().equals(worldPosition) && bell.isAlive() && !bell.rescue.orphan())return bell;
            return null;
        }
        @Override public void tick(){
            super.tick();
            if(!(level instanceof ServerLevel server) || retry-->0)return;
            retry=19;
            if(cabin(server)!=null)return;
            var tip=BlockPos.containing(Vec3.atCenterOf(worldPosition).add(offset(travel)));
            if(cabinId!=null && !server.areEntitiesLoaded(new net.minecraft.world.level.ChunkPos(tip).toLong()))return;
            var bell=CABIN.get().create(server);
            if(bell==null || !bell.dock(worldPosition,gear.mask()))return;
            if(server.addFreshEntity(bell)){
                cabinId=bell.getUUID();
                setChanged();
            }
        }
        @Override protected void write(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.write(tag,provider,packet);
            if(crane())tag.putFloat("Slew",travel);
            if(telescopic())tag.putInt("Reach",reach);
            gear.save(tag,provider,packet);
            if(!packet && cabinId!=null)tag.putUUID("Cabin",cabinId);
        }
        @Override protected void read(CompoundTag tag,HolderLookup.Provider provider,boolean packet){
            super.read(tag,provider,packet);
            if(tag.contains("Reach"))reach=net.minecraft.util.Mth.clamp(tag.getInt("Reach"),4,MAX_REACH);
            travel=net.minecraft.util.Mth.clamp(tag.getFloat("Slew"),0,1);
            gear.load(tag,provider,packet);
            if(!packet && tag.hasUUID("Cabin")){
                cabinId=tag.getUUID("Cabin");
                retry=40; // Allow saved passengers and their vehicle to load before replacing a lost cabin.
            }
        }
    }
}
