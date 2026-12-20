package xyz.etworks.marshintine;

public class MarshintineVillagerQuestBoard {

    public static class Errand {
        public final String title;
        public final int requiredItemId;
        public final int requiredCount;
        public final int rewardItemId;
        public final int rewardCount;

        public Errand(String title, int reqId, int reqCnt, int rewId, int rewCnt) {
            this.title = title;
            this.requiredItemId = reqId;
            this.requiredCount = reqCnt;
            this.rewardItemId = rewId;
            this.rewardCount = rewCnt;
        }
    }

    private static final Errand[] ERRANDS = {
        new Errand("Harvest 5x Sweet Roseberries for the Apiarist", 102, 5, 87, 2),
        new Errand("Catch 3x Fresh Loch Trout for the Tavern",       46,  3, 86, 2),
        new Errand("Gather 6x Heather Barley for the Crofter",       100, 6, 85, 2),
        new Errand("Mine 2x Rose Crystals for the Cairn Scholar",    7,   2, 93, 1)
    };

    public static int activeIndex = 0;

    public static Errand getCurrentErrand() {
        return ERRANDS[Math.floorMod(activeIndex, ERRANDS.length)];
    }

    public static String tryTurnInOrInspect(BetaMenuSystem menu) {
        Errand e = getCurrentErrand();
        if (menu == null) return "[QUEST] " + e.title;

        int foundSlot = -1;
        for (int i = 0; i < menu.invIds.length; i++) {
            if ((menu.invIds[i] & 0xFFFF) == e.requiredItemId && menu.invCounts[i] >= e.requiredCount) {
                foundSlot = i;
                break;
            }
        }

        if (foundSlot != -1) {
            menu.invCounts[foundSlot] -= e.requiredCount;
            if (menu.invCounts[foundSlot] <= 0) { menu.invIds[foundSlot] = 0; menu.invCounts[foundSlot] = 0; }
            menu.addItem((byte) e.rewardItemId, e.rewardCount);
            MarshintineVillagerReputation.addRenown(15);
            activeIndex++;
            return "[QUEST COMPLETE] " + e.title.toUpperCase() + " -> REWARDED x" + e.rewardCount + " (+15 RENOWN)!";
        }
        return "[ACTIVE QUEST] " + e.title + " (Bring items & Shift+Right-Click any Villager to turn in!)";
    }
}