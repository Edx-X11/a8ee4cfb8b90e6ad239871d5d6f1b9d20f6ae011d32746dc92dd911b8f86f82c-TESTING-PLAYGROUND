package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class BetterStatsTracker {
    public static int blocksMined = 0, blocksPlaced = 0, crystalsHarvested = 0, sheepSheared = 0, timesSlept = 0, itemsEnchanted = 0;
    public static double distanceWalked = 0.0;
    public static boolean statsOpen = false;

    public static void render(BetaMenuSystem ui, int w, int h, String playerName) {
        if (!statsOpen) return;
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.08f, 0.06f, 0.11f, 0.88f);
        glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();

        int cx = w / 2, px0 = cx - 220, py0 = h / 2 - 150;
        glColor3f(0.14f, 0.11f, 0.18f);
        glBegin(GL_QUADS); glVertex2f(px0, py0); glVertex2f(px0 + 440, py0); glVertex2f(px0 + 440, py0 + 300); glVertex2f(px0, py0 + 300); glEnd();
        glColor3f(0.96f, 0.45f, 0.71f); glLineWidth(2.0f);
        glBegin(GL_LINE_LOOP); glVertex2f(px0, py0); glVertex2f(px0 + 440, py0); glVertex2f(px0 + 440, py0 + 300); glVertex2f(px0, py0 + 300); glEnd();

        ui.drawText(px0 + 20, py0 + 16, "BETTERSTATS - " + playerName.toUpperCase(), 2.0f, 0.96f, 0.45f, 0.71f);
        ui.drawText(px0 + 20, py0 + 52, "BLOCKS MINED: " + blocksMined, 1.6f, 0.99f, 0.97f, 0.98f);
        ui.drawText(px0 + 20, py0 + 80, "BLOCKS PLACED: " + blocksPlaced, 1.6f, 0.99f, 0.97f, 0.98f);
        ui.drawText(px0 + 20, py0 + 108, "ROSE CRYSTALS HARVESTED: " + crystalsHarvested, 1.6f, 0.96f, 0.55f, 0.78f);
        ui.drawText(px0 + 20, py0 + 136, String.format("DISTANCE TRAVELED: %.1f M", distanceWalked), 1.6f, 0.38f, 0.85f, 0.96f);
        ui.drawText(px0 + 20, py0 + 164, "HIGHLAND BAAS SHEARED: " + sheepSheared, 1.6f, 0.99f, 0.97f, 0.98f);
        ui.drawText(px0 + 20, py0 + 192, "NIGHTS SLEPT: " + timesSlept + "   ITEMS ENCHANTED: " + itemsEnchanted, 1.6f, 0.68f, 0.92f, 0.52f);
        ui.drawText(px0 + 20, py0 + 264, "PRESS [L] OR [ESC] TO CLOSE", 1.5f, 0.72f, 0.65f, 0.77f);
    }
}