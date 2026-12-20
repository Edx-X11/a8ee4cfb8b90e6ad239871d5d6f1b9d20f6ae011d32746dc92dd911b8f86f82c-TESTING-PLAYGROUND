package xyz.etworks.marshintine;

/**
 * Alpha v0.1.22: Old Keeps, the Void Gate and the Hollow.
 *
 * <p>An Old Keep is a rare fortress buried between Y -70 and Y -30, one at most in each 40 x 40 chunk cell. Its middle is
 * the gate hall: a ring of twelve Void Gate frames round a pit of obsidian. Corridors run out to four wings: a library,
 * a cell block, store rooms and a fountain hall. A Wayfinder (held in the hand) points to the nearest keep.</p>
 *
 * <p>A Void Eye set in every frame of a ring opens the gate. Stepping in drops the player into the Hollow, a small,
 * dark dimension of floating hollowstone with one island in the middle, its own open gate home and the Hollow Warden.
 * Everything here is deterministic from the realm seed, and all of it is original.</p>
 */
public final class MarshintineOldKeeps {
    private MarshintineOldKeeps() {}

    // ---- ids (append-only) ----------------------------------------------------------------------------------------
    public static final int VOID_EYE = 390, WAYFINDER = 391, KEEP_BRICK = 392, VOID_GATE_FRAME = 393, HOLLOWSTONE = 394,
            HOLLOW_SHARD = 395, HOLLOW_BLADE = 396;
    public static final int FIRST_ITEM = VOID_EYE, LAST_ITEM = HOLLOW_BLADE;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    /** Stone-host states (after v0.1.19's 12 and 13). */
    public static final int S_KEEP_BRICK = 14, S_GATE_FRAME = 15, S_GATE_FRAME_EYE = 16, S_HOLLOWSTONE = 17;
    /** Terrain extension tiles. */
    public static final int T_KEEP_BRICK = 62, T_GATE_SIDE = 63, T_GATE_TOP = 64, T_GATE_TOP_EYE = 65, T_HOLLOW = 66;
    public static final int FIRST_TILE = 62, LAST_TILE = 66;
    /** Creature kind of the Hollow Warden (after the citadel guardians, 23 and 24). */
    public static final int WARDEN = 25;
    /** The bit of the saved "bosses beaten" value for the Warden (1 and 2 are the Misty Veil's). */
    public static final int WARDEN_BIT = 4;
    /** The Hollow's dimension number and its region folder. */
    public static final int HOLLOW = 2;
    public static final String DIR = "the_hollow";
    /** Keeps generate in realms made with v0.1.22 or later. */
    public static final int GEN_VERSION = 120;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    public static final int KEEP_CELL = 40, KEEP_MIN_Y = -70, KEEP_MAX_Y = -30, KEEP_REACH = 48;
    /** The Hollow: island top, island radius and how far the islets reach. */
    public static final int HOLLOW_TOP = 64, ISLAND_R = 28, ISLET_CELL = 48, ISLET_REACH = 400;

    static final int AIR = 0, WATER = 6, PLANKS = 10, CHEST = 14, SLATE = 3, IRON_GRATE = 44, CRYSTAL_LAMP = 49, LANTERN = 82,
            COBWEB = 247, COBBLE = 171, MOSSY = 172;

    static long mix(long z) { z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L; z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL; return z ^ (z >>> 31); }
    static long hash(long seed, long a, long b, long salt) { return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt)); }

    // ---- where the keeps are ----------------------------------------------------------------------------------------
    /** A keep: the middle of its gate hall (floor at y) in world blocks. */
    public record Keep(int x, int y, int z) {
        /** The gate: frames stand at y + 1 round a 3 x 3 pit. */
        public int gateY() { return y + 1; }
        public boolean inside(double px, double py, double pz) { return Math.abs(px - x) <= KEEP_REACH && Math.abs(pz - z) <= KEEP_REACH && py >= y - 1 && py <= y + 12; }
    }

    /** The keep of the 40 x 40 chunk cell (gx, gz), or null when that cell has none (one cell in four). */
    public static Keep keepOfCell(long seed, int gx, int gz) {
        long h = hash(seed, gx, gz, 0x4B3E9L);
        if ((h & 3) == 0) return null;
        int ox = 6 + (int) (((h >>> 2) & 0xFFFF) % (KEEP_CELL - 12)), oz = 6 + (int) (((h >>> 18) & 0xFFFF) % (KEEP_CELL - 12));
        int y = KEEP_MIN_Y + (int) ((h >>> 40) % (KEEP_MAX_Y - KEEP_MIN_Y));
        return new Keep((gx * KEEP_CELL + ox) * 16 + 8, y, (gz * KEEP_CELL + oz) * 16 + 8);
    }

    /** The keep whose cell holds chunk (cx, cz), or null. */
    public static Keep keepNearChunk(long seed, int cx, int cz) { return keepOfCell(seed, Math.floorDiv(cx, KEEP_CELL), Math.floorDiv(cz, KEEP_CELL)); }

    /** The nearest keep to (x, z), searching this cell and its neighbours, or null. */
    public static Keep nearest(long seed, double x, double z) {
        int gx = Math.floorDiv((int) Math.floor(x) >> 4, KEEP_CELL), gz = Math.floorDiv((int) Math.floor(z) >> 4, KEEP_CELL);
        Keep best = null; double bd = Double.MAX_VALUE;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            Keep kp = keepOfCell(seed, gx + i, gz + k);
            if (kp == null) continue;
            double d = Math.hypot(kp.x() - x, kp.z() - z);
            if (d < bd) { bd = d; best = kp; }
        }
        return best;
    }

    /** What a Wayfinder says: distance and compass direction (north is -Z), or a line for no keep. */
    public static String wayfinderText(long seed, double x, double y, double z) {
        Keep k = nearest(seed, x, z);
        if (k == null) return "THE WAYFINDER SPINS: NO OLD KEEP NEARBY";
        double dx = k.x() + 0.5 - x, dz = k.z() + 0.5 - z, d = Math.hypot(dx, dz);
        if (d < 6) return "THE WAYFINDER POINTS STRAIGHT DOWN: THE GATE HALL IS " + Math.max(0, (int) Math.round(y - k.gateY())) + " BLOCKS BELOW";
        String[] dirs = {"NORTH", "NORTH-EAST", "EAST", "SOUTH-EAST", "SOUTH", "SOUTH-WEST", "WEST", "NORTH-WEST"};
        double ang = Math.toDegrees(Math.atan2(dx, -dz));   // 0 = north (-z), 90 = east (+x)
        int i = (int) Math.floorMod(Math.round(ang / 45.0), 8);
        int down = (int) Math.round(y - k.gateY());
        return "OLD KEEP: " + (int) Math.round(d) + " BLOCKS " + dirs[i] + (down > 0 ? ", " + down + " DOWN" : "");
    }

    // ---- building a keep ----------------------------------------------------------------------------------------------
    /** A box of interior space (inclusive, offsets from the keep middle; y from the floor). Walls wrap it one block thick. */
    record Room(int x0, int x1, int y0, int y1, int z0, int z1) {}

    /** The rooms and corridors: the gate hall, four corridors and four wings. */
    static final Room[] ROOMS = {
            new Room(-8, 8, 1, 8, -8, 8),        // gate hall
            new Room(-1, 1, 1, 4, -33, -9),      // north corridor
            new Room(-1, 1, 1, 4, 9, 33),        // south corridor
            new Room(9, 33, 1, 4, -1, 1),        // east corridor
            new Room(-33, -9, 1, 4, -1, 1),      // west corridor
            new Room(-6, 6, 1, 6, -46, -34),     // library (north)
            new Room(-6, 6, 1, 5, 34, 46),       // cell block (south)
            new Room(34, 46, 1, 5, -6, 6),       // store rooms (east)
            new Room(-46, -34, 1, 7, -6, 6),     // fountain hall (west)
    };

    public interface Writer { void set(int x, int y, int z, int id, int meta); }

    /** The twelve frame positions (dx, dz) round the 3 x 3 pit of a gate. */
    public static final int[][] RING = {{-1, -2}, {0, -2}, {1, -2}, {-1, 2}, {0, 2}, {1, 2}, {-2, -1}, {-2, 0}, {-2, 1}, {2, -1}, {2, 0}, {2, 1}};

    /**
     * Writes the parts of the keep in the cell of chunk (cx, cz) that fall inside that chunk, and registers its chests'
     * loot through {@code chest}. Returns the number of blocks written.
     */
    public static int buildKeep(long seed, int cx, int cz, Writer out, java.util.function.BiConsumer<int[], String> chest) {
        Keep k = keepNearChunk(seed, cx, cz);
        if (k == null) return 0;
        int x0 = cx * 16, z0 = cz * 16;
        if (x0 + 15 < k.x() - KEEP_REACH || x0 > k.x() + KEEP_REACH || z0 + 15 < k.z() - KEEP_REACH || z0 > k.z() + KEEP_REACH) return 0;
        int[] n = {0};
        Writer w = (x, y, z, id, meta) -> {
            if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) return;
            out.set(x, y, z, id, meta); n[0]++;
        };
        // 1. walls, floors and ceilings of every room
        for (Room r : ROOMS) for (int dx = r.x0() - 1; dx <= r.x1() + 1; dx++) for (int dz = r.z0() - 1; dz <= r.z1() + 1; dz++) {
            int x = k.x() + dx, z = k.z() + dz;
            if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15) continue;
            for (int dy = r.y0() - 1; dy <= r.y1() + 1; dy++) wallBlock(seed, w, x, k.y() + dy, z);
        }
        // 2. hollow them out (where rooms and corridors meet, this opens the doorways)
        for (Room r : ROOMS) for (int dx = r.x0(); dx <= r.x1(); dx++) for (int dz = r.z0(); dz <= r.z1(); dz++)
            for (int dy = r.y0(); dy <= r.y1(); dy++) w.set(k.x() + dx, k.y() + dy, k.z() + dz, AIR, 0);
        // 3. the rooms' fittings
        gateHall(seed, k, w);
        library(seed, k, w, chest, x0, z0);
        cellBlock(seed, k, w, chest, x0, z0);
        storeRooms(seed, k, w, chest, x0, z0);
        fountainHall(seed, k, w);
        corridorLights(k, w);
        return n[0];
    }

    /** Keep brick, with mossy patches and the odd cracked cobble; a few blocks have fallen in. */
    static void wallBlock(long seed, Writer w, int x, int y, int z) {
        long h = hash(seed, x, z, y * 31L + 7);
        int r = (int) (h & 31);
        if (r < 3) w.set(x, y, z, MOSSY, 0);
        else if (r < 5) w.set(x, y, z, COBBLE, 0);
        else w.set(x, y, z, STONE_HOST, S_KEEP_BRICK);
    }

    static void gateHall(long seed, Keep k, Writer w) {
        int y = k.y();
        // a raised dais of keep brick round the gate
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) if (Math.abs(dx) == 4 || Math.abs(dz) == 4) w.set(k.x() + dx, y, k.z() + dz, STONE_HOST, S_KEEP_BRICK);
        // the pit: obsidian floor one below the frames, two deep under the middle
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            w.set(k.x() + dx, y, k.z() + dz, STONE_HOST, MarshintineStates114.S_OBSIDIAN);
            w.set(k.x() + dx, y - 1, k.z() + dz, STONE_HOST, MarshintineStates114.S_OBSIDIAN);
        }
        // the ring: a frame now and then already holds an eye
        for (int[] p : RING) {
            boolean eye = (hash(seed, k.x() + p[0], k.z() + p[1], 0xE7EL) & 15) == 0;
            w.set(k.x() + p[0], k.gateY(), k.z() + p[1], STONE_HOST, eye ? S_GATE_FRAME_EYE : S_GATE_FRAME);
        }
        // four pillars, a lantern on each, iron grates high in the walls
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            for (int dy = 1; dy <= 8; dy++) w.set(k.x() + sx * 6, y + dy, k.z() + sz * 6, STONE_HOST, S_KEEP_BRICK);
            w.set(k.x() + sx * 5, y + 1, k.z() + sz * 6, LANTERN, 0);
        }
        for (int i = -6; i <= 6; i += 4) {
            w.set(k.x() + i, y + 6, k.z() - 9, IRON_GRATE, 0); w.set(k.x() + i, y + 6, k.z() + 9, IRON_GRATE, 0);
        }
    }

    static void library(long seed, Keep k, Writer w, java.util.function.BiConsumer<int[], String> chest, int x0, int z0) {
        int y = k.y(), cz = k.z() - 40;
        // rows of timber shelving with an aisle down the middle, a reading lamp, two chests at the back wall
        for (int dx = -6; dx <= 6; dx++) {
            if (Math.abs(dx) <= 1) continue;
            for (int dz : new int[]{-5, -2, 1, 4}) for (int dy = 1; dy <= 3; dy++) w.set(k.x() + dx, y + dy, cz + dz, PLANKS, 0);
        }
        w.set(k.x(), y + 1, cz, LANTERN, 0);
        chestAt(k.x() - 3, y + 1, cz - 6, "marshintine:old_keep_library", w, chest, x0, z0);
        chestAt(k.x() + 3, y + 1, cz - 6, "marshintine:old_keep_library", w, chest, x0, z0);
        for (int i = 0; i < 6; i++) { long h = hash(seed, k.x(), cz, i); w.set(k.x() - 6 + (int) (h % 13), y + 6, cz - 6 + (int) ((h >>> 8) % 13), COBWEB, 0); }
    }

    static void cellBlock(long seed, Keep k, Writer w, java.util.function.BiConsumer<int[], String> chest, int x0, int z0) {
        int y = k.y(), cz = k.z() + 40;
        // three cells each side behind iron grates, a guard's chest at the far end
        for (int side = -1; side <= 1; side += 2) {
            int wallX = k.x() + side * 2;
            for (int dz = -6; dz <= 6; dz++) for (int dy = 1; dy <= 5; dy++) {
                boolean door = (dz == -4 || dz == 0 || dz == 4) && dy <= 2;
                w.set(wallX, y + dy, cz + dz, door ? IRON_GRATE : STONE_HOST, door ? 0 : S_KEEP_BRICK);
            }
            for (int dz : new int[]{-2, 2}) for (int dx = 3; dx <= 6; dx++) for (int dy = 1; dy <= 5; dy++) w.set(k.x() + side * dx, y + dy, cz + dz, STONE_HOST, S_KEEP_BRICK);
        }
        w.set(k.x(), y + 1, cz - 5, LANTERN, 0);
        chestAt(k.x(), y + 1, cz + 6, "marshintine:old_keep_cells", w, chest, x0, z0);
        if ((hash(seed, k.x(), cz, 3) & 1) == 0) chestAt(k.x() + 5, y + 1, cz + 5, "marshintine:old_keep_cells", w, chest, x0, z0);
    }

    static void storeRooms(long seed, Keep k, Writer w, java.util.function.BiConsumer<int[], String> chest, int x0, int z0) {
        int y = k.y(), cx = k.x() + 40;
        // split by a wall with a doorway into two store rooms; crates of planks, chests in the corners
        for (int dz = -6; dz <= 6; dz++) for (int dy = 1; dy <= 5; dy++) if (!(Math.abs(dz) <= 1 && dy <= 3)) w.set(cx, y + dy, k.z() + dz, STONE_HOST, S_KEEP_BRICK);
        for (int[] p : new int[][]{{-5, -5}, {-5, 5}, {5, -5}, {5, 5}}) chestAt(cx + p[0], y + 1, k.z() + p[1], "marshintine:old_keep_store", w, chest, x0, z0);
        for (int i = 0; i < 5; i++) {
            long h = hash(seed, cx, k.z(), 40 + i);
            int dx = -5 + (int) (h % 11), dz = -4 + (int) ((h >>> 8) % 9);
            if (dx == 0) continue;
            w.set(cx + dx, y + 1, k.z() + dz, PLANKS, 0);
        }
        w.set(cx - 3, y + 1, k.z(), LANTERN, 0); w.set(cx + 3, y + 1, k.z(), LANTERN, 0);
    }

    static void fountainHall(long seed, Keep k, Writer w) {
        int y = k.y(), cx = k.x() - 40;
        // a round basin of slate with a spout pillar; the water still runs after all these years
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 3.3 && d > 2.3) w.set(cx + dx, y + 1, k.z() + dz, STONE_HOST, S_KEEP_BRICK);
            else if (d <= 2.3) w.set(cx + dx, y + 1, k.z() + dz, WATER, 0);
        }
        for (int dy = 1; dy <= 4; dy++) w.set(cx, y + dy, k.z(), STONE_HOST, S_KEEP_BRICK);
        w.set(cx, y + 5, k.z(), WATER, 0);
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) w.set(cx + sx * 5, y + 1, k.z() + sz * 5, LANTERN, 0);
    }

    static void corridorLights(Keep k, Writer w) {
        for (int d = 14; d <= 30; d += 8) {
            w.set(k.x() + 1, k.y() + 1, k.z() - d, LANTERN, 0); w.set(k.x() - 1, k.y() + 1, k.z() + d, LANTERN, 0);
            w.set(k.x() + d, k.y() + 1, k.z() + 1, LANTERN, 0); w.set(k.x() - d, k.y() + 1, k.z() - 1, LANTERN, 0);
        }
    }

    static void chestAt(int x, int y, int z, String table, Writer w, java.util.function.BiConsumer<int[], String> chest, int x0, int z0) {
        w.set(x, y, z, CHEST, 0);
        if (x >= x0 && x <= x0 + 15 && z >= z0 && z <= z0 + 15 && chest != null) chest.accept(new int[]{x, y, z}, table);
    }

    // ---- the Void Gate ----------------------------------------------------------------------------------------------
    public static boolean isFrame(int id, int meta) { return (id & 0xFF) == STONE_HOST && (meta == S_GATE_FRAME || meta == S_GATE_FRAME_EYE); }
    public static boolean isEyed(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == S_GATE_FRAME_EYE; }

    /** True when all twelve frames round the pit at (cx, y, cz) hold an eye. */
    public static boolean gateOpen(MarshintineMistyVeil.Blocks b, int cx, int y, int cz) {
        for (int[] p : RING) if (!isEyed(b.id(cx + p[0], y, cz + p[1]), b.meta(cx + p[0], y, cz + p[1]))) return false;
        return true;
    }

    /** The middle of a complete, open ring that the frame at (x, y, z) belongs to, or null. */
    public static int[] gateOf(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        for (int[] p : RING) {
            int cx = x - p[0], cz = z - p[1];
            if (gateOpen(b, cx, y, cz)) return new int[]{cx, y, cz};
        }
        return null;
    }

    /** Is (px, py, pz) standing in the pit of the gate whose frames stand at (cx, y, cz)? */
    public static boolean inGate(int cx, int y, int cz, double px, double py, double pz) {
        return Math.abs(px - (cx + 0.5)) < 1.5 && Math.abs(pz - (cz + 0.5)) < 1.5 && py > y - 1.2 && py < y + 1.5;
    }

    // ---- the Hollow -------------------------------------------------------------------------------------------------
    /** The Hollow's own gate home stands at the middle of the island. */
    public static final int[] HOLLOW_GATE = {0, HOLLOW_TOP + 1, 0};
    /** Where a traveller lands in the Hollow (south of the gate) and where the Warden rises (north of it). */
    public static final double[] HOLLOW_ARRIVAL = {0.5, HOLLOW_TOP + 1, 6.5}, WARDEN_SPAWN = {0.5, HOLLOW_TOP + 1, -9.5};

    /** Fills a chunk of the Hollow: void, the island in the middle and scattered islets. */
    public static void generateHollow(InfiniteChunkWorld.Chunk c, long seed) {
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = c.cx * 16 + lx, z = c.cz * 16 + lz;
            int[] col = column(seed, x, z);
            if (col == null) continue;
            for (int y = col[0]; y <= col[1]; y++) { c.set(lx, y, lz, (byte) STONE_HOST); c.setMeta(lx, y, lz, S_HOLLOWSTONE); }
            if (col[2] != 0) c.set(lx, col[1] + 1, lz, (byte) col[2]);
        }
        // pillars round the island, crystal lamps on top
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3;
            int px = (int) Math.round(Math.cos(a) * 20), pz = (int) Math.round(Math.sin(a) * 20);
            for (int y = HOLLOW_TOP + 1; y <= HOLLOW_TOP + 9; y++) local(c, px, y, pz, STONE_HOST, S_HOLLOWSTONE);
            local(c, px, HOLLOW_TOP + 10, pz, CRYSTAL_LAMP, 0);
        }
        // the gate home, already open
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) local(c, HOLLOW_GATE[0] + dx, HOLLOW_TOP, HOLLOW_GATE[2] + dz, STONE_HOST, MarshintineStates114.S_OBSIDIAN);
        for (int[] p : RING) local(c, HOLLOW_GATE[0] + p[0], HOLLOW_GATE[1], HOLLOW_GATE[2] + p[1], STONE_HOST, S_GATE_FRAME_EYE);
    }

    static void local(InfiniteChunkWorld.Chunk c, int x, int y, int z, int id, int meta) {
        int lx = x - c.cx * 16, lz = z - c.cz * 16;
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return;
        c.set(lx, y, lz, (byte) id);
        c.setMeta(lx, y, lz, meta);
    }

    /** The solid run of a Hollow column: {bottom, top, block on top (0 none)}, or null for open void. */
    public static int[] column(long seed, int x, int z) {
        double d = Math.hypot(x + 0.5, z + 0.5);
        if (d <= ISLAND_R) {
            long h = hash(seed, x, z, 0x401L);
            int top = HOLLOW_TOP - ((h & 15) == 0 && d > 10 ? 1 : 0);   // a few dips, none near the gate or the landing
            int depth = (int) ((1 - d / ISLAND_R) * 22) + 3 + (int) ((h >>> 8) & 3);
            int deco = d > 6 && d < ISLAND_R - 2 && ((h >>> 12) & 511) == 0 ? CRYSTAL_LAMP : 0;
            return new int[]{top - depth, top, deco};
        }
        if (d > ISLET_REACH) return null;
        int gx = Math.floorDiv(x, ISLET_CELL), gz = Math.floorDiv(z, ISLET_CELL);
        long h = hash(seed, gx, gz, 0x15E7L);
        if ((h & 1) == 0) return null;
        int r = 4 + (int) ((h >>> 1) % 7);
        int ix = gx * ISLET_CELL + r + 1 + (int) ((h >>> 8) % (ISLET_CELL - 2 * r - 2)), iz = gz * ISLET_CELL + r + 1 + (int) ((h >>> 20) % (ISLET_CELL - 2 * r - 2));
        if (Math.hypot(ix, iz) < ISLAND_R + 16) return null;
        int iy = 40 + (int) ((h >>> 32) % 50);
        double e = Math.hypot(x - ix, z - iz);
        if (e > r) return null;
        int depth = (int) ((1 - e / r) * r * 0.9) + 1;
        return new int[]{iy - depth, iy, ((h >>> 44) & 3) == 0 && e < 0.8 ? CRYSTAL_LAMP : 0};
    }

    // ---- recipes ----------------------------------------------------------------------------------------------------
    /** Void Eye (shapeless), Wayfinder, Keep Brick and the Hollow Blade. */
    public static int[] recipe(int[] p, int h, int w) {
        int n = 0, mote = 0, dust = 0, ame = 0;
        for (int v : p) if (v != 0) { n++; if (v == MarshintineStratosphere.WISP_MOTE) mote++; else if (v == 237) dust++; else if (v == 86) ame++; }
        if (n == 3 && mote == 1 && dust == 1 && ame == 1) return new int[]{VOID_EYE, 1};
        if (h == 3 && w == 3 && p[4] == VOID_EYE && p[1] == 85 && p[3] == 85 && p[5] == 85 && p[7] == 85 && p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0) return new int[]{WAYFINDER, 1};
        if (h == 2 && w == 2 && p[0] == COBBLE && p[3] == COBBLE && p[1] == MOSSY && p[2] == MOSSY) return new int[]{KEEP_BRICK, 4};
        if (h == 3 && w == 3 && p[0] == 0 && p[2] == 0 && p[3] == 0 && p[5] == 0 && p[7] == 12 && p[1] == HOLLOW_SHARD && p[4] == HOLLOW_SHARD && p[6] == HOLLOW_SHARD && p[8] == HOLLOW_SHARD) return new int[]{HOLLOW_BLADE, 1};
        return null;
    }

    // ---- art --------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return (int) ((((x * 73 + y * 151 + salt * 977) * 2654435761L) >>> 27) & 31); }
    static int shade(int argb, float f) {
        int r = Math.min(255, (int) (((argb >> 16) & 255) * f)), g = Math.min(255, (int) (((argb >> 8) & 255) * f)), b = Math.min(255, (int) ((argb & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) {
            int[] t = MarshintineAtlasExt.tile(i);
            MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i));
        }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i), c;
            switch (i) {
                case T_KEEP_BRICK -> {   // big grey-brown blocks, two courses to a tile, dark mortar
                    int row = y / 8, off = (row & 1) * 4;
                    boolean mortar = y % 8 == 7 || (x + off) % 8 == 7;
                    c = mortar ? 0xFF3E3A36 : shade(0xFF7E776E, 0.86f + g / 160f);
                    if (!mortar && grain(x, y, 99) > 29) c = 0xFF5E5850;   // pits
                }
                case T_GATE_SIDE -> {   // dark green-black stone with a pale carved band
                    c = shade(0xFF233028, 0.85f + g / 130f);
                    if (y == 3 || y == 4) c = 0xFF7E9A86;
                    if (y > 4 && y < 15 && (x == 3 || x == 12) && y % 3 != 0) c = 0xFF56705E;
                }
                case T_GATE_TOP, T_GATE_TOP_EYE -> {   // a rim round a socket; the eye glows violet when set
                    c = shade(0xFF2A382E, 0.85f + g / 130f);
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    if (d > 6.8) c = 0xFF7E9A86;
                    else if (d < 3.6) c = i == T_GATE_TOP_EYE ? (d < 1.6 ? 0xFFF2E8FF : d < 2.6 ? 0xFFB088F0 : 0xFF5A2E9A) : 0xFF0E1410;
                }
                case T_HOLLOW -> {   // near-black violet stone with faint specks of light
                    c = g < 4 ? 0xFF2C2238 : g < 22 ? 0xFF1A1422 : 0xFF221A2C;
                    if (grain(x, y, 71) == 31) c = 0xFF9C88C8;
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Item icons of 390..396. */
    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case KEEP_BRICK -> MarshintineAtlasExt.cube(t, terrain16(T_KEEP_BRICK), terrain16(T_KEEP_BRICK));
            case VOID_GATE_FRAME -> MarshintineAtlasExt.cube(t, terrain16(T_GATE_TOP), terrain16(T_GATE_SIDE));
            case HOLLOWSTONE -> MarshintineAtlasExt.cube(t, terrain16(T_HOLLOW), terrain16(T_HOLLOW));
            case VOID_EYE -> {   // a violet eye with a pale iris in a dark ring
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, (y - 7.5) * 1.25);
                    int c = 0;
                    if (d < 6.5) c = d > 5.4 ? 0xFF1E1028 : d > 3.2 ? 0xFF6A3AB0 : d > 1.6 ? 0xFFD8C8FF : 0xFF120818;
                    if (x == 5 && y == 5) c = 0xFFFFFFFF;
                    t[y * 16 + x] = c;
                }
            }
            case WAYFINDER -> {   // a cobalt-rimmed dial with a violet needle
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    double d = Math.hypot(x - 7.5, y - 7.5);
                    int c = 0;
                    if (d < 7) c = d > 5.6 ? 0xFF3A5A9A : 0xFFE8E0C8;
                    t[y * 16 + x] = c;
                }
                for (int k = 0; k < 5; k++) { t[(3 + k) * 16 + 7 + (k > 2 ? 0 : 1)] = 0xFF7A3AD0; t[(8 + k) * 16 + 7] = 0xFF3A3A3A; }
                t[7 * 16 + 7] = 0xFF1A1A1A; t[7 * 16 + 8] = 0xFF1A1A1A;
            }
            case HOLLOW_SHARD -> {   // a splinter of dark glass with a violet core
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int u = x + y - 15, v = x - y;
                    if (Math.abs(u) <= 2 + (v > 0 ? 0 : 1) && Math.abs(v) <= 9) t[y * 16 + x] = Math.abs(u) <= 0 ? 0xFFB088F0 : 0xFF2C2238;
                }
            }
            case HOLLOW_BLADE -> {   // a broad dark blade on a bound grip
                for (int k = 0; k < 16; k++) for (int s = -1; s <= 1; s++) {
                    int x = k + s, y = 15 - k;
                    if (x < 0 || x > 15) continue;
                    if (k < 4) t[y * 16 + Math.max(0, Math.min(15, k))] = 0xFF6A4A2A;
                    else if (k == 4) for (int q = -2; q <= 2; q++) { int xx = k + q, yy = 15 - k + q; if (xx >= 0 && xx < 16 && yy >= 0 && yy < 16) t[yy * 16 + xx] = 0xFF7E9A86; }
                    else t[y * 16 + x] = s == 0 ? 0xFFB088F0 : 0xFF2C2238;
                }
            }
            default -> { return null; }
        }
        return t;
    }
}
