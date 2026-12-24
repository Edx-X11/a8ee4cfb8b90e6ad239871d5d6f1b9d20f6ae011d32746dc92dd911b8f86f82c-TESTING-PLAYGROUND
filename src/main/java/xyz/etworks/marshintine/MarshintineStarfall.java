package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * v0.1.96 Starfall: sky isles struck by falling stars.
 *
 * <p>Some isles in the Sky were hit by meteors long ago. Every isle in the Starfall Barrens was hit, and about one
 * isle in seven anywhere else. A struck isle has:</p>
 * <ul>
 *   <li>a crater, with a scorched floor and a raised rim of thrown rock;</li>
 *   <li>the meteor's core half buried in the crater floor: Meteorite, veined with Astral Metal, Astral Gold and, deep
 *       inside, glowing Quantum ore;</li>
 *   <li>cracks running out from the crater through the whole isle;</li>
 *   <li>a trail of wreckage under it: lumps of meteorite and broken isle (stone, soil, turf) falling away down and
 *       out towards the lower isles, getting smaller as they go.</li>
 * </ul>
 * Only realms generated at version 153 or later get the strikes (the Sky's other land is unchanged).
 */
public final class MarshintineStarfall {
    private MarshintineStarfall() {}

    public static final int VERSION = 153;
    static final int HOST = MarshintineStates114.STONE_HOST;
    public static final int S_METEORITE = 100, S_SCORCHED = 101, S_ASTRAL_METAL_ORE = 102, S_ASTRAL_GOLD_ORE = 103, S_QUANTUM_ORE = 104;
    public static final int T_METEORITE = 175, T_SCORCHED = 176, T_ASTRAL_METAL = 177, T_ASTRAL_GOLD = 178, T_QUANTUM = 179;
    public static final int ASTRAL_METAL = 534, ASTRAL_GOLD = 535, QUANTUM_SHARD = 536, METEORITE = 537, SCORCHED_ROCK = 538;
    public static final int FIRST_ITEM = ASTRAL_METAL, LAST_ITEM = SCORCHED_ROCK;
    static final int GRASS = 1, DIRT = 2, STONE = 3;
    /** How far a strike's wreckage can reach sideways from its isle's centre. */
    static final int REACH = 120;

    /** Whether generation in the active realm includes the strikes. */
    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** One strike: where it hit, how big the crater is, the depth of its floor, and which way the wreckage falls. */
    public record Strike(MarshintineSky.Isle isle, int x, int z, int top, int bottom, int r, int floor, double dx, double dz, int fall, long salt) {
        public int coreR() { return Math.max(2, (int) Math.round(r / 3.4)); }
    }

    /** The strike on an isle, or null when it was spared. */
    public static Strike strike(MarshintineSky.Isle i) {
        if (i == null || i.r() < 12 || (i.x() == 0 && i.z() == 0)) return null;
        long h = MarshintineSky.hash(i.salt(), 77, 13, 5);
        boolean barrens = i.biome() == MarshintineSkyBiomes.STARFALL;
        if (!barrens && MarshintineSky.unit(h) >= 0.14) return null;
        double a = MarshintineSky.unit(MarshintineSky.mix(h + 1)) * Math.PI * 2, off = MarshintineSky.unit(MarshintineSky.mix(h + 2)) * i.r() * 0.35;
        int x = i.x() + (int) Math.round(Math.cos(a) * off), z = i.z() + (int) Math.round(Math.sin(a) * off);
        int[] col = MarshintineSky.column(i, x, z);
        if (col == null) { x = i.x(); z = i.z(); col = MarshintineSky.column(i, x, z); }
        if (col == null) return null;
        int r = Math.min(16, 6 + i.r() / 5 + (barrens ? 3 : 0));
        int floor = col[1] - (int) Math.round(r * 0.55);
        double d = MarshintineSky.unit(MarshintineSky.mix(h + 3)) * Math.PI * 2;
        int fall = 60 + (int) (MarshintineSky.unit(MarshintineSky.mix(h + 4)) * 90);
        return new Strike(i, x, z, col[1], col[0], r, floor, Math.cos(d), Math.sin(d), fall, MarshintineSky.mix(h + 5));
    }

    /** Every strike whose crater, cracks or wreckage could reach the block area. */
    public static List<Strike> strikesNear(long seed, int x0, int z0, int x1, int z1) {
        List<Strike> out = new ArrayList<>();
        int c = MarshintineSky.CELL;
        for (int cx = Math.floorDiv(x0 - REACH - MarshintineSky.MAX_R, c); cx <= Math.floorDiv(x1 + REACH + MarshintineSky.MAX_R, c); cx++)
            for (int cz = Math.floorDiv(z0 - REACH - MarshintineSky.MAX_R, c); cz <= Math.floorDiv(z1 + REACH + MarshintineSky.MAX_R, c); cz++)
                for (Strike s : cellStrikes(seed, cx, cz))
                    if (s.x() + REACH >= x0 && s.x() - REACH <= x1 && s.z() + REACH >= z0 && s.z() - REACH <= z1) out.add(s);
        return out;
    }

    /** The strikes in one cell of the isle grid, every layer, worked out once per realm (chunk generation asks often). */
    private static final java.util.concurrent.ConcurrentHashMap<Long, List<Strike>> CELLS = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile long cellSeed = Long.MIN_VALUE;
    static List<Strike> cellStrikes(long seed, int cx, int cz) {
        if (seed != cellSeed || CELLS.size() > 40000) { CELLS.clear(); cellSeed = seed; }
        return CELLS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> {
            List<Strike> l = new ArrayList<>();
            for (int layer = 0; layer < MarshintineSky.LAYERS; layer++) { Strike s = strike(MarshintineSky.isle(seed, cx, cz, layer)); if (s != null) l.add(s); }
            return l;
        });
    }

    /** Carves the strikes into one Sky chunk (called after the isles, trees and clouds are in place). */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Strike s : strikesNear(seed, x0, z0, x0 + 15, z0 + 15)) {
            crater(c, s);
            core(c, s);
            trail(c, s);
        }
    }

    /** The depth of the crater bowl below the impact top at a distance d (0 outside the bowl). */
    static double bowl(Strike s, double d) { return d >= s.r() ? 0 : (s.top() - s.floor()) * (1.0 - (d / s.r()) * (d / s.r())); }

    /** Whether a column lies in one of the cracks that run out from the crater. */
    static boolean crack(Strike s, int x, int z) {
        double dx = x - s.x(), dz = z - s.z(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < s.r() * 0.9 || d > s.isle().r() * 1.4) return false;
        int rays = 3 + (int) (MarshintineSky.unit(s.salt()) * 3);
        double ang = Math.atan2(dz, dx);
        for (int k = 0; k < rays; k++) {
            double ra = MarshintineSky.unit(MarshintineSky.mix(s.salt() + 11 + k)) * Math.PI * 2;
            double wobble = MarshintineSky.noise(s.salt() + 31 + k, d / 7.0, 0) * 0.18;
            double diff = Math.abs(Math.atan2(Math.sin(ang - ra - wobble), Math.cos(ang - ra - wobble)));
            double width = 0.7 + d / 40.0;
            if (diff < Math.PI / 2 && Math.sin(diff) * d < width) return true;
        }
        return false;
    }

    static void crater(InfiniteChunkWorld.Chunk c, Strike s) {
        MarshintineSky.Isle i = s.isle();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            double d = Math.hypot(x - s.x(), z - s.z());
            if (d > i.r() * 1.5 + 4) continue;
            int[] col = MarshintineSky.column(i, x, z);
            if (col == null) continue;
            int skyTop = col[1] + 14;   // trees and mountain tops too
            if (crack(s, x, z)) {   // split right through
                for (int y = col[0] - 2; y <= skyTop; y++) clear(c, lx, y, lz);
                continue;
            }
            long h = MarshintineSky.hash(s.salt(), x, 3, z);
            if (d < s.r()) {   // the bowl
                int floorY = s.top() - (int) Math.round(bowl(s, d) + MarshintineSky.noise(s.salt() + 5, x / 3.0, z / 3.0));
                floorY = Math.max(col[0] + 1, Math.min(surface(c, lx, lz, col), floorY));   // never heaped above the ground at the bowl's low edge
                for (int y = floorY + 1; y <= skyTop; y++) clear(c, lx, y, lz);
                for (int y = floorY; y >= Math.max(col[0], floorY - 2); y--) MarshintineSky.set(c, lx, y, lz, S_SCORCHED);
                if (MarshintineSky.unit(h) < 0.06 && floorY + 1 < InfiniteChunkWorld.MAX_Y) MarshintineSky.set(c, lx, floorY + 1, lz, S_METEORITE);   // shards on the floor
            } else if (d < s.r() * 1.5) {   // the rim: thrown rock heaped up
                double t = (d - s.r()) / (s.r() * 0.5);
                int heap = (int) Math.round((1.0 - t) * 3.0 + MarshintineSky.noise(s.salt() + 7, x / 2.5, z / 2.5) * 1.2);
                int topY = surface(c, lx, lz, col);
                for (int y = topY; y <= topY + heap; y++) MarshintineSky.set(c, lx, y, lz, MarshintineSky.unit(MarshintineSky.hash(s.salt(), x, y, z)) < 0.12 ? S_METEORITE : S_SCORCHED);
                for (int y = topY + heap + 1; y <= topY + heap + 3; y++) clear(c, lx, y, lz);   // flowers and grass burnt off
            } else if (d < s.r() * 2.1 && MarshintineSky.unit(h) < 0.5 * (1.0 - (d - s.r() * 1.5) / (s.r() * 0.6))) {   // scorch marks fading out
                int topY = surface(c, lx, lz, col);
                if (topY >= col[0]) { MarshintineSky.set(c, lx, topY, lz, S_SCORCHED); clear(c, lx, topY + 1, lz); }
            }
        }
    }

    /** The top solid block of a column as the chunk holds it now (cloud and plants ignored). */
    static int surface(InfiniteChunkWorld.Chunk c, int lx, int lz, int[] col) {
        for (int y = Math.min(InfiniteChunkWorld.MAX_Y - 1, col[1] + 2); y >= col[0]; y--) {
            int b = c.get(lx, y, lz) & 0xFF;
            if (b == GRASS || b == DIRT || b == STONE || b == 32 || b == 57 || b == 172 || b == MarshintineSky.COBALT_ORE || (b == HOST && c.meta(lx, y, lz) != MarshintineSky.S_CLOUD)) return y;
        }
        return col[1];
    }

    static void clear(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) 0); c.setMeta(lx, y, lz, 0);
    }

    /** The state of one block of meteorite at a depth (0 = surface .. 1 = centre). */
    static int rock(long salt, int x, int y, int z, double inner) {
        double u = MarshintineSky.unit(MarshintineSky.hash(salt, x, y, z));
        if (inner > 0.45 && u < 0.07) return S_QUANTUM_ORE;
        if (u < 0.17) return S_ASTRAL_METAL_ORE;
        if (u < 0.24) return S_ASTRAL_GOLD_ORE;
        if (inner < 0.2 && u > 0.7) return S_SCORCHED;   // the burnt crust
        return S_METEORITE;
    }

    static void core(InfiniteChunkWorld.Chunk c, Strike s) {
        int rc = s.coreR(), cy = s.floor() + rc / 3;
        for (int x = s.x() - rc; x <= s.x() + rc; x++) for (int z = s.z() - rc; z <= s.z() + rc; z++) {
            int lx = x - c.cx * 16, lz = z - c.cz * 16;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            for (int y = cy - rc; y <= cy + rc; y++) {
                double d = Math.sqrt((x - s.x()) * (x - s.x()) + (y - cy) * (y - cy) * 1.2 + (z - s.z()) * (z - s.z()));
                double lumpy = rc + 0.6 * MarshintineSky.noise(s.salt() + 19, x / 2.0 + y * 0.7, z / 2.0);
                if (d > lumpy || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) continue;
                MarshintineSky.set(c, lx, y, lz, rock(s.salt(), x, y, z, 1.0 - d / Math.max(1, lumpy)));
            }
        }
    }

    /** Where the wreckage trail is at step k: {x, y, z, radius}. */
    public static double[] trailPoint(Strike s, int k) {
        double t = k * 4.5;
        if (t > s.fall()) return null;
        long h = MarshintineSky.hash(s.salt(), k, 41, 0);
        double side = (MarshintineSky.unit(h) - 0.5) * (4 + t * 0.12), lift = (MarshintineSky.unit(MarshintineSky.mix(h + 1)) - 0.5) * 6;
        double x = s.x() + s.dx() * (s.r() + t * 0.55) - s.dz() * side, z = s.z() + s.dz() * (s.r() + t * 0.55) + s.dx() * side;
        double y = s.bottom() - 4 - t + lift;
        double rad = 0.8 + 2.8 * (1.0 - t / s.fall()) * (0.6 + 0.6 * MarshintineSky.unit(MarshintineSky.mix(h + 2)));
        return new double[]{x, y, z, rad};
    }

    /** The lumps at step k: the main one and up to three smaller ones knocked off around it. */
    static List<double[]> trailLumps(Strike s, int k) {
        List<double[]> out = new ArrayList<>();
        double[] p = trailPoint(s, k);
        if (p == null) return null;
        out.add(p);
        int extra = (int) (MarshintineSky.unit(MarshintineSky.hash(s.salt(), k, 47, 0)) * 4);
        for (int j = 0; j < extra; j++) {
            long h = MarshintineSky.hash(s.salt(), k, 53, j);
            double a = MarshintineSky.unit(h) * Math.PI * 2, d = 2.5 + MarshintineSky.unit(MarshintineSky.mix(h + 1)) * (3 + k * 0.25);
            out.add(new double[]{p[0] + Math.cos(a) * d, p[1] + (MarshintineSky.unit(MarshintineSky.mix(h + 2)) - 0.5) * 6, p[2] + Math.sin(a) * d,
                    Math.max(0.6, p[3] * (0.3 + 0.35 * MarshintineSky.unit(MarshintineSky.mix(h + 3))))});
        }
        return out;
    }

    static void trail(InfiniteChunkWorld.Chunk c, Strike s) {
        for (int k = 0; ; k++) {
            List<double[]> lumps = trailLumps(s, k);
            if (lumps == null) break;
            for (int q = 0; q < lumps.size(); q++) lump(c, s, k * 8 + q, lumps.get(q));
        }
    }

    static void lump(InfiniteChunkWorld.Chunk c, Strike s, int k, double[] p) {
        {
            int r = (int) Math.ceil(p[3]);
            if (p[0] + r < c.cx * 16 || p[0] - r > c.cx * 16 + 15 || p[2] + r < c.cz * 16 || p[2] - r > c.cz * 16 + 15) return;
            boolean isleChunk = MarshintineSky.unit(MarshintineSky.hash(s.salt(), k, 43, 0)) < 0.4;   // a broken piece of the isle, not the star
            int topY = (int) Math.floor(p[1] + p[3]);
            for (int x = (int) Math.floor(p[0] - r); x <= (int) Math.ceil(p[0] + r); x++) for (int z = (int) Math.floor(p[2] - r); z <= (int) Math.ceil(p[2] + r); z++) {
                int lx = x - c.cx * 16, lz = z - c.cz * 16;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                for (int y = (int) Math.floor(p[1] - r); y <= topY; y++) {
                    if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) continue;
                    double d = lumpDist(s, k, p, x, y, z);
                    if (d > 0) continue;
                    if (c.get(lx, y, lz) != 0) continue;   // never cuts into an isle it passes
                    if (isleChunk) {   // turf on top, a little soil, stone under
                        int b = lumpDist(s, k, p, x, y + 1, z) > 0 ? GRASS : lumpDist(s, k, p, x, y + 2, z) > 0 ? DIRT : STONE;
                        if (b == GRASS && y + 1 < InfiniteChunkWorld.MAX_Y && c.get(lx, y + 1, lz) != 0) b = DIRT;
                        c.set(lx, y, lz, (byte) b); c.setMeta(lx, y, lz, 0);
                    } else MarshintineSky.set(c, lx, y, lz, rock(s.salt(), x, y, z, Math.min(1.0, -d / Math.max(1, p[3]))));
                }
            }
        }
    }

    /** How far a block lies outside a lump (negative inside: how deep). */
    static double lumpDist(Strike s, int k, double[] p, int x, int y, int z) {
        double dx = x + 0.5 - p[0], dy = (y + 0.5 - p[1]) * 1.3, dz = z + 0.5 - p[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz) - (p[3] + 0.3 * MarshintineSky.noise(s.salt() + k, x * 0.9, z * 0.9 + y));
    }

    // ------------------------------------------------------------------ blocks

    public static boolean is(int meta) { return meta >= S_METEORITE && meta <= S_QUANTUM_ORE; }

    public static int[] cubeTile(int meta, int dir) {
        int t = switch (meta) {
            case S_METEORITE -> T_METEORITE; case S_SCORCHED -> T_SCORCHED; case S_ASTRAL_METAL_ORE -> T_ASTRAL_METAL;
            case S_ASTRAL_GOLD_ORE -> T_ASTRAL_GOLD; case S_QUANTUM_ORE -> T_QUANTUM; default -> -1;
        };
        return t < 0 ? null : MarshintineAtlasExt.tile(t);
    }

    public static int dropFor(int meta) {
        return switch (meta) {
            case S_METEORITE -> METEORITE; case S_SCORCHED -> SCORCHED_ROCK; case S_ASTRAL_METAL_ORE -> ASTRAL_METAL;
            case S_ASTRAL_GOLD_ORE -> ASTRAL_GOLD; case S_QUANTUM_ORE -> QUANTUM_SHARD; default -> 0;
        };
    }

    /** Quantum ore glows. */
    public static int lightAs(int meta) { return meta == S_QUANTUM_ORE ? MarshintineGameApp.TORCH : 0; }

    /** All of it digs like stone. */
    public static int mineAs(int id, int meta) { return (id & 0xFF) == HOST && is(meta) ? 3 : -1; }

    /** Scorched rock with any pickaxe, meteorite with slate, the astral ores with iron, Quantum with rose crystal. */
    public static int requiredTier(int meta) {
        return switch (meta) {
            case S_SCORCHED -> 1; case S_METEORITE -> 2; case S_ASTRAL_METAL_ORE, S_ASTRAL_GOLD_ORE -> 3; case S_QUANTUM_ORE -> 4; default -> 0;
        };
    }

    // ------------------------------------------------------------------ art

    static int px(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int col(int base, int g, int spread) { return MarshintineSky.col(base, g, spread); }

    /** Charcoal-black stone with a glassy crust: rust-brown flecks and a few bright metal grains. */
    static int[] meteorite() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 61), v = col(0x2E2A2E, g, 9);
            if (g > 29) v = 0xFF8A8C98;            // metal grains
            else if (g < 3) v = 0xFF6A3A24;        // rust
            else if ((x + y * 3) % 13 == 0) v = 0xFF1A181C;   // pits
            t[y * 16 + x] = v;
        }
        return t;
    }
    /** Burnt isle stone: grey-brown, cracked dark, a few dull embers. */
    static int[] scorched() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 62), v = col(0x4C4642, g, 11);
            boolean crack = (x == (y * 7 / 5 + 3) % 16) || (y == (x * 3 / 4 + 9) % 16 && x % 3 != 0);
            if (crack) v = 0xFF242020;
            else if (g > 30) v = 0xFF9A4A22;
            t[y * 16 + x] = v;
        }
        return t;
    }
    static int[] astralOre(int gem, int hi, boolean star) {
        int[] t = meteorite();
        int[][] spots = {{3, 3}, {11, 2}, {7, 7}, {2, 11}, {12, 11}, {8, 13}};
        for (int[] s : spots) {
            if (star) { t[s[1] * 16 + s[0]] = hi; for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) { int x = s[0] + o[0], y = s[1] + o[1]; if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = gem; } }
            else for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) t[(s[1] + dy) * 16 + s[0] + dx] = dx + dy == 0 ? hi : gem;
        }
        return t;
    }
    static int[] quantumOre() {
        int[] t = meteorite();
        int[][] spots = {{2, 2}, {10, 3}, {6, 8}, {12, 10}, {3, 12}};
        for (int k = 0; k < spots.length; k++) {
            int c = k % 2 == 0 ? 0xFF3CF0E8 : 0xFFE048F0, hi = k % 2 == 0 ? 0xFFD8FFFC : 0xFFFFD8FF;
            int[] s = spots[k];
            for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) t[(s[1] + dy) * 16 + s[0] + dx] = dx == 1 && dy == 0 ? hi : c;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_METEORITE, meteorite());
        MarshintinePumpkins.put(sheet, w, cell, T_SCORCHED, scorched());
        MarshintinePumpkins.put(sheet, w, cell, T_ASTRAL_METAL, astralOre(0xFF8FB0E8, 0xFFEAF4FF, false));
        MarshintinePumpkins.put(sheet, w, cell, T_ASTRAL_GOLD, astralOre(0xFFE6C86A, 0xFFFFF6D0, true));
        MarshintinePumpkins.put(sheet, w, cell, T_QUANTUM, quantumOre());
    }

    /** Item icons: a blue-silver lump, a star-shaped gold nugget, a two-coloured shard, and the two blocks. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == ASTRAL_METAL || id == ASTRAL_GOLD) {
            boolean gold = id == ASTRAL_GOLD;
            int a = gold ? 0xFFC8A040 : 0xFF6E88B8, b = gold ? 0xFFF4DC80 : 0xFFAFC8F0, c = 0xFFFFFFFF;
            for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) {
                double dx = x - 7.5, dy = y - 7.5, ang = Math.atan2(dy, dx), rr = Math.hypot(dx, dy);
                double edge = gold ? 3.4 + 2.6 * Math.abs(Math.cos(ang * 2.5)) : 5.2 + 0.8 * Math.sin(ang * 3 + 1);
                if (rr > edge) continue;
                t[y * 16 + x] = (x + y) % 6 == 0 && rr < edge - 1 ? c : dx + dy < 0 ? b : a;
            }
            return t;
        }
        if (id == QUANTUM_SHARD) {
            for (int y = 1; y < 15; y++) for (int x = 4; x < 12; x++) {
                int half = Math.min(y - 1, 14 - y) / 2 + 1;
                if (Math.abs(x - 7.5) > half) continue;
                t[y * 16 + x] = x < 8 ? (y % 4 == 0 ? 0xFFD8FFFC : 0xFF3CF0E8) : (y % 4 == 2 ? 0xFFFFD8FF : 0xFFE048F0);
            }
            return t;
        }
        int[] face = id == METEORITE ? meteorite() : id == SCORCHED_ROCK ? scorched() : null;
        if (face == null) return null;
        for (int y = 1; y < 15; y++) for (int x = 1; x < 15; x++) t[y * 16 + x] = face[y * 16 + x];
        for (int i = 1; i < 15; i++) { t[16 + i] = 0xFF000000 | (MarshintineSky.shade(t[16 + i], 1.2f) & 0xFFFFFF); t[14 * 16 + i] = 0xFF000000 | (MarshintineSky.shade(t[14 * 16 + i], 0.7f) & 0xFFFFFF); }
        return t;
    }
}
