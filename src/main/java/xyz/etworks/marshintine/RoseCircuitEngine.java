package xyz.etworks.marshintine;

import java.util.*;

public final class RoseCircuitEngine {
    public static final byte DOOR_CLOSED = 33, LEVER_OFF = 34, ROSE_DUST = 35, DOOR_OPEN = 36, LEVER_ON = 37;

    // BFS 15-block power propagation from active Levers (37) & Rose Crystals (7) through Rose Dust (35)
    public static Set<Long> computePoweredBlocks(InfiniteChunkWorld world, int px, int py, int pz) {
        Set<Long> powered = new HashSet<>();
        if (world == null) return powered;
        Queue<int[]> q = new ArrayDeque<>();
        for (int dx = -24; dx <= 24; dx++) for (int dy = -12; dy <= 12; dy++) for (int dz = -24; dz <= 24; dz++) {
            int wx = px + dx, wy = py + dy, wz = pz + dz;
            if (wy < 0 || wy >= 128) continue;
            byte b = world.getBlock(wx, wy, wz);
            if (b == LEVER_ON || b == 7) {
                q.add(new int[]{wx, wy, wz, 15});
                powered.add(pack(wx, wy, wz));
            }
        }
        int[][] dirs = {{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{0,1,0},{0,-1,0}};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            if (cur[3] <= 1) continue;
            for (int[] d : dirs) {
                int nx = cur[0] + d[0], ny = cur[1] + d[1], nz = cur[2] + d[2];
                if (ny < 0 || ny >= 128) continue;
                long k = pack(nx, ny, nz);
                if (powered.contains(k)) continue;
                byte nb = world.getBlock(nx, ny, nz);
                if (nb == ROSE_DUST || nb == DOOR_CLOSED || nb == DOOR_OPEN) {
                    powered.add(k);
                    if (nb == ROSE_DUST) q.add(new int[]{nx, ny, nz, cur[3] - 1});
                }
            }
        }
        return powered;
    }

    public static void updateDoorsAround(InfiniteChunkWorld world, int px, int py, int pz) {
        Set<Long> powered = computePoweredBlocks(world, px, py, pz);
        for (int dx = -20; dx <= 20; dx++) for (int dy = -10; dy <= 10; dy++) for (int dz = -20; dz <= 20; dz++) {
            int wx = px + dx, wy = py + dy, wz = pz + dz;
            if (wy < 0 || wy >= 128) continue;
            byte b = world.getBlock(wx, wy, wz);
            if (b == 57) {
                boolean pwr = powered.contains(pack(wx, wy, wz)) || powered.contains(pack(wx, wy - 1, wz)) || powered.contains(pack(wx - 1, wy, wz)) || powered.contains(pack(wx + 1, wy, wz)) || powered.contains(pack(wx, wy, wz - 1)) || powered.contains(pack(wx, wy, wz + 1));
                if (pwr && wy + 1 < 126 && world.getBlock(wx, wy + 1, wz) == 0) { world.setBlock(wx, wy, wz, (byte) 0); world.setBlock(wx, wy + 1, wz, (byte) 57); }
                else if (!pwr && wy - 1 > 1 && world.getBlock(wx, wy - 1, wz) == 0) { world.setBlock(wx, wy, wz, (byte) 0); world.setBlock(wx, wy - 1, wz, (byte) 57); }
            }
            if (b == 55 && (powered.contains(pack(wx, wy, wz)) || powered.contains(pack(wx, wy - 1, wz)) || powered.contains(pack(wx - 1, wy, wz)) || powered.contains(pack(wx + 1, wy, wz)) || powered.contains(pack(wx, wy, wz - 1)) || powered.contains(pack(wx, wy, wz + 1)))) {
                byte front = world.getBlock(wx + 1, wy, wz);
                if (front != 0 && front != 6 && front != 55 && front != 34 && front != 37 && front != 35) {
                    world.setBlock(wx + 1, wy, wz, (byte) 0);
                    SoundEngine.playBlock(front, true);
                }
            }
            if (b == DOOR_CLOSED || b == DOOR_OPEN) {
                boolean shouldOpen = powered.contains(pack(wx, wy, wz)) || powered.contains(pack(wx, wy - 1, wz)) || powered.contains(pack(wx + 1, wy, wz)) || powered.contains(pack(wx - 1, wy, wz)) || powered.contains(pack(wx, wy, wz + 1)) || powered.contains(pack(wx, wy, wz - 1));
                if (shouldOpen && b == DOOR_CLOSED) { world.setBlock(wx, wy, wz, DOOR_OPEN); SoundEngine.playBlock((byte) 10, false); }
                else if (!shouldOpen && b == DOOR_OPEN) { world.setBlock(wx, wy, wz, DOOR_CLOSED); SoundEngine.playBlock((byte) 10, false); }
            }
        }
    }

    public static long pack(int x, int y, int z) {
        return MarshintineMarshdust.pack(x, y, z);   // 14-bit Y (v0.1.175): the realm is 16,384 blocks tall
    }
}