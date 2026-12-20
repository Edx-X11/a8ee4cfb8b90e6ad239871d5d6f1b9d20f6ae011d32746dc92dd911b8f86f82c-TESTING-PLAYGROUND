package xyz.etworks.marshintine;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.20: the MULTIPLAYER screen on the title menu. Saved servers ({@code servers.txt} in the data folder),
 * realms found on the local network (a small UDP beacon that co-op hosts send while open to LAN) and direct connect.
 */
public final class MarshintineMultiplayer {
    private MarshintineMultiplayer() { }

    public static final int BEACON_PORT = 48321;
    static final String BEACON = "MARSHINTINE_COOP|";

    /** A server: a name, a host and a port. {@code lan} entries come from the beacon and are not saved. */
    public record Server(String name, String host, int port, boolean lan) {
        public String address() { return host + (port == MarshintineCoop.PORT ? "" : ":" + port); }
    }

    // ---- saved servers ------------------------------------------------------------------------------------------------
    public static final List<Server> saved = new ArrayList<>();
    public static Path savedFile = Paths.get("servers.txt");

    /** Parses "host", "host:port" or "[ipv6]:port"; null when it isn't an address. */
    public static Server parse(String name, String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty() || t.length() > 253 || t.chars().anyMatch(ch -> ch <= ' ' || ch == '|')) return null;
        String host = t; int port = MarshintineCoop.PORT;
        if (t.startsWith("[")) { int e = t.indexOf(']'); if (e < 0) return null; host = t.substring(1, e); if (t.length() > e + 1) { if (t.charAt(e + 1) != ':') return null; port = num(t.substring(e + 2)); } }
        else if (t.indexOf(':') == t.lastIndexOf(':') && t.indexOf(':') > 0) { host = t.substring(0, t.indexOf(':')); port = num(t.substring(t.indexOf(':') + 1)); }
        if (port < 1 || port > 65535 || host.isEmpty()) return null;
        return new Server(name == null || name.isBlank() ? host : name, host, port, false);
    }
    static int num(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return -1; } }

    public static void load(Path f) {
        savedFile = f; saved.clear();
        try {
            if (Files.exists(f)) for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                String[] p = l.split("\\|", -1);
                if (p.length >= 2 && !l.startsWith("#")) { Server s = parse(p[0], p[1]); if (s != null && saved.size() < 64) saved.add(s); }
            }
        } catch (Exception e) { System.out.println("[SERVERS] could not read " + f + ": " + e.getMessage()); }
    }
    public static void save() {
        try {
            StringBuilder b = new StringBuilder("# Marshintine saved servers: name|host[:port]\n");
            for (Server s : saved) b.append(s.name().replace('|', ' ')).append('|').append(s.address()).append('\n');
            if (savedFile.getParent() != null) Files.createDirectories(savedFile.getParent());
            Files.writeString(savedFile, b, StandardCharsets.UTF_8);
        } catch (Exception e) { System.out.println("[SERVERS] could not save: " + e.getMessage()); }
    }

    // ---- LAN beacon ---------------------------------------------------------------------------------------------------
    public static final List<Server> lan = new CopyOnWriteArrayList<>();
    static volatile Thread scanner, beacon;
    static volatile boolean scanning, beaconOn;
    static volatile String beaconRealm = ""; static volatile int beaconPort;

    /** The beacon line a host sends: realm names are trimmed and cleaned so a line always parses. */
    public static String beaconLine(String realm, int port) {
        String r = realm == null ? "" : realm.replaceAll("[|\\p{Cntrl}]", " ").trim();
        if (r.length() > 40) r = r.substring(0, 40);
        return BEACON + port + "|" + r + "|" + MarshintineVersion.NUMBER;
    }
    /** Reads a beacon line from address ip; null when it isn't one of ours or is for another game version. */
    public static Server readBeacon(String line, String ip) {
        if (line == null || !line.startsWith(BEACON) || line.length() > 200) return null;
        String[] p = line.split("\\|", -1);
        if (p.length < 4 || !p[3].equals(MarshintineVersion.NUMBER)) return null;
        int port = num(p[1]);
        if (port < 1 || port > 65535) return null;
        return new Server(p[2].isBlank() ? "LAN REALM" : p[2], ip, port, true);
    }

    /** Hosts call this while their realm is open to LAN. */
    public static synchronized void startBeacon(String realm, int port) {
        beaconRealm = realm; beaconPort = port; beaconOn = true;
        if (beacon != null) return;
        beacon = new Thread(() -> {
            try (DatagramSocket ds = new DatagramSocket()) {
                ds.setBroadcast(true);
                while (beaconOn) {
                    byte[] m = beaconLine(beaconRealm, beaconPort).getBytes(StandardCharsets.UTF_8);
                    try { ds.send(new DatagramPacket(m, m.length, InetAddress.getByName("255.255.255.255"), BEACON_PORT)); } catch (Exception ignored) { }
                    Thread.sleep(1500);
                }
            } catch (Exception ignored) { }
            beacon = null;
        }, "marshintine-lan-beacon");
        beacon.setDaemon(true); beacon.start();
    }
    public static void stopBeacon() { beaconOn = false; }

    /** Listens for hosts while the MULTIPLAYER screen is open. */
    public static synchronized void startScan() {
        scanning = true;
        if (scanner != null) return;
        scanner = new Thread(() -> {
            try (DatagramSocket ds = new DatagramSocket(null)) {
                ds.setReuseAddress(true); ds.setSoTimeout(1000);
                ds.bind(new InetSocketAddress(BEACON_PORT));
                byte[] buf = new byte[256];
                while (scanning) {
                    DatagramPacket pkt = new DatagramPacket(buf, buf.length);
                    try { ds.receive(pkt); } catch (SocketTimeoutException t) { continue; }
                    Server s = readBeacon(new String(pkt.getData(), 0, pkt.getLength(), StandardCharsets.UTF_8), pkt.getAddress().getHostAddress());
                    if (s == null) continue;
                    lan.removeIf(o -> o.host().equals(s.host()) && o.port() == s.port());
                    if (lan.size() < 16) lan.add(s);
                }
            } catch (Exception e) { System.out.println("[LAN] scan stopped: " + e.getMessage()); }
            scanner = null;
        }, "marshintine-lan-scan");
        scanner.setDaemon(true); scanner.start();
    }
    public static void stopScan() { scanning = false; lan.clear(); }

    // ---- the screen ---------------------------------------------------------------------------------------------------
    public static int selected = -1;
    public static String status = "";
    /** Joins a server; returns a message (null or "" when joined). Set by the game. */
    public static java.util.function.BiFunction<String, Integer, String> joiner = (h, p) -> "NOT AVAILABLE";

    public static List<Server> rows() { List<Server> r = new ArrayList<>(saved); r.addAll(lan); return r; }

    public static void open() { startScan(); selected = -1; status = ""; }
    public static void close() { stopScan(); }

    static void panel(float x0, float y0, float x1, float y1, float r, float g, float b, float a) {
        glDisable(GL_TEXTURE_2D); glEnable(GL_BLEND); glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glColor4f(r, g, b, a); glBegin(GL_QUADS); glVertex2f(x0, y0); glVertex2f(x1, y0); glVertex2f(x1, y1); glVertex2f(x0, y1); glEnd(); glEnable(GL_TEXTURE_2D);
    }

    public static void render(BetaMenuSystem m, int w, int h) {
        int cx = w / 2;
        m.drawCentered(cx, 34, "MULTIPLAYER", 2.6f, 0.99f, 0.97f, 0.98f);
        List<Server> rows = rows();
        float y = 80;
        panel(cx - 300, 70, cx + 300, h - 190, 0.06f, 0.04f, 0.08f, 0.75f);
        if (rows.isEmpty()) m.drawCentered(cx, 120, "NO SERVERS YET: TYPE AN ADDRESS BELOW, OR OPEN A REALM TO LAN ON THIS NETWORK", 1.2f, 0.7f, 0.65f, 0.75f);
        for (int i = 0; i < rows.size() && y < h - 220; i++) {
            Server s = rows.get(i);
            if (i == selected) panel(cx - 296, y - 4, cx + 296, y + 34, 0.36f, 0.16f, 0.34f, 0.9f);
            txt(m, cx - 284, y, s.name().toUpperCase(Locale.ROOT), 1.5f, 1f, 0.9f, 0.96f);
            txt(m, cx - 284, y + 18, (s.lan() ? "ON THIS NETWORK - " : "") + s.address(), 1.1f, 0.7f, 0.65f, 0.78f);
            y += 42;
        }
        txt(m, cx - 300, h - 178, "ADDRESS (HOST OR HOST:PORT):", 1.2f, 0.8f, 0.74f, 0.86f);
        panel(cx - 300, h - 160, cx + 300, h - 128, 0.02f, 0.02f, 0.04f, 0.9f);
        txt(m, cx - 292, h - 152, m.directIpInput + ((System.nanoTime() / 500_000_000L) % 2 == 0 ? "_" : ""), 1.5f, 1f, 1f, 1f);
        m.drawButton(cx - 300, h - 116, 146, 32, "JOIN", true);
        m.drawButton(cx - 148, h - 116, 146, 32, "ADD SERVER", true);
        m.drawButton(cx + 4, h - 116, 146, 32, "REMOVE", selected >= 0 && selected < saved.size());
        m.drawButton(cx + 156, h - 116, 144, 32, "BACK", true);
        if (!status.isEmpty()) m.drawCentered(cx, h - 70, status, 1.3f, 1f, 0.75f, 0.45f);
    }

    /** Returns true when the click was used; sets {@code m.screen} itself when leaving. */
    public static boolean click(BetaMenuSystem m, double mx, double my, int w, int h) {
        int cx = w / 2;
        List<Server> rows = rows();
        float y = 80;
        for (int i = 0; i < rows.size() && y < h - 220; i++, y += 42)
            if (mx >= cx - 296 && mx <= cx + 296 && my >= y - 4 && my <= y + 34) { selected = i; m.directIpInput = rows.get(i).address(); return true; }
        if (in(mx, my, cx - 300, h - 116, 146, 32)) {
            Server s = parse(null, m.directIpInput);
            if (s == null) { status = "THAT IS NOT AN ADDRESS"; return true; }
            status = "JOINING " + s.address() + "...";
            String r = joiner.apply(s.host(), s.port());
            if (r != null && !r.isEmpty() && !r.startsWith("JOINED")) status = r; else close();
            return true;
        }
        if (in(mx, my, cx - 148, h - 116, 146, 32)) {
            Server s = parse(null, m.directIpInput);
            if (s == null) { status = "THAT IS NOT AN ADDRESS"; return true; }
            if (saved.stream().noneMatch(o -> o.address().equals(s.address()))) { saved.add(s); save(); status = "SAVED " + s.address(); }
            return true;
        }
        if (in(mx, my, cx + 4, h - 116, 146, 32) && selected >= 0 && selected < saved.size()) { saved.remove(selected); selected = -1; save(); return true; }
        if (in(mx, my, cx + 156, h - 116, 144, 32)) { close(); m.screen = BetaMenuSystem.Screen.TITLE; return true; }
        return false;
    }
    static boolean in(double mx, double my, float x, float y, float w, float h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    static void txt(BetaMenuSystem m, float x, float y, String s, float sc, float r, float g, float b) { m.drawText(Math.round(x), Math.round(y), s, sc, r, g, b); }
}
