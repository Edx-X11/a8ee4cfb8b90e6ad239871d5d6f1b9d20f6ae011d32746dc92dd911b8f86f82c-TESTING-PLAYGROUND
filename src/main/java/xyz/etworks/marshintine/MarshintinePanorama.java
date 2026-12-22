package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.17: the moving panorama behind the title screen. A small Highland glen built from blocks (peaks with snow,
 * heather and grass slopes, a loch, scattered trees and a standing-stone circle) turns slowly under a golden-hour sky,
 * the way a blocky game's title should feel. It is its own little model, made once into a display list: no realm is
 * loaded and nothing is saved.
 *
 * <p>Options: Menu Panorama (on/off) and Panorama Speed. The landscape is pure arithmetic ({@link #height}, {@link #block})
 * so tests check it without a window.
 */
public final class MarshintinePanorama {
    public static final int SIZE = 96, WATER = 13;
    static final long SEED = 0x6C6F6368L;   // "loch"
    public static final int AIR = 0, GRASS = 1, HEATHER = 2, STONE = 3, SNOW = 4, SAND = 5, LEAF = 6, LOG = 7, MONOLITH = 8, LOCH = 9;

    float angle = 30f, clock;
    int list;
    int faces;

    /** Ground height of a column (pure): a bowl-shaped glen with a loch in the middle and ridges all round. */
    public static int height(int x, int z) {
        double cx = x - SIZE / 2.0, cz = z - SIZE / 2.0, r = Math.sqrt(cx * cx + cz * cz) / (SIZE / 2.0);
        double ridge = MarshintineNoise.fbm2(SEED, x, z, 22.0, 4) * 9.0;
        double bowl = Math.pow(Math.max(0, r), 1.7) * 26.0;
        double h = 9 + bowl + ridge + MarshintineNoise.fbm2(SEED + 7, x, z, 7.0, 2) * 2.0;
        return (int) Math.max(4, Math.min(48, Math.round(h)));
    }

    /** What sits at (x, y, z) of the panorama (pure): terrain by height, the loch, trees and the stone circle. */
    public static int block(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || y < 0) return AIR;
        int h = height(x, z);
        if (y <= h) {
            if (y < h - 3) return STONE;
            if (h >= 34) return y == h ? SNOW : STONE;
            if (h <= WATER + 1) return SAND;
            if (y < h) return STONE;
            return MarshintineNoise.noise2(SEED + 3, x * 0.21, z * 0.21) > 0.25 ? HEATHER : GRASS;
        }
        if (y <= WATER) return LOCH;
        if (isStone(x, z) && y <= h + 3) return MONOLITH;
        int[] t = tree(x, z);
        if (t != null) {
            int base = height(t[0], t[1]);
            if (x == t[0] && z == t[1] && y > base && y <= base + 4) return LOG;
            if (y >= base + 3 && y <= base + 6 && Math.abs(x - t[0]) + Math.abs(z - t[1]) + Math.abs(y - base - 5) <= 2) return LEAF;
        }
        return AIR;
    }

    /** The trunk of a tree standing near (x, z), or null (trees on mid slopes, on a 7-block grid with jitter). */
    static int[] tree(int x, int z) {
        for (int gx = x / 7 - 1; gx <= x / 7 + 1; gx++) for (int gz = z / 7 - 1; gz <= z / 7 + 1; gz++) {
            long hsh = (gx * 73856093L) ^ (gz * 19349663L) ^ SEED;
            hsh ^= hsh >>> 13; hsh *= 0x5DEECE66DL; hsh ^= hsh >>> 17;
            if ((hsh & 7) > 2) continue;
            int tx = gx * 7 + (int) ((hsh >>> 8) & 3), tz = gz * 7 + (int) ((hsh >>> 12) & 3);
            if (tx < 2 || tz < 2 || tx >= SIZE - 2 || tz >= SIZE - 2) continue;
            int h = height(tx, tz);
            if (h <= WATER + 2 || h >= 28 || isStone(tx, tz)) continue;
            if (Math.abs(x - tx) <= 2 && Math.abs(z - tz) <= 2) return new int[]{tx, tz};
        }
        return null;
    }

    /** Twelve standing stones in a ring on the shoulder of the glen. */
    static boolean isStone(int x, int z) {
        int cx = 30, cz = 64;
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            if (x == cx + (int) Math.round(Math.cos(a) * 6) && z == cz + (int) Math.round(Math.sin(a) * 6)) return true;
        }
        return false;
    }

    /** Colour of a block's face (0 top, 1 side, 2 bottom) with a little per-block variation, as 0xRRGGBB (pure). */
    public static int colour(int b, int face, int x, int y, int z) {
        int c = switch (b) {
            case GRASS -> face == 0 ? 0x6FA84E : 0x7A6448;
            case HEATHER -> face == 0 ? 0x8E5C8A : 0x7A6448;
            case STONE -> 0x7F7E84;
            case SNOW -> face == 0 ? 0xF2F5FA : 0x8A8C92;
            case SAND -> 0xD8C690;
            case LEAF -> 0x3F7A3A;
            case LOG -> face == 0 ? 0x9C7A4E : 0x5E4429;
            case MONOLITH -> 0x6B6A70;
            case LOCH -> 0x2F6E9E;
            default -> 0;
        };
        long h = (x * 341873128712L) ^ (y * 132897987541L) ^ (z * 1298731L);
        int v = (int) ((h >>> 20) & 15) - 7;
        float shade = face == 0 ? 1f : face == 2 ? 0.55f : 0.78f;
        int r = clamp((int) (((c >> 16) & 0xFF) * shade) + v), g = clamp((int) (((c >> 8) & 0xFF) * shade) + v), bl = clamp((int) ((c & 0xFF) * shade) + v);
        return (r << 16) | (g << 8) | bl;
    }

    static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    /** Counts (and with draw = true emits) the visible faces of the glen: a face shows when its neighbour is air (or loch, for land). */
    int emit(boolean draw) {
        int n = 0;
        int[][] dirs = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) {
            int top = Math.max(height(x, z) + 7, WATER);
            for (int y = 0; y <= top; y++) {
                int b = block(x, y, z);
                if (b == AIR) continue;
                for (int d = 0; d < 6; d++) {
                    int nb = block(x + dirs[d][0], y + dirs[d][1], z + dirs[d][2]);
                    boolean show = b == LOCH ? (d == 0 && nb == AIR) : (nb == AIR || nb == LOCH || nb == LEAF && b != LEAF);
                    if (!show) continue;
                    if (b != LOCH && d == 1 && y == 0) continue;
                    n++;
                    if (draw) quad(x, y, z, d, b);
                }
            }
        }
        return n;
    }

    static void quad(int x, int y, int z, int d, int b) {
        int c = colour(b, d == 0 ? 0 : d == 1 ? 2 : 1, x, y, z);
        float alpha = b == LOCH ? 0.82f : 1f;
        glColor4f(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f, alpha);
        float x0 = x, x1 = x + 1, y0 = y, y1 = b == LOCH ? y + 0.85f : y + 1, z0 = z, z1 = z + 1;
        switch (d) {
            case 0 -> { glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0); }
            case 1 -> { glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1); glVertex3f(x0, y0, z1); }
            case 2 -> { glVertex3f(x1, y0, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1); glVertex3f(x1, y0, z1); }
            case 3 -> { glVertex3f(x0, y0, z0); glVertex3f(x0, y0, z1); glVertex3f(x0, y1, z1); glVertex3f(x0, y1, z0); }
            case 4 -> { glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1); }
            default -> { glVertex3f(x0, y0, z0); glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y0, z0); }
        }
    }

    public void tick(float dt) { clock += dt; angle = (angle + dt * 2.2f * GameOptions.panoramaSpeed) % 360f; }

    /** v0.1.17: the real-world panorama (null or not ready: the painted glen) and the terrain atlas to draw it with. */
    public MarshintinePanoramaWorld real;
    public int terrainTex;

    /** Draws the panorama over the whole viewport (call before the title's 2D overlay). */
    public void render(int fbW, int fbH) {
        if (!GameOptions.menuPanorama) return;
        boolean useReal = real != null && real.ready() && terrainTex != 0;
        if (!useReal && list == 0) { list = glGenLists(1); glNewList(list, GL_COMPILE); glBegin(GL_QUADS); faces = emit(true); glEnd(); glEndList(); }
        float aspect = Math.max(0.1f, fbW / (float) Math.max(1, fbH));
        // sky: a golden-hour gradient that breathes slowly. v0.1.65: its bright band sits on the real horizon for the
        // camera's pitch (it was at 62% down the screen, so the fogged land and the sky above it did not meet)
        float t = (float) (0.5 + 0.5 * Math.sin(clock * 0.03));
        float hz = useReal ? 0.5f - 0.5f * (float) (Math.tan(Math.toRadians(MarshintinePanoramaWorld.PITCH)) / Math.tan(Math.toRadians(35))) : 0.62f;
        glMatrixMode(GL_PROJECTION); glPushMatrix(); glLoadIdentity(); glOrtho(0, 1, 1, 0, -1, 1);
        glMatrixMode(GL_MODELVIEW); glPushMatrix(); glLoadIdentity();
        glDisable(GL_TEXTURE_2D); glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_CULL_FACE);
        glBegin(GL_QUADS);
        glColor3f(0.33f - 0.06f * t, 0.45f - 0.05f * t, 0.70f); glVertex2f(0, 0); glVertex2f(1, 0);
        glColor3f(0.98f, 0.72f + 0.06f * t, 0.52f); glVertex2f(1, hz); glVertex2f(0, hz);
        glVertex2f(0, hz); glVertex2f(1, hz); glColor3f(0.55f, 0.48f, 0.52f); glVertex2f(1, 1); glVertex2f(0, 1);
        glEnd();
        glPopMatrix(); glMatrixMode(GL_PROJECTION); glPopMatrix();
        // the glen
        glMatrixMode(GL_PROJECTION); glPushMatrix(); glLoadIdentity();
        float near = 0.1f, far = 320f, top = (float) (Math.tan(Math.toRadians(70) / 2) * near);
        glFrustum(-top * aspect, top * aspect, -top, top, near, far);
        if (useReal) {
            glEnable(GL_DEPTH_TEST); glClear(GL_DEPTH_BUFFER_BIT); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            // v0.1.65: clear land out to most of the patch, fading only at its edge into the horizon's own colour
            float edge = MarshintinePanoramaWorld.SPAN / 2f;
            glEnable(GL_FOG); glFogi(GL_FOG_MODE, GL_LINEAR); glFogf(GL_FOG_START, edge * 0.55f); glFogf(GL_FOG_END, edge - 4f);
            float[] fogR = {0.96f, 0.73f + 0.05f * t, 0.55f, 1f};
            glFogfv(GL_FOG_COLOR, fogR);
            real.draw(terrainTex, angle);
            glDisable(GL_FOG); glDisable(GL_DEPTH_TEST);
            glMatrixMode(GL_PROJECTION); glPopMatrix(); glMatrixMode(GL_MODELVIEW);
            glColor4f(1f, 1f, 1f, 1f);
            return;
        }
        glMatrixMode(GL_MODELVIEW); glPushMatrix(); glLoadIdentity();
        glRotatef(14f, 1, 0, 0);
        glRotatef(angle, 0, 1, 0);
        glTranslatef(-SIZE / 2f, -40f, -SIZE / 2f);
        glEnable(GL_DEPTH_TEST); glClear(GL_DEPTH_BUFFER_BIT); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_FOG); glFogi(GL_FOG_MODE, GL_LINEAR); glFogf(GL_FOG_START, 40f); glFogf(GL_FOG_END, 140f);
        float[] fog = {0.92f, 0.70f, 0.58f, 1f};
        glFogfv(GL_FOG_COLOR, fog);
        glCallList(list);
        glDisable(GL_FOG); glDisable(GL_DEPTH_TEST);
        glPopMatrix(); glMatrixMode(GL_PROJECTION); glPopMatrix(); glMatrixMode(GL_MODELVIEW);
        glColor4f(1f, 1f, 1f, 1f);
    }
}
