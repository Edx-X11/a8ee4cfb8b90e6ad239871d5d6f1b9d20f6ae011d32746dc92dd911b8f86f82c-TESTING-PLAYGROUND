package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.10 checks: per-OS data folders, portable mode, save migration, HiDPI/UI scale, natives and starters. */
public class V0110Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj")), LAUNCHER = Paths.get(TestPaths.p("/home/claude/work/launcher"));

    public static void main(String[] a) throws Exception {
        paths(); legacy(); hidpi(); options(); keystore(); build();
        System.out.println(fails == 0 ? "ALL V0110 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void paths() {
        var P = MarshintinePlatformPaths.class;
        Path prog = Paths.get("/opt/marsh");
        check(MarshintinePlatformPaths.os("Windows 11") == MarshintinePlatformPaths.Os.WINDOWS && MarshintinePlatformPaths.os("Mac OS X") == MarshintinePlatformPaths.Os.MACOS
                && MarshintinePlatformPaths.os("Linux") == MarshintinePlatformPaths.Os.LINUX && MarshintinePlatformPaths.os("FreeBSD") == MarshintinePlatformPaths.Os.FREEBSD && MarshintinePlatformPaths.os("Haiku") == MarshintinePlatformPaths.Os.OTHER, "OS names are recognised (FreeBSD has its own entry since v0.1.18)");
        Path w = MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.WINDOWS, Map.of("APPDATA", "C:\\Users\\wolfe\\AppData\\Roaming"), "C:\\Users\\wolfe", false, prog);
        check(w.toString().endsWith("Roaming" + java.io.File.separator + "Marshintine") || w.toString().endsWith("Roaming\\Marshintine"), "Windows uses %APPDATA%\\Marshintine");
        Path m = MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.MACOS, Map.of(), "/Users/ada", false, prog);
        check(m.equals(Paths.get("/Users/ada/Library/Application Support/Marshintine")), "macOS uses ~/Library/Application Support/Marshintine");
        Path l = MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.LINUX, Map.of(), "/home/ada", false, prog);
        Path x = MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.LINUX, Map.of("XDG_DATA_HOME", "/data/xdg"), "/home/ada", false, prog);
        check(l.equals(Paths.get("/home/ada/.local/share/Marshintine")) && x.equals(Paths.get("/data/xdg/Marshintine")), "Linux uses ~/.local/share/Marshintine and honours XDG_DATA_HOME");
        check(MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.LINUX, Map.of(), "/home/ada", true, prog).equals(prog), "--portable keeps everything next to the program");
        check(MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.MACOS, Map.of("MARSHINTINE_HOME", "/srv/m"), "/Users/ada", true, prog).equals(Paths.get("/srv/m")), "MARSHINTINE_HOME overrides everything");
        check(MarshintinePlatformPaths.realms(l).equals(l.resolve("realms")) && MarshintinePlatformPaths.screenshots(l).getFileName().toString().equals("screenshots"), "sub-folders are resolved, never hard-coded");
        check(MarshintinePlatformPaths.dataFor(prog).equals(prog), "without init the game keeps using its own folder (tests and tools)");
    }

    static void legacy() throws Exception {
        Path old = Files.createTempDirectory("v0110old"), neu = Files.createTempDirectory("v0110new");
        check(!MarshintinePlatformPaths.hasLegacyData(old), "an empty program folder has no old saves");
        Files.createDirectories(old.resolve("realms/valley_1a/region"));
        Files.writeString(old.resolve("realms/valley_1a/realm.dat"), "seed=26");
        Files.writeString(old.resolve("realms/valley_1a/region/r.0.0.xla"), "chunks");
        Files.createDirectories(old.resolve("save")); Files.writeString(old.resolve("save/realms_index.txt"), "Valley|v|26|1");
        Files.writeString(old.resolve("options.properties"), "fov=90");
        Files.createDirectories(old.resolve("data")); Files.writeString(old.resolve("data/x.rbis"), "game data");
        check(MarshintinePlatformPaths.hasLegacyData(old), "a folder with realms from before v0.1.10 is detected");
        Files.createDirectories(neu.resolve("realms/valley_1a")); Files.writeString(neu.resolve("realms/valley_1a/realm.dat"), "seed=99 (newer)");
        int n = MarshintinePlatformPaths.migrate(old, neu);
        check(n == 3 && Files.readString(neu.resolve("realms/valley_1a/region/r.0.0.xla")).equals("chunks") && Files.exists(neu.resolve("save/realms_index.txt")) && Files.exists(neu.resolve("options.properties")),
                "migration copies realms, the realm list and options");
        check(Files.readString(neu.resolve("realms/valley_1a/realm.dat")).contains("newer"), "migration never overwrites a file that already exists");
        check(Files.readString(old.resolve("realms/valley_1a/realm.dat")).equals("seed=26") && Files.exists(old.resolve("realms/valley_1a/region/r.0.0.xla")), "the original saves are left untouched");
        check(!Files.exists(neu.resolve("data")), "game data is not copied");
        check(Files.exists(old.resolve(MarshintinePlatformPaths.MOVED_MARKER)) && !MarshintinePlatformPaths.hasLegacyData(old), "the old folder is marked as moved");
        check(MarshintinePlatformPaths.migrate(neu, neu) == 0, "migrating a folder onto itself does nothing");
    }

    static void hidpi() {
        check(MarshintineHiDpi.uiSize(1280, 1f) == 1280 && MarshintineHiDpi.uiSize(1280, 2f) == 640 && MarshintineHiDpi.uiSize(0, 1f) == 1, "UI units follow the window size and the UI scale");
        float before = GameOptions.uiScale;
        GameOptions.uiScale = 1.5f;
        double[] x = {300}, y = {150}; int[] w = {1200}, h = {600};
        MarshintineHiDpi.inUi(x, y, w, h);
        check(Math.abs(x[0] - 200) < 1e-9 && Math.abs(y[0] - 100) < 1e-9 && w[0] == 800 && h[0] == 400, "a click at the centre stays at the centre in UI units");
        GameOptions.uiScale = 9f;
        check(MarshintineHiDpi.uiScale() == 1f, "a broken UI scale falls back to 1");
        GameOptions.uiScale = before;
        MarshintineHiDpi.fbW = 2560; MarshintineHiDpi.winW = 1280;
        check(MarshintineHiDpi.contentScale() == 2.0, "a Retina framebuffer is two pixels per point");
    }

    static void options() throws Exception {
        Path f = Files.createTempFile("v0110opt", ".properties"), keep = GameOptions.file;
        float s = GameOptions.uiScale;
        try {
            GameOptions.file = f; GameOptions.uiScale = 1.25f; GameOptions.save();
            GameOptions.uiScale = 1f; GameOptions.load();
            check(Math.abs(GameOptions.uiScale - 1.25f) < 1e-4, "the UI scale is saved in options.properties");
        } finally { GameOptions.file = keep; GameOptions.uiScale = s; }
    }

    static void keystore() throws Exception {
        check(!MarshintineKeystore.SecretService.sessionBus(Map.of()), "no desktop session bus means no Secret Service (passphrase instead)");
        check(MarshintineKeystore.SecretService.sessionBus(Map.of("DBUS_SESSION_BUS_ADDRESS", "unix:path=/run/user/1000/bus")), "a session bus enables Secret Service");
        check(MarshintineKeystore.usableMode() != null && MarshintineKeystore.describe(MarshintineKeystore.Mode.PASSPHRASE).contains("AES-256-GCM"), "every OS gets a usable key store (headless here: " + MarshintineKeystore.usableMode() + ")");
        Path ks = Files.createTempDirectory("v0110ks").resolve("keys.mks");
        MarshintineKeystore k = MarshintineKeystore.create(ks, MarshintineKeystore.Mode.PASSPHRASE, "heather-gold".toCharArray());
        k.save();
        check(Files.size(ks) > 0, "the passphrase key store is written");
    }

    static void build() throws Exception {
        String g = Files.readString(ROOT.resolve("build.gradle"));
        boolean all = true;
        for (String n : new String[]{"natives-windows", "natives-macos", "natives-macos-arm64", "natives-linux", "natives-linux-arm64"}) all &= g.contains("'" + n + "'");
        check(all && g.contains("lwjglTargets"), "Gradle can bundle LWJGL natives for Windows, macOS and Linux");
        check(g.contains("-XstartOnFirstThread") && Files.readString(LAUNCHER.resolve("src/main/java/xyz/etworks/marshlauncher/GameStarter.java")).contains("-XstartOnFirstThread"), "macOS gets -XstartOnFirstThread from Gradle and the launcher");
        Path sh = ROOT.resolve("uwu.starter.sh");
        String s = Files.exists(sh) ? Files.readString(sh) : "";
        check(s.startsWith("#!/usr/bin/env bash") && !s.contains("\r") && s.contains("terrain_atlas_master.png") && s.contains("gradle"), "uwu.starter.sh exists for macOS/Linux (LF, keeps the atlas master)");
        check(Files.readString(ROOT.resolve("uwu.starter.ps1")).contains("MarshintineSafeLauncher"), "uwu.starter.ps1 still starts the game");
        String a = new String(Files.readAllBytes(ROOT.resolve("src/main/java/xyz/etworks/marshintine/MarshintinePlatformPaths.java")), StandardCharsets.UTF_8).replaceFirst("package [^;]+;", "");
        String b = new String(Files.readAllBytes(LAUNCHER.resolve("src/main/java/xyz/etworks/marshlauncher/MarshintinePlatformPaths.java")), StandardCharsets.UTF_8).replaceFirst("package [^;]+;", "");
        check(a.equals(b), "the launcher's PlatformPaths matches the game's");
        check(Integer.parseInt(MarshintineVersion.NUMBER.split("\\.")[2]) >= 10 || !MarshintineVersion.NUMBER.startsWith("0.1."), "version is Alpha v0.1.10 or later");
    }
}
