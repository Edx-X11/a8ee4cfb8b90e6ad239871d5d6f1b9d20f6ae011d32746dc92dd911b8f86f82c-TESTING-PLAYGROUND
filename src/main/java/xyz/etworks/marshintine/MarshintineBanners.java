package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.153 Banners. A banner is a cloth of 20 x 40 pixels on a pole (standing) or a crossbar (on a wall), with a base
 * colour and up to 16 pattern layers, each in any colour. There are over 400 patterns, all original, in families:
 * stripes, halves, bends, crosses, borders, chevrons, cantons, discs and rings, lozenges, stars, checks and barry,
 * gradients, waves and zigzags, crescents, tartan setts, and the Highland motifs (thistle, stag, salmon, birlinn,
 * clarsach, knotwork and more) at several places and sizes. The common ones are free at the loom; the rest come from
 * pattern scrolls found in the realms. A design is kept once per realm (banners.txt) and an item's tag names it.
 */
public final class MarshintineBanners {
    private MarshintineBanners() {}

    public static final int W = 20, H = 40, MAX_LAYERS = 16;
    public static final int BANNER = 725, LOOM = 726, PATTERN_SCROLL = 727, FIRST_BED = 728, DYEABLE_BED = 744;
    public static final int FIRST_ITEM = BANNER, LAST_ITEM = DYEABLE_BED;

    // ---- patterns -----------------------------------------------------------------------------------------------
    /** A pattern: a stable key, a name, its scroll (0 = free at the loom) and its mask over the 20 x 40 cloth. */
    public record Pattern(String key, String name, int scroll, boolean[] mask) {}
    public static final List<Pattern> PATTERNS = new ArrayList<>();
    static final Map<String, Integer> BY_KEY = new HashMap<>();
    /** The pattern scrolls: 1.. (0 is "free"). */
    public static final String[] SCROLLS = {"", "HIGHLAND MOTIFS", "CELTIC KNOTWORK", "RUNES OF THE KEEPERS", "TARTAN SETTS", "SKY AND SEA", "THE OLD HOUSES"};

    interface Mask { boolean at(int x, int y); }
    static void add(String key, String name, int scroll, Mask m) {
        boolean[] b = new boolean[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) b[y * W + x] = m.at(x, y);
        BY_KEY.put(key, PATTERNS.size());
        PATTERNS.add(new Pattern(key, name, scroll, b));
    }
    public static int index(String key) { Integer i = BY_KEY.get(key); return i == null ? -1 : i; }
    public static Pattern pattern(int i) { return i >= 0 && i < PATTERNS.size() ? PATTERNS.get(i) : null; }

    static final String[] POS3 = {"LEFT", "MIDDLE", "RIGHT"}, POSV3 = {"TOP", "MIDDLE", "BOTTOM"};

    static void build() {
        // stripes (pales and fesses) at every place and in three widths
        for (int w : new int[]{2, 4, 6}) for (int i = 0; i + w <= W; i += (w == 2 ? 2 : w == 4 ? 4 : 7)) { final int a = i, ww = w; add("pale_" + w + "_" + i, "STRIPE " + w + " AT " + i, 0, (x, y) -> x >= a && x < a + ww); }
        for (int w : new int[]{4, 8, 12}) for (int i = 0; i + w <= H; i += w) { final int a = i, ww = w; add("fess_" + w + "_" + i, "BAND " + w + " AT " + i, 0, (x, y) -> y >= a && y < a + ww); }
        add("pale_centre_8", "BROAD PALE", 0, (x, y) -> x >= 6 && x < 14);
        // equal bands and pales: the k-th of n (the building blocks of most flags)
        for (int n = 2; n <= 9; n++) for (int k = 0; k < n; k++) { final int nn = n, kk = k; add("bands_" + n + "_" + k, "BAND " + (k + 1) + " OF " + n, 0, (x, y) -> y * nn / H == kk); }
        for (int n = 2; n <= 5; n++) for (int k = 0; k < n; k++) { final int nn = n, kk = k; add("pales_" + n + "_" + k, "PALE " + (k + 1) + " OF " + n, 0, (x, y) -> x * nn / W == kk); }
        add("fess_centre_14", "BROAD FESS", 0, (x, y) -> y >= 13 && y < 27);
        // halves
        add("half_left", "LEFT HALF", 0, (x, y) -> x < W / 2);
        add("half_right", "RIGHT HALF", 0, (x, y) -> x >= W / 2);
        add("half_top", "TOP HALF", 0, (x, y) -> y < H / 2);
        add("half_bottom", "BOTTOM HALF", 0, (x, y) -> y >= H / 2);
        add("per_bend", "PER BEND", 0, (x, y) -> x * 2 > y);
        add("per_bend_sinister", "PER BEND SINISTER", 0, (x, y) -> (W - 1 - x) * 2 > y);
        add("per_bend_inv", "PER BEND (BELOW)", 0, (x, y) -> x * 2 <= y);
        add("per_bend_sinister_inv", "PER BEND SINISTER (BELOW)", 0, (x, y) -> (W - 1 - x) * 2 <= y);
        add("thirds_v_middle", "MIDDLE THIRD (UPRIGHT)", 0, (x, y) -> x >= 7 && x < 13);
        add("thirds_h_middle", "MIDDLE THIRD", 0, (x, y) -> y >= 13 && y < 27);
        add("thirds_h_top", "TOP THIRD", 0, (x, y) -> y < 13);
        add("thirds_h_bottom", "BOTTOM THIRD", 0, (x, y) -> y >= 27);
        add("thirds_v_left", "LEFT THIRD", 0, (x, y) -> x < 7);
        add("thirds_v_right", "RIGHT THIRD", 0, (x, y) -> x >= 13);
        // bends
        for (int w : new int[]{2, 4, 6, 8}) { final int ww = w; add("bend_" + w, "BEND " + w, 0, (x, y) -> Math.abs(x * 2 - y) < ww * 1.2); add("bend_sinister_" + w, "BEND SINISTER " + w, 0, (x, y) -> Math.abs((W - 1 - x) * 2 - y) < ww * 1.2); }
        // crosses
        for (int w : new int[]{2, 4, 6}) {
            final int ww = w;
            add("cross_" + w, "CROSS " + w, 0, (x, y) -> Math.abs(x - 9.5) < ww / 2.0 || Math.abs(y - 19.5) < ww / 2.0);
            add("saltire_" + w, "SALTIRE " + w, 0, (x, y) -> Math.abs(x * 2 - y) < ww * 1.3 || Math.abs((W - 1 - x) * 2 - y) < ww * 1.3);
            add("cross_hoist_" + w, "NORDIC CROSS " + w, 0, (x, y) -> Math.abs(x - 6.5) < ww / 2.0 || Math.abs(y - 19.5) < ww / 2.0);
        }
        add("cross_high_4", "HIGH CROSS", 0, (x, y) -> Math.abs(x - 9.5) < 2 || Math.abs(y - 12.5) < 2);
        // borders and frames
        for (int t = 1; t <= 4; t++) { final int tt = t; add("border_" + t, "BORDER " + t, 0, (x, y) -> x < tt || y < tt || x >= W - tt || y >= H - tt); }
        for (int in : new int[]{2, 4, 6}) for (int t : new int[]{1, 2}) { final int a = in, tt = t; add("frame_" + in + "_" + t, "FRAME " + in + "/" + t, 0, (x, y) -> { int d = Math.min(Math.min(x, y), Math.min(W - 1 - x, H - 1 - y)); return d >= a && d < a + tt; }); }
        add("border_top_bottom", "TOP AND BOTTOM EDGES", 0, (x, y) -> y < 3 || y >= H - 3);
        add("border_sides", "SIDE EDGES", 0, (x, y) -> x < 3 || x >= W - 3);
        // chevrons and triangles
        for (int h : new int[]{10, 20, 30}) { final int hh = h; add("chevron_up_" + h, "CHEVRON " + h, 0, (x, y) -> y >= H - hh + Math.abs(x - 9.5) * hh / 10.0); add("chevron_down_" + h, "CHEVRON FROM THE TOP " + h, 0, (x, y) -> y < hh - Math.abs(x - 9.5) * hh / 10.0); }
        for (int d : new int[]{4, 6, 8, 10, 12, 14, 16, 20}) { final int dd = d; add("hoist_triangle_" + d, "HOIST TRIANGLE " + d, 0, (x, y) -> x < dd - Math.abs(y - 19.5) * dd / 20.0); add("fly_triangle_" + d, "FLY TRIANGLE " + d, 0, (x, y) -> W - 1 - x < dd - Math.abs(y - 19.5) * dd / 20.0); }
        add("pile", "PILE", 0, (x, y) -> Math.abs(x - 9.5) < (H - y) / 4.0);
        add("pile_inverted", "PILE FROM BELOW", 0, (x, y) -> Math.abs(x - 9.5) < y / 4.0);
        // cantons and quarters
        int[][] sizes = {{6, 10}, {10, 14}, {10, 20}};
        String[] corners = {"TOP LEFT", "TOP RIGHT", "BOTTOM LEFT", "BOTTOM RIGHT"};
        for (int s = 0; s < 3; s++) for (int c = 0; c < 4; c++) {
            final int sw = sizes[s][0], sh = sizes[s][1], cc = c;
            add("canton_" + c + "_" + sw + "x" + sh, "CANTON " + corners[c] + " " + sw + "x" + sh, 0, (x, y) -> ((cc & 1) == 0 ? x < sw : x >= W - sw) && ((cc & 2) == 0 ? y < sh : y >= H - sh));
        }
        add("quarters_check", "QUARTERLY", 0, (x, y) -> (x < W / 2) == (y < H / 2));
        // discs and rings at nine places
        double[] cx = {4.5, 9.5, 14.5}, cy = {9.5, 19.5, 29.5};
        for (int py = 0; py < 3; py++) for (int px = 0; px < 3; px++) for (int r : new int[]{3, 5, 8}) {
            if (r == 8 && px != 1) continue;
            final double ox = cx[px], oy = cy[py], rr = r + 0.5;
            add("disc_" + px + py + "_" + r, "ROUNDEL " + POSV3[py] + " " + POS3[px] + " " + r, 0, (x, y) -> (x - ox) * (x - ox) + (y - oy) * (y - oy) < rr * rr);
        }
        for (int r : new int[]{5, 8}) for (int t : new int[]{1, 2}) { final double rr = r + 0.5, tt = t; add("ring_" + r + "_" + t, "RING " + r + "/" + t, 0, (x, y) -> { double d = Math.sqrt((x - 9.5) * (x - 9.5) + (y - 19.5) * (y - 19.5)); return d < rr && d >= rr - tt; }); }
        // lozenges
        for (int s : new int[]{5, 8, 10}) { final int ss = s; add("lozenge_" + s, "LOZENGE " + s, 0, (x, y) -> Math.abs(x - 9.5) / ss + Math.abs(y - 19.5) / (ss * 2.0) <= 1); add("lozenge_outline_" + s, "LOZENGE OUTLINE " + s, 0, (x, y) -> { double v = Math.abs(x - 9.5) / ss + Math.abs(y - 19.5) / (ss * 2.0); return v <= 1 && v > 1 - 2.0 / ss; }); }
        add("lozenge_full", "GREAT LOZENGE", 0, (x, y) -> Math.abs(x - 9.5) / 10.0 + Math.abs(y - 19.5) / 20.0 <= 1);
        // stars at nine places, two sizes; a canton of small stars; a ring of stars
        for (int py = 0; py < 3; py++) for (int px = 0; px < 3; px++) for (int r : new int[]{3, 5}) { final double ox = cx[px], oy = cy[py], rr = r + 0.6; add("star_" + px + py + "_" + r, "STAR " + POSV3[py] + " " + POS3[px] + " " + r, 0, (x, y) -> star(x - ox, y - oy, rr)); }
        add("star_great", "GREAT STAR", 0, (x, y) -> star(x - 9.5, y - 19.5, 9.5));
        add("stars_canton", "CANTON OF STARS", 0, (x, y) -> x < 10 && y < 14 && ((x % 3 == 1 && y % 3 == 1) || (x % 3 == 2 && y % 3 == 2 && x < 9)));
        add("stars_ring", "RING OF STARS", 0, (x, y) -> { for (int k = 0; k < 12; k++) { double a = k * Math.PI / 6, sx = 9.5 + Math.sin(a) * 6.5, sy = 19.5 - Math.cos(a) * 6.5; if (star(x - sx, y - sy, 1.6)) return true; } return false; });
        // checks, paly and barry
        for (int s : new int[]{2, 4, 5, 10}) { final int ss = s; add("checky_" + s, "CHEQUY " + s, 0, (x, y) -> ((x / ss) + (y / ss)) % 2 == 0); }
        for (int n = 3; n <= 9; n++) { final int nn = n; add("paly_" + n, "PALY OF " + n, 0, (x, y) -> (x * nn / W) % 2 == 0); }
        for (int n = 3; n <= 13; n += (n < 7 ? 1 : 2)) { final int nn = n; add("barry_" + n, "BARRY OF " + n, 0, (x, y) -> (y * nn / H) % 2 == 0); }
        // gradients (ordered dither)
        String[] dirs = {"TOP", "BOTTOM", "LEFT", "RIGHT", "CENTRE"};
        for (int d = 0; d < 5; d++) for (int k = 0; k < 2; k++) {
            final int dd = d; final double str = k == 0 ? 1.0 : 0.6;
            add("gradient_" + d + "_" + k, "GRADIENT FROM " + dirs[d] + (k == 1 ? " (SOFT)" : ""), 0, (x, y) -> {
                double t = switch (dd) { case 0 -> 1 - y / (double) H; case 1 -> y / (double) H; case 2 -> 1 - x / (double) W; case 3 -> x / (double) W; default -> 1 - Math.min(1, Math.hypot((x - 9.5) / 10, (y - 19.5) / 20)); };
                return t * str > BAYER[(y & 3) * 4 + (x & 3)];
            });
        }
        // bricks, lattice, waves, zigzags
        add("bricks", "BRICKWORK", 0, (x, y) -> y % 4 == 3 || ((y / 4) % 2 == 0 ? x % 6 == 0 : x % 6 == 3));
        add("lattice", "FRETTY", 0, (x, y) -> (x + y) % 6 == 0 || (x - y + 60) % 6 == 0);
        add("diamonds", "LOZENGY", 0, (x, y) -> (Math.abs((x % 6) - 2.5) / 3 + Math.abs((y % 10) - 4.5) / 5) <= 1);
        for (int p : new int[]{10, 20, 30}) { final int pp = p; add("wave_" + p, "WAVY BAND AT " + p, 0, (x, y) -> Math.abs(y - pp - Math.sin(x * 0.9) * 1.6) < 2.2); }
        add("waves_base", "WAVES BELOW", 0, (x, y) -> y > 30 + Math.sin(x * 0.9) * 1.6);
        add("waves_all", "BARRY WAVY", 0, (x, y) -> ((int) Math.floor((y + Math.sin(x * 0.9) * 1.6) / 4)) % 2 == 0);
        add("zigzag_chief", "DANCETTY CHIEF", 0, (x, y) -> y < 6 + Math.abs((x % 4) - 2) * 1.5);
        add("zigzag_base", "DANCETTY BASE", 0, (x, y) -> y > H - 7 - Math.abs((x % 4) - 2) * 1.5);
        add("zigzag_pale", "DANCETTY PALE", 0, (x, y) -> Math.abs(x - 9.5) < 3 + Math.abs((y % 4) - 2) * 1.2);
        add("embattled", "EMBATTLED", 0, (x, y) -> y < 8 || (y < 11 && (x / 3) % 2 == 0));
        // crescents (sky and sea)
        for (int py = 0; py < 3; py++) for (int face = 0; face < 2; face++) for (int r : new int[]{4, 7}) {
            final double oy = cy[py], rr = r, sh = (face == 0 ? 1 : -1) * r * 0.55;
            add("crescent_" + py + face + "_" + r, "CRESCENT " + POSV3[py] + (face == 0 ? " WAXING" : " WANING") + " " + r, 5, (x, y) -> (x - 9.5) * (x - 9.5) + (y - oy) * (y - oy) < rr * rr && (x - 9.5 - sh) * (x - 9.5 - sh) + (y - oy) * (y - oy) >= rr * rr * 0.72);
        }
        add("sun", "SUN IN SPLENDOUR", 5, (x, y) -> { double dx = x - 9.5, dy = y - 19.5, d = Math.hypot(dx, dy); return d < 4.5 || (d < 9 && ((int) Math.round(Math.toDegrees(Math.atan2(dy, dx)) + 360) % 30 < 9)); });
        add("anchor_waves", "SEA BELOW, SKY ABOVE", 5, (x, y) -> y > 28 + Math.sin(x * 0.7) * 1.5 || (y < 6 && (x + y) % 5 == 0));
        // tartan setts: overchecks of thin lines at different spacings and widths
        int[][] setts = {{8, 1}, {8, 2}, {10, 1}, {10, 2}, {6, 1}, {12, 2}, {12, 3}, {16, 2}};
        String[] settNames = {"GLEN", "BLACKWATCH", "DRESS", "HUNTING", "PEAT", "CLAN", "ROYAL", "BROAD"};
        for (int s = 0; s < setts.length; s++) { final int sp = setts[s][0], lw = setts[s][1]; add("tartan_" + s, settNames[s] + " SETT", 4, (x, y) -> (x % sp) < lw || (y % sp) < lw || ((x + y) % 2 == 0 && ((x % sp) == sp / 2 || (y % sp) == sp / 2))); }
        // the motifs, each centred, high, low and small in the four corners, plus a large version
        for (int i = 0; i < MOTIFS.length; i++) {
            String[] m = MOTIFS[i]; String key = m[0], name = m[1]; int scroll = Integer.parseInt(m[2]);
            String[] art = Arrays.copyOfRange(m, 3, m.length);
            add(key, name, scroll, sprite(art, 9.5, 19.5, 1));
            add(key + "_high", name + " (HIGH)", scroll, sprite(art, 9.5, 10.5, 1));
            add(key + "_low", name + " (LOW)", scroll, sprite(art, 9.5, 29.5, 1));
            add(key + "_large", name + " (LARGE)", scroll, sprite(art, 9.5, 19.5, 1.5));
            add(key + "_pair", name + " (PAIR)", scroll, (x, y) -> sprite(art, 9.5, 11, 0.75).at(x, y) || sprite(art, 9.5, 28, 0.75).at(x, y));
            add(key + "_corners", name + " (FOUR CORNERS)", scroll, (x, y) -> sprite(art, 5, 8, 0.75).at(x, y) || sprite(art, 14, 8, 0.75).at(x, y) || sprite(art, 5, 31, 0.75).at(x, y) || sprite(art, 14, 31, 0.75).at(x, y));
            add(key + "_canton", name + " (IN THE CANTON)", scroll, sprite(art, 5.5, 7.5, 0.75));
        }
        // more of the old field divisions
        for (int n : new int[]{4, 6, 8}) { final int nn = n; add("bendy_" + n, "BENDY OF " + n, 0, (x, y) -> Math.floorMod((int) Math.floor((x * 2 - y) * nn / 40.0), 2) == 0); add("bendy_sinister_" + n, "BENDY SINISTER OF " + n, 0, (x, y) -> Math.floorMod((int) Math.floor(((W - 1 - x) * 2 - y) * nn / 40.0), 2) == 0); }
        for (int n : new int[]{8, 12}) { final int nn = n; add("gyronny_" + n, "GYRONNY OF " + n, 0, (x, y) -> Math.floorMod((int) Math.floor((Math.atan2(y - 19.5, (x - 9.5) * 2) + Math.PI) / (Math.PI * 2) * nn), 2) == 0); }
        add("chevronny", "CHEVRONNY", 0, (x, y) -> Math.floorMod((int) Math.floor((y - Math.abs(x - 9.5) * 2) / 6.0), 2) == 0);
        add("pall", "PALL", 0, (x, y) -> (y < 20 && Math.abs(x * 2 - y) < 4) || (y < 20 && Math.abs((W - 1 - x) * 2 - y) < 4) || (y >= 18 && Math.abs(x - 9.5) < 2.5));
        add("pall_inverted", "PALL FROM BELOW", 0, (x, y) -> (y > 20 && Math.abs(x * 2 - (H - 1 - y)) < 4) || (y > 20 && Math.abs((W - 1 - x) * 2 - (H - 1 - y)) < 4) || (y <= 22 && Math.abs(x - 9.5) < 2.5));
        add("flaunches", "FLAUNCHES", 0, (x, y) -> Math.pow((x + 4) / 9.0, 2) + Math.pow((y - 19.5) / 22.0, 2) < 1 || Math.pow((W + 3 - x) / 9.0, 2) + Math.pow((y - 19.5) / 22.0, 2) < 1);
        add("cross_and_saltire", "CROSS AND SALTIRE", 0, (x, y) -> Math.abs(x - 9.5) < 2 || Math.abs(y - 19.5) < 2 || Math.abs(x * 2 - y) < 2.6 || Math.abs((W - 1 - x) * 2 - y) < 2.6);
        add("cross_fimbriated", "CROSS (EDGED)", 0, (x, y) -> (Math.abs(x - 9.5) < 4 || Math.abs(y - 19.5) < 4) && !(Math.abs(x - 9.5) < 2 || Math.abs(y - 19.5) < 2));
        add("saltire_fimbriated", "SALTIRE (EDGED)", 0, (x, y) -> (Math.abs(x * 2 - y) < 6 || Math.abs((W - 1 - x) * 2 - y) < 6) && !(Math.abs(x * 2 - y) < 3 || Math.abs((W - 1 - x) * 2 - y) < 3));
        add("bordure_indented", "INDENTED BORDER", 0, (x, y) -> { int d = Math.min(Math.min(x, y), Math.min(W - 1 - x, H - 1 - y)); return d < 2 || (d < 3 && ((x + y) % 2 == 0)); });
        add("chief_wavy", "WAVY CHIEF", 0, (x, y) -> y < 7 + Math.sin(x * 0.9) * 1.5);
        add("base_mount", "MOUNT", 0, (x, y) -> y > 30 + Math.pow((x - 9.5) / 10.0, 2) * 8);
        add("tierce_hoist", "HOIST TIERCE", 0, (x, y) -> x < 7);
        add("stripe_diag_thin", "THIN BEND", 0, (x, y) -> Math.abs(x * 2 - y) < 1.4);
        // counterchanged versions of the shapes most used as "everything but" (inverted masks)
        String[] inv = {"border_2", "border_3", "lozenge_full", "lozenge_8", "disc_11_5", "disc_11_8", "half_left", "chevron_up_20", "hoist_triangle_10", "cross_4", "saltire_4", "ring_8_2", "star_great", "pile", "frame_4_2"};
        for (String k : inv) { int at = index(k); if (at < 0) continue; boolean[] src = PATTERNS.get(at).mask(); add(k + "_inverse", PATTERNS.get(at).name() + " (COUNTERCHANGED)", 0, (x, y) -> !src[y * W + x]); }
    }
    static final double[] BAYER = {0.03, 0.53, 0.16, 0.66, 0.78, 0.28, 0.91, 0.41, 0.22, 0.72, 0.09, 0.59, 0.97, 0.47, 0.84, 0.34};

    /** A five-pointed star of outer radius r at (dx, dy) from its centre. */
    static boolean star(double dx, double dy, double r) {
        // a true five-pointed star: the ten corners alternate between the outer radius and the inner one, point up
        double inner = r * 0.45; double px = dx + 0.5, py = dy + 0.5;   // sample the pixel's middle
        boolean in = false;
        for (int i = 0, j = 9; i < 10; j = i++) {
            double ri = (i % 2 == 0) ? r : inner, rj = (j % 2 == 0) ? r : inner;
            double ai = -Math.PI / 2 + i * Math.PI / 5, aj = -Math.PI / 2 + j * Math.PI / 5;
            double xi = Math.cos(ai) * ri, yi = Math.sin(ai) * ri, xj = Math.cos(aj) * rj, yj = Math.sin(aj) * rj;
            if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) in = !in;
        }
        return in;
    }

    /** A sprite drawn from rows of '#', centred at (ox, oy), scaled. */
    static Mask sprite(String[] art, double ox, double oy, double s) {
        int h = art.length, w = art[0].length();
        return (x, y) -> {
            int sx = (int) Math.floor((x - ox) / s + w / 2.0), sy = (int) Math.floor((y - oy) / s + h / 2.0);
            return sx >= 0 && sy >= 0 && sx < w && sy < h && art[sy].charAt(sx) == '#';
        };
    }

    /** The Highland motifs: key, name, scroll, then the art (12 wide). All original. */
    static final String[][] MOTIFS = {
            {"thistle", "THISTLE", "1", "...#.##.#...", "..########..", ".##########.", "..########..", "...######...", "....####....", ".....##.....", "..#..##..#..", ".###.##.###.", "..####.###..", ".....##.....", ".....##....."},
            {"stag", "STAG'S HEAD", "1", "#.#......#.#", "###......###", ".##.#..#.##.", "..###..###..", "....####....", "...######...", "..##.##.##..", "...######...", "....####....", "....####....", ".....##.....", "............"},
            {"salmon", "LEAPING SALMON", "1", "........##..", "......####..", ".....#####..", "....######..", "...#######..", "..#######...", ".#######....", "######......", ".####.......", "..##........", ".###........", "##.#........"},
            {"birlinn", "BIRLINN", "1", ".....##.....", ".....###....", ".....####...", ".....#####..", ".....######.", ".....##.....", "#....##....#", "############", ".##########.", "..########..", "...######...", "............"},
            {"clarsach", "CLARSACH", "1", "##########..", "##.......##.", "#.#.......##", "#..#.......#", "#.#.#......#", "#..#.#.....#", "#.#.#.#...#.", "#..#.#.#.#..", "#.#.#.#.#...", "#..#.#.#....", "########....", "###........."},
            {"heather", "HEATHER SPRIG", "1", "....#..#....", "...###.##...", "....#.###...", "..##.#.#....", ".####.#.##..", "..##.#.####.", "....#.#.##..", "....##.#....", ".....##.....", ".....#......", ".....#......", "....#......."},
            {"knot", "ENDLESS KNOT", "2", "..###..###..", ".#...##...#.", "#...#..#...#", "#..#....#..#", ".##......##.", "..#..##..#..", "..#..##..#..", ".##......##.", "#..#....#..#", "#...#..#...#", ".#...##...#.", "..###..###.."},
            {"triskele", "TRISKELE", "2", "....####....", "..##....#...", ".#..###..#..", ".#.#...#.#..", "#..#.#.#..#.", "#..#..##..#.", ".#..#....#..", ".#...####.#.", "..#.......#.", "...##...##..", ".....###....", "............"},
            {"ring_cross", "RING CROSS", "2", ".....##.....", ".....##.....", "...######...", "..#..##..#..", "############", "############", "..#..##..#..", "...######...", ".....##.....", ".....##.....", ".....##.....", "....####...."},
            {"spiral", "SPIRAL", "2", "..######....", ".#......#...", "#..####..#..", "#.#....#.#..", "#.#.##.#.#..", "#.#.#..#.#..", "#.#..##..#..", "#..#....#...", ".#..####....", "..#.........", "...#########", "............"},
            {"rune_fehu", "RUNE OF WEALTH", "3", "...#........", "...#..##....", "...#.#......", "...##..##...", "...#.##.....", "...##.......", "...#........", "...#........", "...#........", "...#........", "...#........", "............"},
            {"rune_ward", "RUNE OF WARDING", "3", ".....#......", "..#..#..#...", "...#.#.#....", "....###.....", ".....#......", ".....#......", ".....#......", ".....#......", ".....#......", ".....#......", ".....#......", "............"},
            {"rune_way", "RUNE OF THE WAY", "3", "..#.....#...", "..##...##...", "..#.#.#.#...", "..#..#..#...", "..#.#.#.#...", "..##...##...", "..#.....#...", "..#.....#...", "..#.....#...", "..#.....#...", "..#.....#...", "............"},
            {"keeper_eye", "KEEPER'S EYE", "3", "............", "...######...", "..#......#..", ".#..####..#.", "#..#....#..#", "#..#.##.#..#", "#..#.##.#..#", "#..#....#..#", ".#..####..#.", "..#......#..", "...######...", "............"},
            {"anchor", "ANCHOR", "5", ".....##.....", "....#..#....", ".....##.....", "...######...", ".....##.....", ".....##.....", ".....##.....", "#....##....#", "##...##...##", ".##..##..##.", "..########..", "....####...."},
            {"star_compass", "COMPASS ROSE", "5", ".....##.....", ".....##.....", "....####....", ".#..####..#.", "..########..", "############", "############", "..########..", ".#..####..#.", "....####....", ".....##.....", ".....##....."},
            {"tower", "KEEP TOWER", "6", "#.#.#..#.#.#", "############", ".##########.", ".####..####.", ".####..####.", ".##########.", ".##########.", ".###.##.###.", ".###.##.###.", ".##########.", ".####..####.", ".####..####."},
            {"crown", "CROWN", "6", "............", "#....##....#", "##..####..##", "###.####.###", "############", "############", "#.##.##.##.#", "############", "############", "............", "............", "............"},
            {"sword", "CLAYMORE", "6", ".....##.....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", ".....##.....", "##########..", "..########..", ".....##.....", ".....##.....", "....####...."},
            {"wolf", "WOLF'S HEAD", "6", "#..........#", "##........##", "###......###", "############", "##.######.##", "############", ".##########.", "..########..", "...######...", "....#..#....", ".....##.....", "............"},
            {"oak", "OAK", "6", "...######...", "..########..", ".##########.", "############", "############", ".##########.", "..########..", "....####....", ".....##.....", ".....##.....", "....####....", "...######..."},
            {"leaf", "BROAD LEAF", "5", ".....##.....", "..#..##..#..", "..###.##.##.", "...######...", "#..######..#", "############", ".##########.", "..########..", "...######...", "##..####..##", ".....##.....", ".....##....."},
            {"hexagram", "SIX-POINTED STAR", "5", ".....##.....", "....#..#....", "############", ".#.#....#.#.", "..#......#..", ".#........#.", ".#........#.", "..#......#..", ".#.#....#.#.", "############", "....#..#....", ".....##....."},
            {"lion", "LION RAMPANT", "6", "..##........", ".####...#...", ".####..##...", "..###.###...", "..#######...", ".####.##....", "#.#######...", "..########..", "...##..###..", "...#....##..", "..##....###.", ".##......##."},
            {"mountain", "BEN AND GLEN", "5", "............", ".....#......", "....###.....", "...#####....", "..###.###.#.", ".###...#####", "####...#####", "###########.", "############", "############", "............", "............"},
    };

    // ---- the player's own patterns ---------------------------------------------------------------------------------
    /** Patterns drawn at the loom, kept in the game folder (banner_patterns.txt) so they serve in every realm. */
    static Path library;
    public static final List<Integer> CUSTOM = new ArrayList<>();
    public static synchronized void loadLibrary(Path gameRoot) {
        library = gameRoot == null ? null : gameRoot.resolve("banner_patterns.txt");
        if (library == null || !Files.isRegularFile(library)) return;
        try {
            for (String l : Files.readAllLines(library, StandardCharsets.UTF_8)) {
                String[] p = l.trim().split("\\|");
                if (p.length < 3 || !p[0].startsWith("custom_") || BY_KEY.containsKey(p[0])) continue;
                boolean[] m = unpack(p[2]); if (m == null) continue;
                addMask(p[0], p[1], m);
            }
        } catch (java.io.IOException ignored) { }
    }
    static void addMask(String key, String name, boolean[] m) {
        BY_KEY.put(key, PATTERNS.size()); CUSTOM.add(PATTERNS.size());
        PATTERNS.add(new Pattern(key, name, 0, m.clone()));
    }
    static String pack(boolean[] m) { StringBuilder b = new StringBuilder(); for (int i = 0; i < m.length; i += 4) { int v = 0; for (int k = 0; k < 4; k++) if (i + k < m.length && m[i + k]) v |= 8 >> k; b.append(Integer.toHexString(v)); } return b.toString(); }
    static boolean[] unpack(String hex) {
        if (hex.length() * 4 < W * H) return null;
        boolean[] m = new boolean[W * H];
        for (int i = 0; i < m.length; i++) { int v = Character.digit(hex.charAt(i / 4), 16); if (v < 0) return null; m[i] = (v & (8 >> (i % 4))) != 0; }
        return m;
    }
    /** Keeps a drawn pattern (once: the same drawing gives the same pattern) and returns its index, or -1 for an empty one. */
    public static synchronized int addCustom(boolean[] mask) {
        int n = 0; for (boolean v : mask) if (v) n++;
        if (n == 0) return -1;
        String bits = pack(mask);
        String key = "custom_" + Long.toHexString(crc(bits));
        Integer at = BY_KEY.get(key);
        if (at != null) return at;
        String name = "MY PATTERN " + (CUSTOM.size() + 1);
        addMask(key, name, mask);
        if (library != null) {
            List<String> lines = new ArrayList<>();
            for (int i : CUSTOM) { Pattern p = PATTERNS.get(i); lines.add(p.key() + "|" + p.name() + "|" + pack(p.mask())); }
            try { if (library.getParent() != null) Files.createDirectories(library.getParent()); MarshintineRegionStorage.writeAtomic(library, lines); } catch (java.io.IOException ignored) { }
        }
        return BY_KEY.get(key);
    }
    static long crc(String s) { java.util.zip.CRC32C c = new java.util.zip.CRC32C(); c.update(s.getBytes(StandardCharsets.US_ASCII)); return c.getValue() << 8 ^ s.length(); }

    // ---- designs --------------------------------------------------------------------------------------------------
    /** A design: base colour, then up to 16 layers of {pattern index, colour}. */
    public record Design(int base, int[] patterns, int[] colours) {
        public int layers() { return patterns.length; }
        public Design with(int pattern, int rgb) {
            if (patterns.length >= MAX_LAYERS) return this;
            int[] p = Arrays.copyOf(patterns, patterns.length + 1), c = Arrays.copyOf(colours, colours.length + 1);
            p[p.length - 1] = pattern; c[c.length - 1] = rgb & 0xFFFFFF; return new Design(base, p, c);
        }
        public Design withoutLast() { return patterns.length == 0 ? this : new Design(base, Arrays.copyOf(patterns, patterns.length - 1), Arrays.copyOf(colours, colours.length - 1)); }
        String line() {
            StringBuilder b = new StringBuilder(MarshintineLamps.hex(base));
            for (int i = 0; i < patterns.length; i++) { Pattern p = pattern(patterns[i]); if (p != null) b.append('|').append(p.key()).append(':').append(MarshintineLamps.hex(colours[i])); }
            return b.toString();
        }
        static Design parse(String line) {
            String[] parts = line.trim().split("\\|");
            int base = hexOf(parts[0]);
            List<Integer> p = new ArrayList<>(), c = new ArrayList<>();
            for (int i = 1; i < parts.length && p.size() < MAX_LAYERS; i++) {
                int k = parts[i].lastIndexOf(':'); if (k < 0) continue;
                int at = index(parts[i].substring(0, k)); if (at < 0) continue;   // a pattern this build does not know is left out
                p.add(at); c.add(hexOf(parts[i].substring(k + 1)));
            }
            return new Design(base, p.stream().mapToInt(Integer::intValue).toArray(), c.stream().mapToInt(Integer::intValue).toArray());
        }
        @Override public boolean equals(Object o) { return o instanceof Design d && d.base == base && Arrays.equals(d.patterns, patterns) && Arrays.equals(d.colours, colours); }
        @Override public int hashCode() { return base * 31 + Arrays.hashCode(patterns) * 17 + Arrays.hashCode(colours); }
    }
    static int hexOf(String s) { try { return Integer.parseInt(s.replace("#", "").trim(), 16) & 0xFFFFFF; } catch (NumberFormatException e) { return 0xF4F1E8; } }

    public static final int WHITE = 0xF4F1E8;
    public static Design plain(int base) { return new Design(base & 0xFFFFFF, new int[0], new int[0]); }

    /** The realm's designs: an item's tag is its design's place in this list, plus one (tag 0 = a plain white banner). */
    static final List<Design> DESIGNS = new ArrayList<>();
    static final Map<Design, Integer> DESIGN_IDS = new HashMap<>();
    static Path dir;
    public static synchronized void open(Path realmDir) {
        DESIGNS.clear(); DESIGN_IDS.clear(); TEX.clear(); dir = MarshintineRealmLayout.dataDir(realmDir);   /* v0.1.174 data/ */
        if (dir == null) return;
        Path f = dir.resolve("banners.txt");
        if (!Files.isRegularFile(f)) return;
        try { for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) if (!l.isBlank() && !l.startsWith("# ")) { Design d = Design.parse(l);   /* a design itself begins with its colour, #RRGGBB */ DESIGN_IDS.putIfAbsent(d, DESIGNS.size()); DESIGNS.add(d); } }
        catch (Exception ignored) { }
    }
    static void save() {
        if (dir == null) return;
        List<String> lines = new ArrayList<>(); lines.add("# Marshintine banner designs: base|pattern:colour|... (an item's tag is its line number among the designs, plus one)");
        for (Design d : DESIGNS) lines.add(d.line());
        try { Files.createDirectories(dir); MarshintineRegionStorage.writeAtomic(dir.resolve("banners.txt"), lines); } catch (java.io.IOException ignored) { }
    }
    /** The tag for a design (it is added to the realm's list the first time it is seen). */
    public static synchronized int tagOf(Design d) {
        if (d.base == WHITE && d.layers() == 0) return 0;
        Integer at = DESIGN_IDS.get(d);
        if (at == null) { at = DESIGNS.size(); DESIGNS.add(d); DESIGN_IDS.put(d, at); save(); }
        return at + 1;
    }
    /** The design an item's tag names (a plain white banner for tag 0 or an unknown tag). */
    public static synchronized Design designOf(int tag) { return tag > 0 && tag <= DESIGNS.size() ? DESIGNS.get(tag - 1) : plain(WHITE); }

    // ---- the cloth's picture ---------------------------------------------------------------------------------------
    /** The cloth, 20 x 40 ARGB: the base, then each layer over it, with a little weave shading so it reads as cloth. */
    public static int[] picture(Design d) {
        int[] px = new int[W * H];
        for (int i = 0; i < px.length; i++) px[i] = d.base();
        for (int l = 0; l < d.layers(); l++) {
            Pattern p = pattern(d.patterns()[l]); if (p == null) continue;
            int c = d.colours()[l];
            for (int i = 0; i < px.length; i++) if (p.mask()[i]) px[i] = c;
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            double k = ((x + y) & 1) == 0 ? 1.0 : 0.95;           // the weave
            if (y == 0) k *= 0.82;                               // the hem under the bar
            if (x == 0 || x == W - 1) k *= 0.9;                  // the edges turn a little
            int c = px[y * W + x];
            px[y * W + x] = 0xFF000000 | (int) Math.min(255, (c >> 16 & 255) * k) << 16 | (int) Math.min(255, (c >> 8 & 255) * k) << 8 | (int) Math.min(255, (c & 255) * k);
        }
        return px;
    }

    static final Map<Integer, Integer> TEX = new HashMap<>();
    /** The GL texture of a design (by tag), made once. */
    static int texture(int tag) {
        Integer t = TEX.get(tag);
        if (t == null) { t = MarshintineLeatherArt.upload(picture(designOf(tag)), W, H, 0); TEX.put(tag, t); }
        return t;
    }

    /** The banner in a slot: its cloth in the slot's middle on a little pole. */
    public static void slotIcon(BetaMenuSystem menu, int x, int y, int sz, int id, int tag) {
        if ((id & 0xFFFF) != BANNER) return;
        int h = sz, w = sz / 2;
        int x0 = x + (sz - w) / 2;
        glDisable(GL_TEXTURE_2D); glColor3f(0.42f, 0.30f, 0.18f);
        menu.fillRect(x0 - 1, y, w + 2, Math.max(1, sz / 16));
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, texture(tag)); glColor3f(1f, 1f, 1f);
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(x0, y + sz / 16f); glTexCoord2f(1, 0); glVertex2f(x0 + w, y + sz / 16f);
        glTexCoord2f(1, 1); glVertex2f(x0 + w, y + h); glTexCoord2f(0, 1); glVertex2f(x0, y + h);
        glEnd();
        glDisable(GL_TEXTURE_2D);
    }

    // ---- the banner in the world -----------------------------------------------------------------------------------
    /**
     * Draws a banner. Standing: on its pole, turned to deg; on a wall: hung from a bar off the wall's face (side 0..3 as
     * the mount sides). The cloth sways in the wind in four strips, more at the bottom.
     */
    public static void draw(int x, int y, int z, int tag, boolean wall, int facing, float light, double time) {
        final float U = 1f / 16f;
        glPushMatrix();
        glTranslated(x + 0.5, y, z + 0.5);
        glRotatef(-facing, 0, 1, 0);   // +z is the banner's front: towards the player who set it up, or out of the wall
        glDisable(GL_TEXTURE_2D);
        float wr = 0.55f * light, wg = 0.40f * light, wb = 0.24f * light;
        float top;
        if (!wall) {
            glColor3f(wr, wg, wb);
            MarshintineAltarBooks.box(-U, 0f, -U, U, 42 * U, U);                 // the pole
            MarshintineAltarBooks.box(-10 * U, 40 * U, -U, 10 * U, 42 * U, U);   // the crossbar
            top = 40 * U;
            glTranslatef(0, 0, 1.5f * U);
        } else {
            glTranslatef(0, 0, -0.5f + U);   // back to the wall's face, the cloth hanging just off it
            glColor3f(wr, wg, wb);
            MarshintineAltarBooks.box(-10 * U, 14 * U, -U, 10 * U, 16 * U, U);
            top = 14 * U;
            glTranslatef(0, 0, 1.5f * U);
        }
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, texture(tag));
        double wind = 1.0;
        int strips = 4; float clothW = 20 * U, clothH = 40 * U;
        float yTop = top, zPrev = 0f;
        for (int s = 0; s < strips; s++) {
            float v0 = s / (float) strips, v1 = (s + 1) / (float) strips;
            float y0 = top - clothH * v0, y1 = top - clothH * v1;
            double sw = Math.sin(time * 0.9 + x * 0.37 + z * 0.29) * 0.075;   /* v0.1.154: a soft swing of the whole cloth about its bar, as in Minecraft */
            float z1 = (float) ((Math.sin(time * 1.5 + x * 0.37 + z * 0.29 + s * 0.55) * 0.010 * (s + 1) + sw * (s + 1) / strips) * wind);
            float shade = light * (0.92f + 0.08f * (float) Math.cos(time * 1.7 + s));
            glColor3f(shade, shade, shade);
            glBegin(GL_QUADS);   // front (+z) and back
            glTexCoord2f(0, v0); glVertex3f(-clothW / 2, y0, zPrev); glTexCoord2f(1, v0); glVertex3f(clothW / 2, y0, zPrev);
            glTexCoord2f(1, v1); glVertex3f(clothW / 2, y1, z1); glTexCoord2f(0, v1); glVertex3f(-clothW / 2, y1, z1);
            glColor3f(shade * 0.8f, shade * 0.8f, shade * 0.8f);
            glTexCoord2f(1, v0); glVertex3f(clothW / 2, y0, zPrev - 0.01f); glTexCoord2f(0, v0); glVertex3f(-clothW / 2, y0, zPrev - 0.01f);
            glTexCoord2f(0, v1); glVertex3f(-clothW / 2, y1, z1 - 0.01f); glTexCoord2f(1, v1); glVertex3f(clothW / 2, y1, z1 - 0.01f);
            glEnd();
            zPrev = z1;
        }
        glDisable(GL_TEXTURE_2D);
        glPopMatrix();
    }

    /**
     * v0.1.154: a banner flown as a flag from a fence post: its hoist against the post, the cloth streaming out sideways
     * in eight strips that ripple in the wind, the wave running out to the fly, a little more in rain and storms.
     */
    public static void drawFlag(int x, int y, int z, int tag, int facing, float light, double time) {
        final float U = 1f / 16f;
        glPushMatrix();
        glTranslated(x + 0.5, y, z + 0.5);
        glRotatef(-facing, 0, 1, 0);   // +z points away from the post
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.40f * light, 0.42f * light, 0.46f * light);   // two iron brackets on the post
        MarshintineAltarBooks.box(-U, 14 * U, -1f + U, U, 15 * U, -1f + 4 * U);   // the post's middle is a block back
        MarshintineAltarBooks.box(-U, -4 * U, -1f + U, U, -3 * U, -1f + 4 * U);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, texture(tag));
        int strips = 8; float len = 40 * U, hgt = 20 * U, top = 15 * U, z0 = -1f + 3 * U;   // the hoist against the post
        double gust = 1.0 + 0.35 * Math.sin(time * 0.31 + x * 0.11);
        float xPrev = 0f;
        for (int s = 0; s < strips; s++) {
            float v0 = s / (float) strips, v1 = (s + 1) / (float) strips;
            float za = z0 + len * v0, zb = z0 + len * v1;
            float k = (s + 1) / (float) strips;
            float x1 = (float) (Math.sin(time * 2.4 - s * 0.85 + x * 0.3 + z * 0.2) * 0.10 * k * gust);
            float sag = 0.06f * k * k;   // the fly droops a little
            float shade = light * (0.90f + 0.10f * (float) Math.sin(time * 2.4 - s * 0.85));
            glColor3f(shade, shade, shade);
            glBegin(GL_QUADS);   // u runs down the hoist (top to bottom), v out along the cloth
            glTexCoord2f(0, v0); glVertex3f(xPrev + 0.004f, top - (s == 0 ? 0 : 0.06f * (s / (float) strips) * (s / (float) strips)), za);
            glTexCoord2f(0, v1); glVertex3f(x1 + 0.004f, top - sag, zb);
            glTexCoord2f(1, v1); glVertex3f(x1 + 0.004f, top - hgt - sag, zb);
            glTexCoord2f(1, v0); glVertex3f(xPrev + 0.004f, top - hgt - (s == 0 ? 0 : 0.06f * (s / (float) strips) * (s / (float) strips)), za);
            glColor3f(shade * 0.82f, shade * 0.82f, shade * 0.82f);   // the back, mirrored as a real flag is
            glTexCoord2f(1, v0); glVertex3f(xPrev - 0.004f, top - hgt - (s == 0 ? 0 : 0.06f * (s / (float) strips) * (s / (float) strips)), za);
            glTexCoord2f(1, v1); glVertex3f(x1 - 0.004f, top - hgt - sag, zb);
            glTexCoord2f(0, v1); glVertex3f(x1 - 0.004f, top - sag, zb);
            glTexCoord2f(0, v0); glVertex3f(xPrev - 0.004f, top - (s == 0 ? 0 : 0.06f * (s / (float) strips) * (s / (float) strips)), za);
            glEnd();
            xPrev = x1;
        }
        glDisable(GL_TEXTURE_2D);
        glPopMatrix();
    }

    // ---- crafting ---------------------------------------------------------------------------------------------------
    /** Crafting with a banner: a plain banner and one dye makes a banner of that base colour. {id, count, tag} or null. */
    public static int[] dyeCraft(int[] grid, int[] tags) {
        int banner = -1, dye = -1, n = 0;
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] == 0) continue; n++;
            if ((grid[i] & 0xFFFF) == BANNER) banner = i; else if (MarshintineDyes.rgb(grid[i]) >= 0) dye = i; else return null;
        }
        if (n != 2 || banner < 0 || dye < 0) return null;
        Design d = designOf(tags == null ? 0 : tags[banner]);
        if (d.layers() > 0) return null;   // only a plain banner takes a new base colour
        return new int[]{BANNER, 1, tagOf(plain(MarshintineDyes.rgb(grid[dye])))};
    }

    /** Shaped recipes: the banner (6 wool over a stick), the loom (2 string over 2 planks). {id, count} or null. */
    public static int[] recipe(int[] p, int h, int w) {
        if (h == 3 && w == 3 && p[0] == 30 && p[1] == 30 && p[2] == 30 && p[3] == 30 && p[4] == 30 && p[5] == 30 && p[6] == 0 && p[7] == 12 && p[8] == 0) return new int[]{BANNER, 1};
        if (h == 2 && w == 2 && p[0] == 140 && p[1] == 140 && p[2] == 10 && p[3] == 10) return new int[]{LOOM, 1};
        return null;
    }

    /** Which scroll set a chest's table gives (its place's own), or 0 for any. */
    static int scrollFor(String table) {
        if (table == null) return 0;
        if (table.contains("shrine") || table.contains("grave")) return 2;         // knotwork from the old shrines and graves
        if (table.contains("monolith") || table.contains("dwarven")) return 3;     // the Keepers' runes
        if (table.contains("village_cellar")) return 4;                            // tartan setts kept in the cellars
        if (table.contains("sea") || table.contains("sky")) return 5;              // sky and sea
        if (table.contains("keep") || table.contains("watchtower") || table.contains("dungeon")) return 6;   // the old houses
        if (table.contains("village")) return 1;                                   // Highland motifs
        return 0;
    }
    /** Gives each pattern scroll in a freshly filled chest its set. */
    public static void dressLoot(String table, int[] ids, int[] tags, java.util.Random rng) {
        int set = scrollFor(table);
        for (int i = 0; i < ids.length && i < tags.length; i++)
            if ((ids[i] & 0xFFFF) == PATTERN_SCROLL && tags[i] == 0) tags[i] = set != 0 && rng.nextInt(4) != 0 ? set : 1 + rng.nextInt(SCROLLS.length - 1);
    }
    /** The tooltip note for a pattern scroll: its set. */
    public static String note(int id, int tag) {
        if ((id & 0xFFFF) == PATTERN_SCROLL) return " - " + SCROLLS[Math.max(1, Math.min(SCROLLS.length - 1, tag == 0 ? 1 : tag))];
        if ((id & 0xFFFF) == BANNER) { Design d = designOf(tag); return d.layers() == 0 ? (d.base() == WHITE ? "" : " - " + MarshintineLamps.hexLabel(d.base())) : " - " + d.layers() + (d.layers() == 1 ? " LAYER" : " LAYERS"); }
        return "";
    }

    // ---- item pictures ------------------------------------------------------------------------------------------
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == BANNER) {
            for (int x = 3; x <= 12; x++) t[1 * 16 + x] = 0xFF6E4E2E;
            for (int y = 2; y <= 14; y++) for (int x = 5; x <= 10; x++) t[y * 16 + x] = ((x + y) & 1) == 0 ? 0xFFF4F1E8 : 0xFFE2DDD0;
            for (int y = 2; y <= 14; y++) { t[y * 16 + 5] = 0xFFC8C2B4; t[y * 16 + 10] = 0xFFC8C2B4; }
            t[15 * 16 + 6] = 0xFFC8C2B4; t[15 * 16 + 9] = 0xFFC8C2B4;
        } else if (id == LOOM) {
            int wood = 0xFF8A6238, dark = 0xFF5A3E22, thread = 0xFFE8E0CC;
            for (int y = 3; y <= 14; y++) { t[y * 16 + 2] = wood; t[y * 16 + 13] = wood; }
            for (int x = 2; x <= 13; x++) { t[3 * 16 + x] = wood; t[8 * 16 + x] = dark; t[14 * 16 + x] = dark; }
            for (int y = 4; y <= 13; y++) for (int x = 4; x <= 11; x += 2) if (y != 8) t[y * 16 + x] = thread;
            t[6 * 16 + 7] = 0xFFB3262A; t[6 * 16 + 8] = 0xFFB3262A; t[7 * 16 + 7] = 0xFF2F5EA8;
        } else if (id == PATTERN_SCROLL) {
            for (int y = 3; y <= 12; y++) for (int x = 3; x <= 12; x++) t[y * 16 + x] = 0xFFE8DCB8;
            for (int x = 2; x <= 13; x++) { t[2 * 16 + x] = 0xFFB8A070; t[13 * 16 + x] = 0xFFB8A070; }
            for (int y = 5; y <= 10; y++) for (int x = 6; x <= 9; x++) t[y * 16 + x] = ((x + y) % 3 == 0) ? 0xFF2E5E2A : 0xFFB3262A;
        } else if (id >= FIRST_BED && id <= DYEABLE_BED) {
            int c = 0xFF000000 | MarshintineBeds.rgbOf(id, 0);
            for (int y = 7; y <= 11; y++) for (int x = 1; x <= 14; x++) t[y * 16 + x] = x <= 4 ? 0xFFF4F1E8 : c;
            for (int x = 1; x <= 14; x++) t[12 * 16 + x] = 0xFF8A6238;
            t[13 * 16 + 1] = 0xFF6E4E2E; t[13 * 16 + 14] = 0xFF6E4E2E;
            for (int x = 5; x <= 14; x++) t[7 * 16 + x] = shade(c, 1.15);
            if (id == DYEABLE_BED) for (int x = 5; x <= 14; x++) t[9 * 16 + x] = 0xFF000000 | (x % 3 == 0 ? 0xB3262A : x % 3 == 1 ? 0x2FA9BA : 0xF6B73C);
        }
        return t;
    }
    static int shade(int argb, double k) { return 0xFF000000 | (int) Math.min(255, (argb >> 16 & 255) * k) << 16 | (int) Math.min(255, (argb >> 8 & 255) * k) << 8 | (int) Math.min(255, (argb & 255) * k); }
    static { build(); }   // after the motifs and tables above are set
}
