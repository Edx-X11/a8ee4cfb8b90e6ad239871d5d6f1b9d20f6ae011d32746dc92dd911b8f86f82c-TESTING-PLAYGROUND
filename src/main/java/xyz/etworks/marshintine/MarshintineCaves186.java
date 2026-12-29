package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Alpha v0.1.186 the Caves Overhaul: caves for the taller world, in the spirit of classic caves and of Caves &amp; Cliffs,
 * written from scratch. It replaces the old noise tunnels, the blobby caverns and the straight ravines in new realms
 * ({@link #GEN_VERSION}). Under the old -100 floor it fills the Undercroft, the Basalt Deeps, the Crystal Halls and
 * the Hushed Deep with the same kind of cave country instead of single giant voids.
 *
 * <ul>
 * <li><b>Spaghetti tunnels</b>: long winding passages that swell and pinch as they go (where two ridged noise fields
 *     both cross zero), breaking out on hillsides as cave mouths.</li>
 * <li><b>Noodle passages</b>: thin, twisting crawlways in their own regions, branching off everywhere.</li>
 * <li><b>Cheese caverns</b>: rooms tens of blocks across rather than hundreds, never far from a wall, with stone
 *     <b>pillars</b> from floor to roof and ledges and shelves where their sides are rough.</li>
 * <li><b>Flooded caves</b>: in some stretches of country the caves below a local water level are full of water,
 *     held back by a skin of stone where the flooded stretch ends. Deep down, lava pools lie in the cavern floors.</li>
 * <li><b>Ravines</b>: deep, narrow, winding canyons with jagged ledged walls, some opening to the sky, some with a
 *     stream or a lava river along the bottom.</li>
 * <li><b>Life</b>: stalactites and stalagmites, glowing lichen on walls and roofs, lush moss and toadstools on floors
 *     in damp stretches, gravel slides, and in the deep tiers calcite and basalt patches, crystal and corundum.</li>
 * </ul>
 * Every field is a pure function of the seed and position, so a chunk or a deep section can be made on its own and
 * the pieces meet exactly.
 */
public final class MarshintineCaves186 {
    private MarshintineCaves186() { }

    public static final int GEN_VERSION = 176;
    static final long S_A = 0x43415645_31L, S_B = 0x43415645_32L, S_C = 0x43415645_33L, S_D = 0x43415645_34L, S_E = 0x43415645_35L,
            S_P = 0x43415645_36L, S_W = 0x43415645_37L, S_DET = 0x43415645_38L, S_N = 0x43415645_39L, S_AQ = 0x43415645_3AL,
            S_RAV = 0x43415645_3BL, S_LIFE = 0x43415645_3CL;
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, WATER = 6, HOST = 25, MAGMA = 39, MOSS = 94, LICHEN = 95, GRAVEL = 98,
            CLUSTER = 48, TOADSTOOL_RED = (byte) 234, TOADSTOOL_BROWN = (byte) 235, SPEL = (byte) 254, COBBLE = (byte) 171;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.useCaves && s.preset == 0; }

    // ---- the fields ------------------------------------------------------------------------------------------------------
    /** Number of fields sampled at each lattice point. */
    static final int F = 6;
    static final int SPAG = 0, NOODLE = 1, CHEESE = 2, PILLAR = 3, DETAIL = 4, WIDTH = 5;

    /** The cave fields at one point (sampled on a 4-block lattice and interpolated). */
    static void sample(long seed, double x, double y, double z, float[] out, int o) {
        double a = fbm3(seed ^ S_A, x, y, z, 64, 44, 2), b = fbm3(seed ^ S_B, x, y, z, 64, 44, 2);
        out[o + SPAG] = (float) Math.max(Math.abs(a), Math.abs(b));
        double c = noise3(seed ^ S_C, x / 26.0, y / 18.0, z / 26.0), d = noise3(seed ^ S_D, x / 26.0, y / 18.0, z / 26.0);
        double region = noise3(seed ^ S_N, x / 140.0, y / 90.0, z / 140.0);   // noodles live in their own regions
        out[o + NOODLE] = (float) (Math.max(Math.abs(c), Math.abs(d)) + (region < -0.05 ? 1.0 : 0.0));
        out[o + CHEESE] = (float) fbm3(seed ^ S_E, x, y, z, 72, 36, 2);
        out[o + PILLAR] = (float) noise3(seed ^ S_P, x / 9.0, y / 60.0, z / 9.0);
        out[o + DETAIL] = (float) noise3(seed ^ S_DET, x / 7.0, y / 6.0, z / 7.0);
        out[o + WIDTH] = (float) noise3(seed ^ S_W, x / 96.0, y / 70.0, z / 96.0);
    }

    /**
     * Whether interpolated fields open a cell. depth is how far below the surface (0 or less at it): near the surface
     * caverns stay shut and tunnels narrow, so the land isn't hollow.
     */
    static boolean open(float[] v, double depth) {
        float det = v[DETAIL];
        float w = 0.06f + 0.045f * (v[WIDTH] * 0.5f + 0.5f);                         // tunnels swell and pinch, 0.06 .. 0.105
        if (depth < 14) w *= 0.62f;
        if (v[SPAG] + det * 0.012f < w) return true;
        if (depth > 10 && v[NOODLE] + det * 0.006f < 0.042f) return true;
        if (depth > 18) {
            float t = 0.46f + (depth < 40 ? (float) (40 - depth) * 0.006f : 0f);   // caverns grow as you go down
            if (v[CHEESE] + det * 0.06f > t && v[PILLAR] < 0.52f) return true;     // a cavern, round its pillars
        }
        return false;
    }

    /** A 5 x ny x 5 lattice of every field from (bx, y0, bz) every 4 blocks. */
    static float[] lattice(long seed, int bx, int y0, int bz, int ny) {
        float[] l = new float[5 * 5 * ny * F];
        for (int i = 0; i < 5; i++) for (int k = 0; k < 5; k++) for (int j = 0; j < ny; j++)
            sample(seed, bx + i * 4, y0 + j * 4, bz + k * 4, l, ((i * 5 + k) * ny + j) * F);
        return l;
    }
    /** The fields at (lx, y, lz) in a lattice made from y0. */
    static void at(float[] l, int ny, int y0, int lx, int y, int lz, float[] out) {
        int i = lx >> 2, k = lz >> 2, j = (y - y0) >> 2;
        float tx = (lx & 3) / 4f, tz = (lz & 3) / 4f, ty = ((y - y0) & 3) / 4f;
        for (int f = 0; f < F; f++) {
            float c000 = l[((i * 5 + k) * ny + j) * F + f], c100 = l[(((i + 1) * 5 + k) * ny + j) * F + f];
            float c001 = l[((i * 5 + k + 1) * ny + j) * F + f], c101 = l[(((i + 1) * 5 + k + 1) * ny + j) * F + f];
            float c010 = l[((i * 5 + k) * ny + j + 1) * F + f], c110 = l[(((i + 1) * 5 + k) * ny + j + 1) * F + f];
            float c011 = l[((i * 5 + k + 1) * ny + j + 1) * F + f], c111 = l[(((i + 1) * 5 + k + 1) * ny + j + 1) * F + f];
            float x00 = c000 + (c100 - c000) * tx, x01 = c001 + (c101 - c001) * tx, x10 = c010 + (c110 - c010) * tx, x11 = c011 + (c111 - c011) * tx;
            float y0v = x00 + (x10 - x00) * ty, y1v = x01 + (x11 - x01) * ty;
            out[f] = y0v + (y1v - y0v) * tz;
        }
    }

    // ---- flooded caves -------------------------------------------------------------------------------------------------
    public static final int AQ_CELL = 72, AQ_CELL2 = 160;   /* v0.1.187 (generation 177): bigger flooded stretches, so their edges are rarer */
    /** Generation 177: lake-like flooding with ragged rock plugs at the edges of flooded stretches. */
    public static final int LAKES_VERSION = 177;
    static boolean lakes() { MarshintineWorldgenSettings a = MarshintineTerrainGen.active; return a != null && a.genVersion >= LAKES_VERSION; }
    static int cell() { return lakes() ? AQ_CELL2 : AQ_CELL; }
    /** The water level of the flooded stretch a column lies in, or Integer.MIN_VALUE when its caves are dry. */
    public static int waterLevel(long seed, int wx, int wz, int lo, int hi) {
        int cx = Math.floorDiv(warp(seed, wx, wz, 0), cell()), cz = Math.floorDiv(warp(seed, wx, wz, 1), cell());
        long h = hash(seed ^ S_AQ, cx, cz);
        if ((h & 3) != 0) return Integer.MIN_VALUE;   // a quarter of the country is flooded below some level
        return lo + (int) Math.floorMod(h >> 8, Math.max(1, hi - lo));
    }
    /** Within this many blocks of a flooded stretch's edge the rock is left whole below its level: the skin that holds the water in. */
    /** The flooded stretches' borders wander instead of running dead straight. */
    static int warp(long seed, int wx, int wz, int axis) { return (axis == 0 ? wx : wz) + (int) Math.round(18 * noise2(seed ^ S_AQ ^ (axis + 1), wx / 40.0, wz / 40.0)); }
    static boolean nearAquiferEdge(long seed, int wx, int wz) {
        int C = cell(), mx = Math.floorMod(warp(seed, wx, wz, 0), C), mz = Math.floorMod(warp(seed, wx, wz, 1), C);
        int th = lakes() ? Math.max(2, 4 + (int) Math.round(3 * noise2(seed ^ S_AQ ^ 7, wx / 9.0, wz / 9.0))) : 2;   /* v0.1.187: a plug of rock with a ragged face, not a thin wall */
        return mx < th || mz < th || mx >= C - th || mz >= C - th;
    }
    /** Lava pools in the floors of the deepest caves of the chunk band. */
    public static final int LAVA_LEVEL = -88;

    // ---- the chunk band (Y -100 up to the surface) ---------------------------------------------------------------------
    /** Carves the caves of a chunk's band, floods some, and brings them to life. */
    public static void carve(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo[] col) {
        int maxTop = Integer.MIN_VALUE;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) maxTop = Math.max(maxTop, col[(lx + 1) * 18 + (lz + 1)].surface);
        int y0 = Math.max(s.caveMinY, InfiniteChunkWorld.BASE_MIN_Y + 4) & ~3, y1 = maxTop + 4;
        int ny = (y1 - y0) / 4 + 2;
        int bx = c.cx * 16, bz = c.cz * 16;
        float[] l = lattice(seed, bx, y0, bz, ny), v = new float[F];
        MarshintineDwarvenCity.City city = s.useDungeons && MarshintineWorld114.on(s) ? MarshintineDwarvenCity.plan(seed, MarshintineDwarvenCity.cellOf(bx + 8), MarshintineDwarvenCity.cellOf(bz + 8)) : null;   // a dwarven city's halls are never flooded
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            int wx = bx + lx, wz = bz + lz, top = Math.min(ci.surface, y1 - 1);
            int wl = lakes() ? waterLevel(seed, wx, wz, -70, Math.min(-8, ci.surface - 24)) : waterLevel(seed, wx, wz, -80, Math.min(40, ci.surface - 16));   /* v0.1.187: levels low enough that most flooded caves are lakes with air over them */
            boolean nearCity = city != null && Math.abs(wx - city.x) <= MarshintineDwarvenCity.HALF + 24 && Math.abs(wz - city.z) <= MarshintineDwarvenCity.HALF + 24;
            if (nearCity) wl = Integer.MIN_VALUE;
            boolean edge = nearAquiferEdge(seed, wx, wz);
            for (int y = y0; y <= top; y++) {
                at(l, ny, y0, lx, y, lz, v);
                if (!open(v, ci.surface - y) || !MarshintineTerrainGen.mayCarve(c, ci, lx, y, lz)) continue;
                if (y <= wl && edge) continue;   // the skin of rock that keeps a flooded stretch in
                if (y <= wl) c.set(lx, y, lz, WATER);
                else if (y <= LAVA_LEVEL && !nearCity) { c.set(lx, y, lz, WATER); c.setMeta(lx, y, lz, MarshintineLava.META); }
                else c.set(lx, y, lz, AIR);
                if (y == ci.surface && c.get(lx, y - 1, lz) == DIRT) c.set(lx, y - 1, lz, GRASS);
            }
        }
        if (s.useRavines) ravines(c, seed, col);
        life(c, seed, y0, maxTop - 6, col);
    }

    // ---- ravines -------------------------------------------------------------------------------------------------------
    public static final int RAV_CELL = 176;
    /** Carves this chunk's share of every ravine that reaches it. */
    static void ravines(InfiniteChunkWorld.Chunk c, long seed, MarshintineTerrainGen.ColumnInfo[] col) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int gx = Math.floorDiv(bx - 200, RAV_CELL); gx <= Math.floorDiv(bx + 216, RAV_CELL); gx++)
            for (int gz = Math.floorDiv(bz - 200, RAV_CELL); gz <= Math.floorDiv(bz + 216, RAV_CELL); gz++) {
                long h = hash(seed ^ S_RAV, gx, gz);
                if (Math.floorMod(h, 3) != 0) continue;   // one cell in three has a ravine
                Random r = new Random(h);
                double x = gx * RAV_CELL + r.nextDouble() * RAV_CELL, z = gz * RAV_CELL + r.nextDouble() * RAV_CELL;
                double yaw = r.nextDouble() * Math.PI * 2, turn = 0;
                int len = 90 + r.nextInt(90);
                double cy = -60 + r.nextInt(130), halfH = 16 + r.nextInt(20), wMax = 2.4 + r.nextDouble() * 2.8;
                int floor = r.nextInt(4);   // 0 a stream along the bottom, 1 a lava river when deep, otherwise dry
                for (int i = 0; i < len; i++) {
                    turn = turn * 0.92 + (r.nextDouble() - 0.5) * 0.08; yaw += turn;
                    x += Math.cos(yaw); z += Math.sin(yaw); cy += (r.nextDouble() - 0.5) * 0.6;
                    double t = i / (double) len, w = 0.8 + wMax * Math.sin(Math.PI * t), hh = halfH * (0.55 + 0.45 * Math.sin(Math.PI * t));
                    if (x + w + 2 < bx || x - w - 2 > bx + 16 || z + w + 2 < bz || z - w - 2 > bz + 16) continue;
                    for (int px = (int) Math.floor(x - w - 1); px <= (int) Math.ceil(x + w + 1); px++) for (int pz = (int) Math.floor(z - w - 1); pz <= (int) Math.ceil(z + w + 1); pz++) {
                        int lx = px - bx, lz = pz - bz;
                        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                        MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
                        double d = Math.hypot(px + 0.5 - x, pz + 0.5 - z);
                        int lo = (int) (cy - hh), hi = (int) (cy + hh * 1.3);
                        for (int y = lo; y <= hi; y++) {
                            double ledge = 0.78 + 0.4 * noise3(seed ^ S_RAV, px / 5.0, y / 3.0, pz / 5.0);   // jagged walls, ledge by ledge
                            double k = 1 - Math.pow((y - cy) / (y < cy ? hh : hh * 1.3), 2);
                            if (k <= 0 || d > w * ledge * (0.35 + 0.65 * Math.sqrt(k))) continue;
                            if (!MarshintineTerrainGen.mayCarve(c, ci, lx, y, lz)) continue;
                            boolean bottom = y <= lo + 1;
                            if (bottom && floor == 0) c.set(lx, y, lz, WATER);
                            else if (bottom && floor == 1 && y < -30) { c.set(lx, y, lz, WATER); c.setMeta(lx, y, lz, MarshintineLava.META); }
                            else c.set(lx, y, lz, AIR);
                            if (y == ci.surface && c.get(lx, y - 1, lz) == DIRT) c.set(lx, y - 1, lz, GRASS);
                        }
                    }
                }
            }
    }

    // ---- life ----------------------------------------------------------------------------------------------------------
    static boolean rock(byte b) { return b == STONE || b == HOST || b == COBBLE || b == GRAVEL || b == DIRT; }
    /** Brings the band's caves to life: stalactites and stalagmites, glowing lichen, lush moss and toadstools, gravel. */
    static void life(InfiniteChunkWorld.Chunk c, long seed, int y0, int y1, MarshintineTerrainGen.ColumnInfo[] col) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int lx = 1; lx < 15; lx++) for (int lz = 1; lz < 15; lz++) {
            int wx = bx + lx, wz = bz + lz, top = Math.min(y1, col[(lx + 1) * 18 + (lz + 1)].surface - 6);
            for (int y = y0 + 1; y < top; y++) {
                if (c.get(lx, y, lz) != AIR) continue;
                byte above = c.get(lx, y + 1, lz), below = c.get(lx, y - 1, lz);
                long h = hash(seed ^ S_LIFE, wx, y, wz);
                int roll = (int) ((h >>> 16) & 1023);
                double damp = noise3(seed ^ S_LIFE, wx / 24.0, y / 16.0, wz / 24.0);   // lush, damp stretches and dry ones
                if (rock(below)) {
                    if (damp > 0.35) {
                        if (below != GRAVEL) c.set(lx, y - 1, lz, MOSS);
                        if (roll < 40) c.set(lx, y, lz, roll < 20 ? TOADSTOOL_BROWN : TOADSTOOL_RED);
                        else if (roll < 52) c.set(lx, y, lz, LICHEN);
                    } else if (damp < -0.45 && roll < 300) c.set(lx, y - 1, lz, GRAVEL);   // dry gravel slides
                    else if (roll < 12 && c.get(lx, y + 1, lz) == AIR) { c.set(lx, y, lz, SPEL); if (roll < 5 && c.get(lx, y + 1, lz) == AIR) { c.set(lx, y + 1, lz, SPEL); c.setMeta(lx, y, lz, 2); } }   // stalagmites
                    continue;
                }
                if (rock(above)) {
                    if (roll < 14 && c.get(lx, y - 1, lz) == AIR) { c.set(lx, y, lz, SPEL); c.setMeta(lx, y, lz, MarshintineBlockStates.SPEL_HANGING | (roll < 6 && c.get(lx, y - 2, lz) == AIR ? 2 : 0));
                        if (roll < 6 && c.get(lx, y - 1, lz) == AIR) { c.set(lx, y - 1, lz, SPEL); c.setMeta(lx, y - 1, lz, MarshintineBlockStates.SPEL_HANGING); } }   // stalactites, some two long
                    else if (roll < 34 && damp > 0.0) c.set(lx, y, lz, LICHEN);   // glowing lichen on the roofs of damp caves
                    continue;
                }
                boolean wall = rock(c.get(lx + 1, y, lz)) || rock(c.get(lx - 1, y, lz)) || rock(c.get(lx, y, lz + 1)) || rock(c.get(lx, y, lz - 1));
                if (wall && damp > 0.15 && roll < 10) c.set(lx, y, lz, LICHEN);   // and on their walls
            }
        }
    }

    // ---- the deep tiers --------------------------------------------------------------------------------------------------
    /**
     * A section of the deep tiers carved as cave country: called for tiers I, II, IV and V in a realm made since this
     * version. out holds the rock already laid; this opens the caves in it (keeping water to the flooded stretches)
     * and brings them to life with the tier's stone. Returns the states.
     */
    public static byte[] deepSection(long seed, int cx, int cz, int baseY, byte[] out, byte[] meta, int floor) {
        int bx = cx * 16, bz = cz * 16, y0 = baseY - 4, ny = 8;   // the lattice runs a row past each end, so cells can look up and down
        float[] l = lattice(seed, bx, y0, bz, ny), v = new float[F];
        boolean[] opened = new boolean[18 * 16 * 16];   // ly -1 .. 16
        for (int ly = -1; ly <= 16; ly++) for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int y = baseY + ly;
            if (y <= floor + 8) continue;
            at(l, ny, y0, lx, y, lz, v);
            int t = MarshintineDeepStrata.tier(y);
            if (t == 3 || t == 6) continue;   // the Ember Abyss and the Root Fire keep their lava caverns
            if (open(v, 100)) opened[((ly + 1) * 16 + lx) * 16 + lz] = true;
        }
        for (int ly = 0; ly < 16; ly++) {
            int y = baseY + ly, t = MarshintineDeepStrata.tier(y);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int i = (ly << 8) | (lx << 4) | lz, wx = bx + lx, wz = bz + lz;
                if (out[i] == (byte) 170) continue;   // bedrock stays
                if (!opened[((ly + 1) * 16 + lx) * 16 + lz]) {
                    if (t >= 4 && out[i] != AIR) {   // the deep tiers' stone, in patches: slate, basalt, calcite and granite
                        double rk = noise3(seed ^ S_LIFE ^ 0x51L, wx / 18.0, y / 14.0, wz / 18.0);
                        int st = rk > 0.35 ? MarshintineStates114.S_CALCITE : rk < -0.3 ? MarshintineStates114.S_BASALT : rk < -0.1 ? MarshintineStates114.S_GRANITE : -1;
                        if (st > 0 && out[i] == STONE) { out[i] = HOST; if (meta == null) meta = new byte[4096]; meta[i] = (byte) st; }
                    }
                    continue;
                }
                if (t <= 2) {   // flooded stretches in the upper tiers, each 64 blocks of depth with its own level
                    int cell = Math.floorDiv(y, 64) * 64, wl = waterLevel(seed ^ cell, wx, wz, cell + 6, cell + 56);
                    if (y <= wl) {
                        if (nearAquiferEdge(seed ^ cell, wx, wz) || y - cell < 2) continue;   // the skin of rock round it (left as rock)
                        out[i] = WATER; if (meta != null) meta[i] = 0; continue;
                    }
                }
                out[i] = AIR; if (meta != null) meta[i] = 0;
            }
        }
        // life: lichen and crystal on walls, stalactites, toadstools, so the deep is never only dark
        for (int ly = 0; ly < 16; ly++) {
            int y = baseY + ly, t = MarshintineDeepStrata.tier(y);
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int i = (ly << 8) | (lx << 4) | lz;
                if (out[i] != AIR || !opened[((ly + 1) * 16 + lx) * 16 + lz]) continue;
                boolean roofRock = !opened[((ly + 2) * 16 + lx) * 16 + lz], floorRock = !opened[(ly * 16 + lx) * 16 + lz];
                long h = hash(seed ^ S_LIFE, bx + lx, y, bz + lz);
                int roll = (int) ((h >>> 16) & 1023);
                if (floorRock) {
                    if (t >= 4 && roll < 18) out[i] = CLUSTER;                 // corundum clusters on deep floors
                    else if (roll < 10) out[i] = SPEL;                         // stalagmites
                    else if (t <= 2 && roll < 18) out[i] = roll < 14 ? TOADSTOOL_BROWN : TOADSTOOL_RED;
                    else if (roll < 26) out[i] = LICHEN;
                } else if (roofRock) {
                    if (roll < 14) { out[i] = SPEL; if (meta == null) meta = new byte[4096]; meta[i] = (byte) MarshintineBlockStates.SPEL_HANGING; }
                    else if (roll < (t == 5 ? 60 : 36)) out[i] = LICHEN;      // the Hushed Deep's roofs glow with lichen
                }
            }
        }
        return meta;
    }
}
