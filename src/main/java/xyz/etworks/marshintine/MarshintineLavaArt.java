package xyz.etworks.marshintine;

/**
 * v0.1.205 a better lava face (terrain tile 107): molten rock that tiles seamlessly, dark cooling crust drifting on
 * orange melt, with hot yellow seams where it runs fastest. It replaced the old zig-zag pattern. Painted in memory;
 * the atlas file is never written.
 */
public final class MarshintineLavaArt {
    private MarshintineLavaArt() {}

    public static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, MarshintineLava.T_LAVA, lava16()); }

    /** The molten level at a texel (0..1), built from waves whose periods divide 16, so the tile repeats seamlessly. */
    static double heat(int x, int y) {
        double t = Math.PI * 2 / 16;
        double n = 0.50 + 0.13 * Math.sin(t * (x + 2 * y))
                + 0.13 * Math.sin(t * (2 * x - y) + 1.3)
                + 0.11 * Math.sin(t * (3 * x + y) + 0.7)
                + 0.11 * Math.sin(t * (x - 3 * y) + 2.1)
                + 0.06 * Math.sin(t * (4 * x + 4 * y) + 0.4);
        int h = (x * 73856093) ^ (y * 19349663);
        h ^= h >>> 13;
        return n + ((h & 7) - 3.5) * 0.012;
    }

    static int[] lava16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double n = heat(x, y);
            double r, g, b;
            if (n < 0.30) { r = 96; g = 26; b = 10; }          /* cooled crust */
            else if (n < 0.40) { r = 150; g = 42; b = 12; }    /* crust edge, still red */
            else if (n < 0.62) { r = 214; g = 84; b = 18; }    /* the melt */
            else if (n < 0.78) { r = 246; g = 142; b = 34; }   /* running hot */
            else { r = 255; g = 214; b = 96; }                  /* the hottest seams */
            double k = 0.94 + (n % 0.07);
            t[y * 16 + x] = 0xFF000000 | (clamp(r * k) << 16) | (clamp(g * k) << 8) | clamp(b * k);
        }
        return t;
    }
    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
}
