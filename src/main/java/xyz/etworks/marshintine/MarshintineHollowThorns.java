package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.54: the Thorns. Far out in the Hollow, clusters of huge black spikes burst from a dark knot of rock,
 * like a burr or an urchin hanging in the void: obsidian, cracked with basalt and veined here and there with faintly
 * glowing gloamite, each spike tapering to a needle point up to a hundred and sixty blocks out. Some spikes run
 * through the isles they meet. Hidden in each knot is a small chamber, lit by a single lamp, with a chest.
 *
 * Written from scratch. Pure: every block comes from the realm seed and the world position. New realms only.
 */
public final class MarshintineHollowThorns {
    private MarshintineHollowThorns() {}

    public static final int GEN_VERSION = 131;
    public static final int CELL = 400, MAX_LEN = 160, REACH = MAX_LEN + 14;
    static final int STONE_HOST = MarshintineOldKeeps.STONE_HOST, CHEST = MarshintineOldKeeps.CHEST, LAMP = MarshintineGameApp.CRYSTAL_LAMP;
    static final int OBSIDIAN = MarshintineStates114.S_OBSIDIAN, BASALT = MarshintineStates114.S_BASALT, GLOAM = MarshintineHollowRuins.S_GLOAMITE;

    /** A spike: from (bx, by, bz) along unit (dx, dy, dz) for len blocks, base radius r0, with a slight bend. */
    public record Spike(double bx, double by, double bz, double dx, double dy, double dz, double len, double r0, double bend) {}
    /** A cluster: its knot (core) and spikes. */
    public record Cluster(int x, int y, int z, int coreR, List<Spike> spikes) {}

    static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }
    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }

    /** The cluster in cell (gx, gz), or null. */
    public static Cluster of(long seed, int gx, int gz) {
        if (!active()) return null;
        long h = hash(seed, gx, gz, 0x7408C5L);
        if (Math.floorMod(h, 100L) >= 40) return null;
        int x = gx * CELL + 60 + (int) Math.floorMod(h >>> 8, (long) (CELL - 120)), z = gz * CELL + 60 + (int) Math.floorMod(h >>> 24, (long) (CELL - 120));
        if (Math.hypot(x, z) < 420) return null;                                                   // never in sight of the gate
        if (MarshintineCapital.near(seed, x, z, REACH)) return null;
        if (MarshintineHollowCathedral.near(seed, x, z, REACH)) return null;
        MarshintineHollowHelix.Helix hx = MarshintineHollowHelix.nearest(seed, x, z, 1);
        if (hx != null && Math.hypot(hx.x() - x, hx.z() - z) < REACH + MarshintineHollowHelix.REACH) return null;
        MarshintineHollowSpheres.Sphere sp = MarshintineHollowSpheres.near(seed, x, z);
        if (sp != null && Math.hypot(sp.x() - x, sp.z() - z) < sp.r() + 30) return null;
        if (MarshintineHollowBiomes.column(seed, x, z) != null) return null;                       // the knot hangs in open void
        java.util.Random r = new java.util.Random(h);
        int y = 20 + r.nextInt(130), coreR = 7 + r.nextInt(4);
        int n = 6 + r.nextInt(5);
        List<Spike> spikes = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            // spread the spikes over the sphere (a golden-angle spiral, jittered), so the cluster bristles every way
            double u = (i + 0.5 + r.nextDouble() * 0.4 - 0.2) / n, dy = 1 - 2 * u, ring = Math.sqrt(Math.max(0, 1 - dy * dy));
            double a = i * 2.399963 + r.nextDouble() * 0.5;
            double dx = Math.cos(a) * ring, dz = Math.sin(a) * ring;
            double len = 50 + r.nextDouble() * (MAX_LEN - 50), r0 = 3.2 + r.nextDouble() * 3.0 + len / 70;
            spikes.add(new Spike(x + 0.5, y + 0.5, z + 0.5, dx, dy, dz, len, r0, (r.nextDouble() - 0.5) * 0.35));
        }
        return new Cluster(x, y, z, coreR, spikes);
    }

    static List<Cluster> around(long seed, int x, int z) {
        List<Cluster> out = new ArrayList<>(1);
        int gx = Math.floorDiv(x, CELL), gz = Math.floorDiv(z, CELL);
        for (int i = gx - 1; i <= gx + 1; i++) for (int j = gz - 1; j <= gz + 1; j++) {
            Cluster c = of(seed, i, j);
            if (c != null && Math.abs(c.x() - x) < REACH + 16 && Math.abs(c.z() - z) < REACH + 16) out.add(c);
        }
        return out;
    }

    public static Cluster nearest(long seed, double x, double z, int cells) {
        Cluster best = null; double bd = Double.MAX_VALUE;
        int gx = Math.floorDiv((int) Math.floor(x), CELL), gz = Math.floorDiv((int) Math.floor(z), CELL);
        for (int i = gx - cells; i <= gx + cells; i++) for (int j = gz - cells; j <= gz + cells; j++) {
            Cluster c = of(seed, i, j);
            if (c == null) continue;
            double d = Math.hypot(c.x() - x, c.z() - z);
            if (d < bd) { bd = d; best = c; }
        }
        return best;
    }

    /** The spike's radius at t (0 at the knot, 1 at the point): thick at the root, a needle at the tip. */
    static double radius(Spike s, double t) { return s.r0() * Math.pow(1 - t, 1.35) + 0.35 * (1 - t); }

    /** The spike's centre line, bent slightly sideways along its length. */
    static double[] at(Spike s, double t) {
        double px = -s.dz(), pz = s.dx(), pl = Math.max(1e-6, Math.hypot(px, pz));   // a sideways direction
        double off = s.bend() * s.len() * t * t;
        return new double[]{s.bx() + s.dx() * s.len() * t + px / pl * off, s.by() + s.dy() * s.len() * t, s.bz() + s.dz() * s.len() * t + pz / pl * off};
    }

    /** Distance from p to the spike's axis and the t of the nearest point (sampled; the bend is gentle). */
    static double[] nearestOn(Spike s, double px, double py, double pz) {
        // project onto the straight line first, then refine on the bent curve nearby
        double vx = px - s.bx(), vy = py - s.by(), vz = pz - s.bz();
        double t0 = Math.max(0, Math.min(1, (vx * s.dx() + vy * s.dy() + vz * s.dz()) / s.len()));
        double bestD = Double.MAX_VALUE, bestT = t0;
        for (int k = -3; k <= 3; k++) {
            double t = Math.max(0, Math.min(1, t0 + k * 0.02));
            double[] c = at(s, t);
            double d = Math.sqrt((px - c[0]) * (px - c[0]) + (py - c[1]) * (py - c[1]) + (pz - c[2]) * (pz - c[2]));
            if (d < bestD) { bestD = d; bestT = t; }
        }
        return new double[]{bestD, bestT};
    }

    // ---- writing a chunk -------------------------------------------------------------------------------------------

    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        for (Cluster cl : around(seed, c.cx * 16 + 8, c.cz * 16 + 8)) write(c, seed, cl);
    }

    static void put(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int id, int meta) { c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, meta); c.setFluidLevel(lx, y, lz, 0); }

    static void write(InfiniteChunkWorld.Chunk c, long seed, Cluster cl) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Spike s : cl.spikes()) {
            // the spike's bounding box, cut to this chunk
            double[] tip = at(s, 1);
            double minX = Math.min(s.bx(), tip[0]) - s.r0() - 1, maxX = Math.max(s.bx(), tip[0]) + s.r0() + 1;
            double minZ = Math.min(s.bz(), tip[2]) - s.r0() - 1, maxZ = Math.max(s.bz(), tip[2]) + s.r0() + 1;
            double minY = Math.min(s.by(), tip[1]) - s.r0() - 1, maxY = Math.max(s.by(), tip[1]) + s.r0() + 1;
            if (maxX < x0 || minX > x0 + 16 || maxZ < z0 || minZ > z0 + 16) continue;
            int ax = Math.max(x0, (int) Math.floor(minX)), bx = Math.min(x0 + 15, (int) Math.ceil(maxX));
            int az = Math.max(z0, (int) Math.floor(minZ)), bz = Math.min(z0 + 15, (int) Math.ceil(maxZ));
            int ay = Math.max(InfiniteChunkWorld.MIN_Y + 1, (int) Math.floor(minY)), by = Math.min(InfiniteChunkWorld.MAX_Y - 1, (int) Math.ceil(maxY));
            for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) for (int y = ay; y <= by; y++) {
                double[] n = nearestOn(s, x + 0.5, y + 0.5, z + 0.5);
                double r = radius(s, n[1]);
                if (n[0] > r) continue;
                put(c, x - x0, y, z - z0, STONE_HOST, material(seed, x, y, z, n[0], r));
            }
        }
        // the knot: a rough ball of obsidian with a little lit chamber and a chest at its heart
        int r = cl.coreR() + 2;
        if (cl.x() + r < x0 || cl.x() - r > x0 + 15 || cl.z() + r < z0 || cl.z() - r > z0 + 15) return;
        for (int x = Math.max(x0, cl.x() - r); x <= Math.min(x0 + 15, cl.x() + r); x++)
            for (int z = Math.max(z0, cl.z() - r); z <= Math.min(z0 + 15, cl.z() + r); z++)
                for (int y = cl.y() - r; y <= cl.y() + r; y++) {
                    double d = Math.sqrt((x - cl.x()) * (x - cl.x()) + (y - cl.y()) * (y - cl.y()) * 1.2 + (z - cl.z()) * (z - cl.z()));
                    double rough = cl.coreR() + 2.4 * MarshintineCapital.noise3(seed, x, y, z, 4) - 1.2;   // a lumpy knot, not a ball
                    if (d > rough) continue;
                    int dx = x - cl.x(), dy = y - cl.y(), dz = z - cl.z();
                    boolean chamber = Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && dy >= 0 && dy <= 2;
                    if (chamber) { put(c, x - x0, y, z - z0, 0, 0); continue; }
                    put(c, x - x0, y, z - z0, STONE_HOST, material(seed, x, y, z, d, rough));
                }
        // the chamber's lamp and chest
        if (inChunk(c, cl.x(), cl.z())) put(c, cl.x() - x0, cl.y() + 2, cl.z() - z0, LAMP, 0);
        int cx = cl.x() + 1, cz = cl.z() - 1;
        if (inChunk(c, cx, cz)) {
            put(c, cx - x0, cl.y(), cz - z0, CHEST, 0);
            MarshintineLootEngine.registerLootChest(cx, cl.y(), cz, MarshintineLootEngine.has("marshintine:hollow_thorn_heart") ? "marshintine:hollow_thorn_heart" : "marshintine:hollow_ruin_chest");
        }
    }

    static boolean inChunk(InfiniteChunkWorld.Chunk c, int x, int z) { return Math.floorDiv(x, 16) == c.cx && Math.floorDiv(z, 16) == c.cz; }

    /** Obsidian, its skin cracked with basalt, and here and there a thread of faintly glowing gloamite. */
    static int material(long seed, int x, int y, int z, double d, double r) {
        long k = hash(seed, x * 73856093L ^ y * 19349663L, z, 0x7409L);
        boolean skin = d > r - 1.0;
        if (skin && Math.floorMod(k, 1000L) < 4) return GLOAM;            // rare, so a cluster stays within the light budget
        if (skin && Math.floorMod(k >>> 12, 100L) < 18) return BASALT;
        return OBSIDIAN;
    }
}
