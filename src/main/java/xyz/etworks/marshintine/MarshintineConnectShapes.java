package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapes of blocks that change with their neighbours (v0.1.5): slate walls, timber fences and ladders. The mesher and
 * the player's box collision both read their boxes from here, so what you see is what you bump into.
 *
 * <p>Walls and fences (dry or waterlogged) reach an arm toward each horizontal neighbour that is a wall, fence, fence
 * gate or full solid block. A wall keeps its tall 8x16x8 post at corners, ends, crossings and when a block or lantern
 * sits on top; a straight wall run shows only its 0.3125..0.6875 x 0.8125 arm. Fences always keep their post.
 * Collision is the same footprint raised to 1.5 blocks, so they cannot be hopped over.</p>
 *
 * <p>A ladder is a single quad 0.05 from the wall that holds it (the first full solid neighbour of north, south,
 * west, east; south when none).</p>
 *
 * <p>All boxes are cell-local {x0, y0, z0, x1, y1, z1}.</p>
 */
public final class MarshintineConnectShapes {
    private MarshintineConnectShapes() {}

    /** Neighbour lookup in the caller's own coordinates (mesher snapshot or world). */
    public interface Lookup { int at(int x, int y, int z); }

    public static final int SLATE_WALL = 66, TIMBER_FENCE = 67, FENCE_GATE = 68, FENCE_GATE_OPEN = 71, OLD_FENCE = 22,
            WOODEN_LADDER = 21, TIMBER_LADDER = 70, LANTERN = 82;

    public static final float WALL_ARM_LO = 0.3125f, WALL_ARM_HI = 0.6875f, WALL_ARM_H = 0.8125f;
    public static final float WALL_POST_LO = 0.25f, WALL_POST_HI = 0.75f;
    public static final float FENCE_POST_LO = 0.375f, FENCE_POST_HI = 0.625f;
    public static final float COLLIDE_H = 1.5f, LADDER_OFFSET = 0.05f;

    /** Directions N, S, W, E as {dx, dz}. */
    static final int[][] DIRS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    static int dry(int id) { return MarshintineWaterlogging.dryOf(id & 0xFF); }

    public static boolean isWall(int id) { return dry(id) == SLATE_WALL; }
    public static boolean isFence(int id) { int d = dry(id); return d == TIMBER_FENCE || d == OLD_FENCE; }
    public static boolean isGate(int id) { int d = dry(id); return d == FENCE_GATE || d == FENCE_GATE_OPEN; }
    public static boolean isLadder(int id) { int d = id & 0xFF; return d == WOODEN_LADDER || d == TIMBER_LADDER || d == MarshintineNewBlocks.VINES; }   // vines climb like ladders (v0.1.6)
    /** Blocks whose shape (and collision) comes from this class. */
    public static boolean isShaped(int id) { return isWall(id) || isFence(id) || isCake(id) || isGrate(id); }

    /** Iron Grate / Bars (44, visual polish): a 2/16 thin pane of bars that reaches toward its neighbours like a wall. */
    public static final int IRON_GRATE = 44;
    public static final float PANE_LO = 7f / 16f, PANE_HI = 9f / 16f;
    public static boolean isGrate(int id) { int b = id & 0xFF; return b == IRON_GRATE || b == GLASS_PANE; }   // v0.1.13: glass panes join up the same way
    public static final int GLASS_PANE = 69;

    /** Placed cake, 208 (7 slices) .. 214 (1 slice) (v0.1.5). */
    public static boolean isCake(int id) { int b = id & 0xFF; return b >= 208 && b <= 214; }

    /** Slices left on a placed cake. */
    public static int cakeSlices(int id) { return 7 - ((id & 0xFF) - 208); }

    /** The cake box: 14/16 wide, half a block tall, eaten from the west side one 2/16 slice at a time. */
    public static float[] cakeBox(int id) { float x0 = 1f / 16f + (7 - cakeSlices(id)) * 2f / 16f; return new float[]{x0, 0f, 1f / 16f, 15f / 16f, 0.5f, 15f / 16f}; }

    /** True when a wall or fence arm reaches toward this neighbour. */
    public static boolean connectsTo(int n) {
        int b = n & 0xFF;
        if (b == 0) return false;
        if (isWall(b) || isFence(b) || isGate(b) || isGrate(b)) return true;
        return MarshintineBlockProps.isFullCube(b) && MarshintineBlockProps.hasCollision(b) && b != 156 && !isLadder(b);
    }

    /** Arm mask: bit 0 north, 1 south, 2 west, 3 east. */
    public static int arms(Lookup l, int x, int y, int z) {
        int m = 0;
        for (int i = 0; i < 4; i++) if (connectsTo(l.at(x + DIRS[i][0], y, z + DIRS[i][1]))) m |= 1 << i;
        return m;
    }

    /** True when a wall shows its tall post: anything but a straight run, or a block / lantern on top. */
    public static boolean wallPost(int arms, int above) {
        int a = above & 0xFF;
        if (a != 0 && a != 6 && (MarshintineBlockProps.hasCollision(a) || a == LANTERN)) return true;
        return !(arms == 0b0011 || arms == 0b1100);
    }

    /** Visible boxes of a wall or fence. */
    public static List<float[]> boxes(int id, Lookup l, int x, int y, int z) {
        return build(id, arms(l, x, y, z), l.at(x, y + 1, z), false);
    }

    /** Collision boxes of a wall or fence (footprint raised to 1.5). */
    public static List<float[]> collisionBoxes(int id, Lookup l, int x, int y, int z) {
        if (isCake(id)) return List.of(cakeBox(id));
        return build(id, arms(l, x, y, z), l.at(x, y + 1, z), true);
    }

    public static List<float[]> build(int id, int arms, int above, boolean collision) {
        if (isGrate(id)) return pane(arms);
        List<float[]> out = new ArrayList<>(5);
        boolean wall = isWall(id);
        float postLo = wall ? WALL_POST_LO : FENCE_POST_LO, postHi = wall ? WALL_POST_HI : FENCE_POST_HI;
        boolean post = !wall || wallPost(arms, above);
        if (post) out.add(new float[]{postLo, 0f, postLo, postHi, collision ? COLLIDE_H : 1f, postHi});
        if (wall) {
            float lo = WALL_ARM_LO, hi = WALL_ARM_HI, h = collision ? COLLIDE_H : WALL_ARM_H;
            if (!post && arms == 0b0011) { out.add(new float[]{lo, 0f, 0f, hi, h, 1f}); return out; }
            if (!post && arms == 0b1100) { out.add(new float[]{0f, 0f, lo, 1f, h, hi}); return out; }
            if ((arms & 1) != 0) out.add(new float[]{lo, 0f, 0f, hi, h, postLo});
            if ((arms & 2) != 0) out.add(new float[]{lo, 0f, postHi, hi, h, 1f});
            if ((arms & 4) != 0) out.add(new float[]{0f, 0f, lo, postLo, h, hi});
            if ((arms & 8) != 0) out.add(new float[]{postHi, 0f, lo, 1f, h, hi});
        } else if (collision) {
            float lo = FENCE_POST_LO, hi = FENCE_POST_HI;
            if ((arms & 1) != 0) out.add(new float[]{lo, 0f, 0f, hi, COLLIDE_H, lo});
            if ((arms & 2) != 0) out.add(new float[]{lo, 0f, hi, hi, COLLIDE_H, 1f});
            if ((arms & 4) != 0) out.add(new float[]{0f, 0f, lo, lo, COLLIDE_H, hi});
            if ((arms & 8) != 0) out.add(new float[]{hi, 0f, lo, 1f, COLLIDE_H, hi});
        } else {   // two rails per arm
            float lo = 0.4375f, hi = 0.5625f;
            for (float[] r : new float[][]{{0.375f, 0.5625f}, {0.75f, 0.9375f}}) {
                if ((arms & 1) != 0) out.add(new float[]{lo, r[0], 0f, hi, r[1], FENCE_POST_LO});
                if ((arms & 2) != 0) out.add(new float[]{lo, r[0], FENCE_POST_HI, hi, r[1], 1f});
                if ((arms & 4) != 0) out.add(new float[]{0f, r[0], lo, FENCE_POST_LO, r[1], hi});
                if ((arms & 8) != 0) out.add(new float[]{FENCE_POST_HI, r[0], lo, 1f, r[1], hi});
            }
        }
        return out;
    }

    /**
     * The bars of an Iron Grate: a thin post plus a pane toward each connected side; a lone grate (nothing beside it)
     * shows both crossing panes so it never vanishes, and a straight run is one unbroken pane.
     */
    public static List<float[]> pane(int arms) {
        List<float[]> out = new ArrayList<>(5);
        float lo = PANE_LO, hi = PANE_HI;
        if (arms == 0) { out.add(new float[]{0f, 0f, lo, 1f, 1f, hi}); out.add(new float[]{lo, 0f, 0f, hi, 1f, lo}); out.add(new float[]{lo, 0f, hi, hi, 1f, 1f}); return out; }
        if (arms == 0b0011) { out.add(new float[]{lo, 0f, 0f, hi, 1f, 1f}); return out; }
        if (arms == 0b1100) { out.add(new float[]{0f, 0f, lo, 1f, 1f, hi}); return out; }
        out.add(new float[]{lo, 0f, lo, hi, 1f, hi});
        if ((arms & 1) != 0) out.add(new float[]{lo, 0f, 0f, hi, 1f, lo});
        if ((arms & 2) != 0) out.add(new float[]{lo, 0f, hi, hi, 1f, 1f});
        if ((arms & 4) != 0) out.add(new float[]{0f, 0f, lo, lo, 1f, hi});
        if ((arms & 8) != 0) out.add(new float[]{hi, 0f, lo, 1f, 1f, hi});
        return out;
    }

    /** Index into {@link #DIRS} of the wall holding a ladder (1 = south when nothing holds it). */
    public static int ladderFacing(Lookup l, int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            int n = l.at(x + DIRS[i][0], y, z + DIRS[i][1]) & 0xFF;
            if (n != 0 && MarshintineBlockProps.isFullCube(n) && MarshintineBlockProps.hasCollision(n)) return i;
        }
        return 1;
    }

    /**
     * The ladder quad's four corners (cell-local x, y, z each), wound to face away from its wall, bottom-left first.
     */
    public static float[][] ladderQuad(int facing) {
        float o = LADDER_OFFSET;
        return switch (facing) {
            case 0 -> new float[][]{{1, 0, o}, {0, 0, o}, {0, 1, o}, {1, 1, o}};             // wall north, faces south
            case 2 -> new float[][]{{o, 0, 0}, {o, 0, 1}, {o, 1, 1}, {o, 1, 0}};             // wall west, faces east
            case 3 -> new float[][]{{1 - o, 0, 1}, {1 - o, 0, 0}, {1 - o, 1, 0}, {1 - o, 1, 1}}; // wall east, faces west
            default -> new float[][]{{0, 0, 1 - o}, {1, 0, 1 - o}, {1, 1, 1 - o}, {0, 1, 1 - o}}; // wall south, faces north
        };
    }

    /** True when the axis-aligned box (world coords) overlaps a shaped block's collision at cell (x, y, z). */
    public static boolean boxHits(int id, Lookup l, int x, int y, int z,
                                  double ax0, double ay0, double az0, double ax1, double ay1, double az1) {
        final double e = 1e-6;
        for (float[] b : collisionBoxes(id, l, x, y, z)) {
            if (ax1 > x + b[0] + e && ax0 < x + b[3] - e && ay1 > y + b[1] + e && ay0 < y + b[4] - e
                    && az1 > z + b[2] + e && az0 < z + b[5] - e) return true;
        }
        return false;
    }
}
