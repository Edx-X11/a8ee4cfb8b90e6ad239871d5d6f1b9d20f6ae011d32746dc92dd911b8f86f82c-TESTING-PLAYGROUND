package xyz.etworks.marshintine;

import java.util.*;

/**
 * v0.1.94 The Sky Opens: the Sky, a fourth dimension of floating isles.
 *
 * <p>Reached through a Sky Gate ({@link MarshintineSkyGate}): a ruined Sky Brick ring, mended and woken with a Sky Key. The
 * Sky is open air from Y 900 down to its lowest isles near Y -100, and below that nothing at all: fall off the bottom
 * and you drop out of the Sky onto the Highlands, gently.</p>
 *
 * <p><b>The isles</b> sit in sixteen loose layers, one every 62 blocks from about Y -80 to Y 850, on a 112-block grid
 * with about half the cells filled. They are made of the Highlands' own grass, dirt and stone, rolling a little on
 * top, with a tapering underside hanging below like a root. The stone holds two ores of the Sky's own, blue Zephyrite
 * and glowing Sunshard, besides cobalt. Each isle takes the biome it floats in ({@link MarshintineSkyBiomes}: 24 of
 * them, their grass and leaves blending colour into each other); mountain biomes raise their isles into peaks up to
 * 230 blocks high with snow on top, wet biomes spill streams off their edges into cloud pools far below, and banks of
 * cloud drift between the isles (soft: landing on a cloud does no harm).</p>
 *
 * <p>The Sky's own blocks are Smooth Stone states 90 to 99 and terrain tiles 164 to 174; its chunks are saved in
 * {@code realms/<name>_<seed>/dimensions/the_sky/region}.</p>
 */
public final class MarshintineSky {
    private MarshintineSky() {}

    public static final int SKY = 3;
    /** True while the Sky is the loaded dimension (the mesher's grass and leaf tint follows the Sky's biomes then). */
    public static volatile boolean active = false;
    public static final String DIR = "the_sky";
    public static final int TOP = 900, LOWEST = -100, FALL_Y = -170;
    /** v0.1.103: above the clouds the sun never sets. The Sky keeps this sun phase (late morning); the realm's clock runs on. */
    public static final float DAY_PHASE = 0.06f;
    /** v0.1.130: the Sky's light and air. It is always day up here, so the sun is softened and the sky a deeper blue
     *  than the Highlands' noon, which with the white cloud floor was glaring. */
    public static final float LIGHT = 0.80f;
    /** v0.1.130: the drifting cloud layer below the isles is shaded down further still: it was the brightest thing on screen. */
    public static final float CLOUD_LIGHT = 0.70f;
    public static final float FOG_R = 0.50f, FOG_G = 0.62f, FOG_B = 0.82f;
    /** The Sky's fog/sky colour; ex is how much open sky the camera sees (0 under a roof, 1 in the open). */
    public static float[] fog(float ex) {
        float cr = 6f / 255f, cg = 6f / 255f, cb = 10f / 255f, e = Math.max(0f, Math.min(1f, ex));
        return new float[]{cr + (FOG_R - cr) * e, cg + (FOG_G - cg) * e, cb + (FOG_B - cb) * e};
    }
    public static float sunPhase(int dimension, float phase) { return dimension == SKY ? DAY_PHASE : phase; }
    static final int CELL = 112, LAYERS = 16, LAYER_STEP = 62, LAYER_BASE = -80, MAX_R = 72;

    static final int HOST = MarshintineStates114.STONE_HOST;
    public static final int S_SKY_BRICK = 90, S_CRACKED_SKY_BRICK = 91, S_CHEVRON = 92, S_ZEPHYRITE_ORE = 93, S_SUNSHARD_ORE = 94,
            S_SKYROOT_LOG = 95, S_SKYROOT_LEAVES = 96, S_SKYROOT_PLANKS = 97, S_CLOUD = 98, S_CHEVRON_LIT = 99;
    public static final int T_SKY_BRICK = 164, T_CRACKED_BRICK = 165, T_CHEVRON = 166, T_CHEVRON_LIT = 167, T_ZEPHYRITE = 168,
            T_SUNSHARD = 169, T_LOG_SIDE = 170, T_LOG_TOP = 171, T_LEAVES = 172, T_PLANKS = 173, T_CLOUD = 174;
    public static final int ZEPHYRITE = 526, SUNSHARD = 527, SKY_BRICK = 528, SKY_KEY = 529, SKYROOT_LOG = 530,
            SKYROOT_PLANKS = 531, CLOUD = 532, CRACKED_SKY_BRICK = 533;
    static final int GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, WATER = 6, SNOW = 32, BLOSSOM_LEAVES = 97, FERN = 100, COBALT_ORE = 83;

    // ------------------------------------------------------------------ the isles

    /** One isle: centre, top, radius, how deep its root hangs, and a salt for its noise. */
    public record Isle(int x, int z, int top, int r, int depth, long salt, int biome, int peak, int rise) {
        /** v0.1.103: a Crokelin (a tall, sheer isle of a Crokelin field) when its terraced top rises above its rim. */
        public boolean crokelin() { return rise > 0; }
    }

    static long mix(long v) { v ^= v >>> 33; v *= 0xff51afd7ed558ccdL; v ^= v >>> 33; v *= 0xc4ceb9fe1a85ec53L; v ^= v >>> 33; return v; }
    static long hash(long seed, long a, long b, long c) { return mix(seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (c * 0x165667B19E3779F9L)); }
    static double unit(long h) { return ((h >>> 11) & 0xFFFFF) / (double) 0xFFFFF; }

    /** The isle in one cell of one layer, or null when the cell is empty. */
    public static Isle isle(long seed, int cx, int cz, int layer) {
        long h = hash(seed ^ 0x5C1E5L, cx, cz, layer);
        boolean home = cx == 0 && cz == 0 && layer == 7;   // there is always an isle over the world's middle
        double crok = home ? 0 : MarshintineCrokelins.strength(seed, cx * CELL + CELL / 2, cz * CELL + CELL / 2);   /* v0.1.103 the Crokelin fields */
        boolean ck = MarshintineCrokelins.in(crok);
        if (ck && !MarshintineCrokelins.layerGrows(layer)) return null;
        if (!home && unit(h) > (ck ? MarshintineCrokelins.density(crok) : 0.52)) return null;
        int x = cx * CELL + 16 + (int) (unit(mix(h + 1)) * (CELL - 32)), z = cz * CELL + 16 + (int) (unit(mix(h + 2)) * (CELL - 32));
        int top = LAYER_BASE + layer * LAYER_STEP + (int) (unit(mix(h + 3)) * 40);
        if (!home && MarshintineShatteredTower.distance(seed, x, z) < MarshintineShatteredTower.CLEAR + 40) return null;   /* v0.1.106 the tower stands alone */
        if (!home && MarshintineYemoraFortress.distance(seed, x, z) < MarshintineYemoraFortress.CLEAR + 40) return null;   /* v0.1.111 and so does the fortress */
        double mid = 1.0 - Math.abs(layer - 7.5) / 9.0;   // the middle layers hold the biggest isles
        int r = 10 + (int) (unit(mix(h + 4)) * (16 + 20 * mid));
        if (home) { x = 0; z = 0; top = LAYER_BASE + 7 * LAYER_STEP + 20; r = 34; }
        int depth = (int) (r * (0.7 + unit(mix(h + 5)) * 0.6)) + 4;
        int biome = MarshintineSkyBiomes.at(seed, x, z);
        MarshintineSkyBiomes.Biome b = MarshintineSkyBiomes.ALL[biome];
        int peak = b.mountain() > 0 && r >= 16 && !home ? (int) (b.mountain() * (0.45 + 0.55 * unit(mix(h + 7)))) : 0;   // mountain isles rise into peaks
        if (peak > 0) { r = Math.min(MAX_R - 6, r + peak / 4); depth += peak / 3; }   // mountains stand on broad shoulders
        int rise = 0;
        if (ck) { r = 14 + (int) (unit(mix(h + 4)) * 14); depth = MarshintineCrokelins.depth(crok, unit(mix(h + 8))); peak = 0; rise = MarshintineCrokelins.rise(crok, unit(mix(h + 9))); }
        top = Math.min(TOP - 4 - peak - rise, top);
        if (ck) depth = Math.min(depth, top - FALL_Y - 8);   /* a Crokelin's root stops above the fall line */
        return new Isle(x, z, top, Math.min(MAX_R - 6, r), depth, mix(h + 6), biome, peak, rise);
    }

    /** All the isles whose reach could touch the block area [x0..x1] x [z0..z1]. */
    public static List<Isle> islesNear(long seed, int x0, int z0, int x1, int z1) {
        List<Isle> out = new ArrayList<>();
        for (int cx = Math.floorDiv(x0 - MAX_R, CELL); cx <= Math.floorDiv(x1 + MAX_R, CELL); cx++)
            for (int cz = Math.floorDiv(z0 - MAX_R, CELL); cz <= Math.floorDiv(z1 + MAX_R, CELL); cz++)
                for (int l = 0; l < LAYERS; l++) {
                    Isle i = isle(seed, cx, cz, l);
                    if (i != null && i.x() + MAX_R >= x0 && i.x() - MAX_R <= x1 && i.z() + MAX_R >= z0 && i.z() - MAX_R <= z1) out.add(i);
                }
        return out;
    }

    /** Smooth 2D value noise in -1..1. */
    static double noise(long salt, double x, double z) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz; fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = unit(hash(salt, ix, iz, 0)), b = unit(hash(salt, ix + 1, iz, 0)), c = unit(hash(salt, ix, iz + 1, 0)), d = unit(hash(salt, ix + 1, iz + 1, 0));
        return (a + (b - a) * fx + (c - a) * fz + (a - b - c + d) * fx * fz) * 2 - 1;
    }

    /** The solid run of an isle in one column: {bottom, top}, or null outside it. */
    public static int[] column(Isle i, int x, int z) {
        double dx = x - i.x(), dz = z - i.z(), d = Math.sqrt(dx * dx + dz * dz);
        double edge = i.r() * (0.82 + 0.30 * noise(i.salt(), x / 11.0, z / 11.0));
        if (d >= edge) return null;
        double t = d / edge;
        int top = i.top() + (int) Math.round(2.5 * noise(i.salt() + 9, x / 9.0, z / 9.0) - 2.0 * t * t);
        if (i.rise() > 0) return MarshintineCrokelins.column(i, t, x, z, top);   /* v0.1.103 */
        if (i.peak() > 0) {   // a mountain: a craggy cone, steepest near the summit
            double cone = Math.pow(Math.max(0, 1.0 - t * 1.05), 1.15) * i.peak();
            cone *= 0.85 + 0.3 * noise(i.salt() + 29, x / 7.0, z / 7.0);
            top += (int) Math.round(cone);
        }
        double hang = Math.pow(1.0 - t, 1.4) * i.depth() * (0.85 + 0.25 * noise(i.salt() + 17, x / 6.0, z / 6.0));
        int bottom = top - Math.max(1, (int) Math.round(hang)) - 1;
        return new int[]{bottom, top};
    }

    /** The highest isle top over a column (for arrivals), or Integer.MIN_VALUE when the column is open sky. */
    public static int topAt(long seed, int x, int z) {
        int best = Integer.MIN_VALUE;
        for (Isle i : islesNear(seed, x, z, x, z)) { int[] c = column(i, x, z); if (c != null) best = Math.max(best, c[1]); }
        return best;
    }

    // ------------------------------------------------------------------ generation

    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        List<Isle> isles = islesNear(seed, x0, z0, x0 + 15, z0 + 15);
        for (Isle i : isles) {
            MarshintineSkyBiomes.Biome b = MarshintineSkyBiomes.ALL[i.biome()];
            int style = b.style();
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int[] col = column(i, x, z);
                if (col == null) continue;
                if (style == MarshintineSkyBiomes.SHATTERED) {   // broken into shards: cracks right through, and each shard knocked up or down a little
                    if (Math.abs(noise(i.salt() + 41, x / 5.0, z / 5.0)) < 0.13 || Math.abs(noise(i.salt() + 43, x / 9.0, z / 9.0)) < 0.07) continue;
                    int shift = (int) Math.round(noise(i.salt() + 47, Math.floorDiv(x, 6) * 1.7, Math.floorDiv(z, 6) * 1.7) * 6);
                    col = new int[]{col[0] + shift, col[1] + shift};
                }
                boolean snowy = b.snow() > 0 && col[1] - i.top() >= b.snow();
                double tt = Math.hypot(x - i.x(), z - i.z()) / Math.max(1, i.r());
                boolean pond = style == MarshintineSkyBiomes.LAKES && i.r() >= 14 && tt < 0.5 && noise(i.salt() + 53, x / 8.0, z / 8.0) > -0.35;
                for (int y = col[0]; y <= col[1]; y++) {
                    int depthBelow = col[1] - y;
                    if (pond && depthBelow <= 1) { block(c, lx, y, lz, WATER); continue; }   // a lake held in the isle's hollow
                    if (pond && depthBelow == 2) { block(c, lx, y, lz, 57); continue; }    // sand under it
                    if (depthBelow == 0) {
                        if (snowy) block(c, lx, y, lz, SNOW);
                        else if (style == MarshintineSkyBiomes.ASH) set(c, lx, y, lz, MarshintineStates114.S_ASH);
                        else if (style == MarshintineSkyBiomes.SLACK) { double u = unit(hash(seed, x, y, z)); if (u < 0.5) set(c, lx, y, lz, MarshintineStates114.S_BASALT); else block(c, lx, y, lz, u < 0.8 ? 172 : COBALT_ORE); }
                        else if (style == MarshintineSkyBiomes.MOSS && noise(i.salt() + 59, x / 4.0, z / 4.0) > 0.45) block(c, lx, y, lz, 172);
                        else block(c, lx, y, lz, GRASS);
                        continue;
                    }
                    if (depthBelow <= 3 && !(i.peak() > 0 && col[1] - i.top() > 24)) {
                        if (style == MarshintineSkyBiomes.ASH) set(c, lx, y, lz, MarshintineStates114.S_ASH);
                        else if (style == MarshintineSkyBiomes.SLACK) set(c, lx, y, lz, MarshintineStates114.S_BASALT);
                        else block(c, lx, y, lz, DIRT);
                        continue;
                    }
                    long h = hash(seed ^ 0x0E5L, x, y, z);
                    double u = unit(h);
                    if (u < 0.012) set(c, lx, y, lz, S_ZEPHYRITE_ORE);
                    else if (u < 0.017 && y < col[1] - 6) set(c, lx, y, lz, S_SUNSHARD_ORE);
                    else if (u < 0.027) block(c, lx, y, lz, COBALT_ORE);
                    else if ((style == MarshintineSkyBiomes.ASH || style == MarshintineSkyBiomes.SLACK) && u < 0.5) set(c, lx, y, lz, MarshintineStates114.S_BASALT);
                    else block(c, lx, y, lz, STONE);
                }
                if (pond || snowy || col[1] + 1 >= InfiniteChunkWorld.MAX_Y) continue;
                double f = unit(hash(seed ^ 0xF10L, x, col[1], z));
                if (style == MarshintineSkyBiomes.MOSS && f < 0.06) { c.set(lx, col[1] + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, col[1] + 1, lz, MarshintineHollowBiomes.F_SHROOM); continue; }   // mushrooms
                if (style == MarshintineSkyBiomes.MOSS && f < 0.075) { set(c, lx, col[1] + 1, lz, MarshintinePumpkins.S_PUMPKIN); continue; }   // and melon-round pumpkins
                if (b.flowers() > 0 && f < b.flowers() && (c.get(lx, col[1], lz) & 0xFF) == GRASS) {   // flowers and ferns
                    int k = (int) (unit(hash(seed, x, z, 3)) * 5);
                    if (k == 4) block(c, lx, col[1] + 1, lz, FERN);
                    else { c.set(lx, col[1] + 1, lz, (byte) MarshintineStates114.FLOWER_HOST); c.setMeta(lx, col[1] + 1, lz, k == 0 ? 0 : k == 1 ? MarshintineStates114.F_BLUEBELLS : k == 2 ? MarshintineStates114.F_THISTLE : MarshintineStates114.F_GORSE); }
                }
            }
            trees(c, seed, i);
            waterfall(c, seed, i);
        }
        MarshintineSkyFarm.apply(c, seed, isles);   /* v0.1.109 the old farmsteads and the glowvines */
        MarshintineFluxPlains.apply(c, seed);   /* v0.1.104 the FluxPlains */
        clouds(c, seed);
        MarshintineStarfall.apply(c, seed);   /* v0.1.96 the struck isles */
        MarshintineEonTemples.apply(c, seed);   /* v0.1.98 the Temples of Eon */
        MarshintineSkyDomes.apply(c, seed);   /* v0.1.100 rings of biospheres and their outposts */
        MarshintineBattleTowers.apply(c, seed);   /* v0.1.101 the Battle Towers */
        MarshintineShatteredTower.apply(c, seed);   /* v0.1.106 the Shattered Tower of Marshintine (after the clouds, so its halls stay clear) */
        MarshintineYemoraFortress.apply(c, seed);   /* v0.1.111 the Fortress of Yemora and the Crypt of Eons */
        MarshintineSkyCrypts.apply(c, seed, isles);   /* v0.1.105 the Sky Crypts (last, so the grave-light shows on whatever lies on top) */
    }

    static void block(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int id) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, 0);
    }

    static void putBlock(InfiniteChunkWorld.Chunk c, int x, int y, int z, int id, boolean overwrite) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        if (!overwrite && c.get(lx, y, lz) != 0) return;
        block(c, lx, y, lz, id);
    }

    /**
     * A stream spilling off the isle's edge: a spring set into the cliff face just under the grass, falling into a pool
     * of cloud far below (so the water is held, never pouring on forever).
     */
    static void waterfall(InfiniteChunkWorld.Chunk c, long seed, Isle i) {
        MarshintineSkyBiomes.Biome b = MarshintineSkyBiomes.ALL[i.biome()];
        long h = hash(i.salt(), 5, 5, 5);
        if (i.r() < 14 || unit(h) >= b.falls()) return;
        double a = unit(mix(h + 1)) * Math.PI * 2;
        // walk out from the centre: the spring sits in the last column still thick enough to hold it, and a notch is cut
        // from there to the true edge so the stream runs out and over
        int[] spring = null; int sx = 0, sz = 0; List<int[]> notch = new ArrayList<>(); int ox = 0, oz = 0;
        for (int d = 0; d < MAX_R; d++) {
            int x = i.x() + (int) Math.round(Math.cos(a) * d), z = i.z() + (int) Math.round(Math.sin(a) * d);
            int[] col = column(i, x, z);
            if (col == null) { ox = x; oz = z; break; }
            if (col[1] - col[0] >= 5 && (spring == null || notch.isEmpty())) { spring = col; sx = x; sz = z; notch.clear(); }
            else if (spring != null) notch.add(new int[]{x, z, col[1]});
        }
        if (spring == null || (ox == 0 && oz == 0 && notch.isEmpty())) return;
        int springY = spring[1] - 1;
        putBlock(c, sx, springY, sz, WATER, true);   // the spring
        putBlock(c, sx, springY + 1, sz, 0, true);
        for (int[] n : notch) { for (int yy = springY; yy <= Math.max(springY + 1, n[2]); yy++) putBlock(c, n[0], yy, n[1], 0, true); putBlock(c, n[0], springY - 1, n[1], STONE, true); }
        int[] fall = notch.isEmpty() ? new int[]{ox, oz} : new int[]{ox, oz};
        int poolY = Math.max(LOWEST - 40, spring[0] - 18 - (int) (unit(mix(h + 2)) * 30));
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {   // the cloud pool it falls into
            int px = fall[0] + dx, pz = fall[1] + dz;
            putCloud(c, px, poolY, pz);
            boolean rim = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            if (rim) putCloud(c, px, poolY + 1, pz); else putBlock(c, px, poolY + 1, pz, WATER, true);
        }
    }

    static void putCloud(InfiniteChunkWorld.Chunk c, int x, int y, int z) { put(c, x, y, z, S_CLOUD, true); }

    static void set(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int state) {
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        c.set(lx, y, lz, (byte) HOST); c.setMeta(lx, y, lz, state);
    }

    static void put(InfiniteChunkWorld.Chunk c, int x, int y, int z, int state, boolean overwrite) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        if (!overwrite && c.get(lx, y, lz) != 0) return;
        set(c, lx, y, lz, state);
    }

    /** Trees on a 7-block grid over the isle's inner part: the biome says which kind and how many. */
    static void trees(InfiniteChunkWorld.Chunk c, long seed, Isle i) {
        MarshintineSkyBiomes.Biome b = MarshintineSkyBiomes.ALL[i.biome()];
        if (i.r() < 12 || b.trees() == MarshintineSkyBiomes.NONE) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int gx = Math.floorDiv(i.x() - i.r(), 7); gx <= Math.floorDiv(i.x() + i.r(), 7); gx++)
            for (int gz = Math.floorDiv(i.z() - i.r(), 7); gz <= Math.floorDiv(i.z() + i.r(), 7); gz++) {
                long h = hash(i.salt(), gx, gz, 77);
                if (unit(h) > b.treeChance()) continue;
                int tx = gx * 7 + (int) (unit(mix(h + 1)) * 5), tz = gz * 7 + (int) (unit(mix(h + 2)) * 5);
                if (tx < x0 - 4 || tx > x0 + 19 || tz < z0 - 4 || tz > z0 + 19) continue;
                int[] col = column(i, tx, tz);
                if (col == null || Math.hypot(tx - i.x(), tz - i.z()) > i.r() * 0.75) continue;
                if (i.peak() > 0 && col[1] - i.top() > 20) continue;   // no trees high on the peaks
                int height = 5 + (int) (unit(mix(h + 3)) * 3);
                if (b.trees() == MarshintineSkyBiomes.SKYROOT) tree(c, tx, col[1] + 1, tz, height, mix(h + 4));
                else oak(c, tx, col[1] + 1, tz, height - 1, b.trees() == MarshintineSkyBiomes.BLOSSOM ? BLOSSOM_LEAVES : LEAVES, mix(h + 4));
            }
    }

    /** A pale Skyroot: a tall trunk under a broad, rounded crown. */
    static void tree(InfiniteChunkWorld.Chunk c, int x, int y, int z, int height, long salt) {
        for (int k = 0; k < height; k++) put(c, x, y + k, z, S_SKYROOT_LOG, true);
        int crown = y + height - 1;
        for (int dy = -2; dy <= 2; dy++) {
            int rr = dy <= -2 ? 2 : dy >= 2 ? 1 : 3;
            for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) {
                if (dx * dx + dz * dz > rr * rr + 1) continue;
                if (Math.abs(dx) == rr && Math.abs(dz) == rr && unit(hash(salt, dx, dy, dz)) < 0.6) continue;
                put(c, x + dx, crown + dy, z + dz, S_SKYROOT_LEAVES, false);
            }
        }
    }

    /** A Highland oak (its leaves take the biome's colour), or a blossom tree. */
    static void oak(InfiniteChunkWorld.Chunk c, int x, int y, int z, int height, int leaves, long salt) {
        for (int k = 0; k < height; k++) putBlock(c, x, y + k, z, LOG, true);
        int crown = y + height - 1;
        for (int dy = -2; dy <= 1; dy++) {
            int rr = dy >= 1 ? 1 : 2;
            for (int dx = -rr; dx <= rr; dx++) for (int dz = -rr; dz <= rr; dz++) {
                if (Math.abs(dx) == rr && Math.abs(dz) == rr && unit(hash(salt, dx, dy, dz)) < 0.5) continue;
                putBlock(c, x + dx, crown + dy, z + dz, leaves, false);
            }
        }
        putBlock(c, x, crown + 2, z, leaves, false);
    }

    /** Banks of cloud between the isles: flattened lumps on a 64-block grid, one layer in three. */
    static void clouds(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int gx = Math.floorDiv(x0 - 20, 64); gx <= Math.floorDiv(x0 + 35, 64); gx++)
            for (int gz = Math.floorDiv(z0 - 20, 64); gz <= Math.floorDiv(z0 + 35, 64); gz++)
                for (int l = 0; l < LAYERS; l++) {
                    long h = hash(seed ^ 0xC10DL, gx, gz, l);
                    if (unit(h) > 0.33) continue;
                    int cx = gx * 64 + (int) (unit(mix(h + 1)) * 64), cz = gz * 64 + (int) (unit(mix(h + 2)) * 64);
                    int cy = LAYER_BASE + l * LAYER_STEP + 30 + (int) (unit(mix(h + 3)) * 24);
                    int kind = MarshintineAerclouds.bankKind(h);   /* v0.1.102: some banks are Springcloud or Driftcloud */
                    int rx = 6 + (int) (unit(mix(h + 4)) * 9), rz = 5 + (int) (unit(mix(h + 5)) * 8), ry = 2 + (int) (unit(mix(h + 6)) * 2);
                    for (int x = Math.max(x0, cx - rx); x <= Math.min(x0 + 15, cx + rx); x++)
                        for (int z = Math.max(z0, cz - rz); z <= Math.min(z0 + 15, cz + rz); z++)
                            for (int y = cy - ry; y <= cy + ry; y++) {
                                double ex = (x - cx) / (double) rx, ez = (z - cz) / (double) rz, ey = (y - cy) / (double) ry;
                                double lumpy = 0.85 + 0.25 * noise(h, x / 4.0, z / 4.0);
                                if (ex * ex + ez * ez + ey * ey <= lumpy) put(c, x, y, z, kind, false);
                            }
                }
    }

    // ------------------------------------------------------------------ blocks

    public static boolean isSky(int meta) { return meta >= S_SKY_BRICK && meta <= S_CHEVRON_LIT; }

    public static int[] cubeTile(int meta, int dir) {
        int t = switch (meta) {
            case S_SKY_BRICK -> T_SKY_BRICK;
            case S_CRACKED_SKY_BRICK -> T_CRACKED_BRICK;
            case S_CHEVRON -> T_CHEVRON;
            case S_CHEVRON_LIT -> T_CHEVRON_LIT;
            case S_ZEPHYRITE_ORE -> T_ZEPHYRITE;
            case S_SUNSHARD_ORE -> T_SUNSHARD;
            case S_SKYROOT_LOG -> dir <= 1 ? T_LOG_TOP : T_LOG_SIDE;
            case S_SKYROOT_LEAVES -> T_LEAVES;
            case S_SKYROOT_PLANKS -> T_PLANKS;
            case S_CLOUD -> T_CLOUD;
            default -> -1;
        };
        return t < 0 ? null : MarshintineAtlasExt.tile(t);
    }

    public static int dropFor(int meta) {
        return switch (meta) {
            case S_SKY_BRICK, S_CHEVRON, S_CHEVRON_LIT -> SKY_BRICK;
            case S_CRACKED_SKY_BRICK -> CRACKED_SKY_BRICK;
            case S_ZEPHYRITE_ORE -> ZEPHYRITE;
            case S_SUNSHARD_ORE -> SUNSHARD;
            case S_SKYROOT_LOG -> SKYROOT_LOG;
            case S_SKYROOT_LEAVES -> 0;
            case S_SKYROOT_PLANKS -> SKYROOT_PLANKS;
            case S_CLOUD -> CLOUD;
            default -> 0;
        };
    }

    /** Sunshard ore glows like a torch (the block whose light it borrows). */
    public static int lightAs(int meta) { return meta == S_SUNSHARD_ORE || meta == S_CHEVRON_LIT ? MarshintineGameApp.TORCH : 0; }

    /** What a Sky block digs like: skyroot like wood, leaves and cloud like leaves, the bricks and ores like stone. */
    public static int mineAs(int id, int meta) {
        if ((id & 0xFF) != HOST || !isSky(meta)) return -1;
        return switch (meta) {
            case S_SKYROOT_LOG, S_SKYROOT_PLANKS -> 10;
            case S_SKYROOT_LEAVES, S_CLOUD -> 5;
            default -> 3;
        };
    }

    /** The tool tier a Sky block needs to drop anything: none for wood, leaves and cloud, stone tools for Zephyrite, iron for Sunshard. */
    public static int requiredTier(int meta) {
        return switch (meta) {
            case S_SKY_BRICK, S_CRACKED_SKY_BRICK, S_CHEVRON, S_CHEVRON_LIT -> 1;
            case S_ZEPHYRITE_ORE -> 2;
            case S_SUNSHARD_ORE -> 3;
            default -> 0;
        };
    }

    /** Clouds are soft: a landing on one does no harm. */
    public static boolean soft(int id, int meta) { return (id & 0xFF) == HOST && (meta == S_CLOUD || MarshintineAerclouds.is(meta)); }   /* v0.1.102: and the aerclouds */

    /** Four planks from a log, sticks from planks: recipes (patterns trimmed to their filled bounds). */
    public static int[] recipe(int[] p, int h, int w) {
        int feathers = 0, ingots = 0, stone = 0, zeph = 0, other = 0;
        for (int v : p) { if (v == 0) continue; if (v == 142) feathers++; else if (v == 85) ingots++; else if (v == 25) stone++; else if (v == ZEPHYRITE) zeph++; else other++; }
        if (feathers == 3 && ingots == 1 && stone == 0 && zeph == 0 && other == 0) return new int[]{SKY_KEY, 1};   // three feathers and an iron ingot, any layout
        if (stone == 4 && zeph == 1 && feathers == 0 && ingots == 0 && other == 0) return new int[]{SKY_BRICK, 4};   // four smooth stone and a Zephyrite
        if (h == 1 && w == 1 && p[0] == SKYROOT_LOG) return new int[]{SKYROOT_PLANKS, 4};
        if (h == 2 && w == 1 && p[0] == SKYROOT_PLANKS && p[1] == SKYROOT_PLANKS) return new int[]{12, 4};
        if (h == 2 && w == 2 && p[0] == SKYROOT_PLANKS && p[1] == SKYROOT_PLANKS && p[2] == SKYROOT_PLANKS && p[3] == SKYROOT_PLANKS) return new int[]{11, 1};   // a workbench
        return null;
    }

    // ------------------------------------------------------------------ art

    static int px(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int col(int base, int g, int spread) {
        int r = (base >> 16) & 255, gg = (base >> 8) & 255, b = base & 255, d = g - 16;
        d = d * spread / 16;
        return 0xFF000000 | (Math.max(0, Math.min(255, r + d)) << 16) | (Math.max(0, Math.min(255, gg + d)) << 8) | Math.max(0, Math.min(255, b + d));
    }

    /** Pale blue-white bricks with a thin gold line along every course (the old gates' stone). */
    static int[] skyBrick(boolean cracked) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, cracked ? 21 : 20);
            boolean mortar = y % 4 == 3 || (x + ((y / 4) % 2) * 4) % 8 == 7;
            int v = mortar ? 0xFF8E9AB4 : col(0xDCE6F4, g, 7);
            if (y % 8 == 0 && !mortar) v = 0xFFE8C870;   // gold trim
            t[y * 16 + x] = v;
        }
        if (cracked) { int[][] crack = {{3, 2}, {4, 3}, {5, 4}, {5, 5}, {6, 6}, {8, 7}, {9, 8}, {9, 9}, {10, 10}, {12, 11}, {13, 12}};
            for (int[] k : crack) t[k[1] * 16 + k[0]] = 0xFF4A5468; }
        return t;
    }

    /** A gate chevron: a gold-rimmed wedge set in sky brick, dark until the gate wakes, then glowing blue. */
    static int[] chevron(boolean lit) {
        int[] t = skyBrick(false);
        for (int y = 3; y < 13; y++) for (int x = 2; x < 14; x++) {
            int half = (12 - (y - 3)) / 2 + 1;
            if (Math.abs(x - 7.5) > half) continue;
            boolean rim = Math.abs(x - 7.5) > half - 1.5 || y == 3;
            t[y * 16 + x] = rim ? 0xFFE8B850 : lit ? ((x + y) % 3 == 0 ? 0xFFE0F6FF : 0xFF58B8FF) : 0xFF3A4258;
        }
        return t;
    }

    static int[] grassTop() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 11); t[y * 16 + x] = g > 27 ? 0xFFB8F0C8 : col(0x6FCF8E, g, 10); } return t; }
    static int[] loam() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 12); t[y * 16 + x] = g > 29 ? 0xFFE8DCC8 : col(0xA88E74, g, 10); } return t; }
    static int[] grassSide() { int[] t = loam(); for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int lip = 3 + (px(x, 0, 13) & 1); if (y < lip) t[y * 16 + x] = col(0x6FCF8E, px(x, y, 14), 8); } return t; }
    static int[] skystone() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 15), v = col(0x8E8E92, g, 12);
            if (((x * 3 + y * 5) % 11 == 0) && g > 18) v = 0xFF7A7A80;   // like the Highlands' stone
            t[y * 16 + x] = v;
        }
        return t;
    }
    static int[] ore(int gem, int hi) {
        int[] t = skystone();
        int[][] spots = {{3, 3}, {10, 4}, {6, 9}, {12, 11}, {3, 12}};
        for (int[] s : spots) for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) t[(s[1] + dy) * 16 + s[0] + dx] = (dx + dy == 0) ? hi : gem;
        return t;
    }
    static int[] logSide() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 16); t[y * 16 + x] = (x % 4 == 0) ? col(0x8C8478, g, 6) : col(0xD8D0BE, g, 8); } return t; }
    static int[] logTop() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { double d = Math.hypot(x - 7.5, y - 7.5); t[y * 16 + x] = d > 7 ? 0xFFB8B0A0 : ((int) d % 2 == 0 ? 0xFFE8E0CC : 0xFFC8BEA8); } return t; }
    static int[] leaves() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 17); t[y * 16 + x] = g < 6 ? 0xFF3E8A6A : g > 26 ? 0xFFD6F8E4 : col(0x7CD8A8, g, 12); } return t; }
    static int[] planks() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 18); boolean seam = y % 4 == 3 || (x == ((y / 4) * 5) % 16); t[y * 16 + x] = seam ? 0xFFA89C86 : col(0xE6DCC4, g, 6); } return t; }
    static int[] cloud() { int[] t = new int[256]; for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int g = px(x, y, 19); t[y * 16 + x] = col(CLOUD_RGB, g, 6); } return t; }
    /** v0.1.130: the cloud floor was near pure white (F4F8FF) and glared in the endless day; now a soft grey-blue white. */
    static final int CLOUD_RGB = 0xDCE2EC;

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_SKY_BRICK, skyBrick(false));
        MarshintinePumpkins.put(sheet, w, cell, T_CRACKED_BRICK, skyBrick(true));
        MarshintinePumpkins.put(sheet, w, cell, T_CHEVRON, chevron(false));
        MarshintinePumpkins.put(sheet, w, cell, T_CHEVRON_LIT, chevron(true));
        MarshintinePumpkins.put(sheet, w, cell, T_ZEPHYRITE, ore(0xFF3E8CF0, 0xFFBFE4FF));
        MarshintinePumpkins.put(sheet, w, cell, T_SUNSHARD, ore(0xFFF2B83A, 0xFFFFF2B0));
        MarshintinePumpkins.put(sheet, w, cell, T_LOG_SIDE, logSide());
        MarshintinePumpkins.put(sheet, w, cell, T_LOG_TOP, logTop());
        MarshintinePumpkins.put(sheet, w, cell, T_LEAVES, leaves());
        MarshintinePumpkins.put(sheet, w, cell, T_PLANKS, planks());
        MarshintinePumpkins.put(sheet, w, cell, T_CLOUD, cloud());
    }

    /** Item icons: the two gems, and the block items as small cubes of their own faces. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == SKY_KEY) {   // a feathered key: an iron shank and bow, three white feathers at the bow
            for (int x = 3; x < 13; x++) { t[8 * 16 + x] = 0xFFB8C0CC; t[9 * 16 + x] = 0xFF7E8898; }
            t[10 * 16 + 11] = 0xFF7E8898; t[11 * 16 + 11] = 0xFF7E8898; t[10 * 16 + 9] = 0xFF7E8898;
            for (int y = 3; y < 8; y++) for (int x = 1; x < 6; x++) if ((x + y) % 2 == 0 || x == 3) t[y * 16 + x] = 0xFFF4F8FF;
            for (int y = 9; y < 14; y++) for (int x = 1; x < 4; x++) if ((x + y) % 2 == 1) t[y * 16 + x] = 0xFFE4ECF8;
            t[8 * 16 + 2] = 0xFF58B8FF; t[9 * 16 + 2] = 0xFF58B8FF;
            return t;
        }
        if (id == ZEPHYRITE || id == SUNSHARD) {
            int a = id == ZEPHYRITE ? 0xFF2E72D8 : 0xFFE09A22, b = id == ZEPHYRITE ? 0xFF7FC0FF : 0xFFFFD866, c = 0xFFFFFFFF;
            for (int y = 2; y < 14; y++) for (int x = 3; x < 13; x++) {
                int dx = Math.abs(x * 2 - 15), dy = Math.abs(y * 2 - 15);
                if (dx + dy * 0.8 > 13) continue;
                t[y * 16 + x] = (x + y) % 5 == 0 ? c : x < 8 ? b : a;
            }
            return t;
        }
        int[] face = switch (id) {
            case SKY_BRICK -> skyBrick(false); case CRACKED_SKY_BRICK -> skyBrick(true); case SKYROOT_LOG -> logSide(); case SKYROOT_PLANKS -> planks();
            case CLOUD -> cloud(); default -> null;
        };
        if (face == null) return null;
        for (int y = 1; y < 15; y++) for (int x = 1; x < 15; x++) t[y * 16 + x] = face[y * 16 + x];
        for (int i = 1; i < 15; i++) { t[16 + i] = 0xFF000000 | (shade(t[16 + i], 1.15f) & 0xFFFFFF); t[14 * 16 + i] = 0xFF000000 | (shade(t[14 * 16 + i], 0.7f) & 0xFFFFFF); }
        return t;
    }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }
}
