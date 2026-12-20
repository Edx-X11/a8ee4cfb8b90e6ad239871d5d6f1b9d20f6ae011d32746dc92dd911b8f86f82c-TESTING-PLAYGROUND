package xyz.etworks.marshintine;

import java.util.Map;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineSignalRenderer3D {

    public static void renderActiveSignals3D(double px, double py, double pz) {
        if (MarshintineSignalGraph.NETWORK_POWER.isEmpty()) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        double pulse = 0.06 + Math.sin(System.currentTimeMillis() * 0.008) * 0.02;
        float s = (float) pulse;

        glBegin(GL_QUADS);
        for (Map.Entry<String, Integer> e : MarshintineSignalGraph.NETWORK_POWER.entrySet()) {
            int power = e.getValue();
            if (power <= 0) continue;
            String[] p = e.getKey().split(",");
            float x = Integer.parseInt(p[0]) + 0.5f;
            float y = Integer.parseInt(p[1]) + 1.04f;
            float z = Integer.parseInt(p[2]) + 0.5f;

            double dx = x - px, dz = z - pz;
            if (dx * dx + dz * dz > 64.0 * 64.0) continue;

            float intensity = 0.45f + (power / 15.0f) * 0.55f;
            glColor4f(0.98f * intensity, 0.35f * intensity, 0.68f * intensity, 0.85f);
            glVertex3f(x - s, y, z - s);
            glVertex3f(x + s, y, z - s);
            glVertex3f(x + s, y, z + s);
            glVertex3f(x - s, y, z + s);
        }
        glEnd();
        glEnable(GL_TEXTURE_2D);
    }
}