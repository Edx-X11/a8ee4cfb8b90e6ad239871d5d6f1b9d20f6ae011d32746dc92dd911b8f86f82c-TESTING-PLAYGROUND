package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.196 Field Notes, the F3 screen (was BetterF3Overlay). Four pages, cycled with F3+P or chosen in RBIFlickers:
 * OVERVIEW (where you are and what you look at), WORLD (time, weather, season, the life around you), PERFORMANCE (frame
 * times, memory, the chunk stream) and PROFILER (the frame wheel: a pie of where each frame's time goes).
 */
public final class MarshintineFieldNotes {
    public static final String[] PAGES = {"OVERVIEW", "WORLD", "PERFORMANCE", "PROFILER"};
    /** The frame's stages in milliseconds, smoothed: world terrain, water and glass, entities and effects, the HUD and menus, everything else. */
    public static final String[] STAGES = {"TERRAIN", "WATER AND GLASS", "ENTITIES AND EFFECTS", "HUD AND MENUS", "WAITING AND OTHER"};
    static final float[][] STAGE_RGB = {{0.52f, 0.86f, 0.46f}, {0.38f, 0.72f, 0.98f}, {0.98f, 0.62f, 0.30f}, {0.96f, 0.45f, 0.71f}, {0.62f, 0.60f, 0.66f}};
    public static final float[] stageMs = new float[5];
    static final float[] frameHist = new float[120], memHist = new float[120];
    static int histAt;
    static long lastStamp;

    /** Called once a frame with the frame's stage clock times (System.nanoTime). */
    public static void stages(long start, long terrain, long water, long ents, long end) {
        float frame = lastStamp == 0 ? (end - start) / 1e6f : (end - lastStamp) / 1e6f;
        lastStamp = end;
        float[] now = {(terrain - start) / 1e6f, (water - terrain) / 1e6f, (ents - water) / 1e6f, (end - ents) / 1e6f, 0f};
        now[4] = Math.max(0f, frame - now[0] - now[1] - now[2] - now[3]);
        for (int i = 0; i < 5; i++) stageMs[i] = stageMs[i] == 0 ? Math.max(0f, now[i]) : stageMs[i] * 0.9f + Math.max(0f, now[i]) * 0.1f;
        Runtime rt = Runtime.getRuntime();
        frameHist[histAt] = frame; memHist[histAt] = (rt.totalMemory() - rt.freeMemory()) / (float) Math.max(1, rt.maxMemory());
        histAt = (histAt + 1) % frameHist.length;
    }

    /** Each stage's share of the frame (sums to 1). */
    public static float[] shares() {
        float sum = 0; for (float v : stageMs) sum += v;
        float[] s = new float[5]; for (int i = 0; i < 5; i++) s[i] = sum <= 0 ? 0.2f : stageMs[i] / sum;
        return s;
    }

    public static void cycle() { GameOptions.fieldNotesPage = (GameOptions.fieldNotesPage + 1) % PAGES.length; }

    public static void render(BetaMenuSystem ui, MarshintineGameApp app, int w, int h, int fps, double px, double py, double pz, float yaw, float pitch, long seed, String realmName, int loadedChunks, int[] targetBlock, int targetId, boolean chunkBorders) {
        int page = Math.floorMod(GameOptions.fieldNotesPage, PAGES.length);
        if (page == 0) overview(ui, w, h, fps, px, py, pz, yaw, pitch, seed, realmName, loadedChunks, targetBlock, targetId, chunkBorders);
        else { glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            drawCard(10, 10, 390, 30, 0.96f, 0.45f, 0.71f);
            ui.drawText(18, 17, "[FIELD NOTES] " + MarshintineVersion.UPPER + " (" + fps + " FPS)", 1.6f, 0.96f, 0.45f, 0.71f);
            if (page == 1) world(ui, app, w, px, py, pz);
            else if (page == 2) performance(ui, w, fps, loadedChunks);
            else profiler(ui, w, h); }
        glDisable(GL_TEXTURE_2D);
        ui.drawText(10, h - 22, "PAGE " + (page + 1) + "/" + PAGES.length + ": " + PAGES[page] + "   F3+P NEXT PAGE   F3+G CHUNK BORDERS", 1.2f, 0.72f, 0.65f, 0.77f);
    }

    static void overview(BetaMenuSystem ui, int w, int h, int fps, double px, double py, double pz, float yaw, float pitch, long seed, String realmName, int loadedChunks, int[] targetBlock, int targetId, boolean chunkBorders) {
        glDisable(GL_DEPTH_TEST); glDisable(GL_FOG); glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        /* left column: Marshintine, player and realm, sound physics */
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

        /* right column: system and chunks, the targeted block */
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

    static void world(BetaMenuSystem ui, MarshintineGameApp app, int w, double px, double py, double pz) {
        int days = (int) Math.floor(app.worldTicks / MarshintineDayCycle.TICKS_PER_DAY) + 1;
        int tod = (int) Math.floorMod((long) app.worldTicks, (long) MarshintineDayCycle.TICKS_PER_DAY);
        int hour = (tod / 1000 + 6) % 24, minute = (tod % 1000) * 60 / 1000;   /* tick 0 is six in the morning */
        drawCard(10, 48, 355, 96, 0.98f, 0.82f, 0.40f);
        ui.drawText(18, 54, "[TIME AND SKY]", 1.6f, 0.98f, 0.82f, 0.40f);
        ui.drawText(18, 73, String.format("DAY %d, %02d:%02d (%s)", days, hour, minute, MarshintineDayCycle.partOfDay(app.worldTicks)), 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(18, 90, "WEATHER: " + app.weather.current.name() + "   SEASON: " + app.season().name(), 1.4f, 0.78f, 0.92f, 0.98f);
        ui.drawText(18, 107, "MOON AND SUN PHASE: " + String.format("%.2f", app.worldTime), 1.3f, 0.72f, 0.65f, 0.77f);
        ui.drawText(18, 124, "RAINBOW: " + (MarshintineRainbow.strength() > 0.01f ? "OUT" : "NONE") + "   ROOF OVERHEAD: " + (MarshintineRainAudio.roof > 0.5f ? "YES" : "NO"), 1.3f, 0.72f, 0.65f, 0.77f);
        int near = 0, hostile = 0, tame = 0;
        for (MarshintineGameApp.MobEntity m : app.mobs) { double dx = m.x - px, dz = m.z - pz; if (dx * dx + dz * dz > 64 * 64) continue; near++; if (MarshintineHostiles.isHostile(m.kind) && !MarshintineHostiles.isHarmless(m.kind)) hostile++; if (m.tamed) tame++; }
        drawCard(10, 152, 355, 78, 0.52f, 0.92f, 0.72f);
        ui.drawText(18, 158, "[LIFE NEARBY (64 BLOCKS)]", 1.6f, 0.52f, 0.92f, 0.72f);
        ui.drawText(18, 177, "CREATURES: " + near + "   HOSTILE: " + hostile + "   TAME: " + tame, 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(18, 194, "ALL LOADED: " + app.mobs.size() + "   LANTERNS: " + MarshintineSwingLanterns.count() + "   SPANS: " + MarshintineRopes.SPANS.size() + "   LITTLE LIVES: " + (GameOptions.littleLives ? "ON" : "OFF"), 1.3f, 0.78f, 0.95f, 0.72f);
        ui.drawText(18, 211, "WARMTH FROM TEA: " + Math.round(MarshintineCozy.warmLeft) + " S", 1.3f, 0.72f, 0.65f, 0.77f);
        int rx = w - 335;
        int stratum = MarshintineDeepStrata.tier((int) Math.floor(py));
        var biome = BiomeProvider.getBiomeAt(app.activeRealmSeed, (int) Math.floor(px), (int) Math.floor(pz));
        drawCard(rx, 10, 325, 78, 0.38f, 0.85f, 0.96f);
        ui.drawText(rx + 8, 16, "[LAND]", 1.6f, 0.38f, 0.85f, 0.96f);
        ui.drawText(rx + 8, 35, (stratum > 0 ? "STRATUM: " + MarshintineDeepStrata.tierName(stratum) : "BIOME: " + biome.displayName), 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(rx + 8, 52, "SEED: " + app.activeRealmSeed, 1.3f, 0.78f, 0.92f, 0.98f);
        ui.drawText(rx + 8, 69, "DIMENSION Y: " + (int) Math.floor(py) + (py < 0 ? " (UNDER SEA LEVEL)" : ""), 1.3f, 0.72f, 0.65f, 0.77f);
    }

    static void performance(BetaMenuSystem ui, int w, int fps, int loadedChunks) {
        float worst = 0, avg = 0; for (float f : frameHist) { worst = Math.max(worst, f); avg += f; } avg /= frameHist.length;
        Runtime rt = Runtime.getRuntime(); long maxMb = rt.maxMemory() >> 20, usedMb = (rt.totalMemory() - rt.freeMemory()) >> 20;
        drawCard(10, 48, 355, 150, 0.98f, 0.75f, 0.35f);
        ui.drawText(18, 54, "[FRAMES]", 1.6f, 0.98f, 0.75f, 0.35f);
        ui.drawText(18, 73, String.format("%d FPS   AVERAGE %.1f MS   WORST %.1f MS", fps, avg, worst), 1.4f, 0.99f, 0.97f, 0.98f);
        graph(18, 92, 339, 60, frameHist, 50f, 0.98f, 0.75f, 0.35f, 1000f / 60f);
        ui.drawText(18, 158, "RENDER DISTANCE: " + GameOptions.renderDistance + "   VSYNC: " + (GameOptions.vsync ? "ON" : "OFF"), 1.3f, 0.78f, 0.92f, 0.98f);
        ui.drawText(18, 175, "GPU: " + (MarshintineFastLane.gpuName.isEmpty() ? "UNKNOWN" : MarshintineSettingsScreen.shortGpu(MarshintineFastLane.gpuName)), 1.3f, 0.72f, 0.65f, 0.77f);
        int rx = w - 335;
        drawCard(rx, 10, 325, 120, 0.68f, 0.92f, 0.52f);
        ui.drawText(rx + 8, 16, "[MEMORY]", 1.6f, 0.68f, 0.92f, 0.52f);
        ui.drawText(rx + 8, 35, "USED " + usedMb + " MB OF " + maxMb + " MB (" + (usedMb * 100 / Math.max(1, maxMb)) + "%)", 1.4f, 0.99f, 0.97f, 0.98f);
        graph(rx + 8, 54, 309, 50, memHist, 1f, 0.68f, 0.92f, 0.52f, 0.85f);
        ui.drawText(rx + 8, 110, "CPU CORES: " + rt.availableProcessors(), 1.3f, 0.72f, 0.65f, 0.77f);
        drawCard(rx, 138, 325, 62, 0.38f, 0.85f, 0.96f);
        ui.drawText(rx + 8, 144, "[CHUNK STREAM]", 1.6f, 0.38f, 0.85f, 0.96f);
        ui.drawText(rx + 8, 163, "LOADED: " + loadedChunks + "   IN: " + MarshintineChunkStream.loaded + "   OUT: " + MarshintineChunkStream.evicted, 1.4f, 0.99f, 0.97f, 0.98f);
        ui.drawText(rx + 8, 180, "FULL CHUNKS UP TO " + MarshintineFarTerrain.NEAR_CAP + ", FAR TERRAIN BEYOND", 1.3f, 0.72f, 0.65f, 0.77f);
    }

    /** v0.1.197 colours for the wheel's slices, picked by name so a slice keeps its colour as the order changes. */
    static final float[][] WHEEL_RGB = {{0.52f, 0.86f, 0.46f}, {0.38f, 0.72f, 0.98f}, {0.98f, 0.62f, 0.30f}, {0.96f, 0.45f, 0.71f}, {0.98f, 0.86f, 0.36f},
            {0.62f, 0.50f, 0.96f}, {0.36f, 0.90f, 0.84f}, {0.94f, 0.36f, 0.36f}, {0.74f, 0.90f, 0.40f}, {0.90f, 0.64f, 0.88f}};
    static float[] sliceRgb(String name) { if (name.equals("unspecified")) return new float[]{0.55f, 0.53f, 0.60f}; return WHEEL_RGB[Math.floorMod(name.hashCode(), WHEEL_RGB.length)]; }

    /** The frame wheel (v0.1.196, every section listed from v0.1.197): a pie of the open node's children, with a numbered
     *  legend giving each one's milliseconds, its share of the open node and of the whole frame. F3+1..9 opens a slice. */
    static void profiler(BetaMenuSystem ui, int w, int h) {
        MarshintineProfiler.Node node = MarshintineProfiler.current;
        java.util.List<MarshintineProfiler.Slice> sl = MarshintineProfiler.slices(node);
        int r = 105, cx = w - r - 32, cy = Math.max(r + 70, h / 2);
        drawCard(cx - r - 22, cy - r - 52, 2 * r + 44, 2 * r + 78, 0.96f, 0.45f, 0.71f);
        ui.drawText(cx - r - 12, cy - r - 44, "[FRAME WHEEL]", 1.6f, 0.96f, 0.45f, 0.71f);
        ui.drawText(cx - r - 12, cy - r - 26, MarshintineProfiler.crumb(), 1.15f, 0.98f, 0.82f, 0.40f);
        glDisable(GL_TEXTURE_2D);
        float a0 = (float) (-Math.PI / 2);
        for (MarshintineProfiler.Slice s : sl) {   /* the rim first, under the top */
            float a1 = a0 + (float) (s.ofParent() * Math.PI * 2); float[] c = sliceRgb(s.name());
            glColor4f(c[0] * 0.45f, c[1] * 0.45f, c[2] * 0.45f, 0.95f);
            glBegin(GL_QUAD_STRIP);
            int steps = Math.max(2, (int) (s.ofParent() * 96));
            for (int k = 0; k <= steps; k++) { float a = a0 + (a1 - a0) * k / steps; float sy = (float) Math.sin(a); if (sy < 0) sy = 0; glVertex2f(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r * 0.62f); glVertex2f(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r * 0.62f + 12 * (sy > 0 ? 1 : 0)); }
            glEnd(); a0 = a1;
        }
        a0 = (float) (-Math.PI / 2);
        for (MarshintineProfiler.Slice s : sl) {
            float a1 = a0 + (float) (s.ofParent() * Math.PI * 2); float[] c = sliceRgb(s.name());
            glBegin(GL_TRIANGLE_FAN);
            glColor4f(c[0] * 0.75f, c[1] * 0.75f, c[2] * 0.75f, 0.97f); glVertex2f(cx, cy);
            int steps = Math.max(2, (int) (s.ofParent() * 96));
            for (int k = 0; k <= steps; k++) { float a = a0 + (a1 - a0) * k / steps; glColor4f(c[0], c[1], c[2], 0.97f); glVertex2f(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r * 0.62f); }   /* tilted back like a wheel on a table */
            glEnd(); a0 = a1;
        }
        int rows = Math.min(sl.size(), 16), lw = 470, lh = 58 + rows * 18 + 20;
        drawCard(10, 48, lw, lh, 0.96f, 0.45f, 0.71f);
        ui.drawText(18, 54, "[" + node.name.toUpperCase() + "] " + String.format("%.2f MS", node.avgMs) + (node.parent == null ? String.format("   %.0f FPS", 1000.0 / Math.max(0.01, node.avgMs)) : ""), 1.55f, 0.96f, 0.45f, 0.71f);
        ui.drawText(18, 74, "      SECTION                         MS     OF THIS   OF FRAME", 1.15f, 0.72f, 0.65f, 0.77f);
        for (int i = 0; i < rows; i++) {
            MarshintineProfiler.Slice s = sl.get(i); float[] c = sliceRgb(s.name()); int y = 92 + i * 18;
            glDisable(GL_TEXTURE_2D); glColor4f(c[0], c[1], c[2], 1f);
            glBegin(GL_QUADS); glVertex2f(18, y + 2); glVertex2f(28, y + 2); glVertex2f(28, y + 12); glVertex2f(18, y + 12); glEnd();
            boolean opens = s.node() != null && !s.node().kids.isEmpty();
            String key = i < 9 && opens ? "[" + (i + 1) + "]" : "   ";
            String name = s.name().toUpperCase(); if (name.length() > 26) name = name.substring(0, 26);
            ui.drawText(34, y, String.format("%s %-26s %7.2f %8.1f%% %8.1f%%", key, name + (opens ? " >" : ""), s.ms(), s.ofParent() * 100, s.ofFrame() * 100), 1.15f, 0.99f, 0.97f, 0.98f);
        }
        ui.drawText(18, 92 + rows * 18 + 4, "F3+1..9 OPENS A SECTION, F3+0 GOES BACK UP", 1.1f, 0.98f, 0.82f, 0.40f);
    }

    static void graph(int x, int y, int gw, int gh, float[] hist, float max, float r, float g, float b, float line) {
        glDisable(GL_TEXTURE_2D);
        glColor4f(0f, 0f, 0f, 0.35f);
        glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + gw, y); glVertex2f(x + gw, y + gh); glVertex2f(x, y + gh); glEnd();
        float bw = gw / (float) hist.length;
        glBegin(GL_QUADS);
        for (int i = 0; i < hist.length; i++) {
            float v = Math.min(1f, hist[(histAt + i) % hist.length] / max);
            boolean over = hist[(histAt + i) % hist.length] > line;
            glColor4f(over ? 0.96f : r, over ? 0.40f : g, over ? 0.40f : b, 0.9f);
            float x0 = x + i * bw, top = y + gh - v * gh;
            glVertex2f(x0, top); glVertex2f(x0 + bw, top); glVertex2f(x0 + bw, y + gh); glVertex2f(x0, y + gh);
        }
        glEnd();
        float ly = y + gh - Math.min(1f, line / max) * gh;
        glColor4f(1f, 1f, 1f, 0.5f); glBegin(GL_LINES); glVertex2f(x, ly); glVertex2f(x + gw, ly); glEnd();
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