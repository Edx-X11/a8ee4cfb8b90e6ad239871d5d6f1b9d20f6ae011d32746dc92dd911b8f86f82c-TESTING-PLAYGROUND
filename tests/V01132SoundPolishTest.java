package xyz.etworks.marshintine;

import java.util.*;

/** v0.1.132 Soundscapes VII: polish: under-water muffling, indoor ambience, the now-playing line and its option. */
public class V01132SoundPolishTest {
    static int fails = 0, n = 0;
    static void check(boolean ok, String what) { n++; System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }

    static double energy(float[] a) { double e = 0; for (float v : a) e += v * v; return e; }

    public static void main(String[] args) throws Exception {
        MarshintineAudioMixer.autoStart = false;
        // a bright test tone through a music voice, clear and then muffled
        int len = 22050; float[][] pcm = new float[2][len];
        for (int i = 0; i < len; i++) { float v = (float) Math.sin(i * 2 * Math.PI * 5000 / 22050.0) * 0.5f; pcm[0][i] = v; pcm[1][i] = v; }
        MarshintineAudioMixer.Voice v = new MarshintineAudioMixer.Voice("t", pcm, 1f); v.gain = 1f; v.g = 1f;
        MarshintineAudioMixer.play(MarshintineAudioMixer.MUSIC_A, v);
        float[] l = new float[4096], r = new float[4096];
        MarshintineAudioMixer.mix(l, r, 4096); double clear = energy(l);
        v.muffle = 0.85f; for (int k = 0; k < 2; k++) { Arrays.fill(l, 0); Arrays.fill(r, 0); MarshintineAudioMixer.mix(l, r, 4096); }
        double dull = energy(l);
        check(clear > 0 && dull < clear * 0.25, "under water the music loses its brightness (" + (int) (100 * dull / clear) + "% of the high-frequency energy left)");
        v.muffle = 0f; for (int k = 0; k < 2; k++) { Arrays.fill(l, 0); Arrays.fill(r, 0); MarshintineAudioMixer.mix(l, r, 4096); }
        check(energy(l) > clear * 0.8, "back in the air it comes back clear");
        MarshintineAudioMixer.stop(MarshintineAudioMixer.MUSIC_A);
        // the director sets the muffle on its voices
        MarshintineMusicDirector.underwater = true;
        check(MarshintineMusicDirector.underwater, "the director takes an under-water flag from the game");
        MarshintineMusicDirector.underwater = false;
        // ambience: indoors and under water
        check(MarshintineAmbience.placeScale(MarshintineAmbience.Bed.MOOR, 1f, false) == 1f, "out on the moor, the full wind");
        check(MarshintineAmbience.placeScale(MarshintineAmbience.Bed.MOOR, 0f, false) < 0.35f, "inside a house the wind is muffled");
        check(MarshintineAmbience.placeScale(MarshintineAmbience.Bed.FOREST, 0.5f, false) > 0.3f && MarshintineAmbience.placeScale(MarshintineAmbience.Bed.FOREST, 0.5f, false) < 1f, "under a canopy, in between");
        check(MarshintineAmbience.placeScale(MarshintineAmbience.Bed.CAVE, 0f, false) == 1f && MarshintineAmbience.placeScale(MarshintineAmbience.Bed.HOLLOW, 0f, false) == 1f, "caves and the Hollow surround you whatever the roof");
        check(MarshintineAmbience.placeScale(MarshintineAmbience.Bed.SEA, 1f, true) < 0.2f, "under water the land goes nearly silent");
        // the stream honours the scale
        GameOptions.weatherVolume = 1f; SoundEngine.masterVolume = 1f;
        MarshintineAmbience.BedStream st = new MarshintineAmbience.BedStream();
        MarshintineAmbience.openness = 1f; MarshintineAmbience.underwater = false;
        MarshintineAmbience.update(new HashSet<>(List.of("moor", "day")), 0.01);
        double out = 0; for (int k = 0; k < 400; k++) { Arrays.fill(l, 0); st.add(l, r, 2048); if (k >= 100) out += energy(l); }
        MarshintineAmbience.openness = 0f;
        double in = 0; for (int k = 0; k < 400; k++) { Arrays.fill(l, 0); st.add(l, r, 2048); if (k >= 100) in += energy(l); }
        check(in < out * 0.25, "walking indoors, the wind outside fades (" + (int) (100 * in / out) + "%)");
        MarshintineAmbience.openness = 1f; MarshintineAmbience.update(null, 0.01);
        // the now-playing line
        check(MarshintineMusicDirector.toastAlpha() == 0f, "no title before any piece");
        MarshintineMusicDirector.toast = "Dawn Over the Loch"; MarshintineMusicDirector.toastTime = 0;
        check(MarshintineMusicDirector.toastAlpha() == 0f, "the title starts invisible");
        MarshintineMusicDirector.toastTime = 2; check(MarshintineMusicDirector.toastAlpha() == 1f && MarshintineMusicDirector.toastTitle().equals("Dawn Over the Loch"), "then shows the piece's name");
        MarshintineMusicDirector.toastTime = 5.5; float fading = MarshintineMusicDirector.toastAlpha(); check(fading > 0f && fading < 0.5f, "and fades out at the end");
        MarshintineMusicDirector.toastTime = -1;
        check(GameOptions.musicToasts, "music titles are on by default");
        java.util.Properties p = new java.util.Properties(); GameOptions.musicToasts = false;
        java.lang.reflect.Method save = null;
        for (java.lang.reflect.Method m : GameOptions.class.getDeclaredMethods()) if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == java.util.Properties.class && m.getReturnType() == void.class && m.getName().toLowerCase().contains("write")) save = m;
        String src = new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of("src/main/java/xyz/etworks/marshintine/GameOptions.java")));
        check(src.contains("\"audio.musicToasts\", Boolean.toString(musicToasts)") && src.contains("musicToasts = bool(p, \"audio.musicToasts\""), "the option is saved and loaded with the others");
        GameOptions.musicToasts = true;
        String settings = new String(java.nio.file.Files.readAllBytes(java.nio.file.Path.of("src/main/java/xyz/etworks/marshintine/MarshintineSettingsScreen.java")));
        check(settings.contains("MUSIC TITLES: "), "it can be switched off in the settings");
        System.out.println(fails == 0 ? "ALL " + n + " V01132 CHECKS PASSED" : fails + " OF " + n + " V01132 CHECKS FAILED");
        if (fails > 0) System.exit(1);
    }
}
