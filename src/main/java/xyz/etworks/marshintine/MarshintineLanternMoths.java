package xyz.etworks.marshintine;

import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.86 "The Depths Awaken", part five: the Lantern Moths and the Moth Jar.
 *
 * <ul>
 *   <li><b>Lantern Moths</b> (creature 34) are small, soft, glowing moths that flutter round the roothearts hanging
 *   under the Abyssal Spires. They are harmless: they never hunt or strike anyone. Hold a rootheart and the nearest
 *   ones drift after you, as they drift after the hearts. Up to six about at once, only near a rootheart. 4 health.</li>
 *   <li>They leave <b>glimmer dust</b>.</li>
 *   <li>The <b>Moth Jar</b>: four glimmer dust round a block of clear glass. Set down, it's a lamp as bright as a
 *   crystal lamp, with moths drifting inside the glass.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineLanternMoths {
    private MarshintineLanternMoths() {}

    public static final int MOTH = 34;
    public static final int GLIMMER_DUST = 508, MOTH_JAR = 509;
    public static final int S_MOTH_JAR = 88, T_JAR_SIDE = 160, T_JAR_TOP = 161;
    public static final int MAX_ALIVE = 6;
    public static final double FOLLOW = 16, NEAR_HEART = 32;
    static final float SPAWN_EVERY = 3f;

    /** Set by the game each frame: the player holds a rootheart. */
    static boolean heartHeld = false;
    static float spawnTimer = 0f;

    /** They follow anyone holding a rootheart within 16 blocks; otherwise they keep to their heart. */
    public static boolean hunts(double dist, double dy, boolean heart) { return heart && dist < FOLLOW && Math.abs(dy) < 10; }
    public static boolean hunts(double dist, double dy) { return hunts(dist, dy, heartHeld); }

    // ---- where they live ----------------------------------------------------------------------------------------------
    /** The rootheart nearest a point within 32 blocks, or null: {x, y, z}. */
    public static double[] nearestHeart(long seed, double x, double y, double z) {
        MarshintineAbyss.Spire s = MarshintineGloomrays.nearest(seed, x, z);
        if (s == null) return null;
        double[] best = null; double bd = NEAR_HEART;
        for (MarshintineAbyss.Root r : MarshintineAbyss.roots(seed, s)) {
            double[] h = MarshintineAbyss.heart(r);
            double d = Math.sqrt((h[0] - x) * (h[0] - x) + (h[1] - y) * (h[1] - y) + (h[2] - z) * (h[2] - z));
            if (d < bd) { bd = d; best = h; }
        }
        return best;
    }

    public static boolean allowed(int dimension, boolean roots, boolean mobSpawning) {
        return dimension == MarshintineOldKeeps.HOLLOW && roots && mobSpawning;   // harmless: peaceful too
    }

    /** Every three seconds, if fewer than six are about, one flutters out beside the nearest rootheart. */
    public static void tick(float dt, boolean ok, long seed, double px, double py, double pz, Random rng, MarshintineVoidRifts.World w) {
        spawnTimer -= dt;
        if (!ok || spawnTimer > 0f) return;
        spawnTimer = SPAWN_EVERY;
        if (w.alive(MOTH) >= MAX_ALIVE) return;
        double[] h = nearestHeart(seed, px, py, pz);
        if (h == null) return;
        double[] at = spawnPoint(h, rng);
        if (w.block((int) Math.floor(at[0]), (int) Math.floor(at[1]), (int) Math.floor(at[2])) != 0) return;
        w.spawn(MOTH, at[0], at[1], at[2]);
    }

    /** A point in the air a few blocks from the heart. */
    public static double[] spawnPoint(double[] heart, Random rng) {
        double a = rng.nextDouble() * Math.PI * 2, r = MarshintineAbyss.HEART_R + 1.5 + rng.nextDouble() * 2.5;
        return new double[]{heart[0] + Math.cos(a) * r, heart[1] - 1 + rng.nextDouble() * 3, heart[2] + Math.sin(a) * r};
    }

    // ---- how they fly -------------------------------------------------------------------------------------------------
    /**
     * Drift in small random loops round the point they came out at (targetX/targetZ, growTimer = its height), or after a
     * player holding a rootheart, staying a block and a half off. Never strike.
     */
    static void move(MarshintineGameApp.MobEntity m, InfiniteChunkWorld w, Random rng, double px, double py, double pz, boolean follow, float dt) {
        if (m.growTimer == 0f) { m.growTimer = (float) m.y; m.targetX = m.x; m.targetZ = m.z; }
        double tx, ty, tz, sp = 1.6;
        if (follow) {
            double dx = m.x - px, dz = m.z - pz, l = Math.max(0.01, Math.hypot(dx, dz));
            tx = px + dx / l * 1.5; tz = pz + dz / l * 1.5; ty = py + 1.6 + Math.sin(m.walkPhase * 0.04) * 0.4; sp = 2.6;
            m.targetX = m.x; m.targetZ = m.z; m.growTimer = (float) m.y;   // wherever it's led, it stays
        } else {   // slow, wandering loops: a smooth path from its own phase, no state to keep
            double ph = m.walkPhase * 0.03;
            tx = m.targetX + Math.sin(ph * 1.3 + m.targetZ) * 2.5; tz = m.targetZ + Math.cos(ph * 1.1 + m.targetX) * 2.5; ty = m.growTimer + Math.sin(ph * 0.9) * 1.2;
        }
        m.vx = m.vy = m.vz = 0;
        double dx = tx - m.x, dy = ty - m.y, dz = tz - m.z, l = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz));
        m.walkPhase += dt * 18f; m.walkAmount = 1f;   // quick wingbeats
        if (l < 0.3) return;
        double nx = m.x + dx / l * sp * dt, ny = m.y + dy / l * sp * dt, nz = m.z + dz / l * sp * dt;
        if (!MarshintinePassiveMobs.collides(w, nx, ny, nz)) { m.x = nx; m.y = ny; m.z = nz; }
        else if (!MarshintinePassiveMobs.collides(w, m.x, m.y + sp * dt, m.z)) m.y += sp * dt;
        float want = (float) Math.toDegrees(Math.atan2(dx, -dz));
        m.yaw = want; m.bodyYaw += MarshintineDelta.wrap(want - m.bodyYaw) * Math.min(1f, dt * 6f);
    }

    // ---- its look (mob sheet tiles 124..125) --------------------------------------------------------------------------
    static final int T_BODY = 124, T_WING = 125;

    static int texel(int t, int x, int y, double n) {
        return switch (t) {
            case T_BODY -> MarshintineHostileModels.argb(255, (int) (236 + n * 18), (int) (196 + n * 30), (int) (120 + n * 30));
            case T_WING -> {   // pale wing with a glowing eye-spot
                double d = Math.hypot(x - 8, y - 6);
                yield d < 2.2 ? MarshintineHostileModels.argb(255, 255, 236, 170) : d < 3.4 ? MarshintineHostileModels.argb(255, 210, 140, 70)
                        : MarshintineHostileModels.argb(200, (int) (200 + n * 30), (int) (190 + n * 30), (int) (170 + n * 20));
            }
            default -> 0;
        };
    }

    /** A tiny fuzzy body and two pairs of wings that beat fast; it shines with its own light. */
    static void draw(MarshintineGameApp.MobEntity m) {
        float t = m.walkPhase;
        float saved = MarshintinePassiveMobs.light;
        MarshintinePassiveMobs.light = 1f;
        glPushMatrix(); glTranslatef(0, 0.4f, 0); glScalef(0.6f, 0.6f, 0.6f);
        MarshintineHostileModels.box(-0.05f, -0.05f, -0.18f, 0.05f, 0.05f, 0.14f, T_BODY);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(false);
        for (int side = -1; side <= 1; side += 2) {
            float beat = (float) Math.sin(t) * 55f;
            glPushMatrix(); glTranslatef(side * 0.05f, 0.03f, -0.04f); glRotatef(side * beat, 0, 0, 1);
            MarshintineHostileModels.box(side > 0 ? 0f : -0.3f, 0f, -0.14f, side > 0 ? 0.3f : 0f, 0.01f, 0.06f, T_WING);
            glPopMatrix();
            glPushMatrix(); glTranslatef(side * 0.05f, 0.03f, 0.06f); glRotatef(side * beat * 0.8f, 0, 0, 1);
            MarshintineHostileModels.box(side > 0 ? 0f : -0.22f, 0f, 0f, side > 0 ? 0.22f : 0f, 0.01f, 0.14f, T_WING);
            glPopMatrix();
        }
        glDepthMask(true); glDisable(GL_BLEND);
        glPopMatrix();
        MarshintinePassiveMobs.light = saved;
    }

    // ---- the Moth Jar -------------------------------------------------------------------------------------------------
    public static int[] recipe(int[] p, int h, int w) {
        if (h != 3 || w != 3) return null;
        int G = GLIMMER_DUST, C = MarshintineGameApp.CLEAR_GLASS;
        int[] want = {0, G, 0, G, C, G, 0, G, 0};
        for (int i = 0; i < 9; i++) if (p[i] != want[i]) return null;
        return new int[]{MOTH_JAR, 1};
    }

    public static int[] jarSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean rim = x == 0 || x == 15 || y == 0 || y == 15 || y == 1;
            int c = rim ? 0xFF5A4A38 : 0xFF2A2C3C;                     // a wooden lid and base round dark glass
            if (!rim && (x == 2 || x == 13)) c = 0xFF8C96A8;            // the glass's shine
            for (int[] mo : new int[][]{{5, 5}, {10, 8}, {6, 11}}) {   // three moths glowing inside
                double d = Math.hypot(x - mo[0], y - mo[1]);
                if (!rim && d < 1.0) c = 0xFFFFF0C0; else if (!rim && d < 1.9) c = 0xFFE8A858;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] jarTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5);
            t[y * 16 + x] = d < 2 ? 0xFF3A2E24 : ((x + y) % 4 == 0 ? 0xFF6A5640 : 0xFF5A4A38);   // a wooden lid with a cork
        }
        return t;
    }

    static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_JAR_SIDE, jarSide16());
        MarshintinePumpkins.put(sheet, w, cell, T_JAR_TOP, jarTop16());
    }
    public static int[] cubeTile(int meta, int dir) { return meta == S_MOTH_JAR ? MarshintineAtlasExt.tile(dir <= 1 ? T_JAR_TOP : T_JAR_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_MOTH_JAR ? MOTH_JAR : 0; }
    public static int lightAs(int meta) { return meta == S_MOTH_JAR ? MarshintineGameApp.CRYSTAL_LAMP : 0; }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == GLIMMER_DUST) {   // a little heap of golden glimmer
            for (int y = 7; y < 14; y++) for (int x = 3; x < 13; x++) {
                if (Math.abs(x - 7.5) > (y - 6) * 0.9 + 0.5) continue;
                int g = MarshintineOldKeeps.grain(x, y, 0x61);
                t[y * 16 + x] = g > 22 ? 0xFFFFF4D0 : g > 14 ? 0xFFF2C870 : 0xFFC08A40;
            }
            t[4 * 16 + 5] = t[3 * 16 + 10] = t[5 * 16 + 11] = 0xFFFFF4D0;   // motes in the air above it
            return t;
        }
        if (id == MOTH_JAR) { MarshintineAtlasExt.cube(t, jarTop16(), jarSide16()); return t; }
        return null;
    }
}
