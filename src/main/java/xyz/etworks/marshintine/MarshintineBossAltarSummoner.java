package xyz.etworks.marshintine;

public class MarshintineBossAltarSummoner {

    // Awakens an Underground Boss ONLY when right-clicking a Rose Crystal (7) on Slate Wall (66) underground (by <= 42)!
    public static String trySummonUndergroundBoss(InfiniteChunkWorld world, int bx, int by, int bz, BetaMenuSystem menu, int selectedSlot) {
        if (world == null || menu == null) return null;
        if (by > 42) return null; // Strictly underground boss arenas only!
        if (world.getBlock(bx, by, bz) != 7 || world.getBlock(bx, by - 1, bz) != 66) return null;

        int heldId = menu.invIds[selectedSlot] & 0xFFFF;
        MarshintineUndergroundBossRegistry.BossKind chosen = null;
        if (heldId == 85) chosen = MarshintineUndergroundBossRegistry.BossKind.CAIRNGORM_GOLEM;
        else if (heldId == 86) chosen = MarshintineUndergroundBossRegistry.BossKind.ABYSSAL_LEVIATHAN;
        else if (heldId == 96) chosen = MarshintineUndergroundBossRegistry.BossKind.SULFUR_SOVEREIGN;
        else if (heldId == 87) chosen = MarshintineUndergroundBossRegistry.BossKind.ROSE_ARCHON;
        if (chosen == null) return null;

        if (menu.invCounts[selectedSlot] > 0) {
            menu.invCounts[selectedSlot]--;
            if (menu.invCounts[selectedSlot] <= 0) { menu.invIds[selectedSlot] = 0; menu.invCounts[selectedSlot] = 0; }
        }
        world.setBlock(bx, by, bz, (byte) 0);

        MarshintineBossEntity.Boss boss = new MarshintineBossEntity.Boss(chosen, bx + 0.5, by - 1.0, bz + 0.5);
        MarshintineBossEntity.ACTIVE_BOSSES.add(boss);
        MarshintineAcousticsEngine.playSynthesizedTone(110.0, 0.55, true);
        return "[BOSS ARENA] AWAKENED SUBTERRANEAN GUARDIAN: " + chosen.title.toUpperCase() + " (" + (int) chosen.maxHp + " HP)!";
    }
}