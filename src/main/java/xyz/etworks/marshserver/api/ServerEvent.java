package xyz.etworks.marshserver.api;

/**
 * Something that happened on the server. Listeners for a cancellable event may {@link #cancel()} it: a cancelled
 * chat line is not sent, a cancelled block change is undone for the player who made it.
 */
public final class ServerEvent {
    public enum Type {
        START(false), STOP(false), JOIN(false), LEAVE(false), CHAT(true), BLOCK_CHANGE(true), TICK(false), SAVE(false);
        public final boolean cancellable;
        Type(boolean c) { cancellable = c; }
        /** The name scripts use: "join", "block_change", ... */
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public final Type type;
    /** The player it concerns, or null (START, STOP, TICK, SAVE). */
    public final ServerPlayer player;
    /** CHAT: the message. */
    public final String text;
    /** BLOCK_CHANGE: where, and the block and state being set (0 = removed). TICK: x is the tick count. */
    public final int x, y, z, block, meta;
    private boolean cancelled;

    public ServerEvent(Type type, ServerPlayer player, String text, int x, int y, int z, int block, int meta) {
        this.type = type; this.player = player; this.text = text; this.x = x; this.y = y; this.z = z; this.block = block; this.meta = meta;
    }
    public static ServerEvent of(Type t, ServerPlayer p) { return new ServerEvent(t, p, null, 0, 0, 0, 0, 0); }

    public void cancel() { if (type.cancellable) cancelled = true; }
    public boolean cancelled() { return cancelled; }
}
