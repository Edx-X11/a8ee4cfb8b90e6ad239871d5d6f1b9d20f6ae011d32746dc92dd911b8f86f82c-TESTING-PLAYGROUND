package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineSignalLampsAndAcoustics {

    // Tracks rising edges on Crystal Lamps (49) so a pulse automatically strums their tuned Celtic Harp note!
    private static final Set<String> PREVIOUSLY_LIT = ConcurrentHashMap.newKeySet();

    public static void reset() {
        PREVIOUSLY_LIT.clear();
    }

    public static void tickRisingEdges(InfiniteChunkWorld world, double px, double py, double pz) {
        if (world == null) return;
        Set<String> currentlyLit = new HashSet<>();

        for (Map.Entry<String, Integer> e : MarshintineSignalGraph.NETWORK_POWER.entrySet()) {
            if (e.getValue() <= 0) continue;
            String k = e.getKey();
            String[] p = k.split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            if (world.getBlock(x, y, z) == 49) {
                currentlyLit.add(k);
                if (!PREVIOUSLY_LIT.contains(k)) {
                    double distSq = (x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz);
                    if (distSq <= 32.0 * 32.0) {
                        MarshintineAcousticsEngine.tryTuneAndStrumBlock(world, x, y, z, 12, py);
                    }
                }
            }
        }
        PREVIOUSLY_LIT.clear();
        PREVIOUSLY_LIT.addAll(currentlyLit);
    }
}