package xyz.etworks.marshintine;

/**
 * Sea haar, view bobbing and held-item sway (Alpha v0.1.12).
 * <p>
 * <b>Sea haar</b>: the cold sea mist of the east coast. On roughly one morning in three (chosen from the realm seed and
 * the day, so everyone in a realm sees the same weather) a pale grey haar rolls over low ground around dawn, thickest
 * just after sunrise and burning off by late morning; rain makes it thicker and longer, and it thins out as you climb
 * (gone above about Y 120). It shortens the fog distance and greys the fog colour. The Misty Veil keeps its own haar.
 * <p>
 * <b>View bobbing</b> sways the camera gently with each step while walking on the ground; <b>held-item sway</b> lets
 * the item in your hand trail a little behind fast turns and look movements. Both can be switched off in
 * Options &gt; Video &gt; Water, Bloom, Haar.
 */
public final class MarshintineAtmosphere {
    /**
     * Fog under water (visual polish): {r, g, b, scale}. Near the surface the water is a clear sea-green blue seen out to
     * about 30 blocks; it grows murkier and darker with depth until, 60 or more blocks down, the view closes to about 7
     * blocks of deep indigo gloom. The scale multiplies the normal fog distance (fullView is that distance).
     */
    public static float[] underwaterFog(double eyeY, float day, float fullView) {
        double depth = Math.max(0.0, (InfiniteChunkWorld.SEA_LEVEL + 1) - eyeY);
        float f = (float) Math.min(1.0, depth / 60.0);
        float light = Math.max(0.22f, day) * (1f - 0.72f * f);
        // v0.1.17 follow-up: a softer, greener sea near the surface (less neon blue), fading to deep teal-indigo
        float r = (0.17f - 0.13f * f) * light + 0.012f, g = (0.38f - 0.25f * f) * light + 0.018f, b = (0.44f - 0.18f * f) * light + 0.03f;
        float dist = 40f - 33f * (float) Math.sqrt(f);
        return new float[]{r, g, b, Math.min(1f, dist / Math.max(1f, fullView))};
    }

    /**
     * Screen wash under water (v0.1.17 follow-up): {r, g, b, centreAlpha, edgeAlpha}. Light and green-tinted near the
     * surface, darker and stronger with depth; tint is the gear's base strength (lower with a diving helm).
     */
    public static float[] underwaterWash(double eyeY, float tint) {
        double depth = Math.max(0.0, (InfiniteChunkWorld.SEA_LEVEL + 1) - eyeY);
        float f = (float) Math.min(1.0, depth / 60.0);
        float a = tint * (0.40f + 0.45f * f);
        return new float[]{0.10f - 0.06f * f, 0.32f - 0.14f * f, 0.40f - 0.06f * f, Math.min(0.42f, a), Math.min(0.55f, 0.18f + 0.30f * f)};
    }

    /**
     * Void fog (v0.1.18): {r, g, b, scale, strength}. Below Y -1900 the light of the deep fades towards a dark violet
     * murk that closes in to about 10 blocks at the bedrock floor; strength 0 above -1900 (or with the option off).
     * v0.1.175: in a realm with the deeper strata the murk starts at -7600, above the floor at -8180.
     */
    public static float[] voidFog(double eyeY, float fullView, boolean enabled) {
        int fogY = MarshintineDeepStrata.voidFogY(MarshintineTerrainGen.active), floor = InfiniteChunkWorld.floorY();
        if (!enabled || eyeY >= fogY) return new float[]{0f, 0f, 0f, 1f, 0f};
        float f = (float) Math.min(1.0, (fogY - eyeY) / (double) (fogY - floor));
        float dist = 90f - 80f * (float) Math.sqrt(f);
        return new float[]{0.05f + 0.03f * (1f - f), 0.02f + 0.02f * (1f - f), 0.07f + 0.04f * (1f - f), Math.min(1f, dist / Math.max(1f, fullView)), f};
    }

    private MarshintineAtmosphere() {}

    /** Current haar strength 0..1 (eased), and the target it eases towards. */
    public static float haar, haarTarget;
    static double lastTicks = -1; static int day;
    /** Camera bob: phase in radians and strength 0..1. */
    public static float bobPhase, bobAmount;
    /** Hand sway: the lagging yaw and pitch. */
    public static float lagYaw, lagPitch;
    static boolean lagInit;

    static final float HAAR_R = 0.80f, HAAR_G = 0.83f, HAAR_B = 0.86f;

    /** Whether the given realm day is a haar day (about one in three). */
    public static boolean haarDay(long seed, int dayIndex) {
        long h = seed * 0x9E3779B97F4A7C15L + dayIndex * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return (h >>> 40) % 100 < 34;
    }

    /** Haar strength wanted at this moment (pure, for tests). Ticks follow MarshintineDayCycle (0 = morning, 22200 = dawn). */
    public static float target(long seed, int dayIndex, double ticks, double y, boolean raining, boolean veil) {
        if (veil) return 0f;
        boolean day = haarDay(seed, dayIndex);
        if (!day && !raining) return 0f;
        double t = ((ticks % 24000) + 24000) % 24000;
        double d = Math.abs(t - 23600); d = Math.min(d, 24000 - d);            // distance from just after sunrise
        double hold = raining ? 2600 : 1500, fade = raining ? 6000 : 4200;     // rain makes it linger
        float time = (float) (d <= hold ? 1.0 : Math.max(0.0, 1.0 - (d - hold) / (fade - hold)));
        float alt = (float) Math.max(0.0, Math.min(1.0, (120.0 - y) / 40.0));  // full below Y 80, gone at Y 120
        float s = (day ? 1f : 0.45f) * (raining ? 1.15f : 1f);
        return Math.min(1f, time * alt * s);
    }

    /** Once a frame: follows the haar target and counts days. */
    public static void update(float dt, long seed, double ticks, double y, boolean raining, boolean veil) {
        if (lastTicks >= 0 && ticks + 6000 < lastTicks) day++;   // the clock wrapped round to a new day
        lastTicks = ticks;
        haarTarget = GameOptions.seaHaar ? target(seed, day + (int) Math.floor(ticks / 24000.0), ticks, y, raining, veil) : 0f;
        if (!veil) haarTarget = Math.max(haarTarget, biomeHaar);   // v0.1.72: the Delta keeps its fog even with the sea haar off
        haar += (haarTarget - haar) * Math.min(1f, dt * 0.25f);
        if (Math.abs(haar - haarTarget) < 0.002f) haar = haarTarget;
    }

    /** v0.1.72: a biome's own fog (the BurTINAIN Delta), set by the game each frame; the haar never falls below it. */
    public static float biomeHaar = 0f;

    /** How much the fog distance shrinks (1 = none). */
    public static float fogScale() { return 1f - 0.72f * haar; }

    /** Greys a fog colour towards the haar (lit by daylight). */
    public static float[] fogColour(float r, float g, float b, float day) {
        float k = 0.85f * haar, lit = Math.max(0.28f, day);
        return new float[]{r + (HAAR_R * lit - r) * k, g + (HAAR_G * lit - g) * k, b + (HAAR_B * lit - b) * k};
    }

    // ---- bobbing ----------------------------------------------------------------------------------

    /** Advances the step cycle; speed is the horizontal speed in blocks per second. */
    public static void step(float dt, double speed, boolean onGround, boolean flying) {
        boolean walking = onGround && !flying && speed > 0.4;
        bobAmount += ((walking ? (float) Math.min(1.0, speed / 4.3) : 0f) - bobAmount) * Math.min(1f, dt * 8f);
        if (walking) bobPhase += (float) (dt * speed * 1.9);
        if (bobPhase > 1000f) bobPhase -= (float) (Math.PI * 300);
    }

    /** Camera offset {x, y, roll degrees, pitch degrees} for the current step (zero when bobbing is off). */
    public static float[] bob() {
        if (!GameOptions.viewBobbing || bobAmount < 0.001f) return new float[4];
        float a = bobAmount, s = (float) Math.sin(bobPhase), c = (float) Math.abs(Math.cos(bobPhase));
        return new float[]{s * 0.028f * a, -c * 0.032f * a, s * 0.45f * a, c * 0.35f * a};   /* v0.1.204: gentler, closer to Minecraft's */
    }

    // ---- hand sway --------------------------------------------------------------------------------

    /** Lets the hand trail behind the view; returns {yaw lag, pitch lag} in degrees, clamped. */
    public static float[] sway(float yaw, float pitch, float dt) {
        if (!lagInit) { lagYaw = yaw; lagPitch = pitch; lagInit = true; }
        float dy = yaw - lagYaw;
        while (dy > 180f) { dy -= 360f; lagYaw += 360f; }
        while (dy < -180f) { dy += 360f; lagYaw -= 360f; }
        float k = Math.min(1f, dt * 9f);
        lagYaw += (yaw - lagYaw) * k; lagPitch += (pitch - lagPitch) * k;
        if (!GameOptions.itemSway) return new float[2];
        return new float[]{Math.max(-14f, Math.min(14f, (yaw - lagYaw) * 0.55f)), Math.max(-10f, Math.min(10f, (pitch - lagPitch) * 0.55f))};
    }
}
