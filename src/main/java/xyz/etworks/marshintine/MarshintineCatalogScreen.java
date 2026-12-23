package xyz.etworks.marshintine;

import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Creative block and item catalog (Alpha v0.1.6). In Creative, the Inventory key opens it instead of the backpack.
 *
 * <ul>
 *   <li>Tabs: All, Building, Nature, Marshdust & Machines, Combat & Tools, Food, Everything Else.</li>
 *   <li>Type to search names and keys; the wheel scrolls the grid.</li>
 *   <li>Click an entry to pick up a full stack; click a hotbar slot to put it there (or pick a hotbar item up);
 *       click the grid while holding something to throw it away. Shift-click an entry to fill the selected hotbar
 *       slot directly.</li>
 * </ul>
 */
public final class MarshintineCatalogScreen {
    public static final String[] TABS = {"ALL", "BUILDING", "NATURE", "MARSHDUST", "COMBAT", "FOOD", "OTHER"};
    public static final int COLS = 9, ROWS = 5, CELL = 40;

    public int tab = 0;
    public String query = "";
    public int scrollRows = 0;
    public boolean closeRequested = false;
    private List<Integer> cache = null;
    private String cacheKey = "";

    /** Every item shown in the catalog for a tab and search text (technical states are left out). */
    public static List<Integer> entries(int tab, String query) {
        List<Integer> out = new ArrayList<>();
        String q = query.trim().toUpperCase(Locale.ROOT);
        for (int id = 1; id <= MarshintineItemRegistry.lastId(); id++) {
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(id);
            if (d == null || !d.survivalObtainable) continue;
            if (id == 6) continue;   // loch water: use a bucket
            if (!q.isEmpty() && !d.displayName.toUpperCase(Locale.ROOT).contains(q) && !d.key.toUpperCase(Locale.ROOT).contains(q.replace(' ', '_'))) continue;
            if (tab != 0 && tabOf(d) != tab) continue;
            out.add(id);
        }
        return out;
    }

    static int tabOf(MarshintineItemRegistry.ItemDef d) {
        return switch (d.category) {
            case BLOCKS, BUILDING_MATERIALS, DECORATION -> 1;
            case NATURAL_RESOURCES, FARMING -> 2;
            case REDSTONE, MACHINERY, TRANSPORT -> 3;
            case WEAPONS, ARMOR, TOOLS -> 4;
            case FOOD, FISHING -> 5;
            default -> 6;
        };
    }

    List<Integer> list() {
        String k = tab + "|" + query;
        if (cache == null || !k.equals(cacheKey)) { cache = entries(tab, query); cacheKey = k; scrollRows = Math.min(scrollRows, maxScroll()); }
        return cache;
    }

    int maxScroll() { int n = cache == null ? 0 : cache.size(); return Math.max(0, (n + COLS - 1) / COLS - ROWS); }

    public void open() { closeRequested = false; query = ""; cache = null; scrollRows = 0; swallowChar = true; }

    /** The key press that opened the catalog also sends its character: skip that one. */
    public boolean swallowChar = false;

    public void typeChar(int cp) {
        if (swallowChar) { swallowChar = false; return; }
        if (cp >= 32 && cp < 127 && query.length() < 20) { query += (char) cp; scrollRows = 0; }
    }

    public void key(int key, int action, boolean inventoryKey) {
        if (action != GLFW_PRESS && action != GLFW_REPEAT) return;
        if (key == GLFW_KEY_ESCAPE || (inventoryKey && query.isEmpty())) { closeRequested = true; return; }
        if (key == GLFW_KEY_BACKSPACE && !query.isEmpty()) query = query.substring(0, query.length() - 1);
    }

    public void scroll(double yoff) { list(); scrollRows = Math.max(0, Math.min(maxScroll(), scrollRows - MarshintineControls.listSteps(yoff))); }

    // layout
    int px0(int w) { return w / 2 - (COLS * CELL) / 2 - 16; }
    int py0(int h) { return h / 2 - 190; }

    /** Handles a click. Returns true when it was inside the panel. */
    public boolean click(BetaMenuSystem m, double mx, double my, int w, int h, boolean shift, int selectedSlot) {
        int x0 = px0(w), y0 = py0(h), pw = COLS * CELL + 32;
        for (int t = 0; t < TABS.length; t++) {
            int tx = x0 + t * (pw / TABS.length), tw = pw / TABS.length - 4;
            if (mx >= tx && mx < tx + tw && my >= y0 - 30 && my < y0 - 4) { tab = t; scrollRows = 0; return true; }
        }
        List<Integer> l = list();
        int gx = x0 + 16, gy = y0 + 50;
        if (mx >= gx && mx < gx + COLS * CELL && my >= gy && my < gy + ROWS * CELL) {
            if (m.cursorId != 0) { m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; return true; }   // drop it in the bin
            int c = (int) ((mx - gx) / CELL), r = (int) ((my - gy) / CELL), i = (scrollRows + r) * COLS + c;
            if (i >= 0 && i < l.size()) {
                int id = l.get(i), stack = Math.max(1, MarshintineItemRegistry.get(id).maxStack);
                if (shift) { m.invIds[selectedSlot] = id; m.invCounts[selectedSlot] = stack; m.invTags[selectedSlot] = 0; }
                else { m.cursorId = id; m.cursorCount = stack; m.cursorTag = 0; }
                SoundEngine.playPop();
            }
            return true;
        }
        int hy = gy + ROWS * CELL + 22;
        for (int s = 0; s < 9; s++) {
            int sx = gx + s * CELL;
            if (mx >= sx && mx < sx + CELL - 4 && my >= hy && my < hy + CELL - 4) {
                int oid = m.invIds[s], oc = m.invCounts[s], ot = m.invTags[s];
                m.invIds[s] = m.cursorId; m.invCounts[s] = m.cursorCount; m.invTags[s] = m.cursorTag;
                m.cursorId = oid; m.cursorCount = oc; m.cursorTag = ot;
                return true;
            }
        }
        return mx >= x0 && mx < x0 + pw && my >= y0 - 30 && my < hy + CELL + 10;
    }

    public void render(BetaMenuSystem m, int w, int h, double mouseX, double mouseY) {
        int x0 = px0(w), y0 = py0(h), pw = COLS * CELL + 32, ph = ROWS * CELL + 140;
        glDisable(GL_TEXTURE_2D);
        // tabs
        for (int t = 0; t < TABS.length; t++) {
            int tx = x0 + t * (pw / TABS.length), tw = pw / TABS.length - 4;
            glColor3f(t == tab ? 0.30f : 0.15f, t == tab ? 0.16f : 0.11f, t == tab ? 0.30f : 0.20f);
            BetaMenuSystem.fillRect(tx, y0 - 30, tw, 26);
            BetaMenuSystem.strokeRect(tx, y0 - 30, tw, 26, 0.96f, 0.45f, 0.71f);
            m.drawCentered(tx + tw / 2, y0 - 23, TABS[t], 1.15f, t == tab ? 0.99f : 0.72f, t == tab ? 0.97f : 0.65f, t == tab ? 0.98f : 0.77f);
        }
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.13f, 0.10f, 0.17f); BetaMenuSystem.fillRect(x0, y0, pw, ph);
        BetaMenuSystem.strokeRect(x0, y0, pw, ph, 0.96f, 0.45f, 0.71f);
        List<Integer> l = list();
        m.drawText(x0 + 16, y0 + 10, "CREATIVE CATALOG (" + l.size() + ")", 1.6f, 0.99f, 0.97f, 0.98f);
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.08f, 0.06f, 0.10f); BetaMenuSystem.fillRect(x0 + pw - 196, y0 + 8, 180, 24);
        BetaMenuSystem.strokeRect(x0 + pw - 196, y0 + 8, 180, 24, 0.96f, 0.45f, 0.71f);
        m.drawText(x0 + pw - 190, y0 + 14, query.isEmpty() ? "TYPE TO SEARCH" : query + "_", 1.2f, query.isEmpty() ? 0.55f : 0.99f, query.isEmpty() ? 0.48f : 0.97f, query.isEmpty() ? 0.60f : 0.98f);
        int gx = x0 + 16, gy = y0 + 50, hovered = 0;
        for (int r = 0; r < ROWS; r++) for (int c = 0; c < COLS; c++) {
            int i = (scrollRows + r) * COLS + c, sx = gx + c * CELL, sy = gy + r * CELL;
            boolean hov = mouseX >= sx && mouseX < sx + CELL - 4 && mouseY >= sy && mouseY < sy + CELL - 4;
            glDisable(GL_TEXTURE_2D);
            glColor3f(hov ? 0.27f : 0.18f, hov ? 0.18f : 0.13f, hov ? 0.32f : 0.23f);
            BetaMenuSystem.fillRect(sx, sy, CELL - 4, CELL - 4);
            if (i < l.size()) { m.drawIsometricBlock(sx + 4, sy + 4, CELL - 12, l.get(i)); if (hov) hovered = l.get(i); }
        }
        if (maxScroll() > 0) {   // scroll bar
            glDisable(GL_TEXTURE_2D); glColor3f(0.30f, 0.20f, 0.36f);
            int bh = ROWS * CELL, th = Math.max(16, bh * ROWS / (ROWS + maxScroll())), ty = gy + (bh - th) * scrollRows / Math.max(1, maxScroll());
            BetaMenuSystem.fillRect(gx + COLS * CELL + 2, ty, 6, th);
        }
        int hy = gy + ROWS * CELL + 22;
        m.drawText(gx, hy - 16, "HOTBAR", 1.2f, 0.72f, 0.65f, 0.77f);
        for (int s = 0; s < 9; s++) m.drawInvSlot(gx + s * CELL, hy, CELL - 4, m.invIds[s], m.invCounts[s], m.invTags[s]);
        if (hovered != 0) {
            String tip = MarshintineItemRegistry.get(hovered).displayName;
            int tw = tip.length() * 8 + 14, tx = (int) mouseX + 14, ty = (int) mouseY - 10;
            glDisable(GL_TEXTURE_2D); glColor3f(0.08f, 0.06f, 0.11f); BetaMenuSystem.fillRect(tx, ty, tw, 22);
            m.drawText(tx + 7, ty + 5, tip, 1.3f, 0.99f, 0.97f, 0.98f);
        }
        if (m.cursorId != 0) { m.drawIsometricBlock((int) mouseX - 14, (int) mouseY - 14, 28, m.cursorId); }
    }
}
