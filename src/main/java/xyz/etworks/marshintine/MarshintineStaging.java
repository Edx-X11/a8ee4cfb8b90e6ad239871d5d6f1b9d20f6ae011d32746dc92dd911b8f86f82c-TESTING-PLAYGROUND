package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.218: Timber Staging, a builder's scaffold of poles, ledgers and a plank deck, lashed with rope.
 * <ul>
 *   <li><b>Climbing:</b> walk into it and Jump to climb, Sneak to climb down. Stand on its deck like a floor.</li>
 *   <li><b>Reach:</b> a piece standing on the ground (or on more staging) carries the ones beside it, up to six
 *       blocks out. A piece placed any further away won't go up. Break a lower piece and anything that now reaches
 *       too far comes down, each piece dropping itself.</li>
 *   <li><b>Quick towers:</b> use staging on the top of a column and the new piece goes on the top of that column.</li>
 *   <li><b>Recipe:</b> six Sticks down both sides with a Rope Coil at the top middle makes six.</li>
 * </ul>
 * The block is walked through (its carrier is the lily pad, as chains are); only its deck holds a player up, and only
 * one whose feet start at or above it and who isn't sneaking. The state: bits 2..4 the distance from a supported
 * column (0..6), bit 0 set when the piece hangs in the air (it then shows a frame underneath). The state stays below 32
 * so the carrier never reads it as a wall mount.
 */
public final class MarshintineStaging {
    private MarshintineStaging() {}

    public static final int STAGING = 1271;
    public static final int CARRIER = MarshintineNewBlocks.LILY_PAD;
    public static final int REACH = 6, FAR = 99;
    public static final int FLOATING = 1;
    public static final float DECK = 2f / 16f;
    static final int STICK = 12, ROPE_COIL = MarshintineVerticality.ROPE_COIL, PLANKS = 10, TOWER = 64;
    static final String ABOUT = "Craft: six Sticks down both sides with a Rope Coil at the top middle, for six. Walk in, Jump to climb and Sneak to climb down; stand on its deck. It carries up to six blocks out from a supported column; break a lower piece and what it held comes down. Use it on the top of a column to add to the top";

    public static boolean owns(int id) { return id == STAGING; }
    public static int distance(int meta) { return (meta >> 2) & 7; }
    public static boolean floating(int meta) { return (meta & FLOATING) != 0; }
    public static int meta(int distance, boolean floating) { return (Math.max(0, Math.min(7, distance)) << 2) | (floating ? FLOATING : 0); }

    static void register() {
        MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(STAGING, "timber_staging", "TIMBER STAGING", CARRIER, MarshintineHome.T_WOOD, MarshintineHome.T_WOOD, MarshintineHome.T_WOOD, ABOUT,
                MarshintineFlatBlocks.SHAPE_CUBE, false, CARRIER, PLANKS, 0));
    }

    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        for (int i : new int[]{0, 2, 3, 5, 6, 8}) if (p[i] != STICK) return null;
        return p[1] == ROPE_COIL && p[4] == 0 && p[7] == 0 ? new int[]{STAGING, 6} : null;
    }

    // ---- the world ------------------------------------------------------------------------------------------------------
    /** What the rules read and write: the world, or a test's. */
    public interface World {
        int flat(int x, int y, int z);
        int meta(int x, int y, int z);
        /** A block that holds staging up from below (solid ground), or a place not loaded (never brought down). */
        boolean holds(int x, int y, int z);
        void setMeta(int x, int y, int z, int meta);
        void remove(int x, int y, int z);
    }

    static World of(InfiniteChunkWorld w) {
        return new World() {
            public int flat(int x, int y, int z) { return w.getFlatIfLoaded(x, y, z); }
            public int meta(int x, int y, int z) { return w.getMeta(x, y, z); }
            public boolean holds(int x, int y, int z) {
                if (y < InfiniteChunkWorld.MIN_Y) return true;
                if (!w.loadedAt(x, z)) return true;
                if (w.getFlatIfLoaded(x, y, z) == STAGING) return false;
                return MarshintineBlockProps.hasCollision(w.getBlockIfLoaded(x, y, z));
            }
            public void setMeta(int x, int y, int z, int meta) { w.setMeta(x, y, z, meta); }
            public void remove(int x, int y, int z) { w.setBlock(x, y, z, 0); }
        };
    }

    public static boolean at(World w, int x, int y, int z) { return w.flat(x, y, z) == STAGING; }

    /** The distance a new piece at (x, y, z) would have, or FAR when nothing carries it. */
    public static int distanceFor(World w, int x, int y, int z) {
        if (at(w, x, y - 1, z)) return distance(w.meta(x, y - 1, z));
        if (w.holds(x, y - 1, z)) return 0;
        int best = FAR;
        for (int[] d : SIDES) if (at(w, x + d[0], y, z + d[1])) best = Math.min(best, distance(w.meta(x + d[0], y, z + d[1])) + 1);
        return best;
    }
    static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /**
     * Works out again every piece joined to the staging at or next to (x, y, z): a piece on the ground is 0, a piece on
     * staging takes the distance of the one under it, any other the nearest beside it plus one. Pieces further than
     * REACH come down. Returns the places that came down (each still to drop its item).
     */
    public static List<int[]> settle(World w, int x, int y, int z) {
        List<int[]> fell = new ArrayList<>();
        Map<Long, int[]> group = new LinkedHashMap<>();
        ArrayDeque<int[]> open = new ArrayDeque<>();
        int[][] near = {{0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int[] d : near) { int ax = x + d[0], ay = y + d[1], az = z + d[2]; if (at(w, ax, ay, az) && group.putIfAbsent(key(ax, ay, az), new int[]{ax, ay, az}) == null) open.add(new int[]{ax, ay, az}); }
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (group.size() > 4096) return fell;   /* too big to settle at once: leave it as it stands */
            for (int[] d : near) {
                if (d[0] == 0 && d[1] == 0 && d[2] == 0) continue;
                int ax = c[0] + d[0], ay = c[1] + d[1], az = c[2] + d[2];
                if (at(w, ax, ay, az) && group.putIfAbsent(key(ax, ay, az), new int[]{ax, ay, az}) == null) open.add(new int[]{ax, ay, az});
            }
        }
        if (group.isEmpty()) return fell;
        Map<Long, Integer> dist = new HashMap<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int[] c : group.values()) if (!group.containsKey(key(c[0], c[1] - 1, c[2])) && w.holds(c[0], c[1] - 1, c[2])) { dist.put(key(c[0], c[1], c[2]), 0); q.add(c); }
        while (!q.isEmpty()) {
            int[] c = q.pollFirst(); int dc = dist.get(key(c[0], c[1], c[2]));
            long up = key(c[0], c[1] + 1, c[2]);
            if (group.containsKey(up) && dist.getOrDefault(up, FAR) > dc) { dist.put(up, dc); q.addFirst(group.get(up)); }
            if (dc + 1 > REACH) continue;
            for (int[] d : SIDES) {
                long k = key(c[0] + d[0], c[1], c[2] + d[1]);
                int[] n = group.get(k);
                if (n == null || group.containsKey(key(n[0], n[1] - 1, n[2]))) continue;   /* a piece standing on staging only takes the one under it */
                if (dist.getOrDefault(k, FAR) > dc + 1) { dist.put(k, dc + 1); q.addLast(n); }
            }
        }
        for (int[] c : group.values()) {
            int d = dist.getOrDefault(key(c[0], c[1], c[2]), FAR);
            if (d > REACH) { fell.add(c); continue; }
            boolean hangs = !group.containsKey(key(c[0], c[1] - 1, c[2])) && !w.holds(c[0], c[1] - 1, c[2]);
            int m = meta(d, hangs);
            if (w.meta(c[0], c[1], c[2]) != m) w.setMeta(c[0], c[1], c[2], m);
        }
        fell.sort((a, b) -> b[1] - a[1]);   /* the highest first, so nothing falls through a piece that's still there */
        for (int[] c : fell) w.remove(c[0], c[1], c[2]);
        for (int[] c : group.values()) {   /* a piece left standing on one that fell now hangs */
            if (!at(w, c[0], c[1], c[2])) continue;
            boolean hangs = !at(w, c[0], c[1] - 1, c[2]) && !w.holds(c[0], c[1] - 1, c[2]);
            int m = w.meta(c[0], c[1], c[2]);
            if (floating(m) != hangs) w.setMeta(c[0], c[1], c[2], meta(distance(m), hangs));
        }
        return fell;
    }
    static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) ((y + 4096) & 0xFFF) << 26) | (z & 0x3FFFFFF); }

    // ---- the game -------------------------------------------------------------------------------------------------------
    static final LinkedHashSet<Long> DIRTY = new LinkedHashSet<>();
    static final Map<Long, int[]> DIRTY_AT = new HashMap<>();
    /** A block changed at (x, y, z): any staging joined to it is settled again next tick. */
    public static void dirty(int x, int y, int z) {
        if (DIRTY.size() > 512) return;
        long k = key(x, y, z); if (DIRTY.add(k)) DIRTY_AT.put(k, new int[]{x, y, z});
    }

    static void tick(MarshintineGameApp app) {
        if (DIRTY.isEmpty() || app.chunkWorld == null) return;
        World w = of(app.chunkWorld);
        int n = 0, fallen = 0;
        Iterator<Long> it = DIRTY.iterator();
        while (it.hasNext() && n++ < 16) {
            int[] at = DIRTY_AT.remove(it.next()); it.remove();
            if (at == null) continue;
            for (int[] c : settle(w, at[0], at[1], at[2])) {
                if (!app.creative) app.dropItem(c[0], c[1], c[2], STAGING, 1);
                if (app.net != null) app.net.sendBlock(c[0], c[1], c[2], 0);
                fallen++;
            }
        }
        if (fallen > 0) SoundEngine.playBlock(PLANKS, true);
    }

    /** Player physics: where the feet were when this step began, and whether the player is sneaking. */
    static double feet = -1e9; static boolean sneaking;
    /** The deck: the top two sixteenths of a piece, solid for a player box [y0, y1] whose feet began at or above it. */
    public static boolean deckHits(int by, double y0, double y1) {
        double top = by + 1;
        return !sneaking && feet >= top - 0.02 && y0 < top && y1 > top - DECK;
    }
    /** The player's feet or body are in staging (then Jump climbs and Sneak climbs down). */
    static boolean inside(InfiniteChunkWorld w, double px, double py, double pz) {
        int x = (int) Math.floor(px), z = (int) Math.floor(pz);
        return w.getFlatIfLoaded(x, (int) Math.floor(py + 0.05), z) == STAGING || w.getFlatIfLoaded(x, (int) Math.floor(py + 1.0), z) == STAGING;
    }
    public static final double CLIMB = 2.9, CLIMB_DOWN = -3.2, MAX_FALL = -3.0;
    public static double climbVy(double vy, boolean jump, boolean sneak) {
        if (jump && !sneak) return CLIMB;
        if (sneak) return Math.max(vy, CLIMB_DOWN);
        return Math.max(vy, MAX_FALL);
    }

    /** Places the held staging (true: the click is used, placed or not). */
    static boolean place(MarshintineGameApp app) {
        int[] t = app.targetBlock, p = app.placeBlock;
        if (t == null || p == null) return false;
        InfiniteChunkWorld cw = app.chunkWorld; World w = of(cw);
        int x = p[0], y = p[1], z = p[2];
        if (at(w, t[0], t[1], t[2]) && p[0] == t[0] && p[2] == t[2] && p[1] == t[1] + 1) {   /* the top of a column: go to its top */
            int top = t[1]; while (top - t[1] < TOWER && at(w, t[0], top + 1, t[2])) top++;
            x = t[0]; y = top + 1; z = t[2];
        }
        if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y || cw.getBlockIfLoaded(x, y, z) != 0) return true;
        int d = distanceFor(w, x, y, z);
        if (d > REACH) { app.chat.addMessage(d >= FAR ? "STAGING NEEDS GROUND OR MORE STAGING UNDER OR BESIDE IT" : "THE STAGING WON'T REACH THAT FAR (SIX BLOCKS FROM A SUPPORTED COLUMN)"); return true; }
        cw.setBlockId(x, y, z, STAGING);
        cw.setMeta(x, y, z, meta(d, !at(w, x, y - 1, z) && !w.holds(x, y - 1, z)));
        if (app.net != null) app.net.sendBlock(x, y, z, STAGING);
        dirty(x, y, z);
        app.consumeHeld(); SoundEngine.playBlock(PLANKS, false); app.swingTimer = 1f;
        return true;
    }

    // ---- the look -------------------------------------------------------------------------------------------------------
    static final float[] POLE = {0.66f, 0.50f, 0.33f}, BOARD = {0.80f, 0.62f, 0.42f}, BOARD2 = {0.74f, 0.56f, 0.37f}, ROPE = {0.86f, 0.76f, 0.56f};
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }

    /**
     * Poles at the four corners, a low ledger and one round the middle, a deck of planks on a rim, rope
     * lashings at the joints, and a frame underneath when it hangs. Drawn the same way round whatever the state (the mesh
     * turns models by state bits 0..1, so this turns them back).
     */
    public static List<float[]> parts(int meta) {
        List<float[]> l = new ArrayList<>();
        int W = MarshintineHome.T_WOOD, R = MarshintineHome.T_WEAVE;
        float a = 1f, b = 3f, c = 13f, e = 15f;
        for (float[] q : new float[][]{{a, a}, {c, a}, {a, c}, {c, c}}) l.add(p(q[0], 0f, q[1], q[0] + 2f, 16f, q[1] + 2f, W, POLE, 1f));   /* the poles */
        l.add(p(0f, 14f, a, 16f, 16f, b, W, BOARD2, 0.96f)); l.add(p(0f, 14f, c, 16f, 16f, e, W, BOARD2, 0.96f));   /* the deck's rim */
        l.add(p(a, 14f, b, b, 16f, c, W, BOARD2, 0.92f)); l.add(p(c, 14f, b, e, 16f, c, W, BOARD2, 0.92f));
        for (int i = 0; i < 4; i++) { float z0 = 3.15f + i * 2.5f; l.add(p(b, 14.4f, z0, c, 15.8f, z0 + 2.2f, W, i % 2 == 0 ? BOARD : BOARD2, 1f)); }   /* the planks */
        l.add(p(b, 7f, a + 0.3f, c, 8.5f, b - 0.3f, W, POLE, 0.9f)); l.add(p(b, 7f, c + 0.3f, c, 8.5f, e - 0.3f, W, POLE, 0.9f));   /* the ledgers */
        l.add(p(a + 0.3f, 7f, b, b - 0.3f, 8.5f, c, W, POLE, 0.86f)); l.add(p(c + 0.3f, 7f, b, e - 0.3f, 8.5f, c, W, POLE, 0.86f));
        l.add(p(b, 1.5f, a + 0.3f, c, 3f, b - 0.3f, W, POLE, 0.84f)); l.add(p(b, 1.5f, c + 0.3f, c, 3f, e - 0.3f, W, POLE, 0.84f));   /* a low ledger, a step up */
        l.add(p(a + 0.3f, 1.5f, b, b - 0.3f, 3f, c, W, POLE, 0.8f)); l.add(p(c + 0.3f, 1.5f, b, e - 0.3f, 3f, c, W, POLE, 0.8f));
        for (float[] q : new float[][]{{a, a}, {c, a}, {a, c}, {c, c}}) {   /* rope lashings where the ledger and the deck meet the poles */
            l.add(p(q[0] - 0.25f, 12.6f, q[1] - 0.25f, q[0] + 2.25f, 13.6f, q[1] + 2.25f, R, ROPE, 1f));
            l.add(p(q[0] - 0.25f, 8.6f, q[1] - 0.25f, q[0] + 2.25f, 9.4f, q[1] + 2.25f, R, ROPE, 0.94f));
            l.add(p(q[0] - 0.25f, 3.1f, q[1] - 0.25f, q[0] + 2.25f, 3.9f, q[1] + 2.25f, R, ROPE, 0.9f));
        }
        if (floating(meta)) {   /* hanging in the air: a frame underneath */
            l.add(p(0f, 0f, a, 16f, 1.5f, b, W, BOARD2, 0.8f)); l.add(p(0f, 0f, c, 16f, 1.5f, e, W, BOARD2, 0.8f));
            l.add(p(a, 0f, b, b, 1.5f, c, W, BOARD2, 0.76f)); l.add(p(c, 0f, b, e, 1.5f, c, W, BOARD2, 0.76f));
        }
        return MarshintineCozy.turn(l, (2 - (meta & 3)) & 3);
    }

    public static int[] iconAt(int id, int S) {
        return MarshintineHome.iconFromParts(parts(2), S, (tile, size) -> MarshintineHome.face(tile, size));
    }
}
