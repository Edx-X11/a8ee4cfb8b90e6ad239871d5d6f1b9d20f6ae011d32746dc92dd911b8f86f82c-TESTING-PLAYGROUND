package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.87: The Depths Awaken, part six. The rootwood tools, and an audit of the arc so far. */
public class V0187RootwoodTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        String[] keys = {"rootwood_pickaxe", "rootwood_axe", "rootwood_shovel", "rootwood_hoe", "rootwood_sword"};
        boolean ok = true; Set<Integer> icons = new HashSet<>();
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(510 + i); ok &= d != null && keys[i].equals(d.key) && d.toolTier == 4; int[] ic = MarshintineAtlasExt2.icon16(510 + i); ok &= ic != null; if (ic != null) icons.add(Arrays.hashCode(ic)); }
        check(MarshintineItemRegistry.LAST_EXTRA >= 514 && ok && icons.size() == 5, "510..514 the rootwood tools, tier 4, each with its own icon");
        check(MarshintineItemRegistry.get(510).miningEfficiency == 8f, "speed 8");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int R = 507, S = 12;
        int[][] g = {{R, R, R, 0, S, 0, 0, S, 0}, {R, R, 0, R, S, 0, 0, S, 0}, {0, R, 0, 0, S, 0, 0, S, 0}, {R, R, 0, 0, S, 0, 0, S, 0}, {0, R, 0, 0, R, 0, 0, S, 0}};
        boolean rec = true;
        for (int i = 0; i < 5; i++) { int[] o = (int[]) mbr.invoke(null, (Object) g[i]); rec &= o != null && o[0] == 510 + i; }
        check(rec, "every rootwood tool crafts from abyss root in the grid");
        check(Files.readString(Path.of("data/marshintine_recipes.rbis")).contains("\"marshintine:rootwood_sword\", count: 1"), "and is in the recipe book");
        Random rng = new Random(3); int fed = 0;
        for (int i = 0; i < 10000; i++) fed += MarshintineRootwood.feedOnBreak(510, rng);
        check(fed > 850 && fed < 1150, "a rootwood pickaxe feeds you about one break in ten (" + fed + " in 10000)");
        int other = 0; for (int i = 0; i < 2000; i++) other += MarshintineRootwood.feedOnBreak(499, rng) + MarshintineRootwood.feedOnBreak(514, rng);
        check(other == 0, "other tools (and the sword, digging) never do");
        check(MarshintineRootwood.feedOnKill(514) == 2 && MarshintineRootwood.feedOnKill(510) == 0, "the rootwood sword feeds you 2 a kill");
        var h = new MarshintineHunger(); h.hunger = 10; int before = h.hunger; h.eat(1, 0.2f);
        check(h.hunger == before + 1, "the food goes into the hunger bar");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineRootwood.feedOnBreak(tool, worldRng)") && app.contains("MarshintineRootwood.feedOnKill(menu.invIds[selectedSlot] & 0xFFFF)"), "the game feeds you on breaks and kills");
        String ids = Files.readString(Path.of("IDS.md")), data = Files.readString(Path.of("data/marshintine_items.rbis"));
        boolean listed = true; for (int i = 510; i <= 514; i++) listed &= ids.contains("| " + i + " | ") && data.contains("id: " + i + ",");
        check(listed, "listed in IDS.md and the item data");

        // ---- the audit ----
        check(MarshintineHostiles.isHarmless(MarshintineLanternMoths.MOTH) && !MarshintineHostiles.isHarmless(MarshintineGloomrays.GLOOMRAY), "moths are marked harmless; rays are not");
        check(app.contains("!MarshintineHostiles.isHarmless(m.kind) && Math.hypot(m.x - px, m.z - pz) < 64) near++;"), "harmless moths no longer fill the monster cap");
        float[] def = MarshintineMachinesGlue.kindColour(-1);
        boolean colours = true; for (int k : new int[]{31, 32, 33, 34}) colours &= !Arrays.equals(MarshintineMachinesGlue.kindColour(k), def);
        check(colours, "the deep and void creatures have their own colours on the map");
        int H = MarshintineStates114.STONE_HOST, J = MarshintineLanternMoths.S_MOTH_JAR;
        check(!MarshintineAbyss.takesAlong(H, J, H, J, false), "an abyssite pickaxe no longer smashes a second moth jar");
        System.out.println(fails == 0 ? "ALL " + n + " V0187 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
