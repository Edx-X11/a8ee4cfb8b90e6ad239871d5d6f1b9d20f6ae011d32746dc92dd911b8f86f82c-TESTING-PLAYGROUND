package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineEquipmentHudAndWardrobe {

    // Renders compact E_DX Rose / Cobalt / Amethyst Bauble & Temper pips on the bottom-left HUD
    public static void renderEquipmentBadges2D(int winW, int winH, int heldItemId) {
        int baubleCount = MarshintineBaublesAndCharms.EQUIPPED.size();
        int temperLvl = MarshintineArmorAndTempering.TEMPER_LEVELS.getOrDefault(heldItemId, 0);
        if (baubleCount == 0 && temperLvl == 0) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        float baseX = 14f;
        float baseY = winH - 36f;

        // Draw up to 7 Bauble diamond pips
        int idx = 0;
        for (MarshintineBaublesAndCharms.BaubleItem b : MarshintineBaublesAndCharms.EQUIPPED.values()) {
            float px = baseX + idx * 14f;
            glColor4f(0.96f, 0.45f, 0.71f, 0.92f);
            glBegin(GL_QUADS);
            glVertex2f(px + 5f, baseY);
            glVertex2f(px + 10f, baseY + 5f);
            glVertex2f(px + 5f, baseY + 10f);
            glVertex2f(px, baseY + 5f);
            glEnd();
            idx++;
        }

        // Draw up to 5 Temper star pips for held tool
        for (int t = 0; t < temperLvl; t++) {
            float tx = baseX + t * 12f;
            float ty = baseY - 14f;
            glColor4f(0.45f, 0.86f, 0.98f, 0.95f);
            glBegin(GL_QUADS);
            glVertex2f(tx, ty);
            glVertex2f(tx + 8f, ty);
            glVertex2f(tx + 8f, ty + 8f);
            glVertex2f(tx, ty + 8f);
            glEnd();
        }
        glEnable(GL_TEXTURE_2D);
    }
}