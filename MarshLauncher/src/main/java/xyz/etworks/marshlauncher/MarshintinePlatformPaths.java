package xyz.etworks.marshlauncher;

import java.nio.file.*;
import java.util.*;

/**
 * Where Marshintine and MarshLauncher keep their data, the same way on every operating system (Alpha v0.1.8,
 * finished in v0.1.10; MarshLauncher keeps an identical copy):
 * <ul>
 *   <li>Windows: {@code %APPDATA%\Marshintine}</li>
 *   <li>macOS: {@code ~/Library/Application Support/Marshintine}</li>
 *   <li>Linux and others: {@code $XDG_DATA_HOME/Marshintine}, else {@code ~/.local/share/Marshintine}</li>
 *   <li>Portable (the {@code --portable} argument, or a {@code portable.txt} file next to the program): the program's
 *       own folder, so everything travels on a USB stick.</li>
 * </ul>
 * {@code MARSHINTINE_HOME} overrides all of these. Paths are always built with {@link Path#resolve}, never with
 * hard-coded separators.
 */
public final class MarshintinePlatformPaths {
    private MarshintinePlatformPaths() {}

    public enum Os { WINDOWS, MACOS, LINUX, OTHER, FREEBSD }   // FREEBSD appended in v0.1.18 (LWJGL ships natives-freebsd for amd64)

    public static Os os() { return os(System.getProperty("os.name", "")); }

    public static Os os(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("win")) return Os.WINDOWS;
        if (n.contains("mac") || n.contains("darwin")) return Os.MACOS;
        if (n.contains("linux")) return Os.LINUX;
        if (n.contains("freebsd") || n.contains("bsd")) return Os.FREEBSD;   // FreeBSD (and its kin: data in the XDG folder)
        return Os.OTHER;
    }

    /** The data root for the given facts (pure, for tests). */
    public static Path root(Os os, Map<String, String> env, String userHome, boolean portable, Path programDir) {
        String home = env.get("MARSHINTINE_HOME");
        if (home != null && !home.isBlank()) return Paths.get(home);
        if (portable) return programDir;
        Path h = Paths.get(userHome == null ? "." : userHome);
        return switch (os) {
            case WINDOWS -> { String app = env.get("APPDATA"); yield (app != null && !app.isBlank() ? Paths.get(app) : h.resolve("AppData").resolve("Roaming")).resolve("Marshintine"); }
            case MACOS -> h.resolve("Library").resolve("Application Support").resolve("Marshintine");
            default -> { String x = env.get("XDG_DATA_HOME"); yield (x != null && !x.isBlank() ? Paths.get(x) : h.resolve(".local").resolve("share")).resolve("Marshintine"); }
        };
    }

    /** The data root of this run. */
    public static Path root(String[] args) {
        Path program = programDir();
        List<String> a = Arrays.asList(args == null ? new String[0] : args);
        boolean portable = a.contains("--portable") || Files.exists(program.resolve("portable.txt"))
            || (hasLegacyData(program) && !a.contains("--migrate-data"));
        return root(os(), System.getenv(), System.getProperty("user.home"), portable, program);
    }

    /**
     * True when the program folder already holds saves from before v0.1.10 ({@code realms/} with something in it, or
     * {@code save/realms_index.txt}) that have not been moved yet. Such a folder keeps being used as the data root,
     * so updating never hides anybody's worlds; {@code --migrate-data} copies them to the OS folder instead.
     */
    public static boolean hasLegacyData(Path program) {
        if (Files.exists(program.resolve(MOVED_MARKER))) return false;
        if (Files.isRegularFile(program.resolve("save").resolve("realms_index.txt"))) return true;
        Path r = program.resolve("realms");
        if (!Files.isDirectory(r)) return false;
        try (var s = Files.list(r)) { return s.findAny().isPresent(); } catch (Exception e) { return false; }
    }

    /** Written into the program folder once its saves were copied to the OS data folder. */
    public static final String MOVED_MARKER = "data_moved.txt";
    /** What {@link #migrate} copies: the player's own files, never the game's data, scripts or mods. */
    public static final String[] USER_ENTRIES = {"realms", "save", "screenshots", "skins", "profiles", "options.properties"};

    /**
     * Copies the player's saves from an old program folder into a new data root (v0.1.10). Nothing is moved or
     * deleted, and a file that already exists at the target is left alone, so running it twice is harmless.
     * Writes {@link #MOVED_MARKER} into {@code from} afterwards. Returns the number of files copied.
     */
    public static int migrate(Path from, Path to) throws java.io.IOException {
        if (from.toAbsolutePath().normalize().equals(to.toAbsolutePath().normalize())) return 0;
        int n = 0;
        for (String e : USER_ENTRIES) {
            Path src = from.resolve(e);
            if (!Files.exists(src)) continue;
            List<Path> all;
            try (var w = Files.walk(src)) { all = w.toList(); }
            for (Path p : all) {
                Path dst = to.resolve(from.relativize(p).toString());
                if (Files.isDirectory(p)) { Files.createDirectories(dst); continue; }
                if (Files.exists(dst)) continue;
                Files.createDirectories(dst.getParent());
                Files.copy(p, dst, StandardCopyOption.COPY_ATTRIBUTES);
                n++;
            }
        }
        Files.writeString(from.resolve(MOVED_MARKER), "Saves were copied to " + to.toAbsolutePath() + System.lineSeparator()
            + "The originals here were left untouched; delete them yourself once you are happy." + System.lineSeparator(), java.nio.charset.StandardCharsets.UTF_8);
        return n;
    }

    private static volatile Path active;

    /** Works out the data root for this run once (copying old saves first when {@code --migrate-data} is given). */
    public static synchronized Path init(String[] args) {
        if (active != null) return active;
        Path program = programDir();
        boolean migrate = args != null && Arrays.asList(args).contains("--migrate-data") && hasLegacyData(program);
        Path r = root(args);
        try {
            Files.createDirectories(r);
            if (migrate) System.out.println("[PATHS] copied " + migrate(program, r) + " save files to " + r);
        } catch (Exception e) { System.err.println("[PATHS] " + e.getMessage()); }
        active = r;
        System.out.println("[PATHS] data root: " + r.toAbsolutePath() + " (" + os() + ")");
        return r;
    }

    /** The data root chosen by {@link #init}, or the program folder when nothing called it (tests, tools). */
    public static Path active() { Path a = active; return a == null ? programDir() : a; }
    /** The data root chosen by {@link #init}, or {@code fallback} when nothing called it. */
    public static Path dataFor(Path fallback) { Path a = active; return a == null ? fallback : a; }

    /** The folder the program runs from (the working directory when started from Gradle or a script). */
    public static Path programDir() { return Paths.get("").toAbsolutePath().normalize(); }

    public static Path profiles(Path root) { return root.resolve("profiles"); }
    public static Path realms(Path root) { return root.resolve("realms"); }
    public static Path logs(Path root) { return root.resolve("logs"); }
    public static Path updates(Path root) { return root.resolve("updates"); }
    public static Path screenshots(Path root) { return root.resolve("screenshots"); }
    public static Path backups(Path root) { return root.resolve("backups"); }
}
