package xyz.etworks.marshintine;

public class MarshintineBossLootAndRelics {

    public static String grantBossVictoryRewards(MarshintineBossEntity.Boss boss, BetaMenuSystem menu) {
        if (menu != null) {
            menu.addItem((byte) boss.kind.primaryTrophyId, 1);
            menu.addItem((byte) 87, 3); // 3x Rose Gold Ingots
            menu.addItem((byte) 7, 1);  // 1x Rose Crystal
        }
        MarshintineVillagerReputation.addRenown(25);
        MarshintineVillagerPersistence.save();
        RecipeUnlockJournal.unlock("Slain: " + boss.kind.title, "BOSS_TROPHY");
        MarshintineAcousticsEngine.playSynthesizedTone(523.25, 0.35, true);
        return "[BOSS DEFEATED] " + boss.kind.title.toUpperCase() + " VANQUISHED! TROPHY + 3x ROSE GOLD + 25 RENOWN!";
    }
}