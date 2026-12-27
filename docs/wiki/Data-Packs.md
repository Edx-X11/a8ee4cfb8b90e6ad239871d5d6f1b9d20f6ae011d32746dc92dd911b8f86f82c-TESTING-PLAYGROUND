# Data Packs, Game Rules, Single Life and the Death Cairn (v0.1.168, v0.1.169)

Data packs change a world's data without any code: loot, recipes, blocks and items, biomes, structures, creatures,
quests, the starter kit and the default game rules. Each world has its own packs, so one realm can be a feast-filled
glen and the next a hard survival crag.

## Using data packs

**When you make a realm:** on the Create Realm screen press **DATA PACKS...**. A folder opens; drop packs into it (the
button counts them). When you press CREATE NEW REALM they move into the new realm.

**Later:** put packs in the realm's folder, `realms/<realm>/datapacks/`, and open the realm again.

- A pack is a **folder**, a **`.rbipack`** file (a zip of a pack folder), or a single **`.rbis`** or **`.rbijson`**
  file straight in `datapacks/`.
- Packs load in name order, after the game's own data and any mods, so a pack can replace or add to anything they
  define. Name a pack `10_base`, `20_extra` and so on to choose the order.
- Write a pack's name in `datapacks/disabled.txt` to switch it off.
- A pack made for an older game (`game_max`) or a newer one (`game_min`) is skipped, with the reason in the log.
- A pack with a mistake is reported (file and line) and skipped; the rest still load.
- When you leave the realm its packs are unloaded, so they never leak into another world.

> **Multiplayer:** a co-op host's data packs work for the host. Sending packs (and server textures) to the players
> who join is coming in a later version; until then, players who want the same loot and recipes should add the same
> packs.

## Making a pack

```
my_pack/
  pack.rbijson                 the pack's name, version and the game versions it works with
  data/
    feast.rbijson              JSON data (or .rbis, RBIScript)
    RBI_loot_tables/
      picnic.rbis              loot tables (either kind)
  scripts/
    welcome.rbis               behaviour scripts (RBIScript only)
```

`pack.rbijson`:

```json
{
  "pack": {
    "name": "Highland Feast",
    "description": "Picnic baskets in old cottages and an oatcake recipe",
    "version": "1.0.0",
    "game_min": "0.1.168",
    "game_max": ""
  }
}
```

Every field is optional. `game_max` is worth setting to the newest version you tested: newer games then skip the
pack with a clear message instead of it misbehaving.

### The same data two ways

**JSON (`data/feast.rbijson`):**

```json
{
  // comments like this are allowed in .rbijson files
  "loot_tables": [
    { "id": "feast:chests/picnic", "rolls": 2,
      "entries": [ { "item": 13, "weight": 3, "count": [1, 4] }, { "item": 24, "weight": 1 } ] }
  ],
  "recipes": [
    { "id": "feast:roast_salmon", "station": "rose_kiln", "craft_time_ticks": 60,
      "inputs": [ { "item": "marshintine:salmon", "count": 1 } ],
      "output": { "item": "marshintine:cooked_salmon", "count": 1 } }
  ],
  "game_rules": { "keepInventory": true },
  "starter_kit": [ { "item": 13, "count": 6 } ]
}
```

**RBIScript (`data/feast.rbis`):**

```
game.loot_table("feast:chests/picnic", rolls: 2,
    entries: [{item: 13, weight: 3, count: [1, 4]}, {item: 24, weight: 1}])
game.recipe("feast:roast_salmon", {station: :rose_kiln, craft_time_ticks: 60,
    inputs: [{item: "marshintine:salmon", count: 1}], output: {item: "marshintine:cooked_salmon", count: 1}})
```

JSON is turned into RBIScript when the realm opens (into the pack's `.generated/` folder, which you can read to see
what it became), then loaded exactly like the game's own data files. Use whichever you like; RBIScript can also do
things JSON can't, such as behaviour scripts in `scripts/`.

## Data loaders: what a pack can contain

| `.rbijson` section | RBIScript | What it does |
|---|---|---|
| `blocks` | `game.register_blocks([...])` | adds or changes blocks (see Data and Scripting for the fields) |
| `items` | `game.register_items([...])` | adds items (namespaced keys such as `mypack:thing` get their own ids) or changes food values |
| `loot_tables` | `game.loot_table(id, rolls:, entries:)` | a loot table: replaces one with the same id |
| `loot_inject` | `game.loot_inject(id, entries:, bonus_rolls:)` | adds entries to someone else's table without replacing it |
| `recipes` | `game.recipe(id, {...})` | Rose Kiln recipes (`station: "rose_kiln"`, `inputs`, `output`, `craft_time_ticks`); crafting-grid recipes are built into the game for now |
| `biomes`, `structures`, `worldgen`, `ores`, `features` | `game.biome(id, {...})` ... | world generation (affects land generated after the pack is added) |
| `mobs` | `game.mob(id, {...})` | creature tuning |
| `quests`, `achievements` | `game.quest(id, {...})` ... | quests and achievements |
| `trades`, `tool_tiers`, `harvest`, `atmosphere`, `pois`, `particles`, `light_sources` ... | `game.<kind>(id, {...})` | the rest of the game's data kinds |
| `game_rules` | (JSON only) | the default game rules for realms made with the pack |
| `starter_kit` | (JSON only) | items added to a new player's kit: `[{"item": 13, "count": 6}]` |

A section name the game doesn't know is an error (so `lewt_tables` is caught rather than silently ignored). Every
entry in a kind section needs an `"id"`.

Strings in RBIScript fill in `{...}` from variables; in `.rbijson` braces are kept as written (the conversion takes
care of it).

## Your first data pack

1. Make a folder called `first_pack` with a `data` folder inside.
2. In `data`, make `first.rbijson`:
   ```json
   { "starter_kit": [ { "item": 13, "count": 16 } ],
     "game_rules": { "keepInventory": true } }
   ```
3. Create a new realm, press **DATA PACKS...**, drop `first_pack` into the folder that opens, and create the realm.
4. You start with sixteen extra torches, and keep your things when you die.

## Game rules

Every realm has its own rules in `realms/<realm>/gamerules.rbis`. Change them:

- on the Create Realm screen with **GAME RULES...** (for the new realm);
- in game from the game menu's **GAME RULES...** (saved at once);
- with `/gamerule [rule [value]]` in chat (or on a server's console).

Single player uses these (the screen shows them over two pages):

| Rule | Default | What it does |
|---|---|---|
| keepInventory | off | keep your things when you die (otherwise a death cairn) |
| doDaylightCycle, daySpeed | on, 100 | the sun moves; daySpeed 25..400 % (200 = a 10-minute day) |
| doWeatherCycle, doThunderstorms, doSeasons | on | weather changes; storms and lightning; the seasons turn (with Seasons on in the options) |
| doMobSpawning, creatureCap | on, 12 | creatures appear; the most that roam near you |
| doWildlife, doAmbientCreatures, doChampions | on | deer and birds; lantern moths, gloomrays and sky creatures; infernal champions |
| doVoidRifts, doBattleTowers | on | rifts on dark nights; the Sky's battle towers |
| fallDamage, fallDamagePercent | on, 100 | falling hurts, and how much (0..400 %) |
| drowningDamage, fireDamage | on | running out of air and fire and lava hurt |
| naturalRegeneration, hungerDrain, hungerRate | on, on, 100 | health comes back when fed; hunger goes down, and how fast (0..400 %) |
| doMobLoot | on | creatures drop loot |
| doCropGrowth, doLeafDecay | on | crops grow and farmland dries; leaves fall from cut trees |
| doFallingBlocks, doFluidFlow | on | sand and gravel fall; water and lava flow |
| doItemPickup, itemDespawnMinutes | on, 5 | walking over items picks them up; how long dropped items last (1..60 minutes) |
| keepExperience | off | keep all your levels when you die (otherwise half stay) |
| toolWear | on | tools and armour wear out |
| showDeathMessages, deathCoordinates | on | deaths are told in chat; you're told where you died |
| starterKit, bonusBox | on, off | what a new player starts with |
| allowCheats | on | commands such as /give, /time, /gamemode and /gamerule may be used |

The rest (spawnRadius, pvp, playersSleepingPercent ...) are for servers; see [Server Plugins and Tools](Server-Plugins.md).

**What you start with:** the Create Realm screen's start button chooses the **starter kit**, a **bonus box** by the
spawn (the Bonus Chest from v0.1.69), **both**, or **nothing**. It sets the `starterKit` and `bonusBox` rules.

Realms made before v0.1.168 get `keepInventory: true`, because that is how they always played.

## Single Life (permadeath) and Explorer mode (v0.1.169)

Choose **GAME MODE: SINGLE LIFE** on the Create Realm screen for one life:

- the difficulty is Hard and can't be changed; cheats are off (no Creative, no /give, /time, /gamemode, /gamerule and
  the like), and the realm's rules can't be changed;
- when you fall, your things go into a death cairn where you fell, a screen says **THE HIGHLANDS REMEMBER YOU** with
  how you fell and how many days you lasted, and the realm ends;
- you then wander on as an **Explorer**: you fly, nothing can hurt you, you can't break, place or use anything, and
  you carry nothing (the inventory won't open). Unlike Spectator mode you stay solid, so you can't fly through rock
  into caves you never found;
- the realm list marks it **SINGLE LIFE: ENDED ON DAY n**, and it opens in Explorer mode from then on.

A living Single Life realm shows **SINGLE LIFE** in the list. Its state is kept in its game rules (`singleLife`,
`singleLifeEnded`, `singleLifeDay`), which the Game Rules screen doesn't show.

## The death cairn

With `keepInventory` off, dying doesn't scatter your things into hundreds of loose items that vanish. They go into a
**death cairn**: chests set down where you fell, holding your inventory, armour and pack (two side by side join into
a double chest). The chat tells you where: *YOUR THINGS ARE IN A CAIRN AT x y z*.

- Baubles stay with you; the Curse of Vanishing still takes its things first.
- In rock, lava or the void, the cairn goes on the land above, or failing that by your spawn point.
- They're ordinary chests: a friend can fetch your things for you, or break them for the chests.

## For developers

- `MarshintineDataPacks`: finding packs (folders, `.rbipack` zips with a path check and a 256 MB limit, single files),
  manifests, version checks, `disabled.txt`, the JSON reader and the `.rbijson` to RBIScript conversion (`toRbis`,
  `lit`), `files(kind)` (added after mods in `MarshintineRbisHost.files`), `ruleDefaults()`, `starterKit()`.
- `MarshintineWorldLifecycle.openRulesAndPacks`: moves the Create Realm screen's packs (`realms/.new_realm_datapacks`)
  into a new realm, activates the realm's packs and reloads the data, then loads its rules; `resetSessionState`
  unloads them.
- `MarshintineGameRules`: `current`, `pending`, `currentDir`, `forRealm`, `applyToGame`, `step`, `label`,
  `SINGLE_PLAYER`.
- `MarshintineDeathCairn`. `BetaMenuSystem.Screen.GAME_RULES`.
- v0.1.169: `MarshintineSingleLife` (cheat list, Hard, ending, the list line and the closing screen), `MarshintineSpectator.EXPLORER` (game mode 4: a spectator whose flight keeps collision), the rules screen's pages (`RULES_PER_PAGE`).
- Tests: `V01168RulesPacksTest`, `V01169SingleLifeTest`.
