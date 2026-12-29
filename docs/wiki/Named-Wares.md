# Named Wares

*Alpha v0.1.194.* A resource pack can give an item its own picture according to the name you gave it at the Highland Anvil, or whether it's enchanted.

![The hotbar: a sword and shears drawn from an example pack](../screenshots/named-wares.png)

## Making a pack

Put a folder (or a .zip) in the game folder's `resourcepacks/`, containing:

```
my_pack/
  marshintine/
    wares.rbis
    wares/
      old_morag.png
      gold_digger.png
```

`wares.rbis` has one rule per line:

```
// my pack
{ item: "iron_broadsword", name: "Old Morag", texture: "old_morag.png" }
{ item: "*_pickaxe", name: "Gold Digger", texture: "gold_digger.png" }
{ item: "highland_shears", enchanted: true, texture: "bright_shears.png" }
{ item: "rose_gold_cleaver", name: "*Butcher*", texture: "butcher.png" }
```

| Key | Means |
|---|---|
| `item` | The item's key (as in the Compendium or `IDS.md`) or its number. `*` matches anything, e.g. `*_pickaxe` |
| `name` | The anvil name. Case and colour codes (`&6`) don't matter, and `*` matches anything |
| `enchanted` | `true` or `false` |
| `texture` | A PNG in the `wares/` folder |

Each rule needs an `item`, a `texture`, and at least one of `name` or `enchanted`. Pictures must be square, from 16 to 128 pixels, so packs can be 16× up to 64× and more. The first rule that fits wins, and packs are read in name order. A rule whose picture is missing is skipped, and the log says so. Pictures must stay inside the pack's `wares/` folder.

The picture shows in your inventory, in chests and on the hotbar.


For block and item pictures in general (not by name), see [Making Art](Making-Art.md).
