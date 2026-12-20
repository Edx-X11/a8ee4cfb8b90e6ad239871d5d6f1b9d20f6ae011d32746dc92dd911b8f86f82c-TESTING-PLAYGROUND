package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * Blocky 3D cloud layer in the classic sandbox style (written from scratch).
 *
 * The sky is divided into 12 x 12 block cells; value noise decides which cells hold cloud, giving
 * blobby shapes 4 blocks thick that drift slowly east. Faces between neighbouring cloud cells are
 * skipped, so each cloud is one closed shape. Geometry is compiled into display lists (top, bottom,
 * X sides, Z sides) and only rebuilt when the player or the drift crosses a cell; each frame just
 * translates the lists and sets one shade per face group, so clouds follow the day/night light.
 * A depth-only pass first, then a colour pass, keeps overlapping translucent faces from stacking.
 */
public final class MarshintineCloudRenderer {
    private MarshintineCloudRenderer() {}

    public static boolean enabled = true;
    public static final float CLOUD_Y = InfiniteChunkWorld.CLOUD_HEIGHT;   // y 260: above normal mountains, below the sky islands
    public static final float THICKNESS = 4f;
    public static final int CELL = 12;
    public static final float DRIFT_BLOCKS_PER_SECOND = 0.6f;

    private static int listTop = 0, listBottom = 0, listSideX = 0, listSideZ = 0;
    private static int builtOx = Integer.MIN_VALUE, builtOz = Integer.MIN_VALUE, builtRadius = -1;
    private static long builtSeed = Long.MIN_VALUE;

    /** True when the cloud cell (gx, gz) holds cloud. Deterministic per world seed. */
    public static boolean isCloud(long seed, int gx, int gz) {
        double n = valueNoise(seed, gx * 0.22, gz * 0.22) * 0.75 + valueNoise(seed ^ 0x5DEECE66DL, gx * 0.61, gz * 0.61) * 0.25;
        return n > 0.56;
    }

    private static double hash01(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static double valueNoise(long seed, double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx); fz = fz * fz * (3 - 2 * fz);
        double a = hash01(seed, x0, z0), b = hash01(seed, x0 + 1, z0), c = hash01(seed, x0, z0 + 1), d = hash01(seed, x0 + 1, z0 + 1);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fz;
    }

    /** Call after opaque terrain and water, with the world modelview matrix current. */
    public static void render(double px, double py, double pz, float timeSeconds, float day, long seed, int renderDistanceChunks) {
        if (!enabled) return;
        int radius = Math.max(8, Math.min(26, (renderDistanceChunks * 16 + 96) / CELL));
        double drift = timeSeconds * DRIFT_BLOCKS_PER_SECOND;
        int ox = (int) Math.floor((px - drift) / CELL), oz = (int) Math.floor(pz / CELL);
        if (ox != builtOx || oz != builtOz || radius != builtRadius || seed != builtSeed || listTop == 0) rebuild(ox, oz, radius, seed);

        float b = Math.max(0.22f, day);
        glPushAttrib(GL_ENABLE_BIT | GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT | GL_FOG_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D);
        glDisable(GL_ALPHA_TEST);
        glEnable(GL_CULL_FACE);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        if (glIsEnabled(GL_FOG)) { // clouds fade out much further away than terrain
            float far = radius * CELL;
            glFogf(GL_FOG_START, far * 0.45f);
            glFogf(GL_FOG_END, far);
        }
        glPushMatrix();
        glTranslated(ox * (double) CELL + drift, CLOUD_Y, oz * (double) CELL);
        // Pass 1: depth only
        glColorMask(false, false, false, false);
        glDepthMask(true);
        drawLists(1f, 1f, 1f, 1f);
        // Pass 2: colour where this cloud surface is the nearest
        glColorMask(true, true, true, true);
        glDepthMask(false);
        glDepthFunc(GL_LEQUAL);
        drawLists(b * 1.00f, b * 0.86f, b * 0.93f, b * 0.72f);
        glPopMatrix();
        glPopAttrib();
        glDepthMask(true);
    }

    private static void drawLists(float top, float sideX, float sideZ, float bottom) {
        float a = 0.82f;
        glColor4f(top, top, top * 1.02f, a);       glCallList(listTop);
        glColor4f(sideX, sideX, sideX * 1.04f, a); glCallList(listSideX);
        glColor4f(sideZ, sideZ, sideZ * 1.04f, a); glCallList(listSideZ);
        glColor4f(bottom, bottom, bottom * 1.06f, a); glCallList(listBottom);
    }

    private static void rebuild(int ox, int oz, int radius, long seed) {
        if (listTop == 0) {
            int base = glGenLists(4);
            listTop = base; listBottom = base + 1; listSideX = base + 2; listSideZ = base + 3;
        }
        int size = radius * 2 + 1;
        boolean[] cloud = new boolean[(size + 2) * (size + 2)];
        for (int i = -radius - 1; i <= radius + 1; i++)
            for (int j = -radius - 1; j <= radius + 1; j++)
                cloud[(i + radius + 1) * (size + 2) + (j + radius + 1)] = isCloud(seed, ox + i, oz + j);
        final float h = THICKNESS;
        for (int pass = 0; pass < 4; pass++) {
            int list = pass == 0 ? listTop : pass == 1 ? listBottom : pass == 2 ? listSideX : listSideZ;
            glNewList(list, GL_COMPILE);
            glBegin(GL_QUADS);
            for (int i = -radius; i <= radius; i++) {
                for (int j = -radius; j <= radius; j++) {
                    if (i * i + j * j > radius * radius) continue;
                    if (!cloud[(i + radius + 1) * (size + 2) + (j + radius + 1)]) continue;
                    float x0 = i * CELL, x1 = x0 + CELL, z0 = j * CELL, z1 = z0 + CELL;
                    boolean e = cloud[(i + 1 + radius + 1) * (size + 2) + (j + radius + 1)];
                    boolean wv = cloud[(i - 1 + radius + 1) * (size + 2) + (j + radius + 1)];
                    boolean s = cloud[(i + radius + 1) * (size + 2) + (j + 1 + radius + 1)];
                    boolean n = cloud[(i + radius + 1) * (size + 2) + (j - 1 + radius + 1)];
                    // Counter-clockwise when seen from outside, so GL_CULL_FACE keeps the outer faces only
                    if (pass == 0) { glVertex3f(x0, h, z0); glVertex3f(x0, h, z1); glVertex3f(x1, h, z1); glVertex3f(x1, h, z0); }
                    else if (pass == 1) { glVertex3f(x0, 0, z0); glVertex3f(x1, 0, z0); glVertex3f(x1, 0, z1); glVertex3f(x0, 0, z1); }
                    else if (pass == 2) {
                        if (!e) { glVertex3f(x1, 0, z0); glVertex3f(x1, h, z0); glVertex3f(x1, h, z1); glVertex3f(x1, 0, z1); }
                        if (!wv) { glVertex3f(x0, 0, z0); glVertex3f(x0, 0, z1); glVertex3f(x0, h, z1); glVertex3f(x0, h, z0); }
                    } else {
                        if (!s) { glVertex3f(x0, 0, z1); glVertex3f(x1, 0, z1); glVertex3f(x1, h, z1); glVertex3f(x0, h, z1); }
                        if (!n) { glVertex3f(x0, 0, z0); glVertex3f(x0, h, z0); glVertex3f(x1, h, z0); glVertex3f(x1, 0, z0); }
                    }
                }
            }
            glEnd();
            glEndList();
        }
        builtOx = ox; builtOz = oz; builtRadius = radius; builtSeed = seed;
    }
}
