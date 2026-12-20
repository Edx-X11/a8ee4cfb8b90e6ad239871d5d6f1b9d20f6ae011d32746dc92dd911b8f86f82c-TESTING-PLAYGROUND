package xyz.etworks.marshintine;

/**
 * RGB block light (Alpha v0.1.18). Every light-emitting block has one of eight light colours; the mesher records the
 * colour of the strongest light reaching each face, and the terrain shader tints block light with it. On the wire
 * the vertex block-light value carries both: {@code level + 2 * colour} (level 0..1, colour 0..7), constant over a face.
 */
public final class MarshintineLightColours {
    private MarshintineLightColours() {}

    public static final int WARM = 0, MAGMA = 1, ROSE = 2, MARSHDUST = 3, LICHEN = 4, LANTERN = 5, CORUNDUM = 6, WHITE = 7;
    /** r, g, b per colour (multipliers on block light; the brightest channel is about 1). */
    public static final float[] PALETTE = {
            1.00f, 0.82f, 0.58f,   // WARM: rose torches, campfires, kilns
            1.00f, 0.44f, 0.16f,   // MAGMA: deep magma lakes and veins
            1.00f, 0.52f, 0.82f,   // ROSE: rose crystal, crystal lamp
            0.52f, 0.70f, 1.00f,   // MARSHDUST: marshdust torches, ore, the marsh lamp
            0.56f, 1.00f, 0.66f,   // LICHEN: glowing cave lichen, toadstools
            1.00f, 0.88f, 0.52f,   // LANTERN: lanterns, paper lanterns, brick lamps
            0.78f, 0.62f, 1.00f,   // CORUNDUM: corundum clusters, monster cages
            1.00f, 1.00f, 1.00f    // WHITE
    };

    /** The light colour of a block id (WARM for anything unlisted). */
    public static int of(int id) {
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
    public static float pack(float level, int colour) { return Math.max(0f, Math.min(1f, level)) + 2f * (colour & 7); }
    public static int colourOf(float packed) { return (int) Math.floor(packed * 0.5f); }
    public static float levelOf(float packed) { return packed - 2f * colourOf(packed); }

    /** GLSL helper inserted into the terrain shaders: unpacks the channel into an RGB block light. (`packed` is a reserved
     *  word in GLSL: strict compilers such as Mesa, used by AMD and Intel on Linux, rejected the shader before v0.1.19.) */
    static String glsl() {
        StringBuilder s = new StringBuilder("uniform float uRgbLight;\nvec3 blockRgb(float lightCode) {\n    float idx = floor(lightCode * 0.5);\n    float lvl = lightCode - idx * 2.0;\n    vec3 c = vec3(1.0);\n");
        for (int i = 0; i < 8; i++)
            s.append("    ").append(i == 0 ? "if" : "else if").append(" (idx < ").append(i).append(".5) c = vec3(")
             .append(PALETTE[i * 3]).append(", ").append(PALETTE[i * 3 + 1]).append(", ").append(PALETTE[i * 3 + 2]).append(");\n");
        s.append("    return lvl * mix(vec3(1.0), c, uRgbLight);\n}\n");
        return s.toString();
    }
}
