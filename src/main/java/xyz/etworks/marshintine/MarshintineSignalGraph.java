package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineSignalGraph {

    // Maps block coordinate key ("x,y,z") -> signal strength (1..15)
    public static final Map<String, Integer> POWER_SOURCES = new ConcurrentHashMap<>();
    public static final Map<String, Integer> NETWORK_POWER = new ConcurrentHashMap<>();
    public static boolean dirty = true;

    public static void reset() {
        POWER_SOURCES.clear();
        NETWORK_POWER.clear();
        dirty = true;
    }

    public static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    public static void setSource(int x, int y, int z, int level) {
        String k = key(x, y, z);
        if (level <= 0) {
            if (POWER_SOURCES.remove(k) != null) dirty = true;
        } else {
            int clamped = Math.min(15, level);
            Integer prev = POWER_SOURCES.put(k, clamped);
            if (prev == null || prev != clamped) dirty = true;
        }
    }

    public static int getPowerAt(int x, int y, int z) {
        return NETWORK_POWER.getOrDefault(key(x, y, z), 0);
    }

    public static boolean isPowered(int x, int y, int z) {
        return getPowerAt(x, y, z) > 0;
    }

    // BFS 15-step signal propagation along Rose Crystal (7), Rose Torch (13), Slate Wall (66), Timber Fence (65), Crystal Lamp (49) & Tinker Station (88)
    public static void recomputeIfDirty(InfiniteChunkWorld world) {
        if (!dirty || world == null) return;
        dirty = false;
        NETWORK_POWER.clear();

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (Map.Entry<String, Integer> e : POWER_SOURCES.entrySet()) {
            String[] p = e.getKey().split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            int lvl = e.getValue();
            NETWORK_POWER.put(e.getKey(), lvl);
            queue.add(new int[]{x, y, z, lvl});
        }

        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int cx = cur[0], cy = cur[1], cz = cur[2], power = cur[3];
            if (power <= 1) continue;

            for (int[] d : dirs) {
                int nx = cx + d[0], ny = cy + d[1], nz = cz + d[2];
                if (ny < 2 || ny >= 126) continue;
                byte b = world.getBlock(nx, ny, nz);
                if (!isConductiveOrReceiver(b)) continue;

                int nextPower = power - 1;
                String nk = key(nx, ny, nz);
                if (nextPower > NETWORK_POWER.getOrDefault(nk, 0)) {
                    NETWORK_POWER.put(nk, nextPower);
                    queue.add(new int[]{nx, ny, nz, nextPower});
                }
            }
        }
    }

    public static boolean isConductiveOrReceiver(byte b) {
        return b == 7 || b == 13 || b == 66 || b == 65 || b == 49 || b == 88;
    }
}