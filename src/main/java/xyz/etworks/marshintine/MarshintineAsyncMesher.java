package xyz.etworks.marshintine;

import java.util.Set;
import java.util.concurrent.*;

/**
 * Off-thread terrain meshing scheduler.
 *
 * The render thread captures an immutable padded block snapshot with getBlockIfLoaded(...) (never
 * triggering synchronous worldgen) and submits the vertex packing / greedy meshing job here.
 * Completed MeshData objects are drained on the render thread and uploaded to chunk VBOs.
 */
public class MarshintineAsyncMesher {

    private static final ExecutorService MESH_POOL = Executors.newFixedThreadPool(
            Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() - 2)), r -> {
        Thread t = new Thread(r, "Marshintine-AsyncMesher");
        t.setDaemon(true);
        return t;
    });

    private static final Set<Long> QUEUED = ConcurrentHashMap.newKeySet();

    public static final class CompletedMesh {
        public final long key;
        public final int cx, cz;
        public final MarshintineMeshBuilder.MeshData data;

        CompletedMesh(long key, int cx, int cz, MarshintineMeshBuilder.MeshData data) {
            this.key = key; this.cx = cx; this.cz = cz; this.data = data;
        }
    }

    private static final ConcurrentLinkedQueue<CompletedMesh> COMPLETED = new ConcurrentLinkedQueue<>();

    /**
     * Captures the chunk neighbourhood on the caller (render) thread and packs vertices off-thread.
     * The snapshot only uses loaded chunks, so no worldgen can happen on this thread or on workers.
     */
    public static void submitChunkMesh(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                       double px, double py, double pz, int heldItem, float lightTime) {
        submitChunkMesh(world, c, seed, px, py, pz, heldItem, lightTime, true);
    }

    public static void submitChunkMesh(InfiniteChunkWorld world, InfiniteChunkWorld.Chunk c, long seed,
                                       double px, double py, double pz, int heldItem, float lightTime,
                                       boolean includeDeep) {
        if (world == null || c == null) return;
        int revision = ++c.meshRevision;
        long key = InfiniteChunkWorld.key(c.cx, c.cz);
        int cx = c.cx, cz = c.cz;
        MarshintineMeshBuilder.Snapshot snap;
        try {
            snap = MarshintineMeshBuilder.captureSnapshot(world, c, seed, px, py, pz, heldItem, lightTime, includeDeep);
        } catch (Throwable t) {
            return;
        }
        MESH_POOL.submit(() -> {
            try {
                MarshintineMeshBuilder.MeshData data = MarshintineMeshBuilder.build(snap, revision);
                COMPLETED.add(new CompletedMesh(key, cx, cz, data));
            } catch (Throwable ignored) {
            }
        });
    }

    /** Render thread: delivers finished meshes whose revision is still current. */
    public static int drainCompleted(InfiniteChunkWorld world) {
        if (world == null) return 0;
        int delivered = 0;
        CompletedMesh r;
        while ((r = COMPLETED.poll()) != null) {
            InfiniteChunkWorld.Chunk c = world.chunks.get(r.key);
            if (c == null) continue;
            if (r.data.revision != c.meshRevision) continue; // stale mesh from an older snapshot
            c.pendingMesh = r.data;
            delivered++;
        }
        return delivered;
    }

    public static int pendingCompletionCount() {
        return COMPLETED.size();
    }

    // Pre-warms chunk vertical bounds & lighting off the OpenGL thread.
    public static void precomputeChunkBoundsAsync(InfiniteChunkWorld.Chunk c) {
        if (c == null) return;
        long key = InfiniteChunkWorld.key(c.cx, c.cz);
        if (!QUEUED.add(key)) return;
        MESH_POOL.submit(() -> {
            try {
                MarshintineChunkOptimizer.computeVerticalBounds(c);
            } catch (Throwable ignored) {
            } finally {
                QUEUED.remove(key);
            }
        });
    }

    public static void shutdown() {
        MESH_POOL.shutdownNow();
        COMPLETED.clear();
        QUEUED.clear();
    }
}
