package bellwake;

import java.util.List;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Keep Ponder, its registration and all of its rendering code on the client. */
@EventBusSubscriber(modid="bellwake", value=Dist.CLIENT)
public final class BellwakePonder implements PonderPlugin {
    private static final ResourceLocation DIVING = Bellwake.id("industrial_diving");

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> PonderIndex.addPlugin(new BellwakePonder()));
    }

    @Override public String getModId() { return "bellwake"; }

    @Override public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(DIVING).title("Create: Bellwake")
            .description("Build a suit, charge its air supply and recover cargo from flooded wrecks.")
            .item(Bellwake.PIECES.getFirst().get()).addToIndex().register();
        var index = helper.addToTag(DIVING);
        for (var piece : Bellwake.PIECES) index.add(piece.getId());
        for (var tool : Bellwake.TOOLS) index.add(tool.getId());
        for (var part : Bellwake.COMPONENTS) index.add(part.getId());
        index.add(Bellwake.ORE_RADAR.getId()).add(Bellwake.MOB_RADAR.getId()).add(Bellwake.DRILL.getId());
        index.add(Bellwake.REINFORCED.getId()).add(Bellwake.ABYSSAL.getId())
            .add(Bellwake.ASCENT.getId()).add(Bellwake.RELAY_ITEM.getId());
    }

    @Override public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        // Keep the suit overview first on every armor piece, including crafted helmets.
        for (String suit : List.of("sounder", "lineman", "breaker")) {
            String[] pieces={suit+"_helmet", suit+"_chestplate", suit+"_leggings", suit+"_boots"};
            lesson(helper, suit+"_dive", (b,u) -> SuitScenes.show(b,u,Diving.Suit.of(suit)), pieces);
            if (suit.equals("sounder")) lesson(helper, "suiting_up", DiveScenes::suit, pieces);
        }
        lesson(helper, "compacting", WorkshopScenes::plates, "reinforced_plate");
        lesson(helper, "deploying", WorkshopScenes::abyssal, "abyssal_plate", "reinforced_plate");
        lesson(helper, "mixing", WorkshopScenes::seals, "reinforced_seal");
        lesson(helper, "pressing", WorkshopScenes::glass, "pressure_glass");
        lesson(helper, "lamp", WorkshopScenes::lamp, "helmet_lamp", "pressure_glass", "lineman_helmet");
        lesson(helper, "frame", WorkshopScenes::frame, "twin_tank_frame");
        lesson(helper, "assembly", WorkshopScenes::helmet,
            "breaker_helmet", "incomplete_breaker_helmet", "abyssal_plate", "helmet_lamp", "reinforced_seal");
        lesson(helper, "assembly", WorkshopScenes::reserve,
            "emergency_ascent", "incomplete_emergency_ascent", "twin_tank_frame");
        lesson(helper, "charging", DiveScenes::charge,
            "emergency_ascent", "sounder_chestplate", "lineman_chestplate", "breaker_chestplate");
        lesson(helper, "deploying", WorkshopScenes::reglaze,
            "pressure_glass", "sounder_helmet", "lineman_helmet", "breaker_helmet");
        lesson(helper, "deploying", WorkshopScenes::goggles,
            "sounder_helmet", "lineman_helmet", "breaker_helmet");
        for (String suit : List.of("sounder", "lineman", "breaker"))
            lesson(helper, "depth", DiveScenes::depth,
                suit+"_helmet", suit+"_chestplate", suit+"_leggings", suit+"_boots");
        lesson(helper, "depth", DiveScenes::escape, "emergency_ascent");
        lesson(helper, "ore_radar", SurveyScenes::ore, "ore_radar");
        lesson(helper, "mob_radar", SurveyScenes::mobs, "mob_radar");
        lesson(helper, "pneumatic_drill", SurveyScenes::drill, "pneumatic_drill");
        lesson(helper, "sonar", ToolScenes::sonar, "sonar");
        lesson(helper, "claw", ToolScenes::claw, "hydraulic_claw");
        lesson(helper, "fork", ToolScenes::fork, "repair_fork");
        for (var tool : WorkshopScenes.ToolPlan.values())
            lesson(helper, "mechanical_"+tool.id, (b,u)->WorkshopScenes.machine(b,u,tool), tool.id);
        lesson(helper, "relay", RelayScene::show, "pressure_relay");
        lesson(helper, "hatch", DiveScenes::hatch,
            "sonar", "hydraulic_claw", "repair_fork", "pressure_relay");
    }

    private static void lesson(PonderSceneRegistrationHelper<ResourceLocation> helper,
                               String layout, PonderStoryBoard board, String... items) {
        for (String item : items)
            helper.addStoryBoard(Bellwake.id(item), Bellwake.id(layout), board, DIVING);
    }
}
