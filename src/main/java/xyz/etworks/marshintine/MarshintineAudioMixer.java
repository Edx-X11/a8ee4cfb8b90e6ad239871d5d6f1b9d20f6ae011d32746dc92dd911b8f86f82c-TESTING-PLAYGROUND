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
                } else { outL[i] += sl * v.g; outR[i] += sr * v.g; }
            }
        }
        for (int i = 0; i < n; i++) { outL[i] = limit(outL[i]); outR[i] = limit(outR[i]); }
    }

    /** Starts the audio thread once (it plays silence until a voice arrives). */
    public static synchronized void start() {
        if (running) return;
        running = true;
        Thread t = new Thread(MarshintineAudioMixer::run, "marsh-audio-mixer");
        t.setDaemon(true); t.start();
    }

    private static void run() {
        float[] l = new float[BLOCK], r = new float[BLOCK];
        byte[] buf = new byte[BLOCK * 4];
        AudioFormat fmt = new AudioFormat(RATE, 16, 2, true, false);
        SourceDataLine line = null;
        try { line = AudioSystem.getSourceDataLine(fmt); line.open(fmt, BLOCK * 4 * 4); line.start(); deviceOk = true; }
        catch (Exception | LinkageError e) { line = null; deviceOk = false; }   // no sound device: keep time silently
        long next = System.nanoTime();
        while (running) {
            mix(l, r, BLOCK);
            if (line != null) {
                for (int i = 0; i < BLOCK; i++) {
                    int a = Math.round(l[i] * 32767f), b = Math.round(r[i] * 32767f);
                    buf[4 * i] = (byte) a; buf[4 * i + 1] = (byte) (a >> 8); buf[4 * i + 2] = (byte) b; buf[4 * i + 3] = (byte) (b >> 8);
                }
                line.write(buf, 0, buf.length);
            } else {
                next += BLOCK * 1_000_000_000L / RATE;
                long sleep = (next - System.nanoTime()) / 1_000_000L;
                if (sleep > 0) try { Thread.sleep(sleep); } catch (InterruptedException e) { return; }
            }
        }
    }
}
