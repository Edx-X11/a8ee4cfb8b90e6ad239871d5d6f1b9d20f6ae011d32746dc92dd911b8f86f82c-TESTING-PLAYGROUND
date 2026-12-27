package xyz.etworks.marshintine;

import xyz.etworks.marshserver.api.PluginConfig;
import xyz.etworks.marshserver.api.ServerContext;
import xyz.etworks.marshserver.api.ServerEvent;
import xyz.etworks.marshserver.api.ServerPlayer;

import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Alpha v0.1.167: RbiJS, Marshintine's JavaScript for server plugins ({@code plugins/scripts/*.js}), running on
 * GraalJS. GraalJS is large, so it is not part of the game: it is an optional module of the server, its jars in
 * {@code rbijs/} beside the server (the setup tool fetches them) or on the class path. Without it, JS plugins are
 * listed as needing the module and everything else runs as usual.
 *
 * <pre>
 * // @name welcome
 * marsh.on("join", e =&gt; marsh.tell(e.player, "&amp;6Welcome, " + e.player + "!"));
 * marsh.command("spawn", "/spawn", false, (player, args) =&gt; "The spawn is at 0, 0");
 * marsh.every(20 * 60, () =&gt; marsh.broadcast("Back up your builds!"));
 * const radius = marsh.config.getInt("spawn.radius", 16);
 * </pre>
 *
 * Sandbox: no file system, threads, native code, processes, environment or Java class lookup. A script sees only
 * {@code marsh}, whose methods take and give plain text and numbers; Java classes themselves are hidden from it.
 * GraalJS is reached by reflection, so the game builds and runs without it.
 */
public final class MarshintineRbiJS {
    private MarshintineRbiJS() {}

    static volatile Path moduleDir = Path.of("rbijs");
    private static ClassLoader loader;
    private static Boolean available;

    /** True when GraalJS can be loaded (from the class path or rbijs/). */
    public static synchronized boolean available() {
        if (available != null) return available;
        available = false;
        try { Class.forName("org.graalvm.polyglot.Context"); loader = MarshintineRbiJS.class.getClassLoader(); available = true; return true; }
        catch (Throwable ignored) { }
        try {
            if (!Files.isDirectory(moduleDir)) return false;
            List<URL> urls = new ArrayList<>();
            try (var s = Files.newDirectoryStream(moduleDir, "*.jar")) { for (Path p : s) urls.add(p.toUri().toURL()); }
            if (urls.isEmpty()) return false;
            ClassLoader l = new URLClassLoader("rbijs", urls.toArray(new URL[0]), MarshintineRbiJS.class.getClassLoader());
            Class.forName("org.graalvm.polyglot.Context", false, l);
            loader = l; available = true;
        } catch (Throwable ignored) { }
        return available;
    }

    /** For tests: look again (and look in another folder). */
    static synchronized void reset(Path dir) { moduleDir = dir; available = null; loader = null; }

    static Class<?> cls(String n) throws ClassNotFoundException { return Class.forName(n, true, loader); }

    static MarshintineServerScripts.Runtime start(MarshintinePluginManager.Plugin p, ServerContext ctx, MarshintinePluginManager mgr) throws Exception {
        Thread th = Thread.currentThread(); ClassLoader before = th.getContextClassLoader();
        th.setContextClassLoader(loader);   // Truffle finds its languages through the context class loader
        try { return start0(p, ctx); } finally { th.setContextClassLoader(before); }
    }

    static MarshintineServerScripts.Runtime start0(MarshintinePluginManager.Plugin p, ServerContext ctx) throws Exception {
        Class<?> contextC = cls("org.graalvm.polyglot.Context"), hostAccessC = cls("org.graalvm.polyglot.HostAccess");
        Object hab = hostAccessC.getMethod("newBuilder").invoke(null);
        Class<?> habC = hab.getClass();
        habC.getMethod("allowPublicAccess", boolean.class).invoke(hab, true);
        for (Class<?> deny : new Class<?>[]{Class.class, ClassLoader.class, Thread.class, Runtime.class, System.class, Method.class, java.lang.reflect.Field.class})
            habC.getMethod("denyAccess", Class.class).invoke(hab, deny);
        Object hostAccess = habC.getMethod("build").invoke(hab);

        Object b = contextC.getMethod("newBuilder", String[].class).invoke(null, (Object) new String[]{"js"});
        Class<?> bC = b.getClass();
        bC.getMethod("allowHostAccess", hostAccessC).invoke(b, hostAccess);
        bC.getMethod("allowHostClassLookup", java.util.function.Predicate.class).invoke(b, (java.util.function.Predicate<String>) s -> false);
        bC.getMethod("allowCreateThread", boolean.class).invoke(b, false);
        bC.getMethod("allowNativeAccess", boolean.class).invoke(b, false);
        bC.getMethod("allowCreateProcess", boolean.class).invoke(b, false);
        try { Class<?> io = cls("org.graalvm.polyglot.io.IOAccess"); bC.getMethod("allowIO", io).invoke(b, io.getField("NONE").get(null)); }   // no file system (the default too)
        catch (ReflectiveOperationException e) { try { bC.getMethod("allowIO", boolean.class).invoke(b, false); } catch (NoSuchMethodException ignored) { } }
        bC.getMethod("option", String.class, String.class).invoke(b, "engine.WarnInterpreterOnly", "false");
        Object context = bC.getMethod("build").invoke(b);

        Api api = new Api(ctx);
        Object bindings = contextC.getMethod("getBindings", String.class).invoke(context, "js");
        bindings.getClass().getMethod("putMember", String.class, Object.class).invoke(bindings, "marsh", api);
        String text = Files.readString(p.path, StandardCharsets.UTF_8);
        contextC.getMethod("eval", String.class, CharSequence.class).invoke(context, "js", text);
        return () -> { try { contextC.getMethod("close", boolean.class).invoke(context, true); } catch (Throwable ignored) { } };
    }

    /** Calls a JS function value with arguments; returns its result as text (or null). */
    static String call(Object fn, Object... args) {
        try {
            Object r = fn.getClass().getMethod("execute", Object[].class).invoke(fn, (Object) args);
            if (r == null) return null;
            Class<?> vc = r.getClass();
            if ((Boolean) vc.getMethod("isNull").invoke(r)) return null;
            if ((Boolean) vc.getMethod("isString").invoke(r)) return (String) vc.getMethod("asString").invoke(r);
            if ((Boolean) vc.getMethod("isBoolean").invoke(r)) return String.valueOf(vc.getMethod("asBoolean").invoke(r));
            return String.valueOf(r);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable c = e.getCause();
            throw new IllegalStateException(c == null ? "error" : c.getMessage(), c);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    /** One player as a script sees them. */
    public static final class Player {
        public final String name, uuid; public final boolean op; public final double x, y, z;
        Player(ServerPlayer p) { name = p.name(); uuid = p.uuid().toString(); op = p.op(); x = p.x(); y = p.y(); z = p.z(); }
        @Override public String toString() { return name; }
    }

    /** One event as a script sees it. */
    public static final class Event {
        final ServerEvent e;
        public final String type, player, text; public final int x, y, z, block, meta;
        Event(ServerEvent e) { this.e = e; type = e.type.id(); player = e.player == null ? null : e.player.name(); text = e.text; x = e.x; y = e.y; z = e.z; block = e.block; meta = e.meta; }
        public void cancel() { e.cancel(); }
    }

    /** A plugin's config file as a script sees it. */
    public static final class Config {
        final PluginConfig c;
        Config(PluginConfig c) { this.c = c; }
        public String getString(String k, String d) { return c.getString(k, d); }
        public int getInt(String k, int d) { return c.getInt(k, d); }
        public double getNumber(String k, double d) { return c.getDouble(k, d); }
        public boolean getBool(String k, boolean d) { return c.getBool(k, d); }
        public void set(String k, Object v) { c.set(k, v instanceof Number || v instanceof Boolean ? v : String.valueOf(v)); }
        public String[] keys() { return c.keys().toArray(new String[0]); }
    }

    /** The {@code marsh} global. */
    public static final class Api {
        final ServerContext ctx;
        public final String version, name; public final int api;
        public final Config config;
        Api(ServerContext ctx) { this.ctx = ctx; version = ctx.serverVersion(); name = ctx.pluginName(); api = ctx.apiVersion(); config = new Config(ctx.config()); }
        public Config configFile(String file) { return new Config(ctx.config(file)); }
        public void log(Object m) { ctx.log(String.valueOf(m)); }
        public void broadcast(Object m) { ctx.broadcast(String.valueOf(m)); }
        public boolean tell(String player, Object m) { ServerPlayer p = ctx.player(player); if (p != null) ctx.tell(p.uuid(), String.valueOf(m)); return p != null; }
        public boolean kick(String player, String reason) { ServerPlayer p = ctx.player(player); if (p != null) ctx.kick(p.uuid(), reason); return p != null; }
        public Player[] players() { List<Player> l = new ArrayList<>(); for (ServerPlayer p : ctx.players()) l.add(new Player(p)); return l.toArray(new Player[0]); }
        public Player player(String n) { ServerPlayer p = ctx.player(n); return p == null ? null : new Player(p); }
        public String run(String line) { return ctx.runCommand(line); }
        public int getBlock(int x, int y, int z) { return ctx.getBlock(x, y, z); }
        public void setBlock(int x, int y, int z, int block, int meta) { ctx.setBlock(x, y, z, block, meta); }
        public double ticks() { return ctx.worldTicks(); }
        public String rule(String n) { return ctx.gameRule(n); }
        public void on(String event, Object fn) {
            ServerEvent.Type t = MarshintineServerScripts.type(event);
            if (t == null) throw new IllegalArgumentException("unknown event " + event);
            ctx.on(t, e -> { String r = call(fn, new Event(e)); if ("false".equals(r)) e.cancel(); });
        }
        public void command(String name, String usage, boolean opOnly, Object fn) {
            ctx.command(name, usage, opOnly, (sender, args) -> call(fn, sender == null ? null : sender.name(), args));
        }
        public int every(int ticks, Object fn) { return ctx.every(ticks, () -> call(fn)); }
        public int later(int ticks, Object fn) { return ctx.later(ticks, () -> call(fn)); }
        public void cancelTask(int id) { ctx.cancelTask(id); }
    }
}
