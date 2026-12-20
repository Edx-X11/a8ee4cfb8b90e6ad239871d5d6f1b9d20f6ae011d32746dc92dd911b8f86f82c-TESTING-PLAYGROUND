package xyz.etworks.marshintine;

/**
 * Alpha v0.1.24, "The Hollow Awakens" part 2: ruins, bones, ores and gear.
 *
 * <p>Broken halls and towers of hollowstone brick stand among the Basalt Spires; the half-buried skeletons of
 * something enormous lie across the Bone Barrens. Voidsilver ore sits deep in the isles and violet Gloamite hangs
 * from their undersides. Voidsilver makes the Hollow toolset and armour, the strongest in the game. Hush Veins in
 * the mould hum when something runs or digs near them, and wake the crawlers; Ember Vents breathe heat among the
 * spires. All of it is deterministic from the realm seed, and all of it is original.</p>
 */
public final class MarshintineHollowRuins {
    private MarshintineHollowRuins() {}

    // ---- ids (append-only) ----------------------------------------------------------------------------------------
    public static final int BONE_BLOCK = 404, HOLLOW_BRICK = 405, CRACKED_HOLLOW_BRICK = 406, VOIDSILVER_ORE = 407, GLOAMITE_ORE = 408,
            HUSH_VEIN = 409, EMBER_VENT = 410, RAW_VOIDSILVER = 411, VOIDSILVER_INGOT = 412, GLOAMITE_SHARD = 413,
            VOIDSILVER_PICKAXE = 414, VOIDSILVER_AXE = 415, VOIDSILVER_SHOVEL = 416, VOIDSILVER_HOE = 417, VOIDSILVER_SWORD = 418,
            VOIDSILVER_HELMET = 419, VOIDSILVER_CHESTPLATE = 420, VOIDSILVER_LEGGINGS = 421, VOIDSILVER_BOOTS = 422;
    public static final int FIRST_ITEM = BONE_BLOCK, LAST_ITEM = VOIDSILVER_BOOTS;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    /** Stone-host states after v0.1.23's 18..21. */
    public static final int S_BONE = 22, S_BRICK = 23, S_CRACKED = 24, S_VOIDSILVER = 25, S_GLOAMITE = 26, S_HUSH = 27, S_VENT = 28;
    /** Terrain extension tiles after v0.1.23's 67..73. */
    public static final int T_BONE = 74, T_BRICK = 75, T_CRACKED = 76, T_VOIDSILVER = 77, T_GLOAMITE = 78, T_HUSH = 79, T_VENT = 80;
    public static final int FIRST_TILE = 74, LAST_TILE = 80;
    /** Glowing states light the land like these ids: gloamite violet (corundum), vents (magma), hush veins faintly blue (marshdust). */
    public static int lightAs(int meta) { return meta == S_GLOAMITE ? 48 : meta == S_VENT ? 39 : meta == S_HUSH ? 236 : 0; }

    /** When the last block was broken (MarshintineHostiles.now), for the Hush Veins. */
    public static volatile double heardAt = -999;

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }

    interface W { void set(int x, int y, int z, int id, int meta); }

    // ---- per-chunk decoration (called by MarshintineHollowBiomes.generate) ---------------------------------------------
    public static void decorate(InfiniteChunkWorld.Chunk c, long seed) {
        W w = (x, y, z, id, meta) -> MarshintineOldKeeps.local(c, x, y, z, id, meta);
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            int[] col = MarshintineHollowBiomes.column(seed, x, z);
            if (col == null || Math.hypot(x + 0.5, z + 0.5) < 9) continue;
            for (int y = col[0]; y <= col[1] - 3; y++) {
                long h = hash(seed, x, z, y * 131L + 7);
                if (y <= col[0] + 1 && (h & 31) == 0) { w.set(x, y, z, STONE_HOST, S_GLOAMITE); continue; }   // gloamite on the undersides
                if (y > col[0] + 2 && (h % 170) == 0) w.set(x, y, z, STONE_HOST, S_VOIDSILVER);              // voidsilver deep inside
            }
            long t = hash(seed, x, z, 0x70F);
            if (col[2] == 2 && (t % 70) == 0) w.set(x, col[1], z, STONE_HOST, S_VENT);   // ember vents among the spires
            if (col[2] == 0 && (col[3] == MarshintineHollowBiomes.MOULDFEN || col[3] == MarshintineHollowBiomes.GLOOMCAP_FOREST)
                    && MarshintineHollowBiomes.noise(seed, x, z, 6, 0x4054) > 0.86) {     // hush veins in streaks through the mould
                w.set(x, col[1], z, STONE_HOST, S_HUSH);
                MarshintineHollowBiomes.clearLocal(c, x, col[1] + 1, z);
            }
        }
        int gx0 = Math.floorDiv(c.cx * 16 - 60, MarshintineHollowBiomes.ISLE_CELL), gx1 = Math.floorDiv(c.cx * 16 + 75, MarshintineHollowBiomes.ISLE_CELL);
        int gz0 = Math.floorDiv(c.cz * 16 - 60, MarshintineHollowBiomes.ISLE_CELL), gz1 = Math.floorDiv(c.cz * 16 + 75, MarshintineHollowBiomes.ISLE_CELL);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            MarshintineHollowBiomes.Isle is = MarshintineHollowBiomes.islesOf(seed, gx, gz)[0];
            if (is == null) continue;
            if (is.biome() == MarshintineHollowBiomes.BONE_BARRENS) skeleton(seed, is, w);
            if (is.biome() == MarshintineHollowBiomes.BASALT_SPIRES && is.r() >= 16) ruin(seed, is, w, c);
        }
    }

    /** The top of the land at (x, z), or the fallback when it is open void. */
    static int ground(long seed, int x, int z, int fallback) { int[] col = MarshintineHollowBiomes.column(seed, x, z); return col == null ? fallback : col[1]; }

    /** A giant skeleton lying across a Bone Barrens isle: a spine, arching ribs, a skull, a tapering tail, half sunk. */
    public static void skeleton(long seed, MarshintineHollowBiomes.Isle is, W w) {
        long h = hash(seed, is.x(), is.z(), 0x5E1E);
        double ang = (h & 1023) / 1023.0 * Math.PI * 2, dx = Math.cos(ang), dz = Math.sin(ang);
        int len = Math.min(is.r() * 2 - 6, 18 + (int) ((h >>> 10) % 14));
        double sx = is.x() - dx * len / 2.0, sz = is.z() - dz * len / 2.0;
        int base = is.y() - 1;
        for (int i = 0; i <= len; i++) {
            int x = (int) Math.round(sx + dx * i), z = (int) Math.round(sz + dz * i);
            double f = i / (double) len;
            int y = Math.min(base, ground(seed, x, z, base)) + (f < 0.75 ? 0 : -1);   // the tail sinks into the ash
            w.set(x, y, z, STONE_HOST, S_BONE);
            if (f > 0.18 && f < 0.7 && i % 3 == 0) {   // a pair of ribs arching up and over
                int r = 3 + (int) Math.round(Math.sin(f * Math.PI) * 3);
                for (int s = -1; s <= 1; s += 2) for (int k = 0; k <= 12; k++) {
                    double t = k / 12.0 * Math.PI * 0.85;
                    int px = (int) Math.round(x + -dz * s * Math.sin(t) * r), pz = (int) Math.round(z + dx * s * Math.sin(t) * r), py = y + (int) Math.round((1 - Math.cos(t)) * r * 0.8);
                    if (((h >>> (i + k)) & 15) == 0) continue;   // a few bones have fallen away
                    w.set(px, py, pz, STONE_HOST, S_BONE);
                }
            }
        }
        // the skull at the head end: a hollow, broken box with two eye sockets
        int hx = (int) Math.round(sx - dx * 3), hz = (int) Math.round(sz - dz * 3), hy = Math.min(base, ground(seed, hx, hz, base));
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int y = 0; y <= 4; y++) {
            boolean shell = Math.abs(a) == 2 || Math.abs(b) == 2 || y == 0 || y == 4;
            if (!shell) { w.set(hx + a, hy + y, hz + b, 0, 0); continue; }
            boolean eye = y == 2 && Math.abs(b) == 2 && Math.abs(a) == 1 || y == 2 && Math.abs(a) == 2 && Math.abs(b) == 1;
            if (eye || (hash(seed, hx + a, hz + b, y) & 7) == 0) continue;
            w.set(hx + a, hy + y, hz + b, STONE_HOST, S_BONE);
        }
    }

    /** A broken hall of hollowstone brick with a tower, on a Basalt Spires isle; its chest is registered for loot. */
    public static void ruin(long seed, MarshintineHollowBiomes.Isle is, W w, InfiniteChunkWorld.Chunk c) {
        long h = hash(seed, is.x(), is.z(), 0x2015);
        int x0 = is.x() - 5, z0 = is.z() - 7, y0 = is.y();
        for (int dx = -1; dx <= 11; dx++) for (int dz = -1; dz <= 15; dz++) {
            int x = x0 + dx, z = z0 + dz;
            boolean wall = dx == -1 || dx == 11 || dz == -1 || dz == 15;
            w.set(x, y0, z, STONE_HOST, brick(seed, x, y0, z));
            for (int y = y0 + 1; y <= y0 + 9; y++) w.set(x, y, z, 0, 0);   // clear the spires out of the hall
            if (wall) {
                int top = y0 + 3 + (int) (hash(seed, x, z, 0xA11) % 4);   // ragged wall tops
                boolean door = dz == -1 && dx >= 4 && dx <= 6 || dz == 15 && dx == 5;
                for (int y = y0 + 1; y <= top; y++) if (!(door && y <= y0 + 3)) w.set(x, y, z, STONE_HOST, brick(seed, x, y, z));
                if (dz % 4 == 1 && (dx == -1 || dx == 11)) w.set(x, y0 + 3, z, 0, 0);   // window slits
            }
            if (!wall && dx % 5 == 0 && dz % 5 == 0) for (int y = y0 + 1; y <= y0 + 5; y++) w.set(x, y, z, STONE_HOST, S_BRICK);   // pillars
        }
        // a tower in one corner, its top broken off
        int tx = x0 + ((h & 1) == 0 ? -1 : 8), tz = z0 + ((h & 2) == 0 ? -1 : 12), tall = 12 + (int) ((h >>> 2) % 6);
        for (int dx = 0; dx < 4; dx++) for (int dz = 0; dz < 4; dz++) for (int y = y0 + 1; y <= y0 + tall; y++) {
            boolean edge = dx == 0 || dx == 3 || dz == 0 || dz == 3;
            if (!edge) { w.set(tx + dx, y, tz + dz, 0, 0); continue; }
            if (y > y0 + tall - 3 && (hash(seed, tx + dx, tz + dz, y) & 1) == 0) continue;
            w.set(tx + dx, y, tz + dz, STONE_HOST, brick(seed, tx + dx, y, tz + dz));
        }
        // the hall's altar: a gloamite light and a chest
        w.set(x0 + 5, y0 + 1, z0 + 12, STONE_HOST, S_BRICK);
        w.set(x0 + 5, y0 + 2, z0 + 12, STONE_HOST, S_GLOAMITE);
        int cx = x0 + 3, cz = z0 + 12;
        w.set(cx, y0 + 1, cz, MarshintineOldKeeps.CHEST, 0);
        if (c != null && cx >> 4 == c.cx && cz >> 4 == c.cz) MarshintineLootEngine.registerLootChest(cx, y0 + 1, cz, MarshintineLootEngine.has("marshintine:hollow_ruin_chest") ? "marshintine:hollow_ruin_chest" : "marshintine:dungeon_chest");
    }

    static int brick(long seed, int x, int y, int z) { return (hash(seed, x, z, y * 17L) & 3) == 0 ? S_CRACKED : S_BRICK; }

    // ---- recipes ------------------------------------------------------------------------------------------------------
    /** The voidsilver tools and armour (classic patterns with ingots and sticks), hollow bricks and bone blocks. */
    public static int[] recipe(int[] p, int h, int w) {
        final int I = VOIDSILVER_INGOT, S = 12;
        if (h == 3 && w == 3) {
            if (eq(p, I, I, I, 0, S, 0, 0, S, 0)) return new int[]{VOIDSILVER_PICKAXE, 1};
            if (eq(p, I, I, 0, I, S, 0, 0, S, 0) || eq(p, 0, I, I, 0, S, I, 0, S, 0)) return new int[]{VOIDSILVER_AXE, 1};
            if (eq(p, 0, I, 0, 0, S, 0, 0, S, 0)) return new int[]{VOIDSILVER_SHOVEL, 1};
            if (eq(p, I, I, 0, 0, S, 0, 0, S, 0) || eq(p, 0, I, I, 0, S, 0, 0, S, 0)) return new int[]{VOIDSILVER_HOE, 1};
            if (eq(p, 0, I, 0, 0, I, 0, 0, S, 0)) return new int[]{VOIDSILVER_SWORD, 1};
            if (eq(p, I, I, I, I, 0, I, 0, 0, 0) || eq(p, 0, 0, 0, I, I, I, I, 0, I)) return new int[]{VOIDSILVER_HELMET, 1};
            if (eq(p, I, 0, I, I, I, I, I, I, I)) return new int[]{VOIDSILVER_CHESTPLATE, 1};
            if (eq(p, I, I, I, I, 0, I, I, 0, I)) return new int[]{VOIDSILVER_LEGGINGS, 1};
            if (eq(p, 0, 0, 0, I, 0, I, I, 0, I) || eq(p, I, 0, I, I, 0, I, 0, 0, 0)) return new int[]{VOIDSILVER_BOOTS, 1};
        }
        if (h == 2 && w == 2) {
            int hb = MarshintineOldKeeps.HOLLOWSTONE;
            if (p[0] == hb && p[1] == hb && p[2] == hb && p[3] == hb) return new int[]{HOLLOW_BRICK, 4};
            if (p[0] == 215 && p[1] == 215 && p[2] == 215 && p[3] == 215) return new int[]{BONE_BLOCK, 1};   // 4 bones
        }
        int n = 0, bone = 0; for (int v : p) if (v != 0) { n++; if (v == BONE_BLOCK) bone++; }
        if (n == 1 && bone == 1) return new int[]{215, 4};   // a bone block back into bones
        return null;
    }
    static boolean eq(int[] p, int... want) { if (p.length != want.length) return false; for (int i = 0; i < p.length; i++) if (p[i] != want[i]) return false; return true; }

    // ---- art --------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) {
            int[] t = MarshintineAtlasExt.tile(i);
            MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i));
        }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        int[] stone = MarshintineOldKeeps.terrain16(MarshintineOldKeeps.T_HOLLOW);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i), c;
            switch (i) {
                case T_BONE -> {   // old, ridged bone, yellowed at the seams
                    c = shade(0xFFE2DAC4, 0.86f + g / 160f);
                    if (y % 5 == 4) c = 0xFFB8AC8C;
                    if (grain(x, y, 13) > 29) c = 0xFFC8BCA0;
                }
                case T_BRICK, T_CRACKED -> {   // dark violet-grey brick, crisp mortar
                    int row = y / 4, off = (row & 1) * 4;
                    boolean mortar = y % 4 == 3 || (x + off) % 8 == 7;
                    c = mortar ? 0xFF120E16 : shade(0xFF3A3242, 0.86f + g / 140f);
                    if (i == T_CRACKED && !mortar && Math.abs((x * 3 + y * 5) % 23 - 11) == 0) c = 0xFF0A080C;
                    if (i == T_CRACKED && grain(x, y, 71) > 28) c = 0xFF56604A;   // mould in the cracks
                }
                case T_VOIDSILVER -> {   // hollowstone with pale silver flecks and a cold sheen
                    c = stone[y * 16 + x];
                    double d = Math.min(Math.hypot(x - 4, y - 5), Math.min(Math.hypot(x - 11, y - 10), Math.hypot(x - 9, y - 3)));
                    if (d < 1.7) c = d < 0.8 ? 0xFFF0F4FF : 0xFFB8C4D8;
                }
                case T_GLOAMITE -> {   // violet crystal facets that glow
                    c = shade(0xFF4A2A78, 0.8f + g / 100f);
                    if ((x + y) % 5 == 0 || (x - y + 16) % 6 == 0) c = 0xFFB890FF;
                    if (grain(x, y, 19) > 29) c = 0xFFF0E0FF;
                }
                case T_HUSH -> {   // mould split by pale blue veins that seem to listen
                    c = shade(0xFF2E3830, 0.8f + g / 110f);
                    double v = Math.abs(Math.sin(x * 0.7 + y * 0.35) * 5 - (y - 8) * 0.4);
                    if (v < 0.9) c = 0xFF8CD8F0;
                    if (x == 7 && y == 7 || x == 8 && y == 8) c = 0xFFE0FAFF;
                }
                case T_VENT -> {   // basalt round a glowing, cracked mouth
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    c = d < 2.5 ? 0xFFFFB060 : d < 3.5 ? 0xFFD04A20 : shade(0xFF2A2A2E, 0.82f + g / 120f);
                    if (d >= 3.5 && grain(x, y, 33) > 29) c = 0xFF6A2A18;
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Item icons of 404..422. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case BONE_BLOCK -> MarshintineAtlasExt.cube(t, terrain16(T_BONE), terrain16(T_BONE));
            case HOLLOW_BRICK -> MarshintineAtlasExt.cube(t, terrain16(T_BRICK), terrain16(T_BRICK));
            case CRACKED_HOLLOW_BRICK -> MarshintineAtlasExt.cube(t, terrain16(T_CRACKED), terrain16(T_CRACKED));
            case VOIDSILVER_ORE -> MarshintineAtlasExt.cube(t, terrain16(T_VOIDSILVER), terrain16(T_VOIDSILVER));
            case GLOAMITE_ORE -> MarshintineAtlasExt.cube(t, terrain16(T_GLOAMITE), terrain16(T_GLOAMITE));
            case HUSH_VEIN -> MarshintineAtlasExt.cube(t, terrain16(T_HUSH), terrain16(MarshintineHollowBiomes.T_MOULD_SIDE));
            case EMBER_VENT -> MarshintineAtlasExt.cube(t, terrain16(T_VENT), MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_BASALT_SIDE));
            case RAW_VOIDSILVER -> blob(t, 0xFF9AA4B8, 0xFFE8EEFF, 0xFF5A6070);
            case VOIDSILVER_INGOT -> ingot(t, 0xFFC8D2E8, 0xFFF4F8FF, 0xFF6A7488);
            case GLOAMITE_SHARD -> { for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int u = Math.abs(x - 7) * 2 + Math.abs(y - 8); if (u < 10) t[y * 16 + x] = u < 4 ? 0xFFF0E0FF : (x + y) % 3 == 0 ? 0xFFB890FF : 0xFF6A3AB0; } }
            case VOIDSILVER_PICKAXE, VOIDSILVER_AXE, VOIDSILVER_SHOVEL, VOIDSILVER_HOE, VOIDSILVER_SWORD -> tool(t, id - VOIDSILVER_PICKAXE);
            case VOIDSILVER_HELMET, VOIDSILVER_CHESTPLATE, VOIDSILVER_LEGGINGS, VOIDSILVER_BOOTS -> armour(t, id - VOIDSILVER_HELMET);
            default -> { return null; }
        }
        return t;
    }

    static void blob(int[] t, int body, int hi, int lo) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, (y - 8.5) * 1.2) + Math.sin(x * 1.3 + y) * 0.7;
            if (d < 5.8) t[y * 16 + x] = d < 2 && x < 8 ? hi : (x + y > 18 ? lo : body);
        }
    }
    static void ingot(int[] t, int body, int hi, int lo) {
        for (int y = 5; y <= 11; y++) for (int x = 2; x <= 13; x++) {
            int inset = y < 7 ? 7 - y : 0;
            if (x < 2 + inset || x > 13 - inset) continue;
            t[y * 16 + x] = y <= 6 ? hi : y >= 10 ? lo : body;
        }
    }
    /** Handle on a diagonal and a voidsilver head shaped for each tool (0 pick, 1 axe, 2 shovel, 3 hoe, 4 sword). */
    static void tool(int[] t, int kind) {
        int metal = 0xFFC8D2E8, dark = 0xFF6A7488, wood = 0xFF6A4A2A, glow = 0xFFB890FF;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) { int x = k, y = 15 - k; if (k < 4) t[y * 16 + x] = wood; else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy < 16) t[yy * 16 + xx] = dark; } } else { t[y * 16 + x] = k % 3 == 0 ? glow : metal; if (x - 1 >= 0) t[y * 16 + x - 1] = dark; } }
            return;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;   // handle
        switch (kind) {
            case 0 -> { for (int x = 3; x <= 13; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = metal; t[(y + 1) * 16 + x] = dark; } t[3 * 16 + 8] = glow; }
            case 1 -> { for (int y = 1; y <= 7; y++) for (int x = 8; x <= 13; x++) if (x - 8 <= 7 - y + 2) t[y * 16 + x] = x == 8 ? dark : metal; t[3 * 16 + 11] = glow; }
            case 2 -> { for (int y = 1; y <= 5; y++) for (int x = 10; x <= 14; x++) if (Math.hypot(x - 12, y - 3) < 2.6) t[y * 16 + x] = metal; t[3 * 16 + 12] = glow; }
            default -> { for (int x = 8; x <= 13; x++) { t[2 * 16 + x] = metal; t[3 * 16 + x] = dark; } t[2 * 16 + 12] = glow; }
        }
    }
    /** Voidsilver armour pieces with a violet gloamite inlay (0 helmet, 1 chestplate, 2 leggings, 3 boots). */
    static void armour(int[] t, int piece) {
        int metal = 0xFFC8D2E8, dark = 0xFF6A7488, glow = 0xFFB890FF;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean in = switch (piece) {
                case 0 -> y >= 3 && y <= 10 && x >= 3 && x <= 12 && !(y >= 7 && x >= 5 && x <= 10);
                case 1 -> y >= 2 && y <= 14 && x >= 2 && x <= 13 && !(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12));
                case 2 -> y >= 2 && y <= 14 && x >= 3 && x <= 12 && !(y >= 6 && x >= 7 && x <= 8);
                default -> y >= 7 && y <= 13 && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13));
            };
            if (in) t[y * 16 + x] = (x + y) % 7 == 0 ? glow : (y % 4 == 0 ? dark : metal);
        }
    }
}
