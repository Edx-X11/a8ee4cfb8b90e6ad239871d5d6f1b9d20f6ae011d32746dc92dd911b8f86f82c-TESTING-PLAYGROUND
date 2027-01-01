package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.266 machines show what's in them and what they've made. */
public class V01266LoadsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static boolean same(float[] q, float[] c) { return Math.abs(q[7] / q[9] - c[0] / c[2]) < 1e-3 && Math.abs(q[8] / q[9] - c[1] / c[2]) < 1e-3; }
    static int coloured(List<float[]> parts, float[] c) { int n = 0; for (float[] q : parts) if (same(q, c)) n++; return n; }
    static float top(List<float[]> parts, float[] c) { float t = -1; for (float[] q : parts) if (same(q, c)) t = Math.max(t, q[4]); return t; }
    static int X = 100;
    /** A machine at a fresh place holding in x nIn and out x nOut. */
    static List<float[]> at(int flat, int in, int nIn, int out, int nOut) {
        int x = X++;
        MarshintineIndustry.Box b = MarshintineIndustry.box(MarshintineStorage.chestKey(x, 64, 0));
        b.in = in; b.inCount = nIn; b.out = out; b.outCount = nOut;
        return MarshintineIndustry.placed(flat, 0, x, 64, 0);
    }
    public static void main(String[] args) throws Exception {
        int MILL = MarshintineIndustry.MILLSTONE, SAW = MarshintineIndustry.SAW, HAMMER = MarshintineIndustry.HAMMER, GRIND = MarshintineIndustry.GRINDER, PRESS = MarshintineIndustry.PRESS, COMP = MarshintineIndustry.COMPOSTER;
        int COBBLE = 171, GRAVEL = 98, LOG = 4, PLANKS = 10, ORE = 83, GRIT = MarshintineIndustry.COBALT_GRIT, PEB = MarshintineIndustry.PEBBLES, HIDE = 1137, LEATHER = 184, MEAL = 463;

        check("the load colours tell things apart", MarshintineIndustry.loadColour(COBBLE) != MarshintineIndustry.loadColour(GRAVEL) && MarshintineIndustry.loadColour(LOG) != MarshintineIndustry.loadColour(PLANKS)
            && MarshintineIndustry.loadColour(ORE) != MarshintineIndustry.loadColour(GRIT) && MarshintineIndustry.loadColour(HIDE) != MarshintineIndustry.loadColour(LEATHER));
        check("a pine log is bark, pine planks are timber", MarshintineIndustry.loadColour(MarshintineWoods.PINE_LOG) == MarshintineIndustry.loadColour(LOG) && MarshintineIndustry.loadColour(MarshintineWoods.PINE_PLANKS) == MarshintineIndustry.loadColour(PLANKS));
        check("anything else is a sack", MarshintineIndustry.loadColour(999999) == MarshintineIndustry.SACKING);
        check("heaps: none for none, a little for one, full from a dozen or so", MarshintineIndustry.heap(0, 3) == 0 && MarshintineIndustry.heap(1, 4) > 0.9f && MarshintineIndustry.heap(1, 4) < 2f && MarshintineIndustry.heap(12, 4) == 4f && MarshintineIndustry.heap(64, 4) == 4f);

        for (int m : new int[]{MILL, SAW, HAMMER, GRIND, PRESS}) {
            int base = MarshintineIndustry.still(m).size();
            check("an empty " + m + " looks as it always did", MarshintineIndustry.placed(m, 0, X++, 64, 0).size() == base && at(m, 0, 0, 0, 0).size() == base);
        }
        float[] stone = MarshintineIndustry.loadColour(COBBLE), gravel = MarshintineIndustry.loadColour(GRAVEL);
        List<float[]> mill = at(MILL, COBBLE, 5, 0, 0);
        check("a millstone with cobblestone in shows a grey heap, nothing ready", coloured(mill, stone) >= 1 && coloured(mill, gravel) == 0);
        List<float[]> milled = at(MILL, COBBLE, 5, GRAVEL, 8);
        check("with gravel ready, gravel lines its trough, up over the lip", coloured(milled, gravel) == 4 && top(milled, gravel) > 7f);
        check("the grist sits on the runner, under the handle", top(mill, stone) > 12.5f && top(mill, stone) < 13.5f);
        check("a bigger load stands higher", top(at(MILL, COBBLE, 12, 0, 0), stone) > top(at(MILL, COBBLE, 1, 0, 0), stone));
        List<float[]> saw = at(SAW, LOG, 3, PLANKS, 30);
        check("a saw bench: logs to one side of the blade, boards stacked to the other",
            coloured(saw, MarshintineIndustry.loadColour(LOG)) >= 1 && coloured(saw, MarshintineIndustry.loadColour(PLANKS)) >= 3);
        float sawMax = 0; for (float[] q : at(SAW, LOG, 64, PLANKS, 64)) sawMax = Math.max(sawMax, q[4]);
        check("and never taller than the blade", sawMax <= 16f);
        check("a trip hammer: ore and grit", coloured(at(HAMMER, ORE, 4, GRIT, 4), MarshintineIndustry.loadColour(ORE)) >= 1 && coloured(at(HAMMER, ORE, 4, GRIT, 4), MarshintineIndustry.loadColour(GRIT)) == 2);
        List<float[]> gr = at(GRIND, COBBLE, 64, PEB, 20);
        check("a stone grinder: its hopper full to the brim, pebbles at the front", top(gr, stone) <= 16f && top(gr, stone) > 15f && coloured(gr, MarshintineIndustry.loadColour(PEB)) == 1);
        List<float[]> pr = at(PRESS, HIDE, 2, LEATHER, 2);
        check("a screw press: the hide under the platen (clear of it), leather at the front", top(pr, MarshintineIndustry.loadColour(HIDE)) <= 5f && coloured(pr, MarshintineIndustry.loadColour(LEATHER)) == 1);

        float lowC = top(at(COMP, 0, 0, 0, 0), MarshintineIndustry.COMPOST), highC = top(at(COMP, 97, 16, 0, 0), MarshintineIndustry.COMPOST);
        check("a composter's heap rises with what's in it (it stood at one height before)", lowC <= 1.5f && highC >= 9.5f && coloured(at(COMP, 97, 16, 0, 0), MarshintineIndustry.COMPOST) == 1);
        check("with bone meal ready, white on top", coloured(at(COMP, 97, 4, MEAL, 2), MarshintineIndustry.L_MEAL) == 1 && coloured(at(COMP, 97, 4, 0, 0), MarshintineIndustry.L_MEAL) == 0);
        check("the composter's icon is still its full bin", top(MarshintineIndustry.still(COMP), MarshintineIndustry.COMPOST) == 10f);
        boolean lidded = false; for (float[] q : MarshintineIndustry.still(COMP)) if (q[0] < 2 && q[3] > 14 && q[2] < 2 && q[5] > 14 && q[1] > 1) lidded = true;
        check("the composter's bands go round the outside; nothing lids the bin (they were solid slabs across it)", !lidded);
        check("other blocks are drawn as before", MarshintineIndustry.placed(MarshintineIndustry.AXLE, 0, 0, 0, 0).size() == MarshintineIndustry.still(MarshintineIndustry.AXLE).size());
        System.out.println("V01266LoadsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01266 LOADS CHECKS PASSED");
        else System.exit(1);
    }
}
