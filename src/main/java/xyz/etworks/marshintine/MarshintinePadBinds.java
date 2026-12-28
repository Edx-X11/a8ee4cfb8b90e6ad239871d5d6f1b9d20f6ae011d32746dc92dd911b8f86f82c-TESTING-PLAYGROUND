package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Alpha v0.1.184 Controller Overhaul: what each gamepad button does, how it is named on the pad in your hands, and
 * the layouts to choose from. Pure (no GLFW calls), so it is tested without a controller.
 *
 * <ul>
 * <li><b>Inputs</b> are GLFW's fifteen standard buttons, then the two triggers as {@link #LT} and {@link #RT}.</li>
 * <li><b>Families</b>: Xbox, PlayStation and Nintendo pads are told apart by name, so prompts read A / CROSS / B for
 *     the same bottom button.</li>
 * <li><b>Layouts</b>: Classic, Southpaw (the sticks swapped), Bumpers (attack and use on the bumpers, the hotbar on
 *     the triggers) and Custom (every action rebound by hand).</li>
 * </ul>
 */
public final class MarshintinePadBinds {
    private MarshintinePadBinds() {}

    public static final int LT = 15, RT = 16, INPUTS = 17, NONE = -1;

    public enum Action {
        JUMP("JUMP"), SNEAK("SNEAK"), SPRINT("SPRINT"), ATTACK("ATTACK / BREAK"), USE("USE / PLACE"), INVENTORY("INVENTORY"),
        HOTBAR_NEXT("NEXT SLOT"), HOTBAR_PREV("PREVIOUS SLOT"), DROP("DROP ITEM"), PERSPECTIVE("CAMERA VIEW"), SOCIAL("SOCIAL"), CHAT("CHAT"), PICK("PICK BLOCK");
        public final String label;
        Action(String label) { this.label = label; }
    }

    public enum Layout { CLASSIC, SOUTHPAW, BUMPERS, CUSTOM }
    public enum Family { XBOX, PLAYSTATION, NINTENDO, GENERIC }

    /** The Classic layout (as since v0.1.12, plus pick block on D-pad left). */
    static int classic(Action a) {
        return switch (a) {
            case JUMP -> GLFW_GAMEPAD_BUTTON_A; case SNEAK -> GLFW_GAMEPAD_BUTTON_B; case SPRINT -> GLFW_GAMEPAD_BUTTON_LEFT_THUMB;
            case ATTACK -> RT; case USE -> LT; case INVENTORY -> GLFW_GAMEPAD_BUTTON_Y;
            case HOTBAR_NEXT -> GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER; case HOTBAR_PREV -> GLFW_GAMEPAD_BUTTON_LEFT_BUMPER;
            case DROP -> GLFW_GAMEPAD_BUTTON_DPAD_DOWN; case PERSPECTIVE -> GLFW_GAMEPAD_BUTTON_RIGHT_THUMB; case SOCIAL -> GLFW_GAMEPAD_BUTTON_DPAD_UP;
            case CHAT -> GLFW_GAMEPAD_BUTTON_BACK; case PICK -> GLFW_GAMEPAD_BUTTON_DPAD_LEFT;
        };
    }
    /** What a layout gives an action (Custom: the player's own, falling back to Classic). */
    public static int defaultFor(Layout l, Action a) {
        if (l == Layout.BUMPERS) {
            if (a == Action.ATTACK) return GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER;
            if (a == Action.USE) return GLFW_GAMEPAD_BUTTON_LEFT_BUMPER;
            if (a == Action.HOTBAR_NEXT) return RT;
            if (a == Action.HOTBAR_PREV) return LT;
        }
        return classic(a);
    }
    /** Southpaw: walk with the right stick and look with the left. */
    public static boolean sticksSwapped() { return layout == Layout.SOUTHPAW; }

    public static Layout layout = Layout.CLASSIC;
    static final int[] custom = new int[Action.values().length];
    static { resetCustom(); }
    public static void resetCustom() { for (Action a : Action.values()) custom[a.ordinal()] = classic(a); }

    /** The input bound to an action now. */
    public static int input(Action a) { return layout == Layout.CUSTOM ? custom[a.ordinal()] : defaultFor(layout, a); }
    /** Binds an action (Custom layout); whatever held that input before swaps onto this action's old input. */
    public static void bind(Action a, int in) {
        if (in < 0 || in >= INPUTS) return;
        if (layout != Layout.CUSTOM) { for (Action b : Action.values()) custom[b.ordinal()] = input(b); layout = Layout.CUSTOM; }
        int old = custom[a.ordinal()];
        for (Action b : Action.values()) if (b != a && custom[b.ordinal()] == in) custom[b.ordinal()] = old;
        custom[a.ordinal()] = in;
    }
    /** The action an input does now, or null (Start always pauses and is not bindable). */
    public static Action actionOf(int in) { for (Action a : Action.values()) if (input(a) == in) return a; return null; }
    public static boolean bindable(int in) { return in >= 0 && in < INPUTS && in != GLFW_GAMEPAD_BUTTON_START && in != GLFW_GAMEPAD_BUTTON_GUIDE; }

    // ---- naming the buttons on the pad you hold ---------------------------------------------------------------------
    public static Family familyOf(String name) {
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (n.contains("ps3") || n.contains("ps4") || n.contains("ps5") || n.contains("dualshock") || n.contains("dualsense") || n.contains("playstation") || n.contains("sony") || n.equals("wireless controller")) return Family.PLAYSTATION;
        if (n.contains("nintendo") || n.contains("switch") || n.contains("pro controller") || n.contains("joy-con") || n.contains("joycon")) return Family.NINTENDO;
        if (n.contains("xbox") || n.contains("xinput") || n.contains("x-box") || n.contains("microsoft")) return Family.XBOX;
        return Family.GENERIC;
    }
    static final String[] XBOX = {"A", "B", "X", "Y", "LB", "RB", "VIEW", "MENU", "HOME", "LS", "RS", "UP", "RIGHT", "DOWN", "LEFT", "LT", "RT"};
    static final String[] PLAYSTATION = {"CROSS", "CIRCLE", "SQUARE", "TRIANGLE", "L1", "R1", "CREATE", "OPTIONS", "PS", "L3", "R3", "UP", "RIGHT", "DOWN", "LEFT", "L2", "R2"};
    /** Nintendo pads put B at the bottom and A on the right: GLFW's positions, Nintendo's letters. */
    static final String[] NINTENDO = {"B", "A", "Y", "X", "L", "R", "MINUS", "PLUS", "HOME", "LS", "RS", "UP", "RIGHT", "DOWN", "LEFT", "ZL", "ZR"};
    public static String label(Family f, int in) {
        if (in < 0 || in >= INPUTS) return "-";
        return switch (f) { case PLAYSTATION -> PLAYSTATION[in]; case NINTENDO -> NINTENDO[in]; default -> XBOX[in]; };
    }
    /** The badge colour for a button: PlayStation shape colours, Xbox face colours, the rest grey. */
    public static int colour(Family f, int in) {
        if (in > GLFW_GAMEPAD_BUTTON_Y) return 0x5A5A66;
        if (f == Family.PLAYSTATION) return new int[]{0x6A8CD8, 0xD8585A, 0xD07AB8, 0x4EB89A}[in];
        if (f == Family.NINTENDO) return 0x5A5A66;
        return new int[]{0x4EA84A, 0xD0443A, 0x3A78D0, 0xE0B030}[in];
    }

    // ---- how the sticks feel ---------------------------------------------------------------------------------------
    public static final String[] CURVES = {"LINEAR", "SMOOTH", "PRECISE"};
    /** A tilt (0..1, dead zone removed) through the chosen response curve. */
    public static float curve(float v, int curve) {
        float a = Math.abs(v), s = Math.signum(v);
        return switch (curve) { case 0 -> v; case 2 -> s * a * a * a; default -> s * a * a; };
    }
    /** A radial dead zone: the stick's tilt as a vector, with the dead zone cut from its length (not each axis). */
    public static float[] radial(float x, float y, float dead) {
        float len = (float) Math.hypot(x, y);
        if (len < dead || len == 0) return new float[]{0, 0};
        float k = Math.min(1f, (len - dead) / (1f - dead)) / len;
        return new float[]{x * k, y * k};
    }

    // ---- saving --------------------------------------------------------------------------------------------------------
    public static void load(Properties p) {
        try { layout = Layout.valueOf(p.getProperty("gamepad.layout", "CLASSIC")); } catch (IllegalArgumentException e) { layout = Layout.CLASSIC; }
        resetCustom();
        for (Action a : Action.values()) {
            String v = p.getProperty("gamepad.bind." + a.name().toLowerCase(Locale.ROOT));
            if (v == null) continue;
            try { int in = Integer.parseInt(v.trim()); if (bindable(in)) custom[a.ordinal()] = in; } catch (NumberFormatException ignored) { }
        }
    }
    public static void save(Properties p) {
        p.setProperty("gamepad.layout", layout.name());
        for (Action a : Action.values()) p.setProperty("gamepad.bind." + a.name().toLowerCase(Locale.ROOT), Integer.toString(custom[a.ordinal()]));
    }
}
