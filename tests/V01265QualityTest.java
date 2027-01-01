package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.265 quality: a felled pine's crown falls; the barrel shows its water and the nest box its eggs. */
public class V01265QualityTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int coloured(List<float[]> parts, float[] c) { int n = 0; for (float[] q : parts) if (Math.abs(q[7] / q[9] - c[0] / c[2]) < 1e-3 && Math.abs(q[8] / q[9] - c[1] / c[2]) < 1e-3) n++; return n; }
    static float waterTop(List<float[]> parts) { float t = -1; for (float[] q : parts) if (coloured(List.of(q), MarshintineIndustry.WATERY) > 0) t = Math.max(t, q[4]); return t; }
    public static void main(String[] args) throws Exception {
        final int Y = 400;
        /* the felled pine's needles fall */
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) { for (int y = Y; y < Y + 14; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 1); }
        int pine = MarshintineWoods.PINE_LOG, needles = MarshintineWoods.PINE_NEEDLES;
        for (int y = 0; y < 7; y++) w.setBlock(0, Y + y, 0, pine, 0);
        int leaves = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 5; dy <= 7; dy++) if (w.getFlatIfLoaded(dx, Y + dy, dz) == 0) { w.setBlock(dx, Y + dy, dz, needles, 0); leaves++; }
        MarshintineLeafDecay.reset();
        List<int[]> tree = MarshintineIndustry.treeAt(w, 0, Y, 0);
        check("the pine is a tree", tree.size() == 7);
        MarshintineIndustry.fell(w, tree, new Random(1));
        check("felling it sets its needles falling (before v0.1.265 only a valley tree's did)", MarshintineLeafDecay.pending() >= leaves);
        int[] dropped = {0};
        MarshintineLeafDecay.tick(w, 30, (x, y, z) -> dropped[0]++);
        int left = 0; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 5; dy <= 7; dy++) if (w.getFlatIfLoaded(dx, Y + dy, dz) == needles) left++;
        check("and they all fall, none left floating", left == 0 && dropped[0] == leaves);
        MarshintineLeafDecay.reset();

        /* the rain barrel */
        List<float[]> empty = MarshintineIndustry.barrelParts(0), half = MarshintineIndustry.barrelParts(2), full = MarshintineIndustry.barrelParts(MarshintineIndustry.BARREL_MAX);
        check("an empty barrel shows no water", waterTop(empty) < 0);
        check("its water rises with what it holds, to just under the rim", waterTop(half) > 0 && waterTop(full) > waterTop(half) && waterTop(full) <= 15f && waterTop(full) >= 13f);
        float tallest = 0; for (float[] q : full) tallest = Math.max(tallest, q[4]);
        check("it's a tall barrel now, not a tub", tallest >= 15f);
        check("three iron hoops", coloured(full, MarshintineIndustry.IRON) == 12);
        int R = MarshintineIndustry.RAIN_BARREL;
        check("placed, it shows the level in its state", waterTop(MarshintineIndustry.placed(R, MarshintineIndustry.barrelMeta(0, 1), 0, 0, 0)) > 0 && waterTop(MarshintineIndustry.placed(R, MarshintineIndustry.barrelMeta(0, 0), 0, 0, 0)) < 0);
        check("its icon is the full barrel", waterTop(MarshintineIndustry.still(R)) == waterTop(full) && opaque(MarshintineIndustry.iconAt(R, 32)) > 250);

        /* the nest box */
        float[] egg = MarshintineIndustry.EGGSHELL;
        check("eggs shown: none, then one, up to four", MarshintineIndustry.eggsShown(0) == 0 && MarshintineIndustry.eggsShown(1) == 1 && MarshintineIndustry.eggsShown(8) == 2 && MarshintineIndustry.eggsShown(16) == 4);
        check("an empty box shows straw and no eggs", coloured(MarshintineIndustry.nestParts(0), egg) == 0 && coloured(MarshintineIndustry.nestParts(0), MarshintineIndustry.STRAW) >= 2);
        check("a full one four", coloured(MarshintineIndustry.nestParts(4), egg) == 4);
        int N = MarshintineIndustry.NEST_BOX;
        w.setBlock(5, Y, 5, N, 0);
        check("placed and empty, no eggs", coloured(MarshintineIndustry.placed(N, 0, 5, Y, 5), egg) == 0);
        for (int i = 0; i < 9; i++) MarshintineIndustry.layInNest(w, 5.5, Y, 5.5);
        check("nine laid, three show", coloured(MarshintineIndustry.placed(N, 0, 5, Y, 5), egg) == 3);
        check("its icon shows two", coloured(MarshintineIndustry.still(N), egg) == 2 && opaque(MarshintineIndustry.iconAt(N, 32)) > 150);

        check("the world draws each as it stands", src("MarshintineIndustry.java").contains("MarshintineSwingLanterns.drawParts(lit(placed(id, meta, x, y, z), light));"));
        System.out.println("V01265QualityTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01265 QUALITY CHECKS PASSED");
        else System.exit(1);
    }
}
