package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.243 the Bucket Elevator. */
public class V01243ElevatorTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static final class W implements MarshintineIndustry.World {
        final Map<String, Integer> flat = new HashMap<>();
        public int flat(int x, int y, int z) { return flat.getOrDefault(x + "," + y + "," + z, 0); }
        public int meta(int x, int y, int z) { return 0; }
        public int block(int x, int y, int z) { return 0; }
        public int fluidLevel(int x, int y, int z) { return 0; }
        public boolean loaded(int x, int z) { return true; }
    }
    public static void main(String[] args) throws Exception {
        int EL = MarshintineIndustry.ELEVATOR, BELT = MarshintineIndustry.BELT;
        check("the bucket elevator is block 1310, a carrier like a belt, not a machine", EL == 1310 && MarshintineItemRegistry.LAST_EXTRA >= 1310 && MarshintineFlatBlocks.isFlat(EL)
                && MarshintineIndustry.owns(EL) && !MarshintineIndustry.isMachine(EL) && MarshintineIndustry.carries(EL) && MarshintineItemRegistry.get(EL) != null);
        check("recipe: three, from planks either side of a belt, three rows", Arrays.equals(craft(new int[]{10, BELT, 10, 10, BELT, 10, 10, BELT, 10}), new int[]{EL, 3}));
        check("the sorting gate's and bench's recipes unchanged", Arrays.equals(craft(new int[]{10, 85, 10, 10, BELT, 10, 10, 10, 10}), new int[]{MarshintineIndustry.SORTER, 1})
                && Arrays.equals(craft(new int[]{10, 10, 10, 85, 14, 85, 10, 10, 10}), new int[]{MarshintineIndustry.BENCH, 1}));
        check("a column turns up and down and with what joins its sides", MarshintineIndustry.reaches(EL, 0, 0, 1, 0) && MarshintineIndustry.reaches(EL, 0, 0, -1, 0) && MarshintineIndustry.reaches(EL, 0, 1, 0, 0));
        W w = new W(); for (int y = 70; y <= 79; y++) w.flat.put("3," + y + ",5", EL);
        check("from the bottom it finds the top of its column", MarshintineIndustry.elevatorTop(w, 3, 70, 5) == 79 && MarshintineIndustry.elevatorTop(w, 3, 75, 5) == 79 && MarshintineIndustry.elevatorTop(w, 3, 79, 5) == 79);
        w.flat.remove("3,76,5");
        check("a gap ends the column", MarshintineIndustry.elevatorTop(w, 3, 70, 5) == 75);
        W tall = new W(); for (int y = 0; y <= 200; y++) tall.flat.put("0," + y + ",0", EL);
        check("and it reaches 64 up at most", MarshintineIndustry.elevatorTop(tall, 0, 0, 0) == MarshintineIndustry.ELEVATOR_REACH);
        String g = src("MarshintineIndustry.java");
        check("things delivered into it go out of the top one's front, or tip out into open air there", g.contains("int ty = elevatorTop(of(app), x, y, z);") && g.contains("if (deliver(app, ox, ty, oz, id, simulate, depth + 1)) return true;")
                && g.contains("/* tipped out at the top */"));
        check("only while it runs, and it draws a belt's share", g.contains("if (speedAt(x, y, z) <= 0) return false;") && g.contains("c[3] == BELT || c[3] == SORTER || c[3] == ELEVATOR) demand += BELT_LOAD;"));
        check("model: a casing, and buckets that climb", MarshintineIndustry.still(EL).size() >= 8 && opaque(MarshintineIndustry.iconAt(EL, 32)) > 300 && g.contains("if (id == ELEVATOR) {   /* v0.1.243 its buckets climb"));
        System.out.println("V01243ElevatorTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01243 BUCKET ELEVATOR CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
