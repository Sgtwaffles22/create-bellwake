# Create: Bellwake 13.15.Beta

**Minecraft Java 1.21.1** · **NeoForge 21.1.269** · **Create 6.0.10** · **Java 21**

[First dive](#first-dive) · [Suit recipes](#building-a-suit) · [Diving bell](#diving-bell) · [Stations](#breakwater-station) · [Breach response](#stopping-a-breach) · [Salvage](#exploring-the-wrecks) · [Sound levels](#bell-and-ocean-sounds)

Start at Breakwater on the coast. Bring a charged Create backtank, put on a complete suit and board the crane’s bell. Read the [station logs](#the-station-logs) for leads on better gear.

Create is required. Terra Profunda 7.x is optional and adds the deep basins and trenches used by Bathyal and Trench. Bellwake uses the Terra terrain API when present. Terra Core is included in Bellwake.

## Underwater station upgrades

Look on the far side of the pressure gate at **Sounding**, **Bathyal**, **Trench** or an **abandoned laboratory**. In newly generated stations, one crank feeds a caged Reserve Flywheel at the bilge. A second crank sits behind a Black Box Reader on a desk. Check the emergency stores or the lab spares for a pair of Hull Bands. A pump on the opposite side of the partition still has its own drive.

Explored stations keep their existing blocks. You can move a pump's hand crank out one block and put a flywheel in the gap. Keep the original pump in place to preserve its room survey. Set a reader on a clear desk, leaving space to reach the rear shaft. A repaired laboratory from Beta 13.14 can accept a Station Charter. Work in a backup of your world if you intend to switch back to an older version.

### Run a bilge on stored rotation

[Flywheel](../previews/Reserve-Flywheel.png) · [Pressure console](../previews/Pressure-Reserve.png) · [Reinforced window](../previews/Hull-Bands.png)

1. Place a **Reserve Flywheel** with its axle aligned directly with the pump socket. Fit a Hand Crank to the exposed end or connect a powered Create shaft. Allow 4 SU per RPM for the wheel in addition to the pump and other loads.
2. Turn either way. A continuous 32 RPM fills the wheel in 30 seconds. Right-click for the charge and remaining run time. You can also use Engineer’s Goggles, a comparator or the room’s Pressure Control Console.
3. Stop the drive. A wheel directly against a bilge waits until the room has water to drain **and** the breach is sealed. Replace the missing hull or patch the opening. The wheel starts the pump automatically, giving the paired gate time to start opening once both sides are safe. An open hole keeps the reserve in standby.
4. The output runs at **16 RPM** in the last driven direction. A full wheel supplies up to **128 SU** of additional load for **30 seconds**. A redstone signal holds the brake. Apply it before reversing the drive. A long flood may still need more rotation.

On a general shaft without an adjacent bilge the wheel takes over on loss of rotation, even if the downstream machines are idle. A second wheel can transmit this rotation. It cannot store a new charge from another reserve. A comparator rises from 0 to 15 with the charge. Use a Create Redstone Link to put a readiness lamp at the boarding pad.

### Reinforce the hull

Use one **Hull Band** directly on an intact Observation Window or iron, ivory, ochre, verdigris or rusted hull plating. Brass straps show which blocks are covered. Reinforce each pane separately. The band absorbs the next damaging hit and breaks with a metallic snap. An impact that the shutter stops leaves the band intact. A plate also gains blast resistance while braced.

After a hit, fit a fresh band. Repair a cracked pane with Pressure-Resistant Glass first. Mining a reinforced block does not refund the band. There is no passive damage from spending time at depth.

### Commission a research station

[Restored archive](../previews/Restored-Archive.png)

1. Tune the Hydrophone to **Distress** and [recover the archive](#recover-the-archive). Both rooms must be dry, equalized and permanently repaired. Check the gate, both pumps, damaged glass and temporary patches.
2. Keep the bilge beside the archive turning. Use a **Station Charter** on the opened archive. The archive glows and records the first keeper’s name. The next Hydrophone sweep finds this lab on **Stations** at its docking collar. The original Echo Lens reward is available once.
3. Continue running the archive-side pump to compress up to **600 seconds of air**. At 32 RPM the bank fills in 30 seconds. Right-click the archive empty-handed for the keeper and reserve. A comparator reads 1 when commissioned and empty, up to 15 when full.
4. Right-click with a single Create Copper or Netherite Backtank in hand. The tank draws only the air it can hold. Stored air is available without shaft power. A new breach suspends service until repairs and drainage are complete.

The keeper and air supply persist in that dimension. The station remains shared. Other divers can refill and repair it. A charter does not grant land protection, restore mined blocks or prevent damage. Keep the original archive and its surveyed pumps in place.

### Recover the five crew recordings

[Black Box Reader](../previews/Black-Box-Reader.png) · [Playback and transcript](../previews/Playback.png) · [Complete collection](../previews/Library.png)

Use a recovered black box on a **Black Box Reader**, then turn its rear Hand Crank or shaft. The spring needs 256 RPM-ticks, or eight ticks at 32 RPM. The deck keeps a copy once wound and plays for 14.4 seconds even if you let go. You keep the original, so you can take a set of recordings home. Pick a reader you intend to keep in place. Breaking the deck removes its local copies.

Right-click empty-handed for a transcript, a moving waveform and five reel slots. An empty slot gives a search clue. Select a stored copy and **Wind & play** for another pass. **Stop** cancels winding or playback. A comparator outputs 15 during playback and the number of stored recordings at rest. Nearby players can hear the deck. For volume use **Esc → Bellwake Sounds → Black boxes** and Minecraft's **Jukebox/Note Blocks** setting.

| Reel | Recording | Search here |
| --- | --- | --- |
| 1 | Towline | Salvage tug, bridge |
| 2 | A Pencil Mark | Ocean liner, purser’s safe |
| 3 | Through the Hull | Petrel survey submarine, listening post |
| 4 | Loose End | Spindle cable ship, cable office |
| 5 | Return Passage | Marigold paddle steamer, ticket booth |

Look in newly generated wrecks for a full set. Containers that already rolled their contents keep them. Hold **W** over a recording for the reader tutorial. The [bell’s breakaway coupling](#release-the-diving-bell) is a separate rescue fitting.

### Five Create recipes

Use five Mechanical Crafters in a plus sign. Aim the top, left and right into the middle, then aim the middle and bottom down into an output. Read the table from the front. The recipes are directional.

| Output | Top | Left | Centre | Right | Bottom |
| --- | --- | --- | --- | --- | --- |
| Reserve Flywheel | Clutch | Brass Sheet | Flywheel | Shaft | Reinforced Plate |
| 6 Hull Bands | Brass Sheet | Iron Nugget | Reinforced Plate | Iron Nugget | Iron Sheet |
| Station Charter | Paper | Brass Sheet | Compass | Electron Tube | Paper |
| Breakaway Coupling | Chain | Sturdy Sheet | Clutch | Reinforced Seal | Brass Sheet |
| Black Box Reader | Electron Tube | Cogwheel | Precision Mechanism | Amethyst Shard | Brass Casing |

## Automatic window shutters

Install an **Emergency Shutter** directly above a connected bay of Observation Windows. Leave the front socket facing the aisle. It runs automatically, including on an existing installation. A spring moves one row in 32 ticks (1.6 seconds). A Create crank or shaft in either direction helps it move faster. A two-row bay takes 3.2 seconds on springs or about 1.1 seconds at 32 RPM, plus a short sensing delay.

- A crack or a temporary patch brings down the blind over that bay. A surveyed Bilge Pump also closes the other blinds in that compartment during a flood or hull fault.
- Use Pressure-Resistant Glass on cracked glass. Replace missing panes or plates, then power the Bilge Pump to drain any water. Shutters protect glass that is still in place. A missing pane needs a replacement or patch.
- After a permanent repair the blinds lift on their own once the room is dry. If they stay down, check the console’s **Resume automatic** option, local manual holds, redstone and any remaining patches.
- Once both sides are safe, start the paired Pressure Gate with either bilge or the lower shaft. You can release the crank after the opening stroke starts. A new breach reverses the gate.

The diving bell’s **roof hatch** still follows its powered pressure cycle.

## Listening for a station

Find a [Hydrophone](../previews/Hydrophone.png) in a new Breakwater station or build one. Fit a Create Hand Crank on the **rear** socket and give it one turn. Right-click the receiver with an empty hand to read the bearing, range and depth. A hand-powered sweep finishes even after the handle stops. Read it within eight seconds of the return.

To change bands, sneak and right-click with an empty hand, use a held Hand Crank on the front face, or stop and restart the rear crank before the previous reading expires. When using a held crank, sneak to tune backwards. A continuous rear shaft keeps the dish tracking. A comparator gives 1–15 while there is a powered contact, with a stronger signal at shorter range. It drops to zero when power stops. Feed this to a Create Redstone Link to run a remote lamp or bell.

| Band | Maximum range | What to look for |
| --- | ---: | --- |
| Stations | 3,072 m | The nearest regular station or restored lab beyond 24 m |
| Wrecks | 3,072 m | One of the five metal wrecks |
| Distress | 6,144 m | A research station awaiting a charter |
| Freight | 2,048 m | A sealed case on a cargo sled |
| Life | 112 m | A nearby Dredgeback or unidentified contact |

The four structure bands measure horizontal distance. Life listens in three dimensions, in loaded water. Get within 24 horizontal blocks or hold an **Echo Lens** in your off hand for exact coordinates. A bearing of 0° is north and 90° is east.

### Recover the archive

Look in newly generated ocean chunks for a rusted station with two floor wells. With commands enabled, use `/locate structure bellwake:abandoned_station`. The east well leads to a dry room. Read the journal on the lectern and take the spare panes from the nearby barrel. The gate isolates the flooded west lab.

1. Swim underneath and enter the west well. There is a second barrel of spares on this side.
2. Find the two missing panes in the north or south wall. Right-click the Bilge Pump to get a leak position. Replace **both** panes. A temporary patch can buy time, but the archive checks the permanent seal.
3. Turn the crank on the flooded side or connect a shaft. Watch the gauge drop. [The flooded room](../previews/Flooded.png) becomes [a dry passage](../previews/Restored.png) once the pump finishes.
4. Keep the pump turning. Right-click the [brass archive](../previews/Archive.png) just above the journal barrel next to the pump. It opens once and gives an Echo Lens and supplies. Read the second journal before you leave.

### Lift a sealed load

Follow the Freight band to a [cargo sled](../previews/Cargo.png), or use `/locate structure bellwake:sunken_cargo` with commands enabled. The horizontal coordinates point to the central case. Mining the case destroys it without releasing its contents.

1. Fit the **Salvage Locker** and **Salvage Claw** at the home winch. Keep three empty locker slots for the recovered stacks.
2. Line up the center of the bell directly above the lifting eye. Brake within six blocks and leave Create rotation running. As pilot, select **Lower claw**. The bell carries one sealed case at a time.
3. Raise the bell to the upper stop and park a crane back at its home position. Fit a [Recovery Winch](../previews/Recovery.png) directly against a horizontal side of the winch base. Drive the recovery unit’s rear shaft. At 32 RPM it takes 3.2 seconds to release the cargo.
4. Right-click the Recovery Winch for status. Its comparator reads 1 for a waiting load, 2–14 during recovery and 15 for three seconds on delivery. If it waits at 14, check the locker space. The load stays sealed until there is room.
5. Collect 2–4 **Hadal Alloy** along with machinery supplies and a valuable material. Craft a **Hush Coil** and use it on the parked bell’s winch to damp the cabin drive. Sneak and right-click the winch with an empty hand to remove it.

### Two knocks

The outer panes sometimes sound twice. A deep sonar pulse can draw a delayed reply, and the Trench gauge can rise briefly while the room stays dry. Check the alarm and water readings before starting the pump.

Below 1,000 m the **Hollowray** follows underwater lights, machinery and sonar. Watch for a bubble trail or a shadow crossing a beam. When its feelers flare amber, move sideways or stay inside the bell. Its charge follows the direction it chose at the warning. A Hush Coil quiets the bell motor. Lamps and sonar can still give you away.

### Workshop recipes

Arrange five powered Create Mechanical Crafters in a cross. Turn the outside arrows inward and aim the center column down toward the output. Hold **W** over the items to see the new lessons.

| Result | Top | Left | Center | Right | Bottom |
| --- | --- | --- | --- | --- | --- |
| Hydrophone | Compass | Brass Sheet | Electron Tube | Brass Sheet | Andesite Casing |
| Recovery Winch | Chain | Sturdy Sheet | Rope Pulley | Sturdy Sheet | Reinforced Plate |
| Hush Coil | Echo Shard | Hadal Alloy | Precision Mechanism | Hadal Alloy | Reinforced Seal |


## Compartment pressure

New Sounding, Bathyal and Trench stations have a spring-loaded Pressure Gate between the moon pool and the main room. Each side has a Bilge Pump, a Brass Pressure Gauge and an Emergency Beacon. Trench also has a separate vault pump. Existing stations keep their layouts.

**Before a dive**, open the barrel under the Pressure Control Console. Each new underwater station has two Emergency Repair Kits, two pieces of Pressure-Resistant Glass and an Observation Window. Keep the kits in your hotbar. Carry a charged Create backtank and wear a suit rated for the dive.

### At the pressure console

[See the console](../previews/Console.png) · [See a warning in the survey hall](../previews/Alarm.png)

Right-click the three-button console. The arrows select one of up to eight loaded pumps within 24 blocks. Each screen shows one compartment’s pressure, flooding, weakest seal, pump RPM and shutter count. The first reading favors the most urgent alarm. While the panel is open it stays on your chosen room. Watch the alarm count in the top left.

- **Test alarm** flashes the lights and sounds the warning twice in six seconds. The room stays dry and the gate stays open. A real alarm takes priority.
- **Close shutters** requests protection for the whole room. The blinds move on spring power. Front cranks and shafts speed them up. **Resume automatic** releases that request. A local crack, patch, redstone signal or manual hold can still keep a blind down.
- **Damage** gives the coordinates of the most urgent repair. The hull dial reads 100% for sound seals, 70% for cracked glass, 50% for a temporary patch, 30% for a leaking pane and 0% for an open breach. When faults overlap the dial shows the weakest seal. Covering the glass stops the leak but leaves the damage in place.

### Stopping a breach

1. **Follow the red lights.** A pressure klaxon warns of exposed damage or trapped water. A rising siren means the hull is open. The beacon repeats every three seconds. The gate closes on spring power as soon as the doorway is clear. Keep clear of its path.
2. **Protect intact glass.** A submerged Observation Window can crack under a fast arrow, a trident strike or a destructive blast. An undisturbed window stays intact at any depth. Exposed cracks start to leak and then rupture. Each stage takes about 12–30 seconds depending on depth. The shutter drops as soon as it detects damage. A crank speeds it up. A fully covered row stops leaking and deteriorating. Use **Pressure-Resistant Glass** directly on a damaged pane to restore it, even behind a shutter.
3. **Seal missing glass or plating.** A shutter cannot fill a hole. From inside or outside, aim an Emergency Repair Kit at the edge of the hole on a surveyed wall. The kit can also replace a damaged pane. The seal lasts two minutes of active play. Right-click it empty-handed to check the time. It turns red in its final 20 seconds. Place an Observation Window or a full hull plate directly over it for a permanent seal. Leave the moon pool open.
4. **Drain the room.** Turn the affected room’s floor-level Bilge Pump crank or drive its shaft in either direction. The pump cannot outpace an open breach. Once sealed, each layer takes 512 RPM-ticks of work, about a second at 32 RPM. Water drains from the top. Loss of power pauses the pump. Trapped water still carries pressure, and the bell transfer stays locked while the landing room is pressurized.
5. **Reopen the gate.** Power either bilge or the lower shaft until the dry gate starts opening. The spring completes the stroke. Window cranks only assist the blinds. A comparator at the pressure gauge reads 0 when safe and 1–15 under alarm. A full compartment reads 15. Use a Create Redstone Link to report trouble remotely.

### Fitting the emergency equipment

- Place an **Emergency Light** against the ceiling inside a surveyed room. Its standby light is level 15. During an alarm its red lenses rotate while the light pulses between levels 6 and 11. Minecraft’s ordinary block lighting is monochrome. Redstone can trigger a single lamp independently.
- Center an **Emergency Shutter** immediately above a continuous bay of Observation Windows, with the shaft facing the aisle. It protects up to five panes across and three down. Solid dividers and gaps interrupt coverage. A front crank or shaft works in either direction and costs 2 SU per RPM. At 32 RPM a row takes about 11 ticks. Without rotation the spring still moves it in 32 ticks. Right-click the drive to toggle a manual hold, or use redstone. Its comparator reads 15 at full travel.
- Put the **Pressure Control Console** within range of the commissioned pumps. It needs no shaft of its own. A bilge needs rotation to remove water. The shutter spring works independently.
- Hold **W** over the equipment in your inventory for Ponder. All four recipes use five Create Mechanical Crafters in a cross.

| Result | Top | Left | Center | Right | Bottom |
| --- | --- | --- | --- | --- | --- |
| Emergency Light | Electron Tube | Brass Sheet | Redstone Lamp | Red Stained Glass | Helmet Lamp Assembly |
| Emergency Shutter | Shaft | Cogwheel | Brass Casing | Precision Mechanism | Reinforced Plate |
| Pressure Control Console | Brass Pressure Gauge | Electron Tube | Brass Casing | Display Link | Comparator |
| 2 Emergency Repair Kits | Brass Sheet | Dried Kelp | Reinforced Seal | Leather | Iron Ingot |

### Building a bilge

Place one **Bilge Pump** on the floor inside each sealed room with its socket facing into the room. Stack a **Brass Pressure Gauge** and **Emergency Beacon** above it, facing the aisle. With the room dry, right-click the pump to record the room. Keep open air beside the pump. The survey allows a source-water moon pool below floor level. It accepts up to 1,600 cells within 20 blocks. The whole room must be loaded. The bilge recognizes a small, sealed recess behind an original wall block. It also recognizes a solid replacement wall inside the surveyed room. Right-click for the coordinates of a suspected breach. The search is limited to 64 extra spaces within four blocks of the opening and stops at unloaded terrain or an uncertain boundary. For larger extensions, seal the original room, drain it, then rebuild and survey the pump after changing the room footprint.

For an automatic **Pressure Gate**, build a full wall around the 3×3 doorway. Count two blocks sideways from the bottom center to the jamb. Put one pump against each face of that same jamb, with both shaft sockets pointing away from the wall. The gate can use either pump drive or its normal shaft below. On a new, closed gate, apply rotation and right-click to open it.

## Reading Create power

[Watch the drive line](../previews/Power.webp) or [inspect the rotating drum](../previews/Drum.webp). The girder bearings, corner caps, collar and drum on all three hoists follow local shaft speed. The Trench Sonar sweep runs while powered. The moving line shows rotation, while the contact and green lock light indicate alignment. A surface winch can supply a docked collar even if the collar’s own shaft is stationary.

The powered doors have rotating input hubs. Watch the two upper pinion centers on the Pressure Gate and Cargo Gate, or the right jamb on the Hadal Vault. These hubs show available power even when a door is shut. The actual locks and gears move with the door. Use the door lights to judge when it is safe to pass.

## Breakwater Station

Look for a striped signal mast and a copper roof on a steep coast in newly generated chunks. With commands enabled, use `/locate structure bellwake:cliff_outpost`. The rear supports sit in rock at the cliff edge, with the crane and boarding pad projecting over the drop. Existing stations keep their original location and winch. The wider spacing in Beta 13.14 gives Breakwater about half as many candidate sites.

Walk through the chart room to the striped pad on the pier. The water wheel drives two large-to-small gear pairs and a line of Crane Girders. At 32 RPM the crane takes three seconds to turn.

1. Right-click the bell to board. The first rider pilots. Press **V** (Activate suit tool) to swing out. Wait until the display says **Lower**.
2. Press **V** to lower, again to brake and again to raise. The cable must be fully reeled in before the crane can turn.
3. When the display says **Swing home**, press **V** to return to the pad. To move an empty bell, right-click the crane base with an empty hand and choose **Operate winch**.

Pressing the control during a turn stops it. Press again to reverse. If the shaft stops, the crane holds its position and resumes when power returns. If travel is blocked, clear the path and check the pilot display. Service upgrades at the boarding pad. See [Diving bell](#diving-bell) for air and equipment.

### Swing Crane

Hold **W** over the item to see the motion and recipe in Ponder. Use five powered Mechanical Crafters in a cross.

| Left | Middle | Right |
| --- | --- | --- |
| | Crane Girder | |
| Crane Girder | Create Mechanical Bearing | Crane Girder |
| | Diving Bell Winch | |

Place the base four blocks above the deck while looking toward the boarding pad. Feed a rotating shaft into its back. The block above the base must be air for the cabin pump. The bell starts four blocks straight ahead and turns 90° clockwise to a point four blocks to your right. Keep the entire three-block-wide cabin path and overhead arm clear. Leave a 3 × 3 opening down to the water at the right-hand stop.

### Telescopic Crane Boom

Use this instead of the Swing Crane when the clear drop is farther from the pier. Build a five-crafter cross with a Piston Extension Pole at the top, Crane Girders on either side of a Swing Crane, and a Precision Mechanism below it.

1. Look toward the boarding pad when placing the base. Put its rear shaft on a Create drive. Allow twice the stress of a standard Swing Crane at the same speed. Keep air above the intake.
2. Center the pad **four blocks ahead**. With the empty bell parked there, right-click the base with a Create wrench to select **4–8 blocks** of reach. The default is six. The next click after eight returns to four.
3. Measure from the base to your **right** while facing the pad. Put the center of the roof collar directly below the selected distance. Clear the turning arc, the extension path and the entire 3 × 3 drop.
4. Board and press **V**. The bell swings 90° and extends to the selected reach. Press **V** again when the display says **Lower**. After raising the bell, swing home to retract before turning back. The Docking Control Panel can call an empty bell along the same route.

### Industrial catwalks

Place nine Industrial Catwalks in a 3 × 3 square under the parked bell. Their grated tops sit flush with adjacent full blocks. Joined tiles lose the inner brass trim. Use Catwalk Stairs to approach the deck or attach a Catwalk Ladder to solid supports. Place Catwalk Railings along exposed edges, outside the swing path. Railings connect to neighboring railings and Crane Girders. All four pieces accept waterlogging.

Hold **W** over any piece to see the platform and its Mechanical Crafter layout. Each cross produces four pieces.

### Sounding Station

Use `/locate structure bellwake:shelf_outpost` in an ocean. In Terra’s Hadal oceans, look about **500 m below the sea surface**. The deck can move between 475 and 525 m down to fit the cliff. At sea level Y 63 the target deck is Y −437. Ordinary worlds still use the available shallow ocean cliffs. Sounding now tries half as many candidate sites, and the cliff needs room for a clear view and a bell approach. Its aft supports sit in rock and the viewing bay hangs over deep water. Look for two beacons and rows of sea lanterns on the outer ribs. Swim **under** the glass end and up through the four guide lights into the 3 × 3 moon pool. Bring diving gear for the approach. The air pocket inside the workshop stays dry while the hull is intact.

Walk past the lit arch to the aft workshop. Put a workpiece on the Depot beneath the Mechanical Press and turn the Hand Crank beside the press. Check the two supply barrels against the back wall.

Looking through a submerged observation window or down from a seated bell above water shortens the visible distance into the ocean. Nearby structure lights still help with alignment.

### Diving suit stands

Crouch to inspect the Jade tooltip on a stand wearing a Bellwake helmet. The visor stays unobstructed during normal viewing.

At each new station, right-click the helmet, chest, legs and feet of the armor stand with an empty hand. Equip all four pieces together. Bring your own charged Create backtank for breathing. Each stand carries one set. Gear stays gone once taken. The floating platform above Bathyal is a launch site and has no extra stand.

| Station | Suit | Deep rating | Where to look |
| --- | --- | --- | --- |
| Breakwater | Sounder | 600 m | Inside the shore station, by the chart-room bookshelves |
| Sounding | Blue Lineman | 1,200 m | Beside the moon pool, near the lantern and barrel |
| Bathyal | Breaker | 1,800 m | Left of the chart desk |
| Trench | Spare Breaker | 1,800 m | Left of the chart desk, outside the vault |

These are deep-world ratings. In standard-height oceans the Sounder, Lineman and Breaker limits are 105, 115 and 125 m respectively.

### The station logs

Look for the open book on a floor-level lectern. E. Venn’s four signed logs tell a connected story. You can turn the pages on the stand or take the book with you. The route clues describe Terra’s deep seas. Each book has three pages.

| Log | Station | Clue |
| --- | --- | --- |
| *A Blue Thread* | Breakwater | Tess brings back a thread from the submerged cliff. |
| *Two Knocks* | Sounding | A damaged crate gives away the next destination. |
| *The Last Hundred* | Bathyal | A rumour comes up the cable. Check the survey locker for the chart and sonar. |
| *The Answer* | Trench | Find out what happened on the last descent. |

[Read a page from Breakwater](../previews/Crew-log.png)

**Already visited a station?** Existing lecterns and player builds stay as they are. With commands enabled, run the matching command to get a signed copy. Place it on an empty lectern or take it aboard the bell.

```mcfunction
/loot give @s loot bellwake:station_logs/breakwater
/loot give @s loot bellwake:station_logs/sounding
/loot give @s loot bellwake:station_logs/bathyal
/loot give @s loot bellwake:station_logs/trench
```

### Deep stations

Explore newly generated Terra Profunda Hadal oceans with structures enabled. The two deeper stations require a broad submerged floor at the right depth. In ordinary oceans, look for Sounding Station. Existing chunks and equipment stay as built.

| Destination | Deck in the default Hadal profile | What to look for |
| --- | --- | --- |
| Bathyal Station | Around Y −1000, usually −1020 | Two copper survey pods. Check the west fabrication bay for 1–2 Precision Mechanisms and the east dive locker for 1–2 Abyssal Plates. The chart room holds a Trench Station Chart, a Trench Sonar and a bell upgrade. |
| Trench Station | Near the trench bottom, typically Y −1720 | Rusted armor and a 5 × 5 Hadal Vault. Two outer lockers contain manufacturing and diving supplies. The inner locker guarantees 2–3 Netherite Scrap, 3–6 diamonds and a Salvage Claw, Ballast, Sonar or Diver Umbilical upgrade. |

For a swim approach, use the moon pool on the east side of Bathyal or the west side of Trench Station. Check your suit rating. At sea level Y 63 the two decks are about 1,083 and 1,783 metres down. Take a Breaker suit for the trench. In the vault room, turn the crank on the south side of the door, click the frame while the drive is turning and keep cranking until the opening clears. Loss of rotation pauses the door.

#### From the Bathyal platform to the trench

![Bathyal platform in a test world, looking south from the ladder](../previews/Bathyal.png)

The surface deck is fixed. It stays above the station when you move the crane. The striped mast marks the platform. The boarding pad is four blocks west of the crane base. The central opening is six blocks north of the base.

**Board the bell.** New Bathyal Stations have a floating deck with twin pontoons and two water wheels. Climb the north ladder and board the bell at the ochre pad west of the crane. The six-block boom already lines up with the 3 × 3 opening. Press **V** to swing out, then **V** to lower. Give the wheels time to start. At 32 RPM the trip down takes about 14 minutes.

**Collect your course.** Open the barrel beside the cartography table. Hover over the Trench Station Chart to read the roof collar’s X, Y and Z in your world. Plotting starts when the Bathyal center chunk loads. If you arrive early, carry the chart in your inventory in the same dimension until it finishes. A survey covers up to 192 placement cells in each direction, about 34,000 blocks at default spacing. If no valid site turns up, try a different Bathyal Station. The chart identifies one suitable site and may skip closer sites.

**Take the Trench Sonar with you.** Sail to the chart’s X and Z. The trench needs a surface rig of your own. Place the sonar within 12 blocks of your winch or crane pivot and run a Create shaft into its back. It costs 2 SU per RPM. Right-click with the chart to copy its course. Sneak and right-click with an empty hand to clear the course and listen for a loaded trench station within 64 horizontal blocks.

**Align the drop.** Right-click with an empty hand for the correction from the nearest rig’s drop point. Positive X means east, negative X west, positive Z south and negative Z north. With a telescopic crane, adjust the reach while the cabin is parked. The reading uses the extended tip even when the bell is at the boarding pad.

| Comparator | Reading |
| --- | --- |
| 0 | No rotation or no course or echo |
| 1–13 | Approach the target or add a nearby rig |
| 14 | Aligned but missing a live collar, cable reach, drive power or clear air intake |
| 15 and green | Powered rig aligned with the collar and in cable range |

The sonar checks alignment. Keep the swing arc, water column and landing area clear. The collar checks the pressure seal after landing.

To craft a replacement sonar, use five Mechanical Crafters in a cross. Put a compass above a Precision Mechanism, a Reinforced Plate below, an Electron Tube on the left and an amethyst shard on the right. Hold **W** over the sonar for both lessons.

#### Bringing a diving bell

With commands enabled, use `/locate structure bellwake:bathyal_station` in a deep basin or `/locate structure bellwake:trench_station` near a trench. The search can take a long time from inland or shallow water. Use the returned **X and Z** as the center of the drop. The roof collar sits six blocks above the deck.

1. For the trench or an older Bathyal Station, build a surface platform with a clear 3 × 3 opening centered over the collar and bring a Create drive. Newly generated Bathyal platforms come equipped.
2. Center a fixed winch over the opening, or place a Telescopic Crane Boom **six blocks south** of center facing **west** at default reach. Put the boarding pad four blocks west of the pivot. Keep the intake and swing path clear. Stay near sea level to keep the trench within 1,800 blocks of cable.
3. Swing out and lower using **V**. Keep power on. At 128 RPM the bell travels five blocks per second, so allow about six minutes each way for the deepest trip.
4. Wait for **Enter station** before sneaking. Right-click the collar from below to reboard. The panel can retrieve an empty bell.

**Surface layout for the six-block boom**

Each character is one block viewed from above. North is up. Keep the entire arc between the pad and the opening clear at cabin height. The plus sign marks water directly above the collar. The intake sits on top of the pivot.

```text
       ~~~
       ~+~   ← drop center
       ~~~
        ·
        ·
        ·
   ===  ·
   =B=··PD
   ===
```

**B** marks the boarding pad center, **P** the west-facing pivot and **D** the Create drive to its east. The dots show measurement lines. Keep all three rows of water open.

### Station controls and observation bay

[Panel preview](../previews/Panel.png) · [Observation bay preview](../previews/Lights.png)

Newly generated Sounding Stations include a control panel at the workshop arch, two floodlights beside the forward viewing bay and 46 observation windows. Older outposts can be retrofitted. The station and coastal crane generate independently. Install a powered winch above the roof collar or align the outer stop of a Swing Crane or Telescopic Crane Boom over it.

**Docking Control Panel**

Right-click the console to see the bell's depth below sea level, deployed cable, total distance to the collar, air reserve and Create shaft speed. The horizontal gauge fills on descent. At the docking house the three gauges switch to pressure in the bell, airlock and station. The panel selects the nearest collar within eight blocks and the lowest aligned drive above it. The equipment must be in loaded chunks.

- **Call bell** swings a parked crane out over the drop and lowers the empty cabin. A fixed winch lowers immediately.
- **Stop** applies the brake. A stalled drive normally resumes when power returns. Stop during the outage to keep it parked.
- **Return** reels in the empty cabin, then swings it home if the drive is a crane.

The pilot takes control when anyone boards. Wait for **Docked and sealed**, stand on the ochre floor tile and right-click the collar overhead. To ride back to the surface, press **V** in the bell.

**Industrial Floodlight**

The two lamps beside the wide end window light up immediately. Each open lamp emits level 15 light without rotation, fuel or charging. The strip on the inside of the housing shows whether the lamp is lit.

Right-click the lamp with an empty hand to cycle through level, down, up and closed. Turn the housing with a Create wrench. Redstone closes the shutter until the signal ends, then the lamp returns to the selected setting.

New stations have clear floor space behind both lights. Older lamps work automatically when loaded. You can remove the old lamp cranks, depots and casings. Keep the separate press and docking equipment in the workshop.

The directional beams use the same client lighting as the diving helmets. They follow the nearest 12 fixtures within 32 blocks without replacing water.

**Observation Window**

Place the blocks in a flat wall, facing the view. Matching panes join horizontally and vertically, with brass trim at the corners. Use a Create wrench to turn a misaligned pane. Each pane seals one full block, so the bay can form part of a pressure chamber. Look through joined windows with an empty main hand for a clear view. Crouch or hold a tool to see the targeted pane’s outline.

Hull plates, the collar and recessed sea lanterns framed by at least two sides of plating keep cosmetic water drips out of the cabin. Breaking a seal still lets water in. When Terra’s ocean fade is active, swimming beneath a dry station or the Bathyal pontoons keeps the depth effect where a short path through water connects to the open ocean.

**Mechanical crafting**

Use five Create Mechanical Crafters in a cross. Aim the side arrows inward and the center column down. Hold **W** over each item for its operating and crafting lessons.

| Output | Top | Left | Center | Right | Bottom |
| --- | --- | --- | --- | --- | --- |
| Docking Control Panel | Display Link | Electron Tube | Precision Mechanism | Brass Sheet | Reinforced Plate |
| Industrial Floodlight | Pressure-Resistant Glass | Brass Sheet | Helmet Lamp Assembly | Brass Sheet | Glowstone |
| Observation Window | Brass Sheet | Reinforced Seal | Pressure-Resistant Glass | Reinforced Seal | Iron Bars |

### Diving Bell Docking Collar

[See the roof fitting](../previews/Collar.png) · [See the approach](../previews/Docking.png)

New Sounding, Bathyal and Trench stations have a glazed **docking house** above the workshop. Look for four lights around the 3 × 3 roof hatch. The collar is on the floor of the flooded bay, five blocks below the hatch. Old stations keep their original collars. Breakwater and Sounding generate independently, so bring a winch or build a swing crane above Sounding.

1. Swim through the open hatch and right-click the collar from above with an empty hand. Use the X and Z in chat to align a Diving Bell Winch directly overhead. For a crane, align the **fully extended tip** over those coordinates. Leave the entire 3 × 3 drop clear.
2. Drive the winch with Create rotation and keep the intake above the drive open to air. Board the bell and press **V** to lower it after any swing. It brakes automatically on the collar, even with landing legs fitted.
3. Wait for **Enter station** on the visor. Press your sneak key (default **Shift**) to step into the workshop. Both riders can enter. Leave the floor under the lock and one adjacent floor tile clear. The docking house blocks early exits. With an older bare collar, sneaking early still dismounts you into water.
4. To return, stand on the ochre marker, look up and right-click the underside of the collar with an empty hand. Allow about three seconds after dismounting for the boarding cooldown. Once everyone is aboard, the pilot presses **V** to raise the bell.

**Watch the pressure readings.** The roof shutters close in two steps. Four layers of water drain from the top down. The chamber then releases pressure until the bell, airlock and station all read 1.0 atm. The collar stays solid throughout the transfer. When its indicator turns green, a comparator reads 15. At 32 RPM the inbound cycle takes about five seconds at Trench Station. A bare collar needs only the final one-second seal check.

On departure the inner seal locks first. The bay fills from the bottom, matches the outside pressure and opens the roof. Keep the shaft turning until the bell clears the hatch.

**Troubleshooting**

- A stopped airlock pump holds the roof shutters and locks the inner transfer. Keep the surface intake clear or power the collar through a horizontal Create shaft at 4 SU per RPM.
- Check for swimmers, obstructions, missing shutters or broken walls. Clear the bay before restarting. The pump leaves placed objects alone.
- Water in the landing shaft raises the station reading. Repair and dry the shaft, then let the station regulator return to 1.0 atm. Keep a clear floor below the collar.
- If the bell runs out of air underwater, cabin pressure rises toward outside pressure. An overloaded diver can take crush damage. Restore the air supply or use emergency ascent. Emergency ascent can cycle an intact roof without rotation.

**Build your own** with five Mechanical Crafters in a cross.

| Left | Middle | Right |
| --- | --- | --- |
| | Reinforced Plate | |
| Reinforced Seal | Create Gearbox | Reinforced Seal |
| | Airlock Drain | |

Set the collar flush with a solid 3 × 3 roof. Use eight dry full blocks around it, such as plating, glass or a gearbox. Leave two to five air blocks directly beneath it above a solid floor. For a local drive, orient a gearbox beside a shaft socket so it connects the collar to a crank below. Hold **W** over the collar to see both Ponder lessons.

### Crane Girder

Aim at a flange, the recessed web, the bearing or the shaft. The gaps around the diagonal beam let you target blocks behind it.

Hold **W** over the girder for three Ponder lessons. Use five powered Mechanical Crafters in a cross. Aim both side crafters toward the center, and the center column down toward a Depot. Each batch produces two girders.

| Left | Middle | Right |
| --- | --- | --- |
| | Create Metal Girder | |
| Create Shaft | Chain | Create Shaft |
| | Create Metal Girder | |

1. Use the same Crane Girder for all three runs. Click the side of a support for a straight beam or its top or bottom for a vertical column. Sneak and face uphill to place a diagonal. To extend a run, click the half of the girder nearest the end you want to continue.
2. Use a Create wrench on the exposed shaft end to cycle diagonal, straight and vertical. Wrench another face to turn the bearing 90°. Connect a shaft to either side. Aligned links carry the same speed and direction. To change direction, click near an end with a **Girder Corner**. Place the next girder on its side or top. For a diagonal, face uphill and sneak-click the corner. Click underneath while sneaking to run downhill. The enclosed joint passes rotation between girder ends at 1∶1. Feed power through a girder axle.
3. Connect the top bearing to the rear of a Swing Crane through a shaft. For a vertical lift, use a standard Diving Bell Winch instead, with a clear 3 × 3 shaft directly beneath it.

## Pressure doors and airlocks

[Compare the four door models](../previews/Doors.png) or [watch them open and close](../previews/Doors.webp). The preview shows each door at the same height and synchronizes their travel for comparison. Use the table below for actual sizes.

Look for blue enamel panels, blackened frames and worn brass seals. The indicators show red when shut, amber during travel and pale gold when open. The hatch and Pressure Gate have clear glass. The Hadal Vault and Cargo Gate have solid armor.

**To try the Cargo Gate**, clear a 5×5 opening one block thick. Put a vertical Create Shaft under the middle of the opening. Place the Cargo Gate on top of the shaft. The drive and indicators are visible from both sides. Connect rotation, then right-click the frame with an empty hand. The center key rotates a quarter turn, four bolts retract and the armored leaves split. At 32 RPM the full sequence takes 3.6 seconds. The fixed rails and header leave just over four blocks of clear width and height.

| Door | Frame | Wet depth limit | Drive | Opening |
| --- | --- | --- | --- | --- |
| Deck Hatch | 1×2 | 600 m | Manual | Hinged, with a clear porthole |
| Pressure Gate | 3×3 | 1,200 m | 4 SU per RPM | Two sliding leaves with clear inspection windows |
| Cargo Gate | 5×5 | 1,800 m | 8 SU per RPM | Two armored leaves, no windows |
| Hadal Vault | 5×5 | 1,800 m | 8 SU per RPM | Round swing door with a raised sill and 3×3 passage |

Use **five Mechanical Crafters in a cross**. Point the side crafters inward and the middle column down. Hold **W** over the result for its recipe and operating lesson. The Cargo Gate takes a Cogwheel at the top, a Pressure Gate on either side of a Precision Mechanism, and an Abyssal Plate at the bottom.

- Place each door once at bottom center. Use a vertical shaft from below for all powered doors. Start at 32 RPM. Either rotation direction works. Stopping rotation holds the current position.
- Click a frame edge to close, or send a new redstone pulse to the bottom center to toggle. A living occupant prevents closure. A partially open door still blocks passage. Keep the swing area of the vault and hatch clear for the animation. Collision is at the opening and does not follow the swinging disk.
- The gate checks for water directly in front of and behind the lower center. Both sides must be dry or both wet. The wet rating measures depth below sea level. The rating limits opening and does not simulate structural damage.
- A freestanding door has no pumping function. Open panels permit passage and still separate fluid cells. These frames stay fixed in the station.

### Build a cycling airlock

Use **two identical sliding gates**, one Airlock Drain and a closed room. Build in air, or fill the entire interior with water sources. Leave the chamber clear of torches, rails, pipes and other blocks.

| Paired doors | Clear interior | Gate centers apart | Water per layer | Tank space |
| --- | --- | --- | --- | --- |
| Pressure Gates | 3×3×3 | 4 blocks | 9 buckets | 27 buckets or more |
| Cargo Gates | 5×5×5 | 6 blocks | 25 buckets | 125 buckets or more |

1. Make a full-block floor with the Airlock Drain replacing the center tile. Put one gate at each opposite end, one block above floor height. Seal both side walls and the roof with solid, dry full cubes such as glass or hull plating. Put both gate drives under the floor.
2. Connect the **underside** of the drain to a Create Mechanical Pump and Fluid Tank. Drive the pump with a cogwheel. Use a Gearshift to reverse the flow. Start with water in the tank if the room is dry.
3. Enter through the matching gate and close it. The other gate stays locked. A leak, open gate or incomplete frame stops transfers.
4. To go out to sea, pump toward the drain. To enter the station, pump toward the tank. Water appears or disappears in whole layers. The drain holds partial layers internally. Right-click it with both gates closed to see the stored amount and remaining delay.
5. Wait 40 ticks (two seconds at normal game speed) after the last transfer. With the room completely full or empty, open the matching gate. This is a timed interlock. It does not change a diver's physiology or supply breathing air.


## Diving bell

Build the **Diving Bell Winch** with five Create Mechanical Crafters in a cross. Put a Copper Backtank in the middle, a Rope Pulley above it, a Reinforced Plate below it and Pressure Glass on both sides.

1. Leave a clear 3 × 3 × 3 space directly below the winch. Air or water works. The cabin appears automatically. Keep the whole descent clear.
2. Connect a rotating horizontal shaft to either bearing. Leave the block above the winch open to air. Power fills the shared reserve even with the brake set.
3. Right-click the winch with an empty hand to see all nine finishes. The green check marks the installed finish. Select a thumbnail to preview both parts, then choose **Apply finish**. **Close** or **Esc** discards the preview. Each winch keeps its own finish, including when mined and replaced. Repainting costs nothing.
4. Right-click the cabin to board. The first rider drives. Press **V** to lower, press again to stop and again to raise. Reverse a running shaft with a Create Gearshift to reverse travel. Losing power suspends travel until the shaft turns again. The bell brakes at either end or when an obstacle blocks it.
5. Sneak to leave. Use **Operate winch** in the gallery to move an empty cabin. Breaking the winch removes the cabin and releases both riders.

The line pays out at 1.25 blocks per second at 32 RPM. Maximum travel is 125 blocks in normal worlds and 1,800 in extended-depth worlds. Watch the depth gauge too, since the pressure limit applies from the surface. A full reserve lasts one submerged rider 120 seconds or two riders 60 seconds if power or the air intake is lost. Bring your own suit and tank for excursions and as a backup.

### Refill the bell from a backtank

While seated, hold a charged Create **Copper Backtank** or **Netherite Backtank** in either hand. Press **period (.)** and choose **Refill bell** on any cabin tab. The button previews the transfer in seconds. Hover over it to see which hand supplies the air and how much will remain. If both hands hold charged tanks, the main hand supplies the air.

Either rider can refill the shared reserve at depth, even if the shaft has stopped or the intake is blocked. No suit or upgrades are required. One unit of air adds one second for one diver. The bell accepts only whole seconds that fit within its 120-second capacity. For example, if the bell reads 80 s and the held tank contains 90 s, one click adds 40 s and leaves 50 s in the tank.

Keep enough air for the swim back. The transfer leaves the tank in your hand and never draws from spare inventory tanks or the Emergency Ascent Module. It does not recharge Emergency Ballast or power the hoses. The winch still fills the bell automatically while turning with an open intake.

## Diving bell upgrades

Dock the bell and step out. Carry the modules you want, right-click the winch with an empty hand and choose **Upgrades**. Select **Install** on each row. All nine modules fit together and work with any finish. Use **Remove** at the dock to recover a module.

Make each module with five Create Mechanical Crafters in a cross. Put one copy of the side ingredient in each arm.

| Upgrade | Top | Left and right | Center | Bottom |
| --- | --- | --- | --- | --- |
| Twin Floodlights | Pressure-Resistant Glass | Helmet Lamp Assembly | Brass Sheet | Electron Tube |
| External Sonar | Electron Tube | Brass Sheet | Handheld Sonar | Precision Mechanism |
| Salvage Locker | Reinforced Seal | Sturdy Sheet | Barrel | Reinforced Plate |
| Emergency Ballast | Mechanical Pump | Fluid Tank | Precision Mechanism | Reinforced Plate |
| Diver Umbilical | Fluid Pipe | Reinforced Seal | Hose Pulley | Mechanical Pump |
| Salvage Claw | Rope Pulley | Iron Sheet | Deployer | Brass Hand |
| Hydraulic Landing Legs | Mechanical Pump | Mechanical Piston | Fluid Pipe | Reinforced Plate |
| Blackout Lamps | Electron Tube | Redstone Torch | Helmet Lamp Assembly | Brass Sheet |
| Cabin Instruments | Speedometer | Electron Tube | Precision Mechanism | Brass Casing |

Press **period (.)** aboard to open the cabin controls. The HUD shows your current key. If an older profile still uses **B**, change **Open diving bell upgrades** under **Controls → Key Binds**. The first rider is the pilot. The top strip identifies your seat and shows the winch speed. The air meter stays visible across all three tabs. Red means fewer than 20 seconds of shared air remain for a single rider.

### Systems

Select **Systems** for lights, sonar, cargo and emergency ascent. Hover over a control for its requirements.

- **Twin Floodlights** shine forward and down. As pilot, click **Turn on** next to **Twin Floodlights**. If the switch says **Turn off**, the lights are already on. If the panel shows **No rotation**, keep the Create shaft turning and use the bell brake to hold position.
- **External Sonar** lets either rider send a pulse while the shaft turns. Both riders see up to four contacts within 48 blocks, prioritizing a nearby wreck and then the closest containers. The crew shares a six-second cooldown.
- **Salvage Locker** gives both riders 27 shared slots, even without power. At the dock, use **Open locker** on the upgrades screen. Empty the locker before removing it. Breaking the winch drops the installed modules and cargo at the winch.
- **Emergency Ballast** charges while docked with a turning shaft and air immediately above the winch. Allow ten seconds at 32 RPM. At depth the pilot can select **Blow tanks** and then **Confirm rise** within three seconds. This spends the full charge and raises the cabin even if the shaft stops. The bell slows over the final 16 blocks and brakes at the dock or below an obstruction. Keep the ascent path clear and check your air before setting out.

### Dive Gear

Select **Dive Gear** in the upgrades screen at the winch or aboard the bell.

- **Diver Umbilical** supplies two suited divers. Choose **Connect** before leaving the bell or sneak and right-click the cabin from outside. Repeat to disconnect. Keep the winch turning and its intake clear. The visor shows hose distance and warns when flow stops. Beyond 32 blocks the hose disconnects. Carry a charged tank for backup.
- **Salvage Claw** requires a Salvage Locker with a free slot. Stop the bell over the target and keep the shaft turning. The pilot can select **Lower claw** to reach up to six blocks straight down. The jaws collect loose items at the tip. Hold a suitable tool to break one eligible hull piece and collect its drops. The claw leaves ordinary containers intact. Use it on [Sunken Freight](#lift-a-sealed-load) to lift a sealed load. Travel resumes only after retraction and another winch command.
- **Hydraulic Landing Legs** start enabled. During powered descent the bell brakes when all four feet have support within 1.5 blocks. Each foot extends to the surface below it. Run the winch to retract the legs and rise. Select **Disable** to approach the bottom manually.
- **Blackout Lamps** turn red automatically when the shaft stops. The pilot can choose **Test lamps** for a three-second check while powered.

### Instruments

Fit **Cabin Instruments**, board the bell and select **Instruments**. The three needles show depth, shared air reserve and shaft speed. The panel also shows pressure and cable length. The pilot can start or stop the winch here. Shortcuts operate the installed floodlights, sonar and locker with the same crew permissions as the Systems tab.


### Release the diving bell

[Coupling](../previews/Coupling.png) · [Release controls](../previews/Cut-Cable.png) · [Reattach](../previews/Reattach.png)

At the home position, step out, open the winch's **Upgrades** screen and install **Emergency Ballast** under **Systems**. Use **Rescue** to fit a **Breakaway Coupling**. Both are needed. Turn the shaft with the intake exposed to air until the ballast reads 100%. Allow ten seconds at 32 RPM. Bring a charged backtank for a long ascent.

- **Stay attached** with **Systems → Blow tanks → Confirm rise**. This spends the ballast to return along the line even if rotation stops.
- **Disconnect** below the waterline with **period (.) → Rescue → Release → Cut cable**. Confirm within three seconds. Only the pilot can release the line. An occupied bell with a fitted coupling and full ballast also releases if its winch breaks while lowered.
- **Leave a station** through the docking house. A secure airlock vents and opens the roof before the bell rises. A broken hatch, unsafe airlock or someone in the way can prevent release. Keep the path clear. If a solid block catches the bell, it waits and resumes once the obstruction is gone.
- **Watch the air gauge.** The riders share cabin air. You can still use **Refill bell** with a charged Create backtank. The hoses disconnect. Equipment and cargo stay at the winch and drop there if it breaks.
- **Reconnect** while floating or blocked directly below the original hoist. As pilot, choose **Rescue → Reattach** or press **V**. The cable catches at the current height. Restore Create rotation and use the winch to return home and recharge. If the winch is gone, disembark somewhere safe. The detached cabin disappears ten seconds after the last rider leaves.

## Bell and ocean sounds

[Sound settings](../previews/Sound-Levels.png)

Press **Esc → Bellwake Sounds** in the lower right of the pause menu, just above Terra. On narrow screens, look for **BW**. If another button occupies that spot, check the next free row or the opposite edge.

Turn **Breathing** down to quiet the regulator in all three suits. Try 25% with **Warnings** at 100% to keep oxygen, pressure, cabin and blocked ascent alerts audible. Use **Damage** for hull groans, splintering glass, pipe rattles and pressure pops. **Warnings** controls the two station klaxons. Dredgebacks have a separate slider. Use **Black boxes** for recorded crew voices. **All Bellwake** changes every Bellwake sound, including warnings. Minecraft’s category and master levels still apply.

Drag a slider to change a sound already playing, including a breath that was paused when you opened the menu. At 0% the group is silent. If a recording, drill, winch, emergency ascent or deep-water loop starts while muted, raise its level to hear it in progress. For short effects such as radar pings, listen for the next trigger. If you still hear breathing, check **Dredgebacks** for a nearby creature. Minecraft’s background underwater loop uses **Ambient/Environment**.

Select **Done** or press **Esc** to save your personal levels in `config/bellwake-client.toml`. **Reset levels** returns all thirteen sliders to 100%.

Use **Blocks** to adjust the winch and diving bell. The motor follows the shaft speed. Listen for the latch as you board, a brake when the bell stops, a dull impact at obstacles and a chime when you return to the winch. A repeated warning means the shared reserve is draining and has 20 air-seconds or less left. With two riders, 20 air-seconds gives each rider 10 seconds.

Use **Ambient/Environment** for the deep ocean. The water layer builds from 32 to 96 blocks below sea level. In open water, distant calls, clicks and bubble plumes can start at 40 blocks. Seabed rumbles join them at 80 blocks. Wrecks keep their nearby hull, vent and chain sounds. The deep layer and distant calls go quiet for low cabin air. Turn on subtitles to identify each cue.

## World generation

The five shipwrecks still generate in normal oceans and Terra’s Hadal oceans. New cities are on hold. Existing cities and trains stay in saved worlds. Older books may describe places that no longer generate.

## Suit gloves

Wear all four pieces of the same suit to see its gloves and cuffs in first person, on land or underwater. Try an empty hand or hold a map to see both sleeves. The Handheld Sonar, Hydraulic Claw and Repair Fork keep the gloves of the suit you’re wearing when you switch tools. The Pneumatic Drill has its own wrist housing. No separate glove item is needed.

## Suit radar

Take an **Ore Radar Module** or a **Mob Radar Module** from the Create: Bellwake tab. Carry either or both in your inventory, hotbar or offhand. Wear a matching four-piece suit, submerge your head and switch to first person. Radar uses no extra air. Bring a charged backtank for breathing.

Press the key shown beside the upper right of the radar dial (**I** by default) or right-click a radar module in the air. Choose **Ores**, **Mobs**, **Both channels** or **Off**. A checkmark identifies the current setting. A padlock means you need another module. The selector shows your live contacts while diving and switches to **Standby** when you surface. Each module keeps its switch setting between dives. You can change the key under Options → Controls → Key Binds → Create: Bellwake. The menu leaves the dive running.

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

### Dredgeback Call

Right-click underwater over a clear seabed. Calm Dredgebacks within 24 blocks approach the spot where you sounded the whistle. Swim away to draw them off a salvage route. The call lasts 15 seconds and you can use it again when the cooldown ends.

The whistle works without a suit and uses no air. It attracts existing divers. They stay neutral, keep their usual patrol limits and ignore the call during combat. A wall can still block their path. If you see **No answer**, try a spot closer to the wreck in water at least three blocks deep.

Arrange five Create Mechanical Crafters in a cross. Feed the top and sides into the center, then route the center down into the bottom crafter and out to a chest.

| Left | Center | Right |
| --- | --- | --- |
| | Steam Whistle | |
| Brass Sheet | Reinforced Seal | Brass Sheet |
| | Fluid Pipe | |

### Using the drill

A metallic crack signals an ore break. A sputter when you try to drill means you need a charged backtank. The emergency pack cannot power the drill.

Equip the Pneumatic Drill in your main hand. The brass cuff seats on your forearm and the auger hangs straight along your forearm like the Dredgeback’s. Hold the mining button against submerged stone to brace and spin up. The rotating shaft reaches full speed in about 0.4 seconds. Listen for the motor, rock impacts and the air release as you stop. Adjust these sounds under **Players**. Use F5 to watch your diver carry and raise the drill.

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

In your inventory, hover over an item and hold the Ponder key, **W** by default. Use the scene arrows when an item has multiple lessons. The timeline lets you revisit individual steps. Browse **Create: Bellwake** for diving equipment or **Bellwake Shipyard** for hull construction in the Ponder Index. The 233 lessons cover all 189 items, including both unfinished assemblies.

175 items have Create recipes. Find the five crew recordings on wrecks. The Trench Station Chart comes from a Bathyal survey locker. The Research Archive holds the Echo Lens. Use a bell to lift Sunken Freight for Hadal Alloy. The Inspection Module and the Dredgeback and Hollowray Spawn Eggs are Creative-only. The two unfinished items belong to Sequenced Assembly.

| Start with | Lesson |
|---|---|
| Pressure Control Console or Emergency Light | Survey a room, read the instruments and run a drill |
| Emergency Shutter | Protect the windows automatically and speed up the spring with Create |
| Hydrophone or Echo Lens | Tune a receiver and read a bearing |
| Recovery Winch or Hadal Alloy | Lift a sealed case and unload it at the home winch |
| Hollowray Spawn Egg | Read the warning before a charge |
| Emergency Repair Kit | Seal an opening, pump the room and replace the patch |
| Catwalk, railing, ladder or stairs | Build a boarding platform and keep the swing path clear |
| Crane Girder or Girder Corner | Carry Create rotation around a bend |
| Telescopic Crane Boom | Set the reach, swing out, lower and return to the pad |
| Diving Bell Winch | Rig the shaft, lower the cabin and refill its air supply |
| Any of the nine bell upgrades | Fit and operate the upgrade, then build it with Mechanical Crafters |
| Dredgeback Call or Spawn Egg | Attract a Dredgeback or place one in Creative |
| Creative Inspection Module | Inspect equipment in Creative |
| Suit pieces, radar modules, Pressure Relay or Dredgeback Call | Follow the crafter wall for that item. The Breaker helmet uses Sequenced Assembly |
| Hull plating | Press a plate in the selected finish |
| Any angled panel | Filter the saw and place that profile |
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

| Suit | Standard warning / maximum | Terra warning / maximum |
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

1. With the game closed, replace any previous Bellwake JAR with **create-bellwake-1.21.1-13.15.Beta.jar**. Keep just one Bellwake JAR. Install 13.15.Beta and Create on both client and server. Existing Bellwake armor retains its item IDs.
2. Equip the helmet, chestplate, leggings and boots from one suit. Mixing pieces breaks the seal. In Creative, open the **Create: Bellwake** tab with the Sounder helmet icon. The suits are also under Combat, and the Pressure Relay is under Redstone Blocks.
3. In Creative, search for **Backtank** to find Create’s copper and netherite backtanks. In Survival, place a Create copper or netherite backtank on dry ground, drive its top shaft with rotational power and pick it up after it fills. Keep the backtank in your regular inventory, hotbar or offhand. Keep the Bellwake chestplate equipped. Tanks inside bags and shulker boxes are disconnected.
4. Check the visor at top left. The round gauge shows tank fill. Read the air timer beside it and check depth, pressure and the lamp switch on the panel below. The display shows the suit, combined remaining air in minutes and seconds, the tool key and the air cost or cooldown. The gauge warns in red at 10% remaining or less. Creative players have unlimited air. Test oxygen consumption in Survival.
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

Deep ratings apply where the minimum build height is Y −512 or lower, including Terra’s deep oceans. The visor shows the active limit. In Survival and Adventure, **LIMIT** warns you at 90%. **ASCEND** means you have exceeded the rating. Get back to the rated depth or shallower within one second to avoid damage.

**Suit creaks** start when you reach 75% of your active rating. At first you hear occasional soft clicks and plate movement. Near the limit, the metal groans about every four to five seconds. Beyond the rating, the creaks get louder and come roughly every two to three seconds. The effect levels off at 125% of the rating and falls silent as you rise below 75%. Sounder has the lightest tone, Lineman sits in the middle and Breaker sounds heavier.

The creaks are private to the diver. They carry the subtitle **Diving suit creaks under pressure** and leave the start of each depth or oxygen warning clear. They do not affect suit durability or change when pressure damage starts.

**Helmet alarms** work with all four matching pieces, even without a connected tank. Only the wearer hears them. You can test them in Creative without taking pressure damage. They work with the HUD hidden.

| Visor | Sound | When it stops |
|---|---|---|
| LIMIT | One low chime as you reach 90% of the rating | The chime plays once. Bobbing at the boundary cannot retrigger it for two seconds. |
| ASCEND | Three urgent siren blasts immediately above the rating, repeating every three seconds | Return to the rated depth or shallower. Passing back through amber does not trigger another chime. |

For example, in a standard world Sounder chimes at 95 m, stays amber through 105 m and sounds the siren at 106 m. Leaving the water or breaking the suit seal stops the helmet alarm. The oxygen alarm runs independently. Adjust **Music & Sounds → Players** or enable **Show Subtitles**.

Pressure starts when any part of your body enters connected water. At a moon pool, even wet boots can put you over your rating while you are still breathing air. Once submerged, the gauge measures whole metres from eye level to the connected surface. A shallow underground pool can be safe even at the bottom of the world. An elevated reservoir can still be deep enough to damage your suit. The gauge reads zero in dry rooms.

In a flooded wreck, the gauge follows water through openings, including submerged breaches on lower decks. A roof alone offers no pressure protection. A sealed chamber uses the highest water it can reach inside. Opening a passage to the ocean can change the reading immediately. Emergency ascent still needs a clear path straight up.

The search uses loaded chunks only. Very long or deep tunnels can exceed the local search around an obstruction. In that case the gauge uses the highest connected water surface it found. The pressure estimate starts at 1.0 atm and rises by 0.1 atm per meter. It measures the surrounding water pressure independently of the air in your tank.

Every 20 consecutive ticks beyond the rating, a diver takes **one heart** of damage, **two hearts** at 10% or more beyond the limit, or **three hearts** at 25% or more. Armor and shields do not block pressure. Returning to the rated depth resets that timer. Creative and spectator players take no pressure damage. An open suit shows **OPEN** and loses the seal needed for backtank breathing and tool use.

If you load an old save underwater, check your depth immediately. Old armor keeps its item IDs. Obtain the three tools separately. No items are automatically added to your inventory.

## Replacing cracked visor glass

A sealed suit’s visor cracks on the first whole meter past its depth rating, even during the one-second grace period for health damage. New branches spread at 5%, 10%, 15%, 20% and 25% beyond the rating. For a Sounder in Terra the six stages start at **601, 630, 660, 690, 720 and 750 m**.

**Listen for the glass.** Each new stage has its own sound. A small snap grows into a series of sharp cracks as fractures spread. Only the wearer hears it. A sudden drop across several stages plays just the deepest stage. Holding depth, ascending or putting a damaged helmet back on will not repeat the sound. A replacement lens starts fresh.

Adjust **Music & Sounds → Players** to change the volume. With subtitles enabled, look for **Visor glass cracks**, **Cracks spread across visor** and **Visor glass splinters**.

Each helmet remembers its worst stage through ascent, equipment changes and world reloads. Hover over the helmet to check its condition. You can test cracks in Creative. Spectators and incomplete suits never accumulate new cracks. While your eyes are underwater in a complete suit, a damaged visor shows **LEAK** below the lamp. Droplets run down the fractures and water collects at the bottom edge. The water clears on surfacing. The same cracks leak again on your next dive.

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

Use newly generated ocean chunks to see the revised ships. Existing wrecks stay as built. Use the same 13.15.Beta JAR on both client and server for the updated cabin controls.

| Wreck | Details to look for |
| --- | --- |
| Ocean liner | The rounded navigation shelter sits above a wraparound bridge. Look for a purser’s desk inside the atrium, laid tables and red chairs in the dining saloon, and chart desks in the cabins. |
| Salvage tug | A circular exhaust stack rises behind the wheelhouse. The open side leads to a machine shop with a vice, tool cases, cable drum and suspended cabinets. |
| Petrel | The sail has rounded ends and an observation band. The control room has hydrophone displays, blue seats, gauge banks and specimen racks. |
| Spindle | The curved bridge overlooks the cable deck. The telegraph workshop has paired receivers, splicing tools, copper spools and testing benches. |
| Marigold | Twin round stacks stand behind the pilot house. Inside are a ticket grille, a dining area and a piano on a stage framed in red and brass. |

The ship’s wheel, gauges, instruments, cabinets and empty lamp cages are decorative. The same 20 chests and their original loot remain across the five ships. The sealed compartments still open through their pressure relays. All interiors stay flooded and unlit.

### Building with angled hull plating

Put **two Iron Sheets**, **one Iron Nugget** and **one dye** in a Basin under a powered Mechanical Press. Gray makes Iron plating, red makes Rusted, white makes Ivory, yellow makes Ochre and cyan makes Verdigris.

To automate a profile, stonecut a sample and use it as the output filter on an upward-facing Mechanical Saw. Feed full plates of that finish to the saw. Each plate yields one panel. Hold **W** on the panel to see how to orient it and join matching halves.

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

New wrecks check the floor across the hull, including the carved ocean floor in Terra. Earlier wrecks keep their original layout and height. To see the fix for floating hulls, explore an ocean where the ships have yet to generate.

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

The first three rows hold diving gear, tools, modules, components and the Dredgeback Spawn Egg. The Dredgeback Call occupies the last slot in row three.

Row four starts with the charged Emergency Ascent Module, the Pressure Relay and the Diving Bell Winch. The nine bell upgrades and five full plates come next, followed by the angled blocks grouped by finish in the same order. Each finish has 20 shapes, with the two halves of each slope or taper side by side in the list. All 144 entries belong to Bellwake. Unfinished assemblies appear only during production.

Creative mode supplies unlimited air. To test the oxygen gauge and alarm, search for **Backtank** in the Creative inventory. Carry a charged Create backtank in your inventory, keep the Bellwake chestplate equipped and switch to Survival before diving.

## Darkness inside a wreck

In Terra’s deep oceans, swimming under a solid deck used to make the sea outside the windows turn bright blue. Bellwake now keeps the depth effect active in flooded rooms, even with your helmet light off. It uses the hull blocks already in the world, so you can revisit an existing wreck. No new chunks are needed for the lighting fix.

This behavior follows Terra’s ocean dive fade setting. Night Vision and Conduit Power can still improve visibility. Ordinary shallow water keeps its usual daylight. To check the fix, switch the lamp off with **N** and swim from open deep water into the bridge. Look out of the windows for several seconds. The water should stay dark. Turn the lamp back on to inspect the room.

## Helmet lights

Press **N** to switch the lamp on or off. Each helmet remembers its setting. It works underwater and in dry compartments with both hands occupied, even without a complete suit or a charged tank. The lamp uses no air.

Each helmet keeps a bright level-14 spot up to four blocks ahead. Softer lights follow your aim farther out and to the sides. Sounder has the longest, narrowest beam. Lineman balances width and distance. Breaker spreads the most light across the deck.

Aim at a chest or a Create machine to see its normal textures and animation. Each part of the beam stops on your side of solid surfaces. Minecraft handles the light spreading around corners and through glass. Expect soft edges and block-sized steps as you turn. The three beams share Minecraft's normal light color.

Nearby players with this build can see the light. Each client tracks up to four active helmets within 32 blocks, prioritizing the camera wearer. Taking off the helmet removes its light. The effect is local to the client and never replaces air, water or blocks, so it leaves saved lighting and mob spawning unchanged. The normal water fog and Terra's darkness still apply outside the lit area.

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
| Breaker | A copper rim with short striped guards | Twin pistons rise as the amber scale fills. |
| Lineman | An octagonal brass port with navy fittings | A blue glass tube fills from the bottom between two copper coils. |

The percentage on the dial shows how much air is left in your tanks. The timer estimates how long your combined air supply will last underwater at the current visor damage stage. Using a tool also spends air. The gauge reads the synchronized Create air values and capacities of all connected tanks, including empty tanks and Capacity upgrades. Its scale represents the fraction of total capacity left. Swapping tanks can change both the time and the fraction. The red warning starts at 10%.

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

The [release checks](tests-13.15.Beta.txt) cover generated stations, simulated divers, Create machines, Ponder lessons and in-game sound levels. The audio checks used isolated Minecraft clients. A full expedition with two players on a remote server and performance with different shaders remain unverified.
