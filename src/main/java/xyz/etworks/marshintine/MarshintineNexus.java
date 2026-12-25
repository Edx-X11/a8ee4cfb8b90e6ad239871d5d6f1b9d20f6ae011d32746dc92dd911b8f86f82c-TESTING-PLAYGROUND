package xyz.etworks.marshintine;

import java.util.Random;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.135 "The Nexus I: The Ring in the Sky". The Nexus is the great station of the <b>Marshintine Portal Network
 * (MPN)</b>, part of the <b>Kingdom of Tineri</b>, who ran most of Marshintine. It floats in space above the world,
 * close enough that it could always be seen from the ground: a wheel of brass and glass, ringed with portals that go
 * anywhere and everywhere. It was a hub of trade and meeting, never an arena. Since the war every portal has been dead
 * until someone wakes it.
 *
 * <p>This first part puts it in the sky: a slow-turning wheel of warm lights, high in the north-east, bright at night
 * and faint by day (and larger from the Sky, which is closer). It also adds the <b>Nexus Portal Key</b>, which a
 * traveller needed to reach it through the MPN stations of the hubs, trading posts and main cities, or through a great
 * access gate in one of the dimensions. For now the stations are silent; the key hums and leans toward the ring.
 * And there are the MPN's own papers, turning up among the leavings of the empty villages: timetables, tickets, notices.
 */
public final class MarshintineNexus {
    private MarshintineNexus() {}

    public static final int KEY = 637;

    // ---- where it hangs ----
    /** Direction of the Nexus from any point on the ground: high in the north-east (azimuth 45 deg, 58 deg up). */
    public static final double AZIMUTH = Math.toRadians(45), ELEVATION = Math.toRadians(58);
    static final float DIST = 72f, RADIUS = 13f;
    static final int LAMPS = 48, PORTALS = 12;

    /** Unit vector toward the Nexus in world space (x east, y up, z south: north is -z). */
    public static double[] direction() {
        double c = Math.cos(ELEVATION);
        return new double[]{Math.sin(AZIMUTH) * c, Math.sin(ELEVATION), -Math.cos(AZIMUTH) * c};
    }

    /** How visible the wheel is: full at night, a pale ghost by day. */
    public static float alpha(float day) { return Math.max(0.22f, Math.min(1f, 1.15f - day * 1.0f)); }

    /** Set by the game each frame: 1 under the Highland sky, 1.8 from the Sky (it is nearer), 0 where it can't be seen. */
    public static volatile float visibility = 1f;

    /** Pure: the wheel's lamp positions, relative to its centre, turned by the given angle (one full turn every 20 minutes). */
    public static float[][] lamps(double turn) {
        float[][] p = new float[LAMPS][];
        for (int i = 0; i < LAMPS; i++) {
            double a = turn + i * Math.PI * 2 / LAMPS;
            p[i] = new float[]{(float) (Math.cos(a) * RADIUS), (float) (Math.sin(a) * RADIUS)};
        }
        return p;
    }

    /** Draws the wheel. Called from the celestial pass, already translated to the camera, depth writes off. */
    public static void renderSky(float day, float time) {
        float vis = visibility;
        if (vis <= 0f) return;
        float a = vis > 1f ? Math.max(0.6f, alpha(day)) : alpha(day) * Math.min(1f, vis);   // from the Sky it is near: clear even in the endless day
        double[] d = direction();
        float cx = (float) (d[0] * DIST), cy = (float) (d[1] * DIST), cz = (float) (d[2] * DIST);
        // a frame facing the camera: u across, v up the sky
        double ux = Math.cos(AZIMUTH), uz = Math.sin(AZIMUTH);
        double vx = -d[1] * Math.sin(AZIMUTH), vy = Math.cos(ELEVATION), vz = d[1] * Math.cos(AZIMUTH);
        float s = vis > 1f ? vis : 1f;
        double turn = time * (Math.PI * 2 / 1200.0);
        float[][] lp = lamps(turn);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        // the dark body of the wheel: a faint disc of brass, slightly tilted (the ring seen a little edge-on)
        float tilt = 0.55f;
        glBegin(GL_TRIANGLE_FAN);
        glColor4f(0.30f, 0.24f, 0.16f, 0.35f * a);
        glVertex3f(cx, cy, cz);
        for (int i = 0; i <= 32; i++) {
            double t = i * Math.PI * 2 / 32;
            float x = (float) Math.cos(t) * RADIUS * 1.08f * s, y = (float) Math.sin(t) * RADIUS * 1.08f * s * tilt;
            glColor4f(0.42f, 0.32f, 0.18f, 0.05f * a);
            glVertex3f(cx + (float) (ux * x + vx * y), cy + (float) (vy * y), cz + (float) (uz * x + vz * y));
        }
        glEnd();
        // spokes and the hub
        glLineWidth(1.4f);
        glBegin(GL_LINES);
        for (int i = 0; i < 6; i++) {
            double t = turn + i * Math.PI / 3;
            float x = (float) Math.cos(t) * RADIUS * s, y = (float) Math.sin(t) * RADIUS * s * tilt;
            glColor4f(0.86f, 0.66f, 0.34f, 0.45f * a); glVertex3f(cx, cy, cz);
            glColor4f(0.86f, 0.66f, 0.34f, 0.15f * a); glVertex3f(cx + (float) (ux * x + vx * y), cy + (float) (vy * y), cz + (float) (uz * x + vz * y));
        }
        glEnd();
        glPointSize(8f * s);
        glBegin(GL_POINTS);
        glColor4f(1f, 0.86f, 0.55f, 0.9f * a); glVertex3f(cx, cy, cz);
        glEnd();
        // the rim lamps: warm brass, gently breathing
        glPointSize(3.4f * s);
        glBegin(GL_POINTS);
        for (int i = 0; i < LAMPS; i++) {
            float x = lp[i][0] * s, y = lp[i][1] * s * tilt;
            float br = 0.75f + 0.25f * (float) Math.sin(time * 1.3 + i * 0.7);
            glColor4f(1f, 0.80f * br + 0.1f, 0.42f * br, a * br);
            glVertex3f(cx + (float) (ux * x + vx * y), cy + (float) (vy * y), cz + (float) (uz * x + vz * y));
        }
        glEnd();
        // the inner ring: the market halls' windows, smaller lamps turning the other way
        glPointSize(1.8f * s);
        glBegin(GL_POINTS);
        for (int i = 0; i < LAMPS / 2; i++) {
            double t = -turn * 1.5 + i * Math.PI * 4 / LAMPS;
            float x = (float) Math.cos(t) * RADIUS * 0.55f * s, y = (float) Math.sin(t) * RADIUS * 0.55f * s * tilt;
            glColor4f(1f, 0.92f, 0.70f, 0.7f * a);
            glVertex3f(cx + (float) (ux * x + vx * y), cy + (float) (vy * y), cz + (float) (uz * x + vz * y));
        }
        glEnd();
        // the dead portals: twelve dim violet sparks on the rim, one now and then flickering as if it remembered
        glPointSize(4.6f * s);
        glBegin(GL_POINTS);
        for (int k = 0; k < PORTALS; k++) {
            float[] q = lp[k * (LAMPS / PORTALS)];
            float x = q[0] * 1.12f * s, y = q[1] * 1.12f * s * tilt;
            double f = Math.sin(time * 0.37 + k * 2.1);
            float glow = f > 0.97 ? 0.9f : 0.22f;
            glColor4f(0.62f, 0.48f, 1f, a * glow);
            glVertex3f(cx + (float) (ux * x + vx * y), cy + (float) (vy * y), cz + (float) (uz * x + vz * y));
        }
        glEnd();
    }

    // ---- the key ----
    /** Right-click with the key: it hums and leans toward the ring. Returns the message to show. */
    public static String keyMessage(float yawDeg, float pitchDeg) {
        double[] d = direction();
        // the player's look vector in the game's convention (yaw 0 = looking -z, increasing clockwise; pitch + = down)
        double yr = Math.toRadians(yawDeg), pr = Math.toRadians(pitchDeg);
        double lx = Math.sin(yr) * Math.cos(pr), ly = -Math.sin(pr), lz = -Math.cos(yr) * Math.cos(pr);
        double dot = lx * d[0] + ly * d[1] + lz * d[2];
        if (dot > 0.93) return "THE KEY SINGS IN YOUR HAND. THE RING ANSWERS... BUT NO STATION IS AWAKE TO CARRY YOU";
        if (dot > 0.6) return "THE KEY HUMS LOUDER. THE RING IS CLOSE TO WHERE YOU LOOK";
        return "THE KEY HUMS AND LEANS NORTH-EAST, UP TOWARD THE RING IN THE SKY";
    }

    /** The key's 16 x 16 icon: a brass key whose bow is a little cog with a violet glass eye. */
    public static int[] icon16() {
        int[] t = new int[256];
        int brass = 0xFFD8A848, dark = 0xFF8A5A20, light = 0xFFF8E098, eye = 0xFFA078F8;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 4.5, dy = y - 4.5, r = Math.hypot(dx, dy);
            double ang = Math.atan2(dy, dx);
            boolean tooth = r < 4.6 && r > 3.2 && Math.cos(ang * 8) > 0.2;
            if (r <= 3.3 && r > 1.6) t[y * 16 + x] = (dx + dy < 0) ? light : brass;
            else if (tooth) t[y * 16 + x] = dark;
            if (r <= 1.6) t[y * 16 + x] = eye;
        }
        for (int i = 7; i <= 14; i++) { t[i * 16 + i] = brass; t[i * 16 + Math.min(15, i + 1)] = dark; }   // the shaft, on the diagonal
        t[12 * 16 + 10] = brass; t[13 * 16 + 10] = brass; t[14 * 16 + 12] = brass; t[15 * 16 + 12] = dark;   // the bit
        return t;
    }

    // ---- the MPN's papers ----
    /** The book family for a lore book in a chest: one in four of a village's books is an MPN paper. */
    public static String bookFamily(String table, int wx, int wz, int slot) {
        String f = MarshintineBooks.familyOf(table);
        if ("village".equals(f) && Math.floorMod(wx * 31 + wz * 17 + slot * 7, 4) == 0) return "mpn";
        return f;
    }

    /** Does a random draw put a key in this place? (A safety net for tests; the loot tables carry the real chances.) */
    static boolean rare(Random r, double chance) { return r.nextDouble() < chance; }
}
