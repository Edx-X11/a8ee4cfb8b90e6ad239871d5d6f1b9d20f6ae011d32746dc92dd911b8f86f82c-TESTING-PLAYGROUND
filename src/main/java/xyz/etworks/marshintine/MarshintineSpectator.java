package xyz.etworks.marshintine;

/**
 * v0.1.70 Spectator mode: fly anywhere, straight through blocks, and touch nothing.
 *
 * <p>Game mode numbers follow the save files: 0 Survival, 1 Creative, 3 Spectator (2 is left free and reads as
 * Survival). A spectator is also treated as Creative for everything that guards against harm (no damage, no hunger,
 * no drowning, monsters ignore you), but every way of changing the world is closed: no breaking, placing, using,
 * attacking, picking up, dropping, opening the inventory or catalog, or pressing plates and tripwires.</p>
 *
 * <p>Movement is always flight with no collision. Space rises, Sneak sinks, Sprint doubles the speed, and the mouse
 * wheel steps the flying speed through {@link #SPEEDS} (the hotbar has nothing to select). The camera may sit inside
 * solid rock: the mesher only draws faces that touch air, so from inside stone you see the caves around you, and the
 * "buried" overlay and suffocation are both switched off.</p>
 */
public final class MarshintineSpectator {
    private MarshintineSpectator() {}

    public static final int SURVIVAL = 0, CREATIVE = 1, SPECTATOR = 3;
    /**
     * v0.1.169 Explorer: what a Single Life realm becomes after its one death. Like a spectator (fly, never hurt,
     * touch nothing, no inventory) but solid: no flying through walls into caves you never found.
     */
    public static final int EXPLORER = 4;

    /** Flying speed steps, as multiples of {@link #BASE_SPEED}. */
    public static final double[] SPEEDS = {0.1, 0.25, 0.5, 1.0, 1.5, 2.0, 3.0, 4.0, 6.0};
    public static final int DEFAULT_SPEED = 3;
    /** Blocks a second at speed x1 (the same as Creative flight). */
    public static final double BASE_SPEED = 10.9, VERTICAL = 8.0;

    /** Reads a saved or typed mode number; anything unknown is Survival. */
    public static int clampMode(int m) { return m == CREATIVE || m == SPECTATOR || m == EXPLORER ? m : SURVIVAL; }

    /** Parses /gamemode arguments; returns -1 when the word is not a mode. */
    public static int parse(String word) {
        if (word == null) return -1;
        return switch (word.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "survival", "s", "0" -> SURVIVAL;
            case "creative", "c", "1" -> CREATIVE;
            case "spectator", "sp", "spec", "3" -> SPECTATOR;
            default -> -1;
        };
    }

    public static String name(int mode) {
        return switch (clampMode(mode)) { case CREATIVE -> "CREATIVE"; case SPECTATOR -> "SPECTATOR"; default -> "SURVIVAL"; };
    }

    public static String hint(int mode) {
        return switch (clampMode(mode)) {
            case CREATIVE -> "GAME MODE: CREATIVE (DOUBLE-TAP SPACE TO FLY, E FOR THE CATALOG)";
            case SPECTATOR -> "GAME MODE: SPECTATOR (FLY THROUGH ANYTHING, MOUSE WHEEL SETS THE SPEED)";
            default -> "GAME MODE: SURVIVAL";
        };
    }

    /** One wheel step up (+) or down (-); stays inside the table. */
    public static int stepSpeed(int idx, int steps) { return Math.max(0, Math.min(SPEEDS.length - 1, idx + steps)); }

    public static double speed(int idx, boolean sprint) {
        double s = BASE_SPEED * SPEEDS[Math.max(0, Math.min(SPEEDS.length - 1, idx))];
        return sprint ? s * 2.0 : s;
    }

    public static String speedLabel(int idx) {
        double m = SPEEDS[Math.max(0, Math.min(SPEEDS.length - 1, idx))];
        return "FLY SPEED x" + (m == Math.rint(m) ? String.valueOf((int) m) : String.valueOf(m));
    }

    /**
     * Velocity for this frame: forward and strafe inputs (-1..1, already normalised) turned by the yaw, plus Space or
     * Sneak for height. Vertical speed scales with the speed setting so slow spectating stays slow in every direction.
     */
    public static double[] velocity(double mf, double ms, boolean up, boolean down, double yawDeg, int idx, boolean sprint) {
        double spd = speed(idx, sprint), rad = Math.toRadians(yawDeg), sin = Math.sin(rad), cos = Math.cos(rad);
        double vy = ((up ? 1 : 0) - (down ? 1 : 0)) * VERTICAL * SPEEDS[Math.max(0, Math.min(SPEEDS.length - 1, idx))] * (sprint ? 2.0 : 1.0);
        return new double[]{(mf * sin + ms * cos) * spd, vy, (-mf * cos + ms * sin) * spd};
    }

    /** Moves the position with no collision, held inside the world's height (feet at least one block above the floor). */
    public static double[] move(double x, double y, double z, double[] v, double dt) {
        double ny = y + v[1] * dt;
        ny = Math.max(InfiniteChunkWorld.MIN_Y + 1, Math.min(InfiniteChunkWorld.MAX_Y - 2, ny));
        return new double[]{x + v[0] * dt, ny, z + v[2] * dt};
    }
}
