# Architecture

## Projects
| Path | Package | Role |
|---|---|---|
| `src/main/java` | `xyz.etworks.marshintine` | the game (client, co-op host and the headless server) |
| `MarshLauncher/` | `xyz.etworks.marshlauncher` | the launcher: profiles, PLAY, releases, mods, server panel, IRC |
| `data/`, `scripts/` | RBIScript | content and behaviour, loaded at start and on `/reload` |
| `structures/` | `.rbinbt` | structure templates |
| `textures/` | PNG atlases | terrain, items and GUI; never rewritten by code (changes are painted in memory) |

## The main loop
`MarshintineGameApp.run` owns the GLFW window and runs one loop:

1. **Input** (`MarshintineInputHandler`, GLFW callbacks) and menu screens (`BetaMenuSystem`).
2. **Fixed-step physics** at a fixed delta: movement, collisions, breaking, mobs, boats, Marshdust.
3. **Systems ticks**: weather and seasons, storms, the music director, scripting state, the Compendium.
4. **Render**: sky, chunks (`MarshintineTerrainRenderer`), translucent passes, entities, particles, then the HUD.

## Threads
| Thread | Work |
|---|---|
| main | GL, input, simulation, rendering |
| async mesher | builds chunk meshes from immutable snapshots (`MarshintineAsyncMesher`) |
| chunk generation | terrain for chunks the player approaches, or their saved copy (`MarshintineChunkStream`, v0.1.176) |
| save | region and data files (`MarshintineSaveManager`), including chunks streamed out |
| co-op | one reader per connection; results are queued back to the main thread |
| chat mesh | UDP peer-to-peer IRC-style chat |
| LAN beacon / scan | UDP 48321 while open to LAN or while the Multiplayer screen is open |

Rule: rendering and meshing never call `InfiniteChunkWorld.getBlock()` (which may generate); they read snapshots
or `getBlockIfLoaded`.

## Key classes
| Area | Classes |
|---|---|
| World | `InfiniteChunkWorld`, `MarshintineTerrainGen`, `MarshintineWorld114`, `MarshintineDeepStrata`, `MarshintinePresets` |
| Blocks and items | `MarshintineItemRegistry`, `MarshintineBlockData`, `MarshintineStates114` (block states), `MarshintineDecor` |
| Rendering | `MarshintineMeshBuilder`, `MarshintineTerrainRenderer`, `MarshintineLightColours`, `MarshintineCloudRenderer` |
| Creatures | `MarshintinePassiveMobs`, `MarshintineHostiles`, `MarshintineBosses`, `MarshintineWildlife` |
| Systems | `MarshintineMarshdust` (signals), `MarshintineStratosphere` (v0.1.19), `MarshintineCompendium` (v0.1.20) |
| Social | `MarshintineCoop`, `MarshintineIrcMesh`, `MarshintineSocialGlue`, `MarshintineMultiplayer`, `MarshintineDedicatedServer` |
| Saves | `MarshintineRegionXli`, `MarshintineChunkStream` (v0.1.176), `MarshintineRegionStorage`, `MarshintinePlayerData`, `MarshintineWorldLifecycle` |
| Audio | `MarshintineAudioMixer` (the one output, v0.1.28), `SoundEngine`, `MarshintineMusicDirector`, `MarshintineSoundtrack`, `MarshintineRainAudio`, `MarshintineWindAudio` |
| Input | `MarshintineInputHandler` (GLFW callbacks), `MarshintineControls` (bindings, touchpad helpers, v0.1.27), `MarshintineGamepad`, `GameOptions` |
| Scripting | `MarshintineScripting`, `MarshintineRbisHost` (bindings for `rbis.jar`) |
