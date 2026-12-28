package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.179 World of Colour: wool in sixteen dyes and four natural fleeces, carpets of each, six original tartans
 * (as cloth and as carpets), harling (rough-cast lime render) in six limewash colours, and Paint Pots of limewash.
 *
 * <ul>
 * <li><b>Wool</b>: Heather Wool and a dye make the wool of the nearest of the sixteen colours; Heather Wool with bone,
 *     wheat, peat or slate makes the natural cream, fawn, moorit and grey fleeces. A dye used on placed wool dyes it.</li>
 * <li><b>Carpets</b>: two wool (or two tartan) side by side make three. A carpet lies a sixteenth of a block thick.</li>
 * <li><b>Tartan</b>: four wool of the sett's colours in a square make four. Each sett is woven thread by thread in a 2/2
 *     twill, as real tartan is, from a thread count of its own.</li>
 * <li><b>Harling</b>: Calcite, Gravisand and two gravel in a square make four White Harling; a Paint Pot of limewash
 *     used on harling washes it in its colour.</li>
 * </ul>
 */
public final class MarshintineColour {
    private MarshintineColour() { }

    // ---- ids ----------------------------------------------------------------------------------------------------------
    public static final int WOOLS = 20, SETTS = 6, WASHES = 6;
    public static final int WOOL0 = 934, CARPET0 = 954, TARTAN0 = 974, TARTAN_CARPET0 = 980, HARLING0 = 986, POT0 = 992;
    public static final int FIRST = 934, LAST = 997;
    public static final int TILE_FIRST = 354, T_WOOL0 = 354, T_TARTAN0 = 374, T_HARL0 = 380, TILE_LAST = 385;

    static final int HEATHER_WOOL = 30, LITTER = 230, BONE = 215, WHEAT = 155, PEAT = 232, SLATE = 3, CALCITE = 351, GRAVISAND = 57,
            GRAVEL = 98, BOWL = 150, STONE = MarshintineStates114.STONE_HOST;

    /** The sixteen dyed colours (as the beds'), then the natural fleeces. */
    static final String[] WOOL_NAME = {"WHITE", "ORANGE", "MAGENTA", "LIGHT BLUE", "YELLOW", "LIME", "PINK", "GREY", "LIGHT GREY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK",
            "CREAM FLEECE", "FAWN FLEECE", "MOORIT FLEECE", "HEBRIDEAN GREY FLEECE"};
    static final String[] WOOL_KEY = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "grey", "light_grey", "cyan", "purple", "blue", "brown", "green", "red", "black",
            "cream_fleece", "fawn_fleece", "moorit_fleece", "hebridean_grey_fleece"};
    public static final int[] WOOL_RGB = {0xF2EEE4, 0xDC7A2E, 0xB04CA4, 0x6AA2D6, 0xEEC83E, 0x82BE40, 0xE89CB8, 0x55585E, 0xA2A4A6, 0x2E8E9A, 0x7A42AE, 0x36489C, 0x7A5234, 0x586E2C, 0xA8302C, 0x222026,
            0xE8DCC0, 0xC4A47E, 0x6E4A30, 0x8C8A86};
    static final int[] NATURAL_FROM = {BONE, WHEAT, PEAT, SLATE};

    /** The six setts: name, key, and the thread count of one half (colour index into WOOL_RGB, threads), mirrored. */
    static final String[] SETT_NAME = {"MARSHINTINE TARTAN", "OLD VALLEY HUNTING TARTAN", "HEATHER DRESS TARTAN", "LOPAN ISLES TARTAN", "PEAT MOSS TARTAN", "ROWAN TARTAN",
            "MISTY VEIL TARTAN", "HOLLOW CATHEDRAL TARTAN", "SEA SHALE TARTAN", "GORSE TARTAN", "BLUEBELL WOOD TARTAN", "STORM SENTINEL TARTAN"};
    static final String[] SETT_KEY = {"marshintine_tartan", "old_valley_hunting_tartan", "heather_dress_tartan", "lopan_isles_tartan", "peat_moss_tartan", "rowan_tartan",
            "misty_veil_tartan", "hollow_cathedral_tartan", "sea_shale_tartan", "gorse_tartan", "bluebell_wood_tartan", "storm_sentinel_tartan"};
    static final int RED = 14, GREEN = 13, BLUE = 11, BLACK = 15, YELLOW = 4, WHITE = 0, PURPLE = 10, CYAN = 9, LBLUE = 3, BROWN = 12, CREAM = 16, FAWN = 17, MOORIT = 18, LGREY = 8, GREY = 7;
    /** v0.1.183: six more setts, woven only at the Loom: blocks and carpets past the first range, tiles after the drying rack's. */
    public static final int ALL_SETTS = 12, TARTAN_B0 = 1154, TARTAN_CARPET_B0 = 1160, LAST_B = 1165, T_TARTAN_B0 = 424, TILE_LAST_B = 429;
    /** A tartan's sett (0..11) from its block or its carpet, or -1. */
    public static int settOf(int id) {
        if (id >= TARTAN0 && id < TARTAN0 + SETTS) return id - TARTAN0;
        if (id >= TARTAN_CARPET0 && id < TARTAN_CARPET0 + SETTS) return id - TARTAN_CARPET0;
        if (id >= TARTAN_B0 && id < TARTAN_B0 + SETTS) return SETTS + id - TARTAN_B0;
        if (id >= TARTAN_CARPET_B0 && id < TARTAN_CARPET_B0 + SETTS) return SETTS + id - TARTAN_CARPET_B0;
        return -1;
    }
    public static int tartanBlock(int sett) { return sett < SETTS ? TARTAN0 + sett : TARTAN_B0 + sett - SETTS; }
    public static int tartanCarpet(int sett) { return sett < SETTS ? TARTAN_CARPET0 + sett : TARTAN_CARPET_B0 + sett - SETTS; }
    public static int tartanTile(int sett) { return sett < SETTS ? T_TARTAN0 + sett : T_TARTAN_B0 + sett - SETTS; }
    /** Each half-sett sums to 32 threads, so a mirrored sett is 64 threads: one thread per pixel of a 64 px tile. */
    static final int[][][] SETT = {
            {{RED, 10}, {GREEN, 6}, {RED, 2}, {BLUE, 8}, {YELLOW, 1}, {BLUE, 1}, {RED, 4}},
            {{GREEN, 10}, {BLUE, 6}, {BLACK, 6}, {GREEN, 6}, {RED, 1}, {GREEN, 3}},
            {{CREAM, 10}, {PURPLE, 8}, {CREAM, 2}, {GREEN, 6}, {PURPLE, 2}, {CREAM, 4}},
            {{BLUE, 10}, {CYAN, 6}, {WHITE, 1}, {CYAN, 2}, {LBLUE, 9}, {WHITE, 2}, {BLUE, 2}},
            {{BROWN, 10}, {FAWN, 6}, {GREEN, 4}, {MOORIT, 8}, {YELLOW, 1}, {BROWN, 3}},
            {{RED, 12}, {BLACK, 12}, {WHITE, 1}, {BLACK, 3}, {RED, 4}},
            {{LGREY, 10}, {PURPLE, 4}, {LGREY, 2}, {BLUE, 8}, {WHITE, 2}, {BLUE, 2}, {PURPLE, 4}},
            {{BLACK, 12}, {PURPLE, 8}, {BLACK, 2}, {YELLOW, 1}, {BLACK, 3}, {PURPLE, 6}},
            {{GREY, 10}, {CYAN, 6}, {GREY, 2}, {BLUE, 8}, {WHITE, 1}, {BLUE, 5}},
            {{GREEN, 10}, {YELLOW, 6}, {GREEN, 2}, {BROWN, 8}, {YELLOW, 2}, {BROWN, 4}},
            {{GREEN, 12}, {BLUE, 6}, {LBLUE, 2}, {GREEN, 4}, {PURPLE, 6}, {WHITE, 2}},
            {{GREY, 12}, {BLACK, 6}, {YELLOW, 1}, {BLACK, 3}, {LGREY, 8}, {WHITE, 2}},
    };
    /** The four wools a sett is crafted from, in its 2x2 square (top left, top right, bottom left, bottom right). */
    static final int[][] SETT_RECIPE = {{RED, GREEN, BLUE, RED}, {GREEN, BLUE, BLACK, GREEN}, {CREAM, PURPLE, GREEN, CREAM}, {BLUE, CYAN, WHITE, BLUE}, {BROWN, FAWN, MOORIT, BROWN}, {RED, BLACK, BLACK, RED}};

    static final String[] WASH_NAME = {"WHITE", "OCHRE", "CASTLE PINK", "DUCK-EGG", "SAGE", "HEATHER"};
    static final String[] WASH_KEY = {"white", "ochre", "castle_pink", "duck_egg", "sage", "heather"};
    public static final int[] WASH_RGB = {0xEEEAE0, 0xD8AE5E, 0xE4A495, 0xBCD8D2, 0xA8B88E, 0xB4A0BE};

    public static boolean owns(int id) { return (id >= FIRST && id <= LAST) || (id >= TARTAN_B0 && id <= LAST_B); }
    public static boolean isWool(int id) { return id >= WOOL0 && id < WOOL0 + WOOLS; }
    public static boolean isCarpet(int id) { return (id >= CARPET0 && id < CARPET0 + WOOLS) || (id >= TARTAN_CARPET0 && id < TARTAN_CARPET0 + SETTS) || (id >= TARTAN_CARPET_B0 && id < TARTAN_CARPET_B0 + SETTS); }
    public static boolean isTartan(int id) { return (id >= TARTAN0 && id < TARTAN0 + SETTS) || (id >= TARTAN_B0 && id < TARTAN_B0 + SETTS); }
    public static boolean isHarling(int id) { return id >= HARLING0 && id < HARLING0 + WASHES; }
    public static boolean isPot(int id) { return id >= POT0 && id < POT0 + WASHES; }

    // ---- registration ------------------------------------------------------------------------------------------------
    static void def(int id, String key, String name, int carrier, int tile, String about, int shape, int mineAs) {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, key, name, carrier, tile, tile, tile, about, shape, false, mineAs, mineAs, 0));
    }

    static void register() {
        for (int i = 0; i < WOOLS; i++) {
            boolean nat = i >= 16;
            String wn = WOOL_NAME[i] + (nat ? "" : " WOOL"), wk = WOOL_KEY[i] + (nat ? "" : "_wool");
            def(WOOL0 + i, wk, wn, HEATHER_WOOL, T_WOOL0 + i, nat ? "Craft: Heather Wool and " + new String[]{"a Bone", "Highland Wheat", "Peat", "Highland Slate"}[i - 16] + " side by side. The undyed colour of the old island sheep"
                    : "Craft: Heather Wool and any dye (the nearest of sixteen colours). Use a dye on placed wool to dye it", MarshintineFlatBlocks.SHAPE_CUBE, HEATHER_WOOL);
            def(CARPET0 + i, WOOL_KEY[i] + "_carpet", WOOL_NAME[i] + " CARPET", LITTER, T_WOOL0 + i, "Craft: two " + cap(wn) + " side by side make three. Lies a sixteenth of a block thick", MarshintineFlatBlocks.SHAPE_CARPET, LITTER);
        }
        for (int s = 0; s < SETTS; s++) {
            StringBuilder r = new StringBuilder();
            for (int k = 0; k < 4; k++) { if (k > 0) r.append(k == 2 ? " over " : ", "); r.append(cap(WOOL_NAME[SETT_RECIPE[s][k]])); }
            def(TARTAN0 + s, SETT_KEY[s], SETT_NAME[s], HEATHER_WOOL, T_TARTAN0 + s, "Craft: " + r + " wool in a square make four. A sett of its own, woven thread by thread", MarshintineFlatBlocks.SHAPE_CUBE, HEATHER_WOOL);
            def(TARTAN_CARPET0 + s, SETT_KEY[s] + "_carpet", SETT_NAME[s].replace(" TARTAN", " TARTAN CARPET"), LITTER, T_TARTAN0 + s, "Craft: two " + cap(SETT_NAME[s]) + " side by side make three", MarshintineFlatBlocks.SHAPE_CARPET, LITTER);
        }
        for (int s = SETTS; s < ALL_SETTS; s++) {   /* v0.1.183 the Loom's own setts */
            def(tartanBlock(s), SETT_KEY[s], SETT_NAME[s], HEATHER_WOOL, tartanTile(s), "Woven at the Loom from two wool and a dye. A sett of its own, woven thread by thread", MarshintineFlatBlocks.SHAPE_CUBE, HEATHER_WOOL);
            def(tartanCarpet(s), SETT_KEY[s] + "_carpet", SETT_NAME[s].replace(" TARTAN", " TARTAN CARPET"), LITTER, tartanTile(s), "Craft: two " + cap(SETT_NAME[s]) + " side by side make three", MarshintineFlatBlocks.SHAPE_CARPET, LITTER);
        }
        for (int w = 0; w < WASHES; w++)
            def(HARLING0 + w, WASH_KEY[w] + "_harling", WASH_NAME[w] + " HARLING", STONE, T_HARL0 + w,
                    w == 0 ? "Craft: Calcite and Gravisand over two gravel make four. Rough-cast lime render for the walls of a Highland house; a Paint Pot washes it in a colour"
                           : "White Harling washed with a Paint Pot of " + cap(WASH_NAME[w]) + " limewash (or White Harling and a dye of that colour)", MarshintineFlatBlocks.SHAPE_CUBE, STONE);
    }
    static String cap(String s) { return MarshintineWoods.cap(s); }

    /** The limewash Paint Pots (plain items, worn down by use, a bowl when empty). */
    static int potUses() { return 24; }

    // ---- crafting --------------------------------------------------------------------------------------------------------
    /** The wool (index 0..15) nearest a dye's colour, or -1. */
    static int nearestWool(int dye) {
        int rgb = MarshintineDyes.rgb(dye);
        if (rgb < 0) return -1;
        int best = 0; long bd = Long.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            int r = (WOOL_RGB[i] >> 16 & 255) - (rgb >> 16 & 255), g = (WOOL_RGB[i] >> 8 & 255) - (rgb >> 8 & 255), b = (WOOL_RGB[i] & 255) - (rgb & 255);
            long d = 2L * r * r + 4L * g * g + 3L * b * b;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }
    static int nearestWash(int dye) {
        int rgb = MarshintineDyes.rgb(dye);
        if (rgb < 0) return -1;
        int best = 0; long bd = Long.MAX_VALUE;
        for (int i = 0; i < WASHES; i++) {
            int r = (WASH_RGB[i] >> 16 & 255) - (rgb >> 16 & 255), g = (WASH_RGB[i] >> 8 & 255) - (rgb >> 8 & 255), b = (WASH_RGB[i] & 255) - (rgb & 255);
            long d = 2L * r * r + 4L * g * g + 3L * b * b;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    public static int[] recipe(int[] p, int h, int w) {
        int n = h * w;
        if (n == 2) {
            int a = p[0], b = p[1];
            if (a == HEATHER_WOOL || b == HEATHER_WOOL) {
                int other = a == HEATHER_WOOL ? b : a;
                for (int k = 0; k < 4; k++) if (other == NATURAL_FROM[k]) return new int[]{WOOL0 + 16 + k, 1};
                if (other == 27) return new int[]{WOOL0 + BLACK, 1};
                int wi = nearestWool(other);
                if (wi >= 0) return new int[]{WOOL0 + wi, 1};
            }
            if (h == 1 && a == b && isWool(a)) return new int[]{CARPET0 + (a - WOOL0), 3};
            if (h == 1 && a == b && isTartan(a)) return new int[]{tartanCarpet(settOf(a)), 3};
            if (a == HARLING0 || b == HARLING0) {   // white harling and a dye
                int other = a == HARLING0 ? b : a, wi = nearestWash(other);
                if (wi > 0) return new int[]{HARLING0 + wi, 1};
            }
        }
        if (h == 2 && w == 2) {
            for (int s = 0; s < SETTS; s++) {
                boolean ok = true;
                for (int k = 0; k < 4; k++) if (p[k] != WOOL0 + SETT_RECIPE[s][k]) ok = false;
                if (ok) return new int[]{TARTAN0 + s, 4};
            }
            if (p[0] == CALCITE && p[1] == GRAVISAND && p[2] == GRAVEL && p[3] == GRAVEL) return new int[]{HARLING0, 4};
        }
        {   // a Paint Pot: a bowl, calcite and one dye, anywhere in the grid
            int bowl = 0, lime = 0, dyes = 0, dye = -1, other = 0;
            for (int i = 0; i < n; i++) { int v = p[i]; if (v == BOWL) bowl++; else if (v == CALCITE) lime++; else if (v > 0 && MarshintineDyes.rgb(v) >= 0) { dye = v; dyes++; } else if (v != 0) other++; }
            if (bowl == 1 && lime == 1 && dyes == 1 && other == 0) return new int[]{POT0 + nearestWash(dye), 1};
        }
        return null;
    }

    // ---- using them ---------------------------------------------------------------------------------------------------------
    /** What a right-click with an item does to a placed block of ours: the block it becomes, or 0 when nothing. */
    public static int recolour(int flat, int held) {
        if (isWool(flat) && MarshintineDyes.rgb(held) >= 0) { int wi = held == 27 ? BLACK : nearestWool(held); return wi >= 0 && WOOL0 + wi != flat ? WOOL0 + wi : 0; }
        if (isCarpet(flat) && flat < CARPET0 + WOOLS && MarshintineDyes.rgb(held) >= 0) { int wi = held == 27 ? BLACK : nearestWool(held); return wi >= 0 && CARPET0 + wi != flat ? CARPET0 + wi : 0; }
        if (isHarling(flat) && isPot(held)) return HARLING0 + (held - POT0) != flat ? HARLING0 + (held - POT0) : 0;
        return 0;
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------------
    static int rgbArgb(int rgb) { return 0xFF000000 | rgb; }

    static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c;
            if (tile < T_TARTAN0) c = wool(WOOL_RGB[tile - T_WOOL0], u, v, tile);
            else if (tile < T_HARL0) c = tartan(tile - T_TARTAN0, x * 64 / S, y * 64 / S, u, v);
            else if (tile >= T_TARTAN_B0) c = tartan(SETTS + tile - T_TARTAN_B0, x * 64 / S, y * 64 / S, u, v);   /* v0.1.183 */
            else c = harling(WASH_RGB[tile - T_HARL0], u, v);
            t[y * S + x] = c;
        }
        return t;
    }

    /** Felted wool: soft lumps of fleece, fibres running every way, darker in the hollows. */
    static int wool(int rgb, float u, float v, int seed) {
        float lumps = fbm(u, v, 6, 6, 501, 3), fib = fbm(u * 1f, v * 1f, 24, 24, 503, 2);
        float strand = (float) Math.abs(Math.sin((u * 37 + v * 23 + fbm(u, v, 5, 5, 505, 2) * 6) * 3.1f));
        float k = 0.78f + lumps * 0.30f + (fib - 0.5f) * 0.16f + (strand > 0.92f ? 0.06f : 0f);
        return mul(rgbArgb(rgb), k);
    }

    /** Tartan: warp and weft threads of the sett crossing in a 2/2 twill. */
    static int tartan(int s, int x, int y, float u, float v) {
        int warp = threadColour(s, x), weft = threadColour(s, y);
        boolean showWarp = Math.floorMod(x + y, 4) < 2;   // the twill's diagonal
        int c = rgbArgb(WOOL_RGB[showWarp ? warp : weft]);
        float shade = showWarp ? 1.04f : 0.92f;                        // the threads on top catch a little more light
        float fuzz = (fbm(u, v, 32, 32, 511, 1) - 0.5f) * 0.12f;
        return mul(c, shade + fuzz);
    }
    static int threadColour(int s, int i) {
        i = Math.floorMod(i, 64);
        if (i >= 32) i = 63 - i;   // the sett mirrors at its pivots
        for (int[] band : SETT[s]) { if (i < band[1]) return band[0]; i -= band[1]; }
        return SETT[s][SETT[s].length - 1][0];
    }

    /** Harling: lime and pebbles thrown wet at the wall, each pebble lit on its upper left. */
    static int harling(int rgb, float u, float v) {
        int base = rgbArgb(rgb);
        float n = fbm(u, v, 10, 10, 521, 3);
        int c = mul(base, 0.90f + n * 0.14f);
        float best = 9; int id = 0; int g = 20; float bx = 0, by = 0;
        float x = u * g, y = v * g;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = (int) Math.floor(x) + i, cy = (int) Math.floor(y) + j, kx = Math.floorMod(cx, g), ky = Math.floorMod(cy, g);
            float px = cx + 0.2f + 0.6f * rnd(kx, ky, 523), py = cy + 0.2f + 0.6f * rnd(kx, ky, 524);
            float d = (float) Math.hypot(x - px, y - py) / (0.25f + 0.25f * rnd(kx, ky, 525));
            if (d < best) { best = d; id = hash(kx, ky, 526); bx = x - px; by = y - py; }
        }
        if (best < 1f) {   // a pebble standing proud of the lime
            float lit = -(bx + by) * 0.9f;
            c = mul(c, 1.0f + lit * 0.35f - best * 0.08f);
            if (((id >>> 9) & 7) == 0) c = lerp(c, 0xFF9C968C, 0.35f);   // a darker grit stone showing through the wash
        } else if (best < 1.25f) c = mul(c, 0.84f);   // the shadow round its foot
        return c;
    }

    /** Paint Pot: a little wooden pail of limewash. */
    static int[] potIcon(int w, int S) {
        int[] t = new int[S * S];
        int lime = rgbArgb(WASH_RGB[w]);
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c = 0;
            float half = 0.30f + (v - 0.35f) * -0.06f;
            if (v > 0.34f && v < 0.90f && Math.abs(u - 0.5f) < half) {
                c = lerp(0xFF6A4A2E, 0xFFA87C50, 0.4f + (float) Math.sin(u * 40) * 0.15f + (0.5f - u) * 0.6f);   // staves
                if (Math.abs(v - 0.46f) < 0.025f || Math.abs(v - 0.80f) < 0.025f) c = 0xFF4A4A50;   // iron hoops
            }
            if (Math.abs(v - 0.34f) < 0.05f && Math.abs(u - 0.5f) < 0.30f) c = mul(lime, 1.05f - Math.abs(u - 0.5f) * 0.5f);   // the wash in it
            float hr = (float) Math.hypot(u - 0.5f, (v - 0.36f) * 1.4f);
            if (v < 0.34f && hr > 0.27f && hr < 0.30f) c = 0xFF5A5A60;   // the handle
            if (v > 0.18f && v < 0.36f && Math.abs(u - 0.72f) < 0.025f) c = lerp(0xFF8A6A44, lime, (0.36f - v) * 3f);   // the brush
            t[y * S + x] = c;
        }
        outline(t, S);
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
        for (int t = T_TARTAN_B0; t <= TILE_LAST_B; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }   /* v0.1.183 */
    }
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = FIRST; id <= LAST; id++) { int[] s = MarshintineAtlasMap.itemSlot(id); put(sheet, w, s[0] * cell, s[1] * cell, cell, iconAt(id, cell)); }
    }
    static int tileOf(int id) {
        if (isWool(id)) return T_WOOL0 + id - WOOL0;
        if (id >= CARPET0 && id < CARPET0 + WOOLS) return T_WOOL0 + id - CARPET0;
        if (settOf(id) >= 0) return tartanTile(settOf(id));
        return T_HARL0 + id - HARLING0;
    }
    static int[] iconAt(int id, int S) {
        if (isPot(id)) return potIcon(id - POT0, S);
        int[] f = face(tileOf(id), S), t = new int[S * S];
        if (isCarpet(id)) {   // a carpet: a thin slab seen from above at an angle
            int[] thin = new int[S * S];
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) thin[y * S + x] = f[y * S + x];
            cube(t, S, thin, f);
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) if (y > S * 0.56f) t[y * S + x] = 0;   // the top and a sliver of its sides
            int[] o = new int[S * S]; int dy = S / 5;   // set it lower in the picture
            for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) if (y - dy >= 0) o[y * S + x] = t[(y - dy) * S + x];
            return o;
        }
        cube(t, S, f, f);
        return t;
    }
    public static int[] face16(int tile) { return down16(face(tile, 64), 64); }
    public static int[] icon16(int id) { return down16(iconAt(id, 64), 64); }
}
