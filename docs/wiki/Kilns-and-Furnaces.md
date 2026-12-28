# Kilns and Furnaces

## The Rose Kiln

The Rose Kiln cooks and fires things: stone to smooth stone, sand to glass, logs to charcoal, meat and fish to a meal, clay to bricks, honeycomb to beeswax. It has two input slots (some recipes take two things at once), a fuel slot and an output.

**Each kiln keeps its own fire** (v0.1.164). Every kiln has its own slots and fuel, keeps cooking while you are away (as long as its land is loaded), and keeps what it holds when you leave the world. Break one and it spills what it held.

**It shows when it burns.** The kiln is a proper kiln: brick on a rose-glazed plinth, an arched mouth, a capstone and a chimney, its mouth turned to you when you place it. While it burns, embers glow and a flame stands in the mouth, it lights the room around it like a torch, flames lick at the mouth and smoke rises from the chimney. When the fire dies it goes cold and dark.

![Two kilns at dusk, one burning](../screenshots/kiln-dusk.jpg)

### Fuel

| Fuel | Burns for |
|---|---|
| Charcoal, coal, rose crystal | about 24 s |
| Logs, planks | about 4.5 s |
| Sticks | about 1.5 s |
| Anything with a fuel time in the item data | its time |

## The Smokehouse (v0.1.177)

A slatted shed of tarred timber that smokes meat and fish slowly, with no screen to watch. Since v0.1.178 it is a
model like the kiln: a timber shed on a fieldstone footing with corner posts, overhanging eaves, a stepped roof with a
smoke vent along its ridge and a strapped hatch, its front turned to you when you place it.

- **Load it** by using it with raw meat or fish in hand: up to 16 pieces of one kind at a time.
- **Keep it smouldering** with peat (4 min), charcoal (90 s), timber logs (60 s) or planks (15 s). Peat burns lowest and longest, as a peat reek should. Fuel only burns while something is smoking.
- **A batch takes 60 seconds** of smoulder. Use it with an empty hand (or anything it can't take) to take the smoked food out, or to hear how it is getting on.
- Smoke streams from its roof and seeps between its boards while it works.

| Hang | Comes out as | Food | Keeps you full |
|---|---|---|---|
| Raw Mutton | Smoked Mutton | 7 | 1.1 (roast: 0.8) |
| Raw Beef | Smoked Beef | 9 | 1.1 (roast: 0.8) |
| Raw Venison | Smoked Venison | 9 | 1.2 (roast: 0.8) |
| Raw Poultry | Smoked Poultry | 7 | 1.0 (roast: 0.6) |
| Atlantic Salmon | Smoked Salmon | 8 | 1.1 |
| Herring | Kipper | 6 | |
| Voidling Eel | Smoked Eel | 7 | |
| Trout, Pike, Char, Mackerel, Skyfin, Cloud Carp, Gloomfish, Mistfish | Smoked Fish | 7 | 1.0 |

Craft: eight Timber Planks round a Peat.

## The Bloomery (v0.1.177)

A squat clay furnace for winning iron from the bogs, without going deep for cobalt. Since v0.1.178 it is a model: a
clay shaft tapering up from a ring of fieldstones, with a rim round its throat, a clay tuyere pipe and a tapping arch
at the front, all glowing while it burns.

- **Bog Iron** comes up with the peat: one turf in five you dig gives a rusty lump as well.
- **Load the bloomery** with Bog Iron (up to 16) and **feed it charcoal** (30 s a piece). It burns nothing else: peat is too cool to win iron.
- **Four lumps make one Iron Bloom** in 40 seconds of fire. Blooms wait inside (up to 16) until you take them out.
- **Reheat a bloom in a Rose Kiln** to beat out a **Cobalt Ingot**: bog iron and deep cobalt work the same at the anvil.
- While it works, flame and sparks leap from its throat and smoke rises above it.

Craft: eight Highland Bricks round a Charcoal.

Both workshops keep working while you are away as long as their land is loaded, are saved in the realm's `data/smokeworks.txt`, and spill everything they hold when broken.

![The Smokehouse and the Bloomery at dusk](../screenshots/smokeworks-dusk.jpg)

## For developers

- `MarshintineKiln`: recipes (data file station `:rose_kiln`, plus built-ins) and the cooking step.
- `MarshintineKilns` (v0.1.164): one box of slots and fire per kiln, keyed by place like containers, saved in the realm file `kilns.txt`. The open kiln's slots live in the menu while its screen is up.
- Kiln state: facing (the way the mouth looks) in bits 0..1, lit in bit 2. A lit kiln is a level-14 light. The mesher draws it as a model and treats it as non-occluding but light-stopping.
- Showcase: `kilnfire x y z` fills a kiln with stone and charcoal so it burns.
- `MarshintineSmokeworks` (v0.1.177): the Smokehouse (910) and Bloomery (911), flattened cube blocks with faces in terrain tiles 327..332; a `Box` per place (kind, in, out, outCount, fuel, cook) keyed by `MarshintineStorage.chestKey`, saved in `data/smokeworks.txt`; `use` (right-click with a `Hand`), `step`, `tick`, `breathe`, `broken`. Iron Bloom → Cobalt Ingot is the kiln recipe `marshintine:iron_from_bloom`. Smoked food values are in `MarshintineSmokeworks.FOOD` (applied in `MarshintineFood`). Showcase: `workshop x y z kind count` keeps one working for a shot.
- Tests: `V01164StairsKilnTest`, `V01177SmokeworksTest`.
