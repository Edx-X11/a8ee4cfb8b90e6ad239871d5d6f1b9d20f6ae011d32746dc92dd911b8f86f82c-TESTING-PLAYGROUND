package xyz.etworks.marshintine;

/**
 * v0.1.89 "The Two Hearts": where the Void Awakens and the Depths Awaken meet.
 *
 * <ul>
 *   <li><b>Heartsteel.</b> A rift shard, a piece of abyssite and a rootheart, in a row, forge two pieces of heartsteel:
 *   the stuff of the sky's tears and the deep's roots bound together.</li>
 *   <li><b>Heartsteel tools</b> (pickaxe, axe, shovel, hoe, sword): tier 7 and speed 14, the best in the game, and they
 *   carry both arcs' gifts. The pickaxe and shovel <i>tunnel</i> like abyssite and <i>pocket</i> what they dig like
 *   rift tools; the axe pockets too. The sword <i>throws</i> what it strikes like the rift sword and <i>heals</i> you on
 *   a kill like the abyssite sword.</li>
 *   <li><b>The Twinheart.</b> The Rift Warden's Void Heart and the Rootmother's Heartseed, side by side in the grid,
 *   become one. Carried, it does what both did (the anchor recall crosses worlds; you heal, now a point every two
 *   seconds) and it raises your health to forty.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineHeartsteel {
    private MarshintineHeartsteel() {}

    public static final int TWINHEART = 516, HEARTSTEEL = 517;
    public static final int HS_PICKAXE = 518, HS_AXE = 519, HS_SHOVEL = 520, HS_HOE = 521, HS_SWORD = 522;
    public static final int TWIN_MAX_HP = 40;
    public static final float TWIN_REGEN_EVERY = 2f;

    public static boolean isHeartsteelTool(int id) { return id >= HS_PICKAXE && id <= HS_SWORD; }
    public static boolean pockets(int id) { return id == HS_PICKAXE || id == HS_AXE || id == HS_SHOVEL; }
    public static boolean tunnels(int id) { return id == HS_PICKAXE || id == HS_SHOVEL; }

    /** The grid recipes: heartsteel from shard, abyssite and rootheart in a row; the Twinheart from the two hearts side by side. */
    public static int[] recipe(int[] p, int h, int w) {
        // the grid hands over the pattern trimmed to what's filled: a row of three, or a pair
        if (h == 1 && w == 3 && p[0] == MarshintineVoidRifts.RIFT_SHARD && p[1] == MarshintineAbyss.ABYSSITE && p[2] == MarshintineAbyss.ROOTHEART) return new int[]{HEARTSTEEL, 2};
        if (h == 1 && w == 2 && ((p[0] == MarshintineVoidRifts.VOID_HEART && p[1] == MarshintineRootmother.HEARTSEED) || (p[0] == MarshintineRootmother.HEARTSEED && p[1] == MarshintineVoidRifts.VOID_HEART))) return new int[]{TWINHEART, 1};
        if (h != 3 || w != 3) return null;
        int filled = 0; for (int v : p) if (v != 0) filled++;
        for (int r = 0; r < 3; r++) {
            int a = p[r * 3], b = p[r * 3 + 1], c = p[r * 3 + 2];
            if (filled == 3 && a == MarshintineVoidRifts.RIFT_SHARD && b == MarshintineAbyss.ABYSSITE && c == MarshintineAbyss.ROOTHEART) return new int[]{HEARTSTEEL, 2};
            if (filled == 2) for (int k = 0; k < 2; k++) {
                int x = p[r * 3 + k], y = p[r * 3 + k + 1];
                if ((x == MarshintineVoidRifts.VOID_HEART && y == MarshintineRootmother.HEARTSEED) || (x == MarshintineRootmother.HEARTSEED && y == MarshintineVoidRifts.VOID_HEART)) return new int[]{TWINHEART, 1};
            }
        }
        return null;
    }

    static float regenTimer = 0f;
    /** Health to add this frame while a Twinheart is carried and you're hurt: a point every two seconds. */
    public static int regen(float dt, boolean carried, boolean hurt) {
        if (!carried || !hurt) { regenTimer = 0f; return 0; }
        regenTimer += dt;
        if (regenTimer < TWIN_REGEN_EVERY) return 0;
        regenTimer -= TWIN_REGEN_EVERY; return 1;
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == HEARTSTEEL) {   // an ingot banded violet and indigo with a warm seam
            for (int y = 5; y < 12; y++) for (int x = 2; x < 14; x++) {
                if ((y == 5 && (x < 4 || x > 11)) || (y == 11 && (x < 3 || x > 12))) continue;
                int band = (x + y) % 6;
                t[y * 16 + x] = y == 5 ? 0xFFE8D8FF : band < 2 ? 0xFF8A5AD8 : band < 4 ? 0xFF4A46C0 : 0xFF2E2A6A;
                if (x == 7 || x == 8) t[y * 16 + x] = 0xFFF2A868;
            }
            return t;
        }
        if (id == TWINHEART) {   // two hearts entwined: violet on the left, warm on the right
            for (int y = 2; y < 15; y++) for (int x = 1; x < 15; x++) {
                double X = (x - 7.5) / 6.6, Y = -(y - 8.9) / 6.2, q = X * X + Y * Y - 1;
                if (q * q * q - X * X * Y * Y * Y > 0) continue;
                boolean left = x < 8 - (y % 3 == 0 ? 1 : 0);
                double d = Math.hypot(x - 7.5, y - 7.5);
                t[y * 16 + x] = d < 1.5 ? 0xFFFFFFFF : left ? (d < 3.5 ? 0xFFC080FF : 0xFF5A2E94) : (d < 3.5 ? 0xFFFFD0A0 : 0xFFB0603A);
            }
            return t;
        }
        if (!isHeartsteelTool(id)) return null;
        int head = 0xFF7A60D8, dark = 0xFF2E2A6A, glow = 0xFFF2A868, wood = 0xFF6A5040;
        int kind = id - HS_PICKAXE;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = glow; } }
                else if (k < 15) { t[y * 16 + x] = k % 3 == 0 ? glow : head; if (y + 1 < 16) t[(y + 1) * 16 + x] = dark; if (x + 1 < 16 && k < 14) t[y * 16 + x + 1] = dark; }
            }
            return t;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;
        switch (kind) {
            case 0 -> { for (int x = 2; x <= 14; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = (x == 8) ? glow : head; t[(y + 1) * 16 + x] = dark; } }
            case 1 -> { for (int y = 1; y <= 8; y++) for (int x = 8; x <= 14; x++) if (x - 8 <= 8 - y + 1) t[y * 16 + x] = x == 8 ? glow : head; }
            case 2 -> { for (int y = 1; y <= 6; y++) for (int x = 9; x <= 14; x++) if (Math.abs(x - 11.5) + Math.abs(y - 3.5) < 3.4) t[y * 16 + x] = (x + y) % 4 == 0 ? glow : head; }
            default -> { for (int x = 7; x <= 13; x++) { t[2 * 16 + x] = x == 13 ? glow : head; t[3 * 16 + x] = dark; } }
        }
        return t;
    }
}
