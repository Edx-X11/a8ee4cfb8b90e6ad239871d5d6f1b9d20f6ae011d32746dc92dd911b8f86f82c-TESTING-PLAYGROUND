package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * v0.1.151 Lights of the Realm.
 *
 * <ul>
 *   <li><b>Beeswax candles</b> in sixteen colours. A candle is a state of the crystal-cluster host (48): meta
 *       {@code 64 + colour * 8 + (count - 1) * 2 + lit}, so 64..191 (the clusters use 0..31). One to four candles stand in a
 *       block, as in Minecraft; place another candle of the same colour on them to add one. They are placed unlit: light
 *       them with Flint and Steel or a Rose Torch, and snuff them with an empty hand. Each lit candle adds three levels of
 *       warm light (3, 6, 9, 12).</li>
 *   <li><b>Sea Lamps</b> (stone-host state 160): cool sea-green light at full strength; they set the old ruined sea
 *       temples alight in new worlds.</li>
 *   <li><b>Marshstone Lamps</b> (stone-host state 161): carved slate round a glowing Marshdust heart; always lit, unlike
 *       the Marsh Lamp, which needs power.</li>
 *   <li><b>Burnt-out torches</b>: a Rose Torch (13) with the {@link #BURNT} bit gives no light and shows a charred head.
 *       New mineshafts hang them on their walls, most of them long out. Light one again with Flint and Steel or a lit Rose
 *       Torch; one broken drops a stick.</li>
 * </ul>
 *
 * <p>Light in this game comes from a list of emitters, each the id of a block whose level and colour it borrows. Candles
 * and lamps need levels and colours no block has, so {@link #enc} packs a level and a colour of its own beside the id
 * (bit 24 marks it): the mesher reads them back through {@link #radius}, {@link #rgbOf} and {@link #colourSlot}.
 */
public final class MarshintineLamps {
    private MarshintineLamps() {}

    // ---- ids --------------------------------------------------------------------------------------------------------
    public static final int CLUSTER = MarshintineStates114.CLUSTER_HOST, STONE = MarshintineStates114.STONE_HOST, TORCH = 13;
    public static final int CANDLE_FIRST = 662, CANDLE_LAST = 677, SEA_LAMP = 678, MARSHSTONE_LAMP = 679, DYEABLE = 680;
    public static final int FIRST_ITEM = CANDLE_FIRST, LAST_ITEM = DYEABLE;
    public static final int S_SEA_LAMP = 160, S_MARSHSTONE_LAMP = 161;
    public static final int T_SEA_LAMP = 249, T_MS_SIDE = 250, T_MS_TOP = 251, T_BURNT_TORCH = 252;
    public static final int CANDLE_BASE = 64, CUSTOM_BASE = 192, CANDLE_END = 200, BURNT = 8, CUSTOM = 16;
    /** New worlds from this generation on: sea lamps in the sea temples, burnt-out torches in the mineshafts. */
    public static final int GEN_VERSION = 171;
    static final int STICK = 12, FLINT_AND_STEEL = 138;

    // ---- the sixteen colours ---------------------------------------------------------------------------------------
    public static final String[] COLOUR_KEYS = {"beeswax", "bone", "charcoal", "heather", "berry", "sulfur", "rose_pink", "sea_cyan",
            "peat_amber", "moss", "loch_blue", "slate_grey", "mist", "thistle", "bracken", "gorse"};
    public static final String[] COLOUR_NAMES = {"BEESWAX", "BONE WHITE", "CHARCOAL", "HEATHER", "BERRY RED", "SULFUR YELLOW", "ROSE PINK", "SEA CYAN",
            "PEAT AMBER", "MOSS GREEN", "LOCH BLUE", "SLATE GREY", "MIST", "THISTLE", "BRACKEN", "GORSE GOLD"};
    /** Wax colour (r, g, b, 0..1). */
    /* v0.1.152: rich wax colours, as in the Better Candles look: nearly the dye's full strength with a touch of the wax's cream (the soft, non-neon look comes from softWax capping the flame's light on the wax) */
    public static final float[][] WAX = {
            {0.94f, 0.81f, 0.50f}, {0.97f, 0.95f, 0.90f}, {0.25f, 0.23f, 0.23f}, {0.59f, 0.39f, 0.69f},
            {0.74f, 0.24f, 0.24f}, {0.94f, 0.86f, 0.35f}, {0.93f, 0.60f, 0.72f}, {0.32f, 0.70f, 0.75f},
            {0.78f, 0.52f, 0.25f}, {0.49f, 0.63f, 0.31f}, {0.31f, 0.40f, 0.69f}, {0.55f, 0.56f, 0.59f},
            {0.78f, 0.86f, 0.88f}, {0.77f, 0.38f, 0.63f}, {0.51f, 0.37f, 0.25f}, {0.94f, 0.72f, 0.29f}};
    static final int HEATHER_DYE = 216, BERRY_DYE = 217, SULFUR_DYE = 218, ROSE_PINK_DYE = 282, SEA_CYAN_DYE = 283, PEAT_AMBER_DYE = 347,
            CHARCOAL = 27, BONE = 215;
    /** The dyes that make each colour from a Beeswax Candle (one or two, any order). */
    public static final int[][] DYES = {
            {}, {BONE}, {CHARCOAL}, {HEATHER_DYE}, {BERRY_DYE}, {SULFUR_DYE}, {ROSE_PINK_DYE}, {SEA_CYAN_DYE}, {PEAT_AMBER_DYE},
            {SULFUR_DYE, SEA_CYAN_DYE}, {SEA_CYAN_DYE, HEATHER_DYE}, {BONE, CHARCOAL}, {BONE, SEA_CYAN_DYE}, {HEATHER_DYE, ROSE_PINK_DYE},
            {PEAT_AMBER_DYE, CHARCOAL}, {SULFUR_DYE, PEAT_AMBER_DYE}};

    // ---- candle states ---------------------------------------------------------------------------------------------
    /** A candle state; colour 0..15, or {@link #CUSTOM} (16) for Dyeable Candles, whose colour lives in candles.txt. */
    public static int candleMeta(int colour, int count, boolean lit) {
        int rest = ((Math.max(1, Math.min(4, count)) - 1) << 1) + (lit ? 1 : 0);
        return colour == CUSTOM ? CUSTOM_BASE + rest : CANDLE_BASE + (colour & 15) * 8 + rest;
    }
    public static boolean isCandleMeta(int meta) { return meta >= CANDLE_BASE && meta < CANDLE_END; }
    public static boolean isCandle(int id, int meta) { return (id & 0xFF) == CLUSTER && isCandleMeta(meta); }
    public static boolean isCustom(int meta) { return meta >= CUSTOM_BASE && meta < CANDLE_END; }
    public static int colour(int meta) { return isCustom(meta) ? CUSTOM : ((meta - CANDLE_BASE) >> 3) & 15; }
    public static int count(int meta) { return (((meta - (isCustom(meta) ? CUSTOM_BASE : CANDLE_BASE)) >> 1) & 3) + 1; }
    public static boolean lit(int meta) { return ((meta - (isCustom(meta) ? CUSTOM_BASE : CANDLE_BASE)) & 1) != 0; }
    public static int candleItem(int colour) { return colour == CUSTOM ? DYEABLE : CANDLE_FIRST + (colour & 15); }
    public static boolean isCandleItem(int id) { return (id >= CANDLE_FIRST && id <= CANDLE_LAST) || id == DYEABLE; }
    public static int colourOfItem(int id) { return id == DYEABLE ? CUSTOM : id - CANDLE_FIRST; }

    // ---- Dyeable Candles: any colour from #000000 to #FFFFFF -------------------------------------------------------------
    /** A Dyeable Candle's item tag: 0 while white and undyed, else DYED | 0xRRGGBB. (The high bit keeps it clear of the enchantment and wear bits.) */
    public static final int DYED = 0x40000000, WHITE = 0xFFFFFF;
    public static int rgbOfTag(int tag) { return (tag & DYED) != 0 ? tag & 0xFFFFFF : WHITE; }
    public static int tagOfRgb(int rgb) { return (rgb & 0xFFFFFF) == WHITE ? 0 : DYED | (rgb & 0xFFFFFF); }
    public static String hex(int rgb) { return String.format(java.util.Locale.ROOT, "#%06X", rgb & 0xFFFFFF); }
    /** v0.1.152: the colour for the screen ("HEX A3C2FF": the game's font has no # sign). */
    public static String hexLabel(int rgb) { return String.format(java.util.Locale.ROOT, "HEX %06X", rgb & 0xFFFFFF); }
    /** The colour each dye puts into a mix. */
    public static int dyeRgb(int item) {
        int fifty = MarshintineDyes.rgb(item);   /* all fifty dyes of the Highlands */
        if (fifty >= 0) return fifty;
        return switch (item) {
            case BONE -> 0xF9F7F0; case CHARCOAL -> 0x1E1C1C; case HEATHER_DYE -> 0x8E4FB8; case BERRY_DYE -> 0xB3262A;
            case SULFUR_DYE -> 0xF2D23A; case ROSE_PINK_DYE -> 0xF08FB4; case SEA_CYAN_DYE -> 0x2FA9BA; case PEAT_AMBER_DYE -> 0xC77A2A;
            default -> -1;
        };
    }
    /**
     * Mixes dyes into a candle's colour the way Minecraft dyes leather: the average of the colours, lifted so the mix is as
     * bright as its brightest parts. A white (undyed) candle takes the dyes' colour alone; a dyed one mixes its own colour in.
     */
    public static int mix(int tag, int[] dyes) {
        long sr = 0, sg = 0, sb = 0, smax = 0; int n = 0;
        if ((tag & DYED) != 0) { int c = tag & 0xFFFFFF; int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; sr += r; sg += g; sb += b; smax += Math.max(r, Math.max(g, b)); n++; }
        for (int d : dyes) { int c = dyeRgb(d); if (c < 0) continue; int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; sr += r; sg += g; sb += b; smax += Math.max(r, Math.max(g, b)); n++; }
        if (n == 0) return tag;
        double ar = (double) sr / n, ag = (double) sg / n, ab = (double) sb / n, am = (double) smax / n;
        double top = Math.max(ar, Math.max(ag, ab)), k = top > 0 ? am / top : 1;
        int r = (int) Math.round(Math.min(255, ar * k)), g = (int) Math.round(Math.min(255, ag * k)), b = (int) Math.round(Math.min(255, ab * k));
        return DYED | (r << 16) | (g << 8) | b;
    }
    /** Crafting with tags: a Dyeable Candle and one to eight dyes give one Dyeable Candle of the mixed colour {id, 1, tag}. */
    public static int[] dyeCraft(int[] grid, int[] tags) {
        if (grid == null) return null;
        int candleAt = -1; List<Integer> dyes = new ArrayList<>();
        for (int i = 0; i < grid.length; i++) {
            int v = grid[i];
            if (v == 0) continue;
            if (v == DYEABLE) { if (candleAt >= 0) return null; candleAt = i; }
            else if (dyeRgb(v) >= 0) dyes.add(v);
            else return null;
        }
        if (candleAt < 0 || dyes.isEmpty()) return null;
        int t = tags == null ? 0 : tags[candleAt];
        int[] d = new int[dyes.size()]; for (int i = 0; i < d.length; i++) d[i] = dyes.get(i);
        int out = mix(t, d);
        return new int[]{DYEABLE, 1, out == DYED + WHITE ? 0 : out};
    }
    /** The tooltip note for a Dyeable Candle: its hex colour. */
    public static String note(int id, int tag) { return id == DYEABLE ? " - COLOUR " + hexLabel(rgbOfTag(tag)) : ""; }

    /** Dyeable candles placed in the world: their colour by place. */
    static final java.util.concurrent.ConcurrentHashMap<String, Integer> PLACED = new java.util.concurrent.ConcurrentHashMap<>();
    static java.nio.file.Path dir; static MarshintineGameApp app;
    static String key(int dim, int x, int y, int z) { return dim + ":" + x + "," + y + "," + z; }
    static int dim() { return app == null ? 0 : app.veil.dimension; }
    /** The colour of a Dyeable Candle group at a place in this dimension (white when unknown). */
    public static int placedRgb(int x, int y, int z) { Integer c = PLACED.get(key(dim(), x, y, z)); return c == null ? WHITE : c; }
    public static void open(MarshintineGameApp a, java.nio.file.Path realmDir) {
        app = a; PLACED.clear(); dir = MarshintineRealmLayout.dataDir(realmDir);   /* v0.1.174 data/ */
        if (dir == null) return;
        java.nio.file.Path f = dir.resolve("candles.txt");
        if (!java.nio.file.Files.isRegularFile(f)) return;
        try {
            for (String l : java.nio.file.Files.readAllLines(f, java.nio.charset.StandardCharsets.UTF_8)) {
                String[] p = l.trim().split("\\|");
                if (p.length < 5) continue;
                try { PLACED.put(key(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])), Integer.parseInt(p[4].replace("#", ""), 16) & 0xFFFFFF); }
                catch (NumberFormatException ignored) { }
            }
        } catch (java.io.IOException ignored) { }
    }
    static void save() {
        if (dir == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : PLACED.entrySet()) {
            String[] k = e.getKey().split("[:,]");
            lines.add(k[0] + "|" + k[1] + "|" + k[2] + "|" + k[3] + "|" + hex(e.getValue()));
        }
        try { java.nio.file.Files.createDirectories(dir); MarshintineRegionStorage.writeAtomic(dir.resolve("candles.txt"), lines); } catch (java.io.IOException ignored) { }
    }
    /** A Dyeable Candle was placed: remember its colour (from the item's tag). */
    public static void placed(MarshintineGameApp g, int x, int y, int z, int tag) {
        app = g; PLACED.put(key(dim(), x, y, z), rgbOfTag(tag)); save();
    }

    /** Paints a held or stored Dyeable Candle's colour over its white wax in a slot (the item picture itself is white). */
    public static void swatch(BetaMenuSystem menu, int x, int y, int sz, int id, int tag) {
        if ((id & 0xFFFF) != DYEABLE || tag == 0) return;
        int c = rgbOfTag(tag);
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
        org.lwjgl.opengl.GL11.glColor3f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        menu.fillRect(x + sz * 6 / 16, y + sz * 5 / 16, Math.max(1, sz * 4 / 16), Math.max(1, sz * 10 / 16));
        org.lwjgl.opengl.GL11.glColor3f(1f, 1f, 1f);
    }

    public static boolean isBurnt(int id, int meta) { return (id & 0xFF) == TORCH && (meta & BURNT) != 0; }
    public static boolean isLampState(int meta) { return meta == S_SEA_LAMP || meta == S_MARSHSTONE_LAMP; }

    /** False for the lights here that are out (unlit candles, burnt-out torches); true otherwise. */
    public static boolean emitsLight(int id, int meta) {
        if (isBurnt(id, meta)) return false;
        if (isCandle(id, meta)) return lit(meta);
        return true;
    }

    // ---- light ------------------------------------------------------------------------------------------------------
    public static final int FLAG = 1 << 24;
    /** Our own colours: 1 sea green, 2 Marshdust blue-violet. */
    static final float[][] RGB = new float[16][];   /* v0.1.161: 3..15 the coloured torches (MarshintineInk) */
    static { RGB[1] = new float[]{0.56f, 0.94f, 1.00f}; RGB[2] = new float[]{0.60f, 0.66f, 1.00f}; for (int c = 1; c <= MarshintineInk.torches(); c++) RGB[2 + c] = MarshintineInk.lampRgb(c); }
    private static final int[] SLOT = new int[16], SLOT_REV = new int[16];
    static { java.util.Arrays.fill(SLOT, -1); java.util.Arrays.fill(SLOT_REV, -1); }

    /** An emitter: block id (for anything else that reads it), level 0..15, and colour (0 = the block's own). */
    public static int enc(int id, int level, int colour) { return FLAG | ((colour & 15) << 20) | ((level & 15) << 16) | (id & 0xFF); }
    public static boolean encoded(int em) { return em >= 0 && (em & FLAG) != 0; }
    public static int levelOf(int em) { return (em >> 16) & 15; }
    public static int colourOf(int em) { return (em >> 20) & 15; }

    /** The emitter a state gives off, or 0. Lit candles shine warm (a rose torch's colour) at three levels each. */
    public static int emitAs(int host, int meta) {
        if (host == CLUSTER && isCandleMeta(meta)) return lit(meta) ? enc(TORCH, 3 * count(meta), 0) : 0;
        if (host == TORCH && (meta & BURNT) == 0 && MarshintineInk.torchColour(meta) > 0) return enc(TORCH, 14, 2 + MarshintineInk.torchColour(meta));   /* v0.1.161 a coloured torch */
        if (host == MarshintineKilns.KILN && MarshintineKilns.lit(meta)) return enc(TORCH, 14, 0);   /* v0.1.164 a burning kiln lights the room */
        if (host == STONE && meta == S_SEA_LAMP) return enc(49, 15, 1);
        if (host == STONE && meta == S_MARSHSTONE_LAMP) return enc(MarshintineNewBlocks.MARSH_LAMP, 15, 2);
        return 0;
    }

    /** How far an emitter reaches (as the mesher's emitterRadius). */
    public static float radius(int em) { int l = levelOf(em); return l >= 14 ? 8.5f : l * 0.54f; }

    /** Our colour for an emitter, or null for the block's own. */
    public static float[] rgbOf(int em) { int k = encoded(em) ? colourOf(em) : 0; return k > 0 && k < RGB.length ? RGB[k] : null; }

    /** The palette slot of an emitter's colour (claims one for our own colours, as Better Light does for its blocks). */
    public static int colourSlot(int em) {
        int k = encoded(em) ? colourOf(em) : 0;
        if (k <= 0 || k >= RGB.length) return MarshintineLightColours.of(em & 0xFF);
        synchronized (SLOT) {
            if (SLOT[k] < 0 || SLOT_REV[k] != MarshintineLightColours.revision) {
                SLOT[k] = MarshintineLightColours.claim(RGB[k][0], RGB[k][1], RGB[k][2]);
                SLOT_REV[k] = MarshintineLightColours.revision;
            }
            return SLOT[k];
        }
    }

    /** Light level for creature spawning (0 for none). */
    public static int spawnLight(int host, int meta) { int em = emitAs(host, meta); return em == 0 ? 0 : levelOf(em); }

    // ---- textures and drops ----------------------------------------------------------------------------------------
    public static int[] cubeTile(int meta, int dir) {
        if (meta == S_SEA_LAMP) return MarshintineAtlasExt.tile(T_SEA_LAMP);
        if (meta == S_MARSHSTONE_LAMP) return MarshintineAtlasExt.tile(dir <= 1 ? T_MS_TOP : T_MS_SIDE);
        return null;
    }

    /** Item dropped (0 nothing), or -1 when the state is not ours. A burnt-out torch leaves a stick. */
    public static int dropFor(int id, int meta) {
        int b = id & 0xFF;
        if (b == TORCH) return (meta & BURNT) != 0 ? STICK : MarshintineInk.torchColour(meta) > 0 ? MarshintineInk.torchItem(MarshintineInk.torchColour(meta)) : -1;   /* v0.1.161 a coloured torch comes back in its colour */
        if (b == CLUSTER && isCandleMeta(meta)) return isCustom(meta) ? 0 : candleItem(colour(meta));   // a Dyeable Candle drops in broken(), with its colour
        if (b == STONE && meta == S_SEA_LAMP) return SEA_LAMP;
        if (b == STONE && meta == S_MARSHSTONE_LAMP) return MARSHSTONE_LAMP;
        return -1;
    }

    /** After a block broke: a group of candles drops the rest of its candles (the first comes as the block's drop). */
    public static void broken(MarshintineGameApp g, int id, int meta, int x, int y, int z) {
        if (!isCandle(id, meta)) return;
        if (isCustom(meta)) {
            app = g;
            Integer c = PLACED.remove(key(dim(), x, y, z));
            save();
            if (g.creative) return;
            int tag = tagOfRgb(c == null ? WHITE : c);
            for (int i = 0; i < count(meta); i++) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(DYEABLE, x + 0.5, y + 0.2, z + 0.5); d.tag = tag; g.drops.add(d); }
            return;
        }
        if (g.creative) return;
        for (int i = 1; i < count(meta); i++) g.drops.add(new MarshintineGameApp.ItemDrop(candleItem(colour(meta)), x + 0.5, y + 0.2, z + 0.5));
    }

    // ---- the candle model --------------------------------------------------------------------------------------------
    /**
     * Where each candle stands, in sixteenths: {x, z, height} (x, z its corner; candles are three pixels square), as Minecraft
     * groups them: one in the middle; two side by side; three in a triangle; four in a square, each a little shorter.
     */
    static final int[][][] LAYOUT = {
            {{6, 6, 5}},
            {{4, 6, 5}, {9, 7, 4}},
            {{4, 8, 5}, {9, 8, 4}, {6, 3, 3}},
            {{4, 4, 5}, {9, 4, 4}, {4, 9, 4}, {9, 9, 3}}};
    /** v0.1.152: a candle is three pixels square, stubby, as in the Better Candles look. */
    static final float W = 3f;

    /** Kinds of box in the candle model. */
    public static final int BODY = 0, WICK = 1, RIM = 2, DRIP = 3, FLAME = 4, FLAME_CORE = 5;

    /**
     * v0.1.152 the candle model, after Minecraft's candles and the Better Candles look, as boxes in sixteenths
     * {x0, y0, z0, x1, y1, z1, kind}: each candle a two-pixel stick; a melted rim a hair proud of its top; a drip or two
     * running down its sides (different on each candle); a dark wick; and when lit, a little flame on the wick (an amber
     * outer flame round a pale core), drawn at full light.
     */
    public static List<float[]> model(int meta) {
        List<float[]> out = new ArrayList<>();
        int[][] l = LAYOUT[count(meta) - 1];
        boolean on = lit(meta);
        for (int i = 0; i < l.length; i++) {
            float x = l[i][0], z = l[i][1], h = l[i][2];
            out.add(new float[]{x, 0, z, x + W, h - 0.5f, z + W, BODY});
            out.add(new float[]{x - 0.2f, h - 0.5f, z - 0.2f, x + W + 0.2f, h, z + W + 0.2f, RIM});   // the soft melted lip
            // drips: which faces and how long depend on the candle, so a group never looks stamped out
            int seed = (l[i][0] * 7 + l[i][1] * 13 + i * 5) & 7;
            float d1 = 1.5f + (seed & 1), d2 = 1f + ((seed >> 1) & 1) * 1.5f;
            d1 = Math.min(d1, h - 1.2f); d2 = Math.min(d2, h - 1.2f);
            if ((seed & 1) == 0) out.add(new float[]{x + 0.6f, h - 0.5f - d1, z - 0.25f, x + 1.4f, h - 0.4f, z, DRIP});          // north face
            else out.add(new float[]{x + W, h - 0.5f - d1, z + 0.9f, x + W + 0.25f, h - 0.4f, z + 1.7f, DRIP});                    // east face
            if ((seed & 4) != 0) out.add(new float[]{x + 1.6f, h - 0.5f - d2, z + W, x + 2.4f, h - 0.4f, z + W + 0.25f, DRIP});  // south face
            float m = W / 2f;
            out.add(new float[]{x + m - 0.25f, h, z + m - 0.25f, x + m + 0.25f, h + 1.0f, z + m + 0.25f, WICK});
            if (on) {   // a slim teardrop: a wider amber body over the wick, a pale core, a narrow tip
                out.add(new float[]{x + m - 0.45f, h + 0.8f, z + m - 0.45f, x + m + 0.45f, h + 2.2f, z + m + 0.45f, FLAME});
                out.add(new float[]{x + m - 0.22f, h + 2.2f, z + m - 0.22f, x + m + 0.22f, h + 2.9f, z + m + 0.22f, FLAME});
                out.add(new float[]{x + m - 0.22f, h + 0.9f, z + m - 0.22f, x + m + 0.22f, h + 1.7f, z + m + 0.22f, FLAME_CORE});
            }
        }
        return out;
    }

    /** The candles of a state as whole-pixel boxes {x0, y0, z0, x1, y1, z1, wick (1 for the wick)} (bodies and wicks only). */
    public static List<int[]> boxes(int meta) {
        List<int[]> out = new ArrayList<>();
        for (int[] c : LAYOUT[count(meta) - 1]) {
            out.add(new int[]{c[0], 0, c[1], c[0] + 3, c[2], c[1] + 3, 0});
            out.add(new int[]{c[0] + 1, c[2], c[1] + 1, c[0] + 2, c[2] + 1, c[1] + 2, 1});
        }
        return out;
    }

    /** Where the flames sit (block-local, in blocks) for a lit state: just above each flame's tip. */
    public static double[][] flames(int meta) {
        int[][] l = LAYOUT[count(meta) - 1];
        double[][] out = new double[l.length][];
        for (int i = 0; i < l.length; i++) out[i] = new double[]{(l[i][0] + W / 2) / 16.0, (l[i][2] + 2.9) / 16.0, (l[i][1] + W / 2) / 16.0};
        return out;
    }

    // ---- using them --------------------------------------------------------------------------------------------------
    static boolean lighter(int held) { return held == FLINT_AND_STEEL || held == TORCH; }

    /** Right-click: add a candle, light or snuff candles, relight a burnt-out torch. True when handled. */
    public static boolean rightClick(MarshintineGameApp g) {
        if (g.targetBlock == null) return false;
        int slot = g.selectedSlot, held = g.menu.invCounts[slot] > 0 ? g.menu.invIds[slot] & 0xFFFF : 0;
        InfiniteChunkWorld w = g.chunkWorld;
        int tx = g.targetBlock[0], ty = g.targetBlock[1], tz = g.targetBlock[2];
        int id = w.getBlockIfLoaded(tx, ty, tz) & 0xFF, meta = w.getMeta(tx, ty, tz);
        if (isCandle(id, meta)) {
            boolean sameColour = isCustom(meta) ? held == DYEABLE && rgbOfTag(g.menu.invTags[slot]) == placedRgb(tx, ty, tz) : isCandleItem(held) && colourOfItem(held) == colour(meta);
            if (sameColour && count(meta) < 4) {   // one more candle
                int n = count(meta) + 1;
                w.setMeta(tx, ty, tz, candleMeta(colour(meta), n, lit(meta)));
                g.consumeHeld(); g.swingTimer = 1f; SoundEngine.playBlock(CLUSTER, false);
                g.net.sendBlock(tx, ty, tz, CLUSTER);
                if (n == 4) MarshintineScripting.fire("candles_four", Map.of());
                return true;
            }
            if (!lit(meta) && lighter(held)) {
                w.setMeta(tx, ty, tz, candleMeta(colour(meta), count(meta), true));
                if (held == FLINT_AND_STEEL) MarshintineToolWear.use(slot, 1);
                g.swingTimer = 1f; SoundEngine.playPop();
                g.net.sendBlock(tx, ty, tz, CLUSTER);
                MarshintineScripting.fire("candle_lit", Map.of("colour", isCustom(meta) ? hex(placedRgb(tx, ty, tz)) : COLOUR_KEYS[colour(meta)]));
                return true;
            }
            if (lit(meta) && held == 0) {   // pinch them out
                w.setMeta(tx, ty, tz, candleMeta(colour(meta), count(meta), false));
                for (double[] f : flames(meta)) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.Kind.SMOKE.ordinal(), tx + f[0], ty + f[1], tz + f[2], 0, 0.4, 0, 0x8A8684, 0.4f, 1.2f);
                g.swingTimer = 1f; g.net.sendBlock(tx, ty, tz, CLUSTER);
                return true;
            }
            return false;
        }
        if (isBurnt(id, meta) && lighter(held)) {
            w.setMeta(tx, ty, tz, meta & ~BURNT);
            if (held == FLINT_AND_STEEL) MarshintineToolWear.use(slot, 1);
            g.swingTimer = 1f; SoundEngine.playPop();
            g.net.sendBlock(tx, ty, tz, TORCH);
            MarshintineScripting.fire("torch_relit", Map.of());
            return true;
        }
        return false;
    }

    // ---- crafting ----------------------------------------------------------------------------------------------------
    static final int STRING = 140, BEESWAX = 655, GLASS = 26, SEA_SHARD = 275, GLOW_DUST = 185, SLATE = 3, MARSHDUST = 237;

    public static int[] recipe(int[] g, int h, int w) {
        if (g == null) return null;
        if (h == 2 && w == 1 && g[0] == STRING && g[1] == BEESWAX) return new int[]{candleItem(0), 1};
        if (h == 1 && w == 2 && ((g[0] == candleItem(1) && g[1] == BEESWAX) || (g[0] == BEESWAX && g[1] == candleItem(1)))) return new int[]{DYEABLE, 1};   // a white candle, ready to take any colour
        if (h == 3 && w == 3 && java.util.Arrays.equals(g, new int[]{GLASS, SEA_SHARD, GLASS, SEA_SHARD, GLOW_DUST, SEA_SHARD, GLASS, SEA_SHARD, GLASS})) return new int[]{SEA_LAMP, 1};
        if (h == 3 && w == 3 && java.util.Arrays.equals(g, new int[]{SLATE, MARSHDUST, SLATE, MARSHDUST, GLOW_DUST, MARSHDUST, SLATE, MARSHDUST, SLATE})) return new int[]{MARSHSTONE_LAMP, 2};
        // dyeing, shapeless: one candle of any colour and the colour's one or two dyes
        int candle = -1, n = 0; List<Integer> dyes = new ArrayList<>();
        for (int v : g) {
            if (v == 0) continue;
            n++;
            if (v == DYEABLE) return null;   // dyeable candles mix in dyeCraft
            if (isCandleItem(v)) { if (candle >= 0) return null; candle = v; }
            else dyes.add(v);
        }
        if (candle < 0 || dyes.isEmpty() || dyes.size() > 2 || n != dyes.size() + 1) return null;
        for (int c = 1; c < 16; c++) {
            int[] want = DYES[c];
            if (want.length != dyes.size()) continue;
            boolean ok = want.length == 1 ? dyes.get(0) == want[0]
                    : (dyes.get(0) == want[0] && dyes.get(1) == want[1]) || (dyes.get(0) == want[1] && dyes.get(1) == want[0]);
            if (ok && c != colourOfItem(candle)) return new int[]{candleItem(c), 1};
        }
        return null;
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------
    static int rgb(int r, int g, int b) { return 0xFF000000 | (cl(r) << 16) | (cl(g) << 8) | cl(b); }
    static int cl(int v) { return v < 0 ? 0 : Math.min(255, v); }
    static double n(int x, int y, int s) { long h = MarshintineNoise.hash(0x1A3BL + s, x, y); return ((h >>> 11) & 0xFFFF) / 65535.0; }

    /** Sea Lamp: frosted sea glass in a pale frame, its heart rippling with light. */
    static int[] seaLamp16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean frame = x == 0 || x == 15 || y == 0 || y == 15;
            boolean corner = (x <= 2 || x >= 13) && (y <= 2 || y >= 13);
            double cx = x - 7.5, cy = y - 7.5, d = Math.abs(cx) + Math.abs(cy);
            double ripple = 0.5 + 0.5 * Math.cos(d * 1.15);
            int c;
            if (frame) c = rgb(128, 196, 200);
            else if (corner) c = rgb(150, 214, 216);
            else {
                int v = (int) (196 + ripple * 52 + n(x, y, 3) * 10);
                c = rgb((int) (v * 0.84), v, Math.min(255, v + 6));
                if (d < 2.6) c = rgb(246, 255, 255);
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Marshstone Lamp side: carved slate round a window of glowing Marshdust, crossed by a slate lattice. */
    static int[] msSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean window = x >= 3 && x <= 12 && y >= 3 && y <= 12;
            boolean lattice = window && (x == 7 || x == 8 || y == 7 || y == 8);
            int c;
            if (!window || lattice) {
                int v = (int) (66 + n(x, y, 7) * 22 - (x == 0 || y == 15 ? 10 : 0) + (x == 15 || y == 0 ? 8 : 0));
                if (window) v += 14;   // the lattice catches the glow
                c = rgb(v, v + 2, v + 10);
            } else {
                double g = n(x / 2, y / 2, 9);
                c = rgb((int) (96 + g * 70), (int) (140 + g * 60), 255);
                if ((x + y) % 5 == 0) c = rgb(214, 232, 255);
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    static int[] msTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            int v = (int) (70 + n(x, y, 11) * 20);
            int c = rgb(v, v + 2, v + 10);
            if (d < 3.2) c = rgb(150, 190, 255);
            if (d < 1.6) c = rgb(226, 238, 255);
            if (Math.abs(d - 5.2) < 0.5) c = rgb(v - 18, v - 16, v - 8);   // a carved ring
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** The burnt-out torch: the rose torch's own picture with its head charred and its stick darkened. */
    static int[] burntTorch16(int[] sheet, int w, int cell) {
        int[] t = new int[256];
        int ox = 0, oy = 5 * cell;   // the rose torch is tile (0, 5) of the terrain sheet
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int sx = ox + x * cell / 16, sy = oy + y * cell / 16;
            int p = sy * w + sx < sheet.length ? sheet[sy * w + sx] : 0;
            int a = (p >>> 24) & 0xFF;
            if (a == 0) continue;
            int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
            if (y <= 9) {   // the head: charcoal with grey ash
                int v = (int) (34 + n(x, y, 13) * 26);
                if ((x + y) % 4 == 0) v += 30;
                t[y * 16 + x] = (a << 24) | (cl(v + 6) << 16) | (cl(v) << 8) | cl(v - 4);
            } else t[y * 16 + x] = (a << 24) | (cl((int) (r * 0.7)) << 16) | (cl((int) (g * 0.66)) << 8) | cl((int) (b * 0.62));
        }
        return t;
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_SEA_LAMP, seaLamp16());
        MarshintinePumpkins.put(sheet, w, cell, T_MS_SIDE, msSide16());
        MarshintinePumpkins.put(sheet, w, cell, T_MS_TOP, msTop16());
        MarshintinePumpkins.put(sheet, w, cell, T_BURNT_TORCH, burntTorch16(sheet, w, cell));
    }

    /** Item pictures: a candle in its wax colour, wick and all; the lamps as little cubes. */
    public static int[] icon16(int id) {
        int[] c = new int[256];
        if (isCandleItem(id) && id != DYEABLE) {
            float[] k = WAX[colourOfItem(id)];
            for (int y = 5; y < 15; y++) for (int x = 6; x < 10; x++) {
                double shade = x == 6 ? 1.08 : x == 9 ? 0.74 : 0.94;
                if (y == 5) shade = 1.18;
                int v = (int) ((0.88 + n(x, y, 17) * 0.12) * 255 * shade);
                c[y * 16 + x] = rgb((int) (v * k[0]), (int) (v * k[1]), (int) (v * k[2]));
            }
            c[6 * 16 + 9] = rgb((int) (255 * k[0] * 0.86), (int) (255 * k[1] * 0.86), (int) (255 * k[2] * 0.86));   // a drip
            c[7 * 16 + 9] = c[6 * 16 + 9];
            c[4 * 16 + 8] = rgb(40, 34, 30); c[3 * 16 + 8] = rgb(52, 44, 38);   // the wick
            return c;
        }
        if (id == DYEABLE) {   // a white candle with a ribbon of colours round its foot
            for (int y = 5; y < 15; y++) for (int x = 6; x < 10; x++) {
                double shade = x == 6 ? 1.04 : x == 9 ? 0.80 : 0.95;
                int v = (int) ((0.90 + n(x, y, 19) * 0.10) * 250 * shade);
                c[y * 16 + x] = rgb(v, v, v);
            }
            int[] band = {0xD8343C, 0xF2A22A, 0xF2E23A, 0x4AB04A, 0x3A6ADA, 0x9A4AD0};
            for (int x = 5; x < 11; x++) c[12 * 16 + x] = 0xFF000000 | band[x - 5];
            c[4 * 16 + 8] = rgb(40, 34, 30); c[3 * 16 + 8] = rgb(52, 44, 38);
            return c;
        }
        if (id == SEA_LAMP) MarshintineAtlasExt.cube(c, seaLamp16(), seaLamp16());
        else if (id == MARSHSTONE_LAMP) MarshintineAtlasExt.cube(c, msTop16(), msSide16());
        return c;
    }
}
