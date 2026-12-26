# Rendering and Lighting

- **Meshing**: `MarshintineMeshBuilder` turns a chunk snapshot into greedy-merged vertex buffers on the async
  mesher, with per-vertex sky light, block light, ambient occlusion (`aoMode` 0/1/2) and biome tints
  (grass, leaves, water; v0.1.19 adds a seasonal tint).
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
