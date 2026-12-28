package xyz.etworks.marshintine;

import xyz.etworks.marshlauncher.GameStarter;
import xyz.etworks.marshlauncher.LauncherContent;
import xyz.etworks.marshlauncher.LauncherProfiles;
import xyz.etworks.marshlauncher.MarshintinePlatformPaths.Os;

import javax.net.ssl.*;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.security.cert.X509Certificate;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Stream;

/**
 * MarshLauncher overhaul + IRC/PLAY fix (LauncherOverhaulTest): PLAY with plain java (no Gradle) on Java 21-25, PLAY
 * readiness from this OS's natives only, patch notes / devlog / mods / presets, profile rename, the headless server
 * with its HTTPS panel, and the signed P2P IRC mesh shared by the game and the launcher.
 */
public class LauncherOverhaulTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static final Path LAUNCHER = Paths.get(TestPaths.p("/home/claude/work/launcher"));

    public static void main(String[] a) throws Exception {
        System.setProperty("jdk.internal.httpclient.disableHostnameVerification", "true");
        starter(); playReadiness(); compile(); content(); mods(); profiles(); irc(); ircInterop(); menus(); server(); endToEnd(); build();
        System.out.println(fails == 0 ? "ALL LAUNCHER OVERHAUL CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------------------------------
    // Fake checkout + Gradle cache
    // ------------------------------------------------------------------------------------------

    static Path fakeGame() throws IOException {
        Path g = Files.createTempDirectory("lo_game");
        Files.writeString(g.resolve("build.gradle"), "def lwjglVersion = '3.3.6'\nversion = '0.1.16'\n");
        Files.createDirectories(g.resolve("libs")); Files.writeString(g.resolve("libs/rbis.jar"), "x");
        Files.createDirectories(g.resolve("src/main/resources")); Files.createDirectories(g.resolve("build/classes/java/main/xyz"));
        return g;
    }

    static Path fakeCache(String... natives) throws IOException {
        Path c = Files.createTempDirectory("lo_cache");
        for (String m : new String[]{"lwjgl", "lwjgl-glfw", "lwjgl-opengl"}) {
            Path d = c.resolve("org.lwjgl").resolve(m).resolve("3.3.6");
            Files.createDirectories(d.resolve("aa11")); Files.writeString(d.resolve("aa11").resolve(m + "-3.3.6.jar"), "j");
            Files.writeString(d.resolve("aa11").resolve(m + "-3.3.6-sources.jar"), "s");
            int i = 0;
            for (String n : natives) { Path h = d.resolve("bb" + (i++)); Files.createDirectories(h); Files.writeString(h.resolve(m + "-3.3.6-" + n + ".jar"), "n"); }
        }
        return c;
    }

    static List<String> names(List<Path> cp) { List<String> l = new ArrayList<>(); for (Path p : cp) l.add(p.getFileName().toString()); return l; }

    static void starter() throws Exception {
        Path g = fakeGame(), cache = fakeCache("natives-windows", "natives-linux", "natives-macos-arm64");
        List<String> win = names(GameStarter.sourceClasspath(g, Os.WINDOWS, "amd64", List.of(cache)));
        check(win.contains("lwjgl-3.3.6-natives-windows.jar") && win.contains("lwjgl-glfw-3.3.6-natives-windows.jar") && win.contains("lwjgl-opengl-3.3.6.jar") && win.contains("rbis.jar")
                && win.stream().noneMatch(n -> n.contains("natives-linux") || n.contains("natives-macos") || n.endsWith("-sources.jar")), "Windows: LWJGL jars and only the Windows natives, plus libs/rbis.jar");
        List<String> mac = names(GameStarter.sourceClasspath(g, Os.MACOS, "aarch64", List.of(cache)));
        check(mac.contains("lwjgl-3.3.6-natives-macos-arm64.jar") && mac.stream().noneMatch(n -> n.contains("natives-windows") || n.contains("natives-linux")), "Apple silicon picks natives-macos-arm64");
        List<Path> cp = GameStarter.sourceClasspath(g, Os.LINUX, "amd64", List.of(cache));
        check(cp.get(0).endsWith("build/classes/java/main") && cp.get(1).endsWith("src/main/resources"), "classes then resources come first on the class path");

        List<String> cmd = GameStarter.commandLine(g, List.of("--user", "Ailsa"), Os.WINDOWS, Paths.get("C:/jdk-25"));
        String joined = String.join(" ", cmd);
        check(cmd.get(0).endsWith("java.exe") && cmd.stream().noneMatch(s2 -> s2.endsWith("gradlew") || s2.endsWith("gradlew.bat") || s2.equals("gradle")) && cmd.contains(GameStarter.MAIN) && cmd.get(cmd.indexOf("-cp") + 1).contains(";")
                && cmd.get(cmd.size() - 1).equals("Ailsa"), "PLAY runs java directly with a ;-separated class path on Windows (no gradlew, no 'major version 69')");
        List<String> macCmd = GameStarter.commandLine(g, List.of(), Os.MACOS, Paths.get("/jdk"));
        check(macCmd.contains("-XstartOnFirstThread") && macCmd.contains("--enable-native-access=ALL-UNNAMED") && macCmd.get(macCmd.indexOf("-cp") + 1).contains(":"), "macOS gets -XstartOnFirstThread and native access for LWJGL on Java 22+");
        Path pkg = Files.createTempDirectory("lo_pkg"); Files.createDirectories(pkg.resolve("lib")); Files.writeString(pkg.resolve("lib/marshintine.jar"), "x");
        List<String> pc = GameStarter.commandLine(pkg, List.of(), Os.LINUX, Paths.get("/jdk"));
        check(pc.get(pc.indexOf("-cp") + 1).endsWith("lib" + File.separator + "*") && pc.contains(GameStarter.MAIN), "a packaged game still starts from lib/*");
    }

    /** The reported bug: on Windows PLAY was held back by "natives-linux not found". */
    static void playReadiness() throws Exception {
        Path g = fakeGame();
        Path winOnly = fakeCache("natives-windows");
        check(GameStarter.problems(g, Os.WINDOWS, "amd64", List.of(winOnly)).isEmpty(), "Windows with only natives-windows: PLAY is ready (no Linux or macOS natives needed)");
        Path linuxOnly = fakeCache("natives-linux");
        check(GameStarter.problems(g, Os.LINUX, "amd64", List.of(linuxOnly)).isEmpty() && GameStarter.problems(g, Os.MACOS, "x86_64", List.of(fakeCache("natives-macos"))).isEmpty(),
                "Linux and macOS each need only their own natives");
        List<String> p = GameStarter.problems(g, Os.WINDOWS, "amd64", List.of(linuxOnly));
        check(!p.isEmpty() && p.stream().allMatch(s -> s.contains("natives-windows")) && p.stream().noneMatch(s -> s.contains("natives-linux") || s.contains("natives-macos")),
                "a missing native is reported only for the running OS (\"" + (p.isEmpty() ? "" : p.get(0)) + "\")");
        check(GameStarter.problems(g, Os.WINDOWS, "aarch64", List.of(winOnly)).stream().allMatch(s -> s.contains("natives-windows-arm64")), "Windows on ARM asks for natives-windows-arm64");
        List<String> pk = GameStarter.packagingProblems(g, GameStarter.ALL_NATIVES, List.of(winOnly));
        check(pk.contains("lwjgl-3.3.6-natives-linux.jar") && pk.contains("lwjgl-opengl-3.3.6-natives-macos-arm64.jar") && pk.stream().noneMatch(s -> s.endsWith("-natives-windows.jar")),
                "other systems' natives are only checked for cross-platform packaging");
        String app = Files.readString(LAUNCHER.resolve("src/main/java/xyz/etworks/marshlauncher/MarshLauncherApp.java"));
        check(app.contains("playButton.setEnabled(missing.isEmpty() && !running)") && app.contains("GameStarter.problems(gameDir, MarshintinePlatformPaths.os())"), "the PLAY button is enabled from this OS's check alone");
    }

    static void compile() throws Exception {
        Path g = Files.createTempDirectory("lo_src");
        Path src = g.resolve("src/main/java/demo"); Files.createDirectories(src);
        Files.writeString(src.resolve("A.java"), "package demo; public class A { public static String hi() { return B.name() + \" glen\"; } }");
        Files.writeString(src.resolve("B.java"), "package demo; class B { static String name() { return \"heather\"; } }");
        check(GameStarter.needsCompile(g), "a checkout without the launcher's classes needs compiling");
        List<String> log = new ArrayList<>();
        String err = GameStarter.ensureCompiled(g, log::add);
        Path cls = g.resolve(GameStarter.OWN_CLASSES).resolve("demo/A.class");
        int major = -1;
        if (Files.exists(cls)) { byte[] b = Files.readAllBytes(cls); major = ((b[6] & 0xFF) << 8) | (b[7] & 0xFF); }
        check(err == null && Files.exists(cls) && major == 65, "the launcher compiles the game itself with --release 21 (class major " + major + ", runs on Java 21-25)");
        check(!GameStarter.needsCompile(g), "up-to-date classes aren't compiled again");
        Files.setLastModifiedTime(src.resolve("B.java"), FileTime.fromMillis(System.currentTimeMillis() + 60_000));
        check(GameStarter.needsCompile(g), "editing a source file triggers a recompile");
        Files.writeString(src.resolve("B.java"), "package demo; class B { static String name() { return 1; } }");
        Files.setLastModifiedTime(src.resolve("B.java"), FileTime.fromMillis(System.currentTimeMillis() + 120_000));   // newer than the stamp even on a fast machine
        String bad = GameStarter.ensureCompiled(g, s -> { });
        check(bad != null && bad.contains("did not compile"), "a compile error is reported, not launched");
    }

    // ------------------------------------------------------------------------------------------

    static void content() throws Exception {
        List<LauncherContent.Notes> notes = LauncherContent.patchNotes(ROOT);
        check(notes.size() >= 10 && notes.stream().anyMatch(n -> n.title().contains("v0.1.16")), "patch notes come from CHANGELOG.md (" + notes.size() + " releases)");
        String html = LauncherContent.markdownToHtml("## Title\n- **bold** item\n  that wraps\n\nplain `code`");
        check(html.contains("<h2>Title</h2>") && html.contains("<li><b>bold</b> item that wraps</li>") && html.contains("<code>code</code>"), "notes Markdown renders (wrapped bullets joined)");
        Path g = Files.createTempDirectory("lo_dev");
        check(LauncherContent.devlog(g) == null, "no devlog yet is handled");
        Files.writeString(g.resolve("DEVLOG_v0_1_9.md"), "old"); Files.writeString(g.resolve("DEVLOG_v0_1_20.md"), "new");
        check(LauncherContent.devlog(g).getFileName().toString().equals("DEVLOG_v0_1_20.md"), "the newest DEVLOG_v*.md is shown (0.1.20 after 0.1.9)");
        List<LauncherContent.Preset> pre = LauncherContent.presets("0.1.16"), post = LauncherContent.presets("0.1.20"), now = LauncherContent.presets("0.1.45");
        check(pre.size() == 6 && pre.get(0).available() && pre.stream().skip(1).noneMatch(LauncherContent.Preset::available) && post.stream().limit(5).allMatch(LauncherContent.Preset::available)
                && !post.get(5).available() && now.stream().allMatch(LauncherContent.Preset::available),
                "world presets: only the default before v0.1.20, five from v0.1.20, Biospheres too from v0.1.45");
        List<String> play = LauncherContent.playArgs(List.of("--user", "A"), "", post.get(2));
        check(play.containsAll(List.of("--preset", "skyblock")) && LauncherContent.playArgs(List.of(), "", pre.get(2)).isEmpty(), "a preset is passed only when the game has it");
        List<String> sa = LauncherContent.serverArgs(List.of("--user", "A", "--seed", "1"), "My Realm", "99", 48321, 25581, true, false);
        check(sa.get(0).equals("--server") && Collections.frequency(sa, "--seed") == 1 && sa.contains("99") && sa.contains("--open") && !sa.contains("--panel-public") && sa.contains("My Realm"), "server arguments: --server, realm, one seed, ports, who may join");
        check("https://localhost:25580/?token=abc".equals(LauncherContent.panelUrl("[SERVER] Web panel: https://localhost:25580/?token=abc")) && LauncherContent.panelUrl("[SERVER] Saved") == null, "the launcher finds the panel address in the server log");
    }

    static void mods() throws Exception {
        Path g = Files.createTempDirectory("lo_mods"); Path m = g.resolve("mods"); Files.createDirectories(m);
        Map<String, byte[]> files = new LinkedHashMap<>(); files.put("files/data/x.rbis", "game.log(\"hi\")\n".getBytes(StandardCharsets.UTF_8));
        xyz.etworks.marshlauncher.MarshintineIdentity.writeCrateFiles(m.resolve("plain.rbicrate"), "plain", files);
        xyz.etworks.marshlauncher.MarshintineIdentity.writeCrateFiles(m.resolve("signed.rbicrate"), "signed", files);
        xyz.etworks.marshlauncher.MarshintineIdentity.writeCrateFiles(m.resolve("trusted.rbicrate"), "trusted", files);
        xyz.etworks.marshlauncher.MarshintineIdentity.writeCrateFiles(m.resolve("forged.rbicrate"), "forged", files);
        java.security.KeyPair k1 = xyz.etworks.marshlauncher.MarshintineIdentity.newKeyPair(), k2 = xyz.etworks.marshlauncher.MarshintineIdentity.newKeyPair();
        LauncherContent.signMod(m.resolve("signed.rbicrate"), k1.getPrivate(), k1.getPublic());
        LauncherContent.signMod(m.resolve("trusted.rbicrate"), k2.getPrivate(), k2.getPublic());
        LauncherContent.signMod(m.resolve("forged.rbicrate"), k1.getPrivate(), k2.getPublic());   // signed by one key, claims another
        Files.writeString(m.resolve("broken.rbicrate"), "not a zip");
        LauncherContent.trust(g, LauncherContent.fingerprint(xyz.etworks.marshlauncher.MarshintineIdentity.b64(k2.getPublic().getEncoded())), "test");
        Map<String, LauncherContent.Mod> by = new HashMap<>(); for (LauncherContent.Mod x : LauncherContent.mods(g)) by.put(x.name(), x);
        check(by.get("plain").trust() == LauncherContent.Trust.UNSIGNED && by.get("signed").trust() == LauncherContent.Trust.SIGNED_UNKNOWN && by.get("trusted").trust() == LauncherContent.Trust.TRUSTED
                && by.get("forged").trust() == LauncherContent.Trust.BAD && by.get("broken").trust() == LauncherContent.Trust.BAD, "mods: unsigned, signed, trusted, forged signature and broken crates are told apart");
        Path off = LauncherContent.setEnabled(by.get("plain"), false);
        LauncherContent.Mod again = LauncherContent.mods(g).stream().filter(x -> x.name().equals("plain")).findFirst().orElseThrow();
        check(off.getFileName().toString().equals("plain.rbicrate.disabled") && !again.enabled(), "switching a mod off renames it .disabled");
        LauncherContent.setEnabled(again, true);
        check(Files.exists(m.resolve("plain.rbicrate")), "switching it back on restores the name");
        // the game skips .disabled files when mounting and in the co-op data hash
        MarshintineModCrates.mountAll(g);
        String h1 = MarshintineCoop.dataHash(g);
        Files.writeString(m.resolve("extra.rbicrate.disabled"), "zzz");
        check(MarshintineCoop.dataHash(g).equals(h1), "switched-off mods don't change the co-op data hash");
    }

    static void profiles() throws Exception {
        Path home = Files.createTempDirectory("lo_prof");
        LauncherProfiles lp = new LauncherProfiles(home.resolve("profiles"));
        lp.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "heather123".toCharArray());
        UUID u = lp.create("Ailsa");
        String tag = lp.profile(u).tag(), code = xyz.etworks.marshlauncher.MarshintineFriends.friendCode(lp.profile(u).publicKey);
        lp.rename(u, "Ailsa_McLeod");
        var p = lp.profile(u);
        check(p.username.equals("Ailsa_McLeod") && p.uuid().equals(u) && p.tag().equals(tag) && xyz.etworks.marshlauncher.MarshintineFriends.friendCode(p.publicKey).equals(code), "renaming keeps the UUID, #tag and friend code; the crate is re-signed");
        boolean refused = false; try { lp.rename(u, "no spaces allowed"); } catch (IOException e) { refused = true; }
        check(refused, "an invalid display name is refused");
        LauncherProfiles.Launch l = lp.launch(u, null);
        MarshintineSession s = MarshintineSession.fromArgs(l.args().toArray(new String[0]), l.env(), System.currentTimeMillis() / 1000);
        check(s.verified && s.username().equals("Ailsa_McLeod"), "the game accepts the renamed profile's session");
    }

    // ------------------------------------------------------------------------------------------
    // IRC mesh
    // ------------------------------------------------------------------------------------------

    static void irc() throws Exception {
        check(MarshintineIrcMesh.LOBBY.equals("#global") && MarshintineIrcMesh.FRIENDS.equals("#friends-only") && MarshintineIrcMesh.SEEDS.equals("#seeds-and-builds")
                && MarshintineIrcMesh.GROUP.equals("239.42.19.1") && MarshintineIrcMesh.PORT == 48310 && MarshintineIrcMesh.TTL == 6, "channels #global, #friends-only, #seeds-and-builds on 239.42.19.1:48310 with TTL 6");
        V018Test.Hub hub = new V018Test.Hub();
        MarshintineSession sa = V018Test.sess("Ailsa"), sb = V018Test.sess("Brodie"), sc = V018Test.sess("Catriona");
        sa.profile.discordName = "ailsa_on_discord";
        InetSocketAddress A = new InetSocketAddress("10.0.1.1", 1), B = new InetSocketAddress("10.0.1.2", 1), C = new InetSocketAddress("10.0.1.3", 1);
        hub.links.put(A, Set.of(B)); hub.links.put(B, Set.of(A, C)); hub.links.put(C, Set.of(B));
        MarshintineIrcMesh ma = new MarshintineIrcMesh(sa, null, null), mb = new MarshintineIrcMesh(sb, null, null), mc = new MarshintineIrcMesh(sc, null, null);
        hub.nodes.put(A, ma); hub.nodes.put(B, mb); hub.nodes.put(C, mc);
        List<String> events = new CopyOnWriteArrayList<>();
        MarshintineIrcMesh.SCRIPT_EVENTS = (ev, d) -> events.add(ev + ":" + d.get("channel") + ":" + d.get("text"));
        mc.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(C)); mb.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(B)); ma.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(A));
        hub.settle();
        check(mc.joined.containsAll(List.of("#global", "#friends-only", "#seeds-and-builds")), "the three channels are joined by default");
        MarshintineIrcMesh.Peer pa = mc.peers.get(sa.uuid());
        check(pa != null && "ailsa_on_discord".equals(pa.discord) && pa.display().equals("Ailsa#" + sa.profile.tag()), "JOIN carries the signed Discord badge two hops away (Username#tag)");
        ma.say(MarshintineIrcMesh.SEEDS, "my build is at spawn", false); hub.settle();
        check(mc.history.getOrDefault("#seeds-and-builds", List.of()).stream().anyMatch(l -> l.text.equals("my build is at spawn")) && events.contains("irc_message:#seeds-and-builds:my build is at spawn"),
                "#seeds-and-builds lines arrive and fire :irc_message for scripts");
        ma.send(MarshintineIrcMesh.Type.MSG, "#highlands", null, "from an older game".getBytes(StandardCharsets.UTF_8)); hub.settle();
        check(mc.history.getOrDefault("#global", List.of()).stream().anyMatch(l -> l.text.equals("from an older game")), "a line on the old #highlands lands in #global");
        ma.command("#seeds-and-builds", "/seed 987654", 0); hub.settle();
        List<String[]> chips = MarshintineIrcMesh.chips("look [Seed: 987654] and [Friend Card: MRSHCARD1:abc_D-1.sig-2] or [seed:5]");
        check(mc.history.get("#seeds-and-builds").stream().anyMatch(l -> l.text.equals("[Seed: 987654]")) && chips.size() == 3 && chips.get(0)[1].equals("987654") && chips.get(1)[0].equals("seed") && chips.get(2)[0].equals("card"),
                "/seed posts a clickable [Seed: ...] chip; friend cards are chips too");
        // forged, replayed and over-TTL packets
        MarshintineIrcMesh.Packet ok = ma.send(MarshintineIrcMesh.Type.MSG, "#global", null, "signed by me".getBytes(StandardCharsets.UTF_8)); hub.settle();
        byte[] raw = ma.encode(ok, true);
        MarshintineIrcMesh.Packet forged = MarshintineIrcMesh.decode(raw); forged.id = new byte[16]; new Random(7).nextBytes(forged.id); forged.body = "I am Ailsa, honest".getBytes(StandardCharsets.UTF_8);
        check(mc.receive(ma.encode(forged, true), A) == null && mc.history.get("#global").stream().noneMatch(l -> l.text.contains("honest")), "a frame whose text was changed after signing is discarded");
        MarshintineIrcMesh.Packet high = MarshintineIrcMesh.decode(raw); high.ttl = 40; high.id = new byte[16]; new Random(8).nextBytes(high.id);
        check(mc.receive(ma.encode(high, true), A) == null, "a frame claiming a TTL above 6 is dropped");
        check(mc.receive(raw, A) == null, "a repeated messageId is dropped (rolling dedup)");
        // flood limit: 3 a second per sender
        int before = (int) mc.history.get("#global").stream().filter(l -> l.text.startsWith("flood ")).count();
        Thread.sleep(1100);
        for (int i = 0; i < 6; i++) ma.send(MarshintineIrcMesh.Type.MSG, "#global", null, ("flood " + i).getBytes(StandardCharsets.UTF_8));
        hub.settle();
        long got = mc.history.get("#global").stream().filter(l -> l.text.startsWith("flood ")).count() - before;
        check(got == 3, "a peer flooding 6 lines in a second gets 3 through (" + got + ")");
        // 1-click block (the launcher's Block button and the game's X both call friends.block and save blocked.rbis)
        mc.friends.block(sa.uuid(), "Ailsa");
        Path pd = Files.createTempDirectory("lo_block"); mc.friends.save(pd);
        Thread.sleep(1100); ma.say("#global", "can you see me", false); hub.settle();
        check(mc.history.get("#global").stream().noneMatch(l -> l.text.equals("can you see me")) && Files.readString(pd.resolve("blocked.rbis")).contains(sa.uuid().toString()), "a blocked UUID is dropped and kept in blocked.rbis");
        mc.command("#global", "/join #b@d!", 0); mc.command("#global", "/join #Lochside", 0);
        check(mc.joined.contains("#lochside") && mc.joined.stream().noneMatch(c -> c.contains("bad")), "/join accepts #names and refuses odd ones");
        mb.filterWords = true;
        MarshintineIrcMesh unfiltered = new MarshintineIrcMesh(sb, null, null); unfiltered.filterWords = false;
        check(mb.clean("what the shit").equals("what the ****") && !unfiltered.clean("shite").contains("*"), "the profanity filter can be switched off");
        List<InetSocketAddress> boot = MarshintineIrcMesh.bootstrapFrom("game.network(\"x\", { bootstrap: [\"127.0.0.1:48310\", \"bad\", \"127.0.0.2:99999\"], stun: [\"a:1\"] })");
        check(boot.size() == 1 && boot.get(0).getPort() == 48310, "bootstrap peers are read from marshintine_network.rbis");
        ma.setMode(MarshintineIrcMesh.Mode.OFFLINE, null);
        check(ma.send(MarshintineIrcMesh.Type.MSG, "#global", null, new byte[0]) == null && ma.mode == MarshintineIrcMesh.Mode.OFFLINE, "Offline / Disabled sends nothing");
        MarshintineIrcMesh.SCRIPT_EVENTS = null;
    }

    /** The launcher's copy of the mesh and the game's talk to each other, signed with real launcher sessions. */
    static void ircInterop() throws Exception {
        Path home = Files.createTempDirectory("lo_irc");
        LauncherProfiles lp = new LauncherProfiles(home.resolve("profiles"));
        lp.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "heather123".toCharArray());
        UUID ua = lp.create("Launcherlass"), ub = lp.create("Gamelad");
        LauncherProfiles.Launch la = lp.launch(ua, null), lb = lp.launch(ub, null);
        xyz.etworks.marshlauncher.MarshintineSession sl = xyz.etworks.marshlauncher.MarshintineSession.fromArgs(la.args().toArray(new String[0]), la.env(), System.currentTimeMillis() / 1000);
        MarshintineSession sg = MarshintineSession.fromArgs(lb.args().toArray(new String[0]), lb.env(), System.currentTimeMillis() / 1000);
        check(sl.verified && sg.verified, "both ends sign with their profile's launcher session");
        java.security.KeyPair xl = kp(la.env()), xg = kpG(lb.env());
        // friends with each other (their cards), friends-only mode
        xyz.etworks.marshlauncher.MarshintineFriends fl = new xyz.etworks.marshlauncher.MarshintineFriends();
        fl.add(xyz.etworks.marshlauncher.MarshintineFriends.readCard(Files.readString(lp.profileDir(ub).resolve("card.txt")).trim()));
        MarshintineFriends fg = new MarshintineFriends();
        fg.add(MarshintineFriends.readCard(Files.readString(lp.profileDir(ua).resolve("card.txt")).trim()));
        xyz.etworks.marshlauncher.MarshintineIrcMesh launcher = new xyz.etworks.marshlauncher.MarshintineIrcMesh(sl, fl, xl);
        MarshintineIrcMesh game = new MarshintineIrcMesh(sg, fg, xg);
        ExecutorService ex = Executors.newSingleThreadExecutor();
        InetSocketAddress L = new InetSocketAddress("10.9.0.1", 1), G = new InetSocketAddress("10.9.0.2", 1);
        List<byte[]> wire = new CopyOnWriteArrayList<>();
        launcher.setMode(xyz.etworks.marshlauncher.MarshintineIrcMesh.Mode.FRIENDS_ONLY, new xyz.etworks.marshlauncher.MarshintineIrcMesh.Transport() {
            public void send(InetSocketAddress to, byte[] d) { wire.add(d); ex.submit(() -> game.receive(d, L)); }
            public void multicast(byte[] d) { send(G, d); }
            public InetSocketAddress local() { return L; }
        });
        game.setMode(MarshintineIrcMesh.Mode.FRIENDS_ONLY, new MarshintineIrcMesh.Transport() {
            public void send(InetSocketAddress to, byte[] d) { ex.submit(() -> launcher.receive(d, G)); }
            public void multicast(byte[] d) { send(L, d); }
            public InetSocketAddress local() { return G; }
        });
        Thread.sleep(50); ex.submit(() -> { }).get(); Thread.sleep(50); ex.submit(() -> { }).get();
        launcher.say("#friends-only", "secret recipe for cranachan", false);
        game.say("#global", "hello from the game", false);
        Thread.sleep(80); ex.submit(() -> { }).get();
        boolean inGame = game.history.getOrDefault("#friends-only", List.of()).stream().anyMatch(l -> l.text.equals("secret recipe for cranachan"));
        boolean plainOnWire = wire.stream().anyMatch(d -> new String(d, StandardCharsets.ISO_8859_1).contains("cranachan"));
        check(inGame && !plainOnWire, "the launcher's IRC Chat tab and the game share #friends-only, encrypted for pinned friends");
        check(launcher.history.getOrDefault("#global", List.of()).stream().anyMatch(l -> l.text.equals("hello from the game")) && launcher.peers.containsKey(sg.uuid()), "lines from the game reach the launcher's tab");
        launcher.whisper("Gamelad", "psst"); Thread.sleep(80); ex.submit(() -> { }).get();
        check(game.history.getOrDefault("@Launcherlass", List.of()).stream().anyMatch(l -> l.text.equals("psst")), "whispers work launcher to game");
        ex.shutdownNow();
        Path ld = LAUNCHER.resolve("src/main/java/xyz/etworks/marshlauncher"), gd = ROOT.resolve("src/main/java/xyz/etworks/marshintine");
        boolean same = true;
        for (String n : List.of("MarshintineIrcMesh", "MarshintineSession")) same &= Files.readString(gd.resolve(n + ".java")).replace("package xyz.etworks.marshintine;", "").equals(Files.readString(ld.resolve(n + ".java")).replace("package xyz.etworks.marshlauncher;", ""));
        check(same, "MarshLauncher's chat mesh and session are word for word the game's");
        String app = Files.readString(ld.resolve("MarshLauncherApp.java"));
        check(app.contains("{\"IRC Chat\", \"#\"}") && app.indexOf("{\"Friends\"") < app.indexOf("{\"IRC Chat\"") && app.contains("pauseChatForGame(true)") && app.contains("Public P2P Mesh") && app.contains("Friends-Only P2P"),
                "the launcher has an IRC Chat tab under Friends with the three privacy modes, and steps aside while the game runs");
    }

    static java.security.KeyPair kp(Map<String, String> env) throws Exception {
        return new java.security.KeyPair(xyz.etworks.marshlauncher.MarshintineFriends.x25519Public(xyz.etworks.marshlauncher.MarshintineIdentity.unb64(env.get("MARSHINTINE_X25519_PUB"))),
                xyz.etworks.marshlauncher.MarshintineFriends.x25519Private(xyz.etworks.marshlauncher.MarshintineIdentity.unb64(env.get("MARSHINTINE_X25519_KEY"))));
    }
    static java.security.KeyPair kpG(Map<String, String> env) throws Exception {
        return new java.security.KeyPair(MarshintineFriends.x25519Public(MarshintineIdentity.unb64(env.get("MARSHINTINE_X25519_PUB"))), MarshintineFriends.x25519Private(MarshintineIdentity.unb64(env.get("MARSHINTINE_X25519_KEY"))));
    }

    static void menus() throws Exception {
        Path gd = ROOT.resolve("src/main/java/xyz/etworks/marshintine");
        String menu = Files.readString(gd.resolve("BetaMenuSystem.java")), input = Files.readString(gd.resolve("MarshintineInputHandler.java")), app = Files.readString(gd.resolve("MarshintineGameApp.java")), glue = Files.readString(gd.resolve("MarshintineSocialGlue.java"));
        check(menu.split("IRC CHAT \\(P2P\\)", -1).length == 3 && menu.contains("h / 2 + 172") && input.contains("cyP + 104") && input.contains("app.social.openChat()") && app.contains("menu.openChat = social::openChat"),
                "the title and pause menus have an IRC CHAT button that opens the chat");
        check(app.contains("if (social.open) social.render(menu, w[0], h[0]); return; }") && app.contains("social.open && menu.screen != BetaMenuSystem.Screen.IN_GAME"), "the chat panel draws over the title and pause menus");
        check(glue.contains("WORD FILTER") && glue.contains("CLICK X AGAIN TO BLOCK") && glue.contains("MarshintineIrcMesh.SCRIPT_EVENTS"), "in game: filter toggle, 1-click block and script events");
        String irc = Files.readString(ROOT.resolve("scripts/marshintine_irc.rbis"));
        check(irc.contains("on event(:irc_message") && irc.contains("game.irc.send("), "scripts/marshintine_irc.rbis hooks :irc_message and uses game.irc.send");
    }

    // ------------------------------------------------------------------------------------------
    // Server
    // ------------------------------------------------------------------------------------------

    static HttpClient insecure() throws Exception {
        TrustManager[] all = {new X509TrustManager() { public void checkClientTrusted(X509Certificate[] c, String a) { } public void checkServerTrusted(X509Certificate[] c, String a) { } public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; } }};
        SSLContext ctx = SSLContext.getInstance("TLS"); ctx.init(null, all, new java.security.SecureRandom());
        SSLParameters p = new SSLParameters(); p.setEndpointIdentificationAlgorithm("");
        System.setProperty("jdk.internal.httpclient.disableHostnameVerification", "true");
        return HttpClient.newBuilder().sslContext(ctx).sslParameters(p).followRedirects(HttpClient.Redirect.NEVER).proxy(HttpClient.Builder.NO_PROXY).build();
    }

    static void pump(MarshintineCoop g, int n) throws Exception { for (int i = 0; i < n; i++) { g.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(20); } }

    static void server() throws Exception {
        Path tmp = Files.createTempDirectory("lo_server");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
        try {
            LauncherProfiles lp = new LauncherProfiles(tmp.resolve("profiles"));
            lp.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "heather123".toCharArray());
            UUID host = lp.create("ServerKeeper");
            LauncherProfiles.Launch hl = lp.launch(host, null);
            MarshintineSession hs = MarshintineSession.fromArgs(hl.args().toArray(new String[0]), hl.env(), System.currentTimeMillis() / 1000);
            MarshintineSession gs = V018Test.sess("Builder"), st = V018Test.sess("Stranger");
            MarshintineDedicatedServer.Options o = new MarshintineDedicatedServer.Options("Glen Server", "4242", 0, 0, false, false, true);
            MarshintineDedicatedServer srv = new MarshintineDedicatedServer(ROOT, o, hs);
            MarshintineFriends.Friend f = new MarshintineFriends.Friend(); f.uuid = gs.uuid(); f.name = "Builder"; f.tag = gs.profile.tag(); f.publicKey = MarshintineIdentity.b64(gs.profile.publicKey.getEncoded()); f.permission = MarshintineFriends.Permission.BUILDER;
            srv.coop.friends.add(f);
            Thread loop = new Thread(srv::run, "test-server"); loop.setDaemon(true); loop.start();
            check(srv.coop.hosting() && srv.coop.headless && srv.seed == 4242L, "a headless server hosts the realm (seed 4242) with no window");

            InfiniteChunkWorld gw = V016Test.flatWorld();
            class G implements MarshintineCoop.Game {
                final InfiniteChunkWorld w; final Map<String, int[]> kv = new ConcurrentHashMap<>();
                G(InfiniteChunkWorld w) { this.w = w; }
                public String realmName() { return "g"; } public long seed() { return 0; } public String dataHash() { return srv.dataHash; }
                public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
                public void applyKv(String ns, String key, int[] v) { if (v == null) kv.remove(ns + "|" + key); else kv.put(ns + "|" + key, v); }
            }
            G gg = new G(gw);
            MarshintineCoop guest = new MarshintineCoop(gg, gs, null);
            String j = guest.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            pump(guest, 30);
            check(j == null && guest.welcomeRealm.equals("Glen Server") && guest.chunksReceived.size() > 0, "a friend joins the server and gets chunks (" + guest.chunksReceived.size() + ")");
            check(gg.kv.containsKey("gen|version"), "joining players learn the realm's terrain version first");
            check(guest.players.values().stream().noneMatch(r -> r.uuid.equals(hs.uuid())), "the server isn't shown to players as a ghost player");
            MarshintineCoop stranger = new MarshintineCoop(new G(V016Test.flatWorld()), st, null);
            String sj = stranger.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(sj != null && sj.contains("friends"), "strangers are turned away unless the server is open");

            int y = srv.world.findSurfaceY(3, 3) + 1;
            guest.requestBlock(3, y, 3, 1, 0);
            int[] chest = new int[54]; chest[0] = 5; chest[27] = 2;
            guest.sendKv("chest", "3," + (y + 1) + ",3", chest);
            pump(guest, 25);
            check((srv.world.getBlockIfLoaded(3, y, 3) & 0xFF) == 1, "a builder's block lands in the server's world");
            check(srv.chestIds.containsKey("3," + (y + 1) + ",3"), "a container change from a player is kept by the server");

            check(srv.command("open on").contains("Anyone"), "console: open on");
            MarshintineCoop visitor = new MarshintineCoop(new G(V016Test.flatWorld()), st, null);
            String vj = visitor.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            for (int i = 0; i < 10; i++) { visitor.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(20); }
            visitor.requestBlock(4, y, 4, 1, 0);
            for (int i = 0; i < 15; i++) { visitor.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(20); }
            check(vj == null && (srv.world.getBlockIfLoaded(4, y, 4) & 0xFF) != 1, "with open on, strangers join as visitors who can't build");
            visitor.leave();

            // web panel
            int pp = srv.panel.boundPort();
            HttpClient http = insecure();
            String base = "https://localhost:" + pp;
            HttpResponse<String> r0 = http.send(HttpRequest.newBuilder(URI.create(base + "/api/status")).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> r1 = http.send(HttpRequest.newBuilder(URI.create(base + "/?token=wrong")).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> r2 = http.send(HttpRequest.newBuilder(URI.create(base + "/?token=" + srv.panel.token)).build(), HttpResponse.BodyHandlers.ofString());
            String cookie = r2.headers().firstValue("Set-Cookie").orElse("");
            check(srv.panel.secure && r0.statusCode() == 401 && r1.statusCode() == 403 && r2.statusCode() == 303 && cookie.contains("HttpOnly") && cookie.contains("SameSite=Strict"),
                    "the panel is HTTPS, refuses no token and a wrong token, and sets an HttpOnly cookie for the right one");
            String c = cookie.split(";")[0];
            HttpResponse<String> st1 = http.send(HttpRequest.newBuilder(URI.create(base + "/api/status")).header("Cookie", c).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> page = http.send(HttpRequest.newBuilder(URI.create(base + "/")).header("Cookie", c).build(), HttpResponse.BodyHandlers.ofString());
            check(st1.statusCode() == 200 && st1.body().contains("\"realm\":\"Glen Server\"") && st1.body().contains("Builder") && page.body().contains("Marshintine") && page.body().contains(srv.panel.token),
                    "status and the dashboard show the realm and who is on");
            HttpRequest.BodyPublisher bp = HttpRequest.BodyPublishers.ofString("line=time%20night");
            HttpResponse<String> noHeader = http.send(HttpRequest.newBuilder(URI.create(base + "/api/command")).header("Cookie", c).POST(bp).build(), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> withHeader = http.send(HttpRequest.newBuilder(URI.create(base + "/api/command")).header("Cookie", c).header("X-Marsh-Token", srv.panel.token).POST(HttpRequest.BodyPublishers.ofString("line=time%20night")).build(), HttpResponse.BodyHandlers.ofString());
            check(noHeader.statusCode() == 403 && withHeader.statusCode() == 200 && withHeader.body().contains("Time set"), "commands need the token header too (no cross-site requests)");
            check(MarshintineServerPanel.json(Map.of("x", "<script>\"")).equals("{\"x\":\"\\u003cscript\\u003e\\\"\"}"), "panel JSON escapes markup");

            String ban = srv.command("ban Builder");
            pump(guest, 5);
            check(ban.contains("Banned") && Files.readString(MarshintineDedicatedServer.serverDir().resolve("banned.txt")).contains(gs.uuid().toString()), "ban kicks and writes server/banned.txt");
            srv.shutdown();
            loop.join(3000);
            Path realm = MarshintineRealmStorage.getRealmFolder("Glen Server", 4242L);
            check(Files.exists(MarshintinePlayerData.worldFile(realm)) && Files.isDirectory(realm.resolve("worlds/highlands/regions")), "stopping saves world.dat and the regions (data/ and worlds/highlands/regions since v0.1.174)");

            MarshintineDedicatedServer again = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Glen Server", "4242", 0, 0, false, false, false), hs);
            check((again.world.getBlock(3, y, 3) & 0xFF) == 1 && again.chestIds.containsKey("3," + (y + 1) + ",3") && again.coop.banned.contains(gs.uuid()), "after a restart the block, the container and the ban are still there");
            MarshintineCoop back = new MarshintineCoop(new G(V016Test.flatWorld()), gs, null);
            again.coop.friends.add(f);
            String bj = back.join("127.0.0.1", again.coop.port(), again.dataHash);
            check(bj != null && bj.contains("banned"), "a banned player stays out");
            again.shutdown();
        } finally { MarshintineRealmStorage.REALMS_DIR = oldRealms; }
    }

    /** The real game: the launcher compiles it and starts it with java (here as a --server, since there is no screen). */
    static void endToEnd() throws Exception {
        Path g = Files.createTempDirectory("lo_e2e");
        try (Stream<Path> s = Files.list(ROOT)) {
            for (Path p : s.toList()) {
                String n = p.getFileName().toString();
                if (Set.of("realms", "server", "build", "backups", "mods", "logs", ".gradle", "profiles", "lib").contains(n)) continue;
                Files.createSymbolicLink(g.resolve(n), p);
            }
        }
        Files.createDirectories(g.resolve("mods"));
        // this sandbox has no Gradle cache: the LWJGL jars sit next to the checkout, so hand them over in lib/ (a real folder the launcher also reads)
        Files.createDirectories(g.resolve("lib"));
        try (Stream<Path> s = Files.list(Paths.get(TestPaths.p("/home/claude/work/libs")))) { for (Path j : s.filter(x -> x.getFileName().toString().startsWith("lwjgl")).toList()) Files.copy(j, g.resolve("lib").resolve(j.getFileName())); }
        long t0 = System.currentTimeMillis();
        String err = GameStarter.ensureCompiled(g, m -> { });
        long secs = (System.currentTimeMillis() - t0) / 1000;
        check(err == null && Files.exists(g.resolve(GameStarter.OWN_CLASSES).resolve("xyz/etworks/marshintine/MarshintineSafeLauncher.class")), "the launcher compiles the whole game without Gradle (" + secs + " s)" + (err == null ? "" : ": " + err));
        if (err != null) return;
        List<String> cmd = GameStarter.commandLine(g, List.of("--server", "--portable", "--realm", "E2E", "--seed", "77", "--port", "0", "--no-panel"), xyz.etworks.marshlauncher.MarshintinePlatformPaths.os(), Paths.get(System.getProperty("java.home")));
        Process p = new ProcessBuilder(cmd).directory(g.toFile()).redirectErrorStream(true).start();
        BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
        boolean open = false; long until = System.currentTimeMillis() + 120_000;
        List<String> seen = new ArrayList<>();
        for (String line; System.currentTimeMillis() < until && (line = r.readLine()) != null; ) { seen.add(line); if (line.contains("is open on port")) { open = true; break; } }
        if (open) { p.getOutputStream().write("stop\n".getBytes(StandardCharsets.UTF_8)); p.getOutputStream().flush(); }
        boolean ended = p.waitFor(60, TimeUnit.SECONDS);
        if (!ended) p.destroyForcibly();
        check(open && ended && p.exitValue() == 0, "the started game runs (--server), takes the stop command and exits cleanly" + (open ? "" : ": " + String.join(" | ", seen.subList(Math.max(0, seen.size() - 5), seen.size()))));
        boolean wrote; try (Stream<Path> w = Files.walk(g.resolve("realms"))) { wrote = w.anyMatch(x -> x.getFileName().toString().equals("world.dat")); } catch (IOException e) { wrote = false; }
        check(wrote, "the server wrote its realm (world.dat) in the portable data folder");
    }

    static void build() throws Exception {
        String kts = Files.readString(LAUNCHER.resolve("build.gradle.kts")), wrap = Files.readString(LAUNCHER.resolve("gradle/wrapper/gradle-wrapper.properties"));
        check(wrap.contains("gradle-9.1.0-bin.zip") && kts.contains("options.release.set(21)") && !kts.contains("toolchain"), "MarshLauncher builds with Gradle 9.1 (runs on Java 25) and targets Java 21 without a toolchain download");
        check(kts.startsWith("\uFEFF") && kts.chars().filter(ch -> ch == '\r').count() == 1, "build.gradle.kts keeps its BOM and its one CR line");
    }
}
