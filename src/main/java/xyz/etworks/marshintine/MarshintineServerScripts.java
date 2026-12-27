package xyz.etworks.marshintine;

import xyz.etworks.marshserver.api.PluginConfig;
import xyz.etworks.marshserver.api.ServerContext;
import xyz.etworks.marshserver.api.ServerEvent;
import xyz.etworks.marshserver.api.ServerPlayer;
import xyz.etworks.rbiscript.lang.Source;
import xyz.etworks.rbiscript.runtime.Caps;
import xyz.etworks.rbiscript.runtime.Interpreter;
import xyz.etworks.rbiscript.runtime.RModule;
import xyz.etworks.rbiscript.runtime.RTable;
import xyz.etworks.rbiscript.runtime.RbisException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Alpha v0.1.167: RBIScript server plugins ({@code plugins/scripts/*.rbis}). Each runs in its own interpreter with one
 * global, {@code server}:
 * <pre>
 * // @name welcome
 * // @version 1.0.0
 * server.on(:join, fn(e) { server.tell(e.player, "&amp;6Welcome, " + e.player + "!") })
 * server.command("spawn", "/spawn", fn(player, args) { return "The spawn is at 0, 0" })
 * server.every(20 * 60, fn() { server.broadcast("Remember to vote for the next build!") })
 * </pre>
 * Plugins are sandboxed: they can't run programs, open network connections or read the environment, and files only
 * in {@code plugins/config/<name>/} and {@code plugins/data/<name>/}. RBIScript's {@code script} blocks hear the same
 * events with {@code on event(:player_join, info)} after {@code self.register_event(:player_join)}.
 */
public final class MarshintineServerScripts {
    private MarshintineServerScripts() {}

    /** A running script plugin. */
    public interface Runtime { void stop(); }

    static String eventName(ServerEvent.Type t) {
        return switch (t) {
            case JOIN -> "player_join"; case LEAVE -> "player_leave"; case CHAT -> "player_chat"; case BLOCK_CHANGE -> "block_change";
            case TICK -> "second"; case START -> "server_start"; case STOP -> "server_stop"; case SAVE -> "server_save";
        };
    }

    /** "join", ":join", "player_join", "JOIN" ... to a type, or null. */
    static ServerEvent.Type type(Object o) {
        String s = String.valueOf(o).trim().replaceFirst("^:", "").toLowerCase(Locale.ROOT);
        for (ServerEvent.Type t : ServerEvent.Type.values()) if (t.id().equals(s) || eventName(t).equals(s)) return t;
        if (s.equals("tick")) return ServerEvent.Type.TICK;
        return null;
    }

    static RTable playerTable(ServerPlayer p) {
        RTable t = new RTable();
        if (p == null) return t;
        t.put("name", p.name()); t.put("uuid", p.uuid().toString()); t.put("op", p.op());
        t.put("x", p.x()); t.put("y", p.y()); t.put("z", p.z());
        return t;
    }

    static RTable eventTable(ServerEvent e) {
        RTable t = new RTable();
        t.put("type", e.type.id());
        if (e.player != null) { t.put("player", e.player.name()); t.put("uuid", e.player.uuid().toString()); t.put("op", e.player.op()); }
        if (e.text != null) t.put("text", e.text);
        if (e.type == ServerEvent.Type.BLOCK_CHANGE) { t.put("x", (long) e.x); t.put("y", (long) e.y); t.put("z", (long) e.z); t.put("block", (long) e.block); t.put("meta", (long) e.meta); }
        if (e.type == ServerEvent.Type.TICK) t.put("ticks", (long) e.x);
        return t;
    }

    static Runtime startRbis(MarshintinePluginManager.Plugin p, ServerContext ctx, MarshintinePluginManager mgr) throws Exception {
        Path cfg = mgr.configDir.resolve(p.name), data = mgr.dataDir.resolve(p.name);
        Files.createDirectories(cfg); Files.createDirectories(data);
        Caps.Set caps = new Caps.Set(List.of(cfg.toAbsolutePath(), data.toAbsolutePath()), List.of(cfg.toAbsolutePath(), data.toAbsolutePath()), List.of(), List.of(), List.of(), false, "plugin:" + p.name);
        PrintStream out = new PrintStream(new LineLog(ctx), true, StandardCharsets.UTF_8);
        Interpreter in = new Interpreter(out, out, false);
        ScriptHost h = new ScriptHost(ctx, in, caps);
        in.globals.define("server", h.module());
        String text = Files.readString(p.path, StandardCharsets.UTF_8);
        h.sandboxed(() -> in.runProgram(new Source(p.path.getFileName().toString(), p.path, text)));
        // RBIScript's own `on event(...)` handlers hear every server event too
        for (ServerEvent.Type t : ServerEvent.Type.values()) ctx.on(t, e -> { if (h.forward) h.sandboxed(() -> in.events.send(eventName(e.type), List.of(eventTable(e)))); });
        return () -> { try { in.shutdown(); } catch (Throwable ignored) { } };
    }

    /** What a script plugin's {@code server} global does. */
    static final class ScriptHost {
        final ServerContext ctx; final Interpreter in; final Caps.Set caps;
        ServerEvent current;
        boolean forward = true;
        ScriptHost(ServerContext ctx, Interpreter in, Caps.Set caps) { this.ctx = ctx; this.in = in; this.caps = caps; }

        <T> T sandboxed(Supplier<T> s) {
            try { return Caps.with(List.of(caps), s); }
            catch (RbisException e) { throw new IllegalStateException(e.error.kind + " at line " + e.error.line + ": " + e.error.message); }
        }

        PluginConfig cfg(Object file) { return file == null ? ctx.config() : ctx.config(String.valueOf(file)); }

        RModule module() {
            RModule m = new RModule("server", "Marshintine server plugin API (sandboxed)");
            m.val("version", ctx.serverVersion());
            m.val("api", (long) ctx.apiVersion());
            m.val("name", ctx.pluginName());
            m.fn("log", ca -> { ctx.log(ca.str(0)); return null; });
            m.fn("broadcast", ca -> { ctx.broadcast(ca.str(0)); return null; });
            m.fn("tell", ca -> { ServerPlayer p = ctx.player(ca.str(0)); if (p != null) ctx.tell(p.uuid(), ca.str(1)); return p != null; });
            m.fn("kick", ca -> { ServerPlayer p = ctx.player(ca.str(0)); if (p != null) ctx.kick(p.uuid(), ca.size() > 1 ? ca.str(1) : ""); return p != null; });
            m.fn("players", ca -> { RTable t = new RTable(); for (ServerPlayer p : ctx.players()) t.arr.add(playerTable(p)); return t; });
            m.fn("player", ca -> { ServerPlayer p = ctx.player(ca.str(0)); return p == null ? null : playerTable(p); });
            m.fn("run", ca -> ctx.runCommand(ca.str(0)));
            m.fn("get_block", ca -> (long) ctx.getBlock((int) ca.integer(0), (int) ca.integer(1), (int) ca.integer(2)));
            m.fn("set_block", ca -> { ctx.setBlock((int) ca.integer(0), (int) ca.integer(1), (int) ca.integer(2), (int) ca.integer(3), ca.size() > 4 ? (int) ca.integer(4) : 0); return null; });
            m.fn("ticks", ca -> ctx.worldTicks());
            m.fn("rule", ca -> ctx.gameRule(ca.str(0)));
            m.fn("cancel", ca -> { if (current != null) current.cancel(); return null; });
            m.fn("config_get", ca -> {
                PluginConfig c = cfg(ca.named("file", null));
                String k = ca.str(0); Object d = ca.size() > 1 ? ca.get(1) : null;
                if (d instanceof Long l) return (long) c.getInt(k, (int) (long) l);
                if (d instanceof Double v) return c.getDouble(k, v);
                if (d instanceof Boolean b) return c.getBool(k, b);
                return c.getString(k, d == null ? "" : String.valueOf(d));
            });
            m.fn("config_set", ca -> { cfg(ca.named("file", null)).set(ca.str(0), ca.get(1)); return null; });
            m.fn("on", ca -> {
                ServerEvent.Type t = type(ca.get(0));
                if (t == null) throw new IllegalArgumentException("unknown event " + ca.get(0) + " (join, leave, chat, block_change, tick, start, stop, save)");
                Object fn = ca.fnArg(1);
                ctx.on(t, e -> {
                    ServerEvent before = current; current = e;
                    try { Object r = sandboxed(() -> in.call(fn, eventTable(e))); if (Boolean.FALSE.equals(r)) e.cancel(); }
                    finally { current = before; }
                });
                return null;
            });
            m.fn("command", ca -> {
                String name = ca.str(0), usage = ca.size() > 2 ? ca.str(1) : "";
                Object fn = ca.fnArg(ca.size() > 2 ? 2 : 1);
                boolean op = Boolean.TRUE.equals(ca.named("op_only", false));
                ctx.command(name, usage, op, (sender, args) -> {
                    RTable a = new RTable(); for (String s : args) a.arr.add(s);
                    Object r = sandboxed(() -> in.call(fn, sender == null ? "" : sender.name(), a));   /* "" from the console */
                    return r == null ? null : String.valueOf(r);
                });
                return null;
            });
            m.fn("every", ca -> { Object fn = ca.fnArg(1); return (long) ctx.every((int) ca.integer(0), () -> sandboxed(() -> in.call(fn))); });
            m.fn("later", ca -> { Object fn = ca.fnArg(1); return (long) ctx.later((int) ca.integer(0), () -> sandboxed(() -> in.call(fn))); });
            m.fn("cancel_task", ca -> { ctx.cancelTask((int) ca.integer(0)); return null; });
            return m;
        }
    }

    /** print() in a plugin goes to the server log, one line at a time. */
    static final class LineLog extends OutputStream {
        final ServerContext ctx; final ByteArrayOutputStream buf = new ByteArrayOutputStream();
        LineLog(ServerContext ctx) { this.ctx = ctx; }
        @Override public synchronized void write(int b) { if (b == '\n') flushLine(); else if (buf.size() < 4096) buf.write(b); }
        @Override public synchronized void flush() { if (buf.size() > 0) flushLine(); }
        void flushLine() { String s = buf.toString(StandardCharsets.UTF_8).replace("\r", ""); buf.reset(); if (!s.isBlank()) ctx.log(s); }
        @Override public void close() throws IOException { flush(); }
    }
}
