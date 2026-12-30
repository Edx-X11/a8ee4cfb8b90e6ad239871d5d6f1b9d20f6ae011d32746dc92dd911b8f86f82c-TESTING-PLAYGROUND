package xyz.etworks.marshintine;

/**
 * The in-memory extension of the texture atlases (Alpha v0.1.13).
 *
 * <p>The atlas PNG files on disk are hand-made and are never rewritten. At start-up each atlas is copied into a sheet
 * twice as tall (16 columns by {@link MarshintineAtlasMap#ROWS} rows): rows 0..15 are the file, rows 16..31 are
 * painted here. The terrain extension holds the faces of the v0.1.13 blocks; the items extension holds the icons of
 * items {@link MarshintineAtlasMap#EXT_FIRST} and up. Every texture is original art, drawn procedurally at 16 x 16 and
 * scaled up to the atlas cell.</p>
 */
public final class MarshintineAtlasExt {
    private MarshintineAtlasExt() {}

    // terrain extension tiles (index i -> column i % 16, row 16 + i / 16)
    public static final int T_ROOF_DARK = 0, T_ROOF_MOSSY = 1, T_ROOF_THATCH = 2, T_RUNIC_SIDE = 3, T_RUNIC_TOP = 4,
            T_PILLAR_SHAFT = 5, T_PILLAR_BASE = 6, T_PILLAR_CAPITAL = 7, T_PILLAR_SINGLE = 8, T_PILLAR_END = 9,
            T_BATTLE = 10, T_IRON = 11, T_FRAME_WOOD = 12, T_FRAME_BACK = 13, T_BARREL_SIDE = 14, T_BARREL_TOP = 15,
            T_CRATE_SIDE = 16, T_CRATE_TOP = 17, T_STAINED = 18, T_CANDLE = 19, T_RACK_WOOD = 20, T_STAND_BASE = 21,
            T_COFFER_SIDE = 22, T_COFFER_TOP = 23;
    public static final int TERRAIN_TILES = 24;
    /** Tiles drawn in the see-through pass (their glass is partly transparent). */
    public static boolean translucent(int col, int row) { int[] t = tile(T_STAINED); return col == t[0] && row == t[1]; }

    public static int[] tile(int index) { return new int[]{index & 15, 16 + (index >> 4)}; }

    // ---- sheet building --------------------------------------------------------------------------------------
    /** The terrain sheet extended with the v0.1.13 faces (w x 2h). */
    public static int[] extendTerrain(int[] px, int w, int h) {
        int[] out = new int[w * h * (MarshintineAtlasMap.ROWS / 16)];   /* v0.1.112: 16 x ROWS */
        System.arraycopy(px, 0, out, 0, Math.min(px.length, w * h));
        int cell = w / 16;
        for (int i = 0; i < TERRAIN_TILES; i++) {
            int[] t = tile(i);
            paint(out, w, t[0] * cell, t[1] * cell, cell, terrain16(i));
        }
        MarshintineAtlasExt2.paintTerrain(out, w, cell);   // later versions' faces
        MarshintineAtlasExt3.paintTerrain(out, w, cell);   // v0.1.18
        MarshintineOldKeeps.paintTerrain(out, w, cell);   // v0.1.22
        MarshintineHollowBiomes.paintTerrain(out, w, cell);   // v0.1.23
        MarshintineHollowRuins.paintTerrain(out, w, cell);   // v0.1.24
        MarshintineVoidNet.paintTerrain(out, w, cell);   // v0.1.25
        MarshintineAirships.paintTerrain(out, w, cell);
        MarshintineHollowDepths.paintTerrain(out, w, cell);   // v0.1.29
        MarshintineHollowCathedral.paintTerrain(out, w, cell);   // v0.1.36
        MarshintineGreatGate.paintTerrain(out, w, cell);   // v0.1.46
        MarshintineHollowHelix.paintTerrain(out, w, cell);   // v0.1.53
        MarshintineLava.paintTerrain(out, w, cell);   // v0.1.60
        MarshintineNeroStone.paintTerrain(out, w, cell);   // v0.1.62
        MarshintinePumpkins.paintTerrain(out, w, cell);   // v0.1.71
        MarshintineFarm.paintTerrain(out, w, cell);
        MarshintineLopan.paintTerrain(out, w, cell);   // v0.1.73
        MarshintineBiomes174.paintTerrain(out, w, cell);   // v0.1.74
        MarshintineShrines.paintTerrain(out, w, cell);   // v0.1.75
        MarshintineEmberForge.paintTerrain(out, w, cell);   // v0.1.76
        MarshintineHollowBelow.paintTerrain(out, w, cell);   // v0.1.77
        MarshintineVoidRifts.paintTerrain(out, w, cell);   // v0.1.79
        MarshintineRiftcraft.paintTerrain(out, w, cell);   // v0.1.80
        MarshintineAbyss.paintTerrain(out, w, cell);   // v0.1.82
        MarshintineLanternMoths.paintTerrain(out, w, cell);   // v0.1.86
        MarshintineAnvil.paintTerrain(out, w, cell);   // v0.1.92
        MarshintineSky.paintTerrain(out, w, cell);   // v0.1.94
        MarshintineStarfall.paintTerrain(out, w, cell);   // v0.1.96
        MarshintineAstral.paintTerrain(out, w, cell);   // v0.1.97
        MarshintineEonTemples.paintTerrain(out, w, cell);   // v0.1.98
        MarshintineAerclouds.paintTerrain(out, w, cell);   /* v0.1.102 */
        MarshintineSkyForge.paintTerrain(out, w, cell);   /* v0.1.108 */
        MarshintineSkyFarm.paintTerrain(out, w, cell);   /* v0.1.109 */
        MarshintineUndercity.paintTerrain(out, w, cell);   /* v0.1.136 */
        MarshintineNexusHub.paintTerrain(out, w, cell);   /* v0.1.139 */
        MarshintineLibrary.paintTerrain(out, w, cell);   /* v0.1.142 */
        MarshintineWriting.paintTerrain(out, w, cell);   /* v0.1.143 */
        MarshintineWaystations.paintTerrain(out, w, cell);   /* v0.1.146 */
        MarshintineBees.paintTerrain(out, w, cell);   /* v0.1.150 */
        MarshintineLamps.paintTerrain(out, w, cell);   /* v0.1.151 */
        MarshintineBeds.paintTerrain(out, w, cell);   /* v0.1.153 the quilted blanket of the coloured beds */
        MarshintineDoorArt.paintTerrain(out, w, cell);   /* v0.1.205 the timber door's boards */
        MarshintineLavaArt.paintTerrain(out, w, cell);   /* v0.1.205 molten lava, not the old zig-zags */
        MarshintineBedArt.paintTerrain(out, w, cell);   /* v0.1.205 the Highland Bed's tartan */
        MarshintineIndustry.paintTerrain(out, w, cell);   /* v0.1.228 Pebble Paving */
        MarshintineFlatBlocks.paintTerrain(out, w, cell);   /* v0.1.170 the first flattened blocks (tiles 256 and up) */
        MarshintineHdArt.paintTerrain(out, w, cell);   /* v0.1.207 full-detail repaints of the most-seen faces (last, so they win) */
        return out;
    }

    /** v0.1.180: built-in items past EXT_MAX keep their icons on the icon pages, painted here from their own art at the page's cell size. */
    static void paintPagedBuiltins() {
        for (MarshintineItemRegistry.ItemDef d : MarshintineItemRegistry.all()) {
            if (!MarshintineAtlasMap.pagedId(d.id) || MarshintineItemRegistry.isDynamic(d.id)) continue;
            int S = MarshintineIconPages.CELL_PX;
            int[] art = pagedArt(d.id, S);
            if (art == null) continue;
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(S, S, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            im.setRGB(0, 0, S, S, art, 0, S);
            MarshintineIconPages.paint(d.id, im, -1, d.key);
        }
    }
    /** The picture of a paged built-in at S px: its own art where it has some, else its small icon scaled up. */
    static int[] pagedArt(int id, int S) {
        if (MarshintinePottery.owns(id)) return MarshintinePottery.iconAt(id, S);
        if (MarshintineBottles.owns(id)) return MarshintineBottles.iconAt(id, S);
        if (MarshintineDrying.owns(id)) return MarshintineDrying.iconAt(id, S);
        if (MarshintineLarder.owns(id)) return MarshintineLarder.iconAt(id, S);   /* v0.1.185 */
        if (MarshintineIndustry.drawsIcon(id)) return MarshintineIndustry.iconAt(id, S);   /* v0.1.222 */
        if (MarshintineCozy.owns(id)) return MarshintineCozy.iconAt(id, S);   /* v0.1.188 */
        if (MarshintineLeads.owns(id)) return MarshintineLeads.iconAt(id, S);   /* v0.1.201 */
        if (MarshintineRopes.owns(id)) return MarshintineRopes.iconAt(id, S);   /* v0.1.204 */
        if (MarshintineGoats.owns(id)) return MarshintineGoats.iconAt(id, S);   /* v0.1.210 */
        if (MarshintineCarpentry.owns(id)) return MarshintineCarpentry.iconAt(id, S);   /* v0.1.216 */
        if (MarshintineColour.owns(id)) return MarshintineColour.iconAt(id, S);   /* v0.1.183 the Loom's setts */
        int[] small = icon16(id);
        if (small == null) return null;
        int[] o = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) o[y * S + x] = small[(y * 16 / S) * 16 + x * 16 / S];
        return o;
    }

    /** The items sheet extended with the icons of items EXT_FIRST and up (w x 2h). */
    public static int[] extendItems(int[] px, int w, int h) {
        int[] out = new int[w * h * (MarshintineAtlasMap.ROWS / 16)];   /* v0.1.112: 16 x ROWS */
        System.arraycopy(px, 0, out, 0, Math.min(px.length, w * h));
        int cell = w / 16;
        for (int id = MarshintineAtlasMap.EXT_FIRST; id <= MarshintineAtlasMap.EXT_MAX; id++) {
            int[] icon = icon16(id);
            if (icon == null) continue;
            int[] s = MarshintineAtlasMap.itemSlot(id);
            paint(out, w, s[0] * cell, s[1] * cell, cell, icon);
        }
        paintPagedBuiltins();   /* v0.1.180 built-in items past the extension rows */
        MarshintineLeatherArt.paintItems(out, w, cell);   /* v0.1.152 Minecraft-style leather pictures */
        MarshintineArmourArt.paintItems(out, w, cell);   /* v0.1.153 every other armour set, to match its worn look */
        MarshintineAtlasExt2.fixItems(out, w, cell);   // v0.1.14 texture audit: icons that used to repeat another item's
        MarshintineSeas.paintRods(out, w, cell);   /* v0.1.116: the new rods from the Fishing Rod's own texture, recoloured */
        MarshintineSmokeworks.paintItems(out, w, cell);   /* v0.1.177 the smokeworks at full size */
        MarshintineWoods.paintItems(out, w, cell);   /* v0.1.178 the woods at full size */
        MarshintineColour.paintItems(out, w, cell);   /* v0.1.179 World of Colour at full size */
        MarshintinePottery.paintItems(out, w, cell);   /* v0.1.180 pottery at full size */
        MarshintineBottles.paintItems(out, w, cell);   /* v0.1.181 bottles, jars and pickles at full size */
        return out;
    }

    static void paint(int[] dst, int w, int x0, int y0, int cell, int[] src16) {
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int idx = (y0 + y) * w + x0 + x;
            if (idx >= 0 && idx < dst.length) dst[idx] = src16[(y * 16 / cell) * 16 + (x * 16 / cell)];
        }
    }

    // ---- little drawing helpers --------------------------------------------------------------------------------
    static int hash(int a, int b, int c) { int h = a * 73856093 ^ b * 19349663 ^ c * 83492791; h ^= h >>> 13; h *= 0x5bd1e995; return h ^ (h >>> 15); }
    static int shade(int argb, float k) {
        int a = argb >>> 24, r = Math.min(255, (int) (((argb >> 16) & 255) * k)), g = Math.min(255, (int) (((argb >> 8) & 255) * k)), b = Math.min(255, (int) ((argb & 255) * k));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
    static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
    static void rect(int[] t, int x0, int y0, int x1, int y1, int c) { for (int y = Math.max(0, y0); y <= Math.min(15, y1); y++) for (int x = Math.max(0, x0); x <= Math.min(15, x1); x++) t[y * 16 + x] = c; }
    static void px(int[] t, int x, int y, int c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) t[y * 16 + x] = c; }
    static void noise(int[] t, int seed, float amt) { for (int i = 0; i < 256; i++) if ((t[i] >>> 24) != 0) t[i] = shade(t[i], 1f + ((hash(i, seed, 7) & 255) / 255f - 0.5f) * amt); }

    // ---- terrain faces ------------------------------------------------------------------------------------------
    public static int[] terrain16(int i) {
        int[] t = new int[256];
        switch (i) {
            case T_ROOF_DARK, T_ROOF_MOSSY -> {   // overlapping rounded slates in staggered courses
                int base = 0xFF3B414C, dark = 0xFF262A32, light = 0xFF59616F;
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int course = y / 4, off = (course & 1) * 2, xx = (x + off) % 4, yy = y % 4;
                    int c = yy == 3 ? dark : (yy == 0 ? light : base);
                    if (xx == 3 && yy < 3) c = dark;   // the gap between two slates
                    if (yy == 2 && (xx == 0 || xx == 2)) c = shade(base, 0.9f);
                    t[y * 16 + x] = c;
                }
                noise(t, i, 0.16f);
                if (i == T_ROOF_MOSSY) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int n = hash(x / 2, y / 2, 41) & 15;
                    if (n < 6 || (n < 9 && y % 4 == 3)) t[y * 16 + x] = mix(0xFF4F7C34, 0xFF7BAA4A, ((hash(x, y, 3) & 255) / 255f));
                }
            }
            case T_ROOF_THATCH -> {   // golden barley straw laid in bundles, with a darker binding band
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int s = hash(x, y / 3, 11) & 255;
                    int c = mix(0xFFB08A34, 0xFFE2C062, s / 255f);
                    if (y % 6 == 5) c = mix(0xFF7E5E22, 0xFF94702C, s / 255f);
                    if ((x + y / 2) % 5 == 0) c = shade(c, 0.86f);
                    t[y * 16 + x] = c;
                }
            }
            case T_RUNIC_SIDE, T_RUNIC_TOP -> {   // smooth dressed slate, a carved border and a faintly glowing rune
                for (int k = 0; k < 256; k++) t[k] = 0xFF626874;
                noise(t, i, 0.10f);
                for (int k = 0; k < 16; k++) { px(t, k, 0, 0xFF3E434C); px(t, k, 15, 0xFF3E434C); px(t, 0, k, 0xFF3E434C); px(t, 15, k, 0xFF3E434C); px(t, k, 1, 0xFF7C828E); px(t, 1, k, 0xFF7C828E); }
                int rune = 0xFF8FD4E0, cut = 0xFF40464F;
                if (i == T_RUNIC_SIDE) {   // an original stave rune: an upright with two branches and a hook
                    for (int y = 3; y <= 12; y++) { px(t, 7, y, cut); px(t, 8, y, rune); }
                    for (int k = 0; k < 4; k++) { px(t, 9 + k, 4 + k, rune); px(t, 9 + k, 5 + k, cut); px(t, 6 - k, 8 + k / 2, rune); }
                    px(t, 4, 11, rune); px(t, 5, 12, rune);
                } else {   // a knotwork square
                    for (int k = 3; k <= 12; k++) { px(t, k, 3, rune); px(t, k, 12, rune); px(t, 3, k, rune); px(t, 12, k, rune); }
                    for (int k = 5; k <= 10; k++) { px(t, k, k, cut); px(t, 15 - k, k, rune); }
                }
            }
            case T_PILLAR_SHAFT, T_PILLAR_BASE, T_PILLAR_CAPITAL, T_PILLAR_SINGLE -> {   // fluted stone with moulded ends
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int f = x % 4;
                    t[y * 16 + x] = f == 0 ? 0xFF8A8F98 : f == 1 ? 0xFFC3C7CE : f == 2 ? 0xFFADB2BA : 0xFF9CA1AA;
                }
                noise(t, i, 0.08f);
                boolean base = i == T_PILLAR_BASE || i == T_PILLAR_SINGLE, cap = i == T_PILLAR_CAPITAL || i == T_PILLAR_SINGLE;
                if (base) { rect(t, 0, 12, 15, 15, 0xFFB9BDC4); rect(t, 0, 12, 15, 12, 0xFFD6D9DE); rect(t, 0, 15, 15, 15, 0xFF7E838C); rect(t, 0, 13, 15, 13, 0xFF969BA4); }
                if (cap) { rect(t, 0, 0, 15, 3, 0xFFB9BDC4); rect(t, 0, 0, 15, 0, 0xFFD6D9DE); rect(t, 0, 3, 15, 3, 0xFF7E838C); rect(t, 0, 2, 15, 2, 0xFF969BA4); }
            }
            case T_PILLAR_END -> {   // the round end of the column
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    t[y * 16 + x] = d < 2 ? 0xFF9CA1AA : d < 5 ? 0xFFB9BDC4 : d < 6 ? 0xFF8A8F98 : 0xFFADB2BA;
                }
                noise(t, i, 0.08f);
            }
            case T_BATTLE -> {   // big dressed blocks of castle stone
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int row = y / 8, xx = (x + (row == 1 ? 4 : 0)) % 8, yy = y % 8;
                    int c = (yy == 7 || xx == 7) ? 0xFF4C5059 : (yy == 0 || xx == 0) ? 0xFF9A9FA8 : 0xFF7B808A;
                    t[y * 16 + x] = c;
                }
                noise(t, i, 0.14f);
            }
            case T_IRON -> {   // dark hammered wrought iron
                for (int k = 0; k < 256; k++) t[k] = 0xFF34363C;
                noise(t, i, 0.35f);
                for (int k = 0; k < 6; k++) px(t, hash(k, 1, i) & 15, hash(k, 2, i) & 15, 0xFF5A5E68);
            }
            case T_FRAME_WOOD, T_RACK_WOOD -> {   // wood grain running along the board
                int a = i == T_RACK_WOOD ? 0xFF5E3C20 : 0xFF8A5A30, b = i == T_RACK_WOOD ? 0xFF7A5030 : 0xFFB27A44;
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    float g = (float) (0.5 + 0.5 * Math.sin(y * 1.3 + Math.sin(x * 0.4 + i) * 1.6));
                    t[y * 16 + x] = mix(a, b, g);
                }
                noise(t, i, 0.10f);
            }
            case T_FRAME_BACK -> {   // tanned Coo leather
                for (int k = 0; k < 256; k++) t[k] = 0xFF8A5530;
                noise(t, i, 0.22f);
                for (int k = 1; k < 15; k += 3) { px(t, k, 1, 0xFFC08A55); px(t, k, 14, 0xFFC08A55); }
            }
            case T_BARREL_SIDE -> {   // curved staves held by two iron hoops
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int st = x / 4, xx = x % 4;
                    int c = mix(0xFF7E5230, 0xFFA8743F, ((hash(st, 0, 5) & 127) + 64) / 255f);
                    if (xx == 3) c = 0xFF4E321C;
                    t[y * 16 + x] = c;
                }
                noise(t, i, 0.10f);
                for (int x = 0; x < 16; x++) { px(t, x, 2, 0xFF3A3C42); px(t, x, 3, 0xFF62666E); px(t, x, 12, 0xFF3A3C42); px(t, x, 13, 0xFF62666E); }
            }
            case T_BARREL_TOP -> {   // a round lid of planks inside a hoop
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    int c = d > 7.2 ? 0xFF3A3C42 : d > 6.3 ? 0xFF62666E : (x % 5 == 4 ? 0xFF5A3A20 : mix(0xFF8A5A30, 0xFFB27A44, ((hash(x / 5, 3, 9) & 127) + 64) / 255f));
                    t[y * 16 + x] = c;
                }
                noise(t, i, 0.08f);
            }
            case T_CRATE_SIDE, T_CRATE_TOP -> {   // rough planks with a frame (and a cross brace on the sides)
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int c = mix(0xFF9A7040, 0xFFC4955A, ((hash(0, y / 4, 13) & 127) + 64) / 255f);
                    if (y % 4 == 3) c = 0xFF6A4A28;
                    t[y * 16 + x] = c;
                }
                noise(t, i, 0.12f);
                for (int k = 0; k < 16; k++) { px(t, k, 0, 0xFF5A3C20); px(t, k, 15, 0xFF5A3C20); px(t, 0, k, 0xFF5A3C20); px(t, 15, k, 0xFF5A3C20);
                    px(t, k, 1, 0xFF7A5430); px(t, 1, k, 0xFF7A5430); px(t, 14, k, 0xFF7A5430); px(t, k, 14, 0xFF7A5430); }
                if (i == T_CRATE_SIDE) for (int k = 2; k < 14; k++) { px(t, k, k, 0xFF7A5430); px(t, k, 15 - k, 0xFF7A5430); }
            }
            case T_STAINED -> {   // leaded glass: dark lead cames in a diamond lattice round pale see-through panes
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    boolean lead = ((x + y) % 8 == 0) || ((x - y + 16) % 8 == 0) || x == 0 || y == 0 || x == 15 || y == 15;
                    boolean glint = (x + y) % 8 == 3 && x > 2 && x < 7;
                    t[y * 16 + x] = lead ? 0xFF3C3E44 : glint ? 0xE0FFFFFF : 0x9AF4F6F8;
                }
            }
            case T_CANDLE -> { for (int k = 0; k < 256; k++) t[k] = 0xFFF2E6C8; noise(t, i, 0.06f); }
            case T_STAND_BASE -> { for (int k = 0; k < 256; k++) t[k] = 0xFF6C717C; noise(t, i, 0.12f); for (int k = 0; k < 16; k++) { px(t, k, 0, 0xFF8E939D); px(t, k, 15, 0xFF4C5059); } }
            case T_COFFER_SIDE, T_COFFER_TOP -> {   // dark carved slate banded with a cold violet mist-glow
                for (int k = 0; k < 256; k++) t[k] = 0xFF2E2A38;
                noise(t, i, 0.18f);
                for (int k = 0; k < 16; k++) { px(t, k, 0, 0xFF1A1722); px(t, k, 15, 0xFF1A1722); px(t, 0, k, 0xFF1A1722); px(t, 15, k, 0xFF1A1722); }
                if (i == T_COFFER_SIDE) {
                    for (int x = 1; x < 15; x++) { px(t, x, 6, 0xFF9A6AE0); px(t, x, 7, 0xFFC8A8FF); px(t, x, 8, 0xFF7A4AC0); }   // the lid seam glows
                    rect(t, 6, 9, 9, 12, 0xFF4A4458); rect(t, 7, 10, 8, 11, 0xFFC8A8FF);   // a rune clasp
                } else {
                    for (int k = 3; k <= 12; k++) { px(t, k, 3, 0xFF7A4AC0); px(t, k, 12, 0xFF7A4AC0); px(t, 3, k, 0xFF7A4AC0); px(t, 12, k, 0xFF7A4AC0); }
                    rect(t, 6, 6, 9, 9, 0xFFC8A8FF); px(t, 7, 7, 0xFFFFFFFF);
                }
            }
            default -> { for (int k = 0; k < 256; k++) t[k] = 0xFF808080; }
        }
        return t;
    }

    // ---- item icons -------------------------------------------------------------------------------------------
    /** Icon of a v0.1.13 item (324..347), or null. Items EXT_FIRST and up also go through {@link MarshintineAtlasExt2}. */
    public static int[] icon16(int id) {
        if (MarshintineFlatBlocks.isFlat(id)) return MarshintineFlatBlocks.icon16(id);   /* v0.1.170 */
        if (id < MarshintineDecor.FIRST_ITEM) return null;
        if (id > MarshintineDecor.LAST_ITEM) return MarshintineAtlasExt2.icon16(id);
        int[] t = new int[256];
        int O = 0xFF1E1A24;   // outline
        switch (id) {
            case MarshintineDecor.DARK_ROOF, MarshintineDecor.MOSSY_ROOF, MarshintineDecor.THATCH_ROOF -> {   // a wedge of roof
                int[] face = terrain16(id == MarshintineDecor.DARK_ROOF ? T_ROOF_DARK : id == MarshintineDecor.MOSSY_ROOF ? T_ROOF_MOSSY : T_ROOF_THATCH);
                for (int y = 2; y <= 13; y++) for (int x = 1; x <= 14; x++) {
                    int top = 13 - (x - 1) * 11 / 13;   // the slope rises to the right
                    if (y >= top) t[y * 16 + x] = y == top ? shade(face[y * 16 + x], 1.25f) : face[y * 16 + x];
                }
                for (int x = 1; x <= 14; x++) px(t, x, 14, O);
                for (int y = 2; y <= 14; y++) px(t, 15, y, O);
            }
            case MarshintineDecor.RUNIC_SLATE, MarshintineDecor.BATTLEMENT, MarshintineDecor.BARREL, MarshintineDecor.LARGE_CRATE, MarshintineDecor.VEIL_COFFER -> {   // a little cube
                int side = id == MarshintineDecor.RUNIC_SLATE ? T_RUNIC_SIDE : id == MarshintineDecor.BATTLEMENT ? T_BATTLE : id == MarshintineDecor.BARREL ? T_BARREL_SIDE : id == MarshintineDecor.VEIL_COFFER ? T_COFFER_SIDE : T_CRATE_SIDE;
                int top = id == MarshintineDecor.RUNIC_SLATE ? T_RUNIC_TOP : id == MarshintineDecor.BATTLEMENT ? T_BATTLE : id == MarshintineDecor.BARREL ? T_BARREL_TOP : id == MarshintineDecor.VEIL_COFFER ? T_COFFER_TOP : T_CRATE_TOP;
                cube(t, terrain16(top), terrain16(side));
                if (id == MarshintineDecor.BATTLEMENT) { rect(t, 0, 0, 15, 4, 0); rect(t, 5, 0, 10, 4, 0); rect(t, 1, 2, 4, 5, 0xFF8A8F98); rect(t, 11, 2, 14, 5, 0xFF8A8F98); }
            }
            case MarshintineDecor.FLUTED_PILLAR -> {
                int[] s = terrain16(T_PILLAR_SINGLE);
                for (int y = 0; y < 16; y++) for (int x = 4; x <= 11; x++) t[y * 16 + x] = s[y * 16 + (x - 4) * 2];
                rect(t, 3, 0, 12, 1, 0xFFD6D9DE); rect(t, 3, 14, 12, 15, 0xFFB9BDC4);
            }
            case MarshintineDecor.CHANDELIER -> {
                for (int y = 0; y <= 6; y++) px(t, 7, y, 0xFF4A4D55);
                rect(t, 2, 9, 13, 9, 0xFF34363C); rect(t, 2, 10, 13, 10, 0xFF5A5E68);
                for (int k : new int[]{2, 6, 9, 13}) { rect(t, k, 6, k, 8, 0xFFF2E6C8); px(t, k, 5, 0xFFFFB84A); px(t, k, 4, 0xFFFFE89A); }
                px(t, 7, 11, 0xFF34363C); px(t, 7, 12, 0xFF34363C);
            }
            case MarshintineDecor.SCONCE -> {
                rect(t, 2, 3, 4, 12, 0xFF34363C); rect(t, 5, 9, 9, 10, 0xFF5A5E68);
                rect(t, 9, 5, 10, 8, 0xFFF2E6C8); px(t, 9, 4, 0xFFFFB84A); px(t, 10, 3, 0xFFFFE89A); px(t, 9, 3, 0xFFFFE89A);
            }
            case MarshintineDecor.ITEM_FRAME -> {
                rect(t, 1, 1, 14, 14, 0xFF8A5A30); rect(t, 3, 3, 12, 12, 0xFF8A5530); noise(t, id, 0.15f);
                rect(t, 1, 1, 14, 1, 0xFFB27A44); rect(t, 1, 1, 1, 14, 0xFFB27A44); rect(t, 1, 14, 14, 14, 0xFF5A3A20); rect(t, 14, 1, 14, 14, 0xFF5A3A20);
            }
            case MarshintineDecor.ARMOR_STAND -> {
                rect(t, 7, 1, 8, 13, 0xFF8A5A30); rect(t, 4, 4, 11, 5, 0xFF8A5A30); rect(t, 6, 0, 9, 2, 0xFFB27A44);
                rect(t, 5, 9, 10, 9, 0xFF8A5A30); rect(t, 3, 14, 12, 15, 0xFF6C717C);
            }
            case MarshintineDecor.WEAPON_RACK -> {
                rect(t, 1, 7, 14, 10, 0xFF6A4424); noise(t, id, 0.12f);
                rect(t, 3, 5, 4, 6, 0xFF3A3C42); rect(t, 11, 5, 12, 6, 0xFF3A3C42);
                for (int k = 0; k < 9; k++) px(t, 3 + k, 12 - k, 0xFFC9CED6);
                px(t, 2, 13, 0xFF5E3C20); px(t, 3, 13, 0xFF5E3C20);
            }
            case MarshintineDecor.PEAT_AMBER_DYE -> {   // a heap of amber powder
                for (int y = 6; y <= 13; y++) for (int x = 2; x <= 13; x++) if (Math.abs(x - 7.5) < (y - 4) * 0.9) t[y * 16 + x] = mix(0xFFB06A1E, 0xFFE8A040, (hash(x, y, 2) & 255) / 255f);
                rect(t, 2, 14, 13, 14, 0xFF7A4A18);
            }
            default -> {
                int k = id - MarshintineDecor.STAINED_GLASS;
                if (k >= 0 && k < 5) {   // a leaded glass block
                    int[] g = terrain16(T_STAINED); float[] c = MarshintineDecor.TINTS[k];
                    for (int y = 1; y <= 14; y++) for (int x = 1; x <= 14; x++) { int p = g[y * 16 + x] | 0xFF000000; t[y * 16 + x] = tint(p, c); }
                    break;
                }
                k = id - MarshintineDecor.STAINED_PANE;
                if (k >= 0 && k < 5) {   // a thin upright pane
                    float[] c = MarshintineDecor.TINTS[k];
                    for (int y = 0; y < 16; y++) for (int x = 6; x <= 9; x++) t[y * 16 + x] = (x == 6 || x == 9 || y == 0 || y == 15) ? 0xFF3C3E44 : tint(0xFFF0F4F6, c);
                    break;
                }
                return null;
            }
        }
        return t;
    }

    static int tint(int argb, float[] c) {
        int r = (int) (((argb >> 16) & 255) * c[0]), g = (int) (((argb >> 8) & 255) * c[1]), b = (int) ((argb & 255) * c[2]);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** A small isometric-ish cube icon from a top and a side face. */
    static void cube(int[] t, int[] top, int[] side) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = 0;
            if (y < 5 && Math.abs(x - 7.5) < 8 - Math.abs(y - 2.5) * 2.6) c = shade(top[(y * 3) * 16 + x], 1.1f);
            else if (y >= 4 && y <= 15 && x >= 1 && x <= 14) c = shade(side[((y - 4) * 16 / 12) * 16 + x], x < 8 ? 0.95f : 0.75f);
            t[y * 16 + x] = c;
        }
    }
}
