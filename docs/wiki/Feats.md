# Feats (v0.1.200)

Feats are Marshintine's achievements. They live in the **Highland Compendium**: press **L** in game, use the left and right arrow keys to turn the page, and press L or Esc to close it. When you earn one, a **FEAT EARNED!** toast slides in at the top right, and with the `announceFeats` game rule on, it's also told in chat.

![The Hearth & Home page](../screenshots/feats-hearth.png)

## Pages

| Page | What it's about |
|---|---|
| Highlands | exploring the surface: biomes, seasons, music, fishing, bees |
| Depths | the caves, the Hollow and the deep strata |
| Skies | the sky isles and what lives there |
| Craft & Build | making and building |
| Battle | creatures and bosses defeated |
| **Hearth & Home** | the cozy side of life (new in v0.1.200) |
| Bestiary | every creature you've met, and how many you've defeated |
| Almanac | every biome, ticked when you've been there |

## Hearth & Home

| Feat | How to earn it |
|---|---|
| Put the Kettle On | carry a Copper Kettle |
| A Wee Cuppa | drink a cup of tea |
| Fire in the Grate | carry a Croft Stove |
| Take a Seat | sit down on a chair or stool |
| Set the Table | carry an Earthenware Plate |
| Green Fingers | carry a Terracotta Flower Pot |
| Weaver of the Glen | weave a Misty Veil tartan at the Loom |
| Lamplighter | carry an Iron Lantern |
| Copper Glow | carry a Copper Lantern |
| A Splash of Colour | change a lantern's glow |
| Hung on a Chain | hang a lantern up |
| What's in a Name | name something at the anvil |
| Snug as a Bug | hear the rain on your own roof |
| After the Rain | see a rainbow |
| Dawn Chorus | be up to hear the birds sing the sun up |
| Summer Glimmers | stand among a dozen glimmers on a summer night |

## For makers

- Scripts can grant a feat with `game.advancements.grant("id")`.
- Every moment above is also sent to scripts as an event (`tea_drunk`, `sat_down`, `lantern_recoloured`, `lantern_hung`, `item_named`, `rain_on_roof`, `rainbow_seen`, `dawn_chorus`, `glimmers_seen`). Each is sent once a session, so a data pack can react to them too.
- Progress is saved per player in the realm's `players/compendium/` folder.
