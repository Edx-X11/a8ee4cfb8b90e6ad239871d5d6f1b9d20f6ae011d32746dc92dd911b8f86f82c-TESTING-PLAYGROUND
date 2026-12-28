package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.97 The Astral Forge: what the fallen stars' metals make.
 *
 * <ul>
 *   <li><b>Astral Alloy</b>: two Astral Metal and one Astral Gold, any layout, make two.</li>
 *   <li><b>Astral tools</b> (tier 6, the usual shapes): they never wear while you are in the Sky.</li>
 *   <li><b>Astral armour</b> (the usual shapes): the whole set halves fall damage, and in the Sky takes it all away.</li>
 *   <li><b>Chunk Loader Stone</b>: eight Meteorite round a Quantum Shard. It keeps the 3x3 chunks around it loaded, and
 *       the farms there growing, while you are away in the same dimension.</li>
 * </ul>
 */
public final class MarshintineAstral {
    private MarshintineAstral() {}

    public static final int ALLOY = 539, PICKAXE = 540, AXE = 541, SHOVEL = 542, HOE = 543, SWORD = 544,
            HELMET = 545, CHESTPLATE = 546, LEGGINGS = 547, BOOTS = 548, CHUNK_LOADER = 549;
    public static final int FIRST_ITEM = ALLOY, LAST_ITEM = CHUNK_LOADER;
    public static final int S_CHUNK_LOADER = 105, T_CHUNK_LOADER = 180, T_CHUNK_LOADER_TOP = 181;
    static final int HOST = MarshintineStates114.STONE_HOST;

    public static boolean isTool(int id) { return id >= PICKAXE && id <= SWORD; }
    public static boolean isArmour(int id) { return id >= HELMET && id <= BOOTS; }

    /** Astral tools spend no wear in the Sky. */
    public static boolean wearless(int id) { return isTool(id) && MarshintineSky.active; }

    /** Whether all four armour slots hold the astral set. */
    public static boolean fullSet(int[] armour) {
        if (armour == null || armour.length < 4) return false;
        for (int i = 0; i < 4; i++) if (armour[i] != HELMET + i) return false;
        return true;
    }

    /** Fall damage after the astral set: halved, or none at all in the Sky. */
    public static int fall(int dmg, int[] armour) {
        if (!fullSet(armour)) return dmg;
        return MarshintineSky.active ? 0 : dmg / 2;
    }

    /** Two Astral Metal and an Astral Gold (any layout) make two Alloy; eight Meteorite round a Quantum Shard make a Chunk Loader Stone. */
    public static int[] recipe(int[] p, int h, int w) {
        int metal = 0, gold = 0, other = 0;
        for (int v : p) { if (v == 0) continue; if (v == MarshintineStarfall.ASTRAL_METAL) metal++; else if (v == MarshintineStarfall.ASTRAL_GOLD) gold++; else other++; }
        if (metal == 2 && gold == 1 && other == 0) return new int[]{ALLOY, 2};
        final int M = MarshintineStarfall.METEORITE, Q = MarshintineStarfall.QUANTUM_SHARD;
        if (h == 3 && w == 3 && BetaMenuSystem.eq(p, M, M, M, M, Q, M, M, M, M)) return new int[]{CHUNK_LOADER, 1};
        return null;
    }

    // ------------------------------------------------------------------ chunk loaders

    /** Loaders as {dimension, x, y, z}, packed. */
    static final Set<Long> LOADERS = ConcurrentHashMap.newKeySet();
    public static final int RADIUS = 1;   // chunks each side: a 3 x 3 square

    static long pack(int dim, int x, int y, int z) {
        return ((long) (dim & 0xFF) << 56) | ((long) (x & 0x1FFFFF) << 35) | ((long) ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF) << 21) | (z & 0x1FFFFFL);   /* v0.1.175: 14 bits of Y; x and z 21 bits (+-1 million) */
    }
    static int dimOf(long k) { return (int) (k >>> 56) & 0xFF; }
    static int xOf(long k) { int v = (int) ((k >>> 35) & 0x1FFFFF); return v << 11 >> 11; }
    static int yOf(long k) { return (int) ((k >>> 21) & 0x3FFF) + InfiniteChunkWorld.MIN_Y; }
    static int zOf(long k) { int v = (int) (k & 0x1FFFFF); return v << 11 >> 11; }

    /** InfiniteChunkWorld.setMeta calls this: a loader's state appearing registers it. */
    public static void noteMeta(int dim, int x, int y, int z, int id, int meta) {
        if ((id & 0xFF) == HOST && meta == S_CHUNK_LOADER) LOADERS.add(pack(dim, x, y, z));
    }
    /** InfiniteChunkWorld.setBlock calls this: any block replacing a loader removes it. */
    public static void noteBlock(int dim, int x, int y, int z) {
        if (!LOADERS.isEmpty()) LOADERS.remove(pack(dim, x, y, z));
    }

    public static List<int[]> loaders() {
        List<int[]> out = new ArrayList<>();
        for (long k : LOADERS) out.add(new int[]{dimOf(k), xOf(k), yOf(k), zOf(k)});
        return out;
    }

    /** Whether a block column lies in a loaded square of some loader in the dimension. */
    public static boolean covers(int dim, int x, int z) {
        if (LOADERS.isEmpty()) return false;
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        for (long k : LOADERS) {
            if (dimOf(k) != dim) continue;
            if (Math.abs(Math.floorDiv(xOf(k), 16) - cx) <= RADIUS && Math.abs(Math.floorDiv(zOf(k), 16) - cz) <= RADIUS) return true;
        }
        return false;
    }

    /** The chunks the loaders in a dimension hold, as {cx, cz}. */
    public static List<int[]> heldChunks(int dim) {
        List<int[]> out = new ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (long k : LOADERS) {
            if (dimOf(k) != dim) continue;
            int lcx = Math.floorDiv(xOf(k), 16), lcz = Math.floorDiv(zOf(k), 16);
            for (int dx = -RADIUS; dx <= RADIUS; dx++) for (int dz = -RADIUS; dz <= RADIUS; dz++)
                if (seen.add(InfiniteChunkWorld.key(lcx + dx, lcz + dz))) out.add(new int[]{lcx + dx, lcz + dz});
        }
        return out;
    }

    /** Loads (at most one per call, so the game never stalls) a held chunk that isn't in memory. */
    public static boolean keepLoaded(InfiniteChunkWorld w) {
        if (w == null || LOADERS.isEmpty()) return false;
        for (int[] c : heldChunks(w.dimension)) {
            if (w.chunks.containsKey(InfiniteChunkWorld.key(c[0], c[1]))) continue;
            w.getOrCreateChunk(c[0], c[1]);
            return true;
        }
        return false;
    }

    /** The realm's loaders for world.dat: dimension, x, y, z per loader. */
    public static int[] save() {
        List<int[]> l = loaders();
        int[] out = new int[l.size() * 4];
        for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, out, i * 4, 4);
        return out;
    }
    public static void load(int[] data) {
        LOADERS.clear();
        if (data == null) return;
        for (int i = 0; i + 3 < data.length; i += 4) LOADERS.add(pack(data[i], data[i + 1], data[i + 2], data[i + 3]));
    }

    // ------------------------------------------------------------------ the block

    public static boolean is(int meta) { return meta == S_CHUNK_LOADER; }
    public static int[] cubeTile(int meta, int dir) { return meta != S_CHUNK_LOADER ? null : MarshintineAtlasExt.tile(dir <= 1 ? T_CHUNK_LOADER_TOP : T_CHUNK_LOADER); }
    public static int dropFor(int meta) { return meta == S_CHUNK_LOADER ? CHUNK_LOADER : 0; }
    public static int lightAs(int meta) { return meta == S_CHUNK_LOADER ? MarshintineGameApp.TORCH : 0; }

    // ------------------------------------------------------------------ art

    static int px(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }

    /** Dressed meteorite blocks framed in astral silver, a Quantum heart in the middle. */
    static int[] loaderSide() {
        int[] t = MarshintineStarfall.meteorite();
        for (int i = 0; i < 16; i++) { t[i] = t[15 * 16 + i] = t[i * 16] = t[i * 16 + 15] = 0xFFAFC4EC; }
        for (int i = 1; i < 15; i++) { t[16 + i] = 0xFF6E84B0; t[14 * 16 + i] = 0xFF4A5878; }
        for (int y = 5; y <= 10; y++) for (int x = 5; x <= 10; x++) {
            boolean edge = y == 5 || y == 10 || x == 5 || x == 10;
            t[y * 16 + x] = edge ? 0xFFAFC4EC : ((x + y) % 2 == 0 ? 0xFF3CF0E8 : 0xFFE048F0);
        }
        return t;
    }
    static int[] loaderTop() {
        int[] t = loaderSide();
        for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) if (Math.abs(x - 7.5) + Math.abs(y - 7.5) > 7 && Math.abs(x - 7.5) + Math.abs(y - 7.5) < 8.2) t[y * 16 + x] = 0xFFD8FFFC;
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_CHUNK_LOADER, loaderSide());
        MarshintinePumpkins.put(sheet, w, cell, T_CHUNK_LOADER_TOP, loaderTop());
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        int metal = 0xFFAFC4EC, dark = 0xFF5A6E98, gold = 0xFFF0D478, wood = 0xFF6A4A2A, glow = 0xFFFFF6D0;
        if (id == ALLOY) {
            for (int y = 5; y <= 11; y++) for (int x = 2; x <= 13; x++) {
                int inset = y < 7 ? 7 - y : 0;
                if (x < 2 + inset || x > 13 - inset) continue;
                t[y * 16 + x] = y <= 6 ? 0xFFEAF2FF : y >= 10 ? dark : ((x + y) % 4 == 0 ? gold : metal);
            }
            return t;
        }
        if (isTool(id)) {
            int kind = id - PICKAXE;
            if (kind == 4) {
                for (int k = 0; k < 16; k++) { int x = k, y = 15 - k; if (k < 4) t[y * 16 + x] = wood; else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy < 16 && yy >= 0) t[yy * 16 + xx] = gold; } } else { t[y * 16 + x] = metal; if (y + 1 < 16) t[(y + 1) * 16 + x] = dark; } }
                t[4 * 16 + 11] = glow;
                return t;
            }
            for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
            switch (kind) {
                case 0 -> { for (int x = 3; x <= 13; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = metal; t[(y + 1) * 16 + x] = dark; } t[3 * 16 + 8] = gold; t[2 * 16 + 8] = glow; }
                case 1 -> { for (int y = 1; y <= 7; y++) for (int x = 8; x <= 13; x++) if (x - 8 <= 7 - y + 2) t[y * 16 + x] = x == 8 ? dark : metal; t[3 * 16 + 11] = gold; }
                case 2 -> { for (int y = 1; y <= 5; y++) for (int x = 10; x <= 14; x++) if (Math.hypot(x - 12, y - 3) < 2.6) t[y * 16 + x] = metal; t[3 * 16 + 12] = gold; }
                default -> { for (int x = 8; x <= 13; x++) { t[2 * 16 + x] = metal; t[3 * 16 + x] = dark; } t[2 * 16 + 12] = gold; }
            }
            return t;
        }
        if (isArmour(id)) {
            int piece = id - HELMET;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                boolean in = switch (piece) {
                    case 0 -> y >= 3 && y <= 10 && x >= 3 && x <= 12 && !(y >= 7 && x >= 5 && x <= 10);
                    case 1 -> y >= 2 && y <= 14 && x >= 2 && x <= 13 && !(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12));
                    case 2 -> y >= 2 && y <= 14 && x >= 3 && x <= 12 && !(y >= 6 && x >= 7 && x <= 8);
                    default -> y >= 7 && y <= 13 && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13));
                };
                if (in) t[y * 16 + x] = (x * 3 + y) % 11 == 0 ? glow : (y % 4 == 0 ? gold : (x + y) % 2 == 0 ? metal : 0xFF9CB4E0);
            }
            return t;
        }
        if (id == CHUNK_LOADER) { MarshintineAtlasExt.cube(t, loaderTop(), loaderSide()); return t; }
        return null;
    }
}
