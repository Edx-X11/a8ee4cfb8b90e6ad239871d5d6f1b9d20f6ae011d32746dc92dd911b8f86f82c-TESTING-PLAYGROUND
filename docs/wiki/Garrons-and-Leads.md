# Garrons and Leads

*Added in Alpha v0.1.201.*

![Garrons hitched at a fence](../screenshots/garrons-herd.png)

## The lead

A **Lead** is a length of rope with a cobalt ring.

**Recipe** (makes two):

```
rope coil | rope coil | .
rope coil | cobalt    | .
.         | .         | rope coil
```

- **Use it on a creature** to put it on the lead. This works on any creature, passive or hostile, but never a boss.
- **Walk, and it follows.** Past four blocks the lead pulls it after you, and it will hop up a step to keep up. Past twelve blocks the lead snaps and drops where the creature stands.
- **Use a fence, wall or timber post** while you lead creatures to hitch them all there with a knot. A hitched creature stays within three blocks of its post.
- **Use the post again**, or the hitched creature, to take them back on the lead.
- **Use an empty hand** (or another lead) on a creature you lead to let it go. The lead goes back in your pack.
- Break the post and the knot comes undone. The lead drops by the post.

Creatures on a lead or hitched to a post **never wander off or despawn**, even hostile ones. When you go through a gate or portal, creatures you lead come with you, and creatures left hitched wait where you tied them.

## Highland garrons

The garron is the sturdy hill pony of the glens: stocky and deep-bodied, with feathered legs, a thick mane and a dark stripe down the back. Coats come in **dun**, **bay** and **dappled grey**.

Herds of two to four graze the **Highland Meadows**, the **Heather & Gorse Moorland** and the **Lowlands**. Sometimes a foal runs with them.

### Winning one over

A wild garron won't let you up. Offer it **apples, oats or wheat** (use the food on it). Each one makes it a little more sure of you, and in a few tries it trusts you (hearts). A garron you've won over never wanders off.

Foals can't be ridden. Feeding a foal helps it grow up faster.

### Saddle and ride

**Saddle recipe:**

```
leather | leather | leather
leather | cobalt  | leather
```

Use the saddle on your garron, then use the garron to climb into the saddle.

| Key | In the saddle |
|---|---|
| W / S / A / D | walk on, back up, step aside |
| Sprint | gallop (about two and a half times walking pace) |
| Space | jump (about two blocks) |
| Sneak | get down beside it |

The garron takes the falls, so you won't get hurt landing a jump. It wades slowly through deep water.

![The view from the saddle](../screenshots/garrons-ride.png)

### Saddlebags

![A bay garron with barrels, hitched at a fence](../screenshots/garrons-saddlebags.png)

Use a **Storage Chest** or a **Wooden Barrel** on your garron to strap it on. Then **sneak and use** the garron to open its saddlebags. They work like any other container.

### When a garron dies

Its lead, saddle and chest or barrel drop where it fell, along with everything in the saddlebags.

## Feats

| Feat | How |
|---|---|
| On a Lead | Put a creature on a lead. |
| Hitched | Tie a creature to a fence. |
| A Pony of the Hills | Win a garron over. |
| In the Saddle | Ride a garron. |
| Packhorse | Strap a chest or a barrel on a garron. |

## For modders and the curious

- Item ids: **1228** Lead and **1229** Saddle. Mob kind **41** (`garron` in the mob tuning tables and `/summon`). Mob sheet tiles 148..155.
- Each world keeps `data/garrons.txt`, one line per kept creature:

```
M kind dimension x y z yaw hp leash knotX knotY knotZ bond saddled pack coat baby id name
```

Here `leash` is 0 (none), 1 (the player) or 2 (a knot), `pack` is 0, 1 (chest) or 2 (barrel), `coat` is 0 dun, 1 bay or 2 grey, and `name` is Base64 or `-`. Saddlebags are a container with the key `garron:<id>`.
- Scripts can listen for the events `lead_tied`, `hitched`, `garron_bonded`, `garron_ridden` and `garron_packed`.
