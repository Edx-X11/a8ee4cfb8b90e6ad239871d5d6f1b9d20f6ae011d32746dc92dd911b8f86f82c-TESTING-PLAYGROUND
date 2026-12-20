package xyz.etworks.marshintine;

public class MarshintinePeatBogAndEngines {

    public static float bioEngineOverdriveTimer = 0f;

    public static void reset() {
        bioEngineOverdriveTimer = 0f;
    }

    public static void tick(float dt) {
        if (bioEngineOverdriveTimer > 0f) {
            bioEngineOverdriveTimer = Math.max(0f, bioEngineOverdriveTimer - dt);
        }
    }

    // 1. Harvest Peat Bricks from Lush Cave Moss (94) adjacent to Loch Water (6) using a Shovel/Excavator (17 or 90)
    public static String tryHarvestPeatBog(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 17 && heldId != 90) return null;

        if (world.getBlock(bx, by, bz) != 94) return null;
        boolean nearWater = world.getBlock(bx + 1, by, bz) == 6 || world.getBlock(bx - 1, by, bz) == 6
                         || world.getBlock(bx, by, bz + 1) == 6 || world.getBlock(bx, by, bz - 1) == 6
                         || world.getBlock(bx, by + 1, bz) == 6;
        if (!nearWater) return null;

        world.setBlock(bx, by, bz, (byte) 2); // Harvested bog turns to rich dirt
        menu.addItem((byte) 96, 2); // Peat / Sulfur Fuel Bricks (96)
        RecipeUnlockJournal.unlock("Highland Bog Peat Fuel", "ENERGY");
        return "[PEAT BOG] DUG MATURE HIGHLAND PEAT BRICKS x2!";
    }

    // 2. Fuel a Rose Kiln (8) or Tinker Station (88) with Sulfur Stone (96) peat fuel for 60s of Bio-Engine Overdrive (double smelting/centrifuge yields!)
    public static String tryFuelBioEngine(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if ((targetBlock != 8 && targetBlock != 88) || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 96 || menu.invCounts[selectedSlot] <= 0) return null;

        menu.invCounts[selectedSlot]--;
        if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
        bioEngineOverdriveTimer = 60.0f;
        return "[PEAT ENGINE] BIO-ENGINE OVERDRIVE ACTIVE (60s HIGH-HEAT YIELD)!";
    }
}