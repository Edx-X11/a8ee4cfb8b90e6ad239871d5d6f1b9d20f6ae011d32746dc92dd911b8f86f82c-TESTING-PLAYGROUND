package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineKineticPowerEngine {

    public static class KineticGenerator {
        public final int x, y, z;
        public final boolean isWaterwheel; // false = Highland Windmill, true = Loch Waterwheel
        public float rotationDeg = 0f;
        public int stressUnits = 0;

        public KineticGenerator(int x, int y, int z, boolean isWaterwheel) {
            this.x = x; this.y = y; this.z = z;
            this.isWaterwheel = isWaterwheel;
        }
    }

    public static final Map<String, KineticGenerator> GENERATORS = new ConcurrentHashMap<>();

    public static void reset() {
        GENERATORS.clear();
    }

    public static String key(int x, int y, int z) {
        return x + "," + y + "," + z;
    }

    // Right-click a Highland Log (4) hub with Heather Wool (30) for a Windmill, or Planks (10) next to Loch Water (6) for a Waterwheel!
    public static String tryAssembleGenerator(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        if (world.getBlock(bx, by, bz) != 4) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 30 && heldId != 10) return null;

        String k = key(bx, by, bz);
        if (GENERATORS.containsKey(k)) {
            GENERATORS.remove(k);
            MarshintineSignalGraph.setSource(bx, by, bz, 0);
            return "[KINETICS] DISMANTLED MECHANICAL ROTOR.";
        }

        boolean waterwheel = (heldId == 10);
        if (waterwheel) {
            boolean hasWater = world.getBlock(bx + 1, by, bz) == 6 || world.getBlock(bx - 1, by, bz) == 6
                            || world.getBlock(bx, by, bz + 1) == 6 || world.getBlock(bx, by, bz - 1) == 6
                            || world.getBlock(bx, by - 1, bz) == 6;
            if (!hasWater) return "[KINETICS] PLACE WATERWHEEL LOG HUB ADJACENT TO LOCH WATER (6)!";
        }

        if (menu.invCounts[selectedSlot] > 0) {
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
        }

        GENERATORS.put(k, new KineticGenerator(bx, by, bz, waterwheel));
        RecipeUnlockJournal.unlock(waterwheel ? "Loch Waterwheel" : "Highland Sail Windmill", "KINETICS");
        return waterwheel
            ? "[KINETICS] ASSEMBLED LOCH WATERWHEEL (+128 SU CONTINUOUS TORQUE)!"
            : "[KINETICS] ASSEMBLED HIGHLAND SAIL WINDMILL (SCALES WITH GALE WINDS)!";
    }

    public static void tick(float dt) {
        if (GENERATORS.isEmpty()) return;
        float windMag = (float) Math.hypot(HighlandWeatherEngine.windX, HighlandWeatherEngine.windZ);

        for (KineticGenerator g : GENERATORS.values()) {
            float rpm = g.isWaterwheel ? 28.0f : Math.max(14.0f, windMag * 42.0f);
            g.rotationDeg = (g.rotationDeg + rpm * 6.0f * dt) % 360.0f;
            g.stressUnits = g.isWaterwheel ? 128 : Math.round(96 * Math.max(0.75f, windMag * 1.4f));

            // Emit continuous Rose-Crystal signal power, level 15, from active kinetic shafts
            MarshintineSignalGraph.setSource(g.x, g.y, g.z, 15);
        }
    }

    public static int getTotalStressUnits() {
        int total = 0;
        for (KineticGenerator g : GENERATORS.values()) total += g.stressUnits;
        return total;
    }
}