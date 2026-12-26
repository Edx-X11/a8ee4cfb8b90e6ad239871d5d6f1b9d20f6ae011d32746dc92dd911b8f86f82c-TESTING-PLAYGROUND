package xyz.etworks.marshintine;

/**
 * RGB block light (Alpha v0.1.18). Every light-emitting block has one of eight light colours; the mesher records the
 * colour of the strongest light reaching each face, and the terrain shader tints block light with it. On the wire
 * the vertex block-light value carries both: {@code level + 2 * colour} (level 0..1, colour 0..15). The colour is the
 * same at every corner of a face; since v0.1.148 (Better Light) the level may differ from corner to corner, which the
 * shader's interpolation handles because the {@code 2 * colour} part is equal at all four.
 *
 * <p>v0.1.148: slots 0..7 are the game's fixed colours; slots 8..15 are handed out at start-up and on /reload to colours
 * given through BratRBI-iAPI ({@code game.light_source} in scripts, or texture colours from Better Light). The shader
 * reads the palette from a uniform array, so new colours need no shader rebuild.
 */
public final class MarshintineLightColours {
    private MarshintineLightColours() {}

    public static final int WARM = 0, MAGMA = 1, ROSE = 2, MARSHDUST = 3, LICHEN = 4, LANTERN = 5, CORUNDUM = 6, WHITE = 7;
    /** How many colours there are (fixed and given). */
    public static final int SLOTS = 16, FIXED = 8;
    /** r, g, b per colour (multipliers on block light; the brightest channel is about 1). Slots 8..15 change at runtime. */
    public static final float[] PALETTE = {
            1.00f, 0.82f, 0.58f,   // WARM: rose torches, campfires, kilns
            1.00f, 0.44f, 0.16f,   // MAGMA: deep magma lakes and veins
            1.00f, 0.52f, 0.82f,   // ROSE: rose crystal, crystal lamp
            0.52f, 0.70f, 1.00f,   // MARSHDUST: marshdust torches, ore, the marsh lamp
            0.56f, 1.00f, 0.66f,   // LICHEN: glowing cave lichen, toadstools
            1.00f, 0.88f, 0.52f,   // LANTERN: lanterns, paper lanterns, brick lamps
            0.78f, 0.62f, 1.00f,   // CORUNDUM: corundum clusters, monster cages
            1.00f, 1.00f, 1.00f,   // WHITE
            1, 1, 1,  1, 1, 1,  1, 1, 1,  1, 1, 1,  1, 1, 1,  1, 1, 1,  1, 1, 1,  1, 1, 1   // 8..15: given at runtime
    };
    /** v0.1.148: per block id, a colour slot given through BratRBI-iAPI, or -1 for the built-in choice. */
    private static final byte[] GIVEN = new byte[256];
    static { java.util.Arrays.fill(GIVEN, (byte) -1); }
    /** Bumped whenever the given colours change, so the renderer re-uploads the palette and meshes are rebuilt. */
    public static volatile int revision = 0;

    /** Clears every given colour (slots 8..15 and the block table). */
    public static synchronized void clearGiven() {
        java.util.Arrays.fill(GIVEN, (byte) -1);
        java.util.Arrays.fill(usedSlot, false);
        for (int i = FIXED * 3; i < SLOTS * 3; i++) PALETTE[i] = 1f;
        revision++;
    }

    /**
     * Gives a block a light colour. The colour goes into a free slot (or one already holding a colour within a few
     * shades of it); when the eight slots are full it takes the nearest existing colour. Returns the slot used.
     */
    public static synchronized int give(int id, float r, float g, float b) {
        int slot = claim(r, g, b);
        GIVEN[id & 0xFF] = (byte) slot;
        return slot;
    }

    /** v0.1.151: a slot for a colour, as give() finds one, without tying it to a block id (candles' and lamps' own colours). */
    public static synchronized int claim(float r, float g, float b) {
        float m = Math.max(0.001f, Math.max(r, Math.max(g, b)));
        r /= m; g /= m; b /= m;   // brightest channel 1, like the fixed colours
        int best = -1; float bestD = Float.MAX_VALUE, freeAt = -1;
        for (int i = 0; i < SLOTS; i++) {
            boolean empty = i >= FIXED && slotEmpty(i);
            if (empty) { if (freeAt < 0) freeAt = i; continue; }
            float d = dist(i, r, g, b);
            if (d < bestD) { bestD = d; best = i; }
        }
        int slot;
        if (best >= 0 && bestD < 0.004f) slot = best;            // already there (or near enough to share)
        else if (freeAt >= 0) { slot = (int) freeAt; PALETTE[slot * 3] = r; PALETTE[slot * 3 + 1] = g; PALETTE[slot * 3 + 2] = b; usedSlot[slot] = true; }
        else slot = best;                                          // full: the nearest colour there is
        if (slot == freeAt) revision++;
        return slot;
    }
    private static final boolean[] usedSlot = new boolean[SLOTS];
    private static boolean slotEmpty(int i) { return !usedSlot[i]; }
    private static float dist(int i, float r, float g, float b) {
        float dr = PALETTE[i * 3] - r, dg = PALETTE[i * 3 + 1] - g, db = PALETTE[i * 3 + 2] - b;
        return dr * dr + dg * dg + db * db;
    }
    /** The slot a block was given, or -1. */
    public static int given(int id) { return GIVEN[id & 0xFF]; }

    /** The light colour of a block id (WARM for anything unlisted). */
    public static int of(int id) {
        int g = GIVEN[id & 0xFF];
        if (g >= 0) return g;
        return switch (id & 0xFF) {
            case 39 -> MAGMA;
            case 7, 49 -> ROSE;
            case 236, 238, 244 -> MARSHDUST;
            case 95, 235 -> LICHEN;
            case 58, 62, 82, 175 -> LANTERN;
            case 48, 245 -> CORUNDUM;
            default -> WARM;
        };
    }

    /** Packs a level (0..1) and colour for the vertex block-light channel. */
    public static float pack(float level, int colour) { return Math.max(0f, Math.min(1f, level)) + 2f * (colour & 15); }
    public static int colourOf(float packed) { return (int) Math.floor(packed * 0.5f); }
    public static float levelOf(float packed) { return packed - 2f * colourOf(packed); }

    /** GLSL helper inserted into the terrain shaders: unpacks the channel into an RGB block light. (`packed` is a reserved
     *  word in GLSL: strict compilers such as Mesa, used by AMD and Intel on Linux, rejected the shader before v0.1.19.) */
    static String glsl() {
        // v0.1.148: the palette is a uniform array (uploaded by the renderer when it changes); a loop with a constant
        // bound picks the slot, since GLSL 1.20 cannot index a uniform array with a computed value everywhere
        StringBuilder s = new StringBuilder("uniform float uRgbLight;\nuniform vec3 uLightPal[" + SLOTS + "];\nvec3 blockRgb(float lightCode) {\n    float idx = floor(lightCode * 0.5);\n    float lvl = lightCode - idx * 2.0;\n    vec3 c = vec3(1.0);\n");
        s.append("    for (int i = 0; i < ").append(SLOTS).append("; i++) { if (abs(float(i) - idx) < 0.5) c = uLightPal[i]; }\n");
        s.append("    return lvl * mix(vec3(1.0), c, uRgbLight);\n}\n");
        return s.toString();
    }
}
