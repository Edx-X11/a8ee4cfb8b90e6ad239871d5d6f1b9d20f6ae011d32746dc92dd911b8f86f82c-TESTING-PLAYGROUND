# src/

`main/java/xyz/etworks/marshintine/` is the whole game (about 280 classes). Good places to start:

| Class | Role |
|---|---|
| `MarshintineSafeLauncher` | entry point (crash guard, data folder, arguments) |
| `MarshintineGameApp` | the game loop: input, physics, rendering, HUD |
| `InfiniteChunkWorld` | the block world: 16 x 16 chunks of 272 sections (Y -2308 .. 2043) |
| `MarshintineTerrainGen`, `MarshintineWorld114`, `MarshintineBiomes118`, `MarshintineDeepStrata` | world generation |
| `MarshintineMeshBuilder`, `MarshintineTerrainRenderer` | meshing and the GLSL terrain shaders (RGB light) |
| `MarshintineRegionStorage`, `MarshintineRegionXli`, `MarshintineRealmLayout` | saving: `.rbiregionxli` regions and the realm folder layout (`MarshintineRegionXlav` reads the older regions) |
| `MarshintineItemRegistry`, `IDS.md` | every block and item id |
| `MarshintineRbisHost` | the bridge to RBIScript (`data/`, `scripts/`, mods) |

`main/resources/structures/` holds the built-in `.rbinbt` structures packed into the jar.
