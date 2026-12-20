package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class DynamicCrosshairRenderer {
    public static void render(int w, int h, byte targetId, int heldId, float breakProgress, boolean aimingMob) {
        int cx = w / 2, cy = h / 2;
        glDisable(GL_TEXTURE_2D);
        glLineWidth(2.0f);

        boolean interactive = (targetId == 11 || targetId == 14 || targetId == 8 || targetId == 29 || targetId == 31 || targetId == 33 || targetId == 36 || targetId == 34 || targetId == 37 || targetId == 38);

        if (aimingMob) {
            // Crimson combat caret + center dot
            glColor3f(0.95f, 0.25f, 0.42f);
            glBegin(GL_LINES);
            glVertex2f(cx - 8, cy + 5); glVertex2f(cx, cy - 5);
            glVertex2f(cx, cy - 5); glVertex2f(cx + 8, cy + 5);
            glEnd();
        } else if (interactive) {
            // E_DX Rose interactive diamond reticle
            glColor3f(0.96f, 0.45f, 0.71f);
            glBegin(GL_LINE_LOOP);
            glVertex2f(cx, cy - 9); glVertex2f(cx + 9, cy);
            glVertex2f(cx, cy + 9); glVertex2f(cx - 9, cy);
            glEnd();
        } else if (targetId != 0) {
            // Mining brackets that tighten as breakProgress approaches 1.0
            float spread = 11f - breakProgress * 5f;
            glColor3f(0.99f, 0.97f, 0.98f);
            glBegin(GL_LINES);
            glVertex2f(cx - 6, cy); glVertex2f(cx + 6, cy);
            glVertex2f(cx, cy - 6); glVertex2f(cx, cy + 6);
            // Left & right brackets
            glVertex2f(cx - spread, cy - 6); glVertex2f(cx - spread, cy + 6);
            glVertex2f(cx - spread, cy - 6); glVertex2f(cx - spread + 3, cy - 6);
            glVertex2f(cx - spread, cy + 6); glVertex2f(cx - spread + 3, cy + 6);
            glVertex2f(cx + spread, cy - 6); glVertex2f(cx + spread, cy + 6);
            glVertex2f(cx + spread, cy - 6); glVertex2f(cx + spread - 3, cy - 6);
            glVertex2f(cx + spread, cy + 6); glVertex2f(cx + spread - 3, cy + 6);
            glEnd();
        } else {
            // Clean default plus crosshair
            glColor3f(0.99f, 0.97f, 0.98f);
            glBegin(GL_LINES);
            glVertex2f(cx - 8, cy); glVertex2f(cx + 8, cy);
            glVertex2f(cx, cy - 8); glVertex2f(cx, cy + 8);
            glEnd();
        }
    }
}