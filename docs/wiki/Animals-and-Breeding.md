# Animals and Breeding

*Added in Alpha v0.1.203.*

![A starbell drifting over the hills at night](../screenshots/starbell.png)

## Favourite foods

Every animal has foods it likes. **Hold one and that animal follows you** (from up to eight blocks away). Shy animals like deer and hares stop running from you while you hold their food.

| Animal | Foods |
|---|---|
| Highland baa, Highland coo | wheat, heather, apples |
| Hen, duck | wheat, oats, kail seeds |
| Red deer | apples, rowan berries, oats |
| Garron | apples, oats, wheat |
| Wolf (tamed) | meat |
| Puffin, seal | fish |
| Red fox | rowan berries, meat |
| Mountain hare | kail, leeks, oats |
| Wildcat | fish |
| Badger | apples, rowan berries, meat |
| Red squirrel | rowan berries, apples, oats |
| Starbell | glimmer dust |

## Breeding

Breeding works much like Minecraft's:

1. **Feed a grown animal its food.** Hearts rise and it's ready to breed for 30 seconds.
2. **Feed a second one of the same kind** within eight blocks. The two walk to each other.
3. **A young one is born between them.** Both parents then rest for five minutes before they can breed again.

Young ones follow a grown animal of their kind and grow up in five minutes. **Feeding a young one** speeds that up by 30 seconds a time.

- Wolves must be tamed, and garrons and wildcats won over, before they breed. Their young are yours too.
- A foal usually takes its coat from one parent, with now and then a surprise. Markings are its own.
- A pup takes a parent's coat and wears its parent's collar.
- The Shepherd's Charm still gives twins.
- The Ultra Elder Coo, bees and the undead steeds never breed.

## Wolves

![Timber, grey and black wolves](../screenshots/wolf-coats.png)

The wolf has a finer model now: long jointed legs, a deep chest under a thick ruff, a tucked waist, a long muzzle with a pale jaw, amber eyes, ears that turn and flick, and a bushy tail. The tail droops as the wolf is hurt and wags when it's yours. A running wolf pants. A sitting wolf folds its hind legs and sits up, and a tamed one tilts its head at you.

There are four coats: **grey** (the commonest), **timber**, **black** and **arctic white**. Arctic wolves live in the snow. A tamed wolf keeps its coat when the world is saved.

## New animals

| | |
|---|---|
| ![Red fox](../screenshots/red-fox.png) | **Red fox**: woods, meadows and moors. Russet, with black socks, a white bib and a white-tipped brush. Skittish; now and then it pounces on something in the grass. |
| ![Mountain hare](../screenshots/mountain-hare.png) | **Mountain hare**: moors, crags and snow. Long black-tipped ears that twitch, long hind legs, and a hopping run. It bolts when you come near, unless you bring kail, leeks or oats. |
| ![Wildcat](../screenshots/wildcat.png) | **Highland wildcat**: the old woods. A big striped tabby with a thick, black-ringed, blunt-tipped tail. Wary, but **fish can win one over** (one try in three). It then follows you about and turns up at your heel if you get far ahead. Use it with an empty hand to make it sit or stand. |
| ![Badger](../screenshots/badger.png) | **Badger**: the woods, by night. Low and broad, grizzled grey, with a white face and two black stripes. It sleeps by day and trundles about by night. |
| ![Red squirrel](../screenshots/red-squirrel.png) | **Red squirrel**: the woods. Tiny and russet, with ear tufts and a great tail curling over its back. It sits up to nibble. |

## Starbells

On clear nights, **starbells** drift high over the land: great sky jellies with a bell of soft rose light that slowly pulses, a rippling frilled rim, four long frilly arms and a curtain of fine tentacles that twinkle. They are harmless, and they fade away at dawn.

- **Hold up glimmer dust** and a starbell sinks down to hover a few blocks over your head.
- **Put one on a lead** and it follows you like a lantern on a string. It doesn't fade at dawn while you hold it.
- Two starbells fed glimmer dust have a wee starbell.
- One that falls leaves glimmer dust behind.

## Feats

| Feat | How |
|---|---|
| Young Ones | Breed two animals. (event `animals_bred`) |
| A Wild Friend | Win a wildcat over with fish. (event `wildcat_tamed`) |

## For modders

- Mob kinds **44** `red_fox`, **45** `mountain_hare`, **46** `wildcat`, **47** `badger`, **48** `red_squirrel` and **49** `starbell`. Mob sheet tiles 186..209.
- Won-over wildcats are kept in `data/garrons.txt` with the garrons. A trailing field records whether one is sitting.
- A tamed wolf's coat is saved in the upper bits of its collar value (`collar + 16 * coat`).
