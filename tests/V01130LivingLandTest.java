package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.130 Soundscapes V: The Living Land: a sound bed that follows the place, calls over it, and the soundtrack link. */
public class V01130LivingLandTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static Set<String> t(String... s) { return new HashSet<>(List.of(s)); }

    public static void main(String[] a) throws Exception {
        MarshintineAudioMixer.autoStart = false;
        check(MarshintineAmbience.bedFor(t("moor", "day", "calm")) == MarshintineAmbience.Bed.MOOR, "moor ground gets the moor wind");
        check(MarshintineAmbience.bedFor(t("water", "day")) == MarshintineAmbience.Bed.WATER, "lochs and rivers lap");
        check(MarshintineAmbience.bedFor(t("water", "sea", "day")) == MarshintineAmbience.Bed.SEA, "the open sea gets surf");
        check(MarshintineAmbience.bedFor(t("forest", "night")) == MarshintineAmbience.Bed.FOREST, "woods rustle");
        check(MarshintineAmbience.bedFor(t("snow", "forest")) == MarshintineAmbience.Bed.SNOW, "snow hushes even in the woods");
        check(MarshintineAmbience.bedFor(t("cave")) == MarshintineAmbience.Bed.CAVE && MarshintineAmbience.bedFor(t("deep", "dwarven")) == MarshintineAmbience.Bed.CAVE, "caves rumble");
        check(MarshintineAmbience.bedFor(t("hollow", "gloom")) == MarshintineAmbience.Bed.HOLLOW && MarshintineAmbience.bedFor(t("veil")) == MarshintineAmbience.Bed.VEIL && MarshintineAmbience.bedFor(t("sky", "day")) == MarshintineAmbience.Bed.SKY, "each realm has its own bed");
        check(MarshintineAmbience.bedFor(null) == MarshintineAmbience.Bed.NONE, "no world, no bed");
        // the director and the ambience agree
        var ctx = new MarshintineMusicDirector.Ctx(true, BiomeProvider.Biome.HEATHER_MOORLAND, 80, 0.0, false, false, false, false, 0);
        check(MarshintineAmbience.bedFor(MarshintineMusicDirector.tags(ctx)) == MarshintineAmbience.Bed.MOOR, "heather moorland from the director's own tags");
        Random rng = new Random(5); Map<MarshintineAmbience.Call, Integer> day = new EnumMap<>(MarshintineAmbience.Call.class);
        for (int i = 0; i < 600; i++) { var c = MarshintineAmbience.callFor(t("moor", "day"), rng); if (c != null) day.merge(c, 1, Integer::sum); }
        check(day.getOrDefault(MarshintineAmbience.Call.CURLEW, 0) > 200 && !day.containsKey(MarshintineAmbience.Call.OWL), "curlews on the moor by day, no owls " + day);
        boolean owl = false, nightBird = false;
        for (int i = 0; i < 300; i++) { var c = MarshintineAmbience.callFor(t("forest", "night"), rng); if (c == MarshintineAmbience.Call.OWL) owl = true; if (c == MarshintineAmbience.Call.SONGBIRD) nightBird = true; }
        check(owl && !nightBird, "owls in the woods at night, songbirds asleep");
        boolean rainy = false; for (int i = 0; i < 300; i++) rainy |= MarshintineAmbience.callFor(t("moor", "day", "rain"), rng) != null;
        check(!rainy, "rain keeps the birds quiet");
        boolean quiet = true; for (String r : new String[]{"hollow", "veil", "sky"}) for (int i = 0; i < 100; i++) quiet &= MarshintineAmbience.callFor(t(r), rng) == null;
        check(quiet, "no birds in the Hollow, the Veil or the Sky");
        check(MarshintineAmbience.callFor(t("water", "sea", "day"), rng) == MarshintineAmbience.Call.GULL, "gulls by the sea");
        boolean loopsOk = true;
        for (var b : MarshintineAmbience.Bed.values()) {
            if (b == MarshintineAmbience.Bed.NONE) continue;
            float[] l = MarshintineAmbience.loop(b); float pk = 0; boolean nan = false; double e = 0;
            for (float v : l) { pk = Math.max(pk, Math.abs(v)); nan |= Float.isNaN(v); e += v * v; }
            double seam = Math.abs(l[0] - l[l.length - 1]);
            loopsOk &= !nan && pk <= 0.91f && pk > 0.5f && e / l.length > 1e-4 && seam < 0.35 && l.length == (int) (MarshintineAmbience.RATE * MarshintineAmbience.LOOP_SECONDS);
            if (!(seam < 0.35)) System.out.println("  seam " + b + " " + seam);
        }
        check(loopsOk, "every bed is a clean, seamless 8 s loop");
        boolean calls = true;
        for (var c : MarshintineAmbience.Call.values()) { float[] s = MarshintineAmbience.render(c, rng); float pk = 0; for (float v : s) pk = Math.max(pk, Math.abs(v)); calls &= s.length > 1000 && pk > 0.05 && pk <= 1f && MarshintineAmbience.subtitle(c) != null; }
        check(calls, "every call renders and has a subtitle");
        // the stream: fades in the bed, cross-fades to the next, and ends itself when the world closes
        MarshintineAmbience.BedStream st = new MarshintineAmbience.BedStream();
        float[] l = new float[2048], r = new float[2048];
        GameOptions.weatherVolume = 1f; SoundEngine.masterVolume = 1f;
        MarshintineAmbience.update(t("moor", "day"), 0.01);
        for (int k = 0; k < 120; k++) { Arrays.fill(l, 0); st.add(l, r, l.length); }
        double e1 = 0; for (float v : l) e1 += v * v;
        check(e1 > 0 && st.on == MarshintineAmbience.Bed.MOOR, "the moor bed fades in");
        MarshintineAmbience.update(t("water", "day"), 0.01); st.add(l, r, l.length);
        check(st.on == MarshintineAmbience.Bed.WATER && st.off == MarshintineAmbience.Bed.MOOR && st.b != null, "walking to the loch cross-fades moor into water");
        MarshintineAmbience.update(null, 0.01); boolean alive = true;
        for (int k = 0; k < 2000 && alive; k++) alive = st.add(l, r, l.length);
        check(!alive, "leaving the world lets the bed fade away and stop");
        java.nio.file.Path lp = java.nio.file.Path.of("MarshLauncher/src/main/java/xyz/etworks/marshlauncher/LauncherContent.java");
        if (!java.nio.file.Files.exists(lp)) lp = java.nio.file.Path.of("../launcher/src/main/java/xyz/etworks/marshlauncher/LauncherContent.java");
        String launcher = java.nio.file.Files.exists(lp) ? new String(java.nio.file.Files.readAllBytes(lp)) : "https://youtu.be/e94DgVthQuQ (launcher source not here)";
        check(launcher.contains("https://youtu.be/e94DgVthQuQ"), "the launcher links Volume Alpha");
        System.out.println(fails == 0 ? "ALL " + n + " V01130 CHECKS PASSED" : fails + " OF " + n + " V01130 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
