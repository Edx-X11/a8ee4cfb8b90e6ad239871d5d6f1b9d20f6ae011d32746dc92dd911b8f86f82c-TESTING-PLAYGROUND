package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.89: The Two Hearts. Heartsteel, its tools, and the Twinheart. */
public class V0189TwoHeartsTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        check(MarshintineItemRegistry.LAST_EXTRA >= 522, "items run to 522");
        String[] keys = {"twinheart", "heartsteel", "heartsteel_pickaxe", "heartsteel_axe", "heartsteel_shovel", "heartsteel_hoe", "heartsteel_sword"};
        boolean ok = true; Set<Integer> icons = new HashSet<>();
        for (int i = 0; i < 7; i++) { var d = MarshintineItemRegistry.get(516 + i); ok &= d != null && keys[i].equals(d.key); int[] ic = MarshintineAtlasExt2.icon16(516 + i); ok &= ic != null; if (ic != null) icons.add(Arrays.hashCode(ic)); }
        check(ok && icons.size() == 7, "516 Twinheart, 517 heartsteel, 518..522 its tools, each with its own icon");
        var p = MarshintineItemRegistry.get(518);
        check(p.toolTier == 7 && p.miningEfficiency == 14f, "heartsteel tools are tier 7, speed 14: the best");
        check(MarshintineTools121.canHarvest(518, MarshintineStates114.STONE_HOST, MarshintineAbyss.S_ABYSSITE_ORE), "and mine everything");

        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int RS = MarshintineVoidRifts.RIFT_SHARD, AB = MarshintineAbyss.ABYSSITE, RH = MarshintineAbyss.ROOTHEART;
        int[] o = (int[]) mbr.invoke(null, (Object) new int[]{0, 0, 0, RS, AB, RH, 0, 0, 0});
        check(o != null && o[0] == 517 && o[1] == 2, "a rift shard, abyssite and a rootheart in a row forge two heartsteel");
        int[] bad = (int[]) mbr.invoke(null, (Object) new int[]{0, 0, 0, RH, AB, RS, 0, 0, 0});
        check(bad == null || bad[0] != 517, "only in that order");
        int VH = MarshintineVoidRifts.VOID_HEART, HS = MarshintineRootmother.HEARTSEED;
        int[] t1 = (int[]) mbr.invoke(null, (Object) new int[]{VH, HS, 0, 0, 0, 0, 0, 0, 0});
        int[] t2 = (int[]) mbr.invoke(null, (Object) new int[]{0, 0, 0, 0, 0, 0, 0, HS, VH});
        check(t1 != null && t1[0] == 516 && t2 != null && t2[0] == 516, "the two hearts side by side, either way round, become the Twinheart");
        int[] t3 = (int[]) mbr.invoke(null, (Object) new int[]{VH, 0, HS, 0, 0, 0, 0, 0, 0});
        check(t3 == null || t3[0] != 516, "not when they're apart");
        int H = 517, S = 12;
        int[][] g = {{H, H, H, 0, S, 0, 0, S, 0}, {H, H, 0, H, S, 0, 0, S, 0}, {0, H, 0, 0, S, 0, 0, S, 0}, {H, H, 0, 0, S, 0, 0, S, 0}, {0, H, 0, 0, H, 0, 0, S, 0}};
        boolean rec = true;
        for (int i = 0; i < 5; i++) { int[] r = (int[]) mbr.invoke(null, (Object) g[i]); rec &= r != null && r[0] == 518 + i; }
        check(rec, "every heartsteel tool crafts in the grid");

        // ---- both arcs' gifts ----
        check(MarshintineRiftcraft.isPocketTool(518) && MarshintineRiftcraft.isPocketTool(519) && MarshintineRiftcraft.isPocketTool(520) && !MarshintineRiftcraft.isPocketTool(522), "the pickaxe, axe and shovel pocket what they dig");
        check(MarshintineAbyss.isTunnelTool(518) && MarshintineAbyss.isTunnelTool(520) && !MarshintineAbyss.isTunnelTool(519), "the pickaxe and shovel tunnel");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("held == MarshintineHeartsteel.HS_SWORD) && ") && app.contains("(menu.invIds[selectedSlot] & 0xFFFF) == MarshintineHeartsteel.HS_SWORD))"), "the sword throws what it strikes and heals on a kill");

        // ---- the Twinheart ----
        check(app.contains("(menu.invIds[s] & 0xFFFF) == MarshintineHeartsteel.TWINHEART) && menu.invCounts[s] > 0"), "carrying it, the anchor recall crosses worlds");
        check((app.contains("int targetMaxHp = twin ? MarshintineHeartsteel.TWIN_MAX_HP") || app.contains("int targetMaxHp = (twin ? MarshintineHeartsteel.TWIN_MAX_HP")) && MarshintineHeartsteel.TWIN_MAX_HP == 40, "it raises your health to forty");
        int healed = 0; for (int i = 0; i < 401; i++) healed += MarshintineHeartsteel.regen(0.05f, true, true);
        check(healed >= 9 && healed <= 10, "it heals a point every two seconds (" + healed + " in 20 s)");
        int none = 0; for (int i = 0; i < 200; i++) none += MarshintineHeartsteel.regen(0.05f, false, true) + MarshintineHeartsteel.regen(0.05f, true, false);
        check(none == 0, "only while carried, and only when hurt");
        String ids = Files.readString(Path.of("IDS.md")), data = Files.readString(Path.of("data/marshintine_items.rbis")), recs = Files.readString(Path.of("data/marshintine_recipes.rbis"));
        boolean listed = true; for (int i = 516; i <= 522; i++) listed &= ids.contains("| " + i + " | ") && data.contains("id: " + i + ",");
        check(listed && recs.contains("\"marshintine:twinheart\"") && recs.contains("\"marshintine:heartsteel_sword\", count: 1"), "listed in IDS.md, the item data and the recipe book");
        System.out.println(fails == 0 ? "ALL " + n + " V0189 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
