package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.270 no machine's work in hand carries from one realm into the next. */
public class V01270RealmSwitchTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    public static void main(String[] args) throws Exception {
        long k = MarshintineIndustry.key(10, 64, 10);
        /* a realm with machines mid-work at (10, 64, 10) */
        MarshintineIndustry.BREAKING.put(k, 0.9f); MarshintineIndustry.BREAKER_IDLE.add(k + 1);
        MarshintineIndustry.FELL.put(k, new float[]{0.5f, 1f, 30f, 7f}); MarshintineIndustry.FELLER_IDLE.add(k + 2);
        MarshintineIndustry.BARREL_FILL.put(k, 55f); MarshintineIndustry.GLEANING.put(k, 0.4f); MarshintineIndustry.SETTING.put(k, 0.7f);
        MarshintineIndustry.DRILL.put(k, 0.8f); MarshintineIndustry.CRANKED.put(k, 9f); MarshintineIndustry.REAP.put(k, 0.6f); MarshintineIndustry.TURNED.put(k, 0.3f);
        MarshintineIndustry.CHUTED.put(k, 0.2f); MarshintineIndustry.LINKED.put(k, 0.1f); MarshintineIndustry.FORK_TURN.put(k, true); MarshintineIndustry.HARVESTING.add(k);
        MarshintineFarm.WATERED.put(MarshintineFarm.wkey(10, 64, 10), 500f);
        check("set up: the first realm's work is in hand", MarshintineIndustry.BREAKING.get(k) == 0.9f && MarshintineFarm.watered(10, 64, 10));

        /* another realm opens */
        Path other = Files.createTempDirectory("v01270");
        MarshintineIndustry.open(other);
        MarshintineFarm.reset();
        check("a Rock Breaker at the same place doesn't start 90% through a block", !MarshintineIndustry.BREAKING.containsKey(k) && MarshintineIndustry.BREAKER_IDLE.isEmpty());
        check("nor a Timber Feller with the other realm's felled count", MarshintineIndustry.FELL.isEmpty() && MarshintineIndustry.FELLER_IDLE.isEmpty());
        check("nor a Rain Barrel with the other realm's rain", MarshintineIndustry.BARREL_FILL.isEmpty());
        check("nor the gleaner, setter, bore, crank, harvester, turntable, chute, link or fork", MarshintineIndustry.GLEANING.isEmpty() && MarshintineIndustry.SETTING.isEmpty() && MarshintineIndustry.DRILL.isEmpty()
            && MarshintineIndustry.CRANKED.isEmpty() && MarshintineIndustry.REAP.isEmpty() && MarshintineIndustry.HARVESTING.isEmpty() && MarshintineIndustry.TURNED.isEmpty()
            && MarshintineIndustry.CHUTED.isEmpty() && MarshintineIndustry.LINKED.isEmpty() && MarshintineIndustry.FORK_TURN.isEmpty());
        check("nor a watered bed from the other realm", !MarshintineFarm.watered(10, 64, 10));

        /* what is saved still comes back */
        Path dir = Files.createTempDirectory("v01270b");
        MarshintineIndustry.open(dir);
        MarshintineIndustry.Box b = MarshintineIndustry.box(MarshintineStorage.chestKey(3, 64, 3)); b.in = 171; b.inCount = 5;
        MarshintineIndustry.save();
        MarshintineIndustry.open(dir);
        check("a millstone's load still loads with its realm", MarshintineIndustry.box(MarshintineStorage.chestKey(3, 64, 3)).inCount == 5);
        System.out.println("V01270RealmSwitchTest: " + pass + " passed, " + fail + " failed");
        if (fail == 0) System.out.println("ALL V01270 REALM SWITCH CHECKS PASSED");
        else System.exit(1);
    }
}
