package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/**
 * Abandoned Highland villages (Alpha v0.1.15): empty, overgrown clachans left to the weather. One can stand in every
 * 22 x 22 chunk grid cell whose centre is Sleepy Valley, Heather & Gorse Moorland, Silver Birch Glade or Snowy
 * Woodland on fairly level, dry ground. Nobody lives in them.
 * <ul>
 *   <li>a town square with a cold campfire ring and a well, lantern posts and signposts at the lane ends;</li>
 *   <li>gravel lanes running out to the four quarters;</li>
 *   <li>timber-framed cottages along the lanes, walls of planks or cobble, pitched roofs of dark or mossy slate or
 *       golden thatch, each one partly fallen in: missing roof tiles and wall blocks, moss,
 *       ferns and cobwebs inside, a chest or barrel of what was left behind;</li>
 *   <li>fenced pens with broken rails, overgrown barley plots, and a little dock where a lane meets water;</li>
 *   <li>one cottage with a cellar, where something hostile has moved in beside the best chest.</li>
 * </ul>
 * Like the Dwarven Cities, a village is a list of boxes planned from its grid cell alone, with every height taken from
 * the terrain generator's pure column function, so each chunk paints its share and borders always match. Villages
 * generate in realms made with v0.1.15 or later ({@link MarshintineWorld114#GEN_VERSION} 115).
 */
public final class MarshintineVillages {
    private MarshintineVillages() {}

    public static final int CELL_CHUNKS = 22, CELL = CELL_CHUNKS * 16, REACH = 40, VILLAGE_VERSION = 115;
    static final long S_VILLAGE = 0x56494C4CL;

    static final int AIR = 0, GRASS = 1, DIRT = 2, LOG = 4, LEAVES = 5, WATER = 6, PLANKS = 10, CRAFTING = 11, CHEST = 14, FENCE = 22,
            SMOOTH = 25, SNOW_BLOCK = 32, CAMPFIRE = 72, LANTERN = 82, MOSS = 94, GRAVEL = 98, FERN = 100, COBBLE = 171, MOSSY = 172,
            SLAB = 65, THATCH = 63, SIGNPOST = 73, BARLEY_YOUNG = 159, BARLEY_RIPE = 161, STOOL = 61, LILY = 230,
            COBWEB = MarshintineNewBlocks.COBWEB, ROOF = MarshintineDecor.ROOF_HOST;

    /** One box: fill [x0..x1] x [y0..y1] x [z0..z1] with id:meta; decay 0..100 = the chance in 100 a cell is left out (ruin). */
    public record Op(int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta, int decay, String loot) {}

    public static final class Village {
        public final int x, z, y; public final BiomeProvider.Biome biome; public final List<Op> ops = new ArrayList<>();
        public final List<int[]> houses = new ArrayList<>();   // {x0, z0, x1, z1, floorY}
        public int[] cellar;                                    // {x, y, z} of the cellar chest
        Village(int x, int y, int z, BiomeProvider.Biome b) { this.x = x; this.y = y; this.z = z; this.biome = b; }
    }

    private static final java.util.Map<Long, java.util.Optional<Village>> PLANS = new java.util.concurrent.ConcurrentHashMap<>();
    public static void reset() { PLANS.clear(); }

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= VILLAGE_VERSION; }

    public static Village plan(long seed, int gx, int gz) {
        long key = (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL) ^ seed * 0x632BE59BD9B4E019L;
        return PLANS.computeIfAbsent(key, k -> java.util.Optional.ofNullable(build(seed, gx, gz))).orElse(null);
    }

    static boolean villageBiome(BiomeProvider.Biome b) {
        return b == BiomeProvider.Biome.SLEEPY_VALLEY || b == BiomeProvider.Biome.HEATHER_MOORLAND || b == BiomeProvider.Biome.SILVER_BIRCH_GLADE
                || b == BiomeProvider.Biome.SNOWY_WOODLAND;
    }

    static MarshintineTerrainGen.ColumnInfo col(long seed, int x, int z) { return MarshintineTerrainGen.column(seed, x, z, MarshintineTerrainGen.active, null); }

    // ------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------

    static Village build(long seed, int gx, int gz) {
        long h = MarshintineNoise.hash(seed ^ S_VILLAGE, gx, gz);
        Random r = new Random(h);
        int m = REACH + 16;
        int cx = gx * CELL + m + r.nextInt(CELL - 2 * m), cz = gz * CELL + m + r.nextInt(CELL - 2 * m);
        MarshintineTerrainGen.ColumnInfo c0 = col(seed, cx, cz);
        if (c0.ocean || c0.river > 0 || !villageBiome(c0.biome)) return null;
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -24; dx <= 24; dx += 12) for (int dz = -24; dz <= 24; dz += 12) {
            MarshintineTerrainGen.ColumnInfo ci = col(seed, cx + dx, cz + dz);
            if (ci.ocean || ci.river > 0.35) return null;
            lo = Math.min(lo, ci.surface); hi = Math.max(hi, ci.surface);
        }
        if (hi - lo > 9) return null;   // too steep for a clachan
        Village v = new Village(cx, c0.surface, cz, c0.biome);
        Style st = Style.of(c0.biome, r);

        // ---- the square: packed gravel, a cold campfire ring, a well and four lantern posts
        int y = v.y;
        ground(v, seed, cx - 4, cz - 4, cx + 4, cz + 4, GRAVEL, 0);
        op(v, cx, y + 1, cz, cx, y + 1, cz, CAMPFIRE, 0, 0);
        for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) op(v, cx + o[0], y + 1, cz + o[1], cx + o[0], y + 1, cz + o[1], COBBLE, 0, 30);
        well(v, cx + 6, y, cz - 6);
        for (int[] o : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) lanternPost(v, seed, cx + o[0], cz + o[1], r);

        // ---- lanes to the four quarters; cottages along them
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int houses = 0;
        for (int[] d : dirs) {
            int len = 18 + r.nextInt(14);
            int endX = cx, endZ = cz;
            for (int k = 5; k <= len; k++) {
                int lx = cx + d[0] * k, lz = cz + d[1] * k;
                MarshintineTerrainGen.ColumnInfo ci = col(seed, lx, lz);
                if (ci.ocean || (ci.river > 0.35 && ci.surface < SEA_LEVEL)) {   // the lane reaches water: a dock
                    dock(v, lx, lz, d, r);
                    break;
                }
                for (int w = -1; w <= 1; w++) {
                    int px = lx + (d[0] == 0 ? w : 0), pz = lz + (d[1] == 0 ? w : 0);
                    ground(v, seed, px, pz, px, pz, (MarshintineNoise.hash(seed ^ 0x4C41, px, pz) & 7) == 0 ? GRASS : GRAVEL, 0);
                }
                endX = lx; endZ = lz;
                // a cottage every 8 blocks from the 15th, alternating sides (from 15 on, cottages of neighbouring lanes never meet)
                if (k >= 15 && k % 8 == 7 && houses < 12) {
                    int side = ((k / 8) & 1) == 0 ? 1 : -1;
                    int ox = d[1] != 0 ? side * 7 : 0, oz = d[0] != 0 ? side * 7 : 0;
                    boolean alongX = d[0] != 0;   // the ridge runs along the lane
                    boolean cellar = houses == 2;
                    if (cottage(v, seed, lx + ox, lz + oz, alongX, st, r, cellar, side, d)) houses++;
                } else if (k % 8 == 3 && k >= 19 && r.nextInt(2) == 0) {   // pens and plots behind the cottages
                    int side = r.nextBoolean() ? 1 : -1;
                    int ox = d[1] != 0 ? side * 16 : 0, oz = d[0] != 0 ? side * 16 : 0;
                    if (r.nextBoolean()) pen(v, seed, lx + ox, lz + oz, r); else barley(v, seed, lx + ox, lz + oz, r);
                }
            }
            signpost(v, seed, endX + d[0], endZ + d[1]);
        }
        return houses >= 4 ? v : null;   // a handful of cottages at least, or it is not a village
    }

    /** Building materials per biome. */
    record Style(int wall, int wallMeta, int frame, int frameMeta, int roofMat, boolean thatchRoof, boolean snow) {
        static Style of(BiomeProvider.Biome b, Random r) {
            return switch (b) {
                case SLEEPY_VALLEY -> new Style(PLANKS, 0, LOG, 0, MarshintineDecor.MAT_THATCH, true, false);
                case HEATHER_MOORLAND -> new Style(COBBLE, 0, LOG, 0, MarshintineDecor.MAT_MOSSY, false, false);
                case SILVER_BIRCH_GLADE -> new Style(PLANKS, 0, LOG, MarshintineStates114.LOG_BIRCH, MarshintineDecor.MAT_DARK, false, false);
                default -> new Style(PLANKS, 0, LOG, 0, MarshintineDecor.MAT_DARK, false, true);   // snowy woodland
            };
        }
    }

    /** Fills ground cells at their own surface height (top block only). */
    static void ground(Village v, long seed, int x0, int z0, int x1, int z1, int id, int meta) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            int s = col(seed, x, z).surface;
            op(v, x, s, z, x, s, z, id, meta, 0);
            op(v, x, s + 1, z, x, s + 14, z, AIR, 0, 0);   // clear grass, flowers and any tree standing on the lane
        }
    }

    static void lanternPost(Village v, long seed, int x, int z, Random r) {
        int s = col(seed, x, z).surface;
        op(v, x, s + 1, z, x, s + 2, z, FENCE, 0, 0);
        if (r.nextInt(3) != 0) op(v, x, s + 3, z, x, s + 3, z, LANTERN, 0, 0);   // some lanterns have long gone
    }

    static void signpost(Village v, long seed, int x, int z) {
        int s = col(seed, x, z).surface;
        op(v, x, s + 1, z, x, s + 1, z, SIGNPOST, 0, 0);
    }

    static void well(Village v, int x, int y, int z) {
        op(v, x - 1, y - 4, z - 1, x + 1, y + 1, z + 1, COBBLE, 0, 0);
        op(v, x, y - 3, z, x, y, z, WATER, 0, 0);
        op(v, x, y + 1, z, x, y + 1, z, AIR, 0, 0);
        for (int[] o : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) op(v, x + o[0], y + 2, z + o[1], x + o[0], y + 3, z + o[1], FENCE, 0, 0);
        op(v, x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, SLAB, 0, 35);
    }

    /** A rotting plank dock running out over the water. */
    static void dock(Village v, int x, int z, int[] d, Random r) {
        int len = 5 + r.nextInt(4);
        for (int k = 0; k < len; k++) {
            int px = x + d[0] * k, pz = z + d[1] * k;
            for (int w = -1; w <= 1; w++) {
                int qx = px + (d[0] == 0 ? w : 0), qz = pz + (d[1] == 0 ? w : 0);
                op(v, qx, SEA_LEVEL + 1, qz, qx, SEA_LEVEL + 1, qz, PLANKS, 0, 18);
            }
            if (k % 3 == 2) for (int w : new int[]{-1, 1}) {
                int qx = px + (d[0] == 0 ? w : 0), qz = pz + (d[1] == 0 ? w : 0);
                op(v, qx, SEA_LEVEL - 3, qz, qx, SEA_LEVEL, qz, FENCE, 0, 0);   // piles
            }
        }
    }

    /** A pen of broken fencing with a little hay inside. */
    static void pen(Village v, long seed, int x, int z, Random r) {
        int y = col(seed, x, z).surface;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
            if (edge) op(v, x + dx, y + 1, z + dz, x + dx, y + 1, z + dz, FENCE, 0, 35);
            else op(v, x + dx, y + 1, z + dz, x + dx, y + 2, z + dz, AIR, 0, 0);
        }
        op(v, x + 1, y + 1, z + 1, x + 2, y + 1, z + 1, THATCH, 0, 30);
    }

    /** An overgrown barley plot: dirt rows gone back to grass, the barley run wild. */
    static void barley(Village v, long seed, int x, int z, Random r) {
        int y = col(seed, x, z).surface;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -3; dz <= 3; dz++) {
            boolean rowGap = (dx & 1) != 0;
            op(v, x + dx, y, z + dz, x + dx, y, z + dz, rowGap ? GRASS : DIRT, 0, 0);
            op(v, x + dx, y + 1, z + dz, x + dx, y + 2, z + dz, AIR, 0, 0);
            if (!rowGap) op(v, x + dx, y + 1, z + dz, x + dx, y + 1, z + dz, r.nextInt(3) == 0 ? BARLEY_YOUNG : BARLEY_RIPE, 0, 40);
        }
    }

    /**
     * A cottage centred on (x, z): 7 x 9 (ridge along the lane), timber frame at the corners, walls of the style's
     * material with a door gap facing the lane, a pitched roof, and plenty of ruin. Returns false when the ground slopes.
     */
    static boolean cottage(Village v, long seed, int x, int z, boolean alongX, Style st, Random r, boolean cellar, int side, int[] lane) {
        int hw = alongX ? 4 : 3, hd = alongX ? 3 : 4;   // half sizes in x and z
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -hw; dx <= hw; dx += hw) for (int dz = -hd; dz <= hd; dz += hd) { int s = col(seed, x + dx, z + dz).surface; lo = Math.min(lo, s); hi = Math.max(hi, s); }
        if (hi - lo > 4 || col(seed, x, z).ocean) return false;
        int y = hi;   // floor level (built up on a cobble footing where the ground drops away)
        int x0 = x - hw, x1 = x + hw, z0 = z - hd, z1 = z + hd;
        op(v, x0, lo - 2, z0, x1, y, z1, COBBLE, 0, 0);                      // footing
        op(v, x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, PLANKS, 0, 12);           // floorboards (some rotted through)
        op(v, x0 - 1, y + 1, z0 - 1, x1 + 1, y + 14, z1 + 1, AIR, 0, 0);      // clear the site (and any tree on it)
        int wallTop = y + 3;
        op(v, x0, y + 1, z0, x1, wallTop, z1, st.wall, st.wallMeta, 14);      // walls (decay knocks holes)
        op(v, x0, y + 1, z0, x1, y + 2, z1, MOSS, 0, 88);                     // moss creeping over the lower walls
        op(v, x0 + 1, y + 1, z0 + 1, x1 - 1, wallTop, z1 - 1, AIR, 0, 0);     // inside
        op(v, x0 + 1, y + 1, z0 + 1, x1 - 1, y + 1, z1 - 1, FERN, 0, 88);     // ferns through the floorboards
        for (int[] cnr : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) op(v, cnr[0], y + 1, cnr[1], cnr[0], wallTop, cnr[1], st.frame, st.frameMeta, 0);
        // windows on the long walls and a door gap facing the lane
        if (alongX) { op(v, x - 2, y + 2, z0, x - 2, y + 2, z1, AIR, 0, 0); op(v, x + 2, y + 2, z0, x + 2, y + 2, z1, AIR, 0, 0); }
        else { op(v, x0, y + 2, z - 2, x1, y + 2, z - 2, AIR, 0, 0); op(v, x0, y + 2, z + 2, x1, y + 2, z + 2, AIR, 0, 0); }
        int doorX = lane[1] != 0 ? (side > 0 ? x0 : x1) : x, doorZ = lane[0] != 0 ? (side > 0 ? z0 : z1) : z;
        op(v, doorX, y + 1, doorZ, doorX, y + 2, doorZ, AIR, 0, 0);
        // the pitched roof: rows rising from both long sides to a ridge
        int span = alongX ? (z1 - z0) : (x1 - x0), rows = span / 2;
        for (int k = 0; k <= rows; k++) {
            int ry = wallTop + 1 + k;
            if (k == rows && span % 2 == 0) {   // the ridge row
                if (alongX) op(v, x0, ry, z0 + k, x1, ry, z0 + k, st.thatchRoof ? THATCH : SLAB, 0, 20);
                else op(v, x0 + k, ry, z0, x0 + k, ry, z1, st.thatchRoof ? THATCH : SLAB, 0, 20);
                continue;
            }
            int decay = 22;
            if (alongX) {
                op(v, x0, ry, z0 + k, x1, ry, z0 + k, ROOF, MarshintineDecor.roofMeta(st.roofMat, 2), decay);   // rises toward +z
                op(v, x0, ry, z1 - k, x1, ry, z1 - k, ROOF, MarshintineDecor.roofMeta(st.roofMat, 0), decay);   // rises toward -z
                if (z0 + k + 1 <= z1 - k - 1) { op(v, x0, ry, z0 + k + 1, x0, ry, z1 - k - 1, st.wall, st.wallMeta, 10); op(v, x1, ry, z0 + k + 1, x1, ry, z1 - k - 1, st.wall, st.wallMeta, 10); }   // gables
            } else {
                op(v, x0 + k, ry, z0, x0 + k, ry, z1, ROOF, MarshintineDecor.roofMeta(st.roofMat, 1), decay);
                op(v, x1 - k, ry, z0, x1 - k, ry, z1, ROOF, MarshintineDecor.roofMeta(st.roofMat, 3), decay);
                if (x0 + k + 1 <= x1 - k - 1) { op(v, x0 + k + 1, ry, z0, x1 - k - 1, ry, z0, st.wall, st.wallMeta, 10); op(v, x0 + k + 1, ry, z1, x1 - k - 1, ry, z1, st.wall, st.wallMeta, 10); }
            }
            // the loft under the roof stays open
            if (alongX) { if (z0 + k + 1 <= z1 - k - 1) op(v, x0 + 1, ry, z0 + k + 1, x1 - 1, ry, z1 - k - 1, AIR, 0, 0); }
            else if (x0 + k + 1 <= x1 - k - 1) op(v, x0 + k + 1, ry, z0 + 1, x1 - k - 1, ry, z1 - 1, AIR, 0, 0);
        }
        // what was left behind; nature moving in
        int cxIn = (x0 + x1) / 2, czIn = (z0 + z1) / 2;
        int sx = alongX ? x0 + 1 : x1 - 1, sz = alongX ? z1 - 1 : z0 + 1;
        if (cellar) {
            op(v, x0 + 1, y - 4, z0 + 1, x1 - 1, y - 1, z1 - 1, AIR, 0, 0);
            op(v, x0, y - 5, z0, x1, y - 5, z1, COBBLE, 0, 0);
            op(v, cxIn, y, czIn, cxIn, y, czIn, AIR, 0, 0);                        // a hole in the floor where the hatch was
            op(v, x0 + 2, y - 4, z0 + 2, x0 + 2, y - 4, z0 + 2, MarshintineNewBlocks.MONSTER_CAGE, Math.max(0, MarshintineMobTuning.kindOf("drovi")) & 31, 0);
            op(v, x1 - 1, y - 4, z1 - 1, x1 - 1, y - 4, z1 - 1, MarshintineNewBlocks.COBWEB, 0, 0);
            v.ops.add(new Op(x1 - 1, y - 4, z0 + 1, x1 - 1, y - 4, z0 + 1, CHEST, 0, 0, "marshintine:village_cellar_chest"));
            v.cellar = new int[]{x1 - 1, y - 4, z0 + 1};
        }
        if (r.nextInt(3) != 0) v.ops.add(new Op(sx, y + 1, sz, sx, y + 1, sz, CHEST, 0, 0, "marshintine:abandoned_village_chest"));
        else op(v, sx, y + 1, sz, sx, y + 1, sz, PLANKS, MarshintineDecor.WOOD_BARREL, 0);
        if (r.nextInt(2) == 0) op(v, alongX ? x1 - 1 : x0 + 1, y + 1, alongX ? z0 + 1 : z1 - 1, alongX ? x1 - 1 : x0 + 1, y + 1, alongX ? z0 + 1 : z1 - 1, CRAFTING, 0, 0);
        op(v, cxIn, wallTop, czIn, cxIn, wallTop, czIn, COBWEB, 0, 30);
        v.houses.add(new int[]{x0, z0, x1, z1, y});
        return true;
    }

    static void op(Village v, int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta, int decay) {
        v.ops.add(new Op(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), id, meta, decay, null));
    }

    // ------------------------------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------------------------------

    public static void generate(Chunk ch, long seed, MarshintineWorldgenSettings s) {
        if (!on(s) || !MarshintineStructureRules.enabled("marshintine:abandoned_village", true)) return;
        int x0 = ch.cx * 16, z0 = ch.cz * 16;
        int gx = Math.floorDiv(x0 + 8, CELL), gz = Math.floorDiv(z0 + 8, CELL);
        Village v = plan(seed, gx, gz);
        if (v == null || x0 + 15 < v.x - REACH - 16 || x0 > v.x + REACH + 16 || z0 + 15 < v.z - REACH - 16 || z0 > v.z + REACH + 16) return;
        for (Op o : v.ops) {
            int ax = Math.max(o.x0(), x0), bx = Math.min(o.x1(), x0 + 15), az = Math.max(o.z0(), z0), bz = Math.min(o.z1(), z0 + 15);
            if (ax > bx || az > bz) continue;
            for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) for (int y = o.y0(); y <= o.y1(); y++) {
                if (y <= InfiniteChunkWorld.MIN_Y + 4 || y >= InfiniteChunkWorld.MAX_Y) continue;
                if (o.decay() > 0 && (MarshintineNoise.hash(seed ^ S_VILLAGE ^ o.id(), x, y, z) % 100) < o.decay()) continue;   // the ruin: this one fell
                int lx = x - x0, lz = z - z0;
                if (o.id() == AIR && (ch.get(lx, y, lz) & 0xFF) == WATER) continue;   // never drain a pond or the sea
                ch.set(lx, y, lz, (byte) o.id()); ch.setMeta(lx, y, lz, o.meta());
                if (o.loot() != null) MarshintineLootEngine.registerLootChest(x, y, z, MarshintineLootEngine.has(o.loot()) ? o.loot() : "marshintine:village_hut_chest");
            }
        }
    }

    /** The planned villages within a square around (x, z) (tests and maps). */
    public static List<Village> near(long seed, int x, int z, int radius) {
        List<Village> out = new ArrayList<>();
        for (int gx = Math.floorDiv(x - radius, CELL); gx <= Math.floorDiv(x + radius, CELL); gx++)
            for (int gz = Math.floorDiv(z - radius, CELL); gz <= Math.floorDiv(z + radius, CELL); gz++) { Village v = plan(seed, gx, gz); if (v != null) out.add(v); }
        return out;
    }
}
