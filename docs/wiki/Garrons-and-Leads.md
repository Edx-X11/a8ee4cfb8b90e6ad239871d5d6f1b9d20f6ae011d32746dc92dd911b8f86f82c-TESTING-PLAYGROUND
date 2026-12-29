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

### Coats and markings (v0.1.202)

![Chestnut, black, palomino, piebald and silver dapple garrons](../screenshots/garrons-coats.png)

There are eleven coats: **dun** (the commonest, with a dark stripe down the back), **bay**, **dappled grey**, **chestnut**, **black**, **palomino**, **cream**, **silver dapple**, **blue roan**, **piebald** and **skewbald**. Each one comes with its own mane (dark, flaxen or silver), legs (black points, pale feathering or the coat's own colour) and muzzle.

About half of all garrons also have a marking: **a star**, **a blaze** down the face, **white socks**, or **a blaze and white socks**. A herd is mostly one coat, with the odd stranger among them.

The model has jointed legs that bend at the knee and hock as the garron trots, a rounded barrel with shoulders, withers and a sloping croup, and a heavy mane falling to one side. The ears turn and now and then flick, and the tail moves in three lengths.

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

### Garron armour (v0.1.202)

![Leather, cobalt and astral barding](../screenshots/garrons-armour.png)

Lay the material out in a garron's shape:

```
M | . | .
M | M | M
M | . | M
```

| Armour | Material | Each blow |
|---|---|---|
| Leather Garron Armour | Coo Leather | a quarter turned aside |
| Cobalt Garron Armour | Cobalt Ingots | nearly half turned aside |
| Astral Garron Armour | Astral Alloy | two thirds turned aside |

Use it on your garron to put it on. The barding covers the face (a chamfron), the neck, chest, flanks, croup and shins. **Sneak and use the garron with an empty hand** to take the armour off, then the saddle (if it carries no saddlebags).

### Saddlebags

![A bay garron with barrels, hitched at a fence](../screenshots/garrons-saddlebags.png)

Use a **Storage Chest** or a **Wooden Barrel** on your garron to strap it on. Then **sneak and use** the garron to open its saddlebags. They work like any other container.

### When a garron dies

Its lead, saddle and chest or barrel drop where it fell, along with everything in the saddlebags.

## Skeleton garrons and bog garrons (v0.1.202)

![A skeleton swordsman on a skeleton garron](../screenshots/skeleton-garron.png)

Both are rare.

- **Skeleton garrons** walk the meadows and moors by night: weathered bone from the iron shoes up, a cage of curving ribs, a skull with teeth and a clacking jaw, and an ember deep in each eye socket.
- **Bog garrons** come out of the peat bogs by night or in the rain: peat-dark hide with moss in its creases, a rotted flank with the ribs showing, mud on its back, weed trailing from the belly and mane, and a sickly green eye.

Three in four carry a rider: a **skeleton swordsman** on a skeleton garron, a **drovi** on a bog garron. The rider sits astride in the saddle. A ridden steed **hunts you**: it gallops at you from up to 36 blocks away, and its rider strikes as they close.

![A drovi on a bog garron, in the rain](../screenshots/bog-garron.png)

Bring the rider down and the steed only wanders. Neither kind takes food, but **a saddle claims one**: use a saddle on a riderless skeleton or bog garron and it's yours to ride. A skeleton garron drops bones when it falls; a bog garron drops monster flesh.

## Feats

| Feat | How |
|---|---|
| On a Lead | Put a creature on a lead. |
| Hitched | Tie a creature to a fence. |
| A Pony of the Hills | Win a garron over. |
| In the Saddle | Ride a garron. |
| Packhorse | Strap a chest or a barrel on a garron. |
| Barded | Put armour on your garron. |
| The Bone Rider | Saddle a skeleton or bog garron once its rider has fallen. |

## For modders and the curious

- Item ids: **1228** Lead, **1229** Saddle, **1230..1232** leather, cobalt and astral garron armour. Mob kinds **41** `garron`, **42** `skeleton_garron` and **43** `bog_garron`. Mob sheet tiles 148..183.
- Each world keeps `data/garrons.txt`, one line per kept creature:

```
M kind dimension x y z yaw hp leash knotX knotY knotZ bond saddled pack coat baby id name armour
```

Here `leash` is 0 (none), 1 (the player) or 2 (a knot), `pack` is 0, 1 (chest) or 2 (barrel), `coat` holds the colour in its low four bits (0..10, in the order listed above) and the marking in bits 4..6, `armour` is 0..3 (added in v0.1.202, so older lines without it still load), and `name` is Base64 or `-`. Saddlebags are a container with the key `garron:<id>`.
- Scripts can listen for the events `lead_tied`, `hitched`, `garron_bonded`, `garron_ridden`, `garron_packed`, `garron_armoured` and `undead_steed`.
