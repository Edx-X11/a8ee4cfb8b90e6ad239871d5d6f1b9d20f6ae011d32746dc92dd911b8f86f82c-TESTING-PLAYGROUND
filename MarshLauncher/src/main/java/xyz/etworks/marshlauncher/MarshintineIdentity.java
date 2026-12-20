package xyz.etworks.marshlauncher;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.time.Instant;
import java.util.*;
import java.util.zip.*;

/**
 * Alpha v0.1.8 player identity, shared by the game and MarshLauncher (MarshLauncher keeps a copy of this file in its
 * own package; V018Test checks the two stay identical).
 *
 * <ul>
 *   <li>A profile is an Ed25519 key pair. Its UUID is {@code UUID.nameUUIDFromBytes(publicKey.getEncoded())} and its
 *       4-digit tag (discriminator) is {@code %04X} of {@code (uuid.getMostSignificantBits() >>> 48) & 0xFFFF}.</li>
 *   <li>The public half travels as a signed <b>profile crate</b> ({@code .rbicrate}, the same zip layout RBIScript's
 *       {@code crate} module reads: a stored mimetype, {@code rbi-crate.json} with a SHA-256 per file, and
 *       {@code files/profile.rbis} + {@code files/profile.sig}). The private key never leaves the keystore.</li>
 *   <li>When it starts the game the launcher signs a short-lived <b>session token</b>; the game checks it against the
 *       crate's key. Co-op hosts and IRC peers prove identity with an {@link Challenge} over a fresh 32-byte nonce.</li>
 * </ul>
 * Only JDK cryptography is used (Ed25519, SHA-256); no extra libraries.
 */
public final class MarshintineIdentity {
    private MarshintineIdentity() {}

    public static final String CRATE_MIME = "application/x-rbicrate";
    public static final long SESSION_SECONDS = 12 * 3600;

    // ------------------------------------------------------------------------------------------
    // Keys, UUIDs and tags
    // ------------------------------------------------------------------------------------------

    public static KeyPair newKeyPair() {
        try { return KeyPairGenerator.getInstance("Ed25519").generateKeyPair(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException("Ed25519 is not available in this Java", e); }
    }

    public static UUID uuidOf(PublicKey pk) { return UUID.nameUUIDFromBytes(pk.getEncoded()); }

    public static String discriminator(UUID u) { return String.format("%04X", (int) ((u.getMostSignificantBits() >>> 48) & 0xFFFFL)); }

    public static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
    public static byte[] unb64(String s) { return Base64.getDecoder().decode(s.trim()); }

    public static PublicKey publicKey(byte[] x509) throws GeneralSecurityException { return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(x509)); }
    public static PrivateKey privateKey(byte[] pkcs8) throws GeneralSecurityException { return KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(pkcs8)); }

    public static byte[] sign(PrivateKey k, byte[] data) {
        try { Signature s = Signature.getInstance("Ed25519"); s.initSign(k); s.update(data); return s.sign(); }
        catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    public static boolean verify(PublicKey k, byte[] data, byte[] sig) {
        try { Signature s = Signature.getInstance("Ed25519"); s.initVerify(k); s.update(data); return s.verify(sig); }
        catch (GeneralSecurityException | RuntimeException e) { return false; }
    }

    public static byte[] sha256(byte[] d) {
        try { return MessageDigest.getInstance("SHA-256").digest(d); } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static String hex(byte[] b) { StringBuilder sb = new StringBuilder(); for (byte x : b) sb.append(String.format("%02x", x)); return sb.toString(); }

    /** Usernames: 3..16 letters, digits or underscore. */
    public static boolean validName(String n) { return n != null && n.matches("[A-Za-z0-9_]{3,16}"); }

    // ------------------------------------------------------------------------------------------
    // Profiles
    // ------------------------------------------------------------------------------------------

    /** The public profile: what a crate carries and what other players see. */
    public static final class Profile {
        public String username, discordId = "", discordName = "", created;
        public PublicKey publicKey;
        public UUID uuid() { return uuidOf(publicKey); }
        public String tag() { return discriminator(uuid()); }
        public String display() { return username + "#" + tag(); }

        /** The profile as RBIScript data (the signed bytes). */
        public String toRbis() {
            return "// Marshintine profile (Alpha v0.1.8) - signed by profile.sig; do not edit\n"
                    + "game.profile(\"" + uuid() + "\", {\n"
                    + "    username: \"" + username + "\",\n"
                    + "    tag: \"" + tag() + "\",\n"
                    + "    public_key: \"" + b64(publicKey.getEncoded()) + "\",\n"
                    + "    discord_id: \"" + esc(discordId) + "\",\n"
                    + "    discord_name: \"" + esc(discordName) + "\",\n"
                    + "    created: \"" + created + "\",\n"
                    + "})\n";
        }

        public static Profile parse(String rbis) throws GeneralSecurityException {
            Profile p = new Profile();
            p.username = field(rbis, "username"); p.discordId = field(rbis, "discord_id"); p.discordName = field(rbis, "discord_name");
            p.created = field(rbis, "created");
            p.publicKey = publicKey(unb64(field(rbis, "public_key")));
            String id = rbis.replaceAll("(?s).*game\\.profile\\(\"([0-9a-f-]+)\".*", "$1");
            if (!p.uuid().toString().equals(id)) throw new GeneralSecurityException("profile uuid does not match its key");
            if (!p.tag().equals(field(rbis, "tag"))) throw new GeneralSecurityException("profile tag does not match its key");
            if (!validName(p.username)) throw new GeneralSecurityException("bad username");
            return p;
        }
    }

    static String esc(String s) { return s == null ? "" : s.replace("\\", "").replace("\"", "'"); }

    static String field(String rbis, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b" + key + ":\\s*\"([^\"]*)\"").matcher(rbis);
        return m.find() ? m.group(1) : "";
    }

    public static Profile newProfile(String username, PublicKey pk) {
        Profile p = new Profile(); p.username = username; p.publicKey = pk; p.created = Instant.now().toString(); return p;
    }

    // ------------------------------------------------------------------------------------------
    // Profile crates (.rbicrate)
    // ------------------------------------------------------------------------------------------

    /** Writes a signed profile crate. */
    public static void writeCrate(Path out, Profile p, PrivateKey key) throws IOException {
        byte[] data = p.toRbis().getBytes(StandardCharsets.UTF_8);
        byte[] sig = (b64(sign(key, data)) + "\n").getBytes(StandardCharsets.UTF_8);
        Map<String, byte[]> files = new LinkedHashMap<>();
        files.put("files/profile.rbis", data);
        files.put("files/profile.sig", sig);
        writeCrateFiles(out, "Profile " + p.display(), files);
    }

    /** A crate with the given files (paths under files/), readable by RBIScript's crate module. */
    public static void writeCrateFiles(Path out, String name, Map<String, byte[]> files) throws IOException {
        String now = Instant.now().toString().replaceAll("\\.\\d+Z$", "Z");
        StringBuilder man = new StringBuilder("{\n  \"specVersion\": \"1.0\",\n  \"kind\": \"generic\",\n  \"id\": \"" + UUID.randomUUID()
                + "\",\n  \"name\": \"" + name.replace("\"", "'") + "\",\n  \"created\": \"" + now + "\",\n  \"createdBy\": {\n    \"tool\": \"Marshintine\",\n    \"version\": \"0.1.8\"\n  },\n  \"entries\": [\n");
        int i = 0;
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            man.append("    {\n      \"path\": \"").append(e.getKey()).append("\",\n      \"size\": ").append(e.getValue().length)
               .append(",\n      \"sha256\": \"").append(hex(sha256(e.getValue()))).append("\",\n      \"mtime\": \"").append(now).append("\"\n    }")
               .append(++i < files.size() ? ",\n" : "\n");
        }
        man.append("  ]\n}\n");
        Path tmp = out.resolveSibling(out.getFileName() + ".tmp");
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(tmp))) {
            byte[] mime = CRATE_MIME.getBytes(StandardCharsets.US_ASCII);
            ZipEntry me = new ZipEntry("mimetype"); me.setMethod(ZipEntry.STORED); me.setSize(mime.length); CRC32 crc = new CRC32(); crc.update(mime); me.setCrc(crc.getValue());
            z.putNextEntry(me); z.write(mime); z.closeEntry();
            z.putNextEntry(new ZipEntry("rbi-crate.json")); z.write(man.toString().getBytes(StandardCharsets.UTF_8)); z.closeEntry();
            for (Map.Entry<String, byte[]> e : files.entrySet()) { z.putNextEntry(new ZipEntry(e.getKey())); z.write(e.getValue()); z.closeEntry(); }
        }
        Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Reads a crate's files after checking its mimetype and every SHA-256 in the manifest. */
    public static Map<String, byte[]> readCrateFiles(Path crate) throws IOException {
        Map<String, byte[]> all = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(Files.newInputStream(crate))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                if (e.getName().contains("..") || e.getName().startsWith("/")) throw new IOException("unsafe path in crate: " + e.getName());
                all.put(e.getName(), z.readAllBytes());
            }
        }
        if (!CRATE_MIME.equals(new String(all.getOrDefault("mimetype", new byte[0]), StandardCharsets.US_ASCII).trim())) throw new IOException("not an .rbicrate");
        String man = new String(all.getOrDefault("rbi-crate.json", new byte[0]), StandardCharsets.UTF_8);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"path\"\\s*:\\s*\"([^\"]+)\"[^}]*?\"sha256\"\\s*:\\s*\"([0-9a-f]{64})\"").matcher(man);
        Map<String, byte[]> files = new LinkedHashMap<>();
        while (m.find()) {
            byte[] d = all.get(m.group(1));
            if (d == null) throw new IOException("crate is missing " + m.group(1));
            if (!hex(sha256(d)).equals(m.group(2))) throw new IOException("crate file was changed: " + m.group(1));
            files.put(m.group(1), d);
        }
        for (String k : all.keySet()) if (k.startsWith("files/") && !files.containsKey(k)) throw new IOException("crate holds a file its manifest does not list: " + k);
        return files;
    }

    /** Reads and verifies a profile crate (hashes, signature, UUID and tag). */
    public static Profile readCrate(Path crate) throws IOException {
        Map<String, byte[]> f = readCrateFiles(crate);
        byte[] data = f.get("files/profile.rbis"), sig = f.get("files/profile.sig");
        if (data == null || sig == null) throw new IOException("not a profile crate");
        try {
            Profile p = Profile.parse(new String(data, StandardCharsets.UTF_8));
            if (!verify(p.publicKey, data, unb64(new String(sig, StandardCharsets.UTF_8)))) throw new IOException("profile signature does not verify");
            return p;
        } catch (GeneralSecurityException | IllegalArgumentException e) { throw new IOException("bad profile: " + e.getMessage(), e); }
    }

    // ------------------------------------------------------------------------------------------
    // Session tokens (launcher -> game)
    // ------------------------------------------------------------------------------------------

    /**
     * "uuid|username|issued|expires|nonce|sessionKey" . signature, both base64url. The session key is a fresh Ed25519
     * key the launcher hands to the game: the game signs chat and co-op messages with it, and anyone holding the
     * profile's public key can check that the profile vouched for it until the token expires. The profile's own
     * private key never reaches the game.
     */
    public static String sessionToken(Profile p, PrivateKey key, long nowSeconds, PublicKey sessionKey) {
        byte[] nonce = new byte[16]; new SecureRandom().nextBytes(nonce);
        String body = p.uuid() + "|" + p.username + "|" + nowSeconds + "|" + (nowSeconds + SESSION_SECONDS) + "|" + b64(nonce) + "|" + b64(sessionKey.getEncoded());
        Base64.Encoder u = Base64.getUrlEncoder().withoutPadding();
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        return u.encodeToString(b) + "." + u.encodeToString(sign(key, b));
    }

    /** Checks a session token against a profile; returns null when valid, else the reason. */
    public static String checkSession(String token, Profile p, long nowSeconds) {
        try { sessionKeyOf(token, p, nowSeconds); return null; } catch (GeneralSecurityException e) { return e.getMessage(); }
    }

    /** The session key a valid token vouches for (throws with the reason otherwise). */
    public static PublicKey sessionKeyOf(String token, Profile p, long nowSeconds) throws GeneralSecurityException {
        String why = checkSessionBody(token, p, nowSeconds);
        if (why != null) throw new GeneralSecurityException(why);
        String[] f = new String(Base64.getUrlDecoder().decode(token.split("\\.", 2)[0]), StandardCharsets.UTF_8).split("\\|");
        return publicKey(unb64(f[5]));
    }

    static String checkSessionBody(String token, Profile p, long nowSeconds) {
        if (token == null || !token.contains(".")) return "no session token";
        try {
            Base64.Decoder u = Base64.getUrlDecoder();
            String[] parts = token.split("\\.", 2);
            byte[] body = u.decode(parts[0]), sig = u.decode(parts[1]);
            if (!verify(p.publicKey, body, sig)) return "session signature does not verify";
            String[] f = new String(body, StandardCharsets.UTF_8).split("\\|");
            if (f.length != 6) return "malformed session";
            if (!f[0].equals(p.uuid().toString()) || !f[1].equals(p.username)) return "session is for another profile";
            long issued = Long.parseLong(f[2]), expires = Long.parseLong(f[3]);
            if (nowSeconds < issued - 300) return "session is from the future";
            if (nowSeconds > expires) return "session expired";
            return null;
        } catch (RuntimeException e) { return "malformed session"; }
    }

    // ------------------------------------------------------------------------------------------
    // Challenge-response (co-op joins and IRC peers)
    // ------------------------------------------------------------------------------------------

    /** The verifier side: issue a fresh 32-byte nonce, then check the signed answer. */
    public static final class Challenge {
        public final byte[] nonce = new byte[32];
        public final long issuedMs;
        public final String context;
        public Challenge(String context) { new SecureRandom().nextBytes(nonce); this.context = context; this.issuedMs = System.currentTimeMillis(); }

        /** What the prover signs: context, nonce and its own UUID (so an answer can't be replayed elsewhere). */
        public static byte[] payload(String context, byte[] nonce, UUID who) {
            byte[] c = context.getBytes(StandardCharsets.UTF_8), u = who.toString().getBytes(StandardCharsets.UTF_8);
            byte[] out = new byte[c.length + 1 + nonce.length + 1 + u.length];
            System.arraycopy(c, 0, out, 0, c.length); out[c.length] = '|';
            System.arraycopy(nonce, 0, out, c.length + 1, nonce.length); out[c.length + 1 + nonce.length] = '|';
            System.arraycopy(u, 0, out, c.length + 2 + nonce.length, u.length);
            return out;
        }

        public static byte[] answer(String context, byte[] nonce, Profile p, PrivateKey key) { return sign(key, payload(context, nonce, p.uuid())); }

        /** True when the answer is a fresh (within 30 s) signature by the claimed key, and the key matches the UUID. */
        public boolean check(UUID claimed, PublicKey pk, byte[] sig) {
            if (System.currentTimeMillis() - issuedMs > 30_000) return false;
            if (!uuidOf(pk).equals(claimed)) return false;
            return verify(pk, payload(context, nonce, claimed), sig);
        }
    }
}
