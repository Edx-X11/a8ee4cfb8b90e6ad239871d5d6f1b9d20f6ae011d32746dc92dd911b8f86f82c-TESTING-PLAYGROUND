# Playtest Fixes (v0.1.205)

*Added in Alpha v0.1.205.* Every fix here came from a playtest report.

![Flowing lava](../screenshots/flowing-lava.png)

## Lava flows

Lava used to be drawn as solid molten cubes, even where it was only a thin edge of flow. Now it's shaped like water. A source stands nine tenths of a block high, each step of flow is lower, and the surface slopes smoothly from cell to cell, so a flow runs down and spreads out the way water does. It has a new molten face too: dark cooling crust drifting on orange melt, with hot yellow seams. It still glows in the dark.

## Beds

![Beds and the compass dial](../screenshots/beds-and-compass.png)

- **The Highland Bed** had its pillow and blanket pictures on the wrong halves, so its pillow was printed at the foot. Now both halves are tartan, with a real turned-down sheet and a plump pillow at the head.
- **The coloured beds** (all sixteen colours and the Dyeable Bed) couldn't be placed. They place properly now.

## The Timber Door

![The timber door](../screenshots/timber-door.png)

The Timber Door was wearing the Slate Door's riveted iron. It now has its own oak boards, two cross rails and a brace, a four-pane window, iron strap hinges and a ring handle.

## Slabs give half a block

Breaking one of the natural slabs on hillsides used to give a whole block. Now a stone slab gives a Cobblestone Slab, and every other slab gives one block of its material (two half blocks make one).

## The Wayfinder Compass works

Holding the Wayfinder Compass shows a brass dial at the top of the screen. Its card turns as you turn, and its needle points to where it's set, with how far that is.

- **Use** it to turn the needle to the next place it knows: **home** (your bed, or where you first woke), **your mark**, and **where you fell** last.
- **Sneak and use** it to set **your mark** where you stand.

Your mark and your last fall are kept with the world (`data/compass.txt`). Away from the Highlands the needle only knows the places in that world. Where it knows none, it spins.

## Other fixes

- **Purple Hills granite** (the Heather Moorland): the big round granite blobs are gone from new land. Boulders there are fewer, smaller and half sunk, mixed with stone and mossy cobble. Tors are far rarer and smaller, and bare granite only shows on the steepest ground. Land you've already explored doesn't change.
- **Old lanterns in structures** now look like the new Iron Lantern, and the hanging ones swing.
- **Dropped blocks are little cubes**, including the newer blocks that used to drop as flat cut-outs.
- **Softer water sounds:** the shore laps quietly at uneven times instead of breathing in and out like a hiss, and swimming strokes push and drain away instead of sounding like breaths.
