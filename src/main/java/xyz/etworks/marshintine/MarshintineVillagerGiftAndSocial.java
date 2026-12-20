package xyz.etworks.marshintine;

public class MarshintineVillagerGiftAndSocial {

    // Gifting Cherry Blossoms (97), Highland Apples (24), or Golden Roasts (47) boosts Village Renown!
    public static String tryGiftItemToVillager(MarshintineVillagerEntity.Villager v, BetaMenuSystem menu, int selectedSlot) {
        if (v == null || menu == null) return null;
        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        if (menu.invCounts[selectedSlot] <= 0) return null;

        int renownGain = 0;
        if (heldId == 97) renownGain = 6;       // Cherry Blossom bough
        else if (heldId == 24) renownGain = 5;  // Highland Apple
        else if (heldId == 47) renownGain = 8;  // Golden Highland Roast

        if (renownGain <= 0) return null;

        menu.invCounts[selectedSlot]--;
        if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }

        MarshintineVillagerReputation.addRenown(renownGain);
        if (MarshintineVillagerReputation.renownScore >= 40 && Math.random() < 0.35) {
            menu.addItem((byte) 82, 1); // Highland Lantern token of friendship
            return "[VILLAGE] " + v.name.toUpperCase() + " LOVED YOUR GIFT (+" + renownGain + " RENOWN) & GIFTED A HIGHLAND LANTERN!";
        }
        return "[VILLAGE] " + v.name.toUpperCase() + " THANKED YOU WARMLY (+" + renownGain + " RENOWN | RANK: " + MarshintineVillagerReputation.getRankTitle() + ")!";
    }
}