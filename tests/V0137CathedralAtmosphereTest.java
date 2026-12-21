package xyz.etworks.marshintine;

import java.util.*;

/** Alpha v0.1.37: finding the Hollow Cathedral: its bell, the Wayfinder, its own music and two advancements. */
public class V0137CathedralAtmosphereTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final long SEED = 0xBE11L;

    public static void main(String[] a) throws Exception {
        MarshintineWorldgenSettings old = MarshintineTerrainGen.active;
        MarshintineWorldgenSettings on = MarshintineWorldgenSettings.defaults(); on.genVersion = MarshintineWorld114.GEN_VERSION;
        MarshintineTerrainGen.active = on;
        try { bell(); wayfinder(); music(); compendium(); } finally { MarshintineTerrainGen.active = old; }
        MarshintineWorldgenSettings legacy = MarshintineWorldgenSettings.defaults(); legacy.genVersion = 121;
        MarshintineTerrainGen.active = legacy;
        check(Double.isInfinite(MarshintineHollowCathedral.distance(SEED, 0, 0)) && MarshintineHollowCathedral.wayfinderText(SEED, 0, 64, 0).contains("SPINS IDLY")
                && !MarshintineHollowCathedral.onGrounds(SEED, 0, 0), "in an older realm there is no cathedral: no bell, the Wayfinder spins as before");
        MarshintineTerrainGen.active = old;
        System.out.println(fails == 0 ? "ALL V0137 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void bell() {
        double prev = 2; boolean down = true;
        for (double d = 0; d <= 500; d += 10) { double v = MarshintineHollowCathedral.bellVolume(d); down &= v <= prev && v >= 0 && v <= 1; prev = v; }
        check(down && MarshintineHollowCathedral.bellVolume(0) == 1 && MarshintineHollowCathedral.bellVolume(MarshintineHollowCathedral.BELL_REACH) == 0,
                "the bell is loudest beside the cathedral and fades to nothing " + (int) MarshintineHollowCathedral.BELL_REACH + " blocks out");
        MarshintineHollowCathedral.Site s = MarshintineHollowCathedral.site(SEED);
        check(MarshintineHollowCathedral.bellVolume(Math.hypot(s.x(), s.z())) == 0, "it can't be heard from the home island: you have to go looking");
        check(MarshintineHollowCathedral.bellVolume(250) > 0.1, "but halfway across the Hollow it carries (" + String.format("%.2f", MarshintineHollowCathedral.bellVolume(250)) + ")");
        float[] near = SoundEngine.bellFloat(22050f, 0.5, true), far = SoundEngine.bellFloat(22050f, 0.5, false);
        double peak = 0; for (float v : near) peak = Math.max(peak, Math.abs(v));
        check(near.length > 22050 * 10 && Math.abs(peak - 0.5) < 0.01, "three strokes over " + near.length / 22050 + " seconds, at the asked loudness");
        double e0 = energyAround(near, 0), e1 = energyAround(near, 3.2), e2 = energyAround(near, 6.4), gap = energyAround(near, 3.0);
        check(e0 > 0.005 && e1 > gap * 1.2 && e2 > gap * 1.2, String.format("three separate strokes, 3.2 s apart (%.4f %.4f %.4f; just before the second %.4f)", e0, e1, e2, gap));
        double nearBright = goertzel(near, 797.7) / goertzel(near, 196), farBright = goertzel(far, 797.7) / goertzel(far, 196);
        check(farBright < nearBright * 0.2, String.format("a far bell loses its bright partials to the air (top partial vs prime: %.3f far, %.3f near)", farBright, nearBright));
    }

    static double energyAround(float[] b, double t) { int i0 = (int) (t * 22050) + 200, n = 2000; double e = 0; for (int i = i0; i < i0 + n && i < b.length; i++) e += b[i] * b[i]; return e / n; }
    /** Magnitude of one frequency over the first stroke. */
    static double goertzel(float[] b, double f) { double w = 2 * Math.PI * f / 22050, c = 2 * Math.cos(w), s1 = 0, s2 = 0; for (int i = 0; i < 22050 * 2; i++) { double s0 = b[i] + c * s1 - s2; s2 = s1; s1 = s0; } return Math.sqrt(s1 * s1 + s2 * s2 - c * s1 * s2); }
    /** Share of energy in sample-to-sample differences (a crude high-pass). */
    static double hf(float[] b) { double e = 0, d = 0; for (int i = 1; i < b.length; i++) { e += b[i] * b[i]; double x = b[i] - b[i - 1]; d += x * x; } return d / Math.max(1e-12, e); }

    static void wayfinder() {
        MarshintineHollowCathedral.Site s = MarshintineHollowCathedral.site(SEED);
        int cx = MarshintineHollowCathedral.wx(s, 26, 0), cz = MarshintineHollowCathedral.wz(s, 26, 0);
        String south = MarshintineHollowCathedral.wayfinderText(SEED, cx + 0.5, s.y(), cz - 300 + 0.5);
        check(south.startsWith("HOLLOW CATHEDRAL: 300 BLOCKS SOUTH"), "300 blocks north of it the Wayfinder says: " + south);
        String west = MarshintineHollowCathedral.wayfinderText(SEED, cx + 200.5, s.y() + 30, cz + 0.5);
        check(west.startsWith("HOLLOW CATHEDRAL: 200 BLOCKS WEST") && west.endsWith("30 DOWN"), "east of it and above: " + west);
        String ne = MarshintineHollowCathedral.wayfinderText(SEED, cx - 100.5, s.y() - 20, cz + 100.5);
        check(ne.contains("NORTH-EAST") && ne.endsWith("20 UP"), "south-west and below: " + ne);
        check(MarshintineHollowCathedral.wayfinderText(SEED, cx, s.y(), cz).contains("SHADOW OF THE HOLLOW CATHEDRAL"), "beside it: it says you've arrived");
        check(MarshintineHollowCathedral.onGrounds(SEED, cx, cz) && !MarshintineHollowCathedral.onGrounds(SEED, cx + 200, cz), "the grounds are the cathedral and its rock");
        check(MarshintineOldKeeps.wayfinderText(SEED, 0, 64, 0).length() > 0, "in the Highlands it still finds the Old Keeps");
    }

    static void music() {
        MarshintineSoundtrack.Plan v = MarshintineSoundtrack.track("vespers_in_the_void");
        check(v != null && Arrays.asList(v.tags()).contains("cathedral") && Arrays.asList(MarshintineSoundtrack.HOLLOW).contains(v), "Vespers in the Void is the Hollow's seventh piece");
        float[][] pcm = MarshintineSoundtrack.render(v);
        double e = 0; for (float x : pcm[0]) e += x * x;
        check(pcm[0].length > 44100 * 20 && e > 1, "it renders (" + pcm[0].length / 44100 + " s)");
        Random r = new Random(5); int got = 0, elsewhere = 0;
        for (int i = 0; i < 40; i++) {
            if (MarshintineMusicDirector.choose(Set.of("hollow", "cathedral"), null, r).id().equals("vespers_in_the_void")) got++;
            if (MarshintineMusicDirector.choose(Set.of("hollow", "mouldfen"), "mould_and_mist", r).id().equals("vespers_in_the_void")) elsewhere++;
        }
        check(got == 40 && elsewhere == 0, "it plays on the cathedral's grounds (" + got + "/40) and nowhere else in the Hollow (" + elsewhere + ")");
    }

    static void compendium() throws Exception {
        String src = java.nio.file.Files.readString(java.nio.file.Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/MarshintineCompendium.java")));
        check(src.contains("\"event:hollow_cathedral_found\"") && src.contains("\"have:amber_window\""), "advancements: Vespers in the Void (find it) and Stained Light (carry an amber window)");
        String glue = java.nio.file.Files.readString(java.nio.file.Paths.get(TestPaths.p("/home/claude/work/proj/src/main/java/xyz/etworks/marshintine/MarshintineVeilGlue.java")));
        check(glue.contains("MarshintineScripting.fire(\"hollow_cathedral_found\"") && glue.contains("SoundEngine.playCathedralBell(") && glue.contains("MarshintineHollowCathedral.wayfinderText("),
                "the Hollow's tick rings the bell, fires the discovery and the Wayfinder reads the way");
    }
}
