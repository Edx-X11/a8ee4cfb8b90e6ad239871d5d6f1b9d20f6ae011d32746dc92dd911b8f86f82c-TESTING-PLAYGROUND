package xyz.etworks.marshintine;

import xyz.etworks.rbiscript.lang.Parser;
import xyz.etworks.rbiscript.lang.Source;
import xyz.etworks.rbiscript.runtime.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * The game's RBIScript host (v0.1.4): runs {@code data/*.rbis}, {@code data/RBI_loot_tables/*.rbis} and
 * {@code scripts/*.rbis} on the real RBIScript engine ({@code rbis.jar}).
 *
 * <p>Scripts see one global, {@code game}, a sandboxed module. They cannot read or write files, run programs, open
 * network connections, read the environment or call native code: every file runs under an empty capability set.
 * Data files register content ({@code game.register_blocks([...])}, {@code game.loot_table(...)},
 * {@code game.biome(...)}, ...). Behaviour scripts use RBIScript's own {@code script} blocks with
 * {@code on event(:block_broken, info)} handlers and reactive {@code rule} blocks over the world-state globals
 * {@code biome}, {@code time_of_day}, {@code weather}, {@code player_y}, {@code day} and (v0.1.5) {@code hunger}.</p>
 *
 * <p>{@code /reload} first validates every file with RBIScript's checker ({@code rbis check}); if any file has an
 * error nothing changes and the errors are shown in chat. Otherwise the files are loaded into a fresh interpreter and
 * the new blocks, loot tables, structures and biomes replace the old ones.</p>
 */
public final class MarshintineRbisHost {
    private MarshintineRbisHost() {}

    /** What scripts can do to the running game. The game installs one; tests can install a fake. */
    public interface World {
        void chat(String msg);
        void give(int itemId, int count);
        void drop(int itemId, int count, double x, double y, double z);
        int getBlock(int x, int y, int z);
        void setBlock(int x, int y, int z, int id);
        double[] playerPos();
        long ticks();
        String weather();
        String biomeAt(int x, int z);
        void sound(String name);
    }

    public static final class Diagnostic {
        public final String file; public final int line; public final String message;
        Diagnostic(String file, int line, String message) { this.file = file; this.line = line; this.message = message; }
        @Override public String toString() { return file + (line > 0 ? ":" + line : "") + ": " + message; }
    }

    public static final class Result {
        public final List<Diagnostic> diagnostics = new ArrayList<>();
        public final List<String> problems = new ArrayList<>();   // content problems (unknown ids, ...)
        public int files, blocks, items, biomes, structures, lootTables, scripts;
        public boolean applied;
        public boolean ok() { return diagnostics.isEmpty(); }
        public String summary() {
            return files + " FILES: " + blocks + " BLOCKS, " + items + " ITEMS, " + biomes + " BIOMES, " + structures
                    + " STRUCTURES, " + lootTables + " LOOT TABLES, " + scripts + " SCRIPT FILES";
        }
    }

    /** Kinds a data file can register through {@code game.<kind>(id, {...})}. */
    /** Set by the game: sends a line to the chat mesh from a script (v0.1.8). */
    public static volatile java.util.function.BiFunction<String, String, Boolean> IRC_SEND;

    public static final String[] KINDS = {"biome", "structure", "worldgen", "ore", "achievement", "recipe", "trades", "tool_tier",
            "harvest", "feature", "atmosphere", "classic_feel", "mob", "quest", "poi", "item_def", "network",
            "particle", "particle_effect", "light_source"};   /* v0.1.147 data-driven particle styles and effects (data/marshintine_particles.rbis) */

    private static volatile Interpreter in;
    private static volatile World world;
    private static volatile Path root = Paths.get("");
    private static volatile Result last = new Result();
    /** kind -> id -> data (plain Java maps, lists, strings, numbers, booleans). */
    private static volatile Map<String, Map<String, Map<String, Object>>> registry = new LinkedHashMap<>();
    private static volatile List<Map<String, Object>> blockEntries = List.of(), itemEntries = List.of(), lootEntries = List.of();
    private static final Map<String, Object> STORE = new LinkedHashMap<>();
    private static final Map<String, Integer> QUEST_PROGRESS = new LinkedHashMap<>();
    private static final Set<String> QUEST_DONE = new LinkedHashSet<>();
    private static final Map<String, Object> STATE = new LinkedHashMap<>();
    private static final Set<String> REPORTED = new HashSet<>();
    private static int eventErrors = 0;

    private static final Caps.Set SANDBOX = new Caps.Set(List.of(), List.of(), List.of(), List.of(), List.of(), false, "game");

    // ------------------------------------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------------------------------------

    public static void setWorld(World w) { world = w; }
    public static Result lastResult() { return last; }
    public static Path root() { return root; }

    /** Every .rbis file the host runs, in load order: blocks and items first, then data, loot tables, scripts. */
    public static List<Path> files(Path rootDir) {
        List<Path> data = new ArrayList<>(), loot = new ArrayList<>(), scripts = new ArrayList<>();
        list(rootDir.resolve("data"), data, false);
        list(rootDir.resolve("data").resolve("RBI_loot_tables"), loot, true);
        list(rootDir.resolve("scripts"), scripts, true);
        data.sort(Comparator.comparing((Path p) -> {
            String n = p.getFileName().toString();
            return n.equals("marshintine_blocks.rbis") ? "0" : n.equals("marshintine_items.rbis") ? "1" : "2" + n;
        }));
        loot.sort(Comparator.naturalOrder()); scripts.sort(Comparator.naturalOrder());
        // mounted .rbicrate mods (v0.1.6) load after the base files of the same kind
        data.addAll(MarshintineModCrates.files("data")); loot.addAll(MarshintineModCrates.files("loot")); scripts.addAll(MarshintineModCrates.files("scripts"));
        // v0.1.168: the open world's (or the server's) data packs load last, so they can replace or add to anything
        data.addAll(MarshintineDataPacks.files("data")); loot.addAll(MarshintineDataPacks.files("loot")); scripts.addAll(MarshintineDataPacks.files("scripts"));
        List<Path> all = new ArrayList<>(data); all.addAll(loot); all.addAll(scripts);
        return all;
    }

    private static void list(Path dir, List<Path> out, boolean recursive) {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> s = recursive ? Files.walk(dir) : Files.list(dir)) {
            s.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".rbis")).forEach(out::add);
        } catch (Exception ignored) { }
    }

    /** Startup load: files with errors are reported and skipped, the rest still load. */
    public static synchronized Result loadAll(Path rootDir) {
        root = rootDir;
        Result r = new Result();
        r.problems.addAll(MarshintineModCrates.mountAll(rootDir));
        List<Path> files = files(rootDir);
        Map<Path, List<Diagnostic>> bad = checkFiles(files, rootDir);
        for (List<Diagnostic> d : bad.values()) r.diagnostics.addAll(d);
        List<Path> good = new ArrayList<>(files);
        good.removeAll(bad.keySet());
        run(good, rootDir, r);
        apply(r);
        last = r;
        log(r);
        return r;
    }

    /** {@code /reload}: validate everything first; only an error-free set replaces the running content. */
    public static synchronized Result reload() {
        Result r = new Result();
        r.problems.addAll(MarshintineModCrates.mountAll(root));
        List<Path> files = files(root);
        Map<Path, List<Diagnostic>> bad = checkFiles(files, root);
        for (List<Diagnostic> d : bad.values()) r.diagnostics.addAll(d);
        if (!r.diagnostics.isEmpty()) { r.files = files.size(); last = r; log(r); return r; }
        Interpreter before = in;
        Map<String, Map<String, Map<String, Object>>> regBefore = registry;
        List<Map<String, Object>> b0 = blockEntries, i0 = itemEntries, l0 = lootEntries;
        run(files, root, r);
        if (!r.diagnostics.isEmpty()) {   // a runtime error while loading: keep the previous content
            in = before; registry = regBefore; blockEntries = b0; itemEntries = i0; lootEntries = l0;
            last = r; log(r); return r;
        }
        if (before != null && before != in) try { before.shutdown(); } catch (Throwable ignored) { }
        apply(r);
        last = r;
        log(r);
        fire("world_loaded", Map.of("reload", true));
        return r;
    }

    private static void run(List<Path> files, Path rootDir, Result r) {
        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        Interpreter fresh = new Interpreter(new PrintStream(outBuf, true, StandardCharsets.UTF_8), new PrintStream(outBuf, true, StandardCharsets.UTF_8), false);
        Map<String, Map<String, Map<String, Object>>> reg = new LinkedHashMap<>();
        List<Map<String, Object>> blocks = new ArrayList<>(), items = new ArrayList<>(), loot = new ArrayList<>();
        fresh.globals.define("game", gameModule(reg, blocks, items, loot));
        // World-state globals that rules can watch
        fresh.globals.define("biome", STATE.getOrDefault("biome", "none"), true);
        fresh.globals.define("time_of_day", STATE.getOrDefault("time_of_day", "day"), true);
        fresh.globals.define("weather", STATE.getOrDefault("weather", "clear"), true);
        fresh.globals.define("player_y", STATE.getOrDefault("player_y", 64L), true);
        fresh.globals.define("day", STATE.getOrDefault("day", 0L), true);
        fresh.globals.define("hunger", STATE.getOrDefault("hunger", 20L), true);
        Interpreter prev = in;
        in = fresh;
        for (Path p : files) {
            String rel = rel(rootDir, p);
            try {
                String text = Files.readString(p, StandardCharsets.UTF_8);
                Source src = new Source(rel, p, text);
                Caps.with(List.of(SANDBOX), () -> fresh.runProgram(src));
                r.files++;
                if (rel.startsWith("scripts")) r.scripts++;
            } catch (xyz.etworks.rbiscript.lang.SyntaxError e) {
                r.diagnostics.add(new Diagnostic(rel, e.line, "SyntaxError: " + e.getMessage()));
            } catch (RbisException e) {
                r.diagnostics.add(new Diagnostic(rel, e.error.line, e.error.kind + ": " + e.error.message));
            } catch (Throwable t) {
                r.diagnostics.add(new Diagnostic(rel, 0, t.getClass().getSimpleName() + ": " + t.getMessage()));
            }
        }
        String printed = outBuf.toString(StandardCharsets.UTF_8).trim();
        if (!printed.isEmpty()) for (String line : printed.split("\\R")) RbiContentLoader.log("RBIS", line);
        if (!r.diagnostics.isEmpty() && prev != null) { in = prev; return; }
        registry = reg; blockEntries = blocks; itemEntries = items; lootEntries = loot;
        r.blocks = blocks.size(); r.items = items.size();
        r.biomes = reg.getOrDefault("biome", Map.of()).size();
        r.structures = reg.getOrDefault("structure", Map.of()).size();
        r.lootTables = loot.size();
    }

    /** Pushes the loaded content into the game systems. */
    private static void apply(Result r) {
        r.problems.addAll(MarshintineBlockData.apply(blockEntries));
        MarshintineMeshBuilder.applyRenderPasses();
        r.problems.addAll(applyItems(itemEntries));
        r.problems.addAll(MarshintineLootEngine.applyScriptTables(lootEntries));
        MarshintineStructureRules.apply(registry.getOrDefault("structure", Map.of()), r.problems);
        MarshintineKiln.apply(registry.getOrDefault("recipe", Map.of()), r.problems);   // v0.1.5 data-driven Rose Kiln
        MarshintineBiomeConfig.apply(registry.getOrDefault("biome", Map.of()), r.problems);
        MarshintineMobTuning.apply(registry.getOrDefault("mob", Map.of()), r.problems);
        r.applied = true;
    }

    /** Called when the loot engine resets (a world closed): data tables come back on top of the built-ins. */
    static void reapplyLoot() {
        if (!lootEntries.isEmpty()) MarshintineLootEngine.applyScriptTables(lootEntries);
    }

    /**
     * Item entries check that each id/key pair matches the registry; since v0.1.5 their {@code food} and
     * {@code saturation} numbers set the hunger values (other item stats still live in Java).
     */
    private static List<String> applyItems(List<Map<String, Object>> items) {
        List<String> problems = new ArrayList<>();
        MarshintineFood.reset();
        MarshintineItemRegistry.clearDynamic();   // v0.1.17: dynamic items are registered again below (their ids are kept)
        for (Map<String, Object> e : items) {
            Object id = e.get("id");
            if (!(id instanceof Number n)) {
                // v0.1.17: an item named "namespace:thing" without an id gets a dynamic id (no limit on how many)
                String key = e.get("key") == null ? "" : String.valueOf(e.get("key"));
                if (key.indexOf(':') <= 0 || key.startsWith("marshintine:")) { problems.add("item entry without numeric id: " + e.get("key") + " (new items need a namespaced key such as mymod:thing)"); continue; }
                int did = MarshintineItemRegistry.registerDynamic(key, e.get("name") == null ? null : String.valueOf(e.get("name")), (int) MarshintineBlockData.num(e.get("max_stack"), 64),
                        (float) MarshintineBlockData.num(e.get("food"), 0), (int) MarshintineBlockData.num(e.get("fuel"), 0), e.get("creative") == null ? null : String.valueOf(e.get("creative")));
                int rgb = e.get("color") instanceof Number cn ? cn.intValue() : -1;
                MarshintineIconPages.paint(did, null, rgb, key);
                Object food = e.get("food"), sat = e.get("saturation");
                if (food instanceof Number || sat instanceof Number) MarshintineFood.set(did, food instanceof Number fn ? fn : null, sat instanceof Number sn ? sn : null);
                continue;
            }
            MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.get(n.intValue());
            if (d == null) { problems.add("item id " + n + " is not in the registry"); continue; }
            Object k = e.get("key");
            if (k != null && !d.key.equals(String.valueOf(k))) problems.add("item " + n + ": key '" + k + "' does not match '" + d.key + "'");
            Object food = e.get("food"), sat = e.get("saturation");
            if (food instanceof Number || sat instanceof Number)
                MarshintineFood.set(n.intValue(), food instanceof Number fn ? fn : null, sat instanceof Number sn ? sn : null);
        }
        return problems;
    }

    private static void log(Result r) {
        RbiContentLoader.log("RBIS", (r.ok() ? "Loaded " : "Problems in ") + r.summary().toLowerCase(Locale.ROOT));
        for (Diagnostic d : r.diagnostics) RbiContentLoader.log("RBIS", "ERROR " + d);
        for (String p : r.problems) RbiContentLoader.log("RBIS", "WARN " + p);
    }

    private static String rel(Path rootDir, Path p) {
        try { return rootDir.toAbsolutePath().normalize().relativize(p.toAbsolutePath().normalize()).toString().replace('\\', '/'); }
        catch (Exception e) { return p.getFileName().toString(); }
    }

    // ------------------------------------------------------------------------------------------------
    // Validation (rbis check)
    // ------------------------------------------------------------------------------------------------

    /** Files that fail RBIScript's checker, with their diagnostics. */
    public static Map<Path, List<Diagnostic>> checkFiles(List<Path> files, Path rootDir) {
        Map<Path, List<Diagnostic>> bad = new LinkedHashMap<>();
        for (Path p : files) {
            List<Diagnostic> d = checkOne(p, rel(rootDir, p));
            if (!d.isEmpty()) bad.put(p, d);
        }
        return bad;
    }

    /** Runs {@code rbis check} on one file (RBIScript's own checker), falling back to the parser alone. */
    public static List<Diagnostic> checkOne(Path p, String name) {
        List<Diagnostic> out = new ArrayList<>();
        String text;
        try { text = Files.readString(p, StandardCharsets.UTF_8); }
        catch (Exception e) { out.add(new Diagnostic(name, 0, "cannot read: " + e.getMessage())); return out; }
        try { Parser.parse(new Source(name, p, text)); }
        catch (xyz.etworks.rbiscript.lang.SyntaxError e) {
            out.add(new Diagnostic(name, e.line, "SyntaxError: " + e.getMessage() + (e.hint != null && !e.hint.isEmpty() ? " (" + e.hint + ")" : "")));
            return out;
        }
        catch (RbisException e) { out.add(new Diagnostic(name, e.error.line, e.error.kind + ": " + e.error.message)); return out; }
        catch (Throwable t) { out.add(new Diagnostic(name, 0, t.getMessage())); return out; }
        int errors = rbisCheck(p);
        if (errors > 0) out.add(new Diagnostic(name, 0, "rbis check reported " + errors + " problem(s)"));
        return out;
    }

    /** Number of problems {@code rbis check FILE} reports, or 0 when the checker cannot be reached. */
    static int rbisCheck(Path p) {
        try {
            var m = xyz.etworks.rbiscript.Main.class.getDeclaredMethod("check", List.class, PrintStream.class, PrintStream.class, boolean.class);
            m.setAccessible(true);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(bo, true, StandardCharsets.UTF_8);
            Object rc = Caps.with(List.of(new Caps.Set(List.of(p.toAbsolutePath().getParent()), List.of(), List.of(), List.of(), List.of(), false, "check")),
                    () -> { try { return m.invoke(null, List.of(p.toString()), ps, ps, false); } catch (Exception e) { return 0; } });
            return rc instanceof Integer i ? i : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    // ------------------------------------------------------------------------------------------------
    // Events and rules
    // ------------------------------------------------------------------------------------------------

    /** Sends an event to every script subscribed with {@code on event(:name, info)}. Returns handlers reached. */
    public static long fire(String event, Map<String, Object> data) {
        Interpreter i = in;
        if (i == null) return 0;
        RTable t = toTable(data);
        try {
            Long n = Caps.with(List.of(SANDBOX), () -> i.events.send(event, List.of(t)));
            return n == null ? 0 : n;
        } catch (RbisException e) {
            scriptError(event, e.error.sourceName, e.error.line, e.error.kind + ": " + e.error.message);
        } catch (Throwable t2) {
            scriptError(event, "?", 0, String.valueOf(t2.getMessage()));
        }
        return 0;
    }

    /**
     * v0.1.197 Command Cores: runs a short RBIScript program in the loaded game (with {@code game} and the world globals),
     * inside the same sandbox as data files, with core_x, core_y and core_z set. Returns what it printed, or a line
     * starting with "ERROR". It runs on a helper thread while the game waits; a program still running after
     * {@code timeoutMs} is reported and left behind (and cores stop running scripts until /reload makes a fresh engine).
     */
    public static volatile boolean snippetsJammed;
    public static synchronized String runSnippet(String name, String code, long x, long y, long z, long timeoutMs) {
        Interpreter i = in;
        if (i == null) return "ERROR: THE SCRIPT ENGINE ISN'T LOADED";
        if (snippetsJammed) return "ERROR: A CORE SCRIPT RAN FOREVER. USE /RELOAD TO START THE ENGINE AGAIN";
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(buf, true, StandardCharsets.UTF_8), oldOut = i.out, oldErr = i.err;
        String[] err = new String[1];
        Thread t = new Thread(() -> {
            try {
                i.globals.define("core_x", x, true); i.globals.define("core_y", y, true); i.globals.define("core_z", z, true);
                Source src = new Source(name, Paths.get("cores", name + ".rbis"), code);
                Caps.with(List.of(SANDBOX), () -> i.runProgram(src));
            } catch (xyz.etworks.rbiscript.lang.SyntaxError e) { err[0] = "ERROR: LINE " + e.line + ": " + e.getMessage();
            } catch (RbisException e) { err[0] = "ERROR: LINE " + e.error.line + ": " + e.error.kind + ": " + e.error.message;
            } catch (Throwable e) { err[0] = "ERROR: " + e.getClass().getSimpleName() + ": " + e.getMessage(); }
        }, "core-script");
        t.setDaemon(true);
        i.out = ps; i.err = ps;
        try {
            t.start(); t.join(Math.max(10, timeoutMs));
            if (t.isAlive()) { snippetsJammed = true; t.interrupt(); return "ERROR: THE SCRIPT TOOK LONGER THAN " + timeoutMs + " MS (AN ENDLESS LOOP?)"; }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); return "ERROR: INTERRUPTED"; }
        finally { if (!t.isAlive()) { i.out = oldOut; i.err = oldErr; } }
        String printed = buf.toString(StandardCharsets.UTF_8).trim().replaceAll("\\R", " | ");
        if (err[0] != null) return err[0] + (printed.isEmpty() ? "" : " | " + printed);
        return printed.isEmpty() ? "DONE" : printed;
    }

    /** Updates a world-state global; rules that read it re-run when the value changed. */
    public static void setState(String name, Object value) {
        Object v = value instanceof Integer n ? (Object) n.longValue() : value;
        if (Objects.equals(STATE.get(name), v)) return;
        STATE.put(name, v);
        Interpreter i = in;
        if (i == null) return;
        try {
            Caps.with(List.of(SANDBOX), () -> { i.setVariable(name, v, i.globals); i.rules.changed(i, name); return null; });
        } catch (RbisException e) {
            scriptError("rule:" + name, e.error.sourceName, e.error.line, e.error.kind + ": " + e.error.message);
        } catch (Throwable ignored) { }
    }

    private static void scriptError(String where, String file, int line, String msg) {
        eventErrors++;
        String key = where + "|" + file + "|" + line;
        RbiContentLoader.log("RBIS", "script error in " + file + ":" + line + " (" + where + "): " + msg);
        if (REPORTED.add(key) && world != null) world.chat("SCRIPT ERROR " + file + ":" + line);
    }

    public static int eventErrors() { return eventErrors; }

    // ------------------------------------------------------------------------------------------------
    // Registry queries for Java systems
    // ------------------------------------------------------------------------------------------------

    public static Map<String, Map<String, Object>> entries(String kind) { return registry.getOrDefault(kind, Map.of()); }
    /** Every id registered under any kind (for reference checks). */
    public static Set<String> allIds() {
        Set<String> s = new HashSet<>();
        for (Map<String, Map<String, Object>> m : registry.values()) s.addAll(m.keySet());
        return s;
    }
    public static Map<String, Object> entry(String kind, String id) { return entries(kind).get(ns(id)); }
    public static List<Map<String, Object>> blocks() { return blockEntries; }
    public static List<Map<String, Object>> items() { return itemEntries; }
    public static List<Map<String, Object>> lootTables() { return lootEntries; }
    public static int questProgress(String id) { return QUEST_PROGRESS.getOrDefault(ns(id), 0); }
    public static boolean questDone(String id) { return QUEST_DONE.contains(ns(id)); }

    /** Older RBIScript names for registry keys (structures and data files may use either). */
    public static String alias(String key) { return MarshintineScripting.alias(key); }

    /** Registry id for "key", "marshintine:key" or a number; -1 when unknown. */
    /** A number argument that may be left out (v0.1.17). */
    static double optNum(xyz.etworks.rbiscript.runtime.CallArgs ca, int i, double d) { return i < ca.size() && ca.get(i) instanceof Number n ? n.doubleValue() : d; }

    public static int idOf(Object o) {
        if (o instanceof Number n) return MarshintineItemRegistry.get(n.intValue()) != null || n.intValue() == 0 ? n.intValue() : -1;
        if (o == null) return -1;
        String k = String.valueOf(o);
        if (k.startsWith(":")) k = k.substring(1);
        if (k.startsWith("marshintine:")) k = k.substring(12);
        if (k.equals("air")) return 0;
        MarshintineItemRegistry.ItemDef d = MarshintineItemRegistry.byKey(alias(k));
        if (d == null && k.indexOf(':') > 0) d = MarshintineItemRegistry.byKey(k.toLowerCase(Locale.ROOT));   // v0.1.17: mod items by namespaced name
        return d == null ? -1 : d.id;
    }

    // ------------------------------------------------------------------------------------------------
    // Persistent script state (quests and game.store_*), saved with the world
    // ------------------------------------------------------------------------------------------------

    public static synchronized void loadState(Path file) {
        STORE.clear(); QUEST_PROGRESS.clear(); QUEST_DONE.clear();
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                int eq = line.indexOf('=');
                if (line.startsWith("#") || eq < 0) continue;
                String k = line.substring(0, eq), v = line.substring(eq + 1);
                if (k.startsWith("quest.")) {   // v0.1.22 audit: one bad number no longer throws away the rest of the saved state
                    try { QUEST_PROGRESS.put(k.substring(6), Integer.parseInt(v.trim())); } catch (NumberFormatException bad) { RbiContentLoader.log("RBIS", "skipped quest line: " + line); }
                }
                else if (k.startsWith("done.")) QUEST_DONE.add(k.substring(5));
                else if (k.startsWith("store.")) STORE.put(k.substring(6), parseValue(v));
            }
        } catch (Exception e) { RbiContentLoader.log("RBIS", "script state unreadable: " + e.getMessage()); }
    }

    public static synchronized void saveState(Path file) {
        if (file == null) return;
        StringBuilder sb = new StringBuilder("# Marshintine script state (quests and game.store_set values)\n");
        QUEST_PROGRESS.forEach((k, v) -> sb.append("quest.").append(k).append('=').append(v).append('\n'));
        QUEST_DONE.forEach(k -> sb.append("done.").append(k).append("=1\n"));
        STORE.forEach((k, v) -> sb.append("store.").append(k).append('=').append(v instanceof String s ? "\"" + s.replace("\n", " ") + "\"" : String.valueOf(v)).append('\n'));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            try { Files.writeString(file, sb.toString(), StandardCharsets.UTF_8); } catch (Exception ignored) { }
        }
    }

    private static Object parseValue(String v) {
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) return v.substring(1, v.length() - 1);
        if (v.equals("true") || v.equals("false")) return Boolean.parseBoolean(v);
        try { return Long.parseLong(v); } catch (NumberFormatException ignored) { }
        try { return Double.parseDouble(v); } catch (NumberFormatException ignored) { }
        return v;
    }

    // ------------------------------------------------------------------------------------------------
    // The `game` module
    // ------------------------------------------------------------------------------------------------

    private static RModule gameModule(Map<String, Map<String, Map<String, Object>>> reg, List<Map<String, Object>> blocks,
                                      List<Map<String, Object>> items, List<Map<String, Object>> loot) {
        RModule g = new RModule("game", "Marshintine host API (sandboxed: no files, shell, network or environment)");
        g.val("version", MarshintineVersion.NAME);
        g.val("sea_level", (long) InfiniteChunkWorld.SEA_LEVEL);
        g.val("min_y", (long) InfiniteChunkWorld.MIN_Y);
        g.val("max_y", (long) InfiniteChunkWorld.MAX_Y);

        // ---- registration ----
        g.fn("register_blocks", ca -> { for (Object o : ca.list(0)) blocks.add(asMap(o)); return (long) blocks.size(); });
        g.fn("block", ca -> { blocks.add(asMap(ca.get(0))); return null; });
        g.fn("register_items", ca -> { for (Object o : ca.list(0)) items.add(asMap(o)); return (long) items.size(); });
        g.fn("item", ca -> { items.add(asMap(ca.get(0))); return null; });
        g.fn("loot_table", ca -> {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("id", ns(ca.str(0)));
            t.put("rolls", toJava(ca.named("rolls", 1L)));
            t.put("entries", toJava(ca.named("entries", List.of())));
            loot.add(t);
            return null;
        });
        // [[Baa Added Ideas]] (v0.1.12): add entries to a table someone else defined, without replacing it
        g.fn("loot_inject", ca -> {
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("id", ns(ca.str(0)));
            t.put("inject", Boolean.TRUE);
            t.put("entries", toJava(ca.named("entries", List.of())));
            t.put("bonus_rolls", toJava(ca.named("bonus_rolls", 0L)));
            loot.add(t);
            return null;
        });
        for (String kind : KINDS) {
            g.fn(kind, ca -> {
                String id = ns(ca.str(0));
                Map<String, Object> data = ca.size() > 1 ? asMap(ca.get(1)) : new LinkedHashMap<>();
                for (Map.Entry<String, Object> e : ca.named.entrySet()) data.put(e.getKey(), toJava(e.getValue()));
                data.put("id", id);
                reg.computeIfAbsent(kind, k -> new LinkedHashMap<>()).put(id, data);
                return null;
            });
        }
        g.fn("register", ca -> {
            String kind = ca.str(0), id = ns(ca.str(1));
            Map<String, Object> data = asMap(ca.get(2)); data.put("id", id);
            reg.computeIfAbsent(kind, k -> new LinkedHashMap<>()).put(id, data);
            return null;
        });

        // ---- lookups ----
        g.fn("id", ca -> (long) idOf(ca.get(0)));
        g.fn("key_of", ca -> { int id = (int) ca.integer(0); String k = MarshintineBlockData.key(id); if (k == null) { var d = MarshintineItemRegistry.get(id); k = d == null ? null : d.key; } return k; });
        g.fn("name_of", ca -> { var d = MarshintineItemRegistry.get(idOf(ca.get(0))); return d == null ? null : d.displayName; });

        // ---- world ----
        g.fn("log", ca -> { RbiContentLoader.log("SCRIPT", Values.str(ca.get(0))); return null; });
        g.fn("chat", ca -> { World w = world; if (w != null) w.chat(Values.str(ca.get(0))); return null; });
        g.fn("give", ca -> {
            int id = idOf(ca.get(0)); long n = ca.size() > 1 ? ca.integer(1) : 1L;
            World w = world; if (id > 0 && w != null) w.give(id, (int) Math.max(1, Math.min(640, n)));
            return id > 0;
        });
        g.fn("drop", ca -> {
            int id = idOf(ca.get(0)); long n = ca.integer(1);
            World w = world; if (id > 0 && w != null) w.drop(id, (int) Math.max(1, Math.min(64, n)), ca.number(2), ca.number(3), ca.number(4));
            return null;
        });
        g.fn("get_block", ca -> { World w = world; return w == null ? 0L : (long) w.getBlock((int) ca.integer(0), (int) ca.integer(1), (int) ca.integer(2)); });
        g.fn("set_block", ca -> {
            int id = idOf(ca.get(3)); World w = world;
            if (id < 0 || !MarshintineBlockData.exists(id) || w == null) return false;
            int y = (int) ca.integer(1);
            if (y <= InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y || id == MarshintineItemRegistry.BEDROCK) return false;
            w.setBlock((int) ca.integer(0), y, (int) ca.integer(2), id);
            return true;
        });
        g.fn("player", ca -> {
            World w = world; RTable t = new RTable();
            double[] p = w == null ? new double[3] : w.playerPos();
            t.put("x", p[0]); t.put("y", p[1]); t.put("z", p[2]);
            t.put("biome", w == null ? "none" : w.biomeAt((int) Math.floor(p[0]), (int) Math.floor(p[2])));
            return t;
        });
        g.fn("time", ca -> { World w = world; return w == null ? 0L : w.ticks(); });
        g.fn("weather", ca -> { World w = world; return w == null ? "clear" : w.weather(); });
        g.fn("biome_at", ca -> { World w = world; return w == null ? "none" : w.biomeAt((int) ca.integer(0), (int) ca.integer(1)); });
        g.fn("sound", ca -> { World w = world; if (w != null) w.sound(ca.str(0)); return null; });
        g.fn("random", ca -> Math.random());
        g.fn("random_int", ca -> {   // v0.1.22 audit: bounds either way round; no overflow on huge ranges
            long a = ca.integer(0), b = ca.integer(1), lo = Math.min(a, b), hi = Math.max(a, b);
            if (lo == hi) return lo;
            return hi == Long.MAX_VALUE ? java.util.concurrent.ThreadLocalRandom.current().nextLong(lo, hi) : java.util.concurrent.ThreadLocalRandom.current().nextLong(lo, hi + 1);
        });
        g.fn("mob_set", ca -> MarshintineMobTuning.set(ca.str(0), ca.str(1), ca.number(2)));
        g.fn("emit", ca -> (long) fire(ca.str(0), ca.size() > 1 ? asMap(ca.get(1)) : Map.of()));
        // v0.1.8: game.irc.send(channel, text) posts to the chat mesh (only when the player has chat switched on)
        // v0.1.16: game.music.play(track_id), game.music.set_mood(mood) (also setMood), game.music.now_playing()
        g.val("music", new RModule("music", "Marshintine music director")
                .fn("play", ca -> MarshintineMusicDirector.play(ca.str(0)))
                .fn("set_mood", ca -> MarshintineMusicDirector.setMood(ca.size() > 0 && ca.get(0) != null ? Values.str(ca.get(0)).replace(":", "") : null))
                .fn("setMood", ca -> MarshintineMusicDirector.setMood(ca.size() > 0 && ca.get(0) != null ? Values.str(ca.get(0)).replace(":", "") : null))
                .fn("now_playing", ca -> MarshintineMusicDirector.nowPlaying().isEmpty() ? "" : "marshintine:" + MarshintineMusicDirector.nowPlaying()));
        // v0.1.17: game.particles.spawn(type, x, y, z, vx, vy, vz, color, scale, lifetime) -> true when spawned (the Particles
        // setting may thin it out). Only type, x, y, z are needed; color -1 / scale 0 / lifetime 0 use the type's own.
        g.val("particles", new RModule("particles", "Marshintine particle engine").fn("spawn", ca -> {
            MarshintineParticles.Kind k = MarshintineParticles.Kind.named(ca.size() > 0 ? String.valueOf(ca.get(0)) : null);   // :symbol or "string"
            int color = (int) optNum(ca, 7, -1);
            return MarshintineParticles.WORLD.spawn(k, optNum(ca, 1, 0), optNum(ca, 2, 0), optNum(ca, 3, 0), optNum(ca, 4, 0), optNum(ca, 5, 0), optNum(ca, 6, 0),
                    color, (float) optNum(ca, 8, 0), (float) optNum(ca, 9, 0)) >= 0;
        }).fn("effect", ca -> (long) MarshintineParticleFx.burst(MarshintineParticles.WORLD, ca.str(0), optNum(ca, 1, 0), optNum(ca, 2, 0), optNum(ca, 3, 0)))   /* v0.1.147: game.particles.effect(id, x, y, z) plays a burst */
          .fn("style", ca -> (long) MarshintineParticles.WORLD.spawnStyle(MarshintineParticles.styleIndex(ca.str(0)), optNum(ca, 1, 0), optNum(ca, 2, 0), optNum(ca, 3, 0), optNum(ca, 4, 0), optNum(ca, 5, 0), optNum(ca, 6, 0), (int) optNum(ca, 7, -1), (float) optNum(ca, 8, 0), (float) optNum(ca, 9, 0))));   /* game.particles.style(id, x, y, z, ...) spawns one of a named style */
        // v0.1.20: game.advancements.grant(id) -> true when newly earned; game.advancements.has(id)
        g.val("advancements", new RModule("advancements", "Highland Compendium")
                .fn("grant", ca -> MarshintineCompendium.current.grant(String.valueOf(ca.get(0)).replace("marshintine:", "").replace(":", "")))
                .fn("has", ca -> MarshintineCompendium.current.done.contains(String.valueOf(ca.get(0)).replace("marshintine:", "").replace(":", ""))));
        g.val("irc", new RModule("irc", "Marshintine chat mesh").fn("send", ca -> { java.util.function.BiFunction<String, String, Boolean> s = IRC_SEND; return s != null && s.apply(ca.str(0), ca.str(1)); }));

        // ---- quests and persistent values ----
        g.fn("quest_progress", ca -> {
            String id = ns(ca.str(0)); long add = ca.size() > 1 ? ca.integer(1) : 1L;
            int now = QUEST_PROGRESS.merge(id, (int) add, Integer::sum);
            Map<String, Object> q = entry("quest", id);
            if (q != null && !QUEST_DONE.contains(id) && now >= (int) MarshintineBlockData.num(q.get("goal"), Integer.MAX_VALUE)) {
                QUEST_DONE.add(id);
                World w = world;
                if (w != null) {
                    w.chat("QUEST COMPLETE: " + String.valueOf(q.getOrDefault("title", id)));
                    Object reward = q.get("reward");
                    if (reward instanceof Map<?, ?> rm) { int rid = idOf(rm.get("item")); if (rid > 0) w.give(rid, (int) MarshintineBlockData.num(rm.get("count"), 1)); }
                }
                Map<String, Object> ev = new LinkedHashMap<>(); ev.put("quest", id); ev.put("title", q.getOrDefault("title", id));
                fire("quest_completed", ev);
            }
            return (long) now;
        });
        g.fn("quest_done", ca -> QUEST_DONE.contains(ns(ca.str(0))));
        g.fn("quest_count", ca -> (long) QUEST_PROGRESS.getOrDefault(ns(ca.str(0)), 0));
        g.fn("store_get", ca -> STORE.getOrDefault(ca.str(0), ca.size() > 1 ? ca.get(1) : null));
        g.fn("store_set", ca -> { Object v = ca.get(1); if (v instanceof String || v instanceof Number || v instanceof Boolean) STORE.put(ca.str(0), v); return null; });
        return g;
    }

    // ------------------------------------------------------------------------------------------------
    // Value conversion
    // ------------------------------------------------------------------------------------------------

    static String ns(String id) { return id == null ? null : (id.contains(":") ? id : "marshintine:" + id); }

    @SuppressWarnings("unchecked")
    static Map<String, Object> asMap(Object o) {
        Object j = toJava(o);
        if (j instanceof Map<?, ?> m) return new LinkedHashMap<>((Map<String, Object>) m);
        return new LinkedHashMap<>();
    }

    /** RBIScript value -> plain Java (Map, List, String, Long, Double, Boolean). Symbols become ":name" strings. */
    public static Object toJava(Object o) {
        if (o == null || o instanceof String || o instanceof Boolean || o instanceof Long || o instanceof Double) return o;
        if (o instanceof Number n) return n instanceof Integer || n instanceof Short || n instanceof Byte ? (Object) n.longValue() : n.doubleValue();
        if (o instanceof Sym s) return ":" + s.name;
        if (o instanceof RTable t) {
            if (t.map.isEmpty() && !t.arr.isEmpty()) { List<Object> l = new ArrayList<>(); for (Object e : t.arr) l.add(toJava(e)); return l; }
            Map<String, Object> m = new LinkedHashMap<>();
            for (Map.Entry<Object, Object> e : t.map.entrySet()) {
                Object k = e.getKey();
                m.put(k instanceof Sym s ? s.name : String.valueOf(k), toJava(e.getValue()));
            }
            return m;
        }
        if (o instanceof RObject r) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (Map.Entry<String, Object> e : r.fields.entrySet()) m.put(e.getKey(), toJava(e.getValue()));
            return m;
        }
        if (o instanceof List<?> l) { List<Object> out = new ArrayList<>(); for (Object e : l) out.add(toJava(e)); return out; }
        if (o instanceof Map<?, ?> m) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), toJava(e.getValue()));
            return out;
        }
        return String.valueOf(o);
    }

    /** Java -> RBIScript value for event payloads. */
    static Object toScript(Object o) {
        if (o == null || o instanceof String || o instanceof Boolean || o instanceof Long || o instanceof Double) return o;
        if (o instanceof Integer || o instanceof Short || o instanceof Byte) return ((Number) o).longValue();
        if (o instanceof Float f) return f.doubleValue();
        if (o instanceof Map<?, ?> m) return toTable(m);
        if (o instanceof List<?> l) { List<Object> out = new ArrayList<>(); for (Object e : l) out.add(toScript(e)); return out; }
        return String.valueOf(o);
    }

    static RTable toTable(Map<?, ?> m) {
        RTable t = new RTable();
        for (Map.Entry<?, ?> e : m.entrySet()) t.put(String.valueOf(e.getKey()), toScript(e.getValue()));
        return t;
    }
}
