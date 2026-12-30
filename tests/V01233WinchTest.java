package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.233 Highland Industry V: the Lift Winch. */
public class V01233WinchTest {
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
        void part(int x, int y, int z, int flat) { cells.put(k(x, y, z), new int[]{195, flat, 0, 0}); }
        void solid(int x, int y, int z) { cells.put(k(x, y, z), new int[]{3, 0, 0, 0}); }
        void water(int x, int y, int z) { cells.put(k(x, y, z), new int[]{6, 0, 0, 0}); }
        int[] c(int x, int y, int z) { return cells.getOrDefault(k(x, y, z), new int[4]); }
        public int flat(int x, int y, int z) { return c(x, y, z)[1]; }
        public int meta(int x, int y, int z) { return c(x, y, z)[2]; }
        public int block(int x, int y, int z) { return c(x, y, z)[0]; }
        public int fluidLevel(int x, int y, int z) { return c(x, y, z)[3]; }
        public boolean loaded(int x, int z) { return true; }
    }
    public static void main(String[] args) throws Exception {
        int WN = MarshintineIndustry.WINCH;
        check("the winch is block 1300, a machine (load 4)", WN == 1300 && MarshintineItemRegistry.LAST_EXTRA >= 1300 && MarshintineFlatBlocks.isFlat(WN) && MarshintineIndustry.isMachine(WN)
                && MarshintineIndustry.load(WN) == 4f && MarshintineItemRegistry.get(WN) != null && MarshintineIndustry.canLoad(WN, null, 171, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{10, 10, 10, 85, 1272, 85, 10, 371, 10}), new int[]{WN, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{10, 0, 10, 85, 1272, 85, 10, 10, 10}), new int[]{MarshintineIndustry.VAT, 1}) && Arrays.equals(craft(new int[]{85, 85, 85, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.BORE, 1}));
        W w = new W(); w.part(0, 60, 0, WN); w.solid(0, 30, 0);
        check("its shaft: open air down to the first solid block", MarshintineIndustry.shaftDepth(w, 0, 60, 0) == 29);
        w.water(0, 40, 0);
        check("water doesn't block it", MarshintineIndustry.shaftDepth(w, 0, 60, 0) == 29);
        W deep = new W(); deep.part(0, 100, 0, WN);
        check("at most 48 blocks", MarshintineIndustry.shaftDepth(deep, 0, 100, 0) == 48);
        int[] at = MarshintineIndustry.winchAbove(w, 0.5, 35, 0.5);
        check("a player in the shaft hangs from it", at != null && at[1] == 60);
        check("not at the shaft's edge", MarshintineIndustry.winchAbove(w, 0.95, 35, 0.5) == null);
        check("not in the next column", MarshintineIndustry.winchAbove(w, 1.5, 35, 0.5) == null);
        w.solid(0, 50, 0);
        check("not under something blocking the shaft", MarshintineIndustry.winchAbove(w, 0.5, 35, 0.5) == null && MarshintineIndustry.winchAbove(w, 0.5, 52, 0.5) != null);
        check("not out of reach", MarshintineIndustry.winchAbove(deep, 0.5, 40, 0.5) == null && MarshintineIndustry.winchAbove(deep, 0.5, 53, 0.5) != null);
        check("Jump winds up", MarshintineIndustry.liftVy(1f, true, false) == 5.0 && MarshintineIndustry.liftVy(0.5f, true, false) == 2.5);
        check("Sneak lets down", MarshintineIndustry.liftVy(1f, false, true) == -4.0);
        check("neither holds still", MarshintineIndustry.liftVy(1f, false, false) == 0.0 && MarshintineIndustry.liftVy(1f, true, true) == 0.0);
        check("without power it doesn't hold you", Double.isNaN(MarshintineIndustry.liftVy(0f, true, false)));
        String g = src("MarshintineGameApp.java");
        check("the player's movement asks the winch, and it stops falls", g.contains("double lift = MarshintineIndustry.liftVy(this, jmp, snk); if (!Double.isNaN(lift)) { vy = lift; peakFallY = py; onGround = false; }"));
        check("not while riding, flying or spectating", g.contains("if (riding == null && !flying && !spectator) { double lift"));
        String i = src("MarshintineIndustry.java");
        check("a winch right overhead is only a ceiling", i.contains("if (wc == null || wc[1] - app.py < 1.9) return Double.NaN;"));
        check("its rope and hook hang down to who it holds", i.contains("double[] h = HOLDING.get(key(x, y, z));"));
        check("model: frame, cheeks, a rope drum turning on its axle", MarshintineIndustry.still(WN).size() >= 7 && MarshintineIndustry.turning(WN)[0].size() >= 3 && opaque(MarshintineIndustry.iconAt(WN, 32)) > 250
                && i.contains("else if (id == WINCH) glRotatef(spin, 1, 0, 0);"));
        System.out.println("V01233WinchTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01233 LIFT WINCH CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
