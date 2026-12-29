# Command Cores (v0.1.197)

Command Cores run commands, or whole RBIScript programs, for you. They're for map makers, adventure builders and anyone who wants their world to do things by itself. They're **creative only**: only a player in creative mode, in a realm with cheats on, can place, open, change or break one. In a Single Life realm or with cheats off, they can't be used.

![Command Cores](../screenshots/command-cores.png)

## The three cores

| Core | Rune | What it does |
|---|---|---|
| **Command Core** | amber | Runs once each time Marshdust power reaches it (a lever, button, plate, wire...). Set it to ALWAYS ON and it runs once when the world opens. A DELAY makes it wait that many ticks first. |
| **Looping Core** | teal | Runs again and again while powered (or always), every DELAY ticks. There are 20 ticks a second, so 20 means once a second. |
| **Linked Core** | violet | Runs straight after the core that points into it. Cores make chains: each points the way its arrow shows. A Linked Core set to IF THE LAST WORKED only runs if the core before it succeeded. |

Get them from the creative catalog, or with `/give command_core`, `/give looping_core` and `/give linked_core`. A core faces the way you were looking when you placed it, and its arrow shows where the chain goes next. A chain can be up to 64 cores long. A chain that loops back runs each core once.

## The editor

Use a core in creative to open the editor. It holds up to **32,000 characters**, so commands can be as long as you like.

![The editor](../screenshots/command-core-editor.png)

- **MODE:** COMMANDS (one command per line) or RBISCRIPT (a whole program).
- **POWER:** MARSHDUST (runs when powered) or ALWAYS ON.
- **IF THE LAST WORKED / RUN EVERY TIME:** for Linked Cores.
- **RUN NOW:** tries it straight away. The result shows at the bottom.
- **DELAY:** the delay in ticks.
- Keys: arrows, Home/End, Page Up/Down, Enter for a new line, Tab for two spaces, Ctrl+V to paste, Ctrl+C to copy everything, Ctrl+X to cut everything. Esc or DONE saves.
- Small letters show smaller than capitals, so you can see the case of RBIScript code.

## Writing commands

- One command per line. The slash is optional.
- Lines starting with `#` are notes.
- End a line with `\` and it carries on to the next, for very long commands.
- `~`, `~1` and `~-2` are places relative to the core. In one command they count x, then y, then z. So `/setblock ~ ~3 ~ marshintine:lantern` sets a block three above the core.
- `@here` is the core's own place: `/tp @here`.
- Any line that answers with "unknown", "invalid" or "no ..." marks the run as failed. The rest of the lines still run.

Example:

```
# the welcome at the croft door
/time day
/weather clear
/summonitem broadsword 1 name "Old Morag" ench sharpness=5,unbreaking=3 at ~ ~2 ~
/fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 \
  marshintine:highland_bricks
```

## Detailed items: /summonitem

`/summonitem ITEM [COUNT] [name "TEXT"] [ench KEY=LEVEL,KEY=LEVEL] [at X Y Z]`

- Gives an item with its own name and any enchantments, at levels past the normal maximum if you like (up to 255).
- With `at`, the item drops at a place instead of going into your bag.
- Combined with Named Wares (v0.1.194), a resource pack can even give it its own picture.
- It works in chat too, and it's a cheat, so it's off in Single Life.

## RBIScript in a core

Switch MODE to RBISCRIPT and the core runs the text as an RBIScript program. It runs in the same engine as data packs, with the same sandbox, so a core script can't touch your files, the network or other programs.
- `core_x`, `core_y` and `core_z` give the core's place.
- `game` gives the game: blocks, items, chat, particles, sounds, mobs and so on.
- Anything you `print()` shows as the result.

```
var n = 0
for dx in range(-2, 3) {
  game.set_block(core_x + dx, core_y + 2, core_z, "marshintine:lantern")
  n = n + 1
}
print("hung " + str(n) + " lanterns")
```

A script that runs for more than a quarter of a second is stopped and reported, so an endless loop can't freeze the game. Cores then wait until `/reload`.

## Where it's saved

Cores keep their settings in the realm's `data/cores.txt`. Pistons can't move them, so a core never loses its commands. Breaking one (in creative) removes its settings with it.
