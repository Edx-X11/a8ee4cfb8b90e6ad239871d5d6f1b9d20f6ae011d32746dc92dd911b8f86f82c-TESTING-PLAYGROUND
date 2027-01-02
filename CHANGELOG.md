# Marshintine changelog

## Summary: Alpha v0.1.9 to v0.1.12

- **v0.1.9, the Misty Veil**: standing-stone portals to a second dimension under a white haar; two bosses (the Cairn
  Colossus and the Abyssal Loch Leviathan) with Master Runestones; alchemy with six potions and splash vials.
- **v0.1.10, every OS**: saves in the proper per-OS data folder (Windows, macOS, Linux/XDG) with portable mode and a
  safe, copy-only `--migrate-data`; HiDPI-correct menus and a UI scale; LWJGL natives for every OS and CPU;
  `uwu.starter.sh`; the key store on DPAPI, Keychain, Secret Service or a passphrase.
- **v0.1.11, shipping**: jlink + jpackage packaging for Windows (zip/exe/msi), Linux (tar.gz/deb/AppImage) and macOS
  (.app/.dmg) with MarshLauncher as the entry point; self-hosted, Ed25519-signed `.rbicrate` updates and patches
  with backups and one-click roll back.
- **v0.1.12, feel and reach**: Fancy water, sea haar, bloom, view bobbing and hand sway; music the game composes and
  plays itself, four jukebox discs; gamepads; subtitles; colour-vision filter and markers; options for all of it.
  Plus the **[[Baa Added Ideas]]**: area titles, Cairn Lifts, the Stew Pot and four Scottish meals, rich veins, the
  Wind Vane, loot injection and weather snow drifts.
- **Ids** over the four versions: block 255 (the last block id; its states carry megaliths, runestone blocks,
  cauldrons, lifts and stew pots) and items 294-323. Free: items 324-328.
- **Tests**: V019Test, V0110Test, V0111Test, V0112Test, BaaTest and GateAudit join the earlier suites; all pass.

## Alpha v0.1.271: the Tushkar and Dried Peat

- **Tushkar:** the peat spade. Craft it from two Sticks over two Cobalt Ingots.
- **Cut peat properly:** use the Tushkar on Peat in a peat bog. It cuts the block into two Peat Turves, now and then three, where a shovel digs one block.
- **Dry the turves** on a Drying Rack. Wet turves won't burn, but two Dried Peat outburn the Peat block they came from, in kilns, the furnace, the Biofuel Generator and the Smokehouse.

- Removed Attam.

Maintenance fixes made on 2 January (in v0.1.271's files):
- **Machines no longer run at double speed or leave ghosts behind.** Machines and swinging lanterns are noted per
  meshed band, and a chunk's band starts at the lowest section in use round it, so when a neighbouring chunk loaded or
  someone dug lower the same machine was noted a second time. It then worked twice a frame (a millstone, churn or
  feller at twice the speed) and was drawn twice, and once broken its old copy stayed on screen. Each machine and
  lantern is now listed once, and a machine is only drawn where its block still stands (also after opening another
  realm or world at the same place).
- Tests: MaintenanceTest (bandsAudit, 9 new checks).

## Alpha v0.1.270: Each Realm Its Own Work

- **Fix:** after opening another realm, a machine standing at the same coordinates carried on with the last realm's work in hand. A Rock Breaker could start part way through a block, a Timber Feller kept the other realm's felled count, a Rain Barrel its rain, and a Watering Can's wet beds stayed wet. Opening a realm now starts all of that afresh, while everything a realm saves still comes back with it.
- Removed Attam.

## Alpha v0.1.269: the Cheese Press

- **Cheese Press:** an unpowered croft press. Pour a Milk Bucket in (you keep the bucket; it holds three), and each bucket presses into two Crowdie in a minute. Take them by hand, or put a Timber Chute under it.
- You can see it working: curds at the mould's rim, and crowdie rounds waiting on the board.
- **Crowdie:** a soft Highland cheese. **Crowdie and Oatcakes:** a Crowdie and an Oatcake, more filling than either alone.
- Craft the press from Timber Planks round a Bowl, with a Stick above.
- **Fix:** a Butter Churn filled with four buckets of milk came back with only three after a reload. The churn now holds three buckets, which always reload in full. (A churn saved at four in v0.1.268 loads with three.)
- Removed Attam.

## Alpha v0.1.268: the Butter Churn

- **Butter Churn:** a new axle-driven machine. Pour a Milk Bucket in (you keep the bucket; it holds four), and it churns each bucket into two Butter. Use it to take the butter, or put a Timber Chute under it.
- You can see how it's doing: milk shows round the lid, and butter waits in pats on top.
- **Butter:** a little food on its own.
- **Bannock:** two oats and a Butter make two. It's a round griddle bread, and more filling than oatcakes.
- Craft the churn from Timber Planks round a Highland Bucket, with a Stick above and an Axle below.
- Removed Attam.

## Alpha v0.1.267: the Dye Vat and the Firebox

- **Mixing Vat:** you can see its dye now, in the dye's own colour, rising with how much is left. The wool or harling waiting to be coloured floats in it, and the finished cloth waits folded on the rim in its new colour. It used to look empty whatever it held.
- **Biofuel Generator:** its door glows only while it's burning and goes dark when it's cold (it used to glow all the time). The fuel waiting to go in is stacked on top.
- Removed Attam.

## Alpha v0.1.266: Machines Show Their Load

- **See what's in a machine at a glance:** the Millstone, Saw Bench, Trip Hammer, Stone Grinder, Screw Press and Composter now show what they're working on and what they've made.
- Grist heaps on the millstone's runner and ground meal lines its trough. Logs lie by the saw blade and boards stack beside it. Ore and grit sit on the hammer's bed, stone fills the grinder's hopper, and the press shows what's under its platen and what it's made.
- The composter's heap rises and falls with what's in it, with bone meal on top when it's ready.
- Each material has its own colour, and a bigger load stands higher.
- **Fix:** the composter's dark bands were solid slabs that lidded the bin and hid the compost. They go round the outside now.
- Removed Attam.

## Alpha v0.1.265: Quality

- **Fix:** a Timber Feller felling a Scots pine, rowan or alder left the tree's leaves floating. They fall now, dropping that tree's own saplings, as a valley tree's do.
- **Rain Barrel:** now a tall staved barrel with three iron hoops. You can see how full it is: the water rises with each bucket, and an empty barrel is dry.
- **Nest Box:** shows what's in it, from bare straw when empty up to four eggs when full. Corner posts and loose straw added.
- Removed Attam.

## Alpha v0.1.264: the Timber Feller

- **Timber Feller:** a new axle-driven machine with a round saw blade. Face it at the trunk of a grown tree and it fells the whole tree, branches and all, into a chest beside it.
- **It replants:** if the tree stood on grass or dirt, a sapling of the same kind goes in, so a feller facing a sapling is a tree farm.
- Bigger trees take longer. It waits while its chest is full, and only draws power while a tree is in front of it.
- It knows valley trees, Scots pines, rowans and alders by their own leaves, and leaves log walls and buildings alone.
- Craft it from three Cobalt Ingots over Timber Planks, a Saw Bench and Timber Planks, over three Timber Planks.
- Removed Attam.

## Alpha v0.1.263: the Nest Box

- **Nest Box:** a low timber box lined with straw. A hen that lays within four blocks of one lays into it instead of on the ground. It holds sixteen eggs.
- Use it to take the eggs, or put a Timber Chute under it to gather them into a chest. Breaking it drops its eggs.
- Craft it from Timber Planks round Wheat, with the top middle left open.
- **Fix:** goats could still leap fences with their own ledge jump. They can't now.
- Removed Attam.

## Alpha v0.1.262: the Lamp by the Hen Run

- **Foxes fear the lamp:** a fox won't pick a chicken, duck or hare that stands in lamp light. Daylight doesn't count, only lamps and lanterns.
- If the bird it's stalking runs into lamp light, the fox gives up and waits before hunting again. A fox already in mid-pounce still lands it.
- A lantern on a post in the hen run keeps your birds safe through the night.
- **Fix:** farm animals and wildlife could hop over fences, walls and shut gates as if they were one block tall. Pens now hold them, even when you tempt them from outside.
- Removed Attam.

## Alpha v0.1.261: the Scarecrow

- **Hares raid gardens:** a hungry hare that finds crops nearby goes and nibbles one, setting it back a stage; a fresh seedling is eaten whole.
- **Scarecrow:** a post with a crossbar, a sacking coat and a straw head under a hat. Hungry hares won't raid crops within eight blocks of one.
- Craft it from Wool over three Sticks in a row, over a Stick.
- Removed Attam.

## Alpha v0.1.260: the Watering Can

- **Watering Can:** fill it at a Rain Barrel (it takes a bucket's worth). A splash on farmland, or on a crop, wets the 3x3 bed round it for ten minutes, however far the nearest water is. Then the can is empty again.
- Craft it from five Cobalt Ingots: a can and its spout.
- A watered bed isn't remembered between sessions: after a reload it dries out at its own pace.
- Removed Attam.

## Alpha v0.1.259: the roost

- **Hens go to roost:** at nightfall a hen looks for cover, under a roof or a tree, and sleeps there rather than out in the open.
- **A roosting hen lays half again as often,** so a proper hen house means more eggs, and in one place.
- Sneak and look at a sleeping hen under cover: she's "roosting".
- Removed Attam.

## Alpha v0.1.258: the Rain Barrel

- **Rain Barrel:** a timber barrel with iron hoops. Left out under the sky it fills with rain, a bucket about every minute, up to four buckets.
- Use an empty Highland Bucket on it to fill the bucket, or tip a Loch Water Bucket into it.
- With water in it, it keeps farmland within four blocks wet, like loch water, so a croft far from any water can still grow well.
- Craft it from Timber Planks round a Cobalt Ingot, with the top middle left open.
- Removed Attam.

## Alpha v0.1.257: snow and thunder

- **Snow:** animals take snowfall as they take rain. Hens, hares, squirrels, foxes and wildcats find cover; the Coo, the Baa, deer and goats bunch up. Ducks don't care.
- **Thunder:** a lightning strike spooks every animal within 48 blocks by how near it fell. The nearest bolt away from it, the rest go wary, and sleepers close by wake. Bold animals mind it less.
- Removed Attam.

## Alpha v0.1.256: animals mind the rain

- **Rain changes how the animals behave.** Hens, hares, squirrels, foxes and wildcats run for a roof or a tree and wait the shower out under it. The Coo, the Baa, red deer and goats don't mind getting wet but bunch up with their herd. Ducks love it.
- Sneak and look at an animal to see what it's doing: "sheltering from the rain", "running for shelter", "huddling in the rain" or "enjoying the rain".
- **Fix:** foxes, badgers and wildcats looking for shade to sleep in by day can now use a tree; before, only a solid roof counted.
- Removed Attam.

## Alpha v0.1.255: each world's Void Storage Network

- **Void networks stay in their own world:** a Void Drive or bus in the Misty Veil (or any other world) and one at the same spot in the Highlands used to be the same record, so they shared items and a bus in one world could feed the other. Each world now keeps its own, the way chests already do.
- Older saves carry over: the first time you use a drive or bus outside the Highlands in a realm saved before this version, it keeps what it held.
- Removed Attam.

## Alpha v0.1.254: Undercity stations in co-op

- **A woken station stays woken for everyone:** in co-op, a guest's game didn't know the host had woken an Undercity Station. Every second it put the breakers, Starcradle and lights back to dark, and the host's game put them back again. Each station's breakers and power are now shared like chests.
- **Less traffic:** guests no longer send every billboard blink to the host as a block change; they see the host's flicker.
- **Your blocks stay yours:** the station only relights its own breakers, cradle, arches and billboards, never a block you placed that happened to share a state with one.
- Removed Attam.

## Alpha v0.1.253: co-op fixes

- **Racks, pots and jars in co-op:** what hangs on a drying rack, sits in a pot, plate, jar or flower pot, or waits in a millstone, saw bench, smokehouse or bloomery is kept by each player. When someone else broke one, your share stayed stored at the empty spot and could come back if something was built there. Now it drops where the block stood, for you to pick up.
- **Co-op guests keep more:** leaving and rejoining a friend's world now keeps your hunger (it was saved but never given back), saturation and experience levels.
- Removed Attam.

## Alpha v0.1.252: the Belt Fork

- **Belt Fork:** a piece of belt with an iron splitter. Things that come on to it go straight on and off to its right in turn, so one line feeds two machines or chests evenly.
- Craft it from a Cobalt Ingot between two Conveyor Belts. It turns with the belts.
- **Fix:** the Gleaner no longer snatches things off Belt Gates, Belt Trips or Belt Crossings; it leaves anything riding any piece of belt alone.
- Removed Attam.

Maintenance fixes made on 1 January (in v0.1.252's files):
- **Your whole pack goes into the death cairn.** With a Rucksack or Delver's Pack on your back, dying put the first
  18 pack slots in the cairn but kept the rest on you; an Explorer kept them too. Now the cairn holds every slot (three
  chests still hold a full inventory, armour, backpack and pack), and the pack itself stays worn like every bauble.
- **The Curse of Vanishing reaches into your pack.** Cursed things in the backpack or a worn pack used to survive death.
- **Co-op guests keep their enchanted armour.** The state a host keeps for a guest left out the armour's and the
  backpack's tags, so enchantments, trims, dyes and written books in those slots were lost when the guest rejoined.
- **Mod items in a worn pack keep their identity** when the realm's id palette changes (a mod switched off or added),
  like the inventory and backpack already did.
- Tests: MaintenanceTest (packAudit, 9 new checks).

## Alpha v0.1.251: the Belt Gate

- **Belt Gate:** a piece of belt with an iron bar across it. While Marshdust powers it, the bar is down and whatever rides onto it waits there. With no power it lifts and things go on.
- Hook a Chest Gauge to it and a belt line stops when its chest fills up, or use a Belt Trip to let things through one batch at a time.
- Craft it from a Cobalt Ingot, a Conveyor Belt and Marshdust in a row. It turns with the belts.
- Removed Attam.

## Alpha v0.1.250: cave dwellers see you by your light

- **Gaunt Miners and Mould Crawlers live in the dark.** With no light on you they only see you close up. Carry a torch or lantern, or stand in lamplight, and they spot you from far off, sneaking or not.
- Their hearing is unchanged, so creeping through the dark still works best when you're quiet.
- Removed Attam.

## Alpha v0.1.249: lantern light keeps hunters off

- **Lamplit ground is safer:** a night hunter that hasn't noticed you won't wander into ground a lamp lights brightly (about four blocks from a lantern). It turns back to the dark.
- Once it has seen or heard you, it comes anyway, so light your yard but don't count on it in a fight.
- Removed Attam.

## Alpha v0.1.248: reading monsters, and Mould Crawlers

- **Read a monster:** sneak and look at a night hunter to see what it knows of you. It's unaware, hunting you, searching where it last sensed you, or backing off.
- **Mould Crawlers** in the Hollow now have to see or hear you too.
- Removed Attam.

## Alpha v0.1.247: Highland Minds for monsters

- **The night hunters now have to sense you.** Drovi, Skeleton Swordsmen, Draggs, Bog Slimes, Gaunt Miners and Crag Spiders used to know where you were from 18 blocks away, through rock.
- **Senses:** they see you within 16 blocks with a clear line (8 while you sneak). They hear your footsteps within 7 blocks, or 14 sprinting, and nothing while you sneak. Anything right beside them counts too.
- **Memory:** they remember where they last sensed you for 12 seconds, go there and look about, then give up. Break the line of sight and slip away quietly.
- **Calling and backing off:** one that finds you calls its own kind nearby. Hurt miners, spiders and Draggs back off for a moment before coming back.
- Removed Attam.

## Alpha v0.1.246: co-op for sorting gates and benches

- **Co-op:** what a **Sorting Gate** sorts out and the recipe a **Millwright's Bench** has learned are now shared with everyone in the game.
- They're shared when they change, and with anyone who joins, so all players see the same set-up.
- Removed Attam.

## Alpha v0.1.245: Highland Industry VI: the Belt Trip

- **Belt Trip:** a piece of belt with a timber flap. While something rides over it, Marshdust wire beside it gets a full signal.
- Use it to count things, ring a bell as each passes, or stop a line with a Shaft Clutch when something reaches the end.
- Removed Attam.

## Alpha v0.1.244: Highland Industry VI: the Belt Crossing

- **Belt Crossing:** where two belt lines cross. Things go straight on the way they came in, so the lines pass through each other without mixing.
- Something set straight onto it goes the way it faces.
- Removed Attam.

## Alpha v0.1.243: Highland Industry VI: the Bucket Elevator

- **Bucket Elevator:** stack them into a column, up to 64 high.
- What a belt, chute or machine puts into the bottom is lifted to the top, then passed into whatever the top one faces, or tipped out there.
- It turns with an axle beside any of its blocks. Belts can finally go up.
- Removed Attam.

## Alpha v0.1.242: Highland Industry VI: the Gleaner

- **Gleaner:** a turning rope net on a timber frame. It gathers loose things lying within three blocks into a chest beside it.
- It leaves what rides on belts alone, and named or enchanted things too. Put one by a breaker, harvester or tree farm to keep the ground clear.
- Removed Attam.

## Alpha v0.1.241: Highland Industry VI: the Block Setter, and chutes fixed

- **Block Setter:** sets solid blocks from a chest beside it into the empty space in front of it, one at a time.
- It only sets solid, full blocks, never into lava or into someone standing there. Pair it with a Rock Breaker, or let it build walls and plug shafts.
- **Fixed:** timber chutes now really work on their own. Since they were added they never pulled from a chest above them or took things dropped onto them, though belts feeding into them did.
- Removed Attam.

## Alpha v0.1.240: Highland Industry VI: the Rock Breaker

- **Rock Breaker:** breaks the block in front of it into a chest beside it. The harder the block, the slower.
- It leaves chests, machines, water, lava and unbreakable rock alone, and only draws power while it has something to break.
- Face it at a spot where water meets lava for an endless stone line.
- Removed Attam.

## Alpha v0.1.239: Highland Industry VI: the Shaft Clutch

- **Shaft Clutch:** an axle that lets go while Marshdust powers it, so the shaft beyond stops.
- Pair it with a Chest Gauge and a machine can stop itself when its chest is full.
- The recipe guide now knows recipes laid out as "axle, something, axle" in a row.
- Removed Attam.

## Alpha v0.1.238: Highland Industry VI: the Chest Gauge

- **Chest Gauge:** a timber plaque with a dial. Place it facing a chest or a machine.
- Its needle shows how full the chest is, and **Marshdust wire** beside it gets a signal of 1 to 15 by how full it is.
- Use it to stop a bore when its chest is nearly full, or to light a lamp when the bench's input runs dry.
- Removed Attam.

## Alpha v0.1.237: Highland Industry VI: the Millwright's Bench

- **Millwright's Bench:** a workbench that crafts by itself.
- Set a chest on top and lay a recipe out in its top-left corner, as on a crafting table. Then use the bench holding one of what the recipe makes.
- Powered by an axle, it makes a batch every four seconds from the chest on top, into the chest, belt or chute below.
- Sneak and use it empty-handed to make it forget its recipe.
- Removed Attam.

## Alpha v0.1.236: Highland Industry VI: the Sorting Gate

- **Sorting Gate:** a piece of belt under a timber arch.
- Use it while holding something and things of that kind **turn off to its right**. Everything else carries straight on.
- Sneak and use it empty-handed to clear it. Chain several gates to sort out several kinds of thing.
- Removed Attam.

## Alpha v0.1.235: Highland Industry V: Platform Stops

- **Platform Stop:** a timber frame with a turning pulley. One craft makes two.
- Set two **facing each other** across open ground, up to 32 blocks apart, and power one. A **timber deck** shuttles between them, waiting at each end, and carries whoever stands on it.
- Set one **straight above** another and they make a **lift**.
- Jump off the deck any time. With no power it stops where it is.
- Removed Attam.

## Alpha v0.1.234: Highland Industry V: the Turntable

- **Turntable:** a stone base with an octagonal timber top, driven by an axle.
- Set a **belt, fan or bellows** on it and it gives it a quarter turn every three seconds. A belt on a turntable sends things a different way each time, so it works as a **splitter**.
- Stand on it and it slowly turns you round.
- **F1** now hides the block outline as well as the HUD, for clean screenshots.
- Removed Attam.

## Alpha v0.1.233: Highland Industry V: the Lift Winch

- **Lift Winch:** a timber winch with a rope drum. Set it over an open shaft of up to 48 blocks and drive it with an axle.
- Stand in its shaft and it holds you. **Jump** to be wound up, **Sneak** to be let down. You won't fall while it has you.
- Its rope and hook hang down to you as it works. Step out of the column to get off.
- It's good for mine shafts, towers and cliffs. Leave yourself a ledge at the top to step off onto.
- Removed Attam.

## Alpha v0.1.232: the Mixing Vat

- **Mixing Vat:** a hooped timber vat with a stirring paddle, driven by an axle.
- Give it **Heather Wool or white harling** and a **dye**, and it colours them just as the crafting grid would, but **each dye colours four**.
- Feed it by hand, from a chest on top, or by belt or chute. Its dye is held apart from what it's colouring.
- The liquid in the vat shows the colour of its dye.
- Removed Attam.

## Alpha v0.1.231: the Screw Press

- **Screw Press:** a timber press with a great iron screw, driven by an axle.
- It presses raw hide into leather, honeycomb into beeswax, sugar reeds into paper (three sheets each) and rowan berries into berry dye.
- Feed it by hand, from a chest on top, or by belt or chute, like the other machines.
- Removed Attam.

## Alpha v0.1.230: Highland Industry IV: the Bellows

- **Bellows:** set a pair beside a Rose Kiln and drive it with an axle. Its leather bag squeezes and fills, and blows the fire hotter.
- One bellows makes the kiln work up to **twice as fast**, two or more up to **three times as fast**.
- The fire burns faster too, so each piece costs the same fuel. You just get your ingots sooner.
- Removed Attam.

## Alpha v0.1.229: the Power Update

All on the same turning power as your axles.

- **Biofuel Generator:** burns leaves, crop scraps, seeds, sticks, planks, logs and charcoal for a steady 8 power. Feed it by hand, from a chest on top, or by belt or chute.
- **Composter:** a machine that turns every four plant things into a bone meal.
- **Solar Panel:** set it on an axle or gear housing. It gives power under open sky by day, less in rain and none at night.
- **Flywheel Battery:** a heavy stone flywheel that stores spare power. It gives up to 8 back when your machines need more than your wheels and windmills make.
- **Wind Turbine:** three long blades on a tall tower. It needs plenty of open air and gives up to 32 power high up.
- Removed Attam.

## Alpha v0.1.228: the Stone Grinder, Pebble Paving and the Void link

- **Stone Grinder:** a machine on your axles that rolls stone into four **Pebbles**, cobblestone into three and gravel into two.
- **Pebble Paving:** four pebbles make two blocks of a new paving, rounded grey, blue and buff pebbles set close in dark mortar. Good for paths, yards and causeways.
- **Into the Void Storage Network:** belts and chutes that end in any part of a powered network now put what they carry into its drives.
- A **Spoil Vault** touching a network sends its hoard into the drives, 64 things a second. A Delving Frame's finds go from frame to vault to network, and show up in your terminal.
- Removed Attam.

## Alpha v0.1.227: the Delving Frame and the Spoil Vault

The big miner.

- **Delving Frame:** outlines the whole chunk it stands in with iron rails and a gantry. Its drill head digs out every block of the chunk, layer by layer, from under itself **down to bedrock**. It needs plenty of power.
- It never touches anything at or above its own level. It seals water and lava with cobblestone, and leaves chests, built blocks and bedrock alone.
- **It runs hot.** Every dig warms it, and past a point there's a growing chance it **overheats** and has to stop for a minute to cool. Water beside it keeps it cooler, so it overheats far less often.
- **Spoil Vault:** keeps a count of everything put in it, with no practical limit. The frame fills it, belts and chutes can too, and a chute underneath draws from it.
- Use the vault holding something to take a stack of that. Use it empty-handed to see what it holds. Sneak and use it to throw away cobblestone, dirt and gravel and keep only the good stuff.
- Removed Attam.

## Alpha v0.1.226: the Winnowing Fan

- **Winnowing Fan:** a fan on your axles that blows loose things along six blocks.
- Past water it **washes** them: gravel gives flint and now and then bog iron, grit sometimes comes out with a little extra, and dyed wool washes back to plain.
- Past fire, lava, magma or a lit kiln it **bakes** them, just as the kiln would.
- At the end of its draught it blows things into a chest, a machine or a chute.
- Named and enchanted things are blown along but never changed.
- Removed Attam.

## Alpha v0.1.225: Belts and Chutes

Things now move between your machines by themselves.

- **Conveyor Belt:** turns with the axles and gear housings that join it, and carries what lies on it the way you faced when you set it. At its end it hands things into a chest, a machine that works them, a chute or the next belt. Belts turn corners and bridge gaps, and you can walk over them.
- **Timber Chute:** needs no power. It passes things down into whatever is below it. It takes what lands on it, what a belt brings, and what's in a chest or machine above it.
- A chute under a millstone with a belt beneath carries the gravel away. A chest over a chute over a saw bench keeps the saw fed.
- Named and enchanted things ride the belts but are never stuffed into chests or machines.
- Removed Attam.

## Alpha v0.1.224: Highland Industry III: the Bore Rig

The first of Highland Industry III: a mining rig in our own Highland way, inspired by IndustrialCraft's miner.

- **Bore Rig:** a timber derrick that bores a shaft straight down under itself. Power it with an axle and set a chest beside it.
- On every layer it takes the ores in a 5 by 5 square round the shaft, packing each hole with cobblestone, then bores on down. Ores and rock all go into its chest.
- While the chest is full it waits and needs no power. It carries on when there's room again.
- It stops at water, lava, unbreakable rock, a protected drive or anything built, and after 96 blocks. Use it to hear how deep it is and what it has found.
- Its rods hang down the shaft, turning, with an iron bit at the foot.
- Removed Attam.

## Alpha v0.1.223: Highland Industry II: Crank, Hammer and Harvest

More for Highland Industry, inspired by the feel of mods like Create, Better Than Wolves and IndustrialCraft, in our own way.

- **Hand Crank:** set it on an axle or gear housing and use it to wind it, for a few seconds of power at a time. A way to run your first machine before you have a wheel.
- **Trip Hammer:** a heavy hammer that rises and falls. It crushes Deep Cobalt Ore and Rose Crystal into two grit each, and grit smelts in the Rose Kiln: two ingots from every ore.
- **Croft Harvester:** works the crops in a 9 by 9 patch around it. It cuts what's ripe, replants from the harvest, and puts the crop in a chest beside it. Unripe crops and pumpkin and melon stems are left alone.
- **Fix:** the Rose Kiln now smelts Deep Cobalt Ore into cobalt ingots and Rose Crystal into rose gold.
- Removed Attam.

## Alpha v0.1.222: Highland Industry I: Wheels and Shafts

The first of the industry machines: real turning power from water and wind.

- **Waterwheel:** set it beside or over water. Still water turns it gently, flowing water twice as hard.
- **Sail Windmill:** four canvas sails on a timber cap. The higher it stands the more wind it catches, more in rain and most in a storm. Its sails turn in front of it and need open air.
- **Timber Axle and Gear Housing:** axles carry turning power in a straight line; a gear housing joins them on all six sides, to turn corners and branch.
- **Millstone:** grinds cobblestone into gravel, gravel into gravisand, sandstone into four gravisand, and a bone into four bone meal.
- **Saw Bench:** cuts a log into six planks (four by hand) and planks into sticks.
- **Sharing power:** machines share what the wheels make; ask too much of one wheel and everything turns slower. Use any part to see the power on its line.
- **Automation:** a chest on top of a machine feeds it, and a chest under it catches what it makes.
- Everything turns where you can see it: paddles, sails, shafts, the cog, the runner stone and the saw blade.
- Removed Attam.

## Alpha v0.1.221: Foxes and Badgers

- **New look for foxes:** chunkier and friendlier, with a big head, white cheeks and muzzle, tall black-tipped ears, a thick white-tipped brush and black socks. **Snow foxes**, white all over, live in snowy country. Foxes often come in pairs, sometimes with a kit.
- **Foxes hunt.** A hungry fox stalks chickens, ducks and hares in a low crouch, then leaps and pounces. Come too close and it gives up the hunt. Named animals and animals on a lead are safe.
- **Foxes carry things.** They pick up food, eggs and bones in their mouths and carry them about. A hungry fox eats what it carries. Hit one, or kill it, and it drops what it's holding.
- **Sleeping curled up.** By day a fox finds shade under a tree and sleeps curled up with its brush wrapped round its nose. Now and then an idle fox sits and watches.
- **Badgers** get the same chunky style. They sleep curled up by day, dig and forage at night, carry eggs and food in their mouths, and bite back when hit.
- Removed Attam.

## Alpha v0.1.220: Highland Minds: the Wild

The second part of Highland Minds: wild animals now have minds too.

- **Each species has its own nature.** Red deer, goats, foxes, hares, wildcats, badgers, squirrels, puffins, seals and wild wolves each lean their own way: shy or bold, loners or herds, keen-sighted or short-sighted.
- **They have to notice you first.** Wild animals no longer bolt the moment anyone comes within a set distance; they must see or hear you. Creep up quietly from behind and they won't know you're there.
- **Freeze, stare, bolt.** Deer, hares, goats, foxes and squirrels freeze and watch when they spot you, and run if you keep coming. Stand still and they settle again.
- **How close you get** depends on the animal's boldness, on whether you sneak, and on whether it trusts you. Holding its food keeps it from bolting.
- **Night animals.** Foxes, badgers and wildcats sleep through the day and roam at night.
- **Wild wolves keep their distance.** Rather than run, a wolf steps back to keep a few blocks between you, and curious wolves shadow you from a distance. Hurt one and the pack still comes for you.
- **No more floating marks.** The Zz, ! and ? over the farm animals are gone; moods show in how animals act. Sneak and look at one to read it.
- Removed Attam.

## Alpha v0.1.219: Highland Minds: the Farm

The first part of Highland Minds: the Baa, the Coo, chickens and ducks each have a mind of their own.

- **Personality.** Every animal is a little bold or shy, lively or lazy, sociable or a loner, curious or not. Hens are flighty, Coos are steady, and young ones stay close to the herd.
- **Needs.**
  - Hungry animals graze, or go looking for grass on their home patch.
  - At night tired animals gather with the herd and sleep; lazy ones are slow to wake.
  - Sociable animals drift back to the herd when they're lonely.
- **Senses.** Animals see in a wide cone (walls block it), hear you sprinting, and feel you close by. Sneaking halves how far you're seen and keeps you silent.
- **Memory.**
  - Hurt one and it remembers you for about four minutes, running whenever it notices you.
  - The fright spreads through the herd, more to the shy.
  - Running at animals spooks the shy; the bold stand and watch.
  - Feed one and it trusts you, calms down and stops minding you.
- **Moods you can see.** Zz over a sleeping animal, ! over a startled one, ? over a curious one coming to look at you. Sneak and look at an animal to read its personality and mood.
- Goats, deer, wolves and the other wildlife get their minds in the next parts.
- Removed Attam.

## Alpha v0.1.218: Timber Staging

- **New: Timber Staging**, a builder's scaffold of square poles, ledgers and a plank deck, lashed with rope.
  - Craft six from six Sticks down both sides of the grid with a Rope Coil at the top middle.
  - Walk into it: Jump climbs, Sneak climbs down, and you never fall far inside it.
  - Stand on its deck like a floor; sneak on the deck to drop into the piece below.
  - Use staging on the top of a column and the new piece goes straight on the top.
- **Reach of six.** A piece on the ground (or on more staging) carries the pieces beside it, up to six blocks out. Pieces hanging in the air show a frame underneath.
- **Break a lower piece** and anything that now reaches too far comes down, dropping as items. A column at each end carries a long walkway.
- Maintenance fixes: `/setblock` and `/fill` now spill what a chest or rack held, and a guest breaking a shared chest no longer doubles its contents.
- Removed Attam.

## Alpha v0.1.217: Carpentry Tidied

- **Timber framing lines up.** Every piece now sits on one grid. Two frame panels side by side make a post or rail exactly as wide as a timber post or beam. Posts, beams, trusses and hammerbeam brackets share one core, and a roof truss stands on a tie as deep as a beam, so trusses and beams run in one clean line.
- **Cleaner panels.**
  - Diagonals run exactly corner to corner.
  - Close studding has even studs.
  - Mullions and king posts are centred and match the studs.
  - The chevron is a clean V, and the curved brace sweeps from corner to corner.
  - The truss's rafters are unbroken.
- Framing already placed keeps its old shape; cut it again for the new one.
- Removed Attam.

Maintenance fixes made on 30 December (in v0.1.217's files):
- **`/setblock` and `/fill` spill what they replace.** Setting a block over a chest, hopper, dispenser, kiln, jukebox,
  barrel, crate, bookshelf, drying rack, jar, Cooking Pot, plate, flower pot, smokehouse, bee home or carving left
  its contents filed under that place: nothing came out, and the next chest, rack or pot set there later got the old
  load. Now they come out as if the block had been broken. Setting the very same block again keeps what it holds.
- **No doubled chests in co-op.** When a guest broke a shared chest, the guest got its items but the host still kept
  the chest's contents, ready to spill again. A spilled container is now forgotten by everyone in the session.
- Tests: MaintenanceTest (replacedAudit, 8 new checks).

## Alpha v0.1.216: Carpentry

- **Timber framing for any wood**, on a new **Framing** page of the Joiner's Bench: timber posts, beams and braces, timber frames, braced and crossed frames, close studding, mullioned, chevron and curved-brace frames, roof trusses, moulded beams and hammerbeam brackets.
- **Seven carpenter's tools, one per tier:** the Wooden Mallet and the Flint, Cobalt, Rose Crystal, Garnet, Voidsilver and Heartsteel Saws. Two of the material and a stick in a row make one. Carry one and the bench uses the best you have: better tools open finer framing, cut more pieces from each block, and each cut wears the tool.
- **Frame panels lie flush against a wall,** so plaster, daub or brick behind them makes a timbered front. Beams rest on the posts beneath them.
- Two new feats: Timber Framer and Master Carpenter.
- Fixed: a test of coos walking out from under a roof could fail on a slow machine.
- Removed Attam.

## Alpha v0.1.215: Two-Factor Sign-In

- **Protect a profile with your phone.** On the launcher's Profile page, **Two-factor sign-in...** shows a QR code to scan with any authenticator app. Confirm with a code, then save your ten one-use backup codes.
- Once it's on, the launcher asks for the six-digit code before it plays as that profile, exports a backup of it or deletes it, and before two-factor is turned off. Codes work once each; a phone clock a little off is fine; five wrong codes lock the profile for 30 seconds.
- The secret is kept in the launcher's encrypted keystore, backup codes only as hashes, and it travels with an exported backup.
- The QR code is drawn by the launcher itself; nothing new to install.
- Removed Attam.

## Alpha v0.1.214: Softer Sounds

- **A cleaner voice for every synthesized sound.** The animal calls, monster cries, chests, doors and machines use a new band-limited voice: high calls like the Paleskeer's shriek, hens, ducks and clinks lose the harsh, buzzy edge they had, while low calls like the coos' moo keep their shape. Loudness is unchanged.
- **Long calls waver a little,** like a real throat: moos, bellows and groans sound less like a machine.
- Removed Attam.

## Alpha v0.1.213: Metalwork and Doors

- **38 faces remastered at full detail**, each keeping its own design: wrought iron, copper, rose-gold, heartsteel, voidsilver and rusted bars; copper glass, copper doors and trapdoors in all four weathering stages; the timber, leaded and iron glass doors and trapdoors; the timber door; and the drystane coping.
- They gain crisp bevelled edges lit from the upper left, plus their material's own surface: brushed metal with glints, rust on rusted iron, verdigris gathering in the crevices as copper weathers, wood grain, streaked glass and grained stone.
- Removed Attam.

## Alpha v0.1.212: Cute Goats

- **Goats redrawn in a cleaner, cuter, chunkier style:** bright clean coats (white, soft black, warm brown and piebald) with a long-haired skirt, sturdy legs, and a big head with a painted face: big dark eyes with a shine, rosy cheeks, a pale blaze on dark coats, a short snout with a pink nose and a little smile, ears out to the sides and a cream beard. Their horns sweep back; a billy's are longer and curve.
- **Kids** are all head, with no horns yet.
- Removed Attam.

## Alpha v0.1.211: Champions

- **Champions are a real fight now.** You can hit them, they hit back, and they leave a reward when they fall.
  - **Ultra Elder Coo:** a giant highland coo, over two and a half times a coo's size, in barding of cairn slate (more of it when Ultra Armored). It tramples, and every few seconds it rears up and stamps the ground, throwing back and hurting everyone near.
  - **Infernal Highland Ram:** a big ram with a charred, smouldering fleece, ember eyes and great curled horns. It backs off and charges in a straight line.
  - **Rose-Touched Cairn Stalker:** taller than before, and it steps through the air to just behind you.
  - Modifiers do what they say: Ultra Armored takes half damage, Bulwark Regen heals, Sprint 1Up runs fast and rises once at half health, Rose-Touched heals by what it deals. Their health shows on the boss bar.
  - Rewards: meat, hide, goat horns, bones and rose crystal shards. Two new feats: Champion of the Glen and The Elder Falls.
- **Bigger, far more detailed goats:** about as tall as a sheep now, with jointed legs and split hooves, long locks down the flanks that sway as they walk, a maned neck, a long face with nose, mouth and a chewing jaw, golden eyes under a brow, drooping ears, a beard in locks and ridged horns. Kids are the right size again.
- Fixed: the release checks missed one failing test since 0.1.208 (the torch's vertex count, which changed when the flicker fix removed the torch's duplicate faces). The checks now catch any failure.
- Removed Attam.

## Alpha v0.1.210: Mountain Goats

- **Feral goats** roam the crags, peaks and high moors in small herds: shaggy white, black, brown and piebald coats, beards, golden eyes and swept-back horns. They leap up ledges and keep their distance; crowd a billy and he'll charge (no damage on Peaceful). Breed them with wheat, oats or kail.
- **Goat horns** are shed on the rocks now and then, and a fallen goat may leave one.
- **Drinking horns:** a goat horn and Coo Leather. Fill one at the crafting table with heather ale (wheat), mead (sugar), whisky (wheat and charcoal) or any potion, then drink: ale feeds you, mead heals, whisky warms, a potion works as itself.
- **27 horns to blow:** craft a goat horn with one ingredient. Each has its own note and its own effect: calling your herds, wolves, garrons, pets or a starbell, scaring off monsters, warmth, healing or a potion's effect.
- Three new feats: Shed on the Crags, Sound the Horn and Slainte.
- The creature sheet can now be saved as a picture, for artists.
- Removed Attam.

## Alpha v0.1.209: Glass at Full Detail

- **All 22 glasses repainted at full detail** (rippled, frosted, crown, diamond-leaded, reinforced, old and the sixteen tints), keeping the game's own glass frame and streaks.
- Removed Attam.

## Alpha v0.1.208: No More Flicker

- **Fixed:** leaves, stalagmites and toadstools flickered as you moved. Their pictures were being drawn twice in exactly the same place, and the two fought over which showed. Now each is drawn once and is seen from both sides.
- **Three more faces at full detail:** dark slate bricks, standing stones (with lichen and a worn spiral carving) and gravisand.
- Removed Attam.

## Alpha v0.1.207: Full-Detail Faces

- **The blocks you see most, repainted at full detail** in the same Highland style as the rest: granite, calcite, basalt, obsidian, ash, copper (all four ages, plain and cut), drystane, granite setts, whinstone and sandstone ashlar, gravel, ice, highland bricks, birch, the sideways and mossy logs, and the slate and thatch roofs.
- **Sideways logs match upright ones:** they now use the same full-detail bark, turned, instead of a low-detail copy.
- Removed Attam.

## Alpha v0.1.206: Polish Pass

- **One look for every block:** about 330 newer block faces were drawn at a quarter of the detail of the rest, so they looked blocky beside them. They're now smoothed and given a fine grain, so they sit with the other textures. Detailed faces and resource packs are untouched.
- **Softer sounds:** every synthesized sound is gently filtered, its noise is shaped instead of raw hiss, and loud sounds round off instead of clipping.
- **Lava makes new sources**, like water: fill a gap between two lava sources and it becomes one.
- Removed Attam.

## Alpha v0.1.205: Playtest Fixes

- **Lava flows like water now.** It's shaped by how far it has run, slopes smoothly down, and has a new molten face. Before, it was drawn as solid blocks.
- **The Highland Bed is fixed:** tartan on both halves, with a real sheet and pillow at the head (its pillow used to be printed at the foot).
- **The coloured beds can be placed.**
- **The Timber Door looks like timber**, with oak boards, a window and iron hinges. It used to wear the slate door's iron.
- **Slabs give half a block:** a stone slab gives a cobblestone slab, and two of any other slab give one block.
- **The Wayfinder Compass works:** hold it to see a dial pointing home, to your mark or to where you fell. Use it to switch between them, and sneak and use it to set your mark.
- **Purple Hills granite:** no more great granite blobs on new moorland. The boulders are smaller and mossy, and the tors are rarer.
- **Old lanterns in structures** now look like the new Iron Lantern, and the hanging ones swing.
- **Dropped blocks are little 3D cubes**, including the newer blocks.
- **Softer water sounds:** gentle lapping at the shore and quieter swimming, without the breathy hiss.
- Removed Attam.

## Alpha v0.1.204: Ropes and Lights

- **A proper rope:** leads and ropes are a twisted cord of light and dark turns now, sagging between their ends, instead of a flat line.
- **Rope fences, chain fences and string lights:** use a Lead, a Rope Coil, an Iron or Copper Chain, or the new **Festoon Lights** on a fence, post, wall or lantern, then on another within sixteen blocks, and a span hangs between them. Festoons are string lights with little glowing bulbs; use the fence with an empty hand to change their colours (warm, rainbow, frost, Highland, rose). Sneak and use it to take spans down.
- **Swinging lanterns:** hanging lanterns are entities now. They sway in the wind and swing when you brush past them.
- **The Skin Wardrobe opens on a gallery** of all your skins. Wear one, edit one, make a new one or import one.
- **Blocks in your hand are proper cubes**, including the newer planks, logs, glass and the rest, and **tools are chunkier**.
- **Gentler view bobbing**, much closer to Minecraft's. Walking was bouncy because the bob was being added twice.
- **No more shimmering leaves:** far-off textures are smoothed (mipmaps), so leaves and grass stop flickering in the distance.
- **Softer leaves:** leaves rustle gently instead of hissing.
- **Fixed:** monsters could still turn up on Peaceful. Now none stay.
- **Two new feats:** Strung Up and Fairy Lights.
- Removed Attam.

## Alpha v0.1.203: Highland Herds

- **Favourite foods:** every animal has its own foods, and holding one makes that animal follow you. Coos and baas like wheat, heather and apples; hens grain; deer apples and rowan berries; wildcats and seals fish; hares kail and leeks; starbells glimmer dust.
- **Breeding like Minecraft:** feed two grown animals of a kind their food. They walk to each other and a young one is born, then both rest for five minutes. The young follow the grown ones and grow up in five minutes, faster if you feed them. Foals take after their parents' coats, pups wear their parents' collar, and the young of your own animals are yours.
- **Better wolves:** a finer model with a thick ruff, a long muzzle, amber eyes, turning ears and a bushy tail that wags when it's yours. Running wolves pant, and tamed ones tilt their heads. Four coats: grey, timber, black and arctic white (in the snow). Tamed wolves can breed with meat.
- **New animals:** the red fox, the mountain hare, the Highland wildcat (win one over with fish and it follows you about), the badger (out by night) and the red squirrel.
- **Starbells:** great sky jellies that drift high over the hills on clear nights, their bells pulsing with soft light and their long tentacles twinkling. Hold up glimmer dust and one sinks down to you, or put one on a lead like a lantern on a string.
- **Two new feats:** Young Ones and A Wild Friend.
- Removed Attam.

## Alpha v0.1.202: Garrons II

- **A finer garron:** jointed legs that bend at the knee and hock as it trots, a rounded body with shoulders, withers and a sloping croup, a heavy mane falling to one side, a shaped head with a soft muzzle, nostrils and eyes under the brow, ears that turn and flick, and a tail that swings in three lengths. The saddle has a tartan cloth, flaps and stirrup irons.
- **Eleven coats:** dun, bay, dappled grey, chestnut, black, palomino, cream, silver dapple, blue roan, piebald and skewbald, each with its own mane and legs. About half have a star, a blaze, white socks, or a blaze and socks.
- **Garron armour:** leather, cobalt and astral barding, crafted in a garron's shape. It turns aside a quarter, nearly half or two thirds of every blow. Sneak and use your garron with an empty hand to take the armour or the saddle off.
- **Skeleton garrons** walk the meadows and moors by night, and **bog garrons** come out of the peat bogs by night or in the rain. Both are rare. Most carry a rider, a skeleton swordsman or a drovi, and they hunt you on horseback.
- **Claim one:** bring the rider down, then put a saddle on the steed and it's yours to ride.
- **Two new feats:** Barded and The Bone Rider.
- **Riders sit astride:** monsters on a steed now sit in the saddle with their legs down its flanks, instead of standing inside it.
- **Undead steeds in finer detail:** the skeleton garron has knobbed joints, old iron shoes, tall spines over the withers, ribs that curve out and back in, shoulder blades, hip points, a skull with teeth and a jaw that clacks, embers in its eye sockets, and rags of hide. The bog garron has a rotted flank with its ribs showing, mud and moss on its back, and weed hanging long from its mane.
- **Fixed:** reaching monsters (drovi, dreek) held their arms out behind them, hunched ones leaned backwards, and knees bent the wrong way. They now reach ahead, lean forward and bend at the knee properly. The garron's knees and hocks now bend the right way too.
- Removed Attam.

## Alpha v0.1.201: Leads and Garrons

- **Leads:** craft a Lead from rope coils and a cobalt ingot (makes two). Use it on any creature, passive or hostile (never a boss), and it follows you. Past four blocks the lead pulls it along; much further and the lead snaps.
- **Hitching:** use a fence, wall or timber post while you lead creatures to tie them all there with a knot. Use the post (or the creature) again to take them back, or an empty hand to let one go. Break the post and the knot comes undone.
- **Kept safe:** creatures on a lead or hitched never wander off or despawn. Led creatures come with you through gates; hitched ones wait where you tied them.
- **Highland garrons:** stocky hill ponies with feathered legs and a thick mane, in dun, bay or dappled grey. Herds graze the Highland Meadows, the moors and the Lowlands, sometimes with a foal.
- **Win one over** with apples, oats or wheat. A garron that trusts you stays for good.
- **Saddles and riding:** craft a Saddle from leather and a cobalt ingot. Walk on, sprint to gallop, jump about two blocks, and sneak to get down. The garron takes the falls.
- **Saddlebags:** strap a Storage Chest or a Wooden Barrel on your garron, then sneak-use it to open the bags.
- **Five new feats:** On a Lead, Hitched, A Pony of the Hills, In the Saddle and Packhorse.
- New wiki page: Garrons and Leads.
- Removed Attam.

## Alpha v0.1.200: Feats

- **Feats:** the Highland Compendium's achievements are now called feats. When you earn one, a FEAT EARNED! toast slides in.
- **A new Hearth & Home page** with sixteen feats for the cozy side of life: put the kettle on, a wee cuppa, take a seat, lamplighter, a splash of colour, hung on a chain, what's in a name, snug as a bug (rain on your own roof), after the rain (a rainbow), the dawn chorus, summer glimmers and more.
- Each of those moments is also sent to scripts as an event, so data packs can react to them.
- **Audit:** resource packs in zips now stay open once instead of being opened again on every texture reload.
- 11 new checks.
- Removed Attam.

## Alpha v0.1.199: Marshintine Development Art

- **Marshintine Development Art,** the game's whole look as a resource pack: about 2,000 pictures, each its own PNG and named after what it is (peat.png, alder_log_side.png, iron_lantern.png), including all the art the game paints for itself.
- Get it from **art/Marshintine-Development-Art.zip**, or type **/artpack export** in game for a fresh copy of the version you're playing.
- **Resource packs can now replace any block or item picture,** not just the big sheets. Put NAME.png in marshintine/textures/blocks or marshintine/textures/items. Paint at any size (16, 32, 64 or more) and the game fits it. Folders and zips both work, and a later pack wins.
- Packs change pictures in memory only: the game's own art is never touched, so taking a pack out always brings the original back.
- **A new wiki page, Making Art,** to get started: the pack's layout, sizes, the Highland look (palette, light, noise, tiling, biome-tinted leaves), trying a pack in the game, and sending your art in.
- 15 new checks.
- Removed Attam.

## Alpha v0.1.198: Skin Workshop

- **The Skin Workshop** replaces the old wardrobe grid (title screen, Skins). Paint straight onto a turning 3D figure or onto the flat sheet beside it. The pixel under your mouse lights up on both.
- **Tools:** pen, eraser, fill (stays on one face), colour picker, lighten, darken, and a speckle brush for wool, stone and tweed. Keys 1 to 7 pick them.
- **Mirror painting** (M) paints the left and right sides together.
- **Outer layer** on or off (O), and hide the head, body, arms or legs to reach what's behind.
- **Colours:** a colour square with a hue bar, a Highland palette and your recent colours.
- **Undo and redo** (Ctrl+Z, Ctrl+Y), 64 steps. Classic or slim arms, a new blank skin to start from, import a PNG, and save a copy.
- **A web Skin Workshop** with the same tools, for phones and computers, is in docs/skin-workshop. A new sample skin, the Crofter, comes in the skins folder.
- Wiki pictures from the last few versions were missing on GitHub (only JPEGs were copied). They're all there now.
- 23 new checks.
- Removed Attam.

## Alpha v0.1.197: Command Cores and the Full Frame Wheel

- **Command Cores (creative only):** three new blocks that run commands or RBIScript for you.
  - The **Command Core** runs once when Marshdust power reaches it, or once when the world opens.
  - The **Looping Core** runs over and over while powered, every so many ticks.
  - The **Linked Core** runs straight after the core that points into it, so cores make chains. A Linked Core can be set to run only if the one before it worked.
- **A big editor:** up to 32,000 characters, scrolling and wrapping, line numbers, paste and copy, and notes with #. Lines ending in \\ carry on, for really long commands. ~ and @here mean places near the core.
- **RBIScript mode:** a core can run a whole RBIScript program in the same safe sandbox as data packs. It can't reach your files, and an endless loop is stopped, not frozen.
- **/summonitem:** gives items with their own name and any enchantments (up to level 255), or drops them at a place. Great for adventure maps.
- Only a creative player in a realm with cheats on can place, open, change or break a core. Pistons can't move them.
- **The frame wheel now lists everything,** like Minecraft's: render, tick and the wait for the graphics card, and inside them every part of the game, from terrain, particles and animals to hostiles, crops, machines and command cores. Press F3+1 to F3+9 to open a section and F3+0 to go back up. Each row shows milliseconds, its share of the section and its share of the frame.
- The game's font gains the symbols code needs: = " { } [ ] ~ @ # ! ? ; | $ ^ \\.
- 35 new checks.
- Removed Attam.

## Alpha v0.1.196: Field Notes and RBIFlickers Pages

- **RBIFlickers now has four pages:** Visuals, World, Performance and Tools, with tabs along the top. It remembers the page you had open, and it has more settings than before (light halos, water, Little Lives, seasons, sea haar, snow drifts, particles, flicker, void fog, clouds, VSync, smooth lighting).
- **Field Notes, the new F3 screen,** has four pages. Press F3+P to turn the page.
  - **Overview:** where you are and what you're looking at.
  - **World:** clock time and day, weather, season, rainbows, a roof overhead, the creatures around you.
  - **Performance:** frame time and memory graphs, graphics card, chunk stream.
  - **Profiler:** the **frame wheel**, a pie chart of where each frame's time goes.
- The Tools page sets which Field Notes page F3 opens on.
- 12 new checks.
- If your copy has `src/main/java/xyz/etworks/marshintine/BetterF3Overlay.java`, you can delete it: Field Notes replaces it.
- Removed Attam.

## Alpha v0.1.195: Lanterns, Chains and Rose Vines

- **New lanterns** in iron and copper: metal cages with glass panes and a glowing heart. Craft four Cobalt Ingots (or Copper Coins) in a plus round a Rose Torch to make two.
- **Pick the glow:** use a lantern with an empty hand to step through warm and all thirteen torch colours. The light it throws on the room changes colour too.
- **Hang them up:** sneak and use a lantern to hang it from the block above, or stand it back down.
- **Iron and copper chains** to hang lanterns at any height (an ingot or coin, a stick, another ingot or coin makes four). You can walk through them.
- **Highland Rose Vines:** vines have all-new art. Winding stems and ivy-like leaves with gaps where the wall shows through, strands that thin out at their ends, and wild roses on about one vine in four.
- 21 new checks.
- Removed Attam.

## Alpha v0.1.194: Named Wares

- **Resource packs can give items their own pictures** by the name you gave them at the anvil, or whether they're enchanted. Name a sword "Old Morag", and a pack can draw it as Old Morag.
- A rule can match any item of a kind (every pickaxe, say) and use wildcards in names. Pictures can be 16 to 128 pixels square, so packs can be up to 64x and beyond.
- Shows in the inventory, chests and the hotbar. See the Named Wares wiki page for how to make a pack.
- 16 new checks.
- Removed Attam.

## Alpha v0.1.193: Fast Lane I

- **Fast GPU** (Options, RBIFlickers, on by default). On Windows laptops with two graphics cards, the game asks Windows to use the high-performance card for its own Java, from the next start. The button shows which card you're on.
- **Far animals think less often**, about ten times a second when more than 64 blocks away, so busy worlds run smoother. Tamed animals and bosses still run every frame.
- **The log file is written in the background**, so a burst of log lines never makes a frame wait for the disk. Nothing is lost on a crash.
- **Our own names** for the parts of the game that took ideas from other projects. The video options page is now Fast Lane Video Options.
- 17 new checks.
- Removed Attam.

## Alpha v0.1.192: Grassy Braes, Bushy Leaves

- **Bushy leaves.** The outside of every tree now has soft crossed sprigs of leaves poking past the block edges, each turned and shaded a little differently, so trees look full instead of boxy. Blossom stays pink and the woods keep their own colours.
- Switch back to flat leaves in Options, RBIFlickers, Leaves.
- **Better Grass is now called Grassy Braes.** Same setting: grass grows down over a block's side where the grass carries on below.
- 10 new checks.
- Removed Attam.

## Alpha v0.1.191: Cozy IV, Croft Furniture

- **Croft Chair and Milking Stool.** Use one with an empty hand to sit down; sneak to get up.
- **Croft Table**, **Wall Shelf** (jars, a pot and books on brackets) and **Window Box** (roses and heather).
- **Stone Fireplace.** A fieldstone hearth with a fire in it and a mantel shelf. It lights and warms the room like the Croft Stove, smokes from the top, and heats a pot or kettle stood on it.
- **Bunting**, little cloth flags strung along the top of a block, and the **Braided Rug**, a round rag rug you walk over.
- Every piece turns to face you when placed. 28 new checks.
- Removed Attam.

## Alpha v0.1.190: Cozy III, Rain on the Roof

- **Rain on the roof.** Shelter under a roof in the rain and you hear it patter on the slates and boards over your head, with drips falling from the eaves. The nearer the roof, the louder.
- **Crickets and frogs.** On warm, clear nights from spring to autumn, crickets chirp over the moors and woods and frogs croak by the water. Owls still call. Winter nights stay quiet.
- **Rainbows.** When a shower ends while the sun is up, a soft rainbow stands opposite the sun for nearly two minutes, then fades, sitting behind the hills and trees where a real one would.
- 25 new checks.
- Removed Attam.

## Alpha v0.1.189: Cozy II, Little Lives

- **Glimmers.** From dusk through the night, from spring to autumn and never in rain, glimmers rise out of the grass, heather, roses and reeds and drift above them, each blinking warm gold in its own slow rhythm. Summer nights have the most.
- **Flutterbies.** On dry days they flit about the flowers and heather, and now and then settle on a flower with their wings slowly opening and closing. Five colourings: tortoiseshell, chalk white, loch blue, gorse yellow and heather purple.
- **Lamp moths** find your torches, candles, kilns, stoves and campfires at night and circle them.
- **The dawn chorus.** As the sun comes up, songbirds sing far more often, over any open land.
- **Cherry blossom** drops three times as many petals.
- Switch the little lives off in Options, Effects, Little Lives. They're not mobs: nothing to hit or catch, and they never get in your way. 30 new checks.
- Removed Attam.

## Alpha v0.1.188: Cozy I, Warm Little Things

The first of the cozy updates.

- **Copper Kettle.** Craft it from a Stick and three Copper Coins. Fill it from a Loch Water Bucket, put in a sprig and set it over a fire. After a little while it whistles, with four cups ready to pour.
- **Five teas:** Heather, Roseberry, Honey, Apple and Glowbell. Drink them whenever you like, even when you're full, and the cup comes back. Every tea keeps the cold off for four minutes. Honey tea mends a little, apple tea fills you a little more, and Glowbell tea sharpens your eyes in the dark.
- **Teacups:** two Sea Clay, one above the other, make four.
- **Croft Stove.** A cast-iron stove with the fire glowing through its door. It lights and warms the room, smokes from its pipe, and heats a pot or kettle set on its hob.
- **Fires feel alive.** Campfires and stove pipes send up tall, soft smoke that drifts on the breeze. Fires crackle when you're near, and the kettle whistles (both with subtitles).
- **Light halos.** Fires, stoves, torches, candles and kilns now glow softly, more so at night. Switch it in Options, Effects.
- **New picture options, off by default:** Depth of Field (Soft or Strong) and Colour Grade (Warm or Film).
- A pot or kettle set on a campfire sits down into the flames. 67 new checks.
- Removed Attam.

## Alpha v0.1.187: Cave Lakes

- **Flooded caves look natural now** (in new worlds). Their water levels sit lower, so you mostly come on them as still cave lakes with air and rock above, not tunnels drowned to the roof.
- **No more thin walls standing in the water.** Where a flooded stretch ends, the cave is stopped by a ragged plug of rock two to seven blocks thick, like a sump. Flooded stretches are bigger, so you meet those ends less often.
- Worlds made with v0.1.186 keep their caves exactly. 7 new checks.
- Removed Attam.

Maintenance fixes made on 29 December (in v0.1.187's files):
- **Pistons no longer separate blocks from what they hold.** A piston pushed (or a sticky piston pulled) a smokehouse,
  bloomery, drying rack, jar, crock, Cooking Pot, plate, flower pot, barrel, crate, bookshelf, lectern, bee home,
  waystation, frame or bed, but what it held stayed behind at the old place: the moved block stood empty, and the
  next block set in the old place got its contents. Like chests and kilns, these blocks now stay put.
- **A finished rack, pot or jar redraws only itself.** When a piece dried, a pot finished cooking or a jar finished
  pickling after its block had been replaced (by `/setblock`, `/fill`, or a piston until today), its state bits were
  written over the new block's, which could turn one Smooth Stone kind into another or turn a piston head.
- **Rain only stops racks out in the rain.** A rack under a roof, in the Hollow or in the Nexus kept still whenever
  it rained on the Highlands. Now only a rack with open sky above it waits for the rain to pass.
- Tests: MaintenanceTest (keptByPlaceAudit, 9 new checks); V01182DryingRackTest accepts the per-rack rain.

## Alpha v0.1.186: the Caves Overhaul

- **New caves, top to bottom** (in new worlds). Long winding tunnels that swell and pinch and break out on hillsides. Thin noodle passages twisting off everywhere. Caverns tens of blocks across, held up by stone pillars, with ledges and shelves, instead of giant hollow spaces. They're more cave-like at every depth.
- **Flooded caves.** In about a quarter of the country the caves below a local water level are full of water, held in by a skin of rock. Lava pools lie in the floors of the deepest caves.
- **Ravines.** Deep, narrow, winding canyons with jagged ledged walls. Some open to the sky, and some have a stream or a lava river along the bottom.
- **Caves come alive.** Stalactites and stalagmites, glowing lichen on damp roofs and walls, lush moss and toadstools on damp floors, gravel slides in dry caves.
- **The deep tiers are cave country too.** The Hushed Deep is no longer kilometres of empty dark: it's caves among patches of calcite, basalt and granite, lit by lichen, with corundum on the floors. The Undercroft has layered flooded stretches, and the Basalt Deeps' caverns are smaller.
- **Campfire flames are classic animated fire** now: rising, flickering pixel flames on crossed planes over the logs.
- **Crops are denser**: each block holds a full three-by-three stand of plants.
- **A Cooking Pot set on a campfire sits down on its logs**, over the flames, instead of floating a block above.
- Older worlds keep their caves. 23 new checks.
- Removed Attam.

## Alpha v0.1.185: the Highland Larder

- **Four new crops: oats, kail, leeks and Glowbells.** In the world each is a small 3D plant. Wild oats, kail seeds and leeks turn up when you cut heather fern, and Glowbell Bulbs come away with glowing cave lichen. Kail and leeks shrug off the winter. Pick kail and Glowbells by hand and they grow on. Glowbells need no light at all and do best out of the sun, and ripe ones glow.
- **The Cooking Pot.** Set it on a campfire, magma, lava or a lit kiln, put in up to six ingredients, and it simmers them into two or three helpings. It makes twelve dishes: Kail Broth, Cock-a-Leekie, Neep Bree, Tattie Soup, Skirlie, Glowbell Broth, Kail Brose, Haggis (with neeps and tatties), porridge, and the Stew Pot's Cullen Skink, Stovies and Scotch Broth. Broths are ladled out with a Bowl, and you get the bowl back when you've eaten.
- **On the workbench:** Oatcakes, Glowbell Tart, and Cranachan from oats, berries and honey. Glowbell dishes sharpen your eyes in the dark for a while.
- **Food you can set down.** Sneak and use a dish, pie, loaf or roast on a table to set it there. Use it to eat it where it sits, or sneak to pick it back up. Earthenware Plates can be set out first.
- **Pickled kail, leeks, Glowbells, haggis and oatcakes.**
- **A proper campfire:** a ring of stones, glowing embers, crossed logs and flames built up in layers, instead of a slab on fire.
- 73 new checks.
- Removed Attam.

## Alpha v0.1.184: the Controller Overhaul

- **A Controller page in the options** (Controls → Controller…). It holds the layout, look speed with a separate up-and-down speed, a round dead zone, an aim curve (Linear, Smooth or Precise), invert look for the pad alone, menu pointer speed, and button prompts on or off.
- **Rebind every button.** Click an action, then press its button. If another action had that button, the two swap, so no button ever does two things. You can also pick a ready-made layout: **Classic**, **Southpaw** (sticks swapped) or **Bumpers** (attack and use on the bumpers, the hotbar on the triggers).
- **Your pad's own button names.** Xbox, PlayStation and Switch Pro controllers are told apart, so the options and prompts say A, Cross or B for the same button, in the right colours.
- **Analog walking.** Tilt the stick a little to creep. The keyboard still takes over whenever a key is held.
- **Button prompts** beside the hotbar and in the corner, which follow your layout and binds.
- **Better menus with a pad.** The D-pad steps the pointer one slot at a time, and chat says when a controller connects or leaves.
- 52 new checks.
- Removed Attam.

## Alpha v0.1.183: Weaving at the Loom

- **The Loom weaves tartan.** Its new TARTAN page shows every sett as a swatch of the cloth itself. Put two wool of any colour and a dye in the Loom, pick a sett, and take four tartan off it. That's cheaper than the workbench, and it doesn't need the sett's own colours.
- **Six new tartans you can only weave at the Loom**: Misty Veil, Hollow Cathedral, Sea Shale, Gorse, Bluebell Wood and Storm Sentinel. Each is an original sett woven thread by thread in a 2/2 twill, and each has its own carpet.
- 37 new checks.
- Removed Attam.

## Alpha v0.1.182: The Drying Rack

- **The Drying Rack**: a squared timber frame on braced feet, with four dowels and twine. Hang raw meat, fish, hides or Monster Flesh on it and they dry in the open air. It doesn't dry in the rain. Every piece shows on the rack, and you take pieces down by hand.
- **Jerky**: beef, mutton, venison and poultry jerky. Salmon dries to **dried salmon**, and every other fish to **stockfish**. They're light and keep you full for a long while.
- **Raw Hide** now drops from coos and red deer. Dry it on the rack to make **leather**.
- **Monster Flesh** drops from the flesh-and-blood monsters: Drovi, Dreeks, Draggs, crag spiders, and lost, pale and gaunt miners. Eating it raw will very likely poison you. Dry it into **Monster Jerky** and it only sometimes disagrees with you.
- The new foods can all be pickled too.
- 37 new checks.
- Removed Attam.

## Alpha v0.1.181: Bottles, Jars and the Press

- **Sea Shale**: a dark, layered stone in patches along the shore (in new realms). It sometimes gives **Sea Salt** when you break it, and a kiln fires it to **Sea Shale Glass**, sea-green and full of small bubbles.
- **The Press**: a timber frame with an iron screw. Use it with an empty hand to switch between bottles and jars, then use it with Clear Glass, Sea Shale Glass or Clay to press **glass bottles**, **glass jars**, **sea shale bottles and jars**, **clay bottles** and **crocks**. A kiln turns clay ones into salt-glazed **stoneware bottles** and **pickling crocks**.
- **Every bottle, jar and crock can be set down** as a little 3D model, so you can line them up on shelves. The bottles are ready for the potions, drinks and spirits that come with brewing.
- **Pickling**: put Sea Salt in a jar or crock you've set down to make brine, then add up to eight of one food. It pickles after a few minutes, and you take the pickles out by hand. A glass jar shows what's inside.
- **Every food in the game now has a pickled kind** (apart from sugar): 66 in all, from pickled neeps, eggs and herring to pickled salmon, roasts and berries. Pickled food fills you a little more and keeps you full for longer.
- 54 new checks.
- Removed Attam.

## Alpha v0.1.180: Pottery and Flower Pots

- **Shape clay at the workbench** into an unfired **pot**, **jug**, **urn** or **flower pot**. Each one is a small 3D model you can set down, and a jug turns its spout away from you. **Fire it in a kiln** to make terracotta.
- **Eight glazes**: Celadon, Cobalt, Oxblood, Honey, Tenmoku, Ash White, Heather and Sea Green. Put a terracotta piece and a dye side by side to glaze it. The glazes are glossy and pool darker toward the foot. Celadon and ash white are finely crazed, and tenmoku breaks to rust where it runs thin.
- **Carving**: make a **Potter's Knife** from flint over a stick, then use it on an unfired pot or urn you've set down. Each use carves the next of five original designs: knotwork, spirals, a Pictish-style beast, a stag and a salmon. Fire the piece to keep its carving.
- **Flower pots**: plant any flower, sapling, fern, bush or toadstool in a fired or glazed flower pot, including the new pine, rowan and alder saplings. Use the pot with an empty hand to take the plant back out. Breaking a flower pot gives you its plant too.
- **Room for much more**: the game's own items and blocks can now use ids up to 16383. Mod items start at 16384, and realms renumber any older mod items by name when they open.
- **Fixed:** the World of Colour carpets were filed in a creative category that didn't exist.
- 47 new checks.
- Removed Attam.

## Alpha v0.1.179: World of Colour

- **Wool in sixteen colours**: Heather Wool and any dye make the wool nearest that dye's colour. There are more than forty dyes, and every one of them now has a use on wool.
- **Four natural fleeces**, the undyed colours of the old island sheep: **Cream** (wool and a bone), **Fawn** (wool and wheat), **Moorit** brown (wool and peat) and **Hebridean Grey** (wool and slate).
- **A dye used on placed wool or a carpet dyes it** where it stands.
- **Carpets**: two wool side by side make three. A carpet lies a sixteenth of a block thick.
- **Six original tartans**: Marshintine, Old Valley Hunting, Heather Dress, Lopan Isles, Peat Moss and Rowan. Each is woven thread by thread in a real 2/2 twill, so the colours mix where the threads cross. Four wool of a tartan's colours in a square make four, and tartan makes carpets too. For now you craft tartan at the workbench; weaving it at the Loom is still to come.
- **Harling**: the rough-cast lime render on Highland houses, with its pebbles standing out of the lime. Calcite and Gravisand over two gravel make four White Harling.
- **Paint Pots** of limewash in six colours: White, Ochre, Castle Pink, Duck-Egg, Sage and Heather. Make one from a bowl, calcite and a dye, then use it on harling to wash it. A pot lasts 24 walls, then you get the bowl back.
- **Better leaves and bark for the Highland woods**:
  - The bark is redrawn with deep furrows and raised plates. Pine bark flakes orange, rowan bark is smooth with pale pores, and alder bark is finely furrowed.
  - Leaves are drawn in two layers, front and back, with each leaf shaded on its own and gaps of sky through the crown.
- Everything is painted at full 64 px detail.
- 42 new checks.
- Removed Attam.

## Alpha v0.1.178: Highland Woods

- **Three native Highland trees**, each with its own log, planks, leaves and sapling:
  - **Scots Pine**: tall and bare-trunked, with a flat, ragged crown of blue-green needles high up and bark that flakes orange. The old pinewoods are mostly pine now.
  - **Rowan**: a small, silvery-barked tree with feathery leaves hung with scarlet berries, in the glens, glades, meadows and crags.
  - **Alder**: a waterside tree by the burns and lochs, in bogs and tanglewood, whose cut wood is orange.
- **Logs lie along the face you place them on**, showing their cut end. One log makes four planks, and the new planks and logs work anywhere Timber Planks and Timber Logs do: sticks, workbenches, chests, the Smokehouse, charcoal.
- **Leaves keep their own colours** and drop their own saplings. Rowan leaves also drop **Rowan Berries**, and shears keep the leaves themselves. **Saplings** grow into their own tree.
- **Stonecrust Logs**: old pines fallen so long ago that stone and lichen have grown over them, lying in the ancient woods. You can also craft one from a Scots Pine Log and Mossy Cobblestone.
- The new trees and stonecrust logs grow in realms made from this version on. **Older realms keep their land**, and you can still plant the saplings there.
- **The Smokehouse and the Bloomery are now 3D models**, like the kiln:
  - The smokehouse is a timber shed on a stone footing, with eaves, a stepped roof with a smoke vent and a strapped hatch.
  - The bloomery is a tapering clay shaft on a ring of fieldstones, with a tuyere pipe and a tapping arch that glow while it burns.
  - Both turn their front to you when placed.
- **Their textures and item pictures are repainted at full detail** (64 px, the same as the game's own textures), as are all the new woods.
- **Fixed:** the Smokehouse was listed as needing a pickaxe; it's an axe job.
- 57 new checks.
- Removed Attam.

## Alpha v0.1.177: Smokehouse and Bloomery

- **The Smokehouse.** A slatted shed of tarred timber (eight planks round a peat). Hang up to 16 pieces of one kind of raw meat or fish in it, keep it smouldering with peat, charcoal or wood, and a minute later they come out smoked. Smoke streams from its roof and seeps out between its boards while it works.
- **Smoked food keeps you full far longer than a roast:** Smoked Mutton, Beef, Venison, Poultry and Salmon, and Smoked Fish for everything else you can catch. Herring comes out as Kippers and Voidling Eel as Smoked Eel.
- **Peat is the smoking fuel.** One turf smoulders for four minutes, far longer than charcoal or logs, and fuel only burns while something is smoking.
- **The Bloomery.** A squat clay furnace (eight Highland Bricks round a charcoal) for winning iron from the bogs. Feed it Bog Iron and charcoal, and every four lumps make an Iron Bloom. Flame and sparks leap from its throat while it works.
- **Bog Iron** turns up in one turf of peat in five.
- **A Rose Kiln reheats an Iron Bloom into a Cobalt Ingot,** so you can win iron-tier metal from the bogs without going deep.
- Neither workshop has a screen. Use one with what it wants in hand to load it, and with anything else to take out what's ready or see how it's getting on. Both keep working while you're away, as long as their land is loaded, and spill what they hold when broken.
- Raw meat used on a smokehouse goes into the smokehouse, not your mouth.
- 67 new checks.
- Removed Attam.

## Alpha v0.1.176: Streaming Chunks

- **Realms open faster and stay light.** A realm no longer reads every chunk you've ever saved when it opens. Each saved chunk is read from its region file the moment you come near it.
- **Far builds are saved and let go.** Chunks well beyond your render distance are written to disk and dropped from memory, even ones you've built on, and they come back exactly as you left them when you return. Memory now follows what is around you, not everything you've ever built.
- **Nothing in between is lost.** A chunk you come back to before its save has finished is taken from the copy waiting to be written. If a region can't be written (a sync tool or antivirus holding the file), its chunks stay in memory, and every save tries again until it succeeds.
- **Chunk loaders still hold their chunks**, and farms within 160 blocks keep growing: the game always keeps at least 11 chunks around you.
- **Water wakes up** in chunks read back from disk, just as it did when a whole realm opened.
- **Servers** now let go of far chunks you've built on as well, not only untouched ones, beyond `view_distance` from every player.
- F3 shows how many chunks have been read back (**IN**) and let go (**OUT**).
- 44 new checks.
- Removed Attam.

## Alpha v0.1.175: The Taller World

- **The world is now 16,384 blocks tall**, from Y -8196 to 8187: four times as tall as before. There's room to build, fly and dig higher than ever.
- **Three new tiers below the Ember Abyss**, in realms made from this version on:
  - **The Crystal Halls** (-2300 to -3600): tall halls in basalt and calcite. The walls are skinned with budding corundum and the floors grown with corundum clusters.
  - **The Hushed Deep** (-3600 to -5800): the greatest voids under the world, held up by slate pillars with faint ember seams. Very little ore and no water.
  - **The Root Fire** (-5800 to -8180): obsidian and basalt over seas of magma, with ember garnets. The void fog closes in from -7600.
  - Bedrock now lies at -8180.
- **Your existing realms are safe.** They keep their bedrock at -2300 and their deep strata exactly as they were, and gain all the open air above. Nothing is converted.
- Below Y -100 the F3 screen names the stratum you're in instead of the biome.
- **Fixed:** the sun and stars showed through the unloaded rock above you deep underground.
- **Fixed:** the far-off land was slow to read a chunk with empty columns.
- **Co-op:** players need the same version to play together (protocol 4).

### For developers

- **Height constants:** `MIN_Y` = -8196 and `MAX_Y` = 8188, with 1,024 sections. The section grid is unchanged, so every saved section keeps its place.
- **Floors:** `InfiniteChunkWorld.floorY(settings)` gives a realm's floor: -2300, or -8180 from generation version 173.
- **Meshing:** a chunk column with a long empty gap is now meshed as separate bands (`Snapshot.below`). Before this, a player 7,000 blocks down made every chunk's mesh window span all the way to the surface, which ran a 3 GB heap out of memory. I caught it while rendering this release.
- **Position keys:** the keys for flowing water, falling blocks, Marshdust, farms, chest lids, chunk loaders, leaf decay, altar books and LAN updates now hold 14 bits of Y. The full test suite caught that they wrapped at the new heights.
- **Older realms keep their shapes:** the Hollow's Void Strands still end at 2043, and mountains are still capped at 2036.
- **Tests:** V01175TallerWorldTest runs 28 checks, including a byte-for-byte check that older realms' deep strata generate exactly as before.
- Removed Attam.

## Alpha v0.1.174: XLI Regions and the Realm Layout

- **Tidier realm folders.** Each realm now keeps its parts apart:
  - `realm.rbinbt`, `gamerules.rbis`, `blocks.palette`
  - `datapacks/`
  - `players/` (one file per player, plus their Compendium)
  - `worlds/`, with a folder each for the Highlands, the Misty Veil, the Hollow, the Sky and the Nexus
  - `data/`, for everything else the realm remembers: time, chests, maps, books, carved blocks, kilns, hives, beds, banners, waystations, airships and more
  - `backups/`
- **Your realms move over by themselves.** The first time you open an older realm, the whole realm is copied to its `backups/` folder first, then every file is moved to its new place and every region converted. Chat tells you it happened. If the copy can't be made, nothing is touched. This works for co-op copies and the server too.
- **New region files, `.rbiregionxli`:**
  - **Every chunk has its own checksum.** A damaged chunk is skipped and reported, and the rest of its region still loads. Before, one bad byte lost all 1,024 chunks of the region.
  - **Saving writes only what changed.** A region whose chunks haven't changed isn't written at all, and unchanged chunks are copied across as they are.
  - **Blocks are stored by their own ids**, including Basalt and the other blocks that got their own numbers in v0.1.173.
  - **An index says where each chunk is**, ready for chunks streaming in and out later.

### For developers

- **New classes:** `MarshintineRegionXli` holds the region format. `MarshintineRealmLayout` holds the paths (`world`, `regions`, `data`, `dataDir`, `players`, `label`) and does the upgrade.
- **When the upgrade runs:** whenever anything opens a realm (`initRealm`, the dedicated server), before anything reads it.
- **Saving guard:** an old realm is never saved over before it has moved.
- **Plugins:** the server's backup zip leaves out the realm's own `backups/` folder.
- **Tests:** V01174RealmLayoutTest runs 33 checks. I also converted a real realm made by v0.1.173: 19 chunks, every block and state the same.
- Removed Attam.

Maintenance fixes made on 28 December (in v0.1.174's files):
- **A region the game can't read is never saved over.** When a region file couldn't be read at save time, the save
  wrote a fresh file holding only the chunks changed this session, and every other chunk in those 32 x 32 chunks was
  lost. That could happen when a sync tool such as OneDrive or an antivirus held the file for a moment, when the
  realm had been opened in a newer version, or when the file was damaged. Now a locked file is left alone and saved
  at the next autosave, a newer version's file is never written over, and a damaged file is kept beside it as
  `.damaged` before a new one is written. One region that can't be saved no longer stops the others.
- **The layout move keeps every copy.** If a file was moved onto a name that was already taken, it went to `.old`,
  replacing any `.old` already there. It now takes the next free name (`.old2`, `.old3` ...).
- **CI is green again.** XlaTest still looked for `player.dat` loose in the realm folder; since v0.1.174 a new realm
  keeps it in `data/`, so the check now looks there.
- Tests: MaintenanceTest (regionSaveAudit, 8 new checks); XlaTest updated.

## Alpha v0.1.173: The Great Unstating

- **Every block now has a number of its own.** Before the Flattening, 171 blocks were squeezed into the states of other blocks: Basalt was "Smooth Stone, state 3", every coloured torch was a Rose Torch in disguise. Now each has its own id, and it's simply the id of its item: Basalt is 349, the Wooden Barrel 345, the Gold Torch 756.
  - `/setblock ~ ~ ~ 349` and `/setblock ~ ~ ~ basalt` both place Basalt.
  - `/blockat` shows both numbers: `BASALT (349, STORED AS 25:3)`.
  - `/fill ... replace carved_pumpkin` takes every way a pumpkin faces, and `replace smooth_stone` no longer catches Basalt.
  - A block's own state goes in brackets: `carved_pumpkin[1]`.
  - The F3 screen names the block you're looking at properly, with the name commands use. It used to say Smooth Stone for Basalt, and showed the glass a new block was stored as.
- **Fixed:** a data-pack structure naming a block like `marshintine:basalt` placed plain Smooth Stone. It now places the real block.
- **Fixed:** `game.set_block(x, y, z, "basalt")` in RBIScript refused these blocks. It works now, and `game.get_block` answers with the block's own id, so you can compare it with `game.id("basalt")`.
- Your worlds don't change. These blocks are still saved the same way, so nothing is converted and everything they do still works. The new region files in v0.1.174 will store the new ids directly, in the same one-time upgrade that tidies realm folders.

### For developers

- **New class:** `MarshintineUnstated` holds the table: `all`, `get`, `idOf(host, state)`, `identity`, `resolve`.
  - A block owns its host's states from its own state up to the next block's.
  - State 0 is always the host itself.
- **World:** `InfiniteChunkWorld.identityIfLoaded` gives a cell's own id. `setBlock`, `setBlockId` and `Chunk.set(int)` store an unstated id as its host and state.
- **Plugins:** `ServerContext.getBlock` and the server's `get_block` now return a block's own id.
- **No more states:** no block will be added as a state again.
- **Tests:** V01173UnstatingTest runs 30 checks.
- Removed Attam.

## Alpha v0.1.172: Glassworks II

- **Copper for building.** Each copper block comes in four stages: Copper, Tarnished, Weathered and Verdigris.
  - Copper moves on a stage about every two in-game days, unless you wax it. Beeswax keeps it as it is; an axe takes the wax off, or scrapes it back a stage.
  - **Block of Copper:** four Copper Coins make one, and it breaks back into four.
  - **Cut Copper:** four Blocks of Copper make four.
  - **Copper Glass and panes:** eight Clear Glass round a Copper Coin make eight. It's amber glass with copper threads, and it ages with the copper to verdigris teal.
  - **Copper Door and Trapdoor:** they open by hand or by a Marshdust signal. A door weathers as one, both halves together, and keeps the way it hangs.
- **Glass doors and trapdoors:**
  - Timber Glass Door and Leaded Glass Door, which open by hand.
  - Iron Glass Door, which only a Marshdust signal opens.
  - Timber and Iron Glass Trapdoors.
- **More bars:**
  - Rose-Gold, Heartsteel and Voidsilver bars, six of the metal for 16.
  - Rusted Iron Bars: Wrought Iron Bars and Rose Dust.
- **Stairs, slabs and every shape of the new blocks.** The Mason's Bench now takes every glass, copper and stonework block and cuts it into any of its fifteen shapes: glass stairs, cut copper slabs, ashlar walls and more.
  - Glass shapes stay see-through.
  - Shapes keep the copper stage they were cut at.
- Chests hold a few more Copper Coins, until the Copper update brings ore.

### For developers

- **New blocks:** `MarshintineGlassworks2` adds 57 flattened blocks with ids 853..909.
- **Weathering:** weathering chains in `MarshintineGlassworks` cover any copper family.
- **Doors and trapdoors:** flattened doors and trapdoors stand on the Heavy Slate Door and the Trapdoor, with a hand-open flag.
- **Mason's Bench:** shaped items can hold a flattened material (tag bit 0x40000000, with the id in the low 16 bits).
- **Tests:** V01172GlassworksTwoTest runs 25 checks.
- Removed Attam.

## Alpha v0.1.171: Glassworks

- **Six new kinds of glass**, each worked from the game's own glass texture:
  - **Rippled** (two Clear Glass stacked)
  - **Frosted** (glass and Gravisand)
  - **Crown**, with a bullseye knot (five glass in an X)
  - **Diamond-Leaded** (four glass round a Cobalt Ingot)
  - **Reinforced**, with wire cast through it (eight glass round an Iron Grate)
  - **Old**, green and full of bubbles (glass and Charcoal)
- **Sixteen tinted glasses:** eight Clear Glass round *any* dye make eight. Each of the 50 dyes picks the nearest tint: Bone White, Mist Grey, Slate Grey, Peat Black, Bog Brown, Rowan Red, Amber, Gorse Yellow, Bracken Green, Pine Green, Loch Teal, Sky Blue, Lapis Blue, Heather Purple, Thistle Magenta or Bell Pink.
- **Panes and slabs of every glass:**
  - Six of a glass in two rows make 16 panes, which join their neighbours.
  - Three in a row make 6 slabs, for skylights and floors you can see through.
  - All of them dig by hand, sound like glass and drop themselves.
- **Bars:**
  - **Wrought Iron Bars:** six Cobalt Ingots make 16.
  - **Copper Bars:** six Copper Coins make 16. Copper weathers about every two in-game days: Copper, Tarnished, Weathered, then Verdigris. Beeswax keeps it as it is; an axe takes the wax off, or scrapes it back a stage.
- Two different glasses side by side now show the edge between them; two of the same kind still join seamlessly.
- **Fixes after the Flattening:**
  - Structures that use the new blocks no longer stamp timber logs instead.
  - The Mason's and Joiner's Benches no longer take the new blocks as the wrong material.
  - A data pack can't make a new block an ore by mistake.
  - Scripts can place and read the new blocks, and item ids that aren't blocks no longer count as blocks.
- New wiki page: *Glassworks*.

### For developers

- **Glass, panes, slabs and bars:** `MarshintineGlassworks` adds 75 flattened blocks with ids 778..852.
- **Block shapes:** a flattened block can now be a cube, pane, slab or bars, can be see-through, and can dig and sound like a different block from its carrier.
- **Atlases:** the atlases in memory are 64 rows tall, so items go up to 1096.
- **Tests:** V01171GlassworksTest runs 31 checks.
- Removed Attam.

## Alpha v0.1.170: The Flattening

- **Room for new blocks.** A block id used to be one byte, and every byte had been taken since v0.1.13. Chunks now keep a second, 16-bit layer, so blocks can have ids up to 65,535.
  - From now on, new blocks are real blocks with ids of their own, not hidden states of old ones.
  - Every block you already have keeps its id, its look and its save data. Nothing in your realms changes.
- **Every block has a name.**
  - Blocks are named after their items, e.g. `marshintine:smooth_stone` or `marshintine:drystane`.
  - A state with its own item goes by that item's name (`marshintine:wooden_barrel`). Any other state takes brackets (`marshintine:timber_stairs[129]`).
  - Plain numbers still work everywhere.
- **New commands:**
  - `/setblock x y z block` puts one block, e.g. `/setblock ~ ~-1 ~ marshintine:drystane`.
  - `/fill x1 y1 z1 x2 y2 z2 block [replace other]` fills a box of up to 32,768 blocks.
  - `/blockat x y z` says what stands at a spot.
  - `~` means where you stand. `/setblock` and `/fill` count as cheats, so Single Life locks them.
- **Each realm keeps a block palette** (`blocks.palette`): every block's id and name.
  - If an id ever has to change, the realm's regions are backed up first, then converted, so blocks are never scrambled.
  - A block from a newer version keeps its id and shows as plain stone until you open the realm in a version that knows it.
- **Highland stonework**, the first new blocks:
  - **Drystane:** slate and gravel, crossed.
  - **Drystane Coping:** three Drystane in a row.
  - **Mossy Drystane:** Drystane and Lush Cave Moss.
  - **Granite Setts:** four Granite.
  - **Whinstone Ashlar:** Basalt and slate, crossed.
  - **Sandstone Ashlar:** four Sandstone.
- **Compatibility:**
  - Co-op moved to protocol 3, so host and guests need to be on the same version.
  - A realm that holds the new blocks won't open in an older version, which refuses it rather than showing the wrong blocks.
- **Fix:** blocks next to clear glass no longer vanish. Their faces touching the glass were hidden as if the glass were stone, so you could see straight through into the void.
- **Fix:** the same went for leaves. Through the gaps in a leaf block you could see past the ground under it into the void. Blocks beside leaves now keep their faces, and the **Smart Leaves** option works: on, it hides the faces between two leaf blocks; off, it draws every leaf face.
- New wiki page: *Blocks, Names and Ids*.

### For developers

- **Storage:** `Chunk.ext` (the 16-bit layer) with `InfiniteChunkWorld.setBlockId` and `getBlockId`. A flattened block keeps its carrier (a legacy block that behaves the same) in the byte, so code that only reads bytes still sees a sensible block.
- **New classes:** `MarshintineFlatBlocks`, `MarshintineBlockNames`, `MarshintineBlockPalette`, `MarshintineBlockCommands`.
- **Saves:** region palettes now save full ids. The file format is unchanged.
- **Tests:** V01170FlatteningTest runs 63 checks.
- Removed Attam.

## Alpha v0.1.169: Single Life

- **Single Life (permadeath).** Choose **GAME MODE: SINGLE LIFE** when you make a realm. You get one life.
  - The difficulty is Hard, cheats are off, and the rules can't be changed.
  - When you fall, your things go into a death cairn and a screen says *The Highlands remember you*, with how you fell and how many days you lasted.
- **Explorer mode.** After a Single Life ends, you wander on as an Explorer.
  - You fly and nothing can hurt you, but you can't change anything and you carry nothing.
  - Unlike a spectator you stay solid, so you can't fly through rock into caves you never found.
  - The realm list marks the realm *Single Life: ended on day n*, and it opens in Explorer mode from then on.
- **21 more game rules**, all on the Game Rules screen (now two pages):
  - **World:** day speed, thunderstorms, seasons, leaf decay, crop growth, falling sand and gravel, flowing water and lava.
  - **Creatures:** wildlife, ambient creatures, infernal champions, void rifts, the Sky's battle towers, how many creatures roam near you.
  - **Survival:** hunger rate, fall damage percentage, keep experience, tool wear.
  - **Items:** item pickup, how long dropped items last.
  - **Death and cheats:** death coordinates, and a cheats switch that locks `/give`, `/time`, `/gamemode` and the like.
- The wiki page now covers Single Life, Explorer mode and every game rule.

### For developers

- **Single Life:** `MarshintineSingleLife`.
- **Explorer mode:** `MarshintineSpectator.EXPLORER` (game mode 4).
- **Single Life state:** stored as game rules (`singleLife`, `singleLifeEnded`, `singleLifeDay`).
- **Tests:** V01169SingleLifeTest runs 21 checks.
- Removed Attam.

## Alpha v0.1.168: Rules and Packs

- **Data packs for every world.** Change a world's data without any code.
  - **What they can change:** loot tables and loot injections, Rose Kiln recipes, blocks and items, biomes, structures, creatures, quests, the starter kit and the default game rules.
  - **Formats:** write them in RBIScript (`.rbis`) or plain JSON (`.rbijson`). A pack is a folder, a `.rbipack` zip, or a single file.
  - **Adding them:** press **DATA PACKS...** on the Create Realm screen to open a folder, then drop packs in. Later, use the realm's `datapacks/` folder.
  - **Safe loading:** packs load after the game's data and mods. A pack with a mistake is reported (file and line) and skipped. Outdated packs and packs listed in `disabled.txt` are skipped too. Leaving a world unloads its packs.
- **Game rules in single player.**
  - Press **GAME RULES...** when making a realm, or from the game menu at any time, or type `/gamerule`.
  - The rules: keep inventory, daylight cycle, weather cycle, creatures appearing, fall, drowning and fire damage, natural regeneration, hunger, creature loot, death messages, starter kit and bonus box.
- **What you start with:** the starter kit, a bonus box by the spawn, both, or nothing.
- **Death cairns.** With keep inventory off, your things don't scatter and vanish when you die.
  - They go into chests built where you fell, and the chat tells you where.
  - Your armour and pack go in too. Baubles stay with you.
  - Realms made before this version keep their things on death, as they always did.
- **Fix:** typing `stop` at a server console could end the program while it was still saving, so a realm's last save could be cut short. The server now waits for its shutdown to finish.
- **A new wiki page:** Data Packs, Game Rules and the Death Cairn. It covers how packs are made, every kind of content a pack can contain, and a first-pack tutorial.

### For developers

- **New classes:** `MarshintineDataPacks` (pack loading, the JSON reader and the `.rbijson` to RBIScript conversion) and `MarshintineDeathCairn`.
- **Game rules:** `MarshintineGameRules` gained `current`, `pending`, `forRealm` and `applyToGame`.
- **Menus:** the new `BetaMenuSystem.Screen.GAME_RULES`.
- **Loading:** `MarshintineRbisHost.files` adds pack files after mods. `MarshintineWorldLifecycle.openRulesAndPacks` loads them when a realm opens.
- **Tests:** V01168RulesPacksTest runs 37 checks.
- Removed Attam.

## Alpha v0.1.167: The Server

The dedicated server grows up: plugins, game rules, operators, automatic updates and a setup tool for every system.

- **Plugins.** Servers now run plugins written three ways, all through one plugin API, **MarshServerApi**:
  - **Jar plugins** (`plugins/*.jar`), for Java developers.
  - **RBIScript plugins** (`plugins/scripts/*.rbis`), sandboxed.
  - **RbiJS plugins** (`plugins/scripts/*.js`): JavaScript on our own RbiJS layer (GraalJS), sandboxed. RbiJS is an optional server module, so the game stays small.
  - Every plugin gets its own settings file, `plugins/config/<name>/config.rbis`, written with defaults the first time it runs. Change settings with `config <plugin> <key> <value>` and apply them with `plugin reload <name>`.
  - Plugins can add commands (players type them in chat), listen for joins, chat, block changes and more, cancel chat lines and block changes, and run timed tasks.
  - Example plugins ship in `plugin-examples/`.
- **Outdated plugins are switched off.** After an update, plugins made for an older game, or for a newer server, don't load. `plugins/disabled.txt` says why.
- **Game rules** for each realm in `gamerules.rbis`, set with `/gamerule`. There are 24: keepInventory, daylight and weather cycles, mob spawning, PvP, fall damage, spawn radius, tick speed and more.
- **Operators.** `op` and `deop` choose who can run server commands in game. The whitelist now takes UUIDs as well as names.
- **Updates.**
  - The server checks for a new version at start-up and once a day. It tells the console and operators, or downloads the update by itself if you choose.
  - `update` downloads it by hand, and `restart` finishes it. Settings, realms and plugins are never touched.
- **Automatic port forwarding.**
  - The server asks your router to open its port (UPnP) and shows the address friends outside your network can join with.
  - If the router can't (UPnP off, or an address your provider shares between homes), the console says what to do instead.
  - `upnp: false` switches it off.
- **Flood protection.**
  - Limits on new connections and players per address, and on how fast any connection may send.
  - Repeat offenders are banned for a while. `guard` shows what it did; `ipban` and `ipunban` ban by hand.
  - It can't stop a flood that fills your internet line, so the guide explains the options for that.
- **`restart`** saves, stops and starts the server again.
- **More settings:** server name, spawn protection, idle kick, a chat cooldown against spam, longest chat line, release or nightly updates.
- **A detailed Server guide** on the site:
  - Where to host, installing Java and the first start.
  - Port forwarding step by step, finding your public IP, CGNAT and fixed addresses, firewalls.
  - Keeping the server running, looking after it, and protection.
  - Your first RBIScript, JavaScript and Java plugin, and a troubleshooting checklist.
- **More start options:** `--help`, `--safe-mode` (start without plugins) and `--pid-file`. The console is now also saved to `logs/latest.log`.
- **Setup tools.** The new **Server and Tools** page on the game's site has setup tools for every system:
  - **Windows:** a window that asks everything and can install Java.
  - **Linux and BSD:** dialog windows on a desktop, terminal prompts over SSH.
  - **macOS:** double-click to start.
  - Each tool downloads the newest server, asks a few questions, writes the settings and starts it. Running it again updates the server.

### For developers

- **API:** `xyz.etworks.marshserver.api` (MarshServerApi 1).
- **Plugin system:** `MarshintinePluginManager`, `MarshintineServerScripts` (RBIScript) and `MarshintineRbiJS` (GraalJS, loaded by reflection, so the game doesn't depend on it).
- **Server features:** `MarshintineGameRules`, `MarshintineServerUpdater`, `MarshintinePortForward` (UPnP, no libraries) and `MarshintineFloodGuard`.
- **Hooks:** `MarshintineCoop.Game` gained `allowBlock`, `allowChat` and `playerCommand`. Guests' unknown `/commands` go to the server.
- **Start scripts:** they loop on exit code 3 and apply `updates/next/` before Java starts.
- **Settings flags:** `--write-config`, plus flags for the setup tools.
- **Tests:** V01167ServerTest runs 86 checks, including the start script's restart and update steps, against a fake UPnP router.
- Removed Attam.

## Alpha v0.1.166: Chest Tiers

- **Chest bands.** Upgrade a chest in place without emptying it.
  - **Cobalt Band:** eight Cobalt Ingots round a plank. Makes an oak chest iron-bound, with 54 slots.
  - **Rose-Gold Band:** eight Rose Gold round a plank. Iron-bound to rose-gold, with 81 slots.
  - **Heartsteel Band:** eight Heartsteel round a plank. Rose-gold to heartsteel, with 108 slots.
  - Use a band on the chest it fits. A double chest takes one band for each half, and both halves rise together.
  - Each tier looks the part: iron straps and latch, rose-gold trim, or deep red heartsteel on darker boards.
  - Break a tiered chest and it spills everything and gives back its bands.
- **Bigger screens.** Chests with more than six rows show two pages' worth at a time, with page buttons by the title. A double heartsteel chest holds 216 slots.
- **Chests sound like chests.**
  - The latch clicks and the hinges creak as the lid comes up.
  - It shuts with a wooden thud and the latch catching.
  - A double chest makes one sound, not two.
- **Barrels** now have iron hoops round their staves.

### For developers

- **Chest state:** bits 4 and 5 hold the tier. Each tier adds a 27-slot record keyed `x,y,z#1` to `#3`, so saves, co-op and hoppers are unchanged.
- **`MarshintineChests`:** new `upgrade`, `view`, `pageKey`, `refund`, `recipe` and band pictures.
- **Items:** 769 to 771, the bands.
- **`SoundEngine.playChest`:** the new chest sounds.
- **`MarshintineMeshBuilder.emitBarrelHoops`:** draws the barrel hoops.
- **Tests:** V01166TiersTest runs 20 checks.
- Removed Attam.

## Alpha v0.1.165: Chests in the Round

- **Chests are proper chests now.**
  - Plain oak boards with darker edging at the corners and round the rim, an inset lid and an iron latch. Its front turns to you when you place it.
  - The lid swings open on its hinge while you're looking inside, and falls shut when you close it, with a wooden knock.
  - Open, it's a hollow box whose inside lies in shade, like a real chest.
- **Double chests.**
  - Place two chests side by side facing the same way and they join into one chest: one long body and one long lid, with the boards running on unbroken, no edging where the halves meet, and the latch in the middle.
  - Open either half to see all 54 slots as one six-row screen.
  - Shift-clicking fills one half and then the other.
  - Chests behind or in front of each other never join, and a third chest beside a pair stays single.
  - Break either half and the other goes back to a single chest, keeping what it held.
- **Fixed:**
  - The Rose Kiln's chimney, and the whetstone on the Mason's Bench, showed a scramble of other textures. The kiln now sits neatly inside its block.
  - The ground right round a kiln or chest could show see-through gaps.
  - A cold kiln no longer gives off light: only a burning one does.

### For developers

- **`MarshintineChests`:** a chest's state holds its facing in bits 0 and 1, joined in bit 2 and which half in bit 3. It also handles joining, unjoining, partners, and lids (which the mesher leaves out while raised and draws each frame on their hinge).
- **`MarshintineMeshBuilder.emitChest` / `emitBoxTint2`:** draw the chest model. A box part that pokes out of its block now takes its texture from inside its tile.
- **Chest screen:** `chestPartnerKey` shows a double chest's other half in a panel above.
- **Showcase:** new commands `chestlid x y z` and `chestui x y z`, used with a shot named `..._chestui`.
- **Tests:** V01165ChestsTest runs 20 checks.
- Removed Attam.

## Alpha v0.1.164: Stairs and Fire

- **Stairs that join, like Minecraft's.**
  - Stairs from the Mason's and Joiner's Benches now turn to meet their neighbours.
  - A stair with a crossways stair behind it becomes an outer corner. One with a crossways stair in front becomes an inner corner.
  - Roofs and stairways go round corners by themselves, and neighbours re-shape when you place or break one.
  - Stairs only join others the same way up, and a corner still breaks back into plain stairs.
- **Every Rose Kiln keeps its own fire.**
  - Each kiln now has its own slots, fuel and fire. Before, every kiln in a world shared one set, and it only cooked while its screen was open.
  - It goes on cooking while you're away, as long as its land is loaded.
  - It keeps what it holds when you leave the world, and spills it if broken.
- **Kilns that look like kilns, and flame up.**
  - The Rose Kiln is now a proper kiln: a stone body on a plinth, an arched mouth, a capstone and a chimney. Its mouth turns to you when you place it.
  - While it burns, embers glow and a flame stands in its mouth. It lights the room, licks flame at its mouth and sends smoke up its chimney.
  - When the fire dies, it goes cold and dark.

### For developers

- **`MarshintineKilns`:** one box of slots and fire per kiln, keyed by place, saved in `kilns.txt`.
- **Kiln state:** facing in bits 0 and 1, lit in bit 2. A burning kiln lights the room like a torch at level 13.
- **Joining stairs:** `MarshintineMasonry.joinStair` follows Minecraft's stair rules. Auto stairs carry `AUTO_STAIR` and the way they were laid in their shape code. `MarshintineMasonryPlay.restairAround` re-shapes stairs and their neighbours.
- **Showcase:** new commands `stair x y z facing mat meta flip` and `kilnfire x y z`.
- **Tests:** V01164StairsKilnTest runs 31 checks.
- Removed Attam.

## Alpha v0.1.163: True Shade

- **Carved blocks cast shade.**
  - A roof of carved slabs or stairs now shades the room beneath it, as a roof of whole blocks does.
  - Before, the sun shone straight through carvings.
  - Posts, walls and anything with a gap right through still let light past.
- **Carved blocks are lit face by face.**
  - Each face takes the light from the side it faces, so a slab's underside is as dim as the room below it and its top is in the sun.
  - Before, the whole block took one light, which gave carvings odd, flat shadows.
- **Soft corners.**
  - Where a stair's step meets its riser, or a carving meets the wall behind it, the corner falls into soft shade like the rest of the world.
  - This works across neighbouring blocks and their carvings too.

### For developers

- **`MarshintineMasonry.Carve.shades()`:** true when every column of the carving holds a part. Such a carving counts as the sky's top for its column. The sky light reaches it but does not pass through.
- **`MarshintineMeshBuilder.emitCarved`:** lights each face from the cell it faces, and gives every corner ambient occlusion through `carveAo` and `partFilled`.
- **Showcase:** `clean` hides the HUD, titles, chat and toasts for beauty shots. `anchor x z` makes heights written `a<N>` count from the ground there. `fill x0 y0 z0 x1 y1 z1 id` fills a box of blocks.
- **Tests:** V01163ShadeTest runs 8 checks on a meshed chunk.
- Removed Attam.

## Alpha v0.1.162: Hammer and Names

- **Mason's Hammer** (two Cobalt Ingots over a stick).
  - Strike a block of stone or wood and it knocks off **exactly the part you aim at**, no more.
  - On a whole block it works in eighths; on a carving it works at the carving's own grain, so fine work stays fine.
  - It never digs, so you can't break your work by holding the button too long.
  - Sneak and use it in the air to choose a single part, a small cube or a whole layer, like the chisels.
- **See your cut before you make it.**
  - Hold a chisel or the hammer and a gold outline shows exactly the part the next cut will take.
  - Hold a Bit Pouch and a blue outline shows where the next part will go.
- **Outlines that fit.** The outline round a carved block now hugs its real shape: a slab's is half a block, a post's is a post.
- **Colour in books and scrolls.**
  - The `&` colour codes from signs now work on every page you write.
  - A colour runs on across lines until `&r` or another code, and codes take no room when a page wraps.
- **Name your things.** The Highland Anvil has a name field.
  - Lay a tool, weapon, piece of armour, book or banner on it, click the field and type.
  - Names can be coloured with `&` codes.
  - Naming costs a level, and can be done with other anvil work at the same time.
  - Clear the field to take a name off, for nothing.
  - A named item's tooltip shows its name, with what it really is beneath. Its enchantments, trim and wear stay as they were.

### For developers

- **`MarshintineItemNames`:** an item's name is one entry in its tag record, key 20000. Its value is the name's line number in the realm file `item_names.txt`. Names are shared in co-op as `iname` records.
- **Masonry:** new `cutBounds`, `bounds` and `isItem` in `MarshintineMasonry`; new `hammerFrame`, `drawPreview` and `grainFor` in `MarshintineMasonryPlay`.
- **Ink:** new `drawLine` (carries a colour from line to line), `wrap` (by visible letters) and `runs(text, startColour)`.
- **Items:** 768 is the Mason's Hammer.
- **Showcase:** new command `anvilname`.
- **Tests:** V01162HammerTest runs 48 checks.
- Removed Attam.

## Alpha v0.1.161: Ink and Colour

- **Coloured torches.**
  - Craft a Rose Torch with any dye for a torch in one of thirteen colours: scarlet, amber, gold, lime, green, teal, cyan, blue, violet, magenta, pink, white and frost.
  - Eight torches round a dye make eight, and a coloured torch can be dyed again.
  - They burn with a coloured flame and **light the land in their colour**, as far as a Rose Torch. They stand or hang on walls, burn out and relight, and come back in their colour when broken.
- **Colour codes on signs and in chat.**
  - Write `&` and a code to colour what follows: `&0` to `&9` and `&a` to `&f`, sixteen colours.
  - `&r` goes back to the plain ink.
  - Codes take no room on a sign line.
- **Every dye on signs.** All fifty dyes now colour a sign's letters, not only the first eight.
- **Glow Ink** (Glimmer Dust and Charcoal, for two). Use it on a sign and its letters shine in the dark with a dark rim round them.
- **Plain sign letters darken at night** with the light round them, like everything else.
- **Wax seals.** Use Beeswax on a sign to seal it, so its words can never be changed.

### For developers

- **`MarshintineInk`:** the coloured torches, colour code runs, sign colour fields, and glow and wax flags (saved in `signs_ink.txt`).
- **Torches:** the Rose Torch keeps its colour in state bits 4 to 7, and its light uses lamp colours 3 to 15.
- **Signs:** a sign's record can carry `,#rrggbb` after its facing.
- **Items:** 754 to 767.
- **Showcase:** new command `signink`, and `~rrggbb` in `signtext`.
- **Tests:** V01161InkTest runs 43 checks.
- Removed Attam.

## Alpha v0.1.160: Highland Masonry

- **Carve any block of stone or wood, part by part.**
  - The **Mason's Chisel** cuts parts an eighth of a block a side.
  - The **Fine-Point Hammer and Chisel** cuts parts a sixteenth of a block a side, for fine work and lettering.
  - Sneak and use a chisel in the air to choose how much one cut takes: a single part, a small cube, or the whole layer of a face.
- **The Bit Pouch** keeps the parts you cut.
  - Use it to set parts back, or to build freely out of small parts.
  - Sneak and use it on a block to crumble the block into it.
  - Sneak and use it in the air to take a whole block back out.
- **The Masonry Template** remembers a carving's shape and cuts any block of stone or wood the same way.
- **Runes.** A blank template turns through the eight runes of the old standing stones. Cut them into any face, the Slate Megalith and the Runestone included.
- **The Mason's Bench and the Joiner's Bench.**
  - Lay in a block and take it as slabs, vertical slabs, stairs, corner stairs, walls, pillars (with bases and capitals), panels, posts, arches, quarters, slopes or cornices.
  - Every shape is of exactly that block: stairs of every stone and wood.
- **Placing shaped blocks.** They place turned to you, and upside down against the upper half of a side or under a ceiling. Broken, they come back as themselves.
- **Carvings behave like real blocks.**
  - You aim, collide and dig part by part.
  - A carving digs as fast as its own stone or wood.
  - Light catches the edges of every cut, and the floors of runes lie in shade.
- **Saving and co-op.** Carvings are saved with the realm in their own folder, and in co-op everyone sees every carving.

### For developers

- **States:** carved blocks are shape-host state 36, with a record by place (`MarshintineMasonry`). The benches are states 37 to 44.
- **Items:** 747 to 753.
- **Saves:** `masonry/` region files and `masonry/templates.txt`.
- **Co-op:** shared records use `carve`.
- **Limit:** at most 1024 carved blocks a chunk.
- **Showcase:** new commands `shaped` and `runecut`.
- **Tests:** V01160MasonryTest runs 73 checks.
- Removed Attam.

## Alpha v0.1.159: Far Detail and Heaped Clouds

- **Sharper far land at every setting.**
  - LOW, MEDIUM and HIGH each draw finer than before. MEDIUM now shows single blocks just past the full chunks, and HIGH keeps single blocks out to 384 blocks.
  - Distant ground takes the speckle of its own block's texture, so stone looks patchy, sand smooth and grass mottled instead of flat paint.
  - Ground at the foot of a rise sits in shade, so terraces, cliffs and woods show their depth from far away.
  - Close-in far woods have round tree crowns instead of single raised blocks.
- **Fixed:** on HIGH the far land could show holes while it was still loading.
- **Fixed:** distant trees could take the leaf colour of the wrong biome.
- **Heaped clouds.**
  - The sky is now shaped by a cloud map Māddie painted.
  - A height map makes each cloud tallest in its middle, with a domed, billowing top and a flat base.
  - The cloud layer is deeper, so clouds stand as full heaps, and fair days are a little cloudier.
- **Paint your own sky.** A resource pack can replace the cloud map (`textures/environment/cloud_map.png`) and add a height map (`textures/environment/cloud_height.png`). It works from a folder or a zip in `resourcepacks/`.

### For developers

- **`MarshintineFarTerrain`:** a new step table, `speck`, `shadeCorners` and `crowns`.
- **`GameApp.atlasColour`:** faces 2 to 5 give a texture's brightness quarters.
- **`MarshintineVolumetricClouds`:**
  - New: `heightSheet`, `environment`, `cloudHeight` and `gameRoot`.
  - New `uHeight` sampler on texture unit 1.
  - The layer now runs from Y 226 to 298, and FAIR is 0.46.
- **Showcase:** new command `cloudheight`.
- **Tests:** V01159FarDetailTest runs 30 checks.
- Removed Attam.

## Alpha v0.1.158: Far Land

- **The far land is now built like the near land.**
  - It is made of columns: each piece has a flat top and real sides, with grass over earth, snow over rock and sand over sandstone.
  - Cliffs, terraces, shores and river banks keep their shape all the way to the horizon, with shadow at the foot of every drop.
- **Real colours.** The far land takes its colours from the game's own block textures (and so from your resource pack), with grass and leaves tinted by their biome exactly as they are up close.
- **The land you have seen stays on the horizon.**
  - Everywhere you have been, the far view shows the real land rather than a guess: the towns, keeps and ruins, the trees, the lochs and everything you have built.
  - Small things are not lost far away: a lone tower or tree still stands out.
  - It is saved with your realm, so when you come back the far view is ready at once.
- **More detail.**
  - Woods have single tree crowns instead of a flat green sheet.
  - Steep slopes show bare rock, and each patch of ground varies a little in shade like real blocks.
- **New FAR LAND DETAIL setting** in Video Settings:
  - LOW is lightest.
  - MEDIUM is the default.
  - HIGH draws single blocks near the edge of the full chunks.
  - Flat meadows and lochs are drawn cheaply whatever the setting.
- **Faster to fill in.** A rough version of each distant area appears almost at once, and the full detail follows.
- **Painted cloud maps.** A resource pack can now shape the volumetric clouds with its own painted cloud map.

### For developers

- **`MarshintineFarTerrain`:**
  - Far land is built from cells and columns with sides.
  - Colours come from the textures via `fillColours`.
  - The land you have seen is stored with `capture`, `captureSome` and `captured`, and saved per realm in `far_lod/` with `open` and `save`.
  - Detail levels go through `step(dist, detail)`.
- **New:** `MarshintineRegionStorage.writeAtomicBytes`.
- **Options:** the new option is `farDetail`.
- **Clouds:** a cloud map at `textures/environment/cloud_map.png` shapes the clouds.
- **Showcase:** new commands `fardetail` and `cloudmap`.
- **Tests:** V01158FarLandTest runs 20 checks.
- Removed Attam.

## Alpha v0.1.157: Far Horizons

- **Render distance from 2 to 100 chunks.**
  - Up to 12 chunks, the world is drawn in full detail as before.
  - Past 12, the slider says FAR LAND. Full detail still stops at 12 chunks, and beyond that the land is drawn as **far terrain** out to your chosen distance (up to 1600 blocks).
- **Far terrain is the real land.** It is made by the same generator from the same seed, so the mountains, lochs, coasts, snow-capped peaks and forests on the horizon are the ones you can walk to.
  - The sea lies flat in its own colour.
  - Peaks show rock and snow.
  - Woods are a darker canopy.
  - Everything is lit by the sun and fades softly into the haze.
- **It stays fast.**
  - Far terrain is made in big tiles on a background thread and reused as you move.
  - It is coarser the further away it is, and each tile is drawn in one go with no work per frame.
  - A full 100-chunk view takes under a second of background work to fill in.
- **The haze reaches further when far land is on.** It warms at dawn and dusk, so the far hills meet the glowing sky.
- **Softer, more natural clouds.**
  - The volumetric clouds are now shaped by layered Perlin noise: billowing, irregular, with torn and wispy edges, instead of round puffs.
  - The sky's cover still matches the weather.
- Far terrain is drawn in the overworld only. In other dimensions and deep underground, the view stops at the full chunks.

### For developers

- **New class:** `MarshintineFarTerrain`.
- **Options:** `GameOptions.renderDistance` now runs from 2 to 100. `SodiumRendererOpt.renderDistance` (the full chunks) is capped at 12.
- **Haze:** the terrain shader and the fog share `MarshintineFarTerrain.fogBlocks` and `fogStart()`.
- **Clouds:** `MarshintineVolumetricClouds` makes its noise sheet with `perlin()` and `equalize()`.
- **Tests:** V01157FarHorizonsTest runs 24 checks.
- Removed Attam.

## Alpha v0.1.156: Armour Art

- **Every armour set redrawn.** Armour is now shaded like hand-made pixel art, lit from above. Each plate has a bright top rim, a darker lower edge and light falling softly down it, and each piece has real parts:
  - **Helm:** a crest, brow band, cheek guards and neck guard. Iron, corundum and voidsilver helms add a nose guard.
  - **Breastplate:** a keel down the middle, pectoral plates and faulds.
  - **Sleeves:** a pauldron over a mail sleeve, then a bracer.
  - **Leggings:** a belt with a buckle, tassets and knee cops.
  - **Boots:** a cuff, a toe cap and a sole.
- **Each material has its own finish:**
  - Iron: brushed steel with rivets.
  - Gold: polished with filigree and a sapphire.
  - Rose crystal: facets that catch the light.
  - Wool: a knitted Highland tartan with ribbed cuffs and a tam with a red bobble.
  - Corundum-trimmed: steel edged in red corundum.
  - Voidsilver: dark plate with glowing seams.
  - Astral: midnight-blue plate with gold rims and stars.
  - Harvester's straw: woven, with a red sash.
  - Miner's helm: brass-bound, with its lantern.
- **Armour item pictures** are shaded to match, from a lit rim to a shadowed edge.
- **AranTrumrr trims redrawn.**
  - Each of the 30 armour trims now has its own small pixel-art emblem, worn on the breastplate and shown on the item's picture: a thistle, a stag, an anchor, a harp, a birlinn, a wolf, a crown, a claymore and more.
  - Each trim also has a fine line pattern (knotwork, waves, zigzags, studs, crenels, scales and more) that follows the armour's own seams: round the brow, the faulds, the pauldrons, the knees, the boot cuffs and the belt.
  - Trims are shaded as inlaid metal with a groove of shadow, so they look set into the plate instead of painted on.
- Leather armour keeps its reinforced-leather look.

### For developers

- **`MarshintineArmourArt`:**
  - `plan()` and `tones()` define the plate plan and its six tones.
  - `colour()` adds each material's surface.
  - New palettes for every material.
- **`MarshintineTrims`:**
  - `EMBLEMS` and `LINES` hold the trims' art.
  - `band()`, `metal()` and `tone()` place and shade them.
  - `armourMask` still works as before.
- **No format changes:** IDs, items and saves are unchanged.
- **Tests:** V01156ArmourArtTest runs 110 checks.
- Removed Attam.

## Alpha v0.1.155: Highland Skies and Land

- **Natural terrain slabs.** New land is no longer only whole blocks. Where the ground climbs by one block, the generator now lays a half-height slab of the same ground at the foot of the step, so hillsides rise in gentle half steps and the edges of every terrace soften. Flat ground, steep slopes, cliffs and single bumps are left alone, so it never looks scattered or busy. Slabs come in grass, dirt, stone, snow, sand, gravel, lush moss, mycelium, peat, clay and sandstone, each matching the ground it sits on. A grass slab keeps the grass colour of its biome and the green edge on its sides.
- **Walk up half steps.** You now step up onto anything half a block high (a natural slab, or any other slab) without jumping, and the view glides up smoothly.
- Natural slabs dig like their ground, need the same tool and drop what the full block drops (a grass slab gives dirt). Your aim passes over their open top, items rest on them and animals walk over them. The grass under one stays green.
- **Volumetric clouds.** The flat cloud tiles have become real clouds, drawn through a deep layer of the sky. They are heaped cumulus with flat bases and soft, frayed edges, lit by the sun so their tops shine and their bellies darken. At dawn and dusk they turn gold and rose, at night the moon lights them faintly, and the sky glows warm on the sun's side.
- **Weather in the clouds.** Fair days bring scattered clouds (some days more than others), rain closes the sky in, and a thunderstorm piles the cloud up thick and dark. The sky changes gradually, and the clouds drift east on the wind.
- **CLOUDS** in Video Settings now switches between VOLUMETRIC, CLASSIC (the old tiles) and OFF. If a graphics card cannot draw the new clouds, the classic ones are used.
- Only land generated from now on gets natural slabs; your existing realms keep their land exactly as it is.

### For developers

- **New classes:** `MarshintineNaturalSlabs` and `MarshintineVolumetricClouds`.
- **IDs:** standing-stone (255) metas 20 to 30 are natural slabs (meta 20 + material). No new items or tiles. New realms are generation 172.
- **API:** `MarshintineBlockProps.selectionBox(id, meta)` and `selectionContains(id, meta, ...)` know the block's state.
- **Options:** `volumetricClouds` is a new option.
- **Tests:** V01155SkiesTest runs 59 checks.
- Removed Attam.

## Alpha v0.1.154: AranTrumrr Trims

- **The Smithing Table and AranTrumrr Trims.** Craft a Smithing Table from two Cobalt Ingots over four Timber Planks. Lay an AranTrumrr Template, a piece of armour or a tool, and a material on it to give the piece a trim. Trims only change how an item looks. The piece keeps its enchantments, curses, dye and wear.
- **50 original trims.** There are 30 for armour, including Thistle, Stag, Saltire, Rune, Knotwork, Void Vein, Tidemark, Keeper's Eye, Birlinn, Wolf Fang, Sky Citadel, Nexus Star, Celtic Cross, Tartan Weave and Eon Spiral. There are 20 for tools and weapons, including Bound Grip, Runed Edge, Silver Inlay, Spiral Inlay, Saltire Guard, Eye Gem and Wolf Tooth.
- **Choose the trim's colour** with one of sixteen metals, gems and shards (Cobalt, Rose Gold, Voidsilver, Gloamite, Ember Garnet, Astral Gold, Loch Pearl and more), or with any dye for that dye's exact colour.
- **You can see trims everywhere:** on worn armour (on you and on armour stands), on the tool in your hand, on item pictures in every slot, and in the tooltip.
- **Templates are found in chests** across the realms, and each place has its own: knotwork in shrines, tidemarks in sea temples, crowns and claymores in keeps, runes in monoliths, sky citadels on sky islands, thistles in villages. Each template carries a line of the Keepers' lore. To copy one, craft it surrounded by seven Cobalt Ingots with Smooth Stone below; you get two.
- **Banners in books.** At a Writer's Table, bind a banner into a book and its design runs down the outer margins of every page. You can unbind it again.
- **Flags on fence posts.** Place a banner on the side of a fence post and it flies as a flag, held by two iron brackets and rippling out in the wind.
- **Gentler banner sway.** Banners on poles and walls now swing softly, as in Minecraft.
- **Bedsheets look better.** A banner bedsheet now covers the bed up to the turned-down white strip under the pillow. The white sheet folds down the sides and lies flat under the pillow, so the bedding looks like one piece. Plain coloured beds get the same white sheet down the sides.
- One new advancement: AranTrumrr.

### For developers

- **New classes:** `MarshintineTrims` and `MarshintineSmithing`. New items 745 and 746, and standing-stone metas 16 to 19.
- **How a trim is stored:** a trim is one extra entry in the item's enchantment set (key 10000 + trim code). Enchanting, curses, the anvil and the Sky Forge keep it automatically, and saves are unchanged.
- **Books:** books gain an optional `banner=` line.
- **Flags:** banner display entries use 2 in their third value for a flag.
- **Tests:** V01154TrimsTest runs 89 checks.
- Removed Attam.

Maintenance fixes made on 27 December (in v0.1.154's files):
- **Bees no longer vanish when you change world.** Bees out flying when you went through a gate, crossed to the
  Nexus or were carried far away were forgotten, so a hive slowly emptied every time you travelled. They now go back
  into their own hive (in the world it is in) and come out again when you return. A killed bee is not sent back.
- **A blast never keeps a colony.** A blasting charge that broke a nest or hive near you kept its bees in the item if
  you happened to be holding a Silk Touch tool. Now only mining it yourself with Silk Touch does that.
- Tests: MaintenanceTest (beesAudit, 8 new checks).

## Alpha v0.1.153: Banners, Looms and Beds

- **Banners.** Craft a banner from six Heather Wool over a stick, then dye it in the grid for its base colour. Set it up on the ground or hang it on a wall. Its cloth sways in the wind, and when you break it you get it back with its design.
- **503 banner patterns**, all original: about ten times Minecraft's. They cover stripes, bands, halves, bends, crosses and saltires, borders, chevrons, cantons, roundels, lozenges, stars, chequers, gradients, waves, crescents, tartan setts, and Highland motifs such as the thistle, stag, salmon, birlinn and clarsach, Celtic knots and the Keepers' runes. Each banner holds up to **16 layers**, each in any dye's colour.
- **140 ready-made flags** at the loom: 92 countries, 17 pride flags, 16 Scottish and Celtic flags (the Saltire, the Lion Rampant, Orkney, Shetland and more), and 15 for Marshintine's own realms and clans. A flag is woven onto a plain banner and costs one dye for each of its layers. Flags with detailed emblems are shown simplified.
- **Draw your own patterns.** The loom's DRAW page has a 20 by 40 grid. Paint with left-click and rub out with right-click, with mirror, clear, invert and shift tools. Saved patterns join your loom in every world.
- **The Loom.** A new 3D loom block (two String over two Timber Planks) with its own screen. Put a banner, a dye and a pattern scroll in its slots, choose a pattern or flag, and see the result before you take it. You can also undo the last layer.
- **Banner Pattern Scrolls** are found in chests across the realms. Each holds one set of rarer patterns, and the set suits where it was found: knotwork from old shrines, runes from monoliths and dwarven halls, tartan setts from village cellars, sky and sea from temples and sky islands, and the old houses' devices from keeps and watchtowers.
- **Beds in sixteen colours**, plus a **Dyeable Bed** that mixes any colour from dyes. Craft any bed with a dye for the nearest colour, or a White Bed with Beeswax for the Dyeable Bed.
- **Banner bedsheets.** Use a banner on a bed and its design is laid over the blanket. Sneak with an empty hand to take it back.
- **Armour in Minecraft's shapes.** Every set of armour now uses Minecraft's model proportions, with a closer, slimmer fit. It shows on your character in third person and in the inventory, and moves with your arms and legs. Every material has its own clean, crisp look: riveted iron plates, engraved gold, faceted rose crystal, knitted wool, corundum-trimmed steel, glowing voidsilver, star-flecked astral plate, the harvester's woven straw, and the miner's lantern helm with its lit lantern. Their item pictures were repainted to match.
- **Reinforced leather.** Leather armour has a new look, with riveted steel fittings and straps that stay undyed. A helmet leaves the face open, like Minecraft's cap. A Minecraft-format resource pack in your game folder's `resourcepacks` folder can replace the leather textures on your own copy.
- **Armour stands** were rebuilt in Minecraft's proportions, with posable arms.
- **Mouse Tweaks-style inventory controls.**
  - **Left-drag:** spreads a stack evenly over the slots you pass over.
  - **Right-drag:** drops one item in each slot.
  - **Drag over matching stacks:** picks them up.
  - **Shift-drag:** moves stacks across.
  - **Mouse wheel over a slot:** moves one item between your hotbar and main inventory, or between a chest and your inventory.
  - Two new settings, Drag Tweaks and Wheel Moves Items, can switch these off.
- **Richer candle colours.** Dyed candles have their rich colours back, with the new shape kept.
- **Fixed:** your armour never showed on your character, because the code that drew it was never used.
- **Fixed:** armour stands lost a piece's dye, enchantments and curses when you put it on them.
- **Fixed:** frames, racks and armour stands outside the Highlands lost what they held when you reloaded the world.
- Three new advancements: Weaver of the Glen, Under Many Flags and Hand of the Weaver.

### For developers

- New classes:
  - `MarshintineBanners`: patterns, designs, banners.txt, banner_patterns.txt and drawing.
  - `MarshintineFlags`: flag presets; packs can add more in `data/banner_flags.txt`.
  - `MarshintineLoom`: the loom screen.
  - `MarshintineBeds`: beds.txt and bedsheets.
  - `MarshintineArmourModel`, `MarshintineArmourArt` and `MarshintineLeatherArt`: worn armour and its textures.
- New items 725 to 744.
- Standing-stone metas 9 to 15: banner foot, banner top, wall banner, and the loom in four facings.
- New display key kind `b` for banners.
- New test suites: V01153MouseTweaksTest (23 checks), V01153LeatherArtTest (90 checks) and V01153BannersTest (107 checks).
- Removed Attam.

## Alpha v0.1.152: Leather and Curses

- **Dye your leather armour.** Craft any leather piece with one to eight dyes (any of the fifty) and it takes the mixed colour, the way Minecraft dyes leather. Dye it again and the colours blend. The colour shows on the piece in your inventory and on your character, and the tooltip gives its hex code. Purified Water washes it back to plain leather. Dyeing keeps the piece's enchantments.
- **Leather in chests.** Village huts, cellars, abandoned villages, watchtowers, dungeons and mineshafts now hold leather and leather armour, most of it dyed in old colours. Highland Coos still drop leather.
- **Curses.** Old gear and enchanted books found in chests may carry one of five curses, shown in red. Nothing removes a curse.
  - **Curse of Binding:** once you put it on, it won't come off until you die.
  - **Curse of Vanishing:** it's gone when you die (you keep everything else).
  - **Curse of Brittleness:** the tool wears out twice as fast.
  - **Curse of the Bog:** each cursed piece of armour slows you by a tenth.
  - **Curse of Hunger:** you get hungry faster while you wear it.
  - Treasure from the Eon temples, the Crown of the Shattered Tower and the Golem's hoard is never cursed, and the rune altar never gives curses. An anvil does carry a cursed book's curse onto an item, though.
- **New candles.** Candles now look like Minecraft's (in the style of the Better Candles pack): chunky little candles in groups of one to four, with melted rims, wax drips and a small glowing flame on each wick.
- **Softer candle colours.** The sixteen dyed candles are now soft, natural wax shades instead of bright ones, and a lit candle no longer makes its own wax glow. Dyeable Candles still show their exact colour.
- **Fixed:** putting on armour by right-clicking it lost its enchantments. Now it keeps them.
- Three new advancements: Bound for Good, Gone with the Ghost and Dressed to Dye.

### For developers

- New class `MarshintineCurses`, covering the five curses and dyed leather.
- The curses are enchantments 34 to 38, with weight 0, and a new `Fits.ANY`.
- Leather armour never wears, so the low 14 bits of its tag now hold its colour (5 bits red, 5 green, 4 blue; 0 means undyed).
- New `BetaMenuSystem.drawTintedIcon`.
- The candle model is now `MarshintineLamps.model(meta)`.
- Tooltips write colours as `HEX RRGGBB`, because the game's font has no # sign.
- V01152LeatherCursesTest runs 45 checks.
- Removed Attam.

## Alpha v0.1.151: Lights of the Realm

- **Beeswax candles in sixteen colours.** Craft a Beeswax Candle from string over beeswax, then dye it: Bone White, Charcoal, Heather, Berry Red, Sulfur Yellow, Rose Pink, Sea Cyan, Peat Amber, and eight two-dye mixes (Moss Green, Loch Blue, Slate Grey, Mist, Thistle, Bracken and Gorse Gold). Up to four candles stand in one block, as in Minecraft. They're placed unlit: light them with Flint and Steel or a Rose Torch, and pinch them out with an empty hand. Each lit candle gives a little warm light, so four give a good glow.
- **Dyeable Candles in any colour.** A Bone White Candle and beeswax make a white Dyeable Candle. Craft it with one to eight dyes and they mix into a new colour, the way Minecraft dyes leather. Craft it again to keep mixing. Any colour from #000000 to #FFFFFF is possible, the tooltip shows its hex code, and a placed candle keeps its exact colour.
- **Fifty dyes.** Forty-four new dyes join the old six, each ground from something that could really give a colour: gorse, bluebells, thistles, blossom, autumn leaves, moss, lichen, kelp, lily pads, vines, coral, mushrooms, toadstools, neeps, tatties, carved pumpkins, melons, glow berries, clay, sandstone, flint, ash, iron scraps, cobalt, amethyst, garnet, rose crystal, marshdust, abyssite, gloamite and more. One source makes two dyes; a melon takes two slices.
- **Sea Lamps** give full, cool sea-green light, above water or under it. Ruined sea temples in new worlds have them on their corner towers and set into their floors.
- **Marshstone Lamps**: carved slate round a glowing Marshdust heart. Always lit, no power needed.
- **Burnt-out torches** hang on the walls of mineshafts in new worlds. Most went out long ago; light one again with Flint and Steel or a lit Rose Torch. A burnt-out torch breaks into a stick.
- **Honey blocks are see-through:** a clear amber skin over a darker core. You sink a little way into the top, and you slide slowly and evenly down the sides without taking fall damage.
- **More wild bee nests**: new worlds also have them in the Heather Moorland and the woods.
- **Fixed:** moving a Bee in a Jar, or a hive picked up with Silk Touch, between slots could lose the bees inside. These items now only stack with identical ones.
- Five new advancements: Candlelight, Four Wicks, Rekindled, Light Beneath the Waves and A Heart of Marshdust.

### For developers

- New class `MarshintineLamps` (candles, lamps, burnt-out torches, Dyeable Candles, colour mixing) and `MarshintineDyes` (the fifty dyes).
- Candles are states of the crystal-cluster host (48), metas 64..199. The lamps are stone-host states 160 and 161. A burnt-out torch is the Rose Torch with bit 8 set.
- An emitter can now carry its own light level and colour (`MarshintineLamps.enc`), which the mesher reads. Colours of its own claim a palette slot through `MarshintineLightColours.claim`.
- A Dyeable Candle's colour lives in its item tag; placed candles keep theirs in the realm's `candles.txt`.
- New worlds use world generation 171.
- V01151LampsTest runs 83 checks.
- Removed Attam.

## Alpha v0.1.150: Bees and Honey

- **Bees.** Bees now live in the Highlands. Each one has a striped body, big dark eyes, antennae, a stinger, six legs and two pairs of see-through wings that beat as it flies. A bee carrying pollen is dusted yellow, an angry bee's eyes glow red, and a baby bee is half the size.
- **Bees go about their day.** Bees fly out from their nest to the flowers, hover there to gather pollen, then carry it home. They stay in at night and in the rain. A bee carrying pollen helps the crops it flies over grow.
- **Bee Nests** grow on trees in meadows, lowlands and birch woods. Each wild nest starts with two or three bees. Nests only appear in newly generated land.
- **Beehives.** Craft a Beehive from planks and honeycomb and the bees will move in. Each nest or hive holds up to three bees. Every bee that comes home with pollen adds honey, and when the hive is full, honey drips from its opening.
- **Harvesting honey.** Use shears on a full hive for three honeycomb, or a glass bottle for a Honey Bottle. Be careful: every bee from that hive will come after you, unless a campfire is burning underneath to calm them with its smoke.
- **Stings.** A sting hurts and poisons you, and the bee that stung you dies soon after. Drinking a Honey Bottle cures poison and fills you up, and you keep the bottle.
- **Moving bees.** Break a hive or nest with a Silk Touch tool and the bees and honey come with it. Catch a single bee in a Bee Jar and let it go somewhere else, or put it straight into a hive. Hold a flower and bees will follow you. Feed two bees flowers and they'll have a baby.
- **The Honey Extractor.** Build one next to a hive, with a chest touching it. It takes glass bottles from the chest, fills them with honey and puts them back. The bees don't mind it at all. With no bottles in the chest, it collects honeycomb instead.
- **New blocks:** the sticky Honey Block (slow to walk on, and you slide slowly down its sides and land safely), the Honeycomb Block and the Beeswax Block. Smelt honeycomb in the Kiln to make beeswax, and three glass make three Glass Bottles.
- **Nine new advancements,** including "Did You Get Stung?", "Bee Our Guest" and "Sticky Situation".

### For developers

- New class `MarshintineBees`: bee mob kind 40, the bee's behaviour, homes, saving, recipes, textures and the bee model.
- Bee homes and blocks are stone-host states 140–159 (no new block ids). The new items are 650–661.
- Each realm saves its bee homes in `bees.txt`, written atomically.
- New worlds use world generation 170, which adds the nests.
- V01150BeesTest runs 124 checks, including a real bee flying from its hive to a flower and back.
- Removed Attam.

## Alpha v0.1.149: Torches on the Wall

- **Torches hang on walls,** as in Minecraft. Place a rose torch on the side of a block and it mounts on that wall, with its foot against the stone and the torch leaning out into the room. Place it on the ground and it stands up straight. Torches can't go on ceilings.
- **A real 3D torch.** The torch is now a solid stick with its glowing head on top, not a flat cross standing in the middle of its block.
- **Torches need something to hold them.** A torch stands on solid ground or hangs on a solid wall. Break the block holding it, by mining or by a blast, and the torch drops.
- **The flame burns at the tip.** Flames, sparks and smoke now rise from the torch's tip, wherever the torch leans.
- **Better pools of light.** With Better Light, torchlight stays full beside the flame and falls away faster further off, so each torch throws its own pool of light instead of a flat wash across a wall.
- Torches placed before this version stay standing where they are.

### For developers

- New class `MarshintineTorches`: the model (`quads`, `place`, `tip`), the placement and support rules (`mountFor`, `holder`, `heldBy`) and `popAround`.
- A rose torch's state uses the same mount numbers as Marshdust torches: 0 for the floor; 1, 2, 3 and 4 when it hangs on the north, south, west or east side of the block holding it.
- New `MarshintineParticles.torchAt(x, y, z, dt)`.
- New uniform `uLightCurve` (block light to the power 1.7 under Better Light) and `MarshintineBetterLight.curve()`.
- V01149TorchesTest runs 40 checks, including meshes of a standing torch and a wall torch.
- Removed Attam.

## Alpha v0.1.148: BratRBI-iAPI and Better Light

- **Better Light.** The light from torches, lamps and crystals now fades smoothly across walls and floors instead of stepping block by block. Light is worked out at each corner of every face, and it never leaks round a solid edge. It's on by default; switch it in Options > Video > Water, Bloom, Haar... > **Better Light**. This brings over the ideas of the Better Light mod for Minecraft Beta 1.7.3, rebuilt for Marshintine.
- **Coloured lights that blend.** With Better Light, every corner of every face carries its own light colour. Where two lights overlap, their colours mix: a rose torch beside a marshdust torch gives a soft gold-to-blue wash across the floor, with no hard edges where one light's colour ends. Light still never goes past full brightness. A light given an exact colour shines in that colour. The nearest light leads the colour, so hues stay rich and don't wash out to white, and a light block glows evenly in its own colour.
- **Dynamic coloured light.** Moving lights now shine in their own colours and mix with the lights around them, as you walk:
  - a torch or lamp in your hand;
  - torches and lamps dropped on the ground (a dropped marshdust torch lights the floor blue);
  - campfires;
  - Void Rifts (violet);
  - Sky Wisps (pale cyan);
  - Lost Miners' lanterns.
- **More light colours.** The palette now has 16 colours instead of 8. The new ones come from mods and data files, and a light can take its colour straight from its own texture.
- **BratRBI-iAPI, Marshintine's modding interface.** Mods now load in stages (pre-init, init, post-init), listen to game events (light sources, world load and unload, tick, reload) and add to registries whose numbers never shift. One broken mod is reported and skipped instead of stopping the game. Type `/iapi` in chat to list the loaded mods.
- **Light colours for modders.** `data/marshintine_lights.rbis` gives a light-giving block its colour with `game.light_source(id, { block, color })`. The colour can be `"#RRGGBB"` or `"texture"`.

### For developers

- New package `xyz.etworks.bratrbi.iapi`: `BratMod`, `BratRBI`, `BratEvent`, `BratEvents`, `BratRegistry`, `BratIdentifier` and `BratLightSources`.
- `MarshintineBratGlue` connects the iAPI to the game. Script mods get the stage events `:iapi_pre_init`, `:iapi_init`, `:iapi_post_init` and `:iapi_reload`.
- `MarshintineBetterLight` is the first built-in iAPI mod.
- The light palette is now the uniform `uLightPal[16]`. Colours pack as `level + 2 * colour` with colour 0..15.
- Each vertex now has 15 floats. The last three are the blended block-light colour (`aBlkRgb`), which the terrain shader uses when `uBlendLight` is on.
- Lights combine with brightness from the strongest light and hue from every light, weighted by its strength to the fourth power. The mesher does this per cell (cached) and the shader per pixel for moving lights.
- `MarshintineDynamicLights.Light` now carries a colour, and `pick(..., rgb)` fills the new `uFireRgb[8]` uniform.
- Fixed: block ids above 127 were read as negative while blending colours, so a marshdust torch was mistaken for lava.
- Faces whose four corners have the same light still merge; faces whose corners differ carry light per vertex.
- New RBIScript kind: `light_source`. New option: `video.betterLight`.
- Credits for Better Light (CC0) and StationAPI (MIT, design only) are in THIRD_PARTY_NOTICES.md.
- V01148BratLightTest runs 64 checks, including real meshes with Better Light on and off, two lights blending, moving lights' colours, and a lamp glowing in its own colour.
- RenderTest's ice check now runs with Better Light off. With it on, the underside may split where stone shades it.
- Removed Attam.

## Alpha v0.1.147: Particles of the Realm

- **A new particle engine.** Particles are now drawn as sprites, not plain squares: soft motes, sparkles, letters of the enchanting script, leaves, feathers, smoke puffs, rings, bubbles, snowflakes, petals, brass cogs, flame tongues and more. They can spin, sway as they fall, change colour over their life, and settle on the ground.
- **Every portal and way of travel has its own particles:**
  - **Misty Veil portals:** haar curling in the opening, silver motes and a lichen glint.
  - **Sky Gates:** feathers lifting, cloud puffs and sun glints.
  - **Void Gates:** violet motes drawn down into the dark, with runes turning above.
  - **The Great Gate:** motes and runes drifting into its arch.
  - **Nexus and Undercity portals:** brass cogs, steam, teal glints and a widening ring.
  - **Woken waystations:** sea-blue runes rising round the stone.
  - **Arriving or leaving** by any of these gives a burst in its own colours, and so does warping with a waystation or a warp scroll, or recalling to a Rift Anchor.
- **The rune altar is now 3D**, with a book floating above it. The book bobs and drifts slowly round. Within eight blocks it turns to follow you, it opens only once you are within three, and it slowly turns its pages. Runes drift in from round about to the book, and binding a book or scroll sends up a burst.
- **The enchanting script.** The altar has its own written language: runes after the old Norse and Anglo-Saxon alphabets, plus marked letters like æ, ß, œ, ñ and ō. Each binding shows a phrase in it (something like "uré mōæ vâl"). The rune particles are its letters, and the floating book's pages are written in it.
- **Falling leaves** now really fall. They drift down from leaves near you, coloured like the leaves and the season, and fall most in autumn. Cherry blossom drops pink petals. The old falling-leaves code had never been switched on.
- **The Wayfinder is a compass.** While you hold it, a dial appears beside its reading. The needle points at the nearest Old Keep, or at the Hollow Cathedral when you're in the Hollow. It spins when you're standing right over the keep, and drifts where there's nothing to find.
- **Change particles yourself:**
  - Every particle style and effect is defined in `data/marshintine_particles.rbis`, and you can edit or add to it.
  - Drop your own 16 x 16 PNG sprites into `data/particle_sprites/`. A file with a built-in sprite's name replaces that sprite; any other name adds a new one you can use by name.
  - Scripts can play effects with `game.particles.effect(id, x, y, z)`.

### For developers

- New classes `MarshintineParticleSprites`, `MarshintineParticleFx`, `MarshintineAltarBook`, `MarshintineRunes` and `MarshintineWayfinderDial`.
- New RBIScript kinds `particle` and `particle_effect`.
- New particle kinds are appended to the end of the list.
- The build now compiles sources as UTF-8.
- V01147ParticlesTest runs 55 checks.
- Removed Attam.

## Alpha v0.1.146: Waystations and Warp Scrolls

- **Waystations** are carved standing stones two blocks tall: a stepped plinth with a tapering shaft, a band of runes and a capstone. Use one to **wake** it. Its runes light sea-blue, and it joins the **Worlds Waystones**.
- **The Worlds Waystones** link every waystation you have woken, in every dimension.
  - Use a woken waystation to open the Worlds Waystones screen. It's a chest-like grid with one slot per waystation, each shown as the block it stands on.
  - Hover a slot to see its name, dimension and coordinates. Click it to warp there.
  - Waystations that have never been woken don't appear.
- **Warp scrolls.** Use a waystation while holding a scroll, and the scroll is bound to it.
  - If you signed the scroll first, it keeps your title as its name. Otherwise it takes the waystation's name.
  - Read a warp scroll anywhere, in any dimension, to warp to its waystation. The scroll crumbles as you go.
  - If its waystation has been broken, the scroll fizzles and you keep it.
- **Getting waystations:**
  - Craft one from a skeer shard over a rose crystal, set in Highland Slate.
  - Or find one on a **waystation tower**: a small named stone tower in the Highlands with a ladder, a keeper's chest (blank scrolls, and now and then a spare waystation), lamps on its battlements, and a sleeping waystation on the roof. Towers appear only in worlds made in this version or later.
- Every waystation has a name that fits its place, like Heather Brae or Kinloch Rest. Look at one and type `/waystone name <new name>` to rename it.
- Breaking either half of a waystation breaks the whole stone, drops it, and takes it out of the network.
- The old test waystones (right-clicking a crystal lamp) are gone. They were never saved.

### For developers

- New class `MarshintineWaystations`.
- Items 648 and 649. Smooth Stone states 136 to 138, tiles 231 to 234.
- New files in the realm folder: `waystations.txt` and `warp_scrolls.txt`. Older saves are unchanged.
- New screen `WAYSTONE_UI`.
- World generation version 169.
- V01146WaystationsTest runs 37 checks.
- Removed Attam.

## Alpha v0.1.145: Enchanted Scrolls

- **Enchanted scrolls** are a cheaper, weaker cousin of enchanted books.
  - A scroll holds **one** enchantment, at no more than **half its top level** (rounded up). For example, Sharpness tops out at III on a scroll and V on a book, and Unbreaking at II instead of III.
  - Relic and Nexus Elder enchantments are never written on scrolls.
- **Bind them at the rune altar.** Put a blank scroll on the altar's base instead of a book, then choose Faint, Bright or Blazing. A scroll costs about half the levels of a book, and the same rose dust or less. A scroll that has writing on it is not taken, so its words are never lost.
- **Use them at the anvil the same way as a book:**
  - Put a scroll onto a tool, a weapon, armour or an enchanted book. It costs about half the levels a book would.
  - A scroll can raise an enchantment of the same level by one, but never past the scroll limit, and it never lowers a stronger enchantment.
  - Two matching scrolls (same enchantment, same level) combine into one scroll a level higher, up to the limit.
- One old chest in five now holds an enchanted scroll.
- Chiseled bookshelves and lecterns take enchanted scrolls, and the tooltip says the scroll is weaker than a book.

### For developers

- New class `MarshintineEnchantedScrolls`.
- Item 647. Its tag is an ordinary enchantment set.
- The anvil checks for scrolls before books.
- V01145EnchantedScrollsTest runs 29 checks.
- Removed Attam.

## Alpha v0.1.144: Scrolls of the Realm

- **Sealed scrolls** can now turn up in old chests in every dimension: the Highlands, the Misty Veil, the Hollow, the Sky and the Nexus. Each is one of two kinds, and the tooltip tells you which kind and which dimension before you break the seal.
- **Explorer's charts** work like explorer maps.
  - Open one and it points to a real place near where you broke the seal. That could be an Old Keep, a sunken sea temple, a sky island, a dwarven treasury, a ruined Sky Gate or a wayside shrine in the Highlands. In the Hollow it could be the Hollow Cathedral, the Drowned Capital, the Thorns or a Void Strand; in the Sky, a Sky Crypt or a Sky Outpost; on the Veil, the Great Cairn, the Great Loch or a scribe's cist. On the Nexus it could be the Archive, any gate of the Ring or a trader's stall.
  - The first page says how far it is and which way. The second page holds a drawn map with an X on the place, a dotted line from where you opened it, and its coordinates.
  - The map is drawn from the world's real terrain. Outside the Highlands it uses the dimension's own colours: isles over the void in the Hollow, isles over the cloud floor in the Sky, the moor and its lochs on the Veil, and the iron sphere and the Ring on the Nexus.
- **Lore scrolls** are two or three pages in the voice of their dimension: Highland travellers, cairn-singers of the Veil, Keepers of the Glass, Eonfolk skywrights, and the Nexus's Ring surveyors. Each one mentions a real place nearby.
- Each dimension's scrolls are written on their own paper in their own ink.
- **Scribe's cists** now stand on the Misty Veil: little cairns of mossy stone with a lichen-lit marker beside them. Lift the capstone to find a chest, and there is always a scroll inside. They appear only in worlds made in this version or later.
- The Nexus's trader stalls and the Archive hold scrolls more often than other chests.
- **Bug fix:** picking up or shift-clicking a written scroll could wipe its writing. Scrolls now keep it, the same as journals.

### For developers

- New class `MarshintineLoreScrolls`.
- A sealed scroll is item 646 with a negative tag in lore family slot 5, which holds its dimension and kind.
- Eleven map colours are appended to `MarshintineMapData.COLORS` (codes 12 to 22, including a pale trail ink for dark charts).
- World generation version 168.
- V01144ScrollsTest runs 55 checks.
- Removed Attam.

## Alpha v0.1.143: The Writer's Desk

- **Scrolls** are a new thing to write on.
  - A scroll is one long page between two wooden rods, so it holds more writing per page than a book.
  - Scrolls can carry an embedded map, just like books and quills.
  - Sign a scroll to turn it into a Written Scroll that keeps its title and author.
  - Roll one from a stick, a sheet of paper and another stick, in a column.
- **The Writer's Table** lets you dye pages and ink.
  - Use it while holding a book, a journal or a scroll. The book opens with two new buttons: DYE PAPER and DYE INK.
  - Pick one of eight dyes: heather, berry, sulfur, rose pink, sea cyan, peat amber, charcoal or bone. Each use spends one dye.
  - Dyes you are not carrying are shown dimmed.
  - Craft it from a feather on a book, with planks around it.
- **Dyed titles.** A signed journal or scroll shows its title in its ink colour in the tooltip, along with who wrote it, what it is dyed with and whether it holds a map.
- **Dyeable signs.** Use any of the eight dyes on a sign to change the colour of its writing. Old signs keep their dark ink.
- Scrolls can go on chiseled bookshelves and lecterns.

### For developers

- New class `MarshintineWriting`.
- Items 644 to 646. Smooth Stone state 135, tiles 229 and 230.
- Books gain optional trailing fields `kind`, `paper` and `ink`. Signs store `facing,colour|lines`, and older saves still load.
- V01143WritersDeskTest runs 35 checks.
- Removed Attam.

## Alpha v0.1.142: Shelves and Lecterns

- **The chiseled bookshelf** holds six books of any kind: plain books, books and quills, journals, lore books, enchanted books and Elder Tomes.
  - Use it with a book in hand to shelve the book.
  - Use it empty-handed, or crouching, to take the last book back.
  - Its face fills up slot by slot, so you can see at a glance how many books it holds.
  - Craft it from planks, planks and planks over three slabs over three more planks.
- **The lectern** holds a book for anyone to read.
  - Set a book on it and anyone who uses the lectern can read it without taking it. Journals and written books open in the book view, read only. Enchanted books and Elder Tomes say what they carry.
  - Crouch and use the lectern to take your book back.
  - Built in the round like a proper lectern: a plank base, a carved post and a sloping desk, with an open book on the desk when it holds one.
  - Craft it from three slabs over a bookshelf over a slab.
- **Breaking** a chiseled bookshelf or a lectern drops its books.
- **In co-op** worlds, shelves and lecterns are shared with everyone, just like chests.

### For developers

- New class `MarshintineLibrary`.
- Items 642 and 643. Smooth Stone states 126 to 134, tiles 219 to 228.
- V01142ShelvesTest runs 27 checks.
- Removed Attam.

## Alpha v0.1.141: The Nexus VII: The Elder Tomes

Beneath the Grand Concourse, the gatewrights kept their library.

- **The Archive of the Network.** A round library lies under the Concourse floor, reached by ladder through four hatches in the plaza. Its walls are bookshelves and twelve stacks run out from the core, lit by lamps along their tops, with reading desks at their ends. Four chests stand against the outer wall.
- **Nexus Elder Tomes.** Every Archive chest holds an Elder Tome, and sometimes two. Each carries one of six **elder enchantments**, written by the gatewrights. They never come from the altar.
  - **Gatewalker** (boots): the gate-porters' stride. Counts as Swiftness +2, Feather Falling +2 and Cloudstep +1.
  - **Heartflame** I–II (swords): the Globe's flame. Sets creatures alight, and a kill heals you.
  - **Keywright** (digging tools): Efficiency +2 and Fortune +1 (no Fortune with Silk Touch).
  - **Tineri's Aegis** I–II (armour): the Crown's ward. Protection and Eonward.
  - **Voidsealed** (anything that wears): Unbreaking +3, and it mends itself.
  - **Dockmaster's Eye** I–II (bows): Power +2 and Starshot +1 per level.
- **Elder enchantments stack** on top of what an item already has, so they can carry gear past anything the altar allows. Swiftness III boots with Gatewalker walk at Swiftness V.
- **Tooltips:** Elder Tomes show in teal, with exactly what each elder enchantment counts as.

### For developers

- New class `MarshintineElder`.
- Enchantment ids 28 to 33. `MarshintineEnchants.level()` now includes elder bonuses; the new `raw()` gives the level written on the item.
- New loot table `nexus_archive_chest`.
- V01141ElderTomesTest runs 28 checks.
- Removed Attam.

## Alpha v0.1.140: The Nexus VI: Ring Lore

The Nexus remembers.

- **Twelve new books** from the Nexus, found in the chests on the Ring of Gates and in the Undercity Stations:
  - *Timetable of the Ring*, *Ring Porter's Rules*, *A Tineri Trader's Ledger*, *Concourse Guidebook*, *The Globe of Tineri*, *Gatewright's Notes*;
  - *Closing of the Gates* (written by Zariel FurrTail), *Dockmaster's Log*, *A Letter Home* and *Lamplighter of the Dome*;
  - two rare ones: *The Quiet Gate* and *The Crown's Last Decree*.
- **The gates have names.** Use a dead gate on the Ring and it tells you where it once led: Tineri the Crown City, the Seas of Lopan, Meadowland, the Sky Realm of Eon, the Garden of Hollow, the Misty Veil, Yemora, the BurTINAIN Delta, the Badlands, the Tower of Mershintine, and the quiet gate, which has no name painted on it at all.
- **The Globe of Tineri** in the Concourse turns out to be the Network's heart. Its flame keeps every gate tuned, and someone has kept it burning all this time.
- **Clean tooltips.** Item tooltips are now a neat panel of short lines instead of one long strip across the screen:
  - the item's name, in gold when it's enchanted or a relic;
  - its durability;
  - an **Enchantments:** list, each enchantment in amber with what it does beneath it in grey;
  - any note, such as Sky Relic or what a bauble does.
  Long button hints now wrap the same way.
- The lore wiki has a new section on the sphere and the Ring of Gates.
- Removed Attam.

## Alpha v0.1.139: The Nexus V: The Grand Nexus

The Nexus has been rebuilt as the megastructure it was always meant to be.

- **A sphere of iron and brass**, 112 blocks across, floating in space above Marshintine. It's plated in riveted iron with brass seams and ribs, banded with windows and glowing strips of amber light, and topped with a great **dome of skylights**.
- **A belt round its middle** holds a window gallery and twelve tall doorways.
- **The Ring of Gates** circles the sphere on twelve bridges, carrying the twelve great portal gates and the traders' stalls. A **lantern ring** floats above it on six struts, and six docking arms reach out below, where the old trade ships berthed.
- **Above:** a brass crown and spire, with two antenna masts beside it.
- **Below:** a long spindle with amber window slits and a ring of its own, ending in an antenna. From end to end the Nexus is over 230 blocks tall.
- **Inside, the Grand Concourse:**
  - beneath the skylit dome, at its heart, sits a **great riveted globe** on a stepped dais, ringed with candles, with a fire glowing through its seams and a little tower on top;
  - around it are a canal, garden trees and lamp posts;
  - **two galleries** ring the walls, reached by four ladder towers;
  - a NeroStone chandelier hangs under the dome, and machine decks of brass pipework fill the space below the floor.
- **New block:** riveted Nexus iron.
- The underside of the Nexus now draws properly from below.

### For developers

- `MarshintineNexusHub` rebuilt: the sphere, rings, spire and spindle.
- Smooth Stone state 125, tile 218.
- `MarshintineMeshBuilder.noDeepCut` is set on the Nexus.
- The Crossing's shape checks moved to V01139GrandNexusTest, which runs 28 checks.
- Removed Attam.


Maintenance fixes made on 26 December (in v0.1.139's files):
- **No crossing to the Nexus in co-op.** Every other gate refuses a player who is hosting or joined to a co-op game
  (co-op only runs in the Highlands), but the Undercity's live portals took you to the Nexus anyway. They now refuse
  too, with the same message; coming home from the Nexus always works.
- **Safer Nexus and Undercity saves.** `nexus.txt` (where you crossed) and `undercity.txt` (every station's breakers
  and whether its city is awake) were written straight over the old file, so a crash mid-save could leave them empty
  and put every woken station back to sleep. Both are now written atomically, like every other realm file. A damaged
  `nexus.txt` ("NaN" or an absurd number) is ignored instead of placing you nowhere.
- **CI is green again.** A maintenance check was stricter than it needed to be: v0.1.134 rightly made blasts tell the
  Void Storage Network about removed blocks, and the check now allows that.
- Tests: MaintenanceTest (nexusAudit, 12 new checks).
## Alpha v0.1.138: The Nexus IV: The Crossing

You can reach the Nexus.

- **The crossing.** In a woken Undercity Station, hold your **Nexus Portal Key** up to one of the live portal arches on the platforms. It opens, and you step out onto the Nexus, high in space above Marshintine.
- **The Nexus.** It's a great brass wheel floating among the stars, with the world turning far below: seas, lands and drifting cloud, with a thin rim of air at its edge.
  - **The Grand Concourse** sits at its heart: a tiled plaza ringed in brass, a canal circling the middle, garden beds with trees, lamp posts, and a tall **brass clock tower** with amber clock faces and a light at its crown.
  - **Twelve spokes** run out through brass arches to the **Ring of Gates**.
- **The Ring of Gates.** Twelve great portal gates stand around the outer ring, one at the end of each spoke. Once they went everywhere. Now all are dead but one: the southern gate, the **Undercity line**, which takes you home.
- **Traders' stalls** line the ring under white canopies, empty now, though a few still hold a chest.
- **Falling off** the edge sends you back down to the platform where you crossed, safe and sound.
- **No bosses, monsters, champions or wild animals on the Nexus.** It was a place of trade. Only your own tamed companions come with you.
- **New advancement:** *The Crossing*.
- **Undercity haze.** On the vault floor the haze is now a smoky blue-grey, so the far halls fade into murk instead of shining like open sky.

### For developers

- New dimension 4, `MarshintineNexusHub`, with its own region folder `the_nexus`. The return point is saved in `nexus.txt`.
- V01138CrossingTest runs 30 checks.
- Removed Attam.

## Alpha v0.1.137: The Nexus III: The City Wakes

The Undercity Stations can be woken.

- **Security.** A wall of glass now runs across the platform hall, broken by twelve **ticket gates**, airport style: railed queues, a brass scanner arch with an amber lamp, and a gate of brass bars. Hold a **Nexus Portal Key** and use the gate: the scanner chimes and the gate folds back. The key is your ticket and you keep it. Without one, a worn brass voice asks for "Tickets, please."
- **The breakers.** Three brass cabinets stand on the galleries due east of the false sun, on levels 3, 8 and 12. Throw them in the order the morning trains ran: **market, hotel, offices**. Get it wrong and the breaker sparks and trips, and every breaker in the station falls open again. The station's journals hold the clues.
- **The Starcradle.** With all three breakers closed, set a **Void Star** in the cradle in the middle of the gardens. It blazes violet, light runs up the walls, and the city wakes:
  - the twelve **portal arches** on the platforms hum into swirling light;
  - the great **billboards** round the vault light up red and violet again, flickering and stuttering like old signs;
  - the vault stays bright through the night, and the halls take on a warm glow.
- **Haze in the vault.** On the garden floor and the lower levels, a soft blue haze now closes in, so the false sky a hundred blocks up fades into the distance like a real sky. It clears as you climb past the middle levels.
- **New advancements:** *Tickets, Please*, *The Morning Trains* and *The City Wakes*.
- Each station remembers its own breakers and power, saved with the realm.
- The security hall, the breakers and the dark billboards come with new realms. In older realms' stations, the Starcradle takes the star straight away.

### For developers

- New class `MarshintineUndercityPower`, which keeps each station's state in `undercity.txt` in the realm folder.
- Smooth Stone states 119 to 124 and tiles 212 to 217.
- genVersion 167.
- Showcase command `ucpower`.
- V01137CityWakesTest runs 59 checks.
- Removed Attam.

## Alpha v0.1.136: The Nexus II: The Undercity Station

Beneath the Highlands the Marshintine Portal Network built its great stations. Now you can find them.

- **The Undercity Stations.** Each is a city in its own right, thirteen levels deep and 168 blocks across, buried under the hills. Look for a small brick station house on the surface with a shaft and ladder dropping into the dark. They're rare, so finding one is an expedition.
- **The Great Vault.** A round atrium open through all thirteen levels, with a false sky painted across its ceiling and a sun of NeroStone at its heart. On the floor are gardens: lawn and flowers, six trees, a ring path and a pond. In the middle of the pond stands the empty **Starcradle**.
- **Galleries on every level** look down into the vault, railed in glass and lit with lanterns, with stairs climbing between them. Two **sky bridges** cross the vault on levels five and ten. Greenery trails down from the edges, and the great **glowing billboards** in red and violet glass hang broken and overgrown.
- **The platform.** Level one is an old grand train station: platforms on either side of the Nexus line, benches and lamp posts, and along the far wall twelve tall **brass portal arches** to the Nexus, dead and dark.
- **Behind the arches,** staff doors lead into the **maintenance tunnels**, where the engineers' lockers still stand. Very rarely, one holds a spare **Void Star**.
- **Up through the city:**
  - Levels two to five are the **market concourse**, with traders' stalls and chests.
  - Levels six to eleven are the **Brass Lantern hotel**: corridors of rooms with beds and lamps.
  - Levels twelve and thirteen are the **offices of the Network**, with shelves, desks and the stationmaster's chests. The stationmaster kept a spare Nexus Portal Key or two.
- **Twenty-five handwritten books** of the Undercity tell its story, from stationmasters, porters, traders, hotel guests, the security sergeant, the vault's painter and gardener, a girl who stayed, and the last crossing. Some hold the secret of waking the city.
- **New blocks and items:** MPN Sky Panel, Brass Plate and Station Tile to build with, and the **Void Star**: four voidsilver at the corners and four gloamite on the sides, round a Void Eye. Its purpose comes in the next update.
- **New advancement:** *Mind the Gap*, for finding an Undercity Station. Nothing hunts in the vault under the false sun.
- New realms only. Older worlds are left as they were.

### For developers

- New class `MarshintineUndercity`.
- Smooth Stone states 114 to 118, tiles 207 to 211, items 638 to 641, and loot tables `mpn_market_chest`, `mpn_hotel_chest`, `mpn_office_chest` and `mpn_maintenance_locker`.
- 25 journals in family `mpn`, three of them rare.
- genVersion 166.
- V01136UndercityTest runs 88 checks.
- Removed Attam.

## Alpha v0.1.135: The Nexus I: The Ring in the Sky

The first Nexus update. Look up.

- **The Nexus hangs in the sky.** High in the north-east, a great brass wheel turns slowly: the station of the Marshintine Portal Network, built by the Kingdom of Tineri, floating in space above the world. Its rim lamps glow warm at night, and a faint ghost of it stays even by day. If you watch long enough, one of its dead portals flickers as if it remembered. From the Sky it looks much closer.
- **The Nexus Portal Key.** Long ago you needed one of these to reach the Nexus, from an MPN station or a great access gate. The stations are silent now, but the key still hums. Right-click it and it leans toward the ring, and sings when you look straight at it. Look for keys left behind in abandoned villages, cellars and watchtowers.
- **The MPN's papers.** Among the books of the empty villages you'll now find the Network's own: ledgers, timetables, tickets and notices that tell of the Nexus, the stations and the last crossing.

### For developers

- New class `MarshintineNexus`: the sky wheel is drawn by `HorizonSkyRenderer`, and visibility is set by the game each frame.
- Item 637 is the Nexus Portal Key.
- New lore family `mpn`. One village book in four is an MPN paper, and `marshintine:mpn*` and `marshintine:nexus*` tables use it.
- V01135NexusRingTest runs 18 checks.
- Removed Attam.

## Alpha v0.1.134: Audit IX

A check of everything since the last audit, plus older systems that hadn't been looked at yet.

- **Fixed: crops behaved oddly between worlds.** Crops from the Highlands could keep growing while you were in the Hollow or the Sky, putting stalks into that world at the same spot, or be forgotten for good. Every crop now belongs to its own world and only grows there. Tilled soil, fertiliser, watering cans and sprinklers belong to their own world too.
- **Fixed:** a sprinkler outside the Highlands could break watering for every crop nearby.
- **Fixed:** a VoidNet import or export bus destroyed by an explosion kept working where it used to be.
- **Fixed:** the title-screen music counted towards the Compendium's *Lend an Ear*.
- **Fixed:** walking to a loch and straight back could cut the moor's wind off with a click instead of fading.

### For developers

- `FarmPlot.dim` is new. Crop and soil keys now use `MarshintineStorage.chestKey`, and crop save lines gain an optional seventh field (the dimension) that older versions ignore.
- `MachinesGlue.blockBlasted` now also sends `block_broken` to `MarshintineVoidNet`.
- V01134AuditTest runs 16 checks.
- Known and left for a later, gated worldgen change: Hollow derelict airships appear more often than intended, because of a signed modulo in `derelictOf`. Changing it now would move existing ones.
- Removed Attam.

## Alpha v0.1.133: Soundscapes VIII: Coda

The last of the Soundscapes updates. The Compendium now listens with you.

- **The Compendium keeps a list of the music you've heard** in each realm, from the game itself and from jukebox discs.
- **Six new advancements:**
  - *Lend an Ear*: hear 10 different pieces.
  - *Every Note*: hear 40 different pieces.
  - *After Dark*: hear a piece that only plays at night.
  - *A Tune of Your Own*: play your first note on a Clarsach.
  - *Bard of the Glen*: play 200 notes on a Clarsach.
  - *Remembered*: carry The Five Knights disc.
- **The music title steps aside** when an advancement pops up in the corner, so the two never overlap.
- **The wiki's Audio page now lists all 61 pieces** in the game and where each one plays.

### For developers

- The Compendium saves `heard <track>` and `notes N` lines, which older versions skip.
- New trigger kinds `heard:N` and `notes:N`.
- New script events: `disc_played` when a disc goes into a jukebox, `clarsach_played` for each note, and `night_music` when a night piece begins.
- V01133SoundscapesCodaTest runs 20 checks. The V0120 trigger audit knows the two new kinds.
- Removed Attam.

## Alpha v0.1.132: Soundscapes VII: Under the Surface

Small touches that make the sound feel like it's in the world.

- **Under water, everything goes dull.** Dive into a loch and the music turns low and muffled, and the land's sounds fade almost to nothing. Come up for air and it all comes back clear.
- **Walls keep the weather out.** Step inside a house or under a roof and the wind and leaves outside go quiet. The birds can't be heard through the walls. Caves, the Hollow and the Veil still surround you wherever you stand.
- **Now playing.** When a new piece of music begins, its name fades in at the top right for a few seconds. Turn it off with **Settings → Accessibility → Music Titles**.

- The Lore page of the wiki now tells of the Nexus: the Marshintine Portal Network's station above the world.

### For developers

- Music voices now honour `muffle` with a stereo low-pass. The music director sets it when the camera is under water.
- `MarshintineAmbience.placeScale(bed, openness, underwater)` sets the bed's loudness from how much sky the camera sees and whether it is under water.
- The music-title line uses the new option `audio.musicToasts`.
- V01132SoundPolishTest runs 16 checks.
- Removed Attam.

## Alpha v0.1.131: Soundscapes VI: The Clarsach

Play your own music in the Highlands.

- **The Clarsach,** a small Highland harp you can play.
  - Hold it and right-click to pluck a string. The note follows where you look: low when you look down, high when you look up.
  - It covers two octaves of a pentatonic scale, so every note sounds good together. You can play a tune just by moving your view.
  - Sneak and right-click to strum a chord.
  - Craft it from a rose gold ingot and a plank frame strung with string, or find an old one left in an abandoned village.
- **A new music disc, *The Five Knights*:** a slow lament in five passages, one for each knight who gave their life and soul to bind Lord Vesprinc away: Ava Luvien, Skarini Asfell, Zariel FurrTail, Scortin Van Douric and Smerkin Vasteel Croti. It lies in the Fortress of Yemora.
- All of it is original sound, made by the game.

### For developers

- New class `MarshintineClarsach`. Each note is a Karplus-Strong string with a 0.14 s cooldown between notes. Pressing right-click runs through `MarshintineSubsystemOrchestrator.handleRightClickAny`.
- Item 635 is the disc (jukebox state 25) and item 636 is the clarsach.
- V01131ClarsachTest runs 19 checks.
- Removed Attam.

## Alpha v0.1.130: Soundscapes V: The Living Land

The land now has a sound of its own under the music.

- **Ambient beds that follow where you stand:** wind on the moor, water lapping at the lochs, surf on the open sea, leaves in the woods, the hush of snow, a rumble in the caves. The Hollow hums, the Veil shimmers and the Sky has a thin high wind. Walking from one to the next cross-fades between them over a few seconds.
- **Calls over the top:** curlews and songbirds on the moor by day, birds in the woods, owls after dark, gulls by the sea and drips in the caves. Rain keeps the birds quiet, and every call has a subtitle.
- Ambience follows the Weather volume slider.
- **New Soundtrack button** in the launcher's Releases tab: it opens *Marshintine: Volume Alpha*, every piece of the soundtrack so far, on YouTube (https://youtu.be/e94DgVthQuQ). The link is also in the README and the wiki.
- All of it is synthesised by the game; nothing is sampled.
- **The Sky is easier on the eyes.** The light is softened, the sky is a deeper blue, and the cloud floor and drifting clouds are a soft grey-white instead of glaring white.

### For developers

- New class `MarshintineAmbience`. The pure helpers are `bedFor(tags)`, `callFor(tags, rng)`, `loop(bed)` and `render(call, rng)`, and the beds play through the `BedStream` mixer stream.
- The music director now adds a `sea` tag over ocean biomes.
- In the Sky, `MarshintineSky.LIGHT` (0.80) scales the terrain daylight and `CLOUD_LIGHT` (0.70) shades the cloud layer. `MarshintineSky.fog(ex)` gives the sky colour, and cloud blocks are painted `CLOUD_RGB` (DCE2EC).
- V01130LivingLandTest runs 20 checks.
- Removed Attam.

## Alpha v0.1.129: Soundscapes IV: Highland Nights

The fourth Soundscapes update. The Highlands now have music that only plays after dark.

- **Three new night pieces.** They wait for sunset and never play by day:
  - *Peat Smoke & Stars*: a slow Dorian lullaby for the open moor.
  - *The Loch at Midnight*: tide-like notes drifting from ear to ear, by lochs, rivers and the sea.
  - *Owl Light*: a low drone for woods and snowfields.

  Underground, the caves keep their own music.
- **A new music disc, *Highland Nocturne*:** a slow waltz over the sub. Look in the chests of abandoned villages, watchtowers and village cellars.
- All original music, written by the game.

### For developers

- New piece list `MarshintineSoundtrack.NIGHTS`, tagged `nightfall`. The director scores a nightfall piece -1 whenever the context has no `night` tag.
- Item 634 and jukebox state 24 (`DEEP_DISC_COUNT` is now 6).
- V01129HighlandNightsTest runs 13 checks.
- Removed Attam.

## Alpha v0.1.128: Soundscapes III: Mist and Silver

The third Soundscapes update. The Misty Veil had a single piece of music; now it has four.

- **Three new Veil pieces**, built on a new sound called the tide: notes drift up the chord and back down again, sweeping from your left ear to your right like slow water.
  - The Grey Tide: Phrygian, misty and uneasy.
  - Skeer Glass: Lydian, bright and glassy, like the Veil's shards.
  - What the Mist Keeps: a slow heartbeat under the fog.

  They play only in the Veil, alongside Silver Veil.
- **A new music disc, *Silver & Salt*.** The Veil has no chests, so it drops from its two bosses (the Cairn Colossus and the Loch Leviathan) and, very rarely, comes up on a fishing line in the Veil.
- All original music, written by the game.

### For developers

- New accompaniment pattern `tide`. New piece list `MarshintineSoundtrack.VEIL`, which the music director now picks from.
- Item 633 and jukebox state 23 (`DEEP_DISC_COUNT` is now 5).
- V01128MistAndSilverTest runs 13 checks.
- Removed Attam.

## Alpha v0.1.127: Soundscapes II: The Hollow Breathes

The second Soundscapes update. The Hollow's music was all piano; now it breathes as well.

- **Four new Hollow pieces**, built on the low drone and the sub:
  - Spore Drift: drifting in the Sporewood and the Mouldfen.
  - The Barrens Breathe: a slow heartbeat across the bone Barrens and the basalt spires.
  - Gloam: a dark drone under the Gloomcaps.
  - Between Void and Light: the slowest piece in the Hollow, for anywhere in it. It's named for the place where Lord Vesprinc is sealed.

  As before, Hollow music only plays in the Hollow, and Highland music never does.
- **Two new music discs.** *Escoterra*, a slow heartbeat for the place none go and none come back from, found in Hollow ruins and the Abyss's resting places. *Five Lanterns*, a drone for the five knights of Yemora, found in Hollow reliquaries and the cathedral.
- All original music, written by the game.

### For developers

- The four pieces are added to `MarshintineSoundtrack.HOLLOW`, and the two discs to `DEEP_DISCS` (now 4 long, items 629 to 632, jukebox states 19 to 22).
- V01127HollowBreathesTest runs 17 checks.
- Removed Attam.

## Alpha v0.1.126: Soundscapes I: Under the Hill

The first of the Soundscapes updates. The caves and the deep now have music of their own, slow and low, built for the dark.

- **A new instrument: the drone.** A soft, dark tone held under the music that slowly brightens and dims over many seconds, so it seems to breathe.
- **Four new pieces underground.**
  - Drip Stone (caves): a drone with notes falling like drips of water.
  - The Long Dark (caves): two low thumps to the bar, like something huge asleep in the rock.
  - Roots of the Mountain (the deep): an old, slow Dorian drone.
  - Where the Light Ends (the deep): the lowest and slowest piece in the game.

  They join Lanterns in the Deep and Forges of the Ancients and never play above ground.
- **Two new music discs.** *Under the Hill* (mineshaft and geode chests) and *Stone Lullaby*, a lullaby in three over a slow heartbeat (dwarven galleries and deep spheres). Both play in a Highland Jukebox.
- All of it is original music written by the game itself, as always.

### Also in this release

The daily maintenance fixes from 2026-12-25 are kept: the release build now falls back to the Zulu JDK when Temurin can't be fetched, hoppers and dispensers keep to their own world, and blasting charges spill containers instead of deleting them.

### For developers

- `MarshintineSoundtrack.Inst.DRONE` and `drone()`. New accompaniment patterns `drone` and `heartbeat`. New piece lists `DEPTHS` and `DEEP_DISCS`.
- `MarshintineMusic.FIRST_DEEP_DISC` and `deepDisc()`. Jukebox states 19 and 20.
- V01126UnderTheHillTest runs 24 checks.
- Removed Attam.

## Alpha v0.1.125: Bug Hunt VIII

The last of the eight bug-hunt releases (v0.1.118 to v0.1.125).

- **One way to die.** The game had a second, leftover respawn path for drowning that could never run. It skipped the food reset and the journey home that every other death gets. It's gone; drowning goes through the same respawn as every other death.
- **Showcase tooling:** a showcase script with no world set now starts in the Highlands, rather than in whichever world the previous run saved.

Maintenance fixes made on 25 December (in v0.1.125's files):
- **Hoppers and dispensers keep to their own world.** Like chests before v0.1.122, they were keyed by position only. A
  hopper in the Veil, the Hollow or the Sky pulled items out of (and pushed them into) the Highland chest at the same
  coordinates, and shared its own load with a Highland hopper there. They now use each world's own container key;
  older saves' machines are adopted the first time they are used, as chests are.
- **Blasting charges no longer destroy what is in a chest.** A blast removed chests, hoppers, dispensers, barrels and
  crates without spilling them, so their items were lost (and turned up again in any chest later placed on the same
  spot). Blasted containers now spill like broken ones, unopened loot included, and a Void Drive that still holds items
  survives the blast.
- **Linux arm64 builds are back.** The Temurin JDK download service went offline, and the arm64 build machines, which
  have no copy of it cached, failed in most release builds since v0.1.106, so several releases (v0.1.125
  among them) have no Linux aarch64 packages. The build now falls back to the Zulu build of Java 21 when Temurin can't be fetched.
- Tests: MaintenanceTest (machinesAudit and ciJdkFallback, 9 new checks).

### The bug hunt in numbers

The eight releases fixed 27 bugs: fishing (7), respawning and travel between worlds (7), wolves (2), per-world records for chests, signs, campfires and displays (6), co-op (2), loot (1), and tooling (2). Four of those were problems my own earlier fixes in this run introduced, and all four were fixed within the run. The full list is in the devlog.

### What's next

The roadmap from here to Beta v1.0.0.0 starts with the Soundscapes update in v0.1.126.

### For developers

- V01125BugHuntTest runs 4 checks.
- Removed Attam.

## Alpha v0.1.124: Bug Hunt VII

The seventh bug-hunt release finishes the work on keeping each world's things separate.

- **Item frames, weapon racks and armour stands keep to their own world.** Like chests, signs and campfires before them, they were remembered by position alone. A frame in the Misty Veil by a portal, at the same spot as a frame back home, showed and handed out the Highland frame's item. Each world's displays are now its own, and the renderer skips other worlds' displays.
- **Older saves carry over** the same way chests do. A display outside the Highlands saved by an older version is taken over by its own world the first time it's used there. That only happens for realms last saved before per-world records.

### For developers

- `MarshintineDisplay.key` adds a world prefix (`d<world>|`) outside the Highlands, with `keyWorld` and `bare` to read it back.
- V01124BugHuntTest runs 4 checks.
- Removed Attam.

## Alpha v0.1.123: Bug Hunt VI

The sixth bug-hunt release.

- **Campfires no longer tip out your food when you change worlds.** Portals to the Misty Veil arrive at the same X and Z. While you were in the Veil, a campfire cooking back home was checked against the Veil's blocks, found to be "gone", and tipped its food onto the ground in the Veil. Fires now belong to their own world and simply wait while you're away.
- **No more floating sign text.** Sign text was drawn for every sign in the realm, whatever world you were in and whether the sign still stood. Text from signs by a Highland portal floated in the air in the Veil, and text stayed in mid-air after a sign was blown up. Text is now drawn only on a sign that's actually there, in its own world.
- **The v0.1.122 chest carry-over is now safe.** When an older save was carried over, a Highland chest's contents could in rare cases move to a chest at the same spot in another world. A save now records that it uses per-world records, and the carry-over (for chests, signs and fires) only happens for realms last saved before this change.

### For developers

- `MarshintineStorage.legacyKeys`. Realm flag bit 1 marks per-world keys (older versions ignore it). Added `MarshintineSigns.blockAt`; campfire and sign keys go through `MarshintineStorage.chestKey`.
- V01123BugHuntTest runs 11 checks.
- Removed Attam.

## Alpha v0.1.122: Bug Hunt V

The fifth bug-hunt release fixes the known issue logged in v0.1.121.

- **Each world keeps its own chests.** Chests, barrels and crates were remembered by position alone. A container in the Misty Veil, the Hollow or the Sky at exactly the same coordinates as one in the Highlands would share its contents, and so would unopened structure loot. Quick-stack could also reach across worlds. Containers outside the Highlands now carry their world in their record.
- **Old saves carry over.** Highland chests keep the same records as before, so nothing changes there. A chest in another world saved by an older version moves to its world's own record the first time you open it, break it or connect it to a Void Net, and unopened loot there still rolls as normal.
- Leaving a realm now also forgets its parked wolves straight away, rather than waiting for the next realm to load.

### For developers

- `MarshintineStorage.dimension`, `chestKey`, `keyDimension`, `plainKey` and `adopt`.
- V01122BugHuntTest runs 8 checks, including an older save's chest being adopted and per-world quick-stack.
- Removed Attam.

## Alpha v0.1.121: Bug Hunt IV

The fourth bug-hunt release.

- **Co-op stays in the Highlands.** Every gate already refuses co-op players, but you could still start hosting while standing in the Misty Veil, the Hollow or the Sky. That put your guests in a world the co-op sync doesn't support. Hosting now asks you to go back to the Highlands first.
- **The Void Heart respects co-op too.** Recalling to a Rift Anchor in another world now does nothing while you're hosting or joined, and your Rift Shard isn't used up.
- **A cast line doesn't follow you through a portal.** If you walked through a gate with your line out, the bobber stayed "in the water" at the old coordinates in the new world, and reeling in caught fish from the world you'd left. Changing worlds now reels the line in.

### Known issue (found, not yet fixed)

- Chests are remembered by their position only, not their world. In theory, a chest in another world at exactly the same coordinates as one you've already used would share its contents. It's very unlikely to happen. Fixing it needs a careful change to the save format, so it's planned for later rather than rushed into a bug-hunt release.

### For developers

- V01121BugHuntTest runs 4 checks.
- Removed Attam.

## Alpha v0.1.120: Bug Hunt III

The third bug-hunt release. Two of these fixes correct problems that my own v0.1.118 change introduced.

- **No crash when a boss kills you in another world.** In v0.1.118, dying away from the Highlands started the trip home on the spot. A boss attack, such as the Drowned Regent's decree, can land in the middle of the game's pass over every creature. Changing worlds at that moment rebuilt the creature list mid-pass, which could crash the game. The trip home now waits until the start of the next moment of play.
- **The Hollow's void no longer kills you and then moves you.** Falling into the Hollow's void costs health before you're dragged back. If that cost was fatal, the game still dragged you to the Hollow's landing point, even though you'd already respawned. Now a fatal fall just sends you home.
- **No fall damage carried through portals.** Arriving in the Hollow, coming back from it, being dragged out of the void, and walking back through Veil or Sky gates all kept any fall that was in progress, so you could take damage on landing for a fall you never finished. The same applied to a host teleporting a co-op player. Every one of these now starts you fresh.

### For developers

- `MarshintineGameApp.homePending` and `finishHomeRespawn()`.
- V01120BugHuntTest runs 5 checks.
- Removed Attam.

## Alpha v0.1.119: Bug Hunt II

The second bug-hunt release.

- **Wolves you tell to sit now stay where they sit.** Before, every tamed wolf in the realm followed you through any portal, including wolves left sitting at home. They kept their old coordinates, so in the Sky they often fell into the void, and in the Hollow they could end up inside rock. Sitting wolves now stay in their own world and are waiting when you come back. The save remembers which world each wolf is in.
- **Wolves at your heel arrive with you.** A wolf following you through a portal now appears beside you on the other side, not at its old coordinates in the new world.
- **Fishing rods wear out.** The Cobalt Rod and Sky Rod showed a durability bar but never lost any. Each catch now costs one use, and Unbreaking helps as it does on tools. A broken rod won't cast until you mend it at an anvil.
- **Switching items reels your line in.** If you changed to another item with a line out, the bobber stayed in the water forever and the line kept trailing from your hand. Changing items now reels it in.
- **The fishing line really is visible now.** The v0.1.118 fix looked for a slightly different shade of grey from the one the rods actually use, so the line stayed dark. The rods now show a pale line.

### For developers

- `MarshintineVeilGlue.parkedWolves` and `companionsPending`. `World.wolfDims` is saved in a new trailing `WDMS` tag. It's written last, so older game versions still read everything else in the file.
- V01119BugHuntTest runs 11 checks, including a save round trip of wolves in three worlds and an old save that has no world marks.
- Removed Attam.

## Alpha v0.1.118: Bug Hunt I

The first of eight bug-hunt releases. No new features, only fixes.

- **Fishing lines no longer pass through walls.** A cast used to fly straight through stone, floors and roofs to any water within 14 blocks. It now stops at the first solid block.
- **You can fish in water with kelp or seagrass in it.** The cast only recognised plain loch water, so waterlogged plants refused a line. Water round them counts now.
- **Fishing rods show their line again.** The line on the Fishing Rod, Cobalt Rod and Sky Rod icons was drawn nearly black and disappeared against the dark slots, so the rods looked like bare sticks. It's now pale. The change is made in memory; the atlas file is untouched.
- **Dying in another world brings you home.** A death in the Misty Veil, the Hollow or the Sky respawned you at your bed's coordinates, but inside the world you died in, often in the void or inside rock. You now wake in the Highlands, at your bed.
- **Beds outside the Highlands no longer move your respawn point.** You can still rest in one at night, but your respawn point stays at home, which is what caused the problem above.
- **Chest loot never comes in oversized stacks.** The Heart of Eons crypt, the Shattered Tower's crown and the battle tower top could put two enchanted books in one slot, sharing one enchantment. Anything bigger than its stack size is now split across slots, so each book has its own enchantment.
- **Showcase renders** no longer leave a screen open from one shot to the next. This only affects development tooling.

### For developers

- `MarshintineGameApp.homeForRespawn()`, `MarshintineSeas.paleLine()`.
- V01118BugHuntTest runs 11 checks, including a real cast through a wall and into waterlogged water.
- Removed Attam.

## Alpha v0.1.117: Fishing Baubles

Four new baubles for anglers, and the pearl to set them with:

- **Angler's Charm** (charm): a little feathered fly. Fishing treasure is 3 points likelier, and two charms make 6.
- **Pearl Ring** (ring): fish bite 12% sooner. Two rings make 24%.
- **Tidewarden Amulet** (amulet): once Scortin Van Douric's. Treasure is 5 points likelier, and catches come up bigger. It can't be made, only found: in sea temples, sunken lochs, or as rare fishing treasure.
- **Net-Maker's Belt** (belt): one catch of fish in five comes up doubled.
- **Loch Pearl**: a pale pearl from the deep, found as fishing treasure and in sunken lochs and sea temples. Set one in rose gold for a Pearl Ring.

Wear two Angler's Charms and the Tidewarden and treasure rises from one catch in twenty to about one in six. Add two Pearl Rings and the Fisher's Cap, and fish bite almost twice as fast.

### For developers

- Items 624 to 628.
- `MarshintineBaubles.treasureBonus`, `extraFishChance` and `doubleCatchChance`.
- V01117FishingBaublesTest runs 10 checks.
- Removed Attam.

## Alpha v0.1.116: The Seas Open

Fishing now works in every water of every world.

### Eleven new fish

- **Highlands:** Atlantic Salmon in rivers and lochs, Loch Pike in the peat bogs, and Arctic Char in frozen rivers and cold shores.
- **The sea:** Herring (smoke it into a Kipper), Mackerel, and the **Lopan Crab** in kelp and coral.
- **The Sky:** Skyfin and fat golden Cloud Carp in the Sky's ponds.
- **The Hollow:** Gloomfish that hunt by their own light, and Voidling Eels (smoke one over peat).
- **The Misty Veil:** Mistfish.

The Rose Kiln cooks every one, and cooked fish are far more filling.

### Treasure

One catch in twenty is treasure: rose gold, amethyst, Heart Shards, baubles, a harpoon, a music disc, or a waterlogged **Fisher's Log**.

### Rods and enchantments

- **The Fishing Rod can finally be crafted.** Its recipe promised three sticks on the diagonal and two string, but it never existed.
- **New rods.** The **Cobalt Rod** (fish bite 15% sooner) and the **Sky Rod** (35% sooner, more treasure).
- **New enchantments.** **Lure** makes fish bite sooner. **Luck of the Deep** brings more treasure, and now and then an extra fish.

### The Fisher's Logs

Ten new books from the harbour of Lopan, the BurTINAIN Delta, the Sky's ponds and the Hollow's pools: the night the fleets burned, the herring girls, the net-maker who mended the Knight of the Sea's nets, and the rare *Scortin's Last Letter*. Find them on the hook, and in sunken lochs and sea temples.

### For developers

- Items 600 to 623; `MarshintineSeas`.
- Five fishing loot tables; enchantments 26 and 27 with `Fits.ROD`.
- V01116SeasOpenTest runs 24 checks.
- Removed Attam.

## Alpha v0.1.115: The Five by Name

The five knights of Yemora who bound Lord Vesprinc in Escoterra now have their true names:

- **Ava Luvien**, the Knight of Death and Woe and the Key Keeper
- **Skarini Asfell**, the Knight of Light and Life, Guardian of the Meadowland
- **Zariel FurrTail**, the Knight of Void and Magic, Guardian of Realms
- **Scortin Van Douric**, the Knight of the Sea, Guardian of Lopan
- **Smerkin Vasteel Croti**, the Knight of Eloyion and the sky realm, the Candle of Eons

Every book in the Archive of Yemora now tells their story under their own names.

### New books

- **A book in each knight's own hand.** *The Key Keeper*, *Light of the Meadowland*, *Guardian of Realms*, *Tides of Lopan*, and the rare *The Candle of Eons*.
- ***The Lost Names*.** There were hundreds of knights of Yemora once, and their names are lost to the sands of time.
- **Six books in the abandoned villages**, which tell why they stand empty: the famine, the grey cough, and the last crossing through the **Nexus**, the old network of portals between the realms. The rare *What the Nexus Is* explains what happened to it.

There are now 105 books in the game. The wiki has a new **Lore** page.

### For developers

- `MarshintineBooks`: the Yemora and village families grow, and the new rare titles are added to `RARE`.
- V01115TheFiveTest runs 13 checks.
- Removed Attam.

## Alpha v0.1.114: Skysong

The Sky now has its own music. Its six new pieces play only in the Sky, and the Highlands' music stays in the Highlands.

- **Two new instruments.** A deep, warm **sub bass** that swells and breathes under the slow pieces, and a soft **synth pluck** that leads the bright ones.
- **Lullabies.** *Isles Asleep*, *The Cloudbank* and *Under the Glowvines*: slow, warm and low, for drifting between the isles.
- **Bright tunes.** *Windward* bounces along on the pluck, and *Zephyrite Glow* climbs in chimes.
- **For the night.** *Eon's Last Light* is sparse and Lydian, for the tower and the fortress after dark.

### Four new music discs

- **Featherfall**: bright and bouncing. Found in Sky Crypts and outposts.
- **Lullaby for the Eloyion**: a slow minor lullaby. Found in the Shattered Tower.
- **The Knights of Yemora**: a Dorian waltz for the Five. Found in the Archive.
- **Through the Sky Gate**: Lydian chimes. Found in the Temples of Eon.

Play them in any Highland Jukebox. As always, every note is written and played by the game itself.

### For developers

- `Inst.SUB` and `Inst.PLUCK`, and the `lullaby`, `skip` and `glide` patterns.
- `MarshintineSoundtrack.SKY` and `SKY_DISCS`; `MarshintineMusicDirector.sky`.
- Items 596 to 599 use jukebox states 15 to 18.
- V01114SkysongTest runs 15 checks.
- Removed Attam.

## Alpha v0.1.113: The Grand Gateway

### Important fix

In v0.1.112, every block in the world showed the wrong texture. The item sprite sheet grew to 48 rows, but the terrain shader still assumed 32. The shader now reads the sheet's real height, so blocks look right again. Sorry if you played 0.1.112!

### The Grand Gateway of Yemora

The little Sky Gate in the fortress courtyard is gone. In its place stands the **Grand Gateway**: a marble arch 42 blocks high, taller than the keep itself, which you can see over the walls from far across the Sky. Its opening is 14 wide and 24 tall, ringed with lit chevrons. Gold bands its piers, a Sunshard burns in its keystone, and a gold finial tops its pointed crown. It stands on a mosaic dais between two great braziers. Walk through it anywhere to go home to the Highlands.

### A fortress the war broke

The Fortress of Yemora now looks like it lived through the War of Realms:

- Three breaches are torn through its curtain wall. The gatehouse's south wall still stands.
- Many merlons have been knocked off the battlements.
- One corner tower has been thrown down to a jagged stump.
- The keep's roof has fallen in twice, so daylight reaches the Chapel.
- Rubble lies scattered in the courtyard beneath the breaches.

Chests, paths, the stair and the Crypt of Eons are untouched.

### For developers

- Generation version 165. Realms made at 164 keep the whole fortress and its small gate.
- `MarshintineYemoraFortress.gateway`, `ruin` and `gatePortals`: 56 Sky Gate openings tile the arch.
- `MarshintineTerrainRenderer.withRows` puts `MarshintineAtlasMap.ROWS` into the shaders.
- V01113GrandGatewayTest runs 23 checks.
- Removed Attam.

## Alpha v0.1.112: Baubles

Your inventory has a new **Baubles** column with eight slots: an amulet, two rings, a belt, two charms, your back and your head.

### Heart canisters

Monsters sometimes drop **Heart Shards** (three in a hundred), and every boss drops a few. Four shards round a glass vial make a **Heartglass Canister**: use it to gain a heart for good, up to ten. An **Eon Canister** adds two hearts at once, up to five. Craft one from a Heartglass Canister with Sunshard and Astral Gold, or find it in the Sky's richest chests. Past ten hearts, the health bar stacks a new row.

### Packs

Wear a **Highland Satchel**, **Drover's Rucksack** or **Delver's Pack** on your back for a backpack of 18, 27 or 36 slots, with no backpack taking up room in your inventory. The **Eloyion Wings** can go on your back too, which frees the chest slot for armour.

### 22 baubles

- **Amulets**: the Heartglass Locket (+2 hearts), the Amulet of the Furrow (Brigh's blessing: more double harvests), the Seeker's Amulet (more experience) and the Warding Amulet (softer blows).
- **Rings**: Stag's Ring (faster), Miner's Band (digs faster), Ember Ring (fire burns half as much), Loch Ring (twice the breath) and Duelist's Ring (+1 damage). Two of the same ring work twice as well.
- **Belts**: the Forager's Belt (items fly to you from afar), the Drover's Belt (slower hunger) and the Girdle of the Hearth (slow mending).
- **Charms**: Feather, Luckpenny (more monster loot), Hare's-foot (higher jumps), Rowan (wards off harm) and Wolf-fang (+1 damage). The old Rose Gold Charm hangs in a charm slot too.
- **Head**: the Fisher's Cap (fish bite sooner) and the Highland Circlet (mending).

Each one is crafted at the table and also turns up in chests across all three worlds. To put one on, click its slot or shift-click it in your inventory. The wiki's new Baubles page has every recipe.

### Fixes

- The health bar now shows every heart past ten. Before, it never drew more than ten, even with the Twinheart.

### For developers

- Items 571 to 595; `MarshintineBaubles`.
- The item sprite sheet grew from 32 to 48 rows in memory. The PNG files on disk are unchanged.
- player.dat gets an optional trailing `BAUB` tag. The format VERSION is unchanged.
- V01112BaublesTest runs 44 checks.
- Removed Attam.

## Alpha v0.1.111: Fortress of Yemora

The sixteenth update in **The Sky Opens** arc goes to the home of the five knights who bound Lord Vesprinc.

### The citadel

Far across the Sky from the Shattered Tower, the **Fortress of the Knights of Yemora** floats alone on its own rock. Its curtain wall stands eighteen blocks high, with a round tower at each corner and a gate to the south. Inside the courtyard waits a lit **Sky Gate** that leads back to the Highlands.

### The keep

The keep rises four storeys, joined by an open stair:

- **The Great Hall**, where the knights ate at one long table under lanterns.
- **The Archive of Yemora**, a hall of more than a thousand bookshelves in long aisles. Its chests always hold books. There are sixteen new volumes of the knights' own records, four of them rare: the War of Realms, the Eloyion, Escoterra and the oath of the Five.
- **The Knights' Hall**, where five effigies stand for the Five: Ava Luvien, Skarini Asfell, Zariel FurrTail, Scortin Van Douric and Smerkin Vasteel Croti (named in v0.1.115).
- **The Chapel**, with its gold altar and pews.

### The Crypt of Eons

A spiral stair falls from the keep deep into the rock, to the **Crypt of Eons**. It is a true labyrinth, fifteen cells across, different in every realm. Graves line its passages, some dead ends hide a chest, and at its deepest point, the **Heart**, a stone Eloyion keeps the richest chest of all. That chest is one more place the Eloyion Wings may lie.

### Fixes

- The fortress's grass is a plain green instead of the Sky biome's tint.

### For developers

- `MarshintineYemoraFortress`; generation version 164. Older realms have no fortress.
- Six new loot tables, from `yemora_hall` to `crypt_of_eons_heart`.
- V01111YemoraTest runs 37 checks, including a walk through the labyrinth from the stair to the Heart.
- Removed Attam.

## Alpha v0.1.110: The Eloyion

The fifteenth update in **The Sky Opens** arc tells what happened to the tower, and to those who kept it.

### The legend

In the War of Realms, **Lord Vesprinc of the Garden of Hollow** fought to rule every realm, and every old nation fell. In the war's last days he shattered the **Tower of Marshintine** and loosed the **Deronxin**. The **anruni Eloyion**, the guardians the tower made to keep Eon, turned to stone where they stood. Every living thing below changed or died.

**Five knights of Yemora** bound Vesprinc in **Escoterra**, the place between the void and light where none go and none come back. It cost them their lives and their very souls. Ten new **Eloyion parchments** tell the story, three of them rare, in the chests of the tower and the Sky Crypts. The Farmer's Logs now name Vesprinc's war too.

### In the Shattered Tower

- **Stone Eloyion** stand on every gallery, four to a floor, each on a glowing plinth with its wings half-spread and gilded at the tips. Two more guard the Crown Treasury.
- **The Crown's Sky Forge** stands at the summit beside the Quantum Heart.

### Eloyion Wings

The last guardian's wings: wear them in the chest slot and **tap jump twice to fly**, as in Creative. They are super rare, found only in the Crown Treasury (about one chest in eight) and, almost never, in a gallery reliquary.

### The Harvester's set

Weave **bloomgrain** in the usual armour patterns for a straw hat, smock, breeches and boots. Each piece gives every harvest a 15% chance to double, and the whole set **75%**. That covers crops broken or picked, glow berries, and seeds from ferns and grass.

### For developers

- Items 566 to 570; `MarshintineEloyion`; generation version 163.
- Towers in older realms are unchanged.
- V01110EloyionTest runs 31 checks.
- Removed Attam.

## Alpha v0.1.109: The Sky Gardens

The fourteenth update in **The Sky Opens** arc gives the Sky its own farming, and the people who once farmed it.

### New crops

These three grow at full pace only in the Sky, and have no seasons up there. Below the clouds they grow at about a third of the pace.

- **Bloomgrain** grows from **bloom seeds**, as pale stalks with white and pink blossom heads. Three bloomgrain in a row bake a **bloomer loaf** (7 food).
- **Sky carrots** are their own seed, and filling raw. A sky carrot ringed with eight Astral Gold makes a **golden carrot** (9 food).
- **Melons** grow on stems that set striped melons on the soil beside them, like pumpkins. A melon crafts into seven slices, and a slice into seeds.

Bloom seeds turn up when you break the Sky's ferns, and now and then so does a sky carrot.

### Glowvines

- Vines hang under the floating isles.
- The ripe ones glow with amber **glow berries**. Pick them and the vine ripens again.
- Hold glow berries up to the underside of a block to hang a new vine.

### The old farmsteads

About one large, level isle in fifty keeps an old farm:

- A cozy skyroot cottage with a chest, a workbench and a kiln.
- A walled field of ripe Sky crops, watered by a channel.
- Melons on the soil and a scarecrow with a jack o' lantern head.
- A pond for fishing, ready for **The Seas Open**.

### The Farmer's Logs

Every book in a farmstead chest is a **Farmer's Log**. There are 29, written by the families of the High Isles over the years of the **War of Realms**. They tell how the trade with the valley dwindled and the Sky Gates went dark.

- **Tormod Fairlie** farmed the **Ardmeadow** before the war's mages burned it into what travellers now call the Badlands. He lost his family there and carried one sack of seed up the Gate.
- **The MacRaths** lost their sons to the levy. **Grizel Dunvane** left for Lopan. **Brother Fionnlagh** keeps Brigh's shrine. **Calum** waits for letters that never come.
- **Six of the logs are rare finds**, about one book in eight.

### Bug fixes (audit)

- **Highland farms stopped growing after a trip to the Sky.** The farm tracker had no dimension, so in the Sky it looked at your Highland farm's coordinates, found no farmland, and forgot the farm for good. Each dimension now keeps its own farms. The save file is unchanged and old saves load as before.
- **New crops would have painted over other blocks' textures.** Raising the crop count would have made the valley crop painter draw over tiles 133 to 144. It now paints only its own four crops.

### For developers

- Items 557 to 565; melon state 113; glowvine flower metas 120 and 121; crop metas 96 to 119; tiles 191 to 206.
- Generation version 162.
- V01109SkyGardensTest runs 53 checks.
- Removed Attam.

## Alpha v0.1.108: The Sky Forge

The thirteenth update in **The Sky Opens** arc relights the Eonfolk's forge.

### The Sky Forge

**Craft it** from Sky Brick, Sunshard, Sky Brick / Zephyrite, a Highland Anvil, Zephyrite / three Sky Brick. It's a pale brick block with a Sunshard fire in its top.

**Use it** to temper a sword, axe, pickaxe, shovel, hoe or longbow with **sky ore**. Each temper raises its **Skyforged** rank by one, up to V.

| Rank | Takes | Levels | The item |
|---|---|---|---|
| I | 2 Zephyrite | 2 | hits 1 harder, digs 6% faster |
| II | 4 Zephyrite | 4 | +2, 12% |
| III | 6 Zephyrite | 6 | +3, 18% |
| IV | 3 Sunshard | 8 | +4, 24% |
| V | 6 Sunshard | 10 | +5, 30% |

- A longbow's arrows strike harder too.
- Skyforged stays with the item and shows in its tooltip, and the item still takes books at the anvil.
- The forge tells you what the next rank needs, and how much more ore to lay.

### For developers

- Item 556, stone-host state 112, tiles 189 and 190.
- Enchantment 25, Skyforged, made only by `MarshintineSkyForge`.
- V01108SkyForgeTest runs 32 checks.
- Removed Attam.

## Alpha v0.1.107: Sky Relics

The twelfth update in **The Sky Opens** arc fills the Eonfolk's treasure with enchantments the altar has never known.

### Seven relic enchantments

These are found **only in loot in the Sky**. The altar never gives them, but the anvil joins relic books onto gear like any other.

- **Skyrend** (swords and axes, I-III): +1.5 damage a level, doubled in the Sky.
- **Eonward** (armour, I-III): 5% less damage a level, and it lifts Protection's 60% limit to 75%.
- **Cloudstep** (boots, I-II): I halves fall damage; II takes it all.
- **Aethermend** (anything that wears, I): mends a use every 3 seconds while you carry it.
- **Galewing** (the Highland Glider, I-III): glides 12% faster a level.
- **Skyharvest** (pickaxes, axes, shovels and hoes, I-II): a 12% chance a level for any block to give twice its drops. It doesn't go with Silk Touch.
- **Starshot** (the longbow, I-III): arrows fly 15% faster and strike 2 harder a level.

### Past the altar

Sky gear can carry classic enchantments **two levels past their top**: Sharpness VII, Efficiency VII, Power VII, Protection VI and more. The anvil keeps these when it joins, but can't make them. Protection alone still stops at 60% off.

### Where to find them

Every chest opened in the Sky can hold relics. The harder the place, the richer the chest:

- The Crown Treasury of the Shattered Tower always gives them.
- Battle Tower hoards, Temples of Eon, the tower's reliquaries and sky crypts come next.
- Dome outposts and any other Sky chest give them least often.

Books in those chests become **relic books**.

### Easier to read

- Relic gear says **(SKY RELIC)** in its tooltip.
- The anvil now lists every enchantment its result will carry, in gold when a relic is in it.
- Fix: long tooltips no longer run off the right edge of the screen.

### For developers

- Enchantment ids 18 to 24; `MarshintineSkyRelics`; `MarshintineEnchants.topLevel` and `relic`; and a new wiki page, Enchanting and Relics.
- V01107SkyRelicsTest runs 39 checks. V0192 now expects Sharpness to cap at VII.
- Removed Attam.

## Alpha v0.1.106: The Shattered Tower of Marshintine

The eleventh update in **The Sky Opens** arc raises the greatest work of the Eonfolk: a tower that once ran the whole height of the Sky.

### The tower

There is **one in every realm**, somewhere between 1,500 and 2,100 blocks from the home isle.

- **The root** reaches down to the very bottom of the Sky and flares out to more than **110 blocks across**, held by eight great **gold buttress ribs**.
- **The trunk** rises as a hollow shaft of **eon marble and Sky Brick**, 68 blocks across at the root and 52 at the top. A glowing chevron ring between gold courses bands it every 40 blocks, and tall glass windows pierce it.
- **The break**: from about Y 400 to Y 585 the tower is simply gone. Its broken edges are jagged, holed and cracked, and **forty great shards** of its walls hang tilted in the air around the gap.
- **The spire** rises from the break to a **needle at Y 896**, crowned at Y 840 by **eight gold spikes**.
- **The Quantum Heart**: a core of living light runs up the middle from the bottom to the tip, sheathed in quantum stone. Across the empty break it shines bare, so the two halves still seem to hold each other.

### Inside

- A **stair four blocks wide** winds up round the inside of the wall, a full turn every 40 blocks, from the root to the crown.
- At every turn a **mosaic gallery** rings the shaft, open where the stair comes up through it.
- Every other gallery has a **reliquary chest**: eon marble, Sky Brick, Zephyrite, Sunshard, astral alloy and gold, quantum shards, aerclouds, enchanted books and the Eonfolk's books.
- The **Crown Treasury**, under the gold spikes at Y 841, holds two chests of the Sky's best: quantum shards, astral gold blocks, astral weapons and armour, enchanted books and a likely Chunk Loader Stone. Their gear comes with enchantments.

### The Concourse

At Y 300 the tower rises through **the Concourse**, a round meadow isle 190 blocks across. Four paved avenues, lit by lamp pillars, lead to four great **pointed arches** into the **Hall of Arrival**. No other isle, FluxPlain, Crokelin field or biosphere ring comes near the tower, so it stands alone in open sky.

### Fixes

- **Highland champions in the Sky**: the Ultra Elder Coo and the other Highland "infernal champions" could spawn on any Sky isle low enough. They now stay in the Highlands.

### Under the hood

- World generation version 161. Realms made before 0.1.106 have no tower, and their isles are unchanged.
- New loot tables: `marshintine:shattered_tower` and `marshintine:tower_crown`.
- New test `V01106ShatteredTowerTest` (31 checks).
- Removed Attam.

## Alpha v0.1.105: The Sky Crypts

The tenth update in **The Sky Opens** arc buries the dead of the Sky's builders deep in its isles.

### The crypts

Many of the bigger isles, and two Crokelins in five, hide a **crypt of the Eonfolk**: the people who built the Temples of Eon, the Battle Towers and the Sky Brick halls.

- Nothing leads down to it. The only sign is a **grave-light**, a glowing chevron stone set in the grass. **Dig straight down beneath it.**
- Six to twelve blocks of rock overhead hide a **vaulted room of Sky Brick**, five blocks high: 9 by 7, or 13 by 9 in a Crokelin.
- Its floor is chequered with chevron stone, with chevron pillars at the corners and **Sunshard lamps** set in the walls.
- **Lidded sarcophagi** lie down the middle.
- **Two chests** (three in a Crokelin) hold the grave goods: bones, eon marble, glow dust, Sky Brick, Zephyrite, Sunshard and astral metals, sometimes astral gold blocks, quantum shards, enchanted books, Sky Keys or an astral sword.

### Lore of the Eonfolk

Crypt chests usually hold a **book written for that crypt alone**, in a new lore family: the Eonfolk's grave-keepers, brickwrights, lamp-wardens and star-watchers. They tell of:

- why they buried their dead close to the sun;
- the falling stars;
- the Golems they left in the towers;
- the morning the sun stopped;
- and the **Tower of Marshintine**, which once ran from the highest cloud to the lowest rock.

### Under the hood

- World generation version 160. Realms made before 0.1.105 have no crypts.
- The crypts are applied last in the Sky's generation, so the grave-light always sits on whatever lies on top, a fallen star's rubble included.
- New loot table: `marshintine:sky_crypt`.
- New lore family: `crypt`.
- New test `V01105SkyCryptsTest` (19 checks).
- Removed Attam.

## Alpha v0.1.104: The FluxPlains

The ninth update in **The Sky Opens** arc brings the biggest isles yet: long, flat meadows that drift through the Sky.

### The FluxPlains

About **one great stretch of Sky in three** holds a **FluxPlain**:

- a ribbon of grassland **380 to 720 blocks long** and **50 to 80 across**, bent in a gentle curve, with rounded ends;
- a top that is **almost perfectly flat**: it rises and falls by a block or two over hundreds of blocks, so you can run, build and farm across it;
- a lip that rolls down at the very edge, and an underside that is thickest along the spine (about 30 blocks) and thins out to the rim;
- a meadow of **bluebells, thistles, gorse and ferns**, with **groves of oak and Skyroot** here and there along its length;
- the Sky's usual stone and ores beneath: Zephyrite, Sunshard and cobalt.

A FluxPlain stays **meadow-green** whatever Sky biome it drifts over. They keep clear of the home isle and of the Crokelin fields.

### Fixes

- **Wrong place titles in the Sky.** Wandering the Sky could pop up a Highland title such as "Iceberg Sea". The Sky now names its own places: the FluxPlains, the Crokelins, or the Sky biome under you, with "The Sky" beneath.

### Under the hood

- World generation version 159. Realms made before 0.1.104 have no FluxPlains.
- `MarshintineFluxPlains`: plains are cached per cell, because the mesher asks about every column.
- New test `V01104FluxPlainsTest` (20 checks).
- Removed Attam.

## Alpha v0.1.103: The Crokelins

The eighth update in **The Sky Opens** arc fills parts of the Sky with crowded fields of tall, sheer isles, and keeps the sun up for good.

### Crokelin fields

About **three regions of the Sky in ten** hold a **Crokelin field**: a stretch some six hundred blocks across where the isles crowd together and stand tall.

- **Crokelins** are massive pillars of rock up to **115 blocks deep**. Their sides fall sheer, and even at the rim a Crokelin is more than half its full depth.
- Their tops rise in **ledges and terraces**, stepping up as much as **25 blocks** towards the middle. Grass, flowers and trees grow on every step.
- At a field's heart nearly every space holds one. They stand shoulder to shoulder, tier above tier, with sky between the tiers, and one never grows into the next one down.
- The fields fade out gently towards their edges into the ordinary Sky. The home isle's surroundings stay open.
- All that rock carries the Sky's ores, Zephyrite, Sunshard and cobalt, so a field holds more than twice the stone of the ordinary Sky: the richest mining above the clouds.
- Crokelins keep their biome, trees, waterfalls, stars and towers. A Battle Tower on a Crokelin's summit is quite a sight.

### Always day in the Sky

Above the clouds the **sun never sets**. The Sky always stands in a bright late morning, whatever the hour below. The realm's clock still runs, so night falls in the Highlands as usual when you go back down.

### Under the hood

- World generation version 158. Realms made before 0.1.103 keep their sky as it was.
- `MarshintineSky.Isle` gained a `rise` field; `crokelin()` is true when it is above 0.
- New test `V01103CrokelinsTest` (25 checks).
- Removed Attam.

## Alpha v0.1.102: Aerclouds

The seventh update in **The Sky Opens** arc gives the Sky's cloud banks two new kinds of cloud, in the spirit of the old sky mods' aerclouds.

### Springcloud

A **blue cloud** that throws you back into the air when you land on it.

- Even a small drop sends you up about **five blocks**.
- A long fall sends you higher, up to about sixteen blocks, giving back most of the fall.
- **Sneak** as you land to settle onto it softly.
- Landing on it never hurts.

### Driftcloud

A **warm gold cloud** whose heat holds up the air above it.

- Fall towards one and you **sink the last eight blocks like a feather**, at no more than three blocks a second.
- You land unhurt, however far you fell.
- Anything solid between you and the cloud blocks its warmth.

### Where to find them

About **one cloud bank in eight is Springcloud** and **one in twelve is Driftcloud**, among the plain Cloudbank drifting between the isles. Dig them with your hand and place them again to build your own launch pads and landing fields.

You can also craft them:

- four **Cloudbank** and a **Zephyrite** make four **Springcloud**;
- four **Cloudbank** and a **Sunshard** make four **Driftcloud**.

### Under the hood

- World generation version 157. Realms made before 0.1.102 keep their plain clouds; you can still craft aerclouds there.
- New block states 110 and 111, terrain tiles 187 and 188, items 554 and 555.
- New test `V01102AercloudsTest` (27 checks).
- Removed Attam.

## Alpha v0.1.101: Battle Towers

The sixth update in **The Sky Opens** arc raises giant stone towers on the isles, each with a guard on every floor and a keeper at the top.

### The towers

About one isle in fourteen (the bigger ones, never a mountain, a star crater, a temple's isle or the home isle) carries a **Battle Tower**. Each one is a round tower of Sky Brick, fifteen blocks across and fifty-seven high:

- **Eight floors**, seven blocks apart, joined by a **spiral stair** that climbs round the inside of the wall.
- **Arrow slits** on every floor, **Sunshard lamps** set in the walls, and a Zephyrite chevron band at each floor.
- A **doorway** at the foot, and a **battlemented roof** with a view across the Sky.
- A **chest on every floor**, opposite the stair: food, arrows, iron, Sky Brick, Zephyrite and Sunshard, sometimes an iron sword, shield or longbow, an enchanted book or a Sky Key.

### The guards

Every floor's guards wake the first time you set foot on it:

- The lower floors hold **Skeleton Swordsmen**.
- From the fourth floor, **Crag Spiders** join them.
- On the seventh and eighth floors, **Shardlings** dart at you.

Nothing wakes on Peaceful, in creative or in spectator mode.

### The Tower Golem

On the eighth floor the **Tower Golem** tears itself out of the floor: a hulk of Sky Brick three blocks tall, round a glowing Sunshard core.

- It has **400 health** and a boss bar.
- It **slams** anyone in reach for 9 damage.
- Every seven seconds it **rears up and stamps**, hurting everyone within five blocks for 6. Watch for the raised arms and step back.
- It drops Sky Brick, Sunshard, Astral Alloy and sometimes a Quantum Shard, and is worth a boss's experience.

The **top floor's chest** holds the Golem's hoard: Astral Alloy and Gold, Quantum Shards, enchanted books, sometimes astral tools or a Chunk Loader Stone. Like the temple treasure, its gear comes with two or three good enchantments.

If you leave before the Golem falls, it comes back the next time you climb up. Once it falls, the tower is yours. Which floors you have cleared, and whether the Golem is down, is saved with the realm.

### Under the hood

- World generation version 156. Realms made before 0.1.101 keep their sky as it was.
- The Golem is mob kind 39, drawn from mob sheet tiles 137 to 139.
- New loot tables: `marshintine:battle_tower`, `marshintine:battle_tower_top` and `marshintine:mobs/tower_golem`.
- New world.dat record `TOWR` for the towers' state.
- New test `V01101BattleTowersTest` (32 checks).
- Removed Attam.

Maintenance fixes made on 24 December (in v0.1.101's files and in v0.1.102):
- **The airship fixes of 23 December are back.** A later update had overwritten them by accident, so ships were
  again ticked, drawn and flown in every dimension, changing dimension at the helm pulled you back to the ship, and
  packing up a cargo ship lost its goods' tags (written books, rockets). All of that works as intended again: each
  ship stays in the dimension it was launched in (ships from older saves show everywhere until you next take the
  helm), you let go of the helm when you change dimension, and the hold spills with every tag.
- **Marshdust stopped working after a trip to another dimension.** Coming back through a gate (or falling out of the
  Sky) to the same spot, levers, wires, lamps and doors in the chunks around you did nothing until you walked far away
  and back. Signals also carried over between dimensions: a lit blasting charge could go off at the same place in
  the dimension you had just entered. Marshdust now starts afresh in each dimension.
- **Nightly builds are named after the version they lead to.** The daily build is now published as, for example,
  `v0.1.103_Nightly` (a pre-release of what comes after v0.1.102) instead of `nightly`. Only the newest one is kept.
- Tests: MaintenanceTest (marshdustAudit and nightlyRelease, 8 new checks; the airship checks pass again).

## Alpha v0.1.100: Domes in the Sky

The fifth update in **The Sky Opens** arc brings the biospheres up into the Sky, as was always planned, each ring with a research outpost at its heart.

### Biosphere rings

About two areas in five of the Sky (cells 560 blocks across) hold a **ring of three to five glass domes**, floating between Y 260 and Y 600.

- **The domes:** each one holds a slice of the Highlands: meadow, loch, pinewood, heather moor, snowcap, autumn wood or sands. They're the same domes as the Biospheres world type, with their lantern posts and gardens.
- **The bridges:** rope bridges run from each dome to the next round the ring, and in to the middle.

### Sky Outposts

In the middle of every ring stands a **Sky Outpost**, a small research lab. It's 9 by 9 and built from:

- a Sky Brick floor and frame;
- glass walls, with a doorway cut wherever a bridge arrives;
- a roof of brick and chevron tiles.

Inside, you'll find:

- bookshelves along the back, a workbench and a Rose Kiln;
- a Highland Anvil;
- a desk with a lantern, and a lamp hung from the roof;
- the **researchers' chest**: paper, books, glass vials, maps, a spyglass, glow dust, Zephyrite, Sunshard, astral alloy, and sometimes a Quantum Shard or Sky Keys.

A brass telescope stands on the roof, pointed at the stars.

### Under the hood

- Only realms generated at version 155 or later get the rings.
- Rings are cached per cell, and chunks around a ring generate in about a millisecond.
- **Three-part version numbers.** This is the first three-digit patch number. Version checks now compare numbers part by part with a new `MarshintineVersion.compare`, so 0.1.100 counts as newer than 0.1.99 (text order put it before 0.1.17). The launcher's updater already compared versions by number.

### Tests

New test **V01100SkyDomesTest** (17 checks). It covers:

- how often rings appear, their dome counts and heights, and the spacing;
- the outpost's floor, roof, chest and loot, bookshelves and telescope;
- a doorway for every bridge;
- dome glass and bridges;
- older realms left alone;
- the loot table's items;
- generation speed.
- Removed Attam.

## Alpha v0.1.99: Wings Over the Isles

The fourth update in **The Sky Opens** arc. The Sky is no longer empty: it has creatures of its own, drawn on a brand-new second half of the mob sheet.

### Cloud Ram (harmless)

A ram whose fleece is cloud, with gold horns curling round its ears and calm gold eyes.

- **Where:** it grazes the grassy tops of the isles in small numbers, wandering and stopping to graze.
- **Edges:** it never walks off an edge on purpose. If it's knocked off, its fleece carries it down gently, never faster than 2.5 blocks a second.
- **Drops:** wool, mutton, and sometimes a Cloudbank.

### Zephyr Ray (harmless)

A broad, pale-blue ray with a band of zephyrite blue. Its wingtips ripple slowly as it glides in wide circles through the open air between the isles. If an isle is in the way, it rises and tightens its circle.

- **Drops:** feathers, and sometimes Zephyrite.

### Shardling (hostile)

Seven shards of meteorite turning round a glowing Quantum heart.

- **Where:** Shardlings are born in the craters of the fallen stars and drift lazily over their crater.
- **Hunting:** they dart at anyone within fourteen blocks, strike for four, and pull back before the next dart. Their shards flare outwards when they strike.
- **Peaceful:** they don't appear on peaceful.
- **Drops:** astral metal, meteorite, and sometimes astral gold or a Quantum Shard. They're another way to gather the star metals.

### Also

- **Spawning:** the Sky now spawns its own creatures, at most six rams, three rays and four Shardlings at a time. The Highlands' herds (sheep, cattle, wolves and the rest) no longer turn up in the Sky.
- **Mob sheet:** it doubles from 16 rows to 32, so there's room for many more creatures. Mob kinds 36, 37 and 38.

### Tests

New test **V0199SkyCreaturesTest** (31 checks). It covers:

- kinds, health, harm, hunting, models, experience and the sheet;
- where each creature appears in a generated Sky, the spawn limits, peaceful, and staying out of other dimensions;
- the ram's slow fall, the ray's gliding and a Shardling closing in;
- the loot tables and the game wiring.
- Removed Attam.

## Alpha v0.1.98: Temples of Eon

The third update in **The Sky Opens** arc brings the temples of a people who lived among the isles long before the gates fell to ruin.

### The temples

About one big isle in nine carries a **Temple of Eon** at its middle. That means isles of radius 22 or more, never a mountain isle, never a star-struck isle and never the home isle. Each temple has:

- **The platform:** three steps of white, gold-veined **Eon Marble**, 21 by 15 blocks, with a marble footing so no step hangs over a dip.
- **The colonnade:** a ring of fluted **Eon Pillars**, six blocks tall, under a marble band with a **Block of Astral Gold** at each corner.
- **The roof:** a stepped marble roof, five courses high.
- **The sanctum:** a walled inner room with a doorway at the front.
  - The floor is blue, white and gold **Eon Mosaic**.
  - The altar is a pillar topped with Astral Gold and a glowing Sunshard, flanked by more gold blocks.
  - Twin pillars of Sunshard and Zephyrite ore stand by the door, and four glowing Quantum stones are set in the back wall.
- **Two treasure chests:** astral alloy, Quantum shards, astral metal and gold, Sunshard, Zephyrite, Sky Keys, sometimes astral tools and armour, a Block of Astral Gold or a Chunk Loader Stone. Temple gear comes **unworn, with two or three strong enchantments**, and the books come enchanted too.

### New blocks

| Block | Recipe |
| --- | --- |
| Eon Marble | 4 Smooth Stone + 1 Astral Gold make 4 |
| Eon Pillar | 3 Eon Marble in a column make 2 |
| Block of Astral Gold | 9 Astral Gold (and it breaks back into 9; needs an iron pickaxe) |
| Eon Mosaic | 4 Eon Marble + 1 Zephyrite make 4 |

Items 550 to 553, block states 106 to 109, textures 182 to 186. All are painted in code on the shared atlas.

### Under the hood

Only realms generated at version 154 or later get the temples. Temples are worked out once per grid cell and cached, like the struck isles.

### Tests

New test **V0198TemplesOfEonTest** (29 checks). It covers:

- where temples stand, and where they never stand;
- the plan's chests, gold, colonnade, mosaic and glowing stones;
- the generated platform, floor and open sanctum, and the chest with its loot table;
- that older realms get no temples;
- the blocks, items and every recipe (and that the Sky Brick recipe still works);
- that temple treasure is enchanted, and that the loot table names only real items.
- Removed Attam.

## Alpha v0.1.97: The Astral Forge

The metals from the fallen stars finally have a use.

### Astral Alloy

Two **Astral Metal** and one **Astral Gold**, in any layout, make two **Astral Alloy**. The recipe guide lists it as soon as you carry the metals.

### Astral tools

Pickaxe, axe, shovel, hoe and sword are made from Astral Alloy in the usual shapes.

- **Strength:** tier 6, 3,000 uses and speed 13. The pickaxe harvests everything up to voidsilver.
- **Starlit:** astral tools **never wear while you're in the Sky**.

### Astral armour

Helmet, chestplate, leggings and boots are made from Astral Alloy in the usual shapes. They give 4, 9, 8 and 4 armour points.

- **Starwalker:** the whole set **halves fall damage**, and **in the Sky it takes away all fall damage**. Leap from isle to isle.

### Chunk Loader Stone

Eight **Meteorite** around a **Quantum Shard** make a **Chunk Loader Stone**. It's a dressed meteorite block framed in astral silver, with a glowing Quantum heart.

- **What it does:** it keeps the 3x3 chunks around it loaded while you're away in the same dimension, and farms in those chunks keep growing.
- **Loading:** held chunks are loaded back one at a time, so the game never stalls.
- **Saving:** loaders are saved with the realm (world.dat tag CLDR). Breaking a loader releases its chunks.
- **Finding one:** ruined Sky Gates now sometimes hold one (12%), along with some Meteorite.

### Ids

Items 539 to 549, block state 105, textures 180 and 181.

### Tests

New test **V0197AstralForgeTest** (43 checks). It covers:
- every recipe, and the recipe guide finding the alloy;
- tool tiers, armour slots, points and colour;
- no wear in the Sky (only for astral tools);
- fall damage with the full set;
- chunk loaders registering, covering their 3x3 square, ignoring other dimensions, saving, loading and being removed;
- the loader block's faces, drop and light, and the gate loot.
- Removed Attam.

## Alpha v0.1.96: Starfall

The second update in **The Sky Opens** arc. Long ago, stars fell on the Sky, and some of its isles still carry the scars.

### Struck isles

Every big isle in the **Starfall Barrens** was hit by a falling star, and about one isle in seven anywhere else in the Sky. A struck isle has:

- **A crater.** A bowl is punched into the isle's top, up to 16 blocks across, with a floor of **Scorched Rock**. A rim of thrown rock is heaped around it, and scorch marks fade out across the land beyond. The crater cuts through any trees and mountain tops in the way.
- **The star itself.** The meteor's core lies half buried in the crater floor. It's a lump of glassy black **Meteorite**, veined with **Astral Metal** and **Astral Gold**. Deep in the middle of the bigger cores you'll find glowing **Quantum** ore.
- **Cracks.** Three to five cracks run out from the crater through the whole isle, widening towards the edge. You can see the sky through them.
- **A trail of wreckage.** Under the isle, lumps of meteorite and broken pieces of the isle hang in a long trail. The pieces of isle still have turf on top, soil and stone underneath. The trail falls away down and out towards the lower isles for 60 to 150 blocks, and the lumps get smaller and more scattered as it goes. It never cuts into an isle it passes.

### New blocks and items

| Block | Drops | Needs |
| --- | --- | --- |
| Meteorite | itself | slate pickaxe |
| Scorched Rock | itself | any pickaxe |
| Astral Metal ore | Astral Metal | iron pickaxe |
| Astral Gold ore | Astral Gold | iron pickaxe |
| Quantum ore (glows) | Quantum Shard | rose crystal pickaxe |

Items 534 to 538, block states 100 to 104, textures 175 to 179. All the textures are new and painted in code, on the same atlas as the overworld. Astral tools and other uses for the new metals come in the next versions.

### Under the hood

- Only realms generated at version 153 or later get the struck isles. Older realms' Sky is unchanged.
- The strikes are worked out once per grid cell and cached, so generating a Sky chunk stays under a millisecond.

### Tests

- New test **V0196StarfallTest** (28 checks). It covers:
  - Which isles are struck.
  - The crater and core, the astral and Quantum ores, the scorched floor and rim, and the cracks.
  - The wreckage trail's lumps of star rock and broken isle, falling and shrinking.
  - That realms made before v0.1.96 are left alone.
  - The blocks' faces, drops, tool tiers and light, and the items' icons and data.
- Removed Attam.

## Alpha v0.1.95: Helping Hands

The recipe guide now works for you, and wolves are back in the woods.

### The recipe guide

The panel beside your inventory and the workbench used to be a fixed list of eleven recipes. Now it shows what you can make **from what you're carrying**.

- **What you can make.** Every recipe you have the items for is listed with its icon and name. The number on the right is how many times you could make it. In the inventory, recipes that need a workbench are listed after the rest, greyed out and marked BENCH.
- **Click to fill.** Click a recipe and its items move from your inventory into the crafting grid: the 2x2 grid in your inventory, or the 3x3 grid at a workbench. Anything already in the grid goes back to your inventory first. Shift-click to fill as many sets as you can make.
- **Worn and enchanted items are kept back.** Plain stacks are used first, so your enchanted pickaxe doesn't end up in a recipe by accident.
- **Layout.** Hover over a recipe to see its layout at the bottom of the panel, so you can learn it as well.
- **Scrolling.** Use the mouse wheel over the panel to scroll.
- **Under the hood.** The guide doesn't keep its own copy of the recipes. It tries every recipe shape the game uses with the items you carry, so new recipes appear in it on their own. The search runs in the background. It takes about a second and a half for a full inventory, and runs again only when the kinds of items you carry change.
- The recipe book button from v0.1.93 still hides and shows the panel.

### Wolves

Wolves had almost stopped appearing, for two reasons:

- They could only spawn in two rare biomes, Old Growth Woodland and Snowy Woodland, which make up about 6% of the land.
- They only spawned while fewer than twelve creatures were loaded nearby, and sheep and cattle herds usually filled that.

Wolf packs now have their own spawn roll:

- **When:** every six seconds, with a one in three chance.
- **Where:** in any wooded or snowy biome. That covers Old Growth Woodland, Snowy Woodland, Snowy Spruce Forest, Mossy Tanglewood, Giant Redwood Forest, Autumn Maple Woods, Rosewood Forest, Silver Birch Glade, Mountain Forest Edge, Snowy Tundra and the Crimson & Gold Autumn Highlands, which together are about 29% of the land.
- **How many:** packs of two to four, until four wild wolves are nearby.
- **Limits:** packs spawn only in the Highlands, 22 to 40 blocks away, on grass, dirt, snow, stone, gravel, sand or moss.

### Tests

- New test **V0195GuideAndWolvesTest** (40 checks). It covers:
  - What the guide finds, and that every listed layout really crafts.
  - Filling the 2x2 and 3x3 grids, shift-filling, and refusing to fill when items are missing.
  - That plain stacks are used before worn or enchanted ones.
  - That the shape table covers every recipe in the code.
  - How long the search takes.
  - Wolf biomes, ground and pack sizes.
- Removed Attam.

## Alpha v0.1.94: The Sky Opens

The first version of **The Sky Opens**: a new dimension of floating isles, and the old gates that lead there.

### Ruined Sky Gates

Old gates lie in ruins across newly explored Highlands, roughly one in every 640-block stretch. Each is a ring of pale,
gold-trimmed **Sky Brick** with six glyph chevrons. It stands on a stepped dais among broken pillars, with a
weathered chest at its foot. Most have lost a brick or two from the ring.

- **The chest** usually holds one or two **Sky Keys**, a few spare Sky Bricks, feathers, bones and Zephyrite. It
  also holds old tools: nearly worn through, but each carrying a random enchantment.
- **Waking a gate:** mend the ring with Sky Bricks, then use a **Sky Key** on it. Craft a key from three feathers and
  an iron ingot, in any layout. The chevrons light up and the ring fills with open sky. Stand in it for two seconds
  to rise.
- **Arriving:** you come out at the same X and Z, on the highest isle over that spot. If there's only open air
  there, you land on a small ledge at Y 420. A lit gate is waiting there to take you back down.
- **Sky Bricks:** four smooth stone and a Zephyrite make four.

### The Sky

You can't see the Sky from the Highlands; it's a world of its own.

- **The isles:** floating isles hang in sixteen loose layers, from Y 900 down to the lowest near Y -100.
  - They're made of the Highlands' own grass, dirt and stone, with long tapering roots hanging underneath.
  - There's always one over the middle of the world, at about Y 374.
- **24 biomes:** whole groups of isles share a biome, and the grass and leaf colours blend from one biome into the
  next, as they do in the Highlands. The biomes:
  - **Sky Mountains**, the **Mountains of Madness**, the Sunspire Highlands and the Jade Terraces raise their isles
    into mountains, up to 230 blocks high, with snow on the tallest.
  - **Rolling Baa Fields**, **Slumbering Woods**, the Cloudberry Heath, the Golden Steppe, the Aurora Glade, the
    Rosepetal Isles (blossom trees), Lavender Drift, Silverleaf, Moonmoss, the Amber Wilds, the Coral Reach,
    Bloomspire and Duskglow.
  - The **Floating Lakes of Randolf** and Willowmere hold lakes in their isles' hollows.
  - The **Cracked AshHeap** is grey ash and basalt.
  - **Corroded Slack** is cinder-dark basalt and rusted cobble.
  - The **Mossy Melons and Mushroom Fields** have moss, mushrooms and round pumpkins.
  - **Shattered EchoHill** and the Starfall Barrens are broken into knocked-about shards.
- **Waterfalls:** wet biomes have springs that run out of the isles' cliffs and fall far down into pools held in
  cloud.
- **Clouds:** cloudbanks drift between the isles. They're soft: landing on one does no harm. You can dig them and
  place them.
- **Ores of its own:** blue **Zephyrite** needs a stone pickaxe. Glowing **Sunshard** is rarer, sits deeper and needs
  iron. There's cobalt here too.
- **Skyroot trees:** their pale wood makes **Skyroot Planks**, which work like any planks.
- **Falling out of the Sky:** fall off the bottom and you drop through the clouds onto the **Highlands below**, at
  the same spot. You fall gently and take no fall damage when you land.
- **Saving:** the Sky keeps its own save folder, and you'll wake there if you saved there.

- Removed Attam.

## Alpha v0.1.93: Looking Glass

- **You, in the inventory.** The inventory now shows your player in 3D, using your own skin, both layers and your arm
  width, exactly as you look in third person. You turn your head and shoulders to follow the mouse, and your arms
  sway gently. The armour slots move into a 2x2 block on the left to make room.
- **A hideable recipe book.** A small book button at the top of the inventory and the crafting table opens and closes
  the Recipe Guide beside them. The game remembers whether you left it open or closed.
- **Enchanted things shine pink.** Enchanted items get a bright shimmer of pink, rose and violet, laid over the item
  itself rather than its whole slot. The glint travels along the hotbar. The item in your hand glows the same colours.
- **Fix (important):** in v0.1.92, breaking a block in survival dropped nothing and didn't wear your tool. It also
  didn't count towards your stats or tell mods about it. One line of code had slipped behind a comment. Drops,
  Fortune, wear, stats and the block-broken event are all back. A new test checks that no recent code is hidden
  behind a comment.
- **Fix:** the Recipe Guide wasn't showing for players whose saved options had never recorded a choice.
- Removed Attam.

## Alpha v0.1.92: The Anvil and the Book

Experience, enchantments, enchanted books and the Highland Anvil. Tools that break can be mended now.

### Experience

- **Ores and creatures** drop little green-gold motes of experience that drift to you. Ores give 1 to 7, depending
  on how hard they are. Most creatures give 2 and hostiles 5. The great ones (the Rift Warden, the Rootmother, the
  bosses and guardians) give 120. Breaking with Silk Touch gives none.
- Experience adds up into **levels**, shown in green between your hearts and food, with a bar over the hotbar. Each
  level takes a little longer than the last.
- **Dying** keeps half your levels.
- Levels are saved with each realm.

### Enchantments

Eighteen of them. Each one lives on the item it's on, so it stays with that item through chests, drops and saves.

| Enchantment | Goes on | Does |
|---|---|---|
| Unbreaking I-III | anything that wears | some uses cost nothing |
| Mending I | anything that wears | experience you gather mends it first |
| Efficiency I-V | digging tools | digs faster |
| Fortune I-III | digging tools | up to four times as much from an ore |
| Silk Touch I | pickaxe, axe, shovel | blocks drop themselves |
| Embertouch I | pickaxe, axe, shovel | smelts what it digs |
| Sharpness I-V | swords, axes | hits harder |
| Voidbane I-V | swords, axes | hits the void's and the deep's creatures, and anything in the Hollow, much harder |
| Knockback I-II | swords | knocks creatures further |
| Fire Aspect I-II | swords | sets creatures smouldering |
| Looting I-III | swords | creatures drop more |
| Heartdrinker I-II | swords | a kill gives you health |
| Protection I-IV | armour | less damage from every blow, up to 60% off |
| Feather Falling I-IV | boots | softer landings |
| Swiftness I-III | boots | walk faster |
| Tidebreath I-III | helmets | hold your breath longer |
| Updraft I-III | the Highland Glider | glides sink slower |
| Power I-V | the longbow | arrows hit harder |

Some never share an item: Fortune and Silk Touch, Silk Touch and Embertouch, Sharpness and Voidbane. Hover over an
enchanted item to see what it holds. Enchanted things shimmer in their slots.

### Enchanted books

- **At the rune altar:** put a plain book on the base and rose dust in the dust slot, and the rune buttons become
  three binding buttons:
  - **Faint:** 3 levels and 1 dust, for one weak enchantment.
  - **Bright:** 8 levels and 2 dust, for one or two middling ones.
  - **Blazing:** 15 levels and 3 dust, for up to three strong ones.
- **In old chests:** about one chest in four that hasn't been opened yet now keeps an enchanted book.

### The Highland Anvil

- **Crafting:** three cobalt ingots along the top, one in the middle, and three Highland Slate along the bottom.
  Right-click a placed anvil to use it.
- **An item and an enchanted book:** the book's enchantments that fit go onto the item. It costs levels as they add
  up. Two equal levels join into one higher, so two Sharpness IIs make a III.
- **Two books:** one book holding both, for half the cost.
- **Two of the same tool:** one tool, with the uses on both plus a little more and both sets of enchantments. Costs
  two levels more.
- **A tool and repair shards:** each shard mends a quarter of a new tool, for one level a shard. This works on
  broken tools too. **Repair shards:** a cobalt ingot over Highland Slate makes two.
- A job of more than 30 levels is too costly. Creative players pay nothing.

### Fixes

- **Rose arrows hit creatures now.** Before, they only ever hit the little critters. They deal 4, plus 1.5 for each
  level of Power. Each shot wears the longbow a little.
- **Tags kept in more places:** a tool or book laid in the rune altar's or the tinker station's slots kept its item
  but lost its wear and enchantments. Those slots now keep tags, and so do the armour slots.
- Removed Attam.

## Alpha v0.1.91: Worn Edges

Tools wear out now. Every tool, weapon, shield and glider has always listed a number of uses, but until now none of
them actually lost any.

- **Wear.** A tool loses one use for each block it breaks, and a sword loses two. Blocks that break instantly, like
  flowers and grass, cost nothing. A sword loses one use for each hit on a creature, and any other tool used as a
  weapon loses two. The Abyss tunnelling tools wear for both blocks they cut. A Highland Glider wears a little for
  each second of flight.
- **The wear bar.** Once a tool has been used, a bar under it in every slot, on the hotbar and in chests shows how
  much is left. It goes from green through yellow to red. Hover over a tool to see its exact uses left, such as
  "(212/251)".
- **Broken, not lost.** A tool at its last use cracks and gives a line in chat, but it **stays in your inventory**.
  Until it's mended it's no better than a bare hand: it digs and hits like a fist, and a broken shield or glider does
  nothing.
- **Mending.** Lay two of the same tool together in any crafting grid to get one tool back with the uses left on both,
  plus a twentieth of a new one. Two broken tools mend into one with a little life in it. (Two new tools won't join,
  so you can't lose one by accident.) Mending at an anvil with a repair shard comes next, in v0.1.92.
- **Wear travels with the tool.** It stays the same through your cursor, the backpack, chests, shift-clicks, items
  dropped on the ground, and saves and loads. Old saves open as before: every tool in them starts new.
- **Creative and spectator** players never wear anything.
- **Fix:** dropping the last item from a hotbar slot with the drop key left that slot's tag behind, so the next item
  put there could pick up a book's pages or a tool's wear that wasn't its own.
- Removed Attam.

## Alpha v0.1.90: The Closing Audit

The end of the Void Awakens and the Depths Awaken: a full check of everything from v0.1.79 to v0.1.89, and the
fixes it turned up.

- **Fix:** open rifts no longer follow you into another world. Before, if you went through a portal or veil (or
  recalled across worlds with a Void Heart) while a rift was open, it carried on ticking and sending Riftlings out in
  the world you arrived in. Now, leaving a world leaves its rifts behind, along with any Riftlings or Gloomrays a boss
  had just called.
- **Fix:** a Rift Warden killed while no Great Rift was open (one summoned with a command, say) could make the next
  Great Rift close on the spot and hand over its Void Heart without a fight. A Warden's death now only counts while
  its Great Rift is open.
- **The README** now describes both arcs, where they meet, and has three new screenshots: the Rift Warden, a
  Climbers' Rest, and the Rootmother.
- **Checked from end to end:**
  - every item of the arc (489 to 522) exists, has an icon, and is listed in IDS.md and the item data;
  - every new block (states 83 to 88) has its faces and its drop;
  - all five new creatures (Riftling, Rift Warden, Gloomray, Lantern Moth, Rootmother) have their models, loot and
    creature data;
  - new realms generate at version 151 (spires, rests and roots).
- **Known gap, left as it is:** tools don't wear out yet. Every tool lists a number of uses, but none of the modern
  tools ever actually loses any. Making them wear out properly means changing how items are saved, so it's been left
  for a version of its own.
- Removed Attam.

## Alpha v0.1.89: The Two Hearts

The Void Awakens and the Depths Awaken meet.

- **Heartsteel.** Lay a rift shard, a piece of abyssite and a rootheart in a row, in that order, to forge two
  heartsteel: the sky's tears and the deep's roots bound together.
- **Heartsteel tools.** A pickaxe, axe, shovel, hoe and sword in the classic shapes. Tier 7, speed 14: the best tools
  in the game, and they carry the gifts of both arcs.
  - The pickaxe and shovel **tunnel** like abyssite (two blocks at once; sneak for one) and **pocket** what they dig
    like the rift tools. The axe pockets too.
  - The sword **throws** what it strikes like the rift sword, and **heals** you on a kill like the abyssite sword.
- **The Twinheart.** Put the Rift Warden's Void Heart and the Rootmother's Heartseed side by side in the grid and they
  become one. Carried, it does what both did:
  - your Rift Anchor recall crosses between worlds;
  - you heal, now a point every two seconds;
  - your health rises to forty.
- Removed Attam.

## Alpha v0.1.88: The Depths Awaken: The Rootmother

Take too many hearts from the roots and something comes up to see who is taking them.

- **Waking her.** Break the roothearts of eight different roots in a realm (breaking several blocks of the same heart
  counts once). The roots tremble at four and stir at eight, and the next heart you take wakes the **Rootmother**. She
  climbs up out of the dark beneath it.
- **The Rootmother.** A huge, glowing bulb of pith caged in bark ribs, with eight roots trailing and swaying beneath it
  like a jellyfish. 300 health, with her own boss bar.
  - She drifts after you and lashes with her roots, hitting for 8 within three and a half blocks.
  - Every ten seconds she calls two Gloomrays up from the deep.
  - **She feeds on the roothearts.** Every five seconds, if any rootheart still hangs within fourteen blocks of her,
    she draws on it and heals 15. Cut away the hearts around the fight first.
- **The Heartseed.** When she falls she leaves the Heartseed, along with a heap of roothearts, abyssite and glimmer
  dust. Carry the Heartseed and you heal a point every four seconds.
- She falls once per realm. Each realm keeps its own count of hearts taken.
- Removed Attam.

## Alpha v0.1.87: The Depths Awaken: Rootwood

A tool set for living off the deep, and a tidy-up of the arc so far.

- **Rootwood tools.** Abyss root, the stone of the spires' roots, now makes a full tool set in the classic shapes: a
  pickaxe, axe, shovel, hoe and sword. They are tier 4, speed 8: not as strong as the deep metals, but easy to make
  once you reach the roots.
  - **The root drinks from the stone.** About one block in ten that a rootwood pickaxe, axe or shovel breaks gives you
    a point of food, and every creature the rootwood sword finishes off gives you two. A climber can live off the rock.
- **Fixes:**
  - Lantern Moths no longer take up room meant for monsters: they're harmless, so they no longer count towards the
    limit on how many monsters can be about.
  - Riftlings, the Rift Warden, Gloomrays and Lantern Moths now have their own colours on the map, instead of the
    generic purple.
  - An abyssite pickaxe no longer smashes a second Moth Jar next to the one you break.
  - Abyss root shows fewer moss flecks, so it reads as bark rather than speckle.
- Removed Attam.

## Alpha v0.1.86: The Depths Awaken: The Lantern Moths

The roots have company: something gentle, for once.

- **Lantern Moths.** Small, soft, glowing moths flutter in slow loops round the roothearts that hang under the Abyssal
  Spires.
  - They're harmless: they never chase or strike anyone, and they're about on peaceful too.
  - Hold a rootheart and the nearest ones drift after you, hovering a block or two away, and they stay wherever you
    lead them.
  - Up to six at a time, only near a rootheart. 4 health.
- **Glimmer dust.** Lantern Moths leave soft golden dust.
- **The Moth Jar.** Craft it from glimmer dust on the four sides of a block of clear glass. Set down, it's a lamp as
  bright as a crystal lamp, with three moths glowing inside the glass and a wooden lid and cork. It comes back to your
  hand when broken.
- Removed Attam.

## Alpha v0.1.85: The Depths Awaken: The Roots

The spires don't just stop at the bottom.

- **The roots.** In new realms, four to six great roots hang from the underside of every Abyssal Spire. Each spreads up
  to twenty blocks outward as it falls, curls a little, and drops 40 to 100 blocks towards the void, thinning as it
  goes. They're made of **abyss root**, a dark, fibrous root-stone flecked with moss-light, which you can mine and
  build with.
- **Roothearts.** Every root ends in a rootheart: a glowing ball of warm, soft pith hanging over the drop. You can pick
  it by hand. The **rootheart** it gives is the most filling food in the Hollow (9 hunger).
- Abyssite pickaxes and shovels tunnel through root as easily as through stone.
- **Fix:** abyssite ore was meant to glint in the dark but never gave off any light. Its seams now glow faintly.
- Removed Attam.

## Alpha v0.1.84: The Depths Awaken: The Climbers' Rests

Someone climbed the spires before you.

- **Climbers' Rests.** About one Abyssal Spire in four (new realms) has a round room carved into it, partway up where
  the rock is thick enough.
  - The room is five blocks high, with a floor of hollow brick and a ring of lumen moss round its ceiling.
  - A doorway two blocks wide runs straight out through the wall, with a lamp of moss over it and a brick landing
    beyond. You can spot it from the air and land a glider on it.
  - In the middle of the floor stands the climbers' chest: abyssite, gloom membrane, lumen moss and gloamite, sometimes
    an Abyss Lantern or an abyssite pickaxe or shovel, voidsilver, bread for the climb down, and often a book.
- **A Climber's Notes.** The book is Ishbel Rennie's diary of her party's climb below the Underhangs: the rays, the
  ringing indigo stone, the pick that dug two blocks at a time, and the roots far below. It is only found in these
  chests.
- Removed Attam.

## Alpha v0.1.83: The Depths Awaken: The Gloomrays

The Abyssal Spires are not empty any more.

- **Gloomrays.** Wide, flat, dark fliers wheel slowly round the Abyssal Spires deep in the Hollow (below Y -370).
  - Their wings beat in a slow wave, and rows of teal spots glow along their backs and under their wings.
  - If you come within 22 blocks, one folds its wings and swoops at you, hits for 4, then climbs back to its circle
    before it can try again.
  - They have 16 health. No more than four gather at once, and only within reach of a spire.
- **Gloom membrane.** Gloomrays drop it, and now and then a piece of abyssite.
- **The Abyss Lantern.** Craft it from gloom membrane on the four sides of a piece of abyssite. Held in your hand it is
  the brightest light you can carry, and Gloomrays won't swoop at anyone holding one.
- Removed Attam.

## Alpha v0.1.82: The Depths Awaken: The Abyssal Spires

Far below the Hollow's Underhangs, something has been growing up out of the dark.

- **The Abyssal Spires.** Great twisted spires of hollowstone rise from Y -760 to between -500 and -400 in about every
  other 240-block stretch of the Hollow (new realms). Each one leans and turns as it climbs, with five ridges winding
  round it. Rings of lumen moss band it every thirty blocks and a glowing crown sits on its tip, so you can see them
  shining from the Underhangs above.
- **Abyssite.** Seams of abyssite ore, deep indigo with cold white glints, run through the spires' outer skin and
  catch the eye in the dark. You need a tier-5 pickaxe (voidsilver, gloamite, garnet or rift) to mine it.
- **Abyssite tools.** A pickaxe, axe, shovel, hoe and sword in the classic shapes. They are tier 6, speed 10, with 2600
  uses: the longest-lived tools in the game.
  - **Tunnelling.** The abyssite pickaxe and shovel dig two blocks at once: the one you break and the one above or
    below it, whichever makes a walk-through tunnel. The second block only goes if it's the same kind of block, plain
    earth and stone, or ore. Sneak to dig just one. Chests, shrines, Rift Anchors and void drives are never taken
    along.
  - **The abyssite sword** heals you two health each time it finishes a creature off.
- Removed Attam.

## Alpha v0.1.81: The Void Awakens: The Rift Warden

The rifts have a keeper.

- **Great Rifts.** Once three rifts have closed in a realm, the next one to open is a Great Rift. It tears the sky
  wider, and something vast comes through it first.
- **The Rift Warden.** A slow, crowned crystal three times a Riftling's size, with long shard-arms and one white eye,
  and 240 health. A boss bar names it.
  - It floats after you and hits for 7.
  - Every six seconds it steps through the air and comes out behind you.
  - Every nine seconds it calls two Riftlings through to help it.
  - It does not fade at dawn, and its Great Rift stays open for as long as it stands.
- **The Void Heart.** When the Warden falls, its Great Rift closes at once. It leaves the Warden's Void Heart and a heap
  of rift shards. Carry the heart and your Rift Anchor's recall (sneak and use a rift shard) reaches across worlds:
  from the Misty Veil or the Hollow straight back to an anchor in the Old Valley, or the other way.
- A Warden that leaves without being slain (because you went home, say) comes again with the next Great Rift. Once
  it has fallen, it stays down in that realm, and ordinary rifts go on opening.
- Each realm keeps its own count of closed rifts and whether its Warden has fallen.
- Removed Attam.

## Alpha v0.1.80: The Void Awakens: Riftcraft

What the rifts leave behind can now be worked.

- **Rift tools.** A pickaxe, axe, shovel, hoe and sword, made from rift shards and sticks in the classic shapes (in the
  grid or the recipe book). They are tier 5, speed 12, with 1900 uses.
  - Whatever the rift pickaxe, axe or shovel digs slips through a little tear straight into your pack. No more chasing
    drops down a cliff or into lava. If your pack is full, it drops at your feet.
  - The rift sword throws whatever it strikes four and a half blocks further away from you, through a tear of its own,
    so it buys you room. The great ones (bosses and guardians) stand their ground.
- **The Rift Anchor.** Craft one from four rift shards on the sides, four void scar in the corners and a NeroStone in
  the middle. Set it down and it becomes your anchor in this realm; only the last one placed counts. Then, anywhere in
  the same world, **sneak and use a rift shard** to step straight back through to stand on it. Each recall spends the
  shard and needs a few seconds before the next.
  - It won't take you between worlds (for example, from the Hollow to an anchor in the Highlands).
  - Breaking your anchor lets go of it. If it has gone some other way, the recall tells you so rather than dropping
    you into nothing.
  - Your anchor is saved with the realm.
- Tests: V0180RiftcraftTest (26 checks).
- Removed Attam.

## Alpha v0.1.79: The Void Awakens: Rifts

Since the Void Gates were opened, the void has been pressing at the world from the other side.

- **Void rifts.** On dark nights, out under the open sky, the air can tear. A rift opens 20 to 36 blocks away: a
  ragged violet seam standing upright above a scorch of void scar, glowing and pouring out light. You're told which
  way it lies. It stays open for two minutes.
  - A rift tries to open about every 30 seconds of deep night, one time in ten, and only one is open at a time.
  - Rifts never open by day, in the Misty Veil or the Hollow, under cover, on Peaceful, with mob spawning off, in
    Creative or for a spectator.
- **Riftlings** come through an open rift: up to six from each rift, no more than four at once. A Riftling is a small,
  jagged thing of violet shard and light with one white eye, ringed by orbiting shards that splay out when it strikes.
  It hunts anyone within 24 blocks and flickers from place to place as it does, vanishing and reappearing a few blocks
  to one side. It has 10 health and hits for 3, and the ones left behind fade at dawn. A fallen Riftling may drop a
  rift shard or glow dust.
- **Rift shards.** When a rift closes it leaves two to four rift shards in its scar. They are the first of the void's
  own materials; what they make comes in the next versions.
- **Void scar.** The dark, cracked stone a rift leaves behind, with faint violet light in its cracks. You can mine it
  and build with it.
- Tests: V0179VoidRiftsTest (29 checks).
- Removed Attam.

## Alpha v0.1.78: The Audit

A bug-fix and clean-up release.

- **Fixed: LAN games lost block states.** Over LAN, only a block's id went to the other players, so a door, slab,
  stair, crop, pumpkin, shrine bowl or any of the newer stone blocks arrived on their screens in its default state:
  a shut door, a seedling, plain smooth stone. Block changes are now gathered through the frame and sent at the end
  of it with their state, and the same block changed twice in a frame goes only once. Older id-only messages are still
  understood. Internet co-op already sent states.
- **Removed dead code.** Five methods in the game loop that nothing called have gone (about 100 lines), including an
  old passability check that listed most blocks three or four times, and an earlier version of chest-loot filling
  that a later one had replaced.
- **Fixed: the data check's warnings at start-up.** A planned item listed creatures that don't exist (a "wool baa"
  and a "rose fox"). It now names the Baa and the Coo, so the data check is clean.
- **New audit test** across the whole game: every loot table and every recipe in the game names real items (planned
  designs aside), every item since v0.1.71 has an icon, tools never stack, and placed blocks drop themselves again.
- Tests: V0178AuditTest (20 checks).
- Removed Attam.

## Alpha v0.1.77: The Hollow Below

- **The Underhangs.** Far beneath the Hollow's isles, between Y -140 and -300, rocks hang in the dark like upturned
  mountains. Each has a flat crown of mould on top and a long hollowstone keel tapering to a point below. The whole
  underside is furred with glowing blue-green lumen moss, with drips of it hanging down, so you can see them shining
  far below when you look over the edge of an isle. About half the 160-block cells hold one.
  - The bigger Underhangs carry a ring of six standing stones of hollow brick, with every other stone capped in lumen
    moss. In the middle of the ring is a reliquary chest holding gloamite, lumen moss, voidsilver, coins and the
    Hollow's books.
- **Lumen moss.** A glowing block you can mine and place. It gives a cool light like the gloomcaps.
- **Gloamite tools.** A pickaxe, axe, shovel, hoe and sword, made from gloamite shards in the classic shapes. They are
  tier 5 and the quickest tools in the Old Valley (speed 14), but not as long-lived as voidsilver (1600 uses). They
  glow in your hand.
- **Light in hand.** Holding anything that gives light now lights the way round you: a torch, a lantern, a crystal
  lamp, a jack o'lantern, NeroStone, lumen moss, a gloamite shard or a gloamite tool. NeroStone shines widest. Spectators
  carry no light.
- The Underhangs appear in new realms only.
- Tests: V0177HollowBelowTest (24 checks).
- Removed Attam.

## Alpha v0.1.76: The Ember Forges

- **The Keepers' forges.** Long before the Keepers of the Glass set their gardens adrift, they worked their metal far
  below, where the rock runs hot. Their forges still stand in the Ember Abyss, between Y -1640 and -1500: a great
  cavern with a lava lake, and in the middle a square hall of dark ember brick on a pedestal.
  - The hall has buttresses, a crenellated roof, windows and a lamp over each of its four doors.
  - Inside there is a hearth of living magma under a smoke hole, four lantern posts round it, and a chest in each
    corner.
  - Five-wide bridges with lit parapets cross the lava from each door. Beyond the lava they become tunnels climbing
    away into the rock.
  - Two cells in three (720 blocks across) hold a forge.
- **Ember garnets** grow in the basalt of the Ember Abyss. Mining one needs a rose crystal pickaxe or better.
- **Garnet tools.** A pickaxe, axe, shovel, hoe and sword, made from ember garnets in the classic shapes. They are as
  strong as corundum (tier 5, 2100 uses), and they're still hot:
  - What the garnet pickaxe, axe or shovel digs comes out already smelted: ores as ingots, sand as glass, and so on.
  - Whatever the garnet sword strikes smoulders for 4 seconds, taking 1 damage each second.
- **Ember brick.** Mine it from the forges, or craft 4 from 4 Basalt round an Ember Garnet.
- **The forge chests** hold garnets and garnet tools, ember brick, ingots, coins, sometimes NeroStone, and the Keepers'
  books, including a new one: *The Forge-Book* by Warden Eithne.
- **Fixed: tools in the crafting grid.** Most axes, hoes, shovels and swords could only be made from the recipe book.
  The grid trims empty columns before it matches a pattern, and only the pickaxes and some slate tools had shapes for
  that, so cobalt and rose gold tools couldn't be made in the grid at all. Every material's full set (wood, slate,
  cobalt, rose gold, rose crystal, voidsilver and garnet) now crafts in the grid, with axes and hoes either way round.
- The forges and garnets appear in new realms only, and not with STRUCTURES: OFF (garnets do).
- Tests: V0176EmberForgeTest (37 checks).
- Removed Attam.

## Alpha v0.1.75: Coin and Shrine

From Lady A's *Traveler's Handbook* (the original Marshintine campaign): "Marshintine has 10 main gods worshipped
everywhere. Temples and shrines are common", and "Respect local gods and shrines, offending them can bring serious
trouble."

- **The coins of Marshintine.** Half Copper, Copper Coin, Silver Plated Copper, Gold Plated Copper and the very rare
  Platinum Crown. They turn up in chests all over the world (richer places hold richer coin, and treasuries can hold
  Platinum Crowns), and fallen skeletons and miners sometimes carry a purse.
  - Change money at a crafting grid: two Half Coppers make a Copper, nine of a coin make one of the next, and one
    coin breaks back down into the smaller ones.
- **Shrines to the ten gods.** Wayside shrines now stand on level, dry ground, roughly one every 650 blocks: a paved
  court with four lantern posts, a carved shrine stone and an offering bowl bearing its god's sign. Different lands
  favour different gods: Aodh in the cold, Brigh in the fields, Gormal in the hills, Daire in the woods, Fearghal in
  the Badlands.
- **Offerings and blessings.** Use a coin on a shrine's bowl to ask its god for a blessing. Dearer coins last longer:
  45 seconds for a Half Copper, up to 25 minutes for a Platinum Crown. More offerings to the same god add time (up to
  an hour); another god's blessing replaces it. The blessing and its time left show at the top left of the screen.
  - **Aodh of the Hearth:** the cold cannot touch you.
  - **Brigh of the Furrow:** your crops grow twice as fast.
  - **Caol the Tidewalker:** you breathe under water.
  - **Daire the Stag:** you run faster.
  - **Eilid the Weaver:** you get hungry half as fast.
  - **Fearghal of the Blade:** your blows strike half again as hard.
  - **Gormal the Stone-Father:** you dig half again as fast.
  - **Luth of the Wind:** you take no fall damage.
  - **Morag the Mist-Mother:** the fog wraiths shun you.
  - **Sith the Quiet:** your wounds mend.
  - With an empty hand, a shrine tells you whose it is.
- **Offending the gods.** Breaking a shrine stone or bowl in Survival angers the gods for ten minutes: you get
  hungrier, you dig slower, any blessing ends, and small coins are refused. An offering of silver or better atones.
- **Lady A's Traveler's Handbook** is now one of the books you can find in chests: the lands, the money, the gods
  and the dangers of Marshintine, in her words.
- Blessings and the gods' anger are saved with the realm.
- Shrines appear in new realms only, and not with STRUCTURES: OFF.
- Tests: V0175ShrinesTest (49 checks).
- Removed Attam.

## Alpha v0.1.74: The Badlands and the Stone Spires

- **The Badlands.** From the handbook: "a dangerous wasteland with leftover magic and monsters ... best avoided
  unless you're experienced." Hot, dry country of scorched ash flats and gravel, broken by flat-topped
  **mesas** and lone **hoodoos**. Their cliffs are banded in rust, ochre, umber and bleached stone, with layers
  of sandstone and clay between.
  - **Wild-magic scars**, the leftovers of an old war of magic, wind across the flats as dark seams glittering
    with rose crystal and corundum.
  - Dead trees, bones and scrub in the dust.
  - **Monsters walk the Badlands even by day.**
- **The Stone Spires.** A new mountain land: a green valley floor with slender pillars of pale stone rising forty
  to ninety blocks straight up out of it. Each is crowned with grass and pines, and the valley has pines,
  ferns and bluebells.
- **New blocks:** Rust Stone, Ochre Stone, Umber Stone and Bleached Stone, mined from the cliffs and spires.
- New realms only.
- Tests: V0174BadlandsTest (17 checks).
- Removed Attam.

## Alpha v0.1.73: The Lopan Isles

- **A new biome from the original handbook.** The Lopan Isles were "a quiet kingdom" with "relaxing hot
  springs". Out in the temperate and warm seas lie small archipelagos of three to five green isles, with soft
  hills, pale beaches and shallow turquoise water between them. Wild roses, bluebells and gorse grow in the grass
  under lone trees.
- **Hot springs.** Round pools rimmed with white calcite steam on the isles' slopes, with bubbles rising from a
  vent at the bottom. Bathe in one to heal a point of health every two seconds. A soak also eases poison.
- **The Fountain of Elders.** On the largest isle of each archipelago stands a fountain of carved elder stone: a
  basin round a lit pillar with lanterns at its corners, on a level terrace with a chequered path. Dip a Glass
  Vial in its water for **Purified Water**, which the handbook calls rare and valuable. Drinking it heals you
  fully and clears poison, and you keep the vial.
- **New blocks:** Elder Stone, and the springs' vents.
- New realms only.
- Tests: V0173LopanTest (21 checks).
- Removed Attam.

## Alpha v0.1.72: The BurTINAIN Delta

- **A new biome from Marshintine's beginnings.** The BurTINAIN Delta comes from Maddie's original *Traveler's
  Handbook for Marshintine*, from the D&D campaign the game grew out of. It's a wide, low river delta, a block or
  two above the sea, criss-crossed by a braid of shallow channels and still pools:
  - grass and moss banks with mud flats of peat and clay at the water's edge;
  - tall reed beds along every bank, and lily pads on the still water;
  - weeping willows with leaning trunks and long curtains of vines hanging almost to the water;
  - bog myrtle, bluebells and toadstools in the wet grass.
- **The fog.** A thick fog lies on the Delta day and night, even with the sea haar turned off. It thins as you
  climb out of it.
- **Fog Wraiths.** Pale hooded shapes with cold lantern eyes, trailing tattered shrouds. They drift low through
  the fog by day as well as by night and hunt anyone who wanders the Delta empty-handed. As the handbook warns,
  they **shun living plants**: carry a sapling, leaves, a fern, flowers, moss or reeds in your hotbar and they
  keep their distance and circle. They fade away when the fog lifts in daylight, and drop wisp motes.
- New realms only, as always for new land.
- Tests: V0172DeltaTest (27 checks).
- Removed Attam.

## Alpha v0.1.71: The Farm

- **Farming, rebuilt from the ground up** (thanks, Maddie). It now works the classic way, with a few Highland
  touches of our own:
  - **Farmland.** Right-click grass or dirt with a hoe (or a shovel) to till it into furrowed farmland. Farmland
    within four blocks of water is wet and darker. Rain wets any farmland under the open sky. Bare farmland that
    dries out slowly goes back to dirt, and so does farmland with a block set on top of it.
  - **Crops that really grow.** Plant **Barley Seeds**, **Neeps**, **Tatties** or **Pumpkin Seeds** on farmland.
    Each crop grows through eight ages, faster on wet soil. It needs daylight, or a torch, lantern, jack o'lantern
    or NeroStone close by. Break it when it's ripe for the harvest; break it early and you get the seed back.
    Crops now save with your realm and stay in their own realm (they used to be lost on reload, or turn up in
    other realms).
  - **Seeds in the grass.** Breaking a heather fern sometimes drops barley seeds. Wild neeps and tatties grow in
    patches in grassy country in new worlds.
  - **Mind your feet.** Landing on farmland from a height tramples it back to dirt, and anything growing on it
    pops off. Sneak to step lightly; sneaking never tramples.
  - **Bone Meal.** One bone makes three. It pushes a crop on by two to five ages, and on grass it sprinkles ferns
    and flowers.
- **Our own touches:**
  - **Compost.** Craft it from any four leaves, saplings, ferns or flowers. It makes farmland **rich** for good:
    crops grow half as fast again, and every ripe harvest gives one more.
  - **The seasons matter.** Barley, tatties and pumpkins love spring and summer and all but stop in winter.
    Neeps are hardy, and neeps harvested in winter are **frost-sweet** and give one more.
  - **Hand-picking.** Right-click a ripe crop to pick it and leave the plant growing (you get one seed fewer than
    breaking it).
  - **Highland food.** Bake a tattie at a fire or the kiln for a **Baked Tattie**. A neep and a baked tattie make
    **Clapshot**, which fills 10 hunger.
- **Pumpkins.** Wild pumpkin patches grow in grassy country in new worlds. Pumpkin stems grow and put a pumpkin on
  the ground beside them, then another once it's picked. Pumpkins cut like wood and come away in your hand.
  - **Carving.** Right-click a pumpkin with shears to carve a face that looks back at you. Four seeds fall out.
    Placed carved pumpkins face you too.
  - **Jack o'Lanterns.** Craft a carved pumpkin with a Rose Torch. It glows as bright as a torch, and counts as
    light for crops.
  - **Pumpkin Pie.** Craft a pumpkin, sugar and an egg.
  - A pumpkin on its own crafts into four seeds.
- **Fixed:** an old-style crop (sugar reeds, apple saplings, roseberries) grew back out of nothing after it was
  broken.
- Tests: V0171FarmTest (55 checks).
- Removed Attam.

## Alpha v0.1.70: Spectator

- **Spectator mode.** Type `/gamemode spectator` (or `/gm sp` or `/gm 3`) to fly anywhere, straight through
  blocks. Nothing can hurt you, monsters ignore you, and you can't change anything: no breaking, placing, using,
  picking up, dropping, opening your inventory or pressing plates. It's for exploring, planning builds and
  taking screenshots.
- **See through the ground.** Fly into rock and you see the caves, ravines and hollows around you instead of a
  wall of stone.
- **Fly speed.** Space rises, Sneak sinks and Sprint doubles your speed. The mouse wheel sets the flying speed,
  from a slow drift (x0.1) for careful shots to x6 for crossing the map, and the new speed shows for a moment
  above the SPECTATOR tag. There's no hotbar, hand or health bar in Spectator.
- **Safe to leave.** Switching back to Survival or Creative while inside a hill lifts you up to the nearest open
  air, so you never suffocate.
- Your game mode, Spectator included, is saved with your player.
- Tests: V0170SpectatorTest (28 checks).
- Removed Attam.

## Alpha v0.1.69: A Fair Start

- **Mining takes time again.** Pickaxes no longer clear stone in an instant. Breaking now follows the classic timings
  (thanks, Maddie): Highland Slate takes about 1.1 s with a wooden pickaxe, 0.6 s with stone, 0.4 s with iron and
  7.5 s by hand. Soil takes under a second by hand and half that with a shovel. An axe is the quick way through
  logs, and flowers still break at once. Efficiency enchantments speed tools up the classic way.
- **A proper starter kit.** A new realm starts you with a wooden pickaxe and a wooden axe (it was two pickaxes),
  plus slate, planks, torches and apples.
- **Bonus Chest.** A new **BONUS CHEST** button on Create New Realm puts a chest beside your spawn with logs,
  planks, sticks, a stone axe and pickaxe, food, saplings and torches.
- **Structures on or off.** A new **STRUCTURES** button on Create New Realm. Off makes a realm with no villages,
  ruins, dungeons, mineshafts, sea temples, sky citadels, dwarven cities or buried halls of the deep. The Old Keeps
  stay, as they hold the way to the Hollow. The realm remembers it.
- **Skyblock starts with a chest.** It holds a lava bucket and two water buckets for a cobblestone generator, plus
  saplings, sugar reeds, berries, seeds, dirt, bones, food and torches.
- **The Lava Bucket.** An empty bucket now scoops a lava source (it used to refuse) and pours it out again. Lava
  meeting water makes cobblestone or obsidian.
- **Rougher Lowlands.** In realms made from now on, the Lowlands roll more, rise into low knolls and have mossy
  boulders in the grass, so the skyline is no longer a straight line. There's still plenty of flat ground to
  build on.
- MarshLauncher and the command line accept `--bonus-chest` and `--no-structures`.
- Tests: V0169WorldStartTest (26 checks).
- Removed Attam.

## Alpha v0.1.68: The Lowlands

- **A new biome: the Lowlands.** Wide, near-flat grassland a few blocks above the sea, made for building on (thanks,
  Maddie). The ground rolls only a block or two, and the edges fade into the land round them with no cliff.
  - Lone oaks and the odd birch stand far apart.
  - Flowers grow in drifts: gold gorse, bluebells, roses and thistles, each drift mostly one kind, with a mixed meadow
    and a little heather between.
  - Shallow ponds lie here and there.
  - Sheep and cattle graze it more than anywhere else.
- New realms only, so existing worlds have no seams.
- Tests: V0168LowlandsTest (14 checks).
- Removed Attam.

## Alpha v0.1.67: Things That Hunt

- **Monsters rebuilt.** Every creature of the night now has a model of the same care as the farm animals, all of them
  original designs. Knees and elbows bend as they walk, heads turn and tilt to watch you, chests breathe, arms wind up
  and strike, and they flinch when hit (thanks, Maddie).
  - **Skeleton Swordsman**: a skull with ember-lit sockets and a jaw that drops as it swings, an open ribcage round its
    spine, a scrap of tartan and a fullered broadsword.
  - **Drovi**: a hunched bog-body with a heavy brow, a slack mouth of broken teeth, arms reaching out, a frayed kilt
    and a matted, mossy scalp.
  - **Dreek**: drowned and teal, with gills, pearl eyes, barnacles and kelp swaying from its shoulders.
  - **Crag Spider**: eight red eyes, fangs that open as it bites, a mossy patterned abdomen, and eight two-jointed
    banded legs that step in a spider's alternating gait.
  - **Bog Slime**: a clear jelly round a glowing core with a face, squashing as it lands and stretching as it leaps.
  - **Lost, Pale and Gaunt Miners**: a bearded miner with a lit helmet lamp and satchel, a blind chalk-white one bent
    to listen, and a hulking cracked-stone one with crystals grown through its skull.
  - **PaleSkeer**: very tall and thin, violet eye-slits, trembling once it has been seen.
  - **Draggs**: a moss-grown skeleton archer with a heather sprig, drawing its bow back before it shoots.
- **They hunt properly.** Monsters now plan a way to you: round walls and trees, up steps, down drops of up to three
  blocks, through water if they must, never through lava. Crag Spiders climb straight up and over walls. Hunters
  coming from a distance spread out to either side instead of queueing, and they don't stand inside each other.
- **No more spinning.** A hunter at a ledge stops and looks for a way down instead of turning a random way, and a blocked
  one plans again at once instead of pressing into the wall.
- **Shade-seekers.** Drovi and Skeleton Swordsmen caught out at sunrise walk to the nearest shade under trees, overhangs
  or roofs.
- Tests: V0167MonstersTest (29 checks).
- Removed Attam.

## Alpha v0.1.66: Tidy Pockets

- **A Highland Apple is eaten, not placed.** Right-clicking with an apple when you weren't hungry put it down as a
  broken block, and the same happened with bread, sticks, ingots, tools and armour. Now only real blocks are placed
  (thanks, Maddie).
- **Leaves fall when you fell a tree.** Cutting a trunk now makes its leaves drop over a few seconds, with their
  usual saplings and apples, and works for every kind of tree, cherry included. A tree standing next to it keeps
  its leaves.
- **A tidier inventory.** Armour, the 2x2 crafting grid and its result now sit on the same columns as the slots
  below, all the same size, with an arrow to the result and a line under them. The screen is called Inventory, the
  recipe guide only shows when the window has room for it, and the item list is no longer drawn twice.
- **Roseberries plant a bush.** Placing Sweet Roseberries on grass or dirt now plants a Highland Berry Bush (which
  gives berries back when picked); before, they were set down as a block with no look of its own, which showed as stone.
- Tests: V0166FixesTest (33 checks).
- Removed Attam.

## Alpha v0.1.65: The Title Screen

- **The title panorama looks across a glen.** It used to sit wherever your first realm's spawn was. On a hilltop that
  meant a camera high in the air over a small square of land, with fog the same orange as the sky, so the title was
  mostly empty haze with a corner of hill (thanks, Maddie, for the photo). Now it finds an open spot near the spawn,
  low on the land with nothing close blocking the view and hills and water further off, and shows half as much land
  again, fading into the horizon only at its very edge. The sky's glow now sits on the real horizon.
- **Music on the title screen.** The menus were silent. Now, a few seconds after the game opens, a calm golden-hour
  piece plays on the title screen and in the realm list and options, with a short pause between pieces. Entering a
  realm stops it and the world's own music follows; it is quiet while a realm loads. The music volume slider sets it.
- Tests: V0165TitleScreenTest (26 checks).
- Removed Attam.

## Alpha v0.1.64: Still Water

- **Biosphere lochs lie level.** The loch inside a biosphere used to follow the gentle roll of the grass around it,
  so its water sat at two or three different heights in steps. Now every loch and pond lies flat and still at one
  level over a flat bed, with its banks holding it all the way round. This applies to the Kept
  Gardens, the Hollow's biospheres and the Biospheres world type (thanks, Maddie, for spotting it).
- **Even light in the Kept Gardens.** A lattice of NeroStone now runs across the whole inner top of each garden
  dome, so every part of the garden has its own sun overhead and no dark band crosses the loch.
- **No more seams beside deep sections.** When a deep section is made, the chunks beside it now mesh again, so they
  no longer show stray water walls or shading lines along the border.
- New realms only, so existing worlds have no seams.
- **The launcher checks for updates.** When MarshLauncher opens, and every 6 hours while it stays open, it looks at
  the GitHub releases. If a newer full release is out it shows a banner with **Download update** (the release page,
  with the installer for each system), **Skip this version** and **Later**, and puts a dot on the Updates page.
  The nightly pre-release is never offered. The Updates page's "Check when the launcher starts" box turns it off,
  and its **Check for updates** button checks at once.
- **A more modern launcher.** The Play page opens on a hero card of in-game shots that cross-fade, with the installed
  version and the newest patch over them; pill tabs replace the old tab strip; PLAY and Download update are rose-to-
  violet gradient buttons; the split divider is thin, and without FlatLaf the scroll bars are slim and the drop-downs
  flat. The patch notes now open on the newest version, and the sidebar shows the right launcher version.
- Tests: V0164LevelWaterTest (8 checks).

Maintenance fixes added to v0.1.64 on 22 December (an audit of the Void Storage Network):
- **Breaking a full Void Drive in Creative lost everything in it.** Instant breaking skipped the "empty the drive
  first" guard. A drive holding items now can't be broken in Creative either.
- **The Pickarang could break a full Void Drive**, losing its items, and could also break blocks that can't be
  broken at all. It now bounces off both.
- **Items from a mod you have switched off are kept in the network.** They used to be dropped when the realm loaded,
  so the next save deleted them. They stay hidden at the terminal until the mod is back on.
- **Breaking a block on the same spot as a drive in another dimension** (or anywhere a drive was remembered) no
  longer deletes that drive. Only breaking a network part does, and never a drive that still holds items.
- A damaged network file with too many cells listed for a drive is now read correctly instead of garbling the
  rest of the file.
- Tests: MaintenanceTest (voidNetAudit, 10 new checks).

## Alpha v0.1.63: The Kept Gardens

- **The Kept Gardens.** Far below the world, around Y -1000 in the Basalt Deeps, lie great glass biospheres,
  the same as the ones adrift in the Hollow but bigger. Each one sits on a brick pedestal in its own vast cavern, and
  holds a living slice of the Highlands: a meadow, a loch, a pinewood or a heather moor, with trees, flowers and sheep
  and coos grazing.
- **A sun that is not the sun.** Each garden is lit by a sun of NeroStone at the top of its dome, and its cavern by
  NeroStone set in the roof, so the days still turn a thousand blocks down. Nothing hostile comes near.
- **The way in.** A door in the glass opens on to a bridge across the cavern and a stair climbing away into the rock.
  A gardener's chest stands just inside the door.
- **The lore.** They were made by the **Keepers of the Glass**, who built *two* sets of gardens: one adrift in the
  Hollow, one buried under the world, so that if one was lost the other would remember. Their books (*Seeding Plan*,
  *On NeroStone*, *The Last Keeper*, and endless generated ones) tell how, and why.
- Walking in shows A KEPT GARDEN, *A sun that is not the sun*. Compendium: *A Garden Kept*.
- New realms only, so existing worlds have no seams.
- Tests: V0163KeptGardensTest (18 checks).

## Alpha v0.1.62: NeroStone

- **NeroStone**, a synthetic sun (Maddie's idea): a block of bottled daylight, white-hot at the heart with gold rays in a
  bronze frame. It glows like a crystal lamp, and it **shines down like the open sky**: everything beneath it gets full
  daylight, all the way down to the first thing in the way, and that light spreads sideways across a room like
  sunlight through a skylight.
- It follows the day. Its light is daylight, so it is bright at noon, gold at dusk and dark at night.
- Set a ceiling of it in a cave and you have a meadow underground; drop one over a shaft and it lights the bottom.
- **Craft:** a Crystal Lamp ringed by four Rose Gold Ingots.
- Coming next: deep biospheres far underground, lit by great arrays of NeroStone.
- Tests: V0162NeroStoneTest (11 checks).

## Alpha v0.1.61: The Shattered Echo

- **The Shattered Echo.** Far below the world, between Y -440 and -260, lies the Listening House: a ruined
  church-library sunk in the slate. A vaulted nave thirty blocks high, two library aisles behind pillared arcades,
  rows of bookshelves dividing the aisles into reading bays, an apse at the east end with a great lectern and an
  altar, a west door with a round window above it, and a long corridor running out into the rock.
- **Lit by lava.** Every window has a pocket of lava behind it, so the glass glows orange, and a channel of lava runs
  under glass down the middle of the nave floor. Lava now shines as brightly as anything, in its own deep orange.
- **Broken and overgrown.** Parts of the vault have fallen in, with rubble heaped beneath. Walls are holed, pillars
  snapped, shelves stand gap-toothed or toppled, pews are missing. Moss carpets the floor, the stone is mossy and
  cracked, roots hang from the vault and lichen grows on the walls. The lava is always sealed in, so nothing leaks.
- **Its own books.** Chests in the reading bays and on the altar hold the Listening House's books: three handwritten
  ones (*Rule of the Listening House*, *Catalogue, Shelf Nine*, *The Answer*) and endless generated ones, each
  unique, telling of the choir that sang down into the rock to hear what sang back.
- Walking in shows THE SHATTERED ECHO, *Something answered*. Compendium: *Something Answered*.
- New realms only, so existing worlds have no seams.
- Tests: V0161ShatteredEchoTest (18 checks).

## Alpha v0.1.60: Lava, and the Great Ravines

- **Real lava.** A glowing molten liquid that lights the caves around it. It's thick and slow: it creeps out only
  three blocks from a source, and two sources never make a third. Wading in burns fast, and you keep smouldering for
  a few seconds after you climb out. Where lava meets water it hisses and sets: a lava source turns to obsidian,
  flowing lava to cobblestone. Your eyes in lava see only orange. And no, a bucket can't scoop it: it would melt.
- **Great Ravines.** Huge winding gorges two to four hundred blocks long and up to twenty-odd across, their walls
  leaning outwards as they rise, with ledges all the way down.
  - **Lava ravines** run deep, their floors far underground: a river of lava along the bottom, lavafalls spilling
    from notches high in the walls, basalt and magma crusting the rock near the heat.
  - **Water ravines** run shallower: a cold river along the bottom, waterfalls from the walls, moss and gravel at
    the edge.
  - About a third are cut open to the sky, so you can stand at the lip and look a hundred blocks and more down to the
    glow at the bottom. The rest are sealed halls deep in the rock.
- No sea or river ever drains into a ravine.
- New realms only, so existing worlds have no seams.
- Tests: V0160LavaAndRavinesTest.

## Alpha v0.1.59: Three New Cave Biomes

- **Frostvaults.** Under the snowy lands the cold has got into the rock: walls skinned in packed ice, snow drifted
  over the floors, icicles hanging from the roof. *"The cold got in."*
- **Mushroom Grottos.** Mycelium floors, red and brown toadstools, and in the bigger caves giant mushrooms with domed
  red or flat brown caps. Flecks of glowmoss on the roof give a faint light. *"Something grows in the dark."*
- **The Old Bones.** Dry granite caves floored with gravel, where huge bleached ribs of something long dead rise out
  of the ground and bones show in the walls and roof. *"Something lay down here."*
- They only take over plain caves, so Flooded Caverns, Glimmer Halls, Rootdeep and Magma Tubes stay where they were.
  They dress the new v0.1.58 tunnels and Pillar Halls too.
- New realms only, so existing worlds have no seams.
- Tests: V0159CaveBiomesTest (12 checks).

## Alpha v0.1.58: The Cave Upgrade

- **Winding tunnels.** On top of the old caves, new realms get classic carved tunnels: they wander for a hundred
  blocks or more, rising and falling, swelling into wide passages and pinching down to crawls, splitting into forks,
  and running straight on across chunk borders. Where one comes up under a hillside it opens into a cave mouth.
- **Rooms.** Many tunnel systems start in a broad, flat-floored room with several passages leading out of it.
- **Pillar Halls.** Rare great caverns deep underground (around Y -40 to -80), up to a hundred blocks across, their
  roofs held up by thick stone pillars, with magma pools glowing on the floor. The cave biomes (Glimmer Halls,
  Flooded Caverns, Magma Tubes...) dress them like any other cave.
- No sea, loch or river ever drains into the new tunnels.
- New realms only, so existing worlds have no seams.
- Tests: V0158CaveUpgradeTest (11 checks).

## Alpha v0.1.57: Snow, Spruce and the Extreme Hills

- **Snowy Spruce Forest.** Thick spruce woods in the cold, wet north: tall narrow spruces packed close, every bough
  snow-capped, the odd great conifer towering over the rest and snow lying all over the ground.
- **Mountain Forest Edge.** Where the woods climb into the mountains. Tall old conifers and slim pines cover rolling
  hilly ground; going up, the trees get shorter and thinner on the ground, and the highest ones carry snow.
- **Extreme Hills.** Big, steep, broken hills that stand far above the land around them: grass on the tops, sheer
  stone faces, cliffs that lean out over you, arches and ledges (the Wild Hills overhangs are always on here, and
  stronger), a few hardy spruces and oaks clinging on, and snow on the highest peaks.
- New realms only, so existing worlds have no seams.
- Tests: V0157HighlandBiomesTest (16 checks).

## Alpha v0.1.56: Wild Hills

- **Classic 3D terrain.** Until now every hill in the Old Valley was a simple heightmap: one solid column under
  every spot, so nothing ever leaned out over you. Now, in broad wild regions of the world, high and steep ground is
  shaped with 3D noise the way the genre's old terrain was: cliffs that overhang, arches you can walk under, shelves
  and ledges, stone outcrops and the odd lump of rock left hanging in the air.
- It grows with height and steepness, so foothills get a little character and crags and mountainsides get a lot.
  Valleys, bogs, dunes, coasts, rivers and lochs are left exactly as they were.
- New ground it opens up is dressed like the land around it (grass over dirt, bare stone on the crags), and trees
  and flowers grow on the new surface.
- New realms only, so existing worlds have no seams.
- Tests: V0156OverhangsTest (9 checks).

## Alpha v0.1.55: Lighter Strands

- **Void Strand chunks build about twice as fast.** Each strand twists up to the top of the world, so the game
  used to treat everything beneath it as being under a roof and flood light through nearly three thousand
  blocks of empty air in every column it passed over. In the open void that is pointless: now each spot simply
  takes its sky light from how far the nearest block above it is. Strands are a touch brighter for it, too.
- The mesher also skips whole empty layers when it builds faces.
- Everything else (the rest of the Hollow, the whole Old Valley) is meshed exactly as before; the test checks it
  byte for byte.
- Tests: V0155TallChunkSpeedTest (5 checks).

## Alpha v0.1.54: The Thorns

- **The Thorns**: far out in the Hollow, clusters of huge black spikes burst out every way from a dark knot of rock,
  like a burr hanging in the void. Six to ten spikes each, thick at the root and tapering to needle points up to a
  hundred and forty blocks out, some bending a little as they go and some running straight through the isles they
  meet. Obsidian, its skin cracked with basalt and veined with threads of faintly glowing gloamite.
- **The heart**: sealed inside each knot is a small chamber, lit by a single crystal lamp, with a chest: void eyes,
  voidsilver, gloamite, amethyst, rose gold and the odd hollow blade, journal or Voidsilver disc. You will have to
  dig in.
- They never come near the gate, Ardcraig, the cathedral or the Void Strands. New realms only.
- Tests: V0154ThornsTest (14 checks).

## Alpha v0.1.53: The Void Strands

- **The Void Strands**: here and there in the Hollow (about one every five hundred blocks) a vast double helix
  runs from the Hollow's floor to the top of the world, twisting past the isles. Its two pale strands of bone wind
  round each other, bound by rungs, and nothing about them is straight: the axis wanders, the strands breathe in
  and out, the twist hurries and slows, rungs have fallen and strands have snapped here and there.
- **Lit**: around the isles the strands are banded with *strandlight*, a new glowing bone as bright as a crystal
  lamp, and every rung carries a crystal lamp at its middle. Above and below they run on as pale shapes into the dark.
- **Water in the void**: down the middle of each hang three round stone fonts of still water, rimmed in glowing
  voidglass, each spilling over its lip in a thin fall that lands in the font below. The water is laid down already
  settled, so it never floods.
- **The Hollow is deeper**: it now runs from -900 all the way up to 2043. You fall out of it (and are dragged back)
  only below -900 instead of -16, so the strands can be climbed down a long way.
- New realms only for the strands; the deeper Hollow applies everywhere.
- Tests: V0153VoidStrandsTest (15 checks), including a run of the real water flow over the fonts that must change nothing.

## Alpha v0.1.52: Music of the Hollow

- **Three Hollow music discs**, played by the game's own piano, celesta and pad like every other disc:
  - *The Drowned Capital*: a slow minor waltz for an empty court (Ardcraig's treasury).
  - *Glass Gardens*: celesta in a Lydian drift, like light through a dome (Hollow ruins and airships).
  - *Voidsilver*: a driving Phrygian pulse in low octaves (the Hollow Cathedral's treasury).
- **Ardcraig has its own music**: *Ardcraig Without Lamps*, a broken waltz heard only inside the city wall,
  and *The Regent's Court*, heavy octaves that play only while the Drowned Regent fights.
- **More Hollow ambience**: glass chimes ring near the glass gardens, wind gusts and whistles through Ardcraig's
  empty windows, and far out in the open void something vast calls now and then. All of it is synthesised by
  the game, with subtitles.
- Tests: V0152HollowMusicTest (15 checks).

## Alpha v0.1.51: The Drowned Regent

- **Something still sits on the throne of Ardcraig.** Walk into the palace's great hall and the Drowned Regent
  rises from its throne: tall and gaunt, in a rotted robe of state with a pale mantle, a crown of gold and
  gloamite on its head and a sceptre in its hand. It is the only one left in the city.
- **Decrees**: every few seconds it shouts a decree ("BY ORDER OF THE REGENT: KNEEL!") and a blast of force
  throws back everything near it. Keep your distance when it speaks, then close in.
- **The Last Decree**: at half strength it returns to its throne and speaks the Last Decree, a far bigger blast
  through the hall. After that it is faster and its decrees come more often.
- **Its fall**: voidsilver, rose gold, void eyes, amethyst and a good chance of voidsilver leggings, boots,
  sword and a rose gold charm. Defeated, it stays defeated.
- **Compendium**: "A City Without Lamps" (find Ardcraig) and "The Last Decree" (bring down the Regent).
- Tests: V0151DrownedRegentTest (12 checks).

## Alpha v0.1.50: The Treasury of Ardcraig

- **The capital has a name**: walk through its wall and the title **Ardcraig, the Drowned Capital** appears.
  The music turns to the Hollow's emptiest piece. Nothing lives in the city; whatever is left is in the palace.
- **Chests in the ruins**: about one house in five still has a chest in its back corner, with the city's
  books, voidsilver, rose gold, lanterns, maps and bones. Two of the palace towers keep a chest on their first floor.
- **The throne and the treasury**: at the north end of the great hall stands a throne with a tall back crowned
  in gloamite. Behind it are the treasury's two chests, with voidsilver armour, the hollow blade, void eyes, rose
  gold charms and always the city's own story.
- **The city's books**: a new kind of generated book about Ardcraig, its Regent, the lamplighters and the Last
  Decree, plus three handwritten ones: *The Census of Ardcraig*, *Lamplighter's Round* and *The Last Decree*.
  Every book found before keeps its words.
- Four older journal titles that were too long for the book screen have been shortened.
- Realms made in v0.1.48 and v0.1.49 keep their capital exactly as it was. New realms only.
- Tests: V0150CapitalLootTest (24 checks).

## Alpha v0.1.49: A Faster Hollow

- **Empty void costs nothing**: more than half of the Hollow's chunks are open void. They used to go through the
  whole mesher (light flooding included) just to come out empty; now they are recognised at once.
- **Faster meshing**: the cube sweeps only visit the band of layers that actually hold blocks, and each block's
  face pictures are looked up once per chunk instead of once per face. Hollow chunks mesh about 40% faster overall.
- **The capital generates four times faster**: the plinth's shape is worked out once per column instead of once
  per block.
- Nothing looks different: the test builds every mesh with the shortcuts on and off, in the Hollow and the Old
  Valley, and they match to the last byte.
- Tests: V0149HollowSpeedTest (7 checks).

## Alpha v0.1.48: The Drowned Capital

- **A lost city**: once in every realm, across the Hollow from the cathedral, a whole capital lies ruined on a vast
  broken plinth of rock about three hundred blocks across, with roots trailing from its underside into the void.
- **Streets and houses**: a grid of paved streets and wide avenues, some 170 houses of one to four storeys (taller
  towards the middle), roofless and crumbling more the higher they rise, rubble and bones in the lanes, gloamite
  glowing up between the setts, and dry fountains in the squares.
- **The palace**: at the middle, on a stepped platform, a great keep with a pillared hall, four round towers under
  slate cones and a spire rising above everything.
- **Walls and rifts**: a city wall with twelve towers and four gates where the avenues leave; three great rifts have
  split the plinth into plates, and the streets cross them on stone bridges.
- Isles, biospheres, ore orbs, rope bridges and derelict airships keep clear of it. New realms only.
- Showcase tool: `city_` shots in the capital's own coordinates.
- Tests: V0148DrownedCapitalTest (15 checks).

## Alpha v0.1.47: Optimisation

- **Faster world generation**: ore veins no longer test empty air, the cave field is interpolated once per column
  instead of once per block, and chasms are ruled out with a cheap distance check before the exact one. Terrain
  generation is about 10% faster (3.5 to 3.1 ms a chunk on two cores).
- **Faster chunk building**: the mesher looks block shapes up in a table instead of a long chain of checks, and each
  meshing thread reuses its buffers instead of regrowing them for every chunk: about 10% faster again.
- **Exactly the same worlds**: every change was checked with a fingerprint of hundreds of generated chunks and their
  meshes, before and after. Not one block or vertex differs, so existing realms carry on seamlessly.
- Tests: V0147OptimisationTest (6 checks: each fast path against the old one).

## Alpha v0.1.46: The Great Gate

- **A new Void Gate**: in Old Keeps of new realms, the gate is no longer a ring of frames round a pit in the floor.
  A tall arched gateway of carved void-stone now stands against the north wall of a lofty gate hall, its opening seven
  blocks wide and twelve high, banded with glowing runes.
- **Eyes in the walls**: twelve sockets are set into the hall's east and west walls, six a side, each over a little
  ledge. Set a Void Eye in every one (the game tells you how many are in) and the gate wakes: a starless dark fills
  the arch, drifting with faint lights. Walk into it to reach the Hollow.
- **The way home** is a smaller arch of the same stone on the Hollow's home island, always open.
- The keep's north corridor now runs beside the gate, so the library is still easy to reach.
- Realms made before v0.1.46 keep their rings, and the rings still work.
- New blocks are states of the stone host (48 to 51); sockets drop Void Gate Frames, arch stone drops Keep Brick,
  and only a corundum pickaxe lifts them.
- Showcase tool: `keep_` shots inside the nearest keep (`_open` sets every eye).
- Tests: V0146GreatGateTest (22 checks); V0122/V0123 now check the ring in pre-v0.1.46 realms.

## Alpha v0.1.45: The Biospheres World Type

- **A new world type: BIOSPHERES** (Create Realm > World Type, the launcher's `--preset biospheres`, or the server's
  `world_type=biospheres`). The whole overworld becomes a sky of great glass domes floating over a calm sea, each
  holding a slice of the Highlands, all joined by rope bridges.
- **Seven kinds of dome**: meadow, loch, pinewood and heather moor, plus snowcap (snow and pines), autumn wood (red
  and gold leaves) and sands. Heights drift slowly across the grid, so the bridges between neighbours are always
  walkable.
- **Ore orbs** hang in the gaps between the domes, and sheep, coos and chickens live in them.
- You start in a clear glade in a meadow dome at the middle of the world.
- Inspired by the developer's own Biospheres Minecraft mod, built fresh for Marshintine.
- Tests: V0145BiospheresWorldTest (12 checks).

## Alpha v0.1.44: Life in the Biospheres

- **The gardens are alive**: sheep, coos and chickens now live in the Hollow's biospheres. They appear in pairs on
  the grass while you are near a dome, up to five to a garden. The open isles still have none.
- **Brighter gardens**: domes in new realms have five lantern posts in the grass instead of three.
- **New lore**: books found in the Hollow now speak of the glass gardens and the orbs in the dark.
- Fixed while testing: the Hollow's own creatures counted against the animal limit, so gardens near busy isles
  never got any; and animals were turned away from any spot with a flower on it.
- Tests: V0144BiosphereLifeTest (7 checks).

## Alpha v0.1.43: Ore Orbs

- **Treasure in the void**: small spheres of ore now hang in the open void between the Hollow's isles, each in a
  cracked glass casing with a glowing gloamite heart and seams of gloamite that light it up in the dark.
- **Four kinds**: cobalt (the commonest), amethyst, rose crystal and, rarely, voidsilver.
- **Nothing leads to them**: you need a glider, a bridge of your own blocks or a brave jump, and mining one out over
  the void is a risk of its own. About 130 to 140 per realm, never touching an isle, a biosphere, a bridge, the home
  island or the cathedral. New realms only.
- Inspired by the ore-orb idea from the developer's own Minecraft mod, built fresh for Marshintine.
- Showcase tool: `orb<n>_` shots about the n-th nearest orb.
- Tests: V0143OreOrbsTest (11 checks).

## Alpha v0.1.42: Biospheres of the Hollow

- **Gardens in the void**: great glass spheres now float in the open void between the Hollow's isles, each holding
  a living slice of the Highlands on a bowl of dark rock. There are four kinds: a **meadow** with flowers and a
  pond, a **loch** with water in the middle, a **pinewood** packed with tall trees, and a **heather moor**.
- A crystal lamp hangs at the top of every dome and a ring of eight is set into the glass, so they glow across the
  dark like lanterns. Lantern posts stand in the grass inside.
- **Bridges lead in**: many of them are linked to the isles around them by the new rope bridges, which open a
  doorway through the glass where they meet it.
- About 15 to 30 per realm, never touching an isle, the home island or the cathedral. New realms only.
- Inspired by the floating-biosphere idea from the developer's own Minecraft mod, built fresh for Marshintine.
- Showcase tool: `sph<n>_` shots about the n-th nearest biosphere.
- Tests: V0142HollowBiospheresTest (13 checks).

## Alpha v0.1.41: Rope Bridges of the Hollow

- **Bridges between the isles**: neighbouring isles in the Hollow are often joined by a rope bridge: a timber deck
  three blocks wide with rails on both sides, a lantern post at each end, and old ropes trailing beneath it into the
  void. They sag gently in the middle and never climb more than a step at a time, so you can walk them.
- **A way out from the gate**: two or three bridges lead from the home island to the nearest isles (in nearly every
  realm), so a newcomer through the Void Gate can set off on foot before they have a glider.
- About 20 to 40 bridges per realm, up to 64 blocks long; none crosses the cathedral's grounds.
- New realms only: realms made before v0.1.41 generate exactly as they did.
- Showcase tool: `br_` shots placed from the first bridge.
- Tests: V0141HollowBridgesTest (13 checks).

## Alpha v0.1.40: Stacks and Drops (audit)

- **Stacks respect each item**: the inventory, chests, crafting output and the kiln used to stack everything to 64.
  Now every item stacks only as high as its own limit: beds, tools, shears, buckets and runestones one at a time
  (or 16 where that is their size), eggs and signs to 16. Modded items keep their own size too.
- **Dropped items despawn**: items left on the ground disappear after five minutes, as you'd expect, so a long
  mining trip no longer leaves thousands of items behind. Written books and fireworks never time out (each is one of
  a kind). If more than 2,000 items lie around at once, the oldest ordinary ones go first.
- **The void keeps nothing**: an item dropped off an isle in the Hollow used to fall forever, still being worked on
  every frame. Now it is gone once it falls out of the world.
- **Books of lore**: tidied the wording of generated books (no more "behind of the crypt" or titles cut off half way).
- Showcase tool: `sky_` shots placed from the nearest sky citadel, `_lore<n>` shots that open a book, `booktext` /
  `booktitle` lines.
- Tests: V0140StacksAndDropsTest (14 checks).

## Alpha v0.1.39: Books of Lore

- **Every book is its own**: a journal found in a chest is now usually written for that chest alone. The world and
  the chest's place decide it, so no two are the same: its own title and author, and two to five pages of diary
  entries, warnings, riddles, scraps of hymns, omens and notes about things buried "nine paces west of the cairn".
  Some end strangely ("The ink on the final page is still wet.").
- **They speak of where they were found**: books in the Hollow Cathedral talk of the crypt, the choir and the bell;
  Hollow books of the isles and the crawlers; Old Keep books of the gate and its eyes; mine books of the pale miner.
  About a third carry one true hint about the game (a recipe, a danger, a way to find something).
- **18 new handwritten books** to go with them, for the cathedral, the Hollow, the Keeps, the abandoned villages,
  the deep mines and the sky, and each only turns up in its own kind of place. One of the cathedral's books gives
  the real position of your world's cathedral.
- The cathedral's chests hold a book four times in five now, and its treasury always one.
- Books take no room to store: a chest keeps just one number, and the book is written when you open it.
- Tests: V0139LoreBooksTest (21 checks; 12,000 sample books, all different).

## Alpha v0.1.38: The Vesper Wraith

- **A guardian for the crypt**: the Vesper Wraith rises from between the tombs when you come near the cathedral's
  treasury. A tall hooded figure in grave-pale robes with coal-violet eyes, holding out a lantern that lights it
  even in the dark crypt. 220 health (the Hollow Warden has 160), hits for 7, and hunts you anywhere in its crypt.
- **It calls the dead**: every 14..20 seconds while you are in the crypt it raises skeleton swordsmen from the
  tombs, two at a time, never more than four standing.
- It has its own boss bar, death message ("SILENCED BY THE VESPER WRAITH") and loot: 4..8 voidsilver ingots, void
  eyes, stained windows, gloamite and a 50% chance of a hollow blade. The bell tolls when it rises and when it
  falls. Beaten once per realm (kept with the other bosses; the save now keeps a fourth boss bit).
- Advancement: Last Vespers.
- Showcase tool: a shot named `..._mob<kind>` stands that creature in front of the camera.
- Tests: V0138VesperWraithTest (19 checks).

## Alpha v0.1.37: Finding the Cathedral

- **The bell**: the Hollow Cathedral's bell tolls three slow strokes every minute or so, heard up to 420 blocks
  away and louder the nearer you are, so you can follow it across the void. Far off it is dulled and loses its
  bright partials; close by you hear the clapper's knock and the hum. Subtitles: "A distant bell tolls" /
  "The cathedral bell tolls". (Built from bell-like inharmonic partials, each with its own decay.)
- **The Wayfinder** now works in the Hollow: it points to the cathedral ("HOLLOW CATHEDRAL: 312 BLOCKS SOUTH-WEST,
  14 UP") and trembles when you arrive. In the Highlands it still finds the Old Keeps.
- **Vespers in the Void**: the Hollow's seventh piece, a slow Dorian chorale heard only on the cathedral's grounds.
- **Discovery**: "THE HOLLOW CATHEDRAL" when you first reach its grounds each visit, and two advancements:
  Vespers in the Void (find it) and Stained Light (carry an amber window).
- Tests: V0137CathedralAtmosphereTest (18 checks), which also caught the bell's tone being cut off on its first
  sample before release.

## Alpha v0.1.36: The Hollow Cathedral

A vast ruined Gothic cathedral stands on its own rock far out in the Hollow: one per realm, 480 to 580 blocks
from the home island (the Hollow is about 6,000 chunks across, so this is the "one in five thousand chunks" ruin).
All our own design, in the spirit of the great High Gothic cathedrals.
- **The building**: 136 blocks long, 65 across the transept, its south-west spire 138 blocks above the floor.
  A seven-bay nave with aisles, clustered piers, pointed arcades, a triforium band and two-light clerestory windows
  under a ribbed pointed vault and a steep slate roof; flying buttresses with pinnacles down both flanks; a transept
  with a rose window in each gable; a choir with stalls; an apse with an ambulatory, five radiating chapels and the
  high altar; a twin-towered west front with a deep stepped portal, a gallery of niches and a great rose window;
  slender octagonal spires on the towers and over the crossing.
- **The crypt** under the crossing and choir: groin-vaulted bays on short pillars, sarcophagi, ossuary walls of
  bone, lamps, and the treasury at its east end, reached by two stairs from the transept.
- **The grounds**: a paved approach with lamp posts, a graveyard, and roots hanging under the rock.
- **The ruin**: the vault and roof have fallen in over the nave, leaving a heap of rubble and moss beneath; the
  north aisle has collapsed; the north spire and the crossing spire are broken off; windows are shattered and stone
  cracked, more of it the higher you climb.
- **Loot**: chests at the high altar, in the axial chapel and up the south tower; the crypt treasury has the best
  (voidsilver armour, hollow blades, airship blueprints). New loot tables `hollow_cathedral_chest` and
  `hollow_cathedral_treasury`.
- **Eight new blocks** (items 440..447, stone-host states 40..47): cathedral stone (four hollow bricks), carved
  tracery (four cathedral stone), slate tiles (three slate), crimson, violet and amber windows of stained voidglass
  that glow (voidglass over rose dust, two voidglass, voidglass over a gloamite shard), cathedral floor (cathedral
  stone and bone blocks crossed) and cracked cathedral stone (found only in the ruin).
- Built column by column from one function of the cathedral's own coordinates, so every chunk writes exactly its
  share; a chunk holding part of it generates in about 20 ms. No isle or derelict airship is placed on its grounds.
  New realms only (generation 122): older realms keep their Hollow exactly as explored.
- Showcase tool: `cat_` shots place the camera in the cathedral's own coordinates.
- Tests: V0136HollowCathedralTest (63 checks), including nine generated chunks matching the plan block for block.

## Alpha v0.1.35: Server audit

An audit of the headless server end to end. Fixed:
- **Forged log lines.** A chat line, whisper, MOTD or realm name could carry line breaks or terminal escapes, so a
  player could make text that looked like a server message in the console, the web panel and other players' chat.
  Control characters are now removed everywhere text comes in (accents, Gaelic and emoji are untouched).
- **Player names** are checked when someone joins (3 to 16 letters, digits or `_`), before any other work.
- **Chat floods.** A player can send 8 lines in 4 seconds; the rest are dropped and they are told once. Blank lines
  aren't sent.
- **Idle connection floods.** At most 32 links may wait in the handshake at once, 4 per address; extra ones are
  closed at once, and slots are given back as links finish, so idle connections can't lock players out.
- **`time NaN`** (or `Infinity`) broke the server clock; numbers must now be real and past-a-day values wrap.
- **`open banana`** used to close the realm quietly; `open` takes on or off, shows the state with nothing, and is
  kept in the settings file.
- Console and panel input is cleaned and cut at 512 characters.
- Docker images are now built from the released server zip and published for **amd64 and arm64**.
- Checked and kept: 25 links of garbage (zero, huge and negative frame lengths, an HTTP request, random bytes) don't
  stop real players joining; settings files that are random bytes, cut off, saved with a BOM or with Windows line
  endings; a settings file that can't be written (the change still applies and the log says why); a port in use
  (clear reason, exit code 1); far chunks unloaded when nobody is near.
- Tests: V0135ServerAuditTest (36 checks).

## Alpha v0.1.34: Server rules and backups

- **World type** in the settings file (`world_type`: default, superflat, skyblock, deep_cavern, amplified_crags),
  used when the server makes a new realm; new realms start where that world type wants players.
- **Fixed:** a server always grew Highlands terrain, even for a Skyblock or Deep Cavern realm made in the game, and
  told players so. The server now loads and saves each realm's own world type.
- **Difficulty** (`difficulty`: peaceful, easy, normal, hard). Players use the server's difficulty while they are
  in its realm, and their own comes back when they leave; it is never written into their options. Options shows
  "BY SERVER" meanwhile. A friend hosting from the game shares their difficulty the same way. Players can't change
  it for others. Console `difficulty <name>` tells everyone at once and is kept in the settings file.
- **Backups**: every `backup_minutes` (default 60, 0 = off) the realm is saved and zipped into `backups/`, keeping
  the newest `backups_kept` (default 5). Zips are written under a temporary name and renamed when whole; pruning
  touches only that realm's zips. Console `backup` makes one now.
- **Status**: console `status` shows the realm, world type, players, difficulty, time, weather, port, uptime, loaded
  chunks, memory, last save and last backup; the web panel's status has the new fields too.
- Tests: V0134ServerRulesTest (41 checks).

Maintenance fixes added to v0.1.34 on 21 December (co-op, full inventories, small windows):
- **Joining a realm could fail at random** with "the host did not answer properly": the host's game tick could write to
  a new player before their welcome was sent. The welcome now always goes first. Someone whose connection dropped can
  come straight back to a full realm (their own dead link used to hold their place), two players joining at once can't
  go over the limit, and coming back no longer announces that you left.
- **A full inventory no longer destroys items.** Items on the ground stay there until there is room. Closing a crafting,
  rune or tinkering screen, and anything handed to you (harvests, fish, empty buckets and vials, kits, loot bags,
  rewards), drops at your feet if it does not fit. Closing the window with items on the cursor or in a grid keeps them.
- **The Void Terminal copied items** when only part of a stack fitted in the inventory. Fixed.
- Rockets and stars left in a crafting grid keep their design and their number; more than 64 of an item given at once
  is no longer cut to 64.
- **Screens on small windows**: the UI scale is reduced when the window can't hold the biggest screens at that size (200%
  on a 1280x720 window put half the Void Terminal off the screen); Options shows the scale in use.
- **Touchpads**: the catalog, the Void Terminal and scrolling over slots move one step per notch, not one per tiny
  movement. The recipe book no longer reacts to clicks on a row it does not draw, or offers free items in Survival.
- Tests: MaintenanceTest, a new suite for daily maintenance.

## Alpha v0.1.33: Headless server

Run a Marshintine realm on your own PC, a home server, a rented Linux box or in Docker, with no window and no
graphics card. Everything for it lives in `headlessmarshintine/` and ships as its own download.
- **`marshintine_server_properties.prop`**: the server's settings in RBIScript (`game.server_properties({...})`):
  realm, seed, port, max players (1..64), message of the day, open or friends-only, a whitelist, view distance,
  autosave interval and the web panel. Written with comments on the first start; anything left out keeps its
  default; out-of-range numbers are pulled into range and mistakes are reported without stopping the server.
  Command-line flags still win, and `--config` reads the file from elsewhere.
- **Console**: new `whitelist`, `motd` and `max-players` commands. Their changes are written back to the settings
  file (only that setting, so this run's flags are never baked in).
- Players get the message of the day once as they arrive; the player limit is enforced ("the realm is full").
- **Start scripts** for every system: `start-server.sh` (Linux, macOS, FreeBSD; plain POSIX sh, checks for Java 21),
  `start-server.bat` (Windows) and `start-server.command` (double-click on macOS). The server folder keeps its own
  realms, settings, ban list and panel certificate.
- **Docker**: a `Dockerfile` that builds from source, a `Dockerfile.prebuilt` for the server zip, and
  `docker-compose.yml`. Data in a `/data` volume, an unprivileged user, a health check, the panel published to
  localhost only. Releases push `ghcr.io/edx-x11/marshintine-server`.
- **Services**: a systemd unit (Linux) and an rc.d script (FreeBSD).
- `gradle stageServer` builds the bundle; each release adds `marshintine-server-<version>.zip`, smoke-tested in CI
  (it starts, writes its settings, saves and stops).
- Fixed: whitelist names from the file are matched case-blind like ones added in game.
- Tests: V0133ServerTest (75 checks), including a server started from a settings file that turns away a player
  not on the whitelist, greets the next with the message of the day, and refuses a third when full.

## Alpha v0.1.32: Audit - saves that survive a crash

An audit of what happens to saves when the game or the computer stops at the worst moment.
- **A realm could be locked away.** The realm's level file was rewritten in place each save. If the game stopped
  mid-write, the file was left empty, and the game then called the realm "made before" this version and refused to
  open it. The level file (and the realm's structure, entity and stats files) is now written whole and moved into
  place, and a damaged level file next to current-format regions is simply rewritten so the realm opens.
- **Airships** and the **friends list** are now saved the same safe way (a crash mid-save keeps the old file).
- A loaded player never has a negative or runaway stack, or impossible health or hunger.
- Checked: random junk in the Void Network, airship, Compendium and region files is refused without a crash, and a
  cut-off airship file keeps the ships it could read.

## Alpha v0.1.31: Audit - chat network and text fields

An audit of the two areas not yet looked at in depth: the peer-to-peer chat mesh's network and crypto paths, and
the menus' text fields.

### Chat mesh
- The crypto checks out: every packet is signed over everything but its hop count (the encryption key included, so a
  relay can't swap it), replays are refused, and private lines use a fresh key and nonce each time.
- A peer's shared list of addresses can no longer point your game at loopback, multicast, wildcard or privileged
  ports, so the mesh can't be used to bounce traffic at other machines.
- The mesh now remembers at most 512 peers and 512 addresses; past that, the peer heard from longest ago is
  forgotten (friends never are). Identities are free to make, memory isn't.
- A peer's status (realm name, host, Discord name) is trimmed to sensible lengths, and a status with an impossible
  port is never offered as joinable.

### Text fields
- Realm names and seeds take printable text only. Control and line-separator characters could add extra lines to a
  realm's level file, and emoji were cut in half.
- Pressing T to chat no longer starts the line with "t", and / no longer starts a command with "//".

### Rendering
- The selection box, aim check and tool tip no longer ask the world for a block in a way that could generate land
  in the middle of drawing a frame.

## Alpha v0.1.30: Cave biomes

New worlds' caves now have character. Each region of the underground, a few hundred blocks across, takes on one of
these, within the depths that suit it:
- **Flooded Caverns** (Y -80 to 10): caves drowned below a still water table, level across the region but higher or
  lower from one region to the next; clay and gravel beds, lichen on the roofs. Listen for drips.
- **Glimmer Halls** (below Y 0): walls skinned in pale calcite, floors and roofs studded with rose crystal and corundum
  that light the halls. They chime.
- **Rootdeep** (Y -10 up to just under the surface): shallow caves where roots break through the roof in strands;
  earthy walls, mossy floors and toadstools.
- **Magma Tubes** (below Y -40): old lava tubes lined in basalt, with floors of obsidian crust and glowing magma.
  Something bubbles.
- **Echoing Chasms**: narrow slots cut over a hundred blocks down into the rock, with ledges on their walls and a pool
  at the bottom. They never break the surface. Stones skitter far below.
- Each has an area title and its own sounds. Ordinary caves are still the most common.
- Only worlds made from this version on (generation 121) get cave biomes, so older worlds have no seams.

### Bug fixes
- Deep caves counted as "open sky" whenever the surface was more than 28 blocks overhead (a rule meant for sky
  islands and citadels). Deep underground there was no cave fog, no cave music and no muffled rain. A far roof now
  counts as open only near the surface.
- The weather's cold (frosted screen edges, extra hunger) reached you deep underground. It now needs open sky.
- The overworld's cave rumble played in the Hollow and the Misty Veil whenever you were low enough.
- F1 now hides advancement toasts too (they wait until the HUD is back).

## Alpha v0.1.29: Four more Hollow biomes

The Hollow's archipelago grows from five biomes to nine. Each new one shares regions with an older one, so every
part of the Hollow now has two moods.
- **Crystal Shelf**: bare hollowstone stepped into level shelves, bristling with leaning spires of violet
  **Voidglass** that glows in the haze. Violet glints drift in the air.
- **Ashen Hush**: grey ash under a slow, silent fall of ash. Bleached, capless stems of long-dead mushrooms stand
  and lie about with scattered bones. It is the quietest place in the Hollow: the crackle almost never comes.
- **Rootwood Hang**: isles held together by roots, which hang in long strands beneath them; tall fungal stems on top.
- **Glowmire**: low, flat isles of glowing teal **Glowmire Moss** broken by still pools, thick with small mushrooms,
  spore tufts and glowing caps. The pools are always walled in, so none spill into the void.
- New blocks (items 436..439): **Hanging Roots**, **Voidglass** (needs an iron-tier pick), **Glowmire Moss** and
  **Bleached Stem**.
- New recipes: 4 Bleached Stems make 4 planks; Voidglass over a torch makes a Crystal Lamp; 3 Hanging Roots in a
  column make 3 ladders.
- Each new biome has its own haze, motes, area title and music from the Hollow's set.
- The Compendium's "The Hollow Awakens" now asks for all nine biomes.

### Bug fixes
- The overworld's frost (the pale edges and the hunger drain of being cold) could reach you in the Misty Veil and
  the Hollow, wherever the overworld at the same spot was snowy. Cold now only bites in the overworld.

## Alpha v0.1.28: Clean sound (the scratchy macOS audio fix)

### What was wrong
- Every sound effect was made as **8-bit** audio at 22 kHz. Quiet sounds (footsteps, drips, distant animals) only
  had a handful of levels to work with, which you hear as grit and hiss.
- Every sound opened its own audio line, played and closed it. On macOS each open and close could click, and the
  system had to convert every line's 22 kHz to the speaker's 48 kHz on its own.
- Sounds were played one at a time on a single thread, so a long sound (the Hollow's hum, thunder) held up
  everything behind it and sounds arrived late in a burst.

### What changed
- **One shared output** for everything: music, jukeboxes, sound effects, rain and wind are mixed together in
  floating point and go out through a single line that stays open.
- The output runs at the **rate the device prefers** (48 kHz, else 44.1 kHz), in **16-bit stereo**, with a
  high-quality cubic resampler and a touch of dither so quiet fades stay smooth.
- Sound effects are made in **floating point** and never pass through 8 bits.
- Sounds no longer wait for each other: up to 40 play at once, and past that the oldest fade out quickly.
- Every sound fades in and out over a few milliseconds, so none starts or stops with a click.
- A soft limiter keeps a loud pile-up (an explosion in a storm) from clipping.
- A bigger output buffer on macOS, and the audio thread runs at high priority, so the sound never runs dry.
- **Options > Audio**: an **Output buffer** setting (Small, Normal, Large; Large is for a busy machine that still
  crackles; it applies at once) and a line showing the output in use, such as "48 KHZ 16-BIT STEREO".

### Also
- The options screen is now fully opaque.

## Alpha v0.1.27: Options, mouse and touchpad controls

### Every action can be rebound, to a key or a mouse button
- **Attack / Break, Use / Place and Pick Block** are now ordinary bindings. Put them on any key or any mouse
  button: swap left and right for a left-handed set-up, or put Break and Place on keys (handy on a laptop).
- The fixed keys are rebindable too: Open Chat (T), Open Command (/), Perspective (F5), Zoom (F4), Recipe Journal (J),
  Compendium (L), Statistics (K), Social (F6), Hide HUD (F1) and Screenshot (F2). That makes 32 actions in all.
- A mouse side button can carry any action, such as perspective, inventory or a hotbar slot.
- New **Key Binds** page (Options > Controls > Key Binds): two pages, movement and actions first, hotbar and screen
  keys second. Click an action, then press a key **or a mouse button**. A binding used twice is marked (TWICE).
- Menus always use the real mouse buttons, so a rebind can never lock you out of a screen.
- Gamepad buttons follow your bindings.

### Mouse and touchpad options (Options > Controls)
- **Break: Hold / Tap to toggle**. With toggle on, tap once to start mining and tap again to stop, so a trackpad
  doesn't need a held click.
- **Ctrl+Click as Use**: a one-button trackpad's right click. It is on by default on macOS.
- **Sneak and Sprint: Hold / Toggle**.
- **Scroll speed** and **Invert scroll**. A touchpad's many small scroll steps now add up to one slot instead of
  spinning the hotbar; a mouse wheel still moves one slot per notch.
- **Raw mouse input** (unaccelerated motion where the system supports it).
- **Touchpad preset** and **Mouse preset** set all of the above in one click.

### Other settings
- **Damage tilt** (Accessibility): the camera tips a little when you are hurt. You can turn it off.
- **Show hand** (Accessibility): hide the first-person hand and held item.
- The options screen no longer lets the pause menu show through behind it.

### Bug fixes
- Taking a screenshot (F2) changed the weather as well. It now only takes the screenshot.
- R sent you straight back to spawn in survival. It now only works in creative.
- An old F6 weather toggle could still fire outside the game; it's gone.
- Zoom no longer starts while you type in chat.
- Two option labels lost characters the menu font doesn't have.

## Alpha v0.1.26: The Hollow Awakens, part 4 (Highland airships)

- **Build airships** at an Airship Wright's Bench (found on derelict Hollow airships). Right-click the bench:
  - **Highland Airship**: 1 Airship Blueprint, 16 Heather Wool, 24 Timber Planks, 4 Voidsilver Ingots, 4 Gloamite.
  - **Highland Cargo Ship** (sneak + use): 2 Blueprints, 32 Wool, 48 Planks, 8 Voidsilver, 8 Gloamite, 2 Chests.
  - Without the materials the bench lists what each ship needs.
- **Launch** a ship by using its kit toward open sky; it floats where it is put.
- **Fly it**: right-click the ship to take the helm. W/S throttle, A/D turn, Jump climbs, Sprint descends, Sneak
  leaves the helm. The airship tops out at 16 blocks a second and turns quickly; the cargo ship is longer and
  slower (10 blocks a second) but carries a **27-slot hold** (sneak + use on its deck). Ships stop against cliffs and
  the ground instead of passing through, hang in the air when left, and fly anywhere: the Highlands, the deep or
  the Hollow.
- **Pack it up**: five hits turn a ship back into its kit (a cargo hold's goods spill out).
- Ships save with the realm (`airships.dat`).
- Showcase tool: `ship <kind> <x> <y> <z> <yaw>` puts ships in a scripted screenshot.

## Alpha v0.1.25: The Hollow Awakens, part 3 (the Void Storage Network and derelict airships)

### The Void Storage Network
An item network built from Hollow materials (our own design):
- **Void Core**: powers a network. **Void Cables** join its parts (any face touching any face).
- **Void Drives** hold up to four **Void Cells** each: 1K (1,024 items), 8K (8,192) or 64K (65,536). Right-click a
  drive with a cell to install it; right-click with an empty hand to see how full it is.
- **Void Terminal**: everything on the network in one searchable grid. Click to take a stack, right-click to take
  one; click your own items below to store them.
- **Import Bus**: pulls everything from a chest beside it into the network (64 items a second).
- **Export Bus**: right-click it holding an item to choose; it sends that item into a chest beside it.
- A drive that still holds items can't be broken, so nothing is ever lost. Network contents save with the realm
  (`voidnet.dat`).

### Derelict airships
- Broken Hollow airships drift high between the isles (Y 112..141): a plank hull with holes, three masts and
  rigging, a long torn envelope of grey wool, a lantern, a hold chest with their own loot (Airship Blueprints,
  voidsilver, gloamite, wool, planks, now and then a glider) and, on most, an **Airship Wright's Bench**.
  Blueprints and the bench are used to build airships in v0.1.26.

### Crash reports
- When the game crashes it now writes a crash report in the classic style to `crash-reports/` beside the logs:
  a quip at the top ("Overloaded with Baa. Try again.", "How did you get here?", "The Coo ate the stack trace.",
  and 17 more), the time, a plain description, the stack trace and the system details (version, realm, OS, Java,
  memory, CPUs, mods).

## Alpha v0.1.24: The Hollow Awakens, part 2 of 4 (ruins, bones, ores and gear)

### Ruins and remains
- **Hollow ruins**: every big Basalt Spires isle carries a broken hall of Hollow Brick (ragged walls, window slits,
  pillars, a doorway) with a tower whose top has fallen, an altar lit by gloamite and a chest of ruin loot.
- **Giant skeletons**: half-sunk remains lie across the Bone Barrens: a long spine, arching ribs with gaps where
  bones have fallen, a broken skull with eye sockets, and a tail sinking into the ash.

### Ores and gear
- **Voidsilver Ore** deep inside every isle and violet, glowing **Gloamite** on their undersides (seen from below,
  the isles glitter). Both need a Corundum Pickaxe.
- Raw Voidsilver smelts in the Rose Kiln into **Voidsilver Ingots**: a full **Voidsilver toolset** (tier 6:
  pickaxe, axe, shovel, hoe, sword) and **Voidsilver armour** (the best protection in the game), all from the
  classic crafting patterns.

### Living ground
- **Hush Veins** streak the mould of the Mouldfen and Gloomcap Forest. Run or dig near one and it hums, and Mould
  Crawlers climb out to see what woke it (once every 15 seconds at most). Sneak and walk to stay quiet.
- **Ember Vents** glow among the Basalt Spires, breathing smoke and sparks; standing on one burns.

### Blocks, items and fixes
- Bone Block, Hollow Brick, Cracked Hollow Brick, the ores, Hush Vein and Ember Vent can be placed (404..422).
- Fixes: Highland animals, Infernal Champions (the "Ultra Elder Coo" boss bar seen on a Hollow isle) and rain no
  longer appear in the Hollow.
- Three new Compendium advancements: Silver of the Void, Light from Below, Clad in the Void.

## Alpha v0.1.23: The Hollow Awakens, part 1 of 4 (mould and mist)

"The Hollow Awakens" runs from v0.1.23 to v0.1.26 and turns the Hollow into a full dimension.

### Biomes and isles
- The Hollow is now an archipelago reaching about 700 blocks out: one big isle (radius 14..30, rolling hills) and
  one small islet in most 96 x 96 cells, each belonging to one of **five biomes** that come in regions:
  - **Mouldfen**: soft Hollow Mould underfoot, small violet Hollow Shrooms and Spore Tufts (the home island too).
  - **Sporewood**: forests of giant grey-capped mushrooms on pale Fungal Stems.
  - **Gloomcap Forest**: glowing green Gloomcaps, the only real light out in the Hollow.
  - **Bone Barrens**: pale ash plains (their remains arrive in v0.1.24).
  - **Basalt Spires**: crowded columns of basalt rising from the isles.
- Each biome shows its own area title. Parts of the Hollow explored in v0.1.22 keep their old shape.

### Haze, ambience and music
- **Haze**: the fog takes each biome's colour and closes in; spores in the biome's colour drift through the air.
- **Ambience**: a radiative crackle now and then (sparse clicks, sometimes a quick burst over a thin hiss) and the
  Hollow's hum, a low, slowly beating drone with a wavering whistle. Both have subtitles.
- **Music**: six new pieces heard only in the Hollow (Mould & Mist, The Sporewood, Gloomcap Lanterns, Bones of the
  Barrens, Basalt Spires, The Warden Waits), chosen by biome; the Warden gets its own. Scripts can set mood `hollow`.

### Creatures
- **Mould Crawlers** (kind 26: 14 HP, quick, low and many-legged) on the isles, **Spore Drifters** (kind 27:
  floating puffballs that sting) in the air above them. Both drop Mould Spores. Highland creatures no longer spawn
  in the Hollow.

### Blocks, items and recipes
- Hollow Mould, Fungal Stem, Grey Cap, Gloomcap, Hollow Shroom, Spore Tuft and Mould Spores (397..403).
- Mould Spores + Highland Slate -> 2 Hollow Mould; a Gloomcap between two Iron Rods -> a Highland Lantern;
  a Fungal Stem -> 3 Timber Planks.
- Three new Compendium advancements: Light in the Gloom, The Hollow Awakens (walk all five biomes), Mould Remover.

## Alpha v0.1.22: Old Keeps, the Void Gate and the Hollow

### Old Keeps
- **Buried fortresses** between Y -70 and Y -30, one in about three of every four 40 x 40 chunk cells (realms made
  with v0.1.22 or later; generator version 120). Each has a **gate hall** with four pillars and a raised dais, four
  long corridors lit by lanterns, and four wings: a **library** (timber shelving, cobwebs, two chests), a
  **cell block** (cells behind iron grates), **store rooms** (four chests) and a **fountain hall** with a still-running
  basin. Walls are the new **Keep Brick** with mossy and cracked patches.
- **Loot**: three new chest tables (`old_keep_store`, `old_keep_library`, `old_keep_cells`), with a chance of Void
  Eyes, explorer journals, cobalt, rose gold and corundum.
- **Wayfinder** (Void Eye ringed by 4 Cobalt Ingots): hold it to read how far, which way and how deep the nearest
  keep lies; straight above the gate hall it points down.

### The Void Gate
- A ring of twelve **Void Gate frames** round a 3 x 3 obsidian pit. Right-click a frame with a **Void Eye**
  (Wisp Mote + Marshdust + Highland Amethyst) to set it; with all twelve set the pit fills with a starless dark.
  Stand in it for a moment to fall through. Frames take a Corundum Pickaxe to lift; break one and the gate closes.

### The Hollow
- A small, dark dimension (saved in its own `dimensions/the_hollow` regions): a hollowstone island with six
  lamp-topped pillars and its own open gate home, and islets drifting out to 400 blocks. Fall off and the Hollow
  drags you back, at a cost of 3 hearts.
- **The Hollow Warden** (160 HP, hits for 8, leaps at you) rises when you reach the island and stays dead once
  beaten. It drops **Hollow Shards** (4 make a **Hollow Blade**, a tier 6 sword), Void Eyes and Hollowstone.
- Five new Compendium advancements: The Old Keep, An Eye for the Dark, Beyond the Gate, Warden of Nothing, and
  The Hardest Edge (carry a Corundum Pickaxe).

### Fixes and audit
- RBIScript host: one unreadable quest number in a save no longer throws away all the saved script state;
  `game.random_int` accepts its bounds either way round and no longer overflows on huge ranges.
- The showcase tool can photograph other dimensions (`dimension <n>`).

### Ids
- Items 390..396; Smooth Stone (25) states 14..17; creature kind 25; dimension 2; extension tiles 62..66.

## Alpha v0.1.21: the full tool ladder, moving light and fixes

### Tools
- **The Corundum tier**: pickaxe, axe, shovel, hoe and sword (items 383..387), the strongest and longest-lived
  tools. Make one by putting a rose crystal tool, 2 Corundum and a Cobalt Ingot anywhere in the crafting grid.
- **Rose Gold and Rose Crystal Broadswords** (388, 389), so every material has a broadsword.
- Every material now has the full set: Wood, Slate, Iron, Rose Gold, Rose Crystal, Corundum.

### Harvest tiers
- Blocks drop only for a pickaxe good enough for them, and break slowly (30%) with the wrong tool:
  slate, cobblestone, coal and building stone need a wooden pickaxe; deep cobalt, deep amethyst and Marshdust ore
  need slate; rose crystal and corundum need iron; obsidian needs rose crystal. Rose gold is quick but harvests only
  like wood. Dirt, sand, logs and plants still come away by hand.

### Light
- **Moving light**: the eight nearest lights reach the terrain each frame, now including dropped torches, lanterns
  and lamps, Sky Wisps and the Lost Miners' belt lanterns as well as campfires, each with its own reach.
- **Light flicker**: torch and lamp light breathes very slightly (Options > LIGHT FLICKER).

### Fixes
- `/tp` refused nothing: NaN or a place millions of blocks away could break the world view; it now stays inside
  the world. `/give` can no longer make negative or endless stacks, and takes item names (`/give corundum_pickaxe`).

## Alpha v0.1.20: the Highland Compendium, world types and real multiplayer (the last Alpha)

### Highland Compendium (key L)
- 33 advancements in five tabs (Highlands, Depths, Skies, Craft & Build, Battle), earned from what you do: biomes
  you visit, how deep or high you go, what you carry, mine, catch, eat and defeat. Each one pops a toast in the
  top-right corner and is announced to everyone in a shared realm.
- A **bestiary** (every creature, and how many you have defeated) and a **biome almanac** (which of the biomes you
  have walked). Left / Right turns the page. Statistics moved from L to K.
- Kept per player (by profile UUID) inside each realm: `compendium/<uuid>.txt`.
- Scripts: `game.advancements.grant(id)` and `game.advancements.has(id)`.

### World types
- CREATE NEW REALM > WORLD TYPE (or MarshLauncher's preset list, now all available):
  **Highlands** (default), **Superflat** (bedrock, two dirt, grass at Y 63), **Skyblock** (one small island with a
  tree in an empty sky), **Deep Cavern** (start in a lit chamber at Y -400 in the deep strata) and **Amplified
  Crags** (hills, mountains and peaks turned up). A realm keeps its type (world.dat), and co-op guests learn it.

### Mods
- **MODS** on the title screen: every `.rbicrate` in `mods/`, whether it is on, off or failed its checks. Switch
  crates on or off (kept in `mods/disabled.txt`; switched-off crates are not even opened) and RELOAD at once.

### Multiplayer
- **MULTIPLAYER** on the title screen: saved servers (`servers.txt`), realms on your network (hosts open to LAN
  now announce themselves) and direct connect (host, host:port or [IPv6]:port).
- Hold **Tab** for everyone in the realm with their ping.
- `/me`, `/msg <name> <text>` (also `/tell`, `/w`), and join, leave, death and advancement messages for everyone.
- Host commands: `/whitelist on|off|add|remove|list` and `/pardon` beside `/list`, `/kick`, `/ban`, `/tp`.
- A hosted realm's chat is bridged both ways with the chat-mesh channel `#server-<realm>` while chat is on.
- Links that go silent for 30 seconds are dropped; a guest is told and can `/rejoin`. Protocol version 2: a
  mismatch now says to update to the same Marshintine version.
- Fixed: when a host closed a realm, guests got an unreadable message instead of "The host closed the realm".

### Balance
- The Highland Glider wears out after 400 seconds of gliding. Storm Sentinels hit for 6 (was 7).

### Still true
- No villagers spawn. Villager behaviour exists in the code but is switched off (see DEVLOG_v0_1_20.md).

## Alpha v0.1.19: the stratosphere and its storms

### Up high
- **Thin air**: from Y 900 up, jumps are 1.25 times as strong.
- **Cirrus layer** at Y 1100: long, patchy streaks of high cloud that drift with the wind (`MarshintineStratosphere.cirrus`).
- **Sky Citadels**: one ruined citadel in every 36 x 36 chunks, floating between Y 1200 and 1950 on an upturned cone
  of rock: a pale Citadel Brick platform, a broken curtain wall, four towers and a keep of 3 to 5 floors with
  windows, a lantern under every floor, a ladder shaft and a lightning rod on the roof. Only realms made with v0.1.19
  or later get them (generation version 119), so existing realms never change.
- **Citadel guardians**: **Storm Sentinels** (40 HP, heavy blows; in a storm they call lightning down on you; drop a
  Storm Core and Citadel Brick) patrol the platforms and walls, and **Sky Wisps** (8 HP, fast) drift round the rock
  and dart in to sting, more of them in storms (drop Wisp Motes). They spawn by day too, near citadels only.
- The cirrus veil is drawn at Y 1100: soft translucent streaks seen from below, a floor of haze from above.

### Getting about
- **Highland Glider** (3 Heather Wool over 2 Iron Rods): hold it while falling to glide. The fall is capped at
  2.4 blocks a second, there is no fall damage, you are carried the way you look and magma-vent updrafts lift you.
- **Wind Skiff** (Heather Wool over an Iron Rod over 3 Timber Planks): place it on water like a currach. W raises the
  sail and the wind drives it (up to 10 blocks a second running before the wind, slowly beating into it, harder in
  storms), S brakes, A/D steer. The sail swings to the wind. Skiffs are saved with the realm.

### Weather
- **Thunderstorms**: rain can turn into a storm (most often in summer, rarely in winter). Lightning strikes every
  4 to 18 seconds within 100 blocks: a jagged bolt, a flash and rolling or cracking thunder (with subtitles).
  Standing right under a strike hurts.
- **Lightning Rod** (2 Iron Rods over a Cobalt Ingot): a strike within 32 blocks jumps to the rod, which becomes a
  full-strength (15) Marshdust source for 8 ticks.
- **Seasons**: spring, summer, autumn and winter, 7 days each. Winter brings the snow line down 120 blocks, summer
  lifts it. Grass and leaves change colour with the season (fresh in spring, golden in autumn, pale in winter).
  Options > SEASONS turns them off (an endless summer).

### Fixes
- Marshdust and alchemy position keys had 12 bits of height, so circuits below Y -2048 (and pairs 4096 blocks apart)
  shared a key in the taller v0.1.18 world. Keys now carry 13 bits of height (`MarshintineMarshdust.pack`).
- The terrain shader used `packed`, a reserved word in GLSL. NVIDIA accepted it; strict drivers (Mesa, so AMD and
  Intel on Linux) rejected the shader and showed untextured land since v0.1.18. Renamed.
- F1 (hide HUD) toggled a flag that nothing read; it now hides the HUD, crosshair and hand.
- Breaking a currach dropped item id -54 (a byte cast of 202) instead of the currach.
- Networking audit: one malformed LAN broadcast no longer stops server discovery for the session; LAN peers, the
  discovered-server list and legacy block edits are bounded; co-op state frames are size-checked; a guest now
  disconnects cleanly (with a message) on a malformed host message instead of hanging.

### Ids
- Items 377 Highland Glider, 378 Wind Skiff, 379 Lightning Rod, 380 Storm Core, 381 Citadel Brick, 382 Wisp Mote.
  Smooth Stone (25) states 12 (lightning rod) and 13 (citadel brick). Creature kinds 23 (Storm Sentinel) and
  24 (Sky Wisp).

## Alpha v0.1.18: the deep, coloured light, six biomes and a new region format

- **Coloured (RGB) block light**: every light has a colour. Rose torches, campfires and kilns are warm; magma burns
  red-orange; rose crystal and crystal lamps glow pink; marshdust is blue; glowing lichen and toadstools are green;
  lanterns are gold; corundum is violet. Faces take the colour of the strongest light reaching them, and a held light
  takes its block's colour too. Highland Magma now gives light (level 10), so the lava lakes of the deep glow.
- **Smooth lighting: OFF / CLASSIC / ENHANCED** (Options > Video). Enhanced ambient occlusion has deeper corners.
- **Lighting quality: LOW / MEDIUM / HIGH**. Low keeps the old single warm block light, Medium adds the colours, High
  also turns the faces that look away from the sun into soft shade by day (directional sun shading, not shadow maps).
- **Six new biomes** (in realms made with v0.1.18 or later, so older worlds never grow seams):
  - **Alpine Cloud-Peaks**: cold high ground with snow and calcite crags, and Sky Cloud wisps clinging to the summits.
  - **Crimson & Gold Autumn Highlands**: rolling woods whose leaves turn crimson or gold.
  - **Petrified Sea-Arch Coast**: pale calcite and granite cliffs, sea stacks and great natural arches in the shallows.
  - **Luminous Moss Grotto**: deep moss, glowing lichen and toadstools, and mossy sinkholes.
  - **Obsidian Ashlands**: grey ash plains, obsidian spires and open magma vents.
  - **Skyward Archipelago**: meadows under a sky full of small floating islets.
- **Getting up and down** (new items 371..376):
  - **Rope Coil** (3 Heather Wool in a column makes 2): right-click the side of a ledge to hang 24 blocks of climbable
    rope; right-click the rope with an empty hand to coil it back up.
  - **Grappling Hook** (Iron Rod over a Cobalt Ingot over a Rope Coil): cast up to 32 blocks and be hauled to the rock.
  - **Waystone Lift** (2 Rose Crystal over 2 Highland Slate makes 2): stand on one and right-click it to ride to the
    next lift stone straight above, or sneak to go down, up to 512 blocks.
  - **Thermal updrafts**: the air above open magma rises; stand over a vent and it lifts you (sneak to drop through).
  - **Depth-Slice Map** (a Parchment Map beside a Highland Amethyst): hold it to see the single layer of rock you stand
    in, 64 blocks across; sneak and scroll to look higher or lower.
  - **Obsidian** and **Highland Ash** blocks from the Ashlands.
- The FPS box was drawn twice (one darker box over another); it is drawn once now.
- **Audit fixes** (after release): an edit deep underground made before that layer had streamed in (on a dedicated
  server, a co-op host, by a script or a falling block) used to create a section of air holding just that one block,
  which clients then kept as a hole; the deep section is now generated first. FreeBSD is recognised as its own system
  (LWJGL ships FreeBSD natives), so MarshLauncher picks the right libraries there.
- **Downloads**: every release is now built by GitHub Actions for Windows, macOS (Apple silicon and Intel), Linux
  (x86_64 and aarch64) and FreeBSD; MarshLauncher's new **Releases** tab lists them.

- **Crafting book**: in Survival, shift-clicking an item in the book shows its recipe instead of handing you 16 of
  it. Only Creative can take items from the book.
- **A much deeper world**: the world now runs from a bedrock floor at Y -2300 up to Y 2043 (272 sections of 16).
  The land you know is unchanged; below the old floor at -100 lie the deep strata:
  - **Tier I, the Undercroft** (-100 to -700): Highland Slate with granite bodies, narrow winding tunnels and
    aquifers: caves flooded below a water table that rises and falls from place to place.
  - **Tier II, the Basalt Deeps** (-700 to -1400): basalt and slate, wide open caverns, richer cobalt and amethyst.
  - **Tier III, the Ember Abyss** (-1400 to -2300): basalt shot through with magma veins, huge lava caverns floored
    with glowing magma lakes, and rose crystal.
  - **Void fog**: below -1900 the view fades into a dark violet murk that closes to about 10 blocks at the floor.
    Options > Video > VOID FOG turns it off.
- **Vertical streaming**: the deep is generated 16 blocks at a time as you go down (your own column at once, the
  rest a few sections a frame) and let go again when you climb away, unless you changed it. At the surface it
  costs nothing.
- **New region format, `.rbiregionxlav`**: sections are stored with a block palette (a few bits per block),
  addressed by absolute Y, checked with a CRC32 and written to a temporary file that is flushed and then moved into
  place, so a crash can never leave half a region. Room for dynamic block ids.
  - **Your worlds migrate by themselves**: an older `.rbiregionsxla` region is read once and the next save writes the
    new file beside it; the old file is never changed or deleted. The old bedrock floor at -100 becomes Highland
    Slate, so the deep opens up under existing worlds too.
  - Untouched deep rock is not saved (it regenerates exactly); anything you dig or build down there is.
- **Font**: the capital A is full height again, so the title reads MARSHINTINE.

## Alpha v0.1.17: particles, infinite ids and a title panorama

- **Particle engine**: one pooled, batched system for small effects. It keeps up to 6,144 particles in fixed arrays,
  so nothing new is created while it runs, and the oldest particle gives way when the pool is full. All particles are
  drawn in two calls per frame (soft, then glowing).
  - Effects:
    - runes drifting to enchanting altars, wisps curling round Misty Veil portals and glints on crystal clusters;
    - embers and smoke from campfires and kilns, and sparks from torches;
    - debris in the block's own colour when it breaks, and splashes when you wade or swim;
    - raindrops that end where they land, and snowflakes.
  - The Particles setting thins every one of them the same way (All, Decreased about half, Minimal about a sixth).
    The new Ambient Particles option switches off the torch, kiln, altar and crystal ones.
  - Scripts: `game.particles.spawn(type, x, y, z, vx, vy, vz, color, scale, lifetime)`. The new
    `scripts/marshintine_particles.rbis` lets a broken crystal cluster burst into rose sparkles.
- **Infinite item ids**: every item has a namespaced name (`marshintine:<key>`).
  - **Dynamic items**: mods and data files add items by name (`game.item({ key: "mymod:thing", ... })`) and get ids from
    1024 up, with no ceiling.
  - **Per-realm palette**: each realm keeps an `id_palette.dat`, so a realm's items keep their meaning when ids move.
    Opening it renumbers inventories, chests, the Coffer, display blocks, campfires and ground items.
  - **Missing mods**: an item from a mod that's gone stays as a MISSING item and turns back into the real one when the
    mod returns.
  - **Icons**: dynamic items get icons on pages that are added as needed: the mod's own art, or a generated gem.
  - See IDS.md.
- **Playtest follow-up**:
  - Basalt Causeway is now a dense field of packed hexagonal columns about three blocks across. Neighbouring columns
    step by a block or two, rising from just under the waterline out at sea to a few blocks above it inland, with
    only the odd sunken gap. The old biome left thin, scattered pillars.
  - Under water: the blue screen overlay was being drawn twice (once over the FPS box too). It is now a single soft
    wash that is light and sea-green near the surface and darker deeper down, with a gentle vignette. The fog near
    the surface is greener and reaches a little further.
  - Kelp has a stalk running the full height of each block, so stacked kelp reads as one frond, not floating clumps.
  - Highland Gravel is repainted (in memory; the atlas file is untouched) as rounded river pebbles in mixed greys,
    slate-blues and warm browns.
- **Title screen**: a slowly turning panorama of a real world sits behind the menu. It shows the land round the
  spawn of the first realm in your list (or a showcase spot by the sea), built by the game's own terrain generator
  (13 x 13 chunks, under a second, nothing saved) and drawn with the real block textures under a golden-hour sky.
  A painted glen is the fallback. A yellow splash line pulses under the title.
- **Subtitles work**: their text was drawn with a texture still bound, which hid it. All menu text is now drawn
  untextured. Creatures, machines and crystals now give their position, so their lines get left/right arrows.
  Subtitles also show on the pause menu.
- **More options**:
  - Menu Panorama and Panorama Speed;
  - Ambient Particles;
  - Show Coordinates (XYZ and facing);
  - Subtitle Size and Subtitle Background.
- **Bug sweep**:
  - co-op chunk messages with impossible sizes, bad section numbers or short sections are refused, not crashed on;
  - guests can't make the host generate chunks far from them, edit outside the world, or send NaN positions;
  - items lying on the ground are now saved with the realm (they used to vanish on quit);
  - the pause menu's OPEN TO LAN button works, and clicking between buttons no longer quits to the title without
    the full save;
  - breaking a block no longer runs the sound analysis twice.
  - XrayTest still finds no seams.
- **Tests**: V0117InfiniteIdsAndParticlesTest (12,000 dynamic ids, remapping 12,000 slots between sessions, palette
  CRC, icon pages, the particle pool, batching, thinning and effects, the script hook, the panorama, subtitles,
  options and the sweep).

## MarshLauncher overhaul, P2P IRC chat and the dedicated server (after Alpha v0.1.16)

- **PLAY without Gradle**: the launcher starts the game with `java` itself. From a source checkout it compiles the game
  into `build/marshlauncher/classes` with `--release 21` whenever a source file is newer (any JDK 21-25), then runs
  it with `src/main/resources`, `libs/*.jar` and the LWJGL jars from `lib/`, `libs/` or the Gradle cache. This fixes
  "Unsupported class file major version 69" on Java 25. macOS still gets `-XstartOnFirstThread`.
- **PLAY checks only this computer's natives**: natives-windows on Windows, natives-linux on Linux, natives-macos on
  macOS (and -arm64 on ARM). A Windows machine is no longer held back by missing Linux natives; other systems' natives
  are only checked for cross-platform packaging.
- **A new launcher window**: dark plum and rose, 15 pt text and 22 pt headings, HiDPI-scaled. FlatLaf is used when it is
  present, with the same look drawn by hand without it. The sidebar has a profile card (Username#TAG, Discord badge)
  and a profile switcher.
  - **Play**: the patch notes and the newest `DEVLOG_v*.md`, read from the game folder.
  - **Profile**: Ed25519 UUID, Copy Friend Code, friend card, display-name editor (the UUID, tag and friend code stay;
    the crate is re-signed), 1-click Discord link (OAuth2 + PKCE on localhost:48291-48293) and `.rbicrate` backups.
  - **Friends** and **IRC Chat** (see below).
  - **Mods & Presets**: switch `mods/*.rbicrate` on and off (switched-off ones are renamed `.disabled` and are not
    loaded). Each mod's hashes and Ed25519 signature are checked. You can trust a mod's signer, and choose the seed and
    world preset (the presets other than the default arrive with v0.1.20).
  - **Server**, **Updates** and **Log**.
  - The first launch is now one welcome dialog. Discord Rich Presence is kept.
- **Dedicated server** (`--server`, or the launcher's Launch Server button): a headless realm with no window, hosted on
  the co-op port for your friends (or everyone as visitors with `--open`).
  - Saving: every five minutes and on stop, in the same format as single player.
  - Web panel at `https://localhost:25580`: a self-signed certificate made once with keytool, this computer only
    unless `--panel-public`, an admin token, an HttpOnly cookie and a token header on every action. It shows the
    realm, the players, the time, the weather and the log, and runs say, kick, ban, open, time, save and stop.
  - The same commands work from the console.
  - Creatures are not simulated on the server yet.
- **IRC chat**: the signed peer-to-peer mesh is now in the launcher (an IRC Chat tab under Friends) as well as in the
  game. In the game it opens from the title screen, from the pause menu or with F6.
  - Channels: `#global`, `#friends-only` (encrypted for each pinned friend) and `#seeds-and-builds`. Lines from older
    games on `#highlands` and `#friends` land in the new channels.
  - Every frame is signed with your profile's key, and forged ones are dropped.
  - Linked Discord names show as a badge.
  - Chips: `[Seed: ...]` (click to copy, or to set PLAY's seed in the launcher) and `[Friend Card: ...]` (click to add).
  - Commands: `/me /msg /join /who /block /unblock /seed /card`.
  - Safety: 1-click Block (kept in `blocked.rbis`) and a word-filter toggle.
  - Mesh limits: no frame may claim a TTL above 6, and each sender is limited to 3 lines a second.
  - Three modes: Offline, Friends-Only P2P and Public P2P Mesh. The launcher steps aside while the game is open.
  - `scripts/marshintine_irc.rbis` answers `!help` in #seeds-and-builds with `game.irc.send`.
- **Mod authors**: `LauncherContent sign-mod MOD.rbicrate KEYDIR` signs a mod; players see the key's fingerprint.
- **Building the launcher**: Gradle 9.1 (it runs on Java 25) with `--release 21`, or `run-launcher.ps1` / `run-launcher.sh`,
  which build `build/libs/marshlauncher.jar` with the JDK alone if it is missing.
- **Tests**: LauncherOverhaulTest (new); V018Test now expects `java`, not `gradlew`, from a source checkout.

## Alpha v0.1.16: the piano soundtrack

- **Eight original pieces**, written and played by the game itself (no recordings, no samples, no borrowed tunes):
  Dawn Over the Loch, Heather & Stone, Highland Drift, Above the Cloud Deck, Starlight & Aurora, Lanterns in the Deep,
  Forges of the Ancients and Silver Veil. Each is a hand-written plan (key, mode, tempo, chord progression per section and
  a motif) that the game turns into a slow, spacious piano piece: broken chords under a sparse melody, plenty of rests.
- **Three new instruments**: a warm felt piano (inharmonic partials, two-stage decay, beating unison strings, a soft felt
  attack, a dull hammer knock and a gentle damper), a celesta and a soft pad, in stereo through a hall reverb, with the top
  end kept warm (partials fade above 3.5 kHz).
- **The music director**: one piece, then 45 to 120 seconds of silence, then the next, chosen for where you are and what
  the world is doing: the Misty Veil, deep underground, caves, high peaks, clear nights, dawn by water, moors, woods and
  rain each have their piece. The last piece is never repeated straight away. Changing dimension cross-fades the playing
  piece into the right one over 4 seconds (equal power). Music ducks to a quarter under a boss fight and almost away
  under a jukebox you can hear.
- **One mixer** for all music: every voice glides to its new volume (no clicks) and a soft limiter keeps the output
  strictly inside [-1, 1]. Master and Music volume sliders apply as before.
- **The jukebox in 3D**: heard from the side it stands on, fading with distance and dulled (quieter and darker) through
  each wall between you.
- **Six new music discs** (items 365..370): Dwarven Echoes (Dwarven treasuries), Peat & Rain (sunken barrels), Currach
  Waltz (sea temples), Glassmaker's Lullaby (geodes), Baa in the Heather (village cellars), Northern Lights (sky islands).
- **RBIScript**: `game.music.play(track_id)`, `game.music.setMood(mood)` (also `set_mood`), `game.music.now_playing()`
  and the `:music_track_start` event; `scripts/marshintine_audio.rbis` plays Dawn Over the Loch after a boss falls and
  night music on the Fungal Isles. The validator knows the track ids.
- Tests: V0116MusicAndAudioTest (every piece rendered and checked, click-free notes, limiter, ducking, cross-fade,
  silences, choices, jukebox position and walls, scripts).

## Alpha v0.1.15: abandoned Highland villages

Nobody lives here any more. Villages generate in realms created with v0.1.15 or later (generation version 115); older
realms keep their land as it was.

- **Where**: one can stand in each 22 x 22 chunk grid cell, when the cell's chosen centre is Sleepy Valley, Heather &
  Gorse Moorland, Silver Birch Glade or Snowy Woodland on level, dry ground.
- **What**: a town square with a cold campfire ring, a well and lantern posts; gravel lanes out to the four quarters with
  signposts at their ends; 4 to 12 cottages along the lanes, timber-framed with walls of planks (timber or silver birch)
  or cobble and pitched roofs of golden thatch, mossy slate or dark slate depending on the land; fenced pens and
  overgrown barley plots behind them; a rotting dock wherever a lane runs into water.
- **Ruin**: roof tiles and wall blocks fallen in, floorboards rotted through, moss on the walls, ferns through the floor,
  cobwebs in the rafters. Chests and barrels of what was left behind (new `abandoned_village_chest` table).
- **One cellar** per village under a cottage floor, where a Drovi has moved in beside the best chest
  (`village_cellar_chest`).
- Villages are planned from their grid cell alone and painted chunk by chunk, so they are always whole; they save in
  the region files and reach co-op guests like any other blocks.
- No villagers or traders spawn. Their AI code stays in the project, switched off.
- Tests: V0115AbandonedVillageTest (placement, seamlessness, ruin, cellar guard, X-ray, saves, co-op, no villagers).

## Alpha v0.1.14: spline terrain, five new biomes, Abandoned Dwarven Cities and Crystal Geodes

Realms created before v0.1.14 keep their old terrain generator (a new `GENV` tag in world.dat records which one a realm
uses), so unexplored land still joins their saved chunks without seams. Everything below generates in new realms.

- **Terrain**: three splines shape the land: continentalness (beach flats at the coast, rising gently inland), erosion
  (where mountains may rise) and a folded peaks-and-valleys field. Foothills break into terraces in patches; valleys never
  sink below the sea. Rivers run on to the sea and widen into estuaries. Biome heights still blend over a 56-block
  footprint, so no border forms a cliff.
- **Five biomes**: Basalt Causeway (stepped hexagonal basalt columns, sea stacks offshore, seals), Heather & Gorse
  Moorland (peaty uplands, gorse and thistles, granite tors), Silver Birch Glade (white birches with golden crowns, golden
  leaf litter, bluebells, red deer and Baas), Thermal Sulfur Springs (steaming pools over clay and sulfur, magma vents,
  vapour) and Deep Kelp Forest (temperate sea floors down to Y 30..45, kelp to the surface, fish, sunken loot barrels).
- **Details everywhere**: fallen mossy logs, cattails along still water, boulder outcrops, wildflower patches and
  wind-sculpted snow drifts. Logs now lie along the face they are placed on.
- **Abandoned Dwarven Cities**: one per 32 x 32 chunk cell, floor between Y -85 and -35. The Grand Forge Hall (pillars,
  Rose Kilns, Runestone Altars, chandeliers, lit Marshdust lamp circuits), two-level residential galleries, a flooded
  aqueduct with a bridge and the Treasury Vault behind a heavy slate door. Gaunt Miners, Pale Miners, PaleSkeers and
  Skeleton Swordsmen guard it. The keeper's chest always holds a Treasury Key; three Dwarven journals map the vault.
- **Crystal & Corundum Geodes**: Y -85 to 25, 10..18 blocks across: basalt shell, calcite rind, rose crystal lining with
  budding rose crystal and budding corundum, and rose crystal, corundum and marshdust clusters inside. Budding blocks
  keep growing buds near the player, and the crystals chime.
- **Texture audit**: every obtainable item now has its own inventory picture (Sky Cloud, Gravisand, Slate Megalith,
  Timber Ladder, the fence variant and the Miner's Lantern Helm had borrowed another item's). Slabs, walls and troughs
  show their own shapes in the inventory. All art is drawn in memory; the atlas PNGs are untouched.
- **Items 349..364**: Basalt, Granite, Calcite, Dark Slate Bricks, Budding Rose Crystal, Budding Corundum, Rose Crystal
  and Marshdust Clusters, Gorse, Bluebells, Thistle, Golden Leaf Litter, Silver Birch Log, Dwarven Mattock, Dwarven War
  Axe and Treasury Key.
- Quests: Geode Prospector (12 crystal clusters below Y 25) and Dwarven Mason (build with 32 Dark Slate Bricks).
- Sea temples in new realms are never buried in a sloping sea floor.
- Tests: V0114TextureAndWorldgenTest (texture audit, biomes, seamless cities and geodes, X-ray, growth, legacy realms).
  Three older checks were adjusted for the new terrain: WorldgenTest counts crag ledges joined to a cliff as anchored,
  V014Test skips cave mouths when checking tundra ground, and Test5 rounds the wolfhound's standing height.

## Alpha v0.1.13: Highland architecture, display blocks and storage

Every block id was already taken, so each new block is a state of an existing block with a matching shape, and each
has its own item (324..348). New faces and icons are painted at start-up into an in-memory extension of the atlases
(rows 16..31; the hand-made PNG files are never rewritten), so items can now go up to id 584.

- **Pitched roofs** in Dark Slate, Mossy Slate and Golden Barley Thatch: true 45 degree slopes that join by themselves
  into outer (hip) and inner (valley) corners and draw a ridge cap where two slopes meet back to back. You can stand on
  the low half and walk up them like stairs.
- **Carved stonework and ironwork**: Chiseled Runic Slate (with a faintly glowing rune), Fluted Stone Pillars that form
  a moulded base, fluted shaft and capital as you stack them, Stone Battlements, and wrought-iron Chandeliers (hang from
  a ceiling) and Wall Sconces (on the clicked wall), both lit like a lantern.
- **Stained glass**: Stained Rose Glass and auto-joining Stained Glass Panes in Heather Purple, Berry Red, Sulfur Yellow,
  Sea Cyan and Peat Amber (new Peat Amber Dye from Peat). Leaded see-through glass drawn in the translucent pass;
  sunlight falling through a stained glass roof colours the floor beneath it. All glass panes and Iron Grates now
  join their neighbours.
- **Item Frames** (sticks round Coo Leather) on walls, floors or ceilings show any item and turn 45 degrees per click;
  Parchment Maps in frames side by side join into one wall mural of the land around it. **Weapon Racks** hold two
  Broadswords, Sea Harpoons or Pickaxes. **Armor Stands** wear Leather, Cobalt/Slate, Rose, Wool, Corundum or the
  Miner's Lantern Helm and take four poses (sneak-right-click). What they hold is saved in world.dat (DISP tag).
- **Storage**: Wooden Barrels and Large Crates (27 slots, open with a block on top); the **Veil Coffer** (8 Smooth Stone
  round a Skeer Shard): every coffer opens the same personal 27-slot store, saved with the player (player.dat VCOF),
  each co-op player their own. **Sort** (groups by id, merges partial stacks, keeps tags) and **Stack** (quick-stack
  the main inventory into nearby containers that already hold those items) buttons in the inventory and container
  screens; shift-click now also takes items back out of the Rose Kiln. (Hoppers and minecart chests already used the
  chest screen's shift-click; alchemy has no brewing screen to shift-click into.)
- **Co-op**: a new shared-record message carries container contents, frames, racks and armor stands both ways (visitors
  may look, not change); roofs, panes and glass travel as block states.
- Quests "A Roof Over Your Head" and "Castellan"; block events now report `state` and `item_key`; new items in the
  ruined shrine and sea temple chests.

## Visual polish (after v0.1.12, from the GPU playtest)

- **Weather**: snow falls only in the cold biomes (Snowy Tundra, Snowy Woodland, Snowy Shore, Glacial Peaks, Frozen
  River, Frozen and Deep Frozen Sea) or from Y 140 up; everywhere else the same front is rain, also after
  `/weather snow`. Snowfall lays thin snow carpets (2/16 per layer, up to 8/16; a passable state of block 230) on
  grass, soil, slate and leaves, never full cubes or sea-ice sheets, and they melt a layer at a time once the weather
  clears above freezing. Old weather cubes and ice sheets left by earlier versions clear themselves.
- **Icebergs**: a berg's existence is decided at its own centre from the smooth ocean temperature, so bergs that cross
  a sea-biome edge (or a chunk border) are generated whole.
- **Peat Bog**: about half of every bog is now winding, interlinked channels and pools (water surface Y 64, 1..3
  deep), with mossy peat hummocks (Y 64..66) between them, clay and peat banks with reeds, lily pads on the water,
  vine-draped bog trees standing in the shallows, and darker olive water and foliage. Bogs stay flat right to the coast.
- **Enchanting tables / Runestone Altars**: an open book floats 0.65 above each one, bobbing, turning to face the
  nearest player within 8 blocks and opening (and turning a page) as they come close.
- **Cake**: a crown of berries on the half-height, 1/16-inset cake (it already shrank 14/16 to 2/16 over 7 bites).
- **Highland Bed**: both halves remember the bed's direction, so mining one breaks exactly its partner (never the bed
  beside it); a wool pillow at the head; beds let you sleep only from late dusk to before dawn, and sleeping fades and
  eases the clock forward to sunrise (and clears the weather).
- **Iron Grates**: now thin 2/16 bars that join each other, fences, gates, walls and solid blocks (fences join grates
  too); collision follows the bars, and a broken grate leaves nothing behind.
- **Daylight/Night Sensor**: a low 6/16 slab, a slate base and rim framing a crystal pane, warm amber by day and cool
  indigo in night mode.
- **Names**: block 241 is the STONE PRESSURE PLATE; hover names of items above 255 no longer show the block 256 lower.
- **Biome titles**: bright cream text with a dark drop shadow on a soft translucent dark-purple panel.
- **Structure loot**: unopened structure chests are saved with the world (trailing PLOT tag in world.dat), so chests
  in saved chunks keep their loot; loot is keyed and seeded by each chest's own coordinates; a broken chest spills its
  load (rolling unopened loot first) instead of keeping a hidden inventory.
- **Open to LAN** reports the real port (or why it could not open), and chat lines from network threads can no longer
  crash the game. **Seats**: riders in a currach or minecart sit 0.48 lower with bent knees (the camera too).
  **Swimming** plays a soft synthesized swoosh with bubbles, and paddling in the shallows splashes, instead of a
  gritty crunch. **Deep water** grows murkier and darker with depth, from about 30 blocks of view near the surface to
  about 7 blocks 60 down.
- **Fix**: runestone blocks, alchemy cauldrons, Cairn Lifts and Stew Pots (items 294, 295, 317, 318) can be placed
  again.

## Alpha v0.1.12

Water, mist, light, music and a game that more people can play.

- **Fancy water** (Options > Video > Water, Bloom, Haar): a new water shader with a slowly flowing surface, wave
  normals, a Fresnel reflection of the sky (clear looking down, mirror-like at a low angle) and a warm sun glint.
  **Fast** keeps the old water. If the graphics card can't build the shader the game quietly uses Fast.
- **Sea haar**: on about one morning in three (the same for everyone in a realm) a cold grey sea mist rolls over low
  ground at dawn, thickest just after sunrise and burning off by late morning; rain thickens it and makes it linger,
  and it thins as you climb (gone above Y 120). It pulls the fog in and greys it. The Misty Veil keeps its own haar;
  the Veil's thicker fog now also reaches the terrain shader (before, terrain ignored it).
- **Bloom**: the world is drawn off-screen, its brightest parts are blurred at quarter size and added back as a soft
  glow (sun on water, lava, glow dust, fireworks). It switches itself off on cards without framebuffer objects.
- **View bobbing** and **held-item sway**: the camera rocks gently with each step, and the item in your hand trails a
  little behind fast turns. Both can be switched off.
- **Composed music**: the game writes and plays its own music, note by note, with small built-in instruments (a
  plucked clarsach, tin whistle, fiddle, soft pad, drone and hand bells) and a little room reverb. No recordings or
  samples. Every few minutes while you explore a new piece plays, in the mood of the moment: bright airs by day,
  slow haar music at night, drones and bells underground, an eerie pad in the Misty Veil.
- **Music discs** (items 313-316) for the **Highland Jukebox**: *Heather on the Brae* (a Dorian air),
  *Haar over Loch Brannoch* (a slow night tune), *The Clachan Reel* (a fiddle reel over a drone) and *Song of the
  Standing Stones* (bells and drones). Found in dungeon, complex, mineshaft-cart and spider-gallery chests.
  Right-click a jukebox with one to play it (the tune fades with distance), again to take it out; a broken
  jukebox drops its disc, which is kept in the block's state and saved with the realm.
- **Gamepads**: any controller GLFW recognises (Xbox, PlayStation, Switch Pro and more), plugged in at any time.
  Left stick walk, right stick look, A jump, B sneak, RT break/attack, LT use/place, LB/RB hotbar, Y inventory, L3
  sprint, R3 third person, Start pause, Back chat, D-pad down drop, D-pad up social. In menus the stick moves the
  pointer, A clicks, X right-clicks and B goes back. Look speed is adjustable.
- **Subtitles** (Options > Accessibility): creature calls, splashes, rain, machines, blocks, cave rumbles and music
  appear as short lines in the corner, refreshed instead of repeated.
- **Colour vision** (Options > Accessibility): deuteranopia, protanopia or tritanopia. A screen filter shifts colours
  that are hard to tell apart into ones that aren't (greys are untouched), and colour-only information is also put
  into words: Marshdust power ("POWER 7"), torches, repeaters, lamps, powered and detector rails, which disc a
  jukebox holds, and a "POISONED" tag beside the hearts.
- **UI scale** button: 75 %, 100 %, 125 %, 150 % or 200 %, on top of the automatic HiDPI handling from v0.1.10.
- Every new setting is saved in `options.properties` (`fx.*`, `access.*`, `gamepad.*`, `uiScale`).
- Ids: items 313-316 are the discs. No block ids were used.
- Tests: `bench/V0112Test.java` (65 checks: options round trip, haar timing/height/rain/determinism, bobbing and
  sway, the shaders' sources, the colour filter keeping greys, four distinct discs that render loud but never clip,
  that the Clachan Reel stays in key, new ambient music each time, distance fading, discs in chests, gamepad dead
  zones, subtitle sides and expiry, and the colour-vision words).

### [[Baa Added Ideas]]

Original Marshintine features whose *ideas* came from eight mods the player admires (a roguelike-dungeon mod, a
farming-and-cooking mod, an elevator mod, an engineering mod, a pack of structure and travel-title mods, a dense-ore
mod, a loot-integration mod and a realistic-snow mod). They were read for ideas only: no code, models, textures,
sounds, names or recipes were taken; everything is written for Marshintine (`MarshintineBaa`).

- **Wayfarer Titles** (from: area titles when travelling): a large fading title names the biome, the Misty Veil or the
  Deep Complex floor you've just entered, with a line of local colour ("Misty Lochs - still water, and something
  under it"). It waits a moment so walking along a border doesn't flicker. Options > Video > Water, Bloom, Haar >
  Area Titles.
- **Cairn Lift** (from: elevator blocks; item 317, block 255 state 3): stack lifts in a column; stand on one and jump to
  rise to the next lift above (up to 64 blocks, it needs two free blocks over it), sneak to sink to the one below.
  Craft: a Slate Megalith in 7 Slate over Marshdust -> 2.
- **Highland Stew Pot** (from: a cooking pot; item 318, block 255 state 4) and four meals: **Cullen Skink** (Loch
  Trout, Tiny Potato, Milk), **Stovies** (Raw Beef, Tiny Potato, Brown Toadstool), **Scotch Broth** (Raw Mutton,
  Barley, Tiny Potato) and **Cranachan** (Sweet Roseberries, Milk, Barley), items 319-322, filling 8-10. Set the pot
  over a campfire or magma, hold one ingredient and right-click: if you carry the rest it simmers for eight seconds
  (pausing if the fire goes out) and the meal pops out. Milk gives its bucket back. Craft: Cobalt Ingots in a bowl
  with a Stick handle.
- **Rich Veins** (from: denser ores): about one ore block in nine (coal, deep cobalt, deep amethyst, Marshdust) is a
  rich vein that yields three times as much. It's fixed by the realm seed and position (no new blocks or saved data),
  and the crosshair says "RICH VEIN (TRIPLE YIELD)".
- **Wind Vane** (from: wind power for machines; item 323, sensor kind 3): Marshdust power from the wind, stronger the
  higher it stands (from about 2 at sea level to 10 up high), plus 3 in rain and 2 in snow, with gusts; 0-15.
  Craft: a Plank over a Stick over Slate, Marshdust and Slate.
- **Loot Injection** (from: adding loot to other mods' chests): `game.loot_inject("marshintine:slate_dungeon_chest",
  entries: [...], bonus_rolls: 1)` in any data file or `.rbicrate` mod adds entries (and optional extra rolls) to a
  table without replacing it, whatever order files load in; a table that doesn't exist is reported.
- **Snow Drifts and Frost** (from: snow that behaves like weather): while it snows, drift snow settles on open grass,
  soil, slate and treetops near you and still loch water skins over with ice; when the snow stops it thaws again.
  Weather-made snow and ice carry a state flag, so nothing you placed ever melts. Options > ... > Snow Drifts.
- **The Deep Complex, named** (from: multi-floor roguelike dungeons, which v0.1.7 already brought in its own form):
  each of the five floors announces itself and its theme through the Wayfarer Titles.
- **Fix found on the way**: breaking a Runestone Block or an Alchemy Cauldron (v0.1.9) gave back a Slate Megalith;
  every standing-stone state now returns its own item.
- Ids: items 317-323. Free item ids left: 324-328 (the last spare icon cells). No block ids were used.
- Tests: `bench/BaaTest.java` (50 checks) and the gate's `bench/GateAudit.java`.

## Alpha v0.1.11

Installers for every OS, and updates you host yourself.

- **Packaging** (`packaging/`, see its README): `package.ps1` on Windows makes an app folder, a `.zip`, an `.exe`
  and an `.msi` (the installers need WiX 3; per-user install, Start-menu entry, desktop shortcut, a fixed upgrade
  id so new MSIs replace old ones). `package.sh` on Linux makes a `.tar.gz`, a `.deb` (dpkg-deb + fakeroot) and an
  AppImage (appimagetool; otherwise the AppDir is left ready); on macOS it makes `Marshintine.app` and a `.dmg`.
  Every package carries its own trimmed Java 21 (jlink, about 60 MB in all), so players install nothing else.
- **MarshLauncher is the entry point** of every package; the game sits next to it in `game/` and is started through
  the crash-reporting safe launcher (with `-XstartOnFirstThread` on macOS). The launcher finds the game in a
  packaged app, a game folder or a source checkout.
- **macOS `Info.plist`**: `NSHighResolutionCapable`, `NSSupportsAutomaticGraphicsSwitching`, the games category,
  macOS 11 minimum and the real version in `CFBundleShortVersionString`. Not code-signed (see the README).
- **Original app icon**: a standing stone with a glowing rune under a heather-dusk sky (PNG, ICO, ICNS).
- **Gradle**: `stageGame` lays out the game half of a package (jar as `lib/marshintine.jar`, libraries, data,
  scripts, structures, mods, textures, skins, `version.txt`); MarshLauncher has `stageLauncher`.
- **Self-hosted updates** (MarshLauncher's new **Updates** tab): set an `https://` address (any static web folder
  you control) and a channel in `launcher_config.rbis`; the launcher reads `<address>/<channel>.rbis`, offers a
  newer version, downloads the `.rbicrate`, checks its SHA-256, then installs it. **Install patch file...** applies a
  patch you were given. **Roll back last update** undoes the last one.
- **Patches are signed**: Ed25519 over the crate's `rbi-crate.json`, which holds a SHA-256 for every file, checked
  against the `trusted_key` in `launcher_config.rbis`. Unsigned or foreign patches are refused (an unsigned local
  patch only after a clear warning). Paths can't leave the game folder; worlds, saves, options, profiles and the
  hand-made texture atlases can never be written or deleted by a patch.
- **Safe installs**: every file that will be replaced or removed is copied to
  `backups/updates/<time>_<from>_to_<to>/` in the data folder first; files are written under a temporary name and
  moved into place; if anything fails the backup goes straight back. History is in `updates/history.log`.
  Read-only installs (the .deb's `/opt`, an all-users Program Files) say so and ask for the new package instead.
- **Publishing tools**: `MarshintineUpdater keygen`, `pack` (optionally only files changed `--since` an older game
  folder, plus `--delete`) and `manifest`, from the launcher jar.
- Tests: `bench/V0111Test.java` (45 checks, including an end-to-end update from a local web server, tampered,
  foreign and unsigned patches, path escapes, an install that fails half-way, and rollback). The Linux packaging
  script was run for real here (jlink + jpackage app image + tar.gz + AppDir).

## Alpha v0.1.10

Marshintine runs the same way on Windows, macOS and Linux.

- **Per-OS data folder**: worlds, the realm list, options, screenshots and guest profiles now live in
  `%APPDATA%\Marshintine` (Windows), `~/Library/Application Support/Marshintine` (macOS) or
  `$XDG_DATA_HOME/Marshintine`, else `~/.local/share/Marshintine` (Linux). `MARSHINTINE_HOME` overrides it.
  Game data, scripts, structures and mods stay next to the program.
- **Portable mode**: start with `--portable`, or put a `portable.txt` next to the program, and everything stays in
  the program folder (for a USB stick).
- **Your old worlds are safe**: a program folder that already has worlds from before v0.1.10 keeps being used as it
  was, so nothing disappears after the update. Start once with `--migrate-data` to copy them to the OS folder:
  nothing is moved or deleted, nothing that already exists there is overwritten, and a `data_moved.txt` note is left
  behind. Delete the old copies yourself when you are happy.
- **Logs**: still `Desktop/marshilogs` when there is a Desktop folder, otherwise the data folder's `logs`.
- **HiDPI**: menus and HUD are laid out in UI units (screen points), while the 3D view fills every framebuffer pixel.
  Clicks now land on the right buttons on Retina Macs, Windows displays scaled 125-200 % and Wayland HiDPI outputs
  (before, menus were drawn at framebuffer size but clicked at window size). New `uiScale` option (0.5-3) in
  `options.properties`; it gets a slider in v0.1.12.
- **Builds for every OS**: `build.gradle` picks this machine's LWJGL natives (including Apple silicon and Linux
  arm64), or bundles all of them with `-PlwjglTargets=all`. `gradle run` adds `-XstartOnFirstThread` on macOS,
  runs from the game folder and passes `-PgameArgs="..."` on to the game; the jar has a Main-Class.
- **`uwu.starter.sh`** for macOS and Linux, the companion of `uwu.starter.ps1` (which is unchanged): checks for
  Java 21, keeps the custom terrain atlas copies in step with the master, logs to `marshilogs` and starts the game
  through Gradle; arguments such as `--portable` are passed on.
- **Key store on every OS**: Windows DPAPI, macOS Keychain, the Linux desktop keyring (Secret Service), or a
  passphrase (PBKDF2, 310 000 rounds, AES-256-GCM). Secret Service is only offered when there is a desktop session
  bus, so SSH and TTY logins fall back to the passphrase instead of failing.
- MarshLauncher 0.1.10 shares the same path rules (identical `MarshintinePlatformPaths`).
- Tests: `bench/V0110Test.java` (31 checks); the version checks in older tests now compare numbers, not text.

## Alpha v0.1.9

The Misty Veil: a second dimension behind standing stones, two bosses, and alchemy. Still no villagers.

- **Standing-stone portals**: Slate Megaliths (block 255; craft Slate and Highland Bricks in a checker -> 4) and
  Runestone Blocks (8 Slate round a Blank Runestone). Stand them in a ring 4 wide and 5 tall around an empty 2x3
  opening, along X or Z, with at least two Runestone Blocks (corners optional), then right-click a stone with a Skeer
  Shard: mist fills the opening. Stand in it for two seconds to cross. You arrive at the same X and Z; a return frame
  is built there (with a stone landing) if there isn't one already. Lit portals are saved with the realm.
- **The Misty Veil**: pale rolling moorland around Y 70 under a thick white haar (fog closes in at about half the
  usual distance), with mossy outcrops, peat, still silver lochs and lone standing stones. Its chunks are saved in
  `realms/<name>_<seed>/dimensions/misty_veil/`. Portals can't be used during co-op (leave or stop hosting first).
- **Cairn Colossus** (300 HP) wakes when you step onto the Great Cairn's dais (96, 0): it lumbers after you, winds
  up for 1.2 s and slams (8 damage and a shove within 5 blocks), hurls boulders at range, and calls two Skeleton
  Swordsmen at half health. Drops the **Master Runestone of the Cairn** (right-click: the Cairn's Ward, a fifth less
  damage for good).
- **Abyssal Loch Leviathan** (350 HP) circles the Abyssal Loch (-120, 72; about 40 deep): it surges at swimmers
  (7 damage), raises spouts that throw you up, and dives for 4 s every 12 s, when it can't be hurt. Drops the **Master
  Runestone of the Loch** (right-click: you never run out of air again).
- Both have a boss bar, never despawn, and wake only once per realm; a small firework salute marks each victory.
- **Alchemy Cauldron** (7 Cobalt Ingots in a U): fill it with a Water Bucket (3 doses, you keep the bucket), put it on a
  campfire or magma, add an ingredient, wait 10 s (it bubbles in the brew's colour), then fill Glass Vials (3 Rose
  Glass in a V -> 3).
  Night Vision (Glow Dust), Water Breathing (Jellyfish Biolume, from jellyfish), Swiftness (Sugar, +30 % speed),
  Healing (Sweet Roseberries, +8 at once), Poison Resistance (Venom Gland, from Crag Spiders and Draggs; also cures
  poison) and Frost Walker (Skeer Shard: still water freezes underfoot for 8 s). Effects last 3 minutes (Frost Walker
  2) and show with a countdown in the corner.
- **Splash Vials**: a potion and a Sulfur Crystal. Thrown, they burst where they land and give their effect to everyone
  within 4 blocks (Healing heals creatures too).
- Saves: world.dat gains a `VEIL` tag (dimension, beaten bosses, portals), player.dat a `BONU` tag (the runestone
  gifts). Blocks and items: 255 (the last block id; its state picks megalith, runestone or cauldron), items 294..312.

Tests: `bench/V019Test.java` (35 checks).

## Alpha v0.1.8

Profiles, friends, a peer-to-peer chat mesh and co-op, and a rebuilt MarshLauncher. No servers or accounts: your
identity is a key pair made on your computer. Only the JDK's own cryptography is used (Ed25519, X25519, AES-GCM,
PBKDF2, SHA-256); no new libraries.

### Part 1: profiles and friends

- **Profiles**: an Ed25519 key pair per profile. UUID = `UUID.nameUUIDFromBytes(publicKey.getEncoded())`; the
  4-digit tag is `%04X` of `(uuid.getMostSignificantBits() >>> 48) & 0xFFFF` (shown as `Name#1A2B`).
- **Signed profile crates** (`profile.rbicrate`): the same zip layout RBIScript's `crate` module reads (stored
  mimetype, `rbi-crate.json` with a SHA-256 per file) holding `profile.rbis` and its signature. A changed crate is
  refused. The private key never goes into it.
- **keystore.enc**: every profile's keys, AES-256-GCM under a random data key that the OS protects - DPAPI on
  Windows (through PowerShell), the macOS Keychain, the Linux Secret Service - or a passphrase (PBKDF2-HMAC-SHA256,
  310 000 rounds) when those aren't there.
- **Launcher to game**: `--profile-crate --uuid --username --pubkey --session`. The session token is signed by the
  profile and vouches for a fresh session key, which the game receives in an environment variable (never on the
  command line); the profile key never reaches the game. The game checks the crate, the arguments, the token and the
  key. Without the launcher (or if a check fails) you play as an unverified guest; single player is unchanged.
- **Challenge-response** (`AuthChallengeVerifier`): a fresh 32-byte nonce, signed with the context and UUID, valid for 30 s.
- **Per-player saves**: `realms/<realm>/players/<uuid>.dat`. Older realms' `player.dat` is still read (and kept).
- **Discord**: link a Discord account with OAuth2 + PKCE (client 1583461947293048834, scope `identify`, redirect
  `http://localhost:48291/callback`, falling back to 48292 and 48293; no client secret). The id and name are written
  into the re-signed crate.
- **Friends**: friend codes (`MRSH-XXXX-XXXX-XXXX`, a key fingerprint) and friend cards (`MRSHCARD1:...`, the signed
  profile plus the chat key), `friends.rbis` with realm permissions (visitor / builder / admin) and `blocked.rbis`.
- **Backups**: export a profile with its keys sealed by a backup passphrase (`<name>-backup.rbicrate`), import it on
  another computer, and an optional auto-sync folder that gets a fresh backup after every change.

### Part 2: the chat mesh (IRC-style)

- Peer-to-peer: LAN multicast (239.42.19.1:48310), gossiped PEER_LISTs, and the bootstrap peers and STUN servers in
  `data/marshintine_network.rbis` for Public mode. Packets are flooded with TTL 6 and a 60 s de-duplication cache;
  forged packets are dropped before their id is remembered (so they can't block the real one).
- Every packet is signed (JOIN, PART, MSG, WHISPER, STATUS, PING, PEER_LIST) and checked against the sender's profile
  and session token.
- **Modes**: Offline (default; nothing is sent), Friends-Only and Public (asks to confirm first).
- **Safety**: 3 chat lines a second or 10 in 10 s per sender, a block list, an optional word filter, and private
  messages and `#friends` encrypted end to end (X25519 + HKDF-SHA256 + AES-256-GCM per recipient).
- **SOCIAL screen (F6)**: CHAT (channel tabs, unread badges, who's around, /me /msg /join /who /block /unblock /seed,
  clickable seed chips and friend-card chips), FRIENDS (your code, add by card or code, permissions, message, remove)
  and REALM (host, open to LAN, join friends' realms, direct connect).
- **RBIScript**: `:irc_message { from, channel, text }`, `:irc_join { from }`, and `game.irc.send(channel, text)`
  (`scripts/marshintine_irc.rbis`).

### Part 3: co-op

- Host for friends or open to the LAN (TCP 48320, up to 8 guests). Friends show as joinable on the mesh
  (JOINABLE_REALM in their status); Join buttons, or Direct Connect / `/join host[:port]`.
- Joining: HELLO with the profile key, session token and a SHA-256 of `data/`, `scripts/` and `mods/` (they must
  match), then the challenge, then WELCOME (seed, time, weather, your permission, your saved state) or REJECT.
- The host's world is authoritative: guests get chunk sections streamed (deflated) around them, then every block and
  state change (Marshdust included), time and weather, every player's position (avatars with name tags), nearby
  creatures and chat. Builders' and admins' block changes go to the host; visitors' are refused and put back.
- The host keeps each guest's inventory and position in `players/<uuid>.dat`. Host commands: `/list`, `/kick`,
  `/ban`, `/tp name [to name]`. Guests play in a separate local copy (`coop_<realm>`), so your own realms are never
  touched.

### MarshLauncher (redone)

First-launch onboarding (name, key protection, optional Discord), several profiles, PLAY with a verified session,
Profile tab (friend code, copy card, link Discord, export/import backup, auto-sync folder, delete), Friends tab
(add from card, permissions, remove), Discord Rich Presence kept. Data lives in the platform folder (`%APPDATA%`,
`~/Library/Application Support`, `$XDG_DATA_HOME` or `~/.local/share`, each `/Marshintine`) or next to the launcher
with `--portable`. It starts the game through the Gradle wrapper from a source tree, or straight from `lib/` when
packaged (with `-XstartOnFirstThread` on macOS). FlatLaf is used when present, as before.

Tests: `bench/V018Test.java` (75 checks: crypto, crates, keystore, friends, sessions, a three-node mesh, a loopback
co-op session, the launcher's profiles, backups, Discord PKCE and start commands).

## Alpha v0.1.7

Dungeons, mineshafts, rails, machines and fireworks. Everything is original: layouts, code, sounds (synthesized) and
the item icons; blocks use art already in the terrain atlas. Still no villagers.

**Monster Cage** (245): the dungeon spawner. While a player is within 16 blocks it raises 1-3 of its creature every
10-40 s in dark spots (light 7 or less) within 4 blocks, until 4-6 of them are already near (the cap is fixed per
cage). Torches around it keep it quiet; Peaceful stops hostile cages. Its creature spins inside it (faster when you
are close) and it sheds embers. Mining it drops nothing.

**Underground structures** (`MarshintineDeepStructures`, rules in `data/marshintine_structures.rbis`)
- **Slate Room Dungeons**, Y -85..30: 5x4x5 or 7x4x7 slate rooms with a Drovi, Skeleton Swordsman or Bog Slime cage
  and 1-2 chests (`marshintine:slate_dungeon_chest`: bones, Marshdust, lore journals, Name Tags, Blank Runestones).
- **Roguelike Dungeon Complexes**, one per 24x24-chunk grid cell (on land): a brick entrance tower with a spiral stair
  running down through five floors at Y 35, 10, -20, -55 and -85. Each floor is a 5x5 grid of rooms joined by
  doorways (a random spanning tree plus a few loops). Themes and cage creatures by floor: Mossy Cellar (Drovi), Slate
  Crypts (Skeleton Swordsmen), Flooded Cisterns (Bog Slimes), Spider Warrens (Crag Spiders) and Ember Vaults (Pale
  Miners). Rooms are data modules (`marshintine:complex_room_*`: halls, cage rooms, stores, crypts, cisterns, web rooms,
  ore vaults, empty rooms) with per-floor loot tables `marshintine:complex_floor_1..5`.
- **Branching mineshafts**, Y -50..35, about one system per two 8x8-chunk regions: 3x3 corridors with timber posts and
  a plank lintel every 4 blocks, crossings, stairs, plank bridges over caves, cobwebs, rails and chest minecarts
  (`marshintine:mineshaft_cart_chest`). Each system may hold a **Cobweb Spider Gallery** (Crag Spider cage) and an
  **Abandoned Ore Heading** (Lost or Pale Miner cage, ore in the walls). These replace the old straight shafts.
- **Slate stalactites and stalagmites** (254) hang from cave ceilings and grow from floors below Y 30.
- Nothing is carved under the sea: cells of water and cells right under water are left alone.

**Rails and minecarts**
- Rail (246): picks straight, curved or sloped shapes from its neighbours. Powered Rail (288) pushes carts up to
  8 blocks/s while it carries a signal (passed along up to 8 powered rails) and brakes them hard when not; a stopped cart
  on one is kicked away from a wall. Detector Rail (289) gives a full signal while a cart is on it.
- Minecart (286) and Minecart with Chest (287): place on a rail, right-click to ride (W pushes, S brakes, sneak
  gets out), walk into one to shove it. A chest cart opens like a chest. Three hits break a cart. Carts save with the
  realm (trailing `CART` tag in world.dat).

**Machines** (`MarshintineMechanisms`, on the 20 Hz Marshdust tick)
- Piston (248) and Sticky Piston (290): push up to 12 blocks, crush plants and wire, can't move bedrock, cages,
  containers, doors or extended pistons; the sticky one pulls the block back (craft: Slime Globule over a Piston).
- Hopper (250): moves one item every 0.4 s from the container or dropped item above into itself and out of its spout
  into the container it points at; a signal locks it.
- Dispenser (251) and Dropper (291): fire once per rising signal. A dispenser shoots arrows and venom arrows, launches
  firework rockets, sets down lit blasting charges and lights charges with flint and steel; anything else (and
  everything from a dropper) is thrown out, or a dropper feeds the container in front of it.
- Daylight Sensor (252): 0..15 by daylight; right-click for night mode. Player Sensor (292): 15 within a block of a
  player, falling to 1 at 6 blocks. Wire next to a sensor carries its level.
- Sulfur Blasting Charge (253): lit by flint and steel or a signal, 4 s fuse, falls if unsupported, then blasts a rough
  3.6-block sphere (hard blocks resist, bedrock, cages and water stay), drops about a third of what it breaks, hurts and
  throws creatures and players, lights other charges, and breaks carts.
- Hoppers, dispensers and droppers keep their items in the chest store (they open in the chest screen and save with
  the realm); breaking one spills its contents.

**Fireworks**: Firework Star (284) = Sulfur Crystal + 1..5 dyes (Heather Purple, Berry Red, Sulfur Yellow and the new
Rose Pink 282 and Sea Cyan 283) + Glow Dust (twinkle) / Feather (large ball) / Rose Crystal Shard (star shape).
Firework Rocket (285) = Paper + 1..3 Sulfur Crystals (+ a star), 3 per craft. Right-click the ground to launch; rockets
climb, burst into coloured spark balls or five-pointed stars and light the scene briefly. Star and rocket details
are kept in the item tag (crafting grids now keep tags too).

**Also**: Cobweb (247) slows players and creatures (not spiders). Name Tag (293): right-click a creature to give it
a Highland name; named creatures never wander off. Synthesized sounds for pistons, hoppers, dispensers, fuses,
blasts, rocket launches and bursts, minecart clatter and cages.

**Under the hood**: blocks 245..254 (255 is the last free block id), items 282..293. `MarshintineRails`,
`MarshintineMechanisms`, `MarshintineFireworks`, `MarshintineMonsterCage`, `MarshintineDeepStructures` and
`MarshintineMachinesGlue` are new. Tests: `bench/V017Test.java` (62 checks).

## Alpha v0.1.6

Alpha v0.1.6 was delivered in four phases (A: biomes and block states, B: Marshdust and mods, C: Creative and
combat gear, D: hostile creatures). No villagers yet.

### Phase A: block states and five new biomes

**Block states**
- Every block can now carry a state byte next to its id (facing, power, open/closed, rotation...). Chunks only
  allocate it where something uses it. Region files are now format v3, which stores these states; v2 regions from
  Alpha v0.1.5 still load, with every state at its default. Block ids stay one byte (225..255 left after this round).

**New biomes** (temperature, humidity and continentalness, like the v0.1.4 ones)
- **Peat Bog**: mild, damp lowland basins. Nearly flat wet ground at Y 62..66 with murky olive pools, lily pads,
  peat and clay patches, reeds, heather, brown toadstools and short crooked bog trees trailing vines into the water.
- **Fungal Isle**: one survival island in four out at sea. Mycelium, red and brown toadstools and giant mushrooms
  (red domes and broad brown caps on pale stems), no trees. No hostile creatures will spawn here.
- **Golden Dunes**: hot and dry. Long rolling sand ridges (Y 66..84) over a sandstone shelf, scrub bushes, rare oasis
  pools ringed with reeds (about 1 dune chunk in 32) and half-buried sandstone ruins with a chest (about 1 in 64,
  loot table `marshintine:desert_ruin_chest`). Dune sand falls like the other sand.
- **Mossy Tanglewood**: hot and wet. Towering 2x2 canopy trees (14..22 tall) and smaller ones, vines down the trunks
  and from the canopy rim, moss and leafy shrubs on the floor, wild berries, and overgrown ruined shrines.
- **Glacial Peaks**: jagged snow and packed-ice ranges rising out of the tundra, from about Y 140 to 330+, with bare
  blue ice on the steep faces.

**New blocks**: Mycelium (225), Red and Brown Mushroom Cap (226, 227), Mushroom Stem (228), Sandstone (229, craft 4
Sand), Lily Pad (230), Climbing Vines (231, climbable like a ladder), Peat (232, slow fuel), Scrub Bush (233, drops
sticks), Red and Brown Toadstool (234, 235). They use the matching art already in the terrain atlas.

### Phase B: Marshdust logic, doors and trapdoors, .rbicrate mods

**Marshdust** (a 1.5.2-style signal system, written from scratch)
- **Marshdust Ore** (236) in veins from Y -80 to 15, plus a shallow band under Peat Bogs; drops 4..5 **Marshdust** (237).
- **Marshdust wire**: placed on solid ground, carries a signal 0..15 that loses 1 per block, runs up and down
  one-block steps and joins torches, repeaters, buttons, plates, levers and lamps. It glows from dull marsh violet
  (0) to bright amber (15).
- **Marshdust Torch** (238): a constant 15 source; it goes out when the block it hangs on is powered (an inverter).
- **Marshdust Repeater** (239): boosts a signal back to 15 after 1..4 ticks (right-click to change the delay) and
  only passes signals forward (a diode).
- **Inputs**: Highland Levers, Slate and Wooden **Buttons** (240 / 256; down for 1 s / 1.5 s) and Slate and Wooden
  **Pressure Plates** (241 / 257; players and mobs press both, dropped items press wooden ones).
- **Mechanisms**: Timber Doors, the new **Heavy Slate Door** (242, opens only by signal), **Trapdoors** (the trapdoor
  item now places a real trapdoor, 243: right-click to open, hangs from the top half when placed under a block),
  Timber Fence Gates and the **Marsh Lamp** (244, lights when powered). Doors, trapdoors and gates only move when the
  signal changes, so they can still be opened by hand.
- Signal parts pop off as items when the block under (or behind) them is removed.
- Logic runs at 20 ticks a second over an index of logic blocks in loaded chunks, so idle worlds cost nothing.
  The old Rose Dust door scan is no longer used.
- Recipes: torch = Marshdust over Stick; repeater = Torch, Marshdust, Torch over 3 Slate; button = 1 Slate (or
  1 Planks); plate = 2 Slate side by side (or 2 Planks); heavy slate door = 6 Slate (2x3); marsh lamp = 4 Marshdust
  around a Highland Lantern.

**Items above 255**: item ids can now go past 255 (blocks still stop at 255). Their icons use item-atlas cells of
blocks that are always drawn as cubes, painted in memory, so the atlas files are untouched. The first two are the
Wooden Button (256) and Wooden Pressure Plate (257).

**.rbicrate mod packs**
- Put `.rbicrate` archives in `mods/`. On startup and `/reload`, rbis.jar's own `crate` module checks each one
  (stored mimetype, `rbi-crate.json` manifest, a SHA-256 for every file) and unpacks it into `mods/.mounted/`.
- The crate's `data/*.rbis`, `data/RBI_loot_tables/*.rbis` and `scripts/*.rbis` load after the base game's, with
  the same sandbox and checks. A crate that fails the check (tampered, broken, not a crate) is skipped with a warning.

### Phase D: ten hostile creatures

All original designs (models, textures, sounds and behaviour). They spawn 24..44 blocks from you, in light 7 or
less (Dreeks: deep water), up to 14 nearby; none on Fungal Isles, none on Peaceful, none in Creative. They wander off
(despawn) beyond 80 blocks.

| Creature | Health | Hit | Where | Behaviour | Drops |
|---|---|---|---|---|---|
| **PaleSkeer** | 40 | 7 | anywhere dark, rare | tall mist-pale stalker with violet eyes; calm until you look at its head, then screeches and blinks around obstacles toward you; water and rain hurt it and make it flee | Skeer Shard |
| **Drovi** | 20 | 3 | caves, night surface | peat-stained walker; burns in sunlight | Cured Flesh, sometimes Sulfur |
| **Dreek** | 20 | 3 | deep and cold seas | kelp-draped swimmer that hunts swimmers; one in seven carries a Sea Harpoon | Sea Shards, Bones (Harpoon 1 in 4 when carried) |
| **Skeleton Swordsman** | 20 | 5 | caves, night surface | lunges from a few blocks out; burns in sunlight | Bones, Iron Scraps |
| **Bog Slime** | 16 / 4 / 1 | 4 / 2 / 0 | Peat Bog nights, caverns below Y 20 | hops at you; splits into 2..4 smaller slimes | Slime Globules (smallest only) |
| **Crag Spider** | 16 | 2 | caves, night | climbs straight up walls; calm in bright daylight unless struck | Spider Silk |
| **Draggs** | 20 | 2 + poison | Peat Bogs, Old Growth hollows at night | keeps 6..14 blocks away and shoots Venom Arrows | Bones, Rose Arrows, Moss Clump, Venom Arrows |
| **Lost Miner** | 20 | 3 | underground, Y 0..45 | belt lantern and rusty pick; turns on you if you mine ore within 16 blocks | Charcoal, Torches, Iron Scraps, Paper, Marshdust |
| **Pale Miner** | 24 | 4 | Y -45..-1 | blind: hunts by footsteps (16 blocks) and mining (24); sneak past it | Sulfur, Glow Lichen, Cobalt Ingot, Marshdust, rarely a Miner's Lantern Helm |
| **Gaunt Miner** | 40 | 7 | Y -100..-46 | slow, heavy mattock blows; barely knocked back | Rose Crystal Shards, Corundum, Blank Runestones |

- **Poison** (Venom Arrows): hearts turn green and drain half a heart every 1.2 s for 5 s, never below half a heart.
  A raised shield stops the arrow and the poison.
- Armour and shields apply to every creature hit. Death messages name what got you.
- **New items** (273..281): Skeer Shard, Cured Flesh (food 4), Sea Shard, Iron Scraps (9 make a Cobalt Ingot), Slime
  Globule, Spider Silk (1 makes 2 String), Moss Clump (4 make Lush Cave Moss), Venom Arrow, and the **Miner's Lantern
  Helm** (a helmet worth 2 armour that lights the way like a held lantern; craft a Leather Helmet over a Highland
  Lantern).
- Each creature has its own synthesised call: a screech, groans, bone clatter, a squelch, a hiss, pick clinks and a
  deep rumble.
- Food values now cover every item id (an item above 255 can never be mistaken for food).

**Tests**: `V016Test D` covers kinds and health, textures, spawn rules by place and depth, light levels, chasing and
striking, Creative immunity, the PaleSkeer's gaze and blink, wall climbing, slime hops and splits, Draggs arrows,
the Lost Miner's ore guarding, the Pale Miner's hearing, Dreek swimming, loot, food ids, icons and recipes.

### Phase C: Creative mode, armour, broadswords, the Sea Harpoon and shields

**Game modes**
- `/gamemode survival | creative` (or `/gm`), and a **Game Mode** button on the Create Realm screen. The realm's
  default and each player's own mode are saved (`GMOD` tags in world.dat and player.dat).
- **Creative**: double-tap Space to fly (Space up, Sneak down, Sprint for speed; sneak onto the ground to land),
  blocks break instantly and drop nothing, placing never uses up a stack, and nothing hurts you (falls, mobs,
  drowning, hunger). The health and hunger bars are hidden.
- **Creative catalog**: in Creative the Inventory key opens a catalog of every obtainable block and item, with tabs
  (All, Building, Nature, Marshdust, Combat, Food, Other), type-to-search, a scrolling grid and your hotbar below.
  Click an entry to pick up a full stack and click a hotbar slot to put it there; shift-click fills the selected
  slot; click the grid while holding something to throw it away.

**Armour**
- Four armour slots in the inventory screen (helmet, chestplate, leggings, boots) and a 10-icon armour bar above the
  hearts. Right-click with a piece of armour to put it on.
- New **Leather** (258..261, 7 points) and **Corundum-Trimmed** (262..265, 20 points) sets alongside Iron (15), Rose
  Gold, Rose Crystal and Wool. All sets are craftable now with the classic patterns.
- Each point takes 4% off damage from mobs, arrows and blasts (up to 80%); falls, drowning, hunger and suffocation
  ignore armour. Armour is saved in player.dat (`ARMR` tag).

**Weapons and shields**
- **Broadswords**: Wooden, Slate, Iron and Corundum (266..269; 5, 6, 7 and 9 damage): two of the material over
  material, stick, material.
- **Sea Harpoon** (270): 7 damage in melee, or right-click to throw it for 8. It arcs in air, flies true
  underwater and drops where it lands. Craft: a cobalt ingot tip on a diagonal of two sticks; Dreeks carry them.
- **Wooden and Iron Shields** (271, 272): hold right-click to raise. Hits from the front are blocked (iron: all,
  wooden: two thirds) and you slow to a walk.

**Under the hood**: item ids in inventory code are no longer cut to 8 bits, so every item above 255 behaves like
any other (giving, eating, recipes, mods). `/give` takes any item id.

**Tests**: `V016Test C` covers the catalog (tabs, search, picking, placing, binning), armour slots, points and
reduction, shields, harpoon flight, the new save tags, every new recipe, icons and `/gamemode`.

**Tests**: `V016Test B` covers wire strength and decay, lamps, repeater delay, boost and diode, the torch inverter,
steps, buttons, plates, all four mechanisms, hand-opened doors, pop-off, recipes, ore, icons above 255 and mod crates.

## Alpha v0.1.5

Alpha v0.1.5 is delivered in phases. This entry grows with each one.

### Phase A: bug fixes, swimming, ladders, walls, suffocation, hunger

**Hunger, saturation and exhaustion**
- New hunger system (`MarshintineHunger`): hunger 0..20, saturation 0..hunger, exhaustion 0..4.
  - Exhaustion builds up from sprinting, jumping (more when sprint-jumping), swimming, mining, attacking, taking
    damage and healing. Every 4 exhaustion takes 1 saturation, or 1 hunger once saturation is gone.
  - Full hunger with saturation left heals 1 HP every 0.5 s; hunger 18 or more heals 1 HP every 4 s.
  - At hunger 6 or less you cannot sprint.
  - At hunger 0 you lose 1 HP every 4 s: down to 10 HP on Easy, 1 HP on Normal, and to death on Hard.
- New option: **Options > Difficulty** (Peaceful, Easy, Normal, Hard; Normal by default). On Peaceful the bar
  refills by itself.
- Hunger, saturation and exhaustion are saved in `player.dat` as an optional trailing `HUNG` tag. The save format
  stays version 3, so v0.1.4 worlds open normally (they start with 5 saturation).
- HUD: ten drumsticks above the right side of the hotbar (half drumsticks for odd values). They shake when
  saturation is empty, faster when hunger is low. The air bubbles moved up above the drumsticks.
- Food fills the hunger bar instead of healing directly; you can eat whenever the bar is not full.
  - Food values come from `data/marshintine_items.rbis` (`food:` hunger points, `saturation:` modifier) and change
    with `/reload`.
  - New foods: Highland Porridge (187, Wheat over a Bowl), Roast Mutton (188), Roast Beef (189), Raw Poultry (190),
    Roast Poultry (191), Cooked Trout (192) and Fried Egg (193).
  - Bread is now Barley Bread, crafted from 3 Wheat in a row; bowls are crafted from 3 planks in a V.
  - The Rose Kiln roasts Raw Mutton, Raw Beef, Raw Poultry, Loch Trout and Eggs into their cooked foods.
- Every damage source now goes through one place: a red flash, exhaustion, and death and respawn at 0 HP. Before,
  drowning and starving could leave you at 0 HP without respawning.
- Drowning deals 2 HP per second once the air bar is empty.
- Scripts:
  - New `:food_eaten` event and a `hunger` rule global.
  - New quest: Hearty Highlander (eat 10 cooked meals).

**Swimming**
- Classic swimming for the player and for mobs: 0.8 drag per tick, a slow sink, and Space to swim up (about
  1.8 blocks a second either way).
- Movement is slower in water.
- No fall damage when landing in water or waterlogged blocks.
- Swimming into a shore, or the edge of a block, with Space held hops you up onto it.
- Animals that end up in water paddle to the surface and climb out.

**Ladders**
- Ladders are one thin quad 0.05 off the wall that holds them (north, south, west or east, whichever is solid),
  drawn with a new wooden rung tile.
- The Wooden Ladder (21) was a full opaque cube. That hid the faces behind it (an x-ray hole); it is now passable
  and see-through.
- Walk into a ladder or hold Jump to climb. Sneak to slide down slowly. Falls on a ladder are capped and do no
  fall damage.

**Walls and fences**
- Slate walls and timber fences, waterlogged ones included, reach toward each horizontal neighbour that is a wall,
  fence, fence gate or full solid block.
  - Walls: arms 0.3125..0.6875 wide and 0.8125 tall. A straight run shows only its arm. The tall 8x16x8 post stays
    at ends, corners, junctions, and under a block or lantern.
  - Fences: a post with two rails per arm.
- Collision uses the same shapes, raised to 1.5 blocks, so you can stand beside a lone post and cannot jump a
  fence. Fences hold you up at 1.5.
- The old Timber Fence (22) now uses the fence shape too.

**Suffocation**
- With your eyes inside a full, opaque, solid block you take 1 HP every 0.5 s.
- The whole screen shows that block's own texture, darkened, so nothing behind walls can be seen while buried.

**Textures and icons (in memory; the PNG files are not changed)**
- Original 16x16 icons for every item whose atlas cell held only the dark filler (65 items): iron, gold and rose
  tools, all armour, flint and steel, fishing rod, string, flint, feather, paper, book, sugar, cake, bread, pie,
  stew, bowl, trapdoor, painting, milk bucket, egg, wheat, the v0.1.4 mob loot and the v0.1.5 foods.
  - Tools and armour come from shape templates coloured per material.
  - Crops and sea plants show their terrain sprite.
- Sea Ice uses a new borderless, translucent frost-blue tile with diagonal white streaks (tile 9,13) instead of
  the framed glass look. Ice-to-ice faces stay culled.

**World generation**
- The surface ruins (Crumbling Watchtower Base, Forgotten Grave Mound, Solitary Monolith, Valley Village Hut) share
  one grid of 14 x 14 chunk cells.
  - Each cell has one candidate chunk and one ruin, so ruins are at least 10 chunks apart.
  - New rule `marshintine:surface_ruins` in `data/marshintine_structures.rbis` (`cell_chance`, default 0.8).
- Sky islands still use their own grid.

**Other (Phase A)**
- Version is now Alpha v0.1.5 (`MarshintineVersion`, `build.gradle`).
- Tests: new `V015Test` (hunger math, food data and reload, player.dat, swimming, ladders, walls and fences,
  suffocation, icons, frost tile, ruin grid). New render checks for wall and ladder meshes.

### Phase D: wolves, wildlife, campfires, signs, bones and dyes, sounds

**Highland Wolves (mob kind 6)**
- Packs of 3-5 roam Old Growth and Snowy Woodland. They are neutral until struck; then the whole pack within 16
  blocks turns on the attacker for 30 s, eyes glowing red.
- Right-click with a Bone to tame (1 chance in 3; hearts on success). A tamed wolf has 20 health, a red collar, and
  never despawns.
- Right-click toggles Sit / Follow. A follower stays within about 3 blocks and teleports to you when it falls more
  than 12 blocks behind.
- Tamed wolves attack whatever you hit and whatever hurts you. The tail droops as health falls; raw or roast meat
  heals it. Dyes recolour the collar (berry red, heather purple, sulfur yellow). A badly hurt wolf whines.
- Tamed wolves, their collars, health and sit state are saved in `world.dat` (`WOLF` tag).

**Wildlife**
- Red Deer (kind 7) in herds of 2-4 in Old Growth and Windswept Crags, led by an antlered stag. They flee from you
  and drop venison and leather.
- Puffins (kind 8) and Grey Seals (kind 9) on the Snowy Shore and survival islands; both float on the sea.
- Glow Jellyfish (kind 10) drift in deep tropical and coral seas between Y 20 and -75, glowing in the dark.

**Campfires**
- Light flickers on the terrain around a campfire (up to 8 fires near you), and smoke rises from it.
- Right-click with raw food to cook up to 4 items at once, 30 s each; cooked food pops off the fire. Raw venison,
  beef, mutton, poultry, trout, eggs and apples cook here. Food on the fire is saved (`FIRE` tag).
- Warmth: in snowy biomes at night or in snowfall the cold drains hunger faster and frost creeps in at the edges of
  the screen, unless you are within 5 blocks of a campfire.

**Signs**
- The Timber Signpost now places a post with a board on top of a block, or a wall sign (ids 221-224) on a block's
  side. Placing opens an editor with 4 lines of 15 characters; right-click a sign to edit it again.
- Text is drawn on the board in the world and saved with the world (`SIGN` tag). Breaking a sign removes its text.

**Bones and dyes**
- Bone (215) from fishing, forgotten graves and ruined shrines, and from wisps in the deep caves.
- Heather Dye (216), Berry Dye (217) and Sulfur Dye (218), two from one Heather Bloom, Wild Berries or Sulfur
  Crystal / Yellow Coral. Used for wolf collars.
- Raw Venison (219, food 3) and Roast Venison (220, food 8); the Rose Kiln roasts venison too.

**Sounds (all synthesised, routed through the options sliders)**
- Footsteps now differ on snow, gravel, ice and glass as well as stone, grass and wood; wading splashes.
- Calls for wolves (bark, whine), deer (bellow), puffins and seals.
- High-altitude wind fades in above Y 120 and is full on the peaks (Weather slider).

**Tests**: `V015DTest` covers taming, collars, sit and follow, teleporting, pack anger, bites, tail angle, deer
fleeing, floating, jellyfish depth, campfire cooking, chill, signs, save round-trips, dyes and loot.

### Phase C: Parchment Map, books and journals, chickens and ducks, cake

**Parchment Map (205)**
- Crafted from 4 Paper in a square.
- While it is in your inventory it charts the land around you, 64 blocks out, a little each frame. It shows:
  - deep and shallow seas, coastlines inked where water meets land, and rivers;
  - beaches, grassland (lighter on high ground), forest, bare crag rock and snow peaks.
  Colours come from the world generator, so charting never loads chunks.
- Hold it to see a north-up parchment minimap at the right of the screen, with a heading arrow and your
  coordinates.
- Sneak + use drops a pin where you stand; doing it near a pin removes it. Up to 16 pins.
- Charted land and pins are saved per world in `realms/<name>_<seed>/maps/` (`region_<rx>_<rz>.dat`, 256 x 256
  blocks each, and `pins.txt`).

**Book & Quill (206) and Signed Journal (207)**
- A Book & Quill is crafted from a Book and a Feather. Right-click to open it as a two-page parchment spread.
  - Click a page to put the pen on it, type, Backspace, Enter for a new line, and use Prev / Next (or the arrow
    keys) to turn pages.
  - Embed Map (needs a Parchment Map in the inventory) prints the charted land around you, with your pins, onto
    the page.
  - Sign asks for a title and turns it into a read-only Signed Journal by you.
- Every book stack carries its book id as a stack tag. The pages live in
  `realms/<name>_<seed>/books/book_<id>.dat`, a small text file.
  - Tags follow the book through clicks, shift-clicks, chests, the backpack, the cursor and dropped items.
  - Books never stack.
  - Tags are saved in `player.dat` (`TAGS`) and `world.dat` (`CTAG`) as optional trailing tags; the save format
    stays version 3.
- Explorer journals: village huts, watchtowers, grave mounds, sunken loch ruins, sea temples, sky islands and
  mineshafts sometimes hold one of five pre-written journals (original texts).
  - Three carry a treasure map, drawn from the world generator the first time you open them: one of the nearest
    sky island, two of the nearest ruined sea temple.

**Chickens and Highland Ducks (original models)**
- Chicken (mob kind 4): white and cream feathers, red comb and wattle, orange beak and legs.
  - Wings flap as it falls; it glides down slowly instead of dropping.
  - Spawns in flocks on grassland in meadows, valleys and woods. Babies are yellow chicks.
- Highland Duck (mob kind 5): emerald head, chestnut breast, slate wings with a blue bar, yellow bill.
  - Spawns on ponds, rivers, lochs and Sleepy Valley shores, and sits on the water (top water block Y 64) with
    its body half under.
- Both lay an egg every 5 to 10 minutes, are tempted by and bred with wheat, cluck or quack, and drop feathers
  and raw poultry (`marshintine:mobs/chicken`, `marshintine:mobs/duck`).
- Eggs can be thrown with right-click. One in eight hatches a chick, and now and then four.

**Cake**
- Crafted from 3 Milk Buckets / Sugar or Berries, Egg, Sugar or Berries / 3 Wheat. The buckets come back empty.
- Placed with right-click on a block (ids 208..214 hold 7..1 slices).
- Right-click it to eat a slice (2 hunger) when you are not full. It shrinks visibly, shows its sponge and jam
  where it was cut, and is gone after the seventh slice. Its outline and collision follow the cake.
- New cake tiles are painted in memory into empty atlas cells (12,11), (12,13) and (14,0).

**Other**
- Tests: new `V015CTest`:
  - stack tags and their saves;
  - typing, signing and map stamps in books;
  - explorer journals, checked against a sea temple that really generates;
  - map charting, coastlines, river/deep/snow colours, pins and region files;
  - cake slices and recipe;
  - chicken slow fall and egg laying, and ducks afloat.

### Phase B: Rose Kiln, runestone altar, currachs, diving gear, vents, Ultra Elder Coo

**Rose Kiln**
- The kiln now runs on `data/marshintine_recipes.rbis`: every `:rose_kiln` recipe with one or two inputs (and
  counts), an output count and `craft_time_ticks` (20 a second). Edit it and `/reload`. Built-in copies keep the
  kiln working if the file is missing.
- New kiln screen: two input slots, a fuel slot with a flame that burns down, a progress arrow and the output.
  - The line under the slots names what is cooking.
  - Shift-click sends fuel to the fuel slot and anything else to an input.
- Fuel burns for the item's `fuel` value: charcoal and rose crystal 24 s, logs and planks 4.5 s, sticks 1.5 s, the
  new Sulfur Crystal 18 s. Cooking needs fuel, and progress cools back down when the fuel runs out.
- New smelting:
  - Gravisand -> Rose Glass (194)
  - Sea Clay -> Highland Bricks (195)
  - Sulfur Stone -> 2 Sulfur Crystals (196)
  - Corundum Cluster -> Blank Runestone (197)
  - 3 Wheat -> Barley Bread
  - 3 Rose Glass + 2 Corundum -> Rose-Glass Diving Helm (204, the first two-input recipe)
  - The meat, fish and egg recipes from Phase A.

**Runestone altar**
- Right-clicking an Enchanting Table opens a dark purple and pink Runestone Altar. It replaces the old enchanting
  screen, which could not be clicked.
- Put a base (Paper or a Blank Runestone), Rose Crystal Shards and Glow Dust in its three slots, then engrave:
  | Rune | Shards | Glow Dust | Effect |
  |---|---|---|---|
  | Loch Lung (198) | 2 | 1 | swim faster, breath lasts twice as long |
  | Crag Climber (199) | 3 | 0 | pickaxe blocks break 1.6x faster |
  | Shepherd's Charm (200) | 1 | 2 | +1 wool per shearing; baas and coos breed twins |
  | Feather Fall (201) | 2 | 2 | falls start hurting 3 blocks later and deal 3 less |
- Runestones work while they are anywhere in your inventory, like the Rose Charm.

**Wooden Currach (202)**
- Crafted from 5 planks in a U.
- Right-click water to put it down, right-click the boat to board, Sneak (or right-click) to leave. Three hits
  break it back into its item.
- W / S row with inertia, A / D steer. It floats at the water surface (Y 64 on the sea), bobs, glides to a stop,
  runs aground on shallows and stops against shores. Out of water it falls and drags.
- Swimming next to a currach and holding Space climbs in.
- Currachs are saved with the world (an optional `BOAT` tag in `world.dat`; the format stays version 3).

**Diving and the deep sea**
- The oxygen meter is the 10 bubbles above the drumsticks. At 0 air you drown at 2 HP a second (from Phase A).
- Reed Snorkel (203), crafted from 3 Loch Sugar Reeds in a column: no air is lost while your head is within one
  block of the surface.
- Rose-Glass Diving Helm (204): air lasts three times as long (six with Loch Lung) and the water looks clearer.
- Hydrothermal vents now form on every deep sea floor between Y -40 and -85:
  - Magma chimneys ringed with sulfur, and sulfur chimneys with a glowing magma mouth.
  - Columns of bubbles rise from their mouths (the Particles setting thins them out).
  - Swimming into a column lifts you up.

**Ultra Elder Coo**
- A rare, huge (1.8x), ancient coo with 60 HP. About one coo spawn in 40 is a lone Elder in meadows, Sleepy
  Valley, Windswept Crags and Old Growth.
- It is calm until struck. Then it charges for 12 seconds and butts for 3 HP. It cannot be bred.
- Boss loot (`marshintine:mobs/ultra_elder_coo` in `data/RBI_loot_tables/mobs.rbis`): one random runestone, a
  Blank Runestone or two, 2..4 Corundum, rose crystal shards, leather and beef.
- Tunable in `scripts/marshintine_mobs.rbis` (`game.mob("marshintine:ultra_elder_coo", ...)`, `game.mob_set`).

**Other**
- Rose Glass and Highland Bricks have new tiles painted in memory into empty atlas cells (10,14) and (11,13). The
  PNG files are unchanged.
- Tests: new `V015BTest` (kiln and reload, altar, gear, currach physics, vent depths, Elder loot, boat saves).

## Alpha v0.1.4

**RBIScript engine**
- `data/*.rbis`, `data/RBI_loot_tables/*.rbis` and `scripts/*.rbis` now run on the real RBIScript engine
  (`libs/rbis.jar`, RBIScript 0.14.6, added to `build.gradle`, `uwu.starter.ps1` and `launch_marshintine.ps1`).
  Every file was rewritten in valid RBIScript and passes `rbis check`.
- Scripts see one global, `game`: a sandboxed host API for blocks, items, biomes, structures, loot tables,
  world events, quests and chat. File access, shell commands, network, environment and native code are all
  refused for game scripts. See `MODDING_RBIS.md`.
- New chat command `/reload`: checks every `.rbis` file with RBIScript's checker first. If anything fails, the
  errors are shown in chat as `file:line` and nothing changes. Otherwise all files hot-reload: blocks, loot tables,
  structure rules, biome values and scripts take effect at once (new chunks for worldgen values).
- Block behaviour comes from `data/marshintine_blocks.rbis`: all 95 block ids from 0 to 181 with `id, key, name,
  tile/top/bottom, hardness, tool, dropId (dropMin/dropMax), passable, gravity, waterloggable, lightLevel,
  renderPass`. Mining speed, drops, collision, falling, waterlogging, block light and render passes read it.
  The built-in Java values remain as the fallback when a file is missing or broken.
- `data/marshintine_items.rbis` lists every non-block item; the host checks each id/key pair against the
  registry.
- New `data/marshintine_structures.rbis`: spawn rules, biome filters, palettes and loot bindings for Ruined Sea
  Temples, Survival Islands, Sea Platforms, Sky Islands, Dungeons, Mossy Boulders and the `.rbinbt`
  structures.
- New `scripts/marshintine_events.rbis`, plus expanded `marshintine_quests.rbis` and `marshintine_mobs.rbis`.
  They use native `script` blocks with `on event(:block_broken)`, `:block_placed`, `:crop_tick` and
  `:enter_biome` (also `:mob_killed`, `:fish_caught`, `:quest_completed`, `:world_loaded`). Reactive `rule`
  blocks watch `biome`, `time_of_day`, `weather`, `player_y` and `day`.
- There are 10 Highland quests (Woodcutter, Shrine Awakener, Aurora Watcher, Sky Pilgrim and more). Quest
  progress and `game.store_set` values are saved per world in `scripts_state.properties`.
- Mob behaviour rules: herds slow down at night, Coos hurry in the rain, and wisps grow restless in snow.
- Old declarative files that described content not yet in the game (`rose_chisel`, villagers, trades, the
  `rbi:` samples) are kept as `planned: true` entries.

**Biomes** (temperature, humidity, continentalness and river noise)
- Windswept Crags: steep stepped cliffs, rock ledges jutting out as overhangs, coal and cobalt pockets in the
  cliff faces, sparse pines, and snow above Y 140.
- Sleepy Valley: broad mild basins of rolling hills held between Y 66 and 82, with dense heather, wild roses and
  berry bushes. Baa and Coo spawn in herds of 2 to 4 here.
- Old Growth Woodland: giant 2x2-trunk conifers and tall pines, fern and heather undergrowth, and Mossy
  Cobblestone boulders.
- Snowy Tundra: snow plains, sea-ice patches, the odd stunted pine and the strongest aurora at night.
- Snowy Shore: snow-and-gravel beaches running into the Frozen and Iceberg seas.
- Frozen River: winding rivers in cold country, with sea ice at Y 64 over gravel and clay beds. Rivers in milder
  country are open water (Valley River).
- Snowy Woodland: dense snowy pines and broadleaf trees with snow-topped crowns, broken by clearings.
- Biome heights blend over about 56 blocks, so biome borders no longer leave steps. Snow weather now falls in
  every snowy biome.

**Structures**
- The 8 `.rbinbt` structures are rebuilt at DataVersion 3954 with exact RLE counts: `mossy_cobble_dungeon`,
  `ruined_shrine`, `solitary_monolith`, `forgotten_grave_mound`, `sunken_loch_ruin`, `valley_village_hut`,
  `abandoned_mineshaft_hub` and `crumbling_watchtower_base`. Each has an explicit `placement_zone`, a biome
  filter and its own loot table. The loader still pads short RLE data with air, clamps long data and logs both.
- Zones: `surface_meadow` (Sleepy Valley and meadows), `surface_ridge` (Windswept Crags and ridges),
  `underwater_loch` (temperate and coral seas, river and loch beds) and `underground_cavern` (caves, Y -80..40).
- The hut's `poi_markers` (`rose_kiln`, `glassmaker_bed`) are placed and registered with world generation.
- Fixes: `.rbinbt` structures were never loaded (nothing called the loader), so they never generated. Palette
  names now resolve through the registry, which also fixes timber logs and lanterns that were placed as slate
  and the kiln that was placed as magma. Placeholder "landmark" pillars are gone. The bundled copies in the game
  resources are used when `structures/` is missing a file. Drafts in `structures/workingon_struct/` stay
  untouched and are not loaded.

**Sky islands**
- About 90% rarer than before. Each cell of 20 x 20 chunks holds one island, jittered so that neighbouring
  islands sit about 16 to 24 chunks apart (9 x 9 chunks in the Aetheric Archipelago world type).
- Each island is now a 16 to 28 block wide grass and heather plateau at Y 310 to 349. It is crowned with a small
  grove or with the `solitary_monolith` and a ring of mossy stones.
- The stone underside has Rose Crystal veins with Corundum clusters hanging beneath them, and a sky chest
  (`sky_island_chest`) with a lantern post.
- Islands span chunk borders seamlessly, and islands that would sit too close to high mountains are skipped.

**Loot tables** (`data/RBI_loot_tables/`, hot-reloaded)
- `chests.rbis`: weighted entries with min-max rolls for 11 chest tables.
- `mobs.rbis`: Baa drops wool and raw mutton, Coo drops leather and raw beef, and Wisps drop glow dust and rose
  crystal shards.
- `blocks.rbis`: gravel drops flint 10% of the time and gravel 90%. Ripe barley drops wheat plus 1 to 3 seeds.
  Berry bushes, ores and leaves have their own tables.
- `fishing.rbis`: catches depend on the biome where the bobber lands (kelp at sea, rose crystal shards in frozen
  water, rare treasure everywhere).
- New items 182 to 186: Raw Mutton, Raw Beef, Coo Leather, Glow Dust and Rose Crystal Shard. Roast mutton and
  beef in the Rose Kiln. Their icons are painted in memory over the empty atlas cells, never over existing art.
- Mobs can be fought. Aim at a mob and left-click: shears (or a bare hand) still shear an unsheared Baa, and
  anything else is an attack, with knockback and a red flash. A slain mob drops its loot table.

**Fixes from playtesting**
- Drop audit of every block from 0 to 181: all drop nothing or a real item. Cube drops (logs, leaves,
  cobblestone and the like) used to render as untextured grey boxes, or with the wrong atlas, because the drop's
  contact shadow switched texturing off. Each drop now re-binds the terrain atlas.
- Dropped items and falling blocks are lit like terrain: sky light times the day curve, block light from nearby
  emitters, and ambient light, with directional face shading. Torches, lanterns, rose crystal and glow dust stay
  bright.
- Falling blocks interpolate between ticks (smooth at any frame rate). A collapsing column falls one block every
  2 ticks.
- Flowers, heather, saplings, sea grass and crops have compact 0.2 to 0.8 selection boxes, so clicking beside a
  plant reaches the block behind it. Berry bushes get 0.1 to 0.9.
- Rain is now a seamless 5 second loop of pink and brown noise, crossfaded and low-passed. It fades in and out and
  is muffled under cover. The old 1 s bursts also blocked other sounds.
- Mining: hardness and the right tool decide the speed. The speed bonus is 1.6 x the square root of the tool's
  efficiency when the tool class matches. Plants break instantly, and bedrock cannot be broken.
- `/give` accepts ids above 127, and fishing catches keep their item ids.

## Alpha v0.1.3

**Options**
- `OPTIONS...` replaces `VIDEO OPTIONS (RBIFLICKERS)` on the title screen and in the game menu, in the same
  purple-and-pink style. Pages: Options (FOV 60..110, default 75), Video Settings (render distance, 3D clouds,
  smooth lighting, VSync, max FPS 30/60/120/unlimited, brightness, particles all/decreased/minimal),
  RBIFlickers (better grass, better snow, smart leaves, emissive ores, connected textures, lagometer, FPS badge),
  Audio and Music (master, music, blocks and ambient, mobs, weather) and Controls (mouse sensitivity, invert
  mouse Y, auto-jump, rebindable movement, jump, sneak, sprint, inventory, drop, hotbar 1-9 and debug keys,
  Reset Keys). Sliders drag; keys bound twice are marked with `*`.
- Everything is saved to `options.properties` (UTF-8, plain `key=value`) when you press Done or Esc. Missing or
  broken values fall back to their defaults.
- New: rain ambience (Weather volume) and the odd call from nearby sheep and coos (Mobs volume).

**Time**
- A day now lasts 20 minutes: 10 minutes of day, 1.5 of dusk, 7 of night and 1.5 of dawn (24,000 ticks at 20 per
  second). The sun, moon, sky, stars, aurora and wisps all follow it. `world.dat` stores the tick of the day;
  v0.1.2 saves convert their time on load.
- `/time day` and `/time night` work (chat used to have no command handler, so any chat line failed).

**Lighting**
- Sky light now floods sideways and down from the open sky (one level per block, two through leaves), so the
  ground under a one-block overhang or a tree is shaded instead of pitch black, and cave mouths fade gradually.
- Terrain darkens at night. Lighting is applied in the terrain shader from per-vertex sky and block light.
- A held torch, lantern or rose crystal lights a radius of about 14 blocks around you and nothing else: no more
  whole-world brightening at night, and holding one no longer re-meshes chunks.
- Fog fades to cave darkness underground instead of glowing sky blue at the end of tunnels.
- Rain and snow only fall above the highest block of each column: never in caves or under roofs. Rain sounds
  muffled when you have no open sky overhead.

**Waterlogging**
- New ids 173..181: waterlogged timber slab, fence, Highland Lantern, stairs, vertical slab, fence gate and slate
  wall, plus a new cobblestone slab (179, crafted from 3 cobblestone) and its waterlogged form (see `IDS.md`).
- Place one of these blocks into a water source, or pour a water bucket onto it, to waterlog it. An empty bucket
  scoops the water back out; breaking it leaves a water source and drops the dry block.
- Waterlogged blocks draw both their own shape and the water around them (no water faces between them and
  neighbouring water), and act as water sources for flowing water.
- Angler piers: plank deck, waterlogged fence pilings, a step of waterlogged slabs at sea level, and the lantern
  now stands on a fence post instead of floating.

**World generation**
- Icebergs are rebuilt: wide, lumpy bodies that straddle the waterline, with jagged peaks up to Y 72..88 and
  roots down to Y 35..55, made of opaque packed ice under a snow cap, with clear sea ice only on the rims.
- Kelp always grows up from the sea floor with no gaps; sea plants left floating by carvers turn back into water.

**Blocks**
- Sand and gravel fall when the block under them is removed (or when placed over a gap): falling blocks drop
  through air, water and plants, land on full blocks, and pop off as items on slabs, lanterns, chests and the like.
- Placed heather shows the purple heather flower instead of the green fern.
- Heather, flowers, reeds, berry bushes, barley, sea grass, kelp, coral fans and glow lichen can be walked through
  (they can still be targeted and broken).
- Glow lichen grows flat against the wall, floor or ceiling it touches, and its black square background is gone.
- The Highland Lantern's sides show only its glass cage; its lid and base use the cage square instead of the
  striped header.
- Timber slabs can now be crafted (3 planks in a row for 6).

**Realm list**
- The legacy realm label is shorter (`LEGACY WORLD (PRE-V0.1.2) - CANNOT OPEN`) and fits inside the card.

## Alpha v0.1.2

**A much taller world**
- The world now runs from Y -100 to Y 911 (1012 blocks, 64 sections of 16). Sea level is Y 64 and clouds float at
  Y 260. Chunks only store the 16-high sections that hold blocks, so the empty sky costs no memory.
- Mountain ranges rise to about Y 250; rare giant peaks pierce the clouds (up to about Y 580). Peaks are capped
  well below the build limit and never leave floating tips. The floating "inverted cones" were sky islands
  generating at mountain-top height; they now float above the clouds, always well clear of the ground.
- Caves, ravines, magma pools, ore veins, dungeons, geodes and mineshafts fill the new underground down to the
  bedrock floor at Y -100. Underground features never break through a sea floor.

**Oceans**
- Coastal seas 5..15 blocks deep, and deep oceans whose floor plunges down a steep continental slope to an abyss
  80..150 blocks deep.
- Ten ocean biomes (frozen, iceberg, temperate, tropical and coral, each with a deep variant): sea ice, icebergs,
  classic sand/gravel/clay seabed patches, hydrothermal vents, sea grass, kelp forests, coral reefs and reef walls.
  Water colour follows the sea.
- Ruined sea temples with loot chests on shallow and deep sea floors, and small survival islands with a tree,
  heather or barley, and stone and coal on the shore.

**Saves and inventories**
- Each world keeps its own player: `player.dat` (position, health, hunger, inventory) and `world.dat` (spawn, time,
  chests) inside the world's folder. Fixed: a new world used to inherit the previous world's inventory.
- Inventories, chests, crafting and loot store item ids as int, so ids above 127 work everywhere.
- Save format 3. Worlds from v0.1.1 and older are marked legacy in the realm list and cannot be opened (they are
  left untouched).

**Blocks**
- New blocks 156..172: sea ice, packed ice, barley crop stages, three corals, coral fan, sea grass, kelp, sea clay,
  coal ore, bedrock, cobblestone, mossy cobblestone (see `IDS.md`).
- Barley grows through its own stages and ripe barley no longer looks like glowing lichen; harvests give wheat.
- All open id mismatches fixed (paper, ice, the runestone enchanting table).

**Rendering**
- Water draws no internal faces between water blocks (no grid lines inside oceans), only surfaces, falls and steps.
- Ice is see-through and drawn in its own translucent pass; blocks next to ice never show holes.
- The Highland Lantern is a proper 3D lantern; hanging from a ceiling it drops on a chain.
- Lighting fades with depth below the ground and below the water surface, so caves and the deep sea are dark.

**Settings**
- `data/marshintine_worldgen.rbis` now drives terrain, oceans, features and ore veins (see `MODDING_RBIS.md`).

## Alpha v0.1.1

**World and water**
- Water flows like classic sandbox water: sources spread 7 blocks, fall down ledges as waterfalls, dry up
  when their source is removed, and a gap between two sources becomes a new source (infinite water).
  Flowing water has lower surfaces and visible sides. Buckets only pick up source blocks.
- Flowing water is saved as air and re-flows from its sources when a realm loads, so saves never flood.
- Fixed: pouring a water bucket read past the end of an array (it could not place water).

**Sky**
- Blocky 3D clouds that drift east, about 40% cover, fading with distance.
- The sun, moon, stars and aurora are drawn (the renderer existed but was never called).

**Animals**
- Rebuilt passive mobs: Highland Baa (sheep) and Highland Coo (shaggy cattle) with textured models,
  walking animation, heads that turn toward you and bow to graze. Wisps only appear at night.
- They no longer walk through blocks; they hop up single steps, avoid ledges deeper than 3 blocks and
  water, follow you when you hold wheat, heather or apples, and walk back out from under roofs.
- Shearing now marks a sheep as sheared (wool was endless); grazing on grass regrows it.
- Bred animals are born as babies and grow up after 4 minutes.
- Loch trout are drawn; invisible duplicate land animals from the old wildlife system were removed.

**Textures**
- Mountain-top snow uses the snow tile (it showed the grey grass tile with no tint).
- Lush cave moss, glowing lichen, berry bush, heather fern, corundum cluster, cobalt and amethyst ore,
  sulfur stone, gravel and thatch now use matching tiles. Cherry blossom leaves are tinted pink.

**Ids**
- `IDS.md` documents the canonical id table. Unconnected subsystems that used old ids for the Rose
  Kiln (39 -> 8), Storage Chest (27 -> 14) and Magma (42 -> 39) were corrected. World generation places
  real chests directly.

**Saves**
- New region format `.rbiregionsxla` (RBI Regions Xtra Large Additions): versioned, records the world
  height, stores only non-empty 16-block sections, carries a checksum so damaged files are skipped, and is
  written to a temporary file first so a crash can never leave half a region. Old `.rbiregion` files still
  load and are renamed to `.rbiregion.bak` after the first save in the new format.

**Version**
- Version is set in one place (`MarshintineVersion`) and shown in the title bar, menus and F3.
