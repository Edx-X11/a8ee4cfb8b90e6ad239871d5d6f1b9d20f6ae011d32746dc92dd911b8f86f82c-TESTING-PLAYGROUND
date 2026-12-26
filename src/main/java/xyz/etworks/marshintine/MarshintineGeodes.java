package xyz.etworks.marshintine;

import java.util.Random;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;
import static xyz.etworks.marshintine.MarshintineNoise.*;

/**
 * Crystal and Corundum Geodes (Alpha v0.1.14): hollow stone eggs 10 to 18 blocks across, between Y -85 and 25.
 * Outside in: a basalt shell, a calcite rind, then a lining of rose crystal studded with budding rose crystal and
 * budding corundum, and a hollow heart where rose crystal, corundum and marshdust clusters grow from floor and ceiling.
 * <p>
 * Each geode is planned from its 64-block grid cell alone (a pure function of the seed), and every chunk it touches
 * paints its own part, so a geode crossing chunk borders is always whole. Budding blocks keep growing new buds near
 * the player ({@link #tick}), and the crystals chime.
 */
public final class MarshintineGeodes {
    private MarshintineGeodes() {}

    static final long S_GEODE = 0x47454F32L;
    public static final int CELL = 64, MIN_Y = -85, MAX_Y_TOP = 25, MIN_R = 5, MAX_R = 9;

    /** A planned geode: centre, radius (5..9, so 10..18 blocks across), and its own random stream seed. */
    public record Plan(int x, int y, int z, int r, long seed) {}

    private static final java.util.Map<Long, java.util.Optional<Plan>> PLANS = new java.util.concurrent.ConcurrentHashMap<>();
    public static void reset() { PLANS.clear(); }

    /** The geode of grid cell (gx, gz), or null when the cell has none (one cell in two has one). */
    public static Plan plan(long seed, int gx, int gz) {
        long key = (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL) ^ seed * 31;
        return PLANS.computeIfAbsent(key, k -> java.util.Optional.ofNullable(makePlan(seed, gx, gz))).orElse(null);
    }

    static Plan makePlan(long seed, int gx, int gz) {
        long h = hash(seed ^ S_GEODE, gx, gz);
        if ((h & 1) != 0) return null;
        int r = MIN_R + (int) ((h >>> 8) % (MAX_R - MIN_R + 1));
        int x = gx * CELL + 12 + (int) ((h >>> 16) % (CELL - 24)), z = gz * CELL + 12 + (int) ((h >>> 28) % (CELL - 24));
        int y = MIN_Y + r + (int) ((h >>> 40) % (MAX_Y_TOP - MIN_Y - 2 * r));
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        int ground = MarshintineTerrainGen.column(seed, x, z, s, null).surface;   // stay well under the ground or sea floor
        if (y + r + 6 > ground) return null;
        return new Plan(x, y, z, r, hash(seed ^ S_GEODE ^ 0x5EED, gx, gz));
    }

    static final byte AIR = 0, ROSE_CRYSTAL = 7, WATER = 6, BEDROCK = (byte) 170, CHEST = 14, SMOOTH = 25, CLUSTER = 48;

    /** Paints every geode that reaches into this chunk. */
    public static void generate(Chunk c, long seed, int worldType, int roof) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        int gx0 = Math.floorDiv(x0 - MAX_R - 2, CELL), gx1 = Math.floorDiv(x0 + 15 + MAX_R + 2, CELL);
        int gz0 = Math.floorDiv(z0 - MAX_R - 2, CELL), gz1 = Math.floorDiv(z0 + 15 + MAX_R + 2, CELL);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            Plan p = plan(seed, gx, gz);
            if (p != null) paint(c, p, worldType);
        }
    }

    /** Distance of a cell from the plan's centre, measured in radii, with a lumpy outline. */
    static double dist(Plan p, int x, int y, int z) {
        double dx = x - p.x, dy = (y - p.y) * 1.15, dz = z - p.z;
        double wob = noise3(p.seed, x * 0.21, y * 0.21, z * 0.21) * 0.9;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) + wob;
    }

    static void paint(Chunk c, Plan p, int worldType) {
        int x0 = c.cx * 16, z0 = c.cz * 16, r = p.r;
        for (int x = Math.max(x0, p.x - r - 2); x <= Math.min(x0 + 15, p.x + r + 2); x++)
            for (int z = Math.max(z0, p.z - r - 2); z <= Math.min(z0 + 15, p.z + r + 2); z++)
                for (int y = p.y - r - 2; y <= p.y + r + 2; y++) {
                    if (y <= InfiniteChunkWorld.MIN_Y + 4 || y >= InfiniteChunkWorld.MAX_Y) continue;
                    int lx = x - x0, lz = z - z0;
                    byte here = c.get(lx, y, lz);
                    if (here == BEDROCK || here == WATER) continue;
                    double d = dist(p, x, y, z);
                    if (d > r) continue;
                    long h = hash(p.seed, x, y, z);
                    if (d > r - 1.0) set(c, lx, y, lz, SMOOTH, MarshintineStates114.S_BASALT);
                    else if (d > r - 2.0) set(c, lx, y, lz, SMOOTH, MarshintineStates114.S_CALCITE);
                    else if (d > r - 3.0) {
                        int roll = (int) (h & 63);
                        if (roll < 6) set(c, lx, y, lz, SMOOTH, MarshintineStates114.S_BUDDING_ROSE);
                        else if (roll < 10) set(c, lx, y, lz, SMOOTH, MarshintineStates114.S_BUDDING_CORUNDUM);
                        else set(c, lx, y, lz, ROSE_CRYSTAL, 0);
                    } else set(c, lx, y, lz, AIR, 0);
                }
        // clusters on the lining: buds and full crystals on floor and ceiling (the lining is painted above, so look it up)
        for (int x = Math.max(x0, p.x - r); x <= Math.min(x0 + 15, p.x + r); x++)
            for (int z = Math.max(z0, p.z - r); z <= Math.min(z0 + 15, p.z + r); z++)
                for (int y = p.y - r + 1; y <= p.y + r - 1; y++) {
                    int lx = x - x0, lz = z - z0;
                    if (c.get(lx, y, lz) != AIR || dist(p, x, y, z) > r - 3.0) continue;
                    boolean floor = lining(c, lx, y - 1, lz), ceil = lining(c, lx, y + 1, lz);
                    if (!floor && !ceil) continue;
                    long h = hash(p.seed ^ 0xC1, x, y, z);
                    boolean budding = budding(c, lx, floor ? y - 1 : y + 1, lz);
                    if ((h & 7) >= (budding ? 5 : 2)) continue;
                    int kindRoll = (int) ((h >>> 8) % 10);
                    int kind = kindRoll < 5 ? MarshintineStates114.C_ROSE : kindRoll < 8 ? MarshintineStates114.C_CORUNDUM : MarshintineStates114.C_MARSHDUST;
                    int stage = (int) ((h >>> 16) & 3);
                    int meta = MarshintineStates114.clusterMeta(kind, stage, !floor);   // (0 is the plain standing corundum cluster)
                    c.set(lx, y, lz, CLUSTER); c.setMeta(lx, y, lz, meta);
                }
        // one geode in four keeps a little cache left by an earlier prospector
        if ((p.seed & 3) == 0 && p.x >= x0 && p.x < x0 + 16 && p.z >= z0 && p.z < z0 + 16) {
            int y = p.y - r + 3;
            while (y < p.y && c.get(p.x - x0, y, p.z - z0) != AIR) y++;
            if (c.get(p.x - x0, y, p.z - z0) == AIR) {
                set(c, p.x - x0, y, p.z - z0, CHEST, 0);
                MarshintineLootEngine.registerLootChest(p.x, y, p.z, "marshintine:geode_chamber_chest");
            }
        }
    }

    static void set(Chunk c, int lx, int y, int lz, byte id, int meta) { c.set(lx, y, lz, id); c.setMeta(lx, y, lz, meta); }
    static boolean lining(Chunk c, int lx, int y, int lz) {
        byte b = c.get(lx, y, lz);
        return b == ROSE_CRYSTAL || (b == SMOOTH && c.meta(lx, y, lz) >= MarshintineStates114.S_BASALT);
    }
    static boolean budding(Chunk c, int lx, int y, int lz) { return c.get(lx, y, lz) == SMOOTH && MarshintineStates114.isBudding(SMOOTH, c.meta(lx, y, lz)); }

    // ------------------------------------------------------------------------------------------
    // Growth and chimes (game thread)
    // ------------------------------------------------------------------------------------------

    private static float growTimer, chimeTimer;

    /**
     * Grows buds on budding crystal near the player and plays a chime now and then when crystals are close by.
     * Samples random cells (cheap, only loaded chunks); a budding block grows a small bud above or below it, and an
     * existing bud there grows one stage, until it is a full cluster. {@code host} is false on a co-op guest, whose
     * world follows the host's changes instead of growing its own.
     */
    public static void tick(float dt, InfiniteChunkWorld w, double px, double py, double pz, Random rng, boolean host) {
        growTimer -= dt; chimeTimer -= dt;
        if (growTimer > 0) return;
        growTimer = 1f;
        int bx = (int) Math.floor(px), by = (int) Math.floor(py), bz = (int) Math.floor(pz);
        int nearCrystals = 0;
        for (int i = 0; i < 160; i++) {
            int x = bx + rng.nextInt(48) - 24, y = by + rng.nextInt(32) - 16, z = bz + rng.nextInt(48) - 24;
            int id = w.getBlockIfLoaded(x, y, z) & 0xFF;
            if (id == CLUSTER && Math.abs(x - bx) < 10 && Math.abs(y - by) < 10 && Math.abs(z - bz) < 10) nearCrystals++;
            if (!host || id != SMOOTH) continue;
            if (MarshintineStates114.isBudding(id, w.getMeta(x, y, z))) grow(w, x, y, z, rng);
        }
        if (nearCrystals > 0 && chimeTimer <= 0 && rng.nextInt(3) == 0) {
            chimeTimer = 2.5f + rng.nextFloat() * 4f;
            MarshintineSubtitles.from(bx, bz);
            SoundEngine.playChime(0.8 + rng.nextDouble() * 0.7, Math.min(1f, 0.4f + nearCrystals * 0.2f));
        }
    }

    /**
     * One growth step of the budding block at (x, y, z): a small bud appears on its top or underside (hanging there), or
     * the bud already there grows a stage; a large bud becomes a full cluster. Returns true when something changed.
     */
    public static boolean grow(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        int meta = w.getMeta(x, y, z);
        if (!MarshintineStates114.isBudding(w.getBlockIfLoaded(x, y, z), meta)) return false;
        boolean up = rng.nextBoolean();
        int ty = y + (up ? 1 : -1);
        int tid = w.getBlockIfLoaded(x, ty, z) & 0xFF, tm = w.getMeta(x, ty, z);
        int kind = meta == MarshintineStates114.S_BUDDING_ROSE ? MarshintineStates114.C_ROSE : MarshintineStates114.C_CORUNDUM;
        if (tid == 0) { w.setBlock(x, ty, z, CLUSTER, MarshintineStates114.clusterMeta(kind, 1, !up)); return true; }
        if (tid == CLUSTER && MarshintineStates114.clusterStage(tm) != 0 && !MarshintineLamps.isCandleMeta(tm)) {   /* v0.1.151 never grow a candle */
            int stage = MarshintineStates114.clusterStage(tm), next = stage == 3 ? 0 : stage + 1;   // large bud -> full cluster
            w.setMeta(x, ty, z, MarshintineStates114.clusterMeta(MarshintineStates114.clusterKind(tm), next, MarshintineStates114.clusterHanging(tm)));
            return true;
        }
        return false;
    }

    /** Planned geodes within a square around (x, z) (tests and the map). */
    public static java.util.List<Plan> near(long seed, int x, int z, int radius) {
        java.util.List<Plan> out = new java.util.ArrayList<>();
        for (int gx = Math.floorDiv(x - radius, CELL); gx <= Math.floorDiv(x + radius, CELL); gx++)
            for (int gz = Math.floorDiv(z - radius, CELL); gz <= Math.floorDiv(z + radius, CELL); gz++) { Plan p = plan(seed, gx, gz); if (p != null) out.add(p); }
        return out;
    }
}
