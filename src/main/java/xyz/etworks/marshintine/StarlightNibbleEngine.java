package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class StarlightNibbleEngine {
    // FerriteCore + Starlight compact 4-bit nibble storage (one byte per block: sky light high nibble, block light low nibble)
    private static final Map<Long, byte[]> CHUNK_LIGHT = new ConcurrentHashMap<>();
    /** v0.1.18: world Y of row 0 of each chunk's light (its lowest allocated section), so the deep costs nothing. */
    private static final Map<Long, Integer> BASE = new ConcurrentHashMap<>();

    public static void clearAll() { CHUNK_LIGHT.clear(); BASE.clear(); } public static void invalidateChunk(int cx, int cz) {
        CHUNK_LIGHT.remove(InfiniteChunkWorld.key(cx, cz)); BASE.remove(InfiniteChunkWorld.key(cx, cz));
    }

    public static float getLightLevel(InfiniteChunkWorld world, int wx, int wy, int wz) {
        if (world == null || wy < InfiniteChunkWorld.MIN_Y) return 0.14f;
        if (wy >= InfiniteChunkWorld.MAX_Y) return 1.0f;
        int cx = Math.floorDiv(wx, 16), cz = Math.floorDiv(wz, 16);
        long k = InfiniteChunkWorld.key(cx, cz);
        byte[] nibbles = CHUNK_LIGHT.computeIfAbsent(k, key -> computeChunkLight(world, cx, cz));
        int lx = Math.floorMod(wx, 16), lz = Math.floorMod(wz, 16);
        int ry = wy - BASE.getOrDefault(k, InfiniteChunkWorld.MIN_Y);
        if (ry < 0) return 0.14f;
        if (ry * 256 >= nibbles.length) return 1.0f; // above the chunk's highest block: open sky
        int packed = nibbles[(ry << 8) | (lz << 4) | lx] & 0xFF;
        int sky = (packed >>> 4) & 0xF;
        int blk = packed & 0xF;
        return Math.max(0.14f, Math.max(sky, blk) / 15.0f);
    }

    private static byte[] computeChunkLight(InfiniteChunkWorld world, int cx, int cz) {
        InfiniteChunkWorld.Chunk c = world.getOrCreateChunk(cx, cz);
        int base = InfiniteChunkWorld.sectionBaseY(Math.max(0, c.bottomSection()));
        BASE.put(InfiniteChunkWorld.key(cx, cz), base);
        int height = Math.max(1, c.topY() + 2 - base);
        byte[] nibbles = new byte[height * 256];
        Queue<int[]> bfs = new ArrayDeque<>();

        // 1. Top-down vertical skylight column trace + emitter seed
        for (int lx = 0; lx != 16; lx++) {
            for (int lz = 0; lz != 16; lz++) {
                int sky = 15;
                for (int ry = height - 1; ry >= 0; ry--) {
                    int y = ry + base;
                    byte b = c.get(lx, y, lz);
                    if (b == 5 || b == 6 || b == 26) sky = Math.max(2, sky - 2); // Leaves, water & glass filter skylight
                    else if (b != 0 && b != 9 && b != 13 && b != 23 && b != 34 && b != 35 && b != 37) sky = 0;
                    int emit = (b == 13 || b == 39 || b == 49 || b == 58 || b == 62 || b == 72 || b == 82 || b == 95) ? 15 : ((b == 7 || b == 8 || b == 38 || b == 48) ? 12 : 0);
                    nibbles[(ry << 8) | (lz << 4) | lx] = (byte) ((sky << 4) | emit);
                    if (emit > 1) bfs.add(new int[]{lx, ry, lz, emit});
                }
            }
        }

        // 2. Fast Starlight BFS block-light spread within chunk
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!bfs.isEmpty()) {
            int[] cur = bfs.poll();
            int nextLvl = cur[3] - 1;
            if (nextLvl <= 0) continue;
            for (int[] d : dirs) {
                int nx = cur[0] + d[0], ny = cur[1] + d[1], nz = cur[2] + d[2];
                if (nx < 0 || nx >= 16 || ny < 0 || ny >= height || nz < 0 || nz >= 16) continue;
                byte nb = c.get(nx, ny + base, nz);
                if (nb != 0 && nb != 6 && nb != 9 && nb != 13 && nb != 23 && nb != 26 && nb != 33 && nb != 36) continue;
                int idx = (ny << 8) | (nz << 4) | nx;
                int prev = nibbles[idx] & 0xF;
                if (nextLvl > prev) {
                    nibbles[idx] = (byte) ((nibbles[idx] & 0xF0) | nextLvl);
                    bfs.add(new int[]{nx, ny, nz, nextLvl});
                }
            }
        }
        return nibbles;
    }
}