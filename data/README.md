# data/

RBIScript (`.rbis`) data read at start-up and on `/reload`: `marshintine_blocks.rbis`, `marshintine_items.rbis`,
`marshintine_recipes.rbis`, `marshintine_biomes.rbis`, `marshintine_worldgen.rbis`, structures, trades, tools,
achievements, atmosphere and network settings, and `RBI_loot_tables/`. Keys are `marshintine:<key>` (see `IDS.md`).
`RbisValidator` checks every reference: `java -cp <game classes> xyz.etworks.marshintine.RbisValidator .`
The modding guide is `MODDING_RBIS.md`.
