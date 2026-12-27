# Glassworks

Alpha v0.1.171 added six kinds of glass and sixteen tints. Each comes as a block, a pane and a slab, alongside wrought
iron bars and copper bars that weather. All 75 are flattened blocks (see [Blocks, Names and Ids](Blocks-and-Ids.md)), and
every picture starts from the game's own glass texture.

## The glass

| Kind | Craft | Look |
|---|---|---|
| Rippled Glass | 2 Clear Glass stacked: 2 | soft bands of light wandering across the pane |
| Frosted Glass | Clear Glass + Gravisand: 1 | milky and grainy; the frame stays clear |
| Crown Glass | 5 Clear Glass in an X: 5 | a bullseye knot with rings round it |
| Diamond-Leaded Glass | 4 Clear Glass round a Cobalt Ingot: 4 | small diamond panes in dark lead strips (cames) |
| Reinforced Glass | 8 Clear Glass round an Iron Grate: 8 | a fine wire grid cast through it |
| Old Glass | Clear Glass + Charcoal: 1 | green, wavy and full of tiny bubbles (seeds) |
| Tinted Glass (16) | 8 Clear Glass round any dye: 8 | stained right through; the dye picks the nearest of the sixteen tints |

The sixteen tints are Bone White, Mist Grey, Slate Grey, Peat Black, Bog Brown, Rowan Red, Amber, Gorse Yellow, Bracken
Green, Pine Green, Loch Teal, Sky Blue, Lapis Blue, Heather Purple, Thistle Magenta and Bell Pink. Any of the game's 50
dyes works; each goes to the tint closest to its colour.

Every glass also comes as:

- **Panes**: 6 of a glass in two rows make 16. They join each other, the older panes and iron grates.
- **Slabs**: 3 in a row make 6. Half-height glass for skylights and see-through floors.

Glass, panes and slabs dig by hand like glass, sound like glass and drop themselves. All of them are see-through and
are drawn in the translucent pass. Two different kinds of glass side by side show the face between them; two of the same
kind join seamlessly.

## Bars

| Block | Craft |
|---|---|
| Wrought Iron Bars | 6 Cobalt Ingots in two rows: 16 |
| Copper Bars | 6 Copper Coins in two rows: 16 |

Bars join each other, panes, grates and walls the way the Iron Grate does, and they need a pickaxe.

**Copper weathers.** In loaded land, copper bars move on a stage about every two in-game days:
Copper, then Tarnished, then Weathered, then Verdigris.

- **Beeswax** stops it. Use Beeswax on the bars, or craft them with Beeswax, to get the waxed version of that stage.
- **An axe** takes the wax off; on unwaxed bars it scrapes them back one stage.

## How it's built

- `MarshintineGlassworks`: the definitions, the pictures, the recipes, weathering, waxing and scraping.
- **Carriers:** glass blocks stand on Clear Glass (26), panes on the Clear Glass Pane (69), slabs on the Cobblestone
  Slab (179, for its half height), and bars on the Iron Grate (44). Since v0.1.171 a flattened block can dig and sound
  like a different block from its carrier (`mineAs`, `soundAs`), so glass slabs dig by hand.
- **Textures:** the original glass face is read from the terrain sheet while it loads, and each kind is worked over it
  (frame and highlights kept). No atlas file is changed. The faces are terrain extension tiles 264..290.
- **Bigger atlases:** the atlases in memory grew to 64 rows, so items go up to 1096.
- **Tests:** `V01171GlassworksTest`.

## Glassworks II (v0.1.172)

### Copper for building

Every copper block below comes in four stages: Copper, Tarnished, Weathered and Verdigris. In loaded land each stage
lasts about two in-game days. Every stage has a waxed twin. Beeswax keeps a block as it is (use it on the block, or
craft the two together); an axe takes the wax off, or scrapes the copper back a stage. Doors weather as one, both halves
together, and doors and trapdoors keep the way they hang and whether they're open.

| Block | Craft |
|---|---|
| Block of Copper | 4 Copper Coins: 1 (breaks back into 4 coins). Nine coins still change up to a Silver-Plated coin |
| Cut Copper | 4 Blocks of Copper of one stage: 4 Cut Copper of that stage |
| Copper Glass | 8 Clear Glass round a Copper Coin: 8. Amber glass with copper drawn through it; it ages with the copper, to verdigris teal |
| Copper Glass Pane | 6 Copper Glass of one stage in two rows: 16 |
| Copper Door | 6 Copper Coins in two columns: 3. Opens by hand or by a Marshdust signal; a barred window up top |
| Copper Trapdoor | 2 Blocks of Copper side by side: 2. Opens by hand or by a signal |

Chests now hold a few more Copper Coins, until the Copper update brings ore.

### Glass doors and trapdoors

| Block | Craft | Opens |
|---|---|---|
| Timber Glass Door | 2 Clear Glass over 4 planks (two columns): 3 | by hand or a signal |
| Leaded Glass Door | 2 Diamond-Leaded Glass over 4 planks: 3 | by hand or a signal |
| Iron Glass Door | 2 Clear Glass over 4 Cobalt Ingots: 3 | only by a Marshdust signal |
| Timber Glass Trapdoor | plank, glass, plank in two rows: 2 | by hand or a signal |
| Iron Glass Trapdoor | Cobalt Ingot, glass, Cobalt Ingot in two rows: 2 | only by a Marshdust signal |

### More bars

Rose-Gold Bars (6 Rose Gold), Heartsteel Bars (6 Heartsteel) and Voidsilver Bars (6 Voidsilver Ingots), 16 each.
Rusted Iron Bars are Wrought Iron Bars with Rose Dust, one at a time, for ruins and cellars.

### Stairs, slabs and every other shape

The **Mason's Bench** now takes every flattened cube: all 22 glasses, copper glass, Blocks of Copper, Cut Copper and the
stonework. Lay one in and take it as any of the fifteen shapes, so there are glass stairs, cut copper stairs and slabs,
ashlar walls and the rest. Shapes of see-through glass draw see-through. Shapes keep the stage they were cut at; they
don't weather. Chisels and the hammer leave flattened blocks and their shapes alone for now.

### How it's built (II)

- `MarshintineGlassworks2`: the copper families, doors, trapdoors, bars, pictures and recipes. The weathering chains
  live in `MarshintineGlassworks` (`chain`, `nextStage`, `waxedOf`, `scrapedOf`), so any later copper block joins in.
- **Doors** stand on the Heavy Slate Door (242) and **trapdoors** on the Trapdoor (243). They place like those blocks
  (facing, two halves) and keep their own id; the `FLAG_HAND_OPEN` flag lets a click open them.
- **Flattened materials at the bench:** a shaped item marks a flattened material with tag bit `0x40000000`, with the id
  in the low 16 bits. A carved block's record keeps the full id.
- **Tests:** `V01172GlassworksTwoTest`.
