package xyz.etworks.marshintine;

import java.util.Random;
import java.util.Set;

/**
 * v0.1.130 "Soundscapes V: The Living Land". A quiet bed of sound under the music that follows where the player stands
 * (wind on the moor, water lapping by the lochs, leaves in the woods, the hush of snow, the hum of the Hollow), with
 * the odd call laid over it: a curlew on the moor by day, songbirds in the woods, an owl after dark, a gull by the sea.
 *
 * Everything is synthesised; nothing is sampled. Beds are seamless loops built once per kind. One mixer stream plays
 * the current bed and the last one, cross-fading over about four seconds when the place changes. The loudness follows
 * the Weather slider and the master volume, like the rain and the wind. The bed choice reads the same place tags as
 * the music director, so the two always agree about where the player is.
 */
public final class MarshintineAmbience {
    private MarshintineAmbience() {}

    public static final float RATE = 22050f, LOOP_SECONDS = 8f, CROSSFADE_SECONDS = 1f;

    /** The kinds of ground sound. */
    public enum Bed { NONE, MOOR, WATER, SEA, FOREST, SNOW, CAVE, HOLLOW, VEIL, SKY }

    /** The calls that can sound over a bed. */
    public enum Call { CURLEW, SONGBIRD, OWL, GULL, DRIP, CRICKET, FROG }   /* v0.1.190 crickets and frogs on warm nights */

    /** Pure: the bed that fits these place tags (the same tags the music director builds). */
    public static Bed bedFor(Set<String> t) {
        if (t == null || t.isEmpty()) return Bed.NONE;
        if (t.contains("hollow")) return Bed.HOLLOW;
        if (t.contains("veil")) return Bed.VEIL;
        if (t.contains("sky")) return Bed.SKY;
        if (t.contains("cave") || t.contains("deep")) return Bed.CAVE;
        if (t.contains("high") || t.contains("snow")) return Bed.SNOW;
        if (t.contains("sea")) return Bed.SEA;
        if (t.contains("water")) return Bed.WATER;
        if (t.contains("forest")) return Bed.FOREST;
        if (t.contains("moor")) return Bed.MOOR;
        return Bed.MOOR;   // open Highland ground: a soft wind
    }

    /** Pure apart from rng: a call that fits, or null for none this time. Rain keeps the birds quiet. */
    public static Call callFor(Set<String> t, Random rng) {
        if (t == null) return null;
        Bed b = bedFor(t);
        boolean night = t.contains("night"), rain = t.contains("rain");
        switch (b) {
            case CAVE: return rng.nextInt(3) == 0 ? Call.DRIP : null;
            case HOLLOW: case VEIL: case SKY: case SNOW: case NONE: return null;
            default: break;
        }
        if (rain) return null;
        if (dawn > 0.5f && b != Bed.SEA) return Call.SONGBIRD;   /* v0.1.189 the dawn chorus, wherever there's land */
        if (night && !winter) {   /* v0.1.190 Cozy III: warm nights sing */
            int r = rng.nextInt(10);
            if (b == Bed.WATER) return r < 5 ? Call.FROG : r < 8 ? Call.CRICKET : null;
            if (b == Bed.FOREST || b == Bed.MOOR) return r < 6 ? Call.CRICKET : r < 8 ? Call.OWL : null;
            return null;
        }
        if (night) return (b == Bed.FOREST || b == Bed.MOOR) && rng.nextInt(2) == 0 ? Call.OWL : null;
        switch (b) {
            case SEA: return Call.GULL;
            case FOREST: return Call.SONGBIRD;
            case MOOR: case WATER: return rng.nextInt(3) == 0 ? Call.SONGBIRD : Call.CURLEW;
            default: return null;
        }
    }

    /** v0.1.189: 1 while the sun comes up (set by the game): the dawn chorus. */
    public static volatile float dawn;
    /** Seconds until the next call: long and uneven, so the land never sounds like a loop (v0.1.189: much livelier at dawn). */
    public static double nextCallDelay(Random rng) { return dawn > 0.5f ? 4 + rng.nextDouble() * 7 : warmNight ? 5 + rng.nextDouble() * 9 : 18 + rng.nextDouble() * 40; }
    /** v0.1.190: set by the game: winter (no crickets or frogs), and whether it's a warm night out (calls come oftener). */
    public static volatile boolean winter, warmNight;

    /** Subtitle text for a call. */
    public static String subtitle(Call c) {
        return switch (c) {
            case CURLEW -> "Curlew calls";
            case SONGBIRD -> "Birds sing";
            case OWL -> "Owl hoots";
            case GULL -> "Gull cries";
            case DRIP -> "Water drips";
            case CRICKET -> "Crickets chirp";
            case FROG -> "A frog croaks";
        };
    }

    // ---- loops ----
    private static final float[][] LOOPS = new float[Bed.values().length][];

    /** The seamless loop for a bed (mono, -1..1, peak 0.9). Built once and cached. NONE has no loop. */
    public static synchronized float[] loop(Bed b) {
        if (b == Bed.NONE) return null;
        if (LOOPS[b.ordinal()] == null) LOOPS[b.ordinal()] = build(b, new Random(0xA4B1E0L + b.ordinal() * 7919L));
        return LOOPS[b.ordinal()];
    }

    static float[] build(Bed b, Random rng) {
        int n = (int) (RATE * LOOP_SECONDS), fade = (int) (RATE * CROSSFADE_SECONDS);
        float[] raw = new float[n + fade];
        double brown = 0, lp = 0, lp2 = 0, hp = 0, prevW = 0, bp1 = 0, bp2 = 0;
        double bf = 2 * Math.sin(Math.PI * bandHz(b) / RATE), q = 0.25;
        double hum = 0;
        double sw1 = 0, sw2 = 0;   /* v0.1.205 a soft two-pole low-pass for the water beds */
        double[] laps = new double[64]; int lapCount = 0;   /* v0.1.205 when each wave laps at the shore, unevenly */
        if (b == Bed.WATER) for (double tl = 0.2; tl < raw.length / RATE && lapCount < laps.length; tl += 1.6 + rng.nextDouble() * 1.6) laps[lapCount++] = tl;
        for (int i = 0; i < raw.length; i++) {
            double t = i / RATE, w = rng.nextDouble() * 2 - 1;
            brown = (brown + 0.02 * w) / 1.02;
            lp += 0.05 * (brown * 8 - lp);
            lp2 += 0.25 * (w - lp2);
            hp = 0.9 * (hp + w - prevW); prevW = w;
            bp1 += bf * bp2; double h = w - bp1 - q * bp2; bp2 += bf * h;
            sw1 += 0.10 * (w - sw1); sw2 += 0.10 * (sw1 - sw2);
            double v;
            switch (b) {
                case MOOR: {   // low wind that breathes in and out
                    double g = 0.6 + 0.4 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2 + Math.sin(t * 0.9));
                    v = lp * g; break; }
                case WATER: {   /* v0.1.205 small waves lapping at the shore: a soft, low wash that comes in quickly and drains away, at uneven times (it used to breathe in and out as bright hiss) */
                    double env = 0;
                    for (int k = 0; k < lapCount; k++) { double d = t - laps[k]; if (d < 0 || d > 3.5) continue; env += (1 - Math.exp(-d / 0.09)) * Math.exp(-d / 0.65) * (0.65 + 0.35 * Math.sin(k * 2.3)); }
                    v = sw2 * 1.5 * (0.08 + env) + lp * 0.16; break; }
                case SEA: {   // long rolling surf
                    double s = Math.pow(Math.max(0, Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 1)), 2) + 0.5 * Math.pow(Math.max(0, Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2 + 1)), 4);
                    v = (sw2 * 0.9 + lp * 0.45) * (0.2 + s); break; }   /* v0.1.205 softer: low wash, no bright hiss */
                case FOREST: {   // leaves: bright noise that flutters with the breeze
                    double flutter = 0.5 + 0.5 * Math.sin(t * 2 * Math.PI * 3.1 + Math.sin(t * 1.7) * 2);
                    double breeze = 0.4 + 0.6 * Math.pow(Math.max(0, Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2)), 2);
                    v = hp * 0.25 * flutter * breeze + lp * 0.2; break; }
                case SNOW: {   // a high hushing wind
                    double g = 0.5 + 0.5 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 3 + Math.sin(t * 0.6) * 1.3);
                    v = bp2 * 0.5 * g + lp * 0.35 * g; break; }
                case CAVE: {   // a far-off rumble
                    v = lp * 0.9 + Math.sin(t * 2 * Math.PI * 41.25) * 0.05; break; }
                case HOLLOW: {   // a deep, slow hum with a beat between two tones
                    hum = Math.sin(t * 2 * Math.PI * 55) * 0.5 + Math.sin(t * 2 * Math.PI * 55.25) * 0.5;
                    v = hum * 0.35 * (0.7 + 0.3 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS)) + lp * 0.4; break; }
                case VEIL: {   // airy shimmer
                    double g = 0.5 + 0.5 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2);
                    v = bp2 * 0.45 * g + Math.sin(t * 2 * Math.PI * 880) * 0.015 * g + lp * 0.2; break; }
                case SKY: {   // thin high wind
                    double g = 0.55 + 0.45 * Math.sin(t * 2 * Math.PI / LOOP_SECONDS * 2 + 0.5);
                    v = (lp2 * 0.35 + bp2 * 0.25) * g; break; }
                default: v = 0;
            }
            raw[i] = (float) v;
        }
        float[] out = new float[n];
        System.arraycopy(raw, 0, out, 0, n);
        for (int i = 0; i < fade; i++) {
            double x = (i + 0.5) / fade;
            out[i] = (float) (raw[i] * Math.sin(x * Math.PI / 2) + raw[n + i] * Math.cos(x * Math.PI / 2));
        }
        float peak = 1e-6f;
        for (float v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) out[i] = out[i] / peak * 0.9f;
        return out;
    }

    static double bandHz(Bed b) {
        return switch (b) { case WATER -> 900; case SNOW -> 2400; case VEIL -> 3200; case SKY -> 1800; default -> 600; };
    }

    /** Level of each bed against the others (beds sit well under the music). */
    public static float level(Bed b) {
        return switch (b) {
            case NONE -> 0f; case MOOR -> 0.10f; case WATER -> 0.11f; case SEA -> 0.13f; case FOREST -> 0.09f; case SNOW -> 0.09f;
            case CAVE -> 0.12f; case HOLLOW -> 0.12f; case VEIL -> 0.08f; case SKY -> 0.09f;
        };
    }

    // ---- calls ----
    /** Renders a call (mono, -1..1). Pure apart from rng. */
    public static float[] render(Call c, Random rng) {
        return switch (c) {
            case CURLEW -> curlew(rng);
            case SONGBIRD -> songbird(rng);
            case OWL -> owl(rng);
            case GULL -> gull(rng);
            case DRIP -> drip(rng);
            case CRICKET -> cricket(rng);
            case FROG -> frog(rng);
        };
    }

    private static float[] tone(int n) { return new float[n]; }

    /** A curlew: a slow rising whistle, then a bubbling trill, the sound of the Highland moor. */
    static float[] curlew(Random rng) {
        int n = (int) (RATE * 2.6); float[] s = tone(n); double ph = 0, base = 1500 + rng.nextInt(200);
        for (int i = 0; i < n; i++) {
            double t = i / RATE, f;
            if (t < 0.9) f = base + 700 * (t / 0.9);
            else f = base + 600 + 260 * Math.sin((t - 0.9) * 2 * Math.PI * 14);
            ph += 2 * Math.PI * f / RATE;
            double env = Math.min(1, t / 0.15) * Math.min(1, (2.6 - t) / 0.5) * (t > 0.9 && t < 1.0 ? 0.6 : 1);
            s[i] = (float) (Math.sin(ph) * env * 0.5);
        }
        return s;
    }

    /** v0.1.190 a field cricket: two or three bursts of quick high pulses, soft and far off. */
    static float[] cricket(Random rng) {
        int bursts = 2 + rng.nextInt(3); double f = 4300 + rng.nextInt(700), gap = 0.32 + rng.nextDouble() * 0.2;
        int n = (int) (RATE * (bursts * gap + 0.2)); float[] s = tone(n); double ph = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE; int k = (int) (t / gap); double u = t - k * gap;
            ph += 2 * Math.PI * f / RATE;
            if (k >= bursts || u > 0.16) continue;
            double pulse = Math.max(0, Math.sin(u * 2 * Math.PI * 28));   // 28 pulses a second, four or five in a burst
            s[i] = (float) (Math.sin(ph) * pulse * pulse * Math.sin(Math.PI * u / 0.16) * 0.22);
        }
        return s;
    }
    /** v0.1.190 a frog by the loch: two low rolling croaks. */
    static float[] frog(Random rng) {
        int n = (int) (RATE * 1.1); float[] s = tone(n); double ph = 0, f0 = 170 + rng.nextInt(70);
        for (int i = 0; i < n; i++) {
            double t = i / RATE, c = t < 0.38 ? t / 0.38 : t > 0.55 && t < 0.95 ? (t - 0.55) / 0.4 : -1;
            ph += 2 * Math.PI * (f0 * (1 - 0.12 * Math.max(0, c))) / RATE;
            if (c < 0) continue;
            double roll = 0.5 + 0.5 * Math.sin(t * 2 * Math.PI * 38), env = Math.sin(Math.PI * c);
            double v = Math.sin(ph) + 0.45 * Math.sin(ph * 2) + 0.25 * Math.sin(ph * 3);
            s[i] = (float) (v * roll * env * 0.24);
        }
        return s;
    }

    /** A handful of quick chirps at random pitches. */
    static float[] songbird(Random rng) {
        int notes = 3 + rng.nextInt(5); int n = (int) (RATE * (0.12 * notes + 0.3)); float[] s = tone(n);
        int at = 0;
        for (int k = 0; k < notes; k++) {
            double f0 = 2600 + rng.nextInt(1600), f1 = f0 + (rng.nextBoolean() ? 900 : -700); int len = (int) (RATE * (0.06 + rng.nextDouble() * 0.05)); double ph = 0;
            for (int i = 0; i < len && at + i < n; i++) {
                double x = i / (double) len; ph += 2 * Math.PI * (f0 + (f1 - f0) * x) / RATE;
                s[at + i] += (float) (Math.sin(ph) * Math.sin(Math.PI * x) * 0.4);
            }
            at += len + (int) (RATE * (0.03 + rng.nextDouble() * 0.06));
        }
        return s;
    }

    /** An owl: a short low hoot, a pause, then a longer wavering one. */
    static float[] owl(Random rng) {
        int n = (int) (RATE * 2.0); float[] s = tone(n); double f = 360 + rng.nextInt(40), ph = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE, env;
            if (t < 0.35) env = Math.sin(Math.PI * t / 0.35);
            else if (t < 0.75) env = 0;
            else if (t < 1.9) env = Math.sin(Math.PI * (t - 0.75) / 1.15) * (1 + 0.15 * Math.sin(t * 2 * Math.PI * 7));
            else env = 0;
            double ff = f * (t < 0.75 ? 1.06 : 1.0) * (1 - 0.04 * Math.max(0, t - 0.75));
            ph += 2 * Math.PI * ff / RATE;
            s[i] = (float) ((Math.sin(ph) + 0.25 * Math.sin(2 * ph)) * env * 0.4);
        }
        return s;
    }

    /** A gull: two or three falling cries. */
    static float[] gull(Random rng) {
        int cries = 2 + rng.nextInt(2); int len = (int) (RATE * 0.32), gap = (int) (RATE * 0.12); float[] s = tone(cries * (len + gap));
        for (int k = 0; k < cries; k++) {
            double f0 = 1500 + rng.nextInt(300), ph = 0;
            for (int i = 0; i < len; i++) {
                double x = i / (double) len, f = f0 * (1 - 0.35 * x);
                ph += 2 * Math.PI * f / RATE;
                double v = Math.sin(ph) + 0.5 * Math.sin(2 * ph) + 0.3 * Math.sin(3 * ph);
                s[k * (len + gap) + i] = (float) (v * Math.sin(Math.PI * Math.min(1, x * 1.4)) * 0.22);
            }
        }
        return s;
    }

    /** A single drip with a little ring. */
    static float[] drip(Random rng) {
        int n = (int) (RATE * 0.5); float[] s = tone(n); double f0 = 1100 + rng.nextInt(500), ph = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE; ph += 2 * Math.PI * f0 * (1 + 0.6 * Math.exp(-t * 40)) / RATE;
            s[i] = (float) (Math.sin(ph) * Math.exp(-t * 12) * 0.45);
        }
        return s;
    }

    // ---- live state (game thread writes, audio thread reads) ----
    private static volatile Bed bed = Bed.NONE;
    /** v0.1.132: set by the game: how much open sky the camera sees (0 indoors .. 1 outside), and whether it is under water. */
    public static volatile float openness = 1f;
    public static volatile boolean underwater;
    /** Pure: how loud the bed is for where the player stands. Indoors the wind and birds are muffled; under water, near silence. */
    public static float placeScale(Bed b, float open, boolean wet) {
        if (wet) return 0.12f;
        if (b == Bed.CAVE || b == Bed.HOLLOW || b == Bed.VEIL) return 1f;   // these surround you anyway
        return 0.3f + 0.7f * Math.max(0f, Math.min(1f, open));
    }
    private static volatile Object worker;
    private static double callTimer = 25;
    private static final Random RNG = new Random();

    /** The bed playing (or fading in) now. */
    public static Bed current() { return bed; }

    /** Called every frame from the game with the music director's place tags (null outside a world). */
    public static void update(Set<String> tags, double dt) {
        Bed want = tags == null ? Bed.NONE : bedFor(tags);
        bed = want;
        float vol = GameOptions.weatherVolume * SoundEngine.masterVolume;
        if (want != Bed.NONE && worker == null && vol > 0f) start();
        if (tags == null || vol <= 0f) return;
        callTimer -= dt;
        if (callTimer <= 0) {
            callTimer = nextCallDelay(RNG);
            Call c = callFor(tags, RNG);
            if (c != null && !underwater && (openness > 0.25f || c == Call.DRIP)) {   /* v0.1.132: no birdsong through the walls */
                MarshintineSubtitles.add(subtitle(c), 0);
                MarshintineAudioMixer.playSfx(render(c, RNG), RATE, vol * 0.35f, (float) (RNG.nextDouble() * 1.4 - 0.7));
            }
        }
    }

    /** Stops the bed at once (world closed). */
    public static void reset() { bed = Bed.NONE; callTimer = 25; }

    private static synchronized void start() {
        if (worker != null) return;
        BedStream s = new BedStream();
        worker = s;
        MarshintineAudioMixer.addStream(s);
    }

    /** The bed as a mixer stream: plays the current loop and fades out the last one; ends itself once silent. */
    static final class BedStream implements MarshintineAudioMixer.Stream {
        Bed on = Bed.NONE, off = Bed.NONE;
        float[] a, b;
        int pa, pb, silent;
        double ga, gb;
        @Override public boolean add(float[] outL, float[] outR, int n) {
            Bed want = bed;
            if (want != on) {   // the old bed becomes the fading one
                if (b == null || ga >= gb) { off = on; b = a; pb = pa; gb = ga; }   /* v0.1.134 audit: on a quick back-and-forth, keep the louder of the two fading so nothing cuts off with a click */
                if (want == off && b != null) { Bed t = on; on = off; off = t; float[] ta = a; a = b; b = ta; int tp = pa; pa = pb; pb = tp; double tg = ga; ga = gb; gb = tg; }
                else { on = want; a = loop(want); pa = 0; ga = 0; }
            }
            double vol = GameOptions.weatherVolume * SoundEngine.masterVolume;
            double target = a == null ? 0 : level(on) * vol * placeScale(on, openness, underwater);
            double rate = 1.0 / (RATE * 4);   // ~4 s glide
            for (int i = 0; i < n; i++) {
                ga += (target - ga) * rate * 6;
                gb += (0 - gb) * rate * 6;
                float v = 0;
                if (a != null) { v += a[pa] * ga; pa = (pa + 1) % a.length; }
                if (b != null && gb > 1e-5) { v += b[pb] * gb; pb = (pb + 1) % b.length; }
                outL[i] += v; outR[i] += v;
            }
            if (b != null && gb < 1e-5) b = null;
            if (target < 0.0005 && ga < 0.0005 && b == null) silent += n; else silent = 0;
            if (silent > RATE / 2) { synchronized (MarshintineAmbience.class) { if (worker == this) worker = null; } return false; }
            return true;
        }
    }
}
