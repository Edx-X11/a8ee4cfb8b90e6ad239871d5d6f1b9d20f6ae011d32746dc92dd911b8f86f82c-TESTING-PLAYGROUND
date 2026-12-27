# Banners, Looms and Beds

Added in Alpha v0.1.153. The code is in `MarshintineBanners` (patterns, designs, drawing), `MarshintineFlags` (ready-made flags), `MarshintineLoom` (the loom's screen) and `MarshintineBeds` (coloured beds and bedsheets).

![Banners on a wall and on poles](../screenshots/banners.png)

## Banners

Craft a **Banner** (item 725) from six Heather Wool over a Stick. Craft it with one dye for a base colour (only while it has no patterns).

- **Placing:** click the top of a block to stand it on its pole, two blocks tall, facing you. Click the side of a solid block to hang it on the wall. A banner can't hang from a ceiling.
- **In the world:** the cloth is 20 x 40 pixels. It sways in the wind in four strips, more at the bottom.
- **Breaking:** you get the banner back with its design.

A banner holds a base colour and up to **16 layers**. Each layer is one pattern in one colour.

**Where designs are saved:** each design is saved once per realm in `banners.txt`. An item's tag is the design's line number plus one, and tag 0 is a plain white banner. A design names its patterns by key, so a world still loads if a pattern is ever renamed or removed; that layer is just left out.

## The 503 patterns

The patterns are all original, and fall into these families:

- stripes, bands and pales (including the k-th of n equal bands, which most flags are built from)
- halves and thirds
- bends and bendy
- crosses, saltires and Nordic crosses
- borders and frames
- chevrons and hoist triangles
- cantons
- roundels and rings
- lozenges
- five-pointed stars
- chequers, paly and barry
- gyronny
- gradients
- brickwork and lattices
- waves and zigzags
- embattled edges
- counterchanged versions of the main shapes

**The rarer patterns** come on **Banner Pattern Scrolls** (item 727, found in chests). A scroll's tag is its set:

| Set | Patterns | Found in |
|---|---|---|
| 1 Highland Motifs | thistle, stag's head, leaping salmon, birlinn, clarsach, heather sprig | village huts, abandoned villages |
| 2 Celtic Knotwork | endless knot, triskele, ring cross, spiral | ruined shrines, forgotten graves |
| 3 Runes of the Keepers | runes of wealth, warding and the way; the Keeper's eye | monoliths, dwarven halls |
| 4 Tartan Setts | eight setts (Glen, Blackwatch, Dress, Hunting, Peat, Clan, Royal, Broad) | village cellars |
| 5 Sky and Sea | crescents, the sun, anchor, compass rose, broad leaf, six-pointed star, ben and glen | sea temples, sky islands |
| 6 The Old Houses | keep tower, crown, claymore, wolf's head, oak, lion rampant | keeps, watchtowers, dungeons |

Each motif comes in six placements: centred, high, low, large, a pair, and the four corners. Motifs can also go in the canton.

## Patterns you draw

The loom's **DRAW** page is a 20 x 40 grid:

- Left-click and drag to paint, right-click and drag to rub out.
- Mirror (on by default) paints both halves at once.
- Clear, Invert and Shift move or change the whole drawing.
- Copy the Chosen starts you from any pattern.
- Save Pattern adds the drawing as a pattern.

Drawn patterns are kept in `banner_patterns.txt` in the game folder, so they serve in every realm. The same drawing always makes the same pattern.

## Flags

The loom's **FLAGS** page has 140 ready-made designs on four pages:

- **Countries** (92)
- **Pride** (17): Rainbow, Progress, Transgender, Bisexual, Pansexual, Lesbian, Asexual, Aromantic, Non-binary, Genderqueer, Genderfluid, Agender, Gay Men, Intersex, Demisexual, Polysexual, Aroace
- **Scottish and Celtic** (16): the Saltire, Lion Rampant, Orkney, Shetland, St Patrick's Saltire, Cornwall, Galicia, Brittany, and Highland tartans, knots and motifs
- **Realms of Marshintine** (15): the Highlands, the Hollow, the Misty Veil, the Undercity, the Nexus, the Sky Citadels, the Sea Temples, the Keepers, BurTINAIN Delta, the Lopan Isles, and five clans

Flags are built from the same patterns, so detailed emblems are shown simplified.

**Adding flags in a pack:** add lines to `data/banner_flags.txt` like this:

```
REALMS OF MARSHINTINE|my_clan|My Clan|#123456|cross_4:#FFFFFF|stag:#F2CC3A
```

## The Loom

![The loom's drawing page](../screenshots/loom.png)

Craft a **Loom** (item 726) from two String over two Timber Planks. It is a 3D block: an oak frame with its warp of threads, stripes of woven cloth, the heddle, and a shuttle with red yarn. It faces you when you place it (standing-stone metas 12..15).

The loom has three slots: a banner, a stack of dye and a pattern scroll.

- **A pattern** adds one layer in the dye's colour and uses one dye.
- **A flag** needs a plain banner, uses one dye of any colour for each of its layers, and weaves the whole flag at once.
- **Undo Layer** takes the last layer off. The dye isn't given back.
- **The scroll stays** in the loom.
- **Closing the screen** gives back what's in the slots.

## Beds

![Coloured beds and a banner bedsheet](../screenshots/beds.png)

There are sixteen coloured beds (items 728..743) and a **Dyeable Bed** (744).

- Any bed (except the Dyeable one) crafted with a dye becomes the bed of the nearest colour.
- A White Bed crafted with Beeswax becomes the Dyeable Bed.
- The Dyeable Bed crafted with 1..8 dyes mixes their colour, the same way the Dyeable Candle does.

A placed bed remembers its colour by place in `beds.txt`. Its blanket is a quilted wool texture in that colour (terrain tile 254, painted in memory), with a white sheet turned down below the pillow. The Highland Bed (29) keeps its heather blanket.

**Bedsheets:** use a banner on a bed and its design is laid over the blanket and down its sides. Sneak with an empty hand to take the banner back. Breaking the bed gives back the bed and its banner.
