package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineDynamicLightsAndHdrBloom {

    // Returns dynamic light intensity (0.0..1.0) emitted by the player's currently held item
    public static float getHeldLightLevel(int heldId) {
        if (heldId == 13 || heldId == 82 || heldId == 49 || heldId == 7) return 1.0f; // Rose Torch, Highland Lantern, Crystal Lamp, Rose Crystal
        if (heldId == 95 || heldId == 42 || heldId == 86 || heldId == 87) return 0.72f; // Glowing Lichen, Magma, Amethyst, Rose Gold
        return 0.0f;
    }

    // Renders a warm HDR volumetric light pool around the player when holding a light-emitting item in dark caves or at night
    public static void renderHeldDynamicLight3D(double px, double py, double pz, int heldId) {
        float lvl = getHeldLightLevel(heldId);
        if (lvl <= 0.01f) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);

        float r = (heldId == 86) ? 0.78f : 0.98f;
        float g = (heldId == 86) ? 0.45f : 0.62f;
        float b = (heldId == 86) ? 0.98f : 0.82f;
        float radius = 3.6f * lvl;
        float y = (float) (py + 0.06);

        glBegin(GL_TRIANGLE_FAN);
        glColor4f(r, g, b, 0.22f * lvl);
        glVertex3f((float) px, y, (float) pz);
        glColor4f(r, g, b, 0.0f);
        for (int i = 0; i <= 20; i++) {
            double ang = (i * Math.PI * 2.0) / 20.0;
            glVertex3f((float) (px + Math.cos(ang) * radius), y, (float) (pz + Math.sin(ang) * radius));
        }
        glEnd();

        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_TEXTURE_2D);
    }
}