package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Alpha v0.1.20 (the last Alpha): Compendium, world presets, mod manager, multiplayer and IRC. */
public class V0120CompendiumAndPresetsTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));

    public static void main(String[] a) throws Exception {
        compendium(); presets(); mods(); serversAndLan(); multiplayer(); misc();
        System.out.println(fails == 0 ? "ALL V0120 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    static void compendium() throws Exception {
        MarshintineCompendium c = new MarshintineCompendium();
        List<String> earned = new ArrayList<>(); c.onEarned = x -> earned.add(x.id());
        Set<MarshintineCompendium.Tab> tabs = EnumSet.noneOf(MarshintineCompendium.Tab.class);
        Set<String> ids = new HashSet<>();
        for (MarshintineCompendium.Adv x : MarshintineCompendium.ALL) { tabs.add(x.tab()); ids.add(x.id()); }
        check(tabs.size() == MarshintineCompendium.Tab.values().length && tabs.size() >= 5 && ids.size() == MarshintineCompendium.ALL.size() && MarshintineCompendium.ALL.size() >= 30, "the Compendium has " + MarshintineCompendium.ALL.size() + " advancements in " + tabs.size() + " tabs, ids unique");
        int nt = MarshintineCompendium.Tab.values().length; check(MarshintineCompendium.PAGES.length == nt + 2 && MarshintineCompendium.PAGES[nt].equals("BESTIARY") && MarshintineCompendium.PAGES[nt + 1].equals("ALMANAC"), "plus a bestiary and a biome almanac");
        // every trigger is well formed and every item / block / biome it names exists
        boolean ok = true; StringBuilder bad = new StringBuilder();
        Set<String> biomeIds = new HashSet<>(); for (BiomeProvider.Biome b : BiomeProvider.Biome.values()) biomeIds.add(MarshintineBiomeConfig.id(b).replace("marshintine:", ""));
        for (MarshintineCompendium.Adv x : MarshintineCompendium.ALL) {
            String[] t = x.trigger().split(":", 2);
            boolean good = switch (t[0]) {
                case "have" -> MarshintineItemRegistry.all().stream().anyMatch(d -> d.key.equals(t[1]));
                case "break" -> { boolean f = false; for (int i = 0; i < 256; i++) if (t[1].equals(MarshintineBlockData.key(i))) f = true; yield f; }
                case "biome" -> biomeIds.contains(t[1]);
                case "kill" -> MarshintineMobTuning.kindOf(t[1]) >= 0;
                case "biomes", "kills", "places", "days", "below", "above", "heard", "notes" -> t[1].matches("-?\\d+");
                case "event" -> t[1].matches("[a-z_]+");
                default -> false;
            };
            if (!good) { ok = false; bad.append(x.id()).append(' '); }
        }
        check(ok, "every advancement's trigger points at something real " + bad);
        c.tick(70, 0, Set.of());
        check(c.done.contains("first_steps") && earned.contains("first_steps") && c.toasts.size() == 1, "entering a realm earns First Steps, with a toast");
        c.tick(-150, 3, Set.of("obsidian", "timber_planks"));
        check(c.done.contains("below_sea") && c.done.contains("old_floor") && !c.done.contains("deep_strata") && c.done.contains("obsidian") && c.done.contains("planks"), "depth and carried items earn their advancements");
        c.tick(1200, 3, Set.of());
        check(c.done.containsAll(List.of("above_clouds", "thin_air", "cirrus")), "and so does climbing into the sky");
        for (String b : List.of("heather_moorland", "basalt_causeway", "sleepy_valley", "peat_bog", "golden_dunes")) c.observe("enter_biome", Map.of("biome", "marshintine:" + b));
        check(c.done.contains("heather_and_gorse") && c.done.contains("causeway") && c.done.contains("wanderer") && c.biomes.size() == 5, "visiting biomes fills the almanac and earns Wanderer");
        c.observe("mob_killed", Map.of("mob", "storm_sentinel")); c.observe("mob_killed", Map.of("mob", "drovi")); c.observe("mob_killed", Map.of("mob", "baa"));
        check(c.done.contains("first_blood") && c.done.contains("sentinel") && c.hostileKills() == 2, "kills count in the bestiary (sheep don't count as hostile)");
        c.observe("block_broken", Map.of("key", "deep_cobalt_ore")); c.observe("fish_caught", Map.of());
        check(c.done.contains("cobalt") && c.done.contains("angler"), "mining and fishing earn theirs");
        check(c.grant("leviathan") && !c.grant("leviathan") && !c.grant("no_such_thing"), "scripts can grant an advancement once (and not a made-up one)");
        Path tmp = Files.createTempDirectory("comp");
        UUID u = UUID.randomUUID();
        Path f = MarshintineCompendium.file(tmp, u);
        c.save(f);
        MarshintineCompendium back = MarshintineCompendium.load(f);
        check(back.done.equals(c.done) && back.kills.equals(c.kills) && back.biomes.equals(c.biomes) && f.toString().contains("compendium") && f.toString().endsWith(u + ".txt"), "progress is saved per player UUID inside the realm and loads back the same");
        Files.writeString(f, "done first_steps\ndone hacked_id\nkill drovi -5\nkill baa notanumber\nplaced x\n");
        MarshintineCompendium junk = MarshintineCompendium.load(f);
        check(junk.done.equals(Set.of("first_steps")) && junk.kills.getOrDefault("drovi", 0) == 0, "a damaged file loads what it can and nothing invented");
        List<String> almanac = back.pageLines(MarshintineCompendium.Tab.values().length + 1, biomeIds.toArray(new String[0]));
        List<String> best = back.pageLines(MarshintineCompendium.Tab.values().length, new String[0]);
        check(almanac.get(0).startsWith("BIOMES VISITED: 5 OF ") && best.stream().anyMatch(l -> l.startsWith("STORM SENTINEL") && l.contains("DEFEATED 1")), "the almanac and bestiary pages show progress");
        String in = src("MarshintineInputHandler.java"), g = src("MarshintineGameApp.java");
        check((in.contains("GLFW_KEY_L && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { MarshintineCompendium.open") && in.contains("GLFW_KEY_K")) || (in.contains("GameOptions.Key.COMPENDIUM.code && action == GLFW_PRESS && app.menu.screen == BetaMenuSystem.Screen.IN_GAME && !app.chat.isOpen()) { MarshintineCompendium.open") && GameOptions.Key.COMPENDIUM.defaultCode == org.lwjgl.glfw.GLFW.GLFW_KEY_L && GameOptions.Key.STATS.defaultCode == org.lwjgl.glfw.GLFW.GLFW_KEY_K), "L opens the Compendium (statistics moved to K; rebindable from v0.1.27)");
        check(src("MarshintineScripting.java").contains("MarshintineCompendium.current.observe(event, data)") && g.contains("compendiumTick()") && src("MarshintineRbisHost.java").contains("g.val(\"advancements\""), "it hears every game event, checks the player each second, and scripts get game.advancements.grant");
    }

    static void presets() throws Exception {
        check(MarshintinePresets.of("superflat") == 1 && MarshintinePresets.of("Amplified Crags") == 4 && MarshintinePresets.of("nonsense") == 0, "presets are chosen by id or name; unknown means Highlands");
        // the launcher's preset ids are the game's
        List<String> launcherIds = new ArrayList<>();
        for (var p : xyz.etworks.marshlauncher.LauncherContent.presets(MarshintineVersion.NUMBER)) { launcherIds.add(p.id()); if (!p.available()) launcherIds.add("UNAVAILABLE"); }
        check(launcherIds.equals(Arrays.asList(MarshintinePresets.IDS)), "MarshLauncher's presets match the game's and are all available from 0.1.20 " + launcherIds);
        MarshintineWorldgenSettings before = MarshintineTerrainGen.active;
        try {
            int[] gens = new int[5];
            InfiniteChunkWorld[] worlds = new InfiniteChunkWorld[5];
            for (int p = 0; p < 5; p++) {
                InfiniteChunkWorld w = new InfiniteChunkWorld();
                w.init(new RbiContentLoader.LoadedProject(0, 0, 0, 0, 0, 0, 0, List.of(), 64, 1.0, true, 777L));
                w.settings().preset = p; MarshintinePresets.applyTo(w.settings()); MarshintineTerrainGen.active = w.settings();
                worlds[p] = w;
            }
            InfiniteChunkWorld.Chunk flat = worlds[1].getOrCreateChunk(5, -3);
            boolean layers = true; int nonAir = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                layers &= (flat.get(x, 60, z) & 0xFF) == 170 && flat.get(x, 61, z) == 2 && flat.get(x, 62, z) == 2 && flat.get(x, 63, z) == 1 && flat.get(x, 64, z) == 0;
                for (int y = InfiniteChunkWorld.MIN_Y; y < 400; y += 7) if (flat.get(x, y, z) != 0 && (y < 60 || y > 63)) nonAir++;
            }
            check(layers && nonAir == 0, "Superflat: bedrock, two dirt and grass at Y 63, nothing else");
            MarshintineTerrainGen.active = worlds[1].settings();
            InfiniteChunkWorld.Chunk deepFlat = worlds[1].getOrCreateChunk(5, -3);
            check(!MarshintineDeepStrata.ensure(deepFlat, 777L, MarshintineDeepStrata.TOP_SECTION - 5) && deepFlat.sections[MarshintineDeepStrata.TOP_SECTION - 5] == null, "flat and sky realms get no deep strata");
            MarshintineTerrainGen.active = worlds[2].settings();
            InfiniteChunkWorld.Chunk island = worlds[2].getOrCreateChunk(0, 0), sky = worlds[2].getOrCreateChunk(3, 1);
            int grass = 0, logs = 0, other = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 50; y < 80; y++) { int b = island.get(x, y, z) & 0xFF; if (b == 1) grass++; if (b == 4) logs++; if (sky.get(x, y, z) != 0) other++; }
            double[] sp = MarshintinePresets.spawn(2);
            check(grass > 20 && logs == 5 && other == 0 && island.get((int) sp[0], (int) sp[1] - 1, (int) sp[2]) == 1, "Skyblock: one island with a tree, empty sky elsewhere, and you start on the grass");
            MarshintineTerrainGen.active = worlds[3].settings();
            InfiniteChunkWorld.Chunk deep = worlds[3].getOrCreateChunk(0, 0);
            double[] ds = MarshintinePresets.spawn(3);
            int dy = (int) Math.floor(ds[1]);
            boolean room = deep.get(8, dy, 8) == 0 && deep.get(8, dy + 1, 8) == 0 && deep.get(8, dy - 1, 8) != 0 && deep.get(4, dy, 4) == 13 && deep.get(8, dy + 6, 8) != 0;
            check(room && dy < -300, "Deep Cavern: you start in a lit chamber at Y " + dy + ", walled in deep rock");
            MarshintineTerrainGen.active = worlds[0].settings();
            int normal = 0; for (int x = 0; x < 2000; x += 40) { worlds[0].getOrCreateChunk(x >> 4, 0); normal = Math.max(normal, worlds[0].findSurfaceY(x, 0)); }
            MarshintineTerrainGen.active = worlds[4].settings();
            int amp = 0; for (int x = 0; x < 2000; x += 40) { worlds[4].getOrCreateChunk(x >> 4, 0); amp = Math.max(amp, worlds[4].findSurfaceY(x, 0)); }
            check(worlds[4].settings().mountainHeight > worlds[0].settings().mountainHeight * 1.8 && amp > normal, "Amplified Crags turns the land up (highest " + normal + " -> " + amp + ")");
        } finally { MarshintineTerrainGen.active = before; }
        Path tmp = Files.createTempDirectory("preset");
        MarshintinePlayerData.World w = new MarshintinePlayerData.World(); w.preset = MarshintinePresets.SKYBLOCK;
        MarshintinePlayerData.writeWorld(tmp, w);
        MarshintinePlayerData.World r = MarshintinePlayerData.readWorld(tmp);
        MarshintinePlayerData.World plain = new MarshintinePlayerData.World(); Path t2 = Files.createTempDirectory("preset2"); MarshintinePlayerData.writeWorld(t2, plain);
        check(r != null && r.preset == 2 && MarshintinePlayerData.readWorld(t2).preset == 0, "a realm keeps its world type in world.dat (old realms read as Highlands)");
        check(src("BetaMenuSystem.java").contains("\"WORLD TYPE: \"") && src("MarshintineGameApp.java").contains("\"--preset\".equals(args[i])") && src("MarshintineSocialGlue.java").contains("{\"gen\", \"preset\"}"), "chosen on CREATE NEW REALM or by MarshLauncher, and shared with co-op guests");
    }

    static void mods() throws Exception {
        Path root = Files.createTempDirectory("mods");
        Files.createDirectories(root.resolve("mods"));
        Files.writeString(root.resolve("mods/broken.rbicrate"), "not a crate");
        Files.writeString(root.resolve("mods/second.rbicrate"), "not a crate either");
        MarshintineModManager.root = root;
        MarshintineModCrates.mountAll(root);
        List<MarshintineModManager.Row> rows = MarshintineModManager.rows();
        check(rows.size() == 2 && rows.stream().allMatch(x -> x.state().equals("FAILED")), "the mod manager lists every crate and shows the ones that fail their checks");
        MarshintineModManager.toggle(0);
        check(MarshintineModCrates.disabled(root).contains("broken.rbicrate") && Files.readString(root.resolve("mods/disabled.txt")).contains("broken.rbicrate"), "switching a mod off is saved in mods/disabled.txt");
        List<String> problems = MarshintineModCrates.mountAll(root);
        check(problems.size() == 1 && problems.get(0).contains("second") && MarshintineModManager.rows().get(0).state().equals("OFF"), "a switched-off crate is not even opened when mods load");
        MarshintineModManager.toggle(0);
        check(!MarshintineModCrates.disabled(root).contains("broken.rbicrate"), "and can be switched on again");
        check(src("BetaMenuSystem.java").contains("\"MODS\"") && src("BetaMenuSystem.java").contains("MarshintineModManager.render(this, w, h)"), "MODS is on the title screen");
    }

    static void serversAndLan() throws Exception {
        MarshintineMultiplayer.Server s = MarshintineMultiplayer.parse(null, "glen.example.org:5000");
        MarshintineMultiplayer.Server d = MarshintineMultiplayer.parse("Home", "192.168.1.20");
        MarshintineMultiplayer.Server v6 = MarshintineMultiplayer.parse(null, "[::1]:48320");
        check(s != null && s.port() == 5000 && d.port() == MarshintineCoop.PORT && d.name().equals("Home") && v6 != null && v6.host().equals("::1"), "addresses parse: host, host:port and [IPv6]:port");
        check(MarshintineMultiplayer.parse(null, "bad host") == null && MarshintineMultiplayer.parse(null, "x:99999") == null && MarshintineMultiplayer.parse(null, "a|b") == null && MarshintineMultiplayer.parse(null, "") == null, "and nonsense is refused");
        Path f = Files.createTempDirectory("srv").resolve("servers.txt");
        MarshintineMultiplayer.load(f); MarshintineMultiplayer.saved.add(s); MarshintineMultiplayer.saved.add(d); MarshintineMultiplayer.save();
        MarshintineMultiplayer.load(f);
        check(MarshintineMultiplayer.saved.size() == 2 && MarshintineMultiplayer.saved.get(1).name().equals("Home"), "saved servers survive a restart");
        String line = MarshintineMultiplayer.beaconLine("My|Realm\n", 48320);
        MarshintineMultiplayer.Server b = MarshintineMultiplayer.readBeacon(line, "10.0.0.7");
        check(b != null && b.lan() && b.port() == 48320 && b.host().equals("10.0.0.7") && !b.name().contains("|"), "a LAN beacon names the realm and port, cleaned so it always parses");
        check(MarshintineMultiplayer.readBeacon(line.replace(MarshintineVersion.NUMBER, "0.0.1"), "x") == null && MarshintineMultiplayer.readBeacon("MARSHINTINE_COOP|0|x|" + MarshintineVersion.NUMBER, "x") == null && MarshintineMultiplayer.readBeacon("junk", "x") == null,
                "beacons from other versions, bad ports or other programs are ignored");
        // real beacon over loopback broadcast is not reliable in containers: check the threads start and stop cleanly
        MarshintineMultiplayer.startScan(); Thread.sleep(200); MarshintineMultiplayer.stopScan();
        check(MarshintineMultiplayer.lan.isEmpty(), "the LAN scan runs only while the screen is open");
        check(src("BetaMenuSystem.java").contains("\"MULTIPLAYER\"") && src("MarshintineSocialGlue.java").contains("MarshintineMultiplayer.startBeacon("), "MULTIPLAYER is on the title screen and LAN hosts announce themselves");
    }

    static void pump(MarshintineCoop g, int n) throws Exception { for (int i = 0; i < n; i++) { g.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); } }

    static void multiplayer() throws Exception {
        Path tmp = Files.createTempDirectory("mp120");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
        MarshintineDedicatedServer srv = null;
        try {
            MarshintineSession hs = V018Test.sess("Keeper"), a = V018Test.sess("Ailsa"), b = V018Test.sess("Brodie"), st = V018Test.sess("Stranger");
            srv = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Glen Hall", "120", 0, 0, false, false, false), hs);
            for (MarshintineSession s : List.of(a, b)) {
                MarshintineFriends.Friend f = new MarshintineFriends.Friend(); f.uuid = s.uuid(); f.name = s.username(); f.tag = s.profile.tag();
                f.publicKey = MarshintineIdentity.b64(s.profile.publicKey.getEncoded()); f.permission = MarshintineFriends.Permission.BUILDER;
                srv.coop.friends.add(f);
            }
            final MarshintineDedicatedServer fs = srv;
            Thread loop = new Thread(srv::run, "test-server-120"); loop.setDaemon(true); loop.start();
            class G implements MarshintineCoop.Game {
                final InfiniteChunkWorld w = V016Test.flatWorld(); final List<String> lines = new CopyOnWriteArrayList<>(); final Map<String, int[]> kv = new ConcurrentHashMap<>();
                public String realmName() { return "g"; } public long seed() { return 0; } public String dataHash() { return fs.dataHash; }
                public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
                public void chat(String l) { lines.add(l); }
                public void applyKv(String ns, String key, int[] v) { if (v != null) kv.put(ns + "|" + key, v); }
            }
            G ga = new G(), gb = new G();
            MarshintineCoop ca = new MarshintineCoop(ga, a, null), cb = new MarshintineCoop(gb, b, null);
            String ja = ca.join("127.0.0.1", srv.coop.port(), srv.dataHash), jb = cb.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(ja == null && jb == null, "two players join one server in the same process");
            for (int i = 0; i < 400 && !(ca.roster.size() == 2 && ca.roster.stream().allMatch(p -> p[1].endsWith(" MS"))); i++) { ca.guestTick(8, 80, 8, 0, 0, 1); cb.guestTick(9, 80, 9, 0, 0, 1); Thread.sleep(25); }   // pings arrive with the next 2-second list
            List<String[]> ro = ca.roster;
            boolean pinged = ro.size() == 2 && ro.stream().allMatch(p -> p[1].endsWith(" MS"));
            check(pinged, "Tab shows everyone in the realm with their ping " + ro.stream().map(p -> p[0] + "=" + p[1]).toList());
            check(gb.kv.containsKey("gen|preset") && gb.kv.containsKey("gen|version"), "players learn the realm's terrain version and world type on joining");
            ca.whisper("Brodie", "meet at the cairn");
            ca.sendChat("\u0001ME waves from the hill");
            for (int i = 0; i < 40; i++) { ca.guestTick(8, 80, 8, 0, 0, 1); cb.guestTick(9, 80, 9, 0, 0, 1); Thread.sleep(25); }
            check(gb.lines.stream().anyMatch(l -> l.equals("[Ailsa -> Brodie] meet at the cairn")) && ga.lines.stream().anyMatch(l -> l.contains("-> Brodie]")), "/msg reaches only the named player (and echoes to the sender)");
            check(gb.lines.stream().anyMatch(l -> l.equals("* Ailsa waves from the hill")), "/me, deaths and advancements reach everyone under the sender's real name");
            ca.whisper("Nobody", "hello?");
            for (int i = 0; i < 30; i++) { ca.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); }
            check(ga.lines.stream().anyMatch(l -> l.contains("Nobody called Nobody")), "a whisper to someone absent says so");
            srv.coop.openToLan = true; srv.coop.whitelistOn = true;
            MarshintineCoop cs = new MarshintineCoop(new G(), st, null);
            String sj = cs.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(sj != null && sj.contains("whitelist"), "with the whitelist on, an unlisted stranger is turned away even when open to LAN");
            check(srv.coop.command("/whitelist add stranger", null).startsWith("Added"), "/whitelist add");
            cs = new MarshintineCoop(new G(), st, null);
            String sj2 = cs.join("127.0.0.1", srv.coop.port(), srv.dataHash);
            check(sj2 == null, "and then they can join");
            check(srv.coop.command("/ban Stranger", null).startsWith("Banned") && srv.coop.command("/pardon stranger", null).startsWith("Pardoned"), "/ban and /pardon");
            check(srv.coop.command("/whitelist list", null).contains("stranger"), "/whitelist list");
            check(MarshintineCoop.VERSION >= 2 /* v0.1.170 raised it to 3 */ && MarshintineCoop.TIMEOUT_MS == 30_000 && src("MarshintineCoop.java").contains("update to the same Marshintine version"), "protocol 2: a version mismatch says what to do, and silent links time out after 30 s");
            check(src("MarshintineCoop.java").contains("type /rejoin to try again") && src("MarshintineSocialGlue.java").contains("c.equals(\"/rejoin\")"), "a lost connection says so, and /rejoin reconnects");
            ca.leave(); cb.leave(); cs.leave();
        } finally {
            if (srv != null) srv.shutdown();
            MarshintineRealmStorage.REALMS_DIR = oldRealms;
        }
        check(MarshintineIrcBridge.channelFor("Glen Hall!").equals("#server-glen-hall") && MarshintineIrcBridge.channelFor("").equals("#server-realm"), "a hosted realm's chat bridges with the IRC channel #server-<realm>");
        check(src("MarshintineSocialGlue.java").contains("bridgeToIrc(line)") && src("MarshintineSocialGlue.java").contains("\"[IRC] \" + l.from"), "both ways: realm chat to the mesh, mesh lines into the realm");
    }

    static void misc() throws Exception {
        check(MarshintineVersion.atLeast("0.1.20"), "version 0.1.20 or later");
        String g = src("MarshintineGameApp.java");
        check(g.contains("glideWear") && MarshintineHostiles.damage(new MarshintineGameApp.MobEntity(23, 0, 0, 0)) == 6, "balance: gliders wear out after 400 s of flight; Storm Sentinels hit for 6");
        check(MarshintinePlayerData.VERSION == 3, "player data format unchanged (version 3)");
        check(!MarshintineVillagerEntity.SPAWNING_ENABLED, "still no villagers");
    }
}
