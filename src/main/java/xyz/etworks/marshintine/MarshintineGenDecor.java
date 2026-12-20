package xyz.etworks.marshintine;

import java.util.ArrayList;
import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;
import static xyz.etworks.marshintine.MarshintineGenTiles.*;

/**
 * Clean-room 16x16 logical-pixel terrain art (part 2): Highland timber, crafted blocks,
 * lamps, bedding, cut-out cross sprites and block-break crack overlays.
 */
public final class MarshintineGenDecor {
    private MarshintineGenDecor() {}

    // ------------------------------------------------------------------ timber

    public static MarshintinePixelCanvas planks() {
        int[] pal = {rgb(150, 102, 60), rgb(166, 116, 70), rgb(178, 128, 80), rgb(190, 140, 90), rgb(202, 154, 104)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int board = y / 4, by = y & 3;
            int v = nz(x * 2, y, 8, 3100 + board, 28);
            int col = pick(pal, Math.max(0, Math.min(255, v + (by == 0 ? 18 : (by == 3 ? -24 : 0)))));
            if (by == 3) col = rgb(102, 66, 38);
            else {
                int joint = (board & 1) == 0 ? 5 : 11;
                if (x == joint) col = rgb(94, 60, 34);
                else if (x == ((joint + 1) & 15) && by == 1) col = rgb(216, 172, 120); // nail glint
                else if (x == ((joint - 1) & 15) && by == 1) col = rgb(112, 74, 44);   // nail shadow
                if (by == 0 && hash(x, y, 3111) > 190) col = shift(col, 12);
                if ((x + board * 5) % 11 == 2 && by != 3) col = shift(col, -10);
            }
            c.set(x, y, col);
        }
        return c;
    }

    /** Highland log bark side: deep furrowed bark with pale birch-like streaks and moss flecks. */
    public static MarshintinePixelCanvas logSide() {
        int[] pal = {rgb(70, 48, 34), rgb(84, 58, 40), rgb(98, 70, 48), rgb(112, 82, 56), rgb(128, 96, 66)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float ridge = periodicNoise(x, 0, 8, 3211) * 0.7f + periodicNoise(x, 0, 4, 3212) * 0.3f;
            int v = (int) (ridge * 235f) + (hash(x, y & 3, 3213) % 21) - 10;
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            if (ridge < 0.2f) col = rgb(54, 38, 28);                 // deep furrow
            else if (ridge > 0.86f && (hash(x, y, 3214) & 1) == 0) col = rgb(148, 116, 82); // pale bark streak
            c.set(x, y, col);
        }
        for (int i = 0; i < 7; i++) {
            int x = hash(i, 41, 3215) & 15, y = hash(i, 42, 3216) & 15;
            c.set(x, y, rgb(78, 118, 64)); c.set(x, (y + 1) & 15, rgb(64, 100, 54));
        }
        return c;
    }

    /** Log end grain: bark ring with concentric heartwood rings. */
    public static MarshintinePixelCanvas logTop() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = x - 7.5, dy = y - 7.5, d = Math.sqrt(dx * dx + dy * dy);
            int col;
            if (d > 6.9) {
                int v = nz(x, y, 4, 3311, 50);
                col = pick(new int[]{rgb(68, 46, 32), rgb(82, 56, 38), rgb(96, 68, 46)}, v);
            } else {
                int ring = (int) (d * 1.45);
                int[] ringPal = {rgb(196, 156, 104), rgb(150, 112, 70), rgb(182, 140, 92), rgb(162, 122, 78)};
                col = ringPal[ring & 3];
                if (d > 6.2) col = rgb(120, 86, 56);
            }
            c.set(x, y, col);
        }
        // centre pith + radial cracks
        c.rect(7, 7, 8, 8, rgb(126, 88, 58));
        c.set(8, 6, rgb(110, 76, 48)); c.set(7, 9, rgb(110, 76, 48)); c.set(6, 7, rgb(110, 76, 48)); c.set(9, 8, rgb(110, 76, 48));
        return c;
    }

    public static MarshintinePixelCanvas timberDoor() {
        int[] pal = {rgb(146, 98, 58), rgb(162, 112, 68), rgb(178, 126, 78), rgb(192, 142, 90)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int plank = x / 4;
            int v = nz(x, y * 2, 8, 3400 + plank, 26);
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            if (x % 4 == 0) col = rgb(96, 62, 36);
            else if (x % 4 == 1) col = shift(col, 10);
            c.set(x, y, col);
        }
        // iron strap hinges
        for (int y : new int[]{2, 3, 12, 13}) { c.hline(y, 1, 9, rgb(56, 60, 74)); if (y % 2 == 0) c.hline(y, 2, 8, rgb(104, 110, 126)); }
        c.rect(2, 3, 2, 4, rgb(176, 184, 198)); c.rect(2, 12, 2, 13, rgb(176, 184, 198));
        // rose window + handle
        c.rect(6, 5, 9, 10, rgb(70, 44, 34));
        c.rect(7, 6, 8, 9, rgb(176, 206, 220));
        c.set(7, 6, rgb(228, 244, 250)); c.set(8, 9, rgb(86, 148, 178));
        c.set(7, 7, rgb(220, 96, 146)); c.set(8, 8, rgb(248, 160, 196));
        c.rect(11, 7, 11, 8, rgb(236, 190, 96)); c.set(11, 7, rgb(255, 236, 168));
        c.frame(0, 0, 15, 15, rgb(88, 58, 36));
        return c;
    }

    /** Cut-out inventory/hand icon for the timber door (transparent margin around the leaf). */
    public static MarshintinePixelCanvas timberDoorIcon() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // dark outer frame with clipped top corners so it reads as a door silhouette
        c.rect(2, 1, 13, 15, rgb(88, 58, 36));
        c.set(2, 1, 0); c.set(13, 1, 0);
        c.rect(3, 2, 12, 15, rgb(150, 102, 60));
        // vertical boards
        for (int x : new int[]{6, 9}) c.vline(x, 2, 15, rgb(96, 62, 36));
        for (int x : new int[]{4, 7, 10}) c.vline(x, 2, 15, rgb(186, 136, 86));
        for (int[] p : new int[][]{{4, 6}, {5, 10}, {7, 4}, {8, 11}, {10, 7}, {11, 10}, {4, 13}, {7, 13}, {10, 13}}) c.set(p[0], p[1], rgb(116, 76, 46));
        // iron strap hinges
        for (int y : new int[]{3, 4, 12, 13}) {
            c.hline(y, 3, 8, rgb(56, 60, 74));
            if ((y & 1) == 0) c.hline(y, 4, 7, rgb(120, 126, 142));
        }
        c.set(3, 3, rgb(196, 202, 216)); c.set(3, 12, rgb(196, 202, 216));
        // rose window
        c.rect(5, 6, 8, 9, rgb(70, 44, 34));
        c.rect(6, 7, 7, 8, rgb(176, 206, 220));
        c.set(6, 7, rgb(232, 246, 252)); c.set(7, 8, rgb(220, 96, 146));
        // rose-gold handle
        c.rect(10, 9, 10, 10, rgb(236, 190, 96)); c.set(10, 9, rgb(255, 238, 176));
        c.hline(15, 3, 12, rgb(82, 54, 34));
        return c;
    }

    public static MarshintinePixelCanvas timberStoolTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(96, 62, 38));
        c.frame(1, 1, 14, 14, rgb(186, 138, 88));
        // seat slats
        for (int x = 2; x < 14; x++) { c.set(x, 7, rgb(112, 74, 44)); c.set(x, 8, rgb(188, 140, 90)); }
        c.rect(3, 3, 3, 3, rgb(206, 162, 112)); c.rect(12, 3, 12, 3, rgb(206, 162, 112));
        c.rect(3, 12, 3, 12, rgb(206, 162, 112)); c.rect(12, 12, 12, 12, rgb(206, 162, 112));
        return c;
    }

    // ------------------------------------------------------------------ crafting / storage / furniture

    public static MarshintinePixelCanvas craftingTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(96, 62, 36));
        // 3x3 crafting grid
        for (int i = 0; i <= 3; i++) {
            int p = 2 + i * 4;
            if (p < 16) { c.vline(p, 2, 13, rgb(102, 68, 42)); c.hline(p, 2, 13, rgb(102, 68, 42)); }
        }
        for (int gy = 0; gy < 3; gy++) for (int gx = 0; gx < 3; gx++) {
            int x = 3 + gx * 4, y = 3 + gy * 4;
            c.set(x, y, rgb(216, 174, 124)); c.set(x + 1, y, rgb(202, 158, 108));
            c.set(x, y + 1, rgb(188, 142, 94)); c.set(x + 1, y + 1, rgb(174, 128, 84));
        }
        // corner rivets
        for (int[] p : new int[][]{{1, 1}, {14, 1}, {1, 14}, {14, 14}}) c.set(p[0], p[1], rgb(224, 190, 140));
        return c;
    }

    public static MarshintinePixelCanvas craftingSide() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(92, 60, 36));
        c.hline(5, 1, 14, rgb(96, 62, 38)); c.hline(11, 1, 14, rgb(96, 62, 38));
        // hanging tools: saw, hammer, shears
        c.rect(3, 2, 5, 6, rgb(178, 184, 196)); c.rect(3, 6, 5, 9, rgb(140, 146, 160));
        c.set(3, 3, rgb(226, 232, 242)); c.set(6, 6, rgb(96, 102, 116));
        c.rect(9, 2, 9, 8, rgb(122, 82, 50)); c.rect(8, 2, 11, 3, rgb(150, 156, 170)); c.set(9, 2, rgb(206, 212, 224)); c.set(10, 3, rgb(104, 110, 126));
        c.line(12, 8, 14, 13, rgb(168, 174, 188)); c.line(13, 8, 14, 11, rgb(206, 46, 92)); c.set(12, 8, rgb(232, 92, 142));
        c.rect(4, 1, 4, 3, rgb(236, 190, 96));
        return c;
    }

    public static MarshintinePixelCanvas bookshelfSide() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(92, 58, 34));
        c.frame(1, 1, 14, 14, rgb(132, 88, 52));
        int[][] books = {
            {2, 2, 3, rgb(206, 76, 122)}, {2, 3, 5, rgb(66, 116, 196)}, {2, 4, 4, rgb(226, 178, 72)}, {2, 5, 6, rgb(92, 154, 94)},
            {2, 6, 3, rgb(146, 94, 196)}, {2, 7, 5, rgb(228, 210, 178)}, {2, 8, 4, rgb(64, 162, 166)}, {2, 9, 6, rgb(214, 92, 84)},
            {2, 10, 3, rgb(72, 120, 190)}, {2, 11, 4, rgb(232, 150, 188)}, {2, 12, 5, rgb(198, 158, 80)}, {2, 13, 3, rgb(110, 156, 92)},
            {9, 2, 4, rgb(228, 204, 164)}, {9, 3, 6, rgb(196, 72, 116)}, {9, 4, 3, rgb(74, 132, 200)}, {9, 5, 5, rgb(226, 176, 70)},
            {9, 6, 4, rgb(102, 164, 102)}, {9, 7, 3, rgb(152, 96, 196)}, {9, 8, 6, rgb(220, 92, 132)}, {9, 9, 4, rgb(64, 156, 160)},
            {9, 10, 5, rgb(222, 190, 140)}, {9, 11, 3, rgb(204, 82, 92)}, {9, 12, 6, rgb(70, 112, 184)}, {9, 13, 4, rgb(110, 160, 100)}
        };
        for (int[] b : books) {
            int x = b[0], col = b[1], h = b[2], argb = b[3];
            c.rect(x, 2, x, 1 + h, argb);
            c.set(x, 2 + h, rgb(238, 222, 188)); // page top
            c.set(x, 2, shift(argb, 26));
            c.set(x, 1 + h - 1, shift(argb, -28));
            if (x == 4 || x == 11) c.set(x, 4, rgb(246, 214, 124)); // gilt band
        }
        // shelves
        c.hline(8, 1, 14, rgb(104, 66, 40)); c.hline(7, 1, 14, rgb(158, 112, 68));
        c.hline(15, 1, 14, rgb(84, 54, 32));
        return c;
    }

    public static MarshintinePixelCanvas chestTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(88, 56, 34));
        c.frame(1, 1, 14, 14, rgb(122, 82, 48));
        // iron bands
        for (int x : new int[]{4, 11}) {
            c.vline(x, 1, 14, rgb(58, 62, 76)); c.vline(x + 1, 1, 14, rgb(100, 106, 122));
            for (int y = 2; y < 14; y += 4) c.set(x, y, rgb(196, 202, 216));
        }
        // rose-gold latch
        c.rect(7, 6, 8, 10, rgb(214, 168, 74)); c.rect(7, 6, 8, 6, rgb(250, 222, 138)); c.rect(7, 10, 8, 10, rgb(146, 104, 44));
        c.set(8, 8, rgb(110, 74, 36));
        return c;
    }

    public static MarshintinePixelCanvas chestSide() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(84, 54, 32));
        c.frame(1, 1, 14, 14, rgb(118, 78, 46));
        // lid seam
        c.hline(5, 1, 14, rgb(62, 40, 26)); c.hline(6, 1, 14, rgb(134, 92, 56));
        for (int x : new int[]{4, 11}) {
            c.vline(x, 1, 14, rgb(56, 60, 74)); c.vline(x + 1, 1, 14, rgb(98, 104, 120));
            for (int y : new int[]{2, 5, 9, 13}) c.set(x, y, rgb(194, 200, 214));
        }
        // latch
        c.rect(7, 4, 8, 8, rgb(210, 164, 72)); c.rect(7, 4, 8, 4, rgb(250, 224, 142)); c.rect(7, 8, 8, 8, rgb(146, 104, 44));
        c.set(8, 6, rgb(86, 58, 32));
        c.rect(2, 11, 3, 13, rgb(136, 94, 58)); c.set(2, 11, rgb(168, 122, 78));
        c.rect(12, 11, 13, 13, rgb(136, 94, 58)); c.set(2, 11, rgb(168, 122, 78));
        return c;
    }

    public static MarshintinePixelCanvas jukeboxSide() {
        int[] pal = {rgb(62, 40, 28), rgb(74, 48, 34), rgb(86, 58, 40), rgb(98, 68, 46)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 3811, 24);
        c.frame(0, 0, 15, 15, rgb(42, 28, 20));
        c.frame(1, 1, 14, 14, rgb(150, 104, 62));
        // speaker grille
        c.rect(3, 3, 12, 12, rgb(38, 28, 28));
        for (int y = 4; y <= 11; y += 2) for (int x = 4; x <= 11; x += 2) c.set(x, y, rgb(86, 68, 62));
        // rose trim strip + note
        c.hline(2, 2, 13, rgb(216, 110, 150));
        c.vline(2, 4, 13, rgb(196, 96, 136)); c.vline(13, 4, 13, rgb(196, 96, 136));
        c.rect(6, 5, 9, 5, rgb(248, 196, 216)); c.vline(9, 6, 9, rgb(248, 196, 216)); c.set(6, 6, rgb(248, 196, 216));
        return c;
    }

    public static MarshintinePixelCanvas jukeboxTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(84, 54, 32));
        c.frame(1, 1, 14, 14, rgb(140, 96, 58));
        // vinyl disc
        c.ellipse(7, 7, 5, 5, rgb(34, 32, 40));
        c.ellipse(7, 7, 4, 4, rgb(46, 44, 54));
        c.ellipse(7, 7, 3, 3, rgb(58, 56, 68));
        c.ellipse(7, 7, 2, 2, rgb(226, 100, 148));
        c.ellipse(7, 7, 1, 1, rgb(250, 196, 72));
        c.set(7, 7, rgb(40, 30, 34));
        c.set(4, 5, rgb(124, 120, 136)); c.set(10, 8, rgb(110, 106, 122));
        // brass corner studs
        for (int[] p : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}}) c.set(p[0], p[1], rgb(236, 196, 110));
        return c;
    }

    public static MarshintinePixelCanvas troughTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(86, 56, 34));
        c.frame(1, 1, 14, 14, rgb(150, 102, 62));
        c.rect(3, 3, 12, 12, rgb(88, 58, 38));
        c.rect(4, 4, 11, 11, rgb(118, 80, 50));
        // golden hay & grain
        int[] hay = {rgb(188, 144, 62), rgb(214, 172, 82), rgb(236, 198, 104), rgb(250, 222, 138)};
        for (int y = 4; y <= 11; y++) for (int x = 4; x <= 11; x++) {
            if (((x + y * 2) & 3) == 0) continue;
            c.set(x, y, hay[(hash(x, y, 3911) & 3)]);
        }
        for (int[] p : new int[][]{{5, 5}, {8, 6}, {10, 9}, {6, 10}, {9, 4}}) c.set(p[0], p[1], rgb(255, 240, 176));
        return c;
    }

    public static MarshintinePixelCanvas tinkerTop() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(84, 56, 34));
        // iron plate + gear
        c.rect(2, 2, 7, 7, rgb(96, 104, 120)); c.frame(2, 2, 7, 7, rgb(58, 64, 78));
        for (int[] p : new int[][]{{3, 3}, {6, 3}, {3, 6}, {6, 6}}) c.set(p[0], p[1], rgb(190, 198, 214));
        c.ellipse(11, 4, 2, 2, rgb(152, 160, 176)); c.set(11, 4, rgb(64, 70, 84)); c.set(11, 2, rgb(96, 104, 120)); c.set(13, 4, rgb(96, 104, 120)); c.set(11, 6, rgb(96, 104, 120)); c.set(9, 4, rgb(96, 104, 120));
        // gem chips & chalk dial
        c.rect(3, 10, 5, 12, rgb(66, 122, 214)); c.set(3, 10, rgb(148, 200, 255)); c.set(4, 11, rgb(44, 88, 176));
        c.rect(8, 10, 10, 12, rgb(160, 98, 224)); c.set(8, 10, rgb(222, 184, 255)); c.set(9, 11, rgb(110, 62, 180));
        c.ellipse(12, 11, 2, 2, rgb(218, 172, 80)); c.set(12, 11, rgb(94, 66, 36)); c.set(12, 10, rgb(252, 228, 150));
        return c;
    }

    public static MarshintinePixelCanvas tinkerSide() {
        MarshintinePixelCanvas c = planks();
        c.frame(0, 0, 15, 15, rgb(84, 54, 32));
        c.hline(5, 1, 14, rgb(96, 62, 38));
        c.hline(10, 1, 14, rgb(96, 62, 38));
        // drawers with iron pulls
        c.rect(2, 2, 6, 4, rgb(142, 96, 58)); c.frame(2, 2, 6, 4, rgb(100, 66, 40)); c.hline(3, 3, 5, rgb(198, 204, 218));
        c.rect(8, 2, 12, 4, rgb(142, 96, 58)); c.frame(8, 2, 12, 4, rgb(100, 66, 40)); c.hline(3, 9, 11, rgb(198, 204, 218));
        c.rect(2, 6, 6, 9, rgb(134, 90, 54)); c.frame(2, 6, 6, 9, rgb(96, 62, 38)); c.hline(8, 3, 5, rgb(190, 196, 210));
        // vise/gear on the right
        c.ellipse(11, 8, 2, 2, rgb(132, 140, 156)); c.set(11, 8, rgb(58, 62, 76));
        for (int[] p : new int[][]{{11, 5}, {11, 11}, {8, 8}, {14, 8}, {9, 6}, {13, 10}, {9, 10}, {13, 6}}) c.set(p[0], p[1], rgb(104, 112, 128));
        c.rect(4, 11, 5, 13, rgb(216, 108, 148)); c.set(4, 11, rgb(252, 180, 212)); c.set(5, 12, rgb(166, 68, 104));
        c.rect(9, 12, 11, 13, rgb(170, 110, 228)); c.set(9, 12, rgb(226, 190, 255));
        return c;
    }

    public static MarshintinePixelCanvas kilnSide() {
        int[] pal = {rgb(96, 98, 112), rgb(108, 110, 124), rgb(122, 124, 138), rgb(136, 138, 152)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 4111, 30);
        c.frame(0, 0, 15, 15, rgb(70, 72, 86));
        // stone courses
        for (int y = 4; y <= 12; y += 4) c.hline(y, 1, 14, rgb(80, 82, 96));
        for (int i = 0; i < 16; i += 8) { c.vline((i + 2) & 15, 1, 3, rgb(82, 84, 98)); c.vline((i + 6) & 15, 5, 7, rgb(82, 84, 98)); c.vline((i + 2) & 15, 9, 11, rgb(82, 84, 98)); }
        // arched fire mouth with glowing embers
        c.rect(4, 7, 11, 14, rgb(44, 34, 42));
        c.rect(5, 6, 10, 14, rgb(44, 34, 42));
        c.rect(6, 5, 9, 14, rgb(44, 34, 42));
        c.rect(6, 10, 9, 13, rgb(212, 74, 70));
        c.rect(6, 11, 9, 13, rgb(248, 128, 96));
        c.rect(7, 12, 8, 13, rgb(255, 212, 132));
        c.set(6, 12, rgb(248, 152, 92)); c.set(9, 12, rgb(248, 152, 92));
        c.rect(7, 7, 8, 9, rgb(120, 54, 86));
        c.set(7, 8, rgb(224, 88, 140)); c.set(8, 9, rgb(198, 72, 122));
        c.hline(14, 3, 12, rgb(60, 54, 66));
        return c;
    }

    public static MarshintinePixelCanvas kilnTop() {
        MarshintinePixelCanvas c = noiseField(new int[]{rgb(98, 100, 114), rgb(112, 114, 128), rgb(126, 128, 142), rgb(140, 142, 156)}, 4, 4211, 28);
        c.frame(0, 0, 15, 15, rgb(70, 72, 86));
        c.frame(2, 2, 13, 13, rgb(76, 78, 92));
        // circular iron grate with rose-gold embers
        c.ellipse(7, 7, 4, 4, rgb(40, 32, 40));
        c.ellipse(7, 7, 3, 3, rgb(214, 78, 92));
        c.ellipse(7, 7, 2, 2, rgb(250, 140, 132));
        c.ellipse(7, 7, 1, 1, rgb(255, 226, 160));
        for (int i = 0; i < 16; i += 14) { }
        c.vline(6, 4, 10, rgb(52, 44, 54)); c.vline(9, 4, 10, rgb(52, 44, 54)); c.hline(7, 4, 10, rgb(52, 44, 54));
        c.set(7, 7, rgb(255, 244, 196));
        return c;
    }

    public static MarshintinePixelCanvas enchantTop() {
        int[] pal = {rgb(48, 34, 70), rgb(58, 42, 84), rgb(68, 50, 98), rgb(80, 60, 112)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 4311, 30);
        c.frame(0, 0, 15, 15, rgb(38, 26, 56));
        c.frame(1, 1, 14, 14, rgb(148, 108, 172));
        // rose-gold rune ring
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0;
            int x = (int) Math.round(7.5 + Math.cos(a) * 4.6), y = (int) Math.round(7.5 + Math.sin(a) * 4.6);
            c.set(x, y, rgb(242, 158, 198));
        }
        int[][] rune = {{7, 4}, {8, 5}, {9, 6}, {8, 7}, {7, 8}, {6, 9}, {5, 10}, {4, 9}, {5, 8}, {7, 7}, {8, 8}, {9, 9}};
        for (int[] p : rune) c.set(p[0], p[1], rgb(255, 214, 236));
        c.set(4, 4, rgb(255, 224, 244)); c.set(11, 4, rgb(255, 224, 244)); c.set(4, 11, rgb(255, 224, 244)); c.set(11, 11, rgb(255, 224, 244));
        c.set(7, 7, rgb(228, 150, 255)); c.set(8, 7, rgb(146, 220, 255)); c.set(7, 8, rgb(146, 220, 255)); c.set(8, 8, rgb(255, 180, 226));
        return c;
    }

    public static MarshintinePixelCanvas enchantSide() {
        int[] pal = {rgb(44, 34, 62), rgb(54, 42, 76), rgb(66, 52, 92), rgb(78, 62, 106)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 4411, 28);
        c.frame(0, 0, 15, 15, rgb(34, 24, 48));
        c.frame(1, 1, 14, 14, rgb(92, 68, 116));
        c.hline(3, 2, 13, rgb(214, 152, 196)); c.hline(4, 2, 13, rgb(126, 88, 152));
        // open tome & rose gem
        c.rect(5, 6, 10, 10, rgb(226, 214, 190)); c.vline(7, 6, 10, rgb(132, 108, 96));
        c.vline(8, 6, 10, rgb(132, 108, 96)); c.hline(10, 5, 10, rgb(160, 132, 112));
        c.set(6, 7, rgb(226, 96, 148)); c.set(9, 8, rgb(226, 96, 148)); c.set(10, 7, rgb(126, 190, 230));
        c.rect(7, 12, 8, 13, rgb(236, 110, 168)); c.set(7, 12, rgb(255, 190, 222));
        c.set(3, 8, rgb(242, 190, 96)); c.set(12, 8, rgb(242, 190, 96));
        return c;
    }

    // ------------------------------------------------------------------ lamps

    public static MarshintinePixelCanvas stoneLamp() {
        MarshintinePixelCanvas c = noiseField(new int[]{rgb(88, 90, 104), rgb(102, 104, 118), rgb(116, 118, 132), rgb(130, 132, 146)}, 4, 4511, 28);
        c.frame(0, 0, 15, 15, rgb(64, 66, 80));
        c.rect(2, 2, 13, 13, rgb(72, 74, 88));
        // glowing lantern core behind stone grille
        int[] glow = {rgb(226, 142, 52), rgb(248, 186, 74), rgb(255, 222, 122), rgb(255, 244, 190)};
        for (int y = 3; y <= 12; y++) for (int x = 3; x <= 12; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5) / 6.4;
            int v = (int) (Math.max(0.0, 1.0 - d) * 235f) + (hash(x, y, 4512) % 21);
            c.set(x, y, pick(glow, Math.max(0, Math.min(255, v))));
        }
        // stone grille bars
        for (int i = 3; i <= 12; i += 4) { c.hline(i, 3, 12, rgb(78, 80, 94)); c.vline(i, 3, 12, rgb(78, 80, 94)); }
        c.frame(2, 2, 13, 13, rgb(58, 60, 74));
        c.set(6, 6, rgb(255, 252, 230)); c.set(9, 9, rgb(255, 246, 200));
        return c;
    }

    public static MarshintinePixelCanvas crystalLamp() {
        int[] pal = {rgb(206, 124, 170), rgb(232, 156, 196), rgb(248, 190, 218), rgb(255, 220, 238), rgb(255, 240, 248)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double d = Math.hypot(x - 7.5, y - 7.5) / 10.0;
            int v = (int) ((1.0 - d) * 255.0) + (hash(x, y, 4611) % 17) - 6;
            c.set(x, y, pick(pal, Math.max(0, Math.min(255, v))));
        }
        c.frame(0, 0, 15, 15, rgb(236, 180, 110));
        c.frame(1, 1, 14, 14, rgb(250, 222, 150));
        // crystal facets
        c.line(4, 9, 7, 4, rgb(255, 246, 252)); c.line(7, 4, 10, 9, rgb(255, 236, 246)); c.line(10, 9, 7, 13, rgb(206, 124, 170)); c.line(7, 13, 4, 9, rgb(214, 136, 178));
        c.set(7, 7, rgb(255, 250, 255)); c.set(8, 8, rgb(255, 230, 242));
        for (int[] p : new int[][]{{3, 3}, {12, 3}, {3, 12}, {12, 12}}) { c.set(p[0], p[1], rgb(255, 238, 178)); }
        return c;
    }

    public static MarshintinePixelCanvas lantern() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // iron frame silhouette
        c.rect(3, 2, 12, 14, rgb(44, 40, 56));
        c.rect(4, 3, 11, 13, rgb(255, 208, 108));
        // warm glowing panes
        for (int y = 4; y <= 12; y++) for (int x = 5; x <= 10; x++) {
            double d = Math.hypot(x - 7.5, y - 8.0) / 5.2;
            int v = (int) ((1.0 - d) * 250.0);
            c.set(x, y, v > 120 ? rgb(255, 246, 196) : (v > 50 ? rgb(255, 218, 122) : rgb(240, 164, 68)));
        }
        // frame bars
        c.vline(7, 3, 13, rgb(56, 50, 68)); c.vline(8, 3, 13, rgb(56, 50, 68));
        c.hline(3, 3, 12, rgb(70, 64, 84)); c.hline(14, 2, 13, rgb(34, 30, 46));
        // cap & ring
        c.rect(5, 1, 10, 2, rgb(58, 52, 70)); c.rect(7, 0, 8, 0, rgb(84, 78, 98));
        c.set(4, 2, rgb(94, 88, 108)); c.set(11, 2, rgb(94, 88, 108));
        c.set(6, 7, rgb(255, 255, 236)); c.set(9, 9, rgb(255, 250, 210));
        return c;
    }

    public static MarshintinePixelCanvas paperLantern() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] pal = {rgb(230, 162, 188), rgb(244, 188, 208), rgb(250, 212, 226), rgb(254, 230, 238), rgb(255, 244, 230)};
        c.rect(3, 2, 12, 13, rgb(204, 138, 166));
        for (int y = 2; y <= 13; y++) for (int x = 3; x <= 12; x++) {
            double dx = (x - 7.5) / 5.2, dy = (y - 7.5) / 6.2;
            double d = dx * dx + dy * dy;
            int v = (int) ((1.0 - d * 0.85) * 245.0);
            c.set(x, y, pick(pal, Math.max(0, Math.min(255, v))));
        }
        // horizontal paper ribs
        for (int y : new int[]{4, 7, 10, 12}) for (int x = 3; x <= 12; x++) if (Math.abs(x - 7.5) < 4.6 - (y == 4 || y == 12 ? 0.6 : 0)) c.set(x, y, rgb(206, 134, 164));
        // warm inner glow
        c.rect(7, 6, 8, 9, rgb(255, 236, 190)); c.set(7, 7, rgb(255, 250, 224)); c.set(8, 8, rgb(255, 244, 210));
        // wooden caps
        c.rect(4, 1, 11, 2, rgb(96, 62, 44)); c.rect(5, 0, 10, 0, rgb(128, 88, 60));
        c.rect(4, 13, 11, 14, rgb(96, 62, 44)); c.rect(7, 15, 8, 15, rgb(214, 170, 74));
        c.set(4, 1, rgb(146, 102, 70)); c.set(11, 1, rgb(70, 44, 32));
        return c;
    }

    // ------------------------------------------------------------------ beds & tiny potato

    public static MarshintinePixelCanvas bedFootTop() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] pal = {rgb(190, 72, 112), rgb(212, 88, 128), rgb(228, 106, 146), rgb(240, 130, 166)};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int col = pick(pal, nz(x, y, 4, 4711, 34));
            if (((x + y) & 7) == 0 || ((x - y + 16) & 7) == 0) col = rgb(244, 176, 198);
            c.set(x, y, col);
        }
        // folded rose-gold hem & wooden edge
        c.hline(0, 0, 15, rgb(150, 96, 58)); c.hline(1, 0, 15, rgb(238, 178, 100));
        c.hline(2, 0, 15, rgb(206, 80, 120));
        c.frame(0, 0, 15, 15, rgb(136, 56, 92));
        for (int[] p : new int[][]{{4, 5}, {11, 5}, {4, 11}, {11, 11}}) { c.set(p[0], p[1], rgb(250, 214, 128)); c.set(p[0] + 1, p[1] + 1, rgb(250, 214, 128)); }
        return c;
    }

    public static MarshintinePixelCanvas bedHeadTop() {
        MarshintinePixelCanvas c = bedFootTop();
        // pillow area at the head
        c.rect(2, 2, 13, 6, rgb(214, 198, 212));
        c.rect(3, 3, 12, 5, rgb(246, 240, 248));
        c.hline(3, 4, 11, rgb(255, 252, 255));
        c.hline(6, 3, 12, rgb(196, 178, 198));
        c.set(4, 4, rgb(224, 212, 226)); c.set(11, 5, rgb(226, 216, 230));
        return c;
    }

    public static MarshintinePixelCanvas bedFootSide() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] pal = {rgb(190, 72, 112), rgb(212, 88, 128), rgb(228, 106, 146), rgb(240, 130, 166)};
        for (int y = 0; y < 12; y++) for (int x = 0; x < 16; x++) {
            int col = pick(pal, nz(x, y, 4, 4811, 34));
            if ((x & 7) == 3) col = rgb(244, 176, 198);
            if (y == 11) col = rgb(146, 58, 92);
            c.set(x, y, col);
        }
        // wooden base frame
        for (int y = 12; y < 16; y++) for (int x = 0; x < 16; x++) {
            int col = (x % 8 == 0) ? rgb(94, 62, 38) : (((x + y) & 3) == 0 ? rgb(174, 124, 76) : rgb(150, 104, 62));
            c.set(x, y, col);
        }
        c.hline(12, 0, 15, rgb(196, 148, 94));
        return c;
    }

    public static MarshintinePixelCanvas bedHeadSide() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // curved headboard planks
        for (int y = 0; y < 10; y++) for (int x = 0; x < 16; x++) {
            int col = (x % 4 == 0) ? rgb(94, 62, 38) : (((x + y) & 3) == 0 ? rgb(180, 130, 80) : rgb(154, 108, 64));
            if (y == 0) col = rgb(200, 152, 98);
            c.set(x, y, col);
        }
        // pillow peeking above mattress
        c.rect(2, 8, 13, 11, rgb(240, 234, 244));
        c.rect(3, 9, 12, 11, rgb(250, 246, 252)); c.hline(11, 2, 13, rgb(204, 190, 208));
        c.hline(10, 0, 15, rgb(212, 88, 128)); c.hline(12, 0, 15, rgb(190, 72, 112));
        c.hline(13, 0, 15, rgb(146, 58, 92));
        for (int x = 0; x < 16; x++) {
            c.set(x, 14, (x % 8 == 0) ? rgb(94, 62, 38) : rgb(174, 124, 76));
            c.set(x, 15, (x % 8 == 0) ? rgb(74, 48, 30) : rgb(138, 94, 56));
        }
        // carved rose on headboard
        c.set(7, 4, rgb(248, 172, 202)); c.set(8, 4, rgb(248, 172, 202)); c.set(7, 5, rgb(198, 84, 128)); c.set(8, 5, rgb(198, 84, 128));
        c.set(6, 3, rgb(100, 158, 86)); c.set(9, 3, rgb(100, 158, 86));
        return c;
    }

    public static MarshintinePixelCanvas tinyPotatoTile() {
        MarshintinePixelCanvas c = dirt();
        // straw nest hint
        for (int x = 3; x <= 12; x++) if ((x & 1) == 0) c.set(x, 12, rgb(150, 116, 62));
        // potato body
        c.ellipse(7, 9, 4, 3, rgb(150, 108, 58));
        c.ellipse(7, 9, 3, 2, rgb(184, 140, 78));
        c.rect(5, 7, 7, 8, rgb(206, 162, 96));
        c.set(5, 7, rgb(230, 192, 124));
        c.set(6, 9, rgb(116, 80, 44)); c.set(9, 10, rgb(116, 80, 44)); c.set(4, 10, rgb(130, 92, 52));
        // green sprout
        c.set(8, 6, rgb(88, 152, 72)); c.set(8, 5, rgb(104, 172, 84));
        c.set(7, 4, rgb(124, 194, 98)); c.set(9, 4, rgb(124, 194, 98)); c.set(8, 3, rgb(152, 214, 120));
        c.set(6, 5, rgb(88, 152, 72)); c.set(10, 5, rgb(88, 152, 72));
        return c;
    }

    // ------------------------------------------------------------------ cut-out sprites

    public static MarshintinePixelCanvas roseFlower() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // stem & leaves
        c.line(8, 15, 8, 6, rgb(62, 128, 58)); c.line(9, 15, 9, 7, rgb(86, 154, 74));
        c.set(7, 11, rgb(72, 142, 64)); c.set(6, 10, rgb(96, 168, 82)); c.set(5, 10, rgb(118, 188, 98)); c.set(4, 9, rgb(118, 188, 98));
        c.set(10, 12, rgb(72, 142, 64)); c.set(11, 11, rgb(96, 168, 82)); c.set(12, 11, rgb(118, 188, 98)); c.set(13, 10, rgb(118, 188, 98));
        c.set(6, 9, rgb(72, 142, 64)); c.set(11, 10, rgb(72, 142, 64));
        // rose bloom
        c.ellipse(8, 4, 3, 3, rgb(176, 52, 104));
        c.ellipse(8, 4, 2, 2, rgb(232, 88, 140));
        c.ellipse(8, 4, 1, 1, rgb(252, 142, 186));
        c.set(8, 4, rgb(255, 204, 226));
        c.set(6, 3, rgb(252, 160, 200)); c.set(10, 5, rgb(252, 148, 190)); c.set(8, 2, rgb(255, 190, 220)); c.set(7, 5, rgb(150, 40, 90));
        c.set(9, 6, rgb(64, 132, 60)); c.set(10, 7, rgb(54, 116, 52)); c.set(6, 6, rgb(54, 116, 52));
        return c;
    }

    public static MarshintinePixelCanvas sapling() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.line(8, 15, 8, 7, rgb(104, 72, 46)); c.line(9, 15, 9, 9, rgb(130, 92, 60));
        // leaves
        int[] g = {rgb(58, 122, 56), rgb(80, 148, 68), rgb(104, 176, 84), rgb(136, 202, 108)};
        int[][] pts = {{8, 3, 3}, {8, 2, 2}, {8, 1, 3}, {7, 3, 2}, {9, 3, 2}, {6, 4, 2}, {10, 4, 2}, {5, 5, 1}, {11, 5, 1}, {6, 6, 2}, {10, 6, 2}, {7, 7, 1}, {9, 7, 1}, {8, 4, 3}, {8, 5, 2}, {7, 5, 2}, {9, 5, 2}};
        for (int[] p : pts) c.ellipse(p[0], p[1], p[2], Math.max(1, p[2] - 1), g[Math.min(3, p[2])]);
        c.set(7, 2, g[3]); c.set(6, 4, g[3]); c.set(8, 3, g[3]); c.set(10, 5, g[2]); c.set(5, 6, g[1]); c.set(11, 6, g[1]);
        c.set(8, 8, rgb(110, 80, 50)); c.set(9, 10, rgb(110, 80, 50));
        return c;
    }

    public static MarshintinePixelCanvas torch() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // wooden handle
        c.rect(7, 7, 8, 15, rgb(122, 84, 50)); c.vline(7, 7, 15, rgb(92, 62, 38)); c.vline(8, 8, 14, rgb(152, 110, 68));
        c.set(7, 10, rgb(72, 48, 30)); c.set(8, 12, rgb(72, 48, 30));
        // rose flame
        c.ellipse(8, 4, 2, 3, rgb(224, 72, 132));
        c.ellipse(8, 4, 1, 2, rgb(252, 126, 178));
        c.set(8, 3, rgb(255, 206, 228)); c.set(8, 2, rgb(214, 62, 122));
        c.set(6, 2, rgb(240, 104, 156)); c.set(10, 3, rgb(240, 104, 156)); c.set(8, 1, rgb(255, 170, 204));
        c.set(6, 5, rgb(180, 48, 100)); c.set(10, 5, rgb(180, 48, 100)); c.set(7, 6, rgb(244, 150, 190)); c.set(9, 6, rgb(190, 58, 112));
        c.set(8, 7, rgb(96, 58, 38)); c.set(8, 6, rgb(255, 232, 240));
        return c;
    }

    public static MarshintinePixelCanvas corundum() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        // crystal shards
        c.line(8, 14, 8, 2, rgb(196, 44, 60)); c.line(9, 14, 8, 2, rgb(240, 84, 84));
        c.line(7, 14, 8, 2, rgb(255, 150, 130));
        c.line(4, 14, 5, 6, rgb(176, 36, 54)); c.line(5, 14, 6, 6, rgb(232, 76, 78));
        c.line(12, 14, 11, 7, rgb(176, 36, 54)); c.line(13, 14, 12, 7, rgb(240, 96, 92));
        c.line(2, 15, 3, 10, rgb(150, 30, 48)); c.line(14, 15, 13, 10, rgb(150, 30, 48));
        c.set(8, 2, rgb(255, 226, 210)); c.set(8, 3, rgb(255, 196, 180)); c.set(6, 6, rgb(255, 214, 196)); c.set(12, 7, rgb(255, 190, 172));
        c.set(8, 8, rgb(255, 182, 164)); c.set(5, 10, rgb(255, 170, 152)); c.set(11, 10, rgb(255, 170, 152));
        // dark base rock
        c.rect(3, 14, 12, 15, rgb(66, 52, 58)); c.hline(14, 4, 11, rgb(92, 74, 78)); c.set(3, 15, 0); c.set(12, 15, 0);
        return c;
    }

    public static MarshintinePixelCanvas glowLichen() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] g = {rgb(34, 132, 134), rgb(56, 184, 176), rgb(92, 232, 208), rgb(158, 255, 236)};
        int[][] clusters = {{5, 4, 2}, {10, 6, 2}, {6, 10, 2}, {11, 11, 1}, {3, 12, 1}, {8, 13, 1}, {13, 3, 1}};
        for (int[] cl : clusters) {
            for (int dy = -cl[2]; dy <= cl[2]; dy++) for (int dx = -cl[2]; dx <= cl[2]; dx++) {
                if (Math.abs(dx) + Math.abs(dy) > cl[2] + (hash(cl[0] + dx, cl[1] + dy, 5111) & 1)) continue;
                int x = cl[0] + dx, y = cl[1] + dy;
                int idx = Math.min(3, 3 - (Math.abs(dx) + Math.abs(dy)) + (hash(x, y, 5112) & 1));
                if (idx < 0) idx = 0;
                c.set(x, y, g[Math.max(0, Math.min(3, idx))]);
            }
        }
        int[][] specks = {{3, 2}, {8, 2}, {14, 7}, {2, 8}, {9, 9}, {13, 14}, {5, 14}, {1, 5}, {15, 15}, {8, 7}};
        for (int[] p : specks) { c.set(p[0], p[1], rgb(255, 236, 140)); if (p[0] + 1 < 16) c.set(p[0] + 1, p[1], rgb(196, 240, 132)); }
        return c;
    }

    public static MarshintinePixelCanvas heatherFern() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] g = {rgb(46, 108, 58), rgb(66, 136, 68), rgb(92, 166, 84), rgb(124, 194, 104)};
        // fern fronds fanning out from the base
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(235 + i * 17.5);
            int px = 8, py = 15;
            for (int s = 0; s < 10; s++) {
                int x = (int) Math.round(8 + Math.cos(a) * s * 0.9), y = 15 - (int) Math.round(-Math.sin(a) * s * 0.9);
                if (x < 0 || x > 15 || y < 0 || y > 15) break;
                c.set(x, y, g[(s + i) & 1]);
                if ((s & 1) == 1 && s < 8) { c.set(Math.min(15, x + 1), y, g[2]); c.set(Math.max(0, x - 1), y, g[1]); }
            }
        }
        c.rect(7, 12, 8, 15, rgb(56, 110, 60));
        // purple heather flower spikes
        int[] h = {rgb(124, 62, 170), rgb(162, 92, 210), rgb(198, 132, 240), rgb(228, 180, 252)};
        int[][] sp = {{5, 3}, {8, 1}, {11, 3}, {3, 6}, {13, 6}};
        for (int[] p : sp) {
            c.set(p[0], p[1], h[3]); c.set(p[0], p[1] + 1, h[2]); c.set(p[0] - 1, p[1] + 1, h[1]); c.set(p[0] + 1, p[1] + 1, h[1]);
            c.set(p[0], p[1] + 2, h[1]); c.set(p[0] + 1, p[1] + 2, h[0]); c.set(p[0] - 1, p[1] + 2, h[0]); c.set(p[0], p[1] + 3, h[0]);
        }
        return c;
    }

    public static MarshintinePixelCanvas berryBush() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] g = {rgb(38, 94, 50), rgb(54, 118, 58), rgb(74, 144, 68), rgb(98, 170, 82), rgb(124, 194, 98)};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = (x - 7.5) / 6.4, dy = (y - 9.0) / 6.2;
            double d = dx * dx + dy * dy + (hash(x, y, 5211) & 15) * 0.012;
            if (d < 1.0 && y >= 3) {
                int idx = Math.max(0, Math.min(4, (int) ((1.0 - d) * 4.2 + periodicNoise(x, y, 4, 5212) * 1.7)));
                c.set(x, y, g[idx]);
                if (d > 0.82) c.set(x, y, y > 12 ? g[0] : g[1]);
            }
        }
        // berries
        int[][] b = {{5, 6}, {10, 5}, {7, 9}, {11, 10}, {4, 11}, {9, 13}, {13, 7}, {6, 13}};
        for (int[] p : b) {
            c.set(p[0], p[1], rgb(236, 76, 112)); c.set(p[0] + 1, p[1], rgb(206, 52, 90)); c.set(p[0], p[1] + 1, rgb(176, 40, 78)); c.set(p[0] + 1, p[1] + 1, rgb(146, 30, 64));
            c.set(p[0], p[1], rgb(255, 136, 164)); if (p[0] + 2 < 16) c.set(p[0] + 2, p[1], rgb(96, 170, 82));
        }
        return c;
    }

    public static MarshintinePixelCanvas sugarReeds() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] stem = {rgb(74, 132, 62), rgb(96, 156, 76), rgb(124, 182, 92), rgb(156, 206, 116)};
        int[] head = {rgb(112, 74, 42), rgb(146, 100, 58), rgb(178, 128, 76)};
        int[] plume = {rgb(214, 190, 132), rgb(236, 214, 160), rgb(250, 236, 190)};
        int[] xs = {3, 6, 9, 12, 13};
        for (int i = 0; i < xs.length; i++) {
            int x = xs[i], top = 2 + (i * 2) % 4;
            c.vline(x, top + 3, 15, stem[1]); c.vline(x + 1, top + 3, 15, (i & 1) == 0 ? stem[0] : stem[2]);
            // cattail / sugar plume
            c.rect(x - 1, top, x, top + 3, head[(i % 2) + 1]);
            c.set(x - 1, top, plume[2]); c.set(x, top + 1, head[0]);
            c.set(x, top - 1, plume[1]); c.set(x + 1, top - 2, plume[2]); c.set(x - 1, top - 2, plume[0]);
            // leaves
            c.line(x + 1, 8 + (i & 1), x + 3, 5 + (i & 1), stem[2]); c.line(x - 1, 10, x - 3, 7, stem[0]);
            c.set(x + 2, 7, stem[3]); c.set(x - 2, 9, stem[2]);
        }
        return c;
    }

    public static MarshintinePixelCanvas ladder() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int railHi = rgb(186, 138, 88), rail = rgb(148, 102, 60), railLo = rgb(104, 70, 42);
        for (int y = 0; y < 16; y++) {
            c.set(2, y, railHi); c.set(3, y, railLo); c.set(12, y, railHi); c.set(13, y, railLo);
        }
        for (int y : new int[]{2, 7, 12}) {
            c.rect(4, y, 11, y, rail); c.hline(y, 4, 11, railHi); c.hline(y + 1, 3, 12, railLo);
            c.set(4, y, railHi); c.set(11, y, railHi);
        }
        return c;
    }

    public static MarshintinePixelCanvas ironGrate() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] bar = {rgb(62, 66, 80), rgb(88, 94, 110), rgb(124, 130, 146), rgb(168, 176, 192)};
        for (int i : new int[]{2, 7, 12}) {
            for (int k = 0; k < 15; k++) {
                int p = 2 + i + k; if (p > 13) break;
                c.vline(i, 1, 14, bar[0]); c.vline(i + 1, 1, 14, bar[2]); c.vline(i + 2, 1, 14, bar[1]); c.vline(i + 3, 1, 14, bar[0]);
            }
        }
        for (int i : new int[]{2, 7, 12}) {
            c.hline(i, 0, 15, bar[0]); c.hline(i + 1, 0, 15, bar[2]); c.hline(i + 2, 0, 15, bar[1]); c.hline(i + 3, 0, 15, bar[0]);
        }
        for (int[] p : new int[][]{{3, 3}, {8, 3}, {13, 3}, {3, 8}, {8, 8}, {13, 8}, {3, 13}, {8, 13}, {13, 13}}) c.set(p[0], p[1], bar[3]);
        return c;
    }

    public static MarshintinePixelCanvas campfireFlame() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int[] f = {rgb(196, 62, 28), rgb(236, 104, 40), rgb(252, 158, 48), rgb(255, 206, 84), rgb(255, 242, 170)};
        // outer flame silhouette (teardrop tongues)
        int[][] shape = {{8, 1}, {7, 2}, {8, 2}, {9, 2}, {6, 3}, {7, 3}, {8, 3}, {9, 3}, {10, 3}, {6, 4}, {7, 4}, {8, 4}, {9, 4}, {10, 4},
                {5, 5}, {6, 5}, {7, 5}, {8, 5}, {9, 5}, {10, 5}, {11, 5}, {5, 6}, {6, 6}, {7, 6}, {8, 6}, {9, 6}, {10, 6}, {11, 6},
                {4, 7}, {5, 7}, {6, 7}, {7, 7}, {8, 7}, {9, 7}, {10, 7}, {11, 7}, {12, 7},
                {4, 8}, {5, 8}, {6, 8}, {7, 8}, {8, 8}, {9, 8}, {10, 8}, {11, 8}, {12, 8},
                {4, 9}, {5, 9}, {6, 9}, {7, 9}, {8, 9}, {9, 9}, {10, 9}, {11, 9}, {12, 9},
                {5, 10}, {6, 10}, {7, 10}, {8, 10}, {9, 10}, {10, 10}, {11, 10},
                {5, 11}, {6, 11}, {7, 11}, {8, 11}, {9, 11}, {10, 11}, {11, 11},
                {6, 12}, {7, 12}, {8, 12}, {9, 12}, {10, 12}, {6, 13}, {7, 13}, {8, 13}, {9, 13}, {10, 13},
                {7, 14}, {8, 14}, {9, 14}, {7, 15}, {8, 15}, {9, 15}};
        for (int[] p : shape) {
            int v = ((p[1] - 2) * 16) + Math.abs(p[0] - 8) * 22 + (hash(p[0], p[1], 5411) % 40);
            c.set(p[0], p[1], f[Math.max(0, Math.min(4, v / 70))]);
        }
        // hot core
        c.rect(7, 9, 9, 12, rgb(255, 236, 150)); c.rect(8, 10, 8, 13, rgb(255, 250, 210));
        c.set(6, 11, rgb(255, 206, 84)); c.set(10, 11, rgb(255, 206, 84));
        c.set(7, 5, rgb(255, 206, 84)); c.set(8, 4, rgb(255, 226, 116)); c.set(9, 6, rgb(255, 226, 116));
        return c;
    }

    // ------------------------------------------------------------------ block break cracks (row 15, cols 0..9)

    /** Opaque overlay for multiplicative crack blending: white = unchanged, dark = crack pixel. */
    public static MarshintinePixelCanvas crackOverlay(int stage) {
        int s = Math.max(0, Math.min(9, stage));
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.fill(rgb(255, 255, 255));
        ArrayList<int[]> pts = new ArrayList<>();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {2, 1}, {-2, -1}};
        for (int d = 0; d < dirs.length; d++) {
            int x = 8, y = 8;
            for (int step = 1; step <= 14; step++) {
                int jx = (d < 4) ? (hash(d, step, 6111) % 3) - 1 : 0;
                int jy = (d < 4) ? (hash(d, step, 6112) % 3) - 1 : 0;
                x += dirs[d][0]; y += dirs[d][1];
                if (d < 4) { if ((step & 1) == 0) { y += jy; } else { x += jx; } }
                else if ((step & 1) == 1) { y += (hash(d, step, 6113) & 1) * 2 - 1; }
                if (x < 0 || x > 15 || y < 0 || y > 15) break;
                pts.add(new int[]{x, y, step + (d < 4 ? 0 : 1)});
            }
        }
        pts.sort((a, b) -> Integer.compare(a[2], b[2]));
        int limit = 2 + s * 2 + Math.max(0, s - 5);
        for (int[] p : pts) {
            if (p[2] > limit) continue;
            c.set(p[0], p[1], rgb(34, 24, 40));
            if (s >= 1) {
                int nx = p[0] + ((p[2] & 1) == 0 ? 1 : -1);
                if (nx >= 0 && nx < 16 && isWhite(c.get(nx, p[1]))) c.set(nx, p[1], rgb(152, 140, 162));
            }
            if (s >= 3 && p[2] > 4) {
                int nx = p[0] - ((p[2] & 1) == 0 ? 1 : -1);
                if (nx >= 0 && nx < 16 && isWhite(c.get(nx, p[1]))) c.set(nx, p[1], rgb(112, 100, 126));
            }
            if (s >= 4) {
                int ny = p[1] + ((p[2] & 2) == 0 ? 1 : -1);
                if (ny >= 0 && ny < 16 && isWhite(c.get(p[0], ny))) c.set(p[0], ny, rgb(130, 118, 144));
            }
            if (s >= 7 && p[2] <= 8) {
                int ny = p[1] - ((p[2] & 2) == 0 ? 1 : -1);
                if (ny >= 0 && ny < 16 && isWhite(c.get(p[0], ny))) c.set(p[0], ny, rgb(92, 78, 108));
            }
            if (s >= 8 && p[2] <= 11) {
                int nx = p[0] + ((p[2] & 1) == 0 ? -1 : 1);
                if (nx >= 0 && nx < 16 && isWhite(c.get(nx, p[1]))) c.set(nx, p[1], rgb(70, 58, 88));
            }
        }
        // central impact crater grows with stage so every stage reads as more broken
        if (s >= 2) {
            c.set(7, 7, rgb(24, 16, 30)); c.set(8, 8, rgb(24, 16, 30));
        }
        if (s >= 5) {
            c.set(8, 7, rgb(52, 40, 64)); c.set(7, 8, rgb(52, 40, 64));
            for (int[] q : new int[][]{{6, 7}, {9, 8}, {7, 9}, {8, 6}, {6, 6}, {9, 9}})
                if (isWhite(c.get(q[0], q[1]))) c.set(q[0], q[1], rgb(118, 106, 130));
        }
        if (s >= 6) {
            for (int[] q : new int[][]{{6, 7}, {9, 8}, {6, 8}, {9, 7}, {7, 6}, {8, 9}})
                if (isWhite(c.get(q[0], q[1]))) c.set(q[0], q[1], rgb(76, 62, 90));
        }
        if (s >= 8) {
            for (int[] q : new int[][]{{6, 6}, {9, 9}, {7, 9}, {8, 6}, {5, 7}, {10, 8}, {6, 5}, {9, 10}})
                if (isWhite(c.get(q[0], q[1]))) c.set(q[0], q[1], rgb(94, 80, 108));
        }
        if (s >= 9) {
            for (int[] q : new int[][]{{5, 8}, {10, 7}, {4, 7}, {11, 8}, {6, 9}, {9, 6}, {7, 5}, {8, 10}, {7, 10}, {8, 5}})
                if (isWhite(c.get(q[0], q[1]))) c.set(q[0], q[1], rgb(58, 46, 72));
        }
        // progressively scorch the chip halo at later stages so every stage advances visibly
        if (s >= 4) {
            float f = s == 4 ? 0.94f : (s == 5 ? 0.86f : (s == 6 ? 0.80f : (s == 7 ? 0.74f : (s == 8 ? 0.68f : 0.62f))));
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int p = c.get(x, y) & 0xFFFFFF;
                if (p == 0xFFFFFF) continue;
                int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
                if ((r + g + b) / 3 < 70) continue;
                c.set(x, y, rgb((int) (r * f), (int) (g * f), (int) (b * f)));
            }
        }
        return c;
    }

    private static boolean isWhite(int argb) {
        return (argb & 0xFFFFFF) == 0xFFFFFF;
    }
}
