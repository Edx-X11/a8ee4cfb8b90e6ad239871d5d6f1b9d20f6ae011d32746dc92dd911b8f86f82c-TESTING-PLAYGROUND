package xyz.etworks.marshintine;

import java.nio.file.*;
import java.security.*;
import java.util.*;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;

/**
 * Alpha v0.1.8 in-game social layer: friends, the IRC mesh and co-op, and the SOCIAL screen (F6) with three tabs:
 * CHAT (channels and private messages, unread badges, who is around), FRIENDS (your code and card, add by card or
 * code, realm permissions, block) and REALM (host for friends / open to LAN, joinable friends, direct connect).
 */
final class MarshintineSocialGlue {
    final MarshintineGameApp app;
    MarshintineFriends friends;
    MarshintineIrcMesh mesh;
    MarshintineCoop coop;
    Path profileDir;
    String dataHash = "";
    float pingTimer, stateTimer, poseTimer;
    List<double[]> remoteEntities = List.of();

    // screen state
    boolean open;
    int tab;                       // 0 chat, 1 friends, 2 realm
    String channel = MarshintineIrcMesh.LOBBY;
    final StringBuilder input = new StringBuilder();
    String notice = "";
    boolean publicConfirm;
    UUID blockConfirm;                    // 1-click block: the X next to a name asks once more, then blocks the UUID
    final List<Object[]> peerRects = new ArrayList<>();

    MarshintineSocialGlue(MarshintineGameApp app) { this.app = app; }

    void init(Path gameRoot) {
        MarshintineSession s = MarshintineSession.current;
        if (s == null) s = MarshintineSession.current = MarshintineSession.guest("Highlander", "no session");
        profileDir = s.crate != null && s.crate.getParent() != null ? s.crate.getParent() : MarshintinePlatformPaths.dataFor(gameRoot).resolve("profiles").resolve("guest");
        friends = MarshintineFriends.load(profileDir);
        KeyPair x = null;
        try {
            String xb = System.getenv("MARSHINTINE_X25519_KEY"), xp = System.getenv("MARSHINTINE_X25519_PUB");
            if (xb != null && xp != null) x = new KeyPair(MarshintineFriends.x25519Public(MarshintineIdentity.unb64(xp)), MarshintineFriends.x25519Private(MarshintineIdentity.unb64(xb)));
        } catch (Exception ignored) { }
        mesh = new MarshintineIrcMesh(s, friends, x);
        MarshintineIrcMesh.SCRIPT_EVENTS = (ev, d) -> MarshintineScripting.fire(ev, d);   // :irc_message / :irc_join for scripts
        try { Path card = profileDir.resolve("card.txt"); if (Files.exists(card)) mesh.myCard = Files.readString(card).trim(); } catch (Exception ignored) { }
        for (Map<String, Object> net : MarshintineRbisHost.entries("network").values()) {
            if (net.get("bootstrap") instanceof List<?> l) for (Object o : l) {
                String a = String.valueOf(o); int c = a.lastIndexOf(':');
                if (c > 0) try { mesh.addBootstrap(new java.net.InetSocketAddress(a.substring(0, c), Integer.parseInt(a.substring(c + 1)))); } catch (RuntimeException ignored) { }
            }
        }
        mesh.listeners.add(new MarshintineIrcMesh.Listener() {
            public void line(MarshintineIrcMesh.Line l) {
                if (!l.mine && !l.system && coop.hosting() && l.channel.equalsIgnoreCase(bridgeChannel()) && !l.text.startsWith("[realm] ")) {   // v0.1.20 IRC -> realm
                    String line = "[IRC] " + l.from + ": " + l.text;
                    app.chat.addMessage(line); coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf(line), null); return;
                }
                if (!open && !l.mine && !l.system && !l.channel.equals(MarshintineIrcMesh.LOBBY)) app.chat.addMessage("[" + l.channel + "] " + l.from + ": " + l.text);
            }
        });
        dataHash = MarshintineCoop.dataHash(gameRoot);
        try { MarshintineRbisHost.IRC_SEND = (ch, text) -> mesh.say(ch.startsWith("#") ? ch : "#" + ch, "[script] " + text, false); } catch (LinkageError ignored) { }
        coop = new MarshintineCoop(adapter, s, friends);
        MarshintineItemNames.onChange = (k, v) -> { MarshintineCoop c = coop; if (c != null && (c.hosting() || c.connected())) c.sendKv("iname", k, v); };   /* v0.1.162 item names are shared */
        MarshintineMasonry.onChange = (k, v) -> { MarshintineCoop c = coop; if (c != null && (c.hosting() || c.connected())) c.sendKv("carve", k, v); };   /* v0.1.160 carved blocks are shared */
    }

    final MarshintineCoop.Game adapter = new MarshintineCoop.Game() {
        public String realmName() { return app.activeRealmName == null ? "Realm" : app.activeRealmName; }
        public long seed() { return app.activeRealmSeed; }
        public String dataHash() { return dataHash; }
        public InfiniteChunkWorld world() { return app.chunkWorld; }
        public float worldTime() { return (float) app.worldTicks; }
        public String weather() { return app.weather.current.name(); }
        public void setTimeWeather(float t, String w) {
            app.worldTicks = t; app.worldTime = MarshintineDayCycle.sunPhase(app.worldTicks);
            try { app.weather.current = WeatherSystem.Weather.valueOf(w); } catch (IllegalArgumentException ignored) { }
        }
        public void chat(String line) { app.chat.addMessage(line); bridgeToIrc(line); }
        public List<double[]> entities() {
            List<double[]> l = new ArrayList<>();
            for (MarshintineGameApp.MobEntity m : app.mobs) if (Math.abs(m.x - app.px) < 96 && Math.abs(m.z - app.pz) < 96) l.add(new double[]{m.kind, m.x, m.y, m.z, m.bodyYaw});
            return l;
        }
        public void showEntities(List<double[]> e) { remoteEntities = e; }
        public byte[] loadGuest(UUID u) {
            try { Path f = MarshintineSession.playerFile(realmDir(), u); return Files.exists(f) ? Files.readAllBytes(f) : null; } catch (Exception e) { return null; }
        }
        public void saveGuest(UUID u, byte[] st) {
            try { Path f = MarshintineSession.playerFile(realmDir(), u); Files.createDirectories(f.getParent()); Files.write(f, st); } catch (Exception ignored) { }
        }
        public void teleport(double x, double y, double z) { app.px = x; app.py = y; app.pz = z; app.vx = app.vy = app.vz = 0; app.peakFallY = y; app.wasAirborne = false; }   /* v0.1.120: a /tp mid-fall no longer lands with the old fall's damage */
        // v0.1.13: shared records: display blocks ("disp") and container contents ("chest": 27 ids then 27 counts)
        @Override public void remoteCleared(int x, int y, int z, int oldId, int oldMeta) { app.machines.remoteCleared(x, y, z); }   /* v0.1.253 */
        public void applyKv(String ns, String key, int[] v) {
            if ("disp".equals(ns)) { if (v == null) app.display.data.remove(key); else app.display.data.put(key, v); }
            else if ("iname".equals(ns)) MarshintineItemNames.applyRemote(key, v);   /* v0.1.162 */
            else if ("carve".equals(ns)) { MarshintineMasonry.applyRemote(key, v); try { int[] p = MarshintineMasonry.pos(key); if (MarshintineStorage.keyDimension(key) == MarshintineStorage.dimension) MarshintineMasonryPlay.remesh(app.chunkWorld, p[0], p[2]); } catch (RuntimeException ignored) { } }   /* v0.1.160 */
            else if ("rule".equals(ns) && "difficulty".equals(key)) { GameOptions.serverDifficulty = v != null && v.length == 1 && v[0] >= 0 && v[0] <= 3 ? v[0] : -1; }   // v0.1.34: the server's difficulty, for this visit only
            else if ("gen".equals(ns) && "preset".equals(key) && v != null && v.length == 1) { app.chunkWorld.settings().preset = v[0]; MarshintinePresets.applyTo(app.chunkWorld.settings()); MarshintineTerrainGen.active = app.chunkWorld.settings(); }   // v0.1.20
            else if ("gen".equals(ns) && v != null && v.length == 1) { app.chunkWorld.settings().genVersion = v[0]; MarshintineTerrainGen.active = app.chunkWorld.settings(); }   // v0.1.14: the host's terrain version
            else if ("sort".equals(ns)) MarshintineIndustry.applySort(key, v);   /* v0.1.246 what a sorting gate sorts out */
            else if ("bench".equals(ns)) MarshintineIndustry.applyBench(key, v);   /* v0.1.246 a millwright's bench's recipe */
            else if ("ucity".equals(ns)) MarshintineUndercityPower.applyRemote(key, v);   /* v0.1.254 an Undercity Station's breakers and power */
            else if ("chest".equals(ns)) {
                if (v == null) { app.menu.chestIds.remove(key); app.menu.chestCounts.remove(key); }
                else if (v.length == 54) { app.menu.chestIds.put(key, java.util.Arrays.copyOfRange(v, 0, 27)); app.menu.chestCounts.put(key, java.util.Arrays.copyOfRange(v, 27, 54)); }
            }
        }
        public java.util.Map<String[], int[]> allKv() {
            java.util.Map<String[], int[]> m = new java.util.LinkedHashMap<>();
            m.put(new String[]{"gen", "version"}, new int[]{app.chunkWorld.settings().genVersion});   // v0.1.14: sent first on join
            m.put(new String[]{"gen", "preset"}, new int[]{app.chunkWorld.settings().preset});   // v0.1.20
            m.put(new String[]{"rule", "difficulty"}, new int[]{GameOptions.difficulty});   // v0.1.34: guests play at the host's difficulty
            for (java.util.Map.Entry<String, int[]> e : app.display.data.entrySet()) m.put(new String[]{"disp", e.getKey()}, e.getValue().clone());
            for (java.util.Map.Entry<String, int[]> e : MarshintineMasonry.allRecords().entrySet()) m.put(new String[]{"carve", e.getKey()}, e.getValue());   /* v0.1.160 */
            for (String k : new java.util.ArrayList<>(MarshintineIndustry.SORTS.keySet())) { int[] r = MarshintineIndustry.sortRecord(k); if (r != null) m.put(new String[]{"sort", k}, r); }   /* v0.1.246 */
            for (String k : new java.util.ArrayList<>(MarshintineIndustry.BENCHES.keySet())) { int[] r = MarshintineIndustry.benchRecord(k); if (r != null) m.put(new String[]{"bench", k}, r); }   /* v0.1.246 */
            for (java.util.Map.Entry<String, int[]> e : MarshintineItemNames.allRecords().entrySet()) m.put(new String[]{"iname", e.getKey()}, e.getValue());   /* v0.1.162 */
            for (java.util.Map.Entry<String, int[]> e : MarshintineUndercityPower.allRecords().entrySet()) m.put(new String[]{"ucity", e.getKey()}, e.getValue());   /* v0.1.254 */
            for (java.util.Map.Entry<String, int[]> e : app.menu.chestIds.entrySet()) { if (MarshintineStorage.personal(e.getKey())) continue; int[] c = chestRecord(e.getKey()); if (c != null) m.put(new String[]{"chest", e.getKey()}, c); }
            return m;
        }
    };

    /** A container's contents as one shared record (27 ids then 27 counts), or null. */
    int[] chestRecord(String key) {
        int[] ids = app.menu.chestIds.get(key), cnt = app.menu.chestCounts.get(key);
        if (ids == null || cnt == null || ids.length < 27 || cnt.length < 27) return null;
        int[] r = new int[54]; System.arraycopy(ids, 0, r, 0, 27); System.arraycopy(cnt, 0, r, 27, 27);
        return r;
    }

    /** v0.1.13: tells co-op players that a container's contents changed. */
    void containerChanged(String key) { if (coop != null && !MarshintineStorage.personal(key)) coop.sendKv("chest", key, chestRecord(key)); }
    /** v0.1.246: tells co-op players that a sorting gate's setting or a bench's recipe changed (value null = cleared). */
    void industryChanged(String ns, String key, int[] v) { if (coop != null) coop.sendKv(ns, key, v); }
    /** v0.1.13: tells co-op players that a display block changed. */
    void displayChanged(String key, int[] v) { if (coop != null) coop.sendKv("disp", key, v); }

    Path realmDir() { return MarshintineRealmStorage.getRealmFolder(app.activeRealmName, app.activeRealmSeed); }

    // ------------------------------------------------------------------------------------------

    void tick(float dt) {
        if (coop == null) return;
        poseTimer += dt;
        boolean sendTime = poseTimer >= 1f;
        if (coop.hosting()) coop.hostTick(app.px, app.py, app.pz, app.yaw, app.pitch, sendTime);
        if (coop.connected()) {
            coop.guestTick(app.px, app.py, app.pz, app.yaw, app.pitch, Math.min(8, MarshintineRenderTuning.renderDistance));
            stateTimer += dt;
            if (stateTimer > 10) { stateTimer = 0; byte[] st = playerBytes(); if (st != null) coop.sendState(st); }
        }
        if (sendTime) poseTimer = 0;
        pingTimer += dt;
        if (pingTimer > 15 && mesh.mode != MarshintineIrcMesh.Mode.OFFLINE) {
            pingTimer = 0; mesh.ping();
            if (coop.hosting()) mesh.setStatus("hosting", adapter.realmName(), true, localAddress(), coop.port());
        }
    }

    /** The player's own state as player-file bytes (for the host to keep). */
    byte[] playerBytes() {
        try {
            Path tmp = Files.createTempDirectory("mrsh-state");
            MarshintineSession keep = MarshintineSession.current; MarshintineSession.current = null;
            try {
                MarshintinePlayerData.Player p = new MarshintinePlayerData.Player();
                p.x = app.px; p.y = app.py; p.z = app.pz; p.yaw = app.yaw; p.pitch = app.pitch; p.health = app.playerHealth; p.hunger = app.hungerState.hunger;
                p.saturation = app.hungerState.saturation; p.exhaustion = app.hungerState.exhaustion; p.xp = MarshintineExperience.save();   /* v0.1.253 a guest's saturation and levels come back too */
                System.arraycopy(app.menu.invIds, 0, p.invIds, 0, MarshintinePlayerData.INV_SLOTS); System.arraycopy(app.menu.invCounts, 0, p.invCounts, 0, MarshintinePlayerData.INV_SLOTS);
                System.arraycopy(app.menu.invTags, 0, p.invTags, 0, MarshintinePlayerData.INV_SLOTS);
                System.arraycopy(app.menu.backpackIds, 0, p.backpackIds, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(app.menu.backpackCounts, 0, p.backpackCounts, 0, MarshintinePlayerData.BACKPACK_SLOTS);
                System.arraycopy(app.menu.armorIds, 0, p.armor, 0, 4);
                System.arraycopy(app.menu.backpackTags, 0, p.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(app.menu.armorTags, 0, p.armorTags, 0, 4);   /* maintenance 2027-01-01: enchantments, dyes, books */
                MarshintineStorage.cofferToPlayer(app.menu, p); MarshintineBaubles.toPlayer(app.menu, p);   /* v0.1.112 */    // v0.1.13: the host keeps each guest's own coffer store
                MarshintinePlayerData.writePlayer(tmp, p);
                return Files.readAllBytes(MarshintinePlayerData.legacyPlayerFile(tmp));
            } finally { MarshintineSession.current = keep; }
        } catch (Exception e) { return null; }
    }

    /** Restores inventory and position the host kept for us. */
    void applyPlayerBytes(byte[] st) {
        try {
            Path tmp = Files.createTempDirectory("mrsh-state");
            Files.write(MarshintinePlayerData.legacyPlayerFile(tmp), st);
            MarshintineSession keep = MarshintineSession.current; MarshintineSession.current = null;
            MarshintinePlayerData.Player p;
            try { p = MarshintinePlayerData.readPlayer(tmp); } finally { MarshintineSession.current = keep; }
            if (p == null) return;
            app.px = p.x; app.py = p.y; app.pz = p.z; app.playerHealth = p.health;
            app.hungerState.hunger = Math.max(0, Math.min(20, p.hunger)); app.playerHunger = app.hungerState.hunger;   /* v0.1.253 hunger was kept but never given back */
            if (!Float.isNaN(p.saturation)) app.hungerState.saturation = Math.min(p.saturation, app.hungerState.hunger); else app.hungerState.saturation = Math.min(app.hungerState.saturation, app.hungerState.hunger);
            if (!Float.isNaN(p.exhaustion)) app.hungerState.exhaustion = p.exhaustion;
            if (p.xp != null) MarshintineExperience.load(p.xp);   /* older kept states have no levels: the guest's own stay */
            System.arraycopy(p.invIds, 0, app.menu.invIds, 0, MarshintinePlayerData.INV_SLOTS); System.arraycopy(p.invCounts, 0, app.menu.invCounts, 0, MarshintinePlayerData.INV_SLOTS);
            System.arraycopy(p.invTags, 0, app.menu.invTags, 0, MarshintinePlayerData.INV_SLOTS);
            System.arraycopy(p.backpackIds, 0, app.menu.backpackIds, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(p.backpackCounts, 0, app.menu.backpackCounts, 0, MarshintinePlayerData.BACKPACK_SLOTS);
            System.arraycopy(p.armor, 0, app.menu.armorIds, 0, 4);
            System.arraycopy(p.backpackTags, 0, app.menu.backpackTags, 0, MarshintinePlayerData.BACKPACK_SLOTS); System.arraycopy(p.armorTags, 0, app.menu.armorTags, 0, 4);   /* maintenance 2027-01-01 */
            MarshintineStorage.cofferFromPlayer(app.menu, p); MarshintineBaubles.fromPlayer(app.menu, p);   /* v0.1.112 */ 
        } catch (Exception ignored) { }
    }

    static String localAddress() {
        try (java.net.DatagramSocket s = new java.net.DatagramSocket()) { s.connect(java.net.InetAddress.getByName("192.0.2.1"), 9); return s.getLocalAddress().getHostAddress(); }
        catch (Exception e) { return "127.0.0.1"; }
    }

    // ------------------------------------------------------------------------------------------
    // Hosting and joining
    // ------------------------------------------------------------------------------------------

    String host(boolean lan) {
        try {
            if (!coop.hosting() && app.veil.dimension != MarshintineMistyVeil.OVERWORLD) return "RETURN TO THE HIGHLANDS BEFORE HOSTING: CO-OP ONLY RUNS THERE";   /* v0.1.121: the gates refuse co-op players, but hosting could start in the Veil, the Hollow or the Sky */
            if (!coop.hosting()) coop.host(MarshintineCoop.PORT);
            coop.openToLan = lan;
            if (lan) MarshintineMultiplayer.startBeacon(adapter.realmName(), coop.port());   // v0.1.20: show up in other players' MULTIPLAYER list
            if (mesh.mode == MarshintineIrcMesh.Mode.OFFLINE && lan) mesh.setMode(MarshintineIrcMesh.Mode.FRIENDS_ONLY, null);
            mesh.setStatus("hosting", adapter.realmName(), true, localAddress(), coop.port());
            return (lan ? "OPEN TO LAN" : "OPEN TO FRIENDS") + " ON PORT " + coop.port();
        } catch (Exception e) { return "COULD NOT HOST: " + e.getMessage(); }
    }

    String join(String host, int port) {
        lastHost = host; lastPort = port;   // v0.1.20 /rejoin
        String err = coop.join(host, port, dataHash);
        if (err != null) return "JOIN FAILED: " + err;
        app.saveForCoop();
        app.activeRealmName = "coop_" + coop.welcomeRealm.replaceAll("[^A-Za-z0-9_ -]", "");
        app.activeRealmSeed = coop.welcomeSeed;
        app.worldLifecycle.initRealm(app.worldLifecycle.projectFor(coop.welcomeSeed));
        app.chunkWorld.changeListener = (x, y, z, id, meta) -> { if (!coop.applyingRemote) coop.requestBlock(x, y, z, id, meta); };
        if (coop.welcomeState != null) applyPlayerBytes(coop.welcomeState);
        app.menu.screen = BetaMenuSystem.Screen.IN_GAME;
        return "JOINED " + coop.welcomeRealm.toUpperCase() + " AS " + coop.myPerm;
    }

    /** Chat lines and host commands while in co-op. Returns a reply, "" when sent, or null when not ours. */
    String chatHook(String raw) {
        if (raw.startsWith("/")) {
            String c = raw.trim().split("\\s+")[0].toLowerCase(Locale.ROOT);
            if (c.equals("/host")) return host(raw.contains("lan"));
            if (c.equals("/join")) { String[] w = raw.trim().split("\\s+"); if (w.length < 2) return "USAGE: /JOIN HOST[:PORT]"; String h = w[1]; int port = MarshintineCoop.PORT; int i = h.lastIndexOf(':'); if (i > 0) { port = Integer.parseInt(h.substring(i + 1)); h = h.substring(0, i); } return join(h, port); }
            if (c.equals("/leave") && coop.connected()) { coop.leave(); return "LEFT THE REALM"; }
            if (c.equals("/rejoin")) { if (lastHost == null) return "NO REALM TO REJOIN"; if (coop.connected()) coop.leave(); return join(lastHost, lastPort); }   // v0.1.20
            if (c.equals("/friend")) return friendCommand(raw);
            if (c.equals("/waystone") || c.equals("/waystation")) return MarshintineWaystations.command(app, raw);   /* v0.1.146 */
            if (c.equals("/iapi")) { java.util.List<String> r = MarshintineBratGlue.report(); for (int i = 1; i < r.size(); i++) app.chat.addMessage(r.get(i).toUpperCase(Locale.ROOT)); return r.get(0).toUpperCase(Locale.ROOT); }   /* v0.1.148 BratRBI-iAPI mods */
            if ((c.equals("/me") || c.equals("/msg") || c.equals("/tell") || c.equals("/w")) && (coop.connected() || coop.hosting())) return coopChatCommand(c, raw);   // v0.1.20
            if (coop.hosting() && (c.equals("/list") || c.equals("/kick") || c.equals("/ban") || c.equals("/pardon") || c.equals("/whitelist") || c.equals("/tp") && raw.trim().split("\\s+").length >= 2 && !raw.trim().split("\\s+")[1].matches("-?\\d.*")))
                return coop.command(raw, new double[]{app.px, app.py, app.pz});
            return null;
        }
        if (coop.connected()) { coop.sendChat(raw); return ""; }
        if (coop.hosting()) { String full = "<" + app.playerName + "> " + raw; app.chat.addMessage(full); coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf(full), null); return ""; }
        return null;
    }

    /** v0.1.20: /me and /msg inside a co-op realm (outside one they go to the chat mesh as before). */
    String coopChatCommand(String c, String raw) {
        String[] w = raw.trim().split("\\s+", 3);
        if (c.equals("/me")) {
            String text = raw.trim().length() > 3 ? raw.trim().substring(3).trim() : "";
            if (text.isEmpty()) return "USAGE: /ME <ACTION>";
            String line = "* " + app.playerName + " " + text;
            if (coop.hosting()) { app.chat.addMessage(line); coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf(line), null); } else coop.sendChat("\u0001ME " + text);
            return "";
        }
        if (w.length < 3) return "USAGE: /MSG <NAME> <TEXT>";
        if (coop.connected()) { coop.whisper(w[1], w[2]); return ""; }
        MarshintineCoop.Remote r = coop.byName(w[1]);
        if (r == null) return "NOBODY CALLED " + w[1].toUpperCase(java.util.Locale.ROOT) + " IS HERE";
        String line = "[" + app.playerName + " -> " + r.name + "] " + w[2];
        r.conn.send(MarshintineCoop.CHAT, MarshintineCoop.utf(line)); app.chat.addMessage(line);
        return "";
    }

    /** v0.1.20: tells everyone in the realm that this player earned an advancement or died. */
    void advancementEarned(MarshintineCompendium.Adv a) { announce("made the advancement [" + a.title() + "]"); }
    void playerDied(String cause) { announce("died: " + cause.toLowerCase(java.util.Locale.ROOT)); }
    /** "* name text" to everyone; a guest's line goes through the host, which puts the guest's own name on it. */
    void announce(String text) {
        if (coop.hosting()) coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf("* " + app.playerName + " " + text), null);
        else if (coop.connected()) coop.sendChat("\u0001ME " + text);
    }

    /** v0.1.20: a hosted realm's chat is bridged both ways with this mesh channel while chat is switched on. */
    String bridgeChannel() { return MarshintineIrcBridge.channelFor(adapter.realmName()); }
    void bridgeToIrc(String line) {
        if (!coop.hosting() || mesh.mode == MarshintineIrcMesh.Mode.OFFLINE || line.startsWith("[IRC] ")) return;
        try { mesh.say(bridgeChannel(), "[realm] " + line, false); } catch (RuntimeException ignored) { }
    }

    /** v0.1.20: the player list (hold Tab in a shared realm). */
    void renderTabList(BetaMenuSystem m, int w, int h) {
        if (!(coop.hosting() || coop.connected())) return;
        java.util.List<String[]> l = coop.hosting() ? coop.rosterNow() : coop.roster;
        MarshintineMultiplayer.panel(w / 2f - 170, 40, w / 2f + 170, 70 + l.size() * 20, 0.06f, 0.04f, 0.08f, 0.82f);
        MarshintineMultiplayer.txt(m, w / 2f - 160, 48, "IN THIS REALM (" + l.size() + ")", 1.3f, 0.96f, 0.6f, 0.8f);
        for (int i = 0; i < l.size(); i++) {
            MarshintineMultiplayer.txt(m, w / 2f - 160, 70 + i * 20, l.get(i)[0].toUpperCase(java.util.Locale.ROOT), 1.2f, 1f, 1f, 1f);
            MarshintineMultiplayer.txt(m, w / 2f + 90, 70 + i * 20, l.get(i)[1], 1.1f, 0.7f, 0.95f, 0.7f);
        }
    }

    String lastHost; int lastPort;

    String friendCommand(String raw) {
        String[] w = raw.trim().split("\\s+", 3);
        if (w.length >= 3 && w[1].equalsIgnoreCase("add")) return addFriend(w[2]);
        if (w.length >= 2 && w[1].equalsIgnoreCase("card")) { String card = myCard(); if (card != null) { glfwSetClipboardString(app.windowHandle, card); return "YOUR FRIEND CARD IS ON THE CLIPBOARD"; } return "NO CARD WITHOUT A PROFILE"; }
        return "USAGE: /FRIEND ADD <CARD OR CODE>, /FRIEND CARD";
    }

    String myCard() {
        // a card has to be signed by the profile key, which only the launcher holds: it writes card.txt next to the crate
        try { Path c = profileDir.resolve("card.txt"); return Files.exists(c) ? Files.readString(c).trim() : null; } catch (Exception e) { return null; }
    }

    String addFriend(String s) {
        s = s.trim();
        try {
            if (s.startsWith("MRSHCARD1:")) {
                MarshintineFriends.Friend f = MarshintineFriends.readCard(s);
                if (f.uuid.equals(MarshintineSession.current.uuid())) return "THAT IS YOUR OWN CARD";
                friends.add(f); friends.save(profileDir); return "ADDED " + f.display().toUpperCase() + " AS A FRIEND";
            }
            if (MarshintineFriends.validCode(s)) {
                for (MarshintineIrcMesh.Peer p : mesh.peers.values()) {
                    if (!MarshintineFriends.friendCode(MarshintineIdentity.publicKey(p.idKey)).equalsIgnoreCase(s)) continue;
                    MarshintineFriends.Friend f = new MarshintineFriends.Friend();
                    f.uuid = p.uuid; f.name = p.name; f.tag = MarshintineIdentity.discriminator(p.uuid); f.publicKey = MarshintineIdentity.b64(p.idKey);
                    f.x25519 = MarshintineIdentity.b64(p.x25519); f.added = java.time.Instant.now().toString();
                    friends.add(f); friends.save(profileDir); return "ADDED " + f.display().toUpperCase() + " AS A FRIEND";
                }
                return "NOBODY WITH THAT CODE IS ON THE CHAT MESH RIGHT NOW (THEY NEED TO BE ONLINE)";
            }
            return "THAT IS NOT A FRIEND CARD OR CODE";
        } catch (Exception e) { return "BAD CARD: " + e.getMessage().toUpperCase(Locale.ROOT); }
    }

    // ------------------------------------------------------------------------------------------
    // The SOCIAL screen
    // ------------------------------------------------------------------------------------------

    void toggle() {
        open = !open;
        boolean inGame = app.menu == null || app.menu.screen == BetaMenuSystem.Screen.IN_GAME;   // from the title or pause menu the cursor stays free
        app.cursorLocked = !open && inGame;
        glfwSetInputMode(app.windowHandle, GLFW_CURSOR, open || !inGame ? GLFW_CURSOR_NORMAL : GLFW_CURSOR_DISABLED);
        app.firstMouse = true;
        if (open) mesh.unread.remove(channel);
    }

    void typeChar(int cp) { if (open && cp >= 32 && cp < 127 && input.length() < 240) input.append((char) cp); }

    /** Keys while the screen is open. Returns true when used. */
    boolean key(int key) {
        if (!open) return false;
        switch (key) {
            case GLFW_KEY_ESCAPE, GLFW_KEY_F6 -> toggle();
            case GLFW_KEY_BACKSPACE -> { if (input.length() > 0) input.setLength(input.length() - 1); }
            case GLFW_KEY_TAB -> tab = (tab + 1) % 3;
            case GLFW_KEY_ENTER -> submit();
            case GLFW_KEY_V -> { if (glfwGetKey(app.windowHandle, GLFW_KEY_LEFT_CONTROL) == GLFW_PRESS) { String c = glfwGetClipboardString(app.windowHandle); if (c != null) input.append(c.replaceAll("[\\r\\n]", " "), 0, Math.min(c.length(), 1200)); } }
            default -> { return true; }
        }
        return true;
    }

    void submit() {
        String line = input.toString().trim(); input.setLength(0);
        if (line.isEmpty()) return;
        if (tab == 0) {
            if (mesh.command(channel, line, app.activeRealmSeed)) { if (line.startsWith("/block") || line.startsWith("/unblock")) save(); }
            else {
                if (channel.startsWith("@")) mesh.whisper(channel.substring(1), line); else mesh.say(channel, line, false);
            }
        } else if (tab == 1) notice = addFriend(line);
        else {
            String h = line; int port = MarshintineCoop.PORT, i = h.lastIndexOf(':');
            try { if (i > 0) { port = Integer.parseInt(h.substring(i + 1)); h = h.substring(0, i); } notice = join(h, port); if (coop.connected()) toggle(); } catch (NumberFormatException e) { notice = "BAD ADDRESS"; }
        }
    }

    /** Mouse clicks (tabs, channel list, mode buttons, friend rows, join buttons). */
    boolean click(double mx, double my, int w, int h) {
        if (!open) return false;
        int x0 = w / 2 - 330, y0 = h / 2 - 210;
        for (int t = 0; t < 3; t++) if (in(mx, my, x0 + 10 + t * 110, y0 + 8, 100, 24)) { tab = t; return true; }
        if (tab == 0) {
            String[] modes = {"OFFLINE", "FRIENDS", "PUBLIC"};
            for (int i = 0; i < 3; i++) if (in(mx, my, x0 + 360 + i * 95, y0 + 8, 90, 24)) {
                MarshintineIrcMesh.Mode m = MarshintineIrcMesh.Mode.values()[i];
                if (m == MarshintineIrcMesh.Mode.PUBLIC && !publicConfirm) { publicConfirm = true; notice = "PUBLIC: ANYONE ON THE MESH CAN SEE #GLOBAL AND YOUR NAME. CLICK AGAIN TO CONFIRM."; return true; }
                publicConfirm = false; mesh.setMode(m, null); notice = "CHAT: " + modes[i]; return true;
            }
            List<String> chans = channels();
            for (int i = 0; i < chans.size(); i++) if (in(mx, my, x0 + 10, y0 + 44 + i * 22, 130, 20)) { channel = chans.get(i); mesh.unread.remove(channel); return true; }
            if (in(mx, my, x0 + 10, y0 + 420 - 66, 130, 20)) { mesh.filterWords = !mesh.filterWords; notice = "WORD FILTER " + (mesh.filterWords ? "ON" : "OFF"); return true; }
            for (Object[] r : peerRects) if (in(mx, my, (int) r[0], (int) r[1], 14, 12)) {
                MarshintineIrcMesh.Peer p = (MarshintineIrcMesh.Peer) r[2];
                if (!p.uuid.equals(blockConfirm)) { blockConfirm = p.uuid; notice = "CLICK X AGAIN TO BLOCK " + p.display().toUpperCase(Locale.ROOT); return true; }
                friends.block(p.uuid, p.name); save(); mesh.peers.remove(p.uuid); blockConfirm = null; notice = "BLOCKED " + p.display().toUpperCase(Locale.ROOT) + " (BLOCKED.RBIS)"; return true;
            }
            // chips in the visible lines
            for (int[] r : chipRects) if (in(mx, my, r[0], r[1], r[2], r[3])) { String[] c = chipVals.get(r[4]); notice = c[0].equals("seed") ? "SEED " + c[1] + " (COPIED)" : addFriend(c[1]); if (c[0].equals("seed")) glfwSetClipboardString(app.windowHandle, c[1]); return true; }
        } else if (tab == 1) {
            int i = 0;
            for (MarshintineFriends.Friend f : new ArrayList<>(friends.friends.values())) {
                int ry = y0 + 120 + i * 24;
                if (in(mx, my, x0 + 420, ry, 90, 20)) { f.permission = MarshintineFriends.Permission.values()[(f.permission.ordinal() + 1) % 3]; save(); return true; }
                if (in(mx, my, x0 + 520, ry, 60, 20)) { channel = "@" + f.name; tab = 0; return true; }
                if (in(mx, my, x0 + 590, ry, 60, 20)) { friends.remove(f.uuid); save(); return true; }
                i++;
            }
        } else {
            if (in(mx, my, x0 + 20, y0 + 50, 200, 26)) { notice = host(false); return true; }
            if (in(mx, my, x0 + 230, y0 + 50, 200, 26)) { notice = host(true); return true; }
            if (in(mx, my, x0 + 440, y0 + 50, 200, 26)) { if (coop.hosting()) { coop.stopHosting(); notice = "STOPPED HOSTING"; } else if (coop.connected()) { coop.leave(); notice = "LEFT"; } return true; }
            int i = 0;
            for (MarshintineIrcMesh.Peer p : mesh.peers.values()) {
                if (!p.joinable) continue;
                if (in(mx, my, x0 + 520, y0 + 120 + i * 24, 110, 20)) { notice = join(p.joinHost, p.joinPort); if (coop.connected()) toggle(); return true; }
                i++;
            }
        }
        return true;
    }

    void save() { try { friends.save(profileDir); } catch (Exception e) { notice = "COULD NOT SAVE FRIENDS"; } }

    static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    List<String> channels() {
        List<String> l = new ArrayList<>(new TreeSet<>(mesh.joined));
        for (String k : mesh.history.keySet()) if (k.startsWith("@") && !l.contains(k)) l.add(k);
        if (!l.contains(channel)) l.add(channel);
        return l;
    }

    final List<int[]> chipRects = new ArrayList<>();
    final List<String[]> chipVals = new ArrayList<>();

    /** The title and pause menus' IRC CHAT button: opens the chat tab. */
    void openChat() { tab = 0; if (!open) toggle(); }

    void render(BetaMenuSystem m, int w, int h) {
        if (!open) return;
        int x0 = w / 2 - 330, y0 = h / 2 - 210, pw = 660, ph = 420;
        glDisable(GL_TEXTURE_2D);
        glColor3f(0.12f, 0.09f, 0.15f); BetaMenuSystem.fillRect(x0, y0, pw, ph);
        String[] tabs = {"CHAT", "FRIENDS", "REALM"};
        for (int t = 0; t < 3; t++) {
            glColor3f(t == tab ? 0.62f : 0.22f, t == tab ? 0.28f : 0.17f, t == tab ? 0.45f : 0.26f); BetaMenuSystem.fillRect(x0 + 10 + t * 110, y0 + 8, 100, 24);
            int unread = 0; if (t == 0) for (int u : mesh.unread.values()) unread += u;
            m.drawText(x0 + 18 + t * 110, y0 + 14, tabs[t] + (unread > 0 ? " (" + unread + ")" : ""), 1.3f, 0.99f, 0.96f, 0.98f);
        }
        MarshintineSession s = MarshintineSession.current;
        m.drawText(x0 + 10, y0 + ph - 18, (s == null ? "" : s.display().toUpperCase(Locale.ROOT)) + "   " + notice, 1.1f, 0.8f, 0.7f, 0.85f);
        if (tab == 0) renderChat(m, x0, y0, pw, ph);
        else if (tab == 1) renderFriends(m, x0, y0);
        else renderRealm(m, x0, y0);
        // input line
        glDisable(GL_TEXTURE_2D); glColor3f(0.06f, 0.05f, 0.08f); BetaMenuSystem.fillRect(x0 + 10, y0 + ph - 46, pw - 20, 24);
        String hint = tab == 0 ? "SAY SOMETHING (/ME /MSG /JOIN /WHO /BLOCK /SEED /CARD)" : tab == 1 ? "PASTE A FRIEND CARD OR TYPE A FRIEND CODE (CTRL+V)" : "DIRECT CONNECT: HOST[:PORT]";
        String shown = input.length() == 0 ? hint : input.substring(Math.max(0, input.length() - 95)) + "_";
        m.drawText(x0 + 16, y0 + ph - 40, shown, 1.2f, input.length() == 0 ? 0.5f : 0.98f, input.length() == 0 ? 0.45f : 0.96f, input.length() == 0 ? 0.55f : 0.98f);
    }

    void renderChat(BetaMenuSystem m, int x0, int y0, int pw, int ph) {
        String[] modes = {"OFFLINE", "FRIENDS", "PUBLIC"};
        for (int i = 0; i < 3; i++) {
            boolean on = mesh.mode.ordinal() == i;
            glDisable(GL_TEXTURE_2D); glColor3f(on ? 0.30f : 0.18f, on ? 0.55f : 0.15f, on ? 0.35f : 0.22f); BetaMenuSystem.fillRect(x0 + 360 + i * 95, y0 + 8, 90, 24);
            m.drawText(x0 + 368 + i * 95, y0 + 14, modes[i], 1.2f, 0.95f, 0.95f, 0.95f);
        }
        List<String> chans = channels();
        for (int i = 0; i < chans.size(); i++) {
            String c = chans.get(i); int u = mesh.unread.getOrDefault(c, 0);
            glDisable(GL_TEXTURE_2D); glColor3f(c.equals(channel) ? 0.35f : 0.18f, 0.16f, c.equals(channel) ? 0.42f : 0.24f); BetaMenuSystem.fillRect(x0 + 10, y0 + 44 + i * 22, 130, 20);
            m.drawText(x0 + 14, y0 + 49 + i * 22, c.toUpperCase(Locale.ROOT) + (u > 0 ? " " + u : ""), 1.1f, 0.95f, 0.9f, 0.96f);
        }
        // who is around
        int py = y0 + 60 + chans.size() * 22;
        m.drawText(x0 + 14, py, "AROUND (" + mesh.peers.size() + ")", 1.1f, 0.7f, 0.65f, 0.75f);
        int i = 0;
        peerRects.clear();
        for (MarshintineIrcMesh.Peer p : mesh.peers.values()) {
            if (i > 10) break;
            boolean fr = friends.isFriend(p.uuid);
            int by = py + 14 + i * 14;
            glDisable(GL_TEXTURE_2D); glColor3f(p.uuid.equals(blockConfirm) ? 0.75f : 0.32f, 0.14f, 0.18f); BetaMenuSystem.fillRect(x0 + 124, by, 14, 12);
            m.drawText(x0 + 127, by + 2, "X", 0.9f, 1f, 0.85f, 0.85f);
            peerRects.add(new Object[]{x0 + 124, by, p});
            m.drawText(x0 + 14, py + 16 + i * 14, (fr ? "* " : "  ") + p.name.toUpperCase(Locale.ROOT) + (p.discord.isEmpty() ? "" : " [D]") + (p.joinable ? " [JOIN]" : ""), 1.0f, fr ? 0.6f : p.discord.isEmpty() ? 0.85f : 0.55f, fr ? 0.95f : p.discord.isEmpty() ? 0.85f : 0.6f, p.discord.isEmpty() ? 0.7f : 0.98f);
            i++;
        }
        glDisable(GL_TEXTURE_2D); glColor3f(0.18f, 0.15f, 0.22f); BetaMenuSystem.fillRect(x0 + 10, y0 + ph - 66, 130, 20);
        m.drawText(x0 + 14, y0 + ph - 61, "WORD FILTER: " + (mesh.filterWords ? "ON" : "OFF"), 1.0f, 0.9f, 0.85f, 0.95f);
        mesh.unread.remove(channel);
        List<MarshintineIrcMesh.Line> lines = mesh.history.getOrDefault(channel, List.of());
        int n = Math.min(lines.size(), 21), ly = y0 + 44;
        chipRects.clear(); chipVals.clear();
        for (int k = lines.size() - n; k < lines.size(); k++) {
            MarshintineIrcMesh.Line l = lines.get(k);
            String t = l.system ? "* " + l.text : l.action ? "* " + l.from + " " + l.text : "<" + l.from + "> " + l.text;
            if (t.length() > 78) t = t.substring(0, 75) + "...";
            m.drawText(x0 + 150, ly, t.toUpperCase(Locale.ROOT), 1.1f, l.system ? 0.65f : l.mine ? 0.98f : 0.9f, l.system ? 0.62f : l.mine ? 0.75f : 0.9f, l.system ? 0.7f : l.mine ? 0.9f : 0.9f);
            for (String[] chip : MarshintineIrcMesh.chips(l.text)) {
                int cx = x0 + pw - 120;
                glDisable(GL_TEXTURE_2D); glColor3f(0.25f, 0.45f, 0.55f); BetaMenuSystem.fillRect(cx, ly - 3, 100, 15);
                m.drawText(cx + 4, ly, chip[0].equals("seed") ? "SEED " + chip[1] : "ADD FRIEND", 1.0f, 1f, 1f, 1f);
                chipRects.add(new int[]{cx, ly - 3, 100, 15, chipVals.size()}); chipVals.add(chip);
            }
            ly += 15;
        }
    }

    void renderFriends(BetaMenuSystem m, int x0, int y0) {
        MarshintineSession s = MarshintineSession.current;
        m.drawText(x0 + 20, y0 + 50, "YOUR FRIEND CODE: " + MarshintineFriends.friendCode(s.profile.publicKey), 1.4f, 0.98f, 0.75f, 0.88f);
        m.drawText(x0 + 20, y0 + 72, myCard() != null ? "/FRIEND CARD COPIES YOUR CARD (MADE BY MARSHLAUNCHER)" : "START FROM MARSHLAUNCHER FOR A FRIEND CARD", 1.1f, 0.75f, 0.7f, 0.8f);
        m.drawText(x0 + 20, y0 + 96, "FRIENDS (" + friends.friends.size() + ")      CLICK PERMISSION TO CHANGE IT", 1.2f, 0.85f, 0.8f, 0.9f);
        int i = 0;
        for (MarshintineFriends.Friend f : friends.friends.values()) {
            int ry = y0 + 120 + i * 24;
            MarshintineIrcMesh.Peer p = mesh.peers.get(f.uuid);
            m.drawText(x0 + 24, ry + 5, f.display().toUpperCase(Locale.ROOT) + (p != null ? "  (" + p.status.toUpperCase(Locale.ROOT) + ")" : "  (OFFLINE)"), 1.2f, p != null ? 0.6f : 0.75f, p != null ? 0.95f : 0.72f, 0.75f);
            String[] b = {f.permission.name(), "MSG", "REMOVE"}; int[] bx = {420, 520, 590}, bw = {90, 60, 60};
            for (int k = 0; k < 3; k++) { glDisable(GL_TEXTURE_2D); glColor3f(0.24f, 0.18f, 0.30f); BetaMenuSystem.fillRect(x0 + bx[k], ry, bw[k], 20); m.drawText(x0 + bx[k] + 5, ry + 5, b[k], 1.05f, 0.95f, 0.9f, 0.95f); }
            i++;
        }
        if (!friends.blocked.isEmpty()) m.drawText(x0 + 20, y0 + 130 + i * 24, "BLOCKED: " + String.join(", ", friends.blocked.values()).toUpperCase(Locale.ROOT), 1.05f, 0.8f, 0.5f, 0.5f);
    }

    void renderRealm(BetaMenuSystem m, int x0, int y0) {
        String[] b = {"OPEN TO FRIENDS", "OPEN TO LAN", coop.hosting() ? "STOP HOSTING" : coop.connected() ? "LEAVE REALM" : "-"};
        for (int k = 0; k < 3; k++) { glDisable(GL_TEXTURE_2D); glColor3f(0.30f, 0.20f, 0.38f); BetaMenuSystem.fillRect(x0 + 20 + k * 210, y0 + 50, 200, 26); m.drawText(x0 + 28 + k * 210, y0 + 58, b[k], 1.3f, 0.98f, 0.95f, 0.98f); }
        String st = coop.hosting() ? "HOSTING ON PORT " + coop.port() + " (" + coop.players.size() + " GUESTS)" : coop.connected() ? "IN " + coop.welcomeRealm.toUpperCase(Locale.ROOT) + " AS " + coop.myPerm : "NOT IN CO-OP";
        m.drawText(x0 + 20, y0 + 90, st, 1.2f, 0.8f, 0.85f, 0.95f);
        m.drawText(x0 + 20, y0 + 104, "FRIENDS' REALMS YOU CAN JOIN (CHAT MUST BE ON):", 1.1f, 0.7f, 0.65f, 0.75f);
        int i = 0;
        for (MarshintineIrcMesh.Peer p : mesh.peers.values()) {
            if (!p.joinable) continue;
            int ry = y0 + 120 + i * 24;
            m.drawText(x0 + 24, ry + 5, p.name.toUpperCase(Locale.ROOT) + " - " + p.realm.toUpperCase(Locale.ROOT) + " (" + p.joinHost + ":" + p.joinPort + ")", 1.15f, 0.9f, 0.9f, 0.9f);
            glDisable(GL_TEXTURE_2D); glColor3f(0.25f, 0.5f, 0.3f); BetaMenuSystem.fillRect(x0 + 520, ry, 110, 20); m.drawText(x0 + 540, ry + 5, "JOIN", 1.2f, 1f, 1f, 1f);
            i++;
        }
        if (coop.hosting()) { int k = 0; for (MarshintineCoop.Remote r : coop.players.values()) m.drawText(x0 + 24, y0 + 300 + k++ * 14, r.name.toUpperCase(Locale.ROOT) + " - " + r.perm, 1.05f, 0.8f, 0.8f, 0.9f); }
    }

    // ------------------------------------------------------------------------------------------
    // Other players in the world
    // ------------------------------------------------------------------------------------------

    /** Draws co-op avatars (a simple figure in the player's colour) and the creatures the host sends. */
    void renderWorld() {
        if (coop == null || (!coop.hosting() && !coop.connected())) return;
        glPushAttrib(GL_ENABLE_BIT | GL_CURRENT_BIT);
        glDisable(GL_TEXTURE_2D);
        for (MarshintineCoop.Remote r : coop.players.values()) {
            if (System.currentTimeMillis() - r.lastPose > 5000) continue;
            float hue = (r.uuid.hashCode() & 0xFF) / 255f;
            glPushMatrix(); glTranslated(r.x, r.y, r.z); glRotatef(-r.yaw, 0, 1, 0);
            glColor3f(0.4f + hue * 0.5f, 0.35f, 0.7f - hue * 0.4f); MarshintineMachinesGlue.cubeQuads(-0.25f, 0.7f, -0.13f, 0.25f, 1.45f, 0.13f);     // body
            glColor3f(0.85f, 0.72f, 0.62f); MarshintineMachinesGlue.cubeQuads(-0.22f, 1.45f, -0.22f, 0.22f, 1.88f, 0.22f);                         // head
            glColor3f(0.25f, 0.22f, 0.35f); MarshintineMachinesGlue.cubeQuads(-0.24f, 0f, -0.12f, -0.01f, 0.7f, 0.12f); MarshintineMachinesGlue.cubeQuads(0.01f, 0f, -0.12f, 0.24f, 0.7f, 0.12f);
            glPopMatrix();
        }
        if (coop.connected()) for (double[] e : remoteEntities) {
            float[] c = MarshintineHostiles.isHostile((int) e[0]) ? MarshintineMachinesGlue.kindColour((int) e[0]) : new float[]{0.92f, 0.92f, 0.88f};
            glColor3f(c[0], c[1], c[2]);
            glPushMatrix(); glTranslated(e[1], e[2], e[3]); MarshintineMachinesGlue.cubeQuads(-0.35f, 0.3f, -0.5f, 0.35f, 1.0f, 0.5f); glPopMatrix();
        }
        glPopAttrib();
        glColor3f(1f, 1f, 1f);
    }

    /** Name tags over the avatars, drawn in the HUD pass (projected from the camera). */
    void renderNameTags(BetaMenuSystem m, int w, int h, double eyeY, double fovDeg) {
        if (coop == null || (!coop.hosting() && !coop.connected())) return;
        double yr = Math.toRadians(app.yaw), pr = Math.toRadians(app.pitch), f = 1 / Math.tan(Math.toRadians(fovDeg) / 2);
        for (MarshintineCoop.Remote r : coop.players.values()) {
            if (System.currentTimeMillis() - r.lastPose > 5000) continue;
            double dx = r.x - app.px, dy = r.y + 2.1 - eyeY, dz = r.z - app.pz;
            double x1 = dx * Math.cos(yr) + dz * Math.sin(yr), z1 = -dx * Math.sin(yr) + dz * Math.cos(yr);
            double y2 = dy * Math.cos(pr) + z1 * Math.sin(pr), z2 = -dy * Math.sin(pr) + z1 * Math.cos(pr);
            double depth = -z2;
            if (depth < 0.3 || depth > 64) continue;
            double sx = w / 2.0 + x1 / depth * f * h / 2.0, sy = h / 2.0 - y2 / depth * f * h / 2.0;
            String n = r.name.toUpperCase(Locale.ROOT);
            glDisable(GL_TEXTURE_2D); glColor3f(0.05f, 0.04f, 0.06f); BetaMenuSystem.fillRect((int) sx - n.length() * 4 - 4, (int) sy - 4, n.length() * 8 + 8, 16);
            m.drawText((int) sx - n.length() * 4, (int) sy, n, 1.3f, 1f, 1f, 1f);
        }
    }
}
