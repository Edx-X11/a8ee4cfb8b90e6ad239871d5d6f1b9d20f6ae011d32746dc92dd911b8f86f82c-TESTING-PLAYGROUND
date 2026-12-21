package xyz.etworks.marshintine;

/**
 * Alpha v0.1.61: the Shattered Echo, a ruined church-library far below the world (asked for by Māddie).
 *
 * <p>A great hall sunk in the slate of the Undercroft, between Y -440 and -260: a vaulted nave some thirty blocks high
 * with two library aisles behind pillared arcades, shelf rows dividing the aisles into reading bays, an apse with
 * altar and lectern at the east end, a facade with a door and a round window at the west, and a long corridor running
 * out from the door into the rock. It is lit by lava: every window has a pocket of lava behind it, so the glass glows
 * orange, and a glass-covered channel of lava runs down the middle of the nave floor.
 *
 * <p>It is broken and overgrown. Parts of the roof have fallen in (rubble heaped beneath), walls are holed, some
 * pillars have snapped, shelves stand gap-toothed or toppled, moss covers the floor, the stone is mossy and cracked,
 * roots hang from the vault and lichen grows on the walls. Chests in the aisle bays and on the altar hold the
 * Listening House's own books ("echo" lore family) and treasures.
 *
 * <p>Everything is a pure function of the seed and position, built section by section with the deep strata. Written
 * from scratch. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineShatteredEcho {
    private MarshintineShatteredEcho() {}

    public static final int GEN_VERSION = 137;
    public static final int CELL = 1400;
    static final long S_ECHO = 0x4543484FL;

    // cell kinds
    static final int NONE = -1, AIR = 0, ROCK = 1, FLOOR = 2, WALL = 3, TRIM = 4, GLASS = 5, LAVA = 6, SHELF = 7, PEW = 8,
            ALTAR = 9, LECTERN = 10, CHEST_SHELF = 11, CHEST_ALTAR = 12, ROOF = 13;
    // blocks
    static final byte B_AIR = 0, B_SLATE = 3, B_WATER = 6, B_PLANKS = 10, B_CHEST = 14, B_HOST = 25, B_GLASS = 26, B_LECTERN = 38, B_SHELF = 40,
            B_SLAB = 65, B_MOSS = 94, B_LICHEN = 95, B_GRAVEL = 98, B_COBBLE = (byte) 171, B_MOSSY = (byte) 172;

    public static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= GEN_VERSION && s.preset == 0;
    }

    /** A site: centre (x, z), floor y, and whether the hall runs along x (else along z). */
    public record Site(int x, int z, int y, boolean alongX) {}

    public static Site siteOf(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, S_ECHO);
        if (Math.floorMod(h, 2) != 0) return null;   // one cell in two
        int x = gx * CELL + 200 + (int) (MarshintineCaveBiomes.unit(h * 3) * (CELL - 400));
        int z = gz * CELL + 200 + (int) (MarshintineCaveBiomes.unit(h * 5) * (CELL - 400));
        int y = -440 + (int) (MarshintineCaveBiomes.unit(h * 7) * 180);
        return new Site(x, z, y, MarshintineCaveBiomes.unit(h * 11) < 0.5);
    }

    /** The site whose ground holds (wx, wz), or null. */
    public static Site siteAt(long seed, int wx, int wz) {
        Site s = siteOf(seed, Math.floorDiv(wx, CELL), Math.floorDiv(wz, CELL));
        if (s == null) return null;
        int[] uv = local(s, wx, wz);
        return inDomain(uv[0], uv[1]) ? s : null;
    }

    static int[] local(Site s, int wx, int wz) {
        int dx = wx - s.x(), dz = wz - s.z();
        return s.alongX() ? new int[]{dx, dz} : new int[]{dz, -dx};
    }
    static int[] world(Site s, int u, int v) { return s.alongX() ? new int[]{s.x() + u, s.z() + v} : new int[]{s.x() - v, s.z() + u}; }

    static boolean inDomain(int u, int v) { return (u >= -48 && u <= 60 && Math.abs(v) <= 26) || (u >= -112 && u < -48 && Math.abs(v) <= 4); }
    static int pm(int a, int m) { return Math.floorMod(a, m); }

    // ---- the plan ------------------------------------------------------------------------------------------------------
    static int naveIn(int v) { return 30 - (v * v) / 16; }                 // vault: 30 at the ridge, 22 at the arcade
    static int aisleIn(int av) { return 15 - (av - 12) / 2; }              // lean-to: 15 by the arcade, 12 by the wall
    static int apseIn(double d) { return 26 - (int) (d * d / 12); }
    static boolean bay(int u) { return u >= -40 && u <= 36 && pm(u, 8) >= 3 && pm(u, 8) <= 5; }

    /** The building as designed, before time got at it. y is above the floor (the floor itself is y 0). */
    static int base(int u, int v, int y) {
        int av = Math.abs(v);
        if (!inDomain(u, v) || y < -4 || y > 40) return NONE;
        // the entrance corridor, out from the west door into the rock
        if (u < -44) {
            if (u >= -46 && Math.hypot(v, y - 20) <= 4.2) return LAVA;   // behind the round window
            if (av > 4 || y < -1 || y > 9) return u >= -48 ? ROCK : NONE;
            if (y <= 0) return FLOOR;
            if (av <= 2 && y <= 6) return AIR;
            if (av <= 2 && y == 7 && av <= 1) return AIR;   // a pointed top
            return WALL;
        }
        // the apse, east of the nave
        if (u > 41) {
            double d = Math.hypot(u - 41, v);
            double a = Math.atan2(v, u - 41);
            boolean win = Math.abs(a) < 0.16 || Math.abs(Math.abs(a) - 0.78) < 0.13;
            if (d <= 11) {
                if (y < 0) return y == -1 ? ROCK : ROCK;
                if (y == 0) return FLOOR;
                if (y <= apseIn(d)) {
                    if (y == 1 && u == 45 && v == 0) return LECTERN;
                    if (y == 1 && u >= 47 && u <= 48 && av <= 2) return u == 48 && v == 0 ? CHEST_ALTAR : ALTAR;
                    return AIR;
                }
                return y <= apseIn(d) + 2 ? ROOF : ROCK;
            }
            if (d <= 13) { if (win && y >= 5 && y <= 19) return GLASS; return y <= 28 && y >= -1 ? WALL : ROCK; }
            if (d <= 15) { if (win && y >= 5 && y <= 19) return LAVA; return ROCK; }
            return d <= 19 ? ROCK : NONE;
        }
        // the main hall: u -44 .. 41
        if (av > 21) {   // behind the outer walls: lava behind each window, rock otherwise
            if (av <= 23 && bay(u) && windowY(u, y)) return LAVA;
            return ROCK;
        }
        if (u <= -43) {   // the west facade
            if (y < 0) return ROCK;
            if (av <= 2 && y >= 1 && y <= 7) return AIR;                       // the door
            if (Math.hypot(v, y - 20) <= 4.2) return GLASS;                    // the round window
            int top = av <= 11 ? naveIn(v) + 2 : aisleIn(Math.max(12, av)) + 2;
            return y <= top ? WALL : ROCK;
        }
        if (u >= 40 && av >= 12) return y <= aisleIn(av) + 2 && y >= -1 ? WALL : ROCK;   // the aisles' east ends
        if (y < -1) return ROCK;
        if (y == -1) return av <= 1 && u >= -30 && u <= 32 ? LAVA : ROCK;    // the lava channel under the nave
        if (y == 0) return av <= 1 && u >= -30 && u <= 32 ? GLASS : FLOOR;
        if (av >= 20) {   // the outer walls
            if (bay(u) && windowY(u, y)) return GLASS;
            return y <= aisleIn(19) + 2 ? WALL : ROCK;
        }
        if (av >= 13) {   // the aisles
            int in = aisleIn(av);
            if (y > in) return y <= in + 2 ? ROOF : (av <= 14 && bay(u) && y >= 18 && y <= 23 ? LAVA : ROCK);   // lava behind the clerestory
            int p = pm(u, 8);
            if ((p == 2 || p == 7) && av >= 14 && av <= 18 && y <= 7 && u >= -40 && u <= 38) return SHELF;   // shelf rows between the bays
            if (av == 19 && bay(u) && y <= 2) return SHELF;                                               // shelves under the windows
            if (p == 4 && av == 17 && y == 1 && u >= -40 && u <= 36 && Math.floorMod(u / 8 * 7 + (v > 0 ? 3 : 0), 3) == 0) return CHEST_SHELF;
            return AIR;
        }
        if (av >= 11) {   // the arcade: pillars, arches, the wall above with the clerestory windows
            int p = pm(u, 8);
            if (p == 0 || p == 1) return y <= naveIn(v) + 2 ? TRIM : ROCK;
            int arch = 8 + (int) Math.round(2 * Math.sin(Math.PI * (p - 1) / 7.0));
            if (y <= arch) return AIR;
            if (bay(u) && y >= 18 && y <= 23) return GLASS;
            return y <= naveIn(v) + 2 ? WALL : ROCK;
        }
        // the nave
        int in = naveIn(v);
        if (y > in) return y <= in + 2 ? ROOF : ROCK;
        if (y == 1 && av >= 3 && av <= 8 && pm(u, 4) == 0 && u >= -38 && u <= 28) return PEW;
        return AIR;
    }

    static boolean windowY(int u, int y) { return (y >= 3 && y <= 10) || (y == 11 && pm(u, 8) == 4); }

    // ---- time and neglect ----------------------------------------------------------------------------------------------
    static double n2(long seed, int wx, int wz, double scale, long salt) { return MarshintineCapital.noise(seed, wx, wz, scale, salt); }
    static double n3(long seed, int wx, int y, int wz, double scale) { return MarshintineCapital.noise3(seed ^ S_ECHO, wx, y, wz, scale); }
    static long hash(long seed, long a, long b, long salt) { return MarshintineOldKeeps.hash(seed, a, b, salt); }

    /** Has the roof over this column fallen in? */
    static boolean roofFallen(long seed, int wx, int wz) { return n2(seed, wx, wz, 9, S_ECHO + 1) > 0.69; }

    /** Has this pillar snapped, and if so at what height? (0 when whole.) */
    static int pillarSnap(long seed, int u, int v) {
        long h = hash(seed, Math.floorDiv(u, 8), v > 0 ? 1 : -1, S_ECHO + 2);
        return Math.floorMod(h, 4) == 0 ? 5 + (int) Math.floorMod(h >>> 8, 8) : 0;
    }

    /** The cell as it stands now: kind after the collapse, as {block, meta}. */
    static int[] block(long seed, Site s, int u, int v, int y, int wx, int wz) {
        int k = base(u, v, y);
        if (k == NONE) return null;
        int av = Math.abs(v);
        long h = hash(seed, wx * 31L + y, wz, S_ECHO + 3);
        int r = (int) Math.floorMod(h, 1000);
        boolean fallen = roofFallen(seed, wx, wz);
        switch (k) {
            case ROOF -> { if (fallen && !nearLava(u, v, y)) return new int[]{B_AIR, 0}; return wall(seed, wx, y, wz, r); }
            case ROCK -> {
                // above a fallen roof the rock is hollowed into a ragged chimney of the collapse
                if (fallen && y > 10) { int below = roofTop(u, v); if (below > 0 && y <= below + 4 + (int) Math.floorMod(h >>> 12, 4) && !nearLava(u, v, y)) return new int[]{B_AIR, 0}; }
                return new int[]{B_SLATE, 0};
            }
            case WALL -> {
                if (av <= 21 && !nearWindow(u, v, y) && n3(seed, wx, y, wz, 6) > 0.76 && y > 1 && !nearLava(u, v, y)) return new int[]{B_AIR, 0};   // holed walls
                return wall(seed, wx, y, wz, r);
            }
            case TRIM -> {
                int snap = pillarSnap(seed, u, v);
                if (snap > 0 && y > snap && y < naveIn(v)) return new int[]{B_AIR, 0};
                if (r < 120) return new int[]{B_MOSSY, 0};
                return new int[]{B_HOST, 0};   // smooth stone
            }
            case FLOOR -> {
                if (n2(seed, wx, wz, 7, S_ECHO + 4) > 0.55 || r < 60) return new int[]{B_MOSS, 0};
                if (r < 130) return new int[]{B_GRAVEL, 0};
                if (r < 230) return new int[]{B_COBBLE, 0};
                return new int[]{B_HOST, MarshintineStates114.S_DARK_BRICKS};
            }
            case GLASS -> { return new int[]{B_GLASS, 0}; }
            case LAVA -> { return new int[]{B_WATER, MarshintineLava.META}; }
            case SHELF -> {
                long row = hash(seed, Math.floorDiv(u, 4), v > 0 ? 1 : -1, S_ECHO + 5);
                if (Math.floorMod(row, 4) == 0 && y > 2) return new int[]{B_AIR, 0};   // a toppled row: only the stumps stand
                if (r < 180) return new int[]{B_AIR, 0};                               // gaps
                if (r < 240) return new int[]{B_PLANKS, 0};
                return new int[]{B_SHELF, 0};
            }
            case PEW -> { return r < 330 ? new int[]{B_AIR, 0} : new int[]{B_SLAB, 0}; }
            case ALTAR -> { return new int[]{B_HOST, 0}; }
            case LECTERN -> { return new int[]{B_LECTERN, 0}; }
            case CHEST_SHELF, CHEST_ALTAR -> { return new int[]{B_CHEST, 0}; }
            default -> { }
        }
        // open air: rubble under the fallen roof and round snapped pillars, roots, lichen
        if (y >= 1 && y <= 3) {
            int heap = fallen ? 1 + (int) Math.floorMod(hash(seed, wx, wz, S_ECHO + 6), 3) : 0;
            if (heap == 0 && av >= 9 && av <= 14) {
                int pu = Math.floorDiv(u, 8) * 8;
                if (pillarSnap(seed, pu, v) > 0 && Math.abs(u - pu) <= 3) heap = Math.floorMod(h >>> 20, 3) == 0 ? 1 : 0;
            }
            if (y <= heap && av <= 19) return new int[]{r < 450 ? B_COBBLE : r < 750 ? B_MOSSY : B_GRAVEL, 0};
        }
        int up = base(u, v, y + 1);
        if ((up == ROOF || up == WALL) && !fallen && r < 70 && av <= 19) {   // roots hanging from the vault
            return new int[]{B_HOST, MarshintineHollowDepths.S_ROOTS};
        }
        int up2 = base(u, v, y + 2), up3 = base(u, v, y + 3);
        if (!fallen && av <= 19 && r < 40 && (up2 == ROOF || up3 == ROOF) && Math.floorMod(h >>> 24, 2) == 0) return new int[]{B_HOST, MarshintineHollowDepths.S_ROOTS};
        if (y >= 2 && y <= 12 && r > 993) {   // lichen on the walls
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (base(u + d[0], v + d[1], y) == WALL) return new int[]{B_LICHEN, 0};
        }
        return new int[]{B_AIR, 0};
    }

    /** Lava within two blocks: the rock there never opens, so the lava stays where it was put. */
    static boolean nearLava(int u, int v, int y) {
        for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) for (int dy = -2; dy <= 2; dy++)
            if (base(u + du, v + dv, y + dy) == LAVA) return true;
        return false;
    }

    static int roofTop(int u, int v) {
        int av = Math.abs(v);
        if (u > 41) { double d = Math.hypot(u - 41, v); return d <= 11 ? apseIn(d) + 2 : -1; }
        if (u < -42) return -1;
        if (av <= 10) return naveIn(v) + 2;
        if (av >= 13 && av <= 19) return aisleIn(av) + 2;
        return -1;
    }

    static boolean nearWindow(int u, int v, int y) {
        int av = Math.abs(v);
        if (u > 41) return y >= 3 && y <= 21;
        if (av >= 19 && u >= -41 && u <= 37 && pm(u, 8) >= 2 && pm(u, 8) <= 6 && y <= 13) return true;
        if (av >= 10 && av <= 14 && u >= -41 && u <= 37 && pm(u, 8) >= 2 && pm(u, 8) <= 6 && y >= 16 && y <= 25) return true;
        return u <= -42 && Math.hypot(v, y - 20) <= 6;
    }

    static int[] wall(long seed, int wx, int y, int wz, int r) {
        if (n3(seed, wx + 7, y, wz, 7) > 0.58 || r < 90) return new int[]{B_MOSSY, 0};
        if (r < 190) return new int[]{B_COBBLE, 0};
        return new int[]{B_HOST, MarshintineStates114.S_DARK_BRICKS};
    }

    // ---- writing a deep section ------------------------------------------------------------------------------------------
    /** Writes the Echo's share of one deep section over the strata already in out; returns the (maybe new) meta array. */
    public static byte[] fill(long seed, int cx, int cz, int baseY, byte[] out, byte[] meta) {
        if (!on()) return meta;
        int bx = cx * 16, bz = cz * 16;
        Site s = null;
        for (int[] p : new int[][]{{bx, bz}, {bx + 15, bz}, {bx, bz + 15}, {bx + 15, bz + 15}, {bx + 8, bz + 8}}) { s = siteAt(seed, p[0], p[1]); if (s != null) break; }
        if (s == null || baseY + 15 < s.y() - 4 || baseY > s.y() + 40) return meta;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int wx = bx + lx, wz = bz + lz;
            int[] uv = local(s, wx, wz);
            if (!inDomain(uv[0], uv[1])) continue;
            for (int ly = 0; ly < 16; ly++) {
                int y = baseY + ly - s.y();
                int[] b = block(seed, s, uv[0], uv[1], y, wx, wz);
                if (b == null) continue;
                int i = (ly << 8) | (lx << 4) | lz;
                out[i] = (byte) b[0];
                if (b[1] != 0 || (meta != null && meta[i] != 0)) { if (meta == null) meta = new byte[4096]; meta[i] = (byte) b[1]; }
                if (b[0] == B_CHEST) {
                    int k = base(uv[0], uv[1], y);
                    MarshintineLootEngine.registerLootChest(wx, baseY + ly, wz, k == CHEST_ALTAR ? "marshintine:shattered_echo_altar" : "marshintine:shattered_echo_shelf");
                }
            }
        }
        return meta;
    }

    // ---- for the player ------------------------------------------------------------------------------------------------
    /** True inside the hall itself (not the corridor). */
    public static boolean inside(long seed, double x, double y, double z) {
        if (!on()) return false;
        int wx = (int) Math.floor(x), wz = (int) Math.floor(z);
        Site s = siteAt(seed, wx, wz);
        if (s == null) return false;
        int[] uv = local(s, wx, wz);
        int ly = (int) Math.floor(y) - s.y();
        return uv[0] >= -44 && uv[0] <= 54 && Math.abs(uv[1]) <= 21 && ly >= 0 && ly <= 32;
    }

    public static String[] title(long seed, double x, double y, double z) {
        return inside(seed, x, y, z) ? new String[]{"shattered_echo", "The Shattered Echo", "Something answered"} : null;
    }
}
