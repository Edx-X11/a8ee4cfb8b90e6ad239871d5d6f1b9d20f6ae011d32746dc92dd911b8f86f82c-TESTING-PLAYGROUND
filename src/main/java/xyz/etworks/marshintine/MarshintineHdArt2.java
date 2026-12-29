package xyz.etworks.marshintine;

/**
 * v0.1.213 Metalwork and Doors at full detail. The last named faces still on 16-pixel art (bars in nine metals, copper
 * glass, copper doors and trapdoors in their four weathering stages, the glass doors and trapdoors, the timber door and
 * the drystane coping) are remastered here: each keeps its own design (the 16-pixel picture is doubled twice with
 * Scale2x, so every bar, pane and plank stays where it was), then gains what a 64-pixel face has: bevelled edges lit from
 * the upper left, and its material's own surface (brushed metal, verdigris in the crevices, wood grain, streaked glass,
 * stone grain). Runs last in {@link MarshintineHdArt#paintTerrain}, on the game's own 64-pixel sheet only.
 */
public final class MarshintineHdArt2 {
    private MarshintineHdArt2() { }

    static final int N = MarshintineHdArt.N;
    public static final int STONE = 0, IRON = 1, COPPER = 2, BRIGHT = 3, WOOD = 4;

    /** {tile, material, copper stage}. */
    public static final int[][] FACES = faces();
    static int[][] faces() {
        java.util.List<int[]> l = new java.util.ArrayList<>();
        int G = 0;
        l.add(new int[]{MarshintineFlatBlocks.T_COPING_TOP, STONE, 0});
        l.add(new int[]{MarshintineFlatBlocks.T_COPING_SIDE, STONE, 0});
        l.add(new int[]{MarshintineFlatBlocks.T_MOSSY + 1, STONE, 0});   /* the mossy drystane's top (tile 263) */
        l.add(new int[]{286, IRON, 0});                                   /* wrought iron bars */
        for (int s = 0; s < 4; s++) l.add(new int[]{287 + s, COPPER, s}); /* copper bars by stage */
        for (int s = 0; s < 4; s++) {
            l.add(new int[]{MarshintineGlassworks2.T_CGLASS + s, COPPER, s});
            l.add(new int[]{MarshintineGlassworks2.T_DOOR_TOP + s, COPPER, s});
            l.add(new int[]{MarshintineGlassworks2.T_DOOR_BOT + s, COPPER, s});
            l.add(new int[]{MarshintineGlassworks2.T_TRAP + s, COPPER, s});
        }
        l.add(new int[]{MarshintineGlassworks2.T_BARS, BRIGHT, 0});       /* rose gold */
        l.add(new int[]{MarshintineGlassworks2.T_BARS + 1, BRIGHT, 1});   /* heartsteel */
        l.add(new int[]{MarshintineGlassworks2.T_BARS + 2, BRIGHT, 2});   /* voidsilver */
        l.add(new int[]{MarshintineGlassworks2.T_BARS + 3, IRON, 1});     /* rusted iron */
        int gt = MarshintineGlassworks2.T_GDOOR_TOP, gb = MarshintineGlassworks2.T_GDOOR_BOT, gtr = MarshintineGlassworks2.T_GTRAP;
        l.add(new int[]{gt, WOOD, 0}); l.add(new int[]{gt + 1, WOOD, 0}); l.add(new int[]{gt + 2, IRON, 0});
        l.add(new int[]{gb, WOOD, 0}); l.add(new int[]{gb + 1, WOOD, 0}); l.add(new int[]{gb + 2, IRON, 0});
        l.add(new int[]{gtr, WOOD, 0}); l.add(new int[]{gtr + 1, IRON, 0});
        l.add(new int[]{MarshintineDoorArt.T_TOP, WOOD, 0});
        l.add(new int[]{MarshintineDoorArt.T_BOTTOM, WOOD, 0});
        return l.toArray(new int[0][]);
    }

    public static void paintTerrain(int[] sheet, int w, int cell) {
        if (cell != N) return;
        for (int[] f : FACES) {
            int[] t = MarshintineAtlasExt.tile(f[0]);
            int x0 = t[0] * cell, y0 = t[1] * cell;
            if ((y0 + cell) * w > sheet.length) continue;
            int[] face = new int[N * N];
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) face[y * N + x] = sheet[(y0 + y) * w + x0 + x];
            if (!MarshintineHdTiles.blocky(face, N, 0, 0, N, N / 16)) continue;   /* already full detail (or a pack's own): leave it */
            int[] src = new int[256];
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) src[y * 16 + x] = face[(y * 4) * N + x * 4];
            int[] out = remaster(src, f[1], f[2], f[0]);
            for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) sheet[(y0 + y) * w + x0 + x] = out[y * N + x];
        }
    }

    static int lum(int c) { return (((c >> 16) & 255) * 3 + ((c >> 8) & 255) * 6 + (c & 255)) / 10; }
    /** Two pixels belong to different parts (a bar and the gap, a pane and its frame) when alpha or brightness jumps. */
    static boolean differs(int a, int b) {
        int aa = a >>> 24, ab = b >>> 24;
        if ((aa > 200) != (ab > 200) || (aa > 0) != (ab > 0)) return true;
        return Math.abs(lum(a) - lum(b)) > 34;
    }

    /** The 16-pixel picture doubled twice, then bevelled and given its material's surface. */
    public static int[] remaster(int[] src16, int material, int stage, int seed) {
        int[] up = MarshintineHdTiles.scale2x(MarshintineHdTiles.scale2x(src16, 16), 32);
        int[] o = new int[N * N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int c = up[y * N + x], a = c >>> 24;
            if (a == 0) { o[y * N + x] = 0; continue; }
            double r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
            if (a < 220) {   /* glass: keep its colour and see-through, add soft diagonal streaks */
                double st = Math.sin((x + y) * 0.22 + MarshintineHdArt.fbm(x, y, 4, 2, seed) * 3);
                double f = 1.0 + (st > 0.82 ? 0.16 : 0) + (MarshintineHdArt.vnoise(x, y, 8, seed + 5) - 0.5) * 0.06;
                o[y * N + x] = (Math.min(255, (int) (a * (st > 0.82 ? 1.12 : 1.0))) << 24) | (MarshintineHdArt.rgb(r * f, g * f, b * f) & 0xFFFFFF);
                continue;
            }
            /* bevels: which way does this part's edge lie? (1 and 2 pixels in) */
            int in = up[y * N + x];
            boolean lit1 = x > 0 && differs(in, up[y * N + x - 1]) || y > 0 && differs(in, up[(y - 1) * N + x]);
            boolean lit2 = !lit1 && (x > 1 && differs(in, up[y * N + x - 2]) || y > 1 && differs(in, up[(y - 2) * N + x]));
            boolean dark1 = x < N - 1 && differs(in, up[y * N + x + 1]) || y < N - 1 && differs(in, up[(y + 1) * N + x]);
            boolean dark2 = !dark1 && (x < N - 2 && differs(in, up[y * N + x + 2]) || y < N - 2 && differs(in, up[(y + 2) * N + x]));
            double f = 1.0;
            if (lit1) f *= 1.16; else if (lit2) f *= 1.07;
            if (dark1) f *= 0.74; else if (dark2) f *= 0.88;
            boolean dim = lum(in) < 70 && Math.abs(r - b) < 26;   /* a dark, grey part (lead cames, an iron strap) is metal whatever the face */
            int mat = dim && material == WOOD ? IRON : material;
            switch (mat) {
                case WOOD -> {   /* long grain running up the board, with a slow wave and fine fibres */
                    double wave = MarshintineHdArt.fbm(x, y, 2, 3, seed + 11) * 3.0;
                    double gr = Math.sin((x * 0.42 + wave) * Math.PI);
                    f *= 1.0 + gr * 0.06 + (MarshintineHdArt.vnoise(x * 4.0, y * 0.25, 8, seed + 13) - 0.5) * 0.1;
                }
                case STONE -> f *= 0.94 + MarshintineHdArt.fbm(x, y, 8, 3, seed + 17) * 0.12 + (MarshintineHdArt.lattice(x, y, N, seed + 19) > 0.93 ? 0.06 : 0);
                default -> {   /* metal: brushed along its length, a glint now and then */
                    f *= 0.96 + MarshintineHdArt.vnoise(x * 0.25, y * 4.0, 16, seed + 23) * 0.08;
                    if (lit1 && MarshintineHdArt.lattice(x, y, N, seed + 29) > 0.8) f *= 1.1;
                    if (mat == IRON && stage == 1 && MarshintineHdArt.fbm(x, y, 8, 3, seed + 31) > 0.62) { r = r * 0.6 + 150 * 0.4; g = g * 0.6 + 74 * 0.4; b = b * 0.6 + 36 * 0.4; }   /* rust */
                    if (mat == COPPER && stage >= 1 && (dark1 || dark2) && MarshintineHdArt.lattice(x, y, N, seed + 37) < 0.25 + stage * 0.2) {   /* verdigris gathers in the crevices */
                        double k = 0.35 + stage * 0.15; r = r * (1 - k) + 96 * k; g = g * (1 - k) + 178 * k; b = b * (1 - k) + 150 * k;
                    }
                }
            }
            o[y * N + x] = (a << 24) | (MarshintineHdArt.rgb(r * f, g * f, b * f) & 0xFFFFFF);
        }
        return o;
    }
}
