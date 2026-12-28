# Blocks, Names and Ids (The Flattening)

Alpha v0.1.170 gave blocks room to grow. This page covers how a block is stored, what every block is called, and
how a realm keeps its blocks safe if ids ever change.

## Why it was needed

From the first alpha, a block in the world was one byte: ids 0 to 255. By v0.1.13 every byte was taken. After that,
new blocks were made as *states* of old ones: Eon Marble is a state of Smooth Stone, a barrel is a state of Timber
Planks, and so on. That worked, but every new block meant a new special case in the drawing, digging and dropping
code.

## Two layers in every chunk

A chunk now keeps two layers for each section:

| Layer | Holds | Size |
|---|---|---|
| bytes (`Chunk.sections`) | the legacy block, 0..255, exactly as before | 1 byte a block, always |
| flattened ids (`Chunk.ext`) | a block id above 255, or 0 for "use the byte" | 2 bytes a block, only in sections that have one |

A cell that holds a **flattened block** keeps its full id in the second layer. Its byte holds the block's
**carrier**: a legacy block that behaves the same way. The first flattened blocks are stonework, and their carrier is
Smooth Stone (25): solid, opaque, digs with a pickaxe, sounds like stone.

This is what keeps old code safe. Hundreds of places in the game read only the byte. They go on seeing a plain stone
cube where a flattened block stands, so collisions, light, digging speed, mob pathing and every other old check behave
correctly. The places that need the real block read the full id instead:

- drawing (the block's own faces)
- dropping (the block drops itself however it was broken: by hand, an explosion, the pickarang or the abyss tools)
- picking (middle click)
- names and commands
- saving
- co-op and LAN
- pistons (a pushed flattened block stays itself)

A flattened block's id is also its item id. They start at **772**, one past the last item of v0.1.169, and go up to
65,535. Like every id in Marshintine, they are append-only: an id is never reused or renumbered.

## Names

Every block has a name, the same as its item's:

| Name | Block |
|---|---|
| `marshintine:highland_grass` | 1 |
| `marshintine:smooth_stone` | 25 |
| `marshintine:drystane` | 772 (flattened) |
| `marshintine:wooden_barrel` | 345: its own id since v0.1.173 (stored as Timber Planks (10) in state 1) |
| `marshintine:timber_stairs[129]` | Timber Stairs (53) in state 129: any other state takes brackets |
| `marshintine:block_151` | an old id that shares its key with the item that replaced it, named by number |

Plain numbers work wherever a name does: `25`, `25:1` (block 25, state 1), `772`, `349` (Basalt's own id). The `marshintine:` part can be
left out. Mods and data packs name their blocks in their own namespace (`mymod:thing`).

## Commands

| Command | Does |
|---|---|
| `/setblock x y z block` | puts one block, e.g. `/setblock ~ ~-1 ~ marshintine:drystane` |
| `/fill x1 y1 z1 x2 y2 z2 block [replace other]` | fills a box (at most 32 x 32 x 32 = 32,768 blocks), optionally changing only one kind of block |
| `/blockat x y z` | says what stands there, by name and id |

`~` means where you stand, and `~2` / `~-1` are offsets from it. `/setblock` and `/fill` are cheats, so they are locked
in a Single Life realm. On a co-op guest they go to the host.

## The realm's palette

Each realm keeps `blocks.palette` in its folder: every block id the game knows, with its name, as it was when the realm
was last opened.

```
format 1
1 marshintine:highland_grass
...
772 marshintine:drystane
773 marshintine:drystane_coping
```

When a realm opens, its palette is checked against the game's:

1. **Nothing changed** (the normal case): the palette is rewritten and play goes on. An older realm without a palette
   gets one, and none of its blocks are touched.
2. **A flattened block's name now has a different id**: every region file (the Old Valley and every dimension) is first
   copied to `backups/pre_palette_<date>_<time>/`, then each region is rewritten with the new ids, and the palette is
   brought up to date. The log says how many ids moved and where the backup is.
3. **A name this build doesn't know** (a block from a newer version or a removed pack): it keeps its id, and it is
   drawn and behaves as its carrier. Opened again in a build that knows it, it comes back as itself.

Legacy ids 0..255 never move. If a saved legacy name ever differs from today's, it is logged as a warning.

Ids are append-only, so today step 2 never happens. The palette is the safety net that will let ids be reorganised
later without scrambling anyone's world.

## Saving

Region files (`.rbiregionxlav`) always stored a palette of whole `int` ids for each section, so the format didn't
change. A flattened block is saved as its own id, and its carrier byte is never written. A chunk without flattened
blocks saves exactly as before. Builds older than v0.1.170 refuse a region that contains an id above 255 (they log
"needs a newer build") rather than misreading it.

Since v0.1.174 regions are `.rbiregionxli` (see [Saves and Formats](Saves-and-Formats.md)): every block is saved by its own
id, so an unstated block is saved as itself (349 for Basalt) with its own state, not as its host.

## Co-op and LAN

The co-op protocol went to **3**: block changes carry a 16-bit id, and a chunk sent to a guest carries its flattened
ids after its sections. A guest and host on different protocols are told to update to the same version. LAN block
packets for flattened blocks use their own packet type (4), so older LAN peers ignore them.

## The first flattened blocks

Highland stonework, all original art painted in memory into terrain extension tiles 256..263:

| Id | Name | Craft |
|---|---|---|
| 772 | Drystane | Highland Slate and gravel, two of each, crossed in a 2 x 2: 4 |
| 773 | Drystane Coping | 3 Drystane in a row: 3 |
| 774 | Granite Setts | 4 Granite: 4 |
| 775 | Whinstone Ashlar | Basalt and Highland Slate, two of each, crossed: 4 (four basalt alone already make Dark Slate Bricks) |
| 776 | Sandstone Ashlar | 4 Sandstone: 4 |
| 777 | Mossy Drystane | Drystane and Lush Cave Moss side by side: 1 |

## The Great Unstating (v0.1.173)

Before the Flattening there was no room for new ids, so 171 blocks were packed into the states of 18 host blocks:
Basalt was Smooth Stone in state 3, the Wooden Barrel was Timber Planks in state 1, every coloured torch was a Rose
Torch with its colour in the top four bits of its state. Smooth Stone alone had used 161 of its 256 states.

Now each of those blocks has an id of its own, and it is simply its item's id:

| Block | Its own id | Stored as |
|---|---|---|
| Basalt | 349 | Smooth Stone (25) state 3 |
| Carved Pumpkin | 454 | Smooth Stone states 55..58, one per way it faces |
| Wooden Barrel | 345 | Timber Planks (10) state 1 |
| Gold Torch | 756 | Rose Torch (13) states 48..63: the colour, then how it is mounted |
| Silver Birch Log | 361 | Timber Log (4) states 4..7: the log's axis |
| Dark Slate Roof | 324 | Timber Stairs (53) states 128..143: the roof's shape and facing |

- **Everywhere a block is named or numbered, it is itself.** `/setblock ~ ~ ~ 349` and `/setblock ~ ~ ~ basalt` both
  place Basalt; `/blockat` says `BASALT (349, STORED AS 25:3)`; the F3 screen shows `marshintine:basalt (ID: 349)`.
  `/fill ... replace carved_pumpkin` replaces every way it faces, and `replace smooth_stone` leaves Basalt alone.
- **Its bracket is its own state:** `marshintine:carved_pumpkin[1]` is the carved pumpkin's state 1 (Smooth Stone 56).
- **Data packs and structures:** a structure palette naming `marshintine:basalt` now places Basalt. Before, it placed
  plain Smooth Stone, because a structure palette has no states.
- **RBIScript:** `game.get_block` answers with a block's own id, so `game.get_block(x, y, z) == game.id("basalt")`
  works, and `game.set_block(x, y, z, "basalt")` places it (it used to refuse).
- **The palette** (`blocks.palette`) lists every unstated block by its own id.
- **Nothing in a save changes.** In the world an unstated block is still its host and a state, so every behaviour
  written for it keeps working and no region needs converting. The XLI regions of v0.1.174 store these ids natively,
  in the same one-time conversion that moves realms to the new folder layout.
- A block owns the host's states from its own first state up to the next block's. State 0 is always the host itself.
  Beds (their colour is kept in the bed) and the old Trapdoor item (an alias) are not unstated.
- **No block is added as a state again.** New blocks are flattened.

## For code

- `InfiniteChunkWorld.setBlockId` / `getBlockId` / `getBlockIdIfLoaded` / `getFlatIfLoaded`. `setBlock(x, y, z, int)`
  sends a known flattened id to the second layer; an id nobody defined still wraps to a byte as it always did.
- `Chunk.id`, `Chunk.flat`, `Chunk.set(int)`, `Chunk.setFlat`.
- `MarshintineFlatBlocks`: definitions, carriers, tiles, recipes, and the drop record that makes every break path drop
  the real block once. A cell overwritten by another block (not cleared) never drops it, so nothing can be duplicated.
- `MarshintineBlockNames.nameOf` / `parse`, `MarshintineBlockPalette`, `MarshintineBlockCommands`.
- `MarshintineUnstated`: the unstated blocks (`all`, `get`, `idOf(host, state)`, `identity`, `resolve`), built from
  the item registry. `InfiniteChunkWorld.identityIfLoaded` gives a cell's identity; `setBlock`, `setBlockId`,
  `setBlock(..., id, state)` and `Chunk.set(int)` store an unstated id as its host and state.
- Tests: `V01170FlatteningTest` (63 checks), `V01173UnstatingTest` (30 checks).
