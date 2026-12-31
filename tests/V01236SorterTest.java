package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.236 the Sorting Gate. */
public class V01236SorterTest {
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
        int SG = MarshintineIndustry.SORTER, BELT = MarshintineIndustry.BELT;
        check("the sorting gate is block 1303, walk-through like a belt", SG == 1303 && MarshintineItemRegistry.LAST_EXTRA >= 1303 && MarshintineFlatBlocks.isFlat(SG)
                && MarshintineFlatBlocks.carrier(SG) == MarshintineIndustry.WALK && MarshintineIndustry.owns(SG) && MarshintineItemRegistry.get(SG) != null);
        check("recipe", Arrays.equals(craft(new int[]{10, 85, 10, 10, BELT, 10, 10, 10, 10}), new int[]{SG, 1}));
        check("the belt's and the stop's recipes unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 371, 1272, 371, 25, 25, 25}), new int[]{MarshintineIndustry.STOP, 2})
                && Arrays.equals(craft(new int[]{30, 30, 30, 10, 1272, 10, 0, 0, 0}), new int[]{BELT, 6}));
        check("it turns with the belts and draws like one", MarshintineIndustry.reaches(SG, 0, 1, 0, 0) && !MarshintineIndustry.reaches(SG, 0, 0, 1, 0) && MarshintineIndustry.carries(SG));
        check("what it sorts turns a quarter right", MarshintineIndustry.sortedWay(0, 141, 141, 0) == 1 && MarshintineIndustry.sortedWay(3, 141, 141, 0) == 0);
        check("everything else carries straight on", MarshintineIndustry.sortedWay(0, 141, 145, 0) == 0 && MarshintineIndustry.sortedWay(2, 141, 912, 0) == 2);
        check("an empty gate sorts nothing", MarshintineIndustry.sortedWay(1, 0, 141, 0) == 1);
        check("named or enchanted things never match", MarshintineIndustry.sortedWay(0, 141, 141, 7) == 0);
        int[] ahead = MarshintineIndustry.front(0), right = MarshintineIndustry.front(MarshintineIndustry.sortedWay(0, 141, 141, 0));
        check("so the sorted thing leaves by the side", ahead[0] * right[0] + ahead[1] * right[1] == 0);
        String g = src("MarshintineIndustry.java");
        check("belts move things over gates and on to them", g.contains("if (here == SORTER) meta = sortedWay(meta, sample(bx, by, bz), d.blockId, d.tag);") && g.contains("if (next == BELT || next == SORTER)")
                && g.contains("if (flat == BELT || flat == SORTER) {   /* v0.1.236"));
        check("setting it, clearing it, and a new gate starting empty", g.contains("SORTS.put(ck, held);") && g.contains("SORTS.remove(ck);") && g.contains("if (id == SORTER) SORTS.remove("));
        Path tmp = Files.createTempDirectory("sorts");
        MarshintineIndustry.openSorts(tmp);
        MarshintineIndustry.SORTS.put("4,70,-2", 141); MarshintineIndustry.SORTS.put("5,70,-2", 912);
        MarshintineIndustry.saveSorts();
        MarshintineIndustry.SORTS.clear();
        MarshintineIndustry.openSorts(tmp);
        check("what each gate sorts is saved with the realm", MarshintineIndustry.sample(4, 70, -2) == 141 && MarshintineIndustry.sample(5, 70, -2) == 912 && MarshintineIndustry.sample(6, 70, -2) == 0);
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("sorters.txt"), "1,2,3 999999\n1,2,4 junk\n1,2,5\n1,2,6 141\n");
        MarshintineIndustry.openSorts(tmp);
        check("and a damaged file loads what it can", MarshintineIndustry.sample(1, 2, 6) == 141 && MarshintineIndustry.sample(1, 2, 3) == 0 && MarshintineIndustry.SORTS.size() == 1);
        MarshintineIndustry.openSorts(null);
        check("model: belt, arch and vane, with running slats", MarshintineIndustry.still(SG).size() >= 9 && opaque(MarshintineIndustry.iconAt(SG, 32)) > 250 && g.contains("if (id == SORTER) {   /* v0.1.236 its slats run too */"));
        System.out.println("V01236SorterTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01236 SORTING GATE CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
