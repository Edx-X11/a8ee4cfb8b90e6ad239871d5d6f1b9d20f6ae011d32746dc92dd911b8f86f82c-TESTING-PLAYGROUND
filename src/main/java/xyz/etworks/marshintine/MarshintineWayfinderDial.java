package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.147: the Wayfinder as a compass (asked for by Māddie). While a Wayfinder is held, a dial sits under its
 * reading at the top of the screen and its needle turns to point at the nearest Old Keep (in the Hollow, the Hollow
 * Cathedral): straight up means straight ahead. Close enough to stand over it, the needle spins; where there is
 * nothing to find, it drifts idly.
 */
public final class MarshintineWayfinderDial {
    private MarshintineWayfinderDial() {}

    /** What the Wayfinder points at in this dimension, as {x, z}, or null. */
    public static double[] target(long seed, int dimension, double px, double pz) {
        if (dimension == MarshintineMistyVeil.OVERWORLD) { MarshintineOldKeeps.Keep k = MarshintineOldKeeps.nearest(seed, px, pz); return k == null ? null : new double[]{k.x() + 0.5, k.z() + 0.5}; }
        if (dimension == MarshintineOldKeeps.HOLLOW && MarshintineHollowCathedral.on(MarshintineTerrainGen.active)) { MarshintineHollowCathedral.Site c = MarshintineHollowCathedral.site(seed); return new double[]{c.x() + 0.5, c.z() + 0.5}; }
        return null;
    }
    /** The needle's angle on the dial in degrees (0 up = straight ahead, clockwise), for a player facing yaw (0 north = -Z, 90 east). */
    public static double needle(double yaw, double px, double pz, double tx, double tz) {
        double bearing = Math.toDegrees(Math.atan2(tx - px, -(tz - pz)));
        return ((bearing - yaw) % 360 + 360) % 360;
    }

    static double shown = 0;   // the needle swings rather than snaps

    /** Draws the dial centred at (cx, cy). */
    public static void draw(MarshintineGameApp app, int cx, int cy) {
        double[] t = target(app.chunkWorld.seed(), app.veil.dimension, app.px, app.pz);
        double now = System.nanoTime() / 1e9, want;
        if (t == null) want = (now * 20) % 360;                                   // nothing to find: it drifts
        else if (Math.hypot(t[0] - app.px, t[1] - app.pz) < 6) want = (now * 360) % 360;   // right over it: it spins
        else want = needle(app.yaw, app.px, app.pz, t[0], t[1]) + Math.sin(now * 3.1) * 2.5;   // a little tremble
        double diff = ((want - shown + 540) % 360) - 180;
        shown = (shown + diff * 0.25 + 360) % 360;
        int r = 24;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.08f, 0.05f, 0.12f, 0.85f); disc(cx, cy, r + 3);
        glColor4f(0.55f, 0.36f, 0.80f, 1f); ring(cx, cy, r + 3, 2);
        glColor4f(0.86f, 0.68f, 0.26f, 1f);                                        // brass ticks: the eight ways
        for (int k = 0; k < 8; k++) {
            double a = Math.toRadians(k * 45 - app.yaw);
            float len = k % 2 == 0 ? 5 : 3;
            float x0 = (float) (cx + Math.sin(a) * (r - len)), y0 = (float) (cy - Math.cos(a) * (r - len)), x1 = (float) (cx + Math.sin(a) * r), y1 = (float) (cy - Math.cos(a) * r);
            glLineWidth(k == 0 ? 2.5f : 1.5f); glBegin(GL_LINES); glVertex2f(x0, y0); glVertex2f(x1, y1); glEnd();
        }
        double a = Math.toRadians(shown);
        float sx = (float) Math.sin(a), sy = (float) -Math.cos(a), nx = -sy, ny = sx;
        glBegin(GL_TRIANGLES);
        glColor4f(0.74f, 0.52f, 1f, 1f);                                           // the void-eye end points the way
        glVertex2f(cx + sx * (r - 3), cy + sy * (r - 3)); glVertex2f(cx + nx * 4, cy + ny * 4); glVertex2f(cx - nx * 4, cy - ny * 4);
        glColor4f(0.30f, 0.26f, 0.34f, 1f);
        glVertex2f(cx - sx * (r - 8), cy - sy * (r - 8)); glVertex2f(cx + nx * 4, cy + ny * 4); glVertex2f(cx - nx * 4, cy - ny * 4);
        glEnd();
        glColor4f(0.86f, 0.68f, 0.26f, 1f); disc(cx, cy, 3);
        glDisable(GL_BLEND);
    }
    static void disc(float cx, float cy, float r) { glBegin(GL_TRIANGLE_FAN); glVertex2f(cx, cy); for (int i = 0; i <= 32; i++) { double a = i * Math.PI * 2 / 32; glVertex2f((float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r)); } glEnd(); }
    static void ring(float cx, float cy, float r, float w) { glLineWidth(w); glBegin(GL_LINE_LOOP); for (int i = 0; i < 40; i++) { double a = i * Math.PI * 2 / 40; glVertex2f((float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r)); } glEnd(); }
}
