package xyz.etworks.marshintine;

import java.util.Set;
import java.util.concurrent.*;

public class MarshintineAsyncChunkWorker {

    private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "Marshintine-ChunkGen");
        t.setDaemon(true);
        return t;
    });

    private static final Set<Long> IN_FLIGHT = ConcurrentHashMap.newKeySet();

    public static void requestChunkAsync(InfiniteChunkWorld world, int cx, int cz) {
        if (world == null) return;
        long key = InfiniteChunkWorld.key(cx, cz);
        if (world.chunks.containsKey(key) || !IN_FLIGHT.add(key)) return;

        POOL.submit(() -> {
            try {
                world.getOrCreateChunk(cx, cz);
            } catch (Throwable ignored) {
            } finally {
                IN_FLIGHT.remove(key);
            }
        });
    }

    public static void queueSpiralAround(InfiniteChunkWorld world, int pcx, int pcz, int radius) {
        if (world == null) return;
        // Always ensure immediate 3x3 under player exists right away
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                world.getOrCreateChunk(pcx + dx, pcz + dz);
            }
        }
        // Stream outer rings asynchronously on background worker threads
        for (int r = 2; r <= radius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                requestChunkAsync(world, pcx + dx, pcz - r);
                requestChunkAsync(world, pcx + dx, pcz + r);
            }
            for (int dz = -r + 1; dz <= r - 1; dz++) {
                requestChunkAsync(world, pcx - r, pcz + dz);
                requestChunkAsync(world, pcx + r, pcz + dz);
            }
        }
    }

    public static void shutdown() {
        POOL.shutdownNow();
    }
}