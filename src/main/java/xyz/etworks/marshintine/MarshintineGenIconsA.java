package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;

/**
 * Clean-room 16x16 logical-pixel item icons (part 1, ids 1..40) and shared icon drawing
 * helpers used by part 2. All art is original procedural pixel art drawn on transparent cells.
 */
public final class MarshintineGenIconsA {
    private MarshintineGenIconsA() {}

    static final int OUT = rgb(32, 24, 40);
    static final int WOOD_D = rgb(92, 62, 38), WOOD = rgb(146, 102, 62), WOOD_L = rgb(196, 150, 98), WOOD_XL = rgb(228, 190, 140);
    static final int STONE_D = rgb(78, 82, 96), STONE = rgb(122, 126, 140), STONE_L = rgb(172, 176, 190), STONE_XL = rgb(214, 218, 228);
    static final int ROSE_D = rgb(140, 40, 88), ROSE = rgb(222, 82, 132), ROSE_L = rgb(250, 148, 190), ROSE_XL = rgb(255, 214, 234);
    static final int GOLD_D = rgb(146, 100, 42), GOLD = rgb(222, 172, 78), GOLD_L = rgb(252, 224, 140), GOLD_XL = rgb(255, 246, 204);
    static final int IRON_D = rgb(52, 58, 74), IRON = rgb(104, 112, 132), IRON_L = rgb(174, 182, 200), IRON_XL = rgb(226, 232, 242);
    static final int COB_D = rgb(26, 54, 138), COB = rgb(54, 106, 212), COB_L = rgb(128, 182, 255), COB_XL = rgb(208, 232, 255);
    static final int AMY_D = rgb(82, 40, 142), AMY = rgb(134, 78, 206), AMY_L = rgb(202, 160, 250), AMY_XL = rgb(238, 220, 255);
    static final int LEAF_D = rgb(40, 96, 48), LEAF = rgb(70, 140, 62), LEAF_L = rgb(116, 184, 86), LEAF_XL = rgb(166, 220, 122);
    static final int WATER_D = rgb(46, 98, 160), WATER = rgb(88, 158, 218), WATER_L = rgb(164, 216, 248), WATER_XL = rgb(226, 246, 255);
    static final int DIRT_D = rgb(64, 42, 30), DIRT = rgb(104, 72, 50), DIRT_L = rgb(134, 98, 68), DIRT_XL = rgb(160, 122, 86);

    static MarshintinePixelCanvas blank() { return new MarshintinePixelCanvas(); }

    /** Rounded 12x12 block card with top-left bevel and bottom-right shade. */
    static MarshintinePixelCanvas card(int top, int mid, int lo, int edge) {
        MarshintinePixelCanvas c = blank();
        c.rect(2, 2, 13, 13, edge);
        c.rect(3, 3, 12, 12, mid);
        c.hline(3, 3, 12, top); c.vline(3, 3, 12, top);
        c.hline(12, 3, 12, lo); c.vline(12, 3, 12, lo);
        c.set(2, 2, 0); c.set(13, 2, 0); c.set(2, 13, 0); c.set(13, 13, 0);
        return c;
    }

    static void speckle(MarshintinePixelCanvas c, int a, int b, int seed, int count) {
        for (int i = 0; i < count; i++) {
            int x = 4 + (hash(i, seed, 9001) & 7), y = 4 + (hash(i, seed + 1, 9002) & 7);
            c.set(x, y, (i & 1) == 0 ? a : b);
        }
    }

    static void sparkle(MarshintinePixelCanvas c, int x, int y, int col) {
        c.set(x, y, col);
        if (x > 0) c.set(x - 1, y, col); if (x < 15) c.set(x + 1, y, col);
        if (y > 0) c.set(x, y - 1, col); if (y < 15) c.set(x, y + 1, col);
    }

    /** Diagonal wooden handle from bottom-left (3,13) upward-right. */
    static void handle(MarshintinePixelCanvas c) {
        for (int i = 0; i <= 9; i++) {
            int x = 3 + i, y = 13 - i;
            if (x > 14 || y < 0) break;
            c.set(x, y, WOOD); c.set(x + 1, y, WOOD_L); c.set(x, y + 1, WOOD_D);
        }
    }

    /**
     * Tool silhouettes: 0 = pickaxe, 1 = axe, 2 = shovel, 3 = sword, 4 = hammer.
     */
    static MarshintinePixelCanvas tool(int kind, int hi, int mid, int lo) {
        MarshintinePixelCanvas c = blank();
        handle(c);
        if (kind == 0) {
            int[][] chain = {{4, 5}, {5, 4}, {6, 3}, {7, 2}, {8, 2}, {9, 2}, {10, 3}, {11, 4}, {12, 5}, {13, 6}};
            for (int[] p : chain) { c.set(p[0], p[1], hi); c.set(p[0], p[1] + 1, mid); c.set(p[0], p[1] + 2, lo); }
            c.set(4, 6, mid); c.set(13, 7, mid); c.set(3, 6, lo); c.set(14, 7, lo);
            c.set(7, 2, hi); c.set(8, 2, hi);
        } else if (kind == 1) {
            int[][] rows = {{2, 8, 10}, {3, 7, 11}, {4, 6, 11}, {5, 5, 10}, {6, 5, 9}, {7, 6, 8}};
            for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                int col = (r[0] == 2 || (r[0] == 3 && x <= 9) || (r[0] == 5 && x <= 6)) ? hi : ((x == r[2] || r[0] >= 6) ? lo : mid);
                c.set(x, r[0], col);
            }
            c.set(5, 4, hi); c.set(6, 3, hi); c.set(5, 7, lo);
        } else if (kind == 2) {
            int[][] rows = {{2, 11, 12}, {3, 10, 13}, {4, 10, 13}, {5, 10, 13}, {6, 11, 12}};
            for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                int col;
                if (r[0] == 2) col = hi;
                else if (r[0] == 3) col = (x <= 11) ? hi : mid;
                else if (r[0] == 4) col = (x == 10) ? mid : ((x == 13) ? lo : ((x == 11) ? hi : mid));
                else if (r[0] == 5) col = (x == 10 || x == 11) ? lo : mid;
                else col = lo;
                c.set(x, r[0], col);
            }
            c.set(10, 6, WOOD_D); c.set(11, 6, WOOD);
        } else if (kind == 3) {
            for (int i = 0; i <= 7; i++) {
                int x = 6 + i, y = 10 - i;
                if (x > 14 || y < 1) break;
                c.set(x, y - 1, hi); c.set(x, y, mid); c.set(x - 1, y, lo);
            }
            c.set(13, 1, hi); c.set(14, 1, hi); c.set(14, 2, mid);
            for (int i = -2; i <= 2; i++) {
                c.set(7 + i, 9 + i, GOLD_L); c.set(8 + i, 9 + i, GOLD);
                if (i < 2) c.set(9 + i, 10 + i, GOLD_D);
            }
            c.set(3, 13, hi); c.set(2, 14, mid);
        } else {
            c.rect(7, 2, 13, 7, mid);
            c.hline(2, 7, 13, hi); c.vline(7, 2, 7, hi);
            c.hline(7, 7, 13, lo); c.vline(13, 2, 7, lo);
            c.vline(10, 2, 7, lo); c.set(11, 4, hi); c.set(8, 4, hi);
            c.set(13, 3, hi);
        }
        return c;
    }

    static MarshintinePixelCanvas apple(boolean baked) {
        MarshintinePixelCanvas c = blank();
        int d = baked ? GOLD_D : ROSE_D, m = baked ? rgb(196, 128, 56) : rgb(220, 76, 96), l = baked ? GOLD_L : rgb(250, 132, 150), xl = baked ? GOLD_XL : rgb(255, 204, 212);
        c.ellipse(7, 8, 4, 4, d);
        c.ellipse(7, 8, 3, 3, m);
        c.set(6, 5, m); c.set(9, 5, m); c.set(7, 4, m); c.set(8, 4, d);
        c.set(5, 11, d); c.set(10, 11, d); c.set(11, 9, d); c.set(4, 7, d);
        // top dimple + stem
        c.set(8, 4, WOOD_D); c.set(7, 3, WOOD); c.set(8, 3, WOOD_D); c.set(8, 2, WOOD);
        // leaf
        c.set(9, 2, LEAF); c.set(10, 2, LEAF_L); c.set(10, 1, LEAF_L); c.set(11, 1, LEAF_XL); c.set(9, 3, LEAF_D);
        // highlight & shade
        c.set(5, 6, xl); c.set(6, 6, l); c.set(5, 7, l); c.set(6, 7, xl);
        c.set(10, 10, d); c.set(9, 11, d); c.set(11, 8, d);
        if (baked) { c.set(6, 4, GOLD_XL); c.set(9, 4, GOLD_L); c.set(10, 6, GOLD_L); sparkle(c, 12, 4, GOLD_XL); sparkle(c, 3, 5, GOLD_L); }
        return c;
    }

    public static MarshintinePixelCanvas icon(int id) {
        MarshintinePixelCanvas c;
        switch (id) {
            case 1: { // grass block
                c = card(DIRT_XL, DIRT, DIRT_D, rgb(48, 32, 24));
                c.rect(3, 3, 12, 5, LEAF_L);
                c.hline(3, 3, 12, LEAF_XL);
                for (int x = 3; x <= 12; x += 2) c.set(x, 6, (x & 2) == 0 ? LEAF : LEAF_L);
                c.set(5, 7, LEAF); c.set(9, 7, LEAF_D); c.set(11, 6, LEAF_L);
                speckle(c, DIRT_XL, DIRT_D, 11, 5);
                return c;
            }
            case 2: { // valley soil
                c = card(DIRT_XL, DIRT, DIRT_D, rgb(48, 32, 24));
                speckle(c, DIRT_XL, DIRT_D, 21, 12);
                c.set(5, 5, rgb(158, 118, 82)); c.set(9, 10, rgb(72, 48, 34)); c.set(8, 6, DIRT_D);
                return c;
            }
            case 3: { // highland slate
                c = card(STONE_XL, STONE, STONE_D, rgb(60, 64, 78));
                c.hline(6, 4, 11, STONE_D); c.hline(7, 4, 8, STONE_L); c.hline(10, 6, 11, STONE_D);
                c.set(5, 8, STONE_L); c.set(9, 5, STONE_XL); c.set(10, 11, STONE_D);
                return c;
            }
            case 4: { // timber log
                c = card(rgb(150, 108, 72), rgb(100, 70, 48), rgb(78, 54, 36), rgb(54, 36, 26));
                for (int y = 4; y <= 11; y += 2) { c.set(5, y, rgb(70, 48, 32)); c.set(9, y + 1, rgb(70, 48, 32)); c.set(11, y, rgb(128, 90, 60)); }
                c.ellipse(7, 8, 2, 2, rgb(196, 156, 104)); c.ellipse(7, 8, 1, 1, rgb(150, 112, 70)); c.set(7, 7, rgb(118, 84, 54));
                return c;
            }
            case 5: { // valley leaves clump
                c = blank();
                c.ellipse(7, 8, 5, 4, LEAF_D); c.ellipse(8, 7, 4, 3, LEAF); c.ellipse(6, 6, 3, 2, LEAF_L);
                c.ellipse(10, 10, 2, 2, LEAF); c.ellipse(4, 10, 2, 1, LEAF);
                c.set(6, 5, LEAF_XL); c.set(7, 5, LEAF_XL); c.set(5, 8, LEAF_L); c.set(8, 8, LEAF_L);
                c.set(10, 11, LEAF_D); c.set(9, 11, LEAF_D); c.set(12, 9, LEAF_D); c.set(8, 4, LEAF_L);
                c.set(11, 6, LEAF_L); c.set(9, 6, LEAF_XL); c.set(4, 8, LEAF_D);
                return c;
            }
            case 7: { // rose crystal gem
                c = blank();
                int[][] rows = {{2, 7, 8}, {3, 6, 9}, {4, 5, 10}, {5, 4, 11}, {6, 4, 11}, {7, 4, 11}, {8, 4, 11}, {9, 4, 11}, {10, 5, 10}, {11, 6, 9}, {12, 7, 8}};
                for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                    int col = (x <= 6) ? ROSE_L : ((x >= 10) ? ROSE : ((x >= 7 && x <= 8) ? ROSE_XL : ROSE));
                    if (r[0] <= 3 || x == r[1] || x == r[2]) col = (x <= 7) ? ROSE_L : ROSE_D;
                    c.set(x, r[0], col);
                }
                c.line(5, 5, 7, 11, ROSE_D); c.line(8, 4, 9, 10, ROSE_L);
                c.set(6, 4, ROSE_XL); c.set(7, 3, ROSE_XL); c.set(5, 6, ROSE_XL); c.set(10, 9, ROSE_D);
                c.set(6, 11, ROSE_D); c.set(9, 11, ROSE_D);
                return c;
            }
            case 8: { // rose kiln
                c = card(STONE_XL, STONE, STONE_D, rgb(60, 62, 76));
                c.hline(6, 4, 11, STONE_D); c.hline(9, 4, 11, STONE_D);
                c.rect(5, 7, 10, 12, rgb(40, 30, 38)); c.rect(6, 6, 9, 12, rgb(40, 30, 38));
                c.rect(6, 10, 9, 12, rgb(240, 110, 72)); c.rect(7, 11, 8, 12, GOLD_L);
                c.set(7, 8, ROSE); c.set(8, 9, ROSE_L); c.set(6, 9, ROSE_D); c.set(9, 8, ROSE_D);
                return c;
            }
            case 9: return MarshintineGenDecor.roseFlower();
            case 10: return MarshintineGenDecor.planks();
            case 11: return MarshintineGenDecor.craftingTop();
            case 12: { // stick
                c = blank();
                for (int i = 0; i <= 9; i++) {
                    int x = 3 + i, y = 13 - i;
                    c.set(x, y, WOOD); c.set(x + 1, y, WOOD_L); c.set(x, y + 1, WOOD_D);
                }
                c.set(3, 13, WOOD_D); c.set(13, 3, WOOD_XL); c.set(12, 4, WOOD_L);
                c.set(8, 8, WOOD_D); c.set(6, 9, WOOD_XL);
                return c;
            }
            case 13: return MarshintineGenDecor.torch();
            case 14: return MarshintineGenDecor.chestSide();
            case 15: return tool(0, WOOD_XL, WOOD, WOOD_D);
            case 16: return tool(0, STONE_XL, STONE, STONE_D);
            case 17: return tool(0, ROSE_XL, ROSE, ROSE_D);
            case 18: return tool(1, STONE_XL, STONE, STONE_D);
            case 19: return tool(2, STONE_XL, STONE, STONE_D);
            case 20: return tool(3, STONE_XL, STONE, STONE_D);
            case 21: return MarshintineGenDecor.ladder();
            case 22: { // timber fence
                c = blank();
                for (int x : new int[]{3, 11}) {
                    c.rect(x, 2, x + 2, 14, WOOD);
                    c.vline(x, 2, 14, WOOD_L); c.vline(x + 2, 2, 14, WOOD_D); c.hline(2, x, x + 2, WOOD_XL);
                }
                for (int y : new int[]{5, 10}) {
                    c.rect(1, y, 14, y + 1, WOOD);
                    c.hline(y, 1, 14, WOOD_L); c.hline(y + 1, 1, 14, WOOD_D);
                    c.set(1, y, WOOD_XL); c.set(14, y + 1, WOOD_D);
                }
                c.set(6, 5, WOOD_XL); c.set(9, 10, WOOD_D);
                return c;
            }
            case 23: return MarshintineGenDecor.sapling();
            case 24: return apple(false);
            case 25: { // smooth stone
                c = card(STONE_XL, STONE_L, STONE, STONE_D);
                c.rect(4, 4, 11, 11, STONE_L); c.hline(4, 4, 11, STONE_XL); c.vline(4, 4, 11, STONE_XL); c.hline(11, 4, 11, STONE); c.vline(11, 4, 11, STONE);
                c.set(10, 5, STONE_XL); c.set(5, 10, STONE);
                return c;
            }
            case 26: return MarshintineGenTiles.glass();
            case 27: { // charcoal
                c = blank();
                int[] k = {rgb(38, 34, 46), rgb(52, 48, 62), rgb(70, 66, 84)};
                c.ellipse(5, 9, 3, 3, k[0]); c.ellipse(10, 8, 3, 3, k[0]); c.ellipse(8, 11, 3, 2, k[0]);
                c.ellipse(5, 8, 2, 2, k[1]); c.ellipse(10, 7, 2, 2, k[1]); c.ellipse(8, 11, 2, 1, k[1]);
                c.set(4, 7, k[2]); c.set(5, 7, k[2]); c.set(9, 6, k[2]); c.set(10, 6, k[2]); c.set(7, 11, k[2]);
                c.set(7, 6, k[0]); c.set(11, 10, k[0]); c.set(3, 11, k[0]);
                return c;
            }
            case 28: return apple(true);
            case 29: { // highland bed side view
                c = blank();
                c.rect(0, 3, 1, 14, WOOD); c.vline(0, 3, 14, WOOD_L); c.vline(1, 3, 14, WOOD_D); c.hline(3, 0, 2, WOOD_XL);
                c.rect(1, 10, 14, 12, WOOD); c.hline(10, 1, 14, WOOD_L); c.hline(12, 1, 14, WOOD_D);
                c.rect(2, 6, 10, 9, ROSE); c.hline(6, 2, 10, ROSE_L); c.hline(9, 2, 10, ROSE_D); c.vline(10, 6, 9, ROSE_D);
                c.set(4, 8, ROSE_L); c.set(7, 7, ROSE_XL); c.set(8, 8, ROSE_L);
                c.rect(11, 5, 14, 9, rgb(226, 216, 228)); c.hline(5, 11, 14, rgb(250, 246, 252)); c.hline(9, 11, 14, rgb(192, 180, 198));
                c.rect(2, 13, 3, 14, WOOD_D); c.rect(12, 13, 13, 14, WOOD_D);
                return c;
            }
            case 30: { // heather wool tuft
                c = blank();
                int[] p = {rgb(150, 128, 186), rgb(178, 158, 212), rgb(202, 186, 234), rgb(226, 214, 248)};
                c.ellipse(5, 8, 3, 3, p[0]); c.ellipse(9, 7, 4, 4, p[0]); c.ellipse(11, 10, 2, 2, p[0]);
                c.ellipse(5, 8, 2, 2, p[1]); c.ellipse(9, 7, 3, 3, p[1]); c.ellipse(11, 10, 1, 1, p[1]);
                c.ellipse(8, 6, 2, 2, p[2]); c.set(4, 7, p[2]); c.set(5, 6, p[3]); c.set(8, 5, p[3]); c.set(9, 5, p[3]);
                c.line(6, 9, 8, 10, p[0]); c.line(8, 10, 10, 9, p[0]); c.set(7, 8, p[2]); c.set(10, 11, p[0]);
                return c;
            }
            case 32: { // highland snow
                c = card(rgb(255, 255, 255), rgb(236, 244, 252), rgb(202, 220, 242), rgb(140, 168, 202));
                c.set(5, 5, rgb(255, 255, 255)); c.set(6, 5, WATER_XL); c.set(9, 8, rgb(255, 255, 255)); c.set(10, 9, WATER_XL);
                c.set(6, 10, rgb(255, 255, 255)); c.set(11, 5, WATER_XL); c.set(4, 8, WATER_XL);
                return c;
            }
            case 33: return MarshintineGenDecor.timberDoorIcon();
            case 34: { // highland lever
                c = blank();
                c.rect(3, 10, 12, 13, STONE); c.hline(10, 3, 12, STONE_L); c.hline(13, 3, 12, STONE_D);
                c.set(2, 11, STONE_L); c.set(13, 11, STONE_D); c.set(3, 9, STONE_L); c.set(12, 9, STONE_D);
                c.vline(9, 9, 13, STONE_D); c.set(5, 12, STONE_D); c.set(7, 12, STONE_XL);
                for (int i = 0; i < 7; i++) { int x = 8 - i, y = 9 - i; c.set(x, y, IRON); c.set(x + 1, y, IRON_L); }
                c.set(2, 3, ROSE_L); c.set(1, 3, ROSE); c.set(2, 2, ROSE_XL); c.set(3, 3, ROSE); c.set(2, 4, ROSE_D); c.set(1, 2, ROSE_L); c.set(1, 4, ROSE_D); c.set(3, 4, ROSE_D);
                return c;
            }
            case 35: { // rose dust pile
                c = blank();
                int[][] rows = {{8, 7, 8}, {9, 6, 9}, {10, 5, 10}, {11, 4, 11}, {12, 3, 12}, {13, 2, 13}};
                for (int[] r : rows) for (int x = r[1]; x <= r[2]; x++) {
                    int col = (x < 7) ? ROSE_L : (x > 8 ? ROSE : ROSE_L);
                    if (x == r[1] || x == r[2]) col = (x < 8) ? ROSE : ROSE_D;
                    if (r[0] == 13) col = ROSE_D;
                    c.set(x, r[0], col);
                }
                c.set(6, 10, ROSE_XL); c.set(7, 9, ROSE_XL); c.set(5, 11, ROSE_XL); c.set(9, 11, ROSE_D); c.set(10, 11, ROSE_D);
                sparkle(c, 3, 5, ROSE_L); sparkle(c, 12, 3, ROSE_XL); c.set(12, 8, ROSE_L); c.set(4, 8, ROSE_L); c.set(14, 6, ROSE);
                return c;
            }
            case 38: { // rose enchanting table
                c = card(rgb(118, 92, 152), rgb(72, 54, 100), rgb(48, 36, 70), rgb(32, 24, 48));
                c.frame(3, 3, 12, 12, ROSE_L);
                c.rect(5, 6, 10, 10, rgb(236, 224, 200)); c.vline(7, 6, 10, rgb(148, 122, 108)); c.vline(8, 6, 10, rgb(148, 122, 108));
                c.hline(6, 5, 10, rgb(255, 246, 228)); c.hline(10, 5, 10, rgb(176, 152, 132));
                c.set(6, 7, ROSE); c.set(9, 8, ROSE); c.set(6, 9, COB); c.set(9, 7, COB_L);
                sparkle(c, 11, 4, ROSE_XL); sparkle(c, 4, 11, ROSE_L); c.set(12, 11, GOLD_L);
                return c;
            }
            case 39: return MarshintineGenTiles.magma();
            case 40: return MarshintineGenDecor.bookshelfSide();
            default: return null;
        }
    }
}
