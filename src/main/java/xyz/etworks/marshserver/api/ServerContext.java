package xyz.etworks.marshserver.api;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** What a plugin can do. One per plugin; everything it registers is removed when the plugin is disabled. */
public interface ServerContext {
    /** A command handler: returns the reply (may be null). {@code sender} is null for the console and web panel. */
    @FunctionalInterface interface Command { String run(ServerPlayer sender, String[] args) throws Exception; }

    String pluginName();
    String serverVersion();
    int apiVersion();

    /** Writes a line to the server log, tagged with the plugin's name. */
    void log(String message);
    /** {@code plugins/config/<name>/config.rbis}: created from the plugin's defaults on first use. */
    PluginConfig config();
    /** Another file in the plugin's config folder, e.g. {@code config("messages.rbis")}. */
    PluginConfig config(String fileName);
    /** {@code plugins/data/<name>/}: the plugin's own folder for anything else it keeps. */
    Path dataFolder();

    /** Adds a command players (with {@code /name}) and the console can run. {@code opOnly}: operators and the console only. */
    void command(String name, String usage, boolean opOnly, Command handler);
    /** Listens for an event; listeners run on the server thread in the order they were added. */
    void on(ServerEvent.Type type, Consumer<ServerEvent> listener);

    /** Runs a task on the server thread after {@code ticks} (20 a second); returns an id for {@link #cancelTask}. */
    int later(int ticks, Runnable task);
    /** Runs a task every {@code ticks}. */
    int every(int ticks, Runnable task);
    void cancelTask(int id);

    List<ServerPlayer> players();
    ServerPlayer player(String name);
    /** Sends a line to everyone (colour codes with &amp; work). */
    void broadcast(String message);
    void tell(UUID player, String message);
    void kick(UUID player, String reason);
    /** Runs a console command as if typed at the console (for example "time day"), returning its reply. */
    String runCommand(String line);

    /** The block at a loaded cell, by its own id (0 when not loaded): a flattened id, an unstated block's own id (Basalt is 349, since Alpha v0.1.173), or a legacy id. */
    int getBlock(int x, int y, int z);
    /** Places a block. For an unstated block's own id, meta is the state within that block (0 for its default). */
    void setBlock(int x, int y, int z, int block, int meta);
    long worldTicks();
    /** A game rule's value as text ("true", "3"), or null for an unknown rule. */
    String gameRule(String name);
}
