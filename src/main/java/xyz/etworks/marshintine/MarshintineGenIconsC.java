package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;
import static xyz.etworks.marshintine.MarshintineGenIconsA.*;

/** Clean-room 16x16 item icons (part 3, ids 74..102 plus internal state ids). */
public final class MarshintineGenIconsC {
    private MarshintineGenIconsC() {}

    static MarshintinePixelCanvas ingot(int hi, int mid, int lo, int edge, int shine) {
        MarshintinePixelCanvas c = blank();
        c.hline(3, 7, 11, hi);
        c.hline(4, 6, 12, hi);
        c.hline(5, 5, 13, hi); c.set(13, 5, mid); c.set(5, 5, mid);
        c.rect(4, 6, 13, 9, mid);
        c.hline(6, 5, 12, hi); c.vline(4, 6, 9, hi); c.vline(13, 6, 9, lo);
        c.hline(10, 5, 12, lo); c.hline(11, 6, 11, edge);
        c.set(7, 7, shine); c.set(8, 7, shine); c.set(9, 7, shine);
        c.set(7, 8, lo); c.set(8, 8, lo); c.set(9, 8, lo);
        c.set(12, 7, lo); c.set(6, 9, mid);
        return c;
    }

    static MarshintinePixelCanvas berry(MarshintinePixelCanvas c, int cx, int cy) {
        c.ellipse(cx, cy, 2, 2, rgb(150, 36, 78));
        c.ellipse(cx, cy, 1, 1, rgb(226, 78, 118));
        c.set(cx - 1, cy - 1, rgb(255, 152, 184)); c.set(cx - 1, cy, rgb(242, 108, 146));
        c.set(cx + 1, cy + 1, rgb(110, 26, 60)); c.set(cx, cy + 1, rgb(180, 50, 92));
        return c;
    }

    public static MarshintinePixelCanvas icon(int id) {
        MarshintinePixelCanvas c;
        switch (id) {
            case 6: { // loch water (internal fluid)
                c = blank();
                c.rect(2, 5, 13, 11, WATER_D); c.set(2, 5, 0); c.set(13, 5, 0); c.set(2, 11, 0); c.set(13, 11, 0);
                c.rect(3, 6, 12, 10, WATER);
                c.hline(6, 4, 11, WATER_L); c.hline(7, 4, 6, WATER_L); c.hline(7, 9, 11, WATER_D);
                c.set(5, 8, WATER_XL); c.set(6, 8, WATER_XL); c.set(10, 8, WATER_L); c.set(9, 9, WATER_D);
                c.ellipse(8, 2, 1, 1, WATER_L); c.set(8, 1, WATER_XL); c.set(9, 3, WATER_D);
                return c;
            }
            case 31: return MarshintineGenIconsA.icon(29);
            case 36: return MarshintineGenDecor.timberDoorIcon();
            case 37: return MarshintineGenIconsA.icon(34);
            case 74: { // highland longbow
                c = blank();
                int[][] arc = {{11, 1}, {10, 2}, {8, 3}, {7, 4}, {6, 5}, {5, 6}, {4, 7}, {4, 8}, {5, 9}, {6, 10}, {7, 11}, {8, 12}, {10, 13}, {11, 14}};
                for (int[] p : arc) {
                    c.set(p[0], p[1], WOOD); c.set(p[0] - 1, p[1], WOOD_L);
                    if (p[1] >= 4 && p[1] <= 11) c.set(p[0] + 1, p[1], WOOD_D);
                }
                for (int y = 2; y <= 13; y++) c.set(10, y, rgb(238, 230, 214));
                c.set(11, 1, WOOD_XL); c.set(11, 14, WOOD_XL); c.set(10, 1, GOLD_L); c.set(10, 14, GOLD_L);
                c.set(4, 7, GOLD); c.set(4, 8, GOLD); c.set(5, 7, GOLD_D); c.set(5, 8, GOLD_D); c.set(3, 7, GOLD_L); c.set(3, 8, GOLD_L);
                return c;
            }
            case 75: { // rose arrows
                c = blank();
                for (int i = 0; i <= 9; i++) {
                    int x = 3 + i, y = 13 - i;
                    c.set(x, y, WOOD_L); c.set(x + 1, y, WOOD); c.set(x, y + 1, WOOD_D);
                }
                c.set(13, 2, ROSE_XL); c.set(14, 2, ROSE_L); c.set(13, 3, ROSE_L); c.set(14, 3, ROSE);
                c.set(13, 1, ROSE_L); c.set(12, 2, ROSE_L); c.set(12, 3, ROSE); c.set(12, 4, ROSE_D); c.set(14, 4, ROSE_D);
                c.set(3, 11, ROSE_L); c.set(2, 10, ROSE_L); c.set(2, 11, ROSE); c.set(1, 10, ROSE); c.set(1, 11, ROSE_D);
                c.set(3, 12, ROSE); c.set(2, 13, ROSE_D); c.set(1, 13, ROSE); c.set(3, 13, ROSE_D); c.set(2, 12, ROSE_L);
                return c;
            }
            case 76: return MarshintineGenIconsB.bucket(false);
            case 77: return MarshintineGenIconsB.bucket(true);
            case 78: { // wayfinder compass
                c = blank();
                c.ellipse(7, 8, 6, 6, GOLD_D); c.ellipse(7, 8, 5, 5, GOLD); c.ellipse(7, 8, 4, 4, GOLD_L);
                c.ellipse(7, 8, 3, 3, rgb(242, 234, 216));
                c.set(7, 5, ROSE_D); c.set(7, 11, ROSE_D); c.set(4, 8, ROSE_D); c.set(10, 8, ROSE_D);
                c.set(5, 6, ROSE_L); c.set(9, 10, ROSE_L); c.set(9, 6, ROSE_L); c.set(5, 10, ROSE_L);
                c.line(5, 10, 10, 5, ROSE); c.set(9, 6, ROSE_L); c.set(10, 5, ROSE_XL); c.set(11, 4, ROSE_L);
                c.set(5, 10, IRON_D); c.set(4, 11, IRON); c.set(7, 8, GOLD_XL); c.set(8, 8, GOLD_D);
                c.set(7, 1, GOLD_L); c.set(8, 1, GOLD); c.set(7, 0, GOLD_L); c.set(8, 0, GOLD);
                c.set(2, 4, GOLD_XL); c.set(13, 12, GOLD_D);
                return c;
            }
            case 79: { // highland shears
                c = blank();
                for (int i = 0; i <= 6; i++) {
                    int x = 7 + i, y = 10 - i;
                    c.set(x, y, IRON_L); c.set(x + 1, y, IRON);
                    if (i >= 2) c.set(x, y - 1, IRON_XL);
                }
                for (int i = 0; i <= 6; i++) {
                    int x = 8 + i, y = 11 - (int) Math.round(i * 3 / 6.0);
                    c.set(x, y, IRON_L); c.set(x, y + 1, IRON_D);
                    if (i >= 2) c.set(x + 1, y, IRON);
                }
                c.set(13, 4, IRON_XL); c.set(14, 5, IRON_XL); c.set(14, 8, IRON_XL);
                c.set(6, 10, IRON_XL); c.set(7, 10, IRON_XL); c.set(7, 11, IRON_D); c.set(8, 10, IRON);
                c.set(6, 11, ROSE_D); c.set(5, 12, ROSE_D); c.set(4, 13, ROSE_D); c.set(5, 12, ROSE);
                c.frame(0, 12, 3, 15, ROSE_D); c.set(1, 13, ROSE); c.set(2, 14, ROSE); c.set(0, 13, ROSE_L);
                c.set(8, 11, ROSE_D); c.set(7, 12, ROSE_D); c.set(6, 13, ROSE_D);
                c.frame(4, 13, 6, 15, ROSE_D); c.set(5, 14, ROSE);
                return c;
            }
            case 80: { // rose quartz clock
                c = blank();
                c.ellipse(7, 8, 6, 6, GOLD_D); c.ellipse(7, 8, 5, 5, GOLD); c.ellipse(7, 8, 4, 4, ROSE_L);
                c.ellipse(7, 8, 3, 3, rgb(255, 240, 247));
                for (int[] p : new int[][]{{7, 5}, {7, 11}, {4, 8}, {10, 8}}) c.set(p[0], p[1], ROSE);
                c.set(5, 6, ROSE_L); c.set(9, 10, ROSE_L); c.set(9, 6, ROSE_L); c.set(5, 10, ROSE_L);
                c.vline(7, 6, 8, ROSE_D); c.hline(8, 7, 9, ROSE_D); c.set(7, 8, GOLD_XL);
                c.set(7, 0, GOLD_L); c.set(8, 0, GOLD); c.set(7, 1, GOLD); c.set(8, 1, GOLD_L);
                sparkle(c, 2, 3, ROSE_XL);
                return c;
            }
            case 81: { // rose spyglass
                c = blank();
                for (int i = 0; i <= 9; i++) {
                    int x = 4 + i, y = 12 - i;
                    boolean band = (i == 3 || i == 6);
                    c.set(x, y - 1, band ? ROSE_L : GOLD_L); c.set(x, y, band ? ROSE : GOLD); c.set(x, y + 1, band ? ROSE_D : GOLD_D);
                }
                c.set(3, 11, ROSE_L); c.set(3, 12, ROSE); c.set(3, 13, ROSE_D); c.set(2, 13, ROSE); c.set(4, 14, GOLD_D);
                c.set(13, 1, GOLD_XL); c.set(14, 2, ROSE_L); c.set(14, 3, ROSE); c.set(13, 4, ROSE_D); c.set(14, 4, GOLD_D);
                c.set(14, 1, WATER_XL); sparkle(c, 2, 6, ROSE_XL);
                return c;
            }
            case 82: return MarshintineGenDecor.lantern();
            case 83: case 84: { // deep cobalt / amethyst ore
                c = card(STONE_XL, STONE, STONE_D, rgb(60, 64, 78));
                boolean cob = id == 83;
                int hi = cob ? COB_L : AMY_L, m = cob ? COB : AMY, lo = cob ? COB_D : AMY_D, xl = cob ? COB_XL : AMY_XL;
                c.set(5, 6, hi); c.set(6, 6, m); c.set(5, 7, m); c.set(6, 7, lo); c.set(4, 6, m); c.set(6, 5, xl); c.set(7, 6, lo);
                c.set(9, 9, hi); c.set(10, 9, m); c.set(9, 10, m); c.set(10, 10, lo); c.set(9, 8, xl); c.set(8, 9, m); c.set(11, 9, lo);
                c.set(10, 4, hi); c.set(11, 4, m); c.set(10, 5, lo); c.set(11, 5, m);
                c.set(4, 10, m); c.set(5, 10, hi); c.set(4, 11, lo); c.set(5, 11, m);
                return c;
            }
            case 85: return ingot(COB_XL, COB, COB_D, rgb(18, 36, 100), rgb(238, 248, 255));
            case 86: { // highland amethyst
                c = blank();
                int[][] rows = {{3, 6, 9}, {4, 5, 10}, {5, 4, 11}, {6, 4, 11}, {7, 4, 11}, {8, 4, 11}, {9, 4, 11}, {10, 5, 10}, {11, 6, 9}};
                for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                    int col = (x <= 6) ? AMY_L : ((x >= 10) ? AMY : ((x == 7 || x == 8) ? AMY_XL : AMY));
                    if (r[0] <= 4 || x == r[1] || x == r[2]) col = (x <= 7) ? AMY_L : AMY_D;
                    c.set(x, r[0], col);
                }
                c.line(5, 5, 7, 10, AMY_D); c.line(8, 4, 9, 9, AMY_L);
                c.set(6, 5, AMY_XL); c.set(7, 4, AMY_XL); c.set(5, 6, AMY_XL); c.set(10, 10, AMY_D);
                sparkle(c, 12, 3, AMY_XL); sparkle(c, 3, 9, AMY_L);
                return c;
            }
            case 87: return ingot(rgb(255, 224, 206), rgb(242, 160, 136), rgb(186, 92, 98), rgb(112, 48, 60), rgb(255, 248, 240));
            case 88: return MarshintineGenDecor.tinkerTop();
            case 89: { // cobalt vein hammer
                c = tool(4, COB_XL, COB, COB_D);
                c.set(12, 2, COB_XL); c.set(9, 4, COB_XL); c.set(8, 5, COB_L);
                sparkle(c, 2, 4, COB_XL); c.set(6, 10, COB_L); c.set(7, 10, COB);
                return c;
            }
            case 90: { // amethyst excavator
                c = tool(4, AMY_XL, AMY, AMY_D);
                c.set(14, 3, AMY_XL); c.set(14, 4, AMY_L); c.set(14, 5, AMY); c.set(14, 6, AMY_D);
                c.set(12, 1, AMY_XL); c.set(13, 1, AMY_L); c.set(11, 1, AMY_L);
                c.set(8, 4, AMY_XL); c.set(10, 5, AMY_L);
                sparkle(c, 2, 4, AMY_XL);
                return c;
            }
            case 91: { // rose gold cleaver
                c = blank();
                for (int i = 0; i <= 4; i++) { int x = 3 + i, y = 13 - i; c.set(x, y, WOOD); c.set(x + 1, y, WOOD_L); c.set(x, y + 1, WOOD_D); }
                int hi = rgb(255, 224, 204), mid = rgb(242, 158, 136), lo = rgb(190, 96, 100), edge = rgb(120, 52, 64), bright = rgb(255, 248, 240);
                int[][] rows = {{2, 9, 12}, {3, 7, 14}, {4, 6, 14}, {5, 6, 14}, {6, 6, 14}, {7, 6, 13}, {8, 7, 12}, {9, 8, 10}};
                for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                    int col = mid;
                    if (x == r[2]) col = (r[0] >= 3 && r[0] <= 6) ? bright : hi;
                    else if (x == r[1]) col = lo;
                    if (r[0] == 2) col = hi;
                    if (r[0] == 9) col = edge;
                    c.set(x, r[0], col);
                }
                c.vline(8, 4, 8, lo); c.set(9, 6, edge); c.set(9, 5, hi); c.set(10, 4, hi); c.set(7, 4, hi);
                c.set(4, 13, WOOD_XL);
                sparkle(c, 12, 3, bright);
                return c;
            }
            case 92: { // infernal loot bag
                c = blank();
                c.ellipse(7, 10, 4, 4, rgb(66, 32, 60)); c.rect(4, 8, 11, 13, rgb(66, 32, 60));
                c.ellipse(7, 10, 3, 3, rgb(102, 44, 82)); c.rect(5, 9, 10, 12, rgb(102, 44, 82));
                c.ellipse(7, 9, 2, 2, rgb(138, 60, 104)); c.set(6, 8, rgb(180, 96, 138));
                c.ellipse(7, 4, 3, 2, rgb(102, 44, 82)); c.rect(5, 5, 10, 7, rgb(82, 36, 68)); c.ellipse(7, 3, 2, 1, rgb(66, 32, 60));
                c.hline(6, 5, 10, GOLD); c.set(5, 6, GOLD_D); c.set(10, 6, GOLD_D); c.set(7, 7, GOLD_L); c.set(8, 7, GOLD_L);
                c.set(7, 10, rgb(255, 122, 72)); c.set(8, 10, rgb(255, 172, 92)); c.set(7, 11, rgb(224, 74, 58)); c.set(8, 11, rgb(255, 122, 72));
                c.set(7, 9, rgb(255, 208, 122)); c.set(8, 9, rgb(255, 142, 72));
                c.set(3, 13, rgb(50, 24, 46)); c.set(12, 11, rgb(50, 24, 46)); c.set(11, 8, rgb(50, 24, 46));
                return c;
            }
            case 93: { // rose gold charm
                c = blank();
                int[] chainL = {2, 1, 3, 2, 4, 2, 5, 3, 6, 3};
                int[] chainR = {12, 1, 11, 2, 10, 2, 9, 3, 8, 3};
                for (int i = 0; i < chainL.length; i += 2) c.set(chainL[i], chainL[i + 1], (i & 2) == 0 ? GOLD_L : GOLD);
                for (int i = 0; i < chainR.length; i += 2) c.set(chainR[i], chainR[i + 1], (i & 2) == 0 ? GOLD_L : GOLD);
                c.set(7, 4, GOLD_L); c.set(8, 4, GOLD_L); c.set(7, 5, GOLD_D); c.set(8, 5, GOLD_D);
                c.ellipse(7, 9, 4, 4, rgb(190, 96, 100)); c.ellipse(7, 9, 3, 3, rgb(242, 160, 136));
                c.ellipse(7, 9, 2, 2, ROSE); c.set(7, 9, ROSE_XL); c.set(6, 8, ROSE_L); c.set(8, 10, ROSE_D); c.set(10, 7, rgb(255, 224, 206));
                sparkle(c, 12, 9, GOLD_XL); sparkle(c, 2, 8, ROSE_L); c.set(11, 12, ROSE_L); c.set(3, 11, GOLD_L);
                return c;
            }
            case 94: { // lush cave moss
                c = blank();
                c.ellipse(7, 10, 5, 3, rgb(38, 82, 50)); c.ellipse(7, 10, 4, 2, rgb(58, 116, 64)); c.ellipse(6, 9, 3, 2, rgb(82, 144, 80));
                c.set(5, 8, rgb(118, 178, 102)); c.set(6, 8, rgb(138, 196, 112)); c.set(4, 9, rgb(104, 164, 92));
                c.set(8, 9, rgb(98, 160, 90)); c.set(9, 10, rgb(46, 98, 56)); c.set(10, 11, rgb(36, 80, 48)); c.set(4, 12, rgb(36, 80, 48));
                c.set(3, 11, rgb(96, 100, 106)); c.set(11, 9, rgb(110, 114, 122)); c.set(12, 11, rgb(84, 88, 96)); c.set(12, 10, rgb(132, 136, 144));
                c.set(5, 13, rgb(70, 132, 70)); c.set(8, 13, rgb(62, 122, 68)); c.set(10, 13, rgb(50, 108, 60));
                c.set(7, 7, rgb(108, 168, 96)); c.set(6, 11, rgb(72, 134, 72));
                return c;
            }
            case 95: return MarshintineGenDecor.glowLichen();
            case 96: { // sulfur stone
                c = card(rgb(146, 126, 106), rgb(108, 94, 78), rgb(84, 72, 60), rgb(56, 48, 42));
                c.set(5, 6, GOLD); c.set(6, 6, GOLD_L); c.set(6, 5, GOLD_XL); c.set(7, 6, GOLD); c.set(6, 7, GOLD_D);
                c.set(9, 9, GOLD_L); c.set(10, 9, GOLD); c.set(9, 10, GOLD); c.set(10, 8, GOLD_XL); c.set(8, 9, GOLD_D);
                c.set(4, 10, GOLD_L); c.set(10, 5, GOLD); c.set(8, 11, GOLD_D); c.set(4, 5, rgb(208, 176, 64)); c.set(11, 11, GOLD_L);
                return c;
            }
            case 97: { // cherry blossom leaves
                c = blank();
                c.ellipse(7, 8, 5, 4, ROSE_D); c.ellipse(7, 8, 4, 3, ROSE); c.ellipse(6, 7, 3, 2, ROSE_L);
                c.ellipse(10, 10, 2, 2, ROSE); c.ellipse(4, 10, 2, 1, ROSE_D);
                c.set(5, 6, ROSE_XL); c.set(6, 5, ROSE_XL); c.set(7, 5, ROSE_XL); c.set(7, 6, ROSE_XL); c.set(9, 7, ROSE_L); c.set(8, 7, ROSE_XL);
                c.set(9, 11, ROSE_D); c.set(11, 9, ROSE_D); c.set(5, 11, ROSE_D);
                sparkle(c, 4, 6, ROSE_XL); sparkle(c, 11, 6, ROSE_XL); c.set(8, 12, ROSE_L);
                c.set(3, 9, LEAF); c.set(4, 8, LEAF_L); c.set(12, 8, LEAF); c.set(11, 9, LEAF_D); c.set(8, 13, WOOD_D);
                return c;
            }
            case 98: { // highland gravel
                c = blank();
                c.ellipse(7, 11, 6, 3, rgb(70, 66, 72));
                MarshintineGenIconsB.pebble(c, 4, 10, 2, 2, STONE, STONE_L, STONE_D);
                MarshintineGenIconsB.pebble(c, 9, 9, 2, 2, rgb(140, 132, 124), rgb(184, 176, 166), rgb(100, 92, 86));
                MarshintineGenIconsB.pebble(c, 12, 12, 1, 1, STONE_L, STONE_XL, STONE_D);
                MarshintineGenIconsB.pebble(c, 6, 12, 2, 1, rgb(120, 112, 108), rgb(160, 152, 144), rgb(86, 78, 76));
                MarshintineGenIconsB.pebble(c, 10, 12, 2, 1, STONE, STONE_L, STONE_D);
                MarshintineGenIconsB.pebble(c, 7, 7, 1, 1, STONE_L, STONE_XL, STONE);
                MarshintineGenIconsB.pebble(c, 12, 8, 1, 1, rgb(110, 116, 130), rgb(154, 160, 174), rgb(76, 82, 96));
                c.set(3, 13, rgb(54, 50, 58)); c.set(8, 14, rgb(54, 50, 58)); c.set(11, 14, rgb(54, 50, 58)); c.set(2, 8, rgb(120, 112, 108));
                return c;
            }
            case 99: return MarshintineGenDecor.sugarReeds();
            case 100: return MarshintineGenDecor.heatherFern();
            case 101: return MarshintineGenDecor.berryBush();
            case 102: { // sweet roseberries
                c = blank();
                c.ellipse(7, 4, 3, 1, LEAF); c.ellipse(10, 5, 2, 1, LEAF_L);
                c.set(5, 3, LEAF_L); c.set(6, 3, LEAF_XL); c.set(8, 3, LEAF_L); c.set(9, 4, LEAF_L); c.set(11, 5, LEAF_XL);
                c.set(6, 4, LEAF_D); c.set(12, 4, LEAF_D); c.set(7, 5, WOOD_D); c.set(8, 5, WOOD); c.set(9, 5, WOOD_D);
                berry(c, 5, 9); berry(c, 10, 9); berry(c, 7, 12);
                c.set(4, 7, LEAF_D); c.set(11, 7, LEAF_D); c.set(12, 6, LEAF);
                sparkle(c, 3, 5, ROSE_XL); sparkle(c, 13, 6, ROSE_L);
                return c;
            }
            case 42: { // quicksand swirl
                c = blank();
                int lo = rgb(158, 126, 62), mid = rgb(214, 182, 100), hi = rgb(242, 220, 146), xl = rgb(255, 244, 196);
                c.ellipse(7, 11, 6, 3, lo); c.ellipse(7, 10, 5, 2, mid); c.ellipse(6, 10, 3, 1, hi);
                c.ellipse(7, 7, 4, 2, lo); c.ellipse(7, 6, 3, 1, mid); c.ellipse(6, 6, 2, 1, hi);
                c.set(5, 5, xl); c.set(6, 5, xl);
                c.line(4, 9, 10, 9, hi); c.line(3, 12, 11, 12, lo);
                c.set(8, 8, mid); c.set(9, 8, lo); c.set(10, 7, mid); c.set(3, 8, mid);
                c.set(13, 10, lo); c.set(2, 11, lo); c.set(11, 4, hi); c.set(4, 4, mid); c.set(12, 5, lo);
                return c;
            }
            case 48: return MarshintineGenDecor.corundum();
            case 49: return MarshintineGenDecor.crystalLamp();
            default: return null;
        }
    }
}
