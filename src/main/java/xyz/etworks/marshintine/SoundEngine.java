package xyz.etworks.marshintine;

import javax.sound.sampled.*;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SoundEngine {
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "marshintine-sound-physics"); t.setDaemon(true); return t;
    });
    private static final Random RNG = new Random();
    public static volatile float masterVolume = 0.85f; public static volatile SoundPhysicsEngine.AcousticEnv currentEnv = new SoundPhysicsEngine.AcousticEnv(0f, 0.08f, 45f);

    public static void playPop() { synth(440.0, 1520.0, 44, 0.24, 0.0, false, false); }
    /** Soft menu click (master volume only). */
    public static void playUiClick() { synth(660.0, 880.0, 26, 0.12, 0.0, true, false); }

    /** Short animal call for the Mobs volume: baa (sheep), low moo (coo) or a chime (wisp). */
    public static void playMobCall(int kind, double distance) { MarshintineSubtitles.add(MarshintineSubtitles.mobCall(kind), 0);   // v0.1.12 subtitles
        double near = Math.max(0.0, 1.0 - distance / 20.0);
        if (near <= 0.02 || GameOptions.mobVolume <= 0f) return;
        double v = 0.20 * near * GameOptions.mobVolume;
        if (kind == MarshintinePassiveMobs.BAA) synth(420.0, 360.0, 260, v, 0.10, true, true);
        else if (kind == MarshintinePassiveMobs.COO) synth(150.0, 118.0, 420, v * 1.1, 0.06, true, true);
        else if (kind == MarshintinePassiveMobs.ELDER_COO) synth(96.0, 70.0, 760, v * 1.5, 0.08, true, true);   // deep, long low
        else if (kind == MarshintinePassiveMobs.CHICKEN) { synth(820.0, 640.0, 90, v * 0.7, 0.18, true, true); synth(760.0, 600.0, 70, v * 0.5, 0.18, true, true); }   // cluck
        else if (kind == MarshintinePassiveMobs.DUCK) synth(540.0, 380.0, 170, v * 0.8, 0.30, true, true);   // nasal quack
        else if (kind == MarshintineWildlife.WOLF) { synth(360.0, 210.0, 90, v * 0.9, 0.45, true, true); synth(330.0, 200.0, 80, v * 0.7, 0.45, true, true); }   // bark
        else if (kind == MarshintineWildlife.DEER) synth(160.0, 92.0, 650, v * 1.0, 0.40, true, true);   // a stag's bellow
        else if (kind == MarshintineWildlife.PUFFIN) synth(290.0, 250.0, 260, v * 0.5, 0.10, true, true); // low purring grunt
        else if (kind == MarshintineWildlife.SEAL) synth(470.0, 310.0, 240, v * 0.8, 0.25, true, true);   // seal bark
        else if (kind == MarshintineWildlife.JELLYFISH) { }                                                // silent
        // v0.1.6 hostile creatures
        else if (kind == MarshintineHostiles.PALESKEER) { synth(1400.0, 2600.0, 420, v * 0.6, 0.55, true, true); synth(700.0, 1300.0, 380, v * 0.4, 0.6, true, true); } // screech
        else if (kind == MarshintineHostiles.DROVI || kind == MarshintineHostiles.DREEK) synth(120.0, 85.0, 700, v * 0.9, 0.55, true, true);   // low groan
        else if (kind == MarshintineHostiles.SKELETON || kind == MarshintineHostiles.DRAGGS) { synth(900.0, 600.0, 60, v * 0.6, 0.9, false, true); synth(760.0, 520.0, 60, v * 0.5, 0.9, false, true); } // clatter
        else if (kind == MarshintineHostiles.BOG_SLIME) synth(180.0, 300.0, 160, v * 0.7, 0.2, true, true);  // squelch
        else if (kind == MarshintineHostiles.CRAG_SPIDER) synth(2400.0, 1800.0, 260, v * 0.35, 0.95, false, true); // hiss
        else if (kind == MarshintineHostiles.LOST_MINER || kind == MarshintineHostiles.PALE_MINER) synth(1800.0, 1700.0, 50, v * 0.5, 0.1, true, true); // pick clink
        else if (kind == MarshintineHostiles.GAUNT_MINER) synth(70.0, 55.0, 900, v * 1.0, 0.7, true, true);   // rumble
        else synth(1180.0, 1640.0, 160, v * 0.6, 0.0, false, true);
    }

    /**
     * One burst of rain hiss for the Weather volume. When the player has no open sky above (caves, houses)
     * the burst is quieter and low-passed, so storms sound muffled through the roof.
     */
    public static void playRainBurst(boolean muffled) { MarshintineSubtitles.add("Rain patters", 0);   // v0.1.12 subtitles
        if (GameOptions.weatherVolume <= 0f || masterVolume <= 0f) return;
        final float gain = GameOptions.weatherVolume * masterVolume * (muffled ? 0.45f : 1.0f);
        POOL.submit(() -> {
            try {
                float rate = 22050f; int samples = (int) (rate * 1.25); float[] buf = new float[samples];
                double lp = 0.0, alpha = muffled ? 0.10 : 0.55;
                for (int i = 0; i != samples; i++) {
                    double t = (double) i / samples;
                    double env = Math.min(1.0, t * 6.0) * Math.min(1.0, (1.0 - t) * 6.0);
                    double n = RNG.nextDouble() * 2.0 - 1.0;
                    if (RNG.nextInt(900) == 0) n *= 3.0; // the odd heavier drop
                    lp += alpha * (n - lp);
                    buf[i] = (float) (lp * env * 0.16 * gain);
                }
                playBuffer(rate, buf);
            } catch (Exception ignored) {}
        });
    }
    public static void playStep(byte blockId) { triggerMaterial(blockId, 0.10, 0.85, false); }
    /** A tamed wolf's whine when it is badly hurt (v0.1.5). */
    public static void playWolfWhine(double distance) { MarshintineSubtitles.add("Wolf whines", 0);   // v0.1.12 subtitles
        double near = Math.max(0.0, 1.0 - distance / 20.0);
        if (near <= 0.02 || GameOptions.mobVolume <= 0f) return;
        synth(980.0, 720.0, 420, 0.16 * near * GameOptions.mobVolume, 0.05, true, true);
    }
    /** Wading or swimming footsteps (v0.1.5): a splash on the Blocks slider. */
    public static void playThunder(double distance) { MarshintineSubtitles.add(distance < 40 ? "Thunder cracks" : "Thunder rumbles", 0);   // v0.1.19 thunderstorms
        if (GameOptions.weatherVolume <= 0f || masterVolume <= 0f) return;
        synth(distance < 40 ? 160.0 : 70.0, 34.0, distance < 40 ? 700 : 1300, Math.max(0.06, 0.55 - distance / 260.0) * GameOptions.weatherVolume, 0.85, false, true);
    }
    public static void playSplash() { MarshintineSubtitles.add("Splash", 0);   // v0.1.12 subtitles
        double vol = 0.12 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        water(false, vol);
    }

    /** v0.1.13 Veil Coffer: a low hollow chime rising (opening) or falling (closing), with a breath of mist. */
    public static void playCoffer(boolean open) { MarshintineSubtitles.add(open ? "Veil Coffer opens" : "Veil Coffer closes", 0);
        double vol = 0.10 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        synth(open ? 220.0 : 330.0, open ? 330.0 : 196.0, 520, vol, 0.18, true, true);
        synth(open ? 660.0 : 990.0, open ? 990.0 : 588.0, 380, vol * 0.45, 0.05, false, true);
    }

    /**
     * v0.1.165 a chest: opening, the latch clicks free and the hinges creak as the lid comes up; closing, the lid
     * lands with a wooden thud and the latch clicks home.
     */
    public static void playChest(boolean open) { MarshintineSubtitles.add(open ? "Chest opens" : "Chest closes", 0);
        double vol = 0.16 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        double j = 0.94 + RNG.nextDouble() * 0.12;
        if (open) {
            synth(1900.0 * j, 1350.0 * j, 18, vol * 0.55, 0.55, false, false);     // the latch
            synth(150.0 * j, 245.0 * j, 430, vol * 0.75, 0.38, true, true);       // the hinges creak
            synth(310.0 * j, 470.0 * j, 300, vol * 0.25, 0.20, true, true);
        } else {
            synth(150.0 * j, 68.0 * j, 170, vol, 0.55, true, true);               // the lid lands
            synth(1650.0 * j, 1200.0 * j, 16, vol * 0.5, 0.6, false, false);      // the latch catches
        }
    }

    /** Crystals chiming in a geode (v0.1.14): a bell tone with a glassy overtone, pitch 0.8..1.5. */
    public static void playChime(double pitch, float strength) { MarshintineSubtitles.add("Crystals chime", 0);
        double vol = 0.07 * strength * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        double f = 880.0 * pitch;
        synth(f, f * 0.998, 1100, vol, 0.0, false, true);
        synth(f * 2.76, f * 2.74, 620, vol * 0.32, 0.0, false, true);
    }

    /**
     * v0.1.210 a blown horn: a warm brassy note at its own pitch with its fifth and octave, swelling in and dying
     * away with a little echo off the hills.
     */
    public static void playHorn(double hz) { MarshintineSubtitles.add("A horn sounds", 0);
        double vol = 0.16 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        synth(hz, hz * 1.01, 1300, vol, 0.03, true, true);
        synth(hz * 1.5, hz * 1.505, 1100, vol * 0.35, 0.0, false, true);
        synth(hz * 2.0, hz * 2.01, 900, vol * 0.25, 0.0, true, true);
    }

    /** A swimming stroke (visual polish): a slow, dark swoosh of moving water with a few rising bubbles. */
    public static void playSwimStroke() { MarshintineSubtitles.add("Swimming", 0);
        double vol = 0.075 * GameOptions.blockVolume;   /* v0.1.205 quieter */
        if (vol <= 0.0005) return;
        water(true, vol);
    }

    /**
     * Water sounds (visual polish), synthesized: heavily low-passed noise under a soft sine-shaped swell (a wash of
     * water, never a gritty crunch), with two or three little bubble chirps on top. Strokes are longer and darker.
     */
    static void water(boolean stroke, double vol) {
        final double v = vol * masterVolume;
        final long seed = RNG.nextLong();
        POOL.submit(() -> {
            try { playBuffer(22050f, waterFloat(stroke, v, seed)); } catch (Exception ignored) {}
        });
    }

    /** The samples of a water sound as 8-bit signed bytes (older tests read these); the game plays {@link #waterFloat}. */
    static byte[] waterSamples(boolean stroke, double v, long seed) { return toBytes(waterFloat(stroke, v, seed)); }

    /** v0.1.28: a water sound as float samples at 22,050 Hz (no 8-bit grain). */
    static float[] waterFloat(boolean stroke, double v, long seed) {
        java.util.Random r = new java.util.Random(seed);
        float rate = 22050f;
        int n = (int) (rate * (stroke ? 0.42 : 0.24));
        double[] raw = new double[n];
        double lp1 = 0, lp2 = 0, a = stroke ? 0.045 : 0.08;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n, ts = i / rate;
            /* v0.1.205 water, not breath: the push comes in fast and drains away (it used to swell up and down like a breath) */
            double env = (1 - Math.exp(-ts / 0.025)) * Math.exp(-ts / (stroke ? 0.15 : 0.07));
            double sweep = a * (1.0 + 0.6 * Math.exp(-ts / 0.05));   /* brightest at the push, then darker as it drains */
            lp1 += sweep * ((r.nextDouble() * 2 - 1) - lp1);
            lp2 += sweep * (lp1 - lp2);
            raw[i] = lp2 * 11.0 * env;
        }
        int bubbles = 2 + r.nextInt(2);
        for (int b = 0; b < bubbles; b++) {
            int start = (int) (n * (0.15 + r.nextDouble() * 0.6)), len = (int) (rate * 0.035);
            double f0 = 380 + r.nextDouble() * 320, ph = 0;
            for (int i = 0; i < len && start + i < n; i++) {
                double t = (double) i / len;
                ph += 2 * Math.PI * f0 * (1.0 + 1.4 * t) / rate;
                raw[start + i] += Math.sin(ph) * Math.sin(Math.PI * t) * 0.22;
            }
        }
        float[] buf = new float[n];
        for (int i = 0; i < n; i++) buf[i] = (float) Math.tanh(raw[i] * v * 1.6);
        return buf;
    }
    public static void playBlock(int blockId, boolean breaking) { if (blockId > 255 && MarshintineFlatBlocks.isFlat(blockId)) blockId = MarshintineFlatBlocks.soundAs(blockId);   /* v0.1.170 sounds like its carrier */ MarshintineSubtitles.add(breaking ? "Block broken" : "Block placed", 0); triggerMaterial((byte) blockId, breaking ? 0.26 : 0.20, breaking ? 1.0 : 1.18, true); }

    /**
     * v0.1.7 machine and firework sounds, all synthesized: piston thud, hopper click, dispenser and dropper clicks,
     * fuse hiss, blasts, firework launch whoosh and crackling bursts, minecart clatter.
     */
    public static void playMachine(String kind, double distance) { MarshintineSubtitles.add(kind == null ? "Machine" : Character.toUpperCase(kind.charAt(0)) + kind.substring(1).replace('_', ' '), 0);   // v0.1.12 subtitles
        double near = Math.max(0.0, 1.0 - distance / (kind.equals("blast") || kind.equals("burst") ? 64.0 : 20.0));
        double v = near * GameOptions.blockVolume;
        if (v <= 0.005) return;
        double j = 0.94 + RNG.nextDouble() * 0.12;
        switch (kind) {
            case "piston_out" -> { synth(95.0 * j, 60.0, 120, v * 0.55, 0.35, true, true); synth(240.0 * j, 160.0, 50, v * 0.3, 0.6, false, true); }
            case "piston_in" -> { synth(80.0 * j, 120.0, 110, v * 0.45, 0.35, true, true); synth(200.0 * j, 260.0, 40, v * 0.25, 0.6, false, true); }
            case "hopper" -> synth(1900.0 * j, 1500.0, 22, v * 0.18, 0.2, false, false);
            case "click" -> synth(1300.0 * j, 1100.0, 30, v * 0.25, 0.1, false, true);
            case "click_fail" -> synth(1000.0 * j, 1050.0, 26, v * 0.2, 0.1, false, true);
            case "dispense" -> { synth(1250.0 * j, 1000.0, 28, v * 0.25, 0.1, false, true); synth(420.0 * j, 300.0, 90, v * 0.2, 0.9, false, true); }
            case "fuse" -> synth(3200.0 * j, 2600.0, 900, v * 0.22, 1.0, false, true);
            case "blast" -> { synth(70.0 * j, 32.0, 1100, v * 1.0, 0.95, false, true); synth(140.0 * j, 50.0, 500, v * 0.6, 0.8, false, true); }
            case "launch" -> synth(600.0 * j, 2400.0, 700, v * 0.3, 0.9, false, true);
            case "burst" -> { synth(110.0 * j, 50.0, 600, v * 0.8, 0.9, false, true); for (int i = 0; i < 4; i++) synth(2600.0 + RNG.nextDouble() * 1600.0, 2000.0, 40, v * 0.15, 1.0, false, true); }
            case "twinkle" -> { for (int i = 0; i < 5; i++) synth(3000.0 + RNG.nextDouble() * 2000.0, 2600.0, 30, v * 0.12, 1.0, false, true); }
            case "cart" -> synth(140.0 * j, 120.0, 140, v * 0.25, 0.85, false, true);
            case "cage" -> synth(300.0 * j, 520.0, 260, v * 0.25, 0.5, true, true);
            default -> synth(400.0 * j, 300.0, 40, v * 0.2, 0.4, false, true);
        }
    }

    private static void triggerMaterial(byte id, double vol, double pitchScale, boolean useReverb) {
        vol *= GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        double jitter = 0.92 + RNG.nextDouble() * 0.16;
        int u = id & 0xFF;
        if (u == 32 || u == 157) synth(210.0 * pitchScale * jitter, 150.0 * jitter, 80, vol * 0.8, 0.95, false, useReverb);            // snow: soft crunch (v0.1.5)
        else if (u == 98 || u == 57 || u == 168) synth(300.0 * pitchScale * jitter, 180.0 * jitter, 75, vol, 0.90, false, useReverb);  // gravel, gravisand, clay: grainy crunch
        else if (u == 156 || u == 26 || u == 194) synth(900.0 * pitchScale * jitter, 700.0 * jitter, 45, vol * 0.7, 0.25, false, useReverb); // ice and glass: a glassy tick
        else if (u == 5 || u == 97 || leafy(u)) rustle(vol * 0.85, pitchScale * jitter);   /* v0.1.204 leaves: a soft rustle, not a crisp hiss */
        else if (id == 1 || id == 2 || id == 5 || id == 9 || id == 23 || id == 30) synth(115.0 * pitchScale * jitter, 68.0 * jitter, 58, vol, 0.65, false, useReverb);
        else if (id == 4 || id == 10 || id == 11 || id == 14 || id == 29 || id == 31) synth(185.0 * pitchScale * jitter, 125.0 * jitter, 55, vol, 0.15, true, useReverb);
        else if (id == 7) synth(1320.0 * jitter, 1760.0 * jitter, 90, vol * 0.9, 0.10, false, useReverb);
        else synth(320.0 * pitchScale * jitter, 130.0 * jitter, 62, vol, 0.55, false, useReverb);
    }

    public static void playHighlandMelody() {
        final float music = GameOptions.musicVolume;
        if (music <= 0f) return;
        POOL.submit(() -> {
            try {
                float rate = 22050f;
                double[] notes = {293.66, 329.63, 392.00, 440.00, 392.00, 329.63, 293.66, 220.00, 293.66, 440.00, 587.33, 493.88, 440.00, 392.00, 329.63, 293.66};
                int noteSamples = (int) (rate * 0.22);
                float[] buf = new float[notes.length * noteSamples];
                for (int n = 0; n < notes.length; n++) {
                    double freq = notes[n], ph = 0.0;
                    for (int i = 0; i < noteSamples; i++) {
                        double t = (double) i / noteSamples;
                        ph += (2.0 * Math.PI * freq) / rate;
                        double env = Math.min(1.0, t * 18.0) * Math.pow(1.0 - t, 1.3);
                        double wave = (Math.sin(ph) * 0.65 + Math.sin(ph * 2.0) * 0.25) * env * 0.24 * masterVolume * music;
                        buf[n * noteSamples + i] = (float) wave;
                    }
                }
                playBuffer(rate, buf);
            } catch (Exception ignored) {}
        });
    }
    public static void playCaveAmbience() { MarshintineSubtitles.add("Cave rumbles", 0);   // v0.1.12 subtitles
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        POOL.submit(() -> {
            try {
                float rate = 22050f; int samples = (int) (rate * 1.6); float[] buf = new float[samples]; double p1 = 0, p2 = 0, p3 = 0;
                for (int i = 0; i != samples; i++) {
                    double t = (double) i / samples;
                    p1 += (2.0 * Math.PI * (73.42 - t * 6.0)) / rate; p2 += (2.0 * Math.PI * (110.50 + Math.sin(t * 5.0) * 1.8)) / rate; p3 += (2.0 * Math.PI * (155.56 - t * 9.0)) / rate;
                    double env = Math.sin(Math.PI * Math.pow(t, 0.65));
                    buf[i] = (float) ((Math.sin(p1) * 0.5 + Math.sin(p2) * 0.35 + Math.sin(p3) * 0.25) * env * 0.18 * gain);
                }
                playBuffer(rate, buf);
            } catch (Exception ignored) {}
        });
    }

    // ---- v0.1.30 cave biomes ----------------------------------------------------------------------------------------------
    /** A drop of water falling into a still pool somewhere in a Flooded Cavern. */
    public static void playCaveDrip() { MarshintineSubtitles.add("Water drips", 0);
        double vol = 0.09 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        double f = 1500 + RNG.nextDouble() * 700;
        synth(f, f * 0.55, 70, vol, 0.0, false, true);
        synth(f * 0.5, f * 0.3, 120, vol * 0.35, 0.05, false, true);
    }

    /** Magma bubbling in the floor of a Magma Tube: two low, thick blurps. */
    public static void playMagmaBubble() { MarshintineSubtitles.add("Magma bubbles", 0);
        double vol = 0.14 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        synth(70 + RNG.nextDouble() * 30, 150, 200, vol, 0.35, true, true);
        synth(95 + RNG.nextDouble() * 30, 190, 160, vol * 0.7, 0.35, true, true);
    }

    /** Stones skittering down an Echoing Chasm, far below. */
    public static void playChasmFall() { MarshintineSubtitles.add("Stones fall far below", 0);
        double vol = 0.07 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        int n = 3 + RNG.nextInt(4);
        for (int i = 0; i < n; i++) synth(260 + RNG.nextDouble() * 200, 150, 50 + RNG.nextInt(40), vol * (1 - i * 0.12), 0.7, false, true);
    }

    // ---- v0.1.37: the Hollow Cathedral's bell ---------------------------------------------------------------------------
    /** Three slow strokes of a great bell (volume 0..1 from its distance; near: the hum and the clapper are heard too). */
    public static void playCathedralBell(double volume, boolean near) {
        MarshintineSubtitles.add(near ? "The cathedral bell tolls" : "A distant bell tolls", 0);
        final double gain = masterVolume * GameOptions.blockVolume * volume * 0.5;
        if (gain <= 0.0005) return;
        POOL.submit(() -> { try { playBuffer(22050f, bellFloat(22050f, gain, near)); } catch (Exception ignored) {} });
    }

    /** A bell: inharmonic partials (hum, prime, tierce, quint, nominal...) each with its own decay; far off, the highs fade. */
    static float[] bellFloat(float rate, double gain, boolean near) {
        double[] ratio = {0.5, 1.0, 1.2, 1.5, 2.0, 2.52, 3.0, 4.07}, amp = {0.55, 0.8, 0.5, 0.35, 0.6, 0.25, 0.2, 0.12}, decay = {5.5, 3.6, 2.8, 2.2, 1.8, 1.2, 0.9, 0.6};
        double f0 = 196, strokeGap = 3.2;
        int n = (int) (rate * (strokeGap * 3 + 5.5));
        float[] out = new float[n];
        for (int k = 0; k < 3; k++) {
            int start = (int) (k * strokeGap * rate);
            for (int p = 0; p < ratio.length; p++) {
                if (!near && ratio[p] > 2.6) continue;   // the air takes the high partials of a far bell
                double f = f0 * ratio[p], w = 2 * Math.PI * f / rate, a = amp[p] * (near || p > 1 ? 1 : 0.7);
                for (int i = start; i < n; i++) {
                    double t = (i - start) / (double) rate;
                    double env = Math.exp(-t / decay[p]) * Math.min(1, t * 400);
                    if (env < 0.0005 && t > 0.1) break;   // (not on the first sample, where the attack starts from silence)
                    out[i] += (float) (Math.sin(w * (i - start) + p) * a * env);
                }
            }
            if (near) for (int i = start; i < Math.min(n, start + (int) (0.02 * rate)); i++) out[i] += (float) ((Math.random() - 0.5) * 0.25 * (1 - (i - start) / (0.02 * rate)));   // the clapper, a short knock under the tone
        }
        if (!near) { double y = 0; for (int i = 0; i < n; i++) { y += 0.18 * (out[i] - y); out[i] = (float) y; } }   // distance dulls the sound
        double peak = 1e-9; for (float v : out) peak = Math.max(peak, Math.abs(v));
        for (int i = 0; i < n; i++) out[i] = (float) (out[i] / peak * gain);
        return out;
    }

    // ---- v0.1.23 The Hollow Awakens: the Hollow's own ambience ----------------------------------------------------------
    /** v0.1.188: a hearth's crackle up close: soft, sparse pops (volume 0..1, from how near the fire is). */
    public static void playFireCrackle(double volume) {
        final double gain = masterVolume * GameOptions.blockVolume * Math.max(0, Math.min(1, volume)) * 0.6;
        if (gain <= 0.004) return;
        MarshintineSubtitles.add("Fire crackles", 0);
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, crackleFloat(22050f, 0.9, 0.28, gain, seed)); } catch (Exception ignored) {} });
    }
    /** v0.1.188: a kettle coming to the boil: a rising, breathy whistle. */
    public static void playKettleWhistle() {
        final double gain = masterVolume * GameOptions.blockVolume * 0.32;
        if (gain <= 0.004) return;
        MarshintineSubtitles.add("Kettle whistles", 0);
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try {
            int n = (int) (22050 * 1.6); float[] b = new float[n]; java.util.Random r = new java.util.Random(seed); double ph = 0;
            for (int i = 0; i < n; i++) { double t = i / 22050.0, env = Math.min(1, t / 0.5) * Math.min(1, (1.6 - t) / 0.25), f = 1500 + 700 * Math.min(1, t / 0.9);
                ph += 2 * Math.PI * (f + 12 * Math.sin(t * 31)) / 22050.0; b[i] = (float) (gain * env * (0.75 * Math.sin(ph) + 0.18 * Math.sin(ph * 2) + 0.22 * (r.nextDouble() - 0.5))); }
            playBuffer(22050f, b); } catch (Exception ignored) {} });
    }
    /** A radiative crackle: sparse, sharp clicks over a thin hiss, now and then in a quick burst (density 0..1). */
    public static void playHollowCrackle(double density) { MarshintineSubtitles.add("The Hollow crackles", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, crackleFloat(22050f, 1.4, density, gain, seed)); } catch (Exception ignored) {} });
    }

    /** The Hollow's hum: a low, slowly beating drone with a faint, wavering whistle and a breath of air. */
    public static void playHollowDrone() { MarshintineSubtitles.add("The Hollow hums", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, droneFloat(22050f, 4.0, gain, seed)); } catch (Exception ignored) {} });
    }

    /** v0.1.52: chimes in a glass garden: a few soft, inharmonic glass bells, as if the dome itself rang. */
    public static void playGlassChimes() { MarshintineSubtitles.add("Glass chimes", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, chimeFloat(22050f, 3.5, gain, seed)); } catch (Exception ignored) {} });
    }

    /** v0.1.52: something vast calls far below in the void: a long, low, gliding moan. */
    public static void playVoidCall() { MarshintineSubtitles.add("Something calls in the void", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, voidCallFloat(22050f, 6.0, gain, seed)); } catch (Exception ignored) {} });
    }

    /** v0.1.52: wind through Ardcraig's empty streets: soft gusts with a hollow whistle through the windows. */
    public static void playCityWind() { MarshintineSubtitles.add("Wind in the empty streets", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, cityWindFloat(22050f, 5.0, gain, seed)); } catch (Exception ignored) {} });
    }

    /** v0.1.137: an Undercity breaker: a heavy clunk and a relay's tick, or a spitting spark as it trips. */
    public static void playBreaker(boolean closed) {
        MarshintineSubtitles.add(closed ? "Breaker closes" : "Breaker sparks and trips", 0);
        double v = GameOptions.blockVolume;
        if (v <= 0.005) return;
        if (closed) { synth(90.0, 55.0, 140, v * 0.6, 0.4, true, true); synth(1500.0, 1300.0, 20, v * 0.2, 0.1, false, true); return; }
        final double gain = masterVolume * GameOptions.blockVolume;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, fizzFloat(22050f, 0.5, gain, seed)); } catch (Exception ignored) {} });
        synth(2400.0, 900.0, 70, v * 0.25, 1.0, false, true);
    }
    /** v0.1.137: a ticket gate: a soft two-note chime and the slide of brass bars. */
    public static void playGate() {
        MarshintineSubtitles.add("Ticket gate opens", 0);
        double v = GameOptions.blockVolume;
        if (v <= 0.005) return;
        synth(988.0, 988.0, 160, v * 0.2, 0.0, false, false); synth(1319.0, 1319.0, 260, v * 0.18, 0.0, false, false);
        synth(220.0, 160.0, 300, v * 0.25, 0.5, true, true);
    }
    /** v0.1.137: the portal arches of a woken station: a deep, beating hum. */
    public static void playPortalHum() {
        MarshintineSubtitles.add("Portal arches hum", 0);
        final double gain = masterVolume * GameOptions.blockVolume * 0.8;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, droneFloat(22050f, 4.0, gain, seed)); } catch (Exception ignored) {} });
    }
    /** v0.1.137: a station wakes: a rising swell under a bright bell. */
    public static void playCityWakes() {
        MarshintineSubtitles.add("Power surges through the station", 0);
        double v = GameOptions.blockVolume;
        if (v <= 0.005) return;
        synth(55.0, 220.0, 2400, v * 0.5, 0.3, true, true);
        synth(440.0, 880.0, 1800, v * 0.15, 0.0, false, false);
        playChime(1.0, 1.0f);
    }

    /** v0.1.60: lava meeting water: a sharp hiss of steam that dies away. */
    public static void playFizz() { MarshintineSubtitles.add("Lava hisses", 0);
        final double gain = masterVolume * GameOptions.blockVolume;
        if (gain <= 0.0) return;
        final long seed = RNG.nextLong();
        POOL.submit(() -> { try { playBuffer(22050f, fizzFloat(22050f, 0.9, gain, seed)); } catch (Exception ignored) {} });
    }

    static float[] fizzFloat(float rate, double seconds, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); float[] buf = new float[n];
        double prev = 0, hp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / rate, w = r.nextDouble() * 2 - 1;
            hp = 0.86 * (hp + w - prev); prev = w;   // high-passed noise: steam, not rumble
            double env = Math.min(1, t * 200) * Math.exp(-t * 4.2) * (0.75 + 0.25 * Math.sin(t * 90 + r.nextDouble() * 0.3));
            buf[i] = (float) Math.max(-1, Math.min(1, hp * env * 0.22 * gain));
        }
        return buf;
    }

    static float[] chimeFloat(float rate, double seconds, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); float[] buf = new float[n];
        int strikes = 3 + r.nextInt(4);
        double[] lydian = {0, 2, 4, 6, 7, 9, 11, 12};
        for (int k = 0; k < strikes; k++) {
            int start = (int) (r.nextDouble() * n * 0.6);
            double f = 880 * Math.pow(2, lydian[r.nextInt(lydian.length)] / 12.0), amp = 0.5 + r.nextDouble() * 0.5;
            double[] ratios = {1, 2.76, 5.40}, weights = {1, 0.35, 0.12};   // a glass bar's partials, not a string's
            for (int i = start; i < n; i++) {
                double t = (i - start) / rate, v = 0;
                for (int p = 0; p < 3; p++) v += Math.sin(2 * Math.PI * f * ratios[p] * t) * weights[p] * Math.exp(-t * (1.6 + p * 1.8));
                buf[i] += (float) (v * amp * Math.min(1, t * 400) * 0.09 * gain);
            }
        }
        for (int i = 0; i < n; i++) buf[i] = Math.max(-1, Math.min(1, buf[i]));
        return buf;
    }

    static float[] voidCallFloat(float rate, double seconds, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); float[] buf = new float[n];
        double f0 = 70 + r.nextDouble() * 25, f1 = f0 * (0.62 + r.nextDouble() * 0.12), p = 0, p2 = 0, air = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n, f = f0 + (f1 - f0) * (0.5 - 0.5 * Math.cos(Math.PI * t));   // a slow fall in pitch
            p += 2 * Math.PI * f / rate; p2 += 2 * Math.PI * f * 2.01 / rate;
            air += 0.02 * ((r.nextDouble() * 2 - 1) - air);
            double env = Math.pow(Math.sin(Math.PI * t), 1.5), trem = 0.8 + 0.2 * Math.sin(2 * Math.PI * 3.2 * t * seconds / 4);
            double v = (Math.sin(p) * 0.6 + Math.sin(p2) * 0.18 + air * 0.4) * env * trem;
            buf[i] = (float) Math.max(-1, Math.min(1, v * 0.22 * gain));
        }
        return buf;
    }

    static float[] cityWindFloat(float rate, double seconds, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); float[] buf = new float[n];
        double lo = 0, band = 0, pw = 0, whistle = 480 + r.nextDouble() * 300, gust = 0.5 + r.nextDouble() * 1.5;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n, noise = r.nextDouble() * 2 - 1;
            lo += 0.05 * (noise - lo); band += 0.25 * (lo - band);                          // soft, low wind
            pw += 2 * Math.PI * (whistle + Math.sin(t * 7.0) * 30) / rate;                  // the whistle through a window
            double gusts = 0.55 + 0.45 * Math.sin(2 * Math.PI * gust * t + 1.3), env = Math.sin(Math.PI * Math.pow(t, 0.9));
            double v = (band * 1.6 * gusts + Math.sin(pw) * 0.05 * Math.max(0, gusts - 0.6)) * env;
            buf[i] = (float) Math.max(-1, Math.min(1, v * 0.3 * gain));
        }
        return buf;
    }

    /** v0.1.24: a Hush Vein wakes, a thin rising two-tone hum with a shiver in it. */
    public static void playHushVein() { MarshintineSubtitles.add("A Hush Vein hums", 0);
        double vol = 0.12 * GameOptions.blockVolume;
        if (vol <= 0.0005) return;
        synth(180.0, 360.0, 1400, vol, 0.08, false, true);
        synth(271.0, 538.0, 1400, vol * 0.6, 0.0, true, true);
    }

    static byte[] crackleBuffer(float rate, double seconds, double density, double gain, long seed) { return toBytes(crackleFloat(rate, seconds, density, gain, seed)); }

    static float[] crackleFloat(float rate, double seconds, double density, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); double[] raw = new double[n];
        double perSecond = 6 + density * 40, hiss = 0;
        int i = 0;
        while (i < n) {
            boolean burst = r.nextDouble() < 0.12;   // a quick run of clicks
            int clicks = burst ? 4 + r.nextInt(9) : 1;
            for (int k = 0; k < clicks && i < n; k++) {
                double amp = 0.55 + r.nextDouble() * 0.45, sign = r.nextBoolean() ? 1 : -1;
                for (int j = 0; j < 60 && i + j < n; j++) raw[i + j] += sign * amp * Math.exp(-j / 6.0) * (j % 2 == 0 ? 1 : -0.6);
                i += burst ? 80 + r.nextInt(500) : 1;
            }
            i += (int) (rate * (-Math.log(1 - r.nextDouble()) / perSecond));
        }
        float[] buf = new float[n];
        for (int j = 0; j < n; j++) {
            hiss += 0.25 * ((r.nextDouble() * 2 - 1) - hiss);
            double env = Math.min(1, j / (rate * 0.05)) * Math.min(1, (n - j) / (rate * 0.2));
            buf[j] = (float) Math.max(-1, Math.min(1, (raw[j] * 0.32 + hiss * 0.03) * env * gain));
        }
        return buf;
    }

    static byte[] droneBuffer(float rate, double seconds, double gain, long seed) { return toBytes(droneFloat(rate, seconds, gain, seed)); }

    static float[] droneFloat(float rate, double seconds, double gain, long seed) {
        java.util.Random r = new java.util.Random(seed);
        int n = (int) (rate * seconds); float[] buf = new float[n];
        double base = 48 + r.nextDouble() * 10, p1 = 0, p2 = 0, p3 = 0, p4 = 0, air = 0;
        double whistle = 620 + r.nextDouble() * 260;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            p1 += 2 * Math.PI * base / rate;
            p2 += 2 * Math.PI * (base * 1.007 + 0.4) / rate;                 // slow beating against the first
            p3 += 2 * Math.PI * (base * 1.498) / rate;                       // a hollow fifth
            p4 += 2 * Math.PI * (whistle + Math.sin(t * 9.0) * 24) / rate;   // the wavering whistle
            air += 0.04 * ((r.nextDouble() * 2 - 1) - air);
            double env = Math.sin(Math.PI * Math.pow(t, 0.8)), wenv = Math.max(0, Math.sin(Math.PI * (t * 1.6 - 0.3)));
            double v = Math.sin(p1) * 0.45 + Math.sin(p2) * 0.4 + Math.sin(p3) * 0.18 + Math.sin(p4) * 0.05 * wenv + air * 0.5;
            buf[i] = (float) Math.max(-1, Math.min(1, v * env * 0.2 * gain));
        }
        return buf;
    }

    /** v0.1.204: block ids (0..255) whose registry key names leaves. */
    static boolean[] LEAFY;
    static boolean leafy(int u) {
        if (LEAFY == null) { boolean[] l = new boolean[256]; for (int i = 1; i < 256; i++) { var d = MarshintineItemRegistry.get(i); l[i] = d != null && d.key != null && d.key.contains("leaves"); } LEAFY = l; }
        return LEAFY[u & 0xFF];
    }
    /** v0.1.204: leaves rustle: filtered noise with a soft rise and a flutter, low and gentle. */
    static void rustle(double vol, double pitch) {
        POOL.submit(() -> {
            try {
                float rate = 22050f;
                int n = (int) (rate * 0.13);
                float[] buf = new float[n];
                double a1 = 0, a2 = 0, cut = Math.min(0.32, 0.16 * pitch), atten = vol * masterVolume * 0.9;
                for (int i = 0; i < n; i++) {
                    double t = (double) i / n;
                    double env = Math.min(1.0, t * 7.0) * Math.pow(1.0 - t, 1.8) * (0.75 + 0.25 * Math.sin(t * 60.0));
                    double x = RNG.nextDouble() * 2.0 - 1.0;
                    a1 += cut * (x - a1); a2 += cut * (a1 - a2);   /* two gentle low-pass stages */
                    buf[i] = (float) Math.max(-1, Math.min(1, a2 * env * atten * 2.2));
                }
                playBuffer(rate, buf);
            } catch (Exception ignored) {}
        });
    }
    private static void synth(double f0, double f1, int ms, double vol, double noiseMix, boolean triangle, boolean useReverb) {
        SoundPhysicsEngine.AcousticEnv envState = currentEnv;
        POOL.submit(() -> {
            try {
                float rate = 22050f;
                int baseSamples = (int) (rate * (ms / 1000.0));
                int delaySamples = useReverb ? (int) (rate * (envState.reverbDelay / 1000.0)) : 0;
                int totalSamples = baseSamples + (useReverb && envState.reverbGain > 0.15f ? delaySamples * 2 : 0);
                double[] raw = synthRaw(f0, f1, baseSamples, totalSamples, vol * masterVolume, noiseMix, triangle, rate, envState.occlusion, RNG);
                if (useReverb && envState.reverbGain > 0.15f && delaySamples > 0) {
                    for (int i = delaySamples; i < totalSamples; i++) raw[i] += raw[i - delaySamples] * envState.reverbGain;
                }
                float[] buf = new float[totalSamples];
                for (int i = 0; i < totalSamples; i++) buf[i] = (float) Math.tanh(raw[i]);   /* v0.1.206 soft limit, never a hard clip */
                playBuffer(rate, buf);
            } catch (Exception ignored) {}
        });
    }

    /**
     * The dry samples of one synthesized sound (before its echo and soft limit). v0.1.214: the triangle voice is
     * band-limited (odd harmonics only up to 45% of the sample rate, so high calls no longer alias into a harsh buzz),
     * and a long voiced call wavers a little (0.6% at 5.2 Hz) like a real throat.
     */
    static double[] synthRaw(double f0, double f1, int baseSamples, int totalSamples, double gain, double noiseMix, boolean triangle, float rate, double occlusion, java.util.Random RNG) {
        double[] raw = new double[totalSamples];
        double phase = 0.0, lp = 0.0, lp2 = 0.0, n1 = 0.0, n2 = 0.0;
        /* v0.1.206 polish: every synthesized sound gets a gentle low-pass (about 3.5 kHz in the open, darker
           when muffled) and its noise is coloured, filtered near the tone, rather than raw white hiss */
        double alpha = Math.max(0.08, 0.62 - occlusion * 0.54);
        double fc = Math.min(4200.0, Math.max(700.0, Math.max(f0, f1) * 3.0)), na = 1.0 - Math.exp(-2.0 * Math.PI * fc / rate);
        double atten = gain * (1.0 - occlusion * 0.55);
        boolean waver = triangle && baseSamples > rate * 0.25;
        for (int i = 0; i != baseSamples; i++) {
            double t = (double) i / baseSamples;
            double f = f0 + (f1 - f0) * t;
            if (waver) f *= 1.0 + 0.006 * Math.sin(2.0 * Math.PI * 5.2 * i / rate);
            phase += (2.0 * Math.PI * f) / rate;
            double env = Math.min(1.0, t * 14.0) * Math.pow(1.0 - t, 1.4);
            double tone = triangle ? softTriangle(phase, f, rate) : Math.sin(phase);
            n1 += na * ((RNG.nextDouble() * 2.0 - 1.0) - n1); n2 += na * (n1 - n2);
            double sample = (tone * (1.0 - noiseMix) + n2 * 2.2 * noiseMix) * env * atten;
            lp += alpha * (sample - lp); lp2 += alpha * (lp - lp2);
            raw[i] = lp2;
        }
        return raw;
    }
    /** v0.1.214 a band-limited triangle: its odd harmonics (1, 1/9, 1/25 ...) only while they stay well under the Nyquist limit. */
    static double softTriangle(double phase, double f, float rate) {
        double s = 0; int sign = 1;
        for (int k = 1; k <= 11; k += 2) {
            if (k * f > rate * 0.45) break;
            s += sign * Math.sin(k * phase) / (k * k); sign = -sign;
        }
        return s * 0.8105694691;
    }
    /** v0.1.214 the naive triangle the synthesizer used before (kept for the comparison in the audio tests). */
    static double naiveTriangle(double phase) { return 2.0 * Math.abs(2.0 * ((phase / (2.0 * Math.PI)) % 1.0) - 1.0) - 1.0; }

    /**
     * v0.1.28: hands a finished sound to the shared mixer. It used to open an 8-bit line per sound and wait for it to
     * drain, so sounds queued behind each other and every open and close clicked (worst on macOS).
     */
    static void playBuffer(float rate, float[] buf) {
        MarshintineAudioMixer.playSfx(declick(buf, rate), rate, 1f);
    }

    /** Short fades at both ends (2 ms in, 4 ms out) so no sound starts or stops on a step. */
    static float[] declick(float[] buf, float rate) {
        int in = Math.min(buf.length / 4, (int) (rate * 0.002)), out = Math.min(buf.length / 4, (int) (rate * 0.004));
        for (int i = 0; i < in; i++) buf[i] *= (float) i / in;
        for (int i = 0; i < out; i++) buf[buf.length - 1 - i] *= (float) i / out;
        return buf;
    }

    /** Float samples to 8-bit signed bytes (kept for the older tests that read 8-bit buffers). */
    static byte[] toBytes(float[] f) {
        byte[] b = new byte[f.length];
        for (int i = 0; i < f.length; i++) b[i] = (byte) Math.max(-127, Math.min(127, Math.round(f[i] * 127.0)));
        return b;
    }
}