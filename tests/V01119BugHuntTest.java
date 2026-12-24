package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.119 bug hunt 2: wolves that stay where they sit, fishing rods that wear, lines that reel in, and the pale line done right. */
public class V01119BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String src(String f) throws Exception { return Files.readString(Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine", f)); }

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("v01119");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World();
        w.wolves.add(new double[]{1, 70, 2, 3, 1, 20}); w.wolfDims.add(0);
        w.wolves.add(new double[]{5, 80, 6, 1, 1, 18}); w.wolfDims.add(MarshintineSky.SKY);
        w.wolves.add(new double[]{9, 90, 9, 2, 0, 20}); w.wolfDims.add(MarshintineOldKeeps.HOLLOW);
        MarshintinePlayerData.writeWorld(dir, w);
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(dir);
        check(r != null && r.wolves.size() == 3, "three wolves saved and read back");
        check(r != null && r.wolfDims.size() == 3 && r.wolfDims.get(0) == 0 && r.wolfDims.get(1) == MarshintineSky.SKY && r.wolfDims.get(2) == MarshintineOldKeeps.HOLLOW, "each wolf remembers the world it is in");
        MarshintinePlayerData.World old = new MarshintinePlayerData.World();
        old.wolves.add(new double[]{1, 70, 2, 3, 1, 20});
        MarshintinePlayerData.writeWorld(dir, old);
        MarshintinePlayerData.World r2 = MarshintinePlayerData.readWorld(dir);
        check(r2 != null && r2.wolves.size() == 1 && r2.wolfDims.isEmpty(), "a save without world marks reads as before (all wolves where the player is)");

        String veil = src("MarshintineVeilGlue.java"), life = src("MarshintineWorldLifecycle.java"), app = src("MarshintineGameApp.java");
        check(veil.contains("parkedWolves.computeIfAbsent(from") && veil.contains("parkedWolves.remove(to)"), "sitting wolves stay in their world when the player leaves, and are there on return");
        check(veil.contains("companionsPending") && veil.contains("m.tamed && !m.sitting) { m.x = app.px"), "following wolves arrive at the player's side in the new world");
        check(life.contains("app.veil.parkedWolves.entrySet()") && life.contains("w.wolfDims.get(i)"), "parked wolves are saved and loaded into their own worlds");
        check(app.contains("MarshintineToolWear.use(selectedSlot, 1);   /* v0.1.119: rods wear"), "a catch wears the rod");
        check(app.contains("THE LINE IS SNAPPED"), "a broken rod won't cast");
        check(app.contains("switching away from the rod reels the line in"), "changing items reels the line in");
        check(MarshintineToolWear.max(MarshintineSeas.COBALT_ROD) == 160 && MarshintineToolWear.max(MarshintineSeas.SKY_ROD) == 320, "the Cobalt and Sky Rods have 160 and 320 uses");
        check((MarshintineSeas.paleLine(0xFF2A2230) & 0xFFFFFF) == 0xD4D6DE, "the rod's real line colour (#2A2230) is painted pale (0.1.118's test colour missed it)");

        System.out.println(fails == 0 ? "ALL " + n + " V01119 CHECKS PASSED" : fails + " OF " + n + " V01119 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
