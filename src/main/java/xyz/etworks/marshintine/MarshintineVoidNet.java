package xyz.etworks.marshintine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Alpha v0.1.25, "The Hollow Awakens" part 3: the Void Storage Network, an item network built from Hollow materials.
 *
 * <p>A <b>Void Core</b> powers a network of <b>Void Cables</b>. <b>Void Drives</b> on the network each hold up to four
 * <b>Void Cells</b> (1k, 8k or 64k items). A <b>Void Terminal</b> shows everything stored on its network, searchable,
 * to take out or put in; an <b>Import Bus</b> pulls everything from a chest beside it into the network, and an
 * <b>Export Bus</b> sends one chosen item from the network into a chest beside it. Contents live with the drives in
 * the realm's {@code voidnet.dat}. Original design and code; no other game's or mod's code or art.</p>
 *
 * <p><b>v0.1.255:</b> parts are kept per world, with the same keys as chests ("x,y,z" in the Highlands, "dN:x,y,z" in
 * other worlds). Before, a drive or bus in the Misty Veil and one at the same x,y,z in the Highlands were one record.
 * voidnet.dat is now version 2 (same layout). In a realm last saved as version 1, a part outside the Highlands takes
 * over the plain record at its place the first time it is used, as chests did in v0.1.122.</p>
 */
public final class MarshintineVoidNet {
    private MarshintineVoidNet() {}

    // ---- ids (append-only) ----------------------------------------------------------------------------------------
    public static final int VOID_CORE = 423, VOID_CABLE = 424, VOID_DRIVE = 425, VOID_TERMINAL = 426, IMPORT_BUS = 427, EXPORT_BUS = 428,
            CELL_1K = 429, CELL_8K = 430, CELL_64K = 431;
    public static final int FIRST_ITEM = VOID_CORE, LAST_ITEM = CELL_64K;
    public static final int STONE_HOST = MarshintineStates114.STONE_HOST;
    /** Stone-host states after v0.1.24's 22..28. */
    public static final int S_CORE = 29, S_CABLE = 30, S_DRIVE = 31, S_TERMINAL = 32, S_IMPORT = 33, S_EXPORT = 34;
    /** Terrain tiles after v0.1.24's 74..80. */
    public static final int T_CORE = 81, T_CABLE = 82, T_DRIVE = 83, T_TERMINAL = 84, T_IMPORT = 85, T_EXPORT = 86, T_MACHINE_SIDE = 87;
    public static final int FIRST_TILE = 81, LAST_TILE = 87;
    public static final int[] CELL_CAPACITY = {1024, 8192, 65536};
    public static final int CELLS_PER_DRIVE = 4, MAX_NODES = 4096;

    public static boolean isPart(int id, int meta) { return (id & 0xFF) == STONE_HOST && meta >= S_CORE && meta <= S_EXPORT; }
    public static int cellTier(int item) { return item == CELL_1K ? 0 : item == CELL_8K ? 1 : item == CELL_64K ? 2 : -1; }
    /** The core glows violet, the terminal a cool blue. */
    public static int lightAs(int meta) { return meta == S_CORE ? 48 : meta == S_TERMINAL ? 236 : 0; }

    /** v0.1.255: a part's record key, per world like a chest's (in a realm last saved as version 1, a part outside the
     *  Highlands adopts the plain record at its place). */
    static String key(int x, int y, int z) {
        String k = MarshintineStorage.chestKey(x, y, z);
        if (MarshintineStorage.dimension == 0 || !state.legacy || state.drives.containsKey(k) || state.buses.containsKey(k)) return k;
        String plain = x + "," + y + "," + z;
        Drive d = state.drives.remove(plain); if (d != null) state.drives.put(k, d);
        Integer bus = state.buses.remove(plain); if (bus != null) state.buses.put(k, bus);
        return k;
    }
    static int[] unkey(String k) { int c = k.indexOf(':'); String[] p = (c >= 0 ? k.substring(c + 1) : k).split(","); return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}; }

    // ---- saved state ------------------------------------------------------------------------------------------------
    /** A drive: its cells (tiers) and what it holds. */
    public static final class Drive {
        public final List<Integer> cells = new ArrayList<>();
        public final LinkedHashMap<Integer, Long> items = new LinkedHashMap<>();
        public long capacity() { long c = 0; for (int t : cells) c += CELL_CAPACITY[t]; return c; }
        public long used() { long u = 0; for (long v : items.values()) u += v; return u; }
    }
    public static final class State {
        public final Map<String, Drive> drives = new LinkedHashMap<>();
        /** Buses: position -> export filter item (0 = import bus). */
        public final Map<String, Integer> buses = new LinkedHashMap<>();
        /** v0.1.255: read from a version 1 file, whose plain keys may belong to any world. */
        public boolean legacy = false;
    }
    public static State state = new State();

    static final int MAGIC = 0x564E4554;   // "VNET"
    public static void save(Path file, State s) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            o.writeInt(MAGIC); o.writeInt(2);   /* v0.1.255 version 2: keys are per world (same layout) */
            o.writeInt(s.drives.size());
            for (Map.Entry<String, Drive> e : s.drives.entrySet()) {
                o.writeUTF(e.getKey());
                o.writeInt(e.getValue().cells.size()); for (int t : e.getValue().cells) o.writeByte(t);
                o.writeInt(e.getValue().items.size()); for (Map.Entry<Integer, Long> it : e.getValue().items.entrySet()) { o.writeInt(it.getKey()); o.writeLong(it.getValue()); }
            }
            o.writeInt(s.buses.size());
            for (Map.Entry<String, Integer> e : s.buses.entrySet()) { o.writeUTF(e.getKey()); o.writeInt(e.getValue()); }
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
    public static State load(Path file) {
        State s = new State();
        if (file == null || !Files.isRegularFile(file)) return s;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) return s;
            s.legacy = in.readInt() < 2;   /* v0.1.255 */
            int nd = in.readInt();
            for (int i = 0; i < nd && i < 100000; i++) {
                Drive d = new Drive(); String k = in.readUTF();
                // every byte written is read (a long cell list used to leave the stream out of step); only 4 cells are kept
                int nc = in.readInt(); if (nc < 0 || nc > 4096) throw new IOException("bad cell count " + nc);
                for (int c = 0; c < nc; c++) { int t = in.readByte(); if (t >= 0 && t < 3 && d.cells.size() < CELLS_PER_DRIVE) d.cells.add(t); }
                // maintenance 2026-12-22: items whose id is unknown right now (a mod switched off) are kept, not dropped,
                // so the next save does not delete them; the terminal hides them until the mod is back
                int ni = in.readInt(); for (int c = 0; c < ni && c < 100000; c++) { int id = in.readInt(); long n = in.readLong(); if (n > 0 && id > 0) d.items.merge(id, n, Long::sum); }
                s.drives.put(k, d);
            }
            int nb = in.readInt();
            for (int i = 0; i < nb && i < 100000; i++) { String k = in.readUTF(); s.buses.put(k, in.readInt()); }
        } catch (IOException | RuntimeException e) { System.out.println("[VOIDNET] unreadable, starting empty: " + e); }
        return s;
    }
    public static Path file(Path realmFolder) { return MarshintineRealmLayout.dataDir(realmFolder).resolve("voidnet.dat"); }   /* v0.1.174 data/ */

    // ---- networks ---------------------------------------------------------------------------------------------------
    /** A network found from one of its parts: its drives (positions), whether a core powers it, and its size. */
    public record Net(List<String> drives, boolean powered, int nodes) {}

    public static Net discover(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        ArrayDeque<int[]> q = new ArrayDeque<>(); Set<String> seen = new HashSet<>(); List<String> drives = new ArrayList<>(); boolean core = false;
        if (!isPart(b.id(x, y, z), b.meta(x, y, z))) return new Net(drives, false, 0);
        q.add(new int[]{x, y, z}); seen.add(key(x, y, z));
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty() && seen.size() < MAX_NODES) {
            int[] p = q.poll(); int m = b.meta(p[0], p[1], p[2]);
            if (m == S_CORE) core = true;
            if (m == S_DRIVE) drives.add(key(p[0], p[1], p[2]));
            for (int[] d : dirs) {
                int nx = p[0] + d[0], ny = p[1] + d[1], nz = p[2] + d[2];
                if (seen.contains(key(nx, ny, nz)) || !isPart(b.id(nx, ny, nz), b.meta(nx, ny, nz))) continue;
                seen.add(key(nx, ny, nz)); q.add(new int[]{nx, ny, nz});
            }
        }
        return new Net(drives, core, seen.size());
    }

    /** Everything stored on a network, item -> count (sorted by name). */
    public static LinkedHashMap<Integer, Long> contents(State s, Net n) {
        TreeMap<String, long[]> by = new TreeMap<>();
        for (String k : n.drives()) { Drive d = s.drives.get(k); if (d == null) continue;
            for (Map.Entry<Integer, Long> e : d.items.entrySet()) {
                var def = MarshintineItemRegistry.get(e.getKey());
                String name = (def == null ? "?" : def.displayName) + "#" + e.getKey();
                by.computeIfAbsent(name, z -> new long[]{e.getKey(), 0})[1] += e.getValue();
            } }
        LinkedHashMap<Integer, Long> out = new LinkedHashMap<>();
        for (long[] v : by.values()) out.put((int) v[0], v[1]);
        return out;
    }
    public static long free(State s, Net n) { long f = 0; for (String k : n.drives()) { Drive d = s.drives.get(k); if (d != null) f += d.capacity() - d.used(); } return f; }

    /** Stores up to count of an item; returns how many went in (none without a core). */
    public static int insert(State s, Net n, int item, int count) {
        if (!n.powered() || item <= 0 || count <= 0 || cellTier(item) >= 0) return 0;   // cells are never stored inside cells
        int left = count;
        for (String k : n.drives()) { Drive d = s.drives.get(k); if (d == null || left == 0) continue;
            long room = d.capacity() - d.used(); if (room <= 0) continue;
            int put = (int) Math.min(room, left); d.items.merge(item, (long) put, Long::sum); left -= put; }
        return count - left;
    }
    /** Takes up to count of an item; returns how many came out. */
    public static int extract(State s, Net n, int item, int count) {
        if (!n.powered() || count <= 0) return 0;
        int left = count;
        for (String k : n.drives()) { Drive d = s.drives.get(k); if (d == null || left == 0) continue;
            long have = d.items.getOrDefault(item, 0L); if (have <= 0) continue;
            int take = (int) Math.min(have, left); if (have - take == 0) d.items.remove(item); else d.items.put(item, have - take); left -= take; }
        return count - left;
    }

    // ---- the game's side --------------------------------------------------------------------------------------------
    static int[] terminalAt;   // the terminal the screen is open on
    static MarshintineMistyVeil.Blocks blocks;   // the world as the terminal screen sees it
    static float busTimer;

    /** Right-click on a part. Returns true when it handled the click. */
    public static boolean rightClick(MarshintineGameApp app, MarshintineMistyVeil.Blocks b, int x, int y, int z, int held) {
        int m = b.meta(x, y, z);
        if (!isPart(b.id(x, y, z), m)) return false;
        String k = key(x, y, z);
        switch (m) {
            case S_DRIVE -> {
                Drive d = state.drives.computeIfAbsent(k, z2 -> new Drive());
                int tier = cellTier(held);
                if (tier >= 0) {
                    if (d.cells.size() >= CELLS_PER_DRIVE) { app.chat.addMessage("THE DRIVE IS FULL OF CELLS (4)"); return true; }
                    d.cells.add(tier); app.consumeHeld(); SoundEngine.playUiClick();
                    app.chat.addMessage("CELL INSTALLED: THE DRIVE HOLDS " + d.capacity() + " ITEMS");
                    return true;
                }
                app.chat.addMessage("VOID DRIVE: " + d.cells.size() + " CELL(S), " + d.used() + " / " + d.capacity() + " ITEMS");
                return true;
            }
            case S_TERMINAL -> {
                Net n = discover(b, x, y, z);
                if (!n.powered()) { app.chat.addMessage("THE TERMINAL IS DARK: CONNECT A VOID CORE WITH VOID CABLES"); return true; }
                terminalAt = new int[]{x, y, z}; blocks = b;
                app.openVoidTerminal();
                return true;
            }
            case S_EXPORT -> {
                if (held > 0) { state.buses.put(k, held); app.chat.addMessage("EXPORT BUS WILL SEND: " + MarshintineItemRegistry.get(held).displayName); }
                else app.chat.addMessage("EXPORT BUS: RIGHT-CLICK WITH AN ITEM TO CHOOSE WHAT IT SENDS");
                return true;
            }
            case S_IMPORT -> { state.buses.putIfAbsent(k, 0); app.chat.addMessage("IMPORT BUS: PULLS EVERYTHING FROM A CHEST BESIDE IT"); return true; }
            case S_CORE -> { Net n = discover(b, x, y, z); app.chat.addMessage("VOID CORE: " + n.nodes() + " PARTS, " + n.drives().size() + " DRIVE(S), " + free(state, n) + " ITEMS FREE"); return true; }
            default -> { return false; }
        }
    }

    /** A part was placed or broken (from the game's block events). Placing a bus registers it; breaking a drive spills its cells. */
    public static void blockEvent(MarshintineGameApp app, MarshintineMistyVeil.Blocks b, String event, int id, int x, int y, int z) {
        String k = key(x, y, z);
        if (event.equals("block_placed")) {
            int m = b.meta(x, y, z);
            if (isPart(b.id(x, y, z), m)) { if (m == S_IMPORT) state.buses.put(k, 0); if (m == S_EXPORT) state.buses.putIfAbsent(k, -1); if (m == S_DRIVE) state.drives.putIfAbsent(k, new Drive()); }
        } else if (event.equals("block_broken")) {
            // maintenance 2026-12-22: only a broken network part forgets its place. Breaking any other block on the same
            // x,y,z (for instance in another dimension, whose positions share these keys) used to delete the drive there,
            // items and all.
            if ((id & 0xFF) != STONE_HOST) return;
            Drive held = state.drives.get(k);
            if (held != null && held.used() > 0) return;   // a drive with items is never forgotten (nothing is lost)
            state.buses.remove(k);
            Drive d = state.drives.remove(k);
            if (d != null && app != null) for (int t : d.cells) app.drops.add(new MarshintineGameApp.ItemDrop(CELL_1K + t, x + 0.5, y + 0.5, z + 0.5));
        }
    }

    /** A drive that still holds items can't be broken (so nothing is lost). */
    public static boolean protectedDrive(MarshintineMistyVeil.Blocks b, int x, int y, int z) {
        if ((b.id(x, y, z) & 0xFF) != STONE_HOST || b.meta(x, y, z) != S_DRIVE) return false;
        Drive d = state.drives.get(key(x, y, z));
        return d != null && d.used() > 0;
    }

    /** Once a second: every bus beside a chest moves items. */
    public static void tick(MarshintineGameApp app, MarshintineMistyVeil.Blocks b, float dt) {
        busTimer += dt;
        if (busTimer < 1f) return;
        busTimer = 0f;
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (Map.Entry<String, Integer> e : new ArrayList<>(state.buses.entrySet())) {
            int kd = MarshintineStorage.keyDimension(e.getKey());
            if (kd != MarshintineStorage.dimension && !(kd == 0 && state.legacy)) continue;   /* v0.1.255 only this world's buses */
            int[] p = unkey(e.getKey());
            if (Math.abs(p[0] - app.px) > 128 || Math.abs(p[2] - app.pz) > 128) continue;   // only near the player (loaded)
            int m = b.meta(p[0], p[1], p[2]);
            if (!isPart(b.id(p[0], p[1], p[2]), m)) continue;
            Net n = discover(b, p[0], p[1], p[2]);
            if (!n.powered()) continue;
            for (int[] d : dirs) {
                int cx = p[0] + d[0], cy = p[1] + d[1], cz = p[2] + d[2];
                if ((b.id(cx, cy, cz) & 0xFF) != 14) continue;
                String ck = MarshintineStorage.adopt(app.menu, MarshintineStorage.chestKey(cx, cy, cz));   /* v0.1.122 */
                int[] ids = app.menu.chestIds.get(ck), cnts = app.menu.chestCounts.get(ck);
                if (ids == null || cnts == null) continue;
                if (m == S_IMPORT) importFrom(ids, cnts, n);
                else if (m == S_EXPORT && e.getValue() > 0) exportTo(ids, cnts, n, e.getValue());
            }
        }
    }

    /** Moves up to 64 items a second from the chest into the network. */
    static void importFrom(int[] ids, int[] cnts, Net n) {
        int budget = 64;
        for (int i = 0; i < ids.length && budget > 0; i++) {
            if (ids[i] == 0 || cnts[i] <= 0 || MarshintineBlockStatesTagged(ids[i])) continue;
            int put = insert(state, n, ids[i], Math.min(budget, cnts[i]));
            cnts[i] -= put; budget -= put;
            if (cnts[i] <= 0) { ids[i] = 0; cnts[i] = 0; }
        }
    }
    /** Items with per-slot data (journals, maps) stay out of the network. */
    static boolean MarshintineBlockStatesTagged(int id) { return BetaMenuSystem.tagged(id); }

    /** Moves up to 64 of the chosen item a second from the network into the chest. */
    static void exportTo(int[] ids, int[] cnts, Net n, int item) {
        var def = MarshintineItemRegistry.get(item); if (def == null) return;
        int max = Math.max(1, def.maxStack), budget = 64;
        for (int i = 0; i < ids.length && budget > 0; i++) {
            if (ids[i] != 0 && ids[i] != item) continue;
            int room = ids[i] == 0 ? max : max - cnts[i];
            if (room <= 0) continue;
            int got = extract(state, n, item, Math.min(room, budget));
            if (got <= 0) return;
            ids[i] = item; cnts[i] += got; budget -= got;
        }
    }

    // ---- the terminal screen ----------------------------------------------------------------------------------------
    public static String query = "";
    public static int scroll;
    public static boolean closeRequested, swallowChar;
    static final int COLS = 9, ROWS = 6, CELL = 40;

    public static void open() { query = ""; scroll = 0; closeRequested = false; swallowChar = false; }
    public static void typeChar(int cp) { if (swallowChar) { swallowChar = false; return; } if (cp >= 32 && cp < 127 && query.length() < 20) { query += (char) cp; scroll = 0; } }
    public static void key(int key, int action) {
        if (action != GLFW_PRESS && action != GLFW_REPEAT) return;
        if (key == GLFW_KEY_ESCAPE) { closeRequested = true; return; }
        if (key == GLFW_KEY_BACKSPACE && !query.isEmpty()) query = query.substring(0, query.length() - 1);
    }
    public static void scrollBy(double yoff) { scroll = Math.max(0, scroll - MarshintineControls.listSteps(yoff)); }

    static List<Map.Entry<Integer, Long>> shown() {
        MarshintineMistyVeil.Blocks b = blocks;
        if (terminalAt == null || b == null) return List.of();
        Net n = discover(b, terminalAt[0], terminalAt[1], terminalAt[2]);
        List<Map.Entry<Integer, Long>> out = new ArrayList<>();
        String q = query.toUpperCase(Locale.ROOT);
        for (Map.Entry<Integer, Long> e : contents(state, n).entrySet()) {
            var def = MarshintineItemRegistry.get(e.getKey());
            if (def != null && (q.isEmpty() || def.displayName.contains(q))) out.add(e);
        }
        return out;
    }

    public static void render(BetaMenuSystem m, int w, int h) {
        MarshintineMistyVeil.Blocks b = blocks; if (b == null) return;
        int x0 = w / 2 - (COLS * CELL) / 2 - 16, y0 = h / 2 - 230, pw = COLS * CELL + 32;
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D); org.lwjgl.opengl.GL11.glColor4f(0.07f, 0.05f, 0.10f, 1f);
        BetaMenuSystem.fillRect(x0, y0, pw, 470);
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_TEXTURE_2D);
        m.strokeRect(x0, y0, pw, 470, 0.72f, 0.56f, 1f);
        m.drawText(x0 + 16, y0 + 10, "VOID TERMINAL", 1.6f, 0.86f, 0.78f, 1f);
        Net n = terminalAt == null ? new Net(List.of(), false, 0) : discover(b, terminalAt[0], terminalAt[1], terminalAt[2]);
        long cap = 0, used = 0; for (String k : n.drives()) { Drive d = state.drives.get(k); if (d != null) { cap += d.capacity(); used += d.used(); } }
        m.drawText(x0 + 16, y0 + 32, used + " / " + cap + " ITEMS, " + n.drives().size() + " DRIVE(S)", 1.1f, 0.7f, 0.66f, 0.82f);
        m.drawText(x0 + 16, y0 + 50, "SEARCH: " + query + ((System.nanoTime() / 500_000_000L) % 2 == 0 ? "_" : ""), 1.2f, 1f, 1f, 1f);
        List<Map.Entry<Integer, Long>> list = shown();
        int maxScroll = Math.max(0, (list.size() + COLS - 1) / COLS - ROWS); scroll = Math.min(scroll, maxScroll);
        for (int r = 0; r < ROWS; r++) for (int c = 0; c < COLS; c++) {
            int i = (scroll + r) * COLS + c, sx = x0 + 16 + c * CELL, sy = y0 + 72 + r * CELL;
            Map.Entry<Integer, Long> e = i < list.size() ? list.get(i) : null;
            m.drawInvSlot(sx, sy, CELL - 4, e == null ? 0 : e.getKey(), 0);
            if (e != null) m.drawText(sx + 2, sy + CELL - 16, compact(e.getValue()), 1.0f, 1f, 1f, 0.8f);
        }
        m.drawText(x0 + 16, y0 + 72 + ROWS * CELL + 6, "CLICK: TAKE A STACK   RIGHT-CLICK: TAKE ONE   CLICK YOUR ITEMS BELOW TO STORE THEM", 0.95f, 0.66f, 0.62f, 0.78f);
        int iy = y0 + 72 + ROWS * CELL + 26;
        for (int s = 0; s < 36; s++) { int r = s < 9 ? 3 : (s - 9) / 9, c = s % 9; m.drawInvSlot(x0 + 16 + c * CELL, iy + r * CELL, CELL - 4, m.invIds[s], m.invCounts[s], m.invTags[s]); }
    }

    static String compact(long v) { return v < 1000 ? String.valueOf(v) : v < 1_000_000 ? (v / 100) / 10.0 + "K" : (v / 100_000) / 10.0 + "M"; }

    public static void click(BetaMenuSystem m, double mx, double my, int w, int h, boolean right) {
        MarshintineMistyVeil.Blocks b = blocks;
        int x0 = w / 2 - (COLS * CELL) / 2 - 16, y0 = h / 2 - 230;
        if (terminalAt == null || b == null) return;
        Net n = discover(b, terminalAt[0], terminalAt[1], terminalAt[2]);
        List<Map.Entry<Integer, Long>> list = shown();
        for (int r = 0; r < ROWS; r++) for (int c = 0; c < COLS; c++) {
            int sx = x0 + 16 + c * CELL, sy = y0 + 72 + r * CELL;
            if (mx < sx || mx > sx + CELL - 4 || my < sy || my > sy + CELL - 4) continue;
            int i = (scroll + r) * COLS + c;
            if (i >= list.size()) return;
            int item = list.get(i).getKey();
            var def = MarshintineItemRegistry.get(item);
            int want = right ? 1 : (int) Math.min(list.get(i).getValue(), def == null ? 64 : Math.max(1, def.maxStack));
            int got = extract(state, n, item, want);
            int left = m.addItemLeft(item, got, 0);
            if (left > 0) insert(state, n, item, left);   // only what did not fit goes back (all of it used to: free items)
            return;
        }
        int iy = y0 + 72 + ROWS * CELL + 26;
        for (int s = 0; s < 36; s++) {
            int r = s < 9 ? 3 : (s - 9) / 9, c = s % 9, sx = x0 + 16 + c * CELL, sy = iy + r * CELL;
            if (mx < sx || mx > sx + CELL - 4 || my < sy || my > sy + CELL - 4) continue;
            if (m.invIds[s] == 0 || m.invCounts[s] <= 0 || BetaMenuSystem.tagged(m.invIds[s])) return;
            int put = insert(state, n, m.invIds[s], right ? 1 : m.invCounts[s]);
            m.invCounts[s] -= put; if (m.invCounts[s] <= 0) { m.invIds[s] = 0; m.invCounts[s] = 0; }
            return;
        }
    }

    // ---- recipes ------------------------------------------------------------------------------------------------------
    public static int[] recipe(int[] p, int h, int w) {
        final int G = MarshintineHollowRuins.GLOAMITE_SHARD, V = MarshintineHollowRuins.VOIDSILVER_INGOT, E = MarshintineOldKeeps.VOID_EYE, B = MarshintineHollowRuins.HOLLOW_BRICK;
        if (h == 3 && w == 3) {
            if (MarshintineHollowRuins.eq(p, G, V, G, V, E, V, G, V, G)) return new int[]{VOID_CORE, 1};
            if (MarshintineHollowRuins.eq(p, B, B, B, B, 14, B, B, V, B)) return new int[]{VOID_DRIVE, 1};
        }
        Map<Integer, Integer> c = new HashMap<>(); int n = 0;
        for (int v : p) if (v != 0) { c.merge(v, 1, Integer::sum); n++; }
        if (n == 3 && c.getOrDefault(V, 0) == 1 && c.getOrDefault(G, 0) == 2) return new int[]{VOID_CABLE, 8};
        if (n == 3 && c.getOrDefault(26, 0) == 1 && c.getOrDefault(G, 0) == 1 && c.getOrDefault(V, 0) == 1) return new int[]{VOID_TERMINAL, 1};
        if (n == 3 && c.getOrDefault(14, 0) == 1 && c.getOrDefault(G, 0) == 1 && c.getOrDefault(V, 0) == 1) return new int[]{IMPORT_BUS, 1};
        if (n == 3 && c.getOrDefault(14, 0) == 1 && c.getOrDefault(86, 0) == 1 && c.getOrDefault(V, 0) == 1) return new int[]{EXPORT_BUS, 1};
        if (n == 5 && c.getOrDefault(G, 0) == 4 && c.getOrDefault(V, 0) == 1) return new int[]{CELL_1K, 1};
        if (n == 5 && c.getOrDefault(CELL_1K, 0) == 4 && c.getOrDefault(V, 0) == 1) return new int[]{CELL_8K, 1};
        if (n == 5 && c.getOrDefault(CELL_8K, 0) == 4 && c.getOrDefault(E, 0) == 1) return new int[]{CELL_64K, 1};
        return null;
    }

    // ---- art --------------------------------------------------------------------------------------------------------
    static int grain(int x, int y, int salt) { return MarshintineOldKeeps.grain(x, y, salt); }
    static int shade(int argb, float f) { return MarshintineOldKeeps.shade(argb, f); }

    static void paintTerrain(int[] sheet, int w, int cell) {
        for (int i = FIRST_TILE; i <= LAST_TILE; i++) { int[] t = MarshintineAtlasExt.tile(i); MarshintineAtlasExt.paint(sheet, w, t[0] * cell, t[1] * cell, cell, terrain16(i)); }
    }

    public static int[] terrain16(int i) {
        int[] t = new int[256];
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int g = grain(x, y, i), c;
            boolean rim = x == 0 || y == 0 || x == 15 || y == 15, bolt = (x == 2 || x == 13) && (y == 2 || y == 13);
            int frame = shade(0xFF8E98AE, 0.86f + g / 160f), dark = 0xFF1A1622;
            switch (i) {
                case T_MACHINE_SIDE -> c = rim ? 0xFF4A5060 : bolt ? 0xFFE0E8F8 : (y == 7 || y == 8) ? 0xFF7A4AC0 : frame;
                case T_CORE -> { double d = Math.hypot(x - 7.5, y - 7.5); c = rim ? 0xFF4A5060 : d < 3 ? 0xFFF0E0FF : d < 5 ? 0xFFB890FF : d < 6.5 ? 0xFF4A2A78 : frame; }
                case T_CABLE -> c = (x >= 5 && x <= 10) || (y >= 5 && y <= 10) ? ((x == 7 || x == 8 || y == 7 || y == 8) ? 0xFFB890FF : 0xFF3A3242) : dark;
                case T_DRIVE -> { boolean bay = x >= 2 && x <= 13 && (y % 4 == 1 || y % 4 == 2) && y < 15; c = rim ? 0xFF4A5060 : bay ? (x == 12 ? 0xFF8CE0A0 : 0xFF2A2834) : frame; }
                case T_TERMINAL -> { boolean screen = x >= 2 && x <= 13 && y >= 2 && y <= 11; c = rim ? 0xFF4A5060 : screen ? ((y % 3 == 0 && x > 3 && x < 3 + (y * 7) % 10) ? 0xFFB8F0FF : 0xFF0E2A38) : frame; }
                case T_IMPORT, T_EXPORT -> {
                    boolean in = i == T_IMPORT; double d = Math.hypot(x - 7.5, y - 7.5);
                    c = rim ? 0xFF4A5060 : d < 5 ? (d < 3.5 ? dark : (in ? 0xFF6AD08A : 0xFFE0A05A)) : frame;
                    boolean arrow = Math.abs(x - 7.5) < (in ? (y - 3) * 0.6 : (12 - y) * 0.6) && y >= 4 && y <= 11 && d < 3.5;
                    if (arrow) c = in ? 0xFF9CF0B8 : 0xFFFFD090;
                }
                default -> c = 0xFFFF00FF;
            }
            t[y * 16 + x] = c;
        }
        return t;
    }

    public static int[] faceTile(int meta, int dir) {
        int t = switch (meta) {
            case S_CORE -> T_CORE; case S_CABLE -> T_CABLE; case S_TERMINAL -> dir >= 2 ? T_TERMINAL : T_MACHINE_SIDE;
            case S_DRIVE -> dir >= 2 ? T_DRIVE : T_MACHINE_SIDE; case S_IMPORT -> T_IMPORT; case S_EXPORT -> T_EXPORT; default -> -1;
        };
        return t < 0 ? null : MarshintineAtlasExt.tile(t);
    }

    public static int[] icon16(int id) {
        int[] t = new int[256];
        switch (id) {
            case VOID_CORE -> MarshintineAtlasExt.cube(t, terrain16(T_CORE), terrain16(T_CORE));
            case VOID_CABLE -> MarshintineAtlasExt.cube(t, terrain16(T_CABLE), terrain16(T_CABLE));
            case VOID_DRIVE -> MarshintineAtlasExt.cube(t, terrain16(T_MACHINE_SIDE), terrain16(T_DRIVE));
            case VOID_TERMINAL -> MarshintineAtlasExt.cube(t, terrain16(T_MACHINE_SIDE), terrain16(T_TERMINAL));
            case IMPORT_BUS -> MarshintineAtlasExt.cube(t, terrain16(T_IMPORT), terrain16(T_IMPORT));
            case EXPORT_BUS -> MarshintineAtlasExt.cube(t, terrain16(T_EXPORT), terrain16(T_EXPORT));
            case CELL_1K, CELL_8K, CELL_64K -> {   // a slim violet cell with tier bands
                int bands = id - CELL_1K + 1;
                for (int y = 2; y <= 13; y++) for (int x = 4; x <= 11; x++) {
                    boolean edge = x == 4 || x == 11 || y == 2 || y == 13;
                    t[y * 16 + x] = edge ? 0xFF4A5060 : (y >= 10 && y < 10 + Math.min(3, bands) && x >= 6 && x <= 9) ? 0xFFF0E0FF : (y < 5 ? 0xFF8E98AE : 0xFF6A3AB0);
                }
            }
            default -> { return null; }
        }
        return t;
    }
}
