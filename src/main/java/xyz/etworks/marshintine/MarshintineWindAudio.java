package xyz.etworks.marshintine;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Random;

/**
 * High-altitude wind (v0.1.5), synthesised and streamed like the rain. A seamless loop of low-passed brown noise is
 * played through a slowly gusting gain, with a faint whistle (a resonant band around 700 Hz) riding the strongest
 * gusts. Loudness follows altitude: silent below Y 120, full on the peaks around Y 240, scaled by the Weather slider
 * and the master volume. Original sound; nothing is sampled.
 */
public final class MarshintineWindAudio {
    private MarshintineWindAudio() {}

    public static final float RATE = 22050f, LOOP_SECONDS = 6f, CROSSFADE_SECONDS = 0.5f;
    public static final int QUIET_BELOW = 120, FULL_AT = 240;

    private static volatile float intensity = 0f;
    private static volatile Thread worker;
    private static float[] loop;

    /** 0..1 wind strength for a player at height y. */
    public static float strengthAt(double y) {
        return (float) Math.max(0, Math.min(1, (y - QUIET_BELOW) / (double) (FULL_AT - QUIET_BELOW)));
    }

    /** Called every frame with the player's height. */
    public static void update(double playerY) {
        intensity = strengthAt(playerY);
        if (intensity > 0.01f && worker == null && GameOptions.weatherVolume > 0f && SoundEngine.masterVolume > 0f) start();
    }

    public static synchronized float[] loop() {
        if (loop == null) loop = build(new Random(0x57494E44L));
        return loop;
    }

    static float[] build(Random rng) {
        int n = (int) (RATE * LOOP_SECONDS), fade = (int) (RATE * CROSSFADE_SECONDS);
        float[] raw = new float[n + fade];
        double brown = 0, lp = 0, bp1 = 0, bp2 = 0;
        double f = 2 * Math.sin(Math.PI * 700 / RATE), q = 0.06;   // state-variable band-pass for the whistle
        for (int i = 0; i < raw.length; i++) {
            double white = rng.nextDouble() * 2 - 1;
            brown = (brown + 0.03 * white) / 1.03;
            lp += 0.08 * (brown * 6 - lp);
            bp1 += f * bp2; double hp = white - bp1 - q * bp2; bp2 += f * hp;
            double t = i / RATE;
            double gust = 0.55 + 0.45 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2 + Math.sin(t * 1.3) * 1.2);
            raw[i] = (float) (lp * gust + bp2 * 0.04 * Math.max(0, gust - 0.7) * 3);
        }
        float[] out = new float[n];
        System.arraycopy(raw, 0, out, 0, n);
        for (int i = 0; i < fade; i++) {
            double t = (i + 0.5) / fade;
            out[i] = (float) (raw[i] * Math.sin(t * Math.PI / 2) + raw[n + i] * Math.cos(t * Math.PI / 2));
        }
        float peak = 1e-6f;
        for (float v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) out[i] = out[i] / peak * 0.9f;
        return out;
    }

    private static synchronized void start() {
        if (worker != null) return;
        Thread t = new Thread(MarshintineWindAudio::run, "marshintine-wind");
        t.setDaemon(true);
        worker = t;
        t.start();
    }

    private static void run() {
        float[] l = loop();
        AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
        int chunk = 1024;
        byte[] buf = new byte[chunk * 2];
        double gain = 0;
        int pos = 0, silent = 0;
        try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
            line.open(fmt, chunk * 8);
            line.start();
            while (true) {
                double target = intensity * GameOptions.weatherVolume * SoundEngine.masterVolume * 0.30;
                for (int i = 0; i < chunk; i++) {
                    gain += (target - gain) * 0.00008;
                    int s = (int) Math.round(Math.max(-1, Math.min(1, l[pos] * gain)) * 32767);
                    pos = (pos + 1) % l.length;
                    buf[2 * i] = (byte) s; buf[2 * i + 1] = (byte) (s >> 8);
                }
                line.write(buf, 0, buf.length);
                if (target < 0.0005 && gain < 0.0005) { if (++silent > 20) break; } else silent = 0;
            }
            line.drain();
        } catch (Exception ignored) {
        } finally {
            synchronized (MarshintineWindAudio.class) { worker = null; }
        }
    }
}
