package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineHdrToneMapping {

    // 0 = Off (SDR), 1 = ACES Filmic HDR, 2 = Highland Vivid HDR, 3 = E_DX Rose Nocturne HDR
    public static int hdrPreset = 0;
    public static float currentExposure = 1.0f;

    public static String getPresetName() {
        switch (hdrPreset) {
            case 1: return "ACES FILMIC HDR";
            case 2: return "HIGHLAND VIVID HDR";
            case 3: return "E_DX ROSE NOCTURNE HDR";
            default: return "STANDARD SDR";
        }
    }

    public static void cyclePreset() {
        hdrPreset = (hdrPreset + 1) % 4;
    }

    public static void tickAutoExposure(float dt, double py) {
        // Eye-adaptation: brighten subtly in deep caves (Y < 48) and balance bright sky peaks
        float target = (py < 48.0) ? 1.18f : (py > 95.0 ? 0.94f : 1.04f);
        currentExposure += (target - currentExposure) * Math.min(1.0f, dt * 2.5f);
    }

    public static void renderHdrGradingPass2D(int winW, int winH) {
        if (hdrPreset == 0) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);

        // Soft HDR bloom & atmospheric vignette pass
        if (hdrPreset == 1) {
            glBlendFunc(GL_SRC_ALPHA, GL_ONE);
            glColor4f(0.12f * currentExposure, 0.10f * currentExposure, 0.14f * currentExposure, 0.18f);
        } else if (hdrPreset == 2) {
            glBlendFunc(GL_SRC_ALPHA, GL_ONE);
            glColor4f(0.16f * currentExposure, 0.13f * currentExposure, 0.18f * currentExposure, 0.24f);
        } else {
            glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(0.96f, 0.45f, 0.71f, 0.08f);
        }

        glBegin(GL_QUADS);
        glVertex2f(0f, 0f);
        glVertex2f(winW, 0f);
        glVertex2f(winW, winH);
        glVertex2f(0f, winH);
        glEnd();

        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glEnable(GL_TEXTURE_2D);
    }
}