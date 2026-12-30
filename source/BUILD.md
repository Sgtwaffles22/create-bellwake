# Building Bellwake

These Bash scripts use local, already installed Minecraft Java 1.21.1 client and dedicated server libraries for NeoForge 21.1.269. Use JDK 21 or later with --release 21 support. The library folders need the patched client/server jars and the mapped client SRG jar. Third-party JARs are not redistributed.

From this source directory, set L to your absolute client libraries directory, S to your absolute server libraries directory, CREATE to your absolute Create 6.0.10 JAR path, and JAVA21 to the path of a Java 21 executable. Then run

    source ./setup-env.sh
    bash build.sh
    bash render-test.sh
    bash test.sh

The game-server test runs in check/ with its own temporary world. Test classes are excluded from the release JAR. Inspect check/registration.log for SUIT TESTS PASSED. To use your own NeoForge project, copy src/bellwake under src/main/java and res under src/main/resources, and include Create on both classpaths.

To repackage edited Blockbench geometry, keep the original top-level limb names, pivots, 512 × 512 atlases and unrotated UVs. Save standalone textures alongside the six .bbmodel files. From the root of the complete pack, use Python 3 and a new destination name

    python3 source/repack.py models bellwake-1.21.1-1.5.5.jar my-bellwake.jar

The script updates the first-person meshes, wearable meshes and shared textures. Rebuild preview renders and icons separately if you change their appearance.

## Rig notes

The three *_fp.bbmodel files use a right-handed camera coordinate system in sixteenths of a block, with +Y up and −Z forward. The top-level groups mount, carriage, port, starboard, drive, emitter and discharge identify draw passes. Omit unused groups. Keep each group name and bake rotations into the cuboids. The emitter and discharge groups appear during the powered phase. The worn model names Hydrophone, Ram assembly, Outer jaw, Inner jaw and Repair fork identify the corresponding mechanisms. The separate PNG overrides embedded texture edits at packing time.

Mechanism.java defines pivots, easing and lengths. SuitRenderer handles first-person tools and excludes the two tool bones from armor. HeldTools renders the selected mechanism on each player arm using the original limb pivots. Run `java ToolArt.java` to regenerate the three inventory icons. Signals sends the successful tool activation to tracking clients and the user. Animation timing is procedural Java, so the Blockbench files open in their static poses. The optional viewmodels.py source regenerates and overwrites the three *_fp.bbmodel projects from the original models. Run it from source with python3 viewmodels.py ../models only when regenerating the original art.

## Helmet artwork

The frame, air, lamp and depth PNGs under res/assets/bellwake/textures/gui/helmet are ready for build.sh. The optional command java -Djava.awt.headless=true HelmetArt.java regenerates the frames, air gauges and depth atlas. Pressure.java supplies the shared gauge and damage thresholds. The frame is 640 × 360 with 136 × 100 corner slices and a clear center. Each air atlas contains 101 states in row order starting with empty. Each cell is 208 × 76, nine columns across. Helmet.java handles layout, Visor.java draws before the vanilla HUD and Oxygen.java reads synchronized Create data. HudTest.java checks all frame sizes and meter levels using the release JAR.

## Audio

The JAR uses the ready-to-play mono Vorbis files in res/assets/bellwake/sounds/gear. No external audio program is required to build or run the mod. The optional python3 design.py command regenerates the original procedural sounds, event manifest, subtitle entries and audio preview. Use python3 landing.py to regenerate the three metal landing sounds. Run the scripts from source/ only if you want to overwrite the bundled sound assets. It needs NumPy and libsndfile with Ogg Vorbis and MP3 support.

DiveAudio.java registers the events and sends nearby tool and step sounds. HelmetAudio.java plays private sound instances on the client. Regulator.java schedules them using Oxygen.read. AudioTest.java checks the release assets with the Minecraft decoder and runs the timing tests. Use the existing event names when making a resource pack.

## Particle effects

The build uses the packaged PNGs and particle manifests under res/assets/bellwake. Run java BubbleArt.java and java SiltArt.java from source/ only if you want to replace those sprites with regenerated originals.

Respiration.java synchronizes bubble bursts with the regulator. Signals.java sends tracking clients the start of each exhale and any early cancellation on protocol version 5. Exhaust.java places the vents in the head frame. ExhaleParticle.java handles buoyancy, current and lifetime. DiveAudio.java shares the footstep timing with Sediment.java, which checks boot contact and sends a color particle packet. SiltParticle.java handles expansion, settling and fade. ParticleTest.java exercises the timing and placements. The server probe captures and decodes the dispatched sediment packets.

## Helmet beams

Headlamps.java stores the server-authorized switch on the helmet using vanilla item custom data. Clients receive changes through the normal equipment synchronization. Signals.java accepts the switch press on protocol version 5. The wearer must have a Bellwake helmet equipped. The helmet model uses the prefix `Lamp lens / ` on the emissive head cubes. Keep those names when repacking. LampArt.java can regenerate both switch icons.

Beam.java defines distances, angular limits and RGB intensity. LampRenderer.java runs the world lighting pass at AFTER_LEVEL and before the hand render. HullShadows.java samples loaded chunks for secondary views. The depth pass reconstructs the currently visible surface, so the local first-person beam needs no extra block scans. The core shader is in res/assets/bellwake/shaders/core. LampRenderer sets the Underwater uniform from the camera fluid. The underwater shader uses depth derivatives to shade very dark surfaces within the beam.

After building, bash render-test.sh includes the switchable mesh tests. On Linux, bash gltest.sh runs the optional offscreen test. It requires a JDK with JNI headers, gcc, EGL headers and Mesa software OpenGL. The small native helper creates a surfaceless context for the test only. It is excluded from the game JAR. To generate the optional test scene and compare the world renders, use a working directory inside source with g++ and libpng available.

    mkdir -p check/demo
    g++ -std=c++17 -O2 lamp.cpp -lpng -o check/demo/scene
    (cd check/demo && ./scene)
    bash gltest.sh check/demo

The raw comparison frames are off.png, SOUNDER.png, BREAKER.png and LINEMAN.png.

## Metal wrecks

New wrecks use `salvage_tug.nbt` and `ocean_liner_waterline.nbt` in `res/data/bellwake/structure/large`. The adjacent `ocean_liner.nbt` belongs to 1.5.2. Keep it and both templates one level above so saved starts can finish placing their original hulls. Wrecks generate after seagrass, letting explicit water keep relays and walkways clear. To edit the ships, change `ships/tug.py` or `ships/liner.py`. Both scripts use local X across the beam, Y above the keel and Z along the ship, starting at the bow. Explicit water clears sediment from flooded spaces. Missing positions preserve the original terrain. Rebuild the templates with Python 3 from this directory.

    python3 ships/ship.py
    python3 ships/check.py
    bash build.sh
    bash ocean-test.sh
    OCEAN_TEST_SEED=42 bash ocean-test.sh
    OCEAN_TEST_SEED=271828 bash ocean-test.sh

The geometry check follows the curve of the port hull around the atrium and checks both restored deck edges. The ocean test creates an isolated temporary server under `check/` with normal Overworld terrain and structures. It locates and inspects both ships, verifies the 3 × 2 entrance and the surrounding hull in the generated orientation, checks chunk references and saved starts, scans with handheld sonar in Breaker, tests both vault controls, checks navigable water paths and unpacks each loot table. The test checks both ships for block light emission before, during and after relay activation. Look for `OCEAN TESTS PASSED`. Run the regular suit tests separately. Keep only the current mod JAR in build/ and check/mods/.

With The Long Descent 3.9.2 installed separately, set `OCEAN_DESCENT_JAR` to its absolute JAR path, `OCEAN_TEST_HEAP=4G` and `OCEAN_TEST_PRESET=descent:hadal` or `descent:large_oceans` to run the same checks against deep terrain. Seabed.java uses that mod’s ocean sampler when enabled. The server verifies that actual terrain supports the keel after world generation.

MetalWreck.java fits the bounding box to a sampled seabed and checks nearby vanilla placement grids before accepting a site. Structure IDs, biome filters and placement spacing are under `res/data/bellwake/worldgen`. Loot weights and book text live in `res/data/bellwake/loot_table/chests`. The `bellwake:wrecks` tag includes the two vessels and both vanilla shipwreck types. To regenerate the five hull textures from their original palettes, run `java PlatingArt.java`.


Ship relays use `bellwake:pressure_relay[indicator=false,lit=false]`. The existing `lit` flag is the redstone contact. The `indicator` flag controls the model and light emission independently, defaulting to true on player-placed relays. Wrecks use false so that operating a hatch cannot illuminate the room.

## Deep water under a hull

NeoForge loads `bellwake.mixins.json` only when the `descent` mod is present. Include the `bellwake/mixin` package when compiling in another project. The optional hook in `DiveColumnMixin` handles a covered water column after The Long Descent rejects its direct path to the surface. `WreckWater` checks for a cluster of at least three blocks tagged `bellwake:hull_plating` within five blocks of the first obstruction, then checks the ocean above. It reads loaded chunks only. A player-built submerged structure using the same plates can also qualify. The hook leaves fog, brightness, effects and fade timing to The Long Descent.

With the optional mod present, the ocean probe invokes its actual camera-column method on generated wrecks. It checks flooded cells under decks and holds a simulated camera at 1,081 m for 100 ticks to detect gradual brightening. The normal world tests run with the integration absent.
