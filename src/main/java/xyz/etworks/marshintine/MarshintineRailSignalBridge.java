package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineRailSignalBridge {

    private static final Set<String> ACTIVE_DETECTORS = ConcurrentHashMap.newKeySet();

    public static void reset() {
        ACTIVE_DETECTORS.clear();
    }

    public static void tickRailSignals(InfiniteChunkWorld world) {
        if (world == null) return;
        Set<String> occupiedDetectors = new HashSet<>();

        for (MarshintineMinecartEntity.Cart c : MarshintineMinecartEntity.CARTS) {
            int bx = (int) Math.floor(c.x);
            int by = (int) Math.floor(c.y);
            int bz = (int) Math.floor(c.z);
            MarshintineRailNetwork.RailNode node = MarshintineRailNetwork.getRail(bx, by, bz);
            if (node == null) continue;

            if (node.kind == MarshintineRailNetwork.RailKind.POWERED_BOOSTER) {
                boolean energized = MarshintineSignalGraph.isPowered(bx, by, bz)
                                 || MarshintineSignalGraph.isPowered(bx, by - 1, bz)
                                 || MarshintineSignalGraph.POWER_SOURCES.isEmpty(); // Auto-boost if no switches wired yet
                if (energized) {
                    double spd = Math.hypot(c.vx, c.vz);
                    if (spd < 0.2) {
                        double rad = Math.toRadians(c.yaw);
                        c.vx = -Math.sin(rad) * 8.5;
                        c.vz = Math.cos(rad) * 8.5;
                    } else {
                        c.vx *= 1.18;
                        c.vz *= 1.18;
                        double maxSpd = 11.5;
                        double newSpd = Math.hypot(c.vx, c.vz);
                        if (newSpd > maxSpd) {
                            c.vx = (c.vx / newSpd) * maxSpd;
                            c.vz = (c.vz / newSpd) * maxSpd;
                        }
                    }
                } else {
                    // Unpowered booster rail acts as a magnetic brake!
                    c.vx *= 0.55;
                    c.vz *= 0.55;
                }
            } else if (node.kind == MarshintineRailNetwork.RailKind.DETECTOR) {
                String k = MarshintineSignalGraph.key(bx, by, bz);
                occupiedDetectors.add(k);
                MarshintineSignalGraph.setSource(bx, by, bz, 15);
            }
        }

        // Turn off detector rails once carts roll past
        Iterator<String> it = ACTIVE_DETECTORS.iterator();
        while (it.hasNext()) {
            String k = it.next();
            if (!occupiedDetectors.contains(k)) {
                String[] p = k.split(",");
                MarshintineSignalGraph.setSource(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), 0);
                it.remove();
            }
        }
        ACTIVE_DETECTORS.addAll(occupiedDetectors);
    }
}