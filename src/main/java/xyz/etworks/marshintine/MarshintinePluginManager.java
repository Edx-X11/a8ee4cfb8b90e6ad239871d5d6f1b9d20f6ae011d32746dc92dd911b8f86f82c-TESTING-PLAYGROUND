package xyz.etworks.marshintine;

import xyz.etworks.marshserver.api.MarshServerApi;
import xyz.etworks.marshserver.api.MarshServerPlugin;
import xyz.etworks.marshserver.api.PluginConfig;
import xyz.etworks.marshserver.api.ServerContext;
import xyz.etworks.marshserver.api.ServerEvent;
import xyz.etworks.marshserver.api.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

/**
 * Alpha v0.1.167: the dedicated server's plugins. Three kinds, all through MarshServerApi:
 * <ul>
 * <li><b>Jar plugins</b> in {@code plugins/*.jar} with a {@code marsh-plugin.rbis} manifest. Trusted, like Paper's.</li>
 * <li><b>RBIScript plugins</b>, {@code plugins/scripts/*.rbis}, with a {@code server} global. Sandboxed: no shell,
 *     network or environment, and files only in their own config and data folders.</li>
 * <li><b>RbiJS plugins</b>, {@code plugins/scripts/*.js}, with a {@code marsh} global, on GraalJS when the optional
 *     RbiJS module is installed ({@code rbijs/}). Sandboxed the same way.</li>
 * </ul>
 * Each plugin has {@code plugins/config/<name>/} for its settings ({@code config.rbis}) and {@code plugins/data/<name>/}
 * for anything else. A plugin made for an older game ({@code game_max}) or a newer API is not loaded, and is listed
 * with the reason in {@code plugins/disabled.txt}; owners can switch any plugin off by naming it in
 * {@code plugins/off.txt}.
 *
 * <p>Everything a plugin does runs on the server thread. A plugin that throws is logged; one that keeps throwing
 * (50 errors) is disabled so it can't take the server down with it.
 */
public final class MarshintinePluginManager {

    /** What plugins can reach in the server. The dedicated server implements it; tests use a fake. */
    public interface Host {
        List<ServerPlayer> players();
        void broadcast(String message);
        void tell(UUID player, String message);
        void kick(UUID player, String reason);
        String console(String line);
        int getBlock(int x, int y, int z);
        void setBlock(int x, int y, int z, int block, int meta);
        long ticks();
        String gameRule(String name);
        void log(String line);
    }

    public enum Kind { JAR, RBIS, JS }

    /** One plugin, loaded or not. */
    public final class Plugin {
        public final String name, version, description;
        public final Kind kind;
        public final Path path;
        final String main, gameMin, gameMax;
        final int api;
        boolean enabled;
        String why = "";
        Ctx ctx;
        MarshServerPlugin jar;
        URLClassLoader loader;
        MarshintineServerScripts.Runtime script;
        int errors;

        Plugin(String name, String version, String description, Kind kind, Path path, String main, int api, String gameMin, String gameMax) {
            this.name = name; this.version = version; this.description = description; this.kind = kind; this.path = path;
            this.main = main; this.api = api; this.gameMin = gameMin; this.gameMax = gameMax;
        }
        public boolean enabled() { return enabled; }
        public String why() { return why; }
        @Override public String toString() { return name + " " + version + " (" + kind.name().toLowerCase(Locale.ROOT) + ")"; }
    }

    record Cmd(Plugin owner, String name, String usage, boolean opOnly, ServerContext.Command handler) { }
    record Listener(Plugin owner, Consumer<ServerEvent> fn) { }
    static final class Task { final Plugin owner; final int id, period; final Runnable run; long due; Task(Plugin o, int id, long due, int period, Runnable r) { owner = o; this.id = id; this.due = due; this.period = period; run = r; } }

    public static final int MAX_ERRORS = 50;
    public final Path dir, scriptsDir, configDir, dataDir;
    final Host host;
    final String gameVersion;
    final Map<String, Plugin> plugins = new LinkedHashMap<>();
    final Map<String, Cmd> commands = new LinkedHashMap<>();
    final Map<ServerEvent.Type, List<Listener>> listeners = new EnumMap<>(ServerEvent.Type.class);
    final List<Task> tasks = new ArrayList<>();
    long tick;
    int nextTask = 1;

    public MarshintinePluginManager(Path pluginsDir, Host host, String gameVersion) {
        this.dir = pluginsDir; this.host = host; this.gameVersion = gameVersion;
        this.scriptsDir = pluginsDir.resolve("scripts"); this.configDir = pluginsDir.resolve("config"); this.dataDir = pluginsDir.resolve("data");
    }

    public List<Plugin> plugins() { return new ArrayList<>(plugins.values()); }
    public Plugin plugin(String name) { return name == null ? null : plugins.get(name.toLowerCase(Locale.ROOT)); }

    // ------------------------------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------------------------------

    /** Finds every plugin and enables those that may run. Returns how many are enabled. */
    public int loadAll() {
        try { Files.createDirectories(scriptsDir); Files.createDirectories(configDir); Files.createDirectories(dataDir); writeReadme(); }
        catch (IOException e) { host.log("[PLUGINS] could not make " + dir + ": " + e.getMessage()); return 0; }
        TreeSet<String> off = new TreeSet<>();
        try { Path f = dir.resolve("off.txt"); if (Files.isRegularFile(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) { String t = l.replaceFirst("#.*", "").trim().toLowerCase(Locale.ROOT); if (!t.isEmpty()) off.add(t); } }
        catch (IOException ignored) { }
        for (Path p : list(dir, ".jar")) add(readJar(p));
        for (Path p : list(scriptsDir, ".rbis")) add(readScript(p, Kind.RBIS));
        for (Path p : list(scriptsDir, ".js")) add(readScript(p, Kind.JS));
        int n = 0;
        for (Plugin p : plugins.values()) {
            if (!p.why.isEmpty()) continue;
            if (off.contains(p.name)) { p.why = "switched off in plugins/off.txt"; continue; }
            if (enable(p)) n++;
        }
        writeDisabled();
        host.log("[PLUGINS] " + n + " of " + plugins.size() + " plugin" + (plugins.size() == 1 ? "" : "s") + " enabled");
        for (Plugin p : plugins.values()) if (!p.enabled) host.log("[PLUGINS] not loaded: " + p + ": " + p.why);
        return n;
    }

    void add(Plugin p) {
        if (p == null) return;
        Plugin before = plugins.putIfAbsent(p.name, p);
        if (before != null) { host.log("[PLUGINS] two plugins are called '" + p.name + "': keeping " + before.path.getFileName() + ", skipping " + p.path.getFileName()); }
    }

    static List<Path> list(Path d, String ext) {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(d)) return out;
        try (DirectoryStream<Path> s = Files.newDirectoryStream(d)) { for (Path p : s) if (Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(ext)) out.add(p); }
        catch (IOException ignored) { }
        out.sort(null);
        return out;
    }

    /** A jar plugin's manifest, or a plugin marked with why it can't load. */
    Plugin readJar(Path p) {
        String file = p.getFileName().toString();
        try (JarFile jf = new JarFile(p.toFile())) {
            ZipEntry e = jf.getEntry(MarshServerApi.MANIFEST);
            if (e == null) return broken(file, Kind.JAR, p, "no " + MarshServerApi.MANIFEST + " in the jar");
            String text;
            try (InputStream in = jf.getInputStream(e)) { text = new String(in.readNBytes(64 * 1024), StandardCharsets.UTF_8); }
            return fromManifest(text, Kind.JAR, p);
        } catch (IOException | RuntimeException ex) { return broken(file, Kind.JAR, p, "not a readable jar: " + ex.getMessage()); }
    }

    /**
     * A script plugin: its manifest is a comment block at the top, e.g.
     * <pre>// @name welcome
     * // @version 1.0.0
     * // @api 1
     * // @game_max 0.1.180</pre>
     * The name defaults to the file name.
     */
    Plugin readScript(Path p, Kind kind) {
        String file = p.getFileName().toString();
        String base = file.substring(0, file.lastIndexOf('.'));
        Map<String, String> m = new LinkedHashMap<>();
        try {
            for (String l : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                String t = l.trim();
                if (t.isEmpty()) continue;
                if (!t.startsWith("//")) break;
                java.util.regex.Matcher mt = java.util.regex.Pattern.compile("^//\\s*@([a-z_]+)\\s+(.*)$").matcher(t);
                if (mt.matches()) m.put(mt.group(1), mt.group(2).trim());
            }
        } catch (IOException e) { return broken(base, kind, p, "could not read: " + e.getMessage()); }
        m.putIfAbsent("name", base);
        return check(new Plugin(cleanName(m.get("name")), m.getOrDefault("version", "1.0"), m.getOrDefault("description", ""), kind, p, null,
                parseInt(m.get("api"), 1), m.getOrDefault("game_min", ""), m.getOrDefault("game_max", "")));
    }

    Plugin fromManifest(String text, Kind kind, Path p) {
        List<String> warn = new ArrayList<>();
        Map<String, Object> m = MarshintineServerProperties.parse(text, warn);
        String name = m.get("name") == null ? null : cleanName(String.valueOf(m.get("name")));
        String file = p.getFileName().toString();
        if (name == null || name.isEmpty()) return broken(file, kind, p, "its manifest has no name");
        Object main = m.get("main");
        if (kind == Kind.JAR && (main == null || !String.valueOf(main).matches("[A-Za-z_$][A-Za-z0-9_$.]*"))) return broken(name, kind, p, "its manifest has no main class");
        return check(new Plugin(name, str(m.get("version"), "1.0"), str(m.get("description"), ""), kind, p, main == null ? null : String.valueOf(main),
                parseInt(m.get("api") == null ? null : String.valueOf(m.get("api")), 1), str(m.get("game_min"), ""), str(m.get("game_max"), "")));
    }

    /** Marks a plugin that can't run on this server: too new an API, or outside its game versions. */
    Plugin check(Plugin p) {
        if (p.api > MarshServerApi.VERSION) p.why = "needs a newer server (MarshServerApi " + p.api + "; this server has " + MarshServerApi.VERSION + ")";
        else if (!p.gameMin.isBlank() && compareVersions(gameVersion, p.gameMin) < 0) p.why = "needs Marshintine " + p.gameMin + " or newer";
        else if (!p.gameMax.isBlank() && compareVersions(gameVersion, p.gameMax) > 0) p.why = "outdated: made for Marshintine up to " + p.gameMax + " (update the plugin)";
        return p;
    }

    Plugin broken(String name, Kind kind, Path p, String why) {
        Plugin pl = new Plugin(cleanName(name.replaceFirst("\\.[A-Za-z]+$", "")), "?", "", kind, p, null, 0, "", "");
        pl.why = why;
        return pl;
    }

    static String cleanName(String s) {
        String t = s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return t.length() > 40 ? t.substring(0, 40) : t;
    }
    static String str(Object o, String d) { return o == null ? d : String.valueOf(o); }
    static int parseInt(String s, int d) { if (s == null) return d; try { return (int) Double.parseDouble(s.trim()); } catch (NumberFormatException e) { return d; } }

    /** Compares dotted versions ("0.1.167" &lt; "0.1.170"); a missing part counts as 0, a word part as text. */
    public static int compareVersions(String a, String b) {
        String[] x = a.replaceFirst("^[vV]", "").split("[._-]"), y = b.replaceFirst("^[vV]", "").split("[._-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            String p = i < x.length ? x[i] : "0", q = i < y.length ? y[i] : "0";
            int c;
            try { c = Long.compare(Long.parseLong(p), Long.parseLong(q)); } catch (NumberFormatException e) { c = p.compareToIgnoreCase(q); }
            if (c != 0) return c;
        }
        return 0;
    }

    // ------------------------------------------------------------------------------------------
    // Enabling and disabling
    // ------------------------------------------------------------------------------------------

    boolean enable(Plugin p) {
        if (p.enabled) return true;
        p.ctx = new Ctx(p);
        p.errors = 0;
        try {
            switch (p.kind) {
                case JAR -> {
                    p.loader = new URLClassLoader("plugin-" + p.name, new URL[]{p.path.toUri().toURL()}, MarshintinePluginManager.class.getClassLoader());
                    Class<?> c = Class.forName(p.main, true, p.loader);
                    if (!MarshServerPlugin.class.isAssignableFrom(c)) throw new IllegalStateException(p.main + " does not implement MarshServerPlugin");
                    p.jar = (MarshServerPlugin) c.getDeclaredConstructor().newInstance();
                    p.jar.onEnable(p.ctx);
                }
                case RBIS -> p.script = MarshintineServerScripts.startRbis(p, p.ctx, this);
                case JS -> {
                    if (!MarshintineRbiJS.available()) { p.why = "needs the RbiJS module (run the setup tool, or put GraalJS in rbijs/)"; dropRegistrations(p); return false; }
                    p.script = MarshintineRbiJS.start(p, p.ctx, this);
                }
            }
            p.enabled = true; p.why = "";
            p.ctx.config.save();
            host.log("[PLUGINS] enabled " + p);
            return true;
        } catch (Throwable t) {
            p.why = "failed to start: " + t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage());
            dropRegistrations(p);
            closeQuietly(p);
            return false;
        }
    }

    void disable(Plugin p, String why) {
        if (!p.enabled) { if (why != null) p.why = why; return; }
        try {
            if (p.jar != null) p.jar.onDisable();
            if (p.script != null) p.script.stop();
        } catch (Throwable t) { host.log("[PLUGINS] " + p.name + " failed while stopping: " + t); }
        p.enabled = false;
        p.why = why == null ? "disabled" : why;
        if (p.ctx != null) p.ctx.config.save();
        dropRegistrations(p);
        closeQuietly(p);
        host.log("[PLUGINS] disabled " + p.name + (why == null ? "" : ": " + why));
    }

    void dropRegistrations(Plugin p) {
        commands.values().removeIf(c -> c.owner == p);
        for (List<Listener> l : listeners.values()) l.removeIf(x -> x.owner == p);
        tasks.removeIf(t -> t.owner == p);
    }

    void closeQuietly(Plugin p) {
        p.jar = null; p.script = null;
        if (p.loader != null) { try { p.loader.close(); } catch (IOException ignored) { } p.loader = null; }
    }

    /** Disables everything (the server is stopping). */
    public void disableAll() {
        fire(ServerEvent.of(ServerEvent.Type.STOP, null));
        List<Plugin> l = new ArrayList<>(plugins.values());
        java.util.Collections.reverse(l);
        for (Plugin p : l) disable(p, "server stopped");
    }

    /** Reloads one plugin from its file (its config is read again). */
    public String reload(String name) {
        Plugin p = plugin(name);
        if (p == null) return "No plugin called " + name;
        disable(p, "reloading");
        Plugin fresh = p.kind == Kind.JAR ? readJar(p.path) : readScript(p.path, p.kind);
        if (fresh == null || !fresh.name.equals(p.name)) { return "Reload failed: the file no longer names itself " + p.name; }
        plugins.put(p.name, fresh);
        if (!fresh.why.isEmpty()) { writeDisabled(); return fresh.name + " was not loaded: " + fresh.why; }
        boolean ok = enable(fresh);
        if (ok) fire(ServerEvent.of(ServerEvent.Type.START, null), fresh);
        writeDisabled();
        return ok ? "Reloaded " + fresh : fresh.name + " failed to start: " + fresh.why;
    }

    void failed(Plugin p, String where, Throwable t) {
        host.log("[PLUGINS] " + p.name + " error in " + where + ": " + t.getClass().getSimpleName() + (t.getMessage() == null ? "" : ": " + t.getMessage()));
        if (++p.errors >= MAX_ERRORS) disable(p, "too many errors (" + MAX_ERRORS + ")");
    }

    void writeDisabled() {
        List<String> l = new ArrayList<>();
        l.add("# Plugins that are not running, and why (written by the server at start and on reload)");
        for (Plugin p : plugins.values()) if (!p.enabled) l.add(p.name + " (" + p.path.getFileName() + "): " + p.why);
        try { MarshintineRegionStorage.writeAtomic(dir.resolve("disabled.txt"), l); } catch (IOException ignored) { }
    }

    void writeReadme() throws IOException {
        Path f = dir.resolve("README.txt");
        if (Files.exists(f)) return;
        MarshintineRegionStorage.writeAtomic(f, List.of(
            "Marshintine server plugins (MarshServerApi " + MarshServerApi.VERSION + ")",
            "",
            "  *.jar            jar plugins (with a marsh-plugin.rbis manifest); trusted",
            "  scripts/*.rbis   RBIScript plugins (sandboxed)",
            "  scripts/*.js     RbiJS plugins (sandboxed; need the optional RbiJS module)",
            "  config/<name>/   each plugin's settings, config.rbis first; edit them and run /plugin reload <name>",
            "  data/<name>/     each plugin's other files",
            "  off.txt          names of plugins to keep switched off, one per line",
            "  disabled.txt     written by the server: plugins that are not running, and why",
            "",
            "Commands: plugins, plugin reload|enable|disable <name>, config <plugin> [key [value]]",
            "See the wiki page Server-Plugins for the API."));
    }

    // ------------------------------------------------------------------------------------------
    // Running: events, ticks, commands
    // ------------------------------------------------------------------------------------------

    /** Sends an event to every listener; returns the event (check {@link ServerEvent#cancelled()}). */
    public ServerEvent fire(ServerEvent e) { return fire(e, null); }

    ServerEvent fire(ServerEvent e, Plugin only) {
        List<Listener> l = listeners.get(e.type);
        if (l == null || l.isEmpty()) return e;
        for (Listener x : new ArrayList<>(l)) {
            if (only != null && x.owner != only) continue;
            if (!x.owner.enabled) continue;
            try { x.fn.accept(e); } catch (Throwable t) { failed(x.owner, e.type.id(), t); }
        }
        return e;
    }

    /** One server tick (20 a second): due tasks, and a TICK event once a second. */
    public void tick() {
        tick++;
        if (!tasks.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Task t : tasks) if (t.due <= tick) due.add(t);
            for (Task t : due) {
                if (!tasks.contains(t)) continue;
                if (t.period > 0) t.due = tick + t.period; else tasks.remove(t);
                try { t.run.run(); } catch (Throwable ex) { failed(t.owner, "task", ex); }
            }
        }
        if (tick % 20 == 0) fire(new ServerEvent(ServerEvent.Type.TICK, null, null, (int) Math.min(Integer.MAX_VALUE, host.ticks()), 0, 0, 0, 0));
    }

    /**
     * Runs a command if a plugin (or the plugin tools) owns it. {@code sender} null = the console. Returns the reply,
     * or null when no plugin knows the command (so the caller can say "unknown command").
     */
    public String command(ServerPlayer sender, String line) {
        String t = line == null ? "" : line.trim().replaceFirst("^/", "");
        if (t.isEmpty()) return null;
        String[] w = t.split("\\s+");
        String c = w[0].toLowerCase(Locale.ROOT);
        String[] args = java.util.Arrays.copyOfRange(w, 1, w.length);
        boolean op = sender == null || sender.op();
        switch (c) {
            case "plugins", "pl" -> { return listText(); }
            case "plugin" -> { if (!op) return "Only operators can manage plugins"; return pluginCommand(args); }
            case "config" -> { if (!op) return "Only operators can change plugin settings"; return configCommand(args); }
            default -> { }
        }
        Cmd cmd = commands.get(c);
        if (cmd == null) return null;
        if (cmd.opOnly && !op) return "Only operators can use /" + cmd.name;
        try {
            String r = cmd.handler.run(sender, args);
            return r == null ? "" : r;
        } catch (Throwable ex) {
            failed(cmd.owner, "/" + cmd.name, ex);
            return "/" + cmd.name + " failed (see the server log)" + (cmd.usage.isEmpty() ? "" : ". Usage: " + cmd.usage);
        }
    }

    public boolean hasCommand(String name) { return name != null && commands.containsKey(name.toLowerCase(Locale.ROOT).replaceFirst("^/", "")); }

    String listText() {
        if (plugins.isEmpty()) return "No plugins (put them in " + dir.getFileName() + "/)";
        StringBuilder b = new StringBuilder("Plugins (" + plugins.size() + "):");
        for (Plugin p : plugins.values()) b.append(' ').append(p.enabled ? "" : "-").append(p.name).append(' ').append(p.version);
        long off = plugins.values().stream().filter(p -> !p.enabled).count();
        if (off > 0) b.append("  (- = not running; plugin info <name>)");
        return b.toString();
    }

    String pluginCommand(String[] a) {
        if (a.length < 2) return "Usage: plugin reload|enable|disable|info <name>";
        Plugin p = plugin(a[1]);
        if (p == null) return "No plugin called " + a[1];
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> { return reload(p.name); }
            case "enable" -> {
                if (p.enabled) return p.name + " is already running";
                Plugin fresh = p.kind == Kind.JAR ? readJar(p.path) : readScript(p.path, p.kind);
                if (fresh == null) return "Could not read " + p.path.getFileName();
                plugins.put(p.name, fresh);
                if (!fresh.why.isEmpty()) { writeDisabled(); return p.name + " can't run: " + fresh.why; }
                boolean ok = enable(fresh); if (ok) fire(ServerEvent.of(ServerEvent.Type.START, null), fresh);
                writeDisabled(); return ok ? "Enabled " + fresh : p.name + " failed to start: " + fresh.why;
            }
            case "disable" -> { disable(p, "disabled by an operator"); writeDisabled(); return "Disabled " + p.name + " (add it to plugins/off.txt to keep it off after a restart)"; }
            case "info" -> { return p + ": " + (p.enabled ? "running" : "not running (" + p.why + ")") + (p.description.isEmpty() ? "" : ". " + p.description) + ". File " + p.path.getFileName() + ", config " + dir.relativize(configDir.resolve(p.name)); }
            default -> { return "Usage: plugin reload|enable|disable|info <name>"; }
        }
    }

    /** config &lt;plugin&gt; [key [value]] */
    String configCommand(String[] a) {
        if (a.length == 0) return "Usage: config <plugin> [key [value]]";
        Plugin p = plugin(a[0]);
        if (p == null) return "No plugin called " + a[0];
        PluginConfig c = p.ctx != null ? p.ctx.config : new PluginConfig(configDir.resolve(p.name).resolve("config.rbis"));
        if (a.length == 1) { List<String> k = c.keys(); return k.isEmpty() ? p.name + " has no settings yet" : p.name + " settings: " + String.join(", ", k); }
        if (a.length == 2) { String r = c.raw(a[1]); return r == null ? p.name + " has no setting " + a[1] : a[1] + " = " + r; }
        String v = String.join(" ", java.util.Arrays.copyOfRange(a, 2, a.length));
        Object val = v.matches("-?\\d+(\\.\\d+)?") ? (Object) Double.valueOf(v) : v.equalsIgnoreCase("true") || v.equalsIgnoreCase("false") ? (Object) Boolean.valueOf(v) : v;
        if (val instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15) val = d.longValue();
        try { c.set(a[1], val); } catch (IllegalArgumentException e) { return e.getMessage(); }
        return a[1] + " = " + c.raw(a[1]) + " (plugin reload " + p.name + " to apply it)";
    }

    // ------------------------------------------------------------------------------------------
    // One plugin's context
    // ------------------------------------------------------------------------------------------

    final class Ctx implements ServerContext {
        final Plugin p;
        final PluginConfig config;
        final Map<String, PluginConfig> others = new LinkedHashMap<>();

        Ctx(Plugin p) { this.p = p; this.config = new PluginConfig(configDir.resolve(p.name).resolve("config.rbis")); }

        public String pluginName() { return p.name; }
        public String serverVersion() { return gameVersion; }
        public int apiVersion() { return MarshServerApi.VERSION; }
        public void log(String message) { host.log("[" + p.name + "] " + MarshintineCoop.clean(String.valueOf(message))); }
        public PluginConfig config() { return config; }
        public PluginConfig config(String fileName) {
            String f = fileName == null ? "" : fileName.trim();
            if (!f.matches("[A-Za-z0-9_-]{1,40}\\.(rbis|rbijson|prop|txt)")) throw new IllegalArgumentException("config files are named like messages.rbis (letters, digits, - and _)");
            if (f.equals("config.rbis")) return config;
            return others.computeIfAbsent(f, k -> new PluginConfig(configDir.resolve(p.name).resolve(k)));
        }
        public Path dataFolder() { Path d = dataDir.resolve(p.name); try { Files.createDirectories(d); } catch (IOException ignored) { } return d; }

        public void command(String name, String usage, boolean opOnly, Command handler) {
            String n = name == null ? "" : name.trim().toLowerCase(Locale.ROOT).replaceFirst("^/", "");
            if (!n.matches("[a-z0-9_-]{1,32}")) throw new IllegalArgumentException("bad command name: " + name);
            if (List.of("plugins", "pl", "plugin", "config", "stop", "restart", "save", "ban", "kick", "op", "deop", "whitelist", "update").contains(n)) throw new IllegalArgumentException("/" + n + " belongs to the server");
            Cmd before = commands.get(n);
            if (before != null && before.owner != p) { log("/" + n + " is already taken by " + before.owner.name + "; not added"); return; }
            commands.put(n, new Cmd(p, n, usage == null ? "" : usage, opOnly, handler));
        }
        public void on(ServerEvent.Type type, Consumer<ServerEvent> listener) { listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(new Listener(p, listener)); }

        public int later(int ticks, Runnable task) { int id = nextTask++; tasks.add(new Task(p, id, tick + Math.max(1, ticks), 0, task)); return id; }
        public int every(int ticks, Runnable task) { int id = nextTask++; int per = Math.max(1, ticks); tasks.add(new Task(p, id, tick + per, per, task)); return id; }
        public void cancelTask(int id) { for (Iterator<Task> it = tasks.iterator(); it.hasNext(); ) { Task t = it.next(); if (t.id == id && t.owner == p) it.remove(); } }

        public List<ServerPlayer> players() { return host.players(); }
        public ServerPlayer player(String name) { for (ServerPlayer s : host.players()) if (s.name().equalsIgnoreCase(name)) return s; return null; }
        public void broadcast(String message) { host.broadcast(MarshintineCoop.clean(String.valueOf(message))); }
        public void tell(UUID player, String message) { host.tell(player, MarshintineCoop.clean(String.valueOf(message))); }
        public void kick(UUID player, String reason) { host.kick(player, reason == null ? "" : MarshintineCoop.clean(reason)); }
        public String runCommand(String line) {
            String t = line == null ? "" : line.trim().replaceFirst("^/", "");
            String c = t.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
            if (c.equals("stop") || c.equals("restart") || c.equals("plugin") || c.equals("update")) return "Plugins can't run /" + c;
            return host.console(t);
        }
        public int getBlock(int x, int y, int z) { return host.getBlock(x, y, z); }
        public void setBlock(int x, int y, int z, int block, int meta) { if (block < 0 || block > 255 || meta < 0 || meta > 255) throw new IllegalArgumentException("block 0..255, state 0..255"); host.setBlock(x, y, z, block, meta); }
        public long worldTicks() { return host.ticks(); }
        public String gameRule(String name) { return host.gameRule(name); }
    }
}
