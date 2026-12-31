package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.239 the Shaft Clutch. */
public class V01239ClutchTest {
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
        int CL = MarshintineIndustry.CLUTCH, AXLE = MarshintineIndustry.AXLE, WIRE = MarshintineNewBlocks.MARSHDUST_WIRE, OFF = MarshintineIndustry.CLUTCH_OFF;
        check("the shaft clutch is block 1306, an industry part that isn't a machine", CL == 1306 && MarshintineItemRegistry.LAST_EXTRA >= 1306 && MarshintineFlatBlocks.isFlat(CL)
                && MarshintineIndustry.owns(CL) && !MarshintineIndustry.isMachine(CL) && MarshintineIndustry.carries(CL) && MarshintineItemRegistry.get(CL) != null);
        check("the recipe matches in a row", Arrays.equals(MarshintineIndustry.recipe(new int[]{AXLE, WIRE, AXLE}, 1, 3), new int[]{CL, 1}) && MarshintineIndustry.recipe(new int[]{AXLE, WIRE, 1273}, 1, 3) == null);
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("13ABA"));
        check("the axle's recipe unchanged", Arrays.equals(MarshintineIndustry.recipe(new int[]{MarshintineIndustry.STICK, 10, MarshintineIndustry.STICK}, 3, 1), new int[]{AXLE, 4}));
        for (int a = 0; a < 3; a++) check("engaged, it lies like an axle along axis " + a, MarshintineIndustry.axisOf(CL, a) == a && MarshintineIndustry.axisOf(CL, a) == MarshintineIndustry.axisOf(AXLE, a));
        check("engaged, it passes the turning along its axis only", MarshintineIndustry.reaches(CL, 0, 1, 0, 0) && !MarshintineIndustry.reaches(CL, 0, 0, 1, 0) && MarshintineIndustry.reaches(CL, 1, 0, 1, 0));
        check("let go, it passes nothing", !MarshintineIndustry.reaches(CL, OFF, 1, 0, 0) && !MarshintineIndustry.reaches(CL, 1 | OFF, 0, 1, 0) && MarshintineIndustry.axisOf(CL, 2 | OFF) == -1);
        check("Marshdust sets the let-go bit and keeps its axis", MarshintineIndustry.clutchMeta(2, true) == (2 | OFF) && MarshintineIndustry.clutchMeta(2 | OFF, false) == 2 && MarshintineIndustry.clutchMeta(1, false) == 1);
        String g = src("MarshintineIndustry.java");
        check("each frame it asks Marshdust, re-solves the shafts when it changes and tells co-op", g.contains("boolean powered = lg != null && lg.powerAt(x, y, z);") && g.contains("solveT = 0f;   /* the shafts on either side")
                && g.contains("if (app.net != null) app.net.sendBlock(x, y, z,"));
        check("placed along the face clicked, like an axle", g.contains("int meta = id == AXLE || id == CLUTCH ? (dx != 0 ? 0 : dy != 0 ? 1 : 2)"));
        check("model: shaft halves, jaws and a yoke", MarshintineIndustry.still(CL).size() >= 4 && MarshintineIndustry.turning(CL)[0].size() >= 4 && opaque(MarshintineIndustry.iconAt(CL, 32)) > 150);
        System.out.println("V01239ClutchTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01239 SHAFT CLUTCH CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
