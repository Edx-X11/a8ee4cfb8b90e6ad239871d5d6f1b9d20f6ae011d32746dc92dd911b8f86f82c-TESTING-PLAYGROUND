package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.166 Chest Tiers: bands, pages, refunds, barrels' hoops, the chest sound. */
public class V01166TiersTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static final Map<Long, int[]> W = new HashMap<>();
    static long k(int x, int y, int z) { return ((long) x << 40) ^ ((long) y << 20) ^ z; }
    static final MarshintineChests.Cells CELLS = new MarshintineChests.Cells() {
        public int id(int x, int y, int z) { int[] c = W.get(k(x, y, z)); return c == null ? 0 : c[0]; }
        public int meta(int x, int y, int z) { int[] c = W.get(k(x, y, z)); return c == null ? 0 : c[1]; }
        public void setMeta(int x, int y, int z, int m) { int[] c = W.get(k(x, y, z)); if (c != null) c[1] = m; }
    };
    static void put(int x, int y, int z) { int m = MarshintineChests.place(CELLS, x, y, z, 0); W.put(k(x, y, z), new int[]{14, m}); }
    static String key(int[] c) { return c[0] + "," + c[1] + "," + c[2]; }

    public static void main(String[] a) {
        // items
        boolean reg = true;
        for (int id = 769; id <= 771; id++) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); reg &= d != null && d.key.endsWith("_band"); int n = 0; for (int p : MarshintineChests.icon16(id)) if (p != 0) n++; reg &= n > 40 && MarshintineAtlasExt2.icon16(id) != null; }
        check("three bands, each with a picture", reg && MarshintineItemRegistry.LAST_EXTRA >= 771);
        int[] cb = MarshintineChests.recipe(new int[]{85, 85, 85, 85, 10, 85, 85, 85, 85}, 3, 3), rg = MarshintineChests.recipe(new int[]{87, 87, 87, 87, 10, 87, 87, 87, 87}, 3, 3),
              hs = MarshintineChests.recipe(new int[]{517, 517, 517, 517, 10, 517, 517, 517, 517}, 3, 3);
        check("eight ingots round a plank make each band", cb[0] == 769 && rg[0] == 770 && hs[0] == 771);
        check("a ring with a gap makes nothing", MarshintineChests.recipe(new int[]{85, 85, 85, 85, 10, 85, 85, 0, 85}, 3, 3) == null && MarshintineChests.recipe(new int[]{85, 85, 85, 85, 0, 85, 85, 85, 85}, 3, 3) == null);
        // tiers
        put(0, 0, 0);
        check("a new chest is oak with one page", MarshintineChests.tier(CELLS.meta(0, 0, 0)) == 0 && MarshintineChests.pages(CELLS.meta(0, 0, 0)) == 1);
        check("a heartsteel band won't go on oak", MarshintineChests.upgrade(CELLS, 0, 0, 0, 771, 1) == 0);
        check("a cobalt band makes it iron-bound", MarshintineChests.upgrade(CELLS, 0, 0, 0, 769, 1) == 1 && MarshintineChests.tier(CELLS.meta(0, 0, 0)) == 1);
        check("keeping its facing", MarshintineChests.facing(CELLS.meta(0, 0, 0)) == 2);
        check("the same band twice does nothing", MarshintineChests.upgrade(CELLS, 0, 0, 0, 769, 1) == 0);
        MarshintineChests.upgrade(CELLS, 0, 0, 0, 770, 1); MarshintineChests.upgrade(CELLS, 0, 0, 0, 771, 1);
        int m = CELLS.meta(0, 0, 0);
        check("up to heartsteel: four pages, 108 slots", MarshintineChests.tier(m) == 3 && MarshintineChests.pages(m) == 4);
        check("its title names it", MarshintineChests.title(m, false).equals("HEARTSTEEL CHEST") && MarshintineChests.title(0, true).equals("LARGE CHEST"));
        check("broken, it gives back all three bands", Arrays.equals(MarshintineChests.refund(m), new int[]{769, 770, 771}) && MarshintineChests.refund(2).length == 0);
        List<String> v = MarshintineChests.view(CELLS, 0, 0, 0, V01166TiersTest::key);
        check("its screen shows four records", v.equals(List.of("0,0,0", "0,0,0#1", "0,0,0#2", "0,0,0#3")));
        put(1, 0, 0);
        check("a new oak chest won't join a heartsteel chest", !MarshintineChests.joined(CELLS.meta(1, 0, 0)));
        // a double chest needs two bands
        W.clear(); put(5, 0, 0); put(6, 0, 0);
        check("a double chest won't take one band", MarshintineChests.upgrade(CELLS, 5, 0, 0, 769, 1) == -1 && MarshintineChests.tier(CELLS.meta(5, 0, 0)) == 0);
        check("with two, both halves rise", MarshintineChests.upgrade(CELLS, 5, 0, 0, 769, 2) == 2 && MarshintineChests.tier(CELLS.meta(5, 0, 0)) == 1 && MarshintineChests.tier(CELLS.meta(6, 0, 0)) == 1);
        check("and stay joined", MarshintineChests.partner(CELLS, 5, 0, 0) != null);
        List<String> dv = MarshintineChests.view(CELLS, 6, 0, 0, V01166TiersTest::key);
        check("a double iron-bound chest shows four records, the left half first", dv.equals(List.of("5,0,0", "5,0,0#1", "6,0,0", "6,0,0#1")));
        check("whichever half is opened", dv.equals(MarshintineChests.view(CELLS, 5, 0, 0, V01166TiersTest::key)));
        check("a page key keeps its place for the save", MarshintineStorage.plainKey(MarshintineChests.pageKey("d1:3,4,5", 2)).startsWith("3,4,5") && MarshintineStorage.keyDimension(MarshintineChests.pageKey("d1:3,4,5", 2)) == 1);
        // tier looks
        float[] oakEdge = MarshintineChests.edgeColour(0), ironEdge = MarshintineChests.edgeColour(1 << 4);
        boolean metal = false; for (float[] p : MarshintineChests.bodyParts(1 << 4 | 2)) metal |= p[9] > 0;
        check("tiered chests are edged in metal", metal && ironEdge[2] > oakEdge[2]);
        boolean oakMetal = false; for (float[] p : MarshintineChests.bodyParts(2)) oakMetal |= p[9] > 0;
        check("an oak chest is all wood", !oakMetal);

        System.out.println("== V01166TiersTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
