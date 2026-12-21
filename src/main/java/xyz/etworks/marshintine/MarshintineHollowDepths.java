package xyz.etworks.marshintine;

/**
 * Alpha v0.1.29: four more biomes for the Hollow's archipelago, all our own design.
 *
 * <ul>
 *   <li><b>Crystal Shelf</b>: hollowstone isles stepped into flat shelves, bristling with spires of violet
 *   <i>voidglass</i> that glow in the haze.</li>
 *   <li><b>Ashen Hush</b>: grey ash isles under a slow, silent fall of ash; bleached, capless stems of long-dead
 *   mushrooms and scattered bones. The quietest place in the Hollow.</li>
 *   <li><b>Rootwood Hang</b>: isles held together by roots that hang far below them in curtains; tall fungal
 *   stems on top.</li>
 *   <li><b>Glowmire</b>: low, flat isles of glowing teal moss broken by still pools, thick with small
 *   mushrooms and spore tufts.</li>
 * </ul>
 * Biome ids continue {@link MarshintineHollowBiomes} (5..8). Blocks are stone-host states 36..39 with items
 * 436..439, tiles 90..95.
 */
public final class MarshintineHollowDepths {
    private MarshintineHollowDepths() {}

    public static final int CRYSTAL_SHELF = 5, ASHEN_HUSH = 6, ROOTWOOD_HANG = 7, GLOWMIRE = 8;

    public static final int HANGING_ROOTS = 436, VOIDGLASS = 437, GLOWMIRE_MOSS = 438, BLEACHED_STEM = 439;
    public static final int FIRST_ITEM = HANGING_ROOTS, LAST_ITEM = BLEACHED_STEM;

    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    public static final int S_ROOTS = 36, S_VOIDGLASS = 37, S_GLOWMOSS = 38, S_BLEACHED = 39;

    public static final int T_ROOTS = 90, T_VOIDGLASS = 91, T_GLOWMOSS_TOP = 92, T_GLOWMOSS_SIDE = 93, T_BLEACHED = 94, T_BLEACHED_TOP = 95;
    public static final int FIRST_TILE = 90, LAST_TILE = 95;

    /** Surface kind for {@link MarshintineHollowBiomes#column}: glowmire moss on top. */
    public static final int KIND_GLOWMOSS = 4;

    /** Light a block of these states gives (a block id whose light colour it borrows), 0 for none. */
    public static int lightAs(int meta) { return meta == S_VOIDGLASS ? 236 : meta == S_GLOWMOSS ? 95 : 0; }

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }
    static double noise(long seed, double x, double z, double s, long salt) { return MarshintineHollowBiomes.noise(seed, x, z, s, salt); }

    // ---- shaping the isles ----------------------------------------------------------------------------------------
    /** Surface kind of a new biome's isle top (0 mould, 1 ash, 3 hollowstone, 4 glowmire moss). */
    public static int kind(int biome) {
        return switch (biome) { case ASHEN_HUSH -> 1; case CRYSTAL_SHELF -> 3; case GLOWMIRE -> KIND_GLOWMOSS; default -> 0; };
    }

    /** Adjusts a new biome's isle top: stepped shelves on the Crystal Shelf, flat ground in the Glowmire. */
    public static int shapeTop(long seed, int biome, int isleY, int hill, int x, int z) {
        if (biome == CRYSTAL_SHELF) {
            int step = (int) Math.round((noise(seed, x, z, 11, 0xC5) - 0.3) * 12);
            return isleY + Math.floorDiv(step, 3) * 3;   // shelves three blocks apart
        }
        if (biome == GLOWMIRE) return isleY + hill / 3;
        return isleY + hill;
    }

    // ---- writing a chunk ------------------------------------------------------------------------------------------
    /** Ground cover for one column of a new biome (called from MarshintineHollowBiomes.plants). */
    static void plants(InfiniteChunkWorld.Chunk c, long seed, int lx, int lz, int x, int z, int[] col) {
        long h = hash(seed, x, z, 0xD3E7);
        int r = (int) (h & 255), y = col[1] + 1;
        switch (col[3]) {
            case CRYSTAL_SHELF -> { if (r < 6) MarshintineHollowBiomes.set(c, lx, y, lz, STONE_HOST, S_VOIDGLASS); }
            case ASHEN_HUSH -> {
                if (r < 3) MarshintineHollowBiomes.set(c, lx, y, lz, STONE_HOST, MarshintineHollowRuins.S_BONE);
                else if (r < 7) MarshintineHollowBiomes.set(c, lx, y, lz, STONE_HOST, MarshintineStates114.S_ASH);   // little drifts
            }
            case ROOTWOOD_HANG -> {
                if (r < 14) MarshintineHollowBiomes.set(c, lx, y, lz, MarshintineHollowBiomes.FLOWER_HOST, MarshintineHollowBiomes.F_SHROOM);
                else if (r < 26) MarshintineHollowBiomes.set(c, lx, y, lz, MarshintineHollowBiomes.FLOWER_HOST, MarshintineHollowBiomes.F_SPORE_TUFT);
            }
            case GLOWMIRE -> {
                if (pool(seed, x, z, col)) {   // still pools: the top block and often the one below
                    MarshintineHollowBiomes.set(c, lx, col[1], lz, MarshintineGameApp.WATER, 0);
                    if (((h >>> 9) & 1) == 0 && col[1] - 1 > col[0]) MarshintineHollowBiomes.set(c, lx, col[1] - 1, lz, MarshintineGameApp.WATER, 0);
                    return;
                }
                if (r < 30) MarshintineHollowBiomes.set(c, lx, y, lz, MarshintineHollowBiomes.FLOWER_HOST, MarshintineHollowBiomes.F_SHROOM);
                else if (r < 62) MarshintineHollowBiomes.set(c, lx, y, lz, MarshintineHollowBiomes.FLOWER_HOST, MarshintineHollowBiomes.F_SPORE_TUFT);
                else if (r < 66) MarshintineHollowBiomes.set(c, lx, y, lz, STONE_HOST, MarshintineHollowBiomes.S_GLOOMCAP);
            }
            default -> { }
        }
    }

    /** Is this Glowmire column a pool? (Away from the isle's rim, where the moss lies low.) */
    static boolean pool(long seed, int x, int z, int[] col) {
        if (col[1] - col[0] < 4 || noise(seed, x, z, 6, 0x9001) <= 0.64) return false;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {   // walled in on all four sides, so no pool ever spills into the void
            int[] n = MarshintineHollowBiomes.column(seed, x + d[0], z + d[1]);
            if (n == null || n[1] < col[1] || n[0] > col[1] - 2) return false;
        }
        return true;
    }

    /** Structures of the new biomes that reach across chunk edges: crystal spires, dead stems, hanging roots. */
    static void decorate(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        // hanging roots: every column of a Rootwood isle trails roots from its underside (written column by column)
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            int[] col = MarshintineHollowBiomes.column(seed, x, z);
            if (col == null || col[3] != ROOTWOOD_HANG) continue;
            long h = hash(seed, x, z, 0x2007);
            double curtain = noise(seed, x, z, 5, 0x2008);
            if ((h & 7) >= 3 || curtain < 0.3) continue;   // separate strands in loose curtains, not a solid skirt
            int len = 3 + (int) (curtain * curtain * 20) + (int) ((h >>> 2) % 4);
            for (int y = col[0] - 1; y >= col[0] - len; y--) MarshintineHollowBiomes.set(c, lx, y, lz, STONE_HOST, S_ROOTS);
            // a few roots creep up over the rim of the isle too
            if (((h >>> 8) & 15) == 0 && col[1] - col[0] < 4) MarshintineHollowBiomes.set(c, lx, col[1] + 1, lz, STONE_HOST, S_ROOTS);
        }
        // crystal spires and dead stems, one candidate per 6 x 6 cell
        for (int gx = Math.floorDiv(x0 - 4, 6); gx <= Math.floorDiv(x0 + 19, 6); gx++)
            for (int gz = Math.floorDiv(z0 - 4, 6); gz <= Math.floorDiv(z0 + 19, 6); gz++) {
                long h = hash(seed, gx, gz, 0x5C21);
                int x = gx * 6 + 1 + (int) (h % 4), z = gz * 6 + 1 + (int) ((h >>> 8) % 4);
                int[] col = MarshintineHollowBiomes.column(seed, x, z);
                if (col == null) continue;
                if (col[3] == CRYSTAL_SHELF && ((h >>> 16) % 100) < 55) spire(c, h, x, col[1] + 1, z);
                else if (col[3] == ASHEN_HUSH && ((h >>> 16) % 100) < 35) deadStem(c, h, x, col[1] + 1, z);
            }
    }

    /** A cluster of voidglass: a tall leaning column with shorter shards round its foot. */
    static void spire(InfiniteChunkWorld.Chunk c, long h, int x, int y, int z) {
        int height = 3 + (int) ((h >>> 24) % 8);
        int lean = (int) ((h >>> 32) & 3);
        int dx = lean == 0 ? 1 : lean == 1 ? -1 : 0, dz = lean == 2 ? 1 : lean == 3 ? -1 : 0;
        for (int i = 0; i < height; i++) {
            int ox = i > height / 2 ? dx : 0, oz = i > height / 2 ? dz : 0;
            MarshintineOldKeeps.local(c, x + ox, y + i, z + oz, STONE_HOST, S_VOIDGLASS);
        }
        int shards = 2 + (int) ((h >>> 40) % 4);
        for (int s = 0; s < shards; s++) {
            long g = h * 31 + s * 0x9E37;
            int sx = x + (int) ((g >>> 10) % 3) - 1, sz = z + (int) ((g >>> 14) % 3) - 1;
            if (sx == x && sz == z) continue;
            int sh = 1 + (int) ((g >>> 20) % Math.max(1, height / 2));
            for (int i = 0; i < sh; i++) MarshintineOldKeeps.local(c, sx, y + i, sz, STONE_HOST, S_VOIDGLASS);
        }
    }

    /** A bleached, capless stem; now and then the stump of a fallen cap leans beside it. */
    static void deadStem(InfiniteChunkWorld.Chunk c, long h, int x, int y, int z) {
        int height = 3 + (int) ((h >>> 24) % 7);
        for (int i = 0; i < height; i++) MarshintineOldKeeps.local(c, x, y + i, z, STONE_HOST, S_BLEACHED);
        if (((h >>> 34) & 3) == 0) {   // a broken stub of cap at the top
            MarshintineOldKeeps.local(c, x + 1, y + height - 1, z, STONE_HOST, S_BLEACHED);
            MarshintineOldKeeps.local(c, x - 1, y + height - 1, z, STONE_HOST, S_BLEACHED);
        }
        if (((h >>> 36) & 3) == 1) {   // a fallen length lying on the ash
            int len = 2 + (int) ((h >>> 40) % 4);
            for (int i = 1; i <= len; i++) MarshintineOldKeeps.local(c, x + i, y, z + 1, STONE_HOST, S_BLEACHED);
        }
    }

    // ---- haze, motes, music -------------------------------------------------------------------------------------
    /** Haze colours of biomes 5..8. */
    static final float[][] HAZE = {{0.10f, 0.07f, 0.15f}, {0.22f, 0.22f, 0.21f}, {0.10f, 0.08f, 0.05f}, {0.03f, 0.11f, 0.11f}};
    /** Mote colours of biomes 5..8: violet glints, ash, root dust, glowing teal spores. */
    static final int[] MOTE = {0xD8B8FF, 0xC8C8C4, 0xB09A78, 0x7CF0D8};

    /** Vertical drift of the motes: ash falls in the Ashen Hush, everything else floats up. */
    public static double moteRise(int biome) { return biome == ASHEN_HUSH ? -0.55 : 0.05; }
    /** Motes a second: the ash falls thickly, the crystal glints are sparse. */
    public static double moteRate(int biome) { return biome == ASHEN_HUSH ? 40 : biome == CRYSTAL_SHELF ? 8 : 14; }
    /** The Hollow's crackle is hushed in the Ashen Hush. */
    public static boolean hushed(int biome) { return biome == ASHEN_HUSH; }

    // ---- recipes --------------------------------------------------------------------------------------------------
    /** 2 x 2 bleached stems make 4 planks; voidglass over a torch makes a crystal lamp; 4 hanging roots make string-like ladders (4). */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 2 && w == 2 && p[0] == BLEACHED_STEM && p[1] == BLEACHED_STEM && p[2] == BLEACHED_STEM && p[3] == BLEACHED_STEM) return new int[]{MarshintineGameApp.PLANKS, 4};
        if (h == 2 && w == 1 && p[0] == VOIDGLASS && p[1] == MarshintineGameApp.TORCH) return new int[]{MarshintineGameApp.CRYSTAL_LAMP, 1};
        if (h == 3 && w == 1 && p[0] == HANGING_ROOTS && p[1] == HANGING_ROOTS && p[2] == HANGING_ROOTS) return new int[]{MarshintineGameApp.LADDER, 3};
        return null;
    }

    // ---- art ------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) { int[] t = MarshintineAtlasExt.tile(i); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i)); }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        int[] stone = MarshintineOldKeeps.terrain16(MarshintineOldKeeps.T_HOLLOW);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i), c;
            switch (i) {
                case T_ROOTS -> {   // a tangle of dark roots with pale root tips
                    c = shade(0xFF3A2A1E, 0.75f + g / 120f);
                    int strand = (x * 3 + y / 4 + (x % 5 == 0 ? y : 0)) % 7;
                    if (strand == 0) c = shade(0xFF5A4430, 0.9f + g / 200f);
                    if (strand == 3) c = shade(0xFF22180F, 1f);
                    if (grain(x, y, 71) > 29) c = 0xFFB8A888;
                }
                case T_VOIDGLASS -> {   // violet crystal with bright facets and a pale core line
                    int facet = ((x + y) / 3 + (x - y + 16) / 5) % 4;
                    c = switch (facet) { case 0 -> 0xFF4A2E7A; case 1 -> 0xFF6C46A8; case 2 -> 0xFF8E66CC; default -> 0xFF5A3A90; };
                    c = shade(c, 0.85f + g / 160f);
                    if (Math.abs(x - y) <= 0 || Math.abs(x + y - 15) == 0) c = 0xFFD6C2FF;
                    if (grain(x, y, 13) == 31) c = 0xFFFFFFFF;
                }
                case T_GLOWMOSS_TOP -> {   // deep teal moss with glowing points
                    c = shade(0xFF1C4A44, 0.78f + g / 110f);
                    if (grain(x, y, 23) > 28) c = 0xFF6AF0CC;
                    else if (grain(x, y, 37) > 27) c = 0xFF2E7A6A;
                }
                case T_GLOWMOSS_SIDE -> {   // hollowstone with the moss hanging over the top edge
                    int fringe = 2 + (grain(x, 0, 19) % 4);
                    c = y < fringe ? shade(0xFF1C4A44, 0.8f + g / 110f) : stone[y * 16 + x];
                    if (y < fringe && grain(x, y, 23) > 28) c = 0xFF6AF0CC;
                }
                case T_BLEACHED -> {   // bone-white dead stem, cracked lengthwise
                    c = shade(0xFFE2DED4, 0.84f + g / 150f);
                    if ((x + (y / 6)) % 5 == 0) c = shade(c, 0.82f);
                    if (grain(x, y, 81) > 29) c = 0xFFA8A49A;
                }
                case T_BLEACHED_TOP -> {   // the stem's broken end: rings
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    c = shade(((int) d % 2 == 0) ? 0xFFE2DED4 : 0xFFC8C2B6, 0.9f + g / 200f);
                    if (d > 7) c = 0xFFB0AA9E;
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Item icons of 436..439. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case HANGING_ROOTS -> MarshintineAtlasExt.cube(t, terrain16(T_ROOTS), terrain16(T_ROOTS));
            case VOIDGLASS -> MarshintineAtlasExt.cube(t, terrain16(T_VOIDGLASS), terrain16(T_VOIDGLASS));
            case GLOWMIRE_MOSS -> MarshintineAtlasExt.cube(t, terrain16(T_GLOWMOSS_TOP), terrain16(T_GLOWMOSS_SIDE));
            case BLEACHED_STEM -> MarshintineAtlasExt.cube(t, terrain16(T_BLEACHED_TOP), terrain16(T_BLEACHED));
            default -> { }
        }
        return t;
    }

    /** Cube tile of a state for a face direction (0 top, 1 bottom, else sides), or null when not one of ours. */
    public static int[] cubeTile(int meta, int dir) {
        return switch (meta) {
            case S_ROOTS -> MarshintineAtlasExt.tile(T_ROOTS);
            case S_VOIDGLASS -> MarshintineAtlasExt.tile(T_VOIDGLASS);
            case S_GLOWMOSS -> MarshintineAtlasExt.tile(dir == 0 ? T_GLOWMOSS_TOP : dir == 1 ? MarshintineOldKeeps.T_HOLLOW : T_GLOWMOSS_SIDE);
            case S_BLEACHED -> MarshintineAtlasExt.tile(dir <= 1 ? T_BLEACHED_TOP : T_BLEACHED);
            default -> null;
        };
    }

    /** Item a state drops, or 0 when not one of ours. */
    public static int dropFor(int meta) {
        return switch (meta) { case S_ROOTS -> HANGING_ROOTS; case S_VOIDGLASS -> VOIDGLASS; case S_GLOWMOSS -> GLOWMIRE_MOSS; case S_BLEACHED -> BLEACHED_STEM; default -> 0; };
    }
}
