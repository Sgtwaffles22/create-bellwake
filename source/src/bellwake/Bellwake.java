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
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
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
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("bellwake");
    static final List<DeferredItem<Piece>> PIECES = new ArrayList<>();

    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("bellwake");
    static final DeferredBlock<Relay> RELAY = BLOCKS.register("pressure_relay", Relay::new);
    static final DeferredItem<BlockItem> RELAY_ITEM = ITEMS.registerSimpleBlockItem(RELAY);
    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("bellwake",path); }

    public Bellwake(IEventBus bus) {
        for (String suit : List.of("sounder", "breaker", "lineman")) {
            for (var type : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                     ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)) {
                PIECES.add(ITEMS.register(suit + "_" + type.getName(), () -> new Piece(suit, type)));
            }
        }
        BLOCKS.register(bus);
        PARTICLES.register(bus);
        ITEMS.register(bus);
        DiveAudio.EVENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(DiveAudio::tick);
        bus.addListener(Bellwake::setup);
        bus.addListener(Signals::register);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOW, Diving::breathe);
        NeoForge.EVENT_BUS.addListener(Diving::tick);
        bus.addListener(Bellwake::addToCreative);
    }
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> BacktankUtil.addBacktankSupplier(Diving::suppliedTanks));
    }
    private static void addToCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().location().equals(ResourceLocation.withDefaultNamespace("redstone_blocks")))
            event.accept(RELAY_ITEM.get());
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
            if(getEquipmentSlot()==EquipmentSlot.HEAD)lines.add(Component.translatable(
                Headlamps.enabled(stack)?"bellwake.lamp.on":"bellwake.lamp.off").withStyle(ChatFormatting.YELLOW));
            lines.add(Component.translatable("bellwake.seal").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("bellwake.hint."+suit).withStyle(ChatFormatting.GOLD));
        }
        @Override public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot,
                                                           ArmorMaterial.Layer layer, boolean inner) {
            return texture;
        }
    }
}
