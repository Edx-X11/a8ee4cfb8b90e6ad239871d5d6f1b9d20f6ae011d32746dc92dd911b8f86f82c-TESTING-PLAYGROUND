package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.53: the Void Strands (double helices through the whole Hollow, lit, wobbling, with falls of water), and the Hollow running from -900 to 2043. */
public class V0153VoidStrandsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            check(MarshintineOldKeeps.HOLLOW_FLOOR == -900 && MarshintineOldKeeps.HOLLOW_CEIL == 2043 && InfiniteChunkWorld.MAX_Y > 2043, "the Hollow runs from -900 up to 2043 (you fall out below -900, no longer below -16)");
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 130 && MarshintineHollowHelix.active(), "new realms have the Void Strands (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            long seed = 20261236L;
            List<MarshintineHollowHelix.Helix> all = new ArrayList<>();
            for (int gx = -5; gx <= 5; gx++) for (int gz = -5; gz <= 5; gz++) { var h = MarshintineHollowHelix.of(seed, gx, gz); if (h != null) all.add(h); }
            check(all.size() >= 15 && all.size() <= 70, all.size() + " strands in 121 cells (about one every 500 blocks)");
            boolean clear = true;
            for (var h : all) {
                clear &= Math.hypot(h.x(), h.z()) >= 220 && !MarshintineCapital.near(seed, h.x(), h.z(), MarshintineHollowHelix.REACH) && !MarshintineHollowCathedral.near(seed, h.x(), h.z(), MarshintineHollowHelix.REACH);
                for (int y = 30; y <= 200; y += 10) { double ax = MarshintineHollowHelix.axisX(h, y), az = MarshintineHollowHelix.axisZ(h, y); clear &= MarshintineHollowBiomes.column(seed, (int) ax, (int) az) == null; }
            }
            check(clear, "none rises through the home island, Ardcraig, the cathedral or an isle");
            // build the chunks round the nearest one
            var h = MarshintineHollowHelix.nearest(seed, 0, 0, 3);
            InfiniteChunkWorld w = new InfiniteChunkWorld();
            w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, seed));
            w.dimension = MarshintineOldKeeps.HOLLOW; MarshintineTerrainGen.active = w.settings();
            long t0 = System.nanoTime(); int n = 0;
            for (int cx = Math.floorDiv(h.x() - 34, 16); cx <= Math.floorDiv(h.x() + 34, 16); cx++) for (int cz = Math.floorDiv(h.z() - 34, 16); cz <= Math.floorDiv(h.z() + 34, 16); cz++) { w.getOrCreateChunk(cx, cz); n++; }
            double ms = (System.nanoTime() - t0) / 1e6 / n;
            check(ms < 60, String.format("its chunks generate in %.1f ms each", ms));
            int lowY = -1, hiY = -1, bone = 0, strand = 0, lamps = 0, rungs = 0;
            for (int y : new int[]{-895, -880, 0, 100, 1500, 2030, 2043}) {
                for (int s = 0; s < 2; s++) { double[] p = MarshintineHollowHelix.strand(h, y, s); int id = w.getBlock((int) Math.floor(p[0]), y, (int) Math.floor(p[1])) & 0xFF; if (id == MarshintineStates114.STONE_HOST) { strand++; if (y < -800) lowY = y; if (y > 2000) hiY = y; } }
            }
            check(lowY < -800 && hiY > 2000 && strand >= 12, "its two strands run from the Hollow's floor to the top of the world (" + strand + " of 14 points found)");
            // it wobbles and breathes
            double minA = 1e9, maxA = -1e9, minR = 1e9, maxR = -1e9;
            for (int y = 0; y < 400; y++) { double ax = MarshintineHollowHelix.axisX(h, y) - h.x(); minA = Math.min(minA, ax); maxA = Math.max(maxA, ax); double r = MarshintineHollowHelix.radius(h, y); minR = Math.min(minR, r); maxR = Math.max(maxR, r); }
            check(maxA - minA > 6 && maxR - minR > 3, String.format("it is never straight: the axis wanders %.1f blocks and the strands breathe from %.1f to %.1f out", maxA - minA, minR, maxR));
            // light, within the mesher's budget
            int maxEm = 0; boolean litOutside = false;
            for (var c : w.chunks.values()) {
                int em = 0;
                for (int y = -900; y < 2044; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                    int id = c.get(lx, y, lz) & 0xFF;
                    if (id == MarshintineGameApp.CRYSTAL_LAMP) { em++; lamps++; if (!MarshintineHollowHelix.lit(y)) litOutside = true; }
                    else if (id == MarshintineStates114.STONE_HOST) { int m = c.meta(lx, y, lz); if (m == MarshintineHollowHelix.S_STRANDLIGHT) { em++; if (!MarshintineHollowHelix.lit(y)) litOutside = true; } else if (MarshintineHollowRuins.lightAs(m) != 0 || MarshintineHollowDepths.lightAs(m) != 0) em++; if (m == MarshintineHollowRuins.S_BONE) bone++; }
                }
                maxEm = Math.max(maxEm, em);
            }
            check(lamps > 50 && bone > 5000, "pale bone strands with crystal lamps on their rungs (" + lamps + " lamps)");
            check(maxEm < 700 && !litOutside, "lit only round the isles (-200..400), at most " + maxEm + " lights in a chunk (the mesher's limit is 1024)");
            check(MarshintineHollowHelix.lightAs(MarshintineHollowHelix.S_STRANDLIGHT) == MarshintineGameApp.CRYSTAL_LAMP && MarshintineBlockData.lightLevel(MarshintineGameApp.CRYSTAL_LAMP) == 15, "strandlight shines as brightly as a crystal lamp");
            int[] tex = MarshintineHollowHelix.terrain16(); Set<Integer> cols = new HashSet<>(); for (int px : tex) cols.add(px);
            check(cols.size() > 8 && MarshintineStates114.dropFor(MarshintineStates114.STONE_HOST, MarshintineHollowHelix.S_STRANDLIGHT) > 0, "it has its own texture (" + cols.size() + " shades) and drops gloamite when mined");
            // the fonts and their falls
            int fonts = 0, falls = 0; boolean fall = true;
            for (int i = 0; i < MarshintineHollowHelix.FONTS; i++) {
                double[] f = MarshintineHollowHelix.fontCentre(h, i); int y = h.fontY()[i];
                if ((w.getBlock((int) Math.floor(f[0]), y, (int) Math.floor(f[1])) & 0xFF) == MarshintineGameApp.WATER && w.getFluidLevel((int) Math.floor(f[0]), y, (int) Math.floor(f[1])) == 0) fonts++;
                if (i + 1 < MarshintineHollowHelix.FONTS) {
                    int[] col = MarshintineHollowHelix.fallColumn(h, i);
                    for (int yy = y - 1; yy > h.fontY()[i + 1]; yy--) fall &= (w.getBlock(col[0], yy, col[1]) & 0xFF) == MarshintineGameApp.WATER;
                    fall &= (w.getBlock(col[0], h.fontY()[i + 1], col[1]) & 0xFF) == MarshintineGameApp.WATER;   // lands in the next font
                    falls++;
                }
            }
            check(fonts == 3, "three fonts of still water hang down the middle");
            check(fall && falls == 2, "each spills over its lip in a fall that lands in the font below");
            // and the water is settled: running the real flow over it changes nothing
            Map<String, Integer> before = new HashMap<>(); int scheduled = 0;
            for (var c : w.chunks.values()) for (int y = 0; y < 260; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++)
                if ((c.get(lx, y, lz) & 0xFF) == MarshintineGameApp.WATER) { int x = c.cx * 16 + lx, z = c.cz * 16 + lz; before.put(x + "," + y + "," + z, c.fluidLevel(lx, y, lz)); MarshintineFluidEngine.schedule(x, y, z); scheduled++; }
            for (int i = 0; i < 60; i++) MarshintineFluidEngine.step(w);
            Map<String, Integer> after = new HashMap<>();
            for (var c : w.chunks.values()) for (int y = 0; y < 260; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++)
                if ((c.get(lx, y, lz) & 0xFF) == MarshintineGameApp.WATER) after.put((c.cx * 16 + lx) + "," + y + "," + (c.cz * 16 + lz), c.fluidLevel(lx, y, lz));
            Set<String> diff = new TreeSet<>(); for (var e : before.entrySet()) if (!e.getValue().equals(after.get(e.getKey()))) diff.add(e.getKey() + "=" + e.getValue() + "->" + after.get(e.getKey()));
            for (var e : after.keySet()) if (!before.containsKey(e)) diff.add(e + " new");
            check(diff.isEmpty() && scheduled > 50, "the water is written as it would settle: 60 steps of real flow over " + scheduled + " water blocks change nothing" + (diff.isEmpty() ? "" : " " + diff.stream().limit(6).toList()));
            MarshintineFluidEngine.reset();
            // older realms
            MarshintineWorldgenSettings v129 = MarshintineWorldgenSettings.defaults(); v129.genVersion = 129; MarshintineTerrainGen.active = v129;
            check(MarshintineHollowHelix.of(seed, Math.floorDiv(h.x(), MarshintineHollowHelix.CELL), Math.floorDiv(h.z(), MarshintineHollowHelix.CELL)) == null, "realms made before v0.1.53 get no strands (no seams)");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0153 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
