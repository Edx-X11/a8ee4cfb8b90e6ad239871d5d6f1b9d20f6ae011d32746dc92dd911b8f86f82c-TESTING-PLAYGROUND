package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.258 the Rain Barrel. */
public class V01258RainBarrelTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int R = MarshintineIndustry.RAIN_BARREL;
        check("the rain barrel is block 1315, a solid block", R == 1315 && MarshintineItemRegistry.LAST_EXTRA >= 1315 && MarshintineFlatBlocks.isFlat(R)
                && MarshintineFlatBlocks.carrier(R) == MarshintineIndustry.CARRIER && MarshintineIndustry.owns(R) && !MarshintineIndustry.isMachine(R) && MarshintineItemRegistry.get(R) != null);
        int P = 10, C = 85;
        check("recipe: planks round a cobalt ingot, open at the top", Arrays.equals(MarshintineIndustry.recipe(new int[]{P, 0, P, P, C, P, P, P, P}, 3, 3), new int[]{R, 1})
                && MarshintineIndustry.recipe(new int[]{P, P, P, P, C, P, P, P, P}, 3, 3) == null);
        check("and the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33A.AABAAAA"));
        check("its water is kept in its state bits 2..4, facing bits left alone", MarshintineIndustry.barrelLevel(MarshintineIndustry.barrelMeta(3, 2)) == 2 && (MarshintineIndustry.barrelMeta(3, 2) & 3) == 3
                && MarshintineIndustry.barrelLevel(MarshintineIndustry.barrelMeta(0, 9)) == 4 && MarshintineIndustry.barrelLevel(0) == 0 && MarshintineIndustry.barrelLevel(MarshintineIndustry.barrelMeta(1, -3)) == 0);
        check("it holds four buckets and fills about once a minute", MarshintineIndustry.BARREL_MAX == 4 && MarshintineIndustry.BARREL_SECONDS == 60f);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400;
        for (int cx = -1; cx <= 0; cx++) for (int cz = -1; cz <= 0; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) { w.setBlock(x, Y - 1, z, (byte) 2); for (int y = Y; y < Y + 6; y++) w.setBlock(x, y, z, (byte) 0); }
        w.setBlock(0, Y - 1, 0, (byte) 2, MarshintineFarm.farmMeta(false, false));
        check("dry ground with no water near isn't wet", !MarshintineFarm.waterNear(w, 0, Y - 1, 0));
        w.setBlock(3, Y, 0, R, MarshintineIndustry.barrelMeta(0, 0));
        check("an empty barrel doesn't wet it", w.getFlatIfLoaded(3, Y, 0) == R && !MarshintineIndustry.barrelWater(w, 3, Y, 0) && !MarshintineFarm.waterNear(w, 0, Y - 1, 0));
        w.setMeta(3, Y, 0, MarshintineIndustry.barrelMeta(0, 2));
        check("a barrel with water in it does, within four blocks", MarshintineIndustry.barrelWater(w, 3, Y, 0) && MarshintineFarm.waterNear(w, 0, Y - 1, 0) && !MarshintineFarm.waterNear(w, -6, Y - 1, 0));
        String g = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineIndustry.java"));
        check("out in the rain under open sky it fills, a bucket at a time, up to four", g.contains("if (lv >= BARREL_MAX || !MarshintineHostiles.raining || !MarshintineFarm.skyOpen(app.chunkWorld, x, y, z)) { BARREL_FILL.remove(k); return; }")
                && g.contains("app.chunkWorld.setMeta(x, y, z, barrelMeta(m, lv + 1));") && g.contains("if (f == RAIN_BARREL) { barrelTick(app, p[0], p[1], p[2], dt); continue; }")
                && g.indexOf("if (f == RAIN_BARREL) { barrelTick(") < g.indexOf("if (!isMachine(f)) continue;"));
        check("buckets: an empty one takes water, a full one tips it in", g.contains("if (held == MarshintineItemRegistry.HIGHLAND_BUCKET && lv > 0) {") && g.contains("app.menu.giveOrDrop(MarshintineItemRegistry.LOCH_WATER_BUCKET, 1)")
                && g.contains("if (held == MarshintineItemRegistry.LOCH_WATER_BUCKET && lv < BARREL_MAX) {") && g.contains("app.menu.giveOrDrop(MarshintineItemRegistry.HIGHLAND_BUCKET, 1)"));
        check("model: staves, hoops and water", MarshintineIndustry.still(R).size() >= 12 && opaque(MarshintineIndustry.iconAt(R, 32)) > 250);
        System.out.println("V01258RainBarrelTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01258 RAIN BARREL CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
