package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;

/**
 * Clean-room 16x16 GUI widget art on the 16x16 GUI atlas grid:
 * row 0 cols 0..9 block-break crack overlays; row 1: hearts (cols 0..2), armor (4),
 * air bubble (6), hunger (9); row 2: hotbar slots (cols 0..8) and selector frame (9).
 */
public final class MarshintineGenGui {
    private MarshintineGenGui() {}

    public static MarshintinePixelCanvas widget(int col, int row) {
        if (row == 0 && col >= 0 && col <= 9) return crack(col);
        if (row == 1) {
            if (col == 0) return heart(0);
            if (col == 1) return heart(1);
            if (col == 2) return heart(2);
            if (col == 4) return armor();
            if (col == 6) return bubble();
            if (col == 9) return hunger();
        }
        if (row == 2 && col >= 0 && col <= 8) return hotbarSlot(col);
        if (row == 2 && col == 9) return selector();
        return null;
    }

    /** Heart mask rows: y -> left-half x range [x0, x1] (mirrored horizontally). */
    private static final int[][] HEART_ROWS = {{2, 3, 6}, {3, 2, 7}, {4, 2, 7}, {5, 2, 7}, {6, 2, 7}, {7, 3, 7}, {8, 4, 7}, {9, 5, 7}, {10, 6, 7}, {11, 7, 7}};

    public static MarshintinePixelCanvas heart(int state) {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        boolean[][] mask = new boolean[16][16];
        for (int[] r : HEART_ROWS) for (int x = r[1]; x <= r[2]; x++) { mask[r[0]][x] = true; mask[r[0]][15 - x] = true; }
        for (int y = 1; y <= 12; y++) for (int x = 1; x <= 14; x++) {
            if (!mask[y][x]) continue;
            boolean edge = !mask[y - 1][x] || !mask[y + 1][x] || !mask[y][x - 1] || !mask[y][x + 1];
            int col;
            if (edge) col = rgb(58, 22, 44);
            else if (state == 0) {
                col = rgb(68, 50, 74);
                if (y <= 4 && x >= 4 && x <= 6) col = rgb(94, 72, 100);
                if (y >= 8 && x >= 9) col = rgb(54, 38, 60);
            } else {
                boolean rightEmpty = state == 1 && x >= 8;
                if (rightEmpty) {
                    col = rgb(68, 50, 74);
                    if (y <= 4 && x <= 10 && x >= 9) col = rgb(94, 72, 100);
                    if (y >= 8) col = rgb(54, 38, 60);
                } else {
                    col = rgb(240, 104, 168);
                    if (y <= 4 && x <= 6 && x >= 3) col = rgb(255, 176, 214);
                    if (x == 4 && y == 3) col = rgb(255, 230, 242);
                    if (y >= 8 && x >= 8) col = rgb(198, 66, 122);
                    if (y >= 10) col = rgb(178, 52, 106);
                    if (x >= 10 && y >= 6) col = rgb(214, 82, 140);
                }
            }
            c.set(x, y, col);
        }
        return c;
    }

    public static MarshintinePixelCanvas armor() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[][] rows = {
            {3, 4, 6}, {3, 9, 11},
            {4, 3, 7}, {4, 8, 12},
            {5, 2, 5}, {5, 10, 13},
            {6, 2, 5}, {6, 10, 13},
            {7, 3, 5}, {7, 10, 12},
            {8, 3, 12},
            {9, 3, 12},
            {10, 4, 11},
            {11, 4, 11},
            {12, 5, 10},
            {13, 5, 10}
        };
        boolean[][] m = new boolean[16][16];
        for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) m[r[0]][x] = true;
        // close the neck line and fill the torso
        for (int y = 8; y <= 13; y++) for (int x = 3; x <= 12; x++) m[y][x] = true;
        for (int y = 13; y <= 13; y++) for (int x = 5; x <= 10; x++) m[y][x] = true;
        for (int y = 3; y <= 12; y++) for (int x = 1; x <= 14; x++) {
            if (!m[y][x]) continue;
            boolean edge = !m[y - 1][x] || !m[y + 1][x] || !m[y][x - 1] || !m[y][x + 1];
            int col;
            if (edge) col = rgb(40, 48, 68);
            else if (y <= 4 && x <= 5) col = rgb(226, 232, 242);
            else if (y >= 11 || (x >= 10 && y >= 8)) col = rgb(96, 104, 124);
            else col = rgb(150, 158, 178);
            if (!edge && ((x == 7 || x == 8) && y >= 5)) col = (y <= 8) ? rgb(104, 112, 132) : rgb(86, 94, 114);
            if (!edge && y == 7 && (x == 5 || x == 10)) col = rgb(214, 222, 236);
            c.set(x, y, col);
        }
        // collar notch cut
        for (int y = 3; y <= 4; y++) for (int x = 6; x <= 9; x++) c.set(x, y, 0);
        c.set(6, 5, 0); c.set(9, 5, 0);
        return c;
    }

    public static MarshintinePixelCanvas bubble() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.ellipse(7, 8, 5, 5, rgb(62, 140, 198));
        c.ellipse(7, 8, 4, 4, rgb(116, 196, 238));
        c.ellipse(7, 8, 3, 3, rgb(168, 226, 250));
        c.ellipse(6, 7, 2, 2, rgb(226, 246, 255));
        c.set(5, 6, rgb(255, 255, 255)); c.set(6, 5, rgb(255, 255, 255)); c.set(5, 5, rgb(240, 252, 255));
        c.set(9, 11, rgb(96, 176, 226)); c.set(10, 10, rgb(84, 160, 214)); c.set(11, 7, rgb(200, 238, 252));
        c.set(10, 5, rgb(200, 238, 252)); c.set(12, 8, rgb(80, 156, 212));
        c.set(4, 10, rgb(80, 156, 212)); c.set(8, 3, rgb(200, 238, 252));
        return c;
    }

    public static MarshintinePixelCanvas hunger() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // bone handle
        for (int i = 0; i <= 3; i++) { c.set(10 + i, 10 + i, rgb(240, 230, 208)); c.set(11 + i, 10 + i, rgb(214, 200, 176)); }
        c.set(13, 13, rgb(252, 246, 232)); c.set(14, 13, rgb(240, 230, 208)); c.set(14, 12, rgb(240, 230, 208));
        c.set(13, 14, rgb(240, 230, 208)); c.set(14, 14, rgb(214, 200, 176)); c.set(12, 14, rgb(200, 186, 162));
        // roast meat
        c.ellipse(6, 7, 4, 4, rgb(116, 62, 36));
        c.ellipse(6, 7, 3, 3, rgb(176, 102, 56));
        c.ellipse(5, 6, 2, 2, rgb(212, 142, 84));
        c.set(4, 5, rgb(246, 196, 132)); c.set(5, 5, rgb(240, 180, 116)); c.set(4, 6, rgb(236, 170, 104));
        c.set(8, 10, rgb(116, 62, 36)); c.set(9, 9, rgb(140, 80, 44)); c.set(2, 8, rgb(96, 50, 30)); c.set(7, 4, rgb(140, 80, 44));
        c.set(3, 7, rgb(150, 84, 48));
        return c;
    }

    public static MarshintinePixelCanvas hotbarSlot(int index) {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int border = rgb(38, 30, 52), panel = rgb(48, 40, 66), inner = rgb(40, 32, 58);
        c.rect(1, 0, 14, 15, border); c.rect(0, 1, 15, 14, border);
        c.rect(1, 1, 14, 14, panel);
        c.rect(2, 2, 13, 13, inner);
        // top-left highlight bevel / bottom-right shadow bevel
        c.hline(0, 1, 14, rgb(88, 74, 112)); c.vline(0, 1, 14, rgb(80, 66, 104));
        c.hline(15, 1, 14, rgb(28, 20, 42)); c.vline(15, 1, 14, rgb(32, 24, 46));
        c.hline(1, 1, 14, rgb(70, 58, 94)); c.vline(1, 1, 14, rgb(64, 52, 88));
        c.hline(14, 1, 14, rgb(30, 22, 46)); c.vline(14, 1, 14, rgb(34, 26, 50));
        c.hline(2, 2, 13, rgb(24, 18, 38)); c.vline(2, 2, 13, rgb(24, 18, 38));
        c.hline(13, 2, 13, rgb(66, 54, 88)); c.vline(13, 2, 13, rgb(60, 48, 82));
        // subtle pixel noise in the recessed panel
        for (int y = 3; y <= 12; y += 2) for (int x = 3 + ((y + (index & 1)) & 1); x <= 12; x += 3) {
            c.set(x, y, (hash(x, y, 880 + index) > 128) ? rgb(44, 36, 62) : rgb(36, 28, 52));
        }
        for (int[] p : new int[][]{{0, 0}, {15, 0}, {0, 15}, {15, 15}}) c.set(p[0], p[1], 0);
        return c;
    }

    public static MarshintinePixelCanvas selector() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int pink = rgb(246, 116, 178), pinkL = rgb(255, 190, 220), pinkD = rgb(192, 70, 132), glow = rgb(255, 232, 244);
        c.rect(1, 0, 14, 15, pink); c.rect(0, 1, 15, 14, pink);
        c.rect(2, 2, 13, 13, 0);
        c.hline(0, 2, 13, glow); c.vline(0, 2, 13, glow);
        c.hline(15, 2, 13, pinkD); c.vline(15, 2, 13, pinkD);
        c.hline(1, 2, 13, pinkL); c.vline(1, 2, 13, pinkL);
        c.hline(14, 2, 13, pinkD); c.vline(14, 2, 13, pinkD);
        c.set(1, 0, glow); c.set(14, 0, glow); c.set(0, 1, glow); c.set(15, 1, pinkL);
        c.set(15, 14, pinkD); c.set(14, 15, pinkD); c.set(1, 15, pink); c.set(0, 14, pinkD);
        return c;
    }

    /** Transparent-background crack stage sprite (stage 0..9) for the GUI atlas row 0. */
    public static MarshintinePixelCanvas crack(int stage) {
        MarshintinePixelCanvas src = MarshintineGenDecor.crackOverlay(Math.max(0, Math.min(9, stage)));
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int v = src.get(x, y);
            if ((v & 0xFFFFFF) == 0xFFFFFF) continue;
            c.set(x, y, v | 0xFF000000);
        }
        return c;
    }
}
