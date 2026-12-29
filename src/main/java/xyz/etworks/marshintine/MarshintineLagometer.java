package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class MarshintineLagometer {
    public static boolean enabled = true;
    private static final float[] FRAME_MS = new float[140];
    private static final boolean[] CHUNK_BUILT = new boolean[140];
    private static int cursor = 0;

    public static void recordFrame(float dtSeconds, boolean builtChunk) {
        FRAME_MS[cursor] = Math.min(50f, dtSeconds * 1000f);
        CHUNK_BUILT[cursor] = builtChunk;
        cursor = (cursor + 1) % FRAME_MS.length;
    }

    public static void render(BetaMenuSystem ui, int w, int h, boolean f3Open) {
        if (!enabled || !f3Open) return;
        int x0 = 10, yBottom = h - 72, barW = 2, graphH = 48;
        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.06f, 0.05f, 0.09f, 0.72f);
        glBegin(GL_QUADS);
        glVertex2f(x0 - 2, yBottom - graphH - 16); glVertex2f(x0 + FRAME_MS.length * barW + 2, yBottom - graphH - 16);
        glVertex2f(x0 + FRAME_MS.length * barW + 2, yBottom + 2); glVertex2f(x0 - 2, yBottom + 2);
        glEnd();

        // 16.6ms (60 FPS) target reference line
        float line60 = yBottom - (16.6f / 50f) * graphH;
        glColor4f(0.96f, 0.45f, 0.71f, 0.55f);
        glBegin(GL_LINES); glVertex2f(x0, line60); glVertex2f(x0 + FRAME_MS.length * barW, line60); glEnd();

        glBegin(GL_QUADS);
        for (int i = 0; i < FRAME_MS.length; i++) {
            int idx = (cursor + i) % FRAME_MS.length;
            float bh = (FRAME_MS[idx] / 50f) * graphH;
            if (CHUNK_BUILT[idx]) glColor3f(0.96f, 0.45f, 0.71f);      // E_DX Rose spike = Chunk Mesh Build
            else if (FRAME_MS[idx] > 20f) glColor3f(0.95f, 0.65f, 0.25f); // Amber = Heavy Frame
            else glColor3f(0.35f, 0.88f, 0.48f);                          // Emerald = Smooth <=16ms Frame
            float bx = x0 + i * barW;
            glVertex2f(bx, yBottom - bh); glVertex2f(bx + barW, yBottom - bh);
            glVertex2f(bx + barW, yBottom); glVertex2f(bx, yBottom);
        }
        glEnd();
        ui.drawText(x0 + 2, yBottom - graphH - 13, "RBIFLICKERS LAGOMETER (60FPS LINE)", 1.15f, 0.99f, 0.97f, 0.98f);
    }
}