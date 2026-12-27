package xyz.etworks.marshintine;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

/** v0.1.160 Highland Masonry's pictures: item icons, shaped blocks drawn in their own stone, names. All original. */
public final class MarshintineMasonryArt {
    private MarshintineMasonryArt() {}

    // ---- names -----------------------------------------------------------------------------------------------------
    /** The name an item shows, knowing its tag (a shaped block's stone and shape, a pouch's contents, a template's design). */
    public static String nameFor(int id, int tag) {
        int i = id & 0xFFFF;
        if (i == MarshintineMasonry.SHAPED && tag != 0) return MarshintineMasonry.shapedName(tag);
        if (i == MarshintineMasonry.BIT_POUCH) return MarshintineMasonry.pouchName(tag);
        if (i == MarshintineMasonry.TEMPLATE) return MarshintineMasonry.templateName(tag);
        if (i == MarshintineMasonry.MASON_CHISEL || i == MarshintineMasonry.FINE_CHISEL || i == MarshintineMasonry.MASON_HAMMER)
            return BetaMenuSystem.blockFullName(id) + " - CUTS " + MarshintineMasonry.MODES[MarshintineMasonry.modeOf(tag)];
        return BetaMenuSystem.blockFullName(id);
    }

    // ---- a carve drawn in its stone --------------------------------------------------------------------------------
    static final Map<Integer, MarshintineMasonry.Carve> PREVIEWS = new LinkedHashMap<>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer, MarshintineMasonry.Carve> e) { return size() > 256; }
    };
    /** A bench shape as it shows in a slot or on the bench (turned so its face looks at you). */
    public static MarshintineMasonry.Carve preview(int mat, int matMeta, int shape) {
        int k = (shape & 0x7F) << 24 | (matMeta & 0xFF) << 16 | (mat & 0xFFFF);   /* v0.1.172 flattened materials */
        synchronized (PREVIEWS) { return PREVIEWS.computeIfAbsent(k, q -> MarshintineMasonry.shaped(mat, matMeta, shape, 3, false)); }
    }

    /**
     * Draws a carve the way block icons are drawn (a top and two lit sides), part by part at an eighth grain, each part
     * showing its own piece of the material's picture.
     */
    public static void drawIso(BetaMenuSystem m, int x, int y, int sz, MarshintineMasonry.Carve c) {
        if (m.terrainTexId == 0 || c == null) return;
        int g = 8, k = c.res / g;
        boolean[] occ = new boolean[g * g * g];
        for (int yy = 0; yy < c.res; yy++) for (int zz = 0; zz < c.res; zz++) for (int xx = 0; xx < c.res; xx++)
            if (c.at(xx, yy, zz)) occ[(yy / k * g + zz / k) * g + xx / k] = true;
        int[] top = MarshintineMasonry.faceTile(c.mat, c.matMeta, 0), side = MarshintineMasonry.faceTile(c.mat, c.matMeta, 2), side2 = MarshintineMasonry.faceTile(c.mat, c.matMeta, 4);
        float cx = x + sz * 0.5f, cy = y + sz * 0.5f, rx = sz * 0.44f, ry = sz * 0.24f, h = sz * 0.46f;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, m.terrainTexId);
        glBegin(GL_QUADS);
        for (int sum = 0; sum <= 3 * (g - 1); sum++) for (int yy = 0; yy < g; yy++) for (int zz = 0; zz < g; zz++) {
            int xx = sum - yy - zz;
            if (xx < 0 || xx >= g || !occ[(yy * g + zz) * g + xx]) continue;
            float x0 = xx / (float) g, x1 = (xx + 1) / (float) g, y0 = yy / (float) g, y1 = (yy + 1) / (float) g, z0 = zz / (float) g, z1 = (zz + 1) / (float) g;
            if (yy + 1 >= g || !occ[((yy + 1) * g + zz) * g + xx]) {   // top
                glColor3f(1f, 1f, 1f);
                quad(cx, cy, rx, ry, h, top, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, x0, z0, x1, z1);
            }
            if (zz + 1 >= g || !occ[(yy * g + zz + 1) * g + xx]) {   // the +z side (left)
                glColor3f(0.82f, 0.82f, 0.82f);
                quad(cx, cy, rx, ry, h, side, x0, y1, z1, x1, y1, z1, x1, y0, z1, x0, y0, z1, x0, 1 - y1, x1, 1 - y0);
            }
            if (xx + 1 >= g || !occ[(yy * g + zz) * g + xx + 1]) {   // the +x side (right)
                glColor3f(0.62f, 0.62f, 0.62f);
                quad(cx, cy, rx, ry, h, side2, x1, y1, z1, x1, y1, z0, x1, y0, z0, x1, y0, z1, 1 - z1, 1 - y1, 1 - z0, 1 - y0);
            }
        }
        glEnd(); glDisable(GL_TEXTURE_2D);
    }
    /** One face: four corners (block units) projected, and its piece of the tile (u0, v0 .. u1, v1 in tile units). */
    static void quad(float cx, float cy, float rx, float ry, float h, int[] tile,
                     float ax, float ay, float az, float bx, float by, float bz, float qx, float qy, float qz, float dx, float dy, float dz,
                     float tu0, float tv0, float tu1, float tv1) {
        float t = 1f / 16f, eps = 0.0008f;
        float rv = MarshintineAtlasMap.ROW_V, base = MarshintineAtlasMap.tv(tile[1]);
        float u0 = tile[0] * t + tu0 * t + eps, u1 = tile[0] * t + tu1 * t - eps, v0 = base + tv0 * rv + eps * rv * 16, v1 = base + tv1 * rv - eps * rv * 16;
        glTexCoord2f(u0, v0); vtx(cx, cy, rx, ry, h, ax, ay, az);
        glTexCoord2f(u1, v0); vtx(cx, cy, rx, ry, h, bx, by, bz);
        glTexCoord2f(u1, v1); vtx(cx, cy, rx, ry, h, qx, qy, qz);
        glTexCoord2f(u0, v1); vtx(cx, cy, rx, ry, h, dx, dy, dz);
    }
    static void vtx(float cx, float cy, float rx, float ry, float h, float X, float Y, float Z) { glVertex2f(cx + (X - Z) * rx, cy - h + (X + Z) * ry + (1 - Y) * h); }

    /** A shaped block's slot shows its own shape in its own stone, over the plain icon. */
    public static void slotIcon(BetaMenuSystem m, int x, int y, int sz, int id, int tag) {
        if ((id & 0xFFFF) != MarshintineMasonry.SHAPED || tag == 0) return;
        int sh = MarshintineMasonry.tagShape(tag);
        if (sh >= MarshintineMasonry.shapes()) return;
        glDisable(GL_TEXTURE_2D); glColor3f(0.08f, 0.06f, 0.10f); BetaMenuSystem.fillRect(x - 1, y - 1, sz + 2, sz + 2);
        drawIso(m, x, y, sz, preview(MarshintineMasonry.tagMat(tag), MarshintineMasonry.tagMeta(tag), sh));
    }

    // ---- recipes ----------------------------------------------------------------------------------------------------
    /** The crafting grid (trimmed to its contents, h rows of w): the masonry tools and benches, or null. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 2 && w == 1 && p[0] == 85 && p[1] == 12) return new int[]{MarshintineMasonry.MASON_CHISEL, 1};
        if (h == 2 && w == 2 && p[0] == 85 && p[1] == 85 && ((p[2] == 12 && p[3] == 0) || (p[2] == 0 && p[3] == 12))) return new int[]{MarshintineMasonry.MASON_HAMMER, 1};   /* v0.1.162 */
        if (h == 2 && w == 2 && p[0] == 85 && p[1] == 141 && p[2] == 12 && p[3] == 12) return new int[]{MarshintineMasonry.FINE_CHISEL, 1};
        if (h == 2 && w == 3 && p[0] == 184 && p[1] == 140 && p[2] == 184 && p[3] == 184 && p[4] == 184 && p[5] == 184) return new int[]{MarshintineMasonry.BIT_POUCH, 1};
        if (h == 2 && w == 1 && p[0] == 143 && p[1] == 3) return new int[]{MarshintineMasonry.TEMPLATE, 2};
        if (h == 2 && w == 3 && p[0] == 25 && p[1] == 25 && p[2] == 25 && p[3] == 3 && p[4] == 85 && p[5] == 3) return new int[]{MarshintineMasonry.MASON_BENCH, 1};
        if (h == 2 && w == 3 && p[0] == 10 && p[1] == 10 && p[2] == 10 && p[3] == 4 && p[4] == 85 && p[5] == 4) return new int[]{MarshintineMasonry.JOINER_BENCH, 1};
        return null;
    }

    // ---- item pictures --------------------------------------------------------------------------------------------
    public static int[] icon16(int id) {
        int[] t = new int[256];
        int steel = 0xFF9AA2AC, steelHi = 0xFFD6DCE2, steelLo = 0xFF5E646C, oak = 0xFF7A5634, oakHi = 0xFF9C7246, oakLo = 0xFF54391F;
        switch (id) {
            case MarshintineMasonry.SHAPED -> {   // a little flight of slate steps
                int a = 0xFF8C9096, b = 0xFFB4B8BE, c = 0xFF5C6066;
                for (int y = 3; y <= 13; y++) for (int x = 2; x <= 13; x++) {
                    boolean in = y >= 9 || (y >= 6 && x >= 6) || x >= 10;
                    if (!in) continue;
                    boolean topEdge = y == 9 && x < 6 || y == 6 && x >= 6 && x < 10 || y == 3 && x >= 10;
                    t[y * 16 + x] = topEdge ? b : (x == 13 || y == 13 ? c : a);
                }
            }
            case MarshintineMasonry.MASON_CHISEL -> {   // a broad flat chisel, its oak grip bound in iron
                for (int i = 0; i < 9; i++) { int x = 3 + i, y = 12 - i; if (i < 5) { t[y * 16 + x] = oak; t[(y + 1) * 16 + x] = oakLo; t[y * 16 + x + 1] = oakHi; } else { t[y * 16 + x] = steel; t[(y + 1) * 16 + x] = steelLo; t[y * 16 + x + 1] = steelHi; } }
                t[7 * 16 + 8] = 0xFF3A3E44; t[8 * 16 + 7] = 0xFF3A3E44;   // the iron band
                t[2 * 16 + 12] = steelHi; t[2 * 16 + 13] = steelHi; t[3 * 16 + 13] = steel; t[1 * 16 + 13] = steelHi;   // the broad edge
            }
            case MarshintineMasonry.FINE_CHISEL -> {   // a slim point chisel crossed with a little hammer
                for (int i = 0; i < 10; i++) { int x = 2 + i, y = 13 - i; t[y * 16 + x] = i < 4 ? oak : i < 9 ? steel : steelHi; }
                for (int i = 0; i < 6; i++) t[(4 + i) * 16 + (4 + i)] = oakHi;   // the hammer's shaft
                for (int y = 2; y <= 5; y++) for (int x = 2; x <= 5; x++) if (x + y >= 5 && x + y <= 7) t[y * 16 + x] = y < 4 ? steelHi : steelLo;
            }
            case MarshintineMasonry.BIT_POUCH -> {   // a leather pouch tied at the neck, a few chips of stone spilling
                int le = 0xFF8A5A34, leHi = 0xFFAA7446, leLo = 0xFF5E3C20, cord = 0xFFD8C090;
                for (int y = 5; y <= 13; y++) for (int x = 3; x <= 12; x++) {
                    float dx = (x - 7.5f) / 4.6f, dy = (y - 9.5f) / 4.2f;
                    if (dx * dx + dy * dy > 1f) continue;
                    t[y * 16 + x] = dx < -0.4f || dy < -0.6f ? leHi : dx > 0.5f || dy > 0.6f ? leLo : le;
                }
                for (int x = 6; x <= 9; x++) { t[4 * 16 + x] = cord; t[3 * 16 + x] = le; }
                t[2 * 16 + 6] = leHi; t[2 * 16 + 9] = leHi; t[13 * 16 + 13] = 0xFFB4B8BE; t[12 * 16 + 14] = 0xFF8C9096; t[14 * 16 + 12] = 0xFF8C9096;
            }
            case MarshintineMasonry.TEMPLATE -> {   // a slate tablet with a rune cut in it
                for (int y = 2; y <= 13; y++) for (int x = 3; x <= 12; x++) t[y * 16 + x] = x == 3 || x == 12 || y == 2 || y == 13 ? 0xFF484C54 : ((x * 7 + y * 3) % 5 == 0 ? 0xFF7A808A : 0xFF6A707A);
                int[][] r = {{7, 4}, {7, 5}, {7, 6}, {7, 7}, {7, 8}, {7, 9}, {7, 10}, {7, 11}, {8, 5}, {9, 6}, {8, 8}, {9, 9}, {6, 6}, {5, 7}};
                for (int[] p : r) t[p[1] * 16 + p[0]] = 0xFFE2D6A8;
            }
            case MarshintineMasonry.MASON_HAMMER -> {   // a square iron head on an oak handle, its striking face bright
                for (int i = 0; i < 9; i++) { int x = 4 + i, y = 14 - i; if (x > 11) break; t[y * 16 + x] = i % 2 == 0 ? oak : oakHi; t[(y + 1) * 16 + x] = oakLo; }
                for (int y = 2; y <= 6; y++) for (int x = 8; x <= 14; x++) { if (Math.abs((x - 11) - (y - 4)) > 3) continue; t[y * 16 + x] = x + y <= 13 ? steelHi : x + y >= 18 ? steelLo : steel; }
                t[3 * 16 + 13] = 0xFFFFFFFF; t[2 * 16 + 12] = 0xFFFFFFFF;
            }
            case MarshintineMasonry.MASON_BENCH, MarshintineMasonry.JOINER_BENCH -> {   // a sturdy bench, a saw blade (joiner) or a stone wheel (mason) on top
                boolean joiner = id == MarshintineMasonry.JOINER_BENCH;
                for (int y = 7; y <= 9; y++) for (int x = 1; x <= 14; x++) t[y * 16 + x] = y == 7 ? oakHi : oak;
                for (int y = 10; y <= 14; y++) { t[y * 16 + 2] = oakLo; t[y * 16 + 3] = oak; t[y * 16 + 12] = oak; t[y * 16 + 13] = oakLo; }
                for (int x = 3; x <= 12; x++) t[12 * 16 + x] = oakLo;
                if (joiner) { for (int x = 5; x <= 10; x++) for (int y = 3; y <= 6; y++) if ((x - 7.5f) * (x - 7.5f) + (y - 6.5f) * (y - 6.5f) <= 10f) t[y * 16 + x] = (x + y) % 2 == 0 ? steelHi : steel; }
                else { for (int x = 4; x <= 11; x++) for (int y = 2; y <= 6; y++) if ((x - 7.5f) * (x - 7.5f) + (y - 6.5f) * (y - 6.5f) <= 14f) t[y * 16 + x] = (x == 7 || x == 8) && y >= 5 ? 0xFF3A3E44 : (x + y) % 3 == 0 ? 0xFFB4B8BE : 0xFF8C9096; }
            }
            default -> { }
        }
        return t;
    }
}
