package xyz.etworks.marshintine;

/**
 * Alpha v0.1.30: overworld cave biomes. The carver still decides where caves are; this decides what they are like.
 * Each region of the underground (a few hundred blocks across) takes on one character, within the depths that suit it:
 *
 * <ul>
 *   <li><b>Flooded Caverns</b> (Y -80 .. 10): caves drowned below a still water table that rises and falls from region
 *   to region; gravel and clay beds, lichen on the roofs.</li>
 *   <li><b>Glimmer Halls</b> (below Y 0): walls skinned in pale calcite, floors and roofs studded with rose crystal and
 *   corundum that light the halls.</li>
 *   <li><b>Rootdeep</b> (Y -10 up to near the surface): shallow caves where the forest's roots break through the roof
 *   in strands; earthy walls, mossy floors, toadstools.</li>
 *   <li><b>Magma Tubes</b> (below Y -40): old lava tubes lined in basalt, their floors crusted with obsidian and still
 *   glowing magma.</li>
 *   <li><b>Echoing Chasms</b>: narrow slots cut a hundred blocks deep into the rock, with ledges down their walls and a
 *   pool at the bottom. They never break the surface.</li>
 * </ul>
 * Only realms made from v0.1.30 on ({@link #GEN_VERSION}) get them, so older worlds have no seams.
 * Everything is a pure function of the seed and position.
 */
public final class MarshintineCaveBiomes {
    private MarshintineCaveBiomes() {}

    public static final int GEN_VERSION = 121;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    public static final int ORDINARY = 0, FLOODED = 1, GLIMMER = 2, ROOTDEEP = 3, MAGMA_TUBES = 4, CHASM = 5;
    public static final String[] NAMES = {"Caves", "Flooded Caverns", "Glimmer Halls", "Rootdeep", "Magma Tubes", "Echoing Chasm"};
    public static final String[] SUBTITLES = {"", "Still water under the hills", "Crystal in the dark", "Where the roots reach down", "The old fire roads", "Listen to it fall"};

    static final byte AIR = 0, DIRT = 2, STONE = 3, WATER = 6, ROSE = 7, HOST = 25, CORUNDUM = 48, MAGMA = 39, LUSH_MOSS = 94, GLOW_LICHEN = 95,
            GRAVEL = 98, CLAY = (byte) 168, RED_TOADSTOOL = (byte) 234, BROWN_TOADSTOOL = (byte) 235;
    public static final int REGION = 180;

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }
    static double unit(long h) { return ((h >>> 11) & 0xFFFFF) / (double) 0xFFFFF; }
    static double noise(long seed, double x, double z, double s, long salt) { return MarshintineHollowBiomes.noise(seed, x, z, s, salt); }

    // ---- where -----------------------------------------------------------------------------------------------------
    /** The character a region would have, before the depth bands are applied. */
    public static int regionBiome(long seed, int x, int z) {
        double r = noise(seed, x, z, REGION, 0xCA7E1), q = noise(seed, x, z, REGION * 0.8, 0xCA7E2);
        if (r < 0.30) return FLOODED;
        if (r > 0.70) return GLIMMER;
        if (q < 0.30) return ROOTDEEP;
        if (q > 0.70) return MAGMA_TUBES;
        return ORDINARY;
    }

    /** Is a region's character possible at this depth? */
    public static boolean inBand(int biome, int y) {
        return switch (biome) {
            case FLOODED -> y >= -80 && y <= 10;
            case GLIMMER -> y < 0;
            case ROOTDEEP -> y >= -10;
            case MAGMA_TUBES -> y < -40;
            default -> true;
        };
    }

    /** The cave biome at a place (chasms included); ORDINARY where nothing special applies. */
    public static int biomeAt(long seed, int x, int y, int z) {
        if (chasmAt(seed, x, z) != null && y < 12) return CHASM;
        int b = regionBiome(seed, x, z);
        return inBand(b, y) ? b : ORDINARY;
    }

    /** The water table of a flooded region: still and level across it. */
    public static int waterTable(long seed, int x, int z) {
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        return -40 + (int) (unit(hash(seed, rx, rz, 0xF100D)) * 36);   // -40 .. -4
    }

    // ---- the chasms --------------------------------------------------------------------------------------------------
    public static final int CHASM_CELL = 160, CHASM_BOTTOM = -96;
    /** A chasm: a straight slot from (x0,z0) to (x1,z1), half-width w, top Y. */
    public record Chasm(double x0, double z0, double x1, double z1, double w, int top) {}

    static Chasm chasmOf(long seed, int gx, int gz) {
        long h = hash(seed, gx, gz, 0xC4A5);
        if (Math.floorMod(h, 3) != 0) return null;   // one cell in three
        double sx = gx * CHASM_CELL + 30 + unit(h * 3) * (CHASM_CELL - 60), sz = gz * CHASM_CELL + 30 + unit(h * 5) * (CHASM_CELL - 60);
        double a = unit(h * 7) * Math.PI, len = 40 + unit(h * 11) * 50;
        return new Chasm(sx - Math.cos(a) * len / 2, sz - Math.sin(a) * len / 2, sx + Math.cos(a) * len / 2, sz + Math.sin(a) * len / 2,
                1.6 + unit(h * 13) * 2.2, -6 + (int) (unit(h * 17) * 14));
    }

    /** Distance info for the chasm at (x, z): {distance from its line, half-width there, along 0..1}, or null. */
    static double[] chasmAt(long seed, double x, double z) {
        int gx = Math.floorDiv((int) Math.floor(x), CHASM_CELL), gz = Math.floorDiv((int) Math.floor(z), CHASM_CELL);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            Chasm c = chasmOf(seed, gx + dx, gz + dz);
            if (c == null) continue;
            double vx = c.x1() - c.x0(), vz = c.z1() - c.z0(), l2 = vx * vx + vz * vz;
            double t = Math.max(0, Math.min(1, ((x - c.x0()) * vx + (z - c.z0()) * vz) / l2));
            double ex = x - (c.x0() + vx * t), ez = z - (c.z0() + vz * t);
            if (ex * ex + ez * ez > (c.w() + 1) * (c.w() + 1)) continue;   // v0.1.47: far outside even the widest point (hypot only near the edge; the same answer)
            double d = Math.hypot(ex, ez);
            double w = c.w() * Math.sin(Math.PI * Math.min(1, Math.max(0.08, t)));   // narrows to a crack at both ends
            if (d <= w) return new double[]{d, w, t, c.top()};
        }
        return null;
    }

    // ---- writing a chunk ---------------------------------------------------------------------------------------------
    /** Carves the chasms and gives every cave its region's character. roof: nothing may be touched above it. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed, int roof) {
        int bx = c.cx * 16, bz = c.cz * 16;
        int ceiling = Math.min(roof - 6, 40);
        // 1. chasms: cut first so the character pass dresses their walls too
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            double[] ch = chasmAt(seed, bx + lx + 0.5, bz + lz + 0.5);
            if (ch == null) continue;
            int top = Math.min((int) ch[3], ceiling);
            long h = hash(seed, bx + lx, bz + lz, 0xC4A6);
            for (int y = CHASM_BOTTOM; y <= top; y++) {
                boolean ledge = ch[0] > ch[1] - 1.2 && Math.floorMod(y + (int) (h & 7), 13) == 0;   // a lip of rock juts from the wall now and then
                if (ledge) continue;
                c.set(lx, y, lz, y <= CHASM_BOTTOM + 3 ? WATER : AIR);
                c.setMeta(lx, y, lz, 0);
            }
            if (top > CHASM_BOTTOM) c.set(lx, CHASM_BOTTOM - 1, lz, GRAVEL);
        }
        // 2. the character of each cave cell
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz;
            int region = regionBiome(seed, x, z);
            boolean inChasm = chasmAt(seed, x + 0.5, z + 0.5) != null;
            if (region == ORDINARY && !inChasm) continue;
            int table = region == FLOODED ? waterTable(seed, x, z) : Integer.MIN_VALUE;
            for (int y = InfiniteChunkWorld.BASE_MIN_Y + 6; y <= ceiling; y++) {
                if (c.get(lx, y, lz) != AIR) continue;
                if (!enclosed(c, lx, y, lz)) continue;
                int b = inChasm && y < 12 ? CHASM : inBand(region, y) ? region : ORDINARY;
                if (b == ORDINARY) continue;
                long h = hash(seed, x * 31L + y, z, 0xCA7E3);
                int r = (int) (h & 1023);
                byte above = c.get(lx, y + 1, lz), below = c.get(lx, y - 1, lz);
                switch (b) {
                    case FLOODED -> {
                        if (y <= table) { c.set(lx, y, lz, WATER); if (isRock(below)) c.set(lx, y - 1, lz, r < 300 ? CLAY : GRAVEL); }
                        else if (isRock(above) && r < 30) c.set(lx, y, lz, GLOW_LICHEN);
                    }
                    case GLIMMER -> {
                        skin(c, lx, y, lz, h, 700, MarshintineStates114.S_CALCITE);
                        if (isRockOrCalcite(below) && r < 40) c.set(lx, y, lz, r < 26 ? ROSE : CORUNDUM);
                        else if (isRockOrCalcite(above) && r > 1000) c.set(lx, y, lz, CORUNDUM);
                    }
                    case ROOTDEEP -> {
                        if (isRock(above) || above == DIRT) {
                            if (r < 110) {   // a strand of roots hangs from the roof
                                int len = 1 + (int) ((h >>> 12) % 4);
                                for (int k = 0; k < len && c.get(lx, y - k, lz) == AIR; k++) { c.set(lx, y - k, lz, HOST); c.setMeta(lx, y - k, lz, MarshintineHollowDepths.S_ROOTS); }
                                continue;
                            }
                            if (isRock(above) && r < 400) c.set(lx, y + 1, lz, DIRT);
                        }
                        if (isRock(below) || below == DIRT) {
                            c.set(lx, y - 1, lz, LUSH_MOSS);
                            if (r < 22) c.set(lx, y, lz, r < 11 ? RED_TOADSTOOL : BROWN_TOADSTOOL);
                        }
                    }
                    case MAGMA_TUBES -> {
                        skin(c, lx, y, lz, h, 850, MarshintineStates114.S_BASALT);
                        if (isRockOrBasalt(below)) {
                            if (r < 120) c.set(lx, y - 1, lz, MAGMA);
                            else if (r < 300) { c.set(lx, y - 1, lz, HOST); c.setMeta(lx, y - 1, lz, MarshintineStates114.S_OBSIDIAN); }
                        }
                    }
                    case CHASM -> {
                        if (isRock(above) && r < 12) c.set(lx, y, lz, GLOW_LICHEN);
                    }
                    default -> { }
                }
            }
        }
    }

    /** Turns the rock round an air cell into a state of the stone host (calcite, basalt) with the given chance in 1024. */
    static void skin(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, long h, int chance, int state) {
        int[][] d = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int i = 0; i < 6; i++) {
            int nx = lx + d[i][0], ny = y + d[i][1], nz = lz + d[i][2];
            if (nx < 0 || nx > 15 || nz < 0 || nz > 15) continue;
            if (c.get(nx, ny, nz) != STONE) continue;
            if (((h >>> (i * 5)) & 1023) < chance) { c.set(nx, ny, nz, HOST); c.setMeta(nx, ny, nz, state); }
        }
    }

    static boolean isRock(byte b) { return b == STONE; }
    static boolean isRockOrCalcite(byte b) { return b == STONE || b == HOST; }
    static boolean isRockOrBasalt(byte b) { return b == STONE || b == HOST; }

    /** Rock within 16 blocks overhead: this is a cave, not open sky. */
    static boolean enclosed(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        for (int d = 1; d <= 16; d++) { byte b = c.get(lx, y + d, lz); if (b != AIR && b != WATER && b != GLOW_LICHEN) return true; }
        return false;
    }

    // ---- for the player ------------------------------------------------------------------------------------------------
    /** The area title for a player underground in a special cave, or null. */
    public static String[] title(long seed, double x, double y, double z, boolean underground) {
        if (!underground || !on(MarshintineTerrainGen.active)) return null;
        int b = biomeAt(seed, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        if (b == ORDINARY) return MarshintineCaveBiomes159.title(seed, x, y, z);   // v0.1.59
        return new String[]{"cave" + b, NAMES[b], SUBTITLES[b]};
    }
}
