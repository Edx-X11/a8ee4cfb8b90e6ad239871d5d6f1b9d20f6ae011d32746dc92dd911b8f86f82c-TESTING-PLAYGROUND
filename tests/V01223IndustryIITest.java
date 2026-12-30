package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.223 Highland Industry II: the hand crank, the trip hammer and grit, the Croft Harvester, and the kiln's ore fix. */
public class V01223IndustryIITest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final class W implements MarshintineIndustry.World {
        final Map<String, int[]> cells = new HashMap<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        void part(int x, int y, int z, int flat, int meta) { cells.put(k(x, y, z), new int[]{195, flat, meta, 0}); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return 0; }
        public boolean loaded(int x, int z) { return true; }
        List<int[]> places() { List<int[]> l = new ArrayList<>(); for (String s : cells.keySet()) { String[] p = s.split(","); l.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); } return l; }
    }
    static int[] kiln(int id) { MarshintineKiln.Recipe r = MarshintineKiln.find(new int[]{id, 0, 0, 0, 0}, new int[]{1, 0, 0, 0, 0}); return r == null ? null : new int[]{r.out, r.outCount}; }

    public static void main(String[] args) throws Exception {
        int CR = MarshintineIndustry.CRANK, HM = MarshintineIndustry.HAMMER, HV = MarshintineIndustry.HARVESTER, CG = MarshintineIndustry.COBALT_GRIT, RG = MarshintineIndustry.ROSE_GRIT, AX = MarshintineIndustry.AXLE;
        boolean reg = MarshintineItemRegistry.LAST_EXTRA >= 1282 && CR == 1278 && HM == 1279 && HV == 1280 && CG == 1281 && RG == 1282;
        for (int id = 1278; id <= 1280; id++) if (!MarshintineFlatBlocks.isFlat(id) || !MarshintineIndustry.owns(id) || MarshintineItemRegistry.get(id) == null) reg = false;
        for (int id = 1281; id <= 1282; id++) if (MarshintineFlatBlocks.isFlat(id) || MarshintineItemRegistry.get(id) == null || !MarshintineIndustry.isGrit(id)) reg = false;
        check("three blocks and two grits, 1278..1282", reg);
        check("recipes: crank, trip hammer, harvester", Arrays.equals(craft(new int[]{12, 12, 0, 0, 12, 0, 0, 10, 0}), new int[]{CR, 1})
                && Arrays.equals(craft(new int[]{85, 85, 85, 0, AX, 0, 171, 171, 171}), new int[]{HM, 1}) && Arrays.equals(craft(new int[]{12, 12, 12, 10, AX, 10, 10, 10, 10}), new int[]{HV, 1}));
        check("the trip hammer: two grit from one ore", Arrays.equals(MarshintineIndustry.work(HM, 83), new int[]{CG, 2}) && Arrays.equals(MarshintineIndustry.work(HM, 7), new int[]{RG, 2}) && MarshintineIndustry.work(HM, 171) == null);
        check("the kiln smelts ore and grit (the old gap mended)", Arrays.equals(kiln(83), new int[]{85, 1}) && Arrays.equals(kiln(7), new int[]{87, 1}) && Arrays.equals(kiln(CG), new int[]{85, 1}) && Arrays.equals(kiln(RG), new int[]{87, 1}));
        MarshintineIndustry.Box b = new MarshintineIndustry.Box(); b.in = 83; b.inCount = 1;
        for (int i = 0; i < 49; i++) MarshintineIndustry.step(HM, b, 1f, 0.1f);
        check("a cobalt ore crushed in five seconds", b.outCount == 0 && MarshintineIndustry.step(HM, b, 1f, 0.11f) && b.out == CG && b.outCount == 2);

        W w = new W(); w.part(0, 65, 0, CR, 0); w.part(0, 64, 0, MarshintineIndustry.HOUSING, 0); w.part(1, 64, 0, HM, 0);
        MarshintineIndustry.CRANKED.clear(); MarshintineIndustry.BOXES.clear();
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("an unwound crank gives nothing", MarshintineIndustry.speedAt(1, 64, 0) == 0f);
        MarshintineIndustry.wind(0, 65, 0);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("wound, it turns the housing and the hammer", MarshintineIndustry.speedAt(1, 64, 0) == 1f && MarshintineIndustry.output(w, CR, 0, 0, 65, 0, 1f) == MarshintineIndustry.CRANK_POWER);
        MarshintineIndustry.Box hb = MarshintineIndustry.box(MarshintineStorage.chestKey(1, 64, 0)); hb.in = 83; hb.inCount = 4;
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("a working hammer needs 6: a crank's worth", MarshintineIndustry.speedAt(1, 64, 0) == 1f);
        w.part(2, 64, 0, HM, 0); w.part(0, 64, 1, HM, 0); MarshintineIndustry.box(MarshintineStorage.chestKey(0, 64, 1)).in = 83; MarshintineIndustry.box(MarshintineStorage.chestKey(0, 64, 1)).inCount = 1;
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("two hammers on one crank: half speed", Math.abs(MarshintineIndustry.speedAt(0, 64, 1) - 0.5f) < 1e-4);
        check("a crank turns what's under it, not beside it", MarshintineIndustry.reaches(CR, 0, 0, -1, 0) && !MarshintineIndustry.reaches(CR, 0, 1, 0, 0));
        MarshintineIndustry.BOXES.clear(); MarshintineIndustry.CRANKED.clear();

        // the harvester's choices and its replanting
        Map<String, int[]> field = new HashMap<>();
        MarshintineIndustry.Crops crops = new MarshintineIndustry.Crops() {
            public int[] crop(int x, int y, int z) { return field.get(x + "," + y + "," + z); }
            public List<int[]> cut(int x, int y, int z) { field.put(x + "," + y + "," + z, new int[]{0, 0}); return new ArrayList<>(List.of(new int[]{155, 2})); }
        };
        field.put("3,64,0", new int[]{0, 1}); field.put("1,64,1", new int[]{0, 1}); field.put("2,64,2", new int[]{0, 0}); field.put("6,64,0", new int[]{0, 1}); field.put("0,66,0", new int[]{0, 1});
        List<int[]> ripe = MarshintineIndustry.ripeAround(crops, 0, 64, 0);
        check("it reaches ripe crops in its 9 by 9 patch, nearest first, and leaves the unripe", ripe.size() == 2 && ripe.get(0)[0] == 1 && ripe.get(1)[0] == 3);
        List<int[]> harvest = new ArrayList<>(List.of(new int[]{155, 1}, new int[]{458, 2}));
        check("replanting takes one seed from the harvest", MarshintineIndustry.takeSeed(harvest, 458) && harvest.get(1)[1] == 1 && !MarshintineIndustry.takeSeed(new ArrayList<>(List.of(new int[]{155, 1})), 458));
        List<int[]> one = new ArrayList<>(List.of(new int[]{460, 1}));
        check("a tattie that is its own seed goes back in the ground", MarshintineIndustry.takeSeed(one, 460) && one.isEmpty());

        boolean icons = true; for (int id = 1278; id <= 1282; id++) if (opaque(MarshintineIndustry.iconAt(id, 64)) < 150) icons = false;
        check("icons (grit as a heap of grains)", icons);
        String ind = src("MarshintineIndustry.java");
        check("the harvester needs power only with ripe crops in reach, and stores into a chest beside it or on the ground", ind.contains("HARVESTING.contains(key(c[0], c[1], c[2]))") && ind.contains("static void store(") && ind.contains("app.drops.add(new MarshintineGameApp.ItemDrop(id, x + 0.5, y + 1.1, z + 0.5))"));
        check("winding a crank is a little tiring", ind.contains("app.hungerState.addExhaustion(0.4f)"));
        check("stems are left to grow their fruit", ind.contains("k == MarshintineFarm.PUMPKIN_STEM || k == MarshintineFarm.MELON_STEM"));
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1282, key: \"rose_grit\"") && Files.readString(Paths.get("IDS.md")).contains("| 1280 | croft_harvester |"));

        System.out.println("V01223IndustryIITest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01223 INDUSTRY II CHECKS PASSED");
        System.exit(0);
    }
}
