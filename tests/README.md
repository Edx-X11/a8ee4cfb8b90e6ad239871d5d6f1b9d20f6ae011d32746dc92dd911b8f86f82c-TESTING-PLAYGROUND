# Marshintine test suites

These are the checks run for every version (Alpha v0.1.3 to v0.1.12, the [[Baa Added Ideas]] and the final id
audit). They are plain Java programs (no test framework): each prints `PASS` / `FAIL` lines and ends with
`ALL ... CHECKS PASSED`, exiting with 0 when everything passed.

**Quickest way (Linux, macOS, FreeBSD, or Git Bash on Windows):** `tests/run-all.sh` builds the game and the launcher
with Gradle and runs every suite (`SUITES="XlaTest V0118RegionLightingAndVerticalityTest" tests/run-all.sh` for some).
GitHub Actions runs it on every push.

They were written and run in the build workspace. To run them on your own computer, build the game first, then point
them at this folder with `-Dmarsh.game`:

```
gradlew classes
javac -d build/tests -cp "build/classes/java/main;libs/*;<the LWJGL jars from uwu.starter.ps1>;MarshLauncher/build/classes/java/main" tests/*.java
java -Dmarsh.game=%CD% -cp "build/tests;build/classes/java/main;build/resources/main;libs/*;<LWJGL jars>;MarshLauncher/build/classes/java/main" xyz.etworks.marshintine.V0112Test
```

(Use `:` instead of `;` on macOS and Linux.) V018Test and V0111Test also need MarshLauncher's classes
(`gradlew -p MarshLauncher classes`). V015Test compares item icons with the texture atlases in `textures/`;
it was checked against the workspace copies, so with your hand-made atlases a few of its icon checks may report
differences that are only your own art. XrayTest and WorldgenTest generate terrain and take a minute or two.

V0114TextureAndWorldgenTest (v0.1.14) reads `textures/terrain_atlas.png` and `textures/items_atlas.png` for its texture
audit (it only reads them; the game never edits them) and generates a Dwarven City and a geode twice, in opposite
chunk orders, to prove they are seamless.

V0115AbandonedVillageTest (v0.1.15) plans villages over a 17 x 17 grid of cells, builds one twice in opposite chunk
orders, and checks it survives a region save and a co-op chunk message.

V0116MusicAndAudioTest (v0.1.16) renders all fourteen pieces (about half a minute) and drives the music director with
simulated frames; it needs no sound device.

V0117InfiniteIdsAndParticlesTest (v0.1.17) registers 12,000 dynamic items, saves a realm's id palette and renumbers
12,000 inventory slots after the ids move. It also drives the particle pool and its script hook, checks the title
panorama's glen, positional subtitles and the new options, and feeds damaged co-op chunk messages to the reader. It
needs no window.

LauncherOverhaulTest (MarshLauncher overhaul) needs MarshLauncher's classes too. It builds fake checkouts and Gradle
caches to check PLAY's class path, runs a headless server with its HTTPS web panel on free ports, and wires the
launcher's chat mesh to the game's. Its last part compiles the whole game the way the launcher does and starts it as a
`--server` in a temporary folder (about half a minute).
