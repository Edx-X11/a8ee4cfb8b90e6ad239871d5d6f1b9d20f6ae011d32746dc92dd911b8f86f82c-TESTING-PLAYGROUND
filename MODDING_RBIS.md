# Marshintine RBIScript guide (Alpha v0.1.4)

Since Alpha v0.1.4 the game's content files are real RBIScript, run by the RBIScript engine
(`libs/rbis.jar`, RBIScript 0.14.6; language docs at https://script.etworks.xyz). Every file must pass
`rbis check`. This guide covers what the game does with each file and the `game` API that scripts can call.

## Where files live

| Folder | Contents |
|---|---|
| `data/*.rbis` | Blocks, items, biomes, structures, worldgen, features, recipes, tools, trades, atmosphere, achievements |
| `data/RBI_loot_tables/*.rbis` | Loot tables: `chests.rbis`, `mobs.rbis`, `blocks.rbis`, `fishing.rbis` |
| `scripts/*.rbis` | Behaviour: event scripts, quests, mob rules |
| `structures/*.rbinbt` | Structure blueprints (`workingon_struct/` drafts are not loaded) |

Load order: `marshintine_blocks.rbis`, then `marshintine_items.rbis`, then the other data files alphabetically,
then the loot tables, then the scripts.

## Checking and reloading

- From a terminal: `java -jar libs/rbis.jar check data/marshintine_biomes.rbis`. Options such as `--no-color`
  go before `check`.
- At start-up every file is checked. Files with errors are logged (`[RBIS] ERROR file:line ...`) and skipped,
  and the rest load.
- In game, type `/reload` in chat. It checks every file first. If any file has an error, the first errors show in
  chat as `file:line` and nothing changes. Otherwise all files reload into a fresh interpreter: blocks, loot
  tables, structure rules, biome values and scripts take effect at once. Worldgen values apply to chunks
  generated afterwards, and block tile, render-pass and light changes remesh the loaded chunks.
- `java -cp ... xyz.etworks.marshintine.RbisValidator .` also resolves every quoted `"marshintine:..."`
  reference against the registry, biomes, loot tables and registered ids.

## The sandbox

Scripts run with an empty capability set. They cannot read or write files, run shell commands (`$ ...`), open
network connections, read environment variables or call native code: any attempt fails with a CapabilityError
that is logged and shown in chat. Scripts reach the game only through the `game` global.

## Data files

### Blocks (`data/marshintine_blocks.rbis`)

```
game.register_blocks([
    { id: 98, key: "highland_gravel", name: "Highland Gravel", tile: [3, 1], hardness: 0.55, tool: :shovel,
      dropId: 98, passable: false, gravity: true, waterloggable: false, lightLevel: 0, renderPass: :opaque },
    ...
])
```

| Field | Meaning |
|---|---|
| `id`, `key` | Registry id and key; they must match `IDS.md` |
| `name` | Display name |
| `tile`, `top`, `bottom` | Terrain atlas tile `[column, row]` for the sides; `top` / `bottom` when they differ |
| `hardness` | Mining effort: 1.0 = timber, 0 = breaks instantly, -1 = unbreakable |
| `tool` | `:pickaxe`, `:axe`, `:shovel`, `:hoe`, `:shears` or `:none`. The matching tool mines 1.6 x sqrt(efficiency) faster |
| `dropId`, `dropMin`, `dropMax` | Item dropped and count range (0 = nothing). A `marshintine:blocks/<key>` loot table takes precedence |
| `passable` | Players and mobs walk through it (it can still be targeted) |
| `gravity` | Falls when unsupported |
| `waterloggable` | Can share its cell with water; it needs a waterlogged variant id, so only the existing pairs can be switched on |
| `lightLevel` | 0..15 block light |
| `renderPass` | `:opaque`, `:cutout`, `:cross`, `:translucent`, `:water` or `:air`. Opaque, cutout and cross can be swapped |

Leaving a field out keeps the built-in value. Tile changes only take effect where they differ from the built-in
art, so grass overlays, logs and doors keep their special faces unless you change them.

### Items (`data/marshintine_items.rbis`)

`game.register_items([...])` lists every non-block item (`id, key, name, icon, stack, category, durability,
food, saturation, fuel, tool { class, tier, speed, damage }, armor`). The host checks each id/key pair against
the Java registry. Since v0.1.5 `food` (hunger points restored, 0..20) and `saturation` (modifier: eating gives
`food x saturation x 2` saturation, never above the hunger bar) are read from here and change on `/reload`;
any item with `food` above 0 can be eaten. Other item stats are still defined in Java.

### Rose Kiln recipes (`data/marshintine_recipes.rbis`)

Since v0.1.5 the Rose Kiln runs every recipe whose `station` is `:rose_kiln` (recipes with `planned: true` are
skipped):

```
game.recipe("marshintine:diving_helm", { station: :rose_kiln, craft_time_ticks: 200,
    inputs: [{ item: "marshintine:rose_glass", count: 3 }, { item: "marshintine:corundum_cluster", count: 2 }],
    output: { item: "marshintine:rose_glass_diving_helm", count: 1 } })
```

One or two inputs (either order in the kiln's two input slots), an output with a count, and the time in ticks (20
a second). Fuel time comes from the item's `fuel` value. `/reload` applies changes at once; a broken recipe is
reported and skipped. Built-in copies of the standard recipes stay available when no data recipe uses their input.

### Books and maps (files, not scripts)

Since v0.1.5 each world keeps:

- `realms/<name>_<seed>/books/book_<id>.dat`: one book per file, UTF-8 `key=value` lines. The keys are `title`,
  `author`, `signed`, `pages`, `page.<n>` and `stamp.<n>`. In values, `\n` is a newline, `\e` is `=` and `\\`
  is a backslash. A stamp is `cx,cz,step,<1024 hex colour codes>,<pins dx:dz;...>,<label>`.
- `realms/<name>_<seed>/maps/region_<rx>_<rz>.dat` (gzip, 256 x 256 colour codes, 0 = not charted) and
  `maps/pins.txt` (`x,z` per line).

Loot tables can hand out `marshintine:signed_journal`; in a chest each becomes one of the pre-written explorer
journals.

### Biomes (`data/marshintine_biomes.rbis`)

```
game.biome("marshintine:sleepy_valley", {
    display_name: "Sleepy Valley", grass: [0.50, 0.80, 0.34], tree_rarity: 420,
    heather: 0.30, berries: 0.03, herds: { baa: 3.0, coo: 3.0 },
})
```

Fields: `grass` (tint 0..1), `tree_rarity` (one tree per N grass columns, 0 = none), `heather` and `berries` (chance
per grass column), `snow_above` (Y), `herds` (spawn weights; a total of 4 or more spawns herds of 2 to 4) and
`display_name`. Biome ids are the lower-case names of the biomes: `highland_meadows`, `rosewood_forest`,
`autumn_woods`, `redwood_forest`, `misty_lochs`, `snowy_crags`, `windswept_crags`, `sleepy_valley`,
`old_growth_woodland`, `snowy_tundra`, `snowy_shore`, `frozen_river`, `valley_river`, `snowy_woodland`, and the
seas (`frozen_sea`, `cold_sea`, `temperate_sea`, `tropical_sea`, `coral_sea`, each with a `deep_` form).

### Structures (`data/marshintine_structures.rbis`)

`game.structure(id, { enabled, rarity, chance, zone, biomes, loot_table, palette, ... })`. The values override the
ones inside `.rbinbt` files. Built-in generators read: `ruined_sea_temple` (`chance`, `loot_table`),
`survival_island` (`chance`), `sea_platform` (`rarity`), `sky_island` (`cell_chunks`, `archipelago_cell_chunks`,
`loot_table`), `dungeon` (`attempts`, `loot_table`) and `mossy_boulder` (`enabled`).

Zones: `:surface_meadow` (grass, flat ground up to sea level + 70), `:surface_ridge` (grass, stone, snow or gravel
at least 12 above sea level), `:underwater_loch` (sea, loch or river floor at least 3 below the surface) and
`:underground_cavern` (a cave floor between Y -80 and 40).

### Worldgen (`data/marshintine_worldgen.rbis`)

`game.worldgen("marshintine:valley_terrain", { generation_settings: { ... } })` holds the terrain knobs (continent
and mountain scales, snow line, ocean depths, feature switches), and `game.ore(id, { size, count, min_y, max_y })`
defines the ore veins.

### Other data

`game.achievement`, `game.recipe`, `game.trades`, `game.poi`, `game.tool_tier`, `game.harvest`, `game.feature`,
`game.atmosphere`, `game.classic_feel` and `game.item_def` register descriptive entries that the validator uses.
Entries with `planned: true` describe content that is designed but not in the game yet.

## Loot tables (`data/RBI_loot_tables/`)

```
game.loot_table("marshintine:blocks/highland_gravel", rolls: 1, entries: [
    { item: "marshintine:flint",           weight: 10, count: [1, 1] },
    { item: "marshintine:highland_gravel", weight: 90, count: [1, 1] },
])
```

- `rolls` is a number or `[min, max]`: each roll picks one entry by `weight`.
- An entry with `chance` (0..1) is rolled once on its own, on top of the weighted picks. Use `rolls: 0` for a
  table of independent drops.
- `count: [min, max]` (or `min` / `max`).
- `biomes: [...]` limits an entry to those biomes (used by fishing, where the bobber lands).
- Names: chest tables are bound by structures; `marshintine:blocks/<block key>`, `marshintine:mobs/baa|coo|wisp`
  and `marshintine:fishing/catch`.

## Behaviour scripts (`scripts/`)

```
script HighlandBlocks {
    on init {
        self.register_event(:block_broken)
    }
    on event(:block_broken, info) {
        if info.key == "timber_log" {
            game.quest_progress("marshintine:woodcutter", 1)
        }
    }
}

rule "aurora_night" when biome == "marshintine:snowy_tundra" and time_of_day == "night" {
    game.quest_progress("marshintine:aurora_watcher", 1)
}
```

Events (`info` fields):

| Event | Fields |
|---|---|
| `:block_broken` | `id, key, x, y, z, tool, tool_key, biome` |
| `:block_placed` | `id, key, x, y, z, biome` |
| `:crop_tick` | `id, key, crop, x, y, z, stage, ripe` (a crop grew one stage) |
| `:enter_biome` | `biome, name, previous, x, y, z` |
| `:mob_killed` | `mob, x, y, z, baby` |
| `:fish_caught` | `item, count, biome` |
| `:quest_completed` | `quest, title` |
| `:world_loaded` | `reload` |
| `:mob_killed` for the v0.1.5 mobs | `mob` is `"ultra_elder_coo"`, `"chicken"`, `"duck"`, `"wolf"`, `"red_deer"`, `"puffin"`, `"seal"` or `"jellyfish"` |
| `:mob_killed` for the v0.1.6 hostile creatures | `mob` is `"paleskeer"`, `"drovi"`, `"dreek"`, `"skeleton_swordsman"`, `"bog_slime"`, `"crag_spider"`, `"draggs"`, `"lost_miner"`, `"pale_miner"` or `"gaunt_miner"`; `game.mob(...)` tunes their `max_hp` and `speed` |
| `:food_eaten` | `item, key, hunger, saturation` (v0.1.5: after eating; hunger and saturation are the new values) |

Rule globals, updated twice a second: `biome` (an id such as `"marshintine:sleepy_valley"`), `time_of_day`
(`"day"`, `"dusk"`, `"night"`, `"dawn"`), `weather` (`"clear"`, `"rain"`, `"snow"`), `player_y`, `day` and
`hunger` (0..20, v0.1.5). A rule
runs again whenever a global it reads changes and its condition holds. Do not declare variables with these names
in your own scripts.

## The `game` API

| Call | Does |
|---|---|
| `game.log(msg)` / `game.chat(msg)` | Writes to the log or the chat |
| `game.give(item, count)` | Puts items in the player's inventory (`item` = key or id) |
| `game.drop(item, count, x, y, z)` | Spawns dropped items |
| `game.get_block(x, y, z)` / `game.set_block(x, y, z, block)` | Reads or changes loaded blocks (never bedrock, never outside the world) |
| `game.player()` | `{ x, y, z, biome }` |
| `game.time()`, `game.weather()`, `game.biome_at(x, z)` | World state |
| `game.id(key)`, `game.key_of(id)`, `game.name_of(item)` | Registry lookups |
| `game.sound(name)` | `"pop"`, `"chime"` or `"click"` |
| `game.random()`, `game.random_int(lo, hi)` | Random numbers |
| `game.quest(id, { title, description, goal, reward: { item, count } })` | Declares a quest |
| `game.quest_progress(id, n)` | Adds progress; at `goal` the quest completes, gives its reward and sends `:quest_completed` |
| `game.quest_done(id)`, `game.quest_count(id)` | Quest state |
| `game.store_get(key, default)` / `game.store_set(key, value)` | Small values saved with the world |
| `game.mob(id, { max_hp, speed, ... })` / `game.mob_set(mob, "speed", f)` | Mob base values and live speed factor |
| `game.emit(name, table)` | Sends a custom event to the scripts |
| `game.version`, `game.sea_level`, `game.min_y`, `game.max_y` | Constants |

Quest progress and stored values live in `realms/<world>/scripts_state.properties`.

## Structures (`structures/*.rbinbt`)

```
rbinbt "marshintine:valley_village_hut" {
  "DataVersion": int = 3954;
  "size": int_array = I;[7, 6, 7];
  "ignore_air": byte = 0b;
  "placement_zone": string = "surface_meadow";
  "biomes": list = ["marshintine:sleepy_valley", "marshintine:highland_meadows"];
  "loot_table": string = "marshintine:village_hut_chest";
  "rarity": int = 11;
  "poi_markers": list = [ { "type": string = "marshintine:rose_kiln"; "offset": int_array = I;[3, 1, 3]; } ];
  "palette": list = [ { "Name": string = "marshintine:cobblestone"; }, ... ];
  "blocks_rle": int_array = I;[49, 1, 1, 2, ...];
}
```

- `blocks_rle` holds `[count, paletteIndex, ...]` pairs, x fastest, then z, then y. Index 0 is air and 1 is the
  first palette entry. The counts must add up to `size.x * size.y * size.z`; short data is padded with air and
  long data clamped, and both are logged.
- Palette names are registry keys (older aliases such as `slate_stone` still resolve). Storage chests get the
  structure's loot table.
- The largest footprint is 14 x 14 (structures stay inside one chunk).

## Saved data added in v0.1.5 Phase D

`world.dat` gains three optional trailing tags (older saves load without them; the format version is unchanged):

- `WOLF`: tamed wolves (x, y, z, collar 0 red / 1 purple / 2 yellow, sitting, health).
- `SIGN`: sign texts keyed by block position. Each value is `facing|line1\nline2\nline3\nline4`; facing 0..3 is a
  wall sign (N, S, W, E) and 4/5 a signpost read from the south or north. Up to 4 lines of 15 characters.
- `FIRE`: food cooking on campfires (4 slots of item id and seconds cooked, 30 s each).

Wildlife names its loot tables `marshintine:mobs/<name>` like the other mobs: `red_deer`, `puffin` and `jellyfish`
have tables; wolves and seals drop nothing.

## .rbicrate mod packs (v0.1.6)

Put `.rbicrate` archives in the `mods/` folder next to `data/`. A crate is a mod folder packed with RBIScript's
own `crate` module:

```
mymod/
  data/my_biomes.rbis
  data/RBI_loot_tables/my_loot.rbis
  scripts/my_quests.rbis

rbis -e 'import crate; crate.pack("mymod", "mymod.rbicrate", kind: "generic", name: "My Mod")'
```

On startup and on `/reload` every crate is verified (stored `mimetype`, `rbi-crate.json` manifest and a SHA-256 for
every file) and unpacked into `mods/.mounted/<name>/`. Its files load after the base game's files of the same kind,
in crate-name order, under the same sandbox and checks. Anything that fails the check is skipped with a `WARN` in
the log; editing a file inside a crate breaks its hash, so tampered crates never load.

## Underground structures (v0.1.7)

`data/marshintine_structures.rbis` drives the v0.1.7 generators (chunks generated after `/reload` use the changes):

- `marshintine:slate_room_dungeon`: `rarity` (one try per N chunks), `mob_0`..`mob_2` (cage creatures), `loot_table`.
- `marshintine:roguelike_complex`: `floors` (five Y levels, top first), `themes` (`mossy_cellar`, `slate_crypts`,
  `flooded_cisterns`, `spider_warrens`, `ember_vaults`) and `mobs` (cage creature per floor).
- `marshintine:complex_room_<name>`: a room module. `floors` (1..5 it may appear on), `weight`, and dressing:
  `cage`, `pillars`, `water`, `ores` (true/false), `cobwebs`, `lanterns`, `chests` (counts) and `loot_table`
  (`""` = the floor's `marshintine:complex_floor_N`). Add your own modules with new names; set `enabled: false` to
  drop one of ours.
- `marshintine:mineshaft`: `chance` per 8x8-chunk region. `marshintine:speleothems`: `attempts` per chunk.

Loot tables added: `marshintine:slate_dungeon_chest`, `marshintine:complex_floor_1`..`5`,
`marshintine:spider_gallery_chest`, `marshintine:ore_heading_chest`, `marshintine:mineshaft_cart_chest`.

## Chat mesh, profiles and co-op (v0.1.8)

- `data/marshintine_network.rbis`: `game.network("marshintine:mesh", { bootstrap: ["host:port", ...], stun: [...] })`
  and `game.network("marshintine:coop", { port: 48320, max_guests: 8 })`.
- Script events: `:irc_message { from, channel, text }` and `:irc_join { from }`; `game.irc.send(channel, text)` posts a
  line (shown as `[script]`) when the player has chat switched on.
- Profile folders hold `profile.rbicrate`, `card.txt`, `friends.rbis` (`game.friend(uuid, { name, tag, public_key,
  x25519, added, permission })`) and `blocked.rbis` (`game.blocked(uuid, { name })`). Edit them only with the
  launcher or the game: entries whose key doesn't match their UUID are ignored.
- Co-op checks a SHA-256 of `data/`, `scripts/` and `mods/`: every player needs the same files to join.

## BratRBI-iAPI and light colours (v0.1.148)

BratRBI-iAPI is the game's modding interface. Built-in modules (and future Java mods) are `BratMod`s with three
start-up stages, `preInit`, `init` and `postInit`; every mod finishes one stage before any mod starts the next.
Script mods see the same stages as events:

- `:iapi_pre_init`, `:iapi_init`, `:iapi_post_init`: start-up, each with `{ api, version, mods }`;
- `:iapi_reload`: after a successful /reload.

Register them in `on init` with `self.register_event(:iapi_init)`.

**Light colours** (`data/marshintine_lights.rbis`): `game.light_source(id, { block, color })` sets the colour a
light-giving block shines in.

- `block` is a name (`"monster_cage"`, `"marshintine:monster_cage"`) or a number.
- `color` is `"#RRGGBB"`, or `"texture"` for the colour of the block's own texture (its brightest pixels, made a
  little more vivid).

This sets colour, not brightness. Eight colour slots are free beside the game's own eight; once they are full, a new
colour shares the nearest existing one.

`/iapi` in chat lists the loaded iAPI mods and any problems.
