# Saves and Formats

Realms live in the per-OS data folder (or next to the program in portable mode).

| File | Format |
|---|---|
| `region/*.rbiregionxlav` | magic `RBIXLAV1`, paletted sections with absolute Y, CRC32, atomic write (v0.1.18) |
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
