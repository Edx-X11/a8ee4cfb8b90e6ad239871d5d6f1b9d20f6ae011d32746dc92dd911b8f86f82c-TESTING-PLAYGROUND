package xyz.etworks.marshintine;

import static org.lwjgl.glfw.GLFW.*;

/**
 * v0.1.27 controls layer: every action can be bound to a keyboard key or a mouse button, and the
 * game reads actions through here instead of asking GLFW about fixed buttons.
 *
 * <ul>
 *   <li>Attack / Break, Use / Place and Pick Block are ordinary {@link GameOptions.Key} bindings. A
 *   binding code 0..7 is a mouse button, 32 and up is a keyboard key.</li>
 *   <li>In-game mouse events are turned into the logical button (left = attack, right = use, middle =
 *   pick) before the old click code sees them, so all of that code keeps working unchanged. A
 *   keyboard key bound to one of the three actions sends the same logical event.</li>
 *   <li>Touchpad helpers: Ctrl+Click as Use (on by default on macOS, where a trackpad has one button),
 *   toggle-to-break (tap once to start mining, tap again to stop), toggle sneak and sprint, and a
 *   scroll accumulator so a touchpad's many small scroll steps no longer spin the hotbar.</li>
 * </ul>
 * Menus always get the physical buttons, so a rebind can never lock you out of a screen.
 */
public final class MarshintineControls {
    private MarshintineControls() {}

    public static final int LOGICAL_ATTACK = GLFW_MOUSE_BUTTON_LEFT, LOGICAL_USE = GLFW_MOUSE_BUTTON_RIGHT, LOGICAL_PICK = GLFW_MOUSE_BUTTON_MIDDLE;

    /** The old mouse-button handler; the installed GLFW callback feeds it logical buttons. */
    public static MouseSink inner;
    /** The key handler: a mouse button bound to a keyboard action (perspective, inventory, hotbar...) is sent here. */
    public static KeySink keyInner;

    /** Plain-Java stand-ins for the GLFW callback types (those load native code; these can be unit tested). */
    @FunctionalInterface public interface MouseSink { void invoke(long window, int button, int action, int mods); }
    @FunctionalInterface public interface KeySink { void invoke(long window, int key, int scancode, int action, int mods); }
    /** True while an event is being injected (gamepad, keyboard action): it is already logical. */
    public static boolean synthetic;

    static boolean sneakLatch, sprintLatch, attackLatch, ctrlUse;
    private static double scrollAcc;

    public static boolean isMouseCode(int code) { return code >= GLFW_MOUSE_BUTTON_1 && code <= GLFW_MOUSE_BUTTON_LAST; }

    /** A binding code the options file may hold: a mouse button or a real key. */
    public static boolean validCode(int code) { return isMouseCode(code) || (code >= GLFW_KEY_SPACE && code <= GLFW_KEY_LAST); }

    /** The physical state of a binding (key or mouse button). */
    public static boolean rawDown(long window, int code) {
        if (window == 0L) return false;
        if (isMouseCode(code)) return glfwGetMouseButton(window, code) == GLFW_PRESS;
        if (code < GLFW_KEY_SPACE) return false;
        return glfwGetKey(window, code) == GLFW_PRESS;
    }

    /** Logical button for a binding code, or -1 when the code is not bound to attack, use or pick. */
    public static int logicalForCode(int code) {
        if (code == GameOptions.Key.ATTACK.code) return LOGICAL_ATTACK;
        if (code == GameOptions.Key.USE.code) return LOGICAL_USE;
        if (code == GameOptions.Key.PICK.code) return LOGICAL_PICK;
        return -1;
    }

    /** Logical button a physical in-game mouse event stands for, or -1 to ignore it. */
    public static int logicalForMouse(int button, int action, int mods) {
        if (synthetic) return button;
        if (button == GLFW_MOUSE_BUTTON_LEFT && GameOptions.ctrlClickUse) {
            if (action == GLFW_PRESS && (mods & GLFW_MOD_CONTROL) != 0) { ctrlUse = true; return LOGICAL_USE; }
            if (action == GLFW_RELEASE && ctrlUse) { ctrlUse = false; return LOGICAL_USE; }
        }
        return logicalForCode(button);
    }

    /**
     * The installed GLFW mouse callback. {@code play} is true when the world has the mouse (in game,
     * cursor captured, no overlay screen open); only then are buttons remapped.
     */
    public static void mouseEvent(boolean play, long win, int button, int action, int mods) {
        if (inner == null) return;
        if (MarshintineSettingsScreen.captureMouse(button, action)) return;
        if (!play || synthetic) { inner.invoke(win, button, action, mods); return; }
        int logical = logicalForMouse(button, action, mods);
        if (logical < 0) {   // not attack/use/pick: maybe a key action lives on this button
            if (keyInner != null && boundToKeyAction(button)) keyInner.invoke(win, button, 0, action, mods);
            return;
        }
        deliver(win, logical, action, mods);
    }

    /** A keyboard key bound to attack, use or pick: returns true when it was consumed. */
    public static boolean keyAction(boolean play, long win, int key, int action, int mods) {
        if (!play || action == GLFW_REPEAT) return false;
        int logical = logicalForCode(key);
        if (logical < 0) return false;
        deliver(win, logical, action, mods);
        return true;
    }

    /** True when some action other than attack / use / pick is bound to this code. */
    public static boolean boundToKeyAction(int code) {
        for (GameOptions.Key k : GameOptions.Key.values())
            if (k.code == code && k != GameOptions.Key.ATTACK && k != GameOptions.Key.USE && k != GameOptions.Key.PICK) return true;
        return false;
    }

    private static void deliver(long win, int logical, int action, int mods) {
        if (logical == LOGICAL_ATTACK && GameOptions.toggleAttack) {
            if (action != GLFW_PRESS) return;            // toggle-to-break: the release does nothing
            attackLatch = !attackLatch;
            if (!attackLatch) return;                    // the second tap only stops mining
        }
        boolean was = synthetic; synthetic = true;
        try { inner.invoke(win, logical, action, mods); } finally { synthetic = was; }
    }

    /** Key press hook for toggle sneak / sprint (call for every key and mouse press in game). */
    public static void toggleHook(int code, int action) {
        if (action != GLFW_PRESS) return;
        if (GameOptions.toggleSneak && code == GameOptions.Key.SNEAK.code) sneakLatch = !sneakLatch;
        if (GameOptions.toggleSprint && code == GameOptions.Key.SPRINT.code) sprintLatch = !sprintLatch;
    }

    /** Drops the mining latch and a held Ctrl+Click (a screen opened or the cursor was freed); sneak/sprint toggles stay. */
    public static void releaseMouseLatches() { attackLatch = false; ctrlUse = false; }

    /** Clears every latch (called when a screen opens or the world is left). */
    public static void clearLatches() { sneakLatch = false; sprintLatch = false; attackLatch = false; ctrlUse = false; scrollAcc = 0; }

    /** Is a movement binding held, with the toggle options applied. */
    public static boolean down(long window, GameOptions.Key k) {
        if (k == GameOptions.Key.SNEAK && GameOptions.toggleSneak) return sneakLatch || MarshintineGamepad.keyDown(k);
        if (k == GameOptions.Key.SPRINT && GameOptions.toggleSprint) return sprintLatch || MarshintineGamepad.keyDown(k);
        return rawDown(window, k.code) || MarshintineGamepad.keyDown(k);
    }

    /** Attack / Break held: the binding, the toggle latch, or the gamepad trigger. */
    public static boolean attackHeld(long window) {
        if (GameOptions.toggleAttack && attackLatch) return true;
        boolean raw = rawDown(window, GameOptions.Key.ATTACK.code);
        if (raw && ctrlUse && GameOptions.Key.ATTACK.code == GLFW_MOUSE_BUTTON_LEFT) raw = false;   // that left press is a Ctrl+Click use
        return (raw && !GameOptions.toggleAttack) || MarshintineGamepad.mouseHeld(GLFW_MOUSE_BUTTON_LEFT);
    }

    /** Use / Place held: the binding, a Ctrl+Click, or the gamepad trigger. */
    public static boolean useHeld(long window) {
        return rawDown(window, GameOptions.Key.USE.code) || ctrlUse || MarshintineGamepad.mouseHeld(GLFW_MOUSE_BUTTON_RIGHT);
    }

    /**
     * Hotbar steps for a scroll event. Touchpads send many fractional steps; these add up until they
     * make a whole step, so the hotbar moves one slot per notch on a mouse and smoothly on a pad.
     * Positive = towards slot 1 (scrolling up), as before.
     */
    public static int scrollSteps(double yoff) {
        double v = yoff * GameOptions.scrollSensitivity * (GameOptions.invertScroll ? -1 : 1);
        if (v == 0) return 0;
        if (scrollAcc != 0 && Math.signum(scrollAcc) != Math.signum(v)) scrollAcc = 0;   // direction changed
        scrollAcc += v;
        int steps = (int) scrollAcc;                       // toward zero
        scrollAcc -= steps;
        return Math.max(-9, Math.min(9, steps));
    }

    private static double listAcc;
    /** Rows (or items) for a scroll event in a list: whole steps only, so a touchpad does not race through. Positive = up. */
    public static int listSteps(double yoff) {
        if (yoff == 0 || !Double.isFinite(yoff)) return 0;
        if (listAcc != 0 && Math.signum(listAcc) != Math.signum(yoff)) listAcc = 0;
        listAcc += yoff;
        int steps = (int) listAcc;
        listAcc -= steps;
        return Math.max(-64, Math.min(64, steps));
    }

    /** Raw (unaccelerated) mouse motion where the platform has it; touchpads usually want it off. */
    public static void applyRawMouse(long window) {
        if (window == 0L) return;
        try { if (glfwRawMouseMotionSupported()) glfwSetInputMode(window, GLFW_RAW_MOUSE_MOTION, GameOptions.rawMouse ? GLFW_TRUE : GLFW_FALSE); }
        catch (Throwable ignored) { }
    }

    /** True on macOS, where Ctrl+Click as Use is on by default. */
    public static boolean isMac() { return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac"); }

    /** Display name for a mouse binding. */
    public static String mouseName(int code) {
        return switch (code) {
            case GLFW_MOUSE_BUTTON_LEFT -> "LEFT CLICK";
            case GLFW_MOUSE_BUTTON_RIGHT -> "RIGHT CLICK";
            case GLFW_MOUSE_BUTTON_MIDDLE -> "MIDDLE CLICK";
            default -> "MOUSE " + (code + 1);
        };
    }
}
