package xyz.etworks.marshintine;

/**
 * Alpha v0.1.63: the Kept Gardens, biospheres far below the world. The same hands that set the glass gardens adrift in
 * the Hollow ({@link MarshintineHollowSpheres}) buried others deep in the Basalt Deeps, around Y -1000: the Keepers of the
 * Glass, who meant to keep a living slice of the Highlands safe whatever came. One set floats in the dark; the other
 * sleeps in the rock. Each remembers the other (the "keepers" lore).
 *
 * <p>A great sphere of glass on a hollowstone bowl, like the Hollow's but larger, sits on a brick pedestal in its own
 * vast basalt cavern. Inside: meadow, loch, pinewood or heather moor, with trees, flowers and grazing animals, lit by a
 * sun of NeroStone at the top of the dome (so day and night still turn down there). A door in the glass opens on to a
 * bridge across the cavern and a tunnel climbing away into the rock; a gardener's chest stands just inside.
 *
 * <p>Built with the deep strata, a pure function of seed and position. Written from scratch. New realms only
 * ({@link #GEN_VERSION}).
 */
public final class MarshintineDeepSpheres {
    private MarshintineDeepSpheres() {}

    public static final int GEN_VERSION = 138;
    public static final int CELL = 1100;
    static final long S_DS = 0x44535048L;
    static final byte AIR = 0, HOST = 25, CHEST = 14;

    public static boolean on() {
        MarshintineWorldgenSettings s = MarshintineTerrainGen.active;
        return s != null && s.genVersion >= GEN_VERSION && s.preset == 0;
    }

    /** A Kept Garden: its sphere, and the direction (0..3) its door and bridge face. */
    public record Garden(MarshintineHollowSpheres.Sphere sphere, int door) {}

    public static Garden of(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, S_DS);
        if (Math.floorMod(h, 2) != 0) return null;   // one cell in two
        int r = 22 + (int) Math.floorMod(h >>> 8, 9);
        int x = gx * CELL + 160 + (int) Math.floorMod(h >>> 14, CELL - 320), z = gz * CELL + 160 + (int) Math.floorMod(h >>> 26, CELL - 320);
        int y = -1090 + (int) Math.floorMod(h >>> 38, 180);
        return new Garden(new MarshintineHollowSpheres.Sphere(x, y, z, r, (int) Math.floorMod(h >>> 46, 4)), (int) Math.floorMod(h >>> 50, 4));
    }

    /** The garden whose cell holds (x, z), if (x, z) is near enough to be part of it; else null. */
    public static Garden at(long seed, int x, int z) {
        Garden g = of(seed, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
        if (g == null) return null;
        var s = g.sphere();
        return Math.abs(x - s.x()) <= s.r() + 80 && Math.abs(z - s.z()) <= s.r() + 80 ? g : null;
    }

    /** The garden the player is near (within 48 blocks of its middle, and at its depth), for animals and titles. */
    public static MarshintineHollowSpheres.Sphere near(long seed, double px, double py, double pz) {
        if (!on() || py > -700) return null;
        Garden g = at(seed, (int) Math.floor(px), (int) Math.floor(pz));
        if (g == null) return null;
        var s = g.sphere();
        return Math.hypot(s.x() + 0.5 - px, s.z() + 0.5 - pz) < 48 && Math.abs(py - s.y()) < s.r() + 20 ? s : null;
    }

    // directions: along the door axis (+x, -x, +z, -z)
    static int[] axis(int door) { return switch (door) { case 0 -> new int[]{1, 0}; case 1 -> new int[]{-1, 0}; case 2 -> new int[]{0, 1}; default -> new int[]{0, -1}; }; }

    // ---- the sphere itself, written by the Hollow's own builder into a scratch chunk ------------------------------------
    static final Object LOCK = new Object();
    static long cacheKey = Long.MIN_VALUE;
    static InfiniteChunkWorld.Chunk cache;

    static InfiniteChunkWorld.Chunk sphereChunk(long seed, Garden g, int cx, int cz) {
        long k = seed * 31 + (((long) cx) << 32 ^ (cz & 0xFFFFFFFFL)) + (MarshintineHollowSpheres.levelWater() ? 7 : 0);
        synchronized (LOCK) {
            if (k == cacheKey && cache != null) return cache;
            InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
            MarshintineHollowSpheres.write(c, seed, g.sphere(), 6, false);
            cache = c; cacheKey = k;
            return c;
        }
    }

    /** Writes the garden's share of one deep section over the strata in out; returns the (maybe new) meta array. */
    public static byte[] fill(long seed, int cx, int cz, int baseY, byte[] out, byte[] meta) {
        if (!on()) return meta;
        int bx = cx * 16, bz = cz * 16;
        Garden g = null;
        for (int[] p : new int[][]{{bx + 8, bz + 8}, {bx, bz}, {bx + 15, bz + 15}, {bx + 15, bz}, {bx, bz + 15}}) { g = at(seed, p[0], p[1]); if (g != null) break; }
        if (g == null) return meta;
        var s = g.sphere(); int r = s.r();
        int caveR = r + 14, caveUp = r + 12, caveDown = r + 12;
        int lo = s.y() - caveDown - 2, hi = s.y() + Math.max(caveUp, 34) + 2;
        if (baseY + 15 < lo || baseY > hi) return meta;
        int[] ax = axis(g.door());
        InfiniteChunkWorld.Chunk sc = null;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz;
            double dx = x + 0.5 - s.x(), dz = z + 0.5 - s.z(), hd = Math.hypot(dx, dz);
            double along = dx * ax[0] + dz * ax[1], across = Math.abs(dx * ax[1] - dz * ax[0]);
            boolean slot = along > 0 && across < 1.6;                       // the line of the door, bridge and tunnel
            for (int ly = 0; ly < 16; ly++) {
                int y = baseY + ly, i = (ly << 8) | (lx << 4) | lz;
                double dy = y + 0.5 - s.y(), d = Math.sqrt(hd * hd + dy * dy);
                int id = -1, m = 0;
                if (d <= r + 0.1) {   // inside the sphere's own shell: the Hollow builder's work
                    if (sc == null) sc = sphereChunk(seed, g, cx, cz);
                    id = sc.get(lx, y, lz) & 0xFF; m = sc.meta(lx, y, lz);
                    if (slot && along > r - 3.0 && y >= s.y() + 1 && y <= s.y() + 3) { id = AIR; m = 0; }                 // the door
                    if (slot && along > r - 3.0 && y == s.y()) { id = HOST; m = MarshintineStates114.S_DARK_BRICKS; }       // its sill
                    if (d < r - 0.9 && y == s.y() + r - 3 && hd <= 3.2) { id = HOST; m = MarshintineNeroStone.S_NEROSTONE; }   // the sun
                    // v0.1.64: and a lattice of NeroStone across the whole inner top of the dome, so every part of the garden has
                    // its own sun overhead (lit only by the small disc, chunks far from it were darker: a seam across the loch)
                    else if (d >= r - 2.6 && d < r - 1.4 && dy > r * 0.35 && Math.floorMod(x - s.x(), 5) == 0 && Math.floorMod(z - s.z(), 5) == 0
                            && (id == AIR || id == 5 || id == 4)) { id = HOST; m = MarshintineNeroStone.S_NEROSTONE; }
                    if (slot && (ax[0] != 0 ? z == s.z() : x == s.x()) && (int) Math.floor(along) == r - 5 && y == surfaceAt(seed, s, x, z) + 1) {      // the gardener's chest
                        id = CHEST; m = 0;
                        MarshintineLootEngine.registerLootChest(x, y, z, "marshintine:deep_sphere_chest");
                    }
                } else if (slot && along <= caveR + 60 && y >= deck(s, along) && y <= deck(s, along) + 4) {   // bridge and tunnel
                    int dk = deck(s, along);
                    if (y == dk) { id = HOST; m = MarshintineStates114.S_DARK_BRICKS; }
                    else if (across < 1.6 && y <= dk + 3) id = AIR;
                    if (y == dk + 1 && across > 1.0 && along < caveR) { id = HOST; m = MarshintineStates114.S_DARK_BRICKS; }   // a low parapet on the bridge
                } else if (hd <= 6.5 && y < s.y() - r + 2 && y >= s.y() - caveDown - 1) {   // the pedestal
                    id = HOST; m = MarshintineStates114.S_DARK_BRICKS;
                } else {
                    double e = Math.pow(hd / caveR, 2) + Math.pow(dy / (dy > 0 ? caveUp : caveDown), 2);
                    if (e < 1) id = AIR;
                    else if (e < 1.12 && dy < -caveDown * 0.6) { id = HOST; m = MarshintineStates114.S_BASALT; }   // a basalt floor to the cavern
                    else if (e < 1.10 && dy > caveUp * 0.55 && hd < caveR * 0.8 && Math.floorMod(x - s.x(), 7) == 0 && Math.floorMod(z - s.z(), 7) == 0) {
                        id = HOST; m = MarshintineNeroStone.S_NEROSTONE;   // the Keepers lit their caverns too: NeroStone set in the roof
                    }
                }
                if (id < 0) continue;
                out[i] = (byte) id;
                if (m != 0 || (meta != null && meta[i] != 0)) { if (meta == null) meta = new byte[4096]; meta[i] = (byte) m; }
            }
        }
        return meta;
    }

    /** The bridge deck's height at a distance along the door line: level across the cavern, then a stair climbing away. */
    static int deck(MarshintineHollowSpheres.Sphere s, double along) {
        int caveR = s.r() + 14;
        return along <= caveR ? s.y() : s.y() + (int) ((along - caveR) / 2);
    }

    static int surfaceAt(long seed, MarshintineHollowSpheres.Sphere s, int x, int z) { return MarshintineHollowSpheres.surface(seed, s, x, z); }

    // ---- for the player ------------------------------------------------------------------------------------------------
    public static String[] title(long seed, double x, double y, double z) {
        var s = near(seed, x, y, z);
        if (s == null || !MarshintineHollowSpheres.inside(s, x, y, z)) return null;
        return new String[]{"kept_garden", "A Kept Garden", "A sun that is not the sun"};
    }
}
