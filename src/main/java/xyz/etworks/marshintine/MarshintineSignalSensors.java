package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineSignalSensors {

    // Maps block key -> sensor mode ("STORM", "CROP_READY")
    public static final Map<String, String> SENSORS = new ConcurrentHashMap<>();

    public static void reset() {
        SENSORS.clear();
    }

    // Right-click a Slate Wall (66) with Clock (80) or Compass (78) to attach a Storm/Rain or Crop-Maturity Observer!
    public static String tryAttachSensor(InfiniteChunkWorld world, int bx, int by, int bz, int heldId) {
        if (world == null || heldId != 80 || world.getBlock(bx, by, bz) != 66) return null;
        String k = MarshintineSignalGraph.key(bx, by, bz);
        String cur = SENSORS.get(k);

        if (cur == null) {
            SENSORS.put(k, "STORM");
            return "[OBSERVER] ATTACHED HIGHLAND STORM/RAIN SENSOR (EMITS POWER IN RAIN/GALE)!";
        } else if ("STORM".equals(cur)) {
            SENSORS.put(k, "CROP_READY");
            return "[OBSERVER] SWITCHED TO CROP-MATURITY OBSERVER (FIRES WHEN ADJACENT CROP IS RIPE)!";
        } else {
            SENSORS.remove(k);
            MarshintineSignalGraph.setSource(bx, by, bz, 0);
            return "[OBSERVER] DETACHED ENVIRONMENTAL SENSOR.";
        }
    }

    public static void tick(InfiniteChunkWorld world) {
        if (world == null || SENSORS.isEmpty()) return;
        for (Map.Entry<String, String> e : SENSORS.entrySet()) {
            String[] p = e.getKey().split(",");
            int x = Integer.parseInt(p[0]), y = Integer.parseInt(p[1]), z = Integer.parseInt(p[2]);
            boolean active = false;

            if ("STORM".equals(e.getValue())) {
                active = (HighlandWeatherEngine.weatherState == 1 || HighlandWeatherEngine.weatherState == 2);
            } else if ("CROP_READY".equals(e.getValue())) {
                byte above = world.getBlock(x, y + 1, z);
                active = (above == 95 || above == 101); // Ripe Barley glow or ripe Berry Bush
            }
            MarshintineSignalGraph.setSource(x, y, z, active ? 15 : 0);
        }
    }
}