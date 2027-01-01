package xyz.etworks.marshintine;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

/**
 * Alpha v0.1.8 co-op over LAN or with friends (TCP, default port 48320). One player hosts their realm; up to 8
 * others join. The host's world is the real one: guests see the same seed straight away and the host streams the
 * chunk sections they need (so every change the host's world holds appears), then relays every block and state
 * change, Marshdust included, the time and weather, every player's position (avatars with name tags), the creatures
 * near them and chat.
 *
 * <p><b>Joining</b>: HELLO (profile key, launcher session token, SHA-256 of the data folder and mods) → CHALLENGE (a
 * fresh 32-byte nonce) → ANSWER (signed by the session key the token vouches for) → WELCOME or REJECT. A host lets in
 * friends (their permission decides visitor / builder / admin), or anyone on the LAN when it is opened to the LAN;
 * banned players never. Guests' inventories and positions are kept by the host in {@code players/<uuid>.dat}.
 *
 * <p><b>Host commands</b>: /list, /kick name, /ban name, /tp name [to name].
 */
public final class MarshintineCoop {
    public static final int PORT = 48320, MAX_GUESTS = 8, VERSION = 4;   // 4: v0.1.175 (1024 sections a chunk: the Taller World); 3: v0.1.170 (block ids are shorts: flattened blocks); 2: v0.1.20 (ping, player list, whispers, whitelist)
    /** A link that has been silent this long is dropped (the host sends time and poses several times a second). */
    public static final int TIMEOUT_MS = 30_000;

    // message types
    static final int HELLO = 1, CHALLENGE = 2, ANSWER = 3, WELCOME = 4, REJECT = 5, CHUNK_REQ = 6, CHUNK = 7, BLOCK = 8,
            BLOCK_REQ = 9, POSE = 10, TIME = 11, CHAT = 12, ENTITIES = 13, STATE = 14, LEAVE = 15, KICKED = 16,
            KV = 17,   // v0.1.13: shared records (container contents, item frames, racks, armor stands): namespace, key, ints (or none = removed)
            PING = 18, PONG = 19, ROSTER = 20, WHISPER = 21;   // v0.1.20: round-trip time, the player list with pings, private messages

    /** What the host and guests need from the running game (the real game and the loopback tests both fill it). */
    public interface Game {
        String realmName();
        long seed();
        String dataHash();
        InfiniteChunkWorld world();
        float worldTime();
        String weather();
        /** Applies time and weather from the host (guests). */
        default void setTimeWeather(float t, String w) { }
        default void chat(String line) { }
        /** Creatures to show guests: {kind, x, y, z, yaw}. */
        default List<double[]> entities() { return List.of(); }
        default void showEntities(List<double[]> e) { }
        /** A guest's saved state (inventory etc.) as bytes, or null. */
        default byte[] loadGuest(UUID u) { return null; }
        default void saveGuest(UUID u, byte[] state) { }
        default void teleport(double x, double y, double z) { }
        /** v0.1.13: applies a shared record from another player (value null = removed). Runs on the main thread. */
        default void applyKv(String ns, String key, int[] value) { }
        /** v0.1.13: every shared record, sent to a guest when it joins: {ns, key} -> value. */
        default Map<String[], int[]> allKv() { return Map.of(); }
        /** v0.1.167 (dedicated server plugins): may this player set this block? false sends them the old block back. Main thread. */
        default boolean allowBlock(UUID who, int x, int y, int z, int id, int meta) { return true; }
        /** v0.1.253: another player cleared (x, y, z) to air where oldId stood: let go of what this player kept there
         *  (a rack's, pot's or jar's contents are each player's own). Main thread, while applying the change. */
        default void remoteCleared(int x, int y, int z, int oldId, int oldMeta) { }
        /** v0.1.167: may this chat line go out? Main thread. */
        default boolean allowChat(UUID who, String line) { return true; }
        /** v0.1.167: a /command a guest sent to a dedicated server; the reply, or null for an unknown command. Main thread. */
        default String playerCommand(UUID who, String line) { return null; }
    }

    /** Another player in the session (host side: a guest; guest side: anyone else, host included). */
    public static final class Remote {
        public UUID uuid; public String name = ""; public double x, y, z; public float yaw, pitch; public MarshintineFriends.Permission perm = MarshintineFriends.Permission.VISITOR;
        public long lastPose;
        /** v0.1.35: chat flood guard: start of the current window and lines sent in it. */
        long chatWindowMs; int chatInWindow; boolean chatWarned;
        /** v0.1.20: last measured round trip in ms (-1 = not yet). */
        public volatile int ping = -1;
        Conn conn;
    }

    final Game game;
    final MarshintineSession me;
    final MarshintineFriends friends;
    public final Map<UUID, Remote> players = new ConcurrentHashMap<>();
    public final Set<UUID> banned = ConcurrentHashMap.newKeySet();
    /** v0.1.20: banned players by name, so /pardon can find them after they have gone. */
    public final Map<String, UUID> bannedNames = new ConcurrentHashMap<>();
    /** v0.1.20: when on, only whitelisted players (and the host's friends) may join; names are matched case-blind. */
    public volatile boolean whitelistOn;
    /** v0.1.33: how many guests may be in the realm at once (the server's max_players). */
    public volatile int maxGuests = MAX_GUESTS;
    public final Set<String> whitelist = ConcurrentHashMap.newKeySet();
    /** v0.1.20: guest side: everyone in the realm and their ping, from the host's ROSTER. */
    public volatile List<String[]> roster = List.of();
    long lastRosterMs;
    public volatile boolean openToLan;
    /** Dedicated server (no player of its own): the host is not shown to guests as a player. */
    public volatile boolean headless;
    /** v0.1.167: flood protection for hosting (the dedicated server installs one that logs to its console). */
    public volatile MarshintineFloodGuard guard = new MarshintineFloodGuard();
    ServerSocket server;
    Conn hostConn;              // guest side: the connection to the host
    public volatile String lastReject;
    public volatile boolean welcomed;
    public MarshintineFriends.Permission myPerm;
    /** Guest side: chunks received from the host (for tests and the "loading" overlay). */
    public final Set<Long> chunksReceived = ConcurrentHashMap.newKeySet();
    final ConcurrentLinkedQueue<Runnable> mainThread = new ConcurrentLinkedQueue<>();
    volatile boolean applyingRemote;

    public MarshintineCoop(Game game, MarshintineSession me, MarshintineFriends friends) { this.game = game; this.me = me; this.friends = friends == null ? new MarshintineFriends() : friends; }

    public boolean hosting() { return server != null && !server.isClosed(); }
    public boolean connected() { return hostConn != null && !hostConn.closed; }

    // ------------------------------------------------------------------------------------------
    // Framing
    // ------------------------------------------------------------------------------------------

    final class Conn {
        final Socket s; final DataInputStream in; final DataOutputStream out; volatile boolean closed; Remote who; Thread reader; String ip; boolean handshaking = true;
        /** v0.1.167: the flood guard's message budget (host side), and whether this link counts as a player from its address. */
        MarshintineFloodGuard.Budget budget; boolean counted;
        Conn(Socket s) throws IOException { this.s = s; s.setTcpNoDelay(true); in = new DataInputStream(new BufferedInputStream(s.getInputStream())); out = new DataOutputStream(new BufferedOutputStream(s.getOutputStream())); }
        synchronized void send(int type, byte[] payload) {
            if (closed) return;
            try { out.writeInt(payload.length + 1); out.writeByte(type); out.write(payload); out.flush(); } catch (IOException e) { close(); }
        }
        byte[] read(int[] type) throws IOException {
            int len = in.readInt();
            if (len < 1 || len > 4 << 20) throw new IOException("bad frame");
            if (budget != null && !budget.take(len)) throw new IOException("flood");   // v0.1.167
            type[0] = in.readUnsignedByte();
            return in.readNBytes(len - 1);
        }
        void close() { closed = true; try { s.close(); } catch (IOException ignored) { } }
    }

    static byte[] bytes(IOConsumer w) { try { ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(b); w.accept(o); return b.toByteArray(); } catch (IOException e) { throw new UncheckedIOException(e); } }
    interface IOConsumer { void accept(DataOutputStream o) throws IOException; }
    static DataInputStream in(byte[] d) { return new DataInputStream(new ByteArrayInputStream(d)); }

    // ------------------------------------------------------------------------------------------
    // Hosting
    // ------------------------------------------------------------------------------------------

    public void host(int port) throws IOException {
        server = new ServerSocket();
        server.setReuseAddress(true);
        server.bind(new InetSocketAddress(port));
        game.world().changeListener = (x, y, z, id, meta) -> { if (!applyingRemote) broadcast(BLOCK, blockMsg(x, y, z, id, meta), null); };
        Thread t = new Thread(() -> {
            while (hosting()) {
                try {
                    Socket s = server.accept();
                    // v0.1.35: a cap on links still in the handshake, overall and per address, so a flood of idle
                    // connections can't use up threads or lock real players out (each waits up to 15 s)
                    String ip = s.getInetAddress() == null ? "?" : s.getInetAddress().getHostAddress();
                    if (!guard.allowConnect(ip) || !admitHandshake(ip)) { try { s.close(); } catch (IOException ignored) { } continue; }   // v0.1.167 flood guard first
                    Conn c = new Conn(s); c.ip = ip; c.budget = guard.budget(ip);
                    Thread r = new Thread(() -> serveGuest(c), "coop-guest"); r.setDaemon(true); c.reader = r; r.start();
                }
                catch (IOException e) { if (!hosting()) return; }
            }
        }, "coop-accept");
        t.setDaemon(true); t.start();
    }

    public int port() { return server == null ? 0 : server.getLocalPort(); }

    public void stopHosting() {
        try { if (server != null) server.close(); } catch (IOException ignored) { }
        for (Remote r : players.values()) if (r.conn != null) { r.conn.send(KICKED, utf("The host closed the realm")); r.conn.close(); }   // audit: was raw bytes, which the guest could not read as a message
        MarshintineMultiplayer.stopBeacon();
        players.clear();
        if (game.world().changeListener != null) game.world().changeListener = null;
    }

    void serveGuest(Conn c) {
        int[] type = new int[1];
        try {
            c.s.setSoTimeout(15_000);
            byte[] hello = c.read(type);
            if (type[0] != HELLO) { reject(c, "expected HELLO"); return; }
            DataInputStream h = in(hello);
            int ver = h.readInt();
            UUID uuid = UUID.fromString(h.readUTF()); String name = h.readUTF();
            if (!MarshintineIdentity.validName(name)) { reject(c, "that player name isn't allowed (3 to 16 letters, digits or _)"); return; }   // v0.1.35: names reach chat, the log and the panel
            byte[] idKey = h.readNBytes(h.readUnsignedShort()); String token = h.readUTF(); String hash = h.readUTF();
            if (ver != VERSION) { reject(c, "different game version (host protocol " + VERSION + ", yours " + ver + "): update to the same Marshintine version"); return; }
            PublicKey pk = MarshintineIdentity.publicKey(idKey);
            if (!MarshintineIdentity.uuidOf(pk).equals(uuid)) { reject(c, "profile key does not match its UUID"); return; }
            MarshintineIdentity.Profile prof = new MarshintineIdentity.Profile(); prof.username = name; prof.publicKey = pk;
            PublicKey sessionKey = MarshintineIdentity.sessionKeyOf(token, prof, System.currentTimeMillis() / 1000);
            MarshintineIdentity.Challenge ch = new MarshintineIdentity.Challenge("coop|" + game.realmName());
            c.send(CHALLENGE, bytes(o -> { o.write(ch.nonce); o.writeUTF(ch.context); }));
            byte[] ans = c.read(type);
            if (type[0] != ANSWER) { reject(c, "expected ANSWER"); return; }
            if (System.currentTimeMillis() - ch.issuedMs > 30_000 || !MarshintineIdentity.verify(sessionKey, MarshintineIdentity.Challenge.payload(ch.context, ch.nonce, uuid), ans)) { reject(c, "identity check failed"); return; }
            if (!hash.equals(game.dataHash())) { reject(c, "your data folder or mods differ from the host's (" + hash.substring(0, Math.min(8, hash.length())) + " vs " + game.dataHash().substring(0, 8) + ")"); return; }
            if (banned.contains(uuid)) { reject(c, "you are banned from this realm"); return; }
            if (whitelistOn && !whitelist.contains(name.toLowerCase(Locale.ROOT)) && !whitelist.contains(uuid.toString()) && friends.permission(uuid, me.uuid()) == null) { reject(c, "you are not on this realm's whitelist"); return; }
            MarshintineFriends.Permission perm = friends.permission(uuid, me.uuid());
            if (perm == null) { if (openToLan) perm = MarshintineFriends.Permission.VISITOR; else { reject(c, "this realm is for the host's friends"); return; } }
            if (full(uuid)) { reject(c, "the realm is full"); return; }
            if (!guard.allowPlayer(c.ip)) { reject(c, "too many players from your network are here already"); return; }   // v0.1.167
            c.counted = true;
            Remote r = new Remote(); r.uuid = uuid; r.name = name; r.perm = perm; r.conn = c;
            byte[] saved = game.loadGuest(uuid);
            final MarshintineFriends.Permission fp = perm;
            byte[] welcome = bytes(o -> { o.writeUTF(game.realmName()); o.writeLong(game.seed()); o.writeFloat(game.worldTime()); o.writeUTF(game.weather()); o.writeUTF(fp.name());
                o.writeUTF(headless ? new UUID(0, 0).toString() : me.uuid().toString()); o.writeUTF(headless ? "" : me.username());   /* a dedicated server is nobody's avatar */ o.writeInt(saved == null ? -1 : saved.length); if (saved != null) o.write(saved); });
            // The tick thread writes to everyone in players: hold this link until WELCOME is out, or a pose or ping can overtake it and the guest gives up.
            boolean in; Remote old = null;
            synchronized (c) {
                synchronized (admit) { in = !full(uuid); if (in) { c.who = r; old = players.put(uuid, r); } }   // two joins at once can't both take the last place
                if (in) c.send(WELCOME, welcome);
            }
            if (!in) { reject(c, "the realm is full"); return; }
            if (old != null && old.conn != null) old.conn.close();
            c.s.setSoTimeout(TIMEOUT_MS);   // v0.1.20: a silent guest is dropped instead of hanging forever
            endHandshake(c);
            game.chat(name + " joined the realm");
            broadcast(CHAT, utf("* " + name + " joined"), c);
            for (Map.Entry<String[], int[]> e : game.allKv().entrySet()) c.send(KV, kvMsg(e.getKey()[0], e.getKey()[1], e.getValue()));   // v0.1.13
            while (!c.closed) {
                byte[] d = c.read(type);
                handleAtHost(r, type[0], d);
            }
        } catch (Exception e) {
            if (c.who != null) { players.remove(c.who.uuid, c.who); if (!players.containsKey(c.who.uuid)) { /* else they are already back on a new link */ game.chat(c.who.name + " left the realm"); broadcast(LEAVE, utf(c.who.uuid.toString()), c); } }
            c.close();
        } finally { endHandshake(c); if (c.counted) { c.counted = false; guard.playerLeft(c.ip); } }
    }

    /** v0.1.35: links still in the handshake, overall and per address. */
    public static final int MAX_HANDSHAKES = 32, MAX_HANDSHAKES_PER_IP = 4;
    private final Map<String, Integer> handshakesByIp = new HashMap<>();
    private int handshakes;

    synchronized boolean admitHandshake(String ip) {
        int mine = handshakesByIp.getOrDefault(ip, 0);
        if (handshakes >= MAX_HANDSHAKES || mine >= MAX_HANDSHAKES_PER_IP) return false;
        handshakes++; handshakesByIp.put(ip, mine + 1);
        return true;
    }

    synchronized void endHandshake(Conn c) {
        if (!c.handshaking || c.ip == null) return;
        c.handshaking = false;
        handshakes = Math.max(0, handshakes - 1);
        int left = handshakesByIp.getOrDefault(c.ip, 1) - 1;
        if (left <= 0) handshakesByIp.remove(c.ip); else handshakesByIp.put(c.ip, left);
    }

    /** v0.1.35: chat text without control characters (a newline or terminal escape would forge lines in the server log and panel). */
    static String clean(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int k = 0; k < s.length(); k++) { char ch = s.charAt(k); if (ch == 1 && k == 0) b.append(ch); else if (ch >= 0x20 && ch != 0x7F && !(ch >= 0x80 && ch < 0xA0) && ch != '\u2028' && ch != '\u2029') b.append(ch); }
        return b.toString();
    }

    /** v0.1.35: at most CHAT_BURST lines per CHAT_WINDOW_MS from one player; the rest are dropped with one notice. */
    static final int CHAT_BURST = 8; static final long CHAT_WINDOW_MS = 4000;
    boolean chatAllowed(Remote r) {
        long now = System.currentTimeMillis();
        if (now - r.chatWindowMs > CHAT_WINDOW_MS) { r.chatWindowMs = now; r.chatInWindow = 0; r.chatWarned = false; }
        if (++r.chatInWindow <= CHAT_BURST) return true;
        if (!r.chatWarned) { r.chatWarned = true; if (r.conn != null) r.conn.send(CHAT, utf("* Slow down - some of your messages weren't sent")); }
        return false;
    }

    private final Object admit = new Object();
    /** No place left for this player. Someone coming back (their old link may still be timing out) keeps their own place. */
    boolean full(UUID u) { return !players.containsKey(u) && players.size() >= maxGuests; }

    void reject(Conn c, String why) { c.send(REJECT, utf(why)); c.close(); }

    void handleAtHost(Remote r, int type, byte[] d) throws IOException {
        DataInputStream i = in(d);
        switch (type) {
            case CHUNK_REQ -> {
                int cx = i.readInt(), cz = i.readInt();
                if (Math.abs(cx - Math.floorDiv((int) Math.floor(r.x), 16)) > 32 || Math.abs(cz - Math.floorDiv((int) Math.floor(r.z), 16)) > 32) return;   // v0.1.17: only near the player
                mainThread.add(() -> r.conn.send(CHUNK, chunkMsg(game.world().getOrCreateChunk(cx, cz))));
            }
            case KV -> {   // v0.1.13: a guest changed a shared record; visitors may look but not change things
                if (r.perm == MarshintineFriends.Permission.VISITOR) { r.conn.send(CHAT, utf("* Visitors can't change this realm")); return; }
                String ns = i.readUTF(), key = i.readUTF(); int[] v = readKvValue(i);
                if ("gen".equals(ns) || "rule".equals(ns)) return;   // v0.1.14: only the host says which terrain the realm uses (v0.1.34: and its rules)
                mainThread.add(() -> { applyingRemote = true; try { game.applyKv(ns, key, v); } finally { applyingRemote = false; } });
                broadcast(KV, kvMsg(ns, key, v), r.conn);
            }
            case BLOCK_REQ -> {
                int x = i.readInt(), y = i.readInt(), z = i.readInt(), id = i.readUnsignedShort(), meta = i.readUnsignedByte();
                if (y < InfiniteChunkWorld.MIN_Y || y >= InfiniteChunkWorld.MAX_Y || Math.abs((long) x - (long) r.x) > 4096 || Math.abs((long) z - (long) r.z) > 4096) return;   // v0.1.17: out of the world or far from the player
                if (r.perm == MarshintineFriends.Permission.VISITOR) { r.conn.send(CHAT, utf("* Visitors can't change this realm")); r.conn.send(BLOCK, blockMsg(x, y, z, game.world().getBlockIdIfLoaded(x, y, z), game.world().getMeta(x, y, z))); return; }
                mainThread.add(() -> {   // v0.1.167: plugins may refuse the change
                    if (!game.allowBlock(r.uuid, x, y, z, id, meta)) { r.conn.send(BLOCK, blockMsg(x, y, z, game.world().getBlockIdIfLoaded(x, y, z), game.world().getMeta(x, y, z))); return; }
                    int was = game.world().getBlockIdIfLoaded(x, y, z), wasMeta = game.world().getMeta(x, y, z);   /* v0.1.253 */
                    game.world().setBlock(x, y, z, id, meta);
                    if (id == 0 && was > 0) game.remoteCleared(x, y, z, was, wasMeta);   /* v0.1.253 a guest broke it: the host's share of what was kept there comes out */
                });
            }
            case POSE -> {
                double x = i.readDouble(), y = i.readDouble(), z = i.readDouble(); float yw = i.readFloat(), pt = i.readFloat();
                if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Float.isFinite(yw) || !Float.isFinite(pt)) return;   // v0.1.17
                r.x = x; r.y = y; r.z = z; r.yaw = yw; r.pitch = pt; r.lastPose = System.currentTimeMillis();
            }
            case CHAT -> {
                String line = clean(i.readUTF());
                if (line.length() > 256) line = line.substring(0, 256);
                if (line.isBlank() || !chatAllowed(r)) return;   // v0.1.35
                if (headless && line.startsWith("/")) {   // v0.1.167: a command for the dedicated server (its plugins)
                    final String cmd = line;
                    mainThread.add(() -> { String rep = game.playerCommand(r.uuid, cmd); r.conn.send(CHAT, utf(rep == null ? "* Unknown command: " + cmd.split("\\s+")[0] : rep.isEmpty() ? "* Done" : rep)); });
                    return;
                }
                String full = line.startsWith("\u0001ME ") ? "* " + r.name + " " + line.substring(4) : "<" + r.name + "> " + line;   // v0.1.20 /me, deaths, advancements
                final String said = line;
                mainThread.add(() -> { if (!game.allowChat(r.uuid, said)) return; game.chat(full); broadcast(CHAT, utf(full), null); });
            }
            case STATE -> { int sl = i.readInt(); if (sl < 0 || sl > d.length) throw new IOException("bad state size"); byte[] st = i.readNBytes(sl); if (st.length == sl) game.saveGuest(r.uuid, st); }   // audit: a negative size threw an unchecked exception
            case LEAVE -> r.conn.close();
            case PONG -> { long sent = i.readLong(); long rtt = System.currentTimeMillis() - sent; if (rtt >= 0 && rtt < 60_000) r.ping = (int) rtt; }
            case PING -> r.conn.send(PONG, bytes(o -> o.writeLong(i.readLong())));
            case WHISPER -> {   // a guest's private message to someone (the host included)
                String to = clean(i.readUTF()), text = clean(i.readUTF());
                if (text.length() > 256) text = text.substring(0, 256);
                if (to.length() > 16) to = to.substring(0, 16);
                if (text.isBlank() || !chatAllowed(r)) return;   // v0.1.35
                String line = "[" + r.name + " -> " + to + "] " + text;
                Remote t = byName(to);
                if (t != null) { t.conn.send(CHAT, utf(line)); r.conn.send(CHAT, utf(line)); }
                else if (!headless && to.equalsIgnoreCase(me.username())) { game.chat(line); r.conn.send(CHAT, utf(line)); }
                else r.conn.send(CHAT, utf("* Nobody called " + to + " is here"));
            }
            default -> { }
        }
    }

    /** Host tick: poses of everyone (host included), time and weather, creatures; runs queued work. */
    public void hostTick(double hx, double hy, double hz, float hyaw, float hpitch, boolean sendTime) {
        for (Runnable q; (q = mainThread.poll()) != null; ) q.run();
        if (!hosting()) return;
        List<Remote> all = new ArrayList<>(players.values());
        Remote host = new Remote(); host.uuid = me.uuid(); host.name = me.username(); host.x = hx; host.y = hy; host.z = hz; host.yaw = hyaw; host.pitch = hpitch;
        if (!headless) all.add(host);
        for (Remote to : players.values()) for (Remote r : all) if (!r.uuid.equals(to.uuid)) to.conn.send(POSE, poseMsg(r));
        if (sendTime) {
            byte[] t = bytes(o -> { o.writeFloat(game.worldTime()); o.writeUTF(game.weather()); });
            List<double[]> ents = game.entities();
            byte[] e = bytes(o -> { o.writeInt(Math.min(ents.size(), 256)); for (int k = 0; k < Math.min(ents.size(), 256); k++) for (int j = 0; j < 5; j++) o.writeFloat((float) ents.get(k)[j]); });
            for (Remote r : players.values()) { r.conn.send(TIME, t); r.conn.send(ENTITIES, e); }
        }
        long now = System.currentTimeMillis();
        if (now - lastRosterMs >= 2000) {   // v0.1.20: ping everyone and send the player list (Tab)
            lastRosterMs = now;
            byte[] ping = bytes(o -> o.writeLong(now));
            List<String[]> list = rosterNow();
            byte[] ro = bytes(o -> { o.writeInt(list.size()); for (String[] p : list) { o.writeUTF(p[0]); o.writeUTF(p[1]); } });
            for (Remote r : players.values()) { r.conn.send(PING, ping); r.conn.send(ROSTER, ro); }
        }
    }

    /** v0.1.13: shares a changed record (value null = removed): the host tells every guest, a guest asks the host. */
    public void sendKv(String ns, String key, int[] value) {
        if (applyingRemote) return;
        byte[] m = kvMsg(ns, key, value);
        if (hosting()) broadcast(KV, m, null);
        else if (connected()) hostConn.send(KV, m);
    }

    static byte[] kvMsg(String ns, String key, int[] v) {
        return bytes(o -> { o.writeUTF(ns); o.writeUTF(key); o.writeInt(v == null ? -1 : v.length); if (v != null) for (int x : v) o.writeInt(x); });
    }

    static int[] readKvValue(DataInputStream i) throws IOException {
        int n = i.readInt();
        if (n < 0) return null;
        if (n > 4096) throw new IOException("record too large");
        int[] v = new int[n];
        for (int k = 0; k < n; k++) v[k] = i.readInt();
        return v;
    }

    void broadcast(int type, byte[] d, Conn except) { for (Remote r : players.values()) if (r.conn != except) r.conn.send(type, d); }

    static byte[] utf(String s) { return bytes(o -> o.writeUTF(s)); }

    /** v0.1.33: a chat line to one player only (the server's welcome message). */
    public void tell(UUID who, String text) { Remote r = players.get(who); if (r != null && r.conn != null) r.conn.send(CHAT, utf(text)); }
    static byte[] blockMsg(int x, int y, int z, int id, int meta) { return bytes(o -> { o.writeInt(x); o.writeInt(y); o.writeInt(z); o.writeShort(id); o.writeByte(meta); }); }   // v0.1.170 ids are shorts
    static byte[] poseMsg(Remote r) { return bytes(o -> { o.writeUTF(r.uuid.toString()); o.writeUTF(r.name); o.writeDouble(r.x); o.writeDouble(r.y); o.writeDouble(r.z); o.writeFloat(r.yaw); o.writeFloat(r.pitch); }); }

    /** A chunk's non-empty sections (ids and states), deflated. */
    static byte[] chunkMsg(InfiniteChunkWorld.Chunk c) {
        return bytes(o -> {
            o.writeInt(c.cx); o.writeInt(c.cz);
            ByteArrayOutputStream raw = new ByteArrayOutputStream(); DataOutputStream r = new DataOutputStream(raw);
            int n = 0; for (byte[] s : c.sections) if (s != null) n++;
            r.writeShort(n);
            for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) {
                if (c.sections[s] == null) continue;
                r.writeShort(s); r.write(c.sections[s]);
                byte[] m = c.meta == null ? null : c.meta[s];
                r.writeBoolean(m != null); if (m != null) r.write(m);
            }
            int ne = 0; if (c.ext != null) for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) if (c.ext[s] != null && c.sections[s] != null) ne++;   // v0.1.170 flattened ids
            r.writeShort(ne);
            if (c.ext != null) for (int s = 0; s < InfiniteChunkWorld.SECTIONS; s++) if (c.ext[s] != null && c.sections[s] != null) { r.writeShort(s); for (short e : c.ext[s]) r.writeShort(e); }
            r.flush();
            Deflater d = new Deflater(Deflater.BEST_SPEED); d.setInput(raw.toByteArray()); d.finish();
            byte[] buf = new byte[raw.size() + 64]; int len = d.deflate(buf); d.end();
            o.writeInt(raw.size()); o.writeInt(len); o.write(buf, 0, len);
        });
    }

    // ------------------------------------------------------------------------------------------
    // Kick, ban, list, tp (host)
    // ------------------------------------------------------------------------------------------

    public String command(String line, double[] hostPos) {
        String[] w = line.trim().split("\\s+");
        Remote r = w.length > 1 ? byName(w[1]) : null;
        switch (w[0].toLowerCase(Locale.ROOT)) {
            case "/list" -> { StringBuilder sb = new StringBuilder("In the realm: " + me.username() + " (host)"); for (Remote p : players.values()) sb.append(", ").append(p.name).append(" (").append(p.perm.name().toLowerCase(Locale.ROOT)).append(')'); return sb.toString(); }
            case "/kick" -> { if (r == null) return "Nobody called " + (w.length > 1 ? w[1] : "?"); r.conn.send(KICKED, utf("You were kicked by the host")); r.conn.close(); players.remove(r.uuid); return "Kicked " + r.name; }
            case "/ban" -> { if (r == null) return "Nobody called " + (w.length > 1 ? w[1] : "?"); banned.add(r.uuid); bannedNames.put(r.name.toLowerCase(Locale.ROOT), r.uuid); r.conn.send(KICKED, utf("You were banned by the host")); r.conn.close(); players.remove(r.uuid); return "Banned " + r.name; }
            case "/pardon" -> { String n = w.length > 1 ? w[1] : ""; return bannedNames.containsKey(n.toLowerCase(Locale.ROOT)) && banned.remove(bannedNames.remove(n.toLowerCase(Locale.ROOT))) ? "Pardoned " + n : "Nobody called " + n + " is banned"; }
            case "/whitelist" -> {   // v0.1.20 (v0.1.167: names or UUIDs)
                String sub = w.length > 1 ? w[1].toLowerCase(Locale.ROOT) : "";
                switch (sub) {
                    case "on" -> { whitelistOn = true; return "Whitelist ON: only listed players and your friends can join"; }
                    case "off" -> { whitelistOn = false; return "Whitelist OFF"; }
                    case "add" -> { if (w.length < 3) return "Usage: /whitelist add <name>"; whitelist.add(w[2].toLowerCase(Locale.ROOT)); return "Added " + w[2] + " to the whitelist"; }
                    case "remove" -> { if (w.length < 3) return "Usage: /whitelist remove <name>"; return whitelist.remove(w[2].toLowerCase(Locale.ROOT)) ? "Removed " + w[2] : w[2] + " is not on the whitelist"; }
                    case "list" -> { return "Whitelist " + (whitelistOn ? "ON" : "OFF") + ": " + (whitelist.isEmpty() ? "(empty)" : String.join(", ", new TreeSet<>(whitelist))); }
                    default -> { return "Usage: /whitelist on|off|add <name>|remove <name>|list"; }
                }
            }
            case "/tp" -> {
                if (r == null) return "Usage: /tp <name> [to <name>]";
                Remote dest = w.length >= 4 ? byName(w[3]) : w.length == 3 ? byName(w[2]) : null;
                double[] to = dest != null ? new double[]{dest.x, dest.y, dest.z} : hostPos;
                if (to == null) return "Where to?";
                r.conn.send(POSE, bytes(o -> { o.writeUTF("tp"); o.writeUTF(""); o.writeDouble(to[0]); o.writeDouble(to[1]); o.writeDouble(to[2]); o.writeFloat(0); o.writeFloat(0); }));
                return "Teleported " + r.name;
            }
            default -> { return null; }
        }
    }

    /** Everyone in the realm as {name, ping text}, the host first. */
    public List<String[]> rosterNow() {
        List<String[]> l = new ArrayList<>();
        if (!headless) l.add(new String[]{me.username(), "HOST"});
        for (Remote r : players.values()) l.add(new String[]{r.name, r.ping < 0 ? "..." : r.ping + " MS"});
        return l;
    }

    /** Guest: sends a private message through the host. */
    public void whisper(String to, String text) { if (connected()) hostConn.send(WHISPER, bytes(o -> { o.writeUTF(to); o.writeUTF(text); })); }

    Remote byName(String n) { for (Remote r : players.values()) if (r.name.equalsIgnoreCase(n)) return r; return null; }

    // ------------------------------------------------------------------------------------------
    // Joining (guest side)
    // ------------------------------------------------------------------------------------------

    /** Connects and runs the join handshake (blocking up to 15 s). Returns null on success, else why it failed. */
    public String join(String host, int port, String dataHash) {
        try {
            Socket s = new Socket();
            s.connect(new InetSocketAddress(host, port), 8000);
            s.setSoTimeout(15_000);
            Conn c = new Conn(s);
            c.send(HELLO, bytes(o -> { o.writeInt(VERSION); o.writeUTF(me.uuid().toString()); o.writeUTF(me.username());
                byte[] k = me.profile.publicKey.getEncoded(); o.writeShort(k.length); o.write(k); o.writeUTF(me.token); o.writeUTF(dataHash); }));
            int[] type = new int[1];
            byte[] d = c.read(type);
            if (type[0] == REJECT) { c.close(); return lastReject = in(d).readUTF(); }
            if (type[0] != CHALLENGE) { c.close(); return "the host did not answer properly"; }
            DataInputStream ci = in(d); byte[] nonce = ci.readNBytes(32); String ctx = ci.readUTF();
            c.send(ANSWER, me.sign(MarshintineIdentity.Challenge.payload(ctx, nonce, me.uuid())));
            d = c.read(type);
            if (type[0] == REJECT) { c.close(); return lastReject = in(d).readUTF(); }
            if (type[0] != WELCOME) { c.close(); return "the host did not answer properly"; }
            DataInputStream w = in(d);
            String realm = w.readUTF(); long seed = w.readLong(); float t = w.readFloat(); String weather = w.readUTF(); myPerm = MarshintineFriends.Permission.valueOf(w.readUTF());
            Remote host1 = new Remote(); host1.uuid = UUID.fromString(w.readUTF()); host1.name = w.readUTF(); if (host1.uuid.getMostSignificantBits() != 0 || host1.uuid.getLeastSignificantBits() != 0) players.put(host1.uuid, host1);
            int sl = w.readInt(); welcomeState = sl < 0 ? null : w.readNBytes(sl);
            welcomeRealm = realm; welcomeSeed = seed;
            game.setTimeWeather(t, weather);
            s.setSoTimeout(TIMEOUT_MS);   // v0.1.20: notice a host that has gone quiet
            hostConn = c; welcomed = true;
            Thread r = new Thread(() -> guestLoop(c), "coop-host"); r.setDaemon(true); r.start();
            return null;
        } catch (IOException | RuntimeException e) { return "could not reach " + host + ":" + port + " (" + e.getMessage() + ")"; }
    }

    public String welcomeRealm; public long welcomeSeed; public byte[] welcomeState;

    void guestLoop(Conn c) {
        int[] type = new int[1];
        try {
            while (!c.closed) {
                byte[] d = c.read(type);
                DataInputStream i = in(d);
                switch (type[0]) {
                    case CHUNK -> { InfiniteChunkWorld.Chunk ch = readChunk(i); mainThread.add(() -> { game.world().chunks.put(InfiniteChunkWorld.key(ch.cx, ch.cz), ch); chunksReceived.add(InfiniteChunkWorld.key(ch.cx, ch.cz)); }); }
                    case BLOCK -> { int x = i.readInt(), y = i.readInt(), z = i.readInt(), id = i.readUnsignedShort(), m = i.readUnsignedByte(); mainThread.add(() -> { applyingRemote = true; try { int was = game.world().getBlockIdIfLoaded(x, y, z), wasMeta = game.world().getMeta(x, y, z); if (was != id) game.world().setBlock(x, y, z, id, m); else game.world().setMeta(x, y, z, m); if (id == 0 && was > 0) game.remoteCleared(x, y, z, was, wasMeta); } finally { applyingRemote = false; } }); }   /* v0.1.253 and someone else broke it: this player's share comes out */
                    case POSE -> {
                        String u = i.readUTF(); String n = i.readUTF(); double x = i.readDouble(), y = i.readDouble(), z = i.readDouble(); float yaw = i.readFloat(), pitch = i.readFloat();
                        if (u.equals("tp")) { mainThread.add(() -> game.teleport(x, y, z)); break; }
                        Remote r = players.computeIfAbsent(UUID.fromString(u), k -> new Remote());
                        r.uuid = UUID.fromString(u); r.name = n; r.x = x; r.y = y; r.z = z; r.yaw = yaw; r.pitch = pitch; r.lastPose = System.currentTimeMillis();
                    }
                    case TIME -> { float t = i.readFloat(); String w = i.readUTF(); mainThread.add(() -> game.setTimeWeather(t, w)); }
                    case ENTITIES -> { int n = i.readInt(); List<double[]> l = new ArrayList<>(); for (int k = 0; k < n; k++) l.add(new double[]{i.readFloat(), i.readFloat(), i.readFloat(), i.readFloat(), i.readFloat()}); mainThread.add(() -> game.showEntities(l)); }
                    case CHAT -> { String line = i.readUTF(); mainThread.add(() -> game.chat(line)); }
                    case KV -> { String ns = i.readUTF(), key = i.readUTF(); int[] v = readKvValue(i); mainThread.add(() -> { applyingRemote = true; try { game.applyKv(ns, key, v); } finally { applyingRemote = false; } }); }
                    case LEAVE -> players.remove(UUID.fromString(i.readUTF()));
                    case PING -> { long t = i.readLong(); c.send(PONG, bytes(o -> o.writeLong(t))); }
                    case ROSTER -> { int n = Math.min(64, i.readInt()); List<String[]> l = new ArrayList<>(); for (int k = 0; k < n; k++) l.add(new String[]{i.readUTF(), i.readUTF()}); roster = List.copyOf(l); }
                    case KICKED, REJECT -> { lastReject = i.readUTF(); mainThread.add(() -> game.chat("Disconnected: " + lastReject)); c.close(); }
                    default -> { }
                }
            }
        } catch (IOException e) { if (!c.closed) mainThread.add(() -> game.chat("Connection to the host lost - type /rejoin to try again")); c.close(); }
        catch (RuntimeException e) {   // audit: a malformed message from the host (bad UUID, unknown name) used to end this thread and leave the link hanging
            lastReject = "bad message from the host"; mainThread.add(() -> game.chat("Disconnected: bad message from the host")); c.close();
        }
        finally { GameOptions.serverDifficulty = -1; }   // v0.1.34: the server's rules end with the link
    }

    static InfiniteChunkWorld.Chunk readChunk(DataInputStream i) throws IOException {
        int cx = i.readInt(), cz = i.readInt(), rawLen = i.readInt(), len = i.readInt();
        // v0.1.17 bug sweep: a damaged or hostile CHUNK can't make us allocate wildly, index out of range or keep short sections
        int maxRaw = 2 + InfiniteChunkWorld.SECTIONS * (2 + 4096 + 1 + 4096) + 2 + InfiniteChunkWorld.SECTIONS * (2 + 8192);   // v0.1.170 + flattened ids
        if (rawLen < 2 || rawLen > maxRaw || len < 0 || len > (4 << 20)) throw new IOException("bad chunk sizes");
        byte[] comp = i.readNBytes(len), raw = new byte[rawLen];
        if (comp.length != len) throw new IOException("short chunk");
        Inflater inf = new Inflater(); inf.setInput(comp);
        try { if (inf.inflate(raw) != rawLen) throw new IOException("chunk shorter than it said"); } catch (DataFormatException e) { throw new IOException(e); } finally { inf.end(); }
        DataInputStream r = in(raw);
        InfiniteChunkWorld.Chunk c = new InfiniteChunkWorld.Chunk(cx, cz);
        int n = r.readShort();
        if (n < 0 || n > InfiniteChunkWorld.SECTIONS) throw new IOException("bad section count");
        for (int k = 0; k < n; k++) {
            int s = r.readShort();
            if (s < 0 || s >= InfiniteChunkWorld.SECTIONS) throw new IOException("bad section index " + s);
            byte[] ids = r.readNBytes(4096); if (ids.length != 4096) throw new IOException("short section");
            c.sections[s] = ids;
            if (r.readBoolean()) { if (c.meta == null) c.meta = new byte[InfiniteChunkWorld.SECTIONS][]; byte[] m = r.readNBytes(4096); if (m.length != 4096) throw new IOException("short section states"); c.meta[s] = m; }
        }
        if (r.available() >= 2) {   // v0.1.170 flattened ids
            int ne = r.readShort();
            if (ne < 0 || ne > InfiniteChunkWorld.SECTIONS) throw new IOException("bad flattened section count");
            for (int k = 0; k < ne; k++) {
                int s = r.readShort();
                if (s < 0 || s >= InfiniteChunkWorld.SECTIONS || c.sections[s] == null) throw new IOException("bad flattened section " + s);
                short[] e = new short[4096];
                for (int q = 0; q < 4096; q++) e[q] = r.readShort();
                if (c.ext == null) c.ext = new short[InfiniteChunkWorld.SECTIONS][];
                c.ext[s] = e;
            }
        }
        c.dirty = true;
        return c;
    }

    /** Guest tick: run what arrived, send our pose, ask for chunks around us we haven't got. */
    public void guestTick(double x, double y, double z, float yaw, float pitch, int viewChunks) {
        for (Runnable q; (q = mainThread.poll()) != null; ) q.run();
        if (!connected()) return;
        hostConn.send(POSE, bytes(o -> { o.writeDouble(x); o.writeDouble(y); o.writeDouble(z); o.writeFloat(yaw); o.writeFloat(pitch); }));
        int pcx = Math.floorDiv((int) Math.floor(x), 16), pcz = Math.floorDiv((int) Math.floor(z), 16), asked = 0;
        for (int r = 0; r <= viewChunks && asked < 8; r++) for (int dx = -r; dx <= r && asked < 8; dx++) for (int dz = -r; dz <= r && asked < 8; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
            long k = InfiniteChunkWorld.key(pcx + dx, pcz + dz);
            if (requested.add(k)) { int cx = pcx + dx, cz = pcz + dz; hostConn.send(CHUNK_REQ, bytes(o -> { o.writeInt(cx); o.writeInt(cz); })); asked++; }
        }
    }

    final Set<Long> requested = ConcurrentHashMap.newKeySet();

    /** Guest: ask the host to change a block (it answers with the real result). */
    public void requestBlock(int x, int y, int z, int id, int meta) { if (connected()) hostConn.send(BLOCK_REQ, bytes(o -> { o.writeInt(x); o.writeInt(y); o.writeInt(z); o.writeShort(id); o.writeByte(meta); })); }
    public void sendChat(String line) { if (connected()) hostConn.send(CHAT, utf(line)); }
    public void sendState(byte[] st) { if (connected()) hostConn.send(STATE, bytes(o -> { o.writeInt(st.length); o.write(st); })); }
    public void leave() { if (connected()) { hostConn.send(LEAVE, new byte[0]); hostConn.close(); } players.clear(); welcomed = false; GameOptions.serverDifficulty = -1; }

    // ------------------------------------------------------------------------------------------

    /** SHA-256 over every file of data/, scripts/ and mods/ (sorted, by relative path): host and guest must match. */
    public static String dataHash(Path root) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            List<Path> files = new ArrayList<>();
            for (String d : new String[]{"data", "scripts", "mods"}) {
                Path p = root.resolve(d);
                if (!Files.isDirectory(p)) continue;
                try (var s = Files.walk(p)) { s.filter(Files::isRegularFile).filter(f -> !f.toString().contains(".mounted") && !f.toString().endsWith(".disabled")).forEach(files::add); }
            }
            files.sort(Comparator.comparing(f -> root.relativize(f).toString().replace('\\', '/')));
            for (Path f : files) {
                md.update(root.relativize(f).toString().replace('\\', '/').getBytes(StandardCharsets.UTF_8));
                md.update(Files.readAllBytes(f));
            }
            return MarshintineIdentity.hex(md.digest());
        } catch (IOException | NoSuchAlgorithmException e) { return "unreadable"; }
    }
}
