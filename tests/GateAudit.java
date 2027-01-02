package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** FINAL THREAD GATE id audit (v0.1.12): ids, keys, icons, icon cells and "Craft:" recipes. */
public class GateAudit {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        int last = MarshintineItemRegistry.LAST_EXTRA;
        Set<String> keys = new HashSet<>(); List<String> dupKeys = new ArrayList<>(), missing = new ArrayList<>(), noIcon = new ArrayList<>();
        Map<String, Integer> cells = new HashMap<>(); List<String> cellClash = new ArrayList<>();
        for (int id = 1; id <= last; id++) {
            var d = MarshintineItemRegistry.get(id);
            if (d == null) { missing.add("" + id); continue; }
            if (!keys.add(d.key)) dupKeys.add(id + ":" + d.key);
            if (id > 255) {
                if (!MarshintineItemIcons.has(id) || MarshintineItemIcons.icon16(id) == null) noIcon.add(id + ":" + d.key);
                int[] c = MarshintineAtlasMap.itemSlot(id);
                String k = c[0] + "," + c[1];
                Integer prev = cells.put(k, id);
                if (prev != null) cellClash.add(prev + "/" + id);
            }
        }
        check(missing.isEmpty(), "every id 1.." + last + " is registered" + (missing.isEmpty() ? "" : ": missing " + missing));
        check(dupKeys.isEmpty(), "no two ids share a key" + (dupKeys.isEmpty() ? "" : ": " + dupKeys));
        check(noIcon.isEmpty(), "every item above 255 has a hand-drawn icon" + (noIcon.isEmpty() ? "" : ": " + noIcon));
        check(cellClash.isEmpty(), "items 256.." + last + " use distinct spare atlas cells" + (cellClash.isEmpty() ? "" : ": " + cellClash));
        check(last < MarshintineItemRegistry.DYNAMIC_FIRST, "the last item id (" + last + ") is a built-in id with an icon (atlas cells to " + MarshintineAtlasMap.EXT_MAX + ", then icon pages; built-ins end at " + (MarshintineItemRegistry.DYNAMIC_FIRST - 1) + ")");   /* v0.1.181 */
        check(MarshintineItemRegistry.MAX_ID == 255, "block ids stay within one byte (0..255)");

        // data files agree with the registry
        String items = Files.readString(ROOT.resolve("data/marshintine_items.rbis"));
        List<String> notInData = new ArrayList<>();
        for (int id = 256; id <= last; id++) if (!items.contains("id: " + id + ", key: \"" + MarshintineItemRegistry.get(id).key + "\"")) notInData.add("" + id);
        check(notInData.isEmpty(), "data/marshintine_items.rbis lists every item above 255 with the registry's key" + (notInData.isEmpty() ? "" : ": " + notInData));
        String ids = Files.readString(ROOT.resolve("IDS.md"));
        List<String> notDocumented = new ArrayList<>();
        for (int id = 294; id <= last; id++) if (!ids.contains("| " + id + " |") && !(id >= 301 && id <= 312)) notDocumented.add("" + id);
        check(notDocumented.isEmpty(), "IDS.md documents items 294.." + last + (notDocumented.isEmpty() ? "" : ": missing " + notDocumented));

        // "Craft:" items must have a crafting recipe somewhere
        Set<Integer> outputs = new HashSet<>();
        String menu = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/BetaMenuSystem.java"));
        Matcher m = Pattern.compile("return new int\\[\\]\\{(\\d+),").matcher(menu);
        while (m.find()) outputs.add(Integer.parseInt(m.group(1)));
        // v0.1.13 recipes live in MarshintineDecor and name their outputs by constant (STAINED_GLASS + t covers the 5 tints)
        String decor = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineDecor.java"));
        Matcher dm = Pattern.compile("return new int\\[\\]\\{([A-Z_]+)( \\+ t)?,").matcher(decor);
        while (dm.find()) { int v = MarshintineDecor.class.getField(dm.group(1)).getInt(null); if (dm.group(2) != null) for (int t = 0; t < 5; t++) outputs.add(v + t); else outputs.add(v); }
        // v0.1.14 recipes live in MarshintineStates114, by constant name or number
        String st114 = Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintineStates114.java"));
        Matcher sm = Pattern.compile("return new int\\[\\]\\{([A-Z_]+|\\d+),").matcher(st114);
        while (sm.find()) outputs.add(sm.group(1).matches("\\d+") ? Integer.parseInt(sm.group(1)) : MarshintineStates114.class.getField(sm.group(1)).getInt(null));
        String rec = Files.readString(ROOT.resolve("data/marshintine_recipes.rbis"));
        Matcher r = Pattern.compile("output:\\s*\\{\\s*item:\\s*\"marshintine:([a-z0-9_]+)\"").matcher(rec);
        Map<String, Integer> byKey = new HashMap<>();
        for (int id = 1; id <= last; id++) { var d = MarshintineItemRegistry.get(id); if (d != null) byKey.put(d.key, id); }
        while (r.find()) { Integer id = byKey.get(r.group(1)); if (id != null) outputs.add(id); }
        // recipes computed in code rather than listed: armour sets, broadswords and fireworks
        for (int m2 : new int[]{184, 48, 558}) {   /* v0.1.110: and the Harvester's bloomgrain */
            int[][] shapes = {{m2, m2, m2, m2, 0, m2}, {m2, 0, m2, m2, m2, m2, m2, m2, m2}, {m2, m2, m2, m2, 0, m2, m2, 0, m2}, {m2, 0, m2, m2, 0, m2}};
            int[] hs = {2, 3, 3, 2};
            for (int s = 0; s < 4; s++) { int[] o = BetaMenuSystem.armourRecipe(shapes[s], hs[s], 3); if (o != null) outputs.add(o[0]); }
        }
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        for (int mat : new int[]{10, 3, 85, 48}) { int[] o = (int[]) mbr.invoke(null, (Object) new int[]{0, mat, 0, 0, mat, 0, mat, 12, mat}); if (o != null) outputs.add(o[0]); }
        int[] star = MarshintineFireworks.craft(new int[]{196, MarshintineFireworks.ROSE_PINK_DYE, 0, 0}, null), rocket = MarshintineFireworks.craft(new int[]{196, 143, 0, 0}, null);
        if (star != null) outputs.add(star[0]); if (rocket != null) outputs.add(rocket[0]);
        // v0.1.71: the farm's recipes are computed in code (shapeless)
        for (int[] g : new int[][]{{454, 13}, {453}, {453, 145, 154}, {215}, {5, 5, 5, 5}, {459, 461}}) {
            int[] o = MarshintinePumpkins.recipe(g, 1, g.length); if (o == null) o = MarshintineFarm.recipe(g, 1, g.length); if (o != null) outputs.add(o[0]);
        }
        // v0.1.109: the Sky Gardens' recipes are computed in code too
        { int[] gold = new int[9]; java.util.Arrays.fill(gold, MarshintineStarfall.ASTRAL_GOLD); gold[4] = MarshintineSkyFarm.SKY_CARROT;
          for (int[] o : new int[][]{MarshintineSkyFarm.recipe(new int[]{558, 558, 558}, 1, 3), MarshintineSkyFarm.recipe(gold, 3, 3), MarshintineSkyFarm.recipe(new int[]{564}, 1, 1), MarshintineSkyFarm.recipe(new int[]{563}, 1, 1)}) if (o != null) outputs.add(o[0]); }
        // v0.1.150: the bees' recipes are computed in code
        { final int P = 10, C = 652, G = 26, B = 654, H = 653, HB = 656, W = 655;
          for (int[][] br : new int[][][]{{{P, P, P, C, C, C, P, P, P}, {3, 3}}, {{G, 0, G, 0, G, 0}, {2, 3}}, {{H, H, H, H}, {2, 2}}, {{C, C, C, C}, {2, 2}}, {{W, W, W, W}, {2, 2}}, {{0, G, 0, G, C, G, 0, G, 0}, {3, 3}}, {{0, B, 0, B, HB, B, 0, B, 0}, {3, 3}}}) {
              int[] o = MarshintineBees.recipe(br[0], br[1][0], br[1][1]); if (o != null) outputs.add(o[0]); } }
        // v0.1.151: candles, lamps and the fifty dyes are computed in code
        { int[][] gs = {{140, 655}, {663, 655}};
          int[][] hw = {{2, 1}, {1, 2}};
          for (int k = 0; k < gs.length; k++) { int[] o = MarshintineLamps.recipe(gs[k], hw[k][0], hw[k][1]); if (o != null) outputs.add(o[0]); }
          int[] o1 = MarshintineLamps.recipe(new int[]{26, 275, 26, 275, 185, 275, 26, 275, 26}, 3, 3); if (o1 != null) outputs.add(o1[0]);
          int[] o2 = MarshintineLamps.recipe(new int[]{3, 237, 3, 237, 185, 237, 3, 237, 3}, 3, 3); if (o2 != null) outputs.add(o2[0]);
          for (int c = 1; c < 16; c++) { int[] dy = MarshintineLamps.DYES[c]; int[] g = new int[1 + dy.length]; g[0] = 662; System.arraycopy(dy, 0, g, 1, dy.length); int[] o = MarshintineLamps.recipe(g, 1, g.length); if (o != null) outputs.add(o[0]); }
          { int[] o = MarshintineBanners.recipe(new int[]{30, 30, 30, 30, 30, 30, 0, 12, 0}, 3, 3); if (o != null) outputs.add(o[0]); o = MarshintineBanners.recipe(new int[]{140, 140, 10, 10}, 2, 2); if (o != null) outputs.add(o[0]);   // v0.1.153
            for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { int[] rb = MarshintineBeds.recolour(new int[]{29, d.id(), 0, 0}); if (rb != null) outputs.add(rb[0]); }
            int[] r2 = MarshintineBeds.recolour(new int[]{728, 655, 0, 0}); if (r2 != null) outputs.add(r2[0]); }
          { int[] o = MarshintineTrims.recipe(new int[]{85, 85, 10, 10, 10, 10}, 3, 2); if (o != null) outputs.add(o[0]); int[] c = MarshintineTrims.copyCraft(new int[]{85, 85, 85, 85, MarshintineTrims.TEMPLATE, 85, 85, 25, 85}, new int[]{0, 0, 0, 0, 3, 0, 0, 0, 0}); if (c != null) outputs.add(c[0]); }   // v0.1.154
          for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { int[] o = MarshintineInk.recipe(new int[]{13, d.id()}, 1, 2); if (o != null) outputs.add(o[0]); }   // v0.1.161 coloured torches
          { int[] o = MarshintineInk.recipe(new int[]{508, 27}, 1, 2); if (o != null) outputs.add(o[0]); }
          { int[][][] mg = {{{85, 12}, {2, 1}}, {{85, 141, 12, 12}, {2, 2}}, {{184, 140, 184, 184, 184, 184}, {2, 3}}, {{143, 3}, {2, 1}}, {{25, 25, 25, 3, 85, 3}, {2, 3}}, {{10, 10, 10, 4, 85, 4}, {2, 3}}, {{85, 85, 12, 0}, {2, 2}}};   // v0.1.160 Highland Masonry; v0.1.162 the hammer
          { int[][] gg = {{26, 26}, {26, 57}, {26, 0, 26, 0, 26, 0, 26, 0, 26}, {0, 26, 0, 26, 85, 26, 0, 26, 0}, {26, 26, 26, 26, 44, 26, 26, 26, 26}, {26, 27}, {85, 85, 85, 85, 85, 85}, {472, 472, 472, 472, 472, 472}};   // v0.1.171 Glassworks
            int[][] ghw = {{2, 1}, {1, 2}, {3, 3}, {3, 3}, {3, 3}, {1, 2}, {2, 3}, {2, 3}};
            for (int k = 0; k < gg.length; k++) { int[] o = MarshintineGlassworks.recipe(gg[k], ghw[k][0], ghw[k][1]); if (o != null) outputs.add(o[0]); }
            for (MarshintineDyes.Dye dy : MarshintineDyes.ALL) { int[] o = MarshintineGlassworks.recipe(new int[]{26, 26, 26, 26, dy.id(), 26, 26, 26, 26}, 3, 3); if (o != null) outputs.add(o[0]); }
            for (int g = 0; g < MarshintineGlassworks.GLASSES; g++) { int gi = MarshintineGlassworks.GLASS0 + g; int[] o = MarshintineGlassworks.recipe(new int[]{gi, gi, gi, gi, gi, gi}, 2, 3); if (o != null) outputs.add(o[0]); o = MarshintineGlassworks.recipe(new int[]{gi, gi, gi}, 1, 3); if (o != null) outputs.add(o[0]); }
            for (int s = 0; s < 4; s++) { int[] o = MarshintineGlassworks.recipe(new int[]{MarshintineGlassworks.COPPER0 + s, 655}, 1, 2); if (o != null) outputs.add(o[0]); } }
          { int c = 472, gl = 26, pl = 10, co = 85;   // v0.1.172 Glassworks II
            int[][] gg = {{853, 853}, {gl, gl, gl, gl, c, gl, gl, gl, gl}, {c, c, c, c}, {c, c, c, c, c, c}, {gl, gl, pl, pl, pl, pl}, {781, 781, pl, pl, pl, pl}, {gl, gl, co, co, co, co},
                    {pl, gl, pl, pl, gl, pl}, {co, gl, co, co, gl, co}, {87, 87, 87, 87, 87, 87}, {517, 517, 517, 517, 517, 517}, {412, 412, 412, 412, 412, 412}, {844, 35}};
            int[][] ghw2 = {{1, 2}, {3, 3}, {2, 2}, {3, 2}, {3, 2}, {3, 2}, {3, 2}, {2, 3}, {2, 3}, {2, 3}, {2, 3}, {2, 3}, {1, 2}};
            for (int k = 0; k < gg.length; k++) { int[] o = MarshintineGlassworks2.recipe(gg[k], ghw2[k][0], ghw2[k][1]); if (o != null) outputs.add(o[0]); }
            for (int s = 0; s < 4; s++) { int b = MarshintineGlassworks2.COPPER_BLOCK + s, g = MarshintineGlassworks2.COPPER_GLASS + s;
              int[] o = MarshintineGlassworks2.recipe(new int[]{b, b, b, b}, 2, 2); if (o != null) outputs.add(o[0]);
              o = MarshintineGlassworks2.recipe(new int[]{g, g, g, g, g, g}, 2, 3); if (o != null) outputs.add(o[0]); }
            for (int id = MarshintineGlassworks2.FIRST; id <= MarshintineGlassworks2.LAST; id++) { int[] o = MarshintineGlassworks.recipe(new int[]{id, 655}, 1, 2); if (o != null) outputs.add(o[0]); } }
          for (int[][] g : new int[][][]{{{3, 98, 98, 3}, {2, 2}}, {{772, 772, 772}, {1, 3}}, {{772, 94}, {1, 2}}, {{350, 350, 350, 350}, {2, 2}}, {{349, 3, 3, 349}, {2, 2}}, {{229, 229, 229, 229}, {2, 2}}}) { int[] o = MarshintineFlatBlocks.recipe(g[0], g[1][0], g[1][1]); if (o != null) outputs.add(o[0]); }   // v0.1.170 the first flattened blocks
          for (int ing : new int[]{85, 87, MarshintineHeartsteel.HEARTSTEEL}) { int[] o = MarshintineChests.recipe(new int[]{ing, ing, ing, ing, 10, ing, ing, ing, ing}, 3, 3); if (o != null) outputs.add(o[0]); }   // v0.1.166 chest bands
            for (int[][] g : mg) { int[] o = MarshintineMasonryArt.recipe(g[0], g[1][0], g[1][1]); if (o != null) outputs.add(o[0]); } }
          for (MarshintineDyes.Dye d : MarshintineDyes.ALL) { int[] o = d.source() == 563 ? MarshintineDyes.recipe(new int[]{563, 563}, 1, 2) : MarshintineDyes.recipe(new int[]{d.source()}, 1, 1); if (o != null) outputs.add(o[0]); } }
        { int[] sh = {10, 10, 10, 10, 232, 10, 10, 10, 10}, bl = {195, 195, 195, 195, 27, 195, 195, 195, 195};   /* v0.1.177 the Smokehouse and the Bloomery */
          for (int[] g : new int[][]{sh, bl}) { int[] o = MarshintineSmokeworks.recipe(g, 3, 3); if (o != null) outputs.add(o[0]); } }
        for (int[] g : new int[][]{{920}, {924}, {928}}) { int[] o = MarshintineWoods.recipe(g, 1, 1); if (o != null) outputs.add(o[0]); }   /* v0.1.178 the woods */
        { int[] o = MarshintineWoods.recipe(new int[]{920, 172}, 1, 2); if (o != null) outputs.add(o[0]); }
        java.util.List<Integer> colourProbe = new java.util.ArrayList<>(java.util.List.of(27, 215, 155, 232, 3));
        for (MarshintineDyes.Dye dy : MarshintineDyes.ALL) colourProbe.add(dy.id());
        for (int d : colourProbe) {   /* v0.1.179 World of Colour: every dye on wool, harling and a pot */
            int[] o = MarshintineColour.recipe(new int[]{30, d}, 1, 2); if (o != null) outputs.add(o[0]);
            o = MarshintineColour.recipe(new int[]{986, d}, 1, 2); if (o != null) outputs.add(o[0]);
            o = MarshintineColour.recipe(new int[]{150, 351, d}, 1, 3); if (o != null) outputs.add(o[0]);
        }
        for (int i = 0; i < 20; i++) { int[] o = MarshintineColour.recipe(new int[]{934 + i, 934 + i}, 1, 2); if (o != null) outputs.add(o[0]); }
        for (int i = 0; i < 6; i++) { int[] q = MarshintineColour.SETT_RECIPE[i]; int[] o = MarshintineColour.recipe(new int[]{934 + q[0], 934 + q[1], 934 + q[2], 934 + q[3]}, 2, 2); if (o != null) outputs.add(o[0]); o = MarshintineColour.recipe(new int[]{974 + i, 974 + i}, 1, 2); if (o != null) outputs.add(o[0]); }
        { int[] o = MarshintineColour.recipe(new int[]{351, 57, 98, 98}, 2, 2); if (o != null) outputs.add(o[0]); }
        for (int s = 0; s < 4; s++) { int[] o = MarshintinePottery.recipe(MarshintinePottery.SHAPE_GRID[s], MarshintinePottery.SHAPE_H[s], 3); if (o != null) outputs.add(o[0]); }   /* v0.1.180 pottery */
        { int[] o = MarshintinePottery.recipe(new int[]{141, 12}, 2, 1); if (o != null) outputs.add(o[0]); }
        { int[] o = MarshintineBottles.recipe(new int[]{10, 85, 10, 0, 55, 0, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.181 */
        { int[] o = MarshintineDrying.recipe(new int[]{10, 12, 10, 140, 140, 140, 10, 0, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.182 */
        for (int i = 0; i < 6; i++) { int[] o = MarshintineColour.recipe(new int[]{1154 + i, 1154 + i}, 1, 2); if (o != null) outputs.add(o[0]); }   /* v0.1.183 */
        for (int[][] g : new int[][][]{{{0, 12, 0, 85, 0, 85, 85, 85, 85}, {3, 3}}, {{168, 168}, {1, 2}}, {{1184}, {1, 1}}, {{1187, 1187}, {1, 2}}, {{1182, 1182, 1182}, {1, 3}}, {{1182, 102, 653}, {1, 3}}, {{1187, 1187, 145, 155}, {2, 2}}, {{12, 472, 472, 472}, {2, 2}}, {{168, 168}, {2, 1}}, {{85, 85, 85, 85, 72, 85, 85, 85, 85}, {3, 3}}, {{10, 0, 0, 10, 10, 10, 12, 0, 12}, {3, 3}}, {{10, 10, 10, 12, 0, 12}, {2, 3}}, {{10, 10, 10, 12, 0, 12, 12, 0, 12}, {3, 3}}, {{10, 12, 10}, {1, 3}}, {{171, 171, 171, 171, 72, 171, 171, 171, 171}, {3, 3}}, {{9, 100, 10, 10}, {2, 2}}, {{12, 30, 12}, {1, 3}}, {{0, 168, 0, 30, 30, 30}, {2, 3}}}) {   /* v0.1.188 kettle, teacups, stove; v0.1.191 croft furniture */   /* v0.1.185 the Larder */
            int[] o = MarshintineLarder.recipe(g[0], g[1][0], g[1][1]); if (o != null) outputs.add(o[0]); }
        for (int[][] g : new int[][][]{{{0, 85, 0, 85, 13, 85, 0, 85, 0}, {3, 3}}, {{0, 472, 0, 472, 13, 472, 0, 472, 0}, {3, 3}}, {{85, 12, 85}, {3, 1}}, {{472, 12, 472}, {3, 1}}}) {   /* v0.1.195 lanterns and chains */
            int[] o = MarshintineLarder.recipe(g[0], g[1][0], g[1][1]); if (o != null) outputs.add(o[0]); }
        for (int[][] g : new int[][][]{{{371, 371, 0, 371, 85, 0, 0, 0, 371}, {3, 3}}, {{184, 184, 184, 184, 85, 184}, {2, 3}}, {{184, 0, 0, 184, 184, 184, 184, 0, 184}, {3, 3}}, {{85, 0, 0, 85, 85, 85, 85, 0, 85}, {3, 3}}, {{539, 0, 0, 539, 539, 539, 539, 0, 539}, {3, 3}}, {{13, 371, 13}, {1, 3}}}) {   /* v0.1.201 the lead and the saddle; v0.1.202 garron armour */
            int[] o = MarshintineLarder.recipe(g[0], g[1][0], g[1][1]); if (o != null) outputs.add(o[0]); }
        for (int d : colourProbe) for (int s = 0; s < 4; s++) { int[] o = MarshintinePottery.recipe(new int[]{1002 + s, d}, 1, 2); if (o != null) outputs.add(o[0]); }
        { int[] o = MarshintineLarder.recipe(new int[]{1234, 184}, 1, 2); if (o != null) outputs.add(o[0]); }   /* v0.1.210 the drinking horn and the 27 horns */
        for (int i = 0; i < MarshintineGoats.HORNS.length; i++) { int[] o = MarshintineLarder.recipe(new int[]{1234, MarshintineGoats.ingredient(i)}, 1, 2); if (o != null) outputs.add(o[0]); }
        for (int cm : new int[]{10, 141, 85, 7, 476, 412, 517}) { int[] o = MarshintineLarder.recipe(new int[]{cm, cm, 12}, 1, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.216 the carpenter's tools */
        { int[] o = MarshintineLarder.recipe(new int[]{12, MarshintineVerticality.ROPE_COIL, 12, 12, 0, 12, 12, 0, 12}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.218 Timber Staging */
        for (int[] g : new int[][]{{12, 10, 12}}) { int[] o = MarshintineLarder.recipe(g, 3, 1); if (o != null) outputs.add(o[0]); }   /* v0.1.222 Highland Industry I */
        for (int[] g : new int[][]{{10, 10, 10, 10, 1272, 10, 10, 10, 10}, {30, 12, 30, 12, 1272, 12, 30, 12, 30}, {171, 171, 171, 0, 1272, 0, 171, 171, 171}, {0, 10, 0, 10, 1272, 10, 0, 85, 0}, {0, 85, 0, 10, 10, 10, 12, 0, 12}}) { int[] o = MarshintineLarder.recipe(g, 3, 3); if (o != null) outputs.add(o[0]); }
        { int[] o = MarshintineLarder.recipe(new int[]{12, 12, 0, 12, 0, 10}, 3, 2); if (o != null) outputs.add(o[0]); }   /* v0.1.223 Highland Industry II */
        for (int[] g : new int[][]{{85, 85, 85, 0, 1272, 0, 171, 171, 171}, {12, 12, 12, 10, 1272, 10, 10, 10, 10}}) { int[] o = MarshintineLarder.recipe(g, 3, 3); if (o != null) outputs.add(o[0]); }
        { int[] o = MarshintineLarder.recipe(new int[]{85, 85, 85, 10, 1272, 10, 10, 85, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.224 the Bore Rig */
        { int[] o = MarshintineLarder.recipe(new int[]{30, 30, 30, 10, 1272, 10}, 2, 3); if (o != null) outputs.add(o[0]); o = MarshintineLarder.recipe(new int[]{10, 0, 10, 10, 85, 10, 0, 10, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.225 belts and chutes */
        { int[] o = MarshintineLarder.recipe(new int[]{0, 10, 0, 10, 1272, 10, 10, 85, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.226 the winnowing fan */
        { int[] o = MarshintineLarder.recipe(new int[]{85, 85, 85, 1283, 1272, 1283, 85, 1273, 85}, 3, 3); if (o != null) outputs.add(o[0]); o = MarshintineLarder.recipe(new int[]{85, 14, 85, 14, 87, 14, 85, 14, 85}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.227 the Delving Frame and the Spoil Vault */
        { int[] o = MarshintineLarder.recipe(new int[]{171, 171, 171, 85, 1272, 85, 171, 171, 171}, 3, 3); if (o != null) outputs.add(o[0]); o = MarshintineLarder.recipe(new int[]{1290, 1290, 1290, 1290}, 2, 2); if (o != null) outputs.add(o[0]); }   /* v0.1.228 the grinder and paving */
        for (int[] pg : new int[][]{{171, 171, 171, 171, 8, 171, 171, 1272, 171}, {10, 10, 10, 10, 0, 10, 10, 1272, 10}, {26, 26, 26, 85, 85, 85, 0, 1272, 0}, {85, 25, 85, 25, 1273, 25, 85, 25, 85}, {1275, 1275, 1275, 85, 1272, 85, 85, 1273, 85}}) { int[] o = MarshintineLarder.recipe(pg, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.229 the power update */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 10, 10, 1137, 1272, 1137, 10, 85, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.230 the bellows */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 85, 10, 10, 1272, 10, 25, 25, 25}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.231 the screw press */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 0, 10, 85, 1272, 85, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.232 the mixing vat */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 10, 10, 85, 1272, 85, 10, 371, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.233 the lift winch */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 10, 10, 25, 1272, 25, 25, 25, 25}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.234 the turntable */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 10, 10, 371, 1272, 371, 25, 25, 25}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.235 the platform stop */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 85, 10, 10, 1284, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.236 the sorting gate */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 10, 10, 85, 14, 85, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.237 the millwright's bench */
        { int[] o = MarshintineLarder.recipe(new int[]{0, MarshintineNewBlocks.MARSHDUST_WIRE, 0, 10, 26, 10, 0, 85, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.238 the chest gauge */
        { int[] o = MarshintineLarder.recipe(new int[]{1272, MarshintineNewBlocks.MARSHDUST_WIRE, 1272}, 1, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.239 the shaft clutch */
        { int[] o = MarshintineLarder.recipe(new int[]{85, 85, 85, 171, 1272, 171, 171, 171, 171}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.240 the rock breaker */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 85, 10, 171, 1272, 171, 171, 171, 171}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.241 the block setter */
        { int[] o = MarshintineLarder.recipe(new int[]{371, 371, 371, 10, 1272, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.242 the gleaner */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 1284, 10, 10, 1284, 10, 10, 1284, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.243 the bucket elevator */
        { int[] o = MarshintineLarder.recipe(new int[]{0, 1284, 0, 1284, 85, 1284, 0, 1284, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.244 the belt crossing */
        { int[] o = MarshintineLarder.recipe(new int[]{MarshintineNewBlocks.MARSHDUST_WIRE, 1284, 85}, 3, 1); if (o != null) outputs.add(o[0]); }   /* v0.1.245 the belt trip */
        { int[] o = MarshintineLarder.recipe(new int[]{85, 1284, MarshintineNewBlocks.MARSHDUST_WIRE}, 1, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.251 the belt gate */
        { int[] o = MarshintineLarder.recipe(new int[]{1284, 85, 1284}, 1, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.252 the belt fork */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 0, 10, 10, 85, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.258 the rain barrel */
        { int[] o = MarshintineLarder.recipe(new int[]{0, 0, 85, 85, 85, 0, 85, 85, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.260 the watering can */
        { int[] o = MarshintineLarder.recipe(new int[]{0, 934, 0, 12, 12, 12, 0, 12, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.261 the scarecrow */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 0, 10, 10, 155, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.263 the nest box */
        { int[] o = MarshintineLarder.recipe(new int[]{85, 85, 85, 10, 1277, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.264 the timber feller */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 12, 10, 10, 76, 10, 10, 1272, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.268 the butter churn */
        { int[] o = MarshintineLarder.recipe(new int[]{1182, 1322, 1182}, 1, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.268 bannocks */
        { int[] o = MarshintineLarder.recipe(new int[]{10, 12, 10, 10, 150, 10, 10, 10, 10}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.269 the cheese press */
        { int[] o = MarshintineLarder.recipe(new int[]{1325, 1198}, 1, 2); if (o != null) outputs.add(o[0]); }   /* v0.1.269 crowdie and oatcakes */
        { int[] o = MarshintineLarder.recipe(new int[]{0, 12, 0, 0, 12, 0, 85, 85, 0}, 3, 3); if (o != null) outputs.add(o[0]); }   /* v0.1.271 the tushkar */
        List<String> noRecipe = new ArrayList<>();
        for (int id = 245; id <= last; id++) {
            var d = MarshintineItemRegistry.get(id);
            if (d != null && d.acquisitionSource != null && d.acquisitionSource.startsWith("Craft:") && !outputs.contains(id)) {
                if (id >= 307 && id <= 312) continue;   // splash vials: any potion + sulfur (computed recipe)
                noRecipe.add(id + ":" + d.key);
            }
        }
        check(noRecipe.isEmpty(), "every item that says \"Craft:\" (245.." + last + ") has a recipe" + (noRecipe.isEmpty() ? "" : ": " + noRecipe));
        System.out.println(fails == 0 ? "ALL GATE AUDIT CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
