package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineFertilizerAndWatering {

    // 0 = Normal, 1 = Healthy Green Moss Mulch (+50% speed), 2 = Rich Rose-Ash Compost (+120% speed, +1 yield), 3 = Stable Amethyst Loam (never dries out)
    public static final Map<String, Integer> SOIL_FERTILIZER = new ConcurrentHashMap<>();
    public static final Map<String, Float> WATERED_SOIL_TIMER = new ConcurrentHashMap<>();
    public static final Set<String> SPRINKLERS = ConcurrentHashMap.newKeySet();

    public static void reset() {
        SOIL_FERTILIZER.clear();
        WATERED_SOIL_TIMER.clear();
        SPRINKLERS.clear();
    }

    private static String key(int x, int y, int z) {   /* v0.1.134: per world, like the crops */
        return MarshintineStorage.chestKey(x, y, z);
    }

    // Apply Green Moss (94 -> Healthy), Sulfur Stone (96 -> Rich), or Highland Amethyst (86 -> Stable) to soil
    public static String tryApplySoilFertilizer(int soilX, int soilY, int soilZ, int heldId) {
        String k = key(soilX, soilY, soilZ);
        if (heldId == 94) {
            SOIL_FERTILIZER.put(k, 1);
            return "HEALTHY GREEN MOSS MULCH (+50% CROP SPEED)";
        }
        if (heldId == 96) {
            SOIL_FERTILIZER.put(k, 2);
            return "RICH SULFUR-ROSE COMPOST (+120% SPEED & +1 YIELD)";
        }
        if (heldId == 86) {
            SOIL_FERTILIZER.put(k, 3);
            return "STABLE AMETHYST LOAM (PERMANENT HYDRATION)";
        }
        return null;
    }

    // Watering Can action: holding Water Bucket (77) waters a 3x3 patch of farmland for 120 seconds without consuming the bucket
    public static int tryWateringCanSplash(int centerX, int soilY, int centerZ, int heldId) {
        if (heldId != 77) return 0;
        int watered = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                String k = key(centerX + dx, soilY, centerZ + dz);
                if (MarshintineFarmingEngine.TILLED_SOIL.contains(k)) {
                    WATERED_SOIL_TIMER.put(k, 120.0f);
                    watered++;
                }
            }
        }
        return watered;
    }

    public static void registerSprinkler(int x, int y, int z) {
        SPRINKLERS.add(key(x, y, z));
    }

    public static boolean isSoilMoistOrSprinkled(int x, int soilY, int z) {
        String k = key(x, soilY, z);
        if (SOIL_FERTILIZER.getOrDefault(k, 0) == 3) return true;
        if (WATERED_SOIL_TIMER.getOrDefault(k, 0f) > 0f) return true;
        for (String sp : SPRINKLERS) {
            if (MarshintineStorage.keyDimension(sp) != MarshintineStorage.dimension) continue;   /* v0.1.134: only this world's sprinklers */
            String[] p = MarshintineStorage.plainKey(sp).split(",");
            int sx = Integer.parseInt(p[0]), sy = Integer.parseInt(p[1]), sz = Integer.parseInt(p[2]);
            if (Math.abs(sx - x) <= 3 && Math.abs(sz - z) <= 3 && Math.abs(sy - soilY) <= 1) return true;
        }
        return false;
    }

    public static float getGrowthMultiplier(int x, int soilY, int z) {
        int tier = SOIL_FERTILIZER.getOrDefault(key(x, soilY, z), 0);
        if (tier == 1) return 1.5f;
        if (tier == 2) return 2.2f;
        if (tier == 3) return 1.8f;
        return 1.0f;
    }

    public static int getBonusYield(int x, int soilY, int z) {
        return SOIL_FERTILIZER.getOrDefault(key(x, soilY, z), 0) == 2 ? 1 : 0;
    }

    public static void tick(float dt) {
        if (WATERED_SOIL_TIMER.isEmpty()) return;
        Iterator<Map.Entry<String, Float>> it = WATERED_SOIL_TIMER.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Float> e = it.next();
            float next = e.getValue() - dt;
            if (next <= 0f) it.remove();
            else e.setValue(next);
        }
    }
}