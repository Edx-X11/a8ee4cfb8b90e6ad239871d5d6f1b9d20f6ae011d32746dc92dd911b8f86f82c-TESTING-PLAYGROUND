package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.229 the Power Update: the biofuel generator, composter, solar panel, flywheel battery and wind turbine. */
public class V01229PowerTest {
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
        void solid(int x, int y, int z) { cells.put(k(x, y, z), new int[]{3, 0, 0, 0}); }
        void water(int x, int y, int z) { cells.put(k(x, y, z), new int[]{6, 0, 0, 0}); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return c(x, y, z)[3]; }
        public boolean loaded(int x, int z) { return true; }
        List<int[]> places() { List<int[]> l = new ArrayList<>(); for (String s : cells.keySet()) { if (cells.get(s)[1] == 0) continue; String[] p = s.split(","); l.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); } return l; }
    }
    static float speed(int x, int y, int z) { return MarshintineIndustry.speedAt(x, y, z); }

    public static void main(String[] args) throws Exception {
        int BG = MarshintineIndustry.BIOGEN, CP = MarshintineIndustry.COMPOSTER, SP = MarshintineIndustry.SOLAR, BT = MarshintineIndustry.BATTERY, WT = MarshintineIndustry.TURBINE;
        boolean reg = BG == 1292 && CP == 1293 && SP == 1294 && BT == 1295 && WT == 1296 && MarshintineItemRegistry.LAST_EXTRA >= 1296;
        for (int id = 1292; id <= 1296; id++) if (!MarshintineFlatBlocks.isFlat(id) || !MarshintineIndustry.owns(id) || MarshintineItemRegistry.get(id) == null) reg = false;
        check("five blocks, 1292..1296", reg);
        check("generators, a machine, and a carrier", MarshintineIndustry.isGenerator(BG) && MarshintineIndustry.isGenerator(SP) && MarshintineIndustry.isGenerator(WT) && MarshintineIndustry.isMachine(CP) && !MarshintineIndustry.isMachine(BT) && !MarshintineIndustry.isGenerator(BT));
        check("recipes", Arrays.equals(craft(new int[]{171, 171, 171, 171, 8, 171, 171, 1272, 171}), new int[]{BG, 1}) && Arrays.equals(craft(new int[]{10, 10, 10, 10, 0, 10, 10, 1272, 10}), new int[]{CP, 1})
                && Arrays.equals(craft(new int[]{26, 26, 26, 85, 85, 85, 0, 1272, 0}), new int[]{SP, 1}) && Arrays.equals(craft(new int[]{85, 25, 85, 25, 1273, 25, 85, 25, 85}), new int[]{BT, 1})
                && Arrays.equals(craft(new int[]{1275, 1275, 1275, 85, 1272, 85, 85, 1273, 85}), new int[]{WT, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 10, 1272, 10, 10, 10, 10}), new int[]{MarshintineIndustry.WATERWHEEL, 1}) && Arrays.equals(craft(new int[]{171, 171, 171, 85, 1272, 85, 171, 171, 171}), new int[]{MarshintineIndustry.GRINDER, 1}));

        // ---- biofuel ----
        check("it burns plant matter and wood, not sulphur, soil or lava", MarshintineIndustry.burnSeconds(5) == 6f && MarshintineIndustry.burnSeconds(MarshintineFarm.BARLEY_SEEDS) == 6f && MarshintineIndustry.burnSeconds(4) == 15f
                && MarshintineIndustry.burnSeconds(27) > 0 && MarshintineIndustry.burnSeconds(196) == 0 && MarshintineIndustry.burnSeconds(2) == 0 && MarshintineIndustry.burnSeconds(452) == 0 && MarshintineIndustry.burnSeconds(171) == 0);
        MarshintineIndustry.Box g = new MarshintineIndustry.Box(); g.in = 5; g.inCount = 2;
        MarshintineIndustry.burn(g, 0.1f);
        check("lit: one leaf taken, six seconds of fire", g.done == 6f && g.inCount == 1);
        for (int i = 0; i < 62; i++) MarshintineIndustry.burn(g, 0.1f);
        check("when it's out, the next is lit", g.inCount == 0 && g.done > 5.8f);
        for (int i = 0; i < 70; i++) MarshintineIndustry.burn(g, 0.1f);
        check("and then it goes cold", g.done == 0f && g.inCount == 0);
        W w = new W(); MarshintineIndustry.BOXES.clear();
        w.part(0, 10, 0, BG, 0); w.part(1, 10, 0, MarshintineIndustry.FAN, 1); w.part(-1, 10, 0, MarshintineIndustry.FAN, 3);
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("cold, it gives nothing", speed(1, 10, 0) == 0f);
        MarshintineIndustry.box(MarshintineStorage.chestKey(0, 10, 0)).done = 10f;
        MarshintineIndustry.solve(w, w.places(), 1f);
        check("burning, 8 power: two fans at full speed", speed(1, 10, 0) == 1f && MarshintineIndustry.POWER.get(MarshintineIndustry.key(1, 10, 0))[0] == 8f);
        check("belts and chutes feed it", MarshintineIndustry.canLoad(BG, null, 4, 5) == 5 && MarshintineIndustry.canLoad(BG, null, 196, 1) == 0);
        MarshintineIndustry.BOXES.clear();

        // ---- the composter ----
        MarshintineIndustry.Box c = new MarshintineIndustry.Box(); c.in = 5; c.inCount = 9;
        int meals = 0; for (int i = 0; i < 200; i++) if (MarshintineIndustry.step(CP, c, 1f, 0.1f)) meals++;
        check("four plant things to a bone meal, two seconds each", meals == 2 && c.outCount == 2 && c.out == 463 && c.inCount == 0 && c.level == 1);
        check("it takes plant matter only", MarshintineIndustry.canLoad(CP, null, MarshintineFarm.TATTIE, 3) == 3 && MarshintineIndustry.canLoad(CP, null, 171, 1) == 0 && MarshintineIndustry.compostable(MarshintineFarm.COMPOST));
        Path tmp = Files.createTempDirectory("power");
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Box keep = MarshintineIndustry.box("3,4,5"); keep.in = 5; keep.inCount = 2; keep.level = 3; keep.done = 0.5f;
        MarshintineIndustry.Box fire = MarshintineIndustry.box("6,7,8"); fire.done = 42f;
        MarshintineIndustry.CHARGE.put("9,9,9", 1234.5f);
        MarshintineIndustry.save(); MarshintineIndustry.BOXES.clear(); MarshintineIndustry.CHARGE.clear();
        MarshintineIndustry.open(tmp);
        MarshintineIndustry.Box k2 = MarshintineIndustry.BOXES.get("3,4,5"), f2 = MarshintineIndustry.BOXES.get("6,7,8");
        check("a composter's count towards its next meal, a generator's fire, a battery's charge: all kept", k2 != null && k2.level == 3 && Math.abs(k2.done - 0.5f) < 1e-4 && f2 != null && Math.abs(f2.done - 42f) < 1e-3
                && Math.abs(MarshintineIndustry.charge("9,9,9") - 1234.5f) < 1e-2);
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("industry.txt"), "a 171 5 0 0 0.25\nb 5 1 0 0 0 9\n");
        MarshintineIndustry.open(tmp);
        check("older box lines (no level) still load; a level is kept within bounds", MarshintineIndustry.BOXES.get("a").inCount == 5 && MarshintineIndustry.BOXES.get("a").level == 0 && MarshintineIndustry.BOXES.get("b").level == 3);
        MarshintineIndustry.open(null);

        // ---- the sun ----
        W sw = new W(); sw.part(0, 10, 0, SP, 0); sw.part(0, 9, 0, MarshintineIndustry.HOUSING, 0); sw.part(1, 9, 0, MarshintineIndustry.FAN, 1);
        MarshintineIndustry.sun = 1f;
        check("full sun: 3 power", MarshintineIndustry.output(sw, SP, 0, 0, 10, 0, 1f) == 3f);
        MarshintineIndustry.solve(sw, sw.places(), 1f);
        check("a panel on a housing drives a fan", speed(1, 9, 0) == 1f);
        MarshintineIndustry.sun = 0.4f;
        check("rain or evening: less", Math.abs(MarshintineIndustry.output(sw, SP, 0, 0, 10, 0, 1f) - 1.2f) < 1e-5);
        MarshintineIndustry.sun = 0f;
        check("night: none", MarshintineIndustry.output(sw, SP, 0, 0, 10, 0, 1f) == 0f);
        MarshintineIndustry.sun = 1f; sw.solid(0, 14, 0);
        check("it needs open sky above it", MarshintineIndustry.output(sw, SP, 0, 0, 10, 0, 1f) == 0f);
        check("the panel joins only what's under or over it", MarshintineIndustry.reaches(SP, 0, 0, -1, 0) && !MarshintineIndustry.reaches(SP, 0, 1, 0, 0));

        // ---- the battery ----
        MarshintineIndustry.CHARGE.clear();
        W bw = new W();
        bw.water(0, 10, 1); bw.part(0, 10, 0, MarshintineIndustry.WATERWHEEL, 0); bw.part(0, 10, -1, MarshintineIndustry.AXLE, 2); bw.part(0, 10, -2, BT, 0);
        MarshintineIndustry.solve(bw, bw.places(), 1f);
        long bk = MarshintineIndustry.key(0, 10, -2);
        check("spare power charges it (4 a second from a still waterwheel)", MarshintineIndustry.FLOW.get(bk) == 4f);
        MarshintineIndustry.flow(MarshintineStorage.chestKey(0, 10, -2), 4f, 10f);
        check("ten seconds: 40 stored", Math.abs(MarshintineIndustry.charge(MarshintineStorage.chestKey(0, 10, -2)) - 40f) < 1e-4);
        bw.part(0, 10, -3, MarshintineIndustry.HOUSING, 0); bw.part(1, 10, -3, MarshintineIndustry.FAN, 1); bw.part(-1, 10, -3, MarshintineIndustry.FAN, 3); bw.part(0, 11, -3, MarshintineIndustry.FAN, 0); bw.part(0, 10, -4, MarshintineIndustry.FAN, 0);
        MarshintineIndustry.solve(bw, bw.places(), 1f);
        check("when four fans need 8 and the wheel gives 4, the battery makes up the rest", MarshintineIndustry.FLOW.get(bk) == -4f && speed(1, 10, -3) == 1f);
        boolean dry = false; for (int i = 0; i < 20 && !dry; i++) dry = MarshintineIndustry.flow(MarshintineStorage.chestKey(0, 10, -2), -4f, 1f);
        check("until it runs dry (and says so, so the networks are worked out again)", dry && MarshintineIndustry.charge(MarshintineStorage.chestKey(0, 10, -2)) == 0f);
        MarshintineIndustry.solve(bw, bw.places(), 1f);
        check("then everything turns at half speed", Math.abs(speed(1, 10, -3) - 0.5f) < 1e-6);
        MarshintineIndustry.CHARGE.put("x", MarshintineIndustry.BATTERY_CAPACITY - 1f);
        check("a full battery says so", MarshintineIndustry.flow("x", 8f, 1f) && MarshintineIndustry.charge("x") == MarshintineIndustry.BATTERY_CAPACITY && !MarshintineIndustry.flow("x", 8f, 1f));
        check("it gives at most 8 a second", MarshintineIndustry.BATTERY_RATE == 8f && src("MarshintineIndustry.java").contains("float give = Math.min(BATTERY_RATE, demand - supply);"));
        MarshintineIndustry.CHARGE.clear();

        // ---- the turbine ----
        W tw = new W(); tw.part(0, 140, 0, WT, 0);
        float hi = MarshintineIndustry.output(tw, WT, 0, 0, 140, 0, 1f);
        W lw = new W(); lw.part(0, 70, 0, WT, 0);
        float lo = MarshintineIndustry.output(lw, WT, 0, 0, 70, 0, 1f);
        check("by height: 6 low down to 32 high up", lo >= 6f && lo < 12f && hi == 27f && MarshintineIndustry.output(tw, WT, 0, 0, 400, 0, 1f) == 32f);
        check("more in a storm", MarshintineIndustry.output(tw, WT, 0, 0, 140, 0, 1.8f) > hi * 1.7f);
        tw.solid(2, 141, -1); tw.solid(-2, 139, -1); tw.solid(3, 140, -1); tw.solid(0, 143, -1);
        check("it needs its disc of open air (seven blocks across)", MarshintineIndustry.output(tw, WT, 0, 0, 140, 0, 1f) == 0f);
        check("models: blades drawn turning, a third of a turn apart", MarshintineIndustry.blade().size() == 3 && src("MarshintineIndustry.java").contains("glRotatef(ang * 1.6f + k * 120f, 0, 0, 1)"));
        boolean icons = true; for (int id = 1292; id <= 1296; id++) if (opaque(MarshintineIndustry.iconAt(id, 32)) < 120) icons = false;
        check("all five have icons and models", icons && MarshintineIndustry.still(BG).size() >= 5 && MarshintineIndustry.still(SP).size() >= 10 && !MarshintineIndustry.turning(BT)[0].isEmpty());

        System.out.println("V01229PowerTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01229 POWER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
