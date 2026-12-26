package xyz.etworks.bratrbi.iapi;

import java.util.*;

/**
 * BratRBI-iAPI: names mapped to things, in the order they were added. Entries are append-only: a name, once taken,
 * keeps its thing and its number until the game shuts down, so save files and networked ids never shift. After
 * {@link #freeze()} (the end of start-up) nothing more can be added.
 */
public final class BratRegistry<T> implements Iterable<Map.Entry<BratIdentifier, T>> {
    private final String name;
    private final LinkedHashMap<BratIdentifier, T> byId = new LinkedHashMap<>();
    private final List<BratIdentifier> order = new ArrayList<>();
    private boolean frozen;

    public BratRegistry(String name) { this.name = name; }

    public String name() { return name; }

    /** Adds a thing under a name; throws if the name is taken or the registry is frozen. Returns its number. */
    public synchronized int register(BratIdentifier id, T value) {
        Objects.requireNonNull(id, "id"); Objects.requireNonNull(value, "value");
        if (frozen) throw new IllegalStateException(name + " is frozen; register during start-up (" + id + ")");
        if (byId.containsKey(id)) throw new IllegalArgumentException(name + " already has " + id);
        byId.put(id, value); order.add(id);
        return order.size() - 1;
    }

    public int register(String id, T value) { return register(BratIdentifier.of(id), value); }

    public synchronized T get(BratIdentifier id) { return byId.get(id); }
    public T get(String id) { BratIdentifier i = BratIdentifier.tryOf(id); return i == null ? null : get(i); }
    public synchronized boolean contains(BratIdentifier id) { return byId.containsKey(id); }
    public synchronized int indexOf(BratIdentifier id) { return order.indexOf(id); }
    public synchronized BratIdentifier idAt(int index) { return index >= 0 && index < order.size() ? order.get(index) : null; }
    public synchronized int size() { return order.size(); }
    public synchronized boolean frozen() { return frozen; }
    public synchronized void freeze() { frozen = true; }

    @Override public synchronized Iterator<Map.Entry<BratIdentifier, T>> iterator() { return List.copyOf(byId.entrySet()).iterator(); }
}
