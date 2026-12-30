# Bellwake 1.6.0 · The Lost Fleet

Minecraft Java 1.21.1 · NeoForge 21.1.269 · Create 6.0.10 · Java 21

## First dive

1. With the game closed, replace any previous Bellwake JAR with **bellwake-1.21.1-1.6.0.jar**. Keep just one Bellwake JAR. Install 1.6.0 and Create on both client and server. Existing Bellwake armor retains its item IDs.
2. Equip the helmet, chestplate, leggings and boots from one suit. Mixing pieces breaks the seal. In Creative, open the **Bellwake** tab with the Sounder helmet icon. The suits are also under Combat, and the Pressure Relay is under Redstone Blocks.
3. In Creative, take a fully charged copper or netherite backtank from the Bellwake tab. In Survival, place a Create copper or netherite backtank on dry ground, drive its top shaft with rotational power and pick it up after it fills. Keep the backtank in your regular inventory, hotbar or offhand. Keep the Bellwake chestplate equipped. Tanks inside bags and shulker boxes are disconnected.
4. Check the visor at top left. The smaller frame puts depth beside oxygen and the lamp switch beneath depth. The display shows the suit, combined remaining air in minutes and seconds, the tool key and the air cost or cooldown. The gauge warns in red at 10% remaining or less. Creative players have unlimited air. Test oxygen consumption in Survival.
5. Craft a tool or take one from Creative. Right-click to use a tool or press **V**. The key chooses a tool in your main hand first, then checks your offhand. If you hold two tools, swap hands with **F** to select the other one. Each tool type has its own cooldown.
6. Press **N** to switch the helmet light. Rebind either key in Options → Controls → Key Binds → Bellwake.

## Depth and pressure

| Suit | Standard depth | Deep worlds | Underwater movement |
|---|---:|---:|---|
| Sounder | 105 m | 600 m | Fastest swimmer |
| Lineman | 115 m | 1,200 m | Holds depth when you stop swimming |
| Breaker | 125 m | 1,800 m | Settles to the bottom for salvage work |

**Without a complete matching suit, the limit is 100 m in every world.** Mixed armor, a missing piece and Water Breathing give no extra pressure protection. In Survival and Adventure an amber warning appears at 90 m. At 101 m it turns red. Stay beyond the limit for 20 consecutive ticks and you take damage. Creative and Spectator are exempt.

Deep ratings apply where the minimum build height is Y −512 or lower, including The Long Descent’s deep oceans. The visor shows the active limit. In Survival and Adventure, **LIMIT** warns you at 90%. **ASCEND** means you have exceeded the rating. Get back to the rated depth or shallower within one second to avoid damage.

Depth is the number of whole blocks your eyes are below the dimension’s sea level in water. At the surface or in dry rooms the meter returns to zero. The pressure estimate starts at 1.0 atm and rises by 0.1 atm per meter. It measures the surrounding water pressure independently of the air in your tank.

Every 20 consecutive ticks beyond the rating, a diver takes **one heart** of damage, **two hearts** at 10% or more beyond the limit, or **three hearts** at 25% or more. Armor and shields do not block pressure. Returning to the rated depth resets that timer. Creative and spectator players take no pressure damage. An open suit shows **OPEN** and loses the seal needed for backtank breathing and tool use.

If you load an old save underwater, check your depth immediately. Old armor keeps its item IDs. Obtain the three tools separately. No items are automatically added to your inventory.

## Finding a wreck

**All five wrecks are unlit.** Natural daylight can reach the deck, portholes and hull breaches. Bring a helmet and press **N** before entering the enclosed compartments. A wreck’s Pressure Relays still control hatches, but their indicators stay dark. A relay that you craft or place yourself still lights up when powered.

New wrecks check the floor across the hull, including the carved ocean floor in The Long Descent 3.9.2. Earlier wrecks keep their original layout and height. To see the fix for floating hulls, explore an ocean where the ships have yet to generate.

With structure generation enabled, explore **new ocean chunks** in the Overworld. Previously explored seabeds stay as they were. Back up an existing world before changing mods. The tug needs enough water above its stack. The liner only appears in deep ocean biomes. All five need a fairly level patch of seabed. Long stretches of shallow water can be empty.

With cheats or operator permission, use any of these commands and head for the reported X and Z coordinates. Dive from the surface. The command locates the starting chunk, which can be several blocks away from the nearest entrance.

    /locate structure bellwake:survey_submarine
    /locate structure bellwake:cable_layer
    /locate structure bellwake:paddle_steamer
    /locate structure bellwake:salvage_tug
    /locate structure bellwake:ocean_liner

On seed **0** in a fresh Normal world with the versions above, try the submarine at X −344, Z −1384, the cable layer at X 1816, Z −1256 or the steamer at X 1160, Z −1208. Terrain and structure mods can change these sites.

Handheld Sonar detects Bellwake wrecks within 48 blocks of the hull bounds when the center chunk is loaded. You can ping a ship from either end and follow the marker to its center, even when that marker is more than 48 blocks away. The other three contacts show nearby containers. Keep enough air for the return journey. The interiors are flooded, including the cabins and the purser’s vault.

Each new ship has an iron cargo hatch. Use the Repair Fork on its adjacent relay or the Hydraulic Claw on the hatch. Leave it open until you swim back out. All three books hint at a future city. You can read them in any order. The city does not generate in 1.6.0.

### Petrel · Survey submarine

Look for the twin periscopes and yellow hull. Slip through the port-side tear behind the sail or descend through the sail itself. Follow the ring frames to the starboard hydrophone desk for *The Fourth Chime*. The other two chests are in the machinery space and beneath the control room floor.

### Spindle · Cable layer

Two ochre cable drums and a stern gantry stand over a green hull. Swim into the torn port side below the forward drum. White insulators flank the cable hold. Check the machinery space, the stores and the locker between the drums. The bridge holds *Last Circuit*.

### Marigold · Paddle steamer

Follow a red paddle wheel aft to the broken gallery. The checkerboard ballroom has a piano and a strongbox under the floor. Look for *One Way Only* by the ticket desk. Three more chests are in the engine room, private cabin and bridge.

### Salvage tug

Look for a 63-block hull with a yellow wheelhouse, striped stack and a crane over the stern hatch. The tear below the wheelhouse opens into the engine room. Two deck hatches give other routes inside. The three chests are in the forward hold, the engine room and the bridge. Use a Repair Fork on the Pressure Relay across from the twin boilers to move the inspection flap.

### Ocean liner

Look below the bridge on the port side of the 109-block liner. Follow the lower row of portholes to a short chain and a red coral fan. Between them is a gap three blocks wide and two blocks high, just under the dark trim at the ship’s original waterline. The whole ship is submerged. Swim straight in over the mosaic floor, then rise through the flooded atrium to the upper galleries.

The ship has a forward cargo well, a raised bridge, a dining saloon, six passenger cabins and a boiler room. A second rupture opens directly into the machinery on the opposite side. The five chests include a provisions locker and a purser’s vault.

<details>
<summary>How to enter the purser’s vault</summary>

Swim along the central corridor between the aft cabins. Look down for an iron hatch beside a Pressure Relay, between two strips of ochre plating. Use the Repair Fork on the relay or the Hydraulic Claw on the hatch with any sealed suit. Descend into the strongroom. Leave the hatch open for your exit. The other four chests are reachable without either tool.

</details>

### What you can recover

| Location | Possible finds |
|---|---|
| Petrel listening post | *The Fourth Chime*, amethyst, echo shards or a spyglass |
| Spindle cable office | *Last Circuit*, copper, brass or Create components |
| Marigold ticket booth | *One Way Only*, emeralds, gold or a clock |
| Cargo hold | Ingots, coal, chains, prismarine crystals, gems |
| Engine room | Create sheets, shafts, gears, brass, electron tubes, an occasional precision mechanism or Pressure Relay |
| Bridge | A signed logbook, navigation equipment and chart supplies |
| Provisions locker | Food, including the occasional golden apple |
| Purser’s vault | A signed ledger, valuables and a chance of aquatic enchantments, a Coast armor trim or a Heart of the Sea |

The chests roll their contents when opened. They do not refill. Mine the ship’s decorative iron, rusted, ivory, ochre and verdigris plating with a pickaxe to reuse the plates in your builds. Each plate drops itself.

## Creative inventory

Press **E** in Creative mode and look for the Sounder helmet tab labeled **Bellwake**. If your modpack has several pages of tabs, use the arrows above the inventory to find it.

The first twelve slots contain Sounder, Breaker and Lineman, each in helmet, chestplate, leggings and boots order. The Pressure Relay comes next, followed by two full Create backtanks. Carry a tank in your regular inventory and leave the Bellwake chestplate equipped. Next come five hull plating blocks and the three handheld tools, for a total of 23 slots. The tools also appear under Tools & Utilities.

Creative mode supplies unlimited air. To test the gauge and alarm, take a tank and switch to Survival before diving.

## Darkness inside a wreck

In The Long Descent’s deep oceans, swimming under a solid deck used to make the sea outside the windows turn bright blue. Bellwake now keeps the depth effect active in flooded rooms, even with your helmet light off. It uses the hull blocks already in the world, so you can revisit an existing wreck. No new chunks are needed for the lighting fix.

This behavior follows The Long Descent’s ocean dive fade setting. Night Vision and Conduit Power can still improve visibility. Ordinary shallow water keeps its usual daylight. To check the fix, switch the lamp off with **N** and swim from open deep water into the bridge. Look out of the windows for several seconds. The water should stay dark. Turn the lamp back on to inspect the room.

## Helmet lights

Look at the ocean floor or down a corridor. The beam follows your view. Each helmet starts with the light off and remembers the switch setting when you remove it. A removed helmet gives no light. A worn helmet works underwater and in dry compartments, even without the other pieces or a charged tank. The switch uses no air and works with both hands occupied.

| Suit | Lamp | Maximum reach |
|---|---|---|
| Sounder | Narrow warm-white searchlight on the side of the helmet | 18 blocks |
| Breaker | Warm floodlight with soft edges and a wide pool on the deck | 12 blocks |
| Lineman | Cool white work light above the brass faceplate | 15 blocks |

The beam brings out the shape of dark walls and floors at depth. The new intensity limits preserve block colors up close and when beams overlap. This is visual lighting. It brightens the visible scene and leaves the world's blocks, light values and mob spawning rules unchanged. You can see other divers' lamps and their beams. Each client draws up to four nearby beams within 32 blocks, prioritizing the camera wearer. Full opaque blocks cast shadows for other viewpoints. Glass, partial blocks and special modded geometry can let light through. Existing fog and water visibility still limit your view. No additional lighting mod is required.

Below 32 m the first-person lamp gradually restores detail in nearly black surfaces. In deep water it uses the block’s representative texture and simplified chest shading inside the beam. Multi-texture blocks, moving lids and resource packs may look different from daylight. Depth alone never switches the lamp on. Press **N** to turn it off.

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

| Suit | Breathing | Underwater steps |
|---|---|---|
| Sounder | Light regulator hiss and valve tap | Fins brushing the seabed |
| Breaker | Low bellows and a double valve clunk | Weighted boots with a hydraulic release |
| Lineman | Quick valves and a faint motor whine | Light metal heel and buckle rattle |

Each suit plays its own heavy metal landing when a descent ends on the seabed. Faster impacts sound louder. Standing still or bobbing in place does not repeat the impact. The tool in your hand determines whether you hear a sonar ping, hydraulic pistons or an electrical arc.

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

## Handheld tools

| Held item | What it does | Air per use | Cooldown |
|---|---|---:|---:|
| Handheld Sonar | Finds wrecks and nearby containers | 2 s | 6 s |
| Hydraulic Claw | Opens closed iron or copper doors and trapdoors | 4 s | 1.5 s |
| Repair Fork | Operates relays, bulbs, buttons, levers and Create powered toggle latches | 3 s | 1.25 s |

Right-click to use a tool or press **V**. The key chooses a tool in your main hand first, then checks your offhand. If you hold two tools, swap hands with **F** to select the other one. Each tool type has its own cooldown. The visor shows the selected action and its cost or cooldown. Tools work in either hand with any complete Bellwake suit. A second copy of the same tool shares its cooldown. A tool stowed in your inventory stays inactive.

The sonar dish, piston jaws and electrical contacts animate on successful use in both camera views. The sonar cycle lasts 1.6 seconds, the claw takes 1.2 seconds and the fork takes one second. Nearby players see the mechanism move in the hand you used. Empty hands leave the suit arms clear.

## Air and movement

A sealed suit uses one unit of Create air per 20 submerged ticks when you need to breathe. The lowest filled tank drains first, then the next. Capacity enchantments and Create's capacity settings apply. Other Create tools can share the same supply. Surfacing restores your normal breath. Recharge tanks with Create machinery. When the tanks run out the usual Minecraft breath meter takes over, so leave time to resurface. Tools also use air on land. Movement bonuses keep working with an empty tank.

Use the usual swim and sprint controls. Hold Jump to rise and Sneak to descend. The following speed values are bonuses to the NeoForge swim attribute. Actual speed depends on swimming pose, currents, equipment and other effects.

| Suit | Swim | Submerged mining | Other effects |
|---|---:|---:|---|
| Sounder | +72% | +0.35 | Fast transit |
| Breaker | +8% | +0.80 | +0.80 knockback resistance. Release Jump and stop sprint-swimming to settle to the bottom. |
| Lineman | +35% | +0.55 | Release vertical controls and stop sprint-swimming to hold depth once your speed settles. |

## Using the tools

**Handheld Sonar.** Ping to locate up to four contacts in loaded chunks within 48 blocks. The nearest registered wreck takes priority. Other returns are container blocks such as chests and barrels. Distances and bearings update for nine seconds. Turn left for L or right for R until the display says AHEAD. Y−6 means six blocks below eye level. The scan doesn't read inventory contents. By default it recognizes all five Bellwake vessels, vanilla shipwrecks and beached wrecks. Additional structures can join the `bellwake:wrecks` structure tag.

**Hydraulic Claw.** Aim directly at a closed iron or copper door or trapdoor within ordinary interaction reach and press V. The claw opens it without destroying the block. Both door halves move together. Normal redstone updates can close it again. The bellwake:hydraulic_hatches block tag can include additional doors with an open property.

**Repair Fork.** Aim at a Pressure Relay, copper bulb, lever, button or Create powered latch and press V. The fork operates the targeted device. To build a flooded power station, place a Pressure Relay touching a redstone lamp or iron door. Pulse the relay once to supply a continuous level-15 signal, then pulse it again to switch it off. The relay supplies redstone power. A Create drivetrain still needs a source of rotation.

## Crafting

Pick up a Create shaft to unlock the three shaped tool recipes. Use a crafting table and read each row from left to right. A dash marks a slot to leave empty.

| Tool | Top row | Middle row | Bottom row |
|---|---|---|---|
| Handheld Sonar | – / compass / – | brass ingot / prismarine crystals / brass ingot | – / shaft / – |
| Hydraulic Claw | iron ingot / – / iron ingot | andesite alloy / piston / andesite alloy | – / shaft / – |
| Repair Fork | copper sheet / – / copper sheet | – / electron tube / – | – / shaft / – |

The 12 armor recipes and Pressure Relay are shapeless. Pick up a Create copper sheet to discover the armor recipes and an electron tube for the relay.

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
    /give @s bellwake:sonar
    /give @s bellwake:hydraulic_claw
    /give @s bellwake:repair_fork

## Test scope

Tests in two normal worlds and two worlds with The Long Descent 3.9.2 checked actual keel contact and confirmed a clear swim path through the waterline entrance and a solid hull around it. They located and generated all five ships, checked their saved structure data, traced flooded paths to the chests, opened the vault with each tool and rolled the loot. The test also checked block light emission when each ship generated, while its relays were powered and after the hatches closed. Offline previews show the actual ship templates with illustrative seabed, water and ambient daylight. In-game visibility depends on biome, effects and shader settings.

The 1.6.0 test server built the Creative tab with a non-operator inventory, checked the icon and all 23 entries, and equipped copies of all three suits. Both types of backtank started full. The original Combat and Redstone Blocks entries also passed. The tab has not been visually checked in a running graphical client.

The server used simulated players. Headless checks exercised the compact HUD and the lighting shader. The full modpack, live multiplayer and graphical gameplay remain untested.
