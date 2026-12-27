package xyz.etworks.marshintine;

/**
 * v0.1.71: pumpkins, carved pumpkins and jack o'lanterns. Written from scratch.
 *
 * <p>All three are stone-host states. A carved pumpkin or jack o'lantern has four states, one per facing, and its
 * face turns towards whoever placed it. Pumpkins grow wild in small patches in grassy country, and on pumpkin stems
 * (see {@link MarshintineFarm}). Shears carve a pumpkin where it stands; the face points at you and four seeds fall
 * out. A carved pumpkin and a torch make a jack o'lantern, which glows as brightly as a torch.</p>
 *
 * <p>Facing f (0..3) is {@link MarshintineBlockStates#facingFromYaw} of the placer. The face points back at them:
 * f 0 faces +Z (mesh dir 2), 1 faces -X (dir 5), 2 faces -Z (dir 3), 3 faces +X (dir 4).</p>
 */
public final class MarshintinePumpkins {
    private MarshintinePumpkins() {}

    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    public static final int S_PUMPKIN = 54, S_CARVED = 55, S_JACK = 59;   // carved 55..58, jack 59..62
    public static final int T_SIDE = 109, T_TOP = 110, T_CARVED = 111, T_JACK = 112;
    public static final int PUMPKIN = 453, CARVED_PUMPKIN = 454, JACK_O_LANTERN = 455, PUMPKIN_SEEDS = 456, PUMPKIN_PIE = 457;

    public static boolean isState(int meta) { return meta >= S_PUMPKIN && meta <= S_JACK + 3; }
    public static boolean is(int id, int meta) { return (id & 0xFF) == STONE_HOST && isState(meta); }
    public static boolean isPlainPumpkin(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == S_PUMPKIN; }
    public static boolean isCarved(int meta) { return meta >= S_CARVED && meta < S_CARVED + 4; }
    public static boolean isJack(int meta) { return meta >= S_JACK && meta < S_JACK + 4; }
    public static int facing(int meta) { return isCarved(meta) ? meta - S_CARVED : isJack(meta) ? meta - S_JACK : 0; }

    /** The mesh face (0 up, 1 down, 2 +Z, 3 -Z, 4 +X, 5 -X) the carving is on. */
    public static int faceDir(int f) { return switch (f & 3) { case 0 -> 2; case 1 -> 5; case 2 -> 3; default -> 4; }; }

    /** The state placed for an item's base state, turned to face a player looking along {@code yaw}. */
    public static int placeState(int baseState, double yaw) {
        int f = MarshintineBlockStates.facingFromYaw(yaw);
        if (baseState == S_CARVED) return S_CARVED + f;
        if (baseState == S_JACK) return S_JACK + f;
        return baseState;
    }

    public static int[] cubeTile(int meta, int dir) {
        if (!isState(meta)) return null;
        if (dir <= 1) return MarshintineAtlasExt.tile(T_TOP);
        if ((isCarved(meta) || isJack(meta)) && dir == faceDir(facing(meta))) return MarshintineAtlasExt.tile(isJack(meta) ? T_JACK : T_CARVED);
        return MarshintineAtlasExt.tile(T_SIDE);
    }

    public static int dropFor(int meta) {
        if (meta == S_PUMPKIN) return PUMPKIN;
        if (isCarved(meta)) return CARVED_PUMPKIN;
        if (isJack(meta)) return JACK_O_LANTERN;
        return 0;
    }

    /** A jack o'lantern lights the ground as a torch does. */
    public static int lightAs(int meta) { return isJack(meta) ? MarshintineGameApp.TORCH : 0; }

    /** Pumpkins are cut with an axe, about as quickly as planks; any tool or a bare hand gets the pumpkin back. */
    public static int mineAs(int id, int meta) { int slab = MarshintineNaturalSlabs.mineAs(id, meta); if (slab > 0) return slab;   /* v0.1.155 a natural slab digs like its ground */ int sky = MarshintineSky.mineAs(id, meta); if (sky > 0) return sky; int star = MarshintineStarfall.mineAs(id, meta); if (star > 0) return star; if ((id & 0xFF) == MarshintineStates114.STONE_HOST && MarshintineAerclouds.is(meta)) return MarshintineGameApp.LEAVES;   /* v0.1.102 aerclouds dig like cloud */ if ((id & 0xFF) == MarshintineStates114.STONE_HOST && (MarshintineEonTemples.is(meta) || MarshintineAstral.is(meta))) return 3;   /* v0.1.97/98: loader and marble dig like stone */ return is(id, meta) ? MarshintineGameApp.PLANKS : id & 0xFF; }   // v0.1.94: and the Sky's blocks

    // ---- textures (16 x 16 ARGB) -------------------------------------------------------------------------------
    static final int ORANGE = 0xFFDE7A22, RIB = 0xFFA5501B, HI = 0xFFF2A048, STEM = 0xFF5E6B2B, STEM_D = 0xFF3E4A1C;

    /** Ribbed orange rind: a deep groove every four pixels, a highlight between, darker at the top and bottom. */
    public static int[] side16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int m = (x + 1) & 3;
            int c = m == 0 ? RIB : m == 2 ? HI : ORANGE;
            float edge = y < 2 || y > 13 ? 0.86f : y < 3 || y > 12 ? 0.94f : 1f;
            c = MarshintineOldKeeps.shade(c, edge * (0.94f + MarshintineOldKeeps.grain(x, y, 0x50AB) / 420f));
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** The top: ribs running into a stalk in the middle. */
    public static int[] top16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, d = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
            double rib = Math.cos(a * 8);
            int c = rib > 0.72 ? RIB : rib < -0.6 ? HI : ORANGE;
            c = MarshintineOldKeeps.shade(c, (float) (0.86 + 0.14 * Math.min(1, d / 7)) * (0.95f + MarshintineOldKeeps.grain(x, y, 0x70B) / 500f));
            if (d < 2.2) c = (x + y) % 3 == 0 ? STEM_D : STEM;
            else if (d < 3.0) c = MarshintineOldKeeps.shade(RIB, 0.85f);
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Crescent-moon eyes, a little nose notch and a jagged grin. lit: candle glow in the cuts. */
    public static int[] face16(boolean lit) {
        int[] t = side16();
        boolean[] cut = new boolean[256];
        for (int y = 3; y <= 7; y++) for (int x = 1; x <= 14; x++) {   // two crescents, horns up
            for (int e = 0; e < 2; e++) {
                double cx = e == 0 ? 4.5 : 11.5, cy = 4.6;
                double d1 = Math.hypot(x - cx, (y - cy) * 1.15), d2 = Math.hypot(x - cx, (y - cy + 1.6) * 1.15);
                if (d1 < 2.9 && d2 > 2.4) cut[y * 16 + x] = true;
            }
        }
        cut[8 * 16 + 7] = cut[8 * 16 + 8] = true;                       // the nose
        for (int x = 2; x <= 13; x++) {                                  // the grin: a curved band with three teeth
            double mid = 10.5 + 1.6 * Math.cos((x - 7.5) / 6.0 * Math.PI / 2) ;
            int top = (int) Math.round(mid - 1.4 + (x - 7.5) * (x - 7.5) * -0.035), bot = (int) Math.round(mid + 1.2);
            for (int y = top; y <= bot; y++) {
                boolean tooth = (x == 4 || x == 8 || x == 11) && y == top;
                boolean lowTooth = (x == 6 || x == 10) && y == bot;
                if (!tooth && !lowTooth && y >= 0 && y < 16) cut[y * 16 + x] = true;
            }
        }
        for (int i = 0; i < 256; i++) {
            if (!cut[i]) continue;
            int x = i & 15, y = i >> 4;
            boolean rim = x > 0 && !cut[i - 1] || y > 0 && !cut[i - 16];
            if (lit) t[i] = rim ? 0xFFFFB13A : ((x + y) & 1) == 0 ? 0xFFFFE27A : 0xFFFFF1B4;
            else t[i] = rim ? 0xFF5A2A0C : 0xFF2A1406;
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        put(sheet, w, cell, T_SIDE, side16());
        put(sheet, w, cell, T_TOP, top16());
        put(sheet, w, cell, T_CARVED, face16(false));
        put(sheet, w, cell, T_JACK, face16(true));
    }

    static void put(int[] sheet, int w, int cell, int tile, int[] px) {
        int[] t = MarshintineAtlasExt.tile(tile);
        MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, px);
    }

    public static int[] icon16(int id) {
        int[] c = new int[256];
        switch (id) {
            case PUMPKIN -> MarshintineAtlasExt.cube(c, top16(), side16());
            case CARVED_PUMPKIN -> MarshintineAtlasExt.cube(c, top16(), face16(false));
            case JACK_O_LANTERN -> MarshintineAtlasExt.cube(c, top16(), face16(true));
            case PUMPKIN_SEEDS -> seeds(c);
            case PUMPKIN_PIE -> pie(c);
            default -> { return null; }
        }
        return c;
    }

    static void seeds(int[] c) {
        int[][] at = {{4, 5}, {9, 4}, {6, 9}, {11, 9}, {8, 12}};
        for (int[] p : at) {
            for (int dy = 0; dy < 3; dy++) for (int dx = 0; dx < 2; dx++) {
                int x = p[0] + dx, y = p[1] + dy;
                c[y * 16 + x] = dy == 0 && dx == 0 ? 0xFFFFF6DC : dy == 2 ? 0xFFC9B27E : 0xFFEFE0B6;
            }
            c[(p[1] + 3) * 16 + p[0]] = 0xFF8C7547;
        }
    }

    /** A round pie seen from above at a slant: a fluted crust ring, orange filling, a dab of cream. */
    static void pie(int[] c) {
        for (int y = 3; y < 14; y++) for (int x = 1; x < 15; x++) {
            double dx = (x - 7.5) / 6.6, dy = (y - 8.0) / 4.6, d = dx * dx + dy * dy;
            if (d > 1) continue;
            int col;
            if (d > 0.62) col = ((x + y) & 1) == 0 ? 0xFFC98A45 : 0xFFB37434;   // crust
            else col = MarshintineOldKeeps.shade(0xFFD8742A, 0.92f + MarshintineOldKeeps.grain(x, y, 0x91E) / 300f);
            c[y * 16 + x] = col;
        }
        for (int x = 2; x < 14; x++) { int y = 13; if (Math.abs(x - 7.5) < 6) c[y * 16 + x] = 0xFF8E5826; }   // the tin's lip
        c[7 * 16 + 7] = c[7 * 16 + 8] = c[8 * 16 + 8] = 0xFFFFF7E6; c[8 * 16 + 7] = 0xFFF0E2C6;           // cream
    }

    // ---- recipes -----------------------------------------------------------------------------------------------
    /**
     * A carved pumpkin and a torch make a jack o'lantern; a pumpkin alone makes four seeds; a pumpkin, sugar and an
     * egg make a pumpkin pie (all shapeless).
     */
    public static int[] recipe(int[] p, int h, int w) {
        java.util.Map<Integer, Integer> c = new java.util.HashMap<>(); int n = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; }
        if (n == 2 && c.getOrDefault(CARVED_PUMPKIN, 0) == 1 && c.getOrDefault((int) MarshintineGameApp.TORCH, 0) == 1) return new int[]{JACK_O_LANTERN, 1};
        if (n == 1 && c.getOrDefault(PUMPKIN, 0) == 1) return new int[]{PUMPKIN_SEEDS, 4};
        if (n == 3 && c.getOrDefault(PUMPKIN, 0) == 1 && c.getOrDefault(145, 0) == 1 && c.getOrDefault(154, 0) == 1) return new int[]{PUMPKIN_PIE, 1};
        return null;
    }
}
