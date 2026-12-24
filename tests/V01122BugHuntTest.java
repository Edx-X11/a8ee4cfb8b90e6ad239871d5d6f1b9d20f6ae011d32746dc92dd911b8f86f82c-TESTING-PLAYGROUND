package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.122 bug hunt 5: each world keeps its own chests (they were keyed by position alone). */
public class V01122BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    public static void main(String[] a) throws Exception {
        BetaMenuSystem m = new BetaMenuSystem(Files.createTempDirectory("v01122"));
        MarshintineStorage.dimension = 0;
        check(MarshintineStorage.chestKey(10, 64, -3).equals("10,64,-3"), "Highland chests keep their old keys (saves still match)");
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        String hk = MarshintineStorage.chestKey(10, 64, -3);
        check(!hk.equals("10,64,-3") && MarshintineStorage.keyDimension(hk) == MarshintineOldKeeps.HOLLOW && MarshintineStorage.plainKey(hk).equals("10,64,-3"), "a Hollow chest has its own key (" + hk + ")");
        MarshintineStorage.dimension = 0;
        m.chestIds.put("10,64,-3", new int[27]); m.chestIds.get("10,64,-3")[0] = 85;
        m.chestCounts.put("10,64,-3", new int[27]); m.chestCounts.get("10,64,-3")[0] = 5;
        MarshintineStorage.dimension = MarshintineSky.SKY;
        String sk = MarshintineStorage.chestKey(10, 64, -3);
        m.chestIds.put(sk, new int[27]); m.chestCounts.put(sk, new int[27]);
        MarshintineStorage.adopt(m, sk);
        check(m.chestIds.get(sk)[0] == 0 && m.chestIds.get("10,64,-3")[0] == 85, "a Sky chest with its own record doesn't take the Highland chest's");
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        MarshintineStorage.legacyKeys = true;   /* v0.1.123: adoption only happens for a realm last saved before per-world keys */
        MarshintineStorage.adopt(m, hk);
        MarshintineStorage.legacyKeys = false;
        check(m.chestIds.containsKey(hk) && m.chestIds.get(hk)[0] == 85 && !m.chestIds.containsKey("10,64,-3"), "an old save's chest is adopted by the world it's opened in, once");
        MarshintineStorage.dimension = 0;
        m.chestIds.put("1,1,1", new int[27]);
        List<String> near0 = MarshintineStorage.nearbyContainers(null, m.chestIds.keySet(), 1, 1, 1, 100);
        check(near0.contains("1,1,1") && !near0.contains(hk) && !near0.contains(sk), "quick-stack in the Highlands only sees Highland containers");
        MarshintineStorage.dimension = MarshintineOldKeeps.HOLLOW;
        List<String> nearH = MarshintineStorage.nearbyContainers(null, m.chestIds.keySet(), 10, 64, -3, 100);
        check(nearH.contains(hk) && !nearH.contains("1,1,1") && !nearH.contains(sk), "quick-stack in the Hollow only sees the Hollow's");
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        MarshintineLootEngine.registerLootChest(4, 70, 4, "marshintine:village_hut");
        check(MarshintineLootEngine.PENDING_CHEST_LOOT.containsKey(MarshintineStorage.chestKey(4, 70, 4)), "loot placed by the Hollow's generator is filed under the Hollow");
        MarshintineLootEngine.PENDING_CHEST_LOOT.clear();
        MarshintineLootEngine.PENDING_CHEST_LOOT.put("5,70,5", "marshintine:village_hut");
        check(MarshintineLootEngine.rollChestLootIfPending(5, 70, 5, 1L) != null && MarshintineLootEngine.PENDING_CHEST_LOOT.isEmpty(), "unopened loot from an older save still rolls in its world");
        MarshintineStorage.dimension = 0;
        System.out.println(fails == 0 ? "ALL " + n + " V01122 CHECKS PASSED" : fails + " OF " + n + " V01122 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
