package xyz.etworks.marshintine;

/** 16x16 logical-pixel canvas used by the clean-room procedural atlas generator. */
public final class MarshintinePixelCanvas {
    public static final int W = 16, H = 16;
    public final int[] px = new int[W * H];

    public MarshintinePixelCanvas() {}

    public MarshintinePixelCanvas copy() {
        MarshintinePixelCanvas c = new MarshintinePixelCanvas();
        System.arraycopy(px, 0, c.px, 0, px.length);
        return c;
    }

    public void clear() { java.util.Arrays.fill(px, 0); }
    public void fill(int argb) { java.util.Arrays.fill(px, argb); }

    public void set(int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < W && y < H) px[y * W + x] = argb;
    }

    public int get(int x, int y) {
        if (x < 0 || y < 0 || x >= W || y >= H) return 0;
        return px[y * W + x];
    }

    public void rect(int x0, int y0, int x1, int y1, int argb) {
        if (x0 > x1) { int t = x0; x0 = x1; x1 = t; }
        if (y0 > y1) { int t = y0; y0 = y1; y1 = t; }
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) set(x, y, argb);
    }

    public void hline(int y, int x0, int x1, int argb) { rect(x0, y, x1, y, argb); }
    public void vline(int x, int y0, int y1, int argb) { rect(x, y0, x, y1, argb); }

    public void frame(int x0, int y0, int x1, int y1, int argb) {
        hline(y0, x0, x1, argb); hline(y1, x0, x1, argb);
        vline(x0, y0, y1, argb); vline(x1, y0, y1, argb);
    }

    public void line(int x0, int y0, int x1, int y1, int argb) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            set(x0, y0, argb);
            if (x0 == x1 && y0 == y1) break;
            int e2 = err * 2;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
    }

    /** Filled ellipse using inclusive pixel center coordinates. */
    public void ellipse(int cx, int cy, int rx, int ry, int argb) {
        for (int y = cy - ry; y <= cy + ry; y++) {
            for (int x = cx - rx; x <= cx + rx; x++) {
                double dx = (x - cx) / (double) Math.max(1, rx);
                double dy = (y - cy) / (double) Math.max(1, ry);
                if (dx * dx + dy * dy <= 1.04) set(x, y, argb);
            }
        }
    }

    public void outlineEllipse(int cx, int cy, int rx, int ry, int argb) {
        MarshintinePixelCanvas tmp = new MarshintinePixelCanvas();
        tmp.ellipse(cx, cy, rx, ry, argb);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (tmp.get(x, y) != 0 && get(x, y) == 0) set(x, y, argb);
    }

    /** Copies opaque pixels from another canvas where this canvas is transparent. */
    public void stamp(MarshintinePixelCanvas src) {
        for (int i = 0; i < px.length; i++) if (((src.px[i] >>> 24) & 0xFF) != 0) px[i] = src.px[i];
    }

    public static int rgb(int r, int g, int b) {
        return 0xFF000000 | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int rgba(int r, int g, int b, int a) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    public static int clamp(int v) { return v < 0 ? 0 : (v > 255 ? 255 : v); }

    public static int shade(int argb, float mul) { return shade(argb, mul, mul, mul); }

    public static int shade(int argb, float mr, float mg, float mb) {
        int a = (argb >>> 24) & 0xFF;
        int r = clamp(Math.round(((argb >>> 16) & 0xFF) * mr));
        int g = clamp(Math.round(((argb >>> 8) & 0xFF) * mg));
        int b = clamp(Math.round((argb & 0xFF) * mb));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int mix(int a, int b, float t) {
        int aa = (a >>> 24) & 0xFF, ba = (b >>> 24) & 0xFF;
        int ar = (a >>> 16) & 0xFF, br = (b >>> 16) & 0xFF;
        int ag = (a >>> 8) & 0xFF, bg = (b >>> 8) & 0xFF;
        int ab = a & 0xFF, bb = b & 0xFF;
        int alpha = clamp(Math.round(aa + (ba - aa) * t));
        int r = clamp(Math.round(ar + (br - ar) * t));
        int g = clamp(Math.round(ag + (bg - ag) * t));
        int bl = clamp(Math.round(ab + (bb - ab) * t));
        return (alpha << 24) | (r << 16) | (g << 8) | bl;
    }

    /** Deterministic 0..255 hash, periodic for wrap-around material sampling. */
    public static int hash(int x, int y, int seed) {
        int h = seed * 0x9E3779B9 + (x & 15) * 0x85EBCA6B + (y & 15) * 0xC2B2AE35;
        h ^= h >>> 16; h *= 0x7FEB352D; h ^= h >>> 15; h *= 0x846CA68B; h ^= h >>> 16;
        return h & 0xFF;
    }

    /** Periodic value noise in [0,1] with bilinear smoothing (tileable on the 16x16 grid). */
    public static float periodicNoise(int x, int y, int period, int seed) {
        float fx = (x & 15) * period / 16f, fy = (y & 15) * period / 16f;
        int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy);
        float tx = fx - x0, ty = fy - y0;
        tx = tx * tx * (3f - 2f * tx); ty = ty * ty * (3f - 2f * ty);
        int x1 = (x0 + 1) % period, y1 = (y0 + 1) % period;
        float v00 = hash(x0 % period, y0 % period, seed) / 255f;
        float v10 = hash(x1, y0 % period, seed) / 255f;
        float v01 = hash(x0 % period, y1, seed) / 255f;
        float v11 = hash(x1, y1, seed) / 255f;
        float a = v00 + (v10 - v00) * tx, b = v01 + (v11 - v01) * tx;
        return a + (b - a) * ty;
    }
}
