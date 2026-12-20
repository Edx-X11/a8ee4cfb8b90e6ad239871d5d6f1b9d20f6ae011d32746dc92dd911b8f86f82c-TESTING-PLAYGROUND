package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;
import static xyz.etworks.marshintine.MarshintineGenIconsA.*;

/** Clean-room 16x16 item icons (part 2, ids 41..73). */
public final class MarshintineGenIconsB {
    private MarshintineGenIconsB() {}

    static void copyRows(MarshintinePixelCanvas dst, MarshintinePixelCanvas src, int maxY) {
        for (int y = 0; y <= maxY && y < 16; y++) for (int x = 0; x < 16; x++) {
            int v = src.get(x, y);
            if ((v >>> 24) != 0) dst.set(x, y, v);
        }
    }

    static MarshintinePixelCanvas pebble(MarshintinePixelCanvas c, int cx, int cy, int rx, int ry, int base, int hi, int lo) {
        c.ellipse(cx, cy, rx, ry, lo);
        c.ellipse(cx - (rx > 0 ? 1 : 0), cy - (ry > 0 ? 1 : 0), Math.max(0, rx - 1), Math.max(0, ry - 1), base);
        c.set(cx - rx + 1, cy - ry + 1, hi);
        return c;
    }

    static MarshintinePixelCanvas bucket(boolean water) {
        MarshintinePixelCanvas c = blank();
        if (!water) {
            int[][] arc = {{4, 3}, {5, 2}, {6, 1}, {7, 1}, {8, 1}, {9, 1}, {10, 2}, {11, 3}};
            for (int[] p : arc) c.set(p[0], p[1], (p[1] == 1) ? IRON_XL : IRON_L);
        } else {
            c.ellipse(8, 2, 1, 2, WATER); c.set(7, 1, WATER_XL); c.set(8, 1, WATER_L); c.set(9, 2, WATER_D); c.set(8, 3, WATER_D);
        }
        int rimY = water ? 5 : 4;
        for (int y = rimY + 2; y <= 14; y++) {
            int inset = (y - (rimY + 2)) * 2 / 8;
            int x0 = 3 + inset, x1 = 12 - inset;
            c.hline(y, x0, x1, IRON);
            c.set(x0, y, (y < 10) ? IRON_L : IRON);
            c.set(x1, y, IRON_D);
            c.set(x0 + 1, y, IRON_L);
        }
        c.hline(10, 4, 11, IRON_D); c.hline(11, 4, 11, IRON_L);
        c.hline(14, 5, 10, IRON_D);
        c.rect(2, rimY, 13, rimY + 1, IRON_L);
        c.hline(rimY, 2, 13, IRON_XL); c.hline(rimY + 1, 2, 13, IRON_D);
        c.set(2, rimY + 1, IRON); c.set(13, rimY + 1, IRON_D);
        if (water) {
            c.hline(rimY, 4, 11, WATER_L); c.hline(rimY + 1, 4, 11, WATER);
            c.set(5, rimY, WATER_XL); c.set(6, rimY, WATER_XL); c.set(9, rimY + 1, WATER_D); c.set(10, rimY, WATER_L);
            c.set(3, rimY + 5, WATER_L); c.set(12, rimY + 7, WATER_D);
        } else {
            c.hline(rimY, 4, 11, IRON_D); c.set(4, rimY + 1, IRON); c.set(11, rimY + 1, IRON_D);
            c.set(3, rimY + 5, IRON_XL); c.set(6, rimY + 8, IRON_XL); c.set(9, rimY + 11, IRON_XL);
        }
        return c;
    }

    static MarshintinePixelCanvas gate(boolean open) {
        MarshintinePixelCanvas c = blank();
        for (int x : new int[]{2, 12}) {
            c.rect(x, 2, x + 1, 14, WOOD);
            c.vline(x, 2, 14, WOOD_L); c.vline(x + 1, 2, 14, WOOD_D); c.hline(2, x, x + 1, WOOD_XL);
        }
        if (!open) {
            for (int y : new int[]{5, 9}) {
                c.rect(4, y, 11, y + 1, WOOD); c.hline(y, 4, 11, WOOD_L); c.hline(y + 1, 4, 11, WOOD_D);
            }
            c.line(5, 9, 10, 6, WOOD); c.line(5, 10, 10, 7, WOOD_D);
            c.set(8, 7, WOOD_XL);
        } else {
            c.rect(4, 3, 9, 4, WOOD); c.hline(3, 4, 9, WOOD_L); c.hline(4, 4, 9, WOOD_D);
            c.rect(4, 11, 9, 12, WOOD); c.hline(11, 4, 9, WOOD_L); c.hline(12, 4, 9, WOOD_D);
            c.line(4, 5, 9, 10, WOOD_D); c.line(5, 5, 10, 10, WOOD_L);
            c.rect(10, 4, 11, 10, WOOD); c.vline(10, 4, 10, WOOD_L); c.vline(11, 4, 10, WOOD_D);
            c.vline(13, 5, 11, WOOD_D); c.set(13, 5, WOOD_XL);
        }
        return c;
    }

    public static MarshintinePixelCanvas icon(int id) {
        MarshintinePixelCanvas c;
        switch (id) {
            case 41: { // highland backpack
                c = blank();
                c.rect(4, 5, 11, 13, rgb(138, 98, 60)); c.rect(3, 6, 12, 12, rgb(138, 98, 60));
                c.vline(12, 6, 12, rgb(92, 62, 40)); c.hline(13, 4, 11, rgb(78, 52, 34));
                c.hline(4, 7, 8, rgb(92, 62, 40));
                c.rect(3, 5, 12, 8, rgb(168, 124, 78)); c.hline(5, 3, 12, rgb(202, 160, 110)); c.hline(8, 3, 12, rgb(98, 66, 42));
                c.vline(4, 5, 12, rgb(92, 62, 40)); c.vline(11, 5, 12, rgb(92, 62, 40));
                c.rect(7, 8, 8, 9, GOLD); c.set(7, 8, GOLD_L); c.set(8, 9, GOLD_D);
                c.rect(5, 10, 10, 12, rgb(122, 86, 54)); c.hline(10, 5, 10, rgb(160, 118, 74)); c.hline(12, 5, 10, rgb(86, 58, 36));
                c.set(5, 6, rgb(216, 176, 128)); c.set(4, 9, GOLD_L); c.set(11, 9, GOLD_D);
                return c;
            }
            case 43: { // log turner (peavey hook)
                c = blank();
                for (int i = 0; i <= 8; i++) {
                    int x = 2 + i, y = 14 - i;
                    c.set(x, y, WOOD); c.set(x + 1, y, WOOD_L); c.set(x, y + 1, WOOD_D);
                }
                c.rect(9, 5, 11, 6, IRON); c.hline(5, 9, 11, IRON_L); c.hline(6, 9, 11, IRON_D);
                int[][] hook = {{12, 4}, {13, 4}, {14, 5}, {14, 6}, {14, 7}, {14, 8}, {13, 9}, {13, 10}, {12, 11}, {11, 12}};
                for (int[] p : hook) { c.set(p[0], p[1], IRON_L); c.set(p[0] + 1, p[1], IRON); if (p[0] + 1 < 16 && p[1] + 1 < 16) c.set(p[0] + 1, p[1] + 1, IRON_D); }
                c.set(11, 12, IRON_XL); c.set(10, 12, IRON_L); c.set(12, 5, IRON_XL); c.set(5, 11, WOOD_XL);
                return c;
            }
            case 44: return MarshintineGenDecor.ironGrate();
            case 45: { // timber post
                c = blank();
                c.rect(5, 1, 10, 14, WOOD); c.vline(5, 1, 14, WOOD_L); c.vline(10, 1, 14, WOOD_D);
                c.vline(6, 1, 14, WOOD_XL); c.hline(1, 5, 10, WOOD_XL); c.hline(2, 5, 10, WOOD_L);
                c.hline(14, 5, 10, WOOD_D); c.hline(13, 6, 10, rgb(112, 76, 46));
                c.set(8, 4, WOOD_D); c.set(7, 7, WOOD_D); c.set(9, 9, WOOD_D); c.set(6, 11, WOOD_D); c.set(8, 12, WOOD_D);
                c.set(7, 5, WOOD_XL); c.set(8, 10, WOOD_L);
                return c;
            }
            case 46: { // loch trout
                c = blank();
                for (int y = 4; y <= 11; y++) c.set(1, y, WATER_D);
                for (int y = 5; y <= 10; y++) c.set(2, y, WATER);
                for (int y = 6; y <= 9; y++) c.set(3, y, WATER_D);
                c.set(2, 6, WATER_L); c.set(2, 9, WATER);
                c.ellipse(7, 8, 4, 3, WATER_D); c.ellipse(7, 8, 4, 2, WATER);
                c.ellipse(8, 9, 3, 1, rgb(224, 240, 250)); c.ellipse(7, 7, 4, 1, rgb(62, 112, 172));
                c.set(5, 8, ROSE_L); c.set(6, 8, ROSE); c.set(7, 8, ROSE_L); c.set(8, 8, ROSE);
                c.set(5, 7, WATER_D); c.set(8, 6, WATER_D); c.set(10, 8, WATER_D); c.set(6, 5, WATER_D);
                c.set(6, 4, rgb(62, 112, 172)); c.set(7, 4, WATER_D); c.set(8, 4, WATER_D);
                c.set(10, 7, rgb(22, 26, 40)); c.set(10, 6, rgb(240, 248, 255));
                c.set(12, 9, WATER_D); c.set(11, 9, WATER_D);
                c.set(7, 10, WATER_D); c.set(8, 11, WATER_D); c.set(8, 10, WATER);
                return c;
            }
            case 47: { // highland roast
                c = blank();
                c.line(11, 6, 14, 4, rgb(246, 236, 214)); c.set(13, 3, rgb(255, 250, 236)); c.set(14, 3, rgb(246, 236, 214)); c.set(12, 5, rgb(206, 190, 164));
                c.ellipse(7, 8, 5, 3, rgb(116, 62, 36)); c.ellipse(7, 8, 4, 2, rgb(168, 96, 52)); c.ellipse(6, 7, 3, 1, rgb(206, 134, 78));
                c.set(5, 7, rgb(242, 196, 132)); c.set(6, 6, rgb(238, 182, 114)); c.set(7, 7, rgb(222, 152, 90));
                c.set(4, 9, rgb(116, 62, 36)); c.set(6, 10, rgb(116, 62, 36)); c.set(9, 9, rgb(116, 62, 36)); c.set(10, 8, rgb(98, 50, 30)); c.set(8, 10, rgb(140, 76, 42));
                c.set(9, 5, LEAF); c.set(10, 5, LEAF_L); c.set(9, 4, LEAF_L); c.set(10, 4, LEAF_XL); c.set(8, 5, LEAF_D);
                c.set(4, 4, rgb(238, 228, 234)); c.set(5, 3, rgb(238, 228, 234)); c.set(6, 2, rgb(214, 204, 214)); c.set(3, 3, rgb(214, 204, 214));
                return c;
            }
            case 50: { // bottled cloud
                c = blank();
                c.rect(6, 1, 9, 2, WOOD); c.hline(1, 6, 9, WOOD_L); c.set(9, 2, WOOD_D); c.set(6, 2, WOOD_D);
                c.rect(5, 3, 10, 3, rgb(196, 222, 236)); c.set(5, 3, rgb(242, 250, 255)); c.set(10, 3, rgb(140, 176, 204));
                c.rect(6, 4, 9, 5, rgb(222, 240, 250)); c.vline(6, 4, 5, rgb(244, 252, 255)); c.vline(9, 4, 5, rgb(160, 196, 220));
                c.rect(4, 6, 11, 13, rgb(206, 230, 244)); c.set(4, 13, 0); c.set(11, 13, 0); c.set(3, 8, rgb(206, 230, 244)); c.set(12, 8, rgb(206, 230, 244));
                c.rect(5, 7, 10, 13, rgb(228, 242, 252)); c.set(4, 13, rgb(164, 196, 220)); c.set(11, 13, rgb(164, 196, 220));
                c.rect(5, 14, 10, 14, rgb(164, 196, 220)); c.vline(3, 9, 12, rgb(164, 196, 220)); c.vline(12, 9, 12, rgb(150, 184, 210));
                c.ellipse(7, 10, 2, 2, rgb(255, 255, 255)); c.ellipse(9, 10, 2, 1, rgb(255, 255, 255)); c.rect(6, 11, 10, 12, rgb(242, 248, 254));
                c.set(6, 9, rgb(252, 253, 255)); c.set(5, 11, rgb(214, 232, 246)); c.set(10, 12, rgb(206, 224, 242));
                c.set(5, 7, rgb(255, 255, 255)); c.set(5, 8, rgb(246, 252, 255)); c.set(6, 6, rgb(255, 255, 255));
                return c;
            }
            case 51: { // sky cloud
                c = blank();
                int w = rgb(255, 255, 255), l = rgb(228, 238, 252), s = rgb(190, 212, 238);
                c.ellipse(5, 9, 3, 2, w); c.ellipse(8, 7, 3, 3, w); c.ellipse(11, 9, 3, 2, w); c.ellipse(8, 10, 5, 2, w);
                c.rect(3, 10, 13, 11, w);
                c.hline(12, 4, 12, l); c.set(13, 11, l); c.set(3, 11, l);
                c.set(12, 11, s); c.set(13, 10, l); c.set(7, 12, l); c.set(9, 12, l); c.set(5, 12, l);
                c.set(7, 5, w); c.set(6, 6, l); c.set(11, 8, l); c.set(4, 9, l);
                return c;
            }
            case 52: { // timber vertical slab
                c = blank();
                c.rect(4, 1, 11, 14, WOOD); c.vline(4, 1, 14, WOOD_L); c.vline(5, 1, 14, WOOD_XL); c.vline(11, 1, 14, WOOD_D);
                c.hline(1, 4, 11, WOOD_XL); c.hline(14, 4, 11, WOOD_D);
                c.vline(8, 2, 13, WOOD_D);
                c.set(6, 4, WOOD_D); c.set(9, 6, WOOD_D); c.set(6, 9, WOOD_D); c.set(9, 11, WOOD_D); c.set(7, 12, WOOD_XL);
                return c;
            }
            case 53: { // timber stairs
                c = blank();
                int[][] steps = {{2, 10, 5}, {6, 6, 9}, {10, 2, 13}};
                for (int[] s : steps) {
                    int x0 = s[0], y0 = s[1], x1 = s[2];
                    c.rect(x0, y0, x1, 14, WOOD);
                    c.hline(y0, x0, x1, WOOD_XL); c.vline(x0, y0, 14, WOOD_L); c.vline(x1, y0, 14, WOOD_D);
                    c.hline(14, x0, x1, WOOD_D);
                    for (int y = y0 + 4; y < 14; y += 4) c.hline(y, x0 + 1, x1 - 1, WOOD_D);
                    c.set(x0 + 2, y0 + 2, WOOD_XL); c.set(x1 - 1, y0 + 3, rgb(112, 76, 46));
                }
                return c;
            }
            case 54: { // tiny potato
                c = blank();
                c.ellipse(7, 10, 4, 3, rgb(128, 88, 46)); c.ellipse(7, 10, 3, 2, rgb(176, 128, 70)); c.ellipse(6, 9, 2, 1, rgb(212, 166, 98));
                c.set(4, 9, rgb(206, 160, 94)); c.set(10, 11, rgb(110, 74, 40)); c.set(10, 12, rgb(110, 74, 40)); c.set(5, 12, rgb(118, 80, 44));
                c.set(6, 10, rgb(104, 70, 38)); c.set(9, 9, rgb(104, 70, 38)); c.set(8, 11, rgb(104, 70, 38));
                c.vline(8, 6, 7, LEAF); c.set(8, 5, LEAF_L); c.set(7, 5, LEAF_L); c.set(9, 4, LEAF_XL); c.set(7, 4, LEAF_L);
                c.set(10, 5, LEAF); c.set(6, 5, LEAF_D); c.set(8, 4, LEAF_XL); c.set(9, 3, LEAF_XL); c.set(7, 3, LEAF);
                c.set(3, 11, DIRT); c.set(11, 12, DIRT_D); c.set(12, 10, DIRT);
                return c;
            }
            case 55: { // iron rod breaker
                c = blank();
                handle(c);
                c.rect(7, 2, 14, 7, IRON);
                c.hline(2, 7, 14, IRON_L); c.vline(7, 2, 7, IRON_L); c.hline(7, 7, 14, IRON_D); c.vline(14, 2, 7, IRON_D);
                c.vline(10, 2, 6, IRON_D); c.vline(11, 2, 6, IRON_L);
                c.set(8, 3, IRON_XL); c.set(9, 3, IRON_XL); c.set(12, 4, IRON_XL); c.set(13, 5, IRON_XL); c.set(9, 5, IRON_D);
                c.set(7, 2, IRON_XL); c.set(13, 6, IRON_D);
                return c;
            }
            case 56: { // rose pickarang
                c = tool(0, ROSE_XL, ROSE, ROSE_D);
                c.set(6, 10, GOLD); c.set(7, 10, GOLD_L); c.set(7, 11, GOLD_D); c.set(5, 11, GOLD);
                c.set(3, 5, GOLD_L); c.set(14, 6, GOLD_L);
                sparkle(c, 12, 10, ROSE_XL); sparkle(c, 3, 2, ROSE_L);
                return c;
            }
            case 57: { // gravisand
                c = blank();
                int[] rows = {14, 1, 14, 13, 2, 13, 12, 2, 13, 11, 3, 11, 10, 4, 10, 9, 5, 9, 8, 6, 8, 7, 7, 8};
                int light = rgb(238, 210, 158), mid = rgb(214, 180, 124), dark = rgb(176, 138, 86), lo = rgb(136, 100, 62);
                for (int r = 0; r + 2 < rows.length; r += 3) {
                    int y = rows[r], x0 = rows[r + 1], x1 = rows[r + 2];
                    for (int x = x0; x <= x1; x++) {
                        int col = (y <= 9 && x <= (x0 + x1) / 2) ? light : ((x == x1 || y >= 13) ? dark : mid);
                        if (y == 14) col = lo;
                        c.set(x, y, col);
                    }
                }
                c.set(6, 11, light); c.set(7, 9, light); c.set(4, 13, dark); c.set(9, 11, dark); c.set(8, 12, lo);
                return c;
            }
            case 58: return MarshintineGenDecor.stoneLamp();
            case 59: { // hollow timber log
                c = blank();
                c.rect(2, 4, 10, 12, rgb(84, 58, 40)); c.hline(4, 2, 10, rgb(120, 88, 60)); c.hline(12, 2, 10, rgb(58, 40, 28));
                c.rect(1, 6, 2, 10, rgb(70, 48, 34));
                for (int[] p : new int[][]{{3, 6}, {5, 8}, {7, 6}, {9, 10}, {4, 10}, {8, 7}, {6, 11}, {3, 9}}) c.set(p[0], p[1], rgb(58, 40, 28));
                for (int[] p : new int[][]{{4, 5}, {6, 5}, {8, 5}, {4, 8}, {7, 9}, {9, 6}}) c.set(p[0], p[1], rgb(142, 106, 72));
                c.ellipse(10, 8, 3, 4, rgb(112, 80, 54)); c.ellipse(10, 8, 2, 3, rgb(190, 150, 100)); c.ellipse(10, 8, 1, 2, rgb(44, 30, 34));
                c.set(9, 6, rgb(226, 196, 146)); c.set(11, 10, rgb(132, 96, 62)); c.set(12, 7, rgb(140, 104, 70));
                return c;
            }
            case 60: return MarshintineGenDecor.jukeboxSide();
            case 61: { // timber stool
                c = blank();
                c.rect(3, 9, 4, 14, WOOD); c.vline(3, 9, 14, WOOD_L); c.vline(4, 9, 14, WOOD_D);
                c.rect(11, 9, 12, 14, WOOD_D); c.vline(11, 9, 14, WOOD); c.vline(12, 9, 14, rgb(66, 44, 28));
                c.rect(5, 12, 10, 12, WOOD_D); c.hline(11, 5, 10, WOOD);
                c.rect(2, 5, 13, 8, WOOD); c.hline(5, 2, 13, WOOD_XL); c.vline(2, 5, 8, WOOD_L); c.vline(13, 5, 8, WOOD_D); c.hline(8, 2, 13, WOOD_D);
                c.hline(7, 3, 12, WOOD_L); c.set(5, 6, WOOD_D); c.set(9, 6, WOOD_D); c.set(11, 7, WOOD_D);
                return c;
            }
            case 62: return MarshintineGenDecor.paperLantern();
            case 63: { // golden thatch sheaf
                c = blank();
                int hi = rgb(244, 208, 124), m = rgb(216, 174, 88), d = rgb(178, 134, 62), lo = rgb(138, 98, 44);
                c.rect(4, 2, 11, 13, m); c.rect(3, 4, 12, 11, m);
                for (int y = 2; y <= 13; y++) {
                    c.set(4, y, hi); c.set(7, y, d); c.set(10, y, hi); c.set(2 + 2, y, m);
                }
                for (int x = 4; x <= 11; x += 2) { c.vline(x, 3, 13, hi); c.vline(x + 1, 3, 13, d); }
                c.vline(3, 5, 11, hi); c.vline(12, 5, 11, d);
                c.set(3, 3, hi); c.set(12, 3, m); c.set(4, 1, hi); c.set(7, 1, hi); c.set(11, 1, m);
                c.set(4, 14, m); c.set(6, 14, hi); c.set(9, 14, d); c.set(11, 14, lo);
                c.rect(3, 8, 12, 9, ROSE_D); c.hline(8, 3, 12, ROSE); c.hline(9, 3, 12, rgb(110, 36, 72));
                c.set(7, 8, ROSE_L); c.set(8, 9, ROSE_L); c.set(10, 8, ROSE_L);
                return c;
            }
            case 64: return MarshintineGenDecor.troughTop();
            case 65: { // timber slab
                c = blank();
                c.rect(1, 8, 14, 12, WOOD); c.hline(8, 1, 14, WOOD_XL); c.vline(1, 8, 12, WOOD_L); c.vline(14, 8, 12, WOOD_D);
                c.hline(12, 1, 14, WOOD_D); c.hline(10, 2, 14, WOOD_D);
                c.set(5, 9, WOOD_D); c.set(9, 9, WOOD_D); c.set(4, 11, WOOD_D); c.set(8, 8, WOOD_L); c.set(11, 8, WOOD_L); c.set(12, 10, WOOD_XL);
                c.rect(2, 13, 13, 13, rgb(58, 38, 26)); c.rect(3, 14, 12, 14, rgb(46, 30, 22));
                return c;
            }
            case 66: { // slate wall
                c = card(STONE_XL, STONE, STONE_D, rgb(56, 60, 74));
                c.hline(6, 3, 12, STONE_D); c.hline(9, 3, 12, STONE_D);
                c.vline(6, 3, 6, STONE_D); c.vline(9, 6, 9, STONE_D); c.vline(7, 9, 12, STONE_D);
                c.hline(5, 4, 5, STONE_XL); c.hline(8, 10, 11, STONE_L); c.hline(11, 4, 6, STONE_L);
                return c;
            }
            case 67: return MarshintineGenIconsA.icon(22);
            case 68: return gate(false);
            case 69: { // clear glass pane
                c = blank();
                int edge = rgb(212, 236, 246), hi = rgb(246, 253, 255), lo = rgb(162, 200, 220);
                c.rect(3, 3, 12, 13, lo); c.rect(4, 4, 11, 12, 0);
                c.hline(3, 3, 12, hi); c.vline(3, 3, 13, hi); c.hline(13, 3, 12, lo); c.vline(12, 3, 13, lo);
                c.set(2, 4, 0); c.set(13, 4, 0); c.set(4, 13, 0); c.set(11, 13, 0);
                c.set(5, 5, edge); c.set(6, 5, hi); c.set(5, 6, hi); c.set(7, 6, edge); c.set(6, 7, edge);
                c.set(9, 9, edge); c.set(10, 9, hi); c.set(10, 10, edge); c.set(9, 10, lo); c.set(8, 11, lo);
                return c;
            }
            case 70: return MarshintineGenDecor.ladder();
            case 71: return gate(true);
            case 72: { // highland campfire
                c = blank();
                MarshintinePixelCanvas f = MarshintineGenDecor.campfireFlame();
                copyRows(c, f, 10);
                c.rect(2, 11, 9, 12, WOOD); c.hline(11, 2, 9, WOOD_L); c.hline(12, 2, 9, WOOD_D);
                c.rect(6, 12, 13, 13, rgb(112, 78, 50)); c.hline(12, 6, 13, WOOD_L); c.hline(13, 6, 13, WOOD_D);
                c.set(2, 12, WOOD_XL); c.set(13, 13, rgb(66, 44, 28)); c.set(5, 13, rgb(66, 44, 28)); c.set(10, 12, WOOD_D);
                c.rect(4, 14, 11, 14, rgb(54, 36, 24));
                sparkle(c, 13, 4, GOLD_L); c.set(2, 5, GOLD); c.set(3, 3, ROSE_L); c.set(12, 2, GOLD);
                return c;
            }
            case 73: { // timber signpost
                c = blank();
                c.rect(7, 7, 8, 15, WOOD_D); c.vline(7, 7, 15, WOOD); c.vline(8, 7, 15, rgb(84, 56, 34));
                c.rect(1, 2, 14, 7, WOOD); c.hline(2, 1, 14, WOOD_XL); c.hline(7, 1, 14, WOOD_D);
                c.vline(1, 2, 7, WOOD_L); c.vline(14, 2, 7, WOOD_D); c.set(15, 5, 0);
                c.hline(4, 3, 10, WOOD_D); c.hline(5, 3, 7, WOOD_D); c.set(11, 4, ROSE_L); c.set(11, 5, ROSE_D); c.set(4, 5, WOOD_XL);
                c.set(2, 3, IRON_L); c.set(13, 3, IRON_L); c.set(2, 6, IRON_D); c.set(13, 6, IRON_D);
                return c;
            }
            default: return null;
        }
    }
}
