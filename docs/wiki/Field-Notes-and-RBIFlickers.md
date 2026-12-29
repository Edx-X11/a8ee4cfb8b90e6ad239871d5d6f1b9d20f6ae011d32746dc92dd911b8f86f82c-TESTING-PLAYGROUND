# Field Notes and RBIFlickers (v0.1.196)

## RBIFlickers, now in four pages

Options → Video → **RBIFLICKERS...** opens Marshintine's own tuning screen. It now has four tabs along the top, and it remembers the one you had open last.

![RBIFlickers pages](../screenshots/rbiflickers-pages.png)

| Page | What's on it |
|---|---|
| **Visuals** | Grassy Braes, Better Snow, Smart Leaves, bushy or flat leaves, emissive ores, connected textures, light halos, fancy or fast water |
| **World** | Little Lives (glimmers, flutterbies, moths), seasons, sea haar, snow drifts, ambient particles, light flicker, void fog, clouds |
| **Performance** | Fast GPU (picks the strong graphics card on laptops with two), VSync, smooth lighting, and the Fast Lane video options |
| **Tools** | Lagometer, FPS badge, coordinates, and which Field Notes page F3 opens on |

Some settings also appear on the Video and Effects pages. Wherever you change one, it's the same setting.

## Field Notes (the F3 screen)

Press **F3** to show Field Notes. **F3+P** turns to the next page, and **F3+G** still shows chunk borders.

1. **Overview:** version, frame rate, realm, biome or deep stratum, exact position, chunk, facing, sound physics (occlusion, reverb, echo), memory, chunk stream, and the block you're looking at with its number and its `marshintine:` name.
2. **World:** day number and clock time, part of the day, weather, season, sun phase, whether a rainbow is out or a roof is over you, the creatures within 64 blocks (how many are hostile or tame), tea warmth left, biome and seed.
3. **Performance:** frame time graph (frames slower than 60 FPS show in red), average and worst frame, render distance, VSync, graphics card, a memory graph, CPU cores and the chunk stream.
4. **Profiler:** the **frame wheel**, a pie chart of where each frame's time goes, with a legend in milliseconds and percent.

![The frame wheel](../screenshots/field-notes-wheel.png)

The frame wheel splits each frame into:
- **Terrain:** the world's blocks.
- **Water and glass:** see-through things, drawn second.
- **Entities and effects:** mobs, items, particles, lanterns' halos, critters, rainbows.
- **HUD and menus:** everything drawn flat on the screen.
- **Waiting and other:** the rest of the frame, including waiting for the graphics card and VSync.

If the game feels slow, the biggest slice tells you where to look. A big terrain slice means you should lower the render distance. A big entities slice usually means a crowded farm. A big waiting slice usually means VSync is capping you, or the graphics card is the bottleneck.
