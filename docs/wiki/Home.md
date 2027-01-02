# Marshintine technical documentation

![Highland meadows](../screenshots/highland-meadows.jpg)

Marshintine is a voxel sandbox set in a stylised Scottish Highlands, written in **Java 21** on **LWJGL 3.3.6**
(OpenGL, GLFW). This wiki describes how the game is built. For players, start with the
[README](../../README.md) and the install guides in [docs/](../../docs/README.md).

| Page | Covers |
|---|---|
| [Architecture](Architecture.md) | packages, the main loop, threads, where each system lives |
| [World and Generation](World-and-Generation.md) | world height, sections, generation versions, biomes, deep strata, citadels, presets |
| [Rendering and Lighting](Rendering-and-Lighting.md) | chunk meshing, the terrain shader, RGB block light, sky, clouds, particles |
| [Data and Scripting](Data-and-Scripting.md) | RBIScript data files, events and the `game.*` API |
| [Saves and Formats](Saves-and-Formats.md) | a realm's folder (worlds/, data/, players/), .rbiregionxli region files, world.dat and player files, the Compendium, the one-time upgrade |
| [Blocks, Names and Ids](Blocks-and-Ids.md) | The Flattening and the Great Unstating: 16-bit block ids, every block's name and own id, /setblock and /fill, each realm's block palette, the first flattened blocks |
| [Glassworks](Glassworks.md) | 22 glasses as blocks, panes and slabs; copper blocks, cut copper, copper glass, doors and trapdoors that weather and can be waxed; glass doors; bars in six metals; shapes of every new block at the Mason's Bench |
| [Multiplayer and Networking](Multiplayer-and-Networking.md) | co-op protocol, what each player keeps for themselves (v0.1.253), Undercity Stations in co-op (v0.1.254), identities, the chat mesh, LAN discovery, the dedicated server |
| [Data Packs, Game Rules, Single Life and the Death Cairn](Data-Packs.md) | data packs for each world (.rbis, .rbijson, .rbipack), every data loader, 35 game rules in single player, Single Life (permadeath) and Explorer mode, what you start with, the death cairn |
| [Server Plugins and Tools](Server-Plugins.md) | jar, RBIScript and RbiJS plugins, plugin configs, game rules, operators, restart and automatic updates, the setup tools |
| [Audio](Audio.md) | the mixer, output, sound effects, rain and wind, music |
| [Input and Options](Input-and-Options.md) | options file, bindings, the controls layer, touchpad helpers, gamepad |
| [Playing with a Controller](Controller.md) | layouts, rebinding every button, Xbox/PlayStation/Nintendo button names, analog walking, dead zone and aim curve, prompts (v0.1.184) |
| [Enchanting and Relics](Enchanting-and-Relics.md) | enchantment sets, the altar and anvil, Sky relics and levels past the altar |
| [Fishing](Fishing.md) | every world's fish, treasure, rods, Lure and Luck of the Deep, the Fisher's Logs |
| [Lore](Lore.md) | the War of Realms, the Five Knights of Yemora, the Eloyion, the Nexus, the books |
| [Bees and Honey](Bees.md) | bees, nests and hives, honey, the Honey Extractor and moving bees |
| [Lights and Dyes](Lights-and-Dyes.md) | candles, Dyeable Candles, sea and Marshstone lamps, burnt-out torches, the fifty dyes |
| [Leather and Curses](Leather-and-Curses.md) | dyed leather armour, leather in chests, the five curses |
| [Banners, Looms and Beds](Banners-Looms-and-Beds.md) | 503 patterns, 140 flags, drawn patterns, the loom, coloured beds and bedsheets |
| [Armour](Armour.md) | Minecraft-shaped armour, every material's look, reinforced leather |
| [AranTrumrr Trims](AranTrumrr-Trims.md) | the Smithing Table, 50 trims for armour and tools, banners in books, flags on fence posts |
| [Highland Skies and Land](Highland-Skies-and-Land.md) | natural half-step slabs in new land, walking up half steps, volumetric clouds, sunset light, weather in the sky |
| [Far Horizons](Far-Horizons.md) | render distance up to 100 chunks, far terrain past the full chunks, Perlin clouds |
| [Highland Masonry](Highland-Masonry.md) | chisels, the Mason's Hammer and carving part by part with cut outlines, the Bit Pouch, templates and runes, the Mason's and Joiner's Benches |
| [Chests and Storage](Chests-and-Storage.md) | 3D chests with opening lids, double chests, barrels, crates and the Veil Coffer |
| [Highland Woods](Highland-Woods.md) | Scots pine, rowan and alder: logs, planks, leaves, saplings; Stonecrust Logs (v0.1.178) |
| [World of Colour](World-of-Colour.md) | Wool in sixteen dyes and four fleeces, carpets, twelve original tartans (six woven only at the Loom, v0.1.183), harling and Paint Pots (v0.1.179) |
| [The Highland Larder](Highland-Larder.md) | oats, kail, leeks and Glowbells, the Cooking Pot and twelve pot dishes, oatcakes and tarts, food you can set down, the 3D campfire (v0.1.185) |
| [Caves](Caves.md) | the Caves Overhaul: tunnels, noodle passages, caverns with pillars, flooded caves, ravines, cave life, and cave country in the deep (v0.1.186) |
| [Cozy Living](Cozy.md) | the Copper Kettle and five teas, the Croft Stove, smoke columns, fire crackle, light halos, depth of field and colour grade (v0.1.188); glimmers, flutterbies, lamp moths, the dawn chorus and blossom petals (v0.1.189); rain on the roof, crickets and frogs, rainbows (v0.1.190); croft furniture: chairs you sit on, stools, tables, shelves, the stone fireplace, window boxes, bunting and rugs (v0.1.191); bushy leaves and Grassy Braes (v0.1.192); iron and copper lanterns in 14 glow colours, chains and Highland Rose Vines (v0.1.195) |
| [Fast Lane](Fast-Lane.md) | speed-ups: far animals think less often, the log written in the background, the fast GPU on laptops, our own names for borrowed ideas (v0.1.193) |
| [Named Wares](Named-Wares.md) | resource packs give named or enchanted items their own pictures, 16x to 64x and up (v0.1.194) |
| [Field Notes and RBIFlickers](Field-Notes-and-RBIFlickers.md) | RBIFlickers in four pages; the F3 screen in four pages with the frame wheel profiler (v0.1.196); every section on the frame wheel (v0.1.197) |
| [Command Cores](Command-Cores.md) | creative-only Command, Looping and Linked Cores that run commands or RBIScript; /summonitem for detailed items (v0.1.197) |
| [Skin Workshop](Skin-Workshop.md) | paint skins on a turning 3D figure or the flat sheet, mirror, shading, undo; plus a web version (v0.1.198) |
| [Making Art](Making-Art.md) | getting started with textures: the Marshintine Development Art pack, sizes, the Highland look, trying a pack, sending art in (v0.1.199) |
| [Feats](Feats.md) | the Highland Compendium's feats, the new Hearth & Home page, and the events behind them (v0.1.200) |
| [Garrons and Leads](Garrons-and-Leads.md) | leads on any creature, hitching to fences, Highland garrons: eleven coats and markings, winning one over, saddles, riding, saddlebags and armour; skeleton and bog garrons with riders (v0.1.201, v0.1.202) |
| [Animals and Breeding](Animals-and-Breeding.md) | every animal's favourite foods (hold them and it follows), Minecraft-style breeding, the finer wolf with four coats, the red fox, mountain hare, wildcat, badger and red squirrel, and the starbells of the night sky (v0.1.203) |
| [Ropes and Lights](Ropes-and-Lights.md) | twisted ropes, spans (rope and chain fences, string lights), swinging lanterns, the skin gallery, cubes in hand, mipmaps and the Peaceful fix (v0.1.204) |
| [Playtest Fixes 0.1.205](Playtest-Fixes-0.1.205.md) | flowing lava, beds, the timber door, slabs, the Wayfinder Compass, moorland granite, lanterns in structures, dropped cubes and softer water sounds (v0.1.205) |
| [Polish Pass](Polish-Pass.md) | the 16-pixel faces smoothed to match the rest, softer synthesized sounds, lava that makes new sources (v0.1.206); full-detail repaints of granite, basalt, copper, drystane, birch, roofs and more (v0.1.207); no more flicker on leaves, stalagmites and toadstools (v0.1.208); the glass family at full detail (v0.1.209) |
| [Mountain Goats](Mountain-Goats.md) | feral goats on the crags and high moors, shed goat horns, drinking horns filled with ale, mead, whisky or a potion, and 27 horns to blow, each with its own note and effect (v0.1.210) |
| [Champions](Champions.md) | the Ultra Elder Coo, the Infernal Highland Ram and the Cairn Stalker as real fights: their own bodies and sizes, stamps, charges and blinks, modifiers that do what they say, rewards and feats (v0.1.211) |
| [Two-Factor Sign-In](Two-Factor-Sign-In.md) | protect a MarshLauncher profile with an authenticator app: our own QR code, six-digit codes, ten backup codes, asked for on Play, export and delete (v0.1.215) |
| [Carpentry](Carpentry.md) | timber framing at the Joiner's Bench: seven carpenter's tools from a Wooden Mallet to a Heartsteel Saw, thirteen framing shapes from posts to hammerbeams, more pieces with a better tool (v0.1.216) |
| [Timber Staging](Staging.md) | a climbable builder's scaffold: Jump to climb, Sneak to climb down, stand on its deck; reaches six blocks from a supported column, and what reaches too far comes down (v0.1.218) |
| [Highland Minds](Highland-Minds.md) | farm and wild animals with personalities, needs, senses, memory and moods: they graze, sleep with the herd, notice you before they bolt, stare, keep their distance, and remember who hurt or fed them (v0.1.219, v0.1.220), mind the rain, snow and thunder (v0.1.256, v0.1.257), hens that go to roost (v0.1.259), hares that raid crops (v0.1.261), and foxes kept off by a lamp in the hen run (v0.1.262); monsters that have to see or hear you, search where they last sensed you, call their kind and back off when hurt, and can be read by sneaking and looking, and keep out of lamplight while unaware, and cave dwellers who spot you by your light (v0.1.247 to v0.1.250) |
| [Foxes and Badgers](Foxes-and-Badgers.md) | foxes stalk and pounce on chickens, ducks and hares, carry things in their mouths and sleep curled up by day; snow foxes; badgers dig at night and bite back when hit (v0.1.221) |
| [Highland Industry](Highland-Industry.md) | waterwheels, sail windmills and hand cranks make turning power; axles and gear housings carry it to millstones, saw benches, trip hammers (two ingots from one ore) and Croft Harvesters that cut and replant crops, the Bore Rig that bores a shaft and takes the ores round it, conveyor belts and chutes that carry things between them, the winnowing fan that washes and bakes, the Delving Frame that clears a whole chunk to bedrock into its Spoil Vault, and the Stone Grinder with Pebble Paving; belts, chutes and vaults feed the Void Storage Network; biofuel generators, composters, solar panels, flywheel batteries and wind turbines; bellows for kilns, the Screw Press and the Mixing Vat; the Lift Winch for shafts, the Turntable Platform Stops for moving decks and lifts, the Sorting Gate, the self-crafting Millwright's Bench, the Chest Gauge and the Shaft Clutch for Marshdust control, the Rock Breaker, the Block Setter, the Gleaner, the Bucket Elevator, the Belt Crossing and the Belt Trip, a Belt Gate that holds a line while Marshdust powers it, a Belt Fork that shares one line between two, a Rain Barrel that waters farmland, a Watering Can, a Scarecrow, a Nest Box that hens lay into, a Timber Feller that fells and replants trees, a Butter Churn and a Cheese Press, and a Tushkar for cutting peat (v0.1.222 to v0.1.271) |
| [Pottery](Pottery.md) | Pots, jugs, urns and flower pots: shaping, firing, eight glazes, five carved designs, planting (v0.1.180) |
| [Bottles and Pickling](Bottles-and-Pickling.md) | Sea Shale and its glass, the Press, bottles, jars and crocks, a pickled kind of every food (v0.1.181) |
| [Drying Rack](Drying-Rack.md) | Jerky, dried salmon and stockfish, leather from hides, Monster Jerky from monster flesh (v0.1.182) |
| [Kilns and Furnaces](Kilns-and-Furnaces.md) | the Rose Kiln: its own slots and fire for every kiln, cooking while you're away, flame and smoke when it burns; the Smokehouse and the Bloomery (v0.1.177) |
| [Ink and Colour](Ink-and-Colour.md) | coloured torches and light, &-colour codes on signs, in chat and in books, every dye on signs, glow ink, waxed signs, naming items at the anvil |
| [Baubles](Baubles.md) | the eight accessory slots, heart canisters, packs, every bauble and its recipe |
| [Modding](Modding.md) · [BratRBI-iAPI](BratRBI-iAPI.md) | `.rbicrate` packs and the mod manager |
| [Building, Testing and Releasing](Building-Testing-and-Releasing.md) | Gradle, test suites, CI workflows, packaging for five platforms |
| [Screenshots](Screenshots.md) | the world, the Hollow and the menus |
| [Version History](Version-History.md) | a short history from v0.1.0 to today |

**Current version:** Alpha v0.1.271. Ids and save formats are append-only: see
[IDS.md](../../IDS.md).
