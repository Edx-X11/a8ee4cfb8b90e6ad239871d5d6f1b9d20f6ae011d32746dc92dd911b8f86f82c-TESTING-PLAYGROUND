# Far Horizons

Added in Alpha v0.1.157. The code is in `MarshintineFarTerrain`.

![Lochs and mountains past the full chunks, at dusk](../screenshots/far-horizons-dusk.jpg)

## Render distance 2 to 100

**RENDER DISTANCE** in Video Settings now runs from 2 to 100 chunks (32 to 1600 blocks).

- **Up to 12 chunks** everything is full chunks: every block, meshed and lit, with mobs, machines and particles, as before.
- **Past 12** the slider shows "(FAR LAND)". Full chunks still stop at 12. From there out to your distance, the land is drawn as **far terrain**.

Far terrain is drawn in the overworld only. In other dimensions, and deep underground, the view stops at the full chunks.

## What far terrain is

The far terrain is a light height map of the real land. It comes from the same generator, with the same seed, so the hills, lochs, coasts, snow lines and forests on the horizon are the ones you will walk to.

| Ground | Far colour |
|---|---|
| Sea and lochs | flat at sea level, in their biome's water colour, darker in deep water |
| Grass | the biome's grass colour |
| Woods | a darker canopy five blocks above the ground |
| Beaches and dunes | sand |
| Badlands | terracotta |
| Above the tree line | grass turning to rock |
| Above the snow line | snow |
| Cliffs and steep slopes | bare rock |

It is lit by the sun (and dimmed at night) and laid into the haze. With far land on, the haze starts further out and fades the land gradually towards the horizon. At dawn and dusk the haze warms so the far land meets the glowing sky.

![The view west over the lochs](../screenshots/far-horizons-west.jpg)

## Keeping it fast

| | |
|---|---|
| Tiles | 256 x 256 blocks, made on one low-priority background thread and reused as you move |
| Detail | a sample every 4 blocks out to 512 blocks, every 8 out to 1024, every 16 beyond |
| Cost | a sample takes the generator about 4 microseconds; a full 100-chunk view is about 150 tiles and 100 000 samples, under a second of background work |
| Drawing | each tile is one display list, built once; per frame the game only calls the lists, with no work per vertex on the CPU |
| Near the player | cells under the full chunks are left out (rebuilt when the edge of the full chunks moves), so far land never pokes through real land |
| Seams | a skirt round each tile hides cracks between fine and coarse tiles |
| Memory | tiles not drawn for a while are dropped |

While a tile is being made, a coarser one already made is drawn in its place, so the horizon fills in quickly.

## For developers

- `MarshintineFarTerrain`:
  - `nearChunks(rd)`, `far(rd)`, `step(dist)`, `viewBlocks(rd, overworld)` and `wanted(px, pz, rd)` describe the view.
  - `sample(seed, x, z, settings, column)` gives the far colour and height of one column.
  - `fogBlocks` and `fogStart()` set the haze, which the terrain shader shares.
- `GameOptions.renderDistance` is now 2..100. `SodiumRendererOpt.renderDistance` (full chunks) is `min(renderDistance, 12)`.
- Showcase `distance N` accepts up to 100.
- Tests: `V01157FarHorizonsTest`.
