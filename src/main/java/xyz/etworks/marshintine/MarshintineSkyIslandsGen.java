package xyz.etworks.marshintine;

/**
 * Sky islands (v0.1.4): rare regional landmarks floating above the cloud layer.
 *
 * <p>The world is split into square cells of {@link #CELL_CHUNKS} chunks; each cell holds exactly one island whose
 * centre is jittered inside the cell, so neighbouring islands end up roughly 16..24 chunks apart (about 85-95% fewer
 * islands than the old one-per-14-chunks scatter). An island is a 16..28 block wide grassy plateau (heather, wild
 * roses, berry bushes), crowned either by a small grove of trees or by the {@code solitary_monolith} structure, with
 * a tapering stone underside threaded by Rose Crystal veins and hanging Corundum clusters.</p>
 *
 * <p>Every block is a pure function of the world seed and the island cell, so an island that straddles chunk borders
 * is built piece by piece as each chunk generates, without seams.</p>
 */
public final class MarshintineSkyIslandsGen {
    private MarshintineSkyIslandsGen() {}

    /** Cell size in chunks for normal worlds; the Aetheric Loch Archipelago (world type 1) uses a denser grid. */
    public static final int CELL_CHUNKS = 20, ARCHIPELAGO_CELL_CHUNKS = 9;

    private static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, LOG = 4, LEAVES = 5, ROSE_CRYSTAL = 7, WILD_ROSE = 9,
            CHEST = 14, SNOW = 32, CORUNDUM = 48, SKY_CLOUD = 51, SLATE_WALL = 66, LANTERN = 82, MOSS = 94,
            HEATHER = 100, BERRY_BUSH = 101, MOSSY_COBBLE = (byte) 172;

    /** One island, fully described by the seed and its cell. */
    public static final class Island {
        public final int cx, cz;          // centre block (world)
        public final int topY;            // plateau surface
        public final int radius;          // nominal radius (8..14 => 16..28 blocks wide)
        public final boolean monolith;    // monolith crown instead of a grove
        boolean blocked;                  // terrain below rises too close: the island is skipped
        final long seed;
        final int[][] trees;              // {x, z, trunkHeight}
        Island(long seed, int cx, int cz, int topY, int radius, boolean monolith, int[][] trees) {
            this.seed = seed; this.cx = cx; this.cz = cz; this.topY = topY; this.radius = radius; this.monolith = monolith; this.trees = trees;
        }
    }

    static int cellChunks(int worldType) {
        int def = worldType == 1 ? ARCHIPELAGO_CELL_CHUNKS : CELL_CHUNKS;
        int v = MarshintineStructureRules.intVal("marshintine:sky_island", worldType == 1 ? "archipelago_cell_chunks" : "cell_chunks", def);
        return Math.max(6, Math.min(64, v));
    }

    /** The island owned by cell (gx, gz). Always present; position and shape come from the cell hash. */
    public static Island islandForCell(long worldSeed, int gx, int gz, int worldType) {
        int cell = cellChunks(worldType);
        long h = mix(worldSeed ^ 0x534B5949534C45L ^ (gx * 918273645192837L) ^ (gz * 192837465918273L));
        int margin = Math.max(2, cell / 4);
        int chunkX = gx * cell + margin + (int) Math.floorMod(h, (long) (cell - 2 * margin));
        int chunkZ = gz * cell + margin + (int) Math.floorMod(h >>> 12, (long) (cell - 2 * margin));
        int cx = chunkX * 16 + (int) ((h >>> 24) & 15);
        int cz = chunkZ * 16 + (int) ((h >>> 28) & 15);
        int radius = 8 + (int) Math.floorMod(h >>> 32, 7L);
        int topY = InfiniteChunkWorld.CLOUD_HEIGHT + 50 + (int) Math.floorMod(h >>> 40, 40L);   // Y 310..349: undersides stay above Y 280
        boolean monolith = ((h >>> 47) & 1L) == 0L;
        java.util.Random r = new java.util.Random(h);
        int count = monolith ? 1 + r.nextInt(2) : 3 + r.nextInt(3);
        int[][] trees = new int[count][];
        for (int i = 0; i < count; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = (monolith ? 0.55 : 0.15) * radius + r.nextDouble() * radius * (monolith ? 0.2 : 0.45);
            trees[i] = new int[]{cx + (int) Math.round(Math.cos(a) * d), cz + (int) Math.round(Math.sin(a) * d), 5 + r.nextInt(3)};
        }
        Island is = new Island(worldSeed, cx, cz, topY, radius, monolith, trees);
        // Keep islands well clear of the ground: skip any whose footprint has terrain within 40 blocks of its underside
        MarshintineWorldgenSettings st = MarshintineTerrainGen.active;
        MarshintineTerrainGen.ColumnInfo ci = new MarshintineTerrainGen.ColumnInfo();
        int lowest = topY - (int) Math.ceil(2 + radius * 1.35 + 2.5) - 1;
        for (int[] o : new int[][]{{0, 0}, {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}}) {
            MarshintineTerrainGen.column(worldSeed, cx + o[0], cz + o[1], st, ci);
            if (ci.surface > lowest - 40) { is.blocked = true; break; }
        }
        return is;
    }

    private static final java.util.Map<Long, Island> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    static Island cached(long worldSeed, int gx, int gz, int worldType) {
        long key = (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL) ^ (worldSeed * 31) ^ ((long) cellChunks(worldType) << 58);
        Island is = CACHE.get(key);
        if (is == null || is.seed != worldSeed) {
            if (CACHE.size() > 512) CACHE.clear();
            is = islandForCell(worldSeed, gx, gz, worldType);
            CACHE.put(key, is);
        }
        return is;
    }

    /** Islands whose footprint may touch chunk (chunkX, chunkZ). */
    public static java.util.List<Island> islandsNear(long worldSeed, int chunkX, int chunkZ, int worldType) {
        int cell = cellChunks(worldType);
        java.util.List<Island> out = new java.util.ArrayList<>(2);
        int gx0 = Math.floorDiv(chunkX - 2, cell), gx1 = Math.floorDiv(chunkX + 2, cell);
        int gz0 = Math.floorDiv(chunkZ - 2, cell), gz1 = Math.floorDiv(chunkZ + 2, cell);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            Island is = cached(worldSeed, gx, gz, worldType);
            if (is.blocked) continue;
            int reach = is.radius + 6;
            if (is.cx + reach < chunkX * 16 || is.cx - reach > chunkX * 16 + 15) continue;
            if (is.cz + reach < chunkZ * 16 || is.cz - reach > chunkZ * 16 + 15) continue;
            out.add(is);
        }
        return out;
    }

    /** Edge radius of the island at a world column (noisy outline). */
    static double edgeRadius(Island is, int wx, int wz) {
        double ang = Math.atan2(wz - is.cz, wx - is.cx);
        double lobes = Math.sin(ang * 3 + (is.seed & 63)) * 0.08 + Math.sin(ang * 5 + ((is.seed >>> 6) & 63)) * 0.06;
        return is.radius * (0.92 + lobes) + MarshintineNoise.noise2(is.seed ^ 0x45444745L, wx * 0.17, wz * 0.17) * 1.4;
    }

    /** Depth of the underside below the plateau at a column, or -1 when the column is outside the island. */
    static int depthAt(Island is, int wx, int wz) {
        double d = Math.hypot(wx - is.cx, wz - is.cz);
        double rr = edgeRadius(is, wx, wz);
        if (d > rr) return -1;
        double t = 1.0 - d / rr;                                       // 0 at the rim, 1 at the centre
        double depth = 2 + Math.pow(t, 0.8) * (is.radius * 1.35) + MarshintineNoise.noise2(is.seed ^ 0x44455054L, wx * 0.23, wz * 0.23) * 2.5;
        return Math.max(1, (int) Math.round(depth));
    }

    public static void generateSkyIslands(InfiniteChunkWorld.Chunk c, long worldSeed, int worldType) {
        if (c == null || !MarshintineStructureRules.enabled("marshintine:sky_island", true)) return;
        for (Island is : islandsNear(worldSeed, c.cx, c.cz, worldType)) build(c, is, worldType);
    }

    private static void build(InfiniteChunkWorld.Chunk c, Island is, int worldType) {
        int bx = c.cx * 16, bz = c.cz * 16;
        if (is.topY + 20 >= InfiniteChunkWorld.MAX_Y) return;
        boolean snowy = worldType == 2;
        // 1. Body: crown, soil, stone, crystal veins and the cloud-wisp underside
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int wx = bx + lx, wz = bz + lz;
            int depth = depthAt(is, wx, wz);
            if (depth < 0) continue;
            int top = is.topY + ((MarshintineNoise.hash(is.seed ^ 0x544F50L, wx, wz) & 7) == 0 && depth > 4 ? 1 : 0);
            int bottom = top - depth;
            for (int y = bottom; y <= top; y++) {
                if (c.get(lx, y, lz) != AIR) continue;       // never cut into mountains that reach this high
                byte mat;
                int below = top - y;
                if (below == 0) mat = snowy ? SNOW : GRASS;
                else if (below <= 3) mat = DIRT;
                else if (y == bottom && (MarshintineNoise.hash(is.seed ^ 0x434C4F55L, wx, wz) & 3) == 0) mat = SKY_CLOUD;
                else mat = vein(is, wx, y, wz, y - bottom) ? ROSE_CRYSTAL : ((y - bottom) > 2 && (MarshintineNoise.hash(is.seed, wx * 7 + y, wz) & 15) == 0 ? MOSSY_COBBLE : STONE);
                c.set(lx, y, lz, mat);
            }
            // Corundum clusters hang beneath exposed crystal veins
            if (c.get(lx, bottom, lz) == ROSE_CRYSTAL && c.get(lx, bottom - 1, lz) == AIR) c.set(lx, bottom - 1, lz, CORUNDUM);
            // Ground cover on the plateau
            if (c.get(lx, top, lz) == GRASS && c.get(lx, top + 1, lz) == AIR) {
                long g = MarshintineNoise.hash(is.seed ^ 0x48454154L, wx, wz);
                int roll = (int) (g & 63);
                if (roll < 14) c.set(lx, top + 1, lz, HEATHER);
                else if (roll < 17) c.set(lx, top + 1, lz, WILD_ROSE);
                else if (roll == 17) c.set(lx, top + 1, lz, BERRY_BUSH);
            }
        }
        // 2. Crown: monolith or grove
        if (is.monolith) monolith(c, is);
        for (int[] t : is.trees) tree(c, is, t[0], t[1], t[2], snowy);
        // 3. Sanctuary chest beside the centre, with a lantern post
        int chx = is.cx + 2, chz = is.cz - 1;
        if (inChunk(c, chx, chz) && depthAt(is, chx, chz) >= 0) {
            int lx = chx - bx, lz = chz - bz;
            c.set(lx, is.topY + 1, lz, CHEST);
            String loot = MarshintineStructureRules.str("marshintine:sky_island", "loot_table", "marshintine:sky_island_chest");
            MarshintineLootEngine.registerLootChest(chx, is.topY + 1, chz, MarshintineLootEngine.has(loot) ? loot : "marshintine:ruined_shrine_chest");
        }
        int lpx = is.cx - 2, lpz = is.cz + 2;
        if (inChunk(c, lpx, lpz) && depthAt(is, lpx, lpz) >= 0) {
            c.set(lpx - bx, is.topY + 1, lpz - bz, SLATE_WALL);
            c.set(lpx - bx, is.topY + 2, lpz - bz, LANTERN);
        }
    }

    /** Rose Crystal veins: thin 3D bands in the lower half of the underside. */
    static boolean vein(Island is, int wx, int y, int wz, int heightAboveBottom) {
        if (heightAboveBottom > 6) return false;
        double n = MarshintineNoise.noise2(is.seed ^ 0x5645494EL, wx * 0.21 + y * 0.37, wz * 0.21 - y * 0.29);
        return Math.abs(n) < 0.07;
    }

    private static boolean inChunk(InfiniteChunkWorld.Chunk c, int wx, int wz) {
        return wx >= c.cx * 16 && wx < c.cx * 16 + 16 && wz >= c.cz * 16 && wz < c.cz * 16 + 16;
    }

    private static void put(InfiniteChunkWorld.Chunk c, int wx, int y, int wz, byte id, boolean onlyAir) {
        if (!inChunk(c, wx, wz) || y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        int lx = wx - c.cx * 16, lz = wz - c.cz * 16;
        if (onlyAir) {
            byte here = c.get(lx, y, lz);
            if (here != AIR && here != HEATHER && here != WILD_ROSE && here != BERRY_BUSH) return;
        }
        c.set(lx, y, lz, id);
    }

    private static void tree(InfiniteChunkWorld.Chunk c, Island is, int tx, int tz, int th, boolean snowy) {
        if (depthAt(is, tx, tz) < 3) return;
        int base = is.topY;
        for (int y = 1; y <= th; y++) put(c, tx, base + y, tz, LOG, false);
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = th - 2; dy <= th + 1; dy++) {
            int rad = dy >= th ? 2 : 3;
            if (dx * dx + dz * dz > rad * rad - (dy == th - 2 ? 2 : 0)) continue;
            if ((MarshintineNoise.hash(is.seed ^ 0x4C454146L, tx + dx * 31 + dy, tz + dz) & 7) == 0 && Math.abs(dx) + Math.abs(dz) >= rad) continue;
            put(c, tx + dx, base + dy, tz + dz, LEAVES, true);
        }
        if (snowy) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) put(c, tx + dx, base + th + 2, tz + dz, SNOW, true);
    }

    /** Stamps the solitary_monolith structure at the island centre (falls back to a built-in stone if it is missing). */
    private static void monolith(InfiniteChunkWorld.Chunk c, Island is) {
        RbiNbtStructureEngine.RbiNbtBlueprint bp = RbiNbtStructureEngine.find("marshintine:solitary_monolith");
        int base = is.topY + 1;
        if (bp != null) {
            int ox = is.cx - bp.sizeX / 2, oz = is.cz - bp.sizeZ / 2;
            for (int dy = 0; dy < bp.sizeY; dy++) for (int dz = 0; dz < bp.sizeZ; dz++) for (int dx = 0; dx < bp.sizeX; dx++) {
                byte id = RbiNbtStructureEngine.voxel(bp, dx, dy, dz);
                if (id == 0 && bp.ignoreAir) continue;
                put(c, ox + dx, base + dy, oz + dz, id, false);
            }
        } else {
            for (int dy = 0; dy < 5; dy++) put(c, is.cx, base + dy, is.cz, STONE, false);
            put(c, is.cx, base + 5, is.cz, ROSE_CRYSTAL, false);
        }
        // Mossy ring of stones around the monolith
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int sx = is.cx + (int) Math.round(Math.cos(a) * 4), sz = is.cz + (int) Math.round(Math.sin(a) * 4);
            put(c, sx, base, sz, (i & 1) == 0 ? MOSSY_COBBLE : STONE, false);
            if ((i & 1) == 0) put(c, sx, base + 1, sz, MOSS, false);
        }
    }

    private static long mix(long h) {
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
