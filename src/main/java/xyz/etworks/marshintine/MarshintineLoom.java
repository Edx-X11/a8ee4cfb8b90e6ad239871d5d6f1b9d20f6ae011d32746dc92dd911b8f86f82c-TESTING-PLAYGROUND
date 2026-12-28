package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.153 the Loom's screen. On the left, the loom: a banner slot, a dye slot and a pattern-scroll slot, the banner as
 * it is now and as it will be, its layer count, and the woven banner to take. On the right, two pages: PATTERNS (the
 * free ones, and a scroll's own when one is in its slot), and FLAGS (country, pride, Scottish and Celtic, and the
 * realms' own). A pattern takes one dye and adds one layer, up to sixteen; a flag needs a plain banner and one dye
 * for each of its layers, and weaves it whole. Every design made is the player's own to keep and copy.
 */
public final class MarshintineLoom {
    private MarshintineLoom() {}

    static final int PANEL_W = 380, PANEL_H = 326, SIDE_W = 300, COLS = 10, ROWS = 5, CELL_W = 28, CELL_H = 50;
    static final int BANNER_X = 16, DYE_X = 60, SCROLL_X = 104, SLOT_Y = 34, OUT_X = 322, OUT_Y = 52;
    public static int page = 0, flagCategory = 0, scroll = 0, selected = -1;   // page 0 patterns, 1 flags, 2 drawing, 3 tartan (v0.1.183); selected: pattern, flag or sett index
    /** v0.1.183: what a sett takes at the Loom: two wool of any colour and one dye; it gives four. */
    public static final int TARTAN_WOOL = 2, TARTAN_DYE = 1, TARTAN_MADE = 4;
    static String note = "";

    static int sideX(int px0) { return px0 + PANEL_W + 8; }

    /** The patterns the loom offers now: the free ones, then those of the scroll in its slot. */
    static List<Integer> offered(BetaMenuSystem m) {
        int set = (m.loomIds[2] & 0xFFFF) == MarshintineBanners.PATTERN_SCROLL ? Math.max(1, Math.min(MarshintineBanners.SCROLLS.length - 1, m.loomTags[2])) : 0;
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < MarshintineBanners.PATTERNS.size(); i++) { int s = MarshintineBanners.PATTERNS.get(i).scroll(); if (s == 0 || s == set) out.add(i); }
        return out;
    }
    static int dyeRgb(BetaMenuSystem m) { return m.loomIds[1] != 0 && m.loomCounts[1] > 0 ? MarshintineDyes.rgb(m.loomIds[1]) : -1; }

    /** What the loom would weave now: {tag, dyes used} or null, with a note saying why not. */
    static int[] result(BetaMenuSystem m) {
        note = "";
        if (page == 3) {   /* v0.1.183 weaving tartan: {block, wool used, dye used} */
            if (!MarshintineColour.isWool(m.loomIds[0] & 0xFFFF) || m.loomCounts[0] < TARTAN_WOOL) { note = "PUT TWO WOOL IN THE FIRST SLOT"; return null; }
            if (dyeRgb(m) < 0 || m.loomCounts[1] < TARTAN_DYE) { note = "PUT A DYE IN THE SECOND SLOT"; return null; }
            if (selected < 0 || selected >= MarshintineColour.ALL_SETTS) { note = "CHOOSE A SETT ON THE RIGHT"; return null; }
            return new int[]{MarshintineColour.tartanBlock(selected), TARTAN_WOOL, TARTAN_DYE};
        }
        if ((m.loomIds[0] & 0xFFFF) != MarshintineBanners.BANNER || m.loomCounts[0] <= 0) { note = "PUT A BANNER IN THE FIRST SLOT"; return null; }
        MarshintineBanners.Design d = MarshintineBanners.designOf(m.loomTags[0]);
        int rgb = dyeRgb(m);
        if (page != 1) {
            if (selected < 0) { note = page == 2 ? "DRAW A PATTERN, THEN SAVE IT" : "CHOOSE A PATTERN ON THE RIGHT"; return null; }
            if (rgb < 0) { note = "PUT A DYE IN THE SECOND SLOT"; return null; }
            if (d.layers() >= MarshintineBanners.MAX_LAYERS) { note = "THIS BANNER HAS ALL 16 LAYERS"; return null; }
            return new int[]{MarshintineBanners.tagOf(d.with(selected, rgb)), 1};
        }
        if (selected < 0 || selected >= MarshintineFlags.ALL.size()) { note = "CHOOSE A FLAG ON THE RIGHT"; return null; }
        MarshintineFlags.Flag f = MarshintineFlags.ALL.get(selected);
        MarshintineBanners.Design fd = f.design();
        if (d.layers() > 0) { note = "A FLAG NEEDS A PLAIN BANNER"; return null; }
        int need = Math.max(1, fd.layers());
        if (rgb < 0 || m.loomCounts[1] < need) { note = "NEEDS " + need + (need == 1 ? " DYE" : " DYES") + " (ANY COLOUR)"; return null; }
        return new int[]{MarshintineBanners.tagOf(fd), need};
    }

    // ---- drawing ---------------------------------------------------------------------------------------------------
    public static void draw(BetaMenuSystem m, int w, int h) {
        int px0 = w / 2 - 190, py0 = h / 2 - 145;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.09f, 0.07f, 0.06f); BetaMenuSystem.fillRect(px0, py0, PANEL_W, PANEL_H); BetaMenuSystem.strokeRect(px0, py0, PANEL_W, PANEL_H, 0.86f, 0.70f, 0.42f);
        glColor3f(0.14f, 0.11f, 0.09f); BetaMenuSystem.fillRect(px0 + 8, py0 + 26, 364, 112); BetaMenuSystem.strokeRect(px0 + 8, py0 + 26, 364, 112, 0.52f, 0.40f, 0.26f);
        m.drawText(px0 + 16, py0 + 8, "LOOM", 1.7f, 0.96f, 0.86f, 0.62f);
        m.drawInvSlot(px0 + BANNER_X, py0 + SLOT_Y, 36, m.loomIds[0], m.loomCounts[0], m.loomTags[0]);
        m.drawInvSlot(px0 + DYE_X, py0 + SLOT_Y, 36, m.loomIds[1], m.loomCounts[1], m.loomTags[1]);
        m.drawInvSlot(px0 + SCROLL_X, py0 + SLOT_Y, 36, m.loomIds[2], m.loomCounts[2], m.loomTags[2]);
        if (m.loomIds[0] == 0) hint(m, px0 + BANNER_X, py0 + SLOT_Y, page == 3 ? "W" : "B");
        if (m.loomIds[1] == 0) hint(m, px0 + DYE_X, py0 + SLOT_Y, "D");
        if (m.loomIds[2] == 0) hint(m, px0 + SCROLL_X, py0 + SLOT_Y, "S");
        int[] res = result(m);
        // the banner as it is, and as it will be
        if ((m.loomIds[0] & 0xFFFF) == MarshintineBanners.BANNER) {
            MarshintineBanners.Design d = MarshintineBanners.designOf(m.loomTags[0]);
            cloth(m, px0 + 164, py0 + 32, 2, m.loomTags[0]);
            m.drawText(px0 + 16, py0 + 80, "LAYERS " + d.layers() + "/" + MarshintineBanners.MAX_LAYERS, 1.0f, 0.86f, 0.80f, 0.66f);
            if (d.layers() > 0) button(m, px0 + 16, py0 + 96, 84, "UNDO LAYER", true);
        }
        glDisable(GL_TEXTURE_2D); glColor3f(0.86f, 0.80f, 0.66f); m.drawArrow(px0 + 220, py0 + 70, 40);
        if (page == 3) {   /* v0.1.183 the cloth coming off the loom, a big swatch of the sett */
            if (res != null) swatch(px0 + 264, py0 + 36, 52, selected);
            m.drawInvSlot(px0 + OUT_X, py0 + OUT_Y, 40, res != null ? res[0] : 0, res != null ? TARTAN_MADE : 0, 0);
            m.drawText(px0 + 16, py0 + 122, res != null ? "TWO WOOL AND A DYE MAKE " + TARTAN_MADE : note, 1.0f, res != null ? 0.62f : 0.80f, res != null ? 0.98f : 0.62f, res != null ? 0.42f : 0.50f);
        } else {
        if (res != null) cloth(m, px0 + 268, py0 + 32, 2, res[0]);
        m.drawInvSlot(px0 + OUT_X, py0 + OUT_Y, 40, res != null ? MarshintineBanners.BANNER : 0, res != null ? 1 : 0, res != null ? res[0] : 0);
        m.drawText(px0 + 16, py0 + 122, res != null ? (res[1] > 1 ? "USES " + res[1] + " DYES" : "USES 1 DYE") : note, 1.0f, res != null ? 0.62f : 0.80f, res != null ? 0.98f : 0.62f, res != null ? 0.42f : 0.50f);
        }
        for (int i = 0; i != 27; i++) m.drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, m.invIds[9 + i], m.invCounts[9 + i], m.invTags[9 + i]);
        for (int i = 0; i != 9; i++) m.drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, m.invIds[i], m.invCounts[i], m.invTags[i]);
        drawSide(m, sideX(px0), py0);
        if (m.cursorId != 0) m.drawIsometricBlock((int) m.mouseX - 12, (int) m.mouseY - 12, 24, m.cursorId);
    }
    static void hint(BetaMenuSystem m, int x, int y, String s) { m.drawText(x + 13, y + 11, s, 1.2f, 0.36f, 0.30f, 0.24f); }
    static void button(BetaMenuSystem m, int x, int y, int bw, String label, boolean on) {
        boolean hov = hit(m.mouseX, m.mouseY, x, y, bw, 18);
        glDisable(GL_TEXTURE_2D);
        glColor3f(on ? (hov ? 0.34f : 0.24f) : 0.12f, on ? (hov ? 0.26f : 0.18f) : 0.10f, on ? 0.14f : 0.08f); BetaMenuSystem.fillRect(x, y, bw, 18);
        BetaMenuSystem.strokeRect(x, y, bw, 18, on ? 0.86f : 0.40f, on ? 0.70f : 0.34f, on ? 0.42f : 0.26f);
        m.drawText(x + Math.max(3, (bw - label.length() * 6) / 2), y + 5, label, 0.95f, on ? 0.98f : 0.62f, on ? 0.90f : 0.56f, on ? 0.70f : 0.46f);
    }
    /** A cloth picture by design tag, at a scale, on its bar. */
    static void cloth(BetaMenuSystem m, int x, int y, int s, int tag) {
        glDisable(GL_TEXTURE_2D); glColor3f(0.42f, 0.30f, 0.18f); BetaMenuSystem.fillRect(x - 2, y - 3, MarshintineBanners.W * s + 4, 3);
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, MarshintineBanners.texture(tag)); glColor3f(1f, 1f, 1f);
        quad(x, y, MarshintineBanners.W * s, MarshintineBanners.H * s);
        glDisable(GL_TEXTURE_2D);
    }
    static void quad(int x, int y, int qw, int qh) {
        glBegin(GL_QUADS); glTexCoord2f(0, 0); glVertex2f(x, y); glTexCoord2f(1, 0); glVertex2f(x + qw, y); glTexCoord2f(1, 1); glVertex2f(x + qw, y + qh); glTexCoord2f(0, 1); glVertex2f(x, y + qh); glEnd();
    }

    /** Pattern previews: a texture per (pattern, base, colour), kept for the pages in view. */
    static final Map<Long, Integer> THUMBS = new LinkedHashMap<>(256, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Integer> e) { if (size() > 240) { glDeleteTextures(e.getValue()); return true; } return false; }
    };
    static int thumb(int pattern, int base, int rgb) {
        long k = ((long) pattern << 48) ^ ((long) (base & 0xFFFFFF) << 24) ^ (rgb & 0xFFFFFF);
        Integer t = THUMBS.get(k);
        if (t == null) { t = MarshintineLeatherArt.upload(MarshintineBanners.picture(MarshintineBanners.plain(base).with(pattern, rgb)), MarshintineBanners.W, MarshintineBanners.H, 0); THUMBS.put(k, t); }
        return t;
    }

    static void drawSide(BetaMenuSystem m, int sx, int sy) {
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.09f, 0.07f, 0.06f); BetaMenuSystem.fillRect(sx, sy, SIDE_W, PANEL_H); BetaMenuSystem.strokeRect(sx, sy, SIDE_W, PANEL_H, 0.86f, 0.70f, 0.42f);
        button(m, sx + 8, sy + 6, 68, "PATTERNS", page == 0);
        button(m, sx + 80, sy + 6, 68, "FLAGS", page == 1);
        button(m, sx + 152, sy + 6, 68, "DRAW", page == 2);
        button(m, sx + 224, sy + 6, 68, "TARTAN", page == 3);   /* v0.1.183 */
        int gy = sy + 32;
        if (page == 2) { drawEditor(m, sx, sy); return; }
        if (page == 3) { drawSetts(m, sx, sy); return; }
        if (page == 1) {
            for (int c = 0; c < MarshintineFlags.CATEGORIES.length; c++) {
                String lab = c == 2 ? "CELTIC" : c == 3 ? "REALMS" : MarshintineFlags.CATEGORIES[c];
                button(m, sx + 8 + c * 71, gy, 68, lab, flagCategory == c);
            }
            gy += 24;
        }
        List<Integer> items = items(m);
        int per = COLS * ROWS, pages = Math.max(1, (items.size() + per - 1) / per);
        scroll = Math.max(0, Math.min(pages - 1, scroll));
        int rgb = dyeRgb(m); int col = rgb < 0 ? 0xF4F1E8 : rgb;
        int base = (m.loomIds[0] & 0xFFFF) == MarshintineBanners.BANNER ? MarshintineBanners.designOf(m.loomTags[0]).base() : 0x3A3A44;
        if (rgb >= 0 && Math.abs(lum(col) - lum(base)) < 40) base = lum(col) > 128 ? 0x2A2A34 : 0xD8D2C4;   // keep the shape readable on the preview
        String hover = null;
        for (int i = 0; i < per; i++) {
            int at = scroll * per + i; if (at >= items.size()) break;
            int cx = sx + 8 + (i % COLS) * CELL_W, cy = gy + (i / COLS) * CELL_H;
            int idx = items.get(at);
            boolean sel = idx == selected, hov = hit(m.mouseX, m.mouseY, cx, cy, CELL_W - 2, CELL_H - 4);
            glDisable(GL_TEXTURE_2D);
            glColor3f(sel ? 0.40f : hov ? 0.24f : 0.14f, sel ? 0.30f : hov ? 0.18f : 0.11f, sel ? 0.16f : 0.09f); BetaMenuSystem.fillRect(cx, cy, CELL_W - 2, CELL_H - 4);
            glEnable(GL_TEXTURE_2D);
            if (page == 0) glBindTexture(GL_TEXTURE_2D, thumb(idx, base, col));
            else glBindTexture(GL_TEXTURE_2D, MarshintineBanners.texture(MarshintineBanners.tagOf(MarshintineFlags.ALL.get(idx).design())));
            glColor3f(1f, 1f, 1f); quad(cx + 3, cy + 3, 20, 40);
            if (sel) { glDisable(GL_TEXTURE_2D); BetaMenuSystem.strokeRect(cx, cy, CELL_W - 2, CELL_H - 4, 0.98f, 0.86f, 0.46f); }
            if (hov) hover = page == 0 ? MarshintineBanners.PATTERNS.get(idx).name() : MarshintineFlags.ALL.get(idx).name();
        }
        glDisable(GL_TEXTURE_2D);
        int by = sy + PANEL_H - 24;
        button(m, sx + 8, by, 40, "<", scroll > 0);
        button(m, sx + SIDE_W - 48, by, 40, ">", scroll < pages - 1);
        String info = (page == 0 ? items.size() + " PATTERNS" : items.size() + " FLAGS") + "  " + (scroll + 1) + "/" + pages;
        m.drawText(sx + SIDE_W / 2 - info.length() * 3, by + 5, info, 0.95f, 0.80f, 0.72f, 0.56f);
        if (hover != null) m.drawText(sx + 8, by - 16, hover.length() > 46 ? hover.substring(0, 45) + "." : hover, 0.95f, 0.98f, 0.90f, 0.70f);
        else if (page == 0 && (m.loomIds[2] & 0xFFFF) == MarshintineBanners.PATTERN_SCROLL) m.drawText(sx + 8, by - 16, "SCROLL: " + MarshintineBanners.SCROLLS[Math.max(1, Math.min(MarshintineBanners.SCROLLS.length - 1, m.loomTags[2]))], 0.95f, 0.70f, 0.86f, 0.98f);
    }
    static int lum(int c) { return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10; }
    static List<Integer> items(BetaMenuSystem m) {
        if (page == 0) return offered(m);
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < MarshintineFlags.ALL.size(); i++) if (MarshintineFlags.ALL.get(i).category() == flagCategory) out.add(i);
        return out;
    }
    static boolean hit(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    // ---- v0.1.183 the tartan page: twelve setts, each a swatch of the real cloth --------------------------------------
    static final int SETT_CELL = 64;
    static final String[] SETT_LABEL = {"MARSHINTINE", "HUNTING", "HEATHER", "LOPAN ISLES", "PEAT MOSS", "ROWAN", "MISTY VEIL", "CATHEDRAL", "SEA SHALE", "GORSE", "BLUEBELL", "STORM"};
    static int settX(int sx, int i) { return sx + 14 + (i % 4) * 70; }
    static int settY(int sy, int i) { return sy + 34 + (i / 4) * 82; }
    static final Map<Integer, Integer> SWATCHES = new HashMap<>();
    /** A swatch texture of a sett, woven at full size. */
    static int swatchTexture(int sett) {
        return SWATCHES.computeIfAbsent(sett, k -> MarshintineLeatherArt.upload(MarshintineColour.face(MarshintineColour.tartanTile(k), 64), 64, 64, 0));
    }
    static void swatch(int x, int y, int size, int sett) {
        if (sett < 0) return;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, swatchTexture(sett)); glColor3f(1f, 1f, 1f);
        quad(x, y, size, size);
        glDisable(GL_TEXTURE_2D); BetaMenuSystem.strokeRect(x, y, size, size, 0.52f, 0.40f, 0.26f);
    }
    static void drawSetts(BetaMenuSystem m, int sx, int sy) {
        String hover = null;
        for (int i = 0; i < MarshintineColour.ALL_SETTS; i++) {
            int cx = settX(sx, i), cy = settY(sy, i);
            boolean sel = i == selected, hov = hit(m.mouseX, m.mouseY, cx, cy, SETT_CELL, SETT_CELL);
            glDisable(GL_TEXTURE_2D);
            glColor3f(sel ? 0.40f : hov ? 0.24f : 0.14f, sel ? 0.30f : hov ? 0.18f : 0.11f, sel ? 0.16f : 0.09f); BetaMenuSystem.fillRect(cx - 3, cy - 3, SETT_CELL + 6, SETT_CELL + 6);
            swatch(cx, cy, SETT_CELL, i);
            if (sel) BetaMenuSystem.strokeRect(cx - 3, cy - 3, SETT_CELL + 6, SETT_CELL + 6, 0.98f, 0.86f, 0.46f);
            String shortName = SETT_LABEL[i];
            m.drawText(cx + SETT_CELL / 2 - shortName.length() * 3, cy + SETT_CELL + 6, shortName, 0.9f, sel ? 0.98f : 0.80f, sel ? 0.90f : 0.72f, sel ? 0.62f : 0.56f);
            if (hov) hover = MarshintineColour.SETT_NAME[i] + (i < MarshintineColour.SETTS ? "" : "  (LOOM ONLY)");
        }
        int by = sy + PANEL_H - 24;
        m.drawText(sx + 8, by + 5, hover != null ? hover : "TWO WOOL AND ONE DYE MAKE FOUR", 0.95f, 0.98f, 0.90f, 0.70f);
    }

    // ---- clicks ----------------------------------------------------------------------------------------------------
    public static boolean click(BetaMenuSystem m, double mx, double my, int w, int h, boolean right) {
        int px0 = w / 2 - 190, py0 = h / 2 - 145, sx = sideX(px0);
        if (hit(mx, my, px0 + BANNER_X, py0 + SLOT_Y, 36, 36)) { slot(m, 0, right); return true; }
        if (hit(mx, my, px0 + DYE_X, py0 + SLOT_Y, 36, 36)) { slot(m, 1, right); return true; }
        if (hit(mx, my, px0 + SCROLL_X, py0 + SLOT_Y, 36, 36)) { slot(m, 2, right); return true; }
        if (hit(mx, my, px0 + 16, py0 + 96, 84, 18) && (m.loomIds[0] & 0xFFFF) == MarshintineBanners.BANNER) {   // undo: the last layer comes off (its dye is not given back)
            MarshintineBanners.Design d = MarshintineBanners.designOf(m.loomTags[0]);
            if (d.layers() > 0) { m.loomTags[0] = MarshintineBanners.tagOf(d.withoutLast()); SoundEngine.playUiClick(); }
            return true;
        }
        if (hit(mx, my, px0 + OUT_X, py0 + OUT_Y, 40, 40)) { take(m); return true; }
        if (hit(mx, my, sx + 8, py0 + 6, 68, 18)) { if (page != 0) { page = 0; scroll = 0; selected = -1; } SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, sx + 80, py0 + 6, 68, 18)) { if (page != 1) { page = 1; scroll = 0; selected = -1; } SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, sx + 152, py0 + 6, 68, 18)) { if (page != 2) { page = 2; selected = -1; } SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, sx + 224, py0 + 6, 68, 18)) { if (page != 3) { page = 3; selected = -1; } SoundEngine.playUiClick(); return true; }
        int gy = py0 + 32;
        if (page == 3) {   /* v0.1.183 choose a sett */
            for (int i = 0; i < MarshintineColour.ALL_SETTS; i++) if (hit(mx, my, settX(sx, i), settY(py0, i), SETT_CELL, SETT_CELL)) { selected = i; SoundEngine.playUiClick(); return true; }
            return m.clickInventoryRows(mx, my, w, h, right);
        }
        if (page == 2) { if (clickEditor(m, mx, my, sx, py0, right)) return true; return m.clickInventoryRows(mx, my, w, h, right); }
        if (page == 1) {
            for (int c = 0; c < MarshintineFlags.CATEGORIES.length; c++) if (hit(mx, my, sx + 8 + c * 71, gy, 68, 18)) { flagCategory = c; scroll = 0; selected = -1; SoundEngine.playUiClick(); return true; }
            gy += 24;
        }
        List<Integer> items = items(m);
        int per = COLS * ROWS, pages = Math.max(1, (items.size() + per - 1) / per);
        for (int i = 0; i < per; i++) {
            int at = scroll * per + i; if (at >= items.size()) break;
            if (hit(mx, my, sx + 8 + (i % COLS) * CELL_W, gy + (i / COLS) * CELL_H, CELL_W - 2, CELL_H - 4)) { selected = items.get(at); SoundEngine.playUiClick(); return true; }
        }
        int by = py0 + PANEL_H - 24;
        if (hit(mx, my, sx + 8, by, 40, 18)) { if (scroll > 0) scroll--; return true; }
        if (hit(mx, my, sx + SIDE_W - 48, by, 40, 18)) { if (scroll < pages - 1) scroll++; return true; }
        return m.clickInventoryRows(mx, my, w, h, right);
    }
    public static boolean scrollBy(BetaMenuSystem m, double mx, double my, int w, int h, double yoff) {
        int px0 = w / 2 - 190, py0 = h / 2 - 145;
        if (!hit(mx, my, sideX(px0), py0, SIDE_W, PANEL_H)) return false;
        scroll += yoff > 0 ? -1 : yoff < 0 ? 1 : 0; if (scroll < 0) scroll = 0;
        return true;
    }

    // ---- the drawing page: the player's own patterns ---------------------------------------------------------------
    static final boolean[] DRAFT = new boolean[MarshintineBanners.W * MarshintineBanners.H];
    public static boolean mirror = true;
    static final int GRID_CELL = 6;
    static int gridX(int sx) { return sx + 10; }
    static int gridY(int sy) { return sy + 34; }

    static void drawEditor(BetaMenuSystem m, int sx, int sy) {
        int gx = gridX(sx), gy = gridY(sy), W = MarshintineBanners.W, H = MarshintineBanners.H;
        int rgb = dyeRgb(m); int col = rgb < 0 ? 0xB3262A : rgb;
        int base = (m.loomIds[0] & 0xFFFF) == MarshintineBanners.BANNER ? MarshintineBanners.designOf(m.loomTags[0]).base() : 0xF4F1E8;
        if (Math.abs(lum(col) - lum(base)) < 40) base = lum(col) > 128 ? 0x2A2A34 : 0xD8D2C4;
        glDisable(GL_TEXTURE_2D);
        glBegin(GL_QUADS);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int c = DRAFT[y * W + x] ? col : base;
            float k = ((x + y) & 1) == 0 ? 1f : 0.93f;
            glColor3f((c >> 16 & 255) / 255f * k, (c >> 8 & 255) / 255f * k, (c & 255) / 255f * k);
            int qx = gx + x * GRID_CELL, qy = gy + y * GRID_CELL;
            glVertex2f(qx, qy); glVertex2f(qx + GRID_CELL, qy); glVertex2f(qx + GRID_CELL, qy + GRID_CELL); glVertex2f(qx, qy + GRID_CELL);
        }
        glEnd();
        BetaMenuSystem.strokeRect(gx - 1, gy - 1, W * GRID_CELL + 2, H * GRID_CELL + 2, 0.86f, 0.70f, 0.42f);
        if (mirror) { glColor3f(0.98f, 0.86f, 0.46f); BetaMenuSystem.fillRect(gx + W * GRID_CELL / 2, gy - 4, 1, 3); BetaMenuSystem.fillRect(gx + W * GRID_CELL / 2, gy + H * GRID_CELL + 1, 1, 3); }
        int bx = sx + 146;
        button(m, bx, gy, 146, "MIRROR: " + (mirror ? "ON" : "OFF"), true);
        button(m, bx, gy + 24, 70, "CLEAR", true);
        button(m, bx + 76, gy + 24, 70, "INVERT", true);
        button(m, bx, gy + 48, 70, "SHIFT UP", true);
        button(m, bx + 76, gy + 48, 70, "SHIFT DN", true);
        button(m, bx, gy + 72, 146, "COPY THE CHOSEN", selected >= 0);
        button(m, bx, gy + 104, 146, "SAVE PATTERN", true);
        m.drawText(bx, gy + 132, "LEFT: PAINT", 0.9f, 0.80f, 0.72f, 0.56f);
        m.drawText(bx, gy + 144, "RIGHT: RUB OUT", 0.9f, 0.80f, 0.72f, 0.56f);
        m.drawText(bx, gy + 156, "THE DYE SETS THE INK", 0.9f, 0.80f, 0.72f, 0.56f);
        m.drawText(bx, gy + 176, "MY PATTERNS: " + MarshintineBanners.CUSTOM.size(), 0.95f, 0.70f, 0.86f, 0.98f);
        if (selected >= 0 && MarshintineBanners.pattern(selected) != null && MarshintineBanners.pattern(selected).key().startsWith("custom_"))
            m.drawText(bx, gy + 190, "CHOSEN: " + MarshintineBanners.pattern(selected).name(), 0.95f, 0.98f, 0.90f, 0.70f);
        int nShow = Math.min(5, MarshintineBanners.CUSTOM.size());   // the newest of the player's own, to pick from
        for (int i = 0; i < nShow; i++) {
            int idx = MarshintineBanners.CUSTOM.get(MarshintineBanners.CUSTOM.size() - 1 - i);
            int cx = bx + i * 29, cy = gy + 204;
            glDisable(GL_TEXTURE_2D); glColor3f(idx == selected ? 0.40f : 0.14f, idx == selected ? 0.30f : 0.11f, 0.09f); BetaMenuSystem.fillRect(cx, cy, 26, 46);
            glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, thumb(idx, base, col)); glColor3f(1f, 1f, 1f); quad(cx + 3, cy + 3, 20, 40);
        }
        glDisable(GL_TEXTURE_2D);
    }

    static boolean paintAt(double mx, double my, int sx, int sy, boolean on) {
        int gx = gridX(sx), gy = gridY(sy), W = MarshintineBanners.W, H = MarshintineBanners.H;
        int x = (int) Math.floor((mx - gx) / GRID_CELL), y = (int) Math.floor((my - gy) / GRID_CELL);
        if (x < 0 || y < 0 || x >= W || y >= H) return false;
        DRAFT[y * W + x] = on;
        if (mirror) DRAFT[y * W + (W - 1 - x)] = on;
        return true;
    }

    static boolean clickEditor(BetaMenuSystem m, double mx, double my, int sx, int sy, boolean right) {
        if (paintAt(mx, my, sx, sy, !right)) return true;
        int bx = sx + 146, gy = gridY(sy), W = MarshintineBanners.W, H = MarshintineBanners.H;
        if (hit(mx, my, bx, gy, 146, 18)) { mirror = !mirror; SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, bx, gy + 24, 70, 18)) { java.util.Arrays.fill(DRAFT, false); SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, bx + 76, gy + 24, 70, 18)) { for (int i = 0; i < DRAFT.length; i++) DRAFT[i] = !DRAFT[i]; SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, bx, gy + 48, 70, 18) || hit(mx, my, bx + 76, gy + 48, 70, 18)) {
            boolean up = mx < bx + 73; boolean[] t = DRAFT.clone();
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) DRAFT[y * W + x] = t[Math.floorMod(y + (up ? 1 : -1), H) * W + x];
            SoundEngine.playUiClick(); return true;
        }
        if (hit(mx, my, bx, gy + 72, 146, 18) && selected >= 0 && MarshintineBanners.pattern(selected) != null) { System.arraycopy(MarshintineBanners.pattern(selected).mask(), 0, DRAFT, 0, DRAFT.length); SoundEngine.playUiClick(); return true; }
        if (hit(mx, my, bx, gy + 104, 146, 18)) {
            int at = MarshintineBanners.addCustom(DRAFT);
            if (at >= 0) { selected = at; SoundEngine.playPop(); MarshintineScripting.fire("pattern_drawn", java.util.Map.of("count", String.valueOf(MarshintineBanners.CUSTOM.size()))); }
            else SoundEngine.playUiClick();
            return true;
        }
        for (int i = 0; i < Math.min(5, MarshintineBanners.CUSTOM.size()); i++)
            if (hit(mx, my, bx + i * 29, gy + 204, 26, 46)) { selected = MarshintineBanners.CUSTOM.get(MarshintineBanners.CUSTOM.size() - 1 - i); SoundEngine.playUiClick(); return true; }
        return false;
    }
    /** Dragging on the drawing page paints (left) or rubs out (right). */
    public static void drag(BetaMenuSystem m, double mx, double my, int w, int h, boolean right) {
        if (page != 2) return;
        int px0 = w / 2 - 190, py0 = h / 2 - 145;
        paintAt(mx, my, sideX(px0), py0, !right);
    }

    /** What may go in each loom slot. */
    static boolean fits(int slot, int id) {
        int i = id & 0xFFFF;
        return switch (slot) { case 0 -> i == MarshintineBanners.BANNER || MarshintineColour.isWool(i); case 1 -> MarshintineDyes.rgb(i) >= 0; default -> i == MarshintineBanners.PATTERN_SCROLL; };   /* v0.1.183 wool for tartan */
    }
    static void slot(BetaMenuSystem m, int s, boolean right) {
        int[] ids = m.loomIds, cnt = m.loomCounts, tg = m.loomTags;
        if (m.cursorId == 0) {
            if (ids[s] == 0) return;
            int take = right ? (cnt[s] + 1) / 2 : cnt[s];
            m.cursorId = ids[s]; m.cursorCount = take; m.cursorTag = tg[s]; cnt[s] -= take;
            if (cnt[s] <= 0) { ids[s] = 0; cnt[s] = 0; tg[s] = 0; }
            SoundEngine.playPop(); return;
        }
        if (!fits(s, m.cursorId)) { SoundEngine.playUiClick(); return; }
        int max = (s == 1 || (s == 0 && MarshintineColour.isWool(m.cursorId & 0xFFFF))) ? BetaMenuSystem.cap(m.cursorId) : 1;   // one banner and one scroll at a time; a stack of dye (or of wool, v0.1.183)
        if (ids[s] == 0) {
            int put = right ? 1 : Math.min(max, m.cursorCount);
            ids[s] = m.cursorId; cnt[s] = put; tg[s] = m.cursorTag; m.cursorCount -= put;
            if (m.cursorCount <= 0) { m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; }
        } else if (ids[s] == m.cursorId && tg[s] == m.cursorTag && cnt[s] < max) {
            int put = Math.min(right ? 1 : m.cursorCount, max - cnt[s]); cnt[s] += put; m.cursorCount -= put;
            if (m.cursorCount <= 0) { m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; }
        } else if (m.cursorCount <= max) {
            int i0 = ids[s], c0 = cnt[s], t0 = tg[s];
            ids[s] = m.cursorId; cnt[s] = m.cursorCount; tg[s] = m.cursorTag; m.cursorId = i0; m.cursorCount = c0; m.cursorTag = t0;
        }
        SoundEngine.playPop();
    }
    /** Takes the woven banner: the input banner and the dyes are used; the scroll stays. */
    static void take(BetaMenuSystem m) {
        int[] r = result(m);
        if (r == null) { SoundEngine.playUiClick(); return; }
        if (page == 3) {   /* v0.1.183 four tartan from two wool and a dye */
            if (m.cursorId != 0 && !(m.cursorId == r[0] && m.cursorTag == 0 && m.cursorCount + TARTAN_MADE <= BetaMenuSystem.cap(r[0]))) { SoundEngine.playUiClick(); return; }
            if (m.cursorId == 0) { m.cursorId = r[0]; m.cursorCount = TARTAN_MADE; m.cursorTag = 0; } else m.cursorCount += TARTAN_MADE;
            m.loomCounts[0] -= r[1]; if (m.loomCounts[0] <= 0) { m.loomIds[0] = 0; m.loomCounts[0] = 0; m.loomTags[0] = 0; }
            m.loomCounts[1] -= r[2]; if (m.loomCounts[1] <= 0) { m.loomIds[1] = 0; m.loomCounts[1] = 0; m.loomTags[1] = 0; }
            MarshintineScripting.fire("tartan_woven", java.util.Map.of("sett", MarshintineColour.SETT_KEY[selected]));
            SoundEngine.playPop(); return;
        }
        if (m.cursorId != 0 && !(m.cursorId == MarshintineBanners.BANNER && m.cursorTag == r[0] && m.cursorCount < 16)) { SoundEngine.playUiClick(); return; }
        if (m.cursorId == 0) { m.cursorId = MarshintineBanners.BANNER; m.cursorCount = 1; m.cursorTag = r[0]; } else m.cursorCount++;
        m.loomCounts[0]--; if (m.loomCounts[0] <= 0) { m.loomIds[0] = 0; m.loomCounts[0] = 0; m.loomTags[0] = 0; }
        m.loomCounts[1] -= r[1]; if (m.loomCounts[1] <= 0) { m.loomIds[1] = 0; m.loomCounts[1] = 0; m.loomTags[1] = 0; }
        MarshintineScripting.fire(r[1] > 1 ? "flag_woven" : "banner_woven", java.util.Map.of("layers", String.valueOf(MarshintineBanners.designOf(r[0]).layers())));
        SoundEngine.playPop();
    }
}
