package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.73: the Lopan Isles, from Māddie's original handbook ("Lopan Island is off the coast, a quiet kingdom";
 * "relaxing hot springs"; "purified water from the Fountain of Elders is rare and valuable"). Written from scratch.
 *
 * <p>Out in the temperate and warm seas lie small archipelagos: three to five green isles with soft hills, white
 * beaches and turquoise shallows between them. Rose trees and wild flowers grow on them, and <b>hot springs</b> steam on
 * their slopes: round pools rimmed with calcite with a vent at the bottom. Bathe in one and your wounds close.</p>
 *
 * <p>On the largest isle of each archipelago stands a <b>Fountain of Elders</b>: a platform and basin of carved elder
 * stone round a lit pillar. Fill a Glass Vial from its water for <b>Purified Water</b>: drinking it heals you fully and
 * clears poison.</p>
 *
 * <p>New realms only ({@link #GEN_VERSION}).</p>
 */
public final class MarshintineLopan {
    private MarshintineLopan() {}

    public static final int GEN_VERSION = 144;
    public static final int CELL = 640;
    public static final int S_ELDER = 63, S_VENT = 64, T_ELDER = 133, T_VENT = 134;
    public static final int PURIFIED_WATER = 465, ELDER_STONE = 466, GLASS_VIAL = 300;
    static final long S_ARCH = 0x4C4F5031L, S_HILL = 0x4C4F5032L;
    static final int SEA = InfiniteChunkWorld.SEA_LEVEL;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.preset == 0; }

    public record Isle(int x, int z, double r, double hmax) { }
    public record Spring(int x, int z, int r, int isle) { }
    public record Archipelago(int cx, int cz, List<Isle> isles, List<Spring> springs, int fx, int fz) { }

    static final Map<Long, Archipelago> CACHE = new ConcurrentHashMap<>();
    static final Archipelago NONE = new Archipelago(0, 0, List.of(), List.of(), 0, 0);

    /** The archipelago of a cell (or none): only in open, temperate-to-warm sea, about two cells in five. */
    public static Archipelago at(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        long key = (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL) ^ seed * 31;
        Archipelago a = CACHE.get(key);
        if (a != null) return a == NONE ? null : a;
        a = build(seed, gx, gz, s);
        if (CACHE.size() > 4096) CACHE.clear();
        CACHE.put(key, a == null ? NONE : a);
        return a;
    }

    static Archipelago build(long seed, int gx, int gz, MarshintineWorldgenSettings s) {
        long h = hash(seed ^ S_ARCH, gx, gz);
        if (Math.floorMod(h, 5) >= 2) return null;
        int cx = gx * CELL + 160 + (int) Math.floorMod(h >> 8, CELL - 320), cz = gz * CELL + 160 + (int) Math.floorMod(h >> 20, CELL - 320);
        if (MarshintineTerrainGen.continentalness(seed, cx, cz, s) > s.coastThreshold - 0.12) return null;   // open sea only
        if (MarshintineTerrainGen.oceanTemperature(seed, cx, cz) < 0.15) return null;                          // temperate and warm seas only (no icebergs nearby)
        Random r = new Random(h);
        int n = 3 + r.nextInt(3);
        List<Isle> isles = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double ang = r.nextDouble() * Math.PI * 2, dist = i == 0 ? 0 : 55 + r.nextDouble() * 85;
            double rad = i == 0 ? 42 + r.nextInt(16) : 20 + r.nextInt(18);
            isles.add(new Isle(cx + (int) (Math.cos(ang) * dist), cz + (int) (Math.sin(ang) * dist), rad, i == 0 ? 14 + r.nextInt(6) : 6 + r.nextInt(8)));
        }
        List<Spring> springs = new ArrayList<>();
        for (int i = 0; i < isles.size(); i++) {
            Isle is = isles.get(i);
            if (is.hmax < 8) continue;
            int k = 1 + (i == 0 ? 1 : 0);
            for (int j = 0; j < k; j++) {
                double ang = r.nextDouble() * Math.PI * 2, d = is.r * (0.35 + r.nextDouble() * 0.2);
                springs.add(new Spring(is.x + (int) (Math.cos(ang) * d), is.z + (int) (Math.sin(ang) * d), 2 + r.nextInt(2), i));
            }
        }
        Isle main = isles.get(0);
        double fa = r.nextDouble() * Math.PI * 2;
        int fx = main.x + (int) (Math.cos(fa) * main.r * 0.18), fz = main.z + (int) (Math.sin(fa) * main.r * 0.18);
        return new Archipelago(cx, cz, isles, springs, fx, fz);
    }

    static double smooth(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** Height of the isles and their shallows at a column, or -infinity where there are none. */
    public static double height(long seed, int wx, int wz, MarshintineWorldgenSettings s) {
        if (!on(s)) return Double.NEGATIVE_INFINITY;
        int gx = Math.floorDiv(wx, CELL), gz = Math.floorDiv(wz, CELL);
        double best = Double.NEGATIVE_INFINITY;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            Archipelago a = at(seed, gx + ox, gz + oz, s);
            if (a == null) continue;
            for (Isle is : a.isles) {
                double d = Math.hypot(wx - is.x, wz - is.z);
                if (d > is.r + 40) continue;
                double wob = noise2(seed ^ S_ARCH, wx / 23.0, wz / 23.0) * is.r * 0.18;
                double R = is.r + wob, h;
                if (d < R) {
                    double t = d / R;
                    h = SEA + 1 + is.hmax * Math.pow(1 - t * t, 1.4) + fbm2(seed ^ S_HILL, wx, wz, 26, 2) * 2.2 * (1 - t);
                } else h = SEA + 1 - (d - R) * 0.45;   // long turquoise shallows
                if (h > best) best = h;
            }
        }
        return best;
    }

    /** {type, centreX, centreZ, radius, baseY} of the spring or fountain this column belongs to, or null. type 0 spring, 1 fountain. */
    static int[] feature(long seed, int wx, int wz, MarshintineWorldgenSettings s) {
        int gx = Math.floorDiv(wx, CELL), gz = Math.floorDiv(wz, CELL);
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            Archipelago a = at(seed, gx + ox, gz + oz, s);
            if (a == null) continue;
            if (Math.abs(wx - a.fx) <= 6 && Math.abs(wz - a.fz) <= 6) return new int[]{1, a.fx, a.fz, 4, (int) Math.floor(height(seed, a.fx, a.fz, s))};
            for (Spring sp : a.springs) if (Math.hypot(wx - sp.x, wz - sp.z) <= sp.r + 1.6) return new int[]{0, sp.x, sp.z, sp.r, (int) Math.floor(height(seed, sp.x, sp.z, s))};
        }
        return null;
    }

    /**
     * Shapes the hot springs and the Fountain of Elders on a Lopan column, then flowers and isle trees. True when the
     * column is handled.
     */
    static boolean decor(InfiniteChunkWorld.Chunk c, long seed, BiomeProvider.Biome b, int wx, int surf, int wz, int lx, int lz, Random rng, MarshintineWorldgenSettings s) {
        if (b != BiomeProvider.Biome.LOPAN_ISLES) return false;
        int[] f = feature(seed, wx, wz, s);
        if (f != null) {
            int dx = wx - f[1], dz = wz - f[2], base = f[4];
            if (base + 6 >= InfiniteChunkWorld.MAX_Y || base < SEA) return true;
            if (f[0] == 0) spring(c, lx, lz, Math.hypot(dx, dz), f[3], base, dx == 0 && dz == 0);
            else fountain(c, lx, lz, dx, dz, base);
            return true;
        }
        byte ground = c.get(lx, surf, lz);
        if (ground != 1 || c.get(lx, surf + 1, lz) != 0) return true;
        if (lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12 && rng.nextInt(55) == 0) { roseTree(c, lx, surf, lz, rng); return true; }
        int r = rng.nextInt(100);
        if (r < 6) { c.set(lx, surf + 1, lz, (byte) 9); }                                                                                          // wild roses
        else if (r < 10) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, surf + 1, lz, MarshintineStates114.F_BLUEBELLS); }
        else if (r < 13) { c.set(lx, surf + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, surf + 1, lz, MarshintineStates114.F_GORSE); }
        else if (r < 16) c.set(lx, surf + 1, lz, (byte) 100);
        return true;
    }

    static void clearAbove(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int n) { for (int i = 0; i < n; i++) c.set(lx, y + i, lz, (byte) 0); }

    /** A round pool two deep with a vent in the middle, rimmed with calcite at the pool's level. */
    static void spring(InfiniteChunkWorld.Chunk c, int lx, int lz, double d, int r, int base, boolean centre) {
        int stone = MarshintineStates114.STONE_HOST;
        if (d <= r + 0.4) {
            for (int y = base - 3; y <= base - 2; y++) { c.set(lx, y, lz, (byte) stone); c.setMeta(lx, y, lz, MarshintineStates114.S_CALCITE); }
            if (centre) c.setMeta(lx, base - 2, lz, S_VENT);
            c.set(lx, base - 1, lz, (byte) MarshintineGameApp.WATER); c.set(lx, base, lz, (byte) MarshintineGameApp.WATER);
            clearAbove(c, lx, base + 1, lz, 6);
        } else {   // the rim
            for (int y = base - 3; y <= base; y++) if (c.get(lx, y, lz) == 0 || y == base) { c.set(lx, y, lz, (byte) stone); c.setMeta(lx, y, lz, MarshintineStates114.S_CALCITE); }
            clearAbove(c, lx, base + 1, lz, 6);
        }
    }

    /** A 9 x 9 platform of elder stone, a basin ring round a 5 x 5 pool, and a pillar with a lamp in the middle. */
    static void fountain(InfiniteChunkWorld.Chunk c, int lx, int lz, int dx, int dz, int base) {
        int stone = MarshintineStates114.STONE_HOST, ax = Math.abs(dx), az = Math.abs(dz), ring = Math.max(ax, az);
        if (ring > 4) {   // a level terrace of grass round it, with a chequered path of elder stone
            for (int y = base - 2; y < base; y++) if (c.get(lx, y, lz) == 0) c.set(lx, y, lz, (byte) 2);
            if (ring == 5 && (ax + az) % 2 == 0) { c.set(lx, base, lz, (byte) stone); c.setMeta(lx, base, lz, S_ELDER); }
            else { c.set(lx, base, lz, (byte) 1); c.setMeta(lx, base, lz, 0); }
            clearAbove(c, lx, base + 1, lz, 6);
            return;
        }
        for (int y = base - 3; y <= base; y++) { c.set(lx, y, lz, (byte) stone); c.setMeta(lx, y, lz, S_ELDER); }
        clearAbove(c, lx, base + 1, lz, 8);
        if (ring == 3) { c.set(lx, base + 1, lz, (byte) stone); c.setMeta(lx, base + 1, lz, S_ELDER); }                 // the basin wall
        else if (ring <= 2 && !(ax == 0 && az == 0)) c.set(lx, base + 1, lz, (byte) MarshintineGameApp.WATER);          // the pool, on elder stone
        if (ax == 0 && az == 0) {
            for (int y = base + 1; y <= base + 3; y++) { c.set(lx, y, lz, (byte) stone); c.setMeta(lx, y, lz, S_ELDER); }
            c.set(lx, base + 4, lz, MarshintineGameApp.CRYSTAL_LAMP);
        }
        if (ring == 4 && ax == 4 && az == 4) c.set(lx, base + 1, lz, MarshintineGameApp.LANTERN);                     // lanterns at the corners
    }

    /** An isle tree: a slim trunk and a rounded crown, set apart in the grass. */
    static void roseTree(InfiniteChunkWorld.Chunk c, int lx, int surf, int lz, Random rng) {
        int h = 4 + rng.nextInt(2);
        for (int i = 1; i <= h; i++) c.set(lx, surf + i, lz, (byte) MarshintineGameApp.LOG);
        int top = surf + h;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 2; dy++) {
            int x = lx + dx, z = lz + dz, y = top + dy;
            if (dx * dx + dz * dz + dy * dy * 1.5 > 6.2 || x < 0 || x > 15 || z < 0 || z > 15) continue;
            if (c.get(x, y, z) == 0) c.set(x, y, z, (byte) MarshintineGameApp.LEAVES);
        }
    }

    // ---- in play -------------------------------------------------------------------------------------------------
    /** Is this water the Fountain of Elders' (elder stone right beneath it)? */
    public static boolean fountainWater(InfiniteChunkWorld w, int x, int y, int z) {
        return (w.getBlockIfLoaded(x, y, z) & 0xFF) == MarshintineGameApp.WATER && (w.getBlockIfLoaded(x, y - 1, z) & 0xFF) == MarshintineStates114.STONE_HOST && w.getMeta(x, y - 1, z) == S_ELDER;
    }

    /** Seconds in a hot spring per health point healed. */
    public static final float SPRING_HEAL_SECONDS = 2.0f;

    // ---- textures ------------------------------------------------------------------------------------------------
    /** Elder stone: pale grey-green ashlar with a carved knot of interlaced loops in each block. */
    public static int[] elder16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = MarshintineOldKeeps.shade(0xFFB5BFB0, 0.9f + MarshintineOldKeeps.grain(x, y, 0xE1D) / 260f);
            if (x == 0 || y == 0) c = MarshintineOldKeeps.shade(c, 0.78f);
            if (x == 15 || y == 15) c = MarshintineOldKeeps.shade(c, 1.08f);
            double dx = x - 7.5, dy = y - 7.5, rr = Math.hypot(dx, dy);
            double a1 = Math.hypot(dx - 2.2, dy) - 3.0, a2 = Math.hypot(dx + 2.2, dy) - 3.0, a3 = Math.hypot(dx, dy - 2.2) - 3.0, a4 = Math.hypot(dx, dy + 2.2) - 3.0;
            boolean groove = Math.abs(a1) < 0.5 || Math.abs(a2) < 0.5 || Math.abs(a3) < 0.5 || Math.abs(a4) < 0.5;
            if (groove && rr < 6.5) c = MarshintineOldKeeps.shade(0xFF7E8A7C, 0.95f);
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** A spring vent: calcite stained ochre and rust round a dark mouth. */
    public static int[] vent16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            int c;
            if (d < 2.2) c = 0xFF2A2420;
            else if (d < 4.5) c = MarshintineOldKeeps.shade(0xFFC9772E, 0.85f + (float) (d / 20));
            else if (d < 6.5) c = MarshintineOldKeeps.shade(0xFFE0B46A, 0.92f + MarshintineOldKeeps.grain(x, y, 0x7E1) / 300f);
            else c = MarshintineOldKeeps.shade(0xFFEFEADC, 0.9f + MarshintineOldKeeps.grain(x, y, 0x7E2) / 260f);
            t[y * 16 + x] = c;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_ELDER, elder16());
        MarshintinePumpkins.put(sheet, w, cell, T_VENT, vent16());
    }

    public static int[] cubeTile(int meta, int dir) {
        if (meta == S_ELDER) return MarshintineAtlasExt.tile(T_ELDER);
        if (meta == S_VENT) return dir == 0 ? MarshintineAtlasExt.tile(T_VENT) : MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_CALCITE);
        return null;
    }

    public static int dropFor(int meta) { return meta == S_ELDER ? ELDER_STONE : meta == S_VENT ? MarshintineStates114.CALCITE : 0; }

    public static int[] icon16(int id) {
        int[] c = new int[256];
        if (id == ELDER_STONE) { MarshintineAtlasExt.cube(c, elder16(), elder16()); return c; }
        if (id == PURIFIED_WATER) {   // a slim vial of clear, faintly glowing water with a cork
            for (int y = 2; y < 15; y++) for (int x = 4; x < 12; x++) {
                boolean neck = y < 6, in = neck ? (x >= 6 && x <= 9) : (Math.hypot(x - 7.5, y - 10) < 4.4);
                if (!in) continue;
                boolean rim = neck ? (x == 6 || x == 9) : Math.hypot(x - 7.5, y - 10) > 3.4;
                int col = rim ? 0xFFDCEFF4 : y < 7 ? 0x00000000 : ((x + y) % 4 == 0 ? 0xFFF4FFFF : 0xFFB8F0FA);
                if (y < 3) col = 0xFF9A6A3A;   // cork
                if (col != 0) c[y * 16 + x] = col;
            }
            c[9 * 16 + 6] = 0xFFFFFFFF; c[11 * 16 + 9] = 0xFFFFFFFF;   // sparkles
            return c;
        }
        return null;
    }
}
