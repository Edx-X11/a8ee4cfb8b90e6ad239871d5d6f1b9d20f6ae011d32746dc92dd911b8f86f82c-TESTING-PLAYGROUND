package xyz.etworks.marshintine;

/**
 * v0.1.206 Polish: one look for every block. The terrain sheet's own pictures are painted at 64 pixels a side, but
 * about three hundred faces added since v0.1.13 are painted in memory at 16 and were blown up four times, so they
 * showed hard square steps beside the finer art. Before the sheet goes to the graphics card, each face that is
 * nothing but 4x4 squares is redrawn: two passes of Scale2x (EPX) smooth its diagonals and curves while keeping every
 * colour and every hard edge, then a soft two-octave grain gives its surfaces some texture. Cut-out edges stay
 * crisp and see-through pixels stay see-through. Faces with real detail, and pictures from resource packs (applied
 * afterwards), are left exactly as they are. Switch it off with {@code video.hdTiles=false}.
 */
public final class MarshintineHdTiles {
    private MarshintineHdTiles() {}

    /** How many faces the last pass redrew. */
    public static int lastCount = 0;

    /** Redraws, in place, every blocky face of a terrain sheet {@code w} wide (16 faces across). */
    public static int enhance(int[] px, int w, int h) {
        lastCount = 0;
        if (!GameOptions.hdTiles) return 0;
        int cell = w / 16;
        if (cell < 32 || cell % 16 != 0) return 0;
        int rows = h / cell, k = cell / 16;
        int[] src = new int[256];
        for (int ty = 0; ty < rows; ty++) for (int tx = 0; tx < 16; tx++) {
            int x0 = tx * cell, y0 = ty * cell;
            if (!blocky(px, w, x0, y0, cell, k)) continue;
            boolean any = false;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { int c = px[(y0 + y * k) * w + x0 + x * k]; src[y * 16 + x] = c; if ((c >>> 24) != 0) any = true; }
            if (!any) continue;
            int[] up = src; int n = 16;
            while (n < cell) { up = scale2x(up, n); n *= 2; }
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
                int c = up[(y * n / cell) * n + (x * n / cell)];
                px[(y0 + y) * w + x0 + x] = grain(c, tx * cell + x, ty * cell + y);
            }
            lastCount++;
        }
        return lastCount;
    }

    /** True when the face is made only of k x k squares of one colour (a 16-pixel picture blown up). */
    static boolean blocky(int[] px, int w, int x0, int y0, int cell, int k) {
        if (k < 2) return false;
        for (int y = 0; y < cell; y++) {
            int row = (y0 + y) * w, srow = (y0 + (y / k) * k) * w;
            for (int x = 0; x < cell; x++) if (px[row + x0 + x] != px[srow + x0 + (x / k) * k]) return false;
        }
        return true;
    }

    /** Scale2x (EPX): doubles an n x n picture, rounding corners where two neighbours agree, adding no new colours. */
    static int[] scale2x(int[] a, int n) {
        int[] o = new int[n * n * 4];
        int m = n * 2;
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int p = a[y * n + x];
            int A = a[Math.max(0, y - 1) * n + x], B = a[y * n + Math.min(n - 1, x + 1)], C = a[y * n + Math.max(0, x - 1)], D = a[Math.min(n - 1, y + 1) * n + x];
            int e0 = p, e1 = p, e2 = p, e3 = p;
            if (C != B && A != D) {
                if (C == A) e0 = A;
                if (A == B) e1 = B;
                if (D == C) e2 = C;
                if (B == D) e3 = B;
            }
            o[(2 * y) * m + 2 * x] = e0; o[(2 * y) * m + 2 * x + 1] = e1;
            o[(2 * y + 1) * m + 2 * x] = e2; o[(2 * y + 1) * m + 2 * x + 1] = e3;
        }
        return o;
    }

    /** A soft grain: a fine and a coarser value noise, about four percent each way. Alpha is untouched. */
    static int grain(int c, int x, int y) {
        int a = c >>> 24;
        if (a == 0) return c;
        double g = (noise(x, y, 1) - 0.5) * 0.05 + (noise(x >> 2, y >> 2, 2) - 0.5) * 0.04;
        int r = clamp(((c >> 16) & 255) * (1 + g)), gr = clamp(((c >> 8) & 255) * (1 + g)), b = clamp((c & 255) * (1 + g));
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }
    static double noise(int x, int y, int s) {
        int h = x * 73856093 ^ y * 19349663 ^ s * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return (h & 1023) / 1023.0;
    }
    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
}
