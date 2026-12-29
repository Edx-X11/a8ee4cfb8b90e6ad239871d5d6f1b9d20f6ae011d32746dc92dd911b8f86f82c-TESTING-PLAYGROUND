# Polish Pass (v0.1.206)

*Added in Alpha v0.1.206.* This is the first of the polish releases, aimed at making the game look and sound consistent.

![Before and after: the 16-pixel faces smoothed](../screenshots/smoothed-faces.png)

## One look for every block

The terrain sheet's own pictures are painted at 64 pixels a side. But about 330 block faces added since v0.1.13 (the newer stones, copper, glass, crystals, workshop blocks and many more) are drawn by the game at 16 pixels and were simply blown up, so they showed hard square steps next to the finer art.

Now, when the game loads its textures, every face made only of those blown-up squares is redrawn:

- **Scale2x, twice:** the diagonals and curves are rounded off, keeping every colour and every hard edge, so nothing goes blurry.
- **A soft grain:** a fine and a coarser noise, a few percent each way, so flat surfaces get some texture.

Faces that already have real detail aren't touched. Neither are pictures from resource packs, which go on afterwards. Cut-out edges (leaves, flowers, bars) stay crisp, and see-through pixels stay see-through. To get the old look back, set `video.hdTiles=false` in `options.properties`.

## Softer sounds

All the game's sounds are synthesized as it plays. Many mixed raw white noise into the tone, and most played with no filtering at all, so they sounded hissy or crunchy and could clip. Now every synthesized sound:

- has its noise **coloured**, filtered near the pitch of the sound instead of full-band hiss;
- goes through a **gentle low-pass** (about 3.5 kHz in the open, darker when the sound is muffled by walls);
- is **softly limited**, so loud sounds round off instead of clipping.

The breathy water sounds were fixed in v0.1.205.

## Lava makes new sources

Like water, a gap between two lava sources now fills in as a new source. Before, lava never made new sources.

## Still to come

This pass fixes the blocky look everywhere at once. The next polish steps repaint the weakest faces by hand at full detail, starting with the ones you see most. Tell us which blocks or sounds still feel off.

## v0.1.207: Full-detail repaints

![The repainted blocks](../screenshots/full-detail-blocks.png)

The faces you see most were repainted at full 64-pixel detail, in the same painterly Highland style as the rest of the sheet:

| Block | What changed |
|---|---|
| Granite | interlocking grains of pinkish grey with black mica, white quartz and salmon feldspar |
| Calcite | chalky white with soft grey banding and faint veins |
| Basalt | dark columns with lit and shaded edges and gas pits; hexagonal column ends with a worn rim |
| Obsidian | near-black glass with violet flow bands and a few glints |
| Highland Ash | soft grey drifts with cinders and pale flecks |
| Copper (all four ages, block and cut) | mottled, gently brushed metal; the green patina creeps in as it ages |
| Drystane and Mossy Drystane | flat field stones laid dry, dark gaps, moss on the mossy one |
| Granite Setts | squared granite cobbles in rows |
| Whinstone and Sandstone Ashlar | cut blocks in running bond with fine joints and bedding |
| Gravel | rounded pebbles in greys and browns |
| Ice | see-through pale blue with white fracture lines and trapped bubbles |
| Highland Bricks | fired clay in running bond, each brick its own shade, pale mortar |
| Birch | chalk-white bark with dark lenticels and black scars; pale log ends |
| Sideways and mossy timber logs | now the sheet's own full-detail bark, turned (they were 16-pixel copies) |
| Slate, Mossy Slate and Thatch roofs | overlapping slates with shadowed laps; combed straw in bound courses |

All of them tile seamlessly. The smoother from v0.1.206 leaves them alone, because they already have full detail.

## v0.1.208: No more flicker

Leaves, stalagmites and toadstools flickered as you moved. Each of these sprites was drawn as a front picture and a mirrored back picture on exactly the same plane. The world is drawn without hiding back faces, so both pictures were drawn at almost the same depth, and which one showed through changed from pixel to pixel as the camera moved.

Now any picture that exactly repeats another (same corners, same texture) is drawn only once, because one picture already shows from both sides. A different picture on the same plane, such as an overlay, is still kept. The same fix removes the hidden doubled faces where wall sections meet, and the twin ladder face.

This release also repaints three more faces at full detail: **dark slate bricks** (long, tightly jointed Dwarven bricks), **standing stones** (weathered grey with green and gold lichen and a worn spiral carving), and **gravisand** (fine grey-violet sand with dark heavy grains).

## v0.1.209: Glass at full detail

![The glass family](../screenshots/glass-family.png)

All 22 glasses (rippled, frosted, crown, diamond-leaded, reinforced, old and the sixteen tints) are now painted at full detail over the sheet's own glass picture: its wooden frame, iron corners and light streaks. Before, they were built from a 16-pixel copy of it. Each keeps its own character: rippled bands of light, milky frost, the crown's bullseye, small diamond panes in lead, a cast wire grid, old green glass full of bubbles, and colour stained right through.


## Metalwork and doors (0.1.213)

The last named faces still on 16-pixel art are remastered at full detail, each keeping its own design: all nine sets of bars, copper glass, copper doors and trapdoors in their four weathering stages, the glass doors and trapdoors, the timber door and the drystane coping. Each picture is doubled twice with Scale2x so every bar, pane and plank stays where it was. It then gets bevelled edges lit from the upper left and its material's surface: brushed metal with glints, rust on rusted iron, verdigris that gathers in the crevices as copper weathers, wood grain, streaked glass and grained stone. A resource pack's own pictures are left alone.
