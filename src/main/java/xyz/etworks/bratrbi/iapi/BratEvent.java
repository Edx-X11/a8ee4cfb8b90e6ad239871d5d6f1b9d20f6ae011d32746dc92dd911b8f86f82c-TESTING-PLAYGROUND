package xyz.etworks.bratrbi.iapi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * BratRBI-iAPI: one event that mods listen to. Listeners run in priority order (lower first; equal priorities in the
 * order they registered). A listener that throws is reported and skipped, so one broken mod never stops the others.
 *
 * <pre>{@code
 * BratEvents.LIGHT_SOURCES.register(lights -> lights.colour("mymod:glow_jar", 0x66CCFF));
 * }</pre>
 *
 * @param <T> what each listener is handed when the event fires
 */
public final class BratEvent<T> {
    private record Entry<T>(int priority, int order, String owner, Consumer<T> listener) {}

    public static final int EARLY = -100, NORMAL = 0, LATE = 100;

    private final String name;
    private final List<Entry<T>> listeners = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private int order;

    public BratEvent(String name) { this.name = name; }

    public String name() { return name; }

    public void register(Consumer<T> listener) { register(NORMAL, BratRBI.currentOwner(), listener); }

    public void register(int priority, Consumer<T> listener) { register(priority, BratRBI.currentOwner(), listener); }

    public synchronized void register(int priority, String owner, Consumer<T> listener) {
        if (listener == null) return;
        listeners.add(new Entry<>(priority, order++, owner == null ? "?" : owner, listener));
        listeners.sort((a, b) -> a.priority != b.priority ? Integer.compare(a.priority, b.priority) : Integer.compare(a.order, b.order));
    }

    /** Hands {@code value} to every listener; returns how many ran without throwing. */
    public int fire(T value) {
        List<Entry<T>> now;
        synchronized (this) { now = List.copyOf(listeners); }
        int ok = 0;
        for (Entry<T> e : now) {
            try { e.listener.accept(value); ok++; }
            catch (RuntimeException | LinkageError ex) {
                String p = name + ": " + e.owner + " failed: " + ex;
                synchronized (this) { problems.add(p); }
                System.out.println("[BratRBI-iAPI] " + p);
            }
        }
        return ok;
    }

    public synchronized int size() { return listeners.size(); }
    public synchronized List<String> problems() { return List.copyOf(problems); }

    /** Drops every listener a given owner registered (used when a mod is reloaded). */
    public synchronized void removeOwner(String owner) { listeners.removeIf(e -> e.owner.equals(owner)); }
}
