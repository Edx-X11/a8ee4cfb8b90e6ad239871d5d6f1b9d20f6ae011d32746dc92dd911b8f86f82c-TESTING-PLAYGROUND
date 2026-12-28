package xyz.etworks.marshintine;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * v0.1.161 Ink and Colour.
 *
 * <ul>
 *   <li><b>Coloured torches</b>: a Rose Torch crafted with any dye takes the nearest of thirteen torch colours (eight
 *   torches round one dye make eight). They burn and light the land in their colour.</li>
 *   <li><b>Colour codes</b>: {@code &} and a code colour what follows on signs and in chat: {@code &0}..{@code &9} and
 *   {@code &a}..{@code &f} (sixteen colours), {@code &r} back to the plain ink. A code takes no room on a sign line.</li>
 *   <li><b>Every dye on signs</b>: the fifty dyes all colour a sign's letters now, not only the first eight.</li>
 *   <li><b>Glow Ink</b> (Glimmer Dust and Charcoal, for two): letters that shine in the dark, with a dark rim.</li>
 *   <li><b>Beeswax</b> on a sign seals it: nobody can change its words any more. Plain signs' letters now darken
 *   with the light round them, as everything else does.</li>
 * </ul>
 * All original.
 */
public final class MarshintineInk {
    private MarshintineInk() {}

    // ---- coloured torches ----------------------------------------------------------------------------------------
    public static final int FIRST_TORCH = 754, GLOW_INK = 767, FIRST_ITEM = FIRST_TORCH, LAST_ITEM = GLOW_INK;
    public static final String[] TORCH_NAMES = {"SCARLET", "AMBER", "GOLD", "LIME", "GREEN", "TEAL", "CYAN", "BLUE", "VIOLET", "MAGENTA", "PINK", "WHITE", "FROST"};
    public static final int[] TORCH_RGB = {0xFF3A2A, 0xFF8A2A, 0xFFD84A, 0xA8F050, 0x4CE070, 0x40E0C8, 0x50D8FF, 0x5A7CFF, 0x9A6AFF, 0xE85AE8, 0xFF8AC0, 0xF4F4FF, 0xB8E4FF};
    public static int torches() { return TORCH_NAMES.length; }
    /** A torch's colour (1..13) from its state (bits 4..7), 0 for a plain rose torch. */
    public static int torchColour(int meta) { int c = (meta >> 4) & 15; return c >= 1 && c <= torches() ? c : 0; }
    public static int torchMeta(int colour) { return (colour & 15) << 4; }
    public static int torchItem(int colour) { return colour >= 1 && colour <= torches() ? FIRST_TORCH + colour - 1 : MarshintineTorches.TORCH; }
    public static boolean isTorchItem(int id) { int i = id & 0xFFFF; return i == MarshintineTorches.TORCH || (i >= FIRST_TORCH && i < FIRST_TORCH + torches()); }
    public static int colourOfItem(int id) { int i = id & 0xFFFF; return i >= FIRST_TORCH && i < FIRST_TORCH + torches() ? i - FIRST_TORCH + 1 : 0; }

    /** The torch colour nearest a dye's colour (1..13), or 0 when the item is no dye. */
    public static int torchFor(int dyeItem) {
        int rgb = dyeRgb(dyeItem);
        if (rgb < 0) return 0;
        int best = 1; double bd = Double.MAX_VALUE;
        for (int i = 0; i < torches(); i++) { double d = dist(rgb, TORCH_RGB[i]); if (d < bd) { bd = d; best = i + 1; } }
        return best;
    }
    /** A dye's colour (any of the fifty), or -1. */
    public static int dyeRgb(int item) {
        int i = item & 0xFFFF;
        for (MarshintineDyes.Dye d : MarshintineDyes.ALL) if (d.id() == i) return d.rgb();
        return -1;
    }
    static double dist(int a, int b) {
        // compare hue mostly: normalise both to their brightest channel first, so a dark dye still finds its colour
        double ar = (a >> 16 & 255), ag = (a >> 8 & 255), ab = (a & 255), br = (b >> 16 & 255), bg = (b >> 8 & 255), bb = (b & 255);
        double am = Math.max(1, Math.max(ar, Math.max(ag, ab))), bm = Math.max(1, Math.max(br, Math.max(bg, bb)));
        double dr = ar / am - br / bm, dg = ag / am - bg / bm, db = ab / am - bb / bm;
        double light = (ar + ag + ab) / 765.0 - (br + bg + bb) / 765.0;
        return dr * dr + dg * dg + db * db + 0.35 * light * light;
    }

    /** Crafting: torches and a dye (one each side by side, or eight round the dye), or null. */
    public static int[] recipe(int[] p, int h, int w) {
        if (p.length == 2 && (h == 1 || w == 1)) {
            int t = isTorchItem(p[0]) ? 0 : isTorchItem(p[1]) ? 1 : -1;
            if (t < 0) return inkRecipe(p, h, w);
            int c = torchFor(p[1 - t]);
            return c > 0 ? new int[]{torchItem(c), 1} : null;
        }
        if (h == 3 && w == 3 && p.length == 9) {
            int c = torchFor(p[4]);
            if (c == 0) return null;
            for (int i = 0; i < 9; i++) if (i != 4 && !isTorchItem(p[i])) return null;
            return new int[]{torchItem(c), 8};
        }
        return null;
    }
    /** Glow Ink: Glimmer Dust and Charcoal side by side (either way round), for two. */
    public static int[] inkRecipe(int[] p, int h, int w) {
        if (p.length == 2 && (h == 1 || w == 1) && ((p[0] == 508 && p[1] == 27) || (p[0] == 27 && p[1] == 508))) return new int[]{GLOW_INK, 2};
        return null;
    }

    // ---- colour codes ----------------------------------------------------------------------------------------------
    /** The sixteen code colours, &0 .. &f. */
    public static final int[] CODES = {0x1C1A1A, 0x1E3A8A, 0x2E7D32, 0x1E8E8A, 0xB3262A, 0x7A3EC8, 0xD89A1E, 0xA8A6A2,
            0x5A5A5E, 0x4A62D8, 0x8EE04A, 0x5EE8D8, 0xF2546A, 0xF08FB4, 0xFFD21F, 0xF4F1E8};
    /** The colour a code letter stands for, -2 for &r (back to plain), -1 for no code. */
    public static int code(char c) {
        char l = Character.toLowerCase(c);
        if (l >= '0' && l <= '9') return CODES[l - '0'];
        if (l >= 'a' && l <= 'f') return CODES[10 + l - 'a'];
        return l == 'r' ? -2 : -1;
    }
    /** A run of text in one colour (rgb, or -1 for the plain ink). */
    public record Run(String text, int rgb) {}
    public static List<Run> runs(String s) { return runs(s, -1); }
    /** v0.1.162: runs starting in a colour carried over from the line before (books and scrolls wrap mid-colour). */
    public static List<Run> runs(String s, int startRgb) {
        List<Run> out = new ArrayList<>();
        if (s == null) return out;
        StringBuilder cur = new StringBuilder(); int col = startRgb;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '&' && i + 1 < s.length() && code(s.charAt(i + 1)) != -1) {
                if (cur.length() > 0) { out.add(new Run(cur.toString(), col)); cur.setLength(0); }
                int k = code(s.charAt(i + 1));
                col = k == -2 ? -1 : k; i++; continue;
            }
            cur.append(ch);
        }
        if (cur.length() > 0) out.add(new Run(cur.toString(), col));
        return out;
    }
    /** The text without its codes. */
    public static String plain(String s) { StringBuilder b = new StringBuilder(); for (Run r : runs(s)) b.append(r.text()); return b.toString(); }
    /** How many letters show (codes take no room). */
    public static int visible(String s) { return plain(s).length(); }
    /** A line cut to at most n showing letters, its codes kept. */
    public static String clip(String s, int n) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(); int shown = 0;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '&' && i + 1 < s.length() && code(s.charAt(i + 1)) != -1) { b.append(ch).append(s.charAt(i + 1)); i++; continue; }
            if (shown >= n) break;
            b.append(ch); shown++;
        }
        return b.toString();
    }

    /** v0.1.162: draws one wrapped line of a book or scroll starting in a carried colour; returns the colour it ends in. */
    public static int drawLine(BetaMenuSystem ui, int x, int y, String s, float scale, float r, float g, float b, int startRgb) {
        int cx = x, end = startRgb;
        for (Run run : runs(s, startRgb)) {
            float rr = r, gg = g, bb = b;
            if (run.rgb() >= 0) { rr = (run.rgb() >> 16 & 255) / 255f; gg = (run.rgb() >> 8 & 255) / 255f; bb = (run.rgb() & 255) / 255f; }
            ui.drawText(cx, y, run.text(), scale, rr, gg, bb);
            cx += (int) (run.text().length() * 6 * scale);
            end = run.rgb();
        }
        // a code at the very end of a line still sets the colour for the next
        List<Run> rs = runs(s + "\u0001", startRgb);
        if (!rs.isEmpty()) end = rs.get(rs.size() - 1).rgb();
        return end;
    }

    /** v0.1.162: word wrap at a width in showing letters (codes take no room), newlines kept. */
    public static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            String rest = para;
            while (visible(rest) > width) {
                int shown = 0, cut = -1, lastSpace = -1;
                for (int i = 0; i < rest.length(); i++) {
                    char ch = rest.charAt(i);
                    if (ch == '&' && i + 1 < rest.length() && code(rest.charAt(i + 1)) != -1) { i++; continue; }
                    if (shown == width) { cut = i; break; }
                    if (ch == ' ') lastSpace = i;
                    shown++;
                }
                if (cut < 0) break;
                int at = lastSpace > 0 ? lastSpace : cut;
                out.add(rest.substring(0, at));
                rest = rest.substring(at).stripLeading();
            }
            out.add(rest);
        }
        return out;
    }

    /** Draws text with its colour codes; plain runs take {r, g, b}. Every colour is scaled by light. Returns the width. */
    public static int drawCoded(BetaMenuSystem ui, int x, int y, String s, float scale, float r, float g, float b, float light) {
        int cx = x;
        for (Run run : runs(s)) {
            float rr = r, gg = g, bb = b;
            if (run.rgb() >= 0) { rr = (run.rgb() >> 16 & 255) / 255f; gg = (run.rgb() >> 8 & 255) / 255f; bb = (run.rgb() & 255) / 255f; }
            ui.drawText(cx, y, run.text(), scale, rr * light, gg * light, bb * light);
            cx += (int) (run.text().length() * 6 * scale);
        }
        return cx - x;
    }

    // ---- sign colours -----------------------------------------------------------------------------------------------
    /** The raw colour field of a sign record ("facing,colour|..."): a dye number, "#rrggbb", or "" for none. */
    public static String colourField(String encoded) {
        if (encoded == null) return "";
        int bar = encoded.indexOf('|'), comma = encoded.indexOf(',');
        return bar < 0 || comma < 0 || comma > bar ? "" : encoded.substring(comma + 1, bar);
    }
    /** A sign record with a colour field put back (as it was before an edit). */
    public static String withField(String encoded, String field) {
        int bar = encoded.indexOf('|');
        if (bar < 0) return encoded;
        String head = encoded.substring(0, bar);
        int comma = head.indexOf(',');
        if (comma >= 0) head = head.substring(0, comma);
        return head + (field == null || field.isEmpty() ? "" : "," + field) + encoded.substring(bar);
    }
    /** A sign's ink {r, g, b}: one of the table's eight inks, any dye's colour, or the plain dark ink. */
    public static float[] signInk(String encoded) {
        String f = colourField(encoded);
        if (f.startsWith("#")) {
            try { int rgb = Integer.parseInt(f.substring(1), 16); return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f}; }
            catch (NumberFormatException ignored) { }
        }
        int dye = MarshintineWriting.signColour(encoded);
        return dye < 0 ? new float[]{0.16f, 0.10f, 0.05f} : MarshintineWriting.inkOf(dye);
    }

    // ---- glow and wax: kept by sign, beside the world ----------------------------------------------------------------
    public static final int GLOW = 1, WAXED = 2;
    static final Map<String, Integer> FLAGS = new ConcurrentHashMap<>();
    static Path file;
    public static int flags(String signKey) { return FLAGS.getOrDefault(signKey, 0); }
    public static boolean glows(String signKey) { return (flags(signKey) & GLOW) != 0; }
    public static boolean waxed(String signKey) { return (flags(signKey) & WAXED) != 0; }
    public static void setFlag(String signKey, int flag) { FLAGS.merge(signKey, flag, (a, b) -> a | b); save(); }
    public static void forget(String signKey) { if (FLAGS.remove(signKey) != null) save(); }
    public static int count() { return FLAGS.size(); }

    public static void open(Path realmFolder) {
        FLAGS.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("signs_ink.txt");   /* v0.1.174 */
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file)) {
                int sp = l.lastIndexOf(' ');
                if (sp <= 0) continue;
                try { int v = Integer.parseInt(l.substring(sp + 1).trim()); if (v != 0) FLAGS.put(l.substring(0, sp).trim(), v); } catch (NumberFormatException ignored) { }
            }
        } catch (Exception e) { System.err.println("[INK] " + e); }
    }
    static void save() {
        Path f = file;
        if (f == null) return;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> e : FLAGS.entrySet()) lines.add(e.getKey() + " " + e.getValue());
        try { Files.createDirectories(f.getParent()); MarshintineRegionStorage.writeAtomic(f, lines); } catch (Exception e) { System.err.println("[INK] " + e); }
    }

    /** How bright a point is (block and sky light, as creatures are lit); 1 when the game has not said. */
    public interface Light { float at(double x, double y, double z); }
    public static volatile Light light;
    public static float lightAt(double x, double y, double z) { Light l = light; return l == null ? 1f : Math.max(0.12f, Math.min(1f, l.at(x, y, z))); }

    /** Right-click on a sign with glow ink, beeswax or any of the fifty dyes. */
    public static boolean rightClick(MarshintineGameApp app) {
        if (app.targetBlock == null || app.menu.invCounts[app.selectedSlot] <= 0) return false;
        int x = app.targetBlock[0], y = app.targetBlock[1], z = app.targetBlock[2];
        if (!MarshintineSigns.isSign(app.chunkWorld.getBlock(x, y, z))) return false;
        int held = app.menu.invIds[app.selectedSlot];
        String k = MarshintineSigns.key(x, y, z);
        if (held == GLOW_INK || held == MarshintineBees.BEESWAX) {
            boolean ink = held == GLOW_INK;
            if (waxed(k)) { app.chat.addMessage("THIS SIGN IS SEALED WITH WAX"); return true; }
            if (ink && glows(k)) { app.chat.addMessage("ITS LETTERS ALREADY GLOW"); return true; }
            setFlag(k, ink ? GLOW : WAXED);
            app.consumeHeld();
            app.chat.addMessage(ink ? "THE LETTERS SHINE IN THE DARK" : "THE SIGN IS SEALED - ITS WORDS CAN'T BE CHANGED NOW");
            if (ink) SoundEngine.playChime(1.6, 0.35f); else SoundEngine.playBlock((byte) 30, false);
            app.swingTimer = 1f;
            return true;
        }
        int rgb = dyeRgb(held);
        if (rgb >= 0 && MarshintineWriting.dyeIndex(held) < 0) {   // the table's eight inks keep their own path
            if (waxed(k)) { app.chat.addMessage("THIS SIGN IS SEALED WITH WAX"); return true; }
            String t = app.signs.texts.get(k);
            if (t == null) { app.chat.addMessage("Write on the sign first, then dye its letters."); return true; }
            app.signs.texts.put(k, withField(t, String.format("#%06X", rgb)));
            app.consumeHeld(); app.swingTimer = 1f;
            SoundEngine.playBlock((byte) 3, false);
            return true;
        }
        return false;
    }

    // ---- pictures -----------------------------------------------------------------------------------------------------
    public static int[] icon16(int id) {
        int[] t = new int[256];
        if (id == GLOW_INK) {   // a little stoppered bottle of shining ink
            int glass = 0xFFB8D4DC, glassLo = 0xFF7A96A0, cork = 0xFF9A6A3E;
            for (int y = 6; y <= 14; y++) for (int x = 4; x <= 11; x++) {
                float dx = (x - 7.5f) / 4f, dy = (y - 10.5f) / 4.2f;
                if (dx * dx + dy * dy > 1f) continue;
                boolean rim = dx * dx + dy * dy > 0.62f;
                t[y * 16 + x] = rim ? (x < 8 ? glass : glassLo) : (y > 9 ? ((x + y) % 3 == 0 ? 0xFFF6FFB0 : 0xFFD8F060) : 0xFF6A8A90);
            }
            for (int y = 3; y <= 5; y++) for (int x = 6; x <= 9; x++) t[y * 16 + x] = y == 3 ? cork : x < 8 ? glass : glassLo;
            t[2 * 16 + 7] = cork; t[2 * 16 + 8] = cork;
            t[8 * 16 + 5] = 0xFFFFFFFF;
            return t;
        }
        int c = id - FIRST_TORCH + 1;
        if (c < 1 || c > torches()) return t;
        int rgb = TORCH_RGB[c - 1];
        int stick = 0xFF7A5232, stickHi = 0xFF9C7046;
        for (int y = 7; y <= 15; y++) { t[y * 16 + 7] = stickHi; t[y * 16 + 8] = stick; }
        int core = 0xFF000000 | mixRgb(rgb, 0xFFFFFF, 0.55f), mid = 0xFF000000 | rgb, edge = 0xFF000000 | mixRgb(rgb, 0x000000, 0.35f);
        int[][] flame = {{7, 1}, {8, 2}, {6, 3}, {7, 3}, {8, 3}, {9, 3}, {6, 4}, {7, 4}, {8, 4}, {9, 4}, {6, 5}, {7, 5}, {8, 5}, {9, 5}, {7, 6}, {8, 6}};
        for (int[] f : flame) { boolean inner = f[0] >= 7 && f[0] <= 8 && f[1] >= 3 && f[1] <= 5; boolean outer = f[0] == 6 || f[0] == 9 || f[1] <= 2; t[f[1] * 16 + f[0]] = inner ? core : outer ? edge : mid; }
        return t;
    }
    static int mixRgb(int a, int b, float k) {
        int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k), g = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k), bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return r << 16 | g << 8 | bl;
    }

    /** The light colours of the torches: lamp colours 3..15 (MarshintineLamps keeps 1 and 2). */
    public static float[] lampRgb(int torchColour) {
        int rgb = TORCH_RGB[torchColour - 1];
        return new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f};
    }

    /** Draws the dark rim of glowing letters (behind them), as a little shadow on four sides. */
    static void rim(BetaMenuSystem ui, int x, int y, String s, float r, float g, float b) {
        String p = plain(s);
        org.lwjgl.opengl.GL11.glDepthMask(false);   // the rim never hides the letters drawn over it at the same depth
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) ui.drawText(x + o[0], y + o[1], p, 1.0f, r * 0.25f, g * 0.25f, b * 0.25f);
        org.lwjgl.opengl.GL11.glDepthMask(true);
    }
}
