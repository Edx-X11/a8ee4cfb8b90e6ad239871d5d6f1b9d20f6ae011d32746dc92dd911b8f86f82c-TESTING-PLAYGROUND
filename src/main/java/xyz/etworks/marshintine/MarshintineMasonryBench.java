package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.160 the Mason's Bench and the Joiner's Bench: lay a block in, pick a shape, take what it makes. The Mason's
 * takes stone, earth and the like, the Joiner's takes wood. Every shape is of exactly the block laid in.
 */
public final class MarshintineMasonryBench {
    private MarshintineMasonryBench() {}
    static final int IN_X = 22, IN_Y = 32, GRID_X = 74, GRID_Y = 32, CELL = 40, PER_ROW = 8, ROW = 46, OUT_X = 18, OUT_Y = 76, W = 420, H = 326;

    /** The material laid on the bench {block, state}, or null when it is not one this bench works. */
    static int[] material(BetaMenuSystem m) {
        if (m.benchIds[0] == 0 || m.benchCounts[0] <= 0) return null;
        return materialOf(m.benchIds[0], m.benchKind);
    }
    /** The block and state an item places, if a bench of this kind (0 mason, 1 joiner) can shape it. */
    public static int[] materialOf(int item, int kind) {
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(item & 0xFFFF);
        if (d == null || !d.block) return null;
        if (d.placeableBlockId > 255) {   /* v0.1.172: a flattened cube (stone, glass, copper) shapes at the Mason's Bench */
            int f = d.placeableBlockId;
            return MarshintineMasonry.carvable(f, 0) && kind == 0 ? new int[]{f, 0} : null;
        }
        int mat = d.placeableBlockId & 0xFF, meta = d.placeMeta;
        if (!MarshintineMasonry.carvable(mat, meta)) return null;
        if (MarshintineMasonry.woody(mat) != (kind == 1)) return null;
        return new int[]{mat, meta};
    }
    /** What the bench gives for the chosen shape {item, count, tag}, or null. */
    static int[] result(BetaMenuSystem m) {
        int[] mat = material(m);
        if (mat == null || m.benchShape < 0 || m.benchShape >= MarshintineMasonry.shapes()) return null;
        return new int[]{MarshintineMasonry.SHAPED, MarshintineMasonry.SHAPE_YIELD[m.benchShape], MarshintineMasonry.shapedTag(mat[0], mat[1], m.benchShape)};
    }

    public static void draw(BetaMenuSystem m, int w, int h) {
        int px0 = w / 2 - W / 2, py0 = h / 2 - 145;
        boolean joiner = m.benchKind == 1;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.08f, 0.08f, 0.10f); BetaMenuSystem.fillRect(px0, py0, W, H);
        BetaMenuSystem.strokeRect(px0, py0, W, H, joiner ? 0.78f : 0.70f, joiner ? 0.62f : 0.72f, joiner ? 0.42f : 0.76f);
        glColor3f(0.13f, 0.13f, 0.15f); BetaMenuSystem.fillRect(px0 + 8, py0 + 26, W - 16, 112); BetaMenuSystem.strokeRect(px0 + 8, py0 + 26, W - 16, 112, 0.42f, 0.40f, 0.34f);
        m.drawText(px0 + 16, py0 + 8, joiner ? "JOINER'S BENCH - LAY IN WOOD, PICK A SHAPE" : "MASON'S BENCH - LAY IN STONE, PICK A SHAPE", 1.3f, 0.92f, 0.86f, 0.62f);
        m.drawInvSlot(px0 + IN_X, py0 + IN_Y, 36, m.benchIds[0], m.benchCounts[0], m.benchTags[0]);
        if (m.benchIds[0] == 0) m.drawText(px0 + IN_X + 4, py0 + IN_Y + 14, joiner ? "WOOD" : "STONE", 0.8f, 0.36f, 0.34f, 0.30f);
        int[] mat = material(m);
        for (int i = 0; i < MarshintineMasonry.shapes(); i++) {
            int bx = px0 + GRID_X + (i % PER_ROW) * CELL, by = py0 + GRID_Y + (i / PER_ROW) * ROW;
            boolean sel = i == m.benchShape, hov = hit(m.mouseX, m.mouseY, bx, by, CELL - 4, CELL - 4);
            glDisable(GL_TEXTURE_2D);
            glColor3f(sel ? 0.26f : hov ? 0.18f : 0.10f, sel ? 0.22f : hov ? 0.15f : 0.09f, sel ? 0.30f : hov ? 0.22f : 0.12f);
            BetaMenuSystem.fillRect(bx, by, CELL - 4, CELL - 4);
            BetaMenuSystem.strokeRect(bx, by, CELL - 4, CELL - 4, sel ? 0.96f : 0.34f, sel ? 0.82f : 0.30f, sel ? 0.52f : 0.36f);
            MarshintineMasonryArt.drawIso(m, bx + 4, by + 3, CELL - 12, MarshintineMasonryArt.preview(mat != null ? mat[0] : (joiner ? 10 : 25), mat != null ? mat[1] : 0, i));
            if (mat == null) { glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glColor4f(0.08f, 0.08f, 0.10f, 0.55f); BetaMenuSystem.fillRect(bx, by, CELL - 4, CELL - 4); glDisable(GL_BLEND); }
            String y = "x" + MarshintineMasonry.SHAPE_YIELD[i];
            m.drawText(bx + CELL - 8 - y.length() * 7, by + CELL - 14, y, 0.8f, 0.86f, 0.82f, 0.70f);
            if (hov) m.hoverTipForBench(MarshintineMasonry.SHAPE_NAMES[i] + " - " + MarshintineMasonry.SHAPE_YIELD[i] + " FROM ONE BLOCK");
        }
        int[] r = result(m);
        m.drawInvSlot(px0 + OUT_X, py0 + OUT_Y, 44, r != null ? r[0] : 0, r != null ? r[1] : 0, r != null ? r[2] : 0);
        String line; float cr = 0.62f, cg = 0.98f, cb = 0.42f;
        if (r != null) line = MarshintineMasonry.SHAPE_YIELD[m.benchShape] + " x " + MarshintineMasonry.shapedName(r[2]);
        else if (m.benchIds[0] != 0 && mat == null) { line = joiner ? "THE JOINER'S BENCH WORKS WOOD - STONE GOES TO A MASON'S BENCH" : "THE MASON'S BENCH WORKS STONE - WOOD GOES TO A JOINER'S BENCH"; cr = 0.98f; cg = 0.62f; cb = 0.42f; }
        else if (mat != null) { line = "PICK A SHAPE"; cr = 0.70f; cg = 0.66f; cb = 0.56f; }
        else { line = joiner ? "LAY IN LOGS OR PLANKS" : "LAY IN A BLOCK OF STONE, BRICK, EARTH OR THE LIKE"; cr = 0.70f; cg = 0.66f; cb = 0.56f; }
        if (line.length() > 58) line = line.substring(0, 57) + ".";
        m.drawText(px0 + 18, py0 + 124, line, 1.0f, cr, cg, cb);
        for (int i = 0; i != 27; i++) m.drawInvSlot(px0 + 34 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, m.invIds[9 + i], m.invCounts[9 + i], m.invTags[9 + i]);
        for (int i = 0; i != 9; i++) m.drawInvSlot(px0 + 34 + i * 40, py0 + 276, 36, m.invIds[i], m.invCounts[i], m.invTags[i]);
        if (m.cursorId != 0) m.drawIsometricBlock((int) m.mouseX - 12, (int) m.mouseY - 12, 24, m.cursorId);
    }

    static boolean hit(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    public static boolean click(BetaMenuSystem m, double mx, double my, int w, int h, boolean right) {
        int px0 = w / 2 - W / 2, py0 = h / 2 - 145;
        if (hit(mx, my, px0 + IN_X, py0 + IN_Y, 36, 36)) { slot(m, right); return true; }
        for (int i = 0; i < MarshintineMasonry.shapes(); i++) {
            int bx = px0 + GRID_X + (i % PER_ROW) * CELL, by = py0 + GRID_Y + (i / PER_ROW) * ROW;
            if (hit(mx, my, bx, by, CELL - 4, CELL - 4)) { m.benchShape = i; SoundEngine.playUiClick(); return true; }
        }
        if (hit(mx, my, px0 + OUT_X, py0 + OUT_Y, 44, 44)) { take(m); return true; }
        return m.clickInventoryRows(mx, my, w, h, right);
    }

    static void slot(BetaMenuSystem m, boolean right) {
        int[] ids = m.benchIds, cnt = m.benchCounts, tg = m.benchTags;
        if (m.cursorId == 0) {
            if (ids[0] == 0) return;
            int take = right ? (cnt[0] + 1) / 2 : cnt[0];
            m.cursorId = ids[0]; m.cursorCount = take; m.cursorTag = tg[0]; cnt[0] -= take;
            if (cnt[0] <= 0) { ids[0] = 0; cnt[0] = 0; tg[0] = 0; }
            SoundEngine.playPop(); return;
        }
        int max = BetaMenuSystem.cap(m.cursorId);
        if (ids[0] == 0) {
            int put = right ? 1 : Math.min(max, m.cursorCount);
            ids[0] = m.cursorId; cnt[0] = put; tg[0] = m.cursorTag; m.cursorCount -= put;
            if (m.cursorCount <= 0) { m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; }
        } else if (ids[0] == m.cursorId && tg[0] == m.cursorTag && cnt[0] < max) {
            int put = Math.min(right ? 1 : m.cursorCount, max - cnt[0]); cnt[0] += put; m.cursorCount -= put;
            if (m.cursorCount <= 0) { m.cursorId = 0; m.cursorCount = 0; m.cursorTag = 0; }
        } else {
            int i0 = ids[0], c0 = cnt[0], t0 = tg[0];
            ids[0] = m.cursorId; cnt[0] = m.cursorCount; tg[0] = m.cursorTag; m.cursorId = i0; m.cursorCount = c0; m.cursorTag = t0;
        }
        SoundEngine.playPop();
    }

    /** Takes what the bench made: one block from the input becomes the shapes, onto the cursor. */
    static void take(BetaMenuSystem m) {
        int[] r = result(m);
        if (r == null) { SoundEngine.playUiClick(); return; }
        if (m.cursorId != 0 && !(m.cursorId == r[0] && m.cursorTag == r[2] && m.cursorCount + r[1] <= BetaMenuSystem.cap(r[0]))) { SoundEngine.playUiClick(); return; }
        if (m.cursorId == 0) { m.cursorId = r[0]; m.cursorCount = r[1]; m.cursorTag = r[2]; } else m.cursorCount += r[1];
        if (--m.benchCounts[0] <= 0) { m.benchIds[0] = 0; m.benchCounts[0] = 0; m.benchTags[0] = 0; }
        SoundEngine.playBlock((byte) (m.benchKind == 1 ? 10 : 3), true);
    }
}
