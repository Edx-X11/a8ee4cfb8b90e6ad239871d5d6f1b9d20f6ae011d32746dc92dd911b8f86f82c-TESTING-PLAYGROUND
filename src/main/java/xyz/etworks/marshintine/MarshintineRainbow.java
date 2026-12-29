package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.190 "Cozy III": a rainbow after the rain. When a shower ends while the sun is up, a soft rainbow stands
 * opposite the sun for a minute or two, then fades. It is drawn where a real one is: a band 40..42.5 degrees round the
 * point straight away from the sun, violet inside and red outside, only above the horizon, and behind hills and trees.
 */
public final class MarshintineRainbow {
    private MarshintineRainbow() {}

    public static final float SECONDS = 110f, INNER = 40.2f, OUTER = 42.6f;
    static float left;
    static boolean wasRaining;
    /** For showcase shots: keep a full rainbow up. */
    public static boolean hold;

    /** Ticks it: a rainbow begins when rain turns to clear while the sun is up (in the Highlands). */
    public static void tick(float dt, boolean raining, float sunY, boolean overworld) {
        if (wasRaining && !raining && sunY > 0.05f && overworld) left = SECONDS;
        wasRaining = raining;
        if (raining || !overworld) left = 0;
        left = Math.max(0f, left - dt);
        if (hold) left = SECONDS / 2;
    }
    /** How strong it is now (0..1): fades in over 12 s and out over the last 30 s. */
    public static float strength() { if (left <= 0) return 0f; float age = SECONDS - left; return Math.min(1f, age / 12f) * Math.min(1f, left / 30f); }
    public static void start() { left = SECONDS; }
    public static void clear() { left = 0; wasRaining = false; }

    /** The colour across the band (0 inside .. 1 outside): violet, blue, green, yellow, orange, red. */
    public static float[] colour(float t) {
        float[][] c = {{0.55f, 0.3f, 0.85f}, {0.3f, 0.45f, 1f}, {0.3f, 0.9f, 0.4f}, {1f, 0.95f, 0.35f}, {1f, 0.6f, 0.2f}, {0.95f, 0.25f, 0.2f}};
        float x = Math.max(0, Math.min(0.9999f, t)) * (c.length - 1); int i = (int) x; float f = x - i;
        return new float[]{c[i][0] + (c[i + 1][0] - c[i][0]) * f, c[i][1] + (c[i + 1][1] - c[i][1]) * f, c[i][2] + (c[i + 1][2] - c[i][2]) * f};
    }
    /** A direction on the bow: a degrees from the antisolar point, round it by theta. sun must be unit length. */
    public static double[] dir(double sx, double sy, double sz, double a, double theta) {
        double ax = -sx, ay = -sy, az = -sz;
        double ux = -az, uy = 0, uz = ax; double ul = Math.hypot(ux, uz); if (ul < 1e-6) { ux = 1; uz = 0; ul = 1; } ux /= ul; uz /= ul;
        double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;   // v = A x u
        double ca = Math.cos(Math.toRadians(a)), sa = Math.sin(Math.toRadians(a)), ct = Math.cos(theta), st = Math.sin(theta);
        return new double[]{ca * ax + sa * (ct * ux + st * vx), ca * ay + sa * (ct * uy + st * vy), ca * az + sa * (ct * uz + st * vz)};
    }

    /** Draws it round the camera (world matrices set), far off so the land stands in front. */
    public static void render(double cx, double cy, double cz, float sx, float sy, float sz) {
        float k = strength();
        if (k <= 0.01f || sy < 0.02f) return;
        double l = Math.sqrt(sx * sx + sy * sy + sz * sz); if (l < 1e-6) return;
        double nx = sx / l, ny = sy / l, nz = sz / l, R = 280;
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glDisable(GL_LIGHTING); glDisable(GL_FOG); glDisable(GL_ALPHA_TEST);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE); glEnable(GL_DEPTH_TEST); glDepthMask(false);
        int bands = 6, segs = 96;
        for (int b = 0; b < bands; b++) {
            float t0 = b / (float) bands, t1 = (b + 1) / (float) bands;
            float[] c0 = colour(t0), c1 = colour(t1);
            float e0 = (float) Math.sin(Math.PI * t0), e1 = (float) Math.sin(Math.PI * t1);   // soft at both edges
            glBegin(GL_TRIANGLE_STRIP);
            for (int s = 0; s <= segs; s++) {
                double th = s * Math.PI * 2 / segs;
                double[] d0 = dir(nx, ny, nz, INNER + (OUTER - INNER) * t0, th), d1 = dir(nx, ny, nz, INNER + (OUTER - INNER) * t1, th);
                float h0 = (float) Math.max(0, Math.min(1, d0[1] * 12)), h1 = (float) Math.max(0, Math.min(1, d1[1] * 12));   // fades at the horizon
                glColor4f(c0[0], c0[1], c0[2], 0.22f * k * e0 * h0); glVertex3d(cx + d0[0] * R, cy + d0[1] * R, cz + d0[2] * R);
                glColor4f(c1[0], c1[1], c1[2], 0.22f * k * e1 * h1); glVertex3d(cx + d1[0] * R, cy + d1[1] * R, cz + d1[2] * R);
            }
            glEnd();
        }
        glDepthMask(true);
        glPopAttrib();
    }
}
