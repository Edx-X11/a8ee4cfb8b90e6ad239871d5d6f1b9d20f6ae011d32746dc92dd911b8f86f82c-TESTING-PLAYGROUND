package xyz.etworks.marshintine;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v0.1.143 "The Writer's Desk".
 *
 * <ul>
 *   <li><b>Scrolls</b>: a Scroll is written like a Book &amp; Quill (and can carry an embedded map the same way), one tall
 *       page at a time, and signed into a Written Scroll.</li>
 *   <li><b>The Writer's Table</b>: use it while holding a book, journal or scroll to open it at the desk, where two more
 *       buttons dye the paper and the ink. Each colour takes one dye from your pack: heather, berry, sulfur, rose pink, sea
 *       cyan, peat amber, charcoal or bone. The ink colours the writing and the title, and the title shows in that colour in
 *       the item's tooltip.</li>
 *   <li><b>Dyeable signs</b>: use a sign while holding a dye to colour its writing.</li>
 * </ul>
 * Written from scratch.
 */
public final class MarshintineWriting {
    private MarshintineWriting() {}

    public static final int WRITERS_TABLE = 644, SCROLL = 645, WRITTEN_SCROLL = 646;
    public static final int S_TABLE = 135, T_TABLE_TOP = 229, T_TABLE_SIDE = 230;
    static final int HOST = MarshintineStates114.STONE_HOST;

    /** The dyes, their names, the paper tint each gives and the ink it makes. */
    public static final int[] DYES = {216, 217, 218, 282, 283, 347, 27, 215};
    public static final String[] DYE_NAMES = {"HEATHER", "BERRY", "SULFUR", "ROSE PINK", "SEA CYAN", "PEAT AMBER", "CHARCOAL", "BONE"};
    static final float[][] PAPER = {{0.86f, 0.80f, 0.90f}, {0.94f, 0.80f, 0.78f}, {0.96f, 0.92f, 0.66f}, {0.97f, 0.84f, 0.88f},
            {0.78f, 0.90f, 0.92f}, {0.92f, 0.80f, 0.60f}, {0.46f, 0.44f, 0.44f}, {0.98f, 0.97f, 0.93f}};
    static final float[][] INK = {{0.42f, 0.20f, 0.56f}, {0.64f, 0.10f, 0.14f}, {0.66f, 0.54f, 0.06f}, {0.82f, 0.32f, 0.52f},
            {0.08f, 0.44f, 0.52f}, {0.56f, 0.32f, 0.08f}, {0.08f, 0.07f, 0.07f}, {0.96f, 0.95f, 0.90f}};
    public static final float[] PLAIN_PAPER = {0.93f, 0.87f, 0.72f}, PLAIN_INK = {0.22f, 0.16f, 0.12f};

    public static int validDye(int i) { return i >= 0 && i < DYES.length ? i : -1; }
    public static int dyeIndex(int itemId) { for (int i = 0; i < DYES.length; i++) if (DYES[i] == (itemId & 0xFFFF)) return i; return -1; }
    public static float[] paper(MarshintineBooks.Book b) { return b == null || b.paper < 0 ? PLAIN_PAPER : PAPER[b.paper]; }
    public static float[] ink(MarshintineBooks.Book b) { return b == null || b.ink < 0 ? PLAIN_INK : INK[b.ink]; }
    public static float[] inkOf(int dye) { return dye < 0 ? PLAIN_INK : INK[dye]; }

    public static boolean isScroll(int id) { int i = id & 0xFFFF; return i == SCROLL || i == WRITTEN_SCROLL; }
    public static boolean writable(int id) { int i = id & 0xFFFF; return i == MarshintineItemRegistry.BOOK_AND_QUILL || i == MarshintineItemRegistry.SIGNED_JOURNAL || isScroll(i); }

    // ---- signs: "facing[,colour]|lines" (older saves have no colour) ----
    public static int signColour(String encoded) {
        if (encoded == null) return -1;
        int bar = encoded.indexOf('|'), comma = encoded.indexOf(',');
        if (bar < 0 || comma < 0 || comma > bar) return -1;
        try { return validDye(Integer.parseInt(encoded.substring(comma + 1, bar))); } catch (NumberFormatException e) { return -1; }
    }
    public static String withSignColour(String encoded, int dye) {
        int bar = encoded.indexOf('|');
        if (bar < 0) return encoded;
        String head = encoded.substring(0, bar);
        int comma = head.indexOf(',');
        if (comma >= 0) head = head.substring(0, comma);
        return head + (dye >= 0 ? "," + dye : "") + encoded.substring(bar);
    }

    // ---- tiles and icons ----
    static int g(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int sh(int c, int gr, int s) { return MarshintineUndercity.shade(c, gr, s); }
    /** The table's top: an oak desk with an inkwell, a quill and a sheet of paper. */
    public static int[] tableTop16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = sh(0x8A6038, g(x, y, 90), 4);
            if (x == 0 || x == 15 || y == 0 || y == 15) c = sh(0x5A3E24, g(x, y, 91), 3);
            if (x >= 3 && x <= 9 && y >= 4 && y <= 12) c = sh(0xEEE4CC, g(x, y, 92), 2);   // paper
            if (x >= 4 && x <= 8 && (y == 6 || y == 8 || y == 10)) c = 0xFF8A8070;     // writing
            if (x >= 11 && x <= 13 && y >= 3 && y <= 5) c = 0xFF1C1C28;                // inkwell
            if (x == 12 && y >= 6 && y <= 11) c = 0xFFF0F0F0;                          // quill
            if (x == 12 && y == 12) c = 0xFF2A2A2A;
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** Its sides: oak panels with a drawer and a brass pull. */
    public static int[] tableSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = sh(0x7A5434, g(x, y, 93), 4);
            if (y == 0 || y == 1) c = sh(0x8A6038, g(x, y, 94), 3);
            if (y >= 4 && y <= 8 && x >= 3 && x <= 12) c = (x == 3 || x == 12 || y == 4 || y == 8) ? 0xFF4A3220 : sh(0x8A6040, g(x, y, 95), 3);
            if (y == 6 && (x == 7 || x == 8)) c = 0xFFD8A04A;
            if (y >= 12 && (x <= 1 || x >= 14)) c = sh(0x5A3E24, g(x, y, 96), 3);
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** A scroll: a rolled parchment with wooden ends; written, it is tied with a red ribbon. */
    public static int[] scroll16(boolean written) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = 0;
            boolean body = x >= 4 && x <= 11 && y >= 2 && y <= 13;
            if (body) c = sh(0xE8DCB8, g(x, y, 97), 3);
            if (body && (x == 4 || x == 11)) c = sh(0xC8B890, g(x, y, 98), 2);
            if ((y == 1 || y == 14) && x >= 3 && x <= 12) c = sh(0x6A4A2C, g(x, y, 99), 3);
            if (written && body && (y == 7 || y == 8)) c = 0xFFB01E28;
            if (!written && body && x >= 6 && x <= 9 && (y == 5 || y == 9 || y == 11)) c = 0xFFA89A7C;
            t[y * 16 + x] = c;
        }
        return t;
    }
    public static int[] icon16(int id) { return id == WRITERS_TABLE ? tableTop16() : id == SCROLL ? scroll16(false) : id == WRITTEN_SCROLL ? scroll16(true) : null; }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        MarshintinePumpkins.put(sheet, w, cell, T_TABLE_TOP, tableTop16());
        MarshintinePumpkins.put(sheet, w, cell, T_TABLE_SIDE, tableSide16());
    }
    public static int[] cubeTile(int meta, int dir) { return meta == S_TABLE ? MarshintineAtlasExt.tile(dir == 0 ? T_TABLE_TOP : T_TABLE_SIDE) : null; }
    public static int dropFor(int meta) { return meta == S_TABLE ? WRITERS_TABLE : 0; }

    /** Workbench: S / P / S (stick, paper, stick) rolls a scroll; . F . / P B P / P . P (feather, book, planks) a Writer's Table. */
    public static int[] recipe(int[] grid, int h, int w) {
        if (grid == null || grid.length != h * w) return null;
        int S = MarshintineItemRegistry.STICK, P = MarshintineItemRegistry.PAPER, F = MarshintineItemRegistry.FEATHER, B = MarshintineItemRegistry.BOOK, PL = 10;
        if (h == 3 && w == 1 && grid[0] == S && grid[1] == P && grid[2] == S) return new int[]{SCROLL, 1};
        if (h == 3 && w == 3) {
            if (java.util.Arrays.equals(grid, new int[]{0, F, 0, PL, B, PL, PL, 0, PL})) return new int[]{WRITERS_TABLE, 1};
            for (int col = 0; col < 3; col++) {
                boolean ok = true;
                for (int i = 0; i < 9; i++) { int want = i % 3 != col ? 0 : i / 3 == 1 ? P : S; if (grid[i] != want) ok = false; }
                if (ok) return new int[]{SCROLL, 1};
            }
        }
        return null;
    }

    // ---- tooltips: the title in its ink ----
    static final Map<Integer, MarshintineBooks.Book> CACHE = new HashMap<>();
    public static void forget(int bookId) { CACHE.remove(bookId); }
    static MarshintineBooks.Book cached(int tag) {
        if (tag <= 0) return null;
        return CACHE.computeIfAbsent(tag, MarshintineBooks::load);
    }
    /** A tooltip for a book or scroll: a signed one shows its title in its ink, with who wrote it. */
    public static List<MarshintineTooltip.Line> tooltip(int id, int tag, String name) {
        if (MarshintineLoreScrolls.isSealed(tag)) {   /* v0.1.144: a sealed scroll says what it is and where it is from, not what it says */
            List<MarshintineTooltip.Line> out = new java.util.ArrayList<>();
            MarshintineTooltip.add(out, MarshintineLoreScrolls.isChart(tag) ? "SEALED EXPLORER'S CHART" : "SEALED LORE SCROLL", MarshintineTooltip.NAME, 1.5f, 0);
            MarshintineTooltip.add(out, "FROM " + MarshintineLoreScrolls.DIM_NAMES[MarshintineLoreScrolls.dimOf(tag)].toUpperCase(java.util.Locale.ROOT), MarshintineTooltip.LABEL, 1.15f, 0);
            MarshintineTooltip.add(out, MarshintineLoreScrolls.isChart(tag) ? "Break the seal to see where it leads. It is drawn from where you open it." : "Break the seal to read it.", MarshintineTooltip.DESC, 1.05f, 0);
            return out;
        }
        MarshintineBooks.Book b = cached(tag);
        List<MarshintineTooltip.Line> out = new java.util.ArrayList<>();
        if (b != null && b.signed && !b.title.isBlank()) {
            float[] c = b.ink < 0 || b.ink == 6 ? new float[]{1f, 0.92f, 0.36f} : INK[b.ink];   // charcoal ink would vanish on the dark panel: gold instead
            MarshintineTooltip.add(out, b.title, c, 1.5f, 0);
            MarshintineTooltip.add(out, (isScroll(id) ? "WRITTEN SCROLL" : "SIGNED JOURNAL") + (b.author.isBlank() ? "" : " BY " + b.author), MarshintineTooltip.LABEL, 1.15f, 0);
        } else MarshintineTooltip.add(out, name, MarshintineTooltip.NAME, 1.5f, 0);
        if (b != null && (b.paper >= 0 || b.ink >= 0))
            MarshintineTooltip.add(out, (b.paper >= 0 ? DYE_NAMES[b.paper] + " PAPER" : "") + (b.paper >= 0 && b.ink >= 0 ? ", " : "") + (b.ink >= 0 ? DYE_NAMES[b.ink] + " INK" : ""), MarshintineTooltip.DESC, 1.05f, 0);
        if (b != null && !b.stamps.isEmpty()) MarshintineTooltip.add(out, "HOLDS A MAP", MarshintineTooltip.NOTE, 1.05f, 0);
        return out;
    }

    // ---- using things ----
    /** Dyes a sign's writing, or opens a book or scroll at the Writer's Table. Returns true when used. */
    public static boolean rightClick(MarshintineGameApp app) {
        if (app.targetBlock == null) return false;
        int x = app.targetBlock[0], y = app.targetBlock[1], z = app.targetBlock[2];
        int block = app.chunkWorld.getBlock(x, y, z) & 0xFF;
        int held = app.menu.invIds[app.selectedSlot];
        if (MarshintineSigns.isSign(block) && dyeIndex(held) >= 0) {
            String k = MarshintineSigns.key(x, y, z);
            String t = app.signs.texts.get(k);
            if (t == null) { app.chat.addMessage("Write on the sign first, then dye its letters."); return true; }
            int d = dyeIndex(held);
            app.signs.texts.put(k, withSignColour(t, d));
            take(app);
            SoundEngine.playBlock(3, false);
            return true;
        }
        if (block == HOST && app.chunkWorld.getMeta(x, y, z) == S_TABLE) {
            if (!writable(held)) { app.chat.addMessage("The Writer's Table: use it holding a book, journal or scroll to dye its paper and ink."); return true; }
            app.openBook(app.selectedSlot);
            app.menu.book.atTable = true;
            app.menu.book.dyes = dyesCarried(app);
            return true;
        }
        return false;
    }

    static void take(MarshintineGameApp app) {
        int s = app.selectedSlot;
        if (app.gameMode() == MarshintineSpectator.CREATIVE) return;
        app.menu.invCounts[s]--;
        if (app.menu.invCounts[s] <= 0) { app.menu.invCounts[s] = 0; app.menu.invIds[s] = 0; app.menu.invTags[s] = 0; }
    }

    /** Takes one of a dye from the pack (anywhere in it). */
    static boolean useDye(MarshintineGameApp app, int dye) {
        if (app.gameMode() == MarshintineSpectator.CREATIVE) return true;
        int id = DYES[dye];
        for (int i = 0; i < app.menu.invIds.length; i++) if ((app.menu.invIds[i] & 0xFFFF) == id && app.menu.invCounts[i] > 0) {
            if (--app.menu.invCounts[i] <= 0) { app.menu.invCounts[i] = 0; app.menu.invIds[i] = 0; }
            return true;
        }
        return false;
    }
    public static boolean[] dyesCarried(MarshintineGameApp app) {
        boolean[] has = new boolean[DYES.length];
        boolean creative = app.gameMode() == MarshintineSpectator.CREATIVE;
        for (int d = 0; d < DYES.length; d++) { has[d] = creative; for (int i = 0; i < app.menu.invIds.length && !has[d]; i++) if ((app.menu.invIds[i] & 0xFFFF) == DYES[d] && app.menu.invCounts[i] > 0) has[d] = true; }
        return has;
    }

    /** The book screen's dye actions: 100 + d dyes the paper, 200 + d the ink. */
    public static void dye(MarshintineGameApp app, int act) {
        MarshintineBooks.Book b = app.menu.book.book;
        if (b == null) return;
        boolean paper = act < 200;
        int d = validDye(act % 100);
        if (d < 0) return;
        if (!useDye(app, d)) { app.menu.book.flash("YOU HAVE NO " + DYE_NAMES[d] + " DYE"); return; }
        if (paper) b.paper = d; else b.ink = d;
        MarshintineBooks.save(b);
        forget(b.id);
        app.menu.book.flash(DYE_NAMES[d] + (paper ? " PAPER" : " INK"));
        SoundEngine.playUiClick();
    }
}
