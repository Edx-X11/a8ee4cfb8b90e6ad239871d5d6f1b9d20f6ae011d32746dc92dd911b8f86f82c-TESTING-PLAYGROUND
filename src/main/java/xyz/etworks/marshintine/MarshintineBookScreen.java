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

    static final int PAGE_W = 250, PAGE_H = 330, LINE_CHARS = 26, LINES = 15;

    public void open(MarshintineBooks.Book b, int invSlot) {
        book = b; slot = invSlot; spread = 0; focus = 0; signing = false; titleDraft = ""; closeRequested = false; note = "";
    }

    public boolean editable() { return book != null && !book.signed; }

    /** Splits a page into display lines (word wrap at {@link #LINE_CHARS}, newlines kept). */
    public static List<String> wrap(String text) {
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
            case GLFW_KEY_PAGE_DOWN, GLFW_KEY_RIGHT -> turn(2);
            case GLFW_KEY_PAGE_UP, GLFW_KEY_LEFT -> turn(-2);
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
        if (hit(mx, my, lx, ty, PAGE_W, PAGE_H)) { focus = spread; return 0; }
        if (hit(mx, my, lx + PAGE_W + 12, ty, PAGE_W, PAGE_H)) { if (editable()) MarshintineBooks.ensurePage(book, spread + 1); focus = Math.min(spread + 1, book.pages.size() - 1); return 0; }
        if (hit(mx, my, lx, by, 80, 26)) { turn(-2); return 0; }
        if (hit(mx, my, lx + PAGE_W * 2 + 12 - 80, by, 80, 26)) { turn(2); return 0; }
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
        // cover and pages
        glColor3f(0.36f, 0.20f, 0.12f); BetaMenuSystem.fillRect(lx - 10, ty - 10, PAGE_W * 2 + 32, PAGE_H + 20);
        for (int p = 0; p < 2; p++) {
            int x = lx + p * (PAGE_W + 12);
            glColor3f(0.93f, 0.87f, 0.72f); BetaMenuSystem.fillRect(x, ty, PAGE_W, PAGE_H);
            glColor3f(0.86f, 0.79f, 0.62f); BetaMenuSystem.fillRect(p == 0 ? x + PAGE_W - 10 : x, ty, 10, PAGE_H);
            int page = spread + p;
            if (editable() && page == focus) BetaMenuSystem.strokeRect(x + 2, ty + 2, PAGE_W - 4, PAGE_H - 4, 0.80f, 0.42f, 0.56f);
            if (page < book.pages.size()) drawPage(ui, x, ty, page);
            ui.drawText(x + PAGE_W / 2 - 14, ty + PAGE_H - 16, String.valueOf(page + 1), 1.1f, 0.45f, 0.36f, 0.28f);
        }
        String head = book.signed ? (book.title.isEmpty() ? "JOURNAL" : book.title) + "  BY " + book.author : "BOOK & QUILL";
        ui.drawCentered(w / 2, ty - 30, head, 1.6f, 0.98f, 0.86f, 0.70f);
        int by = ty + PAGE_H + 12, bx = lx + 90;
        ui.drawButton(lx, by, 80, 26, "< PREV", spread > 0);
        ui.drawButton(lx + PAGE_W * 2 + 12 - 80, by, 80, 26, "NEXT >", editable() || spread + 2 < book.pages.size());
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
            ui.drawText(mx, y + 32 * cell + 6, st.label, 1.0f, 0.42f, 0.30f, 0.22f);
            y += 32 * cell + 22;
        }
        List<String> lines = wrap(book.pages.get(page));
        int maxLines = (ty + PAGE_H - 26 - y) / 18;
        for (int i = 0; i < lines.size() && i < maxLines; i++) {
            String l = lines.get(i);
            if (editable() && page == focus && i == lines.size() - 1 && (System.currentTimeMillis() / 400) % 2 == 0) l += "_";
            ui.drawText(x + 12, y + i * 18, l, 1.3f, 0.22f, 0.16f, 0.12f);
        }
    }
}
