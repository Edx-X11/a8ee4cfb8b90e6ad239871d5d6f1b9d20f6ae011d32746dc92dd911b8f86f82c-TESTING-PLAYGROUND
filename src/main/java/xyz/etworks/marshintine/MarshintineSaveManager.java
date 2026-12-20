package xyz.etworks.marshintine;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Single background writer thread for realm / region saves.
 *
 * Callers must snapshot any mutable game state (chunk block arrays, inventory, stats) on the
 * render thread before submitting; tasks are written in FIFO order and flush() blocks until all
 * previously queued writes have completed (used before switching realms and on shutdown).
 */
public final class MarshintineSaveManager {

    private static final ExecutorService SAVE_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Marshintine-AsyncSave");
        t.setDaemon(true);
        return t;
    });

    private static final AtomicInteger PENDING = new AtomicInteger(0);

    private MarshintineSaveManager() {}

    public static void submit(Runnable task) {
        if (task == null) return;
        PENDING.incrementAndGet();
        SAVE_EXECUTOR.submit(() -> {
            try {
                task.run();
            } catch (Throwable t) {
                System.err.println("[SAVE] async write failed: " + t);
            } finally {
                PENDING.decrementAndGet();
            }
        });
    }

    public static int pendingCount() { return PENDING.get(); }

    /** Blocks the calling thread until all writes queued so far have finished. */
    public static void flush() {
        if (SAVE_EXECUTOR.isShutdown()) return;
        try {
            SAVE_EXECUTOR.submit(() -> {}).get(20, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.err.println("[SAVE] flush interrupted: " + e);
        }
    }

    /** Flush and stop the writer thread. */
    public static void shutdown() {
        flush();
        SAVE_EXECUTOR.shutdown();
        try {
            if (!SAVE_EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) SAVE_EXECUTOR.shutdownNow();
        } catch (InterruptedException e) {
            SAVE_EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
