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

## For developers

- `MarshintineKiln`: recipes (data file station `:rose_kiln`, plus built-ins) and the cooking step.
- `MarshintineKilns` (v0.1.164): one box of slots and fire per kiln, keyed by place like containers, saved in the realm file `kilns.txt`. The open kiln's slots live in the menu while its screen is up.
- Kiln state: facing (the way the mouth looks) in bits 0..1, lit in bit 2. A lit kiln is a level-14 light. The mesher draws it as a model and treats it as non-occluding but light-stopping.
- Showcase: `kilnfire x y z` fills a kiln with stone and charcoal so it burns.
- Tests: `V01164StairsKilnTest`.
