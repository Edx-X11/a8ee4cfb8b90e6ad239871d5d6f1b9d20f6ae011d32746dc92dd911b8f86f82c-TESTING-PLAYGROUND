package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineTeaTalesEngine {

    public static class TeaVariety {
        public final String name;
        public final String effectId;
        public final int amplifier;
        public final float durationSec;

        public TeaVariety(String name, String effectId, int amplifier, float durationSec) {
            this.name = name;
            this.effectId = effectId;
            this.amplifier = amplifier;
            this.durationSec = durationSec;
        }
    }

    public static final List<TeaVariety> TEAS = Arrays.asList(
        new TeaVariety("Scottish Heather Black Tea", "VIGOROUS",        1, 120f),
        new TeaVariety("Highland Spring Green Tea",  "REGENERATION",    1, 90f),
        new TeaVariety("Ceremonial Matcha Latte",    "SWIFTNESS",       2, 120f),
        new TeaVariety("Spiced Highland Chai Latte", "STRENGTH",        1, 120f),
        new TeaVariety("Bergamot Earl Grey Tea",     "NIGHT_VISION",    1, 150f),
        new TeaVariety("Soothing Chamomile Tea",     "OVERFED",         2, 180f),
        new TeaVariety("Cinnamon Hearth Tea",        "FIRE_RESISTANCE", 1, 120f),
        new TeaVariety("E_DX Rose Hibiscus Tea",     "REGENERATION",    2, 120f),
        new TeaVariety("Butterfly Pea Indigo Tea",   "LEAPING",         2, 120f),
        new TeaVariety("Tapioca Boba Pearl Tea",     "OVERFED",         2, 150f),
        new TeaVariety("Amethyst Galaxy Starlight Tea","SLOW_FALLING",  1, 150f),
        new TeaVariety("Iced Loch Mint Refresher",   "WATER_BREATHING", 1, 150f)
    );

    public static int selectedTeaIndex = 0;

    public static void cycleTeaVariety() {
        selectedTeaIndex = (selectedTeaIndex + 1) % TEAS.size();
    }

    public static String getSelectedTeaName() {
        return TEAS.get(selectedTeaIndex).name;
    }

    // Steep a Tea Mug at a Campfire (72) or Rose Kiln (8) while holding Paper Mug (143) + Heather Tea Leaves (100)
    public static String tryBrewAndDrinkTea(byte targetBlock, BetaMenuSystem menu, int selectedSlot) {
        if ((targetBlock != 72 && targetBlock != 8) || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId != 143 || menu.invCounts[selectedSlot] <= 0) return null;

        int leafSlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            int id = menu.invIds[i] & 0xFFFF;
            if ((id == 100 || id == 102) && menu.invCounts[i] > 0) { leafSlot = i; break; }
        }
        if (leafSlot == -1) return null;

        consumeOne(menu, selectedSlot);
        consumeOne(menu, leafSlot);

        TeaVariety tea = TEAS.get(selectedTeaIndex);
        MarshintineAlchemyAndEffects.apply(tea.effectId, tea.name, tea.amplifier, tea.durationSec);
        RecipeUnlockJournal.unlock(tea.name, "TEA_HOUSE");
        return "[TEA HOUSE] STEEPED & DRANK " + tea.name.toUpperCase() + " (" + tea.effectId + " FOR " + (int) tea.durationSec + "s)!";
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        menu.invCounts[slot]--;
        if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
    }
}