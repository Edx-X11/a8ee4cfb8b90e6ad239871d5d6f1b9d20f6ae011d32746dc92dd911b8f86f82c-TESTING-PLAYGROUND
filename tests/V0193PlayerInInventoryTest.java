package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.93 Looking Glass: the player in the inventory, a hideable recipe book, a pink shimmer, and the lost block drops. */
public class V0193PlayerInInventoryTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    /** Whether some line holds {@code code} before any line comment (so it actually runs). */
    static boolean live(List<String> lines, String code) {
        for (String l : lines) { int i = l.indexOf(code); if (i < 0) continue; int c = l.indexOf("//"); if (c < 0 || c > i) { int b = l.lastIndexOf("/*", i), e = l.lastIndexOf("*/", i); if (b < 0 || e > b) return true; } }
        return false;
    }

    public static void main(String[] a) throws Exception {
        List<String> g = Files.readAllLines(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        List<String> b = Files.readAllLines(Path.of("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));

        // ---- the drops bug from v0.1.92 ----
        check(live(g, "breakingTool = tool; spawnBlockDrops(tid & 0xFF, targetBlock[0], targetBlock[1], targetBlock[2], fortune);"), "breaking a block drops it again (v0.1.92 hid this behind a comment)");
        check(live(g, "fireBlockEvent(\"block_broken\", tid & 0xFF"), "and fires block_broken");
        check(live(g, "BetterStatsTracker.blocksMined++;"), "and counts the block");
        check(live(g, "MarshintineToolWear.useBreak(selectedSlot, menu.invIds[selectedSlot], tid & 0xFF)"), "and wears the tool");
        check(live(g, "MarshintineEnchants.fortuneRoll(heldEnch(MarshintineEnchants.FORTUNE), worldRng)"), "with Fortune still rolled");
        // no hook from v0.1.91-0.1.93 sits behind a line comment
        int hidden = 0; String firstHidden = "";
        for (String f : new String[]{"MarshintineGameApp.java", "BetaMenuSystem.java", "MarshintineInputHandler.java", "MarshintineWorldLifecycle.java", "MarshintinePlayerData.java"})
            for (String l : Files.readAllLines(Path.of("src/main/java/xyz/etworks/marshintine/" + f))) {
                int c = l.indexOf("// v0.1.9"); if (c < 0) continue;
                String rest = l.substring(c);
                if (rest.matches(".*\\w\\([^)]*\\)\\s*[;{].*")) { hidden++; if (firstHidden.isEmpty()) firstHidden = f + ": " + rest.substring(0, Math.min(80, rest.length())); }
            }
        check(hidden == 0, "no code hides behind a version comment (" + firstHidden + ")");

        // ---- the recipe book button ----
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("look").resolve("realms.txt"));
        GameOptions.file = Files.createTempDirectory("lookopt").resolve("options.properties");
        GameOptions.recipeBook = true;
        m.screen = BetaMenuSystem.Screen.INVENTORY;
        int w = 1280, h = 720, px0 = w / 2 - 190, py0 = h / 2 - 145;
        m.handleClick(px0 + BetaMenuSystem.BOOK_BTN_X + 5, py0 + BetaMenuSystem.BOOK_BTN_Y + 5, w, h, false, null);
        check(!GameOptions.recipeBook, "the book button hides the recipe guide");
        GameOptions.recipeBook = true; GameOptions.save(); GameOptions.recipeBook = false; GameOptions.load();
        check(GameOptions.recipeBook, "and its choice is saved in options");
        m.screen = BetaMenuSystem.Screen.CRAFTING_TABLE;
        m.handleClick(px0 + BetaMenuSystem.BOOK_BTN_X + 5, py0 + BetaMenuSystem.BOOK_BTN_Y + 5, w, h, false, null);
        check(!GameOptions.recipeBook, "the crafting table has the button too");
        check(String.join("\n", b).contains("if (bx >= 6 && GameOptions.recipeBook)"), "the guide is drawn only while the book is open");

        // ---- the layout ----
        boolean apart = true;
        for (int i = 0; i < 4; i++) {
            int x = BetaMenuSystem.armourSlotX(i), y = BetaMenuSystem.armourSlotY(i);
            apart &= x + 36 <= 106 && y >= 26 && y + 36 <= 134;
            for (int j = 0; j < i; j++) apart &= !(x == BetaMenuSystem.armourSlotX(j) && y == BetaMenuSystem.armourSlotY(j));
        }
        check(apart, "the four armour slots sit in a 2x2 block left of the player");
        check(BetaMenuSystem.INV_MODEL_CX + 49 <= BetaMenuSystem.INV_CRAFT_X && BetaMenuSystem.INV_MODEL_CX - 49 >= 106, "the player's box fits between the armour and the crafting grid");
        m.screen = BetaMenuSystem.Screen.INVENTORY; m.cursorId = 122; m.cursorCount = 1; m.cursorTag = 0; m.armorIds[0] = 0;
        m.handleClick(px0 + BetaMenuSystem.armourSlotX(0) + 10, py0 + BetaMenuSystem.armourSlotY(0) + 10, w, h, false, null);
        check(m.armorIds[0] == 122 && m.cursorId == 0, "an iron helmet goes into the new helmet slot");
        m.cursorId = 125; m.cursorCount = 1;
        m.handleClick(px0 + BetaMenuSystem.armourSlotX(3) + 10, py0 + BetaMenuSystem.armourSlotY(3) + 10, w, h, false, null);
        check(m.armorIds[3] == 125, "and boots into the boots slot");

        // ---- the player model ----
        String gs = String.join("\n", g);
        check(gs.contains("menu.avatarDrawer = this::drawInventoryAvatar") && String.join("\n", b).contains("avatarDrawer.draw(px0 + INV_MODEL_CX, py0 + INV_MODEL_FOOT"), "the inventory draws the player");
        int inv = gs.indexOf("void drawInventoryAvatar("), tp = gs.indexOf("private void drawAvatar(");
        String invBody = gs.substring(inv, gs.indexOf("private static void drawMcPart", inv));
        String tpBody = gs.substring(tp, gs.indexOf("private static void drawMcPart", tp));
        boolean sameParts = true;
        for (String part : new String[]{"0, 0, 8, 8, 8)", "32, 0, 8, 8, 8)", "16, 16, 8, 12, 4)", "16, 32, 8, 12, 4)", "40, 16, menu.slimArms ? 3 : 4, 12, 4)", "40, 32, menu.slimArms", "32, 48, menu.slimArms", "48, 48, menu.slimArms", "0, 16, 4, 12, 4)", "0, 32, 4, 12, 4)", "16, 48, 4, 12, 4)", "0, 48, 4, 12, 4)"})
            sameParts &= invBody.contains(part) && tpBody.contains(part);
        check(sameParts, "it uses every skin part and outer layer the third-person model does, slim arms included");
        check(invBody.contains("skinTexId") && invBody.contains("GL_ALPHA_TEST"), "with the player's own skin, see-through layer pixels kept see-through");

        // ---- the shimmer ----
        boolean pink = true; float minA = 1, maxA = 0;
        for (float t = 0; t < 10; t += 0.37f) for (float u = 0; u <= 1; u += 0.25f) {
            float[] c = BetaMenuSystem.shimmerAt(u, 0.5f, t);
            pink &= c[0] >= 0.95f && c[2] > c[1] && c[2] >= 0.6f;
            minA = Math.min(minA, c[3]); maxA = Math.max(maxA, c[3]);
        }
        check(pink, "the shimmer is pink to violet, never another colour");
        check(minA > 0.05f && maxA > 0.5f, "it always glows a little and flares bright in its bands");
        String bs = String.join("\n", b);
        check(bs.contains("glBlendFunc(GL_SRC_ALPHA, GL_ONE);   // added on top: only the item's own pixels light up") && bs.contains("static void ic(float r, float g, float b)"), "it re-draws the icon, tinted, added on top (so only the item shines)");
        check(gs.contains("menu.drawEnchantShimmer(sx + 6, startY + 5, slotSize - 12, bid)") && gs.contains("MarshintineEnchants.any(menu.invTags[selectedSlot])) {"), "the hotbar and the held item shimmer too");

        System.out.println(fails == 0 ? "ALL " + n + " LOOKING GLASS CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
