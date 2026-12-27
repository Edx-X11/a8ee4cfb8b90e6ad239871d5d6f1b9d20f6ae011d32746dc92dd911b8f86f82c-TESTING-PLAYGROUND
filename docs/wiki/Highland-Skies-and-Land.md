# Highland Skies and Land

Added in Alpha v0.1.155. The code is in `MarshintineNaturalSlabs` (the land) and `MarshintineVolumetricClouds` (the sky).

![Volumetric clouds at dusk](../screenshots/highland-skies-dusk.jpg)

## Natural terrain slabs

Blocky ground used to climb only in whole blocks. In land generated from v0.1.155 on (generation 172), the generator lays a half-height slab at the foot of each one-block step, so hillsides rise in half steps and terrace edges soften.

![Half steps on a meadow above a loch](../screenshots/natural-slabs.jpg)

**Where slabs go.** The generator works out a smooth height for every column before cutting it to whole blocks. A column gets a slab when all of these are true:

- its smooth height reaches the upper half of its top block
- ground exactly one block higher stands on at least one of its four sides
- none of its four sides is lower
- its top block is a ground the slabs come in, with open air (or a flower, heather or snow layer) above it

That means:

- **flat ground** never gets a slab, so no stray bumps
- **a slope that climbs one block every two columns** becomes an even ramp of half steps
- **a steep slope** (one block every column) keeps its clean staircase
- **cliffs and cave mouths** are left alone

Slabs are placed last, so nothing stands on one. The result is the same every time and matches across chunk borders.

**Materials** (standing-stone metas 20..30): grass, dirt, stone, snow, sand, gravel, lush moss, mycelium, peat, clay and sandstone, each matching the ground under it.

- A grass slab takes its biome's grass colour.
- Its sides show the top half of the grass side, so the green fringe lines up with the ground around it. With Better Grass on, a side above grass turns green.
- The grass under a slab stays grass.

**Using them:**

- You **walk up** anything half a block high without jumping, and the view glides up instead of snapping.
- A slab **digs** like its ground, needs the same tool, and **drops** what the full block drops: dirt from grass, cobblestone from stone.
- Your **aim** passes over its open top, so you can still reach the block behind it. Placing on its top puts the block above it.
- **Items** rest on it, **animals** walk over it, and your **footsteps** sound like its ground.

Your old realms keep their land exactly as it was; only newly generated chunks get slabs.

## Volumetric clouds

The flat 12-block cloud tiles have become a deep layer of cloud between Y 246 and Y 290. The sky is marched through pixel by pixel in a shader.

![Fair-weather cumulus](../screenshots/highland-skies-day.jpg)

**Shape.** A small tiling noise sheet is made in memory when the game starts; nothing is loaded from disk. Since v0.1.157 every channel is fractal Perlin noise, layered like a cloud map painted in an art program, so the clouds are soft, billowing and frayed rather than round lumps:

- broad coverage (3 cells across, 6 layers)
- the clouds' own shapes (6 cells, 6 layers)
- fine detail at two scales, for torn, wispy edges

The coverage and shape channels are evened out by rank, so a sky set to 40% cover really is about 40% cloud, and each cloud fades in softly at its edge.

Where the shape is strongest the cloud rises highest, so each cloud is a heap with a flat base. The fine layers fray the edges, more towards the top. Under heavy cover a low sheet joins the heaps into an overcast.

**Māddie's cloud map and the height map (v0.1.159).** The game now ships Māddie's own painted cloud map as `textures/environment/cloud_map.png`, so its shapes are the default sky. A second sheet, the **height map**, says how tall the cloud stands at each place. It comes from a painted `cloud_height.png` if there is one; otherwise from the cloud shapes, blurred a little (the middle of a big cloud is tallest, its edges low), with lumpy billows on top. The layer is deeper too (Y 226 to 298), so clouds stand as full, domed heaps with flat bases instead of slabs of one thickness. Fair weather is a little cloudier (40% to 46%).

Both pictures are looked for in this order: a resource pack folder or zip in `resourcepacks/` (`textures/environment/<name>`), then the game's own `textures/environment/`.

![Heaped clouds from above](../screenshots/clouds-heaped.jpg)

**A painted cloud map.** Since v0.1.158 a resource pack (or the game) can give `textures/environment/cloud_map.png`: any size, light where cloud is. Its brightness becomes the clouds' shapes and, blurred, their broad coverage; the fine fraying stays generated. Without one, the clouds use the generated noise.

![Clouds shaped by a painted map, at dusk](../screenshots/cloud-map-dusk.jpg)

**Light.** At each step the shader looks a little way towards the sun to see how much cloud is in the way. That gives:

- bright tops and dark bellies
- the shining rim round a cloud near the sun
- soft ambient light from the sky

The sun's colour follows its height: white gold by day, orange and rose at dawn and dusk, and faint blue moonlight at night. At dawn and dusk the sky also glows warm on the sun's side.

**Weather.**

| Weather | Cover |
|---|---|
| Fair | 27% to 53%, different each day |
| Rain | 74% |
| Thunderstorm | 93%, piled higher and much darker |

The sky changes slowly from one to the next. The whole layer drifts east on the wind (2.2 blocks a second) and slowly changes shape as it goes.

![A thunderstorm sky](../screenshots/highland-skies-storm.jpg)

**Settings.** **CLOUDS** in Video Settings switches between:

- **VOLUMETRIC**, the default
- **CLASSIC**, the old tiles and the high cirrus
- **OFF**

If the graphics card cannot build the shader, the classic clouds are drawn instead. The option is saved as `volumetricClouds` in `options.properties`.

**How it is drawn.** The clouds are drawn on the layer's floor or roof, whichever the camera looks through (both when the camera is inside the layer). They are depth-tested, so hills and buildings in front hide them.

- The march takes 44 steps, with a 5-step look towards the sun at each.
- With volumetric clouds on, the far plane is at least 1150 blocks, so the clouds reach almost to the horizon.
- They fade into the haze at their edge.

## For developers

- `MarshintineNaturalSlabs.apply(chunk, columns)` is the generation pass. `ColumnInfo.frac` is the smooth height's fraction.
- `is`, `material`, `drop`, `mineAs`, `top` and `soundAs` answer questions about a slab.
- `MarshintineBlockProps.selectionBox(id, meta)` and `selectionContains(id, meta, ...)` know a block's state.
- `MarshintineVolumetricClouds` has pure functions for tests:
  - `light`, `ambient`, `duskGlow` and `coverTarget`
  - `sheets` and `reach`
  - `noiseTexels`
- Showcase scripts accept the weather `storm`.
- Tests: `V01155SkiesTest` (59 checks).
