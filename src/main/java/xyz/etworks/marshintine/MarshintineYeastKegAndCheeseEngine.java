package xyz.etworks.marshintine;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MarshintineYeastKegAndCheeseEngine {

    public static class FermentingBarrel {
        public final String kind; // "KEG" or "CHEESE_PRESS"
        public final String productName;
        public final String effectId;
        public float progress; // 0.0 .. 1.0

        public FermentingBarrel(String kind, String productName, String effectId) {
            this.kind = kind;
            this.productName = productName;
            this.effectId = effectId;
        }
    }

    public static final Map<String, FermentingBarrel> BARRELS = new ConcurrentHashMap<>();

    public static void reset() {
        BARRELS.clear();
    }

    public static void tick(float dt) {
        for (FermentingBarrel b : BARRELS.values()) {
            if (b.progress < 1.0f) {
                b.progress = Math.min(1.0f, b.progress + dt * 0.05f);
            }
        }
    }

    // 1. Tree Tap: right-clicking a Highland Log (4) with Empty Bucket (76) or Paper Jar (143) taps Maple & Birch Syrup!
    public static String tryTapTreeSyrup(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        if (world.getBlock(bx, by, bz) != 4) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 76 && heldId != 143) return null;

        if (heldId == 143) consumeOne(menu, selectedSlot);
        menu.giveOrDrop(102, 2); // gives Sweet Roseberries (102) as the syrup
        MarshintineAlchemyAndEffects.apply("VIGOROUS", "Sweet Maple Sap Vigour", 1, 60f);
        RecipeUnlockJournal.unlock("Tapped Highland Maple Syrup", "GASTRONOMY");
        return "[TREE TAP] COLLECTED FRESH HIGHLAND MAPLE SYRUP (+60s VIGOROUS)!";
    }

    // 2. Fermentation Keg & Cheese Press on Chest (14) / Planks (10)
    public static String tryInteractKegOrCheesePress(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        byte b = world.getBlock(bx, by, bz);
        if (b != 10) return null;

        String k = bx + "," + by + "," + bz;
        FermentingBarrel existing = BARRELS.get(k);
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;

        if (existing != null) {
            if (existing.progress >= 1.0f) {
                BARRELS.remove(k);
                menu.giveOrDrop(47, 2);
                MarshintineAlchemyAndEffects.apply(existing.effectId, existing.productName, 2, 150f);
                RecipeUnlockJournal.unlock(existing.productName, "GASTRONOMY");
                return "[KEG & PRESS] HARVESTED AGED " + existing.productName.toUpperCase() + " x2!";
            }
            int pct = (int) (existing.progress * 100f);
            return "[" + existing.kind + "] AGING " + existing.productName.toUpperCase() + " (" + pct + "%)...";
        }

        // Start Keg fermentation with Roseberries (102), Highland Apple (24), or Sugar Reeds (99)
        if (heldId == 102 || heldId == 24 || heldId == 99) {
            consumeOne(menu, selectedSlot);
            String name = (heldId == 102) ? "Blossom Rosehip Mead" : (heldId == 24 ? "Amber Highland Cider Mead" : "Frostgale Spiced Mead");
            String eff = (heldId == 102) ? "REGENERATION" : (heldId == 24 ? "STRENGTH" : "SWIFTNESS");
            BARRELS.put(k, new FermentingBarrel("KEG", name, eff));
            return "[KEG] STARTED FERMENTING " + name.toUpperCase() + "!";
        }

        // Start Cheese Press aging with Water/Milk Bucket (77)
        if (heldId == 77) {
            BARRELS.put(k, new FermentingBarrel("CHEESE_PRESS", "Aged Highland Duskwheel Cheese", "OVERFED"));
            return "[CHEESE PRESS] PRESSED CURDS -> AGING HIGHLAND DUSKWHEEL CHEESE!";
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        if (menu.invCounts[slot] > 0) {
            menu.invCounts[slot]--;
            if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
        }
    }
}