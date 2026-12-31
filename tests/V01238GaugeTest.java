package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.238 the Chest Gauge. */
public class V01238GaugeTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int GA = MarshintineIndustry.GAUGE, WIRE = MarshintineNewBlocks.MARSHDUST_WIRE;
        check("the chest gauge is block 1305, an industry block that isn't a machine", GA == 1305 && MarshintineItemRegistry.LAST_EXTRA >= 1305 && MarshintineFlatBlocks.isFlat(GA)
                && MarshintineIndustry.owns(GA) && !MarshintineIndustry.isMachine(GA) && MarshintineItemRegistry.get(GA) != null);
        check("recipe", Arrays.equals(craft(new int[]{0, WIRE, 0, 10, 26, 10, 0, 85, 0}), new int[]{GA, 1}));
        check("the bench's recipe unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 85, 14, 85, 10, 10, 10}), new int[]{MarshintineIndustry.BENCH, 1}));
        int[] ids = new int[27], counts = new int[27];
        check("an empty chest gives no signal", MarshintineIndustry.fill(ids, counts) == 0f && MarshintineIndustry.level(0f) == 0);
        ids[0] = 141; counts[0] = 1;
        check("one thing gives the weakest signal", MarshintineIndustry.level(MarshintineIndustry.fill(ids, counts)) == 1);
        int stack = MarshintineItemRegistry.maxStack(141);
        for (int i = 0; i < 27; i++) { ids[i] = 141; counts[i] = stack; }
        check("a full chest gives 15", MarshintineIndustry.fill(ids, counts) == 1f && MarshintineIndustry.level(1f) == 15);
        for (int i = 0; i < 27; i++) { ids[i] = i < 14 ? 141 : 0; counts[i] = i < 14 ? stack : 0; }
        int half = MarshintineIndustry.level(MarshintineIndustry.fill(ids, counts));
        check("half full gives about half", half >= 7 && half <= 9);
        int[] one = {MarshintineIndustry.WINCH}, oneCount = {1};
        check("each slot counts against its own stack size", MarshintineIndustry.fill(one, oneCount) > 0f && MarshintineIndustry.fill(one, oneCount) <= 1f);
        boolean rising = true; int prev = 0; for (int k = 0; k <= 20; k++) { int lv = MarshintineIndustry.level(k / 20f); if (lv < prev) rising = false; prev = lv; }
        check("more in it never gives less", rising);
        check("no gauges, no signal", MarshintineIndustry.gaugeAt(1, 2, 3) == 0);
        String g = src("MarshintineIndustry.java"), mech = src("MarshintineMechanisms.java");
        check("Marshdust wire beside it reads its level", mech.contains("int gauge = MarshintineIndustry.gaugeAt(x, y, z); if (gauge > 0) return gauge;"));
        check("it reads the chest or machine it faces, each frame", g.contains("if (f == GAUGE) { int lv = gaugeLevel(app, p[0], p[1], p[2]);") && g.contains("GAUGE_LEVEL = NEXT_GAUGE;"));
        check("model and a needle that swings with the level", MarshintineIndustry.still(GA).size() >= 6 && opaque(MarshintineIndustry.iconAt(GA, 32)) > 120 && g.contains("glRotatef(120f - lv * 16f, 0, 0, 1);"));
        System.out.println("V01238GaugeTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01238 CHEST GAUGE CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
