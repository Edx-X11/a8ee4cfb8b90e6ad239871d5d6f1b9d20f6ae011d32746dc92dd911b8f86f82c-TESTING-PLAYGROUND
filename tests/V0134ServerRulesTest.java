package xyz.etworks.marshintine;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.ZipFile;

/** Alpha v0.1.34: server world type and difficulty, realm backups and the status command. */
public class V0134ServerRulesTest {
    static int fails = 0;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    static final Path ROOT = Paths.get(TestPaths.p("/home/claude/work/proj"));
    static String src(String f) throws Exception { return Files.readString(ROOT.resolve("src/main/java/xyz/etworks/marshintine/" + f), StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        properties();
        server();
        sources();
        System.out.println(fails == 0 ? "ALL V0134 CHECKS PASSED" : fails + " CHECK(S) FAILED");
        System.exit(fails > 0 ? 1 : 0);
    }

    static void properties() throws Exception {
        MarshintineServerProperties d = MarshintineServerProperties.defaults();
        check(d.worldType == MarshintinePresets.DEFAULT && d.difficulty == 2 && d.backupMinutes == 60 && d.backupsKept == 5, "defaults: Highlands, normal, an hourly backup, five kept");
        MarshintineServerProperties p = MarshintineServerProperties.defaults();
        p.apply("game.server_properties({ world_type: \"skyblock\", difficulty: \"hard\", backup_minutes: 30, backups_kept: 3 })");
        check(p.warnings.isEmpty() && p.worldType == MarshintinePresets.SKYBLOCK && p.difficulty == 3 && p.backupMinutes == 30 && p.backupsKept == 3, "world_type, difficulty and backups are read " + p.warnings);
        check(MarshintineServerProperties.worldTypeOf("Deep Cavern") == MarshintinePresets.DEEP_CAVERN && MarshintineServerProperties.worldTypeOf("amplified") == MarshintinePresets.AMPLIFIED
                && MarshintineServerProperties.worldTypeOf("HIGHLANDS") == MarshintinePresets.DEFAULT && MarshintineServerProperties.worldTypeOf("moon") == -1, "world types by id, by menu name, or not at all");
        check(MarshintineServerProperties.difficultyOf("Peaceful") == 0 && MarshintineServerProperties.difficultyOf(1.0) == 1 && MarshintineServerProperties.difficultyOf(":hard") == 3
                && MarshintineServerProperties.difficultyOf("3") == 3 && MarshintineServerProperties.difficultyOf("brutal") == -1 && MarshintineServerProperties.difficultyOf(7.0) == -1, "difficulty by name or number 0..3");
        MarshintineServerProperties bad = MarshintineServerProperties.defaults();
        bad.apply("game.server_properties({ world_type: \"moon\", difficulty: \"brutal\", backup_minutes: -5, backups_kept: 0 })");
        check(bad.worldType == 0 && bad.difficulty == 2 && bad.backupMinutes == 0 && bad.backupsKept == 1 && bad.warnings.size() == 4, "bad values warn; numbers are clamped (backups off, at least one kept) " + bad.warnings);
        MarshintineServerProperties o = MarshintineServerProperties.defaults();
        o.override(new String[]{"--world-type", "superflat", "--difficulty", "peaceful"});
        check(o.worldType == MarshintinePresets.SUPERFLAT && o.difficulty == 0, "--world-type and --difficulty override the file");
        Path f = Files.createTempDirectory("p134").resolve(MarshintineServerProperties.FILE_NAME);
        p.write(f);
        MarshintineServerProperties rt = MarshintineServerProperties.load(f);
        check(rt.warnings.isEmpty() && rt.worldType == p.worldType && rt.difficulty == p.difficulty && rt.backupMinutes == 30 && rt.backupsKept == 3, "and they survive a write and read");
        String txt = Files.readString(f);
        check(txt.contains("world_type: \"skyblock\"") && txt.contains("difficulty: \"hard\"") && txt.contains("backup_minutes: 30"), "written by name, readable by people");
        MarshintineServerProperties tpl = MarshintineServerProperties.load(ROOT.resolve("headlessmarshintine/" + MarshintineServerProperties.FILE_NAME));
        check(tpl.warnings.isEmpty() && Files.readString(ROOT.resolve("headlessmarshintine/" + MarshintineServerProperties.FILE_NAME)).contains("backups_kept"), "the shipped template has the new settings");
    }

    static class G implements MarshintineCoop.Game {
        final MarshintineDedicatedServer s; final InfiniteChunkWorld w = V016Test.flatWorld(); final List<String> lines = new CopyOnWriteArrayList<>(); final Map<String, int[]> kv = new ConcurrentHashMap<>();
        G(MarshintineDedicatedServer s) { this.s = s; }
        public String realmName() { return "g"; } public long seed() { return 0; } public String dataHash() { return s.dataHash; }
        public InfiniteChunkWorld world() { return w; } public float worldTime() { return 0; } public String weather() { return "CLEAR"; }
        public void chat(String l) { lines.add(l); }
        public void applyKv(String ns, String key, int[] v) { if (v != null) kv.put(ns + "|" + key, v); }
    }

    static void pump(MarshintineCoop c, int n) throws Exception { for (int i = 0; i < n; i++) { c.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); } }

    static void server() throws Exception {
        Path tmp = Files.createTempDirectory("srv134");
        Path oldRealms = MarshintineRealmStorage.REALMS_DIR;
        MarshintineRealmStorage.REALMS_DIR = tmp.resolve("realms"); Files.createDirectories(MarshintineRealmStorage.REALMS_DIR);
        MarshintineDedicatedServer srv = null;
        List<MarshintineCoop> clients = new ArrayList<>();
        try {
            Path propFile = tmp.resolve(MarshintineServerProperties.FILE_NAME);
            Files.writeString(propFile, "game.server_properties({ realm: \"Sky 134\", seed: \"134\", world_type: \"skyblock\", difficulty: \"easy\", open: true, panel: false, backups_kept: 2 })\n");
            MarshintineServerProperties props = MarshintineServerProperties.load(propFile);
            MarshintineDedicatedServer.Options o = props.options();
            o = new MarshintineDedicatedServer.Options(o.realm(), o.seed(), 0, 0, o.open(), false, false);
            MarshintineSession hs = V018Test.sess("Keeper"), a = V018Test.sess("Ailsa"), b = V018Test.sess("Brodie");
            srv = new MarshintineDedicatedServer(ROOT, o, hs, props);
            srv.propFile = propFile;
            check(srv.world.settings().preset == MarshintinePresets.SKYBLOCK && srv.saved.preset == MarshintinePresets.SKYBLOCK, "a new realm takes world_type (skyblock)");
            double[] sp = MarshintinePresets.spawn(MarshintinePresets.SKYBLOCK);
            check(sp == null || (Math.abs(srv.saved.spawnX - sp[0]) < 1e-6 && Math.abs(srv.saved.spawnY - sp[1]) < 1e-6), "and starts players where that world type wants them");
            Thread loop = new Thread(srv::run, "test-server-134"); loop.setDaemon(true); loop.start();
            G ga = new G(srv), gb = new G(srv);
            MarshintineCoop ca = new MarshintineCoop(ga, a, null), cb = new MarshintineCoop(gb, b, null); clients.add(ca); clients.add(cb);
            check(ca.join("127.0.0.1", srv.coop.port(), srv.dataHash) == null && cb.join("127.0.0.1", srv.coop.port(), srv.dataHash) == null, "two players join");
            for (int i = 0; i < 80 && !(ga.kv.containsKey("rule|difficulty") && gb.kv.containsKey("gen|preset")); i++) { ca.guestTick(8, 80, 8, 0, 0, 1); cb.guestTick(9, 80, 9, 0, 0, 1); Thread.sleep(25); }
            check(ga.kv.containsKey("rule|difficulty") && ga.kv.get("rule|difficulty")[0] == 1, "joining players learn the server's difficulty (easy)");
            check(gb.kv.containsKey("gen|preset") && gb.kv.get("gen|preset")[0] == MarshintinePresets.SKYBLOCK, "and its world type, so their chunks match");

            check(srv.command("difficulty").equals("Difficulty: easy") && srv.command("difficulty brutal").contains("peaceful, easy, normal or hard"), "console: difficulty shows, and refuses nonsense");
            check(srv.command("difficulty hard").equals("Difficulty: hard") && srv.props.difficulty == 3, "console: difficulty hard");
            for (int i = 0; i < 60 && ga.kv.get("rule|difficulty")[0] != 3; i++) { ca.guestTick(8, 80, 8, 0, 0, 1); Thread.sleep(25); }
            check(ga.kv.get("rule|difficulty")[0] == 3, "players are told at once");
            check(MarshintineServerProperties.load(propFile).difficulty == 3, "and the file keeps it");
            ca.sendKv("rule", "difficulty", new int[]{0});
            pump(ca, 30); pump(cb, 10);
            check(srv.props.difficulty == 3 && gb.kv.get("rule|difficulty")[0] == 3, "a player can't change the server's difficulty for others");

            int keep = GameOptions.difficulty;
            GameOptions.difficulty = 1; GameOptions.serverDifficulty = 3;
            check(GameOptions.effectiveDifficulty() == 3, "in a server's realm its difficulty is the one in force");
            GameOptions.serverDifficulty = 9;
            check(GameOptions.effectiveDifficulty() == 1, "a nonsense value falls back to your own");
            GameOptions.serverDifficulty = 2; ca.leave();
            check(GameOptions.serverDifficulty == -1 && GameOptions.effectiveDifficulty() == 1, "leaving gives you your own difficulty back");
            GameOptions.difficulty = keep;

            String st = srv.command("status");
            check(st.contains("Sky 134") && st.contains("skyblock") && st.contains("Difficulty: hard") && st.contains("Players: ") && st.contains("/8") && st.contains("Memory:") && st.contains("Last backup: none yet"),
                    "console: status shows realm, world type, players, difficulty, memory and backups\n" + st);
            Map<String, Object> pm = srv.status();
            check("hard".equals(pm.get("difficulty")) && "skyblock".equals(pm.get("worldType")) && pm.containsKey("lastBackup"), "the web panel's status has them too");

            String r1 = srv.command("backup");
            check(r1.startsWith("Backed up to "), "console: backup " + r1);
            Path bdir = MarshintineDedicatedServer.backupDir();
            check(bdir.equals(MarshintineRealmStorage.REALMS_DIR.toAbsolutePath().normalize().getParent().resolve("backups")), "backups go beside realms/ (the data folder)");
            List<Path> zips;
            try (var s = Files.list(bdir)) { zips = s.filter(z -> z.toString().endsWith(".zip")).sorted().toList(); }
            check(zips.size() == 1, "one zip made");
            final String folder = srv.realmDir().getFileName() + "/";
            try (ZipFile z = new ZipFile(zips.get(0).toFile())) {
                List<String> names = Collections.list(z.entries()).stream().map(e -> e.getName()).toList();
                check(names.stream().anyMatch(n -> n.endsWith("world.dat") || n.endsWith(".dat")) && names.stream().allMatch(n -> n.startsWith(folder)),
                        "the zip holds the realm's saved files under its folder name " + names.stream().limit(6).toList());
            }
            Thread.sleep(1100); srv.command("backup"); Thread.sleep(1100); srv.command("backup"); srv.command("backup");
            try (var s = Files.list(bdir)) { zips = s.filter(z -> z.toString().endsWith(".zip")).sorted().toList(); }
            check(zips.size() == 2, "only the newest backups_kept (2) are kept: " + zips.stream().map(z -> z.getFileName().toString()).toList());
            try (var s = Files.list(bdir)) { check(s.noneMatch(z -> z.toString().endsWith(".part")), "no half-written backup is left behind"); }
            Files.writeString(bdir.resolve("someone_elses_realm_20200101-000000.zip"), "x");
            srv.command("backup");
            check(Files.exists(bdir.resolve("someone_elses_realm_20200101-000000.zip")), "pruning only touches this realm's backups");
            check(srv.command("status").contains("Last backup: ") && !srv.command("status").contains("none yet"), "status shows the last backup");
            check(srv.command("help").contains("difficulty") && srv.command("help").contains("status") && srv.command("help").contains("backup"), "help lists difficulty, status and backup");

            srv.save(); srv.shutdown(); srv = null;
            for (MarshintineCoop c : clients) try { c.leave(); } catch (Throwable ignored) { }
            clients.clear();
            // reopen with a different world_type: the realm stays what it was made as
            MarshintineServerProperties p2 = MarshintineServerProperties.defaults(); p2.realm = "Sky 134"; p2.seed = "134"; p2.worldType = MarshintinePresets.SUPERFLAT; p2.panel = false;
            srv = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Sky 134", "134", 0, 0, false, false, false), hs, p2);
            check(srv.world.settings().preset == MarshintinePresets.SKYBLOCK, "a realm keeps its own world type when reopened (world_type is for new realms only)");
            srv.shutdown(); srv = null;
            // the v0.1.33 behaviour, fixed: a Deep Cavern realm made in the game, hosted on a server
            MarshintineDedicatedServer dc = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Cavern 134", "77", 0, 0, false, false, false), hs, MarshintineServerProperties.defaults());
            dc.world.settings().preset = MarshintinePresets.DEEP_CAVERN; dc.save(); dc.shutdown();
            MarshintineDedicatedServer dc2 = new MarshintineDedicatedServer(ROOT, new MarshintineDedicatedServer.Options("Cavern 134", "77", 0, 0, false, false, false), hs, MarshintineServerProperties.defaults());
            check(dc2.world.settings().preset == MarshintinePresets.DEEP_CAVERN && dc2.saved.preset == MarshintinePresets.DEEP_CAVERN, "the server saves and reloads a realm's world type (before v0.1.34 a hosted Deep Cavern realm grew Highlands terrain)");
            dc2.shutdown();
        } finally {
            for (MarshintineCoop c : clients) try { c.leave(); } catch (Throwable ignored) { }
            if (srv != null) srv.shutdown();
            MarshintineRealmStorage.REALMS_DIR = oldRealms;
        }
    }

    static void sources() throws Exception {
        check(src("MarshintineMachinesGlue.java").contains("GameOptions.effectiveDifficulty() == 0") && src("MarshintineGameApp.java").contains("hungerState.tick(dt, playerHealth, ToolAttributeSystem.maxPlayerHealth, GameOptions.effectiveDifficulty())")
                && !src("MarshintineGameApp.java").contains("GameOptions.difficulty == 0"), "spawning and hunger use the difficulty in force");
        check(src("MarshintineCoop.java").contains("\"gen\".equals(ns) || \"rule\".equals(ns)"), "the host ignores rule changes sent by guests");
        check(src("MarshintineSocialGlue.java").contains("new String[]{\"rule\", \"difficulty\"}, new int[]{GameOptions.difficulty}"), "a game host shares its difficulty too");
        check(src("MarshintineSettingsScreen.java").contains("BY SERVER"), "Options shows when the server sets the difficulty");
        check(!src("GameOptions.java").contains("setProperty(\"serverDifficulty\""), "the server's difficulty is never saved into your options");
    }
}
