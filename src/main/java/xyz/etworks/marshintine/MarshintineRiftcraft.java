package xyz.etworks.marshintine;

/**
 * v0.1.80 "The Void Awakens", part two: riftcraft.
 *
 * <p>What the rifts leave behind can be worked. Rift shards make a tool set of their own, and a <b>Rift Anchor</b>.
 *
 * <ul>
 *   <li><b>Rift tools</b> (pickaxe, axe, shovel, hoe, sword; 3, 3, 1, 2 and 2 shards with sticks, the classic shapes).
 *   Tier 5, speed 12, 1900 uses. What the rift pickaxe, axe or shovel digs doesn't fall: it slips through a little
 *   tear straight into your pack (or drops at your feet if the pack is full). A creature struck with the rift sword is
 *   thrown a few blocks away from you through a tear of its own, unless it is one of the great ones.</li>
 *   <li><b>The Rift Anchor</b> (Craft: 4 rift shards round a NeroStone, 4 void scar in the corners). Set it down and
 *   it becomes your anchor in this realm (the last one placed; breaking it lets go). Holding a rift shard, sneak and
 *   use it anywhere in the same world to step back through to the anchor; the shard is spent. Not from the Misty Veil
 *   or the Hollow if the anchor is elsewhere.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineRiftcraft {
    private MarshintineRiftcraft() {}

    public static final int RIFT_PICKAXE = 491, RIFT_AXE = 492, RIFT_SHOVEL = 493, RIFT_HOE = 494, RIFT_SWORD = 495, RIFT_ANCHOR = 496;
    public static final int S_ANCHOR = 84, T_ANCHOR_SIDE = 155, T_ANCHOR_TOP = 156;
    public static final float RECALL_COOLDOWN = 3f;
    public static final double THROW = 4.5;

    public static boolean isPocketTool(int id) { return id == RIFT_PICKAXE || id == RIFT_AXE || id == RIFT_SHOVEL || MarshintineHeartsteel.pockets(id); }   // v0.1.89: and heartsteel
    public static boolean isRiftTool(int id) { return id >= RIFT_PICKAXE && id <= RIFT_SWORD; }

    // ---- the anchor ---------------------------------------------------------------------------------------------------
    /** {x, y, z, dimension} of this realm's anchor, or null. */
    static int[] anchor = null;
    static float cooldown = 0f;

    public static int[] anchor() { return anchor == null ? null : anchor.clone(); }
    public static void reset() { anchor = null; cooldown = 0f; }
    public static void load(int[] a) { anchor = a != null && a.length >= 4 ? a.clone() : null; cooldown = 0f; }
    public static int[] save() { return anchor(); }

    /** A Rift Anchor was set down. */
    public static void placed(int x, int y, int z, int dimension) { anchor = new int[]{x, y, z, dimension}; }
    /** A block was broken: if it was the anchor, it lets go. Returns true when it was. */
    public static boolean broken(int x, int y, int z, int dimension) {
        if (anchor != null && anchor[0] == x && anchor[1] == y && anchor[2] == z && anchor[3] == dimension) { anchor = null; return true; }
        return false;
    }

    public static void tick(float dt) { cooldown = Math.max(0f, cooldown - dt); }

    /**
     * Where a recall would take you, {x, y, z} to stand at (on top of the anchor), or null with the reason in why[0].
     */
    public static double[] recallTo(int dimension, String[] why) { return recallTo(dimension, why, false); }

    /**
     * v0.1.81: carrying a Void Heart (the Rift Warden's) lets the recall cross between worlds. The answer's fourth number
     * is the world the anchor stands in.
     */
    public static double[] recallTo(int dimension, String[] why, boolean heart) {
        if (anchor == null) { why[0] = "YOU HAVE NO RIFT ANCHOR IN THIS REALM. SET ONE DOWN FIRST"; return null; }
        if (anchor[3] != dimension && !heart) { why[0] = "YOUR RIFT ANCHOR IS IN ANOTHER WORLD. ONLY A VOID HEART COULD REACH IT"; return null; }
        if (cooldown > 0f) { why[0] = "THE TEAR HAS NOT CLOSED YET"; return null; }
        cooldown = RECALL_COOLDOWN;
        return new double[]{anchor[0] + 0.5, anchor[1] + 1.0, anchor[2] + 0.5, anchor[3]};
    }

    // ---- the sword ----------------------------------------------------------------------------------------------------
    /** Where a struck creature lands: THROW blocks on from the player, through the creature. */
    public static double[] throwTo(double px, double pz, double mx, double my, double mz) {
        double dx = mx - px, dz = mz - pz, l = Math.max(0.001, Math.hypot(dx, dz));
        return new double[]{mx + dx / l * THROW, my, mz + dz / l * THROW};
    }

    // ---- recipes -------------------------------------------------------------------------------------------------------
    /** The Rift Anchor: rift shards on the sides, void scar in the corners, NeroStone in the middle. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        int S = MarshintineVoidRifts.RIFT_SHARD, V = MarshintineVoidRifts.VOID_SCAR, N = MarshintineNeroStone.NEROSTONE;
        int[] want = {V, S, V, S, N, S, V, S, V};
        for (int i = 0; i < 9; i++) if (p[i] != want[i]) return null;
        return new int[]{RIFT_ANCHOR, 1};
    }

    // ---- textures ------------------------------------------------------------------------------------------------------
    static int[] anchorSide16() {
        int[] t = MarshintineVoidRifts.scar16().clone();
        for (int y = 2; y < 14; y++) for (int x = 6; x < 10; x++) {   // a vertical seam of light down each face
            double zig = Math.sin(y * 1.1) * 1.2;
            if (Math.abs(x - 7.5 - zig) < 1.0) t[y * 16 + x] = y % 3 == 0 ? 0xFFF4E6FF : 0xFFC080FF;
        }
        for (int i = 0; i < 16; i++) { t[i] = 0xFF15101A; t[15 * 16 + i] = 0xFF15101A; t[i * 16] = 0xFF15101A; t[i * 16 + 15] = 0xFF15101A; }
        return t;
    }

    static int[] anchorTop16() {
        int[] t = MarshintineVoidRifts.scar16().clone();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            if (d < 2.2) t[y * 16 + x] = 0xFFF4E6FF;
            else if (d < 4.0) t[y * 16 + x] = 0xFFB070F0;
            else if (Math.abs(d - 5.6) < 0.6) t[y * 16 + x] = 0xFF6A3AA8;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_ANCHOR_SIDE, anchorSide16());
        MarshintinePumpkins.put(sheet, w, cell, T_ANCHOR_TOP, anchorTop16());
    }

    public static int[] cubeTile(int meta, int dir) { return meta == S_ANCHOR ? MarshintineAtlasExt.tile(dir <= 1 ? T_ANCHOR_TOP : T_ANCHOR_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_ANCHOR ? RIFT_ANCHOR : 0; }
    public static int lightAs(int meta) { return meta == S_ANCHOR ? 48 : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == RIFT_ANCHOR) { MarshintineAtlasExt.cube(t, anchorTop16(), anchorSide16()); return t; }
        if (!isRiftTool(id)) return null;
        int kind = id - RIFT_PICKAXE;
        int head = 0xFF9A5ADC, dark = 0xFF3A1A6A, glow = 0xFFF4E6FF, wood = 0xFF2A2230;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = dark; } }
                else if (k < 15) { t[y * 16 + x] = (k % 3 == 1) ? glow : head; if (y + 1 < 16 && k % 2 == 0) t[(y + 1) * 16 + x] = dark; }   // a jagged edge
            }
            return t;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
        switch (kind) {
            case 0 -> { for (int x = 3; x <= 13; x++) { int y = 2 + Math.abs(x - 8) / 2 + (x % 2); t[y * 16 + x] = x == 8 ? glow : head; t[(y + 1) * 16 + x] = dark; } }
            case 1 -> { for (int y = 1; y <= 7; y++) for (int x = 8; x <= 13; x++) if (x - 8 <= 7 - y + 2 + (y % 2)) t[y * 16 + x] = x == 8 ? dark : (x == 11 && y == 3 ? glow : head); }
            case 2 -> { for (int y = 1; y <= 5; y++) for (int x = 10; x <= 14; x++) if (Math.hypot(x - 12, y - 3) < 2.6 + (x % 2) * 0.3) t[y * 16 + x] = x == 12 && y == 3 ? glow : head; }
            default -> { for (int x = 8; x <= 13; x++) { t[2 * 16 + x] = x == 13 ? glow : head; t[3 * 16 + x] = dark; } }
        }
        return t;
    }
}
