package xyz.etworks.marshintine;

/**
 * Alpha v0.1.172 Glassworks II: copper as a building metal (blocks, cut copper, copper glass, panes, doors and
 * trapdoors, all weathering and waxable), glass doors and trapdoors, and bars in four more metals.
 *
 * <p>Like the first Glassworks, every block is a flattened block. Copper weathers through the chains kept by
 * {@link MarshintineGlassworks}: Copper, Tarnished, Weathered, Verdigris, each with a waxed twin. Doors stand on the
 * Heavy Slate Door (242) and trapdoors on the Trapdoor (243), so they take facing, both halves, collision and Marshdust
 * signals from blocks that already have them; the ones with the hand-open flag also open with a click. Stairs, slabs,
 * walls and the rest of every new cube are cut at the Mason's Bench (v0.1.172 opened it to flattened blocks).</p>
 */
public final class MarshintineGlassworks2 {
    private MarshintineGlassworks2() {}

    public static final int FIRST = 853;
    public static final int COPPER_BLOCK = 853, CUT_COPPER = 861, COPPER_GLASS = 869, COPPER_GLASS_PANE = 877, COPPER_DOOR = 885, COPPER_TRAPDOOR = 893;
    /** Each copper family: four stages from its base id, then four waxed. */
    public static final int[] FAMILIES = {COPPER_BLOCK, CUT_COPPER, COPPER_GLASS, COPPER_GLASS_PANE, COPPER_DOOR, COPPER_TRAPDOOR};
    public static final int ROSE_GOLD_BARS = 901, HEARTSTEEL_BARS = 902, VOIDSILVER_BARS = 903, RUSTED_IRON_BARS = 904;
    public static final int TIMBER_GLASS_DOOR = 905, LEADED_GLASS_DOOR = 906, IRON_GLASS_DOOR = 907, TIMBER_GLASS_TRAPDOOR = 908, IRON_GLASS_TRAPDOOR = 909;
    public static final int LAST = 909;

    /** Terrain extension tiles 291..326. */
    public static final int T_BLOCK = 291, T_CUT = 295, T_CGLASS = 299, T_DOOR_TOP = 303, T_DOOR_BOT = 307, T_TRAP = 311, T_BARS = 315,
            T_GDOOR_TOP = 319, T_GDOOR_BOT = 322, T_GTRAP = 325, TILE_LAST = 326;

    static final String[] STAGE = {"", "TARNISHED ", "WEATHERED ", "VERDIGRIS "};
    static final String[] STAGE_KEY = {"", "tarnished_", "weathered_", "verdigris_"};
    /** Copper colours by stage: {base, light, dark}. */
    static final int[][] CU = {{0xFFC8754A, 0xFFEFA67A, 0xFF8A4A2C}, {0xFF9A5A3A, 0xFFC07A54, 0xFF6A3A24}, {0xFF6F8A6A, 0xFF96AE8C, 0xFF4E6248}, {0xFF4FA88A, 0xFF7ED0B2, 0xFF2F7A62}};
    /** Copper glass tints by stage: amber, brown, dusky green, verdigris teal. */
    static final int[] CU_GLASS = {0xD08A3A, 0x8E5A32, 0x6E8A5A, 0x4FA88A};

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }

    static final int STONE = MarshintineStates114.STONE_HOST, GLASS = 26, PANE = 69, GRATE = 44, DOOR = MarshintineNewBlocks.SLATE_DOOR, TRAP = MarshintineNewBlocks.TRAPDOOR, TIMBER_DOOR = 33, PLANKS = 10;

    private static void def(int id, String key, String name, int carrier, int top, int side, int bottom, String about, int shape, boolean translucent, int mineAs, int soundAs, int flags) {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(id, key, name, carrier, top, side, bottom, about, shape, translucent, mineAs, soundAs, flags));
    }

    static void register() {
        String keep = "Beeswax keeps it as it is; an axe scrapes it back a stage";
        for (int w = 0; w < 2; w++) for (int s = 0; s < 4; s++) {
            int o = s + w * 4;
            String wk = w == 1 ? "waxed_" : "", wn = w == 1 ? "WAXED " : "", wa = w == 1 ? "Waxed: it stays as it is until an axe takes the wax off" : keep;
            def(COPPER_BLOCK + o, wk + STAGE_KEY[s] + "copper_block", wn + STAGE[s] + "BLOCK OF COPPER", STONE, T_BLOCK + s, T_BLOCK + s, T_BLOCK + s,
                    (s == 0 && w == 0 ? "Craft: four Copper Coins make 1 (and it breaks back into four). " : "") + "Copper beaten into plates. " + wa, MarshintineFlatBlocks.SHAPE_CUBE, false, STONE, GRATE, 0);
            def(CUT_COPPER + o, wk + STAGE_KEY[s] + "cut_copper", wn + STAGE[s] + "CUT COPPER", STONE, T_CUT + s, T_CUT + s, T_CUT + s,
                    "Craft: four Blocks of Copper of one stage make 4. Cut it into stairs and slabs at a Mason's Bench. " + wa, MarshintineFlatBlocks.SHAPE_CUBE, false, STONE, GRATE, 0);
            def(COPPER_GLASS + o, wk + STAGE_KEY[s] + "copper_glass", wn + STAGE[s] + "COPPER GLASS", GLASS, T_CGLASS + s, T_CGLASS + s, T_CGLASS + s,
                    (s == 0 && w == 0 ? "Craft: eight Clear Glass round a Copper Coin make 8. " : "") + "Glass with copper drawn through it; it ages with the copper, amber to verdigris. " + wa, MarshintineFlatBlocks.SHAPE_CUBE, true, GLASS, GLASS, 0);
            def(COPPER_GLASS_PANE + o, wk + STAGE_KEY[s] + "copper_glass_pane", wn + STAGE[s] + "COPPER GLASS PANE", PANE, T_CGLASS + s, T_CGLASS + s, T_CGLASS + s,
                    "Craft: six Copper Glass of one stage in two rows make 16. " + wa, MarshintineFlatBlocks.SHAPE_PANE, true, PANE, PANE, 0);
            def(COPPER_DOOR + o, wk + STAGE_KEY[s] + "copper_door", wn + STAGE[s] + "COPPER DOOR", DOOR, T_DOOR_TOP + s, T_DOOR_BOT + s, T_DOOR_BOT + s,
                    (s == 0 && w == 0 ? "Craft: six Copper Coins in two columns make 3. " : "") + "Opens by hand or by a Marshdust signal. " + wa, MarshintineFlatBlocks.SHAPE_DOOR, false, DOOR, GRATE, MarshintineFlatBlocks.FLAG_HAND_OPEN);
            def(COPPER_TRAPDOOR + o, wk + STAGE_KEY[s] + "copper_trapdoor", wn + STAGE[s] + "COPPER TRAPDOOR", TRAP, T_TRAP + s, T_TRAP + s, T_TRAP + s,
                    (s == 0 && w == 0 ? "Craft: two Blocks of Copper side by side make 2. " : "") + "Opens by hand or by a Marshdust signal. " + wa, MarshintineFlatBlocks.SHAPE_TRAPDOOR, false, TRAP, GRATE, MarshintineFlatBlocks.FLAG_HAND_OPEN);
        }
        for (int f : FAMILIES) MarshintineGlassworks.chain(new int[]{f, f + 1, f + 2, f + 3}, new int[]{f + 4, f + 5, f + 6, f + 7});
        String[][] bars = {{"rose_gold_bars", "ROSE-GOLD BARS", "Craft: six Rose Gold in two rows make 16. Warm bars for a fine gate"},
                {"heartsteel_bars", "HEARTSTEEL BARS", "Craft: six Heartsteel in two rows make 16. Dark red steel with a glint of gold"},
                {"voidsilver_bars", "VOIDSILVER BARS", "Craft: six Voidsilver Ingots in two rows make 16. Pale bars with a faint violet sheen"},
                {"rusted_iron_bars", "RUSTED IRON BARS", "Craft: Wrought Iron Bars and Rose Dust side by side. Old bars gone to rust, for ruins and cellars"}};
        for (int i = 0; i < 4; i++) def(ROSE_GOLD_BARS + i, bars[i][0], bars[i][1], GRATE, T_BARS + i, T_BARS + i, T_BARS + i, bars[i][2], MarshintineFlatBlocks.SHAPE_BARS, false, GRATE, GRATE, 0);
        def(TIMBER_GLASS_DOOR, "timber_glass_door", "TIMBER GLASS DOOR", DOOR, T_GDOOR_TOP, T_GDOOR_BOT, T_GDOOR_BOT,
                "Craft: two Clear Glass over four planks (two columns) make 3. A timber door glazed in its top half", MarshintineFlatBlocks.SHAPE_DOOR, true, TIMBER_DOOR, PLANKS, MarshintineFlatBlocks.FLAG_HAND_OPEN);
        def(LEADED_GLASS_DOOR, "leaded_glass_door", "LEADED GLASS DOOR", DOOR, T_GDOOR_TOP + 1, T_GDOOR_BOT + 1, T_GDOOR_BOT + 1,
                "Craft: two Diamond-Leaded Glass over four planks make 3. A timber door with leaded lights", MarshintineFlatBlocks.SHAPE_DOOR, true, TIMBER_DOOR, PLANKS, MarshintineFlatBlocks.FLAG_HAND_OPEN);
        def(IRON_GLASS_DOOR, "iron_glass_door", "IRON GLASS DOOR", DOOR, T_GDOOR_TOP + 2, T_GDOOR_BOT + 2, T_GDOOR_BOT + 2,
                "Craft: two Clear Glass over four Cobalt Ingots make 3. Iron-framed glass that only a Marshdust signal opens", MarshintineFlatBlocks.SHAPE_DOOR, true, DOOR, GRATE, 0);
        def(TIMBER_GLASS_TRAPDOOR, "timber_glass_trapdoor", "TIMBER GLASS TRAPDOOR", TRAP, T_GTRAP, T_GTRAP, T_GTRAP,
                "Craft: plank, glass, plank in two rows make 2. A glazed hatch that opens by hand", MarshintineFlatBlocks.SHAPE_TRAPDOOR, true, TRAP, PLANKS, MarshintineFlatBlocks.FLAG_HAND_OPEN);
        def(IRON_GLASS_TRAPDOOR, "iron_glass_trapdoor", "IRON GLASS TRAPDOOR", TRAP, T_GTRAP + 1, T_GTRAP + 1, T_GTRAP + 1,
                "Craft: Cobalt Ingot, glass, Cobalt Ingot in two rows make 2. Only a Marshdust signal opens it", MarshintineFlatBlocks.SHAPE_TRAPDOOR, true, TRAP, GRATE, 0);
    }

    // ---- crafting ---------------------------------------------------------------------------------------------------
    static final int COIN = 472, COBALT = 85, ROSE_GOLD = 87, VOIDSILVER = 412, ROSE_DUST = 35;

    public static int[] recipe(int[] p, int h, int w) {
        int n = h * w;
        if (h == 3 && w == 3) {
            boolean ring = true; for (int i = 0; i < 9; i++) if (i != 4 && p[i] != GLASS) ring = false;
            if (ring && p[4] == COIN) return new int[]{COPPER_GLASS, 8};
        }
        if (h == 1 && w == 1 && p[0] == COPPER_BLOCK) return new int[]{COIN, 4};
        if (h == 2 && w == 2 && same(p, 4)) {
            for (int s = 0; s < 4; s++) if (p[0] == COPPER_BLOCK + s) return new int[]{CUT_COPPER + s, 4};
            if (p[0] == COIN) return new int[]{COPPER_BLOCK, 1};   // (nine coins already change up to a silver-plated one)
        }
        if (h == 2 && w == 3 && same(p, 6)) {
            for (int s = 0; s < 4; s++) if (p[0] == COPPER_GLASS + s) return new int[]{COPPER_GLASS_PANE + s, 16};
            if (p[0] == ROSE_GOLD) return new int[]{ROSE_GOLD_BARS, 16};
            if (p[0] == MarshintineHeartsteel.HEARTSTEEL) return new int[]{HEARTSTEEL_BARS, 16};
            if (p[0] == VOIDSILVER) return new int[]{VOIDSILVER_BARS, 16};
        }
        if (h == 3 && w == 2) {
            if (same(p, 6) && p[0] == COIN) return new int[]{COPPER_DOOR, 3};
            if (p[2] == PLANKS && p[3] == PLANKS && p[4] == PLANKS && p[5] == PLANKS) {
                if (p[0] == GLASS && p[1] == GLASS) return new int[]{TIMBER_GLASS_DOOR, 3};
                if (p[0] == MarshintineGlassworks.GLASS0 + 3 && p[1] == MarshintineGlassworks.GLASS0 + 3) return new int[]{LEADED_GLASS_DOOR, 3};
            }
            if (p[0] == GLASS && p[1] == GLASS && p[2] == COBALT && p[3] == COBALT && p[4] == COBALT && p[5] == COBALT) return new int[]{IRON_GLASS_DOOR, 3};
        }
        if (h == 2 && w == 3) {
            if (p[0] == PLANKS && p[1] == GLASS && p[2] == PLANKS && p[3] == PLANKS && p[4] == GLASS && p[5] == PLANKS) return new int[]{TIMBER_GLASS_TRAPDOOR, 2};
            if (p[0] == COBALT && p[1] == GLASS && p[2] == COBALT && p[3] == COBALT && p[4] == GLASS && p[5] == COBALT) return new int[]{IRON_GLASS_TRAPDOOR, 2};
        }
        if (h == 1 && w == 2 && p[0] == COPPER_BLOCK && p[1] == COPPER_BLOCK) return new int[]{COPPER_TRAPDOOR, 2};
        if (h == 1 && w == 2 && n == 2 && ((p[0] == MarshintineGlassworks.IRON_BARS && p[1] == ROSE_DUST) || (p[1] == MarshintineGlassworks.IRON_BARS && p[0] == ROSE_DUST))) return new int[]{RUSTED_IRON_BARS, 1};
        return null;
    }
    private static boolean same(int[] p, int n) { for (int i = 1; i < n; i++) if (p[i] != p[0]) return false; return p[0] != 0; }

    // ---- pictures -----------------------------------------------------------------------------------------------------
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = T_BLOCK; t <= TILE_LAST; t++) {
            int[] at = MarshintineAtlasExt.tile(t);
            MarshintineAtlasExt.paint(sheet, w, at[0] * cell, at[1] * cell, cell, face16(t));
        }
    }

    static int h(int x, int y, int s) { return MarshintineAtlasExt.hash(x, y, s); }
    static int shade(int c, float k) { return MarshintineAtlasExt.shade(c, k); }
    static int mix(int a, int b, float t) { return MarshintineAtlasExt.mix(a, b, t); }
    static int argb(int al, int rgb) { return (Math.max(0, Math.min(255, al)) << 24) | (rgb & 0xFFFFFF); }

    /** Copper plate: a bevelled edge, hammer marks, and patches of the next stage creeping in. */
    static int[] plate(int s, boolean cut) {
        int[] t = new int[256], c = CU[s];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int lx = cut ? x & 7 : x, ly = cut ? y & 7 : y, sz = cut ? 7 : 15;
            int col = c[0];
            if (lx == 0 || ly == 0) col = c[1];
            else if (lx == sz || ly == sz) col = c[2];
            else if ((h(x / 2, y / 2, 3 + s) & 15) == 0) col = shade(c[0], 1.08f);   // hammer marks
            col = shade(col, 1f + ((h(x, y, 9) & 15) - 7) / 120f);
            if (s < 3 && (h(x, y, 40 + s) & 31) == 0) col = CU[s + 1][0];           // the next stage creeping in
            t[y * 16 + x] = col;
        }
        return t;
    }

    static int[] copperGlass(int s) {
        int[] b = MarshintineGlassworks.base(), t = new int[256];
        int rgb = CU_GLASS[s], wire = CU[s][1];
        for (int i = 0; i < 256; i++) {
            int x = i & 15, y = i >> 4;
            boolean frame = (b[i] >>> 24) >= 200;
            boolean thread = Math.floorMod(x + (int) Math.round(1.6 * Math.sin(y * 0.7 + x * 0.2)), 5) == 0 && !frame;
            t[i] = frame ? mix(b[i] | 0xFF000000, CU[s][0], 0.5f) : thread ? wire : (b[i] >>> 24) > 40 ? argb(200, mix(0xFFFFFFFF, 0xFF000000 | rgb, 0.4f)) : argb(128, rgb);
        }
        return t;
    }

    /** A door half: a frame and panels (the top half with a small barred window when barred is set). */
    static int[] doorHalf(int frame, int light, int dark, int panel, boolean top, int[] glass) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean edge = x <= 1 || x >= 14 || (top ? y <= 1 : y >= 14);
            boolean rail = !top && (y == 6 || y == 7);
            boolean muntin = top && glass != null && (x == 7 || x == 8 || y == 8);
            int c;
            if (edge || rail || muntin) c = (x <= 1 || y <= 1) ? light : (x >= 14 || y >= 14) ? dark : frame;
            else if (top && glass != null) c = glass[y * 16 + x];
            else c = (x == 3 || y == (top ? 3 : 9)) ? shade(panel, 1.12f) : (x == 12 || y == (top ? 12 : 12)) ? shade(panel, 0.82f) : panel;
            t[y * 16 + x] = c;
        }
        if (!top) { t[8 * 16 + 12] = 0xFFE6D08A; t[8 * 16 + 11] = 0xFFB89A50; }   // the handle
        return t;
    }

    static int[] trapdoor(int frame, int light, int dark, int[] glass) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean bar = x <= 1 || x >= 14 || y <= 1 || y >= 14 || x == 7 || x == 8 || y == 7 || y == 8;
            int c;
            if (bar) c = (x <= 1 || y <= 1) ? light : (x >= 14 || y >= 14) ? dark : frame;
            else c = glass != null ? glass[y * 16 + x] : ((x + y) % 4 == 0 ? 0 : frame);   // copper: a grille of small holes
            t[y * 16 + x] = c;
        }
        return t;
    }

    static int[] clearGlassPanel() {
        int[] b = MarshintineGlassworks.base(), t = new int[256];
        for (int i = 0; i < 256; i++) t[i] = (b[i] >>> 24) > 40 && (b[i] >>> 24) < 200 ? argb(170, 0xF4FBFF) : argb(60, 0xD6E8EE);
        return t;
    }

    public static int[] face16(int tile) {
        if (tile >= T_BLOCK && tile < T_BLOCK + 4) return plate(tile - T_BLOCK, false);
        if (tile >= T_CUT && tile < T_CUT + 4) return plate(tile - T_CUT, true);
        if (tile >= T_CGLASS && tile < T_CGLASS + 4) return copperGlass(tile - T_CGLASS);
        if (tile >= T_DOOR_TOP && tile < T_DOOR_TOP + 4) {
            int[] c = CU[tile - T_DOOR_TOP]; int[] win = new int[256];
            for (int i = 0; i < 256; i++) { int x = i & 15; win[i] = x % 3 == 1 ? c[2] : 0; }   // a barred window in the top half
            return doorHalf(c[0], c[1], c[2], shade(c[0], 0.94f), true, win);
        }
        if (tile >= T_DOOR_BOT && tile < T_DOOR_BOT + 4) { int[] c = CU[tile - T_DOOR_BOT]; return doorHalf(c[0], c[1], c[2], shade(c[0], 0.94f), false, null); }
        if (tile >= T_TRAP && tile < T_TRAP + 4) { int[] c = CU[tile - T_TRAP]; return trapdoor(c[0], c[1], c[2], null); }
        if (tile >= T_BARS && tile < T_BARS + 4) {
            int[][] m = {{0xFFE0A07A, 0xFFFFD8B8, 0xFF9A5E44}, {0xFF8A1E24, 0xFFE0B040, 0xFF4A0E12}, {0xFFB8B4C8, 0xFFEAE6FA, 0xFF7A7690}, {0xFF8A4A26, 0xFFB06A3A, 0xFF4A2A18}};
            int k = tile - T_BARS;
            int[] f = MarshintineGlassworks.bars(m[k][0], m[k][1], m[k][2]);
            if (k == 3) for (int i = 0; i < 256; i++) if ((f[i] >>> 24) != 0 && (h(i, 7, 7) & 3) == 0) f[i] = 0xFF6E3A1E;   // flaking rust
            return f;
        }
        int wood = 0xFF8A6238, woodL = 0xFFB08A58, woodD = 0xFF5A3E22, iron = 0xFF3A3C40, ironL = 0xFF5E6268, ironD = 0xFF22242A;
        if (tile >= T_GDOOR_TOP && tile < T_GDOOR_TOP + 3) {
            int k = tile - T_GDOOR_TOP;
            int[] glass = k == 1 ? MarshintineGlassworks.face16(MarshintineGlassworks.TILE_FIRST + 3) : clearGlassPanel();
            return k == 2 ? doorHalf(iron, ironL, ironD, iron, true, glass) : doorHalf(wood, woodL, woodD, wood, true, glass);
        }
        if (tile >= T_GDOOR_BOT && tile < T_GDOOR_BOT + 3) {
            int k = tile - T_GDOOR_BOT;
            int[] f = k == 2 ? doorHalf(iron, ironL, ironD, shade(iron, 1.1f), false, null) : doorHalf(wood, woodL, woodD, shade(wood, 1.05f), false, null);
            if (k == 1) for (int y = 9; y <= 12; y++) for (int x = 4; x <= 11; x++) if (Math.abs(x - 7.5) + Math.abs(y - 10.5) < 2.6) f[y * 16 + x] = shade(wood, 0.8f);   // a carved diamond to match its leaded lights
            return f;
        }
        if (tile == T_GTRAP) return trapdoor(wood, woodL, woodD, clearGlassPanel());
        if (tile == T_GTRAP + 1) return trapdoor(iron, ironL, ironD, clearGlassPanel());
        return new int[256];
    }

    /** Item pictures: cubes for blocks, faces for panes, bars and trapdoors, a whole door (both halves) for doors. */
    public static int[] icon16(MarshintineFlatBlocks.Def d) {
        int[] side = face16(d.side());
        int[] vis = side.clone();
        if (d.translucent()) for (int i = 0; i < 256; i++) { int a = vis[i] >>> 24; vis[i] = a == 0 ? 0x40DDEBF0 : argb(Math.max(a, 130), vis[i]); }
        if (MarshintineGlassworks.waxed(d.id())) { vis[13 * 16 + 13] = 0xFFE8B84A; vis[13 * 16 + 14] = 0xFFE8B84A; vis[14 * 16 + 13] = 0xFFE8B84A; vis[12 * 16 + 14] = 0xFFFFF4C8; }
        switch (d.shape()) {
            case MarshintineFlatBlocks.SHAPE_CUBE -> {
                int[] t = new int[256]; int[] top = d.translucent() ? vis : face16(d.top());
                MarshintineAtlasExt.cube(t, top, vis);
                if (MarshintineGlassworks.waxed(d.id())) { t[14 * 16 + 13] = 0xFFE8B84A; t[14 * 16 + 14] = 0xFFFFF4C8; t[15 * 16 + 13] = 0xFFE8B84A; }
                return t;
            }
            case MarshintineFlatBlocks.SHAPE_DOOR -> {
                int[] top = face16(d.top()), bot = face16(d.side()), t = new int[256];
                for (int y = 0; y < 16; y++) for (int x = 4; x < 12; x++) {
                    int sx = (x - 4) * 2, src = y < 8 ? top[(y * 2) * 16 + sx] : bot[((y - 8) * 2) * 16 + sx];
                    if (d.translucent() && (src >>> 24) < 255) src = (src >>> 24) == 0 ? 0x40DDEBF0 : argb(Math.max(src >>> 24, 130), src);
                    t[y * 16 + x] = src;
                }
                if (MarshintineGlassworks.waxed(d.id())) { t[14 * 16 + 13] = 0xFFE8B84A; t[14 * 16 + 14] = 0xFFFFF4C8; t[15 * 16 + 13] = 0xFFE8B84A; }
                return t;
            }
            default -> { return vis; }
        }
    }
}
