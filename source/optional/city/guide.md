# Bellwake city archive

This guide describes the previous Beta 11 build. Natural city generation and the locator instructions below require the city placement data. Existing routes and puzzles are still available in previously generated cities.

### Find the sunken city

With structures enabled, Bellwake can appear in **new deep-ocean chunks**. In a normal world, look for a wide basin with the top of the clock tower just below the surface. In The Long Descent’s Hadal preset, descend to the deep seafloor. The city needs room across the whole site, so only some stretches of ocean can host it. Existing chunks and hand-placed previews stay as they are.

With commands enabled, run `/locate structure bellwake:city`. Use the X and Z coordinates to approach Bell Station from above. Check your depth rating, take charged Create backtanks and pack a Repair Fork. Look for the bell landing on the south face of the clock.

Bellwake now has four connected districts. The Glasshouse lies west of Bell Station, High Tide Flats stands north of it and Pump Works is to the east. South Gate opens onto the southern loop. Restart the two Create pump drives and follow the three window marks to open the clock vault. The city stays flooded except for a small breathing pocket in the seed bank.

You can [restart the clock](#restart-the-clock) or take four optional jobs. Each job has its own Create mechanism and a locked chest. Work in any order. The old vault route stays open to you even if you skip every job.

#### Ride the Tide Line

**Bell Station → Glasshouse → High Tide Flats → Pump Works → Bell Station**

Swim south from the clock through the broken approach. Look up for the ochre platform and the green car. The dispatch bell is on the **far side of the track**, 32 blocks south and nine blocks above the full-city command position. The three bells up on the clock operate the vault.

1. With the four stations loaded, ring the **central Create desk bell** beside the “Ring once” sign on the brass dispatch block. Stand clear while the curves connect and the car assembles. The block lights when the line is commissioned.
2. Right-click a red seat during a stop. The train waits seven seconds per platform. Keep your suit and air supply on throughout the ride. The car is flooded.
3. Sneak to leave at your stop. At the three outer stations, swim down through the lit opening in the platform and follow the tube away from the clock. The Glasshouse is west, High Tide Flats north and Pump Works east.

The blaze conductor follows a repeating Create schedule. Each station name includes the city coordinates. Once commissioned, the train runs on Create's rail network. Ringing again will not replace a lost train. Keep the track, station names, burner and controls intact. If the lamp stays dark, check that the whole loop is loaded and clear, then ring again. If a commissioned train breaks, use Create's normal train repair and scheduling tools.

#### Work the night mail

Face the station sign from the track. The parcel locker is on your right, beyond the arrival lamp. The work area at the other end holds a clue for the next stop. Start the train at the brass dispatch desk at Bell Station. The mail punches are separate desk bells near the front of the car, under coloured blocks.

Take as many trips as you need. You can prepare the levers and gearshifts between trains. **Ring the mail punch while the train is stopped.** A lit punch marks a completed job. Give the bearing a moment to swing its bolt clear, then collect the letter and Create parts. The stamps stay at their stations and count for everyone in this city.

| Stop | What to do |
| --- | --- |
| Bell Station | Count the gold and teal crate bases in the sorting office. Take both numbers to the seed depot. |
| Glasshouse | Reach up from below the two coloured levers. Use an empty hand to increase a setting or sneak and use to decrease it. Ring the punch with the train present. Read the four colours above the planters from left to right, facing the garden. |
| High Tide Flats | Play those colours on the two mail bells under the gold and teal blocks. Leave a second between strikes. A wrong note resets the pattern. Read the gear orders over the workbench. |
| Pump Works | Use a Repair Fork on the two relays above the gearshifts. Check the wheels in order from the water wheel. The first gearshift affects both outputs. Ring the punch to check the speeds. |
| Bell Station, return trip | Once the three outer punches glow, ride back in a front red seat on the platform side. Stay seated and ring the mail punch under the gold block. The last parcel is in the postal exchange. |

#### Run the Goods Line

The rust-red freight docks are **11 blocks above the passenger platforms**. Swim up around the outer edge of the lower roof. Look for two lamps flanking a Goods Line sign. The freight train has storage barrels and a blaze conductor. To ride between jobs, take the green car on the lower track.

1. Load the four docks. At upper Bell Station, ring the **central bell** under the Goods Line dispatch sign. Leave the four coloured Create postboxes unconfigured and empty until then. Keep clear as the freight car assembles. Dispatch links each box to its own upper station and sends three sealed consignments.
2. Work [Night Mail](#work-the-night-mail) downstairs. The lines can start in either order. Each upper customs desk needs the stamp from the platform directly below. Stamps you earned before the upgrade still count.
3. At each outer freight dock, leave the shipment sealed in its postbox. Count the samples above the display barrels near the waybill. Swim beneath the overhead Create analog lever under the gold block. Right-click with an empty hand to increase the count or sneak and right-click to decrease it.
4. When the upper arrival lamp lights, ring **Customs** by the dial. A correct count lights the desk and changes the parcel address to Bell. Create collects it on this stop or the next. A wrong answer leaves the parcel untouched. The train loops continuously, so you can finish over several trips.
5. Finish the seated return punch on the passenger line. Leave all three returned packages in the yellow Bell postbox. With all four docks loaded and the freight train stopped at Bell, ring **Customs**, separate from the central dispatch bell. The dividend locker opens by the arrival lamp. Collect the freight equipment and *Proof of Delivery*. You can now take the three packages too.

**Ship your own goods.** Make a package with a Create Packager, address it to a different dock and put it in the local postbox. Use the exact address on the sign. Leave space for incoming shipments. The train sorts packages by address and keeps running after the puzzle. Keep the postbox filters, station names and car intact. Ringing dispatch again does not create replacement goods or another train.

| Freight dock | Address | Postbox |
| --- | --- | --- |
| Bell Station | `Bell` | Yellow |
| Glasshouse | `Glasshouse` | Lime |
| High Tide Flats | `Flats` | Light blue |
| Pump Works | `Pump` | Red |

<details>
<summary>Replace a missing shipment or check the dial settings</summary>

Send a sealed box with only the listed cargo in one stack. For a missing outbound box, send it from Bell to the district and repeat Customs there. If its desk already glows and the return was lost, send the replacement to `Bell` from the district. Leave it in the yellow box until the dividend opens.

| Destination | Contents | Setting |
| --- | --- | --- |
| Glasshouse | 3 beetroot seeds | 3 |
| Flats | 4 paper | 4 |
| Pump | 2 copper ingots | 2 |

</details>

#### Add freight to an existing city

New full cities already include both lines. For a city with Night Mail, use only the command below. If the passenger platforms lack the coloured mail punches, [expand those stations](#expand-existing-stations) first. If the city has no track, [add the passenger railway](#add-the-railway-to-an-existing-city) first.

Stand at the original unrotated full-city command position, two blocks above the top of the center mosaic tile at Bell Station. Load the surrounding chunks. **Place once.** This replaces player edits along the upper route and its supports. It leaves the passenger tracks, mail desks and existing chests in place. Repeating it can overwrite cargo and interfere with a running train.

```mcfunction
/place template bellwake:city/freight ~-44 ~3 ~-45
```

#### Expand existing stations

If your city already has the original Tide Line, use the station upgrade below. It leaves the train, tracks, station blocks, dispatch desk and district puzzles in place. Use the original unrotated full-city placement position, two blocks above the top of the center mosaic tile at Bell Station. Load the surrounding chunks first.

**Place this once.** It overwrites the hall sites and parts of the platforms, including player edits there. Placing it again resets the mail punches and parcel chests.

```mcfunction
/place template bellwake:city/stations ~-44 ~4 ~-45
```

New cities and the complete railway template already include the expanded stations.

#### Add the railway to an existing city

New cities and new full-city templates include the line. For a complete older city in its original orientation, load the surrounding chunks and return to the **exact full-city command position**. In a natural city, center yourself over the middle tile of the Bell Station mosaic with your feet two blocks above its top surface.

**Run once with commands enabled.** This replaces blocks in the track corridor and station areas, including player builds. It opens three swim wells into the tubes and leaves the original chests, district puzzles and vault alone. Skip this step if any part of the line has already been commissioned.

```mcfunction
/place template bellwake:city/railway ~-44 ~-7 ~-45
```

Then use the dispatch bell as described above.

#### Four district jobs

Look for a brass desk bell next to a chest with two chassis across its lid. Ring the bell with an empty hand to check your work. When the desk lights, give the bearing room to swing the bolt clear. Each chest holds a letter, a Create part and supplies. The letters lead to the next job.

| District | Where to look | What to try |
| --- | --- | --- |
| Bell Station | Swim up the east hatch above the waiting room seats. The Blue Cup café is across the station in the west gallery. | At the fare office, match each floor ticket to its overhead analog lever. Use an empty hand to raise the value or sneak and use to lower it. Swim beneath the recess to reach the handle. |
| Pump Works | Find the little water wheel under the southwest catwalk. | Use the Repair Fork on the three relays above the shaft. Each gearshift reverses every wheel downstream. Read the painted targets and check the signed speeds at the bell. |
| Glasshouse | Find the glass well under the canopy south of the fallen tree. | Hold use on a hand crank to pump water. Follow the pipes from the sealed well through both tanks. Ring the bell for a reading. If you stop early, keep turning the same crank to finish. |
| High Tide Flats | Take the main ground-floor passage into the east tower. Look north for the piano. | Read the five panels from left to right. Play the three desk bells on the matching runners. Roman numerals repeat the color clues. A wrong press resets the exercise. The separate bell by the chest reports your progress. |

<details>
<summary>Solutions for the four jobs</summary>

- **Fares.** Face north. Set the levers to 2, 4 and 1 from left to right. Ring the bell beyond the counter.
- **Reversing bed.** Start with the first and last relays on and the middle one off. From the wheel toward the chest the readings should be −8, −8 and +8 RPM. Ring the bell at the end.
- **Nursery.** Run the crank nearest the well until the first tank holds 1,000 mB. Run the second until the first is empty and the second holds 1,000 mB. Ring the bell. If you reversed the water flow, release sneak and pump forward again.
- **Night school.** Play I, III, II, III, I. Wait for each bell to rise. The fifth correct press opens the chest automatically.

</details>

#### Add the new rooms to an existing city

New cities already include these rooms. For a complete, unrotated city from the previous clockworks build, the optional command below adds just the room changes. It keeps the original four chests, pump circuit and clock vault. **Run it only once.** It overwrites blocks in the rooms, including player edits, and repeating it can reset the four new rewards.

Load the whole city and return to the exact point where you ran the full-city command. For a naturally generated city, center yourself over the middle tile of the Bell Station mosaic with your feet two blocks above its top surface. Use the original position even if you changed the floor.

```mcfunction
/place template bellwake:city/rooms ~-77 ~-3 ~-70
```

#### Optional Creative placement

**Use a Creative test world with commands enabled.** Placement overwrites blocks. Find a flat, empty seabed with at least 60 blocks of water above it. Load the surrounding chunks before placing a template. Wear a complete suit rated for the depth, carry charged backtanks and bring a Repair Fork.

Allow 171 blocks east to west, 144 north to south and 57 high. Swim seven blocks above the lowest water block. Leave 86 blocks to the west, 84 east, 74 north and 69 south. Run this once to arrive in the middle of Bell Station.

```mcfunction
/place template bellwake:city/bellwake ~-86 ~-7 ~-74
```

#### Extend a South Gate preview

Use this once on an unrotated South Gate. Return to the exact spot where you ran the original South Gate command, including the same height. Swim 68 blocks straight north, keeping X and Y unchanged. You should now be above the center of the circular mosaic in Bell Station. At this position run the following command.

```mcfunction
/place template bellwake:city/north_line ~-86 ~-7 ~-74
```

Alternatively, from the original command position, use `/place template bellwake:city/north_line ~-86 ~-7 ~-142` with all the northern chunks loaded. Use only one of these commands. The addition cuts entrances through the station and the north wall of Pump Works. It preserves the pump controls and the maintenance chest. Leave the new construction area clear. Running the full city command over an existing preview resets its contents.

After adding the north line, install the clockworks once from the station point.

#### Upgrade an existing four-district city

Skip this step if you just placed the full city. For an older unrotated preview that already has the orchard and the flats, switch off the pump and orchard relays first. Return to the **exact X, Y and Z** where you placed the full city. If you started at South Gate, the station point is 68 blocks north of the original South Gate command position at the same height. It is two blocks above the top of the center tile in the station mosaic.

Run this once with the surrounding chunks loaded. It adds the drive, bell platform and clock vault. It keeps the original three chests and relays, but it overwrites blocks along the machinery route. Repeating it can reset the puzzle and replace the vault chest.

```mcfunction
/place template bellwake:city/clockworks ~-72 ~-6 ~-16
```

#### Restart the clock

1. **Pump Works.** Swim east from Bell Station. Three Create water wheels turn beside the magma vents. The gears drive the first clutch. Use the Repair Fork once on the floor relay next to the maintenance hatch. A Create toggle latch releases the east clutch. The first mechanical pump fills its tank and the shaft beneath the west tube starts turning.
2. **Glasshouse.** Follow the green tiles west past the clock. Swim up the fallen tree to the north gallery. Use the fork once on the relay beside the seed hatch. The second clutch starts the return line. Look for the moving overhead shaft and the filling tank.
3. **Seed bank.** Enter through the hatch. In the northwest corner, swim straight up under the pipe into the one-block breathing pocket. Wait for the water to drain before relying on it. Keep your diving equipment on. The rest of the chamber remains flooded.
4. **High Tide Flats.** Follow the white petals and the north line. Visit the caretaker’s balcony and trigger the three shutters. Count the white marks in the order the windows light. The studs and tiles preserve the order if you miss the timing.
5. **Bell Station.** Return through the south tube. Swim up the opening just north of the mosaic, follow either upper walkway and emerge on the south face of the clock. You can also reach the balcony directly from outside. The working cuckoo clock is recessed to the left of the dial.
6. **The vault.** Match the three sets of floor marks to the windows. Use the Create desk bells with an empty hand. The base of each correct bell lights up. A mistake clears the row. Wait for the bells to release before trying again. Step back from the center of the dial while the panel swings out. Follow the fourth chime to the ledger and Brass Harbor Clock, then swim south over the breach.

<details>
<summary>Bell order and troubleshooting</summary>

Face north toward the clock. Ring **right, left, center** for one, two and three marks. There is no time limit. If the drive is stopped, check the shafts, not just the hatch lamps. The Create toggle latches change on each rising edge. To release an engaged brake, switch its relay off and back on once. Keep the city loaded while the drive spins up. The kinetic line travels more than 130 blocks from the water wheels to the gallery before returning to the station.

</details>

#### Dive the north line

1. At the station mosaic, take the green line west. Swim past the ticket desk and enter the Glasshouse under the broken ribs of the dome. Follow the fallen mangrove trunk up to the north gallery.
2. Use the Repair Fork on the relay beside the floor hatch. Swim down to the specimen shelves for *The Last Graft*. Leave the hatch open until you return. The break on the west side of the dome leads to open water.
3. Follow the white petals north under the gallery. Turn east at the round junction to reach High Tide Flats. The direct route from Bell Station runs north to the communal laundry.
4. Swim up the shattered lift shaft. The two levels of covered bridges lead into the apartments. Look for a broken music room in the east tower and the projecting balcony on the south face of the west tower.
5. Face north from the balcony. Use the fork on the far-left relay. The three shutters open from left to right over about four seconds. Count the ivory studs above each window or the white tiles beneath it. Switch off and wait for all three to close before replaying. The caretaker’s copy of *Three Windows* is at the east end.
6. Return south from the laundry to the clock or take the eastern loop down to the pumps.

#### Original South Gate route

For the original 109 × 90 × 57 preview alone, start seven blocks above the lowest water block. Leave 24 blocks west, 84 east, 88 north and one south. Face north.


```mcfunction
/place template bellwake:city/south_gate ~-24 ~-7 ~-88
```

1. Swim north under the brass arch. At the first junction turn east along the ochre strip. The tube turns north toward the twin stacks.
2. Swim between the piston banks. At the end of the floor strip, use a Repair Fork on the relay immediately east of the iron hatch. The lamp comes on and the hatch opens. Keep it open while you swim down.
3. Swim north inside the maintenance chamber. The chest holds the *Last Shift* log. Return through the hatch.
4. Follow the west tube into Bell Station. Pass the ticket desks, turn south and swim across 16 blocks of open water to return to the gate. The route also works in reverse.

Wear a complete suit rated for your depth and carry charged backtanks. The South Gate loop stays flooded. The three wreck books are optional.

