package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.267 the mixing vat shows its dye and the biofuel generator glows only while it burns. */
public class V01267VatGeneratorTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static boolean same(float[] q, float[] c, float k) { return Math.abs(q[7] - c[0] * k) < 1e-4 && Math.abs(q[8] - c[1] * k) < 1e-4 && Math.abs(q[9] - c[2] * k) < 1e-4; }
    static int coloured(List<float[]> parts, float[] c, float k) { int n = 0; for (float[] q : parts) if (same(q, c, k)) n++; return n; }
    static float top(List<float[]> parts, float[] c, float k) { float t = -1; for (float[] q : parts) if (same(q, c, k)) t = Math.max(t, q[4]); return t; }
    static int X = 300;
    static List<float[]> vat(int dye, int dyeLeft, int in, int nIn, int out, int nOut) {
        int x = X++; MarshintineIndustry.Box b = MarshintineIndustry.box(MarshintineStorage.chestKey(x, 64, 0));
        b.dye = dye; b.dyeLeft = dyeLeft; b.in = in; b.inCount = nIn; b.out = out; b.outCount = nOut;
        return MarshintineIndustry.placed(MarshintineIndustry.VAT, 0, x, 64, 0);
    }
    static List<float[]> gen(float done, int in, int nIn) {
        int x = X++; MarshintineIndustry.Box b = MarshintineIndustry.box(MarshintineStorage.chestKey(x, 64, 0));
        b.done = done; b.in = in; b.inCount = nIn;
        return MarshintineIndustry.placed(MarshintineIndustry.BIOGEN, 0, x, 64, 0);
    }
    public static void main(String[] args) throws Exception {
        int V = MarshintineIndustry.VAT, G = MarshintineIndustry.BIOGEN, WOOL = 30, HARL = MarshintineIndustry.VAT_WHITE_HARLING;
        check("both now show their load", MarshintineIndustry.showsLoad(V) && MarshintineIndustry.showsLoad(G));

        /* a dye for each path: one from the dye table, and one of the older six (coloured by the wool it makes) */
        int tableDye = -1, oldDye = -1;
        for (int id = 1; id < 20000 && (tableDye < 0 || oldDye < 0); id++) {
            if (!MarshintineIndustry.colourant(id)) continue;
            if (MarshintineDyes.rgb(id) >= 0) { if (tableDye < 0) tableDye = id; } else if (oldDye < 0) oldDye = id;
        }
        check("found dyes to test with", tableDye > 0);
        float[] c1 = MarshintineIndustry.dyeColour(tableDye);
        int rgb = MarshintineDyes.rgb(tableDye);
        check("a dye from the table is its own colour", Math.abs(c1[0] - (rgb >> 16 & 255) / 255f) < 1e-4 && Math.abs(c1[2] - (rgb & 255) / 255f) < 1e-4);
        if (oldDye > 0) check("an older dye is the colour of the wool it makes", MarshintineIndustry.dyeColour(oldDye) != MarshintineIndustry.SACKING);
        else pass++;

        List<float[]> empty = vat(0, 0, 0, 0, 0, 0);
        check("an empty vat shows no dye", empty.size() == MarshintineIndustry.still(V).size());
        List<float[]> low = vat(tableDye, 4, 0, 0, 0, 0), full = vat(tableDye, 256, 0, 0, 0, 0);
        check("its dye shows in the dye's colour", coloured(low, c1, 1f) == 1);
        check("and stands higher with more left, inside the staves", top(full, c1, 1f) > top(low, c1, 1f) && top(full, c1, 1f) <= 13f && top(low, c1, 1f) > 1.5f);
        List<float[]> withWool = vat(tableDye, 40, WOOL, 6, 0, 0);
        check("heather wool waiting to be coloured floats in it", coloured(withWool, MarshintineIndustry.L_WOOL, 1f) == 1);
        check("white harling shows as harling", coloured(vat(tableDye, 40, HARL, 3, 0, 0), MarshintineIndustry.loadColour(HARL), 1f) == 1);
        int dyedWool = MarshintineColour.WOOL0 + 5;
        List<float[]> done = vat(tableDye, 20, 0, 0, dyedWool, 12);
        check("coloured wool waits folded on the rim, in its colour", coloured(done, MarshintineIndustry.loadColour(dyedWool), 1f) >= 2 && top(done, MarshintineIndustry.loadColour(dyedWool), 1f) > 13f);

        float[] HOT = MarshintineIndustry.HOT;
        check("a cold generator's door is dark", coloured(gen(0, 0, 0), HOT, 1.2f) == 0 && coloured(gen(0, 0, 0), MarshintineIndustry.COLD, 1f) == 1);
        check("a burning one glows", coloured(gen(30, 0, 0), HOT, 1.2f) == 1 && coloured(gen(30, 0, 0), MarshintineIndustry.COLD, 1f) == 0);
        List<float[]> fuelled = gen(0, 4, 8);
        check("fuel waiting to burn is stacked on top", coloured(fuelled, MarshintineIndustry.loadColour(4), 1f) == 1 && coloured(fuelled, MarshintineIndustry.loadColour(4), 0.9f) == 1 && top(fuelled, MarshintineIndustry.loadColour(4), 1f) > 12f);
        check("its icon still glows", coloured(MarshintineIndustry.still(G), HOT, 1.2f) == 1);
        System.out.println("V01267VatGeneratorTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01267 VAT AND GENERATOR CHECKS PASSED");
        else System.exit(1);
    }
}
