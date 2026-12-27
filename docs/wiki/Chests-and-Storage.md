# Chests and Storage

## Chests (v0.1.165)

A chest is a box of plain oak boards with darker edging at its corners and round its rim, an inset lid and an iron latch; open, its inside lies in shade. Its front turns to you when you place it. While you look inside, its lid swings open on its hinge, and it falls shut with a wooden knock when you close the screen.

**Double chests.** Place two chests side by side, facing the same way, and they join into one double chest: one long body and one long lid, the boards running on unbroken and the latch in the middle. Open either half to see all 54 slots as one six-row screen; SORT sorts both halves. Shift-clicking from your inventory fills one half, then the other.

- Chests behind or in front of each other never join, and a third chest beside a pair stays single.
- Break either half and the other goes back to being a single chest, keeping what it held (the broken half spills its things as always).

![A single chest and two double chests, lids open and shut](../screenshots/chests.jpg)

![A double chest's 54 slots](../screenshots/double-chest.jpg)

## Other storage

| Block | Slots | Notes |
|---|---|---|
| Wooden Barrel | 27 | Opens even with a block on top. |
| Crate | 27 | |
| Veil Coffer | 27 | Your own: the same contents from any coffer, in any world. |
| Hopper, Dispenser | | Machines with their own slots. |

The **SORT** button sorts the open container; **STACK** quick-stacks matching items from your inventory into chests, barrels and crates nearby.

## Coming

Tiers of chest and barrel (iron-bound, rose-gold, heartsteel), upgraded in place without emptying them.

## For developers

- `MarshintineChests`: chest state (facing bits 0..1, joined bit 2, half bit 3: the partner lies to the front's right when clear), joining and unjoining, partners, and the lids (a raised lid is left out of the chunk mesh and drawn each frame on its hinge).
- `MarshintineMeshBuilder.emitChest`.
- The chest screen's `chestPartnerKey`: a double chest's other half, its rows straight above the open half's in one tall panel (`panelTop`, `partnerRowY`). Each half keeps its own 27-slot record, so saves and co-op are unchanged.
- Showcase: `chestlid x y z`, `chestui x y z` with a shot named `..._chestui`.
- Tests: `V01165ChestsTest`.
