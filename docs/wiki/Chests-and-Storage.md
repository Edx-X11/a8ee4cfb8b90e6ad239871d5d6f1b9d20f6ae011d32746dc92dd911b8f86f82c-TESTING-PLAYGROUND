# Chests and Storage

## Chests (v0.1.165)

A chest is a box of plain oak boards with darker edging at its corners and round its rim, an inset lid and an iron latch; open, its inside lies in shade. Its front turns to you when you place it. While you look inside, its lid swings open on its hinge with a click of the latch and a creak, and it falls shut with a wooden thud when you close the screen (v0.1.166). A double chest makes one sound, not two.

**Double chests.** Place two chests side by side, facing the same way, and they join into one double chest: one long body and one long lid, the boards running on unbroken and the latch in the middle. Open either half to see all 54 slots as one six-row screen; SORT sorts both halves. Shift-clicking from your inventory fills one half, then the other.

- Chests behind or in front of each other never join, and a third chest beside a pair stays single.
- Break either half and the other goes back to being a single chest, keeping what it held (the broken half spills its things as always).

![A single chest and two double chests, lids open and shut](../screenshots/chests.jpg)

![A double chest's 54 slots](../screenshots/double-chest.jpg)

## Chest tiers (v0.1.166)

Upgrade a chest in place, with everything still inside, by using a band on it.

| Band | Recipe | Makes | Slots | Double |
|---|---|---|---|---|
| Cobalt Band | 8 Cobalt Ingots round a plank | Iron-bound chest, from oak | 54 | 108 |
| Rose-Gold Band | 8 Rose Gold round a plank | Rose-gold chest, from iron-bound | 81 | 162 |
| Heartsteel Band | 8 Heartsteel round a plank | Heartsteel chest, from rose-gold | 108 | 216 |

- Bands go on one tier at a time. A double chest takes two bands, one for each half, and both halves rise together.
- Each tier shows it: iron straps and latch, rose-gold trim, or deep red heartsteel on darker boards.
- A chest bigger than six rows shows two pages' worth at a time; use the **<** and **>** buttons by the title (for example *LARGE HEARTSTEEL CHEST 1/4*).
- Break a tiered chest and it spills every page and gives back its bands.
- Only oak chests join when placed, so build your pair first and band it afterwards.

![Oak, iron-bound, rose-gold and heartsteel chests, and hooped barrels](../screenshots/chest-tiers.jpg)

![A large heartsteel chest, page 1 of 4](../screenshots/chest-pages.jpg)

## Other storage

| Block | Slots | Notes |
|---|---|---|
| Wooden Barrel | 27 | Opens even with a block on top. Iron hoops round its staves (v0.1.166). |
| Crate | 27 | |
| Veil Coffer | 27 | Your own: the same contents from any coffer, in any world. |
| Hopper, Dispenser | | Machines with their own slots. |

The **SORT** button sorts the open container; **STACK** quick-stacks matching items from your inventory into chests, barrels and crates nearby.

## Coming

Barrel tiers; barrels as ageing casks for the brewing update (the barrel's tier will set how fast drinks age).

## For developers

- `MarshintineChests`: chest state (facing bits 0..1, joined bit 2, half bit 3: the partner lies to the front's right when clear), joining and unjoining, partners, and the lids (a raised lid is left out of the chunk mesh and drawn each frame on its hinge).
- `MarshintineMeshBuilder.emitChest`.
- The chest screen's `chestPartnerKey`: a double chest's other half, its rows straight above the open half's in one tall panel (`panelTop`, `partnerRowY`). Each half keeps its own 27-slot record, so saves and co-op are unchanged.
- v0.1.166 tiers: state bits 4..5. Each tier adds a 27-slot record keyed `x,y,z#1` to `#3` (`pageKey`); `view` lists a chest's records (the left half's first), shown two to a page; `upgrade`, `refund`, `recipe`, bands 769..771. `SoundEngine.playChest`. Barrel hoops: `MarshintineMeshBuilder.emitBarrelHoops`.
- Showcase: `chestlid x y z`, `chestui x y z` with a shot named `..._chestui`.
- Tests: `V01165ChestsTest`, `V01166TiersTest`.
