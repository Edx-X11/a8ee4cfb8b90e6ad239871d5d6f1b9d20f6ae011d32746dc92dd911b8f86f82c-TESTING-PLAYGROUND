package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineKineticRenderer3D {

    public static void renderRotors3D(double px, double pz) {
        if (MarshintineKineticPowerEngine.GENERATORS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (MarshintineKineticPowerEngine.KineticGenerator g : MarshintineKineticPowerEngine.GENERATORS.values()) {
            double dx = g.x - px, dz = g.z - pz;
            if (dx * dx + dz * dz > 84.0 * 84.0) continue;

            glPushMatrix();
            glTranslated(g.x + 0.5, g.y + 0.5, g.z + 0.5);

            if (g.isWaterwheel) {
                glRotatef(g.rotationDeg, 0f, 0f, 1f);
                for (int i = 0; i < 8; i++) {
                    glPushMatrix();
                    glRotatef(i * 45f, 0f, 0f, 1f);
                    drawBox(-0.08f, 0.15f, -0.36f, 0.08f, 1.55f, 0.36f, 0.54f, 0.36f, 0.20f);
                    drawBox(-0.14f, 1.35f, -0.40f, 0.14f, 1.62f, 0.40f, 0.42f, 0.28f, 0.16f);
                    glPopMatrix();
                }
            } else {
                // Tall 4-blade Highland Windmill with E_DX Rose canvas sails
                glRotatef(g.rotationDeg, 0f, 0f, 1f);
                for (int i = 0; i < 4; i++) {
                    glPushMatrix();
                    glRotatef(i * 90f, 0f, 0f, 1f);
                    drawBox(-0.07f, 0.15f, 0.52f, 0.07f, 2.65f, 0.64f, 0.46f, 0.30f, 0.18f);
                    drawBox(0.07f, 0.65f, 0.55f, 0.62f, 2.55f, 0.60f, 0.96f, 0.45f, 0.71f);
                    glPopMatrix();
                }
            }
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