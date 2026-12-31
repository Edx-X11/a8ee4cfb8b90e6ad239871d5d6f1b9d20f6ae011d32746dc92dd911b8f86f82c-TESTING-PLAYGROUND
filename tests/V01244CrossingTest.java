package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.244 the Belt Crossing. */
public class V01244CrossingTest {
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
        int JN = MarshintineIndustry.JUNCTION, BELT = MarshintineIndustry.BELT;
        check("the belt crossing is block 1311, walk-through like a belt", JN == 1311 && MarshintineItemRegistry.LAST_EXTRA >= 1311 && MarshintineFlatBlocks.isFlat(JN)
                && MarshintineFlatBlocks.carrier(JN) == MarshintineIndustry.WALK && MarshintineIndustry.owns(JN) && !MarshintineIndustry.isMachine(JN) && MarshintineItemRegistry.get(JN) != null);
        check("recipe: four belts round a cobalt ingot", Arrays.equals(craft(new int[]{0, BELT, 0, BELT, 85, BELT, 0, BELT, 0}), new int[]{JN, 1}));
        check("the elevator's and sorting gate's recipes unchanged", Arrays.equals(craft(new int[]{10, BELT, 10, 10, BELT, 10, 10, BELT, 10}), new int[]{MarshintineIndustry.ELEVATOR, 3})
                && Arrays.equals(craft(new int[]{10, 85, 10, 10, BELT, 10, 10, 10, 10}), new int[]{MarshintineIndustry.SORTER, 1}));
        check("it turns with the belts and draws like one", MarshintineIndustry.reaches(JN, 0, 1, 0, 0) && !MarshintineIndustry.reaches(JN, 0, 0, 1, 0) && MarshintineIndustry.carries(JN));
        for (int in = 0; in < 4; in++) check("something that came in going " + MarshintineIndustry.dirName(in) + " goes straight on, whichever way the crossing faces", MarshintineIndustry.crossingWay(in, (in + 1) & 3) == in && MarshintineIndustry.crossingWay(in, in) == in);
        check("something set straight onto it goes the way it faces", MarshintineIndustry.crossingWay(null, 2) == 2 && MarshintineIndustry.crossingWay(null, 7) == 3);
        String g = src("MarshintineIndustry.java");
        check("belts remember which way things enter it, and forget once they're off", g.contains("if (next == JUNCTION) { if (here != JUNCTION) HEADING.put(d, meta & 3);")
                && g.contains("if (here == JUNCTION) meta = crossingWay(HEADING.get(d), meta); else HEADING.remove(d);"));
        check("the memory doesn't keep things alive", g.contains("Collections.synchronizedMap(new WeakHashMap<>())"));
        check("chests, machines and chutes deliver onto it like a belt", g.contains("if (flat == JUNCTION) flat = BELT;"));
        check("model: two belts crossing and corner posts", MarshintineIndustry.still(JN).size() >= 8 && opaque(MarshintineIndustry.iconAt(JN, 32)) > 250);
        System.out.println("V01244CrossingTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01244 BELT CROSSING CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
