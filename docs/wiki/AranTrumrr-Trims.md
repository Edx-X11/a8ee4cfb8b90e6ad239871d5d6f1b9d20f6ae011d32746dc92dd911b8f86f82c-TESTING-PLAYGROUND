# AranTrumrr Trims

Added in Alpha v0.1.154. The code is in `MarshintineTrims` (patterns, materials and drawing) and `MarshintineSmithing` (the Smithing Table's screen).

![Trimmed armour on stands, and flags flying from fence posts](../screenshots/trims.png)

## The Smithing Table

Craft a **Smithing Table** (item 745) from two Cobalt Ingots over four Timber Planks. It is a 3D block: an oak body with a dark iron top, a template lying on it, and a hammer and tongs hung on the front (standing-stone metas 16..19 by facing).

Its screen takes three things:

1. an **AranTrumrr Template** (item 746)
2. a piece of **armour** or a **tool or weapon**
3. a **material**

The trimmed piece comes out. This uses the template and one material, and the piece keeps its enchantments, curses, dye and wear. Trims change only how an item looks.

## Templates

Templates are found in chests, and each place gives its own patterns three times in four:

| Place | Trims |
|---|---|
| Shrines and graves | Knotwork, Celtic Cross, Triskele |
| Sea temples, sunken lochs | Tidemark, Birlinn, Salmon Leap, Lopan Wave |
| Keeps, watchtowers, dungeons | Crown, Claymore, Wolf Fang, Bound Grip |
| Monoliths, dwarven halls | Rune, Keeper's Eye, Dwarven Hammer |
| Sky islands | Sky Citadel, Storm Bolt, Eon Spiral |
| Villages | Thistle, Stag, Heather, Tartan Weave |
| Complexes, mineshafts | Undercity Gear, Ember Crack, Highland Ridge |

Each template carries a line of the Keepers' lore, shown in its tooltip and on the Smithing Table.

**Copying a template:** put it in the middle of seven Cobalt Ingots, with Smooth Stone in the bottom middle, to get two.

## Trims

- **30 armour trims:** Thistle, Stag, Saltire, Rune, Knotwork, Void Vein, Tidemark, Heather, Highland Ridge, Keeper's Eye, Clarsach, Birlinn, Wolf Fang, Salmon Leap, Sky Citadel, Undercity Gear, Nexus Star, Hollow Root, Ember Crack, Frost Fern, Storm Bolt, Crown, Claymore, Celtic Cross, Triskele, Tartan Weave, Moor Mist, Dwarven Hammer, Eon Spiral, Lopan Wave.
  - Since v0.1.156 each trim has its own 6 x 6 pixel-art emblem, worn on the breastplate and over the item's picture: a thistle, a stag's antlers, an anchor, a harp, a birlinn, a wolf's head, a crown, a claymore and so on.
  - Each also has a line pattern (diamonds, zigzag, waves, knotwork, rungs, studs, crenels, scales, checks and more). It runs along the armour's own seams: round the helm's brow, along the faulds, at the pauldrons' lip, the knees, the boot cuffs and the belt.
  - Some trims also edge the cheek guards, the spine and the bracers.
  - Every trim pixel is shaded: a bright point where light catches it, the metal, and a groove of shadow under each line. A trim reads as metal set into the plate, not paint on top.

![Trims on every set (v0.1.156)](../screenshots/trims-v156.png)
- **20 tool trims:** Bound Grip, Runed Edge, Knotted Haft, Thistle Pommel, Silver Inlay, Wave Etch, Star Etch, Vein Etch, Spiral Inlay, Stag Horn Grip, Saltire Guard, Ember Line, Frost Line, Keeper Script, Root Wrap, Eye Gem, Crown Cap, Tide Bands, Wolf Tooth, Rune Band.
  - Each lies along the tool's own shape: its haft, edge, head or outline.

**Materials** set the trim's colour:

- the sixteen metals, gems and shards: Cobalt, Rose Gold, Rose Crystal, Amethyst, Voidsilver, Gloamite, Ember Garnet, Abyssite, Heartsteel, Astral Gold, Sunshard, Sea Shard, Skeer Shard, Rift Shard, Quantum Shard, Loch Pearl
- **any dye**, in that dye's exact colour

**Where trims show:**

- on worn armour, on the player and on armour stands
- on tools in your hand
- on item pictures in every slot
- in the tooltip ("SALTIRE TRIM IN VOIDSILVER")

## How a trim is stored

A trim is one extra entry in the item's enchantment set: key `10000 + trim code`, value = material code.

- **Trim codes:** 1..30 are armour trims, 101..120 tool trims.
- **Material codes:** 1..16 for the metals, gems and shards, or `0x1000000 | rgb` for a dye.

`MarshintineEnchants.of` leaves it out, `any` doesn't count it (so a trim alone doesn't glint), and `withSet` keeps it. That means enchanting, curses, the anvil and the Sky Forge all keep trims, and world.dat needs nothing new.

## Banners in books (v0.1.154)

At a Writer's Table, a book has a **BIND BANNER** button. It takes a banner from your inventory and runs its design down the outer margins of every page, with a thin rule above and below. **UNBIND BANNER** gives it back. The book file gains an optional `banner=` line.

## Flags on fence posts (v0.1.154)

![Flags on fence posts](../screenshots/flags.png)

Place a banner on the side of a fence post and it flies as a flag: its hoist is held on the post by two iron brackets, and the cloth streams out sideways in eight strips. The wave runs out to the fly in gusts, and the fly droops a little.

Banners on poles and walls now swing gently about their bar, as Minecraft's do.
