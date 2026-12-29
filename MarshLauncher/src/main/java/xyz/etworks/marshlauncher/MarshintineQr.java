package xyz.etworks.marshlauncher;

import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * v0.1.215 Our own QR drawer (no library), for the two-factor setup link. Byte mode, error correction level M
 * (about 15% of the code can be lost), versions 1 to 10 (up to 213 bytes), all eight masks tried and the one with
 * the lowest penalty kept, as the QR standard (ISO/IEC 18004) lays out.
 */
public final class MarshintineQr {
    private MarshintineQr() { }

    /** Level M, per version 1..10: {EC codewords per block, blocks in group 1, data codewords each, blocks in group 2, data codewords each}. */
    static final int[][] M = {
            {}, {10, 1, 16, 0, 0}, {16, 1, 28, 0, 0}, {26, 1, 44, 0, 0}, {18, 2, 32, 0, 0}, {24, 2, 43, 0, 0},
            {16, 4, 27, 0, 0}, {18, 4, 31, 0, 0}, {22, 2, 38, 2, 39}, {22, 3, 36, 2, 37}, {26, 4, 43, 1, 44}};
    static final int[][] ALIGN = {{}, {}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34}, {6, 22, 38}, {6, 24, 42}, {6, 26, 46}, {6, 28, 50}};

    public static int dataCodewords(int v) { int[] m = M[v]; return m[1] * m[2] + m[3] * m[4]; }
    /** The smallest version that holds this many bytes, or -1. */
    public static int versionFor(int bytes) {
        for (int v = 1; v <= 10; v++) {
            int bits = 4 + (v < 10 ? 8 : 16) + bytes * 8;
            if (bits <= dataCodewords(v) * 8) return v;
        }
        return -1;
    }

    /** The modules of the code for this text (true is dark), without the quiet zone. */
    public static boolean[][] encode(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        int v = versionFor(data.length);
        if (v < 0) throw new IllegalArgumentException("too long for a QR code here: " + data.length + " bytes");
        int[] cw = codewords(data, v);
        int size = 17 + 4 * v;
        boolean[][] best = null; int bestPenalty = Integer.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            boolean[][] m = new boolean[size][size], fn = new boolean[size][size];
            functionPatterns(m, fn, v);
            placeData(m, fn, cw);
            applyMask(m, fn, mask);
            formatBits(m, mask);
            int p = penalty(m);
            if (p < bestPenalty) { bestPenalty = p; best = m; }
        }
        return best;
    }

    // ---- data and error correction ------------------------------------------------------------------------------------
    static int[] codewords(byte[] data, int v) {
        int cap = dataCodewords(v);
        BitBuf bb = new BitBuf();
        bb.add(0b0100, 4);                                  /* byte mode */
        bb.add(data.length, v < 10 ? 8 : 16);
        for (byte b : data) bb.add(b & 0xFF, 8);
        bb.add(0, Math.min(4, cap * 8 - bb.n));             /* terminator */
        while (bb.n % 8 != 0) bb.add(0, 1);
        for (int pad = 0xEC; bb.n < cap * 8; pad ^= 0xEC ^ 0x11) bb.add(pad, 8);
        int[] d = bb.bytes();
        int[] m = M[v]; int ec = m[0], blocks = m[1] + m[3];
        int[][] db = new int[blocks][], eb = new int[blocks][];
        int[] gen = generator(ec);
        for (int b = 0, at = 0; b < blocks; b++) {
            int len = b < m[1] ? m[2] : m[4];
            db[b] = Arrays.copyOfRange(d, at, at + len); at += len;
            eb[b] = remainder(db[b], gen, ec);
        }
        int[] out = new int[cap + ec * blocks]; int o = 0;
        int maxLen = Math.max(m[2], m[4]);
        for (int i = 0; i < maxLen; i++) for (int b = 0; b < blocks; b++) if (i < db[b].length) out[o++] = db[b][i];
        for (int i = 0; i < ec; i++) for (int b = 0; b < blocks; b++) out[o++] = eb[b][i];
        return out;
    }
    static final class BitBuf {
        int[] bits = new int[4096]; int n;
        void add(int val, int len) { for (int i = len - 1; i >= 0; i--) bits[n++] = (val >>> i) & 1; }
        int[] bytes() { int[] b = new int[n / 8]; for (int i = 0; i < n; i++) b[i / 8] |= bits[i] << (7 - i % 8); return b; }
    }
    /** GF(256) with the QR polynomial x^8 + x^4 + x^3 + x^2 + 1. */
    static int mul(int a, int b) {
        int r = 0;
        for (int i = 7; i >= 0; i--) { r = (r << 1) ^ ((r >>> 7) * 0x11D); r ^= ((b >>> i) & 1) * a; }
        return r & 0xFF;
    }
    /** The Reed-Solomon generator of this degree, highest power first (without its leading 1). */
    public static int[] generator(int deg) {
        int[] g = new int[deg]; g[deg - 1] = 1;
        int root = 1;
        for (int i = 0; i < deg; i++) {
            for (int j = 0; j < deg; j++) { g[j] = mul(g[j], root); if (j + 1 < deg) g[j] ^= g[j + 1]; }
            root = mul(root, 2);
        }
        return g;
    }
    public static int[] remainder(int[] data, int[] gen, int deg) {
        int[] r = new int[deg];
        for (int b : data) {
            int f = b ^ r[0];
            System.arraycopy(r, 1, r, 0, deg - 1); r[deg - 1] = 0;
            for (int i = 0; i < deg; i++) r[i] ^= mul(gen[i], f);
        }
        return r;
    }

    // ---- the symbol -----------------------------------------------------------------------------------------------------
    static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) { m[y][x] = dark; fn[y][x] = true; }
    static void functionPatterns(boolean[][] m, boolean[][] fn, int v) {
        int size = m.length;
        for (int i = 0; i < size; i++) { set(m, fn, 6, i, i % 2 == 0); set(m, fn, i, 6, i % 2 == 0); }   /* timing */
        finder(m, fn, 3, 3); finder(m, fn, size - 4, 3); finder(m, fn, 3, size - 4);
        int[] al = ALIGN[v];
        for (int i = 0; i < al.length; i++) for (int j = 0; j < al.length; j++) {
            if (i == 0 && j == 0 || i == 0 && j == al.length - 1 || i == al.length - 1 && j == 0) continue;
            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) set(m, fn, al[i] + dx, al[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
        }
        formatBits(m, 0);   /* reserve the format areas (redrawn per mask) */
        for (int i = 0; i < 9; i++) { fn[8][i] = true; fn[i][8] = true; }
        for (int i = 0; i < 8; i++) { fn[8][size - 1 - i] = true; fn[size - 1 - i][8] = true; }
        set(m, fn, 8, size - 8, true);   /* the dark module */
        if (v >= 7) {   /* version information, BCH(18, 6) */
            int rem = v;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = v << 12 | rem;
            for (int i = 0; i < 18; i++) {
                boolean d = ((bits >>> i) & 1) != 0;
                int a = size - 11 + i % 3, b = i / 3;
                set(m, fn, a, b, d); set(m, fn, b, a, d);
            }
        }
    }
    static void finder(boolean[][] m, boolean[][] fn, int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            int x = cx + dx, y = cy + dy;
            if (x < 0 || y < 0 || x >= m.length || y >= m.length) continue;
            int d = Math.max(Math.abs(dx), Math.abs(dy));
            set(m, fn, x, y, d != 2 && d != 4);
        }
    }
    /** Format information (level M is 00) under BCH(15, 5), masked with 101010000010010, in both copies. */
    static void formatBits(boolean[][] m, int mask) {
        int size = m.length, data = (0b00 << 3) | mask, rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) m[i][8] = bit(bits, i);
        m[7][8] = bit(bits, 6); m[8][8] = bit(bits, 7); m[8][7] = bit(bits, 8);
        for (int i = 9; i < 15; i++) m[8][14 - i] = bit(bits, i);
        for (int i = 0; i < 8; i++) m[8][size - 1 - i] = bit(bits, i);
        for (int i = 8; i < 15; i++) m[size - 15 + i][8] = bit(bits, i);
        m[size - 8][8] = true;
    }
    static boolean bit(int x, int i) { return ((x >>> i) & 1) != 0; }
    /** Data in the zigzag: two columns at a time from the right, up then down, skipping the timing column. */
    static void placeData(boolean[][] m, boolean[][] fn, int[] cw) {
        int size = m.length, i = 0, total = cw.length * 8;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) for (int j = 0; j < 2; j++) {
                int x = right - j;
                boolean upward = ((right + 1) & 2) == 0;
                int y = upward ? size - 1 - vert : vert;
                if (!fn[y][x] && i < total) { m[y][x] = ((cw[i >>> 3] >>> (7 - (i & 7))) & 1) != 0; i++; }
            }
        }
    }
    static void applyMask(boolean[][] m, boolean[][] fn, int mask) {
        for (int y = 0; y < m.length; y++) for (int x = 0; x < m.length; x++) {
            if (fn[y][x]) continue;
            boolean inv = switch (mask) {
                case 0 -> (x + y) % 2 == 0;
                case 1 -> y % 2 == 0;
                case 2 -> x % 3 == 0;
                case 3 -> (x + y) % 3 == 0;
                case 4 -> (x / 3 + y / 2) % 2 == 0;
                case 5 -> x * y % 2 + x * y % 3 == 0;
                case 6 -> (x * y % 2 + x * y % 3) % 2 == 0;
                default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
            };
            if (inv) m[y][x] = !m[y][x];
        }
    }
    /** The standard's four penalties: runs, 2x2 blocks, finder-like patterns, and dark/light balance. */
    static int penalty(boolean[][] m) {
        int n = m.length, p = 0;
        for (int pass = 0; pass < 2; pass++) for (int a = 0; a < n; a++) {
            int run = 1;
            for (int b = 1; b < n; b++) {
                boolean c = pass == 0 ? m[a][b] : m[b][a], prev = pass == 0 ? m[a][b - 1] : m[b - 1][a];
                if (c == prev) { run++; if (run == 5) p += 3; else if (run > 5) p++; } else run = 1;
            }
            for (int b = 0; b + 10 < n; b++) {
                boolean f1 = true, f2 = true;
                int[] pat = {1, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0};
                for (int k = 0; k < 11; k++) {
                    boolean c = pass == 0 ? m[a][b + k] : m[b + k][a];
                    if (c != (pat[k] == 1)) f1 = false;
                    if (c != (pat[10 - k] == 1)) f2 = false;
                }
                if (f1) p += 40; if (f2) p += 40;
            }
        }
        for (int y = 0; y + 1 < n; y++) for (int x = 0; x + 1 < n; x++) if (m[y][x] == m[y][x + 1] && m[y][x] == m[y + 1][x] && m[y][x] == m[y + 1][x + 1]) p += 3;
        int dark = 0; for (boolean[] r : m) for (boolean c : r) if (c) dark++;
        p += Math.abs(dark * 20 - n * n * 10) / (n * n) * 10;
        return p;
    }

    /** The code as a picture: {@code scale} pixels a module, with the 4-module quiet zone. */
    public static BufferedImage image(boolean[][] m, int scale, int dark, int light) {
        int q = 4, size = (m.length + q * 2) * scale;
        BufferedImage im = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int mx = x / scale - q, my = y / scale - q;
            boolean d = mx >= 0 && my >= 0 && mx < m.length && my < m.length && m[my][mx];
            im.setRGB(x, y, d ? dark : light);
        }
        return im;
    }
}
