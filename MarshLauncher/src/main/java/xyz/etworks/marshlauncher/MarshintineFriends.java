package xyz.etworks.marshlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.time.Instant;
import java.util.*;
import java.util.regex.*;

/**
 * Alpha v0.1.8 friends: friend codes, friend cards, {@code friends.rbis} and {@code blocked.rbis} (shared with
 * MarshLauncher, which keeps an identical copy).
 *
 * <ul>
 *   <li>A <b>friend code</b> ({@code MRSH-XXXX-XXXX-XXXX}) is a short fingerprint of a public key. It is easy to read
 *       out loud; the game finds the matching player on the chat mesh and checks the key before adding them.</li>
 *   <li>A <b>friend card</b> ({@code MRSHCARD1:...}) carries everything needed offline: the signed profile and the
 *       X25519 key used for private messages, so it can be pasted into a chat or a file.</li>
 *   <li>{@code friends.rbis} lists friends with their realm permission: {@code visitor} (look around),
 *       {@code builder} (break and place) or {@code admin} (also kick and ban).</li>
 * </ul>
 */
public final class MarshintineFriends {
    public enum Permission { VISITOR, BUILDER, ADMIN }

    public static final class Friend {
        public UUID uuid; public String name, tag, publicKey, x25519 = "", added; public Permission permission = Permission.VISITOR;
        public String display() { return name + "#" + tag; }
    }

    public final Map<UUID, Friend> friends = new LinkedHashMap<>();
    public final Map<UUID, String> blocked = new LinkedHashMap<>();

    // ------------------------------------------------------------------------------------------
    // Codes and cards
    // ------------------------------------------------------------------------------------------

    static final String B32 = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";   // no I, O, 0, 1

    public static String friendCode(PublicKey pk) {
        byte[] h = MarshintineIdentity.sha256(pk.getEncoded());
        StringBuilder sb = new StringBuilder("MRSH");
        long bits = 0; int n = 0, chars = 0, i = 0;
        while (chars < 12) {
            if (n < 5) { bits = (bits << 8) | (h[i++] & 0xFF); n += 8; }
            n -= 5;
            if (chars % 4 == 0) sb.append('-');
            sb.append(B32.charAt((int) ((bits >> n) & 31)));
            chars++;
        }
        return sb.toString();
    }

    public static boolean validCode(String code) { return code != null && code.trim().toUpperCase(Locale.ROOT).matches("MRSH(-[" + B32 + "]{4}){3}"); }

    /** A signed friend card: the profile text, its signature and the X25519 key, base64url. */
    public static String card(MarshintineIdentity.Profile p, PrivateKey key, byte[] x25519Public) {
        String body = p.toRbis() + "x25519: \"" + MarshintineIdentity.b64(x25519Public == null ? new byte[0] : x25519Public) + "\"\n";
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        Base64.Encoder u = Base64.getUrlEncoder().withoutPadding();
        return "MRSHCARD1:" + u.encodeToString(b) + "." + u.encodeToString(MarshintineIdentity.sign(key, b));
    }

    /** Reads and verifies a card; returns the friend (visitor) or throws. */
    public static Friend readCard(String card) throws GeneralSecurityException {
        card = card == null ? "" : card.trim();
        if (!card.startsWith("MRSHCARD1:") || !card.contains(".")) throw new GeneralSecurityException("not a friend card");
        String[] parts = card.substring(10).split("\\.", 2);
        Base64.Decoder u = Base64.getUrlDecoder();
        byte[] body, sig;
        try { body = u.decode(parts[0]); sig = u.decode(parts[1]); } catch (IllegalArgumentException e) { throw new GeneralSecurityException("damaged friend card"); }
        String text = new String(body, StandardCharsets.UTF_8);
        MarshintineIdentity.Profile p = MarshintineIdentity.Profile.parse(text);
        if (!MarshintineIdentity.verify(p.publicKey, body, sig)) throw new GeneralSecurityException("friend card signature does not verify");
        Friend f = new Friend();
        f.uuid = p.uuid(); f.name = p.username; f.tag = p.tag(); f.publicKey = MarshintineIdentity.b64(p.publicKey.getEncoded());
        f.x25519 = MarshintineIdentity.field(text, "x25519"); f.added = Instant.now().toString();
        return f;
    }

    // ------------------------------------------------------------------------------------------
    // friends.rbis / blocked.rbis
    // ------------------------------------------------------------------------------------------

    public void add(Friend f) { friends.put(f.uuid, f); blocked.remove(f.uuid); }
    public void remove(UUID u) { friends.remove(u); }
    public boolean isFriend(UUID u) { return friends.containsKey(u); }
    public boolean isBlocked(UUID u) { return blocked.containsKey(u); }
    public void block(UUID u, String name) { blocked.put(u, name == null ? "" : name); friends.remove(u); }
    public void unblock(UUID u) { blocked.remove(u); }

    public Permission permission(UUID u, UUID host) {
        if (u.equals(host)) return Permission.ADMIN;
        Friend f = friends.get(u);
        return f == null ? null : f.permission;
    }

    public Friend byName(String nameOrTag) {
        for (Friend f : friends.values()) if (f.display().equalsIgnoreCase(nameOrTag) || f.name.equalsIgnoreCase(nameOrTag)) return f;
        return null;
    }

    public String toRbis() {
        StringBuilder sb = new StringBuilder("// Marshintine friends (Alpha v0.1.8). permission: visitor, builder or admin\n");
        for (Friend f : friends.values())
            sb.append("game.friend(\"").append(f.uuid).append("\", { name: \"").append(f.name).append("\", tag: \"").append(f.tag)
              .append("\", public_key: \"").append(f.publicKey).append("\", x25519: \"").append(f.x25519 == null ? "" : f.x25519)
              .append("\", added: \"").append(f.added).append("\", permission: \"").append(f.permission.name().toLowerCase(Locale.ROOT)).append("\" })\n");
        return sb.toString();
    }

    public String blockedRbis() {
        StringBuilder sb = new StringBuilder("// Marshintine blocked players (Alpha v0.1.8): their chat and joins are ignored\n");
        for (Map.Entry<UUID, String> e : blocked.entrySet()) sb.append("game.blocked(\"").append(e.getKey()).append("\", { name: \"").append(e.getValue().replace("\"", "'")).append("\" })\n");
        return sb.toString();
    }

    static final Pattern FRIEND = Pattern.compile("game\\.friend\\(\"([0-9a-f-]{36})\",\\s*\\{([^}]*)\\}\\)");
    static final Pattern BLOCK = Pattern.compile("game\\.blocked\\(\"([0-9a-f-]{36})\",\\s*\\{([^}]*)\\}\\)");

    static void writeAtomic(Path file, String text) throws java.io.IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        try { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); }
        catch (java.io.IOException atomicUnsupported) { Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
    }

    public static MarshintineFriends load(Path dir) {
        MarshintineFriends fr = new MarshintineFriends();
        try {
            Path f = dir.resolve("friends.rbis");
            if (Files.exists(f)) {
                Matcher m = FRIEND.matcher(Files.readString(f, StandardCharsets.UTF_8));
                while (m.find()) {
                    Friend x = new Friend(); x.uuid = UUID.fromString(m.group(1)); String b = m.group(2);
                    x.name = MarshintineIdentity.field(b, "name"); x.tag = MarshintineIdentity.field(b, "tag"); x.publicKey = MarshintineIdentity.field(b, "public_key");
                    x.x25519 = MarshintineIdentity.field(b, "x25519"); x.added = MarshintineIdentity.field(b, "added");
                    try { x.permission = Permission.valueOf(MarshintineIdentity.field(b, "permission").toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { x.permission = Permission.VISITOR; }
                    try { if (!MarshintineIdentity.uuidOf(MarshintineIdentity.publicKey(MarshintineIdentity.unb64(x.publicKey))).equals(x.uuid)) continue; } catch (Exception e) { continue; }
                    fr.friends.put(x.uuid, x);
                }
            }
            Path b = dir.resolve("blocked.rbis");
            if (Files.exists(b)) { Matcher m = BLOCK.matcher(Files.readString(b, StandardCharsets.UTF_8)); while (m.find()) fr.blocked.put(UUID.fromString(m.group(1)), MarshintineIdentity.field(m.group(2), "name")); }
        } catch (IOException | IllegalArgumentException ignored) { }
        return fr;
    }

    public void save(Path dir) throws IOException {
        Files.createDirectories(dir);
        writeAtomic(dir.resolve("friends.rbis"), toRbis());   // v0.1.32: a crash mid-save keeps the old list whole
        writeAtomic(dir.resolve("blocked.rbis"), blockedRbis());
    }

    // ------------------------------------------------------------------------------------------
    // X25519 keys for private messages
    // ------------------------------------------------------------------------------------------

    public static KeyPair newX25519() {
        try { return KeyPairGenerator.getInstance("X25519").generateKeyPair(); } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    public static PublicKey x25519Public(byte[] x509) throws GeneralSecurityException { return KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(x509)); }
    public static PrivateKey x25519Private(byte[] pkcs8) throws GeneralSecurityException { return KeyFactory.getInstance("X25519").generatePrivate(new PKCS8EncodedKeySpec(pkcs8)); }
}
