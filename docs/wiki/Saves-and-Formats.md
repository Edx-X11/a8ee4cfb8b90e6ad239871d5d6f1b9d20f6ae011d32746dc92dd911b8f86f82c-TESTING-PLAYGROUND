# Saves and Formats

Realms live in the per-OS data folder (or next to the program in portable mode).

## A realm's folder (v0.1.174)

```
<realm>/
  realm.rbinbt          the realm's label: format, layout, name, seed, version, height, last played
  gamerules.rbis        its game rules (RBIScript, one rule per line; edit it or use /gamerule)
  blocks.palette        every block id and its name when the realm was last opened
  datapacks/            its data packs
  players/              <uuid>.dat, one per player profile, and compendium/<uuid>.txt
  worlds/
    highlands/          regions/ (r.X.Z.rbiregionxli), entities/, structures/, stats/
    misty_veil/  hollow/  sky/  nexus/
  data/                 world.dat and the rest of the realm's state: maps/, books/, masonry/, far_lod/,
                        bees.txt, beds.txt, banners.txt, candles.txt, kilns.txt, smokeworks.txt, waystations.txt, nexus.txt,
                        voidnet.dat, airships.dat, id_palette.dat, scripts_state.properties ...
  backups/              copies made before any upgrade
```

Before v0.1.174 the Highlands *were* the realm folder, the other worlds sat inside it under `dimensions/`, and
around twenty files of realm state lay loose beside them. The first time an older realm is opened (in the game, by
a joining player's local copy, or by the server), it is moved:

1. **The whole realm is copied** to `backups/pre_layout_<time>/`, file for file. If the copy fails, nothing is
   touched and the realm opens as it was.
2. Every region is converted to `.rbiregionxli` and put in its world's `regions/` folder. A region that can't be
   read is reported and stays in the backup.
3. `level.rbinbt` becomes `realm.rbinbt` (with `layout=2`), the Compendium joins `players/`, and every other file
   of realm state goes to `data/`.

The game says in chat that the realm was moved and where the copy is. A realm that has been moved is never moved
again, and an old realm is never saved over in the new layout before it has been moved. Code finds its files
through `MarshintineRealmLayout` (`world`, `regions`, `data`, `dataDir`, `players`, `label`).

## Region files: .rbiregionxli (v0.1.174)

```
file    = header | index | payload | int crc32(header | index)
header  = "RBIXLI01" | int version (1) | int minY | int maxY | int chunkCount
index   = chunkCount x { short slot | int offset | int length | int crc32(blob) | long savedAt }
payload = one raw-deflated blob per chunk
```

A chunk blob holds its sections as palettes of **block ids** (a flattened block's id, an unstated block's own id such
as Basalt's 349, or a legacy id) and its state sections (an unstated block's state is its state within the block).
Compared with `.rbiregionxlav`:

- **A checksum per chunk.** A damaged chunk is skipped and reported; the rest of the region loads. Before, one
  bad byte lost all 1,024 chunks.
- **Saves write only what changed.** Each chunk is encoded and compared with the copy on disk; a region whose
  chunks are unchanged is not written at all, and unchanged chunks are copied across without being decoded.
- **Chunks can be found by the index alone**, which is what streaming uses (below).

Sections still carry their absolute Y, so a realm saved at one height loads into another.

| Older file | Read |
|---|---|
| `*.rbiregionxlav` (v0.1.18..v0.1.173) | converted to `.rbiregionxli` by the layout upgrade |
| `*.rbiregionsxla` (v0.1.2..v0.1.17) | converted the same way where no `.rbiregionxlav` existed |

| File | Format |
|---|---|
| `data/world.dat` | spawn, time, chests and tagged trailing sections (`BOAT`, `CART`, `GENV`, `DROP`, `PRST`, ...) |
| `players/<uuid>.dat` | one per player profile; `MarshintinePlayerData.VERSION` = 3 |
| `players/compendium/<uuid>.txt` | advancements, kills, biomes visited (v0.1.20) |
| `blocks.palette` | see [Blocks, Names and Ids](Blocks-and-Ids.md) |

Rules: formats grow by **appending** tagged sections; readers stop harmlessly at an unknown tag; ids are
append-only; saved realms are never overwritten by migrations (a full copy is made first).

Wind Skiffs are stored as boats with a tagged heading (yaw + 3600), so the boat record did not change.

## Streaming chunks (v0.1.176)

A realm no longer reads every saved chunk when it opens. `MarshintineRegionStorage.openRegions` gives the world a
`MarshintineChunkStream`, and a saved chunk is read from its region file the first time something asks for it
(walking up to it, a chunk loader, a co-op player, a command). Changed chunks that are far from you are saved and let
go, so memory follows what is around you rather than everything ever built.

- **Asking for a chunk.** `InfiniteChunkWorld.getOrCreateChunk` asks the stream before it generates anything, so a
  chunk with a saved copy is never generated fresh. The stream keeps the indexes of the last 12 regions it read
  (compressed blobs only) and checks each chunk's checksum; a damaged chunk is reported and generated again, as it
  was when realms were read whole.
- **Letting a chunk go.** Every 3 seconds the client lets go of chunks more than *render distance + 4* chunks away
  (never closer than 11 chunks, past the 160 blocks farms reach). An unchanged chunk simply leaves. A changed one is
  copied into the stream's *pending* list first, then saved on the save thread through `MarshintineRegionXli.save`.
  The dedicated server does the same beyond `keep_radius` from every player and the spawn. Chunks a chunk loader
  holds always stay.
- **Nothing in between is lost.** A chunk asked for while its write is still queued comes back from the pending
  copy. A write that fails (a locked file, a newer region) keeps the copy in memory; every full save writes it again,
  and opening the same world again takes it over. A region file that can't be read right now is not cached, so the
  next request tries again.
- **Water.** Flowing water is saved as air, so a chunk read back has its saved sources woken on the next fluid tick,
  as a whole realm's were when it opened.

`.rbiregionxlav` and `.rbiregionsxla` files still lying beside the new ones (the layout upgrade normally converts
them) are read whole when the realm opens, as before. Tools and tests that want every chunk at once use
`loadRegionsIntoWorld`.

## Writing safely (v0.1.32)
Every save file is written whole to a `.tmp` beside it and then moved over the old one (atomically where the file
system allows): region files, `player.dat`, `world.dat`, `voidnet.dat`, `airships.dat`, the Compendium, the friends
list, `options.properties` and the realm's text files (`realm.rbinbt`, each world's `structures/world_structures.rbinbt`,
`entities/entities.rbinbt` and `stats/advancements.rbinbt`, via `MarshintineRegionStorage.writeAtomic`). A crash
mid-save leaves the previous file whole.

`isLegacyRealm` decides whether a realm predates the current format by the `LEVEL_FORMAT_LINE` in `realm.rbinbt`
(or `level.rbinbt` in a realm not yet moved). If that line is missing but the realm has current regions, the label is
treated as damaged and rewritten, and the realm opens normally.

Loading refuses bad data rather than crashing: magic numbers and CRC32 checks, bounded counts, non-finite positions
rejected, and inventory slots with a count outside 1..9999 emptied.

## Books, scrolls and signs (v0.1.143)

Books and journals are saved one per file under the realm's `data/books/` folder (`books/` before v0.1.174). Since v0.1.143 a book can carry three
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
