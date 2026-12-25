package xyz.etworks.marshlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * What the launcher reads from the game folder (MarshLauncher overhaul): patch notes and the devlog, mods and their
 * signatures, world presets, and the arguments for a server.
 */
public final class LauncherContent {
    private LauncherContent() {}

    // ------------------------------------------------------------------------------------------
    // Patch notes and devlog
    // ------------------------------------------------------------------------------------------

    // ---- GitHub releases (automated builds) ------------------------------------------------------------

    /** Where the automated builds are published: every tag builds installers for each OS and lists them here. */
    public static final String REPO = "Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND";
    /** v0.1.130: Marshintine: Volume Alpha, every piece of the soundtrack so far, on YouTube. */
    public static final String SOUNDTRACK_URL = "https://youtu.be/e94DgVthQuQ";
    public static final String RELEASES_URL = "https://github.com/" + REPO + "/releases", RELEASES_API = "https://api.github.com/repos/" + REPO + "/releases?per_page=15";

    /** One published release: tag, title, web page, date (yyyy-mm-dd) and whether it is a pre-release. */
    public record Release(String tag, String name, String url, String date, boolean prerelease) {}

    /**
     * The newest full (not pre-release) release whose tag is a version newer than {@code installed}, or null.
     * Tags look like "v0.1.64"; the nightly pre-release and tags that are not versions are ignored.
     */
    public static Release newerRelease(List<Release> releases, String installed) {
        Release best = null;
        for (Release r : releases) {
            if (r.prerelease() || !r.tag().matches("v?\\d+(\\.\\d+)*")) continue;
            if (MarshintineUpdater.compareVersions(r.tag().replaceFirst("^v", ""), installed) <= 0) continue;
            if (best == null || MarshintineUpdater.compareVersions(r.tag().replaceFirst("^v", ""), best.tag().replaceFirst("^v", "")) > 0) best = r;
        }
        return best;
    }

    /** Reads the GitHub releases JSON (a list, newest first) without a JSON library; malformed entries are skipped. */
    public static List<Release> parseReleases(String json) {
        List<Release> out = new ArrayList<>();
        if (json == null) return out;
        for (String o : topLevelObjects(json)) {   // each release with its nested author and assets stripped out
            String tag = field(o, "tag_name"), name = field(o, "name"), date = field(o, "published_at"), url = field(o, "html_url");
            if (tag == null || url == null || !url.startsWith("https://github.com/")) continue;
            out.add(new Release(tag, name == null || name.isBlank() ? tag : name, url, date == null ? "" : date.substring(0, Math.min(10, date.length())),
                    o.matches("(?s).*\"prerelease\"\\s*:\\s*true.*")));
        }
        return out;
    }

    /** The objects of a top-level JSON array, each reduced to its own top-level fields (nested objects and arrays dropped). */
    static List<String> topLevelObjects(String json) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = null; int depth = 0; boolean str = false, esc = false;
        for (int k = 0; k < json.length(); k++) {
            char ch = json.charAt(k);
            if (str) { if (depth == 2 && cur != null) cur.append(ch); if (esc) esc = false; else if (ch == '\\') esc = true; else if (ch == '"') str = false; continue; }
            if (ch == '"') { str = true; if (depth == 2 && cur != null) cur.append(ch); continue; }
            if (ch == '{' || ch == '[') { depth++; if (depth == 2 && ch == '{') cur = new StringBuilder("{"); continue; }
            if (ch == '}' || ch == ']') { if (depth == 2 && ch == '}' && cur != null) { out.add(cur.append('}').toString()); cur = null; } depth--; continue; }
            if (depth == 2 && cur != null) cur.append(ch);
        }
        return out;
    }

    static String field(String o, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"" + key + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(o);
        return m.find() ? m.group(1).replace("\\\"", "\"").replace("\\n", " ") : null;
    }

    /** Fetches the release list (blocking; call off the UI thread). Empty on any network problem. */
    public static List<Release> fetchReleases() {
        try {
            java.net.http.HttpClient c = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(8)).build();
            java.net.http.HttpResponse<String> r = c.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(RELEASES_API))
                    .header("Accept", "application/vnd.github+json").header("User-Agent", "MarshLauncher").timeout(java.time.Duration.ofSeconds(12)).GET().build(),
                    java.net.http.HttpResponse.BodyHandlers.ofString());
            return r.statusCode() == 200 ? parseReleases(r.body()) : List.of();
        } catch (Exception e) { return List.of(); }
    }

    /** One release's notes from CHANGELOG.md: its heading ("Alpha v0.1.16 ...") and its text. */
    public record Notes(String title, String body) { }

    /** Every "## Alpha ..." section of CHANGELOG.md, newest first (as written). */
    public static List<Notes> patchNotes(Path gameDir) {
        List<Notes> out = new ArrayList<>();
        String s;
        try { s = Files.readString(gameDir.resolve("CHANGELOG.md"), StandardCharsets.UTF_8); } catch (IOException e) { return out; }
        String[] lines = s.split("\r?\n", -1);
        String title = null; StringBuilder body = new StringBuilder();
        for (String l : lines) {
            if (l.startsWith("## ")) {
                if (title != null) out.add(new Notes(title, body.toString().strip()));
                title = l.substring(3).strip(); body.setLength(0);
            } else if (title != null) body.append(l).append('\n');
        }
        if (title != null) out.add(new Notes(title, body.toString().strip()));
        // summaries of old versions go after the releases, so the list opens on the newest version
        List<Notes> sorted = new ArrayList<>();
        for (Notes n : out) if (!n.title().startsWith("Summary")) sorted.add(n);
        for (Notes n : out) if (n.title().startsWith("Summary")) sorted.add(n);
        return sorted;
    }

    /** The newest DEVLOG_v*.md in the game folder (for example DEVLOG_v0_1_20.md), or null. */
    public static Path devlog(Path gameDir) {
        try (Stream<Path> s = Files.list(gameDir)) {
            return s.filter(p -> p.getFileName().toString().matches("DEVLOG_v[0-9_]+\\.md"))
                    .max(Comparator.comparing(p -> versionKey(p.getFileName().toString()))).orElse(null);
        } catch (IOException e) { return null; }
    }

    static String versionKey(String name) {
        StringBuilder k = new StringBuilder();
        for (String part : name.replaceAll("[^0-9_]", "").split("_")) if (!part.isEmpty()) k.append(String.format("%06d", Integer.parseInt(part)));
        return k.toString();
    }

    /** Light Markdown to HTML for the notes view (headings, bullets, bold, code). */
    public static String markdownToHtml(String md) {
        StringBuilder h = new StringBuilder();
        boolean list = false;
        for (String raw : joinWrapped(md)) {
            String l = esc(raw);
            l = l.replaceAll("\\*\\*([^*]+)\\*\\*", "<b>$1</b>").replaceAll("`([^`]+)`", "<code>$1</code>");
            boolean bullet = raw.matches("\\s*[-*] .*");
            if (bullet && !list) { h.append("<ul>"); list = true; }
            if (!bullet && list) { h.append("</ul>"); list = false; }
            if (raw.startsWith("### ")) h.append("<h3>").append(l.substring(4)).append("</h3>");
            else if (raw.startsWith("## ")) h.append("<h2>").append(l.substring(3)).append("</h2>");
            else if (raw.startsWith("# ")) h.append("<h1>").append(l.substring(2)).append("</h1>");
            else if (bullet) h.append("<li>").append(l.replaceFirst("^\\s*[-*] ", "")).append("</li>");
            else if (raw.isBlank()) h.append("<br>");
            else h.append("<p>").append(l).append("</p>");
        }
        if (list) h.append("</ul>");
        return h.toString();
    }

    /** Joins hard-wrapped lines back into their bullet or paragraph. */
    static List<String> joinWrapped(String md) {
        List<String> out = new ArrayList<>();
        for (String raw : md.split("\r?\n")) {
            boolean starts = raw.isBlank() || raw.startsWith("#") || raw.matches("\\s*[-*] .*") || raw.matches("\\s*\\d+\\. .*") || raw.startsWith("|") || raw.startsWith("```");
            if (!starts && !out.isEmpty() && !out.get(out.size() - 1).isBlank() && !out.get(out.size() - 1).startsWith("#")) out.set(out.size() - 1, out.get(out.size() - 1) + " " + raw.strip());
            else out.add(raw);
        }
        return out;
    }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ------------------------------------------------------------------------------------------
    // Mods
    // ------------------------------------------------------------------------------------------

    public static final String DISABLED_SUFFIX = ".disabled", SIGNER_ENTRY = "signer.ed25519", TRUSTED_FILE = "trusted_keys.txt";

    public enum Trust { UNSIGNED, TRUSTED, SIGNED_UNKNOWN, BAD }

    /** One mod in mods/: file, whether it loads, and what its signature says. */
    public record Mod(Path file, String name, boolean enabled, Trust trust, String signer, String detail) {
        public String status() {
            return switch (trust) {
                case TRUSTED -> "Signed by a trusted key";
                case SIGNED_UNKNOWN -> "Signed (key " + signer + " not trusted yet)";
                case UNSIGNED -> "Unsigned";
                case BAD -> "Broken: " + detail;
            };
        }
    }

    /** Every {@code .rbicrate} in mods/ (enabled) and every {@code .rbicrate.disabled} (switched off), sorted. */
    public static List<Mod> mods(Path gameDir) {
        Path dir = gameDir.resolve("mods");
        List<Mod> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) return out;
        Set<String> trusted = trustedKeys(gameDir);
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) { files = s.filter(Files::isRegularFile).sorted().toList(); } catch (IOException e) { return out; }
        for (Path f : files) {
            String n = f.getFileName().toString(), low = n.toLowerCase(Locale.ROOT);
            boolean on = low.endsWith(".rbicrate"), off = low.endsWith(".rbicrate" + DISABLED_SUFFIX);
            if (!on && !off) continue;
            String name = n.substring(0, n.toLowerCase(Locale.ROOT).indexOf(".rbicrate"));
            out.add(check(f, name, on, trusted));
        }
        return out;
    }

    /**
     * Checks a mod crate: every file's SHA-256 against rbi-crate.json, then the optional Ed25519 signature
     * ({@code signature.ed25519} over the exact rbi-crate.json bytes, by the key in {@code signer.ed25519}).
     */
    static Mod check(Path f, String name, boolean enabled, Set<String> trusted) {
        try {
            MarshintineIdentity.readCrateFiles(f);   // mimetype and hashes
            byte[] manifest = null, sig = null, signer = null;
            try (ZipInputStream z = new ZipInputStream(Files.newInputStream(f))) {
                for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                    switch (e.getName()) {
                        case "rbi-crate.json" -> manifest = z.readAllBytes();
                        case MarshintineUpdater.SIGNATURE_ENTRY -> sig = z.readAllBytes();
                        case SIGNER_ENTRY -> signer = z.readAllBytes();
                        default -> { }
                    }
                }
            }
            if (sig == null) return new Mod(f, name, enabled, Trust.UNSIGNED, "", "");
            if (signer == null || manifest == null) return new Mod(f, name, enabled, Trust.BAD, "", "signed, but the signer's key is missing");
            String keyB64 = new String(signer, StandardCharsets.US_ASCII).trim();
            PublicKey k = MarshintineIdentity.publicKey(MarshintineIdentity.unb64(keyB64));
            if (!MarshintineIdentity.verify(k, manifest, MarshintineIdentity.unb64(new String(sig, StandardCharsets.US_ASCII)))) return new Mod(f, name, enabled, Trust.BAD, fingerprint(keyB64), "the signature does not match");
            String fp = fingerprint(keyB64);
            return new Mod(f, name, enabled, trusted.contains(keyB64) || trusted.contains(fp) ? Trust.TRUSTED : Trust.SIGNED_UNKNOWN, fp, "");
        } catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            return new Mod(f, name, enabled, Trust.BAD, "", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /** A short, readable fingerprint of a signing key (first 16 hex digits of its SHA-256). */
    public static String fingerprint(String keyB64) {
        return MarshintineIdentity.hex(MarshintineIdentity.sha256(MarshintineIdentity.unb64(keyB64))).substring(0, 16).toUpperCase(Locale.ROOT);
    }

    /** Keys (base64 or fingerprint, one per line) in mods/trusted_keys.txt. */
    public static Set<String> trustedKeys(Path gameDir) {
        Set<String> s = new HashSet<>();
        try {
            for (String l : Files.readAllLines(gameDir.resolve("mods").resolve(TRUSTED_FILE), StandardCharsets.UTF_8)) {
                String t = l.trim(); if (t.isEmpty() || t.startsWith("#")) continue;
                String k = t.split("\\s+")[0]; s.add(k); s.add(k.toUpperCase(Locale.ROOT));
            }
        } catch (IOException ignored) { }
        return s;
    }

    /** Adds a signer's fingerprint to mods/trusted_keys.txt. */
    public static void trust(Path gameDir, String fingerprint, String note) throws IOException {
        Path f = gameDir.resolve("mods").resolve(TRUSTED_FILE);
        Files.createDirectories(f.getParent());
        String head = Files.exists(f) ? "" : "# Mod signing keys you trust (fingerprint or base64 key, one per line)\n";
        Files.writeString(f, head + fingerprint.toUpperCase(Locale.ROOT) + "  " + note.replaceAll("[\r\n]", " ") + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /**
     * Signs a mod crate in place: adds {@code signature.ed25519} (over the exact rbi-crate.json bytes) and
     * {@code signer.ed25519} (the public key), replacing any old signature. Every other entry is copied unchanged.
     */
    public static void signMod(Path crate, java.security.PrivateKey key, PublicKey pub) throws IOException {
        Path tmp = crate.resolveSibling(crate.getFileName() + ".signing");
        byte[] manifest = null;
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(crate)); java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(Files.newOutputStream(tmp))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (e.getName().equals(MarshintineUpdater.SIGNATURE_ENTRY) || e.getName().equals(SIGNER_ENTRY)) continue;
                byte[] d = in.readAllBytes();
                ZipEntry o = new ZipEntry(e.getName());
                if (e.getName().equals("mimetype")) { o.setMethod(ZipEntry.STORED); o.setSize(d.length); java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(d); o.setCrc(c.getValue()); }
                z.putNextEntry(o); z.write(d); z.closeEntry();
                if (e.getName().equals("rbi-crate.json")) manifest = d;
            }
            if (manifest == null) throw new IOException("not an .rbicrate (no rbi-crate.json)");
            z.putNextEntry(new ZipEntry(MarshintineUpdater.SIGNATURE_ENTRY)); z.write((MarshintineIdentity.b64(MarshintineIdentity.sign(key, manifest)) + "\n").getBytes(StandardCharsets.US_ASCII)); z.closeEntry();
            z.putNextEntry(new ZipEntry(SIGNER_ENTRY)); z.write((MarshintineIdentity.b64(pub.getEncoded()) + "\n").getBytes(StandardCharsets.US_ASCII)); z.closeEntry();
        } catch (IOException e) { Files.deleteIfExists(tmp); throw e; }
        Files.move(tmp, crate, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Mod authors: {@code java -cp marshlauncher.jar xyz.etworks.marshlauncher.LauncherContent sign-mod MOD.rbicrate KEYDIR}
     * signs with KEYDIR/update_signing.key (make one with {@code MarshintineUpdater keygen KEYDIR}) and prints the
     * fingerprint players can trust.
     */
    public static void main(String[] a) throws Exception {
        if (a.length == 3 && a[0].equals("sign-mod")) {
            Path dir = Paths.get(a[2]);
            java.security.PrivateKey k = MarshintineIdentity.privateKey(MarshintineIdentity.unb64(Files.readString(dir.resolve("update_signing.key"), StandardCharsets.US_ASCII)));
            String pubB64 = Files.readString(dir.resolve("update_signing.pub"), StandardCharsets.US_ASCII).trim();
            signMod(Paths.get(a[1]), k, MarshintineIdentity.publicKey(MarshintineIdentity.unb64(pubB64)));
            System.out.println("Signed " + a[1] + " with key " + fingerprint(pubB64));
        } else System.out.println("usage: LauncherContent sign-mod MOD.rbicrate KEYDIR");
    }

    /** Switches a mod on or off by renaming it ({@code x.rbicrate} &lt;-&gt; {@code x.rbicrate.disabled}); the game only loads the former. */
    public static Path setEnabled(Mod m, boolean on) throws IOException {
        if (m.enabled() == on) return m.file();
        String n = m.file().getFileName().toString();
        String to = on ? n.substring(0, n.length() - DISABLED_SUFFIX.length()) : n + DISABLED_SUFFIX;
        return Files.move(m.file(), m.file().resolveSibling(to));
    }

    // ------------------------------------------------------------------------------------------
    // World presets and server
    // ------------------------------------------------------------------------------------------

    /** A world preset: id passed to the game with --preset, and whether this game version has it. */
    public record Preset(String id, String name, String about, boolean available) {
        @Override public String toString() { return available ? name : name + " (needs a newer game)"; }
    }

    /** The presets; only "default" exists before v0.1.20, the rest are shown but can't be picked yet. */
    public static List<Preset> presets(String gameVersion) {
        boolean v120 = MarshintineUpdater.compareVersions(gameVersion, "0.1.20") >= 0;
        return List.of(
                new Preset("default", "Highlands (default)", "The full Old Valley: lochs, glens, peaks and everything under them.", true),
                new Preset("superflat", "Superflat", "Flat layers to build on.", v120),
                new Preset("skyblock", "Skyblock", "One small island in the sky.", v120),
                new Preset("deep_cavern", "Deep Cavern", "Start deep underground.", v120),
                new Preset("amplified_crags", "Amplified Crags", "Mountains turned up.", v120),
                new Preset("biospheres", "Biospheres", "Glass domes of Highland land over a sea, joined by bridges.", MarshintineUpdater.compareVersions(gameVersion, "0.1.45") >= 0));
    }

    /** Arguments for a game launch: the profile's session, then seed and preset. */
    public static List<String> playArgs(List<String> session, String seed, Preset preset) {
        List<String> a = new ArrayList<>(session);
        if (preset != null && preset.available() && !"default".equals(preset.id())) { a.add("--preset"); a.add(preset.id()); }
        return a;
    }

    /** Arguments for {@code --server}: the profile's session (the server's identity), realm, seed, ports, who may join. */
    public static List<String> serverArgs(List<String> session, String realm, String seed, int port, int panelPort, boolean open, boolean panelPublic) {
        List<String> a = new ArrayList<>();
        a.add("--server");
        for (int i = 0; i < session.size(); i++) {
            String s = session.get(i);
            if ("--seed".equals(s)) { i++; continue; }   // the server's own --seed wins
            a.add(s);
        }
        a.add("--realm"); a.add(realm == null || realm.isBlank() ? "Server Realm" : realm.trim());
        if (seed != null && !seed.isBlank()) { a.add("--seed"); a.add(seed.trim()); }
        a.add("--port"); a.add(Integer.toString(port));
        a.add("--panel"); a.add(Integer.toString(panelPort));
        if (open) a.add("--open");
        if (panelPublic) a.add("--panel-public");
        return a;
    }

    /** Finds the panel address in a server log line ("[SERVER] Web panel: https://localhost:25580/?token=..."), or null. */
    public static String panelUrl(String line) {
        int i = line.indexOf("Web panel: ");
        if (i < 0) return null;
        String u = line.substring(i + "Web panel: ".length()).trim();
        return u.startsWith("https://") || u.startsWith("http://") ? u : null;
    }
}
