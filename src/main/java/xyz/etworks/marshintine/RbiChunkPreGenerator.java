package xyz.etworks.marshintine;

import java.util.*;

public final class RbiChunkPreGenerator {
    public int radiusChunks = 8;
    public boolean running = false;
    private final Queue<int[]> spiralQueue = new ArrayDeque<>();
    public int totalTasks = 0, completedTasks = 0;

    public void start(int centerCx, int centerCz) {
        spiralQueue.clear();
        for (int r = 0; r <= radiusChunks; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == r) {
                        spiralQueue.add(new int[]{centerCx + dx, centerCz + dz});
                    }
                }
            }
        }
        totalTasks = spiralQueue.size();
        completedTasks = 0;
        running = true;
    }

    public void cancel() {
        running = false;
        spiralQueue.clear();
    }

    // Generates up to 2 chunks per frame so FPS stays locked high
    public boolean tick(InfiniteChunkWorld world) {
        if (!running || world == null) return false;
        for (int i = 0; i < 2 && !spiralQueue.isEmpty(); i++) {
            int[] c = spiralQueue.poll();
            world.getOrCreateChunk(c[0], c[1]);
            completedTasks++;
        }
        if (spiralQueue.isEmpty()) {
            running = false;
            return true; // Finished!
        }
        return false;
    }
}