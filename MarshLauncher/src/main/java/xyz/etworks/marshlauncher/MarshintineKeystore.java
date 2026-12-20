package xyz.etworks.marshlauncher;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * Alpha v0.1.8 keystore ({@code keystore.enc}): the private keys of every local profile, encrypted with AES-256-GCM
 * under a random data key. The data key is protected by the operating system where it can be (shared with
 * MarshLauncher, which keeps an identical copy of this file):
 * <ul>
 *   <li><b>Windows</b>: DPAPI for the current user (through PowerShell's ProtectedData; nothing to install);</li>
 *   <li><b>macOS</b>: the login Keychain ({@code security} tool);</li>
 *   <li><b>Linux</b>: the Secret Service ({@code secret-tool}, from libsecret);</li>
 *   <li>anywhere, or when the above is missing: a <b>passphrase</b> through PBKDF2-HMAC-SHA256 (310 000 rounds).</li>
 * </ul>
 * File layout (text): {@code MKS1}, then {@code mode}, {@code salt}, {@code rounds}, {@code wrapped} (the protected
 * data key or the vault account), {@code iv} and {@code data} lines. The plain text inside is one
 * {@code uuid=base64(PKCS#8)} line per profile.
 */
public final class MarshintineKeystore {
    public static final String MAGIC = "MKS1";
    public static final int ROUNDS = 310_000;

    public enum Mode { DPAPI, KEYCHAIN, SECRET_SERVICE, PASSPHRASE }

    /** Something that can protect the 32-byte data key (the OS), swappable for tests. */
    public interface Vault {
        boolean available();
        /** Protects the key; returns what to store in the file (a DPAPI blob, or the vault account name). */
        byte[] protect(byte[] key) throws IOException;
        byte[] unprotect(byte[] stored) throws IOException;
    }

    final Path file;
    final Map<String, byte[]> keys = new LinkedHashMap<>();
    Mode mode = Mode.PASSPHRASE;
    byte[] dataKey;

    private MarshintineKeystore(Path file) { this.file = file; }

    /** Words for the launcher: where this mode keeps the key that unlocks the keystore. */
    public static String describe(Mode m) {
        return switch (m) {
            case DPAPI -> "Windows account (DPAPI)";
            case KEYCHAIN -> "macOS Keychain";
            case SECRET_SERVICE -> "desktop keyring (Secret Service)";
            default -> "your passphrase (PBKDF2 + AES-256-GCM)";
        };
    }

    /** The vault this computer can actually use right now, else {@link Mode#PASSPHRASE} (v0.1.10). */
    public static Mode usableMode() { Mode m = bestMode(); Vault v = vault(m); return v != null && v.available() ? m : Mode.PASSPHRASE; }

    public static Mode bestMode() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) return Mode.DPAPI;
        if (os.contains("mac")) return Mode.KEYCHAIN;
        return Mode.SECRET_SERVICE;
    }

    public static Vault vault(Mode m) {
        return switch (m) {
            case DPAPI -> new Dpapi();
            case KEYCHAIN -> new Keychain();
            case SECRET_SERVICE -> new SecretService();
            default -> null;
        };
    }

    /** A new, empty keystore protected by the OS vault (or by the passphrase if the vault is missing). */
    public static MarshintineKeystore create(Path file, Mode mode, char[] passphrase) {
        MarshintineKeystore k = new MarshintineKeystore(file);
        k.dataKey = new byte[32]; new SecureRandom().nextBytes(k.dataKey);
        Vault v = vault(mode);
        k.mode = v != null && v.available() ? mode : Mode.PASSPHRASE;
        if (k.mode == Mode.PASSPHRASE && (passphrase == null || passphrase.length < 6)) throw new IllegalArgumentException("a passphrase of at least 6 characters is needed");
        k.pass = passphrase == null ? null : passphrase.clone();
        return k;
    }

    char[] pass; byte[] salt; Vault testVault;

    public Mode mode() { return mode; }
    public Set<String> profiles() { return Collections.unmodifiableSet(keys.keySet()); }

    public void put(UUID profile, PrivateKey key) { keys.put(profile.toString(), key.getEncoded()); }
    public void remove(UUID profile) { keys.remove(profile.toString()); }

    public PrivateKey get(UUID profile) throws GeneralSecurityException {
        byte[] k = keys.get(profile.toString());
        return k == null ? null : MarshintineIdentity.privateKey(k);
    }

    /** Lets tests stand in for the OS. */
    public MarshintineKeystore withVault(Vault v, Mode m) { this.testVault = v; this.mode = m; return this; }

    Vault activeVault() { return testVault != null ? testVault : vault(mode); }

    public void save() throws IOException {
        try {
            String stored;
            int rounds = 0;
            if (mode == Mode.PASSPHRASE) {
                if (salt == null) { salt = new byte[16]; new SecureRandom().nextBytes(salt); }
                rounds = ROUNDS;
                byte[] kek = pbkdf2(pass, salt, rounds);
                byte[] wiv = new byte[12]; new SecureRandom().nextBytes(wiv);
                byte[] ct = gcm(true, kek, wiv, dataKey), w = new byte[12 + ct.length];   // the data key under the passphrase key
                System.arraycopy(wiv, 0, w, 0, 12); System.arraycopy(ct, 0, w, 12, ct.length);
                stored = MarshintineIdentity.b64(w);
            } else {
                stored = MarshintineIdentity.b64(activeVault().protect(dataKey));
                salt = new byte[0];
            }
            StringBuilder plain = new StringBuilder();
            for (Map.Entry<String, byte[]> e : keys.entrySet()) plain.append(e.getKey()).append('=').append(MarshintineIdentity.b64(e.getValue())).append('\n');
            byte[] iv = new byte[12]; new SecureRandom().nextBytes(iv);
            byte[] data = gcm(true, dataKey, iv, plain.toString().getBytes(StandardCharsets.UTF_8));
            String out = MAGIC + "\nmode=" + mode + "\nsalt=" + MarshintineIdentity.b64(salt) + "\nrounds=" + rounds + "\nwrapped=" + stored
                    + "\niv=" + MarshintineIdentity.b64(iv) + "\ndata=" + MarshintineIdentity.b64(data) + "\n";
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, out, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (GeneralSecurityException e) { throw new IOException("could not encrypt the keystore", e); }
    }

    /** Opens a keystore; the passphrase is only used in passphrase mode. Throws when it can't be unlocked. */
    public static MarshintineKeystore open(Path file, char[] passphrase) throws IOException { return open(file, passphrase, null); }

    public static MarshintineKeystore open(Path file, char[] passphrase, Vault override) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).equals(MAGIC)) throw new IOException("not a Marshintine keystore");
        Map<String, String> f = new HashMap<>();
        for (String l : lines) { int i = l.indexOf('='); if (i > 0) f.put(l.substring(0, i), l.substring(i + 1)); }
        MarshintineKeystore k = new MarshintineKeystore(file);
        k.mode = Mode.valueOf(f.getOrDefault("mode", "PASSPHRASE"));
        k.testVault = override;
        try {
            byte[] wrapped = MarshintineIdentity.unb64(f.get("wrapped"));
            if (k.mode == Mode.PASSPHRASE) {
                if (passphrase == null) throw new IOException("this keystore needs its passphrase");
                k.salt = MarshintineIdentity.unb64(f.get("salt")); k.pass = passphrase.clone();
                k.dataKey = gcm(false, pbkdf2(passphrase, k.salt, Integer.parseInt(f.get("rounds"))), Arrays.copyOf(wrapped, 12), Arrays.copyOfRange(wrapped, 12, wrapped.length));
            } else {
                Vault v = k.activeVault();
                if (v == null || !v.available()) throw new IOException("the " + k.mode + " key store is not available on this computer");
                k.dataKey = v.unprotect(wrapped);
            }
            byte[] plain = gcm(false, k.dataKey, MarshintineIdentity.unb64(f.get("iv")), MarshintineIdentity.unb64(f.get("data")));
            for (String l : new String(plain, StandardCharsets.UTF_8).split("\n")) {
                int i = l.indexOf('='); if (i > 0) k.keys.put(l.substring(0, i), MarshintineIdentity.unb64(l.substring(i + 1)));
            }
            return k;
        } catch (AEADBadTagException e) { throw new IOException("wrong passphrase (or the keystore was changed)"); }
        catch (GeneralSecurityException | RuntimeException e) { throw new IOException("could not unlock the keystore: " + e.getMessage(), e); }
    }

    /** Re-protects the keystore with a passphrase (export, or moving to another computer). */
    public void usePassphrase(char[] p) { this.mode = Mode.PASSPHRASE; this.pass = p.clone(); this.salt = null; this.testVault = null; }

    static byte[] pbkdf2(char[] pass, byte[] salt, int rounds) throws GeneralSecurityException {
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return f.generateSecret(new PBEKeySpec(pass, salt, rounds, 256)).getEncoded();
    }

    static byte[] gcm(boolean enc, byte[] key, byte[] iv, byte[] data) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(enc ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        return c.doFinal(data);
    }

    // ------------------------------------------------------------------------------------------
    // Operating-system vaults (run the system's own tools; nothing is bundled)
    // ------------------------------------------------------------------------------------------

    static String run(byte[] stdin, String... cmd) throws IOException {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(false).start();
            if (stdin != null) try (OutputStream o = p.getOutputStream()) { o.write(stdin); }
            else p.getOutputStream().close();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!p.waitFor(20, java.util.concurrent.TimeUnit.SECONDS) || p.exitValue() != 0) throw new IOException(cmd[0] + " failed");
            return out;
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IOException("interrupted"); }
    }

    static boolean onPath(String tool) {
        String path = System.getenv("PATH");
        if (path == null) return false;
        for (String d : path.split(File.pathSeparator)) if (Files.isExecutable(Paths.get(d, tool)) || Files.isExecutable(Paths.get(d, tool + ".exe"))) return true;
        return false;
    }

    /** Windows DPAPI (CurrentUser) through PowerShell. */
    static final class Dpapi implements Vault {
        public boolean available() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win"); }
        String ps(String op, byte[] in) throws IOException {
            String script = "Add-Type -AssemblyName System.Security; $b=[Convert]::FromBase64String([Console]::In.ReadToEnd().Trim());"
                    + "[Convert]::ToBase64String([Security.Cryptography.ProtectedData]::" + op + "($b,$null,'CurrentUser'))";
            return run(MarshintineIdentity.b64(in).getBytes(StandardCharsets.US_ASCII), "powershell", "-NoProfile", "-NonInteractive", "-Command", script);
        }
        public byte[] protect(byte[] key) throws IOException { return MarshintineIdentity.unb64(ps("Protect", key)); }
        public byte[] unprotect(byte[] stored) throws IOException { return MarshintineIdentity.unb64(ps("Unprotect", stored)); }
    }

    /** macOS login Keychain. */
    static final class Keychain implements Vault {
        public boolean available() { return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac") && onPath("security"); }
        public byte[] protect(byte[] key) throws IOException {
            String acct = "keystore-" + UUID.randomUUID();
            run(null, "security", "add-generic-password", "-U", "-a", acct, "-s", "Marshintine", "-w", MarshintineIdentity.b64(key));
            return acct.getBytes(StandardCharsets.UTF_8);
        }
        public byte[] unprotect(byte[] stored) throws IOException {
            return MarshintineIdentity.unb64(run(null, "security", "find-generic-password", "-a", new String(stored, StandardCharsets.UTF_8), "-s", "Marshintine", "-w"));
        }
    }

    /** Linux Secret Service (GNOME Keyring, KWallet ...) through secret-tool. */
    static final class SecretService implements Vault {
        public boolean available() { return onPath("secret-tool") && sessionBus(System.getenv()); }
        /** secret-tool needs a desktop session bus; a bare SSH or TTY login has none (v0.1.10), so fall back to the passphrase. */
        static boolean sessionBus(Map<String, String> env) {
            String bus = env.get("DBUS_SESSION_BUS_ADDRESS");
            if (bus != null && !bus.isBlank()) return true;
            String run = env.get("XDG_RUNTIME_DIR");
            return run != null && !run.isBlank() && Files.exists(Paths.get(run, "bus"));
        }
        public byte[] protect(byte[] key) throws IOException {
            String acct = "keystore-" + UUID.randomUUID();
            run(MarshintineIdentity.b64(key).getBytes(StandardCharsets.US_ASCII), "secret-tool", "store", "--label=Marshintine keystore", "service", "marshintine", "account", acct);
            return acct.getBytes(StandardCharsets.UTF_8);
        }
        public byte[] unprotect(byte[] stored) throws IOException {
            return MarshintineIdentity.unb64(run(null, "secret-tool", "lookup", "service", "marshintine", "account", new String(stored, StandardCharsets.UTF_8)));
        }
    }
}
