package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineCropRegistry {

    public static class CropSpec {
        public final String id;
        public final String displayName;
        public final String category; // "GRAIN", "ROOT", "LEAFY", "BERRY", "HERB", "FIBER"
        public final int seedSourceId;
        public final int harvestItemId;
        public final int baseYield;
        public final float growthSpeed;

        public CropSpec(String id, String displayName, String category, int seedSourceId, int harvestItemId, int baseYield, float growthSpeed) {
            this.id = id;
            this.displayName = displayName;
            this.category = category;
            this.seedSourceId = seedSourceId;
            this.harvestItemId = harvestItemId;
            this.baseYield = baseYield;
            this.growthSpeed = growthSpeed;
        }
    }

    public static final Map<String, CropSpec> CROPS = new LinkedHashMap<>();
    public static final List<String> CROP_ORDER = new ArrayList<>();

    static {
        // Grains & Highland Staples
        reg("BARLEY",     "Highland Golden Barley", "GRAIN", 100, 47,  2, 0.11f);
        reg("OATS",       "Scottish Highland Oats", "GRAIN", 100, 47,  2, 0.12f);
        reg("RYE",        "Cairngorm Winter Rye",   "GRAIN", 100, 47,  2, 0.10f);
        reg("QUINOA",     "Moorland Quinoa",        "GRAIN", 100, 47,  2, 0.11f);

        // Root Vegetables
        reg("TURNIP",     "Highland Neeps (Turnip)","ROOT",  100, 47,  3, 0.12f);
        reg("LEEK",       "Glen Wild Leek",         "ROOT",  100, 47,  2, 0.11f);
        reg("GARLIC",     "Aromatic Highland Garlic","ROOT", 100, 47,  3, 0.13f);
        reg("ONION",      "Sweet Loch Onion",       "ROOT",  100, 47,  3, 0.12f);
        reg("PARSNIP",    "Frost-Sweet Parsnip",    "ROOT",  100, 47,  2, 0.10f);
        reg("POTATO",     "Highland Tattie",        "ROOT",  100, 47,  3, 0.12f);

        // Leafy Greens & Herbs
        reg("KALE",       "Curly Highland Kale",    "LEAFY", 100, 100, 3, 0.13f);
        reg("CABBAGE",    "Lochside Green Cabbage", "LEAFY", 100, 47,  2, 0.11f);
        reg("SPINACH",    "Glen Valley Spinach",    "LEAFY", 100, 100, 3, 0.14f);
        reg("NETTLES",    "Stinging Highland Nettles","HERB",100, 102, 2, 0.14f);
        reg("TEALEAF",    "Scottish Heather Tea Leaf","HERB",100, 102, 3, 0.11f);

        // Highland & Loch Berries
        reg("ROSEBERRY",  "Sweet E_DX Roseberry",   "BERRY", 102, 102, 4, 0.12f);
        reg("CLOUDBERRY", "Cairngorm Cloudberry",   "BERRY", 102, 102, 3, 0.10f);
        reg("BLACKBERRY", "Bramble Blackberry",     "BERRY", 102, 102, 4, 0.12f);
        reg("BLUEBERRY",  "Moorland Blaeberry",     "BERRY", 102, 102, 4, 0.12f);
        reg("RASPBERRY",  "Perthshire Raspberry",   "BERRY", 102, 102, 4, 0.12f);
        reg("STRAWBERRY", "Glen Wild Strawberry",   "BERRY", 102, 102, 3, 0.13f);

        // Fiber, Paper & Orchard Crops
        reg("FLAX",       "Highland Linen Flax",    "FIBER", 99,  40,  2, 0.12f);
        reg("SUGARCANE",  "Loch Sugar Reeds",       "FIBER", 99,  99,  3, 0.11f);
        reg("APPLE_SAPLING","Highland Orchard Apple","BERRY",24,  24,  4, 0.08f);
    }

    private static void reg(String id, String name, String cat, int seedId, int outId, int yield, float speed) {
        CROPS.put(id, new CropSpec(id, name, cat, seedId, outId, yield, speed));
        CROP_ORDER.add(id);
    }

    public static CropSpec get(String id) {
        return CROPS.getOrDefault(id, CROPS.get("BARLEY"));
    }

    // Foraging a wild biome garden block drops 2-3 random Highland crop seeds/produce
    public static List<CropSpec> forageWildGarden(String gardenType) {
        List<CropSpec> pool = new ArrayList<>();
        for (CropSpec c : CROPS.values()) {
            if ("FROST".equals(gardenType) && (c.id.equals("RYE") || c.id.equals("PARSNIP") || c.id.equals("CLOUDBERRY") || c.id.equals("KALE"))) pool.add(c);
            else if ("SOGGY".equals(gardenType) && (c.id.equals("SUGARCANE") || c.id.equals("LEEK") || c.id.equals("SPINACH") || c.id.equals("FLAX"))) pool.add(c);
            else if ("SHADED".equals(gardenType) && (c.id.equals("NETTLES") || c.id.equals("GARLIC") || c.id.equals("TEALEAF") || c.id.equals("ROSEBERRY"))) pool.add(c);
            else if ("WINDY".equals(gardenType) && (c.id.equals("BARLEY") || c.id.equals("OATS") || c.id.equals("TURNIP") || c.id.equals("BLUEBERRY"))) pool.add(c);
        }
        if (pool.isEmpty()) pool.addAll(CROPS.values());
        Collections.shuffle(pool);
        return pool.subList(0, Math.min(2, pool.size()));
    }
}