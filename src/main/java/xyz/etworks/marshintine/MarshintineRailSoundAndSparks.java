package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineRailSoundAndSparks {

    private static float clatterAccum = 0f;

    public static void tickAudio(float dt, double px, double pz) {
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            double spd = Math.hypot(c.vx, c.vz);
            if (spd < 1.2) continue;
            if (Math.hypot(c.x - px, c.z - pz) > 24.0) continue;

            clatterAccum += (float) (spd * dt);
            if (clatterAccum >= 2.2f) {
                clatterAccum = 0f;
                MarshintineAcousticsEngine.playSynthesizedTone(196.0 + spd * 14.0, 0.07, false);
            }
        }
    }

    public static void renderBoosterSparks3D() {
        if (MarshintineMinecartEntity.CARTS.isEmpty()) return;
        glDisable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            double spd = Math.hypot(c.vx, c.vz);
            if (spd < 5.5) continue;
            float s = 0.05f;
            glColor3f(0.98f, 0.48f, 0.76f);
            float sx = (float) (c.x + (Math.random() - 0.5) * 0.6);
            float sy = (float) (c.y + 0.12 + Math.random() * 0.25);
            float sz = (float) (c.z + (Math.random() - 0.5) * 0.6);
            glVertex3f(sx - s, sy + s, sz); glVertex3f(sx + s, sy + s, sz);
            glVertex3f(sx + s, sy - s, sz); glVertex3f(sx - s, sy - s, sz);
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }
}