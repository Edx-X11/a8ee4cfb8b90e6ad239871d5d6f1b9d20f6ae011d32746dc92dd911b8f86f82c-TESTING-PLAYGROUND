package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Alpha v0.1.33: the headless server bundle (headlessmarshintine/), marshintine_server_properties.prop and the
 * dedicated server started from it.
 */
public class V0133ServerTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final Path BUNDLE = ROOT.resolve("headlessmarshintine");

    public static void main(String[] a) throws Exception {
        properties();
        bundle();
        server();
        System.out.println(fails == 0 ? "ALL V0133 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }
    static String file(Path p) throws Exception { return Files.readString(p, StandardCharsets.UTF_8); }

    static void properties() throws Exception {
        MarshintineServerProperties d = MarshintineServerProperties.defaults();
        check(d.port == MarshintineCoop.PORT && d.maxPlayers == 8 && !d.open && !d.whitelist && d.panel && !d.panelPublic && d.panelPort == 25580 && d.keepRadius == 12 && d.autosaveMinutes == 5,
                "defaults: co-op port, 8 players, friends only, panel on this machine only");

        MarshintineServerProperties p = MarshintineServerProperties.defaults();
        p.apply("// a comment\ngame.server_properties({\n  realm: \"Glen Server\",\n  seed: \"4242\",\n  port: 50000,\n  max_players: 12,\n"
                + "  motd: \"Ceud mile failte\",\n  open: true,\n  whitelist: true,\n  whitelisted: [\"Ailsa\", \"brodie\"],\n"
                + "  view_distance: 16,\n  autosave_minutes: 10,\n  panel: false,\n  panel_port: 50001,\n  panel_public: true,\n})\n");
        check(p.warnings.isEmpty(), "a full file reads without warnings " + p.warnings);
        check(p.realm.equals("Glen Server") && p.seed.equals("4242") && p.port == 50000 && p.maxPlayers == 12 && p.motd.equals("Ceud mile failte")
                && p.open && p.whitelist && p.whitelisted.equals(List.of("ailsa", "brodie")) && p.keepRadius == 16 && p.autosaveMinutes == 10
                && !p.panel && p.panelPort == 50001 && p.panelPublic, "every key is read (names are kept lower-case)");

        MarshintineServerProperties bad = MarshintineServerProperties.defaults();
        bad.apply("game.server_properties({ max_players: 99, view_distance: 2, port: 80, colour: \"red\", whitelisted: [\"ok_name\", \"bad name!\", \"waytoolongname_1234\"], open: \"yes\" })");
        check(bad.maxPlayers == 64 && bad.keepRadius == 4, "out-of-range numbers are clamped (99 players -> 64, view 2 -> 4)");
        check(bad.warnings.stream().anyMatch(w -> w.contains("colour")), "an unknown key is reported, not fatal " + bad.warnings);
        check(bad.whitelisted.equals(List.of("ok_name")), "names that can't be player names are dropped from the whitelist");
        check(!bad.open && bad.warnings.size() >= 4, "a wrong type keeps the default and warns (" + bad.warnings.size() + " warnings)");

        MarshintineServerProperties junk = MarshintineServerProperties.defaults();
        try { junk.apply("game.server_properties({ realm: \"unterminated "); } catch (Throwable t) { junk.warnings.add("threw " + t); }
        check(junk.realm.equals("Server Realm") && !junk.warnings.isEmpty() && junk.warnings.stream().noneMatch(w -> w.startsWith("threw")), "a broken file warns and starts with the defaults, never throws");

        MarshintineServerProperties clash = MarshintineServerProperties.defaults();
        clash.apply("game.server_properties({ port: 30000, panel_port: 30000 })");
        check(clash.panelPort == 30001 && clash.warnings.stream().anyMatch(w -> w.contains("panel_port")), "panel and game on the same port: the panel moves up one");

        MarshintineServerProperties long1 = MarshintineServerProperties.defaults();
        long1.apply("game.server_properties({ motd: \"" + "x".repeat(200) + "\" })");
        check(long1.motd.equals(d.motd) && !long1.warnings.isEmpty(), "an over-long MOTD is refused with a warning");

        MarshintineServerProperties o = MarshintineServerProperties.defaults();
        o.override(new String[]{"--server", "--realm", "Hill Fort", "--port", "50500", "--max-players", "3", "--open", "--no-panel", "--seed", "77"});
        check(o.realm.equals("Hill Fort") && o.port == 50500 && o.maxPlayers == 3 && o.open && !o.panel && o.seed.equals("77"), "command-line flags override the file");
        MarshintineDedicatedServer.Options opt = o.options();
        check(opt.realm().equals("Hill Fort") && opt.port() == 50500 && opt.open() && !opt.panel() && opt.seed().equals("77"), "and become the server's start options");

        Path dir = Files.createTempDirectory("props133");
        Path f = dir.resolve(MarshintineServerProperties.FILE_NAME);
        check(MarshintineServerProperties.writeDefault(f) && !MarshintineServerProperties.writeDefault(f), "the first start writes a default file, later starts leave it alone");
        MarshintineServerProperties back = MarshintineServerProperties.load(f);
        check(back.warnings.isEmpty() && back.port == d.port && back.motd.equals(d.motd) && back.realm.equals(d.realm), "the default file reads back as the defaults");
        p.write(f);
        MarshintineServerProperties rt = MarshintineServerProperties.load(f);
        check(rt.warnings.isEmpty() && rt.realm.equals(p.realm) && rt.seed.equals(p.seed) && rt.port == p.port && rt.maxPlayers == p.maxPlayers && rt.motd.equals(p.motd)
                && rt.open == p.open && rt.whitelist == p.whitelist && rt.whitelisted.equals(p.whitelisted) && rt.keepRadius == p.keepRadius
                && rt.autosaveMinutes == p.autosaveMinutes && rt.panel == p.panel && rt.panelPort == p.panelPort && rt.panelPublic == p.panelPublic,
                "write then read gives every setting back");
        MarshintineServerProperties q = MarshintineServerProperties.defaults(); q.motd = "She said \"hello\" \\ bye"; q.write(f);
        check(MarshintineServerProperties.load(f).motd.equals(q.motd), "quotes and backslashes in the MOTD survive a round trip");
        check(MarshintineServerProperties.load(dir.resolve("missing.prop")).warnings.isEmpty(), "a missing file is just the defaults");
        check(MarshintineServerProperties.location(new String[]{"--config", dir.resolve("other.prop").toString()}, ROOT).equals(dir.resolve("other.prop"))
                && MarshintineServerProperties.location(new String[0], dir).equals(f), "--config picks the file; otherwise it sits in the data folder");
        check(Files.readAllLines(f).stream().noneMatch(l -> l.endsWith("\r")) && !file(f).startsWith("\uFEFF"), "the file is plain UTF-8 without a BOM");
    }

    static void bundle() throws Exception {
        for (String n : List.of("README.md", "start-server.sh", "start-server.bat", "start-server.command", MarshintineServerProperties.FILE_NAME,
                "Dockerfile", "Dockerfile.prebuilt", "Dockerfile.dockerignore", "docker-compose.yml", "marshintine-server.service", "marshintine.rc"))
            check(Files.isRegularFile(BUNDLE.resolve(n)), "headlessmarshintine/" + n + " is there");
        MarshintineServerProperties tpl = MarshintineServerProperties.load(BUNDLE.resolve(MarshintineServerProperties.FILE_NAME));
        check(tpl.warnings.isEmpty() && tpl.port == MarshintineCoop.PORT && tpl.maxPlayers == 8, "the shipped settings file reads cleanly as the defaults");
        String sh = file(BUNDLE.resolve("start-server.sh")), bat = file(BUNDLE.resolve("start-server.bat")), cmd = file(BUNDLE.resolve("start-server.command"));
        for (String s : List.of("start-server.sh", "start-server.command", "marshintine.rc")) {
            Process pr = new ProcessBuilder("sh", "-n", BUNDLE.resolve(s).toString()).redirectErrorStream(true).start();
            String out = new String(pr.getInputStream().readAllBytes());
            check(pr.waitFor() == 0, s + " passes sh -n " + out.trim());
        }
        check(sh.startsWith("#!/bin/sh") && sh.contains("MarshintineSafeLauncher --server --portable \"$@\"") && sh.contains("lib/*") && sh.contains("-lt 21") && !sh.contains("\r"),
                "start-server.sh: POSIX sh (works on FreeBSD without bash), checks Java 21, passes flags through, LF endings");
        check(Files.isExecutable(BUNDLE.resolve("start-server.sh")) && Files.isExecutable(BUNDLE.resolve("start-server.command")), "the Unix scripts are executable");
        check(cmd.contains("./start-server.sh"), "start-server.command hands over to start-server.sh");
        check(bat.contains("\r\n") && bat.contains("MarshintineSafeLauncher --server --portable %*") && bat.contains("lib\\*") && bat.contains("cd /d \"%~dp0\""),
                "start-server.bat: CRLF, runs from its own folder, passes flags through");
        String df = file(BUNDLE.resolve("Dockerfile")), dfp = file(BUNDLE.resolve("Dockerfile.prebuilt")), dc = file(BUNDLE.resolve("docker-compose.yml"));
        check(df.contains("FROM eclipse-temurin:21-jdk AS build") && df.contains("stageServer") && df.contains("FROM eclipse-temurin:21-jre"), "Dockerfile: builds with the JDK, runs on the JRE");
        for (String s : List.of(df, dfp))
            check(s.contains("MARSHINTINE_HOME=/data") && s.contains("VOLUME [\"/data\"]") && s.contains("EXPOSE 48320/tcp 25580/tcp") && s.contains("USER marshintine")
                    && s.contains("HEALTHCHECK") && s.contains("--server --panel-public"), "a Dockerfile keeps data in /data, runs unprivileged and checks health");
        check(dc.contains("48320:48320") && dc.contains("127.0.0.1:25580:25580") && dc.contains("marshintine-data:/data") && dc.contains("stdin_open: true")
                && dc.contains("ghcr.io/edx-x11/marshintine-server"), "compose: game port open, panel on localhost only, a data volume, a console");
        check(file(BUNDLE.resolve("marshintine-server.service")).contains("ExecStart=/opt/marshintine/start-server.sh") && file(BUNDLE.resolve("marshintine.rc")).contains("run_rc_command"),
                "service files for systemd and FreeBSD rc.d");
        String gradle = file(ROOT.resolve("build.gradle"));
        check(gradle.contains("tasks.register('stageServer', Sync)") && gradle.contains("from('headlessmarshintine')") && gradle.contains("package/headlessmarshintine"),
                "gradle stageServer gathers the bundle into build/package/headlessmarshintine");
        String readme = file(BUNDLE.resolve("README.md"));
        for (String k : List.of("max_players", "whitelist", "motd", "panel_public", "docker compose", "Java 21", "48320", "--config"))
            check(readme.contains(k), "the server README covers " + k);
        check(src("MarshintineSafeLauncher.java").indexOf("MarshintineDedicatedServer.wanted(args)") < src("MarshintineSafeLauncher.java").indexOf("GameApp")
                || !src("MarshintineSafeLauncher.java").contains("GameApp"), "--server is handled before any window code loads");
        check(MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.LINUX, Map.of("MARSHINTINE_HOME", "/data"), "/home/x", false, Paths.get("/opt/marshintine")).equals(Paths.get("/data")),
                "MARSHINTINE_HOME (set in the Docker image) puts realms and settings in /data");
        check(MarshintinePlatformPaths.root(MarshintinePlatformPaths.Os.LINUX, Map.of(), "/home/x", true, Paths.get("/srv/mt")).equals(Paths.get("/srv/mt")),
                "--portable (set by the start scripts) keeps everything in the server folder");
    }

    static void server() throws Exception {
        Path tmp = Files.createTempDirectory("srv133");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
        MarshintineDedicatedServer srv = null;
        List<MarshintineCoop> clients = new ArrayList<>();
        try {
            Path propFile = tmp.resolve(MarshintineServerProperties.FILE_NAME);
            Files.writeString(propFile, "game.server_properties({ realm: \"Glen 133\", seed: \"133\", max_players: 1, motd: \"Welcome to Glen 133\", open: true, whitelist: true, whitelisted: [\"Ailsa\"], panel: false, autosave_minutes: 1 })\n");
            MarshintineServerProperties props = MarshintineServerProperties.load(propFile);
            props.override(new String[]{"--port", "0"});
            check(props.warnings.isEmpty(), "the test settings read cleanly " + props.warnings);
            MarshintineDedicatedServer.Options o = props.options();
            o = new MarshintineDedicatedServer.Options(o.realm(), o.seed(), 0, 0, o.open(), o.panelPublic(), o.panel());
            MarshintineSession hs = V018Test.sess("Keeper"), a = V018Test.sess("Ailsa"), b = V018Test.sess("Brodie");
            srv = new MarshintineDedicatedServer(ROOT, o, hs, props);
            srv.propFile = propFile;
            check(srv.coop.maxGuests == 1 && srv.coop.whitelistOn && srv.coop.whitelist.contains("ailsa") && srv.coop.openToLan, "the server takes max players, whitelist and open from the file");
            final MarshintineDedicatedServer fs = srv;
            Thread loop = new Thread(srv::run, "test-server-133"); loop.setDaemon(true); loop.start();
            class G implements MarshintineCoop.Game {
                final InfiniteChunkWorld w = V016Test.flatWorld(); final List<String> lines = new CopyOnWriteArrayList<>();
                public String realmName() { return "g"; } public long seed() { return 0; } public String dataHash() { return fs.dataHash; }
                public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
                public void chat(String l) { lines.add(l); }
                public void applyKv(String ns, String key, int[] v) { }
            }
            G gb = new G();
            MarshintineCoop cb = new MarshintineCoop(gb, b, null); clients.add(cb);
            String jb = cb.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(jb != null && jb.contains("whitelist"), "a player not on the file's whitelist is turned away: " + jb);
            G ga = new G();
            MarshintineCoop ca = new MarshintineCoop(ga, a, null); clients.add(ca);
            String ja = ca.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(ja == null, "a whitelisted player (listed as 'Ailsa', matched case-blind) joins");
            for (int i = 0; i < 120 && ga.lines.stream().noneMatch(l -> l.contains("Welcome to Glen 133")); i++) { ca.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); }
            check(ga.lines.stream().anyMatch(l -> l.equals("[Server] Welcome to Glen 133")), "the MOTD greets the player as they arrive");
            int greetings = (int) ga.lines.stream().filter(l -> l.contains("Welcome to Glen 133")).count();
            for (int i = 0; i < 40; i++) { ca.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); }
            check(greetings == 1 && ga.lines.stream().filter(l -> l.contains("Welcome to Glen 133")).count() == 1, "and only once");

            String r = srv.command("whitelist add brodie");
            check(r.startsWith("Added"), "console: whitelist add");
            MarshintineCoop cb2 = new MarshintineCoop(new G(), b, null); clients.add(cb2);
            String jb2 = cb2.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(jb2 != null && jb2.contains("full"), "with max_players 1 the second player is told the realm is full: " + jb2);
            check(srv.command("max-players 0").contains("1..64") && srv.command("max-players lots").contains("number"), "console: max-players refuses nonsense");
            check(srv.command("max-players 4").contains("4") && srv.coop.maxGuests == 4, "console: max-players changes the limit at once");
            String j3 = "not tried";
            for (int t = 0; t < 3 && j3 != null; t++) {   // a busy machine can be slow to drop the refused link: try a few times, as a player would
                MarshintineCoop cb3 = new MarshintineCoop(new G(), b, null); clients.add(cb3);
                j3 = cb3.join("127.0.0.1", srv.coop.port(), srv.dataHash);
                if (j3 != null) Thread.sleep(500);
            }
            check(j3 == null, "and then the second player gets in " + (j3 == null ? "" : j3));
            check(srv.command("motd Haste ye back").equals("MOTD: Haste ye back") && srv.command("motd").equals("MOTD: Haste ye back"), "console: motd sets and shows the message");

            MarshintineServerProperties disk = MarshintineServerProperties.load(propFile);
            check(disk.warnings.isEmpty() && disk.motd.equals("Haste ye back") && disk.maxPlayers == 4 && disk.whitelist && disk.whitelisted.containsAll(List.of("ailsa", "brodie")),
                    "console changes are written back to the settings file " + disk.whitelisted);
            check(disk.port == MarshintineCoop.PORT && disk.realm.equals("Glen 133") && !disk.panel, "but this run's --port flag is not baked into it, and other settings are kept");
            srv.command("whitelist off");
            check(!MarshintineServerProperties.load(propFile).whitelist, "whitelist off is kept too");
            check(srv.command("help").contains("whitelist") && srv.command("help").contains("max-players") && srv.command("help").contains("motd"), "help lists the new commands");

            srv.propFile = null;
            srv.command("motd not written");
            check(MarshintineServerProperties.load(propFile).motd.equals("Haste ye back"), "with no settings file (tests, --config elsewhere) nothing is written");
            check(Files.isDirectory(MarshintineRealmStorage.REALMS_DIR.resolve("Glen 133")) || Files.list(MarshintineRealmStorage.REALMS_DIR).findAny().isPresent(), "the realm is made in the data folder's realms/");
        } finally {
            for (MarshintineCoop c : clients) try { c.leave(); } catch (Throwable ignored) { }
            if (srv != null) srv.shutdown();
            MarshintineRealmStorage.REALMS_DIR = oldRealms;
        }
        String ds = src("MarshintineDedicatedServer.java");
        check(ds.contains("MarshintineServerProperties.location(args, dataRoot)") && ds.contains("writeDefault(propFile)") && ds.contains("props.override(args)"),
                "main: settings beside the realms, default written on first start, flags override");
        check(ds.contains("addShutdownHook"), "Ctrl+C, docker stop and systemctl stop save the realm on the way out");
    }
}
