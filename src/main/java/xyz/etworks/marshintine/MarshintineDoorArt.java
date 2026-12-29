package xyz.etworks.marshintine;

/**
 * v0.1.205 the Timber Door's own faces. It used to wear the slate door's riveted iron, so it looked like a metal door.
 * Now it is oak: four upright boards with dark seams and a little grain, two cross rails and a brace on the lower
 * half, a four-pane window in the upper half, iron strap hinges on the left and a ring handle on the right. Painted in
 * memory into terrain tiles 474 (upper half) and 475 (lower half); the atlas files are never written.
 */
public final class MarshintineDoorArt {
    private MarshintineDoorArt() {}

    public static final int T_TOP = 474, T_BOTTOM = 475;

    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_TOP, half(true));
        MarshintinePumpkins.put(sheet, w, cell, T_BOTTOM, half(false));
    }

    static int rgb(double r, double g, double b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }
    static int clamp(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    /** One half of the door, 16 x 16, ARGB. */
    static int[] half(boolean top) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int board = x / 4, bx = x % 4;
            long hsh = (x * 73856093L) ^ ((y + (top ? 0 : 16)) * 19349663L) ^ (board * 83492791L);
            double grain = ((hsh >>> 7) & 15) / 15.0;
            double streak = Math.sin((y + (top ? 0 : 16)) * 0.9 + board * 1.7) * 0.5 + 0.5;
            double k = 0.90 + board % 2 * 0.06 + grain * 0.07 + streak * 0.05;
            double r = 150 * k, g = 104 * k, b = 62 * k;
            if (bx == 0) { r *= 0.62; g *= 0.60; b *= 0.58; }            /* the seam between boards */
            else if (bx == 1) { r *= 1.08; g *= 1.07; b *= 1.05; }       /* each board catches the light on its left */
            if (x == 0 || x == 15) { r *= 0.70; g *= 0.68; b *= 0.66; }  /* the edges of the door */
            t[y * 16 + x] = rgb(r, g, b);
        }
        if (top) {
            for (int y = 2; y <= 9; y++) for (int x = 3; x <= 12; x++) {   /* the window: a dark frame, four panes */
                boolean frame = x == 3 || x == 12 || y == 2 || y == 9 || x == 7 || x == 8 || y == 5 || y == 6;
                if (frame) { t[y * 16 + x] = rgb(92, 62, 36); continue; }
                double sheen = (x - 3 + (9 - y)) % 5 == 0 ? 1.18 : 1.0;
                t[y * 16 + x] = rgb(150 * sheen, 178 * sheen, 190 * sheen);
            }
            rail(t, 12, 13);
        } else {
            rail(t, 1, 2);
            rail(t, 12, 13);
            for (int i = 0; i < 10; i++) {                                 /* the brace, rising from hinge side to latch side */
                int x = 2 + i, y = 11 - i;
                if (y < 3 || y > 11) continue;
                for (int d = 0; d < 2; d++) { int yy = y + d; if (yy <= 11) t[yy * 16 + x] = rgb(d == 0 ? 168 : 112, d == 0 ? 118 : 76, d == 0 ? 72 : 44); }
            }
            t[7 * 16 + 12] = rgb(46, 46, 50); t[7 * 16 + 13] = rgb(70, 70, 76); t[8 * 16 + 12] = rgb(84, 84, 90); t[8 * 16 + 13] = rgb(40, 40, 44);   /* ring handle */
            t[6 * 16 + 12] = rgb(60, 60, 66); t[9 * 16 + 12] = rgb(36, 36, 40);
        }
        for (int hy : top ? new int[]{3} : new int[]{12}) {               /* the strap hinge */
            for (int x = 0; x <= 5; x++) for (int d = 0; d < 2; d++) t[(hy + d) * 16 + x] = rgb(d == 0 ? 74 : 44, d == 0 ? 74 : 44, d == 0 ? 80 : 48);
            t[hy * 16 + 4] = rgb(120, 120, 126);
        }
        return t;
    }

    /** A cross rail over the boards, lit on top and shaded under. */
    static void rail(int[] t, int y0, int y1) {
        for (int x = 1; x <= 14; x++) {
            t[y0 * 16 + x] = rgb(172, 122, 74);
            t[y1 * 16 + x] = rgb(118, 80, 46);
        }
    }
}
