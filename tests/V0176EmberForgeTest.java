package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.76: the Ember Forges in the Ember Abyss, ember garnets and the garnet tools. */
public class V0176EmberForgeTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static int[] count(long seed, int cx, int cz, int y0, int y1, int... want) {
        int[] c = new int[want.length / 2];
        for (int si = InfiniteChunkWorld.sectionOf(y0); si <= InfiniteChunkWorld.sectionOf(y1); si++) {
            byte[] out = new byte[4096]; byte[] meta = MarshintineDeepStrata.generate(seed, cx, cz, si, out);
            for (int i = 0; i < 4096; i++) {
                int b = out[i] & 0xFF, m = meta == null ? 0 : meta[i] & 0xFF;
                for (int k = 0; k < c.length; k++) if (b == want[k * 2] && (want[k * 2 + 1] < 0 || m == want[k * 2 + 1])) c[k]++;
            }
        }
        return c;
    }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        // ---- items ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 482, "item ids run to " + MarshintineItemRegistry.LAST_EXTRA);
        String[] keys = {"ember_garnet", "garnet_pickaxe", "garnet_axe", "garnet_shovel", "garnet_hoe", "garnet_sword", "ember_brick"};
        boolean ok = true;
        for (int i = 0; i < keys.length; i++) { var d = MarshintineItemRegistry.get(476 + i); ok &= d != null && keys[i].equals(d.key); }
        check(ok, "items 476..482: ember garnet, the five garnet tools, ember brick");
        String[] classes = {"PICKAXE", "AXE", "SHOVEL", "HOE", "SWORD"};
        boolean tools = true;
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(477 + i); tools &= d.isTool() && classes[i].equals(d.toolClass) && d.toolTier == 5 && d.durability >= 2000 && d.maxStack == 1; }
        check(tools, "the garnet tools are tier 5, long-lived, one to a slot");
        check(MarshintineTools121.harvestLevel(MarshintineEmberForge.GARNET_PICKAXE) == 5, "a garnet pickaxe harvests like corundum");
        check(MarshintineItemRegistry.get(481).attackDamage >= 8f, "the garnet sword hits hard (" + MarshintineItemRegistry.get(481).attackDamage + ")");
        java.util.Set<Integer> looks = new java.util.HashSet<>(); boolean icons = true;
        for (int i = 476; i <= 482; i++) { int[] ic = MarshintineAtlasExt2.icon16(i); icons &= ic != null; if (ic != null) looks.add(java.util.Arrays.hashCode(ic)); }
        check(icons && looks.size() == 7, "every new item has its own icon");

        // ---- recipes ----
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int G = 476, S = 12, B = MarshintineStates114.BASALT;
        int[][] grids = {{G, G, G, 0, S, 0, 0, S, 0}, {G, G, 0, G, S, 0, 0, S, 0}, {0, G, 0, 0, S, 0, 0, S, 0}, {G, G, 0, 0, S, 0, 0, S, 0}, {0, G, 0, 0, G, 0, 0, S, 0}, {0, B, 0, B, G, B, 0, B, 0}};
        int[] want = {477, 478, 479, 480, 481, 482};
        boolean rec = true;
        for (int i = 0; i < grids.length; i++) { int[] o = (int[]) mbr.invoke(null, (Object) grids[i]); rec &= o != null && o[0] == want[i]; }
        check(rec, "the garnet tools and ember brick craft in their classic shapes");
        // the fix: every material's axe, hoe, shovel and sword craft in the grid too (they used to need the recipe book)
        String[] pre = {"wooden_", "stone_", "iron_", "gold_", "rose_crystal_", "voidsilver_", "garnet_"};
        int[] mats = {10, 3, 85, 87, 7, 412, 476};
        String[] tl = {"pickaxe", "axe", "axe", "shovel", "hoe", "hoe", "sword"};
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (int k = 0; k < mats.length; k++) {
            int mm = mats[k];
            int[][] g = {{mm, mm, mm, 0, S, 0, 0, S, 0}, {mm, mm, 0, mm, S, 0, 0, S, 0}, {0, mm, mm, 0, S, mm, 0, S, 0}, {0, mm, 0, 0, S, 0, 0, S, 0},
                    {mm, mm, 0, 0, S, 0, 0, S, 0}, {0, 0, mm, 0, 0, S, 0, 0, S}, {mm, 0, 0, mm, 0, 0, S, 0, 0}};
            g[5] = new int[]{0, mm, mm, 0, S, 0, 0, S, 0};
            for (int i = 0; i < g.length; i++) {
                int[] o = (int[]) mbr.invoke(null, (Object) g[i]);
                var d = o == null || o[0] == 0 ? null : MarshintineItemRegistry.get(o[0]);
                if (d == null || !d.key.equals(pre[k] + tl[i])) missing.add(pre[k] + tl[i] + "#" + i);
            }
        }
        check(missing.isEmpty(), "every tool of every material crafts in the grid, either way round" + (missing.isEmpty() ? "" : ": " + missing));
        int[] sw = (int[]) mbr.invoke(null, (Object) new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0});
        check(sw != null && sw[0] == 0, "an empty grid makes nothing");
        String recipes = Files.readString(Path.of("data/marshintine_recipes.rbis"));
        check(recipes.contains("\"marshintine:garnet_pickaxe\", count: 1") && recipes.contains("\"marshintine:ember_brick\", count: 4"), "the recipe book lists them");

        // ---- hot tools ----
        int in = -1, outId = -1;
        for (var e : MarshintineSmeltingEngine.RECIPES.entrySet()) if (e.getValue().outputId > 0 && e.getKey() != e.getValue().outputId) { in = e.getKey(); outId = e.getValue().outputId; break; }
        check(in > 0 && MarshintineEmberForge.smelted(MarshintineEmberForge.GARNET_PICKAXE, in) == outId, "a garnet pickaxe smelts what it digs (" + in + " -> " + outId + ")");
        check(MarshintineEmberForge.smelted(MarshintineEmberForge.GARNET_SHOVEL, in) == outId && MarshintineEmberForge.smelted(MarshintineEmberForge.GARNET_AXE, in) == outId, "so do the shovel and axe");
        check(MarshintineEmberForge.smelted(MarshintineEmberForge.GARNET_HOE, in) == in && MarshintineEmberForge.smelted(17, in) == in && MarshintineEmberForge.smelted(-1, in) == in, "other tools leave drops as they are");
        check(MarshintineEmberForge.smelted(MarshintineEmberForge.GARNET_PICKAXE, 3) == (MarshintineSmeltingEngine.RECIPES.containsKey(3) ? MarshintineSmeltingEngine.RECIPES.get(3).outputId : 3), "anything without a smelt comes out unchanged");

        // ---- blocks ----
        check(MarshintineTools121.requiredTier(25, MarshintineEmberForge.S_GARNET_ORE) == 4 && MarshintineTools121.canHarvest(17, 25, MarshintineEmberForge.S_GARNET_ORE)
                && !MarshintineTools121.canHarvest(0, 25, MarshintineEmberForge.S_GARNET_ORE), "garnet ore needs a rose crystal pickaxe");
        check(MarshintineStates114.dropFor(25, MarshintineEmberForge.S_GARNET_ORE) == 476 && MarshintineStates114.dropFor(25, MarshintineEmberForge.S_EMBER_BRICK) == 482, "the ore drops a garnet, the brick itself");
        int[] ore = MarshintineStates114.cubeTile(25, MarshintineEmberForge.S_GARNET_ORE, 2), brick = MarshintineStates114.cubeTile(25, MarshintineEmberForge.S_EMBER_BRICK, 0);
        check(ore != null && brick != null && !java.util.Arrays.equals(ore, brick) && MarshintineEmberForge.T_EMBER_BRICK == 152, "their faces are tiles 151 and 152");

        // ---- the deep ----
        check(MarshintineWorld114.GEN_VERSION >= MarshintineEmberForge.GEN_VERSION && MarshintineEmberForge.GEN_VERSION == 147, "generation version " + MarshintineWorld114.GEN_VERSION);
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 147; MarshintineTerrainGen.active = s;
        int[] deep = count(seed, 40, 40, -2200, -1420, 25, MarshintineEmberForge.S_GARNET_ORE);
        int[] mid = count(seed, 40, 40, -1380, -720, 25, MarshintineEmberForge.S_GARNET_ORE);
        check(deep[0] > 20 && mid[0] == 0, "ember garnets grow only in the Ember Abyss (" + deep[0] + " in one column, none above)");
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 146; MarshintineTerrainGen.active = old;
        int[] oldDeep = count(seed, 40, 40, -2200, -1420, 25, MarshintineEmberForge.S_GARNET_ORE);
        check(oldDeep[0] == 0 && !MarshintineEmberForge.on(), "older realms' deep is unchanged");
        MarshintineTerrainGen.active = s;

        int found = 0; MarshintineEmberForge.Forge f = null;
        for (int gx = -4; gx <= 4; gx++) for (int gz = -4; gz <= 4; gz++) {
            var g = MarshintineEmberForge.of(seed, gx, gz);
            if (g == null) continue;
            found++;
            if (g.y() < -1640 || g.y() > -1500) check(false, "a forge out of the Ember Abyss at " + g);
            if (f == null || Math.hypot(g.x(), g.z()) < Math.hypot(f.x(), f.z())) f = g;
        }
        check(found > 40 && found < 70, "two cells in three hold a forge (" + found + " of 81)");
        check(java.util.Objects.equals(MarshintineEmberForge.of(seed, 2, -3), MarshintineEmberForge.of(seed, 2, -3)) && java.util.Objects.equals(MarshintineEmberForge.of(seed, -1, 4), MarshintineEmberForge.of(seed, -1, 4)), "forges stand in the same place every time");
        int bricks = 0, magma = 0, chests = 0, lanterns = 0, airInHall = 0;
        for (int cx = Math.floorDiv(f.x() - 40, 16); cx <= Math.floorDiv(f.x() + 40, 16); cx++)
            for (int cz = Math.floorDiv(f.z() - 40, 16); cz <= Math.floorDiv(f.z() + 40, 16); cz++) {
                int[] c = count(seed, cx, cz, f.y() - 12, f.y() + 24, 25, MarshintineEmberForge.S_EMBER_BRICK, 39, -1, 14, -1, 82, -1);
                bricks += c[0]; magma += c[1]; chests += c[2]; lanterns += c[3];
            }
        check(bricks > 5000, "a hall, pedestal and bridges of ember brick (" + bricks + ")");
        check(chests == 4, "four chests in the hall (" + chests + ")");
        check(lanterns >= 40, "lit: lanterns on posts, walls and parapets (" + lanterns + ")");
        check(magma > 10000, "over a lake of lava (" + magma + " blocks of magma)");
        // spot checks through the middle
        byte[] o = new byte[4096]; byte[] m = MarshintineDeepStrata.generate(seed, Math.floorDiv(f.x(), 16), Math.floorDiv(f.z(), 16), InfiniteChunkWorld.sectionOf(f.y()), o);
        int idx = ((f.y() - InfiniteChunkWorld.sectionBaseY(InfiniteChunkWorld.sectionOf(f.y()))) << 8) | (Math.floorMod(f.x(), 16) << 4) | Math.floorMod(f.z(), 16);
        check((o[idx] & 0xFF) == 39, "a magma hearth in the middle of the floor");
        check(MarshintineEmberForge.hall(0, 0, 0, 0, 0, 2) == 0 && MarshintineEmberForge.hall(9, 0, 9, 0, 9, 2) == 0 && MarshintineEmberForge.hall(9, 5, 9, 5, 9, 2) == 25, "doors open in the walls");
        check(MarshintineEmberForge.hall(10, 4, 10, 4, 10, 3) == 25 && MarshintineEmberForge.hall(10, 3, 10, 3, 10, 3) == -2 && MarshintineEmberForge.hall(9, 1, 9, 1, 9, 11) == 25, "buttresses and crenellations outside");
        MarshintineTerrainGen.active = old;
        int oldBricks = count(seed, Math.floorDiv(f.x(), 16), Math.floorDiv(f.z(), 16), f.y() - 12, f.y() + 24, 25, MarshintineEmberForge.S_EMBER_BRICK)[0];
        check(oldBricks == 0, "and have no forge");
        var off = MarshintineWorldgenSettings.defaults(); off.genVersion = 147; off.structures = false; MarshintineTerrainGen.active = off;
        int offBricks = count(seed, Math.floorDiv(f.x(), 16), Math.floorDiv(f.z(), 16), f.y() - 12, f.y() + 24, 25, MarshintineEmberForge.S_EMBER_BRICK)[0];
        check(offBricks == 0, "STRUCTURES: OFF leaves the deep bare");
        MarshintineTerrainGen.active = s;

        // ---- loot and lore ----
        String chests2 = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        int at = chests2.indexOf("marshintine:ember_forge_chest");
        check(at > 0, "the forge chests have their own loot table");
        String table = chests2.substring(at, chests2.indexOf("])", at));
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("item: \"marshintine:([a-z_]+)\"").matcher(table);
        java.util.Set<String> reg = new java.util.HashSet<>();
        for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var d = MarshintineItemRegistry.get(id); if (d != null) reg.add(d.key); }
        boolean keysOk = true; int entries = 0; while (km.find()) { entries++; if (!reg.contains(km.group(1))) { keysOk = false; System.out.println("  unknown " + km.group(1)); } }
        check(keysOk && entries >= 10, "every item in it exists (" + entries + " entries)");
        check("keepers".equals(MarshintineBooks.familyOf("marshintine:ember_forge_chest")), "its books are the Keepers' books");
        int fb = -1;
        for (int i = 1; i <= MarshintineBooks.journalCount(); i++) if (MarshintineBooks.prewritten(i).title.equals("The Forge-Book")) fb = i;
        check(fb > 0 && "keepers".equals(MarshintineBooks.FAMILY[fb - 1]) && MarshintineBooks.FAMILY.length == MarshintineBooks.journalCount(), "the Forge-Book is among them");

        // ---- the game hooks ----
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("dropId = MarshintineEmberForge.smelted(digTool, st[0])"), "digging with a hot tool drops smelted items");
        check(app.contains("if (held == MarshintineEmberForge.GARNET_SWORD) m.smoulder = MarshintineEmberForge.SMOULDER_SECONDS;") && app.contains("if (m.smoulder > 0f)"), "the garnet sword leaves its mark smouldering");

        System.out.println(fails == 0 ? "ALL V0176 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
