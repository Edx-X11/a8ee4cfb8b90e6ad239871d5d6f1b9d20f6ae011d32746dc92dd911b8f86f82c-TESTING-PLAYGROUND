package xyz.etworks.marshintine;

import java.nio.file.Files;

/** v0.1.153 Mouse Tweaks: even split by dragging, right-drag one each, gathering, shift-drag, the wheel moving items, tags kept. */
public class V01153MouseTweaksTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static final int W = 1280, H = 720, PX = W / 2 - 190, PY = H / 2 - 145;
    static double mx(int inv) { return inv < 9 ? PX + 14 + inv * 40 + 18 : PX + 14 + ((inv - 9) % 9) * 40 + 18; }
    static double my(int inv) { return inv < 9 ? PY + 276 + 18 : PY + 148 + ((inv - 9) / 9) * 40 + 18; }
    static BetaMenuSystem fresh() throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("mt").resolve("realms.txt"));
        m.screen = BetaMenuSystem.Screen.INVENTORY; java.util.Arrays.fill(m.invIds, 0); java.util.Arrays.fill(m.invCounts, 0); java.util.Arrays.fill(m.invTags, 0);
        m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; m.shiftDown = false; return m;
    }
    static void press(BetaMenuSystem m, int inv, boolean right) { m.resetDrag(); m.handleClick(mx(inv), my(inv), W, H, right, null); }
    static void drag(BetaMenuSystem m, int inv, boolean right) { m.handleDrag(mx(inv), my(inv), W, H, right); }

    public static void main(String[] a) throws Exception {
        GameOptions.mouseTweaks = true; GameOptions.wheelTweak = true;
        // 1. even split: set down 64, drag over two more slots: 21 each, 1 left on the cursor
        BetaMenuSystem m = fresh(); m.cursorId = 3; m.cursorCount = 64;
        press(m, 9, false); check("press sets the stack down", m.invCounts[9] == 64 && m.cursorCount == 0);
        drag(m, 9, false); check("staying on the slot changes nothing", m.invCounts[9] == 64);
        drag(m, 10, false); check("two slots: 32 each", m.invCounts[9] == 32 && m.invCounts[10] == 32 && m.cursorId == 0);
        drag(m, 11, false); check("three slots: 21 each", m.invCounts[9] == 21 && m.invCounts[10] == 21 && m.invCounts[11] == 21);
        check("the remainder stays on the cursor", m.cursorId == 3 && m.cursorCount == 1);
        drag(m, 10, false); check("going back over a slot adds nothing", m.invCounts[10] == 21 && m.cursorCount == 1);
        m.resetDrag(); check("release keeps the split", m.invCounts[11] == 21 && m.invIds[11] == 3);
        int total = m.cursorCount; for (int i = 0; i < 36; i++) total += m.invIds[i] == 3 ? m.invCounts[i] : 0; check("nothing made or lost", total == 64);
        // 1b. split onto a slot already holding some of the item, and past a different item
        m = fresh(); m.invIds[10] = 3; m.invCounts[10] = 60; m.invIds[11] = 1; m.invCounts[11] = 5; m.cursorId = 3; m.cursorCount = 10;
        press(m, 9, false); drag(m, 11, false); check("a different item is skipped", m.invIds[11] == 1 && m.invCounts[11] == 5 && m.invCounts[9] == 10);
        drag(m, 10, false); check("a like stack only takes what fits", m.invCounts[10] == 64 && m.invCounts[9] == 5 && m.cursorCount == 1);
        // 2. right-drag: one into each slot, never a second into the slot pressed
        m = fresh(); m.cursorId = 3; m.cursorCount = 10;
        press(m, 9, true); drag(m, 9, true); drag(m, 10, true); drag(m, 11, true); drag(m, 11, true);
        check("right-drag one each", m.invCounts[9] == 1 && m.invCounts[10] == 1 && m.invCounts[11] == 1 && m.cursorCount == 7);
        // 3. gather: pick up a stack, drag over its like
        m = fresh(); m.invIds[9] = 1; m.invCounts[9] = 10; m.invIds[10] = 1; m.invCounts[10] = 20; m.invIds[11] = 1; m.invCounts[11] = 30; m.invIds[12] = 3; m.invCounts[12] = 9;
        press(m, 9, false); drag(m, 10, false); drag(m, 12, false); drag(m, 11, false);
        check("gathered 60 stone", m.cursorId == 1 && m.cursorCount == 60 && m.invIds[10] == 0 && m.invIds[11] == 0);
        check("other items left alone", m.invIds[12] == 3 && m.invCounts[12] == 9);
        m = fresh(); m.invIds[9] = 1; m.invCounts[9] = 40; m.invIds[10] = 1; m.invCounts[10] = 40;
        press(m, 9, false); drag(m, 10, false); check("gathering stops at a full stack", m.cursorCount == 64 && m.invCounts[10] == 16);
        // 4. shift-drag moves each stack across
        m = fresh(); m.invIds[9] = 1; m.invCounts[9] = 5; m.invIds[10] = 3; m.invCounts[10] = 7; m.shiftDown = true;
        press(m, 9, false); drag(m, 10, false);
        int hot1 = 0, hot3 = 0; for (int i = 0; i < 9; i++) { if (m.invIds[i] == 1) hot1 += m.invCounts[i]; if (m.invIds[i] == 3) hot3 += m.invCounts[i]; }
        check("shift-drag moved both to the hotbar", hot1 == 5 && hot3 == 7 && m.invIds[9] == 0 && m.invIds[10] == 0);
        // 5. the wheel: down sends one across, up pulls one back
        m = fresh(); m.invIds[9] = 1; m.invCounts[9] = 5;
        m.handleScroll(mx(9), my(9), W, H, -1.0);
        hot1 = 0; for (int i = 0; i < 9; i++) if (m.invIds[i] == 1) hot1 += m.invCounts[i];
        check("wheel down sends one to the hotbar", hot1 == 1 && m.invCounts[9] == 4 && m.cursorId == 0);
        m.handleScroll(mx(9), my(9), W, H, -1.0); hot1 = 0; for (int i = 0; i < 9; i++) if (m.invIds[i] == 1) hot1 += m.invCounts[i];
        check("onto the same stack", hot1 == 2 && m.invIds[1] == 0);
        m.handleScroll(mx(9), my(9), W, H, 1.0); check("wheel up pulls one back", m.invCounts[9] == 4);
        // 5b. in a chest the wheel crosses between chest and inventory
        m = fresh(); m.screen = BetaMenuSystem.Screen.CHEST_UI; m.activeChestKey = "test"; int[] ci = m.chestIds.computeIfAbsent("test", k -> new int[27]), cc = m.chestCounts.computeIfAbsent("test", k -> new int[27]);
        ci[0] = 3; cc[0] = 3;
        m.handleScroll(PX + 14 + 18, PY + 22 + 18, W, H, -1.0);
        int inv3 = 0; for (int i = 0; i < 36; i++) if (m.invIds[i] == 3) inv3 += m.invCounts[i];
        check("chest wheel down sends one to the inventory", inv3 == 1 && cc[0] == 2);
        // 6. tagged things never lose their tags
        m = fresh(); int lid = MarshintineCurses.LEATHER_FIRST + 1; m.invIds[9] = lid; m.invCounts[9] = 1; m.invTags[9] = 12345;
        m.handleScroll(mx(9), my(9), W, H, -1.0); check("the wheel leaves tagged gear alone", m.invIds[9] == lid && m.invTags[9] == 12345);
        // 7. switched off: the old behaviour
        GameOptions.mouseTweaks = false; GameOptions.wheelTweak = false;
        m = fresh(); m.cursorId = 3; m.cursorCount = 64; press(m, 9, false); drag(m, 10, false);
        check("off: no split", m.invCounts[9] == 64 && m.invIds[10] == 0);
        m = fresh(); m.invIds[9] = 1; m.invCounts[9] = 5; m.handleScroll(mx(9), my(9), W, H, 1.0);
        check("off: the wheel takes onto the cursor", m.cursorId == 1 && m.cursorCount == 1);
        GameOptions.mouseTweaks = true; GameOptions.wheelTweak = true;
        // 8. the options are saved
        java.util.Properties p = new java.util.Properties(); p.setProperty("gui.mouseTweaks", "false");
        check("option keys exist", new String(Files.readAllBytes(java.nio.file.Path.of("src/main/java/xyz/etworks/marshintine/GameOptions.java"))).contains("gui.wheelTweak"));
        System.out.println(fail == 0 ? "ALL " + pass + " MOUSE TWEAKS CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
