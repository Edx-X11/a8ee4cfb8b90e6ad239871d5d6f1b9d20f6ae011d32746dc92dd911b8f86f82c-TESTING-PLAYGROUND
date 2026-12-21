package xyz.etworks.marshintine;

import java.util.*;
import static org.lwjgl.opengl.GL11.*;

public final class JeiItemBrowser {
    public String searchQuery = "";
    public boolean searchFocused = false;
    public final List<Byte> bookmarks = new ArrayList<>();
    public final SmoothScrollMath scroll = new SmoothScrollMath();
    public byte inspectedItem = 0;

    private static final byte[] ALL_ITEMS = {
        1, 2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20,
        23, 24, 25, 26, 27, 28, 29, 30, 32, 33, 34, 35, 38, 39, 40
    };

    public List<Byte> getFiltered() {
        List<Byte> list = new ArrayList<>();
        String q = searchQuery.trim().toUpperCase();
        for (byte id : ALL_ITEMS) {
            if (q.isEmpty() || BetaMenuSystem.blockFullName(id).contains(q)) list.add(id);
        }
        return list;
    }

    /** The rows that are drawn are the rows that can be clicked. */
    static boolean rowShown(int cy, int py0) { return cy >= py0 + 26 && cy <= py0 + 234; }

    public void toggleBookmark(byte id) {
        if (id == 0) return;
        if (bookmarks.contains(id)) bookmarks.remove((Byte) id);
        else bookmarks.add(id);
    }

    /** v0.1.18: whether the book may hand out items (Creative only). */
    public static boolean cheatsAllowed() { return MarshintineHostiles.playerCreative; }

    public boolean handleClick(double mx, double my, int w, int h, boolean rightClick, BetaMenuSystem ui) {
        int panelW = 196, px0 = w - panelW - 12, py0 = h / 2 - 150;
        // Search box at bottom of JEI panel
        if (mx >= px0 + 8 && mx <= px0 + panelW - 8 && my >= py0 + 272 && my <= py0 + 296) {
            searchFocused = true; return true;
        }
        searchFocused = false;
        if (mx < px0 || mx > px0 + panelW || my < py0 || my > py0 + 304) {
            inspectedItem = 0; return false;
        }
        List<Byte> items = getFiltered();
        int cols = 4, cell = 42;
        for (int i = 0; i < items.size(); i++) {
            int cx = px0 + 12 + (i % cols) * cell;
            int cy = py0 + 34 + (i / cols) * cell - (int) scroll.current;
            if (!rowShown(cy, py0)) continue;
            if (mx >= cx && mx <= cx + 36 && my >= cy && my <= cy + 36) {
                byte clicked = items.get(i);
                if (ui.shiftDown && cheatsAllowed()) { ui.addItem(clicked, 16); SoundEngine.playPop(); }   // v0.1.18: creative only
                else if (ui.shiftDown) inspectedItem = clicked;   // Survival: the book previews the recipe, it never spawns items
                else inspectedItem = (inspectedItem == clicked) ? 0 : clicked;
                return true;
            }
        }
        return true;
    }

    public void render(BetaMenuSystem ui, int w, int h, double mouseX, double mouseY, float dt) {
        int panelW = 196, px0 = w - panelW - 12, py0 = h / 2 - 150;
        List<Byte> items = getFiltered();
        int rows = (items.size() + 3) / 4;
        scroll.maxScroll = Math.max(0f, rows * 42f - 210f);
        scroll.update(dt);

        glDisable(GL_TEXTURE_2D);
        glColor3f(0.12f, 0.09f, 0.16f);
        glBegin(GL_QUADS); glVertex2f(px0, py0); glVertex2f(px0 + panelW, py0); glVertex2f(px0 + panelW, py0 + 304); glVertex2f(px0, py0 + 304); glEnd();
        glColor3f(0.96f, 0.45f, 0.71f); glLineWidth(1.5f);
        glBegin(GL_LINE_LOOP); glVertex2f(px0, py0); glVertex2f(px0 + panelW, py0); glVertex2f(px0 + panelW, py0 + 304); glVertex2f(px0, py0 + 304); glEnd();

        ui.drawText(px0 + 10, py0 + 10, "JEI ITEMS (" + items.size() + ")", 1.5f, 0.96f, 0.45f, 0.71f);
        int cols = 4, cell = 42;
        byte hoveredId = 0;
        for (int i = 0; i < items.size(); i++) {
            int cx = px0 + 12 + (i % cols) * cell;
            int cy = py0 + 34 + (i / cols) * cell - (int) scroll.current;
            if (!rowShown(cy, py0)) continue;
            byte id = items.get(i);
            boolean hov = mouseX >= cx && mouseX <= cx + 36 && mouseY >= cy && mouseY <= cy + 36;
            if (hov) hoveredId = id;
            glDisable(GL_TEXTURE_2D);
            glColor3f(hov ? 0.25f : 0.17f, hov ? 0.18f : 0.13f, hov ? 0.31f : 0.22f);
            glBegin(GL_QUADS); glVertex2f(cx, cy); glVertex2f(cx + 36, cy); glVertex2f(cx + 36, cy + 36); glVertex2f(cx, cy + 36); glEnd();
            ui.drawIsometricBlock(cx + 5, cy + 4, 26, id);
        }

        // Search input box
        int sy = py0 + 272;
        glDisable(GL_TEXTURE_2D); glColor3f(0.08f, 0.06f, 0.10f);
        glBegin(GL_QUADS); glVertex2f(px0 + 8, sy); glVertex2f(px0 + panelW - 8, sy); glVertex2f(px0 + panelW - 8, sy + 24); glVertex2f(px0 + 8, sy + 24); glEnd();
        glColor3f(searchFocused ? 0.96f : 0.45f, searchFocused ? 0.45f : 0.35f, searchFocused ? 0.71f : 0.55f);
        glBegin(GL_LINE_LOOP); glVertex2f(px0 + 8, sy); glVertex2f(px0 + panelW - 8, sy); glVertex2f(px0 + panelW - 8, sy + 24); glVertex2f(px0 + 8, sy + 24); glEnd();
        String label = searchQuery.isEmpty() && !searchFocused ? "SEARCH..." : (searchQuery + (searchFocused ? "_" : ""));
        ui.drawText(px0 + 14, sy + 6, label, 1.35f, 0.99f, 0.97f, 0.98f);

        // Left-side Bookmarks list (toggled with 'A' key while hovering an item)
        if (!bookmarks.isEmpty()) {
            int bx0 = 12, by0 = h / 2 - 120;
            glDisable(GL_TEXTURE_2D); glColor3f(0.12f, 0.09f, 0.16f);
            glBegin(GL_QUADS); glVertex2f(bx0, by0); glVertex2f(bx0 + 48, by0); glVertex2f(bx0 + 48, by0 + 26 + bookmarks.size() * 38); glVertex2f(bx0, by0 + 26 + bookmarks.size() * 38); glEnd();
            ui.drawText(bx0 + 8, by0 + 6, "PIN", 1.3f, 0.96f, 0.45f, 0.71f);
            for (int b = 0; b < bookmarks.size(); b++) ui.drawIsometricBlock(bx0 + 11, by0 + 24 + b * 38, 26, bookmarks.get(b));
        }

        // Recipe popup card when an item is clicked in JEI
        if (inspectedItem != 0) {
            int rx = px0 - 216, ry = py0 + 40;
            glDisable(GL_TEXTURE_2D); glColor3f(0.10f, 0.08f, 0.14f);
            glBegin(GL_QUADS); glVertex2f(rx, ry); glVertex2f(rx + 206, ry); glVertex2f(rx + 206, ry + 78); glVertex2f(rx, ry + 78); glEnd();
            glColor3f(0.96f, 0.45f, 0.71f);
            glBegin(GL_LINE_LOOP); glVertex2f(rx, ry); glVertex2f(rx + 206, ry); glVertex2f(rx + 206, ry + 78); glVertex2f(rx, ry + 78); glEnd();
            ui.drawText(rx + 10, ry + 10, BetaMenuSystem.blockFullName(inspectedItem), 1.4f, 0.96f, 0.45f, 0.71f);
            ui.drawText(rx + 10, ry + 32, getRecipeHint(inspectedItem), 1.25f, 0.99f, 0.97f, 0.98f);
            ui.drawText(rx + 10, ry + 54, cheatsAllowed() ? "SHIFT+CLICK TO TAKE 16X" : "CLICK IT AGAIN TO CLOSE", 1.15f, 0.72f, 0.65f, 0.77f);
        } else if (hoveredId != 0) {
            String tip = BetaMenuSystem.blockFullName(hoveredId) + " [A: PIN]";
            int tw = tip.length() * 8 + 14, tx = (int) mouseX - tw - 8, ty = (int) mouseY - 10;
            glDisable(GL_TEXTURE_2D); glColor3f(0.08f, 0.06f, 0.11f);
            glBegin(GL_QUADS); glVertex2f(tx, ty); glVertex2f(tx + tw, ty); glVertex2f(tx + tw, ty + 22); glVertex2f(tx, ty + 22); glEnd();
            ui.drawText(tx + 7, ty + 5, tip, 1.3f, 0.99f, 0.97f, 0.98f);
        }
    }

    public static String getRecipeHint(byte id) {
        return switch (id) {
            case 10 -> "1X WOOD LOG -> 4 PLANKS";
            case 11 -> "4X PLANKS (2X2) -> TABLE";
            case 12 -> "2X PLANKS (VERT) -> STICKS";
            case 13 -> "ROSE CRYSTAL + STICK";
            case 14 -> "8X PLANKS RING -> CHEST";
            case 8 -> "8X SLATE RING -> ROSE KILN";
            case 25 -> "SMELT SLATE IN ROSE KILN";
            case 26 -> "SMELT DIRT IN ROSE KILN";
            case 29 -> "3 WOOL + 3 PLANKS -> BED";
            case 33 -> "6X PLANKS (2X3) -> DOOR";
            case 34 -> "STICK OVER SLATE -> LEVER";
            case 35 -> "1X ROSE CRYSTAL -> 4 DUST";
            case 38 -> "CRYSTAL + SLATE + SMOOTH";
            case 40 -> "6 PLANKS + 3 STICKS";
            default -> "GATHERED IN HIGHLANDS";
        };
    }
}