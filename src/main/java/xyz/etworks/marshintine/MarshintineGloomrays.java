package xyz.etworks.marshintine;

import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.83 "The Depths Awaken", part two: the Gloomrays and the Abyss Lantern.
 *
 * <ul>
 *   <li><b>Gloomrays</b> (creature 33) are wide, flat, dark fliers that live around the Abyssal Spires. They wheel
 *   slowly round the spire they belong to, their pale undersides and glowing spots catching the moss light. When a
 *   climber comes within 22 blocks they fold their wings and swoop, striking for 4, then climb back to their circle to
 *   wheel round again. 16 health. Up to four at a time, only in the Hollow's deep (below Y -370) and only within reach
 *   of a spire.</li>
 *   <li>They drop <b>gloom membrane</b> (and now and then a shard of abyssite).</li>
 *   <li>The <b>Abyss Lantern</b>: four gloom membrane round a piece of abyssite. Held, it is the brightest light you
 *   can carry, and Gloomrays will not swoop at anyone holding one: they wheel past and leave them be.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineGloomrays {
    private MarshintineGloomrays() {}

    public static final int GLOOMRAY = 33;
    public static final int GLOOM_MEMBRANE = 504, ABYSS_LANTERN = 505;
    public static final int MAX_ALIVE = 4, DEEP_Y = -370;
    public static final double HUNT_RANGE = 22, REACH = 70;
    static final float SPAWN_EVERY = 4f;

    /** Set by the game each frame: the player is holding an Abyss Lantern. */
    static boolean lanternHeld = false;
    static float spawnTimer = 0f;

    /** Gloomrays swoop within 22 blocks, unless the climber holds an Abyss Lantern. */
    public static boolean hunts(double dist, double dy, boolean lantern) { return !lantern && dist < HUNT_RANGE && Math.abs(dy) < 14; }
    public static boolean hunts(double dist, double dy) { return hunts(dist, dy, lanternHeld); }

    // ---- where they live ----------------------------------------------------------------------------------------------
    /** The spire nearest a point (within REACH of its axis), or null. */
    public static MarshintineAbyss.Spire nearest(long seed, double x, double z) {
        MarshintineAbyss.Spire best = null; double bd = REACH;
        int gx0 = Math.floorDiv((int) Math.floor(x), MarshintineAbyss.CELL), gz0 = Math.floorDiv((int) Math.floor(z), MarshintineAbyss.CELL);
        for (int gx = gx0 - 1; gx <= gx0 + 1; gx++) for (int gz = gz0 - 1; gz <= gz0 + 1; gz++) {
            MarshintineAbyss.Spire s = MarshintineAbyss.of(seed, gx, gz);
            if (s == null) continue;
            double d = Math.hypot(x - s.x(), z - s.z());
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    /** Whether Gloomrays may gather here: the Hollow, the deep, a spire within reach, a realm that has spires. */
    public static boolean allowed(int dimension, double py, boolean spires, boolean mobSpawning, int difficulty) {
        return dimension == MarshintineOldKeeps.HOLLOW && py < DEEP_Y && spires && mobSpawning && difficulty > 0;
    }

    /** Every four seconds, if fewer than four are about, one comes out of the dark near the spire, level with you. */
    public static void tick(float dt, boolean ok, long seed, double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        spawnTimer -= dt;
        if (!ok || spawnTimer > 0f) return;
        spawnTimer = SPAWN_EVERY;
        if (w.alive(GLOOMRAY) >= MAX_ALIVE) return;
        MarshintineAbyss.Spire s = nearest(seed, px, pz);
        if (s == null) return;
        double[] at = spawnPoint(s, py, rng);
        if (at == null) return;
        for (int dy = 0; dy < 3; dy++) if (w.block((int) Math.floor(at[0]), (int) Math.floor(at[1]) + dy, (int) Math.floor(at[2])) != 0) return;   // only into open air
        w.spawn(GLOOMRAY, at[0], at[1], at[2]);
    }

    /** A point in the open air beside the spire, within ten blocks of your height and inside the spire's span. */
    public static double[] spawnPoint(MarshintineAbyss.Spire s, double py, Random rng) {
        int y = (int) Math.floor(py) + rng.nextInt(21) - 10;
        int up = y - MarshintineAbyss.BASE_Y;
        if (up < 10 || up > s.height() - 4) return null;
        double[] sl = MarshintineAbyss.slice(s, up);
        double a = rng.nextDouble() * Math.PI * 2, r = sl[0] + 6 + rng.nextDouble() * 8;
        return new double[]{s.x() + sl[1] + Math.cos(a) * r, y + 0.5, s.z() + sl[2] + Math.sin(a) * r};
    }

    // ---- how they fly -------------------------------------------------------------------------------------------------
    /**
     * Unhunting, a Gloomray wheels round the spot it came out at (targetX/targetZ, picked at its first step) at a
     * radius of nine. Hunting, it swoops at you at speed 7; after a strike or two seconds it climbs away for three.
     */
    static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean hunt, float dt) {
        if (m.growTimer == 0f) { m.growTimer = (float) m.y; double a = rng.nextDouble() * Math.PI * 2; m.targetX = m.x - Math.cos(a) * 9; m.targetZ = m.z - Math.sin(a) * 9; }   // home: its circle and height
        m.stateTimer -= dt; m.timer += dt;
        double tx, ty, tz, sp;
        boolean climbing = m.stateTimer > 0f;
        if (hunt && !climbing) {
            tx = px; ty = py + 0.6; tz = pz; sp = 7.0;
            if (m.timer > 2f) { m.stateTimer = 3f; m.timer = 0f; }   // a missed pass: pull out and climb
        } else {
            double ang = Math.atan2(m.z - m.targetZ, m.x - m.targetX) + 0.55;   // a little ahead round the circle
            tx = m.targetX + Math.cos(ang) * 9; tz = m.targetZ + Math.sin(ang) * 9;
            ty = m.growTimer + (climbing ? 4 : Math.sin(m.walkPhase * 0.15) * 2);
            sp = climbing ? 4.5 : 3.0;
            if (!hunt) m.timer = 0f;
        }
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt;   // rise over the rock
        else { m.targetX += (m.x - m.targetX) * 0.3; m.targetZ += (m.z - m.targetZ) * 0.3; }  // too tight: draw the circle in
        m.vx = m.vy = m.vz = 0;
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 3f);
        m.headPitch = (float) Math.toDegrees(Math.atan2(-dy, Math.hypot(dx, dz))) * 0.6f;
        m.walkPhase += dt * (hunt && !climbing ? 2f : 5f); m.walkAmount = hunt && !climbing ? 0.2f : 1f;   // wings fold in the swoop
        double dist = Math.hypot(px - m.x, pz - m.z);
        if (hunt && !climbing && dist < 1.6 && Math.abs(py + 0.6 - m.y) < 1.6) {
            MarshintineHostiles.attack(m, 1.0f);
            m.stateTimer = 3f; m.timer = 0f;   // struck: climb away
        }
    }

    // ---- its look (mob sheet tiles 121..123) --------------------------------------------------------------------------
    static final int T_BACK = 121, T_BELLY = 122, T_SPOT = 123;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_BACK -> {   // near-black, with faint indigo ripples
                boolean ripple = ((x + (int) (Math.sin(y * 0.8) * 2)) % 5) == 0;
                yield ripple ? MarshintineHostileModels.argb(255, 40, 38, 96) : MarshintineHostileModels.argb(255, (int) (18 + n * 12), (int) (16 + n * 10), (int) (34 + n * 16));
            }
            case T_BELLY -> MarshintineHostileModels.argb(255, (int) (150 + n * 30), (int) (160 + n * 30), (int) (176 + n * 24));
            case T_SPOT -> {   // a glowing teal spot on dark skin
                double d = Math.hypot(x - 7.5, y - 7.5);
                yield d < 3 ? MarshintineHostileModels.argb(255, 170, 255, 230) : d < 5 ? MarshintineHostileModels.argb(255, 60, 200, 170) : MarshintineHostileModels.argb(255, 22, 20, 40);
            }
            default -> 0;
        };
    }

    /** A flat diamond body, two long wings that beat in a slow wave, a whip of a tail, and a row of glowing spots. */
    static void draw(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase, fold = m.walkAmount, hit = MarshintineHostileModels.strike(m);
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = Math.max(saved, 0.55f);
        glPushMatrix(); glTranslatef(0, 0.5f, 0); glRotatef(m.headPitch, 1, 0, 0);
        MarshintinePassiveMobs.boxT(-0.3f, -0.08f, -0.6f, 0.3f, 0.08f, 0.5f, T_BACK, T_BELLY, T_BACK, T_BACK, T_BACK);   // the body
        MarshintineHostileModels.box(-0.18f, 0.08f, -0.52f, -0.08f, 0.1f, -0.42f, T_SPOT);                                 // the eyes on top
        MarshintineHostileModels.box(0.08f, 0.08f, -0.52f, 0.18f, 0.1f, -0.42f, T_SPOT);
        for (int i = 0; i < 3; i++) MarshintineHostileModels.box(-0.05f, 0.08f, -0.2f + i * 0.22f, 0.05f, 0.1f, -0.1f + i * 0.22f, T_SPOT);
        for (int side = -1; side <= 1; side += 2) {   // wings in two joints, the outer one lagging, for a wave
            float beat = (float) Math.sin(t) * 28f * fold, lag = (float) Math.sin(t - 0.9) * 22f * fold, tuck = (1 - fold) * 55f;
            glPushMatrix(); glTranslatef(side * 0.3f, 0, 0); glRotatef(side * (beat - tuck - hit * 10f), 0, 0, 1);
            MarshintinePassiveMobs.boxT(side > 0 ? 0f : -0.7f, -0.04f, -0.45f, side > 0 ? 0.7f : 0f, 0.04f, 0.35f, T_BACK, T_BELLY, T_BACK, T_BACK, T_BACK);
            glTranslatef(side * 0.7f, 0, 0); glRotatef(side * lag, 0, 0, 1);
            MarshintinePassiveMobs.boxT(side > 0 ? 0f : -0.55f, -0.03f, -0.3f, side > 0 ? 0.55f : 0f, 0.03f, 0.15f, T_BACK, T_BELLY, T_BACK, T_BACK, T_BACK);
            MarshintineHostileModels.box(side > 0 ? 0.3f : -0.42f, 0.03f, -0.15f, side > 0 ? 0.42f : -0.3f, 0.05f, -0.03f, T_SPOT);
            MarshintineHostileModels.box(side > 0 ? 0.1f : -0.22f, -0.06f, -0.1f, side > 0 ? 0.22f : -0.1f, -0.04f, 0.02f, T_SPOT);   // and under the wing, so it glints from below
            glPopMatrix();
        }
        glPushMatrix(); glTranslatef(0, 0, 0.5f); glRotatef((float) Math.sin(t * 0.7) * 20f, 0, 1, 0);   // the tail
        MarshintineHostileModels.box(-0.03f, -0.03f, 0f, 0.03f, 0.03f, 0.8f, T_BACK);
        glPopMatrix();
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }

    // ---- items ---------------------------------------------------------------------------------------------------------
    /** The Abyss Lantern: gloom membrane on the four sides, abyssite in the middle. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        int M = GLOOM_MEMBRANE, A = MarshintineAbyss.ABYSSITE;
        int[] want = {0, M, 0, M, A, M, 0, M, 0};
        for (int i = 0; i < 9; i++) if (p[i] != want[i]) return null;
        return new int[]{ABYSS_LANTERN, 1};
    }

    /** Held: the brightest carried light, cool white-blue. */
    public static int[] heldLight(int id) { return id == ABYSS_LANTERN ? new int[]{13, 98} : null; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == GLOOM_MEMBRANE) {   // a ragged dark leaf of skin with one glowing spot
            for (int y = 2; y < 14; y++) for (int x = 2; x < 14; x++) {
                double cx = x - 7.5, cy = y - 7.5;
                if (Math.abs(cx) / 5.8 + Math.abs(cy) / 5.2 > 1 || ((x * 7 + y * 3) % 11 == 0 && Math.abs(cx) + Math.abs(cy) > 4)) continue;
                double d = Math.hypot(cx - 1, cy + 1);
                t[y * 16 + x] = d < 1.2 ? 0xFFAAFFE6 : d < 2.2 ? 0xFF3CC8AA : (cy > 1 ? 0xFF8C94A8 : 0xFF2A2650);
            }
            return t;
        }
        if (id == ABYSS_LANTERN) {   // a cage of dark membrane round a bright indigo heart
            for (int y = 2; y < 15; y++) for (int x = 4; x < 12; x++) {
                boolean frame = y == 2 || y == 3 || y == 14 || x == 4 || x == 11;
                double d = Math.hypot(x - 7.5, y - 8.5);
                t[y * 16 + x] = frame ? 0xFF2A2650 : d < 1.6 ? 0xFFF4F6FF : d < 3 ? 0xFFB0B4FF : 0xFF5A56D0;
            }
            t[1 * 16 + 7] = t[1 * 16 + 8] = 0xFF2A2650;   // the loop
            t[0 * 16 + 7] = t[0 * 16 + 8] = 0xFF2A2650;
            return t;
        }
        return null;
    }
}
