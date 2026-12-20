package xyz.etworks.marshintine;

public class MarshintineHopperIntakeEngine {

    // Pulls mature crops, apiary honey/combs, or stationary freight cart items into an active Hopper Intake
    public static int[] tryPullFromEnvironment(InfiniteChunkWorld world, MarshintineItemPipeNetwork.PipeNode intake) {
        if (world == null || intake == null) return null;

        // 1. Check mature crop directly above (y + 1)
        int[] cropDrop = MarshintineFarmingEngine.tryHarvestCrop(world, intake.x, intake.y + 1, intake.z);
        if (cropDrop != null && cropDrop[0] > 0 && cropDrop[1] > 0) {
            return new int[]{cropDrop[0], cropDrop[1]};
        }

        // 2. Check adjacent Apiary Hive (within 1 block)
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        for (int[] d : dirs) {
            String ak = (intake.x + d[0]) + "," + (intake.y + d[1]) + "," + (intake.z + d[2]);
            MarshintineApiaryEngine.ApiaryHive hive = MarshintineApiaryEngine.APIARIES.get(ak);
            if (hive != null && hive.storedHoneyDrops > 0) {
                int take = hive.storedHoneyDrops;
                hive.storedHoneyDrops = 0;
                return new int[]{102, take};
            }
        }

        // 3. Check stationary Chest/Apiary Minecart above (y + 1)
        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            if (Math.hypot(c.x - (intake.x + 0.5), c.z - (intake.z + 0.5)) <= 1.2 && Math.abs(c.y - (intake.y + 1.0)) <= 1.5) {
                for (int i = 0; i < c.cargoIds.length; i++) {
                    if (c.cargoIds[i] > 0 && c.cargoCounts[i] > 0) {
                        int id = c.cargoIds[i];
                        int cnt = c.cargoCounts[i];
                        c.cargoIds[i] = 0;
                        c.cargoCounts[i] = 0;
                        return new int[]{id, cnt};
                    }
                }
            }
        }
        return null;
    }
}