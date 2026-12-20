package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineBlockStates.*;

/**
 * Alpha v0.1.7 rails and minecarts.
 *
 * <p>Rail shapes (straight, curved, sloped) are picked from the neighbours when a rail is placed and re-picked when a
 * neighbour rail appears. Powered rails push a cart up to {@link #MAX_SPEED} while they carry a signal and brake it
 * hard while they don't; detector rails send a full signal while a cart sits on them.
 *
 * <p>A cart follows the rail centre line. Each rail cell is two half-segments that meet in its middle (one per exit),
 * so curves turn the cart at the cell centre and slopes lift it along the half it climbs. Off the rails a cart slides
 * to a stop on the ground. Riding: right-click a cart; sneak to get out.
 */
public final class MarshintineRails {
    private MarshintineRails() {}

    public static final double MAX_SPEED = 8.0, BOOST = 10.0, BRAKE = 12.0, FRICTION = 0.35, SLOPE = 5.0, GRAVITY = 20.0;
    /** Exit directions (dx, dz) for N, E, S, W. */
    static final int[][] DIR = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    static final int N = 0, E = 1, S = 2, W = 3;

    public interface World {
        int id(int x, int y, int z);
        int meta(int x, int y, int z);
        void setMeta(int x, int y, int z, int m);
        boolean solid(int x, int y, int z);
        /** Is the powered rail at (x,y,z) receiving a signal? */
        default boolean powered(int x, int y, int z) { return false; }
    }

    /** The two exits of a shape; for slopes the first exit is the uphill one. */
    public static int[] exits(int shape) {
        return switch (shape) {
            case RAIL_NS -> new int[]{N, S};
            case RAIL_EW -> new int[]{E, W};
            case RAIL_UP_E -> new int[]{E, W};
            case RAIL_UP_W -> new int[]{W, E};
            case RAIL_UP_N -> new int[]{N, S};
            case RAIL_UP_S -> new int[]{S, N};
            case RAIL_SE -> new int[]{S, E};
            case RAIL_SW -> new int[]{S, W};
            case RAIL_NW -> new int[]{N, W};
            default -> new int[]{N, E};   // RAIL_NE
        };
    }

    public static boolean sloped(int shape) { return shape >= RAIL_UP_E && shape <= RAIL_UP_S; }

    static boolean isRail(World w, int x, int y, int z) { return w.id(x, y, z) == MarshintineNewBlocks.RAIL; }

    /** Is there a rail in direction d of (x,y,z): level, one up or one down? Returns its y, or Integer.MIN_VALUE. */
    static int railToward(World w, int x, int y, int z, int d) {
        int nx = x + DIR[d][0], nz = z + DIR[d][1];
        if (isRail(w, nx, y, nz)) return y;
        if (isRail(w, nx, y + 1, nz)) return y + 1;
        if (isRail(w, nx, y - 1, nz)) return y - 1;
        return Integer.MIN_VALUE;
    }

    /** Picks the shape for a rail at (x,y,z) from the rails around it. Powered and detector rails never curve. */
    public static int pickShape(World w, int x, int y, int z, boolean straightOnly, int fallback) {
        boolean[] has = new boolean[4]; int[] ry = new int[4];
        for (int d = 0; d < 4; d++) { ry[d] = railToward(w, x, y, z, d); has[d] = ry[d] != Integer.MIN_VALUE; }
        for (int d = 0; d < 4; d++) if (has[d] && ry[d] == y + 1) {   // a rail one up: slope towards it
            return switch (d) { case N -> RAIL_UP_N; case E -> RAIL_UP_E; case S -> RAIL_UP_S; default -> RAIL_UP_W; };
        }
        boolean ns = has[N] || has[S], ew = has[E] || has[W];
        if (!straightOnly) {
            if (has[S] && has[E] && !has[N] && !has[W]) return RAIL_SE;
            if (has[S] && has[W] && !has[N] && !has[E]) return RAIL_SW;
            if (has[N] && has[W] && !has[S] && !has[E]) return RAIL_NW;
            if (has[N] && has[E] && !has[S] && !has[W]) return RAIL_NE;
        }
        if (ns && !ew) return RAIL_NS;
        if (ew && !ns) return RAIL_EW;
        if (ns) return RAIL_NS;
        return fallback;
    }

    /** Re-shapes the rail at (x,y,z) and its neighbours (call after placing or breaking a rail). */
    public static void reshapeAround(World w, int x, int y, int z) {
        for (int dy = -1; dy <= 1; dy++) for (int d = -1; d < 4; d++) {
            int nx = x + (d < 0 ? 0 : DIR[d][0]), nz = z + (d < 0 ? 0 : DIR[d][1]), ny = y + dy;
            if (d < 0 && dy != 0) continue;
            if (!isRail(w, nx, ny, nz)) continue;
            int m = w.meta(nx, ny, nz);
            int shape = pickShape(w, nx, ny, nz, railKind(m) != 0, railShape(m));
            if (shape != railShape(m)) w.setMeta(nx, ny, nz, (m & ~15) | shape);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Carts
    // ------------------------------------------------------------------------------------------

    public static final class Cart {
        public double x, y, z;            // centre of the cart floor
        public double speed;              // along the heading, >= 0
        public double hx = 0, hz = -1;    // heading (unit, horizontal)
        public double vy;                 // only used off the rails
        public float yaw, pitch;
        public final boolean chest;
        public boolean onRail;
        public int hits; public float hurt;
        public float light = 1f;
        public String key() { return "cart:" + id; }
        public final int id;
        static int nextId = 1;
        public Cart(double x, double y, double z, boolean chest) { this(x, y, z, chest, nextId++); }
        public Cart(double x, double y, double z, boolean chest, int id) { this.x = x; this.y = y; this.z = z; this.chest = chest; this.id = id; nextId = Math.max(nextId, id + 1); }
    }

    /** Pushes a cart along a horizontal direction (a player walking into it, or riding with W). */
    public static void push(Cart c, double dx, double dz, double amount) {
        double l = Math.hypot(dx, dz);
        if (l < 1e-6) return;
        dx /= l; dz /= l;
        double vx = c.hx * c.speed + dx * amount, vz = c.hz * c.speed + dz * amount;
        double s = Math.hypot(vx, vz);
        if (s > 1e-6) { c.hx = vx / s; c.hz = vz / s; }
        c.speed = Math.min(MAX_SPEED, s);
    }

    /** Steps a cart; detector cells it occupies are written to {@code occupied}. */
    public static void tick(Cart c, World w, double dt, Set<Long> occupied) {
        int steps = (int) Math.ceil(Math.max(1, c.speed * dt / 0.4));
        double h = dt / steps;
        for (int i = 0; i < steps; i++) step(c, w, h, occupied);
    }

    static void step(Cart c, World w, double dt, Set<Long> occupied) {
        int cx = (int) Math.floor(c.x), cz = (int) Math.floor(c.z), cy = (int) Math.floor(c.y + 0.1);
        if (!isRail(w, cx, cy, cz) && isRail(w, cx, cy - 1, cz)) cy--;
        if (!isRail(w, cx, cy, cz)) { offRail(c, w, dt); return; }
        c.onRail = true; c.vy = 0;
        int m = w.meta(cx, cy, cz), shape = railShape(m), kind = railKind(m);
        int[] ex = exits(shape);
        // which exit are we heading to? the one closest to the heading; the other is where we came from
        int to = dot(ex[0], c.hx, c.hz) >= dot(ex[1], c.hx, c.hz) ? ex[0] : ex[1];
        int from = to == ex[0] ? ex[1] : ex[0];
        double u = c.x - (cx + 0.5), v = c.z - (cz + 0.5);
        boolean firstHalf = DIR[from][0] * u + DIR[from][1] * v > 0;   // still in the half we entered by
        int seg = firstHalf ? opposite(from) : to;
        // snap to the half-segment's centre line and set the heading along it
        if (DIR[seg][0] != 0) c.z = cz + 0.5; else c.x = cx + 0.5;
        c.hx = DIR[seg][0]; c.hz = DIR[seg][1];
        // height on the rail
        double t;
        if (sloped(shape)) {
            int up = ex[0];
            t = (DIR[up][0] * (c.x - (cx + 0.5)) + DIR[up][1] * (c.z - (cz + 0.5))) + 0.5;   // 0 at the low edge, 1 at the high
            c.y = cy + Math.max(0, Math.min(1, t)) + 0.0625;
            c.pitch = (DIR[up][0] * (float) c.hx + DIR[up][1] * (float) c.hz) * 45f;
            boolean climbing = seg == up || (firstHalf && opposite(from) == up);
            c.speed += (climbing ? -SLOPE : SLOPE) * dt;
        } else { c.y = cy + 0.0625; c.pitch = 0; }
        // rail kinds
        if (kind == 1) {
            boolean on = w.powered(cx, cy, cz);
            if ((m & RAIL_ACTIVE) != 0 != on) w.setMeta(cx, cy, cz, on ? m | RAIL_ACTIVE : m & ~RAIL_ACTIVE);
            if (on) {
                if (c.speed < 0.05) {   // a stopped cart is kicked away from a solid block behind it
                    int back = opposite(ex[0]);
                    if (w.solid(cx + DIR[ex[0]][0], cy, cz + DIR[ex[0]][1])) { c.hx = DIR[back][0]; c.hz = DIR[back][1]; }
                    else if (w.solid(cx + DIR[back][0], cy, cz + DIR[back][1])) { c.hx = DIR[ex[0]][0]; c.hz = DIR[ex[0]][1]; }
                }
                c.speed = Math.min(MAX_SPEED, c.speed + BOOST * dt);
            } else c.speed = Math.max(0, c.speed - BRAKE * dt);
        } else if (kind == 2 && occupied != null) occupied.add(MarshintineMarshdust.pack(cx, cy, cz));
        c.speed = Math.max(0, c.speed - FRICTION * dt);
        // rolling back down a slope
        if (c.speed <= 0 && sloped(shape)) {
            int up = ex[0];
            c.hx = -DIR[up][0]; c.hz = -DIR[up][1]; c.speed = 0.01;
        }
        // move, stopping at a wall where the track ends
        double nx = c.x + c.hx * c.speed * dt, nz = c.z + c.hz * c.speed * dt;
        int ncx = (int) Math.floor(nx), ncz = (int) Math.floor(nz);
        if ((ncx != cx || ncz != cz) && railToward(w, cx, cy, cz, seg) == Integer.MIN_VALUE) {
            int wy = sloped(shape) && seg == ex[0] ? cy + 1 : cy;
            if (w.solid(ncx, wy, ncz)) { c.speed = 0; return; }
        }
        c.x = nx; c.z = nz;
        c.yaw = (float) Math.toDegrees(Math.atan2(c.hx, -c.hz));
    }

    static void offRail(Cart c, World w, double dt) {
        c.onRail = false;
        int bx = (int) Math.floor(c.x), bz = (int) Math.floor(c.z);
        boolean ground = w.solid(bx, (int) Math.floor(c.y - 0.05), bz);
        if (ground) { c.vy = 0; c.y = Math.floor(c.y - 0.05) + 1; c.speed = Math.max(0, c.speed - 6 * dt); }
        else { c.vy = Math.max(-30, c.vy - GRAVITY * dt); c.y += c.vy * dt; }
        double nx = c.x + c.hx * c.speed * dt, nz = c.z + c.hz * c.speed * dt;
        if (w.solid((int) Math.floor(nx), (int) Math.floor(c.y + 0.2), (int) Math.floor(nz))) c.speed = 0;
        else { c.x = nx; c.z = nz; }
        c.pitch = 0;
    }

    static double dot(int d, double hx, double hz) { return DIR[d][0] * hx + DIR[d][1] * hz; }
    static int opposite(int d) { return (d + 2) & 3; }

    /** Sets the active bit of detector rails carts sit on and clears it on the ones they left. */
    public static void updateDetectors(World w, Set<Long> active, Set<Long> occupied) {
        for (Iterator<Long> it = active.iterator(); it.hasNext(); ) {
            long k = it.next();
            if (occupied.contains(k)) continue;
            int x = MarshintineMarshdust.ux(k), y = MarshintineMarshdust.uy(k), z = MarshintineMarshdust.uz(k);
            if (isRail(w, x, y, z)) w.setMeta(x, y, z, w.meta(x, y, z) & ~RAIL_ACTIVE);
            it.remove();
        }
        for (long k : occupied) {
            if (!active.add(k)) continue;
            int x = MarshintineMarshdust.ux(k), y = MarshintineMarshdust.uy(k), z = MarshintineMarshdust.uz(k);
            w.setMeta(x, y, z, w.meta(x, y, z) | RAIL_ACTIVE);
        }
    }

    /** Rider's seat height above the cart floor. */
    public static double seatY(Cart c) { return c.y + 0.35; }

    /** Nearest cart along a look ray within reach, or null. */
    public static Cart aimed(List<Cart> carts, double ox, double oy, double oz, double dx, double dy, double dz, double reach) {
        Cart best = null; double bt = reach;
        for (Cart c : carts) {
            double t = rayBox(ox, oy, oz, dx, dy, dz, c.x - 0.5, c.y, c.z - 0.5, c.x + 0.5, c.y + 0.7, c.z + 0.5);
            if (t >= 0 && t < bt) { bt = t; best = c; }
        }
        return best;
    }

    static double rayBox(double ox, double oy, double oz, double dx, double dy, double dz, double x0, double y0, double z0, double x1, double y1, double z1) {
        double tmin = 0, tmax = 1e9;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, lo = {x0, y0, z0}, hi = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) { if (o[i] < lo[i] || o[i] > hi[i]) return -1; continue; }
            double a = (lo[i] - o[i]) / d[i], b = (hi[i] - o[i]) / d[i];
            if (a > b) { double t = a; a = b; b = t; }
            tmin = Math.max(tmin, a); tmax = Math.min(tmax, b);
            if (tmin > tmax) return -1;
        }
        return tmin;
    }
}
