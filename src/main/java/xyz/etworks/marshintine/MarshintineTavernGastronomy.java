package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineTavernGastronomy {

    public static class FeastRecipe {
        public final String name;
        public final int ingA;
        public final int ingB;
        public final int yieldCount;
        public final String bonusEffect;

        public FeastRecipe(String name, int ingA, int ingB, int yieldCount, String bonusEffect) {
            this.name = name;
            this.ingA = ingA;
            this.ingB = ingB;
            this.yieldCount = yieldCount;
            this.bonusEffect = bonusEffect;
        }
    }

    public static final List<FeastRecipe> FEASTS = Arrays.asList(
        new FeastRecipe("E_DX Rosehip & Berry Tart",     102, 24,  3, "REGENERATION"),
        new FeastRecipe("Loch Trout Salmon Chowder",     46,  100, 3, "WATER_BREATHING"),
        new FeastRecipe("Highland Barley & Beef Stew",   47,  100, 3, "OVERFED"),
        new FeastRecipe("Maple Rye Pancakes",            100, 102, 3, "VIGOROUS"),
        new FeastRecipe("Forager's Grand Platter",       24,  100, 4, "OVERFED")
    );

    public static FeastRecipe tryPrepareFeast(BetaMenuSystem menu, int selectedSlot) {
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;
        int held = menu.invIds[selectedSlot] & 0xFFFF;
        if (held == 0 || menu.invCounts[selectedSlot] <= 0) return null;

        for (FeastRecipe f : FEASTS) {
            if (f.ingA != held) continue;
            int slotB = -1;
            for (int i = 0; i < menu.invIds.length; i++) {
                int id = menu.invIds[i] & 0xFFFF;
                int min = (i == selectedSlot) ? 2 : 1;
                if (id == f.ingB && menu.invCounts[i] >= min) { slotB = i; break; }
            }
            if (slotB == -1) continue;

            consumeOne(menu, selectedSlot);
            consumeOne(menu, slotB);
            menu.addItem((byte) 47, f.yieldCount);
            MarshintineAlchemyAndEffects.apply(f.bonusEffect, f.name, 2, 180f);
            RecipeUnlockJournal.unlock(f.name, "TAVERN_FEAST");
            return f;
        }
        return null;
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        menu.invCounts[slot]--;
        if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
    }
}