package xyz.etworks.marshintine;

/**
 * Alpha v0.1.48: the Drowned Capital. Once in every realm, across the Hollow from the cathedral, a whole city lies
 * ruined on a vast broken plinth of rock about three hundred blocks across: a grid of paved streets and avenues,
 * houses of one to four storeys standing roofless and broken, rubble in the lanes, dry fountains in the squares, a
 * city wall with towers and four gates, and at the middle the palace, a great keep with four round towers and a spire
 * on a stepped platform. Three rifts have split the plinth into plates; the streets cross them on stone bridges.
 *
 * <p>Everything here is a pure function of the realm seed and the place ({@link #blockAt}), so a chunk can write its
 * share alone. Our own design, built from the Hollow's existing blocks. Realms from {@link #GEN_VERSION} on.
 */
public final class MarshintineCapital {
    private MarshintineCapital() {}

    public static final int GEN_VERSION = 128;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }
    static boolean active() { return on(MarshintineTerrainGen.active); }
    /** v0.1.50: chests, the throne and the treasury, from this generation version on (older capitals stay as they were). */
    public static final int LOOT_VERSION = 129;
    static boolean loot() { MarshintineWorldgenSettings g = MarshintineTerrainGen.active; return g != null && g.genVersion >= LOOT_VERSION; }
    static final int[] CHEST_BLOCK = {MarshintineOldKeeps.CHEST, 0};

    public static final int R = 150, REACH = 172, PALACE_R = 34, BLOCK = 16, STREET = 4;
    static final int SH = MarshintineStates114.STONE_HOST;
    static final int BRICK = MarshintineHollowRuins.S_BRICK, CRACKED = MarshintineHollowRuins.S_CRACKED, GLOAM = MarshintineHollowRuins.S_GLOAMITE,
            ASHLAR = MarshintineHollowCathedral.S_ASHLAR, SLATE = MarshintineHollowCathedral.S_SLATE, FLOOR = MarshintineHollowCathedral.S_FLOOR,
            HSTONE = MarshintineOldKeeps.S_HOLLOWSTONE, ROOTS = MarshintineHollowDepths.S_ROOTS, BONE = MarshintineHollowRuins.S_BONE;

    public record Site(int x, int y, int z, int rot, double[] rifts) {}

    static long cachedSeed = Long.MIN_VALUE; static Site cachedSite;

    /** The capital's middle: across the Hollow from the cathedral, 330..420 blocks out. */
    public static Site site(long seed) {
        if (seed == cachedSeed && cachedSite != null) return cachedSite;
        MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(seed);
        long h = MarshintineOldKeeps.hash(seed, 0xCA9, 0x1A1, 0xC0DE);
        double ang = Math.atan2(c.z(), c.x()) + Math.PI + (Math.floorMod(h, 1000L) / 1000.0 - 0.5) * 1.4;
        int dist = 330 + (int) Math.floorMod(h >>> 12, 90L);
        int y = 62 + (int) Math.floorMod(h >>> 24, 8L);
        double[] rifts = new double[3];
        for (int i = 0; i < 3; i++) rifts[i] = i * Math.PI * 2 / 3 + 0.7 + (Math.floorMod(h >>> (32 + i * 8), 100L) / 100.0 - 0.5) * 0.7;
        Site s = new Site((int) Math.round(Math.cos(ang) * dist), y, (int) Math.round(Math.sin(ang) * dist), (int) Math.floorMod(h >>> 60, 4L), rifts);
        cachedSeed = seed; cachedSite = s;
        return s;
    }

    /** True when (x, z) is within margin of the capital's plinth (and the capital is in this realm). */
    public static boolean near(long seed, double x, double z, double margin) {
        if (!active()) return false;
        Site s = site(seed);
        return Math.hypot(x - s.x(), z - s.z()) < REACH + margin;
    }

    static int u(Site s, int x, int z) { int dx = x - s.x(), dz = z - s.z(); return switch (s.rot()) { case 1 -> dz; case 2 -> -dx; case 3 -> -dz; default -> dx; }; }
    static int v(Site s, int x, int z) { int dx = x - s.x(), dz = z - s.z(); return switch (s.rot()) { case 1 -> -dx; case 2 -> -dz; case 3 -> dx; default -> dz; }; }
    public static int wx(Site s, int u, int v) { return s.x() + switch (s.rot()) { case 1 -> -v; case 2 -> -u; case 3 -> v; default -> u; }; }
    public static int wz(Site s, int u, int v) { return s.z() + switch (s.rot()) { case 1 -> u; case 2 -> -v; case 3 -> -u; default -> v; }; }

    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }
    static double noise(long seed, double x, double z, double s, long salt) { return MarshintineHollowBiomes.noise(seed, x, z, s, salt); }
    static double noise3(long seed, double x, double y, double z, double s) {
        double a = noise(seed, x + y * 0.61, z - y * 0.37, s, 0xCA91), b = noise(seed, x - y * 0.43, z + y * 0.71, s * 1.3, 0xCA92);
        return (a + b) * 0.5;
    }

    // ---- the plinth --------------------------------------------------------------------------------------------------------
    /** Angular distance (in blocks along the circle) from the nearest rift, at radius hd. */
    static double riftDist(Site s, double u, double v, double hd) {
        double a = Math.atan2(v, u), best = 1e9;
        for (double r : s.rifts()) { double d = Math.abs(Math.atan2(Math.sin(a - r), Math.cos(a - r))) * hd; best = Math.min(best, d); }
        return best;
    }

    /** Is (u, v) part of the plinth's top (false over the void, outside the edge or in a rift)? */
    static boolean plinth(long seed, Site s, int u, int v) {
        double hd = Math.hypot(u, v);
        double edge = R + (noise(seed, u, v, 13, 0xCAE) - 0.5) * 22;
        if (hd > edge) return false;
        if (hd > PALACE_R + 12) {
            double w = 2.6 + noise(seed, u, v, 6, 0xCAF) * 2.4;
            if (riftDist(s, u, v, hd) < w) return false;
        }
        return true;
    }

    /** Bottom of the plinth under (u, v): an inverted cone of rock, ragged. */
    static int plinthBottom(long seed, Site s, int u, int v) {
        double hd = Math.hypot(u, v);
        double t = Math.max(0, 1 - hd / (R + 10));
        return s.y() - 4 - (int) (t * t * 70) - (int) (noise(seed, u, v, 9, 0xCB0) * 8);
    }

    // ---- the city plan -----------------------------------------------------------------------------------------------------
    static boolean avenue(int u, int v) { return Math.abs(u) <= 3 || Math.abs(v) <= 3; }
    static boolean street(int u, int v) { return avenue(u, v) || Math.floorMod(u, BLOCK) < STREET || Math.floorMod(v, BLOCK) < STREET; }

    /** A city block's building: footprint [u0..u1] x [v0..v1] in the block, floors (0 = a square), kind. */
    record House(int u0, int u1, int v0, int v1, int floors, int kind) {}

    static House house(long seed, int bu, int bv) {
        long h = hash(seed, bu, bv, 0xCA40);
        int bx = bu * BLOCK + STREET, bz = bv * BLOCK + STREET, span = BLOCK - STREET;
        double hd = Math.hypot(bx + span / 2.0, bz + span / 2.0);
        if (hd < PALACE_R + 8 || hd > R - 16) return null;
        int roll = (int) Math.floorMod(h, 100L);
        if (roll < 9) return new House(bx, bx + span - 1, bz, bz + span - 1, 0, 1);   // a square with a fountain
        if (roll < 14) return null;   // an empty lot
        int w = 6 + (int) Math.floorMod(h >>> 8, 5L), d = 6 + (int) Math.floorMod(h >>> 12, 5L);
        int ou = (int) Math.floorMod(h >>> 16, (long) (span - w + 1)), ov = (int) Math.floorMod(h >>> 20, (long) (span - d + 1));
        double centre = 1 - hd / R;   // taller towards the palace
        int floors = 1 + (int) Math.floorMod(h >>> 24, 2L) + (int) Math.round(centre * 2.4);
        int kind = (int) Math.floorMod(h >>> 30, 3L);   // 0 brick, 1 (unused here), 2 ashlar townhouse
        if (kind == 1) kind = 0;
        return new House(bx + ou, bx + ou + w - 1, bz + ov, bz + ov + d - 1, Math.min(4, floors), kind);
    }

    static final int STOREY = 5;

    // ---- one block ----------------------------------------------------------------------------------------------------------
    /** What stands at the capital's own (u, v) and height y: {id, meta}, or null for nothing of ours (leave as is). AIR is {0, 0}. */
    static int[] blockAt(long seed, Site s, int u, int v, int y) {
        boolean ground = plinth(seed, s, u, v);
        return blockAt(seed, s, u, v, y, ground, ground ? plinthBottom(seed, s, u, v) : 0, Math.hypot(u, v));
    }

    /** v0.1.49: the same, with the column's plinth test, underside and radius worked out once by the caller. */
    static int[] blockAt(long seed, Site s, int u, int v, int y, boolean ground, int bottom, double hd) {
        int top = s.y();
        if (y <= top) {
            if (!ground) {
                // a stone bridge where a street crosses a rift
                if (street(u, v) && hd < R - 12 && hd > PALACE_R && y >= top - 1 && riftDist(s, u, v, hd) < 9) return st(Math.abs(u) <= 3 || Math.abs(v) <= 3 ? ASHLAR : BRICK);
                return null;
            }
            if (y < bottom) return null;
            if (y == top) return surface(seed, u, v, hd);
            return st(y > top - 3 && ((u * 31 + v * 17 + y) & 7) == 0 ? CRACKED : HSTONE);
        }
        if (!ground) {
            if (street(u, v) && hd < R - 12 && hd > PALACE_R && y == top + 1 && riftDist(s, u, v, hd) < 9 && (Math.floorMod(u, BLOCK) == 0 || Math.floorMod(v, BLOCK) == 0 || Math.floorMod(u, BLOCK) == STREET - 1 || Math.floorMod(v, BLOCK) == STREET - 1) && !avenue(u, v)) return st(BRICK);   // parapet
            return null;
        }
        int dy = y - top;
        if (hd < PALACE_R + 4) return palace(seed, s, u, v, dy, hd);
        if (hd >= R - 16 && hd <= R - 12) return wall(seed, s, u, v, dy, hd);
        if (hd > R - 12) return dy <= 1 && ((u * 7 + v * 13) & 15) == 0 ? st(CRACKED) : null;
        if (street(u, v)) {
            if (dy == 1) { long r = hash(seed, u, v, 0xCA41); if (Math.floorMod(r, 100L) < 3) return st(CRACKED); if (Math.floorMod(r, 1000L) < 4) return st(BONE); }   // rubble in the lanes
            return null;
        }
        int bu = Math.floorDiv(u, BLOCK), bv = Math.floorDiv(v, BLOCK);
        House h = house(seed, bu, bv);
        if (h == null) return null;
        if (h.floors() == 0) return fountain(u, v, dy, bu, bv);
        return houseBlock(seed, h, u, v, dy);
    }

    static int[] st(int meta) { return new int[]{SH, meta}; }
    static final int[] AIR = {0, 0};

    static int[] surface(long seed, int u, int v, double hd) {
        if (hd < PALACE_R + 4) return st(FLOOR);
        if (street(u, v)) {
            long r = hash(seed, u, v, 0xCA42);
            if (Math.floorMod(r, 260L) == 0) return st(GLOAM);   // gloamite glowing up between the setts
            return st(Math.floorMod(r, 9L) == 0 ? CRACKED : BRICK);
        }
        return st(((u + v) & 3) == 0 ? CRACKED : HSTONE);
    }

    /** Weathering: higher up, more of the city has fallen. */
    static boolean fallen(long seed, int u, int y, int v, double keep) {
        double n = noise3(seed, u, y, v, 4.5);
        double limit = keep - 0.05 * Math.min(8, y / 3.0);
        return n > limit;
    }

    static int[] houseBlock(long seed, House h, int u, int v, int dy) {
        int height = h.floors() * STOREY;
        if (u < h.u0() || u > h.u1() || v < h.v0() || v > h.v1() || dy > height + 1) return null;
        boolean edgeU = u == h.u0() || u == h.u1(), edgeV = v == h.v0() || v == h.v1();
        boolean wall = edgeU || edgeV, corner = edgeU && edgeV;
        int floor = (dy - 1) / STOREY, inStorey = (dy - 1) % STOREY;
        if (fallen(seed, u, dy, v, corner ? 0.92 : 0.8)) return AIR;
        int mat = h.kind() == 2 ? ASHLAR : BRICK;
        if (dy == height + 1) return wall && ((u + v) & 1) == 0 ? st(mat) : null;   // a broken parapet
        if (wall) {
            boolean door = !corner && floor == 0 && inStorey < 3 && (u == (h.u0() + h.u1()) / 2 || v == (h.v0() + h.v1()) / 2) && (edgeV ? v == h.v0() : u == h.u0());
            if (door) return AIR;
            boolean window = !corner && inStorey >= 1 && inStorey <= 2 && floor > 0 ? ((u + v) % 3 == 0) : !corner && inStorey == 2 && ((u + v) % 4 == 0);
            if (window) return AIR;
            return st(inStorey == 0 && floor > 0 ? CRACKED : mat);   // a string course at each floor
        }
        if (inStorey == 0 && floor > 0) return fallen(seed, u + 31, dy, v - 17, 0.62) ? AIR : st(FLOOR);   // upper floors, half fallen in
        if (dy == 1 && u == h.u0() + 1 && v == h.v0() + 1 && hasChest(seed, h)) return CHEST_BLOCK;   // v0.1.50: a chest left behind
        return AIR;
    }

    /** v0.1.50: about one house in five still has a chest in its back corner. */
    static boolean hasChest(long seed, House h) {
        return loot() && h.floors() > 0 && Math.floorMod(hash(seed, h.u0(), h.v0(), 0xCA50), 5L) == 0;
    }

    static int[] fountain(int u, int v, int dy, int bu, int bv) {
        int cu = bu * BLOCK + STREET + 6, cv = bv * BLOCK + STREET + 6;
        double d = Math.hypot(u - cu + 0.5, v - cv + 0.5);
        if (dy == 1 && d >= 3.2 && d < 4.4) return st(ASHLAR);   // the basin rim
        if (dy >= 1 && dy <= 4 && d < 1) return st(dy == 4 ? GLOAM : ASHLAR);   // a column with a glowing finial
        return null;
    }

    static int[] wall(long seed, Site s, int u, int v, int dy, double hd) {
        if (avenue(u, v) && dy <= 6) return AIR;   // the gates
        double a = Math.atan2(v, u);
        double towerA = Math.round(a / (Math.PI / 6)) * (Math.PI / 6);
        double tu = Math.cos(towerA) * (R - 14), tv = Math.sin(towerA) * (R - 14);
        boolean tower = Math.hypot(u - tu, v - tv) < 4.6;
        int height = tower ? 18 : 10;
        if (dy > height + 1) return null;
        if (fallen(seed, u, dy, v, tower ? 0.86 : 0.8)) return AIR;
        if (dy == height + 1) return ((u + v) & 1) == 0 ? st(BRICK) : null;   // battlements
        if (tower && Math.hypot(u - tu, v - tv) < 3.4 && dy > 1) return AIR;   // hollow towers
        return st(dy % 6 == 0 ? CRACKED : BRICK);
    }

    static int[] palace(long seed, Site s, int u, int v, int dy, double hd) {
        int au = Math.abs(u), av = Math.abs(v), m = Math.max(au, av);
        // the stepped platform
        int step = m > 24 ? 0 : m > 20 ? 1 : m > 16 ? 2 : 3;
        if (dy <= step) return st(dy == step ? FLOOR : ASHLAR);
        int base = 3, y = dy - base;
        // four round corner towers
        for (int cu = -1; cu <= 1; cu += 2) for (int cv = -1; cv <= 1; cv += 2) {
            double d = Math.hypot(u - cu * 13, v - cv * 13);
            if (d < 4.8) {
                int th = 38 + (int) Math.floorMod(hash(seed, cu, cv, 0xCA43), 6L);
                if (y > th + 6) return null;
                if (y > th) { double cone = 4.8 * (1 - (y - th) / 7.0); return d < cone ? (fallen(seed, u, dy, v, 0.95) ? AIR : st(SLATE)) : null; }   // conical slate tops
                if (fallen(seed, u, dy, v, 0.93)) return AIR;
                if (d < 3.6) {
                    if (y == 9 && d < 1 && towerChest(seed, cu, cv) && !fallen(seed, u, dy - 1, v, 0.93)) return CHEST_BLOCK;   // v0.1.50
                    return y % 8 == 0 ? st(FLOOR) : AIR;
                }
                boolean slit = y % 6 == 3 && (Math.abs(u - cu * 13) < 1 || Math.abs(v - cv * 13) < 1);
                return slit ? AIR : st(ASHLAR);
            }
        }
        // the great keep: 27 x 27, walls 24 high, hall inside
        if (au <= 13 && av <= 13) {
            boolean wall = au == 13 || av == 13;
            if (y > 25) {
                // the central spire, 6 x 6, rising to 58
                if (au <= 3 && av <= 3 && y <= 58) {
                    if (fallen(seed, u, dy, v, 0.97)) return AIR;
                    if (y > 50) return (au + av) <= (58 - y) / 2 + 1 ? st(SLATE) : null;
                    return au == 3 || av == 3 ? st(ASHLAR) : (y % 9 == 0 ? st(FLOOR) : AIR);
                }
                return null;
            }
            if (fallen(seed, u, dy, v, wall ? 0.9 : 0.75)) return AIR;
            if (y == 25) return wall && ((u + v) & 1) == 0 ? st(ASHLAR) : (au <= 12 && av <= 12 && !(au <= 3 && av <= 3) ? (fallen(seed, u + 9, dy, v, 0.6) ? AIR : st(SLATE)) : null);
            if (wall) {
                boolean gate = (au <= 2 && av == 13 && y <= 8) || (av <= 2 && au == 13 && y <= 8);
                if (gate) return AIR;
                boolean window = y % 8 >= 3 && y % 8 <= 5 && (u + v) % 4 == 0;
                return window ? AIR : st(ASHLAR);
            }
            if (y == 12 && !(au <= 4 && av <= 4)) return fallen(seed, u - 5, dy, v + 3, 0.55) ? AIR : st(FLOOR);   // the upper floor, much of it gone
            if (au % 8 == 4 && av % 8 == 4 && y < 25) return st(ASHLAR);   // pillars in the hall
            if (u == 0 && v == 0 && y == 1) return new int[]{MarshintineGameApp.CRYSTAL_LAMP, 0};
            if (loot()) {   // v0.1.50: the throne at the north end of the hall, with the treasury behind it
                if (u == 0 && v == -10 && y == 1) return st(ASHLAR);                       // the seat
                if (au <= 1 && v == -11 && y >= 1 && y <= (u == 0 ? 4 : 2)) return st(u == 0 && y == 4 ? GLOAM : ASHLAR);   // its high back
                if (au == 1 && v == -10 && y == 1) return st(SLATE);                       // the arms
                if (au == 2 && v == -12 && y == 1) return CHEST_BLOCK;       // the treasury chests behind the throne
            }
            return AIR;
        }
        return dy == step + 1 && m > 24 && m < 30 && (u % 9 == 0 && v % 9 == 0) ? new int[]{MarshintineGameApp.CRYSTAL_LAMP, 0} : null;   // a few lamps on the outer terrace
    }

    // ---- v0.1.51: the Drowned Regent, the only one left in Ardcraig ----------------------------------------------------------
    public static final int REGENT = 29, REGENT_BIT = 16;

    /** World position of the throne's seat (where the Regent sits up when you come into the hall). */
    public static double[] regentSpawn(long seed) {
        Site s = site(seed);
        return new double[]{wx(s, 0, -10) + 0.5, s.y() + 3 + 2, wz(s, 0, -10) + 0.5};
    }

    /** Whether (x, y, z) is inside the palace keep's great hall (ground floor up to the roof). */
    public static boolean inHall(long seed, double x, double y, double z) {
        if (!loot()) return false;
        Site s = site(seed);
        int u = u(s, (int) Math.floor(x), (int) Math.floor(z)), v = v(s, (int) Math.floor(x), (int) Math.floor(z));
        return Math.abs(u) <= 12 && Math.abs(v) <= 12 && y >= s.y() + 3 && y < s.y() + 3 + 25;
    }

    /** The Regent rises when you are well inside the hall, past its pillars, or near the throne. */
    public static boolean nearThrone(long seed, double x, double y, double z) {
        if (!inHall(seed, x, y, z)) return false;
        Site s = site(seed);
        int v = v(s, (int) Math.floor(x), (int) Math.floor(z));
        return v < 4 && y < s.y() + 3 + 12;
    }

    /** v0.1.50: whether (x, z) is inside the city wall (for its title and music). */
    public static boolean inCity(long seed, double x, double z) {
        if (!active()) return false;
        Site s = site(seed);
        return Math.hypot(x - s.x(), z - s.z()) < R - 12;
    }

    /** v0.1.50: two of the four towers keep a chest on their first floor. */
    static boolean towerChest(long seed, int cu, int cv) { return loot() && Math.floorMod(hash(seed, cu, cv, 0xCA51), 2L) == 0; }

    /** v0.1.50: every chest of the capital as {u, v, dy, kind}: kind 0 a house, 1 a tower, 2 the treasury. Pure. */
    static java.util.List<int[]> chests(long seed) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        if (!loot()) return out;
        int n = R / BLOCK + 1;
        for (int bu = -n; bu <= n; bu++) for (int bv = -n; bv <= n; bv++) {
            House h = house(seed, bu, bv);
            if (h != null && hasChest(seed, h)) out.add(new int[]{h.u0() + 1, h.v0() + 1, 1, 0});
        }
        for (int cu = -1; cu <= 1; cu += 2) for (int cv = -1; cv <= 1; cv += 2) if (towerChest(seed, cu, cv)) out.add(new int[]{cu * 13, cv * 13, 3 + 9, 1});
        out.add(new int[]{-2, -12, 3 + 1, 2}); out.add(new int[]{2, -12, 3 + 1, 2});
        return out;
    }

    // ---- writing a chunk ---------------------------------------------------------------------------------------------------
    public static final int TOP = 70;   // nothing of the city stands higher than this above the plinth

    public static void apply(InfiniteChunkWorld.Chunk c, long seed) {
        if (!active()) return;
        Site s = site(seed);
        int x0 = c.cx * 16, z0 = c.cz * 16;
        if (x0 + 15 < s.x() - REACH || x0 > s.x() + REACH || z0 + 15 < s.z() - REACH || z0 > s.z() + REACH) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz, u = u(s, x, z), v = v(s, x, z);
            if (Math.hypot(u, v) > REACH) continue;
            boolean ground = plinth(seed, s, u, v);
            int under = ground ? plinthBottom(seed, s, u, v) : 0, bottom = ground ? under : s.y() - 2;
            double hd = Math.hypot(u, v);
            for (int y = bottom; y <= s.y() + TOP; y++) {
                int[] b = blockAt(seed, s, u, v, y, ground, under, hd);
                if (b == null) continue;
                c.set(lx, y, lz, (byte) b[0]); c.setMeta(lx, y, lz, b[1]);
            }
            // roots hang under the plinth
            if (ground && Math.floorMod(hash(seed, x, z, 0xCA44), 7L) == 0) {
                int len = 3 + (int) Math.floorMod(hash(seed, x, z, 0xCA45), 14L);
                for (int k = 1; k <= len; k++) { c.set(lx, bottom - k, lz, (byte) SH); c.setMeta(lx, bottom - k, lz, ROOTS); }
            }
        }
        // v0.1.50: the chests' loot, registered by the chunk that holds each chest (only where the chest really stands)
        for (int[] ch : chests(seed)) {
            int x = wx(s, ch[0], ch[1]), z = wz(s, ch[0], ch[1]), y = s.y() + ch[2];
            if (Math.floorDiv(x, 16) != c.cx || Math.floorDiv(z, 16) != c.cz) continue;
            if ((c.get(x - x0, y, z - z0) & 0xFF) != MarshintineOldKeeps.CHEST) continue;
            String table = ch[3] == 2 ? "marshintine:hollow_capital_treasury" : ch[3] == 1 ? "marshintine:hollow_capital_tower" : "marshintine:hollow_capital_house";
            MarshintineLootEngine.registerLootChest(x, y, z, MarshintineLootEngine.has(table) ? table : "marshintine:hollow_ruin_chest");
        }
    }
}
