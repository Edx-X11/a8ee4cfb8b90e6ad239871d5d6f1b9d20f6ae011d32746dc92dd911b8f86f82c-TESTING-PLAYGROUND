# Skin Workshop (v0.1.198)

The Skin Workshop is Marshintine's own skin editor. It replaces the old wardrobe grid: from the title screen, choose **Skins**. There's also a **web version** that works in any browser, so you can make a skin on a phone or a computer without the game.

![The Skin Workshop](../screenshots/skin-workshop.png)

## Painting

- **On the figure:** click and drag on the turning 3D figure to paint right onto it. Right-drag, or drag the background, to turn it. Use the wheel to zoom.
- **On the sheet:** paint on the flat 64x64 sheet beside the figure. Faint outlines show where each face of each part sits.
- Whichever you paint on, the pixel under the mouse lights up on both, so you always know what you're touching.

## Tools (keys 1 to 7)

| Tool | What it does |
|---|---|
| Pen | paints the colour |
| Erase | clears a pixel (on the outer layer, that makes a gap) |
| Fill | fills one colour on one face, never spilling onto another face or part |
| Pick | takes the colour under the mouse, then goes back to the pen |
| Light / Dark | shades a pixel a little lighter or darker, for soft shading |
| Speck | paints the colour with a little random variation, for wool, stone and tweed |

## Helpers

- **Mirror (M):** paint the left and right sides together. The left arm follows the right arm, and each face follows its other half.
- **Outer layer (O):** show or hide hats, jackets and other outer-layer pieces.
- **Head, body, arms, legs:** hide a part to reach what's behind it, for example the inside of the arms.
- **Arms:** classic (4 pixels) or slim (3 pixels).
- **Undo and redo:** Ctrl+Z and Ctrl+Y, 64 steps.
- **Colours:** a saturation-and-brightness square with a hue bar, a Highland palette (peat, heather, moss, slate, tartan reds and greens, skin tones, wool and loch blue), and your eight most recent colours.
- **New blank:** a fresh figure in plain clothes to paint over.
- **Prev and next:** move between the skins in your `skins` folder. Import PNG brings one in. Save a copy keeps a numbered copy.

Skins use the usual 64x64 layout, so skins made in other editors import and export as they are.

## The web Skin Workshop

![The web Skin Workshop](../screenshots/skin-workshop-web.png)

The web version has the same figure and sheet, tools, mirror, layers, parts, palette, undo and redo, plus touch painting and pinch to zoom. It remembers your skin in your browser. **Save PNG** gives you the file. Put it in the game's `skins` folder and pick it in the Skin Workshop.

The page is in this repository at `docs/skin-workshop/index.html`. Open it straight from a copy of the repository, or host it on any web host.
