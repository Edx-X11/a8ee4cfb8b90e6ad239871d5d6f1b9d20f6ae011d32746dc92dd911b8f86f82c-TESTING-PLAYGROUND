package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class MarshintineVideoOptions {
    public static boolean open = false;
    public static float mouseSensitivity = 0.12f; public static int activeTab = 0; // 0=GENERAL, 1=QUALITY, 2=PERFORMANCE, 3=EXTRAS
    private static final String[] TABS = {"GENERAL", "QUALITY", "PERFORMANCE", "EXTRAS", "RBIFLICKERS"};

    public static boolean handleClick(double mx, double my, int w, int h, Runnable onRebuildAll) {
        if (!open) return false;
        int cx = w / 2, px0 = cx - 230, py0 = h / 2 - 155;
        // Tab bar clicks
        for (int t = 0; t < TABS.length; t++) {
            int tx = px0 + 12 + t * 110;
            if (mx >= tx && mx <= tx + 104 && my >= py0 + 38 && my <= py0 + 64) { activeTab = t; return true; }
        }
        // Option rows
        if (mx >= px0 + 20 && mx <= px0 + 440 && my >= py0 + 80 && my <= py0 + 114) {
            if (activeTab == 0) MarshintineRenderTuning.renderDistance = (MarshintineRenderTuning.renderDistance >= 10) ? 3 : MarshintineRenderTuning.renderDistance + 1;
            else if (activeTab == 1) { ContinuityCtm.enabled = !ContinuityCtm.enabled; if (onRebuildAll != null) onRebuildAll.run(); }
            else if (activeTab == 2) MarshintineRenderTuning.frustumCulling = !MarshintineRenderTuning.frustumCulling;
            else if (activeTab == 3) MarshintineRenderTuning.showFpsHud = !MarshintineRenderTuning.showFpsHud; else { MarshintineBraes.betterGrass = !MarshintineBraes.betterGrass; if (onRebuildAll != null) onRebuildAll.run(); }
            return true;
        }
        if (mx >= px0 + 20 && mx <= px0 + 440 && my >= py0 + 124 && my <= py0 + 158) {
            if (activeTab == 0) MarshintineRenderTuning.fogEnabled = !MarshintineRenderTuning.fogEnabled;
            else if (activeTab == 1) MarshintineRenderTuning.weatherParticles = !MarshintineRenderTuning.weatherParticles;
            else if (activeTab == 2) SmoothScrollMath.enabled = !SmoothScrollMath.enabled;
            else if (activeTab == 3) BetterStatsTracker.statsOpen = !BetterStatsTracker.statsOpen; else { MarshintineBraes.betterSnow = !MarshintineBraes.betterSnow; MarshintineBraes.smartLeaves = !MarshintineBraes.smartLeaves; if (onRebuildAll != null) onRebuildAll.run(); }
            return true;
        }
        if (mx >= px0 + 20 && mx <= px0 + 440 && my >= py0 + 168 && my <= py0 + 202) {
            if (activeTab == 0) SoundEngine.masterVolume = (SoundEngine.masterVolume >= 1.0f) ? 0.0f : Math.round((SoundEngine.masterVolume + 0.25f) * 100f) / 100f;
            else if (activeTab == 4) { MarshintineBraes.emissiveTextures = !MarshintineBraes.emissiveTextures; MarshintineLagometer.enabled = !MarshintineLagometer.enabled; if (onRebuildAll != null) onRebuildAll.run(); } else mouseSensitivity = (mouseSensitivity >= 0.24f) ? 0.06f : Math.round((mouseSensitivity + 0.03f) * 100f) / 100f;
            return true;
        }
        // Done button
        if (mx >= cx - 100 && mx <= cx + 100 && my >= py0 + 262 && my <= py0 + 296) {
            open = false; return true;
        }
        return true;
    }

    public static void render(BetaMenuSystem ui, int w, int h) {
        if (!open) return;
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.06f, 0.05f, 0.09f, 0.85f);
        glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();

        int cx = w / 2, px0 = cx - 230, py0 = h / 2 - 155;
        glColor3f(0.13f, 0.10f, 0.17f);
        glBegin(GL_QUADS); glVertex2f(px0, py0); glVertex2f(px0 + 460, py0); glVertex2f(px0 + 460, py0 + 310); glVertex2f(px0, py0 + 310); glEnd();
        glColor3f(0.96f, 0.45f, 0.71f); glLineWidth(2.0f);
        glBegin(GL_LINE_LOOP); glVertex2f(px0, py0); glVertex2f(px0 + 460, py0); glVertex2f(px0 + 460, py0 + 310); glVertex2f(px0, py0 + 310); glEnd();

        ui.drawText(px0 + 16, py0 + 12, "FAST LANE VIDEO OPTIONS", 1.8f, 0.96f, 0.45f, 0.71f);

        // Tabs
        for (int t = 0; t < TABS.length; t++) {
            int tx = px0 + 12 + t * 110;
            boolean sel = (activeTab == t);
            glDisable(GL_TEXTURE_2D);
            glColor3f(sel ? 0.96f : 0.20f, sel ? 0.45f : 0.16f, sel ? 0.71f : 0.26f);
            glBegin(GL_QUADS); glVertex2f(tx, py0 + 38); glVertex2f(tx + 104, py0 + 38); glVertex2f(tx + 104, py0 + 64); glVertex2f(tx, py0 + 64); glEnd();
            ui.drawText(tx + 8, py0 + 45, TABS[t], 1.25f, sel ? 0.08f : 0.95f, sel ? 0.06f : 0.92f, sel ? 0.10f : 0.96f);
        }

        String row1 = switch (activeTab) {
            case 0 -> "RENDER DISTANCE: " + MarshintineRenderTuning.renderDistance + " CHUNKS";
            case 1 -> "CONTINUITY CONNECTED TEXTURES: " + (ContinuityCtm.enabled ? "ON" : "OFF");
            case 2 -> "VIEW CULLING: " + (MarshintineRenderTuning.frustumCulling ? "ON" : "OFF");
            case 3 -> "FPS BADGE: " + (MarshintineRenderTuning.showFpsHud ? "ON" : "OFF"); default -> "GRASSY BRAES: " + (MarshintineBraes.betterGrass ? "ON" : "OFF");
        };
        String row2 = switch (activeTab) {
            case 0 -> "HIGHLAND ATMOSPHERIC FOG: " + (MarshintineRenderTuning.fogEnabled ? "ON" : "OFF");
            case 1 -> "WEATHER RAIN & SNOW PARTICLES: " + (MarshintineRenderTuning.weatherParticles ? "ON" : "OFF");
            case 2 -> "SMOOTH SCROLLING REFURBISHED: " + (SmoothScrollMath.enabled ? "ON" : "OFF");
            case 3 -> "VIEW BETTERSTATS SUMMARY (L)"; default -> "BETTER SNOW & SMART LEAVES: " + (MarshintineBraes.betterSnow ? "ON" : "OFF");
        };
        drawOptionBar(ui, px0 + 20, py0 + 80, 420, 34, row1);
        drawOptionBar(ui, px0 + 20, py0 + 124, 420, 34, row2);
                String row3 = (activeTab == 0) ? ("MASTER AUDIO VOLUME: " + Math.round(SoundEngine.masterVolume * 100) + "%") : (activeTab == 4 ? ("EMISSIVE ORES & LAGOMETER: " + (MarshintineBraes.emissiveTextures ? "ON" : "OFF")) : ("MOUSE SENSITIVITY: " + Math.round(mouseSensitivity * 1000) + "%"));
        drawOptionBar(ui, px0 + 20, py0 + 168, 420, 34, row3);
        ui.drawText(px0 + 24, py0 + 214, "CULLED CHUNKS THIS FRAME: " + MarshintineRenderTuning.culledChunksThisFrame + "  [F1: HIDE HUD]", 1.3f, 0.52f, 0.92f, 0.72f);

        drawOptionBar(ui, cx - 100, py0 + 262, 200, 34, "DONE");
    }

    private static void drawOptionBar(BetaMenuSystem ui, int x, int y, int w, int h, String label) {
        glDisable(GL_TEXTURE_2D); glColor3f(0.19f, 0.15f, 0.25f);
        glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
        glColor3f(0.96f, 0.45f, 0.71f);
        glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
        ui.drawText(x + 12, y + 10, label, 1.4f, 0.99f, 0.97f, 0.98f);
    }
}