package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineForagingEngine {

    public static class RegrowingBush {
        public final int x, y, z;
        public float timer;

        public RegrowingBush(int x, int y, int z, float timer) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.timer = timer;
        }
    }

    public static final Map<String, RegrowingBush> REGROWING_BUSHES = new ConcurrentHashMap<>();

    public static void reset() {
        REGROWING_BUSHES.clear();
    }

    // Harvests a mature Highland Berry Bush (101) -> swaps to Heather Fern stem (100) and schedules regrowth
    public static int harvestBerryBush(InfiniteChunkWorld world, int bx, int by, int bz) {
        if (world == null || world.getBlock(bx, by, bz) != 101) return 0;

        world.setBlock(bx, by, bz, (byte) 100); // Pruned bush stem
        float growTime = 35.0f + (float) (Math.random() * 25.0);
        REGROWING_BUSHES.put(bx + "," + by + "," + bz, new RegrowingBush(bx, by, bz, growTime));
        return 2 + (int) (Math.random() * 3); // 2 to 4 Sweet Roseberries (102)
    }

    public static void tick(float dt, InfiniteChunkWorld world) {
        if (world == null || REGROWING_BUSHES.isEmpty()) return;

        Iterator<Map.Entry<String, RegrowingBush>> it = REGROWING_BUSHES.entrySet().iterator();
        while (it.hasNext()) {
            RegrowingBush bush = it.next().getValue();
            bush.timer -= dt;
            if (bush.timer <= 0f) {
                it.remove();
                if (world.getBlock(bush.x, bush.y, bush.z) == 100) {
                    world.setBlock(bush.x, bush.y, bush.z, (byte) 101); // Ripe Highland Berry Bush again!
                }
            }
        }
    }
}