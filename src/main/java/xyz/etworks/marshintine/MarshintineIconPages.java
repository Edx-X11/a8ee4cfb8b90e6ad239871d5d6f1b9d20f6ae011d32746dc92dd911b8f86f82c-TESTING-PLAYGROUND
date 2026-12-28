package xyz.etworks.marshintine;

import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.17: icons for dynamic items (ids from {@link MarshintineItemRegistry#DYNAMIC_FIRST} up, no limit). The
 * items atlas keeps every built-in icon; dynamic items get cells on icon pages: textures of 16 x 16 cells that are
 * added one at a time as more items appear, so the space grows with the ids instead of having a ceiling.
 *
 * <p>A cell holds the icon a mod gives (an image of any size, scaled to the cell) or a generated one: a gem-like rune
 * in the item's colour, so a new item is never an empty square. Pages are painted in memory (the hand-made atlas
 * files are never touched) and uploaded when they are first drawn or after they change.
 */
public final class MarshintineIconPages {
    private MarshintineIconPages() {}

    public static final int CELLS = 16, CELL_PX = 32, PAGE_CELLS = CELLS * CELLS, PAGE_PX = CELLS * CELL_PX;

    static final List<BufferedImage> PAGES = new ArrayList<>();
    static final List<Integer> TEX = new ArrayList<>();
    static final List<Boolean> DIRTY = new ArrayList<>();

    /** Page and cell of a dynamic item: {page, col, row}. */
    public static int[] where(int id) {
        int i = id - MarshintineAtlasMap.pageFirst();   /* v0.1.180 pages start where the atlas's extension rows end */
        if (i < 0) throw new IllegalArgumentException("not an icon-page id: " + id);
        int page = i / PAGE_CELLS, c = i % PAGE_CELLS;
        return new int[]{page, c % CELLS, c / CELLS};
    }

    public static synchronized int pages() { return PAGES.size(); }

    static synchronized BufferedImage page(int p) {
        while (PAGES.size() <= p) { PAGES.add(new BufferedImage(PAGE_PX, PAGE_PX, BufferedImage.TYPE_INT_ARGB)); TEX.add(0); DIRTY.add(true); }
        return PAGES.get(p);
    }

    /** Paints a dynamic item's icon: the given image scaled to the cell, or a generated rune in colour rgb (-1: from the name). */
    public static synchronized void paint(int id, BufferedImage icon, int rgb, String name) {
        int[] w = where(id);
        BufferedImage pg = page(w[0]);
        int x0 = w[1] * CELL_PX, y0 = w[2] * CELL_PX;
        for (int y = 0; y < CELL_PX; y++) for (int x = 0; x < CELL_PX; x++) {
            int argb;
            if (icon != null) argb = icon.getRGB(Math.min(icon.getWidth() - 1, x * icon.getWidth() / CELL_PX), Math.min(icon.getHeight() - 1, y * icon.getHeight() / CELL_PX));
            else argb = rune(x, y, rgb >= 0 ? rgb : colourOf(name));
            pg.setRGB(x0 + x, y0 + y, argb);
        }
        DIRTY.set(w[0], true);
    }

    /** A colour from a name (stable). */
    public static int colourOf(String name) {
        int h = name == null ? 0 : name.hashCode();
        float hue = ((h >>> 8) & 0xFFFF) / 65535f;
        return java.awt.Color.HSBtoRGB(hue, 0.55f, 0.92f) & 0xFFFFFF;
    }

    /** The generated icon: a faceted gem with an outline and a highlight, 32 px, pixel-art style (pure, for tests). */
    static int rune(int x, int y, int rgb) {
        int c = CELL_PX / 2;
        int dx = Math.abs(x - c + (x < c ? 0 : 1)), dy = Math.abs(y - c + (y < c ? 0 : 1));
        int d = dx + dy;
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        if (d > 13) return 0;
        if (d >= 12) return 0xFF000000 | (r / 4 << 16) | (g / 4 << 8) | (b / 4);   // outline
        float shade = 0.75f + (x < c ? 0.15f : -0.1f) + (y < c ? 0.12f : -0.12f);
        if (d < 4 && x < c && y < c) shade = 1.25f;                                 // highlight facet
        int rr = Math.min(255, (int) (r * shade)), gg = Math.min(255, (int) (g * shade)), bb = Math.min(255, (int) (b * shade));
        return 0xFF000000 | (rr << 16) | (gg << 8) | bb;
    }

    /** ARGB of one pixel of a dynamic icon (tests). */
    public static synchronized int pixel(int id, int x, int y) { int[] w = where(id); return page(w[0]).getRGB(w[1] * CELL_PX + x, w[2] * CELL_PX + y); }

    /** Binds the page of a dynamic item (uploading it if it changed) and returns its UVs {u0, v0, u1, v1}. Render thread. */
    public static synchronized float[] bind(int id) {
        int[] w = where(id);
        BufferedImage pg = page(w[0]);
        int tex = TEX.get(w[0]);
        if (tex == 0) { tex = glGenTextures(); TEX.set(w[0], tex); DIRTY.set(w[0], true); }
        glBindTexture(GL_TEXTURE_2D, tex);
        if (DIRTY.get(w[0])) {
            ByteBuffer buf = org.lwjgl.BufferUtils.createByteBuffer(PAGE_PX * PAGE_PX * 4);
            for (int y = 0; y < PAGE_PX; y++) for (int x = 0; x < PAGE_PX; x++) { int p = pg.getRGB(x, y); buf.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24)); }
            buf.flip();
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, PAGE_PX, PAGE_PX, 0, GL_RGBA, GL_UNSIGNED_BYTE, buf);
            DIRTY.set(w[0], false);
        }
        float u0 = w[1] / (float) CELLS, v0 = w[2] / (float) CELLS;
        return new float[]{u0, v0, u0 + 1f / CELLS, v0 + 1f / CELLS};
    }

    /** Draws a dynamic icon as a flat square from (x, y) to (x + size, y + size) in screen space, rebinding the previous texture after. */
    public static void drawFlat(int id, float x, float y, float size, int restoreTex) {
        float[] uv = bind(id);
        glEnable(GL_TEXTURE_2D); glColor4f(BetaMenuSystem.tintR, BetaMenuSystem.tintG, BetaMenuSystem.tintB, BetaMenuSystem.tintA);   // v0.1.93: the shimmer tints it
        glBegin(GL_QUADS);
        glTexCoord2f(uv[0], uv[1]); glVertex2f(x, y); glTexCoord2f(uv[2], uv[1]); glVertex2f(x + size, y);
        glTexCoord2f(uv[2], uv[3]); glVertex2f(x + size, y + size); glTexCoord2f(uv[0], uv[3]); glVertex2f(x, y + size);
        glEnd();
        glBindTexture(GL_TEXTURE_2D, restoreTex);
    }

    /** Draws a dynamic icon as a held/dropped item: a double-sided square centred on the origin, 1 unit wide. */
    public static void drawInWorld(int id, float light, int restoreTex) {
        float[] uv = bind(id);
        glEnable(GL_TEXTURE_2D); glColor4f(light, light, light, 1f);
        glBegin(GL_QUADS);
        glTexCoord2f(uv[0], uv[3]); glVertex3f(-0.5f, -0.5f, 0f); glTexCoord2f(uv[2], uv[3]); glVertex3f(0.5f, -0.5f, 0f);
        glTexCoord2f(uv[2], uv[1]); glVertex3f(0.5f, 0.5f, 0f); glTexCoord2f(uv[0], uv[1]); glVertex3f(-0.5f, 0.5f, 0f);
        glTexCoord2f(uv[0], uv[3]); glVertex3f(-0.5f, -0.5f, 0f); glTexCoord2f(uv[0], uv[1]); glVertex3f(-0.5f, 0.5f, 0f);
        glTexCoord2f(uv[2], uv[1]); glVertex3f(0.5f, 0.5f, 0f); glTexCoord2f(uv[2], uv[3]); glVertex3f(0.5f, -0.5f, 0f);
        glEnd();
        glColor4f(1f, 1f, 1f, 1f);
        glBindTexture(GL_TEXTURE_2D, restoreTex);
    }

    /** Tests only. */
    static synchronized void resetForTests() { PAGES.clear(); TEX.clear(); DIRTY.clear(); }
}
