# p14 id audit

Every `Name (id)` mention in the subsystem classes audited in p14 is compared with the game's id table (`IDS.md`).

**Status (Alpha v0.1.2): 0 open mismatches** (109 id mentions in 25 classes checked).

Fixed in v0.1.2:
- Paper: 11 references used 40 (Oak Bookshelf); they now use Paper (143), which fits now that inventories hold `int` ids.
  Apiarist mail, cauldron, centrifuge and squeezer, tea bags and tea mugs, tree tapping.
- Ice: the frost icebreaker boat checked 45 (Timber Post); it now breaks Sea Ice (156).
- Runestones: the carving check used 48 (Corundum Cluster) for the Enchanting Table; it now uses 38.
- Barley: ripe barley used 95 (Glowing Cave Lichen); barley now grows through its own blocks 158..161, and the
  harvest gives Highland Wheat (155) instead of Highland Roast (47). Sugar reeds give Paper (143) instead of 40.

Checked and correct (not mistakes): Renown amounts in `addRenown(n)` calls, signal power levels, Highland Shears (79)
used as a grafter and a butterfly scoop, Sulfur Stone (96) used as peat fuel, the Tinker Station (88) acting as the
auto-crafter. Their comments were reworded so they read as what they are.

Fixed in v0.1.1: Rose Kiln (8), Storage Chest (14) and Highland Magma (39) references.

Uncommented magic numbers are not caught by this audit; each class is re-checked by hand when it is connected.
