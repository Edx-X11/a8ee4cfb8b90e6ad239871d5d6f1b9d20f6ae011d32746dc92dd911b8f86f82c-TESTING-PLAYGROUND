package xyz.etworks.marshintine;

public class MarshintineVillageSpawningEngine {

    private static float spawnScanTimer = 6.0f;

    public static void reset() {
        spawnScanTimer = 6.0f;
    }

    public static void tick(float dt, InfiniteChunkWorld world, double px, double py, double pz) {
        if (world == null || MarshintineVillagerEntity.VILLAGERS.size() >= 16) return;
        spawnScanTimer -= dt;
        if (spawnScanTimer > 0f) return;
        spawnScanTimer = 18.0f;

        int cx = (int) Math.floor(px);
        int cy = (int) Math.floor(py);
        int cz = (int) Math.floor(pz);

        // Scan nearby area for Campfire (72), Rose Kiln (8), or Tinker Station (88) as a settlement anchor
        for (int dx = -16; dx <= 16; dx += 4) {
            for (int dz = -16; dz <= 16; dz += 4) {
                for (int dy = -6; dy <= 6; dy += 2) {
                    int bx = cx + dx, by = cy + dy, bz = cz + dz;
                    if (by < 50 || by > 115) continue;
                    byte b = world.getBlock(bx, by, bz);
                    if (b == 72 || b == 8 || b == 88) {
                        if (!hasVillagerNear(bx, bz, 18.0)) {
                            MarshintineVillagerProfessions.Profession prof = MarshintineVillagerProfessions.byIndex(
                                MarshintineVillagerEntity.VILLAGERS.size()
                            );
                            MarshintineVillagerEntity.spawnVillager(prof, bx + 1.5, by, bz + 1.5);
                        }
                        return;
                    }
                }
            }
        }
    }

    private static boolean hasVillagerNear(double x, double z, double rad) {
        double rSq = rad * rad;
        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            double dx = v.x - x, dz = v.z - z;
            if (dx * dx + dz * dz <= rSq) return true;
        }
        return false;
    }
}