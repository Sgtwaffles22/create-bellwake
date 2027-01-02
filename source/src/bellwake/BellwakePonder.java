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

    private static final ResourceLocation YARD = Bellwake.id("shipyard");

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
        index.add(Bellwake.GIRDER_ITEM.getId());
        index.add(Bellwake.CRANE_ITEM.getId());
        index.add(Bellwake.COLLAR_ITEM.getId());
        index.add(Bellwake.PUMP_ITEM.getId()).add(Bellwake.GAUGE_ITEM.getId()).add(Bellwake.BEACON_ITEM.getId());
        for(var item:Bellwake.EMERGENCY)index.add(item.getId());
        index.add(Bellwake.FLYWHEEL_ITEM.getId()).add(Bellwake.BAND.getId()).add(Bellwake.CHARTER.getId())
            .add(Bellwake.COUPLING.getId()).add(Bellwake.READER_ITEM.getId());
        for(var item:Bellwake.RECORDS)index.add(item.getId());
        index.add(Bellwake.SONAR_ITEM.getId()).add(Bellwake.CHART.getId());
        index.add(Bellwake.LISTENER.getId()).add(Bellwake.HAULER.getId()).add(Bellwake.CASE.getId())
            .add(Bellwake.ALLOY.getId()).add(Bellwake.BAFFLE.getId()).add(Bellwake.LENS.getId()).add(Bellwake.RAY_EGG.getId());
        index.add(Bellwake.PANEL_ITEM.getId()).add(Bellwake.FLOOD_ITEM.getId()).add(Bellwake.WINDOW_ITEM.getId());
        index.add(Bellwake.WINCH_ITEM.getId()).add(Bellwake.CALL.getId()).add(Bellwake.EGG.getId())
            .add(Bellwake.INSPECTION.getId()).add(Bellwake.INCOMPLETE_ASCENT.getId()).add(Bellwake.INCOMPLETE_HELMET.getId());
        for(var module:Bellwake.BELL_MODULES)index.add(module.getId());
        for(var item:Bulkhead.ITEMS)index.add(item.getId());
        helper.registerTag(YARD).title("Bellwake Shipyard")
            .description("Press five hull finishes, filter a saw and join shaped panels.")
            .item(Bellwake.PLATING.getFirst().get()).addToIndex().register();
        var yard=helper.addToTag(YARD);
        for(var item:Bellwake.YARD_ITEMS)yard.add(item.getId());
        for(var plate:Bellwake.PLATING)yard.add(plate.getId());
        for(var angle:WreckSection.ANGLES)yard.add(angle.getId());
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
        lesson(helper,"bell_dock",BellScenes::winch,"bell_winch");
        lesson(helper,"docking_collar",BellScenes::collar,"docking_collar","bell_winch","swing_crane");
        lesson(helper,"swing_crane",BellScenes::swing,"swing_crane");
        lesson(helper,"crane_girder",BellScenes::crane,"crane_girder","bell_winch");
        lesson(helper,"catwalk",BellScenes::walk,"industrial_catwalk","catwalk_railing","catwalk_stairs","catwalk_ladder");
        lesson(helper,"girder_corner",BellScenes::corner,"girder_corner","crane_girder");
        lesson(helper,"telescopic_crane_boom",BellScenes::boom,"telescopic_crane_boom");
        for(var item:Bellwake.YARD_ITEMS)wall(helper,item.getId().getPath());
        for(int i=0;i<Bellwake.BELL_MODULES.size();i++){
            int slot=i;
            String id=Bellwake.BELL_MODULES.get(i).getId().getPath();
            lesson(helper,"bell_dock",(b,u)->BellScenes.module(b,u,slot,id),id);
            wall(helper,id);
        }
        lesson(helper,"mob_radar",(b,u)->BellScenes.call(b,u,false),"dredgeback_call");
        lesson(helper,"mob_radar",(b,u)->BellScenes.call(b,u,true),"dredgeback_spawn_egg");
        lesson(helper,"mob_radar",BellScenes::inspection,"inspection_module");
        for(var item:Bulkhead.ITEMS){
            String id=item.getId().getPath();
            lesson(helper,id+"_demo",(b,u)->PressureScenes.show(b,u,id),id);
            wall(helper,id);
        }
        wall(helper,"bell_winch");
        wall(helper,"swing_crane");
        wall(helper,"docking_collar");
        lesson(helper,"trench_sonar",StationScenes::sonar,"trench_sonar","trench_chart");
        wall(helper,"trench_sonar");
        lesson(helper,"listening_post",AbyssScenes::listen,"hydrophone","echo_lens");
        lesson(helper,"lab_recovery",AbyssScenes::repair,"echo_lens","hydrophone","bilge_pump");
        lesson(helper,"standby",RestorationScenes::standby,"reserve_flywheel","bilge_pump");
        lesson(helper,"hull_work",RestorationScenes::reinforce,"hull_band","observation_window",
            "iron_plating","ivory_plating","ochre_plating","verdigris_plating","rusted_plating");
        lesson(helper,"lab_recovery",RestorationScenes::charter,"station_charter","echo_lens");
        lesson(helper,"bell_dock",BellScenes::rescue,"breakaway_coupling","bell_ballast","bell_winch");
        lesson(helper,"crew_reels",RestorationScenes::decks,"black_box_reader");
        for(var reel:Bellwake.RECORDS)lesson(helper,"crew_reels",RestorationScenes::decks,reel.getId().getPath());
        for(String id:List.of("reserve_flywheel","hull_band","station_charter","breakaway_coupling","black_box_reader"))wall(helper,id);
        lesson(helper,"heavy_salvage",BellScenes::freight,"recovery_winch","sunken_freight","hadal_alloy","bell_claw","bell_locker");
        lesson(helper,"hollowray",AbyssScenes::silence,"hush_coil","hollowray_spawn_egg","trench_sonar","bell_sonar");
        for(String id:List.of("hydrophone","recovery_winch","hush_coil"))wall(helper,id);
        lesson(helper,"bilge",StationScenes::bilge,"bilge_pump","pressure_gauge","emergency_beacon");
        for(var id:List.of("bilge_pump","pressure_gauge","emergency_beacon"))wall(helper,id);
        lesson(helper,"station",StationScenes::panel,"docking_control_panel");
        lesson(helper,"station",StationScenes::light,"industrial_floodlight");
        lesson(helper,"station",StationScenes::window,"observation_window");
        lesson(helper,"emergency",EmergencyScenes::console,"pressure_console","emergency_light","emergency_beacon","pressure_gauge");
        lesson(helper,"emergency",EmergencyScenes::shutter,"emergency_shutter","observation_window","pressure_console");
        lesson(helper,"emergency",EmergencyScenes::patch,"emergency_repair_kit","observation_window","bilge_pump");
        for(var item:Bellwake.EMERGENCY)wall(helper,item.getId().getPath());
        for(String key:List.of("docking_control_panel","industrial_floodlight","observation_window"))wall(helper,key);
        wall(helper,"crane_girder");
        wall(helper,"dredgeback_call");
        for(var key:List.of("ore_radar","mob_radar","pressure_relay"))wall(helper,"mechanical_"+key);
        for(var piece:Bellwake.PIECES){
            String id=piece.getId().getPath();
            if(!id.equals("breaker_helmet"))wall(helper,"mechanical_"+id);
        }
        for(var plate:Bellwake.PLATING)
            helper.addStoryBoard(plate.getId(),Bellwake.id("compacting"),
                (b,u)->ShipyardScenes.plate(b,u,plate.getId().getPath()),YARD);
        for(var shape:WreckSection.ANGLES)
            helper.addStoryBoard(shape.getId(),Bellwake.id("shipyard"),
                (b,u)->ShipyardScenes.shape(b,u,shape.getId().getPath()),YARD);
    }

    private static void wall(PonderSceneRegistrationHelper<ResourceLocation> helper,String recipe){
        var plan=ShipyardScenes.Wall.read(recipe);
        lesson(helper,plan.layout(),plan::show,plan.output());
    }

    private static void lesson(PonderSceneRegistrationHelper<ResourceLocation> helper,
                               String layout, PonderStoryBoard board, String... items) {
        for (String item : items)
            helper.addStoryBoard(Bellwake.id(item), Bellwake.id(layout), board, DIVING);
    }
}
