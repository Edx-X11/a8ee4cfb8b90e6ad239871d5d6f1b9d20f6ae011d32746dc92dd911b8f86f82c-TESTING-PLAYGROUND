package xyz.etworks.marshintine;

/**
 * Alpha v0.1.60: Great Ravines. Huge winding gorges, a few hundred blocks long and up to twenty-odd across:
 * <ul>
 *   <li><b>Lava ravines</b> run deep (their floors around Y -70 .. -30): a river of lava along the bottom, lavafalls
 *   spilling from notches high in the walls, basalt and magma crusting the rock near the heat.</li>
 *   <li><b>Water ravines</b> run shallower (floors around Y -10 .. 30): a cold river along the bottom, waterfalls
 *   from the walls, moss and gravel at the water's edge.</li>
 *   <li>About a third of them are cut <b>open to the sky</b>, so you can stand at the lip of one and look a hundred
 *   blocks and more down to the glow (or the water) at the bottom; the rest are sealed halls underground.</li>
 * </ul>
 * The walls lean outwards as they rise and carry ledges. Each ravine is a pure function of the seed and its cell,
 * so it runs on across chunks without a seam. Carving follows the old rules (never under the sea or beside water).
 * Written from scratch. New realms only ({@link #GEN_VERSION}).
 */
public final class MarshintineRavines160 {
    private MarshintineRavines160() {}

    public static final int GEN_VERSION = 136;
    public static final int CELL = 640;
    static final long S_RAV = 0x52415631L;
    static final byte AIR = 0, STONE = 3, WATER = 6, MAGMA = 39, LUSH_MOSS = 94, GRAVEL = 98, HOST = 25;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION && s.useRavines && s.preset == 0; }

    /** A ravine: its path, half-width, floor, top (Integer.MAX_VALUE when open to the sky), fluid depth, kind and falls. */
    public record Ravine(double[] px, double[] pz, double[] cum, double len, double width, int floor, int top, int fluid, boolean lava,
                         double minX, double maxX, double minZ, double maxZ, double[][] falls) {}

    static double unit(long h) { return MarshintineCaveBiomes.unit(h); }

    public static Ravine ravineOf(long seed, int gx, int gz) {
        long h = MarshintineOldKeeps.hash(seed, gx, gz, S_RAV);
        if (Math.floorMod(h, 2) != 0) return null;   // one cell in two
        boolean lava = unit(h * 3) < 0.5;
        int n = 5 + (int) (unit(h * 5) * 4);
        double len = 200 + unit(h * 7) * 220, step = len / n;
        double x = gx * CELL + 140 + unit(h * 11) * (CELL - 280), z = gz * CELL + 140 + unit(h * 13) * (CELL - 280);
        double ang = unit(h * 17) * Math.PI * 2;
        double[] px = new double[n + 1], pz = new double[n + 1], cum = new double[n + 1];
        px[0] = x; pz[0] = z;
        double minX = x, maxX = x, minZ = z, maxZ = z;
        for (int i = 1; i <= n; i++) {
            ang += (unit(h * (31 + i)) - 0.5) * 1.1;   // meanders
            px[i] = px[i - 1] + Math.cos(ang) * step; pz[i] = pz[i - 1] + Math.sin(ang) * step;
            cum[i] = cum[i - 1] + step;
            minX = Math.min(minX, px[i]); maxX = Math.max(maxX, px[i]); minZ = Math.min(minZ, pz[i]); maxZ = Math.max(maxZ, pz[i]);
        }
        double width = 6 + unit(h * 19) * 5;   // half-width at the lip, 6..11
        int floor = lava ? -70 + (int) (unit(h * 23) * 40) : -10 + (int) (unit(h * 23) * 40);
        boolean open = unit(h * 29) < 0.36;
        int top = open ? Integer.MAX_VALUE : floor + 55 + (int) (unit(h * 37) * 30);
        int fluid = 2 + (int) (unit(h * 41) * 3);
        int nf = 4 + (int) (unit(h * 43) * 5);
        double[][] falls = new double[nf][];
        for (int i = 0; i < nf; i++) falls[i] = new double[]{0.12 + unit(h * (101 + i)) * 0.76, unit(h * (151 + i)) < 0.5 ? -1 : 1, 0.35 + unit(h * (201 + i)) * 0.5};
        double pad = width + 6;
        return new Ravine(px, pz, cum, len, width, floor, top, fluid, lava, minX - pad, maxX + pad, minZ - pad, maxZ + pad, falls);
    }

    /** {distance from the centre line, t along 0..1, nearest centre x, z, direction x, z}. */
    static double[] near(Ravine r, double x, double z) {
        double best = Double.MAX_VALUE, bt = 0, bx = 0, bz = 0, dx = 1, dz = 0;
        for (int i = 0; i + 1 < r.px().length; i++) {
            double ax = r.px()[i], az = r.pz()[i], vx = r.px()[i + 1] - ax, vz = r.pz()[i + 1] - az, l2 = vx * vx + vz * vz;
            double t = Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / l2));
            double cx = ax + vx * t, cz = az + vz * t, d2 = (x - cx) * (x - cx) + (z - cz) * (z - cz);
            if (d2 < best) { best = d2; bt = (r.cum()[i] + t * (r.cum()[i + 1] - r.cum()[i])) / r.len(); bx = cx; bz = cz; double l = Math.sqrt(l2); dx = vx / l; dz = vz / l; }
        }
        return new double[]{Math.sqrt(best), bt, bx, bz, dx, dz};
    }

    /** Half-width of the gorge at height y and position t (narrow at the floor, leaning out as it rises, tapering at the ends). */
    static double halfWidth(long seed, Ravine r, double t, int y, int x, int z, int surface) {
        int topY = Math.min(r.top(), surface);
        double hgt = Math.max(1, topY - r.floor());
        double k = Math.max(0, Math.min(1, (y - r.floor()) / hgt));
        double taper = Math.sin(Math.PI * Math.max(0.03, Math.min(0.97, t)));
        double w = r.width() * (0.42 + 0.58 * k) * (0.35 + 0.65 * Math.sqrt(taper));
        w += (MarshintineCapital.noise3(seed ^ S_RAV, x, y * 1.6, z, 9) - 0.5) * 3.2;   // ledges and bulges
        if (r.top() != Integer.MAX_VALUE && y > r.top() - 8) w *= Math.max(0, (r.top() - y) / 8.0);   // a sealed ravine closes overhead
        return w;
    }

    /** Carves and fills this chunk's share of every ravine. */
    public static void generate(InfiniteChunkWorld.Chunk c, long seed, MarshintineTerrainGen.ColumnInfo[] col) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (int gx = Math.floorDiv(bx - 520, CELL); gx <= Math.floorDiv(bx + 536, CELL); gx++)
            for (int gz = Math.floorDiv(bz - 520, CELL); gz <= Math.floorDiv(bz + 536, CELL); gz++) {
                Ravine r = ravineOf(seed, gx, gz);
                if (r == null || bx + 16 < r.minX() || bx > r.maxX() || bz + 16 < r.minZ() || bz > r.maxZ()) continue;
                carve(c, seed, col, r);
            }
    }

    static void carve(InfiniteChunkWorld.Chunk c, long seed, MarshintineTerrainGen.ColumnInfo[] col, Ravine r) {
        int bx = c.cx * 16, bz = c.cz * 16;
        int minY = InfiniteChunkWorld.BASE_MIN_Y + 6;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = bx + lx, z = bz + lz;
            double[] nr = near(r, x + 0.5, z + 0.5);
            if (nr[0] > r.width() + 3) continue;
            MarshintineTerrainGen.ColumnInfo ci = col[(lx + 1) * 18 + (lz + 1)];
            int topY = Math.min(r.top(), ci.surface);
            int floorHere = r.floor() + (int) Math.round(Math.pow(nr[0] / Math.max(1, r.width() * 0.42), 2) * 3);   // a rounded bed
            boolean opened = false;
            for (int y = Math.max(minY, r.floor() - 1); y <= topY; y++) {
                double w = halfWidth(seed, r, nr[1], y, x, z, ci.surface);
                if (nr[0] >= w || y < floorHere) continue;
                if (!mayOpen(c, ci, lx, y, lz)) continue;
                c.set(lx, y, lz, AIR); c.setMeta(lx, y, lz, 0); c.setFluidLevel(lx, y, lz, 0); opened = true;
                if (y == ci.surface && c.get(lx, y - 1, lz) == 2) c.set(lx, y - 1, lz, (byte) 1);
            }
            if (!opened) continue;
            // the river, and the rock about it
            int surfaceY = r.floor() + r.fluid();
            for (int y = Math.max(minY, floorHere); y < surfaceY; y++) {
                if (c.get(lx, y, lz) != AIR) continue;
                if (r.lava()) { if (!wetNear(c, lx, y, lz)) MarshintineLava.place(c, lx, y, lz); }
                else { c.set(lx, y, lz, WATER); c.setFluidLevel(lx, y, lz, 0); }
            }
            long h = MarshintineOldKeeps.hash(seed, x, z, S_RAV + 9);
            int bed = floorHere - 1;
            if (bed >= minY && c.get(lx, bed, lz) == STONE) {
                if (r.lava()) { if (Math.floorMod(h, 3) == 0) c.set(lx, bed, lz, MAGMA); else { c.set(lx, bed, lz, HOST); c.setMeta(lx, bed, lz, MarshintineStates114.S_BASALT); } }
                else c.set(lx, bed, lz, Math.floorMod(h, 3) == 0 ? LUSH_MOSS : GRAVEL);
            }
            // the walls near the river
            for (int y = surfaceY; y < surfaceY + 10; y++) {
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int ax = lx + d[0], az = lz + d[1];
                    if (ax < 0 || ax > 15 || az < 0 || az > 15 || c.get(lx, y, lz) != AIR || c.get(ax, y, az) != STONE) continue;
                    long k = MarshintineOldKeeps.hash(seed, x + d[0] * 7L + y, z + d[1] * 13L, S_RAV + 10);
                    if (Math.floorMod(k, 10) >= 6 - (y - surfaceY) / 2) continue;
                    if (r.lava()) { c.set(ax, y, az, HOST); c.setMeta(ax, y, az, MarshintineStates114.S_BASALT); }
                    else if (y == surfaceY) c.set(ax, y, az, LUSH_MOSS);
                }
            }
        }
        falls(c, seed, col, r);
    }

    /**
     * May the gorge open this cell? The old carving rules for where (never under the sea or through a thin sea roof,
     * never above the ground), but any rock goes, cave-biome skins included (so nothing is left hanging in the air),
     * and so does still cave water well underground (so no wall of water is left standing in the gorge).
     */
    static boolean mayOpen(InfiniteChunkWorld.Chunk c, MarshintineTerrainGen.ColumnInfo ci, int lx, int y, int lz) {
        if (y <= InfiniteChunkWorld.BASE_MIN_Y + 4 || y > ci.surface) return false;
        if (ci.ocean || ci.surface <= InfiniteChunkWorld.SEA_LEVEL + 2) { if (y > ci.surface - 8) return false; }
        byte b = c.get(lx, y, lz);
        if (b == AIR || b == (byte) 170 || b == 14) return false;   // air already; bedrock; chests stay
        if (b == WATER) return !ci.ocean && ci.river <= 0.2 && y < ci.surface - 8;
        return true;
    }

    static boolean wetNear(InfiniteChunkWorld.Chunk c, int lx, int y, int lz) {
        int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};
        for (int[] e : d) {
            int ax = lx + e[0], az = lz + e[2];
            if (ax < 0 || ax > 15 || az < 0 || az > 15) continue;
            if (c.get(ax, y + e[1], az) == WATER && c.meta(ax, y + e[1], az) != MarshintineLava.META) return true;
        }
        return false;
    }

    /** Falls: a source in a notch in the wall and a column of falling fluid down to the river (only where it is open). */
    static void falls(InfiniteChunkWorld.Chunk c, long seed, MarshintineTerrainGen.ColumnInfo[] col, Ravine r) {
        int bx = c.cx * 16, bz = c.cz * 16;
        for (double[] f : r.falls()) {
            double t = f[0];
            int seg = 0; double at = t * r.len();
            while (seg + 2 < r.px().length && r.cum()[seg + 1] < at) seg++;
            double u = (at - r.cum()[seg]) / (r.cum()[seg + 1] - r.cum()[seg]);
            double cx = r.px()[seg] + (r.px()[seg + 1] - r.px()[seg]) * u, cz = r.pz()[seg] + (r.pz()[seg + 1] - r.pz()[seg]) * u;
            double dx = r.px()[seg + 1] - r.px()[seg], dz = r.pz()[seg + 1] - r.pz()[seg], l = Math.hypot(dx, dz);
            double nx = -dz / l * f[1], nz = dx / l * f[1];
            // the height of the notch: part way up the wall (never above a sealed roof or the ground)
            int wx0 = (int) Math.floor(cx), wz0 = (int) Math.floor(cz);
            if (wx0 < bx - 24 || wx0 > bx + 40 || wz0 < bz - 24 || wz0 > bz + 40) continue;   // too far to reach this chunk
            int topY = r.top() == Integer.MAX_VALUE ? r.floor() + 70 : r.top() - 10;
            int y = r.floor() + r.fluid() + (int) ((topY - r.floor() - r.fluid()) * f[2]);
            // walk out from the centre to the wall at that height
            int ax = wx0, az = wz0, wallX = Integer.MIN_VALUE, wallZ = 0;
            for (double k = 0; k < r.width() + 6; k += 0.5) {
                int px = (int) Math.floor(cx + nx * k), pz = (int) Math.floor(cz + nz * k);
                if (!inside(seed, r, px, y, pz)) { wallX = px; wallZ = pz; break; }
                ax = px; az = pz;
            }
            if (wallX == Integer.MIN_VALUE || (wallX == ax && wallZ == az)) continue;
            // the source in the wall, then the column down through the open air in front of it
            putFluid(c, wallX - bx, y, wallZ - bz, 0, r.lava(), true);
            for (int yy = y; yy > r.floor() + r.fluid() - 1; yy--) {
                if (!inside(seed, r, ax, yy, az)) break;
                if (!putFluid(c, ax - bx, yy, az - bz, 8, r.lava(), false)) break;
            }
        }
    }

    /** Is (x, y, z) in the open air of the gorge (by its shape alone)? */
    static boolean inside(long seed, Ravine r, int x, int y, int z) {
        double[] nr = near(r, x + 0.5, z + 0.5);
        if (y < r.floor() || (r.top() != Integer.MAX_VALUE && y > r.top())) return false;
        double w = halfWidth(seed, r, nr[1], y, x, z, Integer.MAX_VALUE / 2);
        return nr[0] < w;
    }

    static boolean putFluid(InfiniteChunkWorld.Chunk c, int lx, int y, int lz, int level, boolean lava, boolean intoRock) {
        if (lx < 0 || lx > 15 || lz < 0 || lz > 15) return true;   // another chunk writes it
        byte b = c.get(lx, y, lz);
        if (intoRock ? !(b == STONE || b == HOST || b == MAGMA || b == GRAVEL) : b != AIR) return b == WATER;
        if (lava) { MarshintineLava.place(c, lx, y, lz); c.setFluidLevel(lx, y, lz, level); }
        else { c.set(lx, y, lz, WATER); c.setMeta(lx, y, lz, 0); c.setFluidLevel(lx, y, lz, level); }
        return true;
    }
}
