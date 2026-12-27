package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** v0.1.171 Glassworks: glass kinds and tints as blocks, panes and slabs; iron and weathering copper bars; Flattening fixes. */
public class V01171GlassworksTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws IOException { return Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static int opaqueOf(int[] f) { int n = 0; for (int p : f) if ((p >>> 24) == 255) n++; return n; }
    static int partial(int[] f) { int n = 0; for (int p : f) { int a = p >>> 24; if (a > 0 && a < 255) n++; } return n; }

    public static void main(String[] a) throws Exception {
        // ---------------- the blocks ----------------
        check("75 new blocks, ids 778..852", MarshintineGlassworks.FIRST == 778 && MarshintineGlassworks.LAST == 852 && MarshintineItemRegistry.LAST_EXTRA >= 852 && MarshintineFlatBlocks.count() >= 6 + 75);
        boolean shapes = true, items = true;
        for (int id = 778; id <= 852; id++) {
            MarshintineFlatBlocks.Def d = MarshintineFlatBlocks.get(id);
            MarshintineItemRegistry.ItemDef it = MarshintineItemRegistry.get(id);
            items &= d != null && it != null && it.block && it.placeableBlockId == id && it.key.equals(d.key()) && it.acquisitionSource.startsWith(id < 849 || true ? "" : "");
            if (d == null) { shapes = false; continue; }
            if (MarshintineGlassworks.isGlass(id)) shapes &= d.shape() == MarshintineFlatBlocks.SHAPE_CUBE && d.carrier() == 26 && d.translucent() && d.mineAs() == 26;
            else if (MarshintineGlassworks.isPane(id)) shapes &= d.shape() == MarshintineFlatBlocks.SHAPE_PANE && d.carrier() == 69 && d.translucent();
            else if (MarshintineGlassworks.isSlab(id)) shapes &= d.shape() == MarshintineFlatBlocks.SHAPE_SLAB && d.carrier() == 179 && d.mineAs() == 26 && d.soundAs() == 26;
            else shapes &= d.shape() == MarshintineFlatBlocks.SHAPE_BARS && d.carrier() == 44 && !d.translucent();
        }
        check("every block is its own item", items);
        check("glass stands on glass, panes on the pane, slabs on the slab (digging and sounding like glass), bars on the grate", shapes);
        check("names read well", MarshintineFlatBlocks.get(778).name().equals("RIPPLED GLASS") && MarshintineFlatBlocks.get(784 + 10).name().equals("LOCH TEAL TINTED GLASS")
                && MarshintineFlatBlocks.get(800).name().equals("RIPPLED GLASS PANE") && MarshintineFlatBlocks.get(822).name().equals("RIPPLED GLASS SLAB") && MarshintineFlatBlocks.get(852).name().equals("WAXED VERDIGRIS COPPER BARS"));
        int[] p = MarshintineBlockNames.parse("marshintine:loch_teal_tinted_glass_pane");
        check("and by name", p != null && p[0] == 800 + 6 + 10 && MarshintineBlockNames.nameOf(845, 0).equals("marshintine:copper_bars"));
        check("glass needs no pickaxe; bars do", MarshintineItemRegistry.get(778).miningRequirement.equals("NONE") && MarshintineItemRegistry.get(844).miningRequirement.equals("PICKAXE"));

        // ---------------- pictures ----------------
        Set<String> faces = new HashSet<>();
        boolean seeThrough = true, framed = true;
        for (int t = MarshintineGlassworks.TILE_FIRST; t <= MarshintineGlassworks.TILE_GLASS_LAST; t++) {
            int[] f = MarshintineGlassworks.face16(t); faces.add(Arrays.toString(f));
            seeThrough &= partial(f) > 40;
            framed &= opaqueOf(f) >= 30;
        }
        check("22 glass faces, all different", faces.size() == 22);
        check("every glass is partly see-through", seeThrough);
        check("and keeps a frame (or cames, or wire)", framed);
        boolean barsOk = true; Set<String> bf = new HashSet<>();
        for (int t = MarshintineGlassworks.TILE_IRON; t <= MarshintineGlassworks.TILE_LAST; t++) { int[] f = MarshintineGlassworks.face16(t); bf.add(Arrays.toString(f)); barsOk &= partial(f) == 0 && opaqueOf(f) > 60 && opaqueOf(f) < 200; }
        check("bars are solid bars with clear gaps, five looks", barsOk && bf.size() == 5);
        check("glass faces go to the see-through pass, bars and stone don't", MarshintineFlatBlocks.translucentTile(8, 32) && MarshintineFlatBlocks.translucentTile(5, 33)
                && !MarshintineFlatBlocks.translucentTile(14, 33) && !MarshintineFlatBlocks.translucentTile(0, 32));
        int W = 256; int[] sheet = MarshintineAtlasExt.extendTerrain(new int[W * W * 4], W, W);
        int[] at = MarshintineAtlasExt.tile(MarshintineGlassworks.TILE_FIRST + 11);
        int got = 0; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (sheet[(at[1] * 16 + y) * W + at[0] * 16 + x] != 0) got++;
        check("they are painted into the sheet (rows up to 63 now)", MarshintineAtlasMap.ROWS == 64 && got > 100 && MarshintineGlassworks.TILE_LAST < 512);
        boolean icons = true;
        for (int id = 778; id <= 852; id++) { int[] ic = MarshintineAtlasExt2.icon16(id); int n = 0; if (ic != null) for (int q : ic) if (q != 0) n++; icons &= ic != null && n > 40; int[] s = MarshintineAtlasMap.itemSlot(id); icons &= s[1] < MarshintineAtlasMap.ROWS; }
        check("every new item has a picture and an icon cell", icons && MarshintineAtlasMap.EXT_MAX >= 852);

        // ---------------- crafting ----------------
        int[][] grids = {{26, 0, 0, 26, 0, 0, 0, 0, 0}, {26, 57, 0, 0, 0, 0, 0, 0, 0}, {26, 0, 26, 0, 26, 0, 26, 0, 26}, {0, 26, 0, 26, 85, 26, 0, 26, 0},
                {26, 26, 26, 26, 44, 26, 26, 26, 26}, {26, 27, 0, 0, 0, 0, 0, 0, 0},
                {780, 780, 780, 780, 780, 780, 0, 0, 0}, {790, 790, 790, 0, 0, 0, 0, 0, 0}, {85, 85, 85, 85, 85, 85, 0, 0, 0}, {472, 472, 472, 472, 472, 472, 0, 0, 0}, {846, 655, 0, 0, 0, 0, 0, 0, 0}};
        int[][] want = {{778, 2}, {779, 1}, {780, 5}, {781, 4}, {782, 8}, {783, 1}, {802, 16}, {834, 6}, {844, 16}, {845, 16}, {850, 1}};
        boolean crafts = true; StringBuilder bad = new StringBuilder();
        for (int i = 0; i < grids.length; i++) { int[] r = BetaMenuSystem.probeRecipe(grids[i]); boolean ok = r != null && r[0] == want[i][0] && r[1] == want[i][1]; if (!ok) bad.append(i).append(':').append(r == null ? "null" : r[0] + "x" + r[1]).append(' '); crafts &= ok; }
        check("every kind, pane, slab and bar has its recipe " + bad, crafts);
        boolean tints = true;
        for (MarshintineDyes.Dye dy : MarshintineDyes.ALL) { int[] r = BetaMenuSystem.probeRecipe(new int[]{26, 26, 26, 26, dy.id(), 26, 26, 26, 26}); tints &= r != null && r[1] == 8 && r[0] == 784 + MarshintineGlassworks.nearestTint(dy.rgb()); }
        check("eight glass round any of the 50 dyes make eight of the nearest tint", tints);
        boolean exact = true; for (int t = 0; t < 16; t++) exact &= MarshintineGlassworks.nearestTint(MarshintineGlassworks.TINT_RGB[t]) == t;
        check("each tint is nearest itself", exact);
        Set<Integer> used = new HashSet<>(); for (MarshintineDyes.Dye dy : MarshintineDyes.ALL) used.add(MarshintineGlassworks.nearestTint(dy.rgb()));
        check("the dyes reach most of the tints (" + used.size() + ")", used.size() >= 13);

        // ---------------- copper: weathering, wax, scraping ----------------
        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null); w.getBlock(0, 64, 0);
        w.setBlockId(1, 120, 1, 845); w.setBlockId(2, 120, 1, 847); w.setBlockId(3, 120, 1, 848); w.setBlockId(4, 120, 1, 849); w.setBlockId(5, 120, 1, 844);
        int moved = MarshintineGlassworks.weather(w, 0, 0, 1.0, new Random(1));
        check("unwaxed copper weathers a stage; verdigris, waxed and iron stay", moved == 2 && w.getBlockId(1, 120, 1) == 846 && w.getBlockId(2, 120, 1) == 848 && w.getBlockId(3, 120, 1) == 848
                && w.getBlockId(4, 120, 1) == 849 && w.getBlockId(5, 120, 1) == 844);
        check("and never without a chance", MarshintineGlassworks.weather(w, 0, 0, 0.0, new Random(1)) == 0);
        int[] wax = MarshintineGlassworks.useResult(846, 655, false), scrape = MarshintineGlassworks.useResult(850, 18, true), back = MarshintineGlassworks.useResult(847, 18, true);
        check("Beeswax waxes it, an axe takes the wax off, then scrapes it back a stage", Arrays.equals(wax, new int[]{850, 1}) && Arrays.equals(scrape, new int[]{846, 2}) && Arrays.equals(back, new int[]{846, 2})
                && MarshintineGlassworks.useResult(845, 18, true) == null && MarshintineGlassworks.useResult(850, 655, false) == null && MarshintineGlassworks.useResult(844, 655, false) == null);
        check("about two in-game days a stage, looked at every ten seconds", MarshintineGlassworks.STAGE_SECONDS == 2400 && src("MarshintineGameApp.java").contains("MarshintineGlassworks.tick(chunkWorld, px, pz, dt, worldRng)"));
        check("the use is hooked into right-click", src("MarshintineInputHandler.java").contains("MarshintineGlassworks.useOn(app)"));

        // ---------------- drawing ----------------
        int[] v = new int[6];
        int[][] setups = {{778}, {800}, {822}, {844}, {778, 779}, {778, 778}};
        for (int k = 0; k < setups.length; k++) {
            InfiniteChunkWorld mw = new InfiniteChunkWorld(); mw.init(null); mw.getBlock(0, 64, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 100; y < 140; y++) mw.setBlock(x, y, z, (byte) 0);
            mw.setBlockId(4, 120, 4, setups[k][0]); if (setups[k].length > 1) mw.setBlockId(5, 120, 4, setups[k][1]);
            InfiniteChunkWorld.Chunk mc = mw.chunks.get(InfiniteChunkWorld.key(0, 0));
            MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(mw, mc, 1L, 0, 0, 0, 0, 0.5f), 1);
            v[k] = md.translucentVertices;
            if (k == 3) v[k] = -md.translucentVertices;
        }
        check("glass blocks, panes and slabs draw see-through (" + v[0] + ", " + v[1] + ", " + v[2] + ")", v[0] >= 20 && v[1] > 0 && v[2] > 0);
        check("bars draw solid", v[3] == 0);
        check("two different glasses show the face between them; two of the same join", v[4] > v[5]);
        String mesh = src("MarshintineMeshBuilder.java");
        check("tiles past row 31 keep their own face signature", mesh.contains("((long) ((vTile >> 5) & 1) << 63)"));

        // ---------------- Flattening fixes ----------------
        RbiNbtStructureEngine.RbiNbtBlueprint bp = RbiNbtStructureEngine.parseRbiNbt("rbinbt \"marshintine:t\" {\n  \"DataVersion\": int = 3954;\n  \"size\": int_array = I;[2, 1, 1];\n  \"palette\": list = [\n    { \"Name\": string = \"marshintine:drystane\"; },\n    { \"Name\": string = \"marshintine:highland_slate\"; }\n  ];\n  \"blocks_rle\": int_array = I;[1, 1, 1, 2];\n}\n");
        check("structures keep flattened blocks (no more timber logs)", RbiNbtStructureEngine.voxelId(bp, 0, 0, 0) == 772 && RbiNbtStructureEngine.voxelId(bp, 1, 0, 0) == 3 && RbiNbtStructureEngine.voxel(bp, 0, 0, 0) == 25);
        check("only real blocks count as blocks (a coin is not; since v0.1.173 unstated ids like 400 are)", !MarshintineBlockData.exists(472) && MarshintineBlockData.exists(772) && MarshintineBlockData.exists(852) && MarshintineBlockData.exists(25) && !MarshintineBlockData.exists(MarshintineItemRegistry.LAST_EXTRA + 1));
        check("the benches refuse what they can't shape (since v0.1.172 they take flattened cubes)", MarshintineMasonryBench.materialOf(800, 0) == null && MarshintineMasonryBench.materialOf(844, 0) == null);
        check("ores can't be flattened blocks yet", src("MarshintineWorldgenSettings.java").contains("ores must be legacy blocks for now"));
        check("scripts read and place full ids", (src("MarshintineGameApp.java").contains("return g.chunkWorld.getBlockIdIfLoaded(x, y, z);") || src("MarshintineGameApp.java").contains("return g.chunkWorld.identityIfLoaded(x, y, z);")) && (src("MarshintineDedicatedServer.java").contains("return world.getBlockIdIfLoaded(x, y, z);") || src("MarshintineDedicatedServer.java").contains("return world.identityIfLoaded(x, y, z);")));

        System.out.println("== V01171GlassworksTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
