package xyz.etworks.marshintine;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Alpha v0.1.31: audit of the chat mesh's network paths and the UI's text fields; render-path rule. */
public class V0131AuditTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        mesh(); text(); chat(); renderRule();
        System.out.println(fails == 0 ? "ALL V0131 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void mesh() throws Exception {
        check(!MarshintineIrcMesh.relayable(new InetSocketAddress("127.0.0.1", 48310)) && !MarshintineIrcMesh.relayable(new InetSocketAddress("239.1.2.3", 48310))
                && !MarshintineIrcMesh.relayable(new InetSocketAddress("10.0.0.5", 53)) && !MarshintineIrcMesh.relayable(new InetSocketAddress("0.0.0.0", 48310))
                && MarshintineIrcMesh.relayable(new InetSocketAddress("10.0.0.5", 48310)) && MarshintineIrcMesh.relayable(new InetSocketAddress("192.168.1.20", 50000)),
                "peer lists can't point us at loopback, multicast, wildcard or privileged ports (no reflection); LAN and internet peers still work");
        check(MarshintineIrcMesh.cap("x".repeat(500), 64).length() == 64 && MarshintineIrcMesh.cap(null, 4).isEmpty() && MarshintineIrcMesh.cap("abc", 64).equals("abc"), "status fields are capped");
        MarshintineSession me = V018Test.sess("Morag");
        MarshintineIrcMesh m = new MarshintineIrcMesh(me, null, null);
        for (int i = 0; i < MarshintineIrcMesh.MAX_PEERS; i++) { MarshintineIrcMesh.Peer p = new MarshintineIrcMesh.Peer(); p.lastSeen = 1000 + i; UUID u = new UUID(1, i); p.uuid = u; m.peers.put(u, p); m.rate.put(u, new ArrayDeque<>()); }
        m.evictOldestPeer();
        check(m.peers.size() == MarshintineIrcMesh.MAX_PEERS - 1 && !m.peers.containsKey(new UUID(1, 0)) && !m.rate.containsKey(new UUID(1, 0)), "past " + MarshintineIrcMesh.MAX_PEERS + " peers the one heard from longest ago is dropped, with its rate counter");
        String mesh = src("MarshintineIrcMesh.java");
        check(mesh.contains("if (!peers.containsKey(p.from) && peers.size() >= MAX_PEERS) evictOldestPeer();") && mesh.contains("addresses.size() < MAX_ADDRESSES"), "the receive path enforces both limits");
        check(mesh.contains("o.writeShort(p.x25519.length); o.write(p.x25519);") && mesh.contains("byte[] signedBytes(Packet p) throws IOException { int ttl = p.ttl; p.ttl = 0;"),
                "audit: the signature covers every field but the TTL, the X25519 key included (no key swap by a relay)");
        // a status with a bad port is not joinable
        MarshintineSession other = V018Test.sess("Hamish");
        V018Test.Hub hub = new V018Test.Hub();
        InetSocketAddress A = new InetSocketAddress("10.0.2.1", 1), B = new InetSocketAddress("10.0.2.2", 1);
        hub.links.put(A, Set.of(B)); hub.links.put(B, Set.of(A));
        MarshintineIrcMesh ma = new MarshintineIrcMesh(other, null, null), mb = new MarshintineIrcMesh(me, null, null);
        hub.nodes.put(A, ma); hub.nodes.put(B, mb);
        ma.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(A)); mb.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(B)); hub.settle();
        ma.send(MarshintineIrcMesh.Type.STATUS, MarshintineIrcMesh.LOBBY, null, ("x".repeat(300) + "|realm|1|host|99999").getBytes(StandardCharsets.UTF_8)); hub.settle();
        MarshintineIrcMesh.Peer seen = mb.peers.get(other.uuid());
        check(seen != null && seen.status.length() == 64 && !seen.joinable && seen.joinPort == 0, "a status with an oversized text and an impossible port is trimmed and not offered as joinable");
    }

    static void text() throws Exception {
        check(BetaMenuSystem.textChar('A') && BetaMenuSystem.textChar('é') && BetaMenuSystem.textChar(' ') && !BetaMenuSystem.textChar('|') && !BetaMenuSystem.textChar('\n')
                && !BetaMenuSystem.textChar(0x2028) && !BetaMenuSystem.textChar(0x1F600) && !BetaMenuSystem.textChar(0x200E) && !BetaMenuSystem.textChar(7),
                "realm names and seeds take printable text only (no control or line-separator characters that could write extra lines into level files)");
        BetaMenuSystem menu = new BetaMenuSystem(Files.createTempDirectory("menu").resolve("realms.txt"));
        menu.screen = BetaMenuSystem.Screen.CREATE_REALM; menu.activeInputField = 0; menu.newRealmName = "";
        for (int cp : new int[]{'G', 'l', 0x2028, 'e', '\n', 'n', 0x1F600}) menu.handleCharInput(cp);
        check(menu.newRealmName.equals("Glen"), "typing into the realm name keeps the letters and drops the rest (" + menu.newRealmName + ")");
    }

    static void chat() {
        SlashCommandSystem c = new SlashCommandSystem();
        c.openChat(""); c.typeChar('t'); c.typeChar('h'); c.typeChar('i');
        SlashCommandSystem d = new SlashCommandSystem();
        d.openChat("/"); d.typeChar('/'); d.typeChar('t'); d.typeChar('p');
        check(c.input.equals("hi") && d.input.equals("/tp"), "the T or / that opens chat is not typed into it (was \"thi\" and \"//tp\")");
        SlashCommandSystem e = new SlashCommandSystem();
        e.openChat(""); try { Thread.sleep(200); } catch (InterruptedException ignored) { } e.typeChar('o'); e.typeChar('k');
        check(e.input.equals("ok"), "opened another way (mouse button, gamepad), the first letter typed later still counts");
    }

    static void renderRule() throws Exception {
        String app = src("MarshintineGameApp.java");
        int bad = 0;
        for (String l : app.split("\n")) if ((l.contains("selectionBox(") || l.contains("byte aimId") || l.contains("byte tid = targetBlock != null")) && l.contains("chunkWorld.getBlock(targetBlock")) bad++;
        check(bad == 0, "the frame never calls chunkWorld.getBlock() (selection box, aim and tool tip read the loaded block)");
    }
}
