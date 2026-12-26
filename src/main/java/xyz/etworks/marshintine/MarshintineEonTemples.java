package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.98 Temples of Eon: marble and gold temples on the Sky's big isles.
 *
 * <p>About one big isle in nine (radius 22 or more, not a mountain, not struck by a star, never the home isle) carries a
 * temple at its middle:</p>
 * <ul>
 *   <li>a three-step platform of Eon Marble, 21 by 15;</li>
 *   <li>a ring of fluted Eon Pillars under a marble band, with Astral Gold blocks at its corners;</li>
 *   <li>a stepped marble roof;</li>
 *   <li>inside, a walled sanctum floored with mosaic: an Astral Gold altar, glowing Sunshard and Zephyrite pillars, and
 *       two chests of temple treasure (astral alloy, Quantum shards, enchanted gear and books).</li>
 * </ul>
 * Only realms generated at version 154 or later get the temples.
 */
public final class MarshintineEonTemples {
    private MarshintineEonTemples() {}

    public static final int VERSION = 154;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14;
    public static final int S_MARBLE = 106, S_PILLAR = 107, S_GOLD_BLOCK = 108, S_MOSAIC = 109;
    public static final int T_MARBLE = 182, T_PILLAR_SIDE = 183, T_PILLAR_TOP = 184, T_GOLD_BLOCK = 185, T_MOSAIC = 186;
    public static final int MARBLE = 550, PILLAR = 551, GOLD_BLOCK = 552, MOSAIC = 553;
    public static final int FIRST_ITEM = MARBLE, LAST_ITEM = MOSAIC;
    public static final String LOOT = "marshintine:temple_of_eon";
    /** Half the platform's length and width (21 x 15). */
    static final int HL = 10, HW = 7, ROOF_TOP = 14;

    static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= VERSION;
    }

    /** A temple: its centre, the level of its lowest step, and which way it runs. */
    public record Temple(int x, int z, int base, boolean alongX, MarshintineSky.Isle isle) { }

    /** The temple on an isle, or null. */
    public static Temple temple(MarshintineSky.Isle i) {
        if (i == null || i.r() < 22 || i.peak() > 0 || (i.x() == 0 && i.z() == 0)) return null;
        long h = MarshintineSky.hash(i.salt(), 31, 17, 3);
        if (MarshintineSky.unit(h) >= 0.11) return null;
        if (MarshintineStarfall.strike(i) != null) return null;
        int[] col = MarshintineSky.column(i, i.x(), i.z());
        if (col == null) return null;
        // stand on the highest ground under the platform, so no step hangs in the air at the middle
        int top = col[1];
        for (int du = -HL; du <= HL; du += 5) for (int dv = -HW; dv <= HW; dv += 7) { int[] c = MarshintineSky.column(i, i.x() + du, i.z() + dv); if (c != null) top = Math.max(top, c[1]); }
        return new Temple(i.x(), i.z(), top + 1, MarshintineSky.unit(MarshintineSky.mix(h + 1)) < 0.5, i);
    }

    private static final ConcurrentHashMap<Long, List<Temple>> CELLS = new ConcurrentHashMap<>();
    private static volatile long cellSeed = Long.MIN_VALUE;
    static List<Temple> cellTemples(long seed, int cx, int cz) {
        if (seed != cellSeed || CELLS.size() > 40000) { CELLS.clear(); cellSeed = seed; }
        return CELLS.computeIfAbsent(((long) cx << 32) ^ (cz & 0xFFFFFFFFL), k -> {
            List<Temple> l = new ArrayList<>();
            for (int layer = 0; layer < MarshintineSky.LAYERS; layer++) { Temple t = temple(MarshintineSky.isle(seed, cx, cz, layer)); if (t != null) l.add(t); }
            return l;
        });
    }

    public static List<Temple> templesNear(long seed, int x0, int z0, int x1, int z1) {
        List<Temple> out = new ArrayList<>();
        int c = MarshintineSky.CELL, m = HL + 2;
        for (int cx = Math.floorDiv(x0 - m - MarshintineSky.CELL, c); cx <= Math.floorDiv(x1 + m + MarshintineSky.CELL, c); cx++)
            for (int cz = Math.floorDiv(z0 - m - MarshintineSky.CELL, c); cz <= Math.floorDiv(z1 + m + MarshintineSky.CELL, c); cz++)
                for (Temple t : cellTemples(seed, cx, cz))
                    if (t.x() + m >= x0 && t.x() - m <= x1 && t.z() + m >= z0 && t.z() - m <= z1) out.add(t);
        return out;
    }

    /** World position of a temple-local cell: u along its length, v across, dy above the lowest step. */
    static int[] at(Temple t, int u, int v, int dy) {
        return t.alongX() ? new int[]{t.x() + u, t.base() + dy, t.z() + v} : new int[]{t.x() + v, t.base() + dy, t.z() + u};
    }

    /** Where the two treasure chests stand. */
    public static List<int[]> chests(Temple t) { return List.of(at(t, 4, -2, 3), at(t, 4, 2, 3)); }

    /** Every block of a temple, as {x, y, z, id, meta} (air included, so it clears what stood there). */
    public static List<int[]> blocks(Temple t) {
        List<int[]> out = new ArrayList<>();
        java.util.function.BiConsumer<int[], int[]> put = (p, b) -> out.add(new int[]{p[0], p[1], p[2], b[0], b[1]});
        int[] air = {0, 0}, marble = {HOST, S_MARBLE}, pillar = {HOST, S_PILLAR}, gold = {HOST, S_GOLD_BLOCK}, mosaic = {HOST, S_MOSAIC};
        for (int u = -HL; u <= HL; u++) for (int v = -HW; v <= HW; v++) {
            // clear the air over the platform (trees and hummocks)
            for (int dy = 0; dy <= ROOF_TOP + 2; dy++) put.accept(at(t, u, v, dy), air);
            // a short marble footing so the platform never hangs over a dip
            for (int dy = -1; dy >= -6; dy--) put.accept(at(t, u, v, dy), new int[]{-1, S_MARBLE});
            int au = Math.abs(u), av = Math.abs(v);
            put.accept(at(t, u, v, 0), marble);
            if (au <= HL - 1 && av <= HW - 1) put.accept(at(t, u, v, 1), marble);
            if (au <= HL - 2 && av <= HW - 2) put.accept(at(t, u, v, 2), au <= 5 && av <= 3 ? mosaic : marble);
        }
        // the colonnade: pillars every other block round the top step
        for (int u = -(HL - 2); u <= HL - 2; u += 2) for (int v : new int[]{-(HW - 2), HW - 2}) for (int dy = 3; dy <= 8; dy++) put.accept(at(t, u, v, dy), pillar);
        for (int v = -(HW - 2); v <= HW - 2; v += 2) for (int u : new int[]{-(HL - 2), HL - 2}) for (int dy = 3; dy <= 8; dy++) put.accept(at(t, u, v, dy), pillar);
        // the band over the pillars, gold at the corners
        for (int u = -(HL - 2); u <= HL - 2; u++) for (int v = -(HW - 2); v <= HW - 2; v++) {
            boolean corner = Math.abs(u) == HL - 2 && Math.abs(v) == HW - 2;
            put.accept(at(t, u, v, 9), corner ? gold : marble);
        }
        // the stepped roof
        for (int k = 0; k <= 4; k++) for (int u = -(HL - 2); u <= HL - 2; u++) for (int v = -(HW - 3 - k); v <= HW - 3 - k; v++) put.accept(at(t, u, v, 10 + k), marble);
        // the sanctum: marble walls with a doorway at the front
        for (int u = -5; u <= 5; u++) for (int v = -3; v <= 3; v++) for (int dy = 3; dy <= 8; dy++) {
            boolean wall = Math.abs(u) == 5 || Math.abs(v) == 3;
            boolean door = u == -5 && Math.abs(v) <= 1 && dy <= 5;
            put.accept(at(t, u, v, dy), wall && !door ? marble : air);
        }
        // inside: the altar, the gem pillars, the chests
        put.accept(at(t, 3, 0, 3), pillar);
        put.accept(at(t, 3, 0, 4), gold);
        for (int v : new int[]{-2, 2}) {
            for (int dy = 3; dy <= 8; dy++) put.accept(at(t, -4, v, dy), new int[]{HOST, dy % 2 == 1 ? MarshintineSky.S_SUNSHARD_ORE : MarshintineSky.S_ZEPHYRITE_ORE});
            put.accept(at(t, 2, v, 3), gold);
        }
        for (int v = -1; v <= 1; v += 2) for (int dy = 5; dy <= 7; dy += 2) put.accept(at(t, 5, v, dy), new int[]{HOST, MarshintineStarfall.S_QUANTUM_ORE});   // glowing stones set in the back wall
        put.accept(at(t, 3, 0, 5), new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE});   // a Sunshard on the altar
        for (int[] c : chests(t)) out.add(new int[]{c[0], c[1], c[2], CHEST, 0});
        return out;
    }

    /** Builds the temples whose blocks fall in this Sky chunk. */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!on()) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (Temple t : templesNear(seed, x0, z0, x0 + 15, z0 + 15)) {
            for (int[] b : blocks(t)) {
                int lx = b[0] - x0, lz = b[2] - z0;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15 || b[1] < InfiniteChunkWorld.MIN_Y || b[1] >= InfiniteChunkWorld.MAX_Y) continue;
                if (b[3] == -1) {   // footing: only where there is air under the platform
                    if (c.get(lx, b[1], lz) == 0) { c.set(lx, b[1], lz, (byte) HOST); c.setMeta(lx, b[1], lz, b[4]); }
                    continue;
                }
                c.set(lx, b[1], lz, (byte) b[3]); c.setMeta(lx, b[1], lz, b[4]);
            }
            for (int[] ch : chests(t)) if (ch[0] >= x0 && ch[0] <= x0 + 15 && ch[2] >= z0 && ch[2] <= z0 + 15) MarshintineLootEngine.registerLootChest(ch[0], ch[1], ch[2], LOOT);
        }
    }

    /** Temple treasure is pristine: tools and armour carry two or three good enchantments, and no wear. */
    public static void dressLoot(int[] ids, int[] cnts, int[] tags, Random rng) {
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            if (id == 0) continue;
            if (id == MarshintineEnchants.BOOK) { tags[i] = MarshintineEnchants.withSet(0, MarshintineEnchants.rollBook(2, rng)); continue; }
            if (!MarshintineEnchants.enchantable(id)) continue;
            Map<Integer, Integer> set = new LinkedHashMap<>();
            int want = 2 + rng.nextInt(2);
            for (int tries = 0; tries < 12 && set.size() < want; tries++) {
                MarshintineEnchants.Ench e = MarshintineEnchants.ALL[rng.nextInt(MarshintineEnchants.ALL.length)];
                if (MarshintineEnchants.relic(e.id()) || MarshintineCurses.curse(e.id()) || !MarshintineEnchants.fits(e.id(), id)) continue;   /* v0.1.107 relics come only from the Sky relic dressing */
                boolean clash = false; for (int k : set.keySet()) clash |= MarshintineEnchants.conflict(k, e.id());
                if (!clash) set.put(e.id(), Math.max(1, e.maxLevel() - rng.nextInt(2)));
            }
            if (!set.isEmpty()) tags[i] = MarshintineEnchants.withSet(0, set);
        }
    }

    // ------------------------------------------------------------------ blocks

    public static boolean is(int meta) { return meta >= S_MARBLE && meta <= S_MOSAIC; }

    public static int[] cubeTile(int meta, int dir) {
        int t = switch (meta) {
            case S_MARBLE -> T_MARBLE; case S_PILLAR -> dir <= 1 ? T_PILLAR_TOP : T_PILLAR_SIDE; case S_GOLD_BLOCK -> T_GOLD_BLOCK; case S_MOSAIC -> T_MOSAIC; default -> -1;
        };
        return t < 0 ? null : MarshintineAtlasExt.tile(t);
    }

    public static int dropFor(int meta) {
        return switch (meta) { case S_MARBLE -> MARBLE; case S_PILLAR -> PILLAR; case S_GOLD_BLOCK -> GOLD_BLOCK; case S_MOSAIC -> MOSAIC; default -> 0; };
    }

    /** Marble digs with any pickaxe; the gold block needs iron. */
    public static int requiredTier(int meta) { return meta == S_GOLD_BLOCK ? 3 : 1; }

    /**
     * Four Smooth Stone and an Astral Gold make four Eon Marble; three marble in a column make two pillars; four marble
     * and a Zephyrite make four mosaic; nine Astral Gold make a block, and a block breaks back into nine.
     */
    public static int[] recipe(int[] p, int h, int w) {
        int smooth = 0, gold = 0, marble = 0, zeph = 0, goldBlock = 0, other = 0, n = 0;
        for (int v : p) {
            if (v == 0) continue; n++;
            if (v == 25) smooth++; else if (v == MarshintineStarfall.ASTRAL_GOLD) gold++; else if (v == MARBLE) marble++;
            else if (v == MarshintineSky.ZEPHYRITE) zeph++; else if (v == GOLD_BLOCK) goldBlock++; else other++;
        }
        if (other > 0) return null;
        if (smooth == 4 && gold == 1 && n == 5) return new int[]{MARBLE, 4};
        if (marble == 4 && zeph == 1 && n == 5) return new int[]{MOSAIC, 4};
        if (gold == 9 && n == 9) return new int[]{GOLD_BLOCK, 1};
        if (goldBlock == 1 && n == 1) return new int[]{MarshintineStarfall.ASTRAL_GOLD, 9};
        if (h == 3 && w == 1 && marble == 3 && n == 3) return new int[]{PILLAR, 2};
        return null;
    }

    // ------------------------------------------------------------------ art

    static int px(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int col(int base, int g, int spread) { return MarshintineSky.col(base, g, spread); }

    /** White marble with a few soft grey and gold veins. */
    static int[] marble() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 71), v = col(0xF0EEE8, g, 3);
            double vein = Math.sin(x * 0.55 + y * 0.9 + Math.sin(y * 0.7) * 1.6);
            if (Math.abs(vein) < 0.08) v = 0xFFD8C890;            // gold thread
            else if (Math.abs(vein - 0.6) < 0.07) v = 0xFFC8C8CC; // grey vein
            t[y * 16 + x] = v;
        }
        return t;
    }
    static int[] pillarSide() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 72), f = x % 4;
            int v = f == 0 ? col(0xC8C4BC, g, 3) : f == 2 ? col(0xFAF8F2, g, 2) : col(0xE8E6E0, g, 3);   // fluting
            t[y * 16 + x] = v;
        }
        return t;
    }
    static int[] pillarTop() {
        int[] t = marble();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { double d = Math.hypot(x - 7.5, y - 7.5); if (d > 5.6 && d < 6.6) t[y * 16 + x] = 0xFFD8C890; }
        return t;
    }
    static int[] goldBlock() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = px(x, y, 73), v = col(0xF0D272, g, 6);
            if (x == 0 || y == 0) v = 0xFFFFF4C8; else if (x == 15 || y == 15) v = 0xFFB8963A;
            t[y * 16 + x] = v;
        }
        int[][] stars = {{4, 4}, {11, 5}, {7, 10}, {12, 12}, {3, 12}};
        for (int[] s : stars) { t[s[1] * 16 + s[0]] = 0xFFFFFFFF; for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) t[(s[1] + o[1]) * 16 + s[0] + o[0]] = 0xFFFFF8E0; }
        return t;
    }
    static int[] mosaic() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int cx = x / 4, cy = y / 4, g = px(x, y, 74);
            boolean grout = x % 4 == 3 || y % 4 == 3;
            int tile = (cx + cy) % 2 == 0 ? 0x3E7CD8 : 0xF0EEE8;
            if ((cx == 1 || cx == 2) && (cy == 1 || cy == 2)) tile = 0xE6C060;   // a gold centre
            t[y * 16 + x] = grout ? 0xFFB8B4AA : col(tile, g, 4);
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_MARBLE, marble());
        MarshintinePumpkins.put(sheet, w, cell, T_PILLAR_SIDE, pillarSide());
        MarshintinePumpkins.put(sheet, w, cell, T_PILLAR_TOP, pillarTop());
        MarshintinePumpkins.put(sheet, w, cell, T_GOLD_BLOCK, goldBlock());
        MarshintinePumpkins.put(sheet, w, cell, T_MOSAIC, mosaic());
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case MARBLE -> MarshintineAtlasExt.cube(t, marble(), marble());
            case PILLAR -> MarshintineAtlasExt.cube(t, pillarTop(), pillarSide());
            case GOLD_BLOCK -> MarshintineAtlasExt.cube(t, goldBlock(), goldBlock());
            case MOSAIC -> MarshintineAtlasExt.cube(t, mosaic(), marble());
            default -> { return null; }
        }
        return t;
    }
}
