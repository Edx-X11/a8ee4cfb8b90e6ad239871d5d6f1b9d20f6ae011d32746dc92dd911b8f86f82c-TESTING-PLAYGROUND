package xyz.etworks.marshintine;

/**
 * Alpha v0.1.36: the Hollow Cathedral, a vast ruined Gothic cathedral on its own rock far out in the Hollow.
 *
 * <p>There is one in each realm's Hollow (the Hollow's isles reach about 700 blocks out, some 6,000 chunks, so this is
 * the "one in five thousand chunks" ruin). It stands 480 to 580 blocks from the home island, its west front facing
 * a random way. Everything is our own design, loosely in the spirit of the great High Gothic cathedrals:
 * <ul>
 *   <li>a nave of seven bays with aisles, clustered piers, pointed arcades, a triforium band and tall clerestory
 *   windows of stained voidglass, under a ribbed pointed vault and a steep slate roof;</li>
 *   <li>flying buttresses with pinnacles on both flanks; a transept with rose windows in both gables; a choir with
 *   stalls; an apse with an ambulatory, five radiating chapels and the high altar;</li>
 *   <li>a twin-towered west front with a deep, stepped portal, a gallery of niches and a great rose window; spires on
 *   the towers and over the crossing;</li>
 *   <li>a crypt under the crossing and choir: sarcophagi, ossuary walls and the treasury, reached by two stairs;</li>
 *   <li>a graveyard and a paved approach on the rock, roots hanging beneath it;</li>
 *   <li>and ruin: a vault and roof fallen in over the nave, a collapsed aisle, a snapped tower spire and crossing
 *   spire, broken windows, cracked stone and rubble.</li>
 * </ul>
 * It is built column by column from {@link #blockAt} (a pure function of the cathedral's own coordinates), so each
 * chunk writes exactly its share and the halves always meet. New realms only ({@link #GEN_VERSION}).
 * Blocks are stone-host states 40..47 (items 440..447, tiles 96..103).
 */
public final class MarshintineHollowCathedral {
    private MarshintineHollowCathedral() {}

    public static final int GEN_VERSION = 122;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }

    // ---- blocks -------------------------------------------------------------------------------------------------------
    public static final int CATHEDRAL_STONE = 440, CARVED_TRACERY = 441, SLATE_TILES = 442, CRIMSON_WINDOW = 443,
            VIOLET_WINDOW = 444, AMBER_WINDOW = 445, CATHEDRAL_FLOOR = 446, CRACKED_CATHEDRAL_STONE = 447;
    public static final int FIRST_ITEM = CATHEDRAL_STONE, LAST_ITEM = CRACKED_CATHEDRAL_STONE;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    public static final int S_ASHLAR = 40, S_TRACERY = 41, S_SLATE = 42, S_RED = 43, S_VIOLET = 44, S_AMBER = 45, S_FLOOR = 46, S_CRACKED = 47;
    public static final int T_ASHLAR = 96, T_TRACERY = 97, T_SLATE = 98, T_RED = 99, T_VIOLET = 100, T_AMBER = 101, T_FLOOR = 102, T_CRACKED = 103;
    public static final int FIRST_TILE = 96, LAST_TILE = 103;

    public static boolean ours(int meta) { return meta >= S_ASHLAR && meta <= S_CRACKED; }

    /** The windows glow (a block id whose light colour they borrow: ember red, voidglass violet, gloamite amber). */
    public static int lightAs(int meta) { return meta == S_RED ? 39 : meta == S_VIOLET ? 236 : meta == S_AMBER ? 48 : 0; }

    public static int[] cubeTile(int meta, int dir) {
        return switch (meta) {
            case S_ASHLAR -> MarshintineAtlasExt.tile(T_ASHLAR);
            case S_TRACERY -> MarshintineAtlasExt.tile(T_TRACERY);
            case S_SLATE -> MarshintineAtlasExt.tile(T_SLATE);
            case S_RED -> MarshintineAtlasExt.tile(T_RED);
            case S_VIOLET -> MarshintineAtlasExt.tile(T_VIOLET);
            case S_AMBER -> MarshintineAtlasExt.tile(T_AMBER);
            case S_FLOOR -> MarshintineAtlasExt.tile(dir <= 1 ? T_FLOOR : T_ASHLAR);
            case S_CRACKED -> MarshintineAtlasExt.tile(T_CRACKED);
            default -> null;
        };
    }

    public static int dropFor(int meta) { return ours(meta) ? CATHEDRAL_STONE + (meta - S_ASHLAR) : 0; }

    // packed block: (id << 8) | meta; KEEP leaves the chunk alone
    static final int KEEP = -1, AIR = 0;
    static int st(int meta) { return (STONE_HOST << 8) | meta; }
    static final int A = st(S_ASHLAR), T = st(S_TRACERY), SL = st(S_SLATE), FL = st(S_FLOOR), CA = st(S_CRACKED);
    static final int HS = st(MarshintineOldKeeps.S_HOLLOWSTONE), MOULD = st(MarshintineHollowBiomes.S_MOULD), BONE = st(MarshintineHollowRuins.S_BONE),
            GLO = st(MarshintineHollowRuins.S_GLOAMITE), ROOTS = st(MarshintineHollowDepths.S_ROOTS), MOSS = st(MarshintineHollowDepths.S_GLOWMOSS),
            BASALT = st(MarshintineStates114.S_BASALT), CHEST = MarshintineOldKeeps.CHEST << 8;
    static final int[] GLASS = {st(S_RED), st(S_VIOLET), st(S_AMBER)};

    // ---- where it is --------------------------------------------------------------------------------------------------
    /** The cathedral: the middle of the west door's threshold (floor at y), and which way the nave runs (0..3). */
    public record Site(int x, int y, int z, int rot) {}

    private static long cachedSeed = Long.MIN_VALUE; private static Site cachedSite;

    public static Site site(long seed) {
        if (seed == cachedSeed && cachedSite != null) return cachedSite;
        long h = MarshintineOldKeeps.hash(seed, 0xCA7, 0xED2, 0x4A11);
        double ang = (h & 0xFFFF) / 65536.0 * Math.PI * 2;
        int dist = 480 + (int) ((h >>> 16) % 100);
        int y = 70 + (int) ((h >>> 24) % 12);
        Site s = new Site((int) Math.round(Math.cos(ang) * dist), y, (int) Math.round(Math.sin(ang) * dist), (int) ((h >>> 32) & 3));
        cachedSeed = seed; cachedSite = s;
        return s;
    }

    /** How far the rock and everything on it reach from the site, in blocks (for keeping isles and ships away). */
    public static final int REACH = 112;

    /** True when (x, z) is within {@code margin} of the cathedral's grounds (and the cathedral is in this realm). */
    public static boolean near(long seed, double x, double z, double margin) {
        if (!active()) return false;
        Site s = site(seed);
        return Math.hypot(x - s.x(), z - s.z()) < REACH + margin;
    }

    /** World (x, z) to the cathedral's own (u along the nave towards the altar, v across). */
    static int u(Site s, int x, int z) { int dx = x - s.x(), dz = z - s.z(); return switch (s.rot()) { case 1 -> dz; case 2 -> -dx; case 3 -> -dz; default -> dx; }; }
    static int v(Site s, int x, int z) { int dx = x - s.x(), dz = z - s.z(); return switch (s.rot()) { case 1 -> -dx; case 2 -> -dz; case 3 -> dx; default -> dz; }; }
    /** The cathedral's (u, v) back to world x and z. */
    static int wx(Site s, int u, int v) { return s.x() + switch (s.rot()) { case 1 -> -v; case 2 -> -u; case 3 -> v; default -> u; }; }
    static int wz(Site s, int u, int v) { return s.z() + switch (s.rot()) { case 1 -> u; case 2 -> -v; case 3 -> -u; default -> v; }; }

    // ---- writing a chunk ----------------------------------------------------------------------------------------------
    static final int TOP = 140, ROCK_DEPTH = 64;

    /** Writes the cathedral's share of a Hollow chunk (called last in {@link MarshintineHollowBiomes#generate}). */
    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        Site s = site(seed);
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (Math.abs(x0 + 8 - s.x()) > REACH + 12 || Math.abs(z0 + 8 - s.z()) > REACH + 12) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz, u = u(s, x, z), v = v(s, x, z);
            int bottom = rockBottom(seed, u, v);
            if (bottom == Integer.MAX_VALUE) continue;
            for (int y = bottom - rootLength(seed, u, v); y < bottom; y++) { c.set(lx, s.y() + y, lz, (byte) (ROOTS >>> 8)); c.setMeta(lx, s.y() + y, lz, ROOTS & 0xFF); }   // roots under the rock
            for (int y = bottom; y <= TOP; y++) {
                int b = blockAt(seed, u, v, y);
                if (b == KEEP) continue;
                c.set(lx, s.y() + y, lz, (byte) (b >>> 8));
                c.setMeta(lx, s.y() + y, lz, b & 0xFF);
            }
        }
        // the chests' loot (registered by the chunk that holds each chest)
        for (int[] ch : CHESTS) {
            int x = wx(s, ch[0], ch[1]), z = wz(s, ch[0], ch[1]);
            if (x >> 4 == c.cx && z >> 4 == c.cz) {
                String table = ch[3] == 1 ? "marshintine:hollow_cathedral_treasury" : "marshintine:hollow_cathedral_chest";
                MarshintineLootEngine.registerLootChest(x, s.y() + ch[2], z, MarshintineLootEngine.has(table) ? table : "marshintine:hollow_ruin_chest");
            }
        }
    }

    /** The chests: u, v, y, kind (0 altar and chapels, 1 the crypt treasury). */
    static final int[][] CHESTS = {{55, 0, 3, 0}, {46, 0, -10, 1}, {71, 0, 1, 0}, {-44, 15, 25, 0}};

    // ---- the rock ---------------------------------------------------------------------------------------------------------
    static double rockE(int u, int v) { double a = (u - 6) / 82.0, b = v / 54.0; return a * a + b * b; }

    /** Lowest y (relative to the floor) of a column of the rock, or MAX_VALUE outside it. */
    static int rockBottom(long seed, int u, int v) {
        double e = rockE(u, v), wob = (noise(seed, u, v, 13, 0xC01) - 0.5) * 0.16;
        if (e > 1 + wob) return Integer.MAX_VALUE;
        double t = 1 - Math.sqrt(Math.max(0, e / (1 + wob)));
        return -(4 + (int) Math.round(Math.pow(t, 0.55) * ROCK_DEPTH * (0.8 + 0.4 * noise(seed, u, v, 9, 0xC02))));
    }

    static double noise(long seed, double x, double z, double s, long salt) { return MarshintineHollowBiomes.noise(seed, x, z, s, salt); }
    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }
    static long hash3(long seed, int u, int v, int y, long salt) { return hash(seed, u, v * 4096L + y, salt); }

    /** 3D value noise in 0..1 from the hash lattice (for the ruin). */
    static double noise3(long seed, double x, double y, double z, double s, long salt) {
        double fx = x / s, fy = y / s, fz = z / s;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), iz = (int) Math.floor(fz);
        double tx = fx - ix, ty = fy - iy, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx); ty = ty * ty * (3 - 2 * ty); tz = tz * tz * (3 - 2 * tz);
        double r = 0;
        for (int k = 0; k < 8; k++) {
            int ax = ix + (k & 1), ay = iy + ((k >> 1) & 1), az = iz + ((k >> 2) & 1);
            double w = ((k & 1) == 0 ? 1 - tx : tx) * (((k >> 1) & 1) == 0 ? 1 - ty : ty) * (((k >> 2) & 1) == 0 ? 1 - tz : tz);
            r += w * ((hash(seed, ax, az * 8192L + ay, salt) & 0xFFFF) / 65535.0);
        }
        return r;
    }

    // ---- the block at a place ---------------------------------------------------------------------------------------------
    /**
     * The block at (u, v, y) in the cathedral's own coordinates (y relative to the nave floor): a packed block, AIR, or
     * KEEP. Ruin and rubble are applied on top of the whole building.
     */
    public static int blockAt(long seed, int u, int v, int y) {
        if (y <= 0) return below(seed, u, v, y);
        int b = building(seed, u, v, y);
        if (b != AIR && b != CHEST) {
            if (ruined(seed, u, v, y, b)) b = AIR;
            else if (b == A && (hash3(seed, u, v, y, 0xCA) % 9) == 0) b = CA;   // cracked stone here and there
        }
        if (b == AIR) {
            int r = rubble(seed, u, v);
            if (y <= r) return rubbleBlock(seed, u, v, y);
            if (y == r + 1 && inside(u, v) && (hash3(seed, u, v, y, 0xF0) % 23) == 0) return MOSS;
            int hang = hangingRoots(seed, u, v, y);
            if (hang != AIR) return hang;
        }
        return b;
    }

    /** Inside the walls (floor area of nave, aisles, transept, choir and apse). */
    static boolean inside(int u, int v) {
        int av = Math.abs(v);
        if (u >= -38 && u <= 51 && av <= 15) return true;
        if (u >= 19 && u <= 33 && av <= 30) return true;
        if (u > 51) { double r = Math.hypot(u - 52, v); return r <= 15 || chapel(u, v) <= 3.5; }
        return false;
    }

    /** Distance from the middle of the nearest radiating chapel. */
    static double chapel(int u, int v) {
        double best = 99;
        for (int k = -2; k <= 2; k++) {
            double a = k * Math.PI / 6;
            best = Math.min(best, Math.hypot(u - (52 + Math.cos(a) * 19), v - Math.sin(a) * 19));
        }
        return best;
    }

    // ---- below the floor: the rock, the crypt and its stairs ---------------------------------------------------------------
    static int below(long seed, int u, int v, int y) {
        int bottom = rockBottom(seed, u, v);
        if (bottom == Integer.MAX_VALUE || y < bottom) return KEEP;
        int av = Math.abs(v);
        // the crypt: under the crossing and choir
        if (u >= 19 && u <= 49 && av <= 10 && y >= -12) {
            if (y == -12) return FL;
            if (u == 19 || u == 49 || av == 10) {   // walls, with ossuary niches of bone
                if (av == 10 && u >= 31 && u <= 33 && y >= -11 && y <= -8) return AIR;   // the doorways from the stairs
                if (av == 10 && y == -9 && Math.floorMod(u, 6) == 0) return GLO;   // lamps in the wall niches
                return (av == 10 && (hash3(seed, u, v, y, 0xB0) % 3) == 0) ? BONE : A;
            }
            if (y == 0) return FL;                                     // the floor above
            int pu = Math.floorMod(u - 21, 4), pv = Math.floorMod(v, 4);
            if (pu == 0 && pv == 0 && y <= -2) return y == -2 ? T : A; // a grid of short pillars
            double du = Math.min(pu, 4 - pu) / 2.0, dv = Math.min(pv, 4 - pv) / 2.0;
            int ceil = -3 + (int) Math.round(2 * Math.min(du, dv));   // groin vaults: high in the middle of each bay, ribs low along the lines
            if (y >= ceil + 1) return y == ceil + 1 && (pu == 0 || pv == 0) ? T : A;
            if (y == ceil && pu == 2 && pv == 2) return GLO;                 // a lamp in the crown of every bay
            // sarcophagi along the sides; the treasury dais at the east end
            if (av >= 5 && av <= 7 && u >= 22 && u <= 46 && Math.floorMod(u - 22, 4) <= 2 && av != 7) {
                if (y == -11) return BONE;
                if (y == -10) return T;
            }
            if (u >= 45 && u <= 47 && av <= 2 && y == -11) return A;
            if (u == 46 && v == 0 && y == -10) return CHEST;
            return AIR;
        }
        // two stairs from the transept down to the crypt doors
        if (av >= 11 && av <= 12 && u >= 21 && u <= 33) {   // each step one down; the last level with the crypt floor
            int step = -(u - 21);
            if (y > step && y <= step + 4) return AIR;
            if (y == step) return A;
        }
        if (y == 0) return surface(seed, u, v);
        return (noise(seed, u * 1.0 + y, v, 7, 0xC03) > 0.72) ? BASALT : HS;
    }

    /** The top of the rock: the floors inside, a paved approach, the graveyard and mould elsewhere. */
    static int surface(long seed, int u, int v) {
        if (inside(u, v) || westFront(u, v)) return FL;
        int av = Math.abs(v);
        if (u < -51 && av <= 4) return (hash(seed, u, v, 0xA9) % 5) == 0 ? CA : A;   // the approach
        return MOULD;
    }

    static boolean westFront(int u, int v) { return u >= -51 && u <= -39 && Math.abs(v) <= 21; }

    // ---- the building ---------------------------------------------------------------------------------------------------
    static int building(long seed, int u, int v, int y) {
        int av = Math.abs(v);
        if (u >= -51 && u <= -39 && av <= 22) return westFront(seed, u, v, y);
        if (u >= -38 && u <= 17) return vessel(seed, u, av, y, phase(u + 35), bay(u + 35), true, v);
        if (u >= 18 && u <= 34) return transept(seed, u, v, y);
        if (u >= 35 && u <= 51) return vessel(seed, u, av, y, phase(u - 37), bay(u - 37) + 9, true, v);
        if (u > 51) return apse(seed, u, v, y);
        return graveyard(seed, u, v, y);
    }

    static int phase(int t) { int p = Math.floorMod(t, 7); return p > 3 ? p - 7 : p; }   // -3..3, piers at 0
    static int bay(int t) { return Math.floorDiv(t + 3, 7); }

    // heights
    static final int AISLE_TOP = 18, CLERESTORY_TOP = 36;
    /** Underside of the high vault at distance s from the axis (pointed: 42 on the axis, 37 at the walls). */
    static int vaultY(double s) { return 36 + (int) Math.round(6 * Math.pow(Math.max(0, 1 - s / 8.2), 0.6)); }
    /** The steep main roof. */
    static int roofY(double s) { return 54 - (int) Math.round(s * 1.75); }
    /** The aisles' lean-to roofs. */
    static int aisleRoofY(double s) { return 19 + (int) Math.round((16 - s) * 5 / 7.0); }

    /**
     * One cross-section of the nave or choir: s is the distance from the axis, ph the place in the bay (piers at 0),
     * aisles when true.
     */
    static int vessel(long seed, int u, int s, int y, int ph, int bay, boolean aisles, int v) {
        int aph = Math.abs(ph);
        double d = 3.5 - aph;   // 0.5 in the middle of a bay
        boolean pier = aph <= 1;
        // high vault and roof over the central vessel
        if (s <= 7) {
            int vy = vaultY(s), hi = Math.max(vy, vaultY(Math.max(0, s - 1)));
            if (y >= vy && y <= hi + 1) return pier && aph == 0 ? T : A;          // the shell, transverse ribs at the piers
            if (y == vy - 1 && Math.abs(d - (0.5 + s * 3.0 / 7)) < 0.5) return T;   // diagonal ribs, pier to the bay's middle
            int ry = roofY(s);
            if (y >= ry && y <= ry + 1) return SL;
            if (y > hi + 1 && y < ry) return AIR;                                 // the roof space
            // lamps hung in alternate bays
            if (aisles && s == 0 && aph == 3 && ph > 0 && Math.floorMod(bay, 2) == 0) { if (y == 28) return GLO; if (y > 28 && y < vy) return T; }
            if (u >= 36 && u <= 50 && (s == 5 || s == 6) && aph <= 3) {             // choir stalls
                if (y == 1) return T; if (y == 2 && s == 6) return T;
            }
            return AIR;
        }
        if (s <= 9) {   // the arcade, triforium and clerestory wall
            int ry = roofY(s);
            if (s == 9 && y == CLERESTORY_TOP + 1) return T;                       // the cornice
            if (y > CLERESTORY_TOP + 1) { if (s == 8 && y < ry) return A; if (y >= ry && y <= ry + 1) return SL; return AIR; }
            if (pier) {
                if (y == 1) return T;                                              // base
                if (y == 14 && s == 8) return T;                                   // capital
                if (y == 10 && s == 8 && aph == 0) return GLO;                      // a lamp on the pier
                return A;
            }
            if (y <= 14) {   // pointed arcade arch between piers
                double open = 11 + 4 * (1 - Math.pow(Math.min(1, (d - 0.5) / 1.5), 1.6));
                if (y < open) return AIR;
                return (y < open + 1) ? T : A;
            }
            if (y <= 18) return A;
            if (y <= 21) return (s == 8 && (Math.floorMod(u, 2) == 0) && y <= 20) ? AIR : (s == 9 ? A : T);   // triforium
            // clerestory: a two-light window in each bay
            if (s == 8 && d <= 1.5 && y >= 23 && y <= 33) {
                if (d > 1.0) return T;                                             // the frame
                if (y == 33 || y == 32 && d > 0.6) return T;                       // pointed head
                return windowGlass(seed, bay, s, y);
            }
            if (s == 9 && ph == 0 && y >= 33 && y <= 35) return A;               // where the flyer meets the wall
            return s == 8 ? A : (y <= aisleRoofY(9) + 1 ? A : AIR);
        }
        if (!aisles) return AIR;
        // the aisles
        if (s <= 15) {
            int ay = 14 + (int) Math.round(3 * Math.sin(Math.PI * (s - 9.5) / 6.5));
            if (y >= ay && y <= ay + 1) return A;                                  // aisle vault
            int ry = aisleRoofY(s);
            if (y >= ry && y <= ry + 1) return SL;
            if (pier && s == 15 && y < ay) return A;                               // wall shafts
            // flyer passes over the aisle roof
            int f = flyer(s, y, ph);
            if (f != AIR) return f;
            return AIR;
        }
        if (s == 16) {   // the outer aisle wall with its windows
            if (y > AISLE_TOP) { int f = flyer(s, y, ph); if (f != AIR) return f; return y <= aisleRoofY(s) + 1 && y >= aisleRoofY(s) ? SL : AIR; }
            if (!pier && d <= 1.5 && y >= 4 && y <= 14) {
                if (d > 1.0 || y == 14 || (y == 13 && d > 0.6)) return T;
                return windowGlass(seed, bay, s, y);
            }
            if (u <= -36 && !pier && Math.abs(d) <= 0.5 && y <= 6 && s == 16) return AIR;   // side doors near the west end
            return A;
        }
        // buttresses and their flying arches
        if (s <= 20 && pier) {
            if (s == 17 && y <= AISLE_TOP) return A;
            if (s >= 18 && y <= 30) return (y == 30 || y == 18 && s == 18) ? T : A;
            if (s == 19 && aph == 0 && y <= 38) return y >= 36 ? T : A;               // the pinnacle
            if (y >= 31 && y <= 33 && s >= 18 && aph <= 1 && (s == 19 || aph == 0)) return T;
        }
        int f = flyer(s, y, ph);
        return f;
    }

    /** The flying arch from a buttress pier (s 18, y 30) to the clerestory (s 9, y 34), one block wide. */
    static int flyer(int s, int y, int ph) {
        if (ph != 0 || s < 10 || s > 17) return AIR;
        double t = (17 - s) / 7.0;
        int top = 30 + (int) Math.round(t * 4);
        int under = top - 1 - (int) Math.round(Math.sin(Math.PI * (1 - t)) * 2);
        if (y == top) return A;
        if (y >= under && y < top) return T;
        return AIR;
    }

    static int windowGlass(long seed, int bay, int s, int y) {
        if ((hash(seed, bay * 31L + s, y, 0x61A55) % 4) == 0) return AIR;   // shattered panes
        int k = Math.floorMod(bay + (y / 5), 3);
        return GLASS[k];
    }

    // ---- the transept and crossing ----------------------------------------------------------------------------------------
    static int transept(long seed, int u, int v, int y) {
        int av = Math.abs(v);
        int s = Math.abs(u - 26);   // across the arms
        if (av <= 9) {
            // the crossing: four great piers, the high vault, and the tower above
            boolean cornerPier = s >= 7 && s <= 8 && av >= 7;
            if (cornerPier && y < CLERESTORY_TOP) return y == 1 || y == 14 ? T : A;
            int tower = crossingTower(seed, u - 26, v, y);
            if (tower != KEEP) return tower;
            if (av <= 7) return vessel(seed, u, av, y, 3, 4, false, v);
        }
        if (av > 32) return AIR;
        int ph = phase(av - 9), bay = bay(av - 9) + 20;
        if (av >= 31) return gable(seed, u, v, y, s);
        if (s <= 6) {   // inside the arms: vault and roof run across u
            int vy = vaultY(s), hi = Math.max(vy, vaultY(Math.max(0, s - 1)));
            if (y >= vy && y <= hi + 1) return Math.abs(ph) == 0 ? T : A;
            int ry = roofY(s);
            if (y >= ry && y <= ry + 1) return SL;
            return AIR;
        }
        if (s <= 8) {   // the arms' walls, tall windows in each bay
            int ry = roofY(s);
            if (y > CLERESTORY_TOP) { if (s == 7 && y < ry) return A; if (y >= ry && y <= ry + 1) return SL; return AIR; }
            double d = 3.5 - Math.abs(ph);
            if (s == 7 && Math.abs(ph) > 1 && d <= 1.5 && y >= 6 && y <= 31) {
                if (d > 1.0 || y == 31 || (y == 30 && d > 0.6) || y == 18) return T;   // frame, head and a transom
                return windowGlass(seed, bay, s, y);
            }
            return A;
        }
        if (s <= 11 && Math.abs(ph) <= 1 && av > 16) return y <= 30 - (s - 9) * 6 ? A : AIR;   // stepped buttresses
        return AIR;
    }

    /** A transept gable: wall to the roof line, a rose window and a portal. */
    static int gable(long seed, int u, int v, int y, int s) {
        if (s > 9) return (s <= 10 && y <= 40) ? A : AIR;   // corner buttresses
        int ry = roofY(s);
        if (y > ry + 1) return (s == 0 && y <= ry + 5) ? T : AIR;   // a cross-like finial
        if (Math.abs(v) == 32 && y >= ry) return SL;
        if (s <= 1 && y <= 7 && Math.abs(v) >= 31) return (y == 7) ? T : AIR;   // the portal
        if (Math.abs(v) == 31) {
            int rose = rose(seed, u - 26, y - 26, 6.5, 0x705);
            if (rose != KEEP) return rose;
        }
        return A;
    }

    /** A rose window of radius r centred on (a, b): tracery rings and spokes, glass between, gloamite at the heart. */
    static int rose(long seed, int a, int b, double r, long salt) {
        double d = Math.hypot(a, b);
        if (d > r + 0.6) return KEEP;
        if (d > r - 0.4) return T;
        if (d < 1.2) return GLO;
        if (Math.abs(d - r * 0.45) < 0.5) return T;
        double ang = Math.atan2(b, a), spokes = d < r * 0.45 ? 6 : (r > 6.8 ? 16 : 12);
        double frac = Math.abs(((ang / (2 * Math.PI) * spokes) % 1 + 1) % 1 - 0.5);   // 0.5 on a spoke, 0 between
        if (frac > 0.5 - 0.5 / Math.max(1, d) * spokes / (2 * Math.PI)) return T;
        if ((hash(seed, a, b, salt) % 6) == 0) return AIR;   // a few panes gone
        int sector = (int) Math.floor((ang + Math.PI) / (2 * Math.PI) * spokes);
        return d < r * 0.45 ? GLASS[2] : GLASS[Math.floorMod(sector, 2)];
    }

    /** The crossing tower (a, b from the crossing's middle) above the roof, its spire snapped part way up. */
    static int crossingTower(long seed, int a, int b, int y) {
        int m = Math.max(Math.abs(a), Math.abs(b));
        if (y < 44 || m > 9) return KEEP;
        if (y <= 72) {
            if (m == 9 && Math.abs(a) == 9 && Math.abs(b) == 9) return y >= 70 ? T : A;   // corner pinnacles
            if (m == 8) {
                boolean belfry = y >= 60 && y <= 68 && Math.min(Math.abs(a), Math.abs(b)) % 4 == 2;
                if (belfry) return y == 68 ? T : AIR;
                return y == 72 ? T : A;
            }
            if (m < 8 && y == 72) return A;
            return m <= 8 ? AIR : KEEP;
        }
        double h = 7.5 * (1 - (y - 73) / 47.0);
        if (h <= 0) return KEEP;
        double oct = Math.max(m, (Math.abs(a) + Math.abs(b)) * 0.7071);
        int snap = 92 + (int) (hash(seed, a, b, 0x5A) % 5);   // the spire is broken off
        if (y > snap) return KEEP;
        if (oct <= h && oct > h - 1.2) return (y % 12 == 0) ? T : SL;
        return oct <= h ? AIR : KEEP;
    }

    // ---- the apse -----------------------------------------------------------------------------------------------------------
    static int apse(long seed, int u, int v, int y) {
        double r = Math.hypot(u - 52, v);
        double ch = chapel(u, v);
        double ang = Math.atan2(v, u - 52);
        int s = (int) Math.round(r);
        if (s <= 16) {
            // piers round the apse every 30 degrees; the place in the bay comes from the angle
            double t = ang / (Math.PI / 6);
            int ph = (int) Math.round((t - Math.floor(t + 0.5)) * 7);
            if (u == 55 && v == 0 && y == 3) return CHEST;
            if (s <= 7 && u >= 52 && u <= 55 && Math.abs(v) <= 4) {   // the high altar on its dais
                if (y == 1) return A;
                if (y == 2 && r <= 4.2) return A;
                if (y == 3 && u == 53 && Math.abs(v) <= 2) return T;
                if (y == 4 && u == 53 && Math.abs(v) == 2) return GLO;
            }
            int b = vessel(seed, u, s, y, ph, (int) Math.floor(t + 0.5) + 30, true, v);
            if (s == 16 && ch <= 4.5 && y <= 12) return ch <= 3.5 ? AIR : b;   // openings into the chapels
            return b;
        }
        if (ch <= 4.5) {   // the radiating chapels: a ring wall, windows, a half dome
            int cs = (int) Math.round(ch);
            int dome = 12 + (int) Math.round(Math.sqrt(Math.max(0, 20 - ch * ch)));
            if (cs >= 4) {
                if (y <= 12) return (y >= 4 && y <= 10 && (hash(seed, u, v, 0xC4) & 1) == 0) ? GLASS[Math.floorMod(u + v, 3)] : A;
                if (y <= 14) return SL;
                return AIR;
            }
            if (y >= dome && y <= dome + 1) return SL;
            if (y == 1 && u == 71 && v == 0) return CHEST;   // the axial chapel's chest
            return AIR;
        }
        return graveyard(seed, u, v, y);
    }

    // ---- the west front -------------------------------------------------------------------------------------------------------
    static int westFront(long seed, int u, int v, int y) {
        int av = Math.abs(v);
        if (av >= 9) return tower(seed, u + 45, av - 15, y, v < 0);
        // the facade between the towers: three layers deep (u -41..-39)
        if (u < -41) return AIR;
        int k = u + 41;   // 0 outer .. 2 inner
        int ry = roofY(av);
        if (y > ry + 1) return (av == 0 && y <= ry + 6) ? T : AIR;
        if (y >= ry && k == 2) return SL;
        // the portal: stepped archivolts narrowing inwards
        int hw = 3 - k;
        double archTop = 6 + 4 * (1 - Math.pow(Math.min(1.0, av / (hw + 0.6)), 1.5));
        if (av <= hw && y < archTop) return (k == 2 && y >= 7) ? T : AIR;     // the tympanum fills the inner arch above the door
        if (av <= hw + 1 && y < archTop + 1) return T;                          // archivolt mouldings
        // the gallery of niches
        if (y >= 15 && y <= 17 && k == 0 && av % 2 == 1) return AIR;
        if (y == 14 || y == 18) return T;
        // the great rose
        double d = Math.hypot(v, y - 28);
        if (d <= 7.6) {
            if (k < 2) return AIR;
            int r = rose(seed, v, y - 28, 7, 0x7E57);
            if (r != KEEP) return r;
        }
        if (av == 8 && y > 30 && y <= 46) return y >= 44 ? T : A;   // pinnacles at the facade's edges
        return A;
    }

    /** A west tower (a along the nave from its middle, b across): 13 by 13, buttressed corners, belfry, spire. */
    static int tower(long seed, int a, int b, int y, boolean north) {
        int m = Math.max(Math.abs(a), Math.abs(b)), n = Math.min(Math.abs(a), Math.abs(b));
        if (m > 7) return AIR;
        if (y <= 80) {
            if (m == 7) return (n >= 5 && y <= 72 - (n - 5) * 10) ? A : AIR;   // corner buttresses stepping in
            if (m >= 5) {
                boolean slit = m == 6 && n <= 1 && ((y >= 20 && y <= 30) || (y >= 34 && y <= 46));
                boolean belfry = m == 6 && n <= 3 && n != 2 && y >= 58 && y <= 74;
                if (belfry) return (y == 74 || n == 0 && y >= 71 || y == 66 && n == 3) ? T : AIR;
                if (slit) return (y == 30 || y == 46) ? T : AIR;
                if (a == -6 && n <= 1 && y <= 5) return AIR;   // the west doors of the towers
                return (y == 80 || y == 24 || y == 52) ? T : A;
            }
            if (y == 24 || y == 52) return A;   // floors inside
            if (!north && a == 1 && b == 0 && y == 25) return CHEST;   // the south tower's first floor chest
            return AIR;
        }
        if (y <= 82 && m >= 6) return (y == 82 && (a + b) % 2 == 0) ? AIR : T;   // battlements
        if (y <= 88 && m == 7 && n == 7) return y >= 86 ? T : A;                 // corner pinnacles round the spire's foot
        double h = 5.5 * (1 - (y - 83) / 56.0);   // a slender octagonal spire
        if (h <= 0) return AIR;
        double oct = Math.max(m, (Math.abs(a) + Math.abs(b)) * 0.7071);
        if (north && y > 100 + (int) (hash(seed, a, b, 0x9) % 5)) return AIR;   // the north spire has fallen
        if (oct <= h && oct > h - 1.2) return (y % 12 == 0) ? T : SL;
        return AIR;
    }

    // ---- the grounds ------------------------------------------------------------------------------------------------------------
    static int graveyard(long seed, int u, int v, int y) {
        int av = Math.abs(v);
        if (y > 3) return AIR;
        if (v > 22 && v < 44 && u > -30 && u < 44 && Math.floorMod(u, 4) == 0 && Math.floorMod(v, 5) == 0) {
            long h = hash(seed, u, v, 0x6EA7E);
            if (h % 5 == 0) return y == 1 ? BONE : AIR;   // a toppled stone, bones showing
            if (y == 1) return A;
            if (y == 2) return h % 3 == 0 ? T : A;
            return AIR;
        }
        if (u < -51 && av == 5 && Math.floorMod(u, 6) == 0 && y <= 3) return y == 3 ? GLO : A;   // lamp posts on the approach
        return AIR;
    }

    // ---- ruin ---------------------------------------------------------------------------------------------------------------------
    /** Whether a block of the building has fallen. */
    static boolean ruined(long seed, int u, int v, int y, int b) {
        if (y <= 2) return false;
        // the great collapse over the nave: vault and roof gone in a crater
        double cu = -12, cv = 2, dc = Math.hypot((u - cu) / 1.3, v - cv);
        if (dc < 10 + 4 * noise(seed, u, v, 5, 0x1A) && y >= 33 && Math.abs(v) <= 12) return true;
        // the north aisle's roof and part of its wall
        if (v <= -10 && v >= -17 && u >= 0 && u <= 13 && y >= 9 + (int) (noise(seed, u, y, 4, 0x1B) * 8)) return true;
        // weathering everywhere: more the higher it is
        double n = noise3(seed, u, y, v, 4, 0x1C);
        double thresh = 0.86 - 0.12 * Math.min(1, y / 90.0);   // a few percent low down, more towards the tops
        return n > thresh && b != GLO;
    }

    /** Height of the rubble on the floor here (0 for none). */
    static int rubble(long seed, int u, int v) {
        if (!inside(u, v)) return 0;
        double dc = Math.hypot((u + 12) / 1.3, v - 2), dn = (v <= -9 && u >= -2 && u <= 15) ? 1 : 0;
        double heap = Math.max(0, 1 - dc / 12.0) * 5 + dn * 2.5;
        heap += (noise(seed, u, v, 3, 0x2B) - 0.55) * 3;
        return Math.max(0, (int) Math.round(heap));
    }

    static int rubbleBlock(long seed, int u, int v, int y) {
        long h = hash3(seed, u, v, y, 0x2C) % 10;
        return h < 4 ? CA : h < 7 ? A : h < 9 ? SL : T;
    }

    /** Roots hanging from the underside of the rock, and from the high vault in a few places. */
    static int hangingRoots(long seed, int u, int v, int y) {
        if (y > 0 && inside(u, v) && Math.abs(v) <= 7) {
            int vy = vaultY(Math.abs(v));
            long h = hash(seed, u, v, 0x400);
            if (h % 41 == 0 && y >= vy - 1 - (int) (h >>> 8) % 5 && y < vy) return ROOTS;
        }
        return AIR;
    }

    /** Roots under the rock (written by {@link #apply} below each column). */
    static int rootLength(long seed, int u, int v) { long h = hash(seed, u, v, 0x401); return h % 9 == 0 ? 3 + (int) ((h >>> 8) % 12) : 0; }

    // ---- v0.1.38: the Vesper Wraith, warden of the crypt --------------------------------------------------------------------
    /** The crypt's guardian: mob kind 28, its defeat kept in bit 8 of the realm's boss mask. */
    public static final int WRAITH = 28, WRAITH_BIT = 8, MAX_RISEN = 4;

    /** Where the Wraith rises: the middle of the crypt, between the sarcophagi (world x, y, z). */
    public static double[] wraithSpawn(long seed) { Site s = site(seed); return new double[]{wx(s, 35, 2) + 0.5, s.y() - 11, wz(s, 35, 2) + 0.5}; }   // mid-bay, clear of the pillars

    /** True when (x, y, z) is in the crypt near the treasury, where the Wraith wakes. */
    public static boolean nearTreasury(long seed, double x, double y, double z) {
        if (!active()) return false;
        Site s = site(seed);
        return Math.hypot(wx(s, 46, 0) + 0.5 - x, wz(s, 46, 0) + 0.5 - z) < 14 && y < s.y() - 1 && y > s.y() - 14;
    }

    /** True when (x, z) is under the crypt's roof (for the dead it calls up). */
    public static boolean inCrypt(long seed, double x, double y, double z) {
        if (!active()) return false;
        Site s = site(seed);
        int u = u(s, (int) Math.floor(x), (int) Math.floor(z)), v = v(s, (int) Math.floor(x), (int) Math.floor(z));
        return u >= 20 && u <= 48 && Math.abs(v) <= 9 && y < s.y() && y > s.y() - 13;
    }

    // ---- v0.1.37: finding it -----------------------------------------------------------------------------------------------------
    /** How far the bell carries. */
    public static final double BELL_REACH = 420;

    /** Volume (0..1) of the cathedral bell heard at a distance d: nothing past BELL_REACH, full beside it. */
    public static double bellVolume(double d) { return d >= BELL_REACH ? 0 : Math.pow(1 - d / BELL_REACH, 1.6); }

    /** Distance from (x, z) to the cathedral's crossing, or infinity when this realm has none. */
    public static double distance(long seed, double x, double z) {
        if (!active()) return Double.POSITIVE_INFINITY;
        Site s = site(seed);
        return Math.hypot(wx(s, 26, 0) + 0.5 - x, wz(s, 26, 0) + 0.5 - z);
    }

    /** Whether (x, z) is on the cathedral's grounds (for its music and its discovery). */
    public static boolean onGrounds(long seed, double x, double z) { return distance(seed, x, z) < 75; }

    /** What a Wayfinder says in the Hollow: the way to the cathedral. */
    public static String wayfinderText(long seed, double x, double y, double z) {
        double d = distance(seed, x, z);
        if (Double.isInfinite(d)) return "THE WAYFINDER SPINS IDLY: NO KEEP LIES IN THIS PLACE";
        Site s = site(seed);
        if (d < 40) return "THE WAYFINDER TREMBLES: YOU STAND IN THE SHADOW OF THE HOLLOW CATHEDRAL";
        double dx = wx(s, 26, 0) + 0.5 - x, dz = wz(s, 26, 0) + 0.5 - z;
        String[] dirs = {"NORTH", "NORTH-EAST", "EAST", "SOUTH-EAST", "SOUTH", "SOUTH-WEST", "WEST", "NORTH-WEST"};
        int i = (int) Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45.0), 8);
        int up = (int) Math.round(s.y() - y);
        return "HOLLOW CATHEDRAL: " + (int) Math.round(d) + " BLOCKS " + dirs[i] + (up > 2 ? ", " + up + " UP" : up < -2 ? ", " + (-up) + " DOWN" : "");
    }

    // ---- recipes ----------------------------------------------------------------------------------------------------------------
    public static int[] recipe(int[] p, int h, int w) {
        int VOIDGLASS = MarshintineHollowDepths.VOIDGLASS;
        if (h == 2 && w == 2 && all(p, MarshintineHollowRuins.HOLLOW_BRICK)) return new int[]{CATHEDRAL_STONE, 4};   // four hollow bricks, dressed
        if (h == 2 && w == 2 && all(p, CATHEDRAL_STONE)) return new int[]{CARVED_TRACERY, 4};
        if (h == 2 && w == 2 && p[0] == CATHEDRAL_STONE && p[3] == CATHEDRAL_STONE && p[1] == MarshintineHollowRuins.BONE_BLOCK && p[2] == MarshintineHollowRuins.BONE_BLOCK) return new int[]{CATHEDRAL_FLOOR, 4};
        if (h == 1 && w == 3 && all(p, MarshintineOldKeeps.SLATE)) return new int[]{SLATE_TILES, 6};
        if (h == 2 && w == 1 && p[0] == VOIDGLASS && p[1] == MarshintineItemRegistry.ROSE_DUST) return new int[]{CRIMSON_WINDOW, 2};
        if (h == 2 && w == 1 && p[0] == VOIDGLASS && p[1] == MarshintineHollowRuins.GLOAMITE_SHARD) return new int[]{AMBER_WINDOW, 2};
        if (h == 2 && w == 1 && p[0] == VOIDGLASS && p[1] == VOIDGLASS) return new int[]{VIOLET_WINDOW, 2};
        return null;
    }

    static boolean all(int[] p, int id) { for (int x : p) if (x != id) return false; return p.length > 0; }

    // ---- art ----------------------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) { int[] t = MarshintineAtlasExt.tile(i); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i)); }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i * 7), c;
            switch (i) {
                case T_ASHLAR, T_CRACKED -> {   // pale dressed stone in long courses with thin dark joints
                    c = shade(0xFFB4AEA2, 0.86f + g / 150f);
                    int course = y / 8, off = course % 2 == 0 ? 0 : 6;
                    if (y % 8 == 7 || (x + off) % 12 == 11) c = shade(0xFF6E6860, 1f);
                    else if (y % 8 == 0) c = shade(c, 1.08f);
                    if (i == T_CRACKED) {   // a crack wandering down the face, a chipped corner
                        int cx = 7 + (int) Math.round(Math.sin(y * 0.7) * 2.5) + (y > 9 ? 2 : 0);
                        if (x == cx || (y % 5 == 0 && x == cx + 1)) c = 0xFF4A4640;
                        if (x + y < 4) c = shade(c, 0.7f);
                    }
                }
                case T_TRACERY -> {   // a carved quatrefoil in a square panel
                    c = shade(0xFFBCB6AA, 0.88f + g / 160f);
                    double dx = x - 7.5, dy = y - 7.5;
                    double lobe = Math.min(Math.min(Math.hypot(dx - 3, dy), Math.hypot(dx + 3, dy)), Math.min(Math.hypot(dx, dy - 3), Math.hypot(dx, dy + 3)));
                    if (Math.abs(lobe - 3) < 0.7) c = shade(0xFF5E5850, 1f);
                    else if (lobe < 2.3) c = shade(c, 0.72f);
                    if (x == 0 || y == 0) c = shade(c, 1.12f);
                    if (x == 15 || y == 15) c = shade(0xFF6E6860, 1f);
                }
                case T_SLATE -> {   // overlapping fish-scale slates
                    int row = y / 4, off = row % 2 == 0 ? 0 : 2, sx = Math.floorMod(x + off, 4);
                    double e = Math.hypot(sx - 1.5, (y % 4) - 0.2);
                    c = shade(0xFF3C4250, 0.82f + g / 140f + row * 0.02f);
                    if (e > 2.1 || (y % 4) == 3 && sx != 1 && sx != 2) c = shade(0xFF22262E, 1f);
                }
                case T_RED, T_VIOLET, T_AMBER -> {   // stained glass in lead cames: small diamond quarries, one pane lit
                    int base = i == T_RED ? 0xFFB02A30 : i == T_VIOLET ? 0xFF6C46B8 : 0xFFE0A030;
                    int quarry = Math.floorMod((x + y) / 4 + (x - y + 16) / 4, 3);
                    c = shade(base, 0.8f + quarry * 0.14f + g / 300f);
                    if ((x + y) % 4 == 0 || (x - y + 16) % 4 == 0) c = 0xFF1E1A1C;   // the lead
                    if (x == 0 || y == 0 || x == 15 || y == 15) c = 0xFF2A2626;
                    if (grain(x, y, i * 13) > 29 && c != 0xFF1E1A1C) c = shade(base, 1.45f);
                }
                case T_FLOOR -> {   // pale and dark marble squares, set diagonally
                    boolean dark = ((x + y) / 8 + (x - y + 16) / 8) % 2 == 0;
                    c = shade(dark ? 0xFF4A4448 : 0xFFD8D2C8, 0.9f + g / 200f);
                    if ((x + y) % 8 == 0 || (x - y + 16) % 8 == 0) c = shade(0xFF8A8078, 1f);
                    if (grain(x, y, 91) > 30) c = shade(c, dark ? 1.4f : 0.86f);   // veining
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        int tile = FIRST_TILE + (id - FIRST_ITEM);
        if (id == CATHEDRAL_FLOOR) MarshintineAtlasExt.cube(t, terrain16(T_FLOOR), terrain16(T_ASHLAR));
        else if (id >= FIRST_ITEM && id <= LAST_ITEM) MarshintineAtlasExt.cube(t, terrain16(tile), terrain16(tile));
        return t;
    }
}
