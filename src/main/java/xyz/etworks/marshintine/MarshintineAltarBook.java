package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.147: the book that floats over every rune altar. It bobs; within eight blocks it turns to follow you
 * (smoothly, never snapping), further off it drifts slowly round on its own; it opens only when you are close, within
 * three blocks, and shuts again as you step back, its pages turning slowly; the right-hand page is written in the enchanting
 * script ({@link MarshintineRunes}). Drawn each frame for the altars the particle scan found near the player.
 */
public final class MarshintineAltarBook {
    private MarshintineAltarBook() {}

    /** How far open each altar's book is (0 shut .. 1 open), by position. */
    static final Map<Long, float[]> OPEN = new HashMap<>();
    static long lastNanos;

    static long key(int x, int y, int z) { return ((long) x & 0x1FFFFFF) | (((long) z & 0x1FFFFFF) << 25) | (((long) (y - InfiniteChunkWorld.MIN_Y) & 0x3FFF) << 50); }   /* v0.1.175: 14 bits of Y */

    /** Where the book of an altar floats, and how it faces (yaw in degrees, towards (px, pz)). Pure, for tests. */
    public static double[] pose(int x, int y, int z, double px, double pz, double t) {
        double cx = x + 0.5, cz = z + 0.5, cy = y + 1.12 + 0.07 * Math.sin(t * 1.9 + (x * 7 + z * 13) * 0.1);
        double yaw = Math.toDegrees(Math.atan2(px - cx, pz - cz));
        return new double[]{cx, cy, cz, yaw};
    }
    /** How near the book follows you, and how near it opens. */
    public static final double FOLLOW = 8.0, OPEN_AT = 3.0;
    /** Turns a book's yaw towards a wanted yaw at up to 200 degrees a second (the short way round). */
    public static float turn(float yaw, double want, float dt) {
        double diff = ((want - yaw) % 360 + 540) % 360 - 180;
        double step = Math.max(-200 * dt, Math.min(200 * dt, diff));
        return (float) (((yaw + step) % 360 + 360) % 360);
    }
    /** Eases a book towards open (near) or shut (far), at about one open-or-shut a second. */
    public static float ease(float open, boolean near, float dt) { return Math.max(0f, Math.min(1f, open + (near ? dt : -dt) * 1.3f)); }

    public static void render(MarshintineGameApp app) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        double t = now / 1e9;
        List<int[]> altars = new ArrayList<>();
        for (int[] s : app.particleSources) if (s[0] == 2) altars.add(s);
        if (altars.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_DEPTH_BUFFER_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE); glEnable(GL_DEPTH_TEST); glDepthMask(true); glDisable(GL_BLEND);
        for (int[] s : altars) {
            double d = Math.hypot(s[1] + 0.5 - app.px, s[3] + 0.5 - app.pz);
            if (d > 24) continue;
            final double t0 = t; final int sx = s[1], sz = s[3];
            float[] o = OPEN.computeIfAbsent(key(s[1], s[2], s[3]), k -> new float[]{0f, (float) ((sx * 37 + sz * 61 + t0 * 7) % 360)});   // {open, yaw}
            boolean level = Math.abs(s[2] + 1 - app.py) < 4;
            o[0] = ease(o[0], d < OPEN_AT && level, dt);
            double[] p = pose(s[1], s[2], s[3], app.px, app.pz, t);
            o[1] = d < FOLLOW && level ? turn(o[1], p[3], dt) : (o[1] + dt * 12f) % 360;   // follows you near, drifts round far off
            p[3] = o[1];
            drawBook(p, o[0], t, s[1] * 31 + s[3]);
        }
        glPopAttrib();
    }

    static void drawBook(double[] p, float open, double t, int seed) {
        glPushMatrix();
        glTranslated(p[0], p[1], p[2]);
        glRotated(p[3], 0, 1, 0);
        glRotated(-18 - 40 * open, 1, 0, 0);           // tips back to show its pages as it opens
        float h = 0.34f, w = 0.26f, th = 0.025f;
        double half = Math.toRadians(6 + 74 * open);    // half the angle between the covers
        // the covers: a dark violet binding with a gold edge
        for (int side = -1; side <= 1; side += 2) {
            double a = half * side;
            float ex = (float) (Math.sin(a) * w), ez = (float) (-Math.cos(a) * w);
            glColor3f(0.30f, 0.15f, 0.40f);
            quad(0, -h / 2, 0, 0, h / 2, 0, ex, h / 2, ez, ex, -h / 2, ez);
            glColor3f(0.86f, 0.68f, 0.26f);              // the gold fore-edge
            float gx = (float) (Math.sin(a) * (w + 0.012f)), gz = (float) (-Math.cos(a) * (w + 0.012f));
            quad(ex, -h / 2, ez, ex, h / 2, ez, gx, h / 2, gz, gx, -h / 2, gz);
        }
        glColor3f(0.22f, 0.10f, 0.30f);                  // the spine
        quad(-th, -h / 2, 0.01f, th, -h / 2, 0.01f, th, h / 2, 0.01f, -th, h / 2, 0.01f);
        // the pages: a fan between the covers, cream, one turning
        double inner = half * 0.92;
        int pages = 6;
        for (int i = 0; i < pages; i++) {
            double a = -inner + 2 * inner * i / (pages - 1);
            drawPage(a, h * 0.92f, w * 0.94f, 0.95f - i * 0.015f);
        }
        if (open > 0.6f) {   // a page turning, slowly
            double f = (t * 0.35 + seed * 0.13) % 1.0;
            drawPage(-inner + 2 * inner * f, h * 0.9f, w * 0.92f, 1.0f);
        }
        if (open > 0.3f) {   // writing on the right-hand page, in the enchanting script
            double a = inner * 0.75;
            float px = (float) Math.sin(a), pz = (float) -Math.cos(a);
            glColor3f(0.35f, 0.18f, 0.46f);
            String text = MarshintineRunes.phrase(seed);
            List<int[]> pix = MarshintineRunes.pixels(text);
            int width = Math.max(1, MarshintineRunes.width(text));
            float cell = Math.min(0.012f, (w * 0.8f) / Math.min(width, 36));
            for (int[] q : pix) {
                if (q[0] >= 36) continue;   // one line's worth
                for (int line = 0; line < 2; line++) {
                    float u = 0.03f + q[0] * cell, v = h * 0.30f - line * 0.10f - q[1] * cell;
                    float x0 = px * u, z0 = pz * u, x1 = px * (u + cell), z1 = pz * (u + cell);
                    quad(x0 + 0.004f, v, z0 + 0.004f, x1 + 0.004f, v, z1 + 0.004f, x1 + 0.004f, v - cell, z1 + 0.004f, x0 + 0.004f, v - cell, z0 + 0.004f);
                }
            }
        }
        glPopMatrix();
    }
    static void drawPage(double a, float h, float w, float shade) {
        float ex = (float) (Math.sin(a) * w), ez = (float) (-Math.cos(a) * w);
        glColor3f(0.95f * shade, 0.90f * shade, 0.78f * shade);
        quad(0, -h / 2, 0, 0, h / 2, 0, ex, h / 2, ez, ex, -h / 2, ez);
    }
    static void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        glBegin(GL_QUADS); glVertex3f(ax, ay, az); glVertex3f(bx, by, bz); glVertex3f(cx, cy, cz); glVertex3f(dx, dy, dz); glEnd();
    }

}
