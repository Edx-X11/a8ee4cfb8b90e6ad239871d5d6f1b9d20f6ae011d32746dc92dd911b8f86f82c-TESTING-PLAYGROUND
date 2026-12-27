package xyz.etworks.marshintine;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Alpha v0.1.168: data packs, for one realm (its {@code datapacks/} folder) or a whole server. A pack changes the
 * game's data without code: loot tables, recipes, blocks and items, biomes, structures, mobs, quests, the starter kit
 * and the default game rules.
 *
 * <p>A pack is a folder, or a {@code .rbipack} (a zip of one), holding:
 * <pre>
 * pack.rbijson            {"pack": {"name": "...", "description": "...", "version": "1.0", "game_min": "0.1.168", "game_max": ""}}
 * data/*.rbis             RBIScript data files (as in the game's own data/)
 * data/*.rbijson          the same in JSON (see {@link #toRbis})
 * data/RBI_loot_tables/   loot tables (.rbis or .rbijson)
 * scripts/                behaviour scripts (.rbis)
 * </pre>
 * A loose {@code .rbis} or {@code .rbijson} file straight in {@code datapacks/} is a one-file pack. Packs load in name
 * order after the game's own files and mods, so a pack can replace or add to anything they define. Names listed in
 * {@code datapacks/disabled.txt} are skipped; a pack whose {@code game_max} is older than the game is skipped as
 * outdated. JSON files are turned into RBIScript in the pack's {@code .generated/} folder, so a mistake is reported
 * with the file and line like any data file.
 */
public final class MarshintineDataPacks {
    private MarshintineDataPacks() {}

    public static final String DIR = "datapacks", MANIFEST = "pack.rbijson";

    /** One pack: where it is and what it says about itself; {@code why} is set when it isn't loaded. */
    public static final class Pack {
        public final String name; public final Path source, dir;
        public String description = "", version = "1.0", gameMin = "", gameMax = "", why = "";
        public final Map<String, Object> ruleDefaults = new LinkedHashMap<>();
        public final List<int[]> starterKit = new ArrayList<>();
        Pack(String name, Path source, Path dir) { this.name = name; this.source = source; this.dir = dir; }
        public boolean loaded() { return why.isEmpty(); }
        @Override public String toString() { return name + " " + version; }
    }

    private static volatile List<Pack> active = List.of();
    private static volatile Path activeDir;

    public static List<Pack> active() { return active; }
    public static Path activeDir() { return activeDir; }

    /** The game's version number ("0.1.168"). */
    static String gameVersion() { return MarshintineVersion.NAME.replaceFirst("^[^0-9]*", ""); }

    /**
     * Finds the packs in a {@code datapacks/} folder and makes them the active ones (null: none). Returns them all,
     * loaded or not. The caller reloads the game's data afterwards ({@link MarshintineRbisHost#reload()}).
     */
    public static synchronized List<Pack> activate(Path datapacksDir) {
        activeDir = datapacksDir;
        List<Pack> all = scan(datapacksDir, gameVersion());
        List<Pack> on = new ArrayList<>();
        for (Pack p : all) if (p.loaded()) on.add(p);
        active = List.copyOf(on);
        return all;
    }

    public static synchronized void deactivate() { active = List.of(); activeDir = null; }

    /** True when any pack is active (so the data needs reloading when they go). */
    public static boolean any() { return !active.isEmpty(); }

    /** Every pack in a folder, in name order. */
    public static List<Pack> scan(Path dir, String gameVersion) {
        List<Pack> out = new ArrayList<>();
        if (dir == null || !Files.isDirectory(dir)) return out;
        List<String> off = new ArrayList<>();
        try { Path f = dir.resolve("disabled.txt"); if (Files.isRegularFile(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) { String t = l.replaceFirst("#.*", "").trim().toLowerCase(Locale.ROOT); if (!t.isEmpty()) off.add(t); } }
        catch (IOException ignored) { }
        List<Path> entries = new ArrayList<>();
        try (DirectoryStream<Path> s = Files.newDirectoryStream(dir)) { for (Path p : s) entries.add(p); } catch (IOException ignored) { }
        entries.sort(null);
        Path unpacked = dir.resolve(".unpacked");
        for (Path p : entries) {
            String fn = p.getFileName().toString(), low = fn.toLowerCase(Locale.ROOT);
            if (fn.startsWith(".") || low.equals("disabled.txt") || low.equals("readme.txt")) continue;
            Pack pk;
            if (Files.isDirectory(p)) pk = new Pack(clean(fn), p, p);
            else if (low.endsWith(".rbipack") || low.endsWith(".zip")) {
                String name = clean(fn.substring(0, fn.lastIndexOf('.')));
                Path into = unpacked.resolve(name);
                pk = new Pack(name, p, into);
                try { unzip(p, into); } catch (IOException e) { pk.why = "not a readable .rbipack: " + e.getMessage(); out.add(pk); continue; }
            } else if (low.endsWith(".rbis") || low.endsWith(".rbijson")) {
                String name = clean(fn.substring(0, fn.lastIndexOf('.')));
                Path into = unpacked.resolve("_" + name);
                pk = new Pack(name, p, into);
                try { MarshintineModCrates.deleteTree(into); Files.createDirectories(into.resolve("data")); Files.copy(p, into.resolve("data").resolve(fn), StandardCopyOption.REPLACE_EXISTING); }
                catch (IOException e) { pk.why = "could not read: " + e.getMessage(); out.add(pk); continue; }
            } else continue;
            readManifest(pk);
            if (pk.why.isEmpty() && off.contains(pk.name)) pk.why = "switched off in disabled.txt";
            if (pk.why.isEmpty() && !pk.gameMin.isBlank() && MarshintinePluginManager.compareVersions(gameVersion, pk.gameMin) < 0) pk.why = "needs Marshintine " + pk.gameMin + " or newer";
            if (pk.why.isEmpty() && !pk.gameMax.isBlank() && MarshintinePluginManager.compareVersions(gameVersion, pk.gameMax) > 0) pk.why = "outdated: made for Marshintine up to " + pk.gameMax;
            if (pk.why.isEmpty()) try { generate(pk); } catch (IOException | RuntimeException e) { pk.why = "a JSON file could not be read: " + e.getMessage(); }
            out.add(pk);
        }
        return out;
    }

    static String clean(String s) { String t = s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_"); return t.length() > 48 ? t.substring(0, 48) : t; }

    static void readManifest(Pack pk) {
        Path m = pk.dir.resolve(MANIFEST);
        if (!Files.isRegularFile(m)) return;
        try {
            Object o = Json.parse(Files.readString(m, StandardCharsets.UTF_8));
            if (!(o instanceof Map<?, ?> top)) { pk.why = MANIFEST + " is not a JSON object"; return; }
            Object info = top.containsKey("pack") ? top.get("pack") : top;
            if (info instanceof Map<?, ?> mi) {
                if (mi.get("description") != null) pk.description = String.valueOf(mi.get("description"));
                if (mi.get("version") != null) pk.version = String.valueOf(mi.get("version"));
                if (mi.get("game_min") != null) pk.gameMin = String.valueOf(mi.get("game_min"));
                if (mi.get("game_max") != null) pk.gameMax = String.valueOf(mi.get("game_max"));
            }
        } catch (IOException | RuntimeException e) { pk.why = MANIFEST + ": " + e.getMessage(); }
    }

    /** Unpacks a .rbipack into a folder (emptied first); entries that would land outside it are skipped. */
    static void unzip(Path zip, Path into) throws IOException {
        MarshintineModCrates.deleteTree(into);
        Files.createDirectories(into);
        Path root = into.toAbsolutePath().normalize();
        long total = 0;
        try (InputStream raw = Files.newInputStream(zip); ZipInputStream in = new ZipInputStream(raw)) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                Path out = root.resolve(e.getName().replace('\\', '/')).normalize();
                if (!out.startsWith(root)) continue;
                if (e.isDirectory()) { Files.createDirectories(out); continue; }
                Files.createDirectories(out.getParent());
                total += Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                if (total > 256L << 20) throw new IOException("bigger than 256 MB unpacked");
            }
        }
        // a zip of a folder: use the folder inside
        try (Stream<Path> s = Files.list(into)) {
            List<Path> top = s.toList();
            if (top.size() == 1 && Files.isDirectory(top.get(0)) && !Files.exists(into.resolve(MANIFEST)) && !Files.exists(into.resolve("data"))) {
                Path inner = top.get(0), tmp = into.resolveSibling(into.getFileName() + ".tmp");
                MarshintineModCrates.deleteTree(tmp);
                Files.move(inner, tmp);
                MarshintineModCrates.deleteTree(into);
                Files.move(tmp, into);
            }
        }
    }

    /** Turns the pack's .rbijson files into .rbis in .generated/ (keeping the folder they were in). */
    static void generate(Pack pk) throws IOException {
        Path gen = pk.dir.resolve(".generated");
        MarshintineModCrates.deleteTree(gen);
        for (String sub : new String[]{"data", "scripts"}) {
            Path d = pk.dir.resolve(sub);
            if (!Files.isDirectory(d)) continue;
            List<Path> js;
            try (Stream<Path> s = Files.walk(d)) { js = s.filter(p -> Files.isRegularFile(p) && p.toString().toLowerCase(Locale.ROOT).endsWith(".rbijson")).sorted().toList(); }
            for (Path j : js) {
                Path rel = pk.dir.relativize(j);
                String relName = rel.toString().replace('\\', '/');
                Object doc = Json.parse(Files.readString(j, StandardCharsets.UTF_8));
                collectExtras(pk, doc);
                String code = toRbis(doc, relName);
                Path out = gen.resolve(rel.toString().replaceAll("(?i)\\.rbijson$", ".rbis"));
                Files.createDirectories(out.getParent());
                Files.writeString(out, code, StandardCharsets.UTF_8);
            }
        }
    }

    /** "game_rules" and "starter_kit" are read by the game itself, not by RBIScript. */
    @SuppressWarnings("unchecked")
    static void collectExtras(Pack pk, Object doc) {
        if (!(doc instanceof Map<?, ?> m)) return;
        if (m.get("game_rules") instanceof Map<?, ?> r) for (Map.Entry<?, ?> e : r.entrySet()) pk.ruleDefaults.put(String.valueOf(e.getKey()), e.getValue());
        if (m.get("starter_kit") instanceof List<?> l) for (Object o : l) if (o instanceof Map<?, ?> it && it.get("item") instanceof Number id) {
            int c = it.get("count") instanceof Number cn ? cn.intValue() : 1;
            if (c > 0 && c <= 64 * 36) pk.starterKit.add(new int[]{id.intValue(), c});
        }
    }

    // ------------------------------------------------------------------------------------------
    // .rbijson -> .rbis
    // ------------------------------------------------------------------------------------------

    /**
     * A .rbijson document as RBIScript. The document is an object whose keys say what each part is:
     * <pre>
     * "blocks": [ {...}, ... ]          game.register_blocks([...])
     * "items": [ ... ]                  game.register_items([...])
     * "loot_tables": [ {"id", "rolls", "entries"} ]       game.loot_table(id, rolls:, entries:)
     * "loot_inject": [ {"id", "entries", "bonus_rolls"} ] game.loot_inject(id, entries:, bonus_rolls:)
     * "recipes" / "biomes" / "structures" / "mobs" / "quests" / ... : [ {"id": ..., ...} ]   game.recipe(id, {...}) etc.
     *     (any of the game's data kinds, singular or plural: biome, structure, worldgen, ore, achievement, recipe,
     *     trades, tool_tier, harvest, feature, atmosphere, mob, quest, poi, item_def, particle, light_source ...)
     * "game_rules": {"keepInventory": true}   defaults for new realms (read by the game)
     * "starter_kit": [ {"item": 13, "count": 6} ]   added to a new player's kit (read by the game)
     * </pre>
     * Unknown keys are an error, so a typo is reported instead of silently doing nothing.
     */
    public static String toRbis(Object doc, String source) {
        if (!(doc instanceof Map<?, ?> m)) throw new IllegalArgumentException(source + ": the top of a .rbijson file is an object {...}");
        StringBuilder b = new StringBuilder("// generated from " + source + " (edit that file, not this one)\n");
        for (Map.Entry<?, ?> e : m.entrySet()) {
            String key = String.valueOf(e.getKey()); Object v = e.getValue();
            switch (key) {
                case "pack", "game_rules", "starter_kit", "$schema", "comment", "_comment" -> { }
                case "blocks" -> b.append("game.register_blocks(").append(lit(list(v, key, source))).append(")\n");
                case "items" -> b.append("game.register_items(").append(lit(list(v, key, source))).append(")\n");
                case "loot_tables", "loot_table" -> {
                    for (Object o : list(v, key, source)) {
                        Map<?, ?> t = obj(o, key, source);
                        b.append("game.loot_table(").append(lit(req(t, "id", key, source))).append(", rolls: ").append(lit(t.get("rolls") == null ? 1L : t.get("rolls")))
                         .append(", entries: ").append(lit(t.get("entries") == null ? List.of() : t.get("entries"))).append(")\n");
                    }
                }
                case "loot_inject" -> {
                    for (Object o : list(v, key, source)) {
                        Map<?, ?> t = obj(o, key, source);
                        b.append("game.loot_inject(").append(lit(req(t, "id", key, source))).append(", entries: ").append(lit(t.get("entries") == null ? List.of() : t.get("entries")))
                         .append(", bonus_rolls: ").append(lit(t.get("bonus_rolls") == null ? 0L : t.get("bonus_rolls"))).append(")\n");
                    }
                }
                default -> {
                    String kind = kindOf(key);
                    if (kind == null) throw new IllegalArgumentException(source + ": unknown section \"" + key + "\"");
                    for (Object o : list(v, key, source)) {
                        Map<?, ?> t = obj(o, key, source);
                        Map<Object, Object> rest = new LinkedHashMap<>(t); Object id = rest.remove("id");
                        if (id == null) throw new IllegalArgumentException(source + ": an entry in \"" + key + "\" has no \"id\"");
                        b.append("game.").append(kind).append('(').append(lit(id)).append(", ").append(lit(rest)).append(")\n");
                    }
                }
            }
        }
        return b.toString();
    }

    /** "recipes" -> "recipe", "biome" -> "biome"; null when it isn't a data kind. */
    static String kindOf(String key) {
        for (String k : MarshintineRbisHost.KINDS) if (key.equals(k) || key.equals(k + "s") || (k.endsWith("y") && key.equals(k.substring(0, k.length() - 1) + "ies"))) return k;
        if (key.equals("trades")) return "trades";
        return null;
    }

    static List<?> list(Object v, String key, String source) {
        if (v instanceof List<?> l) return l;
        if (v instanceof Map<?, ?>) return List.of(v);
        throw new IllegalArgumentException(source + ": \"" + key + "\" should be a list [...]");
    }
    static Map<?, ?> obj(Object o, String key, String source) {
        if (o instanceof Map<?, ?> m) return m;
        throw new IllegalArgumentException(source + ": the entries of \"" + key + "\" are objects {...}");
    }
    static Object req(Map<?, ?> t, String f, String key, String source) {
        Object v = t.get(f);
        if (v == null) throw new IllegalArgumentException(source + ": an entry in \"" + key + "\" has no \"" + f + "\"");
        return v;
    }

    /** A JSON value as an RBIScript literal (strings escaped, including { which RBIScript would fill in). */
    static String lit(Object v) {
        if (v == null) return "nil";
        if (v instanceof Boolean || v instanceof Long || v instanceof Integer || v instanceof Short || v instanceof Byte) return String.valueOf(v);
        if (v instanceof Float f) return lit((double) f);
        if (v instanceof Double d) return d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf(d.longValue()) : String.valueOf(d);
        if (v instanceof String s) {
            StringBuilder b = new StringBuilder("\"");
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '"' -> b.append("\\\""); case '\\' -> b.append("\\\\"); case '{' -> b.append("\\{");
                    case '\n' -> b.append("\\n"); case '\t' -> b.append("\\t"); case '\r' -> { }
                    default -> { if (c < 0x20) b.append(String.format("\\u%04x", (int) c)); else b.append(c); }
                }
            }
            return b.append('"').toString();
        }
        if (v instanceof List<?> l) { StringBuilder b = new StringBuilder("["); for (int i = 0; i < l.size(); i++) b.append(i > 0 ? ", " : "").append(lit(l.get(i))); return b.append(']').toString(); }
        if (v instanceof Map<?, ?> m) {
            StringBuilder b = new StringBuilder("{"); boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                String k = String.valueOf(e.getKey());
                b.append(first ? "" : ", ").append(k.matches("[A-Za-z_][A-Za-z0-9_]*") ? k : lit(k)).append(": ").append(lit(e.getValue()));
                first = false;
            }
            return b.append('}').toString();
        }
        return lit(String.valueOf(v));
    }

    // ------------------------------------------------------------------------------------------
    // The game's view
    // ------------------------------------------------------------------------------------------

    /** The active packs' files of a kind ("data", "loot", "scripts"), after the game's own and mods'. */
    public static List<Path> files(String kind) {
        List<Path> out = new ArrayList<>();
        for (Pack p : active) {
            for (Path base : new Path[]{p.dir, p.dir.resolve(".generated")}) {
                Path d = switch (kind) { case "data" -> base.resolve("data"); case "loot" -> base.resolve("data").resolve("RBI_loot_tables"); default -> base.resolve("scripts"); };
                if (!Files.isDirectory(d)) continue;
                boolean recursive = !kind.equals("data");
                try (Stream<Path> s = recursive ? Files.walk(d) : Files.list(d)) { s.filter(f -> Files.isRegularFile(f) && f.toString().endsWith(".rbis")).sorted().forEach(out::add); }
                catch (IOException ignored) { }
            }
        }
        return out;
    }

    /** The default game rules the active packs ask for (later packs win). */
    public static Map<String, Object> ruleDefaults() { Map<String, Object> m = new LinkedHashMap<>(); for (Pack p : active) m.putAll(p.ruleDefaults); return m; }

    /** Extra starter-kit items from the active packs. */
    public static List<int[]> starterKit() { List<int[]> l = new ArrayList<>(); for (Pack p : active) l.addAll(p.starterKit); return l; }

    /** A short line for the log or chat. */
    public static String summary(List<Pack> all) {
        if (all.isEmpty()) return "no data packs";
        StringBuilder b = new StringBuilder();
        long on = all.stream().filter(Pack::loaded).count();
        b.append(on).append(" of ").append(all.size()).append(" data pack").append(all.size() == 1 ? "" : "s").append(" loaded");
        for (Pack p : all) if (!p.loaded()) b.append("; ").append(p.name).append(": ").append(p.why);
        return b.toString();
    }

    /** Writes datapacks/README.txt once, so the folder explains itself. */
    public static void writeReadme(Path dir) {
        try {
            Files.createDirectories(dir);
            Path f = dir.resolve("README.txt");
            if (Files.exists(f)) return;
            MarshintineRegionStorage.writeAtomic(f, List.of(
                "Marshintine data packs for this world (v0.1.168)",
                "",
                "Put packs here: folders or .rbipack files (a zip of a folder), or single .rbis / .rbijson files.",
                "A pack holds pack.rbijson (its name, version and game versions), data/ (.rbis or .rbijson),",
                "data/RBI_loot_tables/ and scripts/. Packs load in name order, after the game's own data and mods.",
                "Write a pack's name in disabled.txt to switch it off. See the wiki page Data Packs."));
        } catch (IOException ignored) { }
    }

    // ------------------------------------------------------------------------------------------
    // A small JSON reader (numbers are Long or Double)
    // ------------------------------------------------------------------------------------------

    public static final class Json {
        final String s; int i;
        private Json(String s) { this.s = s; }
        public static Object parse(String text) {
            Json j = new Json(text.startsWith("\uFEFF") ? text.substring(1) : text);
            j.ws(); Object v = j.value(); j.ws();
            if (j.i != j.s.length()) throw j.err("unexpected text after the end");
            return v;
        }
        IllegalArgumentException err(String m) {
            int line = 1, col = 1; for (int k = 0; k < Math.min(i, s.length()); k++) { if (s.charAt(k) == '\n') { line++; col = 1; } else col++; }
            return new IllegalArgumentException("line " + line + ", column " + col + ": " + m);
        }
        void ws() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') i++;
                else if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') { while (i < s.length() && s.charAt(i) != '\n') i++; }   // // comments are allowed
                else break;
            }
        }
        Object value() {
            if (i >= s.length()) throw err("the file ends too soon");
            char c = s.charAt(i);
            switch (c) {
                case '{' -> {
                    i++; Map<String, Object> m = new LinkedHashMap<>(); ws();
                    if (peek('}')) { i++; return m; }
                    while (true) {
                        ws(); if (!peek('"')) throw err("expected a \"key\"");
                        String k = string(); ws(); if (!peek(':')) throw err("expected : after \"" + k + "\""); i++; ws();
                        m.put(k, value()); ws();
                        if (peek(',')) { i++; ws(); if (peek('}')) { i++; return m; } continue; }
                        if (peek('}')) { i++; return m; }
                        throw err("expected , or }");
                    }
                }
                case '[' -> {
                    i++; List<Object> l = new ArrayList<>(); ws();
                    if (peek(']')) { i++; return l; }
                    while (true) {
                        ws(); l.add(value()); ws();
                        if (peek(',')) { i++; ws(); if (peek(']')) { i++; return l; } continue; }
                        if (peek(']')) { i++; return l; }
                        throw err("expected , or ]");
                    }
                }
                case '"' -> { return string(); }
                default -> {
                    if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
                    if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
                    if (s.startsWith("null", i)) { i += 4; return null; }
                    int st = i;
                    while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
                    String n = s.substring(st, i);
                    if (n.isEmpty()) throw err("unexpected '" + c + "'");
                    try { return n.matches("-?\\d+") && n.length() < 19 ? (Object) Long.parseLong(n) : (Object) Double.parseDouble(n); }
                    catch (NumberFormatException e) { throw err("bad number " + n); }
                }
            }
        }
        boolean peek(char c) { return i < s.length() && s.charAt(i) == c; }
        String string() {
            i++; StringBuilder b = new StringBuilder();
            while (true) {
                if (i >= s.length()) throw err("a string is never closed");
                char c = s.charAt(i++);
                if (c == '"') return b.toString();
                if (c != '\\') { b.append(c); continue; }
                if (i >= s.length()) throw err("a string is never closed");
                char e = s.charAt(i++);
                switch (e) {
                    case 'n' -> b.append('\n'); case 't' -> b.append('\t'); case 'r' -> b.append('\r'); case 'b' -> b.append('\b'); case 'f' -> b.append('\f');
                    case 'u' -> { if (i + 4 > s.length()) throw err("bad \\u escape"); b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                    default -> b.append(e);
                }
            }
        }
    }
}
