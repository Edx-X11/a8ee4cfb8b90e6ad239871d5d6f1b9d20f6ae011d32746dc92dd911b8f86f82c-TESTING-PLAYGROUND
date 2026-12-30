package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.226 the Winnowing Fan: its draught, washing and baking, and its place on the network. */
public class V01226FanTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final class A implements MarshintineIndustry.Air {
        final Set<String> solid = new HashSet<>(), wet = new HashSet<>(), hot = new HashSet<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public boolean open(int x, int y, int z) { return !solid.contains(k(x, y, z)); }
        public boolean water(int x, int y, int z) { return wet.contains(k(x, y, z)); }
        public boolean hot(int x, int y, int z) { return hot.contains(k(x, y, z)); }
    }
    static final class W implements MarshintineIndustry.World {
        final Map<String, int[]> cells = new HashMap<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        void part(int x, int y, int z, int flat, int meta) { cells.put(k(x, y, z), new int[]{195, flat, meta, 0}); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return c(x, y, z)[3]; }
        public boolean loaded(int x, int z) { return true; }
        List<int[]> places() { List<int[]> l = new ArrayList<>(); for (String s : cells.keySet()) { if (cells.get(s)[1] == 0) continue; String[] p = s.split(","); l.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}); } return l; }
    }

    public static void main(String[] args) throws Exception {
        int FN = MarshintineIndustry.FAN, AX = MarshintineIndustry.AXLE;
        check("the fan is block 1286, a machine (load 2)", FN == 1286 && MarshintineItemRegistry.LAST_EXTRA >= 1286 && MarshintineFlatBlocks.isFlat(FN) && MarshintineIndustry.owns(FN)
                && MarshintineIndustry.isMachine(FN) && MarshintineIndustry.load(FN) == 2f && MarshintineItemRegistry.get(FN) != null);
        check("recipe", Arrays.equals(craft(new int[]{0, 10, 0, 10, AX, 10, 10, 85, 10}), new int[]{FN, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{0, 10, 0, 10, AX, 10, 0, 85, 0}), new int[]{MarshintineIndustry.HOUSING, 1})
                && Arrays.equals(craft(new int[]{85, 85, 85, 10, AX, 10, 10, 85, 10}), new int[]{MarshintineIndustry.BORE, 1}) && Arrays.equals(craft(new int[]{10, 10, 10, 10, AX, 10, 10, 10, 10}), new int[]{MarshintineIndustry.WATERWHEEL, 1}));
        check("it takes nothing in (it only blows)", MarshintineIndustry.canLoad(FN, null, 171, 1) == 0);

        // ---- the draught ----
        A a = new A();
        int[] st = MarshintineIndustry.stream(a, 0, 0, 10, 0);
        check("six blocks of open draught, north", st.length == 6 && Arrays.stream(st).allMatch(v -> v == MarshintineIndustry.AIR_STREAM));
        a.wet.add(A.k(0, 10, -2));
        st = MarshintineIndustry.stream(a, 0, 0, 10, 0);
        check("past water it washes", st[0] == MarshintineIndustry.AIR_STREAM && st[1] == MarshintineIndustry.WASH && st[2] == MarshintineIndustry.WASH && st[5] == MarshintineIndustry.WASH);
        a.hot.add(A.k(0, 10, -4));
        st = MarshintineIndustry.stream(a, 0, 0, 10, 0);
        check("then past fire it bakes instead", st[2] == MarshintineIndustry.WASH && st[3] == MarshintineIndustry.BAKE && st[4] == MarshintineIndustry.BAKE);
        a = new A(); a.solid.add(A.k(3, 10, 0));
        st = MarshintineIndustry.stream(a, 1, 0, 10, 0);
        check("something solid stops it (east)", st[0] == 0 && st[1] == 0 && st[2] == -1 && st[5] == -1);

        // ---- washing and baking ----
        Random r = new Random(5);
        int flint = 0, bog = 0, gritOut = 0;
        for (int i = 0; i < 400; i++) { for (int[] g : MarshintineIndustry.wash(98, r)) { if (g[0] == 141) flint += g[1]; if (g[0] == 912) bog += g[1]; } }
        check("gravel washes to flint, a bog iron now and then", flint == 400 && bog > 60 && bog < 150);
        for (int i = 0; i < 300; i++) for (int[] g : MarshintineIndustry.wash(MarshintineIndustry.COBALT_GRIT, r)) if (g[0] == MarshintineIndustry.COBALT_GRIT) gritOut += g[1];
        check("grit washes out a little more (about a third extra)", gritOut > 360 && gritOut < 440);
        check("dyed wool washes back to plain", MarshintineIndustry.wash(940, r).get(0)[0] == 30 && MarshintineIndustry.wash(30, r) == null);
        check("water does nothing to cobblestone", MarshintineIndustry.wash(171, r) == null);
        check("baking is the kiln's: ore and grit to ingots", Arrays.equals(MarshintineIndustry.bake(83), new int[]{85, 1}) && Arrays.equals(MarshintineIndustry.bake(MarshintineIndustry.ROSE_GRIT), new int[]{87, 1}));
        check("and nothing for what the kiln won't take", MarshintineIndustry.bake(MarshintineIndustry.FAN) == null);

        // ---- on the network ----
        W w = new W();
        w.part(0, 10, 0, MarshintineIndustry.CRANK, 0); MarshintineIndustry.wind(0, 10, 0);
        w.part(0, 9, 0, MarshintineIndustry.HOUSING, 0); w.part(1, 9, 0, FN, 1);
        w.part(-1, 9, 0, FN, 3); w.part(0, 9, 1, FN, 2); w.part(0, 9, -1, FN, 0);
        MarshintineIndustry.solve(w, w.places(), 1f);
        float[] pw = MarshintineIndustry.POWER.get(MarshintineIndustry.key(1, 9, 0));
        check("a crank drives three fans; four slow down (6 power, 8 needed)", pw != null && pw[1] == 8f && Math.abs(MarshintineIndustry.speedAt(1, 9, 0) - 0.75f) < 1e-6);

        // ---- the look and the game ----
        check("model: casing and turning vanes", MarshintineIndustry.still(FN).size() >= 7 && MarshintineIndustry.turning(FN)[0].size() >= 9);
        check("icon drawn", opaque(MarshintineIndustry.iconAt(FN, 32)) > 200);
        String g = src("MarshintineIndustry.java");
        check("the game blows, treats, and blows into what's at the end", g.contains("if (f == FAN) { fanTick(app,") && g.contains("deliver(app, x + f[0] * (reach + 1), y, z + f[1] * (reach + 1), d.blockId, false, 0)"));
        check("what it made isn't done over again in the same stream (no endless grit)", g.contains("TREATING.put(nd, new float[]{-1e9f, st[i]})"));
        check("named or enchanted things are blown but never changed", g.contains("if (d.tag != 0 || st[i] == AIR_STREAM) continue;"));
        check("new things wait until the drop list isn't being walked", g.contains("PENDING.add(nd)") && g.contains("fanTick(app, p[0], p[1], p[2], s, dt); if (!PENDING.isEmpty())"));
        check("lava counts as fire, not water", g.contains("!MarshintineLava.isLava((byte) w.block(bx, by, bz), w.meta(bx, by, bz))"));

        System.out.println("V01226FanTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01226 WINNOWING FAN CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
