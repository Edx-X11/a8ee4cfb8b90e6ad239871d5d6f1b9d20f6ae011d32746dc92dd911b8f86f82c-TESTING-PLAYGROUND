package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** v0.1.172 Glassworks II: copper families that weather, copper glass, doors and trapdoors, more bars, shapes of flattened blocks. */
public class V01172GlassworksTwoTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws IOException { return Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static int mesh(int[][] blocks, boolean translucent) {
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getBlock(0, 64, 0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 100; y < 140; y++) w.setBlock(x, y, z, (byte) 0);
        for (int[] b : blocks) { if (b[3] > 255) w.setBlockId(b[0], b[1], b[2], b[3]); else w.setBlock(b[0], b[1], b[2], (byte) b[3]); if (b.length > 4) w.setMeta(b[0], b[1], b[2], b[4]); }
        InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, c, 1L, 0, 0, 0, 0, 0.5f), 1);
        return translucent ? md.translucentVertices : md.opaqueVertices;
    }

    public static void main(String[] a) throws Exception {
        // ---------------- the blocks ----------------
        check("57 new blocks, ids 853..909", MarshintineGlassworks2.FIRST == 853 && MarshintineGlassworks2.LAST == 909 && MarshintineItemRegistry.LAST_EXTRA == 909 && MarshintineFlatBlocks.count() == 6 + 75 + 57);
        boolean all = true;
        for (int id = 853; id <= 909; id++) { var d = MarshintineFlatBlocks.get(id); var it = MarshintineItemRegistry.get(id); all &= d != null && it != null && it.block && it.placeableBlockId == id && it.key.equals(d.key()); }
        check("each is its own item", all);
        var door = MarshintineFlatBlocks.get(885); var trap = MarshintineFlatBlocks.get(893); var gdoor = MarshintineFlatBlocks.get(905); var idoor = MarshintineFlatBlocks.get(907);
        check("doors stand on the slate door, trapdoors on the trapdoor", door.carrier() == 242 && door.shape() == MarshintineFlatBlocks.SHAPE_DOOR && trap.carrier() == 243 && trap.shape() == MarshintineFlatBlocks.SHAPE_TRAPDOOR);
        check("copper and timber glass open by hand; iron-framed glass only by a signal", door.handOpen() && trap.handOpen() && gdoor.handOpen() && !idoor.handOpen() && !MarshintineFlatBlocks.get(909).handOpen());
        check("glass doors are see-through, the copper door isn't; a timber glass door digs with an axe",
                gdoor.translucent() && !door.translucent() && gdoor.mineAs() == 33 && MarshintineItemRegistry.get(905).miningRequirement.equals("AXE"));
        check("names", MarshintineFlatBlocks.get(853).name().equals("BLOCK OF COPPER") && MarshintineFlatBlocks.get(864).name().equals("VERDIGRIS CUT COPPER")
                && MarshintineFlatBlocks.get(876).name().equals("WAXED VERDIGRIS COPPER GLASS") && MarshintineFlatBlocks.get(904).name().equals("RUSTED IRON BARS"));

        // ---------------- weathering ----------------
        boolean chains = true;
        for (int f : MarshintineGlassworks2.FAMILIES) {
            chains &= MarshintineGlassworks.nextStage(f) == f + 1 && MarshintineGlassworks.nextStage(f + 3) == 0 && MarshintineGlassworks.nextStage(f + 4) == 0
                    && MarshintineGlassworks.waxedOf(f + 2) == f + 6 && MarshintineGlassworks.unwaxedOf(f + 6) == f + 2 && MarshintineGlassworks.scrapedOf(f + 2) == f + 1 && MarshintineGlassworks.scrapedOf(f) == 0;
        }
        check("all six copper families weather, wax and scrape", chains && MarshintineGlassworks.nextStage(845) == 846);
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getBlock(0, 64, 0);
        w.setBlockId(3, 120, 3, 885); w.setMeta(3, 120, 3, 1 << 2);
        w.setBlockId(3, 121, 3, 885); w.setMeta(3, 121, 3, (1 << 2) | MarshintineBlockStates.DOOR_TOP);
        w.setBlockId(5, 120, 3, 893); w.setMeta(5, 120, 3, 2 | MarshintineBlockStates.TRAP_OPEN);
        w.setBlockId(7, 120, 3, 853);
        int n = MarshintineGlassworks.weather(w, 0, 0, 1.0, new Random(3));
        check("a door weathers as one, keeping how it hangs", w.getBlockId(3, 120, 3) == 886 && w.getBlockId(3, 121, 3) == 886 && w.getMeta(3, 120, 3) == (1 << 2) && w.getMeta(3, 121, 3) == ((1 << 2) | MarshintineBlockStates.DOOR_TOP));
        check("an open trapdoor stays open as it weathers; blocks weather too", w.getBlockId(5, 120, 3) == 894 && w.getMeta(5, 120, 3) == (2 | MarshintineBlockStates.TRAP_OPEN) && w.getBlockId(7, 120, 3) == 854 && n == 3);
        check("Beeswax and the axe work on any copper", Arrays.equals(MarshintineGlassworks.useResult(886, 655, false), new int[]{890, 1}) && Arrays.equals(MarshintineGlassworks.useResult(890, 18, true), new int[]{886, 2})
                && Arrays.equals(MarshintineGlassworks.useResult(871, 18, true), new int[]{870, 2}));

        // ---------------- crafting ----------------
        int c = 472, gl = 26, pl = 10, co = 85;
        int[][] grids = {{c, c, 0, c, c, 0, 0, 0, 0}, {853, 0, 0, 0, 0, 0, 0, 0, 0}, {855, 855, 0, 855, 855, 0, 0, 0, 0}, {gl, gl, gl, gl, c, gl, gl, gl, gl}, {870, 870, 870, 870, 870, 870, 0, 0, 0},
                {c, c, 0, c, c, 0, c, c, 0}, {853, 853, 0, 0, 0, 0, 0, 0, 0}, {gl, gl, 0, pl, pl, 0, pl, pl, 0}, {781, 781, 0, pl, pl, 0, pl, pl, 0}, {gl, gl, 0, co, co, 0, co, co, 0},
                {pl, gl, pl, pl, gl, pl, 0, 0, 0}, {co, gl, co, co, gl, co, 0, 0, 0}, {87, 87, 87, 87, 87, 87, 0, 0, 0}, {517, 517, 517, 517, 517, 517, 0, 0, 0}, {412, 412, 412, 412, 412, 412, 0, 0, 0},
                {844, 35, 0, 0, 0, 0, 0, 0, 0}, {887, 655, 0, 0, 0, 0, 0, 0, 0}};
        int[][] want = {{853, 1}, {472, 4}, {863, 4}, {869, 8}, {878, 16}, {885, 3}, {893, 2}, {905, 3}, {906, 3}, {907, 3}, {908, 2}, {909, 2}, {901, 16}, {902, 16}, {903, 16}, {904, 1}, {891, 1}};
        StringBuilder bad = new StringBuilder(); boolean ok = true;
        for (int i = 0; i < grids.length; i++) { int[] r = BetaMenuSystem.probeRecipe(grids[i]); boolean g = r != null && r[0] == want[i][0] && r[1] == want[i][1]; if (!g) bad.append(i).append(':').append(r == null ? "null" : r[0] + "x" + r[1]).append(' '); ok &= g; }
        check("every new block has its recipe " + bad, ok);
        check("chests hold more copper coins now", Files.readString(Path.of("data/RBI_loot_tables/chests.rbis")).contains("count: [2, 8] },   // v0.1.172 more copper for building"));

        // ---------------- pictures ----------------
        Set<String> faces = new HashSet<>(); boolean filled = true;
        for (int t = MarshintineGlassworks2.T_BLOCK; t <= MarshintineGlassworks2.TILE_LAST; t++) { int[] f = MarshintineGlassworks2.face16(t); faces.add(Arrays.toString(f)); int k = 0; for (int p : f) if (p != 0) k++; filled &= k > 60; }
        check("36 faces, all different and drawn", faces.size() == 36 && filled && MarshintineGlassworks2.TILE_LAST < 512);
        check("copper glass and glass doors go to the see-through pass; copper plate doesn't",
                MarshintineFlatBlocks.translucentTile(299 & 15, 16 + (299 >> 4)) && MarshintineFlatBlocks.translucentTile(319 & 15, 16 + (319 >> 4)) && !MarshintineFlatBlocks.translucentTile(291 & 15, 16 + (291 >> 4)));
        boolean icons = true; for (int id = 853; id <= 909; id++) { int[] ic = MarshintineAtlasExt2.icon16(id); int k = 0; if (ic != null) for (int p : ic) if (p != 0) k++; icons &= ic != null && k > 40; }
        Set<String> iconSet = new HashSet<>(); for (int id = 853; id <= 909; id++) iconSet.add(Arrays.toString(MarshintineAtlasExt2.icon16(id)));
        check("every new item has its own picture", icons && iconSet.size() == 57);

        // ---------------- shapes of flattened blocks at the Mason's Bench ----------------
        check("the Mason's Bench takes flattened cubes (glass, copper, stone), not doors, and not at the Joiner's",
                Arrays.equals(MarshintineMasonryBench.materialOf(778, 0), new int[]{778, 0}) && Arrays.equals(MarshintineMasonryBench.materialOf(861, 0), new int[]{861, 0})
                && Arrays.equals(MarshintineMasonryBench.materialOf(772, 0), new int[]{772, 0}) && MarshintineMasonryBench.materialOf(885, 0) == null && MarshintineMasonryBench.materialOf(800, 0) == null && MarshintineMasonryBench.materialOf(778, 1) == null);
        int tag = MarshintineMasonry.shapedTag(778, 0, 2), old = MarshintineMasonry.shapedTag(25, 3, 2);
        check("a shaped item remembers a flattened material; old tags read as before", MarshintineMasonry.tagMat(tag) == 778 && MarshintineMasonry.tagMeta(tag) == 0 && MarshintineMasonry.tagShape(tag) == 2
                && MarshintineMasonry.tagMat(old) == 25 && MarshintineMasonry.tagMeta(old) == 3 && MarshintineMasonry.tagShape(old) == 2 && MarshintineMasonry.shapedName(tag).equals("RIPPLED GLASS STAIRS"));
        MarshintineMasonry.Carve cv = MarshintineMasonry.shaped(869, 0, 0, 0, false);
        MarshintineMasonry.Carve back = MarshintineMasonry.decode(MarshintineMasonry.encode(cv));
        check("a carved flattened block keeps its material through saving", cv.mat == 869 && back.mat == 869 && Arrays.equals(MarshintineMasonry.faceTile(869, 0, 0), MarshintineFlatBlocks.tile(869, 0)));
        check("broken, it comes back as its shape", MarshintineMasonry.breakDrops(cv).size() == 1 && MarshintineMasonry.tagMat(MarshintineMasonry.breakDrops(cv).get(0)[2]) == 869);
        MarshintineMasonry.put(9, 120, 9, MarshintineMasonry.shaped(778, 0, 2, 0, false));
        check("and digs like what it's made of", MarshintineMasonryPlay.mineAs(9, 120, 9) == 26);
        int tStairs = mesh(new int[][]{{9, 120, 9, MarshintineMasonry.HOST, MarshintineMasonry.S_CARVED}}, true);
        MarshintineMasonry.put(9, 120, 9, null);
        check("glass stairs draw see-through (" + tStairs + ")", tStairs > 0);
        check("chisels leave flattened blocks alone", src("MarshintineMasonryPlay.java").contains("static boolean flatHere(MarshintineGameApp app, int[] t)"));

        // ---------------- doors and trapdoors in the world ----------------
        int cd = mesh(new int[][]{{4, 120, 4, 885, 0}, {4, 121, 4, 885, MarshintineBlockStates.DOOR_TOP}}, false), gd = mesh(new int[][]{{4, 120, 4, 905, 0}, {4, 121, 4, 905, MarshintineBlockStates.DOOR_TOP}}, true);
        int base = mesh(new int[][]{}, false), td = mesh(new int[][]{{4, 120, 4, 893, 0}}, false);
        check("copper doors and trapdoors draw solid, glass doors see-through", cd > base && td > base && gd > 0);
        String g = src("MarshintineGameApp.java");
        check("doors and trapdoors place like their carrier and keep their own id", g.contains("flatPlace = block; block = MarshintineFlatBlocks.carrier(block);") && g.contains("chunkWorld.setBlock(bx, by + 1, bz, flatPlace != 0 ? flatPlace : block, meta | MarshintineBlockStates.DOOR_TOP);"));
        check("a click opens both halves of a hand-opened door; iron-framed ones refuse", g.contains("ONLY MOVES WITH A MARSHDUST SIGNAL\"); return true; }") && g.contains("chunkWorld.setMeta(x, py, z, chunkWorld.getMeta(x, py, z) ^ MarshintineBlockStates.DOOR_OPEN);"));

        System.out.println("== V01172GlassworksTwoTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
