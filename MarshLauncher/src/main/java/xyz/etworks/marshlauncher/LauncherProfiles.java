package xyz.etworks.marshlauncher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * MarshLauncher's profiles. Layout under the profiles folder:
 * <pre>
 *   keystore.enc                 every profile's private keys (Ed25519 identity + X25519 chat), see MarshintineKeystore
 *   launcher_profiles.rbis       the list (order, last used, sync folder)
 *   &lt;uuid&gt;/profile.rbicrate     the signed public profile (handed to the game)
 *   &lt;uuid&gt;/card.txt             the friend card to share
 *   &lt;uuid&gt;/friends.rbis, blocked.rbis
 * </pre>
 * Backups ({@code <name>-backup.rbicrate}) hold the profile and its keys encrypted with a backup passphrase; the auto-sync
 * folder (if set) gets a fresh backup after every change.
 */
public class LauncherProfiles {   /* v0.1.215 no longer final: tests stand in a clock */
    public final Path dir;
    public MarshintineKeystore keys;
    public final List<UUID> order = new ArrayList<>();
    public UUID last;
    public String syncFolder = "";
    /** Backups to the sync folder need a passphrase; it is kept only for this run of the launcher. */
    public char[] syncPassphrase;

    public LauncherProfiles(Path dir) { this.dir = dir; }

    public Path keystoreFile() { return dir.resolve("keystore.enc"); }
    public boolean firstLaunch() { return !Files.exists(keystoreFile()); }
    public Path profileDir(UUID u) { return dir.resolve(u.toString()); }
    public Path crate(UUID u) { return profileDir(u).resolve("profile.rbicrate"); }

    public MarshintineIdentity.Profile profile(UUID u) throws IOException { return MarshintineIdentity.readCrate(crate(u)); }

    // ------------------------------------------------------------------------------------------

    public void unlock(char[] passphrase) throws IOException { keys = MarshintineKeystore.open(keystoreFile(), passphrase); loadList(); }

    public void createKeystore(MarshintineKeystore.Mode mode, char[] passphrase) throws IOException {
        keys = MarshintineKeystore.create(keystoreFile(), mode, passphrase);
        keys.save();
    }

    /** A new profile: identity and chat keys, the signed crate, a friend card. */
    public UUID create(String username) throws IOException {
        if (!MarshintineIdentity.validName(username)) throw new IOException("usernames are 3-16 letters, digits or _");
        KeyPair id = MarshintineIdentity.newKeyPair(), chat = MarshintineFriends.newX25519();
        MarshintineIdentity.Profile p = MarshintineIdentity.newProfile(username, id.getPublic());
        UUID u = p.uuid();
        keys.put(u, id.getPrivate());
        keys.keys.put(u + "#x25519", chat.getPrivate().getEncoded());
        keys.keys.put(u + "#x25519pub", chat.getPublic().getEncoded());
        keys.save();
        writePublic(p, id.getPrivate(), chat.getPublic().getEncoded());
        order.remove(u); order.add(u); last = u; saveList();
        return u;
    }

    void writePublic(MarshintineIdentity.Profile p, PrivateKey key, byte[] x25519Pub) throws IOException {
        Path d = profileDir(p.uuid()); Files.createDirectories(d);
        MarshintineIdentity.writeCrate(d.resolve("profile.rbicrate"), p, key);
        Files.writeString(d.resolve("card.txt"), MarshintineFriends.card(p, key, x25519Pub) + "\n", StandardCharsets.UTF_8);
        if (!Files.exists(d.resolve("friends.rbis"))) new MarshintineFriends().save(d);
        sync(p.uuid());
    }

    /** Re-signs the crate after linking Discord (or renaming the Discord side). */
    public void setDiscord(UUID u, String id, String name) throws IOException, GeneralSecurityException {
        MarshintineIdentity.Profile p = profile(u);
        p.discordId = id == null ? "" : id; p.discordName = name == null ? "" : name;
        writePublic(p, keys.get(u), keys.keys.get(u + "#x25519pub"));
    }

    /** Changes the username (the name before #TAG); the key, UUID, tag and friend code stay, and the crate is re-signed. */
    public void rename(UUID u, String username) throws IOException, GeneralSecurityException {
        if (!MarshintineIdentity.validName(username)) throw new IOException("usernames are 3-16 letters, digits or _");
        MarshintineIdentity.Profile p = profile(u);
        p.username = username;
        writePublic(p, keys.get(u), keys.keys.get(u + "#x25519pub"));
    }

    public void delete(UUID u) throws IOException {
        keys.remove(u); keys.keys.remove(u + "#x25519"); keys.keys.remove(u + "#x25519pub");
        for (String k : TWO_FACTOR_KEYS) keys.keys.remove(u + k);   /* v0.1.215 */
        keys.save();
        order.remove(u); if (u.equals(last)) last = order.isEmpty() ? null : order.get(0); saveList();
        // the public files stay (a friend list is worth keeping); move them aside
        Path d = profileDir(u);
        if (Files.exists(d)) Files.move(d, dir.resolve("deleted-" + u + "-" + System.currentTimeMillis()));
    }

    // ------------------------------------------------------------------------------------------
    // Launching
    // ------------------------------------------------------------------------------------------

    // ------------------------------------------------------------------------------------------
    // Two-factor sign-in (v0.1.215): see MarshintineTotp
    // ------------------------------------------------------------------------------------------

    static final List<String> TWO_FACTOR_KEYS = List.of("#totp", "#backup", "#totpstep");
    /** How long a good code keeps a profile open for playing, exporting or deleting. */
    public static final long VERIFIED_MS = 60_000L;
    final Map<UUID, Long> verifiedUntil = new HashMap<>();
    final Map<UUID, Integer> misses = new HashMap<>();
    final Map<UUID, Long> lockedUntil = new HashMap<>();
    protected long clock() { return System.currentTimeMillis(); }   /* overridable, for tests */

    public boolean twoFactor(UUID u) { return keys != null && keys.keys.containsKey(u + "#totp"); }
    /** True when the profile has no second factor, or a good code was given in the last minute. */
    public boolean verified(UUID u) { return !twoFactor(u) || verifiedUntil.getOrDefault(u, 0L) > clock(); }
    public long lockedFor(UUID u) { return Math.max(0, lockedUntil.getOrDefault(u, 0L) - clock()); }
    public int backupsLeft(UUID u) { byte[] b = keys.keys.get(u + "#backup"); return MarshintineTotp.backupsLeft(b == null ? null : new String(b, StandardCharsets.UTF_8)); }

    public void enableTwoFactor(UUID u, byte[] secret, List<String> backups) throws IOException {
        keys.keys.put(u + "#totp", secret.clone());
        keys.keys.put(u + "#backup", MarshintineTotp.hashes(backups).getBytes(StandardCharsets.UTF_8));
        keys.keys.put(u + "#totpstep", java.nio.ByteBuffer.allocate(8).putLong(MarshintineTotp.step(clock()) - 2).array());
        keys.save();
        verifiedUntil.put(u, clock() + VERIFIED_MS);
    }
    public void disableTwoFactor(UUID u) throws IOException {
        if (!verified(u)) throw new IOException("this profile needs its two-factor code first");
        for (String k : TWO_FACTOR_KEYS) keys.keys.remove(u + k);
        keys.save();
    }
    public List<String> renewBackupCodes(UUID u) throws IOException {
        if (!verified(u)) throw new IOException("this profile needs its two-factor code first");
        List<String> c = MarshintineTotp.newBackupCodes();
        keys.keys.put(u + "#backup", MarshintineTotp.hashes(c).getBytes(StandardCharsets.UTF_8));
        keys.save();
        return c;
    }
    /**
     * Checks a code typed for this profile: six digits from the authenticator app (each 30-second code once only), or
     * one of the backup codes (used up). Five misses in a row lock the profile for 30 seconds.
     */
    public boolean checkCode(UUID u, String typed) throws IOException {
        if (!twoFactor(u)) return true;
        if (lockedFor(u) > 0) return false;
        byte[] secret = keys.keys.get(u + "#totp"), ls = keys.keys.get(u + "#totpstep");
        long last = ls != null && ls.length == 8 ? java.nio.ByteBuffer.wrap(ls).getLong() : -1;
        long st = MarshintineTotp.match(secret, typed, clock(), last);
        boolean ok = false;
        if (st >= 0) { keys.keys.put(u + "#totpstep", java.nio.ByteBuffer.allocate(8).putLong(st).array()); ok = true; }
        else {
            byte[] b = keys.keys.get(u + "#backup");
            String left = MarshintineTotp.useBackup(b == null ? null : new String(b, StandardCharsets.UTF_8), typed);
            if (left != null) { keys.keys.put(u + "#backup", left.getBytes(StandardCharsets.UTF_8)); ok = true; }
        }
        if (ok) { keys.save(); misses.remove(u); verifiedUntil.put(u, clock() + VERIFIED_MS); return true; }
        int m = misses.merge(u, 1, Integer::sum);
        if (m >= 5) { lockedUntil.put(u, clock() + 30_000L); misses.remove(u); }
        return false;
    }

    /** Arguments and environment for the game: crate, uuid, username, pubkey, a fresh session. */
    public record Launch(List<String> args, Map<String, String> env) { }

    public Launch launch(UUID u, String seed) throws IOException, GeneralSecurityException {
        if (!verified(u)) throw new IOException("this profile needs its two-factor code first");   /* v0.1.215 */
        MarshintineIdentity.Profile p = profile(u);
        KeyPair session = MarshintineIdentity.newKeyPair();
        String token = MarshintineIdentity.sessionToken(p, keys.get(u), System.currentTimeMillis() / 1000, session.getPublic());
        List<String> a = new ArrayList<>(List.of("--profile-crate", crate(u).toAbsolutePath().toString(), "--uuid", u.toString(), "--username", p.username,
                "--pubkey", MarshintineIdentity.b64(p.publicKey.getEncoded()), "--session", token, "--user", p.username));
        if (seed != null && !seed.isBlank()) { a.add("--seed"); a.add(seed.trim()); }
        Map<String, String> env = new HashMap<>();
        env.put("MARSHINTINE_SESSION_KEY", MarshintineIdentity.b64(session.getPrivate().getEncoded()));
        byte[] xk = keys.keys.get(u + "#x25519"), xp = keys.keys.get(u + "#x25519pub");
        if (xk != null && xp != null) { env.put("MARSHINTINE_X25519_KEY", MarshintineIdentity.b64(xk)); env.put("MARSHINTINE_X25519_PUB", MarshintineIdentity.b64(xp)); }
        last = u; saveList();
        return new Launch(a, env);
    }

    // ------------------------------------------------------------------------------------------
    // Backups and sync
    // ------------------------------------------------------------------------------------------

    /** A backup crate: the public profile, the card, friends and the keys sealed with a passphrase. */
    public void exportBackup(UUID u, Path out, char[] passphrase) throws IOException {
        if (passphrase == null || passphrase.length < 6) throw new IOException("a backup passphrase needs 6 or more characters");
        try {
            Path tmp = Files.createTempFile("mrsh", ".enc");
            MarshintineKeystore one = MarshintineKeystore.create(tmp, MarshintineKeystore.Mode.PASSPHRASE, passphrase);
            if (!verified(u)) throw new IOException("this profile needs its two-factor code first");   /* v0.1.215 */
            for (String k : List.of(u.toString(), u + "#x25519", u + "#x25519pub", u + "#totp", u + "#backup", u + "#totpstep")) if (keys.keys.containsKey(k)) one.keys.put(k, keys.keys.get(k));   /* v0.1.215 two-factor travels with the backup */
            one.save();
            Map<String, byte[]> files = new LinkedHashMap<>();
            Path d = profileDir(u);
            for (String f : List.of("profile.rbicrate", "card.txt", "friends.rbis", "blocked.rbis")) if (Files.exists(d.resolve(f))) files.put("files/" + f, Files.readAllBytes(d.resolve(f)));
            files.put("files/keys.enc", Files.readAllBytes(tmp));
            Files.deleteIfExists(tmp);
            MarshintineIdentity.writeCrateFiles(out, "Marshintine profile backup " + profile(u).display(), files);
        } catch (IllegalArgumentException e) { throw new IOException(e.getMessage()); }
    }

    /** Restores a backup into this launcher. Returns the profile's UUID. */
    public UUID importBackup(Path in, char[] passphrase) throws IOException {
        Map<String, byte[]> f = MarshintineIdentity.readCrateFiles(in);
        byte[] crate = f.get("files/profile.rbicrate"), enc = f.get("files/keys.enc");
        if (crate == null || enc == null) throw new IOException("not a profile backup");
        Path tmpCrate = Files.createTempFile("mrsh", ".rbicrate"), tmpKeys = Files.createTempFile("mrsh", ".enc");
        Files.write(tmpCrate, crate); Files.write(tmpKeys, enc);
        try {
            MarshintineIdentity.Profile p = MarshintineIdentity.readCrate(tmpCrate);
            MarshintineKeystore one = MarshintineKeystore.open(tmpKeys, passphrase);
            UUID u = p.uuid();
            PrivateKey k = one.get(u);
            if (k == null) throw new IOException("the backup has no key for " + p.display());
            byte[] probe = "backup-check".getBytes(StandardCharsets.UTF_8);
            if (!MarshintineIdentity.verify(p.publicKey, probe, MarshintineIdentity.sign(k, probe))) throw new IOException("the backup's key does not match its profile");
            for (Map.Entry<String, byte[]> e : one.keys.entrySet()) keys.keys.put(e.getKey(), e.getValue());
            keys.save();
            Path d = profileDir(u); Files.createDirectories(d);
            for (Map.Entry<String, byte[]> e : f.entrySet()) {
                String name = e.getKey().substring("files/".length());
                if (!name.equals("keys.enc") && !name.contains("/")) Files.write(d.resolve(name), e.getValue());
            }
            order.remove(u); order.add(u); last = u; saveList();
            return u;
        } catch (GeneralSecurityException e) { throw new IOException(e.getMessage()); }
        finally { Files.deleteIfExists(tmpCrate); Files.deleteIfExists(tmpKeys); }
    }

    void sync(UUID u) {
        if (syncFolder.isBlank() || syncPassphrase == null) return;
        try { exportBackup(u, Paths.get(syncFolder).resolve(u + "-backup.rbicrate"), syncPassphrase); } catch (IOException ignored) { }
    }

    // ------------------------------------------------------------------------------------------
    // launcher_profiles.rbis
    // ------------------------------------------------------------------------------------------

    public void saveList() throws IOException {
        StringBuilder sb = new StringBuilder("// MarshLauncher profiles (Alpha v0.1.8) - order, last used and the auto-sync folder\n");
        sb.append("game.launcher(\"marshlauncher:profiles\", { last: \"").append(last == null ? "" : last).append("\", sync_folder: \"")
          .append(syncFolder.replace("\\", "/").replace("\"", "")).append("\", order: [");
        for (int i = 0; i < order.size(); i++) sb.append(i > 0 ? ", " : "").append('"').append(order.get(i)).append('"');
        sb.append("] })\n");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("launcher_profiles.rbis"), sb.toString(), StandardCharsets.UTF_8);
    }

    public void loadList() {
        order.clear();
        try {
            String s = Files.readString(dir.resolve("launcher_profiles.rbis"), StandardCharsets.UTF_8);
            String l = MarshintineIdentity.field(s, "last"); last = l.isEmpty() ? null : UUID.fromString(l);
            syncFolder = MarshintineIdentity.field(s, "sync_folder");
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("order:\\s*\\[([^\\]]*)]").matcher(s);
            if (m.find()) for (String x : m.group(1).split(",")) { x = x.trim().replace("\"", ""); if (!x.isEmpty()) order.add(UUID.fromString(x)); }
        } catch (IOException | IllegalArgumentException ignored) { }
        if (keys != null) for (String k : keys.profiles()) if (!k.contains("#")) { UUID u = UUID.fromString(k); if (!order.contains(u)) order.add(u); }
        order.removeIf(u -> !Files.exists(crate(u)));
        if (last != null && !order.contains(last)) last = order.isEmpty() ? null : order.get(0);
    }
}
