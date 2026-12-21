package xyz.etworks.marshintine;

public class MarshintineCentrifugeAndSqueezer {

    // Right-clicking a Tinker Station (88) while holding hive produce extracts Beeswax/Paper (143), Propolis, Royal Jelly & Ingots!
    public static String tryCentrifugeOrSqueeze(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if (targetBlock != 88 || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        int count = menu.invCounts[selectedSlot];
        if (count <= 0) return null;

        if (heldId == 102) {
            // Centrifuge Honey Drops / Roseberries -> Golden Highland Roast (47, the honey-glazed roast) + Paper (143)
            consumeOne(menu, selectedSlot);
            menu.giveOrDrop(47, 1);
            menu.giveOrDrop(143, 1);
            return "[CENTRIFUGE] SPUN HONEY DROPS -> GOLDEN HIGHLAND ROAST + BEESWAX PAPER!";
        }
        if (heldId == 94) {
            // Centrifuge Mossy Comb -> Propolis Slime + Highland Grass (1) turf
            consumeOne(menu, selectedSlot);
            menu.giveOrDrop(1, 2);
            menu.giveOrDrop(100, 1);
            return "[CENTRIFUGE] EXTRACTED PROPOLIS & HIGHLAND TURF!";
        }
        if (heldId == 100) {
            // Squeezer: press Barley/Heather Seeds into Seed Oil & Paper (143)
            consumeOne(menu, selectedSlot);
            menu.giveOrDrop(143, 1);
            menu.giveOrDrop(13, 1);
            return "[SQUEEZER] PRESSED SEED OIL & WAX TORCH!";
        }
        if (heldId == 86) {
            // Centrifuge Geode Amethyst Comb -> Rose Crystal (7) + Rose Gold Nugget/Ingot (87)
            consumeOne(menu, selectedSlot);
            menu.giveOrDrop(7, 1);
            if (Math.random() < 0.45) menu.giveOrDrop(87, 1);
            return "[CENTRIFUGE] REFINED AMETHYST COMB INTO ROSE CRYSTAL!";
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        menu.invCounts[slot]--;
        if (menu.invCounts[slot] <= 0) {
            menu.invIds[slot] = 0;
            menu.invCounts[slot] = 0;
        }
    }
}