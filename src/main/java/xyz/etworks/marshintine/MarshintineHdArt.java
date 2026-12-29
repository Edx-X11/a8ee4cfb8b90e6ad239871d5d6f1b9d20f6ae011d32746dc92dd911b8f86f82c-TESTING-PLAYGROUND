package xyz.etworks.marshintine;

/**
 * v0.1.207 hand-tuned full-detail faces. Some of the most-seen faces painted in memory at 16 pixels are repainted
 * here at 64, the sheet's own detail, so they hold up close: granite, calcite, the basalt columns, obsidian, ash, the
 * four stages of copper (block and cut), drystane (and mossy), granite setts, whinstone and sandstone ashlar, gravel, ice,
 * highland bricks, birch bark and log ends, the sideways and mossy timber logs, and the slate, mossy slate and thatch roofs.
 * Every picture tiles seamlessly (its noise repeats on the tile's own period). Painted in memory over the 16-pixel
 * versions; the atlas files are never written, and MarshintineHdTiles leaves these alone because they aren't blocky.
 */
public final class MarshintineHdArt {
    private MarshintineHdArt() {}

    public static final int N = 64;

    public static void paintTerrain(int[] sheet, int w, int cell) {
        put(sheet, w, cell, MarshintineAtlasExt2.T_GRANITE, granite());
        put(sheet, w, cell, MarshintineAtlasExt2.T_CALCITE, calcite());
        put(sheet, w, cell, MarshintineAtlasExt2.T_BASALT_SIDE, basaltSide());
        put(sheet, w, cell, MarshintineAtlasExt2.T_BASALT_TOP, basaltTop());
        put(sheet, w, cell, MarshintineAtlasExt3.T_OBSIDIAN, obsidian());
        put(sheet, w, cell, MarshintineAtlasExt3.T_ASH, ash());
        for (int st = 0; st < 4; st++) {
            put(sheet, w, cell, MarshintineGlassworks2.T_BLOCK + st, copper(st, false));
            put(sheet, w, cell, MarshintineGlassworks2.T_CUT + st, copper(st, true));
        }
        put(sheet, w, cell, MarshintineFlatBlocks.T_DRYSTANE, drystane(false));
        put(sheet, w, cell, MarshintineFlatBlocks.T_MOSSY, drystane(true));
        put(sheet, w, cell, MarshintineFlatBlocks.T_SETTS, setts());
        put(sheet, w, cell, MarshintineFlatBlocks.T_WHIN, ashlar(new double[]{70, 76, 86}, 0.9, 71));
        put(sheet, w, cell, MarshintineFlatBlocks.T_SANDSTONE, ashlar(new double[]{204, 170, 118}, 1.1, 81));
        putXY(sheet, w, cell, 3, 1, gravel());     /* highland gravel */
        putXY(sheet, w, cell, 9, 13, ice());       /* ice (see-through, as before) */
        putXY(sheet, w, cell, 11, 13, bricks());   /* highland bricks */
        int[] birch = birchBark();
        put(sheet, w, cell, MarshintineAtlasExt2.T_BIRCH_BARK, birch);
        put(sheet, w, cell, MarshintineAtlasExt2.T_BIRCH_BARK_H, turned(birch));
        put(sheet, w, cell, MarshintineAtlasExt2.T_BIRCH_TOP, birchTop());
        if (cell == N) {   /* the sideways timber log: the sheet's own full-detail bark, turned, instead of a 16-pixel copy */
            int[] lt = MarshintineAtlasMap.builtinTile(4, 1);
            int[] bark = new int[N * N];
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) bark[y * N + x] = sheet[(lt[1] * cell + y) * w + lt[0] * cell + x];
            put(sheet, w, cell, MarshintineAtlasExt2.T_LOG_BARK_H, turned(bark));
            put(sheet, w, cell, MarshintineAtlasExt2.T_LOG_MOSSY, mossOver(turned(bark)));
        }
        put(sheet, w, cell, MarshintineAtlasExt.T_ROOF_DARK, slates(false));
        put(sheet, w, cell, MarshintineAtlasExt.T_ROOF_MOSSY, slates(true));
        put(sheet, w, cell, MarshintineAtlasExt.T_ROOF_THATCH, thatch());
        put(sheet, w, cell, MarshintineAtlasExt2.T_DARK_BRICKS, darkBricks());   /* v0.1.208 */
        put(sheet, w, cell, MarshintineAtlasExt2.T_MEGALITH, megalith());
        put(sheet, w, cell, MarshintineAtlasExt2.T_GRAVISAND, gravisand());
        if (cell == N) {   /* v0.1.209 the glass family at full detail, from the sheet's own 64-pixel glass (its frame and streaks) */
            int[] gt = MarshintineAtlasMap.terrainTile(MarshintineGlassworks.GLASS, 1);
            if (gt != null && gt[1] < 16) {
                int[] base = new int[N * N]; int seen = 0;
                for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) { int c = sheet[(gt[1] * cell + y) * w + gt[0] * cell + x]; base[y * N + x] = c; if ((c >>> 24) != 0) seen++; }
                if (seen > 64) for (int g = 0; g < MarshintineGlassworks.GLASSES; g++) put(sheet, w, cell, MarshintineGlassworks.TILE_FIRST + g, glass(g, base));
            }
        }
        MarshintineHdArt2.paintTerrain(sheet, w, cell);   /* v0.1.213 metalwork and doors remastered */
    }

    static int argb(int a, double r, double g, double b) { return (Math.max(0, Math.min(255, a)) << 24) | (c(r) << 16) | (c(g) << 8) | c(b); }
    static int mixc(int a, int b, double t) {
        return 0xFF000000 | (c(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t) << 16) | (c(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t) << 8) | c((a & 255) * (1 - t) + (b & 255) * t);
    }

    /**
     * v0.1.209 one glass at 64 pixels: the same kinds as MarshintineGlassworks.face16 (rippled, frosted, crown,
     * diamond-leaded, reinforced, old, then the tints), drawn over the sheet's own glass frame and streaks.
     */
    static int[] glass(int g, int[] base) {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int c = base[y * N + x], al = c >>> 24;
            boolean fr = al >= 200, streak = !fr && al > 40;
            double fx = x / 4.0, fy = y / 4.0;
            int out;
            switch (g) {
                case 0 -> {   /* rippled: soft wandering bands of light */
                    double band = ((fy * 3 + 2.2 * Math.sin(fx * 0.9)) % 5 + 5) % 5;
                    double lit = Math.max(0, 1 - Math.abs(band - 0.5) / 1.2);
                    out = fr ? c : argb(34 + (int) (lit * 130), 207 + lit * 37, 228 + lit * 23, 236 + lit * 19);
                }
                case 1 -> {   /* frosted: milky and finely grained */
                    double n = lattice(x, y, N, 301) * 0.6 + vnoise(x, y, 16, 302) * 0.4;
                    out = fr ? c : argb(172 + (int) (n * 30), 233 + n * 22, 240 + n * 15, 242 + n * 13);
                }
                case 2 -> {   /* crown: a bullseye knot with rings round it */
                    double r = Math.hypot(fx - 7.9, fy - 7.9);
                    if (fr) out = c;
                    else if (r < 1.8) out = argb(224, 156, 200, 180);
                    else if (r < 2.6) out = argb(176, 200, 228, 216);
                    else { double ring = Math.sin(r * Math.PI * 1.4) * 0.5 + 0.5; out = argb(48 + (int) (ring * 56), 216 + ring * 12, 236 + ring * 6, 240 + ring * 4); }
                    if (!fr && streak) out = argb(184, 255, 255, 255);
                }
                case 3 -> {   /* diamond-leaded: small quarries in dark lead cames */
                    double u = ((fx + fy) % 6 + 6) % 6, v = ((fx - fy) % 6 + 6) % 6;
                    boolean came = u < 0.55 || v < 0.55;
                    double shine = Math.max(0, 1 - Math.abs(u - 1.4) / 0.8) * (v > 2.5 ? 1 : 0);
                    out = fr ? 0xFF3A3D42 : came ? (u < 0.25 || v < 0.25 ? 0xFF3E4248 : 0xFF2A2D32) : argb(56 + (int) (shine * 100), 214 + shine * 28, 232 + shine * 18, 238 + shine * 17);
                }
                case 4 -> {   /* reinforced: a fine square wire grid cast in */
                    boolean wire = Math.abs((fx % 4) - 2.25) < 0.3 || Math.abs((fy % 4) - 2.25) < 0.3;
                    out = fr ? c : wire ? 0xFF6E747C : streak ? argb(160, 255, 255, 255) : argb(64, 216, 230, 236);
                }
                case 5 -> {   /* old: green, wavy, full of seed bubbles */
                    boolean seedb = lattice(x, y, N, 311) > 0.985;
                    double wave = Math.sin((fy + fx * 0.4) * 0.8) * 1.5;
                    double band = Math.max(0, 1 - Math.abs(((fx + wave) % 5 + 5) % 5 - 0.5) / 0.7);
                    out = fr ? mixc(c | 0xFF000000, 0xFF8FB89A, 0.45) : seedb ? argb(216, 242, 255, 244) : argb(88 + (int) (band * 56), 136 + band * 32, 184 + band * 26, 152 + band * 24);
                }
                default -> {  /* a tint: stained right through, the frame and highlights kept */
                    int rgb = MarshintineGlassworks.TINT_RGB[g - MarshintineGlassworks.KINDS];
                    double var = (vnoise(x, y, 8, 321) - 0.5) * 0.12;
                    if (fr) out = mixc(c | 0xFF000000, 0xFF000000 | rgb, 0.45);
                    else if (streak) { int m = mixc(0xFFFFFFFF, 0xFF000000 | rgb, 0.35); out = (200 << 24) | (m & 0xFFFFFF); }
                    else out = argb(132, ((rgb >> 16) & 255) * (1 + var), ((rgb >> 8) & 255) * (1 + var), (rgb & 255) * (1 + var));
                }
            }
            t[y * N + x] = out;
        }
        return t;
    }

    /** A picture turned a quarter, as MarshintineAtlasExt2.turned turns the 16-pixel ones. */
    static int[] turned(int[] src) { int[] t = new int[N * N]; for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) t[y * N + x] = src[x * N + (N - 1 - y)]; return t; }

    /** As put, for a face of the sheet's first sixteen rows, by column and row. */
    static void putXY(int[] sheet, int w, int cell, int col, int row, int[] px) {
        int x0 = col * cell, y0 = row * cell;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int i = (y0 + y) * w + x0 + x;
            if (i >= 0 && i < sheet.length) sheet[i] = px[(y * N / cell) * N + (x * N / cell)];
        }
    }

    /** Paints a 64 x 64 picture into a face of the sheet, resampled when the sheet's faces are another size. */
    static void put(int[] sheet, int w, int cell, int tile, int[] px) {
        int[] t = MarshintineAtlasExt.tile(tile);
        int x0 = t[0] * cell, y0 = t[1] * cell;
        for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
            int i = (y0 + y) * w + x0 + x;
            if (i >= 0 && i < sheet.length) sheet[i] = px[(y * N / cell) * N + (x * N / cell)];
        }
    }

    // ---- noise that repeats on the tile -------------------------------------------------------------------------------
    static double lattice(int x, int y, int p, int seed) {
        x = Math.floorMod(x, p); y = Math.floorMod(y, p);
        int h = x * 73856093 ^ y * 19349663 ^ seed * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return (h & 0xFFFF) / 65535.0;
    }
    /** Smooth value noise with {@code p} cells across the tile (so it wraps). */
    static double vnoise(double x, double y, int p, int seed) {
        double fx = x * p / N, fy = y * p / N;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy);
        double u = fx - ix, v = fy - iy;
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        double a = lattice(ix, iy, p, seed), b = lattice(ix + 1, iy, p, seed), c = lattice(ix, iy + 1, p, seed), d = lattice(ix + 1, iy + 1, p, seed);
        return (a + (b - a) * u) * (1 - v) + (c + (d - c) * u) * v;
    }
    static double fbm(double x, double y, int p, int oct, int seed) {
        double s = 0, amp = 0.5, tot = 0;
        for (int o = 0; o < oct; o++) { s += vnoise(x, y, p << o, seed + o * 31) * amp; tot += amp; amp *= 0.5; }
        return s / tot;
    }
    static int rgb(double r, double g, double b) { return 0xFF000000 | (c(r) << 16) | (c(g) << 8) | c(b); }
    static int c(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }

    // ---- the faces ------------------------------------------------------------------------------------------------------
    /** Granite: a pinkish-grey ground of interlocking grains, with black mica, white quartz and salmon feldspar. */
    static int[] granite() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double base = fbm(x, y, 4, 4, 11);
            double grain = vnoise(x, y, 16, 12) * 0.7 + vnoise(x, y, 32, 15) * 0.3, grain2 = vnoise(x, y, 8, 13) * 0.75 + vnoise(x, y, 32, 16) * 0.25;
            double r = 150 + base * 40, g = 128 + base * 34, b = 124 + base * 30;
            if (grain2 > 0.70) { r = 196 + grain * 20; g = 132 + grain * 14; b = 112 + grain * 10; }   /* feldspar */
            if (grain > 0.78) { r = 226; g = 222; b = 216; }                                            /* quartz */
            else if (grain < 0.20) { r = 40 + grain * 60; g = 36 + grain * 50; b = 40 + grain * 50; }  /* mica */
            double fine = lattice(x, y, N, 14) - 0.5;
            t[y * N + x] = rgb(r * (1 + fine * 0.10), g * (1 + fine * 0.10), b * (1 + fine * 0.10));
        }
        return t;
    }

    /** Calcite: chalky white with soft grey bands and a few faint veins. */
    static int[] calcite() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double warp = fbm(x, y, 2, 3, 21) * 10;
            double band = Math.sin((y + warp) * Math.PI * 2 / 16) * 0.5 + 0.5;
            double cloud = fbm(x, y, 4, 4, 22);
            double v = 214 + cloud * 26 - band * 14;
            double vein = Math.abs(fbm(x, y, 4, 3, 23) - 0.5);
            if (vein < 0.012) v -= 18;
            double fine = (lattice(x, y, N, 24) - 0.5) * 8;
            t[y * N + x] = rgb(v + fine, v + fine - 1, v + fine - 6);
        }
        return t;
    }

    /** Basalt columns from the side: four dark columns split by joints, each with a lit edge, and a cross-crack. */
    static int[] basaltSide() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int col = x / 16, cx = x % 16;
            double tex = fbm(x, y, 4, 4, 31 + col), pit = lattice(x, y, N, 32);
            double v = 58 + tex * 26 + col % 2 * 5;
            if (cx == 0) v = 26;                       /* the joint */
            else if (cx == 1) v += 18;                  /* lit edge */
            else if (cx == 15) v -= 12;                 /* shaded edge */
            int crack = (col * 23 + 9) % N;
            if (Math.abs(y - crack) == 0 && cx > 0) v = 30;
            else if (y - crack == 1 && cx > 0) v += 10;
            if (pit < 0.05) v -= 18;                    /* gas pits */
            t[y * N + x] = rgb(v, v, v + 5);
        }
        return t;
    }

    /** A basalt column's end: a hexagon with a lighter rim, its neighbours' edges at the corners. */
    static int[] basaltTop() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double dx = Math.abs(x - 31.5), dy = Math.abs(y - 31.5);
            double hex = Math.max(dx * 0.866 + dy * 0.5, dy);   /* distance to a hexagon's edge */
            double tex = fbm(x, y, 4, 4, 41);
            double v = 62 + tex * 24;
            if (hex > 29 && hex < 31.5) v = 28;               /* the joint round it */
            else if (hex > 26 && hex <= 29) v += 16;          /* the worn rim */
            else if (hex >= 31.5) v = 54 + tex * 20;          /* the next columns */
            if (lattice(x, y, N, 42) < 0.04) v -= 16;
            t[y * N + x] = rgb(v, v, v + 5);
        }
        return t;
    }

    /** Obsidian: near-black volcanic glass with violet flow streaks and bright glints. */
    static int[] obsidian() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double warp = fbm(x, y, 2, 3, 51) * 22;
            double streak = Math.pow(Math.max(0, Math.sin((y + warp) * Math.PI * 2 / 21.333)), 10) * (0.5 + fbm(x, y, 4, 2, 52));
            double r = 18 + streak * 46, g = 12 + streak * 24, b = 28 + streak * 70;
            double glint = lattice(x, y, N, 53);
            if (glint > 0.997) { r = 200; g = 186; b = 236; }
            else if (glint > 0.99) { r += 30; g += 22; b += 40; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Ash: soft grey powder in drifts, with darker cinders and the odd pale fleck. */
    static int[] ash() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double drift = fbm(x, y, 4, 4, 61), fine = lattice(x, y, N, 62);
            double v = 104 + drift * 40 + (fine - 0.5) * 14;
            if (fine < 0.06) v = 52 + fine * 200;   /* cinders */
            else if (fine > 0.97) v = 184;          /* pale flecks */
            t[y * N + x] = rgb(v, v - 2, v - 5);
        }
        return t;
    }

    /** Copper at one of four stages (bright, tarnished, weathered, verdigris): mottled metal under a creeping patina. */
    static int[] copper(int stage, boolean cut) {
        double[][] metal = {{200, 112, 72}, {176, 104, 78}, {150, 112, 88}, {116, 120, 100}};
        double[] patina = {92, 170, 140};
        double creep = new double[]{0.0, 0.18, 0.48, 0.82}[stage];
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double mot = fbm(x, y, 4, 4, 91 + stage), brush = vnoise(x, y * 0.25, 32, 92) * 0.5 + 0.5;
            double[] m = metal[stage];
            double k = 0.86 + mot * 0.26 + (brush - 0.5) * 0.06;
            double r = m[0] * k, g = m[1] * k, b = m[2] * k;
            double pat = fbm(x, y, 8, 3, 93) * 0.7 + fbm(x, y, 16, 2, 94) * 0.3;
            double amount = Math.max(0, Math.min(1, (pat - (1 - creep) * 0.9) * 4 + creep * 0.3));
            if (stage == 0) amount = 0;
            r = r * (1 - amount) + patina[0] * (0.9 + mot * 0.2) * amount;
            g = g * (1 - amount) + patina[1] * (0.9 + mot * 0.2) * amount;
            b = b * (1 - amount) + patina[2] * (0.9 + mot * 0.2) * amount;
            if (cut) {   /* four cut panels: a dark seam, a lit edge on the top and left, a shaded one on the bottom and right */
                int px = x % 32, py = y % 32;
                double e = 1;
                if (px == 0 || py == 0) e = 0.55; else if (px == 1 || py == 1) e = 1.16; else if (px == 31 || py == 31) e = 0.82;
                r *= e; g *= e; b *= e;
            } else {     /* a block: a soft bevel round the edge */
                double e = 1;
                if (x == 0 || y == 0) e = 1.14; else if (x == N - 1 || y == N - 1) e = 0.78; else if (x == 1 || y == 1) e = 1.06;
                r *= e; g *= e; b *= e;
            }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** The nearest and second-nearest feature points of a tileable cell pattern, stretched sideways. */
    static double[] cells(double x, double y, int gx, int gy, double stretch, int seed) {
        double best = 1e9, second = 1e9; int id = 0;
        double cw = (double) N / gx, ch = (double) N / gy;
        int cx = (int) Math.floor(x / cw), cy = (int) Math.floor(y / ch);
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int qx = cx + i, qy = cy + j;
            int wx = Math.floorMod(qx, gx), wy = Math.floorMod(qy, gy);   /* the jitter wraps with the tile */
            double ox = (qx + 0.15 + 0.7 * lattice(wx, wy, 100000, seed)) * cw;
            double oy = (qy + 0.15 + 0.7 * lattice(wx, wy, 100000, seed + 1)) * ch;
            double dx = (x - ox) / stretch, dy = y - oy, d = Math.sqrt(dx * dx + dy * dy);
            if (d < best) { second = best; best = d; id = Math.floorMod(qx, gx) * 131 + Math.floorMod(qy, gy) * 17; }
            else if (d < second) second = d;
        }
        return new double[]{best, second, id};
    }

    /** Drystane: flat field stones laid without mortar, dark gaps between them; mossy adds green on the tops. */
    static int[] drystane(boolean mossy) {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double[] c = cells(x, y, 4, 6, 2.5, 101);
            double gap = c[1] - c[0];
            double tone = lattice((int) c[2], 0, 100000, 102);
            double tex = fbm(x, y, 8, 3, 103);
            double v = (104 + tone * 44 + tex * 26) * (1.08 - Math.min(1, c[0] / 9.0) * 0.18);   /* each stone a little rounded */
            double r = v * 0.98, g = v * 0.97, b = v * 0.94;
            if (gap < 0.9) { r = 30; g = 28; b = 26; }
            else if (gap < 1.8) { r *= 0.74; g *= 0.74; b *= 0.74; }
            if (mossy) {
                double moss = fbm(x, y, 4, 4, 104);
                if (moss > 0.56 && gap >= 0.9) { double a = Math.min(1, (moss - 0.56) * 5); r = r * (1 - a) + 74 * a; g = g * (1 - a) + 112 * a; b = b * (1 - a) + 46 * a; }
            }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Granite setts: rows of squared cobbles, each a little different, set in dark joints. */
    static int[] setts() {
        int[] t = new int[N * N];
        int[] g = granite();
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int row = y / 16, off = row % 2 == 0 ? 0 : 8, sx = Math.floorMod(x + off, 16), sy = y % 16;
            int stone = Math.floorMod(x + off, N) / 16 + row * 4;
            double tone = 0.82 + lattice(stone, 0, 1000, 111) * 0.3;
            int c = g[y * N + x];
            double r = ((c >> 16) & 255) * tone * 0.92, gg = ((c >> 8) & 255) * tone * 0.92, b = (c & 255) * tone * 0.95;
            int edge = Math.min(Math.min(sx, 15 - sx), Math.min(sy, 15 - sy));
            if (edge == 0) { r = 34; gg = 32; b = 32; }
            else if (edge == 1) { double e = (sx == 1 || sy == 1) ? 1.12 : 0.78; r *= e; gg *= e; b *= e; }
            t[y * N + x] = rgb(r, gg, b);
        }
        return t;
    }

    /** Ashlar: cut blocks in running bond with fine joints and a little bedding in the stone. */
    static int[] ashlar(double[] base, double grit, int seed) {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int row = y / 16, off = row % 2 == 0 ? 0 : 16, bx = Math.floorMod(x + off, 32), by = y % 16;
            int block = Math.floorMod(x + off, N) / 32 + row * 2;
            double tone = 0.92 + lattice(block, 0, 1000, seed) * 0.12;
            double bed = Math.sin((y + fbm(x, y, 2, 2, seed + 1) * 6) * Math.PI * 2 / 5.33) * 0.03;
            double tex = (fbm(x, y, 8, 3, seed + 2) - 0.5) * 0.16 * grit + (lattice(x, y, N, seed + 3) - 0.5) * 0.06 * grit;
            double k = tone + bed + tex;
            double r = base[0] * k, g = base[1] * k, b = base[2] * k;
            if (bx == 0 || by == 0) { r *= 0.52; g *= 0.52; b *= 0.52; }
            else if (bx == 1 || by == 1) { r *= 1.10; g *= 1.10; b *= 1.10; }
            else if (bx == 31 || by == 15) { r *= 0.84; g *= 0.84; b *= 0.84; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Gravel: a bed of rounded pebbles in greys and browns, each lit from the upper left, in dark grit. */
    static int[] gravel() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double[] c = cells(x, y, 9, 9, 1.0, 121);
            double gap = c[1] - c[0];
            double tone = lattice((int) c[2], 1, 100000, 122), hue = lattice((int) c[2], 2, 100000, 123);
            double v = 84 + tone * 66;
            double r = v * (1.0 + (hue - 0.5) * 0.14), g = v * (0.98 + (hue - 0.5) * 0.06), b = v * (0.95 - (hue - 0.5) * 0.10);
            double light = 1.0 - c[0] / 6.0 * 0.35;
            double sx = vnoise(x - 1, y - 1, 64, 124);
            r *= light * (0.94 + sx * 0.12); g *= light * (0.94 + sx * 0.12); b *= light * (0.94 + sx * 0.12);
            if (gap < 1.2) { r = 46; g = 42; b = 38; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Ice: pale blue, see-through as before, with long white fracture lines and a few trapped bubbles. */
    static int[] ice() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double cloud = fbm(x, y, 4, 4, 131);
            double r = 168 + cloud * 30, g = 208 + cloud * 26, b = 238 + cloud * 14;
            int a = 160 + (int) (cloud * 24);
            double crack = Math.abs(fbm(x, y, 2, 4, 132) - 0.5), crack2 = Math.abs(fbm(x, y, 4, 3, 133) - 0.5);
            if (crack < 0.010 || crack2 < 0.008) { r = 236; g = 246; b = 255; a = 205; }
            else if (crack < 0.022) { r += 14; g += 12; b += 6; }
            double bub = lattice(x, y, N, 134);
            if (bub > 0.996) { r = 250; g = 252; b = 255; a = 215; }
            t[y * N + x] = ((a & 255) << 24) | (c(r) << 16) | (c(g) << 8) | c(b);
        }
        return t;
    }

    /** Highland bricks: fired clay in running bond, each brick its own shade, with pitted faces and pale mortar. */
    static int[] bricks() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int row = y / 8, off = row % 2 == 0 ? 0 : 8, bx = Math.floorMod(x + off, 16), by = y % 8;
            int brick = Math.floorMod(x + off, N) / 16 + row * 4;
            double tone = 0.84 + lattice(brick, 3, 1000, 141) * 0.28, burn = lattice(brick, 4, 1000, 142);
            double tex = (fbm(x, y, 16, 2, 143) - 0.5) * 0.18 + (lattice(x, y, N, 144) - 0.5) * 0.08;
            double r = 176 * (tone + tex), g = (108 - burn * 18) * (tone + tex), b = (86 - burn * 16) * (tone + tex);
            if (bx == 0 || by == 0) { double m = 150 + lattice(x, y, N, 145) * 30; r = m; g = m * 0.96; b = m * 0.9; }
            else if (bx == 15 || by == 7) { r *= 0.80; g *= 0.80; b *= 0.80; }
            else if (bx == 1 || by == 1) { r *= 1.08; g *= 1.08; b *= 1.08; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Birch bark: chalk-white with grey shading, dark lenticel dashes across the trunk and the odd black scar. */
    static int[] birchBark() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double sheen = fbm(x, y, 4, 3, 151), peel = vnoise(x * 0.5, y * 2, 16, 152);
            double v = 218 + sheen * 26 - Math.abs(x - 31.5) * 0.25;
            double r = v, g = v - 2, b = v - 10;
            if (peel > 0.78) { r -= 18; g -= 16; b -= 14; }   /* curling papery strips */
            double dash = vnoise(x * 0.25, y * 2, 8, 153);
            if (dash > 0.74) { r = 46 + dash * 20; g = 42 + dash * 18; b = 40 + dash * 16; }   /* lenticels */
            double sx = x - 20, sy = y - 40, scar = Math.abs(sx) * 0.9 + Math.abs(sy) * 1.6;
            if (scar < 5.5) { r = 28; g = 26; b = 26; }
            double sx2 = x - 48, sy2 = y - 12, scar2 = Math.abs(sx2) * 1.1 + Math.abs(sy2) * 1.9;
            if (scar2 < 4.0) { r = 34; g = 32; b = 30; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** A birch log's end: pale wood rings round a darker heart, inside a thin white-and-black bark rim. */
    static int[] birchTop() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double dx = x - 31.5, dy = y - 31.5, d = Math.sqrt(dx * dx + dy * dy) + fbm(x, y, 4, 2, 161) * 3;
            double ring = Math.sin(d * 0.9) * 0.5 + 0.5;
            double r = 214 - ring * 22 - Math.max(0, 8 - d) * 4, g = 184 - ring * 22 - Math.max(0, 8 - d) * 4, b = 136 - ring * 18;
            double edge = Math.max(Math.abs(dx), Math.abs(dy));
            if (edge > 29.5) { double v = 226 + fbm(x, y, 8, 2, 162) * 20; r = v; g = v - 2; b = v - 8; if (lattice(x, y, N, 163) > 0.8) { r = 50; g = 46; b = 44; } }
            else if (edge > 28.5) { r *= 0.78; g *= 0.78; b *= 0.78; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Soft green moss spread over the top of a picture (a fallen log). */
    static int[] mossOver(int[] src) {
        int[] t = src.clone();
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double m = fbm(x, y, 4, 4, 171);
            if (m < 0.42) continue;
            double a = Math.min(1, (m - 0.42) * 4), tuft = lattice(x, y, N, 172) * 0.25 + 0.88;
            int c = src[y * N + x];
            double r = ((c >> 16) & 255) * (1 - a) + 78 * tuft * a, g = ((c >> 8) & 255) * (1 - a) + 118 * tuft * a, b = (c & 255) * (1 - a) + 46 * tuft * a;
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Roof slates: rows of overlapping dark slates, each shadowed along its lower edge; mossy grows green in the laps. */
    static int[] slates(boolean mossy) {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int row = y / 8, off = row % 2 == 0 ? 0 : 6, sx = Math.floorMod(x + off, 12), sy = y % 8;
            int slate = Math.floorMod(x + off, N) / 12 + row * 6;
            double tone = 0.86 + lattice(slate, 5, 1000, 181) * 0.26;
            double tex = (fbm(x, y, 16, 2, 182) - 0.5) * 0.14;
            double v = 74 * (tone + tex);
            double r = v * 0.92, g = v * 0.98, b = v * 1.1;
            if (sy == 7) { r *= 0.45; g *= 0.45; b *= 0.45; }        /* the lap's shadow */
            else if (sy == 0) { r *= 1.18; g *= 1.18; b *= 1.18; }   /* the slate's lit lower edge above */
            if (sx == 0) { r *= 0.6; g *= 0.6; b *= 0.6; }
            if (mossy) {
                double m = fbm(x, y, 4, 4, 183) + (sy >= 5 ? 0.12 : 0);
                if (m > 0.58) { double a = Math.min(1, (m - 0.58) * 4); r = r * (1 - a) + 70 * a; g = g * (1 - a) + 104 * a; b = b * (1 - a) + 44 * a; }
            }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** Thatch: combed straw running down the roof, golden on top and darker in the bound courses. */
    static int[] thatch() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double strand = vnoise(x * 1.0, y * 0.12, 64, 191) * 0.6 + vnoise(x * 1.0, y * 0.2, 32, 192) * 0.4;
            double course = (y % 16) / 16.0;
            double shade = 0.78 + course * 0.3;
            double r = (150 + strand * 70) * shade, g = (112 + strand * 56) * shade, b = (54 + strand * 26) * shade;
            if (y % 16 == 15) { r *= 0.62; g *= 0.62; b *= 0.62; }
            if (lattice(x, y, N, 193) > 0.985) { r += 30; g += 26; b += 12; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** v0.1.208 dark slate bricks: dressed Dwarven work, long thin bricks tightly jointed, each with a faint sheen. */
    static int[] darkBricks() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int row = y / 16, off = row % 2 == 0 ? 0 : 16, bx = Math.floorMod(x + off, 32), by = y % 16;
            int brick = Math.floorMod(x + off, N) / 32 + row * 2;
            double tone = 0.9 + lattice(brick, 7, 1000, 201) * 0.18, tex = (fbm(x, y, 8, 3, 202) - 0.5) * 0.18;
            double sheen = Math.max(0, 1 - Math.abs(by - 4) / 3.0) * 0.06;
            double v = 54 * (tone + tex + sheen);
            double r = v * 0.95, g = v * 0.96, b = v * 1.12;
            if (bx == 0 || by == 0) { r = 24; g = 24; b = 30; }
            else if (by == 1 || bx == 1) { r *= 1.22; g *= 1.22; b *= 1.22; }
            else if (by == 15 || bx == 31) { r *= 0.8; g *= 0.8; b *= 0.8; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** v0.1.208 a standing stone's face: weathered grey, lichen in pale green and gold, a faded spiral carving. */
    static int[] megalith() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double tex = fbm(x, y, 4, 5, 211), pit = lattice(x, y, N, 212);
            double v = 96 + tex * 46;
            double r = v * 0.96, g = v, b = v * 1.04;
            if (pit < 0.06) { r *= 0.82; g *= 0.82; b *= 0.82; }
            double dx = x - 31.5, dy = y - 31.5, rad = Math.sqrt(dx * dx + dy * dy), ang = Math.atan2(dy, dx);
            double turn = rad - (ang + Math.PI) / (2 * Math.PI) * 7.0;
            double groove = Math.abs(((turn % 7.0) + 7.0) % 7.0 - 3.5);
            if (rad > 3 && rad < 25 && groove < 0.9) { r *= 0.70; g *= 0.70; b *= 0.72; }           /* the carving, worn */
            else if (rad > 3 && rad < 25 && groove < 1.5) { r *= 1.08; g *= 1.08; b *= 1.08; }   /* its lit edge */
            double lich = fbm(x, y, 8, 3, 213);
            if (lich > 0.70) { double a = Math.min(1, (lich - 0.70) * 6); boolean gold = vnoise(x, y, 4, 214) > 0.6; r = r * (1 - a) + (gold ? 186 : 150) * a; g = g * (1 - a) + (gold ? 160 : 168) * a; b = b * (1 - a) + (gold ? 74 : 106) * a; }
            t[y * N + x] = rgb(r, g, b);
        }
        return t;
    }

    /** v0.1.208 gravisand: fine grey-violet sand with dark, heavy grains and the odd glint. */
    static int[] gravisand() {
        int[] t = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            double drift = fbm(x, y, 4, 3, 221), g = lattice(x, y, N, 222), g2 = vnoise(x, y, 32, 223);
            double v = 128 + drift * 26 + (g - 0.5) * 18;
            double r = v * 1.0, gg = v * 0.95, b = v * 1.1;
            if (g2 > 0.82 || g < 0.07) { r = 66; gg = 62; b = 80; }
            else if (g > 0.985) { r = 210; gg = 204; b = 228; }
            t[y * N + x] = rgb(r, gg, b);
        }
        return t;
    }
}
