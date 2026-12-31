# Create: Bellwake 1.7.1-beta.11.1

Minecraft Java 1.21.1 · NeoForge 21.1.269 · Create 6.0.10 · Java 21

## World generation

The five shipwrecks still generate in normal oceans and The Long Descent’s Hadal oceans. New cities are on hold. Existing cities and trains stay in saved worlds. Older books may describe places that no longer generate.

## Suit radar

Take an **Ore Radar Module** or a **Mob Radar Module** from the Create: Bellwake tab. Carry either or both in your inventory, hotbar or offhand. Wear a matching four-piece suit, submerge your head and switch to first person. Radar uses no extra air. Bring a charged backtank for breathing.

Press **I** or right-click a module in the air. Choose **Ores**, **Mobs**, **Both channels** or **Off**. A grey choice marked **Missing** needs a module you aren't carrying. Each module keeps its switch setting between dives. You can change the key under Options → Controls → Key Binds → Create: Bellwake. The menu leaves the dive running.

The lower-left dial turns with you. The top is straight ahead. The inner ring is 12 m and the outer ring is 24 m. Brackets identify the contacts named below the dial. The first number gives distance. Y−4 means four blocks below your feet and Y+2 means two above.

| Contact | Marker | Detection |
| --- | --- | --- |
| Ore | Gold diamond | Within 12 blocks, including buried blocks and Create zinc. A sweep runs every two seconds. Nearby blocks of the same ore share a marker. |
| Ordinary mob | Teal dot | Within 24 blocks. The list refreshes four times per second and markers follow movement. |
| Monster or Dredgeback | Red triangle | Takes priority over ordinary mobs. A Dredgeback can still be neutral. |

The selector clicks when you choose a mode. A low sweep marks activation. Listen for a high ping for ore, one soft blip for ordinary mobs and two lower blips for threats. A contact type stays quiet while it remains present. Oxygen and depth warnings silence radar cues. Adjust the sound level under Players.

Each channel shows up to 12 contacts. Mob radar uses creatures tracked by your client, excluding players and mobs invisible to you. Ore radar uses the common `c:ores` block tag in loaded chunks. The handheld sonar still finds wrecks and caches independently.

### Crafting a radar module

Use the following crafting table layout. For the sensor in the top row, use a Create **Mechanical Drill** for ore or an **Electron Tube** for mobs. Picking up Pressure Glass unlocks both recipes.

| Left | Middle | Right |
| --- | --- | --- |
| | Sensor | |
| Brass Sheet | Pressure Glass | Brass Sheet |
| | Precision Mechanism | |

## Dredgeback and Pneumatic Drill

Use a separate test world or a backup. The Dredgeback stands 2.7 blocks tall, 1.5 times the height of a standing player. Look for the **Dredgeback Spawn Egg** and **Pneumatic Drill** near the end of the Create: Bellwake tab.

1. Use the egg on a flat, open ocean floor with at least three blocks of water above it. You can also stand on the bottom and run `/summon bellwake:dredgeback ~ ~ ~`, then move clear.
2. Equip a complete matching suit and keep a filled Create backtank in your inventory. Take the drill or run `/give @s bellwake:pneumatic_drill`. Switch to Survival on Easy or harder.
3. Hold the usual mining button with the drill in your main hand and your head underwater. It mines diamond-tier pickaxe blocks, including obsidian. Each normal block mined costs one unit of backtank air plus ordinary breathing and tool wear. Watch the gauge.
4. The Dredgeback patrols until attacked or a nearby diver mines a pickaxe block within 12 blocks. Any tool can provoke it. Creative and spectator players are safe. Move beyond 24 blocks, leave the water or avoid provoking it again for 20 seconds to end the pursuit.

### Wreck patrols

Natural Dredgebacks spawn alone on the seabed outside a generated Bellwake hull, within 16 blocks of its footprint and eight blocks vertically of its keel. The salvage tug, ocean liner, survey submarine, cable layer and paddle steamer qualify. The spawn weight stays at 4. A wreck can be unguarded. Vanilla shipwrecks and player-built ships do not attract guards.

Guards walk the perimeter about five blocks from the hull. They can reverse course if terrain blocks the route. A guard breaks off pursuit beyond 24 blocks from its ship and returns to the nearest part of the patrol. It remembers its ship across saves. Older free-roaming divers remain in the world. Eggs and commands still work away from wrecks. To test a patrol, use an egg on the seabed five blocks out from the side of a generated metal ship.

### Using the drill

A metallic crack signals an ore break. A sputter when you try to drill means you need a charged backtank. The emergency pack cannot power the drill.

Equip the Pneumatic Drill in your main hand. The brass cuff seats on your forearm and the auger hangs low like the Dredgeback’s. Hold the mining button against submerged stone to brace and spin up. The rotating shaft reaches full speed in about 0.4 seconds. Listen for the motor, rock impacts and the air release as you stop. Adjust these sounds under **Players**. Use F5 to watch your diver carry and raise the drill.

### Dodging the Dredgeback

Watch for the Dredgeback to plant its boots, draw the drill back and turn its amber visor red. The rising grind gives you 0.8 seconds to move. Swim sideways across its aim, back out of reach or put a solid block between you and the drill. The Dredgeback commits to its initial direction even if you change course.

A direct hit deals 8 damage (four hearts before protection). The drill retracts over 0.6 seconds. Take that opening to put some distance between you and the suit. It cannot begin another windup for two seconds from the start of the last one.

### Listening for a Dredgeback

Listen for a low groan up to 56 blocks away. A submerged Dredgeback on patrol calls roughly every 29 seconds. Within 24 blocks you can hear its weighted boots strike the floor. At 16 blocks you can hear air pulling through its regulator and escaping through the valves. The drill spins up once at the start of the red visor warning. Move sideways as soon as you hear it.

Adjust **Music & Sounds → Friendly Creatures** for these sounds. Turn on **Show Subtitles** to identify each cue. Your own suit sounds use the separate Players slider.

### Crafting the Pneumatic Drill

| Left | Center | Right |
|---|---|---|
| — | Create Mechanical Drill | — |
| Create Brass Sheet | Bellwake Reinforced Plate | Create Brass Sheet |
| — | Create Shaft | — |

The Dredgeback drops the Mechanical Drill and Reinforced Plate. Both parts can also be made without fighting it.

## Ponder tutorials

In your inventory, hover over an item and hold the Ponder key, **W** by default. Use the scene arrows when an item has multiple lessons. The timeline lets you revisit individual steps. You can also browse the **Create: Bellwake** section of the Ponder Index.

| Start with | Lesson |
|---|---|
| Any Sounder armor piece | Sounder • Swimming between wrecks |
| Any Lineman armor piece | Lineman • Holding depth for repairs |
| Any Breaker armor piece | Breaker • Mining on the seabed |
| Any Sounder armor piece | Building a first diving suit |
| Reinforced Plate | Pressing Reinforced Plates |
| Abyssal Plate or Reinforced Plate | Reinforcing a plate for the abyss |
| Reinforced Seal | Mixing Reinforced Seals |
| Pressure-Resistant Glass | Pressing a pressure-resistant lens |
| Helmet Lamp Assembly, Pressure-Resistant Glass or Lineman helmet | Assembling helmet lamps |
| Twin-Tank Frame | Building a twin-tank frame |
| Breaker helmet, Abyssal Plate, lamp or seal | Building the Breaker helmet |
| Emergency Ascent Module or Twin-Tank Frame | Assembling the emergency module |
| Any suit chestplate or Emergency Ascent Module | Charging two separate air supplies |
| Any Bellwake diving helmet or Pressure-Resistant Glass | [Replacing cracked visor glass](#replacing-cracked-visor-glass) |
| Any Bellwake diving helmet | Fitting Engineer’s Goggles |
| Any Bellwake armor piece | Understanding depth and pressure |
| Emergency Ascent Module | Making an emergency ascent |
| Ore Radar Module | Finding a buried vein with Ore Radar |
| Mob Radar Module | Reading contacts on Mob Radar |
| Pneumatic Drill | Mining underwater with the Pneumatic Drill |
| Pneumatic Drill | Building a Pneumatic Drill |
| Handheld Sonar | Building a Handheld Sonar |
| Hydraulic Claw | Building a Hydraulic Claw |
| Repair Fork | Building a Repair Fork |
| Handheld Sonar | Following a Handheld Sonar bearing |
| Hydraulic Claw | Prying open doors and hatches |
| Repair Fork | Switching circuits with the Repair Fork |
| Pressure Relay | [Controlling underwater machinery with a Pressure Relay](#underwater-relay-station) |
| Sonar, Hydraulic Claw, Repair Fork or Pressure Relay | Opening a flooded cargo hatch |

The first page on each armor piece shows its suit in action. Watch the diver’s eye level against the colored scale. Green is safe, amber means **LIMIT**, and red means **ASCEND**. The scale illustrates the warnings. Your visor shows the current world's rating and your actual depth.

| Suit | Standard warning / maximum | The Long Descent warning / maximum |
|---|---:|---:|
| Sounder | 95 / 105 m | 540 / 600 m |
| Lineman | 104 / 115 m | 1,080 / 1,200 m |
| Breaker | 113 / 125 m | 1,620 / 1,800 m |

Each diving tool opens its own lesson first. Advance one page for the Mechanical Crafter layout. The sonar, claw and fork also have a third page on the shared cargo hatch. In the Sonar example, **Cache 6m  R45°  Y-2** means the barrel is about six blocks away. Turn right until the visor reads **AHEAD**, then look two blocks below eye level. The animation pauses between steps. In the world, each scan lasts nine seconds.

The two incomplete assemblies also open their respective manufacturing lessons. The depth cutaway illustrates relative depths. Read your visor for the actual limit in the current world.

**Upgrading from Bellwake** — Replace the previous mod JAR. The mod name is now **Create: Bellwake**. The internal ID remains `bellwake`, so existing item IDs, recipe references and structure commands stay the same.

## Fitting Engineer’s Goggles

1. Point a powered Create Deployer down at a Depot or belt, with a one-block gap. Select Use mode.
2. Give the Deployer one pair of Engineer’s Goggles. Put an unmodified Bellwake helmet on the Depot or belt. Any of the three suits works.
3. Collect the helmet and check for the green installation line in its tooltip. The goggles are consumed. The helmet keeps its current damage, name, enchantments and lamp setting.
4. Wear the helmet and look at a Create machine to see its normal goggle information. The lamp switch is independent. Removing the helmet removes this source of goggle information.

The installation is permanent. A second pair cannot be installed. The Deployer builds the result from your particular helmet, so the upgrade is described in its tooltip and has no dedicated JEI listing yet.

## First dive

1. With the game closed, replace any previous Bellwake JAR with **create-bellwake-1.21.1-1.7.1-beta.11.1.jar**. Keep just one Bellwake JAR. Install 1.7.1-beta.11.1 and Create on both client and server. Existing Bellwake armor retains its item IDs.
2. Equip the helmet, chestplate, leggings and boots from one suit. Mixing pieces breaks the seal. In Creative, open the **Create: Bellwake** tab with the Sounder helmet icon. The suits are also under Combat, and the Pressure Relay is under Redstone Blocks.
3. In Creative, search for **Backtank** to find Create’s copper and netherite backtanks. In Survival, place a Create copper or netherite backtank on dry ground, drive its top shaft with rotational power and pick it up after it fills. Keep the backtank in your regular inventory, hotbar or offhand. Keep the Bellwake chestplate equipped. Tanks inside bags and shulker boxes are disconnected.
4. Check the visor at top left. The smaller frame puts depth beside oxygen and the lamp switch beneath depth. The display shows the suit, combined remaining air in minutes and seconds, the tool key and the air cost or cooldown. The gauge warns in red at 10% remaining or less. Creative players have unlimited air. Test oxygen consumption in Survival.
5. Craft a tool or take one from Creative. Right-click to use a tool or press **V**. The key chooses a tool in your main hand first, then checks your offhand. If you hold two tools, swap hands with **F** to select the other one. Each tool type has its own cooldown.
6. Press **N** to switch the helmet light. Rebind the keys in Options → Controls → Key Binds → Create: Bellwake.

## Building a suit

Wear all four pieces of the same suit to seal it. The limit for unprotected divers and mixed armor is 100 m. Deep ratings apply when the minimum build height is Y −512 or lower.

| Suit | Standard | Deep | Plate per piece | Extra ingredient per piece |
|---|---:|---:|---|---|
| Sounder | 105 m | 600 m | Copper Sheet | Prismarine Crystals |
| Lineman | 115 m | 1,200 m | Reinforced Plate | Electron Tube |
| Breaker | 125 m | 1,800 m | Abyssal Plate | Piston |

Use fresh iron armor. Crafting a new suit consumes the iron pieces and does not transfer enchantments. Your existing Bellwake suits stay intact. The recipes require no wreck salvage.

- **Chestplate, leggings and boots** — Combine the corresponding iron armor piece with one Andesite Alloy, the plate and the extra ingredient from the table. Add one Brass Ingot for a chestplate. Lineman and Breaker also need one Reinforced Seal per piece.
- **Sounder helmet** — Combine an Iron Helmet, Copper Sheet, Andesite Alloy, Prismarine Crystals and Glass on a crafting table. All four Sounder recipes are unchanged.
- **Lineman helmet** — Combine an Iron Helmet, Reinforced Plate, Electron Tube, Reinforced Seal and Helmet Lamp Assembly on a crafting table.
- **Breaker helmet** — Use the assembly line below. A fresh helmet can receive Engineer’s Goggles after the final press.

## Industrial manufacturing

For one full Lineman or Breaker suit, make four plates of the correct tier, one batch of four seals and one lamp assembly.

| Output | Machine | Inputs |
|---|---|---|
| 1 Reinforced Plate | Mechanical Press over a Basin | 2 Iron Sheets and 1 Brass Sheet |
| 1 Abyssal Plate | Deployer | Apply a Sturdy Sheet to a Reinforced Plate |
| 1 Pressure-Resistant Glass | Mechanical Press over a Depot or belt | 1 Create Framed Glass, available by stonecutting ordinary glass |
| 4 Reinforced Seals | Mechanical Mixer over a Basin | 1 Dried Kelp, 1 Slimeball and 1 Iron Sheet. No heat or fluid required |

### Mechanical Crafter layouts

Read each row from the front of the machine. The lamp uses five Mechanical Crafters in a cross. Omit the corners or use Crafter Slot Covers on them. Route the top and both sides toward the center, then point the center down through the bottom slot. Take the output below it.

**Helmet Lamp Assembly**

| Left | Center | Right |
|---|---|---|
| — | Brass Sheet | — |
| Andesite Alloy | Pressure-Resistant Glass | Andesite Alloy |
| — | Electron Tube | — |

**Twin-Tank Frame**

Point all three left slots toward the right, then point the right column down. Collect the frame under the bottom right slot.

| Left | Right |
|---|---|
| Brass Sheet | Brass Sheet |
| Fluid Tank | Fluid Tank |
| Sturdy Sheet | Sturdy Sheet |

### Sequenced assembly

Put the starting item on a Depot or belt. Aim powered Deployers down in Use mode and supply the components in order. With a single Deployer, swap the held item between passes. Finish with a Mechanical Press. Both sequences run once, with a guaranteed result. The unfinished item carries progress between stations.

| Station | Breaker helmet | Emergency Ascent Module |
|---|---|---|
| Start | Iron Helmet | Twin-Tank Frame |
| Deployer 1 | Abyssal Plate | Mechanical Pump |
| Deployer 2 | Piston | Propeller |
| Deployer 3 | Reinforced Seal | Precision Mechanism |
| Deployer 4 | Helmet Lamp Assembly | Skip this station |
| Mechanical Press | Finished Breaker helmet | Empty, reusable module |

The previous table recipes for the Breaker helmet and Emergency Ascent Module have been retired. Already crafted items keep their IDs and functions. The module still costs the original nine Create parts, including the six used in the frame.

## Emergency ascent

Charge a Create Copper or Netherite Backtank by placing it on dry ground and powering its top shaft. Carry charged tanks in your main inventory, hotbar or offhand and wear your suit chestplate. Bags and shulker boxes disconnect the tanks. The **Emergency Ascent Module** holds a separate reserve.

1. Place the empty module on dry ground. Drive the top shaft until full. Right-click with an empty hand to pick it up. The **Create: Bellwake** Creative tab supplies a charged one.
2. Carry it loose like a backtank. With a sealed suit underwater, press **K** to launch. Rebind the key in Controls under **Create: Bellwake**. In Survival it also launches when the last connected breathing tank runs dry. Removing a tank does not trigger it.
3. Keep an open water column above you. A ceiling blocks launch and preserves the charge. Move clear and press K again for a manual attempt. An automatic attempt retries while the empty tank stays connected. At the first open air, the pack gives you a final upward kick. You burst out of open water and fall back under normal gravity. If an air pocket has less than four blocks of clearance above your standing body, the pack stops at the waterline. Pressure damage still applies beyond the suit rating.
4. Other players can see the orange cylinders and bubble trail during ascent. The pack follows the diver’s local lighting. Its thrust overrides Breaker’s ballast. The module stays in your inventory after launch. Refill it to full before the next dive.

A latch snaps and compressed air fills the pack on both manual and automatic launches. The rush of water follows you until the lift ends, and a splash signals that you reached the waterline. Nearby players can hear all three sounds. An interrupted ascent stops the jet sound without a splash. Adjust **Music & Sounds → Players** or enable **Show Subtitles**.

**Emergency ascent blocked** — Only the diver hears the descending double buzz. Automatic retries stay quiet while the route remains blocked. Manual attempts can repeat the warning once per second. An empty pack, an incomplete suit and an open waterline do not trigger the obstruction warning.

## Connecting Create equipment

The module uses the same stress setting as a Copper Backtank. At the default 4 SU per RPM, a 64 RPM shaft adds 256 SU of load. Connect a comparator to the module. It reads 0 when empty and 15 when full. A Create wrench used while sneaking in Survival picks up the module with its air intact.

Standard Create backtanks work from the inventory and offhand, including Capacity enchantments. To connect other compatible equipment, hold it in the offhand. It must carry Create’s air component and belong to its pressurized air sources tag. Spare add-on armor in the main inventory stays disconnected.

## Exploring the wrecks

**N** toggles the helmet lamp. Aim the pool of light at the seabed or a wreck wall. **V** activates a held Bellwake tool.

For bright inspection in Creative, take the **Creative Inspection Module** from the **Create: Bellwake** tab and keep it in your inventory while submerged in a matching suit. Remove it to check ordinary lighting. The effect is local to the wearer and has no Survival recipe.

Suit footsteps are spaced farther apart. Listen for currents from 24 m down and for hull groans, chain movement and escaping air near submerged hull plating. The Ambience slider controls the new sounds. Low-air alarms take priority.

In new terrain, vanilla kelp and seagrass stop generating deeper than 100 m. Roots at exactly 100 m are allowed. Existing chunks and player-planted vegetation are unchanged.

## Depth and pressure

| Suit | Standard depth | Deep worlds | Underwater movement |
|---|---:|---:|---|
| Sounder | 105 m | 600 m | Fastest swimmer |
| Lineman | 115 m | 1,200 m | Agile swimmer with depth hold |
| Breaker | 125 m | 1,800 m | Weighted for rapid descent and seabed salvage |

**Without a complete matching suit, the limit is 100 m in every world.** Mixed armor, a missing piece and Water Breathing give no extra pressure protection. In Survival and Adventure an amber warning appears at 90 m. At 101 m it turns red. Stay beyond the limit for 20 consecutive ticks and you take damage. Creative and Spectator are exempt.

Deep ratings apply where the minimum build height is Y −512 or lower, including The Long Descent’s deep oceans. The visor shows the active limit. In Survival and Adventure, **LIMIT** warns you at 90%. **ASCEND** means you have exceeded the rating. Get back to the rated depth or shallower within one second to avoid damage.

**Suit creaks** start when you reach 75% of your active rating. At first you hear occasional soft clicks and plate movement. Near the limit, the metal groans about every four to five seconds. Beyond the rating, the creaks get louder and come roughly every two to three seconds. The effect levels off at 125% of the rating and falls silent as you rise below 75%. Sounder has the lightest tone, Lineman sits in the middle and Breaker sounds heavier.

The creaks are private to the diver. They carry the subtitle **Diving suit creaks under pressure** and leave the start of each depth or oxygen warning clear. They do not affect suit durability or change when pressure damage starts.

**Helmet alarms** work with all four matching pieces, even without a connected tank. Only the wearer hears them. You can test them in Creative without taking pressure damage. They work with the HUD hidden.

| Visor | Sound | When it stops |
|---|---|---|
| LIMIT | One low chime as you reach 90% of the rating | The chime plays once. Bobbing at the boundary cannot retrigger it for two seconds. |
| ASCEND | Three urgent siren blasts immediately above the rating, repeating every three seconds | Return to the rated depth or shallower. Passing back through amber does not trigger another chime. |

For example, in a standard world Sounder chimes at 95 m, stays amber through 105 m and sounds the siren at 106 m. Leaving the water or breaking the suit seal stops the helmet alarm. The oxygen alarm runs independently. Adjust **Music & Sounds → Players** or enable **Show Subtitles**.

Depth is the whole number of metres from your eyes to the surface of the connected water. A shallow underground pool can be safe even at the bottom of the world. An elevated reservoir can still be deep enough to damage your suit. The gauge reads zero in dry rooms.

In a flooded wreck, the gauge follows water through openings, including submerged breaches on lower decks. A roof alone offers no pressure protection. A sealed chamber uses the highest water it can reach inside. Opening a passage to the ocean can change the reading immediately. Emergency ascent still needs a clear path straight up.

The search uses loaded chunks only. Very long or deep tunnels can exceed the local search around an obstruction. In that case the gauge uses the highest connected water surface it found. The pressure estimate starts at 1.0 atm and rises by 0.1 atm per meter. It measures the surrounding water pressure independently of the air in your tank.

Every 20 consecutive ticks beyond the rating, a diver takes **one heart** of damage, **two hearts** at 10% or more beyond the limit, or **three hearts** at 25% or more. Armor and shields do not block pressure. Returning to the rated depth resets that timer. Creative and spectator players take no pressure damage. An open suit shows **OPEN** and loses the seal needed for backtank breathing and tool use.

If you load an old save underwater, check your depth immediately. Old armor keeps its item IDs. Obtain the three tools separately. No items are automatically added to your inventory.

## Replacing cracked visor glass

A sealed suit’s visor cracks on the first whole meter past its depth rating, even during the one-second grace period for health damage. New branches spread at 5%, 10%, 15%, 20% and 25% beyond the rating. For a Sounder in The Long Descent the six stages start at **601, 630, 660, 690, 720 and 750 m**.

**Listen for the glass.** Each new stage has its own sound. A small snap grows into a series of sharp cracks as fractures spread. Only the wearer hears it. A sudden drop across several stages plays just the deepest stage. Holding depth, ascending or putting a damaged helmet back on will not repeat the sound. A replacement lens starts fresh.

Adjust **Music & Sounds → Players** to change the volume. With subtitles enabled, look for **Visor glass cracks**, **Cracks spread across visor** and **Visor glass splinters**.

Each helmet remembers its worst stage through ascent, equipment changes and world reloads. Hover over the helmet to check its condition. You can test cracks in Creative. Spectators and incomplete suits never accumulate new cracks. While your eyes are underwater in a complete suit, a damaged visor shows **LEAK** beside the lamp. Droplets run down the fractures and water collects at the bottom edge. The water clears on surfacing. The same cracks leak again on your next dive.

**Listen for water after the glass cracks.** Stages 1 and 2 produce isolated drops. At stages 3 and 4 the drops turn into short trickles. At stages 5 and 6 you hear bursts of spray. The sounds grow louder and more frequent with each stage, from about one drop every four seconds to a burst roughly every second. Unlike the depth alarm, the leak follows the damaged lens into shallow water.

Only the wearer hears the leak. Surfacing, breaking the seal or replacing the lens stops the sound. Adjust **Music & Sounds → Players** or enable subtitles for **Water drips inside helmet**, **Water trickles through visor** and **Water sprays through visor**. The leak pauses briefly when an oxygen or depth warning starts.

Each stage adds one sixth to the normal air cost of underwater breathing. A stage 3 visor uses 50% more air. Stage 6 uses twice as much. With 720 units of air your estimated breathing time falls from 12 minutes to 8 minutes at stage 3 and 6 minutes at stage 6. The helmet tooltip shows the increase rounded to the nearest percent. Tool costs, pressure limits and armor durability stay the same. Creative players can see the leak without spending air. The emergency module keeps its own reserve.

A replacement lens stops the leaks and restores normal air use immediately.

1. Use a Mechanical Press on one Create Framed Glass to make **Pressure-Resistant Glass**.
2. Put the cracked helmet on a Depot under a powered, downward-facing Deployer. Leave one empty block between the machines.
3. Set the Deployer to **Use** mode and give it one Pressure-Resistant Glass. One cycle replaces the whole lens. The helmet keeps any fitted goggles, lamp setting, custom name, enchantments and existing armor wear. Intact helmets consume no glass.

Hold **W** over a helmet or Pressure-Resistant Glass and select **Replacing cracked visor glass** to watch the repair.

## Finding a wreck

New wrecks are built from individual blocks. The ships have no decorative coral. Explore a new stretch of ocean to see the updated designs. Older ships keep their layout. Each ship has a flooded opening on the port side, to your left when looking toward the bow from aboard. You can enter without mining or carrying a special tool.

| Wreck | Length in blocks | Port entrance | Clear width × height |
| --- | ---: | --- | ---: |
| Salvage tug | 63 | Gouge below the wheelhouse, forward of the raised 07 | 4 × 3 |
| Ocean liner | 109 | Waterline beside the hanging chain | 3 × 2 |
| Petrel | 71 | Split behind the sail | 5 × 3 |
| Spindle | 89 | Torn side below the forward drum | 3 × 2 |
| Marigold | 75 | Ochre loading frame ahead of the paddle wheel | 3 × 3 |

### Revised Beta 10 ships

Targeting and outlines follow the individual parts of each interior fitting, paddle hub, reel and crane in all four directions. The gaps between chair legs and beneath tables stay open. Movement uses exact boxes for rectangular parts and 1/64-block slices for rounded parts. Existing fittings get the new hitboxes when you reload the world.

Use newly generated ocean chunks to see the revised ships. Existing wrecks stay as built. Use the same Beta 11.1 JAR on both client and server because this version registers additional wreck blocks.

| Wreck | Details to look for |
| --- | --- |
| Ocean liner | The rounded navigation shelter sits above a wraparound bridge. Look for a purser’s desk inside the atrium, laid tables and red chairs in the dining saloon, and chart desks in the cabins. |
| Salvage tug | A circular exhaust stack rises behind the wheelhouse. The open side leads to a machine shop with a vice, tool cases, cable drum and suspended cabinets. |
| Petrel | The sail has rounded ends and an observation band. The control room has hydrophone displays, blue seats, gauge banks and specimen racks. |
| Spindle | The curved bridge overlooks the cable deck. The telegraph workshop has paired receivers, splicing tools, copper spools and testing benches. |
| Marigold | Twin round stacks stand behind the pilot house. Inside are a ticket grille, a dining area and a piano on a stage framed in red and brass. |

The ship’s wheel, gauges, instruments, cabinets and empty lamp cages are decorative. The same 20 chests and their original loot remain across the five ships. The sealed compartments still open through their pressure relays. All interiors stay flooded and unlit.

### Building with angled hull plating

Aiming through the open part of a slope or corner lets you select the block behind it. The highlight traces the metal edges, including the fitted joints on generated ships. Swimming and walking use 1/32-block collision steps. The same shapes apply on land and underwater. Existing block-built wrecks update in place. Older single-mesh ships keep their original hitboxes.

Put one **Iron**, **Rusted**, **Ochre**, **Ivory** or **Verdigris** hull plate in a stonecutter to get one matching piece. All 20 profiles come in all five metals. They can be waterlogged and recovered with an iron pickaxe. In Creative, search the Bellwake tab for **Hull**.

For a pair, place both halves while facing the same way. The thin and thick pieces meet along a half-block edge. Each is a separate block.

| Shape | Placement |
| --- | --- |
| Slope and inverted slope | Rise one block in one step, or turn the slope upside down under a deck. |
| Corner and rounded corner | Use the straight diagonal at a sharp bend or the three smaller faces around a rounded stern. |
| Triangular corner | Set the three-point face where the plating narrows and slopes at the same time. The inner corner fills the adjacent recess. Use the inverted versions below the waterline. |
| Shallow slope | Place the thin piece near you and the thick piece directly behind it for a one-block rise over two blocks. Use the same order for the inverted pair. |
| Steep slope | Stack thin above thick to rise two blocks in a single block of horizontal space. For an inverted slope, put thin below thick. |
| Left and right tapers | Stand outside the hull. Place the thick piece to the left of the thin piece for a left taper, or to its right for a right taper. Both pieces must have the same handedness. |

On wrecks, some plates join several slopes in the same block. These fitted pieces drop a matching full plate when mined with an iron pickaxe. Only the 20 standard profiles per metal appear in the Creative tab and stonecutter.

The new hulls appear in newly generated chunks. Existing wrecks retain their original blocks.

Back up your world before upgrading. Older versions lack the new section blocks. Restore the backup if you need to go back to an earlier build.

**All five wrecks are unlit.** Natural daylight can reach the deck, portholes and hull breaches. Bring a helmet and press **N** before entering the enclosed compartments. A wreck’s Pressure Relays still control hatches, but their indicators stay dark. A relay that you craft or place yourself still lights up when powered.

New wrecks check the floor across the hull, including the carved ocean floor in The Long Descent 3.9.5. Earlier wrecks keep their original layout and height. To see the fix for floating hulls, explore an ocean where the ships have yet to generate.

With structure generation enabled, explore **new ocean chunks** in the Overworld. Previously explored seabeds stay as they were. Back up an existing world before changing mods. The tug needs enough water above its stack. The liner only appears in deep ocean biomes. All five need a fairly level patch of seabed. Long stretches of shallow water can be empty.

With cheats or operator permission, use any of these commands and head for the reported X and Z coordinates. Dive from the surface. The command locates the starting chunk, which can be several blocks away from the nearest entrance.

    /locate structure bellwake:survey_submarine
    /locate structure bellwake:cable_layer
    /locate structure bellwake:paddle_steamer
    /locate structure bellwake:salvage_tug
    /locate structure bellwake:ocean_liner

On seed **0** in a fresh Normal world with the versions above, try the submarine at X −344, Z −1384, the cable layer at X 1816, Z −1256, the steamer at X 1160, Z −1208, the tug at X −1384, Z −536 or the liner at X −1384, Z −344. Terrain and structure mods can change these sites.

Handheld Sonar detects Bellwake wrecks within 48 blocks of the hull bounds when the center chunk is loaded. You can ping a ship from either end and follow the marker to its center, even when that marker is more than 48 blocks away. The other three contacts show nearby containers. Keep enough air for the return journey. The interiors are flooded, including the cabins and the purser’s vault.

Each new ship has an iron hatch. Use the Repair Fork on its adjacent relay or the Hydraulic Claw on the hatch. Leave it open until you swim back out. Each wreck has a journal. You can read them in any order.

### Petrel · Survey submarine

Look for the twin periscopes and yellow hull. Slip through the port-side tear behind the sail or descend through the sail itself. Follow the ring frames to the starboard hydrophone desk for *The Fourth Chime*. The other two chests are in the machinery space and beneath the control room floor.

### Spindle · Cable layer

Two ochre cable drums and a stern gantry stand over a green hull. Swim into the torn port side below the forward drum. White insulators flank the cable hold. Check the machinery space, the stores and the locker between the drums. The bridge holds *Last Circuit*.

### Marigold · Paddle steamer

Enter the open loading door just forward of the port paddle wheel for the engine room. Swim aft to the broken gallery for the ballroom. The checkerboard ballroom has a piano and a strongbox under the floor. Look for *One Way Only* by the ticket desk. Three more chests are in the engine room, private cabin and bridge.

### Salvage tug

Look for a 63-block hull with a yellow wheelhouse, striped stack and a crane over the stern hatch. Swim in through the torn side or a deck opening. A shaft near the forward bulkhead leads up to the bridge. The three chests are in the forward hold, the engine room and the bridge. Use a Repair Fork on the Pressure Relay across from the twin boilers to move the inspection flap.

### Ocean liner

Look below the bridge on the port side of the 109-block liner. Follow the lower row of portholes to a hanging chain. Beside it is a gap three blocks wide and two blocks high, just under the dark trim at the ship’s original waterline. The whole ship is submerged. Swim straight in over the mosaic floor, then rise through the flooded atrium to the upper galleries.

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

Press **E** in Creative mode and look for the Sounder helmet tab labeled **Create: Bellwake**. If your modpack has several pages of tabs, use the arrows above the inventory to find it.

The first three rows hold diving gear, tools, modules, components and the Dredgeback Spawn Egg. The charged Emergency Ascent Module occupies the last slot in row three. You can place it to refill it.

The Pressure Relay starts row four. The five full plates come next, followed by the angled blocks grouped by finish in the same order. Each finish has 20 shapes, with the two halves of each slope or taper side by side in the list. All 133 entries belong to Bellwake. Unfinished assemblies appear only during production.

Creative mode supplies unlimited air. To test the oxygen gauge and alarm, search for **Backtank** in the Creative inventory. Carry a charged Create backtank in your inventory, keep the Bellwake chestplate equipped and switch to Survival before diving.

## Darkness inside a wreck

In The Long Descent’s deep oceans, swimming under a solid deck used to make the sea outside the windows turn bright blue. Bellwake now keeps the depth effect active in flooded rooms, even with your helmet light off. It uses the hull blocks already in the world, so you can revisit an existing wreck. No new chunks are needed for the lighting fix.

This behavior follows The Long Descent’s ocean dive fade setting. Night Vision and Conduit Power can still improve visibility. Ordinary shallow water keeps its usual daylight. To check the fix, switch the lamp off with **N** and swim from open deep water into the bridge. Look out of the windows for several seconds. The water should stay dark. Turn the lamp back on to inspect the room.

## Helmet lights

Press **N** to switch the lamp on or off. Each helmet remembers its setting. It works underwater and in dry compartments with both hands occupied, even without a complete suit or a charged tank. The lamp uses no air.

Each helmet keeps a bright level-14 spot up to four blocks ahead. Softer lights follow your aim farther out and to the sides. Sounder has the longest, narrowest beam. Lineman balances width and distance. Breaker spreads the most light across the deck.

Aim at a chest or a Create machine to see its normal textures and animation. Each part of the beam stops on your side of solid surfaces. Minecraft handles the light spreading around corners and through glass. Expect soft edges and block-sized steps as you turn. The three beams share Minecraft's normal light color.

Nearby players with this build can see the light. Each client tracks up to four active helmets within 32 blocks, prioritizing the camera wearer. Taking off the helmet removes its light. The effect is local to the client and never replaces air, water or blocks, so it leaves saved lighting and mob spawning unchanged. The normal water fog and The Long Descent's darkness still apply outside the lit area.

## Bubbles and sediment

Land underwater in a complete suit to kick up a cloud around both boots with the landing thud. Faster descents throw up more sediment, and the weighted Breaker makes the largest plume. Each boot picks up the color of the block it lands on. Nearby divers can see the burst too.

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

Other players nearby hear footsteps and tools. Steps follow distance traveled on the seabed. Sediment puffs accompany each step. Sneaking softens them. Floating, riding and sprint swimming disable them. The tool sound starts when the server accepts an action. Each breathing sound has two variations and each footstep has three. Use Music & Sounds → Players to adjust these effects and enable Show Subtitles for captions.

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

The timer estimates how long your combined air supply will last underwater at the current visor damage stage. Using a tool also spends air. The gauge reads the synchronized Create air values and capacities of all connected tanks, including empty tanks and Capacity upgrades. Its scale represents the fraction of total capacity left. Swapping tanks can change both the time and the fraction. The red warning starts at 10%.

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

An intact sealed suit uses one unit of Create air per 20 submerged ticks when you need to breathe. A fully cracked visor uses one unit every 10 ticks. The lowest filled tank drains first, then the next. Capacity enchantments and Create's capacity settings apply. Other Create tools can share the same supply. Surfacing restores your normal breath. Recharge tanks with Create machinery. When the tanks run out the usual Minecraft breath meter takes over, so leave time to resurface. Tools also use air on land. Movement bonuses keep working with an empty tank.

Use the usual swim and sprint controls. Hold Jump to rise and Sneak to descend. The following speed values are bonuses to the NeoForge swim attribute. Actual speed depends on swimming pose, currents, equipment and other effects.

| Suit | Swim | Submerged mining | Other effects |
|---|---:|---:|---|
| Sounder (green) | +90% | +0.35 | Fastest swim speed and quick changes of depth. |
| Breaker (orange) | +8% | +0.80 | +0.80 knockback resistance. Release Jump to drop quickly even during a sprint-swim. Sneak speeds up the dive. Hold Jump to brake and rise. |
| Lineman (blue) | +75% | +0.55 | Release vertical controls and stop sprint-swimming to hold depth once your speed settles. |

## Using the tools

**Handheld Sonar.** Ping to locate up to four contacts in loaded chunks within 48 blocks. The nearest registered wreck takes priority. Other returns are container blocks such as chests and barrels. Distances and bearings update for nine seconds. Turn left for L or right for R until the display says AHEAD. Y−6 means six blocks below eye level. The scan doesn't read inventory contents. By default it recognizes all five Bellwake vessels, vanilla shipwrecks and beached wrecks. Additional structures can join the `bellwake:wrecks` structure tag.

**Hydraulic Claw.** Aim directly at a closed iron or copper door or trapdoor within ordinary interaction reach and press V. The claw opens it without destroying the block. Both door halves move together. Normal redstone updates can close it again. The bellwake:hydraulic_hatches block tag can include additional doors with an open property.

**Repair Fork.** Aim at a Pressure Relay, copper bulb, lever, button or Create powered latch and press V. The fork operates the targeted device. To build a flooded power station, place a Pressure Relay touching a redstone lamp or iron door. Pulse the relay once to supply a continuous level-15 signal, then pulse it again to switch it off. The relay supplies redstone power. A Create drivetrain still needs a source of rotation.

## Underwater relay station

Hover over the Pressure Relay and hold **W** for the control station. Advance one page to see the flooded cargo hatch.

1. Place an iron trapdoor and a redstone lamp against opposite sides of a Pressure Relay. Each must touch a face of the relay. No dust is needed between them.
2. Wear a complete diving suit and carry a charged backtank. Aim the Repair Fork at the relay and right-click or press **V**. The lamp lights and the hatch opens. Both stay on until you switch the relay off again.
3. Put a Create Clutch on top of the relay. Align its shaft with an independent source of rotation on one side and the machine on the other. The lesson uses a Creative Motor. In Survival, connect a water wheel or another rotating shaft.
4. To reverse the output instead of stopping it, stop the drive and replace the Clutch with a Gearshift on the same axis. Restore rotation and toggle the relay.

| Relay | Lamp and hatch | Clutch output | Gearshift output |
|---|---|---|---|
| Off (0) | Dark and closed | Turns with the input | Turns with the input |
| On (15) | Lit and open | Stopped | Turns in reverse |

The Clutch and Gearshift are alternative setups. The relay controls the transmission while the input shaft keeps turning. If a wreck relay has a broken indicator, check the hatch or a nearby lamp to see whether power is on.

## Crafting

### Mechanical Crafters

All four tools have dedicated Create recipes. Face the crafters and read each row from left to right. Leave out the crafter wherever you see a dash. Point each outside arrow toward the middle of its row. Both center arrows point down. Put a Depot under the bottom center crafter and drive the wall from the side with a cogwheel.

| Tool | Top row | Bottom row |
|---|---|---|
| Pneumatic Drill | Brass Sheet / Mechanical Drill / Brass Sheet | – / Reinforced Plate / Shaft |
| Handheld Sonar | Brass Ingot / Compass / Brass Ingot | – / Prismarine Crystals / Shaft |
| Hydraulic Claw | Iron Ingot / Piston / Iron Ingot | Andesite Alloy / Shaft / Andesite Alloy |
| Repair Fork | Copper Sheet / Electron Tube / Copper Sheet | – / Shaft / – |

These recipes work even when **Allow Regular Crafting in Crafter** is disabled. Each tool's second Ponder page walks through its layout. The drill and sonar use five crafters each, the claw uses six and the fork uses four.

### Crafting table

Pick up a Create Shaft to unlock the sonar, claw and fork recipes. Pick up a Mechanical Drill to unlock the Pneumatic Drill. The table recipes use the same ingredients arranged in three rows.

| Tool | Top row | Middle row | Bottom row |
|---|---|---|---|
| Pneumatic Drill | – / mechanical drill / – | brass sheet / reinforced plate / brass sheet | – / shaft / – |
| Handheld Sonar | – / compass / – | brass ingot / prismarine crystals / brass ingot | – / shaft / – |
| Hydraulic Claw | iron ingot / – / iron ingot | andesite alloy / piston / andesite alloy | – / shaft / – |
| Repair Fork | copper sheet / – / copper sheet | – / electron tube / – | – / shaft / – |

The Pressure Relay recipe is shapeless. Combine a copper bulb, redstone dust and a Create electron tube. Pick up the electron tube to unlock it.

## Quick test with commands

Equip the following set, charge a Create backtank and enter Survival. Swap sounder for breaker or lineman to try the other suits.

    /give @s bellwake:sounder_helmet
    /give @s bellwake:sounder_chestplate
    /give @s bellwake:sounder_leggings
    /give @s bellwake:sounder_boots
    /give @s create:copper_backtank
    /give @s bellwake:pressure_relay
    /give @s bellwake:ore_radar
    /give @s bellwake:mob_radar
    /give @s bellwake:pneumatic_drill
    /give @s bellwake:sonar
    /give @s bellwake:hydraulic_claw
    /give @s bellwake:repair_fork

## Verification

The isolated server runs used simulated players. The lighting and sound checks ran offscreen. The complete modpack, live multiplayer movement and the in-game appearance of the new equipment still need a gameplay check.
