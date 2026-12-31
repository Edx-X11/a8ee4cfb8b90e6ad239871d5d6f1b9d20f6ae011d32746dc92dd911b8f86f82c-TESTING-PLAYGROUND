package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.242 the Gleaner. */
public class V01242GleanerTest {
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
        int GL = MarshintineIndustry.GLEANER;
        check("the gleaner is block 1309, a machine (load 1)", GL == 1309 && MarshintineItemRegistry.LAST_EXTRA >= 1309 && MarshintineFlatBlocks.isFlat(GL) && MarshintineIndustry.isMachine(GL)
                && MarshintineIndustry.owns(GL) && MarshintineIndustry.load(GL) == 1f && MarshintineItemRegistry.get(GL) != null && MarshintineIndustry.canLoad(GL, null, 171, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{371, 371, 371, 10, 1272, 10, 10, 10, 10}), new int[]{GL, 1}));
        check("the waterwheel's, turntable's and stop's recipes unchanged", Arrays.equals(craft(new int[]{10, 10, 10, 10, 1272, 10, 10, 10, 10}), new int[]{MarshintineIndustry.WATERWHEEL, 1})
                && Arrays.equals(craft(new int[]{10, 10, 10, 25, 1272, 25, 25, 25, 25}), new int[]{MarshintineIndustry.TURNTABLE, 1}) && Arrays.equals(craft(new int[]{10, 10, 10, 371, 1272, 371, 25, 25, 25}), new int[]{MarshintineIndustry.STOP, 2}));
        check("it reaches three blocks every way", MarshintineIndustry.inReach(0, 0, 0) && MarshintineIndustry.inReach(3.4, -3.4, 3.4) && !MarshintineIndustry.inReach(3.6, 0, 0) && !MarshintineIndustry.inReach(0, 4, 0) && !MarshintineIndustry.inReach(0, 0, -3.7));
        String g = src("MarshintineIndustry.java");
        check("it leaves named or enchanted things, fresh drops and what rides on belts or gates alone", g.contains("if (d.tag != 0 || d.age < 1f || !inReach(") && g.contains("return under != BELT && under != SORTER;"));
        check("it gathers only when there's room in a chest beside it, one at a time", g.contains("roomBeside(app, x, y, z, List.of(new int[]{d.blockId, 1}))") && g.contains("if (!app.drops.remove(found)) return;")
                && g.contains("store(app, x, y, z, found.blockId, 1);"));
        check("it only asks for power with something to gather", g.contains("c[3] == GLEANER ? !GLEANER_IDLE.contains(key(c[0], c[1], c[2])) :"));
        check("model: frame, hoop and a turning rope net", MarshintineIndustry.still(GL).size() >= 9 && MarshintineIndustry.turning(GL)[0].size() >= 3 && MarshintineIndustry.turning(GL)[1].size() >= 4
                && opaque(MarshintineIndustry.iconAt(GL, 32)) > 250 && g.contains("else if (id == GLEANER) glRotatef(spin * 0.6f, 0, 1, 0);"));
        System.out.println("V01242GleanerTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01242 GLEANER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
