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

## v0.1.158: built like the near land

![The far land at HIGH detail](../screenshots/far-land-west.jpg)

Since v0.1.158 the far land is built in columns, like the near land, so it reads as the same blocky world all the way to the horizon:

- Each cell is a flat top with real sides down to its lower neighbours: grass over earth, snow over rock, sand over sandstone. Sides darken towards their foot.
- Colours are the real textures' own colours, read from the terrain atlas (and so from your resource pack), with grass and leaves tinted by their biome exactly as up close.
- Woods are single tree crowns, not a flat canopy. Steep ground shows rock, cells vary a little in shade like blocks do, and hollows sit in shade.

**The land you have seen.** Every full chunk the game meshes in the overworld leaves its real surface behind: for each column its topmost solid, leafy or watery block (grass, flowers and torches are seen through). Far tiles use that before the generator's guess, so towns, keeps, ruins, trees, lochs and everything you have built still stand on the horizon as they really are.

- A coarse far cell shows its tallest column, so a lone tower or tree is not lost.
- It is saved with the realm in `far_lod/` (one small compressed file per 32 x 32 chunks, written whole and then moved into place), so the far land of a realm you return to is ready at once.
- When you see new land, the far tiles there are rebuilt in the background while the old ones are still drawn.

**FAR LAND DETAIL** in Video Settings:

| Setting | Sample size by distance | |
|---|---|---|
| LOW | 2 / 4 / 8 / 16 blocks | lightest |
| MEDIUM (default) | 1 / 2 / 4 / 8 blocks | single blocks just past the full chunks |
| HIGH | 1 / 2 / 4 / 8 blocks, each further out | single blocks out to 384 |

(v0.1.159 made every level a step finer than v0.1.158.)

Flat runs of the same top are drawn as one quad, so a meadow or a loch costs little. When nothing has been made yet for a tile, a quick coarse one comes first and the fine one follows.

![From above: woods, rivers, beaches and crags](../screenshots/far-land-above.jpg)

## v0.1.159: finer detail

![The far land at HIGH in v0.1.159](../screenshots/far-detail-high.jpg)

- **Finer at every level** (see the table above).
- **Texture speckle.** The game reads each block texture's four brightness quarters (darkest to lightest). A far cell takes one of them by place, so stone looks patchy, sand smooth and grass mottled, like the blocks themselves. Coarse cells, which stand for many blocks, speckle more softly.
- **Corner shade.** A top at the foot of a rise is a shade darker for each higher neighbour, so terraces, cliffs and crowns show depth from afar.
- **Round tree crowns.** For 1- and 2-block cells, trees stand on a jittered 5-block grid in world space (so neighbouring tiles agree on them) and lift a round crown above the ground, highest in the middle. Each cell takes the leaf colour of its own biome.
- **No holes while loading.** A fine tile is only asked for once something is already drawn there, so distant places are never left waiting behind a queue of fine tiles.

## For developers

- `MarshintineFarTerrain`:
  - `nearChunks(rd)`, `far(rd)`, `step(dist)`, `viewBlocks(rd, overworld)` and `wanted(px, pz, rd)` describe the view.
  - `sample(seed, x, z, settings, column)` gives the far colour and height of one column.
  - `fogBlocks` and `fogStart()` set the haze, which the terrain shader shares.
- `GameOptions.renderDistance` is now 2..100. `SodiumRendererOpt.renderDistance` (full chunks) is `min(renderDistance, 12)`.
- Showcase `distance N` accepts up to 100.
- `capture(chunk)`, `captureSome(world, n)`, `captured(x, z, step)`, `open(realmFolder)`, `save()`; `fillColours(atlas)`; `step(dist, detail)`.
- `MarshintineRegionStorage.writeAtomicBytes` writes a binary file the safe way.
- Showcase: `fardetail N`, `cloudmap <file>`.
- `speck(id, colour, x, z, step)`, `shadeCorners(tile)`, `crowns(...)`; `GameApp.atlasColour(id, 2..5)` gives a texture's brightness quarters.
- Tests: `V01157FarHorizonsTest`, `V01158FarLandTest`, `V01159FarDetailTest`.
