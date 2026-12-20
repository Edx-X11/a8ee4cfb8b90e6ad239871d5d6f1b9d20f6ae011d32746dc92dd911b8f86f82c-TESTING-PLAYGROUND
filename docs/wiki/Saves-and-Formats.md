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
