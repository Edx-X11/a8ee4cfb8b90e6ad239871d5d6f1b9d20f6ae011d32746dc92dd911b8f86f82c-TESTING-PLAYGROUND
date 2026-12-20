package xyz.etworks.marshintine;

import java.util.*;
import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Mesh helpers for the v0.1.13+ tests: blocks set at Y 105 in open air in chunk (500, 500). */
public class V0113Mesh {
    static InfiniteChunkWorld w;
    static final int BX = 8000, BZ = 8000, Y = 105;

    /** blocks: {x, z, id[, meta[, dy]]}. */
    static MarshintineMeshBuilder.MeshData build(int[][] blocks) {
        if (w == null) {
            w = new InfiniteChunkWorld(); w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 12345L));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.getOrCreateChunk(500 + dx, 500 + dz);
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            Chunk c = w.chunks.get(key(500 + dx, 500 + dz));
            for (int y = 60; y <= 140; y++) for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) { c.set(i, y, k, (byte) (y == 100 ? 3 : 0)); c.setMeta(i, y, k, 0); }
        }
        for (int[] b : blocks) {
            int dy = b.length > 4 ? b[4] : 0;
            w.setBlock(BX + b[0], Y + dy, BZ + b[1], (byte) b[2]);
            if (b.length > 3 && b[3] != 0) w.setMeta(BX + b[0], Y + dy, BZ + b[1], b[3]);
        }
        return MarshintineMeshBuilder.build(MarshintineMeshBuilder.captureSnapshot(w, w.chunks.get(key(500, 500)), 12345L, 0, 70, 0, 0, 0f, true), 1);
    }

    /** {minX, minY, minZ, maxX, maxY, maxZ, vertices} of the vertices in cell (x, z) at Y 105 (opaque and see-through). */
    static float[] bounds(int[][] blocks, int x, int z) {
        MarshintineMeshBuilder.MeshData m = build(blocks);
        float[] r = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, 0};
        for (float[] v : new float[][]{m.opaque, m.translucent}) {
            int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
            for (int i = 0; i + F <= v.length; i += F) {
                float vx = v[i] - BX - x, vy = v[i + 1] - Y, vz = v[i + 2] - BZ - z;
                if (vx >= -0.01 && vx <= 1.01 && vz >= -0.01 && vz <= 1.01 && vy > -0.01 && vy <= 1.5) {
                    r[6]++; r[0] = Math.min(r[0], vx); r[1] = Math.min(r[1], vy); r[2] = Math.min(r[2], vz); r[3] = Math.max(r[3], vx); r[4] = Math.max(r[4], vy); r[5] = Math.max(r[5], vz);
                }
            }
        }
        return r;
    }

    /** Highest tile row used by the vertices of each block's cell. */
    static float[] tileRows(int[][] blocks) {
        MarshintineMeshBuilder.MeshData m = build(blocks);
        float[] out = new float[blocks.length];
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int b = 0; b < blocks.length; b++) {
            float best = -1;
            for (float[] v : new float[][]{m.opaque, m.translucent}) for (int i = 0; i + F <= v.length; i += F) {
                float vx = v[i] - BX - blocks[b][0], vy = v[i + 1] - Y, vz = v[i + 2] - BZ - blocks[b][1];
                if (vx >= -0.01 && vx <= 1.01 && vz >= -0.01 && vz <= 1.01 && vy >= -0.01 && vy <= 1.01) best = Math.max(best, v[i + 9]);
            }
            out[b] = best;
        }
        return out;
    }

    /** {opaque vertices, see-through vertices}. */
    static int[] passes(int[][] blocks) {
        MarshintineMeshBuilder.MeshData m = build(blocks);
        return new int[]{m.opaqueVertices, m.translucentVertices};
    }

    /** Colour (r, g, b) of the top face of the block in cell (x, z) at Y 105, or null. */
    static float[] topColour(int[][] blocks, int x, int z) {
        MarshintineMeshBuilder.MeshData m = build(blocks);
        int F = MarshintineMeshBuilder.FLOATS_PER_VERTEX;
        for (int i = 0; i + F <= m.opaque.length; i += F) {
            float vx = m.opaque[i] - BX, vy = m.opaque[i + 1] - Y, vz = m.opaque[i + 2] - BZ;
            if (Math.abs(vy - 1) < 1e-3 && vx >= x - 0.01 && vx <= x + 1.01 && vz >= z - 0.01 && vz <= z + 1.01) return new float[]{m.opaque[i + 5], m.opaque[i + 6], m.opaque[i + 7]};
        }
        return null;
    }
}
