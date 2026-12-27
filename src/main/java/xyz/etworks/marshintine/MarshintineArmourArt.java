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
            new Mat("iron_", 0xF2F5F8, 0xB4BBC4, 0x6F7681, 0x4A505A, 0xFFFFFF, Style.IRON),
            new Mat("gold_", 0xFFF3B0, 0xE9B83A, 0xA9741A, 0x7A4E0E, 0x3F86E0, Style.GOLD),
            new Mat("rose_crystal_", 0xFFE6F2, 0xEE8DBA, 0xB24E80, 0x7E2C58, 0xFFFFFF, Style.CRYSTAL),
            new Mat("wool_", 0xF2ECDF, 0x5E7F5A, 0x2E4C3A, 0xA8333A, 0xE8D8A0, Style.WOOL),
            new Mat("corundum_trimmed_", 0xE6EAF0, 0x9CA4B0, 0x5C6470, 0xB0262F, 0xFF7A80, Style.CORUNDUM),
            new Mat("voidsilver_", 0xA894E0, 0x5A4894, 0x2E2456, 0x1A1434, 0xE6C8FF, Style.VOID),
            new Mat("astral_", 0x8AA6E2, 0x3A5296, 0x1E2C5E, 0xE2BE5E, 0xFFFFFF, Style.ASTRAL),
            new Mat("harvesters_", 0xF7E6A4, 0xD9B95E, 0x9C7C34, 0x6B4422, 0xC23A2A, Style.STRAW),
            new Mat("miners_lantern", 0xC09468, 0x8E6A44, 0x5A3E24, 0xD6AE4C, 0xFFE08A, Style.LANTERN),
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
    static int shadeTo(int a, int b, double t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    /*
     * v0.1.156 Armour Art: every piece is drawn from a plate plan first, then dressed in its material.
     * The plan gives each pixel one of six tones (0 outline .. 5 highlight) the way a pixel artist would shade a
     * rounded plate lit from above-left: a bright rim along the top and the left, a darker bottom and right, a
     * gentle fall of light down each plate, and real parts: a brow band and cheek guards on the helm, pectoral plates
     * with a keel and faulds on the breastplate, pauldrons over a mail sleeve and a bracer, a belt with a buckle and
     * tassets on the hips, knee cops on the legs, cuffs, toe caps and soles on the boots. The material then gives the
     * tones their colours and adds its own surface: rivets, filigree, facets, a knitted tartan, red corundum edging,
     * glowing veins, gold rims and stars, woven straw or brass binding.
     */
    static final int T_OUT = 0, T_DARK = 1, T_LOW = 2, T_MID = 3, T_LIGHT = 4, T_HIGH = 5;
    /** Six tones of a material, outline to highlight. */
    static int[] tones(Mat m) {
        return new int[]{shade(m.lo, 0.58), opaque(m.lo), shadeTo(m.lo, m.mid, 0.55), opaque(m.mid), shadeTo(m.mid, m.hi, 0.55), opaque(m.hi)};
    }
    static boolean soft(Mat m) { return m.style == Style.WOOL || m.style == Style.STRAW; }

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
        int[] tn = tones(m);
        for (int f = 0; f < 6; f++) {
            int fx = faces[f][0], fy = faces[f][1], fw = faces[f][2], fh = faces[f][3];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                int px = fx + x, py = fy + y;
                boolean side = f >= 2, front = f == 3;
                if (kind == 4 && ((side && y < fh - 5) || f == 0)) continue;
                if (kind == 6 && ((side && y < fh - 4) || f == 0)) continue;
                if (kind == 5 && f == 0) continue;
                if (kind == 1 && front && x >= 1 && x <= fw - 2 && y >= 3 && !(noseGuard(m) && y <= 4 && (x == fw / 2 || x == fw / 2 - 1))) continue;   // the face stays open
                img[py * 64 + px] = colour(m, tn, kind, f, x, y, fw, fh, px, py);
            }
        }
    }
    static boolean noseGuard(Mat m) { return m.style == Style.IRON || m.style == Style.CORUNDUM || m.style == Style.VOID; }

    /** The plate plan: the tone of a pixel before the material dresses it. */
    static int plan(Mat m, int kind, int f, int x, int y, int fw, int fh) {
        boolean side = f >= 2, front = f == 3, back = f == 5;
        if (f == 1) return T_OUT;                                            // undersides
        if (f == 0) {                                                        // tops: lit, with a ridge
            if (x == 0 || y == 0) return T_LIGHT;
            if (x == fw - 1 || y == fh - 1) return T_LOW;
            if (kind == 1 && (x == fw / 2 || x == fw / 2 - 1)) return T_HIGH;   // the helm's crest
            return T_MID + (kind == 3 && x == 1 && y == 1 ? 2 : 0);
        }
        int t = y < fh / 2 ? T_MID : T_LOW;                                  // light falls off down the plate
        if (x == 0) t = Math.min(T_HIGH, t + 1);                             // lit left edge
        if (x == fw - 1) t = T_DARK;                                         // shadowed right edge
        if (y == 0) t = x == 0 ? T_HIGH : T_LIGHT;                           // bright top rim
        if (y == fh - 1) t = T_DARK;
        switch (kind) {
            case 1 -> {                                                      // helm
                if (y == 1 && x > 0 && x < fw - 1) t = T_MID;
                if (y == 2) t = x == fw - 1 ? T_OUT : T_DARK;                // the brow band's shadow
                if (front && y >= 3) t = y == fh - 1 ? T_DARK : (x == 0 ? T_LIGHT : T_LOW);   // cheek guards (and nose guard)
                if (front && y >= 3 && x > 0 && x < fw - 1) t = y == 3 ? T_LIGHT : T_MID;
                if ((f == 2 || f == 4) && y == 4) t = T_DARK;                // the ear plate's seam
                if ((f == 2 || f == 4) && y == 5) t = x == 0 ? T_HIGH : T_LIGHT;
                if (back && y == 4) t = T_DARK;                              // the neck guard
                if (back && y == 5) t = T_LIGHT;
            }
            case 2 -> {                                                      // breastplate
                if (front && y == 0 && x >= 2 && x <= fw - 3) t = T_OUT;     // the neck opening
                if (front && y >= 1 && y <= 8 && (x == fw / 2 - 1)) t = T_HIGH;   // the keel catches the light
                if (front && y >= 1 && y <= 8 && (x == fw / 2)) t = T_LOW;
                if (front && y == 5 && x != fw / 2 - 1) t = T_DARK;          // under the pectoral plates
                if (front && y == 6 && x > 0 && x < fw - 1 && x != fw / 2 - 1) t = T_LIGHT;
                if (side && y == 9) t = T_DARK;                              // the faulds
                if (side && y == 10) t = x == fw - 1 ? T_LOW : T_LIGHT;
                if (back && (x == fw / 2 || x == fw / 2 - 1) && y > 0 && y < 9) t = x == fw / 2 - 1 ? T_LOW : T_DARK;   // the spine
                if ((f == 2 || f == 4) && y <= 1 && y > 0) t = T_LOW;        // under the arm
            }
            case 3 -> {                                                      // sleeve: pauldron, mail, bracer
                if (y >= 1 && y <= 3) t = y == 1 ? T_LIGHT : T_MID;
                if (y == 3 && x == 0) t = T_LIGHT;
                if (y == 4) t = T_DARK;                                      // the pauldron's lip
                if (y >= 5 && y <= 8) t = x == fw - 1 ? T_DARK : soft(m) ? T_MID : (((x + y) & 1) == 0 ? T_MID : T_LOW);   // a mail (or knitted) sleeve
                if (y == 9) t = x == 0 ? T_HIGH : T_LIGHT;                   // the bracer
                if (y == 10) t = x == fw - 1 ? T_DARK : T_MID;
            }
            case 4 -> {                                                      // boots
                if (y == fh - 5) t = x == 0 ? T_HIGH : T_LIGHT;              // the cuff
                if (y == fh - 4) t = T_DARK;
                if (y == fh - 3) t = x == 0 ? T_LIGHT : T_MID;
                if (y == fh - 2) t = front ? (x == fw - 1 ? T_MID : T_LIGHT) : T_LOW;   // the toe cap
                if (y == fh - 1) t = T_OUT;                                  // the sole
            }
            case 5 -> {                                                      // legs: thigh, knee cop, greave
                if (y == 0) t = T_DARK;                                      // under the belt
                if (front && y == 5) t = x == fw - 1 ? T_LOW : T_HIGH;       // the knee cop
                if (front && y == 6) t = x == fw - 1 ? T_DARK : T_LOW;
                if (front && y == 4) t = T_DARK;
                if (side && y == 7) t = T_DARK;
                if (side && y == 8) t = x == 0 ? T_HIGH : T_LIGHT;
            }
            case 6 -> {                                                      // hips: belt, buckle, tassets
                if (y == fh - 4) t = T_OUT;
                if (y == fh - 3) t = x == 0 ? T_LIGHT : T_MID;
                if (front && (x == fw / 2 || x == fw / 2 - 1) && y >= fh - 3) t = x == fw / 2 ? T_DARK : T_LOW;   // the split between the tassets
            }
            default -> { }
        }
        return t;
    }

    static int colour(Mat m, int[] tn, int kind, int f, int x, int y, int fw, int fh, int px, int py) {
        int t = plan(m, kind, f, x, y, fw, fh);
        int c = tn[t];
        boolean side = f >= 2, front = f == 3;
        boolean rim = (t == T_LIGHT || t == T_HIGH) && x > 0;   /* rims run along the plates, not down the lit edge */
        switch (m.style) {
            case IRON -> {
                if (side && t == T_MID && n(px, py, 3) < 0.12) c = tn[T_LIGHT];                         // a little brushed glint
                if (kind == 2 && front && (y == 2 || y == 7) && (x == 1 || x == fw - 2)) c = tn[T_HIGH];   // rivets
                if (kind == 2 && front && (y == 3 || y == 8) && (x == 1 || x == fw - 2)) c = tn[T_DARK];
                if (kind == 1 && (f == 2 || f == 4) && y == 6 && x == fw / 2) c = tn[T_HIGH];
                if (kind == 3 && y == 2 && x == 1) c = tn[T_HIGH];
            }
            case GOLD -> {
                if (side && t >= T_MID && ((x * 2 - y + 40) % 9 == 0)) c = tn[T_HIGH];                  // a polished streak
                if (kind == 2 && front && y >= 2 && y <= 3 && (x == fw / 2 - 1 || x == fw / 2)) c = y == 2 && x == fw / 2 - 1 ? opaque(0x9CC8FF) : opaque(m.accent);   // the sapphire
                if (kind == 2 && front && (y == 7) && (x == 1 || x == fw - 2)) c = tn[T_DARK];        // filigree
                if (kind == 2 && front && (y == 8) && (x == 2 || x == fw - 3)) c = tn[T_DARK];
                if (kind == 1 && front && y == 1 && (x == fw / 2 - 1 || x == fw / 2)) c = opaque(m.accent);
            }
            case CRYSTAL -> {
                if (side && t >= T_LOW && t <= T_MID) {
                    int facet = Math.floorMod(x + y + kind + f, 5);
                    c = facet == 0 ? tn[T_HIGH] : facet <= 2 ? tn[T_LIGHT] : tn[T_MID];                 // facets
                    if (Math.floorMod(x - y + f, 4) == 0 && facet != 0) c = tn[T_LOW];
                }
                if (side && y == 0) c = opaque(m.accent);
            }
            case WOOL -> {                                                                            // a knitted Highland tartan
                int gx = px % 16, gy = py % 16;
                int g = (gx < 6 || gy < 6) ? m.lo : m.mid;
                if (gx == 9 || gy == 9) g = m.trim;
                if ((gx == 3 || gy == 3) && !(gx == 9 || gy == 9)) g = 0x2C3D66;
                double k = t == T_OUT ? 0.45 : t == T_DARK ? 0.7 : t == T_LOW ? 0.86 : t == T_MID ? 1.0 : t == T_LIGHT ? 1.12 : 1.22;
                if (((x + (y & 1)) & 1) == 0) k *= 0.93;                                              // the stitches
                c = shade(g, k);
                if (side && ((kind == 3 && y >= fh - 2) || (kind == 4 && y == fh - 4) || (kind == 2 && y == fh - 1))) c = (x & 1) == 0 ? shade(m.hi, 0.9) : shade(m.hi, 0.72);   // ribbed cuffs
                if (kind == 1 && f == 0 && (x == fw / 2 - 1 || x == fw / 2) && (y == fw / 2 - 1 || y == fw / 2)) c = (x + y) % 2 == 0 ? opaque(0xD8434A) : opaque(0xA8262E);   // the tam's bobble
                if (kind == 1 && side && y == 2) c = (x & 1) == 0 ? opaque(m.accent) : shade(m.accent, 0.8);   // the band round the brim
                if (t == T_OUT && !(kind == 4)) c = shade(m.lo, 0.5);
            }
            case CORUNDUM -> {
                if (side && rim) c = t == T_HIGH ? opaque(m.accent) : opaque(m.trim);                  // red corundum along the rims
                if (kind == 2 && front && y >= 3 && y <= 4 && (x == fw / 2 - 1 || x == fw / 2)) c = y == 3 && x == fw / 2 - 1 ? opaque(0xFFD0D2) : opaque(m.trim);   // a cut stone at the heart
                if (kind == 1 && front && y == 1 && (x == fw / 2 - 1 || x == fw / 2)) c = opaque(m.accent);
            }
            case VOID -> {
                if (side && t == T_DARK && kind != 4) c = (x + y) % 3 == 0 ? opaque(m.accent) : shadeTo(m.accent, m.mid, 0.45);   // the seams glow
                if (kind == 2 && front && y >= 2 && y <= 3 && (x == fw / 2 - 1 || x == fw / 2)) c = opaque(m.accent);   // the core
                if (side && t == T_MID && n(px, py, 7) < 0.07) c = shadeTo(m.accent, m.mid, 0.6);
            }
            case ASTRAL -> {
                if (side && rim) c = t == T_HIGH ? opaque(0xFFF0B8) : opaque(m.trim);                  // gold rims
                if (side && t == T_DARK) c = shade(m.trim, 0.62);
                if (side && (t == T_MID || t == T_LOW) && n(px, py, 11) < 0.06) c = opaque(m.accent);  // stars
                if (kind == 2 && front && y >= 2 && y <= 4 && x >= fw / 2 - 2 && x <= fw / 2 + 1) {    // a four-point star on the breast
                    boolean on = (y == 3 && x >= fw / 2 - 2 && x <= fw / 2) || (x == fw / 2 - 1 && y != 3);   /* a small four-point star */
                    if (on) c = y == 3 && x == fw / 2 - 1 ? opaque(0xFFFFFF) : opaque(m.trim);
                }
            }
            case STRAW -> {
                if (t >= T_LOW && t <= T_LIGHT) {
                    boolean warp = (((x >> 1) + (y >> 1)) & 1) == 0;
                    c = warp ? (t >= T_MID ? tn[T_LIGHT] : tn[T_MID]) : (t >= T_MID ? tn[T_MID] : tn[T_LOW]);   // woven straw
                    if (((x + y) & 1) == 0 && !warp) c = tn[T_LOW];
                }
                if (side && ((kind == 1 && y == 2) || (kind == 6 && y == fh - 4) || (kind == 2 && y == 9))) c = (x & 1) == 0 ? opaque(m.accent) : shade(m.accent, 0.78);   // the hat band, the sash
            }
            case LANTERN -> {
                if (side && rim) c = t == T_HIGH ? opaque(m.accent) : opaque(m.trim);                  // brass binding
                if (side && t == T_DARK) c = shade(m.trim, 0.55);
                if (kind == 1 && front && y <= 1 && (x == fw / 2 - 1 || x == fw / 2)) c = y == 0 ? opaque(0xFFF4C8) : opaque(m.accent);   // the lantern
                if (kind == 1 && front && y == 2 && (x == fw / 2 - 1 || x == fw / 2)) c = opaque(m.trim);
                if (side && t == T_MID && n(px, py, 5) < 0.1) c = tn[T_LOW];                           // scuffed leather
            }
        }
        return c;
    }

    // ---- item pictures --------------------------------------------------------------------------------------------
    /** A 16x16 item picture for a piece (0 helmet .. 3 boots) of a material, on the same shapes as the leather pictures. */
    public static int[] icon(Mat m, int piece) {
        int[] t = new int[256], tn = tones(m);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            if (!MarshintineLeatherArt.in(piece, x, y)) continue;
            boolean l = MarshintineLeatherArt.in(piece, x - 1, y), r = MarshintineLeatherArt.in(piece, x + 1, y), u = MarshintineLeatherArt.in(piece, x, y - 1), d = MarshintineLeatherArt.in(piece, x, y + 1);
            int tone;
            if (!r || !d) tone = T_OUT;                                       // outline in shadow (right and bottom)
            else if (!l || !u) tone = T_DARK;                                 // outline (left and top)
            else if (!MarshintineLeatherArt.in(piece, x - 1, y - 1) || !MarshintineLeatherArt.in(piece, x - 2, y) || !MarshintineLeatherArt.in(piece, x, y - 2)) tone = T_HIGH;   // the lit rim
            else if (!MarshintineLeatherArt.in(piece, x + 2, y) || !MarshintineLeatherArt.in(piece, x, y + 2) || !MarshintineLeatherArt.in(piece, x + 1, y + 1)) tone = T_LOW;   // the shadowed inner rim
            else tone = x + y < 13 ? T_LIGHT : x + y < 19 ? T_MID : T_LOW;   // light falls across from the top left
            int c = tn[tone];
            boolean inner = tone >= T_LOW && tone <= T_LIGHT;
            switch (m.style) {
                case IRON, CORUNDUM -> { if (inner && y % 5 == 3) c = tn[T_DARK]; if (inner && y % 5 == 4) c = tn[T_HIGH]; if (m.style == Style.CORUNDUM && tone == T_HIGH) c = opaque(m.trim); }
                case GOLD -> { if (inner && (x * 2 - y + 32) % 9 == 0) c = tn[T_HIGH]; }
                case CRYSTAL -> { if (inner) { int facet = Math.floorMod(x + y, 5); c = facet == 0 ? tn[T_HIGH] : facet <= 2 ? tn[T_LIGHT] : tn[T_MID]; } }
                case WOOL -> { int g = (x % 8 < 3 || y % 8 < 3) ? m.lo : m.mid; if (x % 8 == 5 || y % 8 == 5) g = m.trim; double k = tone == T_OUT ? 0.5 : tone == T_DARK ? 0.72 : tone == T_HIGH ? 1.2 : tone == T_LOW ? 0.88 : 1.0; c = shade(g, k * ((x + y) % 2 == 0 ? 1.0 : 0.93)); }
                case VOID -> { if (inner && (x == 7 || y % 5 == 2)) c = (x + y) % 2 == 0 ? opaque(m.accent) : shadeTo(m.accent, m.mid, 0.45); }
                case ASTRAL -> { if (tone == T_HIGH || tone == T_DARK) c = opaque(m.trim); if (inner && n(x, y, 13 + piece) < 0.08) c = opaque(m.accent); }
                case STRAW -> { if (inner) c = (((x >> 1) + (y >> 1)) & 1) == 0 ? tn[T_LIGHT] : tn[T_LOW]; }
                case LANTERN -> { if (tone == T_HIGH || tone == T_DARK) c = opaque(m.trim); }
            }
            t[y * 16 + x] = c;
        }
        if (m.style == Style.LANTERN && piece == 0) { t[5 * 16 + 7] = 0xFFFFF4C8; t[5 * 16 + 8] = 0xFFFFE08A; t[6 * 16 + 7] = 0xFFD6AE4C; t[6 * 16 + 8] = 0xFFD6AE4C; }
        if (m.style == Style.GOLD && piece == 1) { t[6 * 16 + 7] = 0xFF9CC8FF; t[6 * 16 + 8] = 0xFF3F86E0; t[7 * 16 + 7] = 0xFF3F86E0; t[7 * 16 + 8] = 0xFF1F56A8; }
        if (m.style == Style.CORUNDUM && piece == 1) { t[6 * 16 + 7] = 0xFFFFD0D2; t[6 * 16 + 8] = 0xFF000000 | m.trim; t[7 * 16 + 7] = 0xFF000000 | m.trim; t[7 * 16 + 8] = 0xFF7A1018; }
        if (m.style == Style.VOID && piece == 1) { t[6 * 16 + 7] = 0xFFFFFFFF; t[6 * 16 + 8] = 0xFF000000 | m.accent; }
        if (m.style == Style.WOOL && piece == 0) { t[2 * 16 + 7] = 0xFFD8434A; t[2 * 16 + 8] = 0xFFA8262E; }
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
