package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

/**
 * Floating spell books over Rose Enchanting Tables / Runestone Altars (visual polish).
 *
 * <p>Every enchanting table (block 38) near the player gets an open book hovering {@link #HOVER} blocks above its top.
 * The book bobs gently, turns to face the nearest player within {@link #FACE_RANGE} blocks, and opens its covers (and
 * slowly turns a page) as a player comes close. Tables are found by a light scan of loaded cells every two seconds,
 * never by generating chunks. All geometry is drawn from plain coloured boxes: original art.</p>
 */
public final class MarshintineAltarBooks {
    public static final int TABLE = 38;
    public static final float HOVER = 0.65f, FACE_RANGE = 8f, OPEN_RANGE = 4f;
    static final int SCAN_R = 24, SCAN_Y = 10;

    /** Per-book animation state: {yaw degrees, open 0..1, page phase}. */
    final Map<Long, float[]> state = new HashMap<>();
    final List<int[]> tables = new ArrayList<>();
    float scanTimer;

    static long key(int x, int y, int z) { return ((long) x & 0x1FFFFFFL) << 39 | ((long) z & 0x1FFFFFFL) << 14 | ((y - InfiniteChunkWorld.MIN_Y) & 0x3FFFL); }   /* v0.1.175: 14 bits of Y */

    /** Yaw (degrees, about +Y) that turns a book's +Z face toward (dx, dz). */
    public static float faceYaw(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(dx, dz)); }

    /** Height of the book's centre above the table's block position at time t (seconds). */
    public static float bookY(int tableY, double t, long seed) {
        return tableY + 1f + HOVER + (float) Math.sin(t * 2.1 + (seed & 63) * 0.37) * 0.06f;
    }

    /** How open the covers should be for a viewer at this distance: wide open close by, nearly shut beyond 8 blocks. */
    public static float openTarget(double dist) {
        if (dist <= OPEN_RANGE) return 1f;
        if (dist >= FACE_RANGE) return 0.08f;
        return (float) (1.0 - (dist - OPEN_RANGE) / (FACE_RANGE - OPEN_RANGE) * 0.92);
    }

    /** Turns {@code from} toward {@code to} (degrees) by at most {@code step}, the short way round. */
    public static float approachAngle(float from, float to, float step) {
        float d = ((to - from) % 360f + 540f) % 360f - 180f;
        if (Math.abs(d) <= step) return to;
        return from + Math.signum(d) * step;
    }

    void tick(MarshintineGameApp app, float dt) {
        scanTimer -= dt;
        if (scanTimer <= 0f && app.chunkWorld != null) {
            scanTimer = 2f;
            tables.clear();
            int cx = (int) Math.floor(app.px), cy = (int) Math.floor(app.py), cz = (int) Math.floor(app.pz);
            for (int x = cx - SCAN_R; x <= cx + SCAN_R; x++) for (int z = cz - SCAN_R; z <= cz + SCAN_R; z++)
                for (int y = Math.max(InfiniteChunkWorld.MIN_Y, cy - SCAN_Y); y <= Math.min(InfiniteChunkWorld.MAX_Y - 2, cy + SCAN_Y); y++)
                    if ((app.chunkWorld.getBlockIfLoaded(x, y, z) & 0xFF) == TABLE && tables.size() < 64) tables.add(new int[]{x, y, z});
            state.keySet().removeIf(k -> tables.stream().noneMatch(t -> key(t[0], t[1], t[2]) == k));
        }
        List<double[]> viewers = new ArrayList<>();
        viewers.add(new double[]{app.px, app.py + 1.5, app.pz});
        try {
            if (app.social != null && app.social.coop != null)
                for (MarshintineCoop.Remote r : app.social.coop.players.values()) viewers.add(new double[]{r.x, r.y + 1.5, r.z});
            if (app.net != null) for (LanMultiplayer.PeerState p : app.net.peers.values()) viewers.add(new double[]{p.x, p.y + 1.5, p.z});
        } catch (Exception ignored) { }
        for (int[] t : tables) {
            float[] s = state.computeIfAbsent(key(t[0], t[1], t[2]), k -> new float[]{0f, 0f, 0f});
            double bx = t[0] + 0.5, by = t[1] + 1 + HOVER, bz = t[2] + 0.5, best = Double.MAX_VALUE; double[] near = null;
            for (double[] v : viewers) {
                double d = Math.sqrt((v[0] - bx) * (v[0] - bx) + (v[1] - by) * (v[1] - by) + (v[2] - bz) * (v[2] - bz));
                if (d < best) { best = d; near = v; }
            }
            if (near != null && best <= FACE_RANGE) s[0] = approachAngle(s[0], faceYaw(near[0] - bx, near[2] - bz), dt * 240f);
            else s[0] += dt * 12f;   // idle: a slow drift round
            float target = openTarget(best);
            s[1] += (target - s[1]) * Math.min(1f, dt * 3.5f);
            if (s[1] > 0.7f) s[2] += dt * 0.45f; else s[2] = 0f;
        }
    }

    void render(double time, float day) {
        if (tables.isEmpty()) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D); glDisable(GL_CULL_FACE);
        float lit = Math.max(0.55f, day);
        for (int[] t : tables) {
            float[] s = state.get(key(t[0], t[1], t[2]));
            if (s == null) continue;
            glPushMatrix();
            glTranslated(t[0] + 0.5, bookY(t[1], time, key(t[0], t[1], t[2])), t[2] + 0.5);
            glRotatef(s[0], 0, 1, 0);
            glRotatef(-12f, 1, 0, 0);   // tipped slightly back, like a lectern
            drawBook(s[1], s[2], lit);
            glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** The book in its own frame: spine on the Y axis away from the viewer, covers opening toward +Z. */
    static void drawBook(float open, float page, float lit) {
        float half = 8f + 74f * open;   // degrees each cover swings out from the closed position
        float h = 0.19f, len = 0.30f;
        for (int side = -1; side <= 1; side += 2) {
            glPushMatrix();
            glRotatef(side * half, 0, 1, 0);
            glColor3f(0.42f * lit, 0.12f * lit, 0.20f * lit);   // heather-red leather cover
            box(-0.012f, -h, 0f, 0.012f, h, len);
            glColor3f(0.86f * lit, 0.66f * lit, 0.30f * lit);   // gilt corner studs
            box(-0.016f, h - 0.03f, len - 0.03f, 0.016f, h, len);
            box(-0.016f, -h, len - 0.03f, 0.016f, -h + 0.03f, len);
            glColor3f(0.96f * lit, 0.93f * lit, 0.84f * lit);   // the page block, thinner as the book opens
            float th = 0.035f * (1f - 0.4f * open);
            float px0 = side < 0 ? 0.012f : -0.012f - th, px1 = side < 0 ? 0.012f + th : -0.012f;
            box(px0, -h + 0.018f, 0.01f, px1, h - 0.018f, len - 0.02f);
            glPopMatrix();
        }
        glColor3f(0.32f * lit, 0.09f * lit, 0.16f * lit);   // the spine
        box(-0.03f, -h, -0.02f, 0.03f, h, 0.01f);
        if (open > 0.7f) {   // one page lifting and turning from right to left
            float f = (float) ((page % 1.0f) * 2f * half - half);
            glPushMatrix();
            glRotatef(f, 0, 1, 0);
            glColor3f(0.99f * lit, 0.97f * lit, 0.90f * lit);
            box(-0.003f, -h + 0.03f, 0.012f, 0.003f, h - 0.03f, len - 0.03f);
            glColor3f(0.55f * lit, 0.30f * lit, 0.62f * lit);   // a faint rune line on the page
            box(-0.004f, 0.02f, 0.06f, 0.004f, 0.03f, len - 0.08f);
            glPopMatrix();
        }
    }

    static void box(float x0, float y0, float z0, float x1, float y1, float z1) {
        glBegin(GL_QUADS);
        glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0);
        glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1); glVertex3f(x0, y0, z1);
        glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1);
        glVertex3f(x0, y0, z0); glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y0, z0);
        glVertex3f(x0, y0, z0); glVertex3f(x0, y0, z1); glVertex3f(x0, y1, z1); glVertex3f(x0, y1, z0);
        glVertex3f(x1, y0, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1); glVertex3f(x1, y0, z1);
        glEnd();
    }
}
