package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.231 the Screw Press. */
public class V01231PressTest {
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
        int PR = MarshintineIndustry.PRESS;
        check("the press is block 1298, a machine (load 4)", PR == 1298 && MarshintineItemRegistry.LAST_EXTRA >= 1298 && MarshintineFlatBlocks.isFlat(PR) && MarshintineIndustry.isMachine(PR)
                && MarshintineIndustry.load(PR) == 4f && MarshintineItemRegistry.get(PR) != null);
        check("recipe", Arrays.equals(craft(new int[]{10, 85, 10, 10, 1272, 10, 25, 25, 25}), new int[]{PR, 1}));
        check("older recipes unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 1137, 1272, 1137, 10, 85, 10}), new int[]{MarshintineIndustry.BELLOWS, 1})
                && Arrays.equals(craft(new int[]{0, 10, 0, 10, 1272, 10, 10, 85, 10}), new int[]{MarshintineIndustry.FAN, 1}));
        check("raw hide to leather", Arrays.equals(MarshintineIndustry.work(PR, 1137), new int[]{184, 1}));
        check("honeycomb to two beeswax", Arrays.equals(MarshintineIndustry.work(PR, 652), new int[]{655, 2}));
        check("sugar reeds to three paper", Arrays.equals(MarshintineIndustry.work(PR, 99), new int[]{143, 3}));
        check("rowan berries to two berry dye", Arrays.equals(MarshintineIndustry.work(PR, 932), new int[]{217, 2}));
        check("nothing else", MarshintineIndustry.work(PR, 171) == null && MarshintineIndustry.work(PR, 4) == null);
        for (int id : new int[]{184, 655, 143, 217}) check("its work is a real item: " + id, MarshintineItemRegistry.get(id) != null);
        MarshintineIndustry.Box b = new MarshintineIndustry.Box(); b.in = 652; b.inCount = 2;
        boolean out = false; float t = 0; while (!out && t < 10) { out = MarshintineIndustry.step(PR, b, 1f, 0.1f); t += 0.1f; }
        check("four seconds a piece at full speed", out && Math.abs(t - 4f) < 0.15f && b.out == 655 && b.outCount == 2 && b.inCount == 1);
        check("belts and chutes feed it", MarshintineIndustry.canLoad(PR, null, 99, 10) == 10 && MarshintineIndustry.canLoad(PR, null, 3, 1) == 0);
        check("model: bed, cheeks, beam; a turning screw", MarshintineIndustry.still(PR).size() >= 5 && MarshintineIndustry.turning(PR)[0].size() >= 3 && opaque(MarshintineIndustry.iconAt(PR, 32)) > 250);
        check("the screw turns upright", src("MarshintineIndustry.java").contains("id == COMPOSTER || id == BATTERY || id == PRESS) glRotatef(spin, 0, 1, 0);"));
        System.out.println("V01231PressTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01231 SCREW PRESS CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
