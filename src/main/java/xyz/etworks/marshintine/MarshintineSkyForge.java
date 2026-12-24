package xyz.etworks.marshintine;

/**
 * v0.1.108 The Sky Forge: the Eonfolk's forge, which tempers weapons and tools with sky ore.
 *
 * <p>Lay a weapon or tool on the left and sky ore on the right. Each temper raises its <b>Skyforged</b> rank by one, up
 * to V: ranks I to III take Zephyrite (2, 4, 6), ranks IV and V take Sunshard (3, 6), and every rank costs two
 * experience levels a rank. Each rank adds 1 to the blow a weapon or tool strikes (and to a longbow's arrows), and
 * makes a digging tool dig 6% faster. The rank is kept as the enchantment {@link MarshintineEnchants#SKYFORGED}, so it
 * stays with the item, joins at the anvil and shows in its tooltip.</p>
 *
 * <p>Craft: Sky Brick, Sunshard, Sky Brick / Zephyrite, Highland Anvil, Zephyrite / three Sky Brick.</p>
 */
public final class MarshintineSkyForge {
    private MarshintineSkyForge() { }

    public static final int S_FORGE = 112, T_FORGE_TOP = 189, T_FORGE_SIDE = 190, SKY_FORGE = 556;
    public static final int MAX_RANK = 5;

    /** The ore a rank takes. */
    public static int oreFor(int rank) { return rank <= 3 ? MarshintineSky.ZEPHYRITE : MarshintineSky.SUNSHARD; }
    /** How much of it. */
    public static int oreCount(int rank) { return rank <= 3 ? 2 * rank : 3 * (rank - 3); }
    /** The levels a rank costs. */
    public static int levels(int rank) { return 2 * rank; }

    public static int rank(int tag) { return MarshintineEnchants.level(tag, MarshintineEnchants.SKYFORGED); }

    /** Whether the forge takes this item. */
    public static boolean forgeable(int id) { return (id & 0xFFFF) != MarshintineEnchants.BOOK && MarshintineEnchants.fits(MarshintineEnchants.SKYFORGED, id); }

    static final String[] ORDINAL = {"", "I", "II", "III", "IV", "V"};

    /** The forge's work, in the anvil's terms; null when nothing is laid, or a note-only work when it can't be done. */
    public static MarshintineAnvil.Work work(int lid, int lcount, int ltag, int rid, int rcount, int rtag) {
        lid &= 0xFFFF; rid &= 0xFFFF;
        if (lid == 0 || lcount <= 0) return null;
        if (!forgeable(lid)) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "THE FORGE TAKES WEAPONS AND TOOLS");
        int now = rank(ltag);
        if (now >= MAX_RANK) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "SKYFORGED V: AS STRONG AS IT CAN BE");
        int next = now + 1, ore = oreFor(next), need = oreCount(next);
        String want = need + " " + (ore == MarshintineSky.ZEPHYRITE ? "ZEPHYRITE" : "SUNSHARD");
        if (rid == 0 || rcount <= 0) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "RANK " + ORDINAL[next] + " NEEDS " + want);
        if (rid != ore) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "RANK " + ORDINAL[next] + " NEEDS " + want);
        if (rcount < need) return new MarshintineAnvil.Work(0, 0, 0, 0, 0, 0, "RANK " + ORDINAL[next] + " NEEDS " + want + " (" + rcount + " LAID)");
        java.util.Map<Integer, Integer> set = new java.util.LinkedHashMap<>(MarshintineEnchants.of(ltag));
        set.put(MarshintineEnchants.SKYFORGED, next);
        return new MarshintineAnvil.Work(lid, 1, MarshintineEnchants.withSet(ltag, set), levels(next), 1, need, "TO SKYFORGED " + ORDINAL[next]);
    }

    /** The extra blow: 1 a rank. */
    public static float bonus(int tag) { return rank(tag); }

    /** A digging tool's speed: 6% faster a rank. */
    public static float digScale(int tag) { return 1f + 0.06f * rank(tag); }

    /** Sky Brick, Sunshard, Sky Brick / Zephyrite, Highland Anvil, Zephyrite / three Sky Brick. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        final int B = MarshintineSky.SKY_BRICK, Z = MarshintineSky.ZEPHYRITE, S = MarshintineSky.SUNSHARD, A = MarshintineAnvil.ANVIL;
        int[] want = {B, S, B, Z, A, Z, B, B, B};
        for (int i = 0; i < 9; i++) if (p[i] != want[i]) return null;
        return new int[]{SKY_FORGE, 1};
    }

    // ------------------------------------------------------------------ the block

    public static boolean isForge(int id, int meta) { return (id & 0xFF) == MarshintineStates114.STONE_HOST && meta == S_FORGE; }
    public static int[] cubeTile(int meta, int dir) { return meta == S_FORGE ? MarshintineAtlasExt.tile(dir <= 1 ? T_FORGE_TOP : T_FORGE_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_FORGE ? SKY_FORGE : 0; }

    static int brick(int x, int y, int salt) {   // pale Sky Brick, gold mortar
        boolean mortarRow = y % 4 == 3, mortarCol = ((x + (y / 4 % 2) * 4) % 8) == 7;
        if (mortarRow || mortarCol) return 0xFFC9A24A;
        int h = MarshintineOldKeeps.grain(x, y, salt) & 15;
        int v = 0xD6 + (h < 3 ? -14 : h > 12 ? 8 : 0);
        return 0xFF000000 | (v << 16) | ((v + 2) << 8) | Math.min(255, v + 12);
    }

    static int[] top16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int dx = x * 2 - 15, dy = y * 2 - 15, r2 = dx * dx + dy * dy;
            int c = brick(x, y, 91);
            if (r2 < 100) c = 0xFF2A2F44;                                   // the hearth's dark rim
            if (r2 < 64) c = ((x + y) & 1) == 0 ? 0xFFFFD866 : 0xFFF2A33A;  // the Sunshard fire
            if (r2 < 16) c = 0xFFFFF4C8;                                    // white-hot heart
            if (x == 0 || y == 0 || x == 15 || y == 15) c = 0xFF8A7A4E;
            t[y * 16 + x] = c;
        }
        return t;
    }

    static int[] side16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = brick(x, y, 92);
            if (y == 3 || y == 4) c = (x & 1) == 0 ? 0xFF3E8CF0 : 0xFFBFE4FF;   // a Zephyrite band
            if (y >= 8 && y <= 13 && x >= 5 && x <= 10) c = y == 8 || x == 5 || x == 10 ? 0xFF2A2F44 : (((x * 3 + y) % 4) == 0 ? 0xFFFFE28A : 0xFFF08A2A);   // the fire mouth
            if (y == 15) c = 0xFF8A7A4E;
            t[y * 16 + x] = c;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_FORGE_TOP, top16());
        MarshintinePumpkins.put(sheet, w, cell, T_FORGE_SIDE, side16());
    }

    public static int[] icon16(int id) {
        if (id != SKY_FORGE) return null;
        int[] t = new int[256], s = side16();
        for (int y = 2; y < 15; y++) for (int x = 2; x < 14; x++) t[y * 16 + x] = s[((y - 2) * 16 / 13) * 16 + ((x - 2) * 16 / 12)];
        for (int x = 4; x < 12; x++) t[16 + x] = (x & 1) == 0 ? 0xFFFFD866 : 0xFFF2A33A;   // flames over the top
        for (int x = 6; x < 10; x++) t[x] = 0xFFFFF4C8;
        return t;
    }
}
