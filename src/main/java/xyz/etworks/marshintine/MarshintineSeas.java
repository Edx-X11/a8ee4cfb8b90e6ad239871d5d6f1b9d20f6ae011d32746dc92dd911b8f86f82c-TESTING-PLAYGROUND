package xyz.etworks.marshintine;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * v0.1.116 The Seas Open: fishing in every water of every world.
 *
 * <ul>
 *   <li><b>Eleven new fish</b>, each with its cooked form (the Rose Kiln cooks them): salmon, pike and arctic char in
 *       the Highlands' rivers and lochs; herring, mackerel and Lopan crab in the sea; skyfin and cloud carp in the Sky's
 *       ponds; gloomfish and voidling eel in the Hollow's waters; and mistfish in the Misty Veil.</li>
 *   <li><b>Each world has its own catch</b>: {@code fishing/catch} in the Highlands (biome-aware), {@code fishing/sky},
 *       {@code fishing/hollow} and {@code fishing/veil}.</li>
 *   <li><b>Treasure</b>: one catch in twenty is treasure instead ({@code fishing/treasure}), and more with Luck of the
 *       Deep. Treasure includes the <b>Fisher's Logs</b>, a family of books about the war at sea.</li>
 *   <li><b>Two new rods</b>: the Cobalt Rod (fish bite 15% sooner, 160 uses) and the Sky Rod (35% sooner, a little
 *       more treasure, 320 uses).</li>
 *   <li><b>Two fishing enchantments</b>: Lure (bites come 15% sooner per level) and Luck of the Deep (treasure
 *       2.5 points likelier per level, and more fish per catch).</li>
 * </ul>
 */
public final class MarshintineSeas {
    private MarshintineSeas() {}

    public static final int SALMON = 600, PIKE = 602, CHAR = 604, HERRING = 606, MACKEREL = 608, CRAB = 610,
            SKYFIN = 612, CLOUD_CARP = 614, GLOOMFISH = 616, VOIDLING_EEL = 618, MISTFISH = 620;
    public static final int COBALT_ROD = 622, SKY_ROD = 623;
    public static final int FIRST_ITEM = SALMON, LAST_ITEM = SKY_ROD;
    public static final int OLD_ROD = 139, STICK_ROD = 12, JOURNAL = 207;
    public static final String TREASURE = "marshintine:fishing/treasure";

    /** The eleven fish, raw then cooked: {raw, cooked}. */
    public static final int[][] FISH = {{SALMON, SALMON + 1}, {PIKE, PIKE + 1}, {CHAR, CHAR + 1}, {HERRING, HERRING + 1}, {MACKEREL, MACKEREL + 1}, {CRAB, CRAB + 1},
            {SKYFIN, SKYFIN + 1}, {CLOUD_CARP, CLOUD_CARP + 1}, {GLOOMFISH, GLOOMFISH + 1}, {VOIDLING_EEL, VOIDLING_EEL + 1}, {MISTFISH, MISTFISH + 1}};

    public static boolean isRaw(int id) { return id >= SALMON && id <= MISTFISH && (id - SALMON) % 2 == 0; }
    public static boolean isCooked(int id) { return id > SALMON && id <= MISTFISH + 1 && (id - SALMON) % 2 == 1; }

    /** Whether this item casts a line: a stick fly-rod, the old Fishing Rod, or the two new rods. */
    public static boolean isRod(int id) { id &= 0xFFFF; return id == STICK_ROD || id == OLD_ROD || id == COBALT_ROD || id == SKY_ROD; }

    /** How much sooner fish bite: the rod and the Lure enchantment (and the Fisher's Cap, applied separately). */
    public static float biteScale(int rod, int lure) {
        float r = (rod & 0xFFFF) == SKY_ROD ? 1.35f : (rod & 0xFFFF) == COBALT_ROD ? 1.15f : 1f;
        return r * (1f + 0.15f * Math.max(0, Math.min(5, lure)));
    }

    /** The chance a catch is treasure: one in twenty, more with the Sky Rod and Luck of the Deep. */
    public static double treasureChance(int rod, int luck) { return 0.05 + ((rod & 0xFFFF) == SKY_ROD ? 0.02 : 0) + 0.025 * Math.max(0, Math.min(5, luck)) + MarshintineBaubles.treasureBonus(); }   /* v0.1.117 the Angler's Charm and the Tidewarden */

    /** The catch table for a world. */
    public static String table(int dimension) {
        if (dimension == MarshintineSky.SKY) return "marshintine:fishing/sky";
        if (dimension == MarshintineOldKeeps.HOLLOW) return "marshintine:fishing/hollow";
        if (dimension == MarshintineMistyVeil.VEIL) return "marshintine:fishing/veil";
        return "marshintine:fishing/catch";
    }

    /**
     * One catch: {item, count, tag}. Treasure first (a Fisher's Log comes as a signed journal, tagged with its book), then
     * the world's own fish; Luck of the Deep may add one more fish to a catch.
     */
    public static int[] roll(int dimension, String biome, int rod, int luck, Random rng) {
        if (rng.nextDouble() < treasureChance(rod, luck)) {
            List<int[]> t = MarshintineLootEngine.roll(TREASURE, rng, biome);
            if (!t.isEmpty()) {
                int[] st = t.get(0);
                if (st[0] == JOURNAL) return new int[]{JOURNAL, 1, -MarshintineBooks.pickJournal(TREASURE, rng)};
                return new int[]{st[0], st[1], 0};
            }
        }
        List<int[]> l = MarshintineLootEngine.roll(table(dimension), rng, biome);
        if (l.isEmpty()) return null;
        int[] st = l.get(0);
        boolean fish = isRaw(st[0]) || st[0] == 46;
        int n = st[1] + (luck > 0 && fish && rng.nextDouble() < 0.12 * luck ? 1 : 0);
        if (fish && rng.nextDouble() < MarshintineBaubles.extraFishChance()) n++;   /* v0.1.117 the Tidewarden Amulet */
        if (fish && rng.nextDouble() < MarshintineBaubles.doubleCatchChance()) n *= 2;   /* v0.1.117 the Net-Maker's Belt */
        return new int[]{st[0], n, 0};
    }

    // ------------------------------------------------------------------ recipes

    /** The Cobalt Rod: an old Fishing Rod between two cobalt ingots. The Sky Rod: a Cobalt Rod between two Zephyrite, a feather above. */
    public static int[] recipe(int[] p, int h, int w) {
        // the old Fishing Rod (its tooltip always promised this, but no recipe made it): three sticks on the diagonal, two string hanging (either hand)
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{0, 0, STICK_ROD, 0, STICK_ROD, 140, STICK_ROD, 0, 140})) return new int[]{OLD_ROD, 1};
        if (h == 3 && w == 3 && Arrays.equals(p, new int[]{STICK_ROD, 0, 0, 140, STICK_ROD, 0, 140, 0, STICK_ROD})) return new int[]{OLD_ROD, 1};
        if (h == 1 && w == 3 && p[0] == 85 && p[1] == OLD_ROD && p[2] == 85) return new int[]{COBALT_ROD, 1};
        if (h == 2 && w == 3 && p[0] == 0 && p[1] == 142 && p[2] == 0 && p[3] == MarshintineSky.ZEPHYRITE && p[4] == COBALT_ROD && p[5] == MarshintineSky.ZEPHYRITE) return new int[]{SKY_ROD, 1};
        return null;
    }

    // ------------------------------------------------------------------ art

    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }

    static int mix(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k), g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k), bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    /** Body colour, belly colour, fin colour, length (half), and depth (half) of each fish. */
    static final int[][] LOOK = {
        {0xFF9AA8B8, 0xFFF0C8B8, 0xFF6A7A8E, 6, 2},   // salmon: silver back, pink belly
        {0xFF5E7A3A, 0xFFD8D8A0, 0xFF3E5226, 7, 2},   // pike: long, olive, barred
        {0xFF4E6A7A, 0xFFE87848, 0xFF2E4A5A, 5, 2},   // arctic char: dark back, red belly
        {0xFF7A9AB8, 0xFFE8EEF4, 0xFF4E6A8A, 5, 1},   // herring
        {0xFF3E7A8A, 0xFFE0E8E8, 0xFF1E4A5A, 5, 2},   // mackerel: tiger-striped blue
        {0, 0, 0, 0, 0},                               // crab (drawn apart)
        {0xFFC8DCF4, 0xFFFFFFFF, 0xFF7CB0E8, 6, 2},   // skyfin: pale, wide fins
        {0xFFF0E8D8, 0xFFFFFFFF, 0xFFE8C880, 5, 3},   // cloud carp: cream and gold
        {0xFF2E2A3E, 0xFF5A4E7A, 0xFF8CE0B0, 5, 2},   // gloomfish: dark with a glowing lure
        {0xFF3A2A4E, 0xFF6A5A8A, 0xFF9A6AE0, 7, 1},   // voidling eel
        {0xFFB8B4D0, 0xFFE8E4F8, 0xFF8A86B0, 5, 2},   // mistfish
    };

    public static int[] icon16(int id) {
        if (id == COBALT_ROD || id == SKY_ROD) return rod(id);
        if (id < SALMON || id > MISTFISH + 1) return null;
        int k = (id - SALMON) / 2;
        boolean cooked = isCooked(id);
        int[] t = new int[256];
        if (k == 5) {   // the crab: a red shell, claws and legs
            int shell = cooked ? 0xFFE0602E : 0xFFB8442E, dark = cooked ? 0xFFA0401E : 0xFF7E2A1E;
            for (int y = 6; y <= 11; y++) for (int x = 4; x <= 11; x++) if (Math.hypot(x - 7.5, (y - 8.5) * 1.3) < 4.2) px(t, x, y, (x + y) % 4 == 0 ? dark : shell);
            for (int s = -1; s <= 1; s += 2) { int bx = s < 0 ? 3 : 12; px(t, bx, 5, shell); px(t, bx + s, 4, shell); px(t, bx, 3, dark); px(t, bx + s, 3, shell);
                for (int l = 0; l < 3; l++) { px(t, s < 0 ? 3 - l / 2 : 12 + l / 2, 9 + l, dark); px(t, s < 0 ? 2 - l / 2 : 13 + l / 2, 10 + l, dark); } }
            px(t, 6, 6, 0xFF101010); px(t, 9, 6, 0xFF101010);
            return t;
        }
        int[] lk = LOOK[k];
        int body = lk[0], belly = lk[1], fin = lk[2], len = lk[3], dep = lk[4];
        if (cooked) { body = mix(body, 0xFFB0702A, 0.6f); belly = mix(belly, 0xFFE0A050, 0.55f); fin = mix(fin, 0xFF7A4A1E, 0.6f); }
        int cx = 7, cy = 8;
        for (int x = cx - len; x <= cx + len; x++) {
            double u = (x - (cx - len)) / (2.0 * len);   // 0 tail .. 1 head
            double hh = dep * Math.sin(Math.PI * Math.min(1, 0.15 + u * 0.95)) + 0.6;
            for (int y = (int) Math.floor(cy - hh); y <= (int) Math.ceil(cy + hh); y++) {
                boolean low = y > cy;
                int c = low ? belly : body;
                if (k == 1 && !low && (x % 3 == 0)) c = mix(body, 0xFFD8D8A0, 0.5f);    // pike bars
                if (k == 4 && !low && ((x + y) % 2 == 0)) c = mix(body, 0xFF101820, 0.5f); // mackerel stripes
                px(t, x, y, c);
            }
        }
        for (int d = -2; d <= 2; d++) px(t, cx - len - 1, cy + d, fin);   // the tail
        px(t, cx - len - 2, cy - 2, fin); px(t, cx - len - 2, cy + 2, fin);
        px(t, cx, cy - dep - 1, fin); px(t, cx + 1, cy - dep - 1, fin);   // the dorsal fin
        if (k == 6) { for (int d = 0; d < 3; d++) { px(t, cx - 1 + d, cy - dep - 2 - d / 2, fin); px(t, cx - 1 + d, cy + dep + 2 + d / 2, fin); } }   // skyfin's wing-fins
        if (k == 8) { px(t, cx + len + 1, cy - 2, 0xFF5A4E7A); px(t, cx + len + 2, cy - 3, 0xFF8CE0B0); }   // the gloomfish's lure
        px(t, cx + len - 1, cy - 1, cooked ? 0xFFF0E0C0 : 0xFFF4F4F4); px(t, cx + len, cy - 1, cooked ? 0xFF5A3A1A : 0xFF101010);   // the eye and its pupil
        return t;
    }

    /** Recolours one pixel of the Fishing Rod: its wooden rod becomes cobalt, or sky-white (the line and reel stay). */
    static int recolour(int c, int id) {
        if ((c >>> 24) == 0) return c;
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        if (!(r > g + 12 && g >= b)) return c;   // only the brown wood
        float lum = (r * 0.3f + g * 0.59f + b * 0.11f) / 160f;
        int base = id == SKY_ROD ? 0xFFF0F6FF : 0xFF7EA6E8;
        int rr = Math.min(255, (int) (((base >> 16) & 255) * lum)), gg = Math.min(255, (int) (((base >> 8) & 255) * lum)), bb = Math.min(255, (int) ((base & 255) * lum));
        return 0xFF000000 | (rr << 16) | (gg << 8) | bb;
    }

    /** Paints the Cobalt and Sky Rods into the items sheet from the Fishing Rod's own cell (the real texture, whatever pack it is). */
    public static void paintRods(int[] sheet, int w, int cell) {
        int[] src = MarshintineAtlasMap.itemSlot(OLD_ROD);
        /* v0.1.118: the Fishing Rod's line was drawn near-black and vanished on the dark slots; it is painted pale (in memory, the atlas file is untouched) */
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int si = (src[1] * cell + y) * w + src[0] * cell + x;
            if (si < 0 || si >= sheet.length) continue;
            int c = sheet[si];
            if ((c >>> 24) != 0) sheet[si] = paleLine(c);
        }
        for (int id : new int[]{COBALT_ROD, SKY_ROD}) {
            int[] dst = MarshintineAtlasMap.itemSlot(id);
            boolean any = false;
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
                int si = (src[1] * cell + y) * w + src[0] * cell + x, di = (dst[1] * cell + y) * w + dst[0] * cell + x;
                if (si < 0 || si >= sheet.length || di < 0 || di >= sheet.length) continue;
                int c = sheet[si]; any |= (c >>> 24) != 0;
                sheet[di] = recolour(c, id);
            }
            if (!any) continue;
            if (id == SKY_ROD) { int k = cell / 16; for (int y = 0; y < k; y++) for (int x = 0; x < 2 * k; x++) { int di = (dst[1] * cell + 10 * k + y) * w + dst[0] * cell + 5 * k + x; if (di >= 0 && di < sheet.length && (sheet[di] >>> 24) != 0) sheet[di] = 0xFFF0D478; } }   // a gold reel band
        }
    }

    /** A dark grey line pixel turned pale; any other colour is kept. */
    static int paleLine(int c) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return Math.max(r, Math.max(g, b)) < 0x60 && Math.abs(r - g) < 24 && Math.abs(g - b) < 24 ? 0xFFD4D6DE : c;
    }

    /** The new rods (the fallback when no sheet is loaded): the Fishing Rod's own icon, its rod recoloured (cobalt blue, or sky white with a gold reel). */
    static int[] rod(int id) {
        int[] base = MarshintineItemIcons.icon16(OLD_ROD);
        int[] t = new int[256];
        if (base == null) return t;
        int tint = id == SKY_ROD ? 0xFFF8FBFF : 0xFF8AB4F0, shadow = id == SKY_ROD ? 0xFFB8D4F0 : 0xFF4E7CC8;
        for (int i = 0; i < 256; i++) {
            int c = base[i];
            if ((c >>> 24) == 0) continue;
            int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            boolean wood = r > g + 15 && g > b;   // the brown rod
            t[i] = wood ? (r + g + b > 250 ? tint : shadow) : paleLine(c);
        }
        if (id == SKY_ROD) { px(t, 5, 10, 0xFFF0D478); px(t, 6, 10, 0xFFF0D478); }
        return t;
    }
}
