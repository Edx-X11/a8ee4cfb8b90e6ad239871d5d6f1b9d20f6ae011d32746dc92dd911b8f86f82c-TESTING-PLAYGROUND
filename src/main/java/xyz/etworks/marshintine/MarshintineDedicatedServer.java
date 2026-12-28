package xyz.etworks.marshintine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Headless realm server ({@code --server}): no window, no OpenGL, no sound. It loads one realm, hosts it for co-op
 * players on the usual co-op port and keeps it saved. A web panel ({@link MarshintineServerPanel}) and the console
 * (stdin) run it.
 *
 * <pre>java -cp ... xyz.etworks.marshintine.MarshintineSafeLauncher --server [--realm NAME] [--seed SEED]
 *     [--port 48320] [--panel 25580] [--panel-public] [--open] [--no-panel]</pre>
 *
 * Who may join: the server profile's friends (with their permission), or anyone as a visitor with {@code --open}.
 * Container contents and display blocks are shared records exactly as in co-op, and are saved into world.dat with the
 * same fields the game uses, so a server realm opens in single player and back without losing anything.
 *
 * <p>Creatures are not simulated on the server yet: players see the terrain, each other, blocks, containers and
 * time of day, but no mobs.
 */
public final class MarshintineDedicatedServer {
    public static final int DEFAULT_PANEL_PORT = 25580;
    static final int TPS = 20;
    static final float AUTOSAVE_SECONDS = 300f, UNLOAD_SECONDS = 30f;
    static final int KEEP_RADIUS_CHUNKS = 12;
    /** v0.1.33: the settings file (max players, MOTD, whitelist, view distance, autosave); defaults when none. */
    final MarshintineServerProperties props;
    final java.util.Set<UUID> greeted = java.util.concurrent.ConcurrentHashMap.newKeySet();

    final Path gameRoot;
    final String realmName;
    final long seed;
    final int port, panelPort;
    final boolean open, panelPublic;
    final InfiniteChunkWorld world = new InfiniteChunkWorld();
    final MarshintineSession me;
    final MarshintineCoop coop;
    final String dataHash;
    MarshintinePlayerData.World saved;
    double worldTicks;
    String weather = "CLEAR";
    float weatherTimer = 600f;
    final Map<String, int[]> chestIds = new LinkedHashMap<>(), chestCounts = new LinkedHashMap<>(), display = new LinkedHashMap<>();
    final long startedMs = System.currentTimeMillis();
    volatile boolean running = true;
    volatile long lastSaveMs;
    final Deque<String> log = new ArrayDeque<>();
    final java.util.concurrent.ConcurrentLinkedQueue<Runnable> tasks = new java.util.concurrent.ConcurrentLinkedQueue<>();
    MarshintineServerPanel panel;
    final java.util.Random rng = new java.util.Random();
    /** v0.1.167: plugins (null when switched off), the realm's game rules, operators, updates, chat and idle checks. */
    MarshintinePluginManager plugins;
    MarshintineGameRules rules = new MarshintineGameRules();
    volatile MarshintineServerUpdater.Release newer;
    volatile long nextUpdateCheckMs;
    volatile Thread serverThread;
    final Map<UUID, Long> lastChatMs = new java.util.concurrent.ConcurrentHashMap<>();
    final Map<UUID, double[]> lastSeen = new HashMap<>();
    final java.util.Set<UUID> present = new java.util.HashSet<>();
    /** v0.1.167: the exit code that asks the start scripts to start the server again. */
    public static final int RESTART_CODE = 3;
    volatile int exitCode = 0;
    /** v0.1.167: automatic port forwarding (UPnP), started by main() when upnp is on. */
    MarshintinePortForward portForward;
    long idleTicks;

    /** Settings from the command line. */
    public record Options(String realm, String seed, int port, int panelPort, boolean open, boolean panelPublic, boolean panel) {
        public static Options parse(String[] args) {
            String realm = "Server Realm", seed = ""; int port = MarshintineCoop.PORT, panel = DEFAULT_PANEL_PORT; boolean open = false, pub = false, usePanel = true;
            for (int i = 0; i < args.length; i++) {
                String a = args[i], v = i + 1 < args.length ? args[i + 1] : null;
                switch (a) {
                    case "--realm" -> { if (v != null) { realm = v; i++; } }
                    case "--seed" -> { if (v != null) { seed = v; i++; } }
                    case "--port" -> { if (v != null) { port = parseInt(v, port); i++; } }
                    case "--panel" -> { if (v != null && !v.startsWith("--")) { panel = parseInt(v, panel); i++; } }
                    case "--panel-public" -> pub = true;
                    case "--no-panel" -> usePanel = false;
                    case "--open" -> open = true;
                    default -> { }
                }
            }
            return new Options(realm.isBlank() ? "Server Realm" : realm.trim(), seed, port, panel, open, pub, usePanel);
        }
        static int parseInt(String s, int d) { try { int v = Integer.parseInt(s.trim()); return v >= 0 && v < 65536 ? v : d; } catch (NumberFormatException e) { return d; } }
    }

    public static boolean wanted(String[] args) { for (String a : args) if ("--server".equals(a)) return true; return false; }

    /** Entry point used by the game's main methods when {@code --server} is given. */
    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        java.util.List<String> argl = java.util.Arrays.asList(args);
        if (argl.contains("--help")) { System.out.println(HELP); return; }   // v0.1.167
        Path dataRoot = MarshintineDataRoot.apply(args);
        MarshintineRealmStorage.ensureRealmsFolder();
        Path root = Paths.get("").toAbsolutePath().normalize();
        // v0.1.33: marshintine_server_properties.prop (RBIScript) holds the settings; flags on the command line win
        Path propFile = MarshintineServerProperties.location(args, dataRoot);   // beside the realms (the server folder with --portable, /data in Docker)
        if (MarshintineServerProperties.writeDefault(propFile)) System.out.println("[SERVER] Wrote a default " + propFile.getFileName() + " - edit it and restart to change the settings");
        MarshintineServerProperties props = MarshintineServerProperties.load(propFile);
        props.override(args);
        if (argl.contains("--safe-mode")) { props.plugins = false; System.out.println("[SERVER] Safe mode: plugins are not loaded"); }   // v0.1.167
        for (String w : props.warnings) System.out.println("[SERVER] " + propFile.getFileName() + ": " + w);
        if (java.util.Arrays.asList(args).contains("--write-config")) {   // v0.1.167: the setup tools write a full, commented settings file and stop
            try { props.write(propFile); System.out.println("[SERVER] Wrote " + propFile.toAbsolutePath()); System.exit(0); }
            catch (IOException e) { System.err.println("[SERVER] Could not write " + propFile + ": " + e.getMessage()); System.exit(1); }
            return;
        }
        Options o = props.options();
        MarshintineSession s = MarshintineSession.fromArgs(args, System.getenv(), System.currentTimeMillis() / 1000);
        MarshintineSession.current = s;
        MarshintineDedicatedServer srv;
        try { srv = new MarshintineDedicatedServer(root, o, s, props); srv.propFile = propFile; }
        catch (IOException e) { System.err.println("[SERVER] Could not start: " + e.getMessage()); System.exit(1); return; }
        Runtime.getRuntime().addShutdownHook(new Thread(srv::shutdown, "server-shutdown"));
        int pidAt = argl.indexOf("--pid-file");   // v0.1.167: for service managers and scripts
        if (pidAt >= 0 && pidAt + 1 < args.length) { Path pf = Path.of(args[pidAt + 1]); try { Files.writeString(pf, ProcessHandle.current().pid() + System.lineSeparator()); pf.toFile().deleteOnExit(); } catch (IOException e) { System.out.println("[SERVER] Could not write the pid file: " + e.getMessage()); } }
        srv.startLogFile();
        for (String w : srv.props.warnings) if (w.contains("ops")) System.out.println("[SERVER] " + w);
        srv.startConsole();
        if (srv.props.upnp) { srv.portForward = new MarshintinePortForward(srv.coop.port(), srv::say); srv.portForward.start(); }   /* v0.1.167 */
        srv.run();
        // v0.1.168: `stop` runs the shutdown on its own thread; wait for it (the save) before main returns, or the
        // launcher could end the program halfway through writing the realm
        if (srv.shutDown) try { srv.stopped.await(120, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
    }

    public MarshintineDedicatedServer(Path gameRoot, Options o, MarshintineSession session) throws IOException { this(gameRoot, o, session, null); }

    public MarshintineDedicatedServer(Path gameRoot, Options o, MarshintineSession session, MarshintineServerProperties properties) throws IOException {
        this.gameRoot = gameRoot;
        this.props = properties != null ? properties : MarshintineServerProperties.defaults();
        this.port = o.port(); this.panelPort = o.panelPort(); this.open = o.open(); this.panelPublic = o.panelPublic();
        this.me = session;
        say("Marshintine " + MarshintineVersion.NAME + " server starting (profile " + session.display() + ")");
        RbiNbtStructureEngine.loadAllStructures();
        RbiContentLoader.LoadedProject proj = RbiContentLoader.loadProject(gameRoot, o.seed());
        this.realmName = o.realm();
        this.seed = proj.resolvedSeed();
        if (MarshintineRegionStorage.isLegacyRealm(realmName, seed)) throw new IOException("realm '" + realmName + "' uses an old save format; open it in the game first");
        { String moved = MarshintineRegionStorage.ensureLevelFile(realmName, seed); if (moved != null) say(moved); }   /* v0.1.174: an older realm moves to the new layout (after a backup) before anything reads it */
        world.strictAsync = false;
        world.init(proj);
        Path dir = realmDir();
        saved = MarshintinePlayerData.readWorld(dir);
        MarshintineMasonry.openRealm(dir);   /* v0.1.160 carved blocks, shared with players like display blocks */
        MarshintineItemNames.open(dir);   /* v0.1.162 */
        world.settings().genVersion = saved != null ? saved.genVersion : MarshintineWorld114.GEN_VERSION;
        // v0.1.34: the realm's own world type (a Skyblock realm stays Skyblock); a new realm takes world_type
        world.settings().preset = saved != null ? saved.preset : props.worldType;
        MarshintinePresets.applyTo(world.settings());
        MarshintineTerrainGen.active = world.settings();
        MarshintineRegionStorage.loadRegionsIntoWorld(realmName, seed, world);
        java.util.Map<Integer, Integer> remap = MarshintineIdPalette.open(dir);   // v0.1.17 item ids
        if (saved != null && !remap.isEmpty()) {
            for (int[] ids : saved.chestIds.values()) MarshintineIdPalette.apply(remap, ids);
            MarshintineIdPalette.applyDisplay(remap, saved.display);
        }
        if (saved == null) {
            saved = new MarshintinePlayerData.World();
            saved.genVersion = world.settings().genVersion;
            saved.preset = world.settings().preset;
            double[] ps = MarshintinePresets.spawn(saved.preset);   // the presets choose their own start (as in the game)
            if (ps != null) { saved.spawnX = ps[0]; saved.spawnY = ps[1]; saved.spawnZ = ps[2]; }
            else { int sy = world.findSurfaceY(8, 8); saved.spawnX = 8.5; saved.spawnY = sy + 1.1; saved.spawnZ = 8.5; }
        } else {
            worldTicks = MarshintineDayCycle.ticksFromSaved(saved.worldTime);
            for (Map.Entry<String, int[]> e : saved.chestIds.entrySet()) { if (MarshintineStorage.personal(e.getKey())) continue; chestIds.put(e.getKey(), e.getValue().clone()); int[] c = saved.chestCounts.get(e.getKey()); chestCounts.put(e.getKey(), c == null ? new int[27] : c.clone()); }
            for (Map.Entry<String, int[]> e : saved.display.entrySet()) display.put(e.getKey(), e.getValue().clone());
        }
        dataHash = MarshintineCoop.dataHash(gameRoot);
        MarshintineFriends friends = MarshintineFriends.load(profileDir(session));
        coop = new MarshintineCoop(adapter, session, friends);
        coop.headless = true;
        coop.maxGuests = props.maxPlayers;   // v0.1.33 settings
        coop.whitelistOn = props.whitelist; for (String n : props.whitelisted) coop.whitelist.add(n.toLowerCase(Locale.ROOT));   // the co-op host matches names case-blind
        coop.openToLan = open;
        loadBans();
        coop.guard = new MarshintineFloodGuard(System::currentTimeMillis, this::say);   // v0.1.167
        coop.guard.enabled = props.floodGuard; coop.guard.connectsPerMinute = props.connectsPerMinute; coop.guard.playersPerIp = props.playersPerIp; coop.guard.banMinutes = props.floodBanMinutes;
        loadIpBans();
        coop.host(port);
        say("Realm '" + realmName + "' (seed " + seed + ") is open on port " + coop.port() + (open ? " for everyone (visitors)" : " for friends of " + session.username()));
        if (o.panel()) {
            try { panel = new MarshintineServerPanel(this, serverDir(), panelPort, panelPublic); panel.start(); say("Web panel: " + panel.url() + "/?token=" + panel.token); }
            catch (Throwable t) { say("Web panel not started: " + t.getMessage()); panel = null; }
        }
        lastSaveMs = System.currentTimeMillis();
        // v0.1.167: game rules, plugins and updates
        rules = MarshintineGameRules.load(dir);
        for (String w : rules.warnings) say(w);
        if (!Files.exists(dir.resolve(MarshintineGameRules.FILE))) try { rules.save(dir); } catch (IOException e) { say("Could not write " + MarshintineGameRules.FILE + ": " + e.getMessage()); }
        if (props.plugins) {
            MarshintineRbiJS.reset(gameRoot.resolve("rbijs"));
            plugins = new MarshintinePluginManager(serverDir().getParent().resolve("plugins"), pluginHost, MarshintineVersion.NAME.replaceFirst("^[^0-9]*", ""));
            if (!props.rbijs) MarshintineRbiJS.reset(gameRoot.resolve("rbijs-switched-off"));
            plugins.loadAll();
        }
    }

    /** v0.1.167: {@code --help}. */
    static final String HELP = String.join(System.lineSeparator(),
        "Marshintine dedicated server " + MarshintineVersion.NAME,
        "  --realm NAME --seed SEED --port N --max-players N --world-type TYPE --difficulty NAME   override the settings file",
        "  --open --whitelist --server-name TEXT --motd TEXT --op NAME --auto-update prompt|download|off",
        "  --panel [PORT] --panel-public --no-panel      the web control panel",
        "  --upnp / --no-upnp                            automatic port forwarding",
        "  --config PATH                                 another settings file",
        "  --write-config                                write the settings file (with the flags above) and stop",
        "  --safe-mode                                   start without plugins",
        "  --pid-file PATH                               write the process id to a file",
        "  --portable                                    keep everything in this folder (the start scripts use it)",
        "Logs: logs/latest.log (the last 10 starts are kept, gzipped).");

    /** v0.1.167: the console also goes to logs/latest.log; the previous logs are gzipped (the newest 10 are kept). */
    void startLogFile() {
        try {
            Path dir = serverDir().getParent().resolve("logs");
            Files.createDirectories(dir);
            Path latest = dir.resolve("latest.log");
            if (Files.exists(latest)) {
                String stamp = new java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new java.util.Date(Files.getLastModifiedTime(latest).toMillis()));
                Path gz = dir.resolve("server_" + stamp + ".log.gz");
                try (var in = Files.newInputStream(latest); var out = new java.util.zip.GZIPOutputStream(Files.newOutputStream(gz))) { in.transferTo(out); }
                Files.delete(latest);
                List<Path> old = new ArrayList<>();
                try (java.util.stream.Stream<Path> st = Files.list(dir)) { st.filter(f -> f.getFileName().toString().startsWith("server_") && f.getFileName().toString().endsWith(".log.gz")).forEach(old::add); }
                old.sort(null);
                for (int i = 0; i < old.size() - 10; i++) Files.deleteIfExists(old.get(i));
            }
            logFile = new java.io.PrintStream(Files.newOutputStream(latest), true, StandardCharsets.UTF_8);
            synchronized (log) { for (String l : log) logFile.println(l); }
        } catch (IOException e) { say("Could not open logs/latest.log: " + e.getMessage()); }
    }
    volatile java.io.PrintStream logFile;

    /** v0.1.167: is this player an operator (by UUID or name in the settings' ops list)? */
    boolean isOp(UUID u) {
        if (u == null) return true;
        if (props.ops.contains(u.toString())) return true;
        MarshintineCoop.Remote r = coop.players.get(u);
        return r != null && props.ops.contains(r.name.toLowerCase(Locale.ROOT));
    }

    xyz.etworks.marshserver.api.ServerPlayer playerOf(UUID u) {
        MarshintineCoop.Remote r = coop.players.get(u);
        return r == null ? null : new xyz.etworks.marshserver.api.ServerPlayer(u, r.name, isOp(u), r.x, r.y, r.z);
    }

    /** v0.1.167: what plugins reach of the server. Called on the server thread. */
    final MarshintinePluginManager.Host pluginHost = new MarshintinePluginManager.Host() {
        public List<xyz.etworks.marshserver.api.ServerPlayer> players() { List<xyz.etworks.marshserver.api.ServerPlayer> l = new ArrayList<>(); for (UUID u : coop.players.keySet()) { var p = playerOf(u); if (p != null) l.add(p); } return l; }
        public void broadcast(String m) { coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf(m), null); if (props.logChat) say("[chat] " + m); }
        public void tell(UUID u, String m) { coop.tell(u, m); }
        public void kick(UUID u, String reason) { MarshintineCoop.Remote r = coop.players.get(u); if (r != null) { coop.tell(u, "* " + (reason == null || reason.isBlank() ? "You were kicked" : reason)); coop.command("/kick " + r.name, null); } }
        public String console(String line) { return command(line); }
        public int getBlock(int x, int y, int z) { return world.identityIfLoaded(x, y, z); }   /* v0.1.170 full ids; v0.1.173 an unstated block's own id */
        public void setBlock(int x, int y, int z, int b, int m) { world.setBlock(x, y, z, b, m); }
        public long ticks() { return (long) worldTicks; }
        public String gameRule(String n) { return rules.text(n); }
        public void log(String line) { say(line); }
    };

    static Path profileDir(MarshintineSession s) {
        if (s.crate != null && s.crate.getParent() != null) return s.crate.getParent();
        return MarshintinePlatformPaths.dataFor(Paths.get("").toAbsolutePath()).resolve("profiles").resolve("server");
    }

    Path realmDir() { return MarshintineRealmStorage.getRealmFolder(realmName, seed); }

    /** server/ next to realms/: the panel's certificate and token, and the ban list. */
    static Path serverDir() {
        Path r = MarshintineRealmStorage.REALMS_DIR.toAbsolutePath().normalize().getParent();
        return (r == null ? Paths.get("").toAbsolutePath() : r).resolve("server");
    }

    final MarshintineCoop.Game adapter = new MarshintineCoop.Game() {
        public String realmName() { return realmName; }
        public long seed() { return seed; }
        public String dataHash() { return dataHash; }
        public InfiniteChunkWorld world() { return world; }
        public float worldTime() { return (float) worldTicks; }
        public String weather() { return weather; }
        public void chat(String line) { say("[chat] " + line); }
        public byte[] loadGuest(UUID u) {
            try { Path f = MarshintineSession.playerFile(realmDir(), u); return Files.exists(f) ? Files.readAllBytes(f) : null; } catch (Exception e) { return null; }
        }
        public void saveGuest(UUID u, byte[] st) {
            try { Path f = MarshintineSession.playerFile(realmDir(), u); Files.createDirectories(f.getParent()); Files.write(f, st); } catch (Exception ignored) { }
        }
        public void applyKv(String ns, String key, int[] v) {
            if ("disp".equals(ns)) { if (v == null) display.remove(key); else display.put(key, v.clone()); }
            else if ("carve".equals(ns)) MarshintineMasonry.applyRemote(key, v);   /* v0.1.160 */
            else if ("iname".equals(ns)) MarshintineItemNames.applyRemote(key, v);   /* v0.1.162 */
            else if ("chest".equals(ns)) {
                if (v == null) { chestIds.remove(key); chestCounts.remove(key); }
                else if (v.length == 54) { chestIds.put(key, Arrays.copyOfRange(v, 0, 27)); chestCounts.put(key, Arrays.copyOfRange(v, 27, 54)); }
            }
        }
        public boolean allowBlock(UUID who, int x, int y, int z, int id, int meta) {   // v0.1.167
            if (props.spawnProtection > 0 && !isOp(who) && Math.abs(x - saved.spawnX) <= props.spawnProtection && Math.abs(z - saved.spawnZ) <= props.spawnProtection) { coop.tell(who, "* The spawn is protected"); return false; }
            if (plugins == null) return true;
            return !plugins.fire(new xyz.etworks.marshserver.api.ServerEvent(xyz.etworks.marshserver.api.ServerEvent.Type.BLOCK_CHANGE, playerOf(who), null, x, y, z, id, meta)).cancelled();
        }
        public boolean allowChat(UUID who, String line) {   // v0.1.167
            long now = System.currentTimeMillis();
            Long last = lastChatMs.put(who, now);
            if (props.chatCooldownMs > 0 && last != null && now - last < props.chatCooldownMs) { lastChatMs.put(who, last); coop.tell(who, "* Wait a moment between messages"); return false; }
            if (line.length() > props.maxChatLength) { coop.tell(who, "* That message is too long (" + props.maxChatLength + " letters at most)"); return false; }
            if (plugins == null) return true;
            return !plugins.fire(new xyz.etworks.marshserver.api.ServerEvent(xyz.etworks.marshserver.api.ServerEvent.Type.CHAT, playerOf(who), line, 0, 0, 0, 0, 0)).cancelled();
        }
        public String playerCommand(UUID who, String line) { return MarshintineDedicatedServer.this.playerCommand(who, line); }
        public Map<String[], int[]> allKv() {
            Map<String[], int[]> m = new LinkedHashMap<>();
            m.put(new String[]{"gen", "version"}, new int[]{world.settings().genVersion});
            m.put(new String[]{"gen", "preset"}, new int[]{world.settings().preset});   // v0.1.20
            m.put(new String[]{"rule", "difficulty"}, new int[]{props.difficulty});   // v0.1.34: players use the server's difficulty while here
            for (Map.Entry<String, int[]> e : display.entrySet()) m.put(new String[]{"disp", e.getKey()}, e.getValue().clone());
            for (Map.Entry<String, int[]> e : MarshintineMasonry.allRecords().entrySet()) m.put(new String[]{"carve", e.getKey()}, e.getValue());   /* v0.1.160 */
            for (Map.Entry<String, int[]> e : MarshintineItemNames.allRecords().entrySet()) m.put(new String[]{"iname", e.getKey()}, e.getValue());   /* v0.1.162 */
            for (Map.Entry<String, int[]> e : chestIds.entrySet()) {
                int[] c = chestCounts.get(e.getKey()); if (c == null) continue;
                int[] r = new int[54]; System.arraycopy(e.getValue(), 0, r, 0, 27); System.arraycopy(c, 0, r, 27, 27);
                m.put(new String[]{"chest", e.getKey()}, r);
            }
            return m;
        }
    };

    // ------------------------------------------------------------------------------------------
    // Main loop
    // ------------------------------------------------------------------------------------------

    public void run() {
        serverThread = Thread.currentThread();
        if (plugins != null) plugins.fire(xyz.etworks.marshserver.api.ServerEvent.of(xyz.etworks.marshserver.api.ServerEvent.Type.START, null));
        long tickNs = 1_000_000_000L / TPS, next = System.nanoTime();
        float poseTimer = 0, saveTimer = 0, unloadTimer = 0, backupTimer = 0;
        while (running) {
            float dt = 1f / TPS;
            tick(dt);
            poseTimer += dt; saveTimer += dt; unloadTimer += dt; backupTimer += dt;
            boolean sendTime = poseTimer >= 1f; if (sendTime) poseTimer = 0;
            coop.hostTick(saved.spawnX, saved.spawnY, saved.spawnZ, 0, 0, sendTime);
            if (saveTimer >= props.autosaveMinutes * 60f) { saveTimer = 0; save(); }
            if (props.backupMinutes > 0 && backupTimer >= props.backupMinutes * 60f) { backupTimer = 0; save(); backup(); }   // v0.1.34
            greet();
            if (unloadTimer >= UNLOAD_SECONDS) { unloadTimer = 0; unloadFarChunks(); }
            next += tickNs;
            long wait = next - System.nanoTime();
            if (wait > 0) { try { Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L)); } catch (InterruptedException e) { break; } }
            else if (wait < -tickNs * 20) next = System.nanoTime();   // far behind: don't try to catch up
        }
    }

    /** v0.1.33: each player hears the MOTD once when they arrive; leavers are forgotten so they hear it next time. */
    void greet() {
        // v0.1.167: arrivals and departures for plugins, and the update notice for operators
        for (Iterator<UUID> it = present.iterator(); it.hasNext(); ) {
            UUID u = it.next();
            if (!coop.players.containsKey(u)) { it.remove(); lastSeen.remove(u); lastChatMs.remove(u); if (plugins != null) plugins.fire(xyz.etworks.marshserver.api.ServerEvent.of(xyz.etworks.marshserver.api.ServerEvent.Type.LEAVE, new xyz.etworks.marshserver.api.ServerPlayer(u, "?", false, 0, 0, 0))); }
        }
        for (UUID u : coop.players.keySet()) if (present.add(u)) {
            if (plugins != null) plugins.fire(xyz.etworks.marshserver.api.ServerEvent.of(xyz.etworks.marshserver.api.ServerEvent.Type.JOIN, playerOf(u)));
            if (newer != null && isOp(u)) coop.tell(u, "[Server] Marshintine " + newer.version() + " is out. Type update at the console (or in the panel), then restart.");
        }
        greeted.retainAll(coop.players.keySet());
        for (UUID u : coop.players.keySet()) if (greeted.add(u) && props.motd != null && !props.motd.isBlank()) coop.tell(u, "[Server] " + props.motd);
    }

    /** One server tick: queued work, the clock and the weather. */
    void tick(float dt) {
        for (Runnable r; (r = tasks.poll()) != null; ) r.run();
        if (rules.is("doDaylightCycle")) worldTicks = MarshintineDayCycle.advance(worldTicks, dt);   // v0.1.167 game rule
        if (rules.is("doWeatherCycle")) weatherTimer -= dt;
        if (plugins != null) plugins.tick();
        if (props.idleKickMinutes > 0 && ++idleTicks % 20 == 0) idleCheck();
        if (!"off".equals(props.autoUpdate) && System.currentTimeMillis() >= nextUpdateCheckMs) checkForUpdate();
        if (weatherTimer <= 0) {
            weather = "CLEAR".equals(weather) ? (rng.nextInt(4) == 0 ? "SNOW" : "RAIN") : "CLEAR";
            weatherTimer = "CLEAR".equals(weather) ? 600 + rng.nextInt(900) : 180 + rng.nextInt(300);
        }
    }

    /** Drops unmodified chunks no player is near (they regenerate identically when needed). */
    int unloadFarChunks() {
        List<int[]> at = new ArrayList<>();
        for (MarshintineCoop.Remote r : coop.players.values()) at.add(new int[]{Math.floorDiv((int) Math.floor(r.x), InfiniteChunkWorld.CHUNK_W), Math.floorDiv((int) Math.floor(r.z), InfiniteChunkWorld.CHUNK_D)});
        at.add(new int[]{Math.floorDiv((int) saved.spawnX, InfiniteChunkWorld.CHUNK_W), Math.floorDiv((int) saved.spawnZ, InfiniteChunkWorld.CHUNK_D)});
        int n = 0;
        for (InfiniteChunkWorld.Chunk c : new ArrayList<>(world.chunks.values())) {
            if (c.modified) continue;
            boolean near = false;
            for (int[] p : at) if (Math.abs(c.cx - p[0]) <= props.keepRadius && Math.abs(c.cz - p[1]) <= props.keepRadius) { near = true; break; }
            if (!near && world.chunks.remove(InfiniteChunkWorld.key(c.cx, c.cz), c)) n++;
        }
        return n;
    }

    /** Saves blocks (regions), world.dat (time, containers, display blocks) and the ban list. */
    public synchronized void save() {
        MarshintineRegionStorage.saveFullRealm(realmName, seed, world, saved.spawnX, saved.spawnY, saved.spawnZ, 0, 0, 20, 20, null, null);
        MarshintineMasonry.save();   /* v0.1.160 */
        final MarshintinePlayerData.World w = saved;
        w.worldTime = (float) worldTicks;
        w.genVersion = world.settings().genVersion;
        w.preset = world.settings().preset;   // v0.1.34
        w.chestIds.keySet().removeIf(k -> !MarshintineStorage.personal(k) && !chestIds.containsKey(k));
        w.chestCounts.keySet().removeIf(k -> !MarshintineStorage.personal(k) && !chestIds.containsKey(k));
        for (Map.Entry<String, int[]> e : chestIds.entrySet()) { w.chestIds.put(e.getKey(), e.getValue().clone()); int[] c = chestCounts.get(e.getKey()); w.chestCounts.put(e.getKey(), c == null ? new int[27] : c.clone()); }
        w.display.clear();
        for (Map.Entry<String, int[]> e : display.entrySet()) w.display.put(e.getKey(), e.getValue().clone());
        final Path dir = realmDir();
        final Map<Integer, String> palette = MarshintineIdPalette.current();
        MarshintineSaveManager.submit(() -> { try { MarshintineIdPalette.write(MarshintineIdPalette.file(dir), palette); MarshintinePlayerData.writeWorld(dir, w); } catch (Exception e) { System.err.println("[SERVER] could not write world.dat: " + e.getMessage()); } });
        saveBans();
        MarshintineSaveManager.flush();
        lastSaveMs = System.currentTimeMillis();
        if (plugins != null && Thread.currentThread() == serverThread) plugins.fire(xyz.etworks.marshserver.api.ServerEvent.of(xyz.etworks.marshserver.api.ServerEvent.Type.SAVE, null));
        say("Saved the realm.");
    }

    private volatile boolean shutDown;
    /** v0.1.168: counted down when a shutdown has finished (realm saved, plugins and panel stopped). */
    final java.util.concurrent.CountDownLatch stopped = new java.util.concurrent.CountDownLatch(1);

    public void shutdown() {
        if (shutDown) { try { stopped.await(120, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { } return; }   /* the shutdown hook waits for one already running */
        shutDown = true;
        try { shutdown0(); } finally { stopped.countDown(); }
    }

    private void shutdown0() {
        running = false;
        if (portForward != null) try { portForward.stop(); } catch (Throwable ignored) { }
        if (plugins != null) try { plugins.disableAll(); } catch (Throwable t) { System.err.println("[SERVER] plugins failed to stop: " + t); }
        try { coop.stopHosting(); } catch (Throwable ignored) { }
        try { save(); } catch (Throwable t) { System.err.println("[SERVER] final save failed: " + t); }
        if (panel != null) panel.stop();
        say("Server stopped.");
    }

    // ------------------------------------------------------------------------------------------
    // Commands (console and web panel)
    // ------------------------------------------------------------------------------------------

    /** Runs one command and returns what it printed. Safe to call from any thread. */
    public String command(String line) {
        if (line == null) return "";
        String t = MarshintineCoop.clean(line).trim();   // v0.1.35: no control characters from the console or the panel
        if (t.length() > 512) t = t.substring(0, 512);
        if (t.isEmpty()) return "";
        String[] w = t.split("\\s+", 2);
        String c = w[0].toLowerCase(Locale.ROOT).replaceFirst("^/", "");
        String rest = w.length > 1 ? w[1] : "";
        switch (c) {
            case "help" -> { return "Commands: list, say <text>, kick <name>, ban <name>, unban <uuid>, op <name|uuid>, deop <name|uuid>, ipban <address> [minutes], ipunban <address>, guard, open on|off, whitelist on|off|add|remove|list (names or UUIDs), motd [text], max-players <n>, difficulty [name], time <day|night|ticks>, gamerule [rule [value]], plugins, plugin reload|enable|disable|info <name>, config <plugin> [key [value]], update [check], status, save, backup, restart, stop" + (plugins == null || plugins.commands.isEmpty() ? "" : ". Plugin commands: " + String.join(", ", plugins.commands.keySet())); }
            case "gamerule" -> { final String r0 = rest; return onServer(() -> rules.command(r0, realmDir())); }
            case "op", "deop" -> { return opCommand(c, rest.trim()); }
            case "guard" -> { return coop.guard.status(); }
            case "ipban" -> { String[] a = rest.trim().split("\\s+"); if (a[0].isEmpty() || !a[0].matches("[0-9a-fA-F:.]{2,45}")) return "Usage: ipban <address> [minutes]"; int min = a.length > 1 ? MarshintinePluginManager.parseInt(a[1], 0) : 0; coop.guard.ban(a[0], min); saveIpBans(); for (MarshintineCoop.Remote r : new ArrayList<>(coop.players.values())) if (r.conn != null && a[0].equals(r.conn.ip)) coop.command("/kick " + r.name, null); return "Banned " + a[0] + (min > 0 ? " for " + min + " minutes" : " until ipunban"); }
            case "ipunban" -> { boolean ok = coop.guard.unban(rest.trim()); saveIpBans(); return ok ? "Unbanned " + rest.trim() : rest.trim() + " is not banned"; }
            case "restart" -> { exitCode = RESTART_CODE; say("Restarting..."); coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf("[Server] Restarting - back in a moment"), null); new Thread(() -> { shutdown(); System.exit(RESTART_CODE); }, "server-restart").start(); return "Restarting..."; }
            case "update" -> { return updateCommand(rest.trim()); }
            case "plugins", "pl", "plugin", "config" -> { if (plugins == null) return "Plugins are switched off (plugins: false in the settings)"; final String l0 = t; return onServer(() -> plugins.command(null, l0)); }
            case "whitelist" -> {   // v0.1.33: changes are kept in the settings file
                String r = coop.command("/whitelist " + rest, null); say(r);
                if (!rest.trim().toLowerCase(Locale.ROOT).startsWith("list")) persist(f -> { f.whitelist = coop.whitelistOn; f.whitelisted.clear(); f.whitelisted.addAll(new java.util.TreeSet<>(coop.whitelist)); });
                return r;
            }
            case "motd" -> { if (!rest.isBlank()) { props.motd = rest.length() > 120 ? rest.substring(0, 120) : rest; String m = props.motd; persist(f -> f.motd = m); } return "MOTD: " + props.motd; }
            case "max-players" -> { try { int n = Integer.parseInt(rest.trim()); if (n < 1 || n > 64) return "max-players takes 1..64"; props.maxPlayers = n; coop.maxGuests = n; persist(f -> f.maxPlayers = n); return "Max players: " + n; } catch (NumberFormatException e) { return "max-players takes a number"; } }
            case "difficulty" -> {   // v0.1.34
                if (rest.isBlank()) return "Difficulty: " + MarshintineServerProperties.DIFFICULTIES[props.difficulty];
                int d = MarshintineServerProperties.difficultyOf(rest.trim());
                if (d < 0) return "difficulty takes peaceful, easy, normal or hard";
                props.difficulty = d; coop.sendKv("rule", "difficulty", new int[]{d}); persist(f -> f.difficulty = d);
                String r = "Difficulty: " + MarshintineServerProperties.DIFFICULTIES[d]; say(r); return r;
            }
            case "backup" -> { save(); Path z = backup(); return z == null ? "Backup failed (see the log)" : "Backed up to " + z.getFileName(); }
            case "status" -> { return statusText(); }
            case "list" -> { return coop.command("/list", null).replaceFirst(" \\(host\\)", " (server profile)"); }
            case "say" -> { String msg = "[Server] " + rest; coop.broadcast(MarshintineCoop.CHAT, MarshintineCoop.utf(msg), null); say("[chat] " + msg); return msg; }
            case "kick", "ban" -> { String r = coop.command("/" + c + " " + rest, null); if ("ban".equals(c)) saveBans(); say(r); return r; }
            case "unban" -> { try { boolean ok = coop.banned.remove(UUID.fromString(rest.trim())); saveBans(); return ok ? "Unbanned " + rest.trim() : "Not banned: " + rest.trim(); } catch (IllegalArgumentException e) { return "unban takes a UUID"; } }
            case "open" -> {   // v0.1.35: on|off only (anything else used to mean off), kept in the settings file
                String a = rest.trim().toLowerCase(Locale.ROOT);
                if (a.isEmpty()) return coop.openToLan ? "Open: anyone may join as a visitor." : "Friends only.";
                if (!a.equals("on") && !a.equals("off")) return "open takes on or off";
                boolean on = a.equals("on"); coop.openToLan = on; persist(f -> f.open = on);
                String r = on ? "Anyone may join as a visitor." : "Only friends of " + me.username() + " may join."; say(r); return r;
            }
            case "time" -> {
                double v = switch (rest.trim().toLowerCase(Locale.ROOT)) { case "day" -> 1000; case "night" -> 14000; case "noon" -> 6000; default -> { try { yield Double.parseDouble(rest.trim()); } catch (NumberFormatException e) { yield -1; } } };
                if (!Double.isFinite(v) || v < 0 || v > 1e9) return "time day|night|noon|<ticks>";   // v0.1.35: NaN or Infinity used to break the clock
                final double tod = v % MarshintineDayCycle.TICKS_PER_DAY;
                tasks.add(() -> worldTicks = Math.floor(worldTicks / MarshintineDayCycle.TICKS_PER_DAY) * MarshintineDayCycle.TICKS_PER_DAY + tod);
                return "Time set to " + (long) tod;
            }
            case "save" -> { save(); return "Saved."; }
            case "stop" -> { new Thread(() -> { shutdown(); System.exit(0); }, "server-stop").start(); return "Stopping..."; }
            default -> {
                if (plugins != null) { final String l0 = t; String r = onServer(() -> plugins.command(null, l0)); if (r != null) return r.isEmpty() ? "Done." : r; }
                return "Unknown command (try help)";
            }
        }
    }

    /** v0.1.167: runs work on the server thread (plugins expect it) and waits for its reply. */
    String onServer(java.util.function.Supplier<String> work) {
        if (Thread.currentThread() == serverThread || serverThread == null || !running) return work.get();
        java.util.concurrent.CompletableFuture<String> f = new java.util.concurrent.CompletableFuture<>();
        tasks.add(() -> { try { f.complete(work.get()); } catch (Throwable e) { f.completeExceptionally(e); } });
        try { return f.get(10, java.util.concurrent.TimeUnit.SECONDS); }
        catch (java.util.concurrent.TimeoutException e) { return "Still working... (see the log)"; }
        catch (Exception e) { return "Failed: " + (e.getCause() == null ? e.getMessage() : e.getCause().getMessage()); }
    }

    /** v0.1.167: a /command from a player in game: the server's own (for operators) or a plugin's. */
    String playerCommand(UUID who, String line) {
        String t = MarshintineCoop.clean(line).trim();
        String c = t.replaceFirst("^/", "").split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        boolean op = isOp(who);
        if (List.of("gamerule", "op", "deop", "kick", "ban", "unban", "whitelist", "time", "say", "save", "motd", "difficulty", "status", "list", "backup", "restart", "update", "ipban", "ipunban", "guard").contains(c)) {
            if (c.equals("list") || c.equals("status")) return command(t);
            if (!op) return "* Only operators can use /" + c;
            if (c.equals("gamerule")) return rules.command(t.replaceFirst("^/?\\S+\\s*", ""), realmDir());
            say("[op] " + (coop.players.get(who) == null ? who : coop.players.get(who).name) + " ran " + t);
            return command(t);
        }
        if (plugins == null) return null;
        return plugins.command(playerOf(who), t);
    }

    String opCommand(String c, String who) {
        if (who.isEmpty()) return "Usage: " + c + " <name|uuid>";
        String k = who.toLowerCase(Locale.ROOT);
        if (!k.matches(MarshintineServerProperties.NAME_OR_UUID)) return "A name (letters, digits, _) or a UUID";
        MarshintineCoop.Remote r = coop.byName(who);
        String key = r != null ? r.uuid.toString() : k;   // prefer the UUID of someone online: names can change hands
        boolean add = c.equals("op");
        if (add) { if (!props.ops.contains(key)) props.ops.add(key); } else { props.ops.remove(key); props.ops.remove(k); if (r != null) props.ops.remove(r.name.toLowerCase(Locale.ROOT)); }
        final List<String> now = new ArrayList<>(props.ops);
        persist(f -> { f.ops.clear(); f.ops.addAll(now); });
        if (r != null) coop.tell(r.uuid, add ? "[Server] You are now an operator" : "[Server] You are no longer an operator");
        return (add ? "Made " : "Removed ") + who + (add ? " an operator" : " from the operators") + (r != null ? " (" + key + ")" : "");
    }

    /** v0.1.167: kicks players who haven't moved for idle_kick_minutes (operators are left alone). */
    void idleCheck() {
        long now = System.currentTimeMillis(), limit = props.idleKickMinutes * 60_000L;
        for (MarshintineCoop.Remote r : new ArrayList<>(coop.players.values())) {
            double[] s = lastSeen.get(r.uuid);
            if (s == null || Math.abs(s[0] - r.x) + Math.abs(s[1] - r.y) + Math.abs(s[2] - r.z) > 0.5) { lastSeen.put(r.uuid, new double[]{r.x, r.y, r.z, now}); continue; }
            if (!isOp(r.uuid) && now - (long) s[3] > limit) { coop.tell(r.uuid, "* You were idle for " + props.idleKickMinutes + " minutes"); coop.command("/kick " + r.name, null); say("Kicked " + r.name + " (idle)"); }
        }
    }

    /** v0.1.167: asks GitHub for a newer release in the background (at start, then daily). */
    void checkForUpdate() {
        nextUpdateCheckMs = System.currentTimeMillis() + 24L * 3600_000L;
        Thread th = new Thread(() -> {
            MarshintineServerUpdater.Release r = MarshintineServerUpdater.check("nightly".equals(props.updateChannel));
            String cur = MarshintineVersion.NAME.replaceFirst("^[^0-9]*", "");
            if (!MarshintineServerUpdater.isNewer(r, cur)) return;
            boolean first = newer == null || !newer.version().equals(r.version());
            newer = r;
            if (!first) return;
            say("Marshintine " + r.version() + " is out (this server runs " + cur + "). " + ("download".equals(props.autoUpdate) ? "Downloading it now..." : "Type 'update' to download it, then 'restart'."));
            tasks.add(() -> { for (UUID u : coop.players.keySet()) if (isOp(u)) coop.tell(u, "[Server] Marshintine " + r.version() + " is out. Type update at the console, then restart."); });
            if ("download".equals(props.autoUpdate)) say(MarshintineServerUpdater.download(r, gameRoot));
        }, "server-update-check");
        th.setDaemon(true); th.start();
    }

    String updateCommand(String arg) {
        if (arg.equalsIgnoreCase("check")) {
            MarshintineServerUpdater.Release r = MarshintineServerUpdater.check("nightly".equals(props.updateChannel));
            String cur = MarshintineVersion.NAME.replaceFirst("^[^0-9]*", "");
            if (r == null) return "Could not reach GitHub (or no server download was found)";
            if (!MarshintineServerUpdater.isNewer(r, cur)) return "Up to date (" + cur + "; newest " + r.version() + ")";
            newer = r;
            return "Marshintine " + r.version() + " is out. Type 'update' to download it";
        }
        MarshintineServerUpdater.Release r = newer != null ? newer : MarshintineServerUpdater.check("nightly".equals(props.updateChannel));
        String cur = MarshintineVersion.NAME.replaceFirst("^[^0-9]*", "");
        if (!MarshintineServerUpdater.isNewer(r, cur)) return r == null ? "Could not reach GitHub" : "Up to date (" + cur + ")";
        return MarshintineServerUpdater.download(r, gameRoot);
    }

    volatile long lastBackupMs;

    /** v0.1.34: {@code <data root>/backups}, beside realms/ and server/. */
    static Path backupDir() { return serverDir().resolveSibling("backups"); }

    /**
     * v0.1.34: zips the realm folder into backups/ (written to a .part file and moved into place, so a half-written
     * zip is never mistaken for a backup) and keeps the newest {@code backups_kept}. Call after {@link #save()}.
     */
    synchronized Path backup() {
        MarshintineSaveManager.flush();
        Path src = realmDir();
        String stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        String base = src.getFileName() + "_" + stamp;
        try {
            Path dir = backupDir(); Files.createDirectories(dir);
            Path zip = dir.resolve(base + ".zip");
            for (int n = 2; Files.exists(zip); n++) zip = dir.resolve(base + "_" + n + ".zip");
            Path part = zip.resolveSibling(zip.getFileName() + ".part");
            try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(Files.newOutputStream(part));
                 java.util.stream.Stream<Path> files = Files.walk(src)) {
                for (Path f : (Iterable<Path>) files.filter(Files::isRegularFile).sorted()::iterator) {
                    if (f.getFileName().toString().endsWith(".tmp")) continue;
                    if (src.relativize(f).getName(0).toString().equals(MarshintineRealmLayout.BACKUPS)) continue;   /* v0.1.174: the realm's own upgrade copies stay out of the zip */
                    out.putNextEntry(new java.util.zip.ZipEntry(src.getFileName() + "/" + src.relativize(f).toString().replace('\\', '/')));
                    Files.copy(f, out);
                    out.closeEntry();
                }
            }
            Files.move(part, zip, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            pruneBackups(dir, src.getFileName() + "_", props.backupsKept);
            lastBackupMs = System.currentTimeMillis();
            say("Backed up the realm to backups/" + zip.getFileName());
            return zip;
        } catch (Exception e) { say("Backup failed: " + e.getMessage()); return null; }
    }

    /** Deletes the oldest of this realm's backups beyond {@code keep} (zips only, by name, which sorts by time). */
    static void pruneBackups(Path dir, String prefix, int keep) throws IOException {
        List<Path> mine = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.list(dir)) { s.filter(f -> { String n = f.getFileName().toString(); return n.startsWith(prefix) && n.endsWith(".zip"); }).forEach(mine::add); }
        mine.sort(java.util.Comparator.comparing((Path f) -> f.getFileName().toString()));
        for (int i = 0; i < mine.size() - Math.max(1, keep); i++) Files.deleteIfExists(mine.get(i));
    }

    /** v0.1.34: one screen of what the server is doing, for the console's {@code status}. */
    String statusText() {
        long up = (System.currentTimeMillis() - startedMs) / 1000;
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) >> 20, maxMb = rt.maxMemory() >> 20;
        return "Marshintine " + MarshintineVersion.NAME + " server\n"
                + "  Realm: " + realmName + " (seed " + seed + ", " + MarshintinePresets.IDS[Math.max(0, Math.min(MarshintinePresets.IDS.length - 1, world.settings().preset))] + ")\n"
                + "  Players: " + coop.players.size() + "/" + coop.maxGuests + (coop.whitelistOn ? " (whitelist on)" : "") + (coop.openToLan ? ", open to visitors" : ", friends only") + "\n"
                + "  Address: port " + coop.port() + (portForward == null ? " (port forwarding off)" : portForward.mapped() ? ", forwarded: " + (portForward.externalIp() == null ? "public address unknown" : portForward.externalIp() + ":" + coop.port()) : ", not forwarded (see the log)") + "\n"
                + (plugins == null ? "" : "  Plugins: " + plugins.plugins().stream().filter(MarshintinePluginManager.Plugin::enabled).count() + " running of " + plugins.plugins().size() + "\n")
                + (newer == null ? "" : "  Update: Marshintine " + newer.version() + " is out (type update)\n")
                + "  Difficulty: " + MarshintineServerProperties.DIFFICULTIES[props.difficulty] + "   Time: " + MarshintineDayCycle.partOfDay(worldTicks) + "   Weather: " + weather + "\n"
                + "  Port: " + coop.port() + "   Uptime: " + (up / 3600) + "h " + (up / 60 % 60) + "m   Chunks loaded: " + world.chunks.size() + "\n"
                + "  Memory: " + usedMb + " / " + maxMb + " MB   Last save: " + ago(lastSaveMs) + "   Last backup: " + (lastBackupMs == 0 ? "none yet" : ago(lastBackupMs));
    }

    static String ago(long ms) { long s = Math.max(0, (System.currentTimeMillis() - ms) / 1000); return s < 60 ? s + "s ago" : s < 3600 ? (s / 60) + "m ago" : (s / 3600) + "h ago"; }

    /** The settings file console changes are written back to (null in tests that start a server without one). */
    volatile Path propFile;

    /**
     * Writes one console change back to the settings file (v0.1.33). The file is read fresh and only that setting is
     * changed, so flags given on the command line for this run are not baked into it.
     */
    synchronized void persist(java.util.function.Consumer<MarshintineServerProperties> change) {
        Path f = propFile;
        if (f == null) return;
        try {
            MarshintineServerProperties onDisk = Files.exists(f) ? MarshintineServerProperties.load(f) : MarshintineServerProperties.defaults();
            change.accept(onDisk);
            onDisk.write(f);
        } catch (Throwable t) { say("Could not update " + f.getFileName() + ": " + t.getMessage()); }
    }

    void startConsole() {
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
                for (String l; running && (l = r.readLine()) != null; ) { String out = command(l); if (!out.isEmpty()) System.out.println(out); }
            } catch (IOException ignored) { }
        }, "server-console");
        t.setDaemon(true); t.start();
    }

    /** Prints and keeps a line for the panel's log. */
    void say(String m) {
        String line = "[SERVER] " + m;
        System.out.println(line);
        java.io.PrintStream lf = logFile; if (lf != null) lf.println(new java.text.SimpleDateFormat("[HH:mm:ss] ").format(new java.util.Date()) + line);
        synchronized (log) { log.addLast(line); while (log.size() > 300) log.removeFirst(); }
    }

    List<String> logTail() { synchronized (log) { return new ArrayList<>(log); } }

    /** A snapshot for the panel. */
    Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("realm", realmName); m.put("seed", seed); m.put("version", MarshintineVersion.NAME);
        m.put("port", coop.port()); m.put("open", coop.openToLan); m.put("profile", me.display());
        m.put("uptime", (System.currentTimeMillis() - startedMs) / 1000); m.put("chunks", world.chunks.size());
        m.put("time", MarshintineDayCycle.partOfDay(worldTicks)); m.put("ticks", (long) worldTicks); m.put("weather", weather);
        m.put("lastSave", (System.currentTimeMillis() - lastSaveMs) / 1000);
        m.put("difficulty", MarshintineServerProperties.DIFFICULTIES[props.difficulty]); m.put("worldType", MarshintinePresets.IDS[world.settings().preset]);   // v0.1.34
        m.put("maxPlayers", coop.maxGuests); m.put("lastBackup", lastBackupMs == 0 ? -1 : (System.currentTimeMillis() - lastBackupMs) / 1000);
        List<Map<String, Object>> ps = new ArrayList<>();
        for (MarshintineCoop.Remote r : coop.players.values()) {
            Map<String, Object> p = new HashMap<>();
            p.put("name", r.name); p.put("uuid", r.uuid.toString()); p.put("perm", r.perm.name());
            p.put("x", Math.round(r.x)); p.put("y", Math.round(r.y)); p.put("z", Math.round(r.z));
            ps.add(p);
        }
        m.put("players", ps);
        m.put("serverName", props.serverName);   // v0.1.167
        m.put("publicAddress", portForward != null && portForward.mapped() && portForward.externalIp() != null ? portForward.externalIp() + ":" + coop.port() : "");
        if (plugins != null) { List<String> pl = new ArrayList<>(); for (var p : plugins.plugins()) pl.add((p.enabled() ? "" : "-") + p.name + " " + p.version); m.put("plugins", pl); }
        if (newer != null) m.put("update", newer.version());
        return m;
    }

    /** v0.1.167: lasting address bans (ipban without minutes), in server/banned-ips.txt. */
    void loadIpBans() {
        try { Path f = serverDir().resolve("banned-ips.txt"); if (!Files.exists(f)) return; for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) { String s = l.replaceFirst("#.*", "").trim(); if (s.matches("[0-9a-fA-F:.]{2,45}")) coop.guard.ban(s, 0); } }
        catch (IOException ignored) { }
    }

    void saveIpBans() {
        try {
            List<String> l = new ArrayList<>(); l.add("# Marshintine server: addresses banned until lifted (ipban / ipunban); one per line");
            for (Map.Entry<String, Long> e : coop.guard.bans().entrySet()) if (e.getValue() == Long.MAX_VALUE) l.add(e.getKey());
            Files.createDirectories(serverDir()); MarshintineRegionStorage.writeAtomic(serverDir().resolve("banned-ips.txt"), l);
        } catch (IOException e) { say("Could not save banned-ips.txt: " + e.getMessage()); }
    }

    void loadBans() {
        try {
            Path f = serverDir().resolve("banned.txt");
            if (!Files.exists(f)) return;
            for (String l : Files.readAllLines(f, StandardCharsets.UTF_8)) { String s = l.trim(); if (s.isEmpty() || s.startsWith("#")) continue; try { coop.banned.add(UUID.fromString(s.split("\\s+")[0])); } catch (IllegalArgumentException ignored) { } }
        } catch (IOException ignored) { }
    }

    void saveBans() {
        try {
            Files.createDirectories(serverDir());
            StringBuilder sb = new StringBuilder("# Marshintine server bans: one UUID per line\n");
            for (UUID u : coop.banned) sb.append(u).append('\n');
            Files.writeString(serverDir().resolve("banned.txt"), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) { System.err.println("[SERVER] could not save bans: " + e.getMessage()); }
    }
}
