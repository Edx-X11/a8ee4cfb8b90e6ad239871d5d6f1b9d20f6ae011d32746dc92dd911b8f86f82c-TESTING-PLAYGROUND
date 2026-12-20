# Data and Scripting

Content lives in **RBIScript** (`.rbis`), the project's own language (runtime in `libs/rbis.jar`).

| Folder | Holds |
|---|---|
| `data/` | blocks, items, recipes, biomes, worldgen settings, structures, trades, achievements |
| `data/RBI_loot_tables/` | loot for blocks, chests and creatures (`marshintine:mobs/<name>`) |
| `scripts/` | behaviour: event handlers, mob tuning, quests, music, particles, chat hooks |

`/reload` re-reads everything in a running game. `RbisValidator` checks every reference at start.

## Events
Scripts receive game events by name, for example `block_broken`, `block_placed`, `mob_killed`, `enter_biome`,
`fish_caught`, `food_eaten`, `crop_tick`, `music_track_start`, `irc_message`, `irc_join`. The same events feed the
Highland Compendium.

## The `game` API (selection)
| Call | Since |
|---|---|
| `game.mob(id, {...})`, `game.mob_set(name, key, value)` | 0.1.4 |
| `game.loot_table(id, ...)`, `game.loot_inject(table, ...)` | 0.1.4 / 0.1.12 |
| `game.irc.send(channel, text)` | 0.1.8 |
| `game.music.play(id)`, `game.music.set_mood(mood)`, `game.music.now_playing()` | 0.1.16 |
| `game.particles.spawn(type, x, y, z, ...)` | 0.1.17 |
| `game.advancements.grant(id)`, `game.advancements.has(id)` | 0.1.20 |
