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

Each material has a small palette and its own look:

| Material | Look |
|---|---|
| Iron | riveted plates with ridges |
| Gold | engraved diamonds and a sapphire |
| Rose crystal | facets and glints |
| Wool | knitted, with a red bobble and a blue stripe |
| Corundum-trimmed | steel edged in corundum, with a cut stone |
| Voidsilver | glowing veins |
| Astral | star-flecked plate rimmed in gold |
| Harvester's set | woven straw with a rope belt |
| Miner's helm | brass-bound, with a lit lantern on the brow |

The item pictures are painted to match.

**Leather** is reinforced leather: grey leather that takes the dye, with riveted steel fittings, straps and buckles that stay undyed. A Minecraft-format resource pack in `resourcepacks/` (a folder or a zip) can replace the leather textures on your own copy.
