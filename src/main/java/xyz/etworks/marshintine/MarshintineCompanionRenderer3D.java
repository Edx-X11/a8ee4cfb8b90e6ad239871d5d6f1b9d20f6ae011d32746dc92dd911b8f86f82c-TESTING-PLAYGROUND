package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineCompanionRenderer3D {

    public static void renderCompanions3D(double px, double pz) {
        if (MarshintineCompanionEngine.COMPANIONS.isEmpty()) return;

        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D);
        for (MarshintineCompanionEngine.Companion c : MarshintineCompanionEngine.COMPANIONS) {
            double dx = c.x - px, dz = c.z - pz;
            if (dx * dx + dz * dz > 64.0 * 64.0) continue;

            glPushMatrix();
            glTranslated(c.x, c.y, c.z);
            glRotatef(c.yaw, 0f, 1f, 0f);

            if (c.kind == MarshintineCompanionEngine.CompanionKind.HIGHLAND_WOLFHOUND) {
                float legSwing = (c.mode == MarshintineCompanionEngine.Mode.STAY) ? 0f : (float) Math.sin(c.animPhase) * 24f;
                float tailWag = (float) Math.sin(c.animPhase * 1.6f) * 22f;

                // Shaggy Highland Wolfhound torso & E_DX Rose collar
                drawBox(-0.18f, 0.34f, -0.38f, 0.18f, 0.68f, 0.34f, 0.44f, 0.40f, 0.38f);
                drawBox(-0.19f, 0.42f, 0.24f, 0.19f, 0.66f, 0.36f, 0.96f, 0.45f, 0.71f);

                // Head, muzzle & pointed ears
                drawBox(-0.15f, 0.56f, 0.32f, 0.15f, 0.84f, 0.58f, 0.48f, 0.44f, 0.42f);
                drawBox(-0.08f, 0.56f, 0.58f, 0.08f, 0.68f, 0.74f, 0.34f, 0.30f, 0.30f);
                drawBox(-0.14f, 0.84f, 0.36f, -0.06f, 0.95f, 0.44f, 0.36f, 0.32f, 0.32f);
                drawBox(0.06f, 0.84f, 0.36f, 0.14f, 0.95f, 0.44f, 0.36f, 0.32f, 0.32f);

                // 4 articulated legs
                drawLeg(-0.14f, 0.36f, 0.22f, legSwing);
                drawLeg(0.14f, 0.36f, 0.22f, -legSwing);
                drawLeg(-0.14f, 0.36f, -0.26f, -legSwing);
                drawLeg(0.14f, 0.36f, -0.26f, legSwing);

                // Wagging tail
                glPushMatrix();
                glTranslatef(0f, 0.62f, -0.38f);
                glRotatef(tailWag, 0f, 1f, 0f);
                drawBox(-0.04f, -0.04f, -0.32f, 0.04f, 0.04f, 0f, 0.42f, 0.38f, 0.36f);
                glPopMatrix();
            } else {
                // Cairngorm Golden Eagle with flapping wings
                float flap = (float) Math.sin(c.animPhase) * 38f;
                drawBox(-0.12f, 0.0f, -0.24f, 0.12f, 0.18f, 0.24f, 0.48f, 0.32f, 0.18f);
                drawBox(-0.09f, 0.08f, 0.22f, 0.09f, 0.24f, 0.38f, 0.92f, 0.86f, 0.74f);
                drawBox(-0.04f, 0.10f, 0.38f, 0.04f, 0.16f, 0.48f, 0.96f, 0.76f, 0.22f);

                glPushMatrix();
                glTranslatef(-0.12f, 0.14f, 0.02f);
                glRotatef(flap, 0f, 0f, 1f);
                drawBox(-0.62f, -0.02f, -0.16f, 0f, 0.02f, 0.16f, 0.56f, 0.38f, 0.22f);
                glPopMatrix();

                glPushMatrix();
                glTranslatef(0.12f, 0.14f, 0.02f);
                glRotatef(-flap, 0f, 0f, 1f);
                drawBox(0f, -0.02f, -0.16f, 0.62f, 0.02f, 0.16f, 0.56f, 0.38f, 0.22f);
                glPopMatrix();
            }
            glPopMatrix();
        }
        glPopAttrib();
    }

    private static void drawLeg(float lx, float ly, float lz, float deg) {
        glPushMatrix();
        glTranslatef(lx, ly, lz);
        glRotatef(deg, 1f, 0f, 0f);
        drawBox(-0.05f, -0.36f, -0.05f, 0.05f, 0f, 0.05f, 0.36f, 0.32f, 0.30f);
        glPopMatrix();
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
