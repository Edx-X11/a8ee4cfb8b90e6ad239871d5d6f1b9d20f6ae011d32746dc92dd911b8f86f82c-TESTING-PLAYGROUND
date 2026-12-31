package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.237 the Millwright's Bench. */
public class V01237BenchTest {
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
        int BN = MarshintineIndustry.BENCH, BELT = MarshintineIndustry.BELT;
        check("the millwright's bench is block 1304, a machine (load 3)", BN == 1304 && MarshintineItemRegistry.LAST_EXTRA >= 1304 && MarshintineFlatBlocks.isFlat(BN) && MarshintineIndustry.isMachine(BN)
                && MarshintineIndustry.owns(BN) && MarshintineIndustry.load(BN) == 3f && MarshintineItemRegistry.get(BN) != null && MarshintineIndustry.canLoad(BN, null, 10, 1) == 0);
        check("recipe", Arrays.equals(craft(new int[]{10, 10, 10, 85, 14, 85, 10, 10, 10}), new int[]{BN, 1}));
        check("the sorting gate's recipe unchanged", Arrays.equals(craft(new int[]{10, 85, 10, 10, BELT, 10, 10, 10, 10}), new int[]{MarshintineIndustry.SORTER, 1}));
        Map<Integer, Integer> have = new HashMap<>(); have.put(30, 5); have.put(10, 3); have.put(1272, 1); have.put(141, 9);
        int[] l = null;
        int[] chest = new int[27]; chest[0] = 30; chest[1] = 30; chest[2] = 30; chest[9] = 10; chest[10] = 1272; chest[11] = 10; chest[5] = 141;
        int[] lay = MarshintineIndustry.layoutRecipe(chest, BELT, BetaMenuSystem::probeRecipe);
        check("it reads a recipe laid out in the chest's top-left", lay != null && lay[9] == BELT && lay[10] == 6 && lay[0] == 30 && lay[4] == 1272 && MarshintineIndustry.needs(lay).equals(new TreeMap<>(Map.of(30, 3, 10, 2, 1272, 1))));
        check("only when it makes what you hold, and not from an empty corner", MarshintineIndustry.layoutRecipe(chest, MarshintineIndustry.WINCH, BetaMenuSystem::probeRecipe) == null
                && MarshintineIndustry.layoutRecipe(new int[27], BELT, BetaMenuSystem::probeRecipe) == null && MarshintineIndustry.layoutRecipe(new int[9], BELT, BetaMenuSystem::probeRecipe) == null);
        int[] sticks = BetaMenuSystem.probeRecipe(new int[]{10, 0, 0, 10, 0, 0, 0, 0, 0});
        Map<Integer, Integer> loose = new HashMap<>(); loose.put(10, 5); loose.put(141, 3);
        int[] gl = sticks == null ? null : MarshintineIndustry.learn(loose, sticks[0], BetaMenuSystem::probeRecipe);
        check("or works it out from loose things with the recipe guide's search", gl != null && gl[9] == sticks[0] && MarshintineIndustry.needs(gl).equals(Map.of(10, 2)));
        if (l == null) l = lay;
        Map<Integer, Integer> few = new HashMap<>(); few.put(30, 2); few.put(10, 2); few.put(1272, 1);
        check("the recipe it reads is one the game makes", l != null && Arrays.equals(BetaMenuSystem.probeRecipe(Arrays.copyOf(l, 9)), new int[]{BELT, 6}));
        check("the search finds nothing without enough for one", sticks == null || MarshintineIndustry.learn(Map.of(10, 1), sticks[0], BetaMenuSystem::probeRecipe) == null);
        check("nor for something those things don't make", MarshintineIndustry.learn(have, MarshintineIndustry.WINCH, BetaMenuSystem::probeRecipe) == null
                && MarshintineIndustry.learn(have, 0, BetaMenuSystem::probeRecipe) == null && MarshintineIndustry.learn(new HashMap<>(), BELT, BetaMenuSystem::probeRecipe) == null);
        int[] ids = {30, 10, 0, 30, 1272, 10, 141}, counts = {2, 1, 0, 2, 1, 1, 5};
        Map<Integer, Integer> need = new TreeMap<>(Map.of(30, 3, 10, 2, 1272, 1));
        check("it checks the chest has one batch", MarshintineIndustry.take(ids.clone(), counts.clone(), need, true)
                && !MarshintineIndustry.take(new int[]{30, 10, 1272}, new int[]{3, 1, 1}, need, true));
        int[] c2 = counts.clone(), i2 = ids.clone();
        boolean took = MarshintineIndustry.take(i2, c2, need, false);
        int wool = 0, planks = 0, axles = 0, flint = 0; for (int i = 0; i < i2.length; i++) { if (i2[i] == 30) wool += c2[i]; if (i2[i] == 10) planks += c2[i]; if (i2[i] == 1272) axles += c2[i]; if (i2[i] == 141) flint += c2[i]; }
        check("and takes exactly that, across slots, leaving the rest", took && wool == 1 && planks == 0 && axles == 0 && flint == 5);
        boolean cleared = true; for (int i = 0; i < i2.length; i++) if (c2[i] == 0 && i2[i] != 0) cleared = false;
        check("emptied slots are cleared", cleared);
        String g = src("MarshintineIndustry.java");
        check("a batch every four seconds, the recipe checked each time, into the chest, belt or chute below", MarshintineIndustry.BENCH_SECONDS == 4f && g.contains("int[] res = BetaMenuSystem.probeRecipe(Arrays.copyOf(r, 9));")
                && g.contains("emptyBelow(app, bx, x, y, z);") && g.contains("deliver(app, x, y - 1, z, b.out, false, 1)"));
        check("it waits when its output is full, and only asks for power with a recipe", g.contains("bx.outCount + r[10] > CAPACITY")
                && g.contains("c[3] == BENCH ? BENCHES.containsKey(MarshintineStorage.chestKey(c[0], c[1], c[2])) :"));
        check("learning, forgetting, and a new bench knowing nothing", g.contains("BENCHES.put(ck, l);") && g.contains("BENCHES.remove(ck);") && g.contains("if (id == BENCH) BENCHES.remove("));
        Path tmp = Files.createTempDirectory("benches");
        MarshintineIndustry.openBenches(tmp);
        MarshintineIndustry.BENCHES.put("4,70,-2", l);
        MarshintineIndustry.saveBenches();
        MarshintineIndustry.BENCHES.clear();
        MarshintineIndustry.openBenches(tmp);
        check("recipes are saved with the realm", Arrays.equals(MarshintineIndustry.BENCHES.get("4,70,-2"), l));
        Files.writeString(MarshintineRealmLayout.dataDir(tmp).resolve("benches.txt"), "1,2,3 30 30 30 10 1272 10 0 0 0 1284 6\n1,2,4 junk\n1,2,5 1 2 3\n1,2,6 999999 0 0 0 0 0 0 0 0 1284 6\n1,2,7 0 0 0 0 0 0 0 0 0 1284 6\n");
        MarshintineIndustry.openBenches(tmp);
        check("and a damaged file loads what it can", MarshintineIndustry.BENCHES.size() == 1 && MarshintineIndustry.BENCHES.containsKey("1,2,3"));
        MarshintineIndustry.openBenches(null);
        check("model: bench, legs, shelf, vice and rack, with a turning brace-wheel", MarshintineIndustry.still(BN).size() >= 9 && MarshintineIndustry.turning(BN)[0].size() >= 2 && MarshintineIndustry.turning(BN)[1].size() >= 1
                && opaque(MarshintineIndustry.iconAt(BN, 32)) > 300);
        System.out.println("V01237BenchTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01237 MILLWRIGHT'S BENCH CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
