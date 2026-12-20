package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public class MarshintineVillagerHudOverlay {

    public static void renderNpcProximityBadge2D(int winW, int winH, double px, double py, double pz) {
        MarshintineVillagerEntity.Villager nearest = null;
        double bestSq = 5.5 * 5.5;

        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            double dx = v.x - px, dy = (v.y + 1.0) - (py + 1.5), dz = v.z - pz;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < bestSq) { bestSq = dSq; nearest = v; }
        }
        if (nearest == null) return;

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        float bw = 180f, bh = 18f;
        float bx = (winW - bw) * 0.5f;
        float by = 18f;

        // Slate card + Profession accent bar + Village Renown fill
        glColor4f(0.11f, 0.09f, 0.14f, 0.88f);
        glBegin(GL_QUADS);
        glVertex2f(bx, by); glVertex2f(bx + bw, by); glVertex2f(bx + bw, by + bh); glVertex2f(bx, by + bh);
        glEnd();

        glColor4f(nearest.profession.r, nearest.profession.g, nearest.profession.b, 0.95f);
        glBegin(GL_QUADS);
        glVertex2f(bx, by); glVertex2f(bx + 6f, by); glVertex2f(bx + 6f, by + bh); glVertex2f(bx, by + bh);
        glEnd();

        float renownFrac = Math.max(0.05f, Math.min(1.0f, (MarshintineVillagerReputation.renownScore + 20) / 120.0f));
        glColor4f(0.96f, 0.45f, 0.71f, 0.90f);
        glBegin(GL_QUADS);
        glVertex2f(bx + 10f, by + bh - 5f);
        glVertex2f(bx + 10f + (bw - 16f) * renownFrac, by + bh - 5f);
        glVertex2f(bx + 10f + (bw - 16f) * renownFrac, by + bh - 2f);
        glVertex2f(bx + 10f, by + bh - 2f);
        glEnd();

        glEnable(GL_TEXTURE_2D);
    }
}