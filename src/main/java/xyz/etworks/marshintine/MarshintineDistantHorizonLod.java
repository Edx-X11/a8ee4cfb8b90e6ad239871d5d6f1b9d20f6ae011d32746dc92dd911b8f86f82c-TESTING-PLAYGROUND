package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineDistantHorizonLod {

    public static int lodChunkRadius = 1024;
    public static boolean enabled = true;

    private static double cachedX = Double.NaN, cachedZ = Double.NaN;
    private static int cachedRadius = -1, cachedWorldType = -1;
    private static long cachedSeed = Long.MIN_VALUE;
    private static double[][] ringX, ringZ, ringH;
    private static float[][][] ringCol;

    public static void setLodChunks(int chunks) {
        lodChunkRadius = Math.max(64, Math.min(2048, chunks));
        cachedRadius = -1;
    }

    public static void renderDistantTerrain3D(double px, double py, double pz, long worldSeed, int worldType) {
        if (!enabled || lodChunkRadius <= 32) return;

        int rings = 8;
        int sectors = 24;
        if (ringX == null || cachedRadius != lodChunkRadius || cachedWorldType != worldType || cachedSeed != worldSeed
                || Double.isNaN(cachedX) || Math.hypot(px - cachedX, pz - cachedZ) > 32.0) {
            rebuildCache(px, pz, worldSeed, worldType, rings, sectors);
        }

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        for (int r = 0; r < rings; r++) {
            float alpha0 = (float) Math.max(0.05, Math.min(0.75, (1.0 - (double) r / rings * 0.85) * 0.65));
            float alpha1 = (float) Math.max(0.0, Math.min(0.75, (1.0 - (double) (r + 1) / rings * 0.85) * 0.65));

            glBegin(GL_QUAD_STRIP);
            for (int s = 0; s <= sectors; s++) {
                float[] c0 = ringCol[r][s];
                glColor4f(c0[0], c0[1], c0[2], alpha0);
                glVertex3d(ringX[r][s], ringH[r][s], ringZ[r][s]);

                float[] c1 = ringCol[r + 1][s];
                glColor4f(c1[0], c1[1], c1[2], alpha1);
                glVertex3d(ringX[r + 1][s], ringH[r + 1][s], ringZ[r + 1][s]);
            }
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void rebuildCache(double px, double pz, long seed, int worldType, int rings, int sectors) {
        cachedX = px; cachedZ = pz;
        cachedRadius = lodChunkRadius;
        cachedWorldType = worldType;
        cachedSeed = seed;

        ringX = new double[rings + 1][sectors + 1];
        ringZ = new double[rings + 1][sectors + 1];
        ringH = new double[rings + 1][sectors + 1];
        ringCol = new float[rings + 1][sectors + 1][3];

        double minDist = 110.0;
        double maxDist = Math.min(2400.0, lodChunkRadius * 16.0);

        for (int r = 0; r <= rings; r++) {
            double t = (double) r / rings;
            double dist = minDist + (maxDist - minDist) * (t * t);
            float k = (float) Math.min(0.82, t * 0.85);

            for (int s = 0; s <= sectors; s++) {
                double ang = (s * Math.PI * 2.0) / sectors;
                double wx = px + Math.cos(ang) * dist;
                double wz = pz + Math.sin(ang) * dist;

                double h = (worldType == 1)
                    ? 58.0 + Math.sin(wx * 0.004 + seed) * 14.0 * Math.cos(wz * 0.004)
                    : Math.max(56.0, ((worldType == 2) ? 74.0 : 62.0)
                        + Math.sin(wx * 0.0025 + seed * 0.001) * 24.0
                        + Math.cos(wz * 0.0025 - seed * 0.001) * 24.0);

                float cr = 0.28f, cg = 0.48f, cb = 0.34f;
                if (h <= 59.5) { cr = 0.22f; cg = 0.42f; cb = 0.72f; }
                else if (h >= 86.0 || worldType == 2) { cr = 0.84f; cg = 0.86f; cb = 0.94f; }
                else if (h >= 75.0) { cr = 0.46f; cg = 0.42f; cb = 0.52f; }

                ringX[r][s] = wx;
                ringZ[r][s] = wz;
                ringH[r][s] = h;
                ringCol[r][s][0] = cr * (1f - k) + 0.68f * k;
                ringCol[r][s][1] = cg * (1f - k) + 0.62f * k;
                ringCol[r][s][2] = cb * (1f - k) + 0.76f * k;
            }
        }
    }
}