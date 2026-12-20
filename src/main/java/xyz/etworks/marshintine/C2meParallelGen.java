package xyz.etworks.marshintine;

import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class C2meParallelGen {
    private static final int THREADS = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
    private static final ExecutorService POOL = Executors.newFixedThreadPool(THREADS, r -> {
        Thread t = new Thread(r, "c2me-marshintine-chunk-worker");
        t.setDaemon(true);
        return t;
    });
    private static final Set<Long> IN_FLIGHT = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger EPOCH = new AtomicInteger(1);

    public static void resetEpoch() {
        EPOCH.incrementAndGet();
        IN_FLIGHT.clear();
    }

    public static void prefetchRingAsync(InfiniteChunkWorld world, int pcx, int pcz, int radius) {
        if (world == null) return;
        final int epochSnap = EPOCH.get();
        
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int cx = pcx + dx, cz = pcz + dz;
                long k = InfiniteChunkWorld.key(cx, cz);
                if (!world.chunks.containsKey(k) && IN_FLIGHT.add(k)) {
                    POOL.submit(() -> {
                        try {
                            if (EPOCH.get() == epochSnap) {
                                world.getOrCreateChunk(cx, cz);
                            }
                        } finally {
                            IN_FLIGHT.remove(k);
                        }
                    });
                }
            }
        }
    }

    public static int activeWorkers() { return THREADS; }
    public static int inFlightCount() { return IN_FLIGHT.size(); }
}