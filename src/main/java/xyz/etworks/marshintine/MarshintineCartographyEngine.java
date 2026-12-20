package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineCartographyEngine {

    public static class SurveyPin {
        public final String label;
        public final double x, z;
        public final float r, g, b;

        public SurveyPin(String label, double x, double z, float r, float g, float b) {
            this.label = label;
            this.x = x; this.z = z;
            this.r = r; this.g = g; this.b = b;
        }
    }

    public static boolean atlasOpen = false;
    public static final List<SurveyPin> PINS = new CopyOnWriteArrayList<>();

    public static void reset() {
        atlasOpen = false;
        PINS.clear();
    }

    public static void toggleAtlas() {
        atlasOpen = !atlasOpen;
    }

    public static String addSurveyPin(String name, double x, double z) {
        String label = (name == null || name.trim().isEmpty()) ? ("Highland Cairn #" + (PINS.size() + 1)) : name.trim();
        PINS.add(new SurveyPin(label, x, z, 0.96f, 0.45f, 0.71f));
        return "[CARTOGRAPHY] PINNED '" + label.toUpperCase() + "' AT (" + (int) Math.floor(x) + ", " + (int) Math.floor(z) + ")";
    }

    public static void renderAtlasOverlay2D(InfiniteChunkWorld world, int winW, int winH, double px, double pz, float yawDeg, int heldItemId) {
        boolean showMini = (heldItemId == 78); // Compass (78) shows corner mini-survey automatically
        if (!atlasOpen && !showMini || world == null) return;

        float mapSize = atlasOpen ? Math.min(winW, winH) * 0.56f : 148f;
        float mapX = atlasOpen ? (winW - mapSize) * 0.5f : (winW - mapSize - 16f);
        float mapY = atlasOpen ? (winH - mapSize) * 0.5f : 16f;
        int gridCells = atlasOpen ? 48 : 32;
        int stepBlocks = 2; // 2 blocks per pixel -> covers up to 96x96 blocks

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // E_DX Slate frame & Rose border
        drawRect(mapX - 4f, mapY - 4f, mapSize + 8f, mapSize + 8f, 0.11f, 0.09f, 0.14f, 0.92f);
        drawBorder(mapX - 4f, mapY - 4f, mapSize + 8f, mapSize + 8f, 0.96f, 0.45f, 0.71f, 0.95f);

        float cellPx = mapSize / gridCells;
        int centerWX = (int) Math.floor(px);
        int centerWZ = (int) Math.floor(pz);
        int halfSpan = (gridCells * stepBlocks) / 2;

        glBegin(GL_QUADS);
        for (int gz = 0; gz < gridCells; gz++) {
            for (int gx = 0; gx < gridCells; gx++) {
                int wx = centerWX - halfSpan + gx * stepBlocks;
                int wz = centerWZ - halfSpan + gz * stepBlocks;

                int topY = 62;
                byte topBlock = 1;
                for (int y = 112; y >= 48; y -= 2) {
                    byte b = world.getBlock(wx, y, wz);
                    if (b != 0 && b != 100 && b != 101) {
                        topY = y;
                        topBlock = b;
                        break;
                    }
                }

                float shade = Math.max(0.65f, Math.min(1.30f, 0.75f + (topY - 60) * 0.015f));
                float r = 0.34f * shade, g = 0.62f * shade, b = 0.36f * shade;

                if (topBlock == 6) { r = 0.22f; g = 0.48f; b = 0.86f; }       // Loch Water
                else if (topBlock == 45 || topBlock == 32) { r = 0.88f; g = 0.92f; b = 0.98f; } // Snow / Ice
                else if (topBlock == 3 || topBlock == 66) { r = 0.48f * shade; g = 0.48f * shade; b = 0.54f * shade; } // Stone / Slate
                else if (topBlock == 97 || topBlock == 7) { r = 0.94f; g = 0.46f; b = 0.72f; } // Cherry Grove / Rose Crystal

                float x0 = mapX + gx * cellPx;
                float y0 = mapY + gz * cellPx;
                glColor4f(Math.min(1f, r), Math.min(1f, g), Math.min(1f, b), 0.95f);
                glVertex2f(x0, y0);
                glVertex2f(x0 + cellPx, y0);
                glVertex2f(x0 + cellPx, y0 + cellPx);
                glVertex2f(x0, y0 + cellPx);
            }
        }
        glEnd();

        // Plot Attuned Waystones (Cyan-Rose diamonds) & Custom Survey Pins (Rose squares)
        for (MarshintineWaystoneEngine.Waystone w : MarshintineWaystoneEngine.WAYSTONES) {
            plotWorldMarker(w.x, w.z, centerWX, centerWZ, halfSpan, mapX, mapY, mapSize, 0.42f, 0.92f, 0.98f);
        }
        for (SurveyPin p : PINS) {
            plotWorldMarker(p.x, p.z, centerWX, centerWZ, halfSpan, mapX, mapY, mapSize, p.r, p.g, p.b);
        }

        // Player heading pointer in center
        float cx = mapX + mapSize * 0.5f;
        float cy = mapY + mapSize * 0.5f;
        double rad = Math.toRadians(yawDeg);
        float tipX = cx + (float) (-Math.sin(rad) * 7.0);
        float tipY = cy + (float) (Math.cos(rad) * 7.0);
        drawRect(cx - 2.5f, cy - 2.5f, 5f, 5f, 1.0f, 1.0f, 1.0f, 1.0f);
        drawRect(tipX - 2f, tipY - 2f, 4f, 4f, 0.96f, 0.45f, 0.71f, 1.0f);

        glEnable(GL_TEXTURE_2D);
    }

    private static void plotWorldMarker(double wx, double wz, int cX, int cZ, int halfSpan, float mapX, float mapY, float mapSize, float r, float g, float b) {
        double nx = (wx - (cX - halfSpan)) / (halfSpan * 2.0);
        double nz = (wz - (cZ - halfSpan)) / (halfSpan * 2.0);
        if (nx < 0.0 || nx > 1.0 || nz < 0.0 || nz > 1.0) return;
        float sx = mapX + (float) (nx * mapSize);
        float sy = mapY + (float) (nz * mapSize);
        drawRect(sx - 3f, sy - 3f, 6f, 6f, r, g, b, 1.0f);
    }

    private static void drawRect(float x, float y, float w, float h, float r, float g, float b, float a) {
        glColor4f(r, g, b, a);
        glBegin(GL_QUADS);
        glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h);
        glEnd();
    }

    private static void drawBorder(float x, float y, float w, float h, float r, float g, float b, float a) {
        glLineWidth(2.0f);
        glColor4f(r, g, b, a);
        glBegin(GL_LINE_LOOP);
        glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h);
        glEnd();
    }
}