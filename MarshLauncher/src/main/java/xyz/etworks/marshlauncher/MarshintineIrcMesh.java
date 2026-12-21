package xyz.etworks.marshlauncher;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Alpha v0.1.8 IRC-style chat over a peer-to-peer mesh (no server). Every message is signed by the sender's session
 * key, and every packet carries the sender's profile key and launcher session token, so any peer can check who wrote
 * it without asking anyone.
 *
 * <ul>
 *   <li><b>Finding peers</b>: LAN multicast on 239.42.19.1:48310, gossiped {@code PEER_LIST}s, and the bootstrap
 *       peers and STUN servers in {@code data/marshintine_network.rbis} (Public mode only).</li>
 *   <li><b>Flooding</b>: packets are forwarded to every known peer with a TTL of 6 and dropped if seen in the last
 *       60 s (by message id).</li>
 *   <li><b>Modes</b>: Offline (nothing leaves the computer), Friends-Only (only friends' packets are shown or passed
 *       on) and Public (anyone; the game shows a notice before switching it on).</li>
 *   <li><b>Safety</b>: 3 messages a second or 10 in 10 seconds per sender (more are dropped), a block list
 *       ({@code blocked.rbis}), an optional word filter, and private messages / the {@code #friends} channel encrypted
 *       end to end (X25519 + HKDF-SHA256 + AES-256-GCM per recipient).</li>
 *   <li><b>Packet types</b>: JOIN, PART, MSG, WHISPER, STATUS, PING, PEER_LIST.</li>
 *   <li><b>Channels</b> (launcher overhaul): {@code #global} (the open lobby), {@code #friends-only} (encrypted for
 *       each pinned friend) and {@code #seeds-and-builds}, plus any channel you {@code /join}. Lines from older
 *       games on {@code #highlands} / {@code #friends} land in {@code #global} / {@code #friends-only}.</li>
 *   <li><b>Badges</b>: JOIN and STATUS carry the sender's Discord name from their signed profile, so a linked
 *       account shows a Discord badge.</li>
 * </ul>
 * This file is shared word for word with MarshLauncher (its IRC Chat tab), apart from the package line.
 */
public final class MarshintineIrcMesh {
    public static final String GROUP = "239.42.19.1";
    public static final int PORT = 48310, TTL = 6, MAGIC = 0x4D495243;   // "MIRC"
    public static final long DEDUP_MS = 60_000;
    public static final String LOBBY = "#global", FRIENDS = "#friends-only", SEEDS = "#seeds-and-builds";
    /** Channel names used before the launcher overhaul (v0.1.8 to v0.1.16), read as today's names. */
    static final Map<String, String> OLD_NAMES = Map.of("#highlands", LOBBY, "#friends", FRIENDS);
    /** Where script events go ({@code :irc_message}, {@code :irc_join}); the game points it at RBIScript, the launcher leaves it empty. */
    public static volatile java.util.function.BiConsumer<String, Map<String, Object>> SCRIPT_EVENTS;

    public enum Mode { OFFLINE, FRIENDS_ONLY, PUBLIC }
    public enum Type { JOIN, PART, MSG, WHISPER, STATUS, PING, PEER_LIST }

    /** Moves packets; the UDP one is real, tests use an in-memory hub. */
    public interface Transport {
        void send(InetSocketAddress to, byte[] data);
        void multicast(byte[] data);
        InetSocketAddress local();
        default void close() { }
    }

    /** A packet as received (already checked). */
    public static final class Packet {
        public Type type; public int ttl; public byte[] id; public long time; public UUID from; public String fromName = "";
        public String channel = ""; public UUID to; public byte[] body = new byte[0]; public byte[] idKey = new byte[0]; public String token = "";
        public byte[] x25519 = new byte[0]; public byte[] sig = new byte[0];
        public String text() { return new String(body, StandardCharsets.UTF_8); }
    }

    /** What the user sees: a line in a channel or a private conversation. */
    public static final class Line {
        public final long time; public final String channel, from, text; public final boolean action, mine, system;
        Line(long t, String ch, String from, String text, boolean action, boolean mine, boolean system) { this.time = t; this.channel = ch; this.from = from; this.text = text; this.action = action; this.mine = mine; this.system = system; }
    }

    /** Someone we have heard from. */
    public static final class Peer {
        public UUID uuid; public String name = "", status = "online", realm = ""; public byte[] idKey, x25519; public InetSocketAddress addr; public long lastSeen;
        public boolean joinable; public String joinHost = ""; public int joinPort;
        /** The Discord name from the peer's signed profile ("" when not linked). */
        public String discord = "";
        public String display() { return name + "#" + MarshintineIdentity.discriminator(uuid); }
    }

    public interface Listener { void line(Line l); default void join(Peer p) { } }

    final MarshintineSession me;
    final MarshintineFriends friends;
    final KeyPair x25519;
    public volatile Mode mode = Mode.OFFLINE;
    public boolean filterWords = true;
    Transport net;
    public final Map<UUID, Peer> peers = new ConcurrentHashMap<>();
    final Set<InetSocketAddress> addresses = ConcurrentHashMap.newKeySet();
    final Map<String, Long> seen = new ConcurrentHashMap<>();
    final Map<UUID, Deque<Long>> rate = new ConcurrentHashMap<>();
    public final Map<String, List<Line>> history = new ConcurrentHashMap<>();
    public final Map<String, Integer> unread = new ConcurrentHashMap<>();
    public final Set<String> joined = ConcurrentHashMap.newKeySet();
    public final List<Listener> listeners = new CopyOnWriteArrayList<>();
    public String status = "online", realmName = "";
    public boolean joinable; public String joinHost = ""; public int joinPort;
    private final SecureRandom rng = new SecureRandom();
    final Deque<Long> ownSends = new ArrayDeque<>();

    public MarshintineIrcMesh(MarshintineSession me, MarshintineFriends friends, KeyPair x25519) {
        this.me = me; this.friends = friends == null ? new MarshintineFriends() : friends; this.x25519 = x25519 == null ? MarshintineFriends.newX25519() : x25519;
        joined.add(LOBBY); joined.add(FRIENDS); joined.add(SEEDS);
    }

    public byte[] x25519Public() { return x25519.getPublic().getEncoded(); }

    // ------------------------------------------------------------------------------------------
    // Starting and stopping
    // ------------------------------------------------------------------------------------------

    /** Switches mode; going online starts the transport (UDP unless one was given) and says JOIN. */
    public synchronized void setMode(Mode m, Transport t) {
        if (m == mode && (m == Mode.OFFLINE || net != null)) return;
        if (m == Mode.OFFLINE) { if (net != null) { send(Type.PART, LOBBY, null, new byte[0]); net.close(); net = null; } mode = m; system("You are offline: nothing is sent or received."); return; }
        mode = m;
        if (net == null) {
            try { net = t != null ? t : new Udp(this); }
            catch (IOException e) { mode = Mode.OFFLINE; system("Could not open the chat port: " + e.getMessage()); return; }
        }
        system(m == Mode.PUBLIC ? "Public mode: anyone on the mesh can see #global and message you. Block with /block <name>."
                : "Friends-only mode: only your friends' messages are shown or passed on.");
        send(Type.JOIN, LOBBY, null, badgeBody());
    }

    public void addBootstrap(InetSocketAddress a) { if (a != null) addresses.add(a); }

    /** JOIN's body: the Discord name of this profile (signed with the packet). */
    byte[] badgeBody() { String d = me.profile.discordName == null ? "" : me.profile.discordName; return ("discord=" + d).getBytes(StandardCharsets.UTF_8); }

    /** Today's name for a channel (old names map to new ones; case folded). */
    public static String canonical(String ch) {
        if (ch == null || ch.isEmpty()) return ch;
        String c = ch.toLowerCase(Locale.ROOT);
        return OLD_NAMES.getOrDefault(c, c.startsWith("@") ? ch : c);
    }

    /** Reads {@code bootstrap: ["host:port", ...]} from data/marshintine_network.rbis (for MarshLauncher, which has no RBIScript host). */
    public static List<InetSocketAddress> bootstrapFrom(String rbis) {
        List<InetSocketAddress> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("bootstrap\\s*:\\s*\\[([^\\]]*)]").matcher(rbis == null ? "" : rbis);
        if (!m.find()) return out;
        java.util.regex.Matcher a = java.util.regex.Pattern.compile("\"([^\"]+):(\\d{1,5})\"").matcher(m.group(1));
        while (a.find()) { try { InetSocketAddress s = new InetSocketAddress(a.group(1), Integer.parseInt(a.group(2))); if (!s.isUnresolved()) out.add(s); } catch (RuntimeException ignored) { } }
        return out;
    }

    // ------------------------------------------------------------------------------------------
    // Encoding
    // ------------------------------------------------------------------------------------------

    byte[] encode(Packet p, boolean withSig) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(b);
        o.writeInt(MAGIC); o.writeByte(1); o.writeByte(p.type.ordinal()); o.writeByte(p.ttl);
        o.write(p.id); o.writeLong(p.time);
        o.writeLong(p.from.getMostSignificantBits()); o.writeLong(p.from.getLeastSignificantBits());
        o.writeUTF(p.fromName); o.writeUTF(p.channel);
        UUID to = p.to == null ? new UUID(0, 0) : p.to;
        o.writeLong(to.getMostSignificantBits()); o.writeLong(to.getLeastSignificantBits());
        o.writeShort(p.body.length); o.write(p.body);
        o.writeShort(p.idKey.length); o.write(p.idKey);
        o.writeUTF(p.token);
        o.writeShort(p.x25519.length); o.write(p.x25519);
        if (withSig) { o.writeShort(p.sig.length); o.write(p.sig); }
        return b.toByteArray();
    }

    /** The signed part excludes the TTL (it changes as the packet is passed on). */
    byte[] signedBytes(Packet p) throws IOException { int ttl = p.ttl; p.ttl = 0; byte[] d = encode(p, false); p.ttl = ttl; return d; }

    static Packet decode(byte[] d) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(d));
        if (in.readInt() != MAGIC || in.readByte() != 1) throw new IOException("not a Marshintine chat packet");
        Packet p = new Packet();
        int t = in.readByte(); if (t < 0 || t >= Type.values().length) throw new IOException("bad type");
        p.type = Type.values()[t]; p.ttl = in.readByte();
        p.id = in.readNBytes(16); p.time = in.readLong();
        p.from = new UUID(in.readLong(), in.readLong());
        p.fromName = in.readUTF(); p.channel = in.readUTF();
        UUID to = new UUID(in.readLong(), in.readLong()); p.to = to.getMostSignificantBits() == 0 && to.getLeastSignificantBits() == 0 ? null : to;
        p.body = in.readNBytes(in.readUnsignedShort());
        p.idKey = in.readNBytes(in.readUnsignedShort());
        p.token = in.readUTF();
        p.x25519 = in.readNBytes(in.readUnsignedShort());
        p.sig = in.readNBytes(in.readUnsignedShort());
        return p;
    }

    // ------------------------------------------------------------------------------------------
    // Sending
    // ------------------------------------------------------------------------------------------

    /** Own-send limit: the same 3/s and 10/10s the peers apply to us. */
    boolean ownRateOk() {
        long now = System.currentTimeMillis();
        while (!ownSends.isEmpty() && now - ownSends.peekFirst() > 10_000) ownSends.pollFirst();
        int lastSecond = 0; for (long t : ownSends) if (now - t < 1000) lastSecond++;
        if (lastSecond >= 3 || ownSends.size() >= 10) return false;
        ownSends.addLast(now); return true;
    }

    synchronized Packet send(Type type, String channel, UUID to, byte[] body) {
        if (mode == Mode.OFFLINE || net == null) return null;
        Packet p = new Packet();
        p.type = type; p.ttl = TTL; p.id = new byte[16]; rng.nextBytes(p.id); p.time = System.currentTimeMillis();
        p.from = me.uuid(); p.fromName = me.username(); p.channel = channel == null ? "" : channel; p.to = to; p.body = body;
        p.idKey = me.profile.publicKey.getEncoded(); p.token = me.token; p.x25519 = x25519Public();
        try {
            p.sig = me.sign(signedBytes(p));
            byte[] d = encode(p, true);
            seen.put(MarshintineIdentity.hex(p.id), p.time);
            flood(d, null);
        } catch (IOException e) { return null; }
        return p;
    }

    void flood(byte[] d, InetSocketAddress except) {
        Transport t = net; if (t == null) return;
        t.multicast(d);
        for (InetSocketAddress a : addresses) if (!a.equals(except) && !a.equals(t.local())) t.send(a, d);
    }

    /** Sends a line to a channel (#highlands in the clear; #friends encrypted for each friend). */
    public boolean say(String channel, String text, boolean action) {
        if (text == null || text.isBlank()) return false;
        if (text.length() > 300) text = text.substring(0, 300);
        if (!ownRateOk()) { system("Slow down: 3 messages a second, 10 in 10 seconds."); return false; }
        String payload = (action ? "\u0001ACTION " : "") + text;
        channel = canonical(channel);
        if (FRIENDS.equals(channel)) {
            int n = 0;
            for (MarshintineFriends.Friend f : friends.friends.values()) {
                byte[] enc = encryptFor(f.x25519, payload.getBytes(StandardCharsets.UTF_8), f.uuid);
                if (enc != null && send(Type.MSG, FRIENDS, f.uuid, enc) != null) n++;
            }
            if (n == 0 && mode != Mode.OFFLINE) system("None of your friends can read #friends-only yet (they need to share a friend card).");
        } else if (send(Type.MSG, channel, null, payload.getBytes(StandardCharsets.UTF_8)) == null && mode == Mode.OFFLINE) {
            system("You are offline. Pick Friends-Only or Public in the chat settings."); return false;
        }
        add(new Line(System.currentTimeMillis(), channel, me.username(), text, action, true, false));
        return true;
    }

    /** A private message, end-to-end encrypted. */
    public boolean whisper(String name, String text) {
        Peer p = peerByName(name);
        byte[] key = p != null ? p.x25519 : null; UUID to = p != null ? p.uuid : null;
        MarshintineFriends.Friend f = friends.byName(name);
        if (key == null && f != null && !f.x25519.isEmpty()) { key = MarshintineIdentity.unb64(f.x25519); to = f.uuid; }
        if (key == null || to == null) { system("Nobody called " + name + " is around."); return false; }
        if (!ownRateOk()) { system("Slow down: 3 messages a second, 10 in 10 seconds."); return false; }
        byte[] enc = encryptFor(MarshintineIdentity.b64(key), text.getBytes(StandardCharsets.UTF_8), to);
        if (enc == null || send(Type.WHISPER, "", to, enc) == null) { system("Could not send (are you online?)"); return false; }
        add(new Line(System.currentTimeMillis(), "@" + (p != null ? p.name : f.name), me.username(), text, false, true, false));
        return true;
    }

    public void setStatus(String status, String realm, boolean joinable, String host, int port) {
        this.status = status; this.realmName = realm == null ? "" : realm; this.joinable = joinable; this.joinHost = host == null ? "" : host; this.joinPort = port;
        String body = status + "|" + this.realmName + "|" + (joinable ? 1 : 0) + "|" + this.joinHost + "|" + port + "|" + (me.profile.discordName == null ? "" : me.profile.discordName.replace("|", ""));
        send(Type.STATUS, LOBBY, null, body.getBytes(StandardCharsets.UTF_8));
    }

    public void ping() {
        send(Type.PING, "", null, new byte[0]);
        StringBuilder sb = new StringBuilder();
        for (InetSocketAddress a : addresses) { if (sb.length() > 900) break; sb.append(a.getHostString()).append(':').append(a.getPort()).append(','); }
        if (sb.length() > 0) send(Type.PEER_LIST, "", null, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------------------------------
    // Receiving
    // ------------------------------------------------------------------------------------------

    /** Handles one datagram. Returns the packet when it was accepted (for tests), else null. */
    public Packet receive(byte[] data, InetSocketAddress from) {
        if (mode == Mode.OFFLINE) return null;
        Packet p;
        try { p = decode(data); } catch (IOException e) { return null; }
        if (p.ttl < 0 || p.ttl > TTL) return null;                                  // nobody may start above the mesh TTL
        String key = MarshintineIdentity.hex(p.id);
        long now = System.currentTimeMillis();
        seen.entrySet().removeIf(e -> now - e.getValue() > DEDUP_MS);
        if (seen.containsKey(key)) return null;                                    // seen it already
        if (Math.abs(now - p.time) > DEDUP_MS) return null;                        // too old (or a replay)
        if (p.from.equals(me.uuid())) return null;
        if (!verifyPacket(p)) return null;                                         // forged: don't even remember its id
        if (seen.putIfAbsent(key, now) != null) return null;
        if (friends.isBlocked(p.from)) return null;
        boolean friend = friends.isFriend(p.from);
        if (mode == Mode.FRIENDS_ONLY && !friend) return null;
        if ((p.type == Type.MSG || p.type == Type.WHISPER) && !rateOk(p.from, now)) return null;   // chat lines only
        if (from != null && addresses.size() < MAX_ADDRESSES) addresses.add(from);
        if (!peers.containsKey(p.from) && peers.size() >= MAX_PEERS) evictOldestPeer();   // v0.1.31: identities are free to mint, memory is not
        Peer peer = peers.computeIfAbsent(p.from, u -> new Peer());
        peer.uuid = p.from; peer.name = p.fromName; peer.idKey = p.idKey; peer.x25519 = p.x25519; peer.lastSeen = now; if (from != null) peer.addr = from;
        // pass it on
        if (p.ttl > 1) {
            p.ttl--;
            try { flood(encode(p, true), from); } catch (IOException ignored) { }
        }
        String channel = canonical(p.channel);
        switch (p.type) {
            case JOIN -> { String b = p.text(); if (b.startsWith("discord=")) peer.discord = b.substring(8, Math.min(b.length(), 8 + 40)); for (Listener l : listeners) l.join(peer); add(new Line(now, LOBBY, p.fromName, p.fromName + " joined the mesh", false, false, true)); }
            case PART -> { add(new Line(now, LOBBY, p.fromName, p.fromName + " left", false, false, true)); peers.remove(p.from); }
            case MSG -> {
                String text;
                if (FRIENDS.equals(channel)) {
                    if (!me.uuid().equals(p.to)) return p;                          // someone else's copy
                    byte[] plain = decryptFrom(p.x25519, p.body, p.from, me.uuid()); if (plain == null) return null;
                    text = new String(plain, StandardCharsets.UTF_8);
                } else text = p.text();
                boolean act = text.startsWith("\u0001ACTION ");
                if (act) text = text.substring(8);
                add(new Line(now, channel, p.fromName, clean(text), act, false, false));
                fireScript("irc_message", p.fromName, channel, clean(text));
            }
            case WHISPER -> {
                if (!me.uuid().equals(p.to)) return p;
                byte[] plain = decryptFrom(p.x25519, p.body, p.from, me.uuid()); if (plain == null) return null;
                add(new Line(now, "@" + p.fromName, p.fromName, clean(new String(plain, StandardCharsets.UTF_8)), false, false, false));
            }
            case STATUS -> {
                String[] f = p.text().split("\\|", -1);
                if (f.length >= 6) peer.discord = cap(f[5], 40);
                if (f.length >= 5) { peer.status = cap(f[0], 64); peer.realm = cap(f[1], 64); peer.joinable = "1".equals(f[2]); peer.joinHost = cap(f[3], 255); try { peer.joinPort = Integer.parseInt(f[4]); } catch (NumberFormatException e) { peer.joinPort = 0; } if (peer.joinPort < 1 || peer.joinPort > 65535) { peer.joinPort = 0; peer.joinable = false; } }
            }
            case PEER_LIST -> {
                if (mode != Mode.PUBLIC && !friend) break;
                for (String s : p.text().split(",")) {
                    int c = s.lastIndexOf(':'); if (c <= 0 || addresses.size() > 256) continue;
                    try { InetSocketAddress a = new InetSocketAddress(s.substring(0, c), Integer.parseInt(s.substring(c + 1))); if (relayable(a)) addresses.add(a); } catch (RuntimeException ignored) { }   // v0.1.31: no reflection to odd places
                }
            }
            default -> { }
        }
        if (p.type == Type.JOIN) fireScript("irc_join", p.fromName, LOBBY, "");
        return p;
    }

    /** v0.1.31 audit limits. */
    static final int MAX_PEERS = 512, MAX_ADDRESSES = 512;

    /** A peer-list address we may send to: a resolved unicast address on an unprivileged port (never loopback or multicast). */
    static boolean relayable(InetSocketAddress a) {
        if (a == null || a.isUnresolved() || a.getPort() < 1024 || a.getPort() > 65535) return false;
        java.net.InetAddress ip = a.getAddress();
        return !(ip.isLoopbackAddress() || ip.isMulticastAddress() || ip.isAnyLocalAddress());
    }

    static String cap(String s, int n) { return s == null ? "" : s.length() <= n ? s : s.substring(0, n); }

    /** Drops the peer heard from longest ago (and its rate counter). */
    void evictOldestPeer() {
        UUID oldest = null; long t = Long.MAX_VALUE;
        for (Map.Entry<UUID, Peer> e : peers.entrySet()) if (e.getValue().lastSeen < t && !friends.isFriend(e.getKey())) { t = e.getValue().lastSeen; oldest = e.getKey(); }
        if (oldest != null) { peers.remove(oldest); rate.remove(oldest); }
    }

    /** Signature by the session key that the profile's token vouches for, and the UUID matches the profile key. */
    boolean verifyPacket(Packet p) {
        try {
            PublicKey idKey = MarshintineIdentity.publicKey(p.idKey);
            if (!MarshintineIdentity.uuidOf(idKey).equals(p.from)) return false;
            MarshintineIdentity.Profile prof = new MarshintineIdentity.Profile();
            prof.username = p.fromName; prof.publicKey = idKey;
            PublicKey sk = MarshintineIdentity.sessionKeyOf(p.token, prof, System.currentTimeMillis() / 1000);
            return MarshintineIdentity.verify(sk, signedBytes(p), p.sig);
        } catch (Exception e) { return false; }
    }

    boolean rateOk(UUID who, long now) {
        Deque<Long> q = rate.computeIfAbsent(who, u -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > 10_000) q.pollFirst();
            int sec = 0; for (long t : q) if (now - t < 1000) sec++;
            if (sec >= 3 || q.size() >= 10) return false;
            q.addLast(now); return true;
        }
    }

    // ------------------------------------------------------------------------------------------
    // End-to-end encryption
    // ------------------------------------------------------------------------------------------

    byte[] encryptFor(String theirX25519B64, byte[] plain, UUID to) {
        try {
            if (theirX25519B64 == null || theirX25519B64.isEmpty()) return null;
            byte[] key = shared(MarshintineFriends.x25519Public(MarshintineIdentity.unb64(theirX25519B64)), me.uuid(), to);
            byte[] iv = new byte[12]; rng.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            byte[] ct = c.doFinal(plain), out = new byte[12 + ct.length];
            System.arraycopy(iv, 0, out, 0, 12); System.arraycopy(ct, 0, out, 12, ct.length);
            return out;
        } catch (GeneralSecurityException | IllegalArgumentException e) { return null; }
    }

    byte[] decryptFrom(byte[] theirX25519, byte[] data, UUID from, UUID to) {
        try {
            byte[] key = shared(MarshintineFriends.x25519Public(theirX25519), from, to);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, Arrays.copyOf(data, 12)));
            return c.doFinal(Arrays.copyOfRange(data, 12, data.length));
        } catch (GeneralSecurityException | RuntimeException e) { return null; }
    }

    /** X25519 agreement, then HKDF-SHA256 bound to both UUIDs in sender-to-recipient order. */
    byte[] shared(PublicKey their, UUID from, UUID to) throws GeneralSecurityException {
        KeyAgreement ka = KeyAgreement.getInstance("X25519");
        ka.init(x25519.getPrivate()); ka.doPhase(their, true);
        byte[] ikm = ka.generateSecret();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("marshintine-irc-v1".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] prk = mac.doFinal(ikm);
        mac.init(new SecretKeySpec(prk, "HmacSHA256"));
        mac.update((from + ">" + to).getBytes(StandardCharsets.UTF_8)); mac.update((byte) 1);
        return Arrays.copyOf(mac.doFinal(), 32);
    }

    // ------------------------------------------------------------------------------------------
    // Lines, filter, helpers
    // ------------------------------------------------------------------------------------------

    static final String[] ROUGH = {"fuck", "shit", "cunt", "bitch", "bastard", "dick", "piss", "wanker", "twat", "slut"};

    /** The word filter: rude words become asterisks (whole words, any case). */
    public String clean(String s) {
        if (!filterWords || s == null) return s;
        String out = s;
        for (String w : ROUGH) out = out.replaceAll("(?i)\\b" + w + "\\w*", "*".repeat(w.length()));
        return out;
    }

    void add(Line l) {
        history.computeIfAbsent(l.channel, k -> new CopyOnWriteArrayList<>()).add(l);
        List<Line> h = history.get(l.channel);
        while (h.size() > 200) h.remove(0);
        if (!l.mine) unread.merge(l.channel, 1, Integer::sum);
        for (Listener x : listeners) x.line(l);
    }

    public void system(String text) { add(new Line(System.currentTimeMillis(), LOBBY, "*", text, false, false, true)); }

    public Peer peerByName(String name) {
        for (Peer p : peers.values()) if (p.name.equalsIgnoreCase(name) || (p.name + "#" + MarshintineIdentity.discriminator(p.uuid)).equalsIgnoreCase(name)) return p;
        return null;
    }

    void fireScript(String event, String from, String channel, String text) {
        try {
            Map<String, Object> d = new LinkedHashMap<>(); d.put("from", from); d.put("channel", channel); d.put("text", text);
            java.util.function.BiConsumer<String, Map<String, Object>> h = SCRIPT_EVENTS;
            if (h != null) h.accept(event, d);
        } catch (Throwable ignored) { }
    }

    /**
     * Slash commands: /me, /msg, /join, /who, /block, /unblock, /seed. Returns true when the line was a command.
     * {@code seed} is the current realm seed for /seed (it posts a clickable seed chip).
     */
    public boolean command(String channel, String line, long seed) {
        if (!line.startsWith("/")) return false;
        String[] w = line.trim().split("\\s+", 3);
        switch (w[0].toLowerCase(Locale.ROOT)) {
            case "/me" -> say(channel, line.length() > 4 ? line.substring(4) : "", true);
            case "/msg" -> { if (w.length < 3) system("Usage: /msg <name> <text>"); else whisper(w[1], w[2]); }
            case "/join" -> { if (w.length < 2) system("Usage: /join #channel"); else { String ch = canonical(w[1].startsWith("#") ? w[1] : "#" + w[1]); if (!ch.matches("#[a-z0-9_-]{1,32}")) system("Channel names are # and 1-32 letters, digits, - or _"); else { joined.add(ch); system("Joined " + ch); } } }
            case "/who" -> {
                StringBuilder sb = new StringBuilder("Here: ");
                for (Peer p : peers.values()) sb.append(p.display()).append(p.discord.isEmpty() ? "" : " [Discord: " + p.discord + "]").append(friends.isFriend(p.uuid) ? " (friend)" : "").append(p.joinable ? " [joinable]" : "").append(", ");
                system(peers.isEmpty() ? "Nobody else is around." : sb.substring(0, sb.length() - 2));
            }
            case "/block" -> { if (w.length < 2) system("Usage: /block <name>"); else { Peer p = peerByName(w[1]); MarshintineFriends.Friend f = friends.byName(w[1]); UUID u = p != null ? p.uuid : f != null ? f.uuid : null; if (u == null) system("Nobody called " + w[1]); else { friends.block(u, w[1]); system("Blocked " + w[1] + ". You won't see their messages."); } } }
            case "/unblock" -> {
                if (w.length < 2) { system("Usage: /unblock <name>"); break; }
                UUID found = null; for (Map.Entry<UUID, String> e : friends.blocked.entrySet()) if (e.getValue().equalsIgnoreCase(w[1])) found = e.getKey();
                if (found == null) system(w[1] + " is not blocked."); else { friends.unblock(found); system("Unblocked " + w[1]); }
            }
            case "/seed" -> say(channel, w.length > 1 ? "[Seed: " + w[1].replaceAll("[^0-9-]", "") + "]" : "[Seed: " + seed + "]", false);
            case "/card" -> { if (myCard == null || myCard.isBlank()) system("No friend card to share."); else say(channel, "[Friend Card: " + myCard + "]", false); }
            default -> system("Commands: /me /msg /join /who /block /unblock /seed /card");
        }
        return true;
    }

    /** This profile's friend card, for /card (the game and the launcher fill it in). */
    public volatile String myCard;

    /** Chips found in a line: {@code [Seed: 123]} (or the older {@code [seed:123]}) and friend cards ({@code [Friend Card: MRSHCARD1:...]} or bare). Each is {kind, value}. */
    public static List<String[]> chips(String text) {
        List<String[]> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)\\[seed:\\s*(-?\\d+)]").matcher(text);
        while (m.find()) out.add(new String[]{"seed", m.group(1)});
        m = java.util.regex.Pattern.compile("MRSHCARD1:[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+").matcher(text);
        while (m.find()) out.add(new String[]{"card", m.group()});
        return out;
    }

    // ------------------------------------------------------------------------------------------
    // UDP transport (LAN multicast + unicast to known peers)
    // ------------------------------------------------------------------------------------------

    static final class Udp implements Transport {
        final MulticastSocket socket;
        final InetSocketAddress group = new InetSocketAddress(GROUP, PORT);
        volatile boolean open = true;
        Udp(MarshintineIrcMesh mesh) throws IOException {
            MulticastSocket s;
            try { s = new MulticastSocket(PORT); } catch (IOException e) { s = new MulticastSocket(0); }   // another copy of the game has the port
            socket = s;
            socket.setTimeToLive(1);
            try { socket.joinGroup(group, null); } catch (IOException | RuntimeException ignored) { }   // no multicast route: unicast still works
            Thread t = new Thread(() -> {
                byte[] buf = new byte[4096];
                while (open) {
                    try {
                        DatagramPacket dp = new DatagramPacket(buf, buf.length);
                        socket.receive(dp);
                        mesh.receive(Arrays.copyOf(dp.getData(), dp.getLength()), (InetSocketAddress) dp.getSocketAddress());
                    } catch (IOException e) { if (!open) return; }
                }
            }, "marshintine-irc");
            t.setDaemon(true); t.start();
        }
        public void send(InetSocketAddress to, byte[] d) { try { socket.send(new DatagramPacket(d, d.length, to)); } catch (IOException | RuntimeException ignored) { } }
        public void multicast(byte[] d) { send(group, d); }
        public InetSocketAddress local() { return new InetSocketAddress("0.0.0.0", socket.getLocalPort()); }
        public void close() { open = false; socket.close(); }
    }

    /**
     * Asks a STUN server (RFC 5389 binding request) for our public address, for Public mode behind NAT.
     * Returns null when there is no answer within the timeout.
     */
    public static InetSocketAddress stun(String host, int port, int timeoutMs) {
        try (DatagramSocket s = new DatagramSocket()) {
            s.setSoTimeout(timeoutMs);
            byte[] req = new byte[20];
            req[0] = 0; req[1] = 1;                                  // binding request, length 0
            req[4] = 0x21; req[5] = 0x12; req[6] = (byte) 0xA4; req[7] = 0x42;   // magic cookie
            byte[] tid = new byte[12]; new SecureRandom().nextBytes(tid); System.arraycopy(tid, 0, req, 8, 12);
            s.send(new DatagramPacket(req, req.length, new InetSocketAddress(host, port)));
            byte[] buf = new byte[512]; DatagramPacket dp = new DatagramPacket(buf, buf.length); s.receive(dp);
            return parseStun(Arrays.copyOf(buf, dp.getLength()));
        } catch (IOException | RuntimeException e) { return null; }
    }

    static InetSocketAddress parseStun(byte[] r) throws UnknownHostException {
        int i = 20;
        while (i + 4 <= r.length) {
            int type = ((r[i] & 0xFF) << 8) | (r[i + 1] & 0xFF), len = ((r[i + 2] & 0xFF) << 8) | (r[i + 3] & 0xFF);
            if ((type == 0x0020 || type == 0x0001) && len >= 8 && r[i + 5] == 1) {   // (XOR-)MAPPED-ADDRESS, IPv4
                int port = ((r[i + 6] & 0xFF) << 8) | (r[i + 7] & 0xFF);
                byte[] a = Arrays.copyOfRange(r, i + 8, i + 12);
                if (type == 0x0020) { port ^= 0x2112; a[0] ^= 0x21; a[1] ^= 0x12; a[2] ^= (byte) 0xA4; a[3] ^= 0x42; }
                return new InetSocketAddress(InetAddress.getByAddress(a), port);
            }
            i += 4 + ((len + 3) & ~3);
        }
        return null;
    }
}
