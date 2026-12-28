# Playing with a Controller

*Alpha v0.1.184, the Controller Overhaul. Controllers have worked since v0.1.12; this release adds layouts, rebinding, button names, analog walking and a page of options.*

Plug in an Xbox, PlayStation, Switch Pro or other controller at any time. The first one GLFW knows is used. When it connects, chat says its name and which button names it will use.

## The Classic layout

| Input | In the world | In menus |
|---|---|---|
| Left stick | walk (tilt a little to creep) | move the pointer |
| Right stick | look | scroll lists |
| D-pad | down: drop · up: social · left: pick block | step the pointer one slot at a time |
| A / Cross | jump | click |
| B / Circle | sneak | back |
| X / Square | (free) | right-click |
| Y / Triangle | inventory | close the inventory |
| LB / L1, RB / R1 | previous / next hotbar slot | scroll |
| LT / L2 | use / place | |
| RT / R2 | attack / break | |
| L3 / R3 | sprint / camera view | |
| Start / Options | pause | back |
| Back / View / Create | chat | |

## Layouts

Pick one with **Options → Controls → Controller… → Layout**.

- **Classic**: the table above.
- **Southpaw**: the same buttons, with the sticks swapped (walk with the right stick, look with the left).
- **Bumpers**: attack on RB and use on LB, with the hotbar moved to the triggers.
- **Custom**: your own. Click an action on the Controller page, then press the button you want for it. If another action already had that button, the two swap, so no button ever does two things. Escape (or Done) cancels a rebind that is waiting. Start and the Guide button can't be rebound. Start always pauses.

**Reset buttons** goes back to Classic.

## How the sticks feel

| Option | What it does |
|---|---|
| Look speed | how fast the right stick turns you (60° to 380° a second at full tilt) |
| Up and down | vertical look speed, as a share of the side-to-side speed (25%–150%, default 75%) |
| Dead zone | how far a stick must tilt before it counts (5%–40%). The dead zone is round, so diagonals aren't sticky. |
| Aim curve | **Linear**, **Smooth** (default) or **Precise**. Smooth and Precise slow small tilts for fine aim, and still reach full speed. |
| Invert look (pad) | flips up and down for the controller only. It stacks with the mouse's own invert. |
| Menu pointer speed | how fast the left stick moves the pointer in menus |

Walking is analog: half a tilt is half speed. The keyboard still wins whenever a movement key is held.

## Button prompts

With **Button prompts** on and a controller in use, small badges beside the hotbar show the buttons for the previous and next slot. Badges in the bottom-right corner show attack, use, your pack and jump. Each badge uses your pad's own button names and colours (A in green on Xbox, Cross in blue on PlayStation), and it follows your layout and binds.

## Saved settings

Everything goes in `options.properties` as `gamepad.*` keys: `gamepad.layout`, `gamepad.bind.<action>`, `gamepad.deadzone`, `gamepad.lookY`, `gamepad.pointer`, `gamepad.curve`, `gamepad.invertY` and `gamepad.prompts`. An older options file gives the Classic layout. Values that are out of range are clamped.

## Limits

GLFW has no rumble and no gyro, so neither is supported yet. Only the first connected controller is used.

![The Controller page](../screenshots/c184_opts_pad.png)
![Prompts with a DualSense](../screenshots/c184_padhudps_padps.png)
