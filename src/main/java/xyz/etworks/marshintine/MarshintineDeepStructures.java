package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import static xyz.etworks.marshintine.InfiniteChunkWorld.Chunk;

/**
 * Alpha v0.1.7 underground structures, all original layouts:
 * <ul>
 *   <li><b>Slate Room Dungeons</b> (Y -85..30): a 5x4x5 to 7x4x7 slate room around a Monster Cage, with 1-2 chests.</li>
 *   <li><b>Roguelike Dungeon Complexes</b>: one per 24x24-chunk grid cell; a surface entrance tower with a spiral stair
 *       down through five floors (Y about 35, 10, -20, -55, -85). Each floor is a 5x5 grid of rooms joined by doorways;
 *       rooms are modules defined in data/marshintine_structures.rbis ({@code marshintine:complex_room_*}).</li>
 *   <li><b>Branching mineshafts</b> (Y -50..35): 3x3 timbered corridors with plank lintels every 4 blocks, crossings,
 *       stairs, plank bridges over caves, cobwebs, rails and chest minecarts, plus a Cobweb Spider Gallery and an
 *       Abandoned Ore Heading.</li>
 *   <li><b>Slate stalactites and stalagmites</b> in caves below Y 30.</li>
 * </ul>
 * Every structure is planned in world coordinates from the seed alone, so each chunk paints just its own part and
 * neighbouring chunks agree without seeing each other.
 */
public final class MarshintineDeepStructures {
    private MarshintineDeepStructures() {}

    static final byte AIR = 0, STONE = 3, COBBLE = (byte) 171, MOSSY = (byte) 172, BRICKS = (byte) 195, PLANKS = 10, FENCE = 67,
            LANTERN = 82, CHEST = 14, WATER = 6, MAGMA = 39, MOSS = 94, LICHEN = 95, CRYSTAL_LAMP = 49, BEDROCK = (byte) 170;
    static final int CAGE = MarshintineNewBlocks.MONSTER_CAGE, RAIL = MarshintineNewBlocks.RAIL, WEB = MarshintineNewBlocks.COBWEB,
            SPEL = MarshintineNewBlocks.SPELEOTHEM;

    /** Chest minecarts placed by mineshafts; the game turns them into carts when their chunk is near: {x, y, z}. */
    public static final ConcurrentLinkedQueue<int[]> PENDING_CARTS = new ConcurrentLinkedQueue<>();
    public static final String CART_LOOT = "marshintine:mineshaft_cart_chest";

    /** Clips writes to one chunk. */
    static final class Painter {
        final Chunk c; final int x0, z0;
        Painter(Chunk c) { this.c = c; this.x0 = c.cx * 16; this.z0 = c.cz * 16; }
        /** v0.1.151: the world's generation version (0 when the caller did not say). */
        int gen;
        boolean in(int x, int y, int z) { return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && y > InfiniteChunkWorld.MIN_Y && y < InfiniteChunkWorld.MAX_Y; }
        byte get(int x, int y, int z) { return in(x, y, z) ? c.get(x - x0, y, z - z0) : AIR; }
        /** Never under the sea: cells of water, and cells right under water, are left alone. */
        boolean free(int x, int y, int z) {
            byte b = c.get(x - x0, y, z - z0);
            return b != BEDROCK && b != WATER && (y + 1 >= InfiniteChunkWorld.MAX_Y || c.get(x - x0, y + 1, z - z0) != WATER);
        }
        void set(int x, int y, int z, int id) { if (in(x, y, z) && free(x, y, z)) c.set(x - x0, y, z - z0, (byte) id); }
        void set(int x, int y, int z, int id, int meta) { if (in(x, y, z) && free(x, y, z)) { c.set(x - x0, y, z - z0, (byte) id); c.setMeta(x - x0, y, z - z0, meta); } }
        boolean overlaps(int ax, int az, int bx, int bz) { return bx >= x0 && ax < x0 + 16 && bz >= z0 && az < z0 + 16; }
        void chest(int x, int y, int z, String loot) {
            if (!in(x, y, z)) return;
            set(x, y, z, CHEST);
            MarshintineLootEngine.registerLootChest(x, y, z, MarshintineLootEngine.has(loot) ? loot : "marshintine:dungeon_chest");
        }
    }

    static long mix(long z) { z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL; z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L; return z ^ (z >>> 33); }

    /** Runs every v0.1.7 generator for a chunk (called from the terrain generator after caves and ores). */
    public static void generate(Chunk c, long seed, int roof, boolean shafts, boolean dungeons) { generate(c, seed, roof, shafts, dungeons, 0); }

    /** v0.1.151: as above, knowing the generation version (171 and up: the mineshafts' old torches). */
    public static void generate(Chunk c, long seed, int roof, boolean shafts, boolean dungeons, int genVersion) {
        Painter p = new Painter(c);
        p.gen = genVersion;
        if (dungeons) slateRoom(p, seed, roof);
        if (shafts) mineshafts(p, seed);
        complex(p, seed);
        speleothems(p, seed);
    }

    // ------------------------------------------------------------------------------------------
    // Slate Room Dungeons
    // ------------------------------------------------------------------------------------------

    static final String[] ROOM_MOBS = {"drovi", "skeleton_swordsman", "bog_slime"};

    static void slateRoom(Painter p, long seed, int roof) {
        if (!MarshintineStructureRules.enabled("marshintine:slate_room_dungeon", true)) return;
        int rarity = Math.max(1, MarshintineStructureRules.intVal("marshintine:slate_room_dungeon", "rarity", 6));
        Random r = new Random(mix(seed ^ 0x534C4154L ^ (p.c.cx * 0x9E3779B1L) ^ (p.c.cz * 0x85EBCA77L)));
        if (r.nextInt(rarity) != 0) return;
        int ix = 5 + 2 * r.nextInt(2), iz = 5 + 2 * r.nextInt(2);          // interior 5 or 7
        int y = -85 + r.nextInt(116);
        if (y + 5 > Math.min(roof, 30)) return;
        int cx = p.x0 + 8, cz = p.z0 + 8, hx = ix / 2, hz = iz / 2;
        for (int dx = -hx - 1; dx <= hx + 1; dx++) for (int dz = -hz - 1; dz <= hz + 1; dz++) for (int dy = -1; dy <= 4; dy++) {
            int x = cx + dx, yy = y + dy, z = cz + dz;
            boolean wall = Math.abs(dx) == hx + 1 || Math.abs(dz) == hz + 1 || dy == -1 || dy == 4;
            if (wall) { if (dy == -1 || p.get(x, yy, z) != AIR || r.nextInt(5) != 0) p.set(x, yy, z, dy == -1 ? (r.nextInt(3) == 0 ? MOSSY : COBBLE) : r.nextInt(6) == 0 ? MOSSY : STONE); }
            else p.set(x, yy, z, AIR);
        }
        String mob = MarshintineStructureRules.str("marshintine:slate_room_dungeon", "mob_" + r.nextInt(3), ROOM_MOBS[r.nextInt(ROOM_MOBS.length)]);
        p.set(cx, y, cz, CAGE, Math.max(0, MarshintineMobTuning.kindOf(mob)) & 31);
        String loot = MarshintineStructureRules.str("marshintine:slate_room_dungeon", "loot_table", "marshintine:slate_dungeon_chest");
        int chests = 1 + r.nextInt(2);
        for (int k = 0; k < chests; k++) p.chest(k == 0 ? cx - hx : cx + hx, y, k == 0 ? cz : cz + (r.nextBoolean() ? hz : -hz), loot);
    }

    // ------------------------------------------------------------------------------------------
    // Roguelike Dungeon Complexes
    // ------------------------------------------------------------------------------------------

    static final int GRID = 24, ROOM = 9, ROOMS = 5;
    static final int[] DEF_FLOORS = {35, 10, -20, -55, -85};
    static final String[] DEF_THEMES = {"mossy_cellar", "slate_crypts", "flooded_cisterns", "spider_warrens", "ember_vaults"};
    static final String[] DEF_MOBS = {"drovi", "skeleton_swordsman", "bog_slime", "crag_spider", "pale_miner"};

    /** A planned complex: centre, surface height and each floor's room plan. */
    public static final class Complex {
        public final int x, z, surface; public final int[] floors; public final String[] themes, mobs;
        public final Room[][][] rooms;   // [floor][gx][gz]
        Complex(int x, int z, int surface, int[] floors, String[] themes, String[] mobs) {
            this.x = x; this.z = z; this.surface = surface; this.floors = floors; this.themes = themes; this.mobs = mobs;
            rooms = new Room[floors.length][ROOMS][ROOMS];
        }
        public int minX() { return x - ROOMS * ROOM / 2 - 1; }
        public int minZ() { return z - ROOMS * ROOM / 2 - 1; }
    }

    /** One room of a floor: its module and which walls have doorways (N, E, S, W). */
    public static final class Room {
        public Module module; public final boolean[] door = new boolean[4]; public boolean stairs;
    }

    /** A room module from the data (or the built-in fallbacks). */
    public static final class Module {
        public final String name; public final Set<Integer> floors = new HashSet<>(); public int weight = 1, chests, lanterns, cobwebs;
        public boolean pillars, water, cage, ores; public String loot = "marshintine:dungeon_chest";
        Module(String name) { this.name = name; }
    }

    private static final Map<Long, Optional<Complex>> PLANS = new ConcurrentHashMap<>();
    private static volatile List<Module> modules;

    /** Clears cached plans and modules (called on /reload and when a realm opens). */
    public static void reset() { PLANS.clear(); modules = null; }

    static List<Module> modules() {
        List<Module> m = modules;
        if (m != null) return m;
        m = new ArrayList<>();
        for (String id : new TreeSet<>(MarshintineStructureRules.ids())) {
            if (!id.startsWith("marshintine:complex_room_") || !MarshintineStructureRules.enabled(id, true)) continue;
            Module md = new Module(id.substring("marshintine:complex_room_".length()));
            Map<String, Object> r = MarshintineStructureRules.get(id);
            if (r.get("floors") instanceof List<?> l) for (Object o : l) md.floors.add((int) num(o));
            md.weight = Math.max(1, MarshintineStructureRules.intVal(id, "weight", 1));
            md.chests = MarshintineStructureRules.intVal(id, "chests", 0);
            md.lanterns = MarshintineStructureRules.intVal(id, "lanterns", 0);
            md.cobwebs = MarshintineStructureRules.intVal(id, "cobwebs", 0);
            md.pillars = bool(r.get("pillars")); md.water = bool(r.get("water")); md.cage = bool(r.get("cage")); md.ores = bool(r.get("ores"));
            md.loot = MarshintineStructureRules.str(id, "loot_table", md.loot);
            m.add(md);
        }
        if (m.isEmpty()) {   // built-in fallbacks when the data folder has none
            Module a = new Module("hall"); a.weight = 3; a.pillars = true; for (int i = 1; i <= 5; i++) a.floors.add(i); m.add(a);
            Module b = new Module("cage_room"); b.weight = 2; b.cage = true; b.chests = 1; for (int i = 1; i <= 5; i++) b.floors.add(i); m.add(b);
            Module d = new Module("store"); d.weight = 1; d.chests = 2; d.lanterns = 1; for (int i = 1; i <= 5; i++) d.floors.add(i); m.add(d);
        }
        modules = m;
        return m;
    }

    static double num(Object o) { return o instanceof Number n ? n.doubleValue() : o == null ? 0 : Double.parseDouble(String.valueOf(o)); }
    static boolean bool(Object o) { return o instanceof Boolean b ? b : o != null && "true".equals(String.valueOf(o)); }

    /** The complex of the grid cell containing chunk (cx, cz), if that cell has one. */
    public static Complex complexFor(long seed, int chunkX, int chunkZ) {
        int gx = Math.floorDiv(chunkX, GRID), gz = Math.floorDiv(chunkZ, GRID);
        long k = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL) ^ (seed * 31);
        return PLANS.computeIfAbsent(k, kk -> Optional.ofNullable(plan(seed, gx, gz))).orElse(null);
    }

    static Complex plan(long seed, int gx, int gz) {
        String id = "marshintine:roguelike_complex";
        if (!MarshintineStructureRules.enabled(id, true)) return null;
        Random r = new Random(mix(seed ^ 0x524F4755L ^ (gx * 0x632BE59BD9B4E019L) ^ (gz * 0x9E3779B97F4A7C15L)));
        int x = (gx * GRID + 6 + r.nextInt(GRID - 12)) * 16 + 8, z = (gz * GRID + 6 + r.nextInt(GRID - 12)) * 16 + 8;
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active != null ? MarshintineTerrainGen.active : MarshintineWorldgenSettings.defaults();
        MarshintineTerrainGen.ColumnInfo ci = MarshintineTerrainGen.column(seed, x, z, s, null);
        if (ci.ocean || ci.surface < 48) return null;
        int[] floors = DEF_FLOORS.clone(); String[] themes = DEF_THEMES.clone(), mobs = DEF_MOBS.clone();
        Map<String, Object> rule = MarshintineStructureRules.get(id);
        if (rule != null) {
            if (rule.get("floors") instanceof List<?> l && l.size() == 5) for (int i = 0; i < 5; i++) floors[i] = (int) num(l.get(i));
            if (rule.get("themes") instanceof List<?> l && l.size() == 5) for (int i = 0; i < 5; i++) themes[i] = String.valueOf(l.get(i));
            if (rule.get("mobs") instanceof List<?> l && l.size() == 5) for (int i = 0; i < 5; i++) mobs[i] = String.valueOf(l.get(i));
        }
        Complex cx = new Complex(x, z, ci.surface, floors, themes, mobs);
        List<Module> mods = modules();
        for (int f = 0; f < floors.length; f++) {
            Room[][] g = cx.rooms[f];
            for (int i = 0; i < ROOMS; i++) for (int j = 0; j < ROOMS; j++) {
                g[i][j] = new Room();
                g[i][j].module = pick(mods, f + 1, r);
            }
            g[2][2].stairs = true;
            // random spanning tree from the stair room, then a few extra doors for loops
            boolean[][] seen = new boolean[ROOMS][ROOMS];
            ArrayDeque<int[]> st = new ArrayDeque<>(); st.push(new int[]{2, 2}); seen[2][2] = true;
            int[][] d4 = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
            while (!st.isEmpty()) {
                int[] cur = st.peek();
                List<Integer> opts = new ArrayList<>();
                for (int d = 0; d < 4; d++) { int ni = cur[0] + d4[d][0], nj = cur[1] + d4[d][1]; if (ni >= 0 && nj >= 0 && ni < ROOMS && nj < ROOMS && !seen[ni][nj]) opts.add(d); }
                if (opts.isEmpty()) { st.pop(); continue; }
                int d = opts.get(r.nextInt(opts.size()));
                int ni = cur[0] + d4[d][0], nj = cur[1] + d4[d][1];
                g[cur[0]][cur[1]].door[d] = true; g[ni][nj].door[(d + 2) & 3] = true; seen[ni][nj] = true;
                st.push(new int[]{ni, nj});
            }
            for (int e = 0; e < 4; e++) {
                int i = r.nextInt(ROOMS - 1), j = r.nextInt(ROOMS);
                if (r.nextBoolean()) { g[i][j].door[1] = true; g[i + 1][j].door[3] = true; } else { g[j][i].door[2] = true; g[j][i + 1].door[0] = true; }
            }
            g[2][2].module = null;   // the stair room is always the same
        }
        return cx;
    }

    static Module pick(List<Module> mods, int floor, Random r) {
        int total = 0;
        for (Module m : mods) if (m.floors.isEmpty() || m.floors.contains(floor)) total += m.weight;
        if (total == 0) return mods.get(0);
        int k = r.nextInt(total);
        for (Module m : mods) if (m.floors.isEmpty() || m.floors.contains(floor)) { k -= m.weight; if (k < 0) return m; }
        return mods.get(0);
    }

    static void complex(Painter p, long seed) {
        Complex cx = complexFor(seed, p.c.cx, p.c.cz);
        if (cx == null) return;
        int span = ROOMS * ROOM + 2;
        if (!p.overlaps(cx.minX(), cx.minZ(), cx.minX() + span, cx.minZ() + span)) return;
        Random r = new Random(mix(seed ^ cx.x * 7919L ^ cx.z * 104729L ^ p.c.cx * 31L ^ p.c.cz));
        for (int f = 0; f < cx.floors.length; f++) {
            if (cx.floors[f] + 6 > cx.surface - 4) continue;   // never break through the ground
            paintFloor(p, cx, f, r);
        }
        paintTower(p, cx, r);
    }

    static byte wallOf(String theme, Random r) {
        return switch (theme) {
            case "mossy_cellar" -> r.nextInt(3) == 0 ? MOSSY : COBBLE;
            case "slate_crypts" -> r.nextInt(4) == 0 ? COBBLE : STONE;
            case "flooded_cisterns" -> r.nextInt(5) == 0 ? MOSSY : BRICKS;
            case "spider_warrens" -> r.nextInt(3) == 0 ? MOSS : STONE;
            case "ember_vaults" -> r.nextInt(7) == 0 ? MAGMA : BRICKS;
            default -> COBBLE;
        };
    }

    static void paintFloor(Painter p, Complex cx, int f, Random r) {
        int y = cx.floors[f], h = 5;
        String theme = cx.themes[f];
        int kind = Math.max(0, MarshintineMobTuning.kindOf(cx.mobs[f]));
        for (int gi = 0; gi < ROOMS; gi++) for (int gj = 0; gj < ROOMS; gj++) {
            int rx = cx.minX() + gi * ROOM, rz = cx.minZ() + gj * ROOM;   // room shell from rx..rx+ROOM (walls shared)
            if (!p.overlaps(rx, rz, rx + ROOM + 1, rz + ROOM + 1)) continue;
            Room room = cx.rooms[f][gi][gj];
            for (int x = rx; x <= rx + ROOM; x++) for (int z = rz; z <= rz + ROOM; z++) for (int yy = y - 1; yy <= y + h; yy++) {
                boolean wall = x == rx || x == rx + ROOM || z == rz || z == rz + ROOM || yy == y - 1 || yy == y + h;
                if (wall) p.set(x, yy, z, wallOf(theme, r)); else p.set(x, yy, z, AIR);
            }
            int mx = rx + ROOM / 2, mz = rz + ROOM / 2;
            // doorways 3 wide, 3 high
            for (int d = 0; d < 4; d++) {
                if (!room.door[d]) continue;
                for (int o = -1; o <= 1; o++) for (int yy = y; yy < y + 3; yy++) {
                    int x = d == 1 ? rx + ROOM : d == 3 ? rx : mx + o, z = d == 0 ? rz : d == 2 ? rz + ROOM : mz + o;
                    p.set(x, yy, z, AIR);
                }
            }
            if (room.stairs) { p.set(mx + 3, y + 3, mz + 3, LANTERN); p.set(mx - 3, y + 3, mz - 3, LANTERN); continue; }
            Module m = room.module;
            if (m == null) continue;
            if (m.pillars) for (int[] o : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int yy = y; yy < y + h; yy++) p.set(mx + o[0], yy, mz + o[1], wallOf(theme, r));
            if (m.water || theme.equals("flooded_cisterns") && r.nextInt(3) == 0)
                for (int x = rx + 2; x <= rx + ROOM - 2; x++) for (int z = rz + 2; z <= rz + ROOM - 2; z++) p.set(x, y - 1, z, WATER);
            int webs = m.cobwebs + (theme.equals("spider_warrens") ? 6 : 0);
            for (int k = 0; k < webs; k++) {
                int x = rx + 1 + r.nextInt(ROOM - 1), z = rz + 1 + r.nextInt(ROOM - 1), yy = y + (r.nextBoolean() ? h - 1 : r.nextInt(h));
                if (p.get(x, yy, z) == AIR) p.set(x, yy, z, WEB);
            }
            if (m.ores) for (int k = 0; k < 6; k++) {
                int side = r.nextInt(4), o = 1 + r.nextInt(ROOM - 1), yy = y + r.nextInt(3);
                int x = side == 1 ? rx + ROOM : side == 3 ? rx : rx + o, z = side == 0 ? rz : side == 2 ? rz + ROOM : rz + o;
                p.set(x, yy, z, new int[]{83, 84, 48, MarshintineNewBlocks.MARSHDUST_ORE}[r.nextInt(4)]);
            }
            for (int k = 0; k < m.lanterns; k++) p.set(rx + 1 + r.nextInt(ROOM - 1), y + h - 1, rz + 1 + r.nextInt(ROOM - 1), theme.equals("ember_vaults") ? CRYSTAL_LAMP : LANTERN);
            if (m.cage) p.set(mx, y, mz, CAGE, kind & 31);
            String loot = m.loot.isEmpty() ? "marshintine:complex_floor_" + (f + 1) : m.loot;
            if (!MarshintineLootEngine.has(loot)) loot = "marshintine:complex_floor_" + (f + 1);
            for (int k = 0; k < m.chests; k++) {
                int x = k % 2 == 0 ? rx + 1 : rx + ROOM - 1, z = k < 2 ? mz : mz + 2;
                if (p.get(x, y, z) == AIR) p.chest(x, y, z, loot);
            }
        }
    }

    /** The entrance tower over the stair room and the spiral stair that runs down through every floor. */
    static void paintTower(Painter p, Complex cx, Random r) {
        int top = cx.surface + 9, bottom = cx.floors[cx.floors.length - 1];
        int x0 = cx.x - 3, z0 = cx.z - 3;
        if (!p.overlaps(x0, z0, x0 + 7, z0 + 7)) return;
        // spiral: a central pillar and steps going round the 8 cells of the ring, one block down per step
        int[][] ring = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
        for (int y = top - 1; y >= bottom; y--) {
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                int x = cx.x + dx, z = cx.z + dz;
                boolean shell = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (shell) {
                    boolean atFloor = false;
                    for (int fy : cx.floors) if (y >= fy && y < fy + 3) atFloor = true;
                    boolean doorway = atFloor && (dx == 0 || dz == 0);
                    if (y > cx.surface + 1 || !atFloor || !doorway) p.set(x, y, z, y > cx.surface ? (r.nextInt(5) == 0 ? MOSSY : BRICKS) : STONE);
                    if (doorway) p.set(x, y, z, AIR);
                } else if (dx == 0 && dz == 0) p.set(x, y, z, STONE);
                else p.set(x, y, z, AIR);
            }
            int[] st = ring[Math.floorMod(top - y, 8)];
            p.set(cx.x + st[0], y, cx.z + st[1], y > cx.surface ? BRICKS : COBBLE);
        }
        // tower crown, door and lanterns
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.abs(dx) == 3 || Math.abs(dz) == 3) { if ((dx + dz & 1) == 0) p.set(cx.x + dx, top, cx.z + dz, BRICKS); }
            else p.set(cx.x + dx, top - 1, cx.z + dz, Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && !(dx == 0 && dz == 0) ? AIR : BRICKS);
        }
        for (int y = cx.surface + 1; y <= cx.surface + 2; y++) p.set(cx.x, y, cx.z - 2, AIR);   // north door
        p.set(cx.x - 1, cx.surface + 3, cx.z - 3, LANTERN); p.set(cx.x + 1, cx.surface + 3, cx.z - 3, LANTERN);
        for (int fy : cx.floors) if (fy + 6 <= cx.surface - 4) p.set(cx.x, fy + 3, cx.z, LANTERN);
    }

    // ------------------------------------------------------------------------------------------
    // Branching mineshafts
    // ------------------------------------------------------------------------------------------

    static final int SHAFT_REGION = 8;   // chunks per side of a mineshaft region

    /** A straight corridor, crossing or room of a mineshaft. */
    public static final class Piece {
        public final int type; public final int x0, y0, z0, x1, y1, z1; public final int dir;   // type 0 corridor, 1 crossing, 2 spider gallery, 3 ore heading, 4 stairs
        Piece(int type, int x0, int y0, int z0, int x1, int y1, int z1, int dir) { this.type = type; this.x0 = Math.min(x0, x1); this.y0 = Math.min(y0, y1); this.z0 = Math.min(z0, z1); this.x1 = Math.max(x0, x1); this.y1 = Math.max(y0, y1); this.z1 = Math.max(z0, z1); this.dir = dir; }
    }

    private static final Map<Long, List<Piece>> SHAFTS = new ConcurrentHashMap<>();

    public static List<Piece> shaftPlan(long seed, int rx, int rz) {
        long k = ((long) rx << 32) ^ (rz & 0xFFFFFFFFL) ^ (seed * 0x2545F491L);
        return SHAFTS.computeIfAbsent(k, kk -> planShaft(seed, rx, rz));
    }

    static List<Piece> planShaft(long seed, int rx, int rz) {
        List<Piece> out = new ArrayList<>();
        if (!MarshintineStructureRules.enabled("marshintine:mineshaft", true)) return out;
        Random r = new Random(mix(seed ^ 0x4D494E45L ^ (rx * 0x7FEB352DL) ^ (rz * 0x846CA68BL)));
        double chance = MarshintineStructureRules.dbl("marshintine:mineshaft", "chance", 0.55);
        if (r.nextDouble() >= chance) return out;
        int sx = rx * SHAFT_REGION * 16 + 32 + r.nextInt(64), sz = rz * SHAFT_REGION * 16 + 32 + r.nextInt(64), sy = -50 + r.nextInt(80);
        out.add(new Piece(1, sx - 2, sy, sz - 2, sx + 2, sy + 3, sz + 2, -1));
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int d = 0; d < 4; d++) open.add(new int[]{sx + MarshintineRails.DIR[d][0] * 3, sy, sz + MarshintineRails.DIR[d][1] * 3, d, 0});
        boolean gallery = false, heading = false;
        int[] bounds = {sx - 60, sz - 60, sx + 60, sz + 60};
        while (!open.isEmpty() && out.size() < 46) {
            int[] o = open.poll();
            int x = o[0], y = o[1], z = o[2], d = o[3], depth = o[4];
            if (depth > 7) continue;
            int len = 7 + r.nextInt(16);
            int dx = MarshintineRails.DIR[d][0], dz = MarshintineRails.DIR[d][1];
            int ex = x + dx * len, ez = z + dz * len;
            if (ex < bounds[0] || ez < bounds[1] || ex > bounds[2] || ez > bounds[3]) len = Math.max(4, len / 3);
            ex = x + dx * len; ez = z + dz * len;
            int px = dz != 0 ? 1 : 0, pz = dx != 0 ? 1 : 0;   // perpendicular half-width
            boolean stairs = r.nextInt(6) == 0 && y > -48 && y < 33;
            int ey = stairs ? y + (r.nextBoolean() ? -Math.min(len - 1, 5) : Math.min(len - 1, 5)) : y;
            ey = Math.max(-50, Math.min(35, ey));
            Piece cor = new Piece(stairs ? 4 : 0, x - px, Math.min(y, ey), z - pz, ex + px, Math.max(y, ey) + 2, ez + pz, d);
            if (overlapsAny(out, cor, 1)) continue;
            out.add(cor);
            int roll = r.nextInt(10);
            int nx = ex + dx, nz = ez + dz;
            if (!gallery && depth >= 2 && roll == 0) {
                gallery = true;
                out.add(new Piece(2, nx - 3 + dx * 3, ey, nz - 3 + dz * 3, nx + 3 + dx * 3, ey + 4, nz + 3 + dz * 3, d));
            } else if (!heading && depth >= 2 && roll == 1) {
                heading = true;
                out.add(new Piece(3, nx - 3 + dx * 3, ey, nz - 3 + dz * 3, nx + 3 + dx * 3, ey + 4, nz + 3 + dz * 3, d));
            } else if (roll < 6) {   // crossing with branches
                Piece cr = new Piece(1, nx + dx * 2 - 2, ey, nz + dz * 2 - 2, nx + dx * 2 + 2, ey + 3, nz + dz * 2 + 2, -1);
                if (overlapsAny(out, cr, 0)) continue;
                out.add(cr);
                int ccx = nx + dx * 2, ccz = nz + dz * 2;
                for (int nd = 0; nd < 4; nd++) {
                    if (nd == ((d + 2) & 3)) continue;
                    if (r.nextInt(3) == 0) continue;
                    open.add(new int[]{ccx + MarshintineRails.DIR[nd][0] * 3, ey, ccz + MarshintineRails.DIR[nd][1] * 3, nd, depth + 1});
                }
            } else open.add(new int[]{nx, ey, nz, (d + (r.nextBoolean() ? 1 : 3)) & 3, depth + 1});
        }
        return out;
    }

    static boolean overlapsAny(List<Piece> ps, Piece q, int pad) {
        for (int i = 0; i < ps.size() - (pad > 0 ? 1 : 0); i++) {
            Piece p = ps.get(i);
            if (q.x0 <= p.x1 - pad && q.x1 >= p.x0 + pad && q.z0 <= p.z1 - pad && q.z1 >= p.z0 + pad && q.y0 <= p.y1 && q.y1 >= p.y0) return true;
        }
        return false;
    }

    static void mineshafts(Painter p, long seed) {
        int rx = Math.floorDiv(p.c.cx, SHAFT_REGION), rz = Math.floorDiv(p.c.cz, SHAFT_REGION);
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            List<Piece> plan = shaftPlan(seed, rx + ox, rz + oz);
            for (int i = 0; i < plan.size(); i++) {
                Piece pc = plan.get(i);
                if (!p.overlaps(pc.x0 - 1, pc.z0 - 1, pc.x1 + 2, pc.z1 + 2)) continue;
                Random r = new Random(mix(seed ^ (rx + ox) * 1_000_003L ^ (rz + oz) * 998_244_353L ^ i * 0x9E37L));
                paintPiece(p, pc, r, seed, i);
            }
        }
    }

    /**
     * v0.1.151: an old torch on a corridor wall, beside a timber set: most went out long ago (burnt out, to be lit again),
     * about one in four still burns. Placed only where the wall is solid rock in this chunk; decided by a hash of the spot.
     */
    static void shaftTorch(Painter p, long seed, boolean ns, int ax, int y, int az, int side) {
        int tx = ns ? ax + side : ax, tz = ns ? az : az + side;
        int wx = ns ? ax + 2 * side : ax, wz = ns ? az : az + 2 * side;
        if (!p.in(tx, y, tz) || !p.in(wx, y, wz) || p.get(tx, y, tz) != AIR || !MarshintineMeshBuilder.isCutOccluder(p.get(wx, y, wz))) return;
        int want0 = wx - tx, want2 = wz - tz;
        for (int m = 1; m <= 4; m++) {
            int[] h = MarshintineTorches.holder(m);
            if (h[0] != want0 || h[1] != 0 || h[2] != want2) continue;
            long hv = MarshintineNoise.hash(seed ^ 0x70C4L, tx, tz * 31 + y);
            boolean burnt = (hv & 3) != 0;
            p.set(tx, y, tz, MarshintineTorches.TORCH, m | (burnt ? MarshintineLamps.BURNT : 0));
            return;
        }
    }

    static void paintPiece(Painter p, Piece pc, Random r, long seed, int index) {
        switch (pc.type) {
            case 1 -> {   // crossing: open 5x4x5 with posts in the corners
                carve(p, pc.x0, pc.y0, pc.z0, pc.x1, pc.y1, pc.z1, true);
                for (int[] c : new int[][]{{pc.x0, pc.z0}, {pc.x1, pc.z0}, {pc.x0, pc.z1}, {pc.x1, pc.z1}}) for (int y = pc.y0; y < pc.y1; y++) p.set(c[0], y, c[1], FENCE);
                for (int x = pc.x0; x <= pc.x1; x++) for (int z = pc.z0; z <= pc.z1; z++) if (x == pc.x0 || x == pc.x1 || z == pc.z0 || z == pc.z1) p.set(x, pc.y1, z, PLANKS);
            }
            case 2, 3 -> {   // spider gallery / ore heading
                carve(p, pc.x0, pc.y0, pc.z0, pc.x1, pc.y1, pc.z1, true);
                int mx = (pc.x0 + pc.x1) / 2, mz = (pc.z0 + pc.z1) / 2;
                p.set(mx, pc.y0, mz, CAGE, (pc.type == 2 ? MarshintineMobTuning.kindOf("crag_spider") : MarshintineMobTuning.kindOf(r.nextBoolean() ? "lost_miner" : "pale_miner")) & 31);
                if (pc.type == 2) {
                    for (int k = 0; k < 40; k++) { int x = pc.x0 + r.nextInt(pc.x1 - pc.x0 + 1), y = pc.y0 + r.nextInt(pc.y1 - pc.y0 + 1), z = pc.z0 + r.nextInt(pc.z1 - pc.z0 + 1); if (p.get(x, y, z) == AIR && !(x == mx && z == mz)) p.set(x, y, z, WEB); }
                    p.chest(pc.x0 + 1, pc.y0, pc.z0 + 1, "marshintine:spider_gallery_chest");
                } else {
                    for (int k = 0; k < 18; k++) {
                        int side = r.nextInt(4), y = pc.y0 + r.nextInt(4);
                        int x = side == 0 ? pc.x0 - 1 : side == 1 ? pc.x1 + 1 : pc.x0 + r.nextInt(pc.x1 - pc.x0 + 1);
                        int z = side == 2 ? pc.z0 - 1 : side == 3 ? pc.z1 + 1 : pc.z0 + r.nextInt(pc.z1 - pc.z0 + 1);
                        p.set(x, y, z, new int[]{83, 84, MarshintineNewBlocks.MARSHDUST_ORE, 7, 48}[r.nextInt(5)]);
                    }
                    for (int y = pc.y0; y < pc.y1; y++) { p.set(pc.x0, y, pc.z0, FENCE); p.set(pc.x1, y, pc.z1, FENCE); }
                    p.set(pc.x0 + 1, pc.y0 + 3, pc.z0 + 1, LANTERN);
                    p.chest(pc.x1 - 1, pc.y0, pc.z1 - 1, "marshintine:ore_heading_chest");
                }
            }
            default -> {   // corridor or stairs
                boolean ns = pc.dir == 0 || pc.dir == 2;
                int len = ns ? pc.z1 - pc.z0 : pc.x1 - pc.x0;
                boolean railed = r.nextInt(10) < 7 && pc.type == 0;
                for (int i = 0; i <= len; i++) {
                    int ax = ns ? pc.x0 + 1 : pc.x0 + i, az = ns ? pc.z0 + i : pc.z0 + 1;
                    int step = pc.dir == 0 || pc.dir == 3 ? len - i : i;
                    int fy = pc.type == 4 ? stairY(pc, step, len) : pc.y0;
                    for (int o = -1; o <= 1; o++) {
                        int x = ns ? ax + o : ax, z = ns ? az : az + o;
                        for (int y = fy; y < fy + 3; y++) p.set(x, y, z, AIR);
                        if (!MarshintineMeshBuilder.isCutOccluder(p.get(x, fy - 1, z)) && p.in(x, fy - 1, z)) p.set(x, fy - 1, z, PLANKS);   // bridge
                        if (r.nextInt(28) == 0 && o != 0) p.set(x, fy + 2, z, WEB);
                    }
                    if (railed && i > 0 && i < len) p.set(ax, fy, az, RAIL, ns ? MarshintineBlockStates.RAIL_NS : MarshintineBlockStates.RAIL_EW);
                    if (pc.type == 0 && i % 4 == 2) {   // timber set: two posts and a plank lintel
                        for (int y = fy; y < fy + 2; y++) { p.set(ns ? ax - 1 : ax, y, ns ? az : az - 1, FENCE); p.set(ns ? ax + 1 : ax, y, ns ? az : az + 1, FENCE); }
                        for (int o = -1; o <= 1; o++) p.set(ns ? ax + o : ax, fy + 2, ns ? az : az + o, PLANKS);
                        if (r.nextInt(5) == 0) p.set(ax, fy + 1, az, AIR);
                    }
                    if (railed && i == len / 2 && r.nextInt(3) == 0 && p.in(ax, fy, az)) PENDING_CARTS.add(new int[]{ax, fy, az});
                    if (p.gen >= MarshintineLamps.GEN_VERSION && pc.type == 0 && i % 8 == 6) shaftTorch(p, seed, ns, ax, fy + 1, az, (i / 8) % 2 == 0 ? 1 : -1);   /* v0.1.151 */
                }
            }
        }
    }

    static int stairY(Piece pc, int step, int len) {
        // stairs go from one end's height to the other's, one block per step after the landing
        int rise = pc.y1 - 2 - pc.y0;
        return pc.y0 + Math.max(0, Math.min(rise, step - (len - rise) / 2));
    }

    static void carve(Painter p, int x0, int y0, int z0, int x1, int y1, int z1, boolean floor) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            for (int y = y0; y < y1; y++) p.set(x, y, z, AIR);
            if (floor && !MarshintineMeshBuilder.isCutOccluder(p.get(x, y0 - 1, z)) && p.in(x, y0 - 1, z)) p.set(x, y0 - 1, z, PLANKS);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Stalactites and stalagmites
    // ------------------------------------------------------------------------------------------

    static void speleothems(Painter p, long seed) {
        Random r = new Random(mix(seed ^ 0x5354414CL ^ p.c.cx * 0x1B873593L ^ p.c.cz * 0xCC9E2D51L));
        int tries = MarshintineStructureRules.intVal("marshintine:speleothems", "attempts", 28);
        for (int t = 0; t < tries; t++) {
            int x = p.x0 + r.nextInt(16), z = p.z0 + r.nextInt(16), y = -95 + r.nextInt(124);
            if (p.get(x, y, z) != AIR) continue;
            byte above = p.get(x, y + 1, z), below = p.get(x, y - 1, z);
            boolean stone = isStone(above), floor = isStone(below);
            if (!stone && !floor) continue;
            int len = 1 + r.nextInt(3);
            if (stone) {
                for (int i = 0; i < len && p.get(x, y - i, z) == AIR; i++) p.set(x, y - i, z, SPEL, MarshintineBlockStates.SPEL_HANGING | (Math.min(3, len - 1 - i) << 1));
            } else {
                for (int i = 0; i < len && p.get(x, y + i, z) == AIR; i++) p.set(x, y + i, z, SPEL, Math.min(3, len - 1 - i) << 1);
            }
        }
    }

    static boolean isStone(byte b) { return b == STONE || b == COBBLE || b == 25 || b == (byte) 98; }
}
