package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static xyz.etworks.marshintine.MarshintineSmokeworksArt.*;

/**
 * v0.1.197 Command Cores: creative-only blocks that run commands or RBIScript.
 * <ul>
 *   <li><b>Command Core</b> (1225, amber): runs once each time Marshdust power reaches it (or once when the world opens,
 *       set to ALWAYS).</li>
 *   <li><b>Looping Core</b> (1226, teal): runs again and again, every DELAY ticks, while powered (or always).</li>
 *   <li><b>Linked Core</b> (1227, violet): runs straight after the core pointing into it, so cores make chains; a
 *       CONDITIONAL linked core only runs if the one before it succeeded.</li>
 * </ul>
 * A core holds up to {@link #MAX_TEXT} characters: one command a line (lines ending in a backslash carry on to the next,
 * for very long commands; lines starting with # are notes), or, in SCRIPT mode, a whole RBIScript program with
 * {@code core_x}, {@code core_y}, {@code core_z} and {@code game}. In commands, {@code ~}, {@code ~2}, {@code ~-1} are
 * places relative to the core (x, then y, then z), and {@code @here} is the core's own place.
 * Only a player in creative, in a realm with cheats on, can place, open, change or break one. Saved in
 * {@code data/cores.txt}; pistons can't move them (they keep their settings by place).
 */
public final class MarshintineCommandCores {
    public static final int CORE = 1225, LOOPING = 1226, LINKED = 1227, FIRST = 1225, LAST = 1227;
    public static final int T_FRAME = 471, T_RUNE = 472, T_PANEL = 473, TILE_FIRST = 471, TILE_LAST = 473;
    public static final int MAX_TEXT = 32000, MAX_CHAIN = 64, MAX_LINES_A_RUN = 512, MAX_RUNS_A_TICK = 128;
    static final int CARRIER = 195;

    public static boolean owns(int id) { return id >= FIRST && id <= LAST; }
    public static String kindName(int id) { return id == LOOPING ? "LOOPING CORE" : id == LINKED ? "LINKED CORE" : "COMMAND CORE"; }

    /** One core's settings and its last result. */
    public static final class Core {
        public String text = "";
        public boolean script, conditional, always;
        public int delay;          /* ticks: a Command Core waits this long after power, a Looping Core runs this often */
        public String output = ""; public boolean lastOk = true; public int runs;
        int timer = -1; boolean lastPower, ranOnLoad;
    }
    public static final Map<String, Core> CORES = new LinkedHashMap<>();
    public static Core get(String key) { return CORES.computeIfAbsent(key, k -> new Core()); }

    // ---- registering and drawing ----------------------------------------------------------------------------------------
    static final String[][] DEFS = {
            {"command_core", "COMMAND CORE", "Creative only: runs its commands or RBIScript once each time Marshdust power reaches it. Use it in creative to write them"},
            {"looping_core", "LOOPING CORE", "Creative only: runs its commands or RBIScript over and over while powered (or always), every so many ticks"},
            {"linked_core", "LINKED CORE", "Creative only: runs straight after the core that points into it, so cores make chains"}};
    static void register() {
        for (int i = 0; i < DEFS.length; i++)
            MarshintineFlatBlocks.def(new MarshintineFlatBlocks.Def(FIRST + i, DEFS[i][0], DEFS[i][1], CARRIER, T_FRAME, T_FRAME, T_FRAME, DEFS[i][2],
                    MarshintineFlatBlocks.SHAPE_CUBE, false, CARRIER, CARRIER, 0));
    }
    static float[] p(float x0, float y0, float z0, float x1, float y1, float z1, int tile, float[] c, float k) { return MarshintineLarder.p(x0, y0, z0, x1, y1, z1, tile, c, k); }
    static final float[] DARK = {0.22f, 0.20f, 0.26f}, BRASS = {0.86f, 0.70f, 0.38f};
    public static float[] runeColour(int id) { return id == LOOPING ? new float[]{0.30f, 0.92f, 0.82f} : id == LINKED ? new float[]{0.70f, 0.50f, 1.0f} : new float[]{1.0f, 0.70f, 0.28f}; }

    /** A carved frame of dark stone with brass corners, rune panels on every side, a glowing core inside, and an arrow on
     *  the face it points out of (the way a chain runs). Facing: meta bits 0-1, the same as other placed models. */
    public static List<float[]> parts(int id, int meta) {
        List<float[]> l = new ArrayList<>();
        float[] rune = runeColour(id);
        l.add(p(0, 0, 0, 16, 2, 16, T_FRAME, DARK, 1f)); l.add(p(0, 14, 0, 16, 16, 16, T_FRAME, DARK, 1.06f));   /* the base and the lid */
        for (float[] c : new float[][]{{0, 0}, {14, 0}, {0, 14}, {14, 14}}) l.add(p(c[0], 2, c[1], c[0] + 2, 14, c[1] + 2, T_FRAME, DARK, 0.96f));   /* four pillars */
        for (float[] c : new float[][]{{0, 0}, {13, 0}, {0, 13}, {13, 13}}) { l.add(p(c[0], 0, c[1], c[0] + 3, 1, c[1] + 3, T_FRAME, BRASS, 1f)); l.add(p(c[0], 15, c[1], c[0] + 3, 16, c[1] + 3, T_FRAME, BRASS, 1.1f)); }   /* brass corner caps */
        l.add(p(2, 2, 0.6f, 14, 14, 1.4f, T_PANEL, rune, 0.95f)); l.add(p(2, 2, 14.6f, 14, 14, 15.4f, T_PANEL, rune, 0.95f));   /* rune panels, lit from within */
        l.add(p(0.6f, 2, 2, 1.4f, 14, 14, T_PANEL, rune, 0.88f)); l.add(p(14.6f, 2, 2, 15.4f, 14, 14, T_PANEL, rune, 0.88f));
        l.add(p(5, 5, 5, 11, 11, 11, T_RUNE, rune, 1.5f));   /* the glowing core */
        l.add(p(6.5f, 16, 6.5f, 9.5f, 16.6f, 9.5f, T_RUNE, rune, 1.3f));   /* a gem set in the lid */
        l.add(p(7, 7, -0.6f, 9, 9, 0.6f, T_RUNE, rune, 1.4f)); l.add(p(5.5f, 7.5f, -0.4f, 7, 8.5f, 0.6f, T_RUNE, rune, 1.2f)); l.add(p(9, 7.5f, -0.4f, 10.5f, 8.5f, 0.6f, T_RUNE, rune, 1.2f));   /* the arrow out of the front */
        return MarshintineCozy.turn(l, meta & 3);
    }
    public static int[] face(int tile, int S) {
        int[] t = new int[S * S];
        for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
            float u = (x + 0.5f) / S, v = (y + 0.5f) / S;
            t[y * S + x] = switch (tile) {
                case T_FRAME -> { int c = mul(0xFFFFFFFF, 0.78f + fbm(u, v, 6, 6, 9971, 3) * 0.2f); if (x == 0 || y == 0) c = mul(c, 1.12f); if (x == S - 1 || y == S - 1) c = mul(c, 0.8f); yield c; }
                case T_PANEL -> {   /* knotwork runes: two crossing bands in a ring, bright on dark */
                    float cx = u - 0.5f, cy = v - 0.5f, rr = (float) Math.sqrt(cx * cx + cy * cy);
                    boolean ring = Math.abs(rr - 0.40f) < 0.035f, knot = false;   /* a ring round a three-looped knot */
                    for (int a = 0; a < 3; a++) { double an = -Math.PI / 2 + a * Math.PI * 2 / 3; float kx = cx - (float) Math.cos(an) * 0.13f, ky = cy - (float) Math.sin(an) * 0.13f; if (Math.abs(Math.sqrt(kx * kx + ky * ky) - 0.17f) < 0.032f) knot = true; }
                    float k = ring || knot ? 1.15f : 0.32f + fbm(u, v, 4, 4, 9973, 2) * 0.1f;
                    yield mul(0xFFFFFFFF, k);
                }
                default -> { float cx = u - 0.5f, cy = v - 0.5f; float k = 1.25f - (float) Math.sqrt(cx * cx + cy * cy) * 0.9f + fbm(u, v, 3, 3, 9975, 2) * 0.1f; yield mul(0xFFFFFFFF, Math.min(1.3f, k)); }
            };
        }
        return t;
    }
    public static void paintTerrain(int[] sheet, int w, int cell) {
        for (int t = TILE_FIRST; t <= TILE_LAST; t++) { int[] at = MarshintineAtlasExt.tile(t); put(sheet, w, at[0] * cell, at[1] * cell, cell, face(t, cell)); }
    }
    public static int[] iconAt(int id, int S) { return MarshintineHome.iconFromParts(parts(id, 2), S, MarshintineCommandCores::face); }

    // ---- who may use them -----------------------------------------------------------------------------------------------
    /** Creative, and cheats allowed in this realm (not a Single Life realm, not cheats off). */
    public static boolean mayUse(boolean creative) { return creative && !MarshintineSingleLife.blocked("setblock"); }

    // ---- running ----------------------------------------------------------------------------------------------------------
    /** What a core asks the game to do. */
    public interface Runner {
        /** Runs one slash command (without the slash or with it); returns what it said. */
        String command(String cmd);
        /** Runs an RBIScript program; returns what it printed, or an error starting with "ERROR". */
        String script(String code, int x, int y, int z);
    }

    /** The commands in a core's text: blank lines and # notes dropped, backslash line ends joined, at most {@link #MAX_LINES_A_RUN}. */
    public static List<String> commands(String text) {
        List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder();
        for (String raw : text.split("\n", -1)) {
            String l = raw.strip();
            if (cur.length() == 0 && (l.isEmpty() || l.startsWith("#"))) continue;
            if (l.endsWith("\\")) { cur.append(l.substring(0, l.length() - 1).strip()).append(' '); continue; }
            cur.append(l);
            String c = cur.toString().strip(); cur.setLength(0);
            if (!c.isEmpty()) out.add(c.startsWith("/") ? c : "/" + c);
            if (out.size() >= MAX_LINES_A_RUN) break;
        }
        if (cur.length() > 0 && out.size() < MAX_LINES_A_RUN) out.add("/" + cur.toString().strip().replaceFirst("^/", ""));
        return out;
    }

    /** Places relative to the core: ~ ~1 ~-2 (each one the next of x, y, z within the command), and @here. */
    public static String relative(String cmd, int x, int y, int z) {
        String[] parts = cmd.split(" ", -1); int axis = 0; int[] base = {x, y, z};
        for (int i = 0; i < parts.length; i++) {
            String t = parts[i];
            if (t.equals("@here")) { parts[i] = x + " " + y + " " + z; continue; }
            if (t.startsWith("~")) {
                String n = t.substring(1);
                try { double off = n.isEmpty() ? 0 : Double.parseDouble(n); double v = base[axis % 3] + off; parts[i] = v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); axis++; }
                catch (NumberFormatException ignored) { }
            }
        }
        return String.join(" ", parts);
    }

    /** True if a command's answer reads as a failure. */
    public static boolean failed(String said) {
        if (said == null) return false;
        String s = said.toUpperCase(Locale.ROOT);
        return s.startsWith("UNKNOWN") || s.startsWith("INVALID") || s.startsWith("NO ") || s.startsWith("ERROR") || s.contains("CHEATS ARE OFF") || s.startsWith("THAT PLACE IS OUT");
    }

    /** Runs a core's text now; returns whether it succeeded, and stores what it said. */
    public static boolean run(Core c, int x, int y, int z, Runner r) {
        StringBuilder said = new StringBuilder(); boolean ok = true;
        if (c.script) {
            String o = r.script(c.text, x, y, z);
            said.append(o == null ? "" : o); ok = !failed(o);
        } else {
            List<String> cmds = commands(c.text);
            if (cmds.isEmpty()) { said.append("NOTHING TO RUN"); ok = false; }
            for (String cmd : cmds) {
                String o = r.command(relative(cmd, x, y, z));
                if (o != null && !o.isEmpty()) { if (said.length() > 0) said.append(" | "); said.append(o); }
                if (failed(o)) ok = false;
            }
        }
        c.output = said.length() > 400 ? said.substring(0, 400) + "..." : said.toString();
        c.lastOk = ok; c.runs++;
        return ok;
    }

    /** What the cores need of the world while ticking. */
    public interface World {
        int flat(int x, int y, int z);
        int meta(int x, int y, int z);
        boolean powered(int x, int y, int z);
        int[] here(String key);   /* the place a key names in this world, or null */
        String key(int x, int y, int z);
    }
    static int runsThisTick;

    /** One game tick (20 a second): rising power fires Command Cores, Looping Cores count down, chains follow. */
    public static void tick(World w, Runner r) {
        runsThisTick = 0;
        for (Map.Entry<String, Core> e : new ArrayList<>(CORES.entrySet())) {
            int[] at = w.here(e.getKey()); if (at == null) continue;
            int id = w.flat(at[0], at[1], at[2]);
            if (!owns(id)) continue;   /* the block is gone (or unloaded): its settings wait, as with every keyed block */
            Core c = e.getValue();
            boolean pow = c.always || w.powered(at[0], at[1], at[2]);
            if (id == CORE) {
                boolean fire = pow && !c.lastPower || (c.always && !c.ranOnLoad);
                c.lastPower = pow; if (c.always) c.ranOnLoad = true;
                if (fire) c.timer = Math.max(0, c.delay);
                if (c.timer >= 0 && c.timer-- == 0) fire(c, at, id, w, r);
            } else if (id == LOOPING) {
                if (!pow) { c.timer = -1; continue; }
                if (c.timer < 0) c.timer = 0;
                if (c.timer-- <= 0) { c.timer = Math.max(0, c.delay); fire(c, at, id, w, r); }
            } else if (id == LINKED && c.always && !c.ranOnLoad) { c.ranOnLoad = true; fire(c, at, id, w, r); }
        }
    }

    /** Runs a core, then every linked core the chain points into (up to {@link #MAX_CHAIN} links). */
    static void fire(Core c, int[] at, int id, World w, Runner r) {
        int x = at[0], y = at[1], z = at[2]; boolean ok = true; Set<String> seen = new HashSet<>();
        for (int link = 0; link <= MAX_CHAIN; link++) {
            if (runsThisTick++ >= MAX_RUNS_A_TICK) return;
            String k = w.key(x, y, z);
            if (!seen.add(k)) return;   /* a loop of linked cores runs each one once */
            Core cc = link == 0 ? c : CORES.get(k);
            if (cc == null) return;
            if (link > 0 && cc.conditional && !ok) return;
            ok = run(cc, x, y, z, r);
            int f = w.meta(x, y, z) & 3;   /* the arrow on its face: the way the chain runs */
            int nx = x + FX[f], nz = z + FZ[f];
            if (w.flat(nx, y, nz) != LINKED) return;
            x = nx; z = nz;
        }
    }
    /** The arrow points out of the model's front: facing 0 north (-z), 1 east (+x), 2 south (+z), 3 west (-x). */
    static final int[] FX = {0, 1, 0, -1}, FZ = {-1, 0, 1, 0};

    // ---- saving -----------------------------------------------------------------------------------------------------------
    static Path file;
    public static void open(Path realmFolder) {
        CORES.clear();
        file = realmFolder == null ? null : MarshintineRealmLayout.dataDir(realmFolder).resolve("cores.txt");
        if (file == null || !Files.isRegularFile(file)) return;
        try { for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) parseLine(l); }
        catch (Exception e) { System.err.println("[CORES] " + e); }
    }
    static void parseLine(String l) {
        String[] p = l.trim().split(" ");
        if (p.length < 7 || !p[0].equals("C")) return;
        try {
            Core c = new Core();
            c.script = p[2].equals("1"); c.conditional = p[3].equals("1"); c.always = p[4].equals("1");
            c.delay = Math.max(0, Math.min(20 * 60 * 60, Integer.parseInt(p[5])));
            String t = new String(Base64.getDecoder().decode(p[6]), StandardCharsets.UTF_8);
            c.text = t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t;
            CORES.put(p[1], c);
        } catch (RuntimeException ignored) { }   /* a damaged line is skipped, the rest still load */
    }
    public static List<String> lines() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Core> e : new TreeMap<>(CORES).entrySet()) {
            Core c = e.getValue();
            out.add("C " + e.getKey() + " " + (c.script ? 1 : 0) + " " + (c.conditional ? 1 : 0) + " " + (c.always ? 1 : 0) + " " + c.delay + " "
                    + Base64.getEncoder().encodeToString(c.text.getBytes(StandardCharsets.UTF_8)));
        }
        return out;
    }
    public static void save() {
        if (file == null) return;
        try { MarshintineRegionStorage.writeAtomic(file, lines()); } catch (Exception ex) { System.err.println("[CORES] " + ex); }
    }
    /** Broken (in creative): its settings go with it. */
    public static void broken(String key) { CORES.remove(key); }

    // ---- the editor -------------------------------------------------------------------------------------------------------
    /** The big editor: a scrolling, wrapping text area with a cursor, and the core's switches beside it. */
    public static final class Editor {
        public String key; public int kind; public Core core;
        public final StringBuilder text = new StringBuilder();
        public int cursor, scroll; public boolean closeRequested;
        public String delayField = "0"; public boolean editingDelay;
        public long clipboardWindow;

        public void begin(String key, int kind, long window) {
            this.key = key; this.kind = kind; this.core = get(key); clipboardWindow = window;
            text.setLength(0); text.append(core.text); cursor = text.length(); scroll = 0; closeRequested = false;
            delayField = String.valueOf(core.delay); editingDelay = false;
        }
        public void finish() {
            if (core == null) return;
            core.text = text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text.toString();
            try { core.delay = Math.max(0, Math.min(72000, Integer.parseInt(delayField.trim().isEmpty() ? "0" : delayField.trim()))); } catch (NumberFormatException e) { }
            core.timer = -1; core.ranOnLoad = false;
            save(); core = null; key = null; closeRequested = false;
        }
        public void typeChar(int cp) {
            if (cp < 32 || cp == 127) return;
            if (editingDelay) { if (Character.isDigit(cp) && delayField.length() < 6) delayField += (char) cp; return; }
            if (text.length() >= MAX_TEXT) return;
            text.insert(cursor, new String(Character.toChars(cp))); cursor += Character.charCount(cp);
        }
        public void key(int key, int action, boolean ctrl, boolean shift) {
            if (action != GLFW_PRESS && action != GLFW_REPEAT) return;
            if (editingDelay) {
                if (key == GLFW_KEY_BACKSPACE && !delayField.isEmpty()) delayField = delayField.substring(0, delayField.length() - 1);
                else if (key == GLFW_KEY_ENTER || key == GLFW_KEY_TAB) editingDelay = false;
                else if (key == GLFW_KEY_ESCAPE) closeRequested = true;
                return;
            }
            switch (key) {
                case GLFW_KEY_ESCAPE -> closeRequested = true;
                case GLFW_KEY_BACKSPACE -> { if (cursor > 0) { text.deleteCharAt(cursor - 1); cursor--; } }
                case GLFW_KEY_DELETE -> { if (cursor < text.length()) text.deleteCharAt(cursor); }
                case GLFW_KEY_ENTER, GLFW_KEY_KP_ENTER -> { if (text.length() < MAX_TEXT) { text.insert(cursor, '\n'); cursor++; } }
                case GLFW_KEY_TAB -> { if (text.length() + 2 <= MAX_TEXT) { text.insert(cursor, "  "); cursor += 2; } }
                case GLFW_KEY_LEFT -> cursor = Math.max(0, cursor - 1);
                case GLFW_KEY_RIGHT -> cursor = Math.min(text.length(), cursor + 1);
                case GLFW_KEY_HOME -> cursor = ctrl ? 0 : lineStart(cursor);
                case GLFW_KEY_END -> cursor = ctrl ? text.length() : lineEnd(cursor);
                case GLFW_KEY_UP -> cursor = moveLine(cursor, -1);
                case GLFW_KEY_DOWN -> cursor = moveLine(cursor, 1);
                case GLFW_KEY_PAGE_UP -> { for (int i = 0; i < 12; i++) cursor = moveLine(cursor, -1); }
                case GLFW_KEY_PAGE_DOWN -> { for (int i = 0; i < 12; i++) cursor = moveLine(cursor, 1); }
                case GLFW_KEY_V -> { if (ctrl) paste(clipboardWindow == 0 ? null : glfwGetClipboardString(clipboardWindow)); }
                case GLFW_KEY_C -> { if (ctrl && clipboardWindow != 0) glfwSetClipboardString(clipboardWindow, text); }
                case GLFW_KEY_X -> { if (ctrl && clipboardWindow != 0) { glfwSetClipboardString(clipboardWindow, text); text.setLength(0); cursor = 0; } }
                default -> { }
            }
        }
        public void paste(String s) {
            if (s == null || s.isEmpty()) return;
            s = s.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "  ");
            int room = MAX_TEXT - text.length(); if (room <= 0) return;
            if (s.length() > room) s = s.substring(0, room);
            text.insert(cursor, s); cursor += s.length();
        }
        int lineStart(int at) { int i = at; while (i > 0 && text.charAt(i - 1) != '\n') i--; return i; }
        int lineEnd(int at) { int i = at; while (i < text.length() && text.charAt(i) != '\n') i++; return i; }
        int moveLine(int at, int dir) {
            int col = at - lineStart(at);
            if (dir < 0) { int s = lineStart(at); if (s == 0) return 0; int ps = lineStart(s - 1); return Math.min(ps + col, s - 1); }
            int e = lineEnd(at); if (e >= text.length()) return text.length(); int ns = e + 1; return Math.min(ns + col, lineEnd(ns));
        }

        /** Layout, shared by drawing and clicking. */
        int[] box(int w, int h) { int x0 = 40, y0 = 78, x1 = w - 280, y1 = h - 96; return new int[]{x0, y0, Math.max(x0 + 200, x1), Math.max(y0 + 120, y1)}; }
        static final float SCALE = 1.5f, CW = 6 * SCALE, LH = 15;

        /** The text cut into display rows: {start, end} of each, wrapping long lines. */
        List<int[]> rows(int cols) {
            List<int[]> out = new ArrayList<>(); int s = 0;
            for (int i = 0; i <= text.length(); i++) {
                if (i == text.length() || text.charAt(i) == '\n') {
                    int a = s; do { int b = Math.min(i, a + cols); out.add(new int[]{a, b}); a = b; } while (a < i);
                    s = i + 1;
                }
            }
            return out;
        }

        public void render(BetaMenuSystem ui, int w, int h) {
            glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
            glColor4f(0.05f, 0.04f, 0.08f, 0.88f); glBegin(GL_QUADS); glVertex2f(0, 0); glVertex2f(w, 0); glVertex2f(w, h); glVertex2f(0, h); glEnd();
            float[] rc = runeColour(kind);
            ui.drawText(40, 24, kindName(kind) + (core != null && core.script ? "   RBISCRIPT" : "   COMMANDS"), 2.2f, rc[0], rc[1], rc[2]);
            ui.drawText(40, 54, text.length() + " / " + MAX_TEXT + " CHARACTERS" + (core != null && core.runs > 0 ? "   RAN " + core.runs + " TIMES" : ""), 1.2f, 0.72f, 0.65f, 0.77f);
            int[] b = box(w, h);
            frame(b[0], b[1], b[2] - b[0], b[3] - b[1], rc);
            int cols = Math.max(10, (int) ((b[2] - b[0] - 44) / CW)), visible = Math.max(1, (int) ((b[3] - b[1] - 12) / LH));
            List<int[]> rows = rows(cols);
            int curRow = 0; for (int i = 0; i < rows.size(); i++) { int[] rr = rows.get(i); if (rr[0] <= cursor && (cursor < rr[1] || cursor == rr[1] && (i + 1 >= rows.size() || rows.get(i + 1)[0] != cursor))) { curRow = i; break; } }
            if (curRow < scroll) scroll = curRow; if (curRow >= scroll + visible) scroll = curRow - visible + 1;
            int lineNo = 1; for (int i = 0; i < Math.min(scroll, rows.size()); i++) if (rows.get(i)[1] < text.length() && text.charAt(rows.get(i)[1]) == '\n') lineNo++;
            for (int i = scroll; i < Math.min(rows.size(), scroll + visible); i++) {
                int[] r = rows.get(i); int y = b[1] + 8 + (i - scroll) * (int) LH;
                boolean startsLine = i == 0 || (rows.get(i - 1)[1] < text.length() && text.charAt(rows.get(i - 1)[1]) == '\n');
                if (startsLine) ui.drawText(b[0] + 4, y + 2, String.format("%3d", lineNo), 1.0f, 0.45f, 0.42f, 0.52f);
                String row = text.substring(r[0], r[1]);
                boolean note = !core.script && row.stripLeading().startsWith("#") || core.script && row.stripLeading().startsWith("//");
                drawCode(ui, b[0] + 34, y, row, note);
                if (cursor >= r[0] && cursor <= r[1] && i == curRow && !editingDelay && (System.currentTimeMillis() / 500) % 2 == 0) {
                    float cx = b[0] + 34 + (cursor - r[0]) * CW;
                    glDisable(GL_TEXTURE_2D); glColor4f(rc[0], rc[1], rc[2], 1f); glBegin(GL_QUADS); glVertex2f(cx, y - 1); glVertex2f(cx + 2, y - 1); glVertex2f(cx + 2, y + 11); glVertex2f(cx, y + 11); glEnd();
                }
                if (r[1] < text.length() && text.charAt(r[1]) == '\n') lineNo++;
            }
            if (rows.size() > visible) {   /* a scroll bar */
                float frac = visible / (float) rows.size(), top = scroll / (float) rows.size();
                int sx = b[2] - 8, sh = b[3] - b[1] - 8;
                glColor4f(rc[0], rc[1], rc[2], 0.6f); glBegin(GL_QUADS); glVertex2f(sx, b[1] + 4 + top * sh); glVertex2f(sx + 4, b[1] + 4 + top * sh); glVertex2f(sx + 4, b[1] + 4 + (top + frac) * sh); glVertex2f(sx, b[1] + 4 + (top + frac) * sh); glEnd();
            }
            /* the switches */
            int px = b[2] + 20, bw = 230, y = b[1];
            for (String[] bt : buttons()) { ui.drawButton(px, y, bw, 30, bt[0], true); y += 38; }
            ui.drawText(px, y + 4, "DELAY (TICKS, 20 A SECOND):", 1.1f, 0.72f, 0.65f, 0.77f);
            frame(px, y + 20, bw, 28, editingDelay ? rc : new float[]{0.5f, 0.45f, 0.55f});
            ui.drawText(px + 8, y + 28, delayField + (editingDelay && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), 1.5f, 0.99f, 0.97f, 0.98f);
            ui.drawButton(px, h - 86, bw, 34, "DONE", true);
            /* the last result, and a short help line */
            String out = core == null || core.output.isEmpty() ? "NOT RUN YET" : (core.lastOk ? "OK: " : "FAILED: ") + core.output;
            ui.drawText(40, h - 82, out.length() > 110 ? out.substring(0, 110) + "..." : out, 1.2f, core != null && !core.lastOk ? 0.96f : 0.62f, core != null && !core.lastOk ? 0.45f : 0.92f, 0.52f);
            ui.drawText(40, h - 60, core != null && core.script ? "RBISCRIPT: CORE_X, CORE_Y, CORE_Z AND GAME ARE READY. PRINT() SHOWS UP ABOVE." : "ONE COMMAND A LINE. ~ ~1 ~-2 ARE PLACES NEAR THE CORE, @HERE IS THE CORE. END A LINE WITH \\ TO CARRY ON. # FOR NOTES.", 1.05f, 0.72f, 0.65f, 0.77f);
            ui.drawText(40, h - 42, "CTRL+V PASTE, CTRL+C COPY ALL, CTRL+X CUT ALL, ARROWS, HOME, END, PAGE UP AND DOWN, ESC OR DONE TO SAVE", 1.05f, 0.55f, 0.52f, 0.62f);
        }
        String[][] buttons() {
            Core c = core == null ? new Core() : core;
            return new String[][]{{"MODE: " + (c.script ? "RBISCRIPT" : "COMMANDS"), "mode"}, {"POWER: " + (c.always ? "ALWAYS ON" : "MARSHDUST"), "power"},
                    {kind == LINKED ? (c.conditional ? "IF THE LAST WORKED" : "RUN EVERY TIME") : "(CHAIN: LINKED CORES)", "cond"}, {"RUN NOW", "run"}, {"CLEAR TEXT", "clear"}};
        }
        /** Returns "run" when RUN NOW was pressed (the game runs it), else null. */
        public String click(double mx, double my, int w, int h) {
            int[] b = box(w, h); int px = b[2] + 20, bw = 230, y = b[1];
            if (mx >= px && mx < px + bw && my >= h - 86 && my < h - 52) { closeRequested = true; return null; }
            for (String[] bt : buttons()) {
                if (mx >= px && mx < px + bw && my >= y && my < y + 30) {
                    switch (bt[1]) {
                        case "mode" -> core.script = !core.script;
                        case "power" -> core.always = !core.always;
                        case "cond" -> { if (kind == LINKED) core.conditional = !core.conditional; }
                        case "clear" -> { text.setLength(0); cursor = 0; scroll = 0; }
                        case "run" -> { core.text = text.toString(); return "run"; }
                        default -> { }
                    }
                    editingDelay = false; return null;
                }
                y += 38;
            }
            if (mx >= px && mx < px + bw && my >= y + 20 && my < y + 48) { editingDelay = true; return null; }
            editingDelay = false;
            if (mx >= b[0] && mx < b[2] && my >= b[1] && my < b[3]) {   /* click in the text: put the cursor there */
                int cols = Math.max(10, (int) ((b[2] - b[0] - 44) / CW));
                List<int[]> rows = rows(cols);
                int ri = scroll + (int) ((my - b[1] - 8) / LH);
                if (ri >= 0 && ri < rows.size()) { int[] r = rows.get(ri); cursor = Math.max(r[0], Math.min(r[1], r[0] + (int) Math.round((mx - b[0] - 34) / CW))); }
                else if (ri >= rows.size()) cursor = text.length();
            }
            return null;
        }
        public void scroll(double dy) { scroll = Math.max(0, scroll - (int) Math.signum(dy) * 3); }
    }

    /** Code text: capitals full height, small letters drawn smaller so case still shows; notes dimmed, strings warm. */
    static void drawCode(BetaMenuSystem ui, int x, int y, String s, boolean note) {
        boolean str = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"') str = !str;
            float r = note ? 0.5f : str || ch == '"' ? 0.98f : ch == '/' && i == 0 ? 0.96f : 0.92f, g = note ? 0.5f : str || ch == '"' ? 0.82f : ch == '/' && i == 0 ? 0.55f : 0.92f, bl = note ? 0.56f : str || ch == '"' ? 0.45f : ch == '/' && i == 0 ? 0.80f : 0.96f;
            if (Character.isLowerCase(ch)) ui.drawText((int) (x + i * Editor.CW + 1), y + 2, String.valueOf(ch), Editor.SCALE * 0.8f, r, g, bl);
            else ui.drawText((int) (x + i * Editor.CW), y, String.valueOf(ch), Editor.SCALE, r, g, bl);
        }
    }
    static void frame(int x, int y, int w, int h, float[] c) {
        glDisable(GL_TEXTURE_2D);
        glColor4f(0.08f, 0.06f, 0.11f, 0.95f); glBegin(GL_QUADS); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
        glColor3f(c[0], c[1], c[2]); glLineWidth(1.5f);
        glBegin(GL_LINE_LOOP); glVertex2f(x, y); glVertex2f(x + w, y); glVertex2f(x + w, y + h); glVertex2f(x, y + h); glEnd();
    }
}
