# World and Generation

## Height and sections
| Constant | Value |
|---|---|
| `MIN_Y` / `FLOOR_Y` | -2308 / -2300 (bedrock floor) |
| `BASE_MIN_Y` | -100 (the floor before v0.1.18) |
| `MAX_Y` | 2044 (exclusive) |
| Sections | 272 sections of 16 blocks (4352 blocks) |
| Sea level / cloud layer / cirrus | Y 64 / Y 260 / Y 1100 |

Chunks keep only non-empty sections. Below Y -100 the **deep strata** (`MarshintineDeepStrata`) are generated lazily
as a player approaches (`ensure` / `stream` / `release`); pristine deep sections are never written to disk, only
edited ones (`deepGen` / `deepEdited` bit sets on the chunk). Tiers: -100..-700, -700..-1400, below -1400, with void
fog from Y -1900.

## Generation versions
New terrain features are gated by `MarshintineWorldgenSettings.genVersion`, stored per realm, so old realms never
change shape at the border of explored land:

| genVersion | Adds |
|---|---|
| 113 | the original generator |
| 114+ | spline terrain (continentalness, erosion, peaks and valleys), five biomes, Dwarven Cities, geodes |
| 118 | Alpine Cloud Peaks, Crimson-Gold Autumn, Petrified Sea Arches, Luminous Moss Grotto, Obsidian Ashlands, Skyward Archipelago |
| 119 | Sky Citadels |

## Pipeline per chunk
1. Column info from noise (biome by temperature, humidity, continentalness and river noise; height from splines).
2. Column fill, carvers (caves, ravines), ores and features, structures, sky islands.
3. Version-gated extras (World114 decoration, citadels) and preset hooks.

## Sky Citadels (v0.1.19)
One per 36 x 36-chunk cell (`MarshintineStratosphere.citadelIn`), between Y 1200 and 1950. `buildCitadel` writes
only the blocks inside the chunk being generated, so a citadel assembles itself as its chunks load.

## World types (v0.1.20)
`MarshintinePresets`: Highlands, Superflat, Skyblock, Deep Cavern (start chamber at Y -400) and Amplified Crags
(scaled spline heights). Stored as a trailing tag in world.dat; the empty types skip the deep strata.
