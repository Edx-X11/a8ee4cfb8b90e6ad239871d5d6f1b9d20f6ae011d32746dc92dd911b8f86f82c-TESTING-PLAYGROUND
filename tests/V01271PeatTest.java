package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.271 peat: cut it with a Tushkar, dry it on a rack, burn it. */
public class V01271PeatTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    public static void main(String[] args) throws Exception {
        int T = MarshintineIndustry.TUSHKAR, WET = MarshintineIndustry.PEAT_TURF, DRY = MarshintineIndustry.DRIED_PEAT;
        check("the tushkar 1327, peat turf 1328 and dried peat 1329 are items", T == 1327 && WET == 1328 && DRY == 1329 && MarshintineItemRegistry.LAST_EXTRA >= 1329
            && MarshintineItemRegistry.get(T) != null && MarshintineItemRegistry.get(WET) != null && MarshintineItemRegistry.get(DRY) != null && MarshintineItemRegistry.get(T).maxStack == 1);
        check("recipe: two sticks over two cobalt ingots", Arrays.equals(MarshintineIndustry.recipe(new int[]{0, 12, 0, 0, 12, 0, 85, 85, 0}, 3, 3), new int[]{T, 1}));
        check("the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33.A..A.BB."));
        check("icons for all three", opaque(MarshintineIndustry.iconAt(T, 32)) > 60 && opaque(MarshintineIndustry.iconAt(WET, 32)) > 150 && opaque(MarshintineIndustry.iconAt(DRY, 32)) > 150);

        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400; for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) w.getOrCreateChunk(cx, cz);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) { for (int y = Y; y < Y + 4; y++) w.setBlock(x, y, z, (byte) 0); w.setBlock(x, Y - 1, z, (byte) 1); }
        int PEAT = MarshintineIndustry.PEAT_BLOCK;
        check("the tushkar cuts the bogs' own Peat block (232, dug with a shovel for one)", PEAT == 232 && MarshintineItemRegistry.get(PEAT) != null && MarshintineItemRegistry.get(PEAT).displayName.equals("PEAT"));
        for (int x = 0; x < 4; x++) w.setBlock(x, Y - 1, 0, (byte) PEAT);
        w.setBlock(0, Y - 1, 3, MarshintineFluidEngine.WATER);
        Random rng = new Random(5);
        check("a Peat block is for cutting", MarshintineIndustry.bog(w, 0, Y - 1, 0));
        check("grass, even beside water, isn't", !MarshintineIndustry.bog(w, 0, Y - 1, 2) && MarshintineIndustry.cutPeat(w, 0, Y - 1, 2, rng) == 0 && (w.getBlockIfLoaded(0, Y - 1, 2) & 0xFF) == 1);
        int n = MarshintineIndustry.cutPeat(w, 0, Y - 1, 0, rng);
        check("cutting takes the block and gives two or three turves, where a shovel digs one", (n == 2 || n == 3) && (w.getBlockIfLoaded(0, Y - 1, 0) & 0xFF) == 0);
        int threes = 0; for (int i2 = 0; i2 < 300; i2++) { w.setBlock(1, Y - 1, 0, (byte) PEAT); if (MarshintineIndustry.cutPeat(w, 1, Y - 1, 0, rng) == 3) threes++; }
        check("three now and then (about a third)", threes > 60 && threes < 140);
        check("a turf hangs on a Drying Rack and dries to Dried Peat", MarshintineDrying.driesTo(WET) == DRY && MarshintineDrying.dried(DRY) && !MarshintineDrying.dried(WET));
        check("wet peat won't burn", MarshintineIndustry.burnSeconds(WET) == 0f && MarshintineKiln.fuelSeconds(WET) == 0f);
        check("dried peat burns longer than a log, in the generator and the kiln", MarshintineIndustry.burnSeconds(DRY) > MarshintineIndustry.burnSeconds(4) && MarshintineKiln.fuelSeconds(DRY) > MarshintineKiln.fuelSeconds(4));
        check("two dried turves outburn the Peat block they came from: generator, kiln and Smokehouse", 2 * MarshintineIndustry.burnSeconds(DRY) > MarshintineIndustry.burnSeconds(232) && 2 * MarshintineKiln.fuelSeconds(DRY) > MarshintineKiln.fuelSeconds(232)
            && 2 * MarshintineSmokeworks.smokeFuel(DRY) > MarshintineSmokeworks.smokeFuel(232) && MarshintineSmokeworks.smokeFuel(WET) == 0f);
        String g = src("MarshintineGameApp.java");
        check("using a tushkar on peat cuts it (the cut goes to co-op players); on grass it says to find a bog", g.contains("int n = MarshintineIndustry.cutPeat(chunkWorld, x, y, z, worldRng);") && g.contains("if (net != null) net.sendBlock(x, y, z, 0);") && g.contains("A TUSHKAR CUTS PEAT: FIND A PEAT BOG AND USE IT ON THE PEAT"));
        check("the rack draws a turf, not a strip of meat", src("MarshintineDrying.java").contains("} else if (it == MarshintineIndustry.PEAT_TURF || it == MarshintineIndustry.DRIED_PEAT) {"));
        System.out.println("V01271PeatTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01271 PEAT CHECKS PASSED");
        else System.exit(1);
    }
}
