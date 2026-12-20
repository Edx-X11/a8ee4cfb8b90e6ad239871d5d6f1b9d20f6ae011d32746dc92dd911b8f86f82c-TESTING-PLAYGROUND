package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineBoatWakesAndSplashes {

    public static void renderWakes3D() {
        if (MarshintineBoatEntity.BOATS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glBegin(GL_QUADS);
        for (MarshintineBoatEntity.Boat b : MarshintineBoatEntity.BOATS) {
            double spd = Math.hypot(b.vx, b.vz);
            if (spd < 0.8) continue;

            double rad = Math.toRadians(b.yaw);
            double backX = Math.sin(rad);
            double backZ = -Math.cos(rad);
            double sideX = Math.cos(rad);
            double sideZ = Math.sin(rad);

            for (int w = 1; w <= 5; w++) {
                float alpha = Math.max(0.05f, 0.45f - w * 0.08f);
                float spread = w * 0.24f;
                float s = 0.08f;
                glColor4f(0.88f, 0.94f, 1.0f, alpha);

                float lx = (float) (b.x + backX * (0.7 + w * 0.45) - sideX * spread);
                float lz = (float) (b.z + backZ * (0.7 + w * 0.45) - sideZ * spread);
                float rx = (float) (b.x + backX * (0.7 + w * 0.45) + sideX * spread);
                float rz = (float) (b.z + backZ * (0.7 + w * 0.45) + sideZ * spread);
                float y = (float) (b.y + 0.03);

                glVertex3f(lx - s, y, lz - s); glVertex3f(lx + s, y, lz - s);
                glVertex3f(lx + s, y, lz + s); glVertex3f(lx - s, y, lz + s);

                glVertex3f(rx - s, y, rz - s); glVertex3f(rx + s, y, rz - s);
                glVertex3f(rx + s, y, rz + s); glVertex3f(rx - s, y, rz + s);
            }
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }
}