package xyz.etworks.marshintine;

public class MarshintineVillagerAiEngine {

    public static void tickVillagers(float dt, InfiniteChunkWorld world, double px, double py, double pz, int heldItemId) {
        if (world == null || MarshintineVillagerEntity.VILLAGERS.isEmpty()) return;

        boolean holdingValuable = (heldItemId == 87 || heldItemId == 86 || heldItemId == 85 || heldItemId == 102);

        for (MarshintineVillagerEntity.Villager v : MarshintineVillagerEntity.VILLAGERS) {
            double dxP = px - v.x;
            double dzP = pz - v.z;
            double distSq = dxP * dxP + dzP * dzP;

            if (distSq > 96.0 * 96.0) continue;

            // Face player directly when nearby or when player holds Rose Gold / Amethyst / Cobalt
            if (distSq < 7.0 * 7.0 || (holdingValuable && distSq < 14.0 * 14.0)) {
                v.yaw = (float) Math.toDegrees(Math.atan2(-dxP, dzP));
                if (holdingValuable && distSq > 2.4 * 2.4) {
                    double rad = Math.toRadians(v.yaw);
                    stepMove(world, v, -Math.sin(rad) * 1.45 * dt, Math.cos(rad) * 1.45 * dt, dt);
                }
            } else {
                // Gentle patrol within 12 blocks of home cairn/tavern
                double homeDist = Math.hypot(v.homeX - v.x, v.homeZ - v.z);
                if (homeDist > 12.0) {
                    v.yaw = (float) Math.toDegrees(Math.atan2(-(v.homeX - v.x), (v.homeZ - v.z)));
                } else if (Math.random() < 0.025) {
                    v.yaw += (float) ((Math.random() - 0.5) * 90.0);
                }
                if (Math.random() < 0.45) {
                    double rad = Math.toRadians(v.yaw);
                    stepMove(world, v, -Math.sin(rad) * 0.95 * dt, Math.cos(rad) * 0.95 * dt, dt);
                }
            }
        }
    }

    private static void stepMove(InfiniteChunkWorld world, MarshintineVillagerEntity.Villager v, double mx, double mz, float dt) {
        double nx = v.x + mx;
        double nz = v.z + mz;
        int bx = (int) Math.floor(nx);
        int by = (int) Math.floor(v.y);
        int bz = (int) Math.floor(nz);

        if (by > 2 && by < 124) {
            byte foot = world.getBlock(bx, by, bz);
            byte head = world.getBlock(bx, by + 1, bz);
            if (foot == 0 && head == 0) {
                v.x = nx; v.z = nz;
                v.walkPhase += dt * 8.0f;
            } else if (foot != 0 && head == 0 && world.getBlock(bx, by + 2, bz) == 0) {
                v.x = nx; v.y = by + 1.0; v.z = nz;
                v.walkPhase += dt * 8.0f;
            }
        }
        // Keep grounded if stepped off a ledge
        int gx = (int) Math.floor(v.x), gy = (int) Math.floor(v.y - 0.1), gz = (int) Math.floor(v.z);
        if (gy > 2 && world.getBlock(gx, gy, gz) == 0) {
            v.y = Math.max(50.0, v.y - 6.0 * dt);
        }
    }
}