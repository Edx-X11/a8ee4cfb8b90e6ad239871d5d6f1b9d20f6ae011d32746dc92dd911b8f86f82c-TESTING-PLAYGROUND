# Marshintine

**A Scottish Highlands sandbox.** Wander heather moors and basalt shores, climb peaks above the clouds, dig past
the old floor of the world into the deep strata, and find what was left behind: empty villages, buried halls and
citadels floating in the high air. Build, farm, sail, fight, and share a realm with friends.

*Alpha v0.1.221. Proprietary software, see [LICENSE](LICENSE) and the [EULA](EULA.md).*

![Highland meadows](docs/screenshots/highland-meadows.jpg)

| | | |
|---|---|---|
| ![Heather moorland](docs/screenshots/heather-moorland.jpg) | ![Basalt causeway](docs/screenshots/basalt-causeway.jpg) | ![Glacial peaks](docs/screenshots/glacial-peaks.jpg) |
| ![Crimson-gold autumn](docs/screenshots/crimson-gold-autumn.jpg) | ![A sky citadel](docs/screenshots/sky-citadel.jpg) | ![Misty lochs at dawn](docs/screenshots/misty-lochs-dawn.jpg) |
| ![Skyward archipelago](docs/screenshots/skyward-archipelago.jpg) | ![Obsidian ashlands](docs/screenshots/obsidian-ashlands.jpg) | ![Evening in the glen](docs/screenshots/sunset-hud.jpg) |
| ![An Old Keep's gate hall](docs/screenshots/keep-gate-hall.jpg) | ![A keep's fountain hall](docs/screenshots/keep-fountain.jpg) | ![The Hollow](docs/screenshots/hollow-gate.jpg) |
| ![The Sporewood](docs/screenshots/hollow-sporewood.jpg) | ![The Gloomcap Forest](docs/screenshots/hollow-gloomcap.jpg) | ![The Basalt Spires](docs/screenshots/hollow-spires.jpg) |
| ![A Hollow ruin](docs/screenshots/hollow-ruin.jpg) | ![A derelict airship](docs/screenshots/hollow-derelict.jpg) | ![Highland airships](docs/screenshots/highland-airships.jpg) |
| ![The Crystal Shelf](docs/screenshots/hollow-crystal-shelf.jpg) | ![The Glowmire](docs/screenshots/hollow-glowmire.jpg) | ![The Ashen Hush](docs/screenshots/hollow-ashen-hush.jpg) |
| ![The Hollow Cathedral](docs/screenshots/hollow-cathedral-flank.jpg) | ![Its west front](docs/screenshots/hollow-cathedral-west-front.jpg) | ![Inside the ruined nave](docs/screenshots/hollow-cathedral-nave.jpg) |
| ![Glimmer Halls](docs/screenshots/cave-glimmer.jpg) | ![Flooded Caverns](docs/screenshots/cave-flooded.jpg) | ![An Echoing Chasm](docs/screenshots/cave-chasm.jpg) |
| ![The Rift Warden](docs/screenshots/void-rift-warden.jpg) | ![A Climbers' Rest in an Abyssal Spire](docs/screenshots/depths-climbers-rest.jpg) | ![The Rootmother](docs/screenshots/depths-rootmother.jpg) |
| ![Volumetric clouds at dusk](docs/screenshots/highland-skies-dusk.jpg) | ![Fair-weather cumulus](docs/screenshots/highland-skies-day.jpg) | ![Natural half steps in the land](docs/screenshots/natural-slabs.jpg) |
| ![Far Horizons: lochs and peaks to the horizon](docs/screenshots/far-horizons-100.jpg) | ![The far land at dusk](docs/screenshots/far-horizons-dusk.jpg) | ![West over the lochs](docs/screenshots/far-horizons-west.jpg) |

## Play

Download the newest build for your computer from the
**[Releases page](https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND/releases)**:
Windows, macOS (Apple silicon and Intel), Linux and FreeBSD. Each installer brings everything it needs and opens
MarshLauncher; press **PLAY**. Step-by-step help: **[docs/](docs/README.md)**.

**Host a server:** grab `marshintine-server-<version>.zip` from the same page (or the Docker image
`ghcr.io/edx-x11/marshintine-server`) and see **[headlessmarshintine/](headlessmarshintine/README.md)**. The easiest way is the
setup tool for Windows, Linux, BSD or macOS on the site's **Server and Tools** page (`docs/server.html`), which
downloads the server, asks a few questions and starts it. Servers run plugins written in Java, RBIScript or
JavaScript (RbiJS), keep themselves up to date and have game rules, operators and UUID whitelists: see the wiki page
**[Server Plugins and Tools](docs/wiki/Server-Plugins.md)**.

## What to expect

- Cozy living: brew heather, roseberry, honey, apple or Glowbell tea in a copper kettle that whistles when it's ready, and drink it to keep the cold off. Warm the croft with a cast-iron Croft Stove. Smoke drifts up from chimneys, fires crackle when you're close, and lights wear a soft warm glow. Glimmers blink over the meadows on summer nights, flutterbies visit the flowers by day, moths circle your lamps, and the birds sing the sun up. Rain patters on your roof, crickets and frogs sing on warm nights, and a rainbow follows the shower. Furnish the croft with chairs you can sit on, tables, shelves, a stone fireplace, window boxes, bunting and rag rugs. Trees are full and bushy at the edges. Hang iron and copper lanterns on chains and pick their glow colour, and let rose vines climb your walls.
- Performance and tools: RBIFlickers tuning in four pages (Visuals, World, Performance, Tools) and Field Notes, a four-page F3 screen with a frame-wheel profiler that shows where each frame's time goes.
- Command Cores (creative only): Command, Looping and Linked Cores run commands or whole RBIScript programs, up to 32,000 characters each, in chains, on Marshdust power or always. /summonitem gives named, enchanted items.
- Skin Workshop: paint your skin on a turning 3D figure or the flat sheet, with mirror painting, shading and speckle brushes, undo and redo, and a Highland palette. There is also a web version in docs/skin-workshop.
- Resource packs: "Marshintine Development Art", the game's whole look as about 2,000 named PNGs (art/Marshintine-Development-Art.zip, or /artpack export in game). A pack can replace any block or item picture at any size. See the Making Art wiki page.
- Feats: the Highland Compendium (L) holds the game's feats, with a new Hearth & Home page for tea, lanterns, rainbows, rain on the roof, the dawn chorus and summer glimmers.
- Glassworks: six kinds of glass (rippled, frosted, crown, diamond-leaded, reinforced, old) and sixteen tints as blocks, panes and slabs; copper blocks, cut copper, copper glass, doors and trapdoors that weather to verdigris unless you wax them; glass doors; bars in six metals; and stairs and slabs of all of them at the Mason's Bench.
- Room for every block to come: since the Flattening, every block has a name like `marshintine:drystane`, new blocks get real ids up to 65,535, and `/setblock` and `/fill` take names. Since the Great Unstating, the blocks that used to be states of other blocks (Basalt, barrels, coloured torches and the rest, 171 in all) have their own ids too. Each realm keeps a tidy folder (its worlds, players and data apart), and region files checksum every chunk on its own. Start with Highland stonework: drystane dykes and coping, granite setts and dressed ashlar.
- Single Life, a permadeath mode: one life on Hard with no cheats, and when you fall you wander on as an Explorer.
- Data packs for each world in RBIScript or plain JSON, game rules you can set per realm (keep inventory, daylight, weather, hunger and more), a choice of starter kit or bonus box, and death cairns that keep your things safe.
- A tall, varied world, 16,384 blocks from the bedrock to the top of the sky: dozens of biomes, oceans and reefs, caves, six tiers of deep strata down to the Root Fire 8,000 blocks below, and islands in the sky.
- See up to 100 chunks: past the full chunks, the far land is built in blocks from the real generator and from the land you have already seen, mountains, lochs, towns and all, to the horizon, down to single blocks, with the textures' own speckle and round tree crowns.
- Torches in thirteen colours that light the land in their colour, and signs in every dye with colour codes, glowing letters and wax seals.
- Name any sword, tool, armour, book or banner at the anvil, in colour, and write books and scrolls in colour too; resource packs can give a named or enchanted item its own picture.
- Seasons and storms, full heaped clouds that catch the sunset (shaped by a cloud map Māddie painted, and paintable in a resource pack), coloured light, a soundtrack the game plays itself.
- Land that climbs in natural half steps, so hillsides are gentle to walk and soft to look at.
- Survival and Creative, crafting and building, machines, boats and gliders.
- Hand-shaded armour in nine materials, with fifty trims to make a set your own.
- Highland Masonry: chisel any stone or wood part by part, cut runes into the old standing stones, and turn any block into slabs, stairs, walls, pillars and arches at the Mason's and Joiner's Benches. The Mason's Hammer strikes off exactly the part you aim at, with an outline showing every cut before you make it, and stairs join into corners like Minecraft's.
- Chests with lids that swing open and creak, double chests when you set two side by side, and chest tiers (iron-bound, rose-gold, heartsteel, up to 216 slots) upgraded in place with bands.
- Rose Kilns that each keep their own fire, cook while you're away, and glow, flame and smoke while they burn.
- A record of your journey in the Highland Compendium.
- Co-op with friends over the internet or your local network, with signed player profiles and peer-to-peer chat.
- Mods packed as signed `.rbicrate` files.
- Play your way: every control can go on any key or mouse button, with touchpad, gamepad and accessibility options.
- **The Void Awakens** (v0.1.79+): rifts tear open in the night sky, Riftlings pour through, and after three a Great
  Rift brings the Rift Warden. Rift tools pocket what they dig; a Rift Anchor brings you home.
- **The Depths Awaken** (v0.1.82+): far below the Hollow's isles, Abyssal Spires rise out of the dark with Gloomrays
  wheeling round them, climbers' rooms cut into their sides, and roots hanging into the void where Lantern Moths
  drift round glowing roothearts. Take too many hearts and the Rootmother comes up to see who is taking them.
- **The Two Hearts** (v0.1.89): the Warden's Void Heart and the Rootmother's Heartseed join into the Twinheart, and
  heartsteel tools carry the gifts of both arcs.
- **Worn edges and enchanting** (v0.1.91+): tools wear out and break, but a broken tool is kept for mending. Experience
  from ores and creatures buys enchanted books at the rune altar: 18 enchantments, Unbreaking and Mending among them.
  The Highland Anvil puts books onto tools, joins them, and mends with repair shards.

- **The Sky Opens** (v0.1.94+): mend a ruined Sky Gate and turn a Sky Key in it to rise into the Sky: floating isles
  from Y 900 down to Y -100 across 24 biomes, with mountains, lakes, waterfalls into cloud pools, and ores of their
  own. Fall off the bottom and you drop softly onto the Highlands below.

- **Starfall** (v0.1.96+): some sky isles were struck by falling stars: craters with meteorite cores full of astral metal,
  astral gold and glowing Quantum ore, cracks through the rock, and trails of wreckage falling to the isles below.

- **The Astral Forge** (v0.1.97+): astral tools that never wear in the Sky, astral armour that turns away fall damage,
  and the Chunk Loader Stone, which keeps its farms growing while you are away.

- **Temples of Eon** (v0.1.98+): marble temples with gold-cornered colonnades crown some of the big sky isles; their
  sanctums hold enchanted treasure.

- **Wings over the isles** (v0.1.99+): the Sky's own creatures: grazing Cloud Rams that drift down on their fleece,
  gliding Zephyr Rays, and Shardlings born in the star craters.

- **Domes in the Sky** (v0.1.100+): rings of glass biospheres float between the isles, joined by rope bridges to a
  Sky Outpost research lab at their heart.

- **Battle Towers** (v0.1.101+): eight-floor towers of Sky Brick rise from the isles. Every floor has its guards and
  its chest; on the top floor the Tower Golem guards the hoard.

- **Aerclouds** (v0.1.102+): blue Springcloud throws you back into the air; gold Driftcloud lets you sink onto it
  like a feather. Find them among the cloud banks, or craft them.

- **Crokelins** (v0.1.103+): crowded fields of tall, sheer isles with terraced tops, the richest rock in the Sky.
  Above the clouds the sun never sets.

- **FluxPlains** (v0.1.104+): enormous ribbons of flat green meadow, hundreds of blocks long, drifting through the
  Sky.

- **Sky Crypts** (v0.1.105+): tombs of the Eonfolk buried deep in the isles, found by digging beneath a grave-light,
  with grave goods and books written for each crypt.

- **The Shattered Tower of Marshintine** (v0.1.106+): one per realm, a god-like tower of eon marble, Sky Brick, gold
  and glass running from the bottom of the Sky to Y 896, broken in the middle with its shards hanging in the gap and a
  core of light running through it. Climb its inner stair past reliquaries to the Crown Treasury.

- **Sky relics** (v0.1.107+): seven high enchantments found only in Sky loot (Skyrend, Eonward, Cloudstep,
  Aethermend, Galewing, Skyharvest and Starshot), plus classic enchantments past the altar's top, such as Sharpness VII.
  The richer the place, the more relics its chests hold.

- **The Eloyion** (v0.1.110+): the stone guardians of the Shattered Tower, a Sky Forge at its crown, and, very
  rarely, the **Eloyion Wings** in the Crown Treasury, which let you fly in Survival. Weave bloomgrain into the
  **Harvester's set** for double harvests. Parchments in the tower tell of Lord Vesprinc, the Deronxin and the Five
  of Yemora.

- **The Fortress of Yemora** (v0.1.111+): the knights' abandoned citadel, broken by the war, floats far across the
  Sky from the tower. Its **Grand Gateway** (v0.1.113+), a 42-block arch, leads home. It has a great Archive of lore books, and beneath it the **Crypt of Eons**, a labyrinth of graves
  around a hidden Heart.

- **Baubles** (v0.1.112+): eight accessory slots beside the inventory (amulet, two rings, belt, two charms, back
  and head) with 22 trinkets. **Heart canisters** raise your health for good, and packs on your back open a backpack
  of up to 36 slots. See the wiki's Baubles page.

- **Skysong** (v0.1.114+): the Sky has its own soundtrack of six pieces: warm sub-bass lullabies and bright, bouncing
  plucked tunes. There are four new Sky music discs to find.

- **The Seas Open** (v0.1.116+): fish in every water of every world: salmon, pike, char, herring, mackerel, crabs,
  skyfin, cloud carp, gloomfish, voidling eels and mistfish. There are treasure catches, Cobalt and Sky Rods, the
  Lure and Luck of the Deep enchantments, and the Fisher's Logs.

- **The Sky Gardens** (v0.1.109+): bloomgrain and bloomer bread, sky carrots and golden carrots, melons, and
  glowvines hanging under the isles with glow berries to pick. Old farmsteads stand on some isles, with a cottage,
  a planted field, a fishing pond and 29 Farmer's Logs to find (six of them rare).

- **The Sky Forge** (v0.1.108+): temper a weapon or tool with Zephyrite and Sunshard up to Skyforged V. Each rank
  hits 1 harder and digs 6% faster. Craft it from Sky Brick, sky ore and a Highland Anvil.

- **Recipe guide** (v0.1.95+): the panel beside your inventory lists what you can make from what you carry. Click a
  recipe to lay its items into the crafting grid (shift-click for as many as you can make).

![The isles of the Sky](docs/screenshots/sky-isles.jpg)

![A star-struck isle and its trail of wreckage](docs/screenshots/starfall.jpg)

![A Temple of Eon on its sky isle](docs/screenshots/temple-of-eon.jpg)

![Two Highland Anvils in the Lowlands, with the experience bar over the hotbar](docs/screenshots/anvil-and-experience.jpg)

## More

- Technical documentation: **[docs/wiki](docs/wiki/Home.md)** (architecture, world generation, rendering, data and scripting, saves, multiplayer, modding, builds).
- The soundtrack so far, all 60 pieces: **[Marshintine: Volume Alpha on YouTube](https://youtu.be/e94DgVthQuQ)**.
- What changed in each version: [CHANGELOG.md](CHANGELOG.md).
- Building from source and contributing rules: [DEVELOPMENT.md](DEVELOPMENT.md).
