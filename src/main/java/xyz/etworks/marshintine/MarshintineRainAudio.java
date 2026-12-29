package xyz.etworks.marshintine;

import java.util.Random;

/**
 * Continuous rain ambience (v0.1.4), replacing the short scratchy bursts.
 *
 * <p>A 5 second loop is synthesised once: pink noise (Paul Kellet's filter) blended with brown noise (leaky
 * integrated white noise) for the body of the rain, a sprinkle of soft drop ticks, then a one-pole low-pass. The
 * loop's last 0.4 s is equal-power crossfaded into its start, so it repeats without a click or audible seam. The
 * shared mixer (v0.1.28) plays it with a smoothed gain (fade in/out) and a second, smoothed low-pass whose
 * cutoff drops when the player is under cover, so rain sounds muffled through a roof or from a cave.</p>
 */
public final class MarshintineRainAudio {
    private MarshintineRainAudio() {}

    public static final float RATE = 22050f;
    public static final float LOOP_SECONDS = 5.0f, CROSSFADE_SECONDS = 0.4f;

    private static volatile boolean raining = false, muffled = false;
    /** v0.1.190 Cozy III: 0..1, how close a roof is over your head while it rains (set by the game): the patter on the roof and the drips from the eaves. */
    public static volatile float roof;
    private static volatile Object worker;   // v0.1.28: the live stream, or null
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
        RainStream r = new RainStream();
        worker = r;
        MarshintineAudioMixer.addStream(r);   // v0.1.28: mixed into the shared output, no line of its own
    }

    /**
     * v0.1.190: rain on a roof. Each drop taps one of two resonances (slates and boards), a few dozen a second, and
     * every second or three a heavier drip falls from the eaves with a little falling "plink". next() gives one sample.
     */
    public static final class Patter {
        final Random rng; double y1, y2, z1, z2, dripPh, dripT = -1, dripF, nextDrip;
        static final double R1 = 0.985, R2 = 0.991, W1 = 2 * Math.PI * 2350 / RATE, W2 = 2 * Math.PI * 930 / RATE;
        public Patter(Random r) { rng = r; nextDrip = RATE * (0.5 + r.nextDouble()); }
        public float next(double level) {
            if (level <= 1e-5) { y1 *= 0.9; y2 *= 0.9; z1 *= 0.9; z2 *= 0.9; return 0f; }
            double a = 0, b = 0;
            if (rng.nextDouble() < 46.0 / RATE) { double k = 0.5 + rng.nextDouble(); if (rng.nextBoolean()) a = k; else b = k; }
            double y = a + 2 * R1 * Math.cos(W1) * y1 - R1 * R1 * y2; y2 = y1; y1 = y;
            double z = b + 2 * R2 * Math.cos(W2) * z1 - R2 * R2 * z2; z2 = z1; z1 = z;
            double d = 0;
            if (--nextDrip <= 0) { dripT = 0; dripF = 1500 + rng.nextDouble() * 600; nextDrip = RATE * (1.2 + rng.nextDouble() * 2.6); }
            if (dripT >= 0) { double t = dripT / RATE; dripPh += 2 * Math.PI * dripF * (1 - 0.35 * Math.min(1, t / 0.06)) / RATE; d = Math.sin(dripPh) * Math.exp(-t * 38); if ((dripT += 1) > RATE * 0.25) dripT = -1; }
            return (float) ((y * 0.05 + z * 0.06 + d * 0.11) * level);
        }
    }
    /** The patter as a buffer (pure; for tests). */
    public static float[] patter(Random r, double seconds, double level) { Patter p = new Patter(r); float[] o = new float[(int) (RATE * seconds)]; for (int i = 0; i < o.length; i++) o[i] = p.next(level); return o; }

    /** The rain loop as a mixer stream: smoothed gain and cover low-pass, ends itself after a stretch of silence. */
    static final class RainStream implements MarshintineAudioMixer.Stream {
        final float[] l = loop();
        double gain = 0, lpState = 0, alpha = 0.6, roofGain = 0;
        final Patter patter = new Patter(new Random(0x524F4F46L));
        int pos = 0, silentFrames = 0;
        @Override public boolean add(float[] outL, float[] outR, int n) {
            double target = raining ? GameOptions.weatherVolume * SoundEngine.masterVolume * (muffled ? 0.45 : 1.0) * 0.32 : 0.0;
            double targetAlpha = muffled ? 0.08 : 0.6;    // muffled: a much lower cutoff
            double targetRoof = raining ? roof * GameOptions.weatherVolume * SoundEngine.masterVolume : 0.0;
            for (int i = 0; i < n; i++) {
                gain += (target - gain) * 0.00012;        // ~0.4 s fades
                roofGain += (targetRoof - roofGain) * 0.00008;
                alpha += (targetAlpha - alpha) * 0.00008;
                lpState += alpha * (l[pos] - lpState);
                pos = (pos + 1) % l.length;
                float v = (float) (lpState * gain);
                float p = patter.next(roofGain);   /* v0.1.190 rain on the roof */
                outL[i] += v + p * 1.04f; outR[i] += v + p * 0.96f;
            }
            if (!raining && gain < 0.0005) silentFrames += n; else silentFrames = 0;
            if (silentFrames > RATE / 2) { synchronized (MarshintineRainAudio.class) { if (worker == this) worker = null; } return false; }
            return true;
        }
    }
}
