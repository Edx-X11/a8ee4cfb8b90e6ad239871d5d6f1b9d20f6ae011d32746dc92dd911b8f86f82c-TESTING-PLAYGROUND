package xyz.etworks.marshintine;

import xyz.etworks.rbiscript.lang.Source;
import xyz.etworks.rbiscript.runtime.Interpreter;
import xyz.etworks.rbiscript.runtime.RbisException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * .rbicrate mod packs (Alpha v0.1.6).
 *
 * <p>Drop {@code .rbicrate} archives into {@code mods/}. On startup and on {@code /reload} every crate is checked and
 * unpacked by RBIScript's own {@code crate} module (rbis.jar: the stored mimetype, the {@code rbi-crate.json} manifest
 * and a SHA-256 for every file), into {@code mods/.mounted/<crate name>/}. A crate that fails the check is skipped with
 * a warning and nothing of it is loaded. The mounted {@code data/*.rbis}, {@code data/RBI_loot_tables/*.rbis} and
 * {@code scripts/*.rbis} load after the base game's files of the same kind, in crate-name order, under the same
 * sandbox and the same checks as the base files.
 *
 * <p>A crate holds its files under {@code files/} exactly as a mod folder would lay them out, e.g.
 * {@code files/data/my_biomes.rbis} and {@code files/scripts/my_quests.rbis}. Make one with
 * {@code rbis -e 'import crate; crate.pack("mymod", "mymod.rbicrate", kind: "generic", name: "My Mod")'}.
 */
public final class MarshintineModCrates {
    private MarshintineModCrates() {}

    public static final String MODS = "mods", MOUNTED = ".mounted";

    /** One mounted crate. */
    public static final class Mounted {
        public final String name; public final Path dir;
        Mounted(String name, Path dir) { this.name = name; this.dir = dir; }
    }

    private static volatile List<Mounted> mounted = List.of();
    private static volatile List<String> problems = List.of();

    public static List<Mounted> mounted() { return mounted; }
    public static List<String> problems() { return problems; }

    /** v0.1.20: crates switched off in the mod manager, listed by file name in {@code mods/disabled.txt}. */
    public static final String DISABLED = "disabled.txt";
    public static java.util.Set<String> disabled(Path root) {
        java.util.Set<String> d = new java.util.TreeSet<>();
        try { Path f = root.resolve(MODS).resolve(DISABLED); if (Files.exists(f)) for (String l : Files.readAllLines(f)) { l = l.trim(); if (!l.isEmpty() && !l.startsWith("#")) d.add(l); } } catch (IOException ignored) { }
        return d;
    }
    public static void setEnabled(Path root, String crateFile, boolean on) throws IOException {
        java.util.Set<String> d = disabled(root);
        if (on) d.remove(crateFile); else d.add(crateFile);
        Files.createDirectories(root.resolve(MODS));
        Files.writeString(root.resolve(MODS).resolve(DISABLED), "# mods switched off in the game's mod manager (v0.1.20)\n" + String.join("\n", d) + "\n");
    }
    /** Every crate file in mods/, sorted. */
    public static List<Path> crateFiles(Path root) {
        try (Stream<Path> s = Files.list(root.resolve(MODS))) {
            return s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rbicrate")).sorted().toList();
        } catch (IOException e) { return List.of(); }
    }

    /** Checks and unpacks every crate in {@code <root>/mods}. Returns the problems found (also kept for the log). */
    public static synchronized List<String> mountAll(Path root) {
        List<Mounted> ok = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        Path mods = root.resolve(MODS);
        Path into = mods.resolve(MOUNTED);
        deleteTree(into);
        if (Files.isDirectory(mods)) {
            List<Path> crates;
            try (Stream<Path> s = Files.list(mods)) {
                crates = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".rbicrate")).sorted().toList();
            } catch (IOException e) { crates = List.of(); }
            java.util.Set<String> off = disabled(root);
            for (Path crate : crates) {
                String file = crate.getFileName().toString();
                if (off.contains(file)) { RbiContentLoader.log("MODS", "Switched off: " + file); continue; }   // v0.1.20 mod manager
                String name = file.substring(0, file.length() - ".rbicrate".length()).replaceAll("[^A-Za-z0-9_.-]", "_");
                Path dest = into.resolve(name);
                String err = unpack(crate, dest);
                if (err == null) ok.add(new Mounted(name, dest));
                else { bad.add("mod " + file + " skipped: " + err); deleteTree(dest); }
            }
        }
        mounted = List.copyOf(ok);
        problems = List.copyOf(bad);
        for (Mounted m : ok) RbiContentLoader.log("MODS", "Mounted " + m.name);
        for (String p : bad) RbiContentLoader.log("MODS", "WARN " + p);
        return bad;
    }

    /** Unpacks one crate with rbis.jar's {@code crate.unpack} (which verifies it first). Returns null or the reason. */
    static String unpack(Path crate, Path dest) {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(buf, true, StandardCharsets.UTF_8);
        Interpreter in = new Interpreter(ps, ps, false);
        try {
            Files.createDirectories(dest.getParent());
            in.globals.define("crate_path", crate.toAbsolutePath().toString());
            in.globals.define("crate_dest", dest.toAbsolutePath().toString());
            String code = "import crate\nlet r = crate.unpack(crate_path, crate_dest)\n";
            in.runProgram(new Source("mods/mount.rbis", null, code));
            return null;
        } catch (RbisException e) {
            return e.error.message;
        } catch (Throwable t) {
            return t.getClass().getSimpleName() + ": " + t.getMessage();
        } finally {
            try { in.shutdown(); } catch (Throwable ignored) { }
        }
    }

    /** The .rbis files of one kind ("data", "loot" or "scripts") from every mounted crate, in load order. */
    public static List<Path> files(String kind) {
        List<Path> out = new ArrayList<>();
        for (Mounted m : mounted) {
            Path dir = switch (kind) {
                case "data" -> m.dir.resolve("data");
                case "loot" -> m.dir.resolve("data").resolve("RBI_loot_tables");
                default -> m.dir.resolve("scripts");
            };
            if (!Files.isDirectory(dir)) continue;
            boolean recursive = !kind.equals("data");
            try (Stream<Path> s = recursive ? Files.walk(dir) : Files.list(dir)) {
                s.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".rbis")).sorted().forEach(out::add);
            } catch (IOException ignored) { }
        }
        return out;
    }

    static void deleteTree(Path p) {
        if (!Files.exists(p)) return;
        try (Stream<Path> s = Files.walk(p)) {
            s.sorted(Comparator.reverseOrder()).forEach(q -> { try { Files.deleteIfExists(q); } catch (IOException ignored) { } });
        } catch (IOException ignored) { }
    }
}
