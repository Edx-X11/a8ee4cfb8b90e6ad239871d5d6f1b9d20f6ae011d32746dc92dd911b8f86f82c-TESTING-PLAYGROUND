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
- Showcase: `signink x y z flags`; in `signtext`, write `~rrggbb` for a dye colour (`#` starts a comment in showcase scripts).
- Tests: `V01161InkTest`.
