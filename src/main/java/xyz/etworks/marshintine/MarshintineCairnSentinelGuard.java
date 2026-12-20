package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class MarshintineCairnSentinelGuard {

    public static class Sentinel {
        public double x, y, z;
        public float yaw;
        public float stridePhase;
        public float attackCooldown = 0f;

        public Sentinel(double x, double y, double z) {
            this.x = x; this.y = y; this.z = z;
        }
    }

    public static final List<Sentinel> SENTINELS = new CopyOnWriteArrayList<>();

    public static void reset() {
        SENTINELS.clear();
    }

    // Summon a friendly Cairn Sentinel by right-clicking a Rose Crystal (7) stacked on Slate Wall (66) with Cobalt Ingot (85)
    public static String tryAwakenSentinel(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        if ((menu.invIds[selectedSlot] & 0xFFFF) != 85) return null;
        if (world.getBlock(bx, by, bz) != 7 || world.getBlock(bx, by - 1, bz) != 66) return null;

        world.setBlock(bx, by, bz, (byte) 0);
        world.setBlock(bx, by - 1, bz, (byte) 0);
        menu.invCounts[selectedSlot]--;
        if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }

        SENTINELS.add(new Sentinel(bx + 0.5, by - 1.0, bz + 0.5));
        MarshintineVillagerReputation.addRenown(10);
        return "[SENTINEL] AWAKENED HIGHLAND CAIRN SENTINEL GUARDIAN (+10 VILLAGE RENOWN)!";
    }

    public static void tick(float dt, double px, double py, double pz) {
        for (Sentinel s : SENTINELS) {
            if (s.attackCooldown > 0f) s.attackCooldown = Math.max(0f, s.attackCooldown - dt);

            // Seek nearby Peat Slimes to protect the village
            HorizonWildlifeSystem.ExtendedFauna target = null;
            double bestSq = 14.0 * 14.0;
            for (HorizonWildlifeSystem.ExtendedFauna f : HorizonWildlifeSystem.EXTENDED_FAUNA) {
                if (!"SLIME".equals(f.kind)) continue;
                double dSq = (f.x - s.x) * (f.x - s.x) + (f.z - s.z) * (f.z - s.z);
                if (dSq < bestSq) { bestSq = dSq; target = f; }
            }

            if (target != null) {
                double dx = target.x - s.x, dz = target.z - s.z;
                s.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                double dist = Math.hypot(dx, dz);
                if (dist > 1.8) {
                    s.x += (dx / dist) * 2.4 * dt;
                    s.z += (dz / dist) * 2.4 * dt;
                    s.stridePhase += dt * 7.0f;
                } else if (s.attackCooldown <= 0f) {
                    s.attackCooldown = 1.2f;
                    target.vy = 5.5f;
                    target.hp -= 4.0f;
                    if (target.hp <= 0f) HorizonWildlifeSystem.EXTENDED_FAUNA.remove(target);
                }
            } else if (Math.random() < 0.02) {
                s.yaw += (float) ((Math.random() - 0.5) * 60.0);
            }
        }
    }
}