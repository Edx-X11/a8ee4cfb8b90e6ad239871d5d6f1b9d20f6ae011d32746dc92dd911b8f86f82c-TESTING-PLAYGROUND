package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

public final class BetterF3Overlay {
    public static void render(BetaMenuSystem ui, int w, int h, int fps, double px, double py, double pz, float yaw, float pitch, long seed, String realmName, int loadedChunks, int[] targetBlock, int targetId, boolean chunkBorders) {
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Left Column: [MARSHINTINE], [PLAYER & REALM], [SOUND PHYSICS]
        drawCard(10, 10, 355, 62, 0.96f, 0.45f, 0.71f);
        ui.drawText(18, 16, "[MARSHINTINE] " + MarshintineVersion.UPPER + " (" + fps + " FPS)", 1.7f, 0.96f, 0.45f, 0.71f);
        ui.drawText(18, 36, "REALM: " + realmName.toUpperCase(), 1.5f, 0.99f, 0.97f, 0.98f);
        int stratum = MarshintineDeepStrata.tier((int) Math.floor(py));   /* v0.1.175: below Y -100 the stratum is what you are in */
        ui.drawText(18, 52, (stratum > 0 ? "STRATUM: " + MarshintineDeepStrata.tierName(stratum) : "BIOME: " + BiomeProvider.getBiomeAt(seed, (int)Math.floor(px), (int)Math.floor(pz)).displayName), 1.4f, 0.52f, 0.92f, 0.72f);

        int cx = Math.floorDiv((int) Math.floor(px), 16), cz = Math.floorDiv((int) Math.floor(pz), 16);
        String facing = getCardinal(yaw);
        drawCard(10, 80, 355, 78, 0.38f, 0.85f, 0.96f);
        ui.drawText(18, 86, "[PLAYER & LOCATION]", 1.6f, 0.38f, 0.85f, 0.96f);
        ui.drawText(18, 105, String.format("XYZ: %.2f / %.2f / %.2f", px, py, pz), 1.5f, 0.99f, 0.97f, 0.98f);
        ui.drawText(18, 122, "CHUNK: " + cx + ", " + cz + " (" + Math.floorMod((int) Math.floor(px), 16) + ", " + Math.floorMod((int) Math.floor(pz), 16) + ")", 1.4f, 0.78f, 0.92f, 0.98f);
        ui.drawText(18, 139, String.format("FACING: %s (YAW %.1f / PITCH %.1f)", facing, yaw, pitch), 1.4f, 0.72f, 0.65f, 0.77f);

        SoundPhysicsEngine.AcousticEnv env = SoundEngine.currentEnv;
        drawCard(10, 166, 355, 62, 0.68f, 0.92f, 0.52f);
        ui.drawText(18, 172, "[SOUND PHYSICS ACOUSTICS]", 1.6f, 0.68f, 0.92f, 0.52f);
        ui.drawText(18, 191, String.format("OCCLUSION: %.0f%%   REVERB: %.0f%%", env.occlusion * 100f, env.reverbGain * 100f), 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(18, 208, String.format("ECHO DELAY: %.1f MS", env.reverbDelay), 1.4f, 0.78f, 0.95f, 0.72f);

        // Right Column: [SYSTEM & MEMORY], [TARGETED BLOCK]
        long maxMb = Runtime.getRuntime().maxMemory() / (1024 * 1024);
        long usedMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024);
        int rx = w - 335;
        drawCard(rx, 10, 325, 78, 0.98f, 0.75f, 0.35f);
        ui.drawText(rx + 8, 16, "[SYSTEM & CHUNKS]", 1.6f, 0.98f, 0.75f, 0.35f);
        ui.drawText(rx + 8, 35, "JAVA: " + System.getProperty("java.version") + " (64-BIT)", 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(rx + 8, 52, "MEM: " + usedMb + "MB / " + maxMb + "MB (" + (usedMb * 100 / Math.max(1, maxMb)) + "%)", 1.4f, 0.99f, 0.88f, 0.68f);
        ui.drawText(rx + 8, 69, "CHUNKS: " + loadedChunks + " IN " + MarshintineChunkStream.loaded + " OUT " + MarshintineChunkStream.evicted + "  F3+G: " + (chunkBorders ? "ON" : "OFF"), 1.3f, 0.72f, 0.65f, 0.77f);

        if (targetBlock != null && targetId != 0) {
            drawCard(rx, 96, 325, 79, 0.96f, 0.45f, 0.71f);
            ui.drawText(rx + 8, 102, "[TARGETED BLOCK]", 1.6f, 0.96f, 0.45f, 0.71f);
            ui.drawText(rx + 8, 121, BetaMenuSystem.blockFullName(targetId) + " (ID: " + targetId + ")", 1.4f, 0.99f, 0.97f, 0.98f);
            ui.drawText(rx + 8, 138, idName(targetId).toUpperCase(), 1.3f, 0.78f, 0.72f, 0.86f);   /* v0.1.173 the name commands and data packs use */
            ui.drawText(rx + 8, 155, "POS: " + targetBlock[0] + ", " + targetBlock[1] + ", " + targetBlock[2], 1.4f, 0.96f, 0.65f, 0.82f);
        }
    }

    /** v0.1.173: the namespaced name of a block identity (legacy ids by their plain name). */
    static String idName(int id) {
        if (id > 255) return MarshintineBlockNames.nameOf(id, 0);
        return MarshintineBlockNames.nameOf(id & 0xFF, 0);
    }

    private static String getCardinal(float yaw) {
        int dir = Math.floorMod((int) Math.round(yaw / 90.0), 4);
        return switch (dir) { case 0 -> "NORTH (-Z)"; case 1 -> "EAST (+X)"; case 2 -> "SOUTH (+Z)"; default -> "WEST (-X)"; };
    }

    private static void drawCard(int x, int y, int w, int h, float r, float g, float b) {
        glColor4f(0.08f, 0.06f, 0.10f, 0.76f);
        glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
        glColor3f(r, g, b); glLineWidth(1.5f);
        glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }
}