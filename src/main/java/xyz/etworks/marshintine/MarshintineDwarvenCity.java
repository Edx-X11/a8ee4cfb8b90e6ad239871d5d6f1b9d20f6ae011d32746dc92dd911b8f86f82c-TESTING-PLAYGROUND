package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/**
 * Abandoned Dwarven Cities (Alpha v0.1.14): one deep city in every 32 x 32 chunk grid cell, its floor between Y -85
 * and -35. Built of dark slate bricks, chiseled runic slate, fluted pillars and dark slate roofs, with iron grates,
 * chandeliers, sconces and Marshdust lamp circuits that still burn:
 * <ul>
 *   <li>the Grand Forge Hall: a vaulted hall of pillars, a row of Rose Kilns along one wall and Runestone Altars at
 *       the far end;</li>
 *   <li>residential galleries on two levels to the east and west, rooms opening off railed walkways;</li>
 *   <li>a flooded aqueduct along the north side, crossed by a bridge;</li>
 *   <li>the locked Treasury Vault behind a heavy slate door to the south (a Treasury Key, kept in a gallery chest,
 *       turns its lock).</li>
 * </ul>
 * Gaunt Miners, Pale Miners, PaleSkeers and Skeleton Swordsmen guard it from monster cages.
 * <p>
 * The city is a list of boxes planned from its grid cell alone; each chunk paints the boxes that reach into it, so
 * the city is seamless across chunk borders.
 */
public final class MarshintineDwarvenCity {
    private MarshintineDwarvenCity() {}

    public static final int CELL_CHUNKS = 32, CELL = CELL_CHUNKS * 16, HALF = 52;
    static final long S_CITY = 0x44575246L;

    static final int AIR = 0, SMOOTH = 25, WATER = 6, LANTERN = 82, KILN = 8, ALTAR = 38, GRATE = 44, CHEST = 14, CRYSTAL_LAMP = 49,
            STOOL = 61, PLANKS = 10, ROOF = 53, STAND = 255, SLAB = 65, BEDROCK = 170, COBWEB = MarshintineNewBlocks.COBWEB;

    /** One box of the plan: fill [x0..x1] x [y0..y1] x [z0..z1] with id:meta. Loot names a chest's table. */
    public record Op(int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta, String loot) {}

    /** A planned city: centre, floor height, treasury door and the boxes to paint in order. */
    public static final class City {
        public final int x, z, floor;
        public final int[] treasury;   // {x, y, z} inside the vault
        public final List<Op> ops = new ArrayList<>();
        City(int x, int z, int floor) { this.x = x; this.z = z; this.floor = floor; this.treasury = new int[]{x, floor + 1, z - 19}; }
    }

    private static final java.util.Map<Long, City> PLANS = new java.util.concurrent.ConcurrentHashMap<>();
    public static void reset() { PLANS.clear(); }

    public static int cellOf(int block) { return Math.floorDiv(block, CELL); }

    /** The city of grid cell (gx, gz) (every cell has one). */
    public static City plan(long seed, int gx, int gz) {
        long key = (((long) gx) << 32) ^ (gz & 0xFFFFFFFFL) ^ seed * 0x9E3779B97F4A7C15L;
        return PLANS.computeIfAbsent(key, k -> build(seed, gx, gz));
    }

    /** The treasury of the nearest city to (x, z): {x, y, z}. */
    public static int[] nearestTreasury(long seed, int x, int z) {
        int[] best = null; double bd = Double.MAX_VALUE;
        for (int gx = cellOf(x) - 1; gx <= cellOf(x) + 1; gx++) for (int gz = cellOf(z) - 1; gz <= cellOf(z) + 1; gz++) {
            City c = plan(seed, gx, gz);
            double d = Math.hypot(c.x - x, c.z - z);
            if (d < bd) { bd = d; best = c.treasury.clone(); }
        }
        return best;
    }

    // ------------------------------------------------------------------------------------------
    // Planning
    // ------------------------------------------------------------------------------------------

    static City build(long seed, int gx, int gz) {
        long h = MarshintineNoise.hash(seed ^ S_CITY, gx, gz);
        Random r = new Random(h);
        int m = HALF + 24;
        int cx = gx * CELL + m + r.nextInt(CELL - 2 * m), cz = gz * CELL + m + r.nextInt(CELL - 2 * m);
        int floor = -85 + 3 + r.nextInt(46);   // floor -82..-37 (the vaulted roof stays under Y -20)
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;   // keep 30 blocks of rock over it, even under a deep sea
        int ground = Integer.MAX_VALUE;
        for (int[] o : new int[][]{{0, 0}, {-HALF, -HALF}, {HALF, -HALF}, {-HALF, HALF}, {HALF, HALF}})
            ground = Math.min(ground, MarshintineTerrainGen.column(seed, cx + o[0], cz + o[1], s, null).surface);
        floor = Math.max(-82, Math.min(floor, ground - 30));
        City c = new City(cx, cz, floor);
        int y = floor;
        int B = MarshintineStates114.S_DARK_BRICKS, RUNE = MarshintineDecor.STONE_RUNIC, PILLAR = MarshintineDecor.STONE_PILLAR;

        // ---- the Grand Forge Hall: 31 x 21 inside, 11 tall, its ceiling stepped up into a vault
        shell(c, cx - 16, y - 1, cz - 11, cx + 16, y + 12, cz + 11, SMOOTH, B);
        for (int x = cx - 15; x <= cx + 15; x++) for (int z = cz - 10; z <= cz + 10; z++)   // a checker of runic slate and bricks
            op(c, x, y - 1, z, x, y - 1, z, SMOOTH, ((x + z) & 1) == 0 ? RUNE : B);
        for (int k = 0; k < 3; k++) {   // vault steps: strips along both long walls, wider at each level up
            int inner = 11 - k * 4;
            op(c, cx - 15, y + 9 + k, cz - 10, cx - inner, y + 9 + k, cz + 10, SMOOTH, B);
            op(c, cx + inner, y + 9 + k, cz - 10, cx + 15, y + 9 + k, cz + 10, SMOOTH, B);
        }
        for (int px = -10; px <= 10; px += 5) for (int pz : new int[]{-6, 6}) op(c, cx + px, y, cz + pz, cx + px, y + 8, cz + pz, SMOOTH, PILLAR);
        for (int px = -5; px <= 5; px += 5) op(c, cx + px, y + 10, cz, cx + px, y + 10, cz, LANTERN, MarshintineDecor.lampMeta(MarshintineDecor.LAMP_CHANDELIER, 0));
        for (int kx = -12; kx <= 12; kx += 4) if (kx != 0) op(c, cx + kx, y, cz - 10, cx + kx, y, cz - 10, KILN, 0);   // the forge line
        op(c, cx - 13, y + 3, cz - 9, cx + 13, y + 3, cz - 9, ROOF, MarshintineDecor.roofMeta(MarshintineDecor.MAT_DARK, 0));   // dark slate canopy over the kilns
        op(c, cx - 1, y, cz - 10, cx + 1, y + 1, cz - 10, GRATE, 0);   // the great hearth grate
        op(c, cx - 14, y, cz - 2, cx - 14, y, cz + 2, ALTAR, 0);       // Runestone Altars at the west end
        op(c, cx - 15, y, cz - 3, cx - 15, y, cz - 3, STAND, MarshintineBlockStates.STONE_RUNESTONE);
        op(c, cx - 15, y, cz + 3, cx - 15, y, cz + 3, STAND, MarshintineBlockStates.STONE_RUNESTONE);
        for (int sx = -12; sx <= 12; sx += 6) op(c, cx + sx, y + 4, cz + 10, cx + sx, y + 4, cz + 10, LANTERN, MarshintineDecor.lampMeta(MarshintineDecor.LAMP_SCONCE, 2));
        // Marshdust lamp circuits: a lit lamp in each corner, a Marshdust torch beneath it on a wire along the walls
        for (int[] q : new int[][]{{-15, -10}, {15, -10}, {-15, 10}, {15, 10}}) {
            op(c, cx + q[0], y + 3, cz + q[1], cx + q[0], y + 3, cz + q[1], MarshintineNewBlocks.MARSH_LAMP, MarshintineBlockStates.LAMP_LIT);
            op(c, cx + q[0], y + 2, cz + q[1], cx + q[0], y + 2, cz + q[1], SMOOTH, RUNE);
            op(c, cx + q[0], y + 1, cz + q[1], cx + q[0], y + 1, cz + q[1], MarshintineNewBlocks.MARSHDUST_TORCH, 0);
        }
        for (int x = cx - 14; x <= cx + 14; x++) op(c, x, y, cz + 9, x, y, cz + 9, MarshintineNewBlocks.MARSHDUST_WIRE, 0);
        chest(c, cx + 13, y, cz - 8, "marshintine:dwarven_forge_chest");
        chest(c, cx - 13, y, cz - 8, "marshintine:dwarven_forge_chest");
        cage(c, cx + 12, y, cz + 7, "gaunt_miner"); cage(c, cx - 12, y, cz + 7, "pale_miner");

        // ---- residential galleries on two levels, east and west
        for (int side : new int[]{1, -1}) {
            int gx0 = side > 0 ? cx + 17 : cx - 44, gx1 = side > 0 ? cx + 44 : cx - 17;
            shell(c, gx0, y - 1, cz - 18, gx1, y + 11, cz + 18, SMOOTH, B);
            op(c, gx0 + 1, y + 5, cz - 17, gx1 - 1, y + 5, cz + 17, SMOOTH, B);        // the upper gallery floor
            int wx0 = side > 0 ? gx0 + 1 : gx1 - 4, wx1 = side > 0 ? gx0 + 4 : gx1 - 1;   // the open well beside the hall
            op(c, wx0, y + 5, cz - 17, wx1, y + 5, cz + 17, AIR, 0);
            int railX = side > 0 ? wx1 + 1 : wx0 - 1;
            op(c, railX, y + 6, cz - 17, railX, y + 6, cz + 17, GRATE, 0);          // iron grate railings along the upper walkway
            int rx0 = side > 0 ? gx0 + 7 : gx0 + 1, rx1 = side > 0 ? gx1 - 1 : gx1 - 7, front = side > 0 ? rx0 : rx1;
            for (int z = cz - 14; z <= cz + 14; z += 7) for (int lvl = 0; lvl < 2; lvl++) {   // rooms off the galleries
                int fy = y + lvl * 6;
                op(c, rx0, fy, z - 3, rx1, fy + 3, z - 3, SMOOTH, B);                // party wall
                op(c, front, fy, z - 2, front, fy + 3, z + 3, SMOOTH, B);            // front wall
                op(c, front, fy, z, front, fy + 1, z, AIR, 0);                       // the door gap
                int back = side > 0 ? rx1 - 1 : rx0 + 1;
                op(c, back, fy, z + 1, back, fy, z + 1, STOOL, 0);
                op(c, (rx0 + rx1) / 2, fy + 3, z, (rx0 + rx1) / 2, fy + 3, z, LANTERN, 0);
                if (((z + lvl) & 3) == 0) chest(c, back, fy, z - 1, "marshintine:dwarven_gallery_chest");
                else op(c, back, fy, z - 1, back, fy, z - 1, PLANKS, MarshintineDecor.WOOD_BARREL);
                if ((((z - cz) * 7 + lvl * 3) & 7) == 1) op(c, (rx0 + rx1) / 2, fy + 2, z + 1, (rx0 + rx1) / 2, fy + 2, z + 1, COBWEB, 0);
            }
            // stairs up through the well to a landing on the upper walkway
            for (int k = 0; k < 6; k++) op(c, wx0, y + k, cz - 17 + k, wx0 + 1, y + k, cz - 17 + k, SMOOTH, B);
            op(c, wx0, y + 5, cz - 12, wx1, y + 5, cz - 11, SMOOTH, B);
            op(c, railX, y + 6, cz - 12, railX, y + 6, cz - 11, AIR, 0);
            cage(c, side > 0 ? gx1 - 3 : gx0 + 3, y + 6, cz - 15, "paleskeer");
        }
        // the keeper's room (upper west gallery) always holds the Treasury Key
        chest(c, cx - 42, y + 6, cz + 15, "marshintine:dwarven_keeper_chest");

        // ---- the flooded aqueduct to the north, crossed by a railed bridge from the hall
        shell(c, cx - 44, y - 4, cz + 19, cx + 44, y + 7, cz + 27, SMOOTH, B);
        op(c, cx - 43, y - 3, cz + 21, cx + 43, y - 1, cz + 25, WATER, 0);
        op(c, cx - 43, y - 3, cz + 20, cx + 43, y - 1, cz + 20, SMOOTH, RUNE);    // channel lips
        op(c, cx - 43, y - 3, cz + 26, cx + 43, y - 1, cz + 26, SMOOTH, RUNE);
        op(c, cx - 2, y - 1, cz + 12, cx + 2, y + 4, cz + 18, SMOOTH, B);         // the passage walls
        op(c, cx - 1, y, cz + 12, cx + 1, y + 3, cz + 19, AIR, 0);
        op(c, cx - 1, y - 1, cz + 20, cx + 1, y - 1, cz + 26, SMOOTH, B);         // the bridge deck
        op(c, cx - 2, y, cz + 20, cx - 2, y, cz + 26, GRATE, 0);
        op(c, cx + 2, y, cz + 20, cx + 2, y, cz + 26, GRATE, 0);
        for (int x = cx - 40; x <= cx + 40; x += 8) op(c, x, y + 5, cz + 23, x, y + 5, cz + 23, LANTERN, MarshintineDecor.lampMeta(MarshintineDecor.LAMP_CHANDELIER, 0));
        cage(c, cx + 30, y, cz + 21, "skeleton_swordsman");

        // ---- the Treasury Vault to the south: an antechamber, a two-thick wall, the heavy slate door
        shell(c, cx - 6, y - 1, cz - 25, cx + 6, y + 6, cz - 12, SMOOTH, B);
        op(c, cx - 7, y - 1, cz - 26, cx + 7, y + 7, cz - 26, SMOOTH, B);         // second skin
        op(c, cx - 5, y, cz - 16, cx + 5, y + 5, cz - 15, SMOOTH, B);             // the vault wall, two thick
        op(c, cx, y, cz - 15, cx, y, cz - 15, MarshintineNewBlocks.SLATE_DOOR, 0);
        op(c, cx, y + 1, cz - 15, cx, y + 1, cz - 15, MarshintineNewBlocks.SLATE_DOOR, MarshintineBlockStates.DOOR_TOP);
        op(c, cx, y, cz - 16, cx, y + 1, cz - 16, AIR, 0);
        cage(c, cx - 4, y, cz - 13, "skeleton_swordsman"); cage(c, cx + 4, y, cz - 13, "skeleton_swordsman");
        for (int vx = -4; vx <= 4; vx += 4) chest(c, cx + vx, y, cz - 23, "marshintine:dwarven_treasury_chest");
        op(c, cx - 2, y, cz - 20, cx - 2, y, cz - 20, STAND, MarshintineBlockStates.STONE_RUNESTONE);
        op(c, cx + 2, y, cz - 20, cx + 2, y, cz - 20, STAND, MarshintineBlockStates.STONE_RUNESTONE);
        op(c, cx, y + 4, cz - 20, cx, y + 4, cz - 20, CRYSTAL_LAMP, 0);

        // ---- doorways (cut last, through every wall they cross)
        op(c, cx + 16, y, cz - 1, cx + 17, y + 3, cz + 1, AIR, 0);   // hall <-> east gallery
        op(c, cx - 17, y, cz - 1, cx - 16, y + 3, cz + 1, AIR, 0);   // hall <-> west gallery
        op(c, cx - 1, y, cz + 11, cx + 1, y + 3, cz + 11, AIR, 0);   // hall -> aqueduct passage
        op(c, cx - 1, y, cz + 19, cx + 1, y + 3, cz + 19, AIR, 0);   // passage -> aqueduct
        op(c, cx - 1, y, cz - 12, cx + 1, y + 3, cz - 11, AIR, 0);   // hall -> vault antechamber
        // two long-abandoned tunnels out into the rock
        op(c, cx + 44, y, cz - 1, cx + 44 + 18, y + 2, cz + 1, AIR, 0);
        op(c, cx - 44 - 18, y, cz - 1, cx - 44, y + 2, cz + 1, AIR, 0);
        return c;
    }

    /** A hollow box: walls, floor and roof of id:meta, the inside cleared. */
    static void shell(City c, int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta) {
        op(c, x0, y0, z0, x1, y1, z1, id, meta);
        op(c, x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, AIR, 0);
    }
    static void op(City c, int x0, int y0, int z0, int x1, int y1, int z1, int id, int meta) {
        c.ops.add(new Op(Math.min(x0, x1), Math.min(y0, y1), Math.min(z0, z1), Math.max(x0, x1), Math.max(y0, y1), Math.max(z0, z1), id, meta, null));
    }
    static void chest(City c, int x, int y, int z, String loot) { c.ops.add(new Op(x, y, z, x, y, z, CHEST, 0, loot)); }
    static void cage(City c, int x, int y, int z, String mob) { op(c, x, y, z, x, y, z, MarshintineNewBlocks.MONSTER_CAGE, Math.max(0, MarshintineMobTuning.kindOf(mob)) & 31); }

    // ------------------------------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------------------------------

    /** Paints the parts of nearby cities that reach into this chunk. */
    public static void generate(Chunk ch, long seed) {
        if (!MarshintineStructureRules.enabled("marshintine:dwarven_city", true)) return;
        int x0 = ch.cx * 16, z0 = ch.cz * 16;
        int gx = cellOf(x0 + 8), gz = cellOf(z0 + 8);
        City c = plan(seed, gx, gz);
        if (x0 + 15 < c.x - HALF - 20 || x0 > c.x + HALF + 20 || z0 + 15 < c.z - HALF - 20 || z0 > c.z + HALF + 20) return;
        for (Op o : c.ops) {
            int ax = Math.max(o.x0(), x0), bx = Math.min(o.x1(), x0 + 15), az = Math.max(o.z0(), z0), bz = Math.min(o.z1(), z0 + 15);
            if (ax > bx || az > bz) continue;
            for (int x = ax; x <= bx; x++) for (int z = az; z <= bz; z++) for (int y = o.y0(); y <= o.y1(); y++) {
                if (y <= InfiniteChunkWorld.MIN_Y + 4 || y >= InfiniteChunkWorld.MAX_Y) continue;
                int lx = x - x0, lz = z - z0;
                int here = ch.get(lx, y, lz) & 0xFF;
                if (here == BEDROCK || (here == WATER && o.id() != WATER)) continue;   // never open the sea floor
                ch.set(lx, y, lz, (byte) o.id()); ch.setMeta(lx, y, lz, o.meta());
                if (o.loot() != null) MarshintineLootEngine.registerLootChest(x, y, z, MarshintineLootEngine.has(o.loot()) ? o.loot() : "marshintine:dungeon_chest");
            }
        }
    }
}
