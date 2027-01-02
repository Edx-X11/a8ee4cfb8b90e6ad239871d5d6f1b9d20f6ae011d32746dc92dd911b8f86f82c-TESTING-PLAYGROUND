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
with that changelog section. Pushing again to the same version refreshes its files. Every night (03:17 UTC, or by
hand) a pre-release named after the next version, `v<next>_Nightly` (v0.1.102 released -> `v0.1.103_Nightly`), is
rebuilt from `main`; older nightlies and the old `nightly` tag are deleted first, so only one is listed. The launcher
never offers a nightly as an update. MarshLauncher's **Releases** tab reads the list from the GitHub API.

## Rules that must never be broken

- **Original work only.** Never copy code, textures, sounds or data from Minecraft, its decompiled sources or other
  people's mods. Mods by the owner's friends may inspire ideas; reimplement them from scratch.
- **Never overwrite the atlases** (`textures/terrain_atlas.png`, `items_atlas.png`, `gui_atlas.png`,
  `terrain_atlas_master.png`). New faces and icons are painted in memory (`MarshintineAtlasExt*`, `MarshintineTextureFixups`).
- **Ids are append-only.** Block ids 0..255 are all taken: new blocks are *states* of existing ids (see
  `MarshintineStates114`, `IDS.md`). Next free built-in item id: **497** (dynamic ids start at 1024); next free Smooth Stone state **85**, terrain tile **157**, generation version **149**, mob kind **32**, mob sheet tile **121** (v0.1.80). Tool shapes in the crafting grid go through `MarshintineToolShapes` (trimmed 3 x 2 and 3 x 1 patterns). Biome enum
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

Status is kept in `docs/dev/STATUS.md` (newest first). Each daily maintenance run also writes `docs/dev/handoff/<yyyy-mm-dd>.md`: one
section per fix (what broke, where, what must stay). Read the newest ones before starting a version. Remaining planned versions:

### The road ahead (as of v0.1.170)
- Done in v0.1.170: the Flattening (every block named `marshintine:<key>`, 16-bit block ids beside the old bytes, a palette
  per realm). New blocks are flattened blocks from now on (`MarshintineFlatBlocks`, ids from 778), never states.
- Done in v0.1.171: Glassworks (22 glasses as blocks, panes and slabs; iron and weathering copper bars).
- v0.1.171 Glassworks: six kinds of glass and sixteen tints as blocks, panes and slabs, iron bars and weathering copper bars, and fixes after the Flattening.
- Done in v0.1.172: Glassworks II (copper families that weather, copper glass, glass and copper doors and trapdoors, four more bars; the Mason's Bench shapes every flattened cube).
- v0.1.172 Glassworks II: weathering copper blocks, cut copper, copper glass, copper and glass doors and trapdoors, four more bars, and the Mason's Bench shaping every new block.
- Done in v0.1.173: The Great Unstating (171 blocks that lived in a host block's states have their own ids, their
  items'; names, commands, the palette, structures, scripts and F3 use them; saves unchanged).
- v0.1.173 The Great Unstating: 171 blocks that lived in other blocks' states get their own ids (their items'); names, commands, palette, structures, scripts and F3 use them; saves unchanged.
- Done in v0.1.174: XLI regions and the new realm layout (`.rbiregionxli`: an index, a checksum per chunk, only
  changed regions written, blocks stored by their own ids; realms laid out as `realm.rbinbt`, `gamerules.rbis`,
  `blocks.palette`, `datapacks/`, `players/`, `worlds/<highlands|misty_veil|hollow|sky|nexus>/`, `data/`, `backups/`;
  older realms moved once after a full backup).
- v0.1.174 XLI regions and the realm layout: per-chunk checksums, saves that write only what changed, blocks stored by their own ids; realms laid out as worlds/, data/, players/, realm.rbinbt; older realms moved once after a full backup.
- Done in v0.1.175: The Taller World (Y -8196 .. 8187; new realms have three more deep tiers down to the bedrock at
  -8180; older realms keep their floor and deep strata; tall columns are meshed in bands).
- v0.1.175 The Taller World: Y -8196 .. 8187; three new deep tiers (Crystal Halls, Hushed Deep, Root Fire) down to bedrock at -8180 in new realms; older realms unchanged; tall columns meshed in bands.
- v0.1.176 Streaming Chunks: saved chunks are read from their region when asked for and changed far chunks are saved and let go (MarshintineChunkStream); nothing is lost between eviction and the write; servers stream too.
- v0.1.177 Smokehouse and Bloomery: smoked food that keeps you full longest, peat as the smoking fuel; bog iron from peat, the bloomery and iron blooms reheated into cobalt ingots.
- v0.1.178 Highland Woods: Scots pine, rowan and alder (log, planks, leaves, sapling), rowan berries, Stonecrust Logs (generation 174); the smokehouse and bloomery as 3D models with 64 px art.
- v0.1.179 World of Colour: wool in sixteen dyes and four natural fleeces, carpets, six original tartans in 2/2 twill, harling and limewash Paint Pots; the woods' leaves and bark redrawn.
- v0.1.180 Pottery and Flower Pots: unfired, terracotta, eight glazes and five carved designs on pots, jugs, urns and flower pots as 3D models; potted plants; built-in ids to 16383.
- v0.1.181 Bottles, Jars and the Press: sea shale and sea shale glass (generation 175), the Press, bottles, jars and crocks as models, pickling in brine, a pickled kind of every food.
- v0.1.182 The Drying Rack: jerky, dried salmon and stockfish, leather from raw hides, Monster Flesh and Monster Jerky; pickled kinds for all of them.
- v0.1.183 Weaving at the Loom: a tartan page on the Loom (two wool and a dye make four), and six Loom-only tartans with their carpets.
- v0.1.184 the Controller Overhaul: a Controller options page, layouts and rebinding, pad-family button names, analog walking, round dead zone and aim curves, and button prompts.
- v0.1.185 the Highland Larder: oats, kail, leeks and Glowbells as 3D crops, the Cooking Pot and its twelve dishes, oatcakes and tarts, food you can set down on plates or tables, pickled greens, and the 3D campfire.
- v0.1.186 the Caves Overhaul: tunnels, noodles, pillared caverns, flooded caves, ravines and cave life from the surface to the Hushed Deep; classic animated campfire flames; denser crops.
- v0.1.187 Cave Lakes: flooded caves as lakes with ragged rock plugs at their ends, in bigger stretches (generation 177).
- v0.1.188 Cozy I: the Copper Kettle and five teas, the Croft Stove, smoke columns, fire crackle, light halos, optional depth of field and colour grade.
- v0.1.189 Cozy II: glimmers, flutterbies, lamp moths, the dawn chorus and heavier blossom petal falls.
- v0.1.190 Cozy III: rain on the roof, crickets and frogs on warm nights, rainbows after showers.
- v0.1.191 Cozy IV: chairs and stools you sit on, tables, shelves, the stone fireplace, window boxes, bunting and rag rugs.
- v0.1.192 Grassy Braes: bushy leaves, and the land-look switches renamed to our own names.
- v0.1.193 Fast Lane I: our own names for borrowed ideas, far animals thinking less often, the background log writer, the fast GPU on laptops.
- v0.1.194 Named Wares: resource packs picking item pictures by anvil name and enchantment, 16x to 128x.
- v0.1.195 Lanterns and Rose Vines: iron and copper lanterns with 14 glow colours and hanging, iron and copper chains, new vine art with strand tips and scattered roses.
- v0.1.196 Field Notes and RBIFlickers pages: a four-page F3 with the frame wheel profiler; RBIFlickers split into Visuals, World, Performance and Tools.
- v0.1.197 Command Cores and the full frame wheel: Command, Looping and Linked Cores with a 32,000-character editor, RBIScript mode and /summonitem; the profiler tree behind the frame wheel with F3+digit drill-down.
- v0.1.198 Skin Workshop: 3D and flat skin painting with mirror, shading, fill, undo and a Highland palette; a web version.
- v0.1.199 Marshintine Development Art: every picture as a named PNG, resource packs replacing any block or item picture at any size, /artpack export, and the Making Art wiki.
- v0.1.200 Feats: the Compendium's Hearth & Home page with sixteen feats, FEAT EARNED! toasts, and the moments sent to scripts.
- v0.1.201 Leads and Garrons: leads on any creature, knots on fences, and rideable Highland garrons with saddles and saddlebags.
- v0.1.202 Garrons II: a jointed, finer garron model, eleven coats with markings, three tiers of garron armour, and rare skeleton and bog garrons whose riders hunt you.
- v0.1.203 Highland Herds: Minecraft-style breeding and favourite foods for every animal, finer wolves in four coats, the fox, hare, wildcat, badger and red squirrel, and the starbells of the night sky.
- v0.1.204 Ropes and Lights: twisted ropes, rope and chain fences, string lights, swinging lanterns, the skin gallery, cubes in hand, gentler bobbing, mipmaps, soft leaves and the Peaceful fix.
- v0.1.205 Playtest Fixes: flowing lava, beds, the timber door, slabs, the Wayfinder Compass, moorland granite, lanterns in structures, dropped cubes and softer water sounds.
- v0.1.206 Polish Pass: the blocky 16-pixel faces smoothed to match the rest, softer synthesized sounds, lava that makes new sources.
- v0.1.207 Full-Detail Faces: granite, basalt, copper, drystane, gravel, ice, bricks, birch, logs and roofs repainted at full detail.
- v0.1.208 No More Flicker: sprite and two-sided quads are drawn once (leaves, stalagmites and toadstools stopped flickering); dark bricks, standing stones and gravisand repainted.
- v0.1.209 Glass at Full Detail: the whole glass family repainted over the sheet's own glass.
- v0.1.210 Mountain Goats: feral goats, goat horns, drinking horns with ale, mead, whisky or potions, and 27 horns to blow.
- v0.1.211 Champions: the three champions as real fights with their own bodies, sizes and moves; bigger, detailed goats.
- v0.1.212 Cute Goats: goats redrawn stylised and cute, with painted faces.
- v0.1.213 Metalwork and Doors: the last 16-pixel bars, copper, doors and coping remastered at full detail.
- v0.1.214 Softer Sounds: a band-limited voice for the synthesizer and a natural waver on long calls.
- v0.1.215 Two-Factor Sign-In: authenticator codes for launcher profiles, with our own QR drawer and backup codes.
- v0.1.216 Carpentry: timber framing at the Joiner's Bench, cut with tiered carpenter's tools.
- v0.1.217 Carpentry Tidied: the framing shapes on one clean grid.
- v0.1.218 Timber Staging: a climbable scaffold with a reach of six.
- v0.1.219 Highland Minds: the Farm: personalities, needs, senses, memory and moods for the farm animals.
- v0.1.220 Highland Minds: the Wild: minds for the wild animals; the mood marks are gone.
- v0.1.221 Foxes and Badgers: foxes hunt, carry things and sleep curled up; badgers dig and bite back.
- v0.1.222 Highland Industry I: waterwheels, windmills, axles, gear housings, millstones and saw benches.
- v0.1.223 Highland Industry II: the hand crank, the trip hammer (two ingots from one ore) and the Croft Harvester.
- v0.1.224 Highland Industry III: the Bore Rig.
- v0.1.225 Belts and Chutes.
- v0.1.226 the Winnowing Fan.
- v0.1.227 the Delving Frame and the Spoil Vault.
- v0.1.228 the Stone Grinder, Pebble Paving and the Void link.
- v0.1.229 the Power Update.
- v0.1.230 Highland Industry IV: the Bellows.
- v0.1.231 the Screw Press.
- v0.1.232 the Mixing Vat.
- v0.1.233 Highland Industry V: the Lift Winch.
- v0.1.234 Highland Industry V: the Turntable.
- v0.1.235 Highland Industry V: Platform Stops.
- v0.1.236 Highland Industry VI: the Sorting Gate.
- v0.1.237 Highland Industry VI: the Millwright's Bench.
- v0.1.238 Highland Industry VI: the Chest Gauge.
- v0.1.239 Highland Industry VI: the Shaft Clutch.
- v0.1.240 Highland Industry VI: the Rock Breaker.
- v0.1.241 Highland Industry VI: the Block Setter, and chutes fixed.
- v0.1.242 Highland Industry VI: the Gleaner.
- v0.1.243 Highland Industry VI: the Bucket Elevator.
- v0.1.244 Highland Industry VI: the Belt Crossing.
- v0.1.245 Highland Industry VI: the Belt Trip.
- v0.1.246 co-op for sorting gates and benches.
- v0.1.247 Highland Minds for monsters.
- v0.1.248 reading monsters, and Mould Crawlers.
- v0.1.249 lantern light keeps unaware hunters off.
- v0.1.250 cave dwellers see you by your light.
- v0.1.251 the Belt Gate.
- v0.1.252 the Belt Fork; the Gleaner leaves every piece of belt alone.
- v0.1.253 co-op: kept contents come out when someone else breaks them; guests keep hunger, saturation and levels.
- v0.1.254 audit of the Undercity station sync: shared in co-op, only its own blocks change.
- v0.1.255 the Void Storage Network keeps each world's parts apart.
- v0.1.256 Highland Minds: animals mind the rain; trees are shade for night animals.
- v0.1.257 Highland Minds: snow sends animals to cover; thunder spooks them.
- v0.1.258 the Rain Barrel.
- v0.1.259 Highland Minds: hens go to roost and lay sooner there.
- v0.1.260 the Watering Can.
- v0.1.261 hares raid crops; the Scarecrow.
- v0.1.262 foxes won't take prey in lamp light; animals no longer hop fences.
- v0.1.263 the Nest Box; goats no longer leap fences.
- v0.1.264 the Timber Feller.
- v0.1.265 quality: felled pines drop their crowns; barrels and nest boxes show what they hold.
- v0.1.266 machines show their load; composter bands fixed.
- v0.1.267 the vat shows its dye; the generator glows only while it burns.
- v0.1.268 the Butter Churn, butter and bannocks.
- v0.1.269 the Cheese Press and crowdie; churn milk fix.
- v0.1.270 machines' work no longer carries between realms.
- v0.1.271 peat: the Tushkar, turves and dried peat.
- Next: more Highland Minds for monsters (cave dwellers, the Pale Miner by sound), then more industry; inspired by Create, Better Than Wolves and IndustrialCraft, all in our own names and code. Then Highland Minds for monsters.
- Then:
  brewing and the copper still, pack sync and Server Textures for servers.
- Before release: **Profiles and Stores**. Store builds for Steam (Steamworks), Epic (Epic Online Services), GOG
  (DRM-free, optional Galaxy) and itch.io; single player works offline everywhere; a profile is linked once to a
  store purchase, and a small licence service lets online play, official servers and friends check ownership (the
  Minecraft model). No obfuscation for now (decided 2026-12-27); make the GitHub repo private before selling.
- Before release: **the demo build**. A separate demo edition: one realm, "Highland Demo", seed 505, the normal
  world type, game rules fixed and no cheats (no Creative, no commands, no Game Rules screen, no data packs or mods), ending after 7 in-game
  days with a "buy the full game" screen; the demo realm can be carried into the full game.

### v0.1.19 - the stratosphere and the weather (DONE)
See CHANGELOG.md. Test: `V0119StratosphereAndWeatherTest`.

### v0.1.20 - final Alpha (DONE)
See CHANGELOG.md and DEVLOG_v0_1_20.md. Test: `V0120CompendiumAndPresetsTest`.

### v0.1.21 - fixes, full tool sets and light (DONE)
Keep the look and feel: original Highland names and pixel art painted in memory (never overwrite the atlases).
- Bug-fix sweep from the audits (STATUS.md) and anything CI or players report.
- Full tool sets with a classic progression: Wood -> Slate -> Iron -> Cobalt -> Corundum, each with pickaxe, axe,
  shovel, hoe and broadsword; harvest tiers (what each tier can mine), mining speed and durability per tier;
  recipes in data/marshintine_recipes.rbis; icons for every tool. New ids append after the last used item id.
- Lighting engine: smoother sky-light falloff into caves, light from held items in the RGB channel, emissive blocks
  glowing through fog, and a quality setting that keeps low-end machines fast.
- Test `V0121ToolsAndLightTest`.

### v0.1.22 - the Old Keeps and the Void Gate (DONE)
See CHANGELOG.md. Test: `V0122KeepsAndVoidGateTest`.
- "Old Keeps": rare buried fortresses (one per large region, deep underground) built from slate and dwarven brick:
  corridors, a library, a cell block, store rooms with loot, a fountain hall, and a portal room with a ring of
  Void Gate frames over a void pool. Finding one is helped by a craftable Wayfinder (points to the nearest Keep).
- The Void Gate: fill the frames with Void Eyes (crafted) to open a gate to a small, dark Void dimension, fitted to
  the game's existing dimension code (the Misty Veil), with a guardian and a reward. No copying of anything.
- More bug fixes, more audit, version 0.1.22. Test `V0122KeepsAndVoidGateTest`.

### "The Hollow Awakens" (v0.1.23 to v0.1.26)
The Hollow becomes a full dimension: mouldy, mushroom-grown, hazy and spooky. Inspiration: a mix of a floating end
dimension, a hot underworld and a dark, sound-sensitive deep, but every block, creature, sound and structure is our own.

### v0.1.23 - mould and mist (DONE)
Five Hollow biomes on a 700-block archipelago, giant and glowing mushrooms, mould, haze, drifting spores, the radiative
crackle and hum, a six-piece Hollow soundtrack, Mould Crawlers and Spore Drifters. Test `V0123HollowAwakensTest`.

### v0.1.24 - ruins, bones, ores and gear (DONE)
Test `V0124HollowRuinsAndGearTest`.
- Hollow ruins on basalt mountains: broken halls, stairs and towers of hollowstone brick on the Basalt Spires.
- Giant skeleton remains in the Bone Barrens: ribcages, skulls and spines of bone blocks, some half-buried.
- Hollow ores (two or three original ores in hollowstone, e.g. a pale void-silver and a glowing gloam crystal) and a
  full Hollow toolset and armour set above Corundum, with harvest tiers.
- Sound-sensitive veins (sensor blocks that hum and wake nearby creatures when you run or mine), hot vents in the
  Spires. Audit: UI screens, IRC mesh crypto paths.

### v0.1.25 - the sky shipyards and the Void Storage Network (DONE)
Test `V0125VoidNetAndDerelictsTest`. Also: classic-style crash reports with quips.
- Derelict Hollow airships drifting between isles, with loot and lore; Hollow shipwright yards with the Airship
  Wright's Bench (a workstation, not an NPC) and blueprints.
- The Void Storage Network: an original item network (a Void Core, storage cells, cables, terminals for searching
  and crafting, import and export buses) powered by Hollow materials.

### v0.1.26 - Highland airships (DONE)
Test `V0126AirshipsTest`. "The Hollow Awakens" is complete.
- Build and fly airships in the Highlands: a passenger airship and a cargo ship with a hold, assembled from parts
  made at the Airship Wright's Bench; helm, envelope, engines and propellers; saved with the realm.

### v0.1.27 to v0.1.32 - polish to a high standard
Ideas and inspiration from classic and modern block games (their wikis), Terraria and well-loved mods (an alchemy
and adventure mod, a sky dimension, a giant-creature mod); everything we make is our own.
- v0.1.27 (DONE, test `V0127ControlsTest`): `MarshintineControls`; 32 rebindable actions on keys or mouse buttons
  (attack, use and pick included), paged Key Binds screen, tap-to-break, Ctrl+Click as Use, toggle sneak and sprint,
  scroll accumulator with speed and invert, raw mouse, touchpad and mouse presets, damage tilt, show hand. Fixes:
  F2 changed the weather, R teleported in survival, stray F6 weather toggle, zoom while typing.
- v0.1.28 (DONE, test `V0128AudioTest`): audio management. Sound effects, rain, wind and acoustic tones now go
  through `MarshintineAudioMixer` (one 16-bit stereo line at the device rate, cubic upsampling from the 22,050 Hz
  mix, TPDF dither, soft limiter, 40-voice cap, declicked edges, a larger buffer on macOS, reopenable with an
  Output Buffer option). No 8-bit audio is left.
- v0.1.29 (DONE, test `V0129HollowDepthsTest`): `MarshintineHollowDepths`, four more Hollow biomes (Crystal Shelf,
  Ashen Hush, Rootwood Hang, Glowmire), items 436..439, states 36..39, tiles 90..95. Fix: overworld chill in the
  Veil and the Hollow.
- v0.1.30 (DONE, test `V0130CaveBiomesTest`): `MarshintineCaveBiomes` (generation 121): Flooded Caverns, Glimmer
  Halls, Rootdeep, Magma Tubes and Echoing Chasms, with titles and sounds. Fixes: deep caves counted as open sky,
  cold underground, the cave rumble in the Hollow, toasts with F1.
- v0.1.31 (DONE, test `V0131AuditTest`): audit of the IRC mesh (relayable peer lists, MAX_PEERS/MAX_ADDRESSES with
  eviction, capped status fields) and text fields (textChar, chat swallows its opening key); getBlockIfLoaded in the
  frame.
- v0.1.32 (DONE, test `V0132SaveAuditTest`): atomic writes for level/structure/entity/stats files
  (`MarshintineRegionStorage.writeAtomic`), airships and friends; damaged level files beside modern regions are
  repaired; loaded slots and stats are clamped.
- Bug fixes and audits across the board, each with a check.

### v0.1.33 to v0.1.35 - headless server
- v0.1.33 (DONE, test `V0133ServerTest`): `headlessmarshintine/` (start scripts for Linux/macOS/FreeBSD/Windows,
  Dockerfile + Dockerfile.prebuilt + compose, systemd unit, FreeBSD rc.d, README), `MarshintineServerProperties`
  reading `marshintine_server_properties.prop` (`game.server_properties({...})`: realm, seed, port, max_players,
  motd, open, whitelist, whitelisted, view_distance, autosave_minutes, panel, panel_port, panel_public), console
  `whitelist`/`motd`/`max-players` written back to the file, `gradle stageServer`, release zip + GHCR image in CI.
- v0.1.34 (DONE, test `V0134ServerRulesTest`): `world_type` (new realms) and the server loading/saving each realm's
  preset (bug: hosted realms always generated Highlands); `difficulty` sent as KV `rule|difficulty`, applied by guests
  as `GameOptions.serverDifficulty` (never saved, cleared on leave; `effectiveDifficulty()` at the three readers;
  hosts drop guest `rule` KVs); zipped backups (`backup_minutes`, `backups_kept`, `.part` + atomic move, prune per
  realm); console `difficulty`, `status`, `backup`.
- v0.1.35 (DONE, test `V0135ServerAuditTest`): `MarshintineCoop.clean` on chat/whispers/MOTD/realm/console input,
  `validName` at HELLO, chat burst limit (8 per 4 s), handshake caps (32, 4 per IP; `admitHandshake`/`endHandshake`),
  `time` and `open` validation, Docker images from the server zip for amd64 + arm64. Headless server arc complete.

### The Hollow Cathedral (v0.1.36 onwards)
- v0.1.36 (DONE, test `V0136HollowCathedralTest`): `MarshintineHollowCathedral` (GEN 122): `site(seed)` (one per realm,
  480..580 out, rot 0..3), `blockAt(seed,u,v,y)` pure function (rock, crypt, stairs, nave/choir `vessel`, `transept`,
  `crossingTower`, `apse`, `westFront`/`tower`, `graveyard`, `ruined`, `rubble`), `apply(c,seed)` per chunk; isles and
  derelicts kept off via `near()`; states 40..47, items 440..447, tiles 96..103; two loot tables.
- v0.1.37 (DONE, test `V0137CathedralAtmosphereTest`): bell (`SoundEngine.playCathedralBell/bellFloat`,
  `bellVolume`, `BELL_REACH` 420), Hollow Wayfinder (`wayfinderText`), `distance`/`onGrounds`, music piece
  `vespers_in_the_void` (tag `cathedral`, exclusive), discovery event `hollow_cathedral_found`, advancements.
- v0.1.38 (DONE, test `V0138VesperWraithTest`): mob kind 28 `vesper_wraith` (MobTuning 220 hp / 0.85 speed,
  Hostiles damage/deathCause/sees/speed/model, PassiveMobs lantern light), `WRAITH_BIT` 8 (PlayerData mask & 15),
  `wraithSpawn`/`nearTreasury`/`inCrypt`, VeilGlue spawn + boss bar + skeleton choir (`MAX_RISEN` 4), loot table.
- v0.1.39 (DONE, test `V0139LoreBooksTest`): `MarshintineLoreGen` (generated books; tag `-(PROC_BASE + lore)`,
  `PROC_BASE` 2^30, lore = 26-bit seed from `OldKeeps.hash(world, x, z*4096+y, 0x10E0+slot)` << 3 | family; word lists
  per family; `MarshintineBooks.resolve` writes and saves it on opening); `MarshintineBooks` gains 18 handwritten
  books (indices 9..26), `FAMILY`, `familyOf(table)`, family-aware `pickJournal`, `fillIn` (`{CATHEDRAL}`). GameApp chest
  fill: 1 in 3 handwritten, else generated. Cathedral chest journal chance 0.8, treasury 1.0.
- v0.1.40 (DONE, test `V0140StacksAndDropsTest`): `BetaMenuSystem.cap(id)` (= `MarshintineStorage.maxStack`) on every
  merge path (addItemLeft, hasRoom, moveStack, shift-click, right-click, gather, crafting take, kiln take); drops:
  `DROP_LIFETIME` 300 s (tagged exempt), removed below `MIN_Y - 64`, `MAX_DROPS` 2000 via `trimDrops`. Lore grammar fixes.
- v0.1.41 (DONE, test `V0141HollowBridgesTest`): `MarshintineHollowBridges` (GEN_VERSION 123; `plan` per cell to E/S/SE
  neighbours and own islet, `home` up to 3; `make` marches the line for the void span s1..s2, rejects blocked, steep
  (slope 0.34, home 0.5), long (64, home 96) or cathedral-near ones; `apply` writes deck d<=1.05, rails d<=1.95, lanterns
  at ends; cached per cell). Called from `MarshintineHollowBiomes.generate` before the cathedral.
- v0.1.42 (DONE, test `V0142HollowBiospheresTest`): `MarshintineHollowSpheres` (GEN_VERSION 124; `of(seed, gx, gz)` in cells
  with no big isle, 55%, r 13..20, y 44..89, kinds MEADOW/LOCH/PINEWOOD/MOOR; `floor` for bridge landing; `apply` writes
  bowl, dome of clear glass, plants, trees kept inside the glass, lamps). `MarshintineHollowBridges.land()` treats sphere
  floors as ground; sphere cells plan bridges to N/S/E/W isles. Bridge owners scanned gx-2..gx+1.
- v0.1.43 (DONE, test `V0143OreOrbsTest`): `MarshintineOreOrbs` (GEN_VERSION 125; per cell 3 tries at 30% with Math.floorMod
  (the hash is signed; the v0.1.41/42 `h % 100` chances are kept as shipped so realms of 123/124 stay seamless); `clear`
  checks isles, sphere, bridges, home, cathedral; `apply` writes casing 58% glass, interior 62% ore, 9% gloamite seams).
- v0.1.44 (DONE, test `V0144BiosphereLifeTest`): GameApp passive tick in the Hollow: `HollowSpheres.near` (48 blocks),
  count `inside` < `MAX_ANIMALS` 5, up to 6 rolls of `spawnPoint` for a pair of one `animal` kind (45 baa / 30 coo / 25
  chicken) on GRASS with air, flower or heather at the feet; overall mob cap 48 here. LIFE_VERSION 126: 5 lantern posts.
- v0.1.45 (DONE, test `V0145BiospheresWorldTest`): `MarshintinePresets.BIOSPHERES` (5; `empty`, `generate(c, s, seed)`,
  `spawn`); `MarshintineBiosphereWorld` (CELL 56, `sphere` per square with noise-smoothed y 69..92, `orb`, `generate`:
  sea, domes via `MarshintineHollowSpheres.write(..., overworld=true)` (stone bowl), bridges E/S, orbs, `glade` at spawn;
  `near` for animals). WorldLifecycle loads the spawn chunk; showcase `preset` line.
- v0.1.46 (DONE, test `V0146GreatGateTest`): `MarshintineGreatGate` (GEN_VERSION 127; S_SOCKET 48, S_SOCKET_EYE 49, S_ARCH 50,
  S_ARCH_RUNE 51 (next free state 52); tiles 104/105 (next free 106); `arch` 2 deep at KEEP_PLANE -8, `gateHall`, `SOCKETS`,
  `keepOpen`/`eyes`/`homeOpen`/`open`/`inside`/`returnPoint`, gates `{x,y,z,type}` RING/KEEP/HOME). OldKeeps: hall height 15,
  north corridor x 5..7 when great. VeilGlue: socket clicks, scan, travel, veil drawn in the arch. Save: portal slot 5 = type.
- v0.1.47 (DONE, test `V0147OptimisationTest`): TerrainGen `vein` (section-null skip via InfiniteChunkWorld.MIN_Y, not the
  generator's own MIN_Y; hoisted dx^2, dx^2+dy^2), `carveCaves` (`lineX`/`tri2` with tri()'s float order, rows trimmed to
  the column top); CaveBiomes `chasmAt` reject (w+1)^2; MeshBuilder `GENERIC` table and `POOL` (ThreadLocal, cap 4M floats,
  `toArray` always copies). md5 of 432 chunks and 81 meshes identical before/after.
- v0.1.48 (DONE, test `V0148DrownedCapitalTest`): `MarshintineCapital` (GEN_VERSION 128; `site` opposite the cathedral,
  `near`/REACH 172, `plinth`/`plinthBottom`/`riftDist`, `house` per 16-block cell, `blockAt` pure: surface, houseBlock,
  fountain, wall, palace; `fallen` noise3 weathering; `apply` per column). Exclusions added to islesOf, HollowSpheres.of,
  OreOrbs.clear, HollowBridges.make, Airships derelicts (all via `near`, which is false in older realms). Next v0.1.49:
  loot, lore and the discovery event in the capital.
- v0.1.49 (DONE, test `V0149HollowSpeedTest`): `MarshintineMeshBuilder.FAST` (static, default true) gates three
  shortcuts: `ownColumnsEmpty` early exit (still computes deepCut so hasDeep/deepCutY match), `markCubeLayers` +
  cubeLo/cubeHi band in `greedySweep`, and the per-build `tileCache` in `tileUv` (now an instance method). Capital:
  `blockAt(seed,s,u,v,y,ground,bottom,hd)`. Next: v0.1.50 capital loot and lore (no inhabitants), v0.1.51 the palace
  boss, then new biomes.
- v0.1.50 (DONE, test `V0150CapitalLootTest`): `MarshintineCapital.LOOT_VERSION` 129, `loot()`, `chests(seed)`,
  `hasChest`, `towerChest`, `inCity`; throne/treasury in `palace()`; loot registered in `apply` only if the CHEST block
  stands. `MarshintineLoreGen.FAMILIES2`/`FAM2`/`EXT` (bit 29), `familyOfLore`. Books.familyOf `hollow_capital` -> capital.
  VeilGlue `capitalFound`. Next: v0.1.51 the palace boss (the Regent).
- v0.1.51 (DONE, test `V0151DrownedRegentTest`): `MarshintineCapital.REGENT`=29/`REGENT_BIT`=16, `regentSpawn`,
  `inHall`, `nearThrone`; MobTuning NAMES/DEF_HP/DEF_SPEED +1; Hostiles isGuardian/damage/deathCause/aggro/speed/model;
  VeilGlue spawn + decrees (`DECREES`, `decreeTimer`, `lastDecree`) + `regentDefeated`; GameApp death hook; loot
  mobs/drowned_regent; Compendium drowned_capital, last_decree. Next: v0.1.52 Hollow music discs and ambience.
- v0.1.52 (DONE, test `V0152HollowMusicTest`): `MarshintineSoundtrack.HOLLOW_DISCS`, two HOLLOW plans (tags capital,
  regent; exclusive in `MusicDirector.choose`), items 448..450, `MarshintineMusic.FIRST_HOLLOW_DISC`/`hollowDisc`/`planDisc`,
  jukebox metas 11..13, disc icons; SoundEngine `playGlassChimes`/`playVoidCall`/`playCityWind` + pure float generators;
  VeilGlue ambience timers. Next: v0.1.53 The Thorns.
- v0.1.53 (DONE, test `V0153VoidStrandsTest`): `MarshintineHollowHelix` (GEN_VERSION 130; `of`, `around`, `nearest`, `axisX/Z`,
  `radius`, `angle`, `strand`, `gap`, `rungBroken`, `lit` -200..400, fonts `fontCentre` (shared centre), `spoutCell`,
  `fallColumn`, `inFall`, built bottom-up), `S_STRANDLIGHT` 52 / tile 106 (lightAs crystal lamp; AtlasExt, States114
  tile + drop, MeshBuilder glow). `OldKeeps.HOLLOW_FLOOR` -900 / `HOLLOW_CEIL` 2043, VeilGlue drag-back. Showcase
  `hx<n>_`. Next stone-host state 53, next tile 107. Next: v0.1.54 The Thorns.
- v0.1.54 (DONE, test `V0154ThornsTest`): `MarshintineHollowThorns` (GEN_VERSION 131; `of`, `around`, `nearest`,
  `radius`, `at` (bend), `nearestOn`, `write` per spike bbox, knot + chamber + chest + lamp, `material`), loot
  `hollow_thorn_heart`, showcase `th<n>_`. Next: v0.1.55 optimisation (sky light in tall sparse chunks).
- v0.1.55 (DONE, test `V0155TallChunkSpeedTest`): `MarshintineMeshBuilder.TALL_SKY`, `tallSky(lyHi)`, plane/row skips
  in `greedySweep` (all behind `FAST`). Next: v0.1.56 terrain noise upgrade (classic-style terrain), then caves,
  cave biomes and new biomes.
- v0.1.56 (DONE, test `V0156OverhangsTest`): `MarshintineOverhangs` (GEN_VERSION 132; `strength`, `wild`, `n3`,
  `shape(c, seed, s, col, slopes)`), called in `MarshintineTerrainGen.generate` right after the base fill (slopes now
  kept per column). Next: v0.1.57 the cave system upgrade.
- v0.1.57 (DONE, test `V0157HighlandBiomesTest`): `MarshintineBiomes157` (GEN_VERSION 133; `landBiome`, `heights`,
  `rarity`, `tree` with a `TreeKit` of the terrain generator's tree builders), three biomes appended to
  `BiomeProvider.Biome`, Extreme Hills overhang strength in `MarshintineOverhangs.strength`. Next: v0.1.58 the cave system upgrade.
- v0.1.58 (DONE, test `V0158CaveUpgradeTest`): `MarshintineCaves158` (GEN_VERSION 134; `carve`, `worm`, `halls`,
  `hallOf`, `pillar`, `Carver`), called in `MarshintineTerrainGen.generate` after `carveCaves`; `mayCarve` is now
  package-private. Next: v0.1.59 new cave biomes.
- v0.1.59 (DONE, test `V0159CaveBiomesTest`): `MarshintineCaveBiomes159` (GEN_VERSION 135; `regionBiome`, `inBand`,
  `biomeAt`, `apply`, `title`), called after `MarshintineCaveBiomes.apply`; showcase `brightness`. Next: v0.1.60 real
  lava plus massive lava and water ravines, then v0.1.61 the Shattered Echo (a ruined library-church below -200).
- v0.1.60 (DONE, test `V0160LavaAndRavinesTest`): `MarshintineLava` (META 77, T_LAVA 107, MAX_FLOW 3, SLOW 3, burn, fog,
  quench), fluid engine kind rules, mesher `lavaFace`, `MarshintineRavines160` (GEN_VERSION 136, `ravineOf`, `generate`,
  `mayOpen`, falls), `SoundEngine.playFizz`. Next: v0.1.61 the Shattered Echo.
- v0.1.61 (DONE, test `V0161ShatteredEchoTest`): `MarshintineShatteredEcho` (GEN_VERSION 137; `siteOf`, `base`, `block`,
  `fill` from `MarshintineDeepStrata.generate`, `title`), loot tables shattered_echo_shelf/_altar, lore family `echo`,
  3 journals, advancement shattered_echo, mesher LAVA_LIGHT and lavaBehindGlass. Next: fix lava for boats and mobs, then
  more.
- v0.1.62 (DONE, test `V0162NeroStoneTest`): `MarshintineNeroStone` (item 451, state 53, tile 108, recipe, icon),
  mesher `computeNeroLight` (3x3 beam, half-rate flood, own band) feeding `skyLevel`; showcase `nerodemo`. Next: v0.1.63
  deep biospheres lit by NeroStone, then v0.1.64 their lab with a Void Storage Network installation.
- v0.1.63 (DONE, test `V0163KeptGardensTest`): `MarshintineDeepSpheres` (GEN_VERSION 138; `of`, `at`, `near`, `fill`
  via a scratch chunk and `MarshintineHollowSpheres.write`, `title`), lore family `keepers`, 3 journals, loot
  deep_sphere_chest, advancement kept_garden, no hostiles near gardens. Next: v0.1.64 the Keepers' lab beside each garden
  with a Void Storage Network installation; the GitHub Pages how-to-play guide.
- v0.1.64 (DONE, test `V0164LevelWaterTest`): `MarshintineHollowSpheres.LEVEL_WATER_VERSION` 139, `waterLevel`, level
  water in `write`; GEN 139. Next: v0.1.65 the Keepers' lab with a Void Storage Network installation.
- v0.1.65 (DONE, test `V0165TitleScreenTest`): title panorama site and fog, menu music. Next: v0.1.66 the Keepers' lab with a Void Storage Network installation.
- v0.1.66 (DONE, test `V0166FixesTest`): placesAsBlock, MarshintineLeafDecay, inventory layout. Next: v0.1.67 better-looking monsters with smarter AI, then the Keepers' lab.
- v0.1.67 (DONE, test `V0167MonstersTest`): MarshintineHostileModels, MarshintineMobPath, hostile routing. Next: v0.1.68 the Lowlands biome.
- v0.1.68 (DONE, test `V0168LowlandsTest`): MarshintineBiomes168, GEN 140. Next: v0.1.69 mining speeds, starter kit, bonus chest, structures toggle, Skyblock starter chest.
- v0.1.69 (DONE, test `V0169WorldStartTest`): MarshintineMining, MarshintineWorldStart, Lava Bucket 452, GEN 141. Next: v0.1.70 spectator mode.
- v0.1.70 (DONE, test `V0170SpectatorTest`): MarshintineSpectator, game mode 3. Next: v0.1.71 pumpkin patches and jack o'lanterns.
- v0.1.71 (DONE, test `V0171FarmTest`): MarshintineFarm, MarshintinePumpkins, items 453..464, GEN 142. Next: v0.1.72 surface and mountain biomes (BurTINAIN Delta, Lopan Isles, Badlands from the handbook).
- v0.1.72 (DONE, test `V0172DeltaTest`): MarshintineDelta, biome BURTINAIN_DELTA, Fog Wraith kind 30, GEN 143. Next: v0.1.73 Lopan Isles (hot springs, Fountain of Elders).
- v0.1.73 (DONE, test `V0173LopanTest`): MarshintineLopan, biome LOPAN_ISLES, items 465..466, GEN 144. Next: v0.1.74 the Badlands and mountain biomes.
- v0.1.74 (DONE, test `V0174BadlandsTest`): MarshintineBiomes174, items 467..470, GEN 145. Next: v0.1.75 coins, shrines to the ten gods, Lady A's handbook.
- v0.1.75 (DONE, test `V0175ShrinesTest`): MarshintineShrines, coins 471..475, states 69..79, tiles 139..150, GEN 146, Lady A's handbook. Next: v0.1.76 the Hollow and lower depths (the Keepers' lab), new tool sets.
- v0.1.76 (DONE, test `V0176EmberForgeTest`): MarshintineEmberForge, items 476..482, states 80..81, tiles 151..152, GEN 147; grid tool-shape fix (MarshintineToolShapes). Next: v0.1.77 the Hollow's lower depths, more tool sets, monster polish.
- v0.1.77 (DONE, test `V0177HollowBelowTest`): MarshintineHollowBelow, items 483..488, state 82, tile 153, GEN 148; held light. Next: v0.1.78 bug fixes and a full audit.
- v0.1.78 (DONE, test `V0178AuditTest`): LAN block states, dead code removed, data references checked. Next: v0.1.79 onwards, The Void Awakens / Depths Awakens.
- v0.1.79 (DONE, test `V0179VoidRiftsTest`): MarshintineVoidRifts, Riftling (kind 31), items 489..490, state 83, tile 154. Next: v0.1.80 rift tools and the Rift Anchor.
- v0.1.80 (DONE, test `V0180RiftcraftTest`): MarshintineRiftcraft, items 491..496, state 84, tiles 155..156. Next: v0.1.81 the Rift Warden, a boss that comes through the largest rifts.
- v0.1.81 (DONE, test `V0181RiftWardenTest`): Great Rifts, Rift Warden (kind 32), Void Heart 497, world.dat RIFT tag. Next: v0.1.82 the Depths Awaken, a deeper layer under the Hollow Below.
- v0.1.82 (DONE, test `V0182AbyssTest`): MarshintineAbyss, GEN 149, state 85, tile 157, items 498..503. Next: v0.1.83 a creature of the abyss and its hunting grounds.
- v0.1.83 (DONE, test `V0183GloomraysTest`): Gloomray kind 33, items 504..505. Next: v0.1.84 a deep structure among the spires.
- v0.1.84 (DONE, test `V0184ClimbersRestTest`): Climbers' Rests, GEN 150, loot abyss_rest, book family abyss. Next: v0.1.85 the roots below the spires.
- v0.1.85 (DONE, test `V0185RootsTest`): roots and roothearts, GEN 151, states 86..87, tiles 158..159, items 506..507; abyssite glow fix. Next: v0.1.86 something that lives in the roots.
- v0.1.86 (DONE, test `V0186LanternMothsTest`): Lantern Moth kind 34, items 508..509, state 88, tiles 160..161. Next: v0.1.87.
- v0.1.87 (DONE, test `V0187RootwoodTest`): rootwood tools 510..514, audit fixes. Next: v0.1.88 the Depths boss.
- v0.1.88 (DONE, test `V0188RootmotherTest`): the Rootmother (kind 35), Heartseed 515, world.dat DEEP tag. Next: v0.1.89 the two hearts.
- v0.1.89 (DONE, test `V0189TwoHeartsTest`): heartsteel 517, tools 518..522, Twinheart 516. Next: v0.1.90 the closing audit.
- v0.1.90 (DONE, test `V0190ClosingAuditTest`): closing audit; rift and summon leakage across worlds fixed; Warden-death exploit fixed; README arcs. The 0.1.79..0.1.90 run is complete.
- v0.1.91 (DONE, test `V0191ToolWearTest`): tool wear in the slot tag's low 14 bits; broken tools kept and act as a hand; two-of-a-kind grid repair; wear bars; showcase `kit`.
- v0.1.92 (DONE, test `V0192AnvilAndBookTest`): experience, 18 enchantments on the item (world.dat ENCH set table), enchanted books (altar binding, chest loot), Highland Anvil (state 89) and repair shards; arrows hit creatures.
- v0.1.93 (DONE, test `V0193PlayerInInventoryTest`): player model in the inventory, recipe book toggle, pink shimmer; restored block drops lost in v0.1.92.
- v0.1.94 (DONE, test `V0194SkyOpensTest`): the Sky (dimension 3): isles, Sky blocks and ores, Skyroot, clouds, Sky Gates, falling to the Highlands.
- v0.1.95 (DONE, test `V0195GuideAndWolvesTest`): the recipe guide lists what you can make from your inventory and fills the grid on a click (shift for all); wolf packs get their own spawn roll in wooded and snowy biomes.
- v0.1.96 (DONE, test `V0196StarfallTest`): meteor-struck sky isles: craters, meteorite cores with astral metal, astral gold and Quantum ore, cracks, and wreckage trails falling to the lower isles.
- v0.1.97 (DONE, test `V0197AstralForgeTest`): astral alloy, tools (no wear in the Sky) and armour (no fall damage in the Sky), and the Chunk Loader Stone.
- v0.1.98 (DONE, test `V0198TemplesOfEonTest`): Temples of Eon on the big sky isles: marble, pillars, astral gold, mosaic, and enchanted treasure.
- v0.1.99 (DONE, test `V0199SkyCreaturesTest`): the Sky's creatures: Cloud Rams, Zephyr Rays and crater-born Shardlings, on a second half of the mob sheet.
- v0.1.100 (DONE, test `V01100SkyDomesTest`): biosphere rings in the Sky, joined by rope bridges to a Sky Outpost lab in the middle.
- v0.1.101 (DONE, test `V01101BattleTowersTest`): Battle Towers on the sky isles: eight floors of guards, a chest on each, and the Tower Golem guarding the hoard at the top.
- v0.1.102 (DONE, test `V01102AercloudsTest`): Springcloud (bounces you up) and Driftcloud (lets you sink like a feather) among the Sky's cloud banks, and craftable.
- v0.1.103 (DONE, test `V01103CrokelinsTest`): Crokelin fields of tall, sheer, terraced isles crowded together, and the Sky is always day.
- v0.1.104 (DONE, test `V01104FluxPlainsTest`): FluxPlains, enormous long flat meadow isles; the Sky names its own places.
- v0.1.105 (DONE, test `V01105SkyCryptsTest`): Sky Crypts of the Eonfolk, buried under grave-lights, with grave goods and their own lore books.
- v0.1.106 (DONE, test `V01106ShatteredTowerTest`): the Shattered Tower of Marshintine, one per realm, from the bottom of the Sky to Y 896, broken in the middle.
- v0.1.107 Sky Relics: relic enchantments 18..24 (weight 0), `MarshintineSkyRelics.dress` on every Sky chest by `richness(table)`, past-the-altar levels via `MarshintineEnchants.topLevel`, effects hooked in GameApp/InputHandler/Stratosphere, anvil result line, tooltip clamp. Wiki: Enchanting-and-Relics.md.
- v0.1.108 Sky Forge: `MarshintineSkyForge` (block 112, item 556), shares ANVIL_UI via `menu.skyForge`; enchantment 25 SKYFORGED I-V; ranks cost 2/4/6 Zephyrite then 3/6 Sunshard and 2 levels a rank; +1 blow a rank, x1.06 digging a rank, arrows ar[9].
- v0.1.109 Sky Gardens: `MarshintineSkyFarm` (crops 4..6, glowvines, melons, farmsteads, Farmer's Logs family farm with RARE picks). Audit: per-dimension farm index (`MarshintineFarm.inDim`, saved y + 10000*dim), crop painter bounded to the valley crops.
- v0.1.110 The Eloyion: `MarshintineEloyion` (statues, crown forge, wings via `mayFly`, Harvester's set via `harvestMultiplier`), 10 crypt-family parchments with the War of Realms lore, gen 163.
- v0.1.111 Fortress of Yemora: `MarshintineYemoraFortress` (rock, wall, keep with Archive, spiral shaft, DFS labyrinth Crypt of Eons with the Heart), 6 loot tables, 16 Archive books, gen 164.
- v0.1.112 Baubles: `MarshintineBaubles` (8 slots, 25 items, canisters, packs, effects mirrored by `sync`), BAUB player tag, item atlas to 48 rows, stacked heart rows.
- v0.1.113 The Grand Gateway: gen 165, a 42-block gateway of 56 Sky Gate tiles, the ruined fortress, and the terrain shader's 48-row fix.
- v0.1.114 Skysong: the Sky's own six pieces and four discs, a sub bass and a pluck, the director keeping the Sky's music apart.
- v0.1.115 The Five by Name: the user's canon names for the Five, 12 new books (the knights, the lost names, the empty villages and the Nexus), a Lore wiki page.
- v0.1.116 The Seas Open: fish in every world, treasure and the Fisher's Logs, Cobalt and Sky Rods, Lure and Luck of the Deep, and the Fishing Rod's missing recipe.
- v0.1.117 Fishing Baubles: Loch Pearl, Angler's Charm, Pearl Ring, Tidewarden Amulet, Net-Maker's Belt.
- v0.1.118 Bug Hunt I: fishing through walls, waterlogged casts, invisible rod lines, respawning in the wrong world, beds abroad, oversized loot stacks.
- v0.1.119 Bug Hunt II: wolves stay where they sit, rods wear, lines reel in, the pale line done right.
- v0.1.120 Bug Hunt III: no crash on a boss kill abroad, no void rescue after death, no fall damage through portals.
- v0.1.121 Bug Hunt IV: co-op stays in the Highlands, the Void Heart respects co-op, lines don't cross worlds. Known issue: chest keys lack a dimension.
- v0.1.122 Bug Hunt V: every world keeps its own chests; older saves migrate as chests are opened.
- v0.1.123 Bug Hunt VI: campfires and signs per world, no floating sign text, safer carry-over of old saves.
- v0.1.124 Bug Hunt VII: frames, racks and stands keep to their own world.
- v0.1.125 Bug Hunt VIII: one death path; end of the bug hunt (27 bugs fixed across 0.1.118-0.1.125). Roadmap to Beta published.
- v0.1.126 Soundscapes I: Under the Hill: the drone, four cave/deep pieces, discs 629..630; maintenance 2026-12-25 kept.
- v0.1.127 Soundscapes II: The Hollow Breathes: four Hollow drone pieces, discs 631..632.
- v0.1.128 Soundscapes III: Mist and Silver: the tide pattern, three Veil pieces, disc 633.
- v0.1.129 Soundscapes IV: Highland Nights: three night pieces, disc 634.
- v0.1.130 Soundscapes V: The Living Land: biome ambience beds and calls; launcher Soundtrack button.
- v0.1.131 Soundscapes VI: The Clarsach: a playable harp; disc 635 The Five Knights.
- v0.1.132 Soundscapes VII: Under the Surface: under-water muffling, indoor ambience, now-playing titles.
- v0.1.133 Soundscapes VIII: Coda: the Compendium listens (pieces heard, clarsach notes), six advancements, the full track list in the wiki.
- v0.1.134 Audit IX: crops and watering per world, blasted VoidNet buses, menu music, ambience cross-fade.
- v0.1.135 The Nexus I: The Ring in the Sky: the station seen overhead, the Nexus Portal Key, the MPN's papers.
- v0.1.136 The Nexus II: The Undercity Station: a thirteen-level station city under the Highlands, its false sky and gardens, platforms and arches, maintenance tunnels, 25 books, the Void Star.
- v0.1.137 The Nexus III: The City Wakes: ticket gates opened with the Nexus key, the three breakers in order, the Void Star in the Starcradle wakes the station (live portals, flickering billboards), haze in the vault's lower half.
- v0.1.138 The Nexus IV: The Crossing: the Nexus as its own world in space: the Grand Concourse and clock tower, twelve spokes, the Ring of Gates, stalls, stars and the world below; the crossing from a woken station and back.
- v0.1.139 The Nexus V: The Grand Nexus: the Nexus rebuilt as a true megastructure: a 112-block sphere of riveted iron and brass with a skylit dome, the Ring of Gates and a lantern ring around it, a spire and antennae above, a spindle and ring beneath; inside, the Grand Concourse with a great brass globe and two galleries.
- v0.1.140 The Nexus VI: Ring Lore: twelve Nexus books (two rare), named gates that tell you where they led, the Globe of Tineri's heart-flame, and the quiet gate to Escoterra.
- v0.1.141 The Nexus VII: The Elder Tomes: the Archive of the Network beneath the Concourse, and six elder enchantments that count as several enchantments at once, found only in its chests.
- v0.1.142 Shelves and Lecterns: chiseled bookshelves that hold six books and show it, and lecterns that let anyone read the book set on them.
- v0.1.143 The Writer's Desk: scrolls, a Writer's Table that dyes pages and ink, coloured titles in tooltips, and dyeable signs.
- v0.1.144 Scrolls of the Realm: sealed explorer's charts and lore scrolls in every dimension, drawn from the real world, and scribe's cists on the Misty Veil.
- v0.1.145 Enchanted Scrolls: one enchantment at half a book's strength, bound at the altar from a blank scroll for half the cost, used and combined at the anvil.
- v0.1.146 Waystations and Warp Scrolls: woken waystations linked in the Worlds Waystones, warp scrolls that work across dimensions, and waystation towers.
- v0.1.147 Particles of the Realm: a textured, data-driven particle engine with your own sprites; every portal and way of travel with its own particles; a 3D rune altar with a floating book; the enchanting script; falling leaves that really fall; the Wayfinder's compass needle.
- v0.1.148 BratRBI-iAPI and Better Light: the game's modding interface (staged mods, events, registries, light colours) and smooth corner light after the Better Light mod for Beta 1.7.3, with 16 light colours and texture-coloured lights.
- v0.1.149 Torches on the Wall: rose torches hang on walls and lean out like Minecraft's, as a real 3D model; they drop when their holder goes; the flame burns at the tip; Better Light's falloff curve gives each torch its own pool of light.
- v0.1.150 Bees and Honey: Minecraft-style bees with a detailed model, wild nests and craftable hives, honey and honeycomb, campfire calming, Silk Touch and Bee Jars for moving bees, the Honey Extractor, honey/honeycomb/beeswax blocks, nine advancements.
- v0.1.151 Lights of the Realm: beeswax candles in sixteen colours, Dyeable Candles in any hex colour, fifty dyes, sea and Marshstone lamps, burnt-out mineshaft torches, see-through honey you sink into and slide down.
- v0.1.152 Leather and Curses: dyed leather armour in any colour, leather and old dyed armour in chests, five curses (Binding, Vanishing, Brittleness, the Bog, Hunger), Minecraft-style candles with modelled flames in softer colours.
- v0.1.153 Banners, Looms and Beds: 503 original banner patterns with 16 layers, 140 flags, patterns drawn by the player, a 3D loom and its screen, pattern scrolls in loot, beds in sixteen colours and a Dyeable Bed with banner bedsheets; every armour set in Minecraft's shapes with crisp textures, worn visibly by the player; Mouse Tweaks-style inventory controls.
- v0.1.154 AranTrumrr Trims: the Smithing Table, 30 armour and 20 tool trims in 16 materials or any dye, templates found in the realms with the Keepers' lore, banners bound into books, flags on fence posts, a softer banner sway, better bedsheets.
- v0.1.155 Highland Skies and Land: natural terrain slabs where the land climbs by one block, half steps you can walk up, volumetric clouds lit by the sun (golden at dusk, moonlit at night), weather in the clouds, a warm dusk glow on the sky.
- v0.1.156 Armour Art: every armour set redrawn as shaded plates with real parts and a finish per material (a tartan wool set, glowing voidsilver seams, astral gold and stars), matching item pictures, and AranTrumrr trims redrawn as pixel-art emblems with fine seam lines set into the metal.
- v0.1.157 Far Horizons: render distance up to 100 chunks, with far terrain drawn from the real generator past the full chunks (lit, hazed, rocky peaks and flat lochs, built in the background), a warm dusk haze, and Perlin-shaped clouds.
- v0.1.158 Far Land: the far view built in columns with real sides and the textures' own colours, the land you have seen kept on the horizon (saved with the realm), single tree crowns and bare rock, a FAR LAND DETAIL setting up to single blocks, and painted cloud maps.
- v0.1.159 Far Detail and Heaped Clouds: every far-land level finer, texture speckle, corner shade, round tree crowns, no loading holes; Māddie's cloud map with a height map for full domed clouds, paintable in resource packs.
- v0.1.160 Highland Masonry: chisels at two grains, the Bit Pouch, Masonry Templates and eight runes, the Mason's and Joiner's Benches with fifteen shapes of any block; carvings aimed, collided, dug, drawn, saved and shared part by part.
- v0.1.161 Ink and Colour: thirteen coloured torches that light the land in their colour, &-colour codes on signs and in chat, every dye on signs, glow ink and wax-sealed signs.
- v0.1.162 Hammer and Names: the Mason's Hammer strikes off exactly the part you aim at, outlines preview every cut and fit carvings, &-colours in books and scrolls, and any item can be named at the anvil.
- v0.1.163 True Shade: carved roofs cast shade, carved faces are lit from the side they face, and carvings get soft corner shade.
- v0.1.164 Stairs and Fire: stairs join into inner and outer corners like Minecraft's, and every Rose Kiln keeps its own slots and fire, cooks while you're away, and flames up as a proper kiln model.
- v0.1.165 Chests in the Round: chests become 3D models with lids that swing open, two chests side by side join into a double chest with 54 slots, and the kiln chimney's texture glitch is fixed.
- v0.1.166 Chest Tiers: bands upgrade chests in place to iron-bound, rose-gold and heartsteel (up to 108 slots, 216 doubled), paged chest screens, a proper chest sound, and hooped barrels.
- v0.1.167 The Server: jar, RBIScript and RbiJS plugins through MarshServerApi with per-plugin configs, game rules, operators and UUID whitelists, restart, automatic updates, automatic port forwarding (UPnP), flood protection, a detailed server guide, and setup tools on the new Server and Tools page.
- v0.1.168 Rules and Packs: data packs per world (.rbis, .rbijson, .rbipack), game rules in single player (screen, game menu, /gamerule), a start choice, and death cairns.
- v0.1.169 Single Life: permadeath that ends in Explorer mode, cheats locked, and 21 more game rules.
- v0.1.170 The Flattening: 16-bit block ids beside the old bytes, a name for every block, /setblock and /fill, a block palette per realm, and six blocks of Highland stonework.
- Next: v0.1.40 audits from the daily runs (stack limits per item, item drops despawning); then more Hollow ideas.

### Later (after everything above) - the Hollow Cathedral
- A very rare (about one per 5,000 chunks) ruined cathedral in the Hollow, very detailed: a vaulted nave with
  flying buttresses, twin spired towers, a rose window of stained glass, pointed arches, a crypt, side chapels
  and a broken roof open to the haze. Our own design, inspired by great Gothic cathedrals.

### Still to audit
- Done 2026-12-21 (`MaintenanceTest`): scrolling lists and window resize; items handed to a full inventory.
- Done 2026-12-22 (`MaintenanceTest.voidNetAudit`): the Void Storage Network (break paths, unknown ids, file reading).
  Still open: network keys have no dimension.
- Done 2026-12-23 (`MaintenanceTest.airshipAudit`): airships (dimensions, helm across dimensions, hold spill, stuck ships,
  airships.dat reading). Lost in the v0.1.87 commit and restored 2026-12-24.
- Done 2026-12-24 (`MaintenanceTest.marshdustAudit`): Marshdust across a change of dimension (fresh logic per dimension).
- Done 2026-12-25 (`MaintenanceTest.machinesAudit`): MarshintineMechanisms machines (per-world hopper/dispenser keys,
  blasts spill containers and spare full Void Drives); CI falls back to Zulu when Temurin can't be fetched.
  Not yet audited: MarshintineFarmingEngine, the item pipe network (PipeRoutingEngine, HopperIntakeEngine).
- Done 2026-12-26 (`MaintenanceTest.nexusAudit`): the Nexus and the Undercity (co-op refused at the portals, atomic
  nexus.txt/undercity.txt, damaged nexus.txt ignored). The item pipe network, apiaries and minecart stations are not
  wired into the game (dead code): nothing to audit until they are. FarmingEngine was audited in v0.1.134.
- Done 2026-12-27 (`MaintenanceTest.beesAudit`): bees (bees lost on a change of world, `Bee.hd`, `settleRemoved`,
  `killed`; a blast kept a colony with Silk Touch in hand). Not yet audited: banners/beds files, waystations.
- Done 2026-12-28 (`MaintenanceTest.regionSaveAudit`): v0.1.174 realm layout and XLI regions (a save never writes
  over a region it couldn't read: locked, newer or damaged; layout moves keep every `.old`).
- Done 2026-12-29 (`MaintenanceTest.keptByPlaceAudit`): blocks that keep contents by place (racks, jars, pots, workshops,
  barrels, shelves ...) stay put under pistons (`MarshintineMechanisms.keepsByPlace`); redraws write only onto their own
  block; rain per rack. Still open: co-op guest breaks and /setblock//fill don't spill keyed contents.
- Done 2026-12-30 (`MaintenanceTest.replacedAudit`): `/setblock` and `/fill` spill what a replaced block held
  (`MarshintineBlockCommands.Replaced` -> `MachinesGlue.onBroken`); a spilled container is forgotten in co-op too. Still
  open: a guest breaking a rack, pot, jar or workshop (not shared in co-op) leaves its contents keyed on the host.
- Done 2027-01-01 (`MaintenanceTest.packAudit`): the BAUB save tag and the worn pack's extra 18 slots on every path
  (death cairn and Explorer clear, Curse of Vanishing, id palette remap, co-op guest state with backpack/armour tags).
- Parallel runs: fetch and rebase on `origin/main` right before committing; never commit whole files from an older
  checkout (the v0.1.87 commit silently undid the 2026-12-23 fixes that way).

### After v0.1.20
Daily maintenance: audit, bug fixes and small improvements, each covered by a check, released through the workflow.
