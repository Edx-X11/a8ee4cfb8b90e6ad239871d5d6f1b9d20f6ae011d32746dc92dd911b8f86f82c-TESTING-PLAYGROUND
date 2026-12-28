package xyz.etworks.marshintine;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** v0.1.170 The Flattening: 16-bit block ids, names for every block, a palette per realm, and the first flattened blocks. */
public class V01170FlatteningTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws IOException { return Files.readString(Path.of("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("v01170");

        // ---------------- the registry ----------------
        int[] ids = {772, 773, 774, 775, 776, 777};
        boolean reg = MarshintineFlatBlocks.count() >= 6;   // v0.1.171 added Glassworks
        for (int id : ids) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            reg &= MarshintineFlatBlocks.isFlat(id) && d != null && d.block && d.placeableBlockId == id && d.blockDropId == id
                    && d.key.equals(MarshintineFlatBlocks.get(id).key()) && MarshintineFlatBlocks.carrier(id) == 25;
        }
        check("six flattened blocks, each its own item, placing and dropping itself", reg);
        check("the item list reaches 777 and /give knows it", MarshintineItemRegistry.LAST_EXTRA >= 777 && MarshintineItemRegistry.lastId() == MarshintineItemRegistry.LAST_EXTRA);
        check("nothing else counts as flattened", !MarshintineFlatBlocks.isFlat(771) && !MarshintineFlatBlocks.isFlat(25) && !MarshintineFlatBlocks.isFlat(0) && !MarshintineFlatBlocks.isFlat(MarshintineItemRegistry.LAST_EXTRA + 1));
        check("faces come from free extension tiles", Arrays.equals(MarshintineFlatBlocks.tile(772, 0), new int[]{0, 32}) && Arrays.equals(MarshintineFlatBlocks.tile(773, 0), new int[]{1, 32})
                && Arrays.equals(MarshintineFlatBlocks.tile(773, 1), new int[]{2, 32}) && Arrays.equals(MarshintineFlatBlocks.tile(773, 2), new int[]{0, 32}) && MarshintineFlatBlocks.tile(MarshintineItemRegistry.LAST_EXTRA + 1, 0) == null);

        // ---------------- pictures ----------------
        int W = 256; int[] sheet = MarshintineAtlasExt.extendTerrain(new int[W * W], W, W);
        boolean painted = true;
        for (int t = MarshintineFlatBlocks.TILE_FIRST; t <= MarshintineFlatBlocks.TILE_LAST; t++) {
            int[] at = MarshintineAtlasExt.tile(t); int opaque = 0;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((sheet[(at[1] * 16 + y) * W + at[0] * 16 + x] >>> 24) == 255) opaque++;
            painted &= opaque == 256;
        }
        check("every new face is painted, fully opaque", painted);
        Set<String> distinct = new HashSet<>();
        for (int t = MarshintineFlatBlocks.TILE_FIRST; t <= MarshintineFlatBlocks.TILE_LAST; t++) distinct.add(Arrays.toString(MarshintineFlatBlocks.face16(t)));
        check("no two faces share a picture", distinct.size() == MarshintineFlatBlocks.TILE_LAST - MarshintineFlatBlocks.TILE_FIRST + 1);
        boolean icons = true; for (int id : ids) { int[] ic = MarshintineAtlasExt.icon16(id); int n = 0; if (ic != null) for (int p : ic) if (p != 0) n++; icons &= ic != null && n > 120; }
        check("every flattened block has an item picture (a little cube)", icons);

        // ---------------- the chunk's 16-bit layer ----------------
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(0, 0);
        c.set(3, 70, 4, 772);
        check("a flattened id keeps its carrier in the byte and its id beside it", c.get(3, 70, 4) == 25 && c.id(3, 70, 4) == 772 && c.flat(3, 70, 4) == 772);
        check("its neighbours are untouched", c.id(4, 70, 4) == 0 && c.flat(3, 71, 4) == 0);
        c.set(3, 70, 4, (byte) 3);
        check("a legacy block replaces it cleanly", c.id(3, 70, 4) == 3 && c.flat(3, 70, 4) == 0);
        c.set(5, 70, 5, 300);
        check("an id nobody defined still wraps to a byte as before", c.flat(5, 70, 5) == 0 && c.get(5, 70, 5) == (byte) 300);
        c.set(1, 2, 3, 0);
        check("an empty chunk stays empty for air", c.ext == null || c.ext[InfiniteChunkWorld.sectionOf(2)] == null || c.flat(1, 2, 3) == 0);

        InfiniteChunkWorld w = new InfiniteChunkWorld(); w.init(null);
        List<int[]> heard = new ArrayList<>();
        w.changeListener = (x, y, z, id, m) -> heard.add(new int[]{x, y, z, id, m});
        w.setBlockId(10, 90, 10, 774);
        check("the world places a flattened block and reads it back", w.getBlockId(10, 90, 10) == 774 && w.getBlockIdIfLoaded(10, 90, 10) == 774 && w.getFlatIfLoaded(10, 90, 10) == 774
                && (w.getBlock(10, 90, 10) & 0xFF) == 25);
        check("co-op hears the full id once, not the carrier", heard.size() == 1 && heard.get(0)[3] == 774);
        w.setBlock(11, 90, 10, 775);
        check("setBlock with an int id sends a flattened id to the 16-bit layer", w.getBlockId(11, 90, 10) == 775);
        w.setBlock(12, 90, 10, 776, 0);
        check("and so does setBlock with a state", w.getBlockId(12, 90, 10) == 776);

        // ---------------- drops: the real block, once, by any path ----------------
        MarshintineFlatBlocks.clearReplaced();
        w.setBlock(10, 90, 10, 0);
        check("breaking it remembers what stood there", MarshintineFlatBlocks.takeReplaced(10, 90, 10, 25) == 774);
        check("and only once", MarshintineFlatBlocks.takeReplaced(10, 90, 10, 25) == 0);
        w.setBlockId(10, 91, 10, 772); w.setBlock(10, 91, 10, 0);
        w.setBlock(10, 91, 10, (byte) 25);
        w.setBlock(10, 91, 10, 0);
        check("a plain block set there later never drops the old one", MarshintineFlatBlocks.takeReplaced(10, 91, 10, 25) == 0);
        w.setBlockId(10, 92, 10, 772); w.setBlock(10, 92, 10, (byte) 25);
        check("overwriting it with another block is not breaking it (no duplicates)", MarshintineFlatBlocks.takeReplaced(10, 92, 10, 25) == 0);
        w.setBlockId(10, 93, 10, 772); w.setBlock(10, 93, 10, 0);
        check("the carrier must match too", MarshintineFlatBlocks.takeReplaced(10, 93, 10, 3) == 0);
        String gsrc = src("MarshintineGameApp.java");
        check("every drop goes through spawnBlockDrops, which asks first", gsrc.contains("MarshintineFlatBlocks.takeReplaced(x, y, z, id)") && gsrc.contains("drops.add(new ItemDrop(flatWas,"));

        // ---------------- regions keep full ids ----------------
        InfiniteChunkWorld.Chunk rc = new InfiniteChunkWorld.Chunk(2, -3);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) rc.set(x, 64, z, (byte) 3);
        rc.set(1, 64, 1, 772); rc.set(2, 64, 2, 777); rc.set(3, 65, 3, 775); rc.setMeta(5, 64, 5, 7);
        MarshintineRegionStorage.ChunkSnapshot cs = new MarshintineRegionStorage.ChunkSnapshot(rc.cx, rc.cz, MarshintineRegionStorage.copyChunkBlocks(rc), MarshintineRegionStorage.copyChunkMeta(rc));
        cs.ext = MarshintineRegionStorage.copyChunkExt(rc, cs.sections);
        Path reg1 = tmp.resolve("region").resolve("r.0.-1" + MarshintineRegionXlav.EXT);
        MarshintineRegionXlav.write(reg1, List.of(cs));
        List<InfiniteChunkWorld.Chunk> back = MarshintineRegionXlav.parse(reg1);
        InfiniteChunkWorld.Chunk b = back == null ? null : back.get(0);
        check("a region saves and loads flattened ids", b != null && b.id(1, 64, 1) == 772 && b.id(2, 64, 2) == 777 && b.id(3, 65, 3) == 775 && b.get(1, 64, 1) == 25);
        check("legacy blocks and states load exactly as before", b != null && b.id(0, 64, 0) == 3 && b.id(15, 64, 15) == 3 && b.meta(5, 64, 5) == 7 && b.id(3, 64, 3) == 3);
        InfiniteChunkWorld.Chunk plain = new InfiniteChunkWorld.Chunk(0, 0); plain.set(0, 64, 0, (byte) 1);
        MarshintineRegionStorage.ChunkSnapshot ps = new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(plain), null);
        ps.ext = MarshintineRegionStorage.copyChunkExt(plain, ps.sections);
        check("a chunk without flattened blocks saves no extra data", ps.ext == null);

        // ---------------- names ----------------
        check("flattened blocks by name", MarshintineBlockNames.nameOf(772, 0).equals("marshintine:drystane") && Arrays.equals(MarshintineBlockNames.parse("marshintine:granite_setts"), new int[]{774, 0})
                && Arrays.equals(MarshintineBlockNames.parse("Whinstone_Ashlar"), new int[]{775, 0}) && Arrays.equals(MarshintineBlockNames.parse("776"), new int[]{776, 0}));
        check("legacy blocks by name and number", MarshintineBlockNames.nameOf(25, 0).equals("marshintine:smooth_stone") && Arrays.equals(MarshintineBlockNames.parse("smooth_stone"), new int[]{25, 0})
                && Arrays.equals(MarshintineBlockNames.parse("25:1"), new int[]{25, 1}) && Arrays.equals(MarshintineBlockNames.parse("air"), new int[]{0, 0}));
        int barrel = MarshintineDecor.BARREL;
        MarshintineItemRegistry.ItemDef bd = MarshintineItemRegistry.get(barrel);
        int[] bp = MarshintineBlockNames.parse("marshintine:" + bd.key);
        check("a state with its own item goes by that item's name, both ways", bp != null && bp[0] == bd.placeableBlockId && bp[1] == bd.placeMeta
                && MarshintineBlockNames.nameOf(bd.placeableBlockId, bd.placeMeta).equals("marshintine:" + bd.key));
        check("any other state takes brackets", Arrays.equals(MarshintineBlockNames.parse("timber_stairs[129]"), new int[]{53, 129}) && MarshintineBlockNames.nameOf(53, 100).endsWith("[100]"));   /* v0.1.173: 128 and up belong to the roofs, which are blocks of their own now */
        check("names that two blocks share fall back to numbers", MarshintineBlockNames.nameOf(151, 0).equals("marshintine:block_151") && Arrays.equals(MarshintineBlockNames.parse("block_151"), new int[]{151, 0}));
        check("nonsense is refused", MarshintineBlockNames.parse("marshintine:no_such_block") == null && MarshintineBlockNames.parse("9999") == null && MarshintineBlockNames.parse("25[300]") == null && MarshintineBlockNames.parse("") == null);
        boolean round = true;
        for (int id = 1; id < 256; id++) if (MarshintineBlockData.exists(id)) { int[] p = MarshintineBlockNames.parse(MarshintineBlockNames.nameOf(id, 0)); round &= p != null && p[0] == id && p[1] == 0; }
        for (int id : ids) { int[] p = MarshintineBlockNames.parse(MarshintineBlockNames.nameOf(id, 0)); round &= p != null && p[0] == id; }
        check("every block's name reads back as that block", round);

        // ---------------- the palette ----------------
        Path realm = tmp.resolve("realm"); Files.createDirectories(realm.resolve("region"));
        Files.writeString(realm.resolve("world.dat"), "x");
        String first = MarshintineBlockPalette.open(realm);
        Map<Integer, String> saved = MarshintineBlockPalette.read(realm);
        check("an older realm gets a palette and nothing moves", first != null && first.contains("no blocks needed moving") && saved != null && "marshintine:drystane".equals(saved.get(772))
                && "marshintine:smooth_stone".equals(saved.get(25)));
        check("a second opening is quiet", MarshintineBlockPalette.open(realm) == null);
        // a realm saved by a build where Drystane had id 900 and Granite Setts 901
        InfiniteChunkWorld.Chunk oc = new InfiniteChunkWorld.Chunk(0, 0);
        oc.set(0, 64, 0, (byte) 3); oc.setFlat(1, 64, 0, 900, 25); oc.setFlat(2, 64, 0, 901, 25); oc.setFlat(3, 64, 0, 60950, 25);
        MarshintineRegionStorage.ChunkSnapshot os = new MarshintineRegionStorage.ChunkSnapshot(0, 0, MarshintineRegionStorage.copyChunkBlocks(oc), null);
        os.ext = MarshintineRegionStorage.copyChunkExt(oc, os.sections);
        /* v0.1.174: regions are .rbiregionxli in worlds/<name>/regions (the layout upgrade has already run when the palette opens) */
        Path oreg = realm.resolve("worlds/highlands/regions").resolve("r.0.0" + MarshintineRegionXli.EXT);
        MarshintineRegionXli.writeAll(oreg, List.of(os));
        Path dreg = realm.resolve("worlds/veil/regions/r.0.0" + MarshintineRegionXli.EXT);
        MarshintineRegionXli.writeAll(dreg, List.of(os));
        Files.writeString(realm.resolve(MarshintineBlockPalette.FILE), "format 1\n3 marshintine:highland_slate\n900 marshintine:drystane\n901 marshintine:granite_setts\n60950 othermod:mystery\n", StandardCharsets.UTF_8);
        Map<Integer, Integer> plan = MarshintineBlockPalette.plan(MarshintineBlockPalette.read(realm));
        check("the plan moves renumbered blocks and keeps unknown ones", plan.equals(Map.of(900, 772, 901, 774)));
        String note = MarshintineBlockPalette.open(realm);
        check("opening it converts every region", note != null && note.contains("moved 2 block id(s) in 2 region file(s)"));
        InfiniteChunkWorld.Chunk cv = MarshintineRegionXli.parse(oreg).get(0), cd = MarshintineRegionXli.parse(dreg).get(0);
        check("the blocks now carry their new ids, in every dimension", cv.id(1, 64, 0) == 772 && cv.id(2, 64, 0) == 774 && cd.id(1, 64, 0) == 772 && cd.id(2, 64, 0) == 774);
        check("an unknown block from elsewhere is kept as it was", cv.id(3, 64, 0) == 60950 && cv.get(3, 64, 0) == 25 && cv.id(0, 64, 0) == 3);
        Path backups = realm.resolve("backups");
        Path bdir = Files.isDirectory(backups) ? Files.list(backups).filter(p -> p.getFileName().toString().startsWith("pre_palette_")).findFirst().orElse(null) : null;
        check("the old regions were backed up first, untouched", bdir != null && Files.exists(bdir.resolve("worlds/highlands/regions/r.0.0" + MarshintineRegionXli.EXT)) && Files.exists(bdir.resolve("worlds/veil/regions/r.0.0" + MarshintineRegionXli.EXT))
                && MarshintineRegionXli.parse(bdir.resolve("worlds/highlands/regions/r.0.0" + MarshintineRegionXli.EXT)).get(0).id(1, 64, 0) == 900 && Files.exists(bdir.resolve(MarshintineBlockPalette.FILE)));
        check("the palette is up to date afterwards", MarshintineBlockPalette.plan(MarshintineBlockPalette.read(realm)).isEmpty() && MarshintineBlockPalette.remapped(900) == 900);
        check("backups are never converted again", MarshintineBlockPalette.regions(realm).stream().noneMatch(p -> realm.relativize(p).toString().replace('\\', '/').startsWith("backups/")));
        check("realms open the palette before their land", src("MarshintineWorldLifecycle.java").contains("MarshintineBlockPalette.open(dir)"));

        // ---------------- commands ----------------
        InfiniteChunkWorld cw = new InfiniteChunkWorld(); cw.init(null);
        String r1 = MarshintineBlockCommands.run("setblock", new String[]{"~", "~1", "~-2", "marshintine:mossy_drystane"}, cw, 5.7, 80.2, 5.1);
        check("/setblock takes names and ~", r1.contains("MOSSY_DRYSTANE") && cw.getBlockId(5, 81, 3) == 777);
        String r2 = MarshintineBlockCommands.run("fill", new String[]{"0", "100", "0", "3", "101", "3", "granite_setts"}, cw, 0, 0, 0);
        check("/fill fills a box", r2.startsWith("FILLED 32 ") && cw.getBlockId(3, 101, 3) == 774 && cw.getBlockId(0, 100, 0) == 774);
        cw.setBlock(1, 100, 1, (byte) 3);
        String r3 = MarshintineBlockCommands.run("fill", new String[]{"0", "100", "0", "3", "101", "3", "sandstone_ashlar", "replace", "granite_setts"}, cw, 0, 0, 0);
        check("/fill replace changes only what it names", r3.startsWith("FILLED 31 ") && cw.getBlockId(1, 100, 1) == 3 && cw.getBlockId(2, 100, 2) == 776);
        check("/fill refuses huge boxes", MarshintineBlockCommands.run("fill", new String[]{"0", "0", "0", "100", "100", "100", "air"}, cw, 0, 0, 0).startsWith("TOO MANY"));
        check("/blockat names what stands there", MarshintineBlockCommands.run("blockat", new String[]{"2", "100", "2"}, cw, 0, 0, 0).contains("SANDSTONE_ASHLAR (776)"));
        check("bad names and numbers are explained", MarshintineBlockCommands.run("setblock", new String[]{"0", "70", "0", "nope"}, cw, 0, 0, 0).startsWith("NO BLOCK")
                && MarshintineBlockCommands.run("setblock", new String[]{"x", "70", "0", "25"}, cw, 0, 0, 0).startsWith("COORDINATES"));
        check("they are cheats in Single Life", MarshintineSingleLife.CHEATS.contains("setblock") && MarshintineSingleLife.CHEATS.contains("fill"));

        // ---------------- co-op and LAN ----------------
        check("co-op protocol 3 (ids are shorts; 4 since v0.1.175)", MarshintineCoop.VERSION >= 3);
        InfiniteChunkWorld.Chunk nc = new InfiniteChunkWorld.Chunk(4, 4);
        nc.set(0, 64, 0, (byte) 1); nc.set(1, 64, 0, 776); nc.setMeta(0, 64, 0, 2);
        byte[] msg = MarshintineCoop.chunkMsg(nc);
        DataInputStream di = new DataInputStream(new ByteArrayInputStream(msg));
        InfiniteChunkWorld.Chunk got = MarshintineCoop.readChunk(di);
        check("a chunk sent to a guest keeps its flattened blocks", got.id(1, 64, 0) == 776 && got.id(0, 64, 0) == 1 && got.meta(0, 64, 0) == 2);
        DataInputStream bm = new DataInputStream(new ByteArrayInputStream(MarshintineCoop.blockMsg(1, 2, 3, 777, 5)));
        check("a block change carries the full id", bm.readInt() == 1 && bm.readInt() == 2 && bm.readInt() == 3 && bm.readUnsignedShort() == 777 && bm.readUnsignedByte() == 5);
        check("LAN sends flattened blocks in their own packet", src("LanMultiplayer.java").contains("dos.writeByte(4)") && src("LanMultiplayer.java").contains("type == 4"));

        // ---------------- crafting ----------------
        int[][] grids = {{3, 98, 0, 98, 3, 0, 0, 0, 0}, {772, 772, 772, 0, 0, 0, 0, 0, 0}, {350, 350, 0, 350, 350, 0, 0, 0, 0}, {349, 3, 0, 3, 349, 0, 0, 0, 0},
                {229, 229, 0, 229, 229, 0, 0, 0, 0}, {772, 94, 0, 0, 0, 0, 0, 0, 0}};
        int[][] want = {{772, 4}, {773, 3}, {774, 4}, {775, 4}, {776, 4}, {777, 1}};
        boolean crafts = true;
        for (int i = 0; i < grids.length; i++) { int[] r = BetaMenuSystem.probeRecipe(grids[i]); crafts &= r != null && r[0] == want[i][0] && r[1] == want[i][1]; }
        check("each flattened block has its recipe", crafts);

        // ---------------- drawing, placing, picking ----------------
        InfiniteChunkWorld mw = new InfiniteChunkWorld(); mw.init(null);
        mw.getBlock(0, 64, 0);
        mw.setBlockId(4, 120, 4, 775);
        InfiniteChunkWorld.Chunk mc = mw.chunks.get(InfiniteChunkWorld.key(0, 0));
        MarshintineMeshBuilder.Snapshot snap = MarshintineMeshBuilder.captureSnapshot(mw, mc, 1L, 0, 0, 0, 0, 0.5f);
        check("the mesher sees the flattened id", snap.ext != null && snap.extLocal(4, 120, 4) == 775 && snap.extLocal(5, 120, 4) == 0);
        MarshintineMeshBuilder.MeshData md = MarshintineMeshBuilder.build(snap, 1);
        check("and draws it", md.opaqueVertices > 0);
        String mesh = src("MarshintineMeshBuilder.java");
        check("its faces are its own", mesh.contains("MarshintineFlatBlocks.tile(flatId"));
        check("it places as a plain block, never through the byte-id checks", src("MarshintineInputHandler.java").contains("if (MarshintineFlatBlocks.isFlat(id)) return true;") && (gsrc.contains("if (MarshintineFlatBlocks.isFlat(block)) return false;") || gsrc.contains("if (fs != MarshintineFlatBlocks.SHAPE_DOOR && fs != MarshintineFlatBlocks.SHAPE_TRAPDOOR) return false;") || gsrc.contains("if (fs != MarshintineFlatBlocks.SHAPE_DOOR && fs != MarshintineFlatBlocks.SHAPE_TRAPDOOR && !MarshintineSmokeworks.isWorkshop(block)")));   /* v0.1.178 workshops turn to you (v0.1.180 and pottery) */
        check("middle click picks it", src("MarshintineInputHandler.java").contains("getFlatIfLoaded(app.targetBlock[0]"));
        check("pistons move it whole", src("MarshintineMechanisms.java").contains("getBlockIdIfLoaded(sx, sy, sz)"));
        check("it sounds like its carrier and never waterlogs", !MarshintineWaterlogging.isWaterloggable(772) && (src("SoundEngine.java").contains("MarshintineFlatBlocks.carrier(blockId)") || src("SoundEngine.java").contains("MarshintineFlatBlocks.soundAs(blockId)")));

        // ---------------- fix: blocks beside clear glass kept their faces ----------------
        int[] verts = new int[3];
        for (int v = 0; v < 3; v++) {
            InfiniteChunkWorld gw = new InfiniteChunkWorld(); gw.init(null); gw.getBlock(0, 64, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 100; y < 140; y++) gw.setBlock(x, y, z, (byte) 0);
            gw.setBlock(4, 120, 4, (byte) 3);
            if (v == 1) gw.setBlock(5, 120, 4, (byte) 26);
            if (v == 2) gw.setBlock(5, 120, 4, (byte) 3);
            InfiniteChunkWorld.Chunk gc = gw.chunks.get(InfiniteChunkWorld.key(0, 0));
            verts[v] = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(gw, gc, 1L, 0, 0, 0, 0, 0.5f), 1).opaqueVertices;
        }
        check("a block beside clear glass keeps the face you see through the glass", verts[1] > verts[2] + 4 && mesh.contains("if (n == CLEAR_GLASS) return s != CLEAR_GLASS"));

        // ---------------- fix: blocks beside leaves keep their faces (leaves have holes) ----------------
        int[] lv = new int[2];
        for (int v = 0; v < 2; v++) {
            InfiniteChunkWorld lw = new InfiniteChunkWorld(); lw.init(null); lw.getBlock(0, 64, 0);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 100; y < 140; y++) lw.setBlock(x, y, z, (byte) 0);
            lw.setBlock(4, 120, 4, (byte) 3); lw.setBlock(4, 121, 4, (byte) (v == 0 ? 5 : 3));
            InfiniteChunkWorld.Chunk lc = lw.chunks.get(InfiniteChunkWorld.key(0, 0));
            lv[v] = MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(lw, lc, 1L, 0, 0, 0, 0, 0.5f), 1).opaqueVertices;
        }
        check("the top of a block under leaves is still drawn (seen through the leaves' gaps)", lv[0] > lv[1] && mesh.contains("if (n == LEAVES || n == (byte) 97) return s != n || !OptifineVisualEngine.smartLeaves;"));

        System.out.println("== V01170FlatteningTest: " + (fail == 0 ? "ALL " + pass + " CHECKS PASSED" : fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
