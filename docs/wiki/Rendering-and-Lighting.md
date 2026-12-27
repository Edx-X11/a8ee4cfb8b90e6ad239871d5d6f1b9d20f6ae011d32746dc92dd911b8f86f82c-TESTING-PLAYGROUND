# Rendering and Lighting

- **Meshing**: `MarshintineMeshBuilder` turns a chunk snapshot into greedy-merged vertex buffers on the async
  mesher, with per-vertex sky light, block light, ambient occlusion (`aoMode` 0/1/2) and biome tints
  (grass, leaves, water; v0.1.19 adds a seasonal tint).
- **Face culling** (`openLocal`): a cube face is drawn when the block beside it lets you see through. Clear Glass,
  Rose Glass, ice, water and leaves all count, so the faces behind them are drawn; two blocks of the same glass or ice
  join with no face between them. Leaves follow **Smart Leaves**: on, the faces between two leaf blocks are hidden;
  off, every leaf face is drawn. (Before v0.1.170 clear glass and leaves hid the faces behind them, so you saw the void
  through them.) A flattened block (v0.1.170) draws with its own faces over its carrier; see
  [Blocks, Names and Ids](Blocks-and-Ids.md).
- **Terrain shader**: GLSL in `MarshintineTerrainRenderer`. The block-light channel carries level and colour
  together (`level + 2 * colour`); `MarshintineLightColours.glsl()` emits `blockRgb()` to decode it into one of
  sixteen palette colours (v0.1.148: eight fixed, eight given through [BratRBI-iAPI](BratRBI-iAPI.md), read from the
  uniform `uLightPal[16]`). Uniforms: `uRgbLight`, `uLightPal`, `uHeldColor`, `uSunShade`, `uSunDir`.
- **Better Light** (v0.1.148): smooth light set corner by corner, with the corner rule, and blended light colour per
  vertex (15 floats a vertex; the last three are the block-light RGB); see
  [BratRBI-iAPI](BratRBI-iAPI.md).
  Note: identifiers must avoid GLSL reserved words (`packed` broke strict drivers until v0.1.19).
- **Light engine**: sky light floods down and sideways (`StarlightNibbleEngine`), block light from emitters, capped
  at 1024 emitters per update; magma glows at level 10.
- **Sky**: sun, moon, stars and aurora (`HorizonSkyRenderer`), 3D clouds at Y 260 (`MarshintineCloudRenderer`), the
  cirrus veil at Y 1100, fog per biome and depth, sea haar, void fog, underwater wash, lightning bolts and flashes.
- **Particles**: `MarshintineParticles`, a pooled system of up to 6,144 particles in fixed arrays.
- **Textures**: the atlases are loaded from `textures/` and extended in memory (`MarshintineAtlasExt*`); code never
  writes the atlas files.

## Torches (v0.1.149)

`MarshintineTorches` builds the rose torch.

- **The model** is a 2-pixel stick box (tile columns 7 to 9, rows 10 to 16) with two crossed head panes (columns 5 to
  11, rows 1 to 10), drawn both ways round.
- **The state** uses the Marshdust mount numbers: 0 for the floor; 1, 2, 3 and 4 when the torch hangs on the north,
  south, west or east side of the block holding it.
- **A wall torch** has its foot against the wall, 2 pixels up, and leans 22.5 degrees out. The lean is a true rotation,
  so faces keep their winding. Our torch is taller than Minecraft's, so its foot sits lower than Minecraft's
  3.5 pixels, which keeps the flame inside its block.
- **Placing** needs a solid floor or a solid wall. Torches can't go on ceilings.
- **Breaking** the holding block, by mining or by a blast, drops the torch (`popAround`, called from
  `MarshintineMachinesGlue.onBroken`).
- **Particles** rise from the tip (`MarshintineParticles.torchAt`).

**Falloff curve** (Better Light): the shader raises block light to the power 1.7 (`uLightCurve`). Light stays full
beside a source and falls away faster, so each light throws its own pool.
