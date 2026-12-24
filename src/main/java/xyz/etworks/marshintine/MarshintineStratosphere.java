package xyz.etworks.marshintine;

/**
 * Alpha v0.1.19 "Stratosphere and Storms": everything that happens high above the Highlands and in its weather.
 *
 * <ul>
 * <li><b>Thin air</b>: above {@link #HIGH_AIR_Y} jumps are {@link #HIGH_JUMP} times as strong.</li>
 * <li><b>Cirrus layer</b>: a flat, patchy veil of high cloud at {@link #CIRRUS_Y} ({@link #cirrus}).</li>
 * <li><b>Sky Citadels</b>: one ruined citadel per {@link #CITADEL_CELL} x {@link #CITADEL_CELL} chunks, floating
 *     between {@link #CITADEL_MIN_Y} and {@link #CITADEL_MAX_Y} ({@link #citadelIn}, {@link #buildCitadel}); only in
 *     realms made with v0.1.19 or later ({@link #GEN_VERSION}), so old realms never change.</li>
 * <li><b>Highland Glider</b>: hold it while falling to glide; magma-vent updrafts lift it ({@link #glide}).</li>
 * <li><b>Wind Skiff</b>: a two-seat sail craft that flies with the wind ({@link #skiffVelocity}).</li>
 * <li><b>Thunderstorms</b>: seeded storms with lightning; a Lightning Rod within {@link #ROD_REACH} blocks catches
 *     the strike and gives a full-strength (15) Marshdust pulse ({@link Storms}).</li>
 * <li><b>Seasons</b>: spring, summer, autumn and winter, {@link #SEASON_DAYS} days each, switchable in Options
 *     ({@link #season}).</li>
 * </ul>
 * Storm Sentinels and Sky Wisps (the citadel guardians) are described here ({@link #SENTINEL}, {@link #WISP}); their
 * spawn rules are {@link #guardianAt}. Everything is deterministic from the realm seed.
 */
public final class MarshintineStratosphere {
    private MarshintineStratosphere() { }

    // ---- ids (append-only) ---------------------------------------------------------------------------------------
    public static final int HIGHLAND_GLIDER = 377, WIND_SKIFF = 378, LIGHTNING_ROD = 379, STORM_CORE = 380, CITADEL_BRICK = 381, WISP_MOTE = 382;
    public static final int FIRST_ITEM = HIGHLAND_GLIDER, LAST_ITEM = WISP_MOTE;
    /** Stone-host states (block 25), after v0.1.18's 9..11. */
    public static final int S_LIGHTNING_ROD = 12, S_CITADEL_BRICK = 13;
    /** Creature kinds of the citadel guardians (after the v0.1.9 bosses, 21 and 22). */
    public static final int SENTINEL = 23, WISP = 24;
    public static final int GEN_VERSION = 119;

    // ---- heights -------------------------------------------------------------------------------------------------
    public static final int HIGH_AIR_Y = 900, CIRRUS_Y = 1100, CITADEL_MIN_Y = 1200, CITADEL_MAX_Y = 1950, CITADEL_CELL = 36;
    public static final double HIGH_JUMP = 1.25;
    public static final int SEASON_DAYS = 7, ROD_REACH = 32, ROD_PULSE = 15, ROD_PULSE_TICKS = 8;

    static final int AIR = 0, STONE_HOST = 25, SLATE = 3, GLASS = 26, LANTERN = 82, LADDER = 70;

    public static boolean on(MarshintineWorldgenSettings s) { return s != null && s.genVersion >= GEN_VERSION; }

    /** The jump speed at height y: stronger in the thin air above {@link #HIGH_AIR_Y}. */
    public static double jumpVy(double base, double y) { return y >= HIGH_AIR_Y ? base * HIGH_JUMP : base; }

    // ---- hashing ---------------------------------------------------------------------------------------------------
    static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xFF51AFD7ED558CCDL;
        z = (z ^ (z >>> 33)) * 0xC4CEB9FE1A85EC53L;
        return z ^ (z >>> 33);
    }
    static long hash(long seed, long a, long b, long salt) { return mix(seed ^ mix(a * 0x9E3779B97F4A7C15L + b * 0xC2B2AE3D27D4EB4FL + salt)); }
    static double unit(long h) { return (h >>> 11) * 0x1.0p-53; }

    // ---- cirrus ------------------------------------------------------------------------------------------------------
    /** Cirrus cover (0 clear .. 1 thick) over block column (x, z); drifting with time t (seconds). */
    public static double cirrus(long seed, double x, double z, double t) {
        double u = (x + t * 1.6) / 96.0, v = z / 160.0;   // long streaks along the wind
        double n = value(seed, u, v) * 0.65 + value(seed ^ 0x5151, u * 2.7, v * 2.7) * 0.35;
        return Math.max(0, Math.min(1, (n - 0.48) * 3.2));
    }
    static double value(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = unit(hash(seed, x0, z0, 7)), b = unit(hash(seed, x0 + 1, z0, 7)), c = unit(hash(seed, x0, z0 + 1, 7)), d = unit(hash(seed, x0 + 1, z0 + 1, 7));
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    // ---- citadels ------------------------------------------------------------------------------------------------------
    /** A citadel: centre block (x, y, z), radius of its platform, number of floors of the keep. */
    public record Citadel(int x, int y, int z, int radius, int floors) { }

    /** The citadel of the cell holding chunk (cx, cz). Every cell has exactly one. */
    public static Citadel citadelIn(long seed, int cx, int cz) {
        int gx = Math.floorDiv(cx, CITADEL_CELL), gz = Math.floorDiv(cz, CITADEL_CELL);
        long h = hash(seed, gx, gz, 0xC17AD3L);
        int ox = 4 + (int) ((h & 0xFFFF) % (CITADEL_CELL - 8)), oz = 4 + (int) (((h >>> 16) & 0xFFFF) % (CITADEL_CELL - 8));
        int radius = 18 + (int) ((h >>> 32) % 9);
        int floors = 3 + (int) ((h >>> 40) % 3);
        int top = CITADEL_MAX_Y - 10 - floors * 7 - 12;
        int y = CITADEL_MIN_Y + 20 + (int) ((h >>> 48) % Math.max(1, top - CITADEL_MIN_Y - 20));
        return new Citadel((gx * CITADEL_CELL + ox) * 16 + 8, y, (gz * CITADEL_CELL + oz) * 16 + 8, radius, floors);
    }

    public interface Writer { void set(int x, int y, int z, int id, int meta); }

    /**
     * Writes the parts of the citadel near chunk (cx, cz) that fall inside that chunk: an inverted rock cone with a
     * citadel-brick platform, a broken curtain wall with four towers, the central keep (windows, a lantern on each
     * floor, a broken roof) and a lightning rod on the keep. Returns the number of blocks written.
     */
    public static int buildCitadel(long seed, int cx, int cz, Writer out) {
        Citadel c = citadelIn(seed, cx, cz);
        int x0 = cx * 16, z0 = cz * 16, n = 0, reach = c.radius() + 6;
        if (x0 + 15 < c.x() - reach || x0 > c.x() + reach || z0 + 15 < c.z() - reach || z0 > c.z() + reach) return 0;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz, dx = x - c.x(), dz = z - c.z();
            double d = Math.sqrt(dx * dx + dz * dz);
            long cell = hash(seed, x, z, 0xB41CL);
            if (d <= c.radius()) {
                // the floating rock beneath: deepest under the middle, ragged at the rim
                int depth = (int) ((1 - d / c.radius()) * c.radius() * 0.9) + 2 + (int) (cell & 3);
                for (int y = c.y() - depth; y < c.y(); y++) { out.set(x, y, z, SLATE, 0); n++; }
                boolean fallen = d > c.radius() - 3 && (cell & 7) == 0;   // a few rim stones have crumbled away
                if (!fallen) { out.set(x, c.y(), z, STONE_HOST, S_CITADEL_BRICK); n++; }
                // curtain wall with crenels, broken in places
                if (d > c.radius() - 2.2 && d <= c.radius() - 1.2) {
                    int h = 4 + (int) ((cell >>> 8) % 3);
                    if (((cell >>> 12) & 7) == 0) h = 1;
                    for (int y = 1; y <= h; y++) if (y < h || ((dx + dz) & 1) == 0) { out.set(x, c.y() + y, z, STONE_HOST, S_CITADEL_BRICK); n++; }
                }
            }
            // four towers on the diagonals
            int t = (int) Math.round(c.radius() * 0.68);
            for (int[] s : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                double td = Math.hypot(dx - s[0] * t, dz - s[1] * t);
                if (td <= 3.2 && td > 1.9) for (int y = 1; y <= 11; y++) { out.set(x, c.y() + y, z, STONE_HOST, S_CITADEL_BRICK); n++; }
            }
            // the keep: a hollow square with windows
            int half = 6, kh = c.floors() * 7;
            if (Math.abs(dx) <= half && Math.abs(dz) <= half) {
                boolean wall = Math.abs(dx) == half || Math.abs(dz) == half;
                for (int y = 1; y <= kh; y++) {
                    int f = (y - 1) % 7;
                    if (wall) {
                        boolean window = (f == 3 || f == 4) && (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                        boolean door = y <= 3 && dz == -half && Math.abs(dx) <= 1;
                        if (door) continue;
                        out.set(x, c.y() + y, z, window ? GLASS : STONE_HOST, window ? 0 : S_CITADEL_BRICK); n++;
                    } else if (f == 0 && y > 1) { out.set(x, c.y() + y, z, STONE_HOST, S_CITADEL_BRICK); n++; }   // floors
                    else if (f == 6 && dx == 0 && dz == 0) { out.set(x, c.y() + y, z, LANTERN, 0); n++; }        // a lantern hangs under each floor
                    else if (!(dx == half - 1 && dz == half - 1 && f > 0)) { out.set(x, c.y() + y, z, AIR, 0); }    // inside is open
                }
                // stairwell corner: an open shaft with a ladder
                if (dx == half - 1 && dz == half - 1) for (int y = 1; y <= kh; y++) { out.set(x, c.y() + y, z, LADDER, 0); n++; }
                // a broken roof
                if (((cell >>> 20) & 3) != 0) { out.set(x, c.y() + kh + 1, z, STONE_HOST, S_CITADEL_BRICK); n++; }
                if (dx == 0 && dz == 0) for (int y = kh + 2; y <= kh + 4; y++) { out.set(x, c.y() + y, z, STONE_HOST, S_LIGHTNING_ROD); n++; }
            }
        }
        return n;
    }

    /** Guardian spawn kind (SENTINEL, WISP or 0) for a dark, open spot (x, y, z) at a citadel. */
    public static int guardianAt(long seed, int x, int y, int z, boolean storming) {
        Citadel c = citadelIn(seed, Math.floorDiv(x, 16), Math.floorDiv(z, 16));
        double d = Math.hypot(x - c.x(), z - c.z());
        if (d > c.radius() + 24 || y < c.y() - 30 || y > c.y() + c.floors() * 7 + 24) return 0;
        if (d <= c.radius() && y > c.y() && y <= c.y() + 12) return SENTINEL;   // on the platform and wall walks
        return storming || (hash(seed, x, z, y) & 1) == 0 ? WISP : 0;           // wisps drift round the rock
    }
    /** Guardian stats: {health, attack, speed x100, drop item}. */
    public static int[] guardianStats(int kind) {
        return switch (kind) {
            case SENTINEL -> new int[]{40, 7, 70, STORM_CORE};
            case WISP -> new int[]{8, 2, 160, WISP_MOTE};
            default -> null;
        };
    }

    // ---- glider and skiff ------------------------------------------------------------------------------------------
    public static final double GLIDE_FALL = -2.4, GLIDE_SPEED = 11.0, SKIFF_SPEED = 9.0;

    /**
     * One step of gliding. {@code v} = {vx, vy, vz} (blocks/s) is updated in place: the fall is capped at
     * {@link #GLIDE_FALL}, the glider is carried forward along the look direction (yaw in degrees, the game's
     * convention: forward is (sin yaw, -cos yaw)) with the walking input still steering a little, and an updraft
     * (blocks/s^2, 0 for none) lifts it. Returns true while gliding.
     */
    public static boolean glide(double[] v, double yawDeg, double updraft, double dt, boolean onGround) { return glide(v, yawDeg, updraft, dt, onGround, 1.0); }

    /** The same with the glide speed scaled (v0.1.107 Galewing). */
    public static boolean glide(double[] v, double yawDeg, double updraft, double dt, boolean onGround, double speedMult) {
        if (onGround || (v[1] > 0 && updraft <= 0)) return false;
        double yaw = Math.toRadians(yawDeg);
        double fx = Math.sin(yaw), fz = -Math.cos(yaw);
        v[0] = v[0] * 0.3 + fx * GLIDE_SPEED * speedMult * 0.7;
        v[2] = v[2] * 0.3 + fz * GLIDE_SPEED * speedMult * 0.7;
        if (updraft > 0) v[1] = Math.min(6.0, v[1] + updraft * dt);
        else if (v[1] < GLIDE_FALL) v[1] += (GLIDE_FALL - v[1]) * Math.min(1, dt * 6);
        return true;
    }

    /** Wind direction (radians) and strength (0..1) at time t: slowly veering, stronger in storms and up high. */
    public static double[] wind(long seed, double t, double y, boolean storm) {
        double dir = value(seed ^ 0x77, t / 900.0, 0) * Math.PI * 4;
        double s = 0.3 + 0.4 * value(seed ^ 0x99, t / 300.0, 1) + (storm ? 0.3 : 0) + Math.max(0, Math.min(0.2, (y - 200) / 4000.0));
        return new double[]{dir, Math.min(1, s)};
    }
    /** Skiff velocity {vx, vz} for sail heading {@code headingDeg}: fastest running before the wind. */
    public static double[] skiffVelocity(double headingDeg, double[] wind) {
        double h = Math.toRadians(headingDeg), hx = Math.sin(h), hz = -Math.cos(h);
        double wx = Math.cos(wind[0]), wz = Math.sin(wind[0]);
        double along = hx * wx + hz * wz;                       // 1 running, -1 into the wind
        double speed = SKIFF_SPEED * (0.35 + 0.65 * wind[1]) * (0.55 + 0.45 * along);
        return new double[]{hx * speed, hz * speed};
    }
    public static final int SKIFF_SEATS = 2;

    // ---- seasons ---------------------------------------------------------------------------------------------------
    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }
    public static boolean seasonsEnabled = true;

    /** The season on day {@code day} (0-based); always summer when seasons are off. */
    public static Season season(long day, boolean enabled) {
        if (!enabled) return Season.SUMMER;
        return Season.values()[(int) (Math.floorMod(day, 4L * SEASON_DAYS) / SEASON_DAYS)];
    }
    /** How much more (or less) likely snow is than rain: winter brings snow down to the lowlands. */
    public static int snowLineShift(Season s) { return switch (s) { case WINTER -> -120; case AUTUMN -> -30; case SPRING -> -10; case SUMMER -> 40; }; }
    /** Foliage tint {r, g, b} multipliers for the season. */
    public static float[] foliageTint(Season s) {
        return switch (s) {
            case SPRING -> new float[]{0.92f, 1.06f, 0.90f};
            case SUMMER -> new float[]{1f, 1f, 1f};
            case AUTUMN -> new float[]{1.22f, 0.86f, 0.62f};
            case WINTER -> new float[]{0.88f, 0.90f, 0.98f};
        };
    }
    /** Storm chance multiplier per season. */
    public static double stormChance(Season s) { return switch (s) { case SUMMER -> 1.6; case AUTUMN -> 1.3; case SPRING -> 0.9; case WINTER -> 0.4; }; }

    // ---- drawing (cirrus and the lightning bolt) -------------------------------------------------------------------
    /** The jagged path of a bolt from the cloud base down to (x, y, z): a list of {x, y, z} points, seeded. */
    public static java.util.List<double[]> boltPath(long seed, int x, int y, int z) {
        java.util.List<double[]> pts = new java.util.ArrayList<>();
        double top = Math.max(y + 60, 260), cx = x + 0.5, cz = z + 0.5;
        int steps = 18; long h = hash(seed, x, z, y);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, py = top + (y + 1 - top) * t;
            double j = i == steps ? 0 : (1 - t) * 5;
            pts.add(new double[]{cx + (unit(hash(h, i, 1, 3)) - 0.5) * j * 2, py, cz + (unit(hash(h, i, 2, 3)) - 0.5) * j * 2});
        }
        return pts;
    }

    // ---- storms ----------------------------------------------------------------------------------------------------
    /** Thunderstorms: a seeded state machine; {@link #tick} returns strikes to apply. */
    public static final class Storms {
        public boolean storming;
        public float timeLeft = 600f, nextStrike = 8f;
        private long n;
        private final long seed;
        public Storms(long seed) { this.seed = seed; }

        /** Finds the rod a strike near (x, z) jumps to: the closest lightning rod in reach, or null. */
        public static int[] rodFor(Iterable<int[]> rods, int x, int z) {
            int[] best = null; double bd = ROD_REACH + 0.5;
            for (int[] r : rods) { double d = Math.hypot(r[0] - x, r[2] - z); if (d < bd) { bd = d; best = r; } }
            return best;
        }

        /**
         * Advances by dt seconds. When raining it may become a storm (more likely in summer); during a storm,
         * every few seconds a strike lands near (px, pz): the result is {x, z} or null.
         */
        public int[] tick(float dt, boolean raining, Season season, double px, double pz) {
            timeLeft -= dt;
            if (timeLeft <= 0) {
                double roll = unit(hash(seed, n++, 0, 0x570));
                storming = raining && roll < 0.30 * stormChance(season);
                timeLeft = storming ? 180f + (float) (roll * 600) : 400f + (float) (roll * 900);
            }
            if (!raining) storming = false;
            if (!storming) return null;
            nextStrike -= dt;
            if (nextStrike > 0) return null;
            long h = hash(seed, n++, 1, 0x571);
            nextStrike = 4f + (float) (unit(h) * 14);
            double a = unit(h >>> 7) * Math.PI * 2, r = 12 + unit(h >>> 3) * 84;
            return new int[]{(int) Math.floor(px + Math.cos(a) * r), (int) Math.floor(pz + Math.sin(a) * r)};
        }
    }

    // ---- lightning rods ---------------------------------------------------------------------------------------------
    private static final java.util.Map<Long, Integer> CHARGED = new java.util.concurrent.ConcurrentHashMap<>();
    public static boolean isRod(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta == S_LIGHTNING_ROD; }
    /** Lightning hit the rod at (x, y, z): it is a full-strength Marshdust source for {@link #ROD_PULSE_TICKS} ticks. */
    public static void strikeRod(int x, int y, int z) { CHARGED.put(MarshintineMarshdust.pack(x, y, z), ROD_PULSE_TICKS); }
    public static boolean rodCharged(int x, int y, int z) { return !CHARGED.isEmpty() && CHARGED.containsKey(MarshintineMarshdust.pack(x, y, z)); }
    /** One Marshdust tick: struck rods fade. */
    public static void tickRods() { if (!CHARGED.isEmpty()) CHARGED.replaceAll((k, v) -> v - 1); CHARGED.values().removeIf(v -> v <= 0); }

    /**
     * Where a strike near (x, z) lands: the top of the nearest lightning rod within {@link #ROD_REACH} blocks, else the
     * highest block of (x, z). {@code top} gives a column's highest non-air y. Returns {x, y, z, 1 if a rod}.
     */
    public static int[] strikeTarget(MarshintineVerticality.Blocks w, java.util.function.IntBinaryOperator top, int x, int z) {
        int[] best = null; double bd = ROD_REACH + 0.5;
        for (int dx = -ROD_REACH; dx <= ROD_REACH; dx++) for (int dz = -ROD_REACH; dz <= ROD_REACH; dz++) {
            double d = Math.hypot(dx, dz);
            if (d >= bd) continue;
            int y = top.applyAsInt(x + dx, z + dz);
            if (isRod(w.at(x + dx, y, z + dz), w.meta(x + dx, y, z + dz))) { bd = d; best = new int[]{x + dx, y, z + dz, 1}; }
        }
        return best != null ? best : new int[]{x, top.applyAsInt(x, z), z, 0};
    }

    // ---- items -----------------------------------------------------------------------------------------------------
    /** v0.1.19 shaped recipes over the trimmed pattern p (h rows, w columns); null when none matches. */
    public static int[] recipe(int[] p, int h, int w) {
        if (p == null) return null;
        switch (shape(p, h, w)) {
            case "WWW/R.R": return new int[]{HIGHLAND_GLIDER, 1};          // heather-wool canopy on an iron-rod frame
            case ".W./.R./PPP": return new int[]{WIND_SKIFF, 1};          // sail, mast and a planked hull
            case "R/R/C": return new int[]{LIGHTNING_ROD, 1};             // two rods on a cobalt ingot
            case "SS/SK": case "SS/KS": case "KS/SS": case "SK/SS": return new int[]{CITADEL_BRICK, 4};   // slate bound by a storm core
            default: return null;
        }
    }
    static final int WOOL = 30, PLANKS = 10, IRON_ROD = 55, COBALT_INGOT = 85;
    static String shape(int[] p, int h, int w) {
        StringBuilder b = new StringBuilder();
        for (int r = 0; r < h; r++) {
            if (r > 0) b.append('/');
            for (int c = 0; c < w; c++) {
                int id = p[r * w + c];
                b.append(id == 0 ? '.' : id == WOOL ? 'W' : id == IRON_ROD ? 'R' : id == PLANKS ? 'P' : id == COBALT_INGOT ? 'C'
                        : id == SLATE ? 'S' : id == STORM_CORE ? 'K' : '?');
            }
        }
        return b.toString();
    }
}
