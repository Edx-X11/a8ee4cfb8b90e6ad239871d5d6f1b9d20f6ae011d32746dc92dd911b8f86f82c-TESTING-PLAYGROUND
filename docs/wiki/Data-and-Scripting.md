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

## Particles (v0.1.147)

Particle styles and effects are data, in `data/marshintine_particles.rbis`. Every entry there is also built into
the game, so deleting the file changes nothing, and editing it changes how particles look.

**Styles** (`game.particle(id, { ... })`) say how a particle looks and moves:

- `base` is the built-in kind to start from.
- `sprite` and `frames` pick the image, or a random one from `frames` images in a row.
- `glow` makes it additive (it shines). `collide` lets it settle on blocks.
- `gravity` (positive falls), `drag`, `growth` (size change over its life), `life` (seconds), `size` (blocks), `spin`,
  `sway` and `sway_rate` set its motion.
- `color` and `color_end` are `"#RRGGBB"`.

An entry with a built-in kind's own id, such as `marshintine:leaf`, changes that built-in everywhere it is used.

**Effects** (`game.particle_effect(id, { layers: [...] })`) say what portals, altars and teleports give off. Each
layer has:

- `particle`: the style to spawn.
- `shape`: point, box, plane, ring, column, disc or sphere.
- `rate` (per second, for effects that run all the time) or `count` (for bursts).
- `size` [w, h, d], `radius`, `velocity` [x, y, z], `spread`, `inward` (a pull towards the middle; negative pushes
  out), `swirl`, `offset` [x, y, z], `colors`, `scale` and `life`.

The game plays these effects:

- all the time, near the player: `veil_portal`, `sky_gate`, `void_gate`, `great_gate`, `nexus_portal`,
  `waystation`, `rune_altar`;
- as bursts: `warp_arrive`, `veil_cross`, `sky_cross`, `hollow_cross`, `nexus_cross`, `rift_recall`, `altar_bind`.

Scripts can play any effect with `game.particles.effect(id, x, y, z)`, or spawn one particle of a style with
`game.particles.style(id, x, y, z, vx, vy, vz, color, scale, life)`.

**Your own sprites.** 16 x 16 PNGs in `data/particle_sprites/` are read at start-up and on `/reload`. A file named
like a built-in sprite (for example `leaf_a.png`) replaces it; any other name adds a new sprite, up to 64 in all.
White pixels take the particle's colour.

**The enchanting script** (`MarshintineRunes`) is a set of runes after the Elder and Younger Futhark and the
Anglo-Saxon futhorc, plus the marked letters æ ß œ ī ë ï à ē ñ ō â é. Each is drawn on a 5 x 7 grid. The rune
particles use sixteen of its letters (sprites `glyph_0` to `glyph_15`).

## Light colours (v0.1.148)

`data/marshintine_lights.rbis` holds `game.light_source(id, { block, color })` entries.

- `block` is a block name or number.
- `color` is `"#RRGGBB"` or `"texture"` (the colour of the block's own texture, as Better Light does).

The entries set the colour a light-giving block shines in. They take effect on /reload. The game's own lights keep
their built-in colours, so the file holds only commented examples.
