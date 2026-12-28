package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;

/** v0.1.184 the Controller Overhaul: layouts, rebinding, button names, stick feel, the options page and the prompts. */
public class V01184ControllerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static float[] r(float x, float y, float d) { return MarshintinePadBinds.radial(x, y, d); }
    static boolean near(float a, float b) { return Math.abs(a - b) < 1e-4f; }

    public static void main(String[] args) throws Exception {
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.CLASSIC; MarshintinePadBinds.resetCustom();
        // Classic: the same buttons as since v0.1.12
        check("classic jump A, sneak B, sprint L3", MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP) == GLFW_GAMEPAD_BUTTON_A
                && MarshintinePadBinds.input(MarshintinePadBinds.Action.SNEAK) == GLFW_GAMEPAD_BUTTON_B && MarshintinePadBinds.input(MarshintinePadBinds.Action.SPRINT) == GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        check("classic attack RT, use LT", MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK) == MarshintinePadBinds.RT && MarshintinePadBinds.input(MarshintinePadBinds.Action.USE) == MarshintinePadBinds.LT);
        check("classic hotbar on the bumpers", MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_NEXT) == GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER && MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_PREV) == GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        Set<Integer> used = new HashSet<>(); for (MarshintinePadBinds.Action a : MarshintinePadBinds.Action.values()) used.add(MarshintinePadBinds.input(a));
        check("classic: every action on its own input", used.size() == MarshintinePadBinds.Action.values().length);
        check("start and guide stay off the list", !used.contains(GLFW_GAMEPAD_BUTTON_START) && !used.contains(GLFW_GAMEPAD_BUTTON_GUIDE));
        check("an input knows its action", MarshintinePadBinds.actionOf(GLFW_GAMEPAD_BUTTON_Y) == MarshintinePadBinds.Action.INVENTORY && MarshintinePadBinds.actionOf(GLFW_GAMEPAD_BUTTON_START) == null);
        check("classic sticks not swapped", !MarshintinePadBinds.sticksSwapped());

        // Bumpers and Southpaw
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.BUMPERS;
        check("bumpers: attack RB, use LB, hotbar on the triggers", MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK) == GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER && MarshintinePadBinds.input(MarshintinePadBinds.Action.USE) == GLFW_GAMEPAD_BUTTON_LEFT_BUMPER
                && MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_NEXT) == MarshintinePadBinds.RT && MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_PREV) == MarshintinePadBinds.LT);
        used.clear(); for (MarshintinePadBinds.Action a : MarshintinePadBinds.Action.values()) used.add(MarshintinePadBinds.input(a));
        check("bumpers: still no two actions on one input", used.size() == MarshintinePadBinds.Action.values().length);
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.SOUTHPAW;
        check("southpaw swaps the sticks, keeps the buttons", MarshintinePadBinds.sticksSwapped() && MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP) == GLFW_GAMEPAD_BUTTON_A);

        // Rebinding
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.BUMPERS; MarshintinePadBinds.resetCustom();
        MarshintinePadBinds.bind(MarshintinePadBinds.Action.JUMP, GLFW_GAMEPAD_BUTTON_X);
        check("rebinding switches to Custom and starts from the layout in use", MarshintinePadBinds.layout == MarshintinePadBinds.Layout.CUSTOM
                && MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK) == GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER && MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP) == GLFW_GAMEPAD_BUTTON_X);
        check("a free button leaves the old one free", MarshintinePadBinds.actionOf(GLFW_GAMEPAD_BUTTON_A) == null && MarshintinePadBinds.actionOf(GLFW_GAMEPAD_BUTTON_X) == MarshintinePadBinds.Action.JUMP);
        MarshintinePadBinds.bind(MarshintinePadBinds.Action.JUMP, GLFW_GAMEPAD_BUTTON_Y);
        check("whatever had that button takes the old one", MarshintinePadBinds.input(MarshintinePadBinds.Action.INVENTORY) == GLFW_GAMEPAD_BUTTON_X && MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP) == GLFW_GAMEPAD_BUTTON_Y);
        MarshintinePadBinds.bind(MarshintinePadBinds.Action.SNEAK, MarshintinePadBinds.LT);
        check("a trigger can be bound", MarshintinePadBinds.input(MarshintinePadBinds.Action.SNEAK) == MarshintinePadBinds.LT && MarshintinePadBinds.input(MarshintinePadBinds.Action.HOTBAR_PREV) == GLFW_GAMEPAD_BUTTON_B);
        int before = MarshintinePadBinds.input(MarshintinePadBinds.Action.CHAT);
        MarshintinePadBinds.bind(MarshintinePadBinds.Action.CHAT, 99); MarshintinePadBinds.bind(MarshintinePadBinds.Action.CHAT, -3);
        check("out-of-range inputs are ignored", MarshintinePadBinds.input(MarshintinePadBinds.Action.CHAT) == before);
        check("start and guide can't be bound", !MarshintinePadBinds.bindable(GLFW_GAMEPAD_BUTTON_START) && !MarshintinePadBinds.bindable(GLFW_GAMEPAD_BUTTON_GUIDE) && MarshintinePadBinds.bindable(MarshintinePadBinds.RT));
        used.clear(); for (MarshintinePadBinds.Action a : MarshintinePadBinds.Action.values()) used.add(MarshintinePadBinds.input(a));
        check("custom: swaps never leave two actions on one input", used.size() == MarshintinePadBinds.Action.values().length);

        // Saving
        Properties p = new Properties(); MarshintinePadBinds.save(p);
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.CLASSIC; MarshintinePadBinds.resetCustom();
        MarshintinePadBinds.load(p);
        check("layout and binds round-trip", MarshintinePadBinds.layout == MarshintinePadBinds.Layout.CUSTOM && MarshintinePadBinds.input(MarshintinePadBinds.Action.JUMP) == GLFW_GAMEPAD_BUTTON_Y && MarshintinePadBinds.input(MarshintinePadBinds.Action.SNEAK) == MarshintinePadBinds.LT);
        Properties bad = new Properties(); bad.setProperty("gamepad.layout", "SIDEWAYS"); bad.setProperty("gamepad.bind.jump", "7"); bad.setProperty("gamepad.bind.sneak", "fish");
        MarshintinePadBinds.load(bad);
        check("a bad layout falls back to Classic, a bad bind to its default", MarshintinePadBinds.layout == MarshintinePadBinds.Layout.CLASSIC
                && MarshintinePadBinds.custom[MarshintinePadBinds.Action.JUMP.ordinal()] == GLFW_GAMEPAD_BUTTON_A && MarshintinePadBinds.custom[MarshintinePadBinds.Action.SNEAK.ordinal()] == GLFW_GAMEPAD_BUTTON_B);
        MarshintinePadBinds.load(new Properties());
        check("an old options file gives Classic", MarshintinePadBinds.layout == MarshintinePadBinds.Layout.CLASSIC && MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK) == MarshintinePadBinds.RT);

        // Families and button names
        check("xbox names", MarshintinePadBinds.familyOf("Xbox Wireless Controller") == MarshintinePadBinds.Family.XBOX && MarshintinePadBinds.familyOf("XInput Gamepad (GLFW)") == MarshintinePadBinds.Family.XBOX);
        check("playstation names", MarshintinePadBinds.familyOf("DualSense Wireless Controller") == MarshintinePadBinds.Family.PLAYSTATION && MarshintinePadBinds.familyOf("PS4 Controller") == MarshintinePadBinds.Family.PLAYSTATION && MarshintinePadBinds.familyOf("Wireless Controller") == MarshintinePadBinds.Family.PLAYSTATION);
        check("nintendo names", MarshintinePadBinds.familyOf("Nintendo Switch Pro Controller") == MarshintinePadBinds.Family.NINTENDO);
        check("anything else is generic", MarshintinePadBinds.familyOf("8BitDo Something") == MarshintinePadBinds.Family.GENERIC && MarshintinePadBinds.familyOf(null) == MarshintinePadBinds.Family.GENERIC);
        check("the bottom button by family", "A".equals(MarshintinePadBinds.label(MarshintinePadBinds.Family.XBOX, GLFW_GAMEPAD_BUTTON_A)) && "CROSS".equals(MarshintinePadBinds.label(MarshintinePadBinds.Family.PLAYSTATION, GLFW_GAMEPAD_BUTTON_A)));
        check("triggers by family", "RT".equals(MarshintinePadBinds.label(MarshintinePadBinds.Family.XBOX, MarshintinePadBinds.RT)) && "R2".equals(MarshintinePadBinds.label(MarshintinePadBinds.Family.PLAYSTATION, MarshintinePadBinds.RT)));
        boolean named = true;
        for (MarshintinePadBinds.Family f : MarshintinePadBinds.Family.values()) for (int in = 0; in < MarshintinePadBinds.INPUTS; in++) { String l = MarshintinePadBinds.label(f, in); if (l == null || l.isEmpty()) named = false; }
        check("every input has a name on every pad", named && !MarshintinePadBinds.label(MarshintinePadBinds.Family.XBOX, -1).isEmpty());
        check("face buttons in their colours", MarshintinePadBinds.colour(MarshintinePadBinds.Family.XBOX, GLFW_GAMEPAD_BUTTON_A) != MarshintinePadBinds.colour(MarshintinePadBinds.Family.XBOX, GLFW_GAMEPAD_BUTTON_B)
                && MarshintinePadBinds.colour(MarshintinePadBinds.Family.XBOX, MarshintinePadBinds.RT) == 0x5A5A66);

        // Stick feel
        check("radial dead zone: a small tilt is nothing", Arrays.equals(r(0.1f, 0.1f, 0.15f), new float[]{0, 0}));
        check("radial dead zone works on the length, not each axis", r(0.14f, 0.14f, 0.15f)[0] > 0f);
        float[] full = r(1f, 0f, 0.15f), diag = r(0.8f, 0.8f, 0.15f);
        check("full tilt is full speed, a corner caps at one", near(full[0], 1f) && Math.hypot(diag[0], diag[1]) <= 1.0001);
        check("just past the dead zone starts near zero", Math.hypot(r(0.2f, 0f, 0.15f)[0], 0) < 0.07);
        check("curves keep the sign and the ends", near(MarshintinePadBinds.curve(-1f, 2), -1f) && near(MarshintinePadBinds.curve(1f, 1), 1f) && near(MarshintinePadBinds.curve(0.5f, 0), 0.5f));
        check("smooth and precise slow fine aim", MarshintinePadBinds.curve(0.5f, 1) < 0.5f && MarshintinePadBinds.curve(0.5f, 2) < MarshintinePadBinds.curve(0.5f, 1));
        check("three curves named", MarshintinePadBinds.CURVES.length == 3);

        // Options round-trip through the file
        Path dir = Files.createTempDirectory("pad"); Path old = GameOptions.file; GameOptions.file = dir.resolve("options.properties");
        GameOptions.resetAll();
        check("defaults", near(GameOptions.gamepadDeadzone, 0.15f) && GameOptions.gamepadCurve == 1 && !GameOptions.gamepadInvertY && GameOptions.gamepadPrompts && MarshintinePadBinds.layout == MarshintinePadBinds.Layout.CLASSIC);
        GameOptions.gamepadDeadzone = 0.25f; GameOptions.gamepadLookY = 1.2f; GameOptions.gamepadPointer = 0.8f; GameOptions.gamepadCurve = 2; GameOptions.gamepadInvertY = true; GameOptions.gamepadPrompts = false;
        MarshintinePadBinds.layout = MarshintinePadBinds.Layout.SOUTHPAW;
        check("saved", GameOptions.save());
        GameOptions.resetAll(); GameOptions.load();
        check("controller options come back", near(GameOptions.gamepadDeadzone, 0.25f) && near(GameOptions.gamepadLookY, 1.2f) && near(GameOptions.gamepadPointer, 0.8f) && GameOptions.gamepadCurve == 2 && GameOptions.gamepadInvertY && !GameOptions.gamepadPrompts);
        check("the layout comes back", MarshintinePadBinds.layout == MarshintinePadBinds.Layout.SOUTHPAW);
        Files.writeString(GameOptions.file, "gamepad.deadzone=9\ngamepad.curve=-4\ngamepad.lookY=0\n");
        GameOptions.resetAll(); GameOptions.load();
        check("silly values are clamped", GameOptions.gamepadDeadzone <= 0.4f && GameOptions.gamepadCurve >= 0 && GameOptions.gamepadCurve <= 2 && GameOptions.gamepadLookY >= 0.25f);
        GameOptions.file = old; GameOptions.resetAll();

        // With no controller nothing moves
        check("no pad: no walking, no prompts", MarshintineGamepad.move() == null && !MarshintineGamepad.promptsShown() && MarshintineGamepad.family() == MarshintinePadBinds.Family.GENERIC);
        MarshintineGamepad.showcasePad = "DualSense Wireless Controller";
        check("a pictured pad shows prompts in its family", MarshintineGamepad.promptsShown() && MarshintineGamepad.family() == MarshintinePadBinds.Family.PLAYSTATION);
        MarshintineGamepad.showcasePad = "";

        // Wiring
        String gp = src("MarshintineGamepad.java"), app = src("MarshintineGameApp.java"), ss = src("MarshintineSettingsScreen.java"), go = src("GameOptions.java");
        check("every in-game action reads its binding", gp.contains("MarshintinePadBinds.input(MarshintinePadBinds.Action.ATTACK)") && gp.contains("pressed(MarshintinePadBinds.Action.HOTBAR_NEXT)") && gp.contains("pressed(MarshintinePadBinds.Action.PICK)"));
        check("v0.1.12 bindings still honoured", gp.contains("tapBound(window, GameOptions.Key.PERSPECTIVE)") && gp.contains("MarshintineControls.synthetic = true"));
        check("look uses the curve, Y speed and pad invert", gp.contains("MarshintinePadBinds.curve(lookX, GameOptions.gamepadCurve)") && gp.contains("GameOptions.gamepadLookY") && gp.contains("GameOptions.gamepadInvertY"));
        check("rebinding waits for the next press", gp.contains("if (awaiting != null)") && gp.contains("MarshintinePadBinds.bind(awaiting, in)"));
        check("the D-pad steps the menu pointer", gp.contains("pressedIn(GLFW_GAMEPAD_BUTTON_DPAD_LEFT)") && gp.contains("MarshintineHiDpi.uiScale()"));
        check("analog walking in the movement code", app.contains("MarshintineGamepad.move()") && app.contains("padScale"));
        check("prompts by the hotbar", app.contains("MarshintineGamepad.renderPrompts(menu, startX, startY, slotSize, w, h)"));
        check("the controller page", ss.contains("Page.GAMEPAD") && ss.contains("\"CONTROLLER...\"") && ss.contains("case GAMEPAD -> \"CONTROLLER\"") && ss.contains("page == Page.GAMEPAD) page = Page.CONTROLS"));
        check("escape cancels a waiting rebind", ss.contains("MarshintineGamepad.awaiting = null; return;"));
        check("options save the new settings", go.contains("gamepad.deadzone") && go.contains("MarshintinePadBinds.save(p)") && go.contains("MarshintinePadBinds.load(p)"));

        System.out.println(pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01184 CONTROLLER CHECKS PASSED");
        System.exit(0);
    }
}
