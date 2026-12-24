package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.125 bug hunt 8 (the last): a second, dead respawn path removed, and the showcase starts in the right world. */
public class V01125BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String src(String f) throws Exception { return Files.readString(Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine", f)); }

    public static void main(String[] a) throws Exception {
        String app = src("MarshintineGameApp.java");
        check(!app.contains("DROWNED IN A HIGHLAND LOCH - RESPAWNED AT BED"), "the old second respawn path (no hunger reset, no fall reset) is gone");
        check(app.contains("hurtPlayer(2, \"DROWNED IN A HIGHLAND LOC"), "drowning still hurts through hurtPlayer, so it respawns like every other death");
        int deaths = 0, i = 0; while ((i = app.indexOf("MarshintineExperience.died()", i)) >= 0) { deaths++; i++; }
        check(deaths == 1, "there is one death path in the game (" + deaths + ")");
        check(src("MarshintineShowcase.java").contains("if (dimension != g.veil.dimension) g.veil.switchDimension(dimension);"), "a showcase script with no world set starts in the Highlands");
        System.out.println(fails == 0 ? "ALL " + n + " V01125 CHECKS PASSED" : fails + " OF " + n + " V01125 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
