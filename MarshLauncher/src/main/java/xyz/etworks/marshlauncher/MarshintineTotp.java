package xyz.etworks.marshlauncher;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.*;

/**
 * v0.1.215 Two-factor sign-in for MarshLauncher profiles: time-based one-time codes (RFC 6238, the six-digit codes
 * any authenticator app makes) and one-use backup codes.
 *
 * <ul>
 * <li>A profile's secret is 20 random bytes, shown to the player as Base32 and as a QR code (an {@code otpauth://}
 *     link; see {@link MarshintineQr}). It is kept in the encrypted keystore as {@code <uuid>#totp}.</li>
 * <li>A code is accepted for the 30-second step it belongs to and one step either side (clocks drift). A step that
 *     was used once is never accepted again ({@code <uuid>#totpstep}), so an overheard code can't be replayed.</li>
 * <li>Ten backup codes ({@code XXXX-XXXX}, no look-alike letters) are made at setup. Only their SHA-256 hashes are
 *     kept ({@code <uuid>#backup}); each works once.</li>
 * </ul>
 */
public final class MarshintineTotp {
    private MarshintineTotp() { }

    public static final int DIGITS = 6, STEP_SECONDS = 30, WINDOW = 1, BACKUP_CODES = 10;
    static final String B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    static final String BACKUP_ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";   /* no 0/O, 1/I/L */
    static final SecureRandom RNG = new SecureRandom();

    public static byte[] newSecret() { byte[] s = new byte[20]; RNG.nextBytes(s); return s; }

    public static String base32(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buf = 0, bits = 0;
        for (byte b : data) {
            buf = (buf << 8) | (b & 0xFF); bits += 8;
            while (bits >= 5) { sb.append(B32.charAt((buf >> (bits - 5)) & 31)); bits -= 5; }
        }
        if (bits > 0) sb.append(B32.charAt((buf << (5 - bits)) & 31));
        return sb.toString();
    }
    public static byte[] unbase32(String s) {
        s = s.replace(" ", "").replace("-", "").replace("=", "").toUpperCase(Locale.ROOT);
        ByteArrayOutputStreamLite out = new ByteArrayOutputStreamLite();
        int buf = 0, bits = 0;
        for (char c : s.toCharArray()) {
            int v = B32.indexOf(c);
            if (v < 0) throw new IllegalArgumentException("not Base32: " + c);
            buf = (buf << 5) | v; bits += 5;
            if (bits >= 8) { out.write((buf >> (bits - 8)) & 0xFF); bits -= 8; }
        }
        return out.toByteArray();
    }
    static final class ByteArrayOutputStreamLite { byte[] b = new byte[32]; int n; void write(int v) { if (n == b.length) b = Arrays.copyOf(b, n * 2); b[n++] = (byte) v; } byte[] toByteArray() { return Arrays.copyOf(b, n); } }

    /** The code for one 30-second step (RFC 4226 HOTP with HMAC-SHA1, as every authenticator app does). */
    public static String code(byte[] secret, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secret, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int o = h[h.length - 1] & 15;
            int bin = ((h[o] & 0x7F) << 24) | ((h[o + 1] & 0xFF) << 16) | ((h[o + 2] & 0xFF) << 8) | (h[o + 3] & 0xFF);
            String c = Integer.toString(bin % 1_000_000);
            while (c.length() < DIGITS) c = "0" + c;
            return c;
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    public static long step(long epochMillis) { return Math.floorDiv(epochMillis / 1000L, STEP_SECONDS); }

    /**
     * The step a typed code matches (within the window, and after {@code lastUsed}), or -1. Compared in constant time.
     */
    public static long match(byte[] secret, String typed, long nowMillis, long lastUsed) {
        String t = typed == null ? "" : typed.replace(" ", "").trim();
        if (t.length() != DIGITS || !t.chars().allMatch(Character::isDigit)) return -1;
        long now = step(nowMillis), found = -1;
        for (long s = now - WINDOW; s <= now + WINDOW; s++)
            if (s > lastUsed && MessageDigest.isEqual(code(secret, s).getBytes(StandardCharsets.US_ASCII), t.getBytes(StandardCharsets.US_ASCII))) found = s;
        return found;
    }

    /** The link an authenticator app reads from the QR code. */
    public static String otpauth(String account, byte[] secret) {
        String acct = enc("Marshintine:" + account);
        return "otpauth://totp/" + acct + "?secret=" + base32(secret) + "&issuer=Marshintine&digits=" + DIGITS + "&period=" + STEP_SECONDS;
    }
    static String enc(String s) {
        StringBuilder sb = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            if (Character.isLetterOrDigit(c) && c < 128 || c == '-' || c == '.' || c == '_' || c == ':') sb.append((char) c);
            else sb.append('%').append(String.format("%02X", c));
        }
        return sb.toString();
    }
    /** The secret in groups of four, for typing in by hand. */
    public static String grouped(byte[] secret) {
        String s = base32(secret); StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { if (i > 0 && i % 4 == 0) sb.append(' '); sb.append(s.charAt(i)); }
        return sb.toString();
    }

    // ---- backup codes -------------------------------------------------------------------------------------------------
    public static List<String> newBackupCodes() {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < BACKUP_CODES; i++) {
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < 8; k++) { if (k == 4) sb.append('-'); sb.append(BACKUP_ALPHABET.charAt(RNG.nextInt(BACKUP_ALPHABET.length()))); }
            l.add(sb.toString());
        }
        return l;
    }
    static String normal(String code) { return code == null ? "" : code.replace("-", "").replace(" ", "").trim().toUpperCase(Locale.ROOT); }
    public static String hash(String code) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(("marshintine-backup:" + normal(code)).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(); for (byte b : d) sb.append(String.format("%02x", b)); return sb.toString();
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
    /** The stored form of a set of backup codes: their hashes, comma separated. */
    public static String hashes(List<String> codes) { List<String> h = new ArrayList<>(); for (String c : codes) h.add(hash(c)); return String.join(",", h); }
    /** Uses up a backup code: the hashes left, or null when the code isn't one of them. */
    public static String useBackup(String stored, String typed) {
        if (stored == null || stored.isEmpty() || normal(typed).length() != 8) return null;
        String h = hash(typed);
        List<String> left = new ArrayList<>(Arrays.asList(stored.split(",")));
        boolean hit = false;
        for (Iterator<String> it = left.iterator(); it.hasNext(); ) {
            String s = it.next();
            if (!hit && MessageDigest.isEqual(s.getBytes(StandardCharsets.US_ASCII), h.getBytes(StandardCharsets.US_ASCII))) { it.remove(); hit = true; }
        }
        return hit ? String.join(",", left) : null;
    }
    public static int backupsLeft(String stored) { return stored == null || stored.isEmpty() ? 0 : stored.split(",").length; }
}
