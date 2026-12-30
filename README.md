![Bellwake](docs/banner.png)

# Bellwake 1.5.3 · Sunken Ships

Explore submerged wrecks with three diving suits powered by Create backtanks. Find a wreck with Sounder’s sonar, pry open a hatch with Breaker, or bring a flooded circuit back online with Lineman.

**Minecraft Java 1.21.1** · **NeoForge 21.1.269** · **Create 6.0.10** · **Java 21**

[Player guide](docs/guide.md) · [Build instructions](source/BUILD.md) · [Test report](docs/tests-1.5.3.txt)

![The sunken salvage tug and ocean liner](previews/Bellwake-wrecks.png)

*Offline renders of the ship templates with illustrative terrain and ambient daylight. Neither ship emits block light.*

## Find a ship

Search newly generated ocean chunks with structures enabled. Look for the tug’s yellow wheelhouse or the liner’s three red funnels. Sounder can pick up either ship within 48 blocks of its hull when the center chunk is loaded. Press **N** to switch on your helmet light before swimming into the hull or descending through a hatch. The ships have no light sources, even when their relays are powered. Wrecks generated in earlier versions keep their existing blocks.

| Vessel | Where to search | What to explore |
|---|---|---|
| Salvage tug | Oceans with enough depth | A 63-block hull, a salvage crane, twin boilers and three chests |
| Ocean liner | Deep oceans | A 109-block hull, a flooded atrium, six passenger cabins and five chests including the purser’s vault |

Use either of these commands with cheats enabled to locate a ship.

    /locate structure bellwake:salvage_tug
    /locate structure bellwake:ocean_liner

![Engine room, cargo chest, flooded atrium and reading alcove](previews/Bellwake-interiors.png)

*The top row shows the tug’s engine room and hold. The bottom row shows the liner’s atrium and reading alcove.*

## The liner’s waterline entrance

Follow the lower row of portholes on the port side below the bridge. A short chain marks the missing plate just under the dark strip. The opening is three blocks wide and two blocks high. Swim straight through to the mosaic floor, then up between the broken balconies.

![A small opening under the liner’s dark trim](previews/Bellwake-breach.png)

## Diving at depth

The helmet beams make dark surfaces easier to see at depth. Seabed footsteps and their sediment puffs now fall about 12% farther apart at the same walking speed.

[Compare the helmet beams and footsteps](previews/Bellwake-deep-water.html) with the offline demo from 1.5.2. Both effects are unchanged in 1.5.3. Download and open the HTML file in a browser.

## Choose a suit

| Suit | Built-in tool | Helmet beam | Air per use |
|---|---|---|---|
| Sounder | Scan for registered wrecks and nearby containers | Narrow warm-white searchlight, 18 blocks | 2 seconds |
| Breaker | Pry open closed iron and copper doors or trapdoors | Wide amber floodlight, 12 blocks | 4 seconds |
| Lineman | Energize relays, copper bulbs, buttons, levers and Create powered toggle latches | Cool white work light, 15 blocks | 3 seconds |

## Creative inventory

Press **E** in Creative mode and choose the **Bellwake** tab with the Sounder helmet icon. Use the page arrows if your modpack has multiple pages of tabs. Pick any complete suit, the Pressure Relay, and a fully charged copper or netherite Create backtank. Keep the tank in your inventory so the suit chestplate stays equipped. All three tools are built into their suits. Five hull plating blocks follow the tanks.

## First dive

1. Install Create and the file `bellwake-1.21.1-1.5.3.jar` in the `mods` folder on the client and server. Remove any older Bellwake JAR first.
2. Wear all four pieces of one suit. In Survival, charge a copper or netherite backtank with Create machinery, then carry it in your inventory, hotbar, or offhand.
3. Press **N** to toggle the headlamp. Each helmet remembers its setting. The beam follows your view and uses no air.
4. Press **V** to use the suit tool. Keep the right hand empty for Sounder and Breaker, or the left hand for Lineman. Both keys can be rebound under **Controls → Key Binds → Bellwake**.
5. Watch the air gauge. The reserve alarm sounds at 10% and becomes more frequent at 5%. At zero, normal Minecraft breath loss resumes.

![The three helmet beams switching on and off in a flooded wreck](previews/Bellwake-lights.gif)

*Offline preview using the packaged lighting shader and an illustrated wreck. The lights affect what players see and leave world light levels and mob spawning unchanged.*

## Explore the project

- [Player guide](docs/guide.md) covers recipes, movement, oxygen, tools, and commands.
- [Java sources](source/src/bellwake) and [resources](source/res) include the shader, sounds, particles, and recipes.
- [Editable models](models) include Blockbench projects, GLBs, and texture atlases.
- [Previews](previews) include suit renders, tool animations, and an audio demonstration.
- [Build and test instructions](source/BUILD.md) explain how to use local game libraries and repack edited models.

The [1.5.3 test report](docs/tests-1.5.3.txt) covers an isolated NeoForge server, headless client checks, and offscreen OpenGL rendering. Live graphical and multiplayer playtesting remains outstanding.
