package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.230 Highland Industry IV: the Bellows, blowing a Rose Kiln hotter. */
public class V01230BellowsTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final class N implements MarshintineIndustry.Near {
        final Map<String, Float> bellows = new HashMap<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public int flat(int x, int y, int z) { return bellows.containsKey(k(x, y, z)) ? MarshintineIndustry.BELLOWS : 0; }
        public float speed(int x, int y, int z) { return bellows.getOrDefault(k(x, y, z), 0f); }
    }

    public static void main(String[] args) throws Exception {
        int BL = MarshintineIndustry.BELLOWS;
        check("the bellows is block 1297, a machine (load 3)", BL == 1297 && MarshintineItemRegistry.LAST_EXTRA >= 1297 && MarshintineFlatBlocks.isFlat(BL) && MarshintineIndustry.isMachine(BL)
                && MarshintineIndustry.load(BL) == 3f && MarshintineItemRegistry.get(BL) != null);
        check("recipe: planks over raw hide, axle and raw hide, over planks, cobalt and planks", Arrays.equals(craft(new int[]{10, 10, 10, 1137, 1272, 1137, 10, 85, 10}), new int[]{BL, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{0, 10, 0, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.FAN, 1}) && Arrays.equals(craft(new int[]{85, 85, 85, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.BORE, 1}));
        check("it takes nothing in", MarshintineIndustry.canLoad(BL, null, 171, 1) == 0);

        N n = new N();
        check("no bellows: the kiln works as ever", MarshintineIndustry.kilnBoost(n, 0, 10, 0) == 1f);
        n.bellows.put(N.k(1, 10, 0), 1f);
        check("one at full speed: twice as fast", MarshintineIndustry.kilnBoost(n, 0, 10, 0) == 2f);
        n.bellows.put(N.k(1, 10, 0), 0.5f);
        check("one at half speed: half as much again", MarshintineIndustry.kilnBoost(n, 0, 10, 0) == 1.5f);
        n.bellows.put(N.k(1, 10, 0), 1f); n.bellows.put(N.k(0, 10, -1), 1f);
        check("two: three times", MarshintineIndustry.kilnBoost(n, 0, 10, 0) == 3f);
        n.bellows.put(N.k(-1, 10, 0), 1f); n.bellows.put(N.k(0, 11, 0), 1f);
        check("never more than three times, however many", MarshintineIndustry.kilnBoost(n, 0, 10, 0) == 3f);
        N far = new N(); far.bellows.put(N.k(2, 10, 0), 1f); far.bellows.put(N.k(1, 11, 0), 1f);
        check("only bellows touching the kiln count", MarshintineIndustry.kilnBoost(far, 0, 10, 0) == 1f);
        N still = new N(); still.bellows.put(N.k(1, 10, 0), 0f);
        check("still bellows do nothing", MarshintineIndustry.kilnBoost(still, 0, 10, 0) == 1f);
        check("with no world (tests, the menu) kilns are untouched", MarshintineIndustry.kilnBoost((InfiniteChunkWorld) null, 0, 0, 0) == 1f);

        String k = src("MarshintineKilns.java");
        check("the kiln runs on time scaled by its bellows (fuel and cooking alike, so each piece costs the same)", k.contains("float kdt = dt * MarshintineIndustry.kilnBoost(industryWorld, p[0], p[1], p[2]);")
                && k.contains("MarshintineKiln.tick(b.st, b.ids, b.counts, kdt)") && k.contains("MarshintineKiln.tick(menu.kilnState, menu.kilnSlots, menu.kilnCounts, kdt)"));
        String g = src("MarshintineIndustry.java");
        check("the bellows always asks for power, and the game tells the kilns where they are", g.contains("if (c[3] == BELLOWS ? true :") && g.contains("MarshintineKilns.industryWorld = app.chunkWorld;"));
        check("its bag squeezes and fills as it turns", g.contains("glScalef(1f, squeeze, 1f)"));
        check("model and icon", MarshintineIndustry.still(BL).size() >= 3 && MarshintineIndustry.turning(BL)[0].size() >= 2 && opaque(MarshintineIndustry.iconAt(BL, 32)) > 150);

        System.out.println("V01230BellowsTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01230 BELLOWS CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
