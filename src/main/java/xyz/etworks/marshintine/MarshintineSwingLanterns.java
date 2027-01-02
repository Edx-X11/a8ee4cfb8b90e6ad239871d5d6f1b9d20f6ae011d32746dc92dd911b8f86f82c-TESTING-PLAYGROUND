package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.204: hanging lanterns are entities. The mesher no longer bakes a hanging lantern into the chunk; it notes
 * where each one is, and the lanterns are drawn each frame on their own, swinging from their hook: a slow sway in the
 * wind (more in the rain), and a real swing when you brush past one. Their light stays where it is. They count among
 * the entities on the Field Notes page.
 */
public final class MarshintineSwingLanterns {
    private MarshintineSwingLanterns() {}

    /** Hanging lanterns per meshed section: key -> {x, y, z, id, meta, ...}. Written by the mesher's threads. */
    static final Map<Long, int[]> FOUND = new ConcurrentHashMap<>();
    static final ThreadLocal<int[]> BUF = ThreadLocal.withInitial(() -> new int[0]);
    static final ThreadLocal<Integer> COUNT = ThreadLocal.withInitial(() -> 0);
    /** Swing state per lantern: angle about x, about z, and their speeds. */
    static final Map<Long, float[]> SWING = new HashMap<>();
    public static volatile boolean enabled = true;

    public static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF); }
    static long sectionKey(int baseWx, int baseWz, int yBase) { return ((long) (baseWx >> 4) << 40) ^ (((long) (baseWz >> 4) & 0xFFFFF) << 20) ^ (yBase & 0xFFFFF); }

    /** The mesher, starting a section. */
    public static void begin() { COUNT.set(0); }
    /** The mesher found a hanging lantern (it draws only its light, not the model). */
    public static void found(int x, int y, int z, int id, int meta) {
        int n = COUNT.get(); int[] b = BUF.get();
        if (b.length < (n + 1) * 5) { b = Arrays.copyOf(b, Math.max(40, b.length * 2)); BUF.set(b); }
        b[n * 5] = x; b[n * 5 + 1] = y; b[n * 5 + 2] = z; b[n * 5 + 3] = id; b[n * 5 + 4] = meta;
        COUNT.set(n + 1);
    }
    /** The mesher, done with a section: its lanterns replace what it held before. */
    public static void publish(int baseWx, int baseWz, int yBase) { publish(baseWx, baseWz, yBase, 16); }
    /**
     * Maintenance 2027-01-02: {@code yCount} is the band's height. A column's band starts at the lowest section in use
     * round it, so the same lantern can be meshed under another key later (a neighbour loads, someone digs lower);
     * every older band of this column that overlaps this one is dropped, or the lantern was listed twice and a broken
     * one stayed behind.
     */
    public static void publish(int baseWx, int baseWz, int yBase, int yCount) {
        replaceBand(FOUND, BANDS, sectionKey(baseWx, baseWz, yBase), baseWx, baseWz, yBase, yCount, BUF.get(), COUNT.get());
    }
    /** Maintenance 2027-01-02: what each published key covers: {baseWx, baseWz, lowest y, highest y + 1}. */
    static final Map<Long, int[]> BANDS = new ConcurrentHashMap<>();
    /** Puts a band's finds under its key (none: forgets the key), dropping the same column's overlapping older bands. */
    static void replaceBand(Map<Long, int[]> found, Map<Long, int[]> bands, long k, int baseWx, int baseWz, int yBase, int yCount, int[] buf, int n) {
        int yHi = yBase + Math.max(1, yCount);
        for (Iterator<Map.Entry<Long, int[]>> it = bands.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Long, int[]> e = it.next(); int[] r = e.getValue();
            if (e.getKey().longValue() != k && r[0] == baseWx && r[1] == baseWz && r[2] < yHi && yBase < r[3]) { found.remove(e.getKey()); it.remove(); }
        }
        if (n == 0) { found.remove(k); bands.remove(k); }
        else { found.put(k, Arrays.copyOf(buf, n * 5)); bands.put(k, new int[]{baseWx, baseWz, yBase, yHi}); }
    }
    /** Whether the mesher should leave this lantern to us. */
    public static boolean swings(int flat, int meta) { return enabled && MarshintineLanterns.isLantern(flat) && MarshintineLanterns.hanging(meta); }

    /** How many hanging lanterns are about (for the Field Notes entity count). */
    public static int count() { int n = 0; for (int[] a : FOUND.values()) n += a.length / 5; return n; }

    static float clean;
    /** The swing: a damped pendulum pushed by the wind and by whoever brushes past. */
    public static void tick(MarshintineGameApp app, float dt) {
        if (app.chunkWorld == null) return;
        float t = (float) ((System.nanoTime() % 1_000_000_000_000L) / 1e9), wind = MarshintineRopes.wind;
        double speed = Math.hypot(app.vx, app.vz);
        Set<Long> live = new HashSet<>();
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) {
            int x = a[i], y = a[i + 1], z = a[i + 2];
            if (Math.abs(x - app.px) > 48 || Math.abs(z - app.pz) > 48) continue;
            long k = key(x, y, z); live.add(k);
            float[] s = SWING.computeIfAbsent(k, kk -> new float[4]);
            double dx = app.px - (x + 0.5), dz = app.pz - (z + 0.5), dy = (app.py + 1.0) - (y + 0.5);
            if (Math.abs(dx) < 0.8 && Math.abs(dz) < 0.8 && Math.abs(dy) < 1.4 && speed > 0.5) {   /* brushed past: pushed the way you go */
                s[1] += (float) (app.vz * 18.0 * dt); s[3] -= (float) (app.vx * 18.0 * dt);
            }
            float gust = (float) Math.sin(t * 0.7f + x * 0.13f + z * 0.29f) * 0.5f + (float) Math.sin(t * 1.9f + y) * 0.2f;
            for (int ax = 0; ax < 2; ax++) {
                int ai = ax * 2, vi = ai + 1;
                float push = gust * wind * (ax == 0 ? 2.2f : 1.4f);
                s[vi] += (-s[ai] * 9f - s[vi] * 1.4f + push) * dt;
                s[ai] += s[vi] * dt * 10f;
                s[ai] = Math.max(-35f, Math.min(35f, s[ai]));
            }
        }
        if ((clean += dt) > 5f) { clean = 0; SWING.keySet().retainAll(live); }
    }

    /** Draws every swinging lantern near the camera with the terrain atlas. */
    public static void render(MarshintineGameApp app) {
        if (FOUND.isEmpty() || app.terrainTexId == 0) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT | GL_TEXTURE_BIT);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, app.terrainTexId);
        glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        for (int[] a : FOUND.values()) for (int i = 0; i + 4 < a.length; i += 5) {
            int x = a[i], y = a[i + 1], z = a[i + 2], id = a[i + 3], meta = a[i + 4];
            if (Math.abs(x - app.px) > 64 || Math.abs(z - app.pz) > 64) continue;
            float[] s = SWING.get(key(x, y, z));
            glPushMatrix();
            glTranslated(x + 0.5, y + 1.0, z + 0.5);   /* the hook, at the top of the block */
            if (s != null) { glRotatef(s[0], 1, 0, 0); glRotatef(s[2], 0, 0, 1); }
            glTranslated(-0.5, -1.0, -0.5);
            drawParts(MarshintineLanterns.parts(id, meta));
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** Model parts ({x0 y0 z0 x1 y1 z1 tile r g b wrap}, sixteenths) as boxes; lit by their own glow. */
    static void drawParts(List<float[]> parts) {
        glBegin(GL_QUADS);
        for (float[] p : parts) {
            float x0 = p[0] / 16f, y0 = p[1] / 16f, z0 = p[2] / 16f, x1 = p[3] / 16f, y1 = p[4] / 16f, z1 = p[5] / 16f;
            int[] tl = MarshintineAtlasExt.tile((int) p[6]);
            float u0 = tl[0] / 16f, v0 = MarshintineAtlasMap.tv(tl[1]), du = 1f / 16f, dv = MarshintineAtlasMap.ROW_V;
            float ua = u0 + du * frac(x0), ub = u0 + du * Math.max(frac(x0) + 0.01f, frac1(x1)), va = v0 + dv * frac(z0), vb = v0 + dv * Math.max(frac(z0) + 0.01f, frac1(z1));
            float sa = v0 + dv * (1 - frac1(y1)), sb = v0 + dv * (1 - frac(y0));
            float r = p[7], g = p[8], b = p[9];
            glColor3f(r * 0.98f, g * 0.98f, b * 0.98f);
            glTexCoord2f(ua, va); glVertex3f(x0, y1, z0); glTexCoord2f(ua, vb); glVertex3f(x0, y1, z1); glTexCoord2f(ub, vb); glVertex3f(x1, y1, z1); glTexCoord2f(ub, va); glVertex3f(x1, y1, z0);
            glColor3f(r * 0.6f, g * 0.6f, b * 0.6f);
            glTexCoord2f(ua, va); glVertex3f(x0, y0, z0); glTexCoord2f(ub, va); glVertex3f(x1, y0, z0); glTexCoord2f(ub, vb); glVertex3f(x1, y0, z1); glTexCoord2f(ua, vb); glVertex3f(x0, y0, z1);
            glColor3f(r * 0.84f, g * 0.84f, b * 0.84f);
            glTexCoord2f(ua, sb); glVertex3f(x0, y0, z0); glTexCoord2f(ua, sa); glVertex3f(x0, y1, z0); glTexCoord2f(ub, sa); glVertex3f(x1, y1, z0); glTexCoord2f(ub, sb); glVertex3f(x1, y0, z0);
            glTexCoord2f(ua, sb); glVertex3f(x0, y0, z1); glTexCoord2f(ub, sb); glVertex3f(x1, y0, z1); glTexCoord2f(ub, sa); glVertex3f(x1, y1, z1); glTexCoord2f(ua, sa); glVertex3f(x0, y1, z1);
            glColor3f(r * 0.72f, g * 0.72f, b * 0.72f);
            float za = u0 + du * frac(z0), zb = u0 + du * Math.max(frac(z0) + 0.01f, frac1(z1));
            glTexCoord2f(za, sb); glVertex3f(x0, y0, z0); glTexCoord2f(zb, sb); glVertex3f(x0, y0, z1); glTexCoord2f(zb, sa); glVertex3f(x0, y1, z1); glTexCoord2f(za, sa); glVertex3f(x0, y1, z0);
            glTexCoord2f(za, sb); glVertex3f(x1, y0, z0); glTexCoord2f(za, sa); glVertex3f(x1, y1, z0); glTexCoord2f(zb, sa); glVertex3f(x1, y1, z1); glTexCoord2f(zb, sb); glVertex3f(x1, y0, z1);
        }
        glEnd();
    }
    static float frac(float v) { return Math.max(0f, Math.min(1f, v)); }
    static float frac1(float v) { return Math.max(0f, Math.min(1f, v)); }
}
