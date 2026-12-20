package xyz.etworks.marshlauncher;

import com.sun.net.httpserver.HttpServer;

import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

/**
 * Links a Discord account to a profile with OAuth2 Authorization Code + PKCE (RFC 7636), as a public client: no
 * client secret is stored or sent. Scope {@code identify} only (Discord id and username, nothing else).
 *
 * <p>The browser is sent to Discord; Discord redirects back to a one-shot listener on
 * {@code http://localhost:48291/callback} (48292 or 48293 if the port is busy; all three must be registered as
 * redirect URIs in the Discord application). The code is exchanged with the PKCE verifier, then the token is used once
 * to read {@code /users/@me} and thrown away.
 */
public final class DiscordOAuth {
    public static final String CLIENT_ID = "1583461947293048834";
    public static final int[] PORTS = {48291, 48292, 48293};
    static final String AUTHORIZE = "https://discord.com/oauth2/authorize", TOKEN = "https://discord.com/api/oauth2/token", ME = "https://discord.com/api/users/@me";

    public record Account(String id, String username) { }

    /** A PKCE verifier (43..128 chars of the unreserved set) and its S256 challenge. */
    public static String[] pkce() {
        byte[] b = new byte[48]; new SecureRandom().nextBytes(b);
        String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            return new String[]{verifier, Base64.getUrlEncoder().withoutPadding().encodeToString(h)};
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    public static String authorizeUrl(String challenge, String state, int port) {
        return AUTHORIZE + "?response_type=code&client_id=" + CLIENT_ID + "&scope=identify&prompt=consent"
                + "&redirect_uri=" + enc("http://localhost:" + port + "/callback")
                + "&code_challenge=" + challenge + "&code_challenge_method=S256&state=" + enc(state);
    }

    static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    /** Runs the whole flow (opens the browser, waits up to 3 minutes). */
    public static Account link() throws IOException, InterruptedException {
        String[] p = pkce();
        byte[] sb = new byte[16]; new SecureRandom().nextBytes(sb);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(sb);
        HttpServer server = null; int port = 0;
        for (int candidate : PORTS) {
            try { server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), candidate), 0); port = candidate; break; }
            catch (IOException busy) { /* try the next port */ }
        }
        if (server == null) throw new IOException("ports 48291-48293 are all in use");
        CompletableFuture<String> code = new CompletableFuture<>();
        server.createContext("/callback", ex -> {
            Map<String, String> q = query(ex.getRequestURI().getRawQuery());
            boolean ok = state.equals(q.get("state")) && q.containsKey("code");
            byte[] page = ("<html><body style='font-family:sans-serif;background:#18131D;color:#FDF7FA'><h2>"
                    + (ok ? "Discord linked - you can close this tab and go back to MarshLauncher." : "Linking failed (" + q.getOrDefault("error", "state mismatch") + ").")
                    + "</h2></body></html>").getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(200, page.length);
            try (OutputStream o = ex.getResponseBody()) { o.write(page); }
            if (ok) code.complete(q.get("code")); else code.completeExceptionally(new IOException(q.getOrDefault("error", "state mismatch")));
        });
        server.start();
        try {
            String url = authorizeUrl(p[1], state, port);
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) Desktop.getDesktop().browse(URI.create(url));
            else throw new IOException("open this address in a browser: " + url);
            String c;
            try { c = code.get(3, TimeUnit.MINUTES); } catch (ExecutionException e) { throw new IOException("Discord said: " + e.getCause().getMessage()); } catch (TimeoutException e) { throw new IOException("timed out waiting for Discord"); }
            return exchange(c, p[0], port);
        } finally { server.stop(0); }
    }

    static Account exchange(String code, String verifier, int port) throws IOException, InterruptedException {
        HttpClient http = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(15)).build();
        String form = "client_id=" + CLIENT_ID + "&grant_type=authorization_code&code=" + enc(code)
                + "&redirect_uri=" + enc("http://localhost:" + port + "/callback") + "&code_verifier=" + enc(verifier);
        HttpResponse<String> t = http.send(HttpRequest.newBuilder(URI.create(TOKEN)).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
        if (t.statusCode() != 200) throw new IOException("token exchange failed (" + t.statusCode() + ")");
        String token = json(t.body(), "access_token");
        HttpResponse<String> me = http.send(HttpRequest.newBuilder(URI.create(ME)).header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (me.statusCode() != 200) throw new IOException("could not read the Discord account (" + me.statusCode() + ")");
        return new Account(json(me.body(), "id"), json(me.body(), "username"));
    }

    static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String kv : raw.split("&")) { int i = kv.indexOf('='); if (i > 0) m.put(URLDecoder.decode(kv.substring(0, i), StandardCharsets.UTF_8), URLDecoder.decode(kv.substring(i + 1), StandardCharsets.UTF_8)); }
        return m;
    }

    /** A string field of a flat JSON object (enough for these two small answers). */
    static String json(String body, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(body);
        return m.find() ? m.group(1) : "";
    }
}
