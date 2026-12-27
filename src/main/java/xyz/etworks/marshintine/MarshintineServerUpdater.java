package xyz.etworks.marshintine;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Alpha v0.1.167: keeps a dedicated server up to date with the game. At start and once a day it asks GitHub for the
 * newest release; when there is a newer one it tells the console and operators, and with {@code auto_update:
 * "download"} fetches it straight away. {@code update} in the console fetches it by hand.
 *
 * <p>A download is unpacked into {@code updates/next/} (lib, data, scripts, structures and version.txt only: never
 * settings, realms, plugins or bans). The start scripts move it into place the next time the server starts, keeping
 * the old files in {@code updates/previous/}, so {@code restart} finishes the update. Plugins made for older games
 * ({@code game_max}) are then switched off by the plugin loader with the reason in {@code plugins/disabled.txt}.
 */
public final class MarshintineServerUpdater {
    public static final String REPO = "Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND";
    public static final String API = "https://api.github.com/repos/" + REPO + "/releases?per_page=15";
    public static final String PAGE = "https://github.com/" + REPO + "/releases";
    static final List<String> PARTS = List.of("lib/", "data/", "scripts/", "structures/", "version.txt");

    /** A release with a server zip. */
    public record Release(String version, String tag, boolean prerelease, String zipUrl, String page) { }

    /** The newest release with a server zip in a GitHub releases list (JSON), or null. Nightlies only when asked. */
    public static Release newest(String json, boolean nightlies) {
        if (json == null) return null;
        Release best = null;
        for (String obj : releaseObjects(json)) {
            String tag = field(obj, "tag_name");
            if (tag == null) continue;
            boolean pre = obj.matches("(?s).*\"prerelease\"\\s*:\\s*true.*") || tag.toLowerCase(java.util.Locale.ROOT).contains("nightly");
            if (pre && !nightlies) continue;
            if (obj.matches("(?s).*\"draft\"\\s*:\\s*true.*")) continue;
            String zip = null;
            Matcher m = Pattern.compile("\"browser_download_url\"\\s*:\\s*\"([^\"]*marshintine-server-[^\"]*\\.zip)\"").matcher(obj);
            if (m.find()) zip = m.group(1);
            if (zip == null) continue;
            String v = versionOf(tag);
            if (v == null) continue;
            if (best == null || MarshintinePluginManager.compareVersions(v, best.version) > 0) best = new Release(v, tag, pre, zip, field(obj, "html_url"));
        }
        return best;
    }

    /** "v0.1.167", "v0.1.168_Nightly", "Alpha v0.1.167" -> "0.1.167"; null if no version. */
    static String versionOf(String tag) {
        Matcher m = Pattern.compile("(\\d+\\.\\d+\\.\\d+)").matcher(tag);
        return m.find() ? m.group(1) : null;
    }

    /** True when {@code r} is newer than the running server. */
    public static boolean isNewer(Release r, String current) { return r != null && MarshintinePluginManager.compareVersions(r.version, current) > 0; }

    static String field(String obj, String name) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(name) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(obj);
        return m.find() ? m.group(1).replace("\\/", "/") : null;
    }

    /** Splits a JSON array of objects at its top level (strings are respected). */
    static List<String> releaseObjects(String json) {
        List<String> out = new ArrayList<>();
        int depth = 0, start = -1; boolean str = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (str) { if (c == '\\') i++; else if (c == '"') str = false; continue; }
            if (c == '"') str = true;
            else if (c == '{') { if (depth++ == 0) start = i; }
            else if (c == '}') { if (--depth == 0 && start >= 0) { out.add(json.substring(start, i + 1)); start = -1; } }
        }
        return out;
    }

    static HttpClient client() { return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build(); }

    /** Asks GitHub; null when it can't be reached. */
    public static Release check(boolean nightlies) {
        try {
            HttpRequest rq = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(15)).header("Accept", "application/vnd.github+json").header("User-Agent", "Marshintine-Server/" + MarshintineVersion.NAME).GET().build();
            HttpResponse<String> rs = client().send(rq, HttpResponse.BodyHandlers.ofString());
            return rs.statusCode() == 200 ? newest(rs.body(), nightlies) : null;
        } catch (IOException e) { return null; }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return null; }
    }

    /** Downloads a release and unpacks it into {@code updates/next/}. Returns a line for the console. */
    public static String download(Release r, Path serverRoot) {
        if (r == null || r.zipUrl == null || !r.zipUrl.startsWith("https://github.com/") && !r.zipUrl.startsWith("https://objects.githubusercontent.com/")) return "No server download found for that release";
        Path updates = serverRoot.resolve("updates"), zip = updates.resolve("marshintine-server-" + r.version + ".zip");
        try {
            Files.createDirectories(updates);
            Path part = updates.resolve(zip.getFileName() + ".part");
            HttpRequest rq = HttpRequest.newBuilder(URI.create(r.zipUrl)).timeout(Duration.ofMinutes(10)).header("User-Agent", "Marshintine-Server/" + MarshintineVersion.NAME).GET().build();
            HttpResponse<Path> rs = client().send(rq, HttpResponse.BodyHandlers.ofFile(part));
            if (rs.statusCode() != 200) { Files.deleteIfExists(part); return "Download failed (HTTP " + rs.statusCode() + ")"; }
            Files.move(part, zip, StandardCopyOption.REPLACE_EXISTING);
            int n = unpack(zip, updates.resolve("next"));
            if (n == 0) return "The download held no server files; nothing to apply";
            return "Downloaded Marshintine " + r.version + " (" + n + " files). Type 'restart' to finish the update";
        } catch (IOException e) { return "Download failed: " + e.getMessage(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return "Download interrupted"; }
    }

    /**
     * Unpacks the server parts of a release zip ({@code headlessmarshintine/lib/...} etc.) into {@code dest}, which is
     * emptied first. Entries outside the parts, or that would land outside {@code dest}, are skipped.
     */
    public static int unpack(Path zip, Path dest) throws IOException {
        if (Files.isDirectory(dest)) MarshintineModCrates.deleteTree(dest);
        Files.createDirectories(dest);
        Path root = dest.toAbsolutePath().normalize();
        int n = 0;
        try (InputStream raw = Files.newInputStream(zip); ZipInputStream in = new ZipInputStream(raw)) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                String name = e.getName().replace('\\', '/');
                int slash = name.indexOf('/');
                String rel = name.startsWith("headlessmarshintine/") ? name.substring(slash + 1) : name;
                if (rel.isEmpty() || PARTS.stream().noneMatch(rel::startsWith)) continue;
                Path out = root.resolve(rel).normalize();
                if (!out.startsWith(root)) continue;
                if (e.isDirectory()) { Files.createDirectories(out); continue; }
                Files.createDirectories(out.getParent());
                Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                n++;
            }
        }
        return n;
    }
}
