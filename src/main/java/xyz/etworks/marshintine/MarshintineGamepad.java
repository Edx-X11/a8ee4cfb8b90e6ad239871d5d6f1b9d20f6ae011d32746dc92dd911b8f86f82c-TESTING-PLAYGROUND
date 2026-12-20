package xyz.etworks.marshintine;

import org.lwjgl.glfw.*;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Gamepad support through GLFW's standard gamepad mapping (Alpha v0.1.12): Xbox, PlayStation, Switch Pro and most
 * other controllers GLFW knows. Plug it in at any time; the first connected gamepad is used.
 * <pre>
 *   Left stick   walk              Right stick  look (speed in Options > Accessibility)
 *   A / Cross    jump              B / Circle   sneak (in menus: back)
 *   RT           attack / break    LT           use / place
 *   LB / RB      hotbar left/right Y / Triangle inventory
 *   L3           sprint            R3           third person (F5)
 *   Start        pause             Back/Select  chat (T)
 *   D-pad down   drop item         D-pad up     social (F6)
 * </pre>
 * In menus the left stick moves the pointer, A clicks, X right-clicks and B goes back. Everything goes through the
 * same callbacks and {@link GameOptions#isDown} as the keyboard and mouse, so rebinding and every screen keep working.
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
    public static String connectedName() { return jid >= 0 ? name : ""; }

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
        return switch (k) {
            case FORWARD -> ly < -WALK;
            case BACK -> ly > WALK;
            case LEFT -> lx < -WALK;
            case RIGHT -> lx > WALK;
            case JUMP -> now[GLFW_GAMEPAD_BUTTON_A];
            case SNEAK -> now[GLFW_GAMEPAD_BUTTON_B];
            case SPRINT -> now[GLFW_GAMEPAD_BUTTON_LEFT_THUMB];
            default -> false;
        };
    }

    /** Whether the trigger standing in for a mouse button is held (0 = left via RT, 1 = right via LT). */
    public static boolean mouseHeld(int button) {
        if (jid < 0 || !GameOptions.gamepad) return false;
        return button == GLFW_MOUSE_BUTTON_LEFT ? rt > TRIGGER : button == GLFW_MOUSE_BUTTON_RIGHT && lt > TRIGGER;
    }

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
        if (jid < 0 || !glfwJoystickPresent(jid)) { if (scanTimer > 0) return; scanTimer = 1.0; find(); if (jid < 0) return; System.out.println("[GAMEPAD] using " + name); }
        if (state == null) state = GLFWGamepadState.create();
        if (!glfwGetGamepadState(jid, state)) return;
        grabCallbacks(window);
        System.arraycopy(now, 0, before, 0, now.length);
        for (int b = 0; b < now.length; b++) now[b] = state.buttons(b) == GLFW_PRESS;
        lx = deadzone(state.axes(GLFW_GAMEPAD_AXIS_LEFT_X)); ly = deadzone(state.axes(GLFW_GAMEPAD_AXIS_LEFT_Y));
        rx = deadzone(state.axes(GLFW_GAMEPAD_AXIS_RIGHT_X)); ry = deadzone(state.axes(GLFW_GAMEPAD_AXIS_RIGHT_Y));
        lt = (state.axes(GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) + 1f) * 0.5f; rt = (state.axes(GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) + 1f) * 0.5f;
        boolean inGame = app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.cursorLocked;
        boolean rtDown = rt > TRIGGER, ltDown = lt > TRIGGER;
        if (inGame) {
            float speed = lookSpeed(GameOptions.gamepadLook) * dt;
            float sx = rx * Math.abs(rx), sy = ry * Math.abs(ry);   // a curve: fine aiming near the centre
            app.yaw = (app.yaw + sx * speed) % 360f;
            app.pitch = Math.max(-89f, Math.min(89f, app.pitch + sy * speed * (GameOptions.invertMouseY ? -1 : 1)));
            if (rtDown != rtWas) mouse(window, GLFW_MOUSE_BUTTON_LEFT, rtDown ? GLFW_PRESS : GLFW_RELEASE);
            if (ltDown != ltWas) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, ltDown ? GLFW_PRESS : GLFW_RELEASE);
            if (pressed(GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, 1);
            if (pressed(GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, -1);
            if (pressed(GLFW_GAMEPAD_BUTTON_Y)) tapBound(window, GameOptions.Key.INVENTORY);
            if (pressed(GLFW_GAMEPAD_BUTTON_DPAD_DOWN)) tapBound(window, GameOptions.Key.DROP);
            if (pressed(GLFW_GAMEPAD_BUTTON_RIGHT_THUMB)) tapBound(window, GameOptions.Key.PERSPECTIVE);
            if (pressed(GLFW_GAMEPAD_BUTTON_DPAD_UP)) tapBound(window, GameOptions.Key.SOCIAL);
            if (pressed(GLFW_GAMEPAD_BUTTON_BACK)) tapBound(window, GameOptions.Key.CHAT);
        } else {
            // Menus: the left stick (or right stick) drives the pointer
            float mx = lx != 0 ? lx : rx, my = ly != 0 ? ly : ry;
            if (mx != 0 || my != 0) {
                double[] cx = new double[1], cy = new double[1]; int[] ww = new int[1], wh = new int[1];
                glfwGetCursorPos(window, cx, cy); glfwGetWindowSize(window, ww, wh);
                double step = 900.0 * dt;
                double nx = Math.max(0, Math.min(ww[0] - 1, cx[0] + mx * Math.abs(mx) * step)), ny = Math.max(0, Math.min(wh[0] - 1, cy[0] + my * Math.abs(my) * step));
                glfwSetCursorPos(window, nx, ny);
                if (cursorCb != null) cursorCb.invoke(window, nx, ny);
            }
            if (pressed(GLFW_GAMEPAD_BUTTON_A)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS);
            if (released(GLFW_GAMEPAD_BUTTON_A)) mouse(window, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE);
            if (pressed(GLFW_GAMEPAD_BUTTON_X)) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_PRESS);
            if (released(GLFW_GAMEPAD_BUTTON_X)) mouse(window, GLFW_MOUSE_BUTTON_RIGHT, GLFW_RELEASE);
            if (pressed(GLFW_GAMEPAD_BUTTON_B) || (pressed(GLFW_GAMEPAD_BUTTON_Y) && app.menu.screen != BetaMenuSystem.Screen.TITLE)) tap(window, GLFW_KEY_ESCAPE);
            if (pressed(GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, 1);
            if (pressed(GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) && scrollCb != null) scrollCb.invoke(window, 0, -1);
        }
        if (pressed(GLFW_GAMEPAD_BUTTON_START)) tap(window, GLFW_KEY_ESCAPE);
        rtWas = rtDown; ltWas = ltDown;
    }
}
