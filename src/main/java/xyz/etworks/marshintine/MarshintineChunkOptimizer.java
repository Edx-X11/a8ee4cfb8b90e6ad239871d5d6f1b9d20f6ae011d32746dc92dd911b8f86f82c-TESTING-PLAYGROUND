package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineChunkOptimizer {

    // Precomputed spiral offset table (nearest-first front-to-back GPU early-Z order)
    private static int cachedRadius = -1;
    private static List<int[]> cachedSpiral = Collections.emptyList();

    public static List<int[]> getSpiralOffsets(int radius) {
        if (radius == cachedRadius) return cachedSpiral;
        List<int[]> list = new ArrayList<>((2 * radius + 1) * (2 * radius + 1));
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                list.add(new int[]{dx, dz, dx * dx + dz * dz});
            }
        }
        list.sort(Comparator.comparingInt(a -> a[2]));
        cachedRadius = radius;
        cachedSpiral = list;
        return list;
    }

    // Computes tight [minY, maxY] active surface/cave bounds for a chunk so empty sky & deep solid layers are skipped
    public static int[] computeVerticalBounds(InfiniteChunkWorld.Chunk c) {
        if (c == null) return new int[]{InfiniteChunkWorld.BASE_MIN_Y, InfiniteChunkWorld.SEA_LEVEL + 2};
        return new int[]{InfiniteChunkWorld.sectionBaseY(Math.max(0, c.bottomSection())), Math.min(InfiniteChunkWorld.MAX_Y - 1, c.topY() + 2)};
    }
}