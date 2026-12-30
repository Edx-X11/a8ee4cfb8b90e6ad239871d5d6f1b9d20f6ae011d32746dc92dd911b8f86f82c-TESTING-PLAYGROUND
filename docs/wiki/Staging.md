# Timber Staging

*Added in Alpha v0.1.218.*

Timber Staging is a builder's scaffold: square poles at the corners, a low ledger and a middle ledger, a deck of planks on a rim, and rope lashings at every joint. Put it up beside whatever you're building and climb it.

## Making it

Six **Sticks** down both sides of the crafting grid with a **Rope Coil** at the top middle make six pieces.

```
Stick  Rope Coil  Stick
Stick             Stick
Stick             Stick
```

## Using it

- **Climb:** walk into it. **Jump** climbs, **Sneak** climbs down, and you never fall far inside it.
- **Stand:** its deck holds you up like a floor. Sneak on the deck to drop into the piece below.
- **Quick towers:** use staging on the top of a column and the new piece goes straight on the top of that column (up to 64 high).
- **Breaking** a piece takes no time at all.

## Reach

Every piece counts how far it is from a supported column:

- a piece standing on the ground is **0**;
- a piece standing on more staging takes the number of the piece under it;
- any other piece is one more than the nearest piece beside it.

A piece can be at most **six** out. Further than that it won't go up (you'll get a message saying why). Pieces hanging in the air show a frame underneath.

Break a lower piece and the staging works itself out again: anything that now reaches too far comes down, top first, and drops as items (in Creative it's simply gone). A second column carries an arm just as well as the first, so build a column at each end of a long walkway.

## Notes

- Mobs walk through staging; only a player stands on its deck.
- Places that aren't loaded always count as holding staging up, so nothing comes down at the edge of what's loaded.
