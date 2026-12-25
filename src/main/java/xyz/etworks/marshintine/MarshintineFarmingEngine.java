package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineFarmingEngine {

    public static class FarmPlot {
        public final int x, y, z;
        public final String cropType; // "BARLEY", "ROSEBERRY", "SUGARCANE", "APPLE_SAPLING"
        public int stage;             // 0..3 (3 = mature)
        /** v0.1.134: the world (dimension) the crop grows in; crops only grow, and are only checked, in their own world. */
        public int dim = MarshintineStorage.dimension;
        public float growthProgress;  // 0.0..1.0 per stage

        public FarmPlot(int x, int y, int z, String cropType) {
            this.x = x; this.y = y; this.z = z;
            this.cropType = cropType;
            this.stage = 0;
            this.growthProgress = 0f;
        }
    }

    public static final Set<String> TILLED_SOIL = ConcurrentHashMap.newKeySet();
    public static final Map<String, FarmPlot> ACTIVE_CROPS = new ConcurrentHashMap<>();

    public static int selectedSeedIndex = 0;
    public static void cycleSeedVariety() { selectedSeedIndex = (selectedSeedIndex + 1) % MarshintineCropRegistry.CROP_ORDER.size(); }
    public static String getSelectedCropName() { return MarshintineCropRegistry.get(MarshintineCropRegistry.CROP_ORDER.get(selectedSeedIndex)).displayName; }
    /** v0.1.71: the old-style crops ("x,y,z,TYPE,stage,progress") and tilled soil, for world.dat. */
    public static java.util.List<String> saveCrops() { java.util.List<String> o = new java.util.ArrayList<>(); for (FarmPlot p : ACTIVE_CROPS.values()) o.add(p.x + "," + p.y + "," + p.z + "," + p.cropType + "," + p.stage + "," + p.growthProgress + (p.dim != 0 ? "," + p.dim : "")); return o; }   /* v0.1.134: a seventh field for crops outside the Highlands (older versions read six) */
    public static void loadCrops(java.util.List<String> crops, java.util.List<String> tilled) {
        for (String s : crops) { try { String[] f = s.split(","); FarmPlot p = new FarmPlot(Integer.parseInt(f[0]), Integer.parseInt(f[1]), Integer.parseInt(f[2]), f[3]); p.stage = Math.max(0, Math.min(3, Integer.parseInt(f[4]))); p.growthProgress = Float.parseFloat(f[5]); p.dim = f.length > 6 ? Integer.parseInt(f[6]) : 0; ACTIVE_CROPS.put(keyIn(p.dim, p.x, p.y, p.z), p); } catch (RuntimeException e) { /* skip a damaged entry */ } }
        TILLED_SOIL.addAll(tilled);
    }

    public static void reset() { MarshintineFertilizerAndWatering.reset();
        TILLED_SOIL.clear();
        ACTIVE_CROPS.clear();
    }

    /** v0.1.134: keys carry the world they belong to (plain in the Highlands, as before; "d<dim>:x,y,z" elsewhere). */
    private static String key(int x, int y, int z) {
        return MarshintineStorage.chestKey(x, y, z);
    }
    static String keyIn(int dim, int x, int y, int z) { String k = x + "," + y + "," + z; return dim == 0 ? k : "d" + dim + ":" + k; }
    /** v0.1.134: is this soil tilled, in the world the player is in? */
    public static boolean isTilled(int x, int y, int z) { return TILLED_SOIL.contains(key(x, y, z)); }

    public static boolean isHydrated(InfiniteChunkWorld world, int x, int soilY, int z) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (world.getBlock(x + dx, soilY + dy, z + dz) == 6) return true;
                }
            }
        }
        return false;
    }

    // 1. Till Grass (1), Dirt (2), or Lush Moss (94) into dark fertile soil
    public static boolean tryTillSoil(InfiniteChunkWorld world, int bx, int by, int bz, int heldId) {
        // Any shovel or hoe from the item registry, plus Excavator (90), Vein Hammer (89) and Stick (12).
        // (Id 17 is the Rose Crystal Pickaxe, not a shovel.)
        String cls = MarshintineItemRegistry.toolClass(heldId);
        boolean isTillingTool = "SHOVEL".equals(cls) || "HOE".equals(cls) || heldId == 90 || heldId == 89 || heldId == 12;
        if (!isTillingTool) return false;

        byte b = world.getBlock(bx, by, bz);
        if ((b == 1 || b == 2 || b == 94) && world.getBlock(bx, by + 1, bz) == 0) {
            world.setBlock(bx, by, bz, (byte) 2); // Tilled loam
            TILLED_SOIL.add(key(bx, by, bz));
            return true;
        }
        return false;
    }

    // 2. Plant crop seeds on tilled soil (or shoreline for Sugar Reeds 99)
    public static String tryPlantCrop(InfiniteChunkWorld world, int soilX, int soilY, int soilZ, int heldId) {
        int cropY = soilY + 1;
        if (cropY >= InfiniteChunkWorld.MAX_Y - 1 || world.getBlock(soilX, cropY, soilZ) != 0) return null;

        byte soilBlock = world.getBlock(soilX, soilY, soilZ);
        boolean isTilled = TILLED_SOIL.contains(key(soilX, soilY, soilZ)) || MarshintineFarm.isFarmland(soilBlock, world.getMeta(soilX, soilY, soilZ));   // v0.1.71 farmland

        // Sugar Reeds (99) plant directly on Grass/Dirt/Gravel adjacent to Loch Water (6)
        if (heldId == 99 && (soilBlock == 1 || soilBlock == 2 || soilBlock == 98)) {
            boolean adjacentWater = world.getBlock(soilX + 1, soilY, soilZ) == 6 || world.getBlock(soilX - 1, soilY, soilZ) == 6
                                 || world.getBlock(soilX, soilY, soilZ + 1) == 6 || world.getBlock(soilX, soilY, soilZ - 1) == 6;
            if (adjacentWater) {
                world.setBlock(soilX, cropY, soilZ, (byte) 99);
                ACTIVE_CROPS.put(key(soilX, cropY, soilZ), new FarmPlot(soilX, cropY, soilZ, "SUGARCANE"));
                return "PLANTED LOCH SUGAR CANE";
            }
        }

        // Apple Sapling (24) plants on Grass (1), Dirt (2), or Tilled Soil
        if (heldId == 24 && (soilBlock == 1 || soilBlock == 2 || isTilled)) {
            world.setBlock(soilX, cropY, soilZ, (byte) 100);
            ACTIVE_CROPS.put(key(soilX, cropY, soilZ), new FarmPlot(soilX, cropY, soilZ, "APPLE_SAPLING"));
            return "PLANTED HIGHLAND APPLE SAPLING";
        }

        // Tilled Farmland Crops: Heather Fern Seeds (100 -> Golden Barley) & Sweet Roseberries (102)
        if (isTilled) {
            if (heldId == 100) { String chosenId = MarshintineCropRegistry.CROP_ORDER.get(selectedSeedIndex); MarshintineCropRegistry.CropSpec spec = MarshintineCropRegistry.get(chosenId); world.setBlock(soilX, cropY, soilZ, "BARLEY".equals(chosenId) ? (byte) MarshintineItemRegistry.BARLEY_SPROUT : (byte) 100); ACTIVE_CROPS.put(key(soilX, cropY, soilZ), new FarmPlot(soilX, cropY, soilZ, chosenId)); return "PLANTED " + spec.displayName.toUpperCase(); } if (false) {
                world.setBlock(soilX, cropY, soilZ, (byte) 100);
                ACTIVE_CROPS.put(key(soilX, cropY, soilZ), new FarmPlot(soilX, cropY, soilZ, "BARLEY"));
                return "PLANTED HIGHLAND GOLDEN BARLEY";
            }
            if (heldId == 102) {
                world.setBlock(soilX, cropY, soilZ, (byte) 100);
                ACTIVE_CROPS.put(key(soilX, cropY, soilZ), new FarmPlot(soilX, cropY, soilZ, "ROSEBERRY"));
                return "PLANTED SWEET ROSEBERRY TRELLIS";
            }
        }
        return null;
    }

    // 3. Fertilize with Highland Amethyst (86) or Sulfur Stone (96) to boost stage immediately
    public static boolean tryFertilize(InfiniteChunkWorld world, int bx, int by, int bz, int heldId) {
        if (heldId != 86 && heldId != 96) return false;
        FarmPlot plot = ACTIVE_CROPS.get(key(bx, by, bz));
        if (plot == null || plot.stage >= 3) return false;

        plot.stage = Math.min(3, plot.stage + 1);
        plot.growthProgress = 0f;
        applyStageVisualBlock(world, plot);
        return true;
    }

    // 4. Harvest mature crop (returns int[]{itemId, count, seedId, seedCount} or null)
    public static int[] tryHarvestCrop(InfiniteChunkWorld world, int bx, int by, int bz) {
        FarmPlot plot = ACTIVE_CROPS.get(key(bx, by, bz));
        if (plot == null || plot.stage < 3) return null;

        if ("APPLE_SAPLING".equals(plot.cropType)) {
            ACTIVE_CROPS.remove(key(bx, by, bz));
            growOrchardTree(world, bx, by, bz);
            return new int[]{24, 3, 24, 1}; // Drops 4 Highland Apples as tree matures
        }

        // Replant at stage 0 automatically for continuous farming
        plot.stage = 0;
        plot.growthProgress = 0f;
        applyStageVisualBlock(world, plot);

        MarshintineCropRegistry.CropSpec hSpec = MarshintineCropRegistry.get(plot.cropType); int bonus = MarshintineFertilizerAndWatering.getBonusYield(bx, by - 1, bz); if (hSpec != null && !"BARLEY".equals(plot.cropType) && !"ROSEBERRY".equals(plot.cropType) && !"SUGARCANE".equals(plot.cropType)) { return new int[]{hSpec.harvestItemId, hSpec.baseYield + bonus, hSpec.seedSourceId, 1}; } switch (plot.cropType) {
            case "BARLEY":    return new int[]{155, 2, 100, 2}; // 2x Highland Wheat + 2x Barley Seeds (Heather Fern)
            case "ROSEBERRY": return new int[]{102, 4, 102, 1}; // 5x Sweet Roseberries
            case "SUGARCANE": return new int[]{99, 3, 143, 1};  // 3x Sugar Reeds + 1x Paper
            default:          return new int[]{100, 2, 0, 0};
        }
    }

    private static void applyStageVisualBlock(InfiniteChunkWorld world, FarmPlot p) {
        if ("SUGARCANE".equals(p.cropType)) {
            world.setBlock(p.x, p.y, p.z, (byte) 99);
            if (p.stage >= 2 && world.getBlock(p.x, p.y + 1, p.z) == 0) world.setBlock(p.x, p.y + 1, p.z, (byte) 99);
            if (p.stage >= 3 && world.getBlock(p.x, p.y + 2, p.z) == 0) world.setBlock(p.x, p.y + 2, p.z, (byte) 99);
        } else if ("ROSEBERRY".equals(p.cropType)) {
            world.setBlock(p.x, p.y, p.z, (p.stage >= 2) ? (byte) 101 : (byte) 100);
        } else if ("BARLEY".equals(p.cropType)) {
            // Dedicated barley blocks: sprout (158), young (159), growing (160), ripe golden barley (161)
            world.setBlock(p.x, p.y, p.z, MarshintineItemRegistry.BARLEY_SPROUT + Math.max(0, Math.min(3, p.stage)));
        } else {
            world.setBlock(p.x, p.y, p.z, (byte) 100);
        }
    }

    private static void growOrchardTree(InfiniteChunkWorld world, int bx, int by, int bz) {
        for (int y = 0; y < 5; y++) world.setBlock(bx, by + y, bz, (byte) 4);
        for (int ly = 3; ly <= 5; ly++) {
            int r = (ly == 5) ? 1 : 2;
            for (int ox = -r; ox <= r; ox++) for (int oz = -r; oz <= r; oz++) {
                if (ox == 0 && oz == 0 && ly < 5) continue;
                if (world.getBlock(bx + ox, by + ly, bz + oz) == 0) {
                    world.setBlock(bx + ox, by + ly, bz + oz, (byte) 97);
                }
            }
        }
    }

    public static void tick(float dt, InfiniteChunkWorld world) {
        if (world == null || ACTIVE_CROPS.isEmpty()) return;

        final int here = MarshintineStorage.dimension;   /* v0.1.134: crops in another world neither grow nor get cleared from here */
        ACTIVE_CROPS.values().removeIf(p -> { if (p.dim != here) return false; byte b = world.getBlockIfLoaded(p.x, p.y, p.z); return b == 0 && world.isAreaLoaded(p.x, p.z, 0); });   // v0.1.71: a broken crop no longer grows back from nothing
        for (FarmPlot p : ACTIVE_CROPS.values()) {
            if (p.stage >= 3 || p.dim != here) continue;
            MarshintineCropRegistry.CropSpec spec = MarshintineCropRegistry.get(p.cropType); boolean moist = isHydrated(world, p.x, p.y - 1, p.z) || MarshintineFertilizerAndWatering.isSoilMoistOrSprinkled(p.x, p.y - 1, p.z); float rate = (moist ? spec.growthSpeed * 1.8f : spec.growthSpeed * 0.75f) * MarshintineFertilizerAndWatering.getGrowthMultiplier(p.x, p.y - 1, p.z);
            if (HighlandWeatherEngine.weatherState == 1 || HighlandWeatherEngine.weatherState == 2) rate *= 1.75f; // Crops Love Rain! // Rain waters crops!
            p.growthProgress += dt * rate;
            if (p.growthProgress >= 1.0f) {
                p.growthProgress = 0f;
                p.stage++;
                applyStageVisualBlock(world, p);
                // RBIScript :crop_tick event (v0.1.4)
                java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>();
                int bid = world.getBlock(p.x, p.y, p.z) & 0xFF;
                ev.put("id", bid); ev.put("key", String.valueOf(MarshintineBlockData.key(bid))); ev.put("crop", p.cropType);
                ev.put("x", p.x); ev.put("y", p.y); ev.put("z", p.z); ev.put("stage", p.stage); ev.put("ripe", p.stage >= 3);
                MarshintineScripting.fire("crop_tick", ev);
            }
        }
    }
}