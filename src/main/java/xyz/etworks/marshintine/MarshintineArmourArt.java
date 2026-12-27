package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.153 textures for every armour material other than leather, painted in code (all original) on Minecraft's armour
 * layout: layer 1 holds the helmet (0,0 8x8x8), chestplate (16,16 8x12x4), sleeves (40,16 4x12x4) and boots (0,16
 * 4x12x4); layer 2 the leggings (0,16) and their waist (16,16). Helmets leave the face open, boots cover the foot and
 * the waist only the hips, as in Minecraft. Each material has its own look: riveted iron plates, engraved gold, faceted
 * rose crystal, knitted wool, steel trimmed with corundum, voidsilver with glowing veins, star-flecked astral plate,
 * woven straw for the harvester's set, and the miner's brass-bound lantern helm.
 */
public final class MarshintineArmourArt {
    private MarshintineArmourArt() {}

    enum Style { IRON, GOLD, CRYSTAL, WOOL, CORUNDUM, VOID, ASTRAL, STRAW, LANTERN }
    /** A material: its key prefix, colours from light to dark, a trim and an accent, and its style. */
    record Mat(String prefix, int hi, int mid, int lo, int trim, int accent, Style style) {}

    static final Mat[] MATS = {
            new Mat("iron_", 0xE4E7EC, 0xB9BEC6, 0x7E848E, 0x5E636C, 0xF6F8FA, Style.IRON),
            new Mat("gold_", 0xFBE58A, 0xE8C24A, 0xB48A26, 0x8A621A, 0xFFF4C0, Style.GOLD),
            new Mat("rose_crystal_", 0xFFD2E6, 0xF08AB8, 0xC0507E, 0x9A3A62, 0xFFFFFF, Style.CRYSTAL),
            new Mat("wool_", 0xF4EFE4, 0xE0D8C8, 0xB8AE9A, 0x9A8E78, 0xFFFFFF, Style.WOOL),
            new Mat("corundum_trimmed_", 0xD8DCE2, 0xA8AEB8, 0x707680, 0xB8323C, 0xFF6A72, Style.CORUNDUM),
            new Mat("voidsilver_", 0x9A88CC, 0x6E5AA8, 0x40326E, 0x2A2048, 0xD6B8FF, Style.VOID),
            new Mat("astral_", 0xD8E6FA, 0xA8C0EC, 0x7088C0, 0xD8B860, 0xFFFFFF, Style.ASTRAL),
            new Mat("harvesters_", 0xF0DC90, 0xD8B860, 0xA88A3E, 0x6E4A26, 0xFFF0B0, Style.STRAW),
            new Mat("miners_lantern", 0xB08A58, 0x9A7A48, 0x6A4E2A, 0xC8A040, 0xFFD27A, Style.LANTERN),
    };

    /** The material of an armour item, or null (leather has its own art; the wings are drawn as wings). */
    public static Mat of(int id) {
        if (id == MarshintineEloyion.WINGS || MarshintineCurses.isLeather(id)) return null;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
        if (d == null || d.key == null) return null;
        for (Mat m : MATS) if (d.key.startsWith(m.prefix)) return m;
        return null;
    }

    static double n(int x, int y, int s) { long h = MarshintineNoise.hash(0xA7A7L + s, x, y); return ((h >>> 11) & 0xFFFF) / 65535.0; }
    static int shade(int rgb, double k) {
        int r = (int) Math.max(0, Math.min(255, (rgb >> 16 & 255) * k)), g = (int) Math.max(0, Math.min(255, (rgb >> 8 & 255) * k)), b = (int) Math.max(0, Math.min(255, (rgb & 255) * k));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
    static int opaque(int rgb) { return 0xFF000000 | rgb; }

    /** One layer of a material: 64x32 ARGB, see-through where the armour does not reach. */
    static int[] paint(Mat m, int layer) {
        int[] img = new int[64 * 32];
        if (layer == 1) { box(img, m, 0, 0, 8, 8, 8, 1); box(img, m, 16, 16, 8, 12, 4, 2); box(img, m, 40, 16, 4, 12, 4, 3); box(img, m, 0, 16, 4, 12, 4, 4); }
        else { box(img, m, 0, 16, 4, 12, 4, 5); box(img, m, 16, 16, 8, 12, 4, 6); }
        return img;
    }

    /** kind: 1 helmet, 2 chest, 3 arm, 4 boots, 5 leg, 6 waist. Faces: top, bottom, right, front, left, back. */
    static void box(int[] img, Mat m, int u, int v, int w, int h, int d, int kind) {
        int[][] faces = {{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + d + w + d, v + d, w, h}};
        for (int f = 0; f < 6; f++) {
            int fx = faces[f][0], fy = faces[f][1], fw = faces[f][2], fh = faces[f][3];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                int px = fx + x, py = fy + y;
                boolean side = f >= 2, front = f == 3;
                if (kind == 4 && ((side && y < fh - 5) || f == 0)) continue;
                if (kind == 6 && ((side && y < fh - 4) || f == 0)) continue;
                if (kind == 1 && front && x >= 1 && x <= fw - 2 && y >= 3) continue;   // the face stays open
                img[py * 64 + px] = colour(m, kind, f, x, y, fw, fh, px, py);
            }
        }
    }

    static int colour(Mat m, int kind, int f, int x, int y, int fw, int fh, int px, int py) {
        boolean side = f >= 2, front = f == 3, edge = x == 0 || x == fw - 1 || y == 0 || y == fh - 1;
        double grain = 1.0 - (side ? y * 0.006 : 0);   /* v0.1.153 crisp: no noise, only a soft fall of light down each face */
        int c = m.mid;
        if (side && y == 0) c = m.hi;                    // the lit top edge
        if (edge && side && y == fh - 1) c = m.lo;       // the bottom edge in shadow
        if (side && (x == 0 || x == fw - 1) && y > 0) c = m.lo;   // a clean outline down each side
        if (side && x == 1 && y > 0 && y < fh - 1) c = shadeTo(m.mid, m.hi, 0.5);   // light catching the left edge
        switch (m.style) {
            case IRON -> {
                if (side && y > 0 && y % 4 == 0) c = m.lo;                                        // plate seams
                if (side && y % 4 == 1 && (x == 1 || x == fw - 2)) c = m.accent;                  // rivets below each seam
                if (side && y % 4 == 2 && x == fw / 2) c = m.hi;                                  // the ridge down each plate
                if (kind == 1 && front && y == 2) c = m.lo;                                       // the brow
                if (kind == 1 && front && y == 1 && (x == 1 || x == fw - 2)) c = m.accent;
            }
            case GOLD -> {
                if (side && edge) c = m.trim;                                                     // a darker border
                else if (side && ((x + y) % 4 == 0 && (x - y + 64) % 4 == 0)) c = m.accent;        // engraved diamonds
                else if (side && ((x + y) % 4 == 2 && (x - y + 64) % 4 == 2)) c = m.lo;
                if (kind == 2 && front && y >= 3 && y <= 5 && (x == fw / 2 || x == fw / 2 - 1)) c = 0xFF3A7ACC;   // a sapphire on the breast
            }
            case CRYSTAL -> {
                int band = ((x + y + (f * 3)) / 2) % 3;
                c = band == 0 ? m.hi : band == 1 ? m.mid : m.lo;                                  // facets
                if ((x - y + 64) % 5 == 0) c = m.accent;                                          // glints along the facets
                if (side && edge) c = m.trim;
            }
            case WOOL -> {
                c = ((x + (y % 2)) % 2 == 0) ? m.mid : shadeTo(m.mid, m.hi, 0.6);                 // knit stitches
                if (side && y >= fh - 2 && (x % 2 == 0)) c = m.lo;                                // ribbed cuffs
                if (side && y >= fh - 2 && (x % 2 == 1)) c = m.trim;
                if (kind == 1 && f == 0 && x >= fw / 2 - 1 && x <= fw / 2 && y >= fw / 2 - 1 && y <= fw / 2) c = 0xFFB3262A;   // a red bobble
                if (kind == 2 && side && (y == 4 || y == 7)) c = 0xFF2F5EA8;                      // a blue stripe on the jumper
            }
            case CORUNDUM -> {
                if (side && y > 0 && y % 4 == 0) c = m.lo;
                if (side && (edge)) c = m.trim;                                                   // corundum along every edge
                if (side && y % 4 == 2 && x == fw / 2) c = m.hi;
                if (kind == 2 && front && y >= 4 && y <= 5 && (x == fw / 2 || x == fw / 2 - 1)) c = m.accent;   // a cut stone at the heart
                if (kind == 1 && front && y == 1 && (x == fw / 2 || x == fw / 2 - 1)) c = m.accent;
            }
            case VOID -> {
                c = shadeTo(m.mid, m.lo, 0.35);
                if (side && (x == fw / 2 || (y % 5 == 2 && (x + y) % 2 == 0))) c = m.accent;     // glowing veins
                if (side && edge) c = m.trim;
            }
            case ASTRAL -> {
                if ((x * 7 + y * 5 + kind) % 11 == 0) c = m.accent;                               // stars, set in a pattern
                else if ((x * 3 + y * 7 + kind) % 13 == 0) c = m.hi;
                if (side && edge) c = m.trim;                                                     // gold rims
                if (kind == 2 && front && y == 3 && x == fw / 2) c = m.trim;
            }
            case STRAW -> {
                c = (((x / 2) + (y / 2)) % 2 == 0) ? m.mid : m.hi;                                // woven straw
                if ((x + y) % 2 == 0 && ((x / 2) + (y / 2)) % 2 == 1) c = m.lo;
                if (kind == 1 && side && y == fh - 3) c = m.trim;                                 // the hat band
                if ((kind == 2 || kind == 6) && side && y == fh - 3) c = m.trim;                  // a rope belt
                if (kind == 4 && side && y == fh - 1) c = m.trim;
            }
            case LANTERN -> {
                if (side && edge) c = m.trim;                                                     // brass binding
                if (side && y == fh - 3) c = m.trim;
                if (side && y == fh - 3 && x % 3 == 1) c = m.accent;
            }
        }
        if (kind == 4 && side && y == fh - 1 && m.style != Style.STRAW) c = shade(m.lo, 0.7);     // soles
        return shade(c, grain);
    }
    static int shadeTo(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    // ---- item pictures --------------------------------------------------------------------------------------------
    /** A 16x16 item picture for a piece (0 helmet .. 3 boots) of a material, on the same shapes as the leather pictures. */
    public static int[] icon(Mat m, int piece) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            if (!MarshintineLeatherArt.in(piece, x, y)) continue;
            boolean l = MarshintineLeatherArt.in(piece, x - 1, y), r = MarshintineLeatherArt.in(piece, x + 1, y), u = MarshintineLeatherArt.in(piece, x, y - 1), d = MarshintineLeatherArt.in(piece, x, y + 1);
            int c;
            if (!r || !d) c = shade(m.lo, 0.62);                 // outline in shadow (right and bottom)
            else if (!l || !u) c = m.lo;                          // outline (left and top)
            else if (!MarshintineLeatherArt.in(piece, x - 1, y - 1) || !MarshintineLeatherArt.in(piece, x - 2, y) || !MarshintineLeatherArt.in(piece, x, y - 2)) c = m.hi;   // the lit rim
            else c = m.mid;
            if (c == m.mid) switch (m.style) {
                case IRON, CORUNDUM -> { if (y % 4 == 0) c = m.lo; }
                case GOLD -> { if ((x + y) % 4 == 0 && (x - y + 32) % 4 == 0) c = m.accent; }
                case CRYSTAL -> { int band = ((x + y) / 2) % 3; c = band == 0 ? m.hi : band == 1 ? m.mid : m.lo; }
                case WOOL -> { if ((x + y) % 2 == 0) c = shadeTo(m.mid, m.hi, 0.6); }
                case VOID -> { if (x == 8 || x == 7 || y % 5 == 2) c = m.accent; }
                case ASTRAL -> { if ((x * 7 + y * 5) % 11 == 0) c = m.accent; }
                case STRAW -> { if (((x / 2) + (y / 2)) % 2 == 0) c = m.hi; }
                default -> { }
            }
            if (m.style == Style.CORUNDUM && c == m.lo && (!l || !u || !r || !d)) c = m.trim;      // corundum round the edge
            if ((m.style == Style.ASTRAL || m.style == Style.LANTERN) && (!l || !u)) c = m.trim;
            t[y * 16 + x] = 0xFF000000 | c;
        }
        if (m.style == Style.LANTERN && piece == 0) { t[5 * 16 + 7] = 0xFFFFD27A; t[5 * 16 + 8] = 0xFFFFE6A8; t[6 * 16 + 7] = 0xFFC8A040; t[6 * 16 + 8] = 0xFFC8A040; }
        if (m.style == Style.GOLD && piece == 1) { t[6 * 16 + 7] = 0xFF3A7ACC; t[6 * 16 + 8] = 0xFF6AA2E8; }
        if (m.style == Style.CORUNDUM && piece == 1) { t[6 * 16 + 7] = 0xFF000000 | m.accent; t[6 * 16 + 8] = 0xFF000000 | m.trim; }
        return t;
    }

    /** Paints the picture of every armour piece of every material into the item atlas, in memory (the atlas files stay as they are). */
    public static void paintItems(int[] sheet, int w, int cell) {
        for (int id = 1; id < 1024; id++) {
            Mat m = of(id); if (m == null) continue;
            int piece = MarshintineCombatGear.slotOf(id); if (piece < 0 || piece > 3) continue;
            int[] s = MarshintineAtlasMap.itemSlot(id); if (s == null) continue;
            MarshintineAtlasExt.paint(sheet, w, s[0] * cell, s[1] * cell, cell, icon(m, piece));
        }
    }

    // ---- GL ---------------------------------------------------------------------------------------------------------
    static final java.util.Map<Mat, int[]> TEX = new java.util.HashMap<>();
    static int texOf(Mat m, int layer) {
        int[] t = TEX.computeIfAbsent(m, k -> new int[2]);
        if (t[layer - 1] == 0) t[layer - 1] = MarshintineLeatherArt.upload(paint(m, layer), 64, 32, 0);
        return t[layer - 1];
    }

    /** One textured armour part, front +z like the skin model. slot: 0 helmet, 1 chest, 2 sleeve, 3 boot, 4 leg, 5 waist. */
    public static void part(Mat m, int slot, float light, float x0, float y0, float z0, float x1, float y1, float z1) {
        int layer = slot >= 4 ? 2 : 1;
        int[] uv = switch (slot) { case 0 -> new int[]{0, 0, 8, 8, 8}; case 1, 5 -> new int[]{16, 16, 8, 12, 4}; case 2 -> new int[]{40, 16, 4, 12, 4}; default -> new int[]{0, 16, 4, 12, 4}; };
        float k = light * (slot == 2 ? 0.92f : slot == 3 ? 0.9f : slot >= 4 ? 0.94f : 1f);
        glEnable(GL_TEXTURE_2D); glEnable(GL_ALPHA_TEST); glAlphaFunc(GL_GREATER, 0.1f);
        glBindTexture(GL_TEXTURE_2D, texOf(m, layer));
        glColor3f(k, k, k);
        glPushMatrix(); glScalef(-1f, 1f, -1f);
        MarshintineLeatherArt.texBox(-x1, y0, -z1, -x0, y1, -z0, uv[0], uv[1], uv[2], uv[3], uv[4], 0f);
        glPopMatrix();
        glDisable(GL_ALPHA_TEST); glDisable(GL_TEXTURE_2D);
    }
}
