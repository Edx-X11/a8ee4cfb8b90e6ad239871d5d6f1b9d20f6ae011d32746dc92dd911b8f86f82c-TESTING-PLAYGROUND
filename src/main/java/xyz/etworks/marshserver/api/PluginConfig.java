package xyz.etworks.marshserver.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A plugin's settings file: RBIScript-style {@code key: value} lines, with {@code //} comments kept as written.
 * Values are numbers, true/false, "quoted text" or [lists]. Dotted keys group settings ({@code spawn.radius: 16}).
 *
 * <p>Reading a key that is missing gives the default passed in and adds it to the file, so a plugin's first run
 * writes a complete config the owner can edit, and a newer version of a plugin adds its new settings without
 * touching the owner's values.
 */
public final class PluginConfig {
    private static final Pattern LINE = Pattern.compile("^\\s*([A-Za-z0-9_.-]+)\\s*[:=]\\s*(.*?)\\s*,?\\s*(//.*)?$");
    private final Path file;
    private final Map<String, String> values = new LinkedHashMap<>();
    private final List<String> lines = new ArrayList<>();
    private boolean dirty;

    public PluginConfig(Path file) { this.file = file; reload(); }

    public Path file() { return file; }

    /** Reads the file again (owners may edit it while the server runs). */
    public synchronized void reload() {
        values.clear(); lines.clear(); dirty = false;
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String l : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                lines.add(l);
                String code = stripComment(l);
                Matcher m = LINE.matcher(code);
                if (m.matches()) values.put(m.group(1), m.group(2).trim());
            }
        } catch (IOException e) { /* unreadable: defaults */ }
    }

    static String stripComment(String l) {
        boolean q = false;
        for (int i = 0; i + 1 < l.length(); i++) {
            char c = l.charAt(i);
            if (c == '"' && (i == 0 || l.charAt(i - 1) != '\\')) q = !q;
            else if (!q && c == '/' && l.charAt(i + 1) == '/') return l.substring(0, i);
        }
        return l;
    }

    public synchronized boolean has(String key) { return values.containsKey(key); }
    public synchronized List<String> keys() { return new ArrayList<>(values.keySet()); }

    /** The raw text of a value (quotes removed), or null. */
    public synchronized String raw(String key) {
        String v = values.get(key);
        if (v == null) return null;
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) return v.substring(1, v.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        return v;
    }

    public String getString(String key, String def) { String r = raw(key); if (r == null) { put(key, quote(def), null); return def; } return r; }
    public int getInt(String key, int def) { String r = raw(key); if (r != null) try { return (int) Double.parseDouble(r); } catch (NumberFormatException ignored) { return def; } put(key, String.valueOf(def), null); return def; }
    public double getDouble(String key, double def) { String r = raw(key); if (r != null) try { return Double.parseDouble(r); } catch (NumberFormatException ignored) { return def; } put(key, String.valueOf(def), null); return def; }
    public boolean getBool(String key, boolean def) { String r = raw(key); if (r != null) return r.equalsIgnoreCase("true") || r.equals("1") || r.equalsIgnoreCase("yes"); put(key, String.valueOf(def), null); return def; }
    public List<String> getList(String key, List<String> def) {
        String r = raw(key);
        if (r == null) { StringBuilder b = new StringBuilder("["); for (int i = 0; i < def.size(); i++) b.append(i > 0 ? ", " : "").append(quote(def.get(i))); put(key, b.append(']').toString(), null); return new ArrayList<>(def); }
        List<String> out = new ArrayList<>();
        String s = r.trim();
        if (s.startsWith("[") && s.endsWith("]")) s = s.substring(1, s.length() - 1);
        for (String p : s.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) { String t = p.trim(); if (t.isEmpty()) continue; if (t.startsWith("\"") && t.endsWith("\"") && t.length() >= 2) t = t.substring(1, t.length() - 1); out.add(t); }
        return out;
    }

    /** Sets a value (text is quoted, numbers and true/false are kept as they are) and saves. */
    public void set(String key, Object value) {
        String v = value instanceof Number || value instanceof Boolean ? String.valueOf(value) : quote(String.valueOf(value));
        put(key, v, null);
        save();
    }

    /** Adds a value with a comment if it is missing (for writing a commented default config). */
    public void define(String key, Object def, String comment) {
        if (has(key)) return;
        put(key, def instanceof Number || def instanceof Boolean ? String.valueOf(def) : quote(String.valueOf(def)), comment);
    }

    private synchronized void put(String key, String v, String comment) {
        if (!key.matches("[A-Za-z0-9_.-]+")) throw new IllegalArgumentException("bad config key: " + key);
        boolean had = values.containsKey(key);
        values.put(key, v);
        String text = key + ": " + v + (comment == null ? "" : "   // " + comment);
        if (had) {
            for (int i = 0; i < lines.size(); i++) {
                Matcher m = LINE.matcher(stripComment(lines.get(i)));
                if (m.matches() && m.group(1).equals(key)) { String tail = lines.get(i).substring(stripComment(lines.get(i)).length()); lines.set(i, key + ": " + v + (tail.isBlank() ? "" : "   " + tail.trim())); break; }
            }
        } else lines.add(text);
        dirty = true;
    }

    /** Writes the file if anything changed (a temporary file moved into place). */
    public synchronized void save() {
        if (!dirty || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            try { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
            catch (IOException e) { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            dirty = false;
        } catch (IOException e) { /* the server logs nothing here: config writes are best-effort */ }
    }

    static String quote(String s) { return "\"" + (s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"")) + "\""; }
}
