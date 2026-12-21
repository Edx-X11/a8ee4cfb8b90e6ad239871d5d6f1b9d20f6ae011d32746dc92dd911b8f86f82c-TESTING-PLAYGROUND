package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.54: the Thorns, clusters of giant black spikes in the void with a hidden chamber in each knot. */
public class V0154ThornsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        try {
            MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION; MarshintineTerrainGen.active = on;
            check(MarshintineWorld114.GEN_VERSION >= 131 && MarshintineHollowThorns.active(), "new realms have the Thorns (generation version " + MarshintineWorld114.GEN_VERSION + ")");
            long seed = 20261236L;
            List<MarshintineHollowThorns.Cluster> all = new ArrayList<>();
            for (int gx = -5; gx <= 5; gx++) for (int gz = -5; gz <= 5; gz++) { var c = MarshintineHollowThorns.of(seed, gx, gz); if (c != null) all.add(c); }
            check(all.size() >= 8 && all.size() <= 60, all.size() + " clusters in 121 cells of 400 blocks");
            boolean clear = true, bristle = true;
            for (var c : all) {
                clear &= Math.hypot(c.x(), c.z()) >= 420 && !MarshintineCapital.near(seed, c.x(), c.z(), MarshintineHollowThorns.REACH) && !MarshintineHollowCathedral.near(seed, c.x(), c.z(), MarshintineHollowThorns.REACH);
                var hx = MarshintineHollowHelix.nearest(seed, c.x(), c.z(), 1);
                clear &= hx == null || Math.hypot(hx.x() - c.x(), hx.z() - c.z()) >= MarshintineHollowThorns.REACH + MarshintineHollowHelix.REACH;
                bristle &= c.spikes().size() >= 6;
                boolean up = false, down = false; for (var s : c.spikes()) { up |= s.dy() > 0.3; down |= s.dy() < -0.3; }
                bristle &= up && down;
            }
            check(clear, "none comes near the gate, Ardcraig, the cathedral or a Void Strand");
            check(bristle, "each bristles every way: six to ten spikes, some up, some down");
            var c = MarshintineHollowThorns.nearest(seed, 0, 0, 3);
            var s0 = c.spikes().get(0);
            check(MarshintineHollowThorns.radius(s0, 0) > 3 && MarshintineHollowThorns.radius(s0, 0.98) < 0.2, String.format("spikes taper from %.1f blocks at the root to a needle point", MarshintineHollowThorns.radius(s0, 0)));
            double longest = 0; for (var s : c.spikes()) longest = Math.max(longest, s.len());
            check(longest > 80 && longest <= MarshintineHollowThorns.MAX_LEN, String.format("the longest reaches %.0f blocks out", longest));
            // build it
            MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
            Map<Long, InfiniteChunkWorld.Chunk> chunks = new HashMap<>();
            long t0 = System.nanoTime();
            for (int cx = Math.floorDiv(c.x() - 175, 16); cx <= Math.floorDiv(c.x() + 175, 16); cx++) for (int cz = Math.floorDiv(c.z() - 175, 16); cz <= Math.floorDiv(c.z() + 175, 16); cz++) {
                var k = new InfiniteChunkWorld.Chunk(cx, cz); MarshintineHollowBiomes.generate(k, seed); chunks.put(InfiniteChunkWorld.key(cx, cz), k);
            }
            double ms = (System.nanoTime() - t0) / 1e6 / chunks.size();
            check(ms < 20, String.format("its %d chunks generate in %.1f ms each", chunks.size(), ms));
            java.util.function.IntBinaryOperator dummy = (p, q) -> 0;
            int obs = 0, gloam = 0, maxEm = 0;
            for (var k : chunks.values()) { int em = 0; for (int y = -100; y < 330; y++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) if ((k.get(lx, y, lz) & 0xFF) == MarshintineStates114.STONE_HOST) { int m = k.meta(lx, y, lz); if (m == MarshintineStates114.S_OBSIDIAN) obs++; if (m == MarshintineHollowRuins.S_GLOAMITE) { gloam++; em++; } } maxEm = Math.max(maxEm, em); }
            check(obs > 5000 && gloam > 5, "black obsidian (" + obs + " blocks) veined with glowing gloamite (" + gloam + ")");
            check(maxEm < 400, "never more than " + maxEm + " lights in a chunk");
            // the tip of each spike really is where it should be
            boolean tips = true;
            for (var s : c.spikes()) { double[] p = MarshintineHollowThorns.at(s, 0.8); int x = (int) Math.floor(p[0]), y = (int) Math.floor(p[1]), z = (int) Math.floor(p[2]);
                var k = chunks.get(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); if (k != null) tips &= (k.get(Math.floorMod(x, 16), y, Math.floorMod(z, 16)) & 0xFF) == MarshintineStates114.STONE_HOST; }
            check(tips, "the spikes are solid out towards their points");
            // the chamber
            var k = chunks.get(InfiniteChunkWorld.key(Math.floorDiv(c.x(), 16), Math.floorDiv(c.z(), 16)));
            int air = 0; for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy <= 2; dy++) { int x = c.x() + dx, z = c.z() + dz; var kk = chunks.get(InfiniteChunkWorld.key(Math.floorDiv(x, 16), Math.floorDiv(z, 16))); int id = kk.get(Math.floorMod(x, 16), c.y() + dy, Math.floorMod(z, 16)) & 0xFF; if (id == 0) air++; }
            int chestX = c.x() + 1, chestZ = c.z() - 1; var kc = chunks.get(InfiniteChunkWorld.key(Math.floorDiv(chestX, 16), Math.floorDiv(chestZ, 16)));
            boolean chest = (kc.get(Math.floorMod(chestX, 16), c.y(), Math.floorMod(chestZ, 16)) & 0xFF) == MarshintineOldKeeps.CHEST;
            boolean lamp = (k.get(Math.floorMod(c.x(), 16), c.y() + 2, Math.floorMod(c.z(), 16)) & 0xFF) == MarshintineGameApp.CRYSTAL_LAMP;
            int sealed = 0; for (int dy = -1; dy <= 3; dy += 4) { var kk = k; if ((kk.get(Math.floorMod(c.x(), 16), c.y() + dy, Math.floorMod(c.z(), 16)) & 0xFF) != 0) sealed++; }
            check(air >= 70 && chest && lamp && sealed == 2, "a hidden chamber in the knot (" + air + " air), sealed in, lit by one lamp, with a chest");
            check("marshintine:hollow_thorn_heart".equals(MarshintineLootEngine.PENDING_CHEST_LOOT.get(chestX + "," + c.y() + "," + chestZ)), "the chest holds the thorn heart's loot");
            int n = 0; for (int i = 0; i < 100; i++) n += MarshintineLootEngine.roll("marshintine:hollow_thorn_heart", new Random(i), null).size();
            check(n > 400, "which rolls real items (" + n / 100 + " stacks a time)");
            MarshintineWorldgenSettings v130 = MarshintineWorldgenSettings.defaults(); v130.genVersion = 130; MarshintineTerrainGen.active = v130;
            check(MarshintineHollowThorns.of(seed, Math.floorDiv(c.x(), MarshintineHollowThorns.CELL), Math.floorDiv(c.z(), MarshintineHollowThorns.CELL)) == null, "realms made before v0.1.54 get no Thorns");
        } finally { MarshintineTerrainGen.active = old; }
        System.out.println(fails == 0 ? "ALL V0154 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
}
