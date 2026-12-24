package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.121 bug hunt 4: co-op stays in the Highlands, and fishing lines don't follow you between worlds. */
public class V01121BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String src(String f) throws Exception { return Files.readString(Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine", f)); }

    public static void main(String[] a) throws Exception {
        String social = src("MarshintineSocialGlue.java"), app = src("MarshintineGameApp.java"), veil = src("MarshintineVeilGlue.java");
        int host = social.indexOf("String host(boolean lan)");
        check(host > 0 && social.indexOf("RETURN TO THE HIGHLANDS BEFORE HOSTING", host) > host && social.indexOf("RETURN TO THE HIGHLANDS BEFORE HOSTING", host) < social.indexOf("coop.host(MarshintineCoop.PORT)", host), "hosting can't start outside the Highlands");
        int rec = app.indexOf("boolean riftRecall()");
        int guard = app.indexOf("WON'T PULL YOU ACROSS THE WORLDS WHILE YOU ARE IN CO-OP", rec), spend = app.indexOf("consumeHeld();", rec);
        check(guard > rec && guard < spend, "the Void Heart refuses to cross worlds in co-op, before the shard is spent");
        int sw = veil.indexOf("void switchDimension(int to)");
        check(sw > 0 && veil.indexOf("MarshintineFishingEngine.reset();", sw) > sw, "changing worlds reels a cast line in");
        MarshintineFishingEngine.isLineCast = true; MarshintineFishingEngine.hookWindow = 1f;
        MarshintineFishingEngine.reset();
        check(!MarshintineFishingEngine.isLineCast && MarshintineFishingEngine.hookWindow == 0f, "reset clears the line and the bite");
        System.out.println(fails == 0 ? "ALL " + n + " V01121 CHECKS PASSED" : fails + " OF " + n + " V01121 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
