package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineSentinelRenderer3D {

    public static void renderSentinels3D(double px, double pz) {
        if (MarshintineCairnSentinelGuard.SENTINELS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (MarshintineCairnSentinelGuard.Sentinel s : MarshintineCairnSentinelGuard.SENTINELS) {
            double dx = s.x - px, dz = s.z - pz;
            if (dx * dx + dz * dz > 72.0 * 72.0) continue;

            glPushMatrix();
            glTranslated(s.x, s.y, s.z);
            glRotatef(s.yaw, 0f, 1f, 0f);

            float swing = (float) Math.sin(s.stridePhase) * 20f;

            // Heavy Slate Stone legs
            drawBox(-0.28f, 0f, -0.16f, -0.06f, 0.95f, 0.16f, 0.42f, 0.44f, 0.50f);
            drawBox(0.06f, 0f, -0.16f, 0.28f, 0.95f, 0.16f, 0.42f, 0.44f, 0.50f);

            // Broad Cairn Stone torso + glowing E_DX Rose Crystal core
            drawBox(-0.48f, 0.95f, -0.26f, 0.48f, 2.05f, 0.26f, 0.52f, 0.54f, 0.60f);
            drawBox(-0.14f, 1.38f, 0.24f, 0.14f, 1.66f, 0.30f, 0.96f, 0.45f, 0.71f);

            // Long swinging stone arms
            glPushMatrix();
            glTranslatef(-0.58f, 1.95f, 0f);
            glRotatef(swing, 1f, 0f, 0f);
            drawBox(-0.12f, -1.35f, -0.14f, 0.12f, 0f, 0.14f, 0.46f, 0.48f, 0.54f);
            glPopMatrix();

            glPushMatrix();
            glTranslatef(0.58f, 1.95f, 0f);
            glRotatef(-swing, 1f, 0f, 0f);
            drawBox(-0.12f, -1.35f, -0.14f, 0.12f, 0f, 0.14f, 0.46f, 0.48f, 0.54f);
            glPopMatrix();

            // Carved Runestone head
            drawBox(-0.22f, 2.05f, -0.22f, 0.22f, 2.52f, 0.22f, 0.48f, 0.50f, 0.56f);
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }

    private static void drawBox(float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b) {
        glColor3f(r, g, b);
        glBegin(GL_QUADS);
        glVertex3f(x0, y1, z0); glVertex3f(x1, y1, z0); glVertex3f(x1, y1, z1); glVertex3f(x0, y1, z1);
        glVertex3f(x0, y0, z1); glVertex3f(x1, y0, z1); glVertex3f(x1, y0, z0); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z0); glVertex3f(x0, y1, z0); glVertex3f(x0, y0, z0); glVertex3f(x1, y0, z0);
        glVertex3f(x0, y1, z1); glVertex3f(x1, y1, z1); glVertex3f(x1, y0, z1); glVertex3f(x0, y0, z1);
        glVertex3f(x0, y1, z0); glVertex3f(x0, y1, z1); glVertex3f(x0, y0, z1); glVertex3f(x0, y0, z0);
        glVertex3f(x1, y1, z1); glVertex3f(x1, y1, z0); glVertex3f(x1, y0, z0); glVertex3f(x1, y0, z1);
        glEnd();
    }
}