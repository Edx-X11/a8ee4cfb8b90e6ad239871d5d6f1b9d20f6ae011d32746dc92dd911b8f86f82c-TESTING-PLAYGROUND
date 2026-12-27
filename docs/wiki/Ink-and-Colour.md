# Ink and Colour

*Since v0.1.161.* Torches in thirteen colours that light the land in their colour, colour codes for signs and chat, every dye on signs, letters that glow, and signs sealed with wax.

![Coloured torches and signs at night](../screenshots/ink-night.jpg)

## Coloured torches

Craft a Rose Torch with any dye for one coloured torch, or put eight torches round a dye for eight. The dye picks the nearest of the thirteen torch colours, so all fifty dyes work. A coloured torch can be dyed again.

| Colour | Some dyes that make it |
|---|---|
| Scarlet | Berry, Toadstool Scarlet, Garnet Crimson, Rust |
| Amber | Peat Amber, Pumpkin Orange, Tangerine |
| Gold | Sulfur, Gorse Yellow, Glowberry Gold |
| Lime | Lichen Lime, Leaf Green, Moss Green |
| Green | Lily Jade, Vine Forest |
| Teal | Lumen Aqua, Shroom Teal |
| Cyan | Sea Cyan |
| Blue | Bluebell Blue, Cobalt Blue, Coral Blue |
| Violet | Heather, Amethyst Violet, Periwinkle |
| Magenta | Thistle Mauve, Neep Plum |
| Pink | Rose Pink, Coral Pink, Rose Quartz |
| White | Bone White, Ash Grey, Tattie Cream |
| Frost | Spore Lilac |

They burn with a flame in their colour, cast light of that colour as far as a Rose Torch, burn out and relight like any torch, stand on the ground or hang on walls, and come back in their colour when broken.

## Colour codes

Type `&` and a code on a sign or in chat to colour what follows:

| Code | Colour | Code | Colour |
|---|---|---|---|
| `&0` | black | `&8` | dark grey |
| `&1` | navy | `&9` | blue |
| `&2` | green | `&a` | lime |
| `&3` | teal | `&b` | aqua |
| `&4` | red | `&c` | light red |
| `&5` | purple | `&d` | pink |
| `&6` | gold | `&e` | yellow |
| `&7` | grey | `&f` | white |

`&r` goes back to the sign's own ink. Codes take no room: a sign line still holds fifteen letters. An `&` that is not followed by a code letter is written as it is.

## Books and scrolls (v0.1.162)

The same codes work on every page of a book or scroll you write. A colour runs on from line to line until `&r` or another code, so a whole verse can be one colour, and codes take no room when a page wraps.

![A book page written in colour](../screenshots/ink-book.jpg)

## Named items (v0.1.162)

The Highland Anvil has a name field along its top. Lay a tool, weapon, piece of armour, book, banner or anything else that keeps its make on the left (plain stacks of blocks can't hold a name), click the field and type. Names hold up to 24 letters and can be coloured with the codes above. Naming costs a level, and can be done in the same go as mending or enchanting (one level more). Clear the field and take the item to remove a name, for nothing. A named item's tooltip shows its name, with what the item really is beneath; enchantments, trims and wear are kept.

![Naming a heartsteel sword at the anvil](../screenshots/anvil-name.jpg)

## Signs

- **Every dye**: any of the fifty dyes colours a sign's letters. The Writer's Table's eight inks still work as before.
- **Glow Ink** (Glimmer Dust and Charcoal, for two): use it on a sign and its letters shine in the dark with a dark rim round them. Plain letters now darken with the light round them, like everything else.
- **Beeswax**: use it on a sign to seal it. Nobody can change its words after that, but it still takes glow ink.

![The same signs by day](../screenshots/ink-day.jpg)

## For developers

- `MarshintineInk`: torch colours (Rose Torch state bits 4..7), colour runs (`runs`, `plain`, `visible`, `clip`, `drawCoded`), sign colour fields (`colourField`, `withField`, `signInk`), glow and wax flags (realm file `signs_ink.txt`), recipes and pictures.
- Coloured torch light uses `MarshintineLamps` light colours 3..15, so it takes the usual RGB light path.
- Sign records may carry `,#rrggbb` after the facing.
- Items 754..766 (the torches) and 767 (Glow Ink).
- v0.1.162: `drawLine` (a page line, carrying its colour on), `wrap` (by visible letters), `runs(text, startColour)`.
- v0.1.162 `MarshintineItemNames`: a name is one entry in an item's enchantment record, key 20000, value its line in the realm file `item_names.txt`; co-op shares them as `iname` records. Showcase: `anvilname` names the sword in an `_anvil` shot.
- Showcase: `signink x y z flags`; in `signtext`, write `~rrggbb` for a dye colour (`#` starts a comment in showcase scripts).
- Tests: `V01161InkTest`.
