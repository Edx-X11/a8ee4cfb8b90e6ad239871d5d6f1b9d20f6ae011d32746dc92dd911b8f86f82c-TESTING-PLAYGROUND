package xyz.etworks.marshintine;

import static org.lwjgl.opengl.GL11.*;

/**
 * v0.1.154 the Smithing Table's screen: a template, the piece and a material go in, the trimmed piece comes out. The
 * template is used up (copy it first if you want it again, seven Cobalt Ingots round it on Smooth Stone makes two);
 * one material is used. The piece keeps its enchantments, curses, dye and wear.
 */
public final class MarshintineSmithing {
    private MarshintineSmithing() {}
    static final int T_X = 30, I_X = 100, M_X = 170, SLOT_Y = 46, OUT_X = 300, OUT_Y = 42;

    static int[] result(BetaMenuSystem m) {
        if (m.smithIds[0] == 0 && m.smithIds[1] == 0 && m.smithIds[2] == 0) { MarshintineTrims.lastWhy = "A TEMPLATE, A PIECE AND A MATERIAL"; return null; }
        int tTag = (m.smithIds[0] & 0xFFFF) == MarshintineTrims.TEMPLATE ? m.smithTags[0] : 0;
        int t = MarshintineTrims.apply(m.smithIds[1], m.smithTags[1], tTag, m.smithIds[2]);
        return t < 0 ? null : new int[]{m.smithIds[1], t};
    }

    public static void draw(BetaMenuSystem m, int w, int h) {
        int px0 = w / 2 - 190, py0 = h / 2 - 145;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.08f, 0.08f, 0.10f); BetaMenuSystem.fillRect(px0, py0, 380, 326); BetaMenuSystem.strokeRect(px0, py0, 380, 326, 0.74f, 0.70f, 0.56f);
        glColor3f(0.13f, 0.13f, 0.15f); BetaMenuSystem.fillRect(px0 + 8, py0 + 26, 364, 112); BetaMenuSystem.strokeRect(px0 + 8, py0 + 26, 364, 112, 0.42f, 0.40f, 0.34f);
        m.drawText(px0 + 16, py0 + 8, "SMITHING TABLE - ARANTRUMRR TRIMS", 1.5f, 0.92f, 0.86f, 0.62f);
        m.drawInvSlot(px0 + T_X, py0 + SLOT_Y, 36, m.smithIds[0], m.smithCounts[0], m.smithTags[0]);
        m.drawInvSlot(px0 + I_X, py0 + SLOT_Y, 36, m.smithIds[1], m.smithCounts[1], m.smithTags[1]);
        m.drawInvSlot(px0 + M_X, py0 + SLOT_Y, 36, m.smithIds[2], m.smithCounts[2], m.smithTags[2]);
        if (m.smithIds[0] == 0) m.drawText(px0 + T_X + 6, py0 + SLOT_Y + 14, "TMPL", 0.8f, 0.36f, 0.34f, 0.30f);
        if (m.smithIds[1] == 0) m.drawText(px0 + I_X + 6, py0 + SLOT_Y + 14, "ITEM", 0.8f, 0.36f, 0.34f, 0.30f);
        if (m.smithIds[2] == 0) m.drawText(px0 + M_X + 8, py0 + SLOT_Y + 14, "MAT", 0.8f, 0.36f, 0.34f, 0.30f);
        m.drawText(px0 + T_X + 46, py0 + SLOT_Y + 12, "+", 1.6f, 0.80f, 0.78f, 0.66f);
        m.drawText(px0 + I_X + 46, py0 + SLOT_Y + 12, "+", 1.6f, 0.80f, 0.78f, 0.66f);
        glDisable(GL_TEXTURE_2D); glColor3f(0.80f, 0.78f, 0.66f); m.drawArrow(px0 + 226, py0 + SLOT_Y + 18, 56);
        int[] r = result(m);
        m.drawInvSlot(px0 + OUT_X, py0 + OUT_Y, 44, r != null ? r[0] : 0, r != null ? 1 : 0, r != null ? r[1] : 0);
        String line; float cr = 0.62f, cg = 0.98f, cb = 0.42f;
        if (r != null) { int[] tr = MarshintineTrims.trimOf(r[1]); line = MarshintineTrims.nameOf(tr[0]) + " TRIM IN " + MarshintineTrims.materialName(tr[1]); }
        else { line = MarshintineTrims.lastWhy; cr = 0.70f; cg = 0.66f; cb = 0.56f; }
        m.drawText(px0 + 18, py0 + 96, line, 1.1f, cr, cg, cb);
        if ((m.smithIds[0] & 0xFFFF) == MarshintineTrims.TEMPLATE && m.smithTags[0] != 0) {
            String lore = "\"" + MarshintineTrims.loreOf(m.smithTags[0]) + "\"";
            if (lore.length() > 60) lore = lore.substring(0, 58) + "..\"";
            m.drawText(px0 + 18, py0 + 114, lore, 0.95f, 0.70f, 0.80f, 0.98f);
        }
        for (int i = 0; i != 27; i++) m.drawInvSlot(px0 + 14 + (i % 9) * 40, py0 + 148 + (i / 9) * 40, 36, m.invIds[9 + i], m.invCounts[9 + i], m.invTags[9 + i]);
        for (int i = 0; i != 9; i++) m.drawInvSlot(px0 + 14 + i * 40, py0 + 276, 36, m.invIds[i], m.invCounts[i], m.invTags[i]);
        if (m.cursorId != 0) m.drawIsometricBlock((int) m.mouseX - 12, (int) m.mouseY - 12, 24, m.cursorId);
    }

    static boolean hit(double mx, double my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    public static boolean click(BetaMenuSystem m, double mx, double my, int w, int h, boolean right) {
        int px0 = w / 2 - 190, py0 = h / 2 - 145;
        if (hit(mx, my, px0 + T_X, py0 + SLOT_Y, 36, 36)) { slot(m, 0, right); return true; }
        if (hit(mx, my, px0 + I_X, py0 + SLOT_Y, 36, 36)) { slot(m, 1, right); return true; }
        if (hit(mx, my, px0 + M_X, py0 + SLOT_Y, 36, 36)) { slot(m, 2, right); return true; }
        if (hit(mx, my, px0 + OUT_X, py0 + OUT_Y, 44, 44)) { take(m); return true; }
        return m.clickInventoryRows(mx, my, w, h, right);
    }

    static boolean fits(int s, int id) {
        int i = id & 0xFFFF;
        return switch (s) { case 0 -> i == MarshintineTrims.TEMPLATE; case 1 -> MarshintineTrims.isArmour(i) || MarshintineTrims.isTool(i); default -> MarshintineTrims.materialCode(i) != 0; };
    }
    static void slot(BetaMenuSystem m, int s, boolean right) {
        int[] ids = m.smithIds, cnt = m.smithCounts, tg = m.smithTags;
        if (m.cursorId == 0) {
            if (ids[s] == 0) return;
            int take = right ? (cnt[s] + 1) / 2 : cnt[s];
            m.cursorId = ids[s]; m.cursorCount = take; m.cursorTag = tg[s]; cnt[s] -= take;
            if (cnt[s] <= 0) { ids[s] = 0; cnt[s] = 0; tg[s] = 0; }
            SoundEngine.playPop(); return;
        }
        if (!fits(s, m.cursorId)) { SoundEngine.playUiClick(); return; }
        int max = s == 2 ? BetaMenuSystem.cap(m.cursorId) : 1;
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
    /** Takes the trimmed piece: the template and one material are used, the piece moves to the cursor. */
    static void take(BetaMenuSystem m) {
        int[] r = result(m);
        if (r == null || m.cursorId != 0) { SoundEngine.playUiClick(); return; }
        m.cursorId = r[0]; m.cursorCount = 1; m.cursorTag = r[1];
        m.smithIds[1] = 0; m.smithCounts[1] = 0; m.smithTags[1] = 0;
        if (--m.smithCounts[0] <= 0) { m.smithIds[0] = 0; m.smithCounts[0] = 0; m.smithTags[0] = 0; }
        if (--m.smithCounts[2] <= 0) { m.smithIds[2] = 0; m.smithCounts[2] = 0; m.smithTags[2] = 0; }
        int[] tr = MarshintineTrims.trimOf(r[1]);
        MarshintineScripting.fire("item_trimmed", java.util.Map.of("trim", MarshintineTrims.nameOf(tr[0]), "material", MarshintineTrims.materialName(tr[1])));
        SoundEngine.playChime(1.4, 0.6f);   // a bright ring of struck metal
    }
}
