# Your own particle sprites

Put 16 x 16 PNG images here (larger ones are scaled down).

- A file named like a built-in sprite replaces it everywhere. For example, `leaf_a.png` changes the falling leaves and `glyph_3.png` changes one of the rune letters.
- Any other name, like `ember_heart.png`, adds a new sprite, up to 64 in all. Particle styles in `data/marshintine_particles.rbis` can use it by name: `sprite: "ember_heart"`.

White pixels take the particle's own colour, and coloured pixels keep their colour. Transparent pixels stay transparent.

Built-in sprite names: dot, square, sparkle, streak, rune_a, rune_b, rune_c, rune_d, leaf_a, leaf_b, feather, puff, ring, bubble, snowflake, mote, petal, cog, flame, drop, star, diamond, curl, crescent, glyph_0 to glyph_15.

The sprites are read when the game starts, and again when you type /reload.
