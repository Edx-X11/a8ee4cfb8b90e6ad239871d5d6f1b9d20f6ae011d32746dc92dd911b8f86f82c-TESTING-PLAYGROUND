package xyz.etworks.marshintine;

public class MarshintineVillagerReputation {

    public static int renownScore = 0; // -50..+100
    public static int tradesCompleted = 0;

    public static void reset() {
        renownScore = 0;
        tradesCompleted = 0;
    }

    public static void addRenown(int delta) {
        renownScore = Math.max(-50, Math.min(100, renownScore + delta));
    }

    public static String getRankTitle() {
        if (renownScore >= 60) return "HERO OF THE HIGHLANDS";
        if (renownScore >= 25) return "TRUSTED CLAN FRIEND";
        if (renownScore >= 5)  return "WELCOME TRAVELLER";
        if (renownScore < 0)   return "WARY STRANGER";
        return "GLEN VISITOR";
    }

    // High renown reduces trade item requirements by 1 (minimum 1)
    public static int getAdjustedBuyCount(int baseCount) {
        if (renownScore >= 25 && baseCount > 1) return baseCount - 1;
        return baseCount;
    }
}