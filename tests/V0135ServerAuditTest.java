package xyz.etworks.marshintine;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Alpha v0.1.35: an audit of the headless server end to end: hostile links, odd console input, damaged files. */
public class V0135ServerAuditTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        clean();
        files();
        server();
        System.out.println(fails == 0 ? "ALL V0135 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void clean() {
        check(MarshintineCoop.clean("hi\n[SERVER] fake\r\u001b[31mred\u0085x\u2028y\u0000z").equals("hi[SERVER] fake[31mredxyz"), "chat loses newlines, escapes and other control characters");
        check(MarshintineCoop.clean("\u0001ME waves").equals("\u0001ME waves") && MarshintineCoop.clean("a\u0001ME").equals("aME"), "but keeps the /me marker at the start (only there)");
        check(MarshintineCoop.clean("Ceud mìle fàilte 🌄").equals("Ceud mìle fàilte 🌄") && MarshintineCoop.clean(null).isEmpty(), "accents, Gaelic and emoji are untouched");
    }

    static void files() throws Exception {
        Path dir = Files.createTempDirectory("f135");
        Path junk = dir.resolve("junk.prop");
        byte[] b = new byte[4096]; new Random(135).nextBytes(b); Files.write(junk, b);
        MarshintineServerProperties p = MarshintineServerProperties.load(junk);
        check(p.port == MarshintineCoop.PORT && p.realm.equals("Server Realm") && !p.warnings.isEmpty(), "a settings file full of random bytes gives the defaults and a warning");
        Files.writeString(junk, "game.server_properties({ port: 50000, motd: \"half a fi");
        MarshintineServerProperties h = MarshintineServerProperties.load(junk);
        check(!h.warnings.isEmpty(), "a file cut off half way warns " + h.warnings);
        Files.writeString(junk, "\uFEFFgame.server_properties({ port: 50001 })");
        check(MarshintineServerProperties.load(junk).port == 50001, "a file saved with a BOM (Windows Notepad) still reads");
        Files.writeString(junk, "game.server_properties({\r\n  port: 50002,\r\n  motd: \"crlf\"\r\n})\r\n");
        MarshintineServerProperties crlf = MarshintineServerProperties.load(junk);
        check(crlf.port == 50002 && crlf.motd.equals("crlf") && crlf.warnings.isEmpty(), "and so does one with Windows line endings");
        Files.writeString(junk, "game.server_properties({ motd: \"" + "\\n".repeat(3) + "x\" })");
        check(!MarshintineServerProperties.load(junk).motd.contains("\n"), "a MOTD can't smuggle line breaks into chat");
    }

    static class G implements MarshintineCoop.Game {
        final String hash; final InfiniteChunkWorld w = V016Test.flatWorld(); final List<String> lines = new CopyOnWriteArrayList<>();
        G(String hash) { this.hash = hash; }
        public String realmName() { return "g"; } public long seed() { return 0; } public String dataHash() { return hash; }
        public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
        public void chat(String l) { lines.add(l); }
        public void applyKv(String ns, String key, int[] v) { }
    }

    static void pump(MarshintineCoop c, int n) throws Exception { for (int i = 0; i < n; i++) { c.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); } }

    static String joinRetry(MarshintineCoop c, int port, String hash) throws Exception {
        String r = "not tried";
        for (int t = 0; t < 3 && r != null; t++) { r = c.join("127.0.0.1", port, hash); if (r != null) Thread.sleep(400); }
        return r;
    }

    static void server() throws Exception {
        Path tmp = Files.createTempDirectory("srv135");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
        MarshintineDedicatedServer srv = null;
        List<MarshintineCoop> clients = new ArrayList<>();
        try {
            MarshintineSession hs = V018Test.sess("Keeper"), a = V018Test.sess("Ailsa"), b = V018Test.sess("Brodie");
            MarshintineServerProperties props = MarshintineServerProperties.defaults(); props.panel = false;
            srv = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Audit 135", "135", 0, 0, true, false, false), hs, props);
            Path propFile = tmp.resolve(MarshintineServerProperties.FILE_NAME); props.write(propFile); srv.propFile = propFile;
            Thread loop = new Thread(srv::run, "test-server-135"); loop.setDaemon(true); loop.start();
            int port = srv.coop.port();

            // --- hostile links -------------------------------------------------------------------------------------
            for (byte[] junk : List.of(new byte[]{0, 0, 0, 0}, new byte[]{0x7f, -1, -1, -1, 1}, new byte[]{-1, -1, -1, -1}, "GET / HTTP/1.1\r\nHost: x\r\n\r\n".getBytes(), new byte[]{0, 0, 0, 5, 1, 0})) {
                try (Socket s = new Socket("127.0.0.1", port)) { s.setSoTimeout(3000); s.getOutputStream().write(junk); s.getOutputStream().flush(); try { s.getInputStream().read(new byte[256]); } catch (IOException ignored) { } }
            }
            Random rnd = new Random(1350);
            for (int k = 0; k < 20; k++) {
                byte[] junk = new byte[1 + rnd.nextInt(600)]; rnd.nextBytes(junk);
                try (Socket s = new Socket("127.0.0.1", port)) { s.setSoTimeout(2000); s.getOutputStream().write(junk); s.getOutputStream().flush(); try { s.getInputStream().read(new byte[256]); } catch (IOException ignored) { } }
            }
            G ga = new G(srv.dataHash);
            MarshintineCoop ca = new MarshintineCoop(ga, a, null); clients.add(ca);
            check(joinRetry(ca, port, srv.dataHash) == null, "after 25 links of garbage (zero, huge and negative lengths, an HTTP request, random bytes) a real player still joins");

            // a HELLO with a forged name: refused before any key work
            try (Socket s = new Socket("127.0.0.1", port)) {
                s.setSoTimeout(5000);
                DataOutputStream o = new DataOutputStream(s.getOutputStream());
                ByteArrayOutputStream body = new ByteArrayOutputStream(); DataOutputStream bo = new DataOutputStream(body);
                bo.writeInt(MarshintineCoop.VERSION); bo.writeUTF(UUID.randomUUID().toString()); bo.writeUTF("Keeper\n[SERVER] Saved");
                o.writeInt(body.size() + 1); o.writeByte(MarshintineCoop.HELLO); o.write(body.toByteArray()); o.flush();
                DataInputStream in = new DataInputStream(s.getInputStream());
                int len = in.readInt(); int type = in.readUnsignedByte(); String why = in.readUTF();
                check(type == MarshintineCoop.REJECT && why.contains("name"), "a HELLO whose name has a line break is refused: " + why.replace('\n', ' '));
            }

            // the handshake cap: idle links from one address can't lock everyone out
            List<Socket> idle = new ArrayList<>();
            for (int k = 0; k < MarshintineCoop.MAX_HANDSHAKES_PER_IP; k++) idle.add(new Socket("127.0.0.1", port));
            Thread.sleep(300);
            boolean dropped;
            try (Socket extra = new Socket("127.0.0.1", port)) { extra.setSoTimeout(3000); dropped = extra.getInputStream().read() == -1; } catch (IOException e) { dropped = true; }
            check(dropped, "a fifth idle link from one address is closed at once (" + MarshintineCoop.MAX_HANDSHAKES_PER_IP + " may wait in the handshake)");
            for (Socket s : idle) s.close();
            Thread.sleep(400);
            G gb = new G(srv.dataHash);
            MarshintineCoop cb = new MarshintineCoop(gb, b, null); clients.add(cb);
            check(joinRetry(cb, port, srv.dataHash) == null, "and once they go, players get in again (the slots are given back)");

            // --- chat ----------------------------------------------------------------------------------------------
            pump(ca, 20); pump(cb, 20);
            ca.sendChat("hello\n[SERVER] Server stopped.\u001b[2J");
            for (int k = 0; k < 60 && gb.lines.stream().noneMatch(l -> l.startsWith("<Ailsa> hello")); k++) { pump(ca, 1); pump(cb, 1); }
            String got = gb.lines.stream().filter(l -> l.startsWith("<Ailsa> hello")).findFirst().orElse("");
            check(got.equals("<Ailsa> hello[SERVER] Server stopped.[2J"), "a chat line can't forge a second line or clear a terminal: " + got.replace('\u001b', '~'));
            check(srv.logTail().stream().noneMatch(l -> l.contains("\n") || l.contains("\u001b")), "nor reach the server log with control characters");
            int before = (int) gb.lines.stream().filter(l -> l.startsWith("<Ailsa> spam")).count();
            for (int k = 0; k < 25; k++) ca.sendChat("spam " + k);
            for (int k = 0; k < 40; k++) { pump(ca, 1); pump(cb, 1); }
            int spam = (int) gb.lines.stream().filter(l -> l.startsWith("<Ailsa> spam")).count() - before;
            check(spam > 0 && spam <= 9, "a flood of 25 lines at once is cut to a burst (" + spam + " got through)");
            check(ga.lines.stream().anyMatch(l -> l.contains("Slow down")), "and the sender is told, once");
            check(ga.lines.stream().filter(l -> l.contains("Slow down")).count() == 1, "only once");
            Thread.sleep(4200);
            ca.sendChat("after the pause");
            for (int k = 0; k < 40 && gb.lines.stream().noneMatch(l -> l.equals("<Ailsa> after the pause")); k++) { pump(ca, 1); pump(cb, 1); }
            check(gb.lines.stream().anyMatch(l -> l.equals("<Ailsa> after the pause")), "after a pause they can talk again");
            ca.sendChat("   ");
            ca.whisper("Brodie\nX", "psst\nhi");
            for (int k = 0; k < 30; k++) { pump(ca, 1); pump(cb, 1); }
            check(gb.lines.stream().noneMatch(l -> l.equals("<Ailsa>    ")), "blank lines aren't sent");
            check(gb.lines.stream().noneMatch(l -> l.contains("\n")) && ga.lines.stream().noneMatch(l -> l.contains("\n")), "whispers are cleaned the same way");

            // --- console -------------------------------------------------------------------------------------------
            check(srv.command("time NaN").startsWith("time ") && srv.command("time Infinity").startsWith("time ") && srv.command("time -5").startsWith("time "), "time refuses NaN, Infinity and negatives");
            check(srv.command("time 30000").equals("Time set to 6000"), "a tick count past a day wraps into the day");
            Thread.sleep(200);
            check(Double.isFinite(srv.worldTicks), "the clock is still a number");
            check(srv.command("open banana").equals("open takes on or off") && srv.coop.openToLan, "open banana no longer quietly closes the realm");
            check(srv.command("open off").startsWith("Only friends") && !srv.coop.openToLan && !MarshintineServerProperties.load(propFile).open, "open off works and is kept in the settings file");
            check(srv.command("open on").startsWith("Anyone") && MarshintineServerProperties.load(propFile).open, "open on too");
            check(srv.command("open").startsWith("Open:"), "open with nothing says how it stands");
            String said = srv.command("say \u001b[31mred\nsecond line");
            check(!said.contains("\u001b") && !said.contains("\n") && said.startsWith("[Server] "), "console and panel input loses control characters: " + said.replace('\u001b', '~'));
            check(srv.command("say " + "x".repeat(5000)).length() <= 600, "and very long input is cut");
            check(srv.command("frobnicate").startsWith("Unknown command") && srv.command("").isEmpty() && srv.command(null).isEmpty(), "unknown and empty commands are harmless");
            check(srv.command("unban not-a-uuid").equals("unban takes a UUID") && srv.command("max-players 99999999999").contains("number"), "bad arguments get a message, not an exception");

            // a settings file that can't be written: the change still applies, and the console says why it wasn't kept
            Path dirAsFile = tmp.resolve("not_a_file.prop"); Files.createDirectories(dirAsFile.resolve("x"));
            srv.propFile = dirAsFile;
            check(srv.command("motd Still works").equals("MOTD: Still works"), "a change applies even when the settings file can't be written");
            check(srv.logTail().stream().anyMatch(l -> l.contains("Could not update") && l.contains("not_a_file.prop")), "and the log says it wasn't kept");
            srv.propFile = propFile;

            // chunks are let go when nobody is near
            for (MarshintineCoop c : clients) c.leave();
            clients.clear();
            Thread.sleep(500);
            for (int cx = 40; cx < 46; cx++) for (int cz = 40; cz < 46; cz++) srv.world.getOrCreateChunk(cx, cz);
            int had = srv.world.chunks.size();
            int gone = srv.unloadFarChunks();
            check(gone >= 36 && srv.world.chunks.size() == had - gone, "untouched chunks far from everyone are unloaded (" + gone + " of " + had + ")");
        } finally {
            for (MarshintineCoop c : clients) try { c.leave(); } catch (Throwable ignored) { }
            if (srv != null) srv.shutdown();
            MarshintineRealmStorage.REALMS_DIR = oldRealms;
        }

        // the port is taken: a clear failure, not a hang
        try (ServerSocket taken = new ServerSocket(0)) {
            Path tmp2 = Files.createTempDirectory("srv135b");
            Path old = MarshintineRealmStorage.REALMS_DIR;
            MarshintineRealmStorage.REALMS_DIR = tmp2.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
            String err = null;
            MarshintineDedicatedServer s2 = null;
            try { s2 = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Taken 135", "1", taken.getLocalPort(), 0, false, false, false), V018Test.sess("Keeper"), null); }
            catch (IOException e) { err = e.getMessage(); }
            finally { if (s2 != null) s2.shutdown(); MarshintineRealmStorage.REALMS_DIR = old; }
            check(err != null, "a port already in use stops the server with a reason (" + err + ")");
        }
        String ds = src("MarshintineDedicatedServer.java");
        check(ds.contains("Could not start: \" + e.getMessage()); System.exit(1)"), "main reports it and exits with code 1, so systemd and Docker see the failure");
    }
}
