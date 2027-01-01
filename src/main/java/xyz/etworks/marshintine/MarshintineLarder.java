package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.185 The Highland Larder.
 *
 * <ul>
 * <li><b>Four new crops</b> for farmland, each drawn in four stages: <b>oats</b>, <b>kail</b>, <b>leeks</b> and
 *     <b>Glowbells</b>. Oats and leeks are sown from themselves, kail from Kail Seeds (a kail leaf gives two), and
 *     Glowbells from Glowbell Bulbs. Wild oats, kail seeds and leeks turn up when you cut heather fern in the
 *     Highlands; Glowbell Bulbs come away with glowing cave lichen. Kail and leeks shrug off the winter. Kail and
 *     Glowbells can be picked by hand and grow on. Glowbells need no light at all and grow best out of the sun.
 *     Ripe, they glow softly.</li>
 * <li><b>The Cooking Pot</b>: an iron pot on three legs. Set it on a campfire, magma, lava or a lit Rose Kiln, and use
 *     it with up to six ingredients. When they make a dish, it simmers, then serves two or three helpings. Broths are
 *     ladled out with a Bowl (and you get the bowl back when you've eaten). Haggis comes out by hand. An empty hand takes
 *     back the last thing put in.</li>
 * <li><b>Dishes</b>: Kail Broth, Cock-a-Leekie, Neep Bree, Tattie Soup, Skirlie, Kail Brose, Glowbell Broth, Haggis (with
 *     neeps and tatties), and from the workbench, Oatcakes and Glowbell Tart. The pot also makes the Stew Pot's Cullen
 *     Skink, Stovies and Scotch Broth, and porridge, and Cranachan can now be made on the workbench. Glowbell dishes leave your eyes
 *     sharp in the dark for a while.</li>
 * <li><b>Food you can set down</b>: sneak and use a dish (or a pie, a loaf, porridge or a roast) on top of a block to
 *     set it there. Use it with an empty hand to eat it where it sits; sneak to pick it back up. Earthenware Plates
 *     (two Sea Clay side by side) can be set out first and filled.</li>
 * </ul>
 * Pots and set dishes are kept in the realm file {@code data/larder.txt}.
 */
public final class MarshintineLarder {
    private MarshintineLarder() { }

    // ---- ids (append-only) -------------------------------------------------------------------------------------------------
    public static final int CROPS = 4, STAGES = 4, OAT = 0, KAIL_K = 1, LEEK_K = 2, GLOW_K = 3;
    public static final int CROP0 = 1166, LAST_CROP = 1181;
    public static final int OATS = 1182, KAIL_SEEDS = 1183, KAIL = 1184, LEEK = 1185, GLOWBELL_BULB = 1186, GLOWBELL = 1187;
    public static final int POT = 1188, PLATE = 1189;
    public static final int KAIL_BROTH = 1190, COCK_A_LEEKIE = 1191, NEEP_BREE = 1192, TATTIE_SOUP = 1193, SKIRLIE = 1194, GLOWBELL_BROTH = 1195,
            KAIL_BROSE = 1196, HAGGIS = 1197, OATCAKES = 1198, GLOWBELL_TART = 1199;
    public static final int FIRST = 1166, LAST = 1199;
    public static final String[] CROP_KEY = {"oat", "kail", "leek", "glowbell"}, CROP_NAME = {"OATS", "KAIL", "LEEKS", "GLOWBELLS"};
    public static final String[] STAGE_NAME = {"SPROUTING", "YOUNG", "GROWN", "RIPE"};

    /** Terrain extension tiles (after the Loom's tartans, 429). */
    public static final int T_CROP0 = 430, T_STEW = 446, T_BOWL = 447, T_CRUST = 448, T_OATMEAL = 449, T_PLATE = 450, T_HAGGIS = 451, T_LEAF = 452, T_STRAW = 453, T_FLAME = 454, T_FIRE = 455;
    public static final int TILE_FIRST = 430, TILE_LAST = 455;

    public static final int LICHEN_ID = 95;
    static final int FLOWER = 9, LICHEN = 95, CARRIER = 195, STICK = 12, BOWL = 150, WHEAT = 155, BERRIES = 102, SUGAR = 145, CLAY = 168, COBALT = 85,
            RAW_MUTTON = 182, RAW_BEEF = 183, ROAST_MUTTON = 188, ROAST_BEEF = 189, RAW_POULTRY = 190, KIPPER = 607, SMOKED_SALMON = 918, SMOKED_FISH = 919,
            TATTIE = 460, NEEP = 459, CAMPFIRE = 72, MAGMA = 39, KILN = 8, PORRIDGE = 187, BERRY_PIE = 148, BREAD = 147, STEW = 149, CLAPSHOT = 462;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isCrop(int id) { return id >= CROP0 && id <= LAST_CROP; }
    public static int cropKind(int id) { return (id - CROP0) / STAGES; }
    public static int stage(int id) { return (id - CROP0) % STAGES; }
    public static int crop(int kind, int stage) { return CROP0 + kind * STAGES + Math.max(0, Math.min(STAGES - 1, stage)); }
    public static boolean ripe(int id) { return isCrop(id) && stage(id) == STAGES - 1; }
    public static boolean isModel(int id) { return id == POT || id == PLATE || MarshintineCozy.isModel(id); }   /* v0.1.188 the kettle and the stove */
    public static boolean isDish(int id) { return id >= KAIL_BROTH && id <= GLOWBELL_TART; }
    /** Dishes served in a bowl (the bowl comes back when one is eaten). */
    public static boolean inBowl(int id) { return id >= KAIL_BROTH && id <= KAIL_BROSE; }
    /** The Highland Stew Pot's dishes (v0.1.12), which the Cooking Pot can make too. */
    public static final int CULLEN_SKINK = 319, STOVIES = 320, SCOTCH_BROTH = 321, CRANACHAN = 322;
    /** Dishes that sharpen your eyes in the dark for a while. */
    public static boolean glows(int id) { return id == GLOWBELL_BROTH || id == GLOWBELL_TART; }
    public static final float GLOW_SECONDS = 90f;

    /** What a held item sows, or -1. */
    public static int kindForSeed(int item) {
        return switch (item) { case OATS -> OAT; case KAIL_SEEDS -> KAIL_K; case LEEK -> LEEK_K; case GLOWBELL_BULB -> GLOW_K; default -> -1; };
    }
    public static int seedOf(int kind) { return switch (kind) { case OAT -> OATS; case KAIL_K -> KAIL_SEEDS; case LEEK_K -> LEEK; default -> GLOWBELL_BULB; }; }

    /** {hunger, saturation x100}. */
    static final int[][] FOOD = {{KAIL, 2, 30}, {LEEK, 1, 20}, {GLOWBELL, 1, 10},
            {KAIL_BROTH, 6, 90}, {COCK_A_LEEKIE, 8, 100}, {NEEP_BREE, 6, 80}, {TATTIE_SOUP, 7, 90}, {SKIRLIE, 5, 70}, {GLOWBELL_BROTH, 6, 90},
            {KAIL_BROSE, 6, 100}, {HAGGIS, 10, 110}, {OATCAKES, 3, 60}, {GLOWBELL_TART, 7, 80}};

    // ---- registration -----------------------------------------------------------------------------------------------------
    static final String[][] CROP_ABOUT = {
            {"Oats, just through the soil", "Young oats, still green", "Oats in their loose drooping heads", "Ripe oats, pale gold. Break for oats to eat, sow or cook"},
            {"A kail seedling", "Young kail", "Kail with its curly leaves", "Kail ready to pick: use it to take leaves and leave the plant to grow on"},
            {"A leek, just started", "A young leek", "A leek thickening", "A leek ready to lift"},
            {"A Glowbell shoot. Glowbells need no light", "Young Glowbells", "Glowbells in bud", "Glowbells in flower, glowing softly: pick them and they flower again"}};
    static void register() {
        for (int k = 0; k < CROPS; k++) for (int s = 0; s < STAGES; s++) {
            int id = crop(k, s), tile = T_CROP0 + k * STAGES + s;
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, CROP_KEY[k] + "_crop_" + s, CROP_NAME[k] + " (" + STAGE_NAME[s] + ")",
                    k == GLOW_K && s == STAGES - 1 ? LICHEN : FLOWER, tile, tile, tile, CROP_ABOUT[k][s], MarshintineFlatBlocks.SHAPE_CROP, false, FLOWER, FLOWER, 0));
        }
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(POT, "cooking_pot", "COOKING POT", CARRIER, T_STEW, T_STEW, T_STEW,
                "Craft: a Stick (the bail) over five Cobalt Ingots in a U. Set it on a campfire, magma or a lit kiln, put in what you want to cook, and wait. Ladle broths out with a Bowl",
                MarshintineFlatBlocks.SHAPE_CUBE, false, COBALT, COBALT, 0));
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(PLATE, "earthenware_plate", "EARTHENWARE PLATE", CARRIER, T_PLATE, T_PLATE, T_PLATE,
                "Craft: two Sea Clay side by side, for two. Set one out and put a dish on it; dishes can also be set straight on a table (sneak and use)",
                MarshintineFlatBlocks.SHAPE_CUBE, false, CLAY, CLAY, 0));
        MarshintineCozy.register();   /* v0.1.188 */
    }

    public static int[] recipe(int[] p, int h, int w) {
        { int[] cz = MarshintineCozy.recipe(p, h, w); if (cz != null) return cz; }   /* v0.1.188 */
        Map<Integer, Integer> c = new HashMap<>(); int n = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; }
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{0, STICK, 0, COBALT, 0, COBALT, COBALT, COBALT, COBALT})) return new int[]{POT, 1};
        if (h == 1 && w == 2 && p[0] == CLAY && p[1] == CLAY) return new int[]{PLATE, 2};
        if (n == 1 && c.getOrDefault(KAIL, 0) == 1) return new int[]{KAIL_SEEDS, 2};
        if (n == 2 && c.getOrDefault(GLOWBELL, 0) == 2) return new int[]{GLOWBELL_BULB, 1};
        if (n == 3 && c.getOrDefault(OATS, 0) == 3) return new int[]{OATCAKES, 3};
        if (n == 3 && c.getOrDefault(OATS, 0) == 2 && c.getOrDefault(MarshintineIndustry.BUTTER, 0) == 1) return new int[]{MarshintineIndustry.BANNOCK, 2};   /* v0.1.268 */
        if (n == 2 && c.getOrDefault(MarshintineIndustry.CROWDIE, 0) == 1 && c.getOrDefault(OATCAKES, 0) == 1) return new int[]{MarshintineIndustry.CROWDIE_OATCAKES, 1};   /* v0.1.269 */
        if (n == 3 && c.getOrDefault(OATS, 0) == 1 && c.getOrDefault(BERRIES, 0) == 1 && c.getOrDefault(MarshintineBees.HONEY_BOTTLE, 0) == 1) return new int[]{CRANACHAN, 1};
        if (n == 4 && c.getOrDefault(GLOWBELL, 0) == 2 && c.getOrDefault(SUGAR, 0) == 1 && c.getOrDefault(WHEAT, 0) == 1) return new int[]{GLOWBELL_TART, 1};
        return null;
    }
    /** Crafting Cranachan leaves the honey's bottle behind. */
    public static int leftover(int result, int ingredient) { return result == CRANACHAN && ingredient == MarshintineBees.HONEY_BOTTLE ? MarshintineBees.GLASS_BOTTLE : 0; }

    // ---- crops ------------------------------------------------------------------------------------------------------------
    /** Seconds, on average, for a crop to go one stage in good conditions (two of the old crops' ages). */
    public static final double SECONDS_PER_STAGE = 2 * MarshintineFarm.SECONDS_PER_AGE;

    public static double seasonFactor(int kind, MarshintineStratosphere.Season s) {
        if (s == null || kind == GLOW_K) return 1.0;
        return switch (kind) {
            case OAT -> switch (s) { case SPRING -> 1.2; case SUMMER -> 1.2; case AUTUMN -> 1.0; case WINTER -> 0.4; };
            case KAIL_K -> switch (s) { case SPRING -> 1.0; case SUMMER -> 0.9; case AUTUMN -> 1.15; case WINTER -> 1.0; };   // kail likes the cold
            default -> switch (s) { case SPRING -> 1.1; case SUMMER -> 1.0; case AUTUMN -> 1.1; case WINTER -> 0.85; };       // leeks stand the winter
        };
    }
    /** Stages a second for a crop in these conditions. Glowbells grow in the dark and sulk in full sun. */
    public static double growthRate(int kind, boolean wet, boolean rich, boolean raining, boolean sunlit, MarshintineStratosphere.Season s) {
        double r = 1.0 / SECONDS_PER_STAGE;
        if (!wet) r *= 0.45;
        if (rich) r *= 1.5;
        if (raining) r *= 1.25;
        if (kind == GLOW_K && sunlit) r *= 0.5;
        return r * seasonFactor(kind, s);
    }

    /** Sows the held item on farmland at (x, y, z): the kind, or -1. */
    public static int plant(InfiniteChunkWorld w, int x, int y, int z, int item) {
        int kind = kindForSeed(item);
        if (kind < 0 || !MarshintineFarm.isFarmland(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) return -1;
        if (y + 1 >= InfiniteChunkWorld.MAX_Y || (w.getBlockIfLoaded(x, y + 1, z) & 0xFF) != 0) return -1;
        MarshintineFarm.inDim(w.dimension);
        w.setBlock(x, y + 1, z, crop(kind, 0));
        MarshintineFarm.track(x, y + 1, z); MarshintineFarm.track(x, y, z);
        return kind;
    }

    /** What a crop gives when broken. */
    public static List<int[]> drops(int id, boolean rich, Random rng) {
        List<int[]> d = new ArrayList<>();
        int k = cropKind(id), bonus = rich ? 1 : 0;
        if (!ripe(id)) { d.add(new int[]{seedOf(k), 1}); return d; }
        switch (k) {
            case OAT -> d.add(new int[]{OATS, 2 + rng.nextInt(2) + bonus});
            case KAIL_K -> { d.add(new int[]{KAIL, 2 + rng.nextInt(2) + bonus}); if (rng.nextBoolean()) d.add(new int[]{KAIL_SEEDS, 1}); }
            case LEEK_K -> d.add(new int[]{LEEK, 2 + rng.nextInt(2) + bonus});
            default -> { d.add(new int[]{GLOWBELL, 2 + rng.nextInt(3) + bonus}); if (rng.nextInt(3) == 0) d.add(new int[]{GLOWBELL_BULB, 1}); }
        }
        return d;
    }
    /** Kail and Glowbells can be picked by hand and grow on; oats and leeks are lifted whole. */
    public static boolean regrows(int kind) { return kind == KAIL_K || kind == GLOW_K; }

    /** Right-click on a ripe kail or Glowbell: its harvest, and the plant goes back a stage or two. Null when nothing. */
    public static List<int[]> handPick(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        int id = w.getFlatIfLoaded(x, y, z);
        if (!ripe(id) || !regrows(cropKind(id))) return null;
        int below = w.getMeta(x, y - 1, z);
        boolean rich = MarshintineFarm.isFarmland(w.getBlockIfLoaded(x, y - 1, z), below) && MarshintineFarm.isRich(below);
        List<int[]> d = drops(id, rich, rng);
        d.removeIf(s -> s[0] == KAIL_SEEDS || s[0] == GLOWBELL_BULB);
        w.setBlock(x, y, z, crop(cropKind(id), cropKind(id) == KAIL_K ? 1 : 2));
        MarshintineFarm.inDim(w.dimension); MarshintineFarm.track(x, y, z);
        return d;
    }

    public static boolean boneMeal(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        int id = w.getFlatIfLoaded(x, y, z);
        if (!isCrop(id) || ripe(id)) return false;
        w.setBlock(x, y, z, crop(cropKind(id), stage(id) + 1 + (rng.nextInt(3) == 0 ? 1 : 0)));
        MarshintineFarm.inDim(w.dimension); MarshintineFarm.track(x, y, z);
        return true;
    }

    /** The farm tick for one of our crops: false when it is gone (popped off or not ours any more). */
    public static boolean tickCrop(InfiniteChunkWorld w, int id, int x, int y, int z, float dt, boolean raining, MarshintineStratosphere.Season season, Random rng, MarshintineFarm.Dropper out) {
        int below = w.getMeta(x, y - 1, z);
        if (!MarshintineFarm.isFarmland(w.getBlockIfLoaded(x, y - 1, z), below)) { pop(w, x, y, z, out); return false; }
        if (ripe(id)) return true;
        int k = cropKind(id);
        boolean sun = MarshintineFarm.skyOpen(w, x, y, z);
        double p = growthRate(k, MarshintineFarm.isWet(below), MarshintineFarm.isRich(below), raining && sun, sun, season) * dt * MarshintineShrines.growthScale();
        if (rng.nextDouble() < p && (k == GLOW_K || MarshintineFarm.lit(w, x, y, z))) w.setBlock(x, y, z, crop(k, stage(id) + 1));
        return true;
    }
    /** A crop whose soil went: it pops off and gives back its seed. */
    public static void pop(InfiniteChunkWorld w, int x, int y, int z, MarshintineFarm.Dropper out) {
        int id = w.getFlatIfLoaded(x, y, z);
        if (!isCrop(id)) return;
        w.setBlock(x, y, z, 0);
        if (out != null) out.drop(x, y, z, seedOf(cropKind(id)), 1);
    }

    /** Wild seeds from cutting heather fern in the Highlands: oats, kail seeds or a leek now and then (0 for none). */
    public static int fernSeed(Random rng) { int r = rng.nextInt(24); return r < 2 ? OATS : r == 2 ? KAIL_SEEDS : r == 3 ? LEEK : 0; }
    /** Glowing cave lichen gives up a Glowbell Bulb one time in five. */
    public static boolean lichenBulb(Random rng) { return rng.nextInt(5) == 0; }

    // ---- the cooking pot ---------------------------------------------------------------------------------------------------
    public static final int POT_SLOTS = 6;
    /** Sixteenths a pot sinks when it stands on a campfire, so its legs rest on the logs over the flames. */
    public static final float ON_FIRE_DROP = 10.5f;
    public static final float COOK_SECONDS = 30f;
    static final int[] MEAT = {RAW_BEEF, RAW_MUTTON, ROAST_BEEF, ROAST_MUTTON}, SMOKED = {SMOKED_FISH, KIPPER, SMOKED_SALMON};
    /** One pot recipe: what goes in (each slot one of a set) and what comes out. */
    public record Dish(int result, int servings, int[][] needs) { }
    static int[] one(int id) { return new int[]{id}; }
    public static final Dish[] DISHES = {
            new Dish(KAIL_BROTH, 3, new int[][]{one(KAIL), one(KAIL), one(LEEK), one(WHEAT)}),
            new Dish(COCK_A_LEEKIE, 3, new int[][]{one(RAW_POULTRY), one(LEEK), one(LEEK)}),
            new Dish(NEEP_BREE, 3, new int[][]{one(NEEP), one(NEEP), one(LEEK)}),
            new Dish(TATTIE_SOUP, 3, new int[][]{one(TATTIE), one(TATTIE), one(LEEK), one(KAIL)}),
            new Dish(KAIL_BROSE, 2, new int[][]{one(OATS), one(KAIL), one(KAIL)}),
            new Dish(CULLEN_SKINK, 3, new int[][]{SMOKED, one(TATTIE), one(LEEK)}),
            new Dish(STOVIES, 3, new int[][]{one(TATTIE), one(TATTIE), one(LEEK), MEAT}),
            new Dish(SCOTCH_BROTH, 3, new int[][]{one(RAW_MUTTON), one(WHEAT), one(TATTIE), one(LEEK)}),
            new Dish(SKIRLIE, 2, new int[][]{one(OATS), one(OATS), one(LEEK)}),
            new Dish(GLOWBELL_BROTH, 2, new int[][]{one(GLOWBELL), one(GLOWBELL), one(KAIL)}),
            new Dish(HAGGIS, 2, new int[][]{one(RAW_MUTTON), one(OATS), one(OATS), one(LEEK), one(NEEP), one(TATTIE)}),
            new Dish(PORRIDGE, 2, new int[][]{one(OATS), one(OATS)}),
    };
    static final Set<Integer> INGREDIENTS = new HashSet<>();
    static { for (Dish d : DISHES) for (int[] s : d.needs) for (int i : s) INGREDIENTS.add(i); }
    public static boolean ingredient(int id) { return INGREDIENTS.contains(id); }

    /** The dish these ingredients make (in any order), or null. */
    public static Dish match(int[] in) {
        List<Integer> have = new ArrayList<>(); for (int i : in) if (i != 0) have.add(i);
        for (Dish d : DISHES) if (d.needs.length == have.size() && fits(d.needs, 0, have, new boolean[have.size()])) return d;
        return null;
    }
    static boolean fits(int[][] needs, int k, List<Integer> have, boolean[] used) {
        if (k == needs.length) return true;
        for (int i = 0; i < have.size(); i++) if (!used[i]) for (int ok : needs[k]) if (ok == have.get(i)) { used[i] = true; if (fits(needs, k + 1, have, used)) return true; used[i] = false; break; }
        return false;
    }

    public static final class Pot {
        public final int[] in = new int[POT_SLOTS]; public float time; public int result, servings;
        int count() { int n = 0; for (int i : in) if (i != 0) n++; return n; }
        boolean empty() { return count() == 0 && servings <= 0; }
    }
    public static final class Served { public int item; Served(int i) { item = i; } }
    static final Map<String, Pot> POTS = new ConcurrentHashMap<>();
    static final Map<String, Served> SERVED = new ConcurrentHashMap<>();
    static final Set<String> CHANGED = ConcurrentHashMap.newKeySet();
    static Path file;
    public static Pot pot(String key) { return POTS.get(key); }
    public static int servedAt(String key) { Served s = SERVED.get(key); return s == null ? 0 : s.item; }

    /**
     * Uses the pot with what is in hand. Returns 1 when one held item went in (or a bowl was used), 2 when out[0] came
     * out, 0 when nothing happened (msg[0] may say why).
     */
    public static int usePot(String key, int held, boolean heated, int[] out, String[] msg) {
        Pot p = POTS.computeIfAbsent(key, k -> new Pot());
        try {
            if (p.servings > 0) {
                if (inBowl(p.result)) {
                    if (held == BOWL) { out[0] = p.result; if (--p.servings <= 0) { p.servings = 0; p.result = 0; } msg[0] = left(p); return 3; }
                    msg[0] = "LADLE IT OUT WITH A BOWL"; return 0;
                }
                if (held == 0) { out[0] = p.result; if (--p.servings <= 0) { p.servings = 0; p.result = 0; } msg[0] = left(p); return 2; }
                msg[0] = "TAKE IT OUT WITH AN EMPTY HAND"; return 0;
            }
            if (held != 0 && ingredient(held)) {
                if (p.count() >= POT_SLOTS) { msg[0] = "THE POT IS FULL"; return 0; }
                for (int i = 0; i < POT_SLOTS; i++) if (p.in[i] == 0) { p.in[i] = held; break; }
                p.time = 0;
                Dish d = match(p.in);
                msg[0] = d != null ? (heated ? "IT'S " + name(d.result) + " - LET IT SIMMER" : "IT'S " + name(d.result) + " - IT NEEDS A FIRE UNDER IT") : "IN IT GOES";
                return 1;
            }
            if (held == 0) {
                for (int i = POT_SLOTS - 1; i >= 0; i--) if (p.in[i] != 0) { out[0] = p.in[i]; p.in[i] = 0; p.time = 0; msg[0] = null; return 2; }
                msg[0] = "THE POT IS EMPTY: PUT IN WHAT YOU WANT TO COOK"; return 0;
            }
            if (p.count() > 0) {
                Dish d = match(p.in);
                msg[0] = d == null ? "THAT DOESN'T MAKE ANYTHING YET" : !heated ? "IT NEEDS A FIRE UNDER IT" : "SIMMERING: " + Math.round(100 * p.time / COOK_SECONDS) + "%";
            }
            return 0;
        } finally { if (p.empty()) POTS.remove(key); }
    }
    static String name(int id) { MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id); return d == null ? "FOOD" : d.displayName; }
    static String left(Pot p) { return p.servings <= 0 ? "THAT'S THE LAST OF IT" : p.servings + " MORE IN THE POT"; }

    public interface Heat { boolean at(String key); }
    /** v0.1.188: whether the block under (x, y, z) heats a pot or kettle: heats() or a Croft Stove. */
    public static boolean heatsBelow(InfiniteChunkWorld w, int x, int y, int z) {
        int b = w.getBlockIfLoaded(x, y - 1, z) & 0xFF;
        return heats(b, w.getMeta(x, y - 1, z), MarshintineLava.isLava(w, x, y - 1, z)) || w.getFlatIfLoaded(x, y - 1, z) == MarshintineCozy.STOVE || w.getFlatIfLoaded(x, y - 1, z) == MarshintineHome.FIREPLACE;   /* v0.1.191 a fireplace too */
    }
    /** Whether a block below a pot heats it: a campfire, magma, lava or a burning Rose Kiln. */
    public static boolean heats(int id, int meta, boolean lava) { return id == CAMPFIRE || id == MAGMA || lava || (id == KILN && MarshintineKilns.lit(meta)); }

    /** Simmers every pot with a dish in it and a fire under it; the keys of pots that finished go to CHANGED. */
    public static void tick(float dt, Heat heat) {
        MarshintineCozy.tick(dt, heat);   /* v0.1.188 kettles brew */
        if (!(dt > 0) || dt > 5) return;
        for (Map.Entry<String, Pot> e : POTS.entrySet()) {
            Pot p = e.getValue();
            if (p.servings > 0 || p.count() == 0) continue;
            Dish d = match(p.in);
            if (d == null || !heat.at(e.getKey())) continue;
            p.time += dt;
            if (p.time >= COOK_SECONDS) { Arrays.fill(p.in, 0); p.time = 0; p.result = d.result; p.servings = d.servings; CHANGED.add(e.getKey()); }
        }
    }
    public static List<String> takeChanged() { List<String> l = new ArrayList<>(CHANGED); CHANGED.removeAll(l); return l; }
    /** A value that changes with what a pot or plate holds (bits 2..6 of the block's state; bit 7 marks a real plate), so it redraws. */
    public static int stateBits(String key) {
        int h = 0;
        Pot p = POTS.get(key);
        if (p != null) { for (int i : p.in) h = h * 31 + i; h = h * 31 + p.result * 7 + p.servings; }
        Served s = SERVED.get(key);
        if (s != null) h = h * 31 + s.item;
        h = h * 31 + MarshintineCozy.stateHash(key);   /* v0.1.188 */
        return h == 0 ? 0 : ((h & 0x1F) | 1) << 2;
    }

    // ---- food set down -------------------------------------------------------------------------------------------------
    /** Foods that can be set down: the Larder's dishes and the game's pies, loaves, porridge, stews and roasts. */
    /** Foods drawn in a bowl when set down. */
    public static boolean bowlFood(int id) { return inBowl(id) || id == PORRIDGE || id == STEW || id == CLAPSHOT || id == CULLEN_SKINK || id == STOVIES || id == SCOTCH_BROTH || id == CRANACHAN; }
    public static boolean servable(int id) {
        if (isDish(id)) return true;
        return switch (id) { case CULLEN_SKINK, STOVIES, SCOTCH_BROTH, CRANACHAN, 47, 188, 189, 191, 220, PORRIDGE, BERRY_PIE, BREAD, STEW, CLAPSHOT, MarshintinePumpkins.PUMPKIN_PIE -> true; default -> false; };
    }
    public static void serve(String key, int item) { SERVED.put(key, new Served(item)); }
    /** Takes the food off a plate or table (0 when none). */
    public static int unserve(String key) { Served s = SERVED.remove(key); return s == null ? 0 : s.item; }

    /** Everything a broken pot or plate held (a plate itself drops as the block). */
    public static List<int[]> broken(String key) {
        List<int[]> o = new ArrayList<>();
        Pot p = POTS.remove(key);
        if (p != null) { for (int i : p.in) if (i != 0) o.add(new int[]{i, 1}); if (p.servings > 0 && !inBowl(p.result)) o.add(new int[]{p.result, p.servings}); }
        Served s = SERVED.remove(key);
        if (s != null && s.item != 0) o.add(new int[]{s.item, 1});
        o.addAll(MarshintineCozy.broken(key));   /* v0.1.188 */
        return o;
    }

    /** Meta bit 7 of a plate: a real plate was set out (it stays when the food is eaten, and drops when broken). */
    public static final int REAL_PLATE = 1 << 7;

    // ---- saving --------------------------------------------------------------------------------------------------------------
    public static void open(Path realmFolder) {
        POTS.clear(); SERVED.clear(); CHANGED.clear(); MarshintineCozy.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("larder.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                String[] p = l.trim().split(" ");
                try {
                    if (p.length >= 3 + POT_SLOTS + 2 && p[0].equals("P")) {
                        Pot pt = new Pot();
                        for (int i = 0; i < POT_SLOTS; i++) { int v = Integer.parseInt(p[2 + i]); if (v == 0 || ingredient(v)) pt.in[i] = v; }
                        float t = Float.parseFloat(p[2 + POT_SLOTS]);
                        pt.time = Float.isFinite(t) ? Math.max(0, Math.min(COOK_SECONDS, t)) : 0;
                        int r = Integer.parseInt(p[3 + POT_SLOTS]), n = Integer.parseInt(p[4 + POT_SLOTS]);
                        boolean known = false; for (Dish d : DISHES) if (d.result == r) known = true;
                        if (known && n > 0) { pt.result = r; pt.servings = Math.min(3, n); }
                        if (!pt.empty()) POTS.put(p[1], pt);
                    } else if (p[0].equals("K")) { MarshintineCozy.readLine(p);   /* v0.1.188 kettles */
                    } else if (p.length >= 3 && p[0].equals("D")) {
                        int it = Integer.parseInt(p[2]);
                        if (servable(it)) SERVED.put(p[1], new Served(it));
                    }
                } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[LARDER] " + e); }
    }
    public static void save() {
        if (file == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Pot> e : new TreeMap<>(POTS).entrySet()) {
            Pot p = e.getValue(); StringBuilder b = new StringBuilder("P ").append(e.getKey());
            for (int i : p.in) b.append(' ').append(i);
            b.append(' ').append(p.time).append(' ').append(p.result).append(' ').append(p.servings);
            lines.add(b.toString());
        }
        for (Map.Entry<String, Served> e : new TreeMap<>(SERVED).entrySet()) lines.add("D " + e.getKey() + " " + e.getValue().item);
        MarshintineCozy.writeLines(lines);   /* v0.1.188 */
        try { MarshintineRegionStorage.writeAtomic(file, lines); } catch (Exception ex) { System.err.println("[LARDER] " + ex); }
    }

    // ---- models --------------------------------------------------------------------------------------------------------------
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return new float[]{x0, y0, z0, x1, y1, z1, tile, c[0] * k, c[1] * k, c[2] * k, 0}; }
    static float[] pw(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return new float[]{x0, y0, z0, x1, y1, z1, tile, c[0] * k, c[1] * k, c[2] * k, 1}; }
    /** A rounded slab: a square with its corners stepped off twice (three boxes, each a hair lower than the last so tops don't fight). */
    static void oct(List<float[]> l, float x0, float y0, float z0, float x1, float y1, float z1, float ch, int tile, float[] c, float k) {
        float r = Math.min(ch, 0.2f * Math.min(x1 - x0, z1 - z0)), q = r * 0.4f;
        l.add(p(x0 + r, y0, z0, x1 - r, y1, z1, tile, c, k));
        l.add(p(x0, y0, z0 + r, x1, y1 - 0.02f, z1 - r, tile, c, k * 0.97f));
        l.add(p(x0 + q, y0, z0 + q, x1 - q, y1 - 0.01f, z1 - q, tile, c, k * 0.985f));
    }
    /** A rounded wall ring of thickness th (a bowl's sides, a pot's rim, a plate's band). */
    static void ring(List<float[]> l, float x0, float y0, float z0, float x1, float y1, float z1, float ch, float th, int tile, float[] c, float k) {
        float r = Math.min(ch, 0.2f * Math.min(x1 - x0, z1 - z0)), q = r * 0.4f;
        l.add(p(x0 + r, y0, z0, x1 - r, y1, z0 + th, tile, c, k)); l.add(p(x0 + r, y0, z1 - th, x1 - r, y1, z1, tile, c, k));
        l.add(p(x0, y0, z0 + r, x0 + th, y1, z1 - r, tile, c, k)); l.add(p(x1 - th, y0, z0 + r, x1, y1, z1 - r, tile, c, k));
        float e = r + th * 0.6f;   // the rounded corners
        l.add(p(x0 + q, y0, z0 + q, x0 + e, y1, z0 + e, tile, c, k * 0.98f)); l.add(p(x1 - e, y0, z0 + q, x1 - q, y1, z0 + e, tile, c, k * 0.98f));
        l.add(p(x0 + q, y0, z1 - e, x0 + e, y1, z1 - q, tile, c, k * 0.98f)); l.add(p(x1 - e, y0, z1 - e, x1 - q, y1, z1 - q, tile, c, k * 0.98f));
    }
    static float[] rgbOf(int rgb) { return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f}; }
    static final float[] WHITE = {1, 1, 1};

    /** The colour of a dish (or ingredient) in a pot or on a plate. */
    public static int colourOf(int id) {
        return switch (id) {
            case KAIL_BROTH -> 0x7A9A4E; case COCK_A_LEEKIE -> 0xD8C890; case NEEP_BREE -> 0xE0A050; case TATTIE_SOUP -> 0xDCCCA0; case KAIL_BROSE -> 0x9AAA6A; case SKIRLIE -> 0xB89A62; case SCOTCH_BROTH -> 0xC8A878; case CULLEN_SKINK -> 0xEAE0C4; case STOVIES -> 0xB8925A;
            case GLOWBELL_BROTH -> 0x8EE6D6; case CRANACHAN -> 0xF2E6DA; case HAGGIS -> 0x6A3A2A; case OATCAKES -> 0xD2B47A; case GLOWBELL_TART -> 0xA8F0E0;
            case PORRIDGE -> 0xE2D4B0; case STEW -> 0xB04A4A; case CLAPSHOT -> 0xE8B060; case BERRY_PIE -> 0xA03A5A; case BREAD -> 0xC8904E;
            case MarshintinePumpkins.PUMPKIN_PIE -> 0xD8862E; case 47, 188, 189, 191, 220 -> 0x8A4A2A;
            case KAIL -> 0x3E6A4E; case LEEK -> 0x8AB27A; case GLOWBELL -> 0xAEEFE0; case OATS -> 0xD8C68A; case TATTIE -> 0xC8A870; case NEEP -> 0xD8A040;
            case RAW_POULTRY -> 0xE8B8A0; case RAW_MUTTON, RAW_BEEF -> 0xB84A40; case WHEAT -> 0xD8B860;
            default -> 0xA88A5A;
        };
    }

    /** The pot (three legs, a round iron belly, a bail handle) and what simmers in it. */
    public static List<float[]> potParts(String key) {
        List<float[]> l = new ArrayList<>();
        int T = MarshintineBottles.T_IRON;
        float[] iron = {0.42f, 0.42f, 0.44f};
        l.add(p(3.0f, 0, 3.6f, 4.4f, 2.2f, 5.0f, T, iron, 0.9f)); l.add(p(11.6f, 0, 3.6f, 13.0f, 2.2f, 5.0f, T, iron, 0.9f)); l.add(p(7.3f, 0, 11.8f, 8.7f, 2.2f, 13.2f, T, iron, 0.9f));   // the legs
        oct(l, 4.6f, 1.6f, 4.6f, 11.4f, 2.6f, 11.4f, 2.0f, T, iron, 0.85f);     // the round bottom
        oct(l, 3.3f, 2.6f, 3.3f, 12.7f, 4.0f, 12.7f, 2.8f, T, iron, 0.95f);
        oct(l, 2.6f, 4.0f, 2.6f, 13.4f, 8.6f, 13.4f, 3.2f, T, iron, 1.0f);      // the belly
        oct(l, 3.0f, 8.6f, 3.0f, 13.0f, 10.0f, 13.0f, 3.0f, T, iron, 0.96f);
        oct(l, 3.6f, 10.0f, 3.6f, 12.4f, 10.8f, 12.4f, 2.6f, T, iron, 0.9f);     // the shoulder
        ring(l, 3.4f, 10.8f, 3.4f, 12.6f, 12.4f, 12.6f, 2.6f, 0.9f, T, iron, 1.02f);   // the neck, open so you can see in
        ring(l, 3.0f, 12.4f, 3.0f, 13.0f, 12.9f, 13.0f, 2.8f, 1.1f, T, iron, 1.1f);    // the lip
        // the lugs and the bail, arched over the top
        l.add(p(1.9f, 10.6f, 7.2f, 3.2f, 12.0f, 8.8f, T, iron, 0.9f)); l.add(p(12.8f, 10.6f, 7.2f, 14.1f, 12.0f, 8.8f, T, iron, 0.9f));
        float[][] arc = {{2.2f, 12.0f, 2.8f, 14.6f}, {2.6f, 14.6f, 3.6f, 15.8f}, {3.4f, 15.6f, 5.2f, 16.5f}, {5.0f, 16.3f, 11.0f, 16.9f}, {10.8f, 15.6f, 12.6f, 16.5f}, {12.4f, 14.6f, 13.4f, 15.8f}, {13.2f, 12.0f, 13.8f, 14.6f}};
        for (float[] a : arc) l.add(p(a[0], a[1], 7.7f, a[2], a[3], 8.3f, T, iron, 0.8f));
        Pot pt = POTS.get(key);
        if (pt != null) {
            if (pt.servings > 0) {
                float[] c = rgbOf(colourOf(pt.result));
                float top = 9.6f + 0.5f * pt.servings;
                oct(l, 4.2f, 10.0f, 4.2f, 11.8f, top, 11.8f, 2.2f, T_STEW, c, 1f);
                if (pt.result == HAGGIS) l.add(pw(5.2f, top, 5.6f, 10.4f, top + 2.0f, 10.0f, T_HAGGIS, rgbOf(0x7A4430), 1f));   // the haggis, sitting in its stock
                else l.add(p(9.4f, top, 5.2f, 10.6f, top + 0.3f, 6.4f, T_STEW, c, 1.15f));   // a bit floating
            } else if (pt.count() > 0) {
                oct(l, 4.2f, 10.0f, 4.2f, 11.8f, 10.6f, 11.8f, 2.2f, T_STEW, rgbOf(0x9AA8A8), 1f);   // water
                int n = 0;
                for (int i : pt.in) if (i != 0) {   // the ingredients bobbing in it
                    float[] c = rgbOf(colourOf(i)); float bx = 4.8f + (n % 3) * 2.2f, bz = 5.0f + (n / 3) * 3.4f + (n % 2) * 0.8f;
                    l.add(pw(bx, 10.6f, bz, bx + 1.6f, 11.1f + (n % 2) * 0.2f, bz + 1.6f, i == OATS || i == WHEAT ? T_OATMEAL : T_STEW, c, 1f));
                    n++;
                }
            }
        }
        return l;
    }

    /** A plate or a table with a dish on it (a bowl, a pie, a haggis, oatcakes, a loaf or a roast). */
    public static List<float[]> plateParts(String key, int meta) {
        List<float[]> l = new ArrayList<>();
        int item = servedAt(key);
        boolean plate = (meta & REAL_PLATE) != 0 || item == 0 || !bowlFood(item);
        float base = 0;
        if (plate) {
            float[] cream = rgbOf(0xEEE6D2), blue = rgbOf(0x2E4C8A);
            l.add(p(4.0f, 0, 4.0f, 12.0f, 0.4f, 12.0f, T_PLATE, cream, 0.92f));        // the foot
            l.add(p(2.2f, 0.4f, 2.2f, 13.8f, 0.8f, 13.8f, T_PLATE, cream, 1f));        // the plate
            l.add(p(1.8f, 0.8f, 1.8f, 14.2f, 1.2f, 2.6f, T_PLATE, blue, 1f)); l.add(p(1.8f, 0.8f, 13.4f, 14.2f, 1.2f, 14.2f, T_PLATE, blue, 1f));   // its blue-banded rim
            l.add(p(1.8f, 0.8f, 2.6f, 2.6f, 1.2f, 13.4f, T_PLATE, blue, 1f)); l.add(p(13.4f, 0.8f, 2.6f, 14.2f, 1.2f, 13.4f, T_PLATE, blue, 1f));
            base = 0.8f;
        }
        if (item == 0) return l;
        float[] c = rgbOf(colourOf(item));
        if (bowlFood(item)) {
            float[] wood = rgbOf(0xB0844E);
            float y = base;
            l.add(p(6.0f, y, 6.0f, 10.0f, y + 0.6f, 10.0f, T_BOWL, wood, 0.85f));          // the foot ring
            l.add(p(4.6f, y + 0.6f, 4.6f, 11.4f, y + 1.8f, 11.4f, T_BOWL, wood, 0.95f));
            l.add(p(3.8f, y + 1.8f, 3.8f, 12.2f, y + 3.6f, 4.6f, T_BOWL, wood, 1f)); l.add(p(3.8f, y + 1.8f, 11.4f, 12.2f, y + 3.6f, 12.2f, T_BOWL, wood, 1f));   // the walls
            l.add(p(3.8f, y + 1.8f, 4.6f, 4.6f, y + 3.6f, 11.4f, T_BOWL, wood, 1f)); l.add(p(11.4f, y + 1.8f, 4.6f, 12.2f, y + 3.6f, 11.4f, T_BOWL, wood, 1f));
            l.add(p(4.6f, y + 1.8f, 4.6f, 11.4f, y + 3.1f, 11.4f, T_STEW, c, 1f));          // what's in it
            switch (item) {   // the bits on top
                case KAIL_BROTH -> { l.add(p(5.6f, y + 3.1f, 6.0f, 7.2f, y + 3.3f, 7.4f, T_STEW, rgbOf(0x3E6A4E), 1f)); l.add(p(8.8f, y + 3.1f, 8.4f, 10.2f, y + 3.3f, 9.8f, T_STEW, rgbOf(0xE8E4C8), 1f)); }
                case COCK_A_LEEKIE -> { l.add(p(5.4f, y + 3.1f, 5.4f, 7.0f, y + 3.4f, 7.0f, T_STEW, rgbOf(0xF0D8B8), 1f)); l.add(p(8.6f, y + 3.1f, 8.2f, 10.4f, y + 3.3f, 9.0f, T_STEW, rgbOf(0x6E9A4E), 1f)); l.add(p(6.0f, y + 3.1f, 9.4f, 6.8f, y + 3.3f, 10.2f, T_STEW, rgbOf(0x3A2A3A), 1f)); }   // chicken, leek and a prune
                case NEEP_BREE -> l.add(p(7.0f, y + 3.1f, 7.0f, 9.0f, y + 3.25f, 9.0f, T_STEW, rgbOf(0xF4ECD8), 1f));   // a swirl of cream
                case TATTIE_SOUP, KAIL_BROSE -> { l.add(p(5.6f, y + 3.1f, 6.0f, 7.0f, y + 3.3f, 7.4f, T_STEW, rgbOf(0x3E6A4E), 1f)); l.add(p(8.6f, y + 3.1f, 8.6f, 10.0f, y + 3.35f, 10.0f, T_STEW, rgbOf(item == KAIL_BROSE ? 0xE8DCC0 : 0xE8D8A8), 1f)); }
                case CULLEN_SKINK -> { l.add(p(5.6f, y + 3.1f, 5.6f, 7.4f, y + 3.4f, 7.0f, T_STEW, rgbOf(0xE8C890), 1f)); l.add(p(8.4f, y + 3.1f, 8.4f, 9.4f, y + 3.25f, 9.4f, T_STEW, rgbOf(0x4E8A3E), 1f)); }
                case STOVIES -> { l.add(p(5.2f, y + 3.1f, 5.2f, 7.4f, y + 3.6f, 7.4f, T_STEW, rgbOf(0xD8BC88), 1f)); l.add(p(8.0f, y + 3.1f, 8.4f, 10.0f, y + 3.5f, 10.4f, T_STEW, rgbOf(0x7A4430), 1f)); }
                case GLOWBELL_BROTH -> { l.add(p(5.8f, y + 3.1f, 6.2f, 7.0f, y + 3.4f, 7.4f, T_STEW, rgbOf(0xF8E7A0), 1.1f)); l.add(p(8.8f, y + 3.1f, 8.6f, 10.0f, y + 3.4f, 9.8f, T_STEW, rgbOf(0xF8E7A0), 1.1f)); }
                case CRANACHAN -> { l.add(p(5.4f, y + 3.1f, 5.4f, 6.6f, y + 3.6f, 6.6f, T_STEW, rgbOf(0xB0283A), 1f)); l.add(p(8.8f, y + 3.1f, 7.4f, 10.0f, y + 3.6f, 8.6f, T_STEW, rgbOf(0xB0283A), 1f)); l.add(p(6.6f, y + 3.1f, 9.2f, 8.4f, y + 3.3f, 10.2f, T_OATMEAL, rgbOf(0xD8B870), 1f)); }
                case SKIRLIE, PORRIDGE -> l.add(p(7.2f, y + 3.1f, 7.2f, 8.8f, y + 3.25f, 8.8f, T_OATMEAL, rgbOf(0xE8DCC0), 1.05f));
                default -> { }
            }
            return l;
        }
        float y = base;
        switch (item) {
            case HAGGIS -> {   // haggis, neeps and tatties
                float[] hc = rgbOf(0x7A4430);
                l.add(pw(4.4f, y, 5.4f, 10.6f, y + 1.2f, 10.2f, T_HAGGIS, hc, 0.9f));
                l.add(pw(3.8f, y + 1.2f, 4.8f, 11.2f, y + 3.4f, 10.8f, T_HAGGIS, hc, 1f));
                l.add(pw(4.6f, y + 3.4f, 5.6f, 10.4f, y + 4.4f, 10.0f, T_HAGGIS, hc, 1.05f));
                l.add(p(10.8f, y + 2.2f, 7.2f, 12.0f, y + 3.0f, 8.4f, T_STEW, rgbOf(0xE8D8B8), 1f));   // its tied end
                l.add(p(3.4f, y, 10.8f, 6.4f, y + 1.4f, 13.2f, T_STEW, rgbOf(colourOf(NEEP)), 1f));    // neeps
                l.add(p(9.2f, y, 10.8f, 12.4f, y + 1.4f, 13.2f, T_STEW, rgbOf(0xEEE0BC), 1f));        // tatties
            }
            case OATCAKES -> {   // three farls, one leaning on the others
                float[] oc = rgbOf(colourOf(OATCAKES));
                l.add(pw(3.6f, y, 3.8f, 9.0f, y + 0.8f, 9.2f, T_OATMEAL, oc, 1f));
                l.add(pw(7.2f, y, 6.4f, 12.6f, y + 0.8f, 11.8f, T_OATMEAL, oc, 0.96f));
                l.add(pw(4.8f, y + 0.8f, 7.0f, 10.2f, y + 1.6f, 12.4f, T_OATMEAL, oc, 1.04f));
            }
            case GLOWBELL_TART, BERRY_PIE, MarshintinePumpkins.PUMPKIN_PIE -> {   // a round tart: crust, filling, a crimped edge
                float[] crust = rgbOf(0xD8A860);
                l.add(pw(3.6f, y, 3.6f, 12.4f, y + 1.6f, 12.4f, T_CRUST, crust, 1f));
                l.add(pw(4.6f, y, 2.8f, 11.4f, y + 1.6f, 3.6f, T_CRUST, crust, 0.96f)); l.add(pw(4.6f, y, 12.4f, 11.4f, y + 1.6f, 13.2f, T_CRUST, crust, 0.96f));
                l.add(pw(2.8f, y, 4.6f, 3.6f, y + 1.6f, 11.4f, T_CRUST, crust, 0.96f)); l.add(pw(12.4f, y, 4.6f, 13.2f, y + 1.6f, 11.4f, T_CRUST, crust, 0.96f));
                l.add(p(4.4f, y + 1.6f, 4.4f, 11.6f, y + 1.9f, 11.6f, item == BERRY_PIE ? T_CRUST : T_STEW, item == BERRY_PIE ? crust : c, item == BERRY_PIE ? 1.06f : 1f));
                if (item == GLOWBELL_TART) for (int i = 0; i < 4; i++) { float bx = 5.2f + (i % 2) * 3.6f, bz = 5.2f + (i / 2) * 3.6f; l.add(p(bx, y + 1.9f, bz, bx + 1.4f, y + 2.3f, bz + 1.4f, T_STEW, rgbOf(0xF8E7A0), 1.1f)); }
                if (item == BERRY_PIE) { l.add(p(4.4f, y + 1.9f, 7.6f, 11.6f, y + 2.2f, 8.4f, T_CRUST, crust, 1.1f)); l.add(p(7.6f, y + 1.9f, 4.4f, 8.4f, y + 2.2f, 11.6f, T_CRUST, crust, 1.1f)); }   // the lattice
            }
            case BREAD -> {   // a round loaf, scored
                float[] bc = rgbOf(colourOf(BREAD));
                l.add(pw(4.2f, y, 4.8f, 11.8f, y + 2.0f, 11.2f, T_CRUST, bc, 1f));
                l.add(pw(5.0f, y + 2.0f, 5.6f, 11.0f, y + 3.4f, 10.4f, T_CRUST, bc, 1.05f));
                l.add(p(6.0f, y + 3.4f, 7.6f, 10.0f, y + 3.6f, 8.4f, T_CRUST, rgbOf(0xF0DCB0), 1f));
            }
            default -> {   // a roast
                l.add(pw(4.4f, y, 5.0f, 11.6f, y + 2.0f, 11.0f, T_HAGGIS, c, 1.1f));
                l.add(pw(5.2f, y + 2.0f, 5.8f, 10.8f, y + 3.2f, 10.2f, T_HAGGIS, c, 1.2f));
                l.add(p(11.2f, y + 1.0f, 7.4f, 13.4f, y + 1.8f, 8.6f, T_PLATE, rgbOf(0xF2EAD8), 1f));   // the bone
            }
        }
        return l;
    }
    /**
     * The crops are built in the world as little 3D plants (in sixteenths, standing on the soil at y = 0), not flat
     * pictures: straw and leaves have thickness, kail leaves curl outward in steps with frilled edges, leek blades fan
     * up from solid white shanks, oats hang their heads off branching stems and Glowbells hang lit bells off arching
     * stems. seed varies each block a little so a field doesn't look stamped.
     */
    public static List<float[]> cropModel(int crop, int seed) {
        List<float[]> l = new ArrayList<>();
        if (!isCrop(crop)) return l;
        int k = cropKind(crop), st = stage(crop);
        Random r = new Random(seed * 7919L + crop);
        float[][] spots = {{3.2f, 3.4f}, {8.2f, 2.8f}, {12.8f, 3.6f}, {3.0f, 8.4f}, {8.0f, 8.0f}, {13.0f, 8.6f}, {3.6f, 12.8f}, {8.4f, 13.2f}, {12.6f, 12.6f}};   // a 3 x 3 stand, so a crop fills its block
        switch (k) {
            case OAT -> {
                float h = new float[]{3.5f, 7f, 11f, 13.5f}[st];
                float[] green = rgbOf(0x6E9A48), straw = rgbOf(0xD2BC72), grain = rgbOf(st == 3 ? 0xE6D290 : 0x9AB866);
                float[] stem = st == 3 ? straw : green;
                for (float[] sp : spots) for (int i = 0; i < 2; i++) {
                    float x = sp[0] + (i - 0.5f) * 1.4f + (r.nextFloat() - 0.5f), z = sp[1] + (i == 1 ? 1.2f : -0.6f) + (r.nextFloat() - 0.5f), hh = h * (0.85f + 0.15f * r.nextFloat());
                    l.add(p(x - 0.25f, 0, z - 0.25f, x + 0.25f, hh, z + 0.25f, T_STRAW, stem, 0.95f + 0.1f * r.nextFloat()));   // the stem
                    if (st < 3) { boolean ax = r.nextBoolean(); float ly = hh * 0.35f, len = 1.5f + st;   // a blade leaf, bending out
                        l.add(ax ? p(x, ly, z - 0.2f, x + len, ly + 0.35f, z + 0.2f, T_LEAF, green, 1.05f) : p(x - 0.2f, ly, z, x + 0.2f, ly + 0.35f, z + len, T_LEAF, green, 1.05f));
                        l.add(ax ? p(x + len, ly - 0.8f, z - 0.18f, x + len + 0.9f, ly + 0.1f, z + 0.18f, T_LEAF, green, 0.95f) : p(x - 0.18f, ly - 0.8f, z + len, x + 0.18f, ly + 0.1f, z + len + 0.9f, T_LEAF, green, 0.95f)); }
                    if (st >= 2) for (int s = 0; s < 4; s++) {   // the loose head: short branches, a spikelet hanging off each end
                        float sy = hh - 0.4f - s * 1.1f, side = s % 2 == 0 ? 1 : -1, len = 0.8f + 0.25f * s;
                        boolean ax = (s + i) % 2 == 0;
                        float ex = x + (ax ? side * len : 0), ez = z + (ax ? 0 : side * len);
                        l.add(p(Math.min(x, ex) - 0.12f, sy, Math.min(z, ez) - 0.12f, Math.max(x, ex) + 0.12f, sy + 0.25f, Math.max(z, ez) + 0.12f, T_STRAW, stem, 0.9f));
                        l.add(p(ex - 0.35f, sy - 1.1f, ez - 0.3f, ex + 0.35f, sy, ez + 0.3f, T_STRAW, grain, 1f + 0.06f * s));
                    }
                }
            }
            case KAIL_K -> {   // one plant in the middle: a stalk, leaves curling out in steps, frilled at the edges, a tight heart
                float sz = new float[]{0.55f, 0.85f, 1.1f, 1.3f}[st];
                float[] dark = rgbOf(0x2E5640), mid = rgbOf(0x3E6A4E), light = rgbOf(0x5A8A62), stalk = rgbOf(0x8AA27A);
                float stalkH = st >= 2 ? 2.5f + 1.5f * st : 0.6f;
                l.add(p(7.2f, 0, 7.2f, 8.8f, stalkH, 8.8f, T_STRAW, stalk, 1f));
                int leaves = st == 0 ? 4 : 6 + st * 2;
                for (int i = 0; i < leaves; i++) {
                    double a = i * Math.PI * 2 / leaves + r.nextFloat() * 0.4;
                    float dx = (float) Math.cos(a), dz = (float) Math.sin(a), base = st == 0 ? 0.3f : stalkH * (0.35f + 0.6f * (i % 3) / 2f);
                    float[] c = i % 3 == 0 ? dark : i % 3 == 1 ? mid : light;
                    for (int seg = 0; seg < 4; seg++) {   // each step further out and a little higher, then drooping at the tip
                        float d = (1.2f + seg * 1.5f) * sz, w = (1.8f - 0.25f * Math.abs(seg - 1.5f)) * sz * 1.6f, yy = base + (seg < 3 ? seg * 0.9f : 1.6f) * sz * 1.4f;
                        float cx = 8 + dx * d, cz = 8 + dz * d;
                        l.add(p(cx - w * 0.5f, yy, cz - w * 0.5f, cx + w * 0.5f, yy + 0.55f * sz + 0.2f, cz + w * 0.5f, T_LEAF, c, 0.95f + 0.05f * seg));
                        if (seg >= 2) for (int f = -1; f <= 1; f += 2) {   // frills along its edge
                            float fx = cx + dz * f * w * 0.5f, fz = cz - dx * f * w * 0.5f;
                            l.add(p(fx - 0.4f * sz, yy + 0.3f, fz - 0.4f * sz, fx + 0.4f * sz, yy + 0.3f + 0.9f * sz, fz + 0.4f * sz, T_LEAF, c, 0.82f));
                        }
                    }
                }
                if (st == 3) {   // the heart, crinkled leaves tight round the top of the stalk
                    l.add(p(6.4f, stalkH, 6.4f, 9.6f, stalkH + 2.0f, 9.6f, T_LEAF, light, 1.05f));
                    l.add(p(6.9f, stalkH + 2.0f, 6.9f, 9.1f, stalkH + 3.0f, 9.1f, T_LEAF, mid, 1.1f));
                    l.add(p(5.9f, stalkH + 0.6f, 7.2f, 6.5f, stalkH + 2.2f, 8.8f, T_LEAF, dark, 0.9f)); l.add(p(9.5f, stalkH + 0.6f, 7.2f, 10.1f, stalkH + 2.2f, 8.8f, T_LEAF, dark, 0.9f));
                }
            }
            case LEEK_K -> {   // white shanks with blue-green blades fanning up in a flat V, the tips folding over
                float[] shank = rgbOf(0xEEF0DE), pale = rgbOf(0xB8D0A0), blade = rgbOf(0x4E7E5E), root = rgbOf(0xD8D8C0);
                float sh = 1.2f + 1.6f * st, w = 0.3f + 0.17f * st, top = new float[]{4f, 7f, 10f, 12.5f}[st];
                for (float[] sp : spots) {
                    float x = sp[0] + (r.nextFloat() - 0.5f) * 0.8f, z = sp[1] + (r.nextFloat() - 0.5f) * 0.8f;
                    boolean ax = r.nextBoolean();
                    if (st > 0) l.add(p(x - w * 1.15f, -0.2f, z - w * 1.15f, x + w * 1.15f, 0.25f, z + w * 1.15f, T_PLATE, root, 0.9f));
                    l.add(p(x - w, 0, z - w, x + w, sh, z + w, T_STRAW, shank, 1.05f));
                    l.add(p(x - w * 0.85f, sh, z - w * 0.85f, x + w * 0.85f, sh + 1.0f, z + w * 0.85f, T_STRAW, pale, 1f));
                    int blades = 2 + Math.min(2, st);
                    for (int b = 0; b < blades; b++) {
                        float side = b % 2 == 0 ? -1 : 1, spread = 0.35f + 0.25f * (b / 2), y0 = sh + 0.6f + 0.4f * b, len = top - y0;
                        int segs = 4;
                        for (int sg = 0; sg < segs; sg++) {
                            float yy = y0 + len * sg / segs, off = side * spread * (sg + 1) * (0.6f + 0.15f * st);
                            float bx = x + (ax ? off : 0), bz = z + (ax ? 0 : off), bw = 0.55f + 0.1f * st, th = 0.22f;
                            l.add(ax ? p(bx - th, yy, bz - bw, bx + th, yy + len / segs + 0.15f, bz + bw, T_LEAF, blade, 0.9f + 0.05f * sg) : p(bx - bw, yy, bz - th, bx + bw, yy + len / segs + 0.15f, bz + th, T_LEAF, blade, 0.9f + 0.05f * sg));
                        }
                        if (st >= 2) {   // the tip folds over and hangs
                            float off = side * spread * (segs + 1) * (0.6f + 0.15f * st), bx = x + (ax ? off : 0), bz = z + (ax ? 0 : off);
                            l.add(ax ? p(bx - 0.2f, top - 1.6f, bz - 0.45f, bx + 0.2f, top, bz + 0.45f, T_LEAF, blade, 0.78f) : p(bx - 0.45f, top - 1.6f, bz - 0.2f, bx + 0.45f, top, bz + 0.2f, T_LEAF, blade, 0.78f));
                        }
                    }
                }
            }
            default -> {   // Glowbells: slender stems arching over, bells hanging along them, lit when ripe
                float[] stem = rgbOf(0x3E5A3A), leaf = rgbOf(0x4E7A46), bud = rgbOf(0x7AA86E), bell = rgbOf(0xB8F4E6), mouth = rgbOf(0xFFF0A8);
                float h = new float[]{3f, 6.5f, 10f, 12f}[st];
                for (int i = 0; i < spots.length; i += (st == 3 ? 1 : 2)) {
                    float[] sp = spots[i];
                    float x = sp[0] + (r.nextFloat() - 0.5f), z = sp[1] + (r.nextFloat() - 0.5f), hh = h * (0.85f + 0.15f * r.nextFloat());
                    boolean ax = r.nextBoolean(); float dir = r.nextBoolean() ? 1 : -1;
                    l.add(p(x - 1.2f, 0, z - 0.3f, x + 1.2f, 0.4f, z + 0.3f, T_LEAF, leaf, 1f)); l.add(p(x - 0.3f, 0.1f, z - 1.0f, x + 0.3f, 0.5f, z + 1.0f, T_LEAF, leaf, 0.92f));   // the basal leaves
                    l.add(p(x - 0.2f, 0, z - 0.2f, x + 0.2f, hh, z + 0.2f, T_STRAW, stem, 1f));
                    if (st == 0) continue;
                    float arch = 1.0f + 0.6f * st;
                    for (int a = 1; a <= 3; a++) {   // the arch, stepping over
                        float o = dir * arch * a / 3f, yy = hh - (a == 3 ? 0.4f : 0);
                        float ax0 = x + (ax ? o : 0), az0 = z + (ax ? 0 : o);
                        l.add(p(ax0 - 0.2f, yy - 0.3f, az0 - 0.2f, ax0 + 0.2f, yy + 0.1f, az0 + 0.2f, T_STRAW, stem, 1f));
                    }
                    if (st == 1) continue;
                    int bells = st == 3 ? 3 : 2;
                    for (int b = 0; b < bells; b++) {
                        float o = dir * arch * (b + 1) / 3f, bx = x + (ax ? o : 0), bz = z + (ax ? 0 : o), by = hh - 0.3f - (b == 2 ? 0.4f : 0);
                        l.add(p(bx - 0.1f, by - 0.8f, bz - 0.1f, bx + 0.1f, by, bz + 0.1f, T_STRAW, stem, 1f));   // its little stalk
                        if (st == 2) { l.add(p(bx - 0.45f, by - 1.9f, bz - 0.45f, bx + 0.45f, by - 0.8f, bz + 0.45f, T_LEAF, bud, 1f)); continue; }
                        l.add(p(bx - 0.5f, by - 1.6f, bz - 0.5f, bx + 0.5f, by - 0.8f, bz + 0.5f, T_FLAME, bell, 1.1f));     // the bell, flaring
                        l.add(p(bx - 0.75f, by - 2.3f, bz - 0.75f, bx + 0.75f, by - 1.6f, bz + 0.75f, T_FLAME, bell, 1.15f));
                        l.add(p(bx - 0.95f, by - 2.6f, bz - 0.95f, bx + 0.95f, by - 2.3f, bz + 0.95f, T_FLAME, bell, 1.2f));
                        l.add(p(bx - 0.3f, by - 2.9f, bz - 0.3f, bx + 0.3f, by - 2.6f, bz + 0.3f, T_FLAME, mouth, 1.25f));   // its lit heart
                    }
                }
            }
        }
        return l;
    }

    public static List<float[]> parts(int flat, int meta, String key) { return MarshintineCozy.isModel(flat) ? MarshintineCozy.parts(flat, meta, key) : flat == POT ? potParts(key) : plateParts(key, meta); }

    // ---- pictures ------------------------------------------------------------------------------------------------------------
    /** A canvas for the plant sprites, with antialias-free lines and blobs in 0..1 coordinates (v down). */
    static void line(int[] t, int S, float x0, float y0, float x1, float y1, float wdt, int c) {
        int n = (int) (Math.hypot(x1 - x0, y1 - y0) * S * 2) + 1;
        for (int i = 0; i <= n; i++) { float k = i / (float) n; disc(t, S, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, wdt / 2, wdt / 2, c); }
    }
    static void disc(int[] t, int S, float cx, float cy, float rx, float ry, int c) {
        int x0 = Math.max(0, (int) ((cx - rx) * S) - 1), x1 = Math.min(S - 1, (int) ((cx + rx) * S) + 1), y0 = Math.max(0, (int) ((cy - ry) * S) - 1), y1 = Math.min(S - 1, (int) ((cy + ry) * S) + 1);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float u = (x + 0.5f) / S - cx, v = (y + 0.5f) / S - cy;
            if ((u * u) / Math.max(1e-6f, rx * rx) + (v * v) / Math.max(1e-6f, ry * ry) <= 1f) t[y * S + x] = c;
        }
    }
    /** A leaf from (x0, y0) to (x1, y1), widest a third of the way along. */
    static void leaf(int[] t, int S, float x0, float y0, float x1, float y1, float wdt, int c, int vein) {
        int n = (int) (Math.hypot(x1 - x0, y1 - y0) * S * 2) + 1;
        for (int i = 0; i <= n; i++) { float k = i / (float) n, wk = wdt * (float) Math.sin(Math.min(1f, k * 1.4f) * Math.PI * 0.5f) * (1f - k * 0.85f); disc(t, S, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, wk / 2 + 0.004f, wk / 2 + 0.004f, mul(c, 0.92f + 0.16f * k)); }
        if (vein != 0) line(t, S, x0, y0, x0 + (x1 - x0) * 0.85f, y0 + (y1 - y0) * 0.85f, 1.2f / S, vein);
    }

    /** A kail leaf: a broad blade along (x0, y0)-(x1, y1) whose edge is all frills, darker in the folds, with a pale rib. */
    static void curly(int[] t, int S, float x0, float y0, float x1, float y1, float wdt, int c, Random r) {
        line(t, S, x0, y0, x0 + (x1 - x0) * 0.3f, y0 + (y1 - y0) * 0.3f, 1.6f / S, 0xFF8AA87E);
        int n = (int) (Math.hypot(x1 - x0, y1 - y0) * S) + 2;
        for (int i = 0; i <= n; i++) {
            float k = 0.25f + 0.75f * i / n, rad = wdt * (float) Math.sin(Math.min(1f, k) * Math.PI) * 0.5f + 0.01f;
            float cx = x0 + (x1 - x0) * k, cy = y0 + (y1 - y0) * k;
            disc(t, S, cx, cy, rad, rad * 0.85f, c);
            for (int f = 0; f < 5; f++) { double a = r.nextDouble() * Math.PI * 2; float fr = rad * (0.3f + 0.2f * r.nextFloat());
                disc(t, S, cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad * 0.85f, fr, fr, f % 2 == 0 ? mul(c, 0.78f) : mul(c, 1.2f)); }   // the frills
        }
        line(t, S, x0 + (x1 - x0) * 0.3f, y0 + (y1 - y0) * 0.3f, x0 + (x1 - x0) * 0.9f, y0 + (y1 - y0) * 0.9f, 1.0f / S, 0xFF9AB89A);   // the rib
    }

    static int[] cropTile(int kind, int st, int S) {
        int[] t = new int[S * S];
        Random r = new Random(9100 + kind * 17 + st);
        float h = new float[]{0.28f, 0.52f, 0.78f, 0.94f}[st];
        switch (kind) {
            case OAT -> {
                int stem = st == 3 ? 0xFFC8B468 : 0xFF5E8A3A, grain = st == 3 ? 0xFFE6D290 : st == 2 ? 0xFF9AB866 : 0xFF6E9A48;
                int n = 3 + st * 2;
                for (int i = 0; i < n; i++) {
                    float bx = 0.18f + 0.64f * (i + 0.5f) / n + (r.nextFloat() - 0.5f) * 0.06f, lean = (r.nextFloat() - 0.5f) * 0.18f, top = 1f - h * (0.8f + 0.2f * r.nextFloat());
                    line(t, S, bx, 1f, bx + lean, top, 1.8f / S, stem);
                    if (st < 3) leaf(t, S, bx, 0.98f, bx + lean * 2 + (i % 2 == 0 ? 0.16f : -0.16f), 1f - h * 0.55f, 0.05f, mul(stem, 1.08f), 0);
                    if (st >= 2) for (int s = 0; s < 4; s++) {   // the loose drooping head: little spikelets hanging off short branches
                        float sy = top + s * 0.05f, side = s % 2 == 0 ? 1 : -1, ex = bx + lean + side * (0.05f + 0.02f * s);
                        line(t, S, bx + lean, sy, ex, sy + 0.04f, 1.1f / S, stem);
                        disc(t, S, ex, sy + 0.06f, 0.012f, 0.026f, grain); disc(t, S, ex - side * 0.02f, sy + 0.05f, 0.010f, 0.022f, mul(grain, 0.9f));
                    }
                }
            }
            case KAIL_K -> {   // curly kail: broad, deeply frilled blue-green leaves on a short stalk, in a loose rosette
                int dark = 0xFF2E5640, mid = 0xFF3E6A4E, light = 0xFF5A8A62;
                if (st >= 2) line(t, S, 0.5f, 1f, 0.5f, 1f - h * 0.5f, 3.4f / S, 0xFF7A946A);   // the stalk
                int n = 2 + st * 2;
                for (int i = 0; i < n; i++) {
                    float side = (i % 2 == 0 ? -1 : 1) * (0.5f + 0.5f * (i / 2) / Math.max(1f, n / 2f));
                    float by = 1f - h * (st >= 2 ? 0.08f + 0.42f * i / n : 0.05f), len = 0.16f + 0.07f * st;
                    float ex = Math.max(0.1f, Math.min(0.9f, 0.5f + side * len)), ey = Math.max(0.08f, by - len * (0.9f + 0.3f * r.nextFloat()));
                    curly(t, S, 0.5f, by, ex, ey, 0.07f + 0.035f * st, i % 3 == 0 ? dark : i % 3 == 1 ? mid : light, r);
                }
                if (st == 3) curly(t, S, 0.5f, 1f - h * 0.5f, 0.5f, 1f - h, 0.16f, light, r);   // the tight heart at the top
            }
            case LEEK_K -> {
                int shank = 0xFFE8ECD8, pale = 0xFFB8D0A0, blade = 0xFF4E7E5E;
                float sh = st == 0 ? 0.06f : 0.10f + 0.06f * st;   // the white shank, thicker as it grows
                float sw = 0.04f + 0.022f * st;
                for (int y = (int) ((1f - sh) * S); y < S; y++) for (int x = (int) ((0.5f - sw) * S); x <= (int) ((0.5f + sw) * S); x++)
                    if (x >= 0 && x < S) t[y * S + x] = lerp(shank, pale, 1f - (y - (1f - sh) * S) / (sh * S)) | 0xFF000000;
                if (st >= 1) for (int x = (int) ((0.5f - sw) * S); x <= (int) ((0.5f + sw) * S); x++) if (x >= 0 && x < S) t[(S - 1) * S + x] = 0xFFD8D8C0;   // its roots
                int n = 2 + st;
                for (int i = 0; i < n; i++) {   // flat blades fanning out in a V
                    float side = i % 2 == 0 ? -1 : 1, spread = 0.06f + 0.06f * (i / 2) + 0.03f * st;
                    float bx = 0.5f + side * sw * 0.4f, ex = 0.5f + side * spread * (1 + i * 0.3f), ey = 1f - h + 0.02f * i;
                    line(t, S, bx, 1f - sh, ex, ey, (2.6f + st * 0.6f) / S, mul(blade, 0.92f + 0.05f * i));
                    float kx = ex + side * 0.05f, ky = ey + 0.06f;   // a tip that folds over
                    if (st >= 2) line(t, S, ex, ey, kx, ky, 2.0f / S, mul(blade, 0.8f));
                }
            }
            default -> {
                int stem = 0xFF3E5A3A, bud = 0xFF7AA86E, bell = 0xFFAEEFE0, inner = 0xFFF8E7A0;
                int n = st == 0 ? 2 : 3;
                for (int i = 0; i < n; i++) {
                    float bx = 0.3f + 0.2f * i + (r.nextFloat() - 0.5f) * 0.05f, top = 1f - h * (0.85f + 0.15f * r.nextFloat()), arch = (i - 1) * 0.12f;
                    line(t, S, bx, 1f, bx, top + 0.06f, 1.4f / S, stem);
                    if (st == 0) { leaf(t, S, bx, 0.98f, bx + (i == 0 ? -0.1f : 0.1f), 1f - h, 0.06f, 0xFF5E8A4E, 0); continue; }
                    line(t, S, bx, top + 0.06f, bx + arch, top, 1.2f / S, stem);   // the stem arches over
                    leaf(t, S, bx, 0.97f, bx + (i % 2 == 0 ? -0.14f : 0.14f), 0.97f - h * 0.35f, 0.07f, 0xFF4E7A46, 0);
                    if (st == 1) continue;
                    for (int b = 0; b < (st == 3 ? 3 : 2); b++) {   // bells hanging along the arch
                        float hx = bx + arch * (0.4f + 0.3f * b), hy = top + 0.04f + b * 0.07f;
                        line(t, S, hx, hy - 0.03f, hx, hy, 1.0f / S, stem);
                        if (st == 2) disc(t, S, hx, hy + 0.025f, 0.018f, 0.03f, bud);
                        else {
                            for (int yy = 0; yy < 5; yy++) disc(t, S, hx, hy + 0.012f * yy, 0.016f + 0.008f * yy, 0.01f, mul(bell, 0.9f + 0.05f * yy));   // the flared bell
                            disc(t, S, hx, hy + 0.062f, 0.018f, 0.008f, inner);   // its lit mouth
                        }
                    }
                }
            }
        }
        return t;
    }

    /**
     * Gives a flat drawing depth: light from the top left, a soft fall-off toward the bottom, the edges turned under
     * (darker where a leaf or a crust meets the air) and a glint along edges that face the light.
     */
    static int[] shade(int[] t, int S, float fall) {
        int[] o = t.clone();
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int c = t[y * S + x]; if ((c >>> 24) == 0) continue;
            boolean up = y == 0 || (t[(y - 1) * S + x] >>> 24) == 0, left = x == 0 || (t[y * S + x - 1] >>> 24) == 0;
            boolean dn = y == S - 1 || (t[(y + 1) * S + x] >>> 24) == 0, right = x == S - 1 || (t[y * S + x + 1] >>> 24) == 0;
            float k = 1.08f - fall * (y / (float) S);
            if (dn || right) k *= 0.74f;                 // the turned-under edge, away from the light
            else if (up || left) k *= 1.16f;             // a glint where it faces the light
            else {                                       // a little curvature: darker two pixels in from a far edge
                boolean dn2 = y >= S - 2 || (t[(y + 2) * S + x] >>> 24) == 0, r2 = x >= S - 2 || (t[y * S + x + 2] >>> 24) == 0;
                if (dn2 || r2) k *= 0.88f;
            }
            o[y * S + x] = mul(c, k);
        }
        return o;
    }

    /**
     * The campfire's flames, the classic way: a 16 x 20 grid of heat that rises and cools a step at a time, fed with
     * random heat along the bottom, and coloured from dull red through orange to yellow-white as it gets hotter
     * (anything too cool is left clear). FIRE_FRAMES frames of it play round and round on the campfire's crossed
     * planes, drawn chunky like the rest of the world.
     */
    public static final int FIRE_FRAMES = 32;
    static int[][] fireGrid;
    static synchronized int[][] fireGrids() {
        if (fireGrid != null) return fireGrid;
        int W = 16, H = 20;
        float[] cur = new float[W * H], nxt = new float[W * H];
        Random r = new Random(9407);
        int[][] frames = new int[FIRE_FRAMES][];
        for (int step = 0; step < 40 + FIRE_FRAMES; step++) {
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int n = 18; float f = cur[x + ((y + 1) % H) * W] * n;
                for (int i = x - 1; i <= x + 1; i++) for (int j = y; j <= y + 1; j++) if (i >= 0 && j >= 0 && i < W && j < H) { f += cur[i + j * W]; n++; }
                nxt[x + y * W] = f / (n * 1.06f);
                if (y >= H - 1) nxt[x + y * W] = (float) (r.nextDouble() * r.nextDouble() * r.nextDouble() * 4 + r.nextDouble() * 0.1 + 0.2);
            }
            float[] t = cur; cur = nxt; nxt = t;
            if (step >= 40) {
                int[] px = new int[16 * 16];
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    float f = Math.min(1f, cur[x + (y + 4) * W] * 1.8f);   // the bottom 16 rows, where the flames are
                    // the flames gather toward the middle and thin at the sides, the way a campfire's do
                    f *= 1f - 0.8f * (float) Math.pow(Math.abs(x - 7.5f) / 8f, 1.8f);
                    if (f < 0.5f) continue;
                    int rr = (int) (f * 155 + 100), gg = (int) (f * f * 255), bb = (int) (Math.pow(f, 10) * 255);
                    px[y * 16 + x] = 0xFF000000 | (Math.min(255, rr) << 16) | (Math.min(255, gg) << 8) | Math.min(255, bb);
                }
                frames[step - 40] = px;
            }
        }
        return fireGrid = frames;
    }
    /** One frame of the flames at S pixels (each of the sixteen grid cells drawn as a block of pixels). */
    public static int[] fireFrame(int frame, int S) {
        int[] g = fireGrids()[Math.floorMod(frame, FIRE_FRAMES)], t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) t[y * S + x] = g[(y * 16 / S) * 16 + x * 16 / S];
        return t;
    }
    static int[] fire(int S) { return fireFrame(0, S); }

    static int fireShown = -1;
    static java.nio.ByteBuffer fireBuf;
    /** Plays the flames: copies the frame for this moment over the campfire's tile in the terrain texture (call while drawing). */
    public static void animateFire(int terrainTex, int sheetW, double time) {
        if (terrainTex == 0 || sheetW <= 0) return;
        int frame = (int) Math.floor(time * 14) % FIRE_FRAMES;
        if (frame == fireShown) return;
        fireShown = frame;
        int cell = sheetW / 16;
        int[] px = fireFrame(frame, cell), at = MarshintineAtlasExt.tile(T_FIRE);
        if (fireBuf == null || fireBuf.capacity() < cell * cell * 4) fireBuf = org.lwjgl.BufferUtils.createByteBuffer(cell * cell * 4);
        fireBuf.clear();
        for (int v : px) fireBuf.put((byte) (v >> 16)).put((byte) (v >> 8)).put((byte) v).put((byte) (v >>> 24));
        fireBuf.flip();
        org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, terrainTex);
        org.lwjgl.opengl.GL11.glTexSubImage2D(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0, at[0] * cell, at[1] * cell, cell, cell, org.lwjgl.opengl.GL11.GL_RGBA, org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE, fireBuf);
    }

    public static int[] face(int tile, int S) {
        if (tile == T_FIRE) return fire(S);
        if (tile >= T_CROP0 && tile < T_CROP0 + CROPS * STAGES) return shade(cropTile((tile - T_CROP0) / STAGES, (tile - T_CROP0) % STAGES, S), S, 0.3f);
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_STEW -> { float m = fbm(u, v, 6, 6, 9201, 3); int c = mul(0xFFFFFFFF, 0.78f + m * 0.22f); if (rnd(x / 2, y / 2, 9203) > 0.93f) c = mul(c, 1.12f); if (rnd(x, y, 9205) > 0.97f) c = mul(c, 0.8f); yield c; }   // broth: tinted per dish
                case T_BOWL -> { float ring = (float) Math.sin((Math.hypot(u - 0.5f, v - 1.4f) * 40 + fbm(u, v, 3, 3, 9207, 2) * 3) * Math.PI); yield lerp(0xFFC8C8C8, 0xFFFFFFFF, 0.5f + ring * 0.2f + (rnd(x, y, 9209) - 0.5f) * 0.1f); }   // turned wood
                case T_CRUST -> { float m = fbm(u, v, 5, 5, 9211, 3); int c = lerp(0xFFB87A3A, 0xFFE8C07A, m); if (rnd(x / 2, y / 2, 9213) > 0.9f) c = mul(c, 0.86f); yield c; }
                case T_OATMEAL -> { int c = mul(0xFFFFFFFF, 0.82f + fbm(u, v, 9, 9, 9215, 2) * 0.16f); if (rnd(x, y, 9217) > 0.86f) c = mul(c, 0.84f); if (rnd(x, y, 9219) > 0.95f) c = mul(c, 1.1f); yield c; }
                case T_LEAF -> { float m = fbm(u, v, 5, 5, 9231, 3); int c = mul(0xFFFFFFFF, 0.8f + m * 0.24f); float vein = Math.abs((float) Math.sin((u + v * 0.4f) * 9 * Math.PI)); if (vein < 0.08f) c = mul(c, 1.18f); if (Math.abs(u - 0.5f) < 0.03f) c = mul(c, 1.22f); if (rnd(x, y, 9233) > 0.9f) c = mul(c, 0.86f); yield c; }   // veined leaf, tinted per plant
                case T_STRAW -> { float st = (float) Math.sin((u * 10 + fbm(u, v, 2, 6, 9235, 2)) * Math.PI); int c = mul(0xFFFFFFFF, 0.84f + st * 0.1f + (rnd(x, y, 9237) - 0.5f) * 0.08f); if (((y + x / 8) % 16) == 0) c = mul(c, 0.8f); yield c; }   // a stem: fine ribs and nodes
                case T_FLAME -> { float m = fbm(u, v, 4, 4, 9239, 3); yield mul(0xFFFFFFFF, 0.9f + m * 0.12f); }   // smooth light, tinted
                case T_PLATE -> { int c = mul(0xFFFFFFFF, 0.94f + fbm(u, v, 4, 4, 9221, 2) * 0.06f); if (rnd(x, y, 9223) > 0.985f) c = mul(c, 0.7f); yield c; }   // glaze with the odd speck
                default -> { float m = fbm(u, v, 6, 6, 9225, 4); int c = mul(0xFFFFFFFF, 0.72f + m * 0.3f); if (Math.abs(vnoise(u, v, 4, 4, 9227) - 0.5f) < 0.03f) c = mul(c, 0.8f); if (rnd(x, y, 9229) > 0.96f) c = mul(c, 1.2f); yield c; }   // haggis and roast: speckled and glossy
            };
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
        MarshintineCozy.paintTerrain(sheet, w, cell);   /* v0.1.188 */
    }
    /** The picture a crop is drawn with in the world. */
    public static int tileOf(int crop) { return T_CROP0 + cropKind(crop) * STAGES + stage(crop); }

    public static int[] iconAt(int id, int S) {
        if (isCrop(id)) { int[] t = fit(face(tileOf(id), S), S); outline(t, S); return t; }   // the plant, drawn as big as the icon allows
        int[] t = new int[S * S];
        switch (id) {
            case OATS -> {   // an oat spray, corner to corner
                line(t, S, 0.2f, 0.9f, 0.72f, 0.18f, 2.2f / S, 0xFFC8B468);
                for (int s = 0; s < 6; s++) { float k = 0.25f + s * 0.11f, x = 0.2f + 0.52f * k, y = 0.9f - 0.72f * k; float side = s % 2 == 0 ? 1 : -1;
                    disc(t, S, x + side * 0.08f, y + 0.02f, 0.035f, 0.06f, s % 2 == 0 ? 0xFFE6D290 : 0xFFD2BC78); line(t, S, x, y, x + side * 0.07f, y, 1.4f / S, 0xFFB8A458); }
            }
            case KAIL_SEEDS -> { Random r = new Random(9301); for (int i = 0; i < 9; i++) disc(t, S, 0.25f + r.nextFloat() * 0.5f, 0.3f + r.nextFloat() * 0.45f, 0.045f, 0.045f, i % 3 == 0 ? 0xFF3A2A22 : 0xFF5A3E2E); }
            case KAIL -> { leaf(t, S, 0.3f, 0.88f, 0.76f, 0.14f, 0.42f, 0xFF3A6448, 0xFF9AB89A); for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) if ((t[y * S + x] >>> 24) != 0 && rnd(x, y, 9303) > 0.8f) t[y * S + x] = mul(t[y * S + x], 0.8f); }
            case LEEK -> {
                line(t, S, 0.24f, 0.84f, 0.48f, 0.58f, 0.13f, 0xFFE8ECD8); disc(t, S, 0.2f, 0.88f, 0.07f, 0.05f, 0xFFD8D8C0);
                line(t, S, 0.48f, 0.58f, 0.82f, 0.16f, 0.10f, 0xFF4E7E5E); line(t, S, 0.48f, 0.58f, 0.66f, 0.12f, 0.07f, 0xFF5E8E66); line(t, S, 0.45f, 0.6f, 0.52f, 0.5f, 0.12f, 0xFFB8D0A0);
            }
            case GLOWBELL_BULB -> { disc(t, S, 0.5f, 0.6f, 0.2f, 0.18f, 0xFFD8D0B0); disc(t, S, 0.5f, 0.42f, 0.09f, 0.12f, 0xFFC8C0A0); line(t, S, 0.5f, 0.36f, 0.5f, 0.16f, 2.4f / S, 0xFF7AA86E);
                for (int i = 0; i < 4; i++) line(t, S, 0.42f + i * 0.05f, 0.76f, 0.36f + i * 0.09f, 0.9f, 1.2f / S, 0xFFB8AE8A); disc(t, S, 0.43f, 0.55f, 0.05f, 0.05f, 0xFFF0EAD0); }
            case GLOWBELL -> {   // one picked sprig: a curved stem and three lit bells
                line(t, S, 0.22f, 0.92f, 0.42f, 0.3f, 2.4f / S, 0xFF3E5A3A); line(t, S, 0.42f, 0.3f, 0.7f, 0.18f, 2.0f / S, 0xFF3E5A3A);
                leaf(t, S, 0.3f, 0.7f, 0.12f, 0.5f, 0.12f, 0xFF4E7A46, 0);
                float[][] b = {{0.5f, 0.27f}, {0.63f, 0.22f}, {0.75f, 0.2f}};
                for (float[] q : b) { line(t, S, q[0], q[1], q[0], q[1] + 0.07f, 1.4f / S, 0xFF3E5A3A);
                    for (int yy = 0; yy < 6; yy++) disc(t, S, q[0], q[1] + 0.09f + 0.025f * yy, 0.03f + 0.014f * yy, 0.02f, mul(0xFFAEEFE0, 0.88f + 0.05f * yy));
                    disc(t, S, q[0], q[1] + 0.24f, 0.04f, 0.015f, 0xFFF8E7A0); }
            }
            case POT -> { float[][] rows = {{0.80f, 0.28f}, {0.74f, 0.36f}, {0.62f, 0.40f}, {0.48f, 0.40f}, {0.38f, 0.34f}, {0.33f, 0.36f}};
                for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
                    if (v > 0.3f && v < 0.84f) { float hw = 0.40f - 0.5f * (float) Math.pow(Math.abs(v - 0.56f), 1.6f) * 2f; if (Math.abs(u - 0.5f) < hw) t[y * S + x] = mul(0xFF6A6A70, 0.7f + 0.5f * (0.5f - (u - 0.5f)) + fbm(u, v, 6, 6, 9305, 2) * 0.2f); }
                    if (v > 0.84f && v < 0.94f && (Math.abs(u - 0.3f) < 0.04f || Math.abs(u - 0.7f) < 0.04f)) t[y * S + x] = 0xFF4A4A50;
                    float d = (float) Math.hypot(u - 0.5f, (v - 0.32f) * 1.4f); if (Math.abs(d - 0.36f) < 0.025f && v < 0.32f) t[y * S + x] = 0xFF5A5A60; }   // the bail
                disc(t, S, 0.5f, 0.32f, 0.33f, 0.05f, 0xFF7A8A5E); }
            case PLATE -> { disc(t, S, 0.5f, 0.55f, 0.44f, 0.28f, 0xFF2E4C8A); disc(t, S, 0.5f, 0.55f, 0.39f, 0.24f, 0xFFEEE6D2); disc(t, S, 0.5f, 0.56f, 0.26f, 0.15f, 0xFFE2DAC6); }
            default -> {
                if (inBowl(id)) {   // a wooden bowl from a little above, full
                    disc(t, S, 0.5f, 0.6f, 0.42f, 0.3f, 0xFF8A6438);
                    for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S, v = (y + 0.5f) / S; if (v > 0.6f && v < 0.86f && Math.abs(u - 0.5f) < 0.42f * (float) Math.sqrt(Math.max(0, 1 - Math.pow((v - 0.6f) / 0.26f, 2)))) t[y * S + x] = mul(0xFFB0844E, 0.8f + 0.3f * (0.5f - Math.abs(u - 0.5f))); }
                    disc(t, S, 0.5f, 0.6f, 0.36f, 0.23f, 0xFF000000 | colourOf(id));
                    int bits = id == NEEP_BREE ? 0xFFF4ECD8 : id == KAIL_BROSE || id == TATTIE_SOUP ? 0xFF3E6A4E : id == GLOWBELL_BROTH ? 0xFFF8E7A0 : id == KAIL_BROTH ? 0xFF3E6A4E : id == COCK_A_LEEKIE ? 0xFF6E9A4E : id == CULLEN_SKINK ? 0xFF4E8A3E : 0xFF7A4430;
                    disc(t, S, 0.4f, 0.56f, 0.06f, 0.04f, bits); disc(t, S, 0.6f, 0.64f, 0.05f, 0.035f, bits); disc(t, S, 0.56f, 0.52f, 0.04f, 0.03f, mul(0xFF000000 | colourOf(id), 1.15f));
                } else if (id == HAGGIS) { disc(t, S, 0.48f, 0.55f, 0.36f, 0.27f, 0xFF6A3A2A); disc(t, S, 0.42f, 0.48f, 0.18f, 0.1f, 0xFF8A4E36); line(t, S, 0.82f, 0.5f, 0.9f, 0.4f, 0.05f, 0xFFE8D8B8);
                    for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) if ((t[y * S + x] >>> 24) != 0 && rnd(x, y, 9307) > 0.9f) t[y * S + x] = mul(t[y * S + x], 1.25f); }
                else if (id == OATCAKES) { for (int i = 0; i < 3; i++) { float cx = 0.36f + i * 0.14f, cy = 0.68f - i * 0.14f;
                    for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) { float u = (x + 0.5f) / S - cx, v = (y + 0.5f) / S - cy; if (u > -0.2f && v < 0.12f && v > -0.2f && u + (-v) < 0.12f) t[y * S + x] = mul(0xFFD2B47A, 0.86f + 0.1f * i + (rnd(x, y, 9309) > 0.85f ? -0.15f : 0)); } } }
                else { disc(t, S, 0.5f, 0.6f, 0.42f, 0.24f, 0xFFD8A860); disc(t, S, 0.5f, 0.56f, 0.34f, 0.18f, 0xFFA8F0E0); for (int i = 0; i < 4; i++) disc(t, S, 0.36f + i * 0.09f, 0.55f + (i % 2) * 0.04f, 0.03f, 0.02f, 0xFFF8E7A0); }   // the tart
            }
        }
        t = shade(t, S, 0.2f);
        outline(t, S);
        return t;
    }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
    /** Scales what is drawn in a picture up to fill it (standing on the bottom, centred), for small plants in icons. */
    static int[] fit(int[] t, int S) {
        int x0 = S, y0 = S, x1 = -1, y1 = -1;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) if ((t[y * S + x] >>> 24) != 0) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
        if (x1 < 0) return t;
        float k = Math.min(0.9f * S / (x1 - x0 + 1), 0.9f * S / (y1 - y0 + 1));
        if (k <= 1.05f) return t;
        int[] o = new int[S * S];
        float cx = (x0 + x1 + 1) / 2f;
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int sx = (int) Math.floor(cx + (x + 0.5f - S / 2f) / k), sy = (int) Math.floor(y1 + 1 - (S * 0.95f - y - 0.5f) / k);
            if (sx >= 0 && sx < S && sy >= 0 && sy < S) o[y * S + x] = t[sy * S + sx];
        }
        return o;
    }
}
