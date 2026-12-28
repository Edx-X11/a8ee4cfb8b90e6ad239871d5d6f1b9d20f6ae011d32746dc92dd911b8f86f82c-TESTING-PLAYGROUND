package xyz.etworks.marshintine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Extrudes a 16x16 logical pixel-art item icon from the item atlas into a thin 3D mesh so held
 * items and dropped arrows keep crisp pixel edges (each logical pixel becomes one quad, the 4x
 * upscaled atlas texels are sampled in their centre).
 */
public final class ExtrudedItemMesh {
    private static final int LOGICAL = 16;
    private static BufferedImage atlasImg;
    private static final Map<Integer, Integer> CACHE = new HashMap<>();

    public static void init(Path atlasPath) {
        CACHE.clear();
        try {
            atlasImg = ImageIO.read(atlasPath.toFile());
            if (atlasImg != null) {   // same in-memory icon fixes as the GPU texture (new v0.1.4 item icons)
                int w = atlasImg.getWidth(), h = atlasImg.getHeight();
                BufferedImage argb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                int[] px = atlasImg.getRGB(0, 0, w, h, null, 0, w);
                int[][] terr = MarshintineTextureFixups.readSiblingTerrain(atlasPath);
                if (terr != null) MarshintineTextureFixups.fixItems(px, w, h, terr[0], terr[1][0], terr[1][1]);
                else MarshintineTextureFixups.fixItems(px, w, h);
                int[] ext = MarshintineAtlasExt.extendItems(px, w, h);   // v0.1.13: the same 16 x 32 sheet as the GPU texture
                argb = new BufferedImage(w, ext.length / w, BufferedImage.TYPE_INT_ARGB);
                argb.setRGB(0, 0, w, ext.length / w, ext, 0, w);
                atlasImg = argb;
            }
        } catch (Exception ignored) { atlasImg = null; }
    }

    public static void drawExtrudedItem(int texId, int tx, int ty) { drawExtrudedItem(texId, tx, ty, 1f); }

    /**
     * Draws the extruded icon lit by {@code light} (0..1): faces keep their fixed shading (front 1.0, top/bottom
     * edges 0.82, side edges 0.68) multiplied by the light, so dropped items darken in caves like terrain (v0.1.4).
     */
    public static void drawExtrudedItem(int texId, int tx, int ty, float light) {
        if (MarshintineAtlasMap.onIconPage(ty)) {   // v0.1.17: a dynamic item's icon page (flat, double-sided)
            int id = MarshintineAtlasMap.pageFirst() + (ty - MarshintineAtlasMap.DYNAMIC_ROW0) * 16 + tx;   /* v0.1.180 */
            MarshintineIconPages.drawInWorld(id, light, texId);
            return;
        }
        int key = (tx << 8) | ty;
        Integer listId = CACHE.get(key);
        if (listId == null) {
            listId = buildDisplayLists(tx, ty);
            CACHE.put(key, listId);
        }
        glEnable(GL_TEXTURE_2D);
        glBindTexture(GL_TEXTURE_2D, texId);
        float l = Math.max(0f, Math.min(1f, light));
        glColor3f(l, l, l);               glCallList(listId);
        glColor3f(l * 0.82f, l * 0.82f, l * 0.82f); glCallList(listId + 1);
        glColor3f(l * 0.68f, l * 0.68f, l * 0.68f); glCallList(listId + 2);
        glColor3f(1f, 1f, 1f);
    }

    /** Three consecutive display lists: front/back faces, top/bottom edges, left/right edges (no colours inside). */
    private static int buildDisplayLists(int tx, int ty) {
        int id = glGenLists(3);
        for (int group = 0; group < 3; group++) {
            glNewList(id + group, GL_COMPILE);
            glBegin(GL_QUADS);
            float depth = 0.0625f; // 1 logical pixel extruded thickness
            float eps = 0.0004f;
            for (int py = 0; py != LOGICAL; py++) {
                for (int px = 0; px != LOGICAL; px++) {
                    if (!isOpaque(tx, ty, px, py)) continue;
                    float x0 = (float) px / LOGICAL - 0.5f, x1 = (float) (px + 1) / LOGICAL - 0.5f;
                    float y1 = 0.5f - (float) py / LOGICAL, y0 = 0.5f - (float) (py + 1) / LOGICAL;
                    float z0 = -depth * 0.5f, z1 = depth * 0.5f;
                    float u0 = (tx + (float) px / LOGICAL) / 16f + eps;
                    float u1 = (tx + (float) (px + 1) / LOGICAL) / 16f - eps;
                    float v0 = (ty + (float) py / LOGICAL) / MarshintineAtlasMap.ROWS + eps * 0.5f;   // v0.1.13: 16 x 32 sheet
                    float v1 = (ty + (float) (py + 1) / LOGICAL) / MarshintineAtlasMap.ROWS - eps * 0.5f;
                    if (group == 0) {
                        glTexCoord2f(u0, v1); glVertex3f(x0, y0, z1); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z1); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z1); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z1);
                        glTexCoord2f(u1, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u0, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z0); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z0);
                    } else if (group == 1) {   // extruded edges only where the neighbouring logical pixel is transparent
                        if (!isOpaque(tx, ty, px, py - 1)) { glTexCoord2f(u0, v0); glVertex3f(x0, y1, z1); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z1); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z0); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z0); }
                        if (!isOpaque(tx, ty, px, py + 1)) { glTexCoord2f(u0, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z1); glTexCoord2f(u0, v1); glVertex3f(x0, y0, z1); }
                    } else {
                        if (!isOpaque(tx, ty, px - 1, py)) { glTexCoord2f(u0, v1); glVertex3f(x0, y0, z0); glTexCoord2f(u0, v1); glVertex3f(x0, y0, z1); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z1); glTexCoord2f(u0, v0); glVertex3f(x0, y1, z0); }
                        if (!isOpaque(tx, ty, px + 1, py)) { glTexCoord2f(u1, v1); glVertex3f(x1, y0, z1); glTexCoord2f(u1, v1); glVertex3f(x1, y0, z0); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z0); glTexCoord2f(u1, v0); glVertex3f(x1, y1, z1); }
                    }
                }
            }
            glEnd();
            glEndList();
        }
        return id;
    }

    /** Tests the centre texel of the logical pixel (lx, ly) inside the 64px atlas cell (tx, ty). */
    /** v0.1.153: which of an item picture's 16x16 pixels are drawn (null when the atlas isn't loaded). */
    public static boolean[] opaque16(int tx, int ty) {
        if (atlasImg == null || MarshintineAtlasMap.onIconPage(ty)) return null;
        boolean[] o = new boolean[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) o[y * 16 + x] = isOpaque(tx, ty, x, y);
        return o;
    }
    private static boolean isOpaque(int tx, int ty, int lx, int ly) {
        if (atlasImg == null || lx < 0 || ly < 0 || lx >= LOGICAL || ly >= LOGICAL) return false;
        int cellW = atlasImg.getWidth() / 16, cellH = atlasImg.getHeight() / MarshintineAtlasMap.ROWS;
        int ax = tx * cellW + (lx * cellW + cellW / 2) / LOGICAL;
        int ay = ty * cellH + (ly * cellH + cellH / 2) / LOGICAL;
        if (ax < 0 || ay < 0 || ax >= atlasImg.getWidth() || ay >= atlasImg.getHeight()) return false;
        return ((atlasImg.getRGB(ax, ay) >>> 24) & 0xFF) > 20;
    }
}
