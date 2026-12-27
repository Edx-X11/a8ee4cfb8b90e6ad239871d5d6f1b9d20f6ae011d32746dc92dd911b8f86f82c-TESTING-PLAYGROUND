package xyz.etworks.marshintine;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * The open book (v0.1.5): a two-page parchment spread. A Book &amp; Quill can be typed into (the page you clicked has
 * the pen; Backspace deletes, Enter starts a new line), turned with Prev / Next, given a map with Embed Map (needs a
 * Parchment Map in the inventory) and finally signed: Sign asks for a title, then the stack becomes a Signed Journal.
 * Signed journals are read only.
 */
public final class MarshintineBookScreen {
    public MarshintineBooks.Book book;
    /** Inventory slot holding the book, or -1. */
    public int slot = -1;
    /** Left page of the spread (even). */
    public int spread = 0;
    /** Page with the pen (left or right of the spread). */
    public int focus = 0;
    public boolean signing;
    public String titleDraft = "";
    /** Set by the screen when it asks the game to close it. */
    public boolean closeRequested;
    /** Last thing that happened ("MAP EMBEDDED", "PAGE FULL" ...), shown briefly. */
    public String note = ""; public float noteTimer = 0f;

    static final int PAGE_W = 250, PAGE_H = 330, LINE_CHARS = 26, LINES = 15, SCROLL_W = PAGE_W + 70;
    /** v0.1.143: opened at a Writer's Table (dye buttons shown); which palette is open (0 none, 1 paper, 2 ink); dyes carried. */
    public boolean atTable; public int palette = 0; public boolean[] dyes = new boolean[8];

    public void open(MarshintineBooks.Book b, int invSlot) {
        book = b; slot = invSlot; spread = 0; focus = 0; signing = false; titleDraft = ""; closeRequested = false; note = "";
        atTable = false; palette = 0;
    }
    /** v0.1.143: a scroll is one tall page at a time. */
    public boolean scroll() { return book != null && book.kind == 1; }
    int step() { return scroll() ? 1 : 2; }
    static int scrollLeft(int w) { return w / 2 - SCROLL_W / 2; }

    public boolean editable() { return book != null && !book.signed; }

    /** Splits a page into display lines (word wrap at {@link #LINE_CHARS}, newlines kept). */
    public static List<String> wrap(String text) {
        if (text.indexOf('&') >= 0) return MarshintineInk.wrap(text, LINE_CHARS);   /* v0.1.162 colour codes take no room */
        List<String> out = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            String rest = para;
            while (rest.length() > LINE_CHARS) {
                int cut = rest.lastIndexOf(' ', LINE_CHARS);
                if (cut <= 0) cut = LINE_CHARS;
                out.add(rest.substring(0, cut));
                rest = rest.substring(cut).stripLeading();
            }
            out.add(rest);
        }
        return out;
    }

    /** Lines that fit on a page: a printed map leaves room for four. */
    public int lineLimit(int page) { return book != null && book.stamps.containsKey(page) ? 4 : LINES; }

    void flash(String n) { note = n; noteTimer = 2.5f; }

    // ---- input ----

    public void typeChar(int cp) {
        if (book == null) return;
        if (signing) { if (cp >= 32 && cp < 127 && titleDraft.length() < MarshintineBooks.MAX_TITLE) titleDraft += (char) cp; return; }
        if (!editable() || cp < 32 || cp >= 127) return;
        MarshintineBooks.ensurePage(book, focus);
        if (wrap(book.pages.get(focus) + (char) cp).size() > lineLimit(focus) || !MarshintineBooks.type(book, focus, String.valueOf((char) cp))) flash("PAGE FULL");
    }

    /** Keys while the book is open; returns true when handled. ESC / E close and save. */
    public boolean key(int key, int action) {
        if (book == null || (action != GLFW_PRESS && action != GLFW_REPEAT)) return book != null;
        if (signing) {
            if (key == GLFW_KEY_BACKSPACE && !titleDraft.isEmpty()) titleDraft = titleDraft.substring(0, titleDraft.length() - 1);
            else if (key == GLFW_KEY_ESCAPE) signing = false;
            return true;
        }
        switch (key) {
            case GLFW_KEY_ESCAPE -> closeRequested = true;
            case GLFW_KEY_BACKSPACE -> { if (editable()) MarshintineBooks.backspace(book, focus); }
            case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> {
                if (!editable()) break;
                MarshintineBooks.ensurePage(book, focus);
                if (wrap(book.pages.get(focus) + "\n").size() > lineLimit(focus) || !MarshintineBooks.type(book, focus, "\n")) flash("PAGE FULL");
            }
            case GLFW_KEY_PAGE_DOWN, GLFW_KEY_RIGHT -> turn(step());
            case GLFW_KEY_PAGE_UP, GLFW_KEY_LEFT -> turn(-step());
            default -> { }
        }
        return true;
    }

    void turn(int d) {
        int next = spread + d;
        if (next < 0) return;
        if (!editable() && next >= book.pages.size()) return;
        if (editable() && !MarshintineBooks.ensurePage(book, next)) return;
        spread = next; focus = spread;
    }

    /** Layout: x of the left page. */
    static int left(int w) { return w / 2 - PAGE_W - 6; }
    /** v0.1.154: whether a banner is carried (set by the game before opening at a Writer's Table). */
    public boolean hasBanner;
    /** v0.1.154: a bound banner tiled down a page's outer margin, a hair in from the edge, with a thin rule beside it. */
    static void drawBannerMargin(int x, int y, int tag) {
        int w = 18, h = PAGE_H - 20;
        glEnable(GL_TEXTURE_2D); glBindTexture(GL_TEXTURE_2D, MarshintineBanners.texture(tag)); glColor3f(1f, 1f, 1f);
        float reps = h / 36f;
        glBegin(GL_QUADS);
        glTexCoord2f(0, 0); glVertex2f(x + 2, y + 10); glTexCoord2f(1, 0); glVertex2f(x + 2 + w, y + 10);
        glTexCoord2f(1, reps); glVertex2f(x + 2 + w, y + 10 + h); glTexCoord2f(0, reps); glVertex2f(x + 2, y + 10 + h);
        glEnd();
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.42f, 0.30f, 0.18f); BetaMenuSystem.fillRect(x + 1, y + 9, w + 2, 1); BetaMenuSystem.fillRect(x + 1, y + 10 + h, w + 2, 1);
    }
    static int top(int h) { return h / 2 - PAGE_H / 2 - 20; }

    /** Clicks; hasMap = a Parchment Map is in the inventory. Returns an action for the game: 0 none, 1 embed map, 2 sign done. */
    public int click(double mx, double my, int w, int h, boolean hasMap, String author) {
        if (book == null) return 0;
        int lx = left(w), ty = top(h), by = ty + PAGE_H + 12;
        if (signing) {
            int cx = w / 2;
            if (hit(mx, my, cx - 130, h / 2 + 30, 120, 28)) { MarshintineBooks.sign(book, titleDraft, author); signing = false; closeRequested = true; return 2; }
            if (hit(mx, my, cx + 10, h / 2 + 30, 120, 28)) { signing = false; }
            return 0;
        }
        if (atTable) {   // v0.1.143 the Writer's Table: dye the paper or the ink
            int px = lx + 90, py = by + 34;
            if (palette != 0) {
                int sx = w / 2 - 4 * 38, sy = py + 34;
                for (int d = 0; d < 8; d++) if (hit(mx, my, sx + d * 38, sy, 32, 32)) { int code = (palette == 1 ? 100 : 200) + d; palette = 0; return code; }
            }
            if (hit(mx, my, px, py, 110, 26)) { palette = palette == 1 ? 0 : 1; return 0; }
            if (hit(mx, my, px + 118, py, 110, 26)) { palette = palette == 2 ? 0 : 2; return 0; }
            if (!scroll() && hit(mx, my, px + 236, py, 130, 26)) { if (book.banner > 0) { flash("BANNER TAKEN OUT"); return 4; } if (!hasBanner) { flash("CARRY A BANNER TO BIND IT IN"); return 0; } flash("BANNER BOUND IN"); return 3; }   /* v0.1.154 */
        }
        if (scroll()) {
            if (hit(mx, my, scrollLeft(w), ty, SCROLL_W, PAGE_H)) { focus = spread; return 0; }
        } else {
            if (hit(mx, my, lx, ty, PAGE_W, PAGE_H)) { focus = spread; return 0; }
            if (hit(mx, my, lx + PAGE_W + 12, ty, PAGE_W, PAGE_H)) { if (editable()) MarshintineBooks.ensurePage(book, spread + 1); focus = Math.min(spread + 1, book.pages.size() - 1); return 0; }
        }
        if (hit(mx, my, lx, by, 80, 26)) { turn(-step()); return 0; }
        if (hit(mx, my, lx + PAGE_W * 2 + 12 - 80, by, 80, 26)) { turn(step()); return 0; }
        int bx = lx + 90;
        if (editable()) {
            if (hit(mx, my, bx, by, 110, 26)) { if (!hasMap) flash("NEEDS A PARCHMENT MAP"); else { flash("MAP EMBEDDED"); return 1; } return 0; }
            if (hit(mx, my, bx + 118, by, 110, 26)) { signing = true; titleDraft = ""; return 0; }
            if (hit(mx, my, bx + 236, by, 80, 26)) { closeRequested = true; return 0; }
        } else if (hit(mx, my, bx + 118, by, 110, 26)) { closeRequested = true; }
        return 0;
    }

    static boolean hit(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    // ---- drawing ----

    public void render(BetaMenuSystem ui, int w, int h, float dt) {
        if (book == null) return;
        if (noteTimer > 0) noteTimer -= dt;
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(0.05f, 0.04f, 0.06f, 0.6f); BetaMenuSystem.fillRect(0, 0, w, h);
        int lx = left(w), ty = top(h);
        float[] pp = MarshintineWriting.paper(book);
        if (scroll()) {   // v0.1.143 a scroll: one tall page between two wooden rollers
            int x = scrollLeft(w);
            glColor3f(pp[0], pp[1], pp[2]); BetaMenuSystem.fillRect(x, ty, SCROLL_W, PAGE_H);
            glColor3f(pp[0] * 0.9f, pp[1] * 0.9f, pp[2] * 0.88f); BetaMenuSystem.fillRect(x, ty, 8, PAGE_H); BetaMenuSystem.fillRect(x + SCROLL_W - 8, ty, 8, PAGE_H);
            for (int r = 0; r < 2; r++) {
                int ry = r == 0 ? ty - 14 : ty + PAGE_H - 4;
                glColor3f(0.42f, 0.27f, 0.15f); BetaMenuSystem.fillRect(x - 22, ry, SCROLL_W + 44, 18);
                glColor3f(0.56f, 0.38f, 0.22f); BetaMenuSystem.fillRect(x - 22, ry + 3, SCROLL_W + 44, 5);
                glColor3f(0.30f, 0.18f, 0.10f); BetaMenuSystem.fillRect(x - 30, ry - 2, 10, 22); BetaMenuSystem.fillRect(x + SCROLL_W + 20, ry - 2, 10, 22);
            }
            if (editable()) BetaMenuSystem.strokeRect(x + 2, ty + 2, SCROLL_W - 4, PAGE_H - 4, 0.80f, 0.42f, 0.56f);
            if (spread < book.pages.size()) drawPage(ui, x + 35, ty, spread);
            float[] ik = MarshintineWriting.ink(book);
            ui.drawText(x + SCROLL_W / 2 - 14, ty + PAGE_H - 24, String.valueOf(spread + 1), 1.1f, ik[0], ik[1], ik[2]);
        } else {
            // cover and pages
            glColor3f(0.36f, 0.20f, 0.12f); BetaMenuSystem.fillRect(lx - 10, ty - 10, PAGE_W * 2 + 32, PAGE_H + 20);
            for (int p = 0; p < 2; p++) {
                int x = lx + p * (PAGE_W + 12);
                glColor3f(pp[0], pp[1], pp[2]); BetaMenuSystem.fillRect(x, ty, PAGE_W, PAGE_H);
                glColor3f(pp[0] * 0.92f, pp[1] * 0.91f, pp[2] * 0.86f); BetaMenuSystem.fillRect(p == 0 ? x + PAGE_W - 10 : x, ty, 10, PAGE_H);
                int page = spread + p;
                if (editable() && page == focus) BetaMenuSystem.strokeRect(x + 2, ty + 2, PAGE_W - 4, PAGE_H - 4, 0.80f, 0.42f, 0.56f);
                if (book.banner > 0) drawBannerMargin(p == 0 ? x : x + PAGE_W - 22, ty, book.banner - 1);   /* v0.1.154 a bound banner down the outer margin */
                if (page < book.pages.size()) drawPage(ui, x, ty, page);
                float[] ik = MarshintineWriting.ink(book);
                ui.drawText(x + PAGE_W / 2 - 14, ty + PAGE_H - 16, String.valueOf(page + 1), 1.1f, ik[0] * 0.8f + 0.1f, ik[1] * 0.8f + 0.1f, ik[2] * 0.8f + 0.1f);
            }
        }
        String head = book.signed ? (book.title.isEmpty() ? (scroll() ? "SCROLL" : "JOURNAL") : book.title) + "  BY " + book.author : scroll() ? "SCROLL" : "BOOK & QUILL";
        if (scroll() && book.signed && head.length() > 38) head = book.title.isEmpty() ? "SCROLL" : book.title;   /* v0.1.144: a long author would run the heading off the screen over the narrow scroll */
        ui.drawCentered(w / 2, ty - 30, head, 1.6f, 0.98f, 0.86f, 0.70f);
        int by = ty + PAGE_H + 12, bx = lx + 90;
        ui.drawButton(lx, by, 80, 26, "< PREV", spread > 0);
        ui.drawButton(lx + PAGE_W * 2 + 12 - 80, by, 80, 26, "NEXT >", editable() || spread + step() < book.pages.size());
        if (atTable) {   // v0.1.143 the Writer's Table
            int px = lx + 90, py = by + 34;
            ui.drawButton(px, py, 110, 26, "DYE PAPER", true);
            ui.drawButton(px + 118, py, 110, 26, "DYE INK", true);
            if (!scroll()) ui.drawButton(px + 236, py, 130, 26, book.banner > 0 ? "UNBIND BANNER" : "BIND BANNER", book.banner > 0 || hasBanner);   /* v0.1.154 */
            if (palette != 0) {
                int sx = w / 2 - 4 * 38, sy = py + 34;
                glDisable(GL_TEXTURE_2D);
                for (int d = 0; d < 8; d++) {
                    float[] c = palette == 1 ? MarshintineWriting.PAPER[d] : MarshintineWriting.INK[d];
                    float k = dyes[d] ? 1f : 0.35f;
                    glColor3f(c[0] * k, c[1] * k, c[2] * k); BetaMenuSystem.fillRect(sx + d * 38, sy, 32, 32);
                    BetaMenuSystem.strokeRect(sx + d * 38, sy, 32, 32, dyes[d] ? 0.96f : 0.4f, dyes[d] ? 0.85f : 0.4f, dyes[d] ? 0.6f : 0.4f);
                }
                ui.drawCentered(w / 2, sy + 40, palette == 1 ? "CHOOSE A DYE FOR THE PAPER" : "CHOOSE A DYE FOR THE INK", 1.1f, 0.92f, 0.86f, 0.74f);
            }
        }
        if (editable()) {
            ui.drawButton(bx, by, 110, 26, "EMBED MAP", true);
            ui.drawButton(bx + 118, by, 110, 26, "SIGN", true);
            ui.drawButton(bx + 236, by, 80, 26, "DONE", true);
        } else ui.drawButton(bx + 118, by, 110, 26, "CLOSE", true);
        if (noteTimer > 0) ui.drawCentered(w / 2, by + 36, note, 1.3f, 0.98f, 0.62f, 0.78f);
        if (signing) {
            int cx = w / 2;
            glDisable(GL_TEXTURE_2D);
            glColor3f(0.12f, 0.08f, 0.14f); BetaMenuSystem.fillRect(cx - 160, h / 2 - 60, 320, 130);
            BetaMenuSystem.strokeRect(cx - 160, h / 2 - 60, 320, 130, 0.96f, 0.45f, 0.71f);
            ui.drawCentered(cx, h / 2 - 48, "SIGN AND CLOSE", 1.6f, 0.98f, 0.70f, 0.84f);
            glColor3f(0.93f, 0.87f, 0.72f); BetaMenuSystem.fillRect(cx - 130, h / 2 - 16, 260, 30);
            ui.drawText(cx - 122, h / 2 - 7, titleDraft + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : ""), 1.4f, 0.22f, 0.16f, 0.12f);
            ui.drawButton(cx - 130, h / 2 + 30, 120, 28, "SIGN", true);
            ui.drawButton(cx + 10, h / 2 + 30, 120, 28, "CANCEL", true);
        }
    }

    void drawPage(BetaMenuSystem ui, int x, int ty, int page) {
        MarshintineBooks.Stamp st = book.stamps.get(page);
        int y = ty + 14;
        if (st != null) {
            int cell = 6, mx = x + (PAGE_W - 32 * cell) / 2;
            glDisable(GL_TEXTURE_2D);
            glBegin(GL_QUADS);
            for (int cy = 0; cy < 32; cy++) for (int cx = 0; cx < 32; cx++) {
                int code = st.cells[cy * 32 + cx] & 0xFF;
                int c = code == 0 || code >= MarshintineMapData.COLORS.length ? 0xFFD9CBA6 : MarshintineMapData.COLORS[code];
                glColor3f(((c >> 16) & 255) / 255f * 0.92f, ((c >> 8) & 255) / 255f * 0.9f, (c & 255) / 255f * 0.82f);   // parchment-faded
                int px = mx + cx * cell, py = y + cy * cell;
                glVertex2f(px, py); glVertex2f(px + cell, py); glVertex2f(px + cell, py + cell); glVertex2f(px, py + cell);
            }
            glEnd();
            BetaMenuSystem.strokeRect(mx, y, 32 * cell, 32 * cell, 0.42f, 0.30f, 0.22f);
            for (int[] p : st.pins) {
                float px = mx + 16 * cell + p[0] / (float) st.step * cell, py = y + 16 * cell + p[1] / (float) st.step * cell;
                glColor3f(0.78f, 0.12f, 0.16f);
                glBegin(GL_QUADS); glVertex2f(px - 4, py - 4); glVertex2f(px + 4, py - 4); glVertex2f(px + 4, py + 4); glVertex2f(px - 4, py + 4); glEnd();
                glLineWidth(2f); glBegin(GL_LINES); glVertex2f(px - 6, py - 6); glVertex2f(px + 6, py + 6); glVertex2f(px + 6, py - 6); glVertex2f(px - 6, py + 6); glEnd();
            }
            float[] lk = book.ink < 0 ? new float[]{0.42f, 0.30f, 0.22f} : MarshintineWriting.ink(book);   /* v0.1.144: the label in the scroll's ink, so it reads on dark paper */
            ui.drawText(mx, y + 32 * cell + 6, st.label, 1.0f, lk[0], lk[1], lk[2]);
            y += 32 * cell + 22;
        }
        List<String> lines = wrap(book.pages.get(page));
        int maxLines = (ty + PAGE_H - 26 - y) / 18;
        int carry = -1;   /* v0.1.162 &-colour codes in books and scrolls, carried from line to line */
        for (int i = 0; i < lines.size() && i < maxLines; i++) {
            String l = lines.get(i);
            if (editable() && page == focus && i == lines.size() - 1 && (System.currentTimeMillis() / 400) % 2 == 0) l += "_";
            float[] ik = MarshintineWriting.ink(book);   /* v0.1.143 dyed ink */
            carry = MarshintineInk.drawLine(ui, x + 12, y + i * 18, l, 1.3f, ik[0], ik[1], ik[2], carry);
        }
    }
}
