package xyz.etworks.marshintine;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Random;

/**
 * Continuous rain ambience (v0.1.4), replacing the short scratchy bursts.
 *
 * <p>A 5 second loop is synthesised once: pink noise (Paul Kellet's filter) blended with brown noise (leaky
 * integrated white noise) for the body of the rain, a sprinkle of soft drop ticks, then a one-pole low-pass. The
 * loop's last 0.4 s is equal-power crossfaded into its start, so it repeats without a click or audible seam. A
 * daemon thread streams it as 16-bit audio with a smoothed gain (fade in/out) and a second, smoothed low-pass whose
 * cutoff drops when the player is under cover, so rain sounds muffled through a roof or from a cave.</p>
 */
public final class MarshintineRainAudio {
    private MarshintineRainAudio() {}

    public static final float RATE = 22050f;
    public static final float LOOP_SECONDS = 5.0f, CROSSFADE_SECONDS = 0.4f;

    private static volatile boolean raining = false, muffled = false;
    private static volatile Thread worker;
    private static float[] loop;

    /** Called by the weather system every frame. */
    public static void update(boolean isRaining, boolean isMuffled) {
        raining = isRaining;
        muffled = isMuffled;
        if (isRaining && worker == null && GameOptions.weatherVolume > 0f && SoundEngine.masterVolume > 0f) start();
    }

    /** The synthesised loop (built on first use); exposed for tests. */
    public static synchronized float[] loop() {
        if (loop == null) loop = buildLoop(new Random(0x5241494EL));
        return loop;
    }

    /** Builds a seamless loop of LOOP_SECONDS: pink + brown noise, drop ticks, low-pass, crossfaded ends. */
    static float[] buildLoop(Random rng) {
        int n = (int) (RATE * LOOP_SECONDS), fade = (int) (RATE * CROSSFADE_SECONDS);
        float[] raw = new float[n + fade];
        double b0 = 0, b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0, b6 = 0, brown = 0, lp = 0, drop = 0;
        for (int i = 0; i < raw.length; i++) {
            double white = rng.nextDouble() * 2 - 1;
            // Pink noise (Kellet's refined method)
            b0 = 0.99886 * b0 + white * 0.0555179; b1 = 0.99332 * b1 + white * 0.0750759;
            b2 = 0.96900 * b2 + white * 0.1538520; b3 = 0.86650 * b3 + white * 0.3104856;
            b4 = 0.55000 * b4 + white * 0.5329522; b5 = -0.7616 * b5 - white * 0.0168980;
            double pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11;
            b6 = white * 0.115926;
            // Brown noise: leaky integrator
            brown = (brown + 0.02 * white) / 1.02;
            double body = pink * 0.62 + brown * 3.2 * 0.38;
            // Soft drop ticks: short decaying noise bursts at random times
            if (rng.nextInt(1400) == 0) drop = 0.35 + rng.nextDouble() * 0.35;
            body += drop * (rng.nextDouble() * 2 - 1);
            drop *= 0.86;
            lp += 0.42 * (body - lp);                 // ~2.4 kHz one-pole low-pass: takes the hiss off
            raw[i] = (float) lp;
        }
        float[] out = new float[n];
        System.arraycopy(raw, 0, out, 0, n);
        // Equal-power crossfade: the tail beyond n fades into the head, so out[n-1] -> out[0] is continuous
        for (int i = 0; i < fade; i++) {
            double t = (i + 0.5) / fade;
            double gIn = Math.sin(t * Math.PI / 2), gOut = Math.cos(t * Math.PI / 2);
            out[i] = (float) (raw[i] * gIn + raw[n + i] * gOut);
        }
        // Normalise to a comfortable peak
        float peak = 1e-6f;
        for (float v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) out[i] = out[i] / peak * 0.9f;
        return out;
    }

    private static synchronized void start() {
        if (worker != null) return;
        Thread t = new Thread(MarshintineRainAudio::run, "marshintine-rain");
        t.setDaemon(true);
        worker = t;
        t.start();
    }

    private static void run() {
        float[] l = loop();
        AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
        int chunk = 1024;
        byte[] buf = new byte[chunk * 2];
        double gain = 0, lpState = 0, alpha = 0.6;
        int pos = 0, silentChunks = 0;
        try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
            line.open(fmt, chunk * 8);
            line.start();
            while (true) {
                double target = raining ? GameOptions.weatherVolume * SoundEngine.masterVolume * (muffled ? 0.45 : 1.0) * 0.32 : 0.0;
                double targetAlpha = muffled ? 0.08 : 0.6;    // muffled: a much lower cutoff
                for (int i = 0; i < chunk; i++) {
                    gain += (target - gain) * 0.00012;        // ~0.4 s fades
                    alpha += (targetAlpha - alpha) * 0.00008;
                    lpState += alpha * (l[pos] - lpState);
                    pos = (pos + 1) % l.length;
                    int s = (int) Math.round(Math.max(-1, Math.min(1, lpState * gain)) * 32767);
                    buf[2 * i] = (byte) s; buf[2 * i + 1] = (byte) (s >> 8);
                }
                line.write(buf, 0, buf.length);
                if (!raining && gain < 0.0005) { if (++silentChunks > 20) break; } else silentChunks = 0;
            }
            line.drain();
        } catch (Exception ignored) {
        } finally {
            synchronized (MarshintineRainAudio.class) { worker = null; }
        }
    }
}
