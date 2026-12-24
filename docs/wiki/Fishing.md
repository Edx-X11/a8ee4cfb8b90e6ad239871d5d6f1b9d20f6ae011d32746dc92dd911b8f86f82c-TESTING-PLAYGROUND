# Fishing

*The Seas Open, v0.1.116.*

Cast a line into any water with a fly-rod (a stick), a **Fishing Rod**, a **Cobalt Rod** or a **Sky Rod**. Wait for
the bobber to dip and reel in within two seconds.

## What bites where

| Water | Fish |
|---|---|
| Highland rivers and lochs | Loch Trout, Atlantic Salmon; Loch Pike in peat bogs and lochs |
| Frozen rivers and cold shores | Arctic Char |
| Temperate and cold seas | Herring, Mackerel |
| Kelp forests and coral seas | Lopan Crab, Mackerel |
| The Sky's ponds | Skyfin, Cloud Carp |
| The Hollow's waters | Gloomfish, Voidling Eel |
| The Misty Veil | Mistfish |

Cook any fish in a Rose Kiln. Cooked fish fill you far more than raw.

## Treasure

One catch in twenty is treasure instead of a fish: rose gold, amethyst, Heart Shards, baubles, a compass, a harpoon, a
music disc, or a waterlogged **Fisher's Log**. The Sky Rod and Luck of the Deep raise the chance.

## Rods

| Rod | Bites | Uses | Recipe |
|---|---|---|---|
| Fishing Rod | normal | 64 | three sticks on the diagonal, two string hanging |
| Cobalt Rod | 15% sooner | 160 | a Fishing Rod between two cobalt ingots |
| Sky Rod | 35% sooner, +2% treasure | 320 | a Cobalt Rod between two Zephyrite, a feather above |

## Enchantments

- **Lure** I to III: fish bite 15% sooner for each level.
- **Luck of the Deep** I to III: treasure 2.5 points likelier for each level, and now and then an extra fish.

Both go on any rod, at the Runestone Altar or with a book at the anvil. The Fisher's Cap (a bauble) makes fish bite
sooner too.

## The Fisher's Logs

Ten books, two of them rare, from the harbour of Lopan, the BurTINAIN Delta, the Sky's ponds and the Hollow's pools.
They tell of the war at sea, the night the fleets burned, Scortin Van Douric, and how the sea is healing. You find them
as fishing treasure and in sunken lochs and sea temples.

## For developers

- `MarshintineSeas`: the fish, the rods, `biteScale`, `treasureChance` and `roll`.
- Loot tables `fishing/catch`, `fishing/sky`, `fishing/hollow`, `fishing/veil` and `fishing/treasure` in
  `data/RBI_loot_tables/fishing.rbis`.
- Enchantments 26 (`lure`) and 27 (`luck_of_the_deep`) with `Fits.ROD`.

## Fishing baubles (v0.1.117)

The **Angler's Charm**, **Pearl Ring**, **Tidewarden Amulet** and **Net-Maker's Belt** boost treasure, bites and catches.
The [Baubles](Baubles.md) page has the table.
