# Development status (newest first)

## 2026-12-22 (daily maintenance run)
- Start: all 78 suites passed, RbisValidator 0 errors, CI and Build-and-release for 23aab79 (v0.1.64) green. Roadmap (v0.1.19, v0.1.20 and on to v0.1.64) is done, so today was an audit.
- Audited: MarshintineVoidNet (the Void Storage Network) and the game's break paths into it. Fixed: (1) Creative instant breaking ran after the protectedDrive guard, so a full drive broke and blockEvent dropped its Drive and all its items; now `guardedDrive` blocks it. (2) The Pickarang broke full drives (and hardness -1 blocks other than bedrock); now it checks hardness and protectedDrive. (3) `load` dropped item ids the registry doesn't know (mod switched off), so the next save deleted them; now kept (the terminal's `shown()` still hides them). (4) `blockEvent(..., id, ...)` now takes the broken block id: only a broken stone-host part clears a drive/bus key, and never a drive with items. Positions are keyed x,y,z without a dimension, so breaking anything at the same coordinates in another dimension used to delete an overworld drive. (5) `load` reads every cell byte (keeps 4), so a long cell list no longer desyncs the stream. Checks: MaintenanceTest.voidNetAudit (10). No version bump: fixes join v0.1.64 (the release workflow refreshes its files).
- Known, not fixed: Void network keys carry no dimension, so drives at the same x,y,z in two dimensions share one Drive. Fixing it needs a key migration that can't tell which dimension an old key belongs to. Leave it unless players report it.
- Nightly: no `nightly` release exists right now (the 2026-12-21 scheduled run created it, but it is gone). The next scheduled run (03:17 UTC) recreates it.
- Next: the roadmap's v0.1.65 (the Keepers' lab with a Void Storage Network installation), or another audit. Not audited yet: MarshintineAirships flight/save, MarshintineMechanisms, MarshintineFarmingEngine, MarshintineMarshdust.

## 2026-12-21 (morning, 11)
- v0.1.74 DONE: MarshintineBiomes174 (GEN 145): BADLANDS and STONE_SPIRES appended after LOPAN_ISLES; checked first in landBiome. Badlands: field /1400 > 0.18 with temp > 0.4, humid < -0.1 (about 4% of land); ash flats SEA+12, mesas (noise /95 > 0.22, sheer 0.035 band) 26..40 higher with talus, hoodoos (1 in 3 of 30-block cells, r 1.6..2.8, 14..27 high); every stone/dirt below the surface re-laid in bands of rust/ochre/umber/bleached (stone-host 65..68, tiles 135..138) with sandstone and clay layers that ripple across the land; flats ash (state 10) or gravel, cliff tops banded; wild-magic scars where |noise/70| < 0.018: obsidian seams with rose/corundum crystal clusters; dead trees, bones, scrub. Monsters may spawn on Badlands surface at any light (spawnLight 15). Stone Spires: field /1500 > 0.3 with -0.3 < temp < 0.55, humid > 0.05 (about 2%); valley SEA+8, pillars in 22-block cells (4 in 5), r 3..6, 40..89 high, sheer; pale bleached stone with calcite streaks, grass caps with pines and ferns; valley pines, ferns, bluebells. Items 467..470.
- v0.1.73 DONE: MarshintineLopan (GEN 144): biome LOPAN_ISLES appended after the Delta. Archipelagos per 640-block cell (2 in 5), only in open sea (continentalness < coast - 0.12) with ocean temperature >= 0.15; 3..5 isles (main r 42..57, hmax 14..19; others r 20..37, hmax 6..13) within 140 of the centre; height SEA+1 + hmax*(1-t^2)^1.4 + hills, shallows falling 0.45/block for 40 blocks; ColumnInfo.lopan, land columns get the biome, beaches as usual. Springs: 1..2 per isle with hmax >= 8 at 35..55% of its radius, r 2..3, two deep over a vent (stone-host 64, top tile 134, drops calcite), calcite rim at the pool's level. Fountain of Elders on the main isle near its centre: 9x9 elder stone (state 63, tile 133) platform, ring-3 basin wall, 5x5 pool on elder stone, 3-high pillar with a crystal lamp, corner lanterns, an 11x11 level grass terrace with a chequered elder path. In play: vents are particle source kind 5 (steam + bubbles); within 3.5 across of one and wet -> +1 health every 2 s and poison eased; a Glass Vial (300) right-clicked at water with elder stone beneath -> Purified Water (465), drinking it heals fully, clears poison, returns the vial. Items 465 Purified Water, 466 Elder Stone. Isle trees, wild roses, bluebells, gorse, heather in the grass.
- v0.1.72 DONE: MarshintineDelta (GEN 143): biome BURTINAIN_DELTA appended after LOWLANDS; own field noise /1300 > 0.24 with humid > 0.15 and -0.45 < temp < 0.8, checked before the Lowlands; weight bands wide (0.16 / 0.3 / 0.25) so the land eases down. Ground SEA+1.9 +-0.8 with a braid of channels (min of two ridged noises < 0.11 -> SEA-2.2) and pools (SEA-1.2); Delta columns below the sea are kept as the Delta (not ocean/beach), like the Peat Bog. Surface: clay/peat under water and at the edge (SEA), grass or lush moss banks. Decor: lily pads (1 in 5 on open water), reed beds 2..3 tall on 60% of bank columns, willows (leaning trunk 4..6, low dome R3, vine curtains round the rim) 1 in 60..70, a little heather, bog myrtle, bluebells, toadstools. Fog: MarshintineAtmosphere.biomeHaar = 0.8 (thinning from SEA+20 to SEA+40), haar never below it (even with sea haar off). Fog Wraith kind 30 (hp 12, dmg 3, guardian-type hostile): spawns on the Delta's surface whenever haar > 0.3, day or night, up to 5; drifts low (groundY + 1.2, never more than ~3.5 up), hunts within 20 when the player carries no living plant in the hotbar (saplings, leaves, ferns, flowers, moss, reeds, bushes), keeps ~9 blocks off and circles when they do; fades in daylight once haar < 0.15. Model: translucent hood with lantern eyes, four-tier shroud, streamers, long thin arms (mob sheet tiles 114..117).
- v0.1.71 DONE: MarshintineFarm: farmland = Dirt states 40..43 (bit0 wet, bit1 rich), crops = flower host 9 states 64+kind*8+age (0 barley, 1 neeps, 2 tatties, 3 pumpkin stem). INDEX of positions (pack x25/z25/y14) saved in world.dat FARM tag with the old engine's crops and tilled soil (which were never saved before; reset per realm now too). tick every 0.5 s within 160 blocks: hydration (water 4 across, level or +1; rain on open sky), bare dry farmland back to dirt (~2 min), solid block on top back to dirt, crops pop as seeds without farmland, growth 1 age per ~110 s x wet/dry 0.45 x rich 1.5 x rain 1.25 x season (per kind) when lit (sky open through leaves/glass, NeroStone counts as sky, or light>=10/jack within 4). Stem at age 7 fruits a pumpkin beside it (one at a time). farmRightClick (before eating): shears carve, bone meal 2..5 ages / flowers on grass, compost -> rich, hand-pick ripe (replants, one seed fewer), plant, till (hoe/shovel/excavator/hammer). Trample on landing from 1.25+ unless sneaking. Drops: ripe barley wheat(+rich)+1..3 seeds; neeps 2..4 (+rich, +1 winter); tatties 2..4 (+rich); unripe = seed; heather fern 1/6 barley seeds. MarshintinePumpkins: stone-host 54 pumpkin, 55..58 carved, 59..62 jack (facing = facingFromYaw, face dir 2/5/3/4), tiles 109..112, jack light as TORCH, mined as planks, tier 0. Items 453..464. GEN 142: wild patches (1 in 6 48-block cells) of pumpkins, ripe neeps or tatties. Tiles 113..132.
- v0.1.70 DONE: MarshintineSpectator: game mode 3 (0 Survival, 1 Creative, 2 reads as Survival). GameApp.setGameMode(int)/gameMode(); spectator implies creative (no harm, hostiles ignore) + always flying + no collision (velocity/move applied after the normal collision pass, clamped to MIN_Y+1..MAX_Y-2). Closed while spectating: targetBlock (no break/outline/pick), clicks, E inventory/catalog, Q drop, held use (combatRightClick), pickups, pressure plates, animals following held food, hand, hotbar/hearts (drawSpectatorHud tag + speed toast). Wheel steps SPEEDS {0.1..6}x of 10.9 b/s, Sprint x2. buriedBlock off (camera in rock sees caves). Leaving Spectator inside blocks lifts you to open air (freeFromBlocks, 96 up). Saved: player and world gameMode via clampMode. Showcase: shot names with _spec.
- v0.1.69 DONE: MarshintineMining: progress/s = 20 * speed / hardness / (canHarvest ? 30 : 100), speed = the tool's own when its class fits (Efficiency + lvl^2+1), else 1; replaces breakRate*toolMultiplier*2.2. MarshintineWorldStart: kit (wooden pickaxe + wooden axe), Bonus Chest (CREATE NEW REALM, --bonus-chest), STRUCTURES on/off (--no-structures; WorldgenSettings.structures, world.dat WFLG tag bit 0; gates villages, landmarks, RBINBT structures, citadels, boss arenas, the spawn cottage, the Shattered Echo and Kept Gardens, and dungeons/mineshafts/temples/dwarven cities via the use* switches; Old Keeps stay for the Hollow), Skyblock chest at (6,63,3), Lava Bucket 452 (scoop sources, pour). Lowlands RUGGED_VERSION 141: rolls x1.75, knolls up to ~8, mossy boulders.
- v0.1.68 DONE: MarshintineBiomes168 (GEN 140): LOWLANDS appended to Biome; temperate climate and its own 1100-block field > 0.14; weight() fades over the border; ground() SEA+5.5 with ~2-block rolls and pond bowls (pond noise > 0.47 sinking to SEA-2); trees: oaks, 1 in 5 birch, rarity 340; decor(): drifts of one flower (gorse, bluebells, rose, thistle) where the drift noise > 0.42, a mixed meadow, a little heather. Baa title 'Room to build. Room to breathe'.
- v0.1.67 DONE: MarshintineHostileModels draws kinds 11-20 on a shared rig (thigh/shin with knee bend, upper arm/forearm with elbow, head yaw/pitch tracking, breathing, strike from MobEntity.swingAnim, flinch on hurt) with tiles 64..113 (mob sheet now 8x16 tiles, PassiveMobs.ROWS, boxT per-face tiles). MarshintineMobPath: bounded A* (BUDGET 900, RANGE 24): standable needs floor and room (1-3 high), step up 1, drop 3 (climbers 6 and walls up 6), diagonals round clear corners, water costs 2.5, never lava/magma/quicksand; straightLine skips planning. Hostiles.route: flanking offset, separation, re-plan 0.45-0.75 s, look(), seekShade for sun-burnt kinds. PassiveMobs.tick: waypoint stopAt 0.12, hunters stop at ledges and re-plan instead of spinning, planned drops allowed. Showcase: stage x y z, several _mobN per shot, posed creatures hold still.
- v0.1.66 DONE: InputHandler.placesAsBlock(id): registry block items, Rose Dust 35, Roseberries 102 (ids < 156 without a registry entry still place). MarshintineLeafDecay: blockBroken(log 4/59) marks leaves 5/97 within 6 once each, each falls 0.5-6 s later if no log within 4 (never if the area is not loaded); ticked from GameApp, hooked in fireBlockEvent. Inventory top row on the 40-px columns: INV_TOP_Y 56, ARMOR_X 14, CRAFT_X 214 (Y 36), OUT_X 334, drawArrow, divider at 134; title INVENTORY; recipe guide only when it fits; the item list drawn once. Showcase: a shot name with _inv opens the inventory.
- v0.1.65 DONE: Title panorama: RADIUS_CHUNKS 9 (SPAN 304), pickSite(seed,s,ox,oz,maxR) scores an open view near the realm's spawn (nothing above centre+6 within 48 blocks, hills and some water at 80-120), eye 14 above the ground, PITCH 10, sky horizon band at the pitch's horizon, fog 0.55..1.0 of the half-span in the horizon colour; showcase `title name seed x z`. Menu music: MusicDirector.menus (set by GameApp), MENU_TAGS dawn/water/moor/calm, 2.5-4.5 s pause, 15-30 s between menu pieces, stopAll() on entering or leaving a realm, silent while a realm loads.
- v0.1.64 DONE: HollowSpheres.write (shared by the Hollow's spheres, the Biospheres world type and the Kept Gardens): from LEVEL_WATER_VERSION 139 a sphere's loch or pond lies at one level, waterLevel(s) = s.y - 2 (just below the lowest the grass ever lies, so every bank holds it), air above it to the grass height, a bed shelving up to 3 deeper towards a loch's middle. Before, each wet column filled to its own grass height (surface noise +-1.5), so a loch lay at up to 3 heights in steps. Realms before 139 keep the old water (no seams). Test V0164 (8).
- v0.1.63 DONE: DeepSpheres (GEN 138, preset 0): 1 in 2 cells of 1100, sphere centre y -1090..-911, radius 22..30, kinds meadow/loch/pinewood/moor; built in MarshintineDeepStrata.generate per section. The sphere itself is written by MarshintineHollowSpheres.write into a cached scratch chunk (glass on hollowstone, plants, trees, crystal lamps, lantern posts), then overlaid: a door in the glass on one axis with a brick sill, a NeroStone sun disc (r 3.2) at y + r - 3, a gardener's chest (deep_sphere_chest) just inside. Around it: ellipsoid cavern (r+14 wide, r+12 up/down) with a basalt floor and NeroStone set in its roof every 7 blocks; brick pedestal (r 6.5); brick bridge with parapet across the cavern, then a stair-tunnel climbing 1 in 2 for 60 blocks. Animals spawn as in the Hollow's spheres (GameApp uses DeepSpheres.near); no hostiles spawn within 48 blocks. Lore family 'keepers' (FAMILIES2[2]) tying both sets of spheres together, 3 handwritten books; title 'A Kept Garden'; advancement kept_garden. ~0.3 ms per deep section. Test V0163 (18).
- v0.1.62 DONE: NeroStone (MarshintineNeroStone): item 451 (building materials, icon [10,23]), stone-host state 53, terrain tile 108; glows as a crystal lamp; drops itself. Craft: Crystal Lamp + 4 Rose Gold Ingots (shapeless). Mesher computeNeroLight: scans the snapshot meta for state 53, then shines a 3x3 beam straight down from each NeroStone (skipping the ceiling beside it) up to REACH 160 to the first occluder, flooding sideways at half the daylight falloff (levels kept 0..30, returned as (v+1)/2); skyLevel = max(daylight, NeroStone). Counts as sky light so it follows the day/night cycle. Own band (neroLo..), so deep domes cost nothing above. Showcase 'nerodemo x y z' builds a sealed NeroStone-lit meadow room. Test V0162 (11).
- v0.1.61 DONE: ShatteredEcho (GEN 137, preset 0): 1 in 2 cells of 1400, floor y -440..-260, along x or z. Built inside MarshintineDeepStrata.generate per deep section (pure function of seed and position): domain u -48..60, |v| <= 26 (+ corridor to u -112). Nave |v| <= 10 vault 30 - v^2/16; aisles 13..19 lean-to 15..12; arcade pillars every 8 with arches and clerestory windows (y 18..23) with lava pockets behind; outer-wall lancet windows (bays u%8 3..5, y 3..11) with lava at |v| 22..23; apse radius 11 with three lava-lit windows, lectern (enchanting table) and altar chest; west facade with door and rose window (lava behind); glass-covered lava channel down the nave. Shelf rows at u%8 2 and 7 in the aisles plus shelves under the windows; aisle-bay chests (shattered_echo_shelf), altar chest (shattered_echo_altar). Ruin: fallen roof (noise > 0.69) with a collapse chimney and rubble, holed walls (never near windows or lava), snapped pillars (1 in 4), toppled/gapped shelves, missing pews, moss floors, mossy/cobble walls, hanging roots, lichen. nearLava keeps every collapse 2 blocks from lava: 0 leaks. Lava now lights at full strength (LAVA_LIGHT, radius 8.5, magma colour) and also glows through glass (lavaBehindGlass). Lore family 'echo' (FAMILIES2[1]) + 3 handwritten journals; advancement shattered_echo (event:shattered_echo_found from the area title). Test V0161 (18).
- v0.1.60 DONE: Lava (MarshintineLava): a water cell (id 6) with meta 77. Fluid engine: levelOfKind/put keep lava with lava; lava moves on every 3rd fluid step, runs MAX_FLOW 3, never makes new sources; any lava cell touching water (6 sides) quenches (source -> obsidian state, flowing -> cobblestone 171) with SoundEngine.playFizz. Mesher: lava skipped by the water pass (waterLike/waterFaceOpen), counted in cube layers, drawn by lavaFace (tile 107, unshaded, block light 1.0 in magma colour), emits as magma from the same sparse grid as magma lakes. Player: 2 HP per 0.5 s in lava, smoulders 3 s at 1 HP/s (not in Creative); orange fog with eyes in lava; buckets refuse lava. Great Ravines (MarshintineRavines160, GEN 136, use_ravines, preset 0): 1 in 2 cells of 640; 5-8 segment meander, 200-420 long, half-width 6-11 at the lip (0.42 at the floor, taper at the ends, ledge noise 3.2); lava floors y -70..-30, water -10..30; 36% open to the sky, others sealed 55-85 above the floor; fluid 2-4 deep with a rounded bed (magma/basalt or moss/gravel); basalt or moss on the walls near it; 4-8 falls from wall notches. Own carving rule mayOpen (any rock incl. cave-biome skins, underground still cave water; sea/rivers/surface protected). ~16 ms per ravine chunk; <= ~16 lava lights per chunk. Test V0160 (lava rules, burning, tile, ravines, gating).
- v0.1.59 DONE: CaveBiomes159 (GEN 135): only where the v0.1.30 region is ORDINARY. FROSTVAULT under cold surface biomes (y >= -60): packed ice skin 380/1024, icicles (ice, 1-3) r<70 on roofs, snow r<760 on floors. GROTTO region noise(200) < 0.30, y -80..-5: mycelium floors, toadstools r<34, giant mushrooms r<12 with >= 9 headroom (red dome or flat brown 7x7), glowmoss r<22 on roofs (<= ~20 lights/chunk). BONES noise > 0.72, y -90..-20: granite skin 520, gravel r<520, bleached ribs r<4 (rise 5-7, curl 3 over), loose/roof bones. The plain caves' moss and lichen are cleared in these regions first. Coverage 8.9/6.0/4.5% of regions; ~14 ms per chunk. Area titles via MarshintineCaveBiomes.title fallback. Showcase gained a 'brightness' line. Test V0159 (12).
- v0.1.58 DONE: Caves158 (GEN 134, when use_caves): after the noise caves, a classic carver. Each source chunk within RANGE 8 has a 1-in-6 chance of 1-3 systems (start y biased low, -80..~118); 1 in 4 starts in a flat-floored room (r 4-9, h 2.6-4.6) with 2-4 tunnels; tunnels are random walks of 70-130 steps, radius 1.4 + sin taper * width (1-3.2, sometimes +2.5), 1 in 6 steep, forking once into two side tunnels, stopping 116 blocks from their source. Carving uses the old mayCarve rules (no water breaches; water above y 10 within 0.1%). Pillar Halls: 1 in 3 cells of 288, y -78..-38, radius 26-52, roof 16-24 domed, pillars on a jittered 13-grid (2 in 3, r 1.4-3), magma pools. +1.9% underground air; ~2-3 ms more per chunk; border continuity 99%. Test V0158 (11).
- v0.1.57 DONE: Biomes157 (GEN 133, preset 0): three biomes appended to BiomeProvider.Biome after SKYWARD_ARCHIPELAGO (ordinals kept). landBiome checked first: EXTREME_HILLS temp -0.55..0.35, humid < 0.25, region noise /850 > 0.30; SNOWY_SPRUCE_FOREST temp < -0.45, humid > 0.05, /700 > 0.15 (cold()); MOUNTAIN_FOREST_EDGE temp -0.5..0.2, humid > 0.15, /750 > 0.24. Heights: Extreme Hills lift = ridged noise(110)^1.5*68 + knolls(34)*16 + 14, blended by the hills' share over a 48-block footprint and by inland. Trees via TreeKit (snowy pines 7-11 + 1/7 big conifer with snow cap; mountain forest big conifer 1/3 below y120, shorter pines higher and snowy above 150, rarity grows above y96; hills: oak 1/3 or small pines). Overhangs: Extreme Hills always wild at 1.3x MAX_A from sea+8. Coverage 5.8% / 2.3% / 2.9% of land; ~9-24 ms per chunk; v132 realms byte-identical. Test V0157 (16).
- v0.1.56 DONE: Overhangs (MarshintineOverhangs, GEN 132, overworld presets 0 only): after the base fill, solid where (surface - y) + A * n3 > 0 in a band of +-A; A = 13 * smooth(sea+14..sea+60 height) * (0.35 + 0.65 * smooth(slope 1..7)) * wild-region mask (noise 420/140, 0.42..0.68); none in valley/bog/dunes/snowy shore, seas, rivers, beaches, isles or below sea+10; exposed tops get the column's top block and 2 of filler, col surface updated for decorators. ~12% of land samples strong; Sleepy Valley chunks byte-identical; water untouched; ~8 ms/chunk in wild crags. Test V0156 (9).
- v0.1.55 DONE: Tall-chunk meshing: MeshBuilder.tallSky (light band > TALL_SKY 600, only Void Strand chunks): sky level = min(15, 4 + distance to the nearest occluder above), no BFS (the strand twisting to 2043 had made its whole footprint a 'roof', so the flood ran through ~2,900 blocks of air per column, and lit it dimly); greedySweep skips cube-less Y planes and side rows (FAST). Ordinary Hollow and Old Valley meshes byte-identical; strand chunks ~2x faster (FAST on vs off). Test V0155 (5).
- v0.1.54 DONE: Thorns (MarshintineHollowThorns, GEN 131): CELL 400, 40%, knot in open void at y 20..150, >=420 from the gate, clear of capital/cathedral/strands/spheres; 6-10 spikes on a jittered golden spiral (len 50..160, root r ~3-8, taper (1-t)^1.35, slight bend); obsidian, skin basalt 18% and gloamite 0.4% (max ~40 lights/chunk); lumpy knot (noise3) with a sealed 5x3x5 chamber, crystal lamp, chest -> hollow_thorn_heart. ~1.4 ms/chunk. Showcase th<n>_. Test V0154 (14).
- v0.1.53 DONE: Void Strands (MarshintineHollowHelix, GEN 130): CELL 288, 45%, clear of home (220), capital, cathedral, isles, spheres; Y0 -900 .. Y1 2043; axis wobble (4.5+2 sin), breathing radius 5.5-10.5, twist ~48/turn with a sin warp; bone strands (r 1.65), strand gaps; rungs every 5 (14% broken) with crystal lamps; strandlight S_STRANDLIGHT=52/T 106 (light as crystal lamp, drops gloamite) in the lit zone -200..400 only (emitter budget: max ~530/chunk of 1024); 3 stacked fonts (r 4, catch r 6), notch + fall written as settled (bottom-up; flow engine verified no change). OldKeeps.HOLLOW_FLOOR -900 (void drag-back, was -16), HOLLOW_CEIL 2043. Showcase hx<n>_. Test V0153 (15). Note: helix chunks mesh in ~33 ms (sky light flood in 2900-tall columns) - optimisation candidate.
- v0.1.52 DONE: Hollow audio: Soundtrack.HOLLOW_DISCS (the_drowned_capital 3/4 Aeolian, glass_gardens Lydian celesta, voidsilver Phrygian pulse) = items 448..450 (LAST_EXTRA 450), Music.hollowDisc/planDisc, jukebox metas 11..13, AtlasExt2 HOLLOW_DISC_LABELS; HOLLOW + ardcraig_without_lamps (tag capital) + the_regents_court (tag regent), exclusive in MusicDirector; hollowMusicTag regent/capital. Loot: capital treasury 0.35, cathedral treasury 0.30, airship 0.12, ruin 0.06. Ambience: SoundEngine chimeFloat/voidCallFloat/cityWindFloat (glass chimes near spheres, wind in Ardcraig, void calls elsewhere; VeilGlue timers). Test V0152 (15).
- v0.1.51 DONE: Drowned Regent (mob kind 29 'drowned_regent', 300 hp, speed 0.8 -> 1.15 below half, damage 8, guardian): rises on the throne seat (Capital.regentSpawn) when the player is in the hall north of v<4 (Capital.nearThrone, inHall; gated by LOOT_VERSION); decrees every 10-13 s (7-10 below half) within 14 blocks = bossEvent slam r6; at half hp once: back to the throne + 'THE LAST DECREE' slam r10. REGENT_BIT 16 in veil.defeated. Model: crowned, robe of state, ermine mantle, sceptre; lit by its crown. Drops mobs/drowned_regent. Compendium: drowned_capital (event), last_decree (kill). Test V0151 (12).
- v0.1.50 DONE: Capital loot (GEN 129 = MarshintineCapital.LOOT_VERSION): chests() list (houses 1 in 5 at u0+1,v0+1; 2 of 4 towers on the first floor; 2 treasury chests behind the throne at (+-2,-12)); throne at (0,-10) with a gloamite-crowned back; loot registered only where the chest stands. Tables hollow_capital_house/_tower/_treasury. LoreGen FAMILIES2 {capital} with EXT bit 29 (old lore numbers unchanged); 3 handwritten capital journals; 4 over-long old titles shortened. 'ARDCRAIG, THE DROWNED CAPITAL' title once a visit (VeilGlue), 'barrens' music inside the walls; no spawns (no isle columns). Test V0150 (24).
- v0.1.49 DONE: Hollow speed: MeshBuilder FAST paths (ownColumnsEmpty early exit keeping deepCut/hasDeep, cube-layer band for greedy sweeps, per-build tile cache); Capital.blockAt column overload (plinth/bottom/hd once per column). Meshes and blocks md5-identical with FAST on/off (Hollow 225 chunks + Old Valley 49). Hollow mesh ~1.3 ms/chunk (was ~2.1), capital gen ~0.5 ms/chunk (was 2.4). Test V0149 (7).
- v0.1.48 DONE: Drowned Capital (MarshintineCapital, GEN 128): site 330..420 out opposite the cathedral, plinth r 150 (inverted cone, ragged), 3 rifts with street bridges, 16-block street grid + avenues, ~170 houses 1..4 storeys (taller to the centre), fountains, wall r 136 with 12 towers and 4 gates, palace (stepped platform, 27x27 keep, 4 round towers with slate cones, spire to 58), weathering by noise3; isles/spheres/orbs/bridges/derelicts kept off (gated). ~4 ms a chunk. Test V0148 (15).
- v0.1.47 DONE: optimisation: veins skip empty sections + hoisted terms, cave lattice x-interpolation once per column (lineX/tri2, bit-identical), chasm squared-distance reject before hypot, mesher GENERIC[256] table (rebuilt each build) + per-thread pooled float buffers; terrain and mesh md5 unchanged. Terrain ~10%, meshing ~6-19% faster on 2 cores. Test V0147 (6).
- v0.1.46 DONE: Great Gate (MarshintineGreatGate, GEN 127): arch 7 x 12 of carved void-stone (states 50/51, tiles 104/105) on obsidian against solid wall; 12 wall sockets (48/49, glow when set); hall 15 high; north corridor moved to x 5..7; Hollow home arch always open; gates {x,y,z,type}, save keeps the type; rings stay in older realms. Test V0146 (22).
- v0.1.45 DONE: BIOSPHERES preset 5 (MarshintineBiosphereWorld: 56-block grid, one dome a square r 10..20, smooth heights, 7 kinds incl. snowcap/autumn/sands, stone bowls, sea 24..48, bridges E/S, corner ore orbs, meadow start with a glade; HollowSpheres.write shared, Hollow output unchanged (md5 checked); animals via the same hook). Test V0145 (12).
- v0.1.44 DONE: biosphere animals (GameApp spawn hook; HollowSpheres.near/spawnPoint/inside/animal, MAX_ANIMALS 5, pairs, flowers ok, own cap not the Hollow's), 5 lantern posts from GEN 126 (LIFE_VERSION), Hollow lore lines. Test V0144 (7).
- v0.1.43 DONE: Ore orbs (MarshintineOreOrbs, GEN 125): r 3..5, cracked glass casing, 62% ore (cobalt 40 / amethyst 30 / rose 20 / voidsilver 10), gloamite heart + 9% seams; up to 3 tries a cell at 30% (floorMod), clear of isles, spheres, bridges, home, cathedral. ~130-140 a realm. Test V0143 (11).
- v0.1.42 DONE: Hollow biospheres (MarshintineHollowSpheres, GEN 124): glass dome r 13..20 over a rock bowl, kinds meadow/loch/pinewood/moor, crystal lamp + ring of 8, lantern posts; only in cells with no big isle (55%); bridges in from neighbour isles (70%, span 80, slope 0.5) via HollowBridges.land(). Test V0142 (13).
- v0.1.41 DONE: Hollow rope bridges (MarshintineHollowBridges, GEN 123): plank deck 3 wide, fence rails, lantern posts, trailing roots; neighbour isles 55% (diagonal 25%, islet 40%), home island up to 3 (islets too, span 96, slope 0.5). Test V0141 (13).
- v0.1.40 DONE: stack audit (BetaMenuSystem.cap(id) = item maxStack on every merge path), drop despawn (DROP_LIFETIME 300 s, tagged items exempt, void removal, MAX_DROPS 2000), lore grammar fixes, showcase sky_/_lore/booktext. Test V0140 (14).
- v0.1.39 DONE: books of lore. MarshintineLoreGen writes a unique book per chest slot (tag -(2^30+lore), lore = 26-bit seed<<3|family); 18 new handwritten books in families (FAMILY, familyOf, pickJournal); {CATHEDRAL} fill-in. Test V0139 (21).
- v0.1.38 DONE: the Vesper Wraith (kind 28) with its skeleton choir, loot, advancement; boss mask bit 8 (PlayerData & 15).
  Found in the render: hostiles in the dark Hollow were lit by the day value; the Wraith now has its own lantern light.

## 2026-12-21 (morning, 10)
- v0.1.37 DONE: cathedral bell, Hollow Wayfinder, Vespers in the Void, discovery event + 2 advancements. Test V0137 (18).
  Bug caught by the test: bellFloat's partials broke out on sample 0 (attack env 0) and were silent.

## 2026-12-21 (morning, 9)
- User asked to work through v0.1.35..45 on the Hollow ("Keep working on the hollow etc"). Reading: v0.1.36 the
  Hollow Cathedral, then cathedral detail, Hollow additions, audits and ideas up to v0.1.45.
- v0.1.36 DONE: MarshintineHollowCathedral (GEN 122, states 40..47, items 440..447, tiles 96..103, loot tables).
  Showcase `cat_` shots (u, v, c=height, yaw 999 look at it, 998/997 along the nave). Test V0136HollowCathedralTest (63).

## 2026-12-21 (early hours, 8)
- v0.1.35 DONE: server audit. MarshintineCoop.clean (chat, whispers, MOTD, realm, console), validName at HELLO, chat
  burst 8/4 s, handshake caps 32 / 4 per IP, time NaN fix, open on|off + persist, docker job multi-arch from the
  server zip. Test V0135ServerAuditTest (36). Headless server arc v0.1.33..35 complete. Next: Hollow Cathedral.

## 2026-12-21 (daily maintenance run, alongside the v0.1.34 work)
- CI failure on 45fb587 (V0133ServerTest, whitelisted player joins) was a real race, not a slow machine: serveGuest put
  the Remote in `players` before WELCOME, so hostTick on the other thread could send first. Now WELCOME goes out while the
  Conn is held; `full(uuid)` lets a rejoin keep its place; `admit` makes the last place atomic; LEAVE only when gone.
- Audit "scrolling lists and window resize" DONE: MarshintineHiDpi.fit (MIN_UI 800x480), MarshintineControls.listSteps,
  JeiItemBrowser.rowShown.
- Items: BetaMenuSystem.addItemLeft / hasRoom / giveOrDrop + `overflow` (GameApp drops at the feet). RULE: hand items over
  with giveOrDrop, never with a bare addItem (MaintenanceTest greps for it). Void Terminal duplication fixed.
- New suite MaintenanceTest (version-free, for daily runs). No version bump: fixes join v0.1.34.
- Next: v0.1.35 server audit (left alone, in progress elsewhere), then the Hollow Cathedral. Ideas for later audits:
  stacks ignore ItemDef.maxStack (tools stack to 64 by scroll and shift-click); item drops never despawn.


## 2026-12-21 (early hours, 7)
- v0.1.34 DONE: server rules. world_type/difficulty/backup_minutes/backups_kept in MarshintineServerProperties
  (worldTypeOf, difficultyOf, --world-type, --difficulty). Bug fixed: the dedicated server never loaded or saved a
  realm's preset. KV rule|difficulty -> GameOptions.serverDifficulty / effectiveDifficulty() (Machines glue, GameApp x2),
  cleared on leave/link end, guest rule KVs dropped, game hosts share theirs, Options shows BY SERVER. backup() zips
  via .part + atomic move, pruneBackups per realm. statusText() + panel fields. Test V0134ServerRulesTest (41).
  Next: v0.1.35 server audit, then the Hollow Cathedral.

## 2026-12-21 (early hours, 6)
- v0.1.33 DONE: headless server. MarshintineServerProperties (game.server_properties RBIScript subset; clamp + warn;
  override(args); location(args, dataRoot) / --config; write via writeAtomic with aligned comments; writeDefault).
  MarshintineDedicatedServer: settings from the data root, props applied to coop (maxGuests, whitelist lower-cased,
  open), MOTD once per player, console whitelist/motd/max-players + persist() write-back (file re-read, one key
  changed). proj/headlessmarshintine/: start-server.sh/.bat/.command, settings template, Dockerfile(+.prebuilt,
  .dockerignore), docker-compose.yml, systemd unit, FreeBSD rc.d, README. gradle stageServer. release.yml jobs server
  (zip + smoke test) and docker (GHCR, continue-on-error). Live run from the script: default file written, commands
  persisted, flags not baked in, SIGTERM saves. Test V0133ServerTest (75). Next: v0.1.34 world type, backups, status.

## 2026-12-21 (early hours, 5)
- v0.1.32 DONE: save audit. writeAtomic + hasModernRegions + level repair in MarshintineRegionStorage; atomic
  MarshintineAirships.save and MarshintineFriends.save (launcher copy updated, V018 identical-code check passes);
  MarshintinePlayerData.sanitize. Test V0132SaveAuditTest. Polish arc v0.1.27..v0.1.32 complete.
  Next: v0.1.33..35 headlessmarshintine.

## 2026-12-21 (early hours, 4)
- v0.1.31 DONE: audit. MarshintineIrcMesh: relayable(), cap(), MAX_PEERS/MAX_ADDRESSES + evictOldestPeer(), STATUS port
  check; BetaMenuSystem.textChar() for realm fields (and the duplicated search clauses removed); SlashCommandSystem
  swallows the opening T or /; render path uses getBlockIfLoaded. Test V0131AuditTest. Next: v0.1.32 save audit.

## 2026-12-21 (early hours, 3)
- v0.1.30 DONE: MarshintineCaveBiomes (GEN_VERSION 121 in MarshintineWorld114; regionBiome over 180-block value noise,
  depth bands, waterTable per region, chasms on a 160 cell grid, apply() after decorateCaves), cave titles in
  MarshintineBaa, SoundEngine playCaveDrip/playMagmaBubble/playChasmFall. Fixes: sampleSkyExposure (far roofs open only
  near the surface), chill needs skyExposure, cave rumble overworld only, toasts hidden with F1.
  Test V0130CaveBiomesTest. Next: v0.1.31..32 audits, then v0.1.33..35 headlessmarshintine.

## 2026-12-21 (early hours, 2)
- v0.1.29 DONE: MarshintineHollowDepths (biomes 5..8 via a third noise in biomeOfCell; shapeTop shelves and flat mire;
  kind 4 glowmoss surface; decorate: hanging roots, voidglass spires, bleached stems; walled pools), items 436..439,
  states 36..39, tiles 90..95, lightAs (voidglass 236, moss 95), motes falling in the Ashen Hush, hushed crackle.
  Fix: chill only in the overworld. Showcase `bloom on|off`. Test V0129HollowDepthsTest. Next: v0.1.30 cave biomes.

## 2026-12-21 (early hours)
- v0.1.28 DONE: audio. MarshintineAudioMixer gains SFX voices (playSfx, MAX_SFX 40), Streams (rain and wind ported
  from their own threads and lines), an Upsampler (Catmull-Rom) to 48/44.1 kHz, dither, reopen + bufferSeconds +
  outputText; SoundEngine generators now float (crackleFloat, droneFloat, waterFloat; byte views kept for old tests),
  playBuffer queues to the mixer with declick(); acoustics tones too. GameOptions.audioBuffer (audio.buffer).
  Test V0128AudioTest (93 dB resampler, quiet tone 16 dB -> 70 dB). Next: v0.1.29 Hollow biomes and cave biomes.

## 2026-12-20 (late night, 5)
- v0.1.27 DONE: MarshintineControls (in-game mouse events become logical attack/use/pick; keys and mouse side buttons
  can carry any action; Ctrl+Click use; toggle break/sneak/sprint; scrollSteps accumulator; raw mouse), 13 new
  GameOptions.Key entries (codes 0..7 are mouse buttons), Key Binds page with BIND_ORDER, Controls page, Accessibility
  damage tilt and show hand, showcase `page=` shots. Fixes: F2 weather, R teleport in survival, F6 weather cheat.
  Test V0127ControlsTest. Next: v0.1.28 macOS audio (shared 16-bit mixer line).

## 2026-12-20 (late night, 4)
- v0.1.26 DONE: Highland airships (MarshintineAirships.Ship, flight physics with block collision, helm, cargo hold as
  chest key airship:<id>, bench building with costs, airships.dat). "The Hollow Awakens" (v0.1.23..v0.1.26) is complete.
  Test V0126AirshipsTest. Next: v0.1.27..v0.1.32 polish, v0.1.33..v0.1.35 headless server, then the Hollow Cathedral.

## 2026-12-20 (late night, 3)
- v0.1.25 DONE: MarshintineVoidNet (core, cables, drives with 1k/8k/64k cells, terminal screen VOID_TERMINAL, import and
  export buses, voidnet.dat), MarshintineAirships derelicts (wrecks with loot, Airship Wright's Bench, blueprints),
  classic crash reports (MarshintineLogManager.crashText/quip). Items 423..433, states 29..35.
  Test V0125VoidNetAndDerelictsTest. Roadmap through v0.1.35 and the Hollow Cathedral added to DEVELOPMENT.md.

## 2026-12-20 (late night, 2)
- v0.1.24 DONE: MarshintineHollowRuins (ruins on Basalt Spires isles, giant skeletons in the Bone Barrens, voidsilver and
  gloamite ores, hush veins, ember vents), voidsilver tools (tier 6) and armour, items 404..422, states 22..28.
  Fixes: passive animals, Infernal Champions and weather were running in the Hollow. Test V0124HollowRuinsAndGearTest.

## 2026-12-20 (late night)
- "The Hollow Awakens" planned as v0.1.23..v0.1.26 (DEVELOPMENT.md).
- v0.1.23 DONE: MarshintineHollowBiomes (five biomes, 96-block isle cells out to 700, giant mushrooms, mould, glowing
  gloomcaps via a mesh-builder emitter hook), haze + spores, SoundEngine crackle and drone, six Hollow pieces
  (MarshintineSoundtrack.HOLLOW, director tag `hollow`), Mould Crawler (26) and Spore Drifter (27), items 397..403,
  states 18..21, flower states 4/5. Test V0123HollowAwakensTest. Full run passes (37 suites).

## 2026-12-20 (night)
- v0.1.22 DONE: Old Keeps (MarshintineOldKeeps, genVersion 120), Void Gate (12 frames, Void Eyes), the Hollow
  (dimension 2, `dimensions/the_hollow`), the Hollow Warden (kind 25), Wayfinder, items 390..396, states 14..17.
  Test V0122KeepsAndVoidGateTest. Full run passes (36 suites).
- Audit (RBIScript host): saved script state lost on one bad quest line; random_int overflow. Both fixed.
- Next: v0.1.23 ideas in DEVELOPMENT.md; still to audit in depth: UI screens, IRC mesh crypto paths.

## 2026-12-20 (afternoon)
- v0.1.19 first part done (`MarshintineStratosphere`, test `V0119StratosphereAndWeatherTest`): thin air, cirrus
  model, Sky Citadels in worldgen (genVersion 119), Highland Glider (wired), thunderstorms + lightning flash +
  thunder, Lightning Rods driving Marshdust, seasons (snow line, Options switch), items 377..382, states 12/13.
- Audit fix: Marshdust/alchemy keys had 12-bit Y (collided below -2048); now 13-bit.
- Audit pass 2 (networking): LAN discovery thread died for good on one malformed broadcast (now skipped; port and
  MOTD validated, list capped at 32); legacy LAN peers capped at 64 and their block edits bounded to the world;
  co-op STATE frames size-checked (negative size threw an unchecked exception); the guest loop now disconnects cleanly
  on a malformed host message instead of hanging. Still to audit: IRC mesh crypto paths, RBIScript host, UI screens.
- v0.1.19 part 2 done: Storm Sentinels (kind 23) and Sky Wisps (24) spawn round citadels, Sentinels call
  lightning; Wind Skiff vehicle (yaw-tagged in saves); cirrus veil drawn; seasonal grass/leaf tint; lightning bolt.
  Audit fixes: GLSL reserved word `packed` broke the terrain shader on Mesa/AMD/Intel; F1 did nothing; currach
  dropped id -54. New dev tool: `-Dmarshintine.showcase=<script>` (MarshintineShowcase) takes scripted screenshots
  under Xvfb + Mesa for docs.
- v0.1.20 DONE: Compendium (MarshintineCompendium), world types (MarshintinePresets, PRST tag), mod manager
  (MarshintineModManager, mods/disabled.txt), Multiplayer screen + LAN beacon (MarshintineMultiplayer, UDP 48321),
  co-op protocol 2 (PING/PONG/ROSTER/WHISPER, whitelist, pardon, 30 s timeouts, /rejoin), IRC bridge
  (MarshintineIrcBridge), glider wear. Test V0120CompendiumAndPresetsTest. Full run: 34 suites pass.
  Audit fix: stopHosting sent an unreadable KICKED message.
- v0.1.21 DONE: Corundum tier + broadswords (MarshintineTools121, items 383..389), harvest tiers enforced
  (drops + 30% speed), dynamic lights (MarshintineDynamicLights; radius packed in uFires w), light flicker option,
  /tp and /give hardening. Test V0121ToolsAndLightTest. Full run passes (35 suites).
- Next: v0.1.22 (DEVELOPMENT.md). Not yet audited in depth: RBIScript host, UI screens.

## 2026-12-20
- v0.1.18 released through GitHub Actions: the deep strata (Y -2300..2043), `.rbiregionxlav`, RGB light, AO and
  lighting-quality options, six biomes, rope / grappling hook / waystone lift / updrafts / depth-slice map.
- Repository set up: installers for Windows, Linux (x86_64, aarch64), macOS (Apple silicon, Intel) and FreeBSD,
  setup page (docs/), LICENSE, EULA, per-folder READMEs, CI, nightly builds, MarshLauncher Releases tab.
- Audit (first pass): javac -Xlint:all is clean apart from 10 redundant casts; no string == comparisons; no
  getBlock() in render/mesh code; world generation uses seeded randoms only. Real bug found and fixed: deep-strata
  edits before streaming (servers, scripts, falling blocks) created air sections -> `InfiniteChunkWorld.ensureDeep`.
  CI test failure fixed (LauncherOverhaulTest looked for the word "gradle" in a class path under ~/.gradle).
  Not yet audited in depth: networking (LanMultiplayer, MarshintineCoop, IRC mesh), RBIScript host, UI screens.
- Next: v0.1.19 (see DEVELOPMENT.md), and continue the audit with networking.
