package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Off-thread terrain mesh builder.
 *
 * All world reads go through an immutable Snapshot captured on the render thread with
 * InfiniteChunkWorld.getBlockIfLoaded(...), so mesh workers never trigger synchronous chunk generation
 * and never touch the live block arrays while chunks are being edited or generated.
 *
 * Vertex layout (interleaved, 10 floats): x, y, z, localU, localV, r, g, b, tileU, tileV
 * localU/localV are greedy quad spans in tile units; the terrain shader repeats the atlas tile
 * with fract() and offsets by (tileU, tileV). Opaque geometry and batched water quads are packed
 * separately; the render thread uploads both to per-chunk VBOs via glBufferData.
 */
public final class MarshintineMeshBuilder {
    /** v0.1.19: the season's grass and leaf tint (null in summer or with seasons off). */
    public static volatile float[] seasonTint;

    // Block ids mirrored from MarshintineGameApp
    private static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, WATER = 6, ROSE_CRYSTAL = 7, ROSE_KILN = 8,
        ROSE_FLOWER = 9, PLANKS = 10, CRAFTING_TABLE = 11, TORCH = 13, CHEST = 14, SAPLING = 23, SMOOTH_STONE = 25, CLEAR_GLASS = 26,
        BED = 29, WOOL = 30, BED_HEAD = 31, SNOW_BLOCK = 32, DOOR_CLOSED = 33, LEVER_OFF = 34, ROSE_DUST = 35, DOOR_OPEN = 36, LEVER_ON = 37,
        ENCHANT_TABLE = 38, MAGMA = 39, BOOKSHELF = 40, QUICKSAND = 42, TIMBER_POST = 45, CORUNDUM_CLUSTER = 48, VERTICAL_SLAB = 52,
        TIMBER_STAIRS = 53, TINY_POTATO = 54, IRON_ROD = 55, GRAVISAND = 57, STONE_LAMP = 58, HOLLOW_LOG = 59, JUKEBOX = 60, STOOL = 61,
        PAPER_LANTERN = 62, THATCH = 63, FEEDING_TROUGH = 64, TIMBER_SLAB = 65, SLATE_WALL = 66, TIMBER_FENCE = 67, FENCE_GATE = 68,
        GLASS_PANE = 69, LADDER = 70, FENCE_GATE_OPEN = 71, CAMPFIRE = 72, SIGNPOST = 73, LANTERN = 82, GLOW_LICHEN = 95, SUGAR_REEDS = 99,
        HEATHER_FERN = 100, BERRY_BUSH = 101, WOODEN_LADDER = 21, OLD_FENCE = 22, COBALT_ORE = 83, AMETHYST_ORE = 84, ROSE_DIAMOND_UNUSED = 85, SKY_CLOUD = 51, TINKER_STATION = 88;

    public static final int FLOATS_PER_VERTEX = 15; // x,y,z, localU, localV, r,g,b, tileU, tileV, skyLight, blockLight, + v0.1.148 block light r,g,b
    public static final int PAD = 6;                              // covers light radius (6) + AO border (1)
    public static final int SPAN = 16 + PAD * 2;                  // 28 columns per side
    /** Value of {@link MeshData#deepCutY} when a chunk has no separate cave section. */
    public static final int NO_CUT = Integer.MIN_VALUE;
    private static final byte ICE = (byte) 156, PACKED_ICE = (byte) 157,
        CORAL_FAN = (byte) 165, SEA_GRASS = (byte) 166, KELP = (byte) 167, BEDROCK = (byte) 170, COBBLE_SLAB = (byte) 179, ROSE_GLASS_B = (byte) 194;

    /** Full opaque cube: hides neighbouring faces, casts AO and counts for the cave cut. Indexed by id & 0xFF. */
    private static final boolean[] OCCLUDER = new boolean[256];
    /** Neighbour that leaves a cube face visible (air, props, plants, see-through blocks). */
    private static final boolean[] OPEN = new boolean[256];
    /** Cross-billboard plants and sprites. */
    private static final boolean[] CROSS = new boolean[256];
    /** Plants that live inside water: the water around them is drawn as if they were water. */
    private static final boolean[] WATERLOGGED = new boolean[256];
    /** Sky-light cost of entering a block: 0 = blocks light, 1 = air and see-through blocks, 2 = leaves. */
    private static final byte[] LIGHT_COST = new byte[256];
    /** Light level (0..15) to brightness, like the classic table: 15 -> 1.0, 14 -> 0.78, 12 -> 0.57, 8 -> 0.25. */
    private static final float[] LEVEL_CURVE = new float[16];
    static {
        java.util.Arrays.fill(OCCLUDER, true);
        int[] notOccluding = {0, 6, 9, 13, 21, 22, 23, 26, 194, 208, 209, 210, 211, 212, 213, 214, 221, 222, 223, 224, 33, 34, 35, 36, 37, 44, 48, 49, 54, 58, 61, 62, 63, 66, 67, 68, 69, 70, 71, 82,
                95, 99, 100, 101, 156, 158, 159, 160, 161, 165, 166, 167};
        for (int id : notOccluding) OCCLUDER[id] = false;
        int[] open = {0, 9, 21, 22, 23, 13, 194, 208, 209, 210, 211, 212, 213, 214, 221, 222, 223, 224, 29, 31, 33, 36, 34, 37, 35, 38, 44, 45, 48, 52, 53, 54, 55, 59, 61, 62, 65, 66, 67, 68, 71, 69, 70,
                72, 73, 82, 95, 99, 100, 101, 158, 159, 160, 161, 165, 166, 167};
        for (int id : open) OPEN[id] = true;
        int[] cross = {9, 23, 13, 48, 95, 99, 100, 101, 158, 159, 160, 161, 165, 166, 167};
        for (int id : cross) CROSS[id] = true;
        // v0.1.6 blocks: cubes cull like stone; sprites and shapes are see-through
        for (int id = MarshintineNewBlocks.FIRST; id <= MarshintineNewBlocks.LAST; id++) {
            boolean cube = MarshintineNewBlocks.isCube(id);
            OCCLUDER[id] = cube; OPEN[id] = !cube; CROSS[id] = MarshintineNewBlocks.isCross(id);
        }
        // Cobblestone slab and the waterlogged variants (173+) share their dry block's shape and culling
        OCCLUDER[COBBLE_SLAB & 0xFF] = true; OPEN[COBBLE_SLAB & 0xFF] = true;
        for (int id = 0; id < 256; id++) {
            if (MarshintineWaterlogging.isWaterlogged(id)) WATERLOGGED[id] = true;
            if (MarshintineWaterlogging.isVariant(id)) {
                int dry = MarshintineWaterlogging.dryOf(id);
                OCCLUDER[id] = OCCLUDER[dry]; OPEN[id] = OPEN[dry]; CROSS[id] = false;
            }
        }
        // Sky light: full cubes stop it, leaves let it through at a cost of 2 per block, everything else costs 1
        OCCLUDER[ROSE_KILN] = false; OCCLUDER[CHEST] = false; OPEN[ROSE_KILN] = true; OPEN[CHEST] = true;   /* v0.1.165: and the faces behind them are drawn (they were culled, leaving see-through gaps round a chest) */   /* v0.1.165 the chest is a model too (light passes it, as in the wild) */   /* v0.1.164 the kiln is a model now (a mouth and a chimney), but still stops light */
        for (int id = 0; id < 256; id++) LIGHT_COST[id] = (byte) ((OCCLUDER[id] && !OPEN[id]) ? 0 : 1);
        LIGHT_COST[LEAVES & 0xFF] = 2; LIGHT_COST[97] = 2; LIGHT_COST[ROSE_KILN] = 0;
        for (int l = 0; l <= 15; l++) { float f = l / 15f; LEVEL_CURVE[l] = l == 0 ? 0f : f / (4f - 3f * f); }
    }
    public static boolean isWaterlogged(byte b) { return WATERLOGGED[b & 0xFF]; }

    private static final boolean[] BASE_OCCLUDER = OCCLUDER.clone(), BASE_OPEN = OPEN.clone(), BASE_CROSS = CROSS.clone();
    private static final byte[] BASE_LIGHT_COST = LIGHT_COST.clone();

    /** Render pass the built-in tables give a block (see {@link MarshintineBlockData#PASS_NAMES}). */
    public static byte defaultRenderPass(int id) {
        int b = id & 0xFF;
        if (b == 0) return MarshintineBlockData.PASS_AIR;
        if (b == 6) return MarshintineBlockData.PASS_WATER;
        if (b == 156 || b == 26 || b == 69 || b == 194) return MarshintineBlockData.PASS_TRANSLUCENT;
        if (BASE_CROSS[b]) return MarshintineBlockData.PASS_CROSS;
        if (BASE_OCCLUDER[b] && !BASE_OPEN[b]) return MarshintineBlockData.PASS_OPAQUE;
        return MarshintineBlockData.PASS_CUTOUT;
    }

    /**
     * Re-derives culling for blocks whose data-file render pass differs from the built-in one (opaque, cutout and
     * cross can be swapped; water and translucent keep their dedicated code). Call after the block data changes,
     * then remesh.
     */
    public static void applyRenderPasses() {
        for (int id = 1; id < 256; id++) {
            OCCLUDER[id] = BASE_OCCLUDER[id]; OPEN[id] = BASE_OPEN[id]; CROSS[id] = BASE_CROSS[id]; LIGHT_COST[id] = BASE_LIGHT_COST[id];
            byte want = MarshintineBlockData.renderPass(id);
            if (want == MarshintineBlockData.defaultRenderPassOf(id) || id == 6) continue;
            switch (want) {
                case MarshintineBlockData.PASS_OPAQUE -> { OCCLUDER[id] = true; OPEN[id] = false; CROSS[id] = false; LIGHT_COST[id] = 0; }
                case MarshintineBlockData.PASS_CUTOUT -> { OCCLUDER[id] = false; OPEN[id] = true; CROSS[id] = false; LIGHT_COST[id] = 1; }
                case MarshintineBlockData.PASS_CROSS -> { OCCLUDER[id] = false; OPEN[id] = true; CROSS[id] = true; LIGHT_COST[id] = 1; }
                default -> { }
            }
        }
    }

    private MarshintineMeshBuilder() {}

    /** Immutable chunk-centred block snapshot (indexed by local coords that may range -PAD..15+PAD). */
    public static final class Snapshot {
        public final int baseWx, baseWz;
        public final long seed;
        /** Lowest world Y held (the lowest allocated section nearby, v0.1.18) and number of Y levels held: the column up to the highest block nearby. */
        public final int yBase, yCount;
        public final byte[] blocks;
        /** Water levels for the padded area (0 = source); null when no chunk in range has flowing water. */
        public byte[] fluid = null;
        /** Block states for the padded area (v0.1.6); null when no chunk in range has any. */
        public byte[] meta = null;
        /** v0.1.170 flattened ids for the padded area (0 = the legacy byte); null when no chunk in range has any. */
        public short[] ext = null;
        public final double playerX, playerY, playerZ;
        public final int heldItem;
        public final float lightTime;
        /** When false the builder skips cave geometry below the chunk's deep-cut height (far chunks never draw it). */
        public boolean includeDeep = true;
        /** v0.1.175: the next band down the column (meshed on its own and joined to this one), or null. */
        public Snapshot below;
        /** v0.1.175: for a lower band, per padded column, whether something above it keeps the sky off (null = none). */
        public boolean[] capped;

        public Snapshot(int baseWx, int baseWz, long seed, double playerX, double playerY, double playerZ, int heldItem, float lightTime) {
            this(baseWx, baseWz, seed, playerX, playerY, playerZ, heldItem, lightTime, InfiniteChunkWorld.MIN_Y, 16);
        }

        public Snapshot(int baseWx, int baseWz, long seed, double playerX, double playerY, double playerZ, int heldItem, float lightTime,
                        int yBase, int yCount) {
            this.baseWx = baseWx; this.baseWz = baseWz; this.seed = seed;
            this.yBase = yBase; this.yCount = yCount;
            this.blocks = new byte[SPAN * SPAN * yCount];
            this.playerX = playerX; this.playerY = playerY; this.playerZ = playerZ;
            this.heldItem = heldItem; this.lightTime = lightTime;
        }

        public byte getLocal(int lx, int y, int lz) {
            int ax = lx + PAD, az = lz + PAD, ry = y - yBase;
            if (ry < 0 || ry >= yCount || ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) return 0;
            return blocks[(ax * SPAN + az) * yCount + ry];
        }

        public int metaLocal(int lx, int y, int lz) {
            if (meta == null) return 0;
            int ax = lx + PAD, az = lz + PAD, ry = y - yBase;
            if (ry < 0 || ry >= yCount || ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) return 0;
            return meta[(ax * SPAN + az) * yCount + ry] & 0xFF;
        }

        /** v0.1.170: the flattened id of a cell, 0 when it holds a legacy block. */
        public int extLocal(int lx, int y, int lz) {
            if (ext == null) return 0;
            int ax = lx + PAD, az = lz + PAD, ry = y - yBase;
            if (ry < 0 || ry >= yCount || ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) return 0;
            return ext[(ax * SPAN + az) * yCount + ry] & 0xFFFF;
        }

        public int fluidLocal(int lx, int y, int lz) {
            if (fluid == null) return 0;
            int ax = lx + PAD, az = lz + PAD, ry = y - yBase;
            if (ry < 0 || ry >= yCount || ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) return 0;
            return fluid[(ax * SPAN + az) * yCount + ry];
        }

        /** Highest Y (exclusive) held in this snapshot. */
        public int yTop() { return yBase + yCount; }
    }

    /** Packed vertex payload returned by a worker thread. */
    public static final class MeshData {
        public final float[] opaque;
        public final int opaqueVertices;
        public final float[] water;
        public final int waterVertices;
        /** See-through cubes (ice), drawn in the translucent pass after opaque terrain and water. */
        public float[] translucent = new float[0];
        public int translucentVertices = 0;
        public final int revision;
        /** Cave geometry lying entirely below {@link #deepCutY}; invisible from the surface, drawn only near the player. */
        public final float[] deep;
        public final int deepVertices;
        /** True when the deep section was built (or the chunk has no deep section at all). */
        public final boolean hasDeep;
        /** World Y below which faces were routed to the deep section; 0 = chunk has no deep section. */
        public final int deepCutY;

        public MeshData(float[] opaque, int opaqueVertices, float[] water, int waterVertices, int revision) {
            this(opaque, opaqueVertices, water, waterVertices, new float[0], 0, true, NO_CUT, revision);
        }

        public MeshData(float[] opaque, int opaqueVertices, float[] water, int waterVertices,
                        float[] deep, int deepVertices, boolean hasDeep, int deepCutY, int revision) {
            this.opaque = opaque; this.opaqueVertices = opaqueVertices;
            this.water = water; this.waterVertices = waterVertices;
            this.deep = deep; this.deepVertices = deepVertices;
            this.hasDeep = hasDeep; this.deepCutY = deepCutY;
            this.revision = revision;
        }

        public static MeshData empty(int revision) {
            return new MeshData(new float[0], 0, new float[0], 0, revision);
        }
    }

    /** Captures the padded neighbourhood using getBlockIfLoaded only (never triggers worldgen). */
    public static Snapshot captureSnapshot(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                           double playerX, double playerY, double playerZ, int heldItem, float lightTime) {
        return captureSnapshot(world, c, seed, playerX, playerY, playerZ, heldItem, lightTime, true);
    }

    public static Snapshot captureSnapshot(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                           double playerX, double playerY, double playerZ, int heldItem, float lightTime,
                                           boolean includeDeep) {
        int baseWx = c.cx * InfiniteChunkWorld.CHUNK_W, baseWz = c.cz * InfiniteChunkWorld.CHUNK_D;
        int minCx = Math.floorDiv(baseWx - PAD, 16), maxCx = Math.floorDiv(baseWx + 15 + PAD, 16);
        int minCz = Math.floorDiv(baseWz - PAD, 16), maxCz = Math.floorDiv(baseWz + 15 + PAD, 16);
        // Vertical window: from the bottom of the world to just above the highest allocated section nearby,
        // so the empty sky above the terrain costs nothing.
        // v0.1.18: and from the lowest allocated section nearby, so the empty deep world below costs nothing either
        int topSec = 0, b0 = InfiniteChunkWorld.SECTIONS;
        boolean[] used = new boolean[InfiniteChunkWorld.SECTIONS];   /* v0.1.175: which sections hold anything in the 3x3 */
        for (int ccx = minCx; ccx <= maxCx; ccx++) for (int ccz = minCz; ccz <= maxCz; ccz++) {
            InfiniteChunkWorld.Chunk src = world.chunks.get(InfiniteChunkWorld.key(ccx, ccz));
            if (src == null) continue;
            int hi = src.topSection(), lo = src.bottomSection();
            if (lo < 0) continue;
            topSec = Math.max(topSec, hi); b0 = Math.min(b0, lo);
            for (int si = lo; si <= hi; si++) if (src.sections[si] != null) used[si] = true;
        }
        if (b0 > topSec) b0 = Math.min(topSec, InfiniteChunkWorld.sectionOf(InfiniteChunkWorld.BASE_MIN_Y));
        // v0.1.175 the Taller World: a column 16,384 blocks tall can hold the surface and, thousands of blocks below, the
        // deep sections round a player down there. Holding all of it in one window cost megabytes a chunk, so a column
        // with a long empty gap is meshed as separate bands (see Snapshot.below), each as tall as its own blocks.
        List<int[]> bands = new ArrayList<>();
        int runLo = -1, runHi = -1, gap = 0;
        for (int si = b0; si <= topSec; si++) {
            if (used[si]) { if (runLo < 0) runLo = si; else if (gap >= BAND_GAP) { bands.add(new int[]{runLo, runHi}); runLo = si; } runHi = si; gap = 0; }
            else if (runLo >= 0) gap++;
        }
        if (runLo >= 0) bands.add(new int[]{runLo, runHi});
        if (bands.isEmpty()) bands.add(new int[]{b0, topSec});
        bands.get(0)[0] = Math.min(bands.get(0)[0], b0);
        int[] top = bands.get(bands.size() - 1);
        Snapshot s = band(world, baseWx, baseWz, minCx, maxCx, minCz, maxCz, seed, playerX, playerY, playerZ, heldItem, lightTime, includeDeep,
                bands.size() == 1 ? b0 : top[0], topSec);
        Snapshot at = s;
        for (int b = bands.size() - 2; b >= 0; b--) {   // the lower bands, top to bottom
            int[] r = bands.get(b);
            Snapshot low = band(world, baseWx, baseWz, minCx, maxCx, minCz, maxCz, seed, playerX, playerY, playerZ, heldItem, lightTime, includeDeep, r[0], r[1]);
            low.capped = cappedAbove(world, baseWx, baseWz, r[1]);
            at.below = low; at = low;
        }
        return s;
    }

    /** v0.1.175: sections of empty air (across the 3x3) that split a column into two bands. */
    static final int BAND_GAP = 3;

    /** v0.1.175: per padded column, whether anything lies above section {@code hiSec} (so no sky reaches a band below it). */
    static boolean[] cappedAbove(InfiniteChunkWorld world, int baseWx, int baseWz, int hiSec) {
        boolean[] cap = new boolean[SPAN * SPAN];
        for (int ax = 0; ax < SPAN; ax++) for (int az = 0; az < SPAN; az++) {
            int wx = baseWx + ax - PAD, wz = baseWz + az - PAD;
            InfiniteChunkWorld.Chunk src = world.chunks.get(InfiniteChunkWorld.key(Math.floorDiv(wx, 16), Math.floorDiv(wz, 16)));
            if (src == null) continue;
            int in = (Math.floorMod(wx, 16) << 4) | Math.floorMod(wz, 16);
            outer:
            for (int si = src.topSection(); si > hiSec; si--) {
                byte[] sec = src.sections[si];
                if (sec == null) continue;
                for (int ly = 0; ly < 16; ly++) if (sec[(ly << 8) | in] != 0) { cap[ax * SPAN + az] = true; break outer; }
            }
        }
        return cap;
    }

    /** One vertical band of a snapshot: sections {@code b0} .. {@code topSec} (plus two rows of air above). */
    static Snapshot band(InfiniteChunkWorld world, int baseWx, int baseWz, int minCx, int maxCx, int minCz, int maxCz, long seed,
                         double playerX, double playerY, double playerZ, int heldItem, float lightTime, boolean includeDeep, int b0, int topSec) {
        int yBase = InfiniteChunkWorld.sectionBaseY(b0);
        int yCount = Math.min(InfiniteChunkWorld.MAX_Y - yBase, (topSec - b0 + 1) * 16 + 2);
        Snapshot s = new Snapshot(baseWx, baseWz, seed, playerX, playerY, playerZ, heldItem, lightTime, yBase, yCount);
        s.includeDeep = includeDeep;
        // Copy from the (at most 3x3) loaded chunks overlapping the padded area. Only world.chunks.get()
        // is used here, so this never triggers synchronous worldgen on the render thread.
        for (int ccx = minCx; ccx <= maxCx; ccx++) {
            for (int ccz = minCz; ccz <= maxCz; ccz++) {
                InfiniteChunkWorld.Chunk src = world.chunks.get(InfiniteChunkWorld.key(ccx, ccz));
                if (src == null) continue;
                int chunkBaseX = ccx * 16, chunkBaseZ = ccz * 16;
                for (int clx = 0; clx < 16; clx++) {
                    int ax = chunkBaseX + clx - baseWx + PAD;
                    if (ax < 0 || ax >= SPAN) continue;
                    for (int clz = 0; clz < 16; clz++) {
                        int az = chunkBaseZ + clz - baseWz + PAD;
                        if (az < 0 || az >= SPAN) continue;
                        int dst = (ax * SPAN + az) * yCount;
                        int inSec = (clx << 4) | clz;
                        for (int si = b0; (si - b0) * 16 < yCount && si < InfiniteChunkWorld.SECTIONS; si++) {
                            byte[] sec = src.sections[si];
                            if (sec == null) continue;
                            int n = Math.min(16, yCount - (si - b0) * 16);
                            for (int ly = 0; ly < n; ly++) s.blocks[dst + (si - b0) * 16 + ly] = sec[(ly << 8) | inSec];
                        }
                        if (src.meta != null) {
                            for (int si = b0; (si - b0) * 16 < yCount && si < InfiniteChunkWorld.SECTIONS; si++) {
                                byte[] sec = src.meta[si];
                                if (sec == null) continue;
                                if (s.meta == null) s.meta = new byte[SPAN * SPAN * yCount];
                                int n = Math.min(16, yCount - (si - b0) * 16);
                                for (int ly = 0; ly < n; ly++) s.meta[dst + (si - b0) * 16 + ly] = sec[(ly << 8) | inSec];
                            }
                        }
                        if (src.ext != null) {   /* v0.1.170 flattened ids */
                            for (int si = b0; (si - b0) * 16 < yCount && si < InfiniteChunkWorld.SECTIONS; si++) {
                                short[] sec = src.ext[si];
                                if (sec == null) continue;
                                if (s.ext == null) s.ext = new short[SPAN * SPAN * yCount];
                                int n = Math.min(16, yCount - (si - b0) * 16);
                                for (int ly = 0; ly < n; ly++) s.ext[dst + (si - b0) * 16 + ly] = sec[(ly << 8) | inSec];
                            }
                        }
                        if (src.fluid != null) {
                            for (int si = b0; (si - b0) * 16 < yCount && si < InfiniteChunkWorld.SECTIONS; si++) {
                                byte[] sec = src.fluid[si];
                                if (sec == null) continue;
                                if (s.fluid == null) s.fluid = new byte[SPAN * SPAN * yCount];
                                int n = Math.min(16, yCount - (si - b0) * 16);
                                for (int ly = 0; ly < n; ly++) s.fluid[dst + (si - b0) * 16 + ly] = sec[(ly << 8) | inSec];
                            }
                        }
                    }
                }
            }
        }
        return s;
    }

    public static MeshData build(Snapshot snapshot, int revision) {
        MeshData md = new MarshintineMeshBuilder().run(snapshot, revision);
        for (Snapshot b = snapshot.below; b != null; b = b.below) md = join(md, new MarshintineMeshBuilder().run(b, revision));   /* v0.1.175 bands */
        return md;
    }

    /** v0.1.175: one chunk's mesh from two bands of its column (upper first). */
    static MeshData join(MeshData up, MeshData low) {
        MeshData md = new MeshData(cat(up.opaque, low.opaque), up.opaqueVertices + low.opaqueVertices, cat(up.water, low.water), up.waterVertices + low.waterVertices,
                cat(up.deep, low.deep), up.deepVertices + low.deepVertices, up.hasDeep && low.hasDeep, up.deepCutY != NO_CUT ? up.deepCutY : low.deepCutY, up.revision);
        md.translucent = cat(up.translucent, low.translucent);
        md.translucentVertices = up.translucentVertices + low.translucentVertices;
        return md;
    }

    static float[] cat(float[] a, float[] b) {
        if (b.length == 0) return a;
        if (a.length == 0) return b;
        float[] c = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, c, a.length, b.length);
        return c;
    }

    // ------------------------------------------------------------------------------------------
    // Builder state
    // ------------------------------------------------------------------------------------------

    /**
     * v0.1.208: drops every quad whose four corners are the same as an earlier quad's. Sprites (the bushy leaf crosses,
     * stalagmites, toadstools, flowers) were drawn as a front quad and a mirrored back quad on the very same plane. The
     * terrain is drawn without back-face culling, so both were rasterised at almost the same depth, split along
     * different diagonals, and the one in front changed pixel by pixel as the camera moved: the flicker. One quad is
     * seen from both sides, so the twin is never needed.
     */
    static float[] dropTwins(float[] a) {
        final int F = FLOATS_PER_VERTEX, Q = 4 * F;
        int quads = a.length / Q;
        if (quads < 2) return a;
        java.util.HashMap<Long, Integer> seen = new java.util.HashMap<>(quads * 2);
        boolean[] drop = new boolean[quads];
        int dropped = 0;
        long[] k = new long[4];
        for (int q = 0; q < quads; q++) {
            int o = q * Q;
            for (int v = 0; v < 4; v++) {
                int p = o + v * F;
                long x = Math.round(a[p] * 1024.0), y = Math.round(a[p + 1] * 1024.0), z = Math.round(a[p + 2] * 1024.0);
                k[v] = (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
            }
            java.util.Arrays.sort(k);
            long h = k[0] * 31 + k[1]; h = h * 31 + k[2]; h = h * 31 + k[3];
            Integer first = seen.putIfAbsent(h, q);
            if (first != null && sameCorners(a, first * Q, o, F)) { drop[q] = true; dropped++; }
        }
        if (dropped == 0) return a;
        float[] out = new float[(quads - dropped) * Q];
        int w = 0;
        for (int q = 0; q < quads; q++) if (!drop[q]) { System.arraycopy(a, q * Q, out, w, Q); w += Q; }
        return out;
    }
    /** Whether two quads have the same four corner positions, in any order. */
    static boolean sameCorners(float[] a, int o1, int o2, int F) {
        for (int i = 0; i < 4; i++) {
            boolean found = false;
            for (int j = 0; j < 4 && !found; j++) {
                int p = o1 + i * F, q = o2 + j * F;
                found = Math.abs(a[p] - a[q]) < 1e-3f && Math.abs(a[p + 1] - a[q + 1]) < 1e-3f && Math.abs(a[p + 2] - a[q + 2]) < 1e-3f;
            }
            if (!found) return false;
        }
        /* and the same picture: an overlay on a face (a different tile on the same plane) is not a twin */
        float t1u = 1e9f, t1v = 1e9f, t2u = 1e9f, t2v = 1e9f;
        for (int v = 0; v < 4; v++) { t1u = Math.min(t1u, a[o1 + v * F + 8]); t1v = Math.min(t1v, a[o1 + v * F + 9]); t2u = Math.min(t2u, a[o2 + v * F + 8]); t2v = Math.min(t2v, a[o2 + v * F + 9]); }
        return t1u == t2u && t1v == t2v;
    }

    private static final class FloatList {
        float[] a;
        int n = 0;
        FloatList() { a = new float[10240]; }
        FloatList(float[] reuse) { a = reuse; }   // v0.1.47: a buffer kept from this thread's last build
        void ensure(int k) { if (n + k > a.length) a = Arrays.copyOf(a, Math.max(a.length * 2, n + k)); }
        void addRange(float[] src, int off, int len) { ensure(len); System.arraycopy(src, off, a, n, len); n += len; }
        /** Light written with every vertex: sky light (0..1, before the time of day) and block light (level 0..1 + 2 x colour, v0.1.18). */
        float lSky = 1f, lBlk = 0f;
        /** v0.1.148 Better Light: the block light as a colour (blended from every light that reaches it). */
        float lR = 0f, lG = 0f, lB = 0f;
        /** Sets the light; the colour comes from the packed value (one palette colour at that level). */
        void light(float sky, float blk) {
            lSky = sky; lBlk = blk;
            int c = MarshintineLightColours.colourOf(blk); float l = MarshintineLightColours.levelOf(blk);
            lR = l * MarshintineLightColours.PALETTE[c * 3]; lG = l * MarshintineLightColours.PALETTE[c * 3 + 1]; lB = l * MarshintineLightColours.PALETTE[c * 3 + 2];
        }
        void light(float sky, float blk, float r, float g, float b) { lSky = sky; lBlk = blk; lR = r; lG = g; lB = b; }
        void add10(float x, float y, float z, float lu, float lv, float r, float g, float b, float tu, float tv) {
            ensure(15);
            a[n++] = x; a[n++] = y; a[n++] = z; a[n++] = lu; a[n++] = lv; a[n++] = r; a[n++] = g; a[n++] = b; a[n++] = tu; a[n++] = tv;
            a[n++] = lSky; a[n++] = lBlk; a[n++] = lR; a[n++] = lG; a[n++] = lB;
        }
        float[] toArray() { return Arrays.copyOf(a, n); }   // always a copy: the buffer itself goes back to the pool
    }

    private Snapshot snap;
    private FloatList opaque, water, translucent, target;
    private int deepCut = NO_CUT;     // faces whose highest vertex is <= deepCut belong to the deep (cave) section
    private int yMin, yMax;           // meshed Y range (exclusive top)
    /** v0.1.13: per padded column, the stained glass colour (1..5) the sunlight passed through, or 0; null when none. */
    private int[] stainedAbove;
    private int[] skyTop, waterTop;   // per padded column: highest occluding block / highest water above it
    private byte[] skyLvl;            // sky light level 0..15 per padded cell inside [lyLo, lyLo + lyN)
    private int lyLo, lyN;
    private int[] bfs = new int[4096];
    private float waterR = 0.36f, waterG = 0.58f, waterB = 0.92f;
    private boolean skipDeep = false; // true when the snapshot asked us not to build the deep section
    private float curR = 1f, curG = 1f, curB = 1f;
    private final float[] grassR = new float[256], grassG = new float[256], grassB = new float[256];
    private final float[] leafR = new float[256], leafG = new float[256], leafB = new float[256];
    private float[] lightCache = new float[0];
    private int emitterCount = 0;
    private final int[] emX = new int[1024], emY = new int[1024], emZ = new int[1024], emId = new int[1024];   // v0.1.18: room for magma-lit caverns

    // Greedy mask buffers, sized per build for the tallest plane (16 x meshed height)
    private long[] maskSig = new long[256];
    private long[] maskLight = new long[256];
    private float[] maskCol = new float[256 * 34];   /* v0.1.148: + 8 corner lights, face colour, 12 corner colours */
    private boolean[] maskSmooth = new boolean[256];
    private boolean[] maskNoMerge = new boolean[256];
    private final float[] aoTmp = new float[4];

    /** v0.1.204: around the real meshing, note the section's hanging lanterns (they swing, drawn on their own). */
    private MeshData run(Snapshot s, int revision) {
        MarshintineSwingLanterns.begin(); MarshintineIndustry.begin();   /* v0.1.222 */
        MeshData md = runSection(s, revision);
        MarshintineSwingLanterns.publish(s.baseWx, s.baseWz, s.yBase, s.yCount); MarshintineIndustry.publish(s.baseWx, s.baseWz, s.yBase, s.yCount);   /* maintenance 2027-01-02 the band's height, so a column's older overlapping bands go */
        return md;
    }
    private MeshData runSection(Snapshot s, int revision) {
        Arrays.fill(tileCache, null);   // v0.1.49
        this.snap = s;
        GENERIC = genericTable();
        float[][] pool = POOL.get();
        this.opaque = new FloatList(pool[0]);
        this.water = new FloatList(pool[1]);
        this.translucent = new FloatList(pool[2]);
        this.target = opaque;
        if (FAST && ownColumnsEmpty(s)) {   // v0.1.49: a chunk of open void (most of the Hollow) has nothing to draw: skip the light and the sweeps
            int cut = computeDeepCut();
            boolean skip = !s.includeDeep && cut != NO_CUT;
            MeshData md = new MeshData(new float[0], 0, new float[0], 0, new float[0], 0, !skip, cut, revision);
            return md;
        }
        computeColumnTops();
        computeSkyLight();
        computeNeroLight();   // v0.1.62: NeroStone, the synthetic sun
        this.deepCut = computeDeepCut();
        this.skipDeep = !s.includeDeep && deepCut != NO_CUT;
        this.yMax = s.yTop() - 1;
        this.yMin = skipDeep ? Math.max(s.yBase + 1, deepCut - 1) : s.yBase + 1;
        if (yMax < yMin) yMax = yMin;
        int cells = 16 * Math.max(16, yMax - yMin);
        if (maskSig.length < cells) { maskSig = new long[cells]; maskLight = new long[cells]; maskCol = new float[cells * 34]; maskNoMerge = new boolean[cells]; maskSmooth = new boolean[cells]; }
        lightCache = new float[16 * 16 * s.yCount];
        rgbCache = new float[16 * 16 * s.yCount * 3]; Arrays.fill(rgbCache, -1f);   /* v0.1.148 */
        Arrays.fill(lightCache, -1f);
        BiomeProvider.Biome wb = BiomeProvider.getBiomeAt(s.seed, s.baseWx + 8, s.baseWz + 8);
        waterR = wb.waterR; waterG = wb.waterG; waterB = wb.waterB;

        // Biome tints for the 16x16 columns of this chunk
        int baseWx = s.baseWx, baseWz = s.baseWz;
        for (int gx = 0; gx < 16; gx++) for (int gz = 0; gz < 16; gz++) {
            float[] gr = BiomeProvider.sampleBlendedGrass(s.seed, baseWx + gx, baseWz + gz);
            int ci = gx * 16 + gz;
            grassR[ci] = gr[0]; grassG[ci] = gr[1]; grassB[ci] = gr[2];
            BiomeProvider.Biome lb = BiomeProvider.getBiomeAt(s.seed, baseWx + gx, baseWz + gz);
            boolean aut = lb == BiomeProvider.Biome.AUTUMN_WOODS;
            leafR[ci] = aut ? 0.92f : (gr[0] * 0.85f);
            leafG[ci] = aut ? 0.56f : (gr[1] * 0.92f);
            leafB[ci] = aut ? 0.22f : (gr[2] * 0.88f);
            if (MarshintineSky.active) {   // v0.1.94: the Sky's own 24 biomes, blended
                float[] sg = MarshintineSkyBiomes.blendedGrass(s.seed, baseWx + gx, baseWz + gz), sl = MarshintineSkyBiomes.blendedLeaf(s.seed, baseWx + gx, baseWz + gz);
                MarshintineFluxPlains.tint(s.seed, baseWx + gx, baseWz + gz, sg, sl);   /* v0.1.104 the FluxPlains stay meadow-green */
                MarshintineShatteredTower.tint(s.seed, baseWx + gx, baseWz + gz, sg, sl);   /* v0.1.106 and so does the Concourse */
                MarshintineYemoraFortress.tint(s.seed, baseWx + gx, baseWz + gz, sg, sl);   /* v0.1.111 and the fortress's rock */
                grassR[ci] = sg[0]; grassG[ci] = sg[1]; grassB[ci] = sg[2]; leafR[ci] = sl[0]; leafG[ci] = sl[1]; leafB[ci] = sl[2];
                continue;
            }
            if (seasonTint != null) { grassR[ci] *= seasonTint[0]; grassG[ci] *= seasonTint[1]; grassB[ci] *= seasonTint[2];   // v0.1.19 seasons
                if (!aut) { leafR[ci] *= seasonTint[0]; leafG[ci] *= seasonTint[1]; leafB[ci] *= seasonTint[2]; } }
            if (lb == BiomeProvider.Biome.CRIMSON_GOLD_AUTUMN) { float[] al = MarshintineBiomes118.autumnLeaf(s.seed, baseWx + gx, baseWz + gz); leafR[ci] = al[0]; leafG[ci] = al[1]; leafB[ci] = al[2]; }   // v0.1.18
        }

        // Index all light emitters inside the padded snapshot once
        for (int lx = -PAD; lx < 16 + PAD && emitterCount < emX.length; lx++) {
            for (int lz = -PAD; lz < 16 + PAD && emitterCount < emX.length; lz++) {
                for (int y = yMin - 6; y < yMax; y++) {
                    byte b = s.getLocal(lx, y, lz);
                    if (b == MAGMA_LIGHT && !magmaLights(s, lx, y, lz)) continue;   // v0.1.18: a lake glows from a sparse grid of its open surface
                    if (b == WATER) {   // v0.1.60: lava glows like magma, from the same sparse grid of its open surface
                        if (s.metaLocal(lx, y, lz) != MarshintineLava.META || !(magmaLights(s, lx, y, lz) || lavaBehindGlass(s, lx, y, lz))) continue;
                        emX[emitterCount] = baseWx + lx; emY[emitterCount] = y; emZ[emitterCount] = baseWz + lz; emId[emitterCount] = LAVA_LIGHT;
                        emitterCount++;
                        if (emitterCount >= emX.length) break;
                        continue;
                    }
                    int lampAs = MarshintineLamps.emitAs(b & 0xFF, s.metaLocal(lx, y, lz));   /* v0.1.151 candles and lamps: their own level and colour */
                    if (lampAs == 0 && s.ext != null && MarshintineLanterns.isLantern(s.extLocal(lx, y, lz))) { int lc = MarshintineLanterns.colour(s.metaLocal(lx, y, lz)); lampAs = MarshintineLamps.enc(TORCH, 14, lc > 0 ? 2 + lc : 0); }   /* v0.1.195 a lantern lights the room in its own colour */
                    int glowAs = lampAs != 0 ? lampAs : (b & 0xFF) == MarshintineStates114.FLOWER_HOST ? MarshintineSkyFarm.lightAs(s.metaLocal(lx, y, lz)) /* v0.1.109 ripe glowvines */ : (b & 0xFF) != MarshintineStates114.STONE_HOST ? 0 : s.metaLocal(lx, y, lz) == MarshintineHollowBiomes.S_GLOOMCAP ? MarshintineHollowBiomes.GLOOMCAP_LIGHT_AS : Math.max(Math.max(MarshintineHollowRuins.lightAs(s.metaLocal(lx, y, lz)), MarshintineVoidNet.lightAs(s.metaLocal(lx, y, lz))), Math.max(MarshintineHollowDepths.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineHollowCathedral.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineGreatGate.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineHollowHelix.lightAs(s.metaLocal(lx, y, lz)), Math.max(Math.max(MarshintineUndercity.lightAs(s.metaLocal(lx, y, lz)) /* v0.1.136 the false sky glows */, MarshintineNeroStone.lightAs(s.metaLocal(lx, y, lz))), Math.max(MarshintinePumpkins.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineHollowBelow.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineVoidRifts.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineRiftcraft.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineAbyss.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineLanternMoths.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineSky.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineStarfall.lightAs(s.metaLocal(lx, y, lz)), Math.max(MarshintineAstral.lightAs(s.metaLocal(lx, y, lz)), MarshintineWaystations.lightAs(s.metaLocal(lx, y, lz)) /* v0.1.146 */)))))))))))))));   // v0.1.82 abyssite, v0.1.86 moth jar   // v0.1.62 NeroStone; v0.1.53 strandlight; v0.1.46 gate eyes and runes; v0.1.29 voidglass, glowmire moss; v0.1.36 stained windows
                    boolean gloom = glowAs != 0;   // v0.1.23 glowing caps; v0.1.24 gloamite, vents and hush veins
                    if (gloom || (isLightEmitter(b) && MarshintineBlockStates.emitsLight(b & 0xFF, s.metaLocal(lx, y, lz)))) {
                        emX[emitterCount] = baseWx + lx; emY[emitterCount] = y; emZ[emitterCount] = baseWz + lz; emId[emitterCount] = gloom ? (MarshintineLamps.encoded(glowAs) ? glowAs : (byte) glowAs) : b;
                        emitterCount++;
                        if (emitterCount >= emX.length) break;
                    }
                }
            }
        }

        // 1. Special (non-cube / partial) blocks
        for (int lx = 0; lx < 16; lx++) {
            for (int y = yMin; y < yMax; y++) {
                for (int lz = 0; lz < 16; lz++) {
                    if (skipDeep && y + 1 <= deepCut) continue;
                    byte b = s.getLocal(lx, y, lz);
                    if (b == WATER) { if (s.metaLocal(lx, y, lz) == MarshintineLava.META) emitLava(lx, y, lz); continue; }   /* v0.1.205 lava is shaped by its level, like water */
                    if (b == AIR) continue;
                    if (isSpecial(b) && !(s.ext != null && (MarshintineHome.owns(s.extLocal(lx, y, lz)) || MarshintineLanterns.owns(s.extLocal(lx, y, lz)) || MarshintineCommandCores.owns(s.extLocal(lx, y, lz)) || MarshintineStaging.owns(s.extLocal(lx, y, lz)) || MarshintineIndustry.owns(s.extLocal(lx, y, lz))))) {   /* v0.1.225 belts on a thin carrier */   /* v0.1.218 staging */   /* v0.1.195 lanterns and chains too */   /* v0.1.191 a rug or bunting on a thin carrier is drawn as its model below */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), isLightEmitter(b) && MarshintineBlockStates.emitsLight(b & 0xFF, s.metaLocal(lx, y, lz)) && !MarshintineLamps.isCandle(b, s.metaLocal(lx, y, lz)) ? MarshintineLightColours.pack(1f, MarshintineLightColours.of(b)) : MarshintineLamps.isCandle(b, s.metaLocal(lx, y, lz)) ? softWax(sampleLightAtLocal(lx, y, lz)) : sampleLightAtLocal(lx, y, lz));   /* v0.1.151 burnt-out torches and candles take the light round them */
                        emitSpecial(lx, y, lz, (byte) MarshintineWaterlogging.dryOf(b));
                    } else if (b == (byte) 38) {   /* v0.1.147 the rune altar's model (its book floats above, drawn each frame) */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitAltar(lx, y, lz);
                    } else if (b == (byte) MarshintineStates114.STONE_HOST && MarshintineWaystations.isState(s.metaLocal(lx, y, lz))) {   /* v0.1.146 the waystation's model */
                        int wm = s.metaLocal(lx, y, lz);
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), wm == MarshintineWaystations.S_TOP_LIT ? MarshintineLightColours.pack(1f, MarshintineLightColours.MARSHDUST) : sampleLightAtLocal(lx, y, lz));
                        emitWaystation(lx, y, lz, wm);
                    } else if (b == PLANKS && s.metaLocal(lx, y, lz) == MarshintineDecor.WOOD_BARREL) {   /* v0.1.166 a cooper's barrel: iron hoops round its staves */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitBarrelHoops(s.baseWx + lx, y, s.baseWz + lz);
                    } else if (b == (byte) MarshintineStates114.STONE_HOST && s.metaLocal(lx, y, lz) == MarshintineBees.S_HONEY) {   /* v0.1.151 the honey block: a clear skin round a darker core */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitHoney(lx, y, lz);
                    } else if (s.ext != null && MarshintineSwingLanterns.swings(s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz))) {   /* v0.1.204 a hanging lantern swings: only its light here */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        MarshintineSwingLanterns.found(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && MarshintineLarder.isModel(s.extLocal(lx, y, lz))) {   /* v0.1.185 the cooking pot, plates and food set down */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitParts(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && s.extLocal(lx, y, lz) == MarshintineDrying.RACK) {   /* v0.1.182 the drying rack and what hangs on it */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitParts(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && MarshintineBottles.isModel(s.extLocal(lx, y, lz))) {   /* v0.1.181 the press, bottles, jars and crocks */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitParts(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && MarshintinePottery.isModel(s.extLocal(lx, y, lz))) {   /* v0.1.180 pots, jugs, urns and flower pots */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitPottery(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && MarshintineIndustry.owns(s.extLocal(lx, y, lz))) {   /* v0.1.222 wheels, axles and machines: drawn each frame, turning */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        MarshintineIndustry.found(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (s.ext != null && MarshintineSmokeworks.isWorkshop(s.extLocal(lx, y, lz))) {   /* v0.1.177 the smokehouse's and bloomery's models */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitWorkshop(s.baseWx + lx, y, s.baseWz + lz, s.extLocal(lx, y, lz), s.metaLocal(lx, y, lz));
                    } else if (b == (byte) MarshintineStates114.STONE_HOST && MarshintineLibrary.lectern(s.metaLocal(lx, y, lz))) {   /* v0.1.142 the lectern's model */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitLectern(lx, y, lz, s.metaLocal(lx, y, lz));
                    } else if ((b == LEAVES || b == (byte) 97) && MarshintineBraes.bushyLeaves && leafOutside(lx, y, lz)) {   /* v0.1.192 Grassy Braes: bushy leaves */
                        lightCell(opaque, lx, y, lz, specialSkyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                        emitBushy(lx, y, lz, b, s.ext != null ? s.extLocal(lx, y, lz) : 0);
                    }
                }
            }
        }

        // 2. Greedy-meshed full opaque cubes (all 6 face directions)
        markCubeLayers();   // v0.1.49: skip whole layers with no cube in them (most of the Hollow is open void)
        for (int dir = 0; dir < 6; dir++) greedySweep(dir);

        // 3. Batched greedy-merged water surface quads
        buildWater();

        // 4. Route cave faces that lie entirely below the deep-cut height into their own section.
        //    They can only be seen from inside the caves, so the renderer draws them just around the player.
        FloatList surface = opaque, deep = new FloatList(pool[4]);
        if (deepCut != NO_CUT) {
            surface = new FloatList(pool[3]);
            final int quad = 4 * FLOATS_PER_VERTEX;
            float[] all = opaque.a;
            for (int o = 0; o + quad <= opaque.n; o += quad) {
                float maxY = Math.max(Math.max(all[o + 1], all[o + 1 + FLOATS_PER_VERTEX]),
                        Math.max(all[o + 1 + 2 * FLOATS_PER_VERTEX], all[o + 1 + 3 * FLOATS_PER_VERTEX]));
                if (maxY <= deepCut) { if (!skipDeep) deep.addRange(all, o, quad); }
                else surface.addRange(all, o, quad);
            }
        }
        float[] op = dropTwins(surface.toArray());   /* v0.1.208 no twin quads (leaves, stalagmites and toadstools flickered) */
        float[] wa = water.toArray();
        float[] dp = dropTwins(deep.toArray());
        MeshData md = new MeshData(op, op.length / FLOATS_PER_VERTEX, wa, wa.length / FLOATS_PER_VERTEX,
                dp, dp.length / FLOATS_PER_VERTEX, !skipDeep, deepCut, revision);
        md.translucent = dropTwins(translucent.toArray());
        md.translucentVertices = md.translucent.length / FLOATS_PER_VERTEX;
        FloatList[] keep = {opaque, water, translucent, surface == opaque ? null : surface, deep};
        for (int i = 0; i < keep.length; i++) if (keep[i] != null && keep[i].a.length <= POOL_CAP) pool[i] = keep[i].a;   // grown buffers are kept for next time
        return md;
    }

    /** v0.1.47: each meshing thread keeps its grown buffers, so building a chunk no longer regrows them from small every time. */
    private static final int POOL_CAP = 1 << 22;
    private static final ThreadLocal<float[][]> POOL = ThreadLocal.withInitial(() -> new float[][]{new float[65536], new float[16384], new float[8192], new float[65536], new float[8192]});

    /** Per padded column: highest sky-blocking block and the water surface above it (for depth lighting). */
    private void computeColumnTops() {
        skyTop = new int[SPAN * SPAN];
        waterTop = new int[SPAN * SPAN];
        stainedAbove = null;
        for (int lx = -PAD; lx < 16 + PAD; lx++) for (int lz = -PAD; lz < 16 + PAD; lz++) {
            int top = snap.yBase - 1, wt = Integer.MIN_VALUE;
            for (int y = snap.yTop() - 1; y >= snap.yBase; y--) {
                byte b = snap.getLocal(lx, y, lz);
                if (b == WATER || isWaterlogged(b) || b == ICE) { if (wt == Integer.MIN_VALUE) wt = y; continue; }
                if ((b == ROSE_GLASS_B || b == GLASS_PANE) && snap.meta != null) {   // v0.1.13: remember the first stained glass the sun passes
                    int sm = snap.metaLocal(lx, y, lz);
                    if (sm >= 1 && sm <= 5) { if (stainedAbove == null) stainedAbove = new int[SPAN * SPAN]; int si = (lx + PAD) * SPAN + (lz + PAD); if (stainedAbove[si] == 0) stainedAbove[si] = sm; }
                }
                if (OCCLUDER[b & 0xFF] || carvedShade(b, lx, y, lz)) { top = y; break; }   /* v0.1.162 carved roofs cast shade */
            }
            int i = (lx + PAD) * SPAN + (lz + PAD);
            if (snap.capped != null && snap.capped[i] && top == snap.yBase - 1) top = snap.yTop() - 1;   /* v0.1.175: a band under the ground above it gets no sky */
            skyTop[i] = top; waterTop[i] = wt;
        }
    }

    /**
     * Sky light flood fill. Cells above the highest sky-blocking block of their column get level 15; from
     * there light spreads sideways and down (-1 per block, -2 through leaves) into overhangs, under tree
     * canopies and into cave mouths, so a block under a one-block ledge is level 14 instead of pitch black.
     * Only the band of heights where columns differ is flooded; everything below it stays 0.
     */
    private void computeSkyLight() {
        int cols = SPAN * SPAN, minTop = Integer.MAX_VALUE, maxTop = Integer.MIN_VALUE;
        for (int i = 0; i < cols; i++) { minTop = Math.min(minTop, skyTop[i]); maxTop = Math.max(maxTop, skyTop[i]); }
        lyLo = Math.max(snap.yBase, minTop - 15);
        int lyHi = Math.min(snap.yTop() - 1, maxTop + 1);
        lyN = Math.max(0, lyHi - lyLo + 1);
        skyLvl = new byte[cols * Math.max(1, lyN)];
        if (lyN == 0) return;
        if (lyN > TALL_SKY && FAST) { tallSky(lyHi); return; }   // v0.1.55: a chunk thousands of blocks tall (a Void Strand): no flood
        int head = 0, tail = 0;
        for (int ax = 0; ax < SPAN; ax++) for (int az = 0; az < SPAN; az++) {
            int i = ax * SPAN + az, base = i * lyN, top = skyTop[i];
            for (int y = Math.max(top + 1, lyLo); y <= lyHi; y++) skyLvl[base + y - lyLo] = 15;
            // Seed the lit cells that border something darker: next to a taller neighbour column, or just above our own top
            int nTop = top;
            if (ax > 0) nTop = Math.max(nTop, skyTop[i - SPAN]);
            if (ax < SPAN - 1) nTop = Math.max(nTop, skyTop[i + SPAN]);
            if (az > 0) nTop = Math.max(nTop, skyTop[i - 1]);
            if (az < SPAN - 1) nTop = Math.max(nTop, skyTop[i + 1]);
            for (int y = Math.max(top + 1, lyLo); y <= Math.min(lyHi, nTop + 1); y++) {
                if (tail == bfs.length) bfs = Arrays.copyOf(bfs, bfs.length * 2);
                bfs[tail++] = base + y - lyLo;
            }
        }
        final int strideX = SPAN * lyN, strideZ = lyN;
        while (head < tail) {
            int idx = bfs[head++];
            int l = skyLvl[idx];
            if (l <= 1) continue;
            int ry = idx % lyN, i = idx / lyN, ax = i / SPAN, az = i % SPAN;
            if (carvedShade(snap.getLocal(ax - PAD, ry + lyLo, az - PAD), ax - PAD, ry + lyLo, az - PAD)) continue;   /* v0.1.162 light reaches a carved roof but does not pass through it */
            for (int d = 0; d < 6; d++) {
                int n;
                switch (d) {
                    case 0 -> { if (ry == 0) continue; n = idx - 1; }
                    case 1 -> { if (ry == lyN - 1) continue; n = idx + 1; }
                    case 2 -> { if (ax == 0) continue; n = idx - strideX; }
                    case 3 -> { if (ax == SPAN - 1) continue; n = idx + strideX; }
                    case 4 -> { if (az == 0) continue; n = idx - strideZ; }
                    default -> { if (az == SPAN - 1) continue; n = idx + strideZ; }
                }
                int nry = n % lyN, ni = n / lyN;
                byte nb = snap.getLocal(ni / SPAN - PAD, nry + lyLo, ni % SPAN - PAD);
                int cost = LIGHT_COST[nb & 0xFF];
                if (cost == 0) continue;
                int nl = l - cost;
                if (nl > skyLvl[n]) {
                    skyLvl[n] = (byte) nl;
                    if (tail == bfs.length) {
                        if (head > bfs.length / 2) { System.arraycopy(bfs, head, bfs, 0, tail - head); tail -= head; head = 0; }
                        else bfs = Arrays.copyOf(bfs, bfs.length * 2);
                    }
                    bfs[tail++] = n;
                }
            }
        }
    }

    /** v0.1.55: a light band taller than this is lit by {@link #tallSky} instead of a flood (only Void Strand chunks are). */
    static final int TALL_SKY = 600;

    /**
     * v0.1.55: sky light for very tall, sparse chunks (a Void Strand runs 2,900 blocks): instead of flooding the whole
     * band, each cell takes its light from how far the nearest block above it is: 5 just beneath a block, full 15 from
     * ten blocks down. In open void that is what the flood gives anyway, at a tiny fraction of the work.
     */
    private void tallSky(int lyHi) {
        for (int ax = 0; ax < SPAN; ax++) for (int az = 0; az < SPAN; az++) {
            int base = (ax * SPAN + az) * lyN, above = Integer.MAX_VALUE / 2;
            for (int y = lyHi; y >= lyLo; y--) {
                byte b = snap.getLocal(ax - PAD, y, az - PAD);
                if (OCCLUDER[b & 0xFF]) { above = y; skyLvl[base + y - lyLo] = 0; continue; }
                int d = above - y;
                skyLvl[base + y - lyLo] = (byte) Math.min(15, 4 + d);
            }
        }
    }

    /** Sky light level 0..15 of a cell (outside the flooded band: 15 above it, 0 below it). */
    private int skyLevel(int lx, int y, int lz) {
        int ax = lx + PAD, az = lz + PAD;
        if (ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) return 15;
        if (y >= lyLo + lyN) return 15;
        int l = y < lyLo ? 0 : skyLvl[(ax * SPAN + az) * lyN + (y - lyLo)];
        if (neroN > 0 && l < 15 && y >= neroLo && y < neroLo + neroN) l = Math.max(l, (neroLvl[(ax * SPAN + az) * neroN + (y - neroLo)] + 1) >> 1);   // v0.1.62 (stored at half steps)
        return l;
    }

    // ---- v0.1.62: NeroStone, the synthetic sun ----------------------------------------------------------------------
    private byte[] neroLvl = new byte[0];
    private int neroLo, neroN;

    /**
     * Sunlight from NeroStone: every open cell straight below a NeroStone, down to the first sky-blocking block
     * (at most {@link MarshintineNeroStone#REACH}), gets full sky light, and from there it floods sideways and down
     * exactly like daylight. Kept in its own band so a deep dome far below the surface costs nothing elsewhere.
     */
    private void computeNeroLight() {
        neroN = 0;
        byte[] m = snap.meta;
        if (m == null) return;
        int yc = snap.yCount, sm = MarshintineNeroStone.S_NEROSTONE;
        int hiY = Integer.MIN_VALUE, loY = Integer.MAX_VALUE, found = 0;
        int[] cells = null;
        for (int c = 0, n = SPAN * SPAN; c < n; c++) {
            int base = c * yc;
            for (int ry = 0; ry < yc; ry++) {
                if (m[base + ry] != sm || snap.blocks[base + ry] != (byte) MarshintineStates114.STONE_HOST) continue;
                if (cells == null) cells = new int[64]; else if (found == cells.length) cells = Arrays.copyOf(cells, found * 2);
                cells[found++] = base + ry;
                int y = snap.yBase + ry; hiY = Math.max(hiY, y); loY = Math.min(loY, y);
            }
        }
        if (found == 0) return;
        neroLo = Math.max(snap.yBase, loY - MarshintineNeroStone.REACH);
        neroN = hiY - neroLo + 1;
        int cols = SPAN * SPAN;
        if (neroLvl.length < cols * neroN) neroLvl = new byte[cols * neroN]; else Arrays.fill(neroLvl, 0, cols * neroN, (byte) 0);
        int head = 0, tail = 0;
        for (int k = 0; k < found; k++) {
            int c0 = cells[k] / yc, ry = cells[k] % yc, ax0 = c0 / SPAN, az0 = c0 % SPAN;
            int y0 = snap.yBase + ry;
            for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {   // a broad beam: the 3 x 3 columns under it
                int ax = ax0 + ox, az = az0 + oz;
                if (ax < 0 || ax >= SPAN || az < 0 || az >= SPAN) continue;
                int c = ax * SPAN + az;
                for (int y = y0 - 1; y >= Math.max(neroLo, y0 - MarshintineNeroStone.REACH); y--) {
                    byte b = snap.getLocal(ax - PAD, y, az - PAD);
                    if (OCCLUDER[b & 0xFF]) { if (y < y0 - 1 || (ox == 0 && oz == 0)) break; continue; }   // the ceiling beside it is skipped
                    int idx = c * neroN + (y - neroLo);
                    if (neroLvl[idx] == 30) break;   // another NeroStone above already lit the rest
                    neroLvl[idx] = 30;   // levels are kept in half steps (0..30): its light fades half as fast as daylight
                    if (tail == bfs.length) bfs = Arrays.copyOf(bfs, bfs.length * 2);
                    bfs[tail++] = idx;
                }
            }
        }
        final int strideX = SPAN * neroN, strideZ = neroN;
        while (head < tail) {
            int idx = bfs[head++];
            int l = neroLvl[idx];
            if (l <= 1) continue;
            int ry = idx % neroN, i = idx / neroN, ax = i / SPAN, az = i % SPAN;
            for (int d = 0; d < 6; d++) {
                int n;
                switch (d) {
                    case 0 -> { if (ry == 0) continue; n = idx - 1; }
                    case 1 -> { if (ry == neroN - 1) continue; n = idx + 1; }
                    case 2 -> { if (ax == 0) continue; n = idx - strideX; }
                    case 3 -> { if (ax == SPAN - 1) continue; n = idx + strideX; }
                    case 4 -> { if (az == 0) continue; n = idx - strideZ; }
                    default -> { if (az == SPAN - 1) continue; n = idx + strideZ; }
                }
                int nry = n % neroN, ni = n / neroN;
                byte nb = snap.getLocal(ni / SPAN - PAD, nry + neroLo, ni % SPAN - PAD);
                int cost = LIGHT_COST[nb & 0xFF];
                if (cost == 0) continue;
                int nl = l - cost;
                if (nl > neroLvl[n]) {
                    neroLvl[n] = (byte) nl;
                    if (tail == bfs.length) {
                        if (head > bfs.length / 2) { System.arraycopy(bfs, head, bfs, 0, tail - head); tail -= head; head = 0; }
                        else bfs = Arrays.copyOf(bfs, bfs.length * 2);
                    }
                    bfs[tail++] = n;
                }
            }
        }
    }

    /**
     * Sky light of an open cell as brightness 0..1 before the time of day is applied (the shader multiplies
     * in daylight): the flood-filled level, dimmed further with depth below a water surface.
     */
    private float skyLight(int lx, int y, int lz) {
        float sky = LEVEL_CURVE[Math.max(0, Math.min(15, skyLevel(lx, y, lz)))];
        int ax = lx + PAD, az = lz + PAD;
        if (ax >= 0 && ax < SPAN && az >= 0 && az < SPAN) {
            int wt = waterTop[ax * SPAN + az];
            if (wt != Integer.MIN_VALUE && y <= wt) sky *= Math.max(0.16f, 1f - (wt - y) / 56f);
        }
        return sky;
    }

    /** Light for partial blocks (slabs, fences, plants): their own cell may count as solid, so take the brightest neighbour too. */
    private float specialSkyLight(int lx, int y, int lz) {
        int l = skyLevel(lx, y, lz);
        l = Math.max(l, skyLevel(lx, y + 1, lz));
        l = Math.max(l, skyLevel(lx + 1, y, lz) - 1); l = Math.max(l, skyLevel(lx - 1, y, lz) - 1);
        l = Math.max(l, skyLevel(lx, y, lz + 1) - 1); l = Math.max(l, skyLevel(lx, y, lz - 1) - 1);
        float sky = LEVEL_CURVE[Math.max(0, Math.min(15, l))];
        int ax = lx + PAD, az = lz + PAD;
        if (ax >= 0 && ax < SPAN && az >= 0 && az < SPAN) {
            int wt = waterTop[ax * SPAN + az];
            if (wt != Integer.MIN_VALUE && y <= wt) sky *= Math.max(0.16f, 1f - (wt - y) / 56f);
        }
        return sky;
    }

    /**
     * Height below which nothing in this chunk can be seen from the open surface.
     * Takes the lowest "ground top" over the chunk and its whole padded border, so hillsides, loch beds
     * and player-dug pits all pull the cut down. Any unloaded neighbour (all air) disables the split.
     */
    /** v0.1.139: a world of floating structures with nothing beneath them to hide (the Nexus): never cut the deep away. */
    public static volatile boolean noDeepCut = false;
    private int computeDeepCut() {
        if (noDeepCut) return NO_CUT;
        if (snap.capped != null && snap.yTop() <= InfiniteChunkWorld.BASE_MIN_Y) {   /* v0.1.175: a band deep under the ground, roofed over everywhere, is all cave: draw it only near the player (land under a sky isle is not) */
            boolean all = true; for (boolean b : snap.capped) if (!b) { all = false; break; }
            if (all) return snap.yTop() + 1;
        }
        int minTop = Integer.MAX_VALUE;
        int start = Math.min(snap.yTop() - 1, InfiniteChunkWorld.CLOUD_HEIGHT); // below the sky-island band
        for (int lx = -PAD; lx < 16 + PAD; lx++) {
            for (int lz = -PAD; lz < 16 + PAD; lz++) {
                int top = snap.yBase - 1;
                for (int y = start; y >= snap.yBase; y--) {
                    byte b = snap.getLocal(lx, y, lz);
                    if (b != LOG && b != LEAVES && occludesLocal(lx, y, lz)) { top = y; break; }
                }
                if (top < minTop) minTop = top;
                if (minTop - 4 <= snap.yBase + 1) return NO_CUT;
            }
        }
        return minTop - 4;
    }

    // ------------------------------------------------------------------------------------------
    // Greedy meshing of generic cube faces
    // ------------------------------------------------------------------------------------------

    private static final class FaceOut {
        long sig;
        boolean noMerge;
        float r, g, b, a0, a1, a2, a3, ox, oy, su, sv, sky, blk;
        /** v0.1.148 Better Light: light at each corner (block level 0..1, sky 0..1) when they differ; smooth says so. */
        boolean smooth; final float[] cb = new float[4], cs = new float[4];
        /** v0.1.148: the face's light colour, and each corner's (r, g, b per corner) when Better Light blends colours. */
        float fr, fg, fb; final float[] crgb = new float[12];
    }
    private final FaceOut faceOut = new FaceOut();

    /** v0.1.49: the shortcuts below (empty chunks, the band of cube layers, the tile cache); tests turn them off to check they change nothing. */
    static volatile boolean FAST = true;

    /** v0.1.49: true when the chunk's own 16 x 16 columns hold no block at all (its neighbours don't matter: only its own blocks make faces). */
    private static boolean ownColumnsEmpty(Snapshot s) {
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int base = ((lx + PAD) * SPAN + (lz + PAD)) * s.yCount;
            for (int ry = 0; ry < s.yCount; ry++) if (s.blocks[base + ry] != 0) return false;
        }
        return true;
    }

    /** v0.1.49: cubeLayer[y - yMin] is true when this chunk's own 16 x 16 layer holds at least one generic cube. */
    private boolean[] cubeLayer = new boolean[0];
    private int cubeLo, cubeHi;   // first and last such layer, as y - yMin (cubeLo > cubeHi when there are none)
    private void markCubeLayers() {
        int n = Math.max(0, yMax - yMin + 1);
        if (cubeLayer.length < n) cubeLayer = new boolean[n];
        for (int y = yMin; y <= yMax; y++) {
            boolean any = false;
            for (int lx = 0; lx < 16 && !any; lx++) for (int lz = 0; lz < 16; lz++) { byte cb = snap.getLocal(lx, y, lz); if (isGenericCube(cb) || (cb == WATER && snap.metaLocal(lx, y, lz) == MarshintineLava.META)) { any = true; break; } }   // v0.1.60: lava draws in the cube pass
            cubeLayer[y - yMin] = any;
        }
        cubeLo = n; cubeHi = -1;
        for (int k = 0; k < n; k++) if (cubeLayer[k]) { cubeLo = Math.min(cubeLo, k); cubeHi = k; }
    }

    private void greedySweep(int dir) {
        int na = 16;                                        // i axis: x for dir 0..3, z for dir 4..5
        int nb = (dir <= 1) ? 16 : (yMax - yMin);           // j axis: z for Y planes, y for side planes
        int planes = (dir <= 1) ? (yMax - yMin) : 16;       // number of slices along the normal axis
        int planeStart = (dir <= 1) ? yMin : 0;
        // v0.1.49: only the band of layers that hold cubes can have faces
        int pLo = 0, pHi = planes - 1, jLo = 0, jHi = nb - 1;
        if (!FAST) { /* the full range */ }
        else if (dir <= 1) { pLo = cubeLo; pHi = Math.min(pHi, cubeHi); } else { jLo = cubeLo; jHi = Math.min(jHi, cubeHi); }

        for (int p = pLo; p <= pHi; p++) {
            int pv = planeStart + p;
            if (FAST && dir <= 1 && !cubeLayer[p]) continue;   // v0.1.55: a layer with no cube has no top or bottom faces
            // Fill mask for this plane
            for (int j = jLo; j <= jHi; j++) {
                if (FAST && dir > 1 && !cubeLayer[j]) { int r0 = j * na; for (int i = 0; i < na; i++) { maskSig[r0 + i] = 0L; maskNoMerge[r0 + i] = false; } continue; }   // v0.1.55: nor side faces
                for (int i = 0; i < na; i++) {
                    int cell = j * na + i;
                    int lx, y, lz;
                    if (dir <= 1) { lx = i; y = pv; lz = j; }
                    else if (dir <= 3) { lx = i; y = yMin + j; lz = pv; }
                    else { lx = pv; y = yMin + j; lz = i; }
                    FaceOut fo = faceOut;
                    if ((!FAST || cubeLayer[y - yMin]) && computeGenericFace(lx, y, lz, dir, fo)) {
                        maskSig[cell] = fo.sig;
                        maskLight[cell] = ((long) MarshintineLightColours.colourOf(fo.blk) << 16) | ((long) Math.round(clamp01(fo.sky) * 255f) << 8) | Math.round(clamp01(MarshintineLightColours.levelOf(fo.blk)) * 255f);   // v0.1.18: + light colour
                        maskNoMerge[cell] = fo.noMerge;
                        int o = cell * 34;
                        maskSmooth[cell] = fo.smooth;
                        if (fo.smooth) { for (int k = 0; k < 4; k++) { maskCol[o + 11 + k] = fo.cb[k]; maskCol[o + 15 + k] = fo.cs[k]; } System.arraycopy(fo.crgb, 0, maskCol, o + 22, 12); }
                        maskCol[o + 19] = fo.fr; maskCol[o + 20] = fo.fg; maskCol[o + 21] = fo.fb;
                        if (blendLight()) maskLight[cell] |= ((long) q8(fo.fr) << 24) | ((long) q8(fo.fg) << 32) | ((long) q8(fo.fb) << 40);   /* faces of different colour never merge */
                        maskCol[o] = fo.r; maskCol[o + 1] = fo.g; maskCol[o + 2] = fo.b;
                        maskCol[o + 3] = fo.a0; maskCol[o + 4] = fo.a1; maskCol[o + 5] = fo.a2; maskCol[o + 6] = fo.a3;
                        maskCol[o + 7] = fo.ox; maskCol[o + 8] = fo.oy; maskCol[o + 9] = fo.su; maskCol[o + 10] = fo.sv;
                    } else {
                        maskSig[cell] = 0L;
                        maskNoMerge[cell] = false;
                    }
                }
            }
            // Greedy merge equal runs into large rectangles
            for (int j = jLo; j <= jHi; j++) {
                if (FAST && dir > 1 && !cubeLayer[j]) continue;   // v0.1.55: an empty row starts no rectangle
                for (int i = 0; i < na; ) {
                    long sig = maskSig[j * na + i];
                    if (sig == 0L) { i++; continue; }
                    long lsig = maskLight[j * na + i];
                    int w = 1;
                    if (!maskNoMerge[j * na + i]) {
                        while (i + w < na && maskSig[j * na + i + w] == sig && maskLight[j * na + i + w] == lsig && !maskNoMerge[j * na + i + w]) w++;
                    }
                    int h = 1;
                    if (!maskNoMerge[j * na + i]) {
                        heightLoop:
                        while (j + h <= jHi) {
                            for (int t = 0; t < w; t++) {
                                if (maskSig[(j + h) * na + i + t] != sig || maskLight[(j + h) * na + i + t] != lsig || maskNoMerge[(j + h) * na + i + t]) break heightLoop;
                            }
                            h++;
                        }
                    }
                    int o = (j * na + i) * 34;
                    float ox = maskCol[o + 7], oy = maskCol[o + 8], su = maskCol[o + 9], sv = maskCol[o + 10];
                    float X, Y, Z;
                    if (dir <= 1) { X = snap.baseWx + i; Y = pv; Z = snap.baseWz + j; }
                    else if (dir <= 3) { X = snap.baseWx + i; Y = yMin + j; Z = snap.baseWz + pv; }
                    else { X = snap.baseWx + pv; Y = yMin + j; Z = snap.baseWz + i; }
                    target = ((sig & 0xFFL) == (ICE & 0xFFL) || MarshintineAtlasExt.translucent((int) ((sig >>> 8) & 31), (int) (((sig >>> 13) & 31) | ((sig >>> 63) << 5))) || MarshintineFlatBlocks.translucentTile((int) ((sig >>> 8) & 31), (int) (((sig >>> 13) & 31) | ((sig >>> 63) << 5)))) ? translucent : opaque;   /* v0.1.171 + see-through flattened glass */   // ice and v0.1.13 stained glass
                    target.light(((lsig >>> 8) & 0xFF) / 255f, MarshintineLightColours.pack((lsig & 0xFF) / 255f, (int) ((lsig >>> 16) & 15)));
                    if (blendLight()) target.light(target.lSky, target.lBlk, maskCol[o + 19], maskCol[o + 20], maskCol[o + 21]);   /* v0.1.148 the blended colour */
                    if (maskSmooth[j * na + i]) {   /* v0.1.148 Better Light: light set corner by corner (a smooth face never merges) */
                        int colour = (int) ((lsig >>> 16) & 15);
                        for (int k = 0; k < 4; k++) {
                            vSky[k] = maskCol[o + 15 + k]; vBlk[k] = MarshintineLightColours.pack(maskCol[o + 11 + k], colour);
                            vR[k] = maskCol[o + 22 + k * 3]; vG[k] = maskCol[o + 23 + k * 3]; vB[k] = maskCol[o + 24 + k * 3];
                        }
                        perVertex = true;
                    }
                    emitQuad(dir, X, Y, Z, w, h, ox, oy, su * w, sv * h,
                            maskCol[o], maskCol[o + 1], maskCol[o + 2],
                            maskCol[o + 3], maskCol[o + 4], maskCol[o + 5], maskCol[o + 6]);
                    perVertex = false;
                    target = opaque;
                    for (int jj = j; jj < j + h; jj++) for (int ii = i; ii < i + w; ii++) { maskSig[jj * na + ii] = 0L; maskNoMerge[jj * na + ii] = false; }
                    i += w;
                }
            }
        }
    }

    /** Surface height of a water cell (0..1): sources sit at 0.9, weaker flow lower, water under water is full. */
    private float waterHeight(int lx, int y, int lz) {
        byte above = snap.getLocal(lx, y + 1, lz);
        if (above == WATER || above == ICE || isWaterlogged(above)) return 1.0f;
        int level = snap.fluidLocal(lx, y, lz);
        if (level == 0) return 0.90f;
        if (level >= 8) return 0.90f;
        return Math.max(0.12f, 0.90f - level * 0.11f);
    }

    private void waterQuad(float x0, float y0, float z0, float x1, float y1, float z1, float lu, float lv, float c) {
        final float wtu = 14f, wtv = 12f;
        // Biome water colour relative to the classic loch blue (the renderer multiplies in the loch blue itself)
        float cr = c * (waterR / 0.36f), cg = c * (waterG / 0.58f), cb = c * (waterB / 0.92f);
        if (x0 == x1) { // X-facing side
            water.add10(x0, y0, z0, 0f, lv, cr, cg, cb, wtu, wtv);
            water.add10(x0, y0, z1, lu, lv, cr, cg, cb, wtu, wtv);
            water.add10(x0, y1, z1, lu, 0f, cr, cg, cb, wtu, wtv);
            water.add10(x0, y1, z0, 0f, 0f, cr, cg, cb, wtu, wtv);
        } else if (z0 == z1) { // Z-facing side
            water.add10(x0, y0, z0, 0f, lv, cr, cg, cb, wtu, wtv);
            water.add10(x1, y0, z0, lu, lv, cr, cg, cb, wtu, wtv);
            water.add10(x1, y1, z0, lu, 0f, cr, cg, cb, wtu, wtv);
            water.add10(x0, y1, z0, 0f, 0f, cr, cg, cb, wtu, wtv);
        } else { // horizontal
            water.add10(x0, y0, z0, 0f, 0f, cr, cg, cb, wtu, wtv);
            water.add10(x0, y0, z1, 0f, lv, cr, cg, cb, wtu, wtv);
            water.add10(x1, y0, z1, lu, lv, cr, cg, cb, wtu, wtv);
            water.add10(x1, y0, z0, lu, 0f, cr, cg, cb, wtu, wtv);
        }
    }

    /** Open to view for water purposes: air and anything that is not a full opaque block (water itself excluded). */
    private boolean waterFaceOpen(int lx, int y, int lz) {
        if (y < snap.yBase) return false;
        if (y >= snap.yTop()) return true;
        byte b = snap.getLocal(lx, y, lz);
        if (b == WATER && snap.metaLocal(lx, y, lz) == MarshintineLava.META) return false;   // v0.1.60: lava is drawn as a solid molten block
        // Water never draws against water, waterlogged plants or ice (no internal grid lines)
        return b != WATER && b != ICE && !isWaterlogged(b) && !occludesLocal(lx, y, lz);
    }

    private boolean waterLike(int lx, int y, int lz) {
        byte b = snap.getLocal(lx, y, lz);
        if (b == WATER) return snap.metaLocal(lx, y, lz) != MarshintineLava.META;   // v0.1.60: lava is not drawn as water
        return isWaterlogged(b);
    }

    private void buildWater() {
        // 1. Top surfaces, greedy-merged per height so lakes stay a handful of quads
        for (int y = yMin; y < yMax; y++) {
            boolean any = false;
            for (int lz = 0; lz < 16; lz++) {
                for (int lx = 0; lx < 16; lx++) {
                    int cell = lz * 16 + lx;
                    boolean top = waterLike(lx, y, lz) && waterFaceOpen(lx, y + 1, lz);
                    // key: surface height (0..100) + sky light in 16 steps, so lit and shaded water never merge
                    maskSig[cell] = top ? 1L + Math.round(waterHeight(lx, y, lz) * 100f) + 1000L * Math.min(15, Math.round(skyLight(lx, y + 1, lz) * 15f)) : 0L;
                    if (top) { float pl = sampleLightAtLocal(lx, y, lz); maskLight[cell] = Math.round(MarshintineLightColours.levelOf(pl) * 15f) | ((long) MarshintineLightColours.colourOf(pl) << 8); } else maskLight[cell] = 0L;
                    if (top) any = true;
                }
            }
            if (!any) continue;
            for (int j = 0; j < 16; j++) {
                for (int i = 0; i < 16; ) {
                    long sig = maskSig[j * 16 + i];
                    if (sig == 0L) { i++; continue; }
                    int w = 1;
                    long lsig = maskLight[j * 16 + i];
                    while (i + w < 16 && maskSig[j * 16 + i + w] == sig && maskLight[j * 16 + i + w] == lsig) w++;
                    int h = 1;
                    heightLoop:
                    while (j + h < 16) {
                        for (int t = 0; t < w; t++) if (maskSig[(j + h) * 16 + i + t] != sig || maskLight[(j + h) * 16 + i + t] != lsig) break heightLoop;
                        h++;
                    }
                    float ty = y + ((sig - 1L) % 1000L) / 100f;
                    water.light(((sig - 1L) / 1000L) / 15f, MarshintineLightColours.pack((lsig & 0xFF) / 15f, (int) ((lsig >>> 8) & 15)));
                    float x0 = snap.baseWx + i, z0 = snap.baseWz + j;
                    waterQuad(x0, ty, z0, x0 + w, ty, z0 + h, w * 0.936f, h * 0.936f, 1f);
                    for (int jj = j; jj < j + h; jj++) for (int ii = i; ii < i + w; ii++) maskSig[jj * 16 + ii] = 0L;
                    i += w;
                }
            }
        }
        // 2. Sides (waterfalls, ledges, steps between levels) and undersides over open space
        for (int lx = 0; lx < 16; lx++) {
            for (int y = yMin; y < yMax; y++) {
                for (int lz = 0; lz < 16; lz++) {
                    if (!waterLike(lx, y, lz)) continue;
                    lightCell(water, lx, y, lz, skyLight(lx, y, lz), sampleLightAtLocal(lx, y, lz));
                    // Fully submerged cells (water or plants on every side and above, water or rock below) draw nothing
                    if (waterLike(lx, y + 1, lz) && waterLike(lx + 1, y, lz) && waterLike(lx - 1, y, lz)
                            && waterLike(lx, y, lz + 1) && waterLike(lx, y, lz - 1) && !waterFaceOpen(lx, y - 1, lz)) continue;
                    float h = waterHeight(lx, y, lz);
                    float X = snap.baseWx + lx, Z = snap.baseWz + lz;
                    for (int d = 0; d < 4; d++) {
                        int nx = lx + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = lz + (d == 2 ? 1 : d == 3 ? -1 : 0);
                        float low;
                        byte nbk = snap.getLocal(nx, y, nz);
                        if (isWaterlogged(nbk)) continue;
                        if (nbk == WATER) {
                            low = waterHeight(nx, y, nz);
                            if (low >= h - 0.01f) continue;
                        } else if (waterFaceOpen(nx, y, nz)) {
                            low = 0f;
                        } else continue;
                        float y0 = y + low, y1 = y + h, sideV = (h - low) * 0.936f;
                        if (d == 0) waterQuad(X + 1, y0, Z, X + 1, y1, Z + 1, 0.936f, sideV, 0.82f);
                        else if (d == 1) waterQuad(X, y0, Z, X, y1, Z + 1, 0.936f, sideV, 0.82f);
                        else if (d == 2) waterQuad(X, y0, Z + 1, X + 1, y1, Z + 1, 0.936f, sideV, 0.74f);
                        else waterQuad(X, y0, Z, X + 1, y1, Z, 0.936f, sideV, 0.74f);
                    }
                    if (waterFaceOpen(lx, y - 1, lz)) waterQuad(X, y, Z, X + 1, y, Z + 1, 0.936f, 0.936f, 0.6f);
                }
            }
        }
    }

    /** v0.1.60: a face of a lava cell: the molten tile, unshaded and self-lit, against anything open but lava or water. */
    private boolean lavaFace(int lx, int y, int lz, int dir, FaceOut out) {
        if (snap.metaLocal(lx, y, lz) != MarshintineLava.META) return false;
        int nx = lx + (dir == 4 ? 1 : (dir == 5 ? -1 : 0));
        int ny = y + (dir == 0 ? 1 : (dir == 1 ? -1 : 0));
        int nz = lz + (dir == 2 ? 1 : (dir == 3 ? -1 : 0));
        if (!openLocal(WATER, nx, ny, nz)) return false;
        int[] t = MarshintineAtlasExt.tile(MarshintineLava.T_LAVA);
        float glow = dir == 0 ? 1.0f : 0.86f;
        out.ox = t[0]; out.oy = t[1]; out.su = 1f; out.sv = 1f;
        out.r = glow; out.g = glow; out.b = glow;
        out.a0 = out.a1 = out.a2 = out.a3 = 1f;
        out.sky = skyLight(nx, ny, nz); out.blk = MarshintineLightColours.pack(1.0f, MarshintineLightColours.of(MAGMA_LIGHT));
        out.noMerge = false;
        out.sig = packSig(WATER, t[0], t[1], false, glow, glow, glow, 1f, 1f, 1f, 1f);
        return true;
    }

    /** v0.1.205: lava in this snapshot. */
    private boolean lavaLocal(int lx, int y, int lz) {
        if (y < snap.yBase || y >= snap.yTop()) return false;
        return snap.getLocal(lx, y, lz) == WATER && snap.metaLocal(lx, y, lz) == MarshintineLava.META;
    }

    /** v0.1.205: how high lava stands in its cell: a source 0.9, each step of flow lower, lava under lava full. */
    float lavaHeight(int lx, int y, int lz) {
        if (lavaLocal(lx, y + 1, lz)) return 1.0f;
        int level = snap.fluidLocal(lx, y, lz);
        if (level == 0 || level >= 8) return 0.90f;
        return Math.max(0.16f, 0.90f - level * 0.22f);
    }

    /**
     * v0.1.205 a lava cell shaped like water: its top at the height its level gives, steps down to weaker flow and
     * sides only where open. Unshaded and self-lit, so it glows the same in the dark.
     */
    private void emitLava(int lx, int y, int lz) {
        lightCell(opaque, lx, y, lz, skyLight(lx, y + 1, lz), MarshintineLightColours.pack(1.0f, MarshintineLightColours.of(MAGMA_LIGHT)));
        int[] t = MarshintineAtlasExt.tile(MarshintineLava.T_LAVA);
        float u0 = t[0] * T16 + 0.0002f, v0 = t[1] * T16 + 0.0002f, sz = T16 * 0.996f;
        float x0 = snap.baseWx + lx, z0 = snap.baseWz + lz, x1 = x0 + 1, z1 = z0 + 1, yb = y;
        float u1 = u0 + sz, v1 = v0 + sz;
        /* the surface slopes like water's: each corner stands at the mean of the cells round it, so flows run down smoothly */
        float h00 = lavaCorner(lx, y, lz), h10 = lavaCorner(lx + 1, y, lz), h01 = lavaCorner(lx, y, lz + 1), h11 = lavaCorner(lx + 1, y, lz + 1);
        boolean full = h00 >= 0.999f && h10 >= 0.999f && h01 >= 0.999f && h11 >= 0.999f;
        if (!lavaLocal(lx, y + 1, lz) && (!full || openLocal(WATER, lx, y + 1, lz))) {
            col(1f, 1f, 1f);
            v(x0, yb + h00, z0, u0, v0); v(x0, yb + h01, z1, u0, v1); v(x1, yb + h11, z1, u1, v1); v(x1, yb + h10, z0, u1, v0);
        }
        if (!lavaLocal(lx, y - 1, lz) && openLocal(WATER, lx, y - 1, lz)) {
            col(0.72f, 0.72f, 0.72f);
            v(x0, yb, z1, u0, v1); v(x0, yb, z0, u0, v0); v(x1, yb, z0, u1, v0); v(x1, yb, z1, u1, v1);
        }
        for (int d = 0; d < 4; d++) {
            int nx = lx + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = lz + (d == 2 ? 1 : d == 3 ? -1 : 0);
            if (lavaLocal(nx, y, nz) || !openLocal(WATER, nx, y, nz)) continue;   /* lava beside lava shares its corners: no wall */
            float c = d < 2 ? 0.88f : 0.80f;
            col(c, c, c);
            if (d == 0) { v(x1, yb, z1, u0, v1); v(x1, yb, z0, u1, v1); v(x1, yb + h10, z0, u1, v1 - h10 * sz); v(x1, yb + h11, z1, u0, v1 - h11 * sz); }
            else if (d == 1) { v(x0, yb, z0, u0, v1); v(x0, yb, z1, u1, v1); v(x0, yb + h01, z1, u1, v1 - h01 * sz); v(x0, yb + h00, z0, u0, v1 - h00 * sz); }
            else if (d == 2) { v(x0, yb, z1, u0, v1); v(x1, yb, z1, u1, v1); v(x1, yb + h11, z1, u1, v1 - h11 * sz); v(x0, yb + h01, z1, u0, v1 - h01 * sz); }
            else { v(x1, yb, z0, u0, v1); v(x0, yb, z0, u1, v1); v(x0, yb + h00, z0, u1, v1 - h00 * sz); v(x1, yb + h10, z0, u0, v1 - h10 * sz); }
        }
    }

    /** v0.1.205: the height of the lava surface at a cell corner: the mean of the lava cells that meet there (full if any has lava over it). */
    private float lavaCorner(int cx, int y, int cz) {
        float sum = 0f; int n = 0;
        for (int dx = -1; dx <= 0; dx++) for (int dz = -1; dz <= 0; dz++) {
            int x = cx + dx, z = cz + dz;
            if (lavaLocal(x, y, z)) {
                if (lavaLocal(x, y + 1, z)) return 1.0f;
                sum += lavaHeight(x, y, z); n++;
            } else if (openLocal(WATER, x, y, z)) { sum += 0.08f; n++; }   /* open ground beside it pulls the edge down a little */
        }
        return n == 0 ? 0.9f : Math.min(1f, sum / n);
    }

    /** v0.1.171: the flattened id of the cube whose face is being worked out (0 for a legacy block). */
    private int curFlat = 0;

    private boolean computeGenericFace(int lx, int y, int lz, int dir, FaceOut out) {
        out.smooth = false;   /* v0.1.148: the face object is reused; only smoothCorners sets this */
        curFlat = snap.ext == null ? 0 : snap.extLocal(lx, y, lz);
        if (skipDeep && y + 1 <= deepCut) return false;
        byte b = snap.getLocal(lx, y, lz);
        if (b == WATER) return false;   /* v0.1.205 lava is drawn by emitLava (lavaFace is kept for reference) */
        if (!isGenericCube(b)) return false;
        if (b == (byte) MarshintineStates114.STONE_HOST && MarshintineLibrary.lectern(snap.metaLocal(lx, y, lz))) return false;   /* v0.1.142 drawn as a model */
        if (snap.ext != null && MarshintineSmokeworks.isWorkshop(snap.extLocal(lx, y, lz))) return false;   /* v0.1.177 drawn as a model */
        if (snap.ext != null && MarshintineIndustry.owns(snap.extLocal(lx, y, lz))) return false;   /* v0.1.222 drawn each frame */
        if (snap.ext != null && MarshintinePottery.isModel(snap.extLocal(lx, y, lz))) return false;   /* v0.1.180 drawn as a model */
        if (snap.ext != null && MarshintineBottles.isModel(snap.extLocal(lx, y, lz))) return false;   /* v0.1.181 drawn as a model */
        if (snap.ext != null && snap.extLocal(lx, y, lz) == MarshintineDrying.RACK) return false;   /* v0.1.182 drawn as a model */
        if (snap.ext != null && MarshintineLarder.isModel(snap.extLocal(lx, y, lz))) return false;   /* v0.1.185 drawn as a model */
        if (b == (byte) MarshintineStates114.STONE_HOST && MarshintineWaystations.isState(snap.metaLocal(lx, y, lz))) return false;   /* v0.1.146 drawn as a model */
        if (b == (byte) MarshintineStates114.STONE_HOST && snap.metaLocal(lx, y, lz) == MarshintineBees.S_HONEY) return false;   /* v0.1.151 drawn see-through (emitHoney) */
        if (b == (byte) 38) return false;   /* v0.1.147 the rune altar is drawn as a model */
        int nx = lx + (dir == 4 ? 1 : (dir == 5 ? -1 : 0));
        int ny = y + (dir == 0 ? 1 : (dir == 1 ? -1 : 0));
        int nz = lz + (dir == 2 ? 1 : (dir == 3 ? -1 : 0));
        if (!openLocal(b, nx, ny, nz)) return false;

        int[] uv = tileUv(b, dir == 0 ? 0 : (dir == 1 ? 2 : 1));
        int flatId = snap.ext == null ? 0 : snap.extLocal(lx, y, lz);   /* v0.1.170 a flattened block wears its own faces over its carrier */
        if (flatId != 0) { int[] ft = MarshintineFlatBlocks.shape(flatId) == MarshintineFlatBlocks.SHAPE_LOG ? MarshintineFlatBlocks.logTile(flatId, snap.metaLocal(lx, y, lz), dir) : MarshintineFlatBlocks.tile(flatId, dir == 0 ? 0 : (dir == 1 ? 2 : 1)); if (ft != null) uv = ft; }   /* v0.1.178 logs lie along their axis */
        int decorMeta = flatId != 0 ? 0 : (b == 25 || b == PLANKS || b == ROSE_GLASS_B || b == LOG || b == 2) ? snap.metaLocal(lx, y, lz) : 0;   /* v0.1.71: farmland is dirt with a state */   // v0.1.13 host cube states (v0.1.14: logs)
        int[] t114 = decorMeta != 0 ? MarshintineStates114.cubeTile(b, decorMeta, dir) : null;   // v0.1.14 basalt, granite, calcite, bricks, budding crystal, sideways and birch logs
        if (t114 != null) { uv = t114; decorMeta = 0; }
        if (decorMeta != 0) {
            boolean below = snap.getLocal(lx, y - 1, lz) == b && snap.metaLocal(lx, y - 1, lz) == decorMeta, above = snap.getLocal(lx, y + 1, lz) == b && snap.metaLocal(lx, y + 1, lz) == decorMeta;
            int[] d = MarshintineDecor.cubeTile(b, decorMeta, dir == 0 ? 0 : (dir == 1 ? 2 : 1), below, above);
            if (d != null) uv = d;
        }
        int uTile = uv[0], vTile = uv[1];
        float u0 = uTile / 16f, v0 = vTile / 16f, u1 = u0 + 1f / 16f, v1 = v0 + 1f / 16f;
        float shade = dir == 0 ? 1.0f : (dir == 1 ? 0.50f : (dir <= 3 ? 0.80f : 0.60f));

        // Continuity CTM: connected glass & bookshelf faces get trimmed atlas UVs and flat shading
        if (ContinuityCtm.enabled && (b == CLEAR_GLASS || b == BOOKSHELF)) {
            float trim = 1.2f / 256f;
            boolean connL = false, connR = false, connU = false, connD = false;
            if (dir == 2) { connL = snap.getLocal(lx - 1, y, lz) == b; connR = snap.getLocal(lx + 1, y, lz) == b; connU = snap.getLocal(lx, y + 1, lz) == b; connD = snap.getLocal(lx, y - 1, lz) == b; }
            else if (dir == 3) { connL = snap.getLocal(lx + 1, y, lz) == b; connR = snap.getLocal(lx - 1, y, lz) == b; connU = snap.getLocal(lx, y + 1, lz) == b; connD = snap.getLocal(lx, y - 1, lz) == b; }
            else if (dir == 4) { connL = snap.getLocal(lx, y, lz + 1) == b; connR = snap.getLocal(lx, y, lz - 1) == b; connU = snap.getLocal(lx, y + 1, lz) == b; connD = snap.getLocal(lx, y - 1, lz) == b; }
            else if (dir == 5) { connL = snap.getLocal(lx, y, lz - 1) == b; connR = snap.getLocal(lx, y, lz + 1) == b; connU = snap.getLocal(lx, y + 1, lz) == b; connD = snap.getLocal(lx, y - 1, lz) == b; }
            if (connL) u0 += trim;
            if (connR) u1 -= trim;
            if (connU && b == CLEAR_GLASS) v0 += trim;
            if (connD && b == CLEAR_GLASS) v1 -= trim;
            out.ox = u0 * 16f; out.oy = v0 * 16f; out.su = (u1 - u0) * 16f; out.sv = (v1 - v0) * 16f;
            out.r = shade; out.g = shade; out.b = shade;
            out.a0 = out.a1 = out.a2 = out.a3 = 1f;
            out.sky = skyLight(nx, ny, nz); out.blk = sampleLightAtLocal(lx, y, lz);
            out.noMerge = true;
            out.sig = packSig(b, uv[0], uv[1], false, shade, shade, shade, 1f, 1f, 1f, 1f);
            smoothCorners(lx, y, lz, dir, out);
            return true;
        }

        boolean betterGrassSide = false;
        if (b == GRASS && dir >= 2 && y > 1) {
            int gx = lx + (dir == 4 ? 1 : (dir == 5 ? -1 : 0));
            int gz = lz + (dir == 2 ? 1 : (dir == 3 ? -1 : 0));
            betterGrassSide = MarshintineBraes.betterGrass && snap.getLocal(gx, y - 1, gz) == GRASS;
        }
        if (betterGrassSide) {
            uTile = 0; vTile = 0;
            u0 = 0f; v0 = 0f; u1 = 1f / 16f; v1 = 1f / 16f;
        }

        out.blk = sampleLightAtLocal(lx, y, lz);
        out.sky = skyLight(nx, ny, nz);
        final float lit = 1f, rTint = 1f, gTint = 1f, bTint = 1f; // light is applied in the shader (sky x daylight, block, held)
        float baseR = shade * lit * rTint, baseG = shade * lit * gTint, baseB = shade * lit * bTint;
        int ci = lx * 16 + lz;
        if (b == GRASS && (dir == 0 || betterGrassSide)) {
            boolean adjSnow = MarshintineBraes.betterSnow &&
                    (snap.getLocal(lx + 1, y, lz) == SNOW_BLOCK || snap.getLocal(lx - 1, y, lz) == SNOW_BLOCK
                    || snap.getLocal(lx, y, lz + 1) == SNOW_BLOCK || snap.getLocal(lx, y, lz - 1) == SNOW_BLOCK);
            float m = betterGrassSide ? shade : 1f;
            baseR = (adjSnow ? 0.86f : grassR[ci]) * lit * rTint * m;
            baseG = (adjSnow ? 0.90f : grassG[ci]) * lit * gTint * m;
            baseB = (adjSnow ? 0.96f : grassB[ci]) * lit * bTint * m;
        } else if (b == LEAVES && (flatId == 0 || !MarshintineFlatBlocks.ownColour(flatId))) {   /* v0.1.178 the woods' leaves keep their own colours */
            baseR = leafR[ci] * shade * lit * rTint;
            baseG = leafG[ci] * shade * lit * gTint;
            baseB = leafB[ci] * shade * lit * bTint;
        } else if (b == 97) { // CHERRY BLOSSOM LEAVES: grey leaf tile tinted blossom pink
            baseR = 0.98f * shade * lit * rTint;
            baseG = 0.66f * shade * lit * gTint;
            baseB = 0.80f * shade * lit * bTint;
        }
        if (b == ROSE_GLASS_B && decorMeta >= 1 && decorMeta <= 5) { float[] tt = MarshintineDecor.glassTint(decorMeta); baseR *= tt[0]; baseG *= tt[1]; baseB *= tt[2]; }   // v0.1.13 stained glass
        if (dir == 0 && stainedAbove != null) {   // v0.1.13: sunlight through a stained glass roof colours the floor under it
            int ci2 = (lx + PAD) * SPAN + (lz + PAD), st = stainedAbove[ci2];
            if (st != 0 && y == skyTop[ci2]) { float[] tt = MarshintineDecor.glassTint(st); baseR *= 0.45f + 0.55f * tt[0]; baseG *= 0.45f + 0.55f * tt[1]; baseB *= 0.45f + 0.55f * tt[2]; }
        }
        baseR = clamp01(baseR); baseG = clamp01(baseG); baseB = clamp01(baseB);
        sampleFaceAo(lx, y, lz, dir, aoTmp);

        out.ox = uTile; out.oy = vTile; out.su = 1f; out.sv = 1f;
        out.noMerge = (b == GRASS && dir >= 2 && !betterGrassSide);
        out.r = baseR; out.g = baseG; out.b = baseB;
        out.a0 = aoTmp[0]; out.a1 = aoTmp[1]; out.a2 = aoTmp[2]; out.a3 = aoTmp[3];
        out.sig = packSig(b, uTile, vTile, betterGrassSide, baseR, baseG, baseB, aoTmp[0], aoTmp[1], aoTmp[2], aoTmp[3]);
        smoothCorners(lx, y, lz, dir, out);
        return true;
    }

    /**
     * v0.1.148 Better Light: light worked out at each corner of the face (see {@link MarshintineBetterLight#corner}).
     * When all four corners agree the face keeps one value (and still merges with its neighbours); when they differ the
     * face is drawn on its own with light set corner by corner.
     */
    private void smoothCorners(int lx, int y, int lz, int dir, FaceOut out) {
        out.smooth = false;
        int colour = MarshintineLightColours.colourOf(out.blk); float lvl = MarshintineLightColours.levelOf(out.blk);
        out.fr = lvl * MarshintineLightColours.PALETTE[colour * 3]; out.fg = lvl * MarshintineLightColours.PALETTE[colour * 3 + 1]; out.fb = lvl * MarshintineLightColours.PALETTE[colour * 3 + 2];
        if (!MarshintineBetterLight.enabled || !MarshintineBraes.smoothLighting) return;
        byte self = snap.getLocal(lx, y, lz);
        if (isLightEmitter(self) && MarshintineBlockStates.emitsLight(self & 0xFF, snap.metaLocal(lx, y, lz))) {   // a light glows in its own colour, evenly
            float[] own = MarshintineBetterLight.emitterRgb(self & 0xFF);
            out.fr = own[0]; out.fg = own[1]; out.fb = own[2];
            out.blk = MarshintineLightColours.pack(1f, MarshintineLightColours.of(self & 0xFF));
            return;
        }
        blkCells.set(lx, y, lz, 0); skyCells.set(lx, y, lz, 1);
        rCells.set(lx, y, lz, 2); gCells.set(lx, y, lz, 3); bCells.set(lx, y, lz, 4);
        boolean same = true;
        final float eps = 0.5f / 255f;
        for (int k = 0; k < 4; k++) {
            out.cb[k] = MarshintineBetterLight.corner(dir, k, blkCells);
            out.cs[k] = MarshintineBetterLight.corner(dir, k, skyCells);
            out.crgb[k * 3] = MarshintineBetterLight.corner(dir, k, rCells);
            out.crgb[k * 3 + 1] = MarshintineBetterLight.corner(dir, k, gCells);
            out.crgb[k * 3 + 2] = MarshintineBetterLight.corner(dir, k, bCells);
            if (k > 0 && (Math.abs(out.cb[k] - out.cb[0]) > eps || Math.abs(out.cs[k] - out.cs[0]) > eps
                    || Math.abs(out.crgb[k * 3] - out.crgb[0]) > eps || Math.abs(out.crgb[k * 3 + 1] - out.crgb[1]) > eps || Math.abs(out.crgb[k * 3 + 2] - out.crgb[2]) > eps)) same = false;
        }
        out.fr = out.crgb[0]; out.fg = out.crgb[1]; out.fb = out.crgb[2];
        if (same) { out.blk = MarshintineLightColours.pack(out.cb[0], colour); out.sky = out.cs[0]; }
        else { out.smooth = true; out.noMerge = true; }
    }

    /** v0.1.148: Better Light blends light colours per vertex (the shader reads the r, g, b channel instead of the palette). */
    static boolean blendLight() { return MarshintineBetterLight.enabled && MarshintineBraes.smoothLighting; }
    private static int q8(float v) { return Math.round(clamp01(v) * 255f); }

    /** Light for a whole special block (torch, plant, model): the level as before, and with Better Light the blended colour there. */
    private void lightCell(FloatList t, int lx, int y, int lz, float sky, float blk) {
        t.light(sky, blk);
        if (blendLight()) { sampleRgbAtLocal(lx, y, lz, rgbTmp); t.light(sky, blk, rgbTmp[0], rgbTmp[1], rgbTmp[2]); }
    }
    private final float[] rgbTmp = new float[3];

    /**
     * v0.1.148 Better Light: the colour of the block light in a cell. The brightness is that of the strongest light
     * (as it always was), and the hue is a mix of every light in reach, each weighted by its strength to the fourth power,
     * so the nearest light leads and overlapping lights blend (a rose torch beside a marshdust torch fades gold to
     * blue). Mixing hues this way keeps colours rich instead of washing out towards white. Lights keep their full
     * colour: a block given a colour through BratRBI-iAPI shines in exactly that colour, not the nearest palette slot.
     * Cached per cell like the level.
     */
    void sampleRgbAtLocal(int lx, int y, int lz, float[] out) {
        int ry = y - snap.yBase;
        int ci = (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && ry >= 0 && ry < snap.yCount) ? (lx * 16 + lz) * snap.yCount + ry : -1;
        if (ci >= 0 && rgbCache[ci * 3] >= 0f) { out[0] = rgbCache[ci * 3]; out[1] = rgbCache[ci * 3 + 1]; out[2] = rgbCache[ci * 3 + 2]; return; }
        float fx = snap.baseWx + lx + 0.5f, fz = snap.baseWz + lz + 0.5f;
        float flicker = 0.94f + (float) Math.sin(snap.lightTime * 11.0 + fx * 1.7 + fz * 2.3) * 0.06f;
        int bx = snap.baseWx + lx, by = y, bz = snap.baseWz + lz;
        float sr = 0f, sg = 0f, sb = 0f, strongest = 0f;   // weighted hue sums, and the brightest light
        for (int e = 0; e < emitterCount; e++) {
            int dx = emX[e] - bx, dy = emY[e] - by, dz = emZ[e] - bz;
            if (dx < -6 || dx > 6 || dy < -5 || dy > 5 || dz < -6 || dz > 6) continue;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float rad = emitterRadius(emId[e]);
            if (dist >= rad) continue;
            float lv = (float) (1.0 - dist / rad) * flicker;
            float[] c = MarshintineLamps.rgbOf(emId[e]); if (c == null) c = MarshintineBetterLight.emitterRgb(emId[e] == LAVA_LIGHT ? -1 : emId[e] & 0xFF);   /* ids over 127 are stored as negative bytes */
            float l2 = lv * lv, wgt = l2 * l2;   // the fourth power: the nearest light clearly leads, and hues stay vivid
            sr += wgt * c[0]; sg += wgt * c[1]; sb += wgt * c[2];
            if (lv > strongest) strongest = lv;
        }
        float peak = Math.max(sr, Math.max(sg, sb)), k = peak > 1e-6f ? Math.min(1f, strongest) / peak : 0f;
        out[0] = sr * k; out[1] = sg * k; out[2] = sb * k;   // the brightest channel equals the strongest light
        if (ci >= 0) { rgbCache[ci * 3] = out[0]; rgbCache[ci * 3 + 1] = out[1]; rgbCache[ci * 3 + 2] = out[2]; }
    }
    private float[] rgbCache = new float[0];

    /** The mesher's view of the cells round a block, for the corner sums: solid means a light-stopping cube. */
    private final class SnapCells implements MarshintineBetterLight.Cells {
        int bx, by, bz, what;   // 0 block level, 1 sky, 2..4 block colour r, g, b
        final float[] c = new float[3];
        void set(int x, int y, int z, int what) { bx = x; by = y; bz = z; this.what = what; }
        public boolean solid(int dx, int dy, int dz) { return occludesLocal(bx + dx, by + dy, bz + dz); }
        public float light(int dx, int dy, int dz) {
            return switch (what) {
                case 0 -> MarshintineLightColours.levelOf(sampleLightAtLocal(bx + dx, by + dy, bz + dz));
                case 1 -> skyLight(bx + dx, by + dy, bz + dz);
                default -> { sampleRgbAtLocal(bx + dx, by + dy, bz + dz, c); yield c[what - 2]; }
            };
        }
    }
    private final SnapCells blkCells = new SnapCells(), skyCells = new SnapCells(), rCells = new SnapCells(), gCells = new SnapCells(), bCells = new SnapCells();

    private static long packSig(byte b, int uTile, int vTile, boolean betterGrass, float r, float g, float bl, float a0, float a1, float a2, float a3) {
        int qr = (int) Math.round(clamp01(r) * 255f), qg = (int) Math.round(clamp01(g) * 255f), qb = (int) Math.round(clamp01(bl) * 255f);
        int q0 = Math.round(clamp01(a0) * 31f), q1 = Math.round(clamp01(a1) * 31f), q2 = Math.round(clamp01(a2) * 31f), q3 = Math.round(clamp01(a3) * 31f);
        long sig = (b & 0xFFL)
                | ((long) (uTile & 31) << 8)
                | ((long) (vTile & 31) << 13)
                | ((betterGrass ? 1L : 0L) << 18)
                | ((long) qr << 19)
                | ((long) qg << 27)
                | ((long) qb << 35)
                | ((long) q0 << 43)
                | ((long) q1 << 48)
                | ((long) q2 << 53)
                | ((long) q3 << 58)
                | ((long) ((vTile >> 5) & 1) << 63);   /* v0.1.171: rows 32..63 (the extension tiles of the flattened blocks) */
        return sig == 0L ? 1L : sig; // 0 is reserved for "no face"
    }

    /**
     * Emits one axis-aligned face quad. Extents follow the face direction:
     * dir 0/1: w along +X, h along +Z; dir 2/3: w along +X, h along +Y; dir 4/5: w along +Z, h along +Y.
     */
    private void emitQuad(int dir, float X, float Y, float Z, float w, float h,
                          float ox, float oy, float su, float sv,
                          float r, float g, float b, float a0, float a1, float a2, float a3) {
        float r0 = r * a0, g0 = g * a0, b0 = b * a0;
        float r1 = r * a1, g1 = g * a1, b1 = b * a1;
        float r2 = r * a2, g2 = g * a2, b2 = b * a2;
        float r3 = r * a3, g3 = g * a3, b3 = b * a3;
        switch (dir) {
            case 0 -> {
                qv(0, X, Y + 1, Z, 0f, 0f, r0, g0, b0, ox, oy);
                qv(1, X, Y + 1, Z + h, 0f, sv, r1, g1, b1, ox, oy);
                qv(2, X + w, Y + 1, Z + h, su, sv, r2, g2, b2, ox, oy);
                qv(3, X + w, Y + 1, Z, su, 0f, r3, g3, b3, ox, oy);
            }
            case 1 -> {
                qv(0, X, Y, Z + h, 0f, 0f, r0, g0, b0, ox, oy);
                qv(1, X, Y, Z, 0f, sv, r1, g1, b1, ox, oy);
                qv(2, X + w, Y, Z, su, sv, r2, g2, b2, ox, oy);
                qv(3, X + w, Y, Z + h, su, 0f, r3, g3, b3, ox, oy);
            }
            case 2 -> {
                qv(0, X, Y, Z + 1, 0f, sv, r0, g0, b0, ox, oy);
                qv(1, X + w, Y, Z + 1, su, sv, r1, g1, b1, ox, oy);
                qv(2, X + w, Y + h, Z + 1, su, 0f, r2, g2, b2, ox, oy);
                qv(3, X, Y + h, Z + 1, 0f, 0f, r3, g3, b3, ox, oy);
            }
            case 3 -> {
                qv(0, X + w, Y, Z, su, sv, r0, g0, b0, ox, oy);
                qv(1, X, Y, Z, 0f, sv, r1, g1, b1, ox, oy);
                qv(2, X, Y + h, Z, 0f, 0f, r2, g2, b2, ox, oy);
                qv(3, X + w, Y + h, Z, su, 0f, r3, g3, b3, ox, oy);
            }
            case 4 -> { // +X face: width runs along Z (w), height along Y (h)
                qv(0, X + 1, Y, Z + w, 0f, sv, r0, g0, b0, ox, oy);
                qv(1, X + 1, Y, Z, su, sv, r1, g1, b1, ox, oy);
                qv(2, X + 1, Y + h, Z, su, 0f, r2, g2, b2, ox, oy);
                qv(3, X + 1, Y + h, Z + w, 0f, 0f, r3, g3, b3, ox, oy);
            }
            case 5 -> {
                qv(0, X, Y, Z, 0f, sv, r0, g0, b0, ox, oy);
                qv(1, X, Y, Z + w, su, sv, r1, g1, b1, ox, oy);
                qv(2, X, Y + h, Z + w, su, 0f, r2, g2, b2, ox, oy);
                qv(3, X, Y + h, Z, 0f, 0f, r3, g3, b3, ox, oy);
            }
        }
    }

    /** v0.1.148 Better Light: per-corner light for the next quad (set by the greedy sweep for a smooth face). */
    private final float[] vSky = new float[4], vBlk = new float[4], vR = new float[4], vG = new float[4], vB = new float[4];
    private boolean perVertex;
    private void qv(int k, float x, float y, float z, float lu, float lv, float r, float g, float b, float tu, float tv) {
        if (perVertex) target.light(vSky[k], vBlk[k], vR[k], vG[k], vB[k]);
        target.add10(x, y, z, lu, lv, r, g, b, tu, tv);
    }

    /** Single full face with lighting + AO, used by special blocks that embed a solid cube face. */
    private void emitDirectFace(byte b, int lx, int y, int lz, int dir, float shade, int[] uv) {
        float blk = sampleLightAtLocal(lx, y, lz);
        float depthSky = skyLight(lx + (dir == 4 ? 1 : dir == 5 ? -1 : 0), y + (dir == 0 ? 1 : dir == 1 ? -1 : 0), lz + (dir == 2 ? 1 : dir == 3 ? -1 : 0));
        float baseR = clamp01(shade), baseG = clamp01(shade), baseB = clamp01(shade);
        sampleFaceAo(lx, y, lz, dir, aoTmp);
        target.light(depthSky, blk);
        emitQuad(dir, snap.baseWx + lx, y, snap.baseWz + lz, 1, 1, uv[0], uv[1], 1f, 1f,
                baseR, baseG, baseB, aoTmp[0], aoTmp[1], aoTmp[2], aoTmp[3]);
    }

    // ------------------------------------------------------------------------------------------
    // Snapshot lighting & AO
    // ------------------------------------------------------------------------------------------

    static final byte MAGMA_LIGHT = 39;
    /** v0.1.61: lava's own light (not a block id): full strength, in the magma colour. */
    static final int LAVA_LIGHT = 300;

    /** Magma lights its surroundings only where it lies open to air or water above, on every third block in x and z. */
    static boolean magmaLights(Snapshot s, int lx, int y, int lz) {
        int wx = s.baseWx + lx, wz = s.baseWz + lz;
        if (Math.floorMod(wx, 3) != 0 || Math.floorMod(wz, 3) != 0) return false;
        byte up = s.getLocal(lx, y + 1, lz);
        return up == 0 || up == 6;
    }

    /** v0.1.61: lava glowing through a window: every other block of lava that has glass beside or above it. */
    static boolean lavaBehindGlass(Snapshot s, int lx, int y, int lz) {
        if (Math.floorMod(s.baseWx + lx + y + s.baseWz + lz, 2) != 0) return false;
        return s.getLocal(lx + 1, y, lz) == CLEAR_GLASS || s.getLocal(lx - 1, y, lz) == CLEAR_GLASS || s.getLocal(lx, y, lz + 1) == CLEAR_GLASS
                || s.getLocal(lx, y, lz - 1) == CLEAR_GLASS || s.getLocal(lx, y + 1, lz) == CLEAR_GLASS;
    }

    private static boolean isLightEmitter(byte b) {
        return MarshintineBlockData.lightLevel(b) > 0;
    }

    /** Reach of a block light in blocks: torches (14+) 8.5, a level-12 emitter about 6.5, dimmer ones less. */
    static float emitterRadius(int id) {
        if (id == LAVA_LIGHT) return 8.5f;
        if (MarshintineLamps.encoded(id)) return MarshintineLamps.radius(id);   /* v0.1.151 a candle's or lamp's own level */   // v0.1.61: lava shines as brightly as anything
        int l = MarshintineBlockData.lightLevel(id);
        return l >= 14 ? 8.5f : l * 0.54f;
    }

    private float sampleLightAtLocal(int lx, int y, int lz) {
        int ry = y - snap.yBase;
        int ci = (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && ry >= 0 && ry < snap.yCount) ? (lx * 16 + lz) * snap.yCount + ry : -1;
        if (ci >= 0) { float cached = lightCache[ci]; if (cached >= 0f) return cached; }
        float fx = snap.baseWx + lx + 0.5f, fy = y + 0.5f, fz = snap.baseWz + lz + 0.5f;
        float flicker = 0.94f + (float) Math.sin(snap.lightTime * 11.0 + fx * 1.7 + fz * 2.3) * 0.06f;
        float max = 0f; int col = MarshintineLightColours.WARM;
        // (A held torch is lit per pixel in the terrain shader around the player, so meshes never depend on it.)
        int bx = (int) Math.floor(fx), by = (int) Math.floor(fy), bz = (int) Math.floor(fz);
        for (int e = 0; e < emitterCount; e++) {
            int dx = emX[e] - bx, dy = emY[e] - by, dz = emZ[e] - bz;
            if (dx < -6 || dx > 6 || dy < -5 || dy > 5 || dz < -6 || dz > 6) continue;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float rad = emitterRadius(emId[e]);
            if (dist < rad) { float lv = (float) (1.0 - dist / rad) * flicker; if (lv > max) { max = lv; col = emId[e] == LAVA_LIGHT ? MarshintineLightColours.MAGMA : MarshintineLamps.colourSlot(emId[e]); } }
        }
        // v0.1.18 RGB light: the value carries the strongest light's colour too (see MarshintineLightColours.pack)
        float packed = MarshintineLightColours.pack(Math.min(1.0f, max), col);
        if (ci >= 0) lightCache[ci] = packed;
        return packed;
    }

    /** v0.1.162: a carved block whose parts cover its whole footprint stops the sun like a full block (a carved roof casts shade). */
    private boolean carvedShade(byte b, int lx, int y, int lz) {
        if ((b & 0xFF) != MarshintineNewBlocks.STANDING_STONE || snap.meta == null || snap.metaLocal(lx, y, lz) != MarshintineMasonry.S_CARVED) return false;
        MarshintineMasonry.Carve c = MarshintineMasonry.get(snap.baseWx + lx, y, snap.baseWz + lz);
        return c != null && c.shades();
    }

    /** v0.1.162: whether a part-sized cell next to a carving's face is filled: inside the carving by its parts, beyond it by the block there (or that block's own parts). */
    private boolean partFilled(MarshintineMasonry.Carve c, int lx, int y, int lz, int x, int py, int z) {
        int r = c.res;
        if (x >= 0 && py >= 0 && z >= 0 && x < r && py < r && z < r) return c.at(x, py, z);
        int ox = Math.floorDiv(x, r), oy = Math.floorDiv(py, r), oz = Math.floorDiv(z, r);
        int nlx = lx + ox, ny = y + oy, nlz = lz + oz;
        byte b = snap.getLocal(nlx, ny, nlz);
        if ((b & 0xFF) == MarshintineNewBlocks.STANDING_STONE && snap.meta != null && snap.metaLocal(nlx, ny, nlz) == MarshintineMasonry.S_CARVED) {
            MarshintineMasonry.Carve n = MarshintineMasonry.get(snap.baseWx + nlx, ny, snap.baseWz + nlz);
            if (n == null) return true;
            int k = n.res;
            return n.at(Math.floorMod(x, r) * k / r, Math.floorMod(py, r) * k / r, Math.floorMod(z, r) * k / r);
        }
        return OCCLUDER[b & 0xFF] && !OPEN[b & 0xFF];
    }

    /** v0.1.162: soft shade in a carving's corners, like the rest of the world: how much of what lies before a face's corner is filled. */
    private float carveAo(MarshintineMasonry.Carve c, int lx, int y, int lz, int dir, int front, int ca, int cb, int ia, int ib) {
        int oa = ia == ca ? ca - 1 : ca, ob = ib == cb ? cb - 1 : cb;
        boolean s1 = aoAt(c, lx, y, lz, dir, front, oa, ib), s2 = aoAt(c, lx, y, lz, dir, front, ia, ob);
        boolean cr = s1 && s2 || aoAt(c, lx, y, lz, dir, front, oa, ob);
        int n = (s1 ? 1 : 0) + (s2 ? 1 : 0) + (cr ? 1 : 0);
        return n == 0 ? 1f : n == 1 ? 0.86f : n == 2 ? 0.74f : 0.62f;
    }
    private boolean aoAt(MarshintineMasonry.Carve c, int lx, int y, int lz, int dir, int front, int a, int b) {
        return switch (dir) {
            case 0, 1 -> partFilled(c, lx, y, lz, a, front, b);
            case 2, 3 -> partFilled(c, lx, y, lz, a, b, front);
            default -> partFilled(c, lx, y, lz, front, b, a);
        };
    }

    private boolean occludesLocal(int lx, int y, int lz) {
        return OCCLUDER[snap.getLocal(lx, y, lz) & 0xFF];
    }

    /** Full opaque block for culling and cave-cut purposes (air, water, glass, ice, plants and props do not count). */
    public static boolean isCutOccluder(byte b) {
        return OCCLUDER[b & 0xFF];
    }

    /** v0.1.18 ENHANCED ambient occlusion: deeper corners and a softer falloff. */
    public static volatile boolean aoEnhanced = false;

    static float aoCurve(boolean s1, boolean s2, boolean c) {
        int occ = (s1 && s2) ? 3 : ((s1 ? 1 : 0) + (s2 ? 1 : 0) + (c ? 1 : 0));
        if (aoEnhanced) return switch (occ) { case 3 -> 0.42f; case 2 -> 0.60f; case 1 -> 0.80f; default -> 1.0f; };
        return switch (occ) {
            case 3 -> 0.58f;
            case 2 -> 0.72f;
            case 1 -> 0.86f;
            default -> 1.0f;
        };
    }

    /** Mirrors HorizonVertexAo.sampleFaceAo but reads the immutable snapshot. */
    private void sampleFaceAo(int lx, int y, int lz, int dir, float[] out) {
        if (!HorizonVertexAo.enabled || !MarshintineBraes.smoothLighting) {
            out[0] = out[1] = out[2] = out[3] = 1f;
            return;
        }
        switch (dir) {
            case 0 -> {
                out[0] = aoCurve(occludesLocal(lx - 1, y + 1, lz), occludesLocal(lx, y + 1, lz - 1), occludesLocal(lx - 1, y + 1, lz - 1));
                out[1] = aoCurve(occludesLocal(lx - 1, y + 1, lz), occludesLocal(lx, y + 1, lz + 1), occludesLocal(lx - 1, y + 1, lz + 1));
                out[2] = aoCurve(occludesLocal(lx + 1, y + 1, lz), occludesLocal(lx, y + 1, lz + 1), occludesLocal(lx + 1, y + 1, lz + 1));
                out[3] = aoCurve(occludesLocal(lx + 1, y + 1, lz), occludesLocal(lx, y + 1, lz - 1), occludesLocal(lx + 1, y + 1, lz - 1));
            }
            case 1 -> {
                out[0] = aoCurve(occludesLocal(lx - 1, y - 1, lz), occludesLocal(lx, y - 1, lz + 1), occludesLocal(lx - 1, y - 1, lz + 1));
                out[1] = aoCurve(occludesLocal(lx - 1, y - 1, lz), occludesLocal(lx, y - 1, lz - 1), occludesLocal(lx - 1, y - 1, lz - 1));
                out[2] = aoCurve(occludesLocal(lx + 1, y - 1, lz), occludesLocal(lx, y - 1, lz - 1), occludesLocal(lx + 1, y - 1, lz - 1));
                out[3] = aoCurve(occludesLocal(lx + 1, y - 1, lz), occludesLocal(lx, y - 1, lz + 1), occludesLocal(lx + 1, y - 1, lz + 1));
            }
            case 2 -> {
                out[0] = aoCurve(occludesLocal(lx - 1, y, lz + 1), occludesLocal(lx, y - 1, lz + 1), occludesLocal(lx - 1, y - 1, lz + 1));
                out[1] = aoCurve(occludesLocal(lx + 1, y, lz + 1), occludesLocal(lx, y - 1, lz + 1), occludesLocal(lx + 1, y - 1, lz + 1));
                out[2] = aoCurve(occludesLocal(lx + 1, y, lz + 1), occludesLocal(lx, y + 1, lz + 1), occludesLocal(lx + 1, y + 1, lz + 1));
                out[3] = aoCurve(occludesLocal(lx - 1, y, lz + 1), occludesLocal(lx, y + 1, lz + 1), occludesLocal(lx - 1, y + 1, lz + 1));
            }
            case 3 -> {
                out[0] = aoCurve(occludesLocal(lx + 1, y, lz - 1), occludesLocal(lx, y - 1, lz - 1), occludesLocal(lx + 1, y - 1, lz - 1));
                out[1] = aoCurve(occludesLocal(lx - 1, y, lz - 1), occludesLocal(lx, y - 1, lz - 1), occludesLocal(lx - 1, y - 1, lz - 1));
                out[2] = aoCurve(occludesLocal(lx - 1, y, lz - 1), occludesLocal(lx, y + 1, lz - 1), occludesLocal(lx - 1, y + 1, lz - 1));
                out[3] = aoCurve(occludesLocal(lx + 1, y, lz - 1), occludesLocal(lx, y + 1, lz - 1), occludesLocal(lx + 1, y + 1, lz - 1));
            }
            case 4 -> {
                out[0] = aoCurve(occludesLocal(lx + 1, y, lz + 1), occludesLocal(lx + 1, y - 1, lz), occludesLocal(lx + 1, y - 1, lz + 1));
                out[1] = aoCurve(occludesLocal(lx + 1, y, lz - 1), occludesLocal(lx + 1, y - 1, lz), occludesLocal(lx + 1, y - 1, lz - 1));
                out[2] = aoCurve(occludesLocal(lx + 1, y, lz - 1), occludesLocal(lx + 1, y + 1, lz), occludesLocal(lx + 1, y + 1, lz - 1));
                out[3] = aoCurve(occludesLocal(lx + 1, y, lz + 1), occludesLocal(lx + 1, y + 1, lz), occludesLocal(lx + 1, y + 1, lz + 1));
            }
            case 5 -> {
                out[0] = aoCurve(occludesLocal(lx - 1, y, lz - 1), occludesLocal(lx - 1, y - 1, lz), occludesLocal(lx - 1, y - 1, lz - 1));
                out[1] = aoCurve(occludesLocal(lx - 1, y, lz + 1), occludesLocal(lx - 1, y - 1, lz), occludesLocal(lx - 1, y - 1, lz + 1));
                out[2] = aoCurve(occludesLocal(lx - 1, y, lz + 1), occludesLocal(lx - 1, y + 1, lz), occludesLocal(lx - 1, y + 1, lz + 1));
                out[3] = aoCurve(occludesLocal(lx - 1, y, lz - 1), occludesLocal(lx - 1, y + 1, lz), occludesLocal(lx - 1, y + 1, lz - 1));
            }
            default -> out[0] = out[1] = out[2] = out[3] = 1f;
        }
    }

    private static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    // ------------------------------------------------------------------------------------------
    // Face culling rules & special block classification
    // ------------------------------------------------------------------------------------------

    private boolean openLocal(byte s, int lx, int y, int lz) {
        if (y < snap.yBase) return false;                 // nothing is ever seen from below the bedrock floor
        if (y >= snap.yTop()) return true;
        byte n = snap.getLocal(lx, y, lz);
        if (n == ICE) return s != ICE;                     // solid faces show through ice; ice-to-ice faces are culled
        if (n == ROSE_GLASS_B) return s != ROSE_GLASS_B;   // rose glass panes join seamlessly (v0.1.5)
        if (n == LEAVES || n == (byte) 97) return s != n || !MarshintineBraes.smartLeaves;   /* v0.1.170 fix: leaves have holes, so what's behind them keeps its faces (the ground under fallen leaves showed the void); Smart Leaves still hides the faces between two leaf blocks */
        if (n == CLEAR_GLASS) return s != CLEAR_GLASS || curFlat != snap.extLocal(lx, y, lz);   /* v0.1.171: two kinds of glass show the face between them */     /* v0.1.170 fix: the faces next to clear glass were culled as if it were stone, so you saw through them into the void; glass-to-glass still joins */
        if (n == WATER || WATERLOGGED[n & 0xFF]) return s != WATER;
        if (OPEN[n & 0xFF]) return true;
        if (n == (byte) MarshintineStates114.STONE_HOST && MarshintineLibrary.lectern(snap.metaLocal(lx, y, lz))) return true;   /* v0.1.142: a lectern hides nothing behind it */
        if (snap.ext != null && MarshintineSmokeworks.isWorkshop(snap.extLocal(lx, y, lz))) return true;   /* v0.1.177: nor does a smokehouse or bloomery */
        if (snap.ext != null && MarshintineIndustry.owns(snap.extLocal(lx, y, lz))) return true;   /* v0.1.222: nor a wheel, axle or machine */
        if (snap.ext != null && MarshintinePottery.isModel(snap.extLocal(lx, y, lz))) return true;   /* v0.1.180: nor does a pot */
        if (snap.ext != null && MarshintineBottles.isModel(snap.extLocal(lx, y, lz))) return true;   /* v0.1.181: nor a bottle or jar */
        if (snap.ext != null && snap.extLocal(lx, y, lz) == MarshintineDrying.RACK) return true;   /* v0.1.182: nor a drying rack */
        if (snap.ext != null && MarshintineLarder.isModel(snap.extLocal(lx, y, lz))) return true;   /* v0.1.185: nor a pot or plate */
        if (n == (byte) MarshintineStates114.STONE_HOST && MarshintineWaystations.isState(snap.metaLocal(lx, y, lz))) return true;   /* v0.1.146: nor does a waystation */
        if (n == (byte) MarshintineStates114.STONE_HOST && snap.metaLocal(lx, y, lz) == MarshintineBees.S_HONEY) return true;   /* v0.1.151: honey is see-through */
        if (n == (byte) 38) return true;   /* v0.1.147: nor the rune altar */
        return false;
    }

    /** v0.1.142: a lectern in the round: a plank base, a carved post, and a sloping desk (with an open book when it holds one). */
    private void emitLectern(int lx, int y, int lz, int meta) {
        int wx = snap.baseWx + lx, wz = snap.baseWz + lz;
        int[] side = MarshintineLibrary.cubeTile(meta, 2), top = MarshintineLibrary.cubeTile(meta, 0), plank = side;
        lectBox(wx, y, wz, 0f, 0f, 0f, 1f, 0.125f, 1f, plank, plank);                    // the base
        lectBox(wx, y, wz, 0.3125f, 0.125f, 0.3125f, 0.6875f, 0.80f, 0.6875f, side, side); // the post
        // the desk: a thick board sloping down towards +z, its top showing the desk (and the book)
        float x0 = wx + 0.02f, x1 = wx + 0.98f, zb = wz + 0.06f, zf = wz + 0.94f, yb = y + 1.0f, yf = y + 0.72f, t = 0.12f;
        float su0 = side[0] / 16f, sv0 = side[1] / 16f, su1 = su0 + 1f / 16f, sv1 = sv0 + 1f / 16f;
        float tu0 = top[0] / 16f, tv0 = top[1] / 16f, tu1 = tu0 + 1f / 16f, tv1 = tv0 + 1f / 16f;
        col(1f, 1f, 1f);   // the sloping top
        v(x0, yb, zb, tu0, tv0); v(x0, yf, zf, tu0, tv1); v(x1, yf, zf, tu1, tv1); v(x1, yb, zb, tu1, tv0);
        col(0.62f, 0.60f, 0.58f);   // its underside
        v(x0, yb - t, zb, su0, sv0); v(x1, yb - t, zb, su1, sv0); v(x1, yf - t, zf, su1, sv1); v(x0, yf - t, zf, su0, sv1);
        col(0.80f, 0.78f, 0.76f);   // back and front edges
        v(x1, yb - t, zb, su0, sv1); v(x0, yb - t, zb, su1, sv1); v(x0, yb, zb, su1, sv0); v(x1, yb, zb, su0, sv0);
        v(x0, yf - t, zf, su0, sv1); v(x1, yf - t, zf, su1, sv1); v(x1, yf, zf, su1, sv0); v(x0, yf, zf, su0, sv0);
        col(0.70f, 0.68f, 0.66f);   // the two sloping sides
        v(x1, yf - t, zf, su0, sv1); v(x1, yb - t, zb, su1, sv1); v(x1, yb, zb, su1, sv0); v(x1, yf, zf, su0, sv0);
        v(x0, yb - t, zb, su0, sv1); v(x0, yf - t, zf, su1, sv1); v(x0, yf, zf, su1, sv0); v(x0, yb, zb, su0, sv0);
    }

    /** v0.1.147 the rune altar: a footing, a recessed body, an overhanging top slab and four rune-stone knobs (12 of 16 tall, like a table). */
    private void emitAltar(int lx, int y, int lz) {
        int wx = snap.baseWx + lx, wz = snap.baseWz + lz;
        int[] side = tileUv((byte) 38, 1), top = tileUv((byte) 38, 0), bottom = tileUv((byte) 38, 2);
        lectBox(wx, y, wz, 0f, 0f, 0f, 1f, 0.125f, 1f, side, bottom);                              // the footing
        lectBox(wx, y, wz, 0.0625f, 0.125f, 0.0625f, 0.9375f, 0.625f, 0.9375f, side, top);       // the body, set back
        lectBox(wx, y, wz, 0f, 0.625f, 0f, 1f, 0.75f, 1f, side, top);                             // the top slab
        for (float[] k : new float[][]{{0.03f, 0.03f}, {0.84f, 0.03f}, {0.03f, 0.84f}, {0.84f, 0.84f}})
            lectBox(wx, y, wz, k[0], 0.75f, k[1], k[0] + 0.13f, 0.86f, k[1] + 0.13f, side, top);   // rune-stone knobs on the corners
    }

    /** v0.1.146 a waystation: a stepped plinth under a tapering shaft with a rune band and a capstone (two cells). */
    private void emitWaystation(int lx, int y, int lz, int meta) {
        int wx = snap.baseWx + lx, wz = snap.baseWz + lz;
        int[] stone = MarshintineAtlasExt.tile(MarshintineWaystations.T_STONE), cap = MarshintineAtlasExt.tile(MarshintineWaystations.T_CAP);
        if (meta == MarshintineWaystations.S_BASE) {
            lectBox(wx, y, wz, 0.0625f, 0f, 0.0625f, 0.9375f, 0.1875f, 0.9375f, stone, cap);        // the footing
            lectBox(wx, y, wz, 0.1250f, 0.1875f, 0.1250f, 0.8750f, 0.3750f, 0.8750f, stone, cap);   // the step
            lectBox(wx, y, wz, 0.2500f, 0.3750f, 0.2500f, 0.7500f, 1.0000f, 0.7500f, stone, cap);   // the shaft
        } else {
            int[] runes = MarshintineAtlasExt.tile(meta == MarshintineWaystations.S_TOP_LIT ? MarshintineWaystations.T_RUNES_LIT : MarshintineWaystations.T_RUNES);
            lectBox(wx, y, wz, 0.2500f, 0f, 0.2500f, 0.7500f, 0.30f, 0.7500f, stone, cap);           // the shaft goes on
            lectBox(wx, y, wz, 0.1875f, 0.30f, 0.1875f, 0.8125f, 0.62f, 0.8125f, runes, cap);       // the rune band, proud of the shaft
            lectBox(wx, y, wz, 0.2813f, 0.62f, 0.2813f, 0.7188f, 0.82f, 0.7188f, stone, cap);       // tapering
            lectBox(wx, y, wz, 0.3750f, 0.82f, 0.3750f, 0.6250f, 0.97f, 0.6250f, stone, cap);       // the capstone
        }
    }

    /**
     * v0.1.151 the honey block, in the see-through pass: a clear amber skin over the whole cell (its faces hidden against
     * other honey and against solid blocks, so a wall of honey reads as one piece) round a deeper core a pixel in.
     */
    private void emitHoney(int lx, int y, int lz) {
        int wx = snap.baseWx + lx, wz = snap.baseWz + lz;
        translucent.light(opaque.lSky, opaque.lBlk, opaque.lR, opaque.lG, opaque.lB);
        seeThrough = true;
        int[][] nb = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};
        boolean[] show = new boolean[6];
        for (int f = 0; f < 6; f++) {
            int nx = lx + nb[f][0], ny = y + nb[f][1], nz = lz + nb[f][2];
            byte n = snap.getLocal(nx, ny, nz);
            boolean honey = n == (byte) MarshintineStates114.STONE_HOST && snap.metaLocal(nx, ny, nz) == MarshintineBees.S_HONEY;
            show[f] = !honey && !occludesLocal(nx, ny, nz);
        }
        int[] skin = MarshintineAtlasExt.tile(MarshintineBees.T_HONEY), core = MarshintineAtlasExt.tile(MarshintineBees.T_HONEY_CORE);
        float p = 1f / 16f;
        maskBox(wx, y, wz, p, p, p, 1 - p, 1 - p, 1 - p, core, core, new boolean[]{true, true, true, true, true, true});
        maskBox(wx, y, wz, 0f, 0f, 0f, 1f, 1f, 1f, skin, skin, show);
        seeThrough = false;
    }

    /** v0.1.152: candles take the light round them, but their own flames never light the wax past soft (no neon glow). */
    static float softWax(float packed) {
        return MarshintineLightColours.pack(Math.min(MarshintineLightColours.levelOf(packed), 0.72f), MarshintineLightColours.colourOf(packed));
    }

    /** v0.1.151 one to four beeswax candles, the wax tinted its colour, each with a dark wick. */
    private void emitCandles(int wx, int y, int wz, int meta) {
        int[] wax = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_CANDLE);
        float[] k;
        if (MarshintineLamps.isCustom(meta)) { int c = MarshintineLamps.placedRgb(wx, y, wz); k = new float[]{(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }   /* a Dyeable Candle's own colour */
        else k = MarshintineLamps.WAX[MarshintineLamps.colour(meta)];
        float[] rim = {Math.min(1f, k[0] * 1.08f + 0.04f), Math.min(1f, k[1] * 1.08f + 0.04f), Math.min(1f, k[2] * 1.08f + 0.04f)};   // melted wax catches the light
        float[] drip = {Math.min(1f, k[0] * 1.03f + 0.02f), Math.min(1f, k[1] * 1.03f + 0.02f), Math.min(1f, k[2] * 1.03f + 0.02f)};
        float[] wick = {0.16f, 0.13f, 0.11f}, flame = {1.0f, 0.78f, 0.30f}, core = {1.0f, 0.97f, 0.80f};
        float sky = opaque.lSky, blk = opaque.lBlk, r0 = opaque.lR, g0 = opaque.lG, b0 = opaque.lB;
        for (float[] b : MarshintineLamps.model(meta)) {
            int kind = (int) b[6];
            boolean fire = kind == MarshintineLamps.FLAME || kind == MarshintineLamps.FLAME_CORE;
            if (fire) opaque.light(sky, MarshintineLightColours.pack(1f, MarshintineLightColours.WARM), 1f, 0.92f, 0.78f);   // the flame is its own light
            float[] c = kind == MarshintineLamps.WICK ? wick : kind == MarshintineLamps.RIM ? rim : kind == MarshintineLamps.DRIP ? drip : kind == MarshintineLamps.FLAME ? flame : kind == MarshintineLamps.FLAME_CORE ? core : k;
            tintBox(wx, y, wz, new float[]{b[0] / 16f, b[1] / 16f, b[2] / 16f, b[3] / 16f, b[4] / 16f, b[5] / 16f}, wax[0] / 16f, wax[1] / 16f, c);
            if (fire) opaque.light(sky, blk, r0, g0, b0);
        }
        col(1f, 1f, 1f);
    }

    /** Like lectBox, with each face drawn only when asked (order: top, bottom, +z, -z, +x, -x). */
    private void maskBox(int wx, int y, int wz, float ax, float ay, float az, float bx, float by, float bz, int[] sideT, int[] topT, boolean[] show) {
        float x0 = wx + ax, x1 = wx + bx, y0 = y + ay, y1 = y + by, z0 = wz + az, z1 = wz + bz;
        float su = sideT[0] / 16f, sv = sideT[1] / 16f, tu = topT[0] / 16f, tv = topT[1] / 16f, k = 1f / 16f;
        float vt = sv + (1 - by) * k, vb = sv + (1 - ay) * k;
        if (show[0]) { col(1f, 1f, 1f); v(x0, y1, z0, tu + ax * k, tv + az * k); v(x0, y1, z1, tu + ax * k, tv + bz * k); v(x1, y1, z1, tu + bx * k, tv + bz * k); v(x1, y1, z0, tu + bx * k, tv + az * k); }
        if (show[1]) { col(0.55f, 0.55f, 0.55f); v(x0, y0, z1, tu + ax * k, tv + bz * k); v(x0, y0, z0, tu + ax * k, tv + az * k); v(x1, y0, z0, tu + bx * k, tv + az * k); v(x1, y0, z1, tu + bx * k, tv + bz * k); }
        col(0.84f, 0.82f, 0.80f);
        if (show[2]) { v(x0, y0, z1, su + ax * k, vb); v(x1, y0, z1, su + bx * k, vb); v(x1, y1, z1, su + bx * k, vt); v(x0, y1, z1, su + ax * k, vt); }
        if (show[3]) { v(x1, y0, z0, su + ax * k, vb); v(x0, y0, z0, su + bx * k, vb); v(x0, y1, z0, su + bx * k, vt); v(x1, y1, z0, su + ax * k, vt); }
        col(0.70f, 0.68f, 0.66f);
        if (show[4]) { v(x1, y0, z1, su + az * k, vb); v(x1, y0, z0, su + bz * k, vb); v(x1, y1, z0, su + bz * k, vt); v(x1, y1, z1, su + az * k, vt); }
        if (show[5]) { v(x0, y0, z0, su + az * k, vb); v(x0, y0, z1, su + bz * k, vb); v(x0, y1, z1, su + bz * k, vt); v(x0, y1, z0, su + az * k, vt); }
        col(1f, 1f, 1f);
    }

    /** A box inside a cell for the lectern, its faces cropped from a tile at the box's true scale. */
    private void lectBox(int wx, int y, int wz, float ax, float ay, float az, float bx, float by, float bz, int[] sideT, int[] topT) {
        float x0 = wx + ax, x1 = wx + bx, y0 = y + ay, y1 = y + by, z0 = wz + az, z1 = wz + bz;
        float su = sideT[0] / 16f, sv = sideT[1] / 16f, tu = topT[0] / 16f, tv = topT[1] / 16f, k = 1f / 16f;
        col(1f, 1f, 1f);
        v(x0, y1, z0, tu + ax * k, tv + az * k); v(x0, y1, z1, tu + ax * k, tv + bz * k); v(x1, y1, z1, tu + bx * k, tv + bz * k); v(x1, y1, z0, tu + bx * k, tv + az * k);
        col(0.55f, 0.55f, 0.55f);
        v(x0, y0, z1, tu + ax * k, tv + bz * k); v(x0, y0, z0, tu + ax * k, tv + az * k); v(x1, y0, z0, tu + bx * k, tv + az * k); v(x1, y0, z1, tu + bx * k, tv + bz * k);
        col(0.84f, 0.82f, 0.80f);
        float vt = sv + (1 - by) * k, vb = sv + (1 - ay) * k;
        v(x0, y0, z1, su + ax * k, vb); v(x1, y0, z1, su + bx * k, vb); v(x1, y1, z1, su + bx * k, vt); v(x0, y1, z1, su + ax * k, vt);
        v(x1, y0, z0, su + ax * k, vb); v(x0, y0, z0, su + bx * k, vb); v(x0, y1, z0, su + bx * k, vt); v(x1, y1, z0, su + ax * k, vt);
        col(0.70f, 0.68f, 0.66f);
        v(x1, y0, z1, su + az * k, vb); v(x1, y0, z0, su + bz * k, vb); v(x1, y1, z0, su + bz * k, vt); v(x1, y1, z1, su + az * k, vt);
        v(x0, y0, z0, su + az * k, vb); v(x0, y0, z1, su + bz * k, vb); v(x0, y1, z1, su + bz * k, vt); v(x0, y1, z0, su + az * k, vt);
    }

    /** Six faces of a cell-local box, texture cropped to the box so posts and arms show the tile at its real scale. */
    /** Berry spots on a cake, in 16ths {x, z} (visual polish). */
    static final float[][] CAKE_BERRIES = {{4, 4}, {10, 4}, {7, 8}, {12, 11}, {3, 11}};

    /** A small cube tinted one colour, sampling a single texel at (tu, tv) (berries and other trims; visual polish). */
    private void tintCube(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b, float tu, float tv) {
        col(r, g, b);
        v(x0,y1,z0,tu,tv); v(x0,y1,z1,tu,tv); v(x1,y1,z1,tu,tv); v(x1,y1,z0,tu,tv);
        col(r * 0.8f, g * 0.8f, b * 0.8f);
        v(x0,y0,z1,tu,tv); v(x1,y0,z1,tu,tv); v(x1,y1,z1,tu,tv); v(x0,y1,z1,tu,tv);
        v(x1,y0,z0,tu,tv); v(x0,y0,z0,tu,tv); v(x0,y1,z0,tu,tv); v(x1,y1,z0,tu,tv);
        col(r * 0.68f, g * 0.68f, b * 0.68f);
        v(x1,y0,z1,tu,tv); v(x1,y0,z0,tu,tv); v(x1,y1,z0,tu,tv); v(x1,y1,z1,tu,tv);
        v(x0,y0,z0,tu,tv); v(x0,y0,z1,tu,tv); v(x0,y1,z1,tu,tv); v(x0,y1,z0,tu,tv);
    }

    private void emitBox(int wx, int y, int wz, float[] b, float tu, float tv) {
        float x0 = wx + b[0], y0 = y + b[1], z0 = wz + b[2], x1 = wx + b[3], y1 = y + b[4], z1 = wz + b[5];
        float t = 1f / 16f;
        float ua = tu + b[0] * t, ub = tu + b[3] * t, uc = tu + b[2] * t, ud = tu + b[5] * t;
        float va = tv + (1f - b[4]) * t, vb = tv + (1f - b[1]) * t, vc = tv + b[2] * t, vd = tv + b[5] * t;
        col(0.94f, 0.92f, 0.90f);
        v(x0,y1,z0,ua,vc); v(x0,y1,z1,ua,vd); v(x1,y1,z1,ub,vd); v(x1,y1,z0,ub,vc);
        col(0.62f, 0.60f, 0.58f);
        v(x0,y0,z1,ua,vd); v(x0,y0,z0,ua,vc); v(x1,y0,z0,ub,vc); v(x1,y0,z1,ub,vd);
        col(0.82f, 0.80f, 0.78f);
        v(x0,y0,z1,ua,vb); v(x1,y0,z1,ub,vb); v(x1,y1,z1,ub,va); v(x0,y1,z1,ua,va);
        v(x1,y0,z0,ua,vb); v(x0,y0,z0,ub,vb); v(x0,y1,z0,ub,va); v(x1,y1,z0,ua,va);
        col(0.70f, 0.68f, 0.66f);
        v(x1,y0,z1,uc,vb); v(x1,y0,z0,ud,vb); v(x1,y1,z0,ud,va); v(x1,y1,z1,uc,va);
        v(x0,y0,z0,uc,vb); v(x0,y0,z1,ud,vb); v(x0,y1,z1,ud,va); v(x0,y1,z0,uc,va);
    }

    /**
     * v0.1.155 a natural terrain slab: half a block of its material. The top takes the biome's grass colour for grass;
     * the sides show the upper half of the side tile, so a grass slab keeps its green fringe (or, with Better Grass, goes
     * green where grass lies below it). Sides against full blocks or other slabs, and the underside on solid ground, are
     * left out, the same as on a full block.
     */
    private void emitNaturalSlab(int lx, int y, int lz, int wx, int wz, int m) {
        byte mat = (byte) MarshintineNaturalSlabs.material(m);
        int[] top = tileUv(mat, 0), side = tileUv(mat, 1), bot = tileUv(mat, 2);
        int ci = lx * 16 + lz;
        float tr = 1f, tg = 1f, tb = 1f;
        if (mat == GRASS) { tr = grassR[ci]; tg = grassG[ci]; tb = grassB[ci]; }
        final float t = 0.9999f / 16f, h = MarshintineNaturalSlabs.HEIGHT, yt = y + h;
        float x0 = wx, x1 = wx + 1, z0 = wz, z1 = wz + 1;
        float u0 = top[0] / 16f, v0 = top[1] / 16f, u1 = u0 + t, v1 = v0 + t;
        col(clamp01(tr), clamp01(tg), clamp01(tb));
        v(x0,yt,z0,u0,v0); v(x0,yt,z1,u0,v1); v(x1,yt,z1,u1,v1); v(x1,yt,z0,u1,v0);
        if (!slabCovers(lx, y - 1, lz)) {
            float bu = bot[0] / 16f, bv = bot[1] / 16f;
            col(0.5f, 0.5f, 0.5f);
            v(x0,y,z1,bu,bv + t); v(x0,y,z0,bu,bv); v(x1,y,z0,bu + t,bv); v(x1,y,z1,bu + t,bv + t);
        }
        int[][] d = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int k = 0; k < 4; k++) {
            int nx = lx + d[k][0], nz = lz + d[k][1];
            if (slabCovers(nx, y, nz) || slabNeighbour(nx, y, nz)) continue;
            float shade = k < 2 ? 0.8f : 0.6f;
            boolean green = mat == GRASS && MarshintineBraes.betterGrass && (snap.getLocal(nx, y - 1, nz) == GRASS);
            int[] tl = green ? top : side;
            float su = tl[0] / 16f, sv = tl[1] / 16f, su1 = su + t, svh = sv + t * h;
            if (green) col(clamp01(tr * shade), clamp01(tg * shade), clamp01(tb * shade)); else col(shade, shade, shade);
            if (k == 0) { v(x0,y,z1,su,svh); v(x1,y,z1,su1,svh); v(x1,yt,z1,su1,sv); v(x0,yt,z1,su,sv); }
            else if (k == 1) { v(x1,y,z0,su,svh); v(x0,y,z0,su1,svh); v(x0,yt,z0,su1,sv); v(x1,yt,z0,su,sv); }
            else if (k == 2) { v(x1,y,z1,su,svh); v(x1,y,z0,su1,svh); v(x1,yt,z0,su1,sv); v(x1,yt,z1,su,sv); }
            else { v(x0,y,z0,su,svh); v(x0,y,z1,su1,svh); v(x0,yt,z1,su1,sv); v(x0,yt,z0,su,sv); }
        }
    }

    static final MarshintineMasonry.Carve MISSING_CARVE = MarshintineMasonry.full(3, 0, 8);
    /**
     * v0.1.160 a carved block: its faces merged into rectangles (MarshintineMasonry.faces), each showing its own piece
     * of the material's picture, so the grain of the stone runs on across cuts. Faces on the block's own sides are left
     * out against a whole block, the same as on a full block.
     */
    private void emitCarved(int lx, int y, int lz, int wx, int wz) {
        MarshintineMasonry.Carve c = MarshintineMasonry.get(wx, y, wz);
        if (c == null) c = MISSING_CARVE;   // its record not here yet (a co-op guest): a plain block until it comes
        int[] f = MarshintineMasonry.faces(c);
        int[][] tiles = new int[6][];
        boolean[] hidden = new boolean[6];
        for (int d = 0; d < 6; d++) {
            tiles[d] = MarshintineMasonry.faceTile(c.mat, c.matMeta, d);
            hidden[d] = slabCovers(lx + (d == 4 ? 1 : d == 5 ? -1 : 0), y + (d == 0 ? 1 : d == 1 ? -1 : 0), lz + (d == 2 ? 1 : d == 3 ? -1 : 0));
        }
        float inv = 1f / c.res, t = 0.9999f / 16f;
        /* v0.1.163 light per face: each face takes the light of the cell it looks towards (a carved roof's underside is as
           dim as the room below it); corners get soft shade */
        float cellSky = specialSkyLight(lx, y, lz), cellBlk = sampleLightAtLocal(lx, y, lz);
        int lastLit = -2;
        for (int i = 0; i + 6 < f.length; i += 7) {
            int dir = f[i], layer = f[i + 1];
            if (f[i + 6] == 1 && hidden[dir]) continue;
            /* a face's light comes from the side it looks to (a top slab's underside from the room below, a stair's tread
               from above); a face deep inside that looks at a solid neighbour (a rune's wall) keeps the carving's own */
            boolean edge = dir == 0 || dir == 2 || dir == 4 ? layer == c.res - 1 : layer == 0;
            int nx = lx + (dir == 4 ? 1 : dir == 5 ? -1 : 0), ny = y + (dir == 0 ? 1 : dir == 1 ? -1 : 0), nz = lz + (dir == 2 ? 1 : dir == 3 ? -1 : 0);
            int lit = edge || !occludesLocal(nx, ny, nz) ? dir : -1;
            if (lit != lastLit) {
                if (lit >= 0) lightCell(opaque, nx, ny, nz, LEVEL_CURVE[Math.max(0, Math.min(15, skyLevel(nx, ny, nz)))], sampleLightAtLocal(nx, ny, nz));
                else lightCell(opaque, lx, y, lz, cellSky, cellBlk);
                lastLit = lit;
                if (seeThrough) translucent.light(opaque.lSky, opaque.lBlk, opaque.lR, opaque.lG, opaque.lB);   /* v0.1.172 a shape of see-through glass */
            }
            int a0 = f[i + 2], b0 = f[i + 3], a1 = f[i + 4], b1 = f[i + 5];
            float A0 = a0 * inv, B0 = b0 * inv, A1 = a1 * inv, B1 = b1 * inv;
            float tu = tiles[dir][0] / 16f, tv = tiles[dir][1] / 16f;
            float shade = (dir == 0 ? 1f : dir == 1 ? 0.5f : dir <= 3 ? 0.8f : 0.6f) * (f[i + 6] == 2 ? 0.56f : 1f);   /* the floor of a rune lies in shade */
            int front = dir == 0 || dir == 2 || dir == 4 ? layer + 1 : layer - 1;
            float k00 = shade * carveAo(c, lx, y, lz, dir, front, a0, b0, a0, b0), k01 = shade * carveAo(c, lx, y, lz, dir, front, a0, b1, a0, b1 - 1),
                  k10 = shade * carveAo(c, lx, y, lz, dir, front, a1, b0, a1 - 1, b0), k11 = shade * carveAo(c, lx, y, lz, dir, front, a1, b1, a1 - 1, b1 - 1);
            switch (dir) {
                case 0 -> { float yy = y + (layer + 1) * inv, x0 = wx + A0, x1 = wx + A1, z0 = wz + B0, z1 = wz + B1;
                    col(k00, k00, k00); v(x0, yy, z0, tu + A0 * t, tv + B0 * t); col(k01, k01, k01); v(x0, yy, z1, tu + A0 * t, tv + B1 * t); col(k11, k11, k11); v(x1, yy, z1, tu + A1 * t, tv + B1 * t); col(k10, k10, k10); v(x1, yy, z0, tu + A1 * t, tv + B0 * t); }
                case 1 -> { float yy = y + layer * inv, x0 = wx + A0, x1 = wx + A1, z0 = wz + B0, z1 = wz + B1;
                    col(k01, k01, k01); v(x0, yy, z1, tu + A0 * t, tv + B1 * t); col(k00, k00, k00); v(x0, yy, z0, tu + A0 * t, tv + B0 * t); col(k10, k10, k10); v(x1, yy, z0, tu + A1 * t, tv + B0 * t); col(k11, k11, k11); v(x1, yy, z1, tu + A1 * t, tv + B1 * t); }
                case 2 -> { float zz = wz + (layer + 1) * inv, x0 = wx + A0, x1 = wx + A1, y0 = y + B0, y1 = y + B1;
                    col(k00, k00, k00); v(x0, y0, zz, tu + A0 * t, tv + (1 - B0) * t); col(k10, k10, k10); v(x1, y0, zz, tu + A1 * t, tv + (1 - B0) * t); col(k11, k11, k11); v(x1, y1, zz, tu + A1 * t, tv + (1 - B1) * t); col(k01, k01, k01); v(x0, y1, zz, tu + A0 * t, tv + (1 - B1) * t); }
                case 3 -> { float zz = wz + layer * inv, x0 = wx + A0, x1 = wx + A1, y0 = y + B0, y1 = y + B1;
                    col(k10, k10, k10); v(x1, y0, zz, tu + (1 - A1) * t, tv + (1 - B0) * t); col(k00, k00, k00); v(x0, y0, zz, tu + (1 - A0) * t, tv + (1 - B0) * t); col(k01, k01, k01); v(x0, y1, zz, tu + (1 - A0) * t, tv + (1 - B1) * t); col(k11, k11, k11); v(x1, y1, zz, tu + (1 - A1) * t, tv + (1 - B1) * t); }
                case 4 -> { float xx = wx + (layer + 1) * inv, z0 = wz + A0, z1 = wz + A1, y0 = y + B0, y1 = y + B1;
                    col(k10, k10, k10); v(xx, y0, z1, tu + (1 - A1) * t, tv + (1 - B0) * t); col(k00, k00, k00); v(xx, y0, z0, tu + (1 - A0) * t, tv + (1 - B0) * t); col(k01, k01, k01); v(xx, y1, z0, tu + (1 - A0) * t, tv + (1 - B1) * t); col(k11, k11, k11); v(xx, y1, z1, tu + (1 - A1) * t, tv + (1 - B1) * t); }
                default -> { float xx = wx + layer * inv, z0 = wz + A0, z1 = wz + A1, y0 = y + B0, y1 = y + B1;
                    col(k00, k00, k00); v(xx, y0, z0, tu + A0 * t, tv + (1 - B0) * t); col(k10, k10, k10); v(xx, y0, z1, tu + A1 * t, tv + (1 - B0) * t); col(k11, k11, k11); v(xx, y1, z1, tu + A1 * t, tv + (1 - B1) * t); col(k01, k01, k01); v(xx, y1, z0, tu + A0 * t, tv + (1 - B1) * t); }
            }
        }
    }

    /**
     * v0.1.160 the benches. The Mason's: a slab of smooth stone on stone legs, a round whetstone in its frame, a chisel
     * and a mallet laid on the top. The Joiner's: an oak bench with a vice, a bow saw on the top and a curl of shavings.
     */
    private void emitBench(int wx, int y, int wz, boolean joiner, int f) {
        int[] pl = tileUv(PLANKS, 0), st = tileUv((byte) 25, 0), sl = tileUv((byte) 3, 0), lg = tileUv(LOG, 1);
        float pu = pl[0] * T16, pv = pl[1] * T16, su = st[0] * T16, sv = st[1] * T16, lu = sl[0] * T16, lv = sl[1] * T16, gu = lg[0] * T16, gv = lg[1] * T16;
        if (!joiner) {
            for (float[] p : new float[][]{{1, 0, 1, 4, 11, 4}, {12, 0, 1, 15, 11, 4}, {1, 0, 12, 4, 11, 15}, {12, 0, 12, 15, 11, 15}})   // stone legs
                emitBoxTint(wx, y, wz, turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]), lu, lv, 0.78f, 0.80f, 0.84f);
            emitBoxTint(wx, y, wz, turn16(f, 2, 4, 2, 14, 5, 14), lu, lv, 0.70f, 0.72f, 0.76f);           // a low shelf
            emitBoxTint(wx, y, wz, turn16(f, 0, 11, 0, 16, 14, 16), su, sv, 1.00f, 1.00f, 1.00f);         // the smooth stone top
            emitBoxTint(wx, y, wz, turn16(f, 10, 14, 6, 11, 19, 7), pu, pv, 0.70f, 0.54f, 0.36f);         // the whetstone's frame
            emitBoxTint(wx, y, wz, turn16(f, 10, 14, 13, 11, 19, 14), pu, pv, 0.70f, 0.54f, 0.36f);
            emitBoxTint(wx, y, wz, turn16(f, 9, 14.5f, 7.5f, 12, 18.5f, 12.5f), lu, lv, 0.92f, 0.90f, 0.84f);   // the round stone
            emitBoxTint(wx, y, wz, turn16(f, 10.4f, 18.5f, 6.8f, 10.6f, 18.7f, 13.2f), pu, pv, 0.60f, 0.46f, 0.30f);   // its axle
            emitBoxTint(wx, y, wz, turn16(f, 2, 14, 3, 7, 14.6f, 4), pu, pv, 0.82f, 0.62f, 0.40f);       // a chisel: grip
            emitBoxTint(wx, y, wz, turn16(f, 7, 14, 3.2f, 9, 14.4f, 3.8f), su, sv, 0.62f, 0.66f, 0.72f); // its blade
            emitBoxTint(wx, y, wz, turn16(f, 3, 14, 9, 4, 14.8f, 14), pu, pv, 0.74f, 0.56f, 0.36f);      // a mallet: handle
            emitBoxTint(wx, y, wz, turn16(f, 2, 14, 7, 5.5f, 16.5f, 9.5f), pu, pv, 0.86f, 0.68f, 0.46f); // its head
        } else {
            for (float[] p : new float[][]{{1, 0, 2, 3, 11, 4}, {13, 0, 2, 15, 11, 4}, {1, 0, 12, 3, 11, 14}, {13, 0, 12, 15, 11, 14}})   // oak legs
                emitBoxTint(wx, y, wz, turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]), gu, gv, 0.92f, 0.86f, 0.80f);
            emitBoxTint(wx, y, wz, turn16(f, 2, 3, 3, 14, 4.5f, 13), pu, pv, 0.76f, 0.62f, 0.46f);       // the stretcher
            emitBoxTint(wx, y, wz, turn16(f, 0, 11, 1, 16, 14, 15), pu, pv, 0.96f, 0.82f, 0.64f);        // the thick oak top
            emitBoxTint(wx, y, wz, turn16(f, 12, 8, 0, 16, 14, 1.5f), pu, pv, 0.70f, 0.56f, 0.40f);      // the vice's jaw
            emitBoxTint(wx, y, wz, turn16(f, 13.5f, 10, -1.5f, 14.5f, 11, 0), su, sv, 0.50f, 0.52f, 0.56f);   // its screw handle
            emitBoxTint(wx, y, wz, turn16(f, 2, 14, 6, 11, 14.3f, 8), su, sv, 0.80f, 0.84f, 0.90f);      // a bow saw: blade
            emitBoxTint(wx, y, wz, turn16(f, 2, 14, 8, 3, 17, 9), pu, pv, 0.62f, 0.46f, 0.28f);          // its frame
            emitBoxTint(wx, y, wz, turn16(f, 10, 14, 8, 11, 17, 9), pu, pv, 0.62f, 0.46f, 0.28f);
            emitBoxTint(wx, y, wz, turn16(f, 2, 17, 8, 11, 17.6f, 9), pu, pv, 0.62f, 0.46f, 0.28f);
            emitBoxTint(wx, y, wz, turn16(f, 5, 14, 11, 8, 14.8f, 13), pu, pv, 1.00f, 0.92f, 0.74f);     // a curl of shavings
        }
    }

    /** A full, opaque block in that cell (it hides the slab face against it). */
    private boolean slabCovers(int lx, int y, int lz) { byte n = snap.getLocal(lx, y, lz); return OCCLUDER[n & 0xFF] && !WATERLOGGED[n & 0xFF]; }
    /** Another natural slab beside it: the two meet flush. */
    private boolean slabNeighbour(int lx, int y, int lz) { return (snap.getLocal(lx, y, lz) & 0xFF) == MarshintineNaturalSlabs.HOST && MarshintineNaturalSlabs.isMeta(snap.metaLocal(lx, y, lz)); }

    /** v0.1.164: a span (in blocks) moved or squeezed to lie within one tile, 0..1. */
    static float[] inTile(float a, float b) {
        if (a >= 0f && b <= 1f) return new float[]{a, b};
        float off = (float) Math.floor(a);
        if (b - off <= 1f) return new float[]{a - off, b - off};
        if (b - a <= 1f) return new float[]{1f - (b - a), 1f};
        return new float[]{0f, 1f};
    }

    /** v0.1.153: emitBox in a tint (cloth, threads), with the same face shading. */
    private void emitBoxTint(int wx, int y, int wz, float[] b, float tu, float tv, float r, float g, float bl) {
        float x0 = wx + b[0], y0 = y + b[1], z0 = wz + b[2], x1 = wx + b[3], y1 = y + b[4], z1 = wz + b[5];
        float t = 1f / 16f;
        /* v0.1.164: a part that pokes out of its block (a chimney, a whetstone) takes its texture from inside the tile,
           never from the next tile along the atlas (which showed as a scramble of other pictures) */
        float[] ux = inTile(b[0], b[3]), uy = inTile(b[1], b[4]), uz = inTile(b[2], b[5]);
        float ua = tu + ux[0] * t, ub = tu + ux[1] * t, uc = tu + uz[0] * t, ud = tu + uz[1] * t;
        float va = tv + (1f - uy[1]) * t, vb = tv + (1f - uy[0]) * t, vc = tv + uz[0] * t, vd = tv + uz[1] * t;
        col(0.94f * r, 0.92f * g, 0.90f * bl);
        v(x0,y1,z0,ua,vc); v(x0,y1,z1,ua,vd); v(x1,y1,z1,ub,vd); v(x1,y1,z0,ub,vc);
        col(0.62f * r, 0.60f * g, 0.58f * bl);
        v(x0,y0,z1,ua,vd); v(x0,y0,z0,ua,vc); v(x1,y0,z0,ub,vc); v(x1,y0,z1,ub,vd);
        col(0.82f * r, 0.80f * g, 0.78f * bl);
        v(x0,y0,z1,ua,vb); v(x1,y0,z1,ub,vb); v(x1,y1,z1,ub,va); v(x0,y1,z1,ua,va);
        v(x1,y0,z0,ua,vb); v(x0,y0,z0,ub,vb); v(x0,y1,z0,ub,va); v(x1,y1,z0,ua,va);
        col(0.70f * r, 0.68f * g, 0.66f * bl);
        v(x1,y0,z1,uc,vb); v(x1,y0,z0,ud,vb); v(x1,y1,z0,ud,va); v(x1,y1,z1,uc,va);
        v(x0,y0,z0,uc,vb); v(x0,y0,z1,ud,vb); v(x0,y1,z1,ud,va); v(x0,y1,z0,uc,va);
    }

    /** v0.1.166: two iron hoops round a barrel (the barrel itself is drawn as its cube), standing just proud of the staves. */
    private void emitBarrelHoops(int wx, int y, int wz) {
        int[] ir = tileUv((byte) 25, 0); float iu = ir[0] * T16, iv = ir[1] * T16;
        float e = 0.3f;
        for (float[] band : new float[][]{{2.5f, 4.2f}, {11.8f, 13.5f}}) {
            float y0 = band[0], y1 = band[1];
            emitBoxTint(wx, y, wz, new float[]{-e / 16f, y0 / 16f, -e / 16f, (16 + e) / 16f, y1 / 16f, 0.02f / 16f}, iu, iv, 0.40f, 0.40f, 0.44f);
            emitBoxTint(wx, y, wz, new float[]{-e / 16f, y0 / 16f, 15.98f / 16f, (16 + e) / 16f, y1 / 16f, (16 + e) / 16f}, iu, iv, 0.40f, 0.40f, 0.44f);
            emitBoxTint(wx, y, wz, new float[]{-e / 16f, y0 / 16f, 0.02f / 16f, 0.02f / 16f, y1 / 16f, 15.98f / 16f}, iu, iv, 0.40f, 0.40f, 0.44f);
            emitBoxTint(wx, y, wz, new float[]{15.98f / 16f, y0 / 16f, 0.02f / 16f, (16 + e) / 16f, y1 / 16f, 15.98f / 16f}, iu, iv, 0.40f, 0.40f, 0.44f);
        }
    }

    /** v0.1.165: emitBoxTint with one tile on the top and bottom and another round the sides (a chest: lid boards over oak sides). */
    private void emitBoxTint2(int wx, int y, int wz, float[] b, float tu, float tv, float su, float sv, float r, float g, float bl) {
        float x0 = wx + b[0], y0 = y + b[1], z0 = wz + b[2], x1 = wx + b[3], y1 = y + b[4], z1 = wz + b[5];
        float t = 1f / 16f;
        float[] ux = inTile(b[0], b[3]), uy = inTile(b[1], b[4]), uz = inTile(b[2], b[5]);
        float ua = tu + ux[0] * t, ub = tu + ux[1] * t, vc = tv + uz[0] * t, vd = tv + uz[1] * t;
        float sa = su + ux[0] * t, sb = su + ux[1] * t, sc = su + uz[0] * t, sd = su + uz[1] * t;
        float va = sv + (1f - uy[1]) * t, vb = sv + (1f - uy[0]) * t;
        col(0.94f * r, 0.92f * g, 0.90f * bl);
        v(x0,y1,z0,ua,vc); v(x0,y1,z1,ua,vd); v(x1,y1,z1,ub,vd); v(x1,y1,z0,ub,vc);
        col(0.62f * r, 0.60f * g, 0.58f * bl);
        v(x0,y0,z1,ua,vd); v(x0,y0,z0,ua,vc); v(x1,y0,z0,ub,vc); v(x1,y0,z1,ub,vd);
        col(0.82f * r, 0.80f * g, 0.78f * bl);
        v(x0,y0,z1,sa,vb); v(x1,y0,z1,sb,vb); v(x1,y1,z1,sb,va); v(x0,y1,z1,sa,va);
        v(x1,y0,z0,sa,vb); v(x0,y0,z0,sb,vb); v(x0,y1,z0,sb,va); v(x1,y1,z0,sa,va);
        col(0.70f * r, 0.68f * g, 0.66f * bl);
        v(x1,y0,z1,sc,vb); v(x1,y0,z0,sd,vb); v(x1,y1,z0,sd,va); v(x1,y1,z1,sc,va);
        v(x0,y0,z0,sc,vb); v(x0,y0,z1,sd,vb); v(x0,y1,z1,sd,va); v(x0,y1,z0,sc,va);
    }

    /**
     * v0.1.165 a chest in the round. Plain oak boards (so a double chest's grain runs on as one chest), a hollow body
     * whose inside lies in shade, darker oak edging at the corners and round the rim, an inset lid (left out while it is
     * raised, then drawn each frame on its hinge) and an iron latch. A joined pair has no wall, edging or corner where
     * its halves meet: one long body, one long lid, the latch on the seam.
     */
    private void emitChest(int wx, int y, int wz, int meta) {
        int f = (MarshintineChests.facing(meta) - 2) & 3;
        int[] pl = tileUv(PLANKS, 0), ir = tileUv((byte) 25, 0);
        float pu = pl[0] * T16, pv = pl[1] * T16, iu = ir[0] * T16, iv = ir[1] * T16;
        for (float[] p : MarshintineChests.bodyParts(meta))
            emitBoxTint(wx, y, wz, turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]), p[9] > 0 ? iu : pu, p[9] > 0 ? iv : pv, p[6], p[7], p[8]);
        if (!MarshintineChests.lidUp(wx, y, wz)) {
            for (float[] p : MarshintineChests.lidParts(meta))
                emitBoxTint(wx, y, wz, turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]), p[9] > 0 ? iu : pu, p[9] > 0 ? iv : pv, p[6], p[7], p[8]);
        }
    }

    /** v0.1.153: a box (in 16ths) turned to one of four facings about the block's middle. */
    static float[] turn16(int f, float x0, float y0, float z0, float x1, float y1, float z1) {
        float a = x0 / 16f, b = z0 / 16f, c = x1 / 16f, d = z1 / 16f;
        float nx0, nz0, nx1, nz1;
        switch (f & 3) {
            case 1 -> { nx0 = 1 - d; nx1 = 1 - b; nz0 = a; nz1 = c; }
            case 2 -> { nx0 = 1 - c; nx1 = 1 - a; nz0 = 1 - d; nz1 = 1 - b; }
            case 3 -> { nx0 = b; nx1 = d; nz0 = 1 - c; nz1 = 1 - a; }
            default -> { nx0 = a; nx1 = c; nz0 = b; nz1 = d; }
        }
        return new float[]{nx0, y0 / 16f, nz0, nx1, y1 / 16f, nz1};
    }

    /**
     * v0.1.164 the Rose Kiln as a kiln: a stone body on a plinth under a capstone, an arched mouth sunk into its front
     * and a chimney at the back. Unlit its mouth is a cold dark hollow; lit, its embers glow and a fire stands in it.
     */
    private void emitKiln(int wx, int y, int wz, int meta) {
        int f = (MarshintineKilns.facing(meta) - 2) & 3;   // the model's mouth is on its south side
        boolean lit = MarshintineKilns.lit(meta);
        int[] sd = tileUv((byte) 195, 1), tp = tileUv(ROSE_KILN, 0), rs = tileUv(ROSE_KILN, 1);   /* highland brick, the kiln's capstone, its rose-glazed face for the hearth */
        float su = sd[0] * T16, sv = sd[1] * T16, tu = tp[0] * T16, tv = tp[1] * T16, ru = rs[0] * T16, rv = rs[1] * T16;
        emitBoxTint(wx, y, wz, turn16(f, 0, 0, 0, 16, 3, 16), ru, rv, 0.80f, 0.78f, 0.78f);       // the plinth, rose-glazed
        emitBoxTint(wx, y, wz, turn16(f, 1, 3, 1, 15, 11, 9), su, sv, 1f, 1f, 1f);                // the body behind the mouth
        emitBoxTint(wx, y, wz, turn16(f, 1, 3, 9, 5, 11, 15), su, sv, 1f, 1f, 1f);                // either side of it
        emitBoxTint(wx, y, wz, turn16(f, 11, 3, 9, 15, 11, 15), su, sv, 1f, 1f, 1f);
        emitBoxTint(wx, y, wz, turn16(f, 5, 3, 9, 11, 4, 15), ru, rv, 0.86f, 0.84f, 0.84f);      // the hearth sill, rose-glazed
        emitBoxTint(wx, y, wz, turn16(f, 5, 10, 9, 11, 11, 15), su, sv, 1f, 1f, 1f);              // the lintel
        emitBoxTint(wx, y, wz, turn16(f, 4, 9.6f, 15, 12, 10.6f, 15.6f), tu, tv, 0.92f, 0.90f, 0.88f);   // the arch's keystone course
        emitBoxTint(wx, y, wz, turn16(f, 0, 11, 0, 16, 13, 16), tu, tv, 1f, 1f, 1f);              // the capstone
        emitBoxTint(wx, y, wz, turn16(f, 5.5f, 13, 2.5f, 10.5f, 15, 7.5f), su, sv, 0.90f, 0.88f, 0.88f);      // the chimney
        emitBoxTint(wx, y, wz, turn16(f, 5, 15, 2, 11, 16, 8), tu, tv, 0.86f, 0.84f, 0.82f);   // its cap
        if (lit) {
            emitBoxTint(wx, y, wz, turn16(f, 5.2f, 4, 8.9f, 10.8f, 10, 9.1f), su, sv, 1.00f, 0.62f, 0.26f);   // the back of the mouth, fire-lit
            emitBoxTint(wx, y, wz, turn16(f, 5.6f, 4, 9.2f, 10.4f, 5.6f, 12.5f), su, sv, 1.00f, 0.52f, 0.14f);   // a bed of embers
            emitBoxTint(wx, y, wz, turn16(f, 6.6f, 5.6f, 10.2f, 9.4f, 8.8f, 11.2f), su, sv, 1.00f, 0.80f, 0.36f);   // the flame
            emitBoxTint(wx, y, wz, turn16(f, 7.4f, 8.8f, 10.5f, 8.6f, 9.8f, 10.9f), su, sv, 1.00f, 0.92f, 0.62f);   // its tip
        } else {
            emitBoxTint(wx, y, wz, turn16(f, 5.2f, 4, 8.9f, 10.8f, 10, 9.1f), su, sv, 0.16f, 0.14f, 0.14f);   // a cold dark hollow
            emitBoxTint(wx, y, wz, turn16(f, 5.6f, 4, 9.2f, 10.4f, 4.8f, 12.5f), su, sv, 0.22f, 0.20f, 0.19f);   // old ash
        }
    }

    /**
     * v0.1.177 the workshops in the round. The Smokehouse: a tarred timber shed on a fieldstone footing, corner posts,
     * a pitched slatted roof with a smoke vent along its ridge and a hatch on its front. The Bloomery: a squat clay shaft
     * tapering up from a ring of fieldstones, a rim round its throat, a clay tuyere pipe and a tapping arch at the front;
     * while it burns the throat, the pipe and the arch glow.
     */
    /** v0.1.180: a pot, jug, urn or flower pot; the belly takes the whole tile round each side (so a carving shows whole). */
    private void emitPottery(int wx, int y, int wz, int flat, int meta) {
        int f = (MarshintineSmokeworks.facing(meta) - 2) & 3;
        int[] body = MarshintineAtlasExt.tile(MarshintinePottery.bodyTile(flat)), plain = MarshintineAtlasExt.tile(MarshintinePottery.plainTile(flat)), soil = MarshintineAtlasExt.tile(MarshintinePottery.T_SOIL);
        for (float[] p : MarshintinePottery.model(MarshintinePottery.shape(flat))) {
            float[] bx = turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]);
            int part = (int) p[6];
            if (part == 0) emitBoxWrap(wx, y, wz, bx, plain[0] * T16, plain[1] * T16, body[0] * T16, body[1] * T16, 1f, 1f, 1f);
            else if (part == 1) emitBoxTint(wx, y, wz, bx, plain[0] * T16, plain[1] * T16, 1f, 1f, 1f);
            else if (part == 2) emitBoxTint(wx, y, wz, bx, plain[0] * T16, plain[1] * T16, 0.42f, 0.38f, 0.36f);
            else emitBoxTint(wx, y, wz, bx, soil[0] * T16, soil[1] * T16, 1f, 1f, 1f);
        }
        if ((meta & MarshintinePottery.PLANTED) != 0) {
            int plant = MarshintinePottery.plantAt(wx, y, wz);
            int[] pt = plant == 0 ? null : MarshintinePottery.plantTile(plant);
            if (pt != null) { col(1f, 1f, 1f); crossSprite(wx + 0.5f, y + MarshintinePottery.SOIL_Y, wz + 0.5f, 0.30f, 0.70f, pt[0], pt[1]); }
        }
    }

    /** v0.1.181: a model given as parts (box in sixteenths, tile, tint, wrap), turned to its facing. */
    private void emitParts(int wx, int y, int wz, int flat, int meta) {
        int f = (MarshintineSmokeworks.facing(meta) - 2) & 3;
        float drop = (flat == MarshintineLarder.POT || flat == MarshintineCozy.KETTLE) && snap.getLocal(wx - snap.baseWx, y - 1, wz - snap.baseWz) == CAMPFIRE ? MarshintineLarder.ON_FIRE_DROP : 0f;   /* v0.1.186 a pot set on a campfire sits down on its logs */
        for (float[] p : flat == MarshintineDrying.RACK ? MarshintineDrying.parts(wx, y, wz) : MarshintineLarder.isModel(flat) ? MarshintineLarder.parts(flat, meta, MarshintineStorage.chestKey(wx, y, wz)) : MarshintineBottles.parts(flat, meta, wx, y, wz)) {
            float[] bx = turn16(f, p[0], p[1] - drop, p[2], p[3], p[4] - drop, p[5]);
            int[] t = MarshintineAtlasExt.tile((int) p[6]);
            if (p[10] > 0) emitBoxWrap(wx, y, wz, bx, t[0] * T16, t[1] * T16, t[0] * T16, t[1] * T16, p[7], p[8], p[9]);
            else emitBoxTint(wx, y, wz, bx, t[0] * T16, t[1] * T16, p[7], p[8], p[9]);
        }
    }

    /** v0.1.180: emitBoxTint2 with the side tile stretched whole over each side, however small the box. */
    private void emitBoxWrap(int wx, int y, int wz, float[] b, float tu, float tv, float su, float sv, float r, float g, float bl) {
        float x0 = wx + b[0], y0 = y + b[1], z0 = wz + b[2], x1 = wx + b[3], y1 = y + b[4], z1 = wz + b[5];
        float t = 1f / 16f;
        float[] ux = inTile(b[0], b[3]), uz = inTile(b[2], b[5]);
        float ua = tu + ux[0] * t, ub = tu + ux[1] * t, vc = tv + uz[0] * t, vd = tv + uz[1] * t;
        float sa = su, sb = su + t, va = sv + 0.002f * t, vb = sv + 0.998f * t;
        col(0.94f * r, 0.92f * g, 0.90f * bl);
        v(x0,y1,z0,ua,vc); v(x0,y1,z1,ua,vd); v(x1,y1,z1,ub,vd); v(x1,y1,z0,ub,vc);
        col(0.62f * r, 0.60f * g, 0.58f * bl);
        v(x0,y0,z1,ua,vd); v(x0,y0,z0,ua,vc); v(x1,y0,z0,ub,vc); v(x1,y0,z1,ub,vd);
        col(0.82f * r, 0.80f * g, 0.78f * bl);
        v(x0,y0,z1,sa,vb); v(x1,y0,z1,sb,vb); v(x1,y1,z1,sb,va); v(x0,y1,z1,sa,va);
        v(x1,y0,z0,sa,vb); v(x0,y0,z0,sb,vb); v(x0,y1,z0,sb,va); v(x1,y1,z0,sa,va);
        col(0.70f * r, 0.68f * g, 0.66f * bl);
        v(x1,y0,z1,sa,vb); v(x1,y0,z0,sb,vb); v(x1,y1,z0,sb,va); v(x1,y1,z1,sa,va);
        v(x0,y0,z0,sa,vb); v(x0,y0,z1,sb,vb); v(x0,y1,z1,sb,va); v(x0,y1,z0,sa,va);
    }

    private void emitWorkshop(int wx, int y, int wz, int flat, int meta) {
        int f = (MarshintineSmokeworks.facing(meta) - 2) & 3;   // the model's front is its south side
        boolean lit = MarshintineSmokeworks.lit(meta);
        int[] stone = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_BLOOM_BOTTOM);
        float su = stone[0] * T16, sv = stone[1] * T16;
        if (flat == MarshintineSmokeworks.SMOKEHOUSE) {
            int[] wall = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_SMOKE_SIDE), roof = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_SMOKE_TOP), bd = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_SMOKE_BOTTOM);
            float wu = wall[0] * T16, wv = wall[1] * T16, ru = roof[0] * T16, rv = roof[1] * T16, bu = bd[0] * T16, bv = bd[1] * T16;
            emitBoxTint(wx, y, wz, turn16(f, 0, 0, 0, 16, 2, 16), su, sv, 0.78f, 0.76f, 0.74f);          // the fieldstone footing
            emitBoxTint(wx, y, wz, turn16(f, 1.5f, 2, 1.5f, 14.5f, 12, 14.5f), wu, wv, 1f, 1f, 1f);         // the tarred board walls
            for (float[] c : new float[][]{{0.5f, 0.5f}, {13.5f, 0.5f}, {0.5f, 13.5f}, {13.5f, 13.5f}})
                emitBoxTint(wx, y, wz, turn16(f, c[0], 2, c[1], c[0] + 2, 12.5f, c[1] + 2), bu, bv, 0.78f, 0.74f, 0.70f);   // corner posts
            emitBoxTint(wx, y, wz, turn16(f, 0, 12, 0, 16, 13.2f, 16), ru, rv, 0.92f, 0.90f, 0.88f);       // the eaves, overhanging the walls
            emitBoxTint(wx, y, wz, turn16(f, 1.5f, 13.2f, 0, 14.5f, 14.4f, 16), ru, rv, 0.96f, 0.94f, 0.92f);   // the pitch, stepping in
            emitBoxTint(wx, y, wz, turn16(f, 3.5f, 14.4f, 0, 12.5f, 15.4f, 16), ru, rv, 1f, 1f, 1f);
            emitBoxTint(wx, y, wz, turn16(f, 5.5f, 15.4f, 0, 6.8f, 16.4f, 16), bu, bv, 0.80f, 0.76f, 0.72f);   // the vent's two capping boards
            emitBoxTint(wx, y, wz, turn16(f, 9.2f, 15.4f, 0, 10.5f, 16.4f, 16), bu, bv, 0.80f, 0.76f, 0.72f);
            emitBoxTint(wx, y, wz, turn16(f, 6.8f, 15.0f, 0.5f, 9.2f, 15.6f, 15.5f), bu, bv, lit ? 0.55f : 0.20f, lit ? 0.30f : 0.17f, lit ? 0.14f : 0.15f);   // the dark vent between them
            emitBoxTint(wx, y, wz, turn16(f, 5, 3.5f, 14.5f, 11, 10.5f, 15.4f), bd[0] * T16, bd[1] * T16, 0.90f, 0.82f, 0.74f);   // the hatch
            emitBoxTint(wx, y, wz, turn16(f, 5, 5, 15.4f, 8.5f, 5.8f, 15.7f), su, sv, 0.45f, 0.45f, 0.48f);   // its iron straps
            emitBoxTint(wx, y, wz, turn16(f, 5, 8.6f, 15.4f, 8.5f, 9.4f, 15.7f), su, sv, 0.45f, 0.45f, 0.48f);
            emitBoxTint(wx, y, wz, turn16(f, 9.4f, 6.4f, 15.4f, 10.2f, 7.6f, 15.8f), su, sv, 0.62f, 0.60f, 0.56f);   // the latch ring
        } else {
            int[] clay = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_BLOOM_SIDE), top = MarshintineAtlasExt.tile(MarshintineSmokeworks.T_BLOOM_TOP);
            float cu = clay[0] * T16, cv = clay[1] * T16, tu = top[0] * T16, tv = top[1] * T16;
            emitBoxTint(wx, y, wz, turn16(f, 0.5f, 0, 0.5f, 15.5f, 3, 15.5f), su, sv, 0.78f, 0.76f, 0.74f);   // the ring of fieldstones
            emitBoxTint(wx, y, wz, turn16(f, 1.5f, 3, 1.5f, 14.5f, 7, 14.5f), cu, cv, 1f, 1f, 1f);           // the clay shaft, tapering
            emitBoxTint(wx, y, wz, turn16(f, 2.5f, 7, 2.5f, 13.5f, 11, 13.5f), cu, cv, 0.97f, 0.96f, 0.95f);
            emitBoxTint(wx, y, wz, turn16(f, 3.5f, 11, 3.5f, 12.5f, 14, 12.5f), cu, cv, 0.93f, 0.90f, 0.88f);
            emitBoxTint(wx, y, wz, turn16(f, 3, 14, 3, 13, 15.2f, 13), cu, cv, 1.06f, 1.02f, 0.98f);          // the rim
            if (lit) emitBoxTint(wx, y, wz, turn16(f, 4.5f, 15.0f, 4.5f, 11.5f, 15.25f, 11.5f), tu, tv, 1.1f, 1.0f, 0.9f);   // the throat, fire within
            else emitBoxTint(wx, y, wz, turn16(f, 4.5f, 15.0f, 4.5f, 11.5f, 15.25f, 11.5f), tu, tv, 0.30f, 0.26f, 0.24f);   // charcoal gone cold
            emitBoxTint(wx, y, wz, turn16(f, 6.8f, 4.6f, 13.5f, 9.2f, 6.8f, 16), cu, cv, 1.08f, 1.02f, 0.96f);   // the tuyere pipe
            emitBoxTint(wx, y, wz, turn16(f, 7.4f, 5.2f, 15.95f, 8.6f, 6.2f, 16.05f), cu, cv, lit ? 1.6f : 0.18f, lit ? 0.85f : 0.14f, lit ? 0.30f : 0.12f);   // its mouth
            emitBoxTint(wx, y, wz, turn16(f, 5.5f, 3, 14.45f, 10.5f, 5.2f, 14.7f), su, sv, lit ? 1.3f : 0.2f, lit ? 0.55f : 0.17f, lit ? 0.2f : 0.15f);   // the tapping arch
        }
    }

    /** v0.1.154 the Smithing Table: a dark iron top on a stout oak body, a hammer and tongs hung on the front, a template on the top. */
    private void emitSmithing(int wx, int y, int wz, int f) {
        int[] pl = tileUv(PLANKS, 0), st = tileUv((byte) 25, 0), wl = tileUv(WOOL, 0);
        float pu = pl[0] * T16, pv = pl[1] * T16, su = st[0] * T16, sv = st[1] * T16, wu = wl[0] * T16, wv = wl[1] * T16;
        emitBoxTint(wx, y, wz, turn16(f, 1, 0, 1, 15, 12, 15), pu, pv, 0.62f, 0.48f, 0.34f);          // the oak body
        emitBoxTint(wx, y, wz, turn16(f, 0, 0, 0, 2, 12, 2), pu, pv, 0.50f, 0.38f, 0.26f);            // corner posts
        emitBoxTint(wx, y, wz, turn16(f, 14, 0, 0, 16, 12, 2), pu, pv, 0.50f, 0.38f, 0.26f);
        emitBoxTint(wx, y, wz, turn16(f, 0, 0, 14, 2, 12, 16), pu, pv, 0.50f, 0.38f, 0.26f);
        emitBoxTint(wx, y, wz, turn16(f, 14, 0, 14, 16, 12, 16), pu, pv, 0.50f, 0.38f, 0.26f);
        emitBoxTint(wx, y, wz, turn16(f, 0, 12, 0, 16, 16, 16), su, sv, 0.36f, 0.38f, 0.44f);         // the iron top
        emitBoxTint(wx, y, wz, turn16(f, 0.5f, 15.6f, 0.5f, 15.5f, 16.1f, 1.5f), su, sv, 0.52f, 0.55f, 0.62f);   // its bright front lip
        emitBoxTint(wx, y, wz, turn16(f, 4, 16, 5, 11, 16.4f, 11), wu, wv, 0.44f, 0.48f, 0.56f);       // a template lying on the top
        emitBoxTint(wx, y, wz, turn16(f, 6, 16.4f, 7, 9, 16.6f, 9), wu, wv, 0.85f, 0.72f, 0.38f);      // its gold knot
        emitBoxTint(wx, y, wz, turn16(f, 4, 4, 0.4f, 5, 10, 1), pu, pv, 0.70f, 0.52f, 0.32f);          // the hammer's handle
        emitBoxTint(wx, y, wz, turn16(f, 3, 9, 0.2f, 6.5f, 11, 1), su, sv, 0.62f, 0.64f, 0.70f);       // its head
        emitBoxTint(wx, y, wz, turn16(f, 10, 4, 0.4f, 10.6f, 10.5f, 1), su, sv, 0.40f, 0.42f, 0.48f);  // tongs
        emitBoxTint(wx, y, wz, turn16(f, 11.4f, 4, 0.4f, 12, 10.5f, 1), su, sv, 0.40f, 0.42f, 0.48f);
    }

    /** v0.1.153 the Loom: an oak frame with its warp of threads, a beam of woven cloth at the front, the heddle and a shuttle. */
    private void emitLoom(int wx, int y, int wz, int f) {
        int[] pl = tileUv(PLANKS, 0), wl = tileUv(WOOL, 0);
        float pu = pl[0] * T16, pv = pl[1] * T16, wu = wl[0] * T16, wv = wl[1] * T16;
        for (float[] p : new float[][]{{1, 0, 1, 3, 13, 3}, {13, 0, 1, 15, 13, 3}, {1, 0, 13, 3, 15, 15}, {13, 0, 13, 15, 15, 15}})   // four posts, the back ones taller
            emitBoxTint(wx, y, wz, turn16(f, p[0], p[1], p[2], p[3], p[4], p[5]), pu, pv, 0.86f, 0.72f, 0.56f);
        emitBoxTint(wx, y, wz, turn16(f, 1, 2, 3, 3, 3.5f, 13), pu, pv, 0.80f, 0.66f, 0.50f);       // low side rails
        emitBoxTint(wx, y, wz, turn16(f, 13, 2, 3, 15, 3.5f, 13), pu, pv, 0.80f, 0.66f, 0.50f);
        emitBoxTint(wx, y, wz, turn16(f, 3, 9, 1, 13, 11, 3), pu, pv, 0.90f, 0.76f, 0.60f);         // breast beam (front)
        emitBoxTint(wx, y, wz, turn16(f, 3, 12, 13, 13, 14, 15), pu, pv, 0.90f, 0.76f, 0.60f);      // warp beam (back)
        emitBoxTint(wx, y, wz, turn16(f, 3, 7, 2, 13, 9, 4), pu, pv, 0.62f, 0.30f, 0.26f);          // the rolled cloth under the front beam
        for (int i = 0; i < 9; i++) {   // the warp: pale threads running back to the warp beam
            float x = 3.6f + i * 1.05f;
            emitBoxTint(wx, y, wz, turn16(f, x, 10.6f, 3, x + 0.35f, 11.0f, 13), wu, wv, 0.95f, 0.92f, 0.84f);
        }
        float[][] cloth = {{0.70f, 0.20f, 0.20f}, {0.18f, 0.30f, 0.62f}, {0.92f, 0.80f, 0.30f}, {0.18f, 0.40f, 0.20f}};
        for (int i = 0; i < 4; i++) emitBoxTint(wx, y, wz, turn16(f, 3.4f, 10.4f, 3 + i, 12.6f, 10.9f, 4 + i), wu, wv, cloth[i][0], cloth[i][1], cloth[i][2]);   // woven stripes so far
        emitBoxTint(wx, y, wz, turn16(f, 2.6f, 11, 8, 13.4f, 11.6f, 8.6f), pu, pv, 0.70f, 0.56f, 0.40f);   // the heddle's bars
        emitBoxTint(wx, y, wz, turn16(f, 2.6f, 14, 8, 13.4f, 14.6f, 8.6f), pu, pv, 0.70f, 0.56f, 0.40f);
        emitBoxTint(wx, y, wz, turn16(f, 3, 11.6f, 8.1f, 3.5f, 14, 8.5f), pu, pv, 0.70f, 0.56f, 0.40f);
        emitBoxTint(wx, y, wz, turn16(f, 12.5f, 11.6f, 8.1f, 13, 14, 8.5f), pu, pv, 0.70f, 0.56f, 0.40f);
        emitBoxTint(wx, y, wz, turn16(f, 6, 11, 5, 10, 11.8f, 6.2f), pu, pv, 0.54f, 0.38f, 0.22f);   // the shuttle resting on the cloth
        emitBoxTint(wx, y, wz, turn16(f, 7, 11.8f, 5.3f, 9, 12.1f, 5.9f), wu, wv, 0.70f, 0.20f, 0.20f);   // its bobbin of red yarn
    }

    /** Crystal colour of a Daylight/Night Sensor (visual polish): warm amber in day mode, cool indigo in night mode. */
    public static float[] sensorTint(int meta) {
        return switch (MarshintineBlockStates.sensorKind(meta)) {
            case 1 -> new float[]{0.40f, 0.36f, 0.98f};
            case 2 -> new float[]{0.75f, 0.55f, 1.00f};
            case 3 -> new float[]{0.85f, 0.88f, 0.92f};
            default -> new float[]{1.00f, 0.70f, 0.26f};
        };
    }

    private static boolean isSpecial(byte b) {
        if (CROSS[b & 0xFF]) return true;
        if (MarshintineWaterlogging.isVariant(b) || b == COBBLE_SLAB || MarshintineConnectShapes.isCake(b) || MarshintineConnectShapes.isGrate(b) || MarshintineSigns.isWallSign(b)) return true;
        if (MarshintineNewBlocks.isShaped(b)) return true;
        return switch (b) {
            case ROSE_FLOWER, SAPLING, TORCH, CORUNDUM_CLUSTER, GLOW_LICHEN, SUGAR_REEDS, HEATHER_FERN, BERRY_BUSH, BED, BED_HEAD,
                 DOOR_CLOSED, DOOR_OPEN, ROSE_DUST, LEVER_OFF, LEVER_ON, ENCHANT_TABLE, TIMBER_POST, LANTERN, CAMPFIRE, SIGNPOST,
                 FENCE_GATE, FENCE_GATE_OPEN, GLASS_PANE, LADDER, TIMBER_SLAB, SLATE_WALL, TIMBER_FENCE, STOOL, PAPER_LANTERN,
                 HOLLOW_LOG, TINY_POTATO, VERTICAL_SLAB, TIMBER_STAIRS, WOODEN_LADDER, OLD_FENCE, ROSE_KILN, CHEST -> true;
            default -> false;
        };
    }

    private static boolean isGenericCube(byte b) {
        return GENERIC[b & 0xFF];
    }

    /** v0.1.47: isGenericCube for every block id, worked out at the start of each build (so blocks registered later still count). */
    private static volatile boolean[] GENERIC = genericTable();
    private static boolean[] genericTable() {
        boolean[] t = new boolean[256];
        for (int i = 0; i < 256; i++) { byte b = (byte) i; t[i] = b != AIR && b != WATER && !isSpecial(b); }
        return t;
    }

    // ------------------------------------------------------------------------------------------
    // Special partial-block geometry (ported 1:1 from the legacy display-list mesher)
    // ------------------------------------------------------------------------------------------

    private void col(float r, float g, float b) { curR = r; curG = g; curB = b; }

    private void v(float x, float y, float z, float u, float vv) {
        float au = u * 16f, av = vv * 16f;
        int tu = (int) Math.floor(au), tv = (int) Math.floor(av);
        if (tu > 15) tu = 15; if (tv > MarshintineAtlasMap.ROWS - 1) tv = MarshintineAtlasMap.ROWS - 1;   // v0.1.13: rows 16..31 are the extension
        if (tu < 0) tu = 0; if (tv < 0) tv = 0;
        float lu = au - tu, lv = av - tv;
        if (lu < 0f) lu = 0f; if (lv < 0f) lv = 0f;
        FloatList dst = seeThrough ? translucent : opaque;   // v0.1.13 stained glass draws in the see-through pass
        dst.add10(x, y, z, lu, lv, curR, curG, curB, (float) tu, (float) tv);
    }
    /** v0.1.13: while true, special-block vertices go to the see-through (translucent) list. */
    private boolean seeThrough;

    // ------------------------------------------------------------------------------------------
    // v0.1.6 shaped blocks (state-driven): lily pads, vines, Marshdust wire, torches, repeaters, buttons,
    // pressure plates, heavy slate doors, trapdoors and the Marsh Lamp
    // ------------------------------------------------------------------------------------------

    private static final float T16 = 1f / 16f;

    /** One quad with explicit corners (counter-clockwise from outside) and tile-local uv rectangle (0..1). */
    private void quad16(float[] p, int tx, int ty, float u0, float v0, float u1, float v1) {
        float bu = tx * T16, bv = ty * T16;
        float[][] uv = {{u0, v1}, {u1, v1}, {u1, v0}, {u0, v0}};
        for (int i = 0; i < 4; i++) v(p[i * 3], p[i * 3 + 1], p[i * 3 + 2], bu + uv[i][0] * T16 * 0.999f, bv + uv[i][1] * T16 * 0.999f);
    }

    /** A flat horizontal quad seen from above and below. uvRot rotates the tile by 90 degree steps. */
    private void flat16(float x0, float z0, float x1, float z1, float y, int tx, int ty, float u0, float v0, float u1, float v1, int uvRot) {
        float bu = tx * T16, bv = ty * T16;
        float[][] c = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
        float[][] pos = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
        for (int i = 0; i < 4; i++) { float[] q = c[(i + uvRot) & 3]; v(pos[i][0], y, pos[i][1], bu + q[0] * T16 * 0.999f, bv + q[1] * T16 * 0.999f); }
        for (int i = 3; i >= 0; i--) { float[] q = c[(i + uvRot) & 3]; v(pos[i][0], y, pos[i][1], bu + q[0] * T16 * 0.999f, bv + q[1] * T16 * 0.999f); }
    }

    private boolean signalLink(int lx, int y, int lz) {
        int b = snap.getLocal(lx, y, lz) & 0xFF;
        return b == MarshintineNewBlocks.MARSHDUST_WIRE || b == MarshintineNewBlocks.MARSHDUST_TORCH || b == MarshintineNewBlocks.MARSHDUST_REPEATER
                || b == MarshintineNewBlocks.BUTTON || b == MarshintineNewBlocks.PRESSURE_PLATE || b == MarshintineNewBlocks.MARSH_LAMP
                || b == (LEVER_OFF & 0xFF) || b == (LEVER_ON & 0xFF);
    }

    private void emitShaped016(int lx, int y, int lz, int wx, int wz, int id, int m) {
        switch (id) {
            case MarshintineNewBlocks.LILY_PAD -> {
                if ((m & MarshintineBlockStates.SNOW_LAYER) != 0) {   // a thin carpet of weather snow (visual polish)
                    float h = MarshintineBlockStates.snowLayers(m) * 2f / 16f;
                    emitBox(wx, y, wz, new float[]{0, 0, 0, 1, h, 1}, 2 * T16, 4 * T16);
                    break;
                }
                col(0.50f, 0.78f, 0.38f);
                flat16(wx, wz, wx + 1, wz + 1, y + 0.016f, 12, 4, 0, 0, 1, 1, m & 3);
            }
            case MarshintineNewBlocks.VINES -> {
                int f = m & 15; if (f == 0) f = MarshintineBlockStates.VINE_N;
                int ci = Math.floorMod(lx, 16) * 16 + Math.floorMod(lz, 16);
                col(leafR[ci] * 0.9f, leafG[ci], leafB[ci] * 0.9f);
                float e = 0.05f;
                boolean strandEnd = snap.getLocal(lx, y - 1, lz) == 0;   /* the last block of a hanging strand gets the tapering tip */
                vineTile = MarshintineAtlasExt.tile(strandEnd ? MarshintineLanterns.T_VINE_TIP : MarshintineLanterns.T_VINE);   /* v0.1.195 new vine art (and roses on about one in four) */
                vineFlip = false;   /* the tile joins seamlessly on every side, so it is never mirrored (mirrors show their seams) */
                for (int pass = 0; pass < 2; pass++) {
                    boolean back = pass == 1;
                    if ((f & MarshintineBlockStates.VINE_N) != 0) vineFace(new float[]{wx, y, wz + e, wx + 1, y, wz + e, wx + 1, y + 1, wz + e, wx, y + 1, wz + e}, back);
                    if ((f & MarshintineBlockStates.VINE_S) != 0) vineFace(new float[]{wx + 1, y, wz + 1 - e, wx, y, wz + 1 - e, wx, y + 1, wz + 1 - e, wx + 1, y + 1, wz + 1 - e}, back);
                    if ((f & MarshintineBlockStates.VINE_W) != 0) vineFace(new float[]{wx + e, y, wz + 1, wx + e, y, wz, wx + e, y + 1, wz, wx + e, y + 1, wz + 1}, back);
                    if ((f & MarshintineBlockStates.VINE_E) != 0) vineFace(new float[]{wx + 1 - e, y, wz, wx + 1 - e, y, wz + 1, wx + 1 - e, y + 1, wz + 1, wx + 1 - e, y + 1, wz}, back);
                }
                if (MarshintineLanterns.roses(wx, y, wz)) {   /* the roses, untinted, a hair in front */
                    vineTile = MarshintineAtlasExt.tile(MarshintineLanterns.T_VINE_ROSE); col(1f, 1f, 1f); float r = e + 0.012f;
                    for (int pass = 0; pass < 2; pass++) { boolean back = pass == 1;
                        if ((f & MarshintineBlockStates.VINE_N) != 0) vineFace(new float[]{wx, y, wz + r, wx + 1, y, wz + r, wx + 1, y + 1, wz + r, wx, y + 1, wz + r}, back);
                        if ((f & MarshintineBlockStates.VINE_S) != 0) vineFace(new float[]{wx + 1, y, wz + 1 - r, wx, y, wz + 1 - r, wx, y + 1, wz + 1 - r, wx + 1, y + 1, wz + 1 - r}, back);
                        if ((f & MarshintineBlockStates.VINE_W) != 0) vineFace(new float[]{wx + r, y, wz + 1, wx + r, y, wz, wx + r, y + 1, wz, wx + r, y + 1, wz + 1}, back);
                        if ((f & MarshintineBlockStates.VINE_E) != 0) vineFace(new float[]{wx + 1 - r, y, wz, wx + 1 - r, y, wz + 1, wx + 1 - r, y + 1, wz + 1, wx + 1 - r, y + 1, wz}, back); }
                }
                vineTile = null; vineFlip = false;
            }
            case MarshintineNewBlocks.MARSHDUST_WIRE -> {
                float p = MarshintineBlockStates.power(m) / 15f;
                col(0.36f + 0.64f * p, 0.16f + 0.56f * p, 0.48f - 0.18f * p);   // dull marsh violet to bright amber
                boolean n = signalLink(lx, y, lz - 1) || wireStep(lx, y, lz - 1), s = signalLink(lx, y, lz + 1) || wireStep(lx, y, lz + 1);
                boolean w = signalLink(lx - 1, y, lz) || wireStep(lx - 1, y, lz), e = signalLink(lx + 1, y, lz) || wireStep(lx + 1, y, lz);
                if (!n && !s && !w && !e) { n = s = w = e = true; }
                else if ((n || s) && !w && !e) { n = s = true; }
                else if ((w || e) && !n && !s) { w = e = true; }
                float a = 5 / 16f, b = 11 / 16f, yy = y + 0.02f;
                flat16(wx + a, wz + a, wx + b, wz + b, yy, 4, 10, a, a, b, b, 0);
                if (n) flat16(wx + a, wz, wx + b, wz + a, yy, 4, 10, a, 0, b, a, 0);
                if (s) flat16(wx + a, wz + b, wx + b, wz + 1, yy, 4, 10, a, b, b, 1, 0);
                if (w) flat16(wx, wz + a, wx + a, wz + b, yy, 4, 10, 0, a, a, b, 0);
                if (e) flat16(wx + b, wz + a, wx + 1, wz + b, yy, 4, 10, b, a, 1, b, 0);
                // climbing up the side of a block to a wire one higher
                int[][] dirs = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};
                for (int[] d : dirs) {
                    if ((snap.getLocal(lx + d[0], y + 1, lz + d[1]) & 0xFF) != MarshintineNewBlocks.MARSHDUST_WIRE || !OCCLUDER[snap.getLocal(lx + d[0], y, lz + d[1]) & 0xFF]) continue;
                    float ox = d[0] > 0 ? wx + 0.98f : d[0] < 0 ? wx + 0.02f : 0, oz = d[1] > 0 ? wz + 0.98f : d[1] < 0 ? wz + 0.02f : 0;
                    for (int back = 0; back < 2; back++) {
                        float[] q = d[0] != 0 ? new float[]{ox, y, wz + a, ox, y, wz + b, ox, y + 1, wz + b, ox, y + 1, wz + a}
                                              : new float[]{wx + a, y, oz, wx + b, y, oz, wx + b, y + 1, oz, wx + a, y + 1, oz};
                        if (back == 1) q = new float[]{q[3], q[4], q[5], q[0], q[1], q[2], q[9], q[10], q[11], q[6], q[7], q[8]};
                        quad16(q, 5, 10, a, 0, b, 1);
                    }
                }
            }
            case MarshintineNewBlocks.MARSHDUST_TORCH -> {
                boolean lit = (m & MarshintineBlockStates.TORCH_OFF) == 0;
                int mt = MarshintineBlockStates.mount(m);
                float ox = MarshintineBlockStates.MX[mt] * 0.28f, oz = MarshintineBlockStates.MZ[mt] * 0.28f, oy = mt == 0 ? 0 : 0.18f;
                col(1f, 1f, 1f);
                crossSprite(wx + 0.5f + ox, y + oy, wz + 0.5f + oz, 0.32f, 0.85f, 3, lit ? 6 : 7);
            }
            case MarshintineNewBlocks.MARSHDUST_REPEATER -> {
                int f = MarshintineBlockStates.repFacing(m);
                boolean on = (m & MarshintineBlockStates.REP_POWERED) != 0;
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 0.125f, 1}, 6 * T16, 0);
                col(1f, 1f, 1f);
                // the tile's arrow points up (north); rotate it to the output side
                int rot = (4 - f) & 3;
                flat16Top(wx, wz, wx + 1, wz + 1, y + 0.126f, 3, on ? 9 : 8, rot);
                float d = MarshintineBlockStates.repDelay(m);
                float[] tc = {0.5f, 0.5f - 0.1f * d};   // the delay torch slides back as the delay grows
                float ax = MarshintineBlockStates.FX[f], az = MarshintineBlockStates.FZ[f];
                crossSprite(wx + 0.5f - ax * 0.25f, y + 0.05f, wz + 0.5f - az * 0.25f, 0.18f, 0.5f, 3, on ? 6 : 7);
                crossSprite(wx + 0.5f - ax * (tc[1] - 0.45f), y + 0.05f, wz + 0.5f - az * (tc[1] - 0.45f), 0.18f, 0.5f, 3, on ? 6 : 7);
            }
            case MarshintineNewBlocks.BUTTON -> {
                int mt = MarshintineBlockStates.mount(m);
                boolean pressed = (m & MarshintineBlockStates.BTN_PRESSED) != 0, wood = (m & MarshintineBlockStates.BTN_WOOD) != 0;
                float t = pressed ? 1 / 16f : 2 / 16f;
                float[] box = switch (mt) {
                    case 1 -> new float[]{5 / 16f, 6 / 16f, 0, 11 / 16f, 10 / 16f, t};
                    case 2 -> new float[]{5 / 16f, 6 / 16f, 1 - t, 11 / 16f, 10 / 16f, 1};
                    case 3 -> new float[]{0, 6 / 16f, 5 / 16f, t, 10 / 16f, 11 / 16f};
                    case 4 -> new float[]{1 - t, 6 / 16f, 5 / 16f, 1, 10 / 16f, 11 / 16f};
                    default -> new float[]{5 / 16f, 0, 6 / 16f, 11 / 16f, t, 10 / 16f};
                };
                emitBox(wx, y, wz, box, (wood ? 4 : 6) * T16, 0);
            }
            case MarshintineNewBlocks.PRESSURE_PLATE -> {
                boolean pressed = (m & MarshintineBlockStates.PLATE_PRESSED) != 0, wood = (m & MarshintineBlockStates.PLATE_WOOD) != 0;
                emitBox(wx, y, wz, new float[]{1 / 16f, 0, 1 / 16f, 15 / 16f, pressed ? 0.5f / 16f : 1 / 16f, 15 / 16f}, (wood ? 4 : 6) * T16, 0);
            }
            case MarshintineNewBlocks.SLATE_DOOR -> {
                boolean top = (m & MarshintineBlockStates.DOOR_TOP) != 0, open = (m & MarshintineBlockStates.DOOR_OPEN) != 0;
                int f = (m >> 2) & 3;
                if (open) f = (f + 1) & 3;   // swings a quarter turn on its hinge
                float t = 3 / 16f;
                float[] box = switch (f) {
                    case 0 -> new float[]{0, 0, 0, 1, 1, t};
                    case 1 -> new float[]{1 - t, 0, 0, 1, 1, 1};
                    case 2 -> new float[]{0, 0, 1 - t, 1, 1, 1};
                    default -> new float[]{0, 0, 0, t, 1, 1};
                };
                emitBox(wx, y, wz, box, 2 * T16, (top ? 5 : 6) * T16);
            }
            case MarshintineNewBlocks.TRAPDOOR -> {
                boolean open = (m & MarshintineBlockStates.TRAP_OPEN) != 0, top = (m & MarshintineBlockStates.TRAP_TOP) != 0;
                int f = m & 3;
                float t = 3 / 16f;
                float[] box;
                if (!open) box = top ? new float[]{0, 1 - t, 0, 1, 1, 1} : new float[]{0, 0, 0, 1, t, 1};
                else box = switch (f) {
                    case 0 -> new float[]{0, 0, 0, 1, 1, t};
                    case 1 -> new float[]{1 - t, 0, 0, 1, 1, 1};
                    case 2 -> new float[]{0, 0, 1 - t, 1, 1, 1};
                    default -> new float[]{0, 0, 0, t, 1, 1};
                };
                emitBox(wx, y, wz, box, 4 * T16, 5 * T16);
            }
            case MarshintineNewBlocks.MARSH_LAMP -> {
                boolean lit = (m & MarshintineBlockStates.LAMP_LIT) != 0;
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, (lit ? 4 : 3) * T16, 13 * T16);
            }
            default -> emitShaped017(lx, y, lz, wx, wz, id, m);
        }
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.7 shapes: monster cage, rails, pistons, hoppers, dispensers, sensors, stalactites
    // ------------------------------------------------------------------------------------------

    private void emitShaped017(int lx, int y, int lz, int wx, int wz, int id, int m) {
        switch (id) {
            case MarshintineNewBlocks.MONSTER_CAGE -> {
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, 1 * T16, 4 * T16);
                emitBox(wx, y, wz, new float[]{0.999f, 0.999f, 0.999f, 0.001f, 0.001f, 0.001f}, 1 * T16, 4 * T16);   // inside faces
            }
            case MarshintineNewBlocks.RAIL -> emitRail(wx, y, wz, m);
            case MarshintineNewBlocks.PISTON -> {
                int f = MarshintineBlockStates.facing6(m);
                boolean ext = (m & MarshintineBlockStates.PISTON_EXTENDED) != 0, sticky = (m & MarshintineBlockStates.PISTON_STICKY) != 0;
                float[] box = cut6(f, ext ? 12 / 16f : 1f);
                emitBox(wx, y, wz, box, 12 * T16, 6 * T16);
                faceQuad(wx, y, wz, f, ext ? 12 / 16f + 0.002f : 1.002f, ext ? 14 : sticky ? 10 : 11, 6);
                faceQuad(wx, y, wz, f ^ 1, 1.002f, 13, 6);
            }
            case MarshintineNewBlocks.PISTON_HEAD -> {
                int f = MarshintineBlockStates.facing6(m);
                boolean sticky = (m & MarshintineBlockStates.PISTON_STICKY) != 0;
                float[] plate = cut6(f ^ 1, 4 / 16f);   // the plate sits at the far side of the cell
                emitBox(wx, y, wz, flip6(plate, f), 12 * T16, 6 * T16);
                faceQuad(wx, y, wz, f, 1.002f, sticky ? 10 : 11, 6);
                float a = 6 / 16f, b = 10 / 16f;
                float[] rod = switch (f) {
                    case 0 -> new float[]{a, 4 / 16f, a, b, 1.25f, b};
                    case 1 -> new float[]{a, -0.25f, a, b, 12 / 16f, b};
                    case 2 -> new float[]{a, a, 4 / 16f, b, b, 1.25f};
                    case 3 -> new float[]{a, a, -0.25f, b, b, 12 / 16f};
                    case 4 -> new float[]{4 / 16f, a, a, 1.25f, b, b};
                    default -> new float[]{-0.25f, a, a, 12 / 16f, b, b};
                };
                emitBox(wx, y, wz, rod, 4 * T16, 0);
            }
            case MarshintineNewBlocks.HOPPER -> {
                int f = MarshintineBlockStates.facing6(m);
                emitBox(wx, y, wz, new float[]{0, 10 / 16f, 0, 1, 1, 1}, 11 * T16, 8 * T16);
                flat16Top(wx + 2 / 16f, wz + 2 / 16f, wx + 14 / 16f, wz + 14 / 16f, y + 15.0f / 16f + 0.005f, 10, 8, 0);
                emitBox(wx, y, wz, new float[]{4 / 16f, 4 / 16f, 4 / 16f, 12 / 16f, 10 / 16f, 12 / 16f}, 11 * T16, 8 * T16);
                float[] spout = switch (f) {
                    case 2 -> new float[]{6 / 16f, 4 / 16f, 0, 10 / 16f, 8 / 16f, 4 / 16f};
                    case 3 -> new float[]{6 / 16f, 4 / 16f, 12 / 16f, 10 / 16f, 8 / 16f, 1};
                    case 4 -> new float[]{0, 4 / 16f, 6 / 16f, 4 / 16f, 8 / 16f, 10 / 16f};
                    case 5 -> new float[]{12 / 16f, 4 / 16f, 6 / 16f, 1, 8 / 16f, 10 / 16f};
                    default -> new float[]{6 / 16f, 0, 6 / 16f, 10 / 16f, 4 / 16f, 10 / 16f};
                };
                emitBox(wx, y, wz, spout, 11 * T16, 8 * T16);
            }
            case MarshintineNewBlocks.DISPENSER -> {
                int f = MarshintineBlockStates.facing6(m);
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, 13 * T16, 2 * T16);
                faceQuad(wx, y, wz, f, 1.002f, 14, 2);
            }
            case MarshintineNewBlocks.SENSOR -> {
                boolean player = MarshintineBlockStates.sensorKind(m) == 2, night = MarshintineBlockStates.sensorKind(m) == 1;
                // visual polish: a low 6/16 slab, a slate base and rim framing a crystal pane (amber by day, indigo by night)
                float fu = player ? 6 * T16 : 1 * T16, fv = 0;
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 4 / 16f, 1}, fu, fv);
                emitBox(wx, y, wz, new float[]{0, 4 / 16f, 0, 1, 6 / 16f, 2 / 16f}, fu, fv);
                emitBox(wx, y, wz, new float[]{0, 4 / 16f, 14 / 16f, 1, 6 / 16f, 1}, fu, fv);
                emitBox(wx, y, wz, new float[]{0, 4 / 16f, 2 / 16f, 2 / 16f, 6 / 16f, 14 / 16f}, fu, fv);
                emitBox(wx, y, wz, new float[]{14 / 16f, 4 / 16f, 2 / 16f, 1, 6 / 16f, 14 / 16f}, fu, fv);
                float[] glow = sensorTint(m);
                col(glow[0], glow[1], glow[2]);
                flat16Top(wx + 2 / 16f, wz + 2 / 16f, wx + 14 / 16f, wz + 14 / 16f, y + 5 / 16f, 9, 7, 0);
                col(glow[0] * 0.8f, glow[1] * 0.8f, glow[2] * 0.85f);   // a smaller raised facet catches the light
                flat16Top(wx + 5 / 16f, wz + 5 / 16f, wx + 11 / 16f, wz + 11 / 16f, y + 5.6f / 16f, 9, 7, 1);
                if (MarshintineBlockStates.sensorKind(m) == 3) {   // Wind Vane: a pole and a fin ([[Baa Added Ideas]])
                    col(0.85f, 0.85f, 0.9f);
                    emitBox(wx, y, wz, new float[]{7.5f / 16f, 6 / 16f, 7.5f / 16f, 8.5f / 16f, 15 / 16f, 8.5f / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{8.5f / 16f, 11 / 16f, 7.8f / 16f, 14 / 16f, 14 / 16f, 8.2f / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{3 / 16f, 12 / 16f, 7.8f / 16f, 7.5f / 16f, 13 / 16f, 8.2f / 16f}, 10 * T16, 9 * T16);
                }
                float lv = (m & 15) / 15f;   // a small glowing gem shows the output level
                col(0.4f + 0.6f * lv, 0.3f + 0.5f * lv, 0.5f);
                emitBox(wx, y, wz, new float[]{7.25f / 16f, 5.6f / 16f, 7.25f / 16f, 8.75f / 16f, 6 / 16f, 8.75f / 16f}, 4 * T16, 10 * T16);   // stays within the 6/16 slab
            }
            case MarshintineNewBlocks.STANDING_STONE -> {
                if (m == MarshintineBlockStates.STONE_CAULDRON) {   // an iron pot on short feet
                    emitBox(wx, y, wz, new float[]{0, 3 / 16f, 0, 1, 1, 2 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{0, 3 / 16f, 14 / 16f, 1, 1, 1}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{0, 3 / 16f, 2 / 16f, 2 / 16f, 1, 14 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{14 / 16f, 3 / 16f, 2 / 16f, 1, 1, 14 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{2 / 16f, 3 / 16f, 2 / 16f, 14 / 16f, 5 / 16f, 14 / 16f}, 10 * T16, 9 * T16);
                    for (float[] f : new float[][]{{0, 0}, {13, 0}, {0, 13}, {13, 13}}) emitBox(wx, y, wz, new float[]{f[0] / 16f, 0, f[1] / 16f, (f[0] + 3) / 16f, 3 / 16f, (f[1] + 3) / 16f}, 10 * T16, 9 * T16);
                } else if (m == MarshintineBlockStates.STONE_RUNESTONE) {
                    emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, 5 * T16, 13 * T16);
                } else if (m == MarshintineBlockStates.STONE_LIFT) {   // Cairn Lift: a slate block with a glowing band ([[Baa Added Ideas]])
                    emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, 6 * T16, 3 * T16);
                    col(0.55f, 1f, 0.95f);
                    flat16Top(wx, wz, wx + 1, wz + 1, y + 1.003f, 5, 13, 0);
                    col(1f, 1f, 1f);
                } else if (m == MarshintineBlockStates.STONE_POT) {   // Highland Stew Pot: a squat iron pot ([[Baa Added Ideas]])
                    emitBox(wx, y, wz, new float[]{2 / 16f, 2 / 16f, 2 / 16f, 14 / 16f, 10 / 16f, 3 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{2 / 16f, 2 / 16f, 13 / 16f, 14 / 16f, 10 / 16f, 14 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{2 / 16f, 2 / 16f, 3 / 16f, 3 / 16f, 10 / 16f, 13 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{13 / 16f, 2 / 16f, 3 / 16f, 14 / 16f, 10 / 16f, 13 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{3 / 16f, 2 / 16f, 3 / 16f, 13 / 16f, 4 / 16f, 13 / 16f}, 10 * T16, 9 * T16);
                    emitBox(wx, y, wz, new float[]{0.5f / 16f, 8 / 16f, 7 / 16f, 2 / 16f, 9 / 16f, 9 / 16f}, 10 * T16, 9 * T16);   // handles
                    emitBox(wx, y, wz, new float[]{14 / 16f, 8 / 16f, 7 / 16f, 15.5f / 16f, 9 / 16f, 9 / 16f}, 10 * T16, 9 * T16);
                    for (float[] f : new float[][]{{3, 3}, {11, 3}, {3, 11}, {11, 11}}) emitBox(wx, y, wz, new float[]{f[0] / 16f, 0, f[1] / 16f, (f[0] + 2) / 16f, 2 / 16f, (f[1] + 2) / 16f}, 10 * T16, 9 * T16);
                } else emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 1, 1}, 6 * T16, 3 * T16);
            }
            case MarshintineNewBlocks.SPELEOTHEM -> {
                boolean hang = (m & MarshintineBlockStates.SPEL_HANGING) != 0;
                int size = (m >> 1) & 3;
                float hw = 0.12f + size * 0.07f;
                col(0.92f, 0.90f, 0.88f);
                taperedSpike(wx + 0.5f, y, wz + 0.5f, hw, size == 0 ? 0.05f : hw * 0.75f, hang);
            }
            default -> { }
        }
    }

    /** Box filling the cell up to {@code depth} from the side opposite facing f (pistons: the base stays at the back). */
    private static float[] cut6(int f, float depth) {
        return switch (f) {
            case 0 -> new float[]{0, 1 - depth, 0, 1, 1, 1};
            case 1 -> new float[]{0, 0, 0, 1, depth, 1};
            case 2 -> new float[]{0, 0, 1 - depth, 1, 1, 1};
            case 3 -> new float[]{0, 0, 0, 1, 1, depth};
            case 4 -> new float[]{1 - depth, 0, 0, 1, 1, 1};
            default -> new float[]{0, 0, 0, depth, 1, 1};
        };
    }

    /** cut6 of the opposite facing describes the near slab; this keeps it as is (named for readability). */
    private static float[] flip6(float[] b, int f) { return b; }

    /** A quad on side f of the cell at distance d (1 = the cell face) with a whole terrain tile. */
    private void faceQuad(int wx, int y, int wz, int f, float d, int tx, int ty) {
        float o = d - 1f;
        float[] q = switch (f) {
            case 0 -> new float[]{wx, y - o, wz + 1, wx + 1, y - o, wz + 1, wx + 1, y - o, wz, wx, y - o, wz};
            case 1 -> new float[]{wx, y + 1 + o, wz, wx + 1, y + 1 + o, wz, wx + 1, y + 1 + o, wz + 1, wx, y + 1 + o, wz + 1};
            case 2 -> new float[]{wx + 1, y, wz - o, wx, y, wz - o, wx, y + 1, wz - o, wx + 1, y + 1, wz - o};
            case 3 -> new float[]{wx, y, wz + 1 + o, wx + 1, y, wz + 1 + o, wx + 1, y + 1, wz + 1 + o, wx, y + 1, wz + 1 + o};
            case 4 -> new float[]{wx - o, y, wz, wx - o, y, wz + 1, wx - o, y + 1, wz + 1, wx - o, y + 1, wz};
            default -> new float[]{wx + 1 + o, y, wz + 1, wx + 1 + o, y, wz, wx + 1 + o, y + 1, wz, wx + 1 + o, y + 1, wz + 1};
        };
        col(0.9f, 0.9f, 0.9f);
        quad16(q, tx, ty, 0, 0, 1, 1);
    }

    /** A rail: straight, curved or sloped, plain (0,8 / 0,7), powered (3,10 off / 3,11 on) or detector (3,12). */
    private void emitRail(int wx, int y, int wz, int m) {
        int shape = MarshintineBlockStates.railShape(m), kind = MarshintineBlockStates.railKind(m);
        boolean active = (m & MarshintineBlockStates.RAIL_ACTIVE) != 0;
        int tx = kind == 0 ? 0 : 3, ty = kind == 0 ? 8 : kind == 1 ? (active ? 11 : 10) : 12;
        col(1f, 1f, 1f);
        float h = 0.02f;
        if (shape >= MarshintineBlockStates.RAIL_SE && kind == 0) {
            int rot = switch (shape) { case MarshintineBlockStates.RAIL_SE -> 0; case MarshintineBlockStates.RAIL_SW -> 1; case MarshintineBlockStates.RAIL_NW -> 2; default -> 3; };
            flat16(wx, wz, wx + 1, wz + 1, y + h, 0, 7, 0, 0, 1, 1, rot);
            return;
        }
        if (shape >= MarshintineBlockStates.RAIL_UP_E && shape <= MarshintineBlockStates.RAIL_UP_S) {
            float[] q = switch (shape) {   // rises one block towards the uphill side
                case MarshintineBlockStates.RAIL_UP_E -> new float[]{wx, y + h, wz + 1, wx + 1, y + 1 + h, wz + 1, wx + 1, y + 1 + h, wz, wx, y + h, wz};
                case MarshintineBlockStates.RAIL_UP_W -> new float[]{wx + 1, y + h, wz, wx, y + 1 + h, wz, wx, y + 1 + h, wz + 1, wx + 1, y + h, wz + 1};
                case MarshintineBlockStates.RAIL_UP_N -> new float[]{wx, y + h, wz + 1, wx + 1, y + h, wz + 1, wx + 1, y + 1 + h, wz, wx, y + 1 + h, wz};
                default -> new float[]{wx + 1, y + h, wz, wx, y + h, wz, wx, y + 1 + h, wz + 1, wx + 1, y + 1 + h, wz + 1};
            };
            quad16(q, tx, ty, 0, 0, 1, 1);
            quad16(new float[]{q[9], q[10], q[11], q[6], q[7], q[8], q[3], q[4], q[5], q[0], q[1], q[2]}, tx, ty, 0, 0, 1, 1);
            return;
        }
        boolean ew = shape == MarshintineBlockStates.RAIL_EW;
        flat16(wx, wz, wx + 1, wz + 1, y + h, tx, ty, 0, 0, 1, 1, ew ? 1 : 0);
    }

    /** Four tapered quads (two crossed pairs) narrowing from the base to the tip. */
    private void taperedSpike(float cx, int y, float cz, float base, float tip, boolean hanging) {
        float yb = hanging ? y + 1 : y, yt = hanging ? y : y + 1;
        float u0 = 1 * T16, v0 = 0, u1 = u0 + T16 * 0.999f, v1 = v0 + T16 * 0.999f;
        for (int k = 0; k < 2; k++) {
            float ax = k == 0 ? 1 : 0, az = k == 0 ? 0 : 1;
            for (int back = 0; back < 2; back++) {
                float s = back == 0 ? 1 : -1;
                v(cx - ax * base * s, yb, cz - az * base * s, u0, v1); v(cx + ax * base * s, yb, cz + az * base * s, u1, v1);
                v(cx + ax * tip * s, yt, cz + az * tip * s, u1 - T16 * 0.3f, v0); v(cx - ax * tip * s, yt, cz - az * tip * s, u0 + T16 * 0.3f, v0);
            }
        }
    }

    /** True when a wire one block lower sits beside this cell's air (the wire runs down the step). */
    private boolean wireStep(int lx, int y, int lz) {
        return (snap.getLocal(lx, y - 1, lz) & 0xFF) == MarshintineNewBlocks.MARSHDUST_WIRE && !OCCLUDER[snap.getLocal(lx, y, lz) & 0xFF];
    }

    private int[] vineTile; private boolean vineFlip;
    private void vineFace(float[] q, boolean back) {
        if (back) q = new float[]{q[3], q[4], q[5], q[0], q[1], q[2], q[9], q[10], q[11], q[6], q[7], q[8]};
        if (vineTile != null) { if (vineFlip) quad16(q, vineTile[0], vineTile[1], 1, 0, 0, 1); else quad16(q, vineTile[0], vineTile[1], 0, 0, 1, 1); } else quad16(q, 15, 8, 0, 0, 1, 1);
    }

    /** Upward-facing quad only (used for the repeater top). */
    private void flat16Top(float x0, float z0, float x1, float z1, float y, int tx, int ty, int uvRot) {
        float bu = tx * T16, bv = ty * T16;
        float[][] c = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
        float[][] pos = {{x0, z0}, {x0, z1}, {x1, z1}, {x1, z0}};
        for (int i = 0; i < 4; i++) { float[] q = c[(i + uvRot) & 3]; v(pos[i][0], y, pos[i][1], bu + q[0] * T16 * 0.999f, bv + q[1] * T16 * 0.999f); }
    }

    /** A crystal hanging from a ceiling at yTop: crossed quads drawn downwards, the sprite turned upside down (v0.1.14). */
    private void crossSpriteHanging(float cx, float yTop, float cz, float hw, float h, int tx, int ty) {
        float u0 = tx * T16, v0 = ty * T16, u1 = u0 + T16 * 0.999f, v1 = v0 + T16 * 0.999f;
        float y0 = yTop - h;
        v(cx - hw, y0, cz - hw, u0, v0); v(cx + hw, y0, cz + hw, u1, v0); v(cx + hw, yTop, cz + hw, u1, v1); v(cx - hw, yTop, cz - hw, u0, v1);
        v(cx + hw, y0, cz + hw, u0, v0); v(cx - hw, y0, cz - hw, u1, v0); v(cx - hw, yTop, cz - hw, u1, v1); v(cx + hw, yTop, cz + hw, u0, v1);
        v(cx + hw, y0, cz - hw, u0, v0); v(cx - hw, y0, cz + hw, u1, v0); v(cx - hw, yTop, cz + hw, u1, v1); v(cx + hw, yTop, cz - hw, u0, v1);
        v(cx - hw, y0, cz + hw, u0, v0); v(cx + hw, y0, cz - hw, u1, v0); v(cx + hw, yTop, cz - hw, u1, v1); v(cx - hw, yTop, cz + hw, u0, v1);
    }

    /** Two crossed quads centred on (cx, cz), half-width hw, height h, from a terrain tile. */
    /** v0.1.185: a crop as four upright planes in a #, a quarter in from each side, seen from both faces. */
    private void hashSprite(float x, float y0, float z, int tx, int ty) {
        float u0 = tx * T16, v0 = ty * T16, u1 = u0 + T16 * 0.999f, v1 = v0 + T16 * 0.999f, y1 = y0 + 1f;
        for (float k : new float[]{0.25f, 0.75f}) {
            float a = x + k; v(a, y0, z, u0, v1); v(a, y0, z + 1, u1, v1); v(a, y1, z + 1, u1, v0); v(a, y1, z, u0, v0);
            v(a, y0, z + 1, u0, v1); v(a, y0, z, u1, v1); v(a, y1, z, u1, v0); v(a, y1, z + 1, u0, v0);
            float b = z + k; v(x, y0, b, u0, v1); v(x + 1, y0, b, u1, v1); v(x + 1, y1, b, u1, v0); v(x, y1, b, u0, v0);
            v(x + 1, y0, b, u0, v1); v(x, y0, b, u1, v1); v(x, y1, b, u1, v0); v(x + 1, y1, b, u0, v0);
        }
    }

    /** v0.1.185: two more flame planes, square to the block, set in from its sides by inset and h tall. */
    private void hashFire(int x, float y0, int z, float inset, float h, int tx, int ty) {
        float u0 = tx * T16, v0 = ty * T16, u1 = u0 + T16 * 0.999f, v1 = v0 + T16 * 0.999f, y1 = y0 + h, a = inset, b = 1 - inset;
        v(x + 0.5f, y0, z + a, u0, v1); v(x + 0.5f, y0, z + b, u1, v1); v(x + 0.5f, y1, z + b, u1, v0); v(x + 0.5f, y1, z + a, u0, v0);
        v(x + 0.5f, y0, z + b, u0, v1); v(x + 0.5f, y0, z + a, u1, v1); v(x + 0.5f, y1, z + a, u1, v0); v(x + 0.5f, y1, z + b, u0, v0);
        v(x + a, y0, z + 0.5f, u0, v1); v(x + b, y0, z + 0.5f, u1, v1); v(x + b, y1, z + 0.5f, u1, v0); v(x + a, y1, z + 0.5f, u0, v0);
        v(x + b, y0, z + 0.5f, u0, v1); v(x + a, y0, z + 0.5f, u1, v1); v(x + a, y1, z + 0.5f, u1, v0); v(x + b, y1, z + 0.5f, u0, v0);
    }

    /** v0.1.192: whether a leaf block has open air on any side (only the outside of a tree gets bushy). */
    private boolean leafOutside(int lx, int y, int lz) {
        return snap.getLocal(lx + 1, y, lz) == AIR || snap.getLocal(lx - 1, y, lz) == AIR || snap.getLocal(lx, y + 1, lz) == AIR
                || snap.getLocal(lx, y, lz + 1) == AIR || snap.getLocal(lx, y, lz - 1) == AIR || snap.getLocal(lx, y - 1, lz) == AIR;
    }
    /** v0.1.192: two crossed planes of the leaf texture, a little bigger than the block, so the tree's edge is soft and full. */
    private void emitBushy(int lx, int y, int lz, byte b, int flatId) {
        int ci = lx * 16 + lz;
        float r, g, bl;
        if (b == 97) { r = 0.98f; g = 0.66f; bl = 0.80f; }
        else if (flatId != 0 && MarshintineFlatBlocks.ownColour(flatId)) { r = g = bl = 0.92f; }
        else { r = leafR[ci]; g = leafG[ci]; bl = leafB[ci]; }
        int h = (snap.baseWx + lx) * 73856093 ^ y * 19349663 ^ (snap.baseWz + lz) * 83492791;
        float jx = ((h >>> 3) & 7) / 7f * 0.16f - 0.08f, jz = ((h >>> 7) & 7) / 7f * 0.16f - 0.08f, k = 0.86f + ((h >>> 11) & 3) * 0.04f;
        col(r * k, g * k, bl * k);
        MarshintineFlatBlocks.Def fd = flatId != 0 ? MarshintineFlatBlocks.get(flatId) : null;
        int[] uv = fd != null ? MarshintineAtlasExt.tile(fd.side()) : tileUv(b, 0);
        crossSprite(snap.baseWx + lx + 0.5f + jx, y - 0.11f, snap.baseWz + lz + 0.5f + jz, 0.62f, 1.22f, uv[0], uv[1]);
    }
    private void crossSprite(float cx, float y0, float cz, float hw, float h, int tx, int ty) {
        float u0 = tx * T16, v0 = ty * T16, u1 = u0 + T16 * 0.999f, v1 = v0 + T16 * 0.999f;
        float y1 = y0 + h;
        v(cx - hw, y0, cz - hw, u0, v1); v(cx + hw, y0, cz + hw, u1, v1); v(cx + hw, y1, cz + hw, u1, v0); v(cx - hw, y1, cz - hw, u0, v0);
        v(cx + hw, y0, cz + hw, u0, v1); v(cx - hw, y0, cz - hw, u1, v1); v(cx - hw, y1, cz - hw, u1, v0); v(cx + hw, y1, cz + hw, u0, v0);
        v(cx + hw, y0, cz - hw, u0, v1); v(cx - hw, y0, cz + hw, u1, v1); v(cx - hw, y1, cz + hw, u1, v0); v(cx + hw, y1, cz - hw, u0, v0);
        v(cx - hw, y0, cz + hw, u0, v1); v(cx + hw, y0, cz - hw, u1, v1); v(cx + hw, y1, cz - hw, u1, v0); v(cx - hw, y1, cz + hw, u0, v0);
    }

    /** v0.1.149: the rose torch model (see {@link MarshintineTorches}): a stick box and a crossed head, leaning on a wall. */
    private void emitTorch(int wx, int y, int wz, int meta) {
        int[] t = (meta & MarshintineLamps.BURNT) != 0 ? MarshintineAtlasExt.tile(MarshintineLamps.T_BURNT_TORCH) : tileUv((byte) MarshintineTorches.TORCH, 0);   /* v0.1.151 burnt out */
        int tc = (meta & MarshintineLamps.BURNT) != 0 ? 0 : MarshintineInk.torchColour(meta);   /* v0.1.161 a coloured torch's flame */
        float[] fl = tc > 0 ? MarshintineInk.lampRgb(tc) : null;
        for (MarshintineTorches.Quad q : MarshintineTorches.quads(meta)) {
            if (fl != null && q.shade() >= 1f) col(0.35f + 0.65f * fl[0], 0.35f + 0.65f * fl[1], 0.35f + 0.65f * fl[2]);
            else col(q.shade(), q.shade(), q.shade());
            for (double[] p : q.p()) {
                float pu = (float) Math.max(0.02, Math.min(15.98, p[3])), pv = (float) Math.max(0.02, Math.min(15.98, p[4]));
                v(wx + (float) p[0], y + (float) p[1], wz + (float) p[2], (t[0] + pu / 16f) / 16f, (t[1] + pv / 16f) / 16f);
            }
        }
        col(1f, 1f, 1f);
    }

    private void emitSpecial(int lx, int y, int lz, byte b) {
        int wx = snap.baseWx + lx, wz = snap.baseWz + lz;
        col(1f, 1f, 1f);
        if (snap.ext != null && emitFlatShape(lx, y, lz, wx, wz, b)) return;   /* v0.1.171 flattened panes, slabs and bars */
        if (b == GLOW_LICHEN && emitLichen(lx, y, lz, wx, wz)) return;
        if ((b & 0xFF) == MarshintineLamps.CLUSTER && MarshintineLamps.isCandleMeta(snap.metaLocal(lx, y, lz))) { emitCandles(wx, y, wz, snap.metaLocal(lx, y, lz)); return; }   /* v0.1.151 */
        if (emitDecor(lx, y, lz, wx, wz, b & 0xFF)) return;   // v0.1.13 roofs, panes, chandeliers, sconces, frames, racks
        if (MarshintineNewBlocks.isShaped(b)) { emitShaped016(lx, y, lz, wx, wz, b & 0xFF, snap.metaLocal(lx, y, lz)); return; }
        if (b == ROSE_KILN) { emitKiln(wx, y, wz, snap.metaLocal(lx, y, lz)); return; }   /* v0.1.164 */
        if (b == CHEST) { emitChest(wx, y, wz, snap.metaLocal(lx, y, lz)); return; }   /* v0.1.165 */
        if ((b & 0xFF) == MarshintineTorches.TORCH) { emitTorch(wx, y, wz, snap.metaLocal(lx, y, lz)); return; }   /* v0.1.149 a torch in the round, standing or on a wall */
        if (CROSS[b & 0xFF]) { int[] cuv = tileUv(b, 0); float u0 = cuv[0]/16f, v0 = cuv[1]/16f, u1 = u0+1/16f, v1 = v0+1/16f;
            col(1f, 1f, 1f); v(wx+0.15f,y,wz+0.15f,u0,v1); v(wx+0.85f,y,wz+0.85f,u1,v1); v(wx+0.85f,y+0.9f,wz+0.85f,u1,v0); v(wx+0.15f,y+0.9f,wz+0.15f,u0,v0); v(wx+0.85f,y,wz+0.15f,u0,v1); v(wx+0.15f,y,wz+0.85f,u1,v1); v(wx+0.15f,y+0.9f,wz+0.85f,u1,v0); v(wx+0.85f,y+0.9f,wz+0.15f,u0,v0); return; }
        if (b == BED || b == BED_HEAD) {
            boolean isHead = (b == BED_HEAD);
            int dx = 0, dz = 0;
            for (int[] d : new int[][]{{1,0},{-1,0},{0,1},{0,-1}}) {
                byte nb = snap.getLocal(lx + d[0], y, lz + d[1]);
                if (nb == (isHead ? BED : BED_HEAD)) { dx = isHead ? -d[0] : d[0]; dz = isHead ? -d[1] : d[1]; break; }
            }
            int bm = snap.metaLocal(lx, y, lz);
            if ((bm & MarshintineBlockStates.BED_ORIENTED) != 0) { int[] st = MarshintineBlockStates.bedStep(bm); dx = st[0]; dz = st[1]; }   // visual polish
            if (dx == 0 && dz == 0) dz = -1;
            int rot = (dx == -1) ? 0 : (dz == -1 ? 1 : (dx == 1 ? 2 : 3));
            int[] uT = tileUv(b, 0), uS = tileUv(b, 1);
            float br = 1f, bg = 1f, bb = 1f; boolean tartan = false;
            if (MarshintineBeds.hasEntry(wx, y, wz)) {   /* v0.1.153 a coloured bed: its blanket is wool in its own colour */
                int bc = MarshintineBeds.blanketAt(wx, y, wz); br = (bc >> 16 & 255) / 255f; bg = (bc >> 8 & 255) / 255f; bb = (bc & 255) / 255f;
                uT = MarshintineAtlasExt.tile(MarshintineBeds.T_BLANKET); uS = uT;   // the quilted blanket, in the bed's colour
            } else { uT = MarshintineAtlasExt.tile(MarshintineBedArt.T_TARTAN); uS = uT; tartan = true; }   /* v0.1.205 the Highland Bed: tartan on both halves, a real sheet and pillow */
            float u0 = uT[0]/16f, v0 = uT[1]/16f, u1 = u0+1/16f, v1 = v0+1/16f;
            float[][] tc = {{u0,v0},{u0,v1},{u1,v1},{u1,v0}};
            float su0 = uS[0]/16f, sv0 = uS[1]/16f + 0.44f/16f, su1 = su0+1/16f, sv1 = uS[1]/16f + 1/16f;
            float wu0 = 4f/16f, wv0 = 0f, wu1 = 5f/16f, wv1 = 1f/16f;
            float by0 = y + 0.1875f, ty = y + 0.5625f;
            col(br, bg, bb);
            v(wx,ty,wz,tc[rot][0],tc[rot][1]);
            v(wx,ty,wz+1,tc[(rot+1)%4][0],tc[(rot+1)%4][1]);
            v(wx+1,ty,wz+1,tc[(rot+2)%4][0],tc[(rot+2)%4][1]);
            v(wx+1,ty,wz,tc[(rot+3)%4][0],tc[(rot+3)%4][1]);
            col(0.55f, 0.42f, 0.30f); v(wx,by0,wz+1,wu0,wv0); v(wx,by0,wz,wu0,wv1); v(wx+1,by0,wz,wu1,wv1); v(wx+1,by0,wz+1,wu1,wv0);
            boolean endZPos = (dz == 1 && isHead) || (dz == -1 && !isHead);
            boolean endZNeg = (dz == -1 && isHead) || (dz == 1 && !isHead);
            boolean endXPos = (dx == 1 && isHead) || (dx == -1 && !isHead);
            boolean endXNeg = (dx == -1 && isHead) || (dx == 1 && !isHead);
            col(0.84f * br, 0.84f * bg, 0.84f * bb);
            if (endZPos) { v(wx,by0,wz+1,wu0,wv1); v(wx+1,by0,wz+1,wu1,wv1); v(wx+1,ty,wz+1,wu1,wv0); v(wx,ty,wz+1,wu0,wv0); }
            else if (dz == 0) { float a0 = dx == 1 ? su1 : su0, a1 = dx == 1 ? su0 : su1; v(wx,by0,wz+1,a0,sv1); v(wx+1,by0,wz+1,a1,sv1); v(wx+1,ty,wz+1,a1,sv0); v(wx,ty,wz+1,a0,sv0); }
            if (endZNeg) { v(wx+1,by0,wz,wu0,wv1); v(wx,by0,wz,wu1,wv1); v(wx,ty,wz,wu1,wv0); v(wx+1,ty,wz,wu0,wv0); }
            else if (dz == 0) { float a0 = dx == -1 ? su1 : su0, a1 = dx == -1 ? su0 : su1; v(wx+1,by0,wz,a0,sv1); v(wx,by0,wz,a1,sv1); v(wx,ty,wz,a1,sv0); v(wx+1,ty,wz,a0,sv0); }
            col(0.70f * br, 0.70f * bg, 0.70f * bb);
            if (endXPos) { v(wx+1,by0,wz+1,wu0,wv1); v(wx+1,by0,wz,wu1,wv1); v(wx+1,ty,wz,wu1,wv0); v(wx+1,ty,wz+1,wu0,wv0); }
            else if (dx == 0) { float a0 = dz == -1 ? su1 : su0, a1 = dz == -1 ? su0 : su1; v(wx+1,by0,wz+1,a0,sv1); v(wx+1,by0,wz,a1,sv1); v(wx+1,ty,wz,a1,sv0); v(wx+1,ty,wz+1,a0,sv0); }
            if (endXNeg) { v(wx,by0,wz,wu0,wv1); v(wx,by0,wz+1,wu1,wv1); v(wx,ty,wz+1,wu1,wv0); v(wx,ty,wz,wu0,wv0); }
            else if (dx == 0) { float a0 = dz == 1 ? su1 : su0, a1 = dz == 1 ? su0 : su1; v(wx,by0,wz,a0,sv1); v(wx,by0,wz+1,a1,sv1); v(wx,ty,wz+1,a1,sv0); v(wx,ty,wz,a0,sv0); }
            col(0.65f, 0.50f, 0.35f);
            for (float[] lg : new float[][]{{0f,0f},{0.8125f,0f},{0f,0.8125f},{0.8125f,0.8125f}}) {
                boolean skip = (dx == 1 && ((isHead && lg[0] < 0.5f) || (!isHead && lg[0] > 0.5f))) || (dx == -1 && ((isHead && lg[0] > 0.5f) || (!isHead && lg[0] < 0.5f))) || (dz == 1 && ((isHead && lg[1] < 0.5f) || (!isHead && lg[1] > 0.5f))) || (dz == -1 && ((isHead && lg[1] > 0.5f) || (!isHead && lg[1] < 0.5f)));
                if (skip) continue;
                float lx0 = wx + lg[0], lx1 = lx0 + 0.1875f, lz0 = wz + lg[1], lz1 = lz0 + 0.1875f;
                v(lx0,y,lz1,wu0,wv1); v(lx1,y,lz1,wu1,wv1); v(lx1,by0,lz1,wu1,wv0); v(lx0,by0,lz1,wu0,wv0);
                v(lx1,y,lz0,wu0,wv1); v(lx0,y,lz0,wu1,wv1); v(lx0,by0,lz0,wu1,wv0); v(lx1,by0,lz0,wu0,wv0);
                v(lx1,y,lz1,wu0,wv1); v(lx1,y,lz0,wu1,wv1); v(lx1,by0,lz0,wu1,wv0); v(lx1,by0,lz1,wu0,wv0);
                v(lx0,y,lz0,wu0,wv1); v(lx0,y,lz1,wu1,wv1); v(lx0,by0,lz1,wu1,wv0); v(lx0,by0,lz0,wu0,wv0);
            }
            if (isHead && (br + bg + bb < 2.999f || tartan)) {   /* v0.1.153 a coloured bed: the white sheet turned down over the blanket below the pillow */
                int[] wt = tileUv(WOOL, 0);
                float[] fb = dx == 1 ? new float[]{8 / 16f, 0.5625f, 0, 10 / 16f, 0.59f, 1}
                        : dx == -1 ? new float[]{6 / 16f, 0.5625f, 0, 8 / 16f, 0.59f, 1}
                        : dz == 1 ? new float[]{0, 0.5625f, 8 / 16f, 1, 0.59f, 10 / 16f}
                        : new float[]{0, 0.5625f, 6 / 16f, 1, 0.59f, 8 / 16f};
                emitBox(wx, y, wz, fb, wt[0] * T16, wt[1] * T16);
                // the white sheet folds over the edge at the strip and carries on down both sides and the head end, under the pillow
                float lo = 0.16f, hi = 0.59f, o = 0.012f;
                float[][] down = dx == 1 ? new float[][]{{8 / 16f, lo, -o, 1, hi, 0.002f}, {8 / 16f, lo, 0.998f, 1, hi, 1 + o}, {0.998f, lo, -o, 1 + o, hi, 1 + o}}
                        : dx == -1 ? new float[][]{{0, lo, -o, 8 / 16f, hi, 0.002f}, {0, lo, 0.998f, 8 / 16f, hi, 1 + o}, {-o, lo, -o, 0.002f, hi, 1 + o}}
                        : dz == 1 ? new float[][]{{-o, lo, 8 / 16f, 0.002f, hi, 1}, {0.998f, lo, 8 / 16f, 1 + o, hi, 1}, {-o, lo, 0.998f, 1 + o, hi, 1 + o}}
                        : new float[][]{{-o, lo, 0, 0.002f, hi, 8 / 16f}, {0.998f, lo, 0, 1 + o, hi, 8 / 16f}, {-o, lo, -o, 1 + o, hi, 0.002f}};
                for (float[] dn : down) emitBox(wx, y, wz, dn, wt[0] * T16, wt[1] * T16);
                float[] under = dx == 1 ? new float[]{8 / 16f, 0.5625f, -o, 1 + o, 0.574f, 1 + o} : dx == -1 ? new float[]{-o, 0.5625f, -o, 8 / 16f, 0.574f, 1 + o}
                        : dz == 1 ? new float[]{-o, 0.5625f, 8 / 16f, 1 + o, 0.574f, 1 + o} : new float[]{-o, 0.5625f, -o, 1 + o, 0.574f, 8 / 16f};
                emitBox(wx, y, wz, under, wt[0] * T16, wt[1] * T16);   // and lies flat under the pillow
            }
            if (isHead) {   // visual polish: a plump wool pillow at the head end
                float[] pb = dx == 1 ? new float[]{10 / 16f, 0.5625f, 2 / 16f, 15 / 16f, 0.6875f, 14 / 16f}
                        : dx == -1 ? new float[]{1 / 16f, 0.5625f, 2 / 16f, 6 / 16f, 0.6875f, 14 / 16f}
                        : dz == 1 ? new float[]{2 / 16f, 0.5625f, 10 / 16f, 14 / 16f, 0.6875f, 15 / 16f}
                        : new float[]{2 / 16f, 0.5625f, 1 / 16f, 14 / 16f, 0.6875f, 6 / 16f};
                int[] wt = tileUv(WOOL, 0);
                emitBox(wx, y, wz, pb, wt[0] * T16, wt[1] * T16);
            }
            return;
        }
        if (b == DOOR_CLOSED || b == DOOR_OPEN) {
            byte belowDoor = (y > 0) ? snap.getLocal(lx, y - 1, lz) : AIR; int[] duv = MarshintineAtlasExt.tile((belowDoor == DOOR_CLOSED || belowDoor == DOOR_OPEN) ? MarshintineDoorArt.T_TOP : MarshintineDoorArt.T_BOTTOM);   /* v0.1.205 timber boards, not the slate door's iron */
            float u0 = duv[0]/16f, v0 = duv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            float x0 = wx, x1 = b == DOOR_CLOSED ? wx + 1f : wx + 0.18f, z0 = wz, z1 = b == DOOR_CLOSED ? wz + 0.18f : wz + 1f;
            col(0.95f, 0.90f, 0.85f);
            v(x0,y,z1,u0,v1); v(x1,y,z1,u1,v1); v(x1,y+1,z1,u1,v0); v(x0,y+1,z1,u0,v0);
            v(x1,y,z0,u0,v1); v(x0,y,z0,u1,v1); v(x0,y+1,z0,u1,v0); v(x1,y+1,z0,u0,v0);
            v(x1,y,z1,u0,v1); v(x1,y,z0,u1,v1); v(x1,y+1,z0,u1,v0); v(x1,y+1,z1,u0,v0);
            v(x0,y,z0,u0,v1); v(x0,y,z1,u1,v1); v(x0,y+1,z1,u1,v0); v(x0,y+1,z0,u0,v0);
            return;
        }
        if (b == ROSE_DUST || b == LEVER_OFF || b == LEVER_ON) {
            int[] duv = tileUv(PLANKS, 0);
            float u0 = duv[0]/16f, v0 = duv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            if (b == ROSE_DUST) col(0.96f, 0.35f, 0.68f); else if (b == LEVER_ON) col(0.96f, 0.45f, 0.71f); else col(0.55f, 0.48f, 0.52f);
            float hTop = (b == ROSE_DUST) ? 0.04f : 0.45f, pad = (b == ROSE_DUST) ? 0.25f : 0.38f;
            v(wx+pad,y+hTop,wz+pad,u0,v0); v(wx+pad,y+hTop,wz+1-pad,u0,v1); v(wx+1-pad,y+hTop,wz+1-pad,u1,v1); v(wx+1-pad,y+hTop,wz+pad,u1,v0);
            return;
        }
        if (b == ENCHANT_TABLE) {
            int[] uT = tileUv(ENCHANT_TABLE, 0), uS = tileUv(ENCHANT_TABLE, 1);
            emitDirectFace(ENCHANT_TABLE, lx, y, lz, 1, 0.50f, uS);
            float u0 = uT[0]/16f, v0 = uT[1]/16f, u1 = u0+1/16f, v1 = v0+1/16f;
            float su0 = uS[0]/16f, sv0 = uS[1]/16f + 0.25f/16f, su1 = su0+1/16f, sv1 = uS[1]/16f + 1/16f;
            float ty = y + 0.75f;
            col(1f, 1f, 1f); v(wx,ty,wz,u0,v0); v(wx,ty,wz+1,u0,v1); v(wx+1,ty,wz+1,u1,v1); v(wx+1,ty,wz,u1,v0);
            col(0.82f, 0.82f, 0.82f);
            v(wx,y,wz+1,su0,sv1); v(wx+1,y,wz+1,su1,sv1); v(wx+1,ty,wz+1,su1,sv0); v(wx,ty,wz+1,su0,sv0);
            v(wx+1,y,wz,su0,sv1); v(wx,y,wz,su1,sv1); v(wx,ty,wz,su1,sv0); v(wx+1,ty,wz,su0,sv0);
            col(0.68f, 0.68f, 0.68f);
            v(wx+1,y,wz+1,su0,sv1); v(wx+1,y,wz,su1,sv1); v(wx+1,ty,wz,su1,sv0); v(wx+1,ty,wz+1,su0,sv0);
            v(wx,y,wz,su0,sv1); v(wx,y,wz+1,su1,sv1); v(wx,ty,wz+1,su1,sv0); v(wx,ty,wz,su0,sv0);
            return;
        }
        if (b == TIMBER_POST) {
            int[] muv = tileUv(PLANKS, 0);
            float u0 = muv[0]/16f, v0 = muv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            float p0 = 0.375f, p1 = 0.625f;
            col(0.85f, 0.85f, 0.85f);
            v(wx+p0,y,wz+p1,u0,v1); v(wx+p1,y,wz+p1,u1,v1); v(wx+p1,y+1,wz+p1,u1,v0); v(wx+p0,y+1,wz+p1,u0,v0);
            v(wx+p1,y,wz+p0,u0,v1); v(wx+p0,y,wz+p0,u1,v1); v(wx+p0,y+1,wz+p0,u1,v0); v(wx+p1,y+1,wz+p0,u0,v0);
            col(0.70f, 0.70f, 0.70f);
            v(wx+p1,y,wz+p1,u0,v1); v(wx+p1,y,wz+p0,u1,v1); v(wx+p1,y+1,wz+p0,u1,v0); v(wx+p1,y+1,wz+p1,u0,v0);
            v(wx+p0,y,wz+p0,u0,v1); v(wx+p0,y,wz+p1,u1,v1); v(wx+p0,y+1,wz+p1,u1,v0); v(wx+p0,y+1,wz+p0,u0,v0);
            return;
        }
        if (b == LANTERN) {   /* v0.1.205 the old lantern (in every structure) is drawn as the new Iron Lantern, and swings where it hangs */
            byte belowL = snap.getLocal(lx, y - 1, lz);
            boolean hanging = OCCLUDER[snap.getLocal(lx, y + 1, lz) & 0xFF] && (belowL == AIR || belowL == WATER);
            if (hanging) { MarshintineSwingLanterns.found(wx, y, wz, MarshintineLanterns.IRON_LANTERN, MarshintineLanterns.HANGING); return; }
            emitParts(wx, y, wz, MarshintineLanterns.IRON_LANTERN, 0);
            return;
        }
        if (b == SIGNPOST || MarshintineSigns.isWallSign(b)) {   // v0.1.5: a board (on a post, or against its wall)
            int[] puv = tileUv(b, 1);
            float u0 = puv[0] / 16f, v0 = puv[1] / 16f;
            if (b == SIGNPOST) emitBox(wx, y, wz, new float[]{0.44f, 0f, 0.44f, 0.56f, 0.5f, 0.56f}, u0, v0);
            emitBox(wx, y, wz, MarshintineSigns.board(b), u0, v0);
            return;
        }
        if (b == CAMPFIRE) {   /* v0.1.185 a real campfire: a ring of fieldstones, a bed of embers, logs laid crosswise and the flames */
            int[] st = tileUv((byte) 171, 0), bark = tileUv((byte) 4, 1), end = tileUv((byte) 4, 0), em = tileUv((byte) 39, 0), fuv = tileUv(CAMPFIRE, 0);
            for (int i = 0; i < 9; i++) {   // the stones, each a little different
                double ang = i * Math.PI * 2 / 9 + 0.2;
                float cx = 0.5f + (float) Math.cos(ang) * 0.4f, cz = 0.5f + (float) Math.sin(ang) * 0.4f, hw = 0.075f + 0.02f * ((i * 7) % 3), hh = 0.09f + 0.035f * ((i * 5) % 3);
                float sh = 0.72f + 0.08f * ((i * 3) % 4);
                emitBoxTint(wx, y, wz, new float[]{cx - hw, 0f, cz - hw * 0.9f, cx + hw, hh, cz + hw * 0.9f}, st[0] / 16f, st[1] / 16f, sh, sh, sh * 1.02f);
                emitBoxTint(wx, y, wz, new float[]{cx - hw * 0.65f, hh, cz - hw * 0.6f, cx + hw * 0.65f, hh + 0.03f, cz + hw * 0.6f}, st[0] / 16f, st[1] / 16f, sh * 1.08f, sh * 1.08f, sh * 1.1f);
            }
            emitBoxTint(wx, y, wz, new float[]{0.2f, 0f, 0.2f, 0.8f, 0.05f, 0.8f}, em[0] / 16f, em[1] / 16f, 1f, 0.72f, 0.5f);      // the embers
            emitBoxTint(wx, y, wz, new float[]{0.3f, 0.05f, 0.3f, 0.7f, 0.08f, 0.7f}, em[0] / 16f, em[1] / 16f, 1f, 0.85f, 0.6f);
            for (float z : new float[]{0.33f, 0.67f}) {   // the lower logs, along x, their ends cut and their middles charred
                emitBoxTint(wx, y, wz, new float[]{0.1f, 0.04f, z - 0.075f, 0.9f, 0.19f, z + 0.075f}, bark[0] / 16f, bark[1] / 16f, 0.78f, 0.66f, 0.56f);
                emitBoxTint(wx, y, wz, new float[]{0.36f, 0.185f, z - 0.06f, 0.64f, 0.2f, z + 0.06f}, em[0] / 16f, em[1] / 16f, 0.45f, 0.3f, 0.25f);
                emitBoxTint(wx, y, wz, new float[]{0.08f, 0.05f, z - 0.065f, 0.1f, 0.18f, z + 0.065f}, end[0] / 16f, end[1] / 16f, 0.95f, 0.88f, 0.78f);
                emitBoxTint(wx, y, wz, new float[]{0.9f, 0.05f, z - 0.065f, 0.92f, 0.18f, z + 0.065f}, end[0] / 16f, end[1] / 16f, 0.95f, 0.88f, 0.78f);
            }
            for (float x : new float[]{0.34f, 0.66f}) {   // the upper logs, along z
                emitBoxTint(wx, y, wz, new float[]{x - 0.07f, 0.17f, 0.12f, x + 0.07f, 0.31f, 0.88f}, bark[0] / 16f, bark[1] / 16f, 0.74f, 0.62f, 0.52f);
                emitBoxTint(wx, y, wz, new float[]{x - 0.055f, 0.305f, 0.38f, x + 0.055f, 0.32f, 0.62f}, em[0] / 16f, em[1] / 16f, 0.42f, 0.28f, 0.24f);
                emitBoxTint(wx, y, wz, new float[]{x - 0.06f, 0.18f, 0.1f, x + 0.06f, 0.3f, 0.12f}, end[0] / 16f, end[1] / 16f, 0.95f, 0.88f, 0.78f);
                emitBoxTint(wx, y, wz, new float[]{x - 0.06f, 0.18f, 0.88f, x + 0.06f, 0.3f, 0.9f}, end[0] / 16f, end[1] / 16f, 0.95f, 0.88f, 0.78f);
            }
            int[] fire = MarshintineAtlasExt.tile(MarshintineLarder.T_FIRE);   // the flames: soft licking tongues on crossed planes, turned so they look full from every side
            col(1f, 1f, 1f); crossSprite(wx + 0.5f, y + 0.06f, wz + 0.5f, 0.34f, 1.0f, fire[0], fire[1]);   // two crossed planes of flame, as the classic campfire
            return;
        }
        if (b == LADDER || b == WOODEN_LADDER) {   // v0.1.5: one quad 0.05 off the wall that holds it, seen from both sides
            int[] uv = tileUv(b, 0);
            float u0 = uv[0]/16f, v0 = uv[1]/16f, u1 = u0+1f/16f, v1 = v0+1f/16f;
            float[][] q = MarshintineConnectShapes.ladderQuad(MarshintineConnectShapes.ladderFacing((x, yy, z) -> snap.getLocal(x, yy, z), lx, y, lz));
            col(0.95f, 0.95f, 0.95f);
            v(wx+q[0][0],y+q[0][1],wz+q[0][2],u0,v1); v(wx+q[1][0],y+q[1][1],wz+q[1][2],u1,v1); v(wx+q[2][0],y+q[2][1],wz+q[2][2],u1,v0); v(wx+q[3][0],y+q[3][1],wz+q[3][2],u0,v0);
            v(wx+q[1][0],y+q[1][1],wz+q[1][2],u1,v1); v(wx+q[0][0],y+q[0][1],wz+q[0][2],u0,v1); v(wx+q[3][0],y+q[3][1],wz+q[3][2],u0,v0); v(wx+q[2][0],y+q[2][1],wz+q[2][2],u1,v0);
            return;
        }
        if (b == FENCE_GATE || b == FENCE_GATE_OPEN || b == GLASS_PANE) {
            int[] uv = tileUv(b, 0);
            float u0 = uv[0]/16f, v0 = uv[1]/16f, u1 = u0+1f/16f, v1 = v0+1f/16f;
            float x0 = (b == FENCE_GATE_OPEN ? wx : wx + 0.44f);
            float x1 = (b == FENCE_GATE_OPEN ? wx + 0.14f : wx + 0.56f);
            float z0 = wz;
            float z1 = wz + 1f;
            col(0.95f, 0.95f, 0.95f);
            v(x0,y,z1,u0,v1); v(x1,y,z1,u1,v1); v(x1,y+1,z1,u1,v0); v(x0,y+1,z1,u0,v0);
            v(x1,y,z0,u0,v1); v(x0,y,z0,u1,v1); v(x0,y+1,z0,u1,v0); v(x1,y+1,z0,u0,v0);
            v(x1,y,z1,u0,v1); v(x1,y,z0,u1,v1); v(x1,y+1,z0,u1,v0); v(x1,y+1,z1,u0,v0);
            v(x0,y,z0,u0,v1); v(x0,y,z1,u1,v1); v(x0,y+1,z1,u1,v0); v(x0,y+1,z0,u0,v0);
            return;
        }
        if (MarshintineConnectShapes.isCake(b)) {   // v0.1.5: cake, shrinking one slice at a time
            float[] bx = MarshintineConnectShapes.cakeBox(b);
            int[] top = tileUv(b, 0), side = tileUv(b, 1);
            float x0 = wx + bx[0], x1 = wx + bx[3], z0 = wz + bx[2], z1 = wz + bx[5], y1 = y + bx[4];
            float t = 1f / 16f, tu = top[0] / 16f, tv = top[1] / 16f, su = side[0] / 16f, sv = side[1] / 16f, iu = 14 / 16f, iv = 0f;
            col(1f, 1f, 1f);
            v(x0,y1,z0,tu+bx[0]*t,tv+bx[2]*t); v(x0,y1,z1,tu+bx[0]*t,tv+bx[5]*t); v(x1,y1,z1,tu+bx[3]*t,tv+bx[5]*t); v(x1,y1,z0,tu+bx[3]*t,tv+bx[2]*t);
            col(0.62f, 0.60f, 0.58f);
            v(x0,y,z1,su,sv+t); v(x0,y,z0,su,sv); v(x1,y,z0,su+t,sv); v(x1,y,z1,su+t,sv+t);
            float hi = sv + t;   // the side tile is squashed to the cake's half height
            col(0.86f, 0.84f, 0.82f);
            v(x0,y,z1,su+bx[0]*t,hi); v(x1,y,z1,su+bx[3]*t,hi); v(x1,y1,z1,su+bx[3]*t,sv); v(x0,y1,z1,su+bx[0]*t,sv);
            v(x1,y,z0,su+bx[0]*t,hi); v(x0,y,z0,su+bx[3]*t,hi); v(x0,y1,z0,su+bx[3]*t,sv); v(x1,y1,z0,su+bx[0]*t,sv);
            col(0.74f, 0.72f, 0.70f);
            v(x1,y,z1,su+bx[2]*t,hi); v(x1,y,z0,su+bx[5]*t,hi); v(x1,y1,z0,su+bx[5]*t,sv); v(x1,y1,z1,su+bx[2]*t,sv);
            boolean cut = MarshintineConnectShapes.cakeSlices(b) < 7;
            float wu = cut ? iu : su, wv = cut ? iv : sv;   // a cut face shows the sponge and jam inside
            v(x0,y,z0,wu+bx[2]*t,wv+t); v(x0,y,z1,wu+bx[5]*t,wv+t); v(x0,y1,z1,wu+bx[5]*t,wv); v(x0,y1,z0,wu+bx[2]*t,wv);
            // visual polish: a crown of plump berries on the icing (only on the part of the cake that is left)
            float cu = tu + 1.5f * t / 16f, cv = tv + 1.5f * t / 16f;
            for (float[] be : CAKE_BERRIES) if (be[0] / 16f >= bx[0] + 0.5f / 16f)
                tintCube(wx + be[0] / 16f, y1, wz + be[1] / 16f, wx + (be[0] + 2) / 16f, y1 + 2 / 16f, wz + (be[1] + 2) / 16f, 0.78f, 0.12f, 0.22f, cu, cv);
            return;
        }
        if (MarshintineConnectShapes.isGrate(b)) {   // visual polish: thin iron bars joined to their neighbours
            int[] suv = tileUv(b, 1);
            for (float[] bx : MarshintineConnectShapes.boxes(b, (x, yy, z) -> snap.getLocal(x, yy, z), lx, y, lz)) emitBox(wx, y, wz, bx, suv[0] / 16f, suv[1] / 16f);
            return;
        }
        if (b == SLATE_WALL || b == TIMBER_FENCE || b == OLD_FENCE) {   // v0.1.5: posts with arms toward their neighbours
            int[] suv = tileUv(b, 1);
            float u0 = suv[0] / 16f, v0 = suv[1] / 16f;
            for (float[] bx : MarshintineConnectShapes.boxes(b, (x, yy, z) -> snap.getLocal(x, yy, z), lx, y, lz)) emitBox(wx, y, wz, bx, u0, v0);
            return;
        }
        if (b == TIMBER_SLAB || b == COBBLE_SLAB) {
            int[] suv = tileUv(b, 1);
            float u0 = suv[0] / 16f, v0 = suv[1] / 16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            boolean slab = b == TIMBER_SLAB || b == COBBLE_SLAB;
            float pad = 0f;
            float hTop = slab ? 0.50f : 1.0f;
            if (slab) { // the underside, seen from the water or a drop below
                col(0.62f, 0.60f, 0.58f);
                v(wx,y,wz+1,u0,v1); v(wx,y,wz,u0,v0); v(wx+1,y,wz,u1,v0); v(wx+1,y,wz+1,u1,v1);
            }
            col(0.94f, 0.92f, 0.90f);
            v(wx+pad,y+hTop,wz+pad,u0,v0); v(wx+pad,y+hTop,wz+1-pad,u0,v1); v(wx+1-pad,y+hTop,wz+1-pad,u1,v1); v(wx+1-pad,y+hTop,wz+pad,u1,v0);
            col(0.82f, 0.80f, 0.78f);
            v(wx+pad,y,wz+1-pad,u0,v1); v(wx+1-pad,y,wz+1-pad,u1,v1); v(wx+1-pad,y+hTop,wz+1-pad,u1,v0); v(wx+pad,y+hTop,wz+1-pad,u0,v0);
            v(wx+1-pad,y,wz+pad,u0,v1); v(wx+pad,y,wz+pad,u1,v1); v(wx+pad,y+hTop,wz+pad,u1,v0); v(wx+1-pad,y+hTop,wz+pad,u0,v0);
            col(0.70f, 0.68f, 0.66f);
            v(wx+1-pad,y,wz+1-pad,u0,v1); v(wx+1-pad,y,wz+pad,u1,v1); v(wx+1-pad,y+hTop,wz+pad,u1,v0); v(wx+1-pad,y+hTop,wz+1-pad,u0,v0);
            v(wx+pad,y,wz+pad,u0,v1); v(wx+pad,y,wz+1-pad,u1,v1); v(wx+pad,y+hTop,wz+1-pad,u1,v0); v(wx+pad,y+hTop,wz+pad,u0,v0);
            return;
        }
        if (b == STOOL || b == PAPER_LANTERN) {
            int[] tuv = tileUv(b, 0);
            float u0 = tuv[0] / 16f, v0 = tuv[1] / 16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            float p0 = (b == STOOL) ? 0.22f : 0.28f, p1 = 1f - p0;
            float y0 = (b == STOOL) ? y : y + 0.12f, y1 = (b == STOOL) ? y + 0.50f : y + 0.88f;
            col(1f, 0.95f, 0.98f);
            v(wx+p0,y1,wz+p0,u0,v0); v(wx+p0,y1,wz+p1,u0,v1); v(wx+p1,y1,wz+p1,u1,v1); v(wx+p1,y1,wz+p0,u1,v0);
            col(0.86f, 0.82f, 0.85f);
            v(wx+p0,y0,wz+p1,u0,v1); v(wx+p1,y0,wz+p1,u1,v1); v(wx+p1,y1,wz+p1,u1,v0); v(wx+p0,y1,wz+p1,u0,v0);
            v(wx+p1,y0,wz+p0,u0,v1); v(wx+p0,y0,wz+p0,u1,v1); v(wx+p0,y1,wz+p0,u1,v0); v(wx+p1,y1,wz+p0,u0,v0);
            v(wx+p1,y0,wz+p1,u0,v1); v(wx+p1,y0,wz+p0,u1,v1); v(wx+p1,y1,wz+p0,u1,v0); v(wx+p1,y1,wz+p1,u0,v0);
            v(wx+p0,y0,wz+p0,u0,v1); v(wx+p0,y0,wz+p1,u1,v1); v(wx+p0,y1,wz+p1,u1,v0); v(wx+p0,y1,wz+p0,u0,v0);
            return;
        }
        if (b == HOLLOW_LOG) {
            int[] huv = tileUv(HOLLOW_LOG, 1);
            int[] hiv = tileUv(PLANKS, 0);
            float u0 = huv[0]/16f, v0 = huv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f, t = 0.14f;
            col(0.84f, 0.84f, 0.84f);
            v(wx,y,wz+1,u0,v1); v(wx+1,y,wz+1,u1,v1); v(wx+1,y+1,wz+1,u1,v0); v(wx,y+1,wz+1,u0,v0);
            v(wx+1,y,wz,u0,v1); v(wx,y,wz,u1,v1); v(wx,y+1,wz,u1,v0); v(wx+1,y+1,wz,u0,v0);
            col(0.70f, 0.70f, 0.70f);
            v(wx+1,y,wz+1,u0,v1); v(wx+1,y,wz,u1,v1); v(wx+1,y+1,wz,u1,v0); v(wx+1,y+1,wz+1,u0,v0);
            v(wx,y,wz,u0,v1); v(wx,y,wz+1,u1,v1); v(wx,y+1,wz+1,u1,v0); v(wx,y+1,wz,u0,v0);
            float wu0 = hiv[0]/16f, wv0 = hiv[1]/16f, wu1 = wu0 + 1f/16f, wv1 = wv0 + 1f/16f;
            col(0.58f, 0.54f, 0.48f);
            v(wx+t,y+t,wz+t,wu0,wv0); v(wx+t,y+t,wz+1-t,wu0,wv1); v(wx+1-t,y+t,wz+1-t,wu1,wv1); v(wx+1-t,y+t,wz+t,wu1,wv0);
            v(wx+t,y+1-t,wz+1-t,wu0,wv0); v(wx+t,y+1-t,wz+t,wu0,wv1); v(wx+1-t,y+1-t,wz+t,wu1,wv1); v(wx+1-t,y+1-t,wz+1-t,wu1,wv0);
            return;
        }
        if (b == TINY_POTATO) {
            int[] puv = tileUv(TINY_POTATO, 0);
            float u0 = puv[0]/16f, v0 = puv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            float p0 = 0.34f, p1 = 0.66f, hTop = 0.44f;
            col(0.88f, 0.72f, 0.44f);
            v(wx+p0,y+hTop,wz+p0,u0,v0); v(wx+p0,y+hTop,wz+p1,u0,v1); v(wx+p1,y+hTop,wz+p1,u1,v1); v(wx+p1,y+hTop,wz+p0,u1,v0);
            col(0.80f, 0.64f, 0.38f);
            v(wx+p0,y,wz+p1,u0,v1); v(wx+p1,y,wz+p1,u1,v1); v(wx+p1,y+hTop,wz+p1,u1,v0); v(wx+p0,y+hTop,wz+p1,u0,v0);
            v(wx+p1,y,wz+p0,u0,v1); v(wx+p0,y,wz+p0,u1,v1); v(wx+p0,y+hTop,wz+p0,u1,v0); v(wx+p1,y+hTop,wz+p0,u0,v0);
            v(wx+p1,y,wz+p1,u0,v1); v(wx+p1,y,wz+p0,u1,v1); v(wx+p1,y+hTop,wz+p0,u1,v0); v(wx+p1,y+hTop,wz+p1,u0,v0);
            v(wx+p0,y,wz+p0,u0,v1); v(wx+p0,y,wz+p1,u1,v1); v(wx+p0,y+hTop,wz+p1,u1,v0); v(wx+p0,y+hTop,wz+p0,u0,v0);
            return;
        }
        if (b == VERTICAL_SLAB || b == TIMBER_STAIRS) {
            int[] vuv = tileUv(b, 0);
            float u0 = vuv[0]/16f, v0 = vuv[1]/16f, u1 = u0 + 1f/16f, v1 = v0 + 1f/16f;
            float x1 = (b == VERTICAL_SLAB) ? wx + 0.5f : wx + 1.0f;
            float yTop1 = (b == TIMBER_STAIRS) ? y + 0.5f : y + 1.0f;
            col(0.95f, 0.92f, 0.88f);
            v(wx,yTop1,wz,u0,v0); v(wx,yTop1,wz+1,u0,v1); v(x1,yTop1,wz+1,u1,v1); v(x1,yTop1,wz,u1,v0);
            col(0.82f, 0.80f, 0.76f);
            v(wx,y,wz+1,u0,v1); v(x1,y,wz+1,u1,v1); v(x1,yTop1,wz+1,u1,v0); v(wx,yTop1,wz+1,u0,v0);
            v(x1,y,wz,u0,v1); v(wx,y,wz,u1,v1); v(wx,yTop1,wz,u1,v0); v(x1,yTop1,wz,u0,v0);
            col(0.70f, 0.68f, 0.64f);
            v(x1,y,wz+1,u0,v1); v(x1,y,wz,u1,v1); v(x1,yTop1,wz,u1,v0); v(x1,yTop1,wz+1,u0,v0);
            v(wx,y,wz,u0,v1); v(wx,y,wz+1,u1,v1); v(wx,yTop1,wz+1,u1,v0); v(wx,yTop1,wz,u0,v0);
            if (b == TIMBER_STAIRS) {
                col(0.95f, 0.92f, 0.88f); v(wx+0.5f,y+1f,wz,u0,v0); v(wx+0.5f,y+1f,wz+1,u0,v1); v(wx+1f,y+1f,wz+1,u1,v1); v(wx+1f,y+1f,wz,u1,v0);
                col(0.72f, 0.70f, 0.66f); v(wx+0.5f,y+0.5f,wz,u0,v1); v(wx+0.5f,y+0.5f,wz+1,u1,v1); v(wx+0.5f,y+1f,wz+1,u1,v0); v(wx+0.5f,y+1f,wz,u0,v0);
            }
        }
    }

    /** Atlas tile lookup delegated to the single shared atlas map. */
    /**
     * Highland Lantern: a 6 x 7 x 6 pixel cuboid textured with the lantern face (atlas 14,10). When a solid
     * block is above and air below it hangs: the body is raised and a chain (centre strip of tile 13,9)
     * runs up to the ceiling.
     */
    private void emitLantern(int lx, int y, int lz, int wx, int wz) {
        final float px = 1f / 16f;
        // Sub-regions of the lantern tile (14,10): its opaque art spans u 4..12 and v 0..12 (sixteenths).
        // Sides take only the glass cage below the striped header, so no cap stripes repeat around the body;
        // the lid and base take the same square of cage (dark frame round a bright centre), tinted to metal,
        // which reads as a concentric trim instead of stripes.
        final float bodyU0 = (14f + 4.5f / 16f) / 16f, bodyU1 = (14f + 11.5f / 16f) / 16f;
        final float bodyV0 = (10f + 4.5f / 16f) / 16f, bodyV1 = (10f + 11.75f / 16f) / 16f;
        final float capU0 = (14f + 4.25f / 16f) / 16f, capU1 = (14f + 11.75f / 16f) / 16f;
        final float capV0 = (10f + 4.5f / 16f) / 16f, capV1 = (10f + 11.75f / 16f) / 16f;
        byte belowL = snap.getLocal(lx, y - 1, lz);
        boolean hanging = OCCLUDER[snap.getLocal(lx, y + 1, lz) & 0xFF] && (belowL == AIR || belowL == WATER);
        float x0 = wx + 5 * px, x1 = wx + 11 * px, z0 = wz + 5 * px, z1 = wz + 11 * px;
        float y0 = hanging ? y + 5 * px : y, y1 = y0 + 7 * px;
        col(1f, 0.97f, 0.92f);
        // sides
        v(x0,y0,z1,bodyU0,bodyV1); v(x1,y0,z1,bodyU1,bodyV1); v(x1,y1,z1,bodyU1,bodyV0); v(x0,y1,z1,bodyU0,bodyV0);
        v(x1,y0,z0,bodyU0,bodyV1); v(x0,y0,z0,bodyU1,bodyV1); v(x0,y1,z0,bodyU1,bodyV0); v(x1,y1,z0,bodyU0,bodyV0);
        v(x1,y0,z1,bodyU0,bodyV1); v(x1,y0,z0,bodyU1,bodyV1); v(x1,y1,z0,bodyU1,bodyV0); v(x1,y1,z1,bodyU0,bodyV0);
        v(x0,y0,z0,bodyU0,bodyV1); v(x0,y0,z1,bodyU1,bodyV1); v(x0,y1,z1,bodyU1,bodyV0); v(x0,y1,z0,bodyU0,bodyV0);
        // lid and base: square cap region, darkened to the frame's metal colour
        col(0.62f, 0.54f, 0.46f);
        v(x0,y1,z0,capU0,capV0); v(x0,y1,z1,capU0,capV1); v(x1,y1,z1,capU1,capV1); v(x1,y1,z0,capU1,capV0);
        v(x0,y0,z1,capU0,capV0); v(x0,y0,z0,capU0,capV1); v(x1,y0,z0,capU1,capV1); v(x1,y0,z1,capU1,capV0);
        // chain (two crossed thin quads) or a small top handle
        float topY = hanging ? y + 1f : y1 + 2 * px;
        float cu0 = (13f + 0.45f) / 16f, cu1 = (13f + 0.55f) / 16f, cv0 = 9.02f / 16f, cv1 = 9.40f / 16f;
        float cx = wx + 0.5f, cz = wz + 0.5f, hw = 1.0f * px;
        col(0.85f, 0.85f, 0.85f);
        v(cx-hw,y1,cz,cu0,cv1); v(cx+hw,y1,cz,cu1,cv1); v(cx+hw,topY,cz,cu1,cv0); v(cx-hw,topY,cz,cu0,cv0);
        v(cx+hw,y1,cz,cu0,cv1); v(cx-hw,y1,cz,cu1,cv1); v(cx-hw,topY,cz,cu1,cv0); v(cx+hw,topY,cz,cu0,cv0);
        v(cx,y1,cz-hw,cu0,cv1); v(cx,y1,cz+hw,cu1,cv1); v(cx,topY,cz+hw,cu1,cv0); v(cx,topY,cz-hw,cu0,cv0);
        v(cx,y1,cz+hw,cu0,cv1); v(cx,y1,cz-hw,cu1,cv1); v(cx,topY,cz-hw,cu1,cv0); v(cx,topY,cz+hw,cu0,cv0);
    }

    /**
     * Glow lichen grows flat on whichever solid faces surround it: one thin quad 0.04 blocks off each wall,
     * floor or ceiling it touches. Returns false when nothing solid is next to it (it then draws as a sprite).
     */
    private boolean emitLichen(int lx, int y, int lz, int wx, int wz) {
        int[] uv = tileUv(GLOW_LICHEN, 0);
        float u0 = uv[0] / 16f, v0 = uv[1] / 16f, u1 = u0 + 1f / 16f, v1 = v0 + 1f / 16f;
        final float o = 0.04f;
        boolean any = false;
        col(1f, 1f, 1f);
        if (OCCLUDER[snap.getLocal(lx + 1, y, lz) & 0xFF]) { any = true; float x = wx + 1 - o;
            v(x,y,wz,u0,v1); v(x,y,wz+1,u1,v1); v(x,y+1,wz+1,u1,v0); v(x,y+1,wz,u0,v0); }
        if (OCCLUDER[snap.getLocal(lx - 1, y, lz) & 0xFF]) { any = true; float x = wx + o;
            v(x,y,wz+1,u0,v1); v(x,y,wz,u1,v1); v(x,y+1,wz,u1,v0); v(x,y+1,wz+1,u0,v0); }
        if (OCCLUDER[snap.getLocal(lx, y, lz + 1) & 0xFF]) { any = true; float z = wz + 1 - o;
            v(wx+1,y,z,u0,v1); v(wx,y,z,u1,v1); v(wx,y+1,z,u1,v0); v(wx+1,y+1,z,u0,v0); }
        if (OCCLUDER[snap.getLocal(lx, y, lz - 1) & 0xFF]) { any = true; float z = wz + o;
            v(wx,y,z,u0,v1); v(wx+1,y,z,u1,v1); v(wx+1,y+1,z,u1,v0); v(wx,y+1,z,u0,v0); }
        if (OCCLUDER[snap.getLocal(lx, y - 1, lz) & 0xFF]) { any = true; float yy = y + o;
            v(wx,yy,wz,u0,v0); v(wx,yy,wz+1,u0,v1); v(wx+1,yy,wz+1,u1,v1); v(wx+1,yy,wz,u1,v0); }
        if (OCCLUDER[snap.getLocal(lx, y + 1, lz) & 0xFF]) { any = true; float yy = y + 1 - o;
            v(wx,yy,wz+1,u0,v1); v(wx,yy,wz,u0,v0); v(wx+1,yy,wz,u1,v0); v(wx+1,yy,wz+1,u1,v1); }
        return any;
    }

    /** v0.1.49: face tiles are looked up once per block id and face kind in each build (the data files can't change mid-build). */
    private final int[][] tileCache = new int[256 * 3][];
    private int[] tileUv(byte b, int fg) {
        int k = (b & 0xFF) * 3 + fg;
        if (!FAST) return MarshintineAtlasMap.terrainTile(b & 0xFF, fg);
        int[] t = tileCache[k];
        if (t == null) tileCache[k] = t = MarshintineAtlasMap.terrainTile(b & 0xFF, fg);
        return t;
    }

    // ------------------------------------------------------------------------------------------
    // v0.1.13 Highland architecture: roofs, stained panes, chandeliers and sconces, frames and racks,
    // battlements and armor stand bases (see MarshintineDecor for the states)
    // ------------------------------------------------------------------------------------------

    private final MarshintineDecor.Cells snapCells = new MarshintineDecor.Cells() {
        public int id(int x, int y, int z) { return snap.getLocal(x, y, z) & 0xFF; }
        public int meta(int x, int y, int z) { return snap.metaLocal(x, y, z); }
    };

    /** Draws a v0.1.13 decor state; false when (b, meta) is not one of them. */
    private boolean emitDecor(int lx, int y, int lz, int wx, int wz, int b) {
        int m = snap.metaLocal(lx, y, lz);
        // v0.1.14: gorse, bluebells and thistles; rose crystal, marshdust and corundum buds and clusters; golden leaf litter
        if ((b == ROSE_FLOWER || b == CORUNDUM_CLUSTER) && m != 0) {
            int[] t = MarshintineStates114.spriteTile(b, m);
            if (t != null) {
                col(1f, 1f, 1f);
                if (b == ROSE_FLOWER && MarshintineFarm.isCropMeta(m)) { crossSprite(wx + 0.5f, y, wz + 0.5f, 0.47f, 1.0f, t[0], t[1]); }   // v0.1.71 crops fill their block
                else if (b == ROSE_FLOWER) crossSprite(wx + 0.5f, y, wz + 0.5f, 0.36f, 0.92f, t[0], t[1]);
                else {
                    float h = MarshintineStates114.clusterHeight(m), hw = 0.18f + 0.26f * h;
                    if (MarshintineStates114.clusterHanging(m)) crossSpriteHanging(wx + 0.5f, y + 1f, wz + 0.5f, hw, h, t[0], t[1]);
                    else crossSprite(wx + 0.5f, y, wz + 0.5f, hw, h, t[0], t[1]);
                }
                return true;
            }
        }
        if (MarshintineStates114.isLitter(b, m)) {
            int[] t = MarshintineAtlasExt2.tile(MarshintineAtlasExt2.T_LEAF_LITTER);
            col(1f, 1f, 1f);
            flat16Top(wx, wz, wx + 1, wz + 1, y + 0.03f, t[0], t[1], (int) (MarshintineNoise.hash(0x4C49L, wx, wz) & 3));
            return true;
        }
        if (b == TIMBER_STAIRS && (m & MarshintineDecor.ROOF) != 0) { emitRoof(lx, y, lz, wx, wz, m); return true; }
        if (b == GLASS_PANE) { emitPane(lx, y, lz, wx, wz, b, m); return true; }
        if (b == LANTERN && MarshintineDecor.lampKind(m) != 0) { emitLamp(wx, y, wz, m); return true; }
        if (b == MarshintineNewBlocks.LILY_PAD && MarshintineDecor.mountKind(b, m) != 0) { emitMount(wx, y, wz, m); return true; }
        if (b == MarshintineNewBlocks.STANDING_STONE && MarshintineNaturalSlabs.isMeta(m)) { emitNaturalSlab(lx, y, lz, wx, wz, m); return true; }   /* v0.1.155 */
        if (b == MarshintineNewBlocks.STANDING_STONE && m == MarshintineMasonry.S_CARVED) {   /* v0.1.160 */
            MarshintineMasonry.Carve cv = MarshintineMasonry.get(wx, y, wz);
            MarshintineFlatBlocks.Def fd = cv != null && cv.mat > 255 ? MarshintineFlatBlocks.get(cv.mat) : null;
            seeThrough = fd != null && fd.translucent();   /* v0.1.172 glass stairs and the like draw see-through */
            try { emitCarved(lx, y, lz, wx, wz); } finally { seeThrough = false; }
            return true;
        }
        if (b == MarshintineNewBlocks.STANDING_STONE && m >= MarshintineMasonry.S_MASON_BENCH && m <= MarshintineMasonry.S_JOINER_BENCH + 3) { emitBench(wx, y, wz, m >= MarshintineMasonry.S_JOINER_BENCH, (m - MarshintineMasonry.S_MASON_BENCH) & 3); return true; }
        if (b == MarshintineNewBlocks.STANDING_STONE && m >= MarshintineDecor.SHAPE_BANNER_FOOT && m <= MarshintineDecor.SHAPE_WALL_BANNER) return true;   /* v0.1.153 the banner itself is drawn with the display blocks */
        if (b == MarshintineNewBlocks.STANDING_STONE && m >= MarshintineDecor.SHAPE_LOOM && m <= MarshintineDecor.SHAPE_LOOM + 3) { emitLoom(wx, y, wz, m - MarshintineDecor.SHAPE_LOOM); return true; }
        if (b == MarshintineNewBlocks.STANDING_STONE && m >= MarshintineDecor.SHAPE_SMITHING && m <= MarshintineDecor.SHAPE_SMITHING + 3) { emitSmithing(wx, y, wz, m - MarshintineDecor.SHAPE_SMITHING); return true; }
        if (b == MarshintineNewBlocks.STANDING_STONE && m >= MarshintineDecor.SHAPE_BATTLEMENT && m <= MarshintineDecor.SHAPE_COFFER) {
            if (m == MarshintineDecor.SHAPE_BATTLEMENT) {
                int[] t = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_BATTLE);
                emitBox(wx, y, wz, new float[]{0, 0, 0, 1, 0.5f, 1}, t[0] * T16, t[1] * T16);
                emitBox(wx, y, wz, new float[]{3 / 16f, 0.5f, 3 / 16f, 13 / 16f, 1, 13 / 16f}, t[0] * T16, t[1] * T16);
            } else if (m == MarshintineDecor.SHAPE_COFFER) {   // a squat carved chest with a glowing lid seam
                int[] s = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_COFFER_SIDE), tp = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_COFFER_TOP);
                emitBox(wx, y, wz, new float[]{1 / 16f, 0, 1 / 16f, 15 / 16f, 14 / 16f, 15 / 16f}, s[0] * T16, s[1] * T16);
                col(1f, 1f, 1f); flat16Top(wx + 1 / 16f, wz + 1 / 16f, wx + 15 / 16f, wz + 15 / 16f, y + 14 / 16f + 0.003f, tp[0], tp[1], 0);
            } else if (m == MarshintineDecor.SHAPE_STAND_FOOT) {
                int[] t = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_STAND_BASE);
                emitBox(wx, y, wz, new float[]{1 / 16f, 0, 1 / 16f, 15 / 16f, 1 / 16f, 15 / 16f}, t[0] * T16, t[1] * T16);
            }
            return true;   // the mannequin itself is drawn with the display blocks
        }
        return false;
    }

    private void emitRoof(int lx, int y, int lz, int wx, int wz, int m) {
        int[] sh = MarshintineDecor.roofShape(snapCells, lx, y, lz);
        int shape = sh[0], f = MarshintineDecor.roofFacing(m), g = sh[1];
        int[] tile = MarshintineDecor.roofTile(MarshintineDecor.roofMaterial(m));
        float tu = tile[0] * T16, tv = tile[1] * T16;
        float[][] c = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};   // corners (u = x, v = z) in the order the mesher winds top faces
        float[] h = new float[4];
        for (int i = 0; i < 4; i++) h[i] = MarshintineDecor.roofHeight(shape, f, g, c[i][0], c[i][1]);
        int d = 0;   // the diagonal to split along: the crease where both slopes meet (corners where they agree)
        if (shape != MarshintineDecor.STRAIGHT)
            for (int i = 0; i < 4; i++) if (Math.abs(MarshintineDecor.along(f, c[i][0], c[i][1]) - MarshintineDecor.along(g, c[i][0], c[i][1])) < 1e-4f) { d = i; break; }
        for (int tri = 0; tri < 2; tri++) {
            int a = tri == 0 ? d : (d + 2) & 3, bb = (a + 1) & 3, cc = (a + 2) & 3;
            float cu = (c[a][0] + c[bb][0] + c[cc][0]) / 3f, cv = (c[a][1] + c[bb][1] + c[cc][1]) / 3f;
            int gov = f;   // the slope that governs this half sets the shingle courses' direction
            if (shape == MarshintineDecor.OUTER && MarshintineDecor.along(g, cu, cv) < MarshintineDecor.along(f, cu, cv)) gov = g;
            if (shape == MarshintineDecor.INNER && MarshintineDecor.along(g, cu, cv) > MarshintineDecor.along(f, cu, cv)) gov = g;
            col(0.98f, 0.97f, 0.95f);
            int[] idx = {a, bb, cc, cc};
            for (int k : idx) {
                float u = c[k][0], vv = c[k][1];
                float down = 1 - MarshintineDecor.along(gov, u, vv), across = (gov & 1) == 0 ? u : vv;
                v(wx + u, y + h[k], wz + vv, tu + across * T16, tv + down * T16);
            }
        }
        // the four sides, each following the roof line along its edge (a triangle gable, the tall back or nothing)
        int[][] sides = {{3, 0}, {1, 2}, {2, 3}, {0, 1}};   // north (z=0): (1,0)->(0,0); south (z=1): (0,1)->(1,1); east (x=1): (1,1)->(1,0); west (x=0): (0,0)->(0,1)
        float[] shadeOf = {0.80f, 0.80f, 0.64f, 0.64f};
        for (int s = 0; s < 4; s++) {
            int p = sides[s][0], q = sides[s][1];
            if (h[p] < 1e-4f && h[q] < 1e-4f) continue;
            col(shadeOf[s], shadeOf[s] * 0.98f, shadeOf[s] * 0.95f);
            float x0 = wx + c[p][0], z0 = wz + c[p][1], x1 = wx + c[q][0], z1 = wz + c[q][1];
            v(x0, y, z0, tu, tv + T16); v(x1, y, z1, tu + T16, tv + T16);
            v(x1, y + h[q], z1, tu + T16, tv + (1 - h[q]) * T16); v(x0, y + h[p], z0, tu, tv + (1 - h[p]) * T16);
        }
        col(0.52f, 0.50f, 0.48f);   // underside
        v(wx, y, wz + 1, tu, tv + T16); v(wx, y, wz, tu, tv); v(wx + 1, y, wz, tu + T16, tv); v(wx + 1, y, wz + 1, tu + T16, tv + T16);
        if (sh[2] == 1 && (f == 0 || f == 1)) {   // a ridge cap straddling the meeting line (drawn once, by the north/east tile)
            float[] box = f == 0 ? new float[]{0, 0.92f, -1.5f / 16f, 1, 1.07f, 1.5f / 16f} : new float[]{1 - 1.5f / 16f, 0.92f, 0, 1 + 1.5f / 16f, 1.07f, 1};
            emitBox(wx, y, wz, box, tu, tv);
        }
    }

    private void emitPane(int lx, int y, int lz, int wx, int wz, int b, int m) {
        boolean stained = m >= 1 && m <= 5;
        int[] t = stained ? MarshintineAtlasExt.tile(MarshintineAtlasExt.T_STAINED) : tileUv((byte) b, 0);
        float[] tint = stained ? MarshintineDecor.glassTint(m) : new float[]{1, 1, 1};
        if (stained) { translucent.light(opaque.lSky, opaque.lBlk, opaque.lR, opaque.lG, opaque.lB); seeThrough = true; }
        for (float[] bx : MarshintineConnectShapes.boxes(b, (x, yy, z) -> snap.getLocal(x, yy, z), lx, y, lz)) tintBox(wx, y, wz, bx, t[0] * T16, t[1] * T16, tint);
        seeThrough = false;
    }

    /**
     * v0.1.171: a flattened block with a shape of its own: a pane or bars (joined to their neighbours like the pane or grate
     * they stand on) or a half-height slab. See-through ones go to the translucent pass.
     */
    private boolean emitFlatShape(int lx, int y, int lz, int wx, int wz, byte b) {
        int id = snap.extLocal(lx, y, lz);
        if (id == 0) return false;
        MarshintineFlatBlocks.Def d = MarshintineFlatBlocks.get(id);
        if (d == null || d.shape() == MarshintineFlatBlocks.SHAPE_CUBE || d.shape() == MarshintineFlatBlocks.SHAPE_LOG) return false;
        int[] t = MarshintineAtlasExt.tile(d.side());
        if (d.shape() == MarshintineFlatBlocks.SHAPE_SPRITE) { col(1f, 1f, 1f); crossSprite(wx + 0.5f, y, wz + 0.5f, 0.42f, 0.92f, t[0], t[1]); return true; }   /* v0.1.178 saplings */
        if (d.shape() == MarshintineFlatBlocks.SHAPE_CROP) {   /* v0.1.185 the Larder's crops, as 3D plants */
            col(1f, 1f, 1f); hashSprite(wx, y - 1f / 16f, wz, t[0], t[1]);   /* the fine detail as a # of planes, */
            for (float[] p : MarshintineLarder.cropModel(d.id(), wx * 73856093 ^ wz * 19349663)) { int[] pt = MarshintineAtlasExt.tile((int) p[6]); emitBoxTint(wx, y, wz, new float[]{p[0] / 16f, (p[1] - 1) / 16f, p[2] / 16f, p[3] / 16f, (p[4] - 1) / 16f, p[5] / 16f}, pt[0] * T16, pt[1] * T16, p[7], p[8], p[9]); }   /* and the plant's body built solid round it */
            return true;
        }
        if (d.shape() == MarshintineFlatBlocks.SHAPE_CARPET) { emitBoxTint(wx, y, wz, new float[]{0, 0, 0, 1, 1 / 16f, 1}, t[0] * T16, t[1] * T16, 1f, 1f, 1f); return true; }   /* v0.1.179 carpets */
        float tu = t[0] * T16, tv = t[1] * T16;
        if (d.translucent()) { translucent.light(opaque.lSky, opaque.lBlk, opaque.lR, opaque.lG, opaque.lB); seeThrough = true; }
        try {
            if (d.shape() == MarshintineFlatBlocks.SHAPE_DOOR) {   /* v0.1.172 as the Heavy Slate Door, in its own picture */
                int m = snap.metaLocal(lx, y, lz);
                boolean top = (m & MarshintineBlockStates.DOOR_TOP) != 0, open = (m & MarshintineBlockStates.DOOR_OPEN) != 0;
                int f = (m >> 2) & 3; if (open) f = (f + 1) & 3;
                float th = 3 / 16f;
                float[] box = switch (f) { case 0 -> new float[]{0, 0, 0, 1, 1, th}; case 1 -> new float[]{1 - th, 0, 0, 1, 1, 1}; case 2 -> new float[]{0, 0, 1 - th, 1, 1, 1}; default -> new float[]{0, 0, 0, th, 1, 1}; };
                int[] dt = MarshintineAtlasExt.tile(top ? d.top() : d.side());
                emitBox(wx, y, wz, box, dt[0] * T16, dt[1] * T16);
            } else if (d.shape() == MarshintineFlatBlocks.SHAPE_TRAPDOOR) {   /* v0.1.172 as the Trapdoor */
                int m = snap.metaLocal(lx, y, lz);
                boolean open = (m & MarshintineBlockStates.TRAP_OPEN) != 0, top = (m & MarshintineBlockStates.TRAP_TOP) != 0;
                int f = m & 3; float th = 3 / 16f;
                float[] box = !open ? (top ? new float[]{0, 1 - th, 0, 1, 1, 1} : new float[]{0, 0, 0, 1, th, 1})
                        : switch (f) { case 0 -> new float[]{0, 0, 0, 1, 1, th}; case 1 -> new float[]{1 - th, 0, 0, 1, 1, 1}; case 2 -> new float[]{0, 0, 1 - th, 1, 1, 1}; default -> new float[]{0, 0, 0, th, 1, 1}; };
                emitBox(wx, y, wz, box, tu, tv);
            } else if (d.shape() == MarshintineFlatBlocks.SHAPE_SLAB) {
                boolean glassBelow = snap.getLocal(lx, y - 1, lz) == CLEAR_GLASS && d.translucent();
                emitBox(wx, y, wz, new float[]{0, glassBelow ? 0.001f : 0, 0, 1, 0.5f, 1}, tu, tv);
            } else {
                int host = d.carrier() & 0xFF;
                for (float[] bx : MarshintineConnectShapes.boxes(host, (x, yy, z) -> snap.getLocal(x, yy, z), lx, y, lz)) emitBox(wx, y, wz, bx, tu, tv);
            }
        } finally { seeThrough = false; }
        return true;
    }

    /** A textured box tinted one colour (stained panes): like emitBox, with the colour multiplied in. */
    private void tintBox(int wx, int y, int wz, float[] b, float tu, float tv, float[] k) {
        float x0 = wx + b[0], y0 = y + b[1], z0 = wz + b[2], x1 = wx + b[3], y1 = y + b[4], z1 = wz + b[5];
        float t = 1f / 16f;
        float ua = tu + b[0] * t, ub = tu + b[3] * t, uc = tu + b[2] * t, ud = tu + b[5] * t;
        float va = tv + (1f - b[4]) * t, vb = tv + (1f - b[1]) * t, vc = tv + b[2] * t, vd = tv + b[5] * t;
        col(0.96f * k[0], 0.96f * k[1], 0.96f * k[2]);
        v(x0,y1,z0,ua,vc); v(x0,y1,z1,ua,vd); v(x1,y1,z1,ub,vd); v(x1,y1,z0,ub,vc);
        col(0.62f * k[0], 0.62f * k[1], 0.62f * k[2]);
        v(x0,y0,z1,ua,vd); v(x0,y0,z0,ua,vc); v(x1,y0,z0,ub,vc); v(x1,y0,z1,ub,vd);
        col(0.86f * k[0], 0.86f * k[1], 0.86f * k[2]);
        v(x0,y0,z1,ua,vb); v(x1,y0,z1,ub,vb); v(x1,y1,z1,ub,va); v(x0,y1,z1,ua,va);
        v(x1,y0,z0,ua,vb); v(x0,y0,z0,ub,vb); v(x0,y1,z0,ub,va); v(x1,y1,z0,ua,va);
        col(0.74f * k[0], 0.74f * k[1], 0.74f * k[2]);
        v(x1,y0,z1,uc,vb); v(x1,y0,z0,ud,vb); v(x1,y1,z0,ud,va); v(x1,y1,z1,uc,va);
        v(x0,y0,z0,uc,vb); v(x0,y0,z1,ud,vb); v(x0,y1,z1,ud,va); v(x0,y1,z0,uc,va);
    }

    private void emitLamp(int wx, int y, int wz, int m) {
        int[] iron = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_IRON), wax = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_CANDLE);
        float iu = iron[0] * T16, iv = iron[1] * T16, cu = wax[0] * T16 + 0.5f * T16, cv = wax[1] * T16 + 0.5f * T16;
        float p = 1 / 16f;
        if (MarshintineDecor.lampKind(m) == MarshintineDecor.LAMP_CHANDELIER) {
            emitBox(wx, y, wz, new float[]{7.5f * p, 7 * p, 7.5f * p, 8.5f * p, 1, 8.5f * p}, iu, iv);           // chain to the ceiling
            emitBox(wx, y, wz, new float[]{2 * p, 6 * p, 2 * p, 14 * p, 7 * p, 3 * p}, iu, iv);                  // the ring
            emitBox(wx, y, wz, new float[]{2 * p, 6 * p, 13 * p, 14 * p, 7 * p, 14 * p}, iu, iv);
            emitBox(wx, y, wz, new float[]{2 * p, 6 * p, 3 * p, 3 * p, 7 * p, 13 * p}, iu, iv);
            emitBox(wx, y, wz, new float[]{13 * p, 6 * p, 3 * p, 14 * p, 7 * p, 13 * p}, iu, iv);
            emitBox(wx, y, wz, new float[]{3 * p, 6.5f * p, 7.5f * p, 13 * p, 7 * p, 8.5f * p}, iu, iv);           // cross bars
            emitBox(wx, y, wz, new float[]{7.5f * p, 6.5f * p, 3 * p, 8.5f * p, 7 * p, 13 * p}, iu, iv);
            for (float[] k : new float[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
                tintCube(wx + k[0] * p, y + 7 * p, wz + k[1] * p, wx + (k[0] + 1) * p, y + 10 * p, wz + (k[1] + 1) * p, 0.96f, 0.92f, 0.84f, cu, cv);
                tintCube(wx + (k[0] + 0.25f) * p, y + 10 * p, wz + (k[1] + 0.25f) * p, wx + (k[0] + 0.75f) * p, y + 11.5f * p, wz + (k[1] + 0.75f) * p, 1.0f, 0.80f, 0.36f, cu, cv);
            }
        } else {   // a sconce: a wall plate, an arm and a candle, against the wall it was hung on
            int side = m & 3;
            float[][] parts = {{6, 3, 0, 10, 11, 1}, {7.5f, 5, 1, 8.5f, 6, 6}, {6.5f, 6, 4.5f, 9.5f, 6.5f, 7.5f}};
            for (float[] q : parts) emitBox(wx, y, wz, rotY(q, side, p), iu, iv);
            float[] candle = rotY(new float[]{7.25f, 6.5f, 5.25f, 8.75f, 10, 6.75f}, side, p), flame = rotY(new float[]{7.6f, 10, 5.6f, 8.4f, 11.6f, 6.4f}, side, p);
            tintCube(wx + candle[0], y + candle[1], wz + candle[2], wx + candle[3], y + candle[4], wz + candle[5], 0.96f, 0.92f, 0.84f, cu, cv);
            tintCube(wx + flame[0], y + flame[1], wz + flame[2], wx + flame[3], y + flame[4], wz + flame[5], 1.0f, 0.80f, 0.36f, cu, cv);
        }
    }

    /** A box given in sixteenths for a north wall (z = 0 side), turned to face the wall on another side; cell units. */
    static float[] rotY(float[] q, int side, float p) {
        float x0 = q[0] * p, y0 = q[1] * p, z0 = q[2] * p, x1 = q[3] * p, y1 = q[4] * p, z1 = q[5] * p;
        return switch (side & 3) {
            case 0 -> new float[]{x0, y0, z0, x1, y1, z1};
            case 1 -> new float[]{1 - z1, y0, x0, 1 - z0, y1, x1};
            case 2 -> new float[]{1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0};
            default -> new float[]{z0, y0, 1 - x1, z1, y1, 1 - x0};
        };
    }

    private void emitMount(int wx, int y, int wz, int m) {
        int kind = (m >> 5) & 7, side = m & 7;
        float[] board = MarshintineDecor.mountBoard(kind, side);
        int[] wood = MarshintineAtlasExt.tile(kind == MarshintineDecor.MOUNT_RACK ? MarshintineAtlasExt.T_RACK_WOOD : MarshintineAtlasExt.T_FRAME_WOOD);
        emitBox(wx, y, wz, board, wood[0] * T16, wood[1] * T16);
        if (kind == MarshintineDecor.MOUNT_FRAME) {   // the leather backing, a hair proud of the frame
            float in = 1.5f / 16f; float[] back = board.clone();
            int thin = side == 0 || side == 2 ? 2 : side == 1 || side == 3 ? 0 : 1;   // the axis the board is thin along
            for (int ax = 0; ax < 3; ax++) if (ax != thin) { back[ax] += in; back[ax + 3] -= in; }
            if (side == 0) back[5] += 0.004f; else if (side == 2) back[2] -= 0.004f; else if (side == 1) back[0] -= 0.004f; else if (side == 3) back[3] += 0.004f; else if (side == 4) back[4] += 0.004f; else back[1] -= 0.004f;
            int[] leather = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_FRAME_BACK);
            emitBox(wx, y, wz, back, leather[0] * T16, leather[1] * T16);
        } else {   // two iron pegs
            int[] iron = MarshintineAtlasExt.tile(MarshintineAtlasExt.T_IRON);
            float p = 1 / 16f;
            for (float px0 : new float[]{3.5f, 11.5f}) emitBox(wx, y, wz, rotY(new float[]{px0, 9, 1, px0 + 1, 10, 3}, side, p), iron[0] * T16, iron[1] * T16);
        }
    }
}
