package bellwake;

import java.util.ArrayList;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.registries.Registries;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("bellwake")
public final class Bellwake {
    static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,"bellwake");
    static final Supplier<SimpleParticleType> EXHALE=PARTICLES.register("exhale",()->new SimpleParticleType(false){});
    static final Supplier<ParticleType<ColorParticleOption>> SILT=PARTICLES.register("silt",Sediment::type);
    static final Supplier<ParticleType<ColorParticleOption>> LANDING_SILT=PARTICLES.register("landing_silt",Sediment::type);
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "bellwake");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("bellwake");
    static final DeferredItem<DredgebackCall> CALL=ITEMS.register("dredgeback_call",DredgebackCall::new);
    static final DeferredItem<PneumaticDrill> DRILL=ITEMS.register("pneumatic_drill",PneumaticDrill::new);
    static final DeferredItem<SpawnEggItem> EGG=ITEMS.register("dredgeback_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(Dredgeback.TYPE,0x145055,0xf1a23c,new Item.Properties()));
    static final DeferredItem<RadarModule> ORE_RADAR=ITEMS.register("ore_radar",()->new RadarModule(RadarModule.ORE));
    static final DeferredItem<RadarModule> MOB_RADAR=ITEMS.register("mob_radar",()->new RadarModule(RadarModule.MOB));
    static final DeferredItem<InspectionModule> INSPECTION=ITEMS.register("inspection_module",InspectionModule::new);
    static final DeferredItem<Item> REINFORCED=ITEMS.registerSimpleItem("reinforced_plate",new Item.Properties());
    static final DeferredItem<Item> ABYSSAL=ITEMS.registerSimpleItem("abyssal_plate",new Item.Properties());
    static final DeferredItem<Item> GLASS=ITEMS.registerSimpleItem("pressure_glass",new Item.Properties());
    static final List<DeferredItem<Item>> COMPONENTS = List.of(GLASS,
        ITEMS.registerSimpleItem("reinforced_seal",new Item.Properties()),
        ITEMS.registerSimpleItem("helmet_lamp",new Item.Properties()),
        ITEMS.registerSimpleItem("twin_tank_frame",new Item.Properties()));

    // Only the assembly line should create work in progress with valid step data.
    static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_HELMET = ITEMS.register(
        "incomplete_breaker_helmet", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));
    static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_ASCENT = ITEMS.register(
        "incomplete_emergency_ascent", () -> new SequencedAssemblyItem(new Item.Properties().stacksTo(1)));

    static final List<DeferredItem<DiveTool>> TOOLS=List.of(
        ITEMS.register("sonar",()->new DiveTool(Diving.Suit.SOUNDER,"Sonar",2,120)),
        ITEMS.register("hydraulic_claw",()->new DiveTool(Diving.Suit.BREAKER,"Pry",4,30)),
        ITEMS.register("repair_fork",()->new DiveTool(Diving.Suit.LINEMAN,"Power",3,25)));
    static final List<DeferredItem<Piece>> PIECES = new ArrayList<>();

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("bellwake");
    static final DeferredBlock<RescueTank> RESERVE=BLOCKS.register("emergency_ascent",
        ()->new RescueTank(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion()));
    static final DeferredItem<RescueTank.Module> ASCENT=ITEMS.register("emergency_ascent",
        ()->new RescueTank.Module(RESERVE.get()));
    static final DeferredBlock<ChimeRegister> CHIME = BLOCKS.register("chime_register", ChimeRegister::new);
    static final DeferredBlock<RailDispatch> DISPATCH = BLOCKS.register("rail_dispatch", () -> new RailDispatch(false));
    static final DeferredBlock<RailDispatch> GOODS = BLOCKS.register("freight_dispatch", () -> new RailDispatch(true));
    static final DeferredBlock<FreightDesk> CUSTOMS = BLOCKS.register("freight_desk", FreightDesk::new);
    static final DeferredBlock<MailPunch> MAIL = BLOCKS.register("mail_punch", MailPunch::new);
    static final DeferredBlock<ClaimDesk> CLAIM = BLOCKS.register("claim_desk", ClaimDesk::new);
    static final DeferredBlock<BellWinch> WINCH=BLOCKS.register("bell_winch",()->new BellWinch());
    static final DeferredBlock<BellWinch> CRANE=BLOCKS.register("swing_crane",()->new BellWinch(true));
    static final DeferredItem<BlockItem> CRANE_ITEM=ITEMS.registerSimpleBlockItem(CRANE);
    static final DeferredBlock<LockShutter> SHUTTER=BLOCKS.register("lock_shutter",LockShutter::new);
    static final DeferredBlock<DockingCollar> COLLAR=BLOCKS.register("docking_collar",DockingCollar::new);
    static final DeferredItem<BlockItem> COLLAR_ITEM=ITEMS.registerSimpleBlockItem(COLLAR);
    static final DeferredBlock<BilgePump> PUMP=BLOCKS.register("bilge_pump",BilgePump::new);
    static final DeferredBlock<Instrument> GAUGE=BLOCKS.register("pressure_gauge",()->new Instrument(true));
    static final DeferredBlock<Instrument> BEACON=BLOCKS.register("emergency_beacon",()->new Instrument(false));
    static final DeferredItem<BlockItem> PUMP_ITEM=ITEMS.registerSimpleBlockItem(PUMP);
    static final DeferredItem<BlockItem> GAUGE_ITEM=ITEMS.registerSimpleBlockItem(GAUGE);
    static final DeferredItem<BlockItem> BEACON_ITEM=ITEMS.registerSimpleBlockItem(BEACON);
    static final DeferredBlock<EmergencyLight> SAFELIGHT=BLOCKS.register("emergency_light",EmergencyLight::new);
    static final DeferredBlock<EmergencyShutter> CURTAIN=BLOCKS.register("emergency_shutter",EmergencyShutter::new);
    static final DeferredBlock<PressureConsole> CONSOLE=BLOCKS.register("pressure_console",PressureConsole::new);
    static final DeferredBlock<HullPatch> PATCH=BLOCKS.register("hull_patch",HullPatch::new);
    static final DeferredItem<HullPatch.Kit> KIT=ITEMS.register("emergency_repair_kit",()->new HullPatch.Kit(PATCH.get()));
    static final DeferredItem<HullBand> BAND=ITEMS.register("hull_band",HullBand::new);
    static final DeferredItem<StationRegister.Charter> CHARTER=ITEMS.register("station_charter",StationRegister.Charter::new);
    static final DeferredItem<BellRescue.Coupling> COUPLING=ITEMS.register("breakaway_coupling",BellRescue.Coupling::new);
    static final DeferredBlock<ReserveFlywheel> FLYWHEEL=BLOCKS.register("reserve_flywheel",ReserveFlywheel::new);
    static final DeferredItem<BlockItem> FLYWHEEL_ITEM=ITEMS.registerSimpleBlockItem(FLYWHEEL);
    static final DeferredBlock<BlackBoxReader> READER=BLOCKS.register("black_box_reader",BlackBoxReader::new);
    static final DeferredItem<BlockItem> READER_ITEM=ITEMS.registerSimpleBlockItem(READER);
    static final List<DeferredItem<BlackBoxReader.Record>> RECORDS=BlackBoxReader.TRACKS.stream()
        .map(k->ITEMS.register("black_box_"+k,()->new BlackBoxReader.Record(BlackBoxReader.TRACKS.indexOf(k)))).toList();
    static final List<DeferredItem<? extends BlockItem>> EMERGENCY=List.of(
        ITEMS.registerSimpleBlockItem(SAFELIGHT),ITEMS.registerSimpleBlockItem(CURTAIN),ITEMS.registerSimpleBlockItem(CONSOLE),KIT);
    static final DeferredBlock<TrenchSonar> SONAR=BLOCKS.register("trench_sonar",TrenchSonar::new);
    static final DeferredItem<BlockItem> SONAR_ITEM=ITEMS.registerSimpleBlockItem(SONAR);
    static final DeferredBlock<Hydrophone> HYDROPHONE=BLOCKS.register("hydrophone",Hydrophone::new);
    static final DeferredBlock<RecoveryWinch> RECOVERY=BLOCKS.register("recovery_winch",RecoveryWinch::new);
    static final DeferredBlock<Salvage.Case> FREIGHT=BLOCKS.register("sunken_freight",Salvage.Case::new);
    static final DeferredBlock<Salvage.Archive> ARCHIVE=BLOCKS.register("research_archive",Salvage.Archive::new);
    static final DeferredItem<BlockItem> LISTENER=ITEMS.registerSimpleBlockItem(HYDROPHONE);
    static final DeferredItem<BlockItem> HAULER=ITEMS.registerSimpleBlockItem(RECOVERY);
    static final DeferredItem<BlockItem> CASE=ITEMS.registerSimpleBlockItem(FREIGHT,new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> ALLOY=ITEMS.registerSimpleItem("hadal_alloy",new Item.Properties());
    static final DeferredItem<Salvage.Baffle> BAFFLE=ITEMS.register("hush_coil",Salvage.Baffle::new);
    static final DeferredItem<Salvage.Lens> LENS=ITEMS.register("echo_lens",Salvage.Lens::new);
    static final DeferredItem<SpawnEggItem> RAY_EGG=ITEMS.register("hollowray_spawn_egg",()->
        new net.neoforged.neoforge.common.DeferredSpawnEggItem(Hollowray.TYPE,0x16273a,0x85eee0,new Item.Properties()));
    static final DeferredItem<TrenchChart> CHART=ITEMS.register("trench_chart",TrenchChart::new);
    static final DeferredBlock<DockingPanel> PANEL=BLOCKS.register("docking_control_panel",DockingPanel::new);
    static final DeferredBlock<IndustrialFloodlight> FLOOD=BLOCKS.register("industrial_floodlight",IndustrialFloodlight::new);
    static final DeferredBlock<ObservationWindow> WINDOW=BLOCKS.register("observation_window",ObservationWindow::new);
    static final DeferredItem<BlockItem> PANEL_ITEM=ITEMS.registerSimpleBlockItem(PANEL);
    static final DeferredItem<BlockItem> FLOOD_ITEM=ITEMS.registerSimpleBlockItem(FLOOD);
    static final DeferredItem<BlockItem> WINDOW_ITEM=ITEMS.registerSimpleBlockItem(WINDOW);
    static final DeferredBlock<CraneGirder> GIRDER=BLOCKS.register("crane_girder",CraneGirder::new);
    static final DeferredItem<BlockItem> GIRDER_ITEM=ITEMS.register("crane_girder",()->new CraneGirder.Segment(GIRDER.get()));
    static final List<DeferredItem<Item>> BELL_MODULES=List.of("bell_floodlights","bell_sonar","bell_locker","bell_ballast",
        "bell_umbilical","bell_claw","bell_legs","bell_blackout","bell_instruments")
        .stream().map(name->ITEMS.registerSimpleItem(name,new Item.Properties().stacksTo(1))).toList();
    static final DeferredItem<BlockItem> WINCH_ITEM=ITEMS.registerSimpleBlockItem(WINCH);
    static final DeferredBlock<Catwalk> WALK=BLOCKS.register("industrial_catwalk",Catwalk::new);
    static final DeferredBlock<Catwalk.Rail> RAIL=BLOCKS.register("catwalk_railing",Catwalk.Rail::new);
    static final DeferredBlock<Catwalk.Stairs> STEPS=BLOCKS.register("catwalk_stairs",Catwalk.Stairs::new);
    static final DeferredBlock<Catwalk.Ladder> LADDER=BLOCKS.register("catwalk_ladder",Catwalk.Ladder::new);
    static final DeferredBlock<GirderCorner> CORNER=BLOCKS.register("girder_corner",GirderCorner::new);
    static final DeferredBlock<BellWinch> BOOM=BLOCKS.register("telescopic_crane_boom",()->new BellWinch(true));
    static final List<DeferredItem<BlockItem>> YARD_ITEMS=List.of(ITEMS.registerSimpleBlockItem(WALK),
        ITEMS.registerSimpleBlockItem(RAIL),ITEMS.registerSimpleBlockItem(STEPS),ITEMS.registerSimpleBlockItem(LADDER),
        ITEMS.register("girder_corner",()->new CraneGirder.Segment(CORNER.get())),ITEMS.registerSimpleBlockItem(BOOM));
    static final DeferredBlock<Relay> RELAY = BLOCKS.register("pressure_relay", Relay::new);
    static final DeferredItem<BlockItem> RELAY_ITEM = ITEMS.registerSimpleBlockItem(RELAY);
    private static final java.util.Map<String, Supplier<? extends Block>> METALS = new java.util.LinkedHashMap<>();
    static final List<DeferredItem<BlockItem>> PLATING = List.of(
        "iron", "rusted", "ivory", "ochre", "verdigris"
    ).stream().map(name -> {
        var block = BLOCKS.register(name + "_plating", HullBand.Plating::new);
        METALS.put(name, block);
        return ITEMS.registerSimpleBlockItem(block);
    }).toList();

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("bellwake",path); }

    public Bellwake(IEventBus bus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,SoundMix.SPEC);
        bus.addListener(SoundMix::reloaded);
        for (String suit : List.of("sounder", "breaker", "lineman")) {
            for (var type : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                     ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)) {
                PIECES.add(ITEMS.register(suit + "_" + type.getName(), () -> new Piece(suit, type)));
            }
        }
        TABS.register("equipment", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.bellwake.equipment"))
            .icon(PIECES.getFirst()::toStack)
            .displayItems((parameters, output) -> {
                // Three nine-slot rows of gear before the building supplies.
                for (var piece : PIECES) output.accept(piece.get());
                for (var tool : TOOLS) output.accept(tool.get());
                output.accept(DRILL.get());
                output.accept(ORE_RADAR.get());
                output.accept(MOB_RADAR.get());
                output.accept(REINFORCED.get());
                output.accept(ABYSSAL.get());
                for (var component : COMPONENTS) output.accept(component.get());
                output.accept(EGG.get());
                output.accept(INSPECTION.get());

                // Finish row three with the call, then group the placeable tank with blocks.
                output.accept(CALL.get());
                var reserve = ASCENT.toStack();
                reserve.set(AllDataComponents.BACKTANK_AIR, BacktankUtil.maxAir(reserve));
                output.accept(reserve);

                output.accept(RELAY_ITEM.get());
                output.accept(WINCH_ITEM.get());
                output.accept(GIRDER_ITEM.get());
                output.accept(CRANE_ITEM.get());
                output.accept(COLLAR_ITEM.get());
                output.accept(PANEL_ITEM.get());
                output.accept(PUMP_ITEM.get());
                output.accept(GAUGE_ITEM.get());
                output.accept(BEACON_ITEM.get());
                for(var item:EMERGENCY)output.accept(item.get());
                output.accept(FLYWHEEL_ITEM.get());
                output.accept(READER_ITEM.get());
                output.accept(SONAR_ITEM.get());
                output.accept(FLOOD_ITEM.get());
                output.accept(WINDOW_ITEM.get());
                for(var item:YARD_ITEMS)output.accept(item.get());
                for(var kit:BELL_MODULES)output.accept(kit.get());
                output.accept(BAND.get());
                output.accept(CHARTER.get());
                output.accept(COUPLING.get());
                for(var record:RECORDS)output.accept(record.get());
                output.accept(CHART.get());
                for(var item:List.of(LISTENER,HAULER,CASE,ALLOY,BAFFLE,LENS,RAY_EGG))output.accept(item.get());
                for (var plating : PLATING) output.accept(plating.get());
                for (var angle : WreckSection.ANGLES) output.accept(angle.get());
                for(var item:Bulkhead.ITEMS)output.accept(item.get());
            })
            .build());
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent e)->
            e.modify(com.simibubi.create.AllBlockEntityTypes.BACKTANK.get(),RESERVE.get()));
        Dredgeback.register(bus);
        Hollowray.register(bus);
        NeoForge.EVENT_BUS.addListener(AcousticSurvey::tick);
        NeoForge.EVENT_BUS.addListener(DeepSounds::tick);
        BellWinch.register(bus);
        TrenchChart.FUNCTIONS.register(bus);
        NeoForge.EVENT_BUS.addListener(TrenchChart::load);
        NeoForge.EVENT_BUS.addListener(TrenchChart::tick);
        Bulkhead.register(bus);
        NeoForge.EVENT_BUS.addListener(PneumaticDrill::speed);
        MetalWreck.register(bus);
        WreckSection.register(METALS);
        FleetHull.register(METALS);
        BLOCKS.register(bus);
        PARTICLES.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        DiveAudio.EVENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(HelmetWorkshop::findRecipe);
        NeoForge.EVENT_BUS.addListener(DiveAudio::tick);
        bus.addListener(Bellwake::setup);
        bus.addListener(Signals::register);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, Diving::breathe);
        NeoForge.EVENT_BUS.addListener(Diving::tick);
        NeoForge.EVENT_BUS.addListener(DockingCollar::interlock);
        NeoForge.EVENT_BUS.addListener(OreRadar::tick);
        bus.addListener(Bellwake::addToCreative);
    }
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            HelmetWorkshop.register();
            Bulkhead.stress();
            BacktankUtil.addBacktankSupplier(Diving::suppliedTanks);
            // Read the pack's live Create setting, including any server overrides.
            BlockStressValues.IMPACTS.register(WINCH.get(),()->BlockStressValues.getImpact(AllBlocks.ROPE_PULLEY.get()));
            BlockStressValues.IMPACTS.register(CRANE.get(),()->BlockStressValues.getImpact(AllBlocks.ROPE_PULLEY.get()));
            BlockStressValues.IMPACTS.register(BOOM.get(),()->BlockStressValues.getImpact(AllBlocks.ROPE_PULLEY.get())*2);
            BlockStressValues.IMPACTS.register(PUMP.get(),()->4d);
            BlockStressValues.IMPACTS.register(FLYWHEEL.get(),()->4d);
            BlockStressValues.IMPACTS.register(READER.get(),()->2d);
            BlockStressValues.CAPACITIES.register(FLYWHEEL.get(),()->12d);
            BlockStressValues.RPM.register(FLYWHEEL.get(),new BlockStressValues.GeneratedRpm(ReserveFlywheel.RPM,true));
            BlockStressValues.IMPACTS.register(CURTAIN.get(),()->2d);
            BlockStressValues.IMPACTS.register(SONAR.get(),()->2d);
            BlockStressValues.IMPACTS.register(HYDROPHONE.get(),()->2d);
            BlockStressValues.IMPACTS.register(RECOVERY.get(),()->4d);
            BlockStressValues.IMPACTS.register(COLLAR.get(),()->4d);
            BlockStressValues.IMPACTS.register(RESERVE.get(),
                () -> BlockStressValues.getImpact(AllBlocks.COPPER_BACKTANK.get()));
        });
    }
    private static void addToCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("redstone_blocks")))
            event.accept(RELAY_ITEM.get());
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("tools_and_utilities")))
            {for (var tool:TOOLS) event.accept(tool.get()); event.accept(DRILL.get()); event.accept(CALL.get());}
        if(event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("spawn_eggs"))){
            event.accept(EGG.get());event.accept(RAY_EGG.get());
        }
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("combat")))
            for (var item : PIECES) event.accept(item.get());
    }
    static final class Piece extends ArmorItem {
        final String suit;
        final ResourceLocation texture;
        Piece(String suit, Type type) {
            super(ArmorMaterials.IRON, type, new Item.Properties().durability(type.getDurability(15)));
            this.suit = suit;
            this.texture = ResourceLocation.fromNamespaceAndPath("bellwake", "textures/armor/"+suit+".png");
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack,ctx,lines,flag);
            if(getEquipmentSlot()==EquipmentSlot.HEAD){
                lines.add(Component.translatable(Headlamps.enabled(stack)?"bellwake.lamp.on":"bellwake.lamp.off")
                    .withStyle(ChatFormatting.YELLOW));
                int cracks=HelmetWorkshop.cracks(stack);
                if(cracks>0){
                    lines.add(Component.translatable("bellwake.glass.damage",cracks,HelmetWorkshop.STAGES,
                        Math.round(100f*cracks/HelmetWorkshop.STAGES))
                        .withStyle(ChatFormatting.RED));
                    lines.add(Component.translatable("bellwake.glass.repair",GLASS.get().getDescription())
                        .withStyle(ChatFormatting.GOLD));
                }
                boolean fitted=HelmetWorkshop.hasGoggles(stack);
                lines.add(Component.translatable(fitted?"bellwake.goggles.installed":"bellwake.goggles.hint")
                    .withStyle(fitted?ChatFormatting.GREEN:ChatFormatting.DARK_AQUA));
            }
            var model=Diving.Suit.of(suit);
            lines.add(Component.translatable("bellwake.depth",Pressure.limit(model,-64),
                Pressure.limit(model,-512)).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("bellwake.seal").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("bellwake.hint."+suit).withStyle(ChatFormatting.GOLD));
        }
        @Override public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                                           ArmorMaterial.Layer layer, boolean inner) {
            return texture;
        }
    }
}
