package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.106 the Shattered Tower of Marshintine: one in every realm's Sky, from the highest cloud to the lowest rock.
 *
 * <p>The Eonfolk's lore speaks of a tower that ran the whole height of the Sky until the year the sun stopped. It still
 * stands, broken in two, somewhere between 1,500 and 2,100 blocks from the home isle:</p>
 * <ul>
 *   <li><b>The root</b> (Y -100 to -40) flares out to more than sixty blocks across its base, buttressed by eight
 *       gold ribs.</li>
 *   <li><b>The trunk</b> (to about Y 400) is a hollow shaft of eon marble and Sky Brick, 68 blocks across at the root
 *       and narrowing to 52, banded with a glowing chevron ring every 40 blocks, windowed with tall slits of glass.</li>
 *   <li><b>The break</b>: between about Y 400 and 585 the tower is gone. Its jagged edges are holed and cracked, and
 *       some forty great shards of its wall hang in the air around the gap, tilted where they stopped.</li>
 *   <li><b>The spire</b> rises from the break to a needle at Y 896, crowned at Y 840 by eight gold spikes.</li>
 *   <li><b>The Quantum Heart</b>: a core of living light runs up the middle from the bottom to the tip, sheathed in
 *       quantum stone, and bare and shining right across the empty air of the break, so the two halves still seem to
 *       hold each other.</li>
 * </ul>
 * Inside, a stair four blocks wide climbs round the wall, one full turn every 40 blocks, past a gallery ring at every
 * turn (each with a reliquary chest every other turn). The Crown Treasury waits at Y 841 under the spikes.
 *
 * <p>Round the trunk at Y 300 lies <b>the Concourse</b>, a round isle 190 blocks across, with four paved avenues lit by
 * lamp pillars leading to four great arched doors into the Hall of Arrival. No other isle, FluxPlain, Crokelin field
 * or biosphere ring comes near. Only realms generated at version 161 or later have the tower.</p>
 */
public final class MarshintineShatteredTower {
    private MarshintineShatteredTower() {}

    public static final int VERSION = 161;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14, GLASS = 26, LAMP = 49, GRASS = 1, DIRT = 2, STONE = 3;
    public static final String LOOT = "marshintine:shattered_tower", LOOT_CROWN = "marshintine:tower_crown";
    public static final int BASE = MarshintineSky.LOWEST, TIP = 896, BREAK_LOW = 400, BREAK_HIGH = 585, CROWN = 840;
    public static final int TURN = 40, CONCOURSE_Y = 300, CONCOURSE_R = 96;
    /** Nothing else of the Sky grows nearer the axis than this. */
    public static final int CLEAR = 160, REACH = 92;
    static final int RIBS = 8, SHARDS = 40;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** The tower: its axis and its fallen shards. */
    public record Tower(int x, int z, long salt, List<double[]> shards) {}

    private static volatile Tower cached;
    private static volatile long cachedSeed = Long.MIN_VALUE;

    /** This realm's tower (always one, in realms new enough; null otherwise). */
    public static Tower tower(long seed) {
        if (!on()) return null;
        Tower t = cached;
        if (t != null && cachedSeed == seed) return t;
        long h = MarshintineSky.hash(seed ^ 0x70E4L, 11, 22, 33);
        double ang = MarshintineSky.unit(h) * Math.PI * 2, dist = 1500 + MarshintineSky.unit(MarshintineSky.mix(h + 1)) * 600;
        int x = (int) Math.round(Math.cos(ang) * dist), z = (int) Math.round(Math.sin(ang) * dist);
        long salt = MarshintineSky.mix(h + 2);
        List<double[]> shards = new ArrayList<>();
        for (int k = 0; k < SHARDS; k++) {   // {x, y, z, a, b, c, yaw, tilt, kind}
            long s = MarshintineSky.hash(salt, k, 7, 9);
            double phi = MarshintineSky.unit(s) * Math.PI * 2, d = 20 + MarshintineSky.unit(MarshintineSky.mix(s + 1)) * 58;
            double y = BREAK_LOW + 10 + MarshintineSky.unit(MarshintineSky.mix(s + 2)) * (BREAK_HIGH - BREAK_LOW - 20);
            shards.add(new double[]{x + Math.cos(phi) * d, y, z + Math.sin(phi) * d,
                    3 + MarshintineSky.unit(MarshintineSky.mix(s + 3)) * 6, 2 + MarshintineSky.unit(MarshintineSky.mix(s + 4)) * 3, 3 + MarshintineSky.unit(MarshintineSky.mix(s + 5)) * 5,
                    MarshintineSky.unit(MarshintineSky.mix(s + 6)) * Math.PI, (MarshintineSky.unit(MarshintineSky.mix(s + 7)) - 0.5) * 1.6, MarshintineSky.unit(MarshintineSky.mix(s + 8))});
        }
        t = new Tower(x, z, salt, shards);
        cached = t; cachedSeed = seed;
        return t;
    }

    /** How far a point is from the tower's axis (Double.MAX_VALUE in realms without one). */
    public static double distance(long seed, double x, double z) {
        Tower t = tower(seed);
        return t == null ? Double.MAX_VALUE : Math.hypot(x - t.x(), z - t.z());
    }

    /** The tower's outer radius at a height (0 where it is broken away or above the tip). */
    public static double radius(int y) {
        if (y < BASE || y > TIP) return 0;
        if (y < -40) return 34 + (-40 - y) * 0.45;
        if (y < BREAK_HIGH - 40) return 34 - (y + 40) / 440.0 * 8;   // the trunk narrows (its top is cut by the break)
        if (y <= 860) return 24 - (y - BREAK_HIGH + 40) / 315.0 * 14;
        return Math.max(1.5, 10 - (y - 860) / 36.0 * 8.5);
    }

    /** The trunk's broken top and the spire's broken foot at an angle round the axis. */
    static int breakLow(Tower t, double ang) { return BREAK_LOW + (int) Math.round(22 * MarshintineSky.noise(t.salt() + 1, Math.cos(ang) * 2.2 + 5, Math.sin(ang) * 2.2 + 5) + 9 * MarshintineSky.noise(t.salt() + 2, ang * 4, 1)); }
    static int breakHigh(Tower t, double ang) { return BREAK_HIGH - (int) Math.round(24 * MarshintineSky.noise(t.salt() + 3, Math.cos(ang) * 2.2 + 9, Math.sin(ang) * 2.2 + 9) + 9 * MarshintineSky.noise(t.salt() + 4, ang * 4, 2)); }

    /** Which step of the stair (0..39) runs at this angle. */
    static int step(double ang) { double u = ((ang / (Math.PI * 2)) % 1 + 1) % 1; return Math.min(TURN - 1, (int) (u * TURN)); }
    /** The stair's height phase at a level: a step k stands where floorMod(y - BASE, 40) == k. */
    static int phase(int y) { return Math.floorMod(y - BASE, TURN); }

    /** Is (x, z) under one of the eight ribs at this radius? */
    static boolean rib(double ang, double r) {
        double sector = Math.PI * 2 / RIBS, off = Math.abs(((ang % sector) + sector) % sector - sector / 2) - sector / 2;
        return Math.abs(off) * r < 1.3;
    }

    /** Where the reliquary chest of a gallery stands (every other gallery), or null. */
    public static int[] galleryChest(Tower t, int y) {
        if (Math.floorMod(y, TURN) != 0 || Math.floorMod(y / TURN, 2) != 0 || y <= BASE + 4 || y == CONCOURSE_Y) return null;
        if (y >= BREAK_LOW - 30 && y <= BREAK_HIGH + 30) return null;   // near the break the galleries are open to the sky
        if (y >= CROWN) return null;
        double r = radius(y); if (r < 14) return null;
        int k = (phase(y) + 20) % TURN;   // opposite where the stair comes up
        double ang = (k + 0.5) / TURN * Math.PI * 2, d = r - 9;
        return new int[]{t.x() + (int) Math.round(Math.cos(ang) * d), y + 1, t.z() + (int) Math.round(Math.sin(ang) * d)};
    }

    /** The two chests of the Crown Treasury. */
    public static int[][] crownChests(Tower t) { return new int[][]{{t.x() + 4, CROWN + 1, t.z()}, {t.x() - 4, CROWN + 1, t.z()}}; }

    /** The block of the tower (or its Concourse) at a place: {id, meta}, {0, 0} for air it carves, or null for none. */
    public static int[] block(Tower t, int x, int y, int z) {
        double dx = x + 0.5 - t.x(), dz = z + 0.5 - t.z(), r = Math.sqrt(dx * dx + dz * dz), ang = Math.atan2(dz, dx);
        if (r > REACH + 12) return null;
        // the Quantum Heart runs up the middle the whole way
        if (r < 1.6 && y >= BASE && y <= TIP) return new int[]{LAMP, 0};   // a core of living light
        if (r < 2.5 && y >= BASE && y <= TIP && !(y > BREAK_LOW && y < BREAK_HIGH)) return new int[]{HOST, MarshintineStarfall.S_QUANTUM_ORE};   // sheathed in quantum stone, bare across the break
        int bl = breakLow(t, ang), bh = breakHigh(t, ang);
        boolean broken = y > bl && y < bh;
        double R = radius(y);
        if (!broken && R > 0) {
            boolean nearBreak = (y > bl - 30 && y <= bl) || (y >= bh && y < bh + 30);
            if (nearBreak && MarshintineSky.noise(t.salt() + 13, ang * R / 6.0, y / 6.0) > 0.42) return r < R ? new int[]{0, 0} : null;   // holes and cracks round the break
            if (r < R) {
                if (r >= R - 3) {   // the wall
                    int fy = Math.floorMod(y, TURN);
                    boolean window = fy >= 14 && fy <= 24 && y > -40 && Math.abs(((ang * 6 / Math.PI) % 1 + 1) % 1 - 0.5) * r * Math.PI / 6 < 1.3;
                    if (window) return new int[]{GLASS, 0};
                    boolean arch = Math.abs(y - CONCOURSE_Y - 1 - 9) <= 9 && archOpen(ang, r, y);
                    if (arch) return new int[]{0, 0};
                    if (r >= R - 1) return new int[]{HOST, fy == 0 ? MarshintineSky.S_CHEVRON_LIT : fy == 1 || fy == TURN - 1 ? MarshintineEonTemples.S_GOLD_BLOCK : MarshintineEonTemples.S_MARBLE};
                    if (fy == 8 && Math.abs(((ang * 9 / Math.PI) % 1 + 1) % 1 - 0.5) * r * Math.PI / 9 < 0.8) return new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE};   // lamps on the inner face
                    return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
                }
                if (y <= BASE + 2) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};   // the floor of the root
                if (y > 860) return new int[]{HOST, MarshintineEonTemples.S_MARBLE};      // the needle is solid
                if (r >= R - 7) {   // the stair
                    if (phase(y) == step(ang)) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
                }
                boolean hall = y == CONCOURSE_Y;
                boolean gallery = Math.floorMod(y, TURN) == 0 && r >= R - 12 && y > BASE + 4;
                if (hall || gallery) {   // a floor, open where the stair comes up through it
                    int k = step(ang), p = phase(y);
                    boolean well = r >= R - 7 && Math.floorMod(p - k, TURN) >= 1 && Math.floorMod(p - k, TURN) <= 5;
                    if (!well) return new int[]{HOST, MarshintineEonTemples.S_MOSAIC};
                }
                return new int[]{0, 0};
            }
            if (rib(ang, r) && r < R + 4 + (y < -40 ? (-40 - y) * 0.3 : 0) && y < CROWN - 30) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};   // the buttress ribs
        }
        // the crown: eight gold spikes round the spire
        if (y >= CROWN && y <= CROWN + 34) {
            double Rc = radius(CROWN);
            if (rib(ang, r) && r >= Rc - 1 && r < Rc + 8 - (y - CROWN) * 0.22) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};
        }
        // the shards in the break
        if (y > BREAK_LOW - 20 && y < BREAK_HIGH + 20) for (double[] s : t.shards()) {
            double sx = x + 0.5 - s[0], sy = y + 0.5 - s[1], sz = z + 0.5 - s[2];
            if (Math.abs(sx) > 10 || Math.abs(sy) > 10 || Math.abs(sz) > 10) continue;
            double c1 = Math.cos(s[6]), s1 = Math.sin(s[6]), c2 = Math.cos(s[7]), s2 = Math.sin(s[7]);
            double u = sx * c1 + sz * s1, w = -sx * s1 + sz * c1;
            double v = sy * c2 - w * s2; w = sy * s2 + w * c2;
            double e = (u * u) / (s[3] * s[3]) + (v * v) / (s[4] * s[4]) + (w * w) / (s[5] * s[5]);
            if (e <= 1) {
                double layer = Math.abs(v) / s[4];
                if (s[8] < 0.25 && e < 0.25) return new int[]{HOST, MarshintineStarfall.S_QUANTUM_ORE};
                return new int[]{HOST, layer > 0.7 ? MarshintineSky.S_CHEVRON_LIT : MarshintineSky.unit(MarshintineSky.hash(t.salt(), x, y, z)) < 0.2 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineEonTemples.S_MARBLE};
            }
        }
        // the Concourse
        if (y <= CONCOURSE_Y && y > CONCOURSE_Y - 50 && r < CONCOURSE_R + 8 && r >= radius(y) - 0.01) {
            int[] col = concourse(t, x, z);
            if (col != null && y >= col[0] && y <= col[1]) {
                if (y == col[1]) return avenue(ang, r) ? new int[]{HOST, MarshintineEonTemples.S_MOSAIC} : new int[]{GRASS, 0};
                if (y >= col[1] - 3) return new int[]{DIRT, 0};
                return new int[]{STONE, 0};
            }
        }
        if (y > CONCOURSE_Y && y <= CONCOURSE_Y + 5 && r < CONCOURSE_R) {   // the lamp pillars along the avenues
            int[] lp = lampAt(t, x, z);
            if (lp != null) return y <= CONCOURSE_Y + 3 ? new int[]{HOST, MarshintineEonTemples.S_PILLAR} : y == CONCOURSE_Y + 4 ? new int[]{LAMP, 0} : null;
        }
        return null;
    }

    /** The four great doors: tall pointed arches facing along the avenues. */
    static boolean archOpen(double ang, double r, int y) {
        double q = ((ang / (Math.PI / 2)) % 1 + 1) % 1; q = Math.min(q, 1 - q);
        double off = q * Math.PI / 2 * r, dy = y - CONCOURSE_Y;
        return dy >= 1 && off <= 3.6 && dy <= 18 - off * off * 0.65;
    }

    static boolean avenue(double ang, double r) {
        double q = ((ang / (Math.PI / 2)) % 1 + 1) % 1; q = Math.min(q, 1 - q);
        return q * Math.PI / 2 * r <= 2.6;
    }

    /** A lamp pillar every 16 blocks down each side of each avenue. */
    static int[] lampAt(Tower t, int x, int z) {
        for (int a = 0; a < 4; a++) {
            double ux = Math.cos(a * Math.PI / 2), uz = Math.sin(a * Math.PI / 2);
            for (int d = 44; d < CONCOURSE_R - 6; d += 16) for (int s = -1; s <= 1; s += 2) {
                int px = t.x() + (int) Math.round(ux * d - uz * 4 * s), pz = t.z() + (int) Math.round(uz * d + ux * 4 * s);
                if (px == x && pz == z) return new int[]{px, pz};
            }
        }
        return null;
    }

    /** The Concourse's column: {bottom, top}, or null outside it. */
    static int[] concourse(Tower t, int x, int z) {
        double r = Math.hypot(x + 0.5 - t.x(), z + 0.5 - t.z());
        double edge = CONCOURSE_R * (0.95 + 0.06 * MarshintineSky.noise(t.salt() + 21, x / 13.0, z / 13.0));
        if (r >= edge) return null;
        double tt = r / edge;
        int top = CONCOURSE_Y - (tt > 0.9 ? (int) Math.round((tt - 0.9) * 20) : 0);
        int depth = 4 + (int) Math.round(34 * Math.pow(1 - tt * tt, 0.9) * (0.85 + 0.3 * MarshintineSky.noise(t.salt() + 23, x / 7.0, z / 7.0)));
        return new int[]{top - depth, top};
    }

    /** Builds the parts of the tower that fall in this chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        Tower t = tower(seed);
        if (t == null) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (x0 + 16 < t.x() - REACH - 12 || x0 > t.x() + REACH + 12 || z0 + 16 < t.z() - REACH - 12 || z0 > t.z() + REACH + 12) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            if (Math.hypot(x + 0.5 - t.x(), z + 0.5 - t.z()) > REACH + 12) continue;
            for (int y = Math.max(BASE, InfiniteChunkWorld.MIN_Y); y <= Math.min(TIP + 1, InfiniteChunkWorld.MAX_Y - 1); y++) {
                int[] b = block(t, x, y, z);
                if (b == null) continue;
                c.set(lx, y, lz, (byte) b[0]); c.setMeta(lx, y, lz, b[1]);
            }
            // flowers on the Concourse's grass
            int[] col = concourse(t, x, z);
            if (col != null && (c.get(lx, col[1], lz) & 0xFF) == GRASS && (c.get(lx, col[1] + 1, lz) & 0xFF) == 0 && MarshintineSky.unit(MarshintineSky.hash(t.salt(), x, 7, z)) < 0.05) {
                int k = (int) (MarshintineSky.unit(MarshintineSky.hash(t.salt(), x, 8, z)) * 4);
                c.set(lx, col[1] + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, col[1] + 1, lz, k == 0 ? 0 : k == 1 ? MarshintineStates114.F_BLUEBELLS : k == 2 ? MarshintineStates114.F_THISTLE : MarshintineStates114.F_GORSE);
            }
        }
        for (int y = Math.floorDiv(BASE, TURN) * TURN + TURN; y < CROWN; y += TURN) {   // the galleries stand at whole multiples of 40
            int[] p = galleryChest(t, y);
            if (p != null) chest(c, p, LOOT);
        }
        for (int[] p : crownChests(t)) chest(c, p, LOOT_CROWN);
        MarshintineEloyion.apply(c, t);   /* v0.1.110 the stone Eloyion and the Crown's Sky Forge */
    }

    static void chest(InfiniteChunkWorld.Chunk c, int[] p, String loot) {
        int lx = p[0] - c.cx * 16, lz = p[2] - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        c.set(lx, p[1], lz, (byte) CHEST); c.setMeta(lx, p[1], lz, 0);
        MarshintineLootEngine.registerLootChest(p[0], p[1], p[2], loot);
    }

    /** The Concourse's grass stays green whatever Sky biome lies under it (as on the FluxPlains). */
    public static void tint(long seed, int x, int z, float[] grass, float[] leaf) {
        Tower t = tower(seed);
        if (t == null) return;
        double r = Math.hypot(x + 0.5 - t.x(), z + 0.5 - t.z());
        double k = Math.max(0, Math.min(1, 1 - (r - CONCOURSE_R) / 12.0));
        if (k <= 0) return;
        for (int c = 0; c < 3; c++) { grass[c] += (MarshintineFluxPlains.GRASS_TINT[c] - grass[c]) * (float) k; leaf[c] += (MarshintineFluxPlains.LEAF_TINT[c] - leaf[c]) * (float) k; }
    }

    /** The wayfarer title near the tower, or null. */
    public static String[] title(long seed, double x, double y, double z) {
        Tower t = tower(seed);
        if (t == null) return null;
        double r = Math.hypot(x - t.x(), z - t.z());
        if (r < radius((int) Math.floor(y)) + 2 || (r < CONCOURSE_R && Math.abs(y - CONCOURSE_Y) < 40))
            return new String[]{"marshintine_tower", "The Shattered Tower of Marshintine", "From the highest cloud to the lowest rock"};
        return null;
    }
}
