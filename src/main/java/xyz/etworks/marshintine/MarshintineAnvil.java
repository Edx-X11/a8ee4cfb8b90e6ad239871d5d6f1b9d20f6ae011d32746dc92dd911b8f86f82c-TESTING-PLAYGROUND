package xyz.etworks.marshintine;

import java.util.Map;

/**
 * v0.1.92 The Anvil and the Book: the Highland Anvil, repair shards and the enchanted book.
 *
 * <p>The anvil has two places to lay things and a third to take the work from. What it can do:</p>
 * <ul>
 *   <li><b>A tool and repair shards:</b> each shard mends a quarter of a new tool, broken ones too; a level a shard.</li>
 *   <li><b>An item and an enchanted book:</b> the book's enchantments that fit go onto the item; levels as they add up.</li>
 *   <li><b>Two books:</b> one book holding both, for half the cost.</li>
 *   <li><b>Two of the same tool:</b> one, with both tools' uses and enchantments, for two levels more.</li>
 * </ul>
 * <p>Equal levels of one enchantment join one higher (two Sharpness IIs make a III). A job dearer than
 * {@link MarshintineEnchants#TOO_COSTLY} levels is too costly to do. Creative players pay nothing.</p>
 */
public final class MarshintineAnvil {
    private MarshintineAnvil() {}

    public static final int BOOK = MarshintineEnchants.BOOK, REPAIR_SHARD = 524, ANVIL = 525;
    public static final int S_ANVIL = 89, T_ANVIL_TOP = 162, T_ANVIL_SIDE = 163;
    /** A shard mends this share of a new tool. */
    public static final int SHARD_PARTS = 4;

    /** The work on the anvil: what comes out, its cost, and how many of each input it takes. Null when nothing can be done. */
    public record Work(int id, int count, int tag, int cost, int takeLeft, int takeRight, String note) {
        public boolean tooCostly() { return cost > MarshintineEnchants.TOO_COSTLY; }
    }

    public static Work work(int lid, int lcount, int ltag, int rid, int rcount, int rtag) {
        lid &= 0xFFFF; rid &= 0xFFFF;
        if (lid == 0 || lcount <= 0 || rid == 0 || rcount <= 0) return null;
        // --- repair shards
        if (rid == REPAIR_SHARD) {
            if (!MarshintineToolWear.wears(lid)) return null;
            int m = MarshintineToolWear.max(lid), worn = MarshintineToolWear.wear(ltag);
            if (worn <= 0) return null;
            int per = Math.max(1, (m + SHARD_PARTS - 1) / SHARD_PARTS);
            int shards = Math.min(rcount, (worn + per - 1) / per);
            int left = MarshintineToolWear.withWear(ltag, Math.max(0, worn - shards * per));
            return new Work(lid, 1, left, shards, 1, shards, shards == 1 ? "1 SHARD" : shards + " SHARDS");
        }
        // --- v0.1.145 an enchanted scroll onto an item or a book, or two scrolls
        if (MarshintineEnchantedScrolls.is(rid)) return MarshintineEnchantedScrolls.work(lid, lcount, ltag, rid, rcount, rtag);
        // --- a book onto an item, or two books
        if (rid == BOOK) {
            Map<Integer, Integer> add = MarshintineEnchants.of(rtag);
            if (add.isEmpty()) return null;
            if (lid != BOOK && !MarshintineEnchants.enchantable(lid)) return null;
            MarshintineEnchants.Join j = MarshintineEnchants.join(lid, MarshintineEnchants.of(ltag), add);
            if (j.cost() <= 0) return new Work(0, 0, 0, 0, 0, 0, j.skipped() > 0 ? "NOTHING ON THAT BOOK FITS" : "NOTHING TO ADD");
            int cost = lid == BOOK ? Math.max(1, (j.cost() + 1) / 2) : j.cost();
            return new Work(lid, 1, MarshintineEnchants.withSet(ltag, j.result()), cost, 1, 1, j.skipped() > 0 ? "SOME OF IT WON'T FIT" : "");
        }
        // --- two of the same tool
        if (rid == lid && MarshintineToolWear.wears(lid)) {
            int m = MarshintineToolWear.max(lid);
            int leftover = MarshintineToolWear.left(lid, ltag) + MarshintineToolWear.left(lid, rtag) + Math.max(1, m * 12 / 100);
            int worn = Math.max(0, m - leftover);
            MarshintineEnchants.Join j = MarshintineEnchants.join(lid, MarshintineEnchants.of(ltag), MarshintineEnchants.of(rtag));
            if (MarshintineToolWear.wear(ltag) == 0 && j.cost() == 0) return null;   // nothing to gain
            int tag = MarshintineToolWear.withWear(MarshintineEnchants.withSet(ltag, j.result()), worn);
            return new Work(lid, 1, tag, 2 + j.cost(), 1, 1, "");
        }
        return null;
    }

    /** Whether the player can pay (creative and spectator always can). */
    public static boolean canPay(Work w) {
        if (w == null || w.id() == 0 || w.tooCostly()) return false;
        return MarshintineToolWear.exempt.getAsBoolean() || MarshintineExperience.level >= w.cost();
    }

    /** Takes the levels; false when they aren't there. */
    public static boolean pay(Work w) {
        if (!canPay(w)) return false;
        if (!MarshintineToolWear.exempt.getAsBoolean()) MarshintineExperience.spend(w.cost());
        return true;
    }

    // ------------------------------------------------------------------ recipes

    /** Repair shards: a cobalt ingot over Highland Slate makes two. The anvil: three ingots, one, then three slate. */
    public static int[] recipe(int[] p, int h, int w) {
        final int INGOT = 85, SLATE = 3;
        if (h == 2 && w == 1 && p[0] == INGOT && p[1] == SLATE) return new int[]{REPAIR_SHARD, 2};
        if (h == 3 && w == 3) {
            int[] want = {INGOT, INGOT, INGOT, 0, INGOT, 0, SLATE, SLATE, SLATE};
            for (int i = 0; i < 9; i++) if (p[i] != want[i]) return null;
            return new int[]{ANVIL, 1};
        }
        return null;
    }

    // ------------------------------------------------------------------ the block

    public static int[] cubeTile(int meta, int dir) { return meta == S_ANVIL ? MarshintineAtlasExt.tile(dir <= 1 ? T_ANVIL_TOP : T_ANVIL_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_ANVIL ? ANVIL : 0; }
    public static boolean isAnvil(int id, int meta) { return (id & 0xFF) == MarshintineStates114.STONE_HOST && meta == S_ANVIL; }

    static int iron(int x, int y, int k) {   // dark worked iron, a little hammered
        int h = (x * 73 + y * 151 + k * 29) & 15;
        int v = 0x3A + (h < 3 ? 10 : h > 12 ? -8 : 0);
        return 0xFF000000 | (v << 16) | ((v + 2) << 8) | (v + 8);
    }

    static int[] anvilTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean face = y >= 3 && y <= 12;
            t[y * 16 + x] = face ? iron(x, y, 1) : 0xFF1C1B20;
            if (face && (y == 3 || y == 12)) t[y * 16 + x] = 0xFF7A7C88;   // the worn edges catch the light
        }
        for (int x = 4; x < 12; x++) t[7 * 16 + x] = 0xFF8C8E9A;   // a bright scuff down the face
        return t;
    }

    static int[] anvilSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = 0xFF16151A;
            if (y <= 4) c = iron(x, y, 2);   // the face and horn
            else if (y <= 10 && x >= 5 && x <= 10) c = iron(x, y, 3);   // the waist
            else if (y >= 11 && x >= 2 && x <= 13) c = iron(x, y, 4);   // the foot
            if (y == 0 && c != 0xFF16151A) c = 0xFF80828E;
            t[y * 16 + x] = c;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_ANVIL_TOP, anvilTop16());
        MarshintinePumpkins.put(sheet, w, cell, T_ANVIL_SIDE, anvilSide16());
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == ANVIL) {   // an anvil seen side on: face, waist, foot
            for (int y = 3; y < 14; y++) for (int x = 1; x < 15; x++) {
                boolean face = y >= 3 && y <= 6 && (x >= 2 || y >= 4);
                boolean horn = y >= 3 && y <= 5 && x <= 3;
                boolean waist = y >= 7 && y <= 10 && x >= 5 && x <= 10;
                boolean foot = y >= 11 && y <= 13 && x >= 3 && x <= 12;
                if (face || horn || waist || foot) t[y * 16 + x] = y == 3 ? 0xFF9A9CA8 : iron(x, y, 5);
            }
            return t;
        }
        if (id == REPAIR_SHARD) {   // a bright wedge of cobalt with a slate back
            for (int y = 3; y < 14; y++) for (int x = 3; x < 13; x++) {
                int edge = Math.abs(x - 8) + Math.abs(y - 8);
                if (edge > 6) continue;
                t[y * 16 + x] = edge == 6 ? 0xFF2A3346 : (x + y) % 4 == 0 ? 0xFFE6F0FF : x < 8 ? 0xFF6FA0E8 : 0xFF3F6CB8;
            }
            return t;
        }
        if (id == BOOK) {   // a book bound in violet, with a gold clasp and a glow
            for (int y = 2; y < 14; y++) for (int x = 3; x < 13; x++) {
                int c = x == 3 ? 0xFF3A1650 : y == 2 || y == 13 ? 0xFF2A1040 : 0xFF7A2E9A;
                if (x >= 4 && x <= 11 && y >= 4 && y <= 11 && (x + y) % 5 == 0) c = 0xFFE8B8FF;
                t[y * 16 + x] = c;
            }
            for (int y = 7; y < 9; y++) for (int x = 11; x < 14; x++) t[y * 16 + x] = 0xFFF2C658;
            for (int x = 4; x < 12; x++) t[13 * 16 + x] = 0xFFE8E0D0;   // the pages' edge
            return t;
        }
        return null;
    }
}
