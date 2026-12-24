package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v0.1.111 The Fortress of Yemora: the abandoned citadel of the Knights of Yemora, one in every realm.
 *
 * <p>A great rock floats low in the Sky, on the far side of the home isle from the Shattered Tower, and on it stands the
 * knights' fortress:</p>
 * <ul>
 *   <li>a <b>curtain wall</b> 93 blocks square, battlemented, with a gatehouse and four round <b>corner towers</b>;</li>
 *   <li>a <b>courtyard</b> with a well and a <b>gateway</b>, a lit Sky Gate that still opens to the Highlands below;</li>
 *   <li>a <b>keep</b> of four floors: the Great Hall, the <b>Archive</b> (walls and aisles of bookshelves, and chests
 *       full of the order's books), the Knights' Hall with five effigies of the Five, and the Chapel of Yemora on top;</li>
 *   <li>a spiral stair down through the rock from the Great Hall to the <b>Crypt of Eons</b>, a labyrinth of 15 by 15
 *       passages where the Eonfolk laid their dead before the war, with sarcophagi and grave chests in its dead ends
 *       and the <b>Heart of Eons</b> in the passage farthest from the stair.</li>
 * </ul>
 * Only realms generated at version 164 or later have it.
 */
public final class MarshintineYemoraFortress {
    private MarshintineYemoraFortress() {}

    public static final int VERSION = 164;
    /** v0.1.113: realms at 165 or later get the Grand Gateway and a fortress the war has broken. */
    public static final int GRAND_VERSION = 165;
    /** The Grand Gateway: its plane (dx), its opening (14 wide from dz -7, 24 tall from fy 2) tiled by 7 x 8 Sky Gate openings, its piers and its pointed crown. */
    public static final int GW_DX = 36, GW_Z0 = -7, GW_W = 14, GW_Y0 = 2, GW_H = 24, GW_PIER = 4, GW_CROWN = 11;
    static final int HOST = MarshintineStates114.STONE_HOST, CHEST = 14, GRASS = 1, DIRT = 2, STONE = 3, WATER = 6, GLASS = 26,
            BOOKSHELF = MarshintineGameApp.BOOKSHELF, LANTERN = MarshintineGameApp.LANTERN, PLANKS = MarshintineGameApp.PLANKS, ENCHANT = MarshintineGameApp.ENCHANT_TABLE;
    public static final String LOOT_HALL = "marshintine:yemora_hall", LOOT_ARCHIVE = "marshintine:yemora_archive", LOOT_ARMOURY = "marshintine:yemora_armoury",
            LOOT_ALTAR = "marshintine:yemora_altar", LOOT_CRYPT = "marshintine:crypt_of_eons", LOOT_HEART = "marshintine:crypt_of_eons_heart";

    /** The courtyard's level; the rock's reach; the curtain wall's half-width; the keep's half-width. */
    public static final int TOP = 150, ROCK_R = 76, WALL = 46, KEEP = 18, STOREY = 9, FLOORS = 4;
    /** The crypt: its floor, its height, its 15 x 15 cells of 4 blocks (a 3-wide passage and a wall). */
    public static final int CRYPT_FLOOR = 100, CRYPT_H = 5, CELLS = 15, CELL = 4, HALF = CELLS * CELL / 2;
    /** Isles keep this far from the fortress. */
    public static final int CLEAR = 150;

    static boolean on() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= VERSION; }
    /** v0.1.113: the Grand Gateway and the ruin. */
    public static boolean grand() { MarshintineWorldgenSettings s = MarshintineTerrainGen.active; return s != null && s.genVersion >= GRAND_VERSION; }

    public record Fortress(int x, int z, long salt, boolean[][] east, boolean[][] south, int heartI, int heartJ, List<int[]> deadEnds) {
        public int[] gate() { return grand() ? new int[]{x + GW_DX, TOP + GW_Y0, z + GW_Z0} : new int[]{x + 30, TOP + 1, z - 1}; }   // a Sky Gate in the courtyard's east side, along z (v0.1.113: the Grand Gateway's lowest opening)
        public int[] heart() { return cellCentre(this, heartI, heartJ); }
    }

    static Fortress cached; static long cachedSeed; static int cachedVersion;

    /** The realm's fortress, or null in older realms. */
    public static Fortress fortress(long seed) {
        if (!on()) return null;
        Fortress f = cached;
        int v = MarshintineTerrainGen.active.genVersion;
        if (f != null && cachedSeed == seed && cachedVersion == v) return f;
        long th = MarshintineSky.hash(seed ^ 0x70E4L, 11, 22, 33);
        double towerAng = MarshintineSky.unit(th) * Math.PI * 2;
        long h = MarshintineSky.hash(seed ^ 0xE0A4L, 5, 4, 3);
        double ang = towerAng + Math.PI + (MarshintineSky.unit(h) - 0.5) * 0.8, dist = 800 + MarshintineSky.unit(MarshintineSky.mix(h + 1)) * 300;
        int x = (int) Math.round(Math.cos(ang) * dist), z = (int) Math.round(Math.sin(ang) * dist);
        long salt = MarshintineSky.mix(h + 2);
        // the labyrinth: a depth-first maze from the middle cell
        boolean[][] east = new boolean[CELLS][CELLS], south = new boolean[CELLS][CELLS], seen = new boolean[CELLS][CELLS];
        int[][] depth = new int[CELLS][CELLS];
        Random rng = new Random(salt);
        java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
        int c0 = CELLS / 2; stack.push(new int[]{c0, c0}); seen[c0][c0] = true;
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) { int ni = c[0] + d[0], nj = c[1] + d[1]; if (ni >= 0 && nj >= 0 && ni < CELLS && nj < CELLS && !seen[ni][nj]) next.add(new int[]{ni, nj, d[0], d[1]}); }
            if (next.isEmpty()) { stack.pop(); continue; }
            int[] n = next.get(rng.nextInt(next.size()));
            if (n[2] == 1) east[c[0]][c[1]] = true; else if (n[2] == -1) east[n[0]][n[1]] = true; else if (n[3] == 1) south[c[0]][c[1]] = true; else south[n[0]][n[1]] = true;
            seen[n[0]][n[1]] = true; depth[n[0]][n[1]] = depth[c[0]][c[1]] + 1;
            stack.push(new int[]{n[0], n[1]});
        }
        int hi = c0, hj = c0; List<int[]> dead = new ArrayList<>();
        for (int i = 0; i < CELLS; i++) for (int j = 0; j < CELLS; j++) {
            if (depth[i][j] > depth[hi][hj]) { hi = i; hj = j; }
            int open = (east[i][j] ? 1 : 0) + (i > 0 && east[i - 1][j] ? 1 : 0) + (south[i][j] ? 1 : 0) + (j > 0 && south[i][j - 1] ? 1 : 0);
            if (open == 1 && !(i == c0 && j == c0)) dead.add(new int[]{i, j});
        }
        final int fhi = hi, fhj = hj; dead.removeIf(d -> d[0] == fhi && d[1] == fhj);
        f = new Fortress(x, z, salt, east, south, hi, hj, dead);
        cached = f; cachedSeed = seed; cachedVersion = v;
        return f;
    }

    public static double distance(long seed, double x, double z) { Fortress f = fortress(seed); return f == null ? Double.MAX_VALUE : Math.hypot(x - f.x(), z - f.z()); }

    /** A cell's middle at the crypt's floor + 1: {x, y, z}. */
    static int[] cellCentre(Fortress f, int i, int j) { return new int[]{f.x() - HALF + i * CELL + 2, CRYPT_FLOOR + 1, f.z() - HALF + j * CELL + 2}; }

    /** Is (x, z) open passage in the labyrinth? */
    public static boolean passage(Fortress f, int x, int z) {
        int u = x - (f.x() - HALF), v = z - (f.z() - HALF);
        if (u < 0 || v < 0 || u > CELLS * CELL || v > CELLS * CELL) return false;
        int i = u / CELL, j = v / CELL, a = u % CELL, b = v % CELL;
        if (i >= CELLS || j >= CELLS) return false;
        if (a == 0 && b == 0) return false;                                       // the wall posts
        if (a == 0) return i > 0 && f.east()[i - 1][j];                           // a west wall: open if the cell to the west links east
        if (b == 0) return j > 0 && f.south()[i][j - 1];                          // a north wall
        return true;
    }

    /** The rock under the fortress at (x, z): {bottom, top}, or null. */
    public static int[] rock(Fortress f, int x, int z) {
        double dx = x + 0.5 - f.x(), dz = z + 0.5 - f.z();
        double wob = 1 + 0.10 * MarshintineSky.noise(f.salt() + 3, x / 18.0, z / 18.0);
        double d = Math.hypot(dx, dz) / (ROCK_R * wob);
        if (d >= 1) return null;
        int top = d < 0.92 ? TOP : TOP - (int) ((d - 0.92) * 120);
        int bottom = TOP - 16 - (int) (Math.pow(1 - d, 0.6) * 125 * (0.85 + 0.15 * MarshintineSky.noise(f.salt() + 9, x / 10.0, z / 10.0)));
        return bottom >= top ? null : new int[]{bottom, top};
    }

    // ------------------------------------------------------------------ the plan

    /** Every chest: {x, y, z, loot index} (0 hall, 1 archive, 2 armoury, 3 altar, 4 crypt, 5 heart). */
    public static List<int[]> chests(Fortress f) {
        List<int[]> out = new ArrayList<>();
        int x = f.x(), z = f.z();
        out.add(new int[]{x - 14, TOP + 1, z + 14, 0}); out.add(new int[]{x + 14, TOP + 1, z + 14, 0});
        int a = TOP + STOREY + 1;
        for (int k = -2; k <= 2; k++) { out.add(new int[]{x + k * 5, a, z - 16, 1}); out.add(new int[]{x + k * 5, a, z + 16, 1}); }   // ten archive chests along the end walls
        out.add(new int[]{x - 16, a, z, 1}); out.add(new int[]{x + 16, a, z + 4, 1});
        out.add(new int[]{x, TOP + 2 * STOREY + 1, z - 14, 2});
        out.add(new int[]{x, TOP + 3 * STOREY + 1, z - 9, 3});   // before the altar
        for (int k = 0; k < f.deadEnds().size(); k++) { int[] d = f.deadEnds().get(k); if (Math.floorMod(MarshintineSky.hash(f.salt(), d[0], d[1], 5), 10) < 3) { int[] c = cellCentre(f, d[0], d[1]); out.add(new int[]{c[0], c[1], c[2], 4}); } }
        int[] h = f.heart(); out.add(new int[]{h[0], h[1], h[2] + 1, 5});
        return out;
    }
    static final String[] LOOTS = {LOOT_HALL, LOOT_ARCHIVE, LOOT_ARMOURY, LOOT_ALTAR, LOOT_CRYPT, LOOT_HEART};

    /** Is a dead-end cell laid out with a sarcophagus (rather than a chest or nothing)? */
    static boolean sarcophagusCell(Fortress f, int i, int j) { long r = Math.floorMod(MarshintineSky.hash(f.salt(), i, j, 5), 10); return r >= 3 && r < 8; }

    /** The block at (x, y, z) that the fortress sets, or null to leave the rock. {id, meta}; {0, 0} carves air. */
    public static int[] block(Fortress f, int x, int y, int z) {
        if (!grand() || y <= TOP) return block0(f, x, y, z);
        int dx = x - f.x(), dz = z - f.z(), fy = y - TOP;
        int[] gw = gateway(dx, dz, fy);   // v0.1.113 the Grand Gateway stands whole
        if (gw != null) return gw;
        return ruin(f, x, y, z, block0(f, x, y, z));
    }

    // ------------------------------------------------------------------ v0.1.113 the Grand Gateway

    /**
     * The Grand Gateway in the east courtyard: a marble arch 22 wide and 42 high, taller than the keep, round an opening
     * 14 wide and 24 tall. Lit chevrons ring the opening, gold bands the piers, a Sunshard is its keystone and a gold
     * finial its crown. It stands on a mosaic dais between two great braziers. {id, meta}, or null where it has no block.
     */
    public static int[] gateway(int dx, int dz, int fy) {
        if (dx < GW_DX - 6 || dx > GW_DX + 6 || dz < GW_Z0 - 13 || dz > GW_Z0 + GW_W + 12 || fy < 1 || fy > GW_Y0 + GW_H + 4 + GW_CROWN + 2) return null;
        double c = dz - (GW_Z0 + GW_W / 2.0) + 0.5;   // across from the opening's middle
        double ac = Math.abs(c);
        int lintel = GW_Y0 + GW_H, crown0 = lintel + 4;
        boolean opening = dx == GW_DX && dz >= GW_Z0 && dz < GW_Z0 + GW_W && fy >= GW_Y0 && fy < lintel;
        if (opening) return new int[]{0, 0};
        boolean deep = Math.abs(dx - GW_DX) <= 2;
        // the piers and the lintel round the opening
        if (deep && fy >= 1 && fy < crown0 && dz >= GW_Z0 - GW_PIER && dz < GW_Z0 + GW_W + GW_PIER) {
            boolean inner = dz >= GW_Z0 && dz < GW_Z0 + GW_W;
            if (inner && fy < lintel) return fy == 1 ? new int[]{HOST, MarshintineEonTemples.S_MOSAIC} : new int[]{0, 0};   // the opening's depth
            boolean ring = ((dz == GW_Z0 - 1 || dz == GW_Z0 + GW_W) && fy >= GW_Y0 && fy <= lintel) || (fy == lintel && dz >= GW_Z0 - 1 && dz <= GW_Z0 + GW_W);
            if (ring) return new int[]{HOST, Math.floorMod(fy + dz, 3) == 0 ? MarshintineSky.S_CHEVRON_LIT : MarshintineSky.S_SKY_BRICK};
            if (fy == lintel + 2 && ac < 1) return new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE};   // the keystone
            if (fy % 6 == 0 || fy == crown0 - 1) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};   // gold bands
            boolean edge = dz == GW_Z0 - GW_PIER || dz == GW_Z0 + GW_W + GW_PIER - 1 || Math.abs(dx - GW_DX) == 2;
            if (edge && fy % 6 == 3 && Math.floorMod(dz, 2) == 0) return new int[]{HOST, MarshintineSky.S_CHEVRON_LIT};   // lamps down the piers
            return new int[]{HOST, fy <= 1 ? MarshintineSky.S_SKY_BRICK : MarshintineEonTemples.S_MARBLE};
        }
        // the pointed crown: it narrows row by row to the finial
        if (fy >= crown0 && fy <= crown0 + GW_CROWN && Math.abs(dx - GW_DX) <= (fy < crown0 + 4 ? 1 : 0)) {
            double half = GW_W / 2.0 + GW_PIER - (fy - crown0) * 1.0;
            if (ac > half) return null;
            if (fy == crown0 + GW_CROWN) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};   // the finial
            if (ac > half - 1) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};   // the gilded edge
            if (ac < 1 && (fy - crown0) % 3 == 1) return new int[]{HOST, MarshintineSky.S_CHEVRON_LIT};   // a line of light up the middle
            return new int[]{HOST, MarshintineEonTemples.S_MARBLE};
        }
        // two great braziers
        int bz1 = GW_Z0 - GW_PIER - 6, bz2 = GW_Z0 + GW_W + GW_PIER + 5;
        if ((dz == bz1 || dz == bz2) && Math.abs(dx - GW_DX) <= 1 && fy >= 2 && fy <= 10) {
            boolean core = dx == GW_DX;
            if (fy == 10) return core ? new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE} : new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};
            return core || fy <= 3 ? new int[]{HOST, fy == 9 ? MarshintineEonTemples.S_GOLD_BLOCK : MarshintineEonTemples.S_MARBLE} : null;
        }
        // the dais
        if (fy == 1 && Math.abs(dx - GW_DX) <= 5 && dz >= bz1 - 2 && dz <= bz2 + 2)
            return new int[]{HOST, Math.abs(dx - GW_DX) == 5 || dz == bz1 - 2 || dz == bz2 + 2 ? MarshintineSky.S_SKY_BRICK : MarshintineEonTemples.S_MOSAIC};
        return null;
    }

    /** The openings that tile the Grand Gateway: 5 across, 5 up, each a Sky Gate's 2 x 3. */
    public static List<MarshintineMistyVeil.Portal> gatePortals(long seed) {
        List<MarshintineMistyVeil.Portal> out = new ArrayList<>();
        Fortress f = fortress(seed);
        if (f == null) return out;
        if (!grand()) { out.add(gatePortal(seed)); return out; }
        for (int i = 0; i < GW_W / 2; i++) for (int j = 0; j < GW_H / 3; j++)
            out.add(new MarshintineMistyVeil.Portal(MarshintineSkyGate.CODE + MarshintineSky.SKY, f.x() + GW_DX, TOP + GW_Y0 + 3 * j, f.z() + GW_Z0 + 2 * i, false));
        return out;
    }

    // ------------------------------------------------------------------ v0.1.113 the ruin

    /** Three breaches in the curtain wall: {side 0 N, 1 E, 2 S, 3 W; along; half-width}. */
    public static int[][] breaches(Fortress f) {
        int[][] out = new int[3][];
        int[] sides = {0, 3, 1};   // north, west and east: the gatehouse's south wall stands
        int turn = (int) Math.floorMod(f.salt(), 3L);
        for (int k = 0; k < 3; k++) {
            long h = MarshintineSky.mix(f.salt() + 101 + k * 7);
            int side = sides[(k + turn) % 3];
            int along = (int) Math.round((MarshintineSky.unit(MarshintineSky.mix(h + 3)) - 0.5) * 50);   // within 25 of the middle: clear of the towers
            out[k] = new int[]{side, along, 4 + (int) Math.floorMod(h >> 9, 3L)};
        }
        return out;
    }

    /** The corner tower the war threw down: 0..3 for (-,-), (-,+), (+,-), (+,+). */
    public static int fallenTower(Fortress f) { return (int) Math.floorMod(MarshintineSky.mix(f.salt() + 77), 4L); }

    /** Where the keep's roof has fallen in: {dx, dz, radius} twice. */
    public static int[][] roofHoles(Fortress f) {
        long h = MarshintineSky.mix(f.salt() + 55);
        return new int[][]{{-9 + (int) Math.floorMod(h, 5L), -8 + (int) Math.floorMod(h >> 5, 4L), 4}, {6 + (int) Math.floorMod(h >> 10, 5L), 4 + (int) Math.floorMod(h >> 15, 5L), 3}};
    }

    /** How far down a breach has torn the wall at this point (0 none, up to the full 16). */
    static int breachDepth(Fortress f, int dx, int dz) {
        int best = 0;
        for (int[] b : breaches(f)) {
            boolean ns = b[0] == 0 || b[0] == 2;
            int a = ns ? dx : dz, d = Math.abs(a - b[1]);
            boolean onSide = switch (b[0]) { case 0 -> dz < 0 && Math.abs(dz) >= WALL - 1; case 1 -> dx > 0 && Math.abs(dx) >= WALL - 1; case 2 -> dz > 0 && Math.abs(dz) >= WALL - 1; default -> dx < 0 && Math.abs(dx) >= WALL - 1; };
            if (!onSide || d > b[2]) continue;
            int jag = (int) Math.floorMod(MarshintineSky.hash(f.salt(), a, 7, b[0]), 3L);
            best = Math.max(best, Math.min(15, (b[2] - d) * 3 + 2 + jag));
        }
        return best;
    }

    /**
     * The war's damage over a block of the old plan: breaches torn in the curtain wall, merlons knocked off, one tower
     * thrown down to a stump, the keep's roof fallen in twice, and rubble in the courtyard below the breaches.
     */
    static int[] ruin(Fortress f, int x, int y, int z, int[] b) {
        int dx = x - f.x(), dz = z - f.z(), ax = Math.abs(dx), az = Math.abs(dz), fy = y - TOP;
        double u = MarshintineSky.unit(MarshintineSky.hash(f.salt() ^ 0x5EEDL, x, y, z));
        boolean solid = b != null && b[0] != 0;
        // a fallen tower: a jagged stump
        int ft = fallenTower(f), tcx = (ft >> 1) == 0 ? -1 : 1, tcz = (ft & 1) == 0 ? -1 : 1;
        double tr = Math.hypot(dx - tcx * WALL, dz - tcz * WALL);
        if (tr < 7.5) {
            int stump = 11 + (int) Math.floorMod(MarshintineSky.hash(f.salt(), x, 1, z), 6L);
            if (fy > stump && fy <= 28) return solid ? new int[]{0, 0} : b;
        }
        boolean inWall = (ax >= WALL - 1 && ax <= WALL && az <= WALL) || (az >= WALL - 1 && az <= WALL && ax <= WALL);
        if (inWall && solid && fy <= 16) {
            int depth = breachDepth(f, dx, dz);
            if (depth > 0 && fy > 16 - depth) return new int[]{0, 0};
            if (fy == 16 && u < 0.3) return new int[]{0, 0};   // merlons knocked off
            if (fy == 15 && u < 0.06) return new int[]{0, 0};
        }
        // the keep's roof, fallen in
        if (ax <= KEEP && az <= KEEP && fy >= FLOORS * STOREY + 1 && solid)
            for (int[] h : roofHoles(f)) if (Math.hypot(dx - h[0], dz - h[1]) < h[2] + u * 1.2) return new int[]{0, 0};
        // rubble: below the breaches and round the fallen tower, a little everywhere in the courtyard
        if ((fy == 1 || fy == 2) && b != null && b[0] == 0 && ax < WALL - 1 && az < WALL - 1 && !(ax <= KEEP + 1 && az <= KEEP + 1)
                && !(ax <= 1 && dz > 0) && !(az <= 1 && dx > 0) && Math.hypot(dx + 24, dz + 24) > 3.5 && !(dx >= GW_DX - 8 && dz >= GW_Z0 - 16 && dz <= GW_Z0 + GW_W + 15)) {   /* not on the paths, the well or the Grand Gateway's dais */
            double near = 99;
            for (int[] br : breaches(f)) {
                int bx = switch (br[0]) { case 1 -> WALL - 2; case 3 -> -(WALL - 2); default -> br[1]; };
                int bz = switch (br[0]) { case 0 -> -(WALL - 2); case 2 -> WALL - 2; default -> br[1]; };
                near = Math.min(near, Math.hypot(dx - bx, dz - bz) - br[2]);
            }
            near = Math.min(near, tr - 8);
            double p = near < 0 ? 0.55 : near < 6 ? 0.35 - near * 0.05 : 0.012;
            if (fy == 2) p *= 0.3;
            if (u < p) return new int[]{HOST, u < p * 0.5 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK};
        }
        return b;
    }

    static int[] block0(Fortress f, int x, int y, int z) {
        int dx = x - f.x(), dz = z - f.z(), ax = Math.abs(dx), az = Math.abs(dz);
        long hh = MarshintineSky.hash(f.salt(), x, y, z);
        int brick = MarshintineSky.unit(hh) < 0.25 ? MarshintineSky.S_CRACKED_SKY_BRICK : MarshintineSky.S_SKY_BRICK;
        // ---- the stair's foot: the spiral runs on down into the labyrinth's middle
        if (ax <= 2 && az <= 2 && y > CRYPT_FLOOR && y <= CRYPT_FLOOR + CRYPT_H + 1) {
            if (ax == 0 && az == 0) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
            int k = ring(dx, dz);
            return Math.floorMod(TOP - y, 16) == k ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : new int[]{0, 0};
        }
        // ---- the Crypt of Eons
        if (ax <= HALF + 1 && az <= HALF + 1 && y >= CRYPT_FLOOR - 1 && y <= CRYPT_FLOOR + CRYPT_H + 1) {
            boolean outer = ax == HALF + 1 || az == HALF + 1 || y == CRYPT_FLOOR - 1 || y == CRYPT_FLOOR + CRYPT_H + 1;
            if (outer) return new int[]{HOST, brick};
            if (y == CRYPT_FLOOR) return new int[]{HOST, ((x + z) & 1) == 0 ? MarshintineSky.S_CHEVRON : MarshintineSky.S_SKY_BRICK};
            if (y == CRYPT_FLOOR + CRYPT_H) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
            if (!passage(f, x, z)) {
                boolean lamp = y == CRYPT_FLOOR + 3 && Math.floorMod(MarshintineSky.hash(f.salt(), x, 3, z), 23) == 0;
                return new int[]{HOST, lamp ? MarshintineSky.S_SUNSHARD_ORE : brick};
            }
            // the shaft's foot comes down into the middle cell; sarcophagi lie in dead ends; the Heart has its own guardian
            int u = x - (f.x() - HALF), v = z - (f.z() - HALF), i = u / CELL, j = v / CELL;
            int[] cc = cellCentre(f, i, j);
            if (i == f.heartI() && j == f.heartJ()) {   // the Heart of Eons: the last guardian, stone, its wings across the passage
                for (int[] b : heartStatue(f)) if (b[1] == y && b[0] == x && b[2] == z) return new int[]{HOST, b[3]};
                if (y == CRYPT_FLOOR + CRYPT_H - 1 && x == cc[0] && z == cc[2]) return new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE};
            }
            for (int[] d : f.deadEnds()) if (d[0] == i && d[1] == j && sarcophagusCell(f, i, j) && x == cc[0] && (z == cc[2] || z == cc[2] + 1)) {
                if (y == CRYPT_FLOOR + 1) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
                if (y == CRYPT_FLOOR + 2) return new int[]{HOST, MarshintineSky.S_CHEVRON};
            }
            return new int[]{0, 0};
        }
        // ---- the spiral stair from the Great Hall down through the rock
        if (ax <= 3 && az <= 3 && y > CRYPT_FLOOR + CRYPT_H && y <= TOP) {
            if (ax == 3 || az == 3) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
            if (ax == 0 && az == 0) return new int[]{HOST, (TOP - y) % 8 == 0 ? MarshintineSky.S_SUNSHARD_ORE : MarshintineSky.S_SKY_BRICK};   // the newel, lit now and then
            int k = ring(dx, dz);
            return Math.floorMod(TOP - y, 16) == k ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : new int[]{0, 0};
        }
        if (y <= TOP) return null;
        int fy = y - TOP;
        // ---- the corner towers
        for (int cx = -1; cx <= 1; cx += 2) for (int cz = -1; cz <= 1; cz += 2) {
            double r = Math.hypot(dx - cx * WALL, dz - cz * WALL);
            if (r < 7.5 && fy <= 28) {
                if (fy == 28) return r >= 6.5 && ((x + z) & 1) == 0 ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : (r < 6.5 ? new int[]{0, 0} : null);
                if (r >= 6.5) return new int[]{HOST, fy % 9 == 5 && Math.floorMod(x * 3 + z, 5) == 0 ? MarshintineEonTemples.S_MARBLE : brick};
                if (fy == 27) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
                if (fy % 9 == 0) return r < 2 ? new int[]{0, 0} : new int[]{HOST, MarshintineSky.S_SKYROOT_PLANKS};
                return new int[]{0, 0};
            }
        }
        // ---- the curtain wall and its gatehouse (south)
        boolean inWall = (ax >= WALL - 1 && ax <= WALL && az <= WALL) || (az >= WALL - 1 && az <= WALL && ax <= WALL);
        if (inWall && fy <= 16) {
            if (dz > 0 && az >= WALL - 1 && ax <= 2 && fy <= 6) return new int[]{0, 0};   // the gate
            if (fy == 16) return ((x + z) & 1) == 0 ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : null;   // crenellations
            return new int[]{HOST, fy == 14 ? MarshintineEonTemples.S_GOLD_BLOCK : brick};
        }
        if (dz > 0 && az >= WALL - 4 && az <= WALL + 1 && ax <= 4 && ax >= 3 && fy <= 10) return new int[]{HOST, MarshintineSky.S_CHEVRON};   // the gatehouse jambs
        // ---- the keep
        if (ax <= KEEP && az <= KEEP && fy <= FLOORS * STOREY + 2) {
            int storey = (fy - 1) / STOREY, ly = (fy - 1) % STOREY;   // ly 0..8 within the storey
            boolean wall = ax == KEEP || az == KEEP;
            if (fy >= FLOORS * STOREY + 1) return wall && ((x + z) & 1) == 0 ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : (fy == FLOORS * STOREY + 1 ? new int[]{HOST, MarshintineSky.S_SKY_BRICK} : (wall ? null : new int[]{0, 0}));   // the roof and its battlements
            if (wall) {
                if (dz > 0 && az == KEEP && ax <= 1 && storey == 0 && ly <= 2) return new int[]{0, 0};   // the keep's door
                boolean window = ly >= 3 && ly <= 5 && ((ax == KEEP && Math.floorMod(dz, 5) == 0) || (az == KEEP && Math.floorMod(dx, 5) == 0)) && !(ax == KEEP && az == KEEP);
                return window ? new int[]{GLASS, 0} : new int[]{HOST, ly == 8 ? MarshintineEonTemples.S_MARBLE : brick};
            }
            if (ly == 8) {   // the floor above (open over the stair to the next storey)
                if (storey < FLOORS - 1 && stairHole(dx, dz)) return new int[]{0, 0};
                return new int[]{HOST, storey == 1 ? MarshintineEonTemples.S_MOSAIC : MarshintineSky.S_SKYROOT_PLANKS};
            }
            int[] st = stair(dx, dz, ly);
            if (st != null) return st;
            int[] room = room(f, storey, dx, dz, ly);
            if (room != null) return room;
            return new int[]{0, 0};
        }
        // ---- the courtyard: a well, paths, the gateway's landing
        if (ax < WALL - 1 && az < WALL - 1) {
            if (fy == 1 && Math.hypot(dx + 24, dz + 24) < 2.6) return Math.hypot(dx + 24, dz + 24) < 1.6 ? new int[]{0, 0} : new int[]{HOST, MarshintineSky.S_SKY_BRICK};   // the well's rim
            if (fy == 1 && dx >= 27 && dx <= 33 && dz >= -4 && dz <= 4) return null;
            return fy <= 30 ? new int[]{0, 0} : null;
        }
        return null;
    }

    /** The Heart's guardian: an Eloyion statue across the passage, a block short of the chest. */
    static List<int[]> heartStatue(Fortress f) {
        int[] cc = cellCentre(f, f.heartI(), f.heartJ());
        List<int[]> out = new ArrayList<>();
        for (int[] b : MarshintineEloyion.statueBlocks(new double[]{cc[0] + 0.5, CRYPT_FLOOR + 1, cc[2] - 0.5, Math.PI / 2})) if (Math.abs(b[0] - cc[0]) <= 1 && b[1] <= CRYPT_FLOOR + CRYPT_H - 1) out.add(b);
        return out;
    }

    /** The ground-level parts of the courtyard: the well's water, the paths. {id, meta} at the courtyard level, or null. */
    static int[] courtyardFloor(Fortress f, int x, int z) {
        int dx = x - f.x(), dz = z - f.z(), ax = Math.abs(dx), az = Math.abs(dz);
        if (ax <= 3 && az <= 3) return null;   // the stair shaft's mouth (the keep's floor covers it)
        if (ax <= KEEP && az <= KEEP) return new int[]{HOST, MarshintineSky.S_SKYROOT_PLANKS};   // the Great Hall's floor
        if (Math.hypot(dx + 24, dz + 24) < 1.6) return new int[]{WATER, 0};
        if ((ax <= 1 && dz > 0 && az < WALL) || (az <= 1 && dx > 0 && ax <= 30)) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};   // paths: gate to keep, keep to gateway
        return null;
    }

    /** The ring position (0..15) of a cell on the 5 by 5 spiral round the newel. */
    static int ring(int dx, int dz) {
        if (dz == -2) return dx + 2;            // 0..4 along the north
        if (dx == 2) return 4 + dz + 2;         // 4..8 down the east
        if (dz == 2) return 8 + (2 - dx);       // 8..12 along the south
        if (dx == -2) return 12 + (2 - dz);     // 12..16 up the west
        return -100;                            // the inner ring (dx, dz in -1..1) stays open
    }

    /** The stair up each storey: two wide, nine steps along the east wall. */
    static int[] stair(int dx, int dz, int ly) {
        if (dx < 15 || dx > 16) return null;
        int k = dz + 14;   // steps at dz -14..-6
        if (k < 0 || k > 8) return null;
        if (ly == k) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};   // open steps: a solid fill would block the headroom of the flight below
        return null;
    }
    static boolean stairHole(int dx, int dz) { return dx >= 15 && dx <= 16 && dz >= -14 && dz <= -7; }   // the top step (dz -6) is the landing, so the floor stays there

    /** The furniture of each storey. */
    static int[] room(Fortress f, int storey, int dx, int dz, int ly) {
        int ax = Math.abs(dx), az = Math.abs(dz);
        if (storey == 0) {   // the Great Hall: a long table, benches, lanterns, the stair's mouth in the middle
            if (ax <= 3 && az <= 3) return null;   // the stair's mouth stays clear
            if (ly == 1 && dx == 0 && az >= 5 && az <= 14) return new int[]{PLANKS, 0};                  // the table
            if (ly == 0 && dx == 0 && az >= 5 && az <= 14) return new int[]{HOST, MarshintineSky.S_SKYROOT_LOG};
            if (ly == 0 && ax == 2 && az >= 5 && az <= 14) return new int[]{HOST, MarshintineSky.S_SKYROOT_PLANKS};   // benches
            if (ly == 0 && (ax == 16 || az == 16) && Math.floorMod(dx + dz, 6) == 0 && !(dx >= 15)) return new int[]{LANTERN, 0};
            return null;
        }
        if (storey == 1) {   // the Archive: shelves line every wall and stand in aisles; an enchanting table at the heart
            boolean byWall = ax == KEEP - 1 || az == KEEP - 1;
            if (byWall && ly <= 6 && !(dx >= 14 && dz <= -5) && !(ly >= 3 && ly <= 5 && ((ax == KEEP - 1 && Math.floorMod(dz, 5) == 0) || (az == KEEP - 1 && Math.floorMod(dx, 5) == 0)))) return new int[]{BOOKSHELF, 0};
            boolean aisle = (az == 4 || az == 8 || az == 12) && ax >= 3 && ax <= 12;
            if (aisle && ly <= 4) return new int[]{BOOKSHELF, 0};
            if (ax == 0 && az == 0 && ly == 0) return new int[]{ENCHANT, 0};
            if (ly == 0 && ((ax == 2 && az <= 1) || (az == 2 && ax <= 1))) return new int[]{LANTERN, 0};
            return null;
        }
        if (storey == 2) {   // the Knights' Hall: five effigies of the Five round a gold boss in the floor
            for (int k = 0; k < 5; k++) {
                double a = Math.PI / 2 + k * Math.PI * 2 / 5;
                int sx = (int) Math.round(Math.cos(a) * 9), sz = (int) Math.round(Math.sin(a) * 9);
                if (dx == sx && dz == sz) {
                    if (ly == 0) return new int[]{HOST, MarshintineSky.S_CHEVRON_LIT};
                    if (ly <= 2) return new int[]{HOST, MarshintineSky.S_SKY_BRICK};
                    if (ly == 3) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};   // the helm
                }
                if (ly == 2 && dx - sx == 0 && Math.abs(dz - sz) == 1 && k % 2 == 0) return new int[]{HOST, MarshintineEonTemples.S_PILLAR};   // a sword held upright
            }
            if (ly == 0 && ax == 0 && az == 0) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};
            if (ly == 0 && (ax == 16 || az == 16) && Math.floorMod(dx + dz, 6) == 0 && !(dx >= 15)) return new int[]{LANTERN, 0};
            return null;
        }
        // the Chapel of Yemora: a gold altar, Sunshard lamps, marble pews
        if (ly == 0 && ax <= 2 && dz >= -14 && dz <= -11) return new int[]{HOST, MarshintineEonTemples.S_GOLD_BLOCK};
        if (ly == 1 && ax <= 1 && dz == -13) return new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE};
        if (ly == 0 && ax >= 3 && ax <= 9 && dz >= -6 && dz <= 12 && Math.floorMod(dz, 3) == 0) return new int[]{HOST, MarshintineEonTemples.S_MARBLE};
        if (ly == 7 && (ax == 8 || ax == 0) && Math.floorMod(dz, 6) == 0) return new int[]{HOST, MarshintineSky.S_SUNSHARD_ORE};
        return null;
    }

    // ------------------------------------------------------------------ building

    /** Builds what of the fortress falls in this chunk (call after the isles, before the clouds). */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        Fortress f = fortress(seed);
        if (f == null) return;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (x0 + 16 < f.x() - ROCK_R - 12 || x0 > f.x() + ROCK_R + 12 || z0 + 16 < f.z() - ROCK_R - 12 || z0 > f.z() + ROCK_R + 12) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            int[] r = rock(f, x, z);
            if (r != null) for (int y = r[0]; y <= r[1]; y++) {
                int id = y == r[1] ? GRASS : y >= r[1] - 3 ? DIRT : STONE;
                if (id == STONE && Math.floorMod(MarshintineSky.hash(f.salt(), x, y, z), 61) == 0) { c.set(lx, y, lz, (byte) HOST); c.setMeta(lx, y, lz, MarshintineSky.S_ZEPHYRITE_ORE); continue; }
                c.set(lx, y, lz, (byte) id); c.setMeta(lx, y, lz, 0);
            }
            if (r != null && r[1] == TOP) { int[] cf = courtyardFloor(f, x, z); if (cf != null) { c.set(lx, TOP, lz, (byte) cf[0]); c.setMeta(lx, TOP, lz, cf[1]); } }
            int ymin = CRYPT_FLOOR - 1, ymax = TOP + 44;   /* v0.1.113: the Grand Gateway's finial at TOP + 41 */
            for (int y = ymin; y <= ymax; y++) {
                int[] b = block(f, x, y, z);
                if (b == null) continue;
                c.set(lx, y, lz, (byte) b[0]); c.setMeta(lx, y, lz, b[1]);
            }
        }
        int[] g = f.gate();   // the gateway, lit: it still opens to the Highlands
        if (!grand()) for (int[] b : MarshintineSkyGate.frame(g[0], g[1], g[2], false, true)) {   /* v0.1.113: the Grand Gateway is built with the plan */
            int lx = b[0] - x0, lz = b[2] - z0;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            c.set(lx, b[1], lz, (byte) b[3]); c.setMeta(lx, b[1], lz, b[4]);
        }
        for (int[] ch : chests(f)) {
            int lx = ch[0] - x0, lz = ch[2] - z0;
            if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
            c.set(lx, ch[1], lz, (byte) CHEST); c.setMeta(lx, ch[1], lz, 0);
            MarshintineLootEngine.registerLootChest(ch[0], ch[1], ch[2], LOOTS[ch[3]]);
        }
    }

    /** The rock's grass is a plain green, not the Sky biome's tint beneath it. */
    public static void tint(long seed, int x, int z, float[] grass, float[] leaf) {
        Fortress f = fortress(seed);
        if (f == null) return;
        double r = Math.hypot(x + 0.5 - f.x(), z + 0.5 - f.z());
        double k = Math.max(0, Math.min(1, 1 - (r - ROCK_R) / 12.0));
        if (k <= 0) return;
        for (int c = 0; c < 3; c++) { grass[c] += (MarshintineFluxPlains.GRASS_TINT[c] - grass[c]) * (float) k; leaf[c] += (MarshintineFluxPlains.LEAF_TINT[c] - leaf[c]) * (float) k; }
    }

    /** The fortress's gateway as an open Sky Gate (so the gate system takes you down through it). */
    public static MarshintineMistyVeil.Portal gatePortal(long seed) {
        Fortress f = fortress(seed);
        if (f == null) return null;
        int[] g = f.gate();
        return new MarshintineMistyVeil.Portal(MarshintineSkyGate.CODE + MarshintineSky.SKY, g[0], g[1], g[2], false);
    }

    /** The wayfarer title: the Fortress of Yemora on its rock, the Crypt of Eons in the labyrinth. {key, title, subtitle}, or null. */
    public static String[] title(long seed, double x, double y, double z) {
        Fortress f = fortress(seed);
        if (f == null || Math.hypot(x - f.x(), z - f.z()) > ROCK_R) return null;
        if (y < CRYPT_FLOOR + CRYPT_H + 2 && y > CRYPT_FLOOR - 4 && Math.abs(x - f.x()) <= HALF + 1 && Math.abs(z - f.z()) <= HALF + 1) return new String[]{"crypt_of_eons", "The Crypt of Eons", "Beneath the Fortress of Yemora"};
        return new String[]{"yemora", "The Fortress of Yemora", "The Sky"};
    }
}
