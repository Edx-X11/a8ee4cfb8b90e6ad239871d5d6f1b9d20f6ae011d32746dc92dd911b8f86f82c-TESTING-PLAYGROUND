package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v0.1.109 The Sky Gardens: the crops of the Sky, glowvines under the isles, and the old farmsteads.
 *
 * <ul>
 *   <li><b>Bloomgrain</b> (from bloom seeds) bakes three to a <b>bloomer loaf</b>. <b>Sky carrots</b> are their own
 *       seed; ringed with Astral Gold they make <b>golden carrots</b>. <b>Melon</b> stems set melons beside them, and
 *       a melon breaks into slices (a slice gives seeds). These three grow at full pace only in the Sky, and know no
 *       seasons; below the clouds they grow at a third of the pace.</li>
 *   <li><b>Glowvines</b> hang under the isles. Ripe ones glow and give <b>glow berries</b> when picked, then ripen
 *       again. Glow berries hang a new vine from the underside of a block.</li>
 *   <li>About one large, level isle in fifty keeps an old <b>farmstead</b>: a skyroot cottage, a walled field planted with the
 *       Sky's crops and watered by a channel, a pond for fishing, a scarecrow, and the farmer's chest with seeds,
 *       bread and a <b>Farmer's Log</b> telling how the trade dwindled.</li>
 * </ul>
 * Bloom seeds also turn up in the Sky's ferns. Generation changes only in realms made at version 162 or later.
 */
public final class MarshintineSkyFarm {
    private MarshintineSkyFarm() {}

    public static final int VERSION = 162;
    static final int HOST = MarshintineStates114.STONE_HOST, FLOWER = MarshintineStates114.FLOWER_HOST, CHEST = 14;
    public static final String LOOT = "marshintine:sky_farm";

    // items
    public static final int BLOOM_SEEDS = 557, BLOOMGRAIN = 558, BLOOMER_BREAD = 559, SKY_CARROT = 560, GOLDEN_CARROT = 561,
            MELON_SEEDS = 562, MELON_SLICE = 563, MELON = 564, GLOW_BERRIES = 565;
    public static final int FIRST_ITEM = BLOOM_SEEDS, LAST_ITEM = GLOW_BERRIES;
    // states and tiles
    public static final int F_VINE = 120, F_VINE_RIPE = 121, S_MELON = 113;
    public static final int T_CROP = 191, T_MELON_SIDE = 203, T_MELON_TOP = 204, T_VINE = 205, T_VINE_RIPE = 206;
    /** How long (on average) a picked glowvine takes to ripen again. */
    public static final double RIPEN_SECONDS = 240.0;

    static boolean on() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= VERSION; }

    public static boolean isVine(int id, int meta) { return (id & 0xFF) == FLOWER && (meta == F_VINE || meta == F_VINE_RIPE); }
    public static boolean isMelon(int id, int meta) { return (id & 0xFF) == HOST && meta == S_MELON; }

    /** A glowvine stays while something solid (or more vine) holds it from above. */
    public static boolean vineHeld(InfiniteChunkWorld w, int x, int y, int z) {
        int a = w.getBlockIfLoaded(x, y + 1, z) & 0xFF, am = w.getMeta(x, y + 1, z);
        return isVine(a, am) || (a != 0 && MarshintineBlockProps.hasCollision((byte) a));
    }

    public static int[] spriteTile(int meta) {
        if (meta == F_VINE) return MarshintineAtlasExt.tile(T_VINE);
        if (meta == F_VINE_RIPE) return MarshintineAtlasExt.tile(T_VINE_RIPE);
        return null;
    }
    public static int[] cubeTile(int meta, int dir) { return meta == S_MELON ? MarshintineAtlasExt.tile(dir <= 1 ? T_MELON_TOP : T_MELON_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_MELON ? MELON : 0; }
    /** What a broken glowvine gives: its berries when ripe, else nothing. */
    public static int vineDrop(int meta) { return meta == F_VINE_RIPE ? GLOW_BERRIES : 0; }
    /** Ripe glowvines glow like a torch. */
    public static int lightAs(int meta) { return meta == F_VINE_RIPE ? MarshintineGameApp.TORCH : 0; }

    /** Right-click on a ripe glowvine: one or two berries, and the vine starts again. Returns how many, or 0. */
    public static int pick(InfiniteChunkWorld w, int x, int y, int z, Random rng) {
        if ((w.getBlockIfLoaded(x, y, z) & 0xFF) != FLOWER || w.getMeta(x, y, z) != F_VINE_RIPE) return 0;
        w.setMeta(x, y, z, F_VINE);
        MarshintineFarm.inDim(w.dimension); MarshintineFarm.track(x, y, z);
        return 1 + rng.nextInt(2);
    }

    /** Glow berries held against the underside of the block at (x, y, z): a new vine hangs below it. */
    public static boolean hang(InfiniteChunkWorld w, int x, int y, int z) {
        if (y - 1 < InfiniteChunkWorld.MIN_Y || (w.getBlockIfLoaded(x, y - 1, z) & 0xFF) != 0) return false;
        int a = w.getBlockIfLoaded(x, y, z) & 0xFF;
        if (!isVine(a, w.getMeta(x, y, z)) && !(a != 0 && MarshintineBlockProps.hasCollision((byte) a))) return false;
        w.setBlock(x, y - 1, z, FLOWER, F_VINE);
        MarshintineFarm.inDim(w.dimension); MarshintineFarm.track(x, y - 1, z);
        return true;
    }

    // ------------------------------------------------------------------ recipes

    /** Three bloomgrain in a row bake a loaf; a sky carrot ringed with eight Astral Gold gilds it; a melon breaks to seven slices; a slice gives a seed. */
    public static int[] recipe(int[] p, int h, int w) {
        int n = 0, only = 0; for (int v : p) if (v != 0) { n++; only = v; }
        if (n == 1 && only == MELON) return new int[]{MELON_SLICE, 7};
        if (n == 1 && only == MELON_SLICE) return new int[]{MELON_SEEDS, 1};
        if (h == 1 && w == 3 && p[0] == BLOOMGRAIN && p[1] == BLOOMGRAIN && p[2] == BLOOMGRAIN) return new int[]{BLOOMER_BREAD, 1};
        if (h == 3 && w == 3) {
            boolean ok = p[4] == SKY_CARROT;
            for (int i = 0; i < 9; i++) if (i != 4) ok &= p[i] == MarshintineStarfall.ASTRAL_GOLD;
            if (ok) return new int[]{GOLDEN_CARROT, 1};
        }
        return null;
    }

    // ------------------------------------------------------------------ the farmsteads

    public static final int W = 18, D = 14;

    /** A farmstead: its corner, its level (the grass), and its isle. */
    public record Farm(int x0, int z0, int level, MarshintineSky.Isle isle) {
        public int x1() { return x0 + W - 1; }
        public int z1() { return z0 + D - 1; }
        public int[] chest() { return new int[]{x0 + 1, level + 1, z0 + 1}; }
    }

    /** The farmstead on an isle, or null. */
    public static Farm farm(MarshintineSky.Isle i) {
        if (!on() || i == null || i.r() < 13 || (i.x() == 0 && i.z() == 0) || i.crokelin() || i.peak() > 0) return null;
        long h = MarshintineSky.hash(i.salt(), 88, 5, 11);
        if (MarshintineSky.unit(h) >= 0.08) return null;
        if (MarshintineStarfall.strike(i) != null || MarshintineSkyCrypts.crypt(i) != null) return null;
        int x0 = i.x() - W / 2, z0 = i.z() - D / 2;
        int sum = 0, cnt = 0, lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, maxBottom = Integer.MIN_VALUE;
        for (int x = x0 - 1; x <= x0 + W; x += 3) for (int z = z0 - 1; z <= z0 + D; z += 3) {
            int[] c = MarshintineSky.column(i, x, z);
            if (c == null) return null;
            sum += c[1]; cnt++; lo = Math.min(lo, c[1]); hi = Math.max(hi, c[1]); maxBottom = Math.max(maxBottom, c[0]);
        }
        int level = Math.round((float) sum / cnt);
        if (hi - level > 4 || level - lo > 4 || level - maxBottom < 6) return null;
        return new Farm(x0, z0, level, i);
    }

    static void put(InfiniteChunkWorld.Chunk ch, int x, int y, int z, int id, int meta) {
        int lx = x - ch.cx * 16, lz = z - ch.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y) return;
        ch.set(lx, y, lz, (byte) id); ch.setMeta(lx, y, lz, meta);
    }

    /** The blocks of a farmstead's column at local (u, v), from the level up: {dy, id, meta}... (air above is cleared separately). */
    static List<int[]> plan(Farm f, long seed, int u, int v) {
        List<int[]> out = new ArrayList<>();
        int L = 0;
        long hh = MarshintineSky.hash(seed ^ 0xFA4L, f.x0() + u, 0, f.z0() + v);
        double r = MarshintineSky.unit(hh);
        // the cottage: 7 by 7, walls of skyroot planks with log corners, a stepped plank roof
        if (u <= 6 && v <= 6) {
            boolean wall = u == 0 || u == 6 || v == 0 || v == 6, corner = (u == 0 || u == 6) && (v == 0 || v == 6);
            out.add(new int[]{L, HOST, MarshintineSky.S_SKYROOT_PLANKS});
            for (int dy = 1; dy <= 3; dy++) {
                if (corner) out.add(new int[]{dy, HOST, MarshintineSky.S_SKYROOT_LOG});
                else if (wall) {
                    boolean door = u == 3 && v == 6 && dy <= 2;
                    boolean window = dy == 2 && ((u == 3 && (v == 0)) || (v == 3 && (u == 0 || u == 6)));
                    if (!door) out.add(window ? new int[]{dy, 26, 0} : new int[]{dy, HOST, MarshintineSky.S_SKYROOT_PLANKS});
                }
            }
            if (u == 1 && v == 1) out.add(new int[]{1, CHEST, 0});
            if (u == 5 && v == 1) out.add(new int[]{1, MarshintineGameApp.CRAFTING_TABLE, 0});
            if (u == 5 && v == 2) out.add(new int[]{1, MarshintineGameApp.ROSE_KILN, 0});
            if (u == 1 && v == 5) out.add(new int[]{1, HOST, MarshintinePumpkins.S_PUMPKIN});
            if (u == 2 && v == 5) out.add(new int[]{1, HOST, S_MELON});
            if (u == 1 && v == 4) out.add(new int[]{1, HOST, S_MELON});
        }
        // the roof: overhanging by one, stepping in each layer; a Sunshard lamp in the middle of the ceiling; a brick chimney
        int ru = u + 1, rv = v + 1;   // roof coordinates (0..8)
        if (ru >= 0 && ru <= 8 && rv >= 0 && rv <= 8 && u <= 7 && v <= 7) {
            int step = Math.min(Math.min(ru, 8 - ru), Math.min(rv, 8 - rv));
            for (int k = 0; k <= Math.min(step, 3); k++) {
                int meta = (k == 0 && (u == 3 && v == 3)) ? MarshintineSky.S_SUNSHARD_ORE : k == 3 ? MarshintineSky.S_SKY_BRICK : MarshintineSky.S_SKYROOT_PLANKS;
                out.add(new int[]{4 + k, HOST, meta});
            }
            if (u == 5 && v == 1) for (int dy = 5; dy <= 8; dy++) out.add(new int[]{dy, HOST, MarshintineSky.S_SKY_BRICK});
        }
        // the field: 9 by 9, farmland watered by a channel down its middle, ringed by a log curb
        if (u >= 8 && u <= 17 && v <= 9) {
            boolean curb = u == 8 || u == 17 || v == 9;
            int fv = v, fu = u - 9;
            if (curb) out.add(new int[]{L, HOST, MarshintineSky.S_SKYROOT_LOG});
            else if (fv == 4) out.add(new int[]{L, MarshintineSky.WATER, 0});
            else {
                int kind = fv <= 1 ? MarshintineFarm.BLOOM : fv <= 3 ? MarshintineFarm.SKYCARROT : fv == 6 ? MarshintineFarm.MELON_STEM : fv == 8 ? MarshintineFarm.BLOOM : -1;
                if (kind >= 0) {
                    out.add(new int[]{L, MarshintineFarm.DIRT, MarshintineFarm.farmMeta(true, false)});
                    int age = MarshintineFarm.RIPE;   // left standing when the farmer went: ripe, waiting
                    if (r < 0.93) out.add(new int[]{1, FLOWER, MarshintineFarm.cropMeta(kind, age)});
                } else {   // the melon rows either side of the stems
                    out.add(new int[]{L, MarshintineFarm.GRASS, 0});
                    if (r < 0.35) out.add(new int[]{1, HOST, S_MELON});
                }
            }
            if (u == 17 && v == 0) { out.add(new int[]{1, HOST, MarshintineSky.S_SKYROOT_LOG}); out.add(new int[]{2, HOST, MarshintineSky.S_SKYROOT_LOG}); out.add(new int[]{3, HOST, MarshintinePumpkins.S_JACK}); }   // the scarecrow
        }
        // the pond: water two deep over sand, with a plank jetty
        if (u >= 1 && u <= 6 && v >= 9 && v <= 13) {
            boolean edge = u == 1 || u == 6 || v == 13;
            if (u == 3 && v == 9) out.add(new int[]{L, HOST, MarshintineSky.S_SKYROOT_PLANKS});
            else if (edge || v == 9) out.add(new int[]{L, 57, 0});
            else { out.add(new int[]{L, MarshintineSky.WATER, 0}); out.add(new int[]{-1, MarshintineSky.WATER, 0}); out.add(new int[]{-2, 57, 0}); }
        }
        // a stepping-stone path from the door
        if (u == 3 && (v == 7 || v == 8)) out.add(new int[]{L, HOST, MarshintineSky.S_SKY_BRICK});
        return out;
    }

    /** Builds the farmsteads of these isles that fall in this chunk, and hangs glowvines under every isle. */
    public static void apply(InfiniteChunkWorld.Chunk ch, long seed, List<MarshintineSky.Isle> isles) {
        if (!on()) return;
        int cx0 = ch.cx * 16, cz0 = ch.cz * 16;
        for (MarshintineSky.Isle i : isles) {
            vines(ch, seed, i);
            Farm f = farm(i);
            if (f == null || f.x1() + 1 < cx0 || f.x0() - 1 > cx0 + 15 || f.z1() + 1 < cz0 || f.z0() - 1 > cz0 + 15) continue;
            for (int x = Math.max(cx0, f.x0() - 1); x <= Math.min(cx0 + 15, f.x1() + 1); x++)
                for (int z = Math.max(cz0, f.z0() - 1); z <= Math.min(cz0 + 15, f.z1() + 1); z++) {
                    int u = x - f.x0(), v = z - f.z0();
                    boolean inside = u >= 0 && u < W && v >= 0 && v < D;
                    // level the ground: dirt up to the level, grass on top, clear air above
                    for (int y = f.level() - 3; y < f.level(); y++) { int id = ch.get(x - cx0, y, z - cz0) & 0xFF; if (id == 0 || !inside) { if (id == 0) put(ch, x, y, z, MarshintineFarm.DIRT, 0); } else if (inside) put(ch, x, y, z, MarshintineFarm.DIRT, 0); }
                    put(ch, x, f.level(), z, MarshintineFarm.GRASS, 0);
                    for (int y = f.level() + 1; y <= f.level() + 14; y++) put(ch, x, y, z, 0, 0);
                    if (!inside) continue;
                    for (int[] b : plan(f, seed, u, v)) put(ch, x, f.level() + b[0], z, b[1], b[2]);
                }
            int[] c = f.chest();
            if (c[0] >= cx0 && c[0] <= cx0 + 15 && c[2] >= cz0 && c[2] <= cz0 + 15) MarshintineLootEngine.registerLootChest(c[0], c[1], c[2], LOOT);
        }
    }

    /** Glowvines: a few columns under each isle trail two to six blocks of vine, about a third of it ripe. */
    static void vines(InfiniteChunkWorld.Chunk ch, long seed, MarshintineSky.Isle i) {
        int cx0 = ch.cx * 16, cz0 = ch.cz * 16, r = i.r() + 2;
        if (i.x() + r < cx0 || i.x() - r > cx0 + 15 || i.z() + r < cz0 || i.z() - r > cz0 + 15) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cx0 + lx, z = cz0 + lz;
            long h = MarshintineSky.hash(seed ^ 0x6A0L, x, 7, z);
            if (MarshintineSky.unit(h) >= 0.035) continue;
            int[] col = MarshintineSky.column(i, x, z);
            if (col == null || col[1] - col[0] < 3) continue;
            int len = 2 + (int) (MarshintineSky.unit(MarshintineSky.mix(h)) * 5);
            for (int k = 1; k <= len; k++) {
                int y = col[0] - k;
                if (y < InfiniteChunkWorld.MIN_Y || (ch.get(lx, y, lz) & 0xFF) != 0) break;
                boolean ripe = MarshintineSky.unit(MarshintineSky.mix(h + k)) < 0.35;
                ch.set(lx, y, lz, (byte) FLOWER); ch.setMeta(lx, y, lz, ripe ? F_VINE_RIPE : F_VINE);
            }
        }
    }

    // ------------------------------------------------------------------ art

    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    /** Sky crop sprites: bloomgrain (kind 4), sky carrots (5), melon stems (6), four stages each. */
    public static int[] crop16(int kind, int stage) {
        int[] t = new int[256];
        int g = 0xFF5FA046, gd = 0xFF3C7A2E;
        if (kind == MarshintineFarm.BLOOM) {   // pale stalks with blossom heads, white-pink when ripe
            int h = new int[]{4, 8, 11, 14}[stage];
            int[] xs = {3, 6, 9, 12};
            for (int s = 0; s < xs.length; s++) {
                int hh = h - (s % 2);
                for (int k = 0; k < hh; k++) px(t, xs[s] + (k > hh / 2 ? (s % 2 == 0 ? 1 : -1) : 0), 15 - k, k % 3 == 0 ? gd : g);
                if (stage >= 2) {
                    int tx = xs[s] + (s % 2 == 0 ? 1 : -1), ty = 16 - hh;
                    int petal = stage == 3 ? 0xFFF7D9EC : 0xFFD6E8B8, core = stage == 3 ? 0xFFF4C24A : 0xFFB8D890;
                    px(t, tx, ty - 1, petal); px(t, tx - 1, ty, petal); px(t, tx + 1, ty, petal); px(t, tx, ty + 1, petal); px(t, tx, ty, core);
                }
            }
        } else if (kind == MarshintineFarm.SKYCARROT) {   // feathery fronds; an orange shoulder when ripe
            int h = new int[]{3, 6, 9, 11}[stage];
            for (int f = -2; f <= 2; f++) for (int k = 0; k < h - Math.abs(f); k++) { int x = 7 + f * 2 + (k > 3 ? f : 0) / 2; px(t, x, 14 - k, (k + f) % 2 == 0 ? g : 0xFF86C266); if (k % 2 == 1) { px(t, x - 1, 14 - k, 0xFF86C266); px(t, x + 1, 14 - k, gd); } }
            if (stage >= 2) for (int x = 6; x <= 9; x++) px(t, x, 15, stage == 3 ? 0xFFF08A2E : 0xFFD8A050);
            if (stage == 3) { px(t, 7, 14, 0xFFF4A24A); px(t, 8, 14, 0xFFE0782A); }
        } else {   // the melon stem: a striped vine with round leaves, then a yellow flower
            int h = new int[]{4, 7, 10, 12}[stage];
            for (int k = 0; k < h; k++) px(t, 7 + (int) Math.round(Math.sin(k * 0.8) * 1.4), 15 - k, stage == 3 ? 0xFF7E8A34 : 0xFF5E9A3A);
            if (stage >= 1) for (int s = 0; s < (stage >= 2 ? 3 : 1); s++) {
                int ly = 13 - s * 3, lxc = 7 + (s % 2 == 0 ? 3 : -3);
                for (int yy = -1; yy <= 1; yy++) for (int xx = -1; xx <= 1; xx++) px(t, lxc + xx, ly + yy, (xx + yy) % 2 == 0 ? 0xFF6EAE48 : gd);
            }
            if (stage == 2) { px(t, 7, 15 - h, 0xFFF4E04A); px(t, 6, 15 - h, 0xFFE8C83A); px(t, 8, 15 - h, 0xFFE8C83A); }
        }
        return t;
    }

    static int[] melonSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean stripe = ((x + (y / 5)) % 4) < 2;
            int h = MarshintineOldKeeps.grain(x, y, 0x3E1) & 15;
            int c = stripe ? 0xFF2E6A24 : 0xFF5E9E3A;
            if (h > 13) c = 0xFF7DBA4E;
            t[y * 16 + x] = c;
        }
        return t;
    }
    static int[] melonTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            int c = ((int) (Math.atan2(y - 7.5, x - 7.5) * 4 / Math.PI + 8)) % 2 == 0 ? 0xFF3C7A2E : 0xFF5E9E3A;
            if (d < 2) c = 0xFF6B5A2A;   // the stalk scar
            t[y * 16 + x] = c;
        }
        return t;
    }
    static int[] vine16(boolean ripe) {
        int[] t = new int[256];
        for (int s = 0; s < 2; s++) {
            int x0 = 5 + s * 5;
            for (int y = 0; y < 16; y++) {
                int x = x0 + (int) Math.round(Math.sin(y * 0.6 + s) * 1.2);
                px(t, x, y, (y + s) % 3 == 0 ? 0xFF3E7A2E : 0xFF5C9A3E);
                if (y % 4 == s * 2) { px(t, x + 1, y, 0xFF7DBA4E); px(t, x + 2, y + 1, 0xFF5C9A3E); }
            }
        }
        if (ripe) { int[][] b = {{4, 3}, {11, 6}, {6, 9}, {10, 12}, {5, 14}}; for (int[] q : b) { px(t, q[0], q[1], 0xFFFFC84A); px(t, q[0] + 1, q[1], 0xFFF29A2A); px(t, q[0], q[1] + 1, 0xFFF29A2A); px(t, q[0] + 1, q[1] + 1, 0xFFFFE89A); } }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int k = 0; k < 3; k++) for (int s = 0; s < 4; s++) MarshintinePumpkins.put(sheet, w, cell, T_CROP + k * 4 + s, crop16(MarshintineFarm.BLOOM + k, s));
        MarshintinePumpkins.put(sheet, w, cell, T_MELON_SIDE, melonSide16());
        MarshintinePumpkins.put(sheet, w, cell, T_MELON_TOP, melonTop16());
        MarshintinePumpkins.put(sheet, w, cell, T_VINE, vine16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_VINE_RIPE, vine16(true));
    }

    static void oval(int[] t, double cx, double cy, double rx, double ry, int c, int shade) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { double dx = (x - cx) / rx, dy = (y - cy) / ry; if (dx * dx + dy * dy <= 1) t[y * 16 + x] = dx + dy > 0.6 ? shade : c; }
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case BLOOM_SEEDS -> { int[][] at = {{4, 6}, {8, 4}, {11, 8}, {6, 10}, {10, 12}}; for (int[] q : at) { px(t, q[0], q[1], 0xFFF2D6E6); px(t, q[0] + 1, q[1], 0xFFD8A8C4); px(t, q[0], q[1] + 1, 0xFFC890B0); } }
            case BLOOMGRAIN -> { for (int k = 0; k < 3; k++) { int x = 5 + k * 3; for (int y = 6; y < 15; y++) px(t, x, y, 0xFF8CB45A); for (int y = 2; y < 7; y++) { px(t, x - 1, y, 0xFFF7D9EC); px(t, x, y, 0xFFF4C24A); px(t, x + 1, y, 0xFFF7D9EC); } } }
            case BLOOMER_BREAD -> { oval(t, 7.5, 9, 6.5, 4, 0xFFD89A52, 0xFFB0763A); for (int x = 3; x <= 12; x += 3) { px(t, x, 7, 0xFFF4D8A0); px(t, x + 1, 8, 0xFFF4D8A0); } px(t, 6, 6, 0xFFF7D9EC); px(t, 9, 6, 0xFFF7D9EC); }
            case SKY_CARROT, GOLDEN_CARROT -> { boolean gold = id == GOLDEN_CARROT; int c = gold ? 0xFFF4C842 : 0xFFF08A2E, s = gold ? 0xFFC8962A : 0xFFC0601E; for (int k = 0; k < 10; k++) { int x = 4 + k, y = 12 - k; px(t, x, y, c); px(t, x - 1, y, c); if (k < 7) px(t, x, y + 1, s); } for (int k = 0; k < 4; k++) { px(t, 13 + (k % 2), 1 + k, 0xFF5FA046); px(t, 12, 2 + k, 0xFF3C7A2E); } if (gold) { px(t, 6, 9, 0xFFFFF4B0); px(t, 9, 6, 0xFFFFF4B0); } }
            case MELON_SEEDS -> { int[][] at = {{4, 5}, {9, 4}, {11, 9}, {5, 10}, {8, 12}}; for (int[] q : at) { px(t, q[0], q[1], 0xFF2A2018); px(t, q[0] + 1, q[1], 0xFF4A3A2A); } }
            case MELON_SLICE -> { for (int y = 4; y < 14; y++) for (int x = 2; x < 14; x++) { double d = Math.hypot(x - 7.5, y - 13.5); if (d > 9 || y > 13) continue; t[y * 16 + x] = d > 8 ? 0xFF2E6A24 : d > 7 ? 0xFFD8EAA0 : 0xFFE8505A; } int[][] sd = {{6, 9}, {9, 8}, {7, 11}, {10, 11}}; for (int[] q : sd) px(t, q[0], q[1], 0xFF2A2018); }
            case MELON -> { int[] s = melonSide16(); for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) if (Math.hypot(x - 7.5, y - 7.5) < 6.2) t[y * 16 + x] = s[y * 16 + x]; }
            case GLOW_BERRIES -> { int[][] b = {{5, 6}, {9, 5}, {7, 9}, {11, 9}, {4, 11}}; for (int y = 1; y < 6; y++) px(t, 8, y, 0xFF5C9A3E); for (int[] q : b) { px(t, q[0], q[1], 0xFFFFC84A); px(t, q[0] + 1, q[1], 0xFFF29A2A); px(t, q[0], q[1] + 1, 0xFFF29A2A); px(t, q[0] + 1, q[1] + 1, 0xFFFFE89A); } }
            default -> { return null; }
        }
        return t;
    }
}
