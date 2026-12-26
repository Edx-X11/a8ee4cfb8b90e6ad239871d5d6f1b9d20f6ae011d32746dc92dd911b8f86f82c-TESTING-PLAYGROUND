# Lights and Dyes

Added in Alpha v0.1.151. The code is in `MarshintineLamps` (candles, lamps, burnt-out torches, Dyeable Candles) and `MarshintineDyes` (the fifty dyes).

![Candles and Dyeable Candles](../screenshots/candles.png)

## Candles

- **Crafting:** string over beeswax makes a Beeswax Candle. A candle crafted with one dye, or with two dyes (in any order), turns into one of the sixteen colours.
- **Placing:** up to four candles of the same colour stand in one block. Place another candle on a group to add it.
- **Lighting:** candles are placed unlit. Light them with Flint and Steel or a Rose Torch, and pinch them out with an empty hand.
- **Light:** each lit candle gives three levels of warm light, so four candles give twelve. A candle's own flame never lights its wax past soft (v0.1.152), so candles don't glow like neon.
- **Model (v0.1.152):** after Minecraft's candles and the Better Candles look. Each candle is a stubby stick three pixels square with a melted rim, one or two wax drips (different on each candle), a dark wick and, when lit, a small modelled flame (an amber outer flame round a pale core) drawn at full light. See `MarshintineLamps.model(meta)`.
- **Colours (v0.1.152):** the sixteen dyed colours are soft wax shades: about two fifths of the dye's strength, with the wax's cream showing through.
- **Breaking:** a group drops all of its candles.

| Colour | Dyes |
|---|---|
| Beeswax | none |
| Bone White | Bone |
| Charcoal | Charcoal |
| Heather | Heather Dye |
| Berry Red | Berry Dye |
| Sulfur Yellow | Sulfur Dye |
| Rose Pink | Rose Pink Dye |
| Sea Cyan | Sea Cyan Dye |
| Peat Amber | Peat Amber Dye |
| Moss Green | Sulfur + Sea Cyan |
| Loch Blue | Sea Cyan + Heather |
| Slate Grey | Bone + Charcoal |
| Mist | Bone + Sea Cyan |
| Thistle | Heather + Rose Pink |
| Bracken | Peat Amber + Charcoal |
| Gorse Gold | Sulfur + Peat Amber |

Candles are states of the crystal-cluster host (48). Their meta is `64 + colour * 8 + (count - 1) * 2 + lit`.

## Dyeable Candles

A Bone White Candle and beeswax make a white **Dyeable Candle**. Craft it with one to eight dyes, and any of the fifty dyes work. The colours mix the way Minecraft dyes leather:

1. Take the average of the colours.
2. Lift it until it is as bright as the average of each colour's brightest channel.

A white candle takes the dyes' colour alone. An already dyed candle mixes its own colour in too, so crafting again keeps blending. Any colour from `#000000` to `#FFFFFF` can be reached, and the tooltip shows the hex code (written `HEX RRGGBB`, because the game's font has no # sign).

- **In the inventory:** the colour is kept in the item tag (`0x40000000 | RRGGBB`; 0 means white). Dyeable Candles stack only with candles of exactly the same colour.
- **In the world:** a placed group uses metas 192..199, and its colour is saved by position in the realm's `candles.txt` as a hex code.

## Lamps and torches

| Light | How | Light given |
|---|---|---|
| Sea Lamp (stone state 160) | 4 glass and 4 sea shards round glow dust | 15, sea green; sea temples in new worlds have them on their corners and in their floors |
| Marshstone Lamp (stone state 161) | 4 slate and 4 marshdust round glow dust, makes 2 | 15, Marshdust blue; always on, needs no power |
| Burnt-out torch (Rose Torch with bit 8) | found on mineshaft walls in new worlds | none until lit again with Flint and Steel or a Rose Torch; breaks into a stick |

**Light encoding.** An emitter can carry its own level and colour: `MarshintineLamps.enc(id, level, colour)`, where bit 24 marks the encoding. The mesher reads it back through `emitterRadius`, `MarshintineLamps.rgbOf` and `MarshintineLamps.colourSlot`. A colour of a lamp's own claims a palette slot through `MarshintineLightColours.claim`.

## Honey blocks

Honey is drawn in the see-through pass: a clear amber skin with a darker core one pixel in. The skin's faces are hidden against other honey and against solid blocks. Its collision box is one pixel in from each side and two pixels down from the top, so you sink into it and settle against its walls. Falling past its side, you slide down at an even 1 block per second and take no fall damage.

## The fifty dyes

One source item makes two dyes. The exception is Watermelon, which takes two melon slices side by side, because one slice gives seeds.

| Id | Dye | Colour | Ground from |
|---|---|---|---|
| 216 | Heather Dye | `#8E4FB8` | Heather Fern |
| 217 | Berry Dye | `#B3262A` | Sweet Roseberries |
| 218 | Sulfur Dye | `#F2D23A` | Sulfur Crystal |
| 282 | Rose Pink Dye | `#F08FB4` | Wild Rose |
| 283 | Sea Cyan Dye | `#2FA9BA` | Sea Shard |
| 347 | Peat Amber Dye | `#C77A2A` | Peat |
| 681 | Bone White Dye | `#F4F1E8` | Bone Meal |
| 682 | Charcoal Black Dye | `#1E1C1C` | Charcoal |
| 683 | Flint Grey Dye | `#6E7074` | Flint |
| 684 | Ash Grey Dye | `#A8A6A2` | Highland Ash |
| 685 | Tattie Cream Dye | `#EADDB0` | Tattie |
| 686 | Straw Dye | `#E2C877` | Highland Wheat |
| 687 | Sandstone Buff Dye | `#D9B98A` | Sandstone |
| 688 | Gorse Yellow Dye | `#FFD21F` | Gorse |
| 689 | Autumn Gold Dye | `#D89A1E` | Golden Leaf Litter |
| 690 | Glowberry Gold Dye | `#F6B73C` | Glow Berries |
| 691 | Lichen Lime Dye | `#B4E04A` | Glowing Cave Lichen |
| 692 | Pumpkin Orange Dye | `#E8761C` | Carved Pumpkin |
| 693 | Tangerine Dye | `#FF9A3C` | Sky Carrot |
| 694 | Terracotta Dye | `#B45A3A` | Sea Clay |
| 695 | Rust Dye | `#9A3E1E` | Iron Scraps |
| 696 | Mushroom Brown Dye | `#7A5236` | Brown Mushroom Cap |
| 697 | Fawn Dye | `#B08A62` | Brown Toadstool |
| 698 | Reed Khaki Dye | `#A89A5E` | Loch Sugar Reeds |
| 699 | Toadstool Scarlet Dye | `#E0281E` | Red Toadstool |
| 700 | Garnet Crimson Dye | `#8E1030` | Ember Garnet |
| 701 | Watermelon Dye | `#F2546A` | 2 Melon Slices |
| 702 | Coral Pink Dye | `#F77E8E` | Pink Coral |
| 703 | Coral Salmon Dye | `#F5926A` | Coral Fan |
| 704 | Blossom Pink Dye | `#F7C2D6` | Cherry Blossom Leaves |
| 705 | Rose Quartz Dye | `#E7A6C2` | Rose Crystal Shard |
| 706 | Thistle Mauve Dye | `#B070C8` | Thistle |
| 707 | Amethyst Violet Dye | `#7A3EC8` | Highland Amethyst |
| 708 | Neep Plum Dye | `#6E2A5E` | Neep |
| 709 | Gloamite Dusk Dye | `#5A3A8A` | Gloamite Shard |
| 710 | Spore Lilac Dye | `#C6A8E8` | Spore Tuft |
| 711 | Gloomcap Indigo Dye | `#3A2E8E` | Gloomcap |
| 712 | Bluebell Blue Dye | `#4A62D8` | Bluebells |
| 713 | Cobalt Blue Dye | `#1E48B8` | Cobalt Ingot |
| 714 | Abyss Navy Dye | `#16224E` | Abyssite |
| 715 | Coral Blue Dye | `#3E9AE8` | Blue Coral |
| 716 | Periwinkle Dye | `#8C9AF0` | Marshdust |
| 717 | Lumen Aqua Dye | `#5EE8D8` | Lumen Moss |
| 718 | Shroom Teal Dye | `#1E8E8A` | Hollow Shroom |
| 719 | Leaf Green Dye | `#4E9A2E` | Valley Leaves |
| 720 | Moss Green Dye | `#5E7A2A` | Moss Clump |
| 721 | Kelp Olive Dye | `#5E6A1E` | Kelp |
| 722 | Lily Jade Dye | `#3EAA6E` | Lily Pad |
| 723 | Vine Forest Dye | `#2E5E2A` | Climbing Vines |
| 724 | Scrub Sage Dye | `#8EA27A` | Scrub Bush |
