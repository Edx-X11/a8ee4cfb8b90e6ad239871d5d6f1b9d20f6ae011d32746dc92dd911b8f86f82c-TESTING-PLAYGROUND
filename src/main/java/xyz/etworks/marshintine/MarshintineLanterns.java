package xyz.etworks.marshintine;

import java.util.*;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * Alpha v0.1.195: lanterns, chains and rose vines.
 * <ul>
 *   <li><b>Iron Lantern</b> and <b>Copper Lantern</b>: a neat little metal lantern with four glass panes, a glowing core,
 *       a stepped cap and a ring on top. Use it with an empty hand to change its glow through the thirteen torch colours
 *       (and back to warm); sneak and use it to hang it from the block above (or stand it back up). Light 15.</li>
 *   <li><b>Iron Chain</b> and <b>Copper Chain</b>: hang lanterns on long chains. Walk-through.</li>
 *   <li><b>Climbing vines</b> get new art: curling stems and heart-shaped leaves, and about one block in four carries
 *       little wild roses.</li>
 * </ul>
 */
public final class MarshintineLanterns {
    private MarshintineLanterns() {}

    public static final int IRON_LANTERN = 1221, COPPER_LANTERN = 1222, IRON_CHAIN = 1223, COPPER_CHAIN = 1224, FIRST = 1221, LAST = 1224;
    public static final int T_VINE = 465, T_VINE_ROSE = 466, T_GLASS = 467, T_METAL = 468, T_LINK = 469, T_VINE_TIP = 470, TILE_FIRST = 465, TILE_LAST = 470;   /* v0.1.195 470: the end of a hanging strand */
    static final int LANTERN_CARRIER = 82, OPEN = 230, IRON_INGOT_LIKE = 85, COIN = MarshintineShrines.COPPER_COIN, TORCH = 13, CHAIN_STICK = 12;
    /** Meta bits: 0..1 facing, 2..5 glow colour (0 warm, 1..13 the torch colours), 6 hanging. */
    public static final int HANGING = 1 << 6;
    public static final int COLOURS = 14;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static boolean isLantern(int id) { return id == IRON_LANTERN || id == COPPER_LANTERN; }
    public static boolean isChain(int id) { return id == IRON_CHAIN || id == COPPER_CHAIN; }
    public static int colour(int meta) { int c = (meta >> 2) & 15; return c < COLOURS ? c : 0; }
    public static int withColour(int meta, int c) { return (meta & ~(15 << 2)) | ((Math.floorMod(c, COLOURS)) << 2); }
    public static boolean hanging(int meta) { return (meta & HANGING) != 0; }
    /** The glow's colour, 0xRRGGBB: warm by default, else the torch colour. */
    public static int glowRgb(int c) {
        if (c <= 0) return 0xFFB45A;
        float[] f = MarshintineInk.lampRgb(c);
        return f == null ? 0xFFB45A : ((int) (f[0] * 255) << 16) | ((int) (f[1] * 255) << 8) | (int) (f[2] * 255);
    }

    static final String[][] DEFS = {
            {"iron_lantern", "IRON LANTERN", "Craft: Cobalt Ingots round a Rose Torch (makes two). Use with an empty hand to change its glow colour; sneak and use to hang it up or stand it down"},
            {"copper_lantern", "COPPER LANTERN", "Craft: Copper Coins round a Rose Torch (makes two). Use with an empty hand to change its glow colour; sneak and use to hang it up or stand it down"},
            {"iron_chain", "IRON CHAIN", "Craft: a Cobalt Ingot over a Stick over a Cobalt Ingot (makes four). Hang lanterns on it"},
            {"copper_chain", "COPPER CHAIN", "Craft: a Copper Coin over a Stick over a Copper Coin (makes four). Hang lanterns on it"}};
    static void register() {
        for (int i = 0; i < DEFS.length; i++) {
            boolean lantern = i < 2;
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(FIRST + i, DEFS[i][0], DEFS[i][1], lantern ? LANTERN_CARRIER : OPEN, T_METAL, T_METAL, T_METAL, DEFS[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, lantern ? LANTERN_CARRIER : OPEN, lantern ? LANTERN_CARRIER : OPEN, 0));
        }
    }
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && p[4] == TORCH) {
            // a plus of metal round the torch, corners empty
            if (p[0] == 0 && p[2] == 0 && p[6] == 0 && p[8] == 0 && p[1] == p[3] && p[3] == p[5] && p[5] == p[7]) {
                if (p[1] == IRON_INGOT_LIKE) return new int[]{IRON_LANTERN, 2};
                if (p[1] == COIN) return new int[]{COPPER_LANTERN, 2};
            }
        }
        if (h == 3 && w == 1 && p[1] == CHAIN_STICK && p[0] == p[2]) {
            if (p[0] == IRON_INGOT_LIKE) return new int[]{IRON_CHAIN, 4};
            if (p[0] == COIN) return new int[]{COPPER_CHAIN, 4};
        }
        return null;
    }

    // ---- models --------------------------------------------------------------------------------------------------------
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    static final float[] IRON = {0.30f, 0.31f, 0.36f}, COPPER = {0.86f, 0.52f, 0.34f};
    public static List<float[]> parts(int id, int meta) {
        List<float[]> l = new ArrayList<>();
        float[] metal = id == COPPER_LANTERN || id == COPPER_CHAIN ? COPPER : IRON;
        if (isChain(id)) {
            for (int k = 0; k < 4; k++) {   /* links turned alternately, each an open rectangle */
                float y0 = k * 3.8f;   /* links overlap a little and the last one ends at the top */
                if (k % 2 == 0) { l.add(p(6.6f, y0, 7.6f, 7.4f, y0 + 4.6f, 8.4f, T_LINK, metal, 1f)); l.add(p(8.6f, y0, 7.6f, 9.4f, y0 + 4.6f, 8.4f, T_LINK, metal, 1f));
                    l.add(p(7.4f, y0, 7.6f, 8.6f, y0 + 0.8f, 8.4f, T_LINK, metal, 0.9f)); l.add(p(7.4f, y0 + 3.8f, 7.6f, 8.6f, y0 + 4.6f, 8.4f, T_LINK, metal, 0.9f)); }
                else { l.add(p(7.6f, y0, 6.6f, 8.4f, y0 + 4.6f, 7.4f, T_LINK, metal, 0.92f)); l.add(p(7.6f, y0, 8.6f, 8.4f, y0 + 4.6f, 9.4f, T_LINK, metal, 0.92f));
                    l.add(p(7.6f, y0, 7.4f, 8.4f, y0 + 0.8f, 8.6f, T_LINK, metal, 0.82f)); l.add(p(7.6f, y0 + 3.8f, 7.4f, 8.4f, y0 + 4.6f, 8.6f, T_LINK, metal, 0.82f)); }
            }
            return l;
        }
        float dy = hanging(meta) ? 3f : 0f;
        float[] glow = MarshintineLarder.rgbOf(glowRgb(colour(meta)));
        l.add(p(4.5f, dy, 4.5f, 11.5f, dy + 1f, 11.5f, T_METAL, metal, 0.9f));   /* the foot */
        for (float[] c : new float[][]{{5f, 5f}, {10f, 5f}, {5f, 10f}, {10f, 10f}}) l.add(p(c[0], dy + 1f, c[1], c[0] + 1f, dy + 8f, c[1] + 1f, T_METAL, metal, 1f));   /* corner posts */
        l.add(p(6f, dy + 1f, 5.4f, 10f, dy + 8f, 5.6f, T_GLASS, glow, 0.75f)); l.add(p(6f, dy + 1f, 10.4f, 10f, dy + 8f, 10.6f, T_GLASS, glow, 0.75f));   /* the panes */
        l.add(p(5.4f, dy + 1f, 6f, 5.6f, dy + 8f, 10f, T_GLASS, glow, 0.7f)); l.add(p(10.4f, dy + 1f, 6f, 10.6f, dy + 8f, 10f, T_GLASS, glow, 0.7f));
        l.add(p(6.8f, dy + 1f, 6.8f, 9.2f, dy + 5.5f, 9.2f, T_GLASS, glow, 1.45f));   /* the glowing core */
        l.add(p(4.5f, dy + 8f, 4.5f, 11.5f, dy + 9f, 11.5f, T_METAL, metal, 1.05f));   /* the cap, stepped */
        l.add(p(5.5f, dy + 9f, 5.5f, 10.5f, dy + 10f, 10.5f, T_METAL, metal, 0.97f));
        l.add(p(6.5f, dy + 10f, 6.5f, 9.5f, dy + 11f, 9.5f, T_METAL, metal, 0.92f));
        l.add(p(7.3f, dy + 11f, 7.6f, 7.9f, dy + 13f, 8.4f, T_METAL, metal, 0.85f)); l.add(p(8.1f, dy + 11f, 7.6f, 8.7f, dy + 13f, 8.4f, T_METAL, metal, 0.85f)); l.add(p(7.3f, dy + 12.4f, 7.6f, 8.7f, dy + 13f, 8.4f, T_METAL, metal, 0.85f));   /* the ring */
        if (hanging(meta)) l.add(p(7.7f, dy + 13f, 7.7f, 8.3f, 16f, 8.3f, T_LINK, metal, 0.8f));   /* a short hook to the block above */
        return MarshintineCozy.turn(l, meta & 3);
    }

    // ---- pictures ------------------------------------------------------------------------------------------------------
    /** A vine tile (16x16-ish at S): curling stems and heart leaves on clear ground; roses picks the flowers-only layer. */
    static int[] vineFace(int S, boolean roses) {
        int[] t = new int[S * S];
        Random r = new Random(roses ? 9811 : 9801);
        float sc = S / 16f;
        if (!roses) return vineLeaves(S, false);
        {
            float[][] at = {{4.2f, 4.6f, 2.7f}, {11.4f, 9.8f, 2.4f}, {5.6f, 12.9f, 1.7f}};   /* two roses and a bud, round and shaded, not a grid */
            for (float[] a : at) {
                float cx = a[0] + r.nextFloat() * 0.6f, cy = a[1] + r.nextFloat() * 0.6f, rad = a[2];
                for (int yy = 0; yy < S; yy++) for (int xx = 0; xx < S; xx++) {
                    float u = (xx + 0.5f) / sc - cx, v = (yy + 0.5f) / sc - cy;
                    float d = (float) Math.sqrt(u * u + v * v), ang = (float) Math.atan2(v, u);
                    float edge = rad * (0.86f + 0.14f * (float) Math.cos(ang * 5));   /* five soft petals */
                    if (d > edge) continue;
                    float spiral = (float) Math.sin(ang * 2 + d * 3.2f);   /* the curl of the inner petals */
                    float k = 0.62f + 0.38f * (1 - d / edge) + spiral * 0.1f - (v > 0 ? 0.12f : 0f);
                    int c = mul(0xFFD8304C, Math.max(0.45f, Math.min(1.2f, k)));
                    if (d < rad * 0.22f && rad > 1.8f) c = 0xFFF0C85A;   /* the golden heart of a wild rose */
                    t[yy * S + xx] = c;
                }
            }
        }
        return t;
    }
    /** Highland vine leaves: three winding stems that join seamlessly top to bottom and side to side, with shaded, overlapping
     *  ivy-heart leaves hung along them and gaps between. tip = the last block of a hanging strand: stems end at different
     *  heights in a final leaf, and nothing grows below them. */
    static int[] vineLeaves(int S, boolean tip) {
        int[] t = new int[S * S];
        float sc = S / 16f;
        Random r = new Random(tip ? 9821 : 9801);
        int stems = 3;
        float[] base = new float[stems], amp = new float[stems], ph = new float[stems], end = new float[stems];
        for (int k = 0; k < stems; k++) { base[k] = 2.5f + k * 5.3f + r.nextFloat() * 1.2f; amp[k] = 0.9f + r.nextFloat() * 1.3f; ph[k] = r.nextFloat() * 6.283f; end[k] = tip ? 3.5f + r.nextFloat() * 8f : 99f; }
        java.util.List<float[]> leaves = new java.util.ArrayList<>();   /* cx, cy, size, angle, shade */
        for (int k = 0; k < stems; k++) {
            int side = r.nextBoolean() ? 1 : -1;
            for (float v = r.nextFloat() * 1.5f; v < Math.min(16f, end[k] + 0.6f); v += 1.9f + r.nextFloat() * 1.1f) {
                float sx = stemX(base[k], amp[k], ph[k], v);
                float off = 0.9f + r.nextFloat() * 0.9f;
                float ang = side * (0.35f + r.nextFloat() * 0.5f);   /* leaves hang down and out from the stem */
                leaves.add(new float[]{sx + side * off, v + 0.9f, 1.85f + r.nextFloat() * 0.65f, ang, 0.86f + r.nextFloat() * 0.26f, r.nextInt(3)});
                side = -side;
                if (r.nextFloat() < 0.18f) leaves.add(new float[]{sx + side * 0.3f, v + 0.2f, 1.0f + r.nextFloat() * 0.3f, side * 0.2f, 1.08f, 2});   /* a young leaf, paler */
            }
            if (tip) leaves.add(new float[]{stemX(base[k], amp[k], ph[k], end[k]), end[k] + 1.0f, 1.35f, 0f, 1f, 1});   /* each strand ends in a leaf */
        }
        leaves.sort((a, b) -> Float.compare(a[1], b[1]));   /* lower leaves first; the ones above overlap them like shingles */
        int ss = 2;   /* two by two samples a pixel, kept only when most of them are covered */
        for (int yy = 0; yy < S; yy++) for (int xx = 0; xx < S; xx++) {
            int hits = 0; float rs = 0, gs = 0, bs = 0;
            for (int sy = 0; sy < ss; sy++) for (int sx2 = 0; sx2 < ss; sx2++) {
                float u = (xx + (sx2 + 0.5f) / ss) / sc, v = (yy + (sy + 0.5f) / ss) / sc;
                int c = 0;
                for (int k = 0; k < stems; k++) {   /* stems under the leaves */
                    if (v > end[k]) continue;
                    float d = wrap(u - stemX(base[k], amp[k], ph[k], v));
                    if (Math.abs(d) < 0.36f) c = d < 0 ? 0xFF627440 : 0xFF46562C;
                }
                for (float[] L : leaves) {
                    float dx = wrap(u - L[0]), dy = tip ? v - L[1] : wrap(v - L[1]);
                    float ca = (float) Math.cos(L[3]), sa = (float) Math.sin(L[3]);
                    float lx = (dx * ca + dy * sa) / L[2], ly = (-dx * sa + dy * ca) / L[2];   /* leaf space: +y towards the tip */
                    float rad = (float) Math.sqrt(lx * lx + ly * ly), th = (float) Math.atan2(lx, ly);   /* th 0 points at the tip */
                    float edge = 0.74f + 0.26f * (float) Math.cos(3 * th) - (Math.abs(th) > 2.8f ? 0.18f : 0f);   /* three lobes, ivy-like, notched at the stalk */
                    if (rad > edge) continue;
                    float rr = rad / edge;
                    float k2 = 0.84f + (-lx * 0.26f - ly * 0.2f);   /* lit from the upper left */
                    if (Math.abs(lx) < 0.06f && ly > -0.5f && ly < 0.85f) k2 -= 0.16f;   /* the middle vein */
                    if (Math.abs(Math.abs(th) - 2.09f) < 0.09f && rad < 0.7f) k2 -= 0.1f;   /* side veins out to the lobes */
                    if (rr > 0.8f) k2 -= 0.2f;   /* a darker rim so each leaf reads */
                    int hue = (int) L[5] == 0 ? 0xFFA6C882 : (int) L[5] == 1 ? 0xFF98C08C : 0xFFB4CE7E;   /* a few greens: plain, cool, young */
                    c = mul(hue, Math.max(0.45f, Math.min(1.3f, k2 * L[4])));
                }
                if (c != 0) { hits++; rs += (c >> 16) & 255; gs += (c >> 8) & 255; bs += c & 255; }
            }
            if (hits * 2 >= ss * ss) t[yy * S + xx] = 0xFF000000 | ((int) (rs / hits) << 16) | ((int) (gs / hits) << 8) | (int) (bs / hits);
        }
        return t;
    }
    static float stemX(float base, float amp, float ph, float v) { return base + amp * (float) Math.sin(v * 6.2832f / 16f + ph) + 0.5f * (float) Math.sin(v * 6.2832f / 8f + ph * 1.7f); }
    static float wrap(float d) { d = d % 16f; if (d > 8f) d -= 16f; if (d < -8f) d += 16f; return d; }
    static void put1(int[] t, int S, int x, int y, int c) { if (x >= 0 && x < S && y >= 0 && y < S) t[y * S + x] = c; }
    public static int[] face(int tile, int S) {
        if (tile == T_VINE) return vineFace(S, false);
        if (tile == T_VINE_TIP) return vineLeaves(S, true);
        if (tile == T_VINE_ROSE) return vineFace(S, true);
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_GLASS -> { int c = mul(0xFFFFFFFF, 0.82f + fbm(u, v, 3, 3, 9901, 2) * 0.12f); if (Math.abs(u - v) < 0.05f) c = mul(c, 1.15f); yield c; }   /* a little streak of reflection */
                case T_METAL -> { int c = mul(0xFFFFFFFF, 0.8f + fbm(u, v, 7, 7, 9903, 2) * 0.16f); if (x == 0 || y == 0) c = mul(c, 1.12f); yield c; }
                default -> mul(0xFFFFFFFF, 0.86f + fbm(u, v, 5, 5, 9905, 2) * 0.14f);
            };
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    /** Whether a vine block at this spot carries roses (about one in four). */
    public static boolean roses(int x, int y, int z) { int h = x * 73856093 ^ y * 19349663 ^ z * 83492791; h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; return ((h >>> 7) & 3) == 0; }   /* mixed, so roses scatter instead of running in columns */
    public static int[] iconAt(int id, int S) { return MarshintineHome.iconFromParts(parts(id, 2), S, MarshintineLanterns::face); }
}
