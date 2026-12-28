package xyz.etworks.marshintine;

/**
 * Getting up and down the taller world (Alpha v0.1.18): rope coils, the grappling hook, waystone lifts, thermal
 * updrafts and the depth-slice map. The rules are pure functions over a block lookup so they can be tested without a
 * window; the game calls them from its right-click handler, its player physics and its HUD.
 */
public final class MarshintineVerticality {
    private MarshintineVerticality() {}

    public static final int ROPE_COIL = 371, GRAPPLING_HOOK = 372, WAYSTONE_LIFT = 373, DEPTH_SLICE_MAP = 374, OBSIDIAN = 375, HIGHLAND_ASH = 376;
    public static final int FIRST_ITEM = ROPE_COIL, LAST_ITEM = HIGHLAND_ASH;
    /** The rope hangs as a Timber Ladder column (it clings to any wall beside it, or hangs free). */
    public static final int ROPE_BLOCK = 70, ROPE_LENGTH = 24, ROPE_META = 8;   // state 8 marks a ladder cell as hung rope
    public static final int GRAPPLE_RANGE = 32, LIFT_SCAN = 512, UPDRAFT_REACH = 14;
    static final int AIR = 0, MAGMA = 39, STONE_HOST = 25;

    /** Block lookup (world coordinates), and a block writer for the rope. */
    public interface Blocks { int at(int x, int y, int z); default int meta(int x, int y, int z) { return 0; } }
    public interface Writer { void set(int x, int y, int z, int id); }

    /** v0.1.18 shaped recipes over the trimmed pattern p (h rows, w columns); null when none matches. */
    public static int[] recipe(int[] p, int h, int w) {
        final int WOOL = 30, IRON_ROD = 55, COBALT_INGOT = 85, ROSE = 7, SLATE = 3, MAP = 205, AMETHYST = 86;
        if (h == 3 && w == 1 && p[0] == WOOL && p[1] == WOOL && p[2] == WOOL) return new int[]{ROPE_COIL, 2};
        if (h == 3 && w == 1 && p[0] == IRON_ROD && p[1] == COBALT_INGOT && p[2] == ROPE_COIL) return new int[]{GRAPPLING_HOOK, 1};
        if (h == 2 && w == 2 && p[0] == ROSE && p[1] == ROSE && p[2] == SLATE && p[3] == SLATE) return new int[]{WAYSTONE_LIFT, 2};
        if (h == 1 && w == 2 && ((p[0] == MAP && p[1] == AMETHYST) || (p[0] == AMETHYST && p[1] == MAP))) return new int[]{DEPTH_SLICE_MAP, 1};
        return null;
    }

    // ---------------------------------------------------------------------------------------------- rope coil

    /**
     * Unrolls a rope coil from the cell (x, y, z) straight down through air (or water), at most {@link #ROPE_LENGTH}
     * blocks. Returns the number of rope blocks hung (0 when the first cell is not free).
     */
    public static int hangRope(Blocks w, Writer out, int x, int y, int z) {
        int n = 0;
        for (int yy = y; yy > y - ROPE_LENGTH && yy > InfiniteChunkWorld.floorY(); yy--) {
            int b = w.at(x, yy, z) & 0xFF;
            if (b != AIR && b != 6) break;
            out.set(x, yy, z, ROPE_BLOCK);
            n++;
        }
        return n;
    }

    /** Rolls a hanging rope back up from (x, y, z): removes the connected rope column above and below. Returns how many. */
    public static int coilRope(Blocks w, Writer out, int x, int y, int z) {
        if ((w.at(x, y, z) & 0xFF) != ROPE_BLOCK) return 0;
        int top = y; while ((w.at(x, top + 1, z) & 0xFF) == ROPE_BLOCK) top++;
        int n = 0;
        for (int yy = top; (w.at(x, yy, z) & 0xFF) == ROPE_BLOCK; yy--) { out.set(x, yy, z, AIR); n++; }
        return n;
    }

    // ---------------------------------------------------------------------------------------------- grappling hook

    /**
     * The grappling hook: casts along the look direction for a solid block within {@link #GRAPPLE_RANGE}. Returns the
     * pull velocity {vx, vy, vz} that carries the player to just short of the hit (with a little lift to clear the lip),
     * or null when nothing is in reach.
     */
    public static double[] grapple(Blocks w, double ex, double ey, double ez, double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return null;
        dx /= len; dy /= len; dz /= len;
        for (double t = 1.0; t <= GRAPPLE_RANGE; t += 0.25) {
            int bx = (int) Math.floor(ex + dx * t), by = (int) Math.floor(ey + dy * t), bz = (int) Math.floor(ez + dz * t);
            int b = w.at(bx, by, bz) & 0xFF;
            if (b != AIR && b != 6 && MarshintineBlockProps.hasCollision(b)) {
                double reach = Math.max(0.0, t - 1.2);
                double speed = Math.min(26.0, 8.0 + reach * 0.9);
                return new double[]{dx * speed, dy * speed + 4.5, dz * speed, reach};
            }
        }
        return null;
    }

    // ---------------------------------------------------------------------------------------------- waystone lifts

    public static boolean isLiftStone(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == MarshintineStates114.S_WAYSTONE_LIFT; }

    /**
     * The waystone lift: from a lift stone at (x, y, z), the next lift stone straight up (or down when {@code down})
     * in the same column within {@link #LIFT_SCAN} blocks, as the Y to stand on (one above it), or Integer.MIN_VALUE.
     * The landing must have two free blocks above the stone.
     */
    public static int liftTarget(Blocks w, int x, int y, int z, boolean down) {
        int step = down ? -1 : 1;
        for (int d = 1; d <= LIFT_SCAN; d++) {
            int yy = y + d * step;
            if (yy <= InfiniteChunkWorld.floorY() || yy >= InfiniteChunkWorld.MAX_Y - 2) break;
            if (isLiftStone(w.at(x, yy, z), w.meta(x, yy, z)) && free(w.at(x, yy + 1, z)) && free(w.at(x, yy + 2, z))) return yy + 1;
        }
        return Integer.MIN_VALUE;
    }

    static boolean free(int id) { int b = id & 0xFF; return b == AIR || !MarshintineBlockProps.hasCollision(b); }

    // ---------------------------------------------------------------------------------------------- thermal updrafts

    /**
     * Thermal updraft at a point: the rising air above open magma. Returns the upward acceleration (blocks/s^2): strong
     * just above the magma, fading to nothing {@link #UPDRAFT_REACH} blocks up; 0 when anything solid lies between.
     */
    public static double updraft(Blocks w, double px, double py, double pz) {
        int bx = (int) Math.floor(px), bz = (int) Math.floor(pz), by = (int) Math.floor(py);
        for (int d = 1; d <= UPDRAFT_REACH; d++) {
            int b = w.at(bx, by - d, bz) & 0xFF;
            if (b == MAGMA) return 34.0 * (1.0 - (d - 1) / (double) UPDRAFT_REACH);
            if (b != AIR) return 0.0;
        }
        return 0.0;
    }

    /** Applies an updraft to a vertical speed: lifts it, but never past a gentle climb of 7 blocks/s. */
    public static double liftVy(double vy, double accel, double dt) {
        if (accel <= 0) return vy;
        return Math.min(Math.max(vy, 7.0), vy + accel * dt);
    }

    // ---------------------------------------------------------------------------------------------- depth-slice map

    /**
     * A depth-slice map: an n x n top-down picture (ARGB, row-major, north up) of the single layer at Y, centred on
     * (cx, cz). Solid blocks show their map colour, open space is dark, water blue, magma glowing orange; the centre
     * is marked. Reads only loaded blocks through the lookup.
     */
    public static int[] slice(Blocks w, int cx, int y, int cz, int n) {
        int[] px = new int[n * n];
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            int x = cx + i - n / 2, z = cz + j - n / 2;
            int b = w.at(x, y, z) & 0xFF;
            int c;
            if (b == AIR) c = 0xFF14121A;
            else if (b == 6) c = 0xFF2E5C9A;
            else if (b == MAGMA) c = 0xFFF07A2A;
            else if (b == 83) c = 0xFF4A78D8;
            else if (b == 84) c = 0xFFB070E0;
            else if (b == 7) c = 0xFFF0A0D0;
            else c = switch (b) {
                case 1 -> 0xFF5E9A44; case 2 -> 0xFF7A5A3C; case 4 -> 0xFF5E4429; case 5 -> 0xFF3A6E34; case 25 -> 0xFF4A4A52;
                case 32 -> 0xFFE8ECF2; case 57 -> 0xFFD8C690; case 98 -> 0xFF8A8480; case 170 -> 0xFF2A2A2E;
                default -> 0xFF6E6A66;   // slate and everything else
            };
            px[j * n + i] = c;
        }
        int m = (n / 2) * n + n / 2;
        px[m] = 0xFFFFFFFF;
        return px;
    }
}
