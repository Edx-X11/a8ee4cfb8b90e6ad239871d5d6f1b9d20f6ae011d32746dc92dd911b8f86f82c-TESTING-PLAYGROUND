package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.260 the Watering Can. */
public class V01260WateringCanTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static int opaque(int[] px) { int n = 0; for (int c : px) if ((c >>> 24) != 0) n++; return n; }
    public static void main(String[] args) throws Exception {
        int E = MarshintineIndustry.WATERING_CAN, F = MarshintineIndustry.FULL_CAN, C = 85;
        check("the cans are items 1316 and 1317, one to a stack", E == 1316 && F == 1317 && MarshintineItemRegistry.LAST_EXTRA >= 1317 && MarshintineItemRegistry.get(E) != null && MarshintineItemRegistry.get(F) != null
                && MarshintineItemRegistry.get(E).maxStack == 1 && MarshintineItemRegistry.get(F).maxStack == 1 && !MarshintineFlatBlocks.isFlat(E));
        check("recipe: five cobalt ingots, a can with its spout", Arrays.equals(MarshintineIndustry.recipe(new int[]{0, 0, C, C, C, 0, C, C, 0}, 3, 3), new int[]{E, 1}));
        check("the recipe guide knows the shape", Arrays.asList(MarshintineRecipeGuide.SHAPES).contains("33..AAA.AA."));
        check("both drawn, the full one with water", MarshintineIndustry.drawsIcon(E) && opaque(MarshintineIndustry.iconAt(E, 32)) > 120 && MarshintineIndustry.canParts(true).size() == MarshintineIndustry.canParts(false).size() + 1);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        int Y = 400;
        w.getOrCreateChunk(0, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) { w.setBlock(x, Y - 1, z, (byte) 2); for (int y = Y; y < Y + 4; y++) w.setBlock(x, y, z, (byte) 0); }
        for (int x = 4; x <= 8; x++) for (int z = 4; z <= 8; z++) w.setBlock(x, Y - 1, z, (byte) 2, MarshintineFarm.farmMeta(false, x == 6 && z == 6));
        MarshintineFarm.WATERED.clear();
        int n = MarshintineFarm.waterBed(w, 5, Y - 1, 5);
        check("a splash wets the 3x3 bed round it", n == 9 && MarshintineFarm.isWet(w.getMeta(4, Y - 1, 4)) && MarshintineFarm.isWet(w.getMeta(6, Y - 1, 6)) && !MarshintineFarm.isWet(w.getMeta(7, Y - 1, 7)));
        check("and rich soil stays rich", MarshintineFarm.isRich(w.getMeta(6, Y - 1, 6)));
        check("it stays watered for ten minutes", MarshintineFarm.watered(5, Y - 1, 5) && !MarshintineFarm.watered(8, Y - 1, 8) && MarshintineFarm.WATERED_SECONDS == 600f);
        check("aimed at a crop, it waters the farmland under it", MarshintineFarm.waterBed(w, 8, Y, 8) == 4 && MarshintineFarm.watered(8, Y - 1, 8));
        check("on bare ground it does nothing", MarshintineFarm.waterBed(w, 13, Y - 1, 13) == 0);
        MarshintineFarm.dryWatered(599f);
        check("then dries", MarshintineFarm.watered(5, Y - 1, 5));
        MarshintineFarm.dryWatered(2f);
        check("after ten minutes", !MarshintineFarm.watered(5, Y - 1, 5));
        String fa = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineFarm.java")), ga = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java")),
                ind = Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/MarshintineIndustry.java"));
        check("the farm counts a watered bed as wet", fa.contains("|| watered(x, y, z);") && fa.contains("dryWatered(dt);"));
        check("a full can splashes and comes back empty; a barrel fills an empty one", ga.contains("if (held == MarshintineIndustry.FULL_CAN && MarshintineFarm.waterBed(chunkWorld, x, y, z) > 0) {") && ga.contains("menu.invIds[selectedSlot] = MarshintineIndustry.WATERING_CAN;")
                && ind.contains("if (held == WATERING_CAN && lv > 0) {") && ind.contains("app.menu.invIds[app.selectedSlot] = FULL_CAN;"));
        System.out.println("V01260WateringCanTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01260 WATERING CAN CHECKS PASSED");
        if (fail > 0) System.exit(1);
    }
}
