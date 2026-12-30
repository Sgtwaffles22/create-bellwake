![Bellwake](docs/banner.png)

# Bellwake 1.5.5 · Dark Wreck Interiors

Choose your suit for the depth of the dive, then pack the tools you need. You can now descend in Breaker, scan the hull with sonar and open the vault with a repair fork, all on the same Create air supply.

**New in 1.5.5** · When you swim under a deck in The Long Descent’s deep oceans, the water seen through windows and hull breaches stays as dark as the water outside. The fix works on existing wrecks. Press **N** to light the compartment with your helmet.

**Upgrading from 1.5.3?** Your armor still fits. Tools are now separate items. Craft them or take them from the Bellwake Creative tab before heading out. Check your depth before resuming a dive in Survival.

**Minecraft Java 1.21.1** · **NeoForge 21.1.269** · **Create 6.0.10** · **Java 21**

[Player guide](docs/guide.md) · [Source ZIP](https://github.com/Sgtwaffles22/bellwake/releases/download/v1.5.5/Bellwake-1.5.5-source.zip) · [Build instructions](source/BUILD.md) · [Test report](docs/tests-1.5.5.txt)

![The sunken salvage tug and ocean liner](previews/Bellwake-wrecks.png)

*Offline renders of the ship templates with illustrative terrain and ambient daylight. Neither ship emits block light.*

## Find a ship

Search newly generated ocean chunks with structures enabled. Look for the tug’s yellow wheelhouse or the liner’s three red funnels. Handheld Sonar can pick up either ship within 48 blocks of its hull when the center chunk is loaded. Press **N** to switch on your helmet light before swimming into the hull or descending through a hatch. The ships have no light sources, even when their relays are powered. New wrecks check the seabed across the hull, including the deep ocean floor carved by The Long Descent. Wrecks already generated stay in place.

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

## Choose a suit

| Suit | Standard depth | Deep worlds | Underwater movement |
|---|---:|---:|---|
| Sounder | 48 m | 600 m | Fastest swimmer |
| Lineman | 80 m | 1,200 m | Holds depth when you stop swimming |
| Breaker | 120 m | 1,800 m | Settles to the bottom for salvage work |

Deep ratings apply where the minimum build height is Y −512 or lower, including The Long Descent’s deep oceans. The visor shows the active limit. In Survival and Adventure, **LIMIT** warns you at 90%. **ASCEND** means you have exceeded the rating. Get back to the rated depth or shallower within one second to avoid damage.

![The three depth gauges in safe, warning and over-limit conditions](previews/Bellwake-depth.png)

## Pack your tools

| Held item | What it does | Air per use | Cooldown |
|---|---|---:|---:|
| Handheld Sonar | Finds wrecks and nearby containers | 2 s | 6 s |
| Hydraulic Claw | Opens closed iron or copper doors and trapdoors | 4 s | 1.5 s |
| Repair Fork | Operates relays, bulbs, buttons, levers and Create powered toggle latches | 3 s | 1.25 s |

Right-click to use a tool or press **V**. The key chooses a tool in your main hand first, then checks your offhand. If you hold two tools, swap hands with **F** to select the other one. Each tool type has its own cooldown. All three require a complete matching suit and draw from its Create backtank in Survival.

![Inventory icons for sonar, claw and fork](previews/Bellwake-items.png)

## Helmet lights and landing sounds

The helmets now preserve block colors at close range, including where beams overlap. A heavy metal impact plays when you descend onto the ocean floor. Download the [interactive lamp comparison](previews/Bellwake-headlamps.html) and open it in a browser, or [listen to the landings](previews/Bellwake-landings.wav) in Sounder, Lineman and Breaker order.

## Creative inventory

Press **E** in Creative mode and choose the **Bellwake** tab with the Sounder helmet icon. Use the page arrows if your modpack has multiple pages of tabs. Pick any complete suit, the Pressure Relay, and a fully charged copper or netherite Create backtank. Keep the tank in your inventory so the suit chestplate stays equipped. The three tools follow the five hull plating blocks at the end of the tab.

## First dive

1. Install Create and the file `bellwake-1.21.1-1.5.5.jar` in the `mods` folder on the client and server. Remove any older Bellwake JAR first.
2. Wear all four pieces of one suit. In Survival, charge a copper or netherite backtank with Create machinery, then carry it in your inventory, hotbar, or offhand.
3. Press **N** to toggle the headlamp. Each helmet remembers its setting. The beam follows your view and uses no air.
4. Hold a tool and press **V**. Both keys can be rebound under **Controls → Key Binds → Bellwake**.
5. Watch the air gauge. The reserve alarm sounds at 10% and becomes more frequent at 5%. At zero, normal Minecraft breath loss resumes.
6. Watch your depth and reserve enough air for the return to the surface.

## Explore the project

- [Player guide](docs/guide.md) covers recipes, movement, oxygen, tools, and commands.
- [Java sources](source/src/bellwake) and [resources](source/res) include the shader, sounds, particles, and recipes.
- [Editable models](models) include Blockbench projects, GLBs, and texture atlases.
- [Previews](previews) include suit renders, tool animations, and an audio demonstration.
- [Build instructions](source/BUILD.md) explain how to use local game libraries and repack edited models.

The [1.5.5 test report](docs/tests-1.5.5.txt) covers an isolated NeoForge server, headless client checks, and offscreen OpenGL rendering. Live graphical and multiplayer playtesting remains outstanding.
