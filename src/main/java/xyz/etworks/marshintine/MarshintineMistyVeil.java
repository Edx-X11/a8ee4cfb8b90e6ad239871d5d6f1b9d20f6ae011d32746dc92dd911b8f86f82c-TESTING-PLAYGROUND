package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.9: the Misty Veil, a second dimension reached through standing-stone portals.
 *
 * <p><b>Portals</b>: a ring of Slate Megaliths and/or Runestone Blocks (block 255, states 0 and 1) standing upright,
 * 4 wide and 5 tall (an opening 2 wide and 3 tall), along X or Z. At least two of the stones must be Runestone Blocks.
 * Right-click the frame with a Skeer Shard to wake it: a veil of mist fills the opening. Stand in it for two
 * seconds to cross. The way back opens where you arrive (same X and Z, its own frame).
 *
 * <p><b>The Misty Veil</b>: pale moorland under a heavy white haar, wide and gently rolling at about Y 70, bare of
 * trees, with mossy outcrops, still silver lochs, lichen-lit standing stones and broken cairns. Two places matter:
 * <ul>
 *   <li>the <b>Great Cairn</b> (a ring of megaliths round a stone dais, centred at {@link #CAIRN}) where the Cairn
 *       Colossus wakes;</li>
 *   <li>the <b>Abyssal Loch</b> (a round loch 40 deep, centred at {@link #LOCH}) where the Loch Leviathan lives.</li>
 * </ul>
 * Chunks are saved in {@code realms/<name>_<seed>/dimensions/misty_veil/region}.
 */
public final class MarshintineMistyVeil {
    private MarshintineMistyVeil() {}

    public static final int OVERWORLD = 0, VEIL = 1;
    public static final String DIR = "misty_veil";
    public static final int[] CAIRN = {96, 0}, LOCH = {-120, 72};
    public static final int CAIRN_R = 14, LOCH_R = 26, GROUND = 70;
    static final byte AIR = 0, STONE = 3, WATER = 6, MOSS = 94, LICHEN = 95, MOSSY = (byte) 172, COBBLE = (byte) 171, PEAT = (byte) 232, GRAVEL = (byte) 98,
            BEDROCK = (byte) 170, STANDING = (byte) 255, CRYSTAL_LAMP = 49, SNOW = 32;

    // ------------------------------------------------------------------------------------------
    // Terrain
    // ------------------------------------------------------------------------------------------

    static double noise(long seed, double x, double z) {
        double s = 0, amp = 1, f = 1 / 90.0;
        for (int o = 0; o < 4; o++) { s += amp * value(seed + o * 7919, x * f, z * f); amp *= 0.5; f *= 2; }
        return s;
    }

    static double value(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = h(seed, x0, z0), b = h(seed, x0 + 1, z0), c = h(seed, x0, z0 + 1), d = h(seed, x0 + 1, z0 + 1);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    static double h(long seed, int x, int z) {
        long v = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        v = (v ^ (v >>> 31)) * 0xBF58476D1CE4E5B9L; v ^= v >>> 29;
        return ((v >>> 11) & 0xFFFFF) / (double) 0xFFFFF * 2 - 1;
    }

    /** Ground height of the moor (before lochs). */
    public static int height(long seed, int x, int z) {
        double n = noise(seed ^ 0x5EA7L, x, z);
        int y = GROUND + (int) Math.round(n * 7);
        double dc = Math.hypot(x - CAIRN[0], z - CAIRN[1]);
        if (dc < CAIRN_R + 8) y = (int) Math.round(GROUND + 2 + (y - GROUND - 2) * Math.min(1, Math.max(0, (dc - CAIRN_R) / 8)));   // level ground round the cairn
        return y;
    }

    static boolean loch(long seed, int x, int z) {
        double dl = Math.hypot(x - LOCH[0], z - LOCH[1]);
        if (dl < LOCH_R) return true;
        return noise(seed ^ 0x10C4L, x, z) > 0.62;   // small still lochs scattered over the moor
    }

    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        int bx = c.cx * 16, bz = c.cz * 16;
        Random r = new Random(seed ^ (c.cx * 341873128712L + c.cz * 132897987541L) ^ 0x7E11L);
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz, top = height(seed, x, z);
            boolean water = loch(seed, x, z);
            double dl = Math.hypot(x - LOCH[0], z - LOCH[1]);
            int floor = water ? (dl < LOCH_R ? GROUND - 6 - (int) Math.round((1 - dl / LOCH_R) * 34) : top - 3) : top;
            for (int y = InfiniteChunkWorld.BASE_MIN_Y; y <= Math.max(floor, GROUND - 1); y++) {   // v0.1.18: the Veil keeps its -100 floor
                byte b;
                if (y <= InfiniteChunkWorld.BASE_MIN_Y + 1) b = BEDROCK;
                else if (y > floor) b = WATER;
                else if (y == floor) b = water ? GRAVEL : MOSS;
                else if (y > floor - 3) b = water ? GRAVEL : PEAT;
                else b = STONE;
                if (water && y > floor && y > GROUND - 1) b = AIR;
                c.set(lx, y, lz, b);
            }
            // outcrops, lichen and lone standing stones
            if (!water) {
                double o = noise(seed ^ 0x0C7L, x * 2.0, z * 2.0);
                if (o > 0.55) { int hgt = 1 + (int) ((o - 0.55) * 12); for (int y = top + 1; y <= top + hgt; y++) c.set(lx, y, lz, r.nextInt(3) == 0 ? MOSSY : STONE); }
                else if (r.nextInt(400) == 0) { for (int y = top + 1; y <= top + 3; y++) c.set(lx, y, lz, STANDING); c.set(lx, top + 4, lz, LICHEN); }
            }
        }
        cairn(c, seed);
    }

    /** The Great Cairn: a ring of megaliths and runestones round a raised dais. */
    static void cairn(InfiniteChunkWorld.Chunk c, long seed) {
        int bx = c.cx * 16, bz = c.cz * 16;
        if (bx > CAIRN[0] + CAIRN_R + 2 || bx + 15 < CAIRN[0] - CAIRN_R - 2 || bz > CAIRN[1] + CAIRN_R + 2 || bz + 15 < CAIRN[1] - CAIRN_R - 2) return;
        int g = GROUND + 2;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz;
            double d = Math.hypot(x - CAIRN[0], z - CAIRN[1]);
            if (d > CAIRN_R + 1) continue;
            for (int y = g + 1; y < g + 12; y++) c.set(lx, y, lz, AIR);
            c.set(lx, g, lz, d < 5 ? COBBLE : MOSS);
            if (d < 5) c.set(lx, g + 1, lz, d < 4 ? MOSSY : AIR);
            int ang = (int) Math.round(Math.toDegrees(Math.atan2(z - CAIRN[1], x - CAIRN[0])) + 360) % 360;
            if (Math.abs(d - CAIRN_R) < 0.7 && ang % 30 < 8) {
                for (int y = g + 1; y <= g + 5; y++) { c.set(lx, y, lz, STANDING); if (ang % 60 < 8) c.setMeta(lx, y, lz, MarshintineBlockStates.STONE_RUNESTONE); }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Portals
    // ------------------------------------------------------------------------------------------

    /** A lit portal: the opening's lower corner, its axis (true = along X), in a dimension. */
    public static final class Portal {
        public final int dim, x, y, z; public final boolean alongX;
        public Portal(int dim, int x, int y, int z, boolean alongX) { this.dim = dim; this.x = x; this.y = y; this.z = z; this.alongX = alongX; }
        public boolean inside(double px, double py, double pz) {
            int bx = (int) Math.floor(px), by = (int) Math.floor(py), bz = (int) Math.floor(pz);
            if (by < y || by > y + 2) return false;
            return alongX ? (bz == z && bx >= x && bx <= x + 1) : (bx == x && bz >= z && bz <= z + 1);
        }
        public double cx() { return alongX ? x + 1 : x + 0.5; }
        public double cz() { return alongX ? z + 0.5 : z + 1; }
    }

    public interface Blocks { int id(int x, int y, int z); int meta(int x, int y, int z); }

    static boolean stone(Blocks b, int x, int y, int z) { return b.id(x, y, z) == (STANDING & 0xFF) && b.meta(x, y, z) <= MarshintineBlockStates.STONE_RUNESTONE; }

    /**
     * Finds a frame that includes the clicked stone: every opening (2 wide, 3 tall) the click could border is tried.
     * Returns the opening's portal, or null when no complete frame with 2+ runestones is there.
     */
    public static Portal findFrame(Blocks b, int dim, int cx, int cy, int cz) {
        for (int axis = 0; axis < 2; axis++) {
            boolean ax = axis == 0;
            for (int ox = -2; ox <= 1; ox++) for (int oy = -3; oy <= 1; oy++) {
                int x0 = ax ? cx + ox : cx, z0 = ax ? cz : cz + ox, y0 = cy + oy;
                if (frameOk(b, x0, y0, z0, ax)) return new Portal(dim, x0, y0, z0, ax);
            }
        }
        return null;
    }

    /** True when (x0,y0,z0) is the lower corner of an empty 2x3 opening fully framed by stones. */
    public static boolean frameOk(Blocks b, int x0, int y0, int z0, boolean ax) {
        int runes = 0;
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) {
            int x = ax ? x0 + i : x0, z = ax ? z0 : z0 + i, y = y0 + j;
            boolean edge = i == -1 || i == 2 || j == -1 || j == 3, corner = (i == -1 || i == 2) && (j == -1 || j == 3);
            if (edge) {
                if (corner) continue;   // corners are optional
                if (!stone(b, x, y, z)) return false;
                if (b.meta(x, y, z) == MarshintineBlockStates.STONE_RUNESTONE) runes++;
            } else if (b.id(x, y, z) != 0) return false;
        }
        return runes >= 2;
    }

    /** Builds a return frame (megaliths, runestones at the sides) around an opening at the arrival spot. */
    public static List<int[]> returnFrame(int x0, int y0, int z0, boolean ax) {
        List<int[]> out = new ArrayList<>();
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 3; j++) {
            int x = ax ? x0 + i : x0, z = ax ? z0 : z0 + i, y = y0 + j;
            boolean edge = i == -1 || i == 2 || j == -1 || j == 3;
            out.add(new int[]{x, y, z, edge ? (STANDING & 0xFF) : 0, edge && (i == -1 || i == 2) && j == 1 ? MarshintineBlockStates.STONE_RUNESTONE : 0});
        }
        return out;
    }
}
