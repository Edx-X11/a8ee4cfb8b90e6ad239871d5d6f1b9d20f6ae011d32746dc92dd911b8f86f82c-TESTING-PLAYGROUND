package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.104 the FluxPlains: enormous long isles, flat as a meadow, that drift through the Sky.
 *
 * <p>The Sky is divided into cells {@link #CELL} blocks across; about four in ten hold a FluxPlain. Each is a ribbon of
 * grassland 380 to 720 blocks long and 48 to 80 across, bent in a gentle curve, its ends rounded off. The top is nearly
 * flat (it swells by a block or three over long distances), with a lip that rolls down at the very edge. Underneath it
 * thins out from a deep spine to a shallow rim. On top grow grass, flowers and ferns, with a grove of trees here and
 * there; inside is the Sky's usual stone and ore.</p>
 *
 * FluxPlains keep clear of the home isle and of Crokelin fields. Only realms generated at version 159 or later have them.
 */
public final class MarshintineFluxPlains {
    private MarshintineFluxPlains() {}

    public static final int VERSION = 159;
    public static final int CELL = 1500, MARGIN = 400;
    public static final double CHANCE = 0.40;
    public static final int MIN_LEN = 380, MAX_LEN = 720, MIN_HALF = 24, MAX_HALF = 40, MIN_Y = 260, MAX_Y = 640;
    static final int SEGMENTS = 24;
    static final int GRASS = 1, DIRT = 2, STONE = 3, FERN = 100, COBALT_ORE = 83;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** One FluxPlain: its curve (start, bend, end), half width, level and salt; pts is the curve sampled. */
    public record Plain(double ax, double az, double bx, double bz, double cx, double cz, int half, int y, long salt, double[] pts) {
        public double length() { double l = 0; for (int k = 0; k < SEGMENTS; k++) l += Math.hypot(pts[2 * k + 2] - pts[2 * k], pts[2 * k + 3] - pts[2 * k + 1]); return l; }
        public int minX() { double m = Double.MAX_VALUE; for (int k = 0; k <= SEGMENTS; k++) m = Math.min(m, pts[2 * k]); return (int) Math.floor(m) - half - 4; }
        public int maxX() { double m = -Double.MAX_VALUE; for (int k = 0; k <= SEGMENTS; k++) m = Math.max(m, pts[2 * k]); return (int) Math.ceil(m) + half + 4; }
        public int minZ() { double m = Double.MAX_VALUE; for (int k = 0; k <= SEGMENTS; k++) m = Math.min(m, pts[2 * k + 1]); return (int) Math.floor(m) - half - 4; }
        public int maxZ() { double m = -Double.MAX_VALUE; for (int k = 0; k <= SEGMENTS; k++) m = Math.max(m, pts[2 * k + 1]); return (int) Math.ceil(m) + half + 4; }
    }

    private static final java.util.concurrent.ConcurrentHashMap<Long, java.util.Optional<Plain>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile long cacheSeed = Long.MIN_VALUE;

    /** The FluxPlain of cell (gx, gz), or null (cached: the mesher asks for every column). */
    public static Plain plain(long seed, int gx, int gz) {
        if (seed != cacheSeed || CACHE.size() > 20000) { CACHE.clear(); cacheSeed = seed; }
        return CACHE.computeIfAbsent(((long) gx << 32) ^ (gz & 0xFFFFFFFFL), k -> java.util.Optional.ofNullable(build(seed, gx, gz))).orElse(null);
    }

    static Plain build(long seed, int gx, int gz) {
        long h = MarshintineSky.hash(seed ^ 0xF1C5L, gx, gz, 13);
        if (MarshintineSky.unit(h) >= CHANCE) return null;
        double mx = gx * CELL + MARGIN + MarshintineSky.unit(MarshintineSky.mix(h + 1)) * (CELL - 2 * MARGIN);
        double mz = gz * CELL + MARGIN + MarshintineSky.unit(MarshintineSky.mix(h + 2)) * (CELL - 2 * MARGIN);
        if (Math.hypot(mx, mz) < 700) return null;   // keep the home isle's sky open
        if (MarshintineCrokelins.strength(seed, (int) mx, (int) mz) > 0) return null;   // a field leaves no room
        if (MarshintineShatteredTower.distance(seed, mx, mz) < 900) return null;   /* v0.1.106 the tower stands alone */
        if (MarshintineYemoraFortress.distance(seed, mx, mz) < 700) return null;   /* v0.1.111 and the fortress */
        double len = MIN_LEN + MarshintineSky.unit(MarshintineSky.mix(h + 3)) * (MAX_LEN - MIN_LEN);
        double ang = MarshintineSky.unit(MarshintineSky.mix(h + 4)) * Math.PI;
        double bend = (MarshintineSky.unit(MarshintineSky.mix(h + 5)) * 2 - 1) * len * 0.18;
        double ux = Math.cos(ang), uz = Math.sin(ang);
        double ax = mx - ux * len / 2, az = mz - uz * len / 2, cx = mx + ux * len / 2, cz = mz + uz * len / 2;
        double bx = mx - uz * bend * 2, bz = mz + ux * bend * 2;   // the control point that bends the ribbon
        int half = MIN_HALF + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 6)) * (MAX_HALF - MIN_HALF));
        int y = MIN_Y + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 7)) * (MAX_Y - MIN_Y));
        double[] pts = new double[2 * (SEGMENTS + 1)];
        for (int k = 0; k <= SEGMENTS; k++) {
            double t = k / (double) SEGMENTS, a = (1 - t) * (1 - t), b = 2 * t * (1 - t), c = t * t;
            pts[2 * k] = a * ax + b * bx + c * cx; pts[2 * k + 1] = a * az + b * bz + c * cz;
        }
        return new Plain(ax, az, bx, bz, cx, cz, half, y, MarshintineSky.mix(h + 8), pts);
    }

    /** The FluxPlains whose bounds touch the block area. */
    public static List<Plain> plainsNear(long seed, int x0, int z0, int x1, int z1) {
        List<Plain> out = new ArrayList<>();
        if (!on()) return out;
        for (int gx = Math.floorDiv(x0, CELL) - 1; gx <= Math.floorDiv(x1, CELL) + 1; gx++)
            for (int gz = Math.floorDiv(z0, CELL) - 1; gz <= Math.floorDiv(z1, CELL) + 1; gz++) {
                Plain p = plain(seed, gx, gz);
                if (p != null && p.maxX() >= x0 && p.minX() <= x1 && p.maxZ() >= z0 && p.minZ() <= z1) out.add(p);
            }
        return out;
    }

    /** {distance from the spine, 0..1 position along it} for a column. */
    static double[] nearest(Plain p, double x, double z) {
        double best = Double.MAX_VALUE, at = 0;
        for (int k = 0; k < SEGMENTS; k++) {
            double x1 = p.pts()[2 * k], z1 = p.pts()[2 * k + 1], x2 = p.pts()[2 * k + 2], z2 = p.pts()[2 * k + 3];
            double dx = x2 - x1, dz = z2 - z1, l2 = dx * dx + dz * dz;
            double u = l2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - x1) * dx + (z - z1) * dz) / l2));
            double ex = x1 + u * dx - x, ez = z1 + u * dz - z, d2 = ex * ex + ez * ez;
            if (d2 < best) { best = d2; at = (k + u) / SEGMENTS; }
        }
        return new double[]{Math.sqrt(best), at};
    }

    /** How wide the plain is at a point along it: full in the middle, rounding off at the ends, a little ragged. */
    static double halfAt(Plain p, double s, int x, int z) {
        double e = 2 * s - 1, taper = Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(e), 8)));
        return p.half() * taper * (0.86 + 0.22 * MarshintineSky.noise(p.salt() + 3, x / 23.0, z / 23.0));
    }

    /** The solid run of a FluxPlain in one column: {bottom, top}, or null outside it. */
    public static int[] column(Plain p, int x, int z) {
        if (x < p.minX() || x > p.maxX() || z < p.minZ() || z > p.maxZ()) return null;
        double[] n = nearest(p, x + 0.5, z + 0.5);
        double w = halfAt(p, n[1], x, z);
        if (w < 2 || n[0] >= w) return null;
        double t = n[0] / w;
        int top = p.y() + (int) Math.round(0.9 * MarshintineSky.noise(p.salt() + 5, x / 15.0, z / 15.0) + 2.2 * MarshintineSky.noise(p.salt() + 7, x / 95.0, z / 95.0));
        if (t > 0.86) top -= (int) Math.round((t - 0.86) * 14);   // the lip rolls down at the edge
        double depth = 5 + 22 * Math.pow(Math.max(0, 1 - t * t), 0.8) * (0.85 + 0.3 * MarshintineSky.noise(p.salt() + 11, x / 7.0, z / 7.0));
        return new int[]{top - (int) Math.round(depth), top};
    }

    /** The FluxPlains' own lush meadow green, whatever Sky biome they drift over. */
    public static final float[] GRASS_TINT = {0.47f, 0.80f, 0.31f}, LEAF_TINT = {0.36f, 0.68f, 0.25f};

    /**
     * For the mesher: blends a column's grass and leaf colour towards the FluxPlains' green when it lies on or near one
     * (fully on it, fading out over twelve blocks beyond its edge).
     */
    public static void tint(long seed, int x, int z, float[] grass, float[] leaf) {
        if (!on()) return;
        int gx = Math.floorDiv(x, CELL), gz = Math.floorDiv(z, CELL);
        Plain p = plain(seed, gx, gz);
        if (p == null || x < p.minX() - 12 || x > p.maxX() + 12 || z < p.minZ() - 12 || z > p.maxZ() + 12) return;
        double[] n = nearest(p, x + 0.5, z + 0.5);
        double w = halfAt(p, n[1], x, z);
        double k = w < 2 ? 0 : Math.max(0, Math.min(1, 1 - (n[0] - w) / 12.0));
        if (k <= 0) return;
        for (int c = 0; c < 3; c++) { grass[c] += (GRASS_TINT[c] - grass[c]) * (float) k; leaf[c] += (LEAF_TINT[c] - leaf[c]) * (float) k; }
    }

    /**
     * The wayfarer title for a place in the Sky: a FluxPlain, a Crokelin field, or the Sky biome below you, with "The
     * Sky" beneath. Equal first entries mean the same place.
     */
    public static String[] title(long seed, double x, double y, double z) {
        String[] tw = MarshintineShatteredTower.title(seed, x, y, z);   /* v0.1.106 */
        if (tw != null) return tw;
        String[] yf = MarshintineYemoraFortress.title(seed, x, y, z);   /* v0.1.111 */
        if (yf != null) return yf;
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        Plain p = on() ? plain(seed, Math.floorDiv(ix, CELL), Math.floorDiv(iz, CELL)) : null;
        if (p != null && column(p, ix, iz) != null) return new String[]{"flux" + p.salt(), "The FluxPlains", "The Sky"};
        if (MarshintineCrokelins.in(MarshintineCrokelins.strength(seed, ix, iz))) return new String[]{"crokelins", "The Crokelins", "The Sky"};
        int b = MarshintineSkyBiomes.at(seed, x, z);
        return new String[]{"sky" + b, MarshintineBaa.titleCase(MarshintineSkyBiomes.ALL[b].name()), "The Sky"};
    }

    /** True when the column is flat meadow (not the lip): where groves and flowers grow. */
    static boolean meadow(Plain p, int x, int z) {
        double[] n = nearest(p, x + 0.5, z + 0.5);
        double w = halfAt(p, n[1], x, z);
        return w >= 2 && n[0] < w * 0.8;
    }

    /** Builds the FluxPlains whose blocks fall in this Sky chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Plain p : plainsNear(seed, x0 - 6, z0 - 6, x0 + 21, z0 + 21)) {
            int[][] tops = new int[16][16];
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                tops[lx][lz] = Integer.MIN_VALUE;
                int[] col = column(p, x, z);
                if (col == null) continue;
                tops[lx][lz] = col[1];
                for (int y = Math.max(col[0], InfiniteChunkWorld.MIN_Y); y <= col[1] && y < InfiniteChunkWorld.MAX_Y; y++) {
                    int below = col[1] - y;
                    if (below == 0) { MarshintineSky.block(c, lx, y, lz, GRASS); continue; }
                    if (below <= 3) { MarshintineSky.block(c, lx, y, lz, DIRT); continue; }
                    double u = MarshintineSky.unit(MarshintineSky.hash(seed ^ 0x0E5L, x, y, z));
                    if (u < 0.010) MarshintineSky.set(c, lx, y, lz, MarshintineSky.S_ZEPHYRITE_ORE);
                    else if (u < 0.014 && below > 6) MarshintineSky.set(c, lx, y, lz, MarshintineSky.S_SUNSHARD_ORE);
                    else if (u < 0.022) MarshintineSky.block(c, lx, y, lz, COBALT_ORE);
                    else MarshintineSky.block(c, lx, y, lz, STONE);
                }
                if (col[1] + 1 >= InfiniteChunkWorld.MAX_Y || !meadow(p, x, z)) continue;
                double f = MarshintineSky.unit(MarshintineSky.hash(seed ^ 0xF1A7L, x, col[1], z));
                if (f < 0.045) {   // a meadow of bluebells, thistles and gorse, with ferns among them
                    int k = (int) (MarshintineSky.unit(MarshintineSky.hash(seed, x, z, 9)) * 5);
                    if (k == 4) MarshintineSky.block(c, lx, col[1] + 1, lz, FERN);
                    else { c.set(lx, col[1] + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, col[1] + 1, lz, k == 0 ? 0 : k == 1 ? MarshintineStates114.F_BLUEBELLS : k == 2 ? MarshintineStates114.F_THISTLE : MarshintineStates114.F_GORSE); }
                }
            }
            groves(c, seed, p);
        }
    }

    /** Groves: where a slow noise runs high, a tree stands on a nine-block grid. */
    static void groves(InfiniteChunkWorld.Chunk c, long seed, Plain p) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int gx = Math.floorDiv(x0 - 4, 9); gx <= Math.floorDiv(x0 + 19, 9); gx++)
            for (int gz = Math.floorDiv(z0 - 4, 9); gz <= Math.floorDiv(z0 + 19, 9); gz++) {
                long h = MarshintineSky.hash(p.salt(), gx, gz, 31);
                int tx = gx * 9 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 1)) * 6), tz = gz * 9 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 2)) * 6);
                if (tx < x0 - 4 || tx > x0 + 19 || tz < z0 - 4 || tz > z0 + 19) continue;
                if (MarshintineSky.noise(p.salt() + 19, tx / 60.0, tz / 60.0) < 0.25 || MarshintineSky.unit(h) > 0.7) continue;
                int[] col = column(p, tx, tz);
                if (col == null || !meadow(p, tx, tz)) continue;
                int height = 5 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 3)) * 3);
                if (MarshintineSky.unit(MarshintineSky.mix(h + 5)) < 0.4) MarshintineSky.tree(c, tx, col[1] + 1, tz, height, MarshintineSky.mix(h + 4));
                else MarshintineSky.oak(c, tx, col[1] + 1, tz, height - 1, MarshintineSky.LEAVES, MarshintineSky.mix(h + 4));
            }
    }
}
