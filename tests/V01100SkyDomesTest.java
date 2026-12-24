package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** v0.1.100 Domes in the Sky: rings of biospheres with a Sky Outpost lab at the heart of each. */
public class V01100SkyDomesTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static void main(String[] a) throws Exception {
        long seed = 20261220L;
        MarshintineWorldgenSettings st = MarshintineWorldgenSettings.defaults(); MarshintineTerrainGen.active = st;
        check(MarshintineWorld114.GEN_VERSION >= 155, "new realms generate at version 155 (biosphere rings)");

        int cells = 0, rings = 0; boolean sizes = true, apart = true, heights = true;
        for (int cx = -20; cx < 20; cx++) for (int cz = -20; cz < 20; cz++) {
            cells++;
            MarshintineSkyDomes.Ring r = MarshintineSkyDomes.ring(seed, cx, cz);
            if (r == null) continue;
            rings++;
            if (r.domes().size() < 3 || r.domes().size() > 5) sizes = false;
            if (r.y() < 250 || r.y() > MarshintineSky.TOP - 40) heights = false;
            for (MarshintineHollowSpheres.Sphere s : r.domes()) if (Math.hypot(s.x() - r.x(), s.z() - r.z()) < s.r() + MarshintineSkyDomes.LAB + 3) apart = false;
            for (int i = 0; i < r.domes().size(); i++) for (int j = i + 1; j < r.domes().size(); j++) {
                MarshintineHollowSpheres.Sphere p = r.domes().get(i), q = r.domes().get(j);
                if (Math.hypot(p.x() - q.x(), p.z() - q.z()) < p.r() + q.r() - 4) apart = false;
            }
        }
        System.out.println("  rings: " + rings + " of " + cells + " cells");
        check(rings > cells / 4 && rings < cells / 2, "about two cells in five hold a ring");
        check(sizes, "each of three to five domes");
        check(heights, "floating between Y 260 and 600");
        check(apart, "the domes stand clear of the outpost and of each other");

        MarshintineSkyDomes.Ring r = MarshintineSkyDomes.ringsNear(seed, -1200, -1200, 1200, 1200).get(0);
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(Math.floorDiv(r.x(), 16), Math.floorDiv(r.z(), 16));
        MarshintineSky.generate(c, seed);
        int lx = Math.floorMod(r.x(), 16), lz = Math.floorMod(r.z(), 16);
        check((c.get(lx, r.y(), lz) & 0xFF) == HOST && c.meta(lx, r.y(), lz) == MarshintineSky.S_SKY_BRICK, "the outpost has a Sky Brick floor");
        check((c.get(lx, r.y() + MarshintineSkyDomes.LAB_H, lz) & 0xFF) == HOST, "and a roof");
        int[] ch = MarshintineSkyDomes.chestAt(r);
        InfiniteChunkWorld.Chunk cc = new InfiniteChunkWorld.Chunk(Math.floorDiv(ch[0], 16), Math.floorDiv(ch[2], 16));
        MarshintineSky.generate(cc, seed);
        check((cc.get(Math.floorMod(ch[0], 16), ch[1], Math.floorMod(ch[2], 16)) & 0xFF) == 14, "a chest stands inside");
        check(MarshintineSkyDomes.LOOT.equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(ch[0] + "," + ch[1] + "," + ch[2])), "with the outpost's loot");
        List<int[]> ob = MarshintineSkyDomes.outpost(r);
        Map<String, int[]> last = new HashMap<>();
        for (int[] b : ob) last.put(b[0] + "," + b[1] + "," + b[2], b);
        int shelves = 0; boolean scope = false;
        for (int[] b : last.values()) { if (b[3] == MarshintineGameApp.BOOKSHELF) shelves++; if (b[3] == MarshintineGameApp.IRON_ROD) scope = true; }
        check(shelves >= 6 && scope, "bookshelves inside, a telescope on the roof");
        boolean doors = true;
        for (MarshintineHollowSpheres.Sphere d : r.domes()) {
            double ux = d.x() - r.x(), uz = d.z() - r.z(), l = Math.max(Math.abs(ux), Math.abs(uz));
            int wx = (int) Math.round(ux / l * MarshintineSkyDomes.LAB), wz = (int) Math.round(uz / l * MarshintineSkyDomes.LAB);
            int[] b = last.get((r.x() + wx) + "," + (r.y() + 1) + "," + (r.z() + wz));
            if (b != null && b[3] != 0 && !(Math.abs(wx) == MarshintineSkyDomes.LAB && Math.abs(wz) == MarshintineSkyDomes.LAB)) doors = false;
        }
        check(doors, "a doorway wherever a bridge comes in");
        // a dome's glass and a bridge's planks somewhere in the ring
        MarshintineHollowSpheres.Sphere d0 = r.domes().get(0);
        InfiniteChunkWorld.Chunk dc = new InfiniteChunkWorld.Chunk(Math.floorDiv(d0.x(), 16), Math.floorDiv(d0.z(), 16));
        MarshintineSky.generate(dc, seed);
        int glass = 0; for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = d0.y() - d0.r() - 2; y <= d0.y() + d0.r() + 2; y++) if ((dc.get(x, y, z) & 0xFF) == MarshintineGameApp.CLEAR_GLASS) glass++;
        check(glass > 20, "the domes are glass (" + glass + ")");
        int planks = 0;
        for (int k = 0; k < r.domes().size(); k++) {
            MarshintineHollowSpheres.Sphere d = r.domes().get(k);
            int mx = (d.x() + r.x()) / 2, mz = (d.z() + r.z()) / 2;
            InfiniteChunkWorld.Chunk bc = new InfiniteChunkWorld.Chunk(Math.floorDiv(mx, 16), Math.floorDiv(mz, 16));
            MarshintineSky.generate(bc, seed);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = r.y() - 12; y <= r.y() + 12; y++) if ((bc.get(x, y, z) & 0xFF) == MarshintineGameApp.PLANKS) planks++;
        }
        check(planks > 10, "rope bridges lead in to the outpost (" + planks + ")");
        MarshintineWorldgenSettings old = MarshintineWorldgenSettings.defaults(); old.genVersion = 154; MarshintineTerrainGen.active = old;
        InfiniteChunkWorld.Chunk o = new InfiniteChunkWorld.Chunk(Math.floorDiv(r.x(), 16), Math.floorDiv(r.z(), 16));
        MarshintineSky.generate(o, seed);
        check(!((o.get(lx, r.y(), lz) & 0xFF) == HOST && o.meta(lx, r.y(), lz) == MarshintineSky.S_SKY_BRICK), "realms made before v0.1.100 have no rings");
        MarshintineTerrainGen.active = st;

        String loot = Files.readString(Path.of("data/RBI_loot_tables/chests.rbis"));
        check(loot.contains("\"marshintine:sky_outpost\""), "the outpost loot table exists");
        java.util.regex.Matcher km = java.util.regex.Pattern.compile("item: \"marshintine:([a-z_]+)\"").matcher(loot.substring(loot.indexOf("marshintine:sky_outpost")));
        boolean ok = true; String bad = "";
        while (km.find()) { String k = km.group(1); boolean f = false; for (int id = 1; id <= MarshintineItemRegistry.LAST_EXTRA; id++) { var dd = MarshintineItemRegistry.get(id); if (dd != null && dd.key.equals(k)) { f = true; break; } } if (!f) { ok = false; bad = k; } }
        check(ok, "naming real items" + (ok ? "" : " (" + bad + ")"));
        long t0 = System.nanoTime();
        for (int i = 0; i < 64; i++) { InfiniteChunkWorld.Chunk k = new InfiniteChunkWorld.Chunk(Math.floorDiv(r.x(), 16) + i % 8 - 4, Math.floorDiv(r.z(), 16) + i / 8 - 4); MarshintineSky.generate(k, seed); }
        double ms = (System.nanoTime() - t0) / 1e6 / 64;
        System.out.println("  " + String.format("%.2f", ms) + " ms per chunk round a ring");
        check(ms < 25, "chunks round a ring still generate quickly");

        System.out.println(fails == 0 ? "ALL " + n + " V01100 CHECKS PASSED" : fails + " OF " + n + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
