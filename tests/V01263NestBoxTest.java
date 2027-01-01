package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.263 the Nest Box: hens lay into it. */
public class V01263NestBoxTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        int N = MarshintineIndustry.NEST_BOX, EGG = MarshintineItemRegistry.EGG;
        check("the nest box is block 1319", N == 1319 && MarshintineItemRegistry.LAST_EXTRA >= 1319 && MarshintineFlatBlocks.isFlat(N) && MarshintineIndustry.owns(N) && !MarshintineIndustry.isMachine(N) && MarshintineItemRegistry.get(N) != null);
        check("recipe: planks round wheat, open at the top", Arrays.equals(MarshintineIndustry.recipe(new int[]{10, 0, 10, 10, 155, 10, 10, 10, 10}, 3, 3), new int[]{N, 1}));
        check("the rain barrel (cobalt in the middle) is still the rain barrel", Arrays.equals(MarshintineIndustry.recipe(new int[]{10, 0, 10, 10, MarshintineIndustry.COBALT, 10, 10, 10, 10}, 3, 3), new int[]{MarshintineIndustry.RAIN_BARREL, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33A.AABAAAA"));
        check("model: box, straw, eggs", MarshintineIndustry.still(N).size() >= 8 && opaque(MarshintineIndustry.iconAt(N, 32)) > 150);

        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400;
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) { for (int y = Y; y < Y + 5; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 1); }

        check("no nest box near: the egg is left to drop", !MarshintineIndustry.layInNest(w, 0.5, Y, 0.5));
        w.setBlock(3, Y, 0, N, 0);
        check("a hen three blocks off lays into it", MarshintineIndustry.layInNest(w, 0.5, Y, 0.5) && MarshintineIndustry.nestEggs(3, Y, 0) == 1);
        check("a hen too far off (six blocks) doesn't", !MarshintineIndustry.layInNest(w, -2.5, Y, 0.5) && MarshintineIndustry.nestEggs(3, Y, 0) == 1);
        check("a hen up on a roof two blocks over it still finds it", MarshintineIndustry.layInNest(w, 3.5, Y + 2, 0.5) && MarshintineIndustry.nestEggs(3, Y, 0) == 2);
        for (int i = 0; i < 20; i++) MarshintineIndustry.layInNest(w, 2.5, Y, 0.5);
        check("a box holds sixteen at most", MarshintineIndustry.nestEggs(3, Y, 0) == MarshintineIndustry.NEST_MAX && MarshintineIndustry.NEST_MAX == 16);
        check("full, the egg drops again", !MarshintineIndustry.layInNest(w, 2.5, Y, 0.5));
        w.setBlock(-1, Y, 0, N, 0);
        check("with a second box near, the egg goes there", MarshintineIndustry.layInNest(w, 1.5, Y, 0.5) && MarshintineIndustry.nestEggs(-1, Y, 0) == 1);
        w.setBlock(10, Y, 0, N, 0); w.setBlock(14, Y, 0, N, 0);
        check("of two with room, the nearer", MarshintineIndustry.layInNest(w, 11.5, Y, 0.5) && MarshintineIndustry.nestEggs(10, Y, 0) == 1 && MarshintineIndustry.nestEggs(14, Y, 0) == 0);

        List<int[]> spilt = MarshintineIndustry.broken(MarshintineStorage.chestKey(3, Y, 0));
        check("broken, a box spills its eggs (through the machines' spill, so breaking, blasting and co-op all drop them)",
            spilt.size() == 1 && spilt.get(0)[0] == EGG && spilt.get(0)[1] == 16 && MarshintineIndustry.nestEggs(3, Y, 0) == 0);
        check("a push won't leave its eggs behind", MarshintineMechanisms.keepsByPlace(N, 0));

        MarshintineGameApp.MobEntity hen = new MarshintineGameApp.MobEntity(MarshintinePassiveMobs.CHICKEN, -2.5, Y, 0.5);
        hen.eggTimer = 0.001f;
        int dropsBefore = MarshintinePassiveMobs.pendingDrops.size();
        MarshintinePassiveMobs.tick(hen, w, new Random(2), 60, Y, 60, 0, 1f / 60f);
        check("a real hen's egg goes into the box, not on the ground", MarshintineIndustry.nestEggs(-1, Y, 0) == 2 && MarshintinePassiveMobs.pendingDrops.size() == dropsBefore);

        String g = src("MarshintineIndustry.java");
        check("a Timber Chute under a nest box takes its eggs", g.contains("} else if (aflat == NEST_BOX) {   /* v0.1.263 a nest box's eggs */") && g.indexOf("} else if (aflat == NEST_BOX) {") < g.indexOf("} else if (isMachine(aflat)) {"));
        check("using it gives the eggs", g.contains("if (flat == NEST_BOX) { useNest(app, ck); return; }") && g.contains("app.menu.giveOrDrop(MarshintineItemRegistry.EGG, n);"));
        check("goats don't leap fences either (audit)", src("MarshintineGoats.java").contains("else if (step1 && !step2 && !MarshintinePassiveMobs.fenceIn(w, ax, m.y, az)) m.vy = Math.max(m.vy, 5.2);"));
        System.out.println("V01263NestBoxTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01263 NEST BOX CHECKS PASSED");
        else System.exit(1);
    }
}
