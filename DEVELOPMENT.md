# Developing Marshintine

Notes for whoever works on the code next (people, and the automated daily maintenance runs). Read all of it before
changing anything.

## Build and test

```
git fetch origin dev-libs && git checkout origin/dev-libs -- libs/   # LWJGL jars for offline builds (git-ignored)
tests/run-offline.sh                     # JDK only: compile game + launcher, validate RBIScript, run every suite
SUITES="XlaTest V0118RegionLightingAndVerticalityTest" tests/run-offline.sh
tests/run-all.sh                         # the same through Gradle (needs network); CI runs this
packaging/package.sh | package.ps1 | package-freebsd.sh   # installers (CI does this on every platform)
```

Every suite is a plain Java program printing `PASS`/`FAIL` and ending `ALL ... PASSED`. A change is done when every
suite passes, `RbisValidator` reports 0 errors, and a new suite (or new checks in the current version's suite) covers it.

## Releasing

Bump `version` in `build.gradle` and `MarshintineVersion.NUMBER`, add a `## Alpha vX.Y.Z: ...` section at the top of
`CHANGELOG.md`, push to `main`. The *Build and release* workflow builds every platform and creates release `vX.Y.Z`
with that changelog section. Pushing again to the same version refreshes its files. Every night a `nightly`
pre-release is rebuilt from `main`. MarshLauncher's **Releases** tab reads the list from the GitHub API.

## Rules that must never be broken

- **Original work only.** Never copy code, textures, sounds or data from Minecraft, its decompiled sources or other
  people's mods. Mods by the owner's friends may inspire ideas; reimplement them from scratch.
- **Never overwrite the atlases** (`textures/terrain_atlas.png`, `items_atlas.png`, `gui_atlas.png`,
  `terrain_atlas_master.png`). New faces and icons are painted in memory (`MarshintineAtlasExt*`, `MarshintineTextureFixups`).
- **Ids are append-only.** Block ids 0..255 are all taken: new blocks are *states* of existing ids (see
  `MarshintineStates114`, `IDS.md`). Next free built-in item id: **377** (dynamic ids start at 1024). Biome enum
  entries are appended only (ordinals are saved).
- **Saves**: never discard player data; never reset or overwrite saved realms; old formats migrate (read once, write
  the new format beside, leave the old file). `MarshintinePlayerData.VERSION` stays 3: add trailing tags instead.
- **No villagers spawning**: `SPAWNING_ENABLED = false`. Villager AI code may exist but stays unwired. Villages are
  abandoned; never write "living villages".
- **Don't replace** RBIScript, RBINBT or the RBI region formats with JSON/NBT. No new third-party dependencies.
- Rendering and meshing must never call `chunkWorld.getBlock()` (use snapshots / `getBlockIfLoaded`).
- Keep the grass-side overlay, the two-piece door and the `occludesLocal` cut-out exclusions working.
- Files are UTF-8 without BOM. Preserve each file's existing line endings: `RbiNbtStructureEngine.java` and
  `.rbinbt` files are CRLF; `HorizonSkyRenderer`, `SlashCommandSystem`, `uwu.starter.ps1` have one CR line;
  `MarshintineFarmingEngine` three; `SoundEngine` one CRLF line; `MarshLauncher/build.gradle.kts` has a BOM.
- `uwu.starter.ps1` must keep working (the owner's own start script).
- Back up before overwriting files on the owner's PC; never delete their files.

## Roadmap

Status is kept in `docs/dev/STATUS.md` (newest first). Remaining planned versions:

### v0.1.19 - the stratosphere and the weather
- Sky Citadels between Y 1200 and 1950, at most one per 36 x 36 chunks, guarded by Storm Sentinels and Sky Wisps.
- A cirrus cloud layer at Y 1100; jump height x1.25 above Y 900.
- Highland Glider (rides thermal updrafts, see `MarshintineVerticality.updraft`); Wind Skiff (two seats).
- Thunderstorms and lightning; Lightning Rods that send a 15-strength Marshdust pulse when struck.
- Seasons, 7 days each, can be turned off.
- Test `V0119StratosphereAndWeatherTest`.

### v0.1.20 - final Alpha
- Highland Compendium (hotkey L): advancements in 5 tabs with toasts, saved per player UUID,
  `game.advancements.grant` for scripts; a bestiary and a biome almanac.
- World presets: Superflat, Skyblock, Deep Cavern, Amplified Crags (MarshLauncher already lists them, enabled from
  game version 0.1.20 via `LauncherContent.presets`).
- An in-game `.rbicrate` mod manager; a balance pass.
- **Finish multiplayer and IRC**: Multiplayer menu with saved servers, direct connect and LAN discovery;
  server-authoritative world, mobs, drops, containers, Marshdust, signs, vehicles, time, weather and seasons synced to
  every client; other players' skins, armour, held items, animations and name tags; tab list with ping; server chat
  bridged both ways with the IRC mesh (`#server-<name>`); `/msg`, `/me`, `/kick`, `/ban`, `/whitelist`; join, leave
  and death messages; per-UUID player data on the server; reconnects, timeouts, version check. IRC: saved history,
  unread badges, friends' presence, invite-to-server cards. Signatures stay Ed25519. Still no villagers.
- Test `V0120CompendiumAndPresetsTest` (with a multiplayer section: two headless clients and a server in one process)
  and a full regression run. `DEVLOG_v0_1_20.md` describes the abandoned villages and says villager AI exists but is
  switched off.

### After v0.1.20
Daily maintenance: audit, bug fixes and small improvements, each covered by a check, released through the workflow.
