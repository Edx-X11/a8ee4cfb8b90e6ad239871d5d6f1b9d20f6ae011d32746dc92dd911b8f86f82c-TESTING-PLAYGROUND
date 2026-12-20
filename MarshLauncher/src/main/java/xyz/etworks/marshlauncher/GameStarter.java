package xyz.etworks.marshlauncher;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Builds the command that starts the game on any operating system, always with {@code java} itself: Gradle is never
 * needed to play (it was the cause of "Unsupported class file major version 69" on Java 25).
 * <ul>
 *   <li><b>Packaged</b> (v0.1.11 images): {@code lib/marshintine.jar} next to the launcher; the bundled runtime's java
 *       (or the one running the launcher) starts the safe launcher with {@code lib/*}.</li>
 *   <li><b>Source checkout</b>: the game's classes from {@code build/marshlauncher/classes} (compiled by the launcher
 *       itself with {@code --release 21} whenever a source file is newer, so any JDK 21-25 works), or Gradle's
 *       {@code build/classes/java/main} when it is up to date and no compiler is around; resources from
 *       {@code src/main/resources}; {@code libs/*.jar} (rbis.jar); and the LWJGL jars for this OS from {@code lib/},
 *       {@code libs/} or the Gradle cache.</li>
 * </ul>
 * On macOS the JVM needs {@code -XstartOnFirstThread} for GLFW windows.
 */
public final class GameStarter {
    private GameStarter() {}

    public static final String MAIN = "xyz.etworks.marshintine.MarshintineSafeLauncher";
    /** Where the launcher keeps the game classes it compiled (never Gradle's folder, so the two don't fight). */
    public static final String OWN_CLASSES = "build/marshlauncher/classes", GRADLE_CLASSES = "build/classes/java/main";
    static final List<String> LWJGL_MODULES = List.of("lwjgl", "lwjgl-glfw", "lwjgl-opengl");

    public static ProcessBuilder command(Path gameDir, List<String> gameArgs) {
        return new ProcessBuilder(commandLine(gameDir, gameArgs, MarshintinePlatformPaths.os(), Paths.get(System.getProperty("java.home"))));
    }

    public static boolean packaged(Path gameDir) { return Files.exists(gameDir.resolve("lib").resolve("marshintine.jar")); }

    static Path javaExe(Path home, MarshintinePlatformPaths.Os os) { return home.resolve("bin").resolve(os == MarshintinePlatformPaths.Os.WINDOWS ? "java.exe" : "java"); }

    public static List<String> commandLine(Path gameDir, List<String> gameArgs, MarshintinePlatformPaths.Os os, Path javaHome) {
        List<String> cmd = new ArrayList<>();
        if (packaged(gameDir)) {
            Path runtime = javaExe(gameDir.resolve("runtime"), os);
            cmd.add((Files.exists(runtime) ? runtime : javaExe(javaHome, os)).toString());
            jvmFlags(cmd, os);
            cmd.add("-cp"); cmd.add(gameDir.resolve("lib").toString() + File.separator + "*");
        } else {
            cmd.add(javaExe(javaHome, os).toString());
            jvmFlags(cmd, os);
            cmd.add("-cp"); cmd.add(join(sourceClasspath(gameDir, os, System.getProperty("os.arch", ""), gradleCaches()), os));
        }
        cmd.add(MAIN);   // crash reports in every build
        cmd.addAll(gameArgs);
        return cmd;
    }

    static void jvmFlags(List<String> cmd, MarshintinePlatformPaths.Os os) {
        if (os == MarshintinePlatformPaths.Os.MACOS) cmd.add("-XstartOnFirstThread");
        cmd.add("-Dfile.encoding=UTF-8");
        cmd.add("--enable-native-access=ALL-UNNAMED");   // LWJGL on Java 22+ (accepted and harmless on 21)
    }

    static String join(List<Path> cp, MarshintinePlatformPaths.Os os) {
        StringJoiner j = new StringJoiner(os == MarshintinePlatformPaths.Os.WINDOWS ? ";" : ":");
        for (Path p : cp) j.add(p.toString());
        return j.toString();
    }

    /** Classes, resources, libs/*.jar and LWJGL for this OS (natives for the other systems are left out). */
    public static List<Path> sourceClasspath(Path gameDir, MarshintinePlatformPaths.Os os, String arch, List<Path> caches) {
        List<Path> cp = new ArrayList<>();
        cp.add(classesDir(gameDir));
        cp.add(gameDir.resolve("src").resolve("main").resolve("resources"));
        Map<String, Path> jars = new LinkedHashMap<>();
        for (Path d : new Path[]{gameDir.resolve("libs"), gameDir.resolve("lib")}) for (Path j : list(d)) if (j.toString().endsWith(".jar")) jars.putIfAbsent(j.getFileName().toString(), j);
        String ver = lwjglVersion(gameDir);
        List<Path> roots = new ArrayList<>(List.of(gameDir.resolve("libs"), gameDir.resolve("lib")));
        for (Path c : caches) roots.add(c.resolve("org.lwjgl"));
        for (Path r : roots) for (Path j : walkJars(r)) {
            String n = j.getFileName().toString();
            if (wantedLwjgl(n, ver, os, arch)) jars.putIfAbsent(n, j);
        }
        cp.addAll(jars.values());
        return cp;
    }

    /** The launcher's own compiled classes when present, else Gradle's. */
    static Path classesDir(Path gameDir) {
        Path own = ownClasses(gameDir);
        if (Files.isDirectory(own.resolve("xyz"))) return own;
        Path g = gameDir.resolve(GRADLE_CLASSES);
        return Files.isDirectory(g) ? g : own;
    }

    /** True for lwjgl / lwjgl-glfw / lwjgl-opengl of this version, plain or with this OS's natives. */
    static boolean wantedLwjgl(String name, String ver, MarshintinePlatformPaths.Os os, String arch) {
        for (String m : LWJGL_MODULES) {
            String base = m + "-" + ver;
            if (name.equals(base + ".jar")) return true;
            if (name.equals(base + "-" + natives(os, arch) + ".jar")) return true;
        }
        return false;
    }

    public static String natives(MarshintinePlatformPaths.Os os, String arch) {
        boolean arm = arch != null && (arch.toLowerCase(Locale.ROOT).contains("aarch64") || arch.toLowerCase(Locale.ROOT).contains("arm64"));
        if (os == MarshintinePlatformPaths.Os.FREEBSD) return "natives-freebsd";   // v0.1.18: amd64 only, as LWJGL ships it
        String base = switch (os) { case WINDOWS -> "natives-windows"; case MACOS -> "natives-macos"; default -> "natives-linux"; };
        return arm ? base + "-arm64" : base;
    }

    /** The {@code lwjglVersion} of the game's build.gradle (3.3.6 when it can't be read). */
    static String lwjglVersion(Path gameDir) {
        try {
            Matcher m = Pattern.compile("lwjglVersion\\s*=\\s*['\"]([0-9.]+)['\"]").matcher(Files.readString(gameDir.resolve("build.gradle")));
            if (m.find()) return m.group(1);
        } catch (IOException ignored) { }
        return "3.3.6";
    }

    /** Gradle's dependency caches ({@code GRADLE_USER_HOME} or {@code ~/.gradle}). */
    static List<Path> gradleCaches() {
        List<Path> l = new ArrayList<>();
        String gh = System.getenv("GRADLE_USER_HOME");
        if (gh != null && !gh.isBlank()) l.add(Paths.get(gh).resolve("caches/modules-2/files-2.1"));
        l.add(Paths.get(System.getProperty("user.home")).resolve(".gradle/caches/modules-2/files-2.1"));
        return l;
    }

    static List<Path> list(Path d) {
        if (!Files.isDirectory(d)) return List.of();
        try (Stream<Path> s = Files.list(d)) { return s.sorted().toList(); } catch (IOException e) { return List.of(); }
    }

    static List<Path> walkJars(Path d) {
        if (!Files.isDirectory(d)) return List.of();
        try (Stream<Path> s = Files.walk(d, 6)) { return s.filter(p -> p.toString().endsWith(".jar")).sorted().toList(); } catch (IOException e) { return List.of(); }
    }

    // ------------------------------------------------------------------------------------------
    // Compiling the game from a source checkout (no Gradle)
    // ------------------------------------------------------------------------------------------

    /** Every .java under src/main/java. */
    static List<Path> sources(Path gameDir) {
        Path src = gameDir.resolve("src/main/java");
        if (!Files.isDirectory(src)) return List.of();
        try (Stream<Path> s = Files.walk(src)) { return s.filter(p -> p.toString().endsWith(".java")).sorted().toList(); } catch (IOException e) { return List.of(); }
    }

    static long newest(List<Path> files) {
        long t = 0;
        for (Path p : files) try { t = Math.max(t, Files.getLastModifiedTime(p).toMillis()); } catch (IOException ignored) { }
        return t;
    }

    /** True when the launcher's classes are missing or older than a source file. */
    public static boolean needsCompile(Path gameDir) {
        if (packaged(gameDir)) return false;
        List<Path> src = sources(gameDir);
        if (src.isEmpty()) return false;
        Path stamp = ownClasses(gameDir).resolve(".stamp");
        try { return !Files.exists(stamp) || Files.getLastModifiedTime(stamp).toMillis() < newest(src); } catch (IOException e) { return true; }
    }

    /**
     * Compiles the game into build/marshlauncher/classes with {@code --release 21} when needed, using the compiler of the
     * JDK running the launcher. Returns null when the classes are ready, else what went wrong.
     */
    public static String ensureCompiled(Path gameDir, Consumer<String> log) {
        if (!needsCompile(gameDir)) return null;
        List<Path> src = sources(gameDir);
        javax.tools.JavaCompiler javac = javax.tools.ToolProvider.getSystemJavaCompiler();
        if (javac == null) {
            Path g = gameDir.resolve(GRADLE_CLASSES);
            if (Files.isDirectory(g) && newestClass(g) >= newest(src)) { log.accept("No Java compiler here (a JRE): using Gradle's up-to-date classes."); return null; }
            return "the game needs compiling, but MarshLauncher is running on a JRE without a compiler: start it with a JDK (21-25)";
        }
        Path out = ownClasses(gameDir);
        try {
            if (!deleteTree(out)) log.accept("Some old class files are locked (OneDrive syncing?): compiling over them.");
            Files.createDirectories(out);
            List<Path> libs = new ArrayList<>();
            for (Path p : sourceClasspath(gameDir, MarshintinePlatformPaths.os(), System.getProperty("os.arch", ""), gradleCaches())) if (p.toString().endsWith(".jar")) libs.add(p);
            List<String> opts = new ArrayList<>(List.of("--release", "21", "-encoding", "UTF-8", "-nowarn", "-Xlint:none", "-proc:none", "-d", out.toString(),
                    "-cp", join(libs, MarshintinePlatformPaths.os())));
            log.accept("Compiling " + src.size() + " game sources for Java 21+ (first time takes a minute)...");
            StringWriter err = new StringWriter();
            try (javax.tools.StandardJavaFileManager fm = javac.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
                var units = fm.getJavaFileObjectsFromPaths(src);
                boolean ok = javac.getTask(new PrintWriter(err), fm, null, opts, null, units).call();
                if (!ok) { String e = err.toString(); return "the game did not compile:\n" + (e.length() > 4000 ? e.substring(0, 4000) + "\n..." : e); }
            }
            Files.writeString(out.resolve(".stamp"), "compiled by MarshLauncher " + MarshLauncherApp.VERSION + " with Java " + System.getProperty("java.version") + "\n");
            Files.setLastModifiedTime(out.resolve(".stamp"), FileTime.fromMillis(System.currentTimeMillis()));
            log.accept("Compiled.");
            return null;
        } catch (Exception e) { return "compiling failed (" + e.getClass().getSimpleName() + "): " + e.getMessage(); }
    }

    static long newestClass(Path dir) {
        try (Stream<Path> s = Files.walk(dir)) { return s.filter(p -> p.toString().endsWith(".class")).mapToLong(p -> { try { return Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0; } }).max().orElse(0); }
        catch (IOException e) { return 0; }
    }

    /**
     * Where the launcher compiles the game. Normally build/marshlauncher/classes inside the game folder; but when the
     * game folder is synced by OneDrive on Windows, thousands of class files churning through the sync locks folders
     * mid-delete (the "compiling failed" error), so the classes go to %LOCALAPPDATA%\Marshintine\classes\<folder hash>.
     */
    static Path ownClasses(Path gameDir) {
        String la = System.getenv("LOCALAPPDATA");
        if (la != null && !la.isBlank() && syncedFolder(gameDir)) {
            String key = Integer.toHexString(gameDir.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT).hashCode());
            return Paths.get(la, "Marshintine", "classes", key);
        }
        return gameDir.resolve(OWN_CLASSES);
    }

    /** True for a folder inside OneDrive (or another sync client's folder that names itself in the path). */
    static boolean syncedFolder(Path gameDir) {
        String p = gameDir.toAbsolutePath().toString().toLowerCase(Locale.ROOT);
        String od = System.getenv("OneDrive");
        return p.contains("onedrive") || (od != null && !od.isBlank() && p.startsWith(od.toLowerCase(Locale.ROOT)));
    }

    /** Deletes a folder tree, retrying briefly; returns false (without throwing) if something stayed locked. */
    static boolean deleteTree(Path p) {
        for (int attempt = 0; attempt < 3; attempt++) {
            if (!Files.exists(p)) return true;
            try (Stream<Path> s = Files.walk(p)) {
                for (Path q : s.sorted(Comparator.reverseOrder()).toList()) { try { Files.deleteIfExists(q); } catch (IOException ignored) { } }
            } catch (IOException | java.io.UncheckedIOException ignored) { }
            if (!Files.exists(p)) return true;
            try { Thread.sleep(250); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
        }
        return !Files.exists(p);
    }

    /**
     * What's missing before the game can start on THIS computer (empty when ready): the LWJGL jars and the natives for
     * the running OS and CPU only. Other systems' natives are a packaging matter ({@link #packagingProblems}).
     */
    public static List<String> problems(Path gameDir, MarshintinePlatformPaths.Os os) {
        return problems(gameDir, os, System.getProperty("os.arch", ""), gradleCaches());
    }

    public static List<String> problems(Path gameDir, MarshintinePlatformPaths.Os os, String arch, List<Path> caches) {
        List<String> p = new ArrayList<>();
        if (packaged(gameDir)) return p;
        List<Path> cp = sourceClasspath(gameDir, os, arch, caches);
        String ver = lwjglVersion(gameDir), nat = natives(os, arch);
        for (String m : LWJGL_MODULES) {
            boolean jar = false, natv = false;
            for (Path c : cp) { String n = c.getFileName().toString(); if (n.equals(m + "-" + ver + ".jar")) jar = true; if (n.equals(m + "-" + ver + "-" + nat + ".jar")) natv = true; }
            if (!jar || !natv) p.add(m + " " + ver + (jar ? "" : " jar") + (natv ? "" : " (" + nat + ")") + " not found in lib/, libs/ or the Gradle cache");
        }
        if (!Files.exists(gameDir.resolve("libs/rbis.jar"))) p.add("libs/rbis.jar is missing");
        return p;
    }

    /** Every native set packaging/ can bundle (Windows, macOS Intel/ARM, Linux x64/ARM). */
    public static final List<String> ALL_NATIVES = List.of("natives-windows", "natives-windows-arm64", "natives-macos", "natives-macos-arm64", "natives-linux", "natives-linux-arm64", "natives-freebsd");

    /** For packaging/ only: which of the given native sets ({@link #ALL_NATIVES} for a full cross-platform build) are missing. */
    public static List<String> packagingProblems(Path gameDir, List<String> targets, List<Path> caches) {
        List<String> p = new ArrayList<>();
        String ver = lwjglVersion(gameDir);
        Set<String> have = new HashSet<>();
        List<Path> roots = new ArrayList<>(List.of(gameDir.resolve("libs"), gameDir.resolve("lib")));
        for (Path c : caches) roots.add(c.resolve("org.lwjgl"));
        for (Path r : roots) for (Path j : walkJars(r)) have.add(j.getFileName().toString());
        for (String t : targets) for (String m : LWJGL_MODULES) if (!have.contains(m + "-" + ver + "-" + t + ".jar")) p.add(m + "-" + ver + "-" + t + ".jar");
        return p;
    }
}
