package xyz.etworks.marshintine;

import java.util.Random;

/**
 * Alpha v0.1.171 Glassworks: six kinds of glass and sixteen tints, each as a block, a pane and a slab; wrought iron
 * bars; and copper bars that weather from bright to verdigris unless they are waxed.
 *
 * <p>Every block here is a flattened block ({@link MarshintineFlatBlocks}). Glass blocks stand on Clear Glass (26), panes
 * on the Clear Glass Pane (69, so they join every pane and grate), slabs on the Cobblestone Slab (179, for its half
 * height) but dig and sound like glass, and bars on the Iron Grate (44). All the pictures start from the game's own
 * glass texture: its frame and highlights are read from the terrain sheet as it loads, and each kind of glass is worked
 * over it (no atlas file is changed). Without the sheet (in tests) a drawn stand-in is used.</p>
 */
public final class MarshintineGlassworks {
    private MarshintineGlassworks() {}

    /** Glass kinds (each has a block, a pane and a slab). Index 0..5 the textured kinds, 6..21 the tints. */
    public static final String[] KIND_KEYS = {"rippled", "frosted", "crown", "diamond_leaded", "reinforced", "old"};
    public static final String[] KIND_NAMES = {"RIPPLED", "FROSTED", "CROWN", "DIAMOND-LEADED", "REINFORCED", "OLD"};
    public static final String[] TINT_KEYS = {"bone_white", "mist_grey", "slate_grey", "peat_black", "bog_brown", "rowan_red", "amber", "gorse_yellow",
            "bracken_green", "pine_green", "loch_teal", "sky_blue", "lapis_blue", "heather_purple", "thistle_magenta", "bell_pink"};
    public static final String[] TINT_NAMES = {"BONE WHITE", "MIST GREY", "SLATE GREY", "PEAT BLACK", "BOG BROWN", "ROWAN RED", "AMBER", "GORSE YELLOW",
            "BRACKEN GREEN", "PINE GREEN", "LOCH TEAL", "SKY BLUE", "LAPIS BLUE", "HEATHER PURPLE", "THISTLE MAGENTA", "BELL PINK"};
    public static final int[] TINT_RGB = {0xF2EFE6, 0xB4B9BE, 0x6C737B, 0x262629, 0x6E4B2E, 0xB3262A, 0xD98A1E, 0xE8C832,
            0x86B83A, 0x2F6B34, 0x2C8C8A, 0x6AAEE0, 0x2D4FA8, 0x7A3F9E, 0xB23E9A, 0xE58AB0};
    public static final int KINDS = KIND_KEYS.length, TINTS = TINT_KEYS.length, GLASSES = KINDS + TINTS;

    /** Ids: glass blocks, then panes, then slabs (one per glass), then the bars. */
    public static final int FIRST = 778;
    public static final int GLASS0 = FIRST, PANE0 = GLASS0 + GLASSES, SLAB0 = PANE0 + GLASSES;
    public static final int IRON_BARS = SLAB0 + GLASSES;
    public static final int COPPER0 = IRON_BARS + 1;            // four weathering stages
    public static final int WAXED0 = COPPER0 + 4;               // the same four, waxed
    public static final int LAST = WAXED0 + 3;
    public static final String[] STAGE_KEYS = {"copper_bars", "tarnished_copper_bars", "weathered_copper_bars", "verdigris_copper_bars"};
    public static final String[] STAGE_NAMES = {"COPPER BARS", "TARNISHED COPPER BARS", "WEATHERED COPPER BARS", "VERDIGRIS COPPER BARS"};

    /** Terrain extension tiles: one face per glass, then the bars. */
    public static final int TILE_FIRST = 264, TILE_GLASS_LAST = TILE_FIRST + GLASSES - 1, TILE_IRON = TILE_GLASS_LAST + 1, TILE_COPPER0 = TILE_IRON + 1;
    public static final int TILE_LAST = TILE_COPPER0 + 3;

    public static final int GLASS = 26, PANE = 69, GRATE = 44, SLAB_CARRIER = 179;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isGlass(int id) { return id >= GLASS0 && id < PANE0; }
    public static boolean isPane(int id) { return id >= PANE0 && id < SLAB0; }
    public static boolean isSlab(int id) { return id >= SLAB0 && id < IRON_BARS; }
    public static boolean isCopper(int id) { return id >= COPPER0 && id <= LAST; }
    public static boolean isWaxed(int id) { return id >= WAXED0 && id <= LAST; }
    public static int stage(int id) { return isCopper(id) ? (id - COPPER0) & 3 : -1; }
    /** The glass (0..21) a glass block, pane or slab is made of, or -1. */
    public static int glassOf(int id) { return isGlass(id) ? id - GLASS0 : isPane(id) ? id - PANE0 : isSlab(id) ? id - SLAB0 : -1; }

    static String glassKey(int g) { return g < KINDS ? KIND_KEYS[g] + "_glass" : TINT_KEYS[g - KINDS] + "_tinted_glass"; }
    static String glassName(int g) { return g < KINDS ? KIND_NAMES[g] + " GLASS" : TINT_NAMES[g - KINDS] + " TINTED GLASS"; }

    static final String[] KIND_ABOUT = {
            "Craft: two Clear Glass stacked make 2. Glass poured on a moving table, so it ripples like a loch in a breeze",
            "Craft: Clear Glass and Gravisand side by side. Glass scoured with sand until the light comes through soft and white",
            "Craft: five Clear Glass in an X make 5. Spun crown glass, a bullseye knot at the heart of every pane",
            "Craft: four Clear Glass round a Cobalt Ingot make 4. Small diamond quarries held in dark cames",
            "Craft: eight Clear Glass round an Iron Grate make 8. Glass with iron wire cast through it, for windows that take a knock",
            "Craft: Clear Glass and Charcoal side by side. Old green glass, wavy and full of seeds, like the windows of a bothy"};

    /** Called once by MarshintineFlatBlocks as it starts. */
    static void register() {
        for (int g = 0; g < GLASSES; g++) {
            int tile = TILE_FIRST + g;
            String about = g < KINDS ? KIND_ABOUT[g] : "Craft: eight Clear Glass round any dye make 8 (the dye picks the nearest of sixteen tints). Glass stained " + TINT_NAMES[g - KINDS].toLowerCase() + " right through";
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(GLASS0 + g, glassKey(g), glassName(g), GLASS, tile, tile, tile, about,
                    MarshintineFlatBlocks.SHAPE_CUBE, true, GLASS, GLASS));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(PANE0 + g, glassKey(g) + "_pane", glassName(g) + " PANE", PANE, tile, tile, tile,
                    "Craft: six " + titled(glassName(g)) + " in two rows make 16. Joins the panes and grates beside it",
                    MarshintineFlatBlocks.SHAPE_PANE, true, PANE, PANE));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(SLAB0 + g, glassKey(g) + "_slab", glassName(g) + " SLAB", SLAB_CARRIER, tile, tile, tile,
                    "Craft: three " + titled(glassName(g)) + " in a row make 6. A half-height block of glass, for skylights and floors you can see through",
                    MarshintineFlatBlocks.SHAPE_SLAB, true, GLASS, GLASS));
        }
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(IRON_BARS, "wrought_iron_bars", "WROUGHT IRON BARS", GRATE, TILE_IRON, TILE_IRON, TILE_IRON,
                "Craft: six Cobalt Ingots in two rows make 16. Forged bars with scrolled tops; they join each other, panes and walls",
                MarshintineFlatBlocks.SHAPE_BARS, false, GRATE, GRATE));
        for (int s = 0; s < 4; s++) {
            String how = s == 0 ? "Craft: six Copper Coins in two rows make 16. Bright copper that tarnishes, weathers and turns verdigris over the days (Beeswax keeps it as it is; an axe scrapes it back a stage)"
                    : "Copper bars left to the weather. Beeswax keeps them like this; an axe scrapes them back a stage";
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(COPPER0 + s, STAGE_KEYS[s], STAGE_NAMES[s], GRATE, TILE_COPPER0 + s, TILE_COPPER0 + s, TILE_COPPER0 + s, how,
                    MarshintineFlatBlocks.SHAPE_BARS, false, GRATE, GRATE));
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(WAXED0 + s, "waxed_" + STAGE_KEYS[s], "WAXED " + STAGE_NAMES[s], GRATE, TILE_COPPER0 + s, TILE_COPPER0 + s, TILE_COPPER0 + s,
                    "Craft: " + titled(STAGE_NAMES[s]) + " and Beeswax, or use Beeswax on them. Waxed, they stay as they are; an axe takes the wax off",
                    MarshintineFlatBlocks.SHAPE_BARS, false, GRATE, GRATE));
        }
    }

    static String titled(String upper) {
        StringBuilder sb = new StringBuilder();
        for (String w : upper.toLowerCase().split(" ")) { if (sb.length() > 0) sb.append(' '); sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)); }
        return sb.toString();
    }

    // ---- crafting ---------------------------------------------------------------------------------------------------
    static final int COBALT = 85, CHARCOAL = 27, GRAVISAND = 57, COPPER_COIN = 472, BEESWAX = 655;

    /** The tint (0..15) nearest a dye's colour. */
    public static int nearestTint(int rgb) {
        int best = 0; long bd = Long.MAX_VALUE;
        for (int t = 0; t < TINTS; t++) {
            int c = TINT_RGB[t];
            long dr = ((rgb >> 16) & 255) - ((c >> 16) & 255), dg = ((rgb >> 8) & 255) - ((c >> 8) & 255), db = (rgb & 255) - (c & 255);
            long d = 3 * dr * dr + 4 * dg * dg + 2 * db * db;
            if (d < bd) { bd = d; best = t; }
        }
        return best;
    }

    static int dyeRgb(int item) {
        for (MarshintineDyes.Dye d : MarshintineDyes.ALL) if (d.id() == item) return d.rgb();
        return -1;
    }

    /** Crafting grid recipes (item ids, row by row, trimmed to h x w). */
    public static int[] recipe(int[] p, int h, int w) {
        int n = h * w;
        if (h == 3 && w == 3) {
            boolean ring = true; for (int i = 0; i < 9; i++) if (i != 4 && p[i] != GLASS) ring = false;
            if (ring && p[4] == GRATE) return new int[]{GLASS0 + 4, 8};                                    // reinforced
            if (ring) { int rgb = dyeRgb(p[4]); if (rgb >= 0) return new int[]{GLASS0 + KINDS + nearestTint(rgb), 8}; }   // tinted
            if (p[0] == GLASS && p[2] == GLASS && p[4] == GLASS && p[6] == GLASS && p[8] == GLASS && p[1] == 0 && p[3] == 0 && p[5] == 0 && p[7] == 0) return new int[]{GLASS0 + 2, 5};   // crown
            if (p[1] == GLASS && p[3] == GLASS && p[5] == GLASS && p[7] == GLASS && p[4] == COBALT && p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0) return new int[]{GLASS0 + 3, 4};   // diamond-leaded
        }
        if (h == 2 && w == 1 && p[0] == GLASS && p[1] == GLASS) return new int[]{GLASS0, 2};                  // rippled
        if (h == 1 && w == 2 && pair(p, GLASS, GRAVISAND)) return new int[]{GLASS0 + 1, 1};                   // frosted
        if (h == 1 && w == 2 && pair(p, GLASS, CHARCOAL)) return new int[]{GLASS0 + 5, 1};                    // old
        if (h == 2 && w == 3 && same(p, 6) && isGlass(p[0])) return new int[]{PANE0 + glassOf(p[0]), 16};      // panes
        if (h == 1 && w == 3 && same(p, 3) && isGlass(p[0])) return new int[]{SLAB0 + glassOf(p[0]), 6};       // slabs
        if (h == 2 && w == 3 && same(p, 6) && p[0] == COBALT) return new int[]{IRON_BARS, 16};
        if (h == 2 && w == 3 && same(p, 6) && p[0] == COPPER_COIN) return new int[]{COPPER0, 16};
        if (h == 1 && w == 2 && n == 2) { int a = p[0] == BEESWAX ? p[1] : p[1] == BEESWAX ? p[0] : 0; if (a != 0 && waxedOf(a) != 0) return new int[]{waxedOf(a), 1}; }   /* v0.1.172 any copper, waxed in the grid */
        return null;
    }
    private static boolean pair(int[] p, int a, int b) { return (p[0] == a && p[1] == b) || (p[0] == b && p[1] == a); }
    private static boolean same(int[] p, int n) { for (int i = 1; i < n; i++) if (p[i] != p[0]) return false; return p[0] != 0; }

    // ---- weathering, wax and scraping ---------------------------------------------------------------------------------
    /** Mean real seconds for unwaxed copper bars to weather one stage (two in-game days of twenty minutes). */
    public static final double STAGE_SECONDS = 2 * 20 * 60;
    /** How often loaded copper is looked at. */
    public static final float SCAN_SECONDS = 10f;
    private static float scanTimer = 0f;

    /** Ages the copper bars in the loaded chunks round the player (unwaxed only), now and then. */
    public static int tick(InfiniteChunkWorld w, double px, double pz, float dt, Random rng) {
        scanTimer += dt;
        if (scanTimer < SCAN_SECONDS || w == null) return 0;
        float elapsed = scanTimer; scanTimer = 0f;
        return weather(w, px, pz, elapsed / STAGE_SECONDS, rng);
    }

    // ---- weathering chains (v0.1.172: any copper block, not only bars) -------------------------------------------------
    /** id -> {chain, stage, waxed (0/1)}. */
    private static final java.util.Map<Integer, int[]> CHAIN_OF = new java.util.HashMap<>();
    private static final java.util.List<int[][]> CHAINS = new java.util.ArrayList<>();

    /** Registers four weathering stages and their four waxed twins. */
    static void chain(int[] plain, int[] waxed) {
        int c = CHAINS.size();
        CHAINS.add(new int[][]{plain.clone(), waxed.clone()});
        for (int s = 0; s < 4; s++) { CHAIN_OF.put(plain[s], new int[]{c, s, 0}); CHAIN_OF.put(waxed[s], new int[]{c, s, 1}); }
    }
    static { chain(new int[]{COPPER0, COPPER0 + 1, COPPER0 + 2, COPPER0 + 3}, new int[]{WAXED0, WAXED0 + 1, WAXED0 + 2, WAXED0 + 3}); }

    public static boolean weathers(int id) { return CHAIN_OF.containsKey(id); }
    public static boolean waxed(int id) { int[] c = CHAIN_OF.get(id); return c != null && c[2] == 1; }
    public static int weatherStage(int id) { int[] c = CHAIN_OF.get(id); return c == null ? -1 : c[1]; }
    /** The next stage of an unwaxed block (0 when it can't weather further or isn't copper). */
    public static int nextStage(int id) { int[] c = CHAIN_OF.get(id); return c == null || c[2] == 1 || c[1] >= 3 ? 0 : CHAINS.get(c[0])[0][c[1] + 1]; }
    public static int waxedOf(int id) { int[] c = CHAIN_OF.get(id); return c == null || c[2] == 1 ? 0 : CHAINS.get(c[0])[1][c[1]]; }
    public static int unwaxedOf(int id) { int[] c = CHAIN_OF.get(id); return c == null || c[2] == 0 ? 0 : CHAINS.get(c[0])[0][c[1]]; }
    public static int scrapedOf(int id) { int[] c = CHAIN_OF.get(id); return c == null || c[2] == 1 || c[1] == 0 ? 0 : CHAINS.get(c[0])[0][c[1] - 1]; }

    /** One pass: each unwaxed copper cell within 8 chunks moves on a stage with the given chance. Returns how many changed. */
    public static int weather(InfiniteChunkWorld w, double px, double pz, double chance, Random rng) {
        int pcx = Math.floorDiv((int) Math.floor(px), 16), pcz = Math.floorDiv((int) Math.floor(pz), 16), changed = 0;
        java.util.List<int[]> moves = new java.util.ArrayList<>();
        for (int cx = pcx - 8; cx <= pcx + 8; cx++) for (int cz = pcz - 8; cz <= pcz + 8; cz++) {
            InfiniteChunkWorld.Chunk c = w.chunks.get(InfiniteChunkWorld.key(cx, cz));
            if (c == null || c.ext == null) continue;
            for (int si = 0; si < InfiniteChunkWorld.SECTIONS; si++) {
                short[] e = c.ext[si];
                if (e == null) continue;
                for (int i = 0; i < 4096; i++) {
                    int id = e[i] & 0xFFFF;
                    if (id == 0) continue;
                    int next = nextStage(id);
                    if (next == 0) continue;
                    int lx = (i >> 4) & 15, lz = i & 15, y = InfiniteChunkWorld.sectionBaseY(si) + (i >> 8);
                    if (MarshintineFlatBlocks.shape(id) == MarshintineFlatBlocks.SHAPE_DOOR && (c.meta(lx, y, lz) & MarshintineBlockStates.DOOR_TOP) != 0) continue;   // a door's top follows its foot
                    if (rng.nextDouble() >= chance) continue;
                    moves.add(new int[]{cx * 16 + lx, y, cz * 16 + lz, next});
                }
            }
        }
        for (int[] m : moves) changed += swap(w, m[0], m[1], m[2], m[3]);
        return changed;
    }

    /** Turns a copper block into another stage (or its waxed twin), keeping its state; a door's other half goes with it. */
    static int swap(InfiniteChunkWorld w, int x, int y, int z, int to) {
        int from = w.getFlatIfLoaded(x, y, z), meta = w.getMeta(x, y, z);
        w.setBlockId(x, y, z, to); if (meta != 0) w.setMeta(x, y, z, meta);
        if (MarshintineFlatBlocks.shape(to) == MarshintineFlatBlocks.SHAPE_DOOR) {
            int py = (meta & MarshintineBlockStates.DOOR_TOP) != 0 ? y - 1 : y + 1;
            if (w.getFlatIfLoaded(x, py, z) == from) { int pm = w.getMeta(x, py, z); w.setBlockId(x, py, z, to); if (pm != 0) w.setMeta(x, py, z, pm); }
        }
        return 1;
    }

    /** What using an item on a block does: {new block id, item used up (1) or worn (2) or 0}, or null for nothing. */
    public static int[] useResult(int block, int heldItem, boolean axe) {
        if (!weathers(block)) return null;
        if (heldItem == BEESWAX && waxedOf(block) != 0) return new int[]{waxedOf(block), 1};
        if (axe && unwaxedOf(block) != 0) return new int[]{unwaxedOf(block), 2};
        if (axe && scrapedOf(block) != 0) return new int[]{scrapedOf(block), 2};
        return null;
    }

    /** Right-click on copper with Beeswax or an axe. True when something happened. */
    static boolean useOn(MarshintineGameApp app) {
        if (app.targetBlock == null || app.menu.invCounts[app.selectedSlot] <= 0) return false;
        int x = app.targetBlock[0], y = app.targetBlock[1], z = app.targetBlock[2];
        int flat = app.chunkWorld.getFlatIfLoaded(x, y, z), held = app.menu.invIds[app.selectedSlot];
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(held);
        boolean axe = d != null && "AXE".equalsIgnoreCase(d.toolClass);
        int[] r = useResult(flat, held, axe);
        if (r == null) return false;
        swap(app.chunkWorld, x, y, z, r[0]); app.net.sendBlock(x, y, z, r[0]);
        if (r[1] == 1 && !app.creative) app.consumeHeld();
        if (r[1] == 2) MarshintineToolWear.useBreak(app.selectedSlot, held, GRATE);
        SoundEngine.playBlock(r[1] == 1 ? 30 : GRATE, false); app.swingTimer = 1f;
        MarshintineParticles.WORLD.blockBreak(x, y, z, r[1] == 1 ? 0xE8C060 : 0xC8754A);
        return true;
    }

    // ---- pictures -----------------------------------------------------------------------------------------------------
    /** The game's own glass face (16 x 16) read from the terrain sheet as it loads; null until then. */
    private static volatile int[] base16;

    /** The original glass texture as a 16 x 16 face (a drawn stand-in before the sheet loads). */
    static int[] base() {
        int[] b = base16;
        if (b != null) return b;
        int[] t = new int[256];   // stand-in: a pale frame round clear glass with two streaks
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean frame = x == 0 || y == 0 || x == 15 || y == 15;
            boolean streak = (x - y == 3 || x - y == 4 || x - y == -6) && !frame && x > 2 && x < 13;
            t[y * 16 + x] = frame ? 0xFFDDE9EE : streak ? 0xC8FFFFFF : 0;
        }
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        int[] src = MarshintineAtlasMap.terrainTile(GLASS, 1);
        if (src != null && src[1] < 16 && (src[1] + 1) * cell * w <= sheet.length) {
            int[] b = new int[256]; int any = 0;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int px = sheet[(src[1] * cell + y * cell / 16) * w + src[0] * cell + x * cell / 16];
                b[y * 16 + x] = px; if (px != 0) any++;
            }
            if (any > 8) base16 = b;
        }
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) {
            int[] at = MarshintineAtlasExt.tile(t);
            MarshintineAtlasExt.paint(sheet, w, at[0] * cell, at[1] * cell, cell, face16(t));
        }
    }

    static int a(int c) { return c >>> 24; }
    static int argb(int al, int rgb) { return (Math.max(0, Math.min(255, al)) << 24) | (rgb & 0xFFFFFF); }
    static int h(int x, int y, int s) { return MarshintineAtlasExt.hash(x, y, s); }
    static boolean frame(int[] b, int i) { return a(b[i]) >= 200; }

    /** A 16 x 16 face for one of this update's tiles. */
    public static int[] face16(int tile) {
        int[] b = base(), t = new int[256];
        if (tile >= TILE_FIRST && tile <= TILE_GLASS_LAST) {
            int g = tile - TILE_FIRST;
            for (int i = 0; i < 256; i++) {
                int x = i & 15, y = i >> 4, c = b[i];
                boolean fr = frame(b, i), streak = !fr && a(c) > 40;
                int out;
                switch (g) {
                    case 0 -> {   // rippled: soft bands of light that wander across the pane
                        int band = (y * 3 + (int) Math.round(2.2 * Math.sin(x * 0.9))) % 5;
                        out = fr ? c : band == 0 ? 0xA8F4FBFF : band == 1 ? 0x48DCEEF4 : 0x22CFE4EC;
                    }
                    case 1 -> {   // frosted: milky, grainy, the frame still clear
                        int n = h(x, y, 11) & 31;
                        out = fr ? c : argb(176 + n / 2, MarshintineAtlasExt.mix(0xFFE9F0F2, 0xFFFFFFFF, n / 31f));
                    }
                    case 2 -> {   // crown: a bullseye knot and rings round it
                        double r = Math.hypot(x - 7.5, y - 7.5);
                        out = fr ? c : r < 1.8 ? 0xE09CC8B4 : r < 2.6 ? 0xB0C8E4D8 : ((int) (r * 1.4)) % 2 == 0 ? 0x60E4F2F4 : 0x30D8ECF0;
                        if (!fr && streak) out = 0xB8FFFFFF;
                    }
                    case 3 -> {   // diamond-leaded: small quarries in dark cames
                        int u = Math.floorMod(x + y, 6), v = Math.floorMod(x - y, 6);
                        out = fr ? 0xFF3A3D42 : (u == 0 || v == 0) ? 0xFF2C2F34 : (u == 1 && v > 2) ? 0x90F2FAFF : 0x38D6E8EE;
                    }
                    case 4 -> {   // reinforced: a fine square wire grid cast in
                        boolean wire = (x % 4 == 2) || (y % 4 == 2);
                        out = fr ? c : wire ? 0xFF6E747C : streak ? 0xA0FFFFFF : 0x40D8E6EC;
                    }
                    case 5 -> {   // old: green, wavy, full of seeds
                        boolean seed = (h(x, y, 31) & 63) < 3;
                        int wave = (int) Math.round(1.5 * Math.sin((y + x * 0.4) * 0.8));
                        out = fr ? MarshintineAtlasExt.mix(c | 0xFF000000, 0xFF8FB89A, 0.45f) : seed ? 0xD8F2FFF4 : ((x + wave) % 5 == 0) ? 0x90A8D2B0 : 0x5888B898;
                    }
                    default -> {  // a tint: the glass stained right through, its frame and highlights kept
                        int rgb = TINT_RGB[g - KINDS];
                        out = fr ? MarshintineAtlasExt.mix(c | 0xFF000000, 0xFF000000 | rgb, 0.45f)
                                : streak ? argb(200, MarshintineAtlasExt.mix(0xFFFFFFFF, 0xFF000000 | rgb, 0.35f)) : argb(132, rgb);
                    }
                }
                t[i] = out;
            }
            return t;
        }
        if (tile == TILE_IRON) return bars(0xFF3A3C40, 0xFF5E6268, 0xFF22242A);
        if (tile >= TILE_COPPER0 && tile < TILE_COPPER0 + 4) {
            int s = tile - TILE_COPPER0;
            int[][] c = {{0xFFC8754A, 0xFFEFA67A, 0xFF8A4A2C}, {0xFF9A5A3A, 0xFFC07A54, 0xFF6A3A24}, {0xFF6F8A6A, 0xFF96AE8C, 0xFF4E6248}, {0xFF4FA88A, 0xFF7ED0B2, 0xFF2F7A62}};
            int[] f = bars(c[s][0], c[s][1], c[s][2]);
            if (s == 1 || s == 2) for (int i = 0; i < 256; i++) if (a(f[i]) > 0 && (h(i, s, 5) & 7) == 0) f[i] = c[s + 1][0];   // patches of the next stage creeping in
            return f;
        }
        return t;
    }

    /** Bars: three upright bars with a band top and bottom, rivets where they cross and a scroll at the top. */
    static int[] bars(int base, int light, int dark) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean bar = x == 2 || x == 3 || x == 7 || x == 8 || x == 12 || x == 13;
            boolean band = y == 1 || y == 2 || y == 13 || y == 14;
            if (!bar && !band) continue;
            int c = (x == 2 || x == 7 || x == 12 || y == 1 || y == 13) ? light : base;
            if (y == 2 || y == 14) c = dark;
            if (bar && band && (y == 1 || y == 13)) c = 0xFF000000 | MarshintineAtlasExt.mix(light, 0xFFFFFFFF, 0.3f);   // rivet heads
            t[y * 16 + x] = c;
        }
        for (int x : new int[]{4, 9}) { t[0 * 16 + x] = light; t[0 * 16 + x + 1] = base; }   // little scrolls above the band
        return t;
    }

    /** Item pictures: glass blocks as small cubes, panes and bars as their face, slabs as half cubes. */
    public static int[] icon16(MarshintineFlatBlocks.Def d) {
        int[] f = face16(d.side());
        int[] vis = f.clone();
        for (int i = 0; i < 256; i++) if (d.translucent()) vis[i] = a(f[i]) == 0 ? 0x40DDEBF0 : argb(Math.max(a(f[i]), 120), f[i]);
        int[] t = new int[256];
        switch (d.shape()) {
            case MarshintineFlatBlocks.SHAPE_PANE, MarshintineFlatBlocks.SHAPE_BARS -> {
                if (isWaxed(d.id())) { int[] drop = {13 * 16 + 13, 13 * 16 + 14, 14 * 16 + 13, 14 * 16 + 14, 12 * 16 + 14, 15 * 16 + 13};   // a bead of beeswax in the corner
                    for (int k = 0; k < drop.length; k++) vis[drop[k]] = k == 4 ? 0xFFFFF4C8 : 0xFFE8B84A; }
                return vis;
            }
            case MarshintineFlatBlocks.SHAPE_SLAB -> {
                int[] full = new int[256];
                MarshintineAtlasExt.cube(full, vis, vis);
                for (int y = 0; y < 5; y++) for (int x = 0; x < 16; x++) t[(y + 5) * 16 + x] = full[y * 16 + x];   // the top, lowered
                for (int y = 10; y < 16; y++) for (int x = 0; x < 16; x++) t[y * 16 + x] = full[y * 16 + x];
                return t;
            }
            default -> { MarshintineAtlasExt.cube(t, vis, vis); return t; }
        }
    }
}
