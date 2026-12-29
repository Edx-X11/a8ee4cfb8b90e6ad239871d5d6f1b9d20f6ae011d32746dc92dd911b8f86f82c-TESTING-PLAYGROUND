# Ropes and Lights

*Added in Alpha v0.1.204.*

![String lights between fence posts at dusk](../screenshots/string-lights.png)

## A proper rope

Leads, ropes and the new spans are now drawn as a twisted cord, like Minecraft's lead: a thin square rope of alternating light and dark turns that sags in a curve between its ends. Before, they were a flat line.

## Spans: rope fences, chain fences and string lights

![Rope fences and chain fences](../screenshots/rope-and-chain-fences.png)

To hang a span:

1. **Hold the item** that makes it (see the table).
2. **Use a fence, timber post, wall or lantern.** The rope ties on, and follows your hand.
3. **Use another fence, post, wall or lantern** within sixteen blocks. The span hangs between the two.

| Item | Span |
|---|---|
| Lead | a thin rope |
| Rope Coil | a thick rope, for rope fences |
| Iron Chain / Copper Chain | a hanging chain, for chain fences |
| Festoon Lights | string lights: a dark cable hung with little glowing bulbs |

- **Festoon Lights** are crafted from a Rose Torch either side of a Rope Coil (makes two).
- **Change the bulbs' colours:** use a fence or post with an empty hand. The sets are warm, rainbow, frost, Highland (red, green and gold) and rose.
- **Take spans down:** sneak and use a fence or post with an empty hand. Every span tied there comes down, and you get its items back.
- **Break an end** and its spans fall.
- **Change your mind** halfway: use the first end again to let go.

Spans sway a little in the breeze, more in the rain. Each world keeps them in `data/spans.txt`.

## Swinging lanterns

![Hanging lanterns on chains](../screenshots/swinging-lanterns.png)

**Hanging lanterns are entities now.** Instead of being baked into the chunk, each one hangs from its hook and sways gently in the wind (more in the rain). It swings properly when you brush past it, and its light stays where it hangs. The Field Notes page counts lanterns and spans among the things in the world.

## The Skin Wardrobe gallery

![The skin gallery](../screenshots/skin-gallery.png)

The Skin Wardrobe now opens on a **gallery** of every skin in your `skins` folder, each shown from the front. The one you're wearing is marked.

- **Click** a skin to pick it; click it again to wear it.
- **Wear** puts on the picked skin.
- **Edit** opens it in the Skin Workshop.
- **New Skin** makes a fresh starting figure (`my_skin_1.png` and so on) and opens it to edit.
- **Import PNG** brings in a skin from anywhere on your computer.
- **Save and Done** in the workshop saves your skin and brings you back to the gallery.

## Other changes in this release

![A planks block held as a cube](../screenshots/held-cube.png)

- **Blocks in your hand are cubes.** The newer blocks (the Scots pine, rowan and alder planks and logs, glass, copper, wool and many more) used to show in the hand as a flat cut-out. They're now 3D cubes like the older ones.
- **Tools are chunkier** in the hand, twice as thick.
- **Gentler view bobbing.** The step bob was being added twice, which made walking bouncy. It's now counted once and halved, much closer to Minecraft's.
- **Leaves stop shimmering.** The terrain textures now have mipmaps, so leaves, grass and fine patterns no longer flicker and sparkle in the distance. Cut-out textures keep their fullness, so trees don't thin out far away. To turn it off, set `video.mipmaps=false` in `options.properties`.
- **Softer leaves.** Breaking, placing and walking on leaves makes a soft rustle instead of a crisp hiss.
- **Peaceful means peaceful.** Some monsters still turned up on Peaceful (from structures, rifts, spawners and the rare riders). Now no monster stays on Peaceful, whatever spawned it. Bosses, harmless moths and bees, and any creature you lead stay.

## Feats

| Feat | How |
|---|---|
| Strung Up | Hang a rope or chain between two posts. (event `span_strung`) |
| Fairy Lights | String festoon lights between two posts or lanterns. (event `string_lights`) |
