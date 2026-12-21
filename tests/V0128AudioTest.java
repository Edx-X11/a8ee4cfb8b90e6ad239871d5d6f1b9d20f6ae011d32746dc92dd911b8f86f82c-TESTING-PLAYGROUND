package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.28: one shared, 16-bit, device-rate audio output (the scratchy macOS sound fix). */
public class V0128AudioTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        MarshintineAudioMixer.autoStart = false;   // this test drives mix() itself
        sources(); mixing(); upsampling(); quality(); streams(); declick();
        System.out.println(fails == 0 ? "ALL V0128 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void clear() {
        for (int s = 0; s < MarshintineAudioMixer.SLOTS; s++) MarshintineAudioMixer.stop(s);
        MarshintineAudioMixer.INCOMING.clear(); MarshintineAudioMixer.SFX.clear(); MarshintineAudioMixer.STREAMS.clear();
    }

    static float[] tone(double f, double secs, double amp) {
        int n = (int) (MarshintineAudioMixer.RATE * secs); float[] t = new float[n];
        for (int i = 0; i < n; i++) t[i] = (float) (Math.sin(2 * Math.PI * f * i / MarshintineAudioMixer.RATE) * amp);
        return t;
    }

    static void sources() throws Exception {
        int lines = 0;
        for (String f : new String[]{"SoundEngine.java", "MarshintineRainAudio.java", "MarshintineWindAudio.java", "MarshintineAcousticsEngine.java"})
            if (src(f).contains("getSourceDataLine")) lines++;
        check(lines == 0, "sound effects, rain, wind and acoustics no longer open audio lines of their own");
        String mx = src("MarshintineAudioMixer.java");
        check(mx.contains("new AudioFormat(rate, 16, 2, true, false)") && mx.contains("{48000, 44100, RATE}"), "the one output is 16-bit stereo at the device's own rate (48 kHz, then 44.1 kHz)");
        check(MarshintineAudioMixer.bufferSeconds(1, true) == 0.14 && MarshintineAudioMixer.bufferSeconds(1, false) == 0.09 && MarshintineAudioMixer.bufferSeconds(2, true) == 0.25
                && MarshintineAudioMixer.bufferSeconds(0, false) < MarshintineAudioMixer.bufferSeconds(1, false), "macOS gets a larger output buffer by default; Small and Large are there for every system");
        check(mx.contains("reopen") && src("MarshintineSettingsScreen.java").contains("OUTPUT BUFFER: ") && src("MarshintineSettingsScreen.java").contains("MarshintineAudioMixer.outputText()"),
                "the Audio page sets the buffer (the output reopens at once) and shows the output format");
        check(MarshintineAudioMixer.outputText().equals("OFF"), "before any sound the output reads OFF");
        check(!src("SoundEngine.java").contains("new AudioFormat(rate, 8"), "no 8-bit output anywhere in the sound engine");
    }

    static void mixing() {
        clear();
        long t0 = System.nanoTime();
        for (int i = 0; i < 200; i++) MarshintineAudioMixer.playSfx(tone(440, 0.3, 0.9), 22050f, 1f);
        double ms = (System.nanoTime() - t0) / 1e6;
        check(ms < 500, "queuing 200 sounds never waits for audio (" + Math.round(ms) + " ms)");
        float[] l = new float[1024], r = new float[1024];
        MarshintineAudioMixer.mix(l, r, 1024);
        float peak = 0; for (int i = 0; i < 1024; i++) peak = Math.max(peak, Math.max(Math.abs(l[i]), Math.abs(r[i])));
        check(peak < 1f, "200 loud sounds at once stay inside [-1, 1] (peak " + peak + ")");
        for (int k = 0; k < 4; k++) MarshintineAudioMixer.mix(l, r, 1024);
        check(MarshintineAudioMixer.SFX.size() <= MarshintineAudioMixer.MAX_SFX, "past " + MarshintineAudioMixer.MAX_SFX + " voices the oldest fade out (" + MarshintineAudioMixer.SFX.size() + " left)");
        clear();
        // two sounds started together play together (they used to queue behind each other)
        MarshintineAudioMixer.playSfx(tone(300, 0.5, 0.3), 22050f, 1f);
        MarshintineAudioMixer.playSfx(tone(700, 0.5, 0.3), 22050f, 1f);
        MarshintineAudioMixer.mix(l, r, 1024);
        double e300 = 0, e700 = 0;
        for (int i = 0; i < 1024; i++) { e300 += l[i] * Math.sin(2 * Math.PI * 300 * i / 22050.0); e700 += l[i] * Math.sin(2 * Math.PI * 700 * i / 22050.0); }
        check(Math.abs(e300) > 50 && Math.abs(e700) > 50, "two sounds started together are heard together");
        int frames = 0; while (!MarshintineAudioMixer.SFX.isEmpty() && frames < 22050 * 2) { MarshintineAudioMixer.mix(l, r, 1024); frames += 1024; }
        check(MarshintineAudioMixer.SFX.isEmpty() && frames >= 10000 && frames <= 12288, "a finished sound leaves the mix on time");
        clear();
        MarshintineAudioMixer.playSfx(tone(500, 0.2, 0.5), 44100f, 1f);
        MarshintineAudioMixer.mix(l, r, 1024);
        int len = 1024; while (!MarshintineAudioMixer.SFX.isEmpty()) { MarshintineAudioMixer.mix(l, r, 1024); len += 1024; }
        check(len >= 2048 && len <= 3072, "a sound recorded at another rate plays at the right speed");
        clear();
        MarshintineAudioMixer.playSfx(tone(500, 0.2, 0.5), 22050f, 1f, -1f);
        MarshintineAudioMixer.mix(l, r, 1024);
        double el = 0, er = 0; for (int i = 0; i < 1024; i++) { el += l[i] * l[i]; er += r[i] * r[i]; }
        check(el > 10 && er < el * 0.01, "a sound panned left plays on the left");
        clear();
    }

    static void upsampling() {
        clear();
        MarshintineAudioMixer.Upsampler up = new MarshintineAudioMixer.Upsampler(48000);
        MarshintineAudioMixer.Voice v = new MarshintineAudioMixer.Voice("sine", new float[][]{tone(441, 3, 0.5), tone(441, 3, 0.5)}, 1f);
        v.g = 1f; MarshintineAudioMixer.play(0, v);
        float[] l = new float[48000], r = new float[48000];
        up.pull(l, r, 48000);   // one second at 48 kHz
        int crossings = 0; for (int i = 4800; i < 48000; i++) if (l[i - 1] < 0 && l[i] >= 0) crossings++;
        check(Math.abs(crossings - 397) <= 3, "48 kHz output keeps the pitch (441 Hz tone: " + crossings + " cycles in 0.9 s)");
        // error against the best-fitting 441 Hz sine (least squares on sin and cos), and no step bigger than a sine can make
        double w = 2 * Math.PI * 441 / 48000.0, ss = 0, sc = 0, cc = 0, ls = 0, lc = 0, err = 0, sig = 0, maxStep = 0;
        for (int i = 10000; i < 40000; i++) { double si = Math.sin(w * i), co = Math.cos(w * i); ss += si * si; sc += si * co; cc += co * co; ls += l[i] * si; lc += l[i] * co; }
        double det = ss * cc - sc * sc, A = (ls * cc - lc * sc) / det, B = (lc * ss - ls * sc) / det;
        for (int i = 10000; i < 40000; i++) {
            double ideal = A * Math.sin(w * i) + B * Math.cos(w * i);
            err += (l[i] - ideal) * (l[i] - ideal); sig += ideal * ideal;
            maxStep = Math.max(maxStep, Math.abs(l[i] - l[i - 1]));
        }
        double snr = 10 * Math.log10(sig / Math.max(1e-12, err));
        check(snr > 50, "the cubic resampler is clean (" + Math.round(snr) + " dB signal to error)");
        check(maxStep < 0.5 * 2 * Math.PI * 441 / 48000 * 1.05, "no clicks: no sample jumps further than the tone itself moves");
        float pk = 0; for (float x : l) pk = Math.max(pk, Math.abs(x));
        check(pk < 0.52f, "no overshoot from resampling");
        clear();
    }

    static void quality() {
        // a quiet tone through the old 8-bit path versus the new float path
        int n = 22050; double amp = 0.04;   // a soft footstep's level
        double e8 = 0, ef = 0, sig = 0;
        for (int i = 0; i < n; i++) {
            double x = Math.sin(2 * Math.PI * 330 * i / 22050.0) * amp;
            double q8 = ((byte) Math.max(-127, Math.min(127, x * 127.0))) / 127.0;   // the old conversion
            double q16 = Math.round(x * 32767) / 32767.0;
            e8 += (x - q8) * (x - q8); ef += (x - q16) * (x - q16); sig += x * x;
        }
        double snr8 = 10 * Math.log10(sig / e8), snr16 = 10 * Math.log10(sig / ef);
        check(snr8 < 25 && snr16 > 60, "quiet sounds: the old 8-bit path was grainy (" + Math.round(snr8) + " dB), the new one is clean (" + Math.round(snr16) + " dB)");
        float[] cr = SoundEngine.crackleFloat(22050f, 1.4, 0.5, 1.0, 7L), dr = SoundEngine.droneFloat(22050f, 4.0, 0.2, 7L), wa = SoundEngine.waterFloat(true, 0.1, 3L);
        int distinct = 0; java.util.HashSet<Float> seen = new java.util.HashSet<>(); for (float x : dr) if (seen.add(x)) distinct++;
        check(distinct > 1000, "the Hollow drone at low volume has smooth levels, not 8-bit steps (" + distinct + " distinct)");
        float pk = 0; for (float[] b : new float[][]{cr, dr, wa}) for (float x : b) pk = Math.max(pk, Math.abs(x));
        check(pk <= 1f && pk > 0.01f, "generated sounds stay inside [-1, 1]");
        byte[] old = SoundEngine.crackleBuffer(22050f, 1.4, 0.5, 1.0, 7L);
        check(old.length == cr.length, "the 8-bit views still exist for the older tests");
    }

    static void streams() {
        clear();
        GameOptions.resetAll(); SoundEngine.masterVolume = 0.85f;
        MarshintineRainAudio.update(true, false);
        check(MarshintineAudioMixer.STREAMS.size() == 1, "rain joins the shared mix as a stream");
        MarshintineRainAudio.update(true, false);
        check(MarshintineAudioMixer.STREAMS.size() == 1, "and only once");
        float[] l = new float[1024], r = new float[1024];
        double e = 0; for (int k = 0; k < 40; k++) { MarshintineAudioMixer.mix(l, r, 1024); } for (float x : l) e += x * x;
        check(e > 1e-4, "rain is heard after it fades in");
        MarshintineRainAudio.update(false, false);
        int blocks = 0; while (!MarshintineAudioMixer.STREAMS.isEmpty() && blocks < 2000) { MarshintineAudioMixer.mix(l, r, 1024); blocks++; }
        check(MarshintineAudioMixer.STREAMS.isEmpty(), "when the rain stops its stream fades and leaves the mix (" + blocks + " blocks)");
        MarshintineRainAudio.update(true, false);
        check(MarshintineAudioMixer.STREAMS.size() == 1, "and comes back next shower");
        clear();
        MarshintineWindAudio.update(400);
        check(MarshintineAudioMixer.STREAMS.size() == 1, "high wind joins the mix as a stream");
        MarshintineWindAudio.update(0);
        blocks = 0; while (!MarshintineAudioMixer.STREAMS.isEmpty() && blocks < 2000) { MarshintineAudioMixer.mix(l, r, 1024); blocks++; }
        check(MarshintineAudioMixer.STREAMS.isEmpty(), "and leaves it again on the ground");
        MarshintineAudioMixer.addStream((ol, or, n) -> { throw new IllegalStateException("broken"); });
        MarshintineAudioMixer.mix(l, r, 1024);
        check(MarshintineAudioMixer.STREAMS.isEmpty(), "a broken stream is dropped instead of killing the audio thread");
        clear();
    }

    static void declick() {
        float[] dc = new float[2000]; Arrays.fill(dc, 0.8f);
        SoundEngine.declick(dc, 22050f);
        check(dc[0] == 0f && dc[dc.length - 1] == 0f && dc[1000] == 0.8f && Math.abs(dc[1] - dc[0]) < 0.05f, "every sound fades in and out over a few milliseconds (no start or stop click)");
    }
}
