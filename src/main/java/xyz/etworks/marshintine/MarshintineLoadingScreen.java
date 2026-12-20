package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public class MarshintineLoadingScreen {

    public static boolean active = false;
    public static String statusText = "GENERATING HIGHLAND TERRAIN...";
    private static final List<int[]> CHUNK_QUEUE = new ArrayList<>();
    private static final List<int[]> MESH_QUEUE = new ArrayList<>();
    private static int totalSteps = 1;
    private static int simTicksRemaining = 0;

    public static void startForSpawn(int centerCx, int centerCz, int radius) {
        CHUNK_QUEUE.clear();
        MESH_QUEUE.clear();

        // Stage 1: Spiral chunk generation queue. One ring wider than the pre-meshed square so every
        // pre-meshed chunk sees its real neighbours (correct border faces on the first frame).
        for (int r = 0; r <= radius + 1; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        CHUNK_QUEUE.add(new int[]{centerCx + dx, centerCz + dz});
                    }
                }
            }
        }

        // Stage 2: Pre-mesh immediate 3x3 chunks around spawn so Frame 1 renders 100% solid terrain
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                MESH_QUEUE.add(new int[]{centerCx + dx, centerCz + dz});
            }
        }

        // Stage 3: 10 pre-join world simulation ticks (wildlife, weather, village & ecosystem warm-up)
        simTicksRemaining = 2;
        totalSteps = Math.max(1, CHUNK_QUEUE.size() + MESH_QUEUE.size() + simTicksRemaining);
        statusText = "PREPARING SPAWN AREA (0%)...";
        active = true;
    }

    public static boolean stepAndRender(InfiniteChunkWorld world, BetaMenuSystem menu, double px, double py, double pz, java.util.function.Consumer<InfiniteChunkWorld.Chunk> meshBuilder, int w, int h) {
        if (!active) return false;

        if (!CHUNK_QUEUE.isEmpty()) {
            statusText = "GENERATING HIGHLAND TERRAIN & CAVES...";
            int batch = Math.min(8, CHUNK_QUEUE.size()); java.util.List<int[]> slice = new java.util.ArrayList<>(CHUNK_QUEUE.subList(0, batch)); CHUNK_QUEUE.subList(0, batch).clear(); slice.parallelStream().forEach(c -> { if (world != null) world.getOrCreateChunk(c[0], c[1]); });
        } else if (!MESH_QUEUE.isEmpty()) {
            statusText = "PRE-MESHING SPAWN VALLEY...";
            for (int i = 0; i < 4 && !MESH_QUEUE.isEmpty(); i++) {
                int[] m = MESH_QUEUE.remove(0);
                if (world != null && meshBuilder != null) {
                    InfiniteChunkWorld.Chunk ch = world.chunks.get(InfiniteChunkWorld.key(m[0], m[1]));
                    if (ch != null && ch.dirty) {
                        meshBuilder.accept(ch);
                    }
                }
            }
        } else if (simTicksRemaining > 0) {
            statusText = "SIMULATING HIGHLAND ECOSYSTEM & WILDLIFE...";
            simTicksRemaining--;
            if (world != null) {
                if (RbiScriptDatapackEngine.mobSpawning) {
                    HorizonWildlifeSystem.tick(world, px, py, pz, 0.25f);
                }
                HighlandWeatherEngine.tick(0.25f, px, py, pz);
                MarshintineForagingEngine.tick(0.25f, world);
                MarshintineFarmingEngine.tick(0.25f, world);
            }
        }

        int remaining = CHUNK_QUEUE.size() + MESH_QUEUE.size() + simTicksRemaining;
        int done = Math.max(0, totalSteps - remaining);
        float pct = Math.min(1.0f, (float) done / (float) totalSteps);

        glDisable(GL_TEXTURE_2D);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        glColor4f(0.09f, 0.07f, 0.12f, 1.0f);
        glBegin(GL_QUADS);
        glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h);
        glEnd();

        int cx = w / 2, cy = h / 2;
        int barW = 400, barH = 22;

        glColor3f(0.18f, 0.14f, 0.23f);
        glBegin(GL_QUADS);
        glVertex2f(cx - barW / 2f, cy); glVertex2f(cx + barW / 2f, cy);
        glVertex2f(cx + barW / 2f, cy + barH); glVertex2f(cx - barW / 2f, cy + barH);
        glEnd();

        glColor3f(0.96f, 0.45f, 0.71f);
        glBegin(GL_QUADS);
        glVertex2f(cx - barW / 2f + 2, cy + 2);
        glVertex2f(cx - barW / 2f + 2 + (barW - 4) * pct, cy + 2);
        glVertex2f(cx - barW / 2f + 2 + (barW - 4) * pct, cy + barH - 2);
        glVertex2f(cx - barW / 2f + 2, cy + barH - 2);
        glEnd();

        if (menu != null) {
            menu.drawCentered(cx, cy - 62, "PREPARING SPAWN AREA", 2.4f, 0.96f, 0.45f, 0.71f);
            menu.drawCentered(cx, cy - 28, statusText, 1.5f, 0.85f, 0.82f, 0.90f);
            menu.drawCentered(cx, cy + 36, (int)(pct * 100) + "% COMPLETE", 1.6f, 0.99f, 0.97f, 0.98f);
        }

        if (remaining <= 0) {
            active = false;
        }
        return true;
    }
}