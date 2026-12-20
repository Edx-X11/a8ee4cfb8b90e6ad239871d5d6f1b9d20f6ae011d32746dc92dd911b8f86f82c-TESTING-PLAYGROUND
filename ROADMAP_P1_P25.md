# Marshintine work plan, passes p1 to p25

Status as of this session. "Done" passes are compiled and, where they do not need a graphics card,
covered by headless checks. Nothing in this list has been run in a game window by the author of the
changes; see "Not yet verified" at the end.

## Done in this session

| Pass | What changed | Files |
|---|---|---|
| p1 | **Inventory opens with E.** The key handler had no E binding at all. E also closes inventory, crafting table, chest, kiln, enchanting and tinker screens. | `MarshintineInputHandler` |
| p2 | Items left in the 2x2 and 3x3 crafting grids are returned when a screen closes (the old code returned an empty temporary array). Crafting shortcut keys no longer fire while typing in the item search box. | `BetaMenuSystem`, `MarshintineInputHandler` |
| p3 | Camera: the `fov` setting is honoured (was fixed at 70), eye height uses the smoothed sneak and view-bob values that already existed but were unused, and block targeting uses the same eye height as the camera. | `MarshintineGameApp` |
| p4 | Third-person camera shortens against solid blocks instead of passing through them. | `MarshintineGameApp` |
| p5 | Sleeping stays in first person at pillow height with a fade, instead of switching to the 3.8-block pulled-back camera that clipped through walls. Hand and avatar are hidden while asleep. | `MarshintineGameApp` |
| p6 | Saved look direction (yaw and pitch in `realm.dat`) is restored on load; it was saved but never read. Spawn-area chunk rounding fixed for negative coordinates. | `MarshintineWorldLifecycle` |
| p7 | **Render-distance lag.** Measured: 97% of every chunk's geometry was cave walls between y 10 and 50 that cannot be seen from the surface (about 64,600 vertices per chunk, 3,900 of them visible). Cave geometry now goes to its own buffer that is built only within 2 chunks of the player and drawn within 1 chunk (2 when underground). | `MarshintineMeshBuilder`, `MarshintineTerrainRenderer`, `InfiniteChunkWorld`, `MarshintineAsyncMesher`, `FerriteChunkPool` |
| p8 | Render distance setting is used as set (it was silently capped at 4 while fog assumed the full value). Chunks are meshed only once their neighbours exist, so border faces are right the first time; the loading screen generates one extra ring and pre-meshes a complete 3x3. | `MarshintineTerrainRenderer`, `MarshintineLoadingScreen` |
| p9 | Main-thread stalls removed: during play, world reads no longer generate terrain on the render thread (missing chunks are queued to the workers); random ticks and mob spawning skip unloaded areas; sound-environment analysis runs 4 times a second instead of 240; holding a torch re-meshes once per half second instead of about 18 times; event polling removed from world generation; a block edit made while a mesh was building is no longer lost. | `InfiniteChunkWorld`, `MarshintineGameApp`, `MarshintineTerrainRenderer` |
| p10 | Generated treasure chests work. World generation placed id 27 (the Charcoal item, drawn as stone) where chests were meant; they are now real chests (id 14) and roll their loot table the first time they are opened. | `InfiniteChunkWorld`, `MarshintineGameApp`, `MarshintineInputHandler` |
| p11 | `MarshintineItemRegistry` no longer throws when first used (id 12, Stick, was never registered). | `MarshintineItemRegistry` |
| p12 | RBIScript data: `music_interval_seconds` fixed (180), biomes and worldgen agree on sea level 63 and `:edx_seedgen`, files load in a fixed order, missing declarations added, and a startup validator reports syntax errors and unknown ids. | `data/`, `scripts/`, `RbisValidator`, `RbiContentLoader` |
| p13 | Companions (your p72 pass): Highland Wolfhound and Golden Eagle. Sneak + right-click with Golden Roast (47) or Loch Trout (46) to tame, sneak + right-click the companion to cycle Follow / Stay / Fetch, `/pet` lists them. The wolfhound follows the ground and paddles on water. | `MarshintineCompanionEngine`, `MarshintineCompanionRenderer3D`, `SlashCommandSystem` |

| p13b | **X-ray holes when mining (reported after the first build).** Root cause was older than the cave split: the greedy mesher wrote every merged +X (east-facing) face with its height used as its width, so any non-square run of east faces left holes beside overlaps. Fixed. Also: cave walls are now built and drawn for every chunk within 2 chunks (3 when under a roof; previously 1 on the surface), and digging re-meshes any neighbour chunk whose cave cut the new opening lowers. A headless test digs six shafts into caves and finds 0 missing faces out of about 40,000 reachable faces each. | `MarshintineMeshBuilder`, `MarshintineTerrainRenderer`, `InfiniteChunkWorld` |
| p14 (part) | Id audit of all unconnected classes: `ID_AUDIT_P14.md` lists 41 places where a class's comment names a different block or item than the game's id table (for example 39 "Rose Kiln" is Magma in game, 27 "Chest" is Charcoal, 40 "Paper" is the Bookshelf). Fixed for the first group: fishing no longer accepts the Pickarang (56) and accepts the Fishing Rod (139); tilling uses real shovels and hoes instead of id 17 (a pickaxe). | `ID_AUDIT_P14.md`, `MarshintineFishingEngine`, `MarshintineFarmingEngine` |
| p15 (part) | `MarshintineSubsystemOrchestrator` created, with an on/off switch per subsystem. Connected: fishing, waystones (Crystal Lamp, empty hand), berry foraging (bushes now regrow; the old code gave two free berries every click), farming (harvest, fertilise, plant, till) and husbandry (breeding). Fishing and husbandry aimed behind the player; both now aim forward. Husbandry's duplicate shearing (unlimited wool) was dropped. Stray drawing code inside the right-click callback was removed. | `MarshintineSubsystemOrchestrator`, `MarshintineInputHandler`, `MarshintineGameApp`, `MarshintineHusbandryEngine` |

## Alpha v0.1.3

Options menu with `options.properties`, the 20-minute day, flood-filled sky light with shader-side night and
held-torch light, dark cave fog, weather only under open sky, waterlogged blocks 173..181, rebuilt icebergs,
anchored kelp, falling sand and gravel, flat glow lichen and the purple heather. Details in `CHANGELOG.md`.

## Alpha v0.1.2

World height Y -100..911 with section storage, oceans and ocean biomes, sea temples and survival islands,
per-world player saves, int inventories, blocks 156..172, translucent ice, the 3D lantern and seamless water.
Details in `CHANGELOG.md`.

## Alpha v0.1.1

Flowing and infinite water, 3D clouds, the sun/moon/stars pass switched on, rebuilt passive mobs, texture
fixes, the `.rbiregionsxla` region format and the first round of id fixes. Details in `CHANGELOG.md`.

## What the audit found

- 88 of the 182 classes are **not connected to the running game**: bees, butterflies, alchemy, tea,
  tavern, signals, kinetics, pipes, rails, minecarts, boats, villagers, wandering merchant, sentinels,
  bosses, runestones, baubles, armour, cartography, acoustics, gamepad. They compile but nothing calls
  them. `MarshintineSubsystemOrchestrator` was never created.
- Five right-click handlers inside `MarshintineGameApp` (fishing, waystones, berry bushes, farming,
  husbandry) are never called, so those engines tick but cannot be used.
- Many of the unconnected classes were written against a **different id table** than the game uses.
  Examples: they treat 39 as the Rose Kiln (in game 39 is Magma; the kiln is 8), 65 as a fence gate
  (in game Timber Slab) and 27 as a chest (in game Charcoal; the chest is 14). Switching them on as
  they are would make them act on the wrong blocks.
- `MarshintineItemRegistry` is used by nothing yet; inventories are still `byte[]`.
- Three save paths run side by side (`realm.dat`, the `.rbinbt.gz` active-realm file, region files).
- Custom atlas protection is already in place in code; nothing overwrites an existing atlas PNG.
- There is no Gradle test task and no test source set.

## Planned

| Pass | Scope |
|---|---|
| p14 (rest) | Fix the 41 listed mismatches, plus uncommented magic numbers the audit cannot see, class by class as each group is connected. |
| p15 (rest) | Move the remaining tick and render calls into the orchestrator (`tickAll`, `render3DAll`, `renderHud2DAll`). |
| p16 | Signals, kinetics and item pipes. |
| p17 | Rails, minecarts and boats (riding input, save state). |
| p18 | Villagers, trades, quests, wandering merchant; sentinels, bosses and dungeon puzzles. |
| p19 | Bees, butterflies, alchemy, cauldron, tea, kegs, tavern; station screens for kiln, anvil and apothecary table. |
| p20 | Adopt the item registry: `int[]` inventories with save migration, crafting registry (2x2 and 3x3, shaped and shapeless, craft-all), kiln smelting and fuel. |
| p21 | Bed placement and rotation audit in all four directions, both halves break together; survival loop (health, hunger, death, drops, respawn). |
| p22 | Bind the engine to RBIScript: blocks, items, tools, recipes, trades, loot, atmosphere and seasons read from data instead of Java constants. |
| p23 | One save format, companion and villager persistence, unload distant chunks to region files, corruption handling. |
| p24 | Rendering: better face merging on the surface, batched HUD text, entity culling, emissive light across chunk borders, connected textures, seasonal tints. |
| p25 | Audio wiring, gamepad, a Gradle test task with regression tests, `jpackage` release build and third-party notices. |

## The uploaded mod jars

Forestry, Tinkers' Construct, Quark, OptiFine, Ice and Fire and the others are other people's
copyrighted code and art. Nothing was decompiled or copied from them, and nothing from them should go
into a game that is sold. They are useful as a list of feature ideas; each Marshintine system is written
from scratch.

## Not yet verified

The changes compile against LWJGL 3.3.6 and pass headless checks for world generation, mesh splitting,
chest generation, the registry, the RBIScript validator and companion movement. Anything that needs a
window was not run: the new draw loop, the camera, the sleep fade, the inventory key and companion
rendering. First launch should check those, with the `[STAGE-MS]` lines in `latest_run.log` at render
distance 4, 6 and 10.
