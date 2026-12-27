# Highland Masonry

*Since v0.1.160.* Cut any block of stone or wood into the shape you want: by hand with a chisel, part by part, or at a bench that makes slabs, stairs, walls, pillars and more of exactly that block.

![A small courtyard of shaped slate, smooth stone and timber](../screenshots/masonry-courtyard.jpg)

## The tools

| Item | Recipe | What it does |
|---|---|---|
| **Mason's Chisel** | Cobalt Ingot over a stick | Use on a block to cut away parts an eighth of a block a side. |
| **Fine-Point Hammer and Chisel** | Cobalt Ingot and Flint over 2 sticks | Cuts parts a sixteenth of a block a side, for fine work and lettering. |
| **Mason's Hammer** (v0.1.162) | 2 Cobalt Ingots over a stick | Strike a block (the attack button) to knock off exactly the part you aim at. Never digs. |
| **Bit Pouch** | 5 Coo Leather and String | Keeps the parts you cut, one stone or wood a pouch. |
| **Masonry Template** | Paper over Highland Slate (2) | Remembers a shape, or holds one of the eight runes. |
| **Mason's Bench** | 3 Smooth Stone over Slate, a Cobalt Ingot and Slate | Shapes stone, brick, earth and the like. |
| **Joiner's Bench** | 3 Timber Planks over a log, a Cobalt Ingot and a log | Shapes wood. |

**Chisels.** Use a chisel on the part of the block you want gone. Sneak and use it in the air to choose how much one cut takes: a single part, a small cube of parts (two a side), or the whole layer of the face you cut. The fine chisel can work a block the Mason's Chisel started; the Mason's Chisel on fine work cuts eight fine parts at once. A carving that is whole again turns back into the plain block.

**The Mason's Hammer** (v0.1.162). Strike a block of stone or wood and it knocks off exactly the part under your aim, one strike at a time. On a whole block it works in eighths; on a carving it works at the carving's own grain, so sixteenth work stays sixteenth work. It never digs, so holding the button down can't break what you've made. Sneak and use it in the air to choose a single part, a small cube or a whole layer, like the chisels.

**See the cut first** (v0.1.162). Holding a chisel or the hammer, a **gold outline** shows exactly the part (or cube, or layer) the next cut will take. Holding a Bit Pouch, a **blue outline** shows where the next part will go. The usual outline round a carved block fits its real shape: a slab's outline is half a block, a post's is a post.

![The Mason's Hammer aimed at a stone wall, the gold outline showing the part it will take](../screenshots/masonry-hammer.jpg)

**The Bit Pouch.** Carry one and the parts you cut go into it (a pouch keeps one material; carry more pouches for more). Use it on a carving of its material, or on the air beside a block, to set parts back. Sneak and use it on a whole block to crumble the block into it, or sneak and use it in the air to take a whole block back out once it holds 4096 sixteenth-parts.

**The Masonry Template.** Sneak and use it on a carving to remember the shape. Then use it on any block of stone or wood to cut that block the same way. A blank template used in the air turns through the **runes of the old standing stones** (Stane, Watter, Glen, Cairn, Haar, Fire, Kin, Road): use one on any face to cut that rune two sixteenths deep. The Slate Megalith and the Runestone take runes too. Sneak and use a template in the air to wipe it.

![Runes cut into sandstone and a slate megalith](../screenshots/masonry-runes.jpg)

## The benches

Lay a block in, pick a shape, take what it makes. Every shape is made of exactly the block you laid in, so there are stairs of every stone and wood.

![The Mason's Bench](../screenshots/masonry-bench-screen.jpg)

| Shape | From one block | | Shape | From one block |
|---|---|---|---|---|
| Slab | 2 | | Arch | 1 |
| Vertical slab | 2 | | Quarter | 4 |
| Stairs | 1 | | Slope | 2 |
| Outer corner stairs | 1 | | Cornice | 1 |
| Inner corner stairs | 1 | | Pillar | 1 |
| Wall | 2 | | Pillar base | 1 |
| Panel | 8 | | Pillar capital | 1 |
| Post | 8 | | | |

Shaped blocks place **turned to you**: stairs rise away from you, and a vertical slab or panel stands on the far side. They go **upside down** when you place them against the upper half of a side or under a ceiling. Stack pillars and end the column with a base and a capital. A shaped block you break comes back as itself.

![The two benches](../screenshots/masonry-benches.jpg)

## Stairs that join (v0.1.164)

Stairs placed from the benches face the way you look, and go upside down against the top half of a block or under a ceiling. They also join their neighbours the way Minecraft's do: a stair with a crossways stair behind it becomes an outer corner, one with a crossways stair in front an inner corner, so roofs and stairways go round corners by themselves. Neighbours re-shape when one is placed or broken; stairs only join others the same way up, and a corner breaks back into plain stairs. (Corner stairs made at the bench as corners keep their shape.)

![A hipped roof of joining stairs](../screenshots/masonry-stairs.jpg)

## Light and shade (v0.1.163)

Carvings take light like the rest of the world. A carving that covers its whole footprint (a slab, stairs, a panel lying flat) stops the sun, so a carved roof shades the room beneath it; posts, walls and anything with a gap right through let light past. Each face takes the light from the side it faces, so a slab's underside is as dim as the room below and its top is in the sun, and corners where parts meet (a stair's tread and riser, a carving against a wall) fall into soft shade.

![A carved roof shading the room beneath it](../screenshots/masonry-shade.jpg)

## Limits

- A chunk holds at most 1024 carved blocks.
- Containers, machines, grass, leaves, glass, water and the like can't be carved.
- A freehand carving you break gives back the whole blocks it still makes, and its odd parts go into a pouch you carry.

## Saving and co-op

Carved blocks live in the realm's `masonry/` folder: one compressed file for each 32 x 32 chunks of each world, written whole and then moved into place. Remembered template shapes are in `masonry/templates.txt`. Older versions of the game ignore the folder. In co-op every carving is shared with the other players as it changes, and players joining later receive them all.

## For developers

- `MarshintineMasonry`: the carve record (material, state, grain 8 or 16, shape number, one bit a part), the bench shapes (append-only), cutting, setting, templates, runes, aiming a ray at a part (`aim`), merged faces for the mesher (`faces`), collision boxes, the store and its files, co-op records.
- `MarshintineMasonryPlay`: the tools in play, placing shaped blocks, breaking. v0.1.162: `hammerFrame` (the hammer, every frame), `drawPreview` (the cut outline), `grainFor`.
- v0.1.162: `MarshintineMasonry.cutBounds` (what a cut takes), `bounds` (a carving's outline), `isItem` (747..753 and the hammer, 768).
- `MarshintineMasonryBench`: the bench screen. `MarshintineMasonryArt`: pictures, names, recipes.
- States of the shape host (255): 36 carved block, 37..40 Mason's Bench, 41..44 Joiner's Bench. Items 747..753, and 768 the Mason's Hammer.
- Showcase: `shaped x y z shape facing mat meta flip`, `runecut x y z rune faces mat meta`; a shot named `..._mason` (or `..._masonj`) shows a bench's screen.
- v0.1.163: `Carve.shades()` (a carving that stops the sun); in `MarshintineMeshBuilder`, `carvedShade` (sky tops and the flood), per-face light in `emitCarved`, corner shade `carveAo` / `partFilled`.
- Tests: `V01160MasonryTest`, `V01162HammerTest`, `V01163ShadeTest`.
