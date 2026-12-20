# Development status (newest first)

## 2026-12-20 (afternoon)
- v0.1.19 first part done (`MarshintineStratosphere`, test `V0119StratosphereAndWeatherTest`): thin air, cirrus
  model, Sky Citadels in worldgen (genVersion 119), Highland Glider (wired), thunderstorms + lightning flash +
  thunder, Lightning Rods driving Marshdust, seasons (snow line, Options switch), items 377..382, states 12/13.
- Audit fix: Marshdust/alchemy keys had 12-bit Y (collided below -2048); now 13-bit.
- Audit pass 2 (networking): LAN discovery thread died for good on one malformed broadcast (now skipped; port and
  MOTD validated, list capped at 32); legacy LAN peers capped at 64 and their block edits bounded to the world;
  co-op STATE frames size-checked (negative size threw an unchecked exception); the guest loop now disconnects cleanly
  on a malformed host message instead of hanging. Still to audit: IRC mesh crypto paths, RBIScript host, UI screens.
- Still to do for v0.1.19:
  1. Storm Sentinel (21) and Sky Wisp (22) in `MarshintineHostiles` (FIRST/LAST range, models, AI, spawning via
     `MarshintineStratosphere.guardianAt`, drops 380/382).
  2. Wind Skiff vehicle entity (reuse `MarshintineCurrach` boat code; `skiffVelocity` + `wind`, 2 seats).
  3. Render the cirrus layer at Y 1100 (`HorizonSkyRenderer` / clouds) and apply `foliageTint(season)` in the mesh
     builder's grass/leaf colour.
  4. Lightning bolt visual (a jagged quad strip) in addition to the screen flash.

## 2026-12-20
- v0.1.18 released through GitHub Actions: the deep strata (Y -2300..2043), `.rbiregionxlav`, RGB light, AO and
  lighting-quality options, six biomes, rope / grappling hook / waystone lift / updrafts / depth-slice map.
- Repository set up: installers for Windows, Linux (x86_64, aarch64), macOS (Apple silicon, Intel) and FreeBSD,
  setup page (docs/), LICENSE, EULA, per-folder READMEs, CI, nightly builds, MarshLauncher Releases tab.
- Audit (first pass): javac -Xlint:all is clean apart from 10 redundant casts; no string == comparisons; no
  getBlock() in render/mesh code; world generation uses seeded randoms only. Real bug found and fixed: deep-strata
  edits before streaming (servers, scripts, falling blocks) created air sections -> `InfiniteChunkWorld.ensureDeep`.
  CI test failure fixed (LauncherOverhaulTest looked for the word "gradle" in a class path under ~/.gradle).
  Not yet audited in depth: networking (LanMultiplayer, MarshintineCoop, IRC mesh), RBIScript host, UI screens.
- Next: v0.1.19 (see DEVELOPMENT.md), and continue the audit with networking.
