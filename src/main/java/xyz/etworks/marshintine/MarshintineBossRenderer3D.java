package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineBossRenderer3D {

    public static void renderBosses3D() {
        if (MarshintineBossEntity.ACTIVE_BOSSES.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (MarshintineBossEntity.Boss b : MarshintineBossEntity.ACTIVE_BOSSES) {
            glPushMatrix();
            glTranslated(b.x, b.y, b.z);
            glRotatef(b.yaw, 0f, 1f, 0f);
            if (b.hurtTimer > 0f) glScalef(1.08f, 0.94f, 1.08f);

            float swing = (float) Math.sin(b.animPhase) * 24f;
            float r = b.isPhaseTwo() ? Math.min(1.0f, b.kind.r + 0.25f) : b.kind.r;
            float g = b.kind.g;
            float bl = b.kind.b;

            // Towering legs
            drawBox(-0.36f, 0f, -0.22f, -0.08f, 1.15f, 0.22f, r * 0.8f, g * 0.8f, bl * 0.8f);
            drawBox(0.08f, 0f, -0.22f, 0.36f, 1.15f, 0.22f, r * 0.8f, g * 0.8f, bl * 0.8f);

            // Massive chestplate & glowing E_DX Rose Crystal core
            drawBox(-0.62f, 1.15f, -0.34f, 0.62f, 2.45f, 0.34f, r, g, bl);
            drawBox(-0.18f, 1.65f, 0.32f, 0.18f, 2.02f, 0.40f, 0.98f, 0.45f, 0.74f);

            // Heavy swinging arms
            glPushMatrix();
            glTranslatef(-0.74f, 2.35f, 0f);
            glRotatef(swing, 1f, 0f, 0f);
            drawBox(-0.16f, -1.55f, -0.18f, 0.16f, 0f, 0.18f, r * 0.9f, g * 0.9f, bl * 0.9f);
            glPopMatrix();

            glPushMatrix();
            glTranslatef(0.74f, 2.35f, 0f);
            glRotatef(-swing, 1f, 0f, 0f);
            drawBox(-0.16f, -1.55f, -0.18f, 0.16f, 0f, 0.18f, r * 0.9f, g * 0.9f, bl * 0.9f);
            glPopMatrix();

            // Crowned Guardian head
            drawBox(-0.28f, 2.45f, -0.28f, 0.28f, 3.02f, 0.28f, r * 1.05f, g * 1.05f, bl * 1.05f);
            drawBox(-0.32f, 3.02f, -0.32f, 0.32f, 3.16f, 0.32f, 0.96f, 0.45f, 0.71f);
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