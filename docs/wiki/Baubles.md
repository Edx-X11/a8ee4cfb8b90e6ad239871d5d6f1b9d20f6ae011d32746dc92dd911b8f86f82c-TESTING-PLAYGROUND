# Baubles

*Added in Alpha v0.1.112.*

The inventory has a **Baubles** column on its right. Each of its eight slots takes only its own kind of bauble:

| Slot | Takes |
|---|---|
| Amulet | an amulet |
| Ring, Ring | rings (two of the same ring stack their effect) |
| Belt | a belt |
| Charm, Charm | charms, including the old Rose Gold Charm (two of a charm stack) |
| Back | a pack, or the Eloyion Wings |
| Head | a circlet or a cap |

To put a bauble on, click a slot with it, or shift-click it in your inventory. To take one off, click its slot.

## Heart canisters

Use a canister (right-click) to raise your health for good:

- **Heartglass Canister**: one heart, up to ten. Craft four **Heart Shards** in a plus round a glass vial.
- **Eon Canister**: two hearts, up to five. Ring a Heartglass Canister with Sunshard (sides) and Astral Gold (corners),
  or find one in the Sky's richest chests.

Three monsters in a hundred drop a Heart Shard, and every boss drops two to four. The column's footer shows the
hearts you have gained and the canisters used. With canisters, the Locket and the Twinheart you can reach more than
ten hearts. The health bar then stacks rows of ten upwards.

## Packs

A pack on the back opens the backpack panel without carrying the old backpack:

- **Highland Satchel**: 18 slots. Eight leather round a string.
- **Drover's Rucksack**: 27 slots. Eight leather round a Highland Satchel.
- **Delver's Pack**: 36 slots. Eight cobalt round a Drover's Rucksack.

The first 18 slots are the same ones the old backpack uses. A pack won't come off while slots that only it holds
have something in them. The game says "EMPTY THE PACK FIRST".

## Every bauble

| Id | Bauble | Effect |
|---|---|---|
| 571 | Heart Shard | heart canisters, the Locket, the Girdle and the Circlet; 3% of monsters, 2..4 from bosses |
| 572 | Heartglass Canister | +1 heart permanently, up to 10 |
| 573 | Eon Canister | +2 hearts permanently, up to 5 |
| 574 | Highland Satchel | backpack of 18 |
| 575 | Drover'S Rucksack | backpack of 27 |
| 576 | Delver'S Pack | backpack of 36 |
| 577 | Heartglass Locket | +2 hearts |
| 578 | Amulet Of The Furrow | +25% double harvest |
| 579 | Seeker'S Amulet | +25% experience |
| 580 | Warding Amulet | -12% damage |
| 581 | Stag'S Ring | +10% speed |
| 582 | Miner'S Band | +20% digging |
| 583 | Ember Ring | burning halved |
| 584 | Loch Ring | air x2 |
| 585 | Duelist'S Ring | +1 melee damage |
| 586 | Forager'S Belt | pickup reach x3 |
| 587 | Drover'S Belt | hunger -30% |
| 588 | Girdle Of The Hearth | regenerate 1 per 12 s |
| 589 | Feather Charm | fall damage halved |
| 590 | Luckpenny Charm | 15% extra mob loot roll |
| 591 | Hare'S-Foot Charm | higher jump |
| 592 | Rowan Charm | -10% damage |
| 593 | Wolf-Fang Charm | +1 melee damage |
| 594 | Fisher'S Cap | fish bite faster |
| 595 | Highland Circlet | regenerate 1 per 8 s |

## Recipes

All of these use the crafting table.

- **Rings**: four ingots in a plus round the stone. Stag's Ring is rose gold round amethyst, Miner's Band cobalt
  round amethyst, Ember Ring rose gold round Sunshard, Loch Ring cobalt round a glass vial, and Duelist's Ring cobalt
  round a bone.
- **Amulets**: three string across the top, the setting below them, the stone below that. The Locket is rose gold over
  a Heart Shard, the Furrow rose gold over bloomgrain, the Seeker's cobalt over amethyst, and the Warding cobalt over
  Zephyrite.
- **Belts**: string, then leather, buckle and leather, then string. The buckle is cobalt for the Forager's Belt,
  barley bread for the Drover's Belt, and a Heart Shard for the Girdle of the Hearth.
- **Charms**: a string over two pieces, down any column. Feather: two feathers. Luckpenny: two rose gold. Hare's-foot:
  leather and a feather. Rowan: a stick and glow berries. Wolf-fang: two bones.
- **Head**: a crown of five round the centre. Highland Circlet: rose gold round a Heart Shard. Fisher's Cap: leather
  round a fishing rod.

## Where they are found

Every bauble also lies in chests: rings in keeps, mineshafts, lochs and dwarven treasuries; amulets in the Hollow's
treasuries and the Fortress of Yemora; canisters in cathedral and capital treasuries, the Temples of Eon, the Crown
Treasury and the Heart of the Crypt of Eons.

## For developers

- `MarshintineBaubles` holds the slots, effects, recipes, packs, canisters and icons. Every tick it mirrors the worn
  baubles into a static array (`sync`), so hooks anywhere can ask `has(id)` and `count(id)`.
- Saves: player.dat gains an optional trailing `BAUB` tag (eight ids, eight tags, the canisters, and the pack's
  extra 18 slots as id, count and tag). It is written last and only when there is something to keep, so older
  builds still read the rest. `VERSION` stays 3.
- The item sheet grew from 32 to 48 rows (`MarshintineAtlasMap.ROWS`). The atlas PNG files on disk are unchanged.
- V01112BaublesTest runs 44 checks.

## Fishing baubles (v0.1.117)

| Id | Bauble | Slot | Effect | Where |
|---|---|---|---|---|
| 624 | Loch Pearl | (material) | set it in a Pearl Ring | fishing treasure, sunken lochs, sea temples |
| 625 | Angler's Charm | charm | fishing treasure 3 points likelier (stacks) | crafted: string, feather, loch trout down a column; huts; fishing treasure |
| 626 | Pearl Ring | ring | fish bite 12% sooner (stacks) | crafted: four rose gold round a Loch Pearl; sea temples |
| 627 | Tidewarden Amulet | amulet | treasure 5 points likelier, 15% chance of one more fish | Scortin's: found only, in sea temples, sunken lochs and as rare fishing treasure |
| 628 | Net-Maker's Belt | belt | one catch of fish in five comes up doubled | crafted: string, leather round a string buckle, string; sea temples; fishing treasure |

With two Angler's Charms and the Tidewarden, treasure rises from 5% to 16%. With two Pearl Rings and the Fisher's Cap,
fish bite almost twice as fast.
