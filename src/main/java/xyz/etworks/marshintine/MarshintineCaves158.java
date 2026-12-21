package xyz.etworks.marshintine;

import java.util.Random;

/**
 * Alpha v0.1.58: the cave system upgrade. On top of the old noise tunnels, new realms get:
 * <ul>
 *   <li><b>Winding tunnels.</b> Classic carved caves: a tunnel starts somewhere in a chunk and wanders off for up to a
 *   hundred blocks or more, rising and falling, swelling and narrowing, splitting into forks now and then, and running
 *   on across chunk borders as though they were not there. Where one comes up under a hillside it breaks out into a
 *   cave mouth.</li>
 *   <li><b>Rooms.</b> Many tunnel systems start in a broad, flat-floored room that several tunnels lead away from.</li>
 *   <li><b>Pillar Halls.</b> Rarely, deep down (Y -90 .. -10), a great cavern dozens of blocks across, its roof held up
 *   by thick stone pillars, with a lava pool or two at the very bottom.</li>
 * </ul>
 * Every tunnel is worked out from the seed and the chunk it starts in alone, so each chunk carves its share of every
 * tunnel passing through it and the pieces meet exactly. Carving follows the old rules: never under or beside water,
 * never through a thin roof under the sea. Written from scratch. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineCaves158 {
    private MarshintineCaves158() {}

    public static final int GEN_VERSION = 134;
    /** How far (in chunks) a tunnel may reach from the chunk it starts in. */
    public static final int RANGE = 8;
    static final long S_WORM = 0x574F524D31L, S_HALL = 0x48414C4C31L;
    static final byte AIR = 0, STONE = 3, DIRT = 2, GRASS = 1, LAVA_POOL = 39;   // magma stands in for lava pools, as in the old deep caves
    public static final int HALL_CELL = 288;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.useCaves; }

    /** Carves this chunk's share of every tunnel and hall that reaches it. */
    public static void carve(InfiniteChunkWorld.Chunk c, long seed, MarshintineWorldgenSettings s, MarshintineTerrainGen.ColumnInfo[] col) {
        int minY = Math.max(s.caveMinY, InfiniteChunkWorld.BASE_MIN_Y + 5);
        Carver k = new Carver(c, col, minY);
        for (int sx = c.cx - RANGE; sx <= c.cx + RANGE; sx++) for (int sz = c.cz - RANGE; sz <= c.cz + RANGE; sz++) {
            Random r = sourceRng(seed, sx, sz);
            if (r.nextInt(6) != 0) continue;   // one chunk in six starts a system
            int systems = 1 + r.nextInt(r.nextInt(3) + 1);
            for (int i = 0; i < systems; i++) {
                double x = sx * 16 + r.nextInt(16), z = sz * 16 + r.nextInt(16);
                double y = -80 + r.nextInt(r.nextInt(190) + 8);   // biased low, up to y ~ 118
                int tunnels = 1;
                if (r.nextInt(4) == 0) {   // a room with tunnels leading away
                    double rw = 4 + r.nextDouble() * 5, rh = 2.6 + r.nextDouble() * 2;
                    k.blob(x, y, z, rw, rh, true);
                    tunnels += 1 + r.nextInt(3);
                }
                for (int t = 0; t < tunnels; t++) {
                    double yaw = r.nextDouble() * Math.PI * 2, pitch = (r.nextDouble() - 0.5) * 0.5;
                    double width = 1.0 + r.nextDouble() * 2.2 + (r.nextInt(10) == 0 ? r.nextDouble() * 2.5 : 0);
                    int len = 70 + r.nextInt(60);
                    worm(k, r.nextLong(), sx * 16 + 8, sz * 16 + 8, x, y, z, yaw, pitch, width, len, true);
                }
            }
        }
        halls(k, seed, c);
    }

    static Random sourceRng(long seed, int sx, int sz) {
        return new Random(seed ^ S_WORM ^ (sx * 341873128712L) ^ (sz * 132897987541L));
    }

    /** One tunnel: a random walk whose radius swells in the middle and tapers at the ends; may fork once. */
    static void worm(Carver k, long wseed, double ox, double oz, double x, double y, double z, double yaw, double pitch, double width, int len, boolean mayFork) {
        Random r = new Random(wseed);
        double dYaw = 0, dPitch = 0;
        int fork = mayFork && width > 1.4 ? len / 4 + r.nextInt(len / 2) : -1;
        boolean steep = r.nextInt(6) == 0;
        double reach = RANGE * 16 - 12;
        for (int i = 0; i < len; i++) {
            double rad = 1.4 + Math.sin(Math.PI * i / len) * width;
            double rv = rad * (steep ? 0.92 : 0.72);
            double cp = Math.cos(pitch);
            x += Math.cos(yaw) * cp; z += Math.sin(yaw) * cp; y += Math.sin(pitch);
            pitch *= steep ? 0.92 : 0.7;
            pitch += dPitch * 0.1; yaw += dYaw * 0.1;
            dPitch = dPitch * 0.9 + (r.nextDouble() - r.nextDouble()) * r.nextDouble() * 2;
            dYaw = dYaw * 0.75 + (r.nextDouble() - r.nextDouble()) * r.nextDouble() * 4;
            if (i == fork) {
                worm(k, r.nextLong(), ox, oz, x, y, z, yaw - Math.PI / 2, pitch / 3, r.nextDouble() * 0.5 + width * 0.6, len - i, false);
                worm(k, r.nextLong(), ox, oz, x, y, z, yaw + Math.PI / 2, pitch / 3, r.nextDouble() * 0.5 + width * 0.6, len - i, false);
                return;
            }
            if (Math.hypot(x - ox, z - oz) > reach) return;
            if (y < k.minY - 4) { pitch = Math.abs(pitch) + 0.2; }
            if (r.nextInt(4) == 0 && rad < 2.2) continue;   // a little roughness: skip some small steps
            k.blob(x, y, z, rad, rv, false);
        }
    }

    /** Pillar Halls: rare great caverns deep down, a pure function of position (no neighbours needed). */
    static void halls(Carver k, long seed, InfiniteChunkWorld.Chunk c) {
        int bx = c.cx * 16, bz = c.cz * 16;
        int gx0 = Math.floorDiv(bx - 60, HALL_CELL), gx1 = Math.floorDiv(bx + 76, HALL_CELL);
        int gz0 = Math.floorDiv(bz - 60, HALL_CELL), gz1 = Math.floorDiv(bz + 76, HALL_CELL);
        for (int gx = gx0; gx <= gx1; gx++) for (int gz = gz0; gz <= gz1; gz++) {
            double[] h = hallOf(seed, gx, gz);
            if (h == null) continue;
            double hx = h[0], hz = h[1], hy = h[2], rw = h[3], rh = h[4];
            if (bx + 16 < hx - rw - 2 || bx > hx + rw + 2 || bz + 16 < hz - rw - 2 || bz > hz + rw + 2) continue;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int wx = bx + lx, wz = bz + lz;
                double dx = (wx + 0.5 - hx), dz = (wz + 0.5 - hz);
                double edge = rw * (0.82 + 0.18 * MarshintineCapital.noise(seed, wx, wz, 9, S_HALL + 3));
                double d2 = (dx * dx + dz * dz) / (edge * edge);
                if (d2 >= 1) continue;
                if (pillar(seed, wx, wz)) continue;
                double dome = Math.sqrt(1 - d2);
                int floor = (int) Math.floor(hy - 2 - dome * 2 + MarshintineCapital.noise(seed, wx, wz, 6, S_HALL + 4) * 2.5);
                int roof = (int) Math.floor(hy + dome * rh + MarshintineCapital.noise(seed, wx, wz, 7, S_HALL + 5) * 3);
                for (int y = floor; y <= roof; y++) k.open(lx, y, lz);
                if (d2 < 0.5 && MarshintineCapital.noise(seed, wx, wz, 11, S_HALL + 6) > 0.72) k.pool(lx, floor - 1, lz);   // a lava pool
            }
        }
    }

    /** A hall: {x, z, floor-centre y, radius, roof height}, or null. One cell in three has one. */
    static double[] hallOf(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, S_HALL);
        if (Math.floorMod(h, 3) != 0) return null;
        double u1 = MarshintineCaveBiomes.unit(h * 3), u2 = MarshintineCaveBiomes.unit(h * 5), u3 = MarshintineCaveBiomes.unit(h * 7), u4 = MarshintineCaveBiomes.unit(h * 11);
        return new double[]{gx * HALL_CELL + 70 + u1 * (HALL_CELL - 140), gz * HALL_CELL + 70 + u2 * (HALL_CELL - 140), -78 + u3 * 40, 26 + u4 * 26, 16 + u3 * 8};
    }

    /** Thick round pillars on a jittered 13-block grid. */
    static boolean pillar(long seed, int wx, int wz) {
        int px = Math.floorDiv(wx, 13), pz = Math.floorDiv(wz, 13);
        long h = MarshintineOldKeeps.hash(seed, px, pz, S_HALL + 1);
        if (Math.floorMod(h, 3) == 0) return false;
        double cx = px * 13 + 3 + MarshintineCaveBiomes.unit(h * 3) * 7, cz = pz * 13 + 3 + MarshintineCaveBiomes.unit(h * 5) * 7;
        double r = 1.4 + MarshintineCaveBiomes.unit(h * 7) * 1.6;
        double dx = wx + 0.5 - cx, dz = wz + 0.5 - cz;
        return dx * dx + dz * dz < r * r;
    }

    /** Writes air into one chunk under the old carving rules. */
    static final class Carver {
        final InfiniteChunkWorld.Chunk c; final MarshintineTerrainGen.ColumnInfo[] col; final int minY, bx, bz;
        int opened;
        Carver(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo[] col, int minY) { this.c = c; this.col = col; this.minY = minY; bx = c.cx * 16; bz = c.cz * 16; }

        /** An ellipsoid; flatFloor cuts its lower part away (rooms) as the classic carver did. */
        void blob(double x, double y, double z, double rad, double rv, boolean flatFloor) {
            if (x + rad < bx || x - rad > bx + 16 || z + rad < bz || z - rad > bz + 16) return;
            int x0 = Math.max(0, (int) Math.floor(x - rad) - bx), x1 = Math.min(15, (int) Math.floor(x + rad) - bx);
            int z0 = Math.max(0, (int) Math.floor(z - rad) - bz), z1 = Math.min(15, (int) Math.floor(z + rad) - bz);
            int y0 = Math.max(minY, (int) Math.floor(y - rv)), y1 = (int) Math.floor(y + rv);
            for (int lx = x0; lx <= x1; lx++) { double dx = (bx + lx + 0.5 - x) / rad; if (dx * dx >= 1) continue;
                for (int lz = z0; lz <= z1; lz++) { double dz = (bz + lz + 0.5 - z) / rad, h2 = dx * dx + dz * dz; if (h2 >= 1) continue;
                    for (int yy = y1; yy >= y0; yy--) { double dy = (yy + 0.5 - y) / rv;
                        if (dy <= (flatFloor ? -0.45 : -0.7) || h2 + dy * dy >= 1) continue;
                        open(lx, yy, lz);
                    }
                }
            }
        }

        void open(int lx, int y, int lz) {
            if (y < minY) return;
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            if (!MarshintineTerrainGen.mayCarve(c, ci, lx, y, lz)) return;
            c.set(lx, y, lz, AIR); opened++;
            if (y == ci.surface && c.get(lx, y - 1, lz) == DIRT) c.set(lx, y - 1, lz, GRASS);
        }

        void pool(int lx, int y, int lz) {
            if (y < minY) return;
            byte b = c.get(lx, y, lz);
            if (b != STONE) return;
            c.set(lx, y, lz, LAVA_POOL);
        }
    }
}
