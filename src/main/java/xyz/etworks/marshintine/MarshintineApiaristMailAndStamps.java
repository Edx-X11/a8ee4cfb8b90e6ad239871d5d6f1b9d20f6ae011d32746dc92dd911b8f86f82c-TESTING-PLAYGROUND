package xyz.etworks.marshintine;

public class MarshintineApiaristMailAndStamps {

    public static int lettersDispatched = 0;

    private static final String[] CROFTER_RECIPIENTS = {
        "Apiarist Fiona (Loch Lomond)",
        "Forester Hamish (Cairngorm)",
        "Lepidopterist Isla (Glen Coe)",
        "Master Alchemist Morag (Inverness)"
    };

    // Mail an Apiculture/Arboriculture parcel using Paper (143) + a Bee/Forestry item at a Crafting Table (11) or via /mail
    public static String dispatchHighlandParcel(BetaMenuSystem menu) {
        if (menu == null) return "Inventory unavailable.";

        int paperSlot = -1;
        int parcelSlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            int id = menu.invIds[i] & 0xFFFF;
            if (id == 143 && menu.invCounts[i] > 0 && paperSlot == -1) paperSlot = i;
            else if ((id == 102 || id == 97 || id == 100 || id == 30 || id == 47) && menu.invCounts[i] > 0 && parcelSlot == -1) parcelSlot = i;
        }

        if (paperSlot == -1 || parcelSlot == -1) {
            return "[POST OFFICE] NEED PAPER (143) + HONEY/BERRY/WOOL/BLOSSOM PARCEL TO STAMP & MAIL!";
        }

        consumeOne(menu, paperSlot);
        consumeOne(menu, parcelSlot);

        String recipient = CROFTER_RECIPIENTS[lettersDispatched % CROFTER_RECIPIENTS.length];
        lettersDispatched++;

        // Return stamped trade reward in the mail!
        int[] rewards = { 87, 86, 85, 92 }; // Rose Gold Ingot, Highland Amethyst, Cobalt Ingot, Infernal Loot Bag
        String[] rewardNames = { "Rose Gold Ingot (87)", "Highland Amethyst (86)", "Cobalt Ingot (85)", "Infernal Loot Bag (92)" };
        int idx = (lettersDispatched - 1) % rewards.length;
        menu.addItem((byte) rewards[idx], 1);

        return "[POST OFFICE] MAILED STAMPED PARCEL TO " + recipient.toUpperCase() + " -> RECEIVED " + rewardNames[idx].toUpperCase() + "!";
    }

    private static void consumeOne(BetaMenuSystem menu, int slot) {
        menu.invCounts[slot]--;
        if (menu.invCounts[slot] <= 0) { menu.invIds[slot] = 0; menu.invCounts[slot] = 0; }
    }
}