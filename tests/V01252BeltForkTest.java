package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.252 the Belt Fork, and the Gleaner leaving every piece of belt alone. */
public class V01252BeltForkTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int F = MarshintineIndustry.BELT_FORK, BELT = MarshintineIndustry.BELT;
        check("the belt fork is block 1314, walk-through like a belt", F == 1314 && MarshintineItemRegistry.LAST_EXTRA >= 1314 && MarshintineFlatBlocks.isFlat(F)
                && MarshintineFlatBlocks.carrier(F) == MarshintineIndustry.WALK && MarshintineIndustry.owns(F) && !MarshintineIndustry.isMachine(F) && MarshintineItemRegistry.get(F) != null);
        check("recipe: a cobalt ingot between two belts", Arrays.equals(MarshintineIndustry.recipe(new int[]{BELT, 85, BELT}, 1, 3), new int[]{F, 1}) && MarshintineIndustry.recipe(new int[]{BELT, 85, BELT}, 3, 1) == null);
        check("the gate's and clutch's recipes unchanged", Arrays.equals(MarshintineIndustry.recipe(new int[]{85, BELT, MarshintineNewBlocks.MARSHDUST_WIRE}, 1, 3), new int[]{MarshintineIndustry.BELT_GATE, 1})
                && Arrays.equals(MarshintineIndustry.recipe(new int[]{MarshintineIndustry.AXLE, MarshintineNewBlocks.MARSHDUST_WIRE, MarshintineIndustry.AXLE}, 1, 3), new int[]{MarshintineIndustry.CLUTCH, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("13ABA"));
        check("it turns with the belts and draws like one", MarshintineIndustry.reaches(F, 0, 1, 0, 0) && !MarshintineIndustry.reaches(F, 0, 0, 1, 0) && MarshintineIndustry.carries(F));
        long k = 987654321L; int meta = 2;
        int a = MarshintineIndustry.forkChoose(k, meta), b = MarshintineIndustry.forkChoose(k, meta), c = MarshintineIndustry.forkChoose(k, meta), d = MarshintineIndustry.forkChoose(k, meta);
        check("first straight on, then off to its right, in turn", a == meta && b == MarshintineIndustry.quarter(meta) && c == meta && d == MarshintineIndustry.quarter(meta));
        check("each fork keeps its own turn", MarshintineIndustry.forkChoose(k + 1, 0) == 0);
        check("on the fork a thing goes the way it was sent; one dropped on it goes straight", MarshintineIndustry.forkWay(3, 0) == 3 && MarshintineIndustry.forkWay(null, 1) == 1);
        String g = src("MarshintineIndustry.java");
        check("belts hand things on to it, choosing as they arrive", g.contains("if (next == BELT_FORK) { if (here != BELT_FORK) FORKWAY.put(d, forkChoose(key(nx, by, nz), cw.getMeta(nx, by, nz)));")
                && g.contains("if (here == BELT_FORK) meta = forkWay(FORKWAY.get(d), meta); else FORKWAY.remove(d);"));
        check("things ride it, deliveries land on it, it draws power", g.contains("here != BELT && here != BELT_FORK && here != SORTER && here != BELT_GATE") && g.contains("if (flat == BELT_FORK) flat = BELT;")
                && g.contains("else if (c[3] == BELT_FORK) demand += BELT_LOAD;"));
        check("every piece of belt counts as one", MarshintineIndustry.beltCell(BELT) && MarshintineIndustry.beltCell(F) && MarshintineIndustry.beltCell(MarshintineIndustry.BELT_GATE)
                && MarshintineIndustry.beltCell(MarshintineIndustry.TRIP) && MarshintineIndustry.beltCell(MarshintineIndustry.JUNCTION) && MarshintineIndustry.beltCell(MarshintineIndustry.SORTER)
                && !MarshintineIndustry.beltCell(MarshintineIndustry.CHUTE) && !MarshintineIndustry.beltCell(0));
        check("so the Gleaner leaves things on any of them alone", g.contains("if (beltCell(under)) return false;") && g.indexOf("if (beltCell(under)) return false;") < g.indexOf("return under != BELT && under != SORTER;"));
        check("model: belt, rails, a splitter and a post", MarshintineIndustry.still(F).size() >= 10 && opaque(MarshintineIndustry.iconAt(F, 32)) > 250);
        System.out.println("V01252BeltForkTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01252 BELT FORK CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
