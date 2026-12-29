package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.195 Lanterns, chains and Highland Rose Vines. */
public class V01195LanternsTest {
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
        check("ids 1221..1224", MarshintineItemRegistry.LAST_EXTRA >= 1224 && MarshintineLanterns.FIRST == 1221 && MarshintineLanterns.LAST == 1224);
        boolean all = true; for (int id = 1221; id <= 1224; id++) if (MarshintineItemRegistry.get(id) == null || !MarshintineFlatBlocks.isFlat(id) || !MarshintineLarder.isModel(id) || !MarshintineCozy.owns(id)) all = false;
        check("registered as flat model blocks", all);
        check("names", "IRON LANTERN".equals(MarshintineItemRegistry.get(1221).displayName) && "COPPER CHAIN".equals(MarshintineItemRegistry.get(1224).displayName));
        check("lanterns glow (carrier 82), chains are walked through (230)", MarshintineFlatBlocks.carrier(1221) == 82 && MarshintineFlatBlocks.carrier(1222) == 82 && MarshintineFlatBlocks.carrier(1223) == 230 && MarshintineFlatBlocks.carrier(1224) == 230);
        check("recipes", Arrays.equals(craft(new int[]{0, 85, 0, 85, 13, 85, 0, 85, 0}), new int[]{1221, 2}) && Arrays.equals(craft(new int[]{0, 472, 0, 472, 13, 472, 0, 472, 0}), new int[]{1222, 2})
                && Arrays.equals(craft(new int[]{85, 0, 0, 12, 0, 0, 85, 0, 0}), new int[]{1223, 4}) && Arrays.equals(craft(new int[]{472, 0, 0, 12, 0, 0, 472, 0, 0}), new int[]{1224, 4}));
        check("the cobalt stove recipe still makes a stove", Arrays.equals(craft(new int[]{85, 85, 85, 85, 72, 85, 85, 85, 85}), new int[]{1212, 1}));
        int m = 0; Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 20; i++) { seen.add(MarshintineLanterns.colour(m)); m = MarshintineLanterns.withColour(m, MarshintineLanterns.colour(m) + 1); }
        check("the glow cycles through 14 colours and wraps", seen.size() == 14 && MarshintineLanterns.colour(MarshintineLanterns.withColour(3, 13 + 1)) == 0 && (MarshintineLanterns.withColour(3, 5) & 3) == 3);
        check("hanging is its own bit and keeps the facing and colour", MarshintineLanterns.hanging(MarshintineLanterns.HANGING) && !MarshintineLanterns.hanging(MarshintineLanterns.withColour(2, 13)) && MarshintineLanterns.colour(MarshintineLanterns.withColour(2, 7) ^ MarshintineLanterns.HANGING) == 7);
        Set<Integer> rgbs = new HashSet<>(); for (int c = 0; c < 14; c++) rgbs.add(MarshintineLanterns.glowRgb(c));
        check("every glow colour is different", rgbs.size() == 14);
        boolean in = true, many = true;
        for (int id = 1221; id <= 1224; id++) for (int mm : new int[]{0, 1, 2, 3, MarshintineLanterns.HANGING, MarshintineLanterns.HANGING | 2 | (5 << 2)}) {
            List<float[]> l = MarshintineLanterns.parts(id, mm); if (l.size() < 8) many = false;
            for (float[] q : l) if (q[1] < -0.01f || q[4] > 16.01f || q[0] < -0.01f || q[3] > 16.01f || q[2] < -0.01f || q[5] > 16.01f) in = false; }
        check("models are detailed and stay inside their block", in && many);
        float topStand = 0, topHang = 0, lowHang = 99;
        for (float[] q : MarshintineLanterns.parts(1221, 0)) topStand = Math.max(topStand, q[4]);
        for (float[] q : MarshintineLanterns.parts(1221, MarshintineLanterns.HANGING)) { topHang = Math.max(topHang, q[4]); lowHang = Math.min(lowHang, q[1]); }
        check("a hung lantern reaches the block above, a standing one sits on the floor", topHang >= 15.99f && lowHang > 2f && topStand < 15f);
        boolean icons = true; for (int id = 1221; id <= 1224; id++) if (opaque(MarshintineLanterns.iconAt(id, 64)) < 60) icons = false;
        check("icons drawn from the models", icons);
        check("home icons still drawn through the shared helper", opaque(MarshintineCozy.iconAt(1213, 64)) >= 120);
        int[] vine = MarshintineLanterns.face(MarshintineLanterns.T_VINE, 16), rose = MarshintineLanterns.face(MarshintineLanterns.T_VINE_ROSE, 16);
        check("vine art: leaves with gaps, roses on clear ground", opaque(vine) > 60 && opaque(vine) < 230 && opaque(rose) > 10 && opaque(rose) < 60);
        int r = 0; for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) if (MarshintineLanterns.roses(x, 70, z)) r++;
        check("about one vine in four carries roses", r > 300 && r < 500);
        check("tiles 465..470 (470 the strand tip)", MarshintineLanterns.TILE_FIRST == 465 && MarshintineLanterns.TILE_LAST == 470 && MarshintineLanterns.T_VINE_TIP == 470);
        int[] tipT = MarshintineLanterns.face(MarshintineLanterns.T_VINE_TIP, 32); int lowHalf = 0, topHalf = 0; for (int i = 0; i < tipT.length; i++) if ((tipT[i] >>> 24) != 0) { if (i / 32 >= 24) lowHalf++; else if (i / 32 < 8) topHalf++; }
        check("a strand tip thins out towards the bottom", lowHalf < topHalf);
        int em = MarshintineLamps.enc(13, 14, 2 + 5);
        check("a coloured lantern lights the room in its colour", MarshintineLamps.rgbOf(em) != null && MarshintineLamps.levelOf(em) == 14);
        String mb = src("MarshintineMeshBuilder.java"), app = src("MarshintineGameApp.java");
        check("mesher: new vine tile, rose overlay, lantern light, model exception",
                mb.contains("strandEnd ? MarshintineLanterns.T_VINE_TIP : MarshintineLanterns.T_VINE") && mb.contains("MarshintineLanterns.roses(wx, y, wz)") && mb.contains("MarshintineLanterns.isLantern(s.extLocal(lx, y, lz))") && mb.contains("MarshintineLanterns.owns(s.extLocal(lx, y, lz))"));
        check("use with an empty hand changes the glow; sneak hangs it", app.contains("MarshintineLanterns.isLantern(flat) && held == 0") && app.contains("m ^ MarshintineLanterns.HANGING"));
        check("items.rbis and IDS.md", Files.readString(Paths.get("data/marshintine_items.rbis")).contains("{ id: 1224, key: \"copper_chain\"") && Files.readString(Paths.get("IDS.md")).contains("| 1221 | iron_lantern |"));

        System.out.println("V01195LanternsTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01195 LANTERNS CHECKS PASSED");
        System.exit(0);
    }
}
