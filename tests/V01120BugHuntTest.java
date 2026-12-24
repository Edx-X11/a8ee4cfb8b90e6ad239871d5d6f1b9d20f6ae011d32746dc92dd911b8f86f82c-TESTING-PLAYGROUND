package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.120 bug hunt 3: a death far from home that changed worlds mid-loop, the Hollow's void rescue after such a death, and fall damage carried through teleports. */
public class V01120BugHuntTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static String src(String f) throws Exception { return Files.readString(Path.of(TestPaths.p("/home/claude/work/proj"), "src/main/java/xyz/etworks/marshintine", f)); }
    static int count(String s, String what) { int c = 0, i = 0; while ((i = s.indexOf(what, i)) >= 0) { c++; i += what.length(); } return c; }

    public static void main(String[] a) throws Exception {
        String app = src("MarshintineGameApp.java"), veil = src("MarshintineVeilGlue.java");
        int home = app.indexOf("void homeForRespawn()"), body = app.indexOf("}", home);
        check(home > 0 && !app.substring(home, body).contains("switchDimension"), "a death only marks the journey home; it doesn't change worlds on the spot");
        int fin = app.indexOf("void finishHomeRespawn()");
        check(fin > 0 && app.indexOf("veil.switchDimension(MarshintineMistyVeil.OVERWORLD)", fin) > fin && app.indexOf("px = spawnX", fin) > fin, "the journey home happens later and lands at the respawn point");
        int tick = app.indexOf("finishHomeRespawn();   /* v0.1.120 */"), sync = app.indexOf("MarshintineBaubles.sync(menu.baubleIds", tick);
        check(tick > 0 && sync > tick && sync - tick < 200, "it runs at the top of the tick, outside every loop over the mobs");
        int rescue = veil.indexOf("app.hurtPlayerBy(6f, \"void\"");
        check(rescue > 0 && veil.indexOf("app.homePending ||", rescue) > rescue && veil.indexOf("app.homePending ||", rescue) < veil.indexOf("app.px = a[0]", rescue), "if the void's price kills you, the Hollow doesn't also drop you at its arrival point");
        check(count(veil, "app.peakFallY = app.py; app.wasAirborne = false;") >= 5, "every teleport in the Veil, Hollow and Sky gates clears the fall in progress (" + count(veil, "app.peakFallY = app.py; app.wasAirborne = false;") + ")");
        System.out.println(fails == 0 ? "ALL " + n + " V01120 CHECKS PASSED" : fails + " OF " + n + " V01120 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
