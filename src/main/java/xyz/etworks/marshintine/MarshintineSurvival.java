package xyz.etworks.marshintine;

/**
 * Small survival rules shared by the player and mobs (v0.1.5), kept free of rendering so they can be unit tested.
 * Velocities are blocks per second; the classic per-tick numbers (20 ticks a second) are converted here.
 *
 * <ul>
 *   <li>Swimming: vertical speed keeps 0.8 of itself each tick and sinks by 0.02 b/tick each tick; holding Jump
 *       rises by 0.02 b/tick each tick instead. Terminal speeds are about 1.8 b/s down and 1.8 b/s up.</li>
 *   <li>Ladders: Forward into the wall or Jump climbs at 2.35 b/s, sneaking slides down at 0.9 b/s, otherwise the
 *       fall is capped at 3 b/s.</li>
 *   <li>Suffocation: eyes inside a full, opaque, colliding block.</li>
 * </ul>
 */
public final class MarshintineSurvival {
    private MarshintineSurvival() {}

    public static final double TICKS = 20.0;
    public static final double WATER_DRAG_PER_TICK = 0.8, SINK_PER_TICK = 0.02, SWIM_UP_PER_TICK = 0.02;
    public static final double SWIM_SPEED_FACTOR = 0.45;
    public static final double LADDER_CLIMB = 2.35, LADDER_SNEAK = -0.9, LADDER_MAX_FALL = -3.0;
    /** Upward speed of the hop that lifts a swimmer onto a shore or boat (about 1.1 blocks). */
    public static final double BREACH_HOP_VY = 7.0;

    /** One frame of swimming: returns the new vertical speed. */
    public static double swimVy(double vy, boolean swimUp, double dt) {
        double ticks = dt * TICKS;
        double drag = Math.pow(WATER_DRAG_PER_TICK, ticks);
        double accel = (swimUp ? SWIM_UP_PER_TICK : -SINK_PER_TICK) * TICKS * TICKS;   // b/s per second
        return vy * drag + accel * dt;
    }

    /** Terminal swim speed (b/s) for sinking or swimming up. */
    public static double terminalSwim(boolean up) {
        double a = up ? SWIM_UP_PER_TICK : -SINK_PER_TICK;
        return a * TICKS * TICKS / (-TICKS * Math.log(WATER_DRAG_PER_TICK));
    }

    /** One frame on a ladder: returns the new vertical speed. */
    public static double ladderVy(double vy, boolean climb, boolean sneak) {
        if (climb && !sneak) return LADDER_CLIMB;
        if (sneak) return Math.max(vy, LADDER_SNEAK);
        return Math.max(vy, LADDER_MAX_FALL);
    }

    /** True when a block at eye height chokes the player (full, opaque, colliding). */
    public static boolean suffocates(int id) {
        int b = id & 0xFF;
        if (b == 0 || b == 6) return false;
        return MarshintineMeshBuilder.isCutOccluder((byte) b) && MarshintineBlockProps.hasCollision(b)
                && MarshintineBlockProps.isFullCube(b);
    }
}
