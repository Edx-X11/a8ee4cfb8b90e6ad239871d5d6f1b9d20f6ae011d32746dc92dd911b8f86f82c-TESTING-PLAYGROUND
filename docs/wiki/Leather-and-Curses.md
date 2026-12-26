# Leather and Curses

Added in Alpha v0.1.152. All of the code is in `MarshintineCurses`.

![Dyed leather and a cursed chestplate](../screenshots/leather.png)

## Dyed leather armour

Craft a leather helmet, chestplate, leggings or boots (items 258..261) with one to eight dyes. Any of the [fifty dyes](Lights-and-Dyes.md) works. The piece comes out in the mixed colour, which is worked out the way Minecraft dyes leather:

1. Take the average of the colours.
2. Lift it until it is as bright as the average of each colour's brightest channel.

A piece that is already dyed mixes its own colour in too, so you can keep blending. Crafting a dyed piece with **Purified Water** washes it back to plain leather.

- **Where the colour is stored:** armour never wears in this game, so the low 14 bits of its tag (which hold the wear on tools) hold the colour instead. That is 5 bits of red, 5 of green and 4 of blue, which gives 16,384 shades; 0 means undyed. Enchanting keeps these bits, so a dyed piece keeps its colour when enchanted, and dyeing keeps its enchantments.
- **Where you see it:** the colour shows on the piece's picture in the inventory and hotbar (`BetaMenuSystem.drawTintedIcon` paints the colour over the picture, keeping its shape), on your character in the inventory, and in the tooltip as `HEX RRGGBB`.

**Finding leather.** Highland Coos drop leather. Chests in village huts, village cellars, abandoned villages, watchtowers, dungeons and mineshafts hold leather and leather armour. Three pieces in four found in chests are dyed: either one of the fifty dye colours, or two of them mixed.

## Curses

Curses are enchantments 34..38. Their weight is 0, so the rune altar never gives them. They are shown in red, without a level number, and nothing removes them.

| Id | Curse | Goes on | Effect |
|---|---|---|---|
| 34 | Curse of Binding | armour | once worn, it can't be taken off (from the armour slot or with a right-click swap) until you die |
| 35 | Curse of Vanishing | anything enchantable | it disappears when you die (you keep the rest of your things) |
| 36 | Curse of Brittleness | tools and weapons | every use wears it twice as much |
| 37 | Curse of the Bog | armour | each cursed piece slows you by a tenth |
| 38 | Curse of Hunger | armour | each cursed piece adds exhaustion while you wear it |

**Where curses come from.** After a chest is filled, `MarshintineCurses.dressLoot` runs on its contents:

- one enchantable item in six gets a curse;
- one enchanted book in eight gets a curse alongside its enchantments.

An anvil carries a cursed book's curse onto an item like any other enchantment. The pristine treasure of the Eon temples, the Crown of the Shattered Tower and the Battle Tower top is never cursed. Temple dressing, Sky Gate dressing and the Sky relic "raise" all skip curses.

## Advancements

| Id | Name | How |
|---|---|---|
| `bound` | Bound for Good | try to take off bound armour |
| `vanished` | Gone with the Ghost | lose something to the Curse of Vanishing |
| `dyed_leather` | Dressed to Dye | dye a piece of leather armour |
