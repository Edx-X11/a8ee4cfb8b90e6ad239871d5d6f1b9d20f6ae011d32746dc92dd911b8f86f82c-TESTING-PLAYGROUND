package xyz.etworks.marshintine;

import javax.sound.sampled.*;
import java.util.*;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * Music that is composed and synthesised by the game itself (Alpha v0.1.12): no recordings, no samples, nothing
 * borrowed. Every piece is written note by note from a seed (scale, phrase shape, rhythm, chords) and played by small
 * built-in instruments: a plucked clarsach (Karplus-Strong string), a tin whistle, a fiddle, a soft pad, a drone and
 * hand bells, with a little room reverb.
 * <ul>
 *   <li><b>Ambient music</b> plays now and then while you explore (a few minutes of quiet between pieces), in the
 *       mood of the moment: bright airs by day, slow haar music at night, sparse drones and bells underground and an
 *       eerie Phrygian pad in the Misty Veil. Every piece is new.</li>
 *   <li><b>Music discs</b> (items 313-316, found in chests) hold four fixed tunes for the Highland Jukebox (block 60):
 *       right-click it with a disc to play, right-click again to take the disc out. The tune fades with distance.</li>
 * </ul>
 * Volume follows Master x Music.
 */
public final class MarshintineMusic {
    private MarshintineMusic() {}

    public static final int RATE = 22050;
    public static final int FIRST_DISC = 313, DISC_COUNT = 4;

    static final int[] DORIAN = {0, 2, 3, 5, 7, 9, 10}, AEOLIAN = {0, 2, 3, 5, 7, 8, 10}, MIXOLYDIAN = {0, 2, 4, 5, 7, 9, 10},
            PENTA_MINOR = {0, 3, 5, 7, 10}, PHRYGIAN = {0, 1, 3, 5, 7, 8, 10}, IONIAN = {0, 2, 4, 5, 7, 9, 11};

    public enum Style { AIR, HAAR, REEL, STONES, VEIL }
    public enum Mood { DAY, NIGHT, CAVE, VEIL, NONE }

    /** A tune: everything needed to compose it again, note for note. */
    public record Piece(String key, String title, int[] mode, int root, int bpm, int bars, Style style, long seed) { }

    public static final Piece[] DISCS = {
        new Piece("heather_brae", "Heather on the Brae", DORIAN, 62, 84, 24, Style.AIR, 0x4EA7L),
        new Piece("haar_loch", "Haar over Loch Brannoch", AEOLIAN, 57, 58, 16, Style.HAAR, 0x4AA2L),
        new Piece("clachan_reel", "The Clachan Reel", MIXOLYDIAN, 62, 116, 32, Style.REEL, 0xC1AC4AL),
        new Piece("standing_stones", "Song of the Standing Stones", PENTA_MINOR, 52, 52, 16, Style.STONES, 0x570E5L),
    };

    public static Piece disc(int itemId) { int i = itemId - FIRST_DISC; return i >= 0 && i < DISC_COUNT ? DISCS[i] : null; }

    /** v0.1.16: the six piano discs (items 365..370), played by {@link MarshintineSoundtrack}. */
    public static final int FIRST_PIANO_DISC = 365, PIANO_DISC_COUNT = 6;
    public static MarshintineSoundtrack.Plan pianoDisc(int itemId) { int i = itemId - FIRST_PIANO_DISC; return i >= 0 && i < PIANO_DISC_COUNT ? MarshintineSoundtrack.DISCS[i] : null; }
    /** v0.1.52: the three Hollow discs (items 448..450). */
    public static final int FIRST_HOLLOW_DISC = 448, HOLLOW_DISC_COUNT = 3;
    public static MarshintineSoundtrack.Plan hollowDisc(int itemId) { int i = itemId - FIRST_HOLLOW_DISC; return i >= 0 && i < HOLLOW_DISC_COUNT ? MarshintineSoundtrack.HOLLOW_DISCS[i] : null; }
    /** v0.1.114: the Sky's four discs (items 596..599). */
    public static final int FIRST_SKY_DISC = 596, SKY_DISC_COUNT = 4;
    public static MarshintineSoundtrack.Plan skyDisc(int itemId) { int i = itemId - FIRST_SKY_DISC; return i >= 0 && i < SKY_DISC_COUNT ? MarshintineSoundtrack.SKY_DISCS[i] : null; }
    /** v0.1.126: the Soundscapes discs (items 629..): Under the Hill, Stone Lullaby; v0.1.127 Escoterra, Five Lanterns. */
    public static final int FIRST_DEEP_DISC = 629, DEEP_DISC_COUNT = 7;   /* v0.1.131: 635 The Five Knights */   /* v0.1.129: 634 Highland Nocturne */   /* v0.1.128: 633 Silver & Salt */
    public static MarshintineSoundtrack.Plan deepDisc(int itemId) { int i = itemId - FIRST_DEEP_DISC; return i >= 0 && i < DEEP_DISC_COUNT ? MarshintineSoundtrack.DEEP_DISCS[i] : null; }
    /** Any composed disc: the v0.1.16 six, the v0.1.52 Hollow three, the v0.1.114 Sky four or the v0.1.126 deep two. */
    public static MarshintineSoundtrack.Plan planDisc(int itemId) { MarshintineSoundtrack.Plan p = pianoDisc(itemId); if (p == null) p = hollowDisc(itemId); if (p == null) p = skyDisc(itemId); return p != null ? p : deepDisc(itemId); }
    /** True for every music disc item (313..316, 365..370 and 448..450). */
    public static boolean isDisc(int itemId) { return disc(itemId) != null || planDisc(itemId) != null; }
    /** A disc's title, or null. */
    public static String discTitle(int itemId) { Piece p = disc(itemId); if (p != null) return p.title(); MarshintineSoundtrack.Plan q = planDisc(itemId); return q == null ? null : q.title(); }

    /** A disc's music as stereo float samples (the four v0.1.12 tunes are mono, so both sides carry it). */
    static float[][] discPcm(int itemId) {
        MarshintineSoundtrack.Plan q = planDisc(itemId);
        if (q != null) return MarshintineSoundtrack.render(q);
        short[] s = pcm(disc(itemId));
        float[] m = new float[s.length];
        for (int i = 0; i < s.length; i++) m[i] = s[i] / 32768f;
        return new float[][]{m, m.clone()};
    }

    /** A fresh ambient piece for a mood (seeded, so tests can repeat it). */
    public static Piece ambient(Mood m, long seed) {
        Random r = new Random(seed);
        return switch (m) {
            case NIGHT -> new Piece("ambient_night", "Night Haar", r.nextBoolean() ? AEOLIAN : DORIAN, 55 + r.nextInt(5), 54 + r.nextInt(10), 12, Style.HAAR, seed);
            case CAVE -> new Piece("ambient_cave", "Under the Hill", PENTA_MINOR, 45 + r.nextInt(5), 48 + r.nextInt(8), 10, Style.STONES, seed);
            case VEIL -> new Piece("ambient_veil", "Beyond the Veil", PHRYGIAN, 50 + r.nextInt(4), 50, 10, Style.VEIL, seed);
            default -> new Piece("ambient_day", "Highland Air", r.nextInt(3) == 0 ? IONIAN : (r.nextBoolean() ? DORIAN : MIXOLYDIAN), 60 + r.nextInt(5), 72 + r.nextInt(18), 16, Style.AIR, seed);
        };
    }

    // ==============================================================================================
    // Composition
    // ==============================================================================================

    /** One note: start and length in beats, MIDI pitch, voice, loudness. */
    public record Note(double beat, double len, int midi, String voice, float amp) { }

    static int pitch(int[] mode, int root, int degree) {
        int oct = Math.floorDiv(degree, mode.length), idx = Math.floorMod(degree, mode.length);
        return root + oct * 12 + mode[idx];
    }

    static final double[][] AIR_RHYTHMS = {{2, 1, 1}, {1, 1, 2}, {1.5, 0.5, 1, 1}, {3, 1}, {1, 1, 1, 1}, {2, 2}};
    static final double[][] SLOW_RHYTHMS = {{4}, {2, 2}, {3, 1}, {2, 1, 1}};
    static final double[][] REEL_RHYTHMS = {{0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5}, {1, 0.5, 0.5, 0.5, 0.5, 1}, {0.5, 0.5, 1, 0.5, 0.5, 1}};

    /** One bar of melody as scale degrees from a random walk, ending near home on the last bar of a phrase. */
    static List<double[]> phrase(Random r, double[][] rhythms, int bars, int startDeg, int range) {
        List<double[]> out = new ArrayList<>();   // {beatInPhrase, len, degree}
        int deg = startDeg; double beat = 0;
        for (int b = 0; b < bars; b++) {
            double[] rh = rhythms[r.nextInt(rhythms.length)];
            if (b == bars - 1) rh = new double[]{rhythms == REEL_RHYTHMS ? 2 : 4};   // a long closing note (reels: half a bar)
            for (int i = 0; i < rh.length; i++) {
                double p = r.nextDouble();
                int step = p < 0.42 ? 1 : p < 0.80 ? -1 : p < 0.88 ? 2 : p < 0.95 ? -2 : (r.nextBoolean() ? 4 : -3);
                deg = Math.max(-1, Math.min(range, deg + step));
                if (b == bars - 1) deg = r.nextInt(3) == 0 ? 4 : (r.nextBoolean() ? 0 : 7);   // home: tonic, octave or fifth
                out.add(new double[]{beat, rh[i], deg});
                beat += rh[i];
            }
            if (rhythms == REEL_RHYTHMS && b == bars - 1) beat += 2;
        }
        return out;
    }

    /** Composes a piece: an A A' B A tune over a four-chord pattern, with accompaniment for its style. */
    public static List<Note> compose(Piece p) {
        Random r = new Random(p.seed());
        int[] prog = switch (p.style()) {
            case REEL -> new int[]{0, 6, 3, 0};
            case HAAR -> new int[]{0, 5, 6, 0};
            case STONES -> new int[]{0, 0, 3, 0};
            case VEIL -> new int[]{0, 1, 0, 6};
            default -> p.mode() == DORIAN ? new int[]{0, 3, 0, 6} : new int[]{0, 4, 3, 4};
        };
        if (p.mode().length == 5) prog = new int[]{0, 0, 2, 0};
        double[][] rhythms = switch (p.style()) { case REEL -> REEL_RHYTHMS; case AIR -> AIR_RHYTHMS; default -> SLOW_RHYTHMS; };
        String lead = switch (p.style()) { case REEL -> "fiddle"; case HAAR -> "whistle"; case STONES -> "bell"; case VEIL -> "whistle"; default -> r.nextBoolean() ? "harp" : "whistle"; };
        List<double[]> a = phrase(r, rhythms, 4, 4, 9), b = phrase(r, rhythms, 4, 6, 11), a2 = phrase(new Random(p.seed() ^ 0x5A5AL), rhythms, 4, 4, 9);
        // A' keeps A's first three bars and changes the ending
        List<double[]> aPrime = new ArrayList<>();
        for (double[] n : a) if (n[0] < 12) aPrime.add(n);
        for (double[] n : a2) if (n[0] >= 12) aPrime.add(n);
        List<List<double[]>> form = List.of(a, aPrime, b, a);
        List<Note> notes = new ArrayList<>();
        int beatsPerBar = 4, sections = Math.max(1, p.bars() / 4);
        float leadAmp = p.style() == Style.STONES ? 0.55f : 0.42f;
        for (int s = 0; s < sections; s++) {
            List<double[]> ph = form.get(s % form.size());
            double base = s * 4.0 * beatsPerBar;
            boolean rest = p.style() == Style.STONES && s % 2 == 1;   // the stones breathe: every other phrase is bare
            if (!rest) for (double[] n : ph) notes.add(new Note(base + n[0], n[1] * (lead.equals("harp") ? 1.6 : 0.95), pitch(p.mode(), p.root(), (int) n[2]), lead, leadAmp));
            for (int bar = 0; bar < 4; bar++) {
                int chordDeg = prog[bar % prog.length];
                double cb = base + bar * beatsPerBar;
                int c0 = pitch(p.mode(), p.root() - 12, chordDeg), c1 = pitch(p.mode(), p.root() - 12, chordDeg + 2), c2 = pitch(p.mode(), p.root() - 12, chordDeg + 4);
                switch (p.style()) {
                    case AIR -> { for (int k = 0; k < 4; k++) notes.add(new Note(cb + k, 1.6, new int[]{c0, c1, c2, c1}[k], "harp", 0.22f)); }
                    case REEL -> { notes.add(new Note(cb, 1.0, c0 - 12, "harp", 0.28f)); notes.add(new Note(cb + 1, 0.8, c1, "harp", 0.18f)); notes.add(new Note(cb + 2, 1.0, c0 - 12, "harp", 0.26f)); notes.add(new Note(cb + 3, 0.8, c2, "harp", 0.18f)); }
                    case HAAR, VEIL -> { notes.add(new Note(cb, 4.2, c0, "pad", 0.20f)); notes.add(new Note(cb, 4.2, c1, "pad", 0.16f)); notes.add(new Note(cb, 4.2, c2, "pad", 0.14f)); }
                    case STONES -> { if (bar % 2 == 0) notes.add(new Note(cb, 8.0, c0, "pad", 0.16f)); if (rest && bar == 1) notes.add(new Note(cb + 2, 3, pitch(p.mode(), p.root(), 4 + r.nextInt(3)), "bell", 0.32f)); }
                }
            }
        }
        if (p.style() == Style.REEL || p.style() == Style.STONES || p.style() == Style.VEIL) {   // a drone under the whole tune
            double total = sections * 16.0;
            notes.add(new Note(0, total, p.root() - 24, "drone", p.style() == Style.REEL ? 0.16f : 0.20f));
            notes.add(new Note(0, total, p.root() - 17, "drone", p.style() == Style.REEL ? 0.10f : 0.12f));
        }
        return notes;
    }

    /** Length of a piece in seconds (with a two-second tail for the reverb). */
    public static double seconds(Piece p) { return Math.max(1, p.bars() / 4) * 16 * 60.0 / p.bpm() + 2.0; }

    // ==============================================================================================
    // Synthesis
    // ==============================================================================================

    static double freq(int midi) { return 440.0 * Math.pow(2.0, (midi - 69) / 12.0); }

    /** Renders a piece to 16-bit mono PCM at {@link #RATE} (pure and deterministic). */
    public static short[] render(Piece p) {
        double spb = 60.0 / p.bpm();
        int n = (int) (seconds(p) * RATE);
        float[] mix = new float[n];
        Random noise = new Random(p.seed() * 31 + 7);
        for (Note note : compose(p)) {
            int start = (int) (note.beat() * spb * RATE);
            double dur = note.len() * spb;
            if (start >= n) continue;
            switch (note.voice()) {
                case "harp" -> pluck(mix, start, freq(note.midi()), Math.min(dur + 0.8, 3.0), note.amp(), noise);
                case "whistle" -> tone(mix, start, freq(note.midi()), dur, note.amp(), 0, noise);
                case "fiddle" -> tone(mix, start, freq(note.midi()), dur, note.amp() * 0.8f, 1, noise);
                case "pad" -> tone(mix, start, freq(note.midi()), dur, note.amp(), 2, noise);
                case "drone" -> tone(mix, start, freq(note.midi()), dur, note.amp(), 3, noise);
                case "bell" -> bell(mix, start, freq(note.midi()), Math.max(dur, 2.5), note.amp());
                default -> { }
            }
        }
        reverb(mix);
        float peak = 1e-6f;
        for (float v : mix) peak = Math.max(peak, Math.abs(v));
        float g = 0.85f / peak;
        short[] out = new short[n];
        for (int i = 0; i < n; i++) out[i] = (short) Math.round(Math.max(-1f, Math.min(1f, mix[i] * g)) * 32000f);
        int fade = Math.min(n, RATE);   // a one-second fade out
        for (int i = 0; i < fade; i++) out[n - 1 - i] = (short) (out[n - 1 - i] * (i / (float) fade));
        return out;
    }

    /** A plucked string (Karplus-Strong): a burst of noise in a delay line that loses its brightness as it rings. */
    static void pluck(float[] mix, int start, double f, double secs, float amp, Random noise) {
        int period = Math.max(2, (int) Math.round(RATE / f));
        float[] line = new float[period];
        for (int i = 0; i < period; i++) line[i] = noise.nextFloat() * 2f - 1f;
        int len = (int) (secs * RATE), idx = 0;
        float prev = 0f;
        for (int i = 0; i < len && start + i < mix.length; i++) {
            float cur = line[idx];
            float next = 0.4985f * (cur + prev);
            prev = cur; line[idx] = next; idx = (idx + 1) % period;
            float env = i < 40 ? i / 40f : 1f;
            mix[start + i] += cur * amp * env;
        }
    }

    /** Sustained voices: 0 whistle, 1 fiddle, 2 pad, 3 drone. */
    static void tone(float[] mix, int start, double f, double secs, float amp, int kind, Random noise) {
        int len = (int) (secs * RATE), rel = (int) ((kind == 2 ? 0.8 : kind == 3 ? 1.5 : 0.07) * RATE);
        double att = kind == 2 ? 0.6 : kind == 3 ? 1.2 : kind == 1 ? 0.06 : 0.035;
        double ph = 0, ph2 = 0, lp = 0, lpCut = kind == 2 ? 0.05 : kind == 3 ? 0.04 : 0.22;
        for (int i = 0; i < len + rel && start + i < mix.length; i++) {
            double t = i / (double) RATE;
            double vib = (kind <= 1 && t > 0.18) ? 1.0 + (kind == 1 ? 0.006 : 0.004) * Math.sin(2 * Math.PI * (kind == 1 ? 6.0 : 5.4) * t) : 1.0;
            ph += f * vib / RATE; ph -= Math.floor(ph);
            ph2 += f * 1.004 / RATE; ph2 -= Math.floor(ph2);
            double s = switch (kind) {
                case 0 -> Math.sin(2 * Math.PI * ph) + 0.12 * Math.sin(4 * Math.PI * ph) + (noise.nextDouble() - 0.5) * 0.05;
                case 1 -> (2 * ph - 1) * 0.7 + (2 * ph2 - 1) * 0.3;
                case 2 -> ((2 * ph - 1) + (2 * ph2 - 1)) * 0.5;
                default -> (2 * ph - 1);
            };
            if (kind >= 1) { lp += (s - lp) * lpCut; s = lp; }
            double env = Math.min(1.0, t / att);
            if (i > len) env *= 1.0 - (i - len) / (double) rel;
            if (kind == 3) env *= 0.85 + 0.15 * Math.sin(2 * Math.PI * 0.11 * t);
            mix[start + i] += (float) (s * env * amp);
        }
    }

    /** A hand bell: two-operator FM with a bright strike that mellows. */
    static void bell(float[] mix, int start, double f, double secs, float amp) {
        int len = (int) (secs * RATE);
        for (int i = 0; i < len && start + i < mix.length; i++) {
            double t = i / (double) RATE;
            double mod = 2.2 * Math.exp(-t * 3.0) * Math.sin(2 * Math.PI * f * 3.5 * t);
            mix[start + i] += (float) (Math.sin(2 * Math.PI * f * t + mod) * Math.exp(-t * 1.6) * amp * Math.min(1.0, t * 400));
        }
    }

    /** A small room: three feedback combs mixed in quietly. */
    static void reverb(float[] mix) {
        int[] d = {(int) (0.0297 * RATE), (int) (0.0371 * RATE), (int) (0.0411 * RATE)};
        float[] wet = new float[mix.length];
        for (int k = 0; k < d.length; k++) {
            float[] c = new float[mix.length];
            for (int i = 0; i < mix.length; i++) c[i] = mix[i] + (i >= d[k] ? c[i - d[k]] * 0.72f : 0f);
            for (int i = 0; i < mix.length; i++) wet[i] += c[i];
        }
        for (int i = 0; i < mix.length; i++) mix[i] = mix[i] * 0.8f + wet[i] * 0.09f;
    }

    // ==============================================================================================
    // Playback
    // ==============================================================================================

    private static final Map<String, short[]> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(8, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, short[]> e) { return size() > 4; }
    });

    static short[] pcm(Piece p) { return CACHE.computeIfAbsent(p.key() + ":" + p.seed(), k -> render(p)); }

    /** Plays PCM in small chunks so the volume can change while it plays; returns false when stopped early. */
    static boolean stream(short[] pcm, DoubleSupplier gain, java.util.function.BooleanSupplier stop) {
        AudioFormat fmt = new AudioFormat(RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(fmt)) {
            line.open(fmt, RATE / 2 * 2); line.start();
            byte[] buf = new byte[2048 * 2];
            double g = gain.getAsDouble();
            for (int i = 0; i < pcm.length; i += 2048) {
                if (stop.getAsBoolean()) { line.flush(); return false; }
                double target = Math.max(0, Math.min(1, gain.getAsDouble()));
                int m = Math.min(2048, pcm.length - i);
                for (int k = 0; k < m; k++) {
                    g += (target - g) * 0.002;   // glide, no clicks
                    int v = (int) (pcm[i + k] * g);
                    buf[2 * k] = (byte) v; buf[2 * k + 1] = (byte) (v >> 8);
                }
                line.write(buf, 0, m * 2);
            }
            line.drain();
            return true;
        } catch (Exception | LinkageError e) { return false; }   // no sound device: stay silent
    }

    // ---- ambient ----------------------------------------------------------------------------------

    private static volatile boolean ambientRunning, ambientStop;
    static volatile String nowPlaying = "";

    /** Starts the v0.1.12 ambient music thread once (superseded by {@link MarshintineMusicDirector} in v0.1.16; kept for tools). */
    public static synchronized void startAmbient(Supplier<Mood> mood) {
        if (ambientRunning) return;
        ambientRunning = true;
        Thread t = new Thread(() -> {
            Random r = new Random();
            long wait = 50_000 + r.nextInt(40_000);   // the first piece comes about a minute in
            while (true) {
                try { Thread.sleep(wait); } catch (InterruptedException e) { return; }
                wait = 150_000 + r.nextInt(240_000);    // then two and a half to six and a half minutes of quiet
                Mood m = mood.get();
                if (m == Mood.NONE || discPlaying() || GameOptions.musicVolume <= 0f || GameOptions.masterVolume <= 0f) { wait = 20_000; continue; }
                Piece p = ambient(m, r.nextLong());
                short[] pcm = render(p);
                ambientStop = false; nowPlaying = p.title();
                MarshintineSubtitles.add("Music: " + p.title(), 0);
                stream(pcm, () -> 0.55 * GameOptions.masterVolume * GameOptions.musicVolume, () -> ambientStop || discPlaying());
                nowPlaying = "";
            }
        }, "marsh-music");
        t.setDaemon(true); t.start();
    }

    /** Fades the current ambient piece out (a disc starting, leaving to the title screen). */
    public static void stopAmbient() { ambientStop = true; }

    // ---- jukebox ----------------------------------------------------------------------------------

    private static volatile long discToken;
    static volatile int discX, discY, discZ, discItem;

    public static boolean discPlaying() { return discItem != 0; }
    public static boolean playingAt(int x, int y, int z) { return discItem != 0 && discX == x && discY == y && discZ == z; }

    /** Volume of a jukebox heard from {@code dist} blocks away: full within 6, silent beyond 48 (pure). */
    public static double attenuation(double dist) { return dist <= 6 ? 1.0 : dist >= 48 ? 0.0 : Math.pow(1.0 - (dist - 6) / 42.0, 1.6); }

    /**
     * Starts a disc at a jukebox (v0.1.16: through the shared mixer, placed in stereo and muffled by walls; see
     * {@link MarshintineJukebox#updateSpatial}). {@code distance} is kept for older callers.
     */
    public static void playDisc(int itemId, int x, int y, int z, DoubleSupplier distance) {
        String title = discTitle(itemId);
        if (title == null) return;
        long token = ++discToken;
        discX = x; discY = y; discZ = z; discItem = itemId;
        MarshintineAudioMixer.start();
        MarshintineSubtitles.add("Jukebox: " + title, 0);
        java.util.concurrent.CompletableFuture.supplyAsync(() -> discPcm(itemId)).thenAccept(pcm -> {
            if (discToken == token) MarshintineAudioMixer.play(MarshintineAudioMixer.JUKEBOX, new MarshintineAudioMixer.Voice("disc:" + itemId, pcm, 0f));
        });
    }

    public static void stopDisc() { discToken++; discItem = 0; MarshintineAudioMixer.stop(MarshintineAudioMixer.JUKEBOX); }
}
