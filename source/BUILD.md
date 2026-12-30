# Building Create: Bellwake

These Bash scripts use local, already installed Minecraft Java 1.21.1 client and dedicated server libraries for NeoForge 21.1.269. Use JDK 21 or later with --release 21 support. The library folders need the patched client/server jars and the mapped client SRG jar. Third-party JARs are not redistributed.

From the `source` directory, set `L` to the absolute client libraries directory, `S` to the absolute server libraries directory and `CREATE` to the absolute path of the Create 6.0.10 JAR. Run both commands in the same Bash session.

    source ./setup-env.sh
    bash build.sh

The build writes `build/create-bellwake-1.21.1-1.7.1-beta.5.jar`. It compiles the Java sources and packages the resources. The optional artwork and model generators below are only needed when changing assets.

To use your own NeoForge project, copy src/bellwake under src/main/java and res under src/main/resources, and include Create on both classpaths.

### Dredgeback artwork

Run `python3 dredgeback.py` from the source directory with NumPy and Pillow to regenerate the binary mesh, 1024 × 1024 texture, drill icon and editable Blockbench rest pose. Back up any hand edits first. The generator is the source for the runtime mesh. The Blockbench export embeds its texture and uses the same joints and UVs. DredgeRenderer animates the walk and drill in Java. The player drill shares the gearbox and spindle with the Dredgeback. Joint 10 is its wrist cuff. DrillDrive and DrillArmMixin coordinate the clutch, player arms, sleeves and motor. Eight mono samples in sounds/auger cover seven drill events. Keep them when regenerating suit sounds.

### Wearable suits and their tools

To repackage edited suit geometry, keep the original top-level limb names, pivots, 512 × 512 atlases and unrotated UVs. Save standalone textures alongside the six .bbmodel files. From the project root, use Python 3 and a new destination name for the edited JAR.

    python3 source/repack.py models source/build/create-bellwake-1.21.1-1.7.1-beta.5.jar my-bellwake.jar

The script updates the first-person meshes, wearable meshes and shared textures. Rebuild preview renders and icons separately if you change their appearance.

## Rig notes

The three *_fp.bbmodel files use a right-handed camera coordinate system in sixteenths of a block, with +Y up and −Z forward. The top-level groups mount, carriage, port, starboard, drive, emitter and discharge identify draw passes. Omit unused groups. Keep each group name and bake rotations into the cuboids. The emitter and discharge groups appear during the powered phase. The worn model names Hydrophone, Ram assembly, Outer jaw, Inner jaw and Repair fork identify the corresponding mechanisms. The separate PNG overrides embedded texture edits at packing time.

Mechanism.java defines pivots, easing and lengths. SuitRenderer handles first-person tools and excludes the two tool bones from armor. HeldTools renders the selected mechanism on each player arm using the original limb pivots. Run `java ToolArt.java` to regenerate the three inventory icons. Signals sends the successful tool activation to tracking clients and the user. Animation timing is procedural Java, so the Blockbench files open in their static poses. The optional viewmodels.py source regenerates and overwrites the three *_fp.bbmodel projects from the original models. Run it from source with python3 viewmodels.py ../models only when regenerating the original art.

## Helmet artwork

Run `java -Djava.awt.headless=true ArmorArt.java` to regenerate the twelve 32 × 32 inventory sprites. Run `java -Djava.awt.headless=true LeakArt.java` for the water overlays and leak indicator. VisorLeak draws animated drops at locations on the edge strips from CrackArt. Keep these coordinates aligned when changing the fracture artwork.

Diving.breathe tracks air debt in sixths of a tick. The existing bellwake.breath field counts whole ticks. The bellwake.fraction field holds the remainder. Oxygen.display estimates time at the current leak rate while the gauge and alarms read actual tank contents.

The frame, air, lamp and depth PNGs under res/assets/bellwake/textures/gui/helmet are ready for build.sh. The optional command java -Djava.awt.headless=true HelmetArt.java regenerates the frames, air gauges and depth atlas. Run java -Djava.awt.headless=true CrackArt.java to regenerate the six visor stages in cracks.png. Each stage occupies two 256 × 432 edge strips. Pressure.java supplies the shared gauge and damage thresholds. The frame is 640 × 360 with 136 × 100 corner slices and a clear center. Each air atlas contains 101 states in row order starting with empty. Each cell is 208 × 76, nine columns across. Helmet.java handles layout, Visor.java draws before the vanilla HUD and Oxygen.java reads synchronized Create data.

## Audio

Dredgeback uses seven positional mono Vorbis files in `res/assets/bellwake/sounds/dredgeback`. The four original Sound recordings were edited and layered with procedural metal, air and gear effects. Keep the packaged clips and the `dredgeback.` entries in sounds.json. The sound manifest and DiveAudio use matching distances. The drill clip is 0.8 seconds at pitch 1, matching the 16-tick windup. Two regulator breaths and three boot impacts vary between cycles.

The JAR uses the ready-to-play mono Vorbis files in res/assets/bellwake/sounds/gear. No external audio program is required to build or run the mod. The optional python3 design.py command regenerates the original procedural sounds, event manifest, subtitle entries and audio preview. Use python3 landing.py to regenerate the three metal landing sounds. Run the scripts from source/ only if you want to overwrite the bundled sound assets. It needs NumPy and libsndfile with Ogg Vorbis and MP3 support.

The four emergency pack effects in res/assets/bellwake/sounds/rescue are edited mono Vorbis clips from original Sound recordings. The blocked warning is a private Players notification. Keep these files when regenerating the procedural suit audio. The server sends the deployment and surface events. AscentSound.java follows the existing Lift messages on the client to play one moving loop per active diver.

The pressure cues in res/assets/bellwake/sounds/pressure are mono Vorbis assets edited from original Sound recordings. DepthAlarm.java uses the visor’s Pressure.near() and Pressure.over() rules. HelmetAudio.java plays these locally, with independent state for the oxygen alarm. SuitStrain.java uses the same Pressure reading to schedule three variants of pressure.creak with suit-specific pitch. The recordings combine flexing plates and metal fasteners. The sound generator preserves all pressure events.

The six glass sounds are edited and layered from an original Sound recording. Pressure.java calls DiveAudio.crack for the wearer only when HelmetWorkshop.strain records a higher damage stage. The server sends one Players notification for the new stage. The filenames glass_1.ogg through glass_6.ogg match the stages in the visor atlas. Keep their event IDs under pressure.glass_1 through pressure.glass_6 when replacing audio.

LeakAudio.java schedules wearer-only leaks from the synchronized crack stage. The events pressure.drip, pressure.trickle and pressure.spray each use three edited mono Vorbis samples from an original Sound recording. The scheduler leaves the beginning of each alarm clear. HelmetAudio.java stops the last clip when the wearer surfaces, repairs the lens or disconnects the suit.

DiveAudio.java registers the events and sends nearby tool and step sounds. HelmetAudio.java plays private sound instances on the client. Regulator.java schedules them using Oxygen.read. Use the existing event names when making a resource pack.

## Particle effects

The build uses the packaged PNGs and particle manifests under res/assets/bellwake. Run java BubbleArt.java and java SiltArt.java from source/ only if you want to replace those sprites with regenerated originals.

Respiration.java synchronizes bubble bursts with the regulator. Signals.java sends tracking clients the start of each exhale and any early cancellation on protocol version 7. Exhaust.java places the vents in the head frame. ExhaleParticle.java handles buoyancy, current and lifetime. DiveAudio.java shares the footstep timing with Sediment.java, which checks boot contact and sends a color particle packet. SiltParticle.java handles expansion, settling and fade.

## Helmet lights

Headlamps.java stores the server-authorized switch on the helmet using vanilla item custom data. Clients receive changes through the normal equipment synchronization. Signals.java accepts the switch press on protocol version 7. The wearer must have a Bellwake helmet equipped. The helmet model uses the prefix `Lamp lens / ` on the emissive head cubes. Keep those names when repacking. LampArt.java can regenerate both switch icons.

LampRenderer.java selects up to four nearby lit helmets on the client tick. Beam.java samples each suit’s original cone with a four-block working light, a longer center ray and eight softer peripheral rays. The old reach and angle settings shape the samples. Minecraft determines the final spread. LampLight keeps the brightest contribution to each cell in the viewed world’s block-light engine. LampEmissionMixin preserves brighter vanilla sources. LampSectionMixin handles replacement light data from the server, withdrawing and restoring the sources across section borders. Both hooks are client entries in bellwake.inspection.json. The integrated server uses a separate engine with no helmet sources. No lamp shader or temporary world blocks are needed.

## Metal wrecks

New wrecks use `salvage_tug.nbt`, `ocean_liner_waterline.nbt`, `survey_submarine.nbt`, `cable_layer.nbt` and `paddle_steamer.nbt` in `res/data/bellwake/structure/large`. The adjacent `ocean_liner.nbt` belongs to 1.5.2. Keep it and both templates one level above so saved starts can finish placing their original hulls. Wrecks generate after seagrass, letting explicit water keep relays and walkways clear.

The five GLBs in `../models/fleet/` are the source shells. Keep the prototype `tug.glb` intact. To regenerate the other four GLBs after editing their geometry, run `python3 ships/fleet.py`. The generators require Python 3 with NumPy and Pillow. For a regular build the generated resources are already present. To recompile the five models and rooms, run these commands from `source/`.

    python3 ships/ship.py
    bash build.sh

`ships/shell.py` reads the indexed triangles, excluding the tug’s placeholder deck. It cuts access shafts and splits each surface at block boundaries, interpolating texture coordinates. The GLBs share one texture strip. The compiler rearranges it into a square atlas. In template coordinates X runs across the beam, Y rises from the keel and Z runs aft from the bow. `ships/rooms.py` places playable interiors, explicit water and loot. Shell cells take priority over the inboard fittings. The generator rejects overlap with a chest, trapdoor or relay.

Keep the templates, blockstates, fleet tag, texture, collision bounds and mesh data together. `FleetHull` groups 64 pieces per registry entry, with four horizontal rotations and water in each cell. Each cell has one collision box rounded outward to eighths of a block. `FleetModel` builds double-sided textured faces for the chunk renderer. No ticking entities are needed. Keep existing mesh indices stable when updating a public build. The previous `WreckSection` and `WreckModel` files and their assets remain for earlier saves.

Seabed.java uses The Long Descent’s ocean sampler when enabled. MetalWreck.java fits the bounding box to a sampled seabed and checks nearby vanilla placement grids before accepting a site. Structure IDs, biome filters and placement spacing are under `res/data/bellwake/worldgen`. Loot weights and book text live in `res/data/bellwake/loot_table/chests`. The `bellwake:wrecks` tag includes all five vessels and both vanilla shipwreck types. To regenerate the five hull textures from their original palettes, run `java PlatingArt.java`.

Ship relays use `bellwake:pressure_relay[indicator=false,lit=false]`. The existing `lit` flag is the redstone contact. The `indicator` flag controls the model and light emission independently, defaulting to true on player-placed relays. Wrecks use false so that operating a hatch cannot illuminate the room.

## Deep water under a hull

NeoForge loads `bellwake.mixins.json` only when the `descent` mod is present. Include the `bellwake/mixin` package when compiling in another project. The optional hook in `DiveColumnMixin` handles a covered water column after The Long Descent rejects its direct path to the surface. `WreckWater` checks for a cluster of at least three blocks tagged `bellwake:hull_plating` within five blocks of the first obstruction, then checks the ocean above. It reads loaded chunks only. A player-built submerged structure using the same plates can also qualify. The hook leaves fog, brightness, effects and fade timing to The Long Descent.

## Pressure plates and modules

Recipes and recipe-book unlocks live under res/data/bellwake/recipe and res/data/bellwake/advancement/recipes. Create compacts two iron sheets and a brass sheet in a basin, then a deployer can apply a sturdy sheet. Regenerate the two inventory icons with python3 plate_art.py. Run python3 rescue_model.py to rebuild the ascent module models, atlas and blockstate variants. Both scripts use Pillow. Run java ModuleArt.java to regenerate the inspection icon. The packaged resources are sufficient for a normal build.

RescueTank extends Create’s BacktankBlock. Bellwake registers its block with the Create backtank block entity, and Ascent spends its independent reserve on the server. Signals uses protocol 7 for the key request and deployed state. HeldTools draws the active pack on the player. A successful ascent ends in a single vertical impulse of 1.45 blocks per tick when four blocks above the standing diver are clear. Gravity and drag take over immediately. Use matching mod versions on client and server.

The bellwake.inspection.json configuration includes DeepPlantsMixin for natural kelp and seagrass generation and InspectionLightMixin for the Creative wearer. The optional InspectionFadeMixin in bellwake.mixins.json handles The Long Descent’s fade while inspecting. OceanAudio and AmbientClock use the four prebuilt mono Vorbis cues in res/assets/bellwake/sounds/ambient. These edited Sound effects ship separately from the procedural gear sounds and do not need regeneration.

### Create compatibility

The emergency module supplies a live stress lookup in Create’s BlockStressValues.IMPACTS registry. It follows the server’s copper_backtank setting. The normal backtank block entity supplies comparator updates. Inventory backtanks and a compatible offhand source are returned as the original stacks so tools share breathing air. An add-on item must be in the Create pressurized_air_sources tag and have the BACKTANK_AIR component to connect this way. The emergency module is excluded.

## Industrial Diving

HelmetWorkshop subscribes to the Create Deployer recipe search event at runtime. It creates a result from a copy of the input stack, so there is no hardcoded armor replacement. The search priority is lower than Create's normal recipe and sequenced assembly choices. GogglesItem.addIsWearingPredicate exposes the upgrade to Create without changing helmet IDs. Both the goggles flag and the visor crack stage use the vanilla custom data component. Applying Pressure-Resistant Glass to a cracked helmet clears only the crack stage. A tooltip identifies fitted helmets, including helmets synchronized to tracking clients.

## Manufacturing

The manufacturing recipes are data files under res/data/bellwake/recipe. The two incomplete items extend Create’s SequencedAssemblyItem for its progress bar and step tracking. Keep their IDs and the step order stable for worlds with assemblies in transit. Only finished components are listed in the Creative tab. The two assembly lines replace their former workbench recipes, so neither has a vanilla recipe-book advancement.

The component icons ship in res/assets/bellwake/textures/item. Run python3 component_art.py from source/ using Pillow to regenerate the six 32 × 32 sprites.

## Create Ponder

The client registers BellwakePonder through FMLClientSetupEvent. Create 6.0.10 bundles Ponder 1.0.82 and the existing setup script extracts the embedded libraries. Keep them on the compile classpath. WorkshopScenes, DiveScenes, SuitScenes, ToolScenes, SurveyScenes and RelayScene use the Create scene builder to animate the equipment. The original Bellwake resource namespace remains in use throughout.

The 25 schematic files for 29 lessons are packaged under res/assets/bellwake/ponder. Run python3 ponder.py from source/ to regenerate them using the shared NBT encoder in ships/ship.py. The English lesson text lives in res/assets/bellwake/lang/en_us.json. When captions or their order change, regenerate the bellwake.ponder entries with Ponder’s language provider and check the matching item links in the index.

## Suit radar

Run `java -Djava.awt.headless=true RadarArt.java` from source to regenerate the two item sprites and the visor atlas. RadarModule stores switch settings on each stack. Protocol 7 adds a channel selector and a bounded ore packet. OreRadar surveys only loaded server chunks. RadarDisplay uses the client's tracked mobs and draws the scope in Helmet's virtual pixels. Both client and server must use the same beta.


RadarAudio prioritizes new threats, then ore and ordinary mobs. HelmetAudio suppresses contact tones while oxygen or pressure warnings are active. Five radar samples and the drill ore strike and stall were cut, pitched and mixed from an original Sound effects recording. The Ogg files and subtitles ship with the mod. SurveyScenes reuses the visor atlas and plays short samples only on the visible Ponder page.

The four mechanical tool recipes use the mechanical_ prefix. Keep the patterns aligned with WorkshopScenes.ToolPlan. Run python3 ponder.py after changing a pattern so the crafter positions in each scene match the recipe.
