package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.189 "Cozy II": the wee lives around you. Not mobs, nothing to hit or catch, just the land being alive.
 *
 * <ul>
 *   <li><b>Glimmers</b> (fireflies): from dusk through the night, from spring to autumn and never in rain, they rise out
 *       of grass, heather, reeds and flowers and drift a little above the ground, each blinking warm gold in its own
 *       slow rhythm with a soft glow round it. More near water.</li>
 *   <li><b>Flutterbies</b> (butterflies): on dry days they flit about flowers, heather and berry bushes in jerky arcs,
 *       now and then settling on a flower with their wings slowly opening and closing. Five kinds of colouring.</li>
 *   <li><b>Lamp moths</b>: at night pale moths find torches, lanterns, candles and fires and circle them.</li>
 * </ul>
 * They only live in the Highlands (the overworld), within about 28 blocks of you, and fade in and out softly. Options,
 * Effects, Little Lives switches them off.
 */
public final class MarshintineCritters {
    private MarshintineCritters() {}

    public enum Kind { GLIMMER, FLUTTERBY, MOTH }
    public static final int MAX_GLIMMERS = 64, MAX_FLUTTERBIES = 14, MAX_MOTHS = 12;
    public static final double RANGE = 28;
    /** Blossom leaves drop this many times more petals than ordinary leaves drop leaves. */
    public static final float PETAL_BOOST = 3f;
    /** Wing colours of the five flutterbies: {upper, edge}. */
    public static final int[][] WINGS = {{0xE8722A, 0x3A2418}, {0xF4F2EA, 0x8A8A80}, {0x5A8AE8, 0x283A68}, {0xF2D24A, 0x5A4A18}, {0xB06AC8, 0x4A2A5A}};

    public static final class Critter {
        public Kind kind; public double x, y, z, vx, vy, vz, hx, hy, hz; public float phase, rate, fade, life, rest; public int look;
        Critter(Kind k) { kind = k; }
        /** How bright a glimmer is now (0..1): a slow soft blink. */
        public float glow() { double c = (phase * rate) % 1.0; float on = c < 0.55 ? (float) Math.sin(c / 0.55 * Math.PI) : 0f; return Math.max(0.06f, on) * fade; }
    }
    public static final List<Critter> LIVE = new ArrayList<>();
    static final Random RNG = new Random(1891);
    static float spawnTimer;

    /** What the world looks like to the critters (read in the tick, never while drawing). */
    public interface Env {
        int block(int x, int y, int z);
        boolean solid(int x, int y, int z);
    }

    static final int GRASS = 1, WATER = 6, FLOWER = 9, LEAVES = 5, REEDS = 99, HEATHER = 100, BERRY_BUSH = 101, BLOSSOM = 97;
    /** Plants glimmers rise out of. */
    public static boolean glimmerGround(int b) { return b == GRASS || b == FLOWER || b == REEDS || b == HEATHER || b == BERRY_BUSH; }
    /** Plants flutterbies visit. */
    public static boolean flower(int b) { return b == FLOWER || b == HEATHER || b == BERRY_BUSH || b == BLOSSOM; }

    /** How many glimmers want to be out: none by day, in winter or rain; more on summer nights. */
    public static int glimmersWanted(float daylight, boolean rain, MarshintineStratosphere.Season s) {
        if (rain || s == MarshintineStratosphere.Season.WINTER || daylight > 0.05f) return 0;
        float dusk = Math.min(1f, (0.05f - daylight) / 0.35f);
        float season = s == MarshintineStratosphere.Season.SUMMER ? 1f : s == MarshintineStratosphere.Season.SPRING ? 0.7f : 0.5f;
        return Math.round(MAX_GLIMMERS * dusk * season);
    }
    public static int flutterbiesWanted(float daylight, boolean rain, MarshintineStratosphere.Season s) {
        if (rain || s == MarshintineStratosphere.Season.WINTER || daylight < 0.25f) return 0;
        return s == MarshintineStratosphere.Season.AUTUMN ? MAX_FLUTTERBIES / 2 : MAX_FLUTTERBIES;
    }
    public static int mothsWanted(float daylight, boolean rain) { return rain || daylight > 0.0f ? 0 : MAX_MOTHS; }

    public static int count(Kind k) { int n = 0; for (Critter c : LIVE) if (c.kind == k) n++; return n; }
    public static void clear() { LIVE.clear(); }

    /**
     * Moves every critter on and lets new ones out. lights are {x, y, z} of nearby flames (for the moths). Pass
     * overworld false (or enabled false) and they all fade away.
     */
    public static void tick(float dt, Env env, double px, double py, double pz, float daylight, boolean rain, MarshintineStratosphere.Season season,
                            boolean overworld, boolean enabled, List<double[]> lights) {
        if (!(dt > 0) || dt > 1) return;
        boolean on = overworld && enabled;
        int wantG = on ? glimmersWanted(daylight, rain, season) : 0, wantF = on ? flutterbiesWanted(daylight, rain, season) : 0, wantM = on && lights != null && !lights.isEmpty() ? mothsWanted(daylight, rain) : 0;
        int nG = 0, nF = 0, nM = 0;
        for (Iterator<Critter> it = LIVE.iterator(); it.hasNext(); ) {
            Critter c = it.next();
            int n = c.kind == Kind.GLIMMER ? ++nG : c.kind == Kind.FLUTTERBY ? ++nF : ++nM;
            int want = c.kind == Kind.GLIMMER ? wantG : c.kind == Kind.FLUTTERBY ? wantF : wantM;
            double dx = c.x - px, dz = c.z - pz;
            boolean leaving = n > want || dx * dx + dz * dz > RANGE * RANGE || Math.abs(c.y - py) > 24 || (c.life -= dt) < 0;
            c.fade = Math.max(0f, Math.min(1f, c.fade + (leaving ? -dt * 0.7f : dt * 0.5f)));
            if (leaving && c.fade <= 0f) { it.remove(); continue; }
            c.phase += dt;
            move(c, dt, env, lights);
        }
        spawnTimer -= dt;
        if (spawnTimer > 0) return;
        spawnTimer = 0.12f;
        for (int tries = 0; tries < 3; tries++) {
            Kind k = nG < wantG ? Kind.GLIMMER : nF < wantF ? Kind.FLUTTERBY : nM < wantM ? Kind.MOTH : null;
            if (k == null) return;
            Critter c = spawn(k, env, px, py, pz, lights);
            if (c != null) { LIVE.add(c); if (k == Kind.GLIMMER) nG++; else if (k == Kind.FLUTTERBY) nF++; else nM++; }
        }
    }

    static Critter spawn(Kind k, Env env, double px, double py, double pz, List<double[]> lights) {
        if (k == Kind.MOTH) {
            double[] l = lights.get(RNG.nextInt(lights.size()));
            Critter c = new Critter(k); c.hx = l[0]; c.hy = l[1]; c.hz = l[2];
            double a = RNG.nextDouble() * Math.PI * 2; c.x = l[0] + Math.cos(a) * 1.5; c.y = l[1] + 0.2; c.z = l[2] + Math.sin(a) * 1.5;
            c.rate = 2.2f + RNG.nextFloat(); c.life = 40 + RNG.nextFloat() * 60; c.phase = RNG.nextFloat() * 10; return c;
        }
        double a = RNG.nextDouble() * Math.PI * 2, r = 3 + Math.pow(RNG.nextDouble(), 1.3) * (RANGE - 6);   // more near you than far off
        int x = (int) Math.floor(px + Math.cos(a) * r), z = (int) Math.floor(pz + Math.sin(a) * r);
        for (int y = (int) Math.floor(py) + 8; y >= (int) Math.floor(py) - 10; y--) {
            int b = env.block(x, y, z);
            if (b == 0) continue;
            boolean ok = k == Kind.GLIMMER ? glimmerGround(b) || (b == WATER && RNG.nextInt(2) == 0) : flower(b) || (b == GRASS && RNG.nextInt(6) == 0);
            if (!ok || env.solid(x, y + 1, z) || env.solid(x, y + 2, z)) return null;
            Critter c = new Critter(k);
            c.x = x + RNG.nextDouble(); c.z = z + RNG.nextDouble(); c.y = y + 1 + (k == Kind.GLIMMER ? 0.3 + RNG.nextDouble() * 1.2 : 0.4 + RNG.nextDouble());
            c.hx = c.x; c.hy = y + 1; c.hz = c.z;
            c.phase = RNG.nextFloat() * 20; c.rate = k == Kind.GLIMMER ? 0.28f + RNG.nextFloat() * 0.22f : 9f + RNG.nextFloat() * 4f;
            c.life = 60 + RNG.nextFloat() * 120; c.look = RNG.nextInt(WINGS.length);
            return c;
        }
        return null;
    }

    static void move(Critter c, float dt, Env env, List<double[]> lights) {
        double ax, ay, az;
        switch (c.kind) {
            case GLIMMER -> {   // lazy drift, staying a little over the plants it came from
                ax = Math.sin(c.phase * 0.7 + c.rate * 40) * 0.35; az = Math.cos(c.phase * 0.53 + c.rate * 70) * 0.35;
                ay = (c.hy + 0.8 + Math.sin(c.phase * 0.4) * 0.5 - c.y) * 0.6;
                ax += (c.hx - c.x) * 0.04; az += (c.hz - c.z) * 0.04;
                c.vx = (c.vx + ax * dt) * Math.pow(0.5, dt); c.vy = (c.vy + ay * dt) * Math.pow(0.4, dt); c.vz = (c.vz + az * dt) * Math.pow(0.5, dt);
            }
            case FLUTTERBY -> {
                if (c.rest > 0) { c.rest -= dt; c.vx = c.vy = c.vz = 0; return; }
                if (RNG.nextFloat() < dt * 1.6f) { double a = RNG.nextDouble() * Math.PI * 2; c.vx = Math.cos(a) * 1.4; c.vz = Math.sin(a) * 1.4; c.vy = 0.6 + RNG.nextDouble() * 0.6; }   // a jink
                c.vy -= dt * 1.4; c.vy = Math.max(-0.8, c.vy);
                if (c.y < c.hy - 0.2) c.vy = Math.abs(c.vy) + 0.4;
                c.vx += (c.hx - c.x) * dt * 0.15; c.vz += (c.hz - c.z) * dt * 0.15;
                int b = env.block((int) Math.floor(c.x), (int) Math.floor(c.y - 0.7), (int) Math.floor(c.z));
                if (flower(b) && RNG.nextFloat() < dt * 0.8f) { c.rest = 2 + RNG.nextFloat() * 4; c.y = Math.floor(c.y - 0.7) + 0.62; return; }   // settles on a flower
            }
            default -> {   // circles its light, a little drunk
                double a = c.phase * c.rate, rr = 0.55 + Math.sin(c.phase * 1.7) * 0.2;
                double tx = c.hx + Math.cos(a) * rr, ty = c.hy + 0.15 + Math.sin(c.phase * 2.3) * 0.25, tz = c.hz + Math.sin(a) * rr;
                c.vx = (tx - c.x) * 3; c.vy = (ty - c.y) * 3; c.vz = (tz - c.z) * 3;
                if (lights != null) { boolean still = false; for (double[] l : lights) if (Math.abs(l[0] - c.hx) < 0.01 && Math.abs(l[1] - c.hy) < 0.01 && Math.abs(l[2] - c.hz) < 0.01) still = true; if (!still) c.life = Math.min(c.life, 0); }
            }
        }
        double nx = c.x + c.vx * dt, ny = c.y + c.vy * dt, nz = c.z + c.vz * dt;
        if (env.solid((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))) { c.vx = -c.vx * 0.5; c.vz = -c.vz * 0.5; c.vy = Math.abs(c.vy) * 0.5 + 0.2; return; }
        c.x = nx; c.y = ny; c.z = nz;
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------
    /** Draws them all. World matrices must be set; reads only the critter list. */
    public static void render(double camX, double camY, double camZ) {
        if (LIVE.isEmpty()) return;
        java.nio.FloatBuffer m = org.lwjgl.BufferUtils.createFloatBuffer(16);
        glGetFloatv(GL_MODELVIEW_MATRIX, m);
        float rx = m.get(0), ry = m.get(4), rz = m.get(8), ux = m.get(1), uy = m.get(5), uz = m.get(9);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING); glDisable(GL_FOG); glDisable(GL_ALPHA_TEST); glEnable(GL_DEPTH_TEST); glEnable(GL_BLEND);
        // glimmers: a glow and a bright core, added on
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, MarshintineCozy.haloTexture()); glBlendFunc(GL_SRC_ALPHA, GL_ONE); glDepthMask(false);
        glBegin(GL_QUADS);
        for (Critter c : LIVE) {
            if (c.kind != Kind.GLIMMER) continue;
            float g = c.glow();
            if (g < 0.02f) continue;
            glColor4f(1f, 0.8f, 0.32f, 0.7f * g); quad(c.x, c.y, c.z, 0.65f, rx, ry, rz, ux, uy, uz);
            glColor4f(1f, 0.97f, 0.72f, g); quad(c.x, c.y, c.z, 0.1f, rx, ry, rz, ux, uy, uz); quad(c.x, c.y, c.z, 0.1f, rx, ry, rz, ux, uy, uz);
        }
        glEnd();
        // flutterbies and moths: two little wings each, flapping
        glDisable(GL_TEXTURE_2D); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA); glDepthMask(true);
        glBegin(GL_TRIANGLES);
        for (Critter c : LIVE) {
            if (c.kind == Kind.GLIMMER) continue;
            boolean moth = c.kind == Kind.MOTH;
            double heading = Math.atan2(c.vz, c.vx);
            if (c.rest > 0 || (Math.abs(c.vx) + Math.abs(c.vz)) < 1e-3) heading = c.look * 1.3;
            float flap = c.rest > 0 ? (float) (0.3 + 0.7 * (0.5 + 0.5 * Math.sin(c.phase * 2.2))) : (float) (0.5 + 0.5 * Math.sin(c.phase * c.rate * 2.2));
            int[] w = moth ? new int[]{0xD8CCB4, 0x8A7A62} : WINGS[c.look];
            float s = moth ? 0.12f : 0.2f;
            wings(c.x, c.y, c.z, heading, flap, s, w[0], w[1], c.fade);
        }
        glEnd();
        glDepthMask(true);
        glPopAttrib();
    }
    static void quad(double x, double y, double z, float s, float rx, float ry, float rz, float ux, float uy, float uz) {
        glTexCoord2f(0, 0); glVertex3d(x - (rx + ux) * s, y - (ry + uy) * s, z - (rz + uz) * s);
        glTexCoord2f(1, 0); glVertex3d(x + (rx - ux) * s, y + (ry - uy) * s, z + (rz - uz) * s);
        glTexCoord2f(1, 1); glVertex3d(x + (rx + ux) * s, y + (ry + uy) * s, z + (rz + uz) * s);
        glTexCoord2f(0, 1); glVertex3d(x - (rx - ux) * s, y - (ry - uy) * s, z - (rz - uz) * s);
    }
    /** Two wings hinged on the body's line: flap 0 flat open, 1 folded up. */
    static void wings(double x, double y, double z, double heading, float flap, float s, int col, int edge, float a) {
        double fx = Math.cos(heading), fz = Math.sin(heading), sx = -fz, sz = fx;
        double up = Math.sin(flap * 1.35) * s, out = Math.cos(flap * 1.35) * s;
        float r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f, er = (edge >> 16 & 255) / 255f, eg = (edge >> 8 & 255) / 255f, eb = (edge & 255) / 255f;
        for (int side = -1; side <= 1; side += 2) {
            double wx = x + sx * out * side, wy = y + up, wz = z + sz * out * side;
            glColor4f(r, g, b, a); glVertex3d(x + fx * s * 0.7, y, z + fz * s * 0.7); glVertex3d(x - fx * s * 0.2, y, z - fz * s * 0.2);
            glColor4f(er, eg, eb, a); glVertex3d(wx + fx * s * 0.45, wy, wz + fz * s * 0.45);
            glColor4f(r * 0.9f, g * 0.9f, b * 0.9f, a); glVertex3d(x - fx * s * 0.2, y, z - fz * s * 0.2); glVertex3d(x - fx * s * 0.6, y, z - fz * s * 0.6);
            glColor4f(er, eg, eb, a); glVertex3d(wx - fx * s * 0.55, wy * 0.85 + y * 0.15, wz - fz * s * 0.55);
        }
        glColor4f(0.12f, 0.1f, 0.08f, a);   // the body
        glVertex3d(x + fx * s * 0.6, y + 0.01, z + fz * s * 0.6); glVertex3d(x - fx * s * 0.6, y + 0.01, z - fz * s * 0.6); glVertex3d(x, y + 0.03, z);
    }
}
