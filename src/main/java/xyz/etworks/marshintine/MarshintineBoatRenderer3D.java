package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineBoatRenderer3D {

    public static void renderBoats3D(double px, double pz) {
        if (MarshintineBoatEntity.BOATS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (MarshintineBoatEntity.Boat b : MarshintineBoatEntity.BOATS) {
            double dx = b.x - px, dz = b.z - pz;
            if (dx * dx + dz * dz > 96.0 * 96.0) continue;

            glPushMatrix();
            glTranslated(b.x, b.y, b.z);
            glRotatef(b.yaw, 0f, 1f, 0f);

            float r = b.hull.r, g = b.hull.g, bl = b.hull.b;
            // Keel & side gunwales
            drawBox(-0.55f, 0.0f, -0.82f, 0.55f, 0.14f, 0.82f, r, g, bl);
            drawBox(-0.62f, 0.14f, -0.82f, -0.48f, 0.44f, 0.82f, r * 0.9f, g * 0.9f, bl * 0.9f);
            drawBox(0.48f, 0.14f, -0.82f, 0.62f, 0.44f, 0.82f, r * 0.9f, g * 0.9f, bl * 0.9f);
            drawBox(-0.48f, 0.14f, -0.82f, 0.48f, 0.44f, -0.68f, r * 0.85f, g * 0.85f, bl * 0.85f);
            drawBox(-0.48f, 0.14f, 0.68f, 0.48f, 0.44f, 0.82f, r * 0.85f, g * 0.85f, bl * 0.85f);

            // Articulated rowing oars
            float oarSwing = (float) Math.sin(b.oarPhase) * 26f;
            glPushMatrix();
            glTranslatef(-0.62f, 0.42f, 0.05f);
            glRotatef(oarSwing, 0f, 1f, 0f);
            drawBox(-0.68f, -0.04f, -0.04f, 0.05f, 0.04f, 0.04f, 0.72f, 0.56f, 0.36f);
            glPopMatrix();

            glPushMatrix();
            glTranslatef(0.62f, 0.42f, 0.05f);
            glRotatef(-oarSwing, 0f, 1f, 0f);
            drawBox(-0.05f, -0.04f, -0.04f, 0.68f, 0.04f, 0.04f, 0.72f, 0.56f, 0.36f);
            glPopMatrix();

            // Cargo Chest hold
            if (b.hull.hasCargoHold) {
                drawBox(-0.32f, 0.14f, -0.62f, 0.32f, 0.58f, -0.18f, 0.66f, 0.44f, 0.22f);
            }

            // Tall Mast & E_DX Rose Wind Sail
            if (b.hull.hasWindSail) {
                drawBox(-0.05f, 0.14f, 0.15f, 0.05f, 2.35f, 0.25f, 0.42f, 0.28f, 0.16f);
                if (b.sailHoisted) {
                    drawBox(-0.68f, 0.72f, 0.18f, 0.68f, 2.18f, 0.22f, 0.96f, 0.45f, 0.71f);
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