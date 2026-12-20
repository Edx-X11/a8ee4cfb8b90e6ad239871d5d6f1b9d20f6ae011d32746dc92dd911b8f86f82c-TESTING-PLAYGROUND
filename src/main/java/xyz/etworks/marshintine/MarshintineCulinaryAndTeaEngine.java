package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineCulinaryAndTeaEngine {

    public static class Dish {
        public final String name;
        public final int primaryIngredient;
        public final int secondaryIngredient; // 0 if single-ingredient
        public final int outputItemId;
        public final int outputCount;
        public final float saturationBoost;

        public Dish(String name, int primaryIngredient, int secondaryIngredient, int outputItemId, int outputCount, float saturationBoost) {
            this.name = name;
            this.primaryIngredient = primaryIngredient;
            this.secondaryIngredient = secondaryIngredient;
            this.outputItemId = outputItemId;
            this.outputCount = outputCount;
            this.saturationBoost = saturationBoost;
        }
    }

    public static final List<Dish> MENU = new ArrayList<>();

    static {
        // Multi-ingredient Highland farm dishes & hot teas cooked at Campfires (72) or Rose Kilns (39)
        MENU.add(new Dish("Hot Roseberry & Nettle Tea",   102, 100, 47, 2, 16.0f));
        MENU.add(new Dish("Highland Oat & Berry Porridge",100, 102, 47, 3, 18.0f));
        MENU.add(new Dish("Loch Trout & Herb Feast",      46,  100, 47, 3, 20.0f));
        MENU.add(new Dish("Spiced Highland Apple Pie",    24,  100, 47, 3, 18.0f));
        MENU.add(new Dish("Pressed Highland Paper Bundle",99,  99,  40, 3, 0.0f));
    }

    public static Dish tryCookHeartyDish(BetaMenuSystem menu, int selectedSlot) {
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (heldId == 0 || menu.invCounts[selectedSlot] <= 0) return null;

        for (Dish d : MENU) {
            if (d.primaryIngredient != heldId) continue;
            if (d.secondaryIngredient == 0) continue;

            // Locate secondary ingredient anywhere in inventory
            int secSlot = -1;
            for (int i = 0; i < menu.invIds.length; i++) {
                int id = menu.invIds[i] & 0xFFFF;
                int minNeeded = (i == selectedSlot) ? 2 : 1;
                if (id == d.secondaryIngredient && menu.invCounts[i] >= minNeeded) {
                    secSlot = i;
                    break;
                }
            }
            if (secSlot == -1) continue;

            // Consume both ingredients
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }

            menu.invCounts[secSlot]--;
            if (menu.invCounts[secSlot] <= 0) { menu.invIds[secSlot] = 0; menu.invCounts[secSlot] = 0; }

            menu.addItem((byte) d.outputItemId, d.outputCount);
            RecipeUnlockJournal.unlock(d.name, "CULINARY");
            return d;
        }
        return null;
    }
}