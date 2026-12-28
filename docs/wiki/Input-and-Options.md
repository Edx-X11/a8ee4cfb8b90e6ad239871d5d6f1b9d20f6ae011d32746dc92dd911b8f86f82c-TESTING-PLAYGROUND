# Input and Options

How Marshintine reads the keyboard, mouse, touchpad and gamepad, and how options are stored. Current as of v0.1.27.

## Options file
`GameOptions` holds every option as a static field with a default. `options.properties` sits next to the game
(UTF-8, `key=value`, sorted). Loading starts from `resetAll()`, then reads each key with a range check: a missing,
empty or broken value keeps its default, so a hand-edited file can never stop the game. Saving writes a temp file
and moves it into place (atomic where the file system allows). `apply()` pushes values into the engine switches
and makes no GL or GLFW calls. Changes that need the main thread set a flag the game loop picks up:
`vsyncDirty`, `remeshRequested` and `rawMouseDirty`.

| Group | Keys (examples) |
|---|---|
| Video | `fov`, `renderDistance`, `video.aoMode`, `video.lightingQuality`, `maxFps`, `vsync` |
| Audio | `volume.master`, `volume.music`, `volume.blocks`, `volume.mobs`, `volume.weather` |
| Controls | `mouseSensitivity`, `invertMouseY`, `autoJump`, `controls.toggleSneak`, `controls.toggleSprint`, `controls.toggleAttack`, `controls.ctrlClickUse`, `controls.rawMouse`, `controls.scrollSensitivity` (0.25..3), `controls.invertScroll` |
| Accessibility | `uiScale`, `access.subtitles`, `access.colorblind`, `gamepad.enabled`, `gamepad.look`, `fx.damageTilt`, `hud.showHand` |
| Bindings | `key.<action>` = binding code |

## Bindings
`GameOptions.Key` lists 32 actions in a fixed enum order (new actions are only ever appended). Each has a
`defaultCode` and a `code`. A binding code is either:

- **0..7**: a mouse button (`GLFW_MOUSE_BUTTON_1..8`), or
- **32..`GLFW_KEY_LAST`**: a keyboard key.

Anything else in the file falls back to the default (`MarshintineControls.validCode`). Older options files, which
only had keyboard bindings, load unchanged; the new actions take their defaults.

| Actions | Defaults |
|---|---|
| Movement | W A S D, Space, Left Shift (sneak), Left Ctrl (sprint) |
| Attack / Break, Use / Place, Pick Block | left, right and middle mouse button |
| Inventory, Drop | E, Q |
| Chat, Command | T, / |
| Perspective, Zoom | F5, F4 |
| Recipe Journal, Compendium, Statistics, Social | J, L, K, F6 |
| Hotbar 1..9 | 1..9 |
| Debug, Hide HUD, Screenshot | F3, F1, F2 |

## The controls layer (`MarshintineControls`)
The click code in `MarshintineInputHandler` was written against the left, right and middle mouse buttons. Rather
than rewrite it, v0.1.27 puts a layer in front of it:

1. The old mouse handler becomes `mouseInner` and the old key handler becomes `keyInner`. They are stored in
   `MarshintineControls.inner` / `keyInner` as plain-Java interfaces (`MouseSink`, `KeySink`), so the layer can be
   unit tested without LWJGL natives.
2. The installed GLFW mouse callback works out `play` (in game, cursor captured, no options, social or stats
   screen open) and calls `MarshintineControls.mouseEvent(play, ...)`:
   - a pending rebind takes the button first (`MarshintineSettingsScreen.captureMouse`);
   - outside `play`, or for an injected event, the physical button goes straight through (menus always see real
     buttons, so no binding can lock a player out);
   - in `play`, the button becomes a **logical** button: left = attack, right = use, middle = pick, according to
     the bindings; a button bound to any other action is sent to the key handler with the button as the key code;
     an unbound button does nothing.
3. The key callback calls `keyAction(play, ...)`: a key bound to attack, use or pick sends that logical mouse
   event and is consumed. Fixed keys elsewhere in the handler compare against `GameOptions.Key.X.code`.
4. Events the game injects itself (gamepad triggers and buttons, keyboard actions) set `synthetic`, which marks
   them as already logical.

Held state is read through the layer too: `attackHeld(window)` for mining, `useHeld(window)` for blocking and
the spyglass, `GameOptions.isDown(window, key)` (which calls `MarshintineControls.down`) for movement.

### Touchpad helpers
| Option | How it works |
|---|---|
| Break: tap to toggle | the attack press flips `attackLatch`; the release is ignored; the second tap stops mining without a swing. `releaseMouseLatches()` runs every tick that the world does not have the mouse. |
| Ctrl+Click as Use | a left press with Ctrl held becomes a use press and sets `ctrlUse`, so its release is a use release and `attackHeld` ignores that left button. On by default on macOS. |
| Toggle sneak / sprint | `toggleHook` flips a latch on each press of the bound key or button; pausing keeps the latch. |
| Scroll | `scrollSteps(yoff)` multiplies by speed and direction and adds to an accumulator; whole steps come out, the rest carries over and is dropped when the direction changes. A mouse notch (1.0) is one slot; ten touchpad steps of 0.1 are one slot. |
| Raw mouse input | `GLFW_RAW_MOUSE_MOTION` when `glfwRawMouseMotionSupported()`. |

## Options screens
`MarshintineSettingsScreen` lays out each page as a list of widgets (buttons and sliders) recomputed every frame
from the current values, so labels never go stale. Pages: Main, Video, RBIFlickers, Effects, Audio, Controls,
Key Binds and Accessibility. Key Binds shows `BIND_ORDER` (movement and actions first, then the hotbar and screen
keys), 20 to a page, and marks a code used by two actions with `(TWICE)`. The menu font is upper case and has no
`=` or `*`, so labels avoid them.

## Gamepad
`MarshintineGamepad` polls the first connected gamepad each frame and turns it into the same events:
the triggers are mouse buttons (marked `synthetic`), the face and shoulder buttons tap whatever key or button the
matching action is bound to (`tapBound`), and the right stick turns the camera.

Since v0.1.184 which button does what comes from `MarshintinePadBinds` (layouts, custom binds, button names by pad family, dead zone and aim curves), and the left stick walks with analog speed through `MarshintineGamepad.move()`. See [Playing with a Controller](Controller.md).

## Tests
`V0127ControlsTest`: defaults, remapping (left-handed swap, keyboard break and place, side buttons, Ctrl+Click,
gamepad after a rebind), toggles and latches, scroll arithmetic, save and load (including broken values and old
files), and source checks that the callbacks and held-state reads go through the layer.

## Inventory mouse controls (v0.1.153)

The inventory works like the Mouse Tweaks mod, in our own version:

- **Left-drag with a stack:** spreads it evenly over every slot you pass over, as in newer Minecraft. The counts update as you drag, and anything left over stays on your cursor.
- **Pick up a stack and drag over its like:** gathers those stacks onto your cursor, up to a full stack.
- **Right-drag:** drops one item in each slot. The slot you pressed on doesn't get a second one.
- **Shift-drag:** moves every stack you pass over to the other side.
- **Wheel over a slot:** down sends one item across (onto a matching stack first, then a free slot). Up pulls one matching item back. If there's no matching item to pull, it picks items up onto your cursor as before.
  - In a chest, the two sides are the chest and your inventory.
  - Elsewhere, they're the hotbar and the main rows.

Enchanted, worn, dyed or written items are never split or moved by the wheel, so they keep their tags. The two options `gui.mouseTweaks` and `gui.wheelTweak` (**Drag Tweaks** and **Wheel Moves Items** in Controls) switch these off.
