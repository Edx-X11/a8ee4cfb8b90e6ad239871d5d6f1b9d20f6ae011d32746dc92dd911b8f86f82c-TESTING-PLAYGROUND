package xyz.etworks.marshintine;

import java.util.*;

public class MarshintineSmeltingEngine {

    public static class SmeltRecipe {
        public final int inputId;
        public final int outputId;
        public final int outputCount;
        public final boolean campfireAllowed;
        public final String label;

        public SmeltRecipe(int inputId, int outputId, int outputCount, boolean campfireAllowed, String label) {
            this.inputId = inputId;
            this.outputId = outputId;
            this.outputCount = outputCount;
            this.campfireAllowed = campfireAllowed;
            this.label = label;
        }
    }

    public static final Map<Integer, SmeltRecipe> RECIPES = new LinkedHashMap<>();

    static {
        // Campfire + Rose Kiln culinary recipes
        register(46, 47, 1, true,  "Fresh Loch Trout -> Golden Highland Roast");
        register(102, 47, 2, true, "Sweet Roseberries -> Warm Berry Compote Roast + Vitality");
        register(24, 47, 1, true,  "Highland Apple -> Baked Highland Apple Roast");
        register(460, 461, 1, true, "Tattie -> Baked Tattie");   // v0.1.71
        register(4, 13, 2, true,   "Highland Log -> Rose Torch Charcoal");

        // Rose Kiln mineral & alloy smelting recipes
        register(83, 85, 1, false, "Deep Cobalt Ore -> Cobalt Ingot");
        register(84, 86, 2, false, "Deep Amethyst Ore -> Highland Amethyst");
        register(7,  87, 1, false, "Rose Crystal -> Rose Gold Ingot");
        register(98, 66, 1, false, "Highland Gravel -> Slate Wall Masonry");
        register(94, 1,  1, false, "Lush Cave Moss -> Highland Turf");
    }

    public static void register(int inputId, int outputId, int outputCount, boolean campfireAllowed, String label) {
        RECIPES.put(inputId, new SmeltRecipe(inputId, outputId, outputCount, campfireAllowed, label));
    }

    // Attempts to smelt/cook 1 item from the player's active slot when right-clicking Campfire (72) or Rose Kiln (39)
    public static SmeltRecipe tryInteractSmelt(byte targetBlockId, BetaMenuSystem menu, int selectedSlot) {
        if (targetBlockId != 72 && targetBlockId != 39) return null;
        if (menu == null || selectedSlot < 0 || selectedSlot >= menu.invIds.length) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        int heldCount = menu.invCounts[selectedSlot];
        if (heldId == 0 || heldCount <= 0) return null;

        SmeltRecipe rec = RECIPES.get(heldId);
        if (rec == null) return null;
        if (targetBlockId == 72 && !rec.campfireAllowed) return null;

        // Consume 1 input item and grant smelted output
        menu.invCounts[selectedSlot]--;
        if (menu.invCounts[selectedSlot] <= 0) {
            menu.invIds[selectedSlot] = 0;
            menu.invCounts[selectedSlot] = 0;
        }
        menu.giveOrDrop(rec.outputId, rec.outputCount);
        RecipeUnlockJournal.unlock(rec.label, "SMELTING");
        return rec;
    }
}