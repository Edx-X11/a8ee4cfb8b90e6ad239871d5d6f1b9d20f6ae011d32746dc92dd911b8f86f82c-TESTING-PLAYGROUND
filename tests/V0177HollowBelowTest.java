package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;

/** v0.1.77: the Underhangs below the Hollow, gloamite tools, lumen moss and light carried in the hand. */
public class V0177HollowBelowTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        // ---- items ----
        check(MarshintineItemRegistry.LAST_EXTRA >= 488, "item ids run to " + MarshintineItemRegistry.LAST_EXTRA);
        String[] tools = {"PICKAXE", "AXE", "SHOVEL", "HOE", "SWORD"};
        boolean ok = true;
        for (int i = 0; i < 5; i++) { var d = MarshintineItemRegistry.get(483 + i); ok &= d != null && d.key.equals("gloamite_" + tools[i].toLowerCase()) && d.isTool() && tools[i].equals(d.toolClass) && d.toolTier == 5; }
        check(ok, "the five gloamite tools are 483..487, tier 5");
        var vp = MarshintineItemRegistry.get(MarshintineHollowRuins.VOIDSILVER_PICKAXE); var gp = MarshintineItemRegistry.get(483);
        check(gp.miningEfficiency > vp.miningEfficiency && gp.durability < vp.durability, "quicker than voidsilver, not as long-lived (" + gp.miningEfficiency + " vs " + vp.miningEfficiency + ")");
        var moss = MarshintineItemRegistry.get(488);
        check(moss != null && "lumen_moss".equals(moss.key) && moss.placeableBlockId == MarshintineStates114.STONE_HOST, "lumen moss is a block you can place");
        java.util.Set<Integer> looks = new java.util.HashSet<>(); boolean icons = true;
        for (int i = 483; i <= 488; i++) { int[] ic = MarshintineAtlasExt2.icon16(i); icons &= ic != null; if (ic != null) looks.add(java.util.Arrays.hashCode(ic)); }
        check(icons && looks.size() == 6, "every new item has its own icon");
        var mbr = BetaMenuSystem.class.getDeclaredMethod("matchBetaRecipe", int[].class); mbr.setAccessible(true);
        int G = 413, S = 12;
        int[][] grids = {{G, G, G, 0, S, 0, 0, S, 0}, {G, G, 0, G, S, 0, 0, S, 0}, {0, G, G, 0, S, G, 0, S, 0}, {0, G, 0, 0, S, 0, 0, S, 0}, {G, G, 0, 0, S, 0, 0, S, 0}, {0, G, 0, 0, G, 0, 0, S, 0}};
        int[] want = {483, 484, 484, 485, 486, 487};
        boolean rec = true;
        for (int i = 0; i < grids.length; i++) { int[] o = (int[]) mbr.invoke(null, (Object) grids[i]); rec &= o != null && o[0] == want[i]; }
        check(rec, "gloamite tools craft in the grid in the classic shapes");
        String recipes = Files.readString(Path.of("data/marshintine_recipes.rbis"));
        check(recipes.contains("\"marshintine:gloamite_sword\", count: 1"), "and are in the recipe book");

        // ---- light in hand ----
        int[] torch = MarshintineHollowBelow.heldLight(13), lantern = MarshintineHollowBelow.heldLight(82), tool = MarshintineHollowBelow.heldLight(483),
                nero = MarshintineHollowBelow.heldLight(MarshintineNeroStone.NEROSTONE), jack = MarshintineHollowBelow.heldLight(MarshintinePumpkins.JACK_O_LANTERN);
        check(torch != null && lantern != null && tool != null && nero != null && jack != null, "torches, lanterns, gloamite tools, NeroStone and jack o'lanterns light the way");
        check(MarshintineHollowBelow.heldLight(2) == null && MarshintineHollowBelow.heldLight(0) == null && MarshintineHollowBelow.heldLight(15) == null, "dirt, an empty hand and a wooden pickaxe give no light");
        check(nero[0] >= torch[0] && torch[0] >= tool[0] && tool[1] > 0 && tool[1] <= 100, "NeroStone shines widest, a gloamite tool softly");
        String app = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineGameApp.java"));
        check(app.contains("MarshintineHollowBelow.heldLight(menu.invIds[selectedSlot] & 0xFFFF)") && app.contains("spectator ? null"), "the held light follows the player (not a spectator)");

        // ---- lumen moss ----
        check(MarshintineHollowBelow.lightAs(MarshintineHollowBelow.S_LUMEN_MOSS) == MarshintineHollowBiomes.GLOOMCAP_LIGHT_AS && MarshintineHollowBelow.lightAs(0) == 0, "lumen moss glows like the gloomcaps");
        String mesh = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineMeshBuilder.java"));
        check(mesh.contains("MarshintineHollowBelow.lightAs("), "the mesher lights it");
        check(MarshintineStates114.dropFor(25, MarshintineHollowBelow.S_LUMEN_MOSS) == 488 && MarshintineStates114.cubeTile(25, MarshintineHollowBelow.S_LUMEN_MOSS, 0) != null, "it drops itself and has its own face (tile 153)");

        // ---- the Underhangs ----
        check(MarshintineWorld114.GEN_VERSION >= MarshintineHollowBelow.GEN_VERSION && MarshintineHollowBelow.GEN_VERSION == 148, "generation version " + MarshintineWorld114.GEN_VERSION);
        var s = MarshintineWorldgenSettings.defaults(); s.genVersion = 148; MarshintineTerrainGen.active = s;
        int hangs = 0, rings = 0; MarshintineHollowBelow.Hang ring = null;
        for (int gx = -6; gx <= 6; gx++) for (int gz = -6; gz <= 6; gz++) {
            var h = MarshintineHollowBelow.of(seed, gx, gz);
            if (h == null) continue;
            hangs++;
            if (h.top() > MarshintineHollowBelow.TOP_HIGH || h.top() < MarshintineHollowBelow.TOP_LOW || h.top() - h.keel() - 8 < MarshintineOldKeeps.HOLLOW_FLOOR) check(false, "an Underhang out of its band: " + h);
            if (h.ring()) { rings++; if (ring == null) ring = h; }
        }
        check(hangs > 50 && hangs < 120, "about half the cells hold an Underhang (" + hangs + " of 169)");
        check(rings > 5 && rings < hangs / 2, "some carry a stone ring (" + rings + ")");
        int lumen = 0, stone = 0, mould = 0, chests = 0, bricks = 0, lowest = 0;
        for (int cx = Math.floorDiv(ring.x() - 24, 16); cx <= Math.floorDiv(ring.x() + 24, 16); cx++)
            for (int cz = Math.floorDiv(ring.z() - 24, 16); cz <= Math.floorDiv(ring.z() + 24, 16); cz++) {
                var c = new InfiniteChunkWorld.Chunk(cx, cz);
                MarshintineHollowBelow.apply(c, seed);
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = ring.top() - ring.keel() - 10; y <= ring.top() + 8; y++) {
                    int b = c.get(x, y, z) & 0xFF, m = c.meta(x, y, z);
                    if (b == 25 && m == MarshintineHollowBelow.S_LUMEN_MOSS) { lumen++; lowest = Math.min(lowest, y); }
                    if (b == 25 && m == MarshintineOldKeeps.S_HOLLOWSTONE) stone++;
                    if (b == 25 && m == MarshintineHollowBiomes.S_MOULD) mould++;
                    if (b == 25 && m == MarshintineHollowRuins.S_BRICK) bricks++;
                    if (b == 14) chests++;
                }
            }
        check(stone > 2000 && mould > 300, "a hollowstone keel under a mould crown (" + stone + " stone, " + mould + " mould)");
        check(lumen > 400, "its underside furred with lumen moss (" + lumen + ")");
        check(chests == 1 && bricks >= 18, "six standing stones round a reliquary chest (" + bricks + " bricks)");
        var old = MarshintineWorldgenSettings.defaults(); old.genVersion = 147; MarshintineTerrainGen.active = old;
        var oc = new InfiniteChunkWorld.Chunk(Math.floorDiv(ring.x(), 16), Math.floorDiv(ring.z(), 16));
        MarshintineHollowBelow.apply(oc, seed);
        int oldAny = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = -320; y <= -130; y++) if (oc.get(x, y, z) != 0) oldAny++;
        check(oldAny == 0, "older realms' Hollow is unchanged");
        MarshintineTerrainGen.active = s;
        String hb = Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/MarshintineHollowBiomes.java"));
        check(hb.contains("MarshintineHollowBelow.apply(c, seed);"), "the Hollow builds them with its chunks");

        // ---- the reliquary ----
        String chestsRbis = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        int at = chestsRbis.indexOf("marshintine:hollow_reliquary");
        String table = at < 0 ? "" : chestsRbis.substring(at, chestsRbis.indexOf("])", at));
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("item: \"marshintine:([a-z_]+)\"").matcher(table);
        java.util.Set<String> reg = new java.util.HashSet<>();
        for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var d = MarshintineItemRegistry.get(id); if (d != null) reg.add(d.key); }
        boolean keysOk = at > 0; int entries = 0; while (km.find()) { entries++; if (!reg.contains(km.group(1))) { keysOk = false; System.out.println("  unknown " + km.group(1)); } }
        check(keysOk && entries >= 8, "the reliquary has its own loot (" + entries + " entries, all real items)");
        check("hollow".equals(MarshintineBooks.familyOf("marshintine:hollow_reliquary")), "and the Hollow's books");

        System.out.println(fails == 0 ? "ALL V0177 CHECKS PASSED (" + n + ")" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
