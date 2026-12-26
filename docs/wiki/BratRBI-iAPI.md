# BratRBI-iAPI

BratRBI-iAPI (v0.1.148) is Marshintine's modding interface. Its code is in `src/main/java/xyz/etworks/bratrbi/iapi`.

Its overall shape follows the Beta 1.7.3 modding API StationAPI: mods enter in stages and talk through events and
registries. It shares no code with StationAPI, which is written against Minecraft's own classes. BratRBI-iAPI is
written for this engine and for RBIScript.

## The parts

| Class | What it is |
|---|---|
| `BratMod` | A mod: `id()`, `name()`, `version()`, and three stages, `preInit()`, `init()` and `postInit()`. |
| `BratRBI` | Registers mods and runs the stages. Every mod finishes a stage before any mod starts the next. A mod that throws is reported, and start-up carries on. |
| `BratEvent<T>` | An event. Listeners run in priority order (`EARLY`, `NORMAL`, `LATE`). A listener that throws is skipped and reported. |
| `BratEvents` | The game's events: `LIGHT_SOURCES`, `WORLD_LOAD`, `WORLD_UNLOAD`, `TICK` (every frame in a world) and `RELOAD`. |
| `BratRegistry<T>` | Namespaced names mapped to things. It is append-only, so numbers never shift, and it is frozen after start-up. |
| `BratIdentifier` | A `namespace:path` name; a bare path belongs to `marshintine`. |
| `BratLightSources` | The light-colour registry handed to `LIGHT_SOURCES` listeners. |

```java
public final class GlowJars implements BratMod {
    public String id() { return "glowjars"; }
    public void preInit() {
        BratEvents.LIGHT_SOURCES.register(lights -> lights.colour("monster_cage", 0x66CCFF));
        BratEvents.WORLD_LOAD.register(name -> System.out.println("opened " + name));
    }
}
```

The game wires it in through `MarshintineBratGlue`. That class:

- registers the built-in mods and runs the stages after scripts load;
- passes each stage to scripts as `:iapi_pre_init`, `:iapi_init` and `:iapi_post_init`;
- refreshes light colours at start-up, once the terrain texture is loaded, and on /reload (followed by
  `:iapi_reload`).

`/iapi` lists the mods.

## Script mods

`.rbicrate` mods stay sandboxed RBIScript. They use the stage events above and `game.light_source(...)` entries; see
[Data and Scripting](Data-and-Scripting.md).

## Better Light, the first built-in mod

`MarshintineBetterLight` (id `betterlight`) brings over the ideas of paulevs' Better Light mod for Beta 1.7.3, which
was released as CC0. It is rebuilt for this engine; none of the mod's code is used.

- **Smooth light.** Block light and sky light are worked out at each corner of a face. Each corner's value is the
  average of the open cells touching that corner on the lit side. A face whose four corners agree still merges
  with its neighbours. A face whose corners differ is drawn on its own, with light set corner by corner.
- **The corner rule.** When both side cells of a corner are solid, the diagonal cell is left out, so light never
  leaks round a solid edge.
- **Texture colours.** `"texture"` gives a light the colour of its own texture: the average of its brightest third of
  pixels, with saturation raised 1.35 times.
- **Blended colour.** Each vertex carries its block light as an RGB colour (floats 12 to 14, attribute `aBlkRgb`),
  worked out from every light within reach. The brightness is the strongest light's, and the hue mixes every light
  weighted by its strength to the fourth power, so the nearest light leads, overlapping lights blend, and colours stay
  rich. A light block's own faces glow evenly in its own colour. The colour is averaged over each face corner
  under the corner rule, just as the level is. A light given an exact colour (a `#RRGGBB` or `"texture"` entry)
  blends in that exact colour. The terrain shader reads `aBlkRgb` while `uBlendLight` is on; with Better Light off it
  falls back to the palette.
- **Dynamic coloured light.** Moving lights each carry a colour (`MarshintineDynamicLights.Light` r, g, b, uploaded as
  `uFireRgb[8]`), and so does the light in hand. The shader mixes them per pixel with the block light in the same way.
  The coloured moving lights are:
  - torches and lamps in hand or dropped, in their block's colour;
  - campfires;
  - Void Rifts (violet);
  - Sky Wisps (pale cyan);
  - Lost Miners' lanterns.
- **More colours.** The palette has 16 slots. The first 8 are the game's own; the other 8 are handed out to colours
  given through the iAPI. The shader reads the palette from the uniform `uLightPal[16]`, so a new colour needs no
  shader rebuild.

Better Light is switched in Options > Video > Water, Bloom, Haar... > **Better Light** (`video.betterLight`, on by
default).
