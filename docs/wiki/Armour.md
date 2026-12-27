# Armour

Since Alpha v0.1.153, all worn armour uses Minecraft's model proportions, and every material has its own original texture. The code is in `MarshintineArmourModel` (shapes), `MarshintineArmourArt` (every material other than leather) and `MarshintineLeatherArt` (leather).

![Every set of armour on armour stands](../screenshots/armour.png)

## Shapes

Armour is drawn on the humanoid model in model pixels (1/16 of a block):

| Part | Size |
|---|---|
| Head | 8 x 8 x 8 |
| Body | 8 x 12 x 4 |
| Arms | 4 x 12 x 4 (3 wide for slim arms) |
| Legs | 4 x 12 x 4 |

The fit is close, after the Elegant Armour idea: the helmet, chestplate, sleeves and boots sit half a pixel out from the body, and the leggings a quarter of a pixel, so a full set nests neatly.

- Each piece is drawn in the space of the body part it's on, so sleeves and leggings swing with the arms and legs.
- It shows on the player in third person and on the figure in the inventory.
- Armour stands are built in the same proportions (two blocks of figure on a slate plate).

## Textures

Textures follow Minecraft's armour layout:

- **Layer 1:** helmet at 0,0; chestplate at 16,16; sleeves at 40,16; boots at 0,16.
- **Layer 2:** leggings at 0,16 and their waist at 16,16.

Helmets leave the face open, boots cover only the foot, and the waist covers only the hips.

Since v0.1.156 every piece is drawn from a **plate plan** first, the way a pixel artist shades a rounded plate lit from the top left. Each pixel gets one of six tones of its material, from outline to highlight:

- a bright rim along the top and the left
- a darker bottom and right edge
- a gentle fall of light down each plate

The plan also gives each piece real parts:

| Piece | Parts |
|---|---|
| Helm | crest, brow band, cheek guards, ear plates, neck guard; iron, corundum and voidsilver add a nose guard |
| Breastplate | neck opening, keel down the middle, pectoral plates, faulds, spine at the back |
| Sleeves | pauldron with a lip, a mail sleeve (knitted for soft sets), a bracer |
| Leggings | belt, buckle, split tassets, knee cops, a band below the knee |
| Boots | cuff, toe cap, sole |

The material then gives the tones their colours and adds its own surface:

| Material | Look |
|---|---|
| Iron | brushed steel with rivets |
| Gold | polished streaks, filigree and a sapphire |
| Rose crystal | facets that catch the light |
| Wool | a knitted Highland tartan in green and navy with a red line, ribbed cuffs, and a tam with a red bobble |
| Corundum-trimmed | steel with red corundum along every rim and a cut stone at the heart |
| Voidsilver | dark plate whose seams glow, with a glowing core |
| Astral | midnight-blue plate with gold rims, scattered stars and a four-point star on the breast |
| Harvester's set | woven straw with a red hat band and sash |
| Miner's helm | scuffed leather with brass binding and a lit lantern on the brow |

![Every set on armour stands (v0.1.156)](../screenshots/armour-v156.jpg)

The item pictures are painted to match: shaded from a lit top-left rim to a shadowed edge, with each material's surface.

**Leather** is reinforced leather: grey leather that takes the dye, with riveted steel fittings, straps and buckles that stay undyed. A Minecraft-format resource pack in `resourcepacks/` (a folder or a zip) can replace the leather textures on your own copy.
