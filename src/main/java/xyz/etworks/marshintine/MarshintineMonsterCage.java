package xyz.etworks.marshintine;

import java.util.*;

/**
 * Alpha v0.1.7 Monster Cage: a dungeon spawner. While a player is within {@link #ACTIVATION_RANGE} blocks it raises
 * 1-3 of its creature every 10-40 seconds in dark spots (light 7 or less) within 4 blocks, until 4-6 of that creature
 * are already close by. Torches around a cage keep it quiet. The cage shows its creature spinning inside and sheds
 * embers; mining it drops nothing.
 */
public final class MarshintineMonsterCage {
    public static final int ACTIVATION_RANGE = 16, SPAWN_RADIUS = 4, MAX_LIGHT = 7;
    public static final float MIN_DELAY = 10f, MAX_DELAY = 40f;

    public interface Host {
        int id(int x, int y, int z);
        boolean solid(int x, int y, int z);
        int light(int x, int y, int z);
        /** Creatures of this kind within r blocks of the point. */
        int countNear(int kind, double x, double y, double z, double r);
        void spawn(int kind, double x, double y, double z);
    }

    private final Map<Long, Float> timers = new HashMap<>();
    private final Random rng;

    public MarshintineMonsterCage(long seed) { this.rng = new Random(seed ^ 0xCA6EL); }

    /** Local cap for a cage (4..6, fixed per cage position). */
    public static int cap(int x, int y, int z) { return 4 + Math.floorMod(x * 73856093 ^ y * 19349663 ^ z * 83492791, 3); }

    public static boolean active(int x, int y, int z, double px, double py, double pz) {
        double dx = px - (x + 0.5), dy = py - (y + 0.5), dz = pz - (z + 0.5);
        return dx * dx + dy * dy + dz * dz <= ACTIVATION_RANGE * ACTIVATION_RANGE;
    }

    /** Advances one cage; returns how many creatures it raised. */
    public int tick(Host h, int x, int y, int z, int kind, double px, double py, double pz, float dt) {
        long k = MarshintineMarshdust.pack(x, y, z);
        if (!active(x, y, z, px, py, pz)) return 0;
        float t = timers.computeIfAbsent(k, kk -> 2f + rng.nextFloat() * 6f) - dt;
        if (t > 0) { timers.put(k, t); return 0; }
        timers.put(k, MIN_DELAY + rng.nextFloat() * (MAX_DELAY - MIN_DELAY));
        int cap = cap(x, y, z), near = h.countNear(kind, x + 0.5, y + 0.5, z + 0.5, 9);
        int want = Math.min(1 + rng.nextInt(3), cap - near), made = 0;
        for (int tries = 0; tries < 12 && made < want; tries++) {
            int sx = x + rng.nextInt(SPAWN_RADIUS * 2 + 1) - SPAWN_RADIUS, sz = z + rng.nextInt(SPAWN_RADIUS * 2 + 1) - SPAWN_RADIUS, sy = y + rng.nextInt(3) - 1;
            if (!h.solid(sx, sy - 1, sz) || h.solid(sx, sy, sz) || h.solid(sx, sy + 1, sz)) continue;
            if (h.id(sx, sy, sz) == 6) continue;
            if (h.light(sx, sy, sz) > MAX_LIGHT) continue;
            h.spawn(kind, sx + 0.5, sy, sz + 0.5);
            made++;
        }
        return made;
    }

    /** The spin of the creature inside the cage (degrees), faster when a player is close. */
    public static float spin(float time, boolean active) { return (time * (active ? 200f : 40f)) % 360f; }

    public void clear() { timers.clear(); }
}
