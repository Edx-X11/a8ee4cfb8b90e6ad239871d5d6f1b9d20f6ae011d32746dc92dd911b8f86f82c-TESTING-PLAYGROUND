# Saves and Formats

Realms live in the per-OS data folder (or next to the program in portable mode).

| File | Format |
|---|---|
| `region/*.rbiregionxlav` | magic `RBIXLAV1`, paletted sections with absolute Y, CRC32, atomic write (v0.1.18) |
| `blocks.palette` | every block id and its name when the realm was last opened; moved ids are converted after a backup (v0.1.170, see [Blocks, Names and Ids](Blocks-and-Ids.md)) |
| `region/*.rbiregionsxla` | older regions; read and migrated |
| `world.dat` | spawn, time, chests and tagged trailing sections (`BOAT`, `CART`, `GENV`, `DROP`, `PRST`, ...) |
| `players/<uuid>.dat` | one per player profile; `MarshintinePlayerData.VERSION` = 3 |
| `compendium/<uuid>.txt` | advancements, kills, biomes visited (v0.1.20) |

Rules: formats grow by **appending** tagged sections; readers stop harmlessly at an unknown tag; ids are
append-only; saved realms are never overwritten by migrations (old files are kept).

Wind Skiffs are stored as boats with a tagged heading (yaw + 3600), so the boat record did not change.

## Writing safely (v0.1.32)
Every save file is written whole to a `.tmp` beside it and then moved over the old one (atomically where the file
system allows): region files, `player.dat`, `world.dat`, `voidnet.dat`, `airships.dat`, the Compendium, the friends
list, `options.properties` and the realm's text files (`level.rbinbt`, `data/world_structures.rbinbt`,
`entities/entities.rbinbt`, `stats/advancements.rbinbt`, via `MarshintineRegionStorage.writeAtomic`). A crash
mid-save leaves the previous file whole.

`isLegacyRealm` decides whether a realm predates the current format by the `LEVEL_FORMAT_LINE` in `level.rbinbt`.
If that line is missing but the realm's `region/` folder holds `.rbiregionxlav` files, the level file is treated
as damaged and rewritten, and the realm opens normally.

Loading refuses bad data rather than crashing: magic numbers and CRC32 checks, bounded counts, non-finite positions
rejected, and inventory slots with a count outside 1..9999 emptied.

## Books, scrolls and signs (v0.1.143)

Books and journals are saved one per file under the realm's `books/` folder. Since v0.1.143 a book can carry three
optional trailing fields, written only when they differ from a plain book:

- `kind=1` marks a scroll (one tall page per side, drawn between wooden rods).
- `paper=<0..7>` and `ink=<0..7>` are dye indexes: heather, berry, sulfur, rose pink, sea cyan, peat amber, charcoal,
  bone. An index outside 0..7 loads as plain paper or ink.

An undyed book saves exactly as it did before, so older versions can still read it.

Sign text is stored as `facing|line1\nline2...`. A dyed sign stores `facing,colour|lines`, where `colour` is the same
dye index. Signs saved before v0.1.143 have no colour and keep their dark ink.

## Sealed scrolls (v0.1.144)

A sealed scroll in a chest is item 646 (Written Scroll) with a negative stack tag, the same way generated lore books
are stored. Its lore number is `EXT | payload << 3 | 5`, where family slot 5 of the second family set was never used
before. The payload is `seed22 << 4 | chart << 3 | dimension` (0 Highlands, 1 Misty Veil, 2 Hollow, 3 Sky, 4 Nexus).
The scroll is written out the first time it is opened, at the place where it is opened, and saved as an ordinary
book file (kind 1) from then on. Explorer's charts keep their map as a book stamp. Codes 12 to 22 in a stamp are the
other dimensions' chart colours.

## Waystations (v0.1.146)

Each realm folder holds two text files for the Worlds Waystones network:

- `waystations.txt`: one line per waystation, `id|dimension|x|y|z|woken|iconId|iconMeta|name`. The coordinates are
  the base block. `woken` is 1 once the waystation has been used. `iconId` and `iconMeta` record the block it
  stands on, which is the icon shown in the Worlds Waystones screen. A damaged line or a repeated id is skipped.
- `warp_scrolls.txt`: one line per bound warp scroll, `id|station|name`. A Warp Scroll (item 649) carries the
  scroll id as its stack tag. The line is removed when the scroll is used.

Names are at most 24 characters, and `|` and line breaks are stripped from them. Both files are written through a
temporary file and an atomic move.
