package xyz.etworks.marshintine;

import java.nio.file.*;
import java.util.*;

/** v0.1.190 Cozy III: rain on the roof, crickets and frogs on warm nights, and a rainbow after the rain. */
public class V01190CozySoundTest {
    static int pass, fail;
    static void check(String n, boolean ok) { if (ok) pass++; else { fail++; System.out.println("FAIL " + n); } }
    static String src(String f) throws Exception { return Files.readString(Paths.get("src/main/java/xyz/etworks/marshintine/" + f)); }
    static double rms(float[] b) { double s = 0; for (float v : b) s += v * v; return Math.sqrt(s / Math.max(1, b.length)); }
    static float peak(float[] b) { float p = 0; for (float v : b) p = Math.max(p, Math.abs(v)); return p; }

    public static void main(String[] args) throws Exception {
        // rain on the roof
        float[] on = MarshintineRainAudio.patter(new Random(1), 4, 1), off = MarshintineRainAudio.patter(new Random(1), 4, 0), half = MarshintineRainAudio.patter(new Random(1), 4, 0.5);
        check("no roof, no patter", peak(off) == 0f);
        check("a roof patters", rms(on) > 0.002);
        check("quieter with the roof farther up", rms(half) < rms(on) && rms(half) > 0);
        check("never clips", peak(on) < 0.9f);
        int drips = 0; boolean in = false; for (int i = 0; i < on.length; i += 64) { boolean loud = Math.abs(on[i]) > 0.06; if (loud && !in) drips++; in = loud; }
        check("drips from the eaves now and then", drips >= 1);
        check("roof level: right overhead loudest, nothing past 10", MarshintineCozy.roofLevel(1) == 1f && MarshintineCozy.roofLevel(5) > MarshintineCozy.roofLevel(9) && MarshintineCozy.roofLevel(11) == 0f && MarshintineCozy.roofLevel(0) == 0f);

        // crickets and frogs
        MarshintineAmbience.dawn = 0; MarshintineAmbience.winter = false;
        Set<String> moorNight = Set.of("moor", "night"), lochNight = Set.of("water", "night");
        int crickets = 0, frogs = 0, owls = 0;
        Random r = new Random(7);
        for (int i = 0; i < 400; i++) { MarshintineAmbience.Call c = MarshintineAmbience.callFor(moorNight, r); if (c == MarshintineAmbience.Call.CRICKET) crickets++; if (c == MarshintineAmbience.Call.OWL) owls++; }
        for (int i = 0; i < 400; i++) if (MarshintineAmbience.callFor(lochNight, r) == MarshintineAmbience.Call.FROG) frogs++;
        check("crickets on warm moor nights, owls still", crickets > 150 && owls > 30);
        check("frogs by the water at night", frogs > 120);
        MarshintineAmbience.winter = true;
        boolean none = true; for (int i = 0; i < 200; i++) { MarshintineAmbience.Call c = MarshintineAmbience.callFor(lochNight, r); if (c == MarshintineAmbience.Call.CRICKET || c == MarshintineAmbience.Call.FROG) none = false; }
        check("none in winter", none);
        MarshintineAmbience.winter = false;
        check("none in rain", MarshintineAmbience.callFor(Set.of("moor", "night", "rain"), r) == null);
        check("none by day", MarshintineAmbience.callFor(Set.of("moor"), new Random(2)) != MarshintineAmbience.Call.CRICKET);
        float[] cr = MarshintineAmbience.render(MarshintineAmbience.Call.CRICKET, new Random(3)), fr = MarshintineAmbience.render(MarshintineAmbience.Call.FROG, new Random(3));
        check("crickets and frogs sound, softly", rms(cr) > 0.005 && rms(fr) > 0.01 && peak(cr) < 0.5f && peak(fr) < 0.8f);
        check("subtitles", "Crickets chirp".equals(MarshintineAmbience.subtitle(MarshintineAmbience.Call.CRICKET)) && "A frog croaks".equals(MarshintineAmbience.subtitle(MarshintineAmbience.Call.FROG)));
        MarshintineAmbience.warmNight = true;
        double d = 0; r = new Random(1); for (int i = 0; i < 40; i++) d += MarshintineAmbience.nextCallDelay(r);
        MarshintineAmbience.warmNight = false;
        double d2 = 0; r = new Random(1); for (int i = 0; i < 40; i++) d2 += MarshintineAmbience.nextCallDelay(r);
        check("warm nights are livelier", d < d2 / 2);

        // the rainbow
        MarshintineRainbow.clear();
        MarshintineRainbow.tick(0.1f, true, 0.5f, true);
        MarshintineRainbow.tick(0.1f, false, 0.5f, true);
        check("a rainbow when the rain stops by day", MarshintineRainbow.left > 0);
        for (int i = 0; i < 60; i++) MarshintineRainbow.tick(0.5f, false, 0.5f, true);
        check("it rises softly to full", MarshintineRainbow.strength() > 0.95f);
        for (int i = 0; i < 200; i++) MarshintineRainbow.tick(0.5f, false, 0.5f, true);
        check("and fades away", MarshintineRainbow.strength() == 0f);
        MarshintineRainbow.tick(0.1f, true, -0.3f, true); MarshintineRainbow.tick(0.1f, false, -0.3f, true);
        check("not at night", MarshintineRainbow.strength() == 0f);
        MarshintineRainbow.tick(0.1f, true, 0.5f, false); MarshintineRainbow.tick(0.1f, false, 0.5f, false);
        check("only in the Highlands", MarshintineRainbow.strength() == 0f);
        double sx = 0.6, sy = 0.3, sz = Math.sqrt(1 - 0.36 - 0.09);
        boolean angle = true;
        for (int i = 0; i < 12; i++) { double[] v = MarshintineRainbow.dir(sx, sy, sz, 42, i * 0.5); double dot = -(v[0] * sx + v[1] * sy + v[2] * sz); if (Math.abs(Math.toDegrees(Math.acos(dot)) - 42) > 0.01 || Math.abs(Math.hypot(Math.hypot(v[0], v[1]), v[2]) - 1) > 1e-6) angle = false; }
        check("the bow sits 42 degrees from the point opposite the sun", angle);
        float[] in0 = MarshintineRainbow.colour(0), out1 = MarshintineRainbow.colour(1);
        check("violet inside, red outside", in0[2] > in0[0] && out1[0] > out1[2]);
        MarshintineRainbow.clear();

        String app = src("MarshintineGameApp.java"), rain = src("MarshintineRainAudio.java");
        check("roof found from the top of the world", app.contains("chunkWorld.highestBlockIfLoaded(ex, ez)") && app.contains("MarshintineRainAudio.roof = roof;"));
        check("patter mixed into the rain stream", rain.contains("patter.next(roofGain)"));
        check("winter and warm nights told to the ambience", app.contains("MarshintineAmbience.winter = ") && app.contains("MarshintineAmbience.warmNight = "));
        check("rainbow ticked and drawn", app.contains("MarshintineRainbow.tick(dt,") && app.indexOf("MarshintineRainbow.render(") < app.indexOf("postFx.end(); long stEnt"));

        System.out.println("V01190CozySoundTest: " + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
        System.out.println("ALL V01190 COZY SOUND CHECKS PASSED");
        System.exit(0);
    }
}
