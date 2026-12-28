# World and Generation

## Height and sections (v0.1.175 the Taller World)
| Constant | Value |
|---|---|
| `MIN_Y` / `MAX_Y` | -8196 / 8188 (exclusive): 16,384 blocks, 1,024 sections of 16 |
| `DEEP_FLOOR_Y` | -8180: the bedrock floor of a realm made since v0.1.175 |
| `FLOOR_Y` | -2300: the bedrock floor of an older realm (and of Superflat, Skyblock and the other presets) |
| `BASE_MIN_Y` | -100 (the floor before v0.1.18) |
| Sea level / cloud layer / cirrus | Y 64 / Y 260 / Y 1100 |

`InfiniteChunkWorld.floorY(settings)` gives a realm's floor. The grid of sections is the one used since v0.1.18 (it
only grew at both ends), and regions save sections by their absolute Y, so every saved block keeps its place. An
older realm keeps its floor at -2300 and its deep strata exactly as before, and gains the open air from 2044 up to 8187.

Chunks keep only non-empty sections. Below Y -100 the **deep strata** (`MarshintineDeepStrata`) are generated lazily
as a player approaches (`ensure` / `stream` / `release`); pristine deep sections are never written to disk, only
edited ones (`deepGen` / `deepEdited` bit sets on the chunk).

| Tier | Y | |
|---|---|---|
| I, the Undercroft | -100 .. -700 | slate and granite, winding tunnels, aquifers |
| II, the Basalt Deeps | -700 .. -1400 | basalt, wide caverns, richer cobalt and amethyst |
| III, the Ember Abyss | -1400 .. -2300 | magma veins, lava-lake caverns, rose crystal, ember garnets |
| IV, the Crystal Halls | -2300 .. -3600 | tall halls in basalt and calcite, walls of budding corundum, corundum clusters on the floors |
| V, the Hushed Deep | -3600 .. -5800 | the greatest voids, held up by slate pillars with faint ember seams; little ore, no water |
| VI, the Root Fire | -5800 .. -8180 | obsidian and basalt over seas of magma (about -7900 .. -7300), ember garnets |

Tiers IV to VI exist in realms made since v0.1.175 (generation version 173). The void fog comes in from Y -1900 in an
older realm and from Y -7600 in a new one. Below Y -100 the F3 screen names the stratum instead of the biome, and no
sun or stars are drawn through the rock overhead.

**Meshing a tall column.** A chunk column can hold the surface and, thousands of blocks below, the deep sections round
a player down there. A column whose blocks have a gap of three or more empty sections is meshed as separate bands
(`MarshintineMeshBuilder.Snapshot.below`), each only as tall as its own blocks; a band under the ground above it gets
no sky light, and a band deep underground is drawn as cave geometry (only near the player).

## Generation versions
New terrain features are gated by `MarshintineWorldgenSettings.genVersion`, stored per realm, so old realms never
change shape at the border of explored land:

| genVersion | Adds |
|---|---|
| 113 | the original generator |
| 114+ | spline terrain (continentalness, erosion, peaks and valleys), five biomes, Dwarven Cities, geodes |
| 118 | Alpine Cloud Peaks, Crimson-Gold Autumn, Petrified Sea Arches, Luminous Moss Grotto, Obsidian Ashlands, Skyward Archipelago |
| 119 | Sky Citadels |
| 120 | Old Keeps |
| 121-151 | see `MarshintineWorld114.GEN_VERSION`'s comment for each step |
| 152 | ruined Sky Gates in the Highlands (v0.1.94) |
| 153 | meteor-struck sky isles (v0.1.96) |
| 154 | Temples of Eon (v0.1.98) |
| 155 | biosphere rings and Sky Outposts (v0.1.100) |
| 156 | Battle Towers (v0.1.101) |
| 157 | Springcloud and Driftcloud banks (v0.1.102) |
| 158 | Crokelin fields (v0.1.103) |
| 159 | FluxPlains (v0.1.104) |
| 160 | Sky Crypts (v0.1.105) |
| 161 | the Shattered Tower of Marshintine (v0.1.106) |
| 162 | the Sky Gardens: farmsteads and glowvines (v0.1.109) |
| 163 | the Eloyion statues and the Crown's Sky Forge in the Shattered Tower (v0.1.110) |
| 164 | the Fortress of Yemora, its Archive and the labyrinth Crypt of Eons (v0.1.111) |
| 165 | the Grand Gateway of Yemora, and the fortress broken by the war (v0.1.113) |

## Pipeline per chunk
1. Column info from noise (biome by temperature, humidity, continentalness and river noise; height from splines).
2. Column fill, carvers (caves, ravines), ores and features, structures, sky islands.
3. Version-gated extras (World114 decoration, citadels) and preset hooks.

## Sky Citadels (v0.1.19)
One per 36 x 36-chunk cell (`MarshintineStratosphere.citadelIn`), between Y 1200 and 1950. `buildCitadel` writes
only the blocks inside the chunk being generated, so a citadel assembles itself as its chunks load.

## World types (v0.1.20)
`MarshintinePresets`: Highlands, Superflat, Skyblock, Deep Cavern (start chamber at Y -400), Amplified Crags and
(v0.1.45) Biospheres (`MarshintineBiosphereWorld`: domes on a 56-block grid over a sea, bridges, ore orbs)
(scaled spline heights). Stored as a trailing tag in world.dat; the empty types skip the deep strata.

## Old Keeps (v0.1.22, generator version 120)
`MarshintineOldKeeps`: at most one keep per 40 x 40 chunk cell (about three cells in four), its gate hall floor
between Y -70 and Y -30, placed by a seeded hash so it never leaves its cell. The layout is a fixed set of room boxes
(gate hall, four corridors, four wings); each chunk writes walls, then interiors, then fittings, clipped to itself,
and registers its own chests' loot. The gate ring is twelve Smooth Stone (25) state 15/16 cells round a 3 x 3
obsidian pit; a gate is open when all twelve are state 16.

## The Hollow (v0.1.22, dimension 2)
Generated by `MarshintineOldKeeps.generateHollow`: one island of hollowstone (radius 28, top Y 64) with six pillars
and an open gate at the origin, and islets of radius 4..10 in 48-block cells out to 400 blocks. Regions are saved
under `worlds/hollow/regions` (`dimensions/the_hollow` before v0.1.174); there are no deep strata. The return point (the overworld gate) is saved in world.dat's
portal list as an entry with dimension -2.

## The Hollow's biomes (v0.1.23)
`MarshintineHollowBiomes`: 96 x 96 cells out to 700 blocks, each with up to one big isle (radius 14..30, hills from
value noise, a wobbly rim) and one small islet. The cell's biome comes from two coarse noises (Mouldfen, Sporewood,
Gloomcap Forest, Bone Barrens, Basalt Spires). Giant mushrooms sit on a 7 x 7 grid and are written by every chunk
they cross. Gloomcaps (Smooth Stone state 21) are lit through a hook in the mesh builder's emitter scan.

### Four more biomes (v0.1.29)
`MarshintineHollowDepths` adds biomes 5..8. A third coarse noise splits each old biome's regions with a new one, so
the old biomes keep most of their ground:

| Biome | Shares regions with | Ground | Features |
|---|---|---|---|
| Crystal Shelf (5) | Basalt Spires | bare hollowstone in level shelves 3 blocks apart (`shapeTop`) | leaning spires of glowing voidglass (state 37) on a 6 x 6 grid, loose crystals |
| Ashen Hush (6) | Bone Barrens | ash | bleached, capless stems (state 39), fallen lengths, bones and ash drifts; falling ash motes; the crackle is rare and faint |
| Rootwood Hang (7) | Sporewood | mould | strands of hanging roots (state 36) up to ~25 blocks under the isle, tall giant mushrooms on top |
| Glowmire (8) | Mouldfen | glowmire moss (state 38, glows), low and flat | still pools walled in on all four sides (`pool` checks every neighbour so none spills into the void), dense small growth and gloomcaps |

Surface kind 4 (`KIND_GLOWMOSS`) is new in `column()`. Voidglass lights like a hush vein (block 236), glowmire moss
like glow lichen (95). Haze and mote colours per biome are in `HAZE` and `SPORE`; motes fall (`moteRise`) in the
Ashen Hush.

## Cave biomes (v0.1.30, generation 121)
`MarshintineCaveBiomes.apply` runs after the carvers and `decorateCaves`, below the chunk's roof (its lowest ground
minus 4). `regionBiome` reads two value noises at about 180 blocks; each character is limited to a depth band:

| Biome | Depth | Dressing |
|---|---|---|
| Flooded Caverns | Y -80 .. 10 | enclosed air at or below `waterTable` (one level per 180-block region, -40 .. -4) becomes water over clay or gravel; lichen above |
| Glimmer Halls | below 0 | `skin` turns about 70 % of the stone round each air cell into calcite (stone host state 5); rose crystal and corundum on floors and roofs |
| Rootdeep | -10 and up | strands of hanging roots (state 36) from the roof, dirt in the roof, lush moss and toadstools on the floor |
| Magma Tubes | below -40 | about 83 % of the surrounding stone becomes basalt (state 3); magma and obsidian on the floor |
| Echoing Chasms | -96 .. at most 6 below the roof | one chasm in three 160-block cells: a straight slot 40..90 long, half-width 1.6..3.8 tapering to a crack, with rock ledges every 13 blocks along the walls, a pool at the bottom and a gravel bed |

Only cells with rock within 16 blocks overhead are touched (`enclosed`), so nothing open to the sky changes.
Realms made before generation 121 never call it. The player-side hooks are the area title
(`MarshintineBaa.placeTitle` via `MarshintineCaveBiomes.title`) and the cave ambience in the game loop (drips,
chimes, magma bubbles, falling stones).


## The Hollow Cathedral (v0.1.36, generation 122)
`MarshintineHollowCathedral`. One per realm: `site(seed)` hashes an angle, a distance of 480..580 blocks, a floor
height of 70..81 and a facing (0..3). The Hollow's isles reach ~700 blocks (about 6,000 chunks), so this is roughly
one per 5,000 chunks. `near(seed, x, z, margin)` keeps isles (`islesOf`) and derelict airships off its grounds
(`REACH` 112). It is written by `apply(chunk, seed)` at the end of `MarshintineHollowBiomes.generate`.

**Coordinates.** u runs along the nave from the west door (u 0 is the threshold) to the apse; v runs across;
y is relative to the nave floor. `u()/v()` and `wx()/wz()` convert.

**Generation.** `blockAt(seed, u, v, y)` is a pure function returning a packed block (`id << 8 | meta`), AIR, or
KEEP (leave the chunk alone), so a chunk evaluates only its own columns (~45k calls, ~20 ms) and neighbours always
agree. Parts, in priority: the rock (`rockBottom`: an ellipse 82 x 54, up to 64 deep, hollowstone with basalt), the
crypt (u 19..49, |v| <= 10, y -12..0, groin vaults, sarcophagi, ossuary walls, treasury chest) and its two stairs
(|v| 11..12, u 21..33), the floor (`surface`), then `building`: the west front (`westFront`, `tower`), the nave and
choir (`vessel`, bays of 7 with piers at phase 0: arcade, triforium, clerestory, ribbed vault `vaultY`, roof
`roofY`, aisles with lean-to roofs, buttresses and `flyer`s), the transept and crossing (`transept`, `gable` with a
`rose`, `crossingTower` with its snapped spire), the apse with ambulatory and five radiating chapels (`apse`), and
the grounds (`graveyard`). Ruin is applied on top: `ruined` (a crater over the nave from y 33, the north aisle
collapse, and 3D value noise `noise3` weathering 3..18% rising with height), `rubble` heaps, cracked stone, moss and
hanging roots.

**Blocks.** States 40..47 on the stone host (items 440..447, tiles 96..103): cathedral stone, carved tracery,
slate tiles, crimson/violet/amber windows (glow via `lightAs`: ember, voidglass and gloamite light), cathedral floor,
cracked cathedral stone.

**Loot.** `CHESTS`: the high altar (55, 0, 3), the axial chapel (71, 0, 1), the south tower's first floor
(-44, 15, 25) use `marshintine:hollow_cathedral_chest`; the crypt treasury (46, 0, -10) uses
`marshintine:hollow_cathedral_treasury`.

**Finding it (v0.1.37).** `distance(seed, x, z)` measures to the crossing (infinite when the realm has none);
`onGrounds` is within 75 blocks. The Hollow tick (`MarshintineVeilGlue.hollowTick`) rings
`SoundEngine.playCathedralBell(bellVolume(d), d < 120)` every 40..75 s (`bellVolume` = (1 - d/420)^1.6), fires
`hollow_cathedral_found` once per visit, and the Wayfinder shows `wayfinderText`. The music director's Hollow tag is
`cathedral` on the grounds, where only "Vespers in the Void" plays.

**The Vesper Wraith (v0.1.38).** Mob kind 28 (`MarshintineHollowCathedral.WRAITH`). `MarshintineVeilGlue.hollowTick`
spawns it at `wraithSpawn` (crypt, u 35 v 2) when `nearTreasury` (within 14 blocks of the treasury chest, under
the floor) and bit `WRAITH_BIT` (8) of `defeated` is clear. While it lives and you are `inCrypt`, every 14..20 s it
raises up to two skeleton swordsmen (at most `MAX_RISEN` 4 in the crypt). Its death sets the bit (saved with the
realm's boss mask) and drops `marshintine:mobs/vesper_wraith`.

## The Sky (v0.1.94, dimension 3)
`MarshintineSky` generates floating isles in 16 layers on a 112-block grid, from Y 900 down to about Y -100. About
half of the grid cells hold an isle in each layer, and there is always a home isle over 0, 0 in layer 7.
`MarshintineSkyBiomes` assigns one of 24 biomes per 420-block Voronoi cell, and grass and leaves blend between them.
Mountain biomes raise cone peaks up to 230 blocks. Waterfalls spill from a spring cut to the edge into a cloud pool
below. `MarshintineSkyGate` places ruined sky-brick gates in the Highlands (generation 152). A Sky Key wakes one.
Falling below Y -170 drops you into the Highlands.

## Starfall (v0.1.96, generation 153)
`MarshintineStarfall` strikes every isle of radius 12 or more in the Starfall Barrens, and about 14% elsewhere (never
the home isle). `strike(isle)` picks the impact point, the crater radius (up to 16), the floor depth and the
direction the wreckage falls. `apply(chunk)` runs after the isles, trees and clouds are placed:
- `crater`: a bowl floored with Scorched Rock (state 101), a heaped rim and fading scorch marks;
- `core`: a lumpy sphere of Meteorite (100) with Astral Metal (102), Astral Gold (103) and, deep inside, glowing
  Quantum ore (104);
- `crack`: 3 to 5 wobbling radial cracks cut right through the isle;
- `trail`: lumps along `trailPoint(k)`, falling 4.5 blocks a step for 60 to 150 blocks and drifting out 0.55 blocks
  a step, with up to three smaller lumps around each. 40% are broken pieces of isle with turf on top. The trail
  never overwrites blocks that are already there.

Strikes are cached per grid cell (`cellStrikes`), and a Sky chunk generates in about 0.6 ms.

## Chunk Loader Stones (v0.1.97)
`MarshintineAstral` keeps a set of loaders (dimension, x, y, z). `InfiniteChunkWorld.setMeta` registers one when state
105 appears on the stone host, and `setBlock` drops any loader at a replaced position. `heldChunks(dim)` is the 3x3
square around each loader. `keepLoaded` (every 1.5 s from the game loop) loads at most one missing held chunk per call.
`MarshintineFarm.tick` also runs farms that `covers(dim, x, z)`, however far away the player is. Loaders are saved in
world.dat under the CLDR tag.

## Temples of Eon (v0.1.98, generation 154)
`MarshintineEonTemples.temple(isle)` puts a temple on 11% of isles with radius 22 or more that are not mountains, not
struck (`MarshintineStarfall.strike` is null) and not the home isle. The base is one above the highest ground under
the 21 x 15 footprint. `blocks(t)` lists every block in temple-local coordinates (u along, v across, dy up), air
included. Footing blocks (id -1) fill only air. `apply` places the blocks that fall in the chunk and registers the
two chests with `marshintine:temple_of_eon`. `dressLoot` enchants gear and books when a chest is first opened.

## The Sky's creatures (v0.1.99)
`MarshintineSkyCreatures` adds mob kinds 36 (Cloud Ram), 37 (Zephyr Ray) and 38 (Shardling), which run in the
creature machinery (`MarshintineHostiles.isGuardian`; rams and rays are `isHarmless`). Every 3 s `tick` tries one
spawn: a ram on isle grass (`ramSpot`), a ray in open air (`raySpot`) or, off peaceful, a Shardling over the nearest
crater floor (`shardSpot`). Limits are 6, 3 and 4. Each moves itself from `MarshintineHostiles.steer`. Their tiles
are 128..136 on the mob sheet, which now has 32 rows. The Highland herds no longer spawn in the Sky.

## Biosphere rings and Sky Outposts (v0.1.100, generation 155)
`MarshintineSkyDomes.ring(seed, cx, cz)` gives 40% of 560-block cells a ring: 3 to 5 `MarshintineHollowSpheres`
domes (kinds 0..6) round a hub at Y 260..600. `apply` writes the domes, joins them round the ring and to the hub with
`MarshintineBiosphereWorld.bridge`, then places `outpost(ring)`: a 9 x 9 Sky Brick and glass lab with a doorway cut
toward each dome, and its chest registered as `marshintine:sky_outpost`.

## Battle Towers (v0.1.101, generation 156)
`MarshintineBattleTowers.tower(isle)` puts a tower on 7% of isles with radius 16 or more (no peak, no star strike,
no temple, not the home isle). `column(tower, x, z)` gives each column of the round tower (radius 7, 57 high): eight
floors 7 apart, a spiral stair of 30-degree steps at radius 3.6..6.5 with the floor above cut over steps 4 to 6,
arrow slits, Sunshard lamps, Zephyrite chevron bands, a doorway, a parapet and battlements. Each floor's chest rolls
`marshintine:battle_tower`; the top floor's rolls `marshintine:battle_tower_top` (dressed with enchantments like the
temple treasure).

At run time `tick` checks the player's tower and floor twice a second. The first visit to a floor spawns its guards
(`guards(f)`: 2 + f/3 of Skeleton Swordsmen, Crag Spiders from floor 4, Shardlings from floor 7). The top floor raises
the **Tower Golem** (kind 39, 400 HP, hits for 9, stamps for 6 within 5 blocks every 7 s; mob tiles 137..139) until it
has fallen. Floor bits and the Golem's fall are saved in world.dat under the `TOWR` tag as {x, z, mask} triples.

## Aerclouds (v0.1.102, generation 157)
`MarshintineAerclouds.bankKind(h)` turns about one cloud bank in eight into Springcloud (state 110) and one in twelve
into Driftcloud (state 111). In the player physics, landing on Springcloud sets the upward speed to
`bounceVy(vy)` (0.85 of the landing speed, between 17 and 30 blocks a second, so at least about five blocks; nothing
when sneaking). Falling with a Driftcloud within eight blocks below (`driftBelow`, the first solid block below decides)
caps the fall at 3 blocks a second and resets the fall height. Both are soft. Items 554 and 555; recipes: four
Cloudbank with a Zephyrite or a Sunshard.

## Crokelins (v0.1.103, generation 158)
`MarshintineCrokelins` splits the Sky into 640-block regions; 30% hold a field whose `strength` falls smoothly from 1
at its heart to 0 at 300 blocks (never within 260 blocks of the origin). Where a cell's strength is 0.25 or more,
`MarshintineSky.isle` grows isles only on every third layer, but with up to 90% density, and makes each a Crokelin:
radius 14..27, depth 55..115, no peak, and a `rise` of up to 25 blocks. `Crokelins.column` gives sheer walls (at least
58% of the depth even at the rim), a deeper central root, and a top stepped into 4-block ledges. The layer spacing
(3 x 62 blocks) keeps one Crokelin from growing into the next one down.

Also from v0.1.103 the Sky is always day: `MarshintineSky.sunPhase(dimension, phase)` holds the sun at phase 0.06
there, while the realm's clock keeps running.

## FluxPlains (v0.1.104, generation 159)
`MarshintineFluxPlains` uses 1500-block cells; 40% hold a FluxPlain (none within 700 blocks of the origin or in a
Crokelin field). Each is a quadratic curve 380..720 blocks long (sampled in 24 segments), half-width 24..40 tapered
to rounded ends, at Y 260..640. `column` keeps the top within about two blocks of its level (two slow noises), rolls
the lip down past 86% of the width, and hangs 5..30 blocks below. The top is grass with flowers and ferns, with groves
of oak and Skyroot where a slow noise runs high. `tint` turns the mesher's grass and leaf colour to the FluxPlains'
own meadow green (fading out over 12 blocks past the edge). From v0.1.104 the wayfarer titles in the Sky name the Sky's
own places (`MarshintineFluxPlains.title`) instead of the Highland biome under the same coordinates.

## Sky Crypts (v0.1.105, generation 160)
`MarshintineSkyCrypts.crypt(isle)`: 45% of isles with radius 14 or more (40% of Crokelins) try for a crypt; it is
built only where every column of the footprint has the rock for it (6..12 blocks overhead, 2 below), which leaves
about 6% of large isles with one. Never on the home isle or a struck isle. The room is 9 x 7 (13 x 9 in a Crokelin)
and 5 high: chequered chevron floor, chevron corner pillars, Sunshard wall lamps, vault ribs, lidded sarcophagi, and
2 (or 3) chests rolling `marshintine:sky_crypt`. It is applied last in the Sky's generation, so the grave-light (a
lit chevron) is set on whatever lies on top. Crypt chests carry the new `crypt` lore family (FAMILIES2 index 3).

## The Shattered Tower of Marshintine (v0.1.106, generation 161)
One per realm (`MarshintineShatteredTower.tower(seed)`), 1500..2100 blocks from the origin. `radius(y)`: the root
flares from 34 to ~61 below Y -40, the trunk narrows from 34 to 26 up to the break, the spire from 24 to 10 by Y 860,
then a solid needle to Y 896. The break runs from about Y 400 (`breakLow`, jagged by angle) to 585 (`breakHigh`), with
holes in the walls within 30 blocks of each edge and 40 tilted ellipsoid shards hanging in the gap. The wall is 3 thick:
eon marble outside with a glowing chevron ring every 40 blocks between gold courses, Sky Brick inside, glass slits
every 30 degrees and Sunshard lamps on the inner face. Eight gold ribs buttress it (flaring at the root), and eight
gold spikes crown it at Y 840. The Quantum Heart: a 3-wide core of crystal lamps the whole height, sheathed in quantum
ore except across the break. Inside: a 4-wide stair (step k at angle k/40 of a turn stands where
floorMod(y - BASE, 40) == k), a mosaic gallery ring at every multiple of 40 (opened where the stair comes up), a
reliquary chest (`marshintine:shattered_tower`) on every other gallery, the Crown Treasury (`marshintine:tower_crown`,
dressed with enchantments) at Y 841. Round it at Y 300 lies the Concourse (radius 96, green whatever the biome), with
four paved avenues, lamp pillars and four pointed arches into the Hall of Arrival. Isles keep 200 blocks from its axis,
biosphere rings 260, Crokelin fields 550 and FluxPlains 900. It is applied after the clouds, so its halls stay clear.
The Highland infernal champions no longer spawn in the Sky.

## The Sky Gardens (v0.1.109, generation 162)

`MarshintineSkyFarm.apply` runs after each Sky chunk's isles are built, before the FluxPlains.

**Glowvines.** Under every isle, about 3.5% of columns trail two to six blocks of glowvine (flower host 120, or 121
when ripe), roughly a third of them ripe. Ripe vines light like a torch. Picking a ripe vine gives one or two glow
berries and starts it again. A tracked vine ripens in about four minutes on average and falls if nothing holds it
from above. Glow berries held up to the underside of a block hang a new vine.

**Farmsteads.** An isle gets one only if it is large (radius 13 or more), not the home isle, not a Crokelin or a
mountain, not struck by a star, without a crypt, at a hash below 0.08, and level enough over an 18 by 14 footprint
(every sampled top within 4 of the average, and at least 6 blocks of rock below). That works out to about one large
isle in fifty. The plan:

- **The cottage**: 7 by 7 of skyroot planks with log corners, windows and a door, under a stepped roof with a
  Sunshard lamp and a brick chimney. Inside are the farmer's chest (`marshintine:sky_farm`), a workbench, a kiln, a
  pumpkin and two melons.
- **The field**: 9 by 9 inside a log curb, watered by a channel down its middle. Rows of bloomgrain, sky carrots
  and melon stems, all ripe, with melons set on the soil beside the stems. A scarecrow with a jack o' lantern head
  stands in one corner.
- **The pond**: two deep over sand, with a plank jetty, for fishing.

Every book in a farmstead chest is a Farmer's Log (family `farm`, 29 logs; the six in `MarshintineBooks.RARE` are
picked one time in eight).

## The Eloyion (v0.1.110, generation 163)

`MarshintineEloyion.apply` runs after the Shattered Tower is built in a chunk.

- **The statues**: four on every gallery that has a floor, away from the break, the Concourse and the crown. They stand
  at radius R - 10, at 45 and 135 degrees either side of the reliquary. Each is a lit chevron plinth, a three-block
  marble body, and stone wings half-spread along the wall with gilded tips.
- **At the crown**: two more statues, north and south, and the Crown's Sky Forge three blocks south of the Quantum
  Heart, between the treasury chests.
- Realms made before version 163 keep their towers as they were.

**Lore.** In the War of Realms, Lord Vesprinc of the Garden of Hollow shattered the tower and loosed the Deronxin,
which turned the anruni Eloyion (the guardians of Eon) to stone. Five knights of Yemora bound Vesprinc in Escoterra,
between the void and light, at the cost of their lives and souls. The ten Eloyion parchments (family `crypt`, three
of them rare) tell the story in the tower's and the crypts' chests.

## The Fortress of Yemora (v0.1.111, generation 164)

`MarshintineYemoraFortress` places one abandoned citadel per Sky realm, opposite the Shattered Tower (the tower's
angle plus 180 degrees, give or take 23), 800 to 1100 blocks from spawn. Other islands, domes, Crokelins and the
FluxPlains keep clear of it.

- **The rock**: a floating island 76 blocks across with its grass at y 150, tinted a plain green.
- **The curtain wall**: 92 blocks square and 18 high, with crenellations, four round corner towers and a south gate.
- **The Sky Gate**: a lit gate in the east courtyard that leads back to the Highlands.
- **The keep**: four storeys of nine blocks joined by an open stair. They are the Great Hall (table, benches and
  lanterns), the **Archive of Yemora** (1368 bookshelves in aisles, with an enchanting table at the centre), the
  Knights' Hall (five effigies) and the Chapel (gold altar, pews and lamps).
- **The Crypt of Eons**: a spiral shaft from the keep falls to y 100 and opens into a 15 by 15 labyrinth of 4-block
  cells, carved by a depth-first maze from the stair foot. Grave cells hold sarcophagi, about three dead ends in ten
  hold a chest, and the deepest cell is the Heart, where a statue of an Eloyion keeps the richest chest of all.
- **Loot**: six tables, `yemora_hall`, `yemora_archive`, `yemora_armoury`, `yemora_altar`, `crypt_of_eons` and
  `crypt_of_eons_heart`. The Heart's chest holds the Eloyion Wings one time in twenty, and Archive chests always hold
  books from the 16 *Archive of Yemora* volumes (four of them rare).
- Realms made before version 164 have no fortress.

### The Grand Gateway and the ruin (v0.1.113, generation 165)

- **The Grand Gateway** replaces the small courtyard gate. It is a marble arch 22 wide and 42 high in the east
  courtyard, taller than the keep, and you can see it over the walls from far off. Its opening is 14 by 24, ringed with
  lit chevrons. The piers carry gold bands and lamps, the keystone is a Sunshard and a gold finial crowns it. It stands
  on a mosaic dais between two braziers. Fifty-six Sky Gate openings tile the archway, so walking through anywhere
  takes you down to the Highlands.
- **The war's damage**: three breaches torn in the north, east and west walls (the gatehouse's south wall stands),
  about three merlons in ten knocked off, one corner tower thrown down to a jagged stump, two holes where the keep's
  roof fell in, and rubble in the courtyard below the breaches. Chests, paths, the stair and the crypt are untouched.
- Realms made at 164 keep the whole fortress and its small gate.

## Scribe's cists on the Misty Veil (v0.1.144, generation 168)

The Veil is divided into cells 112 blocks across, and two cells in three hold a scribe's cist. A cist is never placed
in a loch or within twenty blocks of the Great Cairn. It is a little cairn of mossy and plain cobble over a chest,
with a capstone and a lichen-lit marker stone three blocks to the east. The chest uses the loot table
`marshintine:veil_cist` and always holds a sealed scroll. Veils made before generation 168 have no cists.

## Waystation towers (v0.1.146, generation 169)

In Highland worlds (the default world type), the land is divided into cells 448 blocks across, and one cell in two
holds a waystation tower on dry, fairly level ground. A tower is a 5 by 5 shaft of mossy cobble, nine blocks tall:

- a door on the south side and windows halfway up;
- a ladder up the north wall through a hatch in the plank roof;
- a chest with the loot table `marshintine:waystation_tower`;
- battlements with a crystal lamp on each corner;
- a sleeping waystation in the middle of the roof.

The tower's name comes from the same name generator as the waystation, so the stone takes the tower's name when it
is woken.
