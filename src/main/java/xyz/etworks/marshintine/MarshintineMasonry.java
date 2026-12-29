package xyz.etworks.marshintine;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.160 Highland Masonry: carving blocks into any shape.
 *
 * <p>A <b>carved block</b> is a state of the shape host (255, {@link #S_CARVED}). What it is made of and which parts of
 * it are still there live beside the world, by place: its material (a block id and state), its grain (8 or 16 parts a
 * side) and one bit for each part. Carved blocks are drawn, collide and are aimed at part by part.</p>
 *
 * <ul>
 *   <li><b>Mason's Chisel</b> cuts parts an eighth of a block a side; the <b>Fine-Point Hammer and Chisel</b> a
 *   sixteenth. Sneak and use either in the air to change how much one cut takes: a single part, a small cube of parts,
 *   or the whole layer of the face you cut.</li>
 *   <li>The parts you cut fall into a <b>Bit Pouch</b> you carry (one material a pouch). Use the pouch on a carved block
 *   of its material, or on the air beside a block, to set the parts back; sneak and use it in the air to take a whole
 *   block back out once it holds one.</li>
 *   <li>A <b>Masonry Template</b> remembers a carved block's shape (sneak and use it on one) and cuts any block of
 *   stone or wood to that shape. A blank template used in the air turns through the rune templates: eight runes of
 *   the old standing stones, cut two sixteenths deep into the face you use them on.</li>
 *   <li>The <b>Mason's Bench</b> (stone) and the <b>Joiner's Bench</b> (wood) turn one block into a slab, stairs, a
 *   wall, a pillar, a panel and more, of exactly that block. They place turned to you, and upside down when you place
 *   them against the upper half of a side or under a ceiling.</li>
 * </ul>
 *
 * <p>Carved blocks are saved in the realm's {@code masonry} folder, one file for every 32 x 32 chunks of each world,
 * written whole and moved into place. A chunk holds at most {@link #CHUNK_LIMIT} carved blocks. In co-op every change
 * goes to the other players as a shared record ("carve").</p>
 */
public final class MarshintineMasonry {
    private MarshintineMasonry() {}

    // ---- items and states ----------------------------------------------------------------------------------------
    public static final int SHAPED = 747, MASON_CHISEL = 748, FINE_CHISEL = 749, BIT_POUCH = 750, TEMPLATE = 751, MASON_BENCH = 752, JOINER_BENCH = 753;
    /** v0.1.162 the Mason's Hammer: strike (attack) a block to knock off exactly the part you aim at. */
    public static final int MASON_HAMMER = 768;
    public static final int FIRST_ITEM = SHAPED, LAST_ITEM = JOINER_BENCH;   /* the first run; the hammer (768) sits after the ink items */
    public static boolean isItem(int id) { return (id >= FIRST_ITEM && id <= LAST_ITEM) || id == MASON_HAMMER; }
    public static final int HOST = MarshintineDecor.SHAPE_HOST;
    public static final int S_CARVED = 36, S_MASON_BENCH = 37, S_JOINER_BENCH = 41;   /* the benches' facing in 37..40 and 41..44 */
    public static final int CHUNK_LIMIT = 1024;
    /** Parts of a block in pouch units (a sixteenth-part is 1, an eighth-part 8). */
    public static final int UNITS = 4096;

    public static boolean isCarved(int id, int meta) { return MarshintineDecor.dry(id) == HOST && meta == S_CARVED; }
    public static boolean isMasonBench(int id, int meta) { return MarshintineDecor.dry(id) == HOST && meta >= S_MASON_BENCH && meta <= S_MASON_BENCH + 3; }
    public static boolean isJoinerBench(int id, int meta) { return MarshintineDecor.dry(id) == HOST && meta >= S_JOINER_BENCH && meta <= S_JOINER_BENCH + 3; }
    public static boolean isBench(int id, int meta) { return isMasonBench(id, meta) || isJoinerBench(id, meta); }

    // ---- a carved block -------------------------------------------------------------------------------------------
    /** One carved block. Never changed once made (a change makes a new one), so the mesher can read it safely. */
    public static final class Carve {
        public final int mat, matMeta, res, shape;
        final long[] bits;
        private volatile int[] faces;
        private volatile List<float[]> boxes;
        private volatile int shades = -1;
        /** v0.1.162: whether it shades what lies beneath: every column of it holds a part (a slab, stairs, a panel lying flat), so the sun can't get through. */
        public boolean shades() {
            int s = shades;
            if (s < 0) { s = 1; cols: for (int z = 0; z < res; z++) for (int x = 0; x < res; x++) { boolean any = false; for (int y = 0; y < res && !any; y++) any = at(x, y, z); if (!any) { s = 0; break cols; } } shades = s; }
            return s == 1;
        }
        Carve(int mat, int matMeta, int res, int shape, long[] bits) { boolean flat = mat > 255 && MarshintineFlatBlocks.isFlat(mat); this.mat = flat ? mat : mat & 0xFF; this.matMeta = flat ? 0 : matMeta & 0xFF;   /* v0.1.172 a flattened material keeps its id */ this.res = res; this.shape = shape; this.bits = bits; }
        public boolean at(int x, int y, int z) {
            if (x < 0 || y < 0 || z < 0 || x >= res || y >= res || z >= res) return false;
            int i = (y * res + z) * res + x;
            return (bits[i >> 6] >>> (i & 63) & 1L) != 0;
        }
        public int count() { int n = 0; for (long b : bits) n += Long.bitCount(b); return n; }
        public boolean empty() { for (long b : bits) if (b != 0) return false; return true; }
        public boolean full() { return count() == res * res * res; }
        /** Units (of 4096 a block) the parts here make. */
        public int units() { return count() * (UNITS / (res * res * res)); }
    }

    static long[] newBits(int res) { return new long[Math.max(1, res * res * res / 64)]; }
    static void set(long[] b, int res, int x, int y, int z, boolean on) {
        int i = (y * res + z) * res + x;
        if (on) b[i >> 6] |= 1L << (i & 63); else b[i >> 6] &= ~(1L << (i & 63));
    }

    /** A whole block of a material, ready to carve. */
    public static Carve full(int mat, int matMeta, int res) { long[] b = newBits(res); java.util.Arrays.fill(b, -1L); return new Carve(mat, matMeta, res, -1, b); }

    /** The same parts at the fine grain (an eighth-part becomes eight sixteenth-parts). */
    public static Carve fine(Carve c) {
        if (c.res == 16) return c;
        long[] b = newBits(16);
        for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) if (c.at(x >> 1, y >> 1, z >> 1)) set(b, 16, x, y, z, true);
        return new Carve(c.mat, c.matMeta, 16, c.shape, b);
    }

    // ---- the bench shapes -------------------------------------------------------------------------------------------
    /** What the benches make. Append only: a shaped item and a carved block remember a shape by its number. */
    static final String[] BASE_NAMES = {"SLAB", "VERTICAL SLAB", "STAIRS", "OUTER CORNER STAIRS", "INNER CORNER STAIRS", "WALL", "PILLAR",
            "PANEL", "POST", "ARCH", "QUARTER", "SLOPE", "CORNICE", "PILLAR BASE", "PILLAR CAPITAL"};
    /** The shapes both benches make; after them come v0.1.216's framing shapes (MarshintineCarpentry), at the Joiner's Bench only. */
    public static final int BASE_SHAPES = 15;
    public static final String[] SHAPE_NAMES = concat(BASE_NAMES, MarshintineCarpentry.SHAPE_NAMES);
    /** How many of each shape one block makes (a framing shape's yield grows with the tool: MarshintineCarpentry.yield). */
    public static final int[] SHAPE_YIELD = concat(new int[]{2, 2, 1, 1, 1, 2, 1, 8, 8, 1, 4, 2, 1, 1, 1}, MarshintineCarpentry.SHAPE_YIELD);
    static String[] concat(String[] a, String[] b) { String[] o = java.util.Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); return o; }
    static int[] concat(int[] a, int[] b) { int[] o = java.util.Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, o, a.length, b.length); return o; }
    public static int shapes() { return SHAPE_NAMES.length; }

    /**
     * True where a shape is solid, in its own frame: s across (0 left .. 15 right), y up, a away from you (0 the near
     * side .. 15 the far side).
     */
    public static boolean shapeAt(int shape, int s, int y, int a) {
        return switch (shape) {
            case 0 -> y < 8;
            case 1 -> a >= 8;
            case 2 -> y < 8 || a >= 8;
            case 3 -> y < 8 || (a >= 8 && s >= 8);
            case 4 -> y < 8 || a >= 8 || s >= 8;
            case 5 -> a >= 4 && a < 12;
            case 6 -> { float ds = s - 7.5f, da = a - 7.5f; yield ds * ds + da * da <= 36.5f; }   // a round shaft (stack them; a base and a capital end the column)
            case 13 -> { float ds = s - 7.5f, da = a - 7.5f, r2 = ds * ds + da * da; yield r2 <= 36.5f || y < 3 || y < 5 && r2 <= 52f; }   // the shaft on a square plinth and a round torus
            case 14 -> { float ds = s - 7.5f, da = a - 7.5f, r2 = ds * ds + da * da; yield r2 <= 36.5f || y >= 13 || y >= 11 && r2 <= 52f; }   // the shaft under a round echinus and a square abacus
            case 7 -> a >= 14;
            case 8 -> s >= 6 && s < 10 && a >= 6 && a < 10;
            case 9 -> { float ds = s - 7.5f; yield ds * ds + (y + 0.5f) * (y + 0.5f) > 64f; }   // a round arch cut out of the underside
            case 10 -> y < 8 && a >= 8;
            case 11 -> y < 16 - a;
            case 12 -> y >= 12 || (y >= 8 && a >= 4) || (y >= 4 && a >= 9) || a >= 13;   // a stepped moulding under an overhang
            default -> MarshintineCarpentry.isFraming(shape) ? MarshintineCarpentry.shapeAt(shape, s, y, a) : true;   /* v0.1.216 timber framing */
        };
    }

    /** The block-frame part (x, z) for a shape-frame part, for a facing (0 N, 1 E, 2 S, 3 W, the way you look). */
    static int[] toBlock(int facing, int s, int a) {
        return switch (facing & 3) {
            case 1 -> new int[]{a, s};
            case 2 -> new int[]{15 - s, a};
            case 3 -> new int[]{15 - a, 15 - s};
            default -> new int[]{s, 15 - a};
        };
    }

    /** A bench shape of a material, turned to a facing and upside down if asked. Its shape number keeps both. */
    public static Carve shaped(int mat, int matMeta, int shape, int facing, boolean flip) {
        long[] b = newBits(16);
        for (int y = 0; y < 16; y++) for (int a = 0; a < 16; a++) for (int s = 0; s < 16; s++) {
            if (!shapeAt(shape, s, y, a)) continue;
            int[] p = toBlock(facing, s, a);
            set(b, 16, p[0], flip ? 15 - y : y, p[1], true);
        }
        return new Carve(mat, matMeta, 16, shapeCode(shape, facing, flip), b);
    }
    static int shapeCode(int shape, int facing, boolean flip) { return shape | (facing & 3) << 8 | (flip ? 1 << 10 : 0); }

    // ---- v0.1.164 stairs that join -------------------------------------------------------------------------------------
    /** Set in a shape code for stairs placed as stairs: they turn into corners to meet their neighbours. Bits 13..14 keep the way they were laid. */
    public static final int AUTO_STAIR = 1 << 12;
    public static boolean isAutoStair(Carve c) { return c != null && c.shape >= 0 && (c.shape & AUTO_STAIR) != 0; }
    /** The way an auto stair was laid (its tall side: 0 N, 1 E, 2 S, 3 W). */
    public static int laidFacing(Carve c) { return c.shape >>> 13 & 3; }
    public static boolean upsideDown(Carve c) { return c.shape >= 0 && (c.shape & 1 << 10) != 0; }
    /** Stairs laid facing d (upside down if flip), in the shape their neighbours ask for ({shape, facing}). */
    public static Carve stair(int mat, int matMeta, int d, boolean flip, int[] shapeFacing) {
        Carve c = shaped(mat, matMeta, shapeFacing[0], shapeFacing[1], flip);
        return new Carve(c.mat, c.matMeta, 16, c.shape | AUTO_STAIR | (d & 3) << 13, c.bits);
    }
    /**
     * How a stair laid facing d joins its neighbours, the way Minecraft's do: a stair behind it turned across makes it an
     * outer corner, a stair in front of it turned across an inner corner. neighbour(dir) gives the laid facing of an auto
     * stair the same way up in that direction (0 N, 1 E, 2 S, 3 W), or -1. Returns {shape, facing}.
     */
    public static int[] joinStair(int d, java.util.function.IntUnaryOperator neighbour) {
        int left = (d + 3) & 3, right = (d + 1) & 3;
        int back = neighbour.applyAsInt(d);
        if (back >= 0 && (back & 1) != (d & 1) && neighbour.applyAsInt((back + 2) & 3) != d) return back == left ? new int[]{3, left} : new int[]{3, d};
        int front = neighbour.applyAsInt((d + 2) & 3);
        if (front >= 0 && (front & 1) != (d & 1) && neighbour.applyAsInt(front) != d) return front == left ? new int[]{4, left} : new int[]{4, d};
        return new int[]{2, d};
    }
    public static int shapeOf(int code) { return code < 0 ? -1 : code & 0xFF; }

    // ---- shaped items -------------------------------------------------------------------------------------------------
    /** A shaped item's tag: its material, state and shape (the top bit keeps it clear of enchantment records). */
    public static int shapedTag(int mat, int matMeta, int shape) {
        if (mat > 255 && MarshintineFlatBlocks.isFlat(mat)) return 0x80000000 | FLAT_TAG | (shape & 0x7F) << 16 | (mat & 0xFFFF);   /* v0.1.172 a flattened material */
        return 0x80000000 | (shape & 0xFF) << 16 | (matMeta & 0xFF) << 8 | (mat & 0xFF);
    }
    /** v0.1.172: set in a shaped item's tag when its material is a flattened block (the low 16 bits are then its id). */
    public static final int FLAT_TAG = 0x40000000;
    public static int tagMat(int tag) { return (tag & FLAT_TAG) != 0 ? tag & 0xFFFF : tag & 0xFF; }
    public static int tagMeta(int tag) { return (tag & FLAT_TAG) != 0 ? 0 : tag >>> 8 & 0xFF; }
    public static int tagShape(int tag) { return tag >>> 16 & 0x7F; }

    public static String materialName(int mat, int matMeta) {
        if (mat > 255) { MarshintineFlatBlocks.Def f = MarshintineFlatBlocks.get(mat); return f == null ? "STONE" : f.name(); }   /* v0.1.172 */
        if (mat == HOST && matMeta == MarshintineBlockStates.STONE_MEGALITH) return "SLATE MEGALITH";
        if (mat == HOST && matMeta == MarshintineBlockStates.STONE_RUNESTONE) return "RUNESTONE";
        String n = matMeta == 0 ? BetaMenuSystem.blockFullName(mat) : null;
        if (matMeta != 0) {
            for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all())
                if (d.block && d.placeableBlockId == mat && d.placeMeta == matMeta) { n = d.displayName; break; }
        }
        return n == null || n.isEmpty() ? "STONE" : n;
    }
    public static String shapedName(int tag) {
        int sh = tagShape(tag);
        return materialName(tagMat(tag), tagMeta(tag)) + " " + (sh < SHAPE_NAMES.length ? SHAPE_NAMES[sh] : "SHAPE");
    }

    // ---- what can be carved ------------------------------------------------------------------------------------------
    static final Set<Integer> NEVER = Set.of(0, 1, 5, 6, 8, 11, 14, 27, 38, 60, 31, 39, 58);   // air, grass, leaves, water, kiln, table, chests, altar, jukebox, lamps
    /** True for a whole, plain block of stone, wood, earth or the like that the chisels and benches can work. */
    public static boolean carvable(int id, int meta) {
        if (id > 255) { MarshintineFlatBlocks.Def f = MarshintineFlatBlocks.get(id); return f != null && f.shape() == MarshintineFlatBlocks.SHAPE_CUBE; }   /* v0.1.172 any flattened cube can be shaped at the bench */
        int b = id & 0xFF;
        if (b == HOST) return meta == MarshintineBlockStates.STONE_MEGALITH || meta == MarshintineBlockStates.STONE_RUNESTONE;   // the standing stones themselves take runes
        if (NEVER.contains(b) || MarshintineWaterlogging.isWaterlogged((byte) b)) return false;
        if (!MarshintineMeshBuilder.isCutOccluder((byte) b)) return false;
        if (b == MarshintineStates114.STONE_HOST && meta != 0 && (MarshintineLibrary.isState(meta) || MarshintineWaystations.isState(meta) || meta == MarshintineBees.S_HONEY || MarshintineBees.isHome(meta) || MarshintineShrines.isShrine(meta))) return false;
        if (MarshintineItemRegistry.get(b) == null) return false;
        return MarshintineBlockData.hardness(b) >= 0;
    }
    /** Wood is the Joiner's; the Mason's Bench takes everything else. */
    public static boolean woody(int id) {
        if (id > 255) return false;   /* v0.1.172 flattened blocks so far are stone, glass and metal: the Mason's */
        int b = id & 0xFF;
        if (b == 4 || b == 10 || b == 59) return true;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(b);
        if (d == null) return false;
        String k = d.key == null ? "" : d.key;
        return k.contains("plank") || k.contains("log") || k.contains("timber") || k.contains("wood") && !k.contains("rootwood_");
    }

    /** The picture on a face of a material (dir as the mesher: 0 up, 1 down, 2 +z, 3 -z, 4 +x, 5 -x). */
    public static int[] faceTile(int mat, int matMeta, int dir) {
        int fk = dir == 0 ? 0 : dir == 1 ? 2 : 1;
        if (mat > 255) { int[] ft = MarshintineFlatBlocks.tile(mat, fk); if (ft != null) return ft; }   /* v0.1.172 */
        int[] uv = MarshintineAtlasMap.terrainTile(mat & 0xFF, fk);
        if (matMeta != 0 && mat != HOST) {
            int[] t = MarshintineStates114.cubeTile(mat, matMeta, dir);
            if (t != null) return t;
            int[] d = MarshintineDecor.cubeTile(mat, matMeta, fk, false, false);
            if (d != null) return d;
        }
        return uv;
    }

    // ---- the store --------------------------------------------------------------------------------------------------
    static final Map<String, Carve> CARVES = new ConcurrentHashMap<>();
    static final Map<String, Integer> PER_CHUNK = new ConcurrentHashMap<>();
    static final Set<String> DIRTY = ConcurrentHashMap.newKeySet();
    static Path dir;
    /** Told about every change made here (co-op shares it): key, record (null when gone). */
    public static volatile java.util.function.BiConsumer<String, int[]> onChange;
    static volatile boolean applyingRemote;

    public static String key(int x, int y, int z) { return MarshintineStorage.chestKey(x, y, z); }
    static int[] pos(String key) {
        String[] p = MarshintineStorage.plainKey(key).split(",");
        return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
    }
    static String chunkOf(String key) { int[] p = pos(key); return MarshintineStorage.keyDimension(key) + ":" + (p[0] >> 4) + "," + (p[2] >> 4); }
    static String regionOf(String key) { int[] p = pos(key); return MarshintineStorage.keyDimension(key) + "." + (p[0] >> 9) + "." + (p[2] >> 9); }

    public static Carve get(int x, int y, int z) { return CARVES.get(key(x, y, z)); }
    public static Carve getKey(String k) { return CARVES.get(k); }
    public static int size() { return CARVES.size(); }
    public static int inChunk(int x, int z) { return PER_CHUNK.getOrDefault(MarshintineStorage.dimension + ":" + (x >> 4) + "," + (z >> 4), 0); }
    /** True when one more carved block fits in the chunk at (x, z). */
    public static boolean roomAt(int x, int z) { return inChunk(x, z) < CHUNK_LIMIT; }

    /** Puts (or, with null, takes away) a carved block's record. */
    public static void put(String k, Carve c) {
        Carve old = c == null ? CARVES.remove(k) : CARVES.put(k, c);
        if ((old == null) != (c == null)) PER_CHUNK.merge(chunkOf(k), c == null ? -1 : 1, (a, b) -> a + b <= 0 ? null : a + b);
        DIRTY.add(regionOf(k));
        java.util.function.BiConsumer<String, int[]> l = onChange;
        if (l != null && !applyingRemote) l.accept(k, c == null ? null : encode(c));
    }
    public static void put(int x, int y, int z, Carve c) { put(key(x, y, z), c); }

    /** A record from another player (co-op). */
    public static void applyRemote(String k, int[] v) {
        applyingRemote = true;
        try { put(k, v == null ? null : decode(v)); } catch (RuntimeException ignored) { } finally { applyingRemote = false; }
    }
    public static Map<String, int[]> allRecords() { Map<String, int[]> m = new HashMap<>(); for (Map.Entry<String, Carve> e : CARVES.entrySet()) m.put(e.getKey(), encode(e.getValue())); return m; }

    /** {1, material, state, grain, shape, then the bits as pairs of ints}. */
    public static int[] encode(Carve c) {
        int[] v = new int[5 + c.bits.length * 2];
        v[0] = 1; v[1] = c.mat; v[2] = c.matMeta; v[3] = c.res; v[4] = c.shape;
        for (int i = 0; i < c.bits.length; i++) { v[5 + i * 2] = (int) (c.bits[i] >>> 32); v[6 + i * 2] = (int) c.bits[i]; }
        return v;
    }
    public static Carve decode(int[] v) {
        if (v == null || v.length < 5 || v[0] != 1 || (v[3] != 8 && v[3] != 16)) throw new IllegalArgumentException("bad carve");
        long[] b = newBits(v[3]);
        if (v.length < 5 + b.length * 2) throw new IllegalArgumentException("short carve");
        for (int i = 0; i < b.length; i++) b[i] = (long) v[5 + i * 2] << 32 | (v[6 + i * 2] & 0xFFFFFFFFL);
        return new Carve(v[1], v[2], v[3], v[4], b);
    }

    /** Opens a realm's carvings (null forgets them). */
    public static void open(Path realmFolder) {
        CARVES.clear(); PER_CHUNK.clear(); DIRTY.clear();
        dir = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("masonry");   /* v0.1.174 data/masonry */
        if (dir == null || !Files.isDirectory(dir)) return;
        try (var st = Files.list(dir)) {
            for (Path f : (Iterable<Path>) st::iterator) {
                String n = f.getFileName().toString();
                if (!n.startsWith("r.") || !n.endsWith(".mas")) continue;
                try (DataInputStream in = new DataInputStream(new java.util.zip.GZIPInputStream(new ByteArrayInputStream(Files.readAllBytes(f))))) {
                    if (in.readInt() != 0x4D415331) continue;   // "MAS1"
                    int n2 = in.readInt();
                    for (int i = 0; i < n2; i++) {
                        String k = in.readUTF(); int len = in.readInt();
                        if (len < 0 || len > 4096) break;
                        int[] v = new int[len]; for (int j = 0; j < len; j++) v[j] = in.readInt();
                        try { Carve c = decode(v); if (CARVES.put(k, c) == null) PER_CHUNK.merge(chunkOf(k), 1, Integer::sum); } catch (RuntimeException ignored) { }
                    }
                } catch (Exception e) { System.err.println("[MASONRY] " + n + ": " + e); }
            }
        } catch (Exception e) { System.err.println("[MASONRY] " + e); }
    }

    /** Writes the regions that changed. */
    public static void save() {
        Path d = dir;
        if (d == null || DIRTY.isEmpty()) return;
        List<String> regions = new ArrayList<>(DIRTY); DIRTY.clear();
        Map<String, List<Map.Entry<String, Carve>>> by = new HashMap<>();
        for (Map.Entry<String, Carve> e : CARVES.entrySet()) { String r = regionOf(e.getKey()); if (regions.contains(r)) by.computeIfAbsent(r, q -> new ArrayList<>()).add(e); }
        try {
            Files.createDirectories(d);
            for (String r : regions) {
                Path f = d.resolve("r." + r + ".mas");
                List<Map.Entry<String, Carve>> list = by.getOrDefault(r, List.of());
                if (list.isEmpty()) { Files.deleteIfExists(f); continue; }
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                try (DataOutputStream o = new DataOutputStream(new java.util.zip.GZIPOutputStream(bo))) {
                    o.writeInt(0x4D415331); o.writeInt(list.size());
                    for (Map.Entry<String, Carve> e : list) { int[] v = encode(e.getValue()); o.writeUTF(e.getKey()); o.writeInt(v.length); for (int x : v) o.writeInt(x); }
                }
                MarshintineRegionStorage.writeAtomicBytes(f, bo.toByteArray());
            }
        } catch (Exception e) { System.err.println("[MASONRY] save: " + e); DIRTY.addAll(regions); }
    }

    // ---- parts: cutting and setting --------------------------------------------------------------------------------
    /** How much one cut takes: a single part, a small cube of parts (2 a side), or the whole layer of the face cut. */
    public static final String[] MODES = {"A SINGLE PART", "A SMALL CUBE", "THE WHOLE LAYER"};
    public static int modeOf(int tag) { return Math.floorMod(tag & 3, 3); }

    /**
     * The parts one cut takes from a carve, at part (px, py, pz) of its grain, cut from face dir: a new carve and how
     * many parts it took (the carve is null when nothing is left).
     */
    public static Object[] cut(Carve c, int px, int py, int pz, int dir, int mode) {
        long[] b = c.bits.clone();
        int r = c.res, took = 0;
        List<int[]> parts = new ArrayList<>();
        if (mode == 2) {   // the layer: every part of this depth on that face
            for (int u = 0; u < r; u++) for (int v = 0; v < r; v++) {
                int x = px, y = py, z = pz;
                if (dir <= 1) { x = u; z = v; } else if (dir <= 3) { x = u; y = v; } else { z = u; y = v; }
                parts.add(new int[]{x, y, z});
            }
        } else if (mode == 1) {   // a small cube, aligned to pairs of parts
            int x0 = px & ~1, y0 = py & ~1, z0 = pz & ~1;
            for (int i = 0; i < 8; i++) parts.add(new int[]{x0 + (i & 1), y0 + (i >> 1 & 1), z0 + (i >> 2 & 1)});
        } else parts.add(new int[]{px, py, pz});
        for (int[] p : parts) if (c.at(p[0], p[1], p[2])) { set(b, r, p[0], p[1], p[2], false); took++; }
        Carve n = new Carve(c.mat, c.matMeta, r, -1, b);
        return new Object[]{n.empty() ? null : n, took};
    }

    /** v0.1.162: the box (in parts, end exclusive) a cut would take, for the outline shown before you cut. */
    public static int[] cutBounds(int res, int px, int py, int pz, int dir, int mode) {
        if (mode == 2) {
            if (dir <= 1) return new int[]{0, py, 0, res, py + 1, res};
            if (dir <= 3) return new int[]{0, 0, pz, res, res, pz + 1};
            return new int[]{px, 0, 0, px + 1, res, res};
        }
        if (mode == 1) { int x0 = px & ~1, y0 = py & ~1, z0 = pz & ~1; return new int[]{x0, y0, z0, x0 + 2, y0 + 2, z0 + 2}; }
        return new int[]{px, py, pz, px + 1, py + 1, pz + 1};
    }

    /** v0.1.162: the smallest box round a carve's parts (cell-local 0..1), for the aiming outline. */
    public static float[] bounds(Carve c) {
        if (c == null) return new float[]{0, 0, 0, 1, 1, 1};
        int x0 = c.res, y0 = c.res, z0 = c.res, x1 = -1, y1 = -1, z1 = -1;
        for (int y = 0; y < c.res; y++) for (int z = 0; z < c.res; z++) for (int x = 0; x < c.res; x++) if (c.at(x, y, z)) {
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z); x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
        }
        if (x1 < 0) return new float[]{0, 0, 0, 1, 1, 1};
        float r = c.res;
        return new float[]{x0 / r, y0 / r, z0 / r, (x1 + 1) / r, (y1 + 1) / r, (z1 + 1) / r};
    }

    /** Sets one part (at the carve's grain); null when it was already there. */
    public static Carve add(Carve c, int px, int py, int pz) {
        if (px < 0 || py < 0 || pz < 0 || px >= c.res || py >= c.res || pz >= c.res || c.at(px, py, pz)) return null;
        long[] b = c.bits.clone(); set(b, c.res, px, py, pz, true);
        return new Carve(c.mat, c.matMeta, c.res, -1, b);
    }

    /** A carve cut to a template's shape (only what both have stays); null when the template takes nothing. */
    public static Carve toTemplate(Carve c, Carve shape) {
        Carve f = fine(c), s = fine(shape);
        long[] b = f.bits.clone();
        for (int i = 0; i < b.length; i++) b[i] &= s.bits[i];
        boolean same = true; for (int i = 0; i < b.length; i++) same &= b[i] == f.bits[i];
        return same ? null : new Carve(c.mat, c.matMeta, 16, -1, b);
    }

    // ---- runes --------------------------------------------------------------------------------------------------------
    /** Eight runes of the old standing stones, drawn on a 12 x 12 grid ('#' cut). All original. */
    public static final String[] RUNE_NAMES = {"STANE", "WATTER", "GLEN", "CAIRN", "HAAR", "FIRE", "KIN", "ROAD"};
    static final String[][] RUNES = {
            {"....####....", "...#....#...", "..#......#..", ".#...##...#.", ".#..#..#..#.", ".#..#..#..#.", ".#...##...#.", "..#......#..", "...#....#...", "....####....", "............", "............"},
            {"#..#..#..#..", ".#..#..#..#.", "..#..#..#..#", "............", "#..#..#..#..", ".#..#..#..#.", "..#..#..#..#", "............", "#..#..#..#..", ".#..#..#..#.", "..#..#..#..#", "............"},
            {"#..........#", ".#........#.", "..#......#..", "...#....#...", "....#..#....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", "....####...."},
            {".....##.....", "....####....", "............", "...######...", "..########..", "............", ".##########.", "############", "............", "############", "############", "............"},
            {"............", "##..##..##..", "..##..##..##", "............", "##..##..##..", "..##..##..##", "............", "##..##..##..", "..##..##..##", "............", ".##########.", "............"},
            {".....##.....", "....#..#....", "...#....#...", "..#..##..#..", ".#..#..#..#.", "#..#....#..#", "#..#....#..#", ".#..#..#..#.", "..#......#..", "...######...", "............", "############"},
            {"##........##", "##........##", "..#......#..", "...#....#...", "....####....", "....#..#....", "....#..#....", "....####....", "...#....#...", "..#......#..", "##........##", "##........##"},
            {"#...........", "#...........", "##..........", ".#..........", ".##.........", "..##........", "...##.......", "....###.....", "......###...", "........####", "...........#", "...........#"}};

    /** Cuts a rune two sixteenths deep into one face of a carve (dir: the face, as the mesher). Null when nothing changes. */
    public static Carve rune(Carve c, int rune, int dir) {
        Carve f = fine(c);
        long[] b = f.bits.clone();
        String[] g = RUNES[Math.floorMod(rune, RUNES.length)];
        boolean any = false;
        for (int row = 0; row < 12; row++) for (int col = 0; col < 12; col++) {
            if (g[row].charAt(col) != '#') continue;
            int u = col + 2, v = 13 - row;   // centred, upright
            int x, y, z;
            switch (dir) {
                case 0 -> { x = u; z = 15 - v; y = 15; }
                case 1 -> { x = u; z = v; y = 0; }
                case 2 -> { x = u; y = v; z = 15; }
                case 3 -> { x = 15 - u; y = v; z = 0; }
                case 4 -> { z = 15 - u; y = v; x = 15; }
                default -> { z = u; y = v; x = 0; }
            }
            if (f.at(x, y, z)) { set(b, 16, x, y, z, false); any = true; }
            int[] in = inward(dir);   // two parts deep, so the rune reads from afar
            int x2 = x + in[0], y2 = y + in[1], z2 = z + in[2];
            if (f.at(x2, y2, z2)) { set(b, 16, x2, y2, z2, false); any = true; }
        }
        return any ? new Carve(c.mat, c.matMeta, 16, -1, b) : null;
    }
    static int[] inward(int dir) {
        return switch (dir) { case 0 -> new int[]{0, -1, 0}; case 1 -> new int[]{0, 1, 0}; case 2 -> new int[]{0, 0, -1}; case 3 -> new int[]{0, 0, 1}; case 4 -> new int[]{-1, 0, 0}; default -> new int[]{1, 0, 0}; };
    }

    // ---- templates ---------------------------------------------------------------------------------------------------
    /** A template's tag: 0 blank, 1..8 a rune, otherwise (top bit) a remembered shape's number in the realm's book. */
    public static final List<int[]> BOOK = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static int remember(Carve c) {
        int[] v = encode(new Carve(c.mat, c.matMeta, c.res, -1, c.bits));
        for (int i = 0; i < BOOK.size(); i++) if (java.util.Arrays.equals(BOOK.get(i), v)) return 0x80000000 | i;
        BOOK.add(v); saveBook();
        return 0x80000000 | (BOOK.size() - 1);
    }
    public static Carve remembered(int tag) {
        if ((tag & 0x80000000) == 0) return null;
        int i = tag & 0x7FFFFFFF;
        try { return i < BOOK.size() ? decode(BOOK.get(i)) : null; } catch (RuntimeException e) { return null; }
    }
    public static int runeOf(int tag) { return (tag & 0x80000000) == 0 && tag >= 1 && tag <= RUNES.length ? tag - 1 : -1; }
    public static String templateName(int tag) {
        if (tag == 0) return "BLANK MASONRY TEMPLATE";
        int r = runeOf(tag);
        if (r >= 0) return "MASONRY TEMPLATE: RUNE OF " + RUNE_NAMES[r];
        return remembered(tag) != null ? "MASONRY TEMPLATE: A CARVED SHAPE" : "MASONRY TEMPLATE";
    }
    static Path bookFile() { return dir == null ? null : dir.resolve("templates.txt"); }
    static void loadBook() {
        BOOK.clear();
        Path f = bookFile();
        if (f == null || !Files.isRegularFile(f)) return;
        try { for (String l : Files.readAllLines(f)) { if (l.isBlank()) continue; String[] p = l.trim().split(" "); int[] v = new int[p.length]; for (int i = 0; i < p.length; i++) v[i] = Integer.parseInt(p[i]); BOOK.add(v); } }
        catch (Exception e) { System.err.println("[MASONRY] templates: " + e); }
    }
    static void saveBook() {
        Path f = bookFile();
        if (f == null) return;
        List<String> lines = new ArrayList<>();
        for (int[] v : BOOK) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < v.length; i++) { if (i > 0) sb.append(' '); sb.append(v[i]); } lines.add(sb.toString()); }
        try { Files.createDirectories(f.getParent()); MarshintineRegionStorage.writeAtomic(f, lines); } catch (Exception e) { System.err.println("[MASONRY] templates: " + e); }
    }
    /** Opens a realm's carvings and its template book. */
    public static void openRealm(Path realmFolder) { open(realmFolder); loadBook(); }

    // ---- the pouch ----------------------------------------------------------------------------------------------------
    /** A pouch's tag: top bit, material in bits 23..30, its state's low four bits in 19..22, units in 0..18. */
    public static int pouchTag(int mat, int matMeta, int units) { return units <= 0 ? 0 : 0x80000000 | (mat & 0xFF) << 23 | (matMeta & 0xF) << 19 | Math.min(units, (1 << 19) - 1); }
    public static int pouchUnits(int tag) { return (tag & 0x80000000) == 0 ? 0 : tag & 0x7FFFF; }
    public static int pouchMat(int tag) { return tag >>> 23 & 0xFF; }
    public static int pouchMeta(int tag) { return tag >>> 19 & 0xF; }
    public static int pouchCap() { return (1 << 19) - 1; }
    public static String pouchName(int tag) {
        int u = pouchUnits(tag);
        if (u == 0) return "EMPTY BIT POUCH";
        return "BIT POUCH: " + materialName(pouchMat(tag), pouchMeta(tag)) + " - " + (u / UNITS) + " BLOCKS AND " + (u % UNITS) + "/4096";
    }

    // ---- aiming at a part --------------------------------------------------------------------------------------------
    /**
     * Follows a ray (world origin and direction) through a block cell at a grain and gives the first part it meets:
     * {px, py, pz, face dir it came in through} or null. A null carve means a whole block.
     */
    public static int[] aim(Carve c, int res, int bx, int by, int bz, double ox, double oy, double oz, double dx, double dy, double dz) {
        // into the cell's own frame, in parts
        double sx = (ox - bx) * res, sy = (oy - by) * res, sz = (oz - bz) * res;
        double t0 = 0, t1 = Double.MAX_VALUE;
        double[] o = {sx, sy, sz}, d = {dx, dy, dz};
        int enter = -1;
        for (int k = 0; k < 3; k++) {
            if (Math.abs(d[k]) < 1e-12) { if (o[k] < 0 || o[k] > res) return null; continue; }
            double a = (0 - o[k]) / d[k], b = (res - o[k]) / d[k];
            int fa = k == 0 ? 5 : k == 1 ? 1 : 3, fb = k == 0 ? 4 : k == 1 ? 0 : 2;   // the face you come in through
            if (a > b) { double t = a; a = b; b = t; int f = fa; fa = fb; fb = f; }
            if (a > t0) { t0 = a; enter = fa; }
            if (b < t1) t1 = b;
        }
        if (t0 > t1) return null;
        double ex = o[0] + d[0] * (t0 + 1e-7), ey = o[1] + d[1] * (t0 + 1e-7), ez = o[2] + d[2] * (t0 + 1e-7);
        int x = clampI((int) Math.floor(ex), res), y = clampI((int) Math.floor(ey), res), z = clampI((int) Math.floor(ez), res);
        int stepX = d[0] > 0 ? 1 : -1, stepY = d[1] > 0 ? 1 : -1, stepZ = d[2] > 0 ? 1 : -1;
        double tdx = Math.abs(1 / (d[0] == 0 ? 1e-12 : d[0])), tdy = Math.abs(1 / (d[1] == 0 ? 1e-12 : d[1])), tdz = Math.abs(1 / (d[2] == 0 ? 1e-12 : d[2]));
        double tmx = d[0] == 0 ? Double.MAX_VALUE : ((d[0] > 0 ? x + 1 - ex : ex - x) * tdx);
        double tmy = d[1] == 0 ? Double.MAX_VALUE : ((d[1] > 0 ? y + 1 - ey : ey - y) * tdy);
        double tmz = d[2] == 0 ? Double.MAX_VALUE : ((d[2] > 0 ? z + 1 - ez : ez - z) * tdz);
        int face = enter < 0 ? 0 : enter;
        for (int i = 0; i < res * 3 + 3; i++) {
            if (x < 0 || y < 0 || z < 0 || x >= res || y >= res || z >= res) return null;
            if (c == null || c.at(x, y, z)) return new int[]{x, y, z, face};
            if (tmx < tmy && tmx < tmz) { x += stepX; tmx += tdx; face = stepX > 0 ? 5 : 4; }
            else if (tmy < tmz) { y += stepY; tmy += tdy; face = stepY > 0 ? 1 : 0; }
            else { z += stepZ; tmz += tdz; face = stepZ > 0 ? 3 : 2; }
        }
        return null;
    }
    static int clampI(int v, int res) { return Math.max(0, Math.min(res - 1, v)); }

    /** True when a point of the cell (0..1 each way) is inside a carved block's parts (or the cell has no record). */
    public static boolean solidAt(int bx, int by, int bz, double fx, double fy, double fz) {
        Carve c = get(bx, by, bz);
        if (c == null) return true;
        return c.at(clampI((int) (fx * c.res), c.res), clampI((int) (fy * c.res), c.res), clampI((int) (fz * c.res), c.res));
    }

    /** True when a ray (world) meets the parts of the carved block at a cell. */
    public static boolean rayHits(int bx, int by, int bz, double ox, double oy, double oz, double dx, double dy, double dz) {
        Carve c = get(bx, by, bz);
        return c == null || aim(c, c.res, bx, by, bz, ox, oy, oz, dx, dy, dz) != null;
    }

    // ---- collision ----------------------------------------------------------------------------------------------------
    /** Collision boxes of a carved block, cell-local: its parts at an eighth grain (a part counts when any of it is there), merged. */
    public static List<float[]> boxes(int x, int y, int z) {
        Carve c = get(x, y, z);
        if (c == null) return List.of(new float[]{0, 0, 0, 1, 1, 1});
        List<float[]> b = c.boxes;
        if (b == null) c.boxes = b = makeBoxes(c);
        return b;
    }
    static List<float[]> makeBoxes(Carve c) {
        int g = 8, k = c.res / g;
        boolean[] occ = new boolean[g * g * g];
        for (int y = 0; y < c.res; y++) for (int z = 0; z < c.res; z++) for (int x = 0; x < c.res; x++) if (c.at(x, y, z)) occ[(y / k * g + z / k) * g + x / k] = true;
        List<float[]> out = new ArrayList<>();
        boolean[] used = new boolean[occ.length];
        for (int y = 0; y < g; y++) for (int z = 0; z < g; z++) for (int x = 0; x < g; x++) {
            int i = (y * g + z) * g + x;
            if (!occ[i] || used[i]) continue;
            int x1 = x; while (x1 + 1 < g && occ[(y * g + z) * g + x1 + 1] && !used[(y * g + z) * g + x1 + 1]) x1++;
            int z1 = z; outer: while (z1 + 1 < g) { for (int xx = x; xx <= x1; xx++) { int j = (y * g + z1 + 1) * g + xx; if (!occ[j] || used[j]) break outer; } z1++; }
            int y1 = y; outer2: while (y1 + 1 < g) { for (int zz = z; zz <= z1; zz++) for (int xx = x; xx <= x1; xx++) { int j = ((y1 + 1) * g + zz) * g + xx; if (!occ[j] || used[j]) break outer2; } y1++; }
            for (int yy = y; yy <= y1; yy++) for (int zz = z; zz <= z1; zz++) for (int xx = x; xx <= x1; xx++) used[(yy * g + zz) * g + xx] = true;
            out.add(new float[]{x / (float) g, y / (float) g, z / (float) g, (x1 + 1) / (float) g, (y1 + 1) / (float) g, (z1 + 1) / (float) g});
        }
        return out;
    }

    // ---- faces for the mesher -----------------------------------------------------------------------------------------
    /**
     * The visible faces of a carve, merged into rectangles: groups of 7 ints {dir, layer, a0, b0, a1, b1, outer}, where
     * the rectangle spans a0..a1 by b0..b1 parts (end exclusive) on the plane of that layer, and outer is 1 for a face
     * on the block's own side (hidden by a whole block standing there), 2 for the shallow floor of a cut a part or two
     * deep (drawn in shade, so runes and lettering read). Axes: dir 0/1 (y) a = x, b = z; 2/3 (z) a = x,
     * b = y; 4/5 (x) a = z, b = y.
     */
    public static int[] faces(Carve c) {
        int[] f = c.faces;
        if (f == null) c.faces = f = makeFaces(c);
        return f;
    }
    static int[] makeFaces(Carve c) {
        int r = c.res;
        java.util.ArrayList<Integer> out = new java.util.ArrayList<>();
        boolean[] mask = new boolean[r * r];
        for (int dir = 0; dir < 6; dir++) {
            int ndx = dir == 4 ? 1 : dir == 5 ? -1 : 0, ndy = dir == 0 ? 1 : dir == 1 ? -1 : 0, ndz = dir == 2 ? 1 : dir == 3 ? -1 : 0;
            for (int layer = 0; layer < r; layer++) {
                for (int b = 0; b < r; b++) for (int a = 0; a < r; a++) {
                    int x, y, z;
                    if (dir <= 1) { x = a; z = b; y = layer; } else if (dir <= 3) { x = a; y = b; z = layer; } else { z = a; y = b; x = layer; }
                    mask[b * r + a] = c.at(x, y, z) && !c.at(x + ndx, y + ndy, z + ndz);
                }
                boolean outer = (dir == 0 || dir == 2 || dir == 4) ? layer == r - 1 : layer == 0;
                int depth = (dir == 0 || dir == 2 || dir == 4) ? r - 1 - layer : layer;   // how far in from the block's own side
                boolean shallow = depth > 0 && depth <= Math.max(1, r / 8);   // the floor of a rune or an engraving
                for (int b = 0; b < r; b++) for (int a = 0; a < r; a++) {
                    if (!mask[b * r + a]) continue;
                    int a1 = a; while (a1 + 1 < r && mask[b * r + a1 + 1]) a1++;
                    int b1 = b; grow: while (b1 + 1 < r) { for (int aa = a; aa <= a1; aa++) if (!mask[(b1 + 1) * r + aa]) break grow; b1++; }
                    for (int bb = b; bb <= b1; bb++) for (int aa = a; aa <= a1; aa++) mask[bb * r + aa] = false;
                    out.add(dir); out.add(layer); out.add(a); out.add(b); out.add(a1 + 1); out.add(b1 + 1); out.add(outer ? 1 : shallow ? 2 : 0);
                }
            }
        }
        int[] f = new int[out.size()];
        for (int i = 0; i < f.length; i++) f[i] = out.get(i);
        return f;
    }

    /** Item a masonry state drops (0 = handled when broken), or -1 when not ours. */
    public static int dropFor(int id, int meta) {
        if (isCarved(id, meta)) return 0;
        if (isMasonBench(id, meta)) return MASON_BENCH;
        if (isJoinerBench(id, meta)) return JOINER_BENCH;
        return -1;
    }

    /** What a carved block gives back when broken: {item, count, tag} lists (bench shapes come back as themselves). */
    public static List<int[]> breakDrops(Carve c) {
        List<int[]> out = new ArrayList<>();
        if (c == null) return out;
        int sh = isAutoStair(c) ? 2 : shapeOf(c.shape);   /* v0.1.164 a stair turned into a corner still comes back as stairs */
        if (sh >= 0 && sh < SHAPE_NAMES.length) { out.add(new int[]{SHAPED, 1, shapedTag(c.mat, c.matMeta, sh)}); return out; }
        int u = c.units(), blocks = u / UNITS;
        int item = itemFor(c.mat, c.matMeta);
        if (blocks > 0 && item > 0) out.add(new int[]{item, blocks, 0});
        if (u % UNITS > 0 && c.mat <= 255) out.add(new int[]{BIT_POUCH, 1, pouchTag(c.mat, c.matMeta, u % UNITS)});   /* v0.1.172 pouches hold legacy materials only */
        return out;
    }

    /** The item that places a material (its block, or the item for its state). */
    public static int itemFor(int mat, int matMeta) {
        if (matMeta == 0 && mat != HOST) return mat;
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) if (d.block && d.placeableBlockId == mat && d.placeMeta == matMeta) return d.id;
        return mat == HOST ? (matMeta == MarshintineBlockStates.STONE_RUNESTONE ? 294 : 255) : mat;
    }

    /** Units of a pouch after taking in some parts of a material (null when the pouch holds another material or is full). */
    public static int[] intoPouch(int tag, int mat, int matMeta, int units) {
        int have = pouchUnits(tag);
        if (have > 0 && (pouchMat(tag) != (mat & 0xFF) || pouchMeta(tag) != (matMeta & 0xF))) return null;
        int room = pouchCap() - have, put = Math.min(room, units);
        if (put <= 0) return null;
        return new int[]{pouchTag(mat, matMeta, have + put), put};
    }
}
