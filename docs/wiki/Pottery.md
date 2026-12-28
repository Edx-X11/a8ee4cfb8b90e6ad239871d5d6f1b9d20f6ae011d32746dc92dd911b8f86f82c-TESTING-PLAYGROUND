# Pottery and Flower Pots (v0.1.180)

You shape clay at the workbench, fire it in a kiln, then glaze or carve it. Every piece is a small 3D model you can set down, and a flower pot will hold any flower, sapling or fern.

![Glazed pots, carved urns and planted flower pots](../screenshots/pottery.jpg)

## Shaping clay

Each shape is crafted from Clay at the workbench. `C` is Clay and `·` is an empty slot.

| Piece | Shape |
|---|---|
| Unfired Pot | `C · C` over `C C C` (5 clay) |
| Unfired Jug | `· C ·` / `C · C` / `C C C` (6 clay) |
| Unfired Urn | `C · C` / `C · C` / `C C C` (7 clay) |
| Unfired Flower Pot | `C · C` over `· C ·` (3 clay) |

You can set an unfired piece down. **Fire it in a kiln** to turn it into **terracotta**.

## Glazes

A terracotta pot, jug, urn or flower pot and a dye, side by side, make the piece glazed in the nearest of eight glazes:

| Glaze | Look |
|---|---|
| Celadon | soft grey-green, finely crazed |
| Cobalt | deep blue that pools nearly black |
| Oxblood | dark copper red |
| Honey | amber |
| Tenmoku | near-black, breaking to rust where it runs thin |
| Ash White | warm white, crazed |
| Heather | muted purple |
| Sea Green | blue-green |

All glazes are glossy. They pool darker toward the foot and thin to bare clay at the rim. Charcoal gives tenmoku, and Bone White Dye gives ash white.

## Carving

Craft a **Potter's Knife** from Flint over a Stick. Set down an Unfired Pot or Unfired Urn, then use the knife on it. Each use carves the next design, and after the last design it goes back to plain:

1. **Knotwork**: two banded strands weaving over and under in turn.
2. **Spiral**: triple spirals.
3. **Beast**: a Pictish-style beast with a long snout, a lappet, and scroll joints at shoulder and hip.
4. **Stag**: a stag with branching antlers.
5. **Salmon**: a salmon with scales, fin and eye.

Each design is cut into the clay as a groove, with the lower edge catching the light and the upper edge in shadow. Break the carved piece (it drops as itself) and fire it to keep the carving. The knife lasts 64 cuts. All five designs are original drawings in the spirit of Pictish and Celtic work; none is copied from a real stone.

## Flower pots

Use a flower, sapling, fern, bush or toadstool on a **fired or glazed flower pot** to plant it. These all fit:

- the wild rose, gorse, bluebells and thistle
- the valley sapling, Scots pine, rowan and alder saplings
- heather fern, berry bush, scrub bush, loch sugar reeds, and the red and brown toadstools

Use the pot with an empty hand to take the plant back out. A broken flower pot gives you its plant as well. The realm keeps what each pot holds in `data/flowerpots.txt`.

## A bigger id space

Item and block ids up to 16383 now belong to the game itself; until now that range ended at 1023. Items added by mods and data files now start at 16384. A realm saved with mod items at lower ids renumbers them by name the next time it opens, the same way it always has when ids move. Any built-in item past the atlas's extension rows (id 1097 and up) keeps its picture on an icon page.

## Ids

Blocks and items 998..1058 and tiles 386..406. See [IDS.md](../../IDS.md).
