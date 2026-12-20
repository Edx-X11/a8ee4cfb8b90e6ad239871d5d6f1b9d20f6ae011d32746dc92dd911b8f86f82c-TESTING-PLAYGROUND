package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

/**
 * The Wooden Currach (v0.1.5): a small hide-and-timber boat. Placed on water from its item, ridden with a right
 * click, left with Sneak, broken with three hits (dropping the boat item).
 *
 * <p>Physics: it floats with its keel a little below the water surface (the top of the highest water block it sits
 * in, Y 64 on the open sea), bobbing gently. W / S push it along its heading with inertia, A / D turn it. Water drag
 * lets it glide to a stop; on land it grinds to a halt. It stops against solid blocks. Without water under it, it
 * falls.</p>
 *
 * <p>All rules here only read blocks through {@link Blocks}, so they can be tested without a world.</p>
 */
public final class MarshintineCurrach {
    /** Block access for the boat rules. */
    public interface Blocks { int at(int x, int y, int z); }

    public static final double LENGTH = 1.6, WIDTH = 1.0, HALF_L = LENGTH / 2, HALF_W = WIDTH / 2;
    public static final double ACCEL = 5.0, MAX_SPEED = 7.0, TURN_DEG = 95.0, WATER_DRAG = 0.55, LAND_DRAG = 6.0;
    /** How deep the hull sits below the water surface. */
    public static final double DRAFT = 0.18;
    /** v0.1.19 Wind Skiff top speed. */
    public static final double SKIFF_MAX = 10.0;
    /** Saves keep a boat as {x, y, z, yaw}: a skiff is stored with this added to its yaw, so the format is unchanged. */
    public static final float SKIFF_YAW_TAG = 3600f;
    public static float savedYaw(Boat b) { return b.yaw % 360f + (b.skiff ? SKIFF_YAW_TAG : 0f); }
    public static Boat fromSaved(double x, double y, double z, float yaw) { boolean s = yaw >= SKIFF_YAW_TAG - 360f; return new Boat(x, y, z, s ? yaw - SKIFF_YAW_TAG : yaw, s); }

    /**
     * One frame for a Wind Skiff: with the sail up (forward held) it is pushed towards the speed the wind gives for its
     * heading ({@link MarshintineStratosphere#skiffVelocity}); back lowers the sail and brakes. Then the usual boat rules.
     */
    public static void tickSkiff(Boat b, Blocks w, boolean sail, boolean brake, double turn, double[] wind, double dt) {
        if (b.inWater && sail) {
            double[] want = MarshintineStratosphere.skiffVelocity(b.yaw, wind);
            double k = Math.min(1, dt * 0.9);
            b.vx += (want[0] - b.vx) * k; b.vz += (want[1] - b.vz) * k;
        }
        tick(b, w, brake ? -0.6 : 0, turn, dt);
    }
    public static final int HITS = 3;

    public static final class Boat {
        public double x, y, z, vx, vy, vz;
        public float yaw, bob, light = 1f, hurtTimer;
        public int hits;
        public boolean inWater;
        /** v0.1.19: a Wind Skiff (sail craft) rather than a rowed currach. */
        public boolean skiff;
        public Boat(double x, double y, double z, float yaw) { this.x = x; this.y = y; this.z = z; this.yaw = yaw; }
        public Boat(double x, double y, double z, float yaw, boolean skiff) { this(x, y, z, yaw); this.skiff = skiff; }
    }

    public final List<Boat> boats = new ArrayList<>();

    static boolean water(int b) { return b == 6 || MarshintineWaterlogging.isWaterlogged(b & 0xFF); }
    static boolean solid(int b) { return b != 0 && !water(b) && MarshintineBlockProps.hasCollision(b); }

    /** Y of the water surface the boat floats on, or NaN when there is no water under its middle. */
    public static double waterSurface(Blocks w, double x, double y, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int by = (int) Math.floor(y - 0.05);
        // search a little up (boat pushed under) and down (boat just above)
        for (int yy = by + 1; yy >= by - 1; yy--) {
            if (water(w.at(bx, yy, bz)) && !water(w.at(bx, yy + 1, bz))) return yy + 1.0;
        }
        return Double.NaN;
    }

    /** True when the hull footprint at (x, y, z) hits a solid block at keel, waterline or gunwale height (it runs aground on shallows). */
    public static boolean blocked(Blocks w, double x, double y, double z, float yaw) {
        double r = Math.toRadians(yaw), s = Math.sin(r), c = Math.cos(r);
        double[][] pts = {{HALF_L, HALF_W}, {HALF_L, -HALF_W}, {-HALF_L, HALF_W}, {-HALF_L, -HALF_W}, {HALF_L, 0}, {-HALF_L, 0}};
        for (double[] p : pts) {
            double px = x + p[0] * s + p[1] * c, pz = z - p[0] * c + p[1] * s;
            for (double h : new double[]{0.02, 0.25, 0.6}) if (solid(w.at((int) Math.floor(px), (int) Math.floor(y + h), (int) Math.floor(pz)))) return true;
        }
        return false;
    }

    /**
     * One frame for a boat. forward/turn are -1..1 from the rider's keys (0 when nobody rides).
     */
    public static void tick(Boat b, Blocks w, double forward, double turn, double dt) {
        if (b.hurtTimer > 0) b.hurtTimer = (float) Math.max(0, b.hurtTimer - dt);
        double surf = waterSurface(w, b.x, b.y, b.z);
        b.inWater = !Double.isNaN(surf);
        // steering and thrust (only really bites in water)
        double grip = b.inWater ? 1.0 : 0.25;
        b.yaw += (float) (turn * TURN_DEG * dt * grip);
        double r = Math.toRadians(b.yaw);
        double hx = Math.sin(r), hz = -Math.cos(r);
        b.vx += hx * forward * ACCEL * dt * grip;
        b.vz += hz * forward * ACCEL * dt * grip;
        double sp = Math.hypot(b.vx, b.vz), cap = b.skiff ? SKIFF_MAX : MAX_SPEED;
        if (sp > cap) { b.vx *= cap / sp; b.vz *= cap / sp; }
        // inertia: keep most velocity along the heading, bleed the sideways part (keel effect)
        double along = b.vx * hx + b.vz * hz, side = b.vx * hz - b.vz * hx;
        side *= Math.exp(-4.0 * dt);
        along *= Math.exp(-(b.inWater ? WATER_DRAG : LAND_DRAG) * dt);
        b.vx = along * hx + side * hz; b.vz = along * hz - side * hx;
        // vertical: float on the surface with a gentle bob, or fall
        b.bob += (float) dt;
        if (b.inWater) {
            double target = surf - DRAFT + Math.sin(b.bob * 1.8) * 0.03;
            b.vy += (target - b.y) * 30.0 * dt;
            b.vy *= Math.exp(-6.0 * dt);
        } else {
            b.vy -= 20.0 * dt;
        }
        double ny = b.y + b.vy * dt;
        if (!b.inWater && b.vy < 0 && solid(w.at((int) Math.floor(b.x), (int) Math.floor(ny), (int) Math.floor(b.z)))) {
            b.y = Math.floor(ny) + 1.0; b.vy = 0;
        } else b.y = ny;
        // horizontal moves with collision
        double nx = b.x + b.vx * dt;
        if (!blocked(w, nx, b.y, b.z, b.yaw)) b.x = nx; else b.vx = 0;
        double nz = b.z + b.vz * dt;
        if (!blocked(w, b.x, b.y, nz, b.yaw)) b.z = nz; else b.vz = 0;
    }

    /** Spot to place a boat: the first water cell with air above along a ray, as {x, y, z}, or null. */
    public static double[] placeSpot(Blocks w, double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        for (double t = 0.5; t <= reach; t += 0.1) {
            double x = ex + dx * t, y = ey + dy * t, z = ez + dz * t;
            int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
            int b = w.at(bx, by, bz);
            if (water(b) && !water(w.at(bx, by + 1, bz)) && !solid(w.at(bx, by + 1, bz))) return new double[]{bx + 0.5, by + 1.0 - DRAFT, bz + 0.5};
            if (solid(b)) return null;
        }
        return null;
    }

    /** Distance along the ray to the boat's box, or -1. */
    public static double rayHit(Boat b, double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        double r = Math.max(HALF_L, HALF_W);
        double x0 = b.x - r, x1 = b.x + r, y0 = b.y, y1 = b.y + 0.7, z0 = b.z - r, z1 = b.z + r;
        double tmin = 0, tmax = reach;
        double[][] ax = {{ex, dx, x0, x1}, {ey, dy, y0, y1}, {ez, dz, z0, z1}};
        for (double[] a : ax) {
            if (Math.abs(a[1]) < 1e-9) { if (a[0] < a[2] || a[0] > a[3]) return -1; continue; }
            double t1 = (a[2] - a[0]) / a[1], t2 = (a[3] - a[0]) / a[1];
            if (t1 > t2) { double tt = t1; t1 = t2; t2 = tt; }
            tmin = Math.max(tmin, t1); tmax = Math.min(tmax, t2);
            if (tmin > tmax) return -1;
        }
        return tmin;
    }

    /** The nearest boat under a ray, or null. */
    public Boat aimed(double ex, double ey, double ez, double dx, double dy, double dz, double reach) {
        Boat best = null; double bt = Double.MAX_VALUE;
        for (Boat b : boats) { double t = rayHit(b, ex, ey, ez, dx, dy, dz, reach); if (t >= 0 && t < bt) { bt = t; best = b; } }
        return best;
    }

    /** Counts a hit; true when the boat breaks (the caller drops the item and removes it). */
    public static boolean hit(Boat b) { b.hits++; b.hurtTimer = 0.3f; b.vy += 1.5; return b.hits >= HITS; }

    /** Where a rider sits. */
    public static double seatY(Boat b) { return b.y + 0.18; }
}
