package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineVillagerRenderer3D {

    public static void renderVillagers3D(double px, double pz) {
        if (MarshintineVillagerEntity.VILLAGERS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            double dx = v.x - px, dz = v.z - pz;
            if (dx * dx + dz * dz > 72.0 * 72.0) continue;

            glPushMatrix();
            glTranslated(v.x, v.y, v.z);
            glRotatef(v.yaw, 0f, 1f, 0f);

            float swing = (float) Math.sin(v.walkPhase) * 24f;
            float r = v.profession.r, g = v.profession.g, b = v.profession.b;

            // Boots & legs
            glPushMatrix();
            glTranslatef(-0.11f, 0.65f, 0f);
            glRotatef(swing, 1f, 0f, 0f);
            drawBox(-0.08f, -0.65f, -0.09f, 0.08f, 0f, 0.09f, 0.24f, 0.20f, 0.28f);
            glPopMatrix();

            glPushMatrix();
            glTranslatef(0.11f, 0.65f, 0f);
            glRotatef(-swing, 1f, 0f, 0f);
            drawBox(-0.08f, -0.65f, -0.09f, 0.08f, 0f, 0.09f, 0.24f, 0.20f, 0.28f);
            glPopMatrix();

            // Highland Tartan Tunic & Cloak
            drawBox(-0.24f, 0.65f, -0.15f, 0.24f, 1.38f, 0.15f, r, g, b);
            drawBox(-0.25f, 0.92f, -0.16f, 0.25f, 1.02f, 0.16f, 0.96f, 0.45f, 0.71f); // E_DX Rose sash

            // Folded / swinging arms
            drawBox(-0.34f, 0.85f, -0.12f, -0.24f, 1.32f, 0.18f, r * 0.85f, g * 0.85f, b * 0.85f);
            drawBox(0.24f, 0.85f, -0.12f, 0.34f, 1.32f, 0.18f, r * 0.85f, g * 0.85f, b * 0.85f);

            // Head & Highland Tam / Bonnet
            drawBox(-0.18f, 1.38f, -0.18f, 0.18f, 1.80f, 0.18f, 0.92f, 0.76f, 0.64f);
            drawBox(-0.21f, 1.76f, -0.21f, 0.21f, 1.88f, 0.21f, 0.22f, 0.24f, 0.34f);

            // Wandering Merchant backpack & glowing Rose Lantern
            if (v.isWanderingMerchant) {
                drawBox(-0.22f, 0.78f, -0.34f, 0.22f, 1.36f, -0.15f, 0.56f, 0.38f, 0.24f);
                drawBox(-0.08f, 1.42f, -0.32f, 0.08f, 1.62f, -0.18f, 0.98f, 0.55f, 0.80f);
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