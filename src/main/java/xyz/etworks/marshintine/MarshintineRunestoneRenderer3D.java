package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineRunestoneRenderer3D {

    public static void renderRunestoneRings3D(double px, double pz) {
        if (MarshintineRunestoneEngine.WARDS.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        float rot = (System.currentTimeMillis() % 36000L) * 0.04f;
        for (MarshintineRunestoneEngine.RunestoneWard w : MarshintineRunestoneEngine.WARDS.values()) {
            double dx = w.x - px, dz = w.z - pz;
            if (dx * dx + dz * dz > 64.0 * 64.0) continue;

            glPushMatrix();
            glTranslated(w.x + 0.5, w.y + 1.35, w.z + 0.5);
            glRotatef(rot, 0f, 1f, 0f);
            glLineWidth(2.0f);
            glColor4f(w.r, w.g, w.b, 0.88f);

            glBegin(GL_LINE_LOOP);
            for (int i = 0; i < 16; i++) {
                double a = (i * Math.PI * 2.0) / 16.0;
                glVertex3f((float) Math.cos(a) * 0.55f, 0f, (float) Math.sin(a) * 0.55f);
            }
            glEnd();
            glPopMatrix();
        }
        glEnable(GL_TEXTURE_2D);
    }
}