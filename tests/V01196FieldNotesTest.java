package xyz.etworks.marshintine;

import java.nio.file.*;

/** v0.1.196 RBIFlickers pages and Field Notes (the F3 screen, with the frame wheel). */
public class V01196FieldNotesTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }

    public static void main(String[] args) throws Exception {
        check("four Field Notes pages", MarshintineFieldNotes.PAGES.length == 4 && "PROFILER".equals(MarshintineFieldNotes.PAGES[3]));
        GameOptions.fieldNotesPage = 0; for (int i = 0; i < 4; i++) MarshintineFieldNotes.cycle();
        check("F3+P cycles and wraps", GameOptions.fieldNotesPage == 0);
        MarshintineFieldNotes.cycle(); check("next page", GameOptions.fieldNotesPage == 1); GameOptions.fieldNotesPage = 0;
        long t = 1_000_000_000L;
        for (int i = 0; i < 200; i++) { long s = t; MarshintineFieldNotes.stages(s, s + 4_000_000, s + 5_000_000, s + 7_000_000, s + 8_000_000); t += 16_000_000; }
        float[] sh = MarshintineFieldNotes.shares(); float sum = 0; for (float v : sh) sum += v;
        check("the frame wheel's shares add up to the whole", Math.abs(sum - 1f) < 1e-3f);
        check("terrain is half of the work, waiting the rest of the frame", Math.abs(MarshintineFieldNotes.stageMs[0] - 4f) < 0.2f && Math.abs(MarshintineFieldNotes.stageMs[4] - 8f) < 0.5f);
        check("five named stages with colours", MarshintineFieldNotes.STAGES.length == 5 && MarshintineFieldNotes.STAGE_RGB.length == 5);
        check("old borrowed name gone", !Files.exists(Paths.get("src/main/java/xyz/etworks/marshintine/BetterF3Overlay.java")) || !src("MarshintineGameApp.java").contains("BetterF3Overlay"));
        check("namespaced block names still on the overview", MarshintineFieldNotes.idName(25).equals("marshintine:smooth_stone"));
        String set = src("MarshintineSettingsScreen.java"), app = src("MarshintineGameApp.java"), in = src("MarshintineInputHandler.java"), opt = src("GameOptions.java");
        check("RBIFlickers has four pages", set.contains("FLICKER_PAGES = {\"VISUALS\", \"WORLD\", \"PERFORMANCE\", \"TOOLS\"}") && set.contains("GameOptions.flickersPage = tt"));
        check("every old RBIFlickers option is still there", set.contains("\"GRASSY BRAES: \"") && set.contains("\"BETTER SNOW: \"") && set.contains("\"SMART LEAVES: \"") && set.contains("\"EMISSIVE ORES: \"") && set.contains("\"CONNECTED TEXTURES: \"") && set.contains("\"LAGOMETER: \"") && set.contains("\"FPS BADGE: \"") && set.contains("\"FAST GPU: \"") && set.contains("\"LEAVES: \""));
        check("the pages are saved", opt.contains("\"f3.page\"") && opt.contains("\"flickers.page\""));
        check("hooked into the frame and the keys", app.contains("MarshintineFieldNotes.stages(st0, stTerrain, stWater, stEnt") && app.contains("MarshintineFieldNotes.render(menu, this,") && in.contains("MarshintineFieldNotes.cycle(); app.menu.showF3 = true;"));

        System.out.println("V01196FieldNotesTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01196 FIELD NOTES CHECKS PASSED");
        System.exit(0);
    }
}
