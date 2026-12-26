# Enchanting and Sky Relics

Enchantments live in `MarshintineEnchants`. A slot's tag holds its wear in the low 14 bits and, above them, the index
of an enchantment *set* in the realm's set table (`intern`, `of`, `withSet`). Ids are append-only.

## Where enchantments come from

| Source | What it gives |
|---|---|
| The rune altar (`rollBook`, tiers FAINT, BRIGHT, BLAZING) | classic enchantments up to their top level, weighted by `weight` |
| The Highland Anvil (`join`) | joins books and gear; two equal levels make one higher, up to the top level |
| Old chests | one in four keeps an altar book |
| Temples of Eon, Battle Tower hoards, the Crown Treasury | pristine gear with two or three good enchantments (`EonTemples.dressLoot`) |
| **Any chest opened in the Sky** (v0.1.107) | **Sky relics** and levels **past the altar** (`MarshintineSkyRelics.dress`) |

## The classic enchantments (ids 0 to 17)

Unbreaking, Mending, Efficiency, Fortune, Silk Touch, Embertouch, Sharpness, Voidbane, Knockback, Fire Aspect,
Looting, Heartdrinker, Protection, Feather Falling, Swiftness, Updraft, Tidebreath and Power.

## Sky relics (v0.1.107, ids 18 to 24)

Relics have an altar weight of 0, so only Sky loot gives them. The anvil joins relic books like any other.

| Id | Relic | Goes on | Top | What it does |
|---|---|---|---|---|
| 18 | Skyrend | swords, axes | III | +1.5 damage a level, doubled in the Sky |
| 19 | Eonward | armour | III | 5% less damage a level, and lifts Protection's 60% cap to 75% |
| 20 | Cloudstep | boots | II | I halves fall damage, II takes it all |
| 21 | Aethermend | things that wear | I | mends one use every 3 seconds while carried |
| 22 | Galewing | the Highland Glider | III | glides 12% faster a level |
| 23 | Skyharvest | pickaxes, axes, shovels, hoes | II | 12% a level for a block to give twice its drops (not with Silk Touch) |
| 24 | Starshot | the longbow | III | arrows fly 15% faster and strike 2 harder a level |

## The Sky Forge (v0.1.108, enchantment 25)

The Sky Forge (item 556, stone-host state 112, tiles 189/190) shares the anvil's screen with
`BetaMenuSystem.skyForge` set. `MarshintineSkyForge.work` returns an anvil `Work`:

| Rank | Ore | Levels | Effect |
|---|---|---|---|
| Skyforged I | 2 Zephyrite | 2 | +1 to every blow (and to a longbow's arrows), digs 6% faster |
| II | 4 Zephyrite | 4 | +2, 12% |
| III | 6 Zephyrite | 6 | +3, 18% |
| IV | 3 Sunshard | 8 | +4, 24% |
| V | 6 Sunshard | 10 | +5, 30% |

It takes swords, axes, pickaxes, shovels, hoes and the longbow. Skyforged has an altar weight of 0, and Sky chest
dressing never places it, so only the forge makes it. Being an enchantment, it stays with the item and joins at the
anvil. Craft: Sky Brick, Sunshard, Sky Brick / Zephyrite, Highland Anvil, Zephyrite / three Sky Brick.

## Past the altar

Sky loot can also carry classic enchantments **two levels past their top** when the top is III or more (Sharpness
VII, Efficiency VII, Power VII, Protection VI, Fortune V, Looting V, Unbreaking V and so on). `topLevel(id)` is the
hard cap the set table enforces. The altar and the anvil can never make these levels, but the anvil keeps them when
it joins. Protection still stops at 60% off unless Eonward is worn.

## How rich a Sky chest is

`MarshintineSkyRelics.richness(table)` sets how often a chest's gear and books turn to relics:

| Chest | Richness |
|---|---|
| The Crown Treasury | 1.0 |
| A Battle Tower's hoard | 0.7 |
| A Temple of Eon | 0.5 |
| A Shattered Tower reliquary | 0.4 |
| A sky crypt | 0.35 |
| A Battle Tower floor | 0.25 |
| A dome outpost | 0.22 |
| Anything else in the Sky | 0.18 |

Each enchantable item rolls a relic at that chance and a past-the-altar level at 0.6 of it. Books become relic books.
A chest that got nothing may still keep a relic book. Relic gear says **(SKY RELIC)** in its tooltip, and the anvil
now lists what its result will carry, in gold when a relic is in it.

## Armour of the Sky (v0.1.110)

- **The Harvester's set** (items 566 to 569): bloomgrain in the usual armour patterns. Each worn piece gives a crop or
  plant harvest a 15% chance to double, and the whole set 75% (`MarshintineEloyion.harvestMultiplier`). It applies to
  crops broken or picked, glow berries, seeds from ferns and grass, and the old crops.
- **The Eloyion Wings** (item 570, worn in the chest slot): tap jump twice to fly, as in Creative. They are found in
  the Crown Treasury (12% a chest) and in tower reliquaries (1%), and nowhere else.

## Enchanted scrolls (v0.1.145)

An enchanted scroll (item 647) holds a single enchantment, at no more than half that enchantment's top level, rounded
up. Its tag is an ordinary enchantment set, the same as an enchanted book's. Relic and Nexus Elder enchantments, and
any enchantment with no altar weight, are never written on scrolls.

- **Altar:** a blank scroll (a scroll with no writing, tag 0) on the base binds a scroll instead of a book. The cost
  is half the book's levels and half its rose dust, each rounded up. The scroll carries the first enchantment a book
  of that tier would roll, at half strength.
- **Anvil:** a scroll in the right-hand slot goes onto an enchantable item or an enchanted book like a book does, for
  half the cost. Each enchantment it adds is held to the scroll limit, and an enchantment already stronger than the
  limit stays as it is. Two scrolls with the same enchantment at the same level make one scroll a level higher, up
  to the limit.
- **Chests:** one old chest in five holds an enchanted scroll.


## Curses (v0.1.152)

Curses are enchantments 34..38 (Binding, Vanishing, Brittleness, the Bog and Hunger). They never come from the altar, they show in red, and nothing removes them. See [Leather and Curses](Leather-and-Curses.md).
