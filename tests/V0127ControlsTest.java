package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;

/** Alpha v0.1.27: options upgrade, mouse and touchpad controls, every action rebindable (keys or mouse buttons). */
public class V0127ControlsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        bindings(); remap(); toggles(); scrolling(); persistence(); wiring(); bugFixes();
        System.out.println(fails == 0 ? "ALL V0127 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void bindings() {
        GameOptions.resetAll();
        check(GameOptions.Key.ATTACK.code == GLFW_MOUSE_BUTTON_LEFT && GameOptions.Key.USE.code == GLFW_MOUSE_BUTTON_RIGHT && GameOptions.Key.PICK.code == GLFW_MOUSE_BUTTON_MIDDLE,
                "attack, use and pick default to the left, right and middle mouse buttons");
        check(GameOptions.Key.values().length >= 32, "at least 32 actions can be rebound (" + GameOptions.Key.values().length + ")");
        Set<String> names = new HashSet<>(); boolean clash = false;
        for (GameOptions.Key k : GameOptions.Key.values()) { clash |= !names.add(k.propertyName()); }
        Set<Integer> codes = new HashSet<>(); boolean dupDefault = false;
        for (GameOptions.Key k : GameOptions.Key.values()) dupDefault |= !codes.add(k.defaultCode);
        check(!clash && !dupDefault, "every action has its own options name and its own default key");
        check(GameOptions.keyName(GLFW_MOUSE_BUTTON_LEFT).equals("LEFT CLICK") && GameOptions.keyName(4).equals("MOUSE 5") && GameOptions.keyName(GLFW_KEY_F).equals("F"),
                "mouse buttons and keys have readable names");
        check(MarshintineControls.validCode(0) && MarshintineControls.validCode(7) && !MarshintineControls.validCode(8) && !MarshintineControls.validCode(31)
                && MarshintineControls.validCode(GLFW_KEY_SPACE) && !MarshintineControls.validCode(GLFW_KEY_LAST + 1), "binding codes: 0..7 mouse, 32.. keys, nothing between");
    }

    static void remap() {
        GameOptions.resetAll();
        List<int[]> got = new ArrayList<>();
        MarshintineControls.inner = (w, b, act, m) -> got.add(new int[]{b, act});
        MarshintineControls.keyInner = (w, k, sc, act, m) -> got.add(new int[]{1000 + k, act});
        MarshintineControls.clearLatches();
        GameOptions.ctrlClickUse = false;
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        check(got.size() == 1 && got.get(0)[0] == GLFW_MOUSE_BUTTON_LEFT, "with default bindings a left click is still an attack");
        // swap attack and use onto the other buttons
        GameOptions.Key.ATTACK.code = GLFW_MOUSE_BUTTON_RIGHT; GameOptions.Key.USE.code = GLFW_MOUSE_BUTTON_LEFT; got.clear();
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_RIGHT, GLFW_PRESS, 0);
        check(got.size() == 2 && got.get(0)[0] == MarshintineControls.LOGICAL_USE && got.get(1)[0] == MarshintineControls.LOGICAL_ATTACK, "swapped buttons: left places, right breaks (left-handed set-up)");
        got.clear();
        MarshintineControls.mouseEvent(false, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        check(got.size() == 1 && got.get(0)[0] == GLFW_MOUSE_BUTTON_LEFT, "menus always get the physical button, so a rebind cannot lock you out");
        // keyboard break and place (the touchpad fallback)
        GameOptions.resetKeys(); GameOptions.Key.ATTACK.code = GLFW_KEY_F; GameOptions.Key.USE.code = GLFW_KEY_G; got.clear();
        boolean took = MarshintineControls.keyAction(true, 0L, GLFW_KEY_F, GLFW_PRESS, 0) & MarshintineControls.keyAction(true, 0L, GLFW_KEY_G, GLFW_PRESS, 0);
        check(took && got.size() == 2 && got.get(0)[0] == MarshintineControls.LOGICAL_ATTACK && got.get(1)[0] == MarshintineControls.LOGICAL_USE, "keys bound to break and place send those actions");
        check(!MarshintineControls.keyAction(true, 0L, GLFW_KEY_W, GLFW_PRESS, 0) && !MarshintineControls.keyAction(false, 0L, GLFW_KEY_F, GLFW_PRESS, 0), "other keys, and any key in a menu, pass through");
        got.clear();
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        check(got.isEmpty(), "an unbound mouse button does nothing in game");
        GameOptions.Key.PERSPECTIVE.code = 4; got.clear();
        MarshintineControls.mouseEvent(true, 0L, 4, GLFW_PRESS, 0);
        check(got.size() == 1 && got.get(0)[0] == 1004, "a side button bound to a key action (perspective) reaches the key handler");
        // Ctrl+Click as use
        GameOptions.resetKeys(); GameOptions.ctrlClickUse = true; got.clear();
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, GLFW_MOD_CONTROL);
        boolean heldUse = MarshintineControls.useHeld(0L);
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE, 0);
        check(got.size() == 2 && got.get(0)[0] == MarshintineControls.LOGICAL_USE && got.get(1)[0] == MarshintineControls.LOGICAL_USE && heldUse && !MarshintineControls.useHeld(0L),
                "Ctrl+Click is a full use press and release (one-button trackpads)");
        // gamepad and other injected events are already logical
        got.clear(); GameOptions.Key.ATTACK.code = GLFW_KEY_F; MarshintineControls.synthetic = true;
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        MarshintineControls.synthetic = false;
        check(got.size() == 1 && got.get(0)[0] == GLFW_MOUSE_BUTTON_LEFT, "gamepad triggers still attack after attack moves to a key");
        GameOptions.resetAll();
    }

    static void toggles() {
        GameOptions.resetAll(); MarshintineControls.clearLatches();
        List<int[]> got = new ArrayList<>();
        MarshintineControls.inner = (w, b, act, m) -> got.add(new int[]{b, act});
        GameOptions.toggleAttack = true;
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_RELEASE, 0);
        boolean mining = MarshintineControls.attackHeld(0L);
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        check(mining && !MarshintineControls.attackHeld(0L) && got.size() == 1, "tap to break: one tap starts mining, the next stops it, the release does nothing");
        MarshintineControls.mouseEvent(true, 0L, GLFW_MOUSE_BUTTON_LEFT, GLFW_PRESS, 0);
        MarshintineControls.releaseMouseLatches();
        check(!MarshintineControls.attackHeld(0L), "opening a screen stops toggled mining");
        GameOptions.toggleAttack = false;
        GameOptions.toggleSneak = true; GameOptions.toggleSprint = true;
        MarshintineControls.toggleHook(GameOptions.Key.SNEAK.code, GLFW_PRESS);
        MarshintineControls.toggleHook(GameOptions.Key.SNEAK.code, GLFW_RELEASE);
        boolean sneaking = GameOptions.isDown(0L, GameOptions.Key.SNEAK);
        MarshintineControls.toggleHook(GameOptions.Key.SPRINT.code, GLFW_PRESS);
        boolean sprinting = GameOptions.isDown(0L, GameOptions.Key.SPRINT);
        MarshintineControls.toggleHook(GameOptions.Key.SNEAK.code, GLFW_PRESS);
        check(sneaking && sprinting && !GameOptions.isDown(0L, GameOptions.Key.SNEAK), "toggle sneak and toggle sprint latch on a press and let go on the next");
        MarshintineControls.releaseMouseLatches();
        check(GameOptions.isDown(0L, GameOptions.Key.SPRINT), "pausing keeps a toggled sprint (like the classic toggle)");
        GameOptions.resetAll(); MarshintineControls.clearLatches();
        check(!GameOptions.isDown(0L, GameOptions.Key.SPRINT) && !GameOptions.isDown(0L, GameOptions.Key.SNEAK), "hold mode reads the keys again");
    }

    static void scrolling() {
        GameOptions.resetAll(); MarshintineControls.clearLatches();
        check(MarshintineControls.scrollSteps(1) == 1 && MarshintineControls.scrollSteps(-1) == -1, "a mouse wheel notch moves one slot");
        int sum = 0; for (int i = 0; i < 10; i++) sum += MarshintineControls.scrollSteps(0.1);
        check(sum == 1 || sum == 0 && MarshintineControls.scrollSteps(0.1) == 1, "ten small touchpad steps add up to one slot instead of ten");
        MarshintineControls.clearLatches(); MarshintineControls.scrollSteps(0.6);
        check(MarshintineControls.scrollSteps(-0.6) == 0 && MarshintineControls.scrollSteps(-0.6) == -1, "changing direction throws away the half-made step");
        GameOptions.invertScroll = true; MarshintineControls.clearLatches();
        check(MarshintineControls.scrollSteps(1) == -1, "invert scroll flips the direction");
        GameOptions.invertScroll = false; GameOptions.scrollSensitivity = 0.5f; MarshintineControls.clearLatches();
        check(MarshintineControls.scrollSteps(1) == 0 && MarshintineControls.scrollSteps(1) == 1, "half scroll speed needs two notches per slot");
        GameOptions.resetAll();
    }

    static void persistence() throws Exception {
        Path tmp = Files.createTempFile("mopts", ".properties"); Path old = GameOptions.file;
        try {
            GameOptions.file = tmp; GameOptions.resetAll();
            GameOptions.toggleAttack = true; GameOptions.toggleSneak = true; GameOptions.ctrlClickUse = true; GameOptions.rawMouse = true;
            GameOptions.scrollSensitivity = 0.35f; GameOptions.invertScroll = true; GameOptions.damageTilt = false; GameOptions.showHand = false;
            GameOptions.Key.ATTACK.code = GLFW_KEY_F; GameOptions.Key.USE.code = 4; GameOptions.Key.PERSPECTIVE.code = GLFW_KEY_V;
            check(GameOptions.save(), "options save");
            GameOptions.resetAll(); GameOptions.load();
            check(GameOptions.toggleAttack && GameOptions.toggleSneak && GameOptions.ctrlClickUse && GameOptions.rawMouse && Math.abs(GameOptions.scrollSensitivity - 0.35f) < 0.01f
                    && GameOptions.invertScroll && !GameOptions.damageTilt && !GameOptions.showHand, "every new option survives a save and load");
            check(GameOptions.Key.ATTACK.code == GLFW_KEY_F && GameOptions.Key.USE.code == 4 && GameOptions.Key.PERSPECTIVE.code == GLFW_KEY_V, "key and mouse bindings survive a save and load");
            Files.writeString(tmp, "key.attack=12\nkey.use=-5\ncontrols.scrollSensitivity=99\nkey.forward=87\n", StandardCharsets.UTF_8);
            GameOptions.load();
            check(GameOptions.Key.ATTACK.code == GLFW_MOUSE_BUTTON_LEFT && GameOptions.Key.USE.code == GLFW_MOUSE_BUTTON_RIGHT && GameOptions.scrollSensitivity == 3f && GameOptions.Key.FORWARD.code == GLFW_KEY_W,
                    "broken values fall back or clamp; an old options file (keys only) still loads");
        } finally { GameOptions.file = old; GameOptions.resetAll(); Files.deleteIfExists(tmp); }
    }

    static void wiring() throws Exception {
        String in = src("MarshintineInputHandler.java"), app = src("MarshintineGameApp.java"), ss = src("MarshintineSettingsScreen.java"), gp = src("MarshintineGamepad.java");
        check(in.contains("MarshintineControls.inner = mouseInner::invoke") && in.contains("MarshintineControls.mouseEvent(play") && in.contains("MarshintineControls.keyAction(play"),
                "the GLFW mouse and key callbacks go through the controls layer");
        check(in.contains("GameOptions.Key.PERSPECTIVE.code") && in.contains("GameOptions.Key.CHAT.code") && in.contains("GameOptions.Key.SCREENSHOT.code") && in.contains("GameOptions.Key.SOCIAL.code")
                && !in.contains("key == GLFW_KEY_F5") && !in.contains("key == GLFW_KEY_J ") && !in.contains("(key == GLFW_KEY_T ||"), "the old fixed keys read their bindings");
        check(in.contains("MarshintineControls.scrollSteps(yoff)"), "hotbar scrolling uses the touchpad-friendly accumulator");
        check(app.contains("MarshintineControls.attackHeld(window)") && app.contains("MarshintineControls.useHeld(windowHandle)") && app.contains("Key.ZOOM.code")
                && !app.contains("glfwGetMouseButton(window, GLFW_MOUSE_BUTTON_LEFT) == GLFW_PRESS || MarshintineGamepad"), "held breaking, blocking, the spyglass and zoom read the bindings");
        check(app.contains("GameOptions.damageTilt && hurtFlash") && app.contains("GameOptions.showHand) drawHand()") && app.contains("rawMouseDirty"), "damage tilt, show hand and raw mouse are wired");
        check(ss.contains("case KEYBINDS ->") && ss.contains("TOUCHPAD PRESET") && ss.contains("captureMouse") && ss.contains("BINDS_PER_PAGE"), "Controls page with touchpad options and a paged Key Binds page");
        check(gp.contains("tapBound(window, GameOptions.Key.PERSPECTIVE)") && gp.contains("MarshintineControls.synthetic = true"), "gamepad buttons follow the bindings");
    }

    static void bugFixes() throws Exception {
        String in = src("MarshintineInputHandler.java");
        int f2 = in.indexOf("Key.SCREENSHOT.code && action == GLFW_PRESS");
        check(f2 > 0 && !in.substring(f2, f2 + 200).contains("cycleWeather"), "taking a screenshot no longer changes the weather");
        check(!in.contains("app.weather.cycleWeather()"), "the leftover F6 weather cheat is gone");
        check(in.contains("key == GLFW_KEY_R && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && app.creative"), "R (back to spawn) only works in creative");
    }
}
