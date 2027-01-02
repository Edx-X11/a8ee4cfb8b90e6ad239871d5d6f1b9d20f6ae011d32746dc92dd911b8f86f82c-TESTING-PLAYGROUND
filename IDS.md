# Marshintine id table (canonical)

This is the id table the game and saved worlds use. It is generated from `MarshintineItemRegistry`.
Ids are append-only: never renumber or reuse one. Every legacy block id (0..255) is taken; since v0.1.170 new blocks are flattened blocks with ids from 772 (see below), not states, and since v0.1.173 every block that was a state has its own id too (see Unstated blocks). Items continue at 324 (ids 324..328 use the last spare icon cells; 329..584 the in-memory extension rows, v0.1.13), so the last usable item id is now 584.
RBIScript files refer to these entries by key (`marshintine:<key>`).

Since Alpha v0.1.2 every inventory, chest, crafting grid and loot table stores ids as `int`, so any id works in
an inventory. Blocks in the world are stored one byte per block, read as unsigned, plus (since v0.1.170) a 16-bit layer for flattened ids up to 65,535.

## Unstated blocks (Alpha v0.1.173 The Great Unstating)

171 blocks were added before the Flattening as a state of a host block ("places Smooth Stone (25) state 3"
in the tables below). Since v0.1.173 each of them is a block with an id of its own, and that id is its item's:
Basalt is block **349**, the Wooden Barrel block 345, the Gold Torch block 756. Use the id or the name
(`marshintine:basalt`) in `/setblock`, `/fill`, structures, data packs and RBIScript; `/blockat` and the F3 screen show
it. In the world such a block is still stored as its host and state, so the "places X state N" notes below stay true
and saves need no conversion. A block owns the host's states from its own up to the next block's: a Carved Pumpkin
(454) is Smooth Stone 55..58, one per way it faces, and `marshintine:carved_pumpkin[1]` is its own state 1.

No block will be added as a state again. The unstated hosts are Timber Log (4), Wild Rose (9), Timber Planks (10),
Rose Torch (13), Smooth Stone (25), Corundum Cluster (48), Timber Stairs (53), Clear Glass Pane (69), Highland
Lantern (82), Rose Glass (194), Lily Pad (230), Slate Button (240), Pressure Plate (241), Rail (246), Piston (248),
Dispenser (251), Daylight Sensor (252) and Slate Megalith (255). Beds (their colour is kept in the bed) and the old
Trapdoor item (151, an alias) are not unstated.

## Added in Alpha v0.1.18: the deep, and getting up and down

| Id | Key | Name | Notes |
|---|---|---|---|
| 371 | rope_coil | Rope Coil | hangs up to 24 rope cells: Timber Ladder (70) with state 8; coil back with an empty hand |
| 372 | grappling_hook | Grappling Hook | casts up to 32 blocks and hauls the player to the hit |
| 373 | waystone_lift | Waystone Lift | places Smooth Stone (25) state 11; rides to the next lift stone up (sneak: down) |
| 374 | depth_slice_map | Depth-Slice Map | shows the single layer at the player's Y, 64 blocks across |
| 375 | obsidian | Obsidian | places Smooth Stone (25) state 9 |
| 376 | highland_ash | Highland Ash | places Smooth Stone (25) state 10 |

## Added in Alpha v0.1.19: the stratosphere and its storms

| Id | Key | Name | Notes |
|---|---|---|---|
| 377 | highland_glider | Highland Glider | hold while falling: fall capped at 2.4 blocks/s, carried forward, lifted by updrafts |
| 378 | wind_skiff | Wind Skiff | two-seat sail craft, fastest running before the wind |
| 379 | lightning_rod | Lightning Rod | places Smooth Stone (25) state 12; catches strikes within 32 blocks, 15-strength Marshdust pulse |
| 380 | storm_core | Storm Core | Storm Sentinel drop |
| 381 | citadel_brick | Citadel Brick | places Smooth Stone (25) state 13 |
| 382 | wisp_mote | Wisp Mote | Sky Wisp drop |

Creature kinds 23 (Storm Sentinel) and 24 (Sky Wisp) are the citadel guardians (21 and 22 are the v0.1.9 bosses).

## Added in Alpha v0.1.26: The Hollow Awakens (Highland airships)

| Id | Key | Name | Notes |
|---|---|---|---|
| 434 | highland_airship | Highland Airship | a ship kit; launched as an airship entity (top speed 16) |
| 435 | highland_cargo_ship | Highland Cargo Ship | a ship kit; slower (10), 27-slot hold saved as chest key `airship:<id>` |


- Ships are saved per realm in `airships.dat` (ASHP, version 1).

## Added in Alpha v0.1.29: four more Hollow biomes

| Id | Key | Name | Notes |
|---|---|---|---|
| 436 | hanging_roots | Hanging Roots | state 36 (v0.1.29), Rootwood Hang |
| 437 | voidglass | Voidglass | state 37, glows; Crystal Shelf |
| 438 | glowmire_moss | Glowmire Moss | state 38, glows; Glowmire |
| 439 | bleached_stem | Bleached Stem | state 39; Ashen Hush |
| 440 | cathedral_stone | Cathedral Stone | state 40; Hollow Cathedral (v0.1.36) |
| 441 | carved_tracery | Carved Tracery | state 41; Hollow Cathedral (v0.1.36) |
| 442 | slate_tiles | Slate Tiles | state 42; Hollow Cathedral (v0.1.36) |
| 443 | crimson_window | Crimson Window | state 43; Hollow Cathedral (v0.1.36) |
| 444 | violet_window | Violet Window | state 44; Hollow Cathedral (v0.1.36) |
| 445 | amber_window | Amber Window | state 45; Hollow Cathedral (v0.1.36) |
| 446 | cathedral_floor | Cathedral Floor | state 46; Hollow Cathedral (v0.1.36) |
| 447 | cracked_cathedral_stone | Cracked Cathedral Stone | state 47; Hollow Cathedral (v0.1.36) |
| 448 | music_disc_the_drowned_capital | Music Disc: The Drowned Capital | Ardcraig's treasury; jukebox state 12 (v0.1.52) |
| 449 | music_disc_glass_gardens | Music Disc: Glass Gardens | Hollow ruins and airships; jukebox state 13 (v0.1.52) |
| 450 | music_disc_voidsilver | Music Disc: Voidsilver | the Hollow Cathedral's treasury; jukebox state 14 (v0.1.52) |
| 451 | nerostone | NeroStone | Smooth Stone (25) state 53, terrain tile 108; a synthetic sun: shines down like open daylight (v0.1.62) |
| 452 | lava_bucket | Lava Bucket | item only (icon 11,23): an empty bucket scoops a lava source, this pours it out (v0.1.69) |
| 453 | pumpkin | Pumpkin | Smooth Stone (25) state 54, terrain tiles 109 (side), 110 (top); wild patches and pumpkin stems (v0.1.71) |
| 454 | carved_pumpkin | Carved Pumpkin | Smooth Stone states 55..58 (facing 0..3), face tile 111; shears carve a pumpkin (v0.1.71) |
| 455 | jack_o_lantern | Jack o'Lantern | Smooth Stone states 59..62 (facing 0..3), lit face tile 112; light as a torch (v0.1.71) |
| 456 | pumpkin_seeds | Pumpkin Seeds | item; plants a pumpkin stem (crop kind 3) on farmland (v0.1.71) |
| 457 | pumpkin_pie | Pumpkin Pie | food 8: pumpkin + sugar + egg (v0.1.71) |
| 458 | barley_seeds | Barley Seeds | item; plants barley (crop kind 0); 1 in 6 from heather ferns (v0.1.71) |
| 459 | neep | Neep | food 3; plants neeps (crop kind 1) (v0.1.71) |
| 460 | tattie | Tattie | food 1; plants tatties (crop kind 2); bakes to 461 (v0.1.71) |
| 461 | baked_tattie | Baked Tattie | food 6 (v0.1.71) |
| 462 | clapshot | Clapshot | food 10: neep + baked tattie (v0.1.71) |
| 463 | bone_meal | Bone Meal | a bone makes 3; grows crops 2..5 ages, flowers on grass (v0.1.71) |
| 464 | compost | Compost | 4 leaves/saplings/ferns/flowers; makes farmland rich (v0.1.71) |
| 465 | purified_water | Purified Water | item; a Glass Vial filled at a Fountain of Elders; drink: full health, clears poison (v0.1.73) |
| 466 | elder_stone | Elder Stone | Smooth Stone (25) state 63, terrain tile 133; the Fountains of Elders (v0.1.73) |
| 467 | rust_stone | Rust Stone | Smooth Stone state 65, tile 135; the Badlands' banded cliffs (v0.1.74) |
| 468 | ochre_stone | Ochre Stone | Smooth Stone state 66, tile 136 (v0.1.74) |
| 469 | umber_stone | Umber Stone | Smooth Stone state 67, tile 137 (v0.1.74) |
| 470 | bleached_stone | Bleached Stone | Smooth Stone state 68, tile 138; also the Stone Spires (v0.1.74) |
| 471 | half_copper | Half Copper | item (icon 14,24); coin worth 45 s at a shrine; 2 make a Copper Coin (v0.1.75) |
| 472 | copper_coin | Copper Coin | item (icon 15,24); 90 s; 9 make a Silver Plated Copper, 1 breaks into 2 Half Coppers (v0.1.75) |
| 473 | silver_plated_copper | Silver Plated Copper | item (icon 0,25); 240 s; atones for an offended shrine (v0.1.75) |
| 474 | gold_plated_copper | Gold Plated Copper | item (icon 1,25); 600 s (v0.1.75) |
| 475 | platinum_crown | Platinum Crown | item (icon 2,25); 1500 s; very rare (v0.1.75) |
| (state) | shrine stone | Shrine Stone | Smooth Stone (25) state 69, terrain tile 139; breaks to cobblestone; breaking it offends the gods (v0.1.75) |
| (state) | offering bowl | Offering Bowl | Smooth Stone states 70..79 (god 0..9: Aodh, Brigh, Caol, Daire, Eilid, Fearghal, Gormal, Luth, Morag, Sith); tiles 140 (top), 141..150 (signs) (v0.1.75) |
| 476 | ember_garnet | Ember Garnet | item (icon 3,25); from garnet ore, Smooth Stone state 80, tile 151, in the Ember Abyss below Y -1400; needs a rose crystal pickaxe (v0.1.76) |
| 477 | garnet_pickaxe | Garnet Pickaxe | tier 5, 2100 uses; smelts what it digs (v0.1.76) |
| 478 | garnet_axe | Garnet Axe | tier 5; smelts what it cuts (v0.1.76) |
| 479 | garnet_shovel | Garnet Shovel | tier 5; sand comes out as glass (v0.1.76) |
| 480 | garnet_hoe | Garnet Hoe | tier 5 (v0.1.76) |
| 481 | garnet_sword | Garnet Sword | 8 damage; struck creatures smoulder 4 s (v0.1.76) |
| 482 | ember_brick | Ember Brick | Smooth Stone state 81, tile 152; the Keepers' forges; 4 basalt round a garnet -> 4 (v0.1.76) |
| 483 | gloamite_pickaxe | Gloamite Pickaxe | tier 5, speed 14, 1600 uses; glows when held (v0.1.77) |
| 484 | gloamite_axe | Gloamite Axe | tier 5; glows when held (v0.1.77) |
| 485 | gloamite_shovel | Gloamite Shovel | tier 5; glows when held (v0.1.77) |
| 486 | gloamite_hoe | Gloamite Hoe | tier 5; glows when held (v0.1.77) |
| 487 | gloamite_sword | Gloamite Sword | 8 damage; glows when held (v0.1.77) |
| 488 | lumen_moss | Lumen Moss | Smooth Stone state 82, tile 153; glows (lights as the gloomcaps); the Underhangs below the Hollow (v0.1.77) |
| 489 | rift_shard | Rift Shard | item (icon 0,26); from closing rifts and Riftlings (mob kind 31, sheet tiles 118..120) (v0.1.79) |
| 490 | void_scar | Void Scar | Smooth Stone state 83, tile 154; glows faintly; left where a rift opened (v0.1.79) |
| 491 | rift_pickaxe | Rift Pickaxe | tier 5, speed 12, 1900 uses; digs straight into the pack (v0.1.80) |
| 492 | rift_axe | Rift Axe | tier 5; cuts straight into the pack (v0.1.80) |
| 493 | rift_shovel | Rift Shovel | tier 5; digs straight into the pack (v0.1.80) |
| 494 | rift_hoe | Rift Hoe | tier 5 (v0.1.80) |
| 495 | rift_sword | Rift Sword | 8 damage; throws what it strikes 4.5 blocks away (v0.1.80) |
| 496 | rift_anchor | Rift Anchor | Smooth Stone state 84, tiles 155 (side), 156 (top); a recall point, saved in world.dat (ANCR) (v0.1.80) |
| 497 | void_heart | Void Heart | item (icon 8,26); left by a Great Rift when its Rift Warden (mob kind 32) falls; lets the anchor recall cross worlds (v0.1.81) |
| 498 | abyssite | Abyssite | item (icon 9,26); from abyssite ore, Smooth Stone state 85, tile 157, in the Abyssal Spires (needs tier 5) (v0.1.82) |
| 499 | abyssite_pickaxe | Abyssite Pickaxe | tier 6, speed 10, 2600 uses; digs two blocks at once (v0.1.82) |
| 500 | abyssite_axe | Abyssite Axe | tier 6, speed 10, 2600 uses (v0.1.82) |
| 501 | abyssite_shovel | Abyssite Shovel | tier 6; digs two blocks at once (v0.1.82) |
| 502 | abyssite_hoe | Abyssite Hoe | tier 6 (v0.1.82) |
| 503 | abyssite_sword | Abyssite Sword | tier 6; heals 2 health on a kill (v0.1.82) |
| 504 | gloom_membrane | Gloom Membrane | item (icon 15,26); dropped by the Gloomray (mob kind 33, sheet tiles 121..123) (v0.1.83) |
| 505 | abyss_lantern | Abyss Lantern | item (icon 0,27); held light 13/98; Gloomrays don't swoop at its holder (v0.1.83) |
| 506 | rootheart | Rootheart | food 9, saturation 1.0; from rootheart bulbs (Smooth Stone state 87, tile 159, glows) at the ends of the spires' roots (v0.1.85) |
| 507 | abyss_root | Abyss Root | block: Smooth Stone state 86, tile 158; the spires' roots (v0.1.85) |
| 508 | glimmer_dust | Glimmer Dust | item (icon 3,27); left by the Lantern Moth (mob kind 34, sheet tiles 124..125) (v0.1.86) |
| 509 | moth_jar | Moth Jar | block: Smooth Stone state 88, tiles 160 (side) and 161 (top); lights like a crystal lamp (v0.1.86) |
| 510 | rootwood_pickaxe | Rootwood Pickaxe | tier 4, speed 8; 1 in 10 breaks feeds you a point (v0.1.87) |
| 511 | rootwood_axe | Rootwood Axe | tier 4, speed 8; feeds you now and then (v0.1.87) |
| 512 | rootwood_shovel | Rootwood Shovel | tier 4, speed 8; feeds you now and then (v0.1.87) |
| 513 | rootwood_hoe | Rootwood Hoe | tier 4 (v0.1.87) |
| 514 | rootwood_sword | Rootwood Sword | tier 4; each kill feeds you 2 (v0.1.87) |
| 515 | heartseed | Heartseed | item (icon 10,27); dropped by the Rootmother (mob kind 35, sheet tiles 126..127); carried, heals 1 every 4 s (v0.1.88) |
| 516 | twinheart | Twinheart | item (icon 11,27); Void Heart + Heartseed side by side; carried: cross-world recall, heal 1 / 2 s, max health 40 (v0.1.89) |
| 517 | heartsteel | Heartsteel | item (icon 12,27); rift shard + abyssite + rootheart in a row make 2 (v0.1.89) |
| 518 | heartsteel_pickaxe | Heartsteel Pickaxe | tier 7, speed 14; tunnels and pockets (v0.1.89) |
| 519 | heartsteel_axe | Heartsteel Axe | tier 7, speed 14; pockets (v0.1.89) |
| 520 | heartsteel_shovel | Heartsteel Shovel | tier 7, speed 14; tunnels and pockets (v0.1.89) |
| 521 | heartsteel_hoe | Heartsteel Hoe | tier 7 (v0.1.89) |
| 522 | heartsteel_sword | Heartsteel Sword | tier 7; throws on hit, heals 2 on a kill (v0.1.89) |
| 523 | enchanted_book | Enchanted Book | stack 1; its slot tag names an enchantment set (world.dat ENCH); bound at the rune altar or found in chests (v0.1.92) |
| 524 | repair_shard | Repair Shard | cobalt ingot over Highland Slate -> 2; at an anvil each mends a quarter of a tool (v0.1.92) |
| 525 | highland_anvil | Highland Anvil | block: Smooth Stone state 89, tiles 162 (top) and 163 (side); needs a pickaxe (v0.1.92) |
| 526 | zephyrite | Zephyrite | gem from Zephyrite ore (Sky, state 93, tile 168); stone pickaxe (v0.1.94) |
| 527 | sunshard | Sunshard | glowing gem from Sunshard ore (Sky, state 94, tile 169); iron pickaxe (v0.1.94) |
| 528 | sky_brick | Sky Brick | block: state 90, tile 164 (chevrons 92 dark / 99 lit, tiles 166/167); 4 smooth stone + Zephyrite -> 4 (v0.1.94) |
| 529 | sky_key | Sky Key | 3 feathers + iron ingot; wakes a Sky Gate ring (v0.1.94) |
| 530 | skyroot_log | Skyroot Log | block: state 95, tiles 170/171 (v0.1.94) |
| 531 | skyroot_planks | Skyroot Planks | block: state 97, tile 173; log -> 4 (v0.1.94) |
| 532 | sky_cloud_block | Cloudbank | block: state 98, tile 174; soft landings (v0.1.94) |
| 533 | cracked_sky_brick | Cracked Sky Brick | block: state 91, tile 165 (Skyroot leaves: state 96, tile 172) (v0.1.94) |
| 534 | astral_metal | Astral Metal | from Astral Metal ore (state 102, tile 177) in struck sky isles; iron pickaxe (v0.1.96) |
| 535 | astral_gold | Astral Gold | from Astral Gold ore (state 103, tile 178); iron pickaxe (v0.1.96) |
| 536 | quantum_shard | Quantum Shard | from glowing Quantum ore (state 104, tile 179); rose crystal pickaxe (v0.1.96) |
| 537 | meteorite | Meteorite | block: state 100, tile 175; slate pickaxe (v0.1.96) |
| 538 | scorched_rock | Scorched Rock | block: state 101, tile 176 (v0.1.96) |
| 539 | astral_alloy | Astral Alloy | 2 Astral Metal + 1 Astral Gold (any layout) -> 2 (v0.1.97) |
| 540 | astral_pickaxe | Astral Pickaxe | tier 6; no wear in the Sky (v0.1.97) |
| 541 | astral_axe | Astral Axe | (v0.1.97) |
| 542 | astral_shovel | Astral Shovel | (v0.1.97) |
| 543 | astral_hoe | Astral Hoe | (v0.1.97) |
| 544 | astral_sword | Astral Sword | (v0.1.97) |
| 545 | astral_helmet | Astral Helmet | armour 4; full set halves fall damage, none in the Sky (v0.1.97) |
| 546 | astral_chestplate | Astral Chestplate | armour 9 (v0.1.97) |
| 547 | astral_leggings | Astral Leggings | armour 8 (v0.1.97) |
| 548 | astral_boots | Astral Boots | armour 4 (v0.1.97) |
| 549 | chunk_loader_stone | Chunk Loader Stone | block: state 105, tiles 180/181; 8 Meteorite round a Quantum Shard; keeps 3x3 chunks loaded (v0.1.97) |
| 550 | eon_marble | Eon Marble | block: state 106, tile 182; 4 smooth stone + Astral Gold -> 4 (v0.1.98) |
| 551 | eon_pillar | Eon Pillar | block: state 107, tiles 183/184; 3 marble in a column -> 2 (v0.1.98) |
| 552 | astral_gold_block | Block of Astral Gold | block: state 108, tile 185; 9 Astral Gold <-> 1 (v0.1.98) |
| 553 | eon_mosaic | Eon Mosaic | block: state 109, tile 186; 4 marble + Zephyrite -> 4 (v0.1.98) |
| 554 | springcloud | Springcloud | block: state 110, tile 187; 4 Cloudbank + Zephyrite -> 4; bounces (v0.1.102) |
| 555 | driftcloud | Driftcloud | block: state 111, tile 188; 4 Cloudbank + Sunshard -> 4; slows falls (v0.1.102) |
| 556 | sky_forge | Sky Forge | block: state 112, tiles 189/190; Sky Brick, Sunshard, Sky Brick / Zephyrite, Anvil, Zephyrite / 3 Sky Brick; tempers weapons and tools with sky ore (enchantment 25 Skyforged I-V) (v0.1.108) |
| 557 | bloom_seeds | Bloom Seeds | plants bloomgrain (kind 4); Sky ferns, farmsteads (v0.1.109) |
| 558 | bloomgrain | Bloomgrain | from bloomgrain; 3 in a row -> bloomer bread (v0.1.109) |
| 559 | bloomer_bread | Bloomer Bread | food 7 (v0.1.109) |
| 560 | sky_carrot | Sky Carrot | food 3; plants sky carrots (kind 5) (v0.1.109) |
| 561 | golden_carrot | Golden Carrot | food 9; sky carrot ringed with 8 Astral Gold (v0.1.109) |
| 562 | melon_seeds | Melon Seeds | plants a melon stem (kind 6); 1 slice -> 1 seeds (v0.1.109) |
| 563 | melon_slice | Melon Slice | food 2; 1 melon -> 7 (v0.1.109) |
| 564 | melon | Melon | block: state 113, tiles 203/204; set by melon stems (v0.1.109) |
| 565 | glow_berries | Glow Berries | food 2; from ripe glowvines (flower host 120/121, tiles 205/206, light as torch); hangs a vine under a block (v0.1.109) |
| 566 | harvesters_helmet | Harvester'S Helmet | armour (helmet); bloomgrain pattern; each piece 15% double harvest, the set 75% (v0.1.110) |
| 567 | harvesters_chestplate | Harvester'S Chestplate | armour (chest); bloomgrain pattern; each piece 15% double harvest, the set 75% (v0.1.110) |
| 568 | harvesters_leggings | Harvester'S Leggings | armour (legs); bloomgrain pattern; each piece 15% double harvest, the set 75% (v0.1.110) |
| 569 | harvesters_boots | Harvester'S Boots | armour (boots); bloomgrain pattern; each piece 15% double harvest, the set 75% (v0.1.110) |
| 570 | eloyion_wings | Eloyion Wings | armour (chest slot): creative-like flight (tap jump twice); Crown Treasury 12% a chest, tower reliquaries 1% (v0.1.110) |
| 571 | heart_shard | Heart Shard | material: heart canisters, the Locket, the Girdle and the Circlet; 3% of monsters, 2..4 from bosses (v0.1.112) |
| 572 | heartglass_canister | Heartglass Canister | use: +1 heart permanently, up to 10 (v0.1.112) |
| 573 | eon_canister | Eon Canister | use: +2 hearts permanently, up to 5 (v0.1.112) |
| 574 | highland_satchel | Highland Satchel | bauble (back): backpack of 18 (v0.1.112) |
| 575 | drovers_rucksack | Drover'S Rucksack | bauble (back): backpack of 27 (v0.1.112) |
| 576 | delvers_pack | Delver'S Pack | bauble (back): backpack of 36 (v0.1.112) |
| 577 | heartglass_locket | Heartglass Locket | bauble (amulet): +2 hearts (v0.1.112) |
| 578 | amulet_of_the_furrow | Amulet Of The Furrow | bauble (amulet): +25% double harvest (v0.1.112) |
| 579 | seekers_amulet | Seeker'S Amulet | bauble (amulet): +25% experience (v0.1.112) |
| 580 | warding_amulet | Warding Amulet | bauble (amulet): -12% damage (v0.1.112) |
| 581 | stags_ring | Stag'S Ring | bauble (ring): +10% speed (v0.1.112) |
| 582 | miners_band | Miner'S Band | bauble (ring): +20% digging (v0.1.112) |
| 583 | ember_ring | Ember Ring | bauble (ring): burning halved (v0.1.112) |
| 584 | loch_ring | Loch Ring | bauble (ring): air x2 (v0.1.112) |
| 585 | duelists_ring | Duelist'S Ring | bauble (ring): +1 melee damage (v0.1.112) |
| 586 | foragers_belt | Forager'S Belt | bauble (belt): pickup reach x3 (v0.1.112) |
| 587 | drovers_belt | Drover'S Belt | bauble (belt): hunger -30% (v0.1.112) |
| 588 | girdle_of_the_hearth | Girdle Of The Hearth | bauble (belt): regenerate 1 per 12 s (v0.1.112) |
| 589 | feather_charm | Feather Charm | bauble (charm): fall damage halved (v0.1.112) |
| 590 | luckpenny_charm | Luckpenny Charm | bauble (charm): 15% extra mob loot roll (v0.1.112) |
| 591 | hares_foot_charm | Hare'S-Foot Charm | bauble (charm): higher jump (v0.1.112) |
| 592 | rowan_charm | Rowan Charm | bauble (charm): -10% damage (v0.1.112) |
| 593 | wolf_fang_charm | Wolf-Fang Charm | bauble (charm): +1 melee damage (v0.1.112) |
| 594 | fishers_cap | Fisher'S Cap | bauble (head): fish bite faster (v0.1.112) |
| 595 | highland_circlet | Highland Circlet | bauble (head): regenerate 1 per 8 s (v0.1.112) |
| 596 | music_disc_featherfall | Music Disc: Featherfall | music disc (Sky): bright pluck over sub bass, 104 bpm; jukebox state 15 (v0.1.114) |
| 597 | music_disc_lullaby_for_the_eloyion | Music Disc: Lullaby For The Eloyion | music disc (Sky): slow sub-bass lullaby, 48 bpm; jukebox state 16 (v0.1.114) |
| 598 | music_disc_knights_of_yemora | Music Disc: The Knights Of Yemora | music disc (Sky): Dorian waltz, 84 bpm; jukebox state 17 (v0.1.114) |
| 599 | music_disc_through_the_sky_gate | Music Disc: Through The Sky Gate | music disc (Sky): Lydian pluck chimes, 88 bpm; jukebox state 18 (v0.1.114) |
| 600 | salmon | Atlantic Salmon | fish: Highland rivers and lochs (v0.1.116) |
| 601 | cooked_salmon | Cooked Salmon | cooked fish (v0.1.116) |
| 602 | pike | Loch Pike | fish: bog lochs (v0.1.116) |
| 603 | cooked_pike | Cooked Pike | cooked fish (v0.1.116) |
| 604 | arctic_char | Arctic Char | fish: frozen rivers and shores (v0.1.116) |
| 605 | cooked_arctic_char | Cooked Char | cooked fish (v0.1.116) |
| 606 | herring | Herring | fish: the seas (v0.1.116) |
| 607 | kipper | Kipper | cooked fish (v0.1.116) |
| 608 | mackerel | Mackerel | fish: temperate and warm seas (v0.1.116) |
| 609 | cooked_mackerel | Cooked Mackerel | cooked fish (v0.1.116) |
| 610 | lopan_crab | Lopan Crab | fish: kelp forests and coral seas (v0.1.116) |
| 611 | dressed_crab | Dressed Crab | cooked fish (v0.1.116) |
| 612 | skyfin | Skyfin | fish: the Sky's waters (v0.1.116) |
| 613 | cooked_skyfin | Cooked Skyfin | cooked fish (v0.1.116) |
| 614 | cloud_carp | Cloud Carp | fish: the Sky's waters (v0.1.116) |
| 615 | cooked_cloud_carp | Cooked Cloud Carp | cooked fish (v0.1.116) |
| 616 | gloomfish | Gloomfish | fish: the Hollow's waters (v0.1.116) |
| 617 | cooked_gloomfish | Cooked Gloomfish | cooked fish (v0.1.116) |
| 618 | voidling_eel | Voidling Eel | fish: the Hollow's waters (v0.1.116) |
| 619 | smoked_eel | Smoked Eel | cooked fish (v0.1.116) |
| 620 | mistfish | Mistfish | fish: the Misty Veil (v0.1.116) |
| 621 | cooked_mistfish | Cooked Mistfish | cooked fish (v0.1.116) |
| 622 | cobalt_rod | Cobalt Rod | rod: bites 15% sooner, 160 uses (v0.1.116) |
| 623 | sky_rod | Sky Rod | rod: bites 35% sooner, more treasure, 320 uses (v0.1.116) |
| 624 | loch_pearl | Loch Pearl | material: the Pearl Ring; fishing treasure, sunken lochs, sea temples (v0.1.117) |
| 625 | anglers_charm | Angler'S Charm | bauble (charm): +3% fishing treasure (v0.1.117) |
| 626 | pearl_ring | Pearl Ring | bauble (ring): bites 12% sooner (v0.1.117) |
| 627 | tidewarden_amulet | Tidewarden Amulet | bauble (amulet): +5% treasure, +15% extra fish; loot only (v0.1.117) |
| 628 | netmakers_belt | Net-Maker'S Belt | bauble (belt): 20% double catch (v0.1.117) |
| 629 | music_disc_under_the_hill | Music Disc: Under The Hill | music disc (deep): drone and pluck drips over a sub, 58 bpm; jukebox state 19 (v0.1.126) |
| 630 | music_disc_stone_lullaby | Music Disc: Stone Lullaby | music disc (deep): a slow 3/4 lullaby over a sub heartbeat; jukebox state 20 (v0.1.126) |
| 631 | music_disc_escoterra | Music Disc: Escoterra | music disc (Hollow): Phrygian heartbeat under drone and pad, 44 bpm; jukebox state 21 (v0.1.127) |
| 632 | music_disc_five_lanterns | Music Disc: Five Lanterns | music disc (Hollow): Dorian drone with pluck melody, 54 bpm; jukebox state 22 (v0.1.127) |
| 633 | music_disc_silver_and_salt | Music Disc: Silver & Salt | music disc (Veil): Dorian tide of pluck over a silver drone, 60 bpm; jukebox state 23; Veil bosses and Veil fishing (v0.1.128) |
| 634 | music_disc_highland_nocturne | Music Disc: Highland Nocturne | music disc (Highland night): Aeolian waltz over the sub, 56 bpm; jukebox state 24; abandoned villages, watchtowers, cellars (v0.1.129) |
| 635 | music_disc_the_five_knights | Music Disc: The Five Knights | music disc (Fortress of Yemora): Aeolian lament in five passages, 44 bpm; jukebox state 25 (v0.1.131) |
| 636 | clarsach | Clarsach | playable harp: right-click plays A minor pentatonic by look pitch, sneak strums; crafted or found in village chests (v0.1.131) |
| 637 | nexus_portal_key | Nexus Portal Key | key of the Marshintine Portal Network: hums toward the Nexus; abandoned village, cellar and watchtower chests (v0.1.135) |
| 638 | mpn_sky_panel | MPN Sky Panel | Smooth Stone state 114, tile 207; the Undercity vaults' false sky (v0.1.136) |
| 639 | brass_plate | Brass Plate | Smooth Stone state 115, tile 208; the Undercity Stations (v0.1.136) |
| 640 | station_tile | Station Tile | Smooth Stone state 116, tile 209; cream and teal floors of the Undercity (v0.1.136) |
| 641 | void_star | Void Star | the Undercity Stations' power: 4 voidsilver corners, 4 gloamite sides round a Void Eye; maintenance lockers (4%) (v0.1.136; the Starcradle takes it in v0.1.137) |
| 642 | chiseled_bookshelf | Chiseled Bookshelf | holds six books, its face fills as they go in; planks over slabs over planks (v0.1.142) |
| 643 | lectern | Lectern | holds one book for anyone to read; crouch to take it back; slabs round a bookshelf (v0.1.142) |
| 644 | writers_table | Writer's Table | open a book or scroll at it to dye the paper or the ink with any of eight dyes (v0.1.143) |
| 645 | scroll | Scroll | one tall page per side, rolled on wooden rods; can embed a map; stick, paper, stick (v0.1.143) |
| 646 | written_scroll | Written Scroll | a signed scroll; its title shows in its ink colour (v0.1.143) |
| 647 | enchanted_scroll | Enchanted Scroll | one enchantment at no more than half its top level; bound at the altar from a blank scroll, or found; anvil like a book, capped (v0.1.145) |
| 648 | waystation | Waystation | two-block carved stone; use to wake it into the Worlds Waystones network; crafted (skeer shard, rose crystal, slate) or found on waystation towers (v0.1.146) |
| 649 | warp_scroll | Warp Scroll | a scroll bound to a waystation; read it to warp there from any dimension; used up (v0.1.146) |
| 650 | bee_nest | Bee Nest | block: Smooth Stone states 140..143 (facing), full of honey 144..147; grows on meadow, lowland and birch trees (generation 170); holds up to 3 bees (v0.1.150) |
| 651 | beehive | Beehive | block: Smooth Stone states 148..151, full 152..155; planks / honeycomb / planks; Silk Touch keeps the bees and honey in the item tag (v0.1.150) |
| 652 | honeycomb | Honeycomb | item; shears on a full nest or hive give 3; Kiln -> Beeswax (v0.1.150) |
| 653 | honey_bottle | Honey Bottle | food: 6 hunger, 1.2 saturation, cures poison, gives the bottle back; a glass bottle on a full hive (v0.1.150) |
| 654 | glass_bottle | Glass Bottle | item; 3 glass -> 3 (v0.1.150) |
| 655 | beeswax | Beeswax | item; honeycomb in the Kiln (v0.1.150) |
| 656 | honey_block | Honey Block | block: Smooth Stone state 156; sticky: slow walking, slow sliding, no fall damage; 4 Honey Bottles (v0.1.150) |
| 657 | honeycomb_block | Honeycomb Block | block: Smooth Stone state 157; 4 Honeycomb (v0.1.150) |
| 658 | beeswax_block | Beeswax Block | block: Smooth Stone state 158; 4 Beeswax (v0.1.150) |
| 659 | bee_jar | Bee Jar | item; glass round honeycomb; catches a bee (v0.1.150) |
| 660 | bee_in_a_jar | Bee in a Jar | item: a caught bee (item tag); release it in the air or into a hive (v0.1.150) |
| 661 | honey_extractor | Honey Extractor | block: Smooth Stone state 159; bottles a full hive's honey into a touching chest (v0.1.150) |
| 662 | beeswax_candle | Beeswax Candle | Craft: String over Beeswax. Place up to four in a block; light with Flint and Steel or a Rose Torch, snuff with an empty hand (v0.1.151) |
| 663 | bone_candle | Bone White Candle | Craft: any candle + Bone. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 664 | charcoal_candle | Charcoal Candle | Craft: any candle + Charcoal. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 665 | heather_candle | Heather Candle | Craft: any candle + Heather Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 666 | berry_candle | Berry Red Candle | Craft: any candle + Berry Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 667 | sulfur_candle | Sulfur Yellow Candle | Craft: any candle + Sulfur Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 668 | rose_pink_candle | Rose Pink Candle | Craft: any candle + Rose Pink Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 669 | sea_cyan_candle | Sea Cyan Candle | Craft: any candle + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 670 | peat_amber_candle | Peat Amber Candle | Craft: any candle + Peat Amber Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 671 | moss_candle | Moss Green Candle | Craft: any candle + Sulfur Dye + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 672 | loch_blue_candle | Loch Blue Candle | Craft: any candle + Sea Cyan Dye + Heather Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 673 | slate_grey_candle | Slate Grey Candle | Craft: any candle + Bone + Charcoal. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 674 | mist_candle | Mist Candle | Craft: any candle + Bone + Sea Cyan Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 675 | thistle_candle | Thistle Candle | Craft: any candle + Heather Dye + Rose Pink Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 676 | bracken_candle | Bracken Candle | Craft: any candle + Peat Amber Dye + Charcoal. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 677 | gorse_candle | Gorse Gold Candle | Craft: any candle + Sulfur Dye + Peat Amber Dye. Up to four in a block; each lit candle gives a little warm light (v0.1.151) |
| 678 | sea_lamp | Sea Lamp | Craft: 4 Glass, 4 Sea Shards round Glow Dust. Full, cool sea-green light, under water or above it (v0.1.151) |
| 679 | marshstone_lamp | Marshstone Lamp | Craft: 4 Slate, 4 Marshdust round Glow Dust -> 2. A Marshdust heart in carved slate: always lit, needs no power (v0.1.151) |
| 680 | dyeable_candle | Dyeable Candle | Craft: Bone White Candle + Beeswax. White; craft it with 1 to 8 dyes to mix any colour from #000000 to #FFFFFF (v0.1.151) |
| 681 | bone_white_dye | Bone White Dye | Craft: Bone Meal -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 682 | charcoal_black_dye | Charcoal Black Dye | Craft: Charcoal -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 683 | flint_grey_dye | Flint Grey Dye | Craft: Flint -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 684 | ash_grey_dye | Ash Grey Dye | Craft: Highland Ash -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 685 | tattie_cream_dye | Tattie Cream Dye | Craft: Tattie -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 686 | straw_dye | Straw Dye | Craft: Highland Wheat -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 687 | sandstone_buff_dye | Sandstone Buff Dye | Craft: Sandstone -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 688 | gorse_yellow_dye | Gorse Yellow Dye | Craft: Gorse -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 689 | autumn_gold_dye | Autumn Gold Dye | Craft: Golden Leaf Litter -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 690 | glowberry_gold_dye | Glowberry Gold Dye | Craft: Glow Berries -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 691 | lichen_lime_dye | Lichen Lime Dye | Craft: Glowing Cave Lichen -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 692 | pumpkin_orange_dye | Pumpkin Orange Dye | Craft: Carved Pumpkin -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 693 | tangerine_dye | Tangerine Dye | Craft: Sky Carrot -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 694 | terracotta_dye | Terracotta Dye | Craft: Sea Clay -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 695 | rust_dye | Rust Dye | Craft: Iron Scraps -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 696 | mushroom_brown_dye | Mushroom Brown Dye | Craft: Brown Mushroom Cap -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 697 | fawn_dye | Fawn Dye | Craft: Brown Toadstool -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 698 | reed_khaki_dye | Reed Khaki Dye | Craft: Loch Sugar Reeds -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 699 | toadstool_scarlet_dye | Toadstool Scarlet Dye | Craft: Red Toadstool -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 700 | garnet_crimson_dye | Garnet Crimson Dye | Craft: Ember Garnet -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 701 | watermelon_dye | Watermelon Dye | Craft: 2 Melon Slices side by side -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 702 | coral_pink_dye | Coral Pink Dye | Craft: Pink Coral -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 703 | coral_salmon_dye | Coral Salmon Dye | Craft: Coral Fan -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 704 | blossom_pink_dye | Blossom Pink Dye | Craft: Cherry Blossom Leaves -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 705 | rose_quartz_dye | Rose Quartz Dye | Craft: Rose Crystal Shard -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 706 | thistle_mauve_dye | Thistle Mauve Dye | Craft: Thistle -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 707 | amethyst_violet_dye | Amethyst Violet Dye | Craft: Highland Amethyst -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 708 | neep_plum_dye | Neep Plum Dye | Craft: Neep -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 709 | gloamite_dusk_dye | Gloamite Dusk Dye | Craft: Gloamite Shard -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 710 | spore_lilac_dye | Spore Lilac Dye | Craft: Spore Tuft -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 711 | gloomcap_indigo_dye | Gloomcap Indigo Dye | Craft: Gloomcap -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 712 | bluebell_blue_dye | Bluebell Blue Dye | Craft: Bluebells -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 713 | cobalt_blue_dye | Cobalt Blue Dye | Craft: Cobalt Ingot -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 714 | abyss_navy_dye | Abyss Navy Dye | Craft: Abyssite -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 715 | coral_blue_dye | Coral Blue Dye | Craft: Blue Coral -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 716 | periwinkle_dye | Periwinkle Dye | Craft: Marshdust -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 717 | lumen_aqua_dye | Lumen Aqua Dye | Craft: Lumen Moss -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 718 | shroom_teal_dye | Shroom Teal Dye | Craft: Hollow Shroom -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 719 | leaf_green_dye | Leaf Green Dye | Craft: Valley Leaves -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 720 | moss_green_dye | Moss Green Dye | Craft: Moss Clump -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 721 | kelp_olive_dye | Kelp Olive Dye | Craft: Kelp -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 722 | lily_jade_dye | Lily Jade Dye | Craft: Lily Pad -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 723 | vine_forest_dye | Vine Forest Dye | Craft: Climbing Vines -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 724 | scrub_sage_dye | Scrub Sage Dye | Craft: Scrub Bush -> 2. Mixes into Dyeable Candles (v0.1.151) |
| 725 | banner | Banner | Craft: 6 Heather Wool over a Stick. Design in its tag (banners.txt); standing or wall (v0.1.153) |
| 726 | loom | Loom | Craft: 2 String over 2 Timber Planks. Standing-stone (255) metas 12..15 by facing (v0.1.153) |
| 727 | banner_pattern_scroll | Banner Pattern Scroll | Loot; tag = its set 1..6 (v0.1.153) |
| 728 | white_bed | White Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 729 | orange_bed | Orange Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 730 | magenta_bed | Magenta Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 731 | light_blue_bed | Light Blue Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 732 | yellow_bed | Yellow Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 733 | lime_bed | Lime Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 734 | pink_bed | Pink Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 735 | grey_bed | Grey Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 736 | light_grey_bed | Light Grey Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 737 | cyan_bed | Cyan Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 738 | purple_bed | Purple Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 739 | blue_bed | Blue Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 740 | brown_bed | Brown Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 741 | green_bed | Green Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 742 | red_bed | Red Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 743 | black_bed | Black Bed | Bed + dye, or 3 wool and a dye over planks; colour by place in beds.txt (v0.1.153) |
| 744 | dyeable_bed | Dyeable Bed | White Bed + Beeswax; mix 1..8 dyes; tag = DYED|rgb (v0.1.153) |
| 745 | smithing_table | Smithing Table | Craft: 2 Cobalt Ingots over 4 Timber Planks. Standing-stone (255) metas 16..19 by facing (v0.1.154) |
| 746 | arantrumrr_template | AranTrumrr Template | Loot; tag = trim code (1..30 armour, 101..120 tools); 7 Cobalt Ingots round it on Smooth Stone make two (v0.1.154) |
| 747 | shaped_block | Shaped Block | A bench shape of any block; tag = 0x80000000 | shape << 16 | state << 8 | material. Placed as a carved block (v0.1.160) |
| 748 | masons_chisel | Mason's Chisel | Craft: a Cobalt Ingot over a stick. Cuts at an eighth grain; tag bits 0..1 the cut mode (v0.1.160) |
| 749 | fine_point_chisel | Fine-Point Hammer and Chisel | Craft: a Cobalt Ingot and Flint over 2 sticks. Cuts at a sixteenth grain (v0.1.160) |
| 750 | bit_pouch | Bit Pouch | Craft: 5 Coo Leather and String. Tag = 0x80000000 | material << 23 | state << 19 | units (1/4096 of a block) (v0.1.160) |
| 751 | masonry_template | Masonry Template | Craft: Paper over Highland Slate (2). Tag 0 blank, 1..8 a rune, 0x80000000 | index into masonry/templates.txt (v0.1.160) |
| 752 | masons_bench | Mason's Bench | Craft: 3 Smooth Stone over Slate, a Cobalt Ingot and Slate. Standing-stone (255) metas 37..40 by facing (v0.1.160) |
| 753 | joiners_bench | Joiner's Bench | Craft: 3 Timber Planks over a log, a Cobalt Ingot and a log. Standing-stone (255) metas 41..44 by facing (v0.1.160) |
| 754 | scarlet_torch | Scarlet Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 1 (v0.1.161) |
| 755 | amber_torch | Amber Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 2 (v0.1.161) |
| 756 | gold_torch | Gold Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 3 (v0.1.161) |
| 757 | lime_torch | Lime Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 4 (v0.1.161) |
| 758 | green_torch | Green Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 5 (v0.1.161) |
| 759 | teal_torch | Teal Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 6 (v0.1.161) |
| 760 | cyan_torch | Cyan Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 7 (v0.1.161) |
| 761 | blue_torch | Blue Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 8 (v0.1.161) |
| 762 | violet_torch | Violet Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 9 (v0.1.161) |
| 763 | magenta_torch | Magenta Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 10 (v0.1.161) |
| 764 | pink_torch | Pink Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 11 (v0.1.161) |
| 765 | white_torch | White Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 12 (v0.1.161) |
| 766 | frost_torch | Frost Torch | Craft: a Rose Torch and a dye (nearest colour), or 8 torches round a dye. Places Rose Torch (13) with state bits 4..7 = 13 (v0.1.161) |
| 767 | glow_ink | Glow Ink | Craft: Glimmer Dust and Charcoal (2). Use on a sign: its letters glow (signs_ink.txt flag 1; Beeswax seals, flag 2) (v0.1.161) |
| 768 | masons_hammer | Mason's Hammer | Craft: 2 Cobalt Ingots over a stick. Strike stone or wood to knock off exactly the aimed part; never digs (v0.1.162) |
| 769 | cobalt_band | Cobalt Band | Craft: 8 Cobalt Ingots round a plank. Raises an oak chest to iron-bound (v0.1.166) |
| 770 | rose_gold_band | Rose-Gold Band | 8 Rose Gold round a plank. Iron-bound to rose-gold (v0.1.166) |
| 771 | heartsteel_band | Heartsteel Band | 8 Heartsteel round a plank. Rose-gold to heartsteel (v0.1.166) |
| 772 | drystane | Drystane | flattened block 772 (carrier Smooth Stone 25). Craft: Highland Slate and gravel crossed, 4 (v0.1.170) |
| 773 | drystane_coping | Drystane Coping | flattened block 773. Craft: 3 Drystane in a row, 3 (v0.1.170) |
| 774 | granite_setts | Granite Setts | flattened block 774. Craft: 4 Granite, 4 (v0.1.170) |
| 775 | whinstone_ashlar | Whinstone Ashlar | flattened block 775. Craft: Basalt and Highland Slate crossed, 4 (v0.1.170) |
| 776 | sandstone_ashlar | Sandstone Ashlar | flattened block 776. Craft: 4 Sandstone, 4 (v0.1.170) |
| 777 | mossy_drystane | Mossy Drystane | flattened block 777. Craft: Drystane and Lush Cave Moss, 1 (v0.1.170) |
| 778 | rippled_glass | Rippled Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 779 | frosted_glass | Frosted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 780 | crown_glass | Crown Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 781 | diamond_leaded_glass | Diamond-Leaded Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 782 | reinforced_glass | Reinforced Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 783 | old_glass | Old Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 784 | bone_white_tinted_glass | Bone White Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 785 | mist_grey_tinted_glass | Mist Grey Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 786 | slate_grey_tinted_glass | Slate Grey Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 787 | peat_black_tinted_glass | Peat Black Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 788 | bog_brown_tinted_glass | Bog Brown Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 789 | rowan_red_tinted_glass | Rowan Red Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 790 | amber_tinted_glass | Amber Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 791 | gorse_yellow_tinted_glass | Gorse Yellow Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 792 | bracken_green_tinted_glass | Bracken Green Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 793 | pine_green_tinted_glass | Pine Green Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 794 | loch_teal_tinted_glass | Loch Teal Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 795 | sky_blue_tinted_glass | Sky Blue Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 796 | lapis_blue_tinted_glass | Lapis Blue Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 797 | heather_purple_tinted_glass | Heather Purple Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 798 | thistle_magenta_tinted_glass | Thistle Magenta Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 799 | bell_pink_tinted_glass | Bell Pink Tinted Glass | flattened glass block (carrier Clear Glass 26) (v0.1.171) |
| 800 | rippled_glass_pane | Rippled Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 801 | frosted_glass_pane | Frosted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 802 | crown_glass_pane | Crown Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 803 | diamond_leaded_glass_pane | Diamond-Leaded Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 804 | reinforced_glass_pane | Reinforced Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 805 | old_glass_pane | Old Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 806 | bone_white_tinted_glass_pane | Bone White Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 807 | mist_grey_tinted_glass_pane | Mist Grey Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 808 | slate_grey_tinted_glass_pane | Slate Grey Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 809 | peat_black_tinted_glass_pane | Peat Black Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 810 | bog_brown_tinted_glass_pane | Bog Brown Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 811 | rowan_red_tinted_glass_pane | Rowan Red Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 812 | amber_tinted_glass_pane | Amber Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 813 | gorse_yellow_tinted_glass_pane | Gorse Yellow Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 814 | bracken_green_tinted_glass_pane | Bracken Green Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 815 | pine_green_tinted_glass_pane | Pine Green Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 816 | loch_teal_tinted_glass_pane | Loch Teal Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 817 | sky_blue_tinted_glass_pane | Sky Blue Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 818 | lapis_blue_tinted_glass_pane | Lapis Blue Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 819 | heather_purple_tinted_glass_pane | Heather Purple Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 820 | thistle_magenta_tinted_glass_pane | Thistle Magenta Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 821 | bell_pink_tinted_glass_pane | Bell Pink Tinted Glass Pane | flattened pane (carrier Clear Glass Pane 69) (v0.1.171) |
| 822 | rippled_glass_slab | Rippled Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 823 | frosted_glass_slab | Frosted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 824 | crown_glass_slab | Crown Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 825 | diamond_leaded_glass_slab | Diamond-Leaded Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 826 | reinforced_glass_slab | Reinforced Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 827 | old_glass_slab | Old Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 828 | bone_white_tinted_glass_slab | Bone White Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 829 | mist_grey_tinted_glass_slab | Mist Grey Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 830 | slate_grey_tinted_glass_slab | Slate Grey Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 831 | peat_black_tinted_glass_slab | Peat Black Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 832 | bog_brown_tinted_glass_slab | Bog Brown Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 833 | rowan_red_tinted_glass_slab | Rowan Red Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 834 | amber_tinted_glass_slab | Amber Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 835 | gorse_yellow_tinted_glass_slab | Gorse Yellow Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 836 | bracken_green_tinted_glass_slab | Bracken Green Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 837 | pine_green_tinted_glass_slab | Pine Green Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 838 | loch_teal_tinted_glass_slab | Loch Teal Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 839 | sky_blue_tinted_glass_slab | Sky Blue Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 840 | lapis_blue_tinted_glass_slab | Lapis Blue Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 841 | heather_purple_tinted_glass_slab | Heather Purple Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 842 | thistle_magenta_tinted_glass_slab | Thistle Magenta Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 843 | bell_pink_tinted_glass_slab | Bell Pink Tinted Glass Slab | flattened slab (carrier Cobblestone Slab 179; digs and sounds like glass) (v0.1.171) |
| 844 | wrought_iron_bars | Wrought Iron Bars | flattened bars (carrier Iron Grate 44) (v0.1.171) |
| 845 | copper_bars | Copper Bars | flattened copper bars, weathering stage 0 (carrier 44) (v0.1.171) |
| 846 | tarnished_copper_bars | Tarnished Copper Bars | flattened copper bars, weathering stage 1 (carrier 44) (v0.1.171) |
| 847 | weathered_copper_bars | Weathered Copper Bars | flattened copper bars, weathering stage 2 (carrier 44) (v0.1.171) |
| 848 | verdigris_copper_bars | Verdigris Copper Bars | flattened copper bars, weathering stage 3 (carrier 44) (v0.1.171) |
| 849 | waxed_copper_bars | Waxed Copper Bars | flattened waxed copper bars, stage 0 (carrier 44) (v0.1.171) |
| 850 | waxed_tarnished_copper_bars | Waxed Tarnished Copper Bars | flattened waxed copper bars, stage 1 (carrier 44) (v0.1.171) |
| 851 | waxed_weathered_copper_bars | Waxed Weathered Copper Bars | flattened waxed copper bars, stage 2 (carrier 44) (v0.1.171) |
| 852 | waxed_verdigris_copper_bars | Waxed Verdigris Copper Bars | flattened waxed copper bars, stage 3 (carrier 44) (v0.1.171) |
| 853 | copper_block | Block Of Copper | flattened copper, stage 0 (carrier Smooth Stone 25) (v0.1.172) |
| 854 | tarnished_copper_block | Tarnished Block Of Copper | flattened copper, stage 1 (carrier Smooth Stone 25) (v0.1.172) |
| 855 | weathered_copper_block | Weathered Block Of Copper | flattened copper, stage 2 (carrier Smooth Stone 25) (v0.1.172) |
| 856 | verdigris_copper_block | Verdigris Block Of Copper | flattened copper, stage 3 (carrier Smooth Stone 25) (v0.1.172) |
| 857 | waxed_copper_block | Waxed Block Of Copper | flattened copper, stage 0, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 858 | waxed_tarnished_copper_block | Waxed Tarnished Block Of Copper | flattened copper, stage 1, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 859 | waxed_weathered_copper_block | Waxed Weathered Block Of Copper | flattened copper, stage 2, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 860 | waxed_verdigris_copper_block | Waxed Verdigris Block Of Copper | flattened copper, stage 3, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 861 | cut_copper | Cut Copper | flattened copper, stage 0 (carrier Smooth Stone 25) (v0.1.172) |
| 862 | tarnished_cut_copper | Tarnished Cut Copper | flattened copper, stage 1 (carrier Smooth Stone 25) (v0.1.172) |
| 863 | weathered_cut_copper | Weathered Cut Copper | flattened copper, stage 2 (carrier Smooth Stone 25) (v0.1.172) |
| 864 | verdigris_cut_copper | Verdigris Cut Copper | flattened copper, stage 3 (carrier Smooth Stone 25) (v0.1.172) |
| 865 | waxed_cut_copper | Waxed Cut Copper | flattened copper, stage 0, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 866 | waxed_tarnished_cut_copper | Waxed Tarnished Cut Copper | flattened copper, stage 1, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 867 | waxed_weathered_cut_copper | Waxed Weathered Cut Copper | flattened copper, stage 2, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 868 | waxed_verdigris_cut_copper | Waxed Verdigris Cut Copper | flattened copper, stage 3, waxed (carrier Smooth Stone 25) (v0.1.172) |
| 869 | copper_glass | Copper Glass | flattened copper, stage 0 (carrier Clear Glass 26) (v0.1.172) |
| 870 | tarnished_copper_glass | Tarnished Copper Glass | flattened copper, stage 1 (carrier Clear Glass 26) (v0.1.172) |
| 871 | weathered_copper_glass | Weathered Copper Glass | flattened copper, stage 2 (carrier Clear Glass 26) (v0.1.172) |
| 872 | verdigris_copper_glass | Verdigris Copper Glass | flattened copper, stage 3 (carrier Clear Glass 26) (v0.1.172) |
| 873 | waxed_copper_glass | Waxed Copper Glass | flattened copper, stage 0, waxed (carrier Clear Glass 26) (v0.1.172) |
| 874 | waxed_tarnished_copper_glass | Waxed Tarnished Copper Glass | flattened copper, stage 1, waxed (carrier Clear Glass 26) (v0.1.172) |
| 875 | waxed_weathered_copper_glass | Waxed Weathered Copper Glass | flattened copper, stage 2, waxed (carrier Clear Glass 26) (v0.1.172) |
| 876 | waxed_verdigris_copper_glass | Waxed Verdigris Copper Glass | flattened copper, stage 3, waxed (carrier Clear Glass 26) (v0.1.172) |
| 877 | copper_glass_pane | Copper Glass Pane | flattened copper, stage 0 (carrier Clear Glass Pane 69) (v0.1.172) |
| 878 | tarnished_copper_glass_pane | Tarnished Copper Glass Pane | flattened copper, stage 1 (carrier Clear Glass Pane 69) (v0.1.172) |
| 879 | weathered_copper_glass_pane | Weathered Copper Glass Pane | flattened copper, stage 2 (carrier Clear Glass Pane 69) (v0.1.172) |
| 880 | verdigris_copper_glass_pane | Verdigris Copper Glass Pane | flattened copper, stage 3 (carrier Clear Glass Pane 69) (v0.1.172) |
| 881 | waxed_copper_glass_pane | Waxed Copper Glass Pane | flattened copper, stage 0, waxed (carrier Clear Glass Pane 69) (v0.1.172) |
| 882 | waxed_tarnished_copper_glass_pane | Waxed Tarnished Copper Glass Pane | flattened copper, stage 1, waxed (carrier Clear Glass Pane 69) (v0.1.172) |
| 883 | waxed_weathered_copper_glass_pane | Waxed Weathered Copper Glass Pane | flattened copper, stage 2, waxed (carrier Clear Glass Pane 69) (v0.1.172) |
| 884 | waxed_verdigris_copper_glass_pane | Waxed Verdigris Copper Glass Pane | flattened copper, stage 3, waxed (carrier Clear Glass Pane 69) (v0.1.172) |
| 885 | copper_door | Copper Door | flattened copper, stage 0 (carrier Heavy Slate Door 242) (v0.1.172) |
| 886 | tarnished_copper_door | Tarnished Copper Door | flattened copper, stage 1 (carrier Heavy Slate Door 242) (v0.1.172) |
| 887 | weathered_copper_door | Weathered Copper Door | flattened copper, stage 2 (carrier Heavy Slate Door 242) (v0.1.172) |
| 888 | verdigris_copper_door | Verdigris Copper Door | flattened copper, stage 3 (carrier Heavy Slate Door 242) (v0.1.172) |
| 889 | waxed_copper_door | Waxed Copper Door | flattened copper, stage 0, waxed (carrier Heavy Slate Door 242) (v0.1.172) |
| 890 | waxed_tarnished_copper_door | Waxed Tarnished Copper Door | flattened copper, stage 1, waxed (carrier Heavy Slate Door 242) (v0.1.172) |
| 891 | waxed_weathered_copper_door | Waxed Weathered Copper Door | flattened copper, stage 2, waxed (carrier Heavy Slate Door 242) (v0.1.172) |
| 892 | waxed_verdigris_copper_door | Waxed Verdigris Copper Door | flattened copper, stage 3, waxed (carrier Heavy Slate Door 242) (v0.1.172) |
| 893 | copper_trapdoor | Copper Trapdoor | flattened copper, stage 0 (carrier Trapdoor 243) (v0.1.172) |
| 894 | tarnished_copper_trapdoor | Tarnished Copper Trapdoor | flattened copper, stage 1 (carrier Trapdoor 243) (v0.1.172) |
| 895 | weathered_copper_trapdoor | Weathered Copper Trapdoor | flattened copper, stage 2 (carrier Trapdoor 243) (v0.1.172) |
| 896 | verdigris_copper_trapdoor | Verdigris Copper Trapdoor | flattened copper, stage 3 (carrier Trapdoor 243) (v0.1.172) |
| 897 | waxed_copper_trapdoor | Waxed Copper Trapdoor | flattened copper, stage 0, waxed (carrier Trapdoor 243) (v0.1.172) |
| 898 | waxed_tarnished_copper_trapdoor | Waxed Tarnished Copper Trapdoor | flattened copper, stage 1, waxed (carrier Trapdoor 243) (v0.1.172) |
| 899 | waxed_weathered_copper_trapdoor | Waxed Weathered Copper Trapdoor | flattened copper, stage 2, waxed (carrier Trapdoor 243) (v0.1.172) |
| 900 | waxed_verdigris_copper_trapdoor | Waxed Verdigris Copper Trapdoor | flattened copper, stage 3, waxed (carrier Trapdoor 243) (v0.1.172) |
| 901 | rose_gold_bars | Rose-Gold Bars | flattened bars (carrier Iron Grate 44) (v0.1.172) |
| 902 | heartsteel_bars | Heartsteel Bars | flattened bars (carrier Iron Grate 44) (v0.1.172) |
| 903 | voidsilver_bars | Voidsilver Bars | flattened bars (carrier Iron Grate 44) (v0.1.172) |
| 904 | rusted_iron_bars | Rusted Iron Bars | flattened bars (carrier Iron Grate 44) (v0.1.172) |
| 905 | timber_glass_door | Timber Glass Door | flattened glass door (carrier Heavy Slate Door 242) (v0.1.172) |
| 906 | leaded_glass_door | Leaded Glass Door | flattened glass door (carrier Heavy Slate Door 242) (v0.1.172) |
| 907 | iron_glass_door | Iron Glass Door | flattened glass door (carrier Heavy Slate Door 242) (v0.1.172) |
| 908 | timber_glass_trapdoor | Timber Glass Trapdoor | flattened glass trapdoor (carrier Trapdoor 243) (v0.1.172) |
| 909 | iron_glass_trapdoor | Iron Glass Trapdoor | flattened glass trapdoor (carrier Trapdoor 243) (v0.1.172) |
| 910 | smokehouse | Smokehouse | flattened block (carrier Timber Planks 10) (v0.1.177) |
| 911 | bloomery | Bloomery | flattened block (carrier Smooth Stone) (v0.1.177) |
| 912 | bog_iron | Bog Iron | item (v0.1.177) |
| 913 | iron_bloom | Iron Bloom | item (v0.1.177) |
| 914 | smoked_mutton | Smoked Mutton | food (v0.1.177) |
| 915 | smoked_beef | Smoked Beef | food (v0.1.177) |
| 916 | smoked_venison | Smoked Venison | food (v0.1.177) |
| 917 | smoked_poultry | Smoked Poultry | food (v0.1.177) |
| 918 | smoked_salmon | Smoked Salmon | food (v0.1.177) |
| 919 | smoked_fish | Smoked Fish | food (v0.1.177) |
| 920 | scots_pine_log | Scots Pine Log | flattened log, lies along its axis (carrier Timber Log 4) (v0.1.178) |
| 921 | scots_pine_planks | Scots Pine Planks | flattened planks (carrier Timber Planks 10), works as timber planks (v0.1.178) |
| 922 | scots_pine_needles | Scots Pine Needles | flattened leaves, own colours (carrier Valley Leaves 5) (v0.1.178) |
| 923 | scots_pine_sapling | Scots Pine Sapling | flattened sapling, a crossed sprite (carrier Valley Sapling 23) (v0.1.178) |
| 924 | rowan_log | Rowan Log | flattened log, lies along its axis (carrier Timber Log 4) (v0.1.178) |
| 925 | rowan_planks | Rowan Planks | flattened planks (carrier Timber Planks 10), works as timber planks (v0.1.178) |
| 926 | rowan_leaves | Rowan Leaves | flattened leaves, own colours (carrier Valley Leaves 5) (v0.1.178) |
| 927 | rowan_sapling | Rowan Sapling | flattened sapling, a crossed sprite (carrier Valley Sapling 23) (v0.1.178) |
| 928 | alder_log | Alder Log | flattened log, lies along its axis (carrier Timber Log 4) (v0.1.178) |
| 929 | alder_planks | Alder Planks | flattened planks (carrier Timber Planks 10), works as timber planks (v0.1.178) |
| 930 | alder_leaves | Alder Leaves | flattened leaves, own colours (carrier Valley Leaves 5) (v0.1.178) |
| 931 | alder_sapling | Alder Sapling | flattened sapling, a crossed sprite (carrier Valley Sapling 23) (v0.1.178) |
| 932 | rowan_berries | Rowan Berries | food (v0.1.178) |
| 933 | stonecrust_log | Stonecrust Log | flattened log, lies along its axis (carrier Timber Log 4) (v0.1.178) |
| 934 | white_wool | White Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 935 | orange_wool | Orange Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 936 | magenta_wool | Magenta Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 937 | light_blue_wool | Light Blue Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 938 | yellow_wool | Yellow Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 939 | lime_wool | Lime Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 940 | pink_wool | Pink Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 941 | grey_wool | Grey Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 942 | light_grey_wool | Light Grey Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 943 | cyan_wool | Cyan Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 944 | purple_wool | Purple Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 945 | blue_wool | Blue Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 946 | brown_wool | Brown Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 947 | green_wool | Green Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 948 | red_wool | Red Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 949 | black_wool | Black Wool | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 950 | cream_fleece | Cream Fleece | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 951 | fawn_fleece | Fawn Fleece | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 952 | moorit_fleece | Moorit Fleece | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 953 | hebridean_grey_fleece | Hebridean Grey Fleece | flattened wool cube (carrier Heather Wool 30) (v0.1.179) |
| 954 | white_carpet | White Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 955 | orange_carpet | Orange Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 956 | magenta_carpet | Magenta Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 957 | light_blue_carpet | Light Blue Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 958 | yellow_carpet | Yellow Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 959 | lime_carpet | Lime Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 960 | pink_carpet | Pink Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 961 | grey_carpet | Grey Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 962 | light_grey_carpet | Light Grey Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 963 | cyan_carpet | Cyan Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 964 | purple_carpet | Purple Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 965 | blue_carpet | Blue Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 966 | brown_carpet | Brown Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 967 | green_carpet | Green Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 968 | red_carpet | Red Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 969 | black_carpet | Black Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 970 | cream_fleece_carpet | Cream Fleece Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 971 | fawn_fleece_carpet | Fawn Fleece Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 972 | moorit_fleece_carpet | Moorit Fleece Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 973 | hebridean_grey_fleece_carpet | Hebridean Grey Fleece Carpet | flattened carpet, 1/16 thick (carrier Lily Pad 230) (v0.1.179) |
| 974 | marshintine_tartan | Marshintine Tartan | flattened tartan cube (v0.1.179) |
| 975 | old_valley_hunting_tartan | Old Valley Hunting Tartan | flattened tartan cube (v0.1.179) |
| 976 | heather_dress_tartan | Heather Dress Tartan | flattened tartan cube (v0.1.179) |
| 977 | lopan_isles_tartan | Lopan Isles Tartan | flattened tartan cube (v0.1.179) |
| 978 | peat_moss_tartan | Peat Moss Tartan | flattened tartan cube (v0.1.179) |
| 979 | rowan_tartan | Rowan Tartan | flattened tartan cube (v0.1.179) |
| 980 | marshintine_tartan_carpet | Marshintine Tartan Carpet | flattened carpet (v0.1.179) |
| 981 | old_valley_hunting_tartan_carpet | Old Valley Hunting Tartan Carpet | flattened carpet (v0.1.179) |
| 982 | heather_dress_tartan_carpet | Heather Dress Tartan Carpet | flattened carpet (v0.1.179) |
| 983 | lopan_isles_tartan_carpet | Lopan Isles Tartan Carpet | flattened carpet (v0.1.179) |
| 984 | peat_moss_tartan_carpet | Peat Moss Tartan Carpet | flattened carpet (v0.1.179) |
| 985 | rowan_tartan_carpet | Rowan Tartan Carpet | flattened carpet (v0.1.179) |
| 986 | white_harling | White Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 987 | ochre_harling | Ochre Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 988 | castle_pink_harling | Castle Pink Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 989 | duck_egg_harling | Duck Egg Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 990 | sage_harling | Sage Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 991 | heather_harling | Heather Harling | flattened harling cube (carrier stone host) (v0.1.179) |
| 992 | white_paint_pot | White Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 993 | ochre_paint_pot | Ochre Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 994 | castle_pink_paint_pot | Castle Pink Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 995 | duck_egg_paint_pot | Duck Egg Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 996 | sage_paint_pot | Sage Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 997 | heather_paint_pot | Heather Paint Pot | item, 24 uses, then a bowl (v0.1.179) |
| 998 | unfired_pot | Unfired Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 999 | unfired_jug | Unfired Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1000 | unfired_urn | Unfired Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1001 | unfired_flower_pot | Unfired Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1002 | terracotta_pot | Terracotta Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1003 | terracotta_jug | Terracotta Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1004 | terracotta_urn | Terracotta Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1005 | terracotta_flower_pot | Terracotta Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1006 | celadon_pot | Celadon Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1007 | cobalt_pot | Cobalt Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1008 | oxblood_pot | Oxblood Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1009 | honey_pot | Honey Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1010 | tenmoku_pot | Tenmoku Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1011 | ash_white_pot | Ash White Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1012 | heather_pot | Heather Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1013 | sea_green_pot | Sea Green Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1014 | celadon_jug | Celadon Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1015 | cobalt_jug | Cobalt Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1016 | oxblood_jug | Oxblood Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1017 | honey_jug | Honey Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1018 | tenmoku_jug | Tenmoku Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1019 | ash_white_jug | Ash White Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1020 | heather_jug | Heather Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1021 | sea_green_jug | Sea Green Jug | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1022 | celadon_urn | Celadon Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1023 | cobalt_urn | Cobalt Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1024 | oxblood_urn | Oxblood Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1025 | honey_urn | Honey Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1026 | tenmoku_urn | Tenmoku Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1027 | ash_white_urn | Ash White Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1028 | heather_urn | Heather Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1029 | sea_green_urn | Sea Green Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1030 | celadon_flower_pot | Celadon Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1031 | cobalt_flower_pot | Cobalt Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1032 | oxblood_flower_pot | Oxblood Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1033 | honey_flower_pot | Honey Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1034 | tenmoku_flower_pot | Tenmoku Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1035 | ash_white_flower_pot | Ash White Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1036 | heather_flower_pot | Heather Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1037 | sea_green_flower_pot | Sea Green Flower Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1038 | unfired_knotwork_pot | Unfired Knotwork Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1039 | unfired_spiral_pot | Unfired Spiral Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1040 | unfired_beast_pot | Unfired Beast Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1041 | unfired_stag_pot | Unfired Stag Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1042 | unfired_salmon_pot | Unfired Salmon Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1043 | unfired_knotwork_urn | Unfired Knotwork Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1044 | unfired_spiral_urn | Unfired Spiral Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1045 | unfired_beast_urn | Unfired Beast Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1046 | unfired_stag_urn | Unfired Stag Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1047 | unfired_salmon_urn | Unfired Salmon Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1048 | knotwork_pot | Knotwork Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1049 | spiral_pot | Spiral Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1050 | beast_pot | Beast Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1051 | stag_pot | Stag Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1052 | salmon_pot | Salmon Pot | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1053 | knotwork_urn | Knotwork Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1054 | spiral_urn | Spiral Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1055 | beast_urn | Beast Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1056 | stag_urn | Stag Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1057 | salmon_urn | Salmon Urn | flattened pottery model (carrier Highland Bricks 195; meta bits 0..1 facing, bit 2 planted) (v0.1.180) |
| 1058 | potters_knife | Potter'S Knife | item, 64 uses (v0.1.180) |
| 1059 | sea_shale | Sea Shale | flattened block (v0.1.181) |
| 1060 | sea_shale_glass | Sea Shale Glass | flattened block (v0.1.181) |
| 1061 | sea_salt | Sea Salt | item (v0.1.181) |
| 1062 | the_press | The Press | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1063 | glass_jar | Glass Jar | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1064 | sea_shale_bottle | Sea Shale Bottle | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1065 | sea_shale_jar | Sea Shale Jar | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1066 | unfired_clay_bottle | Unfired Clay Bottle | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1067 | stoneware_bottle | Stoneware Bottle | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1068 | unfired_crock | Unfired Crock | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1069 | pickling_crock | Pickling Crock | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2 press jar mode / jar holds something, 3 pickled, 4 redraw) (v0.1.181) |
| 1070 | pickled_highland_apple | Pickled Highland Apple | pickled food, item (v0.1.181) |
| 1071 | pickled_baked_apple | Pickled Baked Apple | pickled food, item (v0.1.181) |
| 1072 | pickled_loch_trout | Pickled Loch Trout | pickled food, item (v0.1.181) |
| 1073 | pickled_highland_roast | Pickled Highland Roast | pickled food, item (v0.1.181) |
| 1074 | pickled_sweet_roseberries | Pickled Sweet Roseberries | pickled food, item (v0.1.181) |
| 1075 | pickled_bread | Pickled Barley Bread | pickled food, item (v0.1.181) |
| 1076 | pickled_berry_pie | Pickled Highland Berry Pie | pickled food, item (v0.1.181) |
| 1077 | pickled_berry_stew | Pickled Roseberry Stew | pickled food, item (v0.1.181) |
| 1078 | pickled_raw_mutton | Pickled Raw Mutton | pickled food, item (v0.1.181) |
| 1079 | pickled_raw_beef | Pickled Raw Beef | pickled food, item (v0.1.181) |
| 1080 | pickled_highland_porridge | Pickled Highland Porridge | pickled food, item (v0.1.181) |
| 1081 | pickled_roast_mutton | Pickled Roast Mutton | pickled food, item (v0.1.181) |
| 1082 | pickled_roast_beef | Pickled Roast Beef | pickled food, item (v0.1.181) |
| 1083 | pickled_raw_poultry | Pickled Raw Poultry | pickled food, item (v0.1.181) |
| 1084 | pickled_roast_poultry | Pickled Roast Poultry | pickled food, item (v0.1.181) |
| 1085 | pickled_cooked_trout | Pickled Cooked Trout | pickled food, item (v0.1.181) |
| 1086 | pickled_fried_egg | Pickled Fried Egg | pickled food, item (v0.1.181) |
| 1087 | pickled_raw_venison | Pickled Raw Venison | pickled food, item (v0.1.181) |
| 1088 | pickled_roast_venison | Pickled Roast Venison | pickled food, item (v0.1.181) |
| 1089 | pickled_cured_flesh | Pickled Cured Flesh | pickled food, item (v0.1.181) |
| 1090 | pickled_cullen_skink | Pickled Cullen Skink | pickled food, item (v0.1.181) |
| 1091 | pickled_stovies | Pickled Stovies | pickled food, item (v0.1.181) |
| 1092 | pickled_scotch_broth | Pickled Scotch Broth | pickled food, item (v0.1.181) |
| 1093 | pickled_cranachan | Pickled Cranachan | pickled food, item (v0.1.181) |
| 1094 | pickled_pumpkin_pie | Pickled Pumpkin Pie | pickled food, item (v0.1.181) |
| 1095 | pickled_neep | Pickled Neep | pickled food, item (v0.1.181) |
| 1096 | pickled_tattie | Pickled Tattie | pickled food, item (v0.1.181) |
| 1097 | pickled_baked_tattie | Pickled Baked Tattie | pickled food, item (v0.1.181) |
| 1098 | pickled_clapshot | Pickled Clapshot | pickled food, item (v0.1.181) |
| 1099 | pickled_rootheart | Pickled Rootheart | pickled food, item (v0.1.181) |
| 1100 | pickled_bloomer_bread | Pickled Bloomer Bread | pickled food, item (v0.1.181) |
| 1101 | pickled_sky_carrot | Pickled Sky Carrot | pickled food, item (v0.1.181) |
| 1102 | pickled_golden_carrot | Pickled Golden Carrot | pickled food, item (v0.1.181) |
| 1103 | pickled_melon_slice | Pickled Melon Slice | pickled food, item (v0.1.181) |
| 1104 | pickled_glow_berries | Pickled Glow Berries | pickled food, item (v0.1.181) |
| 1105 | pickled_salmon | Pickled Atlantic Salmon | pickled food, item (v0.1.181) |
| 1106 | pickled_cooked_salmon | Pickled Cooked Salmon | pickled food, item (v0.1.181) |
| 1107 | pickled_pike | Pickled Loch Pike | pickled food, item (v0.1.181) |
| 1108 | pickled_cooked_pike | Pickled Cooked Pike | pickled food, item (v0.1.181) |
| 1109 | pickled_arctic_char | Pickled Arctic Char | pickled food, item (v0.1.181) |
| 1110 | pickled_cooked_arctic_char | Pickled Cooked Char | pickled food, item (v0.1.181) |
| 1111 | pickled_herring | Pickled Herring | pickled food, item (v0.1.181) |
| 1112 | pickled_kipper | Pickled Kipper | pickled food, item (v0.1.181) |
| 1113 | pickled_mackerel | Pickled Mackerel | pickled food, item (v0.1.181) |
| 1114 | pickled_cooked_mackerel | Pickled Cooked Mackerel | pickled food, item (v0.1.181) |
| 1115 | pickled_lopan_crab | Pickled Lopan Crab | pickled food, item (v0.1.181) |
| 1116 | pickled_dressed_crab | Pickled Dressed Crab | pickled food, item (v0.1.181) |
| 1117 | pickled_skyfin | Pickled Skyfin | pickled food, item (v0.1.181) |
| 1118 | pickled_cooked_skyfin | Pickled Cooked Skyfin | pickled food, item (v0.1.181) |
| 1119 | pickled_cloud_carp | Pickled Cloud Carp | pickled food, item (v0.1.181) |
| 1120 | pickled_cooked_cloud_carp | Pickled Cooked Cloud Carp | pickled food, item (v0.1.181) |
| 1121 | pickled_gloomfish | Pickled Gloomfish | pickled food, item (v0.1.181) |
| 1122 | pickled_cooked_gloomfish | Pickled Cooked Gloomfish | pickled food, item (v0.1.181) |
| 1123 | pickled_voidling_eel | Pickled Voidling Eel | pickled food, item (v0.1.181) |
| 1124 | pickled_smoked_eel | Pickled Smoked Eel | pickled food, item (v0.1.181) |
| 1125 | pickled_mistfish | Pickled Mistfish | pickled food, item (v0.1.181) |
| 1126 | pickled_cooked_mistfish | Pickled Cooked Mistfish | pickled food, item (v0.1.181) |
| 1127 | pickled_smoked_mutton | Pickled Smoked Mutton | pickled food, item (v0.1.181) |
| 1128 | pickled_smoked_beef | Pickled Smoked Beef | pickled food, item (v0.1.181) |
| 1129 | pickled_smoked_venison | Pickled Smoked Venison | pickled food, item (v0.1.181) |
| 1130 | pickled_smoked_poultry | Pickled Smoked Poultry | pickled food, item (v0.1.181) |
| 1131 | pickled_smoked_salmon | Pickled Smoked Salmon | pickled food, item (v0.1.181) |
| 1132 | pickled_smoked_fish | Pickled Smoked Fish | pickled food, item (v0.1.181) |
| 1133 | pickled_rowan_berries | Pickled Rowan Berries | pickled food, item (v0.1.181) |
| 1134 | pickled_egg | Pickled Egg | pickled food, item (v0.1.181) |
| 1135 | pickled_samphire | Pickled Samphire | pickled food, item (v0.1.181) |
| 1136 | drying_rack | Drying Rack | flattened model (carrier Highland Bricks 195; meta bits 0..1 facing, 2..7 what hangs) (v0.1.182) |
| 1137 | raw_hide | Raw Hide | item (v0.1.182) |
| 1138 | monster_flesh | Monster Flesh | food, item (v0.1.182) |
| 1139 | beef_jerky | Beef Jerky | food, item (v0.1.182) |
| 1140 | mutton_jerky | Mutton Jerky | food, item (v0.1.182) |
| 1141 | venison_jerky | Venison Jerky | food, item (v0.1.182) |
| 1142 | poultry_jerky | Poultry Jerky | food, item (v0.1.182) |
| 1143 | dried_salmon | Dried Salmon | food, item (v0.1.182) |
| 1144 | stockfish | Stockfish | food, item (v0.1.182) |
| 1145 | monster_jerky | Monster Jerky | food, item (v0.1.182) |
| 1146 | pickled_monster_flesh | Pickled Monster Flesh | food, item (v0.1.182) |
| 1147 | pickled_beef_jerky | Pickled Beef Jerky | food, item (v0.1.182) |
| 1148 | pickled_mutton_jerky | Pickled Mutton Jerky | food, item (v0.1.182) |
| 1149 | pickled_venison_jerky | Pickled Venison Jerky | food, item (v0.1.182) |
| 1150 | pickled_poultry_jerky | Pickled Poultry Jerky | food, item (v0.1.182) |
| 1151 | pickled_dried_salmon | Pickled Dried Salmon | food, item (v0.1.182) |
| 1152 | pickled_stockfish | Pickled Stockfish | food, item (v0.1.182) |
| 1153 | pickled_monster_jerky | Pickled Monster Jerky | food, item (v0.1.182) |
| 1154 | misty_veil_tartan | Misty Veil Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1155 | hollow_cathedral_tartan | Hollow Cathedral Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1156 | sea_shale_tartan | Sea Shale Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1157 | gorse_tartan | Gorse Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1158 | bluebell_wood_tartan | Bluebell Wood Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1159 | storm_sentinel_tartan | Storm Sentinel Tartan | flattened tartan cube, woven at the Loom (carrier Heather Wool 30) (v0.1.183) |
| 1160 | misty_veil_tartan_carpet | Misty Veil Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1161 | hollow_cathedral_tartan_carpet | Hollow Cathedral Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1162 | sea_shale_tartan_carpet | Sea Shale Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1163 | gorse_tartan_carpet | Gorse Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1164 | bluebell_wood_tartan_carpet | Bluebell Wood Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1165 | storm_sentinel_tartan_carpet | Storm Sentinel Tartan Carpet | flattened carpet (carrier Lily Pad 230) (v0.1.183) |
| 1166 | oat_crop_0 | Oats (Sprouting) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1167 | oat_crop_1 | Oats (Young) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1168 | oat_crop_2 | Oats (Grown) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1169 | oat_crop_3 | Oats (Ripe) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1170 | kail_crop_0 | Kail (Sprouting) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1171 | kail_crop_1 | Kail (Young) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1172 | kail_crop_2 | Kail (Grown) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1173 | kail_crop_3 | Kail (Ripe) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1174 | leek_crop_0 | Leeks (Sprouting) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1175 | leek_crop_1 | Leeks (Young) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1176 | leek_crop_2 | Leeks (Grown) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1177 | leek_crop_3 | Leeks (Ripe) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1178 | glowbell_crop_0 | Glowbells (Sprouting) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1179 | glowbell_crop_1 | Glowbells (Young) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1180 | glowbell_crop_2 | Glowbells (Grown) | flattened crop (# shape, carrier Wild Rose 9) (v0.1.185) |
| 1181 | glowbell_crop_3 | Glowbells (Ripe) | flattened crop (# shape, carrier Glowing Cave Lichen 95, lit) (v0.1.185) |
| 1182 | oats | Oats | item (v0.1.185) |
| 1183 | kail_seeds | Kail Seeds | item (v0.1.185) |
| 1184 | kail | Kail | item (v0.1.185) |
| 1185 | leek | Leek | item (v0.1.185) |
| 1186 | glowbell_bulb | Glowbell Bulb | item (v0.1.185) |
| 1187 | glowbell | Glowbell | item (v0.1.185) |
| 1188 | cooking_pot | Cooking Pot | flattened model (carrier Highland Bricks 195) (v0.1.185) |
| 1189 | earthenware_plate | Earthenware Plate | flattened model (carrier Highland Bricks 195) (v0.1.185) |
| 1190 | kail_broth | Kail Broth | item (v0.1.185) |
| 1191 | cock_a_leekie | Cock-A-Leekie | item (v0.1.185) |
| 1192 | neep_bree | Neep Bree | item (v0.1.185) |
| 1193 | tattie_soup | Tattie Soup | item (v0.1.185) |
| 1194 | skirlie | Skirlie | item (v0.1.185) |
| 1195 | glowbell_broth | Glowbell Broth | item (v0.1.185) |
| 1196 | kail_brose | Kail Brose | item (v0.1.185) |
| 1197 | haggis | Haggis | item (v0.1.185) |
| 1198 | oatcakes | Oatcakes | item (v0.1.185) |
| 1199 | glowbell_tart | Glowbell Tart | item (v0.1.185) |
| 1200 | pickled_kail | Pickled Kail | pickled food (MarshintineBottles.FOODS_C) (v0.1.185) |
| 1201 | pickled_leek | Pickled Leek | pickled food (MarshintineBottles.FOODS_C) (v0.1.185) |
| 1202 | pickled_glowbell | Pickled Glowbell | pickled food (MarshintineBottles.FOODS_C) (v0.1.185) |
| 1203 | pickled_haggis | Pickled Haggis | pickled food (MarshintineBottles.FOODS_C) (v0.1.185) |
| 1204 | pickled_oatcakes | Pickled Oatcakes | pickled food (MarshintineBottles.FOODS_C) (v0.1.185) |
| 1205 | copper_kettle | Copper Kettle | flattened model (carrier Highland Bricks 195), brews tea (MarshintineCozy) (v0.1.188) |
| 1206 | teacup | Teacup | item (v0.1.188) |
| 1207 | heather_tea | Heather Tea | drink (v0.1.188) |
| 1208 | roseberry_tea | Roseberry Tea | drink (v0.1.188) |
| 1209 | honey_tea | Honey Tea | drink (v0.1.188) |
| 1210 | apple_tea | Apple Tea | drink (v0.1.188) |
| 1211 | glowbell_tea | Glowbell Tea | drink (v0.1.188) |
| 1212 | croft_stove | Croft Stove | flattened model (carrier Stone Brick Lamp 58, light 15), heat source (v0.1.188) |
| 1213 | croft_chair | Croft Chair | flattened model (MarshintineHome) (v0.1.191) |
| 1214 | milking_stool | Milking Stool | flattened model (MarshintineHome) (v0.1.191) |
| 1215 | croft_table | Croft Table | flattened model (MarshintineHome) (v0.1.191) |
| 1216 | wall_shelf | Wall Shelf | flattened model (MarshintineHome) (v0.1.191) |
| 1217 | stone_fireplace | Stone Fireplace | flattened model (MarshintineHome) (v0.1.191) |
| 1218 | window_box | Window Box | flattened model (MarshintineHome) (v0.1.191) |
| 1219 | bunting | Bunting | flattened model (MarshintineHome) (v0.1.191) |
| 1220 | braided_rug | Braided Rug | flattened model (MarshintineHome) (v0.1.191) |
| 1221 | iron_lantern | Iron Lantern | flattened model (MarshintineLanterns) (v0.1.195) |
| 1222 | copper_lantern | Copper Lantern | flattened model (MarshintineLanterns) (v0.1.195) |
| 1223 | iron_chain | Iron Chain | flattened model (MarshintineLanterns) (v0.1.195) |
| 1224 | copper_chain | Copper Chain | flattened model (MarshintineLanterns) (v0.1.195) |
| 1225 | command_core | Command Core | creative-only flattened model (MarshintineCommandCores) (v0.1.197) |
| 1226 | looping_core | Looping Core | creative-only flattened model (MarshintineCommandCores) (v0.1.197) |
| 1227 | linked_core | Linked Core | creative-only flattened model (MarshintineCommandCores) (v0.1.197) |
| 1228 | lead | Lead | rope coils + cobalt ingot (makes two); leads any creature but a boss, hitches to fences (MarshintineLeads) (v0.1.201) |
| 1229 | saddle | Saddle | leather round a cobalt ingot; saddles a won-over garron for riding (MarshintineLeads) (v0.1.201) |
| 1230 | leather_garron_armour | Leather Garron Armour | leather in a garron's shape; turns a quarter of each blow (MarshintineLeads) (v0.1.202) |
| 1231 | cobalt_garron_armour | Cobalt Garron Armour | cobalt ingots in a garron's shape; turns nearly half (MarshintineLeads) (v0.1.202) |
| 1232 | astral_garron_armour | Astral Garron Armour | astral alloy in a garron's shape; turns two thirds (MarshintineLeads) (v0.1.202) |
| 1233 | festoon_lights | Festoon Lights | a rose torch either side of a rope coil (makes two); string lights between fences, posts, walls and lanterns (MarshintineRopes) (v0.1.204) |
| 1234 | goat_horn | Goat Horn | shed now and then by feral goats, billies more often; a fallen goat may leave one (MarshintineGoats) (v0.1.210) |
| 1235 | drinking_horn | Drinking Horn | a goat horn and coo leather; filled at the crafting table (MarshintineGoats) (v0.1.210) |
| 1236 | filled_drinking_horn | Filled Drinking Horn | tag: low 4 bits contents (1 ale, 2 mead, 3 whisky, 4..9 the potions), next 2 drafts left (MarshintineGoats) (v0.1.210) |
| 1237 | byre_horn | Horn Of The Byre | a goat horn and Wheat; blown with use (MarshintineGoats.HORNS[0]) (v0.1.210) |
| 1238 | fold_horn | Horn Of The Fold | a goat horn and Heather Dye; blown with use (MarshintineGoats.HORNS[1]) (v0.1.210) |
| 1239 | henwife_horn | Hen-Wife'S Horn | a goat horn and an Egg; blown with use (MarshintineGoats.HORNS[2]) (v0.1.210) |
| 1240 | stalkers_horn | Stalker'S Horn | a goat horn and Raw Venison; blown with use (MarshintineGoats.HORNS[3]) (v0.1.210) |
| 1241 | selkie_call | Selkie Call | a goat horn and a Loch Trout; blown with use (MarshintineGoats.HORNS[4]) (v0.1.210) |
| 1242 | pack_horn | Pack Horn | a goat horn and a Bone; blown with use (MarshintineGoats.HORNS[5]) (v0.1.210) |
| 1243 | drovers_horn | Drover'S Horn | a goat horn and Iron Scraps; blown with use (MarshintineGoats.HORNS[6]) (v0.1.210) |
| 1244 | herd_horn | Herd Horn | a goat horn and a Rope Coil; blown with use (MarshintineGoats.HORNS[7]) (v0.1.210) |
| 1245 | racing_horn | Racing Horn | a goat horn and Sugar; blown with use (MarshintineGoats.HORNS[8]) (v0.1.210) |
| 1246 | lantern_horn | Lantern Horn | a goat horn and Glow Dust; blown with use (MarshintineGoats.HORNS[9]) (v0.1.210) |
| 1247 | selkie_horn | Selkie Horn | a goat horn and Jellyfish Biolume; blown with use (MarshintineGoats.HORNS[10]) (v0.1.210) |
| 1248 | frost_horn | Frost Horn | a goat horn and a Skeer Shard; blown with use (MarshintineGoats.HORNS[11]) (v0.1.210) |
| 1249 | healers_horn | Healer'S Horn | a goat horn and Sweet Roseberries; blown with use (MarshintineGoats.HORNS[12]) (v0.1.210) |
| 1250 | hearth_horn | Hearth Horn | a goat horn and Charcoal; blown with use (MarshintineGoats.HORNS[13]) (v0.1.210) |
| 1251 | war_horn | War Horn | a goat horn and Flint; blown with use (MarshintineGoats.HORNS[14]) (v0.1.210) |
| 1252 | thunder_horn | Thunder Horn | a goat horn and a Sulfur Crystal; blown with use (MarshintineGoats.HORNS[15]) (v0.1.210) |
| 1253 | starbell_horn | Starbell Horn | a goat horn and Glimmer Dust; blown with use (MarshintineGoats.HORNS[16]) (v0.1.210) |
| 1254 | puffin_whistle | Puffin Whistle | a goat horn and a Feather; blown with use (MarshintineGoats.HORNS[17]) (v0.1.210) |
| 1255 | fox_horn | Fox Horn | a goat horn and Rowan Berries; blown with use (MarshintineGoats.HORNS[18]) (v0.1.210) |
| 1256 | hare_horn | Hare Horn | a goat horn and Oats; blown with use (MarshintineGoats.HORNS[19]) (v0.1.210) |
| 1257 | squirrel_horn | Squirrel Horn | a goat horn and an Apple; blown with use (MarshintineGoats.HORNS[20]) (v0.1.210) |
| 1258 | shepherds_horn | Shepherd'S Horn | a goat horn and String; blown with use (MarshintineGoats.HORNS[21]) (v0.1.210) |
| 1259 | wood_horn | Wood Horn | a goat horn and a Moss Clump; blown with use (MarshintineGoats.HORNS[22]) (v0.1.210) |
| 1260 | crystal_horn | Crystal Horn | a goat horn and a Rose Crystal Shard; blown with use (MarshintineGoats.HORNS[23]) (v0.1.210) |
| 1261 | iron_horn | Iron Horn | a goat horn and a Cobalt Ingot; blown with use (MarshintineGoats.HORNS[24]) (v0.1.210) |
| 1262 | gold_horn | Gold Horn | a goat horn and a Rose Gold Ingot; blown with use (MarshintineGoats.HORNS[25]) (v0.1.210) |
| 1263 | antidote_horn | Antidote Horn | a goat horn and a Venom Gland; blown with use (MarshintineGoats.HORNS[26]) (v0.1.210) |
| 1264 | wooden_mallet | Wooden Mallet | carpenter's tool, tier 1: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1265 | flint_saw | Flint Saw | carpenter's tool, tier 2: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1266 | cobalt_saw | Cobalt Saw | carpenter's tool, tier 3: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1267 | rose_crystal_saw | Rose Crystal Saw | carpenter's tool, tier 4: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1268 | garnet_saw | Garnet Saw | carpenter's tool, tier 5: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1269 | voidsilver_saw | Voidsilver Saw | carpenter's tool, tier 6: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1270 | heartsteel_saw | Heartsteel Saw | carpenter's tool, tier 7: framing at the Joiner's Bench (MarshintineCarpentry) (v0.1.216) |
| 1271 | timber_staging | Timber Staging | flattened model (MarshintineStaging): a climbable scaffold, reaches six blocks from a supported column, state = distance << 2 \| hanging (v0.1.218) |
| 1272 | timber_axle | Timber Axle | Highland Industry I (MarshintineIndustry): carries turning power along its axis (v0.1.222) |
| 1273 | gear_housing | Gear Housing | Highland Industry I (MarshintineIndustry): joins axles on all six sides (v0.1.222) |
| 1274 | waterwheel | Waterwheel | Highland Industry I (MarshintineIndustry): turned by water beside or under it (4 still, 8 flowing) (v0.1.222) |
| 1275 | sail_windmill | Sail Windmill | Highland Industry I (MarshintineIndustry): turned by the wind (2..16 by height, more in rain and storms) (v0.1.222) |
| 1276 | millstone | Millstone | Highland Industry I (MarshintineIndustry): machine: grinds cobble, gravel, sandstone, bones (v0.1.222) |
| 1277 | saw_bench | Saw Bench | Highland Industry I (MarshintineIndustry): machine: saws logs and planks (v0.1.222) |
| 1278 | hand_crank | Hand Crank | Highland Industry II (MarshintineIndustry): use it to wind it: 6 power for four seconds (v0.1.223) |
| 1279 | trip_hammer | Trip Hammer | Highland Industry II (MarshintineIndustry): machine (load 6): ore to two grit (v0.1.223) |
| 1280 | croft_harvester | Croft Harvester | Highland Industry II (MarshintineIndustry): machine: cuts and replants ripe crops in a 9 x 9 patch (v0.1.223) |
| 1281 | cobalt_grit | Cobalt Grit | Highland Industry II (MarshintineIndustry): item: smelts to a cobalt ingot (v0.1.223) |
| 1282 | rose_grit | Rose Grit | Highland Industry II (MarshintineIndustry): item: smelts to a rose gold ingot (v0.1.223) |
| 1283 | bore_rig | Bore Rig | Highland Industry III (MarshintineIndustry): machine: bores a shaft under itself, takes the ores round it, fills a chest beside it (v0.1.224) |
| 1284 | conveyor_belt | Conveyor Belt | Highland Industry III (MarshintineIndustry): turns with its network, carries drops (carrier 230, meta facing) (v0.1.225) |
| 1285 | timber_chute | Timber Chute | Highland Industry III (MarshintineIndustry): passes things down into chests, machines, belts (v0.1.225) |
| 1286 | winnowing_fan | Winnowing Fan | Highland Industry III (MarshintineIndustry): machine (load 2): blows drops; washes past water, bakes past fire (v0.1.226) |
| 1287 | delving_frame | Delving Frame | Highland Industry III (MarshintineIndustry): machine (load 24): digs out its chunk to bedrock, overheats (v0.1.227) |
| 1288 | spoil_vault | Spoil Vault | Highland Industry III (MarshintineIndustry): keeps counts of anything put in it (v0.1.227) |
| 1289 | stone_grinder | Stone Grinder | Highland Industry III (MarshintineIndustry): machine: stone to pebbles (v0.1.228) |
| 1290 | pebbles | Pebbles | item: four make two Pebble Paving (v0.1.228) |
| 1291 | pebble_paving | Pebble Paving | flattened block on cobblestone, terrain tile 477 (v0.1.228) |
| 1292 | biofuel_generator | Biofuel Generator | generator: 8 power while burning plant matter or wood (v0.1.229) |
| 1293 | composter | Composter | machine (load 2): four plant things to a bone meal (box level, trailing field in industry.txt) (v0.1.229) |
| 1294 | solar_panel | Solar Panel | generator (axis y): up to 3 power under open sky by day (v0.1.229) |
| 1295 | flywheel_battery | Flywheel Battery | carrier: stores up to 4000, gives or takes up to 8 (realm file data/batteries.txt: key charge) (v0.1.229) |
| 1296 | wind_turbine | Wind Turbine | generator: 6 to 32 power by height, seven-block disc of open air (v0.1.229) |
| 1297 | bellows | Bellows | Highland Industry IV (MarshintineIndustry): machine (load 3): a kiln beside it works up to 2x (one) or 3x (two) as fast (v0.1.230) |
| 1298 | screw_press | Screw Press | Highland Industry IV (MarshintineIndustry): machine (load 4): hide to leather, honeycomb to beeswax, reeds to paper, rowan to dye (v0.1.231) |
| 1299 | mixing_vat | Mixing Vat | Highland Industry IV (MarshintineIndustry): machine (load 3): Heather Wool or white harling and a dye, four pieces a dye (v0.1.232) |
| 1300 | lift_winch | Lift Winch | Highland Industry V (MarshintineIndustry): machine (load 4): holds, winds up and lets down a player in the open shaft under it, 48 blocks (v0.1.233) |
| 1301 | turntable | Turntable | Highland Industry V (MarshintineIndustry): machine (load 2): turns the belt, fan or bellows on it a quarter turn every 3 s, and the player on it (v0.1.234) |
| 1302 | platform_stop | Platform Stop | Highland Industry V (MarshintineIndustry): machine (load 3): a pair (across open space on one level, or one above the other, up to 32 apart) runs a timber deck that carries the player (v0.1.235) |
| 1303 | sorting_gate | Sorting Gate | Highland Industry VI (MarshintineIndustry): a belt cell (carrier 230) that turns the item it is set to a quarter turn right; what it sorts is in data/sorters.txt (v0.1.236) |
| 1304 | millwrights_bench | Millwright's Bench | Highland Industry VI (MarshintineIndustry): machine (load 3): crafts a recipe it learns from the chest above, into the chest, belt or chute below; recipes in data/benches.txt (v0.1.237) |
| 1305 | chest_gauge | Chest Gauge | Highland Industry VI (MarshintineIndustry): reads how full the chest or machine it faces is; a Marshdust signal source of 1..15 (v0.1.238) |
| 1306 | shaft_clutch | Shaft Clutch | Highland Industry VI (MarshintineIndustry): an axle (state bits 0-1 its axis) that lets go while Marshdust powers it (state bit 4) (v0.1.239) |
| 1307 | rock_breaker | Rock Breaker | Highland Industry VI (MarshintineIndustry): machine (load 2, only while it has something to break): breaks the block in front into a chest beside it (v0.1.240) |
| 1308 | block_setter | Block Setter | Highland Industry VI (MarshintineIndustry): machine (load 1, only with work): sets solid blocks from a chest beside it into the empty space in front (v0.1.241) |
| 1309 | gleaner | Gleaner | Highland Industry VI (MarshintineIndustry): machine (load 1, only with work): gathers loose drops within 3 blocks into a chest beside it, not off belts (v0.1.242) |
| 1310 | bucket_elevator | Bucket Elevator | Highland Industry VI (MarshintineIndustry): a carrier column (turns like an axle every way, belt load each): lifts what is delivered into its bottom out of the top one's front (v0.1.243) |
| 1311 | belt_crossing | Belt Crossing | Highland Industry VI (MarshintineIndustry): a belt cell (carrier 230) where things keep the way they came in, so two lines cross (v0.1.244) |
| 1312 | belt_trip | Belt Trip | Highland Industry VI (MarshintineIndustry): a belt cell (carrier 230): a Marshdust signal of 15 while something rides over it (v0.1.245) |
| 1313 | belt_gate | Belt Gate | Highland Industry VI (MarshintineIndustry): a belt cell (carrier 230): what rides onto it waits there while Marshdust powers it (v0.1.251) |
| 1314 | belt_fork | Belt Fork | Highland Industry VI (MarshintineIndustry): a belt cell (carrier 230): sends what comes on to it straight on and off to its right in turn (v0.1.252) |
| 1315 | rain_barrel | Rain Barrel | Highland Industry (MarshintineIndustry): a carrier cell; fills with rain under open sky (state bits 2..4: buckets 0..4); buckets in and out; with water it wets farmland within four blocks (v0.1.258) |
| 1316 | watering_can | Watering Can | item (MarshintineIndustry draws it): filled at a Rain Barrel (v0.1.260) |
| 1317 | full_watering_can | Full Watering Can | item: a splash wets the 3x3 bed of farmland round it for ten minutes, then it is empty (v0.1.260) |
| 1318 | scarecrow | Scarecrow | MarshintineIndustry flat block (carrier 230): hungry hares won't raid crops within eight blocks (v0.1.261) |
| 1319 | nest_box | Nest Box | MarshintineIndustry flat block (carrier 230): hens within four blocks lay into it, up to sixteen eggs (v0.1.263) |
| 1320 | timber_feller | Timber Feller | MarshintineIndustry flat block (carrier 230), a machine (load 2): fells the grown tree in front of it into a chest beside it and replants (v0.1.264) |
| 1321 | butter_churn | Butter Churn | MarshintineIndustry flat block (carrier 230), a machine (load 1.5): milk buckets poured in, two Butter each (v0.1.268) |
| 1322 | butter | Butter | item, food 2: from the Butter Churn (v0.1.268) |
| 1323 | bannock | Bannock | item, food 6: two oats and a Butter, for two (v0.1.268) |
| 1324 | cheese_press | Cheese Press | MarshintineIndustry flat block (carrier 230), no power: milk buckets poured in, two Crowdie each a minute (v0.1.269) |
| 1325 | crowdie | Crowdie | item, food 3: from the Cheese Press (v0.1.269) |
| 1326 | crowdie_and_oatcakes | Crowdie and Oatcakes | item, food 6: a Crowdie and an Oatcake (v0.1.269) |
| 1327 | tushkar | Tushkar | item (tool, stack 1): cuts Peat Turves from bog ground by water (v0.1.271) |
| 1328 | peat_turf | Peat Turf | item: wet; dries on a Drying Rack (v0.1.271) |
| 1329 | dried_peat | Dried Peat | item: fuel 1400 ticks (v0.1.271) |

**The Flattening (v0.1.170).** Block ids are no longer limited to one byte. A chunk keeps a second, 16-bit layer for ids
above 255; a cell holding such a *flattened block* keeps its carrier (a legacy block that behaves the same) in the byte.
A flattened block's id is also its item id, from 772 up to 65,535, append-only like every other id. Every block has a
name (`marshintine:<item key>`; states without an item take brackets, `marshintine:timber_stairs[129]`), and each realm
keeps `blocks.palette` (id and name per line) so ids that ever move are converted after a backup. New blocks from now on
are flattened blocks, not states. Terrain extension tiles 256..263 are the first flattened blocks' faces. Next free:
item and block 1330, stone state 162, standing-stone meta 45, cluster-host meta 200, tile 478 (mob tile 232, mob kind 51; bench shape 28). v0.1.271: items 1327 Tushkar, 1328 Peat Turf, 1329 Dried Peat. v0.1.269: block 1324 Cheese Press, items 1325 Crowdie and 1326 Crowdie and Oatcakes. v0.1.268: block 1321 Butter Churn, items 1322 Butter and 1323 Bannock. v0.1.264: block 1320 Timber Feller. v0.1.263: block 1319 Nest Box. v0.1.261: block 1318 Scarecrow. v0.1.260: items 1316, 1317 Watering Can. v0.1.258: block 1315 Rain Barrel. v0.1.252: block 1314 Belt Fork. v0.1.251: block 1313 Belt Gate. v0.1.245: block 1312 Belt Trip. v0.1.244: block 1311 Belt Crossing. v0.1.243: block 1310 Bucket Elevator. v0.1.242: block 1309 Gleaner. v0.1.241: block 1308 Block Setter. v0.1.240: block 1307 Rock Breaker. v0.1.239: block 1306 Shaft Clutch. v0.1.238: block 1305 Chest Gauge. v0.1.237: block 1304 Millwright's Bench. v0.1.236: block 1303 Sorting Gate. v0.1.235: block 1302 Platform Stop. v0.1.234: block 1301 Turntable. v0.1.233: block 1300 Lift Winch. v0.1.232: block 1299 Mixing Vat; industry.txt box lines gain optional trailing dye and dyeLeft. v0.1.231: block 1298 Screw Press. v0.1.230: block 1297 Bellows. v0.1.229: blocks 1292..1296 the power update; industry.txt box lines gain an optional trailing composter level; a generator box keeps seconds of fire in its done field. v0.1.228: block 1289 Stone Grinder, item 1290 Pebbles, block 1291 Pebble Paving (terrain tile 477, painted in memory). v0.1.227: blocks 1287 Delving Frame and 1288 Spoil Vault (realm files data/delving.txt: key layer step heat cool dug stop; data/vaults.txt: key bin id:count ...). v0.1.226: block 1286 Winnowing Fan (facing meta). v0.1.225: blocks 1284 Conveyor Belt (walk-through carrier 230, facing meta) and 1285 Timber Chute. v0.1.224: block 1283 the Bore Rig (realm file data/bore.txt: key depth scan ores stop; stop 0 boring, 1 water, 2 lava, 3 rock, 4 built, 5 deep). v0.1.223: blocks 1278..1280 and items 1281..1282 Highland Industry II. v0.1.222: items and blocks 1272..1277 Highland Industry I (carrier 195; meta: axle axis 0 x 1 y 2 z, else facing). v0.1.218: item and block 1271 Timber Staging (carrier 230, state below 32). v0.1.216: items 1264..1270 the carpenter's tools; bench shapes 15..27 the framing shapes (MarshintineCarpentry). v0.1.210: mob kind 50 the feral goat (mob tiles 210..217; coat & 3 the coat, white, black, brown, piebald; coat & 16 a billy); items 1234..1263 (goat horn, drinking horn, filled drinking horn, the 27 horns). v0.1.207: MarshintineHdArt repaints existing faces at 64 px in memory (no new tiles): 24-27, 47-51, 55, 56, roofs 0-2, 256, 259-262, copper 291-298, sheet cells (3,1) gravel, (9,13) ice, (11,13) bricks. v0.1.206: option video.hdTiles (MarshintineHdTiles smooths 16-pixel faces on load). v0.1.205: terrain tiles 474 and 475 the Timber Door's upper and lower halves (MarshintineDoorArt), 476 the Highland Bed's tartan (MarshintineBedArt); tile 107 (lava) repainted in memory (MarshintineLavaArt); generation 178 weathers moorland granite (MarshintineWorld114.MOOR_VERSION); realm file data/compass.txt (M dim x z: your mark; F dim x z: where you last fell; T target 0 0); natural slabs give half a block. v0.1.204: item 1233 Festoon Lights; realm file data/spans.txt (S dim ax ay az bx by bz style bulbs; styles 0 lead, 1 rope, 2 iron chain, 3 copper chain, 4 festoon lights; bulbs 0 warm, 1 rainbow, 2 frost, 3 highland, 4 rose); hanging lanterns are drawn by MarshintineSwingLanterns, not meshed; option video.mipmaps. v0.1.203: mob kinds 44 red_fox, 45 mountain_hare, 46 wildcat, 47 badger, 48 red_squirrel, 49 starbell; mob sheet tiles 186..209 (fox russet, white and black, hare and its white, wildcat tabby and ringed tail, badger grizzle, black and white, squirrel red and cream, starbell bell, core, tentacle and frill (see-through), wolf timber, arctic and black, wolf eye, cat eye, pink, whisker, wolf grey); a tamed wolf's coat in collar + 16 * coat; garrons.txt gains a trailing sitting field. v0.1.202: items 1230..1232 garron armour (leather, cobalt, astral); mob kinds 42 skeleton_garron, 43 bog_garron; mob sheet tiles 156..183 (muzzle, points, hoof, eye, skin, grey points, pale feather, tartan cloth, silver mane, rope, eight more coats, flaxen mane, white markings, three barding tiers, bone, socket, bog hide, bog weed, bog eye, ember, mud; 156..185 in all); garrons.txt gains a trailing armour field; coat = colour (low 4 bits, 0..10) + marking << 4. v0.1.201: items 1228 Lead, 1229 Saddle; mob kind 41 garron; mob sheet tiles 148..155 garron coats (dun, bay, grey), mane, feathered leg, leather, barrel staves, chest planks; realm file data/garrons.txt (M kind dim x y z yaw hp leash kx ky kz bond saddled pack coat baby id base64-name); container key garron:<id>. v0.1.197: tiles 471..473 core frame, core rune glow, core knot panel; realm file data/cores.txt (C key script conditional always delay base64-text). v0.1.195: tiles 465..470 vine, vine roses, lantern glass, lantern metal, chain links, vine strand tip. v0.1.191 Cozy IV: tiles 461..464 wood, fieldstone, weave and cloth. v0.1.188 Cozy I: tiles 456..460 copper, cast iron, glazed cup, tea and brass. v0.1.187: generation version 177, flooded caves as lakes (MarshintineCaves186.LAKES_VERSION). v0.1.186 the Caves Overhaul: generation version 176 (MarshintineCaves186); tiles 452..454 the Larder's leaf, straw and flame skins for its 3D crops, 455 the campfire's animated flames (frames copied over the tile while drawing). v0.1.185 The Highland Larder: 1166..1181 crops (oats, kail, leeks, Glowbells; four stages each, flattened shape SHAPE_CROP 9), 1182 Oats, 1183 Kail Seeds, 1184 Kail, 1185 Leek, 1186 Glowbell Bulb, 1187 Glowbell, 1188 Cooking Pot, 1189 Earthenware Plate (also food set down; state bit 7 = a real plate), 1190..1196 bowl dishes (Kail Broth, Cock-a-Leekie, Neep Bree, Tattie Soup, Skirlie, Glowbell Broth, Kail Brose), 1197 Haggis, 1198 Oatcakes, 1199 Glowbell Tart, 1200..1204 pickled kail, leek, Glowbell, haggis, oatcakes (MarshintineBottles.FOODS_C, a third append-only run); tiles 430..451; realm file data/larder.txt (P key, six ingredients, seconds, result, servings / D key, item). v0.1.183 Weaving at the Loom: 1154..1159 the Loom's six tartans (Misty Veil, Hollow Cathedral, Sea Shale, Gorse, Bluebell Wood, Storm Sentinel), 1160..1165 their carpets; tiles 424..429; MarshintineColour.settOf/tartanBlock/tartanCarpet/tartanTile map setts 0..11. v0.1.182 The Drying Rack: 1136 the Drying Rack, 1137 Raw Hide, 1138 Monster Flesh, 1139..1145 beef, mutton, venison and poultry jerky, dried salmon, stockfish, Monster Jerky; 1146..1153 the pickled kinds of 1138..1145 (MarshintineBottles.FOODS_B, a second append-only run); tiles 419..423; realm file data/drying.txt (key, then item and seconds per peg). v0.1.181 Bottles, Jars and the Press: 1059 Sea Shale (generation 175 on shores), 1060 Sea Shale Glass, 1061 Sea Salt, 1062 the Press, 1063..1069 glass jar, sea shale bottle and jar, unfired clay bottle, stoneware bottle, unfired crock, pickling crock; 1070..1135 pickled foods (MarshintineBottles.FOODS order, append-only; ids past 1096 keep icons on icon pages); tiles 407..418; realm file data/jars.txt (key, food, count, brine, pickled, seconds). v0.1.180 Pottery and Flower Pots (and built-in ids now run to 16383; mod and data-file items start at 16384, icons of built-ins past 1096 on icon pages): 998..1001 unfired pot, jug, urn, flower pot; 1002..1005 terracotta; 1006..1037 glazed (shape*8 + glaze); 1038..1047 unfired carved pot/urn (5 designs each); 1048..1057 carved; 1058 Potter's Knife; tiles 386..406; realm file data/flowerpots.txt (key, plant item). v0.1.179 World of Colour: 934..953 wool (16 dyes, then cream, fawn, moorit and Hebridean grey fleece), 954..973 carpets, 974..979 tartans, 980..985 tartan carpets, 986..991 harling, 992..997 Paint Pots (items); tiles 354..385; flattened shape SHAPE_CARPET 8 (carrier Lily Pad 230). v0.1.178 Highland Woods: 920..931 Scots pine, rowan and alder (log, planks, leaves, sapling), 932 Rowan Berries, 933 Stonecrust Log, tiles 333..353; flattened shapes SHAPE_LOG 6 and SHAPE_SPRITE 7, flag FLAG_OWN_COLOUR 2. v0.1.177 Smokehouse and Bloomery: 910..911 flattened workshops, 912..919 items, tiles 327..332. v0.1.172 Glassworks II: items and blocks 853..909 (copper families of 4 stages + 4 waxed: blocks, cut copper, copper glass, panes, doors, trapdoors; four bars; glass doors and trapdoors), tiles 291..326; shaped items of a flattened material set tag bit 0x40000000 with the id in the low 16 bits. v0.1.171 Glassworks: items and blocks 778..852 (22 glasses as blocks, panes and slabs; wrought iron bars; copper bars in four weathering stages and waxed), terrain extension tiles 264..290; the atlases are 64 rows tall (items to 1096).

Undercity machinery (v0.1.137), Smooth Stone states with no item and no drop: 117 empty Starcradle (tile 210), 118 dead
portal (211), 119 breaker open (tile 212), 120 breaker closed (213, glows), 121 lit Starcradle (214, glows), 122 live
portal (215, glows), 123 dead billboard pane (216), 124 ticket gate (217). The Nexus (v0.1.139): 125 riveted Nexus iron (tile 218, no item). Shelves and lecterns (v0.1.142, MarshintineLibrary): items 642 Chiseled Bookshelf, 643 Lectern; states 126..132 chiseled
bookshelf holding 0..6 books (tiles 219..225), 133 lectern, 134 lectern with a book (tiles 226 side, 227 top, 228 top with
book). Next free: item 772, stone state 162, standing-stone meta 45, cluster-host meta 200, tile 254 (mob tile 148, mob kind 41). v0.1.166 Chest Tiers: items 769..771 the bands; chest (14) state bits 4..5 = tier (0 oak, 1 iron-bound, 2 rose-gold, 3 heartsteel), each tier one more 27-slot record keyed "x,y,z#n"; earlier (v0.1.165) chest state bits 0..1 facing, 2 joined, 3 half; Rose Kiln (8) state bits 0..1 facing, 2 lit (v0.1.164). Earlier next free: item 769, stone state 162, standing-stone meta 45, cluster-host meta 200, tile 254 (mob tile 148, mob kind 41). v0.1.162 Hammer and Names: item 768 Mason's Hammer; an item's enchantment set may carry its name as one entry, key 20000, value = the name's number in the realm file item_names.txt (line n). Earlier next free: item 768, stone state 162, standing-stone meta 45, cluster-host meta 200, tile 254 (mob tile 148, mob kind 41). v0.1.161 Ink and Colour: items 754..766 the coloured torches, 767 Glow Ink; Rose Torch (13) state bits 4..7 hold a torch colour 1..13 (lamp light colours 3..15); sign records may carry a dye colour as ',#rrggbb'; realm file signs_ink.txt keeps glowing (1) and waxed (2) signs. Earlier next free: item 754, stone state 162, standing-stone meta 45, cluster-host meta 200, tile 254 (mob tile 148, mob kind 41). v0.1.160 Highland Masonry: items 747..753; standing-stone (255) meta 36 is a carved block (its record by place in masonry/r.<world>.<rx>.<rz>.mas: material, state, grain 8 or 16, shape number, one bit a part), 37..40 the Mason's Bench, 41..44 the Joiner's Bench; the shape host is immovable by pistons. Earlier next free: item 747, stone state 162, standing-stone meta 36, cluster-host meta 200, tile 254 (mob tile 148, mob kind 41). v0.1.155 Highland Skies and Land: standing-stone (255) metas 20..30 are natural terrain slabs (meta 20 + material: 0 grass, 1 dirt, 2 stone, 3 snow, 4 sand, 5 gravel, 6 lush moss, 7 mycelium, 8 peat, 9 clay, 10 sandstone; 31..35 kept for more materials); generation 172 places them; no new items or tiles. v0.1.154 AranTrumrr Trims: items 745 Smithing Table, 746 AranTrumrr Template; standing-stone metas 16..19 the Smithing Table; a trim is one entry in an item's enchantment set, key 10000 + trim code (1..30 armour, 101..120 tools), value = material (1..16, or 0x1000000 | rgb for a dye). v0.1.153 Banners, Looms and Beds: items 725 Banner, 726 Loom, 727 Banner Pattern Scroll, 728..743 the sixteen beds, 744 Dyeable Bed; standing-stone (255) metas 9 banner foot, 10 banner top, 11 wall banner, 12..15 loom by facing; display entries 'b' (banner: design tag, facing degrees, wall). v0.1.151 Lights of the Realm: items 662..677 candles, 678 Sea Lamp, 679 Marshstone Lamp, 680 Dyeable Candle, 681..724 the new dyes (50 with the older six); Smooth Stone states 160 Sea Lamp, 161 Marshstone Lamp; crystal-cluster host (48) metas 64..191 candles (64 + colour*8 + (count-1)*2 + lit) and 192..199 Dyeable Candles (colours in candles.txt); Rose Torch bit 8 = burnt out; tiles 249..253 (sea lamp, marshstone side/top, burnt torch, honey core). v0.1.150 Bees and Honey: Smooth Stone states 140..159, terrain tiles 235..248, mob tiles 140..147, mob kind 40 (bee). Earlier: next free item 650, state 139, tile 235. v0.1.146: states 136 waystation base, 137 top, 138 woken top; tiles 231 stone, 232 cap, 233 runes, 234 lit runes. v0.1.143: state 135 the Writer's Table, tiles 229 (desk top) and 230 (side).

Elder enchantments (v0.1.141, MarshintineElder, weight 0, only from Nexus Elder Tomes): 28 Gatewalker, 29 Heartflame,
30 Keywright, 31 Tineri's Aegis, 32 Voidsealed, 33 Dockmaster's Eye. Next free enchantment: 34.

Farmland (v0.1.71) is Dirt (2) with states 40..43 (bit 0 wet, bit 1 rich), top tiles 113..116. Crops are the flower
host (9) with state 64 + kind * 8 + age (kinds 0 barley, 1 neeps, 2 tatties, 3 pumpkin stem; ages 0..7), sprite tiles
117 + kind * 4 + stage (117..132). Hot spring vents (v0.1.73) are Smooth Stone state 64 (top tile 134, calcite sides; they drop calcite).

## Added in Alpha v0.1.25: The Hollow Awakens (the Void Storage Network and derelict airships)

| Id | Key | Name | Notes |
|---|---|---|---|
| 423 | void_core | Void Core | Smooth Stone (25) state 29; powers a network |
| 424 | void_cable | Void Cable | state 30 |
| 425 | void_drive | Void Drive | state 31; up to 4 cells |
| 426 | void_terminal | Void Terminal | state 32; opens the terminal screen |
| 427 | import_bus | Import Bus | state 33 |
| 428 | export_bus | Export Bus | state 34 |
| 429 | void_cell_1k | Void Cell (1K) | 1,024 items |
| 430 | void_cell_8k | Void Cell (8K) | 8,192 items |
| 431 | void_cell_64k | Void Cell (64K) | 65,536 items |
| 432 | airship_blueprint | Airship Blueprint | derelict airship loot |
| 433 | wright_bench | Airship Wright's Bench | state 35 |

- Terrain extension tiles 81..89. Network contents are saved per realm in `voidnet.dat` (VNET, version 1).

## Added in Alpha v0.1.24: The Hollow Awakens (ruins, bones, ores and gear)

| Id | Key | Name | Notes |
|---|---|---|---|
| 404 | bone_block | Bone Block | places Smooth Stone (25) state 22; 4 bones make one |
| 405 | hollow_brick | Hollow Brick | state 23; 4 hollowstone make 4 |
| 406 | cracked_hollow_brick | Cracked Hollow Brick | state 24 |
| 407 | voidsilver_ore | Voidsilver Ore | state 25; tier 5; drops 411 |
| 408 | gloamite_ore | Gloamite Ore | state 26; tier 5; glows; drops 413 |
| 409 | hush_vein | Hush Vein | state 27; hears running and digging |
| 410 | ember_vent | Ember Vent | state 28; burns, smokes |
| 411 | raw_voidsilver | Raw Voidsilver | smelts to 412 |
| 412 | voidsilver_ingot | Voidsilver Ingot |  |
| 413 | gloamite_shard | Gloamite Shard |  |
| 414 | voidsilver_pickaxe | Voidsilver Pickaxe | tier 6 |
| 415 | voidsilver_axe | Voidsilver Axe | tier 6 |
| 416 | voidsilver_shovel | Voidsilver Shovel | tier 6 |
| 417 | voidsilver_hoe | Voidsilver Hoe | tier 6 |
| 418 | voidsilver_sword | Voidsilver Sword | tier 6, 9 damage |
| 419 | voidsilver_helmet | Voidsilver Helmet | 4 |
| 420 | voidsilver_chestplate | Voidsilver Chestplate | 9 |
| 421 | voidsilver_leggings | Voidsilver Leggings | 7 |
| 422 | voidsilver_boots | Voidsilver Boots | 4 |

- Terrain extension tiles 74..80. Glowing states are lit as gloamite 48, vents 39, hush veins 236.

## Added in Alpha v0.1.23: The Hollow Awakens (mould and mist)

| Id | Key | Name | Notes |
|---|---|---|---|
| 397 | hollow_mould | Hollow Mould | places Smooth Stone (25) state 18 |
| 398 | fungal_stem | Fungal Stem | places Smooth Stone (25) state 19; splits into 3 planks |
| 399 | grey_cap | Grey Cap | places Smooth Stone (25) state 20 |
| 400 | gloomcap | Gloomcap | places Smooth Stone (25) state 21; glows (lit like glow lichen, 95) |
| 401 | hollow_shroom | Hollow Shroom | places Wild Rose (9) state 4 (sprite) |
| 402 | spore_tuft | Spore Tuft | places Wild Rose (9) state 5 (sprite) |
| 403 | mould_spores | Mould Spores | Mould Crawler and Spore Drifter drop |

- Creature kinds 26 Mould Crawler, 27 Spore Drifter. Terrain extension tiles 67..73.
- Hollow biomes (not overworld biome ordinals): 0 Mouldfen, 1 Sporewood, 2 Gloomcap Forest, 3 Bone Barrens, 4 Basalt Spires.
- Music: six Hollow pieces (`MarshintineSoundtrack.HOLLOW`), mood `hollow`.

## Added in Alpha v0.1.22: Old Keeps, the Void Gate and the Hollow

| Id | Key | Name | Notes |
|---|---|---|---|
| 390 | void_eye | Void Eye | wisp mote + marshdust + amethyst; set in a gate frame |
| 391 | wayfinder | Wayfinder | void eye ringed by 4 cobalt ingots; held, names the nearest Old Keep |
| 392 | keep_brick | Keep Brick | places Smooth Stone (25) state 14 |
| 393 | void_gate_frame | Void Gate Frame | places Smooth Stone (25) state 15 (16 with an eye); corundum pickaxe only |
| 394 | hollowstone | Hollowstone | places Smooth Stone (25) state 17 |
| 395 | hollow_shard | Hollow Shard | Hollow Warden drop |
| 396 | hollow_blade | Hollow Blade | tier 6 sword, 10 damage |

- Creature kind 25 is the Hollow Warden (160 HP). Dimension 2 is the Hollow, saved in `dimensions/the_hollow/region` (since v0.1.174 `worlds/hollow/regions`).
- Terrain extension tiles 62..66 (keep brick, gate side, gate top, gate top with eye, hollowstone); hostile tiles 58, 59.
- Generator version 120: Old Keeps appear in realms made with v0.1.22 or later.

## Added in Alpha v0.1.21: the Corundum tier

| Id | Key | Name | Notes |
|---|---|---|---|
| 383 | corundum_pickaxe | Corundum Pickaxe | tier 5; upgrade of the rose crystal pickaxe |
| 384 | corundum_axe | Corundum Axe | tier 5 |
| 385 | corundum_shovel | Corundum Shovel | tier 5 |
| 386 | corundum_hoe | Corundum Hoe | tier 5 |
| 387 | corundum_sword | Corundum Sword | tier 5 |
| 388 | rose_gold_broadsword | Rose Gold Broadsword | |
| 389 | rose_crystal_broadsword | Rose Crystal Broadsword | |

- Smooth Stone (25) gains states 9 obsidian, 10 ash and 11 waystone lift (extension tiles 55..58).
- Highland Magma (39) now gives light level 10, in the new magma colour of the RGB block light.
- Biome ordinals 34..39 are new (Alpine Cloud-Peaks, Crimson & Gold Autumn Highlands, Petrified Sea-Arch Coast,
  Luminous Moss Grotto, Obsidian Ashlands, Skyward Archipelago); they appear only in realms of generator version 118.
- Regions are saved as `.rbiregionxlav` (since v0.1.174 `.rbiregionxli`) with a block palette per section whose entries are ints, ready for dynamic
  block ids; blocks in the world are still one byte each in this version.

## Alpha v0.1.17: dynamic ids (no new built-in ids)

- Every item has a namespaced name: built-in items are `marshintine:<key>` (`marshintine:highland_bed` is 29).
- **Dynamic ids**: items a mod or data file adds by name (`game.item({ key: "mymod:thing", name: "Thing", max_stack: 16,
  food: 3, fuel: 200, color: 0x8E5C8A })`, no `id`) get ids from **1024** up, with no upper limit (ids are plain ints).
  The same name keeps its id for the whole session, /reload included. Ids 440..1023 stay free for new built-in items (371..376 were taken by v0.1.18, 377..382 by v0.1.19, 383..389 by v0.1.21, 390..396 by v0.1.22, 397..403 by v0.1.23, 404..422 by v0.1.24, 423..433 by v0.1.25, 434..435 by v0.1.26, 436..439 by v0.1.29).
- **Per-realm palette**: `realms/<name>_<seed>/id_palette.dat` (RBIPAL01, CRC32, written atomically) records which name
  each id meant. Opening a realm renumbers items whose ids moved (inventories, backpack, armour, chests, the Veil
  Coffer, item frames, racks, armour stands, campfires and items on the ground). An item whose mod is gone becomes
  `missing:<name>` (shown as MISSING) with its old id when free, and turns back into the real item when the mod returns.
- **Icons**: built-in icons stay in the items atlas; dynamic items get cells on icon pages (16 x 16 cells of 32 px,
  one page per 256 ids, added as needed): the mod's own picture, or a generated gem in the item's colour.
- **Blocks** still use ids 0..255 with states in this version; dynamic block ids come with v0.1.18's palette regions.

## Added in Alpha v0.1.16: piano music discs

| Id | Key | Name | Notes |
|---|---|---|---|
| 365 | music_disc_dwarven_echoes | Music Disc: Dwarven Echoes | found in Dwarven City treasuries; jukebox state 5 |
| 366 | music_disc_peat_and_rain | Music Disc: Peat & Rain | found in sunken barrels (Deep Kelp Forest); jukebox state 6 |
| 367 | music_disc_currach_waltz | Music Disc: Currach Waltz | found in sea temple chests; jukebox state 7 |
| 368 | music_disc_glassmakers_lullaby | Music Disc: Glassmaker's Lullaby | found in geode chests; jukebox state 8 |
| 369 | music_disc_baa_in_the_heather | Music Disc: Baa in the Heather | found in village cellar chests; jukebox state 9 |
| 370 | music_disc_northern_lights | Music Disc: Northern Lights | found in sky island chests; jukebox state 10 |

The Highland Jukebox (block 60) keeps its disc in its state: 1..4 the v0.1.12 discs (313..316), 5..10 these (365..370).

## Alpha v0.1.15: abandoned villages (no new ids)

Abandoned villages are built entirely from existing blocks and states (planks, cobblestone, timber and silver birch
logs, dark/mossy slate and barley thatch roofs, gravel, fences, lanterns, campfires, signposts, barley, cobwebs, moss,
ferns, chests, barrels and monster cages). Item ids stay at 364; terrain generation version 115 (world.dat GENV) marks
realms that get them.

## Added in Alpha v0.1.14: new biomes, Dwarven Cities, crystal geodes

| Id | Key | Name | Notes |
|---|---|---|---|
| 349 | basalt | Basalt | places 25 state 3; Basalt Causeway columns, sea stacks, geode shells |
| 350 | granite | Granite | places 25 state 4; moorland tors |
| 351 | calcite | Calcite | places 25 state 5; geode rind |
| 352 | dark_slate_bricks | Dark Slate Bricks | places 25 state 6; 4 Basalt -> 4; Dwarven City walls |
| 353 | budding_rose_crystal | Budding Rose Crystal | places 25 state 7; grows rose crystal buds; crumbles when mined (Creative only) |
| 354 | budding_corundum | Budding Corundum | places 25 state 8; grows corundum buds; crumbles when mined (Creative only) |
| 355 | rose_crystal_cluster | Rose Crystal Cluster | places 48 kind 1; -> 3 Rose Crystal Shards |
| 356 | marshdust_cluster | Marshdust Cluster | places 48 kind 2; -> 4 Marshdust |
| 357 | gorse | Gorse | places 9 state 1; -> Sulfur Dye |
| 358 | bluebells | Bluebells | places 9 state 2; -> Sea Cyan Dye |
| 359 | thistle | Thistle | places 9 state 3; -> Heather Dye |
| 360 | golden_leaf_litter | Golden Leaf Litter | places 230 kind 3 (floor) |
| 361 | silver_birch_log | Silver Birch Log | places 4 bit 2 (+ axis); -> 4 Timber Planks |
| 362 | dwarven_mattock | Dwarven Mattock | pickaxe tier 4, 1400 uses |
| 363 | dwarven_war_axe | Dwarven War Axe | axe tier 4, 10 damage, 1300 uses |
| 364 | treasury_key | Treasury Key | right-click a heavy slate door to open or shut it |

Block states added: 25 smooth stone 3 basalt, 4 granite, 5 calcite, 6 dark slate bricks, 7 budding rose crystal,
8 budding corundum; 4 timber log bits 0..1 axis (0 up, 1 x, 2 z), bit 2 silver birch, bit 3 mossy top (every log now lies
along the face it is placed on); 9 wild rose 1 gorse, 2 bluebells, 3 thistle; 48 corundum cluster bits 0..1 kind
(0 corundum, 1 rose crystal, 2 marshdust), bits 2..3 stage (0 full, 1..3 small..large bud), bit 4 hanging; 230 lily pad
kind 3 golden leaf litter. Biomes added (ordinals 32..36, realms made with v0.1.14 or later): Basalt Causeway,
Heather & Gorse Moorland, Silver Birch Glade, Thermal Sulfur Springs, Deep Kelp Forest.

## Added in Alpha v0.1.13: Highland architecture, display blocks and storage

| Id | Key | Name | Notes |
|---|---|---|---|
| 324 | dark_slate_roof | Dark Slate Roof | places 53 (timber stairs) roof state, material 0 |
| 325 | mossy_slate_roof | Mossy Slate Roof | places 53 roof state, material 1 |
| 326 | barley_thatch_roof | Golden Barley Thatch Roof | places 53 roof state, material 2 |
| 327 | chiseled_runic_slate | Chiseled Runic Slate | places 25 state 1 |
| 328 | fluted_stone_pillar | Fluted Stone Pillar | places 25 state 2 |
| 329 | stone_battlement | Stone Battlement | places 255 state 5; first item in the extension icon rows |
| 330 | wrought_iron_chandelier | Wrought-Iron Chandelier | places 82 (lantern) kind 1 |
| 331 | wall_sconce | Wall Sconce | places 82 kind 2 + wall |
| 332 | stained_rose_glass_heather_purple | Heather Purple Stained Rose Glass | places 194 state 1 |
| 333 | stained_rose_glass_berry_red | Berry Red Stained Rose Glass | places 194 state 2 |
| 334 | stained_rose_glass_sulfur_yellow | Sulfur Yellow Stained Rose Glass | places 194 state 3 |
| 335 | stained_rose_glass_sea_cyan | Sea Cyan Stained Rose Glass | places 194 state 4 |
| 336 | stained_rose_glass_peat_amber | Peat Amber Stained Rose Glass | places 194 state 5 |
| 337 | stained_glass_pane_heather_purple | Heather Purple Stained Glass Pane | places 69 state 1 |
| 338 | stained_glass_pane_berry_red | Berry Red Stained Glass Pane | places 69 state 2 |
| 339 | stained_glass_pane_sulfur_yellow | Sulfur Yellow Stained Glass Pane | places 69 state 3 |
| 340 | stained_glass_pane_sea_cyan | Sea Cyan Stained Glass Pane | places 69 state 4 |
| 341 | stained_glass_pane_peat_amber | Peat Amber Stained Glass Pane | places 69 state 5 |
| 342 | item_frame | Item Frame | places 230 (lily pad) kind 1 + side; contents in world.dat DISP |
| 343 | armor_stand | Armor Stand | places 255 states 6 (foot) and 7 (top); equipment in DISP |
| 344 | weapon_rack | Weapon Rack | places 230 kind 2 + wall; 2 items in DISP |
| 345 | wooden_barrel | Wooden Barrel | places 10 (planks) state 1; 27 slots |
| 346 | large_crate | Large Crate | places 10 state 2; 27 slots |
| 347 | peat_amber_dye | Peat Amber Dye | from Peat |
| 348 | veil_coffer | Veil Coffer | places 255 state 8; opens the player's own 27-slot store (player.dat VCOF) |

Block states added: 53 timber stairs flag 128 = roof (bits 4..5 material, 0..1 facing); 25 smooth stone 1 runic, 2 pillar;
10 planks 1 barrel, 2 crate; 194 rose glass 1..5 stained; 69 glass pane 1..5 stained (all panes now join neighbours);
82 lantern kinds 1 chandelier, 2 sconce; 230 lily pad kind bits 5..7 (1 frame, 2 rack; bits 0..2 side: 0..3 walls N/E/S/W,
4 floor, 5 ceiling); 255 slate megalith 5 battlement, 6 armor stand foot, 7 armor stand top, 8 Veil Coffer.
Items above 328 take their icon cells in the in-memory extension rows 16..31 of the items sheet (up to item 584).

## Added in Alpha v0.1.12: [[Baa Added Ideas]]

| Id | Key | Name | Notes |
|---|---|---|---|
| 317 | cairn_lift | Cairn Lift | places 255 state 3 |
| 318 | highland_stew_pot | Highland Stew Pot | places 255 state 4 |
| 319 | cullen_skink | Cullen Skink | food 10 |
| 320 | stovies | Stovies | food 9 |
| 321 | scotch_broth | Scotch Broth | food 9 |
| 322 | cranachan | Cranachan | food 8 |
| 323 | wind_vane | Wind Vane | places 252 (sensor) kind 3 |

Block 255 states: 0 megalith, 1 runestone block, 2 alchemy cauldron, 3 Cairn Lift, 4 Highland Stew Pot.
Block 252 (sensor) kinds: 0 daylight, 1 night, 2 player, 3 wind. Blocks 32 (snow) and 156 (sea ice) state 1 = made by
the weather (thaws again). Item ids 324..348 are taken by v0.1.13 (see above).

## Added in Alpha v0.1.12

| Id | Key | Name | Notes |
|---|---|---|---|
| 313 | music_disc_heather_brae | Music Disc: Heather on the Brae | stack 1; Highland Jukebox (block 60) state 1 |
| 314 | music_disc_haar_loch | Music Disc: Haar over Loch Brannoch | stack 1; jukebox state 2 |
| 315 | music_disc_clachan_reel | Music Disc: The Clachan Reel | stack 1; jukebox state 3 |
| 316 | music_disc_standing_stones | Music Disc: Song of the Standing Stones | stack 1; jukebox state 4 |

Block 60 (highland_jukebox) now keeps the disc it holds in its state byte (0 empty, 1..4 = discs 313..316).

## Added in Alpha v0.1.9

| Id | Key | Name | Notes |
|---|---|---|---|
| 255 | slate_megalith | Slate Megalith | block; state 0 megalith, 1 runestone block, 2 alchemy cauldron |
| 294 | runestone_block | Runestone Block | places 255 state 1 |
| 295 | alchemy_cauldron | Alchemy Cauldron | places 255 state 2 |
| 296 | master_runestone_cairn | Master Runestone of the Cairn | |
| 297 | master_runestone_loch | Master Runestone of the Loch | |
| 298 | jellyfish_biolume | Jellyfish Biolume | |
| 299 | venom_gland | Venom Gland | |
| 300 | glass_vial | Glass Vial | |
| 301..306 | potion_* | Potions | night vision, water breathing, swiftness, healing, poison resistance, frost walker |
| 307..312 | splash_* | Splash Vials | same order |

Creature kinds 21 (cairn_colossus) and 22 (loch_leviathan).

## Added in Alpha v0.1.7

Blocks (state byte layouts in `MarshintineBlockStates`):

| Id | Key | Name | Notes |
|---|---|---|---|
| 245 | monster_cage | Monster Cage | dungeons only; state = creature kind it raises; drops nothing |
| 246 | rail | Rail | state: shape 0..9, kind (plain / powered / detector), active bit |
| 247 | cobweb | Cobweb | slows; drops String |
| 248 | piston | Piston | state: facing (6-way), extended, sticky |
| 249 | piston_head | Piston Head | the arm; no item |
| 250 | hopper | Hopper | state: output side, locked |
| 251 | dispenser | Dispenser | state: facing, triggered, dropper bit (the Dropper is this block) |
| 252 | daylight_sensor | Daylight Sensor | state: level 0..15, kind (daylight / night / player); a 6/16 slate-framed crystal slab |
| 253 | sulfur_blasting_charge | Sulfur Blasting Charge | 4 s fuse |
| 254 | slate_speleothem | Slate Stalactite | state: hanging bit, size |

Id 255 is the last free block id.

Items (above 255, icons in borrowed atlas cells):

| Id | Key | Name | Places |
|---|---|---|---|
| 282 | rose_pink_dye | Rose Pink Dye | |
| 283 | sea_cyan_dye | Sea Cyan Dye | |
| 284 | firework_star | Firework Star | tagged (colours, twinkle, large, star shape) |
| 285 | firework_rocket | Firework Rocket | tagged (flight 1..3 and the star) |
| 286 | minecart | Minecart | |
| 287 | chest_minecart | Minecart with Chest | |
| 288 | powered_rail | Powered Rail | 246, powered kind |
| 289 | detector_rail | Detector Rail | 246, detector kind |
| 290 | sticky_piston | Sticky Piston | 248, sticky |
| 291 | dropper | Dropper | 251, dropper bit |
| 292 | player_sensor | Player Sensor | 252, player kind |
| 293 | name_tag | Name Tag | |

## Added in Alpha v0.1.6

| Id | Item | Kind | Notes |
|---|---|---|---|
| 225 | Mycelium | Block | Fungal Isles; drops Valley Soil |
| 226 / 227 | Red / Brown Mushroom Cap | Block | Giant mushrooms; drop toadstools |
| 228 | Mushroom Stem | Block | Giant mushrooms |
| 229 | Sandstone | Block | Golden Dunes; craft 4 Sand |
| 230 | Lily Pad | Block | Peat Bog pools; state: rotation; state flag 16 = weather snow layer (bits 2..3: 1..4 layers of 2/16) |
| 231 | Climbing Vines | Block | Climbable; state: faces it clings to |
| 232 | Peat | Block | Peat Bogs; fuel |
| 233 | Scrub Bush | Block | Golden Dunes; drops sticks |
| 234 / 235 | Red / Brown Toadstool | Block | Fungal Isles, bogs |
| 236 | Marshdust Ore | Block | Phase B |
| 237 | Marshdust | Block + item | Signal wire; state: power 0..15 |
| 238 | Marshdust Torch | Block | State: mount, burned out |
| 239 | Marshdust Repeater | Block | State: facing, delay, powered |
| 240 | Button | Block | State: mount, pressed, wooden |
| 241 | Stone Pressure Plate | Block | State: pressed, wooden |
| 242 | Heavy Slate Door | Block | State: half, open, facing |
| 243 | Trapdoor (block) | Block | Placed from item 151; state: hinge, open, top |
| 244 | Marsh Lamp | Block | State: lit |

| 256 | Wooden Button | Item | Places block 240 with the wooden state |
| 257 | Wooden Pressure Plate | Item | Places block 241 with the wooden state |
| 258..261 | Leather Helmet / Chestplate / Leggings / Boots | Armour | 1 / 3 / 2 / 1 points |
| 262..265 | Corundum-Trimmed Helmet / Chestplate / Leggings / Boots | Armour | 3 / 8 / 6 / 3 points |
| 266..269 | Wooden / Slate / Iron / Corundum Broadsword | Weapon | 5 / 6 / 7 / 9 damage |
| 270 | Sea Harpoon | Weapon | Melee 7, thrown 8 |
| 271 / 272 | Wooden / Iron Shield | Weapon | Hold right-click to block |
| 273 | Skeer Shard | Item | PaleSkeers |
| 274 | Cured Flesh | Food (4) | Drovi |
| 275 | Sea Shard | Item | Dreeks |
| 276 | Iron Scraps | Item | Skeleton Swordsmen, Lost Miners; 9 make a Cobalt Ingot |
| 277 | Slime Globule | Item | Small Bog Slimes |
| 278 | Spider Silk | Item | Crag Spiders; 1 makes 2 String |
| 279 | Moss Clump | Item | Draggs; 4 make Lush Cave Moss |
| 280 | Venom Arrow | Item | Draggs |
| 281 | Miner's Lantern Helm | Armour (2) | Pale Miners; lights the way |

Mob kinds 11..20 (v0.1.6): PaleSkeer, Drovi, Dreek, Skeleton Swordsman, Bog Slime, Crag Spider, Draggs, Lost Miner,
Pale Miner, Gaunt Miner (`marshintine:<name>`, loot tables `marshintine:mobs/<name>`).

Items may use ids above 255 since v0.1.6 (blocks may not). Their icons borrow item-atlas cells of cube blocks; see
`MarshintineAtlasMap.SPARE`. Block ids 245..255 are kept free for blocks.

Since v0.1.6 a block can also carry a state byte (see `MarshintineBlockStates`); region files are format v3.
Biomes 24..28 (ordinals) are Peat Bog, Fungal Isle, Golden Dunes, Mossy Tanglewood and Glacial Peaks.

## Added in Alpha v0.1.5 (Phase D)

| Id | Item | Kind | Notes |
|---|---|---|---|
| 215 | Bone | Item | Fishing, grave and shrine chests, wisps; tames wolves |
| 216 | Heather Dye | Item | Craft: 1 Heather Bloom -> 2; purple wolf collar |
| 217 | Berry Dye | Item | Craft: 1 Wild Berries -> 2; red wolf collar |
| 218 | Sulfur Dye | Item | Craft: 1 Sulfur Crystal or Yellow Coral -> 2; yellow wolf collar |
| 219 | Raw Venison | Item (food 3 / 0.3) | Red deer |
| 220 | Roast Venison | Item (food 8 / 0.8) | Campfire or Rose Kiln |
| 221..224 | Timber Wall Sign (N, S, W, E) | Block | Placed from the Timber Signpost (73) on a block's side; drops 73 |

Mob kinds 6..10 are the Highland Wolf, Red Deer, Puffin, Grey Seal and Glow Jellyfish (`marshintine:wolf`,
`marshintine:red_deer`, `marshintine:puffin`, `marshintine:seal`, `marshintine:jellyfish`).

## Added in Alpha v0.1.5 (Phase C)

| Id | Item | Kind | Notes |
|---|---|---|---|
| 205 | Parchment Map | Item | Craft: 4 Paper in a square; charts the land while carried |
| 206 | Book & Quill | Item | Craft: Book + Feather; stack tag = book id |
| 207 | Signed Journal | Item | A signed Book & Quill; explorer journals in chests use negative tags |
| 208..214 | Cake (7..1 slices left) | Block | Placed from the Cake item (146), one id per slice count; drops nothing |

Item 146 (Cake) is now placed instead of eaten from the hand. Mob kinds 4 and 5 are the Chicken and the Highland
Duck (`marshintine:chicken`, `marshintine:duck`).

## Added in Alpha v0.1.5 (Phase B)

| Id | Item | Kind | Source | Notes |
|---|---|---|---|---|
| 194 | Rose Glass | Block | Rose Kiln: Gravisand | See-through, tile (10,14) painted in memory |
| 195 | Highland Bricks | Block | Rose Kiln: Sea Clay | Tile (11,13) painted in memory |
| 196 | Sulfur Crystal | Item | Rose Kiln: Sulfur Stone (x2) | Kiln fuel, 18 s |
| 197 | Blank Runestone | Item | Rose Kiln: Corundum Cluster | Altar base |
| 198 | Runestone: Loch Lung | Item | Altar: base + 2 shards + 1 dust | Faster swimming, longer breath |
| 199 | Runestone: Crag Climber | Item | Altar: base + 3 shards | Faster pickaxe mining |
| 200 | Runestone: Shepherd's Charm | Item | Altar: base + 1 shard + 2 dust | Bonus wool, twins |
| 201 | Runestone: Feather Fall | Item | Altar: base + 2 shards + 2 dust | Softer landings |
| 202 | Wooden Currach | Item | Craft: 5 planks in a U | Boat |
| 203 | Reed Snorkel | Item | Craft: 3 Loch Sugar Reeds in a column | Breathe near the surface |
| 204 | Rose-Glass Diving Helm | Item | Rose Kiln: 3 Rose Glass + 2 Corundum | Air lasts 3x as long |

Mob kind 3 is the Ultra Elder Coo (`marshintine:ultra_elder_coo`, loot table `marshintine:mobs/ultra_elder_coo`).

## Added in Alpha v0.1.5 (Phase A)

Cooked foods for the hunger system. Hunger points and saturation come from `data/marshintine_items.rbis`
(`food:` and `saturation:`). Their icons, and those of every item whose atlas cell only held the filler (tools,
armour, bread, bowl, wheat and the rest), are drawn in memory by `MarshintineItemIcons` while the cell still holds
the filler, so painting real icons into `items_atlas.png` replaces them automatically.

| Id | Item | Source | Food / saturation |
|---|---|---|---|
| 187 | Highland Porridge | Craft: Wheat over a Bowl | 6 / 0.6 |
| 188 | Roast Mutton | Rose Kiln: Raw Mutton (182) | 6 / 0.8 |
| 189 | Roast Beef | Rose Kiln: Raw Beef (183) | 8 / 0.8 |
| 190 | Raw Poultry | Chickens and Highland Ducks (Phase C) | 2 / 0.3 |
| 191 | Roast Poultry | Rose Kiln: Raw Poultry (190) | 6 / 0.6 |
| 192 | Cooked Trout | Rose Kiln: Loch Trout (46) | 5 / 0.6 |
| 193 | Fried Egg | Rose Kiln: Egg (154) | 4 / 0.5 |

Changed: 147 is now shown as Barley Bread (key `bread` unchanged). Raw Mutton and Raw Beef now roast to Roast
Mutton and Roast Beef instead of Highland Roast (47). Wooden Ladder (21) is passable and non-opaque; ladders use
the wooden rung tile (9,14) and Sea Ice (156) the frost tile (9,13), both painted in memory into empty cells.

## Added in Alpha v0.1.4

Items dropped by mobs (`data/RBI_loot_tables/mobs.rbis`). Their icons are painted in memory into their item
atlas cells (6..10, row 11) while those cells hold only the atlas filler; drawing real icons there in
`items_atlas.png` replaces them automatically.

| Id | Item | Source | Notes |
|---|---|---|---|
| 182 | Raw Mutton | Highland Baa | Food 2; roasts to Roast Mutton (188) in the Rose Kiln since v0.1.5 |
| 183 | Raw Beef | Highland Coo | Food 3; roasts to Roast Beef (189) since v0.1.5 |
| 184 | Coo Leather | Highland Coo | Material |
| 185 | Glow Dust | Wisp, dungeon and sky chests | Glows as a dropped item |
| 186 | Rose Crystal Shard | Wisp, rose crystal ore, sky islands, frozen-water fishing | Glows as a dropped item |

## Added in Alpha v0.1.3

Waterlogged blocks are separate block ids, so the world still stores one byte per block. A waterlogged block
is its dry block standing in a water source: it draws the dry block's shape plus the water around it, counts as
a water source for flowing water, and turns back into its dry block (scooped with an empty bucket) or into a
water source (broken, dropping the dry item).

| Id | Block | Dry block | Atlas tile | Notes |
|---|---|---|---|---|
| 173 | Waterlogged Timber Slab | 65 | 4,0 | Pier landing steps at sea level |
| 174 | Waterlogged Timber Fence | 67 | 4,0 | Pier pilings under water |
| 175 | Waterlogged Highland Lantern | 82 | 14,10 | Still glows under water |
| 176 | Waterlogged Timber Stairs | 53 | 4,0 | |
| 177 | Waterlogged Vertical Slab | 52 | 4,0 | |
| 178 | Waterlogged Fence Gate | 68 | 4,0 | |
| 179 | Cobblestone Slab | - | 0,1 | New dry block. Craft 3 Cobblestone in a row for 6 |
| 180 | Waterlogged Cobblestone Slab | 179 | 0,1 | |
| 181 | Waterlogged Slate Wall | 66 | 1,0 | |

How to get one: place a slab, fence, gate, stairs, wall or lantern into a water source, or pour a Loch Water
Bucket (77) onto one. Waterlogged ids are not in the creative list.

Also changed in v0.1.3: placed **Heather (100)** draws the purple flower (terrain tile 10,13, copied at load time
from its item icon) instead of the green fern (14,1). Timber Slab (65) can now be crafted (3 planks in a row
for 6).

## Added in Alpha v0.1.2

| Id | Block | Atlas tile | Notes |
|---|---|---|---|
| 156 | Sea Ice | 8,1 | Frozen sea surface, iceberg shells. See-through: drawn in the translucent pass; solid blocks next to it always show |
| 157 | Packed Ice | 2,11 | Iceberg cores (opaque) |
| 158 | Barley Sprout | 9,5 | Barley crop stage 1 (was Heather Fern 100) |
| 159 | Young Barley | 11,5 | Barley crop stage 2 |
| 160 | Growing Barley | 13,5 | Barley crop stage 3 |
| 161 | Ripe Barley | 15,5 | Ripe crop (was Glowing Cave Lichen 95) and wild barley; drops Highland Wheat (155) |
| 162-164 | Pink / Blue / Yellow Coral | 14,8 / 1,11 / 2,10 | Coral Sea reefs and deep reef walls |
| 165 | Coral Fan | 4,14 | Underwater sprite on reef tops |
| 166 | Sea Grass | 10,12 | Underwater sprite on temperate and tropical sea floors |
| 167 | Kelp | 11,12 | Underwater sprite columns |
| 168 | Sea Clay | 1,14 | Temperate seabed patches, lake beds |
| 169 | Coal Ore | 2,2 | Common ore; drops Charcoal (27) |
| 170 | Highland Bedrock | 1,1 | World floor at Y -100; cannot be broken |
| 171 | Cobblestone | 0,1 | Dungeons and sea temple ruins |
| 172 | Mossy Cobblestone | 4,6 | Dungeons and sea temple ruins |

Coral fans, sea grass and kelp are *waterlogged*: water around them draws as if they were water, and the
player swims through them.

## Ids that older documents describe differently

| Id | In game | Older docs said |
|---|---|---|
| 8 | Rose Kiln | (39) |
| 14 | Storage Chest | (27) |
| 27 | Charcoal (item) | Storage Chest |
| 38 | Enchanting Table | (48 in the runestone engine) |
| 39 | Highland Magma | Rose Kiln |
| 40 | Oak Bookshelf | Paper / Tea Mug (Paper is item 143) |
| 42 | Bog Quicksand | Magma |
| 45 | Timber Post | Ice (Sea Ice is 156 since v0.1.2) |
| 65 | Timber Slab | Timber Fence (fence is 22 / 67) |

## Full table

| Id | Key | Name | Category | Placeable block |
|---|---|---|---|---|
| 1 | highland_grass | Highland Grass | Blocks | yes |
| 2 | valley_soil | Valley Soil | Blocks | yes |
| 3 | highland_slate | Highland Slate | Blocks | yes |
| 4 | timber_log | Timber Log | Natural Resources | yes |
| 5 | valley_leaves | Valley Leaves | Natural Resources | yes |
| 6 | loch_water | Loch Water | Natural Resources | yes |
| 7 | rose_crystal | Rose Crystal | Natural Resources | yes |
| 8 | rose_kiln | Rose Kiln | Machinery | yes |
| 9 | wild_rose | Wild Rose | Natural Resources | yes |
| 10 | timber_planks | Timber Planks | Building Materials | yes |
| 11 | crafting_table | Crafting Table | Machinery | yes |
| 12 | stick | Stick | Building Materials |  |
| 13 | rose_torch | Rose Torch | Decoration | yes |
| 14 | storage_chest | Storage Chest | Machinery | yes |
| 15 | wooden_pickaxe | Wooden Pickaxe | Tools |  |
| 16 | stone_pickaxe | Stone Pickaxe | Tools |  |
| 17 | rose_crystal_pickaxe | Rose Crystal Pickaxe | Tools |  |
| 18 | stone_axe | Stone Axe | Tools |  |
| 19 | stone_shovel | Stone Shovel | Tools |  |
| 20 | stone_sword | Stone Sword | Weapons |  |
| 21 | wooden_ladder | Wooden Ladder | Decoration |  |
| 22 | timber_fence | Timber Fence | Decoration | yes |
| 23 | valley_sapling | Valley Sapling | Natural Resources |  |
| 24 | highland_apple | Highland Apple | Food |  |
| 25 | smooth_stone | Smooth Stone | Building Materials | yes |
| 26 | clear_glass | Clear Glass | Building Materials | yes |
| 27 | charcoal | Charcoal | Natural Resources |  |
| 28 | baked_apple | Baked Apple | Food |  |
| 29 | highland_bed | Highland Bed | Decoration | state: flag 4 + direction 0..3 (foot to head), on both halves |
| 30 | heather_wool | Heather Wool | Building Materials | yes |
| 31 | highland_bed_head | Highland Bed Head | Decoration |  |
| 32 | highland_snow | Highland Snow | Natural Resources | yes |
| 33 | timber_door | Timber Door | Decoration |  |
| 34 | highland_lever | Highland Lever | Redstone |  |
| 35 | rose_dust | Rose Dust | Redstone |  |
| 36 | timber_door_open | Timber Door (Open) | Decoration |  |
| 37 | highland_lever_on | Highland Lever (On) | Redstone |  |
| 38 | rose_enchanting_table | Rose Enchanting Table | Machinery |  |
| 39 | highland_magma | Highland Magma | Natural Resources | yes |
| 40 | oak_bookshelf | Oak Bookshelf | Decoration |  |
| 41 | highland_backpack | Highland Backpack | Transport |  |
| 42 | bog_quicksand | Bog Quicksand | Natural Resources | yes |
| 43 | log_turner | Log Turner | Tools |  |
| 44 | iron_grate | Iron Grate | Decoration | yes |
| 45 | timber_post | Timber Post | Decoration | yes |
| 46 | loch_trout | Loch Trout | Fishing |  |
| 47 | highland_roast | Highland Roast | Food |  |
| 48 | corundum_cluster | Corundum Cluster | Natural Resources | yes |
| 49 | crystal_lamp | Crystal Lamp | Decoration | yes |
| 50 | bottled_cloud | Bottled Cloud | Decoration |  |
| 51 | sky_cloud | Sky Cloud | Building Materials | yes |
| 52 | timber_vertical_slab | Timber Vertical Slab | Decoration | yes |
| 53 | timber_stairs | Timber Stairs | Decoration | yes |
| 54 | tiny_potato | Tiny Potato | Natural Resources | yes |
| 55 | iron_rod_breaker | Iron Rod Breaker | Redstone | yes |
| 56 | rose_pickarang | Rose Pickarang | Tools |  |
| 57 | gravisand | Gravisand | Natural Resources | yes |
| 58 | stone_brick_lamp | Stone Brick Lamp | Decoration | yes |
| 59 | hollow_timber_log | Hollow Timber Log | Natural Resources | yes |
| 60 | highland_jukebox | Highland Jukebox | Decoration | yes |
| 61 | timber_stool | Timber Stool | Decoration | yes |
| 62 | paper_lantern | Paper Lantern | Decoration | yes |
| 63 | golden_thatch | Golden Thatch | Building Materials | yes |
| 64 | feeding_trough | Feeding Trough | Machinery | yes |
| 65 | timber_slab | Timber Slab | Decoration | yes |
| 66 | slate_wall | Slate Wall | Decoration | yes |
| 67 | timber_fence_variant | Timber Fence | Decoration | yes |
| 68 | timber_fence_gate | Timber Fence Gate | Decoration |  |
| 69 | clear_glass_pane | Clear Glass Pane | Decoration | yes |
| 70 | timber_ladder | Timber Ladder | Decoration |  |
| 71 | timber_fence_gate_open | Timber Fence Gate (Open) | Decoration |  |
| 72 | highland_campfire | Highland Campfire | Machinery | yes |
| 73 | timber_signpost | Timber Signpost | Decoration |  |
| 74 | highland_longbow | Highland Longbow | Weapons |  |
| 75 | rose_arrows | Rose Arrows | Weapons |  |
| 76 | highland_bucket | Highland Bucket | Tools |  |
| 77 | loch_water_bucket | Loch Water Bucket | Tools |  |
| 78 | wayfinder_compass | Wayfinder Compass | Tools |  |
| 79 | highland_shears | Highland Shears | Tools |  |
| 80 | rose_quartz_clock | Rose Quartz Clock | Tools |  |
| 81 | rose_spyglass | Rose Spyglass | Tools |  |
| 82 | highland_lantern | Highland Lantern | Decoration |  |
| 83 | deep_cobalt_ore | Deep Cobalt Ore | Natural Resources | yes |
| 84 | deep_amethyst_ore | Deep Amethyst Ore | Natural Resources | yes |
| 85 | cobalt_ingot | Cobalt Ingot | Building Materials |  |
| 86 | highland_amethyst | Highland Amethyst | Natural Resources |  |
| 87 | rose_gold_ingot | Rose Gold Ingot | Building Materials |  |
| 88 | tinker_station | Tinker Station | Machinery |  |
| 89 | cobalt_vein_hammer | Cobalt Vein Hammer | Tools |  |
| 90 | amethyst_excavator | Amethyst Excavator | Tools |  |
| 91 | rose_gold_cleaver | Rose Gold Cleaver | Weapons |  |
| 92 | infernal_loot_bag | Infernal Loot Bag | Miscellaneous |  |
| 93 | rose_gold_charm | Rose Gold Charm | Miscellaneous |  |
| 94 | lush_cave_moss | Lush Cave Moss | Natural Resources | yes |
| 95 | glowing_cave_lichen | Glowing Cave Lichen | Natural Resources | yes |
| 96 | sulfur_stone | Sulfur Stone | Natural Resources | yes |
| 97 | cherry_blossom_leaves | Cherry Blossom Leaves | Natural Resources | yes |
| 98 | highland_gravel | Highland Gravel | Natural Resources | yes |
| 99 | loch_sugar_reeds | Loch Sugar Reeds | Farming | yes |
| 100 | heather_fern | Heather Fern | Farming | yes |
| 101 | highland_berry_bush | Highland Berry Bush | Farming | yes |
| 102 | sweet_roseberries | Sweet Roseberries | Food |  |
| 103 | wooden_axe | Wooden Axe | Tools |  |
| 104 | wooden_shovel | Wooden Shovel | Tools |  |
| 105 | wooden_sword | Wooden Sword | Weapons |  |
| 106 | wooden_hoe | Wooden Hoe | Tools |  |
| 107 | stone_hoe | Stone Hoe | Tools |  |
| 108 | iron_pickaxe | Iron Pickaxe | Tools |  |
| 109 | iron_axe | Iron Axe | Tools |  |
| 110 | iron_shovel | Iron Shovel | Tools |  |
| 111 | iron_sword | Iron Sword | Weapons |  |
| 112 | iron_hoe | Iron Hoe | Tools |  |
| 113 | gold_pickaxe | Gold Pickaxe | Tools |  |
| 114 | gold_axe | Gold Axe | Tools |  |
| 115 | gold_shovel | Gold Shovel | Tools |  |
| 116 | gold_sword | Gold Sword | Weapons |  |
| 117 | gold_hoe | Gold Hoe | Tools |  |
| 118 | rose_crystal_axe | Rose Crystal Axe | Tools |  |
| 119 | rose_crystal_shovel | Rose Crystal Shovel | Tools |  |
| 120 | rose_crystal_sword | Rose Crystal Sword | Weapons |  |
| 121 | rose_crystal_hoe | Rose Crystal Hoe | Tools |  |
| 122 | iron_helmet | Iron Helmet | Armor |  |
| 123 | iron_chestplate | Iron Chestplate | Armor |  |
| 124 | iron_leggings | Iron Leggings | Armor |  |
| 125 | iron_boots | Iron Boots | Armor |  |
| 126 | gold_helmet | Gold Helmet | Armor |  |
| 127 | gold_chestplate | Gold Chestplate | Armor |  |
| 128 | gold_leggings | Gold Leggings | Armor |  |
| 129 | gold_boots | Gold Boots | Armor |  |
| 130 | rose_crystal_helmet | Rose Crystal Helmet | Armor |  |
| 131 | rose_crystal_chestplate | Rose Crystal Chestplate | Armor |  |
| 132 | rose_crystal_leggings | Rose Crystal Leggings | Armor |  |
| 133 | rose_crystal_boots | Rose Crystal Boots | Armor |  |
| 134 | wool_helmet | Highland Wool Helmet | Armor |  |
| 135 | wool_chestplate | Highland Wool Chestplate | Armor |  |
| 136 | wool_leggings | Highland Wool Leggings | Armor |  |
| 137 | wool_boots | Highland Wool Boots | Armor |  |
| 138 | flint_and_steel | Flint And Steel | Tools |  |
| 139 | fishing_rod | Fishing Rod | Fishing |  |
| 140 | string | String | Building Materials |  |
| 141 | flint | Flint | Natural Resources |  |
| 142 | feather | Feather | Natural Resources |  |
| 143 | paper | Paper | Building Materials |  |
| 144 | book | Book | Building Materials |  |
| 145 | sugar | Sugar | Food |  |
| 146 | cake | Cake | Food |  |
| 147 | bread | Barley Bread | Food |  |
| 148 | berry_pie | Highland Berry Pie | Food |  |
| 149 | berry_stew | Roseberry Stew | Food |  |
| 150 | bowl | Bowl | Decoration |  |
| 151 | trapdoor | Trapdoor | Decoration |  |
| 152 | painting | Painting | Decoration |  |
| 153 | milk_bucket | Milk Bucket | Food |  |
| 154 | egg | Egg | Farming |  |
| 155 | wheat | Highland Wheat | Farming |  |
| 156 | ice | Sea Ice | Natural Resources | yes |
| 157 | packed_ice | Packed Ice | Natural Resources | yes |
| 158 | barley_sprout | Barley Sprout | Farming | yes |
| 159 | barley_young | Young Barley | Farming | yes |
| 160 | barley_growing | Growing Barley | Farming | yes |
| 161 | barley_ripe | Ripe Barley | Farming | yes |
| 162 | coral_pink | Pink Coral | Natural Resources | yes |
| 163 | coral_blue | Blue Coral | Natural Resources | yes |
| 164 | coral_yellow | Yellow Coral | Natural Resources | yes |
| 165 | coral_fan | Coral Fan | Decoration | yes |
| 166 | sea_grass | Sea Grass | Natural Resources | yes |
| 167 | kelp | Kelp | Natural Resources | yes |
| 168 | clay | Sea Clay | Natural Resources | yes |
| 169 | coal_ore | Coal Ore | Natural Resources | yes |
| 170 | bedrock | Highland Bedrock | Blocks | yes |
| 171 | cobblestone | Cobblestone | Blocks | yes |
| 172 | mossy_cobblestone | Mossy Cobblestone | Blocks | yes |
| 173 | waterlogged_timber_slab | Waterlogged Timber Slab | Decoration | yes |
| 174 | waterlogged_timber_fence | Waterlogged Timber Fence | Decoration | yes |
| 175 | waterlogged_highland_lantern | Waterlogged Highland Lantern | Decoration | yes |
| 176 | waterlogged_timber_stairs | Waterlogged Timber Stairs | Decoration | yes |
| 177 | waterlogged_timber_vertical_slab | Waterlogged Vertical Slab | Decoration | yes |
| 178 | waterlogged_fence_gate | Waterlogged Fence Gate | Decoration | yes |
| 179 | cobblestone_slab | Cobblestone Slab | Blocks | yes |
| 180 | waterlogged_cobblestone_slab | Waterlogged Cobblestone Slab | Blocks | yes |
| 181 | waterlogged_slate_wall | Waterlogged Slate Wall | Blocks | yes |
| 182 | raw_mutton | Raw Mutton | Food |  |
| 183 | raw_beef | Raw Beef | Food |  |
| 184 | leather | Coo Leather | Natural Resources |  |
| 185 | glow_dust | Glow Dust | Natural Resources |  |
| 186 | rose_crystal_shard | Rose Crystal Shard | Natural Resources |  |
| 187 | highland_porridge | Highland Porridge | Food |  |
| 188 | roast_mutton | Roast Mutton | Food |  |
| 189 | roast_beef | Roast Beef | Food |  |
| 190 | raw_poultry | Raw Poultry | Food |  |
| 191 | roast_poultry | Roast Poultry | Food |  |
| 192 | cooked_trout | Cooked Trout | Food |  |
| 193 | fried_egg | Fried Egg | Food |  |
| 194 | rose_glass | Rose Glass | Building Materials | yes |
| 195 | highland_bricks | Highland Bricks | Building Materials | yes |
| 196 | sulfur_crystal | Sulfur Crystal | Natural Resources |  |
| 197 | blank_runestone | Blank Runestone | Natural Resources |  |
| 198 | rune_loch_lung | Runestone: Loch Lung | Tools |  |
| 199 | rune_crag_climber | Runestone: Crag Climber | Tools |  |
| 200 | rune_shepherds_charm | Runestone: Shepherd's Charm | Tools |  |
| 201 | rune_feather_fall | Runestone: Feather Fall | Tools |  |
| 202 | wooden_currach | Wooden Currach | Transport |  |
| 203 | reed_snorkel | Reed Snorkel | Tools |  |
| 204 | rose_glass_diving_helm | Rose-Glass Diving Helm | Tools |  |
| 205 | parchment_map | Parchment Map | Tools |  |
| 206 | book_and_quill | Book & Quill | Tools |  |
| 207 | signed_journal | Signed Journal | Tools |  |
| 208 | cake_block | Cake | Food | yes |
| 209 | cake_block_6 | Cake | Food | yes |
| 210 | cake_block_5 | Cake | Food | yes |
| 211 | cake_block_4 | Cake | Food | yes |
| 212 | cake_block_3 | Cake | Food | yes |
| 213 | cake_block_2 | Cake | Food | yes |
| 214 | cake_block_1 | Cake | Food | yes |
| 215 | bone | Bone | Natural Resources |  |
| 216 | heather_dye | Heather Dye | Decoration |  |
| 217 | berry_dye | Berry Dye | Decoration |  |
| 218 | sulfur_dye | Sulfur Dye | Decoration |  |
| 219 | raw_venison | Raw Venison | Food |  |
| 220 | roast_venison | Roast Venison | Food |  |
| 221 | timber_wall_sign_n | Timber Wall Sign | Decoration | yes |
| 222 | timber_wall_sign_s | Timber Wall Sign | Decoration | yes |
| 223 | timber_wall_sign_w | Timber Wall Sign | Decoration | yes |
| 224 | timber_wall_sign_e | Timber Wall Sign | Decoration | yes |
| 225 | mycelium | Mycelium | Natural Resources | yes |
| 226 | red_mushroom_cap | Red Mushroom Cap | Natural Resources | yes |
| 227 | brown_mushroom_cap | Brown Mushroom Cap | Natural Resources | yes |
| 228 | mushroom_stem | Mushroom Stem | Natural Resources | yes |
| 229 | sandstone | Sandstone | Building Materials | yes |
| 230 | lily_pad | Lily Pad | Decoration | yes |
| 231 | climbing_vines | Climbing Vines | Decoration | yes |
| 232 | peat | Peat | Natural Resources | yes |
| 233 | scrub_bush | Scrub Bush | Decoration | yes |
| 234 | red_toadstool | Red Toadstool | Farming | yes |
| 235 | brown_toadstool | Brown Toadstool | Farming | yes |
| 236 | marshdust_ore | Marshdust Ore | Natural Resources | yes |
| 237 | marshdust | Marshdust | Redstone | yes |
| 238 | marshdust_torch | Marshdust Torch | Redstone | yes |
| 239 | marshdust_repeater | Marshdust Repeater | Redstone | yes |
| 240 | slate_button | Button | Redstone | yes |
| 241 | pressure_plate | Stone Pressure Plate | Redstone | yes |
| 242 | heavy_slate_door | Heavy Slate Door | Redstone | yes |
| 243 | trapdoor_block | Trapdoor | Decoration | yes |
| 244 | marsh_lamp | Marsh Lamp | Redstone | yes |
| 245 | monster_cage | Monster Cage | Redstone | no |
| 246 | rail | Rail | Redstone | yes |
| 247 | cobweb | Cobweb | Decoration | yes |
| 248 | piston | Piston | Redstone | yes |
| 249 | piston_head | Piston Head | Redstone | no |
| 250 | hopper | Hopper | Redstone | yes |
| 251 | dispenser | Dispenser | Redstone | yes |
| 252 | daylight_sensor | Daylight Sensor | Redstone | yes |
| 253 | sulfur_blasting_charge | Sulfur Blasting Charge | Redstone | yes |
| 254 | slate_speleothem | Slate Stalactite | Decoration | yes |
| 255 | slate_megalith | Slate Megalith | Building Materials | yes |
| 324 | dark_slate_roof | Dark Slate Roof | Decoration | yes |
| 325 | mossy_slate_roof | Mossy Slate Roof | Decoration | yes |
| 326 | barley_thatch_roof | Golden Barley Thatch Roof | Decoration | yes |
| 327 | chiseled_runic_slate | Chiseled Runic Slate | Decoration | yes |
| 328 | fluted_stone_pillar | Fluted Stone Pillar | Decoration | yes |
| 329 | stone_battlement | Stone Battlement | Decoration | yes |
| 330 | wrought_iron_chandelier | Wrought-Iron Chandelier | Decoration | yes |
| 331 | wall_sconce | Wall Sconce | Decoration | yes |
| 332 | stained_rose_glass_heather_purple | Heather Purple Stained Rose Glass | Decoration | yes |
| 333 | stained_rose_glass_berry_red | Berry Red Stained Rose Glass | Decoration | yes |
| 334 | stained_rose_glass_sulfur_yellow | Sulfur Yellow Stained Rose Glass | Decoration | yes |
| 335 | stained_rose_glass_sea_cyan | Sea Cyan Stained Rose Glass | Decoration | yes |
| 336 | stained_rose_glass_peat_amber | Peat Amber Stained Rose Glass | Decoration | yes |
| 337 | stained_glass_pane_heather_purple | Heather Purple Stained Glass Pane | Decoration | yes |
| 338 | stained_glass_pane_berry_red | Berry Red Stained Glass Pane | Decoration | yes |
| 339 | stained_glass_pane_sulfur_yellow | Sulfur Yellow Stained Glass Pane | Decoration | yes |
| 340 | stained_glass_pane_sea_cyan | Sea Cyan Stained Glass Pane | Decoration | yes |
| 341 | stained_glass_pane_peat_amber | Peat Amber Stained Glass Pane | Decoration | yes |
| 342 | item_frame | Item Frame | Decoration | yes |
| 343 | armor_stand | Armor Stand | Decoration | yes |
| 344 | weapon_rack | Weapon Rack | Decoration | yes |
| 345 | wooden_barrel | Wooden Barrel | Decoration | yes |
| 346 | large_crate | Large Crate | Decoration | yes |
| 347 | peat_amber_dye | Peat Amber Dye | Decoration | no |
| 348 | veil_coffer | Veil Coffer | Decoration | yes |
| 349 | basalt | Basalt | Building Materials | yes |
| 350 | granite | Granite | Building Materials | yes |
| 351 | calcite | Calcite | Building Materials | yes |
| 352 | dark_slate_bricks | Dark Slate Bricks | Building Materials | yes |
| 353 | budding_rose_crystal | Budding Rose Crystal | Natural Resources | no |
| 354 | budding_corundum | Budding Corundum | Natural Resources | no |
| 355 | rose_crystal_cluster | Rose Crystal Cluster | Natural Resources | yes |
| 356 | marshdust_cluster | Marshdust Cluster | Natural Resources | yes |
| 357 | gorse | Gorse | Decoration | yes |
| 358 | bluebells | Bluebells | Decoration | yes |
| 359 | thistle | Thistle | Decoration | yes |
| 360 | golden_leaf_litter | Golden Leaf Litter | Decoration | yes |
| 361 | silver_birch_log | Silver Birch Log | Building Materials | yes |
| 362 | dwarven_mattock | Dwarven Mattock | Tools | yes |
| 363 | dwarven_war_axe | Dwarven War Axe | Weapons | yes |
| 364 | treasury_key | Treasury Key | Tools | yes |
| 365 | music_disc_dwarven_echoes | Music Disc: Dwarven Echoes | Miscellaneous | yes |
| 366 | music_disc_peat_and_rain | Music Disc: Peat & Rain | Miscellaneous | yes |
| 367 | music_disc_currach_waltz | Music Disc: Currach Waltz | Miscellaneous | yes |
| 368 | music_disc_glassmakers_lullaby | Music Disc: Glassmaker's Lullaby | Miscellaneous | yes |
| 369 | music_disc_baa_in_the_heather | Music Disc: Baa in the Heather | Miscellaneous | yes |
| 370 | music_disc_northern_lights | Music Disc: Northern Lights | Miscellaneous | yes |
| 371 | rope_coil | Rope Coil | Tools | yes |
| 372 | grappling_hook | Grappling Hook | Tools | yes |
| 373 | waystone_lift | Waystone Lift | Decoration | yes |
| 374 | depth_slice_map | Depth-Slice Map | Tools | yes |
| 375 | obsidian | Obsidian | Building Materials | yes |
| 376 | highland_ash | Highland Ash | Building Materials | yes |
| 377 | highland_glider | Highland Glider | Tools | yes |
| 378 | wind_skiff | Wind Skiff | Transport | yes |
| 379 | lightning_rod | Lightning Rod | Redstone | yes |
| 380 | storm_core | Storm Core | Miscellaneous | no |
| 381 | citadel_brick | Citadel Brick | Building Materials | yes |
| 382 | wisp_mote | Wisp Mote | Miscellaneous | no |
