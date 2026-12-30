package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Alpha v0.1.170 The Flattening: blocks with ids above 255.
 *
 * <p>Until now a block id was one byte, and every byte was taken by v0.1.13, so new blocks had to be states of old
 * ones. A chunk now keeps a second, 16-bit layer ({@link InfiniteChunkWorld.Chunk#ext}) beside its bytes. A cell
 * holding a flattened block keeps its full id there, and its byte holds the block's <em>carrier</em>: a legacy block
 * that digs, sounds, blocks light and collides the same way. Code that reads the full id (drawing, picking, drops,
 * names, saving, co-op) sees the real block; code that only reads the byte still sees a sensible stand-in, so nothing
 * old can trip over the new ids.</p>
 *
 * <p>A flattened block's id is also its item id, starting after the last item (771). Ids are append-only, like
 * every other id in the game, and each world keeps a palette of the names it used (see
 * {@link MarshintineBlockPalette}), so a future renumbering moves saved blocks with it instead of scrambling them.</p>
 *
 * <p>The first flattened blocks are Highland stonework: drystane walling, granite setts and dressed ashlar. Their
 * faces are original art painted in memory into the free terrain extension tiles 256 and up.</p>
 */
public final class MarshintineFlatBlocks {
    private MarshintineFlatBlocks() {}

    /** The first flattened id (one past the last item of v0.1.169). */
    public static final int FIRST = 772;
    /** Ids a world may hold: the 16-bit layer stores 1..65535; 0 means "the legacy byte". */
    public static final int MAX_ID = 0xFFFF;

    public static final int DRYSTANE = 772, DRYSTANE_COPING = 773, GRANITE_SETTS = 774, WHINSTONE_ASHLAR = 775,
            SANDSTONE_ASHLAR = 776, MOSSY_DRYSTANE = 777;
    public static final int LAST = 777;

    /** Terrain extension tiles (index i is column i % 16, row 16 + i / 16): 256 and up were free in v0.1.169. */
    public static final int T_DRYSTANE = 256, T_COPING_TOP = 257, T_COPING_SIDE = 258, T_SETTS = 259, T_WHIN = 260,
            T_SANDSTONE = 261, T_MOSSY = 262, T_MOSSY_TOP = 263;
    public static final int TILE_FIRST = 256, TILE_LAST = 263;

    /** Shapes a flattened block can take (v0.1.171). */
    public static final int SHAPE_CUBE = 0, SHAPE_PANE = 1, SHAPE_SLAB = 2, SHAPE_BARS = 3, SHAPE_DOOR = 4, SHAPE_TRAPDOOR = 5,
            SHAPE_LOG = 6, SHAPE_SPRITE = 7, SHAPE_CARPET = 8, SHAPE_CROP = 9;   /* v0.1.185 a crop drawn as a # of four planes */   /* v0.1.179 a carpet a sixteenth of a block thick */   /* v0.1.178: a log lying along its axis (top = cut end, side = bark, bottom = bark turned); a crossed sprite (saplings) */   /* v0.1.172 doors and trapdoors */
    /** Def flags (v0.1.172): opens by hand (doors and trapdoors; without it only a Marshdust signal moves it). */
    public static final int FLAG_HAND_OPEN = 1;
    /** v0.1.178: drawn in its own colours (leaves that aren't tinted by the biome). */
    public static final int FLAG_OWN_COLOUR = 2;

    /**
     * One flattened block: its key (named marshintine:key), display name, carrier, tiles for top, sides and bottom, and
     * (v0.1.171) its shape, whether its faces are see-through (drawn in the translucent pass), the legacy block it digs
     * like and the one it sounds like.
     */
    public record Def(int id, String key, String name, int carrier, int top, int side, int bottom, String about,
                      int shape, boolean translucent, int mineAs, int soundAs, int flags) {
        public Def(int id, String key, String name, int carrier, int top, int side, int bottom, String about) {
            this(id, key, name, carrier, top, side, bottom, about, SHAPE_CUBE, false, carrier, carrier, 0);
        }
        public Def(int id, String key, String name, int carrier, int top, int side, int bottom, String about, int shape, boolean translucent, int mineAs, int soundAs) {
            this(id, key, name, carrier, top, side, bottom, about, shape, translucent, mineAs, soundAs, 0);
        }
        public boolean handOpen() { return (flags & FLAG_HAND_OPEN) != 0; }
        public boolean ownColour() { return (flags & FLAG_OWN_COLOUR) != 0; }
    }

    /** v0.1.172: which terrain extension tiles belong in the translucent pass (set as see-through blocks are defined). */
    private static final boolean[] TRANSLUCENT_TILES = new boolean[1024];

    private static final Map<Integer, Def> BY_ID = new LinkedHashMap<>();
    private static final Map<String, Def> BY_KEY = new LinkedHashMap<>();

    static void def(Def d) {
        if (d.id() < FIRST || d.id() > MAX_ID) throw new IllegalStateException("flattened ids start at " + FIRST + ": " + d.id());
        if (d.carrier() <= 0 || d.carrier() > 255) throw new IllegalStateException("a carrier is a legacy block: " + d.carrier());
        if (BY_ID.put(d.id(), d) != null || BY_KEY.put(d.key(), d) != null) throw new IllegalStateException("duplicate flattened block " + d);
        if (d.translucent()) for (int t : new int[]{d.top(), d.side(), d.bottom()}) if (t >= 0 && t < TRANSLUCENT_TILES.length) TRANSLUCENT_TILES[t] = true;
    }

    /** Smooth Stone: a plain stone cube with no behaviour of its own in its default state (digs with a pickaxe). */
    public static final int STONE_CARRIER = MarshintineStates114.STONE_HOST;

    static {
        def(new Def(DRYSTANE, "drystane", "DRYSTANE", STONE_CARRIER, T_DRYSTANE, T_DRYSTANE, T_DRYSTANE,
                "Craft: Highland Slate and gravel, two of each crossed, make 4. Field stones laid dry, with no mortar, the way the old dykes were built"));
        def(new Def(DRYSTANE_COPING, "drystane_coping", "DRYSTANE COPING", STONE_CARRIER, T_COPING_TOP, T_COPING_SIDE, T_DRYSTANE,
                "Craft: 3 Drystane in a row make 3. The upright stones that cap a dyke"));
        def(new Def(GRANITE_SETTS, "granite_setts", "GRANITE SETTS", STONE_CARRIER, T_SETTS, T_SETTS, T_SETTS,
                "Craft: 4 Granite make 4. Squared granite blocks for roads and closes"));
        def(new Def(WHINSTONE_ASHLAR, "whinstone_ashlar", "WHINSTONE ASHLAR", STONE_CARRIER, T_WHIN, T_WHIN, T_WHIN,
                "Craft: Basalt and Highland Slate, two of each crossed, make 4. Dark whinstone dressed into long, square-cut blocks"));
        def(new Def(SANDSTONE_ASHLAR, "sandstone_ashlar", "SANDSTONE ASHLAR", STONE_CARRIER, T_SANDSTONE, T_SANDSTONE, T_SANDSTONE,
                "Craft: 4 Sandstone make 4. Warm sandstone dressed for the fronts of fine houses"));
        def(new Def(MOSSY_DRYSTANE, "mossy_drystane", "MOSSY DRYSTANE", STONE_CARRIER, T_MOSSY_TOP, T_MOSSY, T_DRYSTANE,
                "Craft: Drystane and Lush Cave Moss side by side. An old dyke the moss has taken"));
        MarshintineGlassworks.register();   // v0.1.171 Glassworks: glass, panes, slabs and bars
        MarshintineGlassworks2.register();   // v0.1.172 Glassworks II: copper, copper glass, doors, trapdoors and more bars
        MarshintineSmokeworks.register();   /* v0.1.177 the Smokehouse and the Bloomery */
        MarshintineWoods.register();   /* v0.1.178 Highland Woods: Scots pine, rowan and alder */
        MarshintineWoods.registerStonecrust();
        MarshintineColour.register();   /* v0.1.179 World of Colour: wool, carpets, tartan, harling */
        MarshintinePottery.register();   /* v0.1.180 pottery and flower pots */
        MarshintineBottles.register();   /* v0.1.181 sea shale, the press, bottles, jars and crocks */
        MarshintineDrying.register();   /* v0.1.182 the drying rack */
        MarshintineLarder.register();   /* v0.1.185 the Highland Larder: crops, the cooking pot, plates */
    }

    public static boolean isFlat(int id) { return id >= FIRST && BY_ID.containsKey(id); }
    public static Def get(int id) { return BY_ID.get(id); }
    public static Def byKey(String key) { return BY_KEY.get(key); }
    public static Iterable<Def> all() { return BY_ID.values(); }
    public static int count() { return BY_ID.size(); }

    /** The legacy block standing in for a flattened id (Smooth Stone for an id this build doesn't know). */
    public static int carrier(int id) { Def d = BY_ID.get(id); return d == null ? STONE_CARRIER : d.carrier(); }
    /** v0.1.171: the legacy block a flattened block digs like (speed, the right tool, whether it drops). */
    public static int mineAs(int id) { Def d = BY_ID.get(id); return d == null ? carrier(id) : d.mineAs(); }
    /** v0.1.171: the legacy block a flattened block sounds like. */
    public static int soundAs(int id) { Def d = BY_ID.get(id); return d == null ? carrier(id) : d.soundAs(); }
    public static int shape(int id) { Def d = BY_ID.get(id); return d == null ? SHAPE_CUBE : d.shape(); }
    /** v0.1.178: true for a flattened block drawn in its own colours. */
    public static boolean ownColour(int id) { Def d = BY_ID.get(id); return d != null && d.ownColour(); }
    /**
     * v0.1.178: a log's face tile {column, row} for its state (axis in bits 0..1, as the timber log's) and face direction
     * (the mesher's: 0 up, 1 down, 2/3 the z faces, 4/5 the x faces): the cut end where the log's axis comes out, the
     * bark elsewhere, turned where the grain runs across the face.
     */
    public static int[] logTile(int id, int meta, int dir) {
        Def d = BY_ID.get(id);
        if (d == null) return null;
        int axis = meta & 3;
        boolean end = (axis == 0 && dir <= 1) || (axis == 1 && dir >= 4) || (axis == 2 && (dir == 2 || dir == 3));
        if (end) return MarshintineAtlasExt.tile(d.top());
        boolean turned = axis == 1 || (axis == 2 && dir >= 4);
        return MarshintineAtlasExt.tile(turned ? d.bottom() : d.side());
    }
    /** v0.1.171: true for a tile whose see-through faces belong in the translucent pass (tinted and textured glass). */
    public static boolean translucentTile(int col, int row) {
        int i = (row - 16) * 16 + col;
        return i >= 0 && i < TRANSLUCENT_TILES.length && col >= 0 && col < 16 && TRANSLUCENT_TILES[i];
    }

    /** Atlas tile {column, row} of a face: 0 top, 1 sides, 2 bottom (the mesher's convention). Null for an unknown id. */
    public static int[] tile(int id, int face) {
        Def d = BY_ID.get(id);
        if (d == null) return null;
        return MarshintineAtlasExt.tile(face == 0 ? d.top() : face == 2 ? d.bottom() : d.side());
    }

    // ---- drops: whoever breaks a flattened block gets the block, whichever path broke it ----------------------------
    private static final int RING = 16;
    private static final int[][] REPLACED = new int[RING][4];
    private static int ringAt = 0;

    /** Told by the world when a flattened block's cell is overwritten (dug, blasted, flooded, replaced). */
    static synchronized void noteReplaced(int x, int y, int z, int id) {
        forgetLocked(x, y, z);
        int[] r = REPLACED[ringAt]; r[0] = x; r[1] = y; r[2] = z; r[3] = id;
        ringAt = (ringAt + 1) % RING;
        live++;
    }

    private static volatile int live = 0;

    /** Told by the world when any other block is set at a cell: a record left there is stale (nobody dropped it). */
    static void forget(int x, int y, int z) {
        if (live == 0) return;
        synchronized (MarshintineFlatBlocks.class) { forgetLocked(x, y, z); }
    }
    private static void forgetLocked(int x, int y, int z) {
        for (int[] r : REPLACED) if (r[3] != 0 && r[0] == x && r[1] == y && r[2] == z) { r[3] = 0; live--; }
    }

    /**
     * The flattened block that last stood at (x, y, z) when the drop code is handed its carrier, or 0. Each record is
     * used once, so a later legacy block broken at the same place never drops the old flattened block again.
     */
    public static synchronized int takeReplaced(int x, int y, int z, int carrier) {
        for (int k = 1; k <= RING; k++) {
            int[] r = REPLACED[Math.floorMod(ringAt - k, RING)];
            if (r[3] != 0 && r[0] == x && r[1] == y && r[2] == z) {
                int id = r[3];
                r[3] = 0; live--;
                return carrier(id) == (carrier & 0xFF) ? id : 0;
            }
        }
        return 0;
    }

    /** Tests only. */
    static synchronized void clearReplaced() { for (int[] r : REPLACED) r[3] = 0; live = 0; }

    // ---- crafting ---------------------------------------------------------------------------------------------------
    /** Crafting grid recipes (item ids, row by row, trimmed to h x w). */
    public static int[] recipe(int[] p, int h, int w) {
        int slate = 3, gravel = 98, moss = 94, granite = 350, basalt = 349, sandstone = 229;
        if (h == 2 && w == 2 && ((p[0] == slate && p[1] == gravel && p[2] == gravel && p[3] == slate) || (p[0] == gravel && p[1] == slate && p[2] == slate && p[3] == gravel)))
            return new int[]{DRYSTANE, 4};
        if (h == 1 && w == 3 && p[0] == DRYSTANE && p[1] == DRYSTANE && p[2] == DRYSTANE) return new int[]{DRYSTANE_COPING, 3};
        if (h == 1 && w == 2 && ((p[0] == DRYSTANE && p[1] == moss) || (p[0] == moss && p[1] == DRYSTANE))) return new int[]{MOSSY_DRYSTANE, 1};
        if (h == 2 && w == 2 && all4(p, granite)) return new int[]{GRANITE_SETTS, 4};
        if (h == 2 && w == 2 && ((p[0] == basalt && p[1] == slate && p[2] == slate && p[3] == basalt) || (p[0] == slate && p[1] == basalt && p[2] == basalt && p[3] == slate)))
            return new int[]{WHINSTONE_ASHLAR, 4};   // four basalt alone already make Dark Slate Bricks
        if (h == 2 && w == 2 && all4(p, sandstone)) return new int[]{SANDSTONE_ASHLAR, 4};
        int[] g1 = MarshintineGlassworks.recipe(p, h, w);
        if (g1 != null) return g1;
        int[] g2 = MarshintineGlassworks2.recipe(p, h, w);
        if (g2 != null) return g2;
        int[] g3 = MarshintineWoods.recipe(p, h, w);   /* v0.1.178 */
        if (g3 == null) g3 = MarshintineColour.recipe(p, h, w);   /* v0.1.179 */
        if (g3 == null) g3 = MarshintinePottery.recipe(p, h, w);   /* v0.1.180 */
        if (g3 == null) g3 = MarshintineBottles.recipe(p, h, w);   /* v0.1.181 */
        if (g3 == null) g3 = MarshintineDrying.recipe(p, h, w);   /* v0.1.182 */
        if (g3 == null) g3 = MarshintineLarder.recipe(p, h, w);   /* v0.1.185 */
        return g3 != null ? g3 : MarshintineSmokeworks.recipe(p, h, w);   /* v0.1.177 */
    }
    private static boolean all4(int[] p, int id) { return p[0] == id && p[1] == id && p[2] == id && p[3] == id; }

    // ---- pictures -----------------------------------------------------------------------------------------------------
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) {
            int[] at = MarshintineAtlasExt.tile(t);
            MarshintineAtlasExt.paint(sheet, w, at[0] * cell, at[1] * cell, cell, face16(t));
        }
        MarshintineGlassworks.paintTerrain(sheet, w, cell);   /* v0.1.171 */
        MarshintineGlassworks2.paintTerrain(sheet, w, cell);   /* v0.1.172 */
        MarshintineSmokeworks.paintTerrain(sheet, w, cell);   /* v0.1.177 */
        MarshintineWoods.paintTerrain(sheet, w, cell);   /* v0.1.178 */
        MarshintineColour.paintTerrain(sheet, w, cell);   /* v0.1.179 */
        MarshintinePottery.paintTerrain(sheet, w, cell);   /* v0.1.180 */
        MarshintineBottles.paintTerrain(sheet, w, cell);   /* v0.1.181 */
        MarshintineDrying.paintTerrain(sheet, w, cell);   /* v0.1.182 */
        MarshintineLarder.paintTerrain(sheet, w, cell);   /* v0.1.185 */
    }

    /** The item picture of a flattened block: a little cube of its own faces. */
    public static int[] icon16(int id) {
        Def d = BY_ID.get(id);
        if (d == null) return null;
        if (MarshintineGlassworks.owns(id)) return MarshintineGlassworks.icon16(d);   /* v0.1.171 */
        if (MarshintineGlassworks2.owns(id)) return MarshintineGlassworks2.icon16(d);   /* v0.1.172 */
        if (MarshintineSmokeworks.owns(id)) return MarshintineSmokeworks.icon16(id);   /* v0.1.177 */
        if (MarshintineWoods.owns(id)) return MarshintineWoods.icon16(id);   /* v0.1.178 */
        if (MarshintineColour.owns(id)) return MarshintineColour.icon16(id);   /* v0.1.179 */
        if (MarshintinePottery.owns(id)) return MarshintinePottery.icon16(id);   /* v0.1.180 */
        if (MarshintineBottles.owns(id)) return MarshintineBottles.icon16(id);   /* v0.1.181 */
        if (MarshintineDrying.owns(id)) return MarshintineDrying.icon16(id);   /* v0.1.182 */
        if (MarshintineLarder.owns(id)) return MarshintineLarder.icon16(id);   /* v0.1.185 */
        if (MarshintineIndustry.drawsIcon(id)) return MarshintineSmokeworksArt.down16(MarshintineIndustry.iconAt(id, 64), 64);   /* v0.1.222 */
        if (MarshintineCozy.owns(id)) return MarshintineCozy.icon16(id);   /* v0.1.188 */
        int[] t = new int[256];
        if (id == MarshintineIndustry.PAVING) { int[] f = MarshintineIndustry.pavingFace(16); MarshintineAtlasExt.cube(t, f, f); return t; }   /* v0.1.228 its own painted face */
        MarshintineAtlasExt.cube(t, face16(d.top()), face16(d.side()));
        return t;
    }

    static int h(int a, int b, int c) { return MarshintineAtlasExt.hash(a, b, c); }
    static int grey(int v) { v = Math.max(0, Math.min(255, v)); return 0xFF000000 | v << 16 | v << 8 | v; }
    static int rgb(double r, double g, double b) {
        int R = (int) Math.max(0, Math.min(255, r)), G = (int) Math.max(0, Math.min(255, g)), B = (int) Math.max(0, Math.min(255, b));
        return 0xFF000000 | R << 16 | G << 8 | B;
    }

    /** A 16 x 16 face. */
    public static int[] face16(int tile) {
        return switch (tile) {
            case T_DRYSTANE -> drystane(0, false);
            case T_MOSSY -> drystane(0, true);
            case T_MOSSY_TOP -> mossTop();
            case T_COPING_TOP -> copingTop();
            case T_COPING_SIDE -> copingSide();
            case T_SETTS -> setts();
            case T_WHIN -> ashlar(0xFF3A3F47, 0xFF2A2E35, 0xFF555B65, 31);
            case T_SANDSTONE -> ashlar(0xFFC7A27A, 0xFF9C7B57, 0xFFE0C29C, 47);
            default -> new int[256];
        };
    }

    /**
     * Drystane: rough field stones of different sizes, each with its own grey, lit from the top left, packed with dark
     * gaps and the odd pinning stone between them; a few specks of pale lichen. The stones are laid out from a fixed
     * list so the tile always repeats cleanly.
     */
    static int[] drystane(int seed, boolean moss) {
        int[][] stones = {   // x0, y0, x1, y1 (inclusive): rough courses of big field stones, with pinning stones in the gaps
                {0, 0, 6, 3}, {8, 0, 15, 4}, {0, 5, 4, 9}, {6, 5, 12, 8}, {14, 6, 15, 10}, {6, 10, 12, 15}, {0, 11, 4, 15},
                {14, 12, 15, 15}, {13, 1, 13, 1}, {5, 4, 5, 4}, {13, 11, 13, 11}};
        int[] t = new int[256];
        int gap = 0xFF3C3E42;
        for (int i = 0; i < 256; i++) t[i] = MarshintineAtlasExt.shade(gap, 0.85f + (h(i, seed, 31) & 15) / 60f);
        for (int s = 0; s < stones.length; s++) {
            int[] r = stones[s];
            int base = 118 + (h(s, seed, 3) & 47);
            float warm = ((h(s, seed, 9) & 15) - 7) / 7f;   // some stones lean brown, some blue
            int wdt = r[2] - r[0] + 1, hgt = r[3] - r[1] + 1;
            for (int y = r[1]; y <= r[3]; y++) for (int x = r[0]; x <= r[2]; x++) {
                boolean edgeL = x == r[0], edgeR = x == r[2], edgeT = y == r[1], edgeB = y == r[3];
                if ((edgeL || edgeR) && (edgeT || edgeB) && wdt > 2 && hgt > 2) continue;   // rounded corners
                double u = (x - r[0] + 0.5) / wdt, v = (y - r[1] + 0.5) / hgt;
                double val = base + 22 * (0.5 - v) + 12 * (0.5 - u);                        // lit from the top left, rounded
                if (edgeB || edgeR) val -= 14;
                val += ((h(x, y, 17 + seed) & 15) - 7) * 1.2;                                // grain
                t[y * 16 + x] = rgb(val + warm * 7, val + warm * 3, val - warm * 6);
            }
        }
        for (int k = 0; k < 5; k++) {   // lichen
            int x = h(k, seed, 41) & 15, y = h(k, seed, 43) & 15;
            t[y * 16 + x] = MarshintineAtlasExt.mix(t[y * 16 + x], 0xFFC2CC9E, 0.7f);
        }
        if (moss) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int n = h(x / 2, y / 2, 77) & 15;
            boolean dark = ((t[y * 16 + x] >> 8) & 255) < 80;
            if (dark ? n < 11 : (n < 4 || (y < 3 && n < 8)))   // moss gathers in the gaps and on the tops
                t[y * 16 + x] = MarshintineAtlasExt.mix(0xFF41682C, 0xFF7FA84A, (h(x, y, 5) & 255) / 255f);
        }
        return t;
    }

    static int[] mossTop() {
        int[] t = drystane(0, true);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((h(x / 2, y / 3, 91) & 7) < 5)
            t[y * 16 + x] = MarshintineAtlasExt.mix(0xFF3E6429, 0xFF86B04F, (h(x, y, 13) & 255) / 255f);
        return t;
    }

    /** Coping stone widths and how far each stands up (shared by the top and the side so they line up). */
    private static final int[] COPE_W = {3, 2, 4, 3, 2, 2}, COPE_DROP = {1, 0, 2, 0, 1, 2};

    /** Coping seen from above: the thin tops of upright stones in a row, each its own grey, with dark joints. */
    static int[] copingTop() {
        int[] t = new int[256];
        int x = 0;
        for (int s = 0; x < 16; s++) {
            int wdt = COPE_W[s % COPE_W.length], base = 112 + (h(s, 5, 2) & 47);
            for (int xx = x; xx < Math.min(16, x + wdt); xx++) for (int y = 0; y < 16; y++) {
                boolean joint = xx == x + wdt - 1 || ((y + s * 5) % 9 == 0 && xx > x);   // the stones are not all one length
                double v = joint ? 58 : base + (xx == x ? 16 : 0) + ((h(xx, y, 7) & 15) - 7) * 1.3;
                t[y * 16 + xx] = grey((int) v);
            }
            x += wdt;
        }
        return t;
    }

    /** Coping from the side: rough stones stood on end, of different widths and heights, over a course of drystane. */
    static int[] copingSide() {
        int[] t = drystane(3, false);
        int gap = 0xFF3C3E42;
        for (int y = 0; y < 9; y++) for (int xx = 0; xx < 16; xx++) t[y * 16 + xx] = gap;
        int x = 0;
        for (int s = 0; x < 16; s++) {
            int wdt = COPE_W[s % COPE_W.length], top = COPE_DROP[s % COPE_DROP.length], base = 116 + (h(s, 5, 2) & 47);
            for (int xx = x; xx < Math.min(16, x + wdt - 1); xx++) for (int y = top; y < 9; y++) {
                if (y == top && (xx == x || xx == x + wdt - 2) && wdt > 2) continue;   // rounded shoulders
                double v = base + 18 * (0.5 - (y - top) / 9.0) + (xx == x ? 12 : 0) + ((h(xx, y, 11) & 15) - 7) * 1.2;
                t[y * 16 + xx] = grey((int) v);
            }
            x += wdt;
        }
        return t;
    }

    /** Granite setts: squared, pinkish-grey blocks in staggered courses, speckled with feldspar and mica. */
    static int[] setts() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int course = y / 4, off = (course & 1) * 3, xx = Math.floorMod(x + off, 6), yy = y % 4, sett = (x + off) / 6 + course * 7;
            boolean joint = yy == 3 || xx == 5;
            if (joint) { t[y * 16 + x] = 0xFF3B3532; continue; }
            int base = 140 + (h(sett, 2, 9) & 31);
            double v = base + (yy == 0 || xx == 0 ? 16 : 0) - (yy == 2 || xx == 4 ? 12 : 0);
            int sp = h(x, y, 23) & 31;
            double r = v + 10, g = v - 2, b = v - 4;
            if (sp < 3) { r = 214; g = 176; b = 162; }   // pink feldspar
            else if (sp < 6) { r = g = b = v - 45; }     // dark mica
            else if (sp == 6) { r = g = b = 232; }       // a glint of quartz
            t[y * 16 + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Ashlar: two long dressed blocks a course, fine joints, faint diagonal tooling and the stone's own bedding lines. */
    static int[] ashlar(int base, int joint, int light, int seed) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int course = y / 8, off = (course & 1) * 4, xx = Math.floorMod(x + off, 8), yy = y % 8;
            if (yy == 7 || xx == 7) { t[y * 16 + x] = joint; continue; }
            int c = base;
            if (yy == 0 || xx == 0) c = MarshintineAtlasExt.mix(base, light, 0.55f);   // arrised edge catches the light
            if (((x + y + seed) % 3) == 0) c = MarshintineAtlasExt.shade(c, 0.94f);     // tooling
            if (((y * 5 + seed) % 7) == 0 && (h(x, y, seed) & 3) != 0) c = MarshintineAtlasExt.shade(c, 0.9f);   // bedding
            t[y * 16 + x] = MarshintineAtlasExt.shade(c, 1f + ((h(x, y, seed + 1) & 15) - 7) / 120f);
        }
        return t;
    }
}
