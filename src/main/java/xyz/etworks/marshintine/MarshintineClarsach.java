package xyz.etworks.marshintine;

import java.util.Random;

/**
 * v0.1.131 "Soundscapes VI: The Clarsach". A small Highland harp the player can play. Hold it and right-click: the note
 * follows where you look, low when you look down and high when you look up, across two octaves of an A minor
 * pentatonic scale (no wrong notes). Sneak and right-click to strum a chord rolled up from that note. The tone is a
 * plucked string (a Karplus-Strong delay line with a soft low-pass and a little body resonance). Original sound;
 * nothing is sampled.
 *
 * Crafted from a Rose Gold ingot over a frame of planks strung with string:
 * <pre>
 *   .  R  P
 *   P  S  P
 *   P  P  .
 * </pre>
 * (R rose gold, P planks, S string.)
 */
public final class MarshintineClarsach {
    private MarshintineClarsach() {}

    public static final int ID = 636;
    public static final float RATE = 22050f;
    static final int PLANKS = 10, STRING = 140, ROSE_GOLD = 87;
    /** A minor pentatonic over two octaves from A3: A C D E G A C D E G A. */
    static final int[] SCALE = {0, 3, 5, 7, 10, 12, 15, 17, 19, 22, 24};
    static final double BASE_HZ = 220.0;
    public static final float COOLDOWN = 0.14f;

    /** Pure: the scale step (0..10) for a look pitch in degrees (the game's convention: +90 straight down, -90 straight up). */
    public static int step(float pitchDeg) {
        double t = (90.0 - Math.max(-90, Math.min(90, pitchDeg))) / 180.0;   // 0 looking down .. 1 looking up
        return (int) Math.max(0, Math.min(SCALE.length - 1, Math.round(t * (SCALE.length - 1))));
    }

    /** Pure: the frequency of a scale step. */
    public static double hz(int step) { return BASE_HZ * Math.pow(2, SCALE[Math.max(0, Math.min(SCALE.length - 1, step))] / 12.0); }

    /** Pure: the steps of a chord rolled up from this one (root, third and fifth of the scale, an octave below if it would run off the top). */
    public static int[] chord(int step) {
        int s = step + 4 >= SCALE.length ? step - 5 : step;
        s = Math.max(0, s);
        return new int[]{s, Math.min(SCALE.length - 1, s + 2), Math.min(SCALE.length - 1, s + 4)};
    }

    /** A plucked string (mono, -1..1). Pure apart from rng (the excitation noise). */
    public static float[] pluck(double hz, double seconds, Random rng) {
        int n = (int) (RATE * seconds), period = Math.max(2, (int) Math.round(RATE / hz));
        float[] buf = new float[period], out = new float[n];
        for (int i = 0; i < period; i++) buf[i] = (float) (rng.nextDouble() * 2 - 1) * 0.8f;
        double lp = 0, body = 0;
        int p = 0;
        for (int i = 0; i < n; i++) {
            int q = (p + 1) % period;
            float v = buf[p];
            buf[p] = (float) (0.4985 * (buf[p] + buf[q]));   // averaging = the string losing its brightness
            p = q;
            lp += 0.5 * (v - lp);
            body += 0.02 * (lp - body);                       // a little warmth from the soundboard
            double env = Math.min(1.0, (n - i) / (RATE * 0.25));
            out[i] = (float) ((lp * 0.85 + body * 0.6) * env);
        }
        float peak = 1e-6f;
        for (float v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) out[i] = out[i] / peak * 0.8f;
        return out;
    }

    /** A strum: the chord's notes rolled about 45 ms apart. */
    public static float[] strum(int step, Random rng) {
        int[] c = chord(step);
        int gap = (int) (RATE * 0.045);
        float[] out = new float[(int) (RATE * 2.4) + gap * c.length];
        for (int k = 0; k < c.length; k++) {
            float[] s = pluck(hz(c[k]), 2.4, rng);
            for (int i = 0; i < s.length; i++) out[k * gap + i] += s[i] * 0.55f;
        }
        return out;
    }

    // ---- crafting ----
    /** The shaped recipe: a rose-gold pin on a plank frame strung with string. Returns {id, count} or null. */
    public static int[] recipe(int[] grid, int h, int w) {
        if (grid == null || h != 3 || w != 3 || grid.length != 9) return null;
        int[] want = {0, ROSE_GOLD, PLANKS, PLANKS, STRING, PLANKS, PLANKS, PLANKS, 0};
        for (int i = 0; i < 9; i++) if (grid[i] != want[i]) return null;
        return new int[]{ID, 1};
    }

    // ---- icon ----
    /** The item's 16 x 16 icon: a dark wooden harp frame with a pale pillar and gold strings. */
    public static int[] icon16() {
        int[] t = new int[256];
        int wood = 0xFF6A4426, dark = 0xFF3E2614, gold = 0xFFE8C060, pin = 0xFFD89A6A;
        for (int y = 2; y <= 14; y++) { t[y * 16 + 3] = wood; t[y * 16 + 4] = dark; }        // the pillar
        for (int x = 3; x <= 12; x++) { int y = 2 + (x - 3) / 3; t[y * 16 + x] = wood; t[(y + 1) * 16 + x] = dark; }   // the arched neck
        for (int y = 5; y <= 14; y++) { int x = 12 - (14 - y) / 4; t[y * 16 + x] = wood; t[y * 16 + x + 1] = dark; }   // the soundbox
        for (int x = 3; x <= 13; x++) t[14 * 16 + x] = dark;                                   // the foot
        for (int s = 5; s <= 11; s += 2) {                                                     // the strings
            int top = 3 + (s - 3) / 3 + 1;
            for (int y = top; y <= 13; y++) if (t[y * 16 + s] == 0) t[y * 16 + s] = gold;
        }
        t[2 * 16 + 3] = pin; t[2 * 16 + 4] = pin;
        return t;
    }

    // ---- playing ----
    static float cooldown;
    static final Random RNG = new Random();

    /** Called each frame. */
    public static void tick(float dt) { if (cooldown > 0) cooldown -= dt; }

    /** Right-click with the clarsach in hand. Returns true when a note was played (the click is consumed either way while held). */
    public static boolean play(float pitchDeg, boolean sneaking) {
        if (cooldown > 0) return false;
        cooldown = sneaking ? COOLDOWN * 3 : COOLDOWN;
        int st = step(pitchDeg);
        float[] s = sneaking ? strum(st, RNG) : pluck(hz(st), 2.2, RNG);
        float vol = GameOptions.musicVolume * SoundEngine.masterVolume;
        if (vol <= 0f) vol = 0.4f * SoundEngine.masterVolume;   // a harp in your hands should be heard even with the music off
        MarshintineAudioMixer.playSfx(s, RATE, Math.min(1f, vol * 0.7f), 0f);
        MarshintineSubtitles.add(sneaking ? "Clarsach strummed" : "Clarsach plays", 0);
        java.util.Map<String, Object> ev = new java.util.LinkedHashMap<>(); ev.put("step", st); ev.put("strum", sneaking);
        MarshintineScripting.fire("clarsach_played", ev);   /* v0.1.133: the Compendium counts the notes */
        return true;
    }
}
