package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.181 Bottles, Jars and the Press.
 *
 * <ul>
 * <li><b>Sea Shale</b>: a dark, layered stone of the shore (realms made from generation 175 on). It sometimes gives
 *     Sea Salt when broken, and a kiln fires it to <b>Sea Shale Glass</b>, a sea-green glass full of small bubbles.</li>
 * <li><b>The Press</b>: a timber frame with an iron screw. Use it empty-handed to set it for bottles or jars, then use
 *     it with Clear Glass, Sea Shale Glass or Clay to press glass bottles and jars, sea shale bottles and jars, or
 *     unfired clay bottles and crocks (fired in a kiln to stoneware).</li>
 * <li><b>Jars and crocks</b> you set down hold food. Sea Salt makes brine in one; up to eight of one food go in, and
 *     after a while in brine they become their <b>pickled</b> kind. Every food in the game has one. An empty hand takes
 *     one out. A glass jar shows what is in it.</li>
 * </ul>
 * Jars are kept in the realm file {@code data/jars.txt}.
 */
public final class MarshintineBottles {
    private MarshintineBottles() { }

    public static final int SHALE = 1059, SHALE_GLASS = 1060, SALT = 1061, PRESS = 1062, GLASS_JAR = 1063, SEA_BOTTLE = 1064, SEA_JAR = 1065,
            UNFIRED_BOTTLE = 1066, STONEWARE_BOTTLE = 1067, UNFIRED_CROCK = 1068, CROCK = 1069, PICKLED0 = 1070;
    public static final int FIRST = 1059;
    static final int GLASS_BOTTLE = 654, CLEAR_GLASS = 26, CLAY = 168, PLANKS = 10, COBALT = 85, IRON_ROD = 55, STONE = 3, CARRIER = 195;
    public static final int GEN_VERSION = 175;

    /** Every food that has a pickled kind, raw id per line; the pickled id is PICKLED0 + its place here. Append-only. */
    public static final int[] FOODS = {
            24, 28, 46, 47, 102, 147, 148, 149, 182, 183, 187, 188, 189, 190, 191, 192, 193, 219, 220, 274,
            319, 320, 321, 322, 457, 459, 460, 461, 462, 506, 559, 560, 561, 563, 565,
            600, 601, 602, 603, 604, 605, 606, 607, 608, 609, 610, 611, 612, 613, 614, 615, 616, 617, 618, 619, 620, 621,
            914, 915, 916, 917, 918, 919, 932, 154, 166};
    public static final int LAST = PICKLED0 + FOODS.length - 1;
    /** v0.1.182: foods added since, with their pickled kinds from PICKLED_B on (the first run is full). Append-only. */
    public static final int[] FOODS_B = {1138, 1139, 1140, 1141, 1142, 1143, 1144, 1145};
    public static final int PICKLED_B = 1146, LAST_B = PICKLED_B + FOODS_B.length - 1;
    /** v0.1.185: the Larder's kail, leeks, Glowbells, haggis and oatcakes (dishes in bowls aren't jarred). Append-only. */
    public static final int[] FOODS_C = {1184, 1185, 1187, 1197, 1198};
    public static final int PICKLED_C = 1200, LAST_C = PICKLED_C + FOODS_C.length - 1;
    /** How many foods pickle in all. */
    public static int pickleCount() { return FOODS.length + FOODS_B.length + FOODS_C.length; }
    /** The raw food and the pickled id of pickle number i (FOODS, then FOODS_B). */
    public static int rawAt(int i) { return i < FOODS.length ? FOODS[i] : i < FOODS.length + FOODS_B.length ? FOODS_B[i - FOODS.length] : FOODS_C[i - FOODS.length - FOODS_B.length]; }
    public static int pickledAt(int i) { return i < FOODS.length ? PICKLED0 + i : i < FOODS.length + FOODS_B.length ? PICKLED_B + i - FOODS.length : PICKLED_C + i - FOODS.length - FOODS_B.length; }
    public static final int LAST_BLOCK = CROCK;

    // ---- tiles ------------------------------------------------------------------------------------------------------------
    public static final int TILE_FIRST = 407, T_SHALE = 407, T_SHALE_TOP = 408, T_SHALE_GLASS = 409, T_OAK = 410, T_IRON = 411, T_JAR_GLASS = 412,
            T_SEA_GLASS = 413, T_STONEWARE = 414, T_CROCK = 415, T_CORK = 416, T_CLOTH = 417, T_BRINE = 418, TILE_LAST = 418;

    public static boolean owns(int id) { return (id >= FIRST && id <= LAST) || (id >= PICKLED_B && id <= LAST_B) || (id >= PICKLED_C && id <= LAST_C); }
    public static boolean isModel(int id) { return id >= PRESS && id <= CROCK; }
    public static boolean isJar(int id) { return id == GLASS_JAR || id == SEA_JAR || id == CROCK; }
    public static boolean isPickled(int id) { return (id >= PICKLED0 && id <= LAST) || (id >= PICKLED_B && id <= LAST_B) || (id >= PICKLED_C && id <= LAST_C); }
    public static int pickledOf(int food) { for (int i = 0; i < pickleCount(); i++) if (rawAt(i) == food) return pickledAt(i); return 0; }
    public static int rawOf(int pickled) { if (pickled >= PICKLED0 && pickled <= LAST) return FOODS[pickled - PICKLED0]; if (pickled >= PICKLED_B && pickled <= LAST_B) return FOODS_B[pickled - PICKLED_B]; if (pickled >= PICKLED_C && pickled <= LAST_C) return FOODS_C[pickled - PICKLED_C]; return 0; }
    public static boolean pickleable(int food) { return pickledOf(food) != 0; }

    /** A pickled food's name. */
    public static String pickledName(int i) {
        int raw = rawAt(i);
        if (raw == 166) return "PICKLED SAMPHIRE";
        if (raw == 154) return "PICKLED EGG";
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(raw);
        return "PICKLED " + (d == null ? "FOOD" : d.displayName);
    }
    public static String pickledKey(int i) {
        int raw = rawAt(i);
        if (raw == 166) return "pickled_samphire";
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(raw);
        return "pickled_" + (d == null ? "food_" + raw : d.key);
    }
    /** Hunger a pickled food restores: one more than the food itself (eggs and samphire have their own). */
    public static int pickledHunger(int i) {
        int raw = rawAt(i);
        if (raw == 154) return 4;
        if (raw == 166) return 3;
        return Math.min(10, Math.max(1, MarshintineFood.DEFAULT_HUNGER[raw]) + 1);
    }
    /** Pickled food keeps you full a good while longer. */
    public static float pickledSaturation(int i) {
        int raw = rawAt(i);
        float base = raw == 154 || raw == 166 ? 0.3f : MarshintineFood.DEFAULT_SAT[raw];
        return Math.min(1.2f, Math.round((base + 0.3f) * 100f) / 100f);
    }

    // ---- registration -----------------------------------------------------------------------------------------------------
    static void def(int id, String key, String name, int carrier, int top, int side, int bottom, String about, boolean translucent, int mineAs) {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, key, name, carrier, top, side, bottom, about, MarshintineFlatBlocks.SHAPE_CUBE, translucent, mineAs, mineAs, 0));
    }
    static void register() {
        def(SHALE, "sea_shale", "SEA SHALE", MarshintineStates114.STONE_HOST, T_SHALE_TOP, T_SHALE, T_SHALE_TOP, "Dark layered stone of the shore. It sometimes gives Sea Salt when broken; a kiln fires it to Sea Shale Glass", false, STONE);
        def(SHALE_GLASS, "sea_shale_glass", "SEA SHALE GLASS", CLEAR_GLASS, T_SHALE_GLASS, T_SHALE_GLASS, T_SHALE_GLASS, "Sea Shale fired in a kiln: sea-green glass full of small bubbles. Press it into bottles and jars", true, CLEAR_GLASS);
        def(PRESS, "the_press", "THE PRESS", CARRIER, T_OAK, T_OAK, T_OAK, "Craft: a Cobalt Ingot between planks, an Iron Rod below, three planks under. Use it empty-handed to set it for bottles or jars; use it with glass or clay to press them", false, PLANKS);
        def(GLASS_JAR, "glass_jar", "GLASS JAR", CARRIER, T_JAR_GLASS, T_JAR_GLASS, T_JAR_GLASS, "Pressed from Clear Glass. Set it down; Sea Salt makes brine in it, then up to eight of one food pickle", false, CLEAR_GLASS);
        def(SEA_BOTTLE, "sea_shale_bottle", "SEA SHALE BOTTLE", CARRIER, T_SEA_GLASS, T_SEA_GLASS, T_SEA_GLASS, "Pressed from Sea Shale Glass. Holds potions and drinks to come", false, CLEAR_GLASS);
        def(SEA_JAR, "sea_shale_jar", "SEA SHALE JAR", CARRIER, T_SEA_GLASS, T_SEA_GLASS, T_SEA_GLASS, "Pressed from Sea Shale Glass. Keeps and pickles food like a glass jar, out of the light", false, CLEAR_GLASS);
        def(UNFIRED_BOTTLE, "unfired_clay_bottle", "UNFIRED CLAY BOTTLE", CARRIER, MarshintinePottery.T_CLAY, MarshintinePottery.T_CLAY, MarshintinePottery.T_CLAY, "Pressed from Clay. Fire it in a kiln to stoneware", false, CLAY);
        def(STONEWARE_BOTTLE, "stoneware_bottle", "STONEWARE BOTTLE", CARRIER, T_STONEWARE, T_STONEWARE, T_STONEWARE, "An Unfired Clay Bottle fired in a kiln, salt-glazed brown. For spirits to come", false, CLAY);
        def(UNFIRED_CROCK, "unfired_crock", "UNFIRED CROCK", CARRIER, MarshintinePottery.T_CLAY, MarshintinePottery.T_CLAY, MarshintinePottery.T_CLAY, "Pressed from two Clay. Fire it in a kiln", false, CLAY);
        def(CROCK, "pickling_crock", "PICKLING CROCK", CARRIER, T_CROCK, T_CROCK, T_CROCK, "An Unfired Crock fired in a kiln. Set it down; Sea Salt makes brine, then up to eight of one food pickle under a cloth", false, CLAY);
    }

    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{PLANKS, COBALT, PLANKS, 0, IRON_ROD, 0, PLANKS, PLANKS, PLANKS})) return new int[]{PRESS, 1};
        return null;
    }
    static List<MarshintineKiln.Recipe> kilnRecipes() {
        return List.of(new MarshintineKiln.Recipe("marshintine:sea_shale_glass", SHALE, 1, 0, 0, SHALE_GLASS, 1, 80),
                new MarshintineKiln.Recipe("marshintine:stoneware_bottle", UNFIRED_BOTTLE, 1, 0, 0, STONEWARE_BOTTLE, 1, 100),
                new MarshintineKiln.Recipe("marshintine:pickling_crock", UNFIRED_CROCK, 1, 0, 0, CROCK, 1, 100));
    }

    // ---- the Press ----------------------------------------------------------------------------------------------------------
    public static final int JARS = 4;
    public static boolean jarMode(int meta) { return (meta & JARS) != 0; }
    /** What the press makes from what you hold: {made, count, used}; null when it can't press that. */
    public static int[] press(int meta, int held) {
        boolean jar = jarMode(meta);
        if (held == CLEAR_GLASS) return jar ? new int[]{GLASS_JAR, 1, 1} : new int[]{GLASS_BOTTLE, 2, 1};
        if (held == SHALE_GLASS) return jar ? new int[]{SEA_JAR, 1, 1} : new int[]{SEA_BOTTLE, 2, 1};
        if (held == CLAY) return jar ? new int[]{UNFIRED_CROCK, 1, 2} : new int[]{UNFIRED_BOTTLE, 1, 1};
        return null;
    }

    // ---- jars -------------------------------------------------------------------------------------------------------------
    public static final int CAPACITY = 8, HAS = 4, PICKLED = 8;
    public static final float PICKLE_SECONDS = 240f;
    /** A jar's contents: the raw food (0 none), how many, whether it holds brine, whether they've pickled, and time in brine. */
    public static final class Jar { public int food, count; public boolean brine, pickled; public float time;
        boolean empty() { return count == 0 && !brine; } }
    static final Map<String, Jar> JARS_HELD = new ConcurrentHashMap<>();
    static final Set<String> RIPENED = ConcurrentHashMap.newKeySet();
    static Path file;
    public static Jar jar(String key) { return JARS_HELD.get(key); }

    /** The meta bits a jar's contents show as (for redrawing): HAS when it holds anything, PICKLED once pickled. */
    public static int metaBits(String key) { Jar j = JARS_HELD.get(key); if (j == null || j.empty()) return 0; return HAS | (j.pickled && j.count > 0 ? PICKLED : 0); }

    /** Uses a held item (0: empty hand) on a jar. Returns 0 nothing, 1 used one of the held item, 2 gave out[0] back. msg[0] says what happened. */
    public static int use(String key, int held, int[] out, String[] msg) {
        Jar j = JARS_HELD.computeIfAbsent(key, k -> new Jar());
        try {
            if (held == SALT) {
                if (j.brine) { msg[0] = "IT IS IN BRINE ALREADY"; return 0; }
                if (j.count > 0 && j.pickled) { msg[0] = "THESE ARE PICKLED ALREADY"; return 0; }
                j.brine = true; j.time = 0; msg[0] = "BRINE: NOW ADD UP TO EIGHT OF ONE FOOD"; return 1;
            }
            int raw = isPickled(held) ? rawOf(held) : pickleable(held) ? held : 0;
            if (raw != 0) {
                boolean pk = isPickled(held);
                if (j.count >= CAPACITY) { msg[0] = "THE JAR IS FULL"; return 0; }
                if (j.count > 0 && (j.food != raw || j.pickled != pk)) { msg[0] = "ONE KIND AT A TIME"; return 0; }
                if (!pk && !j.brine) { msg[0] = "IT NEEDS BRINE FIRST: ADD SEA SALT"; return 0; }
                if (j.count == 0) { j.food = raw; j.pickled = pk; j.time = 0; }
                j.count++;
                if (!pk) j.time = Math.min(j.time, PICKLE_SECONDS * 0.5f);   // fresh food sets the pickling back a little
                msg[0] = j.count + " IN THE JAR"; return 1;
            }
            if (held == 0 && j.count > 0) {
                out[0] = j.pickled ? pickledOf(j.food) : j.food;
                j.count--;
                if (j.count == 0) { j.food = 0; if (j.pickled) j.brine = false; j.pickled = false; j.time = 0; }
                return 2;
            }
            return 0;
        } finally { if (j.empty()) JARS_HELD.remove(key); }
    }

    /** Pickles what has been in brine long enough; their keys go to RIPENED so they redraw. */
    public static void tick(float dt) {
        if (!(dt > 0) || dt > 5) return;
        for (Map.Entry<String, Jar> e : JARS_HELD.entrySet()) {
            Jar j = e.getValue();
            if (!j.brine || j.pickled || j.count == 0) continue;
            j.time += dt;
            if (j.time >= PICKLE_SECONDS) { j.pickled = true; j.brine = false; RIPENED.add(e.getKey()); }
        }
    }
    /** Keys that pickled since the last call. */
    public static List<String> takeRipened() { List<String> l = new ArrayList<>(RIPENED); RIPENED.removeAll(l); return l; }

    /** A broken jar gives back what was in it. */
    public static List<int[]> broken(String key) {
        Jar j = JARS_HELD.remove(key);
        List<int[]> o = new ArrayList<>();
        if (j != null && j.count > 0) o.add(new int[]{j.pickled ? pickledOf(j.food) : j.food, j.count});
        return o;
    }

    public static void open(Path realmFolder) {
        JARS_HELD.clear(); RIPENED.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("jars.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                if (p.length < 6) continue;
                try {
                    Jar j = new Jar();
                    j.food = Integer.parseInt(p[1]); j.count = Math.max(0, Math.min(CAPACITY, Integer.parseInt(p[2])));
                    j.brine = "1".equals(p[3]); j.pickled = "1".equals(p[4]);
                    float t = Float.parseFloat(p[5]); j.time = Float.isFinite(t) ? Math.max(0, Math.min(PICKLE_SECONDS, t)) : 0;
                    if (j.count > 0 && !pickleable(j.food)) continue;
                    if (j.count == 0) { j.food = 0; j.pickled = false; }
                    if (!j.empty()) JARS_HELD.put(p[0], j);
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[JARS] " + e); }
    }
    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Jar> e : new TreeMap<>(JARS_HELD).entrySet()) {
            Jar j = e.getValue();
            if (j.empty()) continue;
            lines.add(e.getKey() + " " + j.food + " " + j.count + " " + (j.brine ? 1 : 0) + " " + (j.pickled ? 1 : 0) + " " + j.time);
        }
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[JARS] " + ex); }
    }

    // ---- shores (generation 175) ----------------------------------------------------------------------------------------
    static int hash(long seed, int x, int z) { long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL); h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; return (int) h; }
    static float lattice(long seed, int x, int z) { return (hash(seed, x, z) >>> 8) / (float) (1 << 24); }
    /** Smooth patches of shale along a shore (0..1). */
    public static float shoreNoise(long seed, int wx, int wz) {
        float fx = wx / 9f, fz = wz / 9f; int x0 = (int) Math.floor(fx), z0 = (int) Math.floor(fz);
        float tx = fx - x0, tz = fz - z0; tx = tx * tx * (3 - 2 * tx); tz = tz * tz * (3 - 2 * tz);
        long s = seed ^ 0x5EA5_4A1EL;
        float a = lattice(s, x0, z0), b = lattice(s, x0 + 1, z0), c = lattice(s, x0, z0 + 1), d = lattice(s, x0 + 1, z0 + 1);
        return (a + (b - a) * tx) + ((c + (d - c) * tx) - (a + (b - a) * tx)) * tz;
    }
    /** Lays sea shale where a shore column falls in a patch: the top and up to two below, standing a block proud at the heart. */
    public static boolean shore(InfiniteChunkWorld.Chunk c, long seed, int lx, int surf, int lz, int wx, int wz, byte ground) {
        if (surf < InfiniteChunkWorld.SEA_LEVEL - 2 || surf > InfiniteChunkWorld.SEA_LEVEL + 3) return false;
        if (ground != 57 && ground != 98 && ground != 3 && ground != 2 && ground != 1) return false;
        float n = shoreNoise(seed, wx, wz);
        if (n < 0.62f) return false;
        int depth = n > 0.78f ? 3 : 2;
        for (int k = 0; k < depth; k++) c.setFlat(lx, surf - k, lz, SHALE, MarshintineStates114.STONE_HOST);
        if (n > 0.84f && c.get(lx, surf + 1, lz) == 0) c.setFlat(lx, surf + 1, lz, SHALE, MarshintineStates114.STONE_HOST);
        return true;
    }

    // ---- the models: boxes in sixteenths plus a tile, a tint and whether the side wraps its whole tile -------------------
    /** One part: x0 y0 z0 x1 y1 z1, tile, r, g, b, wrap (1). */
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float r, float g, float b, int wrap) { return new float[]{x0, y0, z0, x1, y1, z1, tile, r, g, b, wrap}; }
    static void oct(List<float[]> l, float r, float y0, float y1, int tile, float t, int wrap) {
        float c = r * 0.70f;
        l.add(p(8 - r, y0, 8 - c, 8 + r, y1, 8 + c, tile, t, t, t, wrap)); l.add(p(8 - c, y0, 8 - r, 8 + c, y1, 8 + r, tile, t, t, t, wrap));
    }
    static void octRing(List<float[]> l, float r0, float r1, float y0, float y1, int tile, float t) {
        float c1 = r1 * 0.70f;
        l.add(p(8 - c1, y0, 8 - r1, 8 + c1, y1, 8 - r0, tile, t, t, t, 0)); l.add(p(8 - c1, y0, 8 + r0, 8 + c1, y1, 8 + r1, tile, t, t, t, 0));
        l.add(p(8 - r1, y0, 8 - c1, 8 - r0, y1, 8 + c1, tile, t, t, t, 0)); l.add(p(8 + r0, y0, 8 - c1, 8 + r1, y1, 8 + c1, tile, t, t, t, 0));
        float m = (r0 + r1) / 2 * 0.85f, h = (r1 - r0) * 0.45f;
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) l.add(p(8 + sx * m - h, y0, 8 + sz * m - h, 8 + sx * m + h, y1, 8 + sz * m + h, tile, t, t, t, 0));
    }
    static final Map<Integer, float[]> FOOD_RGB = new ConcurrentHashMap<>();
    /** A food's colour (the mean of its icon) for what shows in a jar. */
    public static float[] foodColour(int food) {
        return FOOD_RGB.computeIfAbsent(food, f -> {
            int[] ic = null;
            try { ic = MarshintineItemIcons.icon16(f); if (ic == null && f > 255) ic = MarshintineAtlasExt.icon16(f); } catch (Throwable ignored) { }
            long r = 0, g = 0, b = 0, n = 0;
            if (ic != null) for (int v : ic) if ((v >>> 24) > 128) { r += (v >> 16) & 255; g += (v >> 8) & 255; b += v & 255; n++; }
            if (n == 0) {   // foods drawn only in the hand-made atlas: their colours by hand
                int rgb = switch (f) { case 24 -> 0xC0392B; case 28 -> 0x8A4A2A; case 46 -> 0x8A9A88; case 47 -> 0x7A4A2C; case 102 -> 0xC84A6A; case 166 -> 0x5A8A3A; default -> 0xCCB380; };
                return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f};
            }
            float fr = r / (255f * n), fg = g / (255f * n), fb = b / (255f * n), grey = (fr + fg + fb) / 3f;   // a little richer than the mean
            return new float[]{Math.max(0, Math.min(1, grey + (fr - grey) * 1.6f)), Math.max(0, Math.min(1, grey + (fg - grey) * 1.6f)), Math.max(0, Math.min(1, grey + (fb - grey) * 1.6f))};
        });
    }

    /** The parts of a press, a bottle, a jar or a crock (with its contents, read from the jar record at x, y, z). */
    public static List<float[]> parts(int id, int meta, int x, int y, int z) {
        List<float[]> l = new ArrayList<>();
        switch (id) {
            case PRESS -> {
                l.add(p(0, 0, 1, 16, 2, 15, T_OAK, 0.92f, 0.92f, 0.92f, 0));                   // the bed
                l.add(p(1, 2, 6, 3, 15, 10, T_OAK, 1f, 1f, 1f, 0)); l.add(p(13, 2, 6, 15, 15, 10, T_OAK, 1f, 1f, 1f, 0));   // the posts
                l.add(p(0.5f, 12.5f, 5.5f, 15.5f, 15, 10.5f, T_OAK, 0.96f, 0.96f, 0.96f, 0));   // the head beam
                l.add(p(7.2f, 6.5f, 7.2f, 8.8f, 17.5f, 8.8f, T_IRON, 1f, 1f, 1f, 0));           // the screw
                l.add(p(3.5f, 16.6f, 7.4f, 12.5f, 17.4f, 8.6f, T_IRON, 0.9f, 0.9f, 0.9f, 0));   // its bar
                l.add(p(4.5f, 5.5f, 4.5f, 11.5f, 6.5f, 11.5f, T_IRON, 0.85f, 0.85f, 0.85f, 0)); // the plate
                if (jarMode(meta)) l.add(p(5, 2, 5, 11, 5, 11, T_IRON, 0.62f, 0.62f, 0.64f, 0));   // the mould: a jar's...
                else { l.add(p(6, 2, 6, 10, 3.6f, 10, T_IRON, 0.62f, 0.62f, 0.64f, 0)); l.add(p(7, 3.6f, 7, 9, 5, 9, T_IRON, 0.62f, 0.62f, 0.64f, 0)); }   // ... or a bottle's
            }
            case SEA_BOTTLE, UNFIRED_BOTTLE, STONEWARE_BOTTLE -> {
                int t = id == SEA_BOTTLE ? T_SEA_GLASS : id == UNFIRED_BOTTLE ? MarshintinePottery.T_CLAY : T_STONEWARE;
                float r = id == SEA_BOTTLE ? 2.4f : 2.8f;
                oct(l, r, 0, 6, t, 1f, 1); oct(l, r * 0.68f, 6, 7.2f, t, 1f, 0); oct(l, 0.9f, 7.2f, 10f, t, 1f, 0); oct(l, 1.2f, 10f, 10.6f, t, 1.05f, 0);
                if (id != UNFIRED_BOTTLE) oct(l, 0.7f, 10.6f, 11.8f, T_CORK, 1f, 0);
            }
            default -> {   // jars and crocks
                boolean crock = id == CROCK;
                int t = crock ? T_CROCK : id == SEA_JAR ? T_SEA_GLASS : id == UNFIRED_CROCK ? MarshintinePottery.T_CLAY : T_JAR_GLASS;
                float r = crock || id == UNFIRED_CROCK ? 3.8f : 3.2f, top = crock || id == UNFIRED_CROCK ? 7.6f : 6.8f;
                Jar j = isJar(id) ? JARS_HELD.get(MarshintineStorage.chestKey(x, y, z)) : null;
                if (j != null && j.count > 0 && id != SEA_JAR) {   // what's inside, as high as there's food
                    float[] fc = foodColour(j.food), br = {0.86f, 0.80f, 0.52f};
                    float k = j.pickled ? 0.45f : 0.20f, h = 0.5f + (top - 1.0f) * j.count / CAPACITY;
                    float cr = fc[0] + (br[0] - fc[0]) * k, cg = fc[1] + (br[1] - fc[1]) * k, cb = fc[2] + (br[2] - fc[2]) * k;
                    oct(l, r - 0.5f, 0.4f, h, T_BRINE, 1f, 0);
                    for (int q = l.size() - 2; q < l.size(); q++) { l.get(q)[7] = cr; l.get(q)[8] = cg; l.get(q)[9] = cb; }
                } else if (j != null && j.brine && id != SEA_JAR) {
                    oct(l, r - 0.5f, 0.4f, 2.4f, T_BRINE, 0.92f, 0);   // brine alone
                }
                oct(l, r, 0, top, t, 1f, 1);
                if (crock || id == UNFIRED_CROCK) {
                    octRing(l, r - 0.8f, r + 0.2f, top, top + 1.0f, t, 1.04f);
                    if (j != null && (j.brine || j.count > 0)) { oct(l, r + 0.5f, top + 1.0f, top + 1.5f, T_CLOTH, 1f, 0); octRing(l, r + 0.2f, r + 0.6f, top + 0.3f, top + 0.9f, T_CORK, 0.8f); }   // a cloth tied over it
                } else {
                    octRing(l, r - 0.7f, r, top, top + 0.8f, t, 1.04f);
                    oct(l, r + 0.2f, top + 0.8f, top + 1.6f, T_CORK, 1f, 0);   // the lid
                }
            }
        }
        return l;
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------------
    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_SHALE -> shale(u, v, false);
                case T_SHALE_TOP -> shale(u, v, true);
                case T_SHALE_GLASS -> shaleGlass(u, v, x, y, S);
                case T_OAK -> oak(u, v);
                case T_IRON -> mul(0xFF5A5C62, 0.8f + fbm(u, v, 8, 8, 711, 3) * 0.35f + (rnd(x, y, 713) > 0.97f ? 0.25f : 0));
                case T_JAR_GLASS -> jarGlass(u, v, x, y, S);
                case T_SEA_GLASS -> seaGlass(u, v);
                case T_STONEWARE -> stoneware(u, v, x, y, 0xFF7A4A28, 0xFF9C6634);
                case T_CROCK -> crock(u, v, x, y);
                case T_CORK -> mul(0xFFA8804E, 0.78f + fbm(u, v, 12, 12, 721, 2) * 0.3f + (rnd(x, y, 723) > 0.9f ? -0.18f : 0));
                case T_CLOTH -> cloth(u, v, x, y);
                default -> brine(u, v, x, y);
            };
        }
        return t;
    }
    /** Shale: thin dark beds of slate-blue and near-black, splitting along their layers, a crust of salt here and there. */
    static int shale(float u, float v, boolean top) {
        int c;
        if (top) {
            float n = fbm(u, v, 6, 6, 731, 3);
            c = mul(0xFF3C4450, 0.72f + n * 0.42f);
            if (Math.abs(vnoise(u, v, 5, 5, 733) - 0.5f) < 0.018f) c = mul(c, 0.55f);   // cracks across the bedding plane
        } else {
            float bed = v * 12 + fbm(u, v, 3, 3, 735, 2) * 1.6f;
            int k = (int) Math.floor(bed);
            float within = bed - k;
            int[] tones = {0xFF323A46, 0xFF465060, 0xFF2A2E36, 0xFF3E4654, 0xFF525C6A};
            c = mul(tones[Math.floorMod(k * 7 + 3, 5)], 0.86f + fbm(u * 2, v, 8, 4, 737, 2) * 0.22f);
            if (within < 0.10f) c = mul(c, 0.62f);                 // the parting between beds
            else if (within < 0.22f) c = mul(c, 1.10f);            // its lit lip
        }
        if (fbm(u, v, 5, 5, 739, 3) > 0.72f && rnd((int) (u * 64), (int) (v * 64), 741) > 0.7f) c = lerp(c, 0xFFD8DCDA, 0.45f);   // a few grains of salt crust
        return c;
    }
    static int shaleGlass(float u, float v, int x, int y, int S) {
        int c = lerp(0xFF3E8A72, 0xFF6ABAA0, fbm(u, v, 4, 4, 751, 2));
        int a = 120;
        float bx = u * 9, by = v * 9; int cx = (int) bx, cy = (int) by;
        float ox = rnd(cx, cy, 753), oy = rnd(cx, cy, 755), rr = 0.10f + 0.22f * rnd(cx, cy, 757);
        float d = (float) Math.hypot(bx - cx - ox, by - cy - oy);
        if (d < rr) { a = 70; if (d > rr * 0.7f) { a = 200; c = lerp(c, 0xFFE8FFF6, 0.5f); } }   // a bubble, its rim catching light
        if (x == 0 || y == 0 || x == S - 1 || y == S - 1) { a = 230; c = mul(c, 0.8f); }
        if (Math.abs(u - v - 0.25f) < 0.03f) { a = 200; c = lerp(c, 0xFFFFFFFF, 0.4f); }
        return (a << 24) | (c & 0xFFFFFF);
    }
    static int oak(float u, float v) {
        float grain = (float) Math.sin((u * 18 + fbm(u, v, 3, 6, 761, 3) * 3) * Math.PI);
        int c = lerp(0xFF7A5634, 0xFFA07448, 0.5f + grain * 0.25f + fbm(u, v, 6, 12, 763, 2) * 0.2f);
        return mul(c, (u * 4) % 1 < 0.06f ? 0.75f : 1f);
    }
    /** Clear jar glass: only its edges, a few streaks of light and the faintest tint stay (the rest shows what's inside). */
    static int jarGlass(float u, float v, int x, int y, int S) {
        if (y < 3 || y > S - 3) return 0xFFC8E0DC;                                     // the thick rim and base
        if (Math.abs(u - 0.26f) < 0.022f + 0.01f * (float) Math.sin(v * 7) && v > 0.12f && v < 0.84f) return 0xFFEFF8F6;   // one streak of light
        if (u > 0.36f && u < 0.38f && v > 0.2f && v < 0.5f) return 0xFFDCEEEA;           // and a fainter one
        return 0;
    }
    static int seaGlass(float u, float v) {
        int c = lerp(0xFF2E7A64, 0xFF5AA890, fbm(u, v, 4, 6, 771, 3));
        float bx = u * 10, by = v * 10; int cx = (int) bx, cy = (int) by;
        float d = (float) Math.hypot(bx - cx - rnd(cx, cy, 773), by - cy - rnd(cx, cy, 775)), rr = 0.08f + 0.16f * rnd(cx, cy, 777);
        if (d < rr) c = d > rr * 0.65f ? lerp(c, 0xFFD8FFF0, 0.55f) : mul(c, 1.12f);
        float hl = (float) Math.exp(-Math.pow((u - 0.28f) / 0.06f, 2));
        return lerp(c, 0xFFFFFFFF, hl * 0.45f);
    }
    static int stoneware(float u, float v, int x, int y, int a, int b) {
        int c = lerp(a, b, fbm(u, v, 5, 8, 781, 3));
        if (rnd(x, y, 783) > 0.93f) c = mul(c, 0.72f);                 // the orange-peel of a salt glaze
        else if (rnd(x, y, 785) > 0.95f) c = mul(c, 1.25f);
        return lerp(c, 0xFFFFFFFF, (float) Math.exp(-Math.pow((u - 0.3f) / 0.07f, 2)) * 0.25f);
    }
    static int crock(float u, float v, int x, int y) {
        int c = stoneware(u, v, x, y, 0xFFC8BCA4, 0xFFDCD2BE);
        if (v < 0.08f) c = mul(c, 0.82f);
        if (Math.abs(v - 0.22f) < 0.045f) c = lerp(c, 0xFF3A5A9A, 0.85f);          // a cobalt band under the rim
        if (Math.abs(v - 0.30f) < 0.012f) c = lerp(c, 0xFF3A5A9A, 0.6f);
        return c;
    }
    static int cloth(float u, float v, int x, int y) {
        boolean warp = ((x + y) & 1) == 0;
        int c = mul(0xFFE2D8C2, warp ? 1.02f : 0.92f);
        if (Math.abs(u - 0.5f) < 0.03f || Math.abs(v - 0.5f) < 0.03f) c = 0xFF8A6A44;   // the string
        return mul(c, 0.9f + fbm(u, v, 8, 8, 791, 2) * 0.15f);
    }
    /** Brine with food in it (tinted by the food's colour where drawn): chunks with light edges in cloudy liquid. */
    static int brine(float u, float v, int x, int y) {
        float bx = u * 6 + fbm(u, v, 4, 4, 805, 2) * 0.8f, by = v * 6; int cx = (int) Math.floor(bx), cy = (int) Math.floor(by);
        float ox = 0.3f + 0.4f * rnd(cx, cy, 807), oy = 0.3f + 0.4f * rnd(cx, cy, 809);
        float d = (float) Math.hypot(bx - cx - ox, by - cy - oy) * (0.8f + rnd(cx, cy, 801) * 0.4f);   // rounded pieces packed in the brine
        int c = d < 0.42f ? mul(0xFFFFFFFF, 0.80f + (0.42f - d) * 0.6f - (by - cy - oy) * 0.2f) : 0xFFB8B096;
        if (d > 0.40f && d < 0.46f) c = 0xFFA09A84;
        return mul(c, 0.92f + fbm(u, v, 8, 8, 803, 2) * 0.12f);
    }

    // ---- item pictures -----------------------------------------------------------------------------------------------------
    static float profile(int id, float h) {
        return switch (id) {
            case SEA_BOTTLE, GLASS_BOTTLE -> h < 0.50f ? 0.18f : h < 0.62f ? 0.18f - (h - 0.5f) * 0.9f : h < 0.95f ? 0.07f : h < 1f ? 0.09f : 0;
            case UNFIRED_BOTTLE, STONEWARE_BOTTLE -> h < 0.55f ? 0.21f : h < 0.66f ? 0.21f - (h - 0.55f) * 1.0f : h < 0.94f ? 0.08f : h < 1f ? 0.10f : 0;
            case UNFIRED_CROCK, CROCK -> h < 0.86f ? 0.30f + h * 0.02f : h < 1f ? 0.32f : 0;
            default -> h < 0.82f ? 0.25f : h < 0.90f ? 0.22f : h < 1f ? 0.27f : 0;   // jars (and jars of pickles)
        };
    }
    static int[] vessel(int id, int tile, int S, float top, int contentsFood, boolean pickled) {
        int[] tex = tile == MarshintinePottery.T_CLAY ? MarshintinePottery.face(tile, S) : face(tile, S), t = new int[S * S];
        float bottom = 0.94f;
        float[] fc = contentsFood == 0 ? null : foodColour(contentsFood);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            if (v < top || v > bottom) continue;
            float h = 1f - (v - top) / (bottom - top), r = profile(id, h), dx = u - 0.5f;
            if (r <= 0 || Math.abs(dx) > r) continue;
            float nx = dx / r, shade = 0.66f + 0.44f * (float) Math.sqrt(Math.max(0, 1 - nx * nx)) - nx * 0.14f;
            int c = tex[Math.min(S - 1, (int) ((1 - h) * S)) * S + Math.min(S - 1, (int) ((0.5f + nx * 0.5f) * S))];
            if (fc != null && h < 0.78f) {   // the food behind the glass
                float k = pickled ? 0.22f : 0.08f;
                int food = 0xFF000000 | ((int) (255 * (fc[0] + (0.86f - fc[0]) * k)) << 16) | ((int) (255 * (fc[1] + (0.80f - fc[1]) * k)) << 8) | (int) (255 * (fc[2] + (0.52f - fc[2]) * k));
                food = mul(food, ((brine(u * 0.8f, v * 0.8f, x, y) & 255) / 215f));   // pieces of it packed in brine
                c = (c >>> 24) > 0 ? lerp(food, c | 0xFF000000, ((c >>> 24) / 255f) * 0.55f) : food;
            } else if ((c >>> 24) == 0) c = (0x50 << 24) | 0xC8E0DC;   // empty glass shows faintly
            t[y * S + x] = (c >>> 24) < 0x50 ? c : (c & 0xFF000000) | (mul(c | 0xFF000000, shade) & 0xFFFFFF);
        }
        // the lid or cork
        boolean bottle = id == SEA_BOTTLE || id == UNFIRED_BOTTLE || id == STONEWARE_BOTTLE;
        if (id != UNFIRED_BOTTLE && id != UNFIRED_CROCK) {
            int[] cork = face(id == CROCK && contentsFood != 0 ? T_CLOTH : T_CORK, S);
            float lw = bottle ? 0.06f : 0.28f, l0 = top - (bottle ? 0.07f : 0.05f);
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
                float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                if (v >= l0 && v < top + 0.01f && Math.abs(u - 0.5f) < lw) t[y * S + x] = mul(cork[y * S + x], 1.0f - Math.abs(u - 0.5f));
            }
        }
        outline(t, S);
        return t;
    }

    public static int[] iconAt(int id, int S) {
        if (isPickled(id)) return vessel(GLASS_JAR, T_JAR_GLASS, S, 0.22f, rawOf(id), true);
        return switch (id) {
            case SHALE -> { int[] t = new int[S * S]; cube(t, S, face(T_SHALE_TOP, S), face(T_SHALE, S)); yield t; }
            case SHALE_GLASS -> { int[] t = new int[S * S]; int[] g = face(T_SHALE_GLASS, S); for (int i = 0; i < g.length; i++) g[i] |= 0xC0000000; cube(t, S, g, g); yield t; }
            case SALT -> saltIcon(S);
            case PRESS -> pressIcon(S);
            case SEA_BOTTLE -> vessel(id, T_SEA_GLASS, S, 0.10f, 0, false);
            case UNFIRED_BOTTLE -> vessel(id, MarshintinePottery.T_CLAY, S, 0.10f, 0, false);
            case STONEWARE_BOTTLE -> vessel(id, T_STONEWARE, S, 0.10f, 0, false);
            case GLASS_JAR -> vessel(id, T_JAR_GLASS, S, 0.22f, 0, false);
            case SEA_JAR -> vessel(id, T_SEA_GLASS, S, 0.22f, 0, false);
            case UNFIRED_CROCK -> vessel(id, MarshintinePottery.T_CLAY, S, 0.26f, 0, false);
            default -> vessel(CROCK, T_CROCK, S, 0.26f, 0, false);
        };
    }
    static int[] saltIcon(int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            float heap = 0.86f - 0.42f * (float) Math.exp(-Math.pow((u - 0.5f) / 0.24f, 2));   // a little heap of crystals
            if (v < heap || v > 0.88f) continue;
            float bx = u * 12, by = v * 12; int cx = (int) bx, cy = (int) by;
            float fx = bx - cx, fy = by - cy;
            int c = mul(0xFFF2F2EE, 0.82f + rnd(cx, cy, 811) * 0.2f);
            if (fx < 0.18f || fy < 0.18f) c = mul(c, 0.78f);                 // the cubes' edges
            if (fx > 0.7f && fy < 0.4f) c = 0xFFFFFFFF;
            t[y * S + x] = mul(c, 0.86f + (0.5f - u) * 0.3f);
        }
        outline(t, S);
        return t;
    }
    static int[] pressIcon(int S) {
        int[] t = new int[S * S], o = face(T_OAK, S), ir = face(T_IRON, S);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c = 0;
            if (v > 0.82f && v < 0.94f && u > 0.06f && u < 0.94f) c = o[y * S + x];                       // the bed
            if (v > 0.16f && v < 0.84f && (Math.abs(u - 0.14f) < 0.06f || Math.abs(u - 0.86f) < 0.06f)) c = mul(o[y * S + x], 1.05f);   // the posts
            if (v > 0.16f && v < 0.30f && u > 0.06f && u < 0.94f) c = mul(o[y * S + x], 0.95f);             // the head beam
            if (v > 0.04f && v < 0.62f && Math.abs(u - 0.5f) < 0.045f) c = ir[y * S + x];                   // the screw
            if (v > 0.04f && v < 0.09f && u > 0.28f && u < 0.72f) c = mul(ir[y * S + x], 0.9f);             // its bar
            if (v > 0.60f && v < 0.66f && u > 0.28f && u < 0.72f) c = mul(ir[y * S + x], 0.85f);            // the plate
            if (v > 0.70f && v < 0.82f && u > 0.38f && u < 0.62f) c = mul(ir[y * S + x], 0.6f);             // the mould
            t[y * S + x] = c;
        }
        outline(t, S);
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    /** Items in the atlas's extension rows (the rest of the pickles live on icon pages). */
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = FIRST; id <= Math.min(LAST, MarshintineAtlasMap.EXT_MAX); id++) { int[] s = MarshintineAtlasMap.itemSlot(id); put(sheet, w, s[0] * cell, s[1] * cell, cell, iconAt(id, cell)); }
    }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
