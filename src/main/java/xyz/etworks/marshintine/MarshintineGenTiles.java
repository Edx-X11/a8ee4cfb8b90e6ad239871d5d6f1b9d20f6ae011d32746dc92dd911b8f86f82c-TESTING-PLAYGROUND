package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintinePixelCanvas.*;

/**
 * Clean-room 16x16 logical-pixel terrain art (part 1): natural materials, ores, glass, water.
 * Every tile is original procedural pixel art and wraps seamlessly on the 16x16 grid.
 */
public final class MarshintineGenTiles {
    private MarshintineGenTiles() {}

    // ------------------------------------------------------------------ helpers

    static int nz(int x, int y, int period, int seed, int grainPct) {
        int p = (int) (periodicNoise(x, y, period, seed) * 255f);
        int g = hash(x, y, seed ^ 0x51F15E);
        return (p * (100 - grainPct) + g * grainPct) / 100;
    }

    static int pick(int[] pal, int v) {
        int i = (v * pal.length) >> 8;
        return pal[Math.max(0, Math.min(pal.length - 1, i))];
    }

    /** Adds [-d, +d] to all RGB channels, keeping alpha. */
    static int shift(int argb, int d) {
        return rgba(((argb >>> 16) & 255) + d, ((argb >>> 8) & 255) + d, (argb & 255) + d, (argb >>> 24) & 255);
    }

    static int opaque(int argb) { return argb | 0xFF000000; }

    static MarshintinePixelCanvas noiseField(int[] pal, int period, int seed, int grainPct) {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) c.set(x, y, pick(pal, nz(x, y, period, seed, grainPct)));
        return c;
    }

    // ------------------------------------------------------------------ natural core

    /** Pale neutral moss-emerald top: multiplied by biome grass tint into vibrant Scottish green. */
    public static MarshintinePixelCanvas grassTop() {
        int[] pal = {rgb(182, 214, 154), rgb(194, 224, 166), rgb(204, 232, 176), rgb(214, 238, 186), rgb(224, 243, 198)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int v = (int) (periodicNoise(x, y, 4, 11) * 190f + periodicNoise(x, y, 8, 23) * 65f) / 2;
            int col = pick(pal, Math.min(255, v + (hash(x, y, 77) % 14 - 7) * 2));
            c.set(x, y, col);
        }
        // tiny leaf flecks & soft mossy specks (tileable)
        for (int i = 0; i < 18; i++) {
            int x = hash(i, 3, 501) & 15, y = hash(i, 9, 502) & 15;
            c.set(x, y, (i & 1) == 0 ? rgb(232, 246, 206) : rgb(170, 204, 142));
        }
        return c;
    }

    /** Rich valley peat soil. */
    public static MarshintinePixelCanvas dirt() {
        int[] pal = {rgb(76, 50, 36), rgb(88, 58, 42), rgb(100, 68, 48), rgb(112, 78, 54), rgb(124, 88, 62)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 31, 34);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int h = hash(x, y, 311);
            if (h > 246) c.set(x, y, rgb(142, 112, 86));
            else if (h > 236) c.set(x, y, rgb(146, 106, 70));
            else if (h < 10) c.set(x, y, rgb(62, 40, 30));
        }
        // a couple of peat clod seams wrapping across edges
        for (int x = 0; x < 16; x++) {
            int y = (x * 3 + 5) & 15;
            if ((x & 3) != 0) c.set(x, y, rgb(64, 42, 31));
        }
        return c;
    }

    /** Highland slate / stone with soft strata. */
    public static MarshintinePixelCanvas stone() {
        int[] pal = {rgb(98, 104, 118), rgb(110, 116, 130), rgb(122, 128, 144), rgb(134, 140, 156), rgb(146, 152, 168)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 47, 40);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int wave = (int) (Math.sin((x + y * 2) * Math.PI / 8.0) * 2.0);
            if ((y + wave) % 8 == 0) c.set(x, y, shift(c.get(x, y), -14));
            else if ((y + wave) % 8 == 1 && hash(x, y, 505) > 150) c.set(x, y, shift(c.get(x, y), 9));
        }
        for (int i = 0; i < 3; i++) {
            int sx = hash(i, 1, 601) & 15, sy = hash(i, 2, 601) & 15;
            c.set(sx, sy, rgb(84, 90, 104));
            c.set((sx + 1) & 15, (sy + 1) & 15, rgb(78, 84, 98));
        }
        return c;
    }

    /** Grass side: clean grassy overhang pixel border over rich peat dirt. */
    public static MarshintinePixelCanvas grassSide() {
        MarshintinePixelCanvas c = dirt();
        // soften/lighten the dirt just below the overhang
        for (int x = 0; x < 16; x++) for (int y = 3; y < 6; y++) c.set(x, y, shift(c.get(x, y), y == 5 ? 6 : 2));
        int[] g = {rgb(62, 138, 50), rgb(76, 158, 60), rgb(88, 172, 68), rgb(102, 188, 78), rgb(120, 202, 92)};
        for (int x = 0; x < 16; x++) {
            int drop = 3 + (hash(x, 0, 811) % 2);          // blade tips reach row 3 or 4
            int tip = (hash(x, 1, 812) & 7) == 0 ? drop + 1 : drop;
            for (int y = 0; y <= tip; y++) {
                int v = nz(x, y, 4, 820, 55);
                int col = pick(g, (v + (y == 0 ? 26 : (y == tip ? -42 : 0)) + 256) & 255);
                c.set(x, y, col);
            }
            // crisp dark under-edge pixel so the grassy border reads cleanly against the peat
            if (tip + 1 < 16) c.set(x, tip + 1, rgb(54, 96, 46));
        }
        return c;
    }

    /** Valley leaves: pale neutral base multiplied by biome leaf tint (or autumn amber). */
    public static MarshintinePixelCanvas leavesBase() {
        int[] pal = {rgb(132, 168, 116), rgb(156, 190, 138), rgb(180, 212, 158), rgb(198, 226, 178), rgb(214, 238, 196)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float clump = periodicNoise(x, y, 4, 91) * 0.65f + periodicNoise(x, y, 8, 92) * 0.35f;
            int v = (int) (clump * 250f) + (hash(x, y, 93) % 18) - 9;
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            // darker gaps between leaf clumps
            if (clump < 0.24f) col = rgb(108, 146, 96);
            c.set(x, y, col);
        }
        for (int i = 0; i < 14; i++) {
            int x = hash(i, 5, 931) & 15, y = hash(i, 6, 932) & 15;
            c.set(x, y, rgb(226, 246, 208));
            if ((i & 3) == 0) c.set((x + 1) & 15, y, rgb(146, 182, 128));
        }
        return c;
    }

    /** Cherry blossom leaves (untinted pink blossom clusters). */
    public static MarshintinePixelCanvas cherryLeaves() {
        int[] pal = {rgb(196, 108, 150), rgb(222, 136, 176), rgb(240, 166, 198), rgb(250, 194, 220), rgb(255, 222, 238)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float clump = periodicNoise(x, y, 4, 191) * 0.6f + periodicNoise(x, y, 8, 192) * 0.4f;
            int v = (int) (clump * 250f) + (hash(x, y, 193) % 20) - 10;
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            if (clump < 0.22f) col = rgb(164, 84, 128);
            c.set(x, y, col);
        }
        for (int i = 0; i < 7; i++) {
            int x = hash(i, 7, 941) & 15, y = hash(i, 8, 942) & 15;
            c.set(x, y, rgb(96, 142, 88));
            c.set(x, (y + 1) & 15, rgb(120, 166, 104));
        }
        for (int i = 0; i < 10; i++) {
            int x = hash(i, 15, 951) & 15, y = hash(i, 16, 952) & 15;
            c.set(x, y, rgb(255, 236, 244));
        }
        return c;
    }

    /** High tide loch water: pale ripple highlights, multiplied by the water pass blue. */
    public static MarshintinePixelCanvas water() {
        int[] pal = {rgb(196, 226, 246), rgb(212, 236, 252), rgb(226, 244, 255), rgb(240, 250, 255)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double wave = Math.sin((x + y * 2) * Math.PI / 8.0) * 0.5 + 0.5;
            double rip = Math.sin((x * 2 - y) * Math.PI / 8.0 + 1.0) * 0.5 + 0.5;
            int v = (int) ((wave * 0.55 + rip * 0.45) * 255.0);
            int col = pick(pal, v);
            if (wave * rip > 0.72) col = rgb(255, 255, 255);
            else if (wave * rip < 0.08) col = rgb(172, 208, 236);
            c.set(x, y, col);
        }
        // crisp ripple glints
        int[][] glints = {{2, 3}, {3, 3}, {10, 6}, {11, 6}, {6, 10}, {7, 10}, {7, 11}, {13, 13}, {14, 13}, {1, 14}};
        for (int[] p : glints) c.set(p[0], p[1], rgb(248, 253, 255));
        return c;
    }

    /** Bog quicksand / gravisand swirl. */
    public static MarshintinePixelCanvas quicksand() {
        int[] pal = {rgb(168, 138, 90), rgb(186, 156, 104), rgb(202, 174, 120), rgb(218, 192, 140), rgb(232, 208, 160)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double dx = Math.cos((x + 0.5) * Math.PI / 8.0), dy = Math.sin((y + 0.5) * Math.PI / 8.0);
            double sw = Math.sin((x - y) * Math.PI / 8.0) * 0.5 + Math.cos((x * 2 + y) * Math.PI / 8.0) * 0.5;
            int v = (int) ((sw * 0.5 + 0.5) * 255.0);
            c.set(x, y, pick(pal, v));
            if (Math.abs(sw) < 0.14 || (dx * dy > 0.62)) c.set(x, y, rgb(146, 118, 76));
            else if (hash(x, y, 77) > 247) c.set(x, y, rgb(250, 232, 190));
        }
        return c;
    }

    /** Highland gravel: mixed pebbles. */
    public static MarshintinePixelCanvas gravel() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.fill(rgb(82, 78, 80));
        int[] peb = {rgb(118, 114, 112), rgb(140, 136, 132), rgb(158, 154, 148), rgb(172, 166, 156), rgb(108, 100, 94), rgb(130, 120, 110), rgb(92, 96, 108)};
        for (int cy = 0; cy < 4; cy++) for (int cx = 0; cx < 4; cx++) {
            int ox = cx * 4 + (cy & 1) * 2, oy = cy * 4;
            int col = peb[(int) (hash(cx, cy, 733) % peb.length)];
            for (int dy = 0; dy < 4; dy++) for (int dx = 0; dx < 4; dx++) {
                int px = (ox + dx) & 15, py = (oy + dy) & 15;
                if (dx == 0 || dy == 0) continue; // mortar gap
                int d = (dx == 1 || dy == 1) ? 10 : ((dx == 3 || dy == 3) ? -10 : 0);
                if ((dx == 1 && dy == 1)) d = 22;
                c.set(px, py, shift(col, d + ((hash(px, py, 734) % 9) - 4)));
            }
        }
        return c;
    }

    /** Cobblestone (optionally mossy) built from staggered rounded stones. */
    public static MarshintinePixelCanvas cobble(boolean mossy, int seed) {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.fill(mossy ? rgb(58, 96, 56) : rgb(74, 76, 86));
        int[] stoneCols = {rgb(108, 112, 124), rgb(122, 126, 138), rgb(136, 140, 152), rgb(150, 154, 164), rgb(100, 104, 116)};
        for (int cy = 0; cy < 4; cy++) for (int cx = 0; cx < 4; cx++) {
            int ox = cx * 4 + (cy & 1) * 2, oy = cy * 4;
            int col = stoneCols[(int) (hash(cx, cy, 811 + seed) % stoneCols.length)];
            boolean mossCell = mossy && hash(cx, cy, 877 + seed) > 150;
            for (int dy = 0; dy < 4; dy++) for (int dx = 0; dx < 4; dx++) {
                int px = (ox + dx) & 15, py = (oy + dy) & 15;
                boolean edge = dx == 0 || dy == 0 || (dx == 3 && (dy & 1) == 0);
                if (edge) { c.set(px, py, mossCell ? rgb(74, 128, 68) : (mossy ? rgb(52, 84, 52) : rgb(66, 68, 78))); continue; }
                int d = (dx == 1 && dy == 1) ? 20 : ((dx == 3 || dy == 3) ? -14 : 0);
                if (mossCell && ((dx + dy) & 1) == 0) { c.set(px, py, (hash(px, py, 879) & 1) == 0 ? rgb(88, 148, 78) : rgb(70, 122, 64)); continue; }
                c.set(px, py, shift(col, d + (hash(px, py, 813 + seed) % 11) - 5));
            }
        }
        return c;
    }

    public static MarshintinePixelCanvas mossyCobble() { return cobble(true, 3); }
    public static MarshintinePixelCanvas cobblestone() { return cobble(false, 5); }

    /** Staggered stone/slate brick fill used for extra coherent atlas cells. */
    public static MarshintinePixelCanvas brickTile(int seed, int hueShift) {
        int[] pal = {rgb(104 + hueShift, 104, 114), rgb(118 + hueShift, 118, 128), rgb(132 + hueShift, 132, 142), rgb(146 + hueShift, 146, 156)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        c.fill(rgb(64, 66, 78));
        for (int row = 0; row < 4; row++) {
            int off = (row & 1) * 4;
            for (int bx = 0; bx < 2; bx++) {
                int x0 = bx * 8 + off, y0 = row * 4;
                int base = pal[(int) (hash(bx, row, 1301 + seed) % pal.length)];
                for (int dy = 0; dy < 4; dy++) for (int dx = 0; dx < 8; dx++) {
                    int px = (x0 + dx) & 15, py = (y0 + dy) & 15;
                    if (dy == 3 || dx == 7) continue;
                    int d = dy == 0 ? 12 : (dy == 2 ? -8 : 0);
                    c.set(px, py, shift(base, d + (hash(px, py, 1303 + seed) % 9) - 4));
                }
            }
        }
        return c;
    }

    /** Seamless dirt/path-ish variation for filler cells. */
    public static MarshintinePixelCanvas pathTile(int seed) {
        int[] pal = {rgb(122, 104, 82), rgb(136, 118, 92), rgb(150, 130, 102), rgb(164, 144, 114)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 211 + seed, 40);
        for (int i = 0; i < 16; i++) {
            int x = hash(i, seed, 1501) & 15, y = hash(i, seed + 9, 1502) & 15;
            c.set(x, y, rgb(96, 82, 66));
        }
        return c;
    }

    // ------------------------------------------------------------------ ores, crystal, glass

    static void oreBlobs(MarshintinePixelCanvas c, int[][] blobs, int[] pal) {
        for (int b = 0; b < blobs.length; b++) {
            int cx = blobs[b][0], cy = blobs[b][1], r = blobs[b][2];
            for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
                if (Math.abs(dx) + Math.abs(dy) > r + (hash(b, dx * 7 + dy, 1777) & 1)) continue;
                int px = (cx + dx) & 15, py = (cy + dy) & 15;
                int shade = (dy < 0 ? 1 : (dy > 0 ? -1 : 0));
                int col = pal[Math.min(pal.length - 1, Math.max(0, 1 + shade + (hash(px, py, 1779 + b) % 2)))];
                c.set(px, py, col);
                if (dy == -r + 0 && (dx == 0 || dx == 1)) c.set(px, py, pal[pal.length - 1]);
            }
        }
    }

    public static MarshintinePixelCanvas cobaltOre() {
        MarshintinePixelCanvas c = stone();
        int[] pal = {rgb(28, 58, 142), rgb(44, 92, 196), rgb(72, 128, 236), rgb(132, 188, 255), rgb(214, 236, 255)};
        oreBlobs(c, new int[][]{{3, 4, 2}, {10, 3, 2}, {7, 9, 2}, {12, 12, 1}, {2, 11, 1}}, pal);
        return c;
    }

    public static MarshintinePixelCanvas amethystOre() {
        MarshintinePixelCanvas c = stone();
        int[] pal = {rgb(74, 36, 128), rgb(112, 58, 176), rgb(152, 92, 220), rgb(198, 152, 250), rgb(240, 220, 255)};
        oreBlobs(c, new int[][]{{4, 3, 2}, {11, 5, 2}, {6, 10, 2}, {13, 12, 1}, {2, 12, 1}}, pal);
        return c;
    }

    /** Rose crystal block: faceted glowing pink crystal. */
    public static MarshintinePixelCanvas roseCrystal() {
        int[] pal = {rgb(150, 44, 92), rgb(186, 66, 114), rgb(216, 92, 140), rgb(240, 122, 168), rgb(252, 160, 200), rgb(255, 204, 228)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int diag = (x + y) & 7;
            int v = (diag < 4 ? 96 + diag * 30 : 228 - (diag - 4) * 26) + (hash(x, y, 1881) % 11) - 5;
            c.set(x, y, pick(pal, Math.max(0, Math.min(255, v))));
        }
        // facet ridges
        for (int i = 0; i < 16; i++) {
            c.set(i, (i * 1 + 3) & 15, rgb(132, 38, 82));
            c.set(i, (i + 9) & 15, rgb(255, 196, 224));
        }
        c.rect(0, 0, 15, 0, rgb(255, 186, 218));
        c.rect(0, 15, 15, 15, rgb(140, 40, 86));
        c.rect(0, 0, 0, 15, rgb(248, 150, 192));
        c.rect(15, 0, 15, 15, rgb(154, 46, 96));
        c.rect(2, 2, 3, 2, rgb(255, 228, 242));
        c.rect(2, 3, 2, 4, rgb(255, 216, 236));
        return c;
    }

    /** Clear glass: crisp cut-out frame with diagonal glints (alpha cutout). */
    public static MarshintinePixelCanvas glass() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        int edge = rgb(212, 236, 246), edgeHi = rgb(244, 252, 255), edgeLo = rgb(168, 204, 222);
        c.rect(0, 0, 15, 0, edgeHi);
        c.rect(0, 15, 15, 15, edgeLo);
        c.rect(0, 1, 0, 14, edgeHi);
        c.rect(15, 1, 15, 14, edgeLo);
        c.set(0, 1, 0); c.set(1, 0, 0);
        c.set(15, 1, 0); c.set(1, 15, 0);
        // tiny corner glints + diagonal streak
        c.set(2, 2, edge); c.set(13, 13, edgeLo); c.set(13, 12, edge); c.set(12, 13, edge);
        c.set(4, 4, edgeHi); c.set(5, 3, edgeHi); c.set(3, 5, edge);
        c.set(6, 10, edge); c.set(7, 9, edgeLo);
        c.set(10, 5, edge); c.set(11, 4, edgeHi);
        c.set(9, 12, edgeLo);
        return c;
    }

    /** Highland iron rod breaker block: riveted dark steel plate with vertical rod bars. */
    public static MarshintinePixelCanvas ironRodTile() {
        int[] pal = {rgb(70, 76, 90), rgb(82, 88, 102), rgb(94, 100, 114), rgb(108, 114, 128)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 2011, 30);
        c.frame(0, 0, 15, 15, rgb(52, 56, 68));
        // two iron bars
        for (int y = 1; y < 15; y++) {
            c.set(3, y, rgb(52, 56, 68)); c.set(4, y, rgb(152, 160, 176)); c.set(5, y, rgb(108, 116, 132)); c.set(6, y, rgb(52, 56, 68));
            c.set(9, y, rgb(52, 56, 68)); c.set(10, y, rgb(152, 160, 176)); c.set(11, y, rgb(108, 116, 132)); c.set(12, y, rgb(52, 56, 68));
        }
        for (int[] p : new int[][]{{4, 2}, {10, 2}, {4, 13}, {10, 13}, {1, 8}, {14, 8}}) { c.set(p[0], p[1], rgb(190, 198, 212)); c.set(p[0], p[1] + 1, rgb(60, 64, 78)); }
        return c;
    }

    public static MarshintinePixelCanvas smoothStone() {
        int[] pal = {rgb(142, 146, 154), rgb(152, 156, 164), rgb(160, 164, 172), rgb(168, 172, 180)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 2211, 18);
        for (int i = 0; i < 16; i += 4) { c.set(i, 1, rgb(190, 194, 202)); c.set(1, i + 2, rgb(186, 190, 198)); }
        c.rect(0, 0, 15, 0, rgb(184, 188, 196));
        c.rect(0, 0, 0, 15, rgb(180, 184, 192));
        c.rect(0, 15, 15, 15, rgb(116, 120, 130));
        c.rect(15, 0, 15, 15, rgb(122, 126, 136));
        for (int i = 0; i < 6; i++) c.set(hash(i, 1, 2213) & 15, 1 + (hash(i, 2, 2214) % 14), rgb(174, 178, 186));
        return c;
    }

    public static MarshintinePixelCanvas sulfurStone() {
        int[] stonePal = {rgb(86, 76, 66), rgb(98, 86, 72), rgb(110, 96, 78), rgb(122, 106, 84)};
        MarshintinePixelCanvas c = noiseField(stonePal, 4, 2311, 35);
        int[] sPal = {rgb(150, 110, 30), rgb(196, 152, 40), rgb(228, 190, 64), rgb(248, 226, 104), rgb(255, 248, 176)};
        oreBlobs(c, new int[][]{{4, 6, 2}, {11, 4, 2}, {8, 11, 2}, {13, 12, 1}, {1, 12, 1}}, sPal);
        return c;
    }

    public static MarshintinePixelCanvas lushMoss() {
        int[] pal = {rgb(40, 86, 52), rgb(52, 104, 60), rgb(64, 122, 68), rgb(78, 138, 78), rgb(94, 154, 88), rgb(116, 172, 100)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float f = periodicNoise(x, y, 4, 2411) * 0.7f + periodicNoise(x, y, 8, 2412) * 0.3f;
            int v = (int) (f * 245f) + (hash(x, y, 2413) % 20) - 10;
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            if (f < 0.18f && (hash(x, y, 2414) & 1) == 0) col = rgb(92, 96, 98);
            c.set(x, y, col);
        }
        for (int i = 0; i < 22; i++) {
            int x = hash(i, 21, 2415) & 15, y = hash(i, 22, 2416) & 15;
            int col = (i & 1) == 0 ? rgb(138, 190, 112) : rgb(126, 178, 108);
            c.set(x, y, col); if ((i % 3) == 0) c.set((x + 1) & 15, y, rgb(138, 190, 112));
        }
        return c;
    }

    public static MarshintinePixelCanvas skyCloud() {
        int[] pal = {rgb(196, 214, 236), rgb(214, 228, 244), rgb(232, 242, 252), rgb(246, 250, 255)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float f = periodicNoise(x, y, 4, 2511) * 0.6f + periodicNoise(x, y, 8, 2512) * 0.4f;
            int v = (int) (f * 255f);
            int col = pick(pal, Math.max(0, Math.min(255, v + (hash(x, y, 2513) % 17) - 8)));
            if (f < 0.3f && hash(x, y, 2514) > 110) col = rgb(184, 204, 230);
            c.set(x, y, col);
        }
        // rounded puffs
        for (int[] p : new int[][]{{5, 5, 3}, {10, 8, 3}, {4, 11, 2}}) c.ellipse(p[0], p[1], p[2], 2, rgb(250, 253, 255));
        return c;
    }

    public static MarshintinePixelCanvas snow() {
        int[] pal = {rgb(226, 238, 250), rgb(236, 244, 252), rgb(244, 249, 255), rgb(250, 252, 255)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 2611, 25);
        for (int i = 0; i < 20; i++) c.set(hash(i, 31, 2612) & 15, hash(i, 32, 2613) & 15, rgb(255, 255, 255));
        for (int i = 0; i < 12; i++) c.set(hash(i, 33, 2614) & 15, hash(i, 34, 2615) & 15, rgb(208, 226, 246));
        return c;
    }

    public static MarshintinePixelCanvas thickSnowSide() {
        MarshintinePixelCanvas c = dirt();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int drop = 5 + (hash(x, 0, 2711) % 3);
            if (y <= drop) c.set(x, y, y == drop ? rgb(206, 222, 244) : ((hash(x, y, 2712) & 3) == 0 ? rgb(255, 255, 255) : rgb(238, 246, 254)));
        }
        return c;
    }

    public static MarshintinePixelCanvas wool() {
        int[] pal = {rgb(162, 140, 196), rgb(178, 158, 210), rgb(192, 172, 224), rgb(206, 188, 236), rgb(220, 206, 246)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean warp = ((x + (y / 2) * 2) & 3) < 2;
            int v = nz(x, y, 4, 2811, 45);
            v = warp ? Math.min(255, v + 36) : Math.max(0, v - 24);
            c.set(x, y, pick(pal, v));
            if ((x & 3) == 0 && (y & 1) == 0) c.set(x, y, rgb(146, 122, 182));
            if ((y & 7) == 3 && (x & 3) == 1) c.set(x, y, rgb(228, 216, 250));
        }
        return c;
    }

    public static MarshintinePixelCanvas thatch() {
        int[] pal = {rgb(164, 122, 56), rgb(188, 146, 72), rgb(208, 168, 88), rgb(226, 190, 110), rgb(244, 212, 136)};
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int band = y / 4;
            int sx = (x + (band & 1) * 2) & 15;
            int strand = (sx & 1);
            int v = nz(x * 2, y, 4, 2911, 40) + (strand == 0 ? 30 : -16);
            int col = pick(pal, Math.max(0, Math.min(255, v)));
            if (y % 4 == 3) col = shift(col, -28);
            else if (y % 4 == 0) col = shift(col, 16);
            // serrated straw tips at band edges
            if (y % 4 == 3 && (sx & 2) == 0) col = rgb(148, 106, 46);
            c.set(x, y, col);
        }
        return c;
    }

    public static MarshintinePixelCanvas magma() {
        int[] pal = {rgb(42, 32, 40), rgb(54, 40, 50), rgb(66, 50, 60), rgb(80, 60, 70)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 3011, 40);
        // glowing cracks along periodic paths
        int[] hot = {rgb(168, 52, 26), rgb(228, 86, 30), rgb(248, 134, 42), rgb(255, 188, 66), rgb(255, 236, 144)};
        for (int x = 0; x < 16; x++) {
            int y1 = (int) (Math.sin(x * Math.PI / 4.0) * 3 + 6) & 15;
            int y2 = (int) (Math.cos((x + 2) * Math.PI / 4.0) * 3 + 11) & 15;
            c.set(x, y1, hot[hash(x, 1, 3012) % 4 + 1]);
            if ((x & 1) == 0) c.set(x, (y1 + 1) & 15, hot[2]);
            if ((x & 3) != 1) c.set(x, y2, hot[1 + (hash(x, 2, 3013) % 3)]);
            if ((x & 2) == 0) c.set(x, (y2 + 1) & 15, hot[0]);
            if ((x & 3) == 0) c.set(x, y1, hot[4]);
        }
        for (int[] p : new int[][]{{3, 3}, {10, 4}, {6, 13}, {13, 10}}) {
            c.set(p[0], p[1], rgb(255, 220, 112)); c.set(p[0] + 1, p[1], rgb(248, 134, 42));
            c.set(p[0], p[1] + 1, rgb(228, 86, 30));
        }
        return c;
    }

    public static MarshintinePixelCanvas glowstoneLampTile() {
        int[] pal = {rgb(198, 134, 48), rgb(230, 170, 66), rgb(248, 204, 96), rgb(255, 230, 140), rgb(255, 248, 204)};
        MarshintinePixelCanvas c = noiseField(pal, 4, 3111, 45);
        for (int i = 0; i < 4; i++) {
            int x = 3 + (i % 2) * 8, y = 3 + (i / 2) * 8;
            c.ellipse(x + 1, y + 1, 2, 2, rgb(255, 244, 190));
            c.set(x + 1, y + 1, rgb(255, 255, 232));
        }
        c.frame(0, 0, 15, 15, rgb(154, 102, 40));
        return c;
    }
}
