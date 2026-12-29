package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.191 Cozy IV: croft furniture, sitting, the stone fireplace. */
public class V01191HomeTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static int[] craft(int[] grid) throws Exception {
        java.lang.reflect.Method m = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, (Object) grid);
    }

    public static void main(String[] args) throws Exception {
        check("ids 1213..1220", MarshintineItemRegistry.LAST_EXTRA >= 1220 && MarshintineHome.FIRST == 1213 && MarshintineHome.LAST == 1220);
        boolean all = true; for (int id = 1213; id <= 1220; id++) if (MarshintineItemRegistry.get(id) == null || !MarshintineFlatBlocks.isFlat(id) || !MarshintineLarder.isModel(id)) all = false;
        check("all registered as drawn models", all);
        check("names", "CROFT CHAIR".equals(MarshintineItemRegistry.get(1213).displayName) && "STONE FIREPLACE".equals(MarshintineItemRegistry.get(1217).displayName) && "BRAIDED RUG".equals(MarshintineItemRegistry.get(1220).displayName));
        check("rug and bunting are walked through, the rest are solid", MarshintineFlatBlocks.carrier(1220) == 230 && MarshintineFlatBlocks.carrier(1219) == 230 && MarshintineFlatBlocks.carrier(1215) == 195);
        check("the fireplace gives light", MarshintineFlatBlocks.carrier(1217) == 58 && MarshintineBlockData.lightLevel(58) >= 14);
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1220, key: \"braided_rug\"") && Files.readString(Paths.get("IDS.md")).contains("| 1217 | stone_fireplace |") && Files.readString(Paths.get("IDS.md")).matches("(?s).*item and block 12[2-9][0-9].*"));
        check("tiles follow the kettle's", MarshintineHome.TILE_FIRST == MarshintineCozy.TILE_LAST + 1);

        int P = 10, S = 12, W = 30;
        int[][][] cases = {{{P, 0, 0, P, P, P, S, 0, S}, {1213, 1}}, {{0, 0, P, P, P, P, S, 0, S}, {1213, 1}}, {{P, P, P, S, 0, S, 0, 0, 0}, {1214, 1}}, {{P, P, P, S, 0, S, S, 0, S}, {1215, 1}},
                {{P, S, P, 0, 0, 0, 0, 0, 0}, {1216, 2}}, {{171, 171, 171, 171, 72, 171, 171, 171, 171}, {1217, 1}}, {{9, 100, 0, P, P, 0, 0, 0, 0}, {1218, 1}}, {{S, W, S, 0, 0, 0, 0, 0, 0}, {1219, 4}}, {{0, 168, 0, W, W, W, 0, 0, 0}, {1220, 2}}};
        for (int[][] c : cases) { int[] r = craft(c[0]); check("recipe for " + c[1][0], r != null && r[0] == c[1][0] && r[1] == c[1][1]); }
        int[] r = craft(new int[]{P, P, 0, P, P, 0, 0, 0, 0});
        check("four planks still make what they made", r != null && r[0] == 11);
        r = craft(new int[]{S, S, 0, S, S, 0, 0, 0, 0});
        check("four sticks still make wool", r != null && r[0] == 30);

        boolean in = true, many = true;
        for (int id = 1213; id <= 1220; id++) for (int f = 0; f < 4; f++) { List<float[]> l = MarshintineHome.parts(id, f); if (l.size() < 3) many = false; for (float[] q : l) if (q[1] < -0.01f || q[4] > 18 || q[0] < -1 || q[3] > 17 || q[2] < -1 || q[5] > 17) in = false; }
        check("models stay in or just over their block, every way round", in && many);
        boolean fire = false; for (float[] q : MarshintineHome.parts(MarshintineHome.FIREPLACE, 0)) if ((int) q[6] == MarshintineLarder.T_FIRE) fire = true;
        check("the fireplace burns", fire);
        float rugTop = 0; for (float[] q : MarshintineHome.parts(MarshintineHome.RUG, 0)) rugTop = Math.max(rugTop, q[4]);
        check("the rug lies flat", rugTop < 1.2f);
        float tableTop = 0; for (float[] q : MarshintineHome.parts(MarshintineHome.TABLE, 0)) tableTop = Math.max(tableTop, q[4]);
        check("the table is table height", tableTop == 16f);
        check("sit on chairs and stools only", MarshintineHome.seat(1213) && MarshintineHome.seat(1214) && !MarshintineHome.seat(1215) && MarshintineHome.seatHeight(1213) > 0.4);
        boolean icons = true; for (int id = 1213; id <= 1220; id++) { int[] ic = MarshintineCozy.iconAt(id, 64); int n = 0; for (int c : ic) if ((c >>> 24) != 0) n++; if (n < 120) icons = false; }
        check("every icon is drawn", icons);
        boolean faces = true; for (int t = MarshintineHome.TILE_FIRST; t <= MarshintineHome.TILE_LAST; t++) for (int c : MarshintineHome.face(t, 16)) if ((c >>> 24) != 0xFF) faces = false;
        check("tile faces are solid", faces);

        String app = src("MarshintineGameApp.java"), lar = src("MarshintineLarder.java");
        check("a fireplace heats pots and kettles", lar.contains("MarshintineHome.FIREPLACE"));
        check("a fireplace counts as a fire", app.contains("chunkWorld.getFlatIfLoaded(x, y, z) == MarshintineHome.FIREPLACE"));
        check("sitting down and standing up", app.contains("chairSeat = new int[]{x, y, z}") && app.contains("if (snk || !MarshintineHome.seat(sf)") && app.contains("|| chairSeat != null; }"));

        System.out.println("V01191HomeTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01191 HOME CHECKS PASSED");
        System.exit(0);
    }
}
