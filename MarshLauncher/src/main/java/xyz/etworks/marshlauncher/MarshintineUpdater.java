package xyz.etworks.marshlauncher;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.*;

/**
 * Self-hosted updates and patches for Marshintine (Alpha v0.1.11). No store, no Anthropic or third-party service:
 * you point MarshLauncher at any web folder you control, or hand it a patch file.
 *
 * <h2>Settings: {@code launcher_config.rbis}</h2>
 * Kept in the data folder:
 * <pre>game.launcher("marshlauncher:config", { update_url: "https://example.org/marshintine/", channel: "stable",
 *     trusted_key: "&lt;base64 Ed25519 public key&gt;", auto_check: true })</pre>
 *
 * <h2>What the server holds</h2>
 * {@code <update_url>/<channel>.rbis} (written by {@code manifest}, below):
 * <pre>game.update("marshintine:stable", { version: "0.1.12", crate: "marshintine-0.1.12.rbicrate", sha256: "...",
 *     requires: "0.1.10", notes: "Water shaders and music" })</pre>
 * and the crate next to it. A relative {@code crate} is resolved against the manifest's URL.
 *
 * <h2>Patch crates</h2>
 * An ordinary {@code .rbicrate} (stored mimetype, {@code rbi-crate.json} with a SHA-256 per file) with:
 * <ul>
 *   <li>{@code files/patch.rbis}: {@code game.patch("marshintine:patch", { version: "0.1.12", requires: "0.1.10",
 *       delete: ["old/file.txt"] })}</li>
 *   <li>{@code files/game/<path>}: each file to write, relative to the game folder</li>
 *   <li>{@code signature.ed25519} (outside {@code files/}): base64 Ed25519 signature of the exact
 *       {@code rbi-crate.json} bytes, so the signature covers every file through its hash.</li>
 * </ul>
 *
 * <h2>Installing</h2>
 * The signature must verify against {@code trusted_key} (an unsigned or foreign-signed crate is refused unless the
 * player explicitly allows an unsigned local patch; hashes are always checked). Paths may not leave the game folder,
 * and player data ({@code realms/}, {@code save/}, ...) and the hand-made texture atlases are never touched. Every
 * file that will be replaced or deleted is copied to {@code backups/updates/<time>_<from>_to_<to>/} first, files are
 * written to a temporary name and moved into place, and if anything fails the backup is put back at once.
 * {@link #rollback} undoes the most recent update the same way.
 *
 * <h2>Publishing (command line)</h2>
 * <pre>java -cp marshlauncher.jar xyz.etworks.marshlauncher.MarshintineUpdater keygen KEYDIR
 * java -cp ... MarshintineUpdater pack GAMEDIR OUT.rbicrate VERSION REQUIRES KEYDIR/update_signing.key [--since DIR] [--delete a,b]
 * java -cp ... MarshintineUpdater manifest OUT.rbicrate VERSION REQUIRES "notes" &gt; stable.rbis</pre>
 */
public final class MarshintineUpdater {
    private MarshintineUpdater() {}

    public static final String CONFIG_FILE = "launcher_config.rbis";
    public static final String SIGNATURE_ENTRY = "signature.ed25519";
    /** Folders and files of the game folder an update may never write, replace or delete. */
    static final List<String> PROTECTED_PREFIXES = List.of("realms/", "save/", "saves/", "screenshots/", "profiles/", "backups/", "logs/", "options.properties", "data_moved.txt", "portable.txt");
    /** The player's hand-made texture atlases (in both places they live). */
    static final List<String> PROTECTED_FILES = List.of("terrain_atlas.png", "items_atlas.png", "gui_atlas.png", "terrain_atlas_master.png");
    /** What a pack includes from a game folder by default. */
    static final List<String> PACK_ROOTS = List.of("lib", "data", "scripts", "structures", "mods", "textures", "skins", "CHANGELOG.md", "marshintine.conf", "project.rbiproj.rbinbt", "version.txt");

    // ------------------------------------------------------------------------------------------
    // Config
    // ------------------------------------------------------------------------------------------

    public static final class Config {
        public String updateUrl = "", channel = "stable", trustedKey = "";
        public boolean autoCheck = true;

        public String toRbis() {
            return "// MarshLauncher settings (Alpha v0.1.11): where to look for updates and whose signature to trust\n"
                + "game.launcher(\"marshlauncher:config\", { update_url: \"" + clean(updateUrl) + "\", channel: \"" + clean(channel)
                + "\", trusted_key: \"" + clean(trustedKey) + "\", auto_check: " + autoCheck + " })\n";
        }

        public static Config parse(String s) {
            Config c = new Config();
            c.updateUrl = MarshintineIdentity.field(s, "update_url");
            String ch = MarshintineIdentity.field(s, "channel"); if (!ch.isBlank()) c.channel = ch;
            c.trustedKey = MarshintineIdentity.field(s, "trusted_key");
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\bauto_check:\\s*(true|false)").matcher(s);
            if (m.find()) c.autoCheck = Boolean.parseBoolean(m.group(1));
            return c;
        }

        public static Config load(Path dataRoot) {
            try { return parse(Files.readString(dataRoot.resolve(CONFIG_FILE), StandardCharsets.UTF_8)); } catch (IOException e) { return new Config(); }
        }

        public void save(Path dataRoot) throws IOException {
            Files.createDirectories(dataRoot);
            Files.writeString(dataRoot.resolve(CONFIG_FILE), toRbis(), StandardCharsets.UTF_8);
        }

        private static String clean(String s) { return s == null ? "" : s.replace("\"", "").replace("\\", "/").replace("\n", "").trim(); }
    }

    // ------------------------------------------------------------------------------------------
    // Versions
    // ------------------------------------------------------------------------------------------

    /** Compares "0.1.9" and "0.1.10" as numbers (missing parts count as 0; text after a dash is ignored). */
    public static int compareVersions(String a, String b) {
        String[] x = a.trim().split("-")[0].split("\\."), y = b.trim().split("-")[0].split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }

    private static int num(String s) { try { return Integer.parseInt(s.replaceAll("\\D", "")); } catch (NumberFormatException e) { return 0; } }

    /** The installed game version: {@code version.txt} (packaged builds) or the version in {@code build.gradle}. */
    public static String currentVersion(Path gameDir) {
        try {
            Path v = gameDir.resolve("version.txt");
            if (Files.exists(v)) return Files.readString(v, StandardCharsets.UTF_8).trim();
            Path g = gameDir.resolve("build.gradle");
            if (Files.exists(g)) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?m)^version\\s*=\\s*['\"]([^'\"]+)['\"]").matcher(Files.readString(g, StandardCharsets.UTF_8));
                if (m.find()) return m.group(1);
            }
        } catch (IOException ignored) { }
        return "0.0.0";
    }

    // ------------------------------------------------------------------------------------------
    // Server manifest
    // ------------------------------------------------------------------------------------------

    public record Release(String version, String crate, String sha256, String requires, String notes) {
        public static Release parse(String s) {
            Release r = new Release(MarshintineIdentity.field(s, "version"), MarshintineIdentity.field(s, "crate"), MarshintineIdentity.field(s, "sha256").toLowerCase(Locale.ROOT),
                    MarshintineIdentity.field(s, "requires"), MarshintineIdentity.field(s, "notes"));
            if (r.version.isBlank() || r.crate.isBlank() || !r.sha256.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("the update manifest is incomplete");
            return r;
        }

        public String toRbis(String channel) {
            return "// Marshintine update manifest (MarshLauncher v0.1.11 format)\ngame.update(\"marshintine:" + channel + "\", { version: \"" + version + "\", crate: \"" + crate
                + "\", sha256: \"" + sha256 + "\", requires: \"" + requires + "\", notes: \"" + notes.replace("\"", "'").replace("\n", " ") + "\" })\n";
        }
    }

    static HttpClient http() { return HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build(); }

    static URI base(Config c) {
        String u = c.updateUrl.trim();
        if (u.isEmpty()) throw new IllegalStateException("no update address is set");
        return checkScheme(URI.create(u.endsWith("/") ? u : u + "/"));
    }

    /** Only https://, or plain http:// to this computer (for testing a local server). */
    static URI checkScheme(URI uri) {
        String sch = String.valueOf(uri.getScheme()).toLowerCase(Locale.ROOT);
        boolean local = "localhost".equals(uri.getHost()) || "127.0.0.1".equals(uri.getHost());
        if (!sch.equals("https") && !(sch.equals("http") && local)) throw new IllegalStateException("update addresses must use https:// (http:// only for localhost)");
        return uri;
    }

    /** Asks the server for the newest release of the configured channel; null when there is nothing newer. */
    public static Release check(Config c, String installed) throws IOException, InterruptedException {
        URI m = base(c).resolve(c.channel.replaceAll("[^A-Za-z0-9_-]", "") + ".rbis");
        HttpResponse<String> r = http().send(HttpRequest.newBuilder(m).timeout(Duration.ofSeconds(20)).GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() != 200) throw new IOException("the update server answered " + r.statusCode() + " for " + m);
        Release rel = Release.parse(r.body());
        return compareVersions(rel.version, installed) > 0 ? rel : null;
    }

    /** Downloads a release's crate into {@code updates/downloads/} and checks its SHA-256. */
    public static Path download(Config c, Release rel, Path dataRoot) throws IOException, InterruptedException {
        URI u = base(c).resolve(c.channel + ".rbis").resolve(rel.crate);
        checkScheme(u);   // the crate URL obeys the same https rule
        Path dir = MarshintinePlatformPaths.updates(dataRoot).resolve("downloads");
        Files.createDirectories(dir);
        Path out = dir.resolve(Paths.get(u.getPath()).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_"));
        Path tmp = out.resolveSibling(out.getFileName() + ".part");
        HttpResponse<Path> r = http().send(HttpRequest.newBuilder(u).timeout(Duration.ofMinutes(10)).GET().build(), HttpResponse.BodyHandlers.ofFile(tmp));
        if (r.statusCode() != 200) { Files.deleteIfExists(tmp); throw new IOException("the update server answered " + r.statusCode() + " for " + u); }
        String got = MarshintineIdentity.hex(sha256(tmp));
        if (!got.equals(rel.sha256)) { Files.deleteIfExists(tmp); throw new IOException("the download does not match its SHA-256 (got " + got.substring(0, 12) + "...)"); }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING);
        return out;
    }

    static byte[] sha256(Path f) throws IOException {
        try (InputStream in = Files.newInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[1 << 16]; int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            return md.digest();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    // ------------------------------------------------------------------------------------------
    // Reading and checking a patch
    // ------------------------------------------------------------------------------------------

    public static final class Patch {
        public String version = "", requires = "";
        public final List<String> delete = new ArrayList<>();
        /** Game-relative path -> new bytes. */
        public final Map<String, byte[]> files = new LinkedHashMap<>();
        public boolean signed;
    }

    /**
     * Opens and checks a patch crate: mimetype, every SHA-256, the Ed25519 signature against {@code trustedKey}
     * (base64 X.509), and every path. With {@code allowUnsigned} a crate with no signature is accepted (hashes are still
     * checked); a signature that is present but wrong is always refused.
     */
    public static Patch read(Path crate, String trustedKey, boolean allowUnsigned) throws IOException {
        Map<String, byte[]> files = MarshintineIdentity.readCrateFiles(crate);   // mimetype + hashes
        byte[] manifest = null, sig = null;
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(crate))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                if (e.getName().equals("rbi-crate.json")) manifest = z.readAllBytes();
                else if (e.getName().equals(SIGNATURE_ENTRY)) sig = z.readAllBytes();
            }
        }
        Patch p = new Patch();
        if (sig != null) {
            if (trustedKey == null || trustedKey.isBlank()) {
                if (!allowUnsigned) throw new IOException("no trusted update key is set, so the signature can't be checked");
            } else {
                try {
                    PublicKey k = MarshintineIdentity.publicKey(MarshintineIdentity.unb64(trustedKey));
                    if (!MarshintineIdentity.verify(k, manifest, MarshintineIdentity.unb64(new String(sig, StandardCharsets.US_ASCII)))) throw new IOException("the patch signature does not match the trusted key");
                    p.signed = true;
                } catch (GeneralSecurityException | IllegalArgumentException ex) { throw new IOException("the trusted key or the signature is malformed", ex); }
            }
        } else if (!allowUnsigned) throw new IOException("the patch is not signed");
        byte[] info = files.get("files/patch.rbis");
        if (info == null) throw new IOException("not a Marshintine patch (files/patch.rbis is missing)");
        String s = new String(info, StandardCharsets.UTF_8);
        p.version = MarshintineIdentity.field(s, "version");
        p.requires = MarshintineIdentity.field(s, "requires");
        if (p.version.isBlank()) throw new IOException("the patch has no version");
        java.util.regex.Matcher dm = java.util.regex.Pattern.compile("delete:\\s*\\[([^\\]]*)]").matcher(s);
        if (dm.find()) for (String x : dm.group(1).split(",")) { x = x.trim().replace("\"", ""); if (!x.isEmpty()) p.delete.add(safePath(x)); }
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().startsWith("files/game/")) continue;
            p.files.put(safePath(e.getKey().substring("files/game/".length())), e.getValue());
        }
        return p;
    }

    /** Normalises a game-relative path and refuses anything outside the game folder or touching player data. */
    static String safePath(String raw) throws IOException {
        String s = raw.replace('\\', '/');
        if (s.isBlank() || s.startsWith("/") || s.matches("^[A-Za-z]:.*") || s.contains("\0")) throw new IOException("unsafe path in patch: " + raw);
        Path n = Paths.get(s).normalize();
        String r = n.toString().replace('\\', '/');
        if (r.equals("..") || r.startsWith("../") || r.isEmpty()) throw new IOException("unsafe path in patch: " + raw);
        String low = r.toLowerCase(Locale.ROOT);
        for (String pfx : PROTECTED_PREFIXES) if (low.equals(pfx.replaceAll("/$", "")) || low.startsWith(pfx)) throw new IOException("a patch may not touch player data: " + r);
        if (PROTECTED_FILES.contains(n.getFileName().toString().toLowerCase(Locale.ROOT))) throw new IOException("a patch may not replace the hand-made atlas " + n.getFileName());
        return r;
    }

    // ------------------------------------------------------------------------------------------
    // Install and roll back
    // ------------------------------------------------------------------------------------------

    /** Tests only: called after each file is written (lets a test make an install fail half-way). */
    public static volatile java.util.function.IntConsumer afterWrite;

    public record Result(String from, String to, int written, int deleted, Path backup) { }

    /** Installs a checked patch into {@code gameDir}, backing up first and restoring the backup if anything fails. */
    public static Result install(Patch p, Path gameDir, Path dataRoot) throws IOException {
        String from = currentVersion(gameDir);
        if (!p.requires.isBlank() && compareVersions(from, p.requires) < 0) throw new IOException("this patch needs Marshintine " + p.requires + " or newer (installed: " + from + ")");
        if (compareVersions(p.version, from) < 0) throw new IOException("this patch (" + p.version + ") is older than the installed game (" + from + "); use Roll back instead");
        if (!Files.isWritable(gameDir)) throw new IOException("the game folder is read-only (" + gameDir + "); install the new package instead");
        Map<String, byte[]> writes = new LinkedHashMap<>(p.files);
        writes.put("version.txt", (p.version + System.lineSeparator()).getBytes(StandardCharsets.UTF_8));
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path bk = MarshintinePlatformPaths.backups(dataRoot).resolve("updates").resolve(stamp + "_" + from + "_to_" + p.version);
        for (int i = 2; Files.exists(bk); i++) bk = bk.resolveSibling(stamp + "_" + from + "_to_" + p.version + "_" + i);
        Files.createDirectories(bk.resolve("files"));
        List<String> added = new ArrayList<>(), saved = new ArrayList<>();
        Set<String> touched = new LinkedHashSet<>(writes.keySet()); touched.addAll(p.delete);
        for (String rel : writes.keySet()) if (Files.exists(gameDir.resolve(rel)) && !Files.isRegularFile(gameDir.resolve(rel))) throw new IOException("the patch wants to write " + rel + " but that is a folder in the game");
        for (String rel : touched) {
            Path cur = gameDir.resolve(rel);
            if (Files.isRegularFile(cur)) {
                Path dst = bk.resolve("files").resolve(rel);
                Files.createDirectories(dst.getParent());
                Files.copy(cur, dst, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                saved.add(rel);
            } else if (writes.containsKey(rel)) added.add(rel);
        }
        writeRollbackInfo(bk, from, p.version, saved, added);
        int written = 0, deleted = 0;
        try {
            for (Map.Entry<String, byte[]> e : writes.entrySet()) { writeAtomically(gameDir.resolve(e.getKey()), e.getValue()); written++; if (afterWrite != null) afterWrite.accept(written); }
            for (String rel : p.delete) if (Files.deleteIfExists(gameDir.resolve(rel))) deleted++;
        } catch (IOException | RuntimeException ex) {
            try { restore(bk, gameDir); } catch (IOException again) { ex.addSuppressed(again); }
            throw new IOException("the update failed and was undone: " + ex.getMessage(), ex);
        }
        log(dataRoot, "installed " + p.version + " over " + from + (p.signed ? " (signed)" : " (UNSIGNED)") + ", " + written + " written, " + deleted + " deleted, backup " + bk.getFileName());
        return new Result(from, p.version, written, deleted, bk);
    }

    /** Undoes the most recent update that has not been rolled back; returns its backup folder, or null if none. */
    public static Path rollback(Path gameDir, Path dataRoot) throws IOException {
        Path dir = MarshintinePlatformPaths.backups(dataRoot).resolve("updates");
        if (!Files.isDirectory(dir)) return null;
        Path last;
        try (var s = Files.list(dir)) { last = s.filter(d -> Files.exists(d.resolve("rollback.rbis")) && !d.getFileName().toString().startsWith("rolled_back_")).max(Comparator.comparing(d -> d.getFileName().toString())).orElse(null); }
        if (last == null) return null;
        restore(last, gameDir);
        Path done = last.resolveSibling("rolled_back_" + last.getFileName());
        Files.move(last, done);
        log(dataRoot, "rolled back " + last.getFileName());
        return done;
    }

    static void restore(Path bk, Path gameDir) throws IOException {
        String info = Files.readString(bk.resolve("rollback.rbis"), StandardCharsets.UTF_8);
        IOException first = null;
        for (String rel : list(info, "saved")) {   // the old files first: they matter most
            try { writeAtomically(gameDir.resolve(safePath(rel)), Files.readAllBytes(bk.resolve("files").resolve(rel))); }
            catch (IOException e) { if (first == null) first = e; else first.addSuppressed(e); }
        }
        for (String rel : list(info, "added")) {
            try { Files.deleteIfExists(gameDir.resolve(safePath(rel))); }
            catch (IOException e) { if (first == null) first = e; else first.addSuppressed(e); }
        }
        if (first != null) throw first;
    }

    static void writeRollbackInfo(Path bk, String from, String to, List<String> saved, List<String> added) throws IOException {
        StringBuilder sb = new StringBuilder("// What MarshLauncher needs to undo this update (Alpha v0.1.11)\n");
        sb.append("game.rollback(\"marshlauncher:rollback\", { from: \"").append(from).append("\", to: \"").append(to).append("\",\n  saved: [");
        for (int i = 0; i < saved.size(); i++) sb.append(i > 0 ? ", " : "").append('"').append(saved.get(i)).append('"');
        sb.append("],\n  added: [");
        for (int i = 0; i < added.size(); i++) sb.append(i > 0 ? ", " : "").append('"').append(added.get(i)).append('"');
        sb.append("] })\n");
        Files.writeString(bk.resolve("rollback.rbis"), sb.toString(), StandardCharsets.UTF_8);
    }

    static List<String> list(String rbis, String key) {
        List<String> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b" + key + ":\\s*\\[([^\\]]*)]").matcher(rbis);
        if (m.find()) for (String x : m.group(1).split(",")) { x = x.trim().replace("\"", ""); if (!x.isEmpty()) out.add(x); }
        return out;
    }

    static void writeAtomically(Path target, byte[] data) throws IOException {
        if (target.getParent() != null) Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".mlupd");
        Files.write(tmp, data);
        try { Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException e) { Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING); }
    }

    static void log(Path dataRoot, String line) {
        try {
            Path f = MarshintinePlatformPaths.updates(dataRoot).resolve("history.log");
            Files.createDirectories(f.getParent());
            Files.writeString(f, Instant.now() + " " + line + System.lineSeparator(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) { }
    }

    /** Installed history, newest last (for the launcher's Updates tab). */
    public static List<String> history(Path dataRoot) {
        try { return Files.readAllLines(MarshintinePlatformPaths.updates(dataRoot).resolve("history.log"), StandardCharsets.UTF_8); } catch (IOException e) { return List.of(); }
    }

    // ------------------------------------------------------------------------------------------
    // Publishing
    // ------------------------------------------------------------------------------------------

    /** Writes a new Ed25519 signing key ({@code update_signing.key}, keep it secret) and its public half. */
    public static String keygen(Path dir) throws IOException, GeneralSecurityException {
        KeyPair kp = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        Files.createDirectories(dir);
        Path priv = dir.resolve("update_signing.key");
        if (Files.exists(priv)) throw new IOException(priv + " already exists; refusing to replace a signing key");
        Files.writeString(priv, MarshintineIdentity.b64(kp.getPrivate().getEncoded()) + "\n", StandardCharsets.US_ASCII);
        try { Files.setPosixFilePermissions(priv, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")); } catch (UnsupportedOperationException ignored) { }
        String pub = MarshintineIdentity.b64(kp.getPublic().getEncoded());
        Files.writeString(dir.resolve("update_signing.pub"), pub + "\n", StandardCharsets.US_ASCII);
        return pub;
    }

    /** Builds a signed patch crate from the given game-relative files. */
    public static void pack(Path out, String version, String requires, Map<String, byte[]> gameFiles, List<String> delete, PrivateKey key) throws IOException {
        StringBuilder info = new StringBuilder("// Marshintine patch (MarshLauncher v0.1.11)\ngame.patch(\"marshintine:patch\", { version: \"" + version + "\", requires: \"" + requires + "\", delete: [");
        for (int i = 0; i < delete.size(); i++) info.append(i > 0 ? ", " : "").append('"').append(safePath(delete.get(i))).append('"');
        info.append("] })\n");
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("files/patch.rbis", info.toString().getBytes(StandardCharsets.UTF_8));
        for (Map.Entry<String, byte[]> e : gameFiles.entrySet()) files.put("files/game/" + safePath(e.getKey()), e.getValue());
        Path tmp = out.resolveSibling(out.getFileName() + ".unsigned");
        MarshintineIdentity.writeCrateFiles(tmp, "Marshintine " + version + " patch", files);
        Path signedTmp = out.resolveSibling(out.getFileName() + ".tmp2");
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(tmp)); ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(signedTmp))) {
            ZipEntry e; byte[] manifest = null;
            while ((e = in.getNextEntry()) != null) {
                byte[] d = in.readAllBytes();
                ZipEntry o = new ZipEntry(e.getName());
                if (e.getName().equals("mimetype")) { o.setMethod(ZipEntry.STORED); o.setSize(d.length); CRC32 c = new CRC32(); c.update(d); o.setCrc(c.getValue()); }
                if (e.getName().equals("rbi-crate.json")) manifest = d;
                z.putNextEntry(o); z.write(d); z.closeEntry();
            }
            if (key != null) {
                z.putNextEntry(new ZipEntry(SIGNATURE_ENTRY));
                z.write((MarshintineIdentity.b64(MarshintineIdentity.sign(key, manifest)) + "\n").getBytes(StandardCharsets.US_ASCII));
                z.closeEntry();
            }
        }
        Files.delete(tmp);
        Files.move(signedTmp, out, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Game files to ship: everything under {@link #PACK_ROOTS}, or only files that differ from {@code since}. */
    public static Map<String, byte[]> collect(Path gameDir, Path since) throws IOException {
        Map<String, byte[]> out = new TreeMap<>();
        for (String r : PACK_ROOTS) {
            Path p = gameDir.resolve(r);
            if (!Files.exists(p)) continue;
            List<Path> all; try (var w = Files.walk(p)) { all = w.filter(Files::isRegularFile).toList(); }
            for (Path f : all) {
                String rel = gameDir.relativize(f).toString().replace('\\', '/');
                try { safePath(rel); } catch (IOException protectedFile) { continue; }
                byte[] d = Files.readAllBytes(f);
                if (since != null) { Path o = since.resolve(rel); if (Files.isRegularFile(o) && Arrays.equals(Files.readAllBytes(o), d)) continue; }
                out.put(rel, d);
            }
        }
        return out;
    }

    public static void main(String[] a) throws Exception {
        if (a.length >= 2 && a[0].equals("keygen")) {
            System.out.println("Public key (put it in launcher_config.rbis as trusted_key):\n" + keygen(Paths.get(a[1])));
        } else if (a.length >= 6 && a[0].equals("pack")) {
            Path since = null; List<String> del = new ArrayList<>();
            for (int i = 6; i < a.length - 1; i++) { if (a[i].equals("--since")) since = Paths.get(a[++i]); else if (a[i].equals("--delete")) del.addAll(Arrays.asList(a[++i].split(","))); }
            PrivateKey k = MarshintineIdentity.privateKey(MarshintineIdentity.unb64(Files.readString(Paths.get(a[5]), StandardCharsets.US_ASCII)));
            Map<String, byte[]> files = collect(Paths.get(a[1]), since);
            pack(Paths.get(a[2]), a[3], a[4], files, del, k);
            System.out.println("Wrote " + a[2] + " with " + files.size() + " files (signed).");
        } else if (a.length >= 4 && a[0].equals("manifest")) {
            Path c = Paths.get(a[1]);
            System.out.print(new Release(a[2], c.getFileName().toString(), MarshintineIdentity.hex(sha256(c)), a[3], a.length > 4 ? a[4] : "").toRbis(a.length > 5 ? a[5] : "stable"));
        } else {
            System.err.println("usage: keygen DIR | pack GAMEDIR OUT VERSION REQUIRES KEYFILE [--since DIR] [--delete a,b] | manifest CRATE VERSION REQUIRES [notes] [channel]");
            System.exit(2);
        }
    }
}
