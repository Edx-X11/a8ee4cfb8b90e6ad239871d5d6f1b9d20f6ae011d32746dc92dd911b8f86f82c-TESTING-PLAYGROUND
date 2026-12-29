package xyz.etworks.marshintine;

/**
 * v0.1.205 the Highland Bed's tartan as a whole tile (terrain tile 476). The bed used to wear a two-tile picture whose
 * printed pillow and sheet came out in the wrong places once the bed got its 3D pillow and turned-down sheet; now both
 * halves wear plain tartan and the pillow and sheet are real. A pink Highland sett woven as a twill, painted in memory.
 */
public final class MarshintineBedArt {
    private MarshintineBedArt() {}

    public static final int T_TARTAN = 476;

    public static void paintTerrain(int[] sheet, int w, int cell) { MarshintinePumpkins.put(sheet, w, cell, T_TARTAN, tartan16()); }

    /** The sett, one thread colour for each of 16 threads (the same both ways, as a true tartan is). */
    static final int[][] SETT = {
            {118, 28, 70}, {118, 28, 70}, {118, 28, 70}, {196, 62, 120}, {196, 62, 120}, {240, 150, 190}, {196, 62, 120}, {196, 62, 120},
            {150, 40, 92}, {150, 40, 92}, {236, 222, 228}, {196, 62, 120}, {196, 62, 120}, {196, 62, 120}, {84, 22, 54}, {196, 62, 120}};

    static int[] tartan16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int[] warp = SETT[x], weft = SETT[y];
            boolean up = Math.floorMod(x - y, 4) < 2;   /* a 2/2 twill: the warp shows for two picks, then the weft */
            double r = 0.65 * (up ? warp[0] : weft[0]) + 0.35 * (warp[0] + weft[0]) / 2.0;
            double g = 0.65 * (up ? warp[1] : weft[1]) + 0.35 * (warp[1] + weft[1]) / 2.0;
            double b = 0.65 * (up ? warp[2] : weft[2]) + 0.35 * (warp[2] + weft[2]) / 2.0;
            double k = up ? 1.03 : 0.95;
            t[y * 16 + x] = 0xFF000000 | (c(r * k) << 16) | (c(g * k) << 8) | c(b * k);
        }
        return t;
    }
    static int c(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
}
