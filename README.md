![Bellwake](docs/banner.png)

# Bellwake Diving Suits

Explore submerged wrecks with three diving suits powered by Create backtanks. Find a wreck with Sounder’s sonar, pry open a hatch with Breaker, or bring a flooded circuit back online with Lineman.

**Minecraft Java 1.21.1** · **NeoForge 21.1.269** · **Create 6.0.10** · **Java 21**

[Download Bellwake 1.4.2](https://github.com/Sgtwaffles22/bellwake/releases/download/v1.4.2/bellwake-1.21.1-1.4.2.jar) · [All release files](https://github.com/Sgtwaffles22/bellwake/releases/tag/v1.4.2) · [Player guide](docs/guide.md) · [Building from source](source/BUILD.md)

![Sounder, Breaker and Lineman helmet models](previews/Bellwake-helmets.png)

## Choose a suit

| Suit | Built-in tool | Helmet beam | Air per use |
|---|---|---|---|
| Sounder | Scan for registered wrecks and nearby containers | Narrow warm-white searchlight, 18 blocks | 2 seconds |
| Breaker | Pry open closed iron and copper doors or trapdoors | Wide amber floodlight, 12 blocks | 4 seconds |
| Lineman | Energize relays, copper bulbs, buttons, levers and Create powered toggle latches | Cool white work light, 15 blocks | 3 seconds |

## Creative inventory

Press **E** in Creative mode and choose the **Bellwake** tab with the Sounder helmet icon. Use the page arrows if your modpack has multiple pages of tabs. Pick any complete suit, the Pressure Relay, and a fully charged copper or netherite Create backtank. Keep the tank in your inventory so the suit chestplate stays equipped. All three tools are built into their suits.

## First dive

1. Install Create and the [Bellwake JAR](https://github.com/Sgtwaffles22/bellwake/releases/download/v1.4.2/bellwake-1.21.1-1.4.2.jar) in the `mods` folder on the client and server. Remove any older Bellwake JAR first.
2. Wear all four pieces of one suit. In Survival, charge a copper or netherite backtank with Create machinery, then carry it in your inventory, hotbar, or offhand.
3. Press **N** to toggle the headlamp. Each helmet remembers its setting. The beam follows your view and uses no air.
4. Press **V** to use the suit tool. Keep the right hand empty for Sounder and Breaker, or the left hand for Lineman. Both keys can be rebound under **Controls → Key Binds → Bellwake**.
5. Watch the air gauge. The reserve alarm sounds at 10% and becomes more frequent at 5%. At zero, normal Minecraft breath loss resumes.

![The three helmet beams switching on and off in a flooded wreck](previews/Bellwake-lights.gif)

*Offline preview using the packaged lighting shader and an illustrated wreck. The lights affect what players see and leave world light levels and mob spawning unchanged. This version adds diving equipment and a pressure relay. It does not generate new wrecks or cities.*

## Explore the project

- [Player guide](docs/guide.md) covers recipes, movement, oxygen, tools, and commands.
- [Java sources](source/src/bellwake) and [resources](source/res) include the shader, sounds, particles, and recipes.
- [Editable models](models) include Blockbench projects, GLBs, and texture atlases.
- [Previews](previews) include suit renders, tool animations, and an audio demonstration.
- [Build and test instructions](source/BUILD.md) explain how to use local game libraries and repack edited models.

The [1.4.2 test report](docs/tests-1.4.2.txt) covers an isolated NeoForge server, headless client checks, and offscreen OpenGL rendering. Live graphical and multiplayer playtesting remains outstanding.
