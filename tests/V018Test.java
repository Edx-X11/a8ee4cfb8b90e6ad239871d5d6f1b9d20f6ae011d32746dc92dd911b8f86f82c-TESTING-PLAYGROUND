package xyz.etworks.marshintine;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

import static xyz.etworks.marshintine.InfiniteChunkWorld.*;

/** Alpha v0.1.8 checks: profiles, keystore, friends, sessions, the chat mesh, co-op and MarshLauncher. */
public class V018Test {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        MarshintineScripting.loadAll(ROOT);
        identity();
        keystore();
        friends();
        session();
        mesh();
        coop();
        launcher();
        System.out.println(fails == 0 ? "ALL V018 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }

    static MarshintineIdentity.Profile prof(String n, KeyPair k) { return MarshintineIdentity.newProfile(n, k.getPublic()); }

    static void identity() throws Exception {
        KeyPair k = MarshintineIdentity.newKeyPair();
        MarshintineIdentity.Profile p = prof("Wolferus", k);
        UUID u = p.uuid();
        check(u.equals(UUID.nameUUIDFromBytes(k.getPublic().getEncoded())), "the profile UUID is nameUUIDFromBytes(publicKey.getEncoded())");
        check(p.tag().equals(String.format("%04X", (int) ((u.getMostSignificantBits() >>> 48) & 0xFFFFL))) && p.tag().length() == 4, "the tag is %04X of the top 16 bits (" + p.display() + ")");
        Path dir = Files.createTempDirectory("v018");
        Path crate = dir.resolve("p.rbicrate");
        MarshintineIdentity.writeCrate(crate, p, k.getPrivate());
        MarshintineIdentity.Profile back = MarshintineIdentity.readCrate(crate);
        check(back.uuid().equals(u) && back.username.equals("Wolferus"), "a profile crate reads back and verifies");
        Path mounted = dir.resolve("m");
        String err = MarshintineModCrates.unpack(crate, mounted);
        check(err == null && Files.exists(mounted.resolve("profile.rbis")), "RBIScript's own crate module accepts the profile crate (" + err + ")");
        retext(crate, "Wolferus", "Wolferux");
        boolean caught = false; try { MarshintineIdentity.readCrate(crate); } catch (java.io.IOException e) { caught = true; }
        check(caught, "a changed crate is refused");
        // session tokens
        KeyPair s = MarshintineIdentity.newKeyPair();
        long now = 1_800_000_000L;
        String tok = MarshintineIdentity.sessionToken(p, k.getPrivate(), now, s.getPublic());
        check(MarshintineIdentity.checkSession(tok, p, now + 60) == null && MarshintineIdentity.sessionKeyOf(tok, p, now).equals(s.getPublic()), "a fresh session token is valid and names its session key");
        check(MarshintineIdentity.checkSession(tok, p, now + MarshintineIdentity.SESSION_SECONDS + 5) != null, "an expired token is refused");
        check(MarshintineIdentity.checkSession(tok, prof("Other", MarshintineIdentity.newKeyPair()), now) != null, "a token is no good for another profile");
        // challenge
        MarshintineIdentity.Challenge ch = new MarshintineIdentity.Challenge("coop|Realm");
        byte[] ans = MarshintineIdentity.Challenge.answer("coop|Realm", ch.nonce, p, k.getPrivate());
        check(ch.nonce.length == 32 && ch.check(u, k.getPublic(), ans), "a signed 32-byte challenge passes");
        byte[] wrongCtx = MarshintineIdentity.Challenge.answer("coop|Elsewhere", ch.nonce, p, k.getPrivate());
        check(!ch.check(u, k.getPublic(), wrongCtx) && !ch.check(UUID.randomUUID(), k.getPublic(), ans), "an answer for another realm or another UUID fails");
    }

    static void keystore() throws Exception {
        Path dir = Files.createTempDirectory("v018ks");
        Path f = dir.resolve("keystore.enc");
        MarshintineKeystore ks = MarshintineKeystore.create(f, MarshintineKeystore.Mode.PASSPHRASE, "correct horse".toCharArray());
        KeyPair k = MarshintineIdentity.newKeyPair(); UUID u = MarshintineIdentity.uuidOf(k.getPublic());
        ks.put(u, k.getPrivate()); ks.save();
        String text = Files.readString(f);
        check(text.startsWith("MKS1") && !text.contains(MarshintineIdentity.b64(k.getPrivate().getEncoded())), "keystore.enc never holds a key in the clear");
        MarshintineKeystore back = MarshintineKeystore.open(f, "correct horse".toCharArray());
        check(Arrays.equals(back.get(u).getEncoded(), k.getPrivate().getEncoded()), "the passphrase opens it (PBKDF2 + AES-256-GCM)");
        boolean wrong = false; try { MarshintineKeystore.open(f, "battery staple".toCharArray()); } catch (java.io.IOException e) { wrong = e.getMessage().contains("wrong passphrase"); }
        check(wrong, "a wrong passphrase is refused");
        // an OS vault (a stand-in that keeps the key in memory, the way DPAPI/Keychain/Secret Service would)
        Map<String, byte[]> vault = new HashMap<>();
        MarshintineKeystore.Vault fake = new MarshintineKeystore.Vault() {
            public boolean available() { return true; }
            public byte[] protect(byte[] key) { vault.put("a", key.clone()); return "a".getBytes(); }
            public byte[] unprotect(byte[] stored) { return vault.get(new String(stored)); }
        };
        Path g = dir.resolve("os.enc");
        MarshintineKeystore os = MarshintineKeystore.create(g, MarshintineKeystore.Mode.PASSPHRASE, "placeholder".toCharArray()).withVault(fake, MarshintineKeystore.Mode.DPAPI);
        os.put(u, k.getPrivate()); os.save();
        MarshintineKeystore osBack = MarshintineKeystore.open(g, null, fake);
        check(osBack.mode() == MarshintineKeystore.Mode.DPAPI && osBack.get(u) != null && Files.readString(g).contains("mode=DPAPI"), "an OS-protected keystore opens through its vault without a passphrase");
        check(MarshintineKeystore.vault(MarshintineKeystore.Mode.DPAPI) != null && MarshintineKeystore.vault(MarshintineKeystore.Mode.KEYCHAIN) != null && MarshintineKeystore.vault(MarshintineKeystore.Mode.SECRET_SERVICE) != null,
                "DPAPI, Keychain and Secret Service vaults exist");
    }

    static void friends() throws Exception {
        KeyPair k = MarshintineIdentity.newKeyPair(), x = MarshintineFriends.newX25519();
        MarshintineIdentity.Profile p = prof("Ailsa", k);
        String code = MarshintineFriends.friendCode(k.getPublic());
        check(MarshintineFriends.validCode(code) && code.equals(MarshintineFriends.friendCode(k.getPublic())), "a friend code looks like " + code + " and is stable");
        String card = MarshintineFriends.card(p, k.getPrivate(), x.getPublic().getEncoded());
        MarshintineFriends.Friend f = MarshintineFriends.readCard(card);
        check(f.uuid.equals(p.uuid()) && f.name.equals("Ailsa") && f.x25519.equals(MarshintineIdentity.b64(x.getPublic().getEncoded())), "a friend card carries the signed profile and chat key");
        String bad = card.substring(0, 40) + (card.charAt(40) == 'A' ? 'B' : 'A') + card.substring(41);
        boolean refused = false; try { MarshintineFriends.readCard(bad); } catch (GeneralSecurityException e) { refused = true; }
        check(refused, "a damaged card is refused");
        MarshintineFriends fr = new MarshintineFriends();
        f.permission = MarshintineFriends.Permission.BUILDER; fr.add(f);
        UUID nasty = UUID.randomUUID(); fr.block(nasty, "Troll");
        Path dir = Files.createTempDirectory("v018fr"); fr.save(dir);
        MarshintineFriends back = MarshintineFriends.load(dir);
        check(back.isFriend(p.uuid()) && back.friends.get(p.uuid()).permission == MarshintineFriends.Permission.BUILDER && back.isBlocked(nasty), "friends.rbis and blocked.rbis round-trip with permissions");
        String check1 = run("java", "-jar", TestPaths.p("/home/claude/work/libs/rbis.jar"), "--no-color", "check", dir.resolve("friends.rbis").toString());
        check(check1.contains("\u2713"), "friends.rbis is valid RBIScript");
    }

    /** Rewrites one word inside a crate's files (keeping the manifest), like a hand edit would. */
    static void retext(Path crate, String from, String to) throws Exception {
        Path tmp = crate.resolveSibling("t.zip");
        try (java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(Files.newInputStream(crate)); java.util.zip.ZipOutputStream zout = new java.util.zip.ZipOutputStream(Files.newOutputStream(tmp))) {
            java.util.zip.ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                byte[] d = zin.readAllBytes();
                java.util.zip.ZipEntry n = new java.util.zip.ZipEntry(e.getName());
                if (e.getName().equals("mimetype")) { n.setMethod(java.util.zip.ZipEntry.STORED); n.setSize(d.length); java.util.zip.CRC32 c = new java.util.zip.CRC32(); c.update(d); n.setCrc(c.getValue()); }
                if (e.getName().startsWith("files/")) d = new String(d, StandardCharsets.UTF_8).replace(from, to).getBytes(StandardCharsets.UTF_8);
                zout.putNextEntry(n); zout.write(d); zout.closeEntry();
            }
        }
        Files.move(tmp, crate, StandardCopyOption.REPLACE_EXISTING);
    }

    static String run(String... cmd) throws Exception {
        Process pr = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String out = new String(pr.getInputStream().readAllBytes(), StandardCharsets.UTF_8); pr.waitFor(); return out;
    }

    static void session() throws Exception {
        KeyPair k = MarshintineIdentity.newKeyPair(), s = MarshintineIdentity.newKeyPair();
        MarshintineIdentity.Profile p = prof("Hamish", k);
        Path dir = Files.createTempDirectory("v018s"); Path crate = dir.resolve("profile.rbicrate");
        MarshintineIdentity.writeCrate(crate, p, k.getPrivate());
        long now = System.currentTimeMillis() / 1000;
        String tok = MarshintineIdentity.sessionToken(p, k.getPrivate(), now, s.getPublic());
        String[] args = {"--profile-crate", crate.toString(), "--uuid", p.uuid().toString(), "--username", "Hamish", "--pubkey", MarshintineIdentity.b64(k.getPublic().getEncoded()), "--session", tok};
        Map<String, String> env = Map.of("MARSHINTINE_SESSION_KEY", MarshintineIdentity.b64(s.getPrivate().getEncoded()));
        MarshintineSession ok = MarshintineSession.fromArgs(args, env, now);
        check(ok.verified && ok.uuid().equals(p.uuid()), "the game verifies the launcher's crate, arguments and session");
        String[] wrongUuid = args.clone(); wrongUuid[3] = UUID.randomUUID().toString();
        check(!MarshintineSession.fromArgs(wrongUuid, env, now).verified, "a --uuid that doesn't match the crate gives a guest");
        check(!MarshintineSession.fromArgs(args, Map.of(), now).verified, "no session key gives a guest");
        check(!MarshintineSession.fromArgs(args, Map.of("MARSHINTINE_SESSION_KEY", MarshintineIdentity.b64(MarshintineIdentity.newKeyPair().getPrivate().getEncoded())), now).verified, "someone else's session key gives a guest");
        check(!MarshintineSession.fromArgs(args, env, now + MarshintineIdentity.SESSION_SECONDS + 10).verified, "an expired session gives a guest");
        MarshintineSession g = MarshintineSession.fromArgs(new String[]{"--user", "TheWolferus"}, Map.of(), now);
        check(!g.verified && g.username().equals("TheWolferus"), "started without the launcher the game runs as an unverified guest");
        // per-UUID player files, old player.dat still read
        Path realm = Files.createTempDirectory("v018realm");
        MarshintineSession.current = null;
        MarshintinePlayerData.Player pl = new MarshintinePlayerData.Player(); pl.x = 12; pl.y = 70; pl.z = -3;
        MarshintinePlayerData.writePlayer(realm, pl);   // legacy player.dat
        MarshintineSession.current = ok;
        MarshintinePlayerData.Player read = MarshintinePlayerData.readPlayer(realm);
        check(read != null && read.x == 12, "a realm from before v0.1.8 still loads its player.dat");
        pl.x = 99; MarshintinePlayerData.writePlayer(realm, pl);
        check(Files.exists(realm.resolve("players").resolve(p.uuid() + ".dat")) && MarshintinePlayerData.readPlayer(realm).x == 99
                && Files.size(MarshintinePlayerData.legacyPlayerFile(realm))   /* v0.1.174 data/player.dat */ > 0, "saving writes players/<uuid>.dat and leaves player.dat alone");
        MarshintineSession.current = null;
    }

    // ------------------------------------------------------------------------------------------

    /** An in-memory network: each node lists who it can reach directly. */
    static final class Hub {
        final Map<InetSocketAddress, MarshintineIrcMesh> nodes = new LinkedHashMap<>();
        final Map<InetSocketAddress, Set<InetSocketAddress>> links = new HashMap<>();
        final ExecutorService ex = Executors.newSingleThreadExecutor();
        int captured; byte[] lastCaptured;
        MarshintineIrcMesh.Transport transport(InetSocketAddress me) {
            return new MarshintineIrcMesh.Transport() {
                public void send(InetSocketAddress to, byte[] d) { MarshintineIrcMesh n = nodes.get(to); if (n != null && links.get(me).contains(to)) { captured++; lastCaptured = d; ex.submit(() -> n.receive(d, me)); } }
                public void multicast(byte[] d) { for (InetSocketAddress to : links.get(me)) send(to, d); }
                public InetSocketAddress local() { return me; }
            };
        }
        void settle() throws Exception { for (int i = 0; i < 5; i++) ex.submit(() -> { }).get(); Thread.sleep(30); ex.submit(() -> { }).get(); }
    }

    static MarshintineSession sess(String name) { return MarshintineSession.guest(name, "test"); }

    static void mesh() throws Exception {
        Hub hub = new Hub();
        MarshintineSession sa = sess("Ailsa"), sb = sess("Brodie"), sc = sess("Catriona");
        InetSocketAddress A = new InetSocketAddress("10.0.0.1", 1), B = new InetSocketAddress("10.0.0.2", 1), C = new InetSocketAddress("10.0.0.3", 1);
        hub.links.put(A, Set.of(B)); hub.links.put(B, Set.of(A, C)); hub.links.put(C, Set.of(B));
        MarshintineIrcMesh ma = new MarshintineIrcMesh(sa, null, null), mb = new MarshintineIrcMesh(sb, null, null), mc = new MarshintineIrcMesh(sc, null, null);
        hub.nodes.put(A, ma); hub.nodes.put(B, mb); hub.nodes.put(C, mc);
        mc.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(C)); mb.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(B)); ma.setMode(MarshintineIrcMesh.Mode.PUBLIC, hub.transport(A));
        hub.settle(); mc.send(MarshintineIrcMesh.Type.JOIN, MarshintineIrcMesh.LOBBY, null, new byte[0]);
        hub.settle();
        check(mc.peers.containsKey(sa.uuid()), "a JOIN reaches two hops away (A to C through B)");
        ma.say(MarshintineIrcMesh.LOBBY, "Hello the glen", false);
        hub.settle();
        long got = mc.history.get(MarshintineIrcMesh.LOBBY).stream().filter(l -> l.text.equals("Hello the glen")).count();
        check(got == 1, "a message floods to everyone exactly once (dedup by id)");
        // replays and tampering
        byte[] replay = hub.lastCaptured.clone();
        int before = mc.history.get(MarshintineIrcMesh.LOBBY).size();
        mc.receive(replay, B);
        check(mc.history.get(MarshintineIrcMesh.LOBBY).size() == before, "a replayed packet is ignored");
        ma.say(MarshintineIrcMesh.LOBBY, "original", false); hub.settle();
        byte[] t = hub.lastCaptured.clone();
        String s = new String(t, StandardCharsets.ISO_8859_1).replace("original", "0riginal");
        MarshintineIrcMesh fresh = new MarshintineIrcMesh(sess("Dougal"), null, null); fresh.mode = MarshintineIrcMesh.Mode.PUBLIC;
        check(fresh.receive(s.getBytes(StandardCharsets.ISO_8859_1), B) == null && fresh.receive(t, B) != null, "a changed message fails its signature; the real one passes");
        // rate limit
        MarshintineIrcMesh flood = new MarshintineIrcMesh(sess("Eilidh"), null, null); flood.mode = MarshintineIrcMesh.Mode.PUBLIC;
        int okCount = 0; for (int i = 0; i < 5; i++) if (flood.ownRateOk()) okCount++;
        check(okCount == 3, "you can send 3 messages a second");
        int accepted = 0; long now = System.currentTimeMillis();
        MarshintineIrcMesh counter = new MarshintineIrcMesh(sess("Fiona"), null, null);
        for (int i = 0; i < 12; i++) if (counter.rateOk(sa.uuid(), now + i * 400L)) accepted++;
        check(accepted == 10, "a peer gets at most 10 messages in 10 seconds through (" + accepted + ")");
        // whispers: only the target reads them
        mb.mode = MarshintineIrcMesh.Mode.PUBLIC;
        Thread.sleep(1100);
        boolean sent = ma.whisper("Catriona", "psst, the cave by the loch");
        if (!sent) System.out.println("  (whisper not sent: peers " + ma.peers.size() + ", last " + ma.history.get(MarshintineIrcMesh.LOBBY).get(ma.history.get(MarshintineIrcMesh.LOBBY).size() - 1).text + ")");
        hub.settle();
        boolean cRead = mc.history.getOrDefault("@Ailsa", List.of()).stream().anyMatch(l -> l.text.contains("cave by the loch"));
        boolean bRead = mb.history.values().stream().flatMap(List::stream).anyMatch(l -> l.text.contains("cave by the loch"));
        if (!cRead || bRead) System.out.println("  c=" + mc.history.keySet() + " b=" + mb.history.keySet() + " cpeers=" + mc.peers.size());
        check(cRead && !bRead, "a private message is end-to-end encrypted (C reads it, B passing it on can't)");
        // blocking and friends-only
        mc.command(MarshintineIrcMesh.LOBBY, "/block Ailsa", 0);
        ma.say(MarshintineIrcMesh.LOBBY, "can you hear me", false); hub.settle();
        check(mc.history.get(MarshintineIrcMesh.LOBBY).stream().noneMatch(l -> l.text.contains("can you hear me")), "a blocked player's messages are dropped");
        mb.mode = MarshintineIrcMesh.Mode.FRIENDS_ONLY;
        int bBefore = mb.history.get(MarshintineIrcMesh.LOBBY).size();
        ma.say(MarshintineIrcMesh.LOBBY, "only friends", false); hub.settle();
        check(mb.history.get(MarshintineIrcMesh.LOBBY).size() == bBefore, "friends-only mode ignores strangers");
        // #friends is encrypted per friend
        MarshintineFriends fa = new MarshintineFriends(), fbF = new MarshintineFriends();
        MarshintineIrcMesh fa1 = new MarshintineIrcMesh(sa, fa, null), fb1 = new MarshintineIrcMesh(sb, fbF, null);
        MarshintineFriends.Friend toB = new MarshintineFriends.Friend(); toB.uuid = sb.uuid(); toB.name = "Brodie"; toB.tag = sb.profile.tag(); toB.publicKey = MarshintineIdentity.b64(sb.profile.publicKey.getEncoded()); toB.x25519 = MarshintineIdentity.b64(fb1.x25519Public());
        fa.add(toB);
        MarshintineFriends.Friend toA = new MarshintineFriends.Friend(); toA.uuid = sa.uuid(); toA.name = "Ailsa"; toA.tag = sa.profile.tag(); toA.publicKey = MarshintineIdentity.b64(sa.profile.publicKey.getEncoded()); toA.x25519 = MarshintineIdentity.b64(fa1.x25519Public());
        fbF.add(toA);
        Hub h2 = new Hub(); InetSocketAddress X = new InetSocketAddress("10.1.0.1", 1), Y = new InetSocketAddress("10.1.0.2", 1);
        h2.links.put(X, Set.of(Y)); h2.links.put(Y, Set.of(X)); h2.nodes.put(X, fa1); h2.nodes.put(Y, fb1);
        fa1.setMode(MarshintineIrcMesh.Mode.FRIENDS_ONLY, h2.transport(X)); fb1.setMode(MarshintineIrcMesh.Mode.FRIENDS_ONLY, h2.transport(Y));
        h2.settle();
        fa1.say(MarshintineIrcMesh.FRIENDS, "secret highland recipe", false); h2.settle();
        check(fb1.history.getOrDefault(MarshintineIrcMesh.FRIENDS, List.of()).stream().anyMatch(l -> l.text.equals("secret highland recipe"))
                && !new String(h2.lastCaptured, StandardCharsets.ISO_8859_1).contains("secret highland"), "#friends lines arrive and are encrypted on the wire");
        // commands, chips, filter
        fa1.command(MarshintineIrcMesh.FRIENDS, "/me waves", 0);
        check(fa1.history.get(MarshintineIrcMesh.FRIENDS).stream().anyMatch(l -> l.action && l.text.equals("waves")), "/me sends an action");
        List<String[]> chips = MarshintineIrcMesh.chips("try [seed:-12345] or " + MarshintineFriends.card(sa.profile, MarshintineIdentity.newKeyPair().getPrivate(), new byte[0]));
        check(chips.size() == 2 && chips.get(0)[1].equals("-12345") && chips.get(1)[0].equals("card"), "seeds and friend cards in chat become clickable chips");
        check(ma.clean("what the fuck").equals("what the ****") && ma.clean("Scunthorpe").equals("Scunthorpe"), "the word filter masks whole rude words only");
        check(MarshintineIrcMesh.parseStun(stunReply()) != null && MarshintineIrcMesh.parseStun(stunReply()).getPort() == 54321, "STUN XOR-MAPPED-ADDRESS answers are read");
        ma.setMode(MarshintineIrcMesh.Mode.OFFLINE, null);
        check(ma.mode == MarshintineIrcMesh.Mode.OFFLINE && !ma.say(MarshintineIrcMesh.LOBBY, "x", false), "offline mode sends nothing");
        hub.ex.shutdown(); h2.ex.shutdown();
    }

    static byte[] stunReply() {
        byte[] r = new byte[32];
        r[0] = 1; r[1] = 1; r[3] = 12; r[4] = 0x21; r[5] = 0x12; r[6] = (byte) 0xA4; r[7] = 0x42;
        r[20] = 0; r[21] = 0x20; r[22] = 0; r[23] = 8; r[24] = 0; r[25] = 1;
        int port = 54321 ^ 0x2112; r[26] = (byte) (port >> 8); r[27] = (byte) port;
        byte[] ip = {(byte) (203 ^ 0x21), (byte) (0 ^ 0x12), (byte) (113 ^ 0xA4), (byte) (7 ^ 0x42)}; System.arraycopy(ip, 0, r, 28, 4);
        return r;
    }

    // ------------------------------------------------------------------------------------------

    static final class TestGame implements MarshintineCoop.Game {
        final InfiniteChunkWorld w; final String hash; final List<String> chat = new CopyOnWriteArrayList<>(); final Map<UUID, byte[]> saves = new ConcurrentHashMap<>();
        TestGame(InfiniteChunkWorld w, String hash) { this.w = w; this.hash = hash; }
        public String realmName() { return "Glen"; } public long seed() { return 42L; } public String dataHash() { return hash; }
        public InfiniteChunkWorld world() { return w; } public float worldTime() { return 1234f; } public String weather() { return "RAIN"; }
        public void chat(String l) { chat.add(l); }
        public byte[] loadGuest(UUID u) { return saves.get(u); } public void saveGuest(UUID u, byte[] s) { saves.put(u, s); }
    }

    static void pump(MarshintineCoop host, MarshintineCoop guest, int n) throws Exception {
        for (int i = 0; i < n; i++) { host.hostTick(0, 65, 0, 0, 0, i % 5 == 0); if (guest != null) guest.guestTick(8, 65, 8, 0, 0, 1); Thread.sleep(15); }
    }

    static void coop() throws Exception {
        InfiniteChunkWorld hw = V016Test.flatWorld(), gw = V016Test.flatWorld();
        hw.setBlock(5, 65, 5, 229);                       // a change only the host's world has
        MarshintineSession hs = sess("Host"), gs = sess("Guest"), stranger = sess("Stranger");
        MarshintineFriends hf = new MarshintineFriends();
        MarshintineFriends.Friend f = new MarshintineFriends.Friend(); f.uuid = gs.uuid(); f.name = "Guest"; f.tag = gs.profile.tag(); f.publicKey = MarshintineIdentity.b64(gs.profile.publicKey.getEncoded()); f.permission = MarshintineFriends.Permission.BUILDER;
        hf.add(f);
        TestGame hg = new TestGame(hw, "abc123abc123"), gg = new TestGame(gw, "abc123abc123");
        MarshintineCoop host = new MarshintineCoop(hg, hs, hf);
        host.host(0);
        int port = host.port();
        MarshintineCoop strangerC = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "abc123abc123"), stranger, null);
        String why = strangerC.join("127.0.0.1", port, "abc123abc123");
        check(why != null && why.contains("friends"), "a stranger can't join a friends-only realm (" + why + ")");
        host.openToLan = true;
        MarshintineCoop strangerLan = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "abc123abc123"), stranger, null);
        check(strangerLan.join("127.0.0.1", port, "abc123abc123") == null && strangerLan.myPerm == MarshintineFriends.Permission.VISITOR, "opened to the LAN, strangers join as visitors");
        strangerLan.leave(); Thread.sleep(100);
        host.openToLan = false;
        MarshintineCoop wrongHash = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "ffffffffffff"), gs, null);
        String wh = wrongHash.join("127.0.0.1", port, "ffffffffffff");
        check(wh != null && wh.contains("differ"), "different data or mods are refused at the door (" + wh + ")");
        MarshintineSession forged = new MarshintineSession(gs.profile, gs.token, MarshintineIdentity.newKeyPair().getPrivate(), gs.sessionPublic, true, null, null);
        String fw = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "abc123abc123"), forged, null).join("127.0.0.1", port, "abc123abc123");
        check(fw != null && fw.contains("identity"), "someone using a friend's name and token without the key fails the challenge");
        MarshintineCoop guest = new MarshintineCoop(gg, gs, null);
        String j = guest.join("127.0.0.1", port, "abc123abc123");
        check(j == null && guest.welcomed && guest.welcomeSeed == 42L && guest.myPerm == MarshintineFriends.Permission.BUILDER, "a friend joins with the host's seed and their builder permission");
        gw.changeListener = (x, y, z, id, meta) -> { if (!guest.applyingRemote) guest.requestBlock(x, y, z, id, meta); };
        pump(host, guest, 40);
        check(guest.chunksReceived.contains(key(0, 0)) && (gw.getBlockIfLoaded(5, 65, 5) & 0xFF) == 229, "chunk sections stream to the guest, host changes included");
        hw.setBlock(1, 65, 1, MarshintineNewBlocks.MARSHDUST_WIRE, 7);
        pump(host, guest, 20);
        check((gw.getBlockIfLoaded(1, 65, 1) & 0xFF) == MarshintineNewBlocks.MARSHDUST_WIRE && gw.getMeta(1, 65, 1) == 7, "block and state changes on the host reach the guest");
        gw.setBlock(3, 65, 3, 171);
        pump(host, guest, 20);
        check((hw.getBlockIfLoaded(3, 65, 3) & 0xFF) == 171, "a builder's placed block lands in the host's world");
        Thread.sleep(150); pump(host, guest, 10);
        check(guest.players.containsKey(hs.uuid()) && host.players.containsKey(gs.uuid()) && Math.abs(host.players.get(gs.uuid()).x - 8) < 0.01, "both sides see each other's position (avatars)");
        guest.sendChat("hello host"); pump(host, guest, 10);
        check(hg.chat.stream().anyMatch(l -> l.contains("<Guest> hello host")), "in-world chat reaches the host");
        guest.sendState(new byte[]{1, 2, 3}); pump(host, guest, 10);
        check(Arrays.equals(hg.saves.get(gs.uuid()), new byte[]{1, 2, 3}), "the host keeps the guest's state for players/<uuid>.dat");
        String list = host.command("/list", null);
        check(list.contains("Guest (builder)"), "/list shows who is in (" + list + ")");
        check(host.command("/kick Guest", null).startsWith("Kicked"), "/kick removes a player");
        pump(host, guest, 10);
        check(!guest.connected() || guest.lastReject != null, "the kicked guest is told");
        MarshintineCoop again = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "abc123abc123"), gs, null);
        check(again.join("127.0.0.1", port, "abc123abc123") == null, "a kicked friend can come back");
        pump(host, again, 5);
        host.command("/ban Guest", null);
        MarshintineCoop banned = new MarshintineCoop(new TestGame(V016Test.flatWorld(), "abc123abc123"), gs, null);
        String b = banned.join("127.0.0.1", port, "abc123abc123");
        check(b != null && b.contains("banned"), "a banned player can't rejoin");
        // a visitor can't build
        MarshintineFriends.Friend vf = hf.friends.get(gs.uuid()); vf.permission = MarshintineFriends.Permission.VISITOR; host.banned.clear();
        InfiniteChunkWorld vw = V016Test.flatWorld(); MarshintineCoop visitor = new MarshintineCoop(new TestGame(vw, "abc123abc123"), gs, null);
        visitor.join("127.0.0.1", port, "abc123abc123");
        vw.changeListener = (x, y, z, id, meta) -> { if (!visitor.applyingRemote) visitor.requestBlock(x, y, z, id, meta); };
        pump(host, visitor, 20);
        vw.setBlock(-3, 65, -3, 171);
        pump(host, visitor, 20);
        check((hw.getBlockIfLoaded(-3, 65, -3) & 0xFF) != 171 && (vw.getBlockIfLoaded(-3, 65, -3) & 0xFF) != 171, "a visitor's block is refused and put back");
        host.stopHosting();
        String h1 = MarshintineCoop.dataHash(ROOT), h2 = MarshintineCoop.dataHash(ROOT);
        check(h1.length() == 64 && h1.equals(h2), "the data/mods hash is stable (" + h1.substring(0, 12) + ")");
    }

    // ------------------------------------------------------------------------------------------

    static void launcher() throws Exception {
        Path ld = Paths.get(TestPaths.p("/home/claude/work/launcher/src/main/java/xyz/etworks/marshlauncher")), gd = ROOT.resolve("src/main/java/xyz/etworks/marshintine");
        boolean same = true;
        for (String n : List.of("MarshintineIdentity", "MarshintineKeystore", "MarshintineFriends", "MarshintinePlatformPaths", "MarshintineIrcMesh", "MarshintineSession")) {
            String a = Files.readString(gd.resolve(n + ".java")).replace("package xyz.etworks.marshintine;", ""), b = Files.readString(ld.resolve(n + ".java")).replace("package xyz.etworks.marshlauncher;", "");
            same &= a.equals(b);
        }
        check(same, "MarshLauncher's identity, keystore, friends, paths, chat mesh and session code is identical to the game's");
        Path home = Files.createTempDirectory("v018home");
        xyz.etworks.marshlauncher.LauncherProfiles lp = new xyz.etworks.marshlauncher.LauncherProfiles(home.resolve("profiles"));
        check(lp.firstLaunch(), "a new install starts with onboarding");
        lp.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "heather123".toCharArray());
        UUID a = lp.create("Morag"), b = lp.create("Fergus");
        check(lp.order.size() == 2 && Files.exists(lp.crate(a)) && Files.exists(lp.profileDir(a).resolve("card.txt")), "several profiles, each with a signed crate and a friend card");
        xyz.etworks.marshlauncher.LauncherProfiles reopened = new xyz.etworks.marshlauncher.LauncherProfiles(home.resolve("profiles"));
        reopened.unlock("heather123".toCharArray());
        check(reopened.order.containsAll(List.of(a, b)) && b.equals(reopened.last), "the profile list and last used survive a restart");
        xyz.etworks.marshlauncher.LauncherProfiles.Launch l = reopened.launch(a, "777");
        String[] args = l.args().toArray(new String[0]);
        MarshintineSession s = MarshintineSession.fromArgs(args, l.env(), System.currentTimeMillis() / 1000);
        check(s.verified && s.username().equals("Morag") && args[args.length - 1].equals("777") && l.env().containsKey("MARSHINTINE_X25519_KEY"),
                "the launcher's --profile-crate/--uuid/--username/--pubkey/--session pass the game's checks");
        check(Arrays.stream(args).noneMatch(x -> x.contains(l.env().get("MARSHINTINE_SESSION_KEY"))), "the session's private key is never on the command line");
        Path bk = home.resolve("morag-backup.rbicrate");
        reopened.exportBackup(a, bk, "backup-pass".toCharArray());
        Path other = Files.createTempDirectory("v018other");
        xyz.etworks.marshlauncher.LauncherProfiles fresh = new xyz.etworks.marshlauncher.LauncherProfiles(other.resolve("profiles"));
        fresh.createKeystore(xyz.etworks.marshlauncher.MarshintineKeystore.Mode.PASSPHRASE, "newpc-pass".toCharArray());
        UUID imported = fresh.importBackup(bk, "backup-pass".toCharArray());
        check(imported.equals(a) && fresh.keys.get(a) != null, "a backup restores the profile and its key on another computer");
        boolean bad = false; try { fresh.importBackup(bk, "wrong-pass".toCharArray()); } catch (java.io.IOException e) { bad = true; }
        check(bad, "a backup won't open with the wrong passphrase");
        String card = Files.readString(lp.profileDir(a).resolve("card.txt")).trim();
        check(MarshintineFriends.readCard(card).uuid.equals(a), "the launcher's friend card is accepted by the game");
        String[] pk = xyz.etworks.marshlauncher.DiscordOAuth.pkce();
        String url = xyz.etworks.marshlauncher.DiscordOAuth.authorizeUrl(pk[1], "st", 48291);
        check(pk[0].length() >= 43 && url.contains("client_id=1583461947293048834") && url.contains("scope=identify") && url.contains("code_challenge_method=S256")
                && url.contains(java.net.URLEncoder.encode("http://localhost:48291/callback", StandardCharsets.UTF_8)) && !url.contains("secret"), "Discord linking uses PKCE, scope identify and the loopback callback, with no client secret");
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
        check(Base64.getUrlEncoder().withoutPadding().encodeToString(md.digest(pk[0].getBytes(StandardCharsets.US_ASCII))).equals(pk[1]), "the PKCE challenge is S256 of the verifier");
        List<String> win = xyz.etworks.marshlauncher.GameStarter.commandLine(Paths.get("C:/Games/Marshintine"), List.of("--user", "A B"), xyz.etworks.marshlauncher.MarshintinePlatformPaths.Os.WINDOWS, Paths.get("/jdk"));
        check(win.get(0).endsWith("java.exe") && win.stream().noneMatch(x -> x.contains("gradlew")) && win.get(win.size() - 1).equals("A B") && win.contains("xyz.etworks.marshintine.MarshintineSafeLauncher"), "from source on Windows the launcher starts java itself (no Gradle; arguments passed as they are)");
        Path pkg = Files.createTempDirectory("v018pkg"); Files.createDirectories(pkg.resolve("lib")); Files.writeString(pkg.resolve("lib/marshintine.jar"), "x");
        List<String> mac = xyz.etworks.marshlauncher.GameStarter.commandLine(pkg, List.of("--user", "A"), xyz.etworks.marshlauncher.MarshintinePlatformPaths.Os.MACOS, Paths.get("/jdk"));
        check(mac.contains("-XstartOnFirstThread") && mac.contains("xyz.etworks.marshintine.MarshintineSafeLauncher"), "packaged on macOS the game starts with -XstartOnFirstThread");
    }
}
