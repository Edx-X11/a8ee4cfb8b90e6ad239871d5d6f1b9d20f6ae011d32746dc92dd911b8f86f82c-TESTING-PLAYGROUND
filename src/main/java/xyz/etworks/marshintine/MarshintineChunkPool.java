package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;

public final class MarshintineChunkPool {
    private static float pruneTimer = 0f;
    public static int prunedChunksTotal = 0;
    /** v0.1.176: chunks always kept around the player (11 x 16 = 176 blocks, past the 160 blocks farms and fluids reach). */
    public static final int KEEP_MIN = 11;

    // FerriteCore-inspired memory manager: frees OpenGL VBOs/display lists & unmodified chunks far beyond render distance
    public static void tickPrune(InfiniteChunkWorld world, double px, double pz, float dt) {
        if (world == null) return;
        pruneTimer += dt;
        if (pruneTimer < 3.0f) return;
        pruneTimer = 0f;

        int pcx = Math.floorDiv((int) Math.floor(px), 16), pcz = Math.floorDiv((int) Math.floor(pz), 16);
        int keepRadius = Math.max(MarshintineRenderTuning.renderDistance + 4, KEEP_MIN);   /* v0.1.176: never closer than the farms' 160-block reach */
        Iterator<Map.Entry<Long, InfiniteChunkWorld.Chunk>> it = world.chunks.entrySet().iterator();
        while (it.hasNext()) {
            InfiniteChunkWorld.Chunk c = it.next().getValue();
            if (Math.abs(c.cx - pcx) > keepRadius || Math.abs(c.cz - pcz) > keepRadius) {
                boolean hadGpu = c.displayList != 0 || c.vboOpaque != 0 || c.vboWater != 0 || c.vboDeep != 0 || c.vboTranslucent != 0;
                if (c.displayList != 0) {
                    glDeleteLists(c.displayList, 1);
                    c.displayList = 0;
                }
                if (c.vboOpaque != 0) {
                    glDeleteBuffers(c.vboOpaque);
                    c.vboOpaque = 0;
                }
                if (c.vboWater != 0) {
                    glDeleteBuffers(c.vboWater);
                    c.vboWater = 0;
                }
                if (c.vboDeep != 0) {
                    glDeleteBuffers(c.vboDeep);
                    c.vboDeep = 0;
                }
                if (c.vboTranslucent != 0) {
                    glDeleteBuffers(c.vboTranslucent);
                    c.vboTranslucent = 0;
                }
                if (hadGpu) {
                    c.deepVertices = 0;
                    c.hasDeep = false;
                    c.requestedDeep = false;
                    c.meshComplete = false;
                    c.opaqueVertices = 0;
                    c.waterVertices = 0;
                    c.translucentVertices = 0;
                    c.hasMesh = false;
                    c.pendingMesh = null;
                    c.meshRevision++;
                    c.dirty = true;
                }
                /* v0.1.176: changed chunks leave too: saved first and read back when you return (MarshintineChunkStream).
                   A chunk a chunk loader holds stays. */
                if (!MarshintineAstral.covers(world.dimension, c.cx * 16 + 8, c.cz * 16 + 8) && MarshintineChunkStream.evict(world, c)) {
                    MarshintineLightWeave.invalidateChunk(c.cx, c.cz);
                    prunedChunksTotal++;
                }
            }
        }
    }
}
