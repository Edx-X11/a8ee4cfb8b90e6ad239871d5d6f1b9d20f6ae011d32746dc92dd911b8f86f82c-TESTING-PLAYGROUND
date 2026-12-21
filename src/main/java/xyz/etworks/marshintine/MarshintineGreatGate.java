package xyz.etworks.marshintine;

/**
 * Alpha v0.1.46: the Great Gate. In Old Keeps of new realms the Void Gate is no longer a ring of frames round a pit
 * in the floor: it is a tall arched gateway of carved void-stone standing against the north wall of a lofty gate
 * hall. Twelve sockets are set into the hall's east and west walls, six a side. Set a Void Eye in every socket and the
 * gate wakes: a starless dark fills the arch, and stepping into it takes you to the Hollow. In the Hollow the home
 * island's gate is a smaller arch of the same stone, always open, that brings you back.
 *
 * <p>Realms made before {@link #GEN_VERSION} keep their rings (they still work); new ones build the Great Gate.
 * Gates are held as {x, y, z, type}: type 0 the old ring (y its frame height), 1 a keep's Great Gate (x, z the keep's
 * middle, y its floor), 2 the Hollow's home arch.
 */
public final class MarshintineGreatGate {
    private MarshintineGreatGate() {}

    public static final int GEN_VERSION = 127;
    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    /** States: a wall socket, a socket holding an eye, the arch's carved void-stone and its glowing rune stones. */
    public static final int S_SOCKET = 48, S_SOCKET_EYE = 49, S_ARCH = 50, S_ARCH_RUNE = 51;
    public static final int T_ARCH = 104, T_ARCH_RUNE = 105;
    public static final int RING = 0, KEEP = 1, HOME = 2;

    /** The gate hall of a Great Gate keep is taller: the arch needs the room. */
    public static final int HALL_HEIGHT = 15;
    /** The opening: |dx| <= 3, from the floor up to the arch; the arch is two blocks deep at z = plane, plane + 1. */
    public static final int HALF_WIDTH = 3, SPRING = 9;
    /** Where the arch stands in a keep's gate hall (z offset of its front face from the keep's middle). */
    public static final int KEEP_PLANE = -8;
    /** The twelve sockets (dx, dy, dz) from the keep's middle: six in each side wall. */
    public static final int[][] SOCKETS = new int[12][];
    static {
        int i = 0;
        for (int side = -1; side <= 1; side += 2) for (int dz = -6; dz <= 4; dz += 2) SOCKETS[i++] = new int[]{side * 9, 3, dz};
    }

    public static boolean isSocket(int id, int meta) { return (id & 0xFF) == STONE_HOST && (meta == S_SOCKET || meta == S_SOCKET_EYE); }
    public static boolean isEyed(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == S_SOCKET_EYE; }

    /** The top of the opening above the floor at column offset dx (a round arch on a 7-wide opening). */
    public static int openingTop(int dx) {
        int a = Math.abs(dx);
        if (a > HALF_WIDTH) return 0;
        return SPRING + (int) Math.floor(Math.sqrt(Math.max(0, 3.6 * 3.6 - a * a)));
    }

    // ---- building ---------------------------------------------------------------------------------------------------------
    /**
     * Writes an arch whose opening stands on the floor y, centred on x, its front face at z = plane (two blocks deep:
     * plane and plane + 1). The keep's gate and the Hollow's home arch share the shape.
     */
    public static void arch(MarshintineOldKeeps.Writer w, int x, int y, int plane) {
        for (int dx = -HALF_WIDTH - 2; dx <= HALF_WIDTH + 2; dx++) {
            int top = openingTop(dx), outer = Math.max(openingTop(Math.max(-HALF_WIDTH, Math.min(HALF_WIDTH, dx))), SPRING) + 2;
            for (int dy = 1; dy <= SPRING + 6; dy++) for (int dz = 0; dz <= 1; dz++) {
                boolean opening = Math.abs(dx) <= HALF_WIDTH && dy <= top;
                boolean frame = !opening && dy <= (Math.abs(dx) <= HALF_WIDTH ? top + 2 : outer);
                if (opening) w.set(x + dx, y + dy, plane + dz, MarshintineGameApp.AIR, 0);
                else if (frame) {
                    boolean rune = dz == 0 && (Math.abs(dx) == HALF_WIDTH + 1 || dy == top + 1) && (dy + dx) % 2 == 0;   // a band of runes round the opening
                    w.set(x + dx, y + dy, plane + dz, STONE_HOST, rune ? S_ARCH_RUNE : S_ARCH);
                }
            }
        }
        // a threshold of obsidian under the opening, and a keystone lantern
        for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) for (int dz = 0; dz <= 1; dz++) w.set(x + dx, y, plane + dz, STONE_HOST, MarshintineStates114.S_OBSIDIAN);
    }

    /** The gate hall fittings of a Great Gate keep (called instead of the ring). */
    static void gateHall(long seed, MarshintineOldKeeps.Keep k, MarshintineOldKeeps.Writer w) {
        int y = k.y();
        arch(w, k.x(), y, k.z() + KEEP_PLANE);
        for (int[] s : SOCKETS) {   // a socket now and then already holds an eye
            boolean eye = Math.floorMod(MarshintineOldKeeps.hash(seed, k.x() + s[0], k.z() + s[2], 0xE7F0L), 16L) == 0;
            w.set(k.x() + s[0], y + s[1], k.z() + s[2], STONE_HOST, eye ? S_SOCKET_EYE : S_SOCKET);
            w.set(k.x() + s[0] - Integer.signum(s[0]), y + s[1] - 1, k.z() + s[2], MarshintineOldKeeps.STONE_HOST, MarshintineOldKeeps.S_KEEP_BRICK);   // a little ledge under each
        }
        // tall pillars with lanterns, iron grates high in the walls
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            for (int dy = 1; dy <= HALL_HEIGHT; dy++) w.set(k.x() + sx * 7, y + dy, k.z() + sz * 6 + (sz < 0 ? 0 : 1), STONE_HOST, MarshintineOldKeeps.S_KEEP_BRICK);
            w.set(k.x() + sx * 6, y + 1, k.z() + sz * 6 + (sz < 0 ? 0 : 1), MarshintineGameApp.LANTERN, 0);
            w.set(k.x() + sx * 7, y + 9, k.z() + sz * 6 + (sz < 0 ? 1 : 0), MarshintineGameApp.LANTERN, 0);
        }
        for (int i = -6; i <= 6; i += 4) w.set(k.x() + i, y + 11, k.z() + 9, MarshintineGameApp.IRON_GRATE, 0);
    }

    // ---- state of a gate --------------------------------------------------------------------------------------------------
    /** True when all twelve sockets of the keep with middle (x, floor y, z) hold an eye. */
    public static boolean keepOpen(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        for (int[] s : SOCKETS) if (!isEyed(b.id(x + s[0], y + s[1], z + s[2]), b.meta(x + s[0], y + s[1], z + s[2]))) return false;
        return true;
    }

    /** How many of a keep's sockets hold an eye. */
    public static int eyes(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        int n = 0;
        for (int[] s : SOCKETS) if (isEyed(b.id(x + s[0], y + s[1], z + s[2]), b.meta(x + s[0], y + s[1], z + s[2]))) n++;
        return n;
    }

    /** Does the keep at (x, y, z) have a Great Gate (rather than a ring)? */
    public static boolean hasGreatGate(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        int[] s = SOCKETS[0];
        return isSocket(b.id(x + s[0], y + s[1], z + s[2]), b.meta(x + s[0], y + s[1], z + s[2]));
    }

    /** The Hollow's home arch (always open): its floor and the front face of its arch. */
    public static final int HOME_PLANE = -1;
    public static int[] homeGate() { return new int[]{MarshintineOldKeeps.HOLLOW_GATE[0], MarshintineOldKeeps.HOLLOW_TOP, MarshintineOldKeeps.HOLLOW_GATE[2], HOME}; }
    public static boolean homeOpen(MarshintineMistyVeil.Blocks b) {
        int[] g = homeGate();
        int m = b.meta(g[0] - HALF_WIDTH - 1, g[1] + 2, HOME_PLANE + 1);
        return (b.id(g[0] - HALF_WIDTH - 1, g[1] + 2, HOME_PLANE + 1) & 0xFF) == STONE_HOST && (m == S_ARCH || m == S_ARCH_RUNE);
    }

    /** Is a gate {x, y, z, type} still open? */
    public static boolean open(MarshintineMistyVeil.Blocks b, int[] g) {
        int type = g.length > 3 ? g[3] : RING;
        return switch (type) {
            case KEEP -> keepOpen(b, g[0], g[1], g[2]);
            case HOME -> homeOpen(b);
            default -> MarshintineOldKeeps.gateOpen(b, g[0], g[1], g[2]);
        };
    }

    /** The z of a gate's arch front face. */
    static int plane(int[] g) { return g[3] == KEEP ? g[2] + KEEP_PLANE : HOME_PLANE; }

    /** Is the player standing in the gate's opening (or its pit, for a ring)? */
    public static boolean inside(int[] g, double px, double py, double pz) {
        int type = g.length > 3 ? g[3] : RING;
        if (type == RING) return MarshintineOldKeeps.inGate(g[0], g[1], g[2], px, py, pz);
        int p = plane(g);
        return Math.abs(px - (g[0] + 0.5)) < HALF_WIDTH + 0.4 && pz > p - 0.2 && pz < p + 2.2 && py > g[1] + 0.5 && py < g[1] + SPRING;
    }

    /** Where you stand after coming back through a gate {x, y, z, type}: in front of the arch (or beside the ring). */
    public static double[] returnPoint(int[] g) {
        int type = g.length > 3 ? g[3] : RING;
        if (type == KEEP) return new double[]{g[0] + 0.5, g[1] + 1.05, g[2] + KEEP_PLANE + 5.5};
        return new double[]{g[0] + 0.5, g[1] + 0.05, g[2] + 3.5};
    }

    /** Light a state gives (a block id whose light colour it borrows), 0 for none: a set eye glows violet. */
    public static int lightAs(int meta) { return meta == S_SOCKET_EYE || meta == S_ARCH_RUNE ? 236 : 0; }

    // ---- art -----------------------------------------------------------------------------------------------------------------
    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = T_ARCH; i <= T_ARCH_RUNE; i++) { int[] t = MarshintineAtlasExt.tile(i); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i)); }
    }

    /** Carved void-stone: dark green-black blocks with deep joints; the rune face has a pale carved glyph. */
    public static int[] terrain16(int i) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = MarshintineOldKeeps.grain(x, y, 0xA5C + i);
            int c = MarshintineOldKeeps.shade(0xFF1A2420, 0.8f + g / 140f);
            boolean joint = y % 8 == 7 || ((y / 8) % 2 == 0 ? x % 16 == 15 : x % 16 == 7);
            if (joint) c = 0xFF0A0F0D;
            if (y % 8 == 0 && !joint) c = MarshintineOldKeeps.shade(c, 1.25f);
            if (i == T_ARCH_RUNE) {
                int dx = x - 8, dy = y - 8;
                boolean glyph = (Math.abs(dx) == 3 && Math.abs(dy) <= 4) || (dy == -4 && Math.abs(dx) <= 3) || (dx == 0 && dy >= -1 && dy <= 4) || (Math.abs(dx) == Math.abs(dy + 1) && dy < 1 && dy > -4);
                if (glyph) c = 0xFFB9A7E0;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    /** Cube tile of our states (sockets show the old socket face on every side, so they read on a wall). */
    public static int[] cubeTile(int meta, int dir) {
        return switch (meta) {
            case S_SOCKET -> MarshintineAtlasExt.tile(MarshintineOldKeeps.T_GATE_TOP);
            case S_SOCKET_EYE -> MarshintineAtlasExt.tile(MarshintineOldKeeps.T_GATE_TOP_EYE);
            case S_ARCH -> MarshintineAtlasExt.tile(T_ARCH);
            case S_ARCH_RUNE -> MarshintineAtlasExt.tile(dir <= 1 ? T_ARCH : T_ARCH_RUNE);
            default -> null;
        };
    }

    /** Item a state drops: sockets the gate frame item, the arch keep brick. */
    public static int dropFor(int meta) {
        return switch (meta) { case S_SOCKET, S_SOCKET_EYE -> MarshintineOldKeeps.VOID_GATE_FRAME; case S_ARCH, S_ARCH_RUNE -> MarshintineOldKeeps.KEEP_BRICK; default -> 0; };
    }
}
