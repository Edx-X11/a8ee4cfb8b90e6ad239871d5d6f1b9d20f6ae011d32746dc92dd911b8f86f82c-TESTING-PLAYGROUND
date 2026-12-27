package xyz.etworks.marshserver.api;

import java.util.UUID;

/** A player on the server, as plugins see them. {@code op} is true for server operators. */
public record ServerPlayer(UUID uuid, String name, boolean op, double x, double y, double z) {
    @Override public String toString() { return name; }
}
