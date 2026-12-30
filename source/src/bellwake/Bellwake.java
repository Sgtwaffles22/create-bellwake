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
import com.simibubi.create.AllItems;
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
    static final DeferredBlock<Relay> RELAY = BLOCKS.register("pressure_relay", Relay::new);
    static final DeferredItem<BlockItem> RELAY_ITEM = ITEMS.registerSimpleBlockItem(RELAY);
    private static final List<DeferredItem<BlockItem>> PLATING = List.of(
        "iron", "rusted", "ivory", "ochre", "verdigris"
    ).stream().map(name -> ITEMS.registerSimpleBlockItem(BLOCKS.register(name + "_plating", () ->
        new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3.5f, 6f))))).toList();

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("bellwake",path); }

    public Bellwake(IEventBus bus) {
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
                // Registration order keeps the four pieces of each suit together.
                for (var piece : PIECES) output.accept(piece.get());
                output.accept(RELAY_ITEM.get());
                // Build fresh, full tanks using Create's current capacity settings.
                // Limit these extra variants to this tab so Create retains its own search entries.
                for (var tank : List.of(AllItems.COPPER_BACKTANK, AllItems.NETHERITE_BACKTANK)) {
                    var stack = new ItemStack(tank.get());
                    stack.set(AllDataComponents.BACKTANK_AIR, BacktankUtil.maxAir(stack));
                    output.accept(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                }
                for (var plating : PLATING) output.accept(plating.get());
                for (var tool : TOOLS) output.accept(tool.get());
                output.accept(REINFORCED.get());
                output.accept(ABYSSAL.get());
                for (var component : COMPONENTS) output.accept(component.get());
                var reserve=ASCENT.toStack();
                reserve.set(AllDataComponents.BACKTANK_AIR,BacktankUtil.maxAir(reserve));
                output.accept(reserve);
                output.accept(DRILL.get());
                output.accept(EGG.get());
                output.accept(ORE_RADAR.get());
                output.accept(MOB_RADAR.get());
                output.accept(INSPECTION.get());
            })
            .build());
        bus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent e)->
            e.modify(com.simibubi.create.AllBlockEntityTypes.BACKTANK.get(),RESERVE.get()));
        Dredgeback.register(bus);
        NeoForge.EVENT_BUS.addListener(PneumaticDrill::speed);
        MetalWreck.register(bus);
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
        NeoForge.EVENT_BUS.addListener(OreRadar::tick);
        bus.addListener(Bellwake::addToCreative);
    }
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            HelmetWorkshop.register();
            BacktankUtil.addBacktankSupplier(Diving::suppliedTanks);
            // Read the pack's live Create setting, including any server overrides.
            BlockStressValues.IMPACTS.register(RESERVE.get(),
                () -> BlockStressValues.getImpact(AllBlocks.COPPER_BACKTANK.get()));
        });
    }
    private static void addToCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("redstone_blocks")))
            event.accept(RELAY_ITEM.get());
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("tools_and_utilities")))
            {for (var tool:TOOLS) event.accept(tool.get()); event.accept(DRILL.get());}
        if(event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("spawn_eggs")))event.accept(EGG.get());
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
