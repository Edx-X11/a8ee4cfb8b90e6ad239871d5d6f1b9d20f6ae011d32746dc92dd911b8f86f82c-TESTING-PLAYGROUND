package xyz.etworks.marshintine;

import xyz.etworks.bratrbi.iapi.*;

import java.util.Map;

/**
 * Alpha v0.1.148 <b>Better Light</b>, a built-in BratRBI-iAPI mod.
 *
 * <p>Brought over from the Better Light mod for Beta 1.7.3 ("Better AO + colored lights", released CC0 by paulevs).
 * That mod's ideas are rebuilt here for this engine, not copied:
 * <ul>
 *   <li><b>Smooth light.</b> Block light and sky light are worked out at each corner of a face, as the average of the
 *       open cells touching that corner on the lit side, instead of one value for the whole face. Light now fades
 *       across a wall rather than stepping block by block, and corners and edges darken where light cannot reach.</li>
 *   <li><b>The corner rule.</b> When both cells beside a corner are solid, the cell diagonal to it is left out, so light
 *       never leaks round a solid edge.</li>
 *   <li><b>Blended colour.</b> Each vertex also carries its block light as a colour, mixed from every light in reach
 *       (brightness from the strongest light, hue from every light weighted by its strength to the fourth power, so colours
 *       stay rich), averaged per corner like the level. Overlapping lights mix, and a
 *       light's colour fades out smoothly instead of ending at a face edge. This goes beyond the original, which kept
 *       one colour per face.</li>
 *   <li><b>Dynamic coloured light.</b> Moving lights (in hand, dropped, campfires, rifts, wisps, miners' lanterns)
 *       carry their colours to the shader, which mixes them per pixel with the block light the same way.</li>
 *   <li><b>Texture colours.</b> A light source can take its colour from its own texture: the average of its brightest
 *       pixels, with the saturation raised so the glow reads as a colour.</li>
 *   <li><b>A light registry.</b> Mods give light colours through {@link BratEvents#LIGHT_SOURCES} (Java) or
 *       {@code game.light_source(...)} entries (RBIScript), as the original's light registry event did.</li>
 * </ul>
 * It is on by default and switched in Options, Video, Water, Bloom, Haar..., "Better Light".
 */
public final class MarshintineBetterLight implements BratMod {
    /** Smooth per-corner light (the option). */
    public static volatile boolean enabled = true;
    /**
     * v0.1.149: how far block light follows the falloff curve (0 = straight falloff as before, 1 = the full curve, level
     * to the power 1.7). Full beside a light and falling away faster, so each torch throws its own pool of light.
     */
    public static volatile float lightCurve = 1f;
    /** The curve itself, for a light level 0..1 (as the shader applies it). */
    public static float curve(float level) { return (float) Math.pow(Math.max(0f, level), 1.7); }
    /** How much the colour of a texture is pushed away from grey (1 = as the texture is). */
    public static final float SATURATION = 1.35f;
    /** The terrain sheet as the game draws it (set when the texture loads; null in tests and on the server). */
    static volatile int[] terrainPixels;
    static volatile int terrainW;

    @Override public String id() { return "betterlight"; }
    @Override public String name() { return "Better Light"; }
    @Override public String version() { return "1.0.0"; }
    @Override public String description() { return "Smooth corner light, the corner rule, and light colours from textures (after paulevs' Better Light, CC0)."; }

    @Override public void preInit() {
        // Scripts' light_source entries come first, so a Java mod listening at NORMAL can still override them.
        BratEvents.LIGHT_SOURCES.register(BratEvent.EARLY, lights -> {
            for (Map<String, Object> e : MarshintineRbisHost.entries("light_source").values()) {
                Object block = e.getOrDefault("block", e.get("id")), colour = e.getOrDefault("color", e.getOrDefault("colour", "texture"));
                if (block != null) lights.colour(String.valueOf(block), String.valueOf(colour));
            }
        });
    }

    // ------------------------------------------------------------------------------------------
    // Light sources: fire the event, then put the colours into the palette
    // ------------------------------------------------------------------------------------------

    /** Block id from a name: {@code marshintine:rose_torch}, {@code rose_torch}, or the shown name in any case. */
    public static int blockId(String name) {
        if (name == null) return -1;
        String n = name.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        int c = n.indexOf(':');
        if (c >= 0) { if (!n.substring(0, c).equals(BratIdentifier.GAME)) return -1; n = n.substring(c + 1); }
        for (int i = 1; i < 256; i++) {
            String k = MarshintineBlockData.key(i), s = MarshintineBlockData.name(i);
            if (n.equals(k) || (s != null && n.equals(s.toLowerCase(java.util.Locale.ROOT).replace(' ', '_')))) return i;
        }
        return -1;
    }

    /** Asks every mod for its light colours and loads them into the palette's given slots. Returns the registry used. */
    public static synchronized BratLightSources refresh() {
        BratLightSources lights = new BratLightSources(MarshintineBetterLight::blockId);
        BratEvents.LIGHT_SOURCES.fire(lights);
        MarshintineLightColours.clearGiven();
        java.util.Arrays.fill(TRUE_RGB, null);
        for (Map.Entry<Integer, Integer> e : lights.colours().entrySet()) {
            int id = e.getKey(), rgb = e.getValue();
            float[] c = rgb == BratLightSources.FROM_TEXTURE ? textureColour(id) : new float[]{((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f};
            if (c == null) continue;
            MarshintineLightColours.give(id, c[0], c[1], c[2]);
            float m = Math.max(0.001f, Math.max(c[0], Math.max(c[1], c[2])));
            TRUE_RGB[id & 0xFF] = new float[]{c[0] / m, c[1] / m, c[2] / m};   // the exact colour, for blended light
        }
        for (String p : lights.problems()) System.out.println("[Better Light] " + p);
        MarshintineSettingsScreen.remeshRequested = true;
        return lights;
    }

    /** v0.1.148: the exact colour given to each block (brightest channel 1), or null for its palette colour. */
    static final float[][] TRUE_RGB = new float[256][];

    /** The colour a light shines in for blended light: the exact given colour, else its palette colour; -1 is lava. */
    public static float[] emitterRgb(int id) {
        if (id < 0) return paletteRgb(MarshintineLightColours.MAGMA);
        float[] t = TRUE_RGB[id & 0xFF];
        return t != null ? t : paletteRgb(MarshintineLightColours.of(id));
    }
    private static final float[][] PAL_RGB = new float[MarshintineLightColours.SLOTS][3];
    private static float[] paletteRgb(int slot) {
        float[] c = PAL_RGB[slot];
        c[0] = MarshintineLightColours.PALETTE[slot * 3]; c[1] = MarshintineLightColours.PALETTE[slot * 3 + 1]; c[2] = MarshintineLightColours.PALETTE[slot * 3 + 2];
        return c;
    }

    /** A block's light colour from its side texture, or null when the sheet is not loaded. */
    static float[] textureColour(int id) {
        int[] px = terrainPixels; int w = terrainW;
        if (px == null || w <= 0) return null;
        int[] t = MarshintineAtlasMap.terrainTile(id & 0xFF, 1);
        if (t == null) return null;
        int ts = w / 16;
        int[] tile = new int[ts * ts];
        for (int y = 0; y < ts; y++) for (int x = 0; x < ts; x++) {
            int sx = t[0] * ts + x, sy = t[1] * ts + y;
            tile[y * ts + x] = sy * w + sx < px.length ? px[sy * w + sx] : 0;
        }
        return colourOf(tile);
    }

    /**
     * The glow colour of a tile (ARGB pixels): the average of its brightest third of solid pixels, with the
     * saturation raised by {@link #SATURATION}; the brightest channel comes out as 1. Grey when nothing is solid.
     */
    public static float[] colourOf(int[] argb) {
        int n = 0; float[] lum = new float[argb.length];
        for (int p : argb) if ((p >>> 24) > 127) lum[n++] = luma(p);
        if (n == 0) return new float[]{1f, 1f, 1f};
        float[] sorted = java.util.Arrays.copyOf(lum, n); java.util.Arrays.sort(sorted);
        float cut = sorted[Math.max(0, n - Math.max(1, n / 3))];
        float r = 0, g = 0, b = 0; int k = 0;
        for (int p : argb) if ((p >>> 24) > 127 && luma(p) >= cut) { r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255; k++; }
        r /= k * 255f; g /= k * 255f; b /= k * 255f;
        float l = 0.299f * r + 0.587f * g + 0.114f * b;
        r = Math.max(0f, l + (r - l) * SATURATION); g = Math.max(0f, l + (g - l) * SATURATION); b = Math.max(0f, l + (b - l) * SATURATION);
        float m = Math.max(0.001f, Math.max(r, Math.max(g, b)));
        return new float[]{r / m, g / m, b / m};
    }

    private static float luma(int p) { return 0.299f * ((p >> 16) & 255) + 0.587f * ((p >> 8) & 255) + 0.114f * (p & 255); }

    // ------------------------------------------------------------------------------------------
    // Smooth light: the cells around each corner of a face (shared with the mesher and the tests)
    // ------------------------------------------------------------------------------------------

    /**
     * For face direction d (0 +Y, 1 -Y, 2 +Z, 3 -Z, 4 +X, 5 -X) and corner v (in the mesher's vertex order), the offsets
     * from the block of side 1, side 2 and the diagonal cell, all in the layer in front of the face.
     */
    public static final int[][][][] CORNERS = {
            {{{-1, 1, 0}, {0, 1, -1}, {-1, 1, -1}}, {{-1, 1, 0}, {0, 1, 1}, {-1, 1, 1}}, {{1, 1, 0}, {0, 1, 1}, {1, 1, 1}}, {{1, 1, 0}, {0, 1, -1}, {1, 1, -1}}},
            {{{-1, -1, 0}, {0, -1, 1}, {-1, -1, 1}}, {{-1, -1, 0}, {0, -1, -1}, {-1, -1, -1}}, {{1, -1, 0}, {0, -1, -1}, {1, -1, -1}}, {{1, -1, 0}, {0, -1, 1}, {1, -1, 1}}},
            {{{-1, 0, 1}, {0, -1, 1}, {-1, -1, 1}}, {{1, 0, 1}, {0, -1, 1}, {1, -1, 1}}, {{1, 0, 1}, {0, 1, 1}, {1, 1, 1}}, {{-1, 0, 1}, {0, 1, 1}, {-1, 1, 1}}},
            {{{1, 0, -1}, {0, -1, -1}, {1, -1, -1}}, {{-1, 0, -1}, {0, -1, -1}, {-1, -1, -1}}, {{-1, 0, -1}, {0, 1, -1}, {-1, 1, -1}}, {{1, 0, -1}, {0, 1, -1}, {1, 1, -1}}},
            {{{1, 0, 1}, {1, -1, 0}, {1, -1, 1}}, {{1, 0, -1}, {1, -1, 0}, {1, -1, -1}}, {{1, 0, -1}, {1, 1, 0}, {1, 1, -1}}, {{1, 0, 1}, {1, 1, 0}, {1, 1, 1}}},
            {{{-1, 0, -1}, {-1, -1, 0}, {-1, -1, -1}}, {{-1, 0, 1}, {-1, -1, 0}, {-1, -1, 1}}, {{-1, 0, 1}, {-1, 1, 0}, {-1, 1, 1}}, {{-1, 0, -1}, {-1, 1, 0}, {-1, 1, -1}}}
    };
    /** The cell straight in front of a face, per direction. */
    public static final int[][] FRONT = {{0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}};

    /** Reads a cell for {@link #corner}: whether it is solid, and its light. */
    public interface Cells {
        boolean solid(int dx, int dy, int dz);
        float light(int dx, int dy, int dz);
    }

    /**
     * The light at corner v of a face in direction d: the average over the front cell and those of side 1, side 2 and
     * the diagonal that are open, leaving the diagonal out when both sides are solid (the corner rule). The front cell
     * always counts, so a face that can be seen always has a value.
     */
    public static float corner(int d, int v, Cells c) {
        int[] f = FRONT[d]; int[][] k = CORNERS[d][v];
        float sum = c.light(f[0], f[1], f[2]); int n = 1;
        boolean s1 = c.solid(k[0][0], k[0][1], k[0][2]), s2 = c.solid(k[1][0], k[1][1], k[1][2]);
        if (!s1) { sum += c.light(k[0][0], k[0][1], k[0][2]); n++; }
        if (!s2) { sum += c.light(k[1][0], k[1][1], k[1][2]); n++; }
        if (!(s1 && s2) && !c.solid(k[2][0], k[2][1], k[2][2])) { sum += c.light(k[2][0], k[2][1], k[2][2]); n++; }
        return sum / n;
    }
}
