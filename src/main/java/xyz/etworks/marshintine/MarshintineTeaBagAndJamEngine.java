package xyz.etworks.marshintine;

public class MarshintineTeaBagAndJamEngine {

    public static int pressedTeaBags = 0;

    public static void reset() {
        pressedTeaBags = 0;
    }

    // 1. Press Tea Bags at Crafting Table (11) using Paper (143) + Heather Fern (100) or Cherry Leaves (97)
    public static String tryPressTeaBags(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if (targetBlock != 11 || menu == null) return null;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held != 100 && held != 97) return null;

        int paperSlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            if ((menu.invIds[i] & 0xFFFF) == 143 && menu.invCounts[i] > 0) { paperSlot = i; break; }
        }
        if (paperSlot == -1) return null;

        consumeOne(menu, selectedSlot);
        consumeOne(menu, paperSlot);
        pressedTeaBags += 3;
        RecipeUnlockJournal.unlock("Pressed Highland Tea Bags", "TEA_HOUSE");
        return "[TEA HOUSE] PRESSED 3x PORTABLE TEA BAGS (" + pressedTeaBags + " IN POUCH)!";
    }

    // 2. Steep a Pressed Tea Bag at Campfire (72) or Crystal Lamp (49) with bare hand (0) or Paper Mug (143)
    public static String trySteepTeaBag(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if ((targetBlock != 72 && targetBlock != 49) || pressedTeaBags <= 0 || menu == null) return null;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held != 0 && held != 143) return null;

        pressedTeaBags--;
        MarshintineTeaTalesEngine.TeaVariety tea = MarshintineTeaTalesEngine.TEAS.get(MarshintineTeaTalesEngine.selectedTeaIndex);
        MarshintineAlchemyAndEffects.apply(tea.effectId, tea.name, tea.amplifier, tea.durationSec);
        return "[TEA HOUSE] STEEPED TEA BAG: " + tea.name.toUpperCase() + " (" + pressedTeaBags + " BAGS LEFT)!";
    }

    // 3. Preserve Jam Jars at Rose Kiln (8) using Highland Apple (24) + Sweet Roseberries (102)
    public static String tryPreserveJamJar(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if (targetBlock != 8 || menu == null) return null;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held != 24) return null;

        int berrySlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            if ((menu.invIds[i] & 0xFFFF) == 102 && menu.invCounts[i] > 0) { berrySlot = i; break; }
        }
        if (berrySlot == -1) return null;

        consumeOne(menu, selectedSlot);
        consumeOne(menu, berrySlot);
        menu.giveOrDrop(47, 2);
        MarshintineAlchemyAndEffects.apply("OVERFED", "Spiced Rosehip & Apple Jam", 2, 150f);
        RecipeUnlockJournal.unlock("Spiced Rosehip & Apple Jam", "GASTRONOMY");
        return "[GASTRONOMY] SEALED 2x SPICED ROSEHIP & APPLE JAM JARS (+150s OVERFED)!";
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        menu.invCounts[slot]--;
        if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
    }
}