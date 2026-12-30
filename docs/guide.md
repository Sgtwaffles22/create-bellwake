# Bellwake 1.5.3 · Sunken Ships

Minecraft Java 1.21.1 · NeoForge 21.1.269 · Create 6.0.10 · Java 21

## First dive

1. With the game closed, replace any previous Bellwake JAR with **bellwake-1.21.1-1.5.3.jar**. Keep just one Bellwake JAR. Install 1.5.3 and Create on both client and server. Existing Bellwake armor retains its item IDs.
2. Equip the helmet, chestplate, leggings and boots from one suit. Mixing pieces breaks the seal. In Creative, open the **Bellwake** tab with the Sounder helmet icon. The suits are also under Combat, and the Pressure Relay is under Redstone Blocks.
3. In Creative, take a fully charged copper or netherite backtank from the Bellwake tab. In Survival, place a Create copper or netherite backtank on dry ground, drive its top shaft with rotational power and pick it up after it fills. Keep the backtank in your regular inventory, hotbar or offhand. Keep the Bellwake chestplate equipped. Tanks inside bags and shulker boxes are disconnected.
4. Check the visor at top left. It shows the suit, combined remaining air in minutes and seconds, the tool key and the air cost or cooldown. The gauge warns in red at 10% remaining or less. Creative players have unlimited air. Test oxygen consumption in Survival.
5. **V** activates the built-in tool. Rebind it in Options → Controls → Key Binds → Bellwake. Use the physical hand in the table. On a right-handed character the right hand is the main hand. Empty the required hand, including any shield or torch. On a left-handed character the hand assignments reverse in inventory.
6. Press **N** to switch your helmet light on or off. Rebind Toggle helmet light under Options → Controls → Key Binds → Bellwake. The icon below the pressure gauge shows the current key and lights up when the switch is on.

## Finding a wreck

**Both wrecks are unlit in 1.5.3.** Natural daylight can reach the deck, portholes and hull breaches. Bring a helmet and press **N** before entering the enclosed compartments. A wreck’s Pressure Relays still control hatches, but their indicators stay dark. A relay that you craft or place yourself still lights up when powered.

The small waterline entrance appears on newly generated liners. Ships that started generating in an earlier version keep their original layout.

With structure generation enabled, explore **new ocean chunks** in the Overworld. Previously explored seabeds stay as they were. Back up an existing world before changing mods. The tug needs enough water above its stack. The liner only appears in deep ocean biomes. Both need a fairly level patch of seabed. Long stretches of shallow water can be empty.

With cheats or operator permission, use either command and head for the reported X and Z coordinates. Dive from the surface. The command locates the starting chunk, which can be several blocks away from the nearest entrance.

    /locate structure bellwake:salvage_tug
    /locate structure bellwake:ocean_liner

For a quick dive in a fresh test world, select the normal world type and use seed **271828** with the versions above. The tug is centered at X −696, Z −184, and the liner at X −568, Z −680. To see the new entrance, dive from the surface at X −581, Z −698. At Y 40, face east toward the ship. Other terrain or structure mods can change these sites.

Sounder detects Bellwake wrecks within 48 blocks of the hull bounds when the center chunk is loaded. You can ping a ship from either end and follow the marker to its center, even when that marker is more than 48 blocks away. The other three contacts show nearby containers. Keep enough air for the return journey. The interiors are flooded, including the cabins and the purser’s vault.

### Salvage tug

Look for a 63-block hull with a yellow wheelhouse, striped stack and a crane over the stern hatch. The tear below the wheelhouse opens into the engine room. Two deck hatches give other routes inside. The three chests are in the forward hold, the engine room and the bridge. Use Lineman’s fork on the Pressure Relay across from the twin boilers to move the inspection flap.

### Ocean liner

Look below the bridge on the port side of the 109-block liner. Follow the lower row of portholes to a short chain and a red coral fan. Between them is a gap three blocks wide and two blocks high, just under the dark trim at the ship’s original waterline. The whole ship is submerged. Swim straight in over the mosaic floor, then rise through the flooded atrium to the upper galleries.

The ship has a forward cargo well, a raised bridge, a dining saloon, six passenger cabins and a boiler room. A second rupture opens directly into the machinery on the opposite side. The five chests include a provisions locker and a purser’s vault.

<details>
<summary>How to enter the purser’s vault</summary>

Swim along the central corridor between the aft cabins. Look down for an iron hatch beside a Pressure Relay, between two strips of ochre plating. Use **V** with Lineman’s left hand empty to energize the relay or Breaker’s right hand empty to pry open the hatch. Descend into the strongroom. Leave the hatch open for your exit. The other four chests are reachable without either tool.

</details>

### What you can recover

| Location | Possible finds |
|---|---|
| Cargo hold | Ingots, coal, chains, prismarine crystals, gems |
| Engine room | Create sheets, shafts, gears, brass, electron tubes, an occasional precision mechanism or Pressure Relay |
| Bridge | A signed logbook, navigation equipment and chart supplies |
| Provisions locker | Food, including the occasional golden apple |
| Purser’s vault | A signed ledger, valuables and a chance of aquatic enchantments, a Coast armor trim or a Heart of the Sea |

The chests roll their contents when opened. They do not refill. Mine the ship’s decorative iron, rusted, ivory, ochre and verdigris plating with a pickaxe to reuse the plates in your builds. Each plate drops itself.

## Creative inventory

Press **E** in Creative mode and look for the Sounder helmet tab labeled **Bellwake**. If your modpack has several pages of tabs, use the arrows above the inventory to find it.

The first twelve slots contain Sounder, Breaker and Lineman, each in helmet, chestplate, leggings and boots order. The Pressure Relay comes next, followed by two full Create backtanks. Carry a tank in your regular inventory and leave the Bellwake chestplate equipped. The last five slots contain hull plating. The tools are built into the suits. Press **V** with the appropriate hand empty to use one.

Creative mode supplies unlimited air. To test the gauge and alarm, take a tank and switch to Survival before diving.

## Helmet lights

Look at the ocean floor or down a corridor. The beam follows your view. Each helmet starts with the light off and remembers the switch setting when you remove it. A removed helmet gives no light. A worn helmet works underwater and in dry compartments, even without the other pieces or a charged tank. The switch uses no air and works with both hands occupied.

| Suit | Lamp | Maximum reach |
|---|---|---|
| Sounder | Narrow warm-white searchlight on the side of the helmet | 18 blocks |
| Breaker | Wide amber floodlight above the grille | 12 blocks |
| Lineman | Cool white work light above the brass faceplate | 15 blocks |

Underwater, the beam brings out the shape of dark walls and floors at depth. On land it keeps its previous brightness. This is visual lighting. It brightens the visible scene and leaves the world's blocks, light values and mob spawning rules unchanged. You can see other divers' lamps and their beams. Each client draws up to four nearby beams within 32 blocks, prioritizing the camera wearer. Full opaque blocks cast shadows for other viewpoints. Glass, partial blocks and special modded geometry can let light through. Existing fog and water visibility still limit your view. No additional lighting mod is required.

The offline deep-water comparison shows both lighting versions in the tug’s hold and lets you listen to the old and new footstep timing. The separate lamp GIF compares the three helmets in the same illustrated wreck. It uses the packaged shader with an offline depth buffer and overlays the Bellwake suits, tools and gauges. The wreck is a test scene and does not generate in the game.

## Bubbles and sediment

Equip a matching suit, carry a charged Create backtank and dive. At the first exhale, look for bubbles near the sides of your visor. Switch to third person to see the streams leave the helmet. Bubbles rise, drift with currents and disappear at the surface or under solid ceilings. Nearby divers can see the effects. Set Minecraft's particle setting to All to see the most detail.

| Suit | Exhale pattern | Footfall on sand |
|---|---|---|
| Sounder | Narrow stream from the lower right rim, opposite the helmet lamp | Light scuff, 6 particles |
| Breaker | Heavy twin streams from the lower grille | Broad plume, 12 particles |
| Lineman | Short paired bursts from the side valves | Medium plume, 8 particles |

The exhale follows the same timer as the regulator sound. Empty or missing tanks, surfacing and an incomplete suit stop new bubbles. A charged tank starts a fresh cycle. Creative players have unlimited air. The particles cost no additional air.

Walk on the bottom to disturb a little sediment under alternating boots. Try sand, red sand, mud, dirt, clay, gravel and stone for different colors and amounts. Heavy grains sink first and finer particles linger. Sneaking produces about half as much sediment. Swimming, hovering and standing still leave the seabed undisturbed. The effect is visual and leaves blocks intact.

The particle preview is an offline illustration using the three suit models. The in-game particles use five pixel-art sprites and follow your position, breathing and steps. Video settings, water visibility and shaders can affect their appearance.

## Suit sound effects

Equip four matching pieces and submerge your head. The regulator and reserve alarm play inside your helmet. You can hear them in either camera view, including when the HUD is hidden. Surfacing, breaking the suit seal or entering spectator mode stops both sounds. The Creative air supply keeps the alarm off.

| Suit | Breathing | Underwater steps | Integrated tool |
|---|---|---|---|
| Sounder | Light regulator hiss and valve tap | Fins brushing the seabed | A sonar ping with fading returns |
| Breaker | Low bellows and a double valve clunk | Weighted boots with a hydraulic release | Pistons extend, jaws hit and retract |
| Lineman | Quick valves and a faint motor whine | Light metal heel and buckle rattle | Coils wind up, arc and disengage |

Other players nearby hear footsteps and tools. Steps follow distance traveled on the seabed. Since 1.5.2, each step and its sediment puff occur about 12% farther apart at the same walking speed. Pitch, volume and movement speed are unchanged. Sneaking softens them. Floating, riding and sprint swimming disable them. The tool sound starts when the server accepts an action. Each breathing sound has two variations and each footstep has three. Use Music & Sounds → Players to adjust these effects and enable Show Subtitles for captions.

### Air reserve

The alarm reads the same synchronized Create backtank supply as the visor. It takes the total remaining air divided by the combined capacity of all connected backtanks, including Capacity upgrades. Tool use can trigger the warning too. A change of warning level plays the new signal immediately.

| Air left underwater | Alarm |
|---|---|
| Above 10% | Quiet |
| Above 5% through 10% | Two beeps every 6 seconds |
| Above zero through 5% | Higher double beep every 2.5 seconds |
| Empty or no tank connected | Lower triple signal every 1.5 seconds. Regulator breathing stops. |

Adding a charged tank clears the warning once total reserve rises above 10%. The game uses ticks for these intervals. The short preview plays Sounder, Breaker and Lineman in order, followed by all three warnings with the pauses shortened. It uses the packaged OGG effects and a demonstration mix. In-game volume also depends on distance and sound settings.

## Helmet views

Wear any Bellwake helmet in first person to see its frame. Four matching pieces connect the air supply. The frame stays on when you surface. Switch to third person for the compact readout. The overlay hides with the HUD, the debug screen, a spyglass, spectator mode or a different camera entity.

| Helmet | Window | Air gauge |
|---|---|---|
| Sounder | Teal housing with a wide brass rim | A clockwise needle points from empty on the lower left to full on the lower right. |
| Breaker | A copper grille with two side guards | An amber piston indicator moves along a 20-segment scale. |
| Lineman | An octagonal brass port with navy fittings | A blue glass tube fills from the bottom between two copper coils. |

The time in minutes and seconds is the combined supply at normal underwater breathing speed. Using a tool also spends air. The gauge reads the synchronized Create air values and capacities of all connected tanks, including empty tanks and Capacity upgrades. Its scale represents the fraction of total capacity left. Swapping tanks can change both the time and the fraction. The red warning starts at 10%. 

**UNSEALED** means the other three suit pieces are missing or mismatched. **NO TANK** means the suit is sealed and has no connected backtank. **EMPTY** means connected tanks have run out. Check your vanilla breath bubbles and surface. **CREATIVE** displays a full gauge for unlimited breathing.

The preview folder contains offline renders with an illustrative underwater backdrop and a sped-up gauge demonstration. In the game, the world behind the glass stays visible. The previews omit vanilla HUD elements.

## Integrated tools

The chestplate carries the mechanism, so the tool appears whenever its hand is empty. Equip a matching set to operate it. The display clears when you hold an item in that hand, use a two-handed map or look through a spyglass. Ordinary swings have their own short arm motion. Wait for server confirmation before the mechanism cycles. A failed use or a cooldown does not play a cycle.

| Suit | Hand | Action | Animation |
|---|---|---|---|
| Sounder | Right | Sweep | The brass receiver lifts, the needle rotates and the contacts flash over 1.60 seconds. |
| Breaker | Right | Pry | The pistons extend, the jaws spread under load and the carriage retracts over 1.20 seconds. |
| Lineman | Left | Energize | The shaft extends, contacts draw together, a blue arc bridges the tips and the shaft retracts over 1.00 second. |

The server tells nearby players to move the corresponding worn attachment. Their view shows the original dish, claw and fork. The first-person models add close-up dials, indicators and coils. The GIF is an offline render of the in-mod first-person geometry sampled with a fixed camera, with each activation staggered for comparison.

## Air and movement

A sealed suit uses one unit of Create air per 20 submerged ticks when you need to breathe. The lowest filled tank drains first, then the next. Capacity enchantments and Create's capacity settings apply. Other Create tools can share the same supply. Surfacing restores your normal breath. Recharge tanks with Create machinery. At zero pressure the usual Minecraft breath meter takes over, so leave time to resurface. Tools also use air on land. Movement bonuses keep working with an empty tank.

Use the usual swim and sprint controls. Hold Jump to rise and Sneak to descend. The following speed values are bonuses to the NeoForge swim attribute. Actual speed depends on swimming pose, currents, equipment and other effects.

| Suit | Built-in tool | Air per use | Cooldown | Passive effects in water |
|---|---|---:|---:|---|
| Sounder | Right hand · sonar | 2 s | 6 s | +72% swim, +0.35 submerged mining speed |
| Breaker | Right hand · hydraulic claw | 4 s | 1.5 s | +8% swim, +0.80 submerged mining speed, +0.80 knockback resistance |
| Lineman | Left hand · repair fork | 3 s | 1.25 s | +35% swim, +0.55 submerged mining speed |

**Sounder.** Ping to locate up to four contacts in loaded chunks within 48 blocks. The nearest registered wreck takes priority. Other returns are container blocks such as chests and barrels. Distances and bearings update for nine seconds. Turn left for L or right for R until the display says AHEAD. Y−6 means six blocks below eye level. The scan doesn't read inventory contents. By default it recognizes the salvage tug, ocean liner, vanilla shipwrecks and beached wrecks. Additional structures can join the `bellwake:wrecks` structure tag.

**Breaker.** Stop sprint-swimming and release Jump to settle to the seabed. Aim directly at a closed iron or copper door or trapdoor within ordinary interaction reach and press V. The claw opens it without destroying the block. Both door halves move together. Normal redstone updates can close it again. The bellwake:hydraulic_hatches block tag can include additional doors with an open property.

**Lineman.** Stop sprint-swimming and release vertical controls to hold depth once your vertical speed settles. Aim at a Pressure Relay, copper bulb, lever, button or Create powered latch and press V. The fork operates the targeted device. To build a flooded power station, place a Pressure Relay touching a redstone lamp or iron door. Pulse the relay once to supply a continuous level-15 signal, then pulse it again to switch it off. The relay supplies redstone power. A Create drivetrain still needs a source of rotation.

## Crafting

All 13 recipes are shapeless. Pick up a Create copper sheet to discover the armor recipes and an electron tube for the relay.

Each armor piece takes the corresponding vanilla iron armor item, one Create copper sheet, one Create andesite alloy and one specialty ingredient from the list below. Add one glass block for a helmet or one Create brass ingot for a chestplate. Use plain armor because crafting creates a fresh item without carrying enchantments over.

- Sounder uses one prismarine crystals item per piece.
- Breaker uses one piston per piece.
- Lineman uses one Create electron tube per piece.

One Pressure Relay takes a copper bulb, redstone dust and a Create electron tube.

## Quick test with commands

Equip the following set, charge a Create backtank and enter Survival. Swap sounder for breaker or lineman to try the other suits.

    /give @s bellwake:sounder_helmet
    /give @s bellwake:sounder_chestplate
    /give @s bellwake:sounder_leggings
    /give @s bellwake:sounder_boots
    /give @s create:copper_backtank
    /give @s bellwake:pressure_relay

## Test scope

Normal Overworld tests confirmed a clear swim path through the waterline entrance and a solid hull around it. They located and generated both ships, checked their saved structure data, traced flooded paths to the chests, opened the vault with each tool and rolled the loot. The test also checked block light emission when each ship generated, while its relays were powered and after the hatches closed. Offline previews show the actual ship templates with illustrative seabed, water and ambient daylight. In-game visibility depends on biome, effects and shader settings.

The 1.5.3 test server built the Creative tab with a non-operator inventory, checked the icon and all 20 entries, and equipped copies of all three suits. Both types of backtank started full. The original Combat and Redstone Blocks entries also passed. The tab has not been visually checked in a running graphical client.

The build was tested with the specified Create version in an isolated NeoForge game server using a simulated player. Additional headless checks exercised armor rendering, vertical movement calculations and packet serialization. The visor layout, key binding and multiplayer experience have not been playtested in a graphical client or the full modpack. The equipment uses iron armor durability and protection. Headless tests also sampled every half tick of each tool cycle, including the return to idle and both hand preferences. The final camera and lighting may differ with shaders, FOV settings or other hand-rendering mods.

Minecraft’s JOrbis decoder read all 20 audio files. Server tests observed the sound events for steps and tools. Headless checks covered warning transitions, cadence and tank recovery. The in-game mix has not been tested through a running graphical client.

Particle tests checked the breath timing, helmet positions, observer message encoding and sprite resources. A simulated nearby player received the footstep packets in the test server. The full in-game effect has not been viewed in a graphical client or a live multiplayer session.

Helmet tests covered switching, air usage, equipment synchronization, removal, dry rooms, visor independence and rebuilds. Offscreen OpenGL tests used Minecraft’s ShaderInstance with Mesa. Live graphical gameplay and compatibility with the full installed modpack, shaders or custom framebuffers remain unverified.
