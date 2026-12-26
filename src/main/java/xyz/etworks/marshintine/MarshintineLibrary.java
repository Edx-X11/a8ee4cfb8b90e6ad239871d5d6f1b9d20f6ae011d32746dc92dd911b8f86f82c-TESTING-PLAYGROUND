package xyz.etworks.marshintine;

/**
 * v0.1.142 "Shelves and Lecterns".
 *
 * <ul>
 *   <li><b>The chiseled bookshelf</b> holds six books (any book: plain books, books and quills, signed journals, lore books,
 *       enchanted books and Elder Tomes). Use it with a book in hand to shelve the book; use it empty-handed (or crouching)
 *       to take the last one back. Its face shows how full it is, one gap at a time.</li>
 *   <li><b>The lectern</b> holds one book for anyone to read. Use it with a book in hand to set the book on it; use it
 *       empty-handed to read the book without taking it (an enchanted book or Elder Tome lists what it carries); crouch
 *       and use it to take the book back.</li>
 * </ul>
 * Both keep their books like chests do, by {@link MarshintineStorage#chestKey} (27-slot records, so co-op sharing works the
 * same way), and spill them when broken. Written from scratch.
 */
public final class MarshintineLibrary {
    private MarshintineLibrary() {}

    public static final int CHISELED = 642, LECTERN = 643;
    public static final int S_SHELF = 126, S_SHELF_FULL = 132, S_LECTERN = 133, S_LECTERN_BOOK = 134;
    public static final int T_SHELF = 219, T_LECTERN_SIDE = 226, T_LECTERN_TOP = 227, T_LECTERN_TOP_BOOK = 228;
    public static final int SHELF_SLOTS = 6;
    static final int HOST = MarshintineStates114.STONE_HOST, PLANKS = 10, SLAB = 65, BOOKSHELF = 40;

    public static boolean isState(int meta) { return meta >= S_SHELF && meta <= S_LECTERN_BOOK; }
    public static boolean shelf(int meta) { return meta >= S_SHELF && meta <= S_SHELF_FULL; }
    public static boolean lectern(int meta) { return meta == S_LECTERN || meta == S_LECTERN_BOOK; }
    public static int dropFor(int meta) { return shelf(meta) ? CHISELED : lectern(meta) ? LECTERN : 0; }

    /** Any book: plain, book and quill, signed journal, enchanted book (and so Elder Tomes). */
    public static boolean isBook(int id) {
        int i = id & 0xFFFF;
        return i == 144 || i == MarshintineItemRegistry.BOOK_AND_QUILL || i == MarshintineItemRegistry.SIGNED_JOURNAL || i == MarshintineEnchants.BOOK || MarshintineWriting.isScroll(i) || MarshintineEnchantedScrolls.is(i);   /* v0.1.143 scrolls too */
    }

    // ---- the rules, on plain arrays (tested on their own) ----
    /** How many books a shelf record holds. */
    public static int count(int[] ids) { int n = 0; if (ids != null) for (int i = 0; i < SHELF_SLOTS && i < ids.length; i++) if (ids[i] != 0) n++; return n; }
    /** Shelves a book in the first gap; returns the slot, or -1 when full or not a book. */
    public static int shelve(int[] ids, int[] cnts, int[] tags, int id, int tag) {
        if (!isBook(id)) return -1;
        for (int i = 0; i < SHELF_SLOTS; i++) if (ids[i] == 0) { ids[i] = id; cnts[i] = 1; tags[i] = tag; return i; }
        return -1;
    }
    /** Takes the last-shelved book back: {id, tag}, or null when empty. */
    public static int[] unshelve(int[] ids, int[] cnts, int[] tags) {
        for (int i = SHELF_SLOTS - 1; i >= 0; i--) if (ids[i] != 0) { int[] r = {ids[i], tags[i]}; ids[i] = 0; cnts[i] = 0; tags[i] = 0; return r; }
        return null;
    }
    public static int shelfMeta(int[] ids) { return S_SHELF + count(ids); }

    // ---- tiles ----
    static int g(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int sh(int c, int gr, int s) { return MarshintineUndercity.shade(c, gr, s); }
    static final int[] SPINES = {0x8A2A2A, 0x2A4A8A, 0x3A6A34, 0x8A6A2A, 0x5A2A6A, 0x2A6A6A};
    /** A chiseled bookshelf holding n books: a plank frame of two rows of three slots; the first n slots hold spines. */
    public static int[] shelf16(int n) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean frame = x == 0 || x == 15 || y == 0 || y == 15 || y == 7 || y == 8 || x == 5 || x == 10;
            int c = frame ? sh(0x9A7448, g(x, y, 80), 4) : 0xFF1C140C;
            if (!frame) {
                int row = y < 8 ? 0 : 1, col = x < 5 ? 0 : x < 10 ? 1 : 2, slot = row * 3 + col;
                if (slot < n) {
                    int spine = (x + slot) % 2 == 0 ? SPINES[(slot + x / 2) % SPINES.length] : SPINES[(slot + 3) % SPINES.length];
                    c = sh(spine, g(x, y, 81 + slot), 3);
                    if (y == (row == 0 ? 3 : 11)) c = sh(0xD8C070, g(x, y, 82), 2);   // a gilt band
                }
            }
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** The lectern's sides: dark oak boards with a carved band. */
    public static int[] lecternSide16() {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = sh(0x6A4A2C, g(x, y, 83), 4);
            if (y == 2 || y == 13) c = sh(0x4A3220, g(x, y, 84), 3);
            if (x == 3 || x == 12) c = sh(0x543A24, g(x, y, 85), 3);
            t[y * 16 + x] = c;
        }
        return t;
    }
    /** The lectern's sloping desk, empty or with an open book on it. */
    public static int[] lecternTop16(boolean book) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int c = sh(0x8A6038, g(x, y, 86), 4);
            if (x == 0 || x == 15 || y == 0 || y == 15) c = sh(0x5A3E24, g(x, y, 87), 3);
            if (book && x >= 2 && x <= 13 && y >= 3 && y <= 12) {
                boolean spine = x == 7 || x == 8;
                c = spine ? 0xFF6A2A20 : sh(0xEEE4CC, g(x, y, 88), 2);
                if (!spine && y >= 5 && y <= 10 && y % 2 == 1 && x != 2 && x != 13 && x != 6 && x != 9) c = 0xFF8A8070;   // lines of writing
            }
            t[y * 16 + x] = c;
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int n = 0; n <= SHELF_SLOTS; n++) MarshintinePumpkins.put(sheet, w, cell, T_SHELF + n, shelf16(n));
        MarshintinePumpkins.put(sheet, w, cell, T_LECTERN_SIDE, lecternSide16());
        MarshintinePumpkins.put(sheet, w, cell, T_LECTERN_TOP, lecternTop16(false));
        MarshintinePumpkins.put(sheet, w, cell, T_LECTERN_TOP_BOOK, lecternTop16(true));
    }
    /** dir 0/1 = top/bottom, 2..5 = sides. */
    public static int[] cubeTile(int meta, int dir) {
        if (shelf(meta)) return MarshintineAtlasExt.tile(dir <= 1 ? T_SHELF : T_SHELF + (meta - S_SHELF));
        if (lectern(meta)) return MarshintineAtlasExt.tile(dir == 0 ? (meta == S_LECTERN_BOOK ? T_LECTERN_TOP_BOOK : T_LECTERN_TOP) : T_LECTERN_SIDE);
        return null;
    }
    /** The items' icons: the shelf's face half full, and the lectern's desk with a book. */
    public static int[] icon16(int id) { return id == CHISELED ? shelf16(4) : id == LECTERN ? lecternTop16(true) : null; }

    /** Workbench recipes: P P P / S S S / P P P makes a chiseled bookshelf; S S S / . B . / . S . a lectern. */
    public static int[] recipe(int[] grid, int h, int w) {
        if (grid == null || h != 3 || w != 3 || grid.length != 9) return null;
        int[] shelfWant = {PLANKS, PLANKS, PLANKS, SLAB, SLAB, SLAB, PLANKS, PLANKS, PLANKS};
        int[] lecternWant = {SLAB, SLAB, SLAB, 0, BOOKSHELF, 0, 0, SLAB, 0};
        if (java.util.Arrays.equals(grid, shelfWant)) return new int[]{CHISELED, 1};
        if (java.util.Arrays.equals(grid, lecternWant)) return new int[]{LECTERN, 1};
        return null;
    }

    // ---- using them ----
    static int[][] record(MarshintineGameApp app, String key) {
        int[] ids = app.menu.chestIds.computeIfAbsent(key, k -> new int[27]);
        int[] cnts = app.menu.chestCounts.computeIfAbsent(key, k -> new int[27]);
        int[] tags = app.menu.chestTags.computeIfAbsent(key, k -> new int[27]);
        return new int[][]{ids, cnts, tags};
    }
    static void take(MarshintineGameApp app) {
        int s = app.selectedSlot;
        if (app.gameMode() == MarshintineSpectator.CREATIVE) return;
        app.menu.invCounts[s]--;
        if (app.menu.invCounts[s] <= 0) { app.menu.invCounts[s] = 0; app.menu.invIds[s] = 0; app.menu.invTags[s] = 0; }
    }
    static void give(MarshintineGameApp app, int id, int tag) {
        if (!app.menu.addItem(id, 1, tag)) { MarshintineGameApp.ItemDrop d = new MarshintineGameApp.ItemDrop(id, app.px, app.py + 1, app.pz); d.tag = tag; app.drops.add(d); }
    }
    static void setMeta(MarshintineGameApp app, int x, int y, int z, int meta) {
        app.chunkWorld.setMeta(x, y, z, meta);
        if (app.net != null) app.net.sendBlock(x, y, z, HOST);
    }

    /** A right-click on a chiseled bookshelf or a lectern. Returns true when it was used. */
    public static boolean rightClick(MarshintineGameApp app, boolean crouching) {
        if (app.targetBlock == null) return false;
        int x = app.targetBlock[0], y = app.targetBlock[1], z = app.targetBlock[2];
        int meta = app.chunkWorld.getMeta(x, y, z);
        if (!isState(meta) || (app.chunkWorld.getBlock(x, y, z) & 0xFF) != HOST) return false;
        String key = MarshintineStorage.chestKey(x, y, z);
        int[][] r = record(app, key);
        int held = app.menu.invIds[app.selectedSlot], heldTag = app.menu.invTags[app.selectedSlot];
        if (shelf(meta)) {
            if (isBook(held) && !crouching) {
                if (shelve(r[0], r[1], r[2], held, heldTag) < 0) { app.chat.addMessage("The shelf is full."); return true; }
                take(app); SoundEngine.playBlock(3, false);
            } else if (held == 0 || crouching) {
                int[] b = unshelve(r[0], r[1], r[2]);
                if (b == null) { app.chat.addMessage("An empty chiseled bookshelf. Use it with a book to shelve it."); return true; }
                give(app, b[0], b[1]); SoundEngine.playBlock(3, true);
            } else return false;
            setMeta(app, x, y, z, shelfMeta(r[0]));
            app.social.containerChanged(key);
            return true;
        }
        // the lectern
        if (r[0][0] == 0) {
            if (!isBook(held)) { app.chat.addMessage("An empty lectern. Set a book on it for others to read."); return true; }
            r[0][0] = held & 0xFFFF; r[1][0] = 1; r[2][0] = heldTag;
            take(app); SoundEngine.playBlock(3, false);
            setMeta(app, x, y, z, S_LECTERN_BOOK);
            app.social.containerChanged(key);
            app.chat.addMessage("You set the book on the lectern. Anyone can read it now; crouch and use the lectern to take it back.");
            return true;
        }
        if (crouching) {
            give(app, r[0][0], r[2][0]);
            r[0][0] = 0; r[1][0] = 0; r[2][0] = 0;
            SoundEngine.playBlock(3, true);
            setMeta(app, x, y, z, S_LECTERN);
            app.social.containerChanged(key);
            return true;
        }
        read(app, r[0][0], r[2][0]);
        return true;
    }

    /** Reads the lectern's book: a journal or written book opens in the book view, read only; anything else is described. */
    static void read(MarshintineGameApp app, int id, int tag) {
        int i = id & 0xFFFF;
        if (i == MarshintineItemRegistry.SIGNED_JOURNAL || i == MarshintineItemRegistry.BOOK_AND_QUILL || MarshintineWriting.isScroll(i)) {
            app.openLecternBook(tag);
            return;
        }
        if (MarshintineEnchantedScrolls.is(i) && MarshintineEnchants.any(tag)) { app.chat.addMessage("An enchanted scroll lies unrolled: " + MarshintineEnchants.describe(tag) + "."); return; }   /* v0.1.145 */
        if (i == MarshintineEnchants.BOOK && MarshintineEnchants.any(tag)) {
            app.chat.addMessage((MarshintineElder.isElderTag(tag) ? "A Nexus Elder Tome lies open: " : "An enchanted book lies open: ") + MarshintineEnchants.describe(tag) + ".");
            return;
        }
        app.chat.addMessage("A plain book lies open on the lectern. Its pages are blank.");
    }
}
