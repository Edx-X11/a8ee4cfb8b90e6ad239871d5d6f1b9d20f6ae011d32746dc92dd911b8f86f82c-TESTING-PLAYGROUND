package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.240 the Rock Breaker. */
public class V01240BreakerTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    /** A little world for the breaker: blocks by place, a chest with room or not. */
    static final class D implements MarshintineIndustry.Dig {
        final Map<String, Integer> blocks = new HashMap<>(), flats = new HashMap<>(), fluids = new HashMap<>();
        boolean room = true, loaded = true; final List<int[]> stored = new ArrayList<>(); final Set<Integer> hardIds = new HashSet<>(), builtIds = new HashSet<>();
        static String k(int x, int y, int z) { return x + "," + y + "," + z; }
        public int block(int x, int y, int z) { return blocks.getOrDefault(k(x, y, z), 0); }
        public int flat(int x, int y, int z) { return flats.getOrDefault(k(x, y, z), 0); }
        public boolean loaded(int x, int z) { return loaded; }
        public int fluid(int x, int y, int z) { return fluids.getOrDefault(k(x, y, z), 0); }
        public boolean ore(int id) { return false; }
        public boolean hard(int id, int x, int y, int z) { return hardIds.contains(id); }
        public boolean built(int id) { return builtIds.contains(id); }
        public List<int[]> drops(int id, int x, int y, int z) { return List.of(new int[]{id == 1 ? 171 : id, 1}); }
        public boolean room(List<int[]> stacks) { return room; }
        public void store(List<int[]> stacks) { stored.addAll(stacks); }
        public void set(int x, int y, int z, int id) { blocks.put(k(x, y, z), id); }
        public int minY() { return -100; }
    }
    public static void main(String[] args) throws Exception {
        int BR = MarshintineIndustry.BREAKER;
        check("the rock breaker is block 1307, a machine (load 2)", BR == 1307 && MarshintineItemRegistry.LAST_EXTRA >= 1307 && MarshintineFlatBlocks.isFlat(BR) && MarshintineIndustry.isMachine(BR)
                && MarshintineIndustry.owns(BR) && MarshintineIndustry.load(BR) == 2f && MarshintineItemRegistry.get(BR) != null && MarshintineIndustry.canLoad(BR, null, 1, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{85, 85, 85, 171, 1272, 171, 171, 171, 171}), new int[]{BR, 1}));
        check("the hammer's and grinder's recipes unchanged", Arrays.equals(craft(new int[]{85, 85, 85, 0, 1272, 0, 171, 171, 171}), new int[]{MarshintineIndustry.HAMMER, 1})
                && Arrays.equals(craft(new int[]{171, 171, 171, 85, 1272, 85, 171, 171, 171}), new int[]{MarshintineIndustry.GRINDER, 1}));
        D d = new D(); d.blocks.put(D.k(5, 70, 4), 1);
        check("stone in front can be broken", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_OK);
        check("it breaks it into the chest", MarshintineIndustry.breakBlock(d, 5, 70, 4) == MarshintineIndustry.DUG && d.block(5, 70, 4) == 0 && d.stored.size() == 1 && d.stored.get(0)[0] == 171);
        check("then there's nothing in front", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_EMPTY && MarshintineIndustry.breakBlock(d, 5, 70, 4) == MarshintineIndustry.STOPPED);
        d.blocks.put(D.k(5, 70, 4), 1); d.room = false;
        check("with a full chest it waits and breaks nothing", MarshintineIndustry.breakBlock(d, 5, 70, 4) == MarshintineIndustry.WAITED && d.block(5, 70, 4) == 1);
        d.room = true; d.fluids.put(D.k(5, 70, 4), 1);
        check("it leaves water and lava alone", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_FLUID && MarshintineIndustry.breakBlock(d, 5, 70, 4) == MarshintineIndustry.STOPPED);
        d.fluids.clear(); d.flats.put(D.k(5, 70, 4), MarshintineIndustry.GRINDER);
        check("and machines", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_KEPT);
        d.flats.clear(); d.blocks.put(D.k(5, 70, 4), 14); d.builtIds.add(14);
        check("and chests", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_KEPT && d.block(5, 70, 4) == 14);
        d.blocks.put(D.k(5, 70, 4), 7); d.hardIds.add(7);
        check("and rock that can't be broken", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_HARD && MarshintineIndustry.breakBlock(d, 5, 70, 4) == MarshintineIndustry.STOPPED);
        d.loaded = false;
        check("and doesn't reach into unloaded ground", MarshintineIndustry.breakable(d, 5, 70, 4) == MarshintineIndustry.BREAK_UNLOADED);
        boolean scaled = true; for (int id = 1; id < 256; id++) { float h = MarshintineBlockData.hardness(id); if (h < 0) continue; if (Math.abs(MarshintineIndustry.breakSeconds(id) - (1f + Math.min(8f, h))) > 1e-4f) scaled = false; }
        check("a second, and a second more per point of hardness (at most nine)", scaled && MarshintineIndustry.breakSeconds(0) == 1f);
        String g = src("MarshintineIndustry.java");
        check("only asks for power with something to break, and uses the game's own drops and protections", g.contains("c[3] == BREAKER ? !BREAKER_IDLE.contains(key(c[0], c[1], c[2])) :")
                && g.contains("Dig d = digOf(app, x, y, z);") && g.contains("if (breakBlock(d, tx, y, tz) == WAITED)"));
        check("model: a stone body and a turning spiked head", MarshintineIndustry.still(BR).size() >= 5 && MarshintineIndustry.turning(BR)[0].size() >= 5 && opaque(MarshintineIndustry.iconAt(BR, 32)) > 300);
        System.out.println("V01240BreakerTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01240 ROCK BREAKER CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
