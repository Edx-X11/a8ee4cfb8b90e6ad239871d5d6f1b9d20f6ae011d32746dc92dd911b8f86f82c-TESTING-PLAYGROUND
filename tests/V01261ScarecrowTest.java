package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.261 hares raid crops; the Scarecrow keeps them off. */
public class V01261ScarecrowTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int S = MarshintineIndustry.SCARECROW;
        check("the scarecrow is block 1318", S == 1318 && MarshintineItemRegistry.LAST_EXTRA >= 1318 && MarshintineFlatBlocks.isFlat(S) && MarshintineIndustry.owns(S) && !MarshintineIndustry.isMachine(S) && MarshintineItemRegistry.get(S) != null);
        check("recipe: wool over three sticks over a stick (any wool)", Arrays.equals(MarshintineIndustry.recipe(new int[]{0, 934, 0, 12, 12, 12, 0, 12, 0}, 3, 3), new int[]{S, 1})
                && Arrays.equals(MarshintineIndustry.recipe(new int[]{0, 940, 0, 12, 12, 12, 0, 12, 0}, 3, 3), new int[]{S, 1}));
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33.A.BBB.B."));
        check("model: post, crossbar, coat, head and hat", MarshintineIndustry.still(S).size() >= 8 && opaque(MarshintineIndustry.iconAt(S, 32)) > 150);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400;
        for (int cx = -2; cx <= 1; cx++) for (int cz = -2; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) { w.setBlock(x, Y - 1, z, (byte) 1); for (int y = Y; y < Y + 6; y++) w.setBlock(x, y, z, (byte) 0); }
        int FH = MarshintineFarm.FLOWER_HOST;
        for (int x = 2; x <= 4; x++) for (int z = 0; z <= 2; z++) { w.setBlock(x, Y - 1, z, (byte) 2, MarshintineFarm.farmMeta(true, false)); w.setBlock(x, Y, z, FH, MarshintineFarm.cropMeta(0, 3)); }
        w.setBlock(3, Y, 1, FH, MarshintineFarm.cropMeta(0, 0));
        MarshintineMinds.nibble(w, 2, Y, 0);
        check("a nibbled crop goes back a stage", MarshintineFarm.age(w.getMeta(2, Y, 0)) == 2 && MarshintineFarm.isCrop(w.getBlockIfLoaded(2, Y, 0), w.getMeta(2, Y, 0)));
        MarshintineMinds.nibble(w, 3, Y, 1);
        check("a seedling is eaten whole", w.getBlockIfLoaded(3, Y, 1) == 0);
        MarshintineMinds.player(60, Y, 60, false, false, 1f, 0f);
        MarshintineGameApp.MobEntity hare = new MarshintineGameApp.MobEntity(MarshintineFauna.HARE, 0.5, Y, 0.5);
        MarshintineMinds.Mind d = MarshintineMinds.born(hare, new Random(2)); d.hunger = 0.9f; d.tired = 0; MarshintineMinds.MINDS.put(hare, d);
        Random rng = new Random(4); boolean went = false;
        for (int i = 0; i < 20 && !went; i++) { MarshintineMinds.pick(hare, d, w, rng); went = hare.state == 1 && hare.targetX >= 1.5 && hare.targetX <= 5.5 && hare.targetZ >= -0.5 && hare.targetZ <= 3.5; }
        check("a hungry hare heads for the crops", went);
        hare.x = 4.5; hare.z = 2.5; d.hunger = 0.9f;
        int before = MarshintineFarm.age(w.getMeta(4, Y, 2));
        check("on a crop she nibbles it and is fed", MarshintineMinds.pick(hare, d, w, rng) && MarshintineFarm.age(w.getMeta(4, Y, 2)) == before - 1 && d.hunger == 0f);
        w.setBlock(8, Y, 8, S, 0);
        check("a scarecrow within eight blocks is seen", MarshintineIndustry.scarecrowNear(w, 4, Y, 2) && !MarshintineIndustry.scarecrowNear(w, -12, Y, -12));
        int age = MarshintineFarm.age(w.getMeta(4, Y, 1)); d.hunger = 0.9f; hare.x = 4.5; hare.z = 1.5;
        MarshintineMinds.pick(hare, d, w, rng);
        check("by a scarecrow she won't touch them", MarshintineFarm.age(w.getMeta(4, Y, 1)) == age);
        MarshintineGameApp.MobEntity far = new MarshintineGameApp.MobEntity(MarshintineFauna.HARE, -3.5, Y, 0.5);
        MarshintineMinds.Mind df = MarshintineMinds.born(far, new Random(3)); df.hunger = 0.9f; df.tired = 0; MarshintineMinds.MINDS.put(far, df);
        boolean raided = false;
        for (int i = 0; i < 20; i++) { MarshintineMinds.pick(far, df, w, rng); if (far.state == 1 && far.targetX >= 1.5 && far.targetX <= 5.5 && far.targetZ >= -0.5 && far.targetZ <= 3.5) raided = true; }
        check("nor head for them", !raided);
        System.out.println("V01261ScarecrowTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01261 SCARECROW CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
