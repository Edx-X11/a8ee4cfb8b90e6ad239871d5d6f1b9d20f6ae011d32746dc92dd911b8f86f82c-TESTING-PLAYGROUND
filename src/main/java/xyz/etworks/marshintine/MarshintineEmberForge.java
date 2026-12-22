package xyz.etworks.marshintine;

/**
 * v0.1.76 "The Ember Forges": the Keepers' forges in the Ember Abyss, ember garnets and the garnet tools.
 *
 * <p>Long before the Keepers of the Glass set their gardens drifting in the Hollow and sleeping in the Basalt Deeps,
 * they worked their metal far below, where the rock runs hot. Their forges still stand over the lava lakes of the
 * Ember Abyss (around Y -1500 to -1640): square halls of ember brick on a pedestal in a great cavern, with a hearth of
 * living magma in the middle, four bridges over the lava and tunnels climbing away into the rock.
 *
 * <ul>
 *   <li><b>Ember garnets</b> grow in the basalt of the Ember Abyss (new realms only). They need a rose crystal pickaxe
 *   or better.</li>
 *   <li><b>Garnet tools</b> (pickaxe, axe, shovel, hoe, sword): forged from ember garnets, as strong as corundum, and
 *   still hot. What the pickaxe, axe or shovel digs comes out already smelted (ores to ingots, sand to glass); a garnet
 *   sword sets what it strikes smouldering, hurting it a little longer.</li>
 *   <li><b>Ember brick</b>: the forges' dark brick with glowing seams; mined from the halls or made from basalt and a
 *   garnet.</li>
 * </ul>
 * Written from scratch, a pure function of the seed and position like the rest of the deep.
 */
public final class MarshintineEmberForge {
    private MarshintineEmberForge() {}

    public static final int GEN_VERSION = 147;
    public static final int S_GARNET_ORE = 80, S_EMBER_BRICK = 81;
    public static final int T_GARNET_ORE = 151, T_EMBER_BRICK = 152;
    public static final int EMBER_GARNET = 476, GARNET_PICKAXE = 477, GARNET_AXE = 478, GARNET_SHOVEL = 479, GARNET_HOE = 480, GARNET_SWORD = 481, EMBER_BRICK = 482;
    public static final int CELL = 720;
    public static final float SMOULDER_SECONDS = 4f;
    static final byte AIR = 0, HOST = 25, MAGMA = 39, CHEST = 14, LANTERN = 82;
    static final long S_FORGE = 0x464F5247L;   // "FORG"

    public static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= GEN_VERSION && s.preset == 0;
    }

    public static boolean isGarnetTool(int id) { return id >= GARNET_PICKAXE && id <= GARNET_SWORD; }
    public static boolean isHotTool(int id) { return id == GARNET_PICKAXE || id == GARNET_AXE || id == GARNET_SHOVEL; }

    // ---- ore ----------------------------------------------------------------------------------------------------------
    /** True when this rock in the Ember Abyss is an ember garnet (called after the older ores have had their turn). */
    public static boolean garnet(int roll) { return roll >= 10 && roll < 13 && on(); }

    // ---- where the forges stand ---------------------------------------------------------------------------------------
    /** The forge in a cell (its hall floor at y), or null. Two cells in three have one. */
    public record Forge(int x, int y, int z) {}

    static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }

    public static Forge of(long seed, int gx, int gz) {
        long h = mix(seed ^ S_FORGE ^ (gx * 0x9E3779B97F4A7C15L) ^ (gz * 0xC2B2AE3D27D4EB4FL));
        if (Long.remainderUnsigned(h, 3) == 0) return null;
        int x = gx * CELL + 100 + (int) Long.remainderUnsigned(h >>> 8, CELL - 200);
        int z = gz * CELL + 100 + (int) Long.remainderUnsigned(h >>> 28, CELL - 200);
        int y = -1640 + (int) Long.remainderUnsigned(h >>> 48, 140);
        return new Forge(x, y, z);
    }

    /** The forge whose cavern may reach (x, z), or null. */
    public static Forge at(long seed, int x, int z) {
        Forge f = of(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        return f != null && Math.abs(x - f.x) <= REACH && Math.abs(z - f.z) <= REACH ? f : null;
    }

    static final int HALL = 9, PLINTH = 12, CAVE_R = 34, CAVE_UP = 20, CAVE_DOWN = 10, REACH = 72;

    /** The tunnel floor along a bridge: level across the cavern, then climbing one block in two. */
    static int deck(Forge f, double along) { return along <= CAVE_R + 2 ? f.y : f.y + (int) ((along - CAVE_R - 2) / 2); }

    /** Writes the forge's share of one deep section over the strata; returns the (maybe new) meta array. */
    public static byte[] fill(long seed, int cx, int cz, int baseY, byte[] out, byte[] meta) {
        if (!on()) return meta;
        int bx = cx * 16, bz = cz * 16;
        Forge f = null;
        for (int[] p : new int[][]{{bx + 8, bz + 8}, {bx, bz}, {bx + 15, bz + 15}, {bx + 15, bz}, {bx, bz + 15}}) { f = at(seed, p[0], p[1]); if (f != null) break; }
        if (f == null) return meta;
        int lo = f.y - CAVE_DOWN - 2, hi = f.y + (REACH - CAVE_R) / 2 + CAVE_UP + 6;
        if (baseY + 15 < lo || baseY > hi) return meta;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz, dx = x - f.x, dz = z - f.z, ax = Math.abs(dx), az = Math.abs(dz), ring = Math.max(ax, az);
            double hd = Math.hypot(dx, dz);
            // the bridges run out along both axes from the four doors
            boolean bridgeX = az <= 2 && ax > HALL, bridgeZ = ax <= 2 && az > HALL && !bridgeX;
            double along = bridgeX ? ax : bridgeZ ? az : 0;
            int cross = bridgeX ? az : ax;
            for (int ly = 0; ly < 16; ly++) {
                int y = baseY + ly, dy = y - f.y, i = (ly << 8) | (lx << 4) | lz;
                int id = -1, m = 0;
                if ((bridgeX || bridgeZ) && along <= REACH && y >= deck(f, along) - 1 && y <= deck(f, along) + 4 && (cross <= 1 || along < CAVE_R)) {
                    // five wide over the lava (three to walk on between low parapets), three wide in the tunnels beyond
                    int dk = deck(f, along);
                    if (y <= dk) { id = HOST; m = S_EMBER_BRICK; }
                    else id = AIR;
                    if (y == dk + 1 && cross == 2) { id = HOST; m = S_EMBER_BRICK; }   // a low parapet
                    if (y == dk + 2 && cross == 2 && ((int) along) % 6 == 0) id = LANTERN;
                } else {
                    int hid = ring <= HALL + 1 && dy <= 11 ? hall(dx, dz, ax, az, ring, dy) : -2;
                    if (hid != -2) {   // the hall
                        id = hid;
                        if (id == HOST) m = S_EMBER_BRICK;
                        if (id == CHEST) MarshintineLootEngine.registerLootChest(x, y, z, "marshintine:ember_forge_chest");
                    } else if (ring <= PLINTH && dy <= 0 && dy >= -CAVE_DOWN - 1) {   // the pedestal it stands on
                        id = HOST; m = S_EMBER_BRICK;
                    } else {   // the cavern: a lava lake under a domed roof
                        double up = dy > 0 ? CAVE_UP : CAVE_DOWN, e = Math.pow(hd / CAVE_R, 2) + Math.pow(dy / up, 2);
                        if (e < 1) id = dy <= -3 ? MAGMA : AIR;
                        else if (e < 1.15 && dy < 0) { id = HOST; m = MarshintineStates114.S_BASALT; }   // a basalt rim holds the lake
                    }
                }
                if (id < 0) continue;
                out[i] = (byte) id;
                if (m != 0 || (meta != null && meta[i] != 0)) { if (meta == null) meta = new byte[4096]; meta[i] = (byte) m; }
            }
        }
        return meta;
    }

    /**
     * One block of the hall: 17 x 17 inside its walls, eight high, four doors, buttresses outside and a crenellated
     * roof edge, a magma hearth in the middle and four chests. Returns -2 where the hall has nothing to say.
     */
    static int hall(int dx, int dz, int ax, int az, int ring, int dy) {
        if (ring == HALL + 1) {   // buttresses between the windows, clear of the doors
            int along = Math.min(ax, az);
            return dy >= 1 && dy <= 8 && along >= 4 && along % 4 == 0 ? HOST : -2;
        }
        if (dy == 11) return ring == HALL && (ax + az) % 2 == 0 ? HOST : -2;   // crenellations
        if (dy <= 0) {   // the floor (the pedestal carries on beneath)
            if (dy == 0 && ax <= 1 && az <= 1) return MAGMA;   // the hearth
            return dy >= -CAVE_DOWN - 1 ? HOST : -2;
        }
        boolean door = (ax <= 1 || az <= 1) && ring == HALL && dy <= 4;
        if (ring == HALL) {   // walls with windows and doors
            if (door) return AIR;
            if (dy == 6 && (ax % 4 == 2 || az % 4 == 2) && Math.min(ax, az) != HALL) return AIR;   // windows
            if (dy == 5 && (ax == 0 || az == 0)) return LANTERN;   // a lamp over each door
            return HOST;
        }
        if (dy >= 9 && ring <= 1) return AIR;   // a smoke hole over the hearth
        if (dy == 10 || (dy == 9 && ring >= HALL - 1)) return HOST;   // the roof, with a step under its edge
        if (ring == 2 && dy == 1 && (ax == 2) != (az == 2)) return HOST;   // a low rim round the hearth
        if (ax == 2 && az == 2 && dy <= 3) return HOST;   // four short posts at its corners...
        if (ax == 2 && az == 2 && dy == 4) return LANTERN;   // ...with lanterns
        if (ax == HALL - 2 && az == HALL - 2 && dy == 1) return CHEST;   // a chest in each corner
        if ((ax == HALL - 1 || az == HALL - 1) && dy == 5 && (ax + az) % 5 == 0) return LANTERN;   // lamps along the walls
        return AIR;
    }

    // ---- the garnet tools ---------------------------------------------------------------------------------------------
    /** What a hot garnet tool turns a dug drop into (its smelted form), or the drop unchanged. */
    public static int smelted(int tool, int drop) {
        if (!isHotTool(tool)) return drop;
        MarshintineSmeltingEngine.SmeltRecipe r = MarshintineSmeltingEngine.RECIPES.get(drop);
        return r == null || r.outputId <= 0 ? drop : r.outputId;
    }

    /** Shaped recipes: the garnet tools (classic patterns), and 4 basalt round a garnet for ember brick. */
    public static int[] recipe(int[] p, int h, int w) {
        final int G = EMBER_GARNET, S = 12;
        if (h == 3 && w == 3) {
            if (eq(p, G, G, G, 0, S, 0, 0, S, 0)) return new int[]{GARNET_PICKAXE, 1};
            if (eq(p, G, G, 0, G, S, 0, 0, S, 0) || eq(p, 0, G, G, 0, S, G, 0, S, 0)) return new int[]{GARNET_AXE, 1};
            if (eq(p, 0, G, 0, 0, S, 0, 0, S, 0)) return new int[]{GARNET_SHOVEL, 1};
            if (eq(p, G, G, 0, 0, S, 0, 0, S, 0) || eq(p, 0, G, G, 0, S, 0, 0, S, 0)) return new int[]{GARNET_HOE, 1};
            if (eq(p, 0, G, 0, 0, G, 0, 0, S, 0)) return new int[]{GARNET_SWORD, 1};
            int b = MarshintineStates114.BASALT;
            if (eq(p, 0, b, 0, b, G, b, 0, b, 0)) return new int[]{EMBER_BRICK, 4};
        }
        if (h == 3 && w == 1) {
            if (p[0] == G && p[1] == S && p[2] == S) return new int[]{GARNET_SHOVEL, 1};
            if (p[0] == G && p[1] == G && p[2] == S) return new int[]{GARNET_SWORD, 1};
        }
        return null;
    }

    static boolean eq(int[] p, int... want) {
        if (p.length != want.length) return false;
        for (int i = 0; i < want.length; i++) if (p[i] != want[i]) return false;
        return true;
    }

    // ---- textures -----------------------------------------------------------------------------------------------------
    /** Basalt with red garnet crystals, a few catching the light. */
    public static int[] ore16() {
        int[] t = MarshintineAtlasExt2.terrain16(MarshintineAtlasExt2.T_BASALT_SIDE).clone();
        int[][] gems = {{3, 3}, {10, 2}, {6, 7}, {12, 9}, {2, 11}, {8, 12}};
        for (int[] g : gems) for (int oy = 0; oy < 2; oy++) for (int ox = 0; ox < 2; ox++) {
            int x = g[0] + ox, y = g[1] + oy;
            t[y * 16 + x] = ox == 0 && oy == 0 ? 0xFFFF8A72 : (ox + oy == 2 ? 0xFF7A1020 : 0xFFC8283A);
        }
        return t;
    }

    /** Dark basalt brick with faint ember-red mortar seams. */
    public static int[] brick16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean seam = y % 4 == 3 || ((x + ((y / 4) % 2) * 4) % 8 == 7);
            float k = 0.9f + MarshintineOldKeeps.grain(x, y, 0xE3B) / 260f;
            t[y * 16 + x] = seam ? MarshintineOldKeeps.shade(0xFF9A2A18, 0.85f + ((x * 7 + y * 3) % 5) * 0.06f) : MarshintineOldKeeps.shade(0xFF2E2A2E, k);
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_GARNET_ORE, ore16());
        MarshintinePumpkins.put(sheet, w, cell, T_EMBER_BRICK, brick16());
    }

    public static boolean isState(int meta) { return meta == S_GARNET_ORE || meta == S_EMBER_BRICK; }
    public static int[] cubeTile(int meta, int dir) { return meta == S_GARNET_ORE ? MarshintineAtlasExt.tile(T_GARNET_ORE) : meta == S_EMBER_BRICK ? MarshintineAtlasExt.tile(T_EMBER_BRICK) : null; }
    public static int dropFor(int meta) { return meta == S_GARNET_ORE ? EMBER_GARNET : meta == S_EMBER_BRICK ? EMBER_BRICK : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case EMBER_GARNET -> {   // a faceted red gem
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int u = Math.abs(x - 7) + Math.abs(y - 8);
                    if (u > 6 || y < 3 || y > 13) continue;
                    t[y * 16 + x] = u < 2 ? 0xFFFFB0A0 : (x < 7 && y < 8) ? 0xFFF0485A : (x + y > 16 ? 0xFF6A0C18 : 0xFFC8283A);
                }
            }
            case EMBER_BRICK -> MarshintineAtlasExt.cube(t, brick16(), brick16());
            case GARNET_PICKAXE, GARNET_AXE, GARNET_SHOVEL, GARNET_HOE, GARNET_SWORD -> tool(t, id - GARNET_PICKAXE);
            default -> { return null; }
        }
        return t;
    }

    /** A dark handle and a garnet head, glowing at the edge, for each tool (0 pick, 1 axe, 2 shovel, 3 hoe, 4 sword). */
    static void tool(int[] t, int kind) {
        int gem = 0xFFC8283A, dark = 0xFF6A0C18, hot = 0xFFFF9A50, wood = 0xFF3A2A26;
        if (kind == 4) {
            for (int k = 0; k < 16; k++) {
                int x = k, y = 15 - k;
                if (k < 4) t[y * 16 + x] = wood;
                else if (k == 4) { for (int q = -2; q <= 2; q++) { int xx = 4 + q, yy = 11 + q; if (xx >= 0 && yy >= 0 && yy < 16) t[yy * 16 + xx] = dark; } }
                else if (k < 15) { t[y * 16 + x] = gem; if (y + 1 < 16) t[(y + 1) * 16 + x] = k % 3 == 0 ? hot : dark; }
            }
            return;
        }
        for (int k = 2; k < 15; k++) t[(15 - k) * 16 + k - 1] = wood;   // handle
        switch (kind) {
            case 0 -> { for (int x = 3; x <= 13; x++) { int y = 2 + Math.abs(x - 8) / 2; t[y * 16 + x] = gem; t[(y + 1) * 16 + x] = dark; } t[2 * 16 + 3] = hot; t[2 * 16 + 13] = hot; }
            case 1 -> { for (int y = 1; y <= 7; y++) for (int x = 8; x <= 13; x++) if (x - 8 <= 7 - y + 2) t[y * 16 + x] = x == 8 ? dark : (x == 13 || y == 1 ? hot : gem); }
            case 2 -> { for (int y = 1; y <= 5; y++) for (int x = 10; x <= 14; x++) if (Math.hypot(x - 12, y - 3) < 2.6) t[y * 16 + x] = y == 1 ? hot : gem; }
            default -> { for (int x = 8; x <= 13; x++) { t[2 * 16 + x] = gem; t[3 * 16 + x] = dark; } t[2 * 16 + 13] = hot; }
        }
    }
}
