package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineSignalSwitchesAndPlates {

    public static final Set<String> LATCHED_LEVERS = ConcurrentHashMap.newKeySet();
    public static final Set<String> PRESSURE_PLATES = ConcurrentHashMap.newKeySet();
    private static String lastSteppedPlate = "";

    public static void reset() {
        LATCHED_LEVERS.clear();
        PRESSURE_PLATES.clear();
        lastSteppedPlate = "";
    }

    // Right-clicking Rose Torch (13) or Slate Wall (66) with Sticks (12) toggles a 15-power Crystal Lever or registers a Pressure Plate
    public static String tryToggleSwitchOrPlate(InfiniteChunkWorld world, int bx, int by, int bz, int heldId) {
        if (world == null || heldId != 12) return null;
        byte b = world.getBlock(bx, by, bz);
        if (b != 13 && b != 66) return null;

        String k = MarshintineSignalGraph.key(bx, by, bz);
        if (b == 13) {
            if (LATCHED_LEVERS.remove(k)) {
                MarshintineSignalGraph.setSource(bx, by, bz, 0);
                return "[SIGNAL] ROSE CRYSTAL LEVER -> OFF (POWER 0)";
            } else {
                LATCHED_LEVERS.add(k);
                MarshintineSignalGraph.setSource(bx, by, bz, 15);
                return "[SIGNAL] ROSE CRYSTAL LEVER -> ON (POWER 15)!";
            }
        } else {
            if (PRESSURE_PLATES.remove(k)) {
                MarshintineSignalGraph.setSource(bx, by, bz, 0);
                return "[SIGNAL] REMOVED SLATE PRESSURE PLATE";
            } else {
                PRESSURE_PLATES.add(k);
                return "[SIGNAL] REGISTERED SLATE PRESSURE PLATE (STEP ON BLOCK TO PULSE)!";
            }
        }
    }

    public static void tickPlayerFootstep(double px, double py, double pz) {
        if (PRESSURE_PLATES.isEmpty()) return;
        int fx = (int) Math.floor(px);
        int fy = (int) Math.floor(py - 0.15);
        int fz = (int) Math.floor(pz);
        String underKey = MarshintineSignalGraph.key(fx, fy, fz);

        if (!underKey.equals(lastSteppedPlate)) {
            if (!lastSteppedPlate.isEmpty() && PRESSURE_PLATES.contains(lastSteppedPlate)) {
                String[] p = lastSteppedPlate.split(",");
                MarshintineSignalGraph.setSource(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), 0);
            }
            lastSteppedPlate = underKey;
            if (PRESSURE_PLATES.contains(underKey)) {
                MarshintineSignalGraph.setSource(fx, fy, fz, 15);
                SoundEngine.playPop();
            }
        }
    }
}