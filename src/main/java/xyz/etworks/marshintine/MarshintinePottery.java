package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.180 Pottery and Flower Pots.
 *
 * <ul>
 * <li>Clay is shaped at the workbench into an <b>unfired</b> pot, jug, urn or flower pot, each a small 3D model you can set
 *     down. A kiln fires it to <b>terracotta</b>.</li>
 * <li>A fired pot, jug, urn or flower pot and a dye make it <b>glazed</b> in the nearest of eight glazes.</li>
 * <li>A <b>Potter's Knife</b> used on a set-down unfired pot or urn carves it; each use carves the next of five designs
 *     (knotwork, spirals, a Pictish-style beast, a stag, a salmon) and then back to plain. Fire it to keep the carving.</li>
 * <li>A fired or glazed <b>flower pot</b> takes any flower, sapling, fern, bush or toadstool; use it with an empty hand to
 *     take the plant back out.</li>
 * </ul>
 * Kept in the realm file {@code data/flowerpots.txt} (key and plant item per line).
 */
public final class MarshintinePottery {
    private MarshintinePottery() { }

    public static final int POT = 0, JUG = 1, URN = 2, FLOWER_POT = 3, SHAPES = 4;
    public static final int GLAZES = 8, DESIGNS = 5;
    public static final int UNFIRED0 = 998, FIRED0 = 1002, GLAZED0 = 1006, CARVED_UNFIRED0 = 1038, CARVED0 = 1048, KNIFE = 1058;
    public static final int FIRST = 998, LAST = 1058, LAST_BLOCK = 1057;
    public static final int T_CLAY = 386, T_TERRACOTTA = 387, T_GLAZE0 = 388, T_SOIL = 396, T_CARVED0 = 397, T_CARVED_UNFIRED0 = 402;
    public static final int TILE_FIRST = 386, TILE_LAST = 406;
    static final int CLAY = 168, FLINT = 141, STICK = 12, CARRIER = 195, PLANTED = 4;

    static final String[] SHAPE_NAME = {"POT", "JUG", "URN", "FLOWER POT"}, SHAPE_KEY = {"pot", "jug", "urn", "flower_pot"};
    static final String[] GLAZE_NAME = {"CELADON", "COBALT", "OXBLOOD", "HONEY", "TENMOKU", "ASH WHITE", "HEATHER", "SEA GREEN"};
    static final String[] GLAZE_KEY = {"celadon", "cobalt", "oxblood", "honey", "tenmoku", "ash_white", "heather", "sea_green"};
    public static final int[] GLAZE_RGB = {0x9CBFA0, 0x2A4C9A, 0x8A1E22, 0xC88A2E, 0x2E1E16, 0xE6E0D0, 0x8A6A9E, 0x3E8A7E};
    static final String[] DESIGN_NAME = {"KNOTWORK", "SPIRAL", "BEAST", "STAG", "SALMON"};
    static final String[] DESIGN_KEY = {"knotwork", "spiral", "beast", "stag", "salmon"};
    /** The carvable shapes: the pot and the urn (their bellies take a design). */
    static final int[] CARVABLE = {POT, URN};

    // ---- what each id is -------------------------------------------------------------------------------------------
    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isModel(int id) { return id >= FIRST && id <= LAST_BLOCK; }
    public static boolean unfired(int id) { return (id >= UNFIRED0 && id < UNFIRED0 + SHAPES) || (id >= CARVED_UNFIRED0 && id < CARVED_UNFIRED0 + 10); }
    /** The shape (POT, JUG, URN, FLOWER_POT) of a pottery block, or -1. */
    public static int shape(int id) {
        if (id >= UNFIRED0 && id < UNFIRED0 + SHAPES) return id - UNFIRED0;
        if (id >= FIRED0 && id < FIRED0 + SHAPES) return id - FIRED0;
        if (id >= GLAZED0 && id < GLAZED0 + SHAPES * GLAZES) return (id - GLAZED0) / GLAZES;
        if (id >= CARVED_UNFIRED0 && id < CARVED_UNFIRED0 + 10) return CARVABLE[(id - CARVED_UNFIRED0) / DESIGNS];
        if (id >= CARVED0 && id < CARVED0 + 10) return CARVABLE[(id - CARVED0) / DESIGNS];
        return -1;
    }
    public static int glaze(int id) { return id >= GLAZED0 && id < GLAZED0 + SHAPES * GLAZES ? (id - GLAZED0) % GLAZES : -1; }
    public static int design(int id) {
        if (id >= CARVED_UNFIRED0 && id < CARVED_UNFIRED0 + 10) return (id - CARVED_UNFIRED0) % DESIGNS;
        if (id >= CARVED0 && id < CARVED0 + 10) return (id - CARVED0) % DESIGNS;
        return -1;
    }
    public static boolean isFlowerPot(int id) { return shape(id) == FLOWER_POT && !unfired(id); }
    static int carveIndex(int shape) { return shape == POT ? 0 : shape == URN ? 1 : -1; }

    /** The tile its body is drawn with. */
    public static int bodyTile(int id) {
        int g = glaze(id), d = design(id);
        if (g >= 0) return T_GLAZE0 + g;
        if (d >= 0) return unfired(id) ? T_CARVED_UNFIRED0 + d : T_CARVED0 + d;
        return unfired(id) ? T_CLAY : T_TERRACOTTA;
    }
    /** The tile of its rim, foot and inside (carved pots are plain there). */
    public static int plainTile(int id) {
        int g = glaze(id);
        if (g >= 0) return T_GLAZE0 + g;
        return unfired(id) ? T_CLAY : T_TERRACOTTA;
    }

    // ---- registration ---------------------------------------------------------------------------------------------------
    static void def(int id, String key, String name, int tile, String about) {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, key, name, CARRIER, tile, tile, tile, about, MarshintineFlatBlocks.SHAPE_CUBE, false, CLAY, CLAY, 0));
    }
    static final String[] SHAPE_RECIPE = {"five Clay in a bowl (two over three)", "six Clay: one on top, two at the sides, three below", "seven Clay: two, two and three", "three Clay in a V"};

    static void register() {
        for (int s = 0; s < SHAPES; s++)
            def(UNFIRED0 + s, "unfired_" + SHAPE_KEY[s], "UNFIRED " + SHAPE_NAME[s], T_CLAY, "Craft: " + SHAPE_RECIPE[s] + ". Fire it in a kiln" + (s == POT || s == URN ? "; carve it first with a Potter's Knife if you like" : ""));
        for (int s = 0; s < SHAPES; s++)
            def(FIRED0 + s, "terracotta_" + SHAPE_KEY[s], "TERRACOTTA " + SHAPE_NAME[s], T_TERRACOTTA, "Fire an Unfired " + cap(SHAPE_NAME[s]) + " in a kiln. With a dye it takes a glaze" + (s == FLOWER_POT ? "; use a flower, sapling or fern on it to plant it" : ""));
        for (int s = 0; s < SHAPES; s++) for (int g = 0; g < GLAZES; g++)
            def(GLAZED0 + s * GLAZES + g, GLAZE_KEY[g] + "_" + SHAPE_KEY[s], GLAZE_NAME[g] + " " + SHAPE_NAME[s], T_GLAZE0 + g,
                    "Craft: a Terracotta " + cap(SHAPE_NAME[s]) + " and a dye (the nearest of eight glazes)" + (s == FLOWER_POT ? ". Plant a flower, sapling or fern in it" : ""));
        for (int c = 0; c < 2; c++) for (int d = 0; d < DESIGNS; d++) {
            int s = CARVABLE[c];
            def(CARVED_UNFIRED0 + c * DESIGNS + d, "unfired_" + DESIGN_KEY[d] + "_" + SHAPE_KEY[s], "UNFIRED " + DESIGN_NAME[d] + " " + SHAPE_NAME[s], T_CARVED_UNFIRED0 + d,
                    "Carve a set-down Unfired " + cap(SHAPE_NAME[s]) + " with a Potter's Knife (each use, the next design). Fire it in a kiln");
            def(CARVED0 + c * DESIGNS + d, DESIGN_KEY[d] + "_" + SHAPE_KEY[s], DESIGN_NAME[d] + " " + SHAPE_NAME[s], T_CARVED0 + d,
                    "Fire an Unfired " + cap(DESIGN_NAME[d]) + " " + cap(SHAPE_NAME[s]) + " in a kiln");
        }
    }
    static String cap(String s) { return MarshintineWoods.cap(s); }

    /** Kiln recipes: every unfired piece fires to its terracotta. */
    static List<MarshintineKiln.Recipe> kilnRecipes() {
        List<MarshintineKiln.Recipe> r = new ArrayList<>();
        for (int s = 0; s < SHAPES; s++) r.add(new MarshintineKiln.Recipe("marshintine:fire_" + SHAPE_KEY[s], UNFIRED0 + s, 1, 0, 0, FIRED0 + s, 1, 100));
        for (int k = 0; k < 10; k++) r.add(new MarshintineKiln.Recipe("marshintine:fire_carved_" + k, CARVED_UNFIRED0 + k, 1, 0, 0, CARVED0 + k, 1, 100));
        return r;
    }

    // ---- crafting --------------------------------------------------------------------------------------------------------
    static final int C = CLAY;
    static final int[][] SHAPE_GRID = {
            {C, 0, C, C, C, C},              // pot: 2x3
            {0, C, 0, C, 0, C, C, C, C},     // jug: 3x3
            {C, 0, C, C, 0, C, C, C, C},     // urn: 3x3
            {C, 0, C, 0, C, 0},              // flower pot: 2x3
    };
    static final int[] SHAPE_H = {2, 3, 3, 2};

    static int nearestGlaze(int dye) {
        int rgb = MarshintineDyes.rgb(dye);
        if (rgb < 0) return -1;
        int best = 0; long bd = Long.MAX_VALUE;
        for (int i = 0; i < GLAZES; i++) {
            int r = (GLAZE_RGB[i] >> 16 & 255) - (rgb >> 16 & 255), g = (GLAZE_RGB[i] >> 8 & 255) - (rgb >> 8 & 255), b = (GLAZE_RGB[i] & 255) - (rgb & 255);
            long d = 2L * r * r + 4L * g * g + 3L * b * b;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    public static int[] recipe(int[] p, int h, int w) {
        int n = h * w;
        if (w == 3) for (int s = 0; s < SHAPES; s++) if (h == SHAPE_H[s] && Arrays.equals(Arrays.copyOf(p, n), SHAPE_GRID[s])) return new int[]{UNFIRED0 + s, 1};
        if (h == 2 && w == 1 && p[0] == FLINT && p[1] == STICK) return new int[]{KNIFE, 1};
        if (n == 2) {
            int a = p[0], b = p[1];
            int pot = a >= FIRED0 && a < FIRED0 + SHAPES ? a : b >= FIRED0 && b < FIRED0 + SHAPES ? b : 0;
            if (pot != 0) {
                int dye = pot == a ? b : a, g = nearestGlaze(dye);
                if (g >= 0) return new int[]{GLAZED0 + (pot - FIRED0) * GLAZES + g, 1};
            }
        }
        return null;
    }

    // ---- carving ---------------------------------------------------------------------------------------------------------
    /** What a Potter's Knife makes of an unfired pot or urn: the next design, then plain again; 0 when it can't be carved. */
    public static int carveNext(int id) {
        if (id == UNFIRED0 + POT) return CARVED_UNFIRED0;
        if (id == UNFIRED0 + URN) return CARVED_UNFIRED0 + DESIGNS;
        if (id >= CARVED_UNFIRED0 && id < CARVED_UNFIRED0 + 10) {
            int c = (id - CARVED_UNFIRED0) / DESIGNS, d = (id - CARVED_UNFIRED0) % DESIGNS;
            return d + 1 < DESIGNS ? id + 1 : UNFIRED0 + CARVABLE[c];
        }
        return 0;
    }

    // ---- flower pots -----------------------------------------------------------------------------------------------------
    static final Map<String, Integer> PLANTS = new ConcurrentHashMap<>();
    static Path file;
    /** Items that grow in a pot. */
    static final int[] POTTABLE = {9, 23, 99, 100, 101, 233, 234, 235, MarshintineStates114.GORSE, MarshintineStates114.BLUEBELLS, MarshintineStates114.THISTLE,
            MarshintineWoods.PINE_SAPLING, MarshintineWoods.ROWAN_SAPLING, MarshintineWoods.ALDER_SAPLING};
    public static boolean pottable(int item) { for (int p : POTTABLE) if (p == item) return true; return false; }

    /** The terrain tile of a potted plant's sprite, or null. */
    public static int[] plantTile(int item) {
        if (item == MarshintineStates114.GORSE) return MarshintineStates114.spriteTile(9, MarshintineStates114.F_GORSE);
        if (item == MarshintineStates114.BLUEBELLS) return MarshintineStates114.spriteTile(9, MarshintineStates114.F_BLUEBELLS);
        if (item == MarshintineStates114.THISTLE) return MarshintineStates114.spriteTile(9, MarshintineStates114.F_THISTLE);
        if (item > 255) { MarshintineFlatBlocks.Def d = MarshintineFlatBlocks.get(item); return d == null ? null : MarshintineAtlasExt.tile(d.top()); }
        return MarshintineAtlasMap.terrainTile(item, 0);
    }
    public static int plantAt(int x, int y, int z) { Integer p = PLANTS.get(MarshintineStorage.chestKey(x, y, z)); return p == null ? 0 : p; }

    /** Plants (true) or takes out (false, with the plant item in out[0]) at a flower pot. Returns 0 nothing, 1 planted, 2 taken out. */
    public static int use(String key, int held, int[] out) {
        Integer have = PLANTS.get(key);
        if (have == null && pottable(held)) { PLANTS.put(key, held); return 1; }
        if (have != null && (held == 0 || !pottable(held))) { PLANTS.remove(key); out[0] = have; return 2; }
        return 0;
    }
    /** A broken flower pot gives back its plant (0 when none). */
    public static int broken(String key) { Integer p = PLANTS.remove(key); return p == null ? 0 : p; }

    public static void open(Path realmFolder) {
        PLANTS.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("flowerpots.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 2) continue;
                try { int it = Integer.parseInt(p[1]); if (pottable(it)) PLANTS.put(p[0], it); } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[POTTERY] " + e); }
    }
    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : new TreeMap<>(PLANTS).entrySet()) lines.add(e.getKey() + " " + e.getValue());
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[POTTERY] " + ex); }
    }

    // ---- the models (in sixteenths: x0 y0 z0 x1 y1 z1 part; part 0 body, 1 plain, 2 dark inside, 3 soil) ---------------
    static float[] b(float x0, float y0, float z0, float x1, float y1, float z1, int part) { return new float[]{x0, y0, z0, x1, y1, z1, part}; }
    /** A square ring (a rim) round the centre, from half-width r0 to r1. */
    static void ring(List<float[]> l, float r0, float r1, float y0, float y1, int part) {
        l.add(b(8 - r1, y0, 8 - r1, 8 + r1, y1, 8 - r0, part)); l.add(b(8 - r1, y0, 8 + r0, 8 + r1, y1, 8 + r1, part));
        l.add(b(8 - r1, y0, 8 - r0, 8 - r0, y1, 8 + r0, part)); l.add(b(8 + r0, y0, 8 - r0, 8 + r1, y1, 8 + r0, part));
    }
    /** A round layer, as near round as boxes go: a cross of two boxes makes an octagon. */
    static void layer(List<float[]> l, float r, float y0, float y1, int part) {
        float c = r * 0.70f;
        l.add(b(8 - r, y0, 8 - c, 8 + r, y1, 8 + c, part));
        l.add(b(8 - c, y0, 8 - r, 8 + c, y1, 8 + r, part));
    }
    /** An octagonal ring: its four sides and four corner pieces. */
    static void ringOct(List<float[]> l, float r0, float r1, float y0, float y1, int part) {
        float c1 = r1 * 0.70f, c0 = r0 * 0.70f;
        l.add(b(8 - c1, y0, 8 - r1, 8 + c1, y1, 8 - r0, part)); l.add(b(8 - c1, y0, 8 + r0, 8 + c1, y1, 8 + r1, part));
        l.add(b(8 - r1, y0, 8 - c1, 8 - r0, y1, 8 + c1, part)); l.add(b(8 + r0, y0, 8 - c1, 8 + r1, y1, 8 + c1, part));
        float m = (r0 + r1) / 2 * 0.85f, h = (r1 - r0) * 0.45f;   // the corners, on the chamfers between the sides
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            float cx = 8 + sx * m, cz = 8 + sz * m;
            l.add(b(cx - h, y0, cz - h, cx + h, y1, cz + h, part));
        }
    }

    /** The boxes of a shape; the jug's spout faces south (+z) and turns with its facing. */
    public static List<float[]> model(int shape) {
        List<float[]> l = new ArrayList<>();
        switch (shape) {
            case POT -> {
                layer(l, 2.6f, 0, 1, 1); layer(l, 3.8f, 1, 2, 1);
                layer(l, 4.5f, 2, 6.5f, 0);                         // the belly (a carving shows here)
                layer(l, 3.8f, 6.5f, 7.6f, 1); layer(l, 2.8f, 7.6f, 8.4f, 1);
                ringOct(l, 2.2f, 3.3f, 8.4f, 9.6f, 1); layer(l, 2.2f, 8.2f, 8.5f, 2);
            }
            case JUG -> {
                layer(l, 2.8f, 0, 1, 1); layer(l, 4.0f, 1, 6.5f, 0); layer(l, 3.4f, 6.5f, 8, 1);
                layer(l, 2.2f, 8, 10.5f, 1); ringOct(l, 1.6f, 2.7f, 10.5f, 11.8f, 1); layer(l, 1.6f, 10.3f, 10.6f, 2);
                l.add(b(7, 10.6f, 10.6f, 9, 11.4f, 12.4f, 1));          // the spout
                l.add(b(7.2f, 9.0f, 3.0f, 8.8f, 10.2f, 5.8f, 1));       // the handle: top, back, bottom
                l.add(b(7.2f, 4.0f, 2.2f, 8.8f, 10.2f, 3.4f, 1));
                l.add(b(7.2f, 3.6f, 3.0f, 8.8f, 4.8f, 4.2f, 1));
            }
            case URN -> {
                layer(l, 3.2f, 0, 1.2f, 1); layer(l, 2.2f, 1.2f, 2.6f, 1); layer(l, 4.0f, 2.6f, 3.6f, 1);
                layer(l, 5.2f, 3.6f, 10.6f, 0);                     // the belly
                layer(l, 4.0f, 10.6f, 11.8f, 1); layer(l, 2.8f, 11.8f, 13.6f, 1);
                ringOct(l, 2.4f, 4.0f, 13.6f, 15f, 1); layer(l, 2.4f, 13.4f, 13.7f, 2);
                l.add(b(1.6f, 8.0f, 7.0f, 2.8f, 11.0f, 9.0f, 1)); l.add(b(13.2f, 8.0f, 7.0f, 14.4f, 11.0f, 9.0f, 1));   // the lugs
                l.add(b(1.6f, 10.4f, 7.0f, 3.0f, 11.4f, 9.0f, 1)); l.add(b(13.0f, 10.4f, 7.0f, 14.4f, 11.4f, 9.0f, 1));
            }
            default -> {   // the flower pot
                layer(l, 3.0f, 0, 1.6f, 0); layer(l, 3.5f, 1.6f, 3.4f, 0); layer(l, 4.0f, 3.4f, 5.2f, 0);
                ringOct(l, 3.6f, 4.8f, 5.2f, 6.8f, 1); layer(l, 3.6f, 5.6f, 5.9f, 3);
            }
        }
        return l;
    }
    /** How high a potted plant's sprite starts, in blocks. */
    public static final float SOIL_Y = 5.9f / 16f;

    // ---- pictures ---------------------------------------------------------------------------------------------------------
    static int argb(int rgb) { return 0xFF000000 | rgb; }

    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c;
            if (tile == T_CLAY) c = clay(u, v, 0xB4A68E, 601);
            else if (tile == T_TERRACOTTA) c = clay(u, v, 0xB4603A, 603);
            else if (tile >= T_GLAZE0 && tile < T_GLAZE0 + GLAZES) c = glazeAt(tile - T_GLAZE0, u, v);
            else if (tile == T_SOIL) c = soil(u, v);
            else if (tile >= T_CARVED0 && tile < T_CARVED0 + DESIGNS) c = carved(clay(u, v, 0xB4603A, 603), tile - T_CARVED0, u, v);
            else c = carved(clay(u, v, 0xB4A68E, 601), tile - T_CARVED_UNFIRED0, u, v);
            t[y * S + x] = c;
        }
        return t;
    }

    /** Clay off the wheel: the throwing rings run round the pot, with a little grog in it. */
    static int clay(float u, float v, int rgb, int seed) {
        float rings = (float) Math.sin((v * 22 + fbm(u, v, 4, 4, seed, 2) * 1.6f) * Math.PI * 2);
        float n = fbm(u, v, 8, 8, seed + 1, 3);
        float k = 0.90f + n * 0.14f + rings * 0.035f;
        int c = mul(argb(rgb), k);
        if (rnd((int) (u * 64), (int) (v * 64), seed + 2) > 0.985f) c = mul(c, 0.78f);   // a fleck of grog
        return c;
    }

    /** A glaze: glossy, pooling darker low down and thinning to the clay at the rim, with its own character. */
    static int glazeAt(int g, float u, float v) {
        int base = argb(GLAZE_RGB[g]);
        float run = fbm(u * 0.5f, v, 3, 6, 611 + g, 3);
        float pool = 0.86f + v * 0.18f;                                   // thicker, darker toward the foot
        int c = mul(base, (2f - pool) * (0.92f + run * 0.16f));
        if (v < 0.12f) c = lerp(c, argb(0xB4603A), (0.12f - v) * 4f);       // the rim breaks to the clay beneath
        switch (g) {
            case 0, 5 -> {   // celadon and ash white craze in a fine net of cracks
                float cr = Math.abs(vnoise(u, v, 12, 12, 617 + g) - 0.5f);
                if (cr < 0.012f) c = mul(c, 0.88f);
            }
            case 4 -> {      // tenmoku breaks to rust where it runs thin
                float t = fbm(u, v, 6, 6, 619, 2);
                if (t > 0.70f) c = lerp(c, 0xFF8A4A22, Math.min(0.8f, (t - 0.70f) * 4f));
                if (v < 0.22f) c = lerp(c, 0xFF7A4020, (0.22f - v) * 3f);
            }
            case 1 -> {      // cobalt pools almost black
                c = mul(c, 0.92f + (fbm(u, v, 5, 5, 621, 2) - 0.5f) * 0.3f);
            }
            default -> { }
        }
        float hl = (float) Math.exp(-Math.pow((u - 0.32f) / 0.07f, 2)) * (0.6f + 0.4f * (float) Math.sin(v * 9));   // the shine
        c = lerp(c, 0xFFFFFFFF, Math.max(0f, hl) * 0.32f);
        return c;
    }

    static int soil(float u, float v) {
        float n = fbm(u, v, 10, 10, 631, 3);
        int c = mul(0xFF4A3426, 0.75f + n * 0.5f);
        if (rnd((int) (u * 64), (int) (v * 64), 633) > 0.93f) c = mul(c, 1.35f);
        return c;
    }

    // ---- carvings: line drawings in the tile's own coordinates (0..1), cut in as grooves lit from above ------------------
    static float segDist(float px, float py, float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy;
        float t = l == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l));
        float qx = ax + t * dx - px, qy = ay + t * dy - py;
        return (float) Math.sqrt(qx * qx + qy * qy);
    }
    static float polyDist(float px, float py, float[] pts) {
        float d = 9;
        for (int i = 0; i + 3 < pts.length; i += 2) d = Math.min(d, segDist(px, py, pts[i], pts[i + 1], pts[i + 2], pts[i + 3]));
        return d;
    }
    /** A spiral of the given turns about (cx, cy) as a polyline. */
    static float[] spiral(float cx, float cy, float r, float turns, float start, int dir) {
        int n = (int) (turns * 40); float[] p = new float[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n, a = start + dir * t * turns * (float) Math.PI * 2, rr = r * (0.12f + 0.88f * t);
            p[i * 2] = cx + (float) Math.cos(a) * rr; p[i * 2 + 1] = cy + (float) Math.sin(a) * rr;
        }
        return p;
    }

    static final float[][] BEAST = {   // a Pictish-style beast: a long snout, a lappet off the head, scroll joints, legs ending in curls
            {0.18f, 0.38f, 0.08f, 0.44f, 0.12f, 0.50f, 0.22f, 0.46f, 0.30f, 0.50f, 0.48f, 0.52f, 0.66f, 0.50f, 0.80f, 0.44f, 0.88f, 0.34f, 0.86f, 0.26f},   // snout, jaw, belly, tail rising
            {0.18f, 0.38f, 0.26f, 0.30f, 0.36f, 0.34f, 0.54f, 0.36f, 0.70f, 0.34f, 0.80f, 0.30f, 0.86f, 0.26f},   // head and back
            {0.26f, 0.30f, 0.30f, 0.18f, 0.40f, 0.14f},   // the lappet
            {0.34f, 0.50f, 0.30f, 0.64f, 0.26f, 0.66f},   // forelegs
            {0.72f, 0.48f, 0.76f, 0.64f, 0.80f, 0.66f},   // hind legs
    };
    static final float[][] STAG = {
            {0.22f, 0.50f, 0.30f, 0.44f, 0.56f, 0.44f, 0.70f, 0.46f, 0.76f, 0.40f, 0.80f, 0.30f},   // back up the neck
            {0.22f, 0.50f, 0.24f, 0.58f, 0.62f, 0.58f, 0.70f, 0.52f, 0.74f, 0.44f, 0.84f, 0.34f, 0.86f, 0.30f, 0.80f, 0.30f},   // belly, chest, head and muzzle
            {0.26f, 0.58f, 0.24f, 0.76f}, {0.32f, 0.58f, 0.34f, 0.76f}, {0.58f, 0.58f, 0.56f, 0.76f}, {0.64f, 0.56f, 0.68f, 0.76f},   // legs
            {0.80f, 0.30f, 0.76f, 0.14f, 0.70f, 0.08f}, {0.775f, 0.20f, 0.70f, 0.18f}, {0.765f, 0.15f, 0.82f, 0.10f},   // antlers
            {0.82f, 0.30f, 0.86f, 0.16f, 0.92f, 0.10f}, {0.85f, 0.21f, 0.92f, 0.20f},
            {0.22f, 0.50f, 0.18f, 0.46f},   // the tail
    };
    static final float[][] SALMON = {
            {0.12f, 0.46f, 0.24f, 0.36f, 0.46f, 0.32f, 0.66f, 0.38f, 0.80f, 0.46f, 0.90f, 0.38f, 0.88f, 0.50f, 0.90f, 0.62f, 0.80f, 0.54f, 0.66f, 0.62f, 0.46f, 0.66f, 0.24f, 0.60f, 0.12f, 0.46f},   // the body and tail
            {0.40f, 0.33f, 0.48f, 0.24f, 0.56f, 0.33f},   // the dorsal fin
            {0.28f, 0.36f, 0.30f, 0.62f},                 // the gill line
    };

    /** How far (in tile units) a point is from the design's lines. */
    static float designDist(int d, float u, float v) {
        switch (d) {
            case 0 -> {   // knotwork: two banded strands weaving over and under each other in turn, between border lines
                float hw = 0.07f, best = Math.min(Math.abs(v - 0.10f), Math.abs(v - 0.90f));
                float[] dist = new float[2];
                for (int k = 0; k < 2; k++) dist[k] = Math.abs(v - (0.5f + 0.25f * (float) Math.sin(u * Math.PI * 4 + k * Math.PI))) * 0.85f;
                int cross = Math.floorMod((int) Math.floor(u * 4 + 0.5f), 2);   // which strand lies on top at the nearest crossing
                for (int k = 0; k < 2; k++) {
                    int other = 1 - k;
                    boolean hidden = k != cross && dist[other] < hw;   // the strand on top covers this one here
                    if (!hidden) best = Math.min(best, Math.abs(dist[k] - hw));
                }
                return best;
            }
            case 1 -> {   // spirals: a triple spiral, twice across, with border lines
                float best = Math.min(Math.abs(v - 0.12f), Math.abs(v - 0.88f));
                for (int k = 0; k < 2; k++) {
                    float cx = 0.25f + k * 0.5f, cy = 0.5f;
                    for (int a = 0; a < 3; a++) {
                        double ang = a * Math.PI * 2 / 3 - Math.PI / 2;
                        float sx = cx + (float) Math.cos(ang) * 0.11f, sy = cy + (float) Math.sin(ang) * 0.11f;
                        best = Math.min(best, polyDist(u, v, spiral(sx, sy, 0.11f, 1.6f, (float) ang + (float) Math.PI, 1)));
                    }
                }
                return best;
            }
            default -> {
                float[][] lines = d == 2 ? BEAST : d == 3 ? STAG : SALMON;
                float best = Math.min(Math.abs(v - 0.06f), Math.abs(v - 0.94f));
                for (float[] l : lines) best = Math.min(best, polyDist(u, v, l));
                if (d == 2) {   // the beast's scroll joints at shoulder and hip
                    best = Math.min(best, polyDist(u, v, spiral(0.36f, 0.44f, 0.05f, 1.3f, 0, 1)));
                    best = Math.min(best, polyDist(u, v, spiral(0.70f, 0.42f, 0.05f, 1.3f, 0, -1)));
                }
                if (d == 4) {   // the salmon's scales, the eye
                    for (int i = 0; i < 4; i++) best = Math.min(best, polyDist(u, v, new float[]{0.40f + i * 0.09f, 0.40f, 0.44f + i * 0.09f, 0.48f, 0.40f + i * 0.09f, 0.56f}));
                    best = Math.min(best, Math.abs((float) Math.hypot(u - 0.20f, v - 0.44f) - 0.018f));
                }
                return best;
            }
        }
    }

    static int carved(int c, int d, float u, float v) {
        float w = 0.016f, e = 1f / 64;
        float here = designDist(d, u, v);
        if (here < w) return mul(c, 0.58f + here / w * 0.12f);              // the groove
        if (designDist(d, u, v - e * 1.5f) < w) return mul(c, 1.14f);        // its lower lip catches the light
        if (designDist(d, u, v + e * 1.5f) < w) return mul(c, 0.86f);        // its upper lip falls in shadow
        return c;
    }

    // ---- item pictures: the pot seen from the side, round, lit from the left ---------------------------------------------
    /** The profile's half-width (0..0.5) at height h (0 bottom .. 1 top) of a shape, or 0 outside it. */
    static float profile(int shape, float h) {
        return switch (shape) {
            case POT -> h < 0.06f ? 0.17f : h < 0.75f ? 0.30f - (float) Math.pow((h - 0.38f) / 0.37f, 2) * 0.09f : h < 0.88f ? 0.19f : h < 1f ? 0.22f : 0;
            case JUG -> h < 0.05f ? 0.18f : h < 0.55f ? 0.26f - (float) Math.pow((h - 0.30f) / 0.25f, 2) * 0.05f : h < 0.88f ? 0.26f - (h - 0.55f) * 0.42f : h < 1f ? 0.18f : 0;
            case URN -> h < 0.07f ? 0.20f : h < 0.17f ? 0.13f : h < 0.70f ? 0.34f - (float) Math.pow((h - 0.45f) / 0.28f, 2) * 0.10f : h < 0.90f ? 0.17f : h < 1f ? 0.25f : 0;
            default -> h < 0.80f ? 0.20f + h * 0.08f : h < 1f ? 0.31f : 0;
        };
    }
    static float iconTop(int shape) { return shape == URN ? 0.06f : shape == JUG ? 0.12f : shape == POT ? 0.24f : 0.40f; }

    static int[] iconAt(int id, int S) {
        if (id == KNIFE) return knifeIcon(S);
        int shape = shape(id);
        int[] body = face(bodyTile(id), S), plain = face(plainTile(id), S), t = new int[S * S];
        float top = iconTop(shape), bottom = 0.94f;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            if (v < top || v > bottom) continue;
            float h = 1f - (v - top) / (bottom - top), r = profile(shape, h);
            float dx = u - 0.5f;
            if (r <= 0 || Math.abs(dx) > r) continue;
            float nx = dx / r, shade = 0.62f + 0.48f * (float) Math.sqrt(Math.max(0, 1 - nx * nx)) - nx * 0.16f;
            float su = 0.5f + (float) Math.asin(Math.max(-1, Math.min(1, nx))) / (float) Math.PI * 0.5f;   // wrap the tile round
            boolean belly = (shape == POT && h > 0.12f && h < 0.72f) || (shape == URN && h > 0.22f && h < 0.68f) || shape == FLOWER_POT && h < 0.80f || shape == JUG && h < 0.55f;
            int[] src = belly ? body : plain;
            int sy = Math.min(S - 1, (int) ((1 - h) * S));
            t[y * S + x] = mul(src[sy * S + Math.min(S - 1, (int) (su * S))], shade);
        }
        if (shape == JUG) {   // the handle on the left, the spout on the right
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                float hr = (float) Math.hypot((u - 0.24f) / 0.12f, (v - 0.40f) / 0.20f);
                if (hr > 0.75f && hr < 1f && u < 0.27f) t[y * S + x] = mul(plain[y * S + x], 0.78f);
                if (v > 0.12f && v < 0.20f && u > 0.66f && u < 0.66f + (0.20f - v) * 1.6f) t[y * S + x] = mul(plain[y * S + x], 0.92f);
            }
        }
        if (shape == URN) for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {   // the lugs
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            if (v > 0.30f && v < 0.44f && (Math.abs(u - 0.13f) < 0.04f || Math.abs(u - 0.87f) < 0.04f)) t[y * S + x] = mul(plain[y * S + x], 0.80f);
        }
        if (shape == FLOWER_POT) for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {   // the soil showing over the rim
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            if (Math.abs(v - (top + 0.015f)) < 0.02f && Math.abs(u - 0.5f) < 0.27f) t[y * S + x] = soil(u, v);
        }
        outline(t, S);
        return t;
    }

    static int[] knifeIcon(int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            float a = u + v - 1f, along = (u - v + 1f) / 2f;   // the knife lies corner to corner
            if (Math.abs(a) < 0.07f && along > 0.12f && along < 0.50f) t[y * S + x] = mul(lerp(0xFF7A5434, 0xFFA87A50, 0.5f + a * 4), 0.9f + vnoise(u, v, 16, 16, 641) * 0.2f);   // the handle
            else if (along >= 0.50f && along < 0.88f && a > -0.06f + (along - 0.50f) * 0.05f && a < 0.06f - (along - 0.50f) * 0.15f)
                t[y * S + x] = lerp(0xFF4A4A54, 0xFF2E2E36, vnoise(u, v, 20, 20, 643));   // the knapped flint blade
            else if (along >= 0.48f && along < 0.52f && Math.abs(a) < 0.09f) t[y * S + x] = 0xFF6A6A70;   // the binding
        }
        outline(t, S);
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = FIRST; id <= LAST; id++) { int[] s = MarshintineAtlasMap.itemSlot(id); put(sheet, w, s[0] * cell, s[1] * cell, cell, iconAt(id, cell)); }
    }
    public static int[] face16(int tile) { return down16(face(tile, 64), 64); }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
