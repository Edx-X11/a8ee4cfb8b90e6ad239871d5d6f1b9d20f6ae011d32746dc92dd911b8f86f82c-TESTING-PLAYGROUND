package xyz.etworks.marshintine;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * One stereo output for all music (Alpha v0.1.16): two music voices (so a piece can cross-fade into the next) and the
 * jukebox voice, mixed in floating point on a single audio thread and passed through a soft limiter that keeps every
 * sample strictly inside [-1, 1], so nothing ever clips or crackles however loud the mix gets.
 * <p>
 * Each voice glides towards the gain, pan and muffle the game sets (never jumps, so volume changes are click-free). The
 * jukebox voice is placed in stereo by the listener's direction to it and dulled through walls (a one-pole low-pass
 * plus a gain cut). When the computer has no sound device the mixer still runs on a timer, so music timing (and every
 * test) behaves the same.
 * <p>
 * v0.1.28: this is now the game's only audio output. Sound effects ({@link #playSfx}) and the rain and wind loops
 * ({@link Stream}) are mixed here too, instead of each opening (and closing) a line of its own, which crackled and
 * stuttered on macOS. The mix runs at {@link #RATE} and an output stage resamples it (cubic Hermite) to the rate the
 * device prefers (48 or 44.1 kHz), adds a little dither and writes 16-bit stereo, with a larger buffer on macOS.
 */
public final class MarshintineAudioMixer {
    private MarshintineAudioMixer() {}

    public static final int RATE = MarshintineSoundtrack.RATE, MUSIC_A = 0, MUSIC_B = 1, JUKEBOX = 2, SLOTS = 3;
    static final int BLOCK = 1024;

    /** One playing sound: stereo samples, a play position and the targets the game sets. */
    public static final class Voice {
        public final String id; final float[] l, r; int pos;
        public volatile float gain, pan, muffle;   // targets, set by the game thread
        float g, p, m, lpL, lpR;                   // current values, glided on the audio thread
        public volatile boolean done;
        public Voice(String id, float[][] lr, float gain) { this.id = id; this.l = lr[0]; this.r = lr[1]; this.gain = gain; this.g = 0; }
        public int length() { return l.length; }
        public int position() { return pos; }
        public double secondsLeft() { return Math.max(0, (l.length - pos) / (double) RATE); }
    }

    static final Voice[] VOICES = new Voice[SLOTS];

    // ---- v0.1.28: sound effects and streams --------------------------------------------------------------------------
    /** Most sound effects at once; past this the oldest fades out quickly to make room. */
    public static final int MAX_SFX = 40;
    /** A one-shot mono sound effect, resampled from its own rate to the mix rate. */
    static final class Sfx {
        final float[] s; final double step; double pos; final float gl, gr; int fade = -1;
        Sfx(float[] s, double step, float gain, float pan) { this.s = s; this.step = step; float[] pg = panGains(pan); gl = gain * pg[0]; gr = gain * pg[1]; }
    }
    static final java.util.concurrent.ConcurrentLinkedQueue<Sfx> INCOMING = new java.util.concurrent.ConcurrentLinkedQueue<>();
    static final java.util.ArrayList<Sfx> SFX = new java.util.ArrayList<>();
    /** A continuous source (rain, wind): adds n frames into l and r; returns false once it has finished for good. */
    public interface Stream { boolean add(float[] l, float[] r, int n); }
    static final java.util.concurrent.CopyOnWriteArrayList<Stream> STREAMS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Tests turn this off so they can drive mix() themselves without the audio thread running too. */
    static volatile boolean autoStart = true;

    /** Queues a sound effect (samples in -1..1 at {@code rate} Hz, centred). Never blocks. */
    public static void playSfx(float[] mono, float rate, float gain) { playSfx(mono, rate, gain, 0f); }

    /** Queues a sound effect with a pan (-1 left .. 1 right). Never blocks; starts the output on first use. */
    public static void playSfx(float[] mono, float rate, float gain, float pan) {
        if (mono == null || mono.length == 0 || !(gain > 0f)) return;
        INCOMING.add(new Sfx(mono, rate / (double) RATE, gain, pan));
        if (autoStart) start();
    }

    /** Adds a stream (rain, wind) to the mix; it stays until its add() returns false. */
    public static void addStream(Stream s) { if (s != null && !STREAMS.contains(s)) STREAMS.add(s); if (autoStart) start(); }

    /** Sound effects playing right now (for tests and the debug screen). */
    public static int sfxCount() { return SFX.size() + INCOMING.size(); }

    private static void mixSfx(float[] outL, float[] outR, int n) {
        for (Sfx x; (x = INCOMING.poll()) != null; ) SFX.add(x);
        int over = SFX.size() - MAX_SFX;
        for (int k = 0; k < SFX.size() && over > 0; k++) if (SFX.get(k).fade < 0) { SFX.get(k).fade = 96; over--; }   // oldest first, ~4 ms fade
        for (java.util.Iterator<Sfx> it = SFX.iterator(); it.hasNext(); ) {
            Sfx x = it.next(); float[] a = x.s; boolean end = false;
            for (int i = 0; i < n; i++) {
                int j = (int) x.pos;
                if (j >= a.length) { end = true; break; }
                float v = x.step == 1.0 ? a[j] : (float) (a[j] + (x.pos - j) * ((j + 1 < a.length ? a[j + 1] : 0f) - a[j]));
                if (x.fade >= 0) { v *= x.fade / 96f; if (--x.fade < 0) { end = true; break; } }
                outL[i] += v * x.gl; outR[i] += v * x.gr;
                x.pos += x.step;
            }
            if (end) it.remove();
        }
        for (Stream st : STREAMS) {
            boolean keep;
            try { keep = st.add(outL, outR, n); } catch (RuntimeException e) { keep = false; }
            if (!keep) STREAMS.remove(st);
        }
    }

    /** Catmull-Rom (cubic Hermite) interpolation between b and c at t in [0, 1). */
    static float hermite(float a, float b, float c, float d, float t) {
        float c1 = 0.5f * (c - a), c2 = a - 2.5f * b + 2f * c - 0.5f * d, c3 = 0.5f * (d - a) + 1.5f * (b - c);
        return ((c3 * t + c2) * t + c1) * t + b;
    }

    /**
     * Turns the mix (at RATE) into a stream at the device rate. Holds one block plus four samples of history so
     * every output sample has its four neighbours; pull() mixes a new step whenever it runs out.
     */
    static final class Upsampler {
        static final int UB = 256;   // mix in small steps so a new sound starts within ~12 ms
        final double step; double pos = 1.0;
        final float[] bl = new float[UB + 4], br = new float[UB + 4], tl = new float[UB], tr = new float[UB];
        Upsampler(int outRate) { step = RATE / (double) outRate; }
        void pull(float[] outL, float[] outR, int n) {
            for (int k = 0; k < n; k++) {
                int i = (int) pos;
                if (i + 2 >= bl.length) {
                    System.arraycopy(bl, UB, bl, 0, 4); System.arraycopy(br, UB, br, 0, 4);
                    mix(tl, tr, UB);
                    System.arraycopy(tl, 0, bl, 4, UB); System.arraycopy(tr, 0, br, 4, UB);
                    pos -= UB; i -= UB;
                }
                float t = (float) (pos - i);
                outL[k] = limit(hermite(bl[i - 1], bl[i], bl[i + 1], bl[i + 2], t));
                outR[k] = limit(hermite(br[i - 1], br[i], br[i + 1], br[i + 2], t));
                pos += step;
            }
        }
    }

    /** True on macOS (bigger output buffer there). */
    static boolean mac() { return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac"); }
    /** Output rate actually in use (0 until the device opens, or with no device). */
    public static volatile int outputRate;
    /** Set when the output buffer option changes: the audio thread reopens the device. */
    public static volatile boolean reopen;

    /** Output buffer in seconds for the Audio option (0 small, 1 normal = per system, 2 large). */
    public static double bufferSeconds(int setting, boolean mac) {
        return switch (setting) { case 0 -> mac ? 0.09 : 0.05; case 2 -> 0.25; default -> mac ? 0.14 : 0.09; };
    }

    /** "48 KHZ 16-BIT STEREO", or "NO SOUND DEVICE", for the Audio page. */
    public static String outputText() {
        int r = outputRate;
        if (r <= 0) return deviceOk ? "STARTING" : (running ? "NO SOUND DEVICE" : "OFF");
        return (r % 1000 == 0 ? (r / 1000) + "" : String.format(java.util.Locale.ROOT, "%.1f", r / 1000.0)) + " KHZ 16-BIT STEREO";
    }
    private static volatile boolean running;
    static volatile boolean deviceOk;

    public static synchronized void play(int slot, Voice v) { VOICES[slot] = v; }
    public static Voice voice(int slot) { return VOICES[slot]; }
    public static void stop(int slot) { Voice v = VOICES[slot]; if (v != null) v.done = true; VOICES[slot] = null; }

    /** The soft limiter: transparent below 0.8, then a smooth knee that never reaches 1 (pure). */
    public static float limit(float x) {
        float a = Math.abs(x);
        if (a <= 0.8f) return x;
        float y = 0.8f + 0.2f * (float) Math.tanh((a - 0.8f) / 0.2f);
        return Math.copySign(Math.min(y, 0.99997f), x);
    }

    /** Equal-power pan gains {left, right} for pan in -1..1 (centre: both 1). */
    public static float[] panGains(float pan) {
        double a = (Math.max(-1, Math.min(1, pan)) + 1) * Math.PI / 4;
        return new float[]{(float) (Math.cos(a) * Math.sqrt(2)), (float) (Math.sin(a) * Math.sqrt(2))};
    }

    /** Mixes the next n frames of every voice into out (cleared first), limited to [-1, 1]. */
    public static void mix(float[] outL, float[] outR, int n) {
        java.util.Arrays.fill(outL, 0, n, 0f); java.util.Arrays.fill(outR, 0, n, 0f);
        for (int s = 0; s < SLOTS; s++) {
            Voice v = VOICES[s];
            if (v == null) continue;
            if (v.done) { if (VOICES[s] == v) VOICES[s] = null; continue; }
            boolean positional = s == JUKEBOX;
            float[] pg = positional ? panGains(v.p) : null;   // pan follows the glided value, block by block
            for (int i = 0; i < n; i++) {
                if (v.pos >= v.l.length) { v.done = true; break; }
                v.g += (v.gain - v.g) * 0.0015f;      // ~30 ms glides
                v.p += (v.pan - v.p) * 0.0015f;
                v.m += (v.muffle - v.m) * 0.0015f;
                float sl = v.l[v.pos], sr = v.r[v.pos]; v.pos++;
                if (positional) {
                    float mono = (sl + sr) * 0.5f;
                    float a = 1f - 0.92f * v.m;        // walls: duller and quieter
                    v.lpL += (mono - v.lpL) * a;
                    float x = v.lpL * (1f - 0.45f * v.m) * v.g;
                    outL[i] += x * pg[0]; outR[i] += x * pg[1];
                } else if (v.m > 0.002f) {   /* v0.1.132: muffled (under water): a low-pass on both sides, a little quieter */
                    float a = 1f - 0.94f * v.m;
                    v.lpL += (sl - v.lpL) * a; v.lpR += (sr - v.lpR) * a;
                    float q = (1f - 0.35f * v.m) * v.g;
                    outL[i] += v.lpL * q; outR[i] += v.lpR * q;
                } else { v.lpL = sl; v.lpR = sr; outL[i] += sl * v.g; outR[i] += sr * v.g; }
            }
        }
        mixSfx(outL, outR, n);   // v0.1.28
        for (int i = 0; i < n; i++) { outL[i] = limit(outL[i]); outR[i] = limit(outR[i]); }
    }

    /** Starts the audio thread once (it plays silence until a voice arrives). */
    public static synchronized void start() {
        if (running) return;
        running = true;
        Thread t = new Thread(MarshintineAudioMixer::run, "marsh-audio-mixer");
        t.setDaemon(true); t.setPriority(Thread.MAX_PRIORITY); t.start();   // v0.1.28: keep the output fed
    }

    private static void run() {
        while (running) {
            reopen = false;
            // v0.1.28: open the device at the rate it prefers (most Macs and modern PCs run at 48 kHz); fall back down
            SourceDataLine line = null; int outRate = RATE;
            for (int rate : new int[]{48000, 44100, RATE}) {
                try {
                    AudioFormat fmt = new AudioFormat(rate, 16, 2, true, false);
                    SourceDataLine l = AudioSystem.getSourceDataLine(fmt);
                    int frames = (int) (rate * bufferSeconds(GameOptions.audioBuffer, mac()));   // macOS: mac() ? 0.14 : 0.09 by default
                    l.open(fmt, frames * 4); l.start();
                    line = l; outRate = rate; break;
                } catch (Exception | LinkageError e) { line = null; }
            }
            deviceOk = line != null; outputRate = deviceOk ? outRate : 0;
            if (line == null) {   // no sound device: keep time silently, as before
                float[] l = new float[BLOCK], r = new float[BLOCK];
                long next = System.nanoTime();
                while (running && !reopen) {
                    mix(l, r, BLOCK);
                    next += BLOCK * 1_000_000_000L / RATE;
                    long sleep = (next - System.nanoTime()) / 1_000_000L;
                    if (sleep > 0) try { Thread.sleep(sleep); } catch (InterruptedException e) { return; }
                }
                continue;
            }
            final int OUT = 512;
            float[] l = new float[OUT], r = new float[OUT];
            byte[] buf = new byte[OUT * 4];
            Upsampler up = new Upsampler(outRate);
            int seed = 0x2545F491;
            while (running && !reopen) {
                up.pull(l, r, OUT);
                for (int i = 0; i < OUT; i++) {
                    // triangular dither of about one 16-bit step keeps quiet fades smooth instead of grainy
                    seed ^= seed << 13; seed ^= seed >>> 17; seed ^= seed << 5; float d1 = (seed & 0xFFFF) / 65536f;
                    seed ^= seed << 13; seed ^= seed >>> 17; seed ^= seed << 5; float d2 = (seed & 0xFFFF) / 65536f;
                    float dither = d1 - d2;
                    int a = Math.max(-32767, Math.min(32767, Math.round(l[i] * 32767f + dither)));
                    int b = Math.max(-32767, Math.min(32767, Math.round(r[i] * 32767f + dither)));
                    buf[4 * i] = (byte) a; buf[4 * i + 1] = (byte) (a >> 8); buf[4 * i + 2] = (byte) b; buf[4 * i + 3] = (byte) (b >> 8);
                }
                line.write(buf, 0, buf.length);
            }
            try { line.stop(); line.flush(); line.close(); } catch (Exception ignored) { }
        }
    }
}
