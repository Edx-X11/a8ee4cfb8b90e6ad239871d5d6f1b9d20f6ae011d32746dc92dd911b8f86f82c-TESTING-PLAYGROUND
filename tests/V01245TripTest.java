package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.245 the Belt Trip. */
public class V01245TripTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int TR = MarshintineIndustry.TRIP, BELT = MarshintineIndustry.BELT, WIRE = MarshintineNewBlocks.MARSHDUST_WIRE;
        check("the belt trip is block 1312, walk-through like a belt", TR == 1312 && MarshintineItemRegistry.LAST_EXTRA >= 1312 && MarshintineFlatBlocks.isFlat(TR)
                && MarshintineFlatBlocks.carrier(TR) == MarshintineIndustry.WALK && MarshintineIndustry.owns(TR) && !MarshintineIndustry.isMachine(TR) && MarshintineItemRegistry.get(TR) != null);
        check("recipe: marshdust over a belt over a cobalt ingot", Arrays.equals(MarshintineIndustry.recipe(new int[]{WIRE, BELT, 85}, 3, 1), new int[]{TR, 1}) && MarshintineIndustry.recipe(new int[]{85, BELT, WIRE}, 3, 1) == null);
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("31ABC"));
        check("the axle's and clutch's recipes unchanged", Arrays.equals(MarshintineIndustry.recipe(new int[]{MarshintineIndustry.STICK, 10, MarshintineIndustry.STICK}, 3, 1), new int[]{MarshintineIndustry.AXLE, 4})
                && Arrays.equals(MarshintineIndustry.recipe(new int[]{MarshintineIndustry.AXLE, WIRE, MarshintineIndustry.AXLE}, 1, 3), new int[]{MarshintineIndustry.CLUTCH, 1}));
        check("it turns with the belts and draws like one", MarshintineIndustry.reaches(TR, 0, 1, 0, 0) && !MarshintineIndustry.reaches(TR, 0, 0, 1, 0) && MarshintineIndustry.carries(TR));
        check("nothing on it, no signal", MarshintineIndustry.gaugeAt(9, 70, 9) == 0);
        String g = src("MarshintineIndustry.java"), mech = src("MarshintineMechanisms.java");
        check("something riding over it gives a full signal, read by Marshdust like a gauge's", g.contains("if (here == TRIP) NEXT_GAUGE.put(key(bx, by, bz), TRIP_SIGNAL);") && MarshintineIndustry.TRIP_SIGNAL == 15
                && mech.contains("int gauge = MarshintineIndustry.gaugeAt(x, y, z); if (gauge > 0) return gauge;"));
        check("even when the belt is still (the signal is set before the power check)", g.indexOf("if (here == TRIP) NEXT_GAUGE.put(") < g.indexOf("if (sp <= 0) continue;", g.indexOf("if (here == TRIP) NEXT_GAUGE.put(")));
        check("belts carry things on to it and off it, and deliveries land on it like a belt", g.contains("if (next == TRIP) { d.x = n[0]; d.z = n[1]; continue; }") && g.contains("if (flat == TRIP) flat = BELT;")
                && g.contains("here != JUNCTION && here != TRIP ||"));
        check("model: belt, rails and a hanging flap", MarshintineIndustry.still(TR).size() >= 9 && opaque(MarshintineIndustry.iconAt(TR, 32)) > 250);
        System.out.println("V01245TripTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01245 BELT TRIP CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
