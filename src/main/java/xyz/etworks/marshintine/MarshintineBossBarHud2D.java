package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineBossBarHud2D {

    public static void renderBossHealthBar2D(int winW, int winH, double px, double py, double pz) {
        MarshintineBossEntity.Boss boss = MarshintineBossEntity.getNearestBoss(px, py, pz, 36.0);
        if (boss == null) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        float bw = Math.min(360f, winW * 0.42f);
        float bh = 14f;
        float bx = (winW - bw) * 0.5f;
        float by = 44f;
        float frac = Math.max(0f, Math.min(1f, boss.hp / boss.maxHp));

        // Slate backing
        glColor4f(0.11f, 0.09f, 0.14f, 0.92f);
        glBegin(GL_QUADS);
        glVertex2f(bx - 3f, by - 3f); glVertex2f(bx + bw + 3f, by - 3f);
        glVertex2f(bx + bw + 3f, by + bh + 3f); glVertex2f(bx - 3f, by + bh + 3f);
        glEnd();

        // Boss health fill (E_DX Rose / Crimson Enrage)
        glColor4f(boss.isPhaseTwo() ? 0.98f : boss.kind.r, boss.isPhaseTwo() ? 0.25f : boss.kind.g, boss.kind.b, 0.95f);
        glBegin(GL_QUADS);
        glVertex2f(bx, by); glVertex2f(bx + bw * frac, by);
        glVertex2f(bx + bw * frac, by + bh); glVertex2f(bx, by + bh);
        glEnd();

        glEnable(GL_TEXTURE_2D);
    }
}