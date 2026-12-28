package xyz.etworks.marshintine;

/**
 * v0.1.177 (art pass): the Smokehouse's and Bloomery's faces and the smokeworks item pictures, painted at the atlas's
 * own resolution (64 px a tile) instead of being blown up from 16 px. Everything is drawn from coordinates in 0..1,
 * so any size works; the noise is periodic on the tile, so faces tile without seams.
 */
final class MarshintineSmokeworksArt {
    private MarshintineSmokeworksArt() { }

    // ---- noise ------------------------------------------------------------------------------------------------------
    static int hash(int x, int y, int s) { int h = x * 374761393 + y * 668265263 + s * 982451653; h = (h ^ (h >>> 13)) * 1274126177; return h ^ (h >>> 16); }
    static float rnd(int x, int y, int s) { return (hash(x, y, s) & 0xFFFFFF) / (float) 0x1000000; }
    static float smooth(float t) { return t * t * (3 - 2 * t); }

    /** Value noise with period n cells across the tile (u, v in 0..1). */
    static float vnoise(float u, float v, int nx, int ny, int s) {
        float x = u * nx, y = v * ny;
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float fx = smooth(x - x0), fy = smooth(y - y0);
        int a = Math.floorMod(x0, nx), b = Math.floorMod(x0 + 1, nx), c = Math.floorMod(y0, ny), d = Math.floorMod(y0 + 1, ny);
        float p = rnd(a, c, s), q = rnd(b, c, s), r = rnd(a, d, s), t = rnd(b, d, s);
        return (p + (q - p) * fx) * (1 - fy) + (r + (t - r) * fx) * fy;
    }
    static float fbm(float u, float v, int nx, int ny, int s, int oct) {
        float sum = 0, amp = 0.5f, tot = 0;
        for (int o = 0; o < oct; o++) { sum += amp * vnoise(u, v, nx << o, ny << o, s + o * 131); tot += amp; amp *= 0.5f; }
        return sum / tot;
    }

    // ---- colour -------------------------------------------------------------------------------------------------------
    static int rgb(float r, float g, float b) { return 0xFF000000 | (cl(r) << 16) | (cl(g) << 8) | cl(b); }
    static int cl(float v) { return Math.max(0, Math.min(255, Math.round(v))); }
    static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return rgb(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t, ((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t, (a & 255) + ((b & 255) - (a & 255)) * t) & 0xFFFFFF | (((int) ((a >>> 24) + ((b >>> 24) - (a >>> 24)) * t)) << 24);
    }
    static int mul(int c, float k) { return (c & 0xFF000000) | (cl(((c >> 16) & 255) * k) << 16) | (cl(((c >> 8) & 255) * k) << 8) | cl((c & 255) * k); }
    static int add(int c, float r, float g, float b) { return (c & 0xFF000000) | (cl(((c >> 16) & 255) + r) << 16) | (cl(((c >> 8) & 255) + g) << 8) | cl((c & 255) + b); }

    // ---- the faces ----------------------------------------------------------------------------------------------------
    static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case MarshintineSmokeworks.T_SMOKE_SIDE -> smokeSide(u, v, S);
                case MarshintineSmokeworks.T_SMOKE_TOP -> smokeTop(u, v, S);
                case MarshintineSmokeworks.T_SMOKE_BOTTOM -> boards(u, v, S, true, 7);
                case MarshintineSmokeworks.T_BLOOM_SIDE -> bloomSide(u, v, S);
                case MarshintineSmokeworks.T_BLOOM_TOP -> bloomTop(u, v, S);
                default -> bloomBottom(u, v, S);
            };
        }
        return t;
    }

    static final int TAR = 0xFF2E241C, TAR_L = 0xFF5A4532, TAR_W = 0xFF6E5640, SOOT = 0xFF14100D, EMBER = 0xFFFF8A2A, EMBER_HOT = 0xFFFFD27A;

    /** Tarred, weathered boards: grain along the board, a bevel at each edge, nail heads at the battens. */
    static int boards(float u, float v, int S, boolean across, int seed) {
        float a = across ? v : u, b = across ? u : v;      // a: across the boards, b: along them
        int n = 4, board = (int) (a * n);
        float in = a * n - board;                           // 0..1 across one board
        float grain = fbm(b * 0.6f + board * 0.37f, in * 0.35f + board * 0.11f, 3, 7, seed + board * 17, 3);
        float streak = (float) Math.sin((in * 9 + grain * 6) * Math.PI) * 0.5f + 0.5f;
        int c = lerp(TAR, TAR_L, 0.25f + grain * 0.55f + streak * 0.15f);
        float wear = fbm(u, v, 4, 4, seed + 99, 3);
        if (wear > 0.62f) c = lerp(c, TAR_W, (wear - 0.62f) * 2.2f);  // the tar worn back to wood
        if (in < 0.06f) c = mul(c, 0.55f);                  // the dark gap between boards
        else if (in < 0.12f) c = mul(c, 1.18f);             // the lit edge
        else if (in > 0.93f) c = mul(c, 0.78f);             // the shadowed edge
        float knot = vnoise(u, v, 5, 5, seed + 7);
        if (knot > 0.86f) c = lerp(c, 0xFF241A12, (knot - 0.86f) * 6f);
        return c;
    }

    static int nail(int c, float u, float v, float nu, float nv, int S) {
        float r = 1.1f / S * 1.6f, d = (float) Math.hypot(u - nu, v - nv);
        if (d < r) return d < r * 0.5f ? 0xFF8A8478 : 0xFF3E3A34;
        return c;
    }

    static int smokeSide(float u, float v, int S) {
        int c = boards(u, v, S, false, 3);
        // two smoke slots, louvred: dark gap, ember glow at the bottom lip, soot licking up above
        for (float sy : new float[]{0.20f, 0.70f}) {
            float h = 0.055f;
            if (v > sy - h && v < sy + h) {
                float k = (v - (sy - h)) / (2 * h);
                c = lerp(SOOT, 0xFF3A2416, k * k);
                if (k > 0.72f) c = lerp(c, EMBER, (k - 0.72f) * 2.2f * (0.5f + 0.5f * vnoise(u, v, 16, 1, 5)));
                if (k < 0.18f) c = 0xFF6A5440;              // the louvre's top edge catching light
            } else if (v > sy - h - 0.16f && v <= sy - h) {
                float k = 1f - (sy - h - v) / 0.16f;
                float wisp = fbm(u * 1.0f, v * 2.0f, 6, 3, 41, 3);
                c = lerp(c, SOOT, k * k * (0.35f + wisp * 0.5f));   // soot stains above each slot
            }
        }
        // a hatch in the middle: framed, with iron straps and a ring latch
        float hx0 = 0.30f, hx1 = 0.70f, hy0 = 0.34f, hy1 = 0.58f;
        if (u > hx0 && u < hx1 && v > hy0 && v < hy1) {
            float e = Math.min(Math.min(u - hx0, hx1 - u), Math.min(v - hy0, hy1 - v));
            c = e < 0.025f ? 0xFF1C1510 : e < 0.05f ? mul(boards(v, u, S, false, 11), 1.15f) : mul(boards(v, u, S, true, 13), 0.95f);
            if (Math.abs(v - 0.40f) < 0.018f || Math.abs(v - 0.52f) < 0.018f) c = (u < 0.47f) ? lerp(0xFF3C3833, 0xFF5E5850, vnoise(u, v, 12, 2, 8)) : c;   // strap hinges
            float lr = (float) Math.hypot(u - 0.62f, v - 0.46f);
            if (lr < 0.032f && lr > 0.018f) c = 0xFF7A7468;   // the ring
        }
        // battens' nails along the top and bottom
        for (int i = 0; i < 4; i++) { float nu = (i + 0.5f) / 4f; c = nail(c, u, v, nu, 0.06f, S); c = nail(c, u, v, nu, 0.94f, S); }
        // soot gathers under the eaves
        if (v < 0.12f) c = lerp(c, SOOT, (0.12f - v) * 3.5f);
        return c;
    }

    static int smokeTop(float u, float v, int S) {
        // overlapping slats running across, with the ridge vent along the middle
        int rows = 6; float rv = v * rows; int row = (int) rv; float k = rv - row;
        float g = fbm(u * 1.0f, v, 4, 8, 21 + row * 5, 3);
        int c = lerp(TAR, TAR_L, 0.3f + g * 0.5f);
        c = mul(c, 0.72f + k * 0.42f);                      // each slat lit at its lower lip
        if (k < 0.08f) c = mul(c, 0.45f);
        float cut = vnoise(u, row * 0.17f, 7, 1, 33 + row);  // slat ends staggered
        if (Math.abs((u * 4 + cut * 0.6f + row * 0.5f) % 1f) < 0.03f) c = mul(c, 0.5f);
        if (Math.abs(v - 0.5f) < 0.07f) {                   // the vent: a dark slot between two capping boards
            float e = Math.abs(v - 0.5f);
            c = e < 0.035f ? lerp(SOOT, 0xFF4A2814, vnoise(u, v, 20, 2, 9) * 0.6f) : mul(boards(v, u, S, false, 17), 1.1f);
        }
        float edge = Math.min(Math.min(u, 1 - u), Math.min(v, 1 - v));
        if (edge < 0.04f) c = mul(c, 0.7f);
        return c;
    }

    static final int CLAY = 0xFFB4693C, CLAY_L = 0xFFD08A56, CLAY_D = 0xFF7E4426, STRAW = 0xFFDCC07A, STONE = 0xFF8A8680, STONE_D = 0xFF54514C;

    /** Daubed clay: vertical hand-smears, straw, fine cracks. */
    static int daub(float u, float v, int seed) {
        float smear = fbm(u * 1f, v * 0.35f, 10, 3, seed, 3), fine = fbm(u, v, 16, 16, seed + 3, 2);
        int c = lerp(CLAY_D, CLAY_L, 0.15f + smear * 0.7f + (fine - 0.5f) * 0.25f);
        // straw: short bright strands at a slant
        for (int k = 0; k < 14; k++) {
            float sx = rnd(k, 1, seed), sy = rnd(k, 2, seed), ang = (rnd(k, 3, seed) - 0.5f) * 1.4f, len = 0.05f + rnd(k, 4, seed) * 0.06f;
            float dx = u - sx, dy = v - sy, ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            float along = dx * sa + dy * ca, off = dx * ca - dy * sa;
            if (Math.abs(off) < 0.008f && Math.abs(along) < len) c = lerp(c, STRAW, 0.75f);
        }
        // cracks: a thin dark line along a ridge of noise
        float cr = Math.abs(fbm(u, v, 5, 5, seed + 9, 3) - 0.5f);
        if (cr < 0.012f) c = mul(c, 0.55f);
        return c;
    }

    static int fieldstone(float u, float v, int seed) {
        // irregular stones in mortar: the nearest of a few jittered points makes the stone, the gap is mortar
        float best = 9, second = 9; int id = 0;
        int nx = 5, ny = 2;
        float x = u * nx, y = v * ny;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = (int) Math.floor(x) + i, cy = (int) Math.floor(y) + j;
            float px = cx + 0.2f + 0.6f * rnd(Math.floorMod(cx, nx), Math.floorMod(cy, ny), seed), py = cy + 0.2f + 0.6f * rnd(Math.floorMod(cx, nx), Math.floorMod(cy, ny), seed + 1);
            float d = (float) Math.hypot((x - px) * 1.0f, (y - py) * 1.6f);
            if (d < best) { second = best; best = d; id = hash(Math.floorMod(cx, nx), Math.floorMod(cy, ny), seed); } else if (d < second) second = d;
        }
        if (second - best < 0.09f) return 0xFF5C4A3C;       // mortar
        float tone = ((id >>> 8) & 255) / 255f, n = fbm(u, v, 12, 4, seed + 5, 2);
        int c = lerp(STONE_D, STONE, 0.35f + tone * 0.4f + (n - 0.5f) * 0.4f);
        if (second - best < 0.16f) c = mul(c, 0.82f);      // the stone's rounded edge
        return c;
    }

    static int bloomSide(float u, float v, int S) {
        int c = daub(u, v, 51);
        if (v > 0.80f) c = fieldstone(u, (v - 0.80f) / 0.20f, 61);        // a footing of fieldstones
        else if (v > 0.775f) c = mul(daub(u, v, 51), 0.7f);
        // the tuyere: a clay lip round the blowing hole, glowing within, heat-darkened round about
        float d = (float) Math.hypot((u - 0.5f) * 1.0f, (v - 0.62f) * 1.1f);
        if (d < 0.26f && v <= 0.775f) c = lerp(c, 0xFF5A2A18, (0.26f - d) / 0.26f * 0.55f);   // scorch
        if (d < 0.12f) {
            if (d > 0.085f) c = lerp(CLAY_L, CLAY, (d - 0.085f) / 0.035f);                       // the lip
            else { float g = 1f - d / 0.085f; c = lerp(0xFF2A140A, d < 0.04f ? EMBER_HOT : EMBER, Math.min(1f, g * 1.4f)); }
        }
        // soot and heat at the top
        if (v < 0.14f) c = lerp(c, 0xFF3A261C, (0.14f - v) / 0.14f * 0.8f);
        if (v < 0.04f) c = mul(CLAY_L, 0.95f);              // the rim's rounded lip
        return c;
    }

    static int bloomTop(float u, float v, int S) {
        float dx = u - 0.5f, dy = v - 0.5f, d = (float) Math.hypot(dx, dy);
        if (d > 0.47f) return lerp(daub(u, v, 71), 0xFF3A261C, 0.25f);
        if (d > 0.36f) {                                     // the clay rim, rounded: lit on one side
            float lit = 0.5f + 0.5f * (float) ((-dx - dy) / Math.max(0.001f, d)) * 0.6f;
            return mul(lerp(CLAY, CLAY_L, fbm(u, v, 12, 12, 73, 2)), 0.7f + lit * 0.5f);
        }
        if (d > 0.33f) return 0xFF22140C;
        // the throat: charcoal lumps with embers glowing between them
        float best = 9, second = 9; int id = 0; int n = 6;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            int cx = (int) Math.floor(u * n) + i, cy = (int) Math.floor(v * n) + j;
            float px = cx + 0.15f + 0.7f * rnd(Math.floorMod(cx, n), Math.floorMod(cy, n), 81), py = cy + 0.15f + 0.7f * rnd(Math.floorMod(cx, n), Math.floorMod(cy, n), 82);
            float dd = (float) Math.hypot(u * n - px, v * n - py);
            if (dd < best) { second = best; best = dd; id = hash(Math.floorMod(cx, n), Math.floorMod(cy, n), 83); } else if (dd < second) second = dd;
        }
        float heat = 1f - d / 0.33f;
        float gap = second - best, glowW = 0.06f + 0.10f * heat;   // the fire shows thinner towards the rim
        if (gap < glowW) return lerp(lerp(0xFF8A2A0C, EMBER, heat), EMBER_HOT, heat * heat * (0.3f + 0.7f * rnd(id, 1, 5)) * (1f - gap / glowW));   // fire between the lumps
        int c = lerp(0xFF1C1A1A, 0xFF4A4644, (((id >>> 8) & 255) / 255f) * 0.6f + (1 - best) * 0.3f);
        if ((id & 7) == 0) c = lerp(c, EMBER, 0.55f * heat);  // a lump burning through
        if (gap < glowW + 0.08f) c = lerp(c, 0xFF8A3A16, 0.45f * heat);   // glowing edges
        return c;
    }

    static int bloomBottom(float u, float v, int S) { return fieldstone(u, v, 91); }

    // ---- item pictures --------------------------------------------------------------------------------------------------
    /** An item picture at S x S (transparent background). */
    static int[] icon(int id, int S) {
        int[] t = new int[S * S];
        if (id == MarshintineSmokeworks.SMOKEHOUSE || id == MarshintineSmokeworks.BLOOMERY) {
            boolean sh = id == MarshintineSmokeworks.SMOKEHOUSE;
            int[] top = face(sh ? MarshintineSmokeworks.T_SMOKE_TOP : MarshintineSmokeworks.T_BLOOM_TOP, S), side = face(sh ? MarshintineSmokeworks.T_SMOKE_SIDE : MarshintineSmokeworks.T_BLOOM_SIDE, S);
            cube(t, S, top, side);
            return t;
        }
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            int c = switch (id) {
                case MarshintineSmokeworks.BOG_IRON -> lump(u, v, 0xFF7A3E1E, 0xFFC27438, 0xFF4A2412, 101, false);
                case MarshintineSmokeworks.IRON_BLOOM -> lump(u, v, 0xFF46464C, 0xFF84848C, 0xFF242428, 111, true);
                case MarshintineSmokeworks.SMOKED_MUTTON -> strip(u, v, 0xFF8E3C2A, 0xFFC27458, 0xFF3A1A10, 0xFFEADCC2, 121);
                case MarshintineSmokeworks.SMOKED_BEEF -> strip(u, v, 0xFF742618, 0xFFA44C36, 0xFF2C120A, 0xFFDCCCB2, 131);
                case MarshintineSmokeworks.SMOKED_VENISON -> strip(u, v, 0xFF5C2420, 0xFF8C463C, 0xFF22100A, 0xFFCDBCA4, 141);
                case MarshintineSmokeworks.SMOKED_POULTRY -> drumstick(u, v);
                case MarshintineSmokeworks.SMOKED_SALMON -> fillet(u, v);
                default -> fish(u, v);
            };
            t[y * S + x] = c;
        }
        outline(t, S);
        return t;
    }

    /** A cube in a three-quarter view from a top and a side face. */
    static void cube(int[] t, int S, int[] top, int[] side) {
        float cx = S / 2f, h = S * 0.25f;                   // top rhombus height half
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float px = x + 0.5f, py = y + 0.5f;
            // top: rhombus centred at (cx, h), half-width S/2 - 1
            float hw = S / 2f - 0.5f;
            float a = (px - cx) / hw, b = (py - h) / h;
            int c = 0;
            if (Math.abs(a) + Math.abs(b) <= 1f) {
                float fu = (a + b + 1) / 2f, fv = (b - a + 1) / 2f;
                c = mul(sample(top, S, fu, fv), 1.08f);
            } else if (py > h && py < S - 0.5f) {
                if (px < cx) {                               // left face
                    float fu = px / cx, top0 = h + fu * h;
                    float fv = (py - top0) / (S - 2 * h - 0.5f + 0f);
                    if (py >= top0 && fv <= 1f) c = mul(sample(side, S, fu, Math.max(0, fv)), 0.92f);
                } else {                                     // right face
                    float fu = (px - cx) / cx, top0 = 2 * h - fu * h;
                    float fv = (py - top0) / (S - 2 * h - 0.5f);
                    if (py >= top0 && fv <= 1f) c = mul(sample(side, S, fu, Math.max(0, fv)), 0.70f);
                }
            }
            t[y * S + x] = c;
        }
    }
    static int sample(int[] f, int S, float u, float v) {
        int x = Math.min(S - 1, Math.max(0, (int) (u * S))), y = Math.min(S - 1, Math.max(0, (int) (v * S)));
        return f[y * S + x];
    }

    static int lump(float u, float v, int base, int light, int dark, int seed, boolean bloom) {
        float dx = (u - 0.5f) / 0.40f, dy = (v - 0.55f) / 0.34f;
        float r = (float) Math.hypot(dx, dy) + (fbm(u, v, 6, 6, seed, 3) - 0.5f) * 0.45f;
        if (r > 1f) return 0;
        float shade = 0.5f - dx * 0.25f - dy * 0.35f + (fbm(u, v, 14, 14, seed + 1, 2) - 0.5f) * 0.5f;
        int c = lerp(dark, light, Math.max(0f, Math.min(1f, shade)));
        if (r > 0.86f) c = lerp(c, dark, (r - 0.86f) * 7f);
        float pit = vnoise(u, v, 11, 11, seed + 2);
        if (pit > 0.78f) c = bloom ? (pit > 0.9f ? EMBER : 0xFF18181C) : lerp(c, 0xFFE09048, (pit - 0.78f) * 4f);   // slag pits and glow; rust flecks
        return c;
    }

    /** A strip of smoked meat: a dark smoky bark, a cut face, a line of fat. */
    static int strip(float u, float v, int meat, int light, int bark, int fat, int seed) {
        float a = u * 0.85f + v * 0.55f;                     // along the strip, slanting
        float b = v - u * 0.35f;                             // across it
        if (a < 0.22f || a > 1.18f || b < 0.12f || b > 0.62f) return 0;
        float edge = Math.min(Math.min(a - 0.22f, 1.18f - a), Math.min(b - 0.12f, 0.62f - b));
        float n = fbm(u, v, 9, 9, seed, 3);
        int c = lerp(meat, light, n * 0.7f);
        if (Math.abs(b - 0.37f + (n - 0.5f) * 0.05f) < 0.025f) c = lerp(fat, light, 0.2f);   // fat
        if (edge < 0.05f) c = lerp(bark, meat, edge / 0.05f * 0.6f);
        if (n > 0.7f && edge < 0.12f) c = mul(c, 0.7f);      // smoke-dark patches
        return c;
    }

    static int drumstick(float u, float v) {
        float dx = (u - 0.42f) / 0.30f, dy = (v - 0.40f) / 0.26f;
        float r = (float) Math.hypot(dx, dy);
        if (r <= 1f) {
            float n = fbm(u, v, 10, 10, 151, 3);
            int c = lerp(0xFF6A2E12, 0xFFC27A3A, 0.25f + (0.55f - dx * 0.2f - dy * 0.35f) * 0.6f + (n - 0.5f) * 0.4f);
            if (r > 0.85f) c = mul(c, 0.7f);
            return c;
        }
        // the bone running down to the right, with its knuckle
        float bu = u - 0.62f, bv = v - 0.62f;
        float along = (bu + bv) * 0.707f, off = Math.abs(bu - bv) * 0.707f;
        if (along > -0.05f && along < 0.26f && off < 0.045f) return lerp(0xFFF0E6D0, 0xFFC8B89C, off / 0.045f);
        float k1 = (float) Math.hypot(u - 0.86f, v - 0.80f), k2 = (float) Math.hypot(u - 0.80f, v - 0.86f);
        if (k1 < 0.05f || k2 < 0.05f) return lerp(0xFFF6EEDC, 0xFFCDBDA0, Math.min(k1, k2) / 0.05f);
        return 0;
    }

    static int fillet(float u, float v) {
        float dx = (u - 0.5f) / 0.44f, dy = (v - 0.52f) / 0.26f;
        if (dx * dx + dy * dy > 1f) return 0;
        float flake = (float) Math.sin((u * 7 + v * 3) * Math.PI * 2) * 0.5f + 0.5f;
        int c = lerp(0xFFD2643A, 0xFFF4A274, 0.35f + flake * 0.35f + (fbm(u, v, 8, 8, 161, 2) - 0.5f) * 0.3f);
        if (flake > 0.92f) c = lerp(c, 0xFFFFE0C8, 0.6f);    // the white lines between flakes
        if (dy > 0.55f) c = lerp(c, 0xFF5A3A26, (dy - 0.55f) * 2.6f);   // the skin, smoke-browned
        if (dx * dx + dy * dy > 0.82f) c = mul(c, 0.78f);
        return c;
    }

    static int fish(float u, float v) {
        float dx = (u - 0.44f) / 0.36f, dy = (v - 0.52f) / 0.20f;
        boolean body = dx * dx + dy * dy <= 1f;
        boolean tail = u > 0.74f && u < 0.95f && Math.abs(v - 0.52f) < (u - 0.74f) * 1.1f;
        if (!body && !tail) return 0;
        if (!body) return lerp(0xFF4A2A12, 0xFF8A5A2A, Math.abs(v - 0.52f) * 3f);
        int c = lerp(0xFF9A5E24, 0xFFE8B464, 0.3f + Math.max(0f, -dy) * 0.5f + (fbm(u, v, 10, 6, 171, 2) - 0.5f) * 0.3f);
        if ((Math.abs(((u * 10 + v * 4) % 1f)) < 0.08f) && dy < 0.4f) c = mul(c, 0.82f);   // scales
        if (dx * dx + dy * dy > 0.78f) c = mul(c, 0.7f);
        if (Math.hypot(u - 0.20f, v - 0.47f) < 0.035f) c = 0xFF101010;   // the eye
        return c;
    }

    /** A thin dark outline round an icon's shape, as the game's other item pictures have. */
    static void outline(int[] t, int S) {
        int w = Math.max(1, S / 32);
        int[] o = t.clone();
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            if ((o[y * S + x] >>> 24) != 0) continue;
            boolean near = false;
            for (int j = -w; j <= w && !near; j++) for (int i = -w; i <= w; i++) {
                int xx = x + i, yy = y + j;
                if (xx >= 0 && yy >= 0 && xx < S && yy < S && (o[yy * S + xx] >>> 24) != 0) { near = true; break; }
            }
            if (near) t[y * S + x] = 0xFF1A1210;
        }
    }

    /** Averages an S x S picture down to 16 x 16 (for code that wants the small picture). */
    static int[] down16(int[] src, int S) {
        int[] t = new int[256]; int k = S / 16;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            long a = 0, r = 0, g = 0, b = 0;
            for (int j = 0; j < k; j++) for (int i = 0; i < k; i++) { int c = src[(y * k + j) * S + x * k + i]; int al = c >>> 24; a += al; r += ((c >> 16) & 255) * al; g += ((c >> 8) & 255) * al; b += (c & 255) * al; }
            int n = k * k;
            if (a == 0) continue;
            t[y * 16 + x] = ((int) (a / n) << 24) | ((int) (r / a) << 16) | ((int) (g / a) << 8) | (int) (b / a);
        }
        return t;
    }

    static void put(int[] sheet, int w, int x0, int y0, int S, int[] src) {
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            int idx = (y0 + y) * w + x0 + x;
            if (idx >= 0 && idx < sheet.length) sheet[idx] = src[y * S + x];
        }
    }
}
