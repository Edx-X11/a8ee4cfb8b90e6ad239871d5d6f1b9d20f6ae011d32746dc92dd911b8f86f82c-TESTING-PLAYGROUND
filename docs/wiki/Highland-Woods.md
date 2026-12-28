# Highland Woods (v0.1.178)

Three native trees of the Highlands, each with its own log, planks, leaves and sapling, and the Stonecrust Log of the
ancient woods. Every picture is painted at the atlas's full 64 px.

![A grove of Scots pine, rowan and alder](../screenshots/highland-woods.jpg)

## The trees

| Tree | Looks like | Grows in (new realms) |
|---|---|---|
| **Scots Pine** | tall and bare-trunked, a flat ragged crown of blue-green needles high up, short branches with tufts lower down; its bark flakes orange | Old Growth Woodland (3 trees in 5), Snowy Woodland, Windswept Crags |
| **Rowan** | small, silvery-barked, a round crown of feathery leaves hung with scarlet berries | Silver Birch Glades, Highland Meadows, Windswept Crags, Sleepy Valley |
| **Alder** | a straight trunk (sometimes two from one stool), a narrow oval crown of round dark leaves; cut, its wood is orange | beside burns and lochs, Peat Bogs, Mossy Tanglewood, Sleepy Valley |

They grow in realms made from this version on (generation 174). Older realms keep the land they had; you can still
plant the saplings there.

## Blocks and items

- **Logs** lie along the face you place them on, like the Timber Log: the cut end shows where the log's axis comes
  out. One log makes four planks. Logs burn in a kiln for charcoal and count as Timber Logs in any other recipe.
- **Planks** work wherever Timber Planks do: sticks, workbenches, chests, the Smokehouse, slabs and the rest.
- **Leaves** keep their own colours (they aren't tinted by the biome). Broken by hand or fallen, they drop their own
  saplings now and then; rowan leaves drop Rowan Berries, pine needles and alder leaves the odd stick. Shears keep
  the leaves themselves. They fall when no log is near, like the valley leaves.
- **Saplings** grow into their own tree on grass or dirt when there is room above (a Scots pine needs twelve clear
  blocks, an alder nine, a rowan six).
- **Rowan Berries** are a sharp little food for now; the Highland Larder will make more of them.
- **Stonecrust Log**: old pines fallen so long ago that stone and lichen have grown over them. Half the fallen logs in
  the Old Growth, Snowy and Redwood woods and the Mossy Tanglewood of new realms are stonecrust. Mined with a pickaxe;
  crafted from a Scots Pine Log and Mossy Cobblestone side by side.

## For developers

- `MarshintineWoods`: ids 920..931 (per species log, planks, leaves, sapling), 932 Rowan Berries, 933 Stonecrust Log;
  `register`, `recipe` / `asTimber` (called first in `BetaMenuSystem.matchBetaRecipe`), `leafDrops`, `build` / `grow`
  through a `Put`, `speciesFor` / `inChunk` for generation (gated by `GEN_VERSION` 174), `stonecrustHere` for the
  fallen logs.
- `MarshintineWoodsArt`: bark, cut ends, planks, cut-out leaves and saplings at any size; tiles 333..353.
- New flattened shapes: `SHAPE_LOG` (top = cut end, side = bark, bottom = the bark turned; `MarshintineFlatBlocks.logTile`
  picks by the axis in bits 0..1) and `SHAPE_SPRITE` (a crossed sprite). `FLAG_OWN_COLOUR` keeps leaves untinted.
- Showcase: `tree x y z species seed` grows a tree for a shot.
- Tests: `V01178HighlandWoodsTest`.
