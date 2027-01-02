![Create: Bellwake](docs/banner.png)

# Create: Bellwake

**[Download 13.16.Beta.1](https://github.com/Sgtwaffles22/create-bellwake/releases/download/13.16.Beta.1/create-bellwake-1.21.1-13.16.Beta.1.jar)** · [Release notes](https://github.com/Sgtwaffles22/create-bellwake/releases/tag/13.16.Beta.1) · [Player guide](docs/guide.md) · [Optional shaders](docs/guide.md#optional-shaders) · [Test results](docs/tests-13.16.Beta.1.txt) · [Previous release](https://github.com/Sgtwaffles22/create-bellwake/releases/tag/13.15.Beta)

Swing a two-seat diving bell out over the water with a Create crane. Follow a distress call to a flooded lab, patch the hull and watch the bilges drain. Bring back a black box from each of five wrecks to hear what happened to the crews.

| Minecraft Java | NeoForge | Create | Java |
| --- | --- | --- | --- |
| 1.21.1 | 21.1.269 or newer in 21.1.x | 6.0.10 or newer in 6.0.x | 21 |

Install **Create** and **Bellwake** on the client and server. [Terra Profunda is optional](docs/guide.md#deep-stations) and adds the deep oceans where Bathyal and Trench stations generate. Bellwake includes the Terra Core utilities it uses. No additional library or shader is required for Bellwake.

## Recover a sealed case

1. Right-click the home winch or crane and fit a **Salvage Claw** and **Salvage Locker**. Keep three locker slots free.
2. Center the bell over the case. At **Grab case**, press **Comma** once. The pilot can do this during descent. Press **V** after the claw retracts to raise the bell. On a crane, swing it back onto the pad.
3. Keep the main drive turning. The bell unloads automatically at home. Press **Semicolon** to collect cargo from your seat or while looking at the parked winch.

[Download the illustrated salvage walkthrough](https://github.com/Sgtwaffles22/create-bellwake/releases/download/13.16.Beta.1/Bell-Guide.html) and open it in your browser. Use the arrow keys to follow the trip from the dock to the locker.

[![Grab case in the pilot HUD](previews/Pilot-Grab.png)](docs/guide.md#lift-a-sealed-load)

**Period** opens one [control panel](previews/Pilot-Controls.png). **N** toggles the pilot’s floodlights and **I** pings the External Sonar. Remap the [bell shortcuts](docs/guide.md#bell-hotkeys) in Key Binds.

## Optional LabPBR materials

**Play with the regular textures by default.** The same JAR includes material maps for all 128 Bellwake block, item, armor and entity textures. A compatible shader can pick out the raised rivets on a wreck, the worn brass around a visor and the different finishes on the nine bell cabins.

With Complementary Reimagined, choose **Shader Pack Settings → RP Support → labPBR**. The JAR supplies the maps. Disable any older Bellwake LabPBR preview packs. [See the setup and coverage](docs/guide.md#optional-shaders).

[![In-game material comparison](previews/LabPBR.png)](docs/guide.md#optional-shaders)

## Your first dive

1. Look for a striped signal mast on a steep coast. At [Breakwater Station](docs/guide.md#breakwater-station), take the Sounder suit from the chart room. Bring a charged Create backtank so you can breathe outside the bell.
2. Board on the striped pad. The first rider pilots. Press **V** to swing out. When the display says **Lower**, press **V** again to descend. The next press brakes the winch.
3. At a [docking house](docs/guide.md#diving-bell-docking-collar), wait for the roof to seal, the water to drain and all three gauges to read **1.0 atm**. Sneak when **Enter station** appears.

[Watch the crane turn](previews/Swing.webp) · [Fit bell upgrades](docs/guide.md#diving-bell-upgrades) · [Build a pressure airlock](docs/guide.md#build-a-cycling-airlock)

## Follow the station logs

| Station | Where to look in Terra’s deep oceans | Gear and clues |
| --- | --- | --- |
| [Breakwater](docs/guide.md#breakwater-station) | Coastal cliff | Sounder suit rated to 600 m and a working crane |
| [Sounding](docs/guide.md#sounding-station) | About 500 m down a submerged cliff | Blue Lineman suit rated to 1,200 m and a workshop |
| [Bathyal](docs/guide.md#from-the-bathyal-platform-to-the-trench) | Below the floating platform, near Y −1,020 | Breaker suit rated to 1,800 m, a Trench Station Chart and a Trench Sonar |
| [Trench](docs/guide.md#deep-stations) | Near the trench floor, typically Y −1,720 | Spare Breaker suit and a 5 × 5 sliding Cargo Gate |

Ordinary oceans have the two shallower stations and all five wrecks. Suit ratings scale with world height. [Check the limits for your world](docs/guide.md#diving-suit-stands).

## Keeping a station alive

- **[Reserve Flywheel](docs/guide.md#run-a-bilge-on-stored-rotation)** speeds up drainage for up to 30 seconds. Seal the breach first. Station bilges and shutters operate automatically on their own.
- **[Hull Bands](docs/guide.md#reinforce-the-hull)** absorb one damaging hit on a reinforced pane or hull plate.
- **[Station Charter](docs/guide.md#commission-a-research-station)** turns a repaired lab into a shared refilling station for Create backtanks.
- **[Breakaway Coupling](docs/guide.md#release-the-diving-bell)** works with charged Emergency Ballast to bring both riders to the surface if the drive fails.
- **[Black Box Reader](docs/guide.md#recover-the-five-crew-recordings)** winds and plays the five crew recordings automatically. Press **1–5** to select a reel.

[![A twin-reel Black Box Reader beside a station observation window](previews/Black-Box-Reader.png)](docs/guide.md#recover-the-five-crew-recordings)

## Controls and sound

Hold **W** over a Bellwake item for [Create Ponder](docs/guide.md#ponder-tutorials). Use **N** for the suit lamp and **I** for the radar selector.

Open **Esc → Bellwake Sounds** to [adjust 12 sound groups and the master level](docs/guide.md#bell-and-ocean-sounds). Try Breathing at 25% and Warnings at 100% to keep the klaxons audible. Changes apply to sounds in progress, including a winch or recording that started muted.

## Updating an existing world

Back up your world, close Minecraft and stop the server. Replace the previous Bellwake JAR on both sides. Keep a single copy named `create-bellwake-1.21.1-13.16.Beta.1.jar`. The mod ID stays `bellwake`. Existing stations keep their layouts. The retired Recovery Winch and its item become Iron Hull Plating. The main winch retains the fitted locker and any case in progress. [Retrofit the new equipment](docs/guide.md#underwater-station-upgrades) or explore new chunks. New city generation remains paused.

[Build from source](source/BUILD.md) · [Report a problem](https://github.com/Sgtwaffles22/create-bellwake/issues) · [Earlier releases](https://github.com/Sgtwaffles22/create-bellwake/releases)
