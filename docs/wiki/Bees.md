# Bees and Honey

Added in Alpha v0.1.150. All of the code is in `MarshintineBees`.

![A bee by the hive](../screenshots/bees.png)

## Bees

A bee is mob kind **40**. It has 10 health, flies, and is harmless until it is provoked. Its model has a striped body, a dark face with large eyes, antennae, a stinger, six legs and two pairs of see-through wings that beat as it flies. A bee carrying pollen has yellow dust on its body. An angry bee has red eyes. A baby bee is half size.

Each bee has one of these modes:

| Mode | What the bee does |
|---|---|
| `WANDER` | drifts near its home |
| `TO_FLOWER` | flies to a flower it has found (within 22 blocks of home) |
| `GATHER` | hovers on the flower for a few seconds, then picks up pollen |
| `HOME` | flies back and enters its home |
| `ANGRY` | chases and stings whoever made it angry (for 25 s) |
| `FOLLOW` | follows a player who is holding a flower |

A bee carrying pollen helps crops grow as it flies over them.

## Nests and hives

| Block | Meta | Notes |
|---|---|---|
| Bee Nest | 140 + facing | grows on meadow, lowland and birch trees in new worlds (world generation 170+), and in the Heather Moorland and the woods from generation 171; wild nests start with 2 or 3 bees |
| Bee Nest (full of honey) | 144 + facing | honey drips from the opening |
| Beehive | 148 + facing | crafted: planks / honeycomb / planks |
| Beehive (full of honey) | 152 + facing | |

All four are states of `STONE_HOST` (25), so no new block id was used. When placed, the opening faces the player.

- A home holds up to **3 bees**. Each bee that comes back with pollen adds one level of honey, up to **5**.
- A bee that brought pollen stays inside for 120 s. One that came back empty stays 30 s. Bees stay inside at night and in rain.
- The bees in each home, and how much honey it holds, are saved in the realm's `bees.txt` (written with `writeAtomic`). Bees that are out flying when you save are kept as if they were inside.

## Harvesting

When a home is full of honey:

- **Shears** give 3 Honeycomb.
- A **Glass Bottle** gives a Honey Bottle.

Either one makes the bees inside angry and they come out to sting you. This doesn't happen if a **campfire** is burning up to 5 blocks below the home, with nothing solid in between, because the smoke calms them.

Hitting a bee, or breaking its home, makes every bee from that home angry.

## Moving bees

- **Silk Touch:** breaking a home with a Silk Touch tool keeps the bees and the honey inside the item. Place it again and the colony comes back. Without Silk Touch a nest falls apart and a hive drops an empty Beehive.
- **Bee Jar:** right-click a bee to catch it. Right-click a home to put the bee in, or anywhere else to let it go.
- **Breeding:** feed two bees a flower and they make a baby. It grows up in 20 minutes.

## Stings

A sting does 2 damage and poisons you: for 10 seconds on easy and normal, and for 18 seconds on hard. The bee that stings you dies a minute later. Drinking a Honey Bottle cures poison. It also gives 6 hunger and 1.2 saturation, and you keep the empty bottle.

## Honey blocks

| Item | Id | Made from |
|---|---|---|
| Bee Nest | 650 | found in the wild |
| Beehive | 651 | planks, honeycomb |
| Honeycomb | 652 | shearing a home |
| Honey Bottle | 653 | a glass bottle on a full home |
| Glass Bottle | 654 | 3 glass → 3 |
| Beeswax | 655 | honeycomb in the Kiln |
| Honey Block | 656 | 4 Honey Bottles; turns back into 4 with 4 Glass Bottles |
| Honeycomb Block | 657 | 4 Honeycomb |
| Beeswax Block | 658 | 4 Beeswax |
| Bee Jar | 659 | glass around honeycomb |
| Bee Jar (with a bee) | 660 | |
| Honey Extractor | 661 | iron, a glass bottle, planks and a chest |

A **Honey Block** is sticky and see-through (since v0.1.151): a clear amber skin over a darker core.
- You sink two pixels into its top, and it slows you to a crawl while you stand on it.
- If you slide down its side, you fall at an even 1 block per second and take no fall damage.
- Landing on it cancels fall damage.

## Honey Extractor

Place a Honey Extractor right beside a hive, with a chest touching the extractor. When the hive is full, the extractor takes a Glass Bottle from the chest, fills it and puts the Honey Bottle back in the same chest. If the chest has no bottles, it collects Honeycomb instead. Collecting this way doesn't anger the bees. The chest is updated through `MarshintineStorage.chestKey`, so in co-op everyone sees the same thing.

## Advancements

| Id | Name | How |
|---|---|---|
| `stung` | Did You Get Stung? | get stung by a bee |
| `sweet` | Sweet as Honey | bottle honey from a full hive |
| `bee_our_guest` | Bee Our Guest | take honey with a campfire under the home, without angering the bees |
| `busy_bees` | The Birds and the Bees | breed two bees with flowers |
| `moving_house` | Moving House | move a home with its bees using Silk Touch |
| `bee_in_a_jar` | Bee in a Jar | catch a bee in a Bee Jar |
| `sticky` | Sticky Situation | slide down the side of a Honey Block |
| `keeper` | Keeper of the Hive | have a Honey Extractor bottle honey for you |
| `waxed` | Waxing Lyrical | render honeycomb into beeswax |

## Tests

`V01150BeesTest` runs 124 checks, including:
- ids;
- recipes;
- saving and loading;
- calming with a campfire;
- Silk Touch;
- the extractor;
- a real bee's full trip from its home to a flower and back.
