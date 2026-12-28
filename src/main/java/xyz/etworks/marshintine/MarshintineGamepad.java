package xyz.etworks.marshintine;

import org.lwjgl.glfw.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Gamepad support through GLFW's standard gamepad mapping (Alpha v0.1.12; overhauled in v0.1.184): Xbox, PlayStation,
 * Switch Pro and most other controllers GLFW knows. Plug it in at any time; the first connected gamepad is used.
 * <pre>
 *   Left stick   walk (analog: tilt a little to creep)      Right stick  look (curve, speeds and invert in Options)
 *   A / Cross    jump              B / Circle   sneak (in menus: back)
 *   RT           attack / break    LT           use / place
 *   LB / RB      hotbar left/right Y / Triangle inventory
 *   L3           sprint            R3           camera view
 *   Start        pause             Back/Select  chat
 *   D-pad down   drop item         D-pad up     social          D-pad left  pick block
 * </pre>
 * Every action but pause can be rebound, or a layout chosen (Southpaw, Bumpers): see {@link MarshintinePadBinds}. In
 * menus the left stick moves the pointer, the D-pad steps it a slot at a time, the right stick scrolls, A clicks, X
 * right-clicks and B goes back. Everything goes through the same callbacks and {@link GameOptions#isDown} as the
 * keyboard and mouse, so rebinding and every screen keep working.
 */
public final class MarshintineGamepad {
    private MarshintineGamepad() {}

    public static final float DEADZONE = 0.18f, TRIGGER = 0.45f, WALK = 0.35f;
    static int jid = -1;
    static String name = "";
    static final boolean[] now = new boolean[GLFW_GAMEPAD_BUTTON_LAST + 1], before = new boolean[GLFW_GAMEPAD_BUTTON_LAST + 1];
    static float lx, ly, rx, ry, lt, rt;
    static boolean ltWas, rtWas;
    private static GLFWGamepadState state;
    private static GLFWKeyCallback keyCb;
    private static GLFWMouseButtonCallback mouseCb;
    private static GLFWCursorPosCallback cursorCb;
    private static GLFWScrollCallback scrollCb;
    private static double scanTimer;

    /** The connected gamepad's name, or "" when none is in use. */
    public static String connectedName() { return jid >= 0 ? name : showcasePad; }
    /** Showcase shots only: a pretend controller, so the options page and the prompts can be pictured without one plugged in. */
    public static String showcasePad = "";

    /** A stick value with the dead zone removed and the rest rescaled to 0..1 (pure, for tests). */
    public static float deadzone(float v) {
        float a = Math.abs(v);
        if (a < DEADZONE) return 0f;
        return Math.signum(v) * Math.min(1f, (a - DEADZONE) / (1f - DEADZONE));
    }

    /** Degrees a second for full right-stick tilt at the given look-speed setting (pure). */
    public static float lookSpeed(float setting) { return 60f + 320f * Math.max(0f, Math.min(1f, setting)); }

    /** Whether a bound action is held on the gamepad (movement keys, jump, sneak, sprint). */
    public static boolean keyDown(GameOptions.Key k) {
        if (jid < 0 || !GameOptions.gamepad) return false;
        float wx = MarshintinePadBinds.sticksSwapped() ? rx : lx, wy = MarshintinePadBinds.sticksSwapped() ? ry : ly;
        return switch (k) {
            case FORWARD -> wy < -WALK;
            case BACK -> wy > WALK;
            case LEFT -> wx < -WALK;
            case RIGHT -> wx > WALK;
            case JUMP -> held(MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP));
            case SNEAK -> held(MarshintinePadBinds.input(MarshintinePadBinds.Action.SNEAK));
            case SPRINT -> held(MarshintinePadBinds.input(MarshintinePadBinds.Action.SPRINT));
            default -> false;
        };
    }
    /** v0.1.184: whether an input (button or trigger) is held. */
    static boolean held(int in) {
        if (in == MarshintinePadBinds.LT) return lt > TRIGGER;
        if (in == MarshintinePadBinds.RT) return rt > TRIGGER;
        return in >= 0 && in < now.length && now[in];
    }
    static boolean heldBefore(int in) {
        if (in == MarshintinePadBinds.LT) return ltWas;
        if (in == MarshintinePadBinds.RT) return rtWas;
        return in >= 0 && in < before.length && before[in];
    }
    static boolean pressedIn(int in) { return held(in) && !heldBefore(in); }
    static boolean pressed(MarshintinePadBinds.Action a) { return pressedIn(MarshintinePadBinds.input(a)); }

    /** Whether the input standing in for a mouse button is held (left: attack, right: use, middle: pick). */
    public static boolean mouseHeld(int button) {
        if (jid < 0 || !GameOptions.gamepad) return false;
        if (button == GLFW_MOUSE_BUTTON_LEFT) return held(MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK));
        if (button == GLFW_MOUSE_BUTTON_RIGHT) return held(MarshintinePadBinds.input(MarshintinePadBinds.Action.USE));
        return false;
    }

    /** v0.1.184: analog walking: {forward, strafe}, each -1..1 with a radial dead zone, or null when the walk stick rests. */
    public static double[] move() {
        if (jid < 0 || !GameOptions.gamepad) return null;
        float x = MarshintinePadBinds.sticksSwapped() ? rawRx : rawLx, y = MarshintinePadBinds.sticksSwapped() ? rawRy : rawLy;
        float[] v = MarshintinePadBinds.radial(x, y, GameOptions.gamepadDeadzone);
        if (v[0] == 0 && v[1] == 0) return null;
        return new double[]{-v[1], v[0]};
    }
    /** The family of the pad in use (for button names), Generic when none. */
    public static MarshintinePadBinds.Family family() { return jid >= 0 ? MarshintinePadBinds.familyOf(name) : !showcasePad.isEmpty() ? MarshintinePadBinds.familyOf(showcasePad) : MarshintinePadBinds.Family.GENERIC; }
    /** v0.1.184: set by the options screen to rebind an action with the next button pressed. */
    public static MarshintinePadBinds.Action awaiting = null;
    static float rawLx, rawLy, rawRx, rawRy;
    static String announced = "";

    private static void find() {
        jid = -1; name = "";
        for (int j = GLFW_JOYSTICK_1; j <= GLFW_JOYSTICK_LAST; j++) {
            if (glfwJoystickPresent(j) && glfwJoystickIsGamepad(j)) { jid = j; String n = glfwGetGamepadName(j); name = n == null ? "Gamepad" : n; return; }
        }
    }

    private static void grabCallbacks(long window) {
        if (keyCb != null) return;
        keyCb = glfwSetKeyCallback(window, null); glfwSetKeyCallback(window, keyCb);
        mouseCb = glfwSetMouseButtonCallback(window, null); glfwSetMouseButtonCallback(window, mouseCb);
        cursorCb = glfwSetCursorPosCallback(window, null); glfwSetCursorPosCallback(window, cursorCb);
        scrollCb = glfwSetScrollCallback(window, null); glfwSetScrollCallback(window, scrollCb);
    }

    private static boolean pressed(int b) { return now[b] && !before[b]; }
    private static boolean released(int b) { return !now[b] && before[b]; }
    private static void key(long w, int key, int action) { if (keyCb != null) keyCb.invoke(w, key, key >= GLFW_KEY_SPACE ? glfwGetKeyScancode(key) : 0, action, 0); }
    private static void tap(long w, int key) { key(w, key, GLFW_PRESS); key(w, key, GLFW_RELEASE); }
    /** v0.1.27: taps whatever the action is bound to (a key, or a mouse button sent as a logical click). */
    private static void tapBound(long w, GameOptions.Key k) {
        int c = k.code;
        int logical = MarshintineControls.logicalForCode(c);
        if (logical >= 0) { mouse(w, logical, GLFW_PRESS); mouse(w, logical, GLFW_RELEASE); }
        else tap(w, c);   // a key, or a mouse button bound to a key action: the key callback compares codes
    }
    private static void mouse(long w, int button, int action) { if (mouseCb == null) return; boolean was = MarshintineControls.synthetic; MarshintineControls.synthetic = true; try { mouseCb.invoke(w, button, action, 0); } finally { MarshintineControls.synthetic = was; } }   // v0.1.27: already a logical button

    /** Reads the gamepad once a frame and turns it into the game's own input. */
    public static void tick(MarshintineGameApp app, long window, float dt) {
        if (!GameOptions.gamepad) { jid = -1; return; }
        scanTimer -= dt;
        if (jid < 0 || !glfwJoystickPresent(jid)) {
            if (jid >= 0) { jid = -1; app.chat.addMessage("CONTROLLER DISCONNECTED"); announced = ""; }
            if (scanTimer > 0) return; scanTimer = 1.0; find(); if (jid < 0) return;
            System.out.println("[GAMEPAD] using " + name);
            if (!name.equals(announced)) { announced = name; app.chat.addMessage("CONTROLLER: " + name.toUpperCase(java.util.Locale.ROOT) + " (" + family() + " BUTTONS)"); }
        }
        if (state == null) state = GLFWGamepadState.create();
        if (!glfwGetGamepadState(jid, state)) return;
        grabCallbacks(window);
        System.arraycopy(now, 0, before, 0, now.length);
        for (int b = 0; b < now.length; b++) now[b] = state.buttons(b) == GLFW_PRESS;
        rawLx = state.axes(GLFW_GAMEPAD_AXIS_LEFT_X); rawLy = state.axes(GLFW_GAMEPAD_AXIS_LEFT_Y);
        rawRx = state.axes(GLFW_GAMEPAD_AXIS_RIGHT_X); rawRy = state.axes(GLFW_GAMEPAD_AXIS_RIGHT_Y);
        float[] l = MarshintinePadBinds.radial(rawLx, rawLy, GameOptions.gamepadDeadzone), r = MarshintinePadBinds.radial(rawRx, rawRy, GameOptions.gamepadDeadzone);
        lx = l[0]; ly = l[1]; rx = r[0]; ry = r[1];
        lt = (state.axes(GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) + 1f) * 0.5f; rt = (state.axes(GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) + 1f) * 0.5f;
        if (awaiting != null) {   // rebinding from the options screen: the next press, whatever it is, takes the action
            if (released(GLFW_GAMEPAD_BUTTON_A)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE);   // finish the click that chose the action
            for (int in = 0; in < MarshintinePadBinds.INPUTS; in++) if (pressedIn(in)) {
                if (MarshintinePadBinds.bindable(in)) { MarshintinePadBinds.bind(awaiting, in); GameOptions.apply(); SoundEngine.playUiClick(); }
                awaiting = null; break;
            }
            rtWas = rt > TRIGGER; ltWas = lt > TRIGGER; return;
        }
        boolean inGame = app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.cursorLocked;
        int atk = MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK), use = MarshintinePadBinds.input(MarshintinePadBinds.Action.USE);
        if (inGame) {
            float lookX = MarshintinePadBinds.sticksSwapped() ? lx : rx, lookY = MarshintinePadBinds.sticksSwapped() ? ly : ry;
            float speed = lookSpeed(GameOptions.gamepadLook) * dt;
            float sx = MarshintinePadBinds.curve(lookX, GameOptions.gamepadCurve), sy = MarshintinePadBinds.curve(lookY, GameOptions.gamepadCurve);   // a curve: fine aiming near the centre
            boolean invert = GameOptions.invertMouseY ^ GameOptions.gamepadInvertY;
            app.yaw = (app.yaw + sx * speed) % 360f;
            app.pitch = Math.max(-89f, Math.min(89f, app.pitch + sy * speed * GameOptions.gamepadLookY * (invert ? -1 : 1)));
            if (held(atk) != heldBefore(atk)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, held(atk) ? GLFW_PRESS : GLFW_RELEASE);
            if (held(use) != heldBefore(use)) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, held(use) ? GLFW_PRESS : GLFW_RELEASE);
            if (pressed(MarshintinePadBinds.Action.HOTBAR_PREV) && scrollCb != null) scrollCb.invoke(window, 0, 1);
            if (pressed(MarshintinePadBinds.Action.HOTBAR_NEXT) && scrollCb != null) scrollCb.invoke(window, 0, -1);
            if (pressed(MarshintinePadBinds.Action.INVENTORY)) tapBound(window, GameOptions.Key.INVENTORY);
            if (pressed(MarshintinePadBinds.Action.DROP)) tapBound(window, GameOptions.Key.DROP);
            if (pressed(MarshintinePadBinds.Action.PERSPECTIVE)) tapBound(window, GameOptions.Key.PERSPECTIVE);
            if (pressed(MarshintinePadBinds.Action.SOCIAL)) tapBound(window, GameOptions.Key.SOCIAL);
            if (pressed(MarshintinePadBinds.Action.CHAT)) tapBound(window, GameOptions.Key.CHAT);
            if (pressed(MarshintinePadBinds.Action.PICK)) tapBound(window, GameOptions.Key.PICK);
        } else {
            // Menus: the left stick drives the pointer, the D-pad steps it a slot at a time, the right stick scrolls
            double[] cx = new double[1], cy = new double[1]; int[] ww = new int[1], wh = new int[1];
            glfwGetCursorPos(window, cx, cy); glfwGetWindowSize(window, ww, wh);
            double nx = cx[0], ny = cy[0];
            if (lx != 0 || ly != 0) {
                double step = (500.0 + 900.0 * GameOptions.gamepadPointer) * dt;
                nx += lx * Math.abs(lx) * step; ny += ly * Math.abs(ly) * step;
            }
            double slot = 40.0 * MarshintineHiDpi.uiScale();   // one inventory slot, in window points
            if (pressedIn(GLFW_GAMEPAD_BUTTON_DPAD_LEFT)) nx -= slot;
            if (pressedIn(GLFW_GAMEPAD_BUTTON_DPAD_RIGHT)) nx += slot;
            if (pressedIn(GLFW_GAMEPAD_BUTTON_DPAD_UP)) ny -= slot;
            if (pressedIn(GLFW_GAMEPAD_BUTTON_DPAD_DOWN)) ny += slot;
            nx = Math.max(0, Math.min(ww[0] - 1, nx)); ny = Math.max(0, Math.min(wh[0] - 1, ny));
            if (nx != cx[0] || ny != cy[0]) { glfwSetCursorPos(window, nx, ny); if (cursorCb != null) cursorCb.invoke(window, nx, ny); }
            scrollAcc += -ry * dt * 10.0;   // the right stick scrolls lists, about ten lines a second at full tilt
            if (Math.abs(scrollAcc) >= 1 && scrollCb != null) { double n = Math.signum(scrollAcc); scrollCb.invoke(window, 0, n); scrollAcc -= n; }
            if (ry == 0) scrollAcc = 0;
            if (pressed(GLFW_GAMEPAD_BUTTON_A)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS);
            if (released(GLFW_GAMEPAD_BUTTON_A)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE);
            if (pressed(GLFW_GAMEPAD_BUTTON_X)) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_PRESS);
            if (released(GLFW_GAMEPAD_BUTTON_X)) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_RELEASE);
            if (pressed(GLFW_GAMEPAD_BUTTON_B) || (pressed(MarshintinePadBinds.Action.INVENTORY) && app.menu.screen != BetaMenuSystem.Screen.TITLE)) tap(window, GLFW_KEY_ESCAPE);
            if (pressed(GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, 1);
            if (pressed(GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, -1);
        }
        if (pressed(GLFW_GAMEPAD_BUTTON_START)) tap(window, GLFW_KEY_ESCAPE);
        rtWas = rt > TRIGGER; ltWas = lt > TRIGGER;
    }
    /** v0.1.184: whether button prompts show: a pad in use and the option on. */
    public static boolean promptsShown() { return (jid >= 0 || !showcasePad.isEmpty()) && GameOptions.gamepad && GameOptions.gamepadPrompts; }

    /** v0.1.184: small button badges by the hotbar (hotbar left/right) and over it (attack, use, inventory), named for the pad's family. */
    static void renderPrompts(BetaMenuSystem menu, int startX, int startY, int slot, int w, int h) {
        if (!promptsShown()) return;
        MarshintinePadBinds.Family f = family();
        int y = startY + slot / 2 - 9;
        int prev = MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_PREV);
        badge(menu, f, prev, startX - 8 - badgeWidth(MarshintinePadBinds.label(f, prev), ""), y, "");
        badge(menu, f, MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_NEXT), startX + slot * 9 + 8, y, "");
        // the main actions, stacked in the bottom-right corner, right-aligned so they never run off the screen
        MarshintinePadBinds.Action[] acts = {MarshintinePadBinds.Action.ATTACK, MarshintinePadBinds.Action.USE, MarshintinePadBinds.Action.INVENTORY, MarshintinePadBinds.Action.JUMP};
        String[] words = {"ATTACK", "USE", "PACK", "JUMP"};
        int yy = h - 20 - acts.length * 24;
        for (int i = 0; i < acts.length; i++, yy += 24) {
            String nm = MarshintinePadBinds.label(f, MarshintinePadBinds.input(acts[i]));
            badge(menu, f, MarshintinePadBinds.input(acts[i]), w - 12 - badgeWidth(nm, words[i]), yy, words[i]);
        }
    }

    static int badgeWidth(String name, String word) { return Math.max(20, (int) (name.length() * 6.9f) + 10) + (word.isEmpty() ? 0 : 5 + word.length() * 7); }

    /** Draws one rounded-looking badge with the button's name and a word after it; returns the x where it ends. */
    static int badge(BetaMenuSystem menu, MarshintinePadBinds.Family f, int in, int x, int y, String word) {
        String name = MarshintinePadBinds.label(f, in);
        int bw = Math.max(20, (int) (name.length() * 6.9f) + 10);
        int rgb = MarshintinePadBinds.colour(f, in); float[] c = {(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f};
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.05f, 0.05f, 0.06f, 0.6f); BetaMenuSystem.fillRect(x - 1, y - 1, badgeWidth(name, word) + (word.isEmpty() ? 2 : 6), 20);   // a dark backing, words included, so they read over snow or tartan
        glColor4f(c[0] * 0.55f, c[1] * 0.55f, c[2] * 0.55f, 0.95f); BetaMenuSystem.fillRect(x, y, bw, 18);
        glColor4f(c[0], c[1], c[2], 1f); BetaMenuSystem.fillRect(x, y, bw, 2);
        glColor4f(1f, 1f, 1f, 1f); glEnable(GL_TEXTURE_2D);
        menu.drawText(x + 5, y + 5, name, 1.15f, 1f, 1f, 1f);
        int end = x + bw;
        if (!word.isEmpty()) { menu.drawText(end + 5, y + 5, word, 1.15f, 0.92f, 0.9f, 0.86f); end += 5 + word.length() * 7; }
        return end;
    }
    static double scrollAcc;
}
