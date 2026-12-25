package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Marshintine soundtrack (Alpha v0.1.16): eight original piano pieces and six new music discs, written and played
 * by the game itself. Nothing is recorded or sampled and no existing tune is used. Each piece is a hand-written plan
 * (key, mode, tempo, metre, a chord progression for each section and a short motif) that this class turns into notes,
 * and three small instruments built from sine partials play them:
 * <ul>
 *   <li>a warm <b>felt piano</b>: inharmonic partials with two-stage decay, slightly detuned unison strings, a soft
 *       felted attack, a quiet hammer thump and a gentle damper;</li>
 *   <li>a <b>celesta</b>: a struck bar with a glassy fourth-harmonic shimmer;</li>
 *   <li>a <b>pad</b>: a slow, soft chord bed of detuned voices.</li>
 * </ul>
 * The style is slow and spacious: broken chords under a sparse melody, plenty of rests, sustain carried across each
 * chord, a hall reverb. Rendering is pure and deterministic (same plan, same samples) so tests can check every track.
 */
public final class MarshintineSoundtrack {
    private MarshintineSoundtrack() {}

    public static final int RATE = 22050;

    // ---- scales (semitones from the root) ----
    static final int[] IONIAN = {0, 2, 4, 5, 7, 9, 11}, DORIAN = {0, 2, 3, 5, 7, 9, 10}, MIXOLYDIAN = {0, 2, 4, 5, 7, 9, 10},
            AEOLIAN = {0, 2, 3, 5, 7, 8, 10}, LYDIAN = {0, 2, 4, 6, 7, 9, 11}, PHRYGIAN = {0, 1, 3, 5, 7, 8, 10};

    public enum Inst { PIANO, CELESTA, PAD, SUB, PLUCK, DRONE }   /* v0.1.114: the Sky's deep sub bass and soft synth pluck; v0.1.126: the slow drone of the low places */

    /**
     * A piece's plan. Chords are scale degrees (0 = the tonic chord) per two bars (one bar in 3/4); each section lists
     * its chords. The motif is a list of {beat, length, scale degree} for one two-bar phrase.
     */
    public record Plan(String id, String title, int[] mode, int root, int bpm, int beatsPerBar, int[][] sections,
                       double[][] motif, String lh, boolean celesta, boolean pad, float density, long seed, String[] tags) { }

    // ---- the eight ambient pieces ----
    public static final Plan[] TRACKS = {
        new Plan("dawn_over_the_loch", "Dawn Over the Loch", IONIAN, 62, 66, 4,
                new int[][]{{0, 3, 5, 3}, {0, 3, 5, 4}, {5, 3, 0, 4}, {0, 3, 5, 0}},
                new double[][]{{0, 1, 2}, {1, 1, 4}, {2, 2, 5}, {5, 1, 4}, {6, 2, 2}},
                "rolling", false, true, 0.7f, 0xDA7A11L, new String[]{"dawn", "water", "calm"}),
        new Plan("heather_and_stone", "Heather & Stone", DORIAN, 57, 72, 4,
                new int[][]{{0, 3, 0, 6}, {0, 3, 2, 6}, {3, 4, 0, 6}, {0, 3, 0, 0}},
                new double[][]{{0, 1.5, 4}, {1.5, 0.5, 3}, {2, 2, 2}, {4, 1, 1}, {5, 3, 0}},
                "pulse", false, false, 0.8f, 0x4EA7E5L, new String[]{"moor", "day", "calm"}),
        new Plan("highland_drift", "Highland Drift", MIXOLYDIAN, 55, 60, 4,
                new int[][]{{0, 6, 3, 0}, {0, 6, 3, 4}, {5, 3, 6, 0}, {0, 6, 3, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 6}, {3, 1, 7}, {4, 3, 4}},
                "arpeggio", false, true, 0.6f, 0xD21F7L, new String[]{"forest", "day", "rain", "calm"}),
        new Plan("above_the_cloud_deck", "Above the Cloud Deck", LYDIAN, 64, 58, 4,
                new int[][]{{0, 1, 0, 4}, {0, 1, 5, 4}, {3, 1, 0, 1}, {0, 0, 0, 0}},
                new double[][]{{0, 1, 7}, {1, 1, 9}, {2, 2, 10}, {4, 1, 11}, {5, 3, 9}},
                "high", true, true, 0.45f, 0xC10D5L, new String[]{"high", "day", "snow"}),
        new Plan("starlight_and_aurora", "Starlight & Aurora", AEOLIAN, 54, 52, 4,
                new int[][]{{0, 5, 3, 6}, {0, 5, 3, 4}, {5, 6, 0, 0}, {0, 5, 3, 0}},
                new double[][]{{0, 2, 7}, {3, 1, 6}, {4, 4, 4}},
                "sparse", true, true, 0.4f, 0x57A2L, new String[]{"night", "snow", "calm"}),
        new Plan("lanterns_in_the_deep", "Lanterns in the Deep", AEOLIAN, 45, 48, 4,
                new int[][]{{0, 0, 5, 0}, {0, 3, 5, 4}, {5, 0, 3, 4}, {0, 0, 0, 0}},
                new double[][]{{0, 3, 4}, {4, 1, 3}, {5, 3, 2}},
                "low", false, true, 0.35f, 0x1A7E2L, new String[]{"cave"}),
        new Plan("forges_of_the_ancients", "Forges of the Ancients", DORIAN, 50, 56, 4,
                new int[][]{{0, 6, 0, 3}, {0, 6, 5, 4}, {3, 3, 6, 6}, {0, 6, 0, 0}},
                new double[][]{{0, 1, 0}, {1, 1, 2}, {2, 1, 4}, {3, 1, 3}, {4, 4, 2}},
                "octaves", false, true, 0.55f, 0xF0263L, new String[]{"deep", "dwarven"}),
        new Plan("silver_veil", "Silver Veil", PHRYGIAN, 59, 50, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 6}, {1, 0, 6, 0}, {0, 0, 0, 0}},
                new double[][]{{0, 2, 7}, {2, 2, 8}, {4, 2, 6}, {6, 2, 7}},
                "sparse", true, true, 0.4f, 0x5117E2L, new String[]{"veil"}),
    };

    // ---- the six new music discs (items 365..370) ----
    public static final Plan[] DISCS = {
        new Plan("dwarven_echoes", "Dwarven Echoes", AEOLIAN, 47, 64, 4,
                new int[][]{{0, 5, 6, 4}, {0, 5, 3, 4}, {5, 6, 0, 4}, {0, 5, 6, 0}},
                new double[][]{{0, 1, 0}, {1, 1, 4}, {2, 1, 7}, {3, 1, 4}, {4, 2, 6}, {6, 2, 5}},
                "octaves", false, false, 0.65f, 0xD3A2FL, new String[]{}),
        new Plan("peat_and_rain", "Peat & Rain", DORIAN, 60, 76, 4,
                new int[][]{{0, 3, 0, 3}, {6, 3, 0, 4}, {3, 6, 0, 4}, {0, 3, 0, 0}},
                new double[][]{{0, 0.5, 4}, {0.5, 0.5, 3}, {1, 1, 2}, {2, 2, 4}, {4, 1, 5}, {5, 3, 4}},
                "pulse", true, false, 0.85f, 0x9EA7L, new String[]{}),
        new Plan("currach_waltz", "Currach Waltz", MIXOLYDIAN, 62, 92, 3,
                new int[][]{{0, 0, 6, 6, 3, 3, 0, 4}, {0, 0, 6, 6, 3, 4, 0, 0}, {3, 3, 0, 0, 6, 6, 4, 4}, {0, 0, 6, 6, 3, 4, 0, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 5}, {2, 1, 6}, {3, 2, 7}, {5, 1, 5}},
                "waltz", false, false, 0.9f, 0xC0A4L, new String[]{}),
        new Plan("glassmakers_lullaby", "Glassmaker's Lullaby", IONIAN, 65, 60, 3,
                new int[][]{{0, 0, 3, 3, 4, 4, 0, 0}, {5, 5, 3, 3, 4, 4, 0, 0}, {3, 3, 0, 0, 5, 5, 4, 4}, {0, 0, 3, 4, 0, 0, 0, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 2}, {3, 2, 3}, {5, 1, 1}},
                "waltz", true, true, 0.6f, 0x6A55L, new String[]{}),
        new Plan("baa_in_the_heather", "Baa in the Heather", IONIAN, 67, 100, 4,
                new int[][]{{0, 4, 5, 3}, {0, 4, 3, 4}, {3, 0, 3, 4}, {0, 4, 3, 0}},
                new double[][]{{0, 0.5, 4}, {0.5, 0.5, 4}, {1, 1, 5}, {2, 0.5, 4}, {2.5, 0.5, 2}, {3, 1, 0}, {4, 2, 2}, {6, 2, 4}},
                "bounce", true, false, 1.0f, 0xBAAL, new String[]{}),
        new Plan("northern_lights", "Northern Lights", LYDIAN, 52, 56, 4,
                new int[][]{{0, 1, 0, 4}, {5, 1, 0, 4}, {3, 1, 5, 4}, {0, 1, 0, 0}},
                new double[][]{{0, 3, 9}, {3, 1, 8}, {4, 4, 7}},
                "high", true, true, 0.45f, 0xA040AL, new String[]{}),
    };

    // ---- v0.1.23 "The Hollow Awakens": the Hollow's own six pieces (slow, low, unsettled; only ever heard there) ----
    public static final Plan[] HOLLOW = {
        new Plan("mould_and_mist", "Mould & Mist", PHRYGIAN, 50, 46, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 1}, {6, 5, 1, 0}, {0, 1, 0, 0}},
                new double[][]{{0, 3, 7}, {3, 1, 8}, {4, 2, 7}, {6, 2, 4}},
                "sparse", false, true, 0.35f, 0x401DL, new String[]{"hollow", "mouldfen"}),
        new Plan("the_sporewood", "The Sporewood", AEOLIAN, 52, 54, 4,
                new int[][]{{0, 5, 1, 0}, {0, 5, 6, 4}, {5, 1, 0, 4}, {0, 5, 1, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 5}, {2, 2, 4}, {4, 1, 2}, {5, 3, 1}},
                "arpeggio", true, true, 0.45f, 0x5B02EL, new String[]{"hollow", "sporewood"}),
        new Plan("gloomcap_lanterns", "Gloomcap Lanterns", DORIAN, 55, 50, 4,
                new int[][]{{0, 6, 0, 1}, {0, 6, 3, 1}, {6, 3, 0, 1}, {0, 0, 0, 0}},
                new double[][]{{0, 2, 9}, {2, 1, 8}, {3, 1, 7}, {4, 4, 5}},
                "sparse", true, true, 0.35f, 0x61003L, new String[]{"hollow", "gloomcap"}),
        new Plan("bones_of_the_barrens", "Bones of the Barrens", PHRYGIAN, 45, 44, 4,
                new int[][]{{0, 0, 1, 0}, {0, 6, 1, 0}, {1, 1, 0, 6}, {0, 0, 0, 0}},
                new double[][]{{0, 4, 4}, {4, 2, 5}, {6, 2, 4}},
                "low", false, true, 0.3f, 0xB0E5L, new String[]{"hollow", "barrens"}),
        new Plan("basalt_spires", "Basalt Spires", AEOLIAN, 47, 58, 4,
                new int[][]{{0, 6, 5, 6}, {0, 6, 5, 4}, {5, 6, 0, 1}, {0, 6, 0, 0}},
                new double[][]{{0, 1, 0}, {1, 1, 1}, {2, 2, 0}, {4, 1, 6}, {5, 3, 4}},
                "octaves", false, true, 0.5f, 0xBA5A1L, new String[]{"hollow", "spires"}),
        new Plan("the_warden_waits", "The Warden Waits", PHRYGIAN, 43, 40, 4,
                new int[][]{{0, 1, 0, 1}, {0, 1, 6, 1}, {1, 0, 1, 0}, {0, 0, 0, 0}},
                new double[][]{{0, 6, 7}, {6, 2, 8}},
                "low", true, true, 0.25f, 0x3A2DL, new String[]{"hollow", "warden"}),
        // v0.1.37: heard only on the Hollow Cathedral's grounds: a slow chorale of open fifths and suspended chords
        new Plan("vespers_in_the_void", "Vespers in the Void", DORIAN, 48, 38, 4,
                new int[][]{{0, 4, 3, 0}, {5, 3, 4, 0}, {0, 6, 3, 4}, {3, 4, 0, 0}},
                new double[][]{{0, 4, 4}, {4, 2, 5}, {6, 2, 7}, {8, 4, 7}, {12, 2, 5}, {14, 2, 4}},
                "sparse", true, true, 0.3f, 0xCA7ED1L, new String[]{"hollow", "cathedral"}),
        // v0.1.52: heard only inside Ardcraig's wall: a slow, broken minor waltz for a court that is no longer there
        new Plan("ardcraig_without_lamps", "Ardcraig Without Lamps", AEOLIAN, 46, 54, 3,
                new int[][]{{0, 0, 5, 5, 3, 3, 4, 4}, {0, 0, 5, 5, 1, 1, 4, 4}, {5, 5, 3, 3, 0, 0, 4, 4}, {0, 0, 5, 5, 4, 4, 0, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 3}, {3, 2, 2}, {5, 1, 4}},
                "waltz", true, true, 0.4f, 0xA2DC2A16L, new String[]{"hollow", "capital"}),
        // v0.1.52: the Drowned Regent's court: heavy octaves, a pulse that will not stop
        new Plan("the_regents_court", "The Regent's Court", PHRYGIAN, 41, 72, 4,
                new int[][]{{0, 1, 0, 1}, {0, 1, 6, 5}, {1, 1, 0, 6}, {0, 1, 0, 0}},
                new double[][]{{0, 1, 0}, {1, 1, 1}, {2, 1, 0}, {3, 1, 7}, {4, 2, 5}, {6, 2, 4}},
                "octaves", false, true, 0.75f, 0x2E6E27L, new String[]{"hollow", "regent"}),
        // v0.1.127 "Soundscapes II: The Hollow Breathes": four more, on the drone and the sub instead of the piano
        new Plan("spore_drift", "Spore Drift", DORIAN, 47, 48, 4,
                new int[][]{{0, 6, 3, 0}, {0, 6, 1, 4}, {3, 1, 0, 6}, {0, 6, 0, 0}},
                new double[][]{{0, 2, 7}, {2, 1, 9}, {3, 3, 8}, {6, 2, 6}},
                "drone", true, false, 0.35f, 0x5D0F7L, new String[]{"hollow", "sporewood", "mouldfen"}),
        new Plan("the_barrens_breathe", "The Barrens Breathe", PHRYGIAN, 40, 42, 4,
                new int[][]{{0, 1, 0, 0}, {0, 1, 6, 1}, {1, 1, 0, 6}, {0, 1, 0, 0}},
                new double[][]{{0, 5, 4}, {5, 3, 5}},
                "heartbeat", false, false, 0.2f, 0xBA22E5L, new String[]{"hollow", "barrens", "spires"}),
        new Plan("gloam", "Gloam", AEOLIAN, 44, 46, 4,
                new int[][]{{0, 5, 1, 0}, {0, 5, 6, 4}, {5, 1, 0, 4}, {0, 5, 0, 0}},
                new double[][]{{0, 3, 9}, {3, 1, 8}, {4, 4, 7}},
                "drone", true, true, 0.3f, 0x610A3L, new String[]{"hollow", "gloomcap"}),
        new Plan("between_void_and_light", "Between Void and Light", LYDIAN, 42, 38, 4,
                new int[][]{{0, 1, 0, 4}, {5, 1, 0, 4}, {3, 1, 5, 4}, {0, 1, 0, 0}},
                new double[][]{{0, 6, 11}, {6, 2, 9}},
                "heartbeat", true, true, 0.2f, 0xE5C07EL, new String[]{"hollow"}),
    };

    // ---- v0.1.52: three music discs found only in the Hollow (items 448..450) ----
    public static final Plan[] HOLLOW_DISCS = {
        new Plan("the_drowned_capital", "The Drowned Capital", AEOLIAN, 50, 60, 3,
                new int[][]{{0, 0, 5, 5, 6, 6, 4, 4}, {0, 0, 5, 5, 3, 3, 4, 4}, {5, 5, 6, 6, 0, 0, 4, 4}, {0, 0, 5, 5, 4, 4, 0, 0}},
                new double[][]{{0, 1, 7}, {1, 1, 6}, {2, 1, 4}, {3, 2, 5}, {5, 1, 4}},
                "waltz", true, true, 0.55f, 0xD2C0A1L, new String[]{}),
        new Plan("glass_gardens", "Glass Gardens", LYDIAN, 60, 64, 4,
                new int[][]{{0, 1, 0, 4}, {0, 1, 5, 4}, {3, 1, 0, 1}, {0, 1, 4, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 6}, {2, 2, 7}, {4, 1, 9}, {5, 1, 7}, {6, 2, 6}},
                "arpeggio", true, true, 0.6f, 0x61A55L, new String[]{}),
        new Plan("voidsilver", "Voidsilver", PHRYGIAN, 45, 80, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 6}, {1, 0, 6, 0}, {0, 1, 0, 0}},
                new double[][]{{0, 0.5, 0}, {0.5, 0.5, 1}, {1, 1, 0}, {2, 1, 4}, {3, 1, 3}, {4, 2, 1}, {6, 2, 0}},
                "pulse", false, true, 0.8f, 0x5117E5L, new String[]{}),
    };

    // ---- v0.1.114 "Skysong": the Sky's own six pieces (heard only in the Sky): warm sub bass, slow pads, a soft pluck ----
    public static final Plan[] SKY = {
        new Plan("isles_asleep", "Isles Asleep", LYDIAN, 57, 54, 4,
                new int[][]{{0, 1, 0, 5}, {0, 1, 3, 4}, {5, 3, 1, 0}, {0, 1, 0, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 6}, {3, 1, 7}, {4, 4, 4}},
                "lullaby", true, true, 0.45f, 0x51EE9L, new String[]{"sky", "day", "calm"}),
        new Plan("windward", "Windward", MIXOLYDIAN, 60, 96, 4,
                new int[][]{{0, 6, 3, 0}, {0, 6, 3, 4}, {3, 6, 0, 4}, {0, 6, 3, 0}},
                new double[][]{{0, 0.5, 4}, {0.5, 0.5, 5}, {1, 1, 7}, {2, 0.5, 5}, {2.5, 0.5, 4}, {3, 1, 2}, {4, 1.5, 4}, {6, 1, 2}, {7, 1, 0}},
                "skip", false, false, 0.9f, 0x3171DL, new String[]{"sky", "day"}),
        new Plan("the_cloudbank", "The Cloudbank", IONIAN, 62, 50, 4,
                new int[][]{{0, 3, 0, 4}, {5, 3, 0, 4}, {3, 4, 5, 0}, {0, 3, 4, 0}},
                new double[][]{{0, 3, 4}, {3, 1, 3}, {4, 2, 2}, {6, 2, 4}},
                "lullaby", false, true, 0.4f, 0xC10DBL, new String[]{"sky", "day", "calm"}),
        new Plan("zephyrite_glow", "Zephyrite Glow", DORIAN, 59, 70, 4,
                new int[][]{{0, 3, 6, 0}, {0, 3, 4, 0}, {3, 6, 2, 6}, {0, 3, 6, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 6}, {2, 2, 7}, {5, 1, 6}, {6, 2, 4}},
                "glide", true, true, 0.6f, 0x2E9F1L, new String[]{"sky", "day"}),
        new Plan("under_the_glowvines", "Under the Glowvines", AEOLIAN, 55, 52, 4,
                new int[][]{{0, 5, 3, 6}, {0, 5, 6, 4}, {5, 3, 0, 6}, {0, 5, 6, 0}},
                new double[][]{{0, 2, 7}, {2, 2, 6}, {4, 4, 4}},
                "lullaby", true, true, 0.35f, 0x610E5L, new String[]{"sky", "night", "calm"}),
        new Plan("eons_last_light", "Eon's Last Light", LYDIAN, 52, 46, 4,
                new int[][]{{0, 4, 1, 0}, {5, 1, 4, 0}, {3, 1, 5, 4}, {0, 1, 0, 0}},
                new double[][]{{0, 4, 9}, {4, 2, 8}, {6, 2, 7}},
                "sparse", true, true, 0.3f, 0xE0A11L, new String[]{"sky", "night"}),
    };

    // ---- v0.1.114: the Sky's four music discs (items 596..599) ----
    public static final Plan[] SKY_DISCS = {
        new Plan("featherfall", "Featherfall", IONIAN, 64, 104, 4,
                new int[][]{{0, 4, 5, 3}, {0, 4, 3, 4}, {5, 3, 0, 4}, {0, 4, 3, 0}},
                new double[][]{{0, 0.5, 4}, {0.5, 0.5, 4}, {1, 0.5, 5}, {1.5, 0.5, 7}, {2, 1, 5}, {3, 1, 4}, {4, 0.5, 2}, {4.5, 0.5, 4}, {5, 1, 5}, {6, 2, 4}},
                "skip", true, false, 1.0f, 0xFEA7L, new String[]{}),
        new Plan("lullaby_for_the_eloyion", "Lullaby for the Eloyion", AEOLIAN, 50, 48, 4,
                new int[][]{{0, 5, 3, 4}, {0, 5, 6, 4}, {3, 6, 0, 4}, {0, 5, 3, 0}},
                new double[][]{{0, 3, 4}, {3, 1, 3}, {4, 2, 2}, {6, 2, 0}},
                "lullaby", true, true, 0.45f, 0xE101L, new String[]{}),
        new Plan("knights_of_yemora", "The Knights of Yemora", DORIAN, 50, 84, 3,
                new int[][]{{0, 0, 6, 6, 3, 3, 4, 4}, {0, 0, 6, 6, 5, 5, 4, 4}, {3, 3, 6, 6, 0, 0, 4, 4}, {0, 0, 6, 6, 4, 4, 0, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 5}, {2, 1, 7}, {3, 2, 6}, {5, 1, 4}},
                "waltz", false, true, 0.75f, 0x7E40AL, new String[]{}),
        new Plan("through_the_sky_gate", "Through the Sky Gate", LYDIAN, 62, 88, 4,
                new int[][]{{0, 1, 0, 4}, {5, 1, 0, 4}, {3, 1, 5, 1}, {0, 1, 4, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 6}, {2, 1, 7}, {3, 1, 9}, {4, 2, 7}, {6, 2, 6}},
                "glide", true, true, 0.7f, 0x5C9A7EL, new String[]{}),
    };

    // ---- v0.1.126 "Soundscapes I: Under the Hill": four pieces for the caves and the deep, built on a slow drone and a sub heartbeat ----
    public static final Plan[] DEPTHS = {
        new Plan("drip_stone", "Drip Stone", AEOLIAN, 45, 50, 4,
                new int[][]{{0, 5, 0, 3}, {0, 5, 6, 4}, {5, 3, 0, 4}, {0, 5, 0, 0}},
                new double[][]{{0, 2, 4}, {3, 1, 3}, {5, 3, 2}},
                "drone", true, false, 0.3f, 0xD21F5L, new String[]{"cave"}),
        new Plan("the_long_dark", "The Long Dark", PHRYGIAN, 43, 44, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 1}, {1, 0, 6, 0}, {0, 1, 0, 0}},
                new double[][]{{0, 4, 4}, {5, 3, 5}},
                "heartbeat", false, false, 0.25f, 0x10DA2CL, new String[]{"cave"}),
        new Plan("roots_of_the_mountain", "Roots of the Mountain", DORIAN, 40, 46, 4,
                new int[][]{{0, 6, 3, 0}, {0, 6, 5, 4}, {3, 6, 0, 4}, {0, 6, 0, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 3}, {2, 3, 2}, {6, 2, 0}},
                "drone", false, false, 0.3f, 0x2007EL, new String[]{"deep", "dwarven"}),
        new Plan("where_the_light_ends", "Where the Light Ends", AEOLIAN, 38, 40, 4,
                new int[][]{{0, 0, 5, 0}, {0, 3, 5, 4}, {5, 0, 3, 4}, {0, 0, 0, 0}},
                new double[][]{{0, 6, 7}, {6, 2, 6}},
                "heartbeat", true, false, 0.2f, 0x11E7DL, new String[]{"deep"}),
    };

    // ---- v0.1.128 "Soundscapes III: Mist and Silver": three more for the Misty Veil, slow tides of pluck over the drone ----
    public static final Plan[] VEIL = {
        new Plan("the_grey_tide", "The Grey Tide", PHRYGIAN, 52, 46, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 6}, {1, 6, 0, 1}, {0, 1, 0, 0}},
                new double[][]{{0, 3, 7}, {3, 1, 8}, {4, 4, 6}},
                "tide", true, true, 0.3f, 0x67E1DEL, new String[]{"veil"}),
        new Plan("skeer_glass", "Skeer Glass", LYDIAN, 55, 52, 4,
                new int[][]{{0, 1, 0, 4}, {0, 1, 5, 4}, {3, 1, 0, 1}, {0, 1, 4, 0}},
                new double[][]{{0, 2, 9}, {2, 1, 11}, {3, 3, 10}, {6, 2, 7}},
                "tide", true, false, 0.35f, 0x5CEE6L, new String[]{"veil"}),
        new Plan("what_the_mist_keeps", "What the Mist Keeps", AEOLIAN, 47, 40, 4,
                new int[][]{{0, 5, 3, 6}, {0, 5, 6, 4}, {5, 3, 0, 6}, {0, 5, 6, 0}},
                new double[][]{{0, 5, 4}, {5, 3, 2}},
                "heartbeat", true, true, 0.2f, 0x3157EL, new String[]{"veil"}),
    };

    // ---- v0.1.129 "Soundscapes IV: Highland Nights": three for the Highlands after dark (tagged "nightfall": never by day) ----
    public static final Plan[] NIGHTS = {
        new Plan("peat_smoke_and_stars", "Peat Smoke & Stars", DORIAN, 50, 50, 4,
                new int[][]{{0, 3, 6, 0}, {0, 3, 4, 0}, {3, 6, 0, 4}, {0, 3, 6, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 5}, {3, 1, 4}, {4, 4, 2}},
                "lullaby", true, true, 0.4f, 0x9EA75L, new String[]{"night", "moor", "calm", "nightfall"}),
        new Plan("the_loch_at_midnight", "The Loch at Midnight", AEOLIAN, 48, 48, 4,
                new int[][]{{0, 5, 3, 6}, {0, 5, 6, 4}, {5, 3, 0, 6}, {0, 5, 3, 0}},
                new double[][]{{0, 3, 7}, {3, 1, 6}, {4, 4, 4}},
                "tide", true, true, 0.35f, 0x10C4L, new String[]{"night", "water", "calm", "nightfall"}),
        new Plan("owl_light", "Owl Light", MIXOLYDIAN, 52, 54, 4,
                new int[][]{{0, 6, 3, 0}, {0, 6, 3, 4}, {3, 6, 0, 4}, {0, 6, 0, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 6}, {2, 2, 7}, {5, 1, 6}, {6, 2, 4}},
                "drone", true, false, 0.4f, 0x0471L, new String[]{"night", "forest", "snow", "nightfall"}),
    };

    // ---- v0.1.126: two music discs from under the hill (items 629..630) ----
    public static final Plan[] DEEP_DISCS = {
        new Plan("under_the_hill", "Under the Hill", DORIAN, 45, 58, 4,
                new int[][]{{0, 6, 3, 4}, {0, 6, 5, 4}, {3, 6, 0, 4}, {0, 6, 3, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 5}, {2, 2, 4}, {4, 1, 2}, {5, 1, 3}, {6, 2, 0}},
                "drone", true, false, 0.55f, 0x0D1E1L, new String[]{}),
        new Plan("stone_lullaby", "Stone Lullaby", AEOLIAN, 48, 52, 3,
                new int[][]{{0, 0, 5, 5, 3, 3, 4, 4}, {0, 0, 5, 5, 6, 6, 4, 4}, {5, 5, 3, 3, 0, 0, 4, 4}, {0, 0, 5, 5, 4, 4, 0, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 2}, {3, 2, 3}, {5, 1, 0}},
                "heartbeat", true, false, 0.5f, 0x570E1AL, new String[]{}),
        // v0.1.127: two Hollow discs (items 631..632)
        new Plan("escoterra", "Escoterra", PHRYGIAN, 42, 44, 4,
                new int[][]{{0, 1, 0, 6}, {0, 1, 5, 1}, {6, 5, 1, 0}, {0, 1, 0, 0}},
                new double[][]{{0, 3, 7}, {3, 1, 8}, {4, 2, 7}, {6, 2, 4}},
                "heartbeat", true, true, 0.3f, 0xE5C0L, new String[]{}),
        new Plan("five_lanterns", "Five Lanterns", DORIAN, 50, 54, 4,
                new int[][]{{0, 3, 6, 0}, {0, 3, 4, 0}, {3, 6, 2, 6}, {0, 3, 4, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 5}, {2, 2, 7}, {5, 1, 5}, {6, 2, 4}},
                "drone", true, false, 0.5f, 0x5A7EL, new String[]{}),
        // v0.1.128: the Misty Veil's disc (item 633)
        new Plan("silver_and_salt", "Silver & Salt", DORIAN, 54, 60, 4,
                new int[][]{{0, 3, 6, 4}, {0, 3, 2, 4}, {3, 6, 0, 4}, {0, 3, 4, 0}},
                new double[][]{{0, 1, 4}, {1, 1, 6}, {2, 2, 7}, {4, 1, 6}, {5, 1, 4}, {6, 2, 2}},
                "tide", true, true, 0.55f, 0x5A175AL, new String[]{}),
        // v0.1.129: the Highland night's disc (item 634)
        new Plan("highland_nocturne", "Highland Nocturne", AEOLIAN, 52, 56, 3,
                new int[][]{{0, 0, 5, 5, 3, 3, 4, 4}, {0, 0, 5, 5, 6, 6, 4, 4}, {5, 5, 3, 3, 0, 0, 4, 4}, {0, 0, 3, 3, 4, 4, 0, 0}},
                new double[][]{{0, 2, 7}, {2, 1, 6}, {3, 2, 4}, {5, 1, 2}},
                "lullaby", true, true, 0.5f, 0x0C70L, new String[]{}),
        // v0.1.131: The Five Knights (item 635): one passage for each of the five who sealed Lord Vesprinc away,
        // Ava, Skarini, Zariel, Scortin and Smerkin, each on its own chord, the theme carried from one to the next
        new Plan("the_five_knights", "The Five Knights", AEOLIAN, 45, 44, 4,
                new int[][]{{0, 0, 5, 5, 3, 3, 4, 4}, {2, 2, 5, 5, 6, 6, 4, 4}, {5, 5, 3, 3, 1, 1, 4, 4}, {3, 3, 0, 0, 5, 5, 4, 4}, {0, 0, 3, 3, 4, 4, 0, 0}},
                new double[][]{{0, 2, 4}, {2, 1, 5}, {3, 1, 7}, {4, 3, 6}, {7, 1, 4}},
                "octaves", true, true, 0.45f, 0x5F1E5L, new String[]{}),
    };

    public static Plan track(String id) {
        for (Plan p : VEIL) if (p.id().equals(id)) return p;   /* v0.1.128 */
        for (Plan p : NIGHTS) if (p.id().equals(id)) return p;   /* v0.1.129 */
        for (Plan p : DEPTHS) if (p.id().equals(id)) return p;   /* v0.1.126 */
        for (Plan p : DEEP_DISCS) if (p.id().equals(id)) return p;
        for (Plan p : SKY) if (p.id().equals(id)) return p;
        for (Plan p : SKY_DISCS) if (p.id().equals(id)) return p;
        for (Plan p : TRACKS) if (p.id().equals(id)) return p;
        for (Plan p : HOLLOW) if (p.id().equals(id)) return p;
        for (Plan p : DISCS) if (p.id().equals(id)) return p;
        for (Plan p : HOLLOW_DISCS) if (p.id().equals(id)) return p;
        return null;
    }

    // ==============================================================================================
    // Composition
    // ==============================================================================================

    /** One note: start and length in beats, MIDI pitch, instrument, loudness 0..1, stereo pan -1..1. */
    public record Note(double beat, double len, int midi, Inst inst, float vel, float pan) { }

    static int pitch(int[] mode, int root, int degree) {
        int n = mode.length, oct = Math.floorDiv(degree, n), d = Math.floorMod(degree, n);
        return root + 12 * oct + mode[d];
    }

    /** Beats in one chord slot: two bars of 4/4, one bar of 3/4. */
    static int slotBeats(Plan p) { return p.beatsPerBar() == 3 ? 3 : 8; }

    /** The whole piece: sections in order, then a held final chord. */
    public static List<Note> compose(Plan p) {
        Random r = new Random(p.seed());
        List<Note> out = new ArrayList<>();
        int slot = slotBeats(p);
        double t = 0;
        for (int s = 0; s < p.sections().length; s++) {
            int[] chords = p.sections()[s];
            boolean bSection = s == 2, last = s == p.sections().length - 1;
            for (int c = 0; c < chords.length; c++) {
                int deg = chords[c];
                accompany(p, out, t, slot, deg, r, last && c == chords.length - 1);
                // melody: the motif over every other chord (on the even ones), varied each time; rests in between
                boolean melody = (c % 2 == 0) && r.nextFloat() < 0.55f + 0.45f * p.density();
                if (melody) phrase(p, out, t, deg, s, r, bSection);
                else if (p.celesta() && r.nextFloat() < 0.5f) sparkle(p, out, t, slot, deg, r);
                t += slot;
            }
        }
        // the end: the tonic chord left to ring
        int[] fin = {pitch(p.mode(), p.root() - 12, 0), pitch(p.mode(), p.root() - 12, 4), pitch(p.mode(), p.root(), 2), pitch(p.mode(), p.root(), 4)};
        for (int k = 0; k < fin.length; k++) out.add(new Note(t + k * 0.25, 7, fin[k], Inst.PIANO, 0.42f - k * 0.04f, -0.2f + k * 0.13f));
        if (p.pad()) out.add(new Note(t, 8, pitch(p.mode(), p.root() - 12, 0), Inst.PAD, 0.32f, 0f));
        return out;
    }

    /** The left hand (and pad) over one chord slot, in the piece's accompaniment pattern. */
    static void accompany(Plan p, List<Note> out, double t, int slot, int deg, Random r, boolean finalChord) {
        int bass = pitch(p.mode(), p.root() - 24, deg), third = pitch(p.mode(), p.root() - 12, deg + 2), fifth = pitch(p.mode(), p.root() - 12, deg + 4),
                ninth = pitch(p.mode(), p.root() - 12, deg + 8), seventh = pitch(p.mode(), p.root() - 12, deg + 6);
        float v = 0.34f;
        switch (p.lh()) {
            case "rolling" -> { int[] seq = {bass, fifth, ninth, third + 12, ninth, fifth, third, fifth}; for (int k = 0; k < 8; k++) out.add(new Note(t + k, slot - k + 0.5, seq[k], Inst.PIANO, v - (k % 2) * 0.06f, -0.4f + k * 0.08f)); }
            case "pulse" -> { for (int k = 0; k < 8; k += 2) { out.add(new Note(t + k, 2.2, k == 0 ? bass : fifth, Inst.PIANO, v, -0.35f)); out.add(new Note(t + k + 1, 1.2, third + 12, Inst.PIANO, v * 0.75f, 0.1f)); } }
            case "arpeggio" -> { int[] seq = {bass, fifth, third + 12, seventh + 12, ninth + 12, seventh + 12, third + 12, fifth}; for (int k = 0; k < 8; k++) out.add(new Note(t + k, slot - k, seq[k], Inst.PIANO, v * 0.85f, -0.5f + k * 0.12f)); }
            case "high" -> { out.add(new Note(t, slot, bass + 12, Inst.PIANO, v * 0.8f, -0.3f)); for (int k = 2; k < 8; k += 3) out.add(new Note(t + k, 2.5, (k == 5 ? ninth : fifth) + 12, Inst.PIANO, v * 0.6f, 0.3f)); }
            case "sparse" -> { out.add(new Note(t, slot, bass, Inst.PIANO, v * 0.85f, -0.3f)); out.add(new Note(t + 3, slot - 3, fifth, Inst.PIANO, v * 0.6f, 0.0f)); if (r.nextBoolean()) out.add(new Note(t + 6, 2, ninth, Inst.PIANO, v * 0.5f, 0.25f)); }
            case "low" -> { out.add(new Note(t, slot, bass, Inst.PIANO, v, -0.25f)); out.add(new Note(t + 4, 4, bass + 7, Inst.PIANO, v * 0.7f, -0.1f)); }
            case "octaves" -> { for (int k = 0; k < 8; k += 4) { out.add(new Note(t + k, 4.2, bass, Inst.PIANO, v * 1.1f, -0.3f)); out.add(new Note(t + k, 4.2, bass + 12, Inst.PIANO, v * 0.8f, -0.2f)); } out.add(new Note(t + 2, 2, fifth, Inst.PIANO, v * 0.6f, 0.1f)); out.add(new Note(t + 6, 2, third, Inst.PIANO, v * 0.6f, 0.1f)); }
            case "waltz" -> { out.add(new Note(t, 3.2, bass, Inst.PIANO, v, -0.35f)); out.add(new Note(t + 1, 0.9, fifth, Inst.PIANO, v * 0.65f, 0.05f)); out.add(new Note(t + 1, 0.9, third + 12, Inst.PIANO, v * 0.55f, 0.15f)); out.add(new Note(t + 2, 0.9, fifth, Inst.PIANO, v * 0.6f, 0.05f)); out.add(new Note(t + 2, 0.9, third + 12, Inst.PIANO, v * 0.5f, 0.15f)); }
            case "bounce" -> { for (int k = 0; k < 8; k++) out.add(new Note(t + k, 0.9, (k % 2 == 0) ? bass + (k % 4 == 2 ? 7 : 0) : third + 12, Inst.PIANO, (k % 2 == 0 ? v : v * 0.7f), k % 2 == 0 ? -0.35f : 0.2f)); }
            case "lullaby" -> {   // v0.1.114: a sub bass swelling under each chord, a few soft high piano notes
                out.add(new Note(t, slot + 0.5, bass, Inst.SUB, 0.55f, 0f));
                int[] seq = {fifth, third + 12, ninth, fifth + 12};
                for (int k = 0; k < 4; k++) if (k != 3 || r.nextBoolean()) out.add(new Note(t + k * 2 + (k == 0 ? 0 : 0.05), slot - k * 2 + 0.5, seq[k], Inst.PIANO, v * 0.62f, -0.35f + k * 0.22f));
            }
            case "skip" -> {   // v0.1.114: a bouncing pluck in swung eighths over a short sub bass
                out.add(new Note(t, 1.6, bass, Inst.SUB, 0.6f, 0f)); out.add(new Note(t + 4, 1.6, bass + 7, Inst.SUB, 0.5f, 0f));
                int[] seq = {third + 12, fifth + 12, ninth + 12, fifth + 24, ninth + 12, fifth + 12, third + 12, fifth + 12};
                for (int k = 0; k < 16; k++) { double sw = (k & 1) == 1 ? 0.08 : 0; out.add(new Note(t + k * 0.5 + sw, 0.45, seq[k % 8], Inst.PLUCK, (k & 1) == 0 ? 0.30f : 0.22f, (k % 4 < 2 ? -0.35f : 0.35f))); }
            }
            case "glide" -> {   // v0.1.114: a held sub bass and slow pluck chimes climbing the chord
                out.add(new Note(t, slot + 0.5, bass, Inst.SUB, 0.5f, 0f));
                int[] seq = {third + 12, fifth + 12, ninth + 12, seventh + 24, ninth + 12};
                for (int k = 0; k < 5; k++) out.add(new Note(t + k * 1.5, 1.3, seq[k], Inst.PLUCK, 0.26f - k * 0.02f, -0.5f + k * 0.25f));
            }
            case "drone" -> {   // v0.1.126: a drone on the root and fifth that never stops, a soft sub under it, and drips of pluck like water in a cave
                out.add(new Note(t, slot + 0.6, bass + 12, Inst.DRONE, 0.40f, -0.25f));
                out.add(new Note(t, slot + 0.6, bass + 19, Inst.DRONE, 0.26f, 0.25f));
                out.add(new Note(t, slot * 0.6, bass, Inst.SUB, 0.42f, 0f));
                int drips = 1 + r.nextInt(3);
                for (int k = 0; k < drips; k++) out.add(new Note(t + 1 + r.nextInt(Math.max(1, slot - 2)) + (r.nextBoolean() ? 0.5 : 0), 0.9,
                        new int[]{fifth + 24, third + 24, ninth + 12}[r.nextInt(3)], Inst.PLUCK, 0.16f + r.nextFloat() * 0.06f, -0.6f + r.nextFloat() * 1.2f));
            }
            case "heartbeat" -> {   // v0.1.126: two low thumps to the bar, like something slow and large breathing in the rock, under a held drone
                out.add(new Note(t, slot + 0.6, bass + 12, Inst.DRONE, 0.34f, 0f));
                int bar = p.beatsPerBar();
                for (double b = 0; b < slot; b += bar) { out.add(new Note(t + b, 0.7, bass, Inst.SUB, 0.62f, 0f)); out.add(new Note(t + b + 0.75, 0.6, bass, Inst.SUB, 0.40f, 0f)); }
            }
            case "tide" -> {   // v0.1.128: the drone on the root, and a slow tide of pluck notes rising across the chord and back, sweeping left to right
                out.add(new Note(t, slot + 0.6, bass + 12, Inst.DRONE, 0.34f, 0f));
                out.add(new Note(t, slot * 0.5, bass, Inst.SUB, 0.36f, 0f));
                int[] seq = {fifth, third + 12, ninth, fifth + 12, ninth + 12, fifth + 12, ninth, third + 12};
                int steps = slot >= 8 ? 8 : slot * 2;
                for (int k = 0; k < steps; k++) out.add(new Note(t + k * (slot / (double) steps), 1.6, seq[k % seq.length], Inst.PLUCK, 0.20f - (k % 4) * 0.02f, -0.7f + 1.4f * k / Math.max(1, steps - 1)));
            }
            default -> out.add(new Note(t, slot, bass, Inst.PIANO, v, 0f));
        }
        if (p.pad()) { out.add(new Note(t, slot + 1, third, Inst.PAD, 0.22f, -0.3f)); out.add(new Note(t, slot + 1, fifth, Inst.PAD, 0.2f, 0.3f)); }
    }

    /** The motif over one chord: shifted to sit on the chord, varied by section, with a little rhythmic breath. */
    static void phrase(Plan p, List<Note> out, double t, int deg, int section, Random r, boolean bSection) {
        int shift = deg <= 3 ? deg : deg - 7;   // follow the harmony, staying in register
        if (bSection) shift += 2;               // the middle section sits higher
        for (double[] m : p.motif()) {
            if (section > 0 && r.nextFloat() < 0.18f) continue;   // later statements leave notes out
            int d = (int) m[2] + shift + (section == 3 && r.nextFloat() < 0.3f ? 1 : 0);
            int midi = pitch(p.mode(), p.root() + 12, d);
            double start = t + m[0] + (r.nextFloat() - 0.5f) * 0.04, len = m[1] + 0.6;
            boolean plucked = p.lh().equals("skip") || p.lh().equals("glide") || p.lh().equals("drone") || p.lh().equals("tide");   /* v0.1.114: the Sky's bright tunes sing on the pluck; v0.1.126: so do the caves' */
            out.add(new Note(start, plucked ? Math.min(len, 1.4) : len, midi, plucked ? Inst.PLUCK : Inst.PIANO, (plucked ? 0.42f : p.lh().equals("lullaby") ? 0.40f : 0.5f) + r.nextFloat() * 0.08f, 0.15f));
            if (p.celesta() && r.nextFloat() < 0.35f) out.add(new Note(start, len * 0.8, midi + 12, Inst.CELESTA, 0.28f, 0.45f));
        }
    }

    /** A few high celesta notes from the chord, falling like snow. */
    static void sparkle(Plan p, List<Note> out, double t, int slot, int deg, Random r) {
        int n = 2 + r.nextInt(3);
        for (int k = 0; k < n; k++) {
            int d = deg + new int[]{0, 2, 4, 7, 9}[r.nextInt(5)];
            out.add(new Note(t + 1 + r.nextInt(slot - 2) + (r.nextBoolean() ? 0.5 : 0), 1.5, pitch(p.mode(), p.root() + 24, d), Inst.CELESTA, 0.22f + r.nextFloat() * 0.08f, -0.3f + r.nextFloat() * 0.8f));
        }
    }

    /** Length of a piece in seconds, the final chord and its reverb tail included. */
    public static double seconds(Plan p) {
        int chords = 0; for (int[] s : p.sections()) chords += s.length;
        return (chords * slotBeats(p) + 8) * 60.0 / p.bpm() + 3.0;
    }

    // ==============================================================================================
    // Instruments
    // ==============================================================================================

    static double freq(int midi) { return 440.0 * Math.pow(2.0, (midi - 69) / 12.0); }

    /** Partials stop at 6.5 kHz and fade from 3.5 kHz: a warm top, and nothing harsh near the 11 kHz limit of the output. */
    static final double TOP = 6500;
    static double air(double fk) { return fk <= 3500 ? 1 : Math.max(0, 1 - (fk - 3500) / (TOP - 3500)); }

    /**
     * The felt piano. Partials follow a stiff string (each a little sharp of the harmonic series), higher ones fade
     * sooner, the tone has a quick "prompt" decay over a long aftersound, two strings per note beat slowly against
     * each other, the felt hammer softens the top partials and adds a short low thump, and the damper lets the note go
     * gently when its time is up.
     */
    static void piano(float[] l, float[] rr, int start, double f, double hold, float vel, float pan, Random noise) {
        int n = l.length;
        double release = 0.35, len = Math.min(hold + release, 9.0);
        int samples = Math.min(n - start, (int) (len * RATE));
        if (samples <= 0) return;
        double B = 0.00012 * Math.pow(f / 261.6, 0.6);
        int partials = Math.max(2, Math.min(10, (int) (7000 / f)));
        double tau1 = Math.max(1.4, Math.min(7.0, 4.5 * Math.sqrt(261.6 / f)));
        double soft = 0.55 - 0.35 * vel;   // softer touch: darker tone
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        double[] buf = new double[samples];
        for (int k = 1; k <= partials; k++) {
            double fk = k * f * Math.sqrt(1 + B * k * k);
            if (fk > TOP) break;
            double amp = vel * Math.exp(-(k - 1) * soft) / Math.pow(k, 0.9) * air(fk);
            double tauFast = tau1 * 0.18 / (1 + 0.5 * (k - 1)), tauSlow = tau1 / (1 + 0.35 * (k - 1));
            for (int s = 0; s < 2; s++) {   // two unison strings, a fraction of a cent apart
                double detune = s == 0 ? 1.0 : 1.0 + 0.0006 * (k <= 2 ? 1 : 0.5);
                double w = 2 * Math.PI * fk * detune / RATE, cw = Math.cos(w), sw = Math.sin(w), c = 1, sn = 0;
                double df = Math.exp(-1.0 / (tauFast * RATE)), ds = Math.exp(-1.0 / (tauSlow * RATE)), ef = 0.65, es = 0.35;
                for (int i = 0; i < samples; i++) {
                    buf[i] += amp * 0.5 * (ef + es) * sn;
                    double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc;
                    ef *= df; es *= ds;
                    if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
                }
            }
        }
        // the hammer: a short, low, soft thump of filtered noise
        double lp = 0, lp2 = 0, th = 0.06 * vel;   // two low-pass stages: a dull felt knock, no hiss
        int knock = RATE / 30;
        for (int i = 0; i < Math.min(samples, knock); i++) {
            lp += (noise.nextDouble() * 2 - 1 - lp) * 0.03; lp2 += (lp - lp2) * 0.03;
            double env = Math.sin(Math.PI * i / knock);   // swells in and out: no edge
            buf[i] += th * 4 * lp2 * env;
        }
        int holdS = (int) (hold * RATE), att = (int) (0.008 * RATE);
        for (int i = 0; i < samples; i++) {
            double e = i < att ? i / (double) att : 1;                                  // felt: a soft start
            if (i > holdS) e *= Math.exp(-(i - holdS) / (release * 0.35 * RATE));        // the damper
            if (i > samples - 64) e *= (samples - i) / 64.0;                            // land on zero
            float v = (float) (buf[i] * e);
            l[start + i] += v * gl; rr[start + i] += v * gr;
        }
    }

    /** The celesta: a struck bar ringing at the fundamental with a glassy, quickly fading fourth harmonic. */
    static void celesta(float[] l, float[] rr, int start, double f, double hold, float vel, float pan) {
        int samples = Math.min(l.length - start, (int) (Math.min(hold + 1.2, 4.0) * RATE));
        if (samples <= 0) return;
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        double[][] parts = {{1, 1.0, 1.4}, {4, 0.35, 0.18}, {10, 0.08, 0.05}};
        int att = (int) (0.002 * RATE);
        for (double[] pt : parts) {
            double fk = f * pt[0];
            if (fk > TOP) continue;
            double w = 2 * Math.PI * fk / RATE, cw = Math.cos(w), sw = Math.sin(w), c = 1, sn = 0, e = 1, d = Math.exp(-1.0 / (pt[2] * RATE));
            for (int i = 0; i < samples; i++) {
                double a = (i < att ? i / (double) att : 1) * (i > samples - 64 ? (samples - i) / 64.0 : 1);
                float v = (float) (vel * pt[1] * air(fk) * e * a * sn);
                l[start + i] += v * gl; rr[start + i] += v * gr;
                double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc; e *= d;
                if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
            }
        }
    }

    /** The pad: three slightly detuned voices with soft harmonics, a slow swell and a slow fade. */
    static void pad(float[] l, float[] rr, int start, double f, double hold, float vel, float pan) {
        double rel = 2.0;
        int samples = Math.min(l.length - start, (int) ((hold + rel) * RATE));
        if (samples <= 0) return;
        int att = (int) (Math.min(1.6, hold * 0.5) * RATE), holdS = (int) (hold * RATE);
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        double[] det = {0.997, 1.0, 1.0035};
        for (int v = 0; v < 3; v++) for (int k = 1; k <= 4; k++) {
            double fk = f * k * det[v];
            if (fk > RATE * 0.45) continue;
            double amp = vel * 0.22 / (k * k), w = 2 * Math.PI * fk / RATE, cw = Math.cos(w), sw = Math.sin(w), c = Math.cos(v * 2.1), sn = Math.sin(v * 2.1);
            float sideL = v == 0 ? 1.25f : v == 2 ? 0.75f : 1f, sideR = 2f - sideL;
            for (int i = 0; i < samples; i++) {
                double e = Math.min(1, i / (double) Math.max(1, att));
                if (i > holdS) e *= 1 - (i - holdS) / (double) (samples - holdS);
                float s = (float) (amp * e * sn);
                l[start + i] += s * gl * sideL; rr[start + i] += s * gr * sideR;
                double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc;
                if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
            }
        }
    }

    /** v0.1.114 the sub bass: a deep sine with a touch of octave, a slow swell, a gentle breathing and a long fade. */
    static void sub(float[] l, float[] rr, int start, double f, double hold, float vel, float pan) {
        double rel = 1.6;
        int samples = Math.min(l.length - start, (int) ((hold + rel) * RATE));
        if (samples <= 0) return;
        int att = (int) (Math.min(0.35, hold * 0.4) * RATE), holdS = (int) (hold * RATE);
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        double[][] parts = {{1, 1.0}, {2, 0.22}, {3, 0.05}};
        for (double[] pt : parts) {
            double fk = f * pt[0], w = 2 * Math.PI * fk / RATE, cw = Math.cos(w), sw = Math.sin(w), c = 1, sn = 0;
            for (int i = 0; i < samples; i++) {
                double e = Math.min(1, i / (double) Math.max(1, att));
                if (i > holdS) e *= 1 - (i - holdS) / (double) (samples - holdS);
                e *= 0.92 + 0.08 * Math.sin(2 * Math.PI * 0.35 * i / RATE);   // a slow breath
                float s = (float) (vel * 0.45 * pt[1] * e * sn);
                l[start + i] += s * gl; rr[start + i] += s * gr;
                double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc;
                if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
            }
        }
    }

    /** v0.1.114 the pluck: a soft synth note (odd-leaning harmonics, the high ones dying first), two voices a hair apart. */
    static void pluck(float[] l, float[] rr, int start, double f, double hold, float vel, float pan) {
        int samples = Math.min(l.length - start, (int) (Math.min(hold + 0.9, 3.0) * RATE));
        if (samples <= 0) return;
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        int att = (int) (0.004 * RATE), holdS = (int) (hold * RATE);
        for (int v = 0; v < 2; v++) for (int k = 1; k <= 6; k++) {
            double fk = f * k * (v == 0 ? 1.0 : 1.004);
            if (fk > TOP) continue;
            double amp = vel * 0.30 * (k % 2 == 1 ? 1.0 : 0.45) / Math.pow(k, 1.3), tau = 0.55 / k + 0.05;
            double w = 2 * Math.PI * fk / RATE, cw = Math.cos(w), sw = Math.sin(w), c = 1, sn = 0, e = 1, d = Math.exp(-1.0 / (tau * RATE));
            for (int i = 0; i < samples; i++) {
                double a = (i < att ? i / (double) att : 1) * (i > holdS ? Math.max(0, 1 - (i - holdS) / (0.25 * RATE)) : 1) * (i > samples - 64 ? (samples - i) / 64.0 : 1);
                float s = (float) (amp * air(fk) * e * a * sn);
                l[start + i] += s * gl * (v == 0 ? 1.1f : 0.9f); rr[start + i] += s * gr * (v == 0 ? 0.9f : 1.1f);
                double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc; e *= d;
                if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
            }
        }
    }

    /**
     * v0.1.126 the drone: three slightly detuned voices of soft, saw-like harmonics whose brightness rises and falls over
     * many seconds, with a long swell and a long fade, so a held note seems to breathe in the dark.
     */
    static void drone(float[] l, float[] rr, int start, double f, double hold, float vel, float pan) {
        double rel = 2.6;
        int samples = Math.min(l.length - start, (int) ((hold + rel) * RATE));
        if (samples <= 0) return;
        int att = (int) (Math.min(2.0, hold * 0.5) * RATE), holdS = (int) (hold * RATE);
        float gl = (float) Math.sqrt(0.5 * (1 - pan)), gr = (float) Math.sqrt(0.5 * (1 + pan));
        double[] det = {0.9968, 1.0, 1.0029};
        double phase0 = (f * 7.31) % (2 * Math.PI);
        for (int v = 0; v < 3; v++) for (int k = 1; k <= 7; k++) {
            double fk = f * k * det[v];
            if (fk > 3200) break;   // the drone stays dark
            double base = vel * 0.16 / k, w = 2 * Math.PI * fk / RATE, cw = Math.cos(w), sw = Math.sin(w), c = Math.cos(v * 1.7 + k), sn = Math.sin(v * 1.7 + k);
            float sideL = v == 0 ? 1.3f : v == 2 ? 0.7f : 1f, sideR = 2f - sideL;
            double bright = 1;
            for (int i = 0; i < samples; i++) {
                if ((i & 255) == 0) {   // the slow sweep, worked out every few milliseconds
                    double lfo = 0.5 + 0.5 * Math.sin(2 * Math.PI * 0.06 * i / RATE + phase0 + v);
                    bright = Math.exp(-(k - 1) * (1.1 - 0.7 * lfo));
                }
                double e = Math.min(1, i / (double) Math.max(1, att));
                if (i > holdS) e *= 1 - (i - holdS) / (double) (samples - holdS);
                float s = (float) (base * bright * e * sn);
                l[start + i] += s * gl * sideL; rr[start + i] += s * gr * sideR;
                double nc = c * cw - sn * sw; sn = c * sw + sn * cw; c = nc;
                if ((i & 1023) == 1023) { double m = 1 / Math.sqrt(c * c + sn * sn); c *= m; sn *= m; }
            }
        }
    }

    /** A stereo hall: four damped feedback combs per side, then two all-pass diffusers; the two sides differ slightly. */
    static void hall(float[] l, float[] r, float wet) {
        int n = l.length;
        float[] ol = new float[n], or = new float[n];
        int[][] combs = {{1557, 1617, 1491, 1422}, {1580, 1640, 1514, 1445}};
        for (int side = 0; side < 2; side++) {
            float[] in = side == 0 ? l : r, out = side == 0 ? ol : or;
            for (int d : combs[side]) {
                d = d * RATE / 44100 * 2;
                float[] line = new float[d]; float store = 0; int p = 0;
                for (int i = 0; i < n; i++) {
                    float y = line[p];
                    store = y * 0.75f + store * 0.25f;   // damping: the tail darkens
                    line[p] = in[i] * 0.25f + store * 0.80f;
                    out[i] += y;
                    if (++p == d) p = 0;
                }
            }
            for (int d : new int[]{225, 556}) {
                float[] line = new float[d]; int p = 0;
                for (int i = 0; i < n; i++) { float b = line[p], x = out[i]; out[i] = -x + b; line[p] = x + b * 0.5f; if (++p == d) p = 0; }
            }
        }
        for (int i = 0; i < n; i++) { l[i] += ol[i] * wet; r[i] += or[i] * wet; }
    }

    // ==============================================================================================
    // Rendering
    // ==============================================================================================

    /** Renders a plan to stereo float samples {left, right} at {@link #RATE}, peaking at 0.8 (pure, deterministic). */
    public static float[][] render(Plan p) {
        int n = (int) (seconds(p) * RATE);
        float[] l = new float[n], r = new float[n];
        double spb = 60.0 / p.bpm();
        Random noise = new Random(p.seed() * 31 + 7);
        for (Note note : compose(p)) {
            int start = (int) Math.max(0, note.beat() * spb * RATE);
            if (start >= n) continue;
            double hold = note.len() * spb, f = freq(note.midi());
            switch (note.inst()) {
                case PIANO -> piano(l, r, start, f, hold, note.vel(), note.pan(), noise);
                case CELESTA -> celesta(l, r, start, f, hold, note.vel(), note.pan());
                case PAD -> pad(l, r, start, f, hold, note.vel(), note.pan());
                case SUB -> sub(l, r, start, f, hold, note.vel(), note.pan());
                case PLUCK -> pluck(l, r, start, f, hold, note.vel(), note.pan());
                case DRONE -> drone(l, r, start, f, hold, note.vel(), note.pan());   /* v0.1.126 */
            }
        }
        hall(l, r, 0.22f);
        float peak = 1e-6f;
        for (int i = 0; i < n; i++) peak = Math.max(peak, Math.max(Math.abs(l[i]), Math.abs(r[i])));
        float g = 0.8f / peak;
        int fadeIn = RATE / 50, fadeOut = Math.min(n, 2 * RATE);
        for (int i = 0; i < n; i++) {
            float e = g;
            if (i < fadeIn) e *= i / (float) fadeIn;
            if (i >= n - fadeOut) e *= (n - 1 - i) / (float) fadeOut;
            l[i] *= e; r[i] *= e;
        }
        return new float[][]{l, r};
    }
}
