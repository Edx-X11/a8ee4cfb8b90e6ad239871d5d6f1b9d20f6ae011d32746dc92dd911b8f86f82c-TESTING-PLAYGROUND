package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.160 Highland Masonry: shapes, carving, the pouch, templates, runes, aiming, faces, collision, saving, the benches. */
public class V01160MasonryTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }

    public static void main(String[] a) throws Exception {
        MarshintineStorage.dimension = 0;
        // ---- items ----
        check("items run to 753 or beyond", MarshintineItemRegistry.LAST_EXTRA >= 753);
        String[] keys = {"shaped_block", "masons_chisel", "fine_point_chisel", "bit_pouch", "masonry_template", "masons_bench", "joiners_bench"};
        boolean reg = true, icons = true;
        for (int i = 0; i < 7; i++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(747 + i);
            reg &= d != null && keys[i].equals(d.key);
            int[] ic = MarshintineMasonryArt.icon16(747 + i); int n = 0; for (int p : ic) if (p != 0) n++;
            icons &= n > 20;
        }
        check("the seven masonry items are registered", reg);
        check("each has its own picture", icons);
        check("benches place as shape-host states", MarshintineItemRegistry.get(752).placeableBlockId == 255 && MarshintineItemRegistry.get(752).placeMeta == MarshintineMasonry.S_MASON_BENCH && MarshintineItemRegistry.get(753).placeMeta == MarshintineMasonry.S_JOINER_BENCH);
        check("benches give themselves back", MarshintineDecor.dropFor(255, 39) == MarshintineMasonry.MASON_BENCH && MarshintineDecor.dropFor(255, 42) == MarshintineMasonry.JOINER_BENCH);
        check("a carved block drops through its own rule", MarshintineDecor.dropFor(255, MarshintineMasonry.S_CARVED) == 0);
        check("the new states don't collide with the natural slabs", !MarshintineNaturalSlabs.isMeta(MarshintineMasonry.S_CARVED) && !MarshintineNaturalSlabs.isMeta(44));

        // ---- recipes ----
        check("mason's chisel", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{85, 12}, 2, 1), new int[]{748, 1}));
        check("fine-point chisel", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{85, 141, 12, 12}, 2, 2), new int[]{749, 1}));
        check("bit pouch", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{184, 140, 184, 184, 184, 184}, 2, 3), new int[]{750, 1}));
        check("templates come two at a time", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{143, 3}, 2, 1), new int[]{751, 2}));
        check("mason's bench", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{25, 25, 25, 3, 85, 3}, 2, 3), new int[]{752, 1}));
        check("joiner's bench", Arrays.equals(MarshintineMasonryArt.recipe(new int[]{10, 10, 10, 4, 85, 4}, 2, 3), new int[]{753, 1}));

        // ---- shapes ----
        check("fifteen shapes, each with a yield", MarshintineMasonry.BASE_SHAPES == 15 && MarshintineMasonry.SHAPE_YIELD.length == MarshintineMasonry.shapes());   /* v0.1.216: framing shapes follow the fifteen */
        MarshintineMasonry.Carve slab = MarshintineMasonry.shaped(3, 0, 0, 0, false);
        check("a slab is half a block", slab.count() == 2048 && slab.at(5, 7, 5) && !slab.at(5, 8, 5));
        MarshintineMasonry.Carve top = MarshintineMasonry.shaped(3, 0, 0, 0, true);
        check("upside down it is the top half", top.count() == 2048 && top.at(5, 15, 5) && !top.at(5, 0, 5));
        MarshintineMasonry.Carve stN = MarshintineMasonry.shaped(3, 0, 2, 0, false), stE = MarshintineMasonry.shaped(3, 0, 2, 1, false);
        check("stairs are three quarters", stN.count() == 3072);
        check("looking north, the stairs rise away from you (to the north)", stN.at(8, 12, 2) && !stN.at(8, 12, 13));
        check("looking east, they rise to the east", stE.at(13, 12, 8) && !stE.at(2, 12, 8));
        boolean allIn = true;
        for (int s = 0; s < MarshintineMasonry.shapes(); s++) for (int f = 0; f < 4; f++) { MarshintineMasonry.Carve c = MarshintineMasonry.shaped(3, 0, s, f, false); allIn &= c.count() > 0 && c.count() < 4096; }
        check("every shape in every facing is part of a block", allIn);
        check("a shape remembers itself", MarshintineMasonry.shapeOf(stE.shape) == 2);
        check("the post is thin, the panel a slice", MarshintineMasonry.shaped(3, 0, 8, 0, false).count() == 16 * 16 && MarshintineMasonry.shaped(3, 0, 7, 0, false).count() == 16 * 16 * 2);

        // ---- shaped items ----
        int tag = MarshintineMasonry.shapedTag(25, 1, 6);
        check("a shaped item keeps its stone, state and shape", MarshintineMasonry.tagMat(tag) == 25 && MarshintineMasonry.tagMeta(tag) == 1 && MarshintineMasonry.tagShape(tag) == 6);
        check("and never reads as an enchantment", !MarshintineEnchants.any(tag) && !MarshintineEnchants.any(MarshintineMasonry.pouchTag(3, 0, 5000)));
        check("its name says what it is", MarshintineMasonry.shapedName(MarshintineMasonry.shapedTag(3, 0, 2)).endsWith("STAIRS"));

        // ---- carving ----
        MarshintineMasonry.Carve full8 = MarshintineMasonry.full(3, 0, 8);
        check("a whole block at an eighth grain", full8.full() && full8.count() == 512 && full8.units() == 4096);
        Object[] r1 = MarshintineMasonry.cut(full8, 3, 7, 3, 0, 0);
        check("one cut, one part", (Integer) r1[1] == 1 && ((MarshintineMasonry.Carve) r1[0]).count() == 511);
        Object[] r2 = MarshintineMasonry.cut(full8, 3, 7, 3, 0, 1);
        check("a small cube takes eight", (Integer) r2[1] == 8);
        Object[] r3 = MarshintineMasonry.cut(full8, 3, 7, 3, 0, 2);
        check("a layer takes the whole face", (Integer) r3[1] == 64);
        MarshintineMasonry.Carve f16 = MarshintineMasonry.fine((MarshintineMasonry.Carve) r1[0]);
        check("an eighth-grain carving goes fine without losing a part", f16.res == 16 && f16.count() == 511 * 8 && f16.units() == ((MarshintineMasonry.Carve) r1[0]).units());
        MarshintineMasonry.Carve back = MarshintineMasonry.add((MarshintineMasonry.Carve) r1[0], 3, 7, 3);
        check("a part can be set back", back != null && back.full());
        check("not twice", MarshintineMasonry.add(full8, 3, 7, 3) == null);
        MarshintineMasonry.Carve last = full8;
        for (int y = 0; y < 8; y++) last = (MarshintineMasonry.Carve) MarshintineMasonry.cut(last == null ? full8 : last, 0, y, 0, 0, 2)[0];
        check("cutting every layer leaves nothing", last == null);

        // ---- templates and runes ----
        MarshintineMasonry.Carve cut = MarshintineMasonry.toTemplate(MarshintineMasonry.full(10, 0, 8), stN);
        check("a template cuts a block to its shape", cut != null && cut.count() == 3072 && cut.mat == 10);
        check("and does nothing to a block already that shape", MarshintineMasonry.toTemplate(cut, stN) == null);
        MarshintineMasonry.Carve rn = MarshintineMasonry.rune(MarshintineMasonry.full(3, 0, 8), 0, 2);
        check("a rune is cut two sixteenths deep", rn != null && rn.res == 16 && rn.count() < 4096 && rn.count() > 4096 - 288);
        boolean runesOk = true;
        for (int i = 0; i < MarshintineMasonry.RUNES.length; i++) for (int d = 0; d < 6; d++) { MarshintineMasonry.Carve q = MarshintineMasonry.rune(MarshintineMasonry.full(3, 0, 16), i, d); runesOk &= q != null && q.count() < 4096; }
        check("eight runes, on every face", runesOk && MarshintineMasonry.RUNES.length == 8);
        boolean shapesOk = true;
        for (String[] g : MarshintineMasonry.RUNES) { shapesOk &= g.length == 12; for (String row : g) shapesOk &= row.length() == 12; }
        check("each rune is drawn on its 12 x 12 grid", shapesOk);
        check("templates: blank, runes, remembered shapes", MarshintineMasonry.runeOf(0) < 0 && MarshintineMasonry.runeOf(3) == 2 && MarshintineMasonry.templateName(1).contains("STANE"));

        // ---- aiming ----
        MarshintineMasonry.Carve hollow = (MarshintineMasonry.Carve) MarshintineMasonry.cut(full8, 7, 4, 4, 4, 0)[0];
        int[] h1 = MarshintineMasonry.aim(full8, 8, 10, 64, 10, 12.0, 64.5625, 10.5625, -1, 0, 0);
        check("a ray from the east meets the east face", h1 != null && h1[0] == 7 && h1[3] == 4);
        int[] h2 = MarshintineMasonry.aim(hollow, 8, 10, 64, 10, 12.0, 64.5625, 10.5625, -1, 0, 0);
        check("through a cut part to the one behind it", h2 != null && h2[0] == 6 && h2[3] == 4);
        check("a ray that misses meets nothing", MarshintineMasonry.aim(full8, 8, 10, 64, 10, 12.0, 70.5, 10.5, -1, 0, 0) == null);
        int[] h3 = MarshintineMasonry.aim(null, 16, 0, 0, 0, 0.5, 2.0, 0.5, 0, -1, 0);
        check("from above onto a whole block: the top face", h3 != null && h3[1] == 15 && h3[3] == 0);

        // ---- faces and collision ----
        int[] ff = MarshintineMasonry.faces(full8);
        check("a whole carving has six merged faces, all on its sides", ff.length == 6 * 7 && ff[6] == 1);
        int[] fs = MarshintineMasonry.faces(slab);
        boolean slabOk = fs.length == 6 * 7;
        for (int i = 0; i < fs.length; i += 7) if (fs[i] == 0) slabOk &= fs[i + 1] == 7 && fs[i + 6] == 0;   // its top is inside the cell
        check("a slab's top is not against the block above", slabOk);
        int[] fh = MarshintineMasonry.faces(hollow);
        check("a cut part shows the faces round it", fh.length > 6 * 7);
        MarshintineMasonry.open(null);
        MarshintineMasonry.put(20, 70, 20, slab);
        List<float[]> bx = MarshintineMasonry.boxes(20, 70, 20);
        check("a slab collides as one half-height box", bx.size() == 1 && Math.abs(bx.get(0)[4] - 0.5f) < 1e-6);
        check("you can stand in the space over a slab", MarshintineDecor.collides(255, MarshintineMasonry.S_CARVED, null, 20, 70, 20, 20.2, 70.6, 20.2, 20.8, 71.5, 20.8) == 0);
        check("but not in the slab", MarshintineDecor.collides(255, MarshintineMasonry.S_CARVED, null, 20, 70, 20, 20.2, 70.2, 20.2, 20.8, 71.5, 20.8) == 1);
        check("aimed points know the cut-away parts", MarshintineMasonry.solidAt(20, 70, 20, 0.5, 0.2, 0.5) && !MarshintineMasonry.solidAt(20, 70, 20, 0.5, 0.8, 0.5));

        // ---- giving back ----
        List<int[]> d1 = MarshintineMasonry.breakDrops(stN);
        check("a bench shape comes back as itself", d1.size() == 1 && d1.get(0)[0] == MarshintineMasonry.SHAPED && MarshintineMasonry.tagShape(d1.get(0)[2]) == 2);
        MarshintineMasonry.Carve half = MarshintineMasonry.toTemplate(MarshintineMasonry.full(3, 0, 8), slab);
        List<int[]> d2 = MarshintineMasonry.breakDrops(half);
        check("a freehand carving comes back as its parts", d2.size() == 1 && d2.get(0)[0] == MarshintineMasonry.BIT_POUCH && MarshintineMasonry.pouchUnits(d2.get(0)[2]) == 2048);

        // ---- the pouch ----
        int pt = MarshintineMasonry.pouchTag(25, 1, 10000);
        check("a pouch keeps its stone and count", MarshintineMasonry.pouchMat(pt) == 25 && MarshintineMasonry.pouchMeta(pt) == 1 && MarshintineMasonry.pouchUnits(pt) == 10000);
        int[] in1 = MarshintineMasonry.intoPouch(0, 3, 0, 512);
        check("an empty pouch takes any stone", in1 != null && MarshintineMasonry.pouchUnits(in1[0]) == 512 && MarshintineMasonry.pouchMat(in1[0]) == 3);
        check("a pouch keeps to its own", MarshintineMasonry.intoPouch(in1[0], 10, 0, 512) == null);
        int[] in2 = MarshintineMasonry.intoPouch(MarshintineMasonry.pouchTag(3, 0, MarshintineMasonry.pouchCap() - 10), 3, 0, 512);
        check("a full pouch takes what fits", in2 != null && in2[1] == 10);

        // ---- what can be worked ----
        check("slate and smooth stone carve", MarshintineMasonry.carvable(3, 0) && MarshintineMasonry.carvable(25, 0));
        check("chests, tables, grass, leaves and water don't", !MarshintineMasonry.carvable(14, 0) && !MarshintineMasonry.carvable(11, 0) && !MarshintineMasonry.carvable(1, 0) && !MarshintineMasonry.carvable(5, 0) && !MarshintineMasonry.carvable(6, 0));
        check("the standing stones take runes", MarshintineMasonry.carvable(255, 0) && MarshintineMasonry.carvable(255, 1) && !MarshintineMasonry.carvable(255, 5));
        check("wood is the joiner's", MarshintineMasonry.woody(10) && MarshintineMasonry.woody(4) && !MarshintineMasonry.woody(3));
        check("the mason's bench takes stone, not wood", MarshintineMasonryBench.materialOf(25, 0) != null && MarshintineMasonryBench.materialOf(10, 0) == null);
        check("the joiner's bench takes wood, not stone", MarshintineMasonryBench.materialOf(10, 1) != null && MarshintineMasonryBench.materialOf(3, 1) == null);

        // ---- saving ----
        Path realm = Files.createTempDirectory("mas160");
        MarshintineMasonry.openRealm(realm);
        MarshintineMasonry.put(5, 64, 5, stN);
        MarshintineMasonry.put(600, 70, -9, rn);
        MarshintineStorage.dimension = 2; MarshintineMasonry.put(5, 64, 5, slab); MarshintineStorage.dimension = 0;
        check("each world's carvings are its own", MarshintineMasonry.get(5, 64, 5).count() == 3072 && MarshintineMasonry.size() == 3);
        check("chunks count their carvings", MarshintineMasonry.inChunk(5, 5) == 1 && MarshintineMasonry.roomAt(5, 5));
        MarshintineMasonry.save();
        long files; try (var st = Files.list(MarshintineRealmLayout.dataDir(realm).resolve("masonry"))) { files = st.filter(f -> f.toString().endsWith(".mas")).count(); }
        boolean noTmp; try (var st = Files.list(MarshintineRealmLayout.dataDir(realm).resolve("masonry"))) { noTmp = st.noneMatch(f -> f.toString().endsWith(".tmp")); }
        check("saved, one file per world region", files == 3 && noTmp);
        int tt = MarshintineMasonry.remember(cut);
        MarshintineMasonry.openRealm(null);
        check("closing forgets", MarshintineMasonry.size() == 0 && MarshintineMasonry.BOOK.isEmpty());
        MarshintineMasonry.openRealm(realm);
        MarshintineMasonry.Carve again = MarshintineMasonry.get(5, 64, 5);
        check("they come back from the save", MarshintineMasonry.size() == 3 && again != null && again.count() == 3072 && MarshintineMasonry.shapeOf(again.shape) == 2);
        check("the far one too", MarshintineMasonry.get(600, 70, -9) != null && MarshintineMasonry.get(600, 70, -9).count() == rn.count());
        MarshintineMasonry.Carve rem = MarshintineMasonry.remembered(tt);
        check("templates remember shapes across a reload", rem != null && rem.count() == cut.count());
        MarshintineMasonry.put(600, 70, -9, null); MarshintineMasonry.save();
        long files2; try (var st = Files.list(MarshintineRealmLayout.dataDir(realm).resolve("masonry"))) { files2 = st.filter(f -> f.toString().endsWith(".mas")).count(); }
        check("a region with nothing left loses its file", files2 == 2);

        // ---- co-op records ----
        int[] rec = MarshintineMasonry.encode(rn);
        check("a fine carving fits a shared record", rec.length < 4096 && MarshintineMasonry.decode(rec).count() == rn.count());
        List<String[]> sent = new ArrayList<>();
        MarshintineMasonry.onChange = (k, v) -> sent.add(new String[]{k, v == null ? "-" : "+"});
        MarshintineMasonry.put(7, 64, 7, slab);
        MarshintineMasonry.applyRemote("8,64,8", MarshintineMasonry.encode(slab));
        check("changes are shared, but not echoed back", sent.size() == 1 && sent.get(0)[0].equals("7,64,7") && MarshintineMasonry.get(8, 64, 8) != null);
        MarshintineMasonry.onChange = null;
        boolean bad = false; try { MarshintineMasonry.decode(new int[]{1, 3, 0, 12, -1}); } catch (IllegalArgumentException e) { bad = true; }
        check("a bad record is refused", bad);
        MarshintineMasonry.openRealm(null);

        System.out.println(fail == 0 ? "ALL " + pass + " MASONRY CHECKS PASSED" : (fail + " FAILED, " + pass + " passed"));
        if (fail > 0) System.exit(1);
    }
}
