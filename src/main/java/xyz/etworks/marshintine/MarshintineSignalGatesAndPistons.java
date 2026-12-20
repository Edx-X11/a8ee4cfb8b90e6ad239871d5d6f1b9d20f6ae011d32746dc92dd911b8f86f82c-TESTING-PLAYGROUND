package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineSignalGatesAndPistons {

    // Tracks Timber Fence (65) gates that have been opened by a signal so they close cleanly when unpowered
    public static final Set<String> OPENED_GATES = ConcurrentHashMap.newKeySet();
    public static final Set<String> EXTENDED_PISTONS = ConcurrentHashMap.newKeySet();

    public static void reset() {
        OPENED_GATES.clear();
        EXTENDED_PISTONS.clear();
    }

    public static void tickActuators(InfiniteChunkWorld world) {
        if (world == null) return;

        // 1. Open powered Timber Fence (65) portcullis blocks
        for (Map.Entry<String, Integer> e : MarshintineSignalGraph.NETWORK_POWER.entrySet()) {
            if (e.getValue() <= 0) continue;
            String k = e.getKey();
            String[] p = k.split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            byte b = world.getBlock(x, y, z);

            if (b == 65 && !OPENED_GATES.contains(k)) {
                world.setBlock(x, y, z, (byte) 0);
                OPENED_GATES.add(k);
            } else if (b == 88 && !EXTENDED_PISTONS.contains(k)) {
                // Kinetic Piston (Tinker Station 88): pushes block at y+1 up to y+2 if y+2 is air
                byte payload = world.getBlock(x, y + 1, z);
                if (payload != 0 && payload != 14 && payload != 88 && y + 2 < 125 && world.getBlock(x, y + 2, z) == 0) {
                    world.setBlock(x, y + 2, z, payload);
                    world.setBlock(x, y + 1, z, (byte) 0);
                    EXTENDED_PISTONS.add(k);
                }
            }
        }

        // 2. Restore gates & retract pistons when power drops to 0
        Iterator<String> gateIt = OPENED_GATES.iterator();
        while (gateIt.hasNext()) {
            String k = gateIt.next();
            if (MarshintineSignalGraph.NETWORK_POWER.getOrDefault(k, 0) <= 0) {
                String[] p = k.split(",");
                int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
                if (world.getBlock(x, y, z) == 0) world.setBlock(x, y, z, (byte) 65);
                gateIt.remove();
            }
        }

        Iterator<String> pistIt = EXTENDED_PISTONS.iterator();
        while (pistIt.hasNext()) {
            String k = pistIt.next();
            if (MarshintineSignalGraph.NETWORK_POWER.getOrDefault(k, 0) <= 0) {
                String[] p = k.split(",");
                int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
                byte payload = world.getBlock(x, y + 2, z);
                if (payload != 0 && world.getBlock(x, y + 1, z) == 0) {
                    world.setBlock(x, y + 1, z, payload);
                    world.setBlock(x, y + 2, z, (byte) 0);
                }
                pistIt.remove();
            }
        }
    }
}