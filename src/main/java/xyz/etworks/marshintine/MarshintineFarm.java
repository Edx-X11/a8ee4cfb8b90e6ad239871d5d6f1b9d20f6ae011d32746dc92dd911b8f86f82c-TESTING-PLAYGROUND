package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.71 "The Farm": real farmland and real crops, written from scratch.
 *
 * <h2>How it plays (the classic rules)</h2>
 * <ul>
 *   <li>A hoe (or a shovel) tills grass, dirt or moss with open air above into <b>farmland</b>.</li>
 *   <li>Farmland within four blocks of water (level with it or one below) is <b>wet</b> and darker; rain wets farmland
 *       open to the sky. Dry farmland with nothing growing goes back to dirt after a while. A block set on top turns
 *       it back to dirt. Landing on it from a height <b>tramples</b> it.</li>
 *   <li>Seeds (and neeps and tatties themselves) are planted on farmland. Crops have eight ages and grow on their own in
 *       daylight or by a light (a torch, lantern, jack o'lantern or NeroStone), faster on wet farmland. A crop pops off
 *       when its farmland goes. Breaking a crop gives its harvest when ripe, or its seed back when not.</li>
 *   <li><b>Bone Meal</b> (a bone makes three) pushes a crop on two to five ages, and sprinkles flowers and ferns on
 *       grass.</li>
 *   <li><b>Pumpkin stems</b> grow, then put a pumpkin on the ground beside them, and another once it's picked.</li>
 * </ul>
 *
 * <h2>Our own touches</h2>
 * <ul>
 *   <li><b>Compost</b> (any four leaves, saplings, ferns or flowers) makes farmland <b>rich</b>: it grows half as fast
 *       again and every ripe harvest gives one more. Rich soil stays rich, wet or dry.</li>
 *   <li><b>The seasons</b> matter: barley, tatties and pumpkins love spring and summer and all but stop in winter;
 *       neeps are hardy, and after a frost (harvested in winter) they're <b>frost-sweet</b> and give one more.</li>
 *   <li><b>Hand-picking</b>: right-click a ripe crop to pick it and leave the plant to grow again (you get one seed fewer
 *       than breaking it would).</li>
 *   <li><b>Light feet</b>: sneaking across farmland never tramples it.</li>
 *   <li>Rain speeds everything up, and NeroStone counts as the sun.</li>
 *   <li>Highland food: baked tatties, <b>clapshot</b> (neeps and tatties) and pumpkin pie.</li>
 * </ul>
 *
 * <h2>Storage</h2>
 * Farmland is Dirt (2) with states 40..43 (bit 0 wet, bit 1 rich). A crop is the flower host (9) with state
 * 64 + kind * 8 + age. Everything lives in the blocks themselves, so a farm saves and loads with the world; the index of
 * farm positions this class keeps (and saves in world.dat) only says where to look each tick.
 */
public final class MarshintineFarm {
    private MarshintineFarm() {}

    public static final int DIRT = 2, GRASS = 1, MOSS = 94, FLOWER_HOST = MarshintineStates114.FLOWER_HOST;
    public static final int FARM = 40, WET = 1, RICH = 2;   // 40 dry, 41 wet, 42 rich dry, 43 rich wet
    public static final int CROP_BASE = 64, KINDS = 7, AGES = 8, RIPE = 7;   /* v0.1.109: kinds 4..6 are the Sky crops (metas 96..119) */
    public static final int BARLEY = 0, NEEPS = 1, TATTIES = 2, PUMPKIN_STEM = 3, BLOOM = 4, SKYCARROT = 5, MELON_STEM = 6;
    public static final String[] KIND_NAMES = {"BARLEY", "NEEPS", "TATTIES", "PUMPKIN", "BLOOMGRAIN", "SKY CARROTS", "MELON"};
    /** v0.1.109: whether a kind is a Sky crop (grows fully only in the Sky). */
    public static boolean skyCrop(int kind) { return kind >= BLOOM; }
    /** A Sky crop grows at this share of its pace below the clouds. */
    public static final double LOWLAND_PACE = 0.35;

    public static final int T_FARM = 113;        // 113 dry, 114 wet, 115 rich dry, 116 rich wet
    public static final int T_CROP = 117;        // + kind * 4 + stage (117..132)

    public static final int BARLEY_SEEDS = 458, NEEP = 459, TATTIE = 460, BAKED_TATTIE = 461, CLAPSHOT = 462, BONE_MEAL = 463, COMPOST = 464;
    public static final int WHEAT = 155, HEATHER_FERN = 100, BONE = 215;

    /** Average seconds for a crop to gain one age in good conditions (wet soil, daylight, in season): ~13 min to ripen. */
    public static final double SECONDS_PER_AGE = 110.0;

    // ---- states ----------------------------------------------------------------------------------------------------
    public static boolean isFarmMeta(int meta) { return meta >= FARM && meta <= FARM + 3; }
    public static boolean isFarmland(int id, int meta) { return (id & 0xFF) == DIRT && isFarmMeta(meta); }
    public static boolean isWet(int meta) { return isFarmMeta(meta) && (meta & WET) != 0; }
    public static boolean isRich(int meta) { return isFarmMeta(meta) && ((meta - FARM) & RICH) != 0; }
    public static int farmMeta(boolean wet, boolean rich) { return FARM + (wet ? WET : 0) + (rich ? RICH : 0); }

    public static boolean isCropMeta(int meta) { return meta >= CROP_BASE && meta < CROP_BASE + KINDS * AGES; }
    public static boolean isCrop(int id, int meta) { return (id & 0xFF) == FLOWER_HOST && isCropMeta(meta); }
    public static int cropMeta(int kind, int age) { return CROP_BASE + kind * AGES + Math.max(0, Math.min(RIPE, age)); }
    public static int kind(int meta) { return (meta - CROP_BASE) / AGES; }
    public static int age(int meta) { return (meta - CROP_BASE) % AGES; }
    /** The picture for an age: 0-1 sprout, 2-3 young, 4-6 grown, 7 ripe. */
    public static int stage(int age) { return age >= 7 ? 3 : age >= 4 ? 2 : age >= 2 ? 1 : 0; }

    public static int seedFor(int kind) { return switch (kind) { case NEEPS -> NEEP; case TATTIES -> TATTIE; case PUMPKIN_STEM -> MarshintinePumpkins.PUMPKIN_SEEDS; case BLOOM -> MarshintineSkyFarm.BLOOM_SEEDS; case SKYCARROT -> MarshintineSkyFarm.SKY_CARROT; case MELON_STEM -> MarshintineSkyFarm.MELON_SEEDS; default -> BARLEY_SEEDS; }; }
    /** What a held item plants, or -1. Heather Fern (the old barley "seed") still plants barley. */
    public static int kindForItem(int item) {
        if (item == BARLEY_SEEDS || item == HEATHER_FERN) return BARLEY;
        if (item == NEEP) return NEEPS;
        if (item == TATTIE) return TATTIES;
        if (item == MarshintinePumpkins.PUMPKIN_SEEDS) return PUMPKIN_STEM;
        if (item == MarshintineSkyFarm.BLOOM_SEEDS) return BLOOM;   /* v0.1.109 the Sky crops */
        if (item == MarshintineSkyFarm.SKY_CARROT) return SKYCARROT;
        if (item == MarshintineSkyFarm.MELON_SEEDS) return MELON_STEM;
        return -1;
    }

    // ---- tiles -----------------------------------------------------------------------------------------------------
    public static int[] farmTop(int meta) { return isFarmMeta(meta) ? MarshintineAtlasExt.tile(T_FARM + (meta - FARM)) : null; }
    public static int[] spriteTile(int meta) {
        if (!isCropMeta(meta)) return MarshintineSkyFarm.spriteTile(meta);   /* v0.1.109 glowvines */
        int k = kind(meta);
        return MarshintineAtlasExt.tile(skyCrop(k) ? MarshintineSkyFarm.T_CROP + (k - BLOOM) * 4 + stage(age(meta)) : T_CROP + k * 4 + stage(age(meta)));
    }

    // ---- the index -------------------------------------------------------------------------------------------------
    /** v0.1.109 fix: each dimension keeps its own farms. Before, the farm tick in the Sky (or the Hollow) looked at the
     *  Highland farms' coordinates there, found no farmland, and forgot them, so they never grew again. */
    static final java.util.Map<Integer, Set<Long>> BY_DIM = new ConcurrentHashMap<>();
    static volatile int dim = 0;
    static volatile Set<Long> INDEX = indexOf(0);
    static Set<Long> indexOf(int d) { return BY_DIM.computeIfAbsent(d, k -> ConcurrentHashMap.newKeySet()); }
    /** Points the farm index at a world's dimension (every entry point that tracks or ticks calls this). */
    public static void inDim(int d) { if (d != dim || INDEX != BY_DIM.get(d)) { dim = d; INDEX = indexOf(d); } }
    /** Saved farm positions carry their dimension in y: y + DIM_STRIDE * dimension (heights stay within +-5000). */
    public static final int DIM_STRIDE = 10000;
    public static long pack(int x, int y, int z) { return ((long) (x & 0x1FFFFFF) << 39) | ((long) (z & 0x1FFFFFF) << 14) | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFF); }   /* v0.1.175: y above the world's floor (all 16,384 rows) */
    public static int ux(long k) { return (int) (k >> 39); }
    public static int uz(long k) { return (int) ((k << 25) >> 39); }
    public static int uy(long k) { return (int) (k & 0x3FFF) + InfiniteChunkWorld.MIN_Y; }
    public static void track(int x, int y, int z) { INDEX.add(pack(x, y, z)); }
    public static int tracked() { int n = 0; for (Set<Long> s : BY_DIM.values()) n += s.size(); return n; }
    /** How many farm blocks a dimension tracks. */
    public static int tracked(int d) { Set<Long> s = BY_DIM.get(d); return s == null ? 0 : s.size(); }
    public static void reset() { BY_DIM.clear(); dim = 0; INDEX = indexOf(0); WATERED.clear(); }   /* v0.1.270 a Watering Can's wet beds stay in their own realm */
    public static List<int[]> save() { List<int[]> out = new ArrayList<>(); for (java.util.Map.Entry<Integer, Set<Long>> e : BY_DIM.entrySet()) for (long k : e.getValue()) out.add(new int[]{ux(k), uy(k) + DIM_STRIDE * e.getKey(), uz(k)}); return out; }
    public static void load(List<int[]> ps) { reset(); if (ps != null) for (int[] p : ps) if (p.length >= 3) { int d = Math.floorDiv(p[1] + DIM_STRIDE / 2, DIM_STRIDE); indexOf(d).add(pack(p[0], p[1] - DIM_STRIDE * d, p[2])); } }

    // ---- actions ---------------------------------------------------------------------------------------------------
    static boolean tillTool(int held) {
        String cls = MarshintineItemRegistry.toolClass(held);
        return "HOE".equals(cls) || "SHOVEL".equals(cls) || held == 90 || held == 89;
    }

    /** Tills the block at (x, y, z) if it can be: grass, dirt or moss with air above. */
    public static boolean till(InfiniteChunkWorld w, int x, int y, int z, int held) {
        inDim(w.dimension);
        if (!tillTool(held)) return false;
        int b = w.getBlockIfLoaded(x, y, z) & 0xFF;
        if (b != GRASS && b != DIRT && b != MOSS) return false;
        if (b == DIRT && isFarmMeta(w.getMeta(x, y, z))) return false;
        if (y + 1 >= InfiniteChunkWorld.MAX_Y || (w.getBlockIfLoaded(x, y + 1, z) & 0xFF) != 0) return false;
        w.setBlock(x, y, z, DIRT, farmMeta(waterNear(w, x, y, z), false));
        track(x, y, z);
        return true;
    }

    /** Plants the held item on the farmland at (x, y, z); the crop's kind, or -1. */
    public static int plant(InfiniteChunkWorld w, int x, int y, int z, int item) {
        inDim(w.dimension);
        int kind = kindForItem(item);
        if (kind < 0 || !isFarmland(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) return -1;
        if (y + 1 >= InfiniteChunkWorld.MAX_Y || (w.getBlockIfLoaded(x, y + 1, z) & 0xFF) != 0) return -1;
        w.setBlock(x, y + 1, z, FLOWER_HOST, cropMeta(kind, 0));
        track(x, y + 1, z); track(x, y, z);
        return kind;
    }

    /** Compost on farmland (or on a crop, for the soil beneath) makes it rich. */
    public static boolean compost(InfiniteChunkWorld w, int x, int y, int z) {
        inDim(w.dimension);
        if (isCrop(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z)) || MarshintineLarder.isCrop(w.getFlatIfLoaded(x, y, z))) y--;
        int m = w.getMeta(x, y, z);
        if (!isFarmland(w.getBlockIfLoaded(x, y, z), m) || isRich(m)) return false;
        w.setMeta(x, y, z, farmMeta(isWet(m), true));
        track(x, y, z);
        return true;
    }

    public interface Dropper { void drop(int x, int y, int z, int item, int count); }

    /** Bone meal: a crop jumps 2..5 ages (a ripe stem tries for a pumpkin); grass sprouts flowers and ferns around. */
    public static boolean boneMeal(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        inDim(w.dimension);
        if (MarshintineLarder.isCrop(w.getFlatIfLoaded(x, y, z))) return MarshintineLarder.boneMeal(w, x, y, z, rng);   /* v0.1.185 */
        int b = w.getBlockIfLoaded(x, y, z) & 0xFF, m = w.getMeta(x, y, z);
        if (isCrop(b, m)) {
            int k = kind(m), a = age(m);
            if (a >= RIPE) return (k == PUMPKIN_STEM || k == MELON_STEM) && fruit(w, x, y, z, rng);
            w.setMeta(x, y, z, cropMeta(k, a + 2 + rng.nextInt(4)));
            track(x, y, z);
            return true;
        }
        if (b == GRASS && (w.getBlockIfLoaded(x, y + 1, z) & 0xFF) == 0) {
            int n = 0;
            for (int i = 0; i < 24; i++) {
                int gx = x + rng.nextInt(7) - 3, gz = z + rng.nextInt(7) - 3;
                for (int gy = y + 2; gy >= y - 2; gy--) {
                    if ((w.getBlockIfLoaded(gx, gy, gz) & 0xFF) == GRASS && (w.getBlockIfLoaded(gx, gy + 1, gz) & 0xFF) == 0) {
                        int r = rng.nextInt(10);
                        if (r < 6) w.setBlock(gx, gy + 1, gz, HEATHER_FERN);
                        else if (r < 9) { int f = 1 + rng.nextInt(3); w.setBlock(gx, gy + 1, gz, FLOWER_HOST, f); }
                        else w.setBlock(gx, gy + 1, gz, FLOWER_HOST, 0);
                        n++; break;
                    }
                }
            }
            return n > 0;
        }
        return false;
    }

    /** Right-click on a ripe crop: pick it, the plant stays and starts again (one seed fewer than breaking). */
    public static List<int[]> handPick(InfiniteChunkWorld w, int x, int y, int z, Random rng, MarshintineStratosphere.Season season) {
        inDim(w.dimension);
        int m = w.getMeta(x, y, z);
        if (!isCrop(w.getBlockIfLoaded(x, y, z), m) || age(m) < RIPE || kind(m) == PUMPKIN_STEM || kind(m) == MELON_STEM) return null;
        int below = w.getMeta(x, y - 1, z);
        if (!isFarmland(w.getBlockIfLoaded(x, y - 1, z), below)) return null;
        List<int[]> d = drops(kind(m), RIPE, isRich(below), season, rng);
        int seed = seedFor(kind(m));
        for (int[] s : d) if (s[0] == seed) { s[1] = Math.max(0, s[1] - 1); }
        d.removeIf(s -> s[1] <= 0);
        w.setMeta(x, y, z, cropMeta(kind(m), 0));
        track(x, y, z);
        return d;
    }

    /** What a crop gives when broken. */
    public static List<int[]> drops(int kind, int age, boolean rich, MarshintineStratosphere.Season season, Random rng) {
        List<int[]> d = new ArrayList<>();
        int bonus = rich ? 1 : 0;
        if (age < RIPE) { d.add(new int[]{seedFor(kind), 1}); return d; }
        switch (kind) {
            case BARLEY -> { d.add(new int[]{WHEAT, 1 + bonus}); d.add(new int[]{BARLEY_SEEDS, 1 + rng.nextInt(3)}); }
            case NEEPS -> d.add(new int[]{NEEP, 2 + rng.nextInt(3) + bonus + (season == MarshintineStratosphere.Season.WINTER ? 1 : 0)});
            case TATTIES -> d.add(new int[]{TATTIE, 2 + rng.nextInt(3) + bonus});
            case BLOOM -> { d.add(new int[]{MarshintineSkyFarm.BLOOMGRAIN, 1 + bonus + rng.nextInt(2)}); d.add(new int[]{MarshintineSkyFarm.BLOOM_SEEDS, 1 + rng.nextInt(3)}); }   /* v0.1.109 */
            case SKYCARROT -> d.add(new int[]{MarshintineSkyFarm.SKY_CARROT, 2 + rng.nextInt(3) + bonus});
            case MELON_STEM -> d.add(new int[]{MarshintineSkyFarm.MELON_SEEDS, 1 + rng.nextInt(2)});
            default -> d.add(new int[]{MarshintinePumpkins.PUMPKIN_SEEDS, 1 + rng.nextInt(2)});
        }
        return d;
    }

    /** Landing hard on farmland (not while sneaking) turns it back to dirt; any crop on it pops off. */
    public static boolean trample(InfiniteChunkWorld w, int x, int y, int z, double fall, boolean sneaking, Random rng, Dropper out) {
        if (sneaking || fall < 1.25) return false;
        if (!isFarmland(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) return false;
        popCrop(w, x, y + 1, z, out);
        w.setBlock(x, y, z, DIRT, 0);
        return true;
    }

    static void popCrop(InfiniteChunkWorld w, int x, int y, int z, Dropper out) {
        if (MarshintineLarder.isCrop(w.getFlatIfLoaded(x, y, z))) { MarshintineLarder.pop(w, x, y, z, out); return; }   /* v0.1.185 */
        int m = w.getMeta(x, y, z);
        if (!isCrop(w.getBlockIfLoaded(x, y, z), m)) return;
        w.setBlock(x, y, z, 0);
        if (out != null) out.drop(x, y, z, seedFor(kind(m)), 1);
    }

    // ---- the watering can (v0.1.260) -----------------------------------------------------------------------------------
    public static final float WATERED_SECONDS = 600f;
    /** Farmland watered by hand: seconds it stays wet (not saved: after a reload it dries at its own pace). */
    static final java.util.Map<Long, Float> WATERED = new java.util.concurrent.ConcurrentHashMap<>();
    static long wkey(int x, int y, int z) { return ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | ((long) y & 0xFFF); }
    public static boolean watered(int x, int y, int z) { Float t = WATERED.get(wkey(x, y, z)); return t != null && t > 0f; }
    /** A splash from a can at (x, y, z) (farmland, or a crop standing on it): the 3x3 bed round it is wet. How many. */
    public static int waterBed(InfiniteChunkWorld w, int x, int y, int z) {
        if (!isFarmland(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z))) y--;
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int fx = x + dx, fz = z + dz, m = w.getMeta(fx, y, fz);
            if (!isFarmland(w.getBlockIfLoaded(fx, y, fz), m)) continue;
            WATERED.put(wkey(fx, y, fz), WATERED_SECONDS);
            if (!isWet(m)) w.setMeta(fx, y, fz, farmMeta(true, isRich(m)));
            n++;
        }
        return n;
    }
    /** The watered beds dry, second by second. */
    static void dryWatered(float dt) { if (WATERED.isEmpty()) return; WATERED.replaceAll((k, t) -> t - dt); WATERED.values().removeIf(t -> t <= 0f); }

    // ---- the world around ------------------------------------------------------------------------------------------
    /** Water within four blocks across, level with the farmland or one above it. */
    public static boolean waterNear(InfiniteChunkWorld w, int x, int y, int z) {
        for (int dy = 0; dy <= 1; dy++) for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            int b = w.getBlockIfLoaded(x + dx, y + dy, z + dz) & 0xFF;
            if ((b == MarshintineGameApp.WATER && !MarshintineLava.isLava(w, x + dx, y + dy, z + dz)) || MarshintineWaterlogging.isWaterlogged((byte) b)) return true;
            if (MarshintineIndustry.barrelWater(w, x + dx, y + dy, z + dz)) return true;   /* v0.1.258 a rain barrel with water in it */
        }
        return false;
    }

    /** Open sky above (leaves and plants let the light through); a NeroStone overhead counts as sky. */
    public static boolean skyOpen(InfiniteChunkWorld w, int x, int y, int z) {
        for (int yy = y + 1; yy < Math.min(InfiniteChunkWorld.MAX_Y, y + 80); yy++) {
            byte b = w.getBlockIfLoaded(x, yy, z);
            int id = b & 0xFF;
            if (id == 0) continue;
            if (MarshintineNeroStone.is(id, w.getMeta(x, yy, z))) return true;
            if (id == MarshintineGameApp.LEAVES || id == MarshintineGameApp.CHERRY_LEAVES || id == MarshintineGameApp.CLEAR_GLASS || id == MarshintineGameApp.GLASS_PANE) continue;
            if (MarshintineMeshBuilder.isCutOccluder(b)) return false;
        }
        return true;
    }

    /** Daylight, or a lamp within four blocks. */
    public static boolean lit(InfiniteChunkWorld w, int x, int y, int z) {
        if (skyOpen(w, x, y, z)) return true;
        for (int dx = -4; dx <= 4; dx++) for (int dy = -2; dy <= 4; dy++) for (int dz = -4; dz <= 4; dz++) {
            int id = w.getBlockIfLoaded(x + dx, y + dy, z + dz) & 0xFF;
            if (id == 0) continue;
            if (MarshintineBlockData.lightLevel(id) >= 10) return true;
            if (id == MarshintineStates114.STONE_HOST) { int m = w.getMeta(x + dx, y + dy, z + dz); if (MarshintinePumpkins.isJack(m) || MarshintineNeroStone.is(id, m)) return true; }
        }
        return false;
    }

    /** How the season suits a crop (1 = normal). */
    public static double seasonFactor(int kind, MarshintineStratosphere.Season s) {
        if (s == null) return 1.0;
        return switch (kind) {
            case NEEPS -> switch (s) { case SPRING -> 1.0; case SUMMER -> 0.9; case AUTUMN -> 1.2; case WINTER -> 0.8; };
            case TATTIES -> switch (s) { case SPRING -> 1.25; case SUMMER -> 1.15; case AUTUMN -> 0.9; case WINTER -> 0.3; };
            case PUMPKIN_STEM -> switch (s) { case SPRING -> 0.9; case SUMMER -> 1.3; case AUTUMN -> 1.2; case WINTER -> 0.25; };
            case BLOOM, SKYCARROT, MELON_STEM -> 1.0;   /* v0.1.109: above the clouds there are no seasons */
            default -> switch (s) { case SPRING -> 1.2; case SUMMER -> 1.25; case AUTUMN -> 1.0; case WINTER -> 0.35; };
        };
    }

    /** Ages a second, on average, for a crop in these conditions. */
    public static double growthRate(int kind, boolean wet, boolean rich, boolean raining, MarshintineStratosphere.Season s) {
        double r = 1.0 / SECONDS_PER_AGE;
        if (!wet) r *= 0.45;
        if (rich) r *= 1.5;
        if (raining) r *= 1.25;
        return r * seasonFactor(kind, s);
    }

    /** A ripe stem sets a pumpkin on an open neighbouring spot with soil beneath, if it has none beside it already. */
    public static boolean fruit(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        int[][] side = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        boolean melon = isCrop(w.getBlockIfLoaded(x, y, z), w.getMeta(x, y, z)) && kind(w.getMeta(x, y, z)) == MELON_STEM;   /* v0.1.109: a melon stem sets melons */
        for (int[] s : side) { int sid = w.getBlockIfLoaded(x + s[0], y, z + s[1]), sm = w.getMeta(x + s[0], y, z + s[1]); if (melon ? MarshintineSkyFarm.isMelon(sid, sm) : MarshintinePumpkins.isPlainPumpkin(sid, sm)) return false; }
        int start = rng.nextInt(4);
        for (int i = 0; i < 4; i++) {
            int[] s = side[(start + i) & 3];
            int fx = x + s[0], fz = z + s[1];
            if ((w.getBlockIfLoaded(fx, y, fz) & 0xFF) != 0) continue;
            int g = w.getBlockIfLoaded(fx, y - 1, fz) & 0xFF;
            if (g != GRASS && g != DIRT && g != MOSS) continue;
            w.setBlock(fx, y, fz, MarshintinePumpkins.STONE_HOST, melon ? MarshintineSkyFarm.S_MELON : MarshintinePumpkins.S_PUMPKIN);
            return true;
        }
        return false;
    }

    /**
     * Runs the farms near the player: hydration, drying, crops popping off, growth and pumpkins. Call it every half a
     * second or so with the time since the last call.
     */
    public static void tick(InfiniteChunkWorld w, float dt, double px, double pz, boolean raining, MarshintineStratosphere.Season season, Random rng, Dropper out) {
        inDim(w.dimension);
        dryWatered(dt);   /* v0.1.260 */
        if (INDEX.isEmpty()) return;
        List<Long> gone = new ArrayList<>();
        for (long k : INDEX) {
            int x = ux(k), y = uy(k), z = uz(k);
            if ((Math.abs(x - px) > 160 || Math.abs(z - pz) > 160) && !MarshintineAstral.covers(w.dimension, x, z)) continue;   /* v0.1.97: a chunk loader keeps its farms growing */
            if (!w.isAreaLoaded(x, z, 1)) continue;
            int id = w.getBlockIfLoaded(x, y, z) & 0xFF, m = w.getMeta(x, y, z);
            if (isFarmland(id, m)) {
                int above = w.getBlockIfLoaded(x, y + 1, z) & 0xFF;
                if (above != 0 && MarshintineMeshBuilder.isCutOccluder((byte) above)) { w.setBlock(x, y, z, DIRT, 0); gone.add(k); continue; }
                boolean wet = isWet(m);
                if (rng.nextDouble() < dt / 3.0 || (raining && !wet)) {
                    boolean nowWet = waterNear(w, x, y, z) || (raining && skyOpen(w, x, y, z)) || watered(x, y, z);   /* v0.1.260 or a can's splash */
                    if (nowWet != wet) { w.setMeta(x, y, z, farmMeta(nowWet, isRich(m))); wet = nowWet; }
                }
                boolean cropAbove = isCrop(above, w.getMeta(x, y + 1, z)) || MarshintineLarder.isCrop(w.getFlatIfLoaded(x, y + 1, z));   /* v0.1.185 */
                if (!wet && !cropAbove && !isRich(m) && rng.nextDouble() < dt / 120.0) { w.setBlock(x, y, z, DIRT, 0); gone.add(k); }
                continue;
            }
            if (MarshintineSkyFarm.isVine(id, m)) {   /* v0.1.109: glowvines ripen; a vine with nothing above falls */
                if (!MarshintineSkyFarm.vineHeld(w, x, y, z)) { w.setBlock(x, y, z, 0, 0); gone.add(k); continue; }
                if (m == MarshintineSkyFarm.F_VINE && rng.nextDouble() < dt / MarshintineSkyFarm.RIPEN_SECONDS) w.setMeta(x, y, z, MarshintineSkyFarm.F_VINE_RIPE);
                if (w.getMeta(x, y, z) == MarshintineSkyFarm.F_VINE_RIPE) gone.add(k);   // nothing more to do until it's picked
                continue;
            }
            if (isCrop(id, m)) {
                int below = w.getMeta(x, y - 1, z);
                if (!isFarmland(w.getBlockIfLoaded(x, y - 1, z), below)) { popCrop(w, x, y, z, out); gone.add(k); continue; }
                int kind = kind(m), age = age(m);
                if (age < RIPE) {
                    double p = growthRate(kind, isWet(below), isRich(below), raining && skyOpen(w, x, y, z), season) * dt * MarshintineShrines.growthScale()   // v0.1.75: Brigh of the Furrow
                            * (skyCrop(kind) && w.dimension != MarshintineSky.SKY ? LOWLAND_PACE : 1.0);   /* v0.1.109: Sky crops sulk below the clouds */
                    if (rng.nextDouble() < p && lit(w, x, y, z)) w.setMeta(x, y, z, cropMeta(kind, age + 1));
                } else if ((kind == PUMPKIN_STEM || kind == MELON_STEM) && rng.nextDouble() < dt * seasonFactor(kind, season) / 90.0 && lit(w, x, y, z)) fruit(w, x, y, z, rng);
                continue;
            }
            { int fl = w.getFlatIfLoaded(x, y, z); if (MarshintineLarder.isCrop(fl)) { if (!MarshintineLarder.tickCrop(w, fl, x, y, z, dt, raining, season, rng, out)) gone.add(k); continue; } }   /* v0.1.185 the Larder's crops */
            gone.add(k);   // nothing of ours there any more
        }
        for (long k : gone) INDEX.remove(k);
    }

    // ---- recipes ---------------------------------------------------------------------------------------------------
    static boolean plantMatter(int id) { return id == MarshintineGameApp.LEAVES || id == MarshintineGameApp.CHERRY_LEAVES || id == MarshintineGameApp.SAPLING || id == HEATHER_FERN || id == 9 || id == 101 || id == 94; }

    /** A bone makes three bone meal; four plant scraps make compost; a neep and a baked tattie make clapshot. */
    public static int[] recipe(int[] p, int h, int w) {
        java.util.Map<Integer, Integer> c = new java.util.HashMap<>(); int n = 0, plant = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; if (plantMatter(v)) plant++; }
        if (n == 1 && c.getOrDefault(BONE, 0) == 1) return new int[]{BONE_MEAL, 3};
        if (n == 4 && plant == 4) return new int[]{COMPOST, 1};
        if (n == 2 && c.getOrDefault(NEEP, 0) == 1 && c.getOrDefault(BAKED_TATTIE, 0) == 1) return new int[]{CLAPSHOT, 1};
        return null;
    }

    // ---- the wild ----------------------------------------------------------------------------------------------
    public static final int WILD_VERSION = 142;

    /**
     * Wild pumpkin patches and wild neeps and tatties in grassy country (worlds made from v0.1.71). Called for a grass
     * column; true when it put something there. Patches sit in about one 48-block square in six.
     */
    static boolean wildDecor(InfiniteChunkWorld.Chunk c, long seed, int wx, int surf, int wz, int lx, int lz, Random rng) {
        MarshintineWorldgenSettings ws = MarshintineTerrainGen.active;
        if (ws == null || ws.genVersion < WILD_VERSION || surf + 1 >= InfiniteChunkWorld.MAX_Y) return false;
        int cx = Math.floorDiv(wx, 48), cz = Math.floorDiv(wz, 48);
        long h = MarshintineNoise.hash(seed ^ 0x9A3C1L, cx, cz);
        if (Math.floorMod(h, 6) != 0) return false;
        int pcx = cx * 48 + 8 + (int) Math.floorMod(h >> 8, 32), pcz = cz * 48 + 8 + (int) Math.floorMod(h >> 16, 32);
        int kind = (int) Math.floorMod(h >> 24, 3);   // 0 pumpkins, 1 neeps, 2 tatties
        double d = Math.hypot(wx - pcx, wz - pcz);
        if (d > 4.5) return false;
        if (kind == 0) {
            if (rng.nextInt(4) != 0) return false;
            c.set(lx, surf + 1, lz, (byte) MarshintinePumpkins.STONE_HOST); c.setMeta(lx, surf + 1, lz, MarshintinePumpkins.S_PUMPKIN);
        } else {
            if (rng.nextInt(3) != 0) return false;
            c.set(lx, surf + 1, lz, (byte) FLOWER_HOST); c.setMeta(lx, surf + 1, lz, cropMeta(kind == 1 ? NEEPS : TATTIES, RIPE));
        }
        return true;
    }

    // ---- textures ----------------------------------------------------------------------------------------------
    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = 0; i < 4; i++) MarshintinePumpkins.put(sheet, w, cell, T_FARM + i, farm16((i & WET) != 0, (i & RICH) != 0));
        for (int k = 0; k < BLOOM; k++) for (int s = 0; s < 4; s++) MarshintinePumpkins.put(sheet, w, cell, T_CROP + k * 4 + s, crop16(k, s));   /* v0.1.109: only the four valley crops live at T_CROP; the Sky crops paint their own tiles (191..) */
    }

    /** Furrowed soil: ridges across with darker troughs; wet is darker and richer; rich soil has compost flecks. */
    public static int[] farm16(boolean wet, boolean rich) {
        int[] t = new int[256];
        int base = wet ? 0xFF4A2E1B : 0xFF7A5434, ridge = wet ? 0xFF5C3A22 : 0xFF916643, trough = wet ? 0xFF2E1B10 : 0xFF5A3C24;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int r = y & 3;
            int c = r == 0 ? trough : r == 1 ? ridge : base;
            if (x == 0 || x == 15 || y == 0 || y == 15) c = MarshintineOldKeeps.shade(c, 0.88f);
            c = MarshintineOldKeeps.shade(c, 0.92f + MarshintineOldKeeps.grain(x, y, wet ? 0xFA1 : 0xFA0) / 220f);
            if (rich) {
                int g = MarshintineOldKeeps.grain(x, y, 0xC0C);
                if (g > 27) c = 0xFF1E140C; else if (g == 3) c = 0xFF4E5A26;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    /** A blade from (x, bottom) rising h pixels, leaning by lean pixels over its height. */
    static void blade(int[] t, int x, int h, double lean, int c, int tip) {
        for (int i = 0; i < h; i++) {
            int yy = 15 - i, xx = (int) Math.round(x + lean * i / Math.max(1, h - 1));
            px(t, xx, yy, i == h - 1 ? tip : c);
        }
    }

    public static int[] crop16(int kind, int stage) {
        int[] t = new int[256];
        int g = 0xFF4E8F34, gd = 0xFF336B25, gl = 0xFF7DBA4E;
        switch (kind) {
            case BARLEY -> {
                int[] xs = {2, 4, 6, 8, 10, 12, 14};
                int h = new int[]{4, 8, 12, 15}[stage];
                int c = stage == 3 ? 0xFFC9A94A : stage == 2 ? 0xFF8DB447 : g, cd = stage == 3 ? 0xFF9C7E2E : gd;
                for (int i = 0; i < xs.length; i++) {
                    int hh = h - (i * 7 % 3);
                    double lean = (i - 3) * 0.35;
                    blade(t, xs[i], hh, lean, i % 2 == 0 ? c : cd, c);
                    if (stage >= 2) {   // the ear: a plump head on top, awns when ripe
                        int tx = (int) Math.round(xs[i] + lean), ty = 16 - hh;
                        int ear = stage == 3 ? 0xFFE7C66A : 0xFFA9C95A;
                        px(t, tx, ty, ear); px(t, tx, ty + 1, ear); px(t, tx, ty + 2, stage == 3 ? 0xFFD3B055 : ear);
                        if (stage == 3) { px(t, tx - 1, ty - 1, 0xFFF0DC94); px(t, tx + 1, ty - 1, 0xFFF0DC94); }
                    }
                }
            }
            case NEEPS, TATTIES -> {
                boolean neep = kind == NEEPS;
                int size = new int[]{2, 4, 6, 7}[stage];
                int leaf = neep ? 0xFF5E9E3C : 0xFF3F7F2E, leafD = neep ? 0xFF3E7428 : 0xFF2A5C20, vein = neep ? 0xFF9BCB6C : 0xFF5E9A44;
                int leaves = neep ? 5 : 7;
                for (int l = 0; l < leaves; l++) {
                    double a = Math.PI * (0.15 + 0.7 * l / (leaves - 1));
                    for (int r = 0; r <= size + (neep ? 2 : 0); r++) {
                        int lx = (int) Math.round(7.5 - Math.cos(a) * r * (neep ? 0.75 : 0.9)), ly = (int) Math.round(14.5 - Math.sin(a) * r * 1.4);
                        int w2 = neep ? Math.max(0, Math.min(2, r / 2)) : (r > 1 && r < size ? 1 : 0);
                        for (int o = -w2; o <= w2; o++) px(t, lx + o, ly, o == 0 ? (r == 0 ? leafD : vein) : (o < 0 ? leafD : leaf));
                    }
                }
                if (neep && stage == 3) {   // the neep's shoulder showing: purple over cream
                    for (int x = 5; x <= 10; x++) { px(t, x, 14, 0xFF8A4E8C); px(t, x, 15, 0xFFE9DDB0); }
                    px(t, 6, 13, 0xFF9E5FA0); px(t, 9, 13, 0xFF9E5FA0);
                }
                if (!neep && stage == 3) {   // tattie flowers: little white stars with yellow hearts
                    int[][] f = {{4, 4}, {10, 3}, {8, 6}, {3, 8}, {12, 7}};
                    for (int[] q : f) { px(t, q[0], q[1], 0xFFF6EFFA); px(t, q[0] - 1, q[1], 0xFFE4D8F0); px(t, q[0] + 1, q[1], 0xFFE4D8F0); px(t, q[0], q[1] - 1, 0xFFE4D8F0); px(t, q[0], q[1] + 1, 0xFFE4D8F0); px(t, q[0], q[1], 0xFFF2CF46); }
                }
            }
            default -> {   // the pumpkin stem: a curling vine, leaves, then a yellow flower; ripe is browned
                int h = new int[]{4, 8, 11, 13}[stage];
                int stem = stage == 3 ? 0xFF8C7A34 : 0xFF6BA03E;
                for (int i = 0; i < h; i++) px(t, 7 + (int) Math.round(Math.sin(i * 0.7) * 1.2), 15 - i, stem);
                if (stage >= 1) for (int s = 0; s < (stage >= 2 ? 3 : 1); s++) {   // broad lobed leaves
                    int ly = 13 - s * 4, dir = s % 2 == 0 ? 1 : -1, lxc = 7 + dir * 3;
                    for (int yy = -1; yy <= 1; yy++) for (int xx = -2; xx <= 2; xx++) if (Math.abs(xx) + Math.abs(yy) <= 2) px(t, lxc + xx, ly + yy, (xx + yy) % 2 == 0 ? gl : g);
                    px(t, lxc, ly, gd);
                }
                if (stage == 2) { px(t, 7, 15 - h, 0xFFF4D03A); px(t, 6, 15 - h, 0xFFE8B92A); px(t, 8, 15 - h, 0xFFE8B92A); px(t, 7, 14 - h, 0xFFE8B92A); }
                if (stage == 3) { px(t, 8, 15 - h, 0xFF6E5A26); px(t, 9, 16 - h, 0xFF6E5A26); }
            }
        }
        return t;
    }

    public static int[] icon16(int id) {
        int[] c = new int[256];
        switch (id) {
            case BARLEY_SEEDS -> { int[][] at = {{4, 6}, {8, 4}, {11, 7}, {6, 10}, {10, 11}}; for (int[] q : at) { px(c, q[0], q[1], 0xFFD8BE72); px(c, q[0] + 1, q[1] + 1, 0xFFB79A4E); px(c, q[0], q[1] + 1, 0xFFC7AC5E); } }
            case NEEP -> {   // a round neep: purple shoulder, cream bottom, a green top-knot
                for (int y = 4; y < 15; y++) for (int x = 2; x < 14; x++) { double dx = (x - 7.5) / 5.6, dy = (y - 9.5) / 5.2; if (dx * dx + dy * dy > 1) continue; c[y * 16 + x] = y < 9 ? MarshintineOldKeeps.shade(0xFF8A4E8C, 0.9f + (14 - x) / 60f) : MarshintineOldKeeps.shade(0xFFEBDDB2, 0.86f + (14 - x) / 60f); }
                for (int y = 1; y < 5; y++) { px(c, 7, y, 0xFF4E8F34); px(c, 6 + (y & 1) * 3, y, 0xFF6BA03E); }
                px(c, 7, 15, 0xFFB9A57C);
            }
            case TATTIE -> { for (int y = 5; y < 13; y++) for (int x = 2; x < 14; x++) { double dx = (x - 7.5) / 5.8, dy = (y - 8.8) / 3.6; if (dx * dx + dy * dy > 1) continue; c[y * 16 + x] = MarshintineOldKeeps.shade(0xFFC59A5C, 0.85f + MarshintineOldKeeps.grain(x, y, 0x7A7) / 160f); } px(c, 5, 7, 0xFF7E5E34); px(c, 10, 9, 0xFF7E5E34); px(c, 8, 11, 0xFF7E5E34); }
            case BAKED_TATTIE -> { for (int y = 5; y < 13; y++) for (int x = 2; x < 14; x++) { double dx = (x - 7.5) / 5.8, dy = (y - 8.8) / 3.6; if (dx * dx + dy * dy > 1) continue; c[y * 16 + x] = MarshintineOldKeeps.shade(0xFF9C6A34, 0.85f + MarshintineOldKeeps.grain(x, y, 0x7A8) / 160f); } for (int x = 5; x <= 10; x++) { px(c, x, 7, 0xFFF4E7B0); px(c, x, 8, 0xFFFFF4CC); } px(c, 7, 6, 0xFFFFE27A); }
            case CLAPSHOT -> {   // a bowl of orange-and-gold mash with a pat of butter
                for (int y = 8; y < 15; y++) for (int x = 1; x < 15; x++) { double dx = (x - 7.5) / 6.6, dy = (y - 8) / 6.6; if (dx * dx + dy * dy > 1 || y < 8) continue; c[y * 16 + x] = y == 8 ? 0xFF6E4A2A : MarshintineOldKeeps.shade(0xFF8E6038, 1.0f - (y - 8) / 18f); }
                for (int y = 5; y < 9; y++) for (int x = 2; x < 14; x++) { double dx = (x - 7.5) / 5.5, dy = (y - 8) / 3.2; if (dx * dx + dy * dy > 1) continue; c[y * 16 + x] = ((x * 3 + y) % 5 == 0) ? 0xFFE7C66A : 0xFFE08A3C; }
                px(c, 7, 5, 0xFFFFF1A0); px(c, 8, 5, 0xFFFFF1A0); px(c, 8, 6, 0xFFF7E07A);
            }
            case BONE_MEAL -> { for (int y = 6; y < 14; y++) for (int x = 3; x < 13; x++) { double dx = (x - 7.5) / 5, dy = (y - 10.5) / 3.6; if (dx * dx + dy * dy > 1 || y < 7 + Math.abs(x - 7.5) / 2.2) continue; c[y * 16 + x] = MarshintineOldKeeps.shade(0xFFF2EEE2, 0.86f + MarshintineOldKeeps.grain(x, y, 0xB0E) / 200f); } }
            case COMPOST -> { for (int y = 6; y < 14; y++) for (int x = 2; x < 14; x++) { double dx = (x - 7.5) / 5.8, dy = (y - 10.5) / 3.6; if (dx * dx + dy * dy > 1 || y < 7 + Math.abs(x - 7.5) / 2.4) continue; int gr = MarshintineOldKeeps.grain(x, y, 0xC0F); c[y * 16 + x] = gr > 26 ? 0xFF4E7A2C : gr < 4 ? 0xFF8C6A3A : MarshintineOldKeeps.shade(0xFF3A2616, 0.85f + gr / 120f); } }
            default -> { return null; }
        }
        return c;
    }
}
