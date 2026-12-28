package xyz.etworks.marshintine;

import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * v0.1.178 Highland Woods: the pictures of the Scots pine, the rowan and the alder, painted at the atlas's own
 * resolution (see {@link MarshintineSmokeworksArt} for the noise and colour helpers). Bark, cut ends and planks tile
 * without seams; leaves are cut-outs (fully clear or fully solid pixels), so they draw like the valley leaves.
 */
final class MarshintineWoodsArt {
    private MarshintineWoodsArt() { }

    static final int PINE = 0, ROWAN = 1, ALDER = 2;

    // ---- per species colours ------------------------------------------------------------------------------------------
    static final int[][] BARK = {{0xFF4E3E34, 0xFF8C6A52, 0xFFC0683A, 0xFF22180F}, {0xFF5E5A56, 0xFF9C9890, 0xFF8A847C, 0xFF2E2A28}, {0xFF3E3630, 0xFF6E6254, 0xFF5A4E44, 0xFF1E1814}};
    static final int[][] WOOD = {{0xFFE8CC96, 0xFFC4885A, 0xFFB06A42}, {0xFFE2BCA8, 0xFFB47E6A, 0xFF905848}, {0xFFE08848, 0xFFB45A2C, 0xFF94461E}};
    static final int[][] PLANK = {{0xFFDCB07A, 0xFFB88454, 0xFF8A5E3A}, {0xFFCCA67C, 0xFFA8845E, 0xFF7E5E40}, {0xFFC8744A, 0xFFA65834, 0xFF7A3E22}};
    static final int[][] LEAF = {{0xFF223C2A, 0xFF3E6242, 0xFF5E845A}, {0xFF3A6E2A, 0xFF5E9A3A, 0xFF8CC458}, {0xFF20441E, 0xFF36642C, 0xFF5A8A44}};

    // ---- faces ----------------------------------------------------------------------------------------------------------
    /** kind: 0 cut end, 1 bark (grain up the face), 2 bark turned (grain across), 3 planks, 4 leaves, 5 sapling. */
    static int[] face(int sp, int kind, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (kind) {
                case 0 -> end(sp, u, v);
                case 1 -> bark(sp, u, v);
                case 2 -> bark(sp, v, u);
                case 3 -> planks(sp, u, v);
                case 4 -> leaves(sp, u, v);
                default -> sapling(sp, u, v);
            };
        }
        return t;
    }

    static float wrap(float d) { return d - Math.round(d); }

    static int bark(int sp, float u, float v) {
        int[] c = BARK[sp];
        if (sp == ROWAN) {   // smooth silvery bark ringed with dark lenticels
            float n = fbm(u, v, 3, 8, 201, 3);
            int col = lerp(c[0], c[1], 0.3f + n * 0.6f);
            float len = vnoise(u, v, 6, 24, 203);
            if (len > 0.80f && Math.abs(wrap(v * 12 + vnoise(u, 0, 4, 1, 207) * 0.6f)) < 0.07f) col = lerp(col, c[3], (len - 0.8f) * 4f);
            float fis = Math.abs(fbm(u * 2f, v * 0.5f, 6, 3, 209, 3) - 0.5f);
            if (fis < 0.01f) col = mul(col, 0.78f);   // fine cracks
            if (fbm(u, v, 5, 5, 205, 2) > 0.78f) col = lerp(col, 0xFF7A8A62, 0.3f);   // a little lichen
            return col;
        }
        // plated bark: cells stretched up the trunk, gaps dark and deep
        int nx = sp == PINE ? 5 : 8, ny = sp == PINE ? 3 : 7;
        float x = u * nx, y = v * ny, best = 9, second = 9; int id = 0;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = (int) Math.floor(x) + i, cy = (int) Math.floor(y) + j, kx = Math.floorMod(cx, nx), ky = Math.floorMod(cy, ny);
            float px = cx + 0.2f + 0.6f * rnd(kx, ky, 211 + sp), py = cy + 0.15f + 0.7f * rnd(kx, ky, 213 + sp);
            float d = (float) Math.hypot((x - px) * 1.0f, (y - py) * (sp == PINE ? 0.55f : 0.9f));
            if (d < best) { second = best; best = d; id = hash(kx, ky, 215 + sp); } else if (d < second) second = d;
        }
        float gap = second - best, tone = ((id >>> 8) & 255) / 255f, n = fbm(u, v, 10, 10, 217 + sp, 2);
        int col = lerp(c[0], c[1], 0.25f + tone * 0.45f + (n - 0.5f) * 0.4f);
        if (sp == PINE && ((id >>> 16) % 5) < 2) col = lerp(col, c[2], 0.25f + n * 0.35f + tone * 0.15f);   // the Scots pine's flaking orange plates
        if (gap < (sp == PINE ? 0.10f : 0.07f)) col = lerp(c[3], col, gap / 0.1f * 0.5f);
        else if (gap < 0.16f) col = mul(col, 0.85f);
        return col;
    }

    static int end(int sp, float u, float v) {
        int[] w = WOOD[sp], b = BARK[sp];
        float dx = u - 0.5f, dy = v - 0.5f, d = (float) Math.hypot(dx, dy) * 2f;
        float wob = (fbm(u, v, 4, 4, 221 + sp, 2) - 0.5f) * 0.10f;
        float r = d + wob;
        if (r > 0.92f) return lerp(b[0], b[1], fbm(u, v, 12, 12, 223, 2) * 0.7f);   // the bark rim
        if (r > 0.86f) return mul(w[0], 0.85f);                                     // the cambium, paler
        int col = lerp(w[0], w[1], Math.max(0f, 0.65f - r) * 1.2f);                  // heartwood darkens to the middle
        float ring = (float) Math.sin(r * 34f) * 0.5f + 0.5f;
        col = lerp(col, w[2], ring * ring * 0.35f);
        float crack = Math.abs(wrap((float) (Math.atan2(dy, dx) / (Math.PI * 2)) - 0.13f - sp * 0.21f));
        if (crack < 0.008f && r > 0.45f && r < 0.86f) col = mul(col, 0.55f);       // a drying check from the rim
        if (r < 0.05f) col = mul(w[2], 0.9f);                                       // the pith
        return col;
    }

    static int planks(int sp, float u, float v) {
        int[] c = PLANK[sp];
        int n = 4, board = (int) (v * n);
        float in = v * n - board, off = rnd(board, 0, 231 + sp);
        float g = fbm(u * 0.5f + off, in * 0.3f + board * 0.13f, 3, 6, 233 + sp + board, 3);
        float streak = (float) Math.sin((in * 7 + g * 5) * Math.PI) * 0.5f + 0.5f;
        int col = lerp(c[2], c[0], 0.35f + g * 0.45f + streak * 0.15f);
        col = lerp(col, c[1], 0.25f);
        if (in < 0.07f) col = mul(c[2], 0.62f);                 // the joint between boards
        else if (in < 0.13f) col = mul(col, 1.1f);
        else if (in > 0.92f) col = mul(col, 0.82f);
        float joint = wrap(u + off * 0.5f);                     // the board ends, staggered
        if (Math.abs(joint) < 0.012f && board % 2 == 0) col = mul(c[2], 0.6f);
        float knot = (float) Math.hypot(wrap(u - rnd(board, 1, 235)) * 3f, (in - 0.5f));
        if (knot < 0.14f && (board + sp) % 3 == 0) col = lerp(col, c[2], (0.14f - knot) * 6f);
        // two nails at each board end
        float nu = wrap(u + off * 0.5f - 0.025f);
        if (board % 2 == 0 && Math.abs(nu) < 0.012f && Math.abs(in - 0.5f) < 0.07f) col = 0xFF3A342E;
        return col;
    }

    // ---- leaves -----------------------------------------------------------------------------------------------------------
    /** The leaf picture as a coverage test: returns 0 for a clear pixel. */
    static int leaves(int sp, float u, float v) {
        int[] c = LEAF[sp];
        if (sp == PINE) {
            // tufts of needles radiating from twig ends, packed in a jittered grid, with a few cones
            int g = 4; int best = 0; float bestD = 9;
            for (int j = 0; j < g; j++) for (int i = 0; i < g; i++) {
                float cx = (i + 0.2f + 0.6f * rnd(i, j, 301)) / g, cy = (j + 0.2f + 0.6f * rnd(i, j, 302)) / g;
                float dx = wrap(u - cx), dy = wrap(v - cy), d = (float) Math.hypot(dx, dy);
                if (d > 0.2f) continue;
                float ang = (float) Math.atan2(dy, dx), k = 22;   // needles: thin spokes round each tuft
                float a = ang / (float) (Math.PI * 2) * k + rnd(i, j, 303) * k;
                float spoke = Math.abs(a - Math.round(a));
                float len = 0.13f + 0.06f * rnd((int) Math.floor(a) + i * 31, j, 304);
                if (d < len && (spoke < 0.30f + 0.2f * (1 - d / len) || d < 0.05f)) { if (d < bestD) { bestD = d; best = hash(i, j, 305) | 1; } }
            }
            if (best == 0) {
                for (int k = 0; k < 3; k++) {   // cones
                    float cx = rnd(k, 1, 311), cy = rnd(k, 2, 311);
                    float dx = wrap(u - cx) / 0.035f, dy = wrap(v - cy) / 0.05f;
                    if (dx * dx + dy * dy < 1f) { float sc = (float) Math.sin((v * 90)) * 0.5f + 0.5f; return lerp(0xFF5A3A22, 0xFF9A6E44, sc * 0.6f + 0.2f); }
                }
                return 0;
            }
            float tone = ((best >>> 8) & 255) / 255f;
            return lerp(c[0], c[2], 0.2f + tone * 0.35f + (1 - bestD / 0.2f) * 0.4f);
        }
        if (sp == ROWAN) {
            // berry clusters first (they sit on top)
            for (int k = 0; k < 3; k++) {
                float cx = (k + 0.3f + 0.4f * rnd(k, 7, 321)) / 3f, cy = rnd(k, 8, 321) * 0.8f + 0.1f;
                for (int b = 0; b < 9; b++) {
                    float bx = cx + (rnd(k, b, 322) - 0.5f) * 0.12f, by = cy + (rnd(k, b, 323) - 0.5f) * 0.10f;
                    float dx = wrap(u - bx), dy = wrap(v - by), d = (float) Math.hypot(dx, dy);
                    if (d < 0.024f) return d < 0.009f && dx < 0 && dy < 0 ? 0xFFFF9A7A : lerp(0xFFE03018, 0xFF9A1A0E, d / 0.024f);
                }
            }
            return leaflets(u, v, c, 331, 0.085f, 0.032f, 150, true);
        }
        // alder: round leaves, notched at the tip, with a few little cones and catkins
        for (int k = 0; k < 4; k++) {
            float cx = rnd(k, 1, 341), cy = rnd(k, 2, 341);
            float dx = wrap(u - cx) / 0.022f, dy = wrap(v - cy) / 0.032f;
            if (dx * dx + dy * dy < 1f) return lerp(0xFF2A1E16, 0xFF5A4030, 0.3f + 0.4f * vnoise(u, v, 40, 40, 343));
        }
        return leaflets(u, v, c, 351, 0.085f, 0.07f, 75, false);
    }

    /** Leaves scattered over the tile, each a lens shape with a midrib; serrated for the rowan's leaflets. */
    static int leaflets(float u, float v, int[] c, int seed, float len, float wid, int count, boolean serrate) {
        int hit = -1; float hitT = 0, hitW = 0;
        for (int k = 0; k < count; k++) {
            float cx = rnd(k, 1, seed), cy = rnd(k, 2, seed), ang = rnd(k, 3, seed) * (float) Math.PI * 2;
            float dx = wrap(u - cx), dy = wrap(v - cy);
            float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            float along = dx * ca + dy * sa, across = -dx * sa + dy * ca;
            float tt = along / len;
            if (tt < -1f || tt > 1f) continue;
            float half = wid * (float) Math.sqrt(Math.max(0, 1 - tt * tt));
            if (!serrate && tt > 0.82f && Math.abs(across) < wid * 0.25f) continue;   // the alder's notched tip
            if (serrate) half *= 0.85f + 0.15f * (float) Math.abs(Math.sin(tt * 18));
            if (Math.abs(across) <= half) { hit = k; hitT = tt; hitW = across / Math.max(0.0001f, half); }
        }
        if (hit < 0) return 0;
        float tone = rnd(hit, 4, seed);
        int col = lerp(c[0], c[2], 0.2f + tone * 0.5f + (hitW < 0 ? 0.15f : -0.05f));
        if (Math.abs(hitW) < 0.12f) col = lerp(col, c[2], 0.5f);   // the midrib
        if (Math.abs(hitW) > 0.85f) col = mul(col, 0.75f);         // the edge
        return col;
    }

    static int sapling(int sp, float u, float v) {
        // a slim stem rising from the ground, its first leaves at the top
        float stem = Math.abs(u - 0.5f - (v - 0.95f) * 0.06f);
        if (v > 0.42f && v < 0.98f && stem < 0.018f + (v - 0.42f) * 0.012f) return lerp(BARK[sp][0], BARK[sp][1], 0.5f);
        float dx = u - 0.5f, dy = v - 0.36f;
        if (dx * dx / 0.09f + dy * dy / 0.07f > 1f) return 0;
        int l = leaves(sp, u * 1.6f + 0.2f, v * 1.6f + 0.1f);
        return l;
    }

    // ---- items --------------------------------------------------------------------------------------------------------------
    static int[] icon(int sp, int kind, int S) {
        int[] t = new int[S * S];
        if (kind <= 4) {
            int[] top = face(sp, kind == 0 ? 0 : kind == 3 ? 3 : 4, S), side = face(sp, kind == 0 ? 1 : kind == 3 ? 3 : 4, S);
            cube(t, S, top, side);
            if (kind == 4) for (int i = 0; i < t.length; i++) if (t[i] != 0 && (t[i] >>> 24) < 255) t[i] = 0;
            return t;
        }
        int[] f = face(sp, 5, S);
        System.arraycopy(f, 0, t, 0, t.length);
        outline(t, S);
        return t;
    }

    /** A bunch of rowan berries on their stalks. */
    static int[] berries(int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c = 0;
            float st = Math.abs(u - 0.5f - (0.3f - v) * 0.3f);
            if (v < 0.42f && v > 0.08f && st < 0.018f) c = 0xFF6A5A2A;
            for (int b = 0; b < 11; b++) {
                float bx = 0.5f + (rnd(b, 1, 361) - 0.5f) * 0.5f, by = 0.62f + (rnd(b, 2, 361) - 0.5f) * 0.38f;
                float d = (float) Math.hypot(u - bx, v - by);
                if (d < 0.085f) { c = d < 0.03f && u < bx && v < by ? 0xFFFFA080 : lerp(0xFFE8361E, 0xFF8A160C, d / 0.085f); }
                if (d < 0.1f && d > 0.085f && c == 0) c = 0xFF5A1008;
            }
            float lf = (float) Math.hypot((u - 0.30f) / 0.16f, (v - 0.22f) / 0.07f);
            if (c == 0 && lf < 1f) c = lerp(0xFF4E8A30, 0xFF2E5A1E, lf);
            t[y * S + x] = c;
        }
        outline(t, S);
        return t;
    }

    /** The Stonecrust Log: 0 its end (stone rim round grey old wood), 1 its crusted bark, 2 that turned. */
    static int[] crust(int k, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = k == 0 ? crustEnd(u, v) : crustBark(k == 1 ? u : v, k == 1 ? v : u);
        }
        return t;
    }
    static int crustBark(float u, float v) {
        int bark = bark(PINE, u, v);
        bark = lerp(bark, 0xFF6A665E, 0.45f);   // old wood gone grey
        float crust = fbm(u, v, 5, 3, 401, 4);
        if (crust > 0.46f) {   // stone grown over it, rough and pitted
            float n = fbm(u, v, 18, 18, 403, 2);
            int st = lerp(0xFF6E6A64, 0xFFA29C92, 0.3f + n * 0.6f);
            if (crust < 0.5f) st = mul(st, 0.78f);       // the crust's edge
            bark = st;
        }
        float lich = fbm(u, v, 9, 9, 405, 3);
        if (lich > 0.66f) bark = lerp(bark, 0xFFB4B850, (lich - 0.66f) * 3.2f);   // yellow lichen
        else if (lich < 0.24f && crust <= 0.46f) bark = lerp(bark, 0xFF4E6A34, (0.24f - lich) * 3f);   // moss in the cracks
        return bark;
    }
    static int crustEnd(float u, float v) {
        float d = (float) Math.hypot(u - 0.5f, v - 0.5f) * 2f + (fbm(u, v, 4, 4, 411, 2) - 0.5f) * 0.12f;
        if (d > 0.78f) return crustBark(u, v);
        int w = lerp(end(PINE, u, v), 0xFF8A847A, 0.55f);   // the old heartwood weathered grey
        if (fbm(u, v, 8, 8, 413, 2) > 0.62f) w = lerp(w, 0xFF9C968C, 0.6f);   // stone creeping in
        return w;
    }
}
