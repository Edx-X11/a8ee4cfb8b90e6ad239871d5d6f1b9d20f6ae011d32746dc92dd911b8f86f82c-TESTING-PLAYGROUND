package xyz.etworks.marshintine;

/**
 * The 20-minute day: 24,000 ticks at 20 ticks per second.
 *
 * <pre>
 *   ticks      0 .. 12,000   day      (10 min)
 *         12,000 .. 13,800   dusk     (1.5 min)
 *         13,800 .. 22,200   night    (7 min)
 *         22,200 .. 24,000   dawn     (1.5 min)
 * </pre>
 *
 * Renderers still take a "sun phase" in 0..1 where 0 is noon, 0.25 sunset, 0.5 midnight and 0.75 sunrise
 * (the value the game has always called worldTime). {@link #sunPhase(double)} maps ticks onto it piecewise,
 * so the sun spends 10 minutes above the horizon, sinks through dusk, and the sky, stars, aurora and wisp
 * spawning (all driven by the phase) follow the same pacing.
 */
public final class MarshintineDayCycle {
    private MarshintineDayCycle() {}

    public static final int TICKS_PER_SECOND = 20;
    public static final int TICKS_PER_DAY = 24000;
    public static final int DAY_END = 12000, DUSK_END = 13800, NIGHT_END = 22200;

    // Sun phase at each boundary: the sun is ~14 degrees up when the day ends and ~18 degrees down
    // when the night starts (dusk/dawn are the twilight in between).
    private static final double P_DAY_START = -0.21, P_DAY_END = 0.21, P_DUSK_END = 0.30, P_NIGHT_END = 0.70, P_DAWN_END = 0.79;

    /** Ticks after advancing by dt real seconds (wraps at one day). */
    public static double advance(double ticks, float dtSeconds) {
        double t = ticks + dtSeconds * (double) TICKS_PER_SECOND;
        t %= TICKS_PER_DAY;
        return t < 0 ? t + TICKS_PER_DAY : t;
    }

    /** Sun phase (0 = noon, 0.25 = sunset, 0.5 = midnight, 0.75 = sunrise) for a tick of the day. */
    public static float sunPhase(double ticks) {
        double t = ((ticks % TICKS_PER_DAY) + TICKS_PER_DAY) % TICKS_PER_DAY;
        double p;
        if (t < DAY_END) p = lerp(P_DAY_START, P_DAY_END, t / DAY_END);
        else if (t < DUSK_END) p = lerp(P_DAY_END, P_DUSK_END, (t - DAY_END) / (DUSK_END - DAY_END));
        else if (t < NIGHT_END) p = lerp(P_DUSK_END, P_NIGHT_END, (t - DUSK_END) / (NIGHT_END - DUSK_END));
        else p = lerp(P_NIGHT_END, P_DAWN_END, (t - NIGHT_END) / (TICKS_PER_DAY - NIGHT_END));
        p %= 1.0;
        return (float) (p < 0 ? p + 1.0 : p);
    }

    /** Inverse of {@link #sunPhase}: the tick of the day that shows a given sun phase. */
    public static double ticksForPhase(float phase) {
        double p = ((phase % 1.0) + 1.0) % 1.0;
        if (p >= P_DAWN_END) p -= 1.0;                      // 0.79..1 belongs to the morning (-0.21..0)
        if (p < P_DAY_END) return (p - P_DAY_START) / (P_DAY_END - P_DAY_START) * DAY_END;
        if (p < P_DUSK_END) return DAY_END + (p - P_DAY_END) / (P_DUSK_END - P_DAY_END) * (DUSK_END - DAY_END);
        if (p < P_NIGHT_END) return DUSK_END + (p - P_DUSK_END) / (P_NIGHT_END - P_DUSK_END) * (NIGHT_END - DUSK_END);
        return NIGHT_END + (p - P_NIGHT_END) / (P_DAWN_END - P_NIGHT_END) * (TICKS_PER_DAY - NIGHT_END);
    }

    /** A bed lets you sleep from late dusk until just before dawn (visual polish). */
    public static boolean canSleep(double ticks) {
        double t = ((ticks % TICKS_PER_DAY) + TICKS_PER_DAY) % TICKS_PER_DAY;
        return t >= DAY_END + 500 && t < TICKS_PER_DAY - 1000;
    }

    /** The clock while sleeping: eased from where you lay down to sunrise (tick 0 of the next day) as progress runs 0..1. */
    public static double sleepTicks(double start, float progress) {
        double s = ((start % TICKS_PER_DAY) + TICKS_PER_DAY) % TICKS_PER_DAY;
        double p = Math.max(0.0, Math.min(1.0, progress));
        if (p >= 1.0) return 0.0;
        double e = p * p * (3 - 2 * p);
        return (s + (TICKS_PER_DAY - s) * e) % TICKS_PER_DAY;
    }

    public static boolean isNight(double ticks) {
        double t = ((ticks % TICKS_PER_DAY) + TICKS_PER_DAY) % TICKS_PER_DAY;
        return t >= DUSK_END && t < NIGHT_END;
    }

    /** "DAY", "DUSK", "NIGHT" or "DAWN" (for the debug screen). */
    public static String partOfDay(double ticks) {
        double t = ((ticks % TICKS_PER_DAY) + TICKS_PER_DAY) % TICKS_PER_DAY;
        return t < DAY_END ? "DAY" : t < DUSK_END ? "DUSK" : t < NIGHT_END ? "NIGHT" : "DAWN";
    }

    /**
     * Value stored in world.dat: the tick count. Saves written before v0.1.3 hold the old 0..1 phase,
     * which this converts (a phase is always below 1, a tick count from a running world almost never is).
     */
    public static double ticksFromSaved(float saved) {
        if (Float.isNaN(saved) || saved < 0f) return 0.0;
        if (saved < 1.0f) return ticksForPhase(saved);
        return saved % TICKS_PER_DAY;
    }

    private static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
