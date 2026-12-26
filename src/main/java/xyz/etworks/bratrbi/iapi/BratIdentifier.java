package xyz.etworks.bratrbi.iapi;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * BratRBI-iAPI: a namespaced name such as {@code marshintine:rose_torch} or {@code mymod:glow_jar}. A name given
 * without a namespace belongs to the game ({@code marshintine}). Namespaces and paths are lower case; paths may hold
 * {@code a-z 0-9 _ - . /}.
 */
public record BratIdentifier(String namespace, String path) implements Comparable<BratIdentifier> {
    public static final String GAME = "marshintine";
    private static final Pattern NS = Pattern.compile("[a-z0-9_.-]+"), PATH = Pattern.compile("[a-z0-9_./-]+");

    public BratIdentifier {
        if (namespace == null || !NS.matcher(namespace).matches()) throw new IllegalArgumentException("bad namespace: " + namespace);
        if (path == null || !PATH.matcher(path).matches()) throw new IllegalArgumentException("bad path: " + path);
    }

    /** Parses {@code ns:path} or a bare {@code path} (the game's namespace); case is folded. */
    public static BratIdentifier of(String text) {
        String t = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        int c = t.indexOf(':');
        return c < 0 ? new BratIdentifier(GAME, t) : new BratIdentifier(t.substring(0, c), t.substring(c + 1));
    }

    public static BratIdentifier of(String namespace, String path) { return new BratIdentifier(namespace, path); }

    /** Like {@link #of(String)} but gives null instead of throwing. */
    public static BratIdentifier tryOf(String text) {
        try { return of(text); } catch (IllegalArgumentException e) { return null; }
    }

    @Override public String toString() { return namespace + ":" + path; }
    @Override public int compareTo(BratIdentifier o) { int c = namespace.compareTo(o.namespace); return c != 0 ? c : path.compareTo(o.path); }
}
