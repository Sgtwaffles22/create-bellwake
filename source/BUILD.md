# Building Create: Bellwake

These Bash scripts use local, already installed Minecraft Java 1.21.1 client and dedicated server libraries for NeoForge 21.1.269. Use JDK 21 or later with --release 21 support. The library folders need the patched client/server jars and the mapped client SRG jar. Third-party JARs are not redistributed.

Export `TERRA_API` as the absolute path to the Terra Profunda 7.1.1 JAR for compilation only. Keep it out of the Bellwake JAR. For a release build, point `DH_API` at Distant Horizons 3.5.0 for 1.21.1. The build also looks beside the Create JAR. Without it the build skips the optional render hooks in `optional/horizons`. They suppress distant terrain only in the dry camera ocean fog pass. Distant Horizons remains optional at runtime.

From the `source` directory, set `L` to the absolute client libraries directory, `S` to the absolute server libraries directory and `CREATE` to the absolute path of the Create 6.0.10 JAR. Run both commands in the same Bash session.

    source ./setup-env.sh
    bash build.sh

The build writes `build/create-bellwake-1.21.1-13.16.Beta.1.jar`. It compiles the Java sources and packages the resources. The optional artwork and model generators below are only needed when changing assets.

To use your own NeoForge project, copy src/bellwake under src/main/java and res under src/main/resources, and include Create on both classpaths. Add Terra Profunda 7.1.1 to the compile classpath.

## 13.16.Beta.1 checks

Use the build above for client and server. BellGuide reads the effective bindings, while BellEquipment validates the seat, drive, inventory and operator. Use the existing equipment packet for both the buttons and keys. BellRig traces the same vertical column for the claw and sonar. Only the server moves items.

Run the Check server probe with AbyssCheck. Exercise a stopped and moving pickup, a case removed after launch, the upper stop with the crane swung out, the park stroke, a full locker, a restart and lost rotation. A station collar, a suspended claw and a raised bell over water must never unload freight. Keep the two legacy registry aliases for old saves. The block and item use the existing iron plating entry.

On a disposable client, right-click the winch, fit the modules, board and check the 320 × 240 scaled layout. Try the keyboard and an extra mouse button. Confirm a disabled binding disappears and the matching control stays clickable. Ping the case, press Comma while descending, raise with V and use Semicolon after delivery. Repeat with Iris and a LabPBR pack.

Compare the two packaged versions by block position. This reads the gzip NBT templates and their palettes, checks the station changes, and rejects retired IDs in models, recipes and lessons. The [previous public JAR](https://github.com/Sgtwaffles22/create-bellwake/releases/download/13.15.Beta/create-bellwake-1.21.1-13.15.Beta.jar) and the intermediate 13.16.Beta build have the same station templates.

    python3 -B tests/station_patch.py /path/to/create-bellwake-1.21.1-13.15.Beta.jar build/create-bellwake-1.21.1-13.16.Beta.1.jar

### Optional pilot test

Use a separate, empty client profile with default English controls. The test creates a flat world called Bench, pilots the bell, changes key bindings, captures 17 screenshots in the working directory and exits. It requires an explicit JVM switch and refuses to start with existing saves. Keep this test helper out of the release and away from normal profiles.

    mkdir -p build/pilot-check
    javac -proc:none --release 21 -cp "build/create-bellwake-1.21.1-13.16.Beta.1.jar:$CP" -d build/pilot-check tests/pilot/Preview.java
    jar --create --file build/bellwake-pilot-test.jar -C build/pilot-check . -C tests/pilot META-INF

For this check only, add the test helper alongside the release JAR and Create in the disposable client. Disable onboarding and use a 1280 × 720 window at GUI scale 2 or a 960 × 720 window at scale 3. Set the JVM argument `-Dbelltest.pilot=true`. Look for `VISUAL PASS`, the locker count and the dockside checks in the console. Launch each run with a fresh game directory and a separate working directory. The full [test report](../docs/tests-13.16.Beta.1.txt) describes the shader setup and limitations.

## 13.16.Beta material maps

All ready-to-use PNGs are under `res/assets/bellwake/textures`. Java builds package them without running Python or requiring Iris, Sodium or a shader pack. Python 3.11 or later, NumPy and Pillow are for authors and tests only. Run these commands in `source`, beside the supplied `../models` directory.

    python3 -B labpbr.py --check
    python3 -B labpbr.py --jar build/create-bellwake-1.21.1-13.16.Beta.1.jar
    python3 -B tests/labpbr_check.py build/create-bellwake-1.21.1-13.16.Beta.1.jar

The first two commands are read-only. The last command also repacks suits into a temporary copy and checks the results. An optional second JAR argument compares the 13.16 build with the original 13.15.Beta release, checking every old entry and the exact set of additions.

After changing the base artwork, regenerate geometry and color textures first. Run `python3 -B labpbr.py` last to write only the paired `_n.png` and `_s.png` maps, then rebuild and verify. Keep new materials in the corresponding module under `materials/`. The generator rejects missing recipes, orphan names and unexpected UV layouts. Keep all three PNGs in a set at the original resolution. GUI and particle sheets are separate render passes. Textures from Minecraft and Create stay with their respective owners.

- `core.py` encodes [LabPBR 1.3](https://shaderlabs.org/wiki/LabPBR_Material_Standard). Normal RG uses DirectX Y−, blue stores ambient occlusion and alpha stays 255 to avoid parallax across atlas edges. Specular RGBA stores smoothness, linear F0 or a conductor code, porosity or subsurface scattering, and emission. Unlit pixels have zero emission. A data map's alpha is independent of the color sprite’s transparency.
- `bell.py` reconstructs the cabin UVs and checks all nine finishes. `doors.py` reads the moving part tables and their padded face rectangles. `entities.py` binds both suit meshes to the shared atlas and checks creature face flags. A shared lamp UV stays non-emissive whenever a switch can darken it.
- `station.py` reuses hull data at the original ship atlas offsets and handles station equipment. `items.py` assigns materials by sprite family. A bright highlight on an unpowered item stays unlit.
- `res/assets/minecraft/atlases/blocks.json` filters only Bellwake block and item IDs ending in `_n` or `_s` from the regular color atlas. Retain both regex anchors. Minecraft also searches for matches within a resource name. The shader loader can still resolve these PNGs by full path.
- Test rendering in an isolated 1.21.1 profile with Create first, then in another profile with Iris, Sodium and a LabPBR shader. Check the log for missing Bellwake sprites, compare the same camera at the same time of day and test powered as well as idle parts. See [13.16.Beta checks](../docs/tests-13.16.Beta.txt) for the tested setup.

### Dredgeback artwork

Run `python3 dredgeback.py` from the source directory with NumPy and Pillow to regenerate the binary mesh, 1024 × 1024 texture, drill icon and editable Blockbench rest pose. Back up any hand edits first. The generator is the source for the runtime mesh. The Blockbench export embeds its texture and uses the same joints and UVs. DredgeRenderer animates the walk and drill in Java. The player drill shares the gearbox and spindle with the Dredgeback. Joint 10 is its wrist cuff. DrillDrive and DrillArmMixin coordinate the clutch, player arms, sleeves and motor. Eight mono samples in sounds/auger cover seven drill events. Keep them when regenerating suit sounds.

### Wearable suits and their tools

To repackage edited suit geometry, keep the original top-level limb names, pivots, 512 × 512 atlases and unrotated UVs. Save standalone textures alongside the six .bbmodel files. From the project root, use Python 3 and a new destination name for the edited JAR.

    python3 source/repack.py models source/build/create-bellwake-1.21.1-13.16.Beta.1.jar my-bellwake.jar

The script updates the first-person meshes, wearable meshes and shared textures. It regenerates matching armor maps when the input JAR includes them. This uses NumPy and Pillow. Legacy JARs without maps keep the older repack path. Rebuild preview renders and icons separately if you change their appearance.

## Rig notes

The three *_fp.bbmodel files use a right-handed camera coordinate system in sixteenths of a block, with +Y up and −Z forward. The top-level groups mount, carriage, port, starboard, drive, emitter, discharge and glove identify draw passes. Keep the wrist, sleeve, thumb and fingers in glove, separate from the tool mount. The renderer can then draw them from the equipped suit’s atlas. Omit unused groups. Keep each group name and bake rotations into the cuboids. The emitter and discharge groups appear during the powered phase. The worn model names Hydrophone, Ram assembly, Outer jaw, Inner jaw and Repair fork identify the corresponding mechanisms. The separate PNG overrides embedded texture edits at packing time.

Mechanism.java defines pivots, easing and lengths. SuitRenderer draws the wearable arm bones during RenderArmEvent, handles first-person tools and excludes the two tool bones from armor. HeldTools renders the selected mechanism on each player arm using the original limb pivots. Run `java ToolArt.java` to regenerate the three inventory icons. Signals sends the successful tool activation to tracking clients and the user. Animation timing is procedural Java, so the Blockbench files open in their static poses. The optional viewmodels.py source regenerates and overwrites the three *_fp.bbmodel projects from the original models. Run it from source with python3 viewmodels.py ../models only when regenerating the original art.

## Helmet artwork

Run `java -Djava.awt.headless=true ArmorArt.java` to regenerate the twelve 32 × 32 inventory sprites. Run `java -Djava.awt.headless=true LeakArt.java` for the water overlays and leak indicator. VisorLeak draws animated drops at locations on the edge strips from CrackArt. Keep these coordinates aligned when changing the fracture artwork.

Diving.breathe tracks air debt in sixths of a tick. The existing bellwake.breath field counts whole ticks. The bellwake.fraction field holds the remainder. Oxygen.display estimates time at the current leak rate while the gauge and alarms read actual tank contents.

The frame, air, lamp and depth PNGs under res/assets/bellwake/textures/gui/helmet are ready for build.sh. The optional command java -Djava.awt.headless=true HelmetArt.java regenerates the frames, air gauges, depth atlas and radar console. Run java -Djava.awt.headless=true CrackArt.java to regenerate the six visor stages in cracks.png. Each stage occupies two 256 × 432 edge strips. Pressure.java supplies the shared gauge and damage thresholds. The frame is 640 × 360 with 136 × 100 corner slices and a clear center. Each air atlas contains 101 states in row order starting with empty. Each cell is 192 × 68, nine columns across. Depth cells are 192 × 44 with eight columns and three rows per suit. Helmet.java handles layout. Visor.java draws above camera overlays and below the crosshair. Oxygen.java reads synchronized Create data.

After building, run this offline layout check from the source folder.

    JAR=build/create-bellwake-1.21.1-13.16.Beta.1.jar
    javac -proc:none --release 21 -cp "$JAR:$CP" -d build/check tests/VisorCheck.java
    java -Djava.awt.headless=true -cp "build/check:$JAR:$CP" bellwake.VisorCheck

## Audio

Compile `tests/SoundCheck.java` into an isolated client test mod with the Bellwake JAR on the classpath. Use a disposable English singleplayer profile with default sound levels and an OpenAL null or wave output device. The test plays concurrent looping probes and changes the profile's sliders. After the player has spawned and the loading screen closes, call `new suitcheckmod.SoundCheck()` once and run its `tick(Minecraft.getInstance())` on each `ClientTickEvent.Post` until it returns true. The check reads OpenAL gain and playback state on the audio thread for every registered Bellwake event through pause, group changes, master mute, unmute and reset. It tries fresh one-shots at zero and changes Weather during a Bellwake mute. A vanilla underwater stream and a Create whistle sharing the Dredgeback Call’s sound file serve as controls. The test helper stays outside the release JAR.

For a live test, mute Black boxes before using a recording on the reader. Turn the slider up after the reel starts. The voice should pick up at the current point in the recording. Repeat with Emergency lift, Pneumatic Drill, Diving bell and Ocean ambience during ascent, drilling, winch travel and deep-water ambience. Change Minecraft’s Weather slider while each group is muted. Each source should resume at the chosen level and stop normally when its activity ends. ContinuousSound lets these five sources tick silently when muted in Bellwake. Minecraft’s own master and category mutes retain their normal behavior.

The craftable Dredgeback Call references Create’s existing low steam whistle at 0.72 pitch over 24 blocks. Its item texture is included. To redraw it, run `java -Djava.awt.headless=true CallArt.java` from this directory.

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

The five block layouts are in `ships/tug.py`, `ships/liner.py`, `ships/survey.py`, `ships/cable.py` and `ships/paddle.py`. The generator sets X across the beam, Y above the keel and Z aft from the bow. `ships/angles.py` clears the swim entrances, adds the tug markings and the steamer loading door and replaces exposed plating with individual slopes, overhangs and corners. The half breadth, rake and transverse section for each hull are in `ships/lines.py`. The same planes determine which cells belong to the hull and how each cell is trimmed. `ships/fairing.py` reuses the standard profiles wherever possible. It clips the remaining junctions inside individual blocks and generates tiled faces, inward planes and the original edges in wreck_sections.json. HullShape uses these planes for ray clipping, draws only the true edges and builds a shared 1/32-block collision grid per profile and rotation. The grid assumes all sloping cuts share an inward octant. Keep that constraint when adding profiles. The `wreck_joint_` entries use their parent plating for salvage and have no separate item.

The deck pass in `ships/topsides.py` fits the superstructures after hull fairing, using the same angled blocks and preserving the footprint, height and loot positions of each ship. The offline preview renders simplify vanilla blocks and lighting.

Next, `ships/curved.py` clips arcs at block boundaries and builds the physical planes and selection edges from the same profile. `ships/cabins.py` places waterlogged salvage fittings. The `precise_parts` function in `ships/sections.py` derives collision boxes, convex solids and outline edges from the same model parts for `HullShape`. Neither pass adds a ticking entity or light source. Run `ships/ship.py` with all five templates to regenerate models, collision data and block tags together. Preserve the registration manifest and the generated resources for older saves.

The generator exports eight city command templates and splits the full build into chunk templates under `data/bellwake/structure/city/tiles`. Regenerate these together. The station axis is at (8, 8) in the start chunk. Tile (i, j) begins at (16i − 8, 1, 16j − 8) relative to that axis and seabed. Resolve connected states against the full layout before slicing.

Natural city generation is paused. The default build packages `res/` only. Keep the city structure type, structure definition, piece codec, blocks and templates registered so saved starts and existing builds remain readable. The active structure set is `metal_wrecks`. For a default build check that neither ocean preset has a placement set for `bellwake:city` and that the five wrecks still generate.

To resume the city, restore the archived `optional/city/data/` tree into `res/data/` and rebuild. This restores the placement set and the three original wreck journals. The city instructions are in `optional/city/guide.md`. With the placement set restored, run these city checks on fresh test worlds.

`SunkenCity.java` uses one persisted piece for `bellwake:city`. The restored `cities` structure set chooses candidates independently of shipwrecks. Check both `minecraft:normal` and `terra:hadal` with structures enabled using `/locate structure bellwake:city`. Verify the thirteen loot chests, the submerged roof and the drive across chunk borders. Use the local seabed sampler for Hadal placement, never a fixed Y or neighboring chunk loads.

`ships/city.py` builds South Gate. `ships/north_line.py` adds the Glasshouse, the Flats and the joining tubes. The full city and the north line have a common origin at (-86, 1, -74). The full city also overlays the mechanical drive and clock from `ships/vault.py`. The separate clockworks upgrade begins at (-72, 2, -16). Keep the desk, clock, valve and bearing offsets in sync with `ChimeRegister.java`. The three registers store their own progress. The rest of the drive runs on Create kinetics. The test layout assumes an unrotated placement. The truss and drum profiles in `ships/profiles.py` are split into waterlogged cells before registration. Run `python3 ships/verify_fittings.py` after generation to check the dive routes, both hatches, the shutter channel, shaft runs, vault clearance and model clearances.

A normal build uses the checked-in resources. To regenerate the block-built wrecks from this directory, run

    python3 ships/ship.py
    bash build.sh

Every angled plate has an item model, block model, stonecutting recipe and loot table. `WreckSection` registers the 100 placeable blocks with the `wreck_angle_` prefix. The blockstate carries horizontal facing and waterlogging. Keep the existing section IDs in the manifest when generating new assets. The renderer bakes the local faces through `WreckModel` with normal chunk lighting.

The original source GLBs under `../models/fleet/`, the `FleetHull` registry and the `FleetModel` renderer support earlier saves. New ships do not use these models. To rebuild legacy texture coordinates and fill rail and funnel seams, run `python3 ships/tiling.py` with NumPy and Pillow. Keep the original GLBs and the Beta 5 collision bounds unchanged to preserve existing state indices.

Seabed.java uses Terra’s ocean sampler when enabled. MetalWreck.java fits the bounding box to a sampled seabed and checks nearby vanilla placement grids before accepting a site. Structure IDs, biome filters and placement spacing are under `res/data/bellwake/worldgen`. Loot weights and book text live in `res/data/bellwake/loot_table/chests`. The `bellwake:wrecks` tag includes all five vessels and both vanilla shipwreck types. To regenerate the five hull textures from their original palettes, run `java PlatingArt.java`.

Ship relays use `bellwake:pressure_relay[indicator=false,lit=false]`. The existing `lit` flag is the redstone contact. The `indicator` flag controls the model and light emission independently, defaulting to true on player-placed relays. Wrecks use false so that operating a hatch cannot illuminate the room.

## Deep water under a hull

Terra Core v1 in Terra 7.1.1 supplies the floor predictor and client dive event. TerraClientSetup registers TerraDive only after v1 detection. LegacyDivePlugin enables the historical hooks only on pre-API installations, including Terra 7.0.0 and the older descent namespace. `WreckWater` checks for a cluster of at least three blocks tagged `bellwake:hull_plating` within five blocks of the first obstruction, then checks the ocean above. It reads loaded chunks only. A player-built submerged structure using the same plates can also qualify. The hook leaves fog, brightness, effects and fade timing to Terra.

## Pressure plates and modules

Recipes and recipe-book unlocks live under res/data/bellwake/recipe and res/data/bellwake/advancement/recipes. Create compacts two iron sheets and a brass sheet in a basin, then a deployer can apply a sturdy sheet. Regenerate the two inventory icons with python3 plate_art.py. Run python3 rescue_model.py to rebuild the ascent module models, atlas and blockstate variants. Both scripts use Pillow. Run java ModuleArt.java to regenerate the inspection icon. The packaged resources are sufficient for a normal build.

RescueTank extends Create’s BacktankBlock. Bellwake registers its block with the Create backtank block entity, and Ascent spends its independent reserve on the server. Signals uses protocol 7 for the key request and deployed state. HeldTools draws the active pack on the player. A successful ascent ends in a single vertical impulse of 1.45 blocks per tick when four blocks above the standing diver are clear. Gravity and drag take over immediately. Use matching mod versions on client and server.

The bellwake.inspection.json configuration includes DeepPlantsMixin for natural kelp and seagrass generation and InspectionLightMixin for the Creative wearer. TerraDive uses the public event to suppress only the depth fade while inspecting. The older InspectionFadeMixin is limited to pre-API installations. OceanAudio and AmbientClock use the four prebuilt mono Vorbis cues in res/assets/bellwake/sounds/ambient. These edited Sound effects ship separately from the procedural gear sounds and do not need regeneration.

### Create compatibility

The emergency module supplies a live stress lookup in Create’s BlockStressValues.IMPACTS registry. It follows the server’s copper_backtank setting. The normal backtank block entity supplies comparator updates. Inventory backtanks and a compatible offhand source are returned as the original stacks so tools share breathing air. An add-on item must be in the Create pressurized_air_sources tag and have the BACKTANK_AIR component to connect this way. The emergency module is excluded.

## Industrial Diving

HelmetWorkshop subscribes to the Create Deployer recipe search event at runtime. It creates a result from a copy of the input stack, so there is no hardcoded armor replacement. The search priority is lower than Create's normal recipe and sequenced assembly choices. GogglesItem.addIsWearingPredicate exposes the upgrade to Create without changing helmet IDs. Both the goggles flag and the visor crack stage use the vanilla custom data component. Applying Pressure-Resistant Glass to a cracked helmet clears only the crack stage. A tooltip identifies fitted helmets, including helmets synchronized to tracking clients.

## Manufacturing

The manufacturing recipes are data files under res/data/bellwake/recipe. The two incomplete items extend Create’s SequencedAssemblyItem for its progress bar and step tracking. Keep their IDs and the step order stable for worlds with assemblies in transit. Only finished components are listed in the Creative tab. The two assembly lines replace their former workbench recipes, so neither has a vanilla recipe-book advancement.

The component icons ship in res/assets/bellwake/textures/item. Run python3 component_art.py from source/ using Pillow to regenerate the six 32 × 32 sprites.

## Pressure doors

Run `python3 bulkheads.py` in source/ to rebuild the four door meshes, item models, Airlock Drain, tags, loot tables and five Mechanical Crafter recipes. The generator calls cargo_finish.py to create a texture atlas per door in `textures/entity/<id>.png` and a matching `models/<id>.uv` table. Regenerate both together after changing the mesh. BulkheadRenderer animates the local mesh joints. Bulkhead.Drive owns placement, power and travel. LockDrain.Pit exchanges water through the downward NeoForge fluid capability. PressureScenes uses the five demo schematics generated by ponder.py.

Run `python3 tests/door_mesh.py` to check the four door models for coplanar faces, blocked windows, hatch perimeter gaps, texture scale and atlas padding. Run `python3 tests/cargo_mesh.py` to check the solid Cargo Gate leaves, center seam, gear sweep, open clearance, texture scale and atlas padding.

The isolated server fixture in tests/PressureRigCheck.java takes a disposable GameTestServer overworld. Call PressureRigCheck.run(level) on the server thread with Create and Bellwake present. It changes time and replaces blocks around (71,191,71). Only use a throwaway test level.

## Dock equipment

Run `python3 yard.py` from source/ after generating the regular Swing Crane. It generates the dock models, boom mesh, three layouts, recipes, drops and tags. The telescopic mesh uses joint 0 at the pivot, joint 1 at half travel and joint 2 at the sheave. The bell and Ponder both use Drive.offset for their path. The client renderer follows the interpolated cabin. Run `python3 tests/yard.py` to check model references and rail travel.

## Create Ponder

In a headless Ponder harness without a Minecraft camera, set `enableAmbientSounds = false` in the test profile’s `[client.sound]` section of `config/create-client.toml`. Create's saw sound queries the camera as it ticks. Leave the normal settings in place for in-game tests, including the separate [audio checks](#audio).

The client test helper in tests/PonderCheck.java accepts a compiled scene. Call frame after each tick and finish after the final tick. It checks visible sections for duplicate non-air blocks, colocated duplicate actors, extra cabins, sudden bell jumps and both crane return paths. It targets the section field in Ponder 1.0.82 and is excluded from the mod JAR.

Run `python3 workshop_recipes.py` from source/ to regenerate the dedicated Mechanical Crafter, press and saw recipes. The script reads the crafting table and stonecutter recipes. ShipyardScenes reads the bundled crafter patterns to animate each row. BellScenes uses the diving bell entity in a Ponder level.

SoundMix registers the per-player client config. SoundPanel adds the pause button and sliders. BellSoundMixin scales AbstractSoundInstance volume only for the bellwake namespace. Keep the warning IDs ahead of the general group matches. SoundEngineMixin refreshes affected live channels on the next sound tick, including while paused. Vanilla samples one-shot volumes at playback start. Use the engine's own calculation once per change so category settings still apply, and set a muted channel's gain to zero so the same clip can resume at its current position.

The Emergency Beacon plays station.pressure (Dive Alarm) for exposed cracks, trapped water and drills, or station.breach (Emergency Evacuation) for an open hull. Both mono 48 kHz Vorbis files are single cycles from the selected Sound edits. The pump checks every five ticks and shares a 60-tick interval between cues. Keep these events separate from bell.warning, the low-air alert.

The client registers BellwakePonder through FMLClientSetupEvent. Create 6.0.10 bundles Ponder 1.0.82 and the existing setup script extracts the embedded libraries. Keep them on the compile classpath. WorkshopScenes, DiveScenes, SuitScenes, ToolScenes, SurveyScenes and RelayScene use the Create scene builder to animate the equipment. The original Bellwake resource namespace remains in use throughout.

The 50 schematic files for 232 lessons are packaged under res/assets/bellwake/ponder. Use ponder.py for the original layouts. Feature generators such as crane.py, swing.py, station.py and yard.py supply their own layouts. The English lesson text lives in res/assets/bellwake/lang/en_us.json. When captions or their order change, regenerate the bellwake.ponder entries with Ponder’s language provider and check the matching item links in the index.

## Suit radar

Run `java -Djava.awt.headless=true RadarArt.java` from source to regenerate the two item sprites and the visor atlas. RadarModule stores switch settings on each stack. Protocol 7 adds a channel selector and a bounded ore packet. OreRadar surveys only loaded server chunks. RadarDisplay uses the client's tracked mobs and draws the scope in Helmet's virtual pixels. Both client and server must use the same beta.


RadarAudio prioritizes new threats, then ore and ordinary mobs. HelmetAudio suppresses contact tones while oxygen or pressure warnings are active. Five radar samples and the drill ore strike and stall were cut, pitched and mixed from an original Sound effects recording. The Ogg files and subtitles ship with the mod. SurveyScenes reuses the visor atlas and plays short samples only on the visible Ponder page.

The four mechanical tool recipes use the mechanical_ prefix. Keep the patterns aligned with WorkshopScenes.ToolPlan. Run python3 ponder.py after changing a pattern so the crafter positions in each scene match the recipe.

### District interiors and locks

`ships/districts.py` decorates both halves of the city and emits a standalone upgrade at (−77, 5, −70). The original gates, pump route and archive use the same coordinates as before. Every sign must have backing and use the shared station coordinates when the template is tiled.

`ClaimDesk.java` reads a rising edge from the bell directly above the desk. Its state stores the role, bell position, recital progress and solved flag. The fare desk reads three Create analog levers. Keep their ceiling pockets sealed on the sides so flowing water cannot wash them away. The governor reads kinetic speed at each cog, and the nursery reads water in the two tanks. The music school takes input from three separate bell bases. Each success turns a valve through 90 degrees. Leave space for the two chassis over the lid to move.

Run `python3 ships/verify_fittings.py` after `python3 ships/ship.py`. On a live server check that all four chests start blocked, a wrong key resets the recital, both hand pumps transfer the bucket, and the doors physically release the loot. Then complete the clock sequence independently.

### Basin regression

Compile tests/BasinCheck.java with the same Java 21 classpath as the mod. Run it only on a disposable normal-preset server with seed 0. Pass the overworld and the generated bellwake:city start in chunk (78, −27) to BasinCheck.run. The test replaces columns in the eastern bank and invokes the real structure piece. It checks the fill limit, unsupported drops, slopes, flat sand, ice, chests, bedrock and an enclosed lava pocket. The test is excluded from the mod JAR.

### Tide Line

Keep the station offsets and directions in `ships/railway.py` and `src/bellwake/RailDispatch.java` synchronized. The railway overlay starts at (−44, 1, −45) relative to the clock axis and seabed. The full city and its tiles include this overlay. The generator leaves clearance through the bends. The server connects the eight track ends, binds the four stations and asks Create to assemble the car on first dispatch. Create owns the saved train, conductor and cyclic schedule. No Bellwake service loop or chunk tickets are required.

After regenerating, run `python3 ships/verify_fittings.py`. For integration testing, compile `tests/RailCheck.java` alongside an isolated server probe with Create on its classpath. Use a fresh city with no other trains. Load and tick the city chunks, then call the same RailCheck instance's `run(level, origin)` each server tick until it returns true. The origin is the station axis at seabed height, eight blocks below the command position. The probe rings twice, boards, checks schedule serialization and verifies one complete trip. Use disposable saves only.

### Night mail

The stations-only overlay starts at (−44, 12, −45) above the seabed origin. Its two side halls at each stop keep clear of the train envelope. Preserve the solid copper between the Create station and the comparator. The adjacent glass, roof, floor and lamp enclose the comparator against flooding. Keep the coordinates in `ships/stations.py`, `MailPunch` and `tests/RailCheck.java` aligned.

Run RailCheck on a newly generated city with unclaimed mail. It verifies the indicators, failed submissions, analog lever counts, two desk bell inputs, live gearshifts, four moving bolts, the passenger's line of sight to the final bell, and the four parcel loot rolls. Compile with both Bellwake and Create on the test classpath.

### Goods Line

`ships/freight.py` shifts the same curves up eleven blocks, adds outboard supports and an independent four-stop line. The goods template starts at (−44, 11, −45) relative to the seabed origin. The passenger and station upgrades stay separate. The full city and natural tiles contain both services. Rebuild all templates together.

`RailDispatch` uses a local origin for each train. Only the goods variant binds postboxes. `FreightDesk` labels three starter shipments once on successful train assembly, then handles customs bells. Native Create postboxes and the car's eight barrels perform transfers. Keep the postbox addresses, cargo counts, sample displays and lower punch positions in sync.

Compile `tests/FreightCheck.java` with `tests/RailCheck.java` after server bootstrap. In one loaded city call both once per server tick, stopping each when it returns true. The passenger check operates the lower puzzles. The freight check inspects all four postboxes and the moving inventory, checks train save data, verifies early submissions and a missing return keep the locker shut, and follows an extra parcel across two intermediate stops. The test uses temporary players and alters the inventories. Run it in a disposable world only.

## Diving bell assets

The isolated client probe in `tests/BellTravelCheck.java` takes an initialized server level as a backdrop for a temporary Ponder level. Compile with the mod JAR and its dependencies and invoke `BellTravelCheck.run(level)` after registry setup. It checks interpolated heights at three speeds in both directions, including delayed and bunched updates.

Run `python3 bell_console.py` with Pillow to regenerate the static case, module bays, tabs and gauge faces in `textures/gui/bell/console.png`. BellPanel draws the needles and other live values. The panel fits a 320 × 240 scaled viewport. On the client, check the view from either seat during descent, reversal and braking. The cabin, seats and cable should stay aligned.

The checked-in resources are ready to package. Run `python3 bell_model.py` in this directory with NumPy and Pillow to rebuild the cabin mesh, nine 512 × 512 material atlases, the repeating cable, collision data, winch textures and all 36 facing and finish combinations. Run `python3 tests/bell_uv.py` to check texel density for the cabin panels, upgrades and winch. Run `python3 bell_parts.py` with Pillow to rebuild the nine module icons, item models, English names and Mechanical Crafter recipes. Gallery thumbnails in `res/assets/bellwake/textures/gui/bell` are offline renders. Keep the finish order in BellFinish and the panel swatches in sync.


### Sable compatibility regression

Use an isolated client profile with Sable 2.0.7, Lithium 0.15.4, Create 6.0.10 and their dependencies. Check that Minecraft finishes bootstrap and that Sable can apply its block placement changes to `EntityGetter`. Bellwake handles only `BellShape.Bounds` in `Shapes.create(AABB)`. Verify a standard half-height box retains its original bounds. Test the empty corners, fitted hardware and dismount space on a docked bell. Include this check when changing entity collision handling.

## Breakwater assets and checks

Run `python3 crane.py`, `python3 swing.py`, `python3 collar.py`, `python3 station.py`, `python3 shelf.py` and `python3 outpost.py` in the source directory to regenerate the diagonal block model, Ponder set and structure template. No client assets are required. Sounding Station spans 19 × 18 × 13. Breakwater Station spans 25 × 20 × 15 with its floor at local Y 6. In the default orientation, the +X end projects over the ocean and the winch sits at (22, 10, 7).

GirderShape reads the three packaged girder models and includes the shaft rendered by Create. Picking uses the exact element planes and the outline follows the flanges, bearing and axle. Movement uses flat boxes and 1/64-block slices on angled parts. Keep rotations at 45° around Z through the center. The existing block defaults to a diagonal when a saved state has no run property. Regenerate all three variants with `python3 crane.py`.

Run `python3 station.py` before `python3 shelf.py` to regenerate the station block models, connected frame variants, crafting recipes, drops and Ponder schematic. Run `python3 tests/floodlight_mesh.py` to verify flush exterior coverage in both lamp states. Pass the built JAR as the first argument to verify packaged models. The supplied OceanCheck probe checks both viewing bays, the pressure seals, self-lit lamps, manual aim and redstone shutters, legacy lamp refresh, remote travel with a power interruption, and the occupied bell lockout.

StationSite samples the terrain in template coordinates using the active seabed predictor. The edge test compares the rock shoes to a point six blocks farther out across three parallel lines. It requires at least five blocks of drop down the center and four near each side. OceanCheck repeats the measurements from the saved position and rotation for both stations.

The Sounding Station collar sits at local (8, 12, 6) in the saved template. OceanCheck places a powered winch in normal generation and a six-block Telescopic Crane Boom with Terra. It checks the unobstructed collar, pressure interlocks, dry transfer and return trip with landing legs fitted.

The NeoForge test mod can invoke `suitcheckmod.CraneCheck.run(level)` on a fresh server level to exercise player placement. Run `suitcheckmod.OceanCheck.run()` from the dedicated test launch service with the mod discovery setup before server startup for the natural-generation and drive checks. The default preset is minecraft:normal. Set `-Dbelltest.preset=terra:ascension` with Terra Profunda installed for the optional integration test. These probes create test worlds and belong in a separate test process.

Terra Core is embedded as five Java helpers. With the 1.0.0 source kit, run `python3 /path/to/embed.py src bellwake Curves LoadedChunks WaterColumns OceanFloor OptionalTypes --check`. Its MIT notice ships in META-INF.

## Deep station resources

From this directory run `python3 deep_stations.py` to write the stations, floating platform, placement sets, locker loot, chart item model and Trench Sonar resources. Run `python3 shelf.py` to rebuild Sounding Station and `python3 collar.py` for the collar models and docking lesson. These resources are already included.

Each of the four station templates stores one unlocked armor stand wearing four armor pieces. Only those station pieces place entities. Test in fresh chunks so existing gear is preserved. The roof uses Minecraft’s impermeable tag for solid Bellwake blocks. RoofLampMixin filters only water drips from sea lanterns between hull plates.

The disposable test harness in `tests/OceanCheck.java` uses a normal overworld and Terra Ascension seed 0. The test advances the server survey queue, opens the Bathyal locker and uses the recovered coordinates to locate the trench. It checks the roof against the chart, power cuts, uncharted echoes and boom reach changes with the Create wrench. The tests use natural structure starts, assemble the intersecting chunks and exercise the winch, collar, passengers, door and loot.

### Docking house checks

The three underwater stations share `outpost.diving_house`. The collar tag `BellHouse` enables the automatic cycle. The three saved pressure readings use tenths of an atmosphere. The inner seal always rechecks the real cabin and block states after a reload. The station pressure tap samples the landing shaft. The simulation does not track every enclosed room in arbitrary builds. Install matching builds on both sides for station telemetry protocol 12.

`tests/OceanCheck.java` exercises the flooded approach, obstructions, staged drainage, loss of supply, passenger interlock, cabin and room pressure, damaged shutter and reverse cycle. The deep tests sample moon pool pressure with the swimmer’s head in air. Use new disposable chunks for structure tests. To regenerate just the docking panel use `python3 -c 'import station; station.console()'`.

## Create drive animations

Run `python3 kinetics.py` from source/ to regenerate the six drive meshes. The placed winch frame, complete hand model and hitbox are generated together by `python3 -c "import bell_model; bell_model.block()"`. Run `python3 collar.py` and `python3 -c "import yard; yard.corner()"` for the recessed seats. Check `python3 tests/drive_mesh.py` and `python3 tests/bell_uv.py`. The client probe calls tests/DriveCheck.java for signed speed, stop, reversal and time sampling checks.

DriveMotion uses Create’s level clock and a phase per visible drive. Flywheel does not own a visual for these custom block entities. Draw the Create shaft once from their renderer. Keep Ponder arm placement in BellRenderer so it stays in phase with the cabin. Animation is client-side and adds no saved state.

## Beta 13.12

Run `python3 bilge.py` for instrument models, tags, recipes, loot and Ponder, then `python3 deep_stations.py` and `python3 shelf.py` for the three station layouts. The template records two lists of local coordinates per pump, one for the compartment and one for its boundary. Each coordinate uses three six-bit fields biased by 32, in shaft, clockwise and vertical order. The survey excludes the intentional wet well. Surveyed spaces persist as NBT int arrays. Only plain water and the waterlogged property can be drained. The pressure model interpolates between 1 atm and sea pressure using the fraction of occupied water cells.

The winch exporter stores only the fixed frame and axle. WinchShape adds a continuous 24-sided picking surface and discrete movement strips for the spool. The drum and brass rims use the radii in kinetics.py. Tests in Check.java cover all three drives and four facings. OceanCheck.java breaks a window and ticks flowing water, the door, pumps and Create hand crank through a complete flood and repair. PressureRigCheck.java tests a player-built room.


## Beta 13.13

Use Java 21 and the same Create classpath as above. Protocol 12 carries the pressure console requests and readings. Use the same build at both ends. The block, recipe, audio and structure resources ship ready for the build. To regenerate the damage-control art and station templates, install Pillow and run these commands from the source directory.

    python3 emergency.py
    python3 station_logs.py
    python3 outpost.py
    python3 shelf.py
    python3 -c 'import deep_stations as d; d.build(False); d.build(True)'

`station_logs.py` supplies four signed 1.21.1 written books. The lecterns receive complete item components and a matching `has_book` state. Run all five commands after editing a book so the station templates and `bellwake:station_logs` loot tables agree. OceanCheck compares each generated book with its replacement. Keep each page within 14 lines at 114 pixels per line with the Minecraft font. The four stands have fully removable armor. Station entities use the structure’s rotation and chunk bounds.

The room survey in bilge.py includes waterloggable ceiling fixtures under the solid roof. Keep the pump-local bounds and intentional moon pool exclusions when editing a template. The controller reports the most urgent damage independently of the weakest remaining seal. A powered shutter arrests deterioration only over fully covered rows. Vanilla scheduled ticks advance a damaged window or temporary patch. Restore the original observation window or plating to remove a patch permanently.

The four new Sound effects are mono Vorbis files at 48 kHz under res/assets/bellwake/sounds/station. Their event names are station.glass, station.hull, station.pipes and station.pop. They use the Damage mix group. The station klaxons remain in Warnings.

Compile tests/EmergencyCheck.java with Check.java, CraneCheck.java and PressureRigCheck.java in the NeoForge server probe. EmergencyCheck exercises projectiles, shutter power loss, console packets, the two-sided repair cycle and the four structural sounds. OceanCheck runs natural generation, signed book data, armor removal, pump recovery and pressure gate tests. Use the normal world preset first and terra:ascension with Terra Profunda 7.1.1 for deep-water coverage. The optional belltest.seed property changes the seed. Set belltest.shallow=true to repeat the two cliff stations without locating the deep pair.

## Beta 13.14

The Java 21 build uses the existing Create and optional Terra classpaths. Use the same Bellwake build on the client and server. No additional runtime mod or shader is required. Keep the included Ogg files when regenerating resources. To reproduce the window, book, wrecked lab, freight and survey resources, use Python 3 with Pillow and NumPy in this directory.

    python3 emergency.py
    python3 station_logs.py
    python3 outpost.py
    python3 shelf.py
    python3 -c 'import deep_stations as d; d.build(False); d.build(True)'
    python3 abyssal.py
    python3 hollowray.py
    python3 lost_sites.py

The Emergency Shutter now moves on a spring at 1/32 row per tick. Add the absolute Create RPM divided by 512 and limit total travel to 0.2 rows per tick. A fully covered row protects remaining glass. An active bilge fault keeps every shutter down in that room even after the glass stops leaking. A paired Pressure Gate recovers automatically once both surveyed rooms are permanently sealed and dry. The gate still checks both bilges and reverses on a renewed breach. BilgePump checks water in the old shell for short sealed recesses. It checks up to 64 cells within four steps of the opening and never loads a neighboring chunk to do so. Keep a solid backing when testing sealed pockets.

AcousticSurvey schedules terrain probes and saved structure checks outside the main tick. The server owns contact selection, loaded entities and recovery state. Test with a previously generated chunk as well as an unvisited site. Use a new disposable world to test natural placement of the two damaged labs and the cargo sled. The new structures do not retrofit existing chunks. The original station IDs and pressure surveys are unchanged.

The archive sits one block above the second journal barrel so an approaching swimmer can target the lock. Retain a clear path on its west side. The laboratory uses room ID 6. Both book stacks have three pages. The new sound events are deep.knock, radar.return, deep.hollowray and bell.haul. Their mono 48 kHz Vorbis assets under res/assets/bellwake/sounds/abyss were edited from original Sound recordings.

Include tests/AbyssCheck.java with the Check.java server probe and tests/AbyssWorldCheck.java and tests/DeepCheck.java with the OceanCheck.java probe. The probes run inside NeoForge, with Create loaded. Test an ordinary ocean first, then use the terra:ascension preset for the deep encounters. The abyss checks cover powered contacts, save and reload, cargo pickup, interrupted claw strokes, crane parking, single delivery across a power cut, locker capacity, real book and archive placement, sonar replies and ray behavior. The Ponder probe plays every scene twice. Repeat the resource generation check on a clean extraction of the source archive to catch omissions.


## 13.15.Beta

The checked-in resources include five finished mono Vorbis recordings. To regenerate the release assets, run these commands from the extracted source directory with Pillow and libsndfile available. The last generator samples the same recordings used by the game to draw the reader waveforms.

    python3 emergency.py
    python3 station_logs.py
    python3 outpost.py
    python3 shelf.py
    python3 -c 'import deep_stations as d; d.build(False); d.build(True)'
    python3 abyssal.py
    python3 hollowray.py
    python3 lost_sites.py
    python3 restoration.py

Run `restoration.py` after any other base asset generators and before `labpbr.py`. It also adds the braced variants, new recipes, translations, sounds, drive meshes and Ponder layouts. Running `bash build.sh` alone packages the supplied resources.

Compile `tests/RestorationCheck.java` with both the server and ocean probes. The server tests include a loaded Create network, backdriving two reserves, hull impacts, recorder controls and a cut cable with passengers. The ocean tests use the generated stations, their hand cranks, and the actual chest loot. Run the full tests in a fresh instance on seed 0 with `minecraft:normal`, then `terra:ascension` with Terra installed. The dock checks select the surface rig by station type. The Annex can lie in the same depth range as Bathyal.

Run `python3 tests/restoration_assets.py` after regeneration to check drive clearance, inventory models, face coverage on all five hull finishes, and the 16 possible reinforced window joins.

### Upgrade and reload test

Use an empty, disposable server directory with `-Dbelltest.ocean=true -Dbelltest.seed=0 -Dbelltest.preset=minecraft:normal`. Retain the same folder between launches. Build a test mod separately for the preceding and current releases.

1. In the [13.15.Beta ocean harness](https://github.com/Sgtwaffles22/create-bellwake/tree/13.15.Beta/source/tests), compile the 13.16.Beta.1 `tests/BellUpgradeCheck.java` alongside the ocean probe. Insert `BellUpgradeCheck.run(level,RESTART);` immediately after `AbyssWorldCheck.restart(level,RESTART);` in the previous OceanCheck. Start with the Beta 13.14 mod and `-Dbelltest.restart=baseline` to generate the old lab.
2. Load 13.15.Beta with `-Dbelltest.restart=commission` to commission the lab and save the old machine, item, locker and unfinished case.
3. Use this release and the 13.16.Beta.1 ocean harness, including BellUpgradeCheck. Launch with `-Dbelltest.restart=read` to verify the lab and saved freight. The retired machine must be solid plating with no block entity. This phase re-powers the main winch, finishes delivery and saves the test world.
4. Relaunch the same build with `-Dbelltest.restart=delivered` to verify exactly one reward after the second restart.

Baseline creates a fresh `bellwake-station-upgrade-test` directory. Later phases require its marker file. Keep all test probes out of the distributed mod and away from player worlds.
