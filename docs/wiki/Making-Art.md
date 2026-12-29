# Making Art for Marshintine (v0.1.199)

This is the place to start if you want to paint textures for Marshintine: a few blocks you'd like to look different, or a whole new look for the game. Everything here works without touching the game's code.

## 1. Get the starting pack

Start from **Marshintine Development Art**, the game's own look as a resource pack, with every picture as its own PNG file:

- **Download:** `art/Marshintine-Development-Art.zip` in this repository (it is also in your game folder under `art/`).
- **Or make a fresh copy in the game:** type `/artpack export` in chat. It writes the pack to `resourcepacks/marshintine_development_art_export`, made from the version you're playing, including anything added since the zip.

The pack is about 2,000 pictures:

| Folder | What's in it |
|---|---|
| `marshintine/textures/blocks/` | block faces: `peat.png`, or `alder_log_top.png`, `alder_log_side.png`, `alder_log_bottom.png` for blocks with different faces |
| `marshintine/textures/blocks/cell_COL_ROW.png` | art for models and effects: kettles, furniture, lanterns, Command Cores, crops, flames |
| `marshintine/textures/items/` | item icons, named by the item (`iron_lantern.png`, `command_core.png`) |
| `marshintine/textures/gui/gui_atlas.png` | the menus and HUD on one sheet |
| `marshintine/textures/environment/` | sky pictures such as the clouds |
| `index.txt` | every file, where it sits on the game's sheets, and what uses it |
| `pack.rbis` | the pack's name and version |

![A few of the pictures in the pack](../screenshots/dev-art-sample.png)

## 2. Set up to paint

- Any pixel-art editor works. Aseprite, LibreSprite, Krita, GIMP, Photoshop and Pixelorama are all good choices.
- Save as **PNG with transparency**.
- Unzip the pack into a folder of its own, outside the game, and work there.

## 3. Sizes

- The game's tiles are **64×64 pixels**.
- You can paint at **16, 32, 64, 128** pixels or anything in between. The game fits each picture to its tile: it grows small pictures pixel by pixel (crisp) and shrinks large ones by averaging (smooth).
- Keep one size across a pack so pixels match up next to each other. 16 px gives a classic chunky look. 64 px matches the game's own detail.
- Item icons on icon pages (most items added since v0.1.180) are 32×32 in game, so detail beyond that is averaged away.

## 4. The Marshintine look

Marshintine is the Scottish Highlands: soft, weathered, a little misty, never neon. Some guides that keep a pack feeling like home:

- **Palette:** peat browns, heather purples, moss and bracken greens, slate and granite greys, loch blues, the cream of fleece, tartan reds and greens. The Skin Workshop's palette is a good starting set.
- **Light:** light falls from the upper left. Give faces a slightly lighter top-left edge and a darker bottom-right edge.
- **Noise, not flat colour:** stone, peat and wool look best with soft variation, about ±8% brightness. Avoid pure black and pure white.
- **Leaves and grass are tinted by biome:** paint them in light, low-saturation greens and greys. The game multiplies in the biome's colour, so dark greens turn murky.
- **Tiling:** block faces repeat across walls and floors. Check the edges meet: put four copies side by side in your editor before saving.
- **Transparency:** glass, leaves, flowers, vines and plants use clear pixels. Fully clear or fully solid reads best. Half-clear is fine for glass.
- **Glow:** emissive bits (ores, lamps, runes) read best as small bright areas on darker stone.

## 5. Try it in the game

1. Put your pack folder, or a `.zip` of it, in the game's `resourcepacks` folder.
2. **Keep only the files you changed.** Delete the rest: any picture a pack doesn't have comes from the game, so updates bring new art to your pack automatically.
3. Restart the game. The log line `[ARTPACK] N block pictures from resource packs` confirms how many loaded.
4. Packs load in name order (`a_...` before `b_...`). If two packs change the same picture, the later one wins.

Your pack only changes pictures in memory. The game's own atlas files are never changed, so removing the pack always brings the original look back.

## 6. Item pictures by name and enchantment

To give an item its own picture when it's renamed at the anvil or enchanted (Old Morag the broadsword, say), see [Named Wares](Named-Wares.md). Those rules live in `marshintine/wares.rbis` in the same pack.

## 7. Skins

Character skins use the usual 64×64 layout and live in the `skins` folder. Paint them in the [Skin Workshop](Skin-Workshop.md), in the game or on the web.

## 8. Sending your art in

If you're painting the game's main look, send the finished pack (a zip is easiest). It's checked tile by tile, built in as the default look, and the current art stays available as Marshintine Development Art.

## Quick reference

| I want to change... | Put this file in my pack |
|---|---|
| a block that looks the same on all sides | `marshintine/textures/blocks/NAME.png` |
| one face of a block | `marshintine/textures/blocks/NAME_top.png` (or `_side`, `_bottom`) |
| model art (kettle, chair, lantern...) | `marshintine/textures/blocks/cell_COL_ROW.png` (see `index.txt`) |
| an item's icon | `marshintine/textures/items/NAME.png` |
| a renamed or enchanted item | a rule in `marshintine/wares.rbis` (Named Wares) |
