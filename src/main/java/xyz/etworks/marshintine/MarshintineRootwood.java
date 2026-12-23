package xyz.etworks.marshintine;

/**
 * v0.1.87 "The Depths Awaken", part six: the rootwood tools.
 *
 * <ul>
 *   <li>Abyss root (the stone of the spires' roots) makes a full tool set in the classic shapes: <b>rootwood</b>
 *   pickaxe, axe, shovel, hoe and sword. Tier 4, speed 8: below the deep metals, but easy to come by once you reach
 *   the roots.</li>
 *   <li><b>The root drinks from the stone.</b> Each block a rootwood tool breaks has a one-in-ten chance to give you
 *   a point of food, and each creature the rootwood sword finishes off gives you two. A climber can live off the
 *   rock.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineRootwood {
    private MarshintineRootwood() {}

    public static final int ROOTWOOD_PICKAXE = 510, ROOTWOOD_AXE = 511, ROOTWOOD_SHOVEL = 512, ROOTWOOD_HOE = 513, ROOTWOOD_SWORD = 514;
    public static final int FEED_ONE_IN = 10, SWORD_FEED = 2;

    public static boolean isRootwood(int id) { return id >= ROOTWOOD_PICKAXE && id <= ROOTWOOD_SWORD; }

    /** Food a block break gives: one point, one time in ten, with a digging rootwood tool. */
    public static int feedOnBreak(int tool, java.util.Random rng) { return isRootwood(tool) && tool != ROOTWOOD_SWORD && rng.nextInt(FEED_ONE_IN) == 0 ? 1 : 0; }
    /** Food a kill gives: two points with the rootwood sword. */
    public static int feedOnKill(int held) { return held == ROOTWOOD_SWORD ? SWORD_FEED : 0; }

    public static int[] icon16(int id) {
        if (!isRootwood(id)) return null;
        int[] t = new int[256];
        int head = 0xFF8A7498, dark = 0xFF4A3A58, moss = 0xFF4AD8B0, wood = 0xFF7A6650;
        int kind = id - ROOTWOOD_PICKAXE;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = dark; } }
                else if (k < 15) { t[y * 16 + x] = k % 4 == 1 ? moss : head; if (y + 1 < 16) t[(y + 1) * 16 + x] = dark; }
            }
            return t;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
        switch (kind) {
            case 0 -> { for (int x = 2; x <= 14; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = x % 5 == 0 ? moss : head; t[(y + 1) * 16 + x] = dark; } }
            case 1 -> { for (int y = 1; y <= 8; y++) for (int x = 8; x <= 14; x++) if (x - 8 <= 8 - y + 1) t[y * 16 + x] = x == 8 ? dark : (x == 11 && y == 4 ? moss : head); }
            case 2 -> { for (int y = 1; y <= 6; y++) for (int x = 9; x <= 14; x++) if (Math.abs(x - 11.5) + Math.abs(y - 3.5) < 3.4) t[y * 16 + x] = x == 12 && y == 2 ? moss : head; }
            default -> { for (int x = 7; x <= 13; x++) { t[2 * 16 + x] = x == 10 ? moss : head; t[3 * 16 + x] = dark; } }
        }
        return t;
    }
}
