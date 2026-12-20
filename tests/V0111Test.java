package xyz.etworks.marshintine;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;
import xyz.etworks.marshlauncher.*;

/** Alpha v0.1.11 checks: packaging scripts, the launcher as entry point, and self-hosted signed updates with rollback. */
public class V0111Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj")), LAUNCHER = Paths.get(TestPaths.p("/home/claude/work/launcher"));

    public static void main(String[] a) throws Exception {
        packaging(); entryPoint(); versions(); config(); updates(); server();
        System.out.println(fails == 0 ? "ALL V0111 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void packaging() throws Exception {
        Path p = ROOT.resolve("packaging");
        String sh = Files.readString(p.resolve("package.sh")), ps = Files.readString(p.resolve("package.ps1")), g = Files.readString(ROOT.resolve("build.gradle"));
        check(sh.contains("jlink") && sh.contains("jpackage --type app-image") && sh.contains("--main-jar marshlauncher.jar"), "package.sh builds a jlink runtime and a jpackage image with MarshLauncher as the entry point");
        check(sh.contains("tar -C") && sh.contains("--type deb") && sh.contains("appimagetool") && sh.contains("AppRun"), "Linux: tar.gz, .deb and AppImage");
        check(sh.contains("--type dmg") && sh.contains("NSHighResolutionCapable") && sh.contains("LSMinimumSystemVersion") && sh.contains("CFBundleShortVersionString") && sh.contains("LSApplicationCategoryType"), "macOS: .app with the Info.plist keys, and .dmg");
        check(ps.contains("Compress-Archive") && ps.contains("--type $t") && ps.contains("\"exe\", \"msi\"") && ps.contains("--win-upgrade-uuid"), "Windows: zip, exe and msi");
        check(g.contains("tasks.register('stageGame'") && g.contains("version.txt") && Files.readString(LAUNCHER.resolve("build.gradle.kts")).contains("stageLauncher"), "Gradle stages the game and the launcher for packaging");
        for (String i : new String[]{"marshintine.png", "marshintine.ico", "marshintine.icns"}) check(Files.size(p.resolve("icons").resolve(i)) > 1000, "icon " + i + " exists");
        check(!sh.contains("\r") && sh.startsWith("#!/usr/bin/env bash"), "package.sh uses LF line endings");
        check(Files.exists(p.resolve("README.md")), "packaging/README.md explains the outputs and publishing");
    }

    static void entryPoint() throws Exception {
        var m = MarshLauncherApp.class.getDeclaredMethod("findGameDir", Path.class, Path.class); m.setAccessible(true);
        Path app = Files.createTempDirectory("v0111app"); Files.createDirectories(app.resolve("game/lib")); Files.writeString(app.resolve("game/lib/marshintine.jar"), "x");
        check(m.invoke(null, app, Paths.get("/somewhere/else")).equals(app.resolve("game")), "a packaged launcher finds the game in <app>/game");
        Path src = Files.createTempDirectory("v0111src"); Files.createDirectories(src.resolve("MarshLauncher")); Files.writeString(src.resolve("build.gradle"), "version = '0.1.11'");
        check(m.invoke(null, null, src.resolve("MarshLauncher")).equals(src), "from a source checkout the game is one folder up");
        List<String> mac = GameStarter.commandLine(app.resolve("game"), List.of("--portable"), xyz.etworks.marshlauncher.MarshintinePlatformPaths.Os.MACOS, Paths.get("/jdk"));
        check(mac.contains("-XstartOnFirstThread") && mac.contains("xyz.etworks.marshintine.MarshintineSafeLauncher") && mac.contains("--portable"), "the launcher starts the packaged game through the safe launcher");
    }

    static void versions() throws Exception {
        check(MarshintineUpdater.compareVersions("0.1.10", "0.1.9") > 0 && MarshintineUpdater.compareVersions("0.1.9", "0.1.10") < 0 && MarshintineUpdater.compareVersions("1.0", "1.0.0") == 0, "versions compare as numbers");
        Path gd = Files.createTempDirectory("v0111ver");
        Files.writeString(gd.resolve("build.gradle"), "plugins {}\nversion = '0.1.11'\n");
        check(MarshintineUpdater.currentVersion(gd).equals("0.1.11"), "the installed version comes from build.gradle in a checkout");
        Files.writeString(gd.resolve("version.txt"), "0.1.12\n");
        check(MarshintineUpdater.currentVersion(gd).equals("0.1.12"), "and from version.txt in a packaged build");
        check(MarshintineUpdater.currentVersion(ROOT).equals(MarshintineVersion.NUMBER), "build.gradle and MarshintineVersion agree (" + MarshintineVersion.NUMBER + ")");
    }

    static void config() throws Exception {
        Path d = Files.createTempDirectory("v0111cfg");
        MarshintineUpdater.Config c = new MarshintineUpdater.Config();
        c.updateUrl = "https://updates.example.org/marsh/"; c.channel = "beta"; c.trustedKey = "MCowBQYDK2VwAyEA"; c.autoCheck = false;
        c.save(d);
        String txt = Files.readString(d.resolve("launcher_config.rbis"));
        MarshintineUpdater.Config r = MarshintineUpdater.Config.load(d);
        check(txt.contains("game.launcher(\"marshlauncher:config\"") && r.updateUrl.equals(c.updateUrl) && r.channel.equals("beta") && r.trustedKey.equals(c.trustedKey) && !r.autoCheck, "launcher_config.rbis keeps the update address, channel, key and auto-check");
        Process pr = new ProcessBuilder("java", "-jar", TestPaths.p("/home/claude/work/libs/rbis.jar"), "--no-color", "check", d.resolve("launcher_config.rbis").toString()).redirectErrorStream(true).start();
        String out = new String(pr.getInputStream().readAllBytes(), StandardCharsets.UTF_8); pr.waitFor();
        check(pr.exitValue() == 0, "launcher_config.rbis passes rbis check" + (pr.exitValue() == 0 ? "" : ": " + out.trim()));
        check(MarshintineUpdater.Config.load(Files.createTempDirectory("v0111none")).channel.equals("stable"), "no config means the stable channel and no address");
    }

    static KeyPair kp;

    static Path game() throws Exception {
        Path g = Files.createTempDirectory("v0111game");
        Files.createDirectories(g.resolve("lib")); Files.createDirectories(g.resolve("data")); Files.createDirectories(g.resolve("realms/valley_1a"));
        Files.writeString(g.resolve("lib/marshintine.jar"), "old jar");
        Files.writeString(g.resolve("data/items.rbis"), "old items");
        Files.writeString(g.resolve("data/legacy.rbis"), "to be removed");
        Files.writeString(g.resolve("realms/valley_1a/realm.dat"), "seed=26");
        Files.writeString(g.resolve("version.txt"), "0.1.11\n");
        return g;
    }

    static void updates() throws Exception {
        kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        String pub = MarshintineIdentity.b64(kp.getPublic().getEncoded());
        Path g = game(), data = Files.createTempDirectory("v0111data"), dir = Files.createTempDirectory("v0111crates");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("lib/marshintine.jar", "new jar".getBytes()); files.put("data/items.rbis", "new items".getBytes()); files.put("data/new_biome.rbis", "fresh".getBytes());
        Path crate = dir.resolve("p.rbicrate");
        MarshintineUpdater.pack(crate, "0.1.12", "0.1.10", files, List.of("data/legacy.rbis"), kp.getPrivate());
        MarshintineUpdater.Patch p = MarshintineUpdater.read(crate, pub, false);
        check(p.signed && p.version.equals("0.1.12") && p.files.size() == 3 && p.delete.equals(List.of("data/legacy.rbis")), "a packed patch is read back, signed, with its files and deletions");
        check(MarshintineIdentity.readCrateFiles(crate).containsKey("files/patch.rbis"), "a patch is an ordinary .rbicrate");

        MarshintineUpdater.Result r = MarshintineUpdater.install(p, g, data);
        check(r.from().equals("0.1.11") && r.to().equals("0.1.12") && Files.readString(g.resolve("lib/marshintine.jar")).equals("new jar") && Files.readString(g.resolve("data/new_biome.rbis")).equals("fresh")
                && !Files.exists(g.resolve("data/legacy.rbis")) && MarshintineUpdater.currentVersion(g).equals("0.1.12"), "installing writes new files, deletes old ones and bumps version.txt");
        check(Files.readString(r.backup().resolve("files/lib/marshintine.jar")).equals("old jar") && Files.readString(r.backup().resolve("files/data/legacy.rbis")).equals("to be removed"), "everything replaced or deleted was backed up first");
        check(Files.readString(g.resolve("realms/valley_1a/realm.dat")).equals("seed=26"), "worlds are untouched");
        check(MarshintineUpdater.history(data).stream().anyMatch(l -> l.contains("installed 0.1.12") && l.contains("(signed)")), "the install is written to the update history");

        Path rb = MarshintineUpdater.rollback(g, data);
        check(rb != null && Files.readString(g.resolve("lib/marshintine.jar")).equals("old jar") && Files.readString(g.resolve("data/legacy.rbis")).equals("to be removed") && !Files.exists(g.resolve("data/new_biome.rbis"))
                && MarshintineUpdater.currentVersion(g).equals("0.1.11"), "Roll back puts every file and the version back");
        check(MarshintineUpdater.rollback(g, data) == null, "a second roll back has nothing left to undo");

        // refusals
        KeyPair other = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        check(refused(() -> MarshintineUpdater.read(crate, MarshintineIdentity.b64(other.getPublic().getEncoded()), false), "does not match"), "a patch signed by someone else is refused");
        Path unsigned = dir.resolve("u.rbicrate");
        MarshintineUpdater.pack(unsigned, "0.1.12", "", files, List.of(), null);
        check(refused(() -> MarshintineUpdater.read(unsigned, pub, false), "not signed"), "an unsigned patch is refused by default");
        check(!MarshintineUpdater.read(unsigned, pub, true).signed, "and allowed only when the player says so (still hash-checked)");
        Path tampered = dir.resolve("t.rbicrate");
        retext(crate, tampered, "files/game/data/items.rbis", "evil items");
        check(refused(() -> MarshintineUpdater.read(tampered, pub, false), "changed"), "a changed file inside a signed patch is caught by its hash");
        check(refused(() -> { MarshintineUpdater.pack(dir.resolve("x.rbicrate"), "9", "", Map.of("../../evil.sh", new byte[1]), List.of(), kp.getPrivate()); return null; }, "unsafe"), "paths may not leave the game folder");
        check(refused(() -> { MarshintineUpdater.pack(dir.resolve("y.rbicrate"), "9", "", Map.of("realms/valley_1a/realm.dat", new byte[1]), List.of(), kp.getPrivate()); return null; }, "player data"), "a patch may not touch worlds");
        check(refused(() -> { MarshintineUpdater.pack(dir.resolve("z.rbicrate"), "9", "", Map.of("src/main/resources/textures/terrain_atlas.png", new byte[1]), List.of(), kp.getPrivate()); return null; }, "atlas"), "a patch may not replace the hand-made atlases");
        MarshintineUpdater.Patch old = MarshintineUpdater.read(crate, pub, false); old.version = "0.1.5";
        check(refused(() -> MarshintineUpdater.install(old, g, data), "older"), "an older patch is refused (roll back instead)");
        MarshintineUpdater.Patch needs = MarshintineUpdater.read(crate, pub, false); needs.requires = "0.2.0";
        check(refused(() -> MarshintineUpdater.install(needs, g, data), "needs"), "a patch for a newer base version is refused");
        Map<String, byte[]> col = MarshintineUpdater.collect(ROOT, null);
        check(col.keySet().stream().anyMatch(k -> k.startsWith("data/")) && col.keySet().stream().noneMatch(k -> k.endsWith("terrain_atlas.png") || k.startsWith("realms/")), "collect ships game data but never atlases or worlds");

        // a failure half-way is undone at once
        Path g2 = game();
        Files.createDirectories(g2.resolve("data/blocker.rbis"));   // a folder where the patch wants a file
        Map<String, byte[]> f3 = new LinkedHashMap<>(); f3.put("lib/marshintine.jar", "new jar".getBytes()); f3.put("data/blocker.rbis", "x".getBytes());
        Path c3 = dir.resolve("c3.rbicrate"); MarshintineUpdater.pack(c3, "0.1.12", "", f3, List.of(), kp.getPrivate());
        Files.writeString(g2.resolve("data/blocker.rbis/keep"), "a file inside, so the folder can't be replaced");
        boolean stopped = refused(() -> MarshintineUpdater.install(MarshintineUpdater.read(c3, pub, false), g2, data), "is a folder");
        check(stopped && Files.readString(g2.resolve("lib/marshintine.jar")).equals("old jar"), "a patch that would clash with a folder is stopped before anything is written");
        // a write that fails half-way is undone at once
        Path g3 = game(), c4 = dir.resolve("c4.rbicrate");
        Map<String, byte[]> f5 = new LinkedHashMap<>(); f5.put("lib/marshintine.jar", "new jar".getBytes()); f5.put("data/items.rbis", "new".getBytes()); f5.put("data/brand_new.rbis", "n".getBytes());
        MarshintineUpdater.pack(c4, "0.1.12", "", f5, List.of("data/legacy.rbis"), kp.getPrivate());
        MarshintineUpdater.afterWrite = n -> { if (n == 3) throw new IllegalStateException("disk full (simulated)"); };
        boolean undone;
        try { undone = refused(() -> MarshintineUpdater.install(MarshintineUpdater.read(c4, pub, false), g3, data), "undone"); } finally { MarshintineUpdater.afterWrite = null; }
        check(undone && Files.readString(g3.resolve("lib/marshintine.jar")).equals("old jar") && Files.readString(g3.resolve("data/items.rbis")).equals("old items") && !Files.exists(g3.resolve("data/brand_new.rbis"))
                && Files.exists(g3.resolve("data/legacy.rbis")) && MarshintineUpdater.currentVersion(g3).equals("0.1.11"), "a failed install puts the old files back");
    }

    static void server() throws Exception {
        String pub = MarshintineIdentity.b64(kp.getPublic().getEncoded());
        Path web = Files.createTempDirectory("v0111web"), data = Files.createTempDirectory("v0111d2"), g = game();
        Path crate = web.resolve("marshintine-0.1.12.rbicrate");
        MarshintineUpdater.pack(crate, "0.1.12", "0.1.10", Map.of("data/items.rbis", "served items".getBytes()), List.of(), kp.getPrivate());
        String sha = MarshintineIdentity.hex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(crate)));
        Files.writeString(web.resolve("stable.rbis"), new MarshintineUpdater.Release("0.1.12", crate.getFileName().toString(), sha, "0.1.10", "Water shaders").toRbis("stable"));
        HttpServer hs = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        hs.createContext("/marsh/", ex -> { Path f = web.resolve(Paths.get(ex.getRequestURI().getPath()).getFileName().toString()); byte[] b = Files.exists(f) ? Files.readAllBytes(f) : new byte[0];
            ex.sendResponseHeaders(Files.exists(f) ? 200 : 404, b.length == 0 ? -1 : b.length); if (b.length > 0) ex.getResponseBody().write(b); ex.close(); });
        hs.start();
        try {
            MarshintineUpdater.Config c = new MarshintineUpdater.Config();
            c.updateUrl = "http://127.0.0.1:" + hs.getAddress().getPort() + "/marsh"; c.trustedKey = pub;
            MarshintineUpdater.Release rel = MarshintineUpdater.check(c, "0.1.11");
            check(rel != null && rel.version().equals("0.1.12") && rel.notes().equals("Water shaders"), "the launcher finds a newer release on a self-hosted server");
            check(MarshintineUpdater.check(c, "0.1.12") == null, "and nothing when it is up to date");
            Path dl = MarshintineUpdater.download(c, rel, data);
            MarshintineUpdater.install(MarshintineUpdater.read(dl, c.trustedKey, false), g, data);
            check(Files.readString(g.resolve("data/items.rbis")).equals("served items") && MarshintineUpdater.currentVersion(g).equals("0.1.12"), "download, verify and install end to end");
            MarshintineUpdater.Release bad = new MarshintineUpdater.Release("0.1.12", rel.crate(), "0".repeat(64), "", "");
            check(refused(() -> MarshintineUpdater.download(c, bad, data), "SHA-256"), "a download that doesn't match the manifest's SHA-256 is thrown away");
            MarshintineUpdater.Config plain = new MarshintineUpdater.Config(); plain.updateUrl = "http://updates.example.org/";
            check(refused(() -> MarshintineUpdater.check(plain, "0.1.11"), "https"), "remote servers must use https");
        } finally { hs.stop(0); }
    }

    interface Act { Object run() throws Exception; }
    static boolean refused(Act a, String why) {
        try { a.run(); return false; } catch (Exception e) { boolean ok = String.valueOf(e.getMessage()).contains(why); if (!ok) System.out.println("   (got: " + e.getMessage() + ")"); return ok; }
    }

    static void retext(Path in, Path out, String name, String text) throws Exception {
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(in)); ZipOutputStream o = new ZipOutputStream(Files.newOutputStream(out))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                byte[] d = z.readAllBytes();
                if (e.getName().equals(name)) d = text.getBytes(StandardCharsets.UTF_8);
                ZipEntry n = new ZipEntry(e.getName());
                if (e.getName().equals("mimetype")) { n.setMethod(ZipEntry.STORED); n.setSize(d.length); CRC32 c = new CRC32(); c.update(d); n.setCrc(c.getValue()); }
                o.putNextEntry(n); o.write(d); o.closeEntry();
            }
        }
    }
}
