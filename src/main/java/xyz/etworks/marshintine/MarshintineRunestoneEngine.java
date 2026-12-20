package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineRunestoneEngine {

    public static class RunestoneWard {
        public final int x, y, z;
        public final String glyphName; // "MENDING", "HASTE", "SANCTUARY", "STARLIGHT"
        public final float r, g, b;

        public RunestoneWard(int x, int y, int z, String glyphName, float r, float g, float b) {
            this.x = x; this.y = y; this.z = z;
            this.glyphName = glyphName;
            this.r = r; this.g = g; this.b = b;
        }
    }

    public static final Map<String, RunestoneWard> WARDS = new ConcurrentHashMap<>();
    private static int glyphCycle = 0;

    public static void reset() {
        WARDS.clear();
        glyphCycle = 0;
    }

    // Right-clicking an Enchanting Table (38) or Slate Wall (66) with Rose Crystal (7) carves/cycles an active Runestone Ward!
    public static String tryCarveRunestone(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        byte b = world.getBlock(bx, by, bz);
        if (b != 38 && b != 66) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 7 || menu.invCounts[selectedSlot] <= 0) return null;

        String k = bx + "," + by + "," + bz;
        String[] names = {"WARD OF ROSE MENDING", "WARD OF HIGHLAND HASTE", "WARD OF CAIRN SANCTUARY", "WARD OF AURORA STARLIGHT"};
        float[][] cols = {
            {0.96f, 0.45f, 0.71f},
            {0.42f, 0.88f, 0.98f},
            {0.98f, 0.78f, 0.32f},
            {0.76f, 0.52f, 0.98f}
        };

        int idx = glyphCycle % names.length;
        glyphCycle++;
        WARDS.put(k, new RunestoneWard(bx, by, bz, names[idx], cols[idx][0], cols[idx][1], cols[idx][2]));
        RecipeUnlockJournal.unlock(names[idx], "RUNECRAFT");
        return "[RUNESTONE] INSCRIBED " + names[idx] + " (24-BLOCK RADIUS)!";
    }

    public static boolean isInWardRadius(double px, double py, double pz, String glyphSubstring) {
        for (RunestoneWard w : WARDS.values()) {
            if (!w.glyphName.contains(glyphSubstring)) continue;
            double dx = (w.x + 0.5) - px, dy = (w.y + 0.5) - py, dz = (w.z + 0.5) - pz;
            if (dx * dx + dy * dy + dz * dz <= 24.0 * 24.0) return true;
        }
        return false;
    }

    public static void applyActiveWardBuffs(double px, double py, double pz) {
        if (WARDS.isEmpty()) return;
        if (isInWardRadius(px, py, pz, "HASTE")) {
            MarshintineAlchemyAndEffects.apply("SWIFTNESS", "Runestone Haste", 1, 3.0f);
        }
        if (isInWardRadius(px, py, pz, "STARLIGHT")) {
            MarshintineAlchemyAndEffects.apply("NIGHT_VISION", "Runestone Starlight", 1, 5.0f);
        }
        if (isInWardRadius(px, py, pz, "SANCTUARY")) {
            MarshintineAlchemyAndEffects.apply("SLOW_FALLING", "Runestone Sanctuary", 1, 3.0f);
        }
    }
}