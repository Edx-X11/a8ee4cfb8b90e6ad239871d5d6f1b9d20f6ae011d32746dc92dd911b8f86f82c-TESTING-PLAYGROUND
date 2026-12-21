package xyz.etworks.marshintine;

/**
 * Alpha v0.1.45: the BIOSPHERES world type. The whole overworld becomes a sky full of glass domes floating over a
 * calm sea, each holding a slice of the Highlands (meadow, loch, pinewood, heather moor, snowcap, autumn wood or
 * sands), all joined by rope bridges. Small ore orbs hang between them. You start in a meadow dome at the middle.
 *
 * <p>Our own design after the biosphere world idea of the developer's own Minecraft mod (none of its code or art is
 * used). The domes are written by {@link MarshintineHollowSpheres#write}; this class lays out the grid, the sea, the
 * bridges and the orbs.
 */
public final class MarshintineBiosphereWorld {
    private MarshintineBiosphereWorld() {}

    /** One sphere per CELL x CELL square. */
    public static final int CELL = 56, SEA_FLOOR = 24, SEA_LEVEL = 48;
    static final int SPAWN_Y = 84;

    /** The sphere of a grid cell (every cell has one). The middle one is always a meadow, so the start is gentle. */
    public static MarshintineHollowSpheres.Sphere sphere(long seed, int gx, int gz) {
        if (gx == 0 && gz == 0) return new MarshintineHollowSpheres.Sphere(CELL / 2, SPAWN_Y - 4, CELL / 2, 16, MarshintineHollowSpheres.MEADOW);
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xB105B105L);
        int r = 10 + (int) Math.floorMod(h >>> 4, 11L);
        int m = r + 3;
        int x = gx * CELL + m + (int) Math.floorMod(h >>> 12, (long) (CELL - 2 * m + 1)), z = gz * CELL + m + (int) Math.floorMod(h >>> 24, (long) (CELL - 2 * m + 1));
        double n = MarshintineHollowBiomes.noise(seed, gx, gz, 4.0, 0xB1057);   // heights drift slowly across the grid, so neighbours stay close
        int y = 70 + (int) Math.round(n * 22) + (int) Math.floorMod(h >>> 36, 3L) - 1;
        int kind = (int) Math.floorMod(h >>> 46, 7L);
        return new MarshintineHollowSpheres.Sphere(x, y, z, r, kind);
    }

    /** The ore orb of a cell, if any: {x, y, z, r, kind}, set off between the spheres. */
    static int[] orb(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, 0xB1050BB0L);
        if (Math.floorMod(h, 100L) >= 35) return null;
        int x = gx * CELL + (int) Math.floorMod(h >>> 8, 6L), z = gz * CELL + (int) Math.floorMod(h >>> 16, 6L);   // near the cell corner, away from bridges
        int y = 60 + (int) Math.floorMod(h >>> 24, 60L), r = 2 + (int) Math.floorMod(h >>> 32, 2L);
        int roll = (int) Math.floorMod(h >>> 40, 100L);
        return new int[]{x, y, z, r, roll < 45 ? MarshintineOreOrbs.COBALT : roll < 75 ? MarshintineOreOrbs.AMETHYST : roll < 95 ? MarshintineOreOrbs.ROSE : MarshintineOreOrbs.VOIDSILVER};
    }

    /** Where a new Biospheres realm starts (feet), on the grass of the middle dome. */
    public static double[] spawn() { return new double[]{CELL / 2 + 0.5, SPAWN_Y - 1, CELL / 2 + 3.5}; }

    // ---- writing a chunk ----------------------------------------------------------------------------------------------------
    public static void generate(InfiniteChunkWorld.Chunk c, long seed) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {   // the sea: a sandy floor under calm water
            c.set(lx, SEA_FLOOR - 1, lz, (byte) 170);
            long h = MarshintineOldKeeps.hash(seed, x0 + lx, z0 + lz, 0x5EA);
            c.set(lx, SEA_FLOOR, lz, (byte) ((h & 7) == 0 ? MarshintineGameApp.GRAVEL : MarshintineGameApp.GRAVISAND));
            for (int y = SEA_FLOOR + 1; y <= SEA_LEVEL; y++) c.set(lx, y, lz, (byte) MarshintineGameApp.WATER);
        }
        int gx0 = Math.floorDiv(x0, CELL), gz0 = Math.floorDiv(z0, CELL), gx1 = Math.floorDiv(x0 + 15, CELL), gz1 = Math.floorDiv(z0 + 15, CELL);
        for (int gx = gx0 - 1; gx <= gx1; gx++) for (int gz = gz0 - 1; gz <= gz1; gz++) {
            if (gx >= gx0 && gz >= gz0) MarshintineHollowSpheres.write(c, seed, sphere(seed, gx, gz), 5, true);
        }
        if (gx0 <= 0 && gx1 >= 0 && gz0 <= 0 && gz1 >= 0) glade(c, seed);
        for (int gx = gx0 - 1; gx <= gx1; gx++) for (int gz = gz0 - 1; gz <= gz1; gz++) {   // bridges east and south from each sphere
            MarshintineHollowSpheres.Sphere a = sphere(seed, gx, gz);
            bridge(c, seed, a, sphere(seed, gx + 1, gz));
            bridge(c, seed, a, sphere(seed, gx, gz + 1));
        }
        for (int gx = gx0; gx <= gx1 + 1; gx++) for (int gz = gz0; gz <= gz1 + 1; gz++) {
            int[] o = orb(seed, gx, gz);
            if (o != null) orb(c, seed, o);
        }
    }

    /** A clear glade round the start, so no new player lands in a tree. */
    static void glade(InfiniteChunkWorld.Chunk c, long seed) {
        double[] sp = spawn();
        MarshintineHollowSpheres.Sphere s = sphere(seed, 0, 0);
        for (int x = (int) sp[0] - 4; x <= (int) sp[0] + 4; x++) for (int z = (int) sp[2] - 4; z <= (int) sp[2] + 4; z++) {
            if (Math.hypot(x + 0.5 - sp[0], z + 0.5 - sp[2]) > 4.2) continue;
            for (int y = s.y() - 2; y < s.y() + s.r() - 3; y++) {
                int lx = x - c.cx * 16, lz = z - c.cz * 16;
                if (lx < 0 || lx > 15 || lz < 0 || lz > 15) continue;
                int id = c.get(lx, y, lz) & 0xFF;
                if (id == MarshintineGameApp.LOG || id == MarshintineGameApp.LEAVES) c.set(lx, y, lz, (byte) 0);
            }
        }
    }

    /** A rope bridge from rim to rim between two spheres, through a doorway in each dome. */
    static void bridge(InfiniteChunkWorld.Chunk c, long seed, MarshintineHollowSpheres.Sphere a, MarshintineHollowSpheres.Sphere b) {
        double len = Math.hypot(b.x() - a.x(), b.z() - a.z());
        double ux = (b.x() - a.x()) / len, uz = (b.z() - a.z()) / len;
        double s1 = a.r() - 3, s2 = len - b.r() + 3;   // from a little inside one dome to a little inside the other
        int ya = a.y() + 1, yb = b.y() + 1;
        int x0 = c.cx * 16, z0 = c.cz * 16;
        double mx = x0 + 8 - a.x(), mz = z0 + 8 - a.z();
        double ms = mx * ux + mz * uz, md = Math.abs(mx * uz - mz * ux);
        if (md > 14 || ms < s1 - 14 || ms > s2 + 14) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            double px = x0 + lx + 0.5 - a.x(), pz = z0 + lz + 0.5 - a.z();
            double s = px * ux + pz * uz, d = Math.abs(px * uz - pz * ux);
            if (s < s1 || s > s2 || d > 1.95) continue;
            double t = (s - s1) / Math.max(1, s2 - s1);
            int y = (int) Math.round(ya + (yb - ya) * t - Math.min(3, (s2 - s1) / 14.0) * Math.sin(Math.PI * t));
            int x = x0 + lx, z = z0 + lz;
            boolean inA = Math.hypot(x + 0.5 - a.x(), z + 0.5 - a.z()) < a.r() - 2.2, inB = Math.hypot(x + 0.5 - b.x(), z + 0.5 - b.z()) < b.r() - 2.2;
            if (inA || inB) continue;   // the dome's own floor carries you from here
            if (d <= 1.05) {
                MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.PLANKS, 0);
                for (int k = 1; k <= 3; k++) MarshintineOldKeeps.local(c, x, y + k, z, MarshintineGameApp.AIR, 0);
            } else {
                MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.PLANKS, 0);
                MarshintineOldKeeps.local(c, x, y + 1, z, MarshintineGameApp.TIMBER_FENCE, 0);
                MarshintineOldKeeps.local(c, x, y + 2, z, MarshintineGameApp.AIR, 0);
                MarshintineOldKeeps.local(c, x, y + 3, z, MarshintineGameApp.AIR, 0);
            }
        }
    }

    static void orb(InfiniteChunkWorld.Chunk c, long seed, int[] o) {
        int ox = o[0], oy = o[1], oz = o[2], r = o[3];
        for (int x = ox - r; x <= ox + r; x++) for (int z = oz - r; z <= oz + r; z++) for (int y = oy - r; y <= oy + r; y++) {
            double d = Math.sqrt((x - ox) * (x - ox) + (y - oy) * (y - oy) + (z - oz) * (z - oz));
            if (d > r + 0.4) continue;
            long h = MarshintineOldKeeps.hash(seed, x, (long) y * 4096 + z, 0xB10B);
            if (d > r - 0.6 && Math.floorMod(h, 100L) < 55) MarshintineOldKeeps.local(c, x, y, z, MarshintineGameApp.CLEAR_GLASS, 0);
            else MarshintineOreOrbs.ore(c, x, y, z, o[4]);
        }
    }

    // ---- life -------------------------------------------------------------------------------------------------------------------
    /** The sphere nearest the player (within 40 blocks of its centre), for spawning animals. */
    public static MarshintineHollowSpheres.Sphere near(long seed, double px, double pz) {
        MarshintineHollowSpheres.Sphere best = null; double bd = 40;
        int gx = Math.floorDiv((int) Math.floor(px), CELL), gz = Math.floorDiv((int) Math.floor(pz), CELL);
        for (int i = gx - 1; i <= gx + 1; i++) for (int j = gz - 1; j <= gz + 1; j++) {
            MarshintineHollowSpheres.Sphere s = sphere(seed, i, j);
            double d = Math.hypot(s.x() + 0.5 - px, s.z() + 0.5 - pz);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }
}
