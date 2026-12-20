package xyz.etworks.marshintine;

public class MarshintineLochFishingFromBoat {

    private static float trawlTimer = 18.0f;

    public static void tickBoatTrawling(float dt) {
        MarshintineBoatEntity.Boat aboard = MarshintineBoatEntity.getAboardBoat();
        if (aboard == null || !aboard.hull.hasCargoHold) return;
        if (Math.hypot(aboard.vx, aboard.vz) < 2.5) return;

        trawlTimer -= dt;
        if (trawlTimer <= 0f) {
            trawlTimer = 22.0f;
            for (int i = 0; i < aboard.holdIds.length; i++) {
                if (aboard.holdIds[i] == 0 || (aboard.holdIds[i] == 46 && aboard.holdCounts[i] < 64)) {
                    aboard.holdIds[i] = 46; // Fresh Loch Trout netted while sailing!
                    aboard.holdCounts[i]++;
                    break;
                }
            }
        }
    }
}