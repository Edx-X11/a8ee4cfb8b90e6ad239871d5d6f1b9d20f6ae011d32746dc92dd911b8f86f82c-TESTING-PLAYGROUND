package xyz.etworks.marshintine;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Alpha v0.1.167: automatic port forwarding for the dedicated server, through the router's UPnP Internet Gateway
 * Device service (no libraries). The server asks the router to forward its TCP port to this machine, renews the
 * mapping while it runs (a one-hour lease, renewed every 30 minutes) and removes it on shutdown, and reports the
 * public address players outside the network can use.
 *
 * <p>Only routers on the local network are spoken to (SSDP multicast, then HTTP to the address that answered, which
 * must be a private address). A router without UPnP, or behind carrier-grade NAT, is reported plainly.
 */
public final class MarshintinePortForward {
    static final String SSDP_ADDR = "239.255.255.250";
    static final int SSDP_PORT = 1900;
    static final int LEASE_SECONDS = 3600;
    static final String[] SERVICES = {"urn:schemas-upnp-org:service:WANIPConnection:2", "urn:schemas-upnp-org:service:WANIPConnection:1", "urn:schemas-upnp-org:service:WANPPPConnection:1"};

    /** A router's port-mapping service. */
    public record Gateway(String controlUrl, String serviceType, String localIp) { }

    final int port;
    final Consumer<String> log;
    volatile Gateway gateway;
    volatile String externalIp;
    volatile boolean mapped;
    private Thread renewer;

    public MarshintinePortForward(int port, Consumer<String> log) { this.port = port; this.log = log; }

    public boolean mapped() { return mapped; }
    public String externalIp() { return externalIp; }

    /** Starts in the background: find the router, map the port, keep it mapped. */
    public void start() {
        renewer = new Thread(() -> {
            try {
                gateway = discover(3000);
                if (gateway == null) { log.accept("Port forwarding: no UPnP router answered. Forward TCP port " + port + " on your router by hand for players outside your network (or set upnp: false to stop trying)."); return; }
                while (!Thread.currentThread().isInterrupted()) {
                    boolean ok = add(gateway, port, LEASE_SECONDS);
                    if (ok && !mapped) {
                        mapped = true;
                        externalIp = externalIp(gateway);
                        if (externalIp != null && isPrivateOrShared(externalIp)) log.accept("Port forwarding: the router forwarded port " + port + ", but its own address (" + externalIp + ") is not public: your provider shares one address between homes (CGNAT), so players outside can't reach it this way. A VPN overlay (Tailscale, ZeroTier) or a hosted server will work.");
                        else log.accept("Port forwarding: TCP port " + port + " is open on the router. Players outside your network can join at " + (externalIp == null ? "your public address" : externalIp) + ":" + port);
                    } else if (!ok && !mapped) { log.accept("Port forwarding: the router refused (UPnP may be switched off in its settings). Forward TCP port " + port + " to " + gateway.localIp() + " by hand."); return; }
                    Thread.sleep(LEASE_SECONDS * 500L);
                }
            } catch (InterruptedException ignored) {
            } catch (Throwable t) { log.accept("Port forwarding stopped: " + t.getMessage()); }
        }, "server-upnp");
        renewer.setDaemon(true);
        renewer.start();
    }

    /** Removes the mapping (the server is stopping). */
    public void stop() {
        if (renewer != null) renewer.interrupt();
        Gateway g = gateway;
        if (g != null && mapped) { try { soap(g, "DeletePortMapping", "<NewRemoteHost></NewRemoteHost><NewExternalPort>" + port + "</NewExternalPort><NewProtocol>TCP</NewProtocol>"); } catch (Exception ignored) { } mapped = false; }
    }

    // ------------------------------------------------------------------------------------------

    /** Finds a gateway with a port-mapping service on the local network, or null. */
    public static Gateway discover(int timeoutMs) throws IOException {
        List<String> locations = new ArrayList<>();
        try (DatagramSocket s = new DatagramSocket()) {
            s.setSoTimeout(400);
            for (String st : new String[]{"urn:schemas-upnp-org:device:InternetGatewayDevice:1", "urn:schemas-upnp-org:device:InternetGatewayDevice:2"}) {
                byte[] msg = ("M-SEARCH * HTTP/1.1\r\nHOST: " + SSDP_ADDR + ":" + SSDP_PORT + "\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: " + st + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
                s.send(new DatagramPacket(msg, msg.length, InetAddress.getByName(SSDP_ADDR), SSDP_PORT));
            }
            long end = System.currentTimeMillis() + timeoutMs;
            byte[] buf = new byte[2048];
            while (System.currentTimeMillis() < end) {
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                try { s.receive(p); } catch (SocketTimeoutException e) { continue; }
                String loc = header(new String(p.getData(), 0, p.getLength(), StandardCharsets.US_ASCII), "location");
                if (loc != null && !locations.contains(loc)) locations.add(loc);
            }
        }
        for (String loc : locations) {
            Gateway g = describe(loc);
            if (g != null) return g;
        }
        return null;
    }

    static String header(String response, String name) {
        for (String line : response.split("\r?\n")) {
            int c = line.indexOf(':');
            if (c > 0 && line.substring(0, c).trim().equalsIgnoreCase(name)) return line.substring(c + 1).trim();
        }
        return null;
    }

    /** Reads a device description and picks its port-mapping service. Only private (local) routers are used. */
    static Gateway describe(String location) {
        try {
            URI u = URI.create(location);
            if (u.getHost() == null || !"http".equalsIgnoreCase(u.getScheme()) || !isPrivateOrShared(InetAddress.getByName(u.getHost()).getHostAddress())) return null;
            HttpResponse<String> r = client().send(HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(4)).GET().build(), HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) return null;
            Gateway g = parseDescription(r.body(), u, localAddressTowards(u.getHost(), u.getPort() < 0 ? 80 : u.getPort()));
            return g;
        } catch (Exception e) { return null; }
    }

    /** The port-mapping service of a device description (XML), resolved against where it came from. */
    static Gateway parseDescription(String xml, URI base, String localIp) {
        Matcher m = Pattern.compile("<service>(.*?)</service>", Pattern.DOTALL).matcher(xml);
        while (m.find()) {
            String svc = m.group(1);
            String type = tag(svc, "serviceType"), ctl = tag(svc, "controlURL");
            if (type == null || ctl == null) continue;
            for (String want : SERVICES) if (type.trim().equals(want)) {
                String baseUrl = tag(xml, "URLBase");
                URI b = baseUrl != null && !baseUrl.isBlank() ? URI.create(baseUrl.trim()) : base;
                return new Gateway(b.resolve(ctl.trim()).toString(), want, localIp);
            }
        }
        return null;
    }

    static String tag(String xml, String name) {
        Matcher m = Pattern.compile("<" + name + ">(.*?)</" + name + ">", Pattern.DOTALL).matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    static String localAddressTowards(String host, int port) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(host, port), 2000); return s.getLocalAddress().getHostAddress(); }
        catch (IOException e) {
            try {
                for (NetworkInterface ni : java.util.Collections.list(NetworkInterface.getNetworkInterfaces()))
                    if (ni.isUp() && !ni.isLoopback()) for (InetAddress a : java.util.Collections.list(ni.getInetAddresses())) if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
            } catch (IOException ignored) { }
            return null;
        }
    }

    static boolean add(Gateway g, int port, int lease) {
        if (g.localIp() == null) return false;
        try {
            String r = soap(g, "AddPortMapping", "<NewRemoteHost></NewRemoteHost><NewExternalPort>" + port + "</NewExternalPort><NewProtocol>TCP</NewProtocol>"
                    + "<NewInternalPort>" + port + "</NewInternalPort><NewInternalClient>" + g.localIp() + "</NewInternalClient><NewEnabled>1</NewEnabled>"
                    + "<NewPortMappingDescription>Marshintine server</NewPortMappingDescription><NewLeaseDuration>" + lease + "</NewLeaseDuration>");
            if (r != null) return true;
            // some routers only accept permanent mappings (error 725)
            return lease != 0 && soap(g, "AddPortMapping", "<NewRemoteHost></NewRemoteHost><NewExternalPort>" + port + "</NewExternalPort><NewProtocol>TCP</NewProtocol>"
                    + "<NewInternalPort>" + port + "</NewInternalPort><NewInternalClient>" + g.localIp() + "</NewInternalClient><NewEnabled>1</NewEnabled>"
                    + "<NewPortMappingDescription>Marshintine server</NewPortMappingDescription><NewLeaseDuration>0</NewLeaseDuration>") != null;
        } catch (Exception e) { return false; }
    }

    static String externalIp(Gateway g) {
        try { String r = soap(g, "GetExternalIPAddress", ""); String ip = r == null ? null : tag(r, "NewExternalIPAddress"); return ip == null || ip.isBlank() ? null : ip.trim(); }
        catch (Exception e) { return null; }
    }

    /** One SOAP call; the response body, or null for an error response. */
    static String soap(Gateway g, String action, String args) throws IOException, InterruptedException {
        String body = "<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\"><s:Body>"
                + "<u:" + action + " xmlns:u=\"" + g.serviceType() + "\">" + args + "</u:" + action + "></s:Body></s:Envelope>";
        HttpRequest rq = HttpRequest.newBuilder(URI.create(g.controlUrl())).timeout(Duration.ofSeconds(5))
                .header("Content-Type", "text/xml; charset=\"utf-8\"").header("SOAPAction", "\"" + g.serviceType() + "#" + action + "\"")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> r = client().send(rq, HttpResponse.BodyHandlers.ofString());
        return r.statusCode() == 200 ? r.body() : null;
    }

    static HttpClient client() { return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).proxy(java.net.ProxySelector.of(null)).build(); }

    /** 10/8, 172.16/12, 192.168/16, 169.254/16, 127/8 and the carrier-grade 100.64/10. */
    static boolean isPrivateOrShared(String ip) {
        String[] p = ip.split("\\.");
        if (p.length != 4) return false;
        try {
            int a = Integer.parseInt(p[0]), b = Integer.parseInt(p[1]);
            return a == 10 || a == 127 || (a == 172 && b >= 16 && b <= 31) || (a == 192 && b == 168) || (a == 169 && b == 254) || (a == 100 && b >= 64 && b <= 127);
        } catch (NumberFormatException e) { return false; }
    }
}
