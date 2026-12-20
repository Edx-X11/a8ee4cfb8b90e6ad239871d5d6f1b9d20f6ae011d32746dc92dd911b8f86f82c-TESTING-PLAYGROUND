# Devlog: Alpha v0.1.20, the last Alpha

v0.1.20 closes the Alpha. It adds the things a finished game needs around the world itself: a record of what you
have done, ways to start a realm differently, a way to manage mods, and multiplayer that you can reach from the
title screen.

## The Highland Compendium
Press L. Five tabs of advancements (33 in all), a bestiary and a biome almanac. Advancements listen to the same
events scripts already receive (`block_broken`, `mob_killed`, `enter_biome`, `fish_caught`, `food_eaten`, ...)
plus a once-a-second look at the player's height, inventory and the day count, so no system had to be rewritten
to feed them. Progress is a small text file per player UUID inside the realm.

## World types
Superflat, Skyblock, Deep Cavern and Amplified Crags join the default Highlands. They are generator settings, not
separate generators: the empty types short-circuit chunk generation (and skip the deep strata), Deep Cavern carves
one chamber after the deep rock of chunk (0, 0) exists, and Amplified scales the spline heights. The type is a
trailing tag in world.dat, so the save format version did not change.

## Mods and multiplayer
The mod manager is a list over `mods/` with an on/off file beside it. Multiplayer gained a title-screen menu with
saved servers and LAN discovery, a player list with ping, whispers and `/me`, a whitelist, timeouts with `/rejoin`,
and a bridge between a realm's chat and the IRC-style chat mesh. Identities and signatures are still Ed25519.

## Abandoned villages, and the villagers that are not there
The villages from v0.1.15 stay empty on purpose: cold campfires, fallen roofs, a Drovi in one cellar. Villager
behaviour (schedules, trades, gifts) exists in the code, but `MarshintineVillagerEntity.SPAWNING_ENABLED` is false
and nothing in world generation or spawning creates one. Turning them on is a decision for after the Alpha, not a
missing feature.

## Tests
`V0120CompendiumAndPresetsTest` covers the Compendium, every world type, the mod manager, saved servers and the LAN
beacon, and a multiplayer section that runs a headless server and three clients in one process (roster with
pings, whispers, `/me`, whitelist, ban and pardon). The full regression run passes.
