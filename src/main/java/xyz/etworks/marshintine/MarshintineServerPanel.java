package xyz.etworks.marshintine;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * The server's web panel: {@code https://localhost:25580}. Shows the realm, players, time, weather and the log, and
 * runs say / kick / ban / open / time / save / stop.
 *
 * <ul>
 *   <li><b>HTTPS</b> with a self-signed certificate made once with the JDK's {@code keytool} and kept in
 *       {@code server/panel.p12} (the browser will ask you to accept it the first time). If no keytool is available
 *       the panel falls back to plain HTTP, still on 127.0.0.1 only, and says so.</li>
 *   <li><b>Only this computer</b> by default (127.0.0.1); {@code --panel-public} listens on every address.</li>
 *   <li><b>Token</b>: a random admin token in {@code server/panel_token.txt}, printed at start. Opening
 *       {@code /?token=...} sets an HttpOnly cookie; every action also needs the token in an
 *       {@code X-Marsh-Token} header, so another site can't make your browser run commands.</li>
 * </ul>
 */
public final class MarshintineServerPanel {
    final MarshintineDedicatedServer server;
    final Path dir;
    final int port;
    final boolean pub;
    final String token;
    HttpServer http;
    boolean secure;

    MarshintineServerPanel(MarshintineDedicatedServer server, Path dir, int port, boolean pub) throws IOException {
        this.server = server; this.dir = dir; this.port = port; this.pub = pub;
        Files.createDirectories(dir);
        this.token = loadOrMakeToken(dir.resolve("panel_token.txt"));
    }

    static String loadOrMakeToken(Path f) throws IOException {
        if (Files.exists(f)) { String t = Files.readString(f, StandardCharsets.UTF_8).trim(); if (t.length() >= 24) return t; }
        byte[] b = new byte[24]; new SecureRandom().nextBytes(b);
        String t = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        Files.writeString(f, t + "\n", StandardCharsets.UTF_8);
        return t;
    }

    public String url() { return (secure ? "https" : "http") + "://localhost:" + boundPort(); }
    public int boundPort() { return http == null ? port : http.getAddress().getPort(); }

    void start() throws Exception {
        InetSocketAddress at = pub ? new InetSocketAddress(port) : new InetSocketAddress(InetAddress.getLoopbackAddress(), port);
        SSLContext ssl = null;
        try { ssl = sslContext(); } catch (Exception e) { server.say("Panel certificate unavailable (" + e.getMessage() + "): using plain HTTP on 127.0.0.1"); }
        if (ssl != null) {
            HttpsServer s = HttpsServer.create(at, 0);
            s.setHttpsConfigurator(new HttpsConfigurator(ssl));
            http = s; secure = true;
        } else {
            http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
            secure = false;
        }
        http.setExecutor(Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "server-panel"); t.setDaemon(true); return t; }));
        http.createContext("/", this::handle);
        http.start();
    }

    void stop() { if (http != null) http.stop(0); }

    /** The panel's key and certificate: server/panel.p12, made with keytool the first time. */
    SSLContext sslContext() throws Exception {
        Path ks = dir.resolve("panel.p12"), pw = dir.resolve("panel.secret");
        if (!Files.exists(ks) || !Files.exists(pw)) makeCertificate(ks, pw);
        char[] pass = Files.readString(pw, StandardCharsets.UTF_8).trim().toCharArray();
        KeyStore store = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(ks)) { store.load(in, pass); }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(store, pass);
        SSLContext c = SSLContext.getInstance("TLS");
        c.init(kmf.getKeyManagers(), null, new SecureRandom());
        return c;
    }

    static void makeCertificate(Path ks, Path pw) throws Exception {
        Path keytool = Path.of(System.getProperty("java.home"), "bin", System.getProperty("os.name").toLowerCase().contains("win") ? "keytool.exe" : "keytool");
        if (!Files.exists(keytool)) throw new IOException("keytool not found in " + keytool.getParent());
        byte[] b = new byte[18]; new SecureRandom().nextBytes(b);
        String pass = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        Files.deleteIfExists(ks);
        Process p = new ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", "marshintine-panel", "-keyalg", "EC", "-groupname", "secp256r1",
                "-dname", "CN=localhost, O=Marshintine server panel", "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-validity", "3650",
                "-storetype", "PKCS12", "-keystore", ks.toString(), "-storepass", pass, "-keypass", pass).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!p.waitFor(60, TimeUnit.SECONDS) || p.exitValue() != 0 || !Files.exists(ks)) throw new IOException("keytool failed: " + out.trim());
        Files.writeString(pw, pass + "\n", StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------------------------------

    void handle(HttpExchange ex) throws IOException {
        try {
            String path = ex.getRequestURI().getPath();
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            ex.getResponseHeaders().add("X-Frame-Options", "DENY");
            ex.getResponseHeaders().add("Cache-Control", "no-store");
            ex.getResponseHeaders().add("Referrer-Policy", "no-referrer");
            if (path.equals("/") && q.containsKey("token")) {
                if (!same(q.get("token"), token)) { send(ex, 403, "text/plain", "Wrong token."); return; }
                ex.getResponseHeaders().add("Set-Cookie", "marsh_panel=" + token + "; HttpOnly; SameSite=Strict; Path=/" + (secure ? "; Secure" : ""));
                ex.getResponseHeaders().add("Location", "/");
                send(ex, 303, "text/plain", "");
                return;
            }
            if (!same(cookie(ex), token)) { send(ex, 401, "text/html; charset=utf-8", "<h2>Marshintine server panel</h2><p>Open the address the server printed (it ends in <code>?token=...</code>).</p>"); return; }
            switch (path) {
                case "/" -> send(ex, 200, "text/html; charset=utf-8", page());
                case "/api/status" -> send(ex, 200, "application/json", json(server.status()));
                case "/api/log" -> send(ex, 200, "application/json", json(Map.of("lines", server.logTail())));
                case "/api/command" -> {
                    if (!"POST".equals(ex.getRequestMethod())) { send(ex, 405, "text/plain", "POST only"); return; }
                    if (!same(ex.getRequestHeaders().getFirst("X-Marsh-Token"), token)) { send(ex, 403, "text/plain", "missing token header"); return; }
                    String body = new String(ex.getRequestBody().readNBytes(4096), StandardCharsets.UTF_8);
                    String line = query(body).getOrDefault("line", "");
                    send(ex, 200, "application/json", json(Map.of("result", server.command(line))));
                }
                default -> send(ex, 404, "text/plain", "Not found");
            }
        } catch (Exception e) {
            send(ex, 500, "text/plain", "error: " + e.getMessage());
        }
    }

    static boolean same(String a, String b) { return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8)); }

    static String cookie(HttpExchange ex) {
        List<String> cs = ex.getRequestHeaders().get("Cookie");
        if (cs == null) return null;
        for (String c : cs) for (String part : c.split(";")) { String p = part.trim(); if (p.startsWith("marsh_panel=")) return p.substring("marsh_panel=".length()); }
        return null;
    }

    static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null || raw.isEmpty()) return m;
        for (String kv : raw.split("&")) { int i = kv.indexOf('='); if (i > 0) m.put(URLDecoder.decode(kv.substring(0, i), StandardCharsets.UTF_8), URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8)); }
        return m;
    }

    static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(code, code == 303 || b.length == 0 ? -1 : b.length);
        if (b.length > 0 && code != 303) try (OutputStream o = ex.getResponseBody()) { o.write(b); }
        ex.close();
    }

    /** A tiny JSON writer for the panel's status (maps, lists, strings, numbers, booleans). */
    static String json(Object o) {
        if (o == null) return "null";
        if (o instanceof String s) {
            StringBuilder sb = new StringBuilder("\"");
            for (char c : s.toCharArray()) {
                switch (c) { case '"' -> sb.append("\\\""); case '\\' -> sb.append("\\\\"); case '\n' -> sb.append("\\n"); case '\r' -> sb.append("\\r"); case '\t' -> sb.append("\\t");
                    default -> { if (c < 0x20 || c == '<' || c == '>' || c == '&') sb.append(String.format("\\u%04x", (int) c)); else sb.append(c); } }
            }
            return sb.append('"').toString();
        }
        if (o instanceof Number || o instanceof Boolean) return o.toString();
        if (o instanceof Map<?, ?> m) { StringBuilder sb = new StringBuilder("{"); for (Map.Entry<?, ?> e : m.entrySet()) { if (sb.length() > 1) sb.append(','); sb.append(json(String.valueOf(e.getKey()))).append(':').append(json(e.getValue())); } return sb.append('}').toString(); }
        if (o instanceof Iterable<?> l) { StringBuilder sb = new StringBuilder("["); for (Object x : l) { if (sb.length() > 1) sb.append(','); sb.append(json(x)); } return sb.append(']').toString(); }
        return json(o.toString());
    }

    String page() { return PAGE.replace("%TOKEN%", token); }

    static final String PAGE = """
            <!DOCTYPE html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>Marshintine server</title>
            <style>
            :root{--bg:#18131D;--card:#261E2E;--line:#3A2C47;--rose:#F472B6;--text:#FDF7FA;--muted:#B8A6C4}
            *{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);font:15px/1.5 system-ui,Segoe UI,sans-serif}
            header{padding:18px 24px;border-bottom:1px solid var(--line);display:flex;gap:16px;align-items:baseline}
            h1{font-size:22px;margin:0}h1 span{color:var(--rose)}.muted{color:var(--muted)}
            main{display:grid;grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:16px;padding:20px 24px}
            .card{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:16px}
            .card h2{font-size:16px;margin:0 0 10px}table{width:100%;border-collapse:collapse}td,th{padding:6px 4px;text-align:left;border-bottom:1px solid var(--line)}
            button{background:var(--rose);color:#18131D;border:0;border-radius:8px;padding:7px 12px;font-weight:600;cursor:pointer;margin:2px}
            button.ghost{background:transparent;color:var(--text);border:1px solid var(--line)}
            input{background:#110D15;color:var(--text);border:1px solid var(--line);border-radius:8px;padding:8px;width:100%}
            pre{background:#110D15;border-radius:8px;padding:10px;height:280px;overflow:auto;font-size:13px;margin:0;white-space:pre-wrap}
            dl{display:grid;grid-template-columns:auto 1fr;gap:4px 14px;margin:0}dt{color:var(--muted)}
            </style></head><body>
            <header><h1>Marshintine <span>server</span></h1><span class="muted" id="sub"></span></header>
            <main>
            <section class="card"><h2>Realm</h2><dl id="info"></dl>
              <p><button onclick="cmd('save')">Save now</button><button class="ghost" onclick="cmd('time day')">Day</button><button class="ghost" onclick="cmd('time night')">Night</button>
              <button class="ghost" id="openBtn" onclick="toggleOpen()">Open to all</button><button class="ghost" onclick="if(confirm('Stop the server? The realm is saved first.'))cmd('stop')">Stop server</button></p></section>
            <section class="card"><h2>Players</h2><table><thead><tr><th>Name</th><th>Role</th><th>Position</th><th></th></tr></thead><tbody id="players"></tbody></table></section>
            <section class="card" style="grid-column:1/-1"><h2>Log</h2><pre id="log"></pre>
              <form onsubmit="event.preventDefault();cmd(document.getElementById('line').value);document.getElementById('line').value=''" style="margin-top:10px">
              <input id="line" placeholder="Command: say hello, kick name, ban name, time noon, help" autocomplete="off"></form></section>
            </main>
            <script>
            let open=false;
            function esc(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
            async function cmd(line){const r=await fetch('/api/command',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded','X-Marsh-Token':window.MT},body:'line='+encodeURIComponent(line)});refresh();return r}
            function toggleOpen(){cmd('open '+(open?'off':'on'))}
            async function refresh(){
              const s=await (await fetch('/api/status')).json();open=s.open;
              document.getElementById('sub').textContent=s.version+' · port '+s.port+' · '+(s.open?'open to everyone':'friends only');
              document.getElementById('openBtn').textContent=s.open?'Friends only':'Open to all';
              const up=s.uptime;document.getElementById('info').innerHTML=[['Name',s.realm],['Seed',s.seed],['Server profile',s.profile],['Time',s.time+' ('+s.ticks+')'],['Weather',s.weather.toLowerCase()],['Loaded chunks',s.chunks],['Uptime',Math.floor(up/3600)+'h '+Math.floor(up%3600/60)+'m'],['Last save',s.lastSave+' s ago']].map(([k,v])=>'<dt>'+esc(k)+'</dt><dd style="margin:0">'+esc(v)+'</dd>').join('');
              document.getElementById('players').innerHTML=s.players.length?s.players.map(p=>'<tr><td>'+esc(p.name)+'</td><td>'+esc(p.perm.toLowerCase())+'</td><td>'+p.x+', '+p.y+', '+p.z+'</td><td><button class="ghost" data-n="'+esc(p.name)+'" onclick="cmd(\\'kick \\'+this.dataset.n)">Kick</button><button class="ghost" data-n="'+esc(p.name)+'" onclick="if(confirm(\\'Ban \\'+this.dataset.n+\\'?\\'))cmd(\\'ban \\'+this.dataset.n)">Ban</button></td></tr>').join(''):'<tr><td colspan="4" class="muted">Nobody is here yet.</td></tr>';
              const l=await (await fetch('/api/log')).json();const pre=document.getElementById('log');const atEnd=pre.scrollTop+pre.clientHeight>=pre.scrollHeight-4;pre.textContent=l.lines.join('\\n');if(atEnd)pre.scrollTop=pre.scrollHeight;
            }
            window.MT='%TOKEN%';refresh();setInterval(refresh,2000);
            </script></body></html>
            """;
}
