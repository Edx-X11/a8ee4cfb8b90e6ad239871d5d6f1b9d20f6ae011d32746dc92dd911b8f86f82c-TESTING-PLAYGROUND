package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class HorizonShadowRenderer {
    public static boolean enabled = true;

    public static void drawContactShadow(InfiniteChunkWorld world, double ex, double ey, double ez, float radius) {
        if (!enabled || world == null) return;
        int bx = (int) Math.floor(ex), bz = (int) Math.floor(ez);
        int startY = Math.min(127, (int) Math.floor(ey + 0.1));
        int groundY = -1;
        for (int y = startY; y >= Math.max(0, startY - 6); y--) {
            byte b = world.getBlock(bx, y, bz);
            if (b != 0 && b != 6 && b != 9 && b != 13 && b != 23 && b != 35) {
                groundY = y + 1;
                break;
            }
        }
        if (groundY < 0) return;
        double drop = ey - groundY;
        if (drop < -0.2 || drop > 5.0) return;
        float alpha = (float) Math.max(0.05, 0.42 * (1.0 - drop / 5.0));
        float r = radius * (float) Math.max(0.45, 1.0 - drop * 0.12);
        float sy = groundY + 0.015f;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.05f, 0.04f, 0.07f, alpha);
        glBegin(GL_TRIANGLE_FAN);
        glVertex3f((float) ex, sy, (float) ez);
        for (int i = 0; i <= 14; i++) {
            double ang = i * Math.PI * 2.0 / 14.0;
            glVertex3f((float) (ex + Math.cos(ang) * r), sy, (float) (ez + Math.sin(ang) * r));
        }
        glEnd();
    }
}