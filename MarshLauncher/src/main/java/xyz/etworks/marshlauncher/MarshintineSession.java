package xyz.etworks.marshlauncher;

import java.nio.file.*;
import java.security.*;
import java.util.*;

/**
 * Alpha v0.1.8: who is playing. MarshLauncher starts the game with
 * {@code --profile-crate <file> --uuid <uuid> --username <name> --pubkey <base64> --session <token>} and passes the
 * session's private key in the {@code MARSHINTINE_SESSION_KEY} environment variable (never on the command line).
 * Everything is checked here: the crate's hashes and signature, that the arguments match it, that the token is signed
 * by the profile and still valid, and that the key we were given is the one the token vouches for.
 *
 * <p>Started without a launcher (or if any check fails) the game runs as an unverified <b>guest</b> with a throw-away
 * key: single player works as before, but friends, signed chat and co-op hosts see the guest as unverified.
 */
public final class MarshintineSession {
    public static volatile MarshintineSession current;

    public final MarshintineIdentity.Profile profile;
    public final String token;
    public final PrivateKey sessionKey;
    public final PublicKey sessionPublic;
    public final boolean verified;
    /** Why the session is a guest one (null when verified). */
    public final String problem;
    public final Path crate;

    MarshintineSession(MarshintineIdentity.Profile p, String token, PrivateKey sk, PublicKey spk, boolean verified, String problem, Path crate) {
        this.profile = p; this.token = token; this.sessionKey = sk; this.sessionPublic = spk; this.verified = verified; this.problem = problem; this.crate = crate;
    }

    public UUID uuid() { return profile.uuid(); }
    public String username() { return profile.username; }
    public String display() { return profile.display() + (verified ? "" : " (guest)"); }
    public byte[] sign(byte[] data) { return MarshintineIdentity.sign(sessionKey, data); }

    /** A guest with fresh keys (its token is signed by its own throw-away profile key, so the format is the same). */
    public static MarshintineSession guest(String name, String why) {
        if (!MarshintineIdentity.validName(name)) name = "Highlander";
        KeyPair id = MarshintineIdentity.newKeyPair(), s = MarshintineIdentity.newKeyPair();
        MarshintineIdentity.Profile p = MarshintineIdentity.newProfile(name, id.getPublic());
        String tok = MarshintineIdentity.sessionToken(p, id.getPrivate(), System.currentTimeMillis() / 1000, s.getPublic());
        return new MarshintineSession(p, tok, s.getPrivate(), s.getPublic(), false, why, null);
    }

    /** Reads the launcher's arguments; any problem gives a guest session that says why. */
    public static MarshintineSession fromArgs(String[] args, Map<String, String> env, long nowSeconds) {
        Map<String, String> a = new HashMap<>();
        for (int i = 0; i + 1 < args.length; i++) if (args[i].startsWith("--")) { a.put(args[i].substring(2), args[i + 1]); }
        String user = a.getOrDefault("username", a.getOrDefault("user", "Highlander"));
        if (!a.containsKey("profile-crate")) return guest(user, "started without MarshLauncher");
        try {
            Path crate = Paths.get(a.get("profile-crate"));
            MarshintineIdentity.Profile p = MarshintineIdentity.readCrate(crate);
            if (a.containsKey("uuid") && !p.uuid().toString().equals(a.get("uuid"))) return guest(user, "--uuid does not match the profile crate");
            if (a.containsKey("username") && !p.username.equals(a.get("username"))) return guest(user, "--username does not match the profile crate");
            if (a.containsKey("pubkey") && !MarshintineIdentity.b64(p.publicKey.getEncoded()).equals(a.get("pubkey").trim())) return guest(user, "--pubkey does not match the profile crate");
            String token = a.get("session");
            PublicKey spk = MarshintineIdentity.sessionKeyOf(token, p, nowSeconds);
            String skB64 = env == null ? null : env.get("MARSHINTINE_SESSION_KEY");
            if (skB64 == null) return guest(p.username, "the launcher did not hand over the session key");
            PrivateKey sk = MarshintineIdentity.privateKey(MarshintineIdentity.unb64(skB64));
            byte[] probe = ("probe|" + p.uuid()).getBytes();
            if (!MarshintineIdentity.verify(spk, probe, MarshintineIdentity.sign(sk, probe))) return guest(p.username, "the session key does not match the token");
            return new MarshintineSession(p, token, sk, spk, true, null, crate);
        } catch (Exception e) {
            return guest(user, "profile check failed: " + e.getMessage());
        }
    }

    /** Where a player's state lives in a realm: {@code players/<uuid>.dat} (v0.1.8). */
    public static Path playerFile(Path realmDir, UUID who) { return realmDir.resolve("players").resolve(who + ".dat"); }
}
